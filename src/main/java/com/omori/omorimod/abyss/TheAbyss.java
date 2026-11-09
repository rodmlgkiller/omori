package com.omori.omorimod.abyss;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.charm.Charm;
import com.omori.omorimod.charm.CharmData;
import com.omori.omorimod.charm.CharmUtil;
import com.omori.omorimod.charm.Charms;
import com.omori.omorimod.deepwell.DeepWell;
import com.omori.omorimod.deepwell.DeepWellSites;
import com.omori.omorimod.headspace.ForestStory;
import com.omori.omorimod.melon.WatermelonLoot;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.network.FearBlackoutPayload;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.skill.SkillEffects;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.whitespace.ReturnPoint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * THE ABYSS (OMORI's, under the DEEP WELL): a hole the KEYS left used (deepwell/DeepWellBlocks.HOLE), the screen goes
 * black with a low roar and OMORI is at its ENTRANCE (AbyssLayout: built the first time anyone goes down, AbyssBuilder),
 * the KEYS it has floating along it; from there down floor after floor, cave after cave, by its ladders (used, the screen
 * goes dark and OMORI is on the next floor; and LOWER 4's whirlpools), to ABBI at the bottom (AbbiEntity). Under a ray of
 * light (where OMORI's HITCHHIKER waits) it is asked whether to leave: yes, back up to the hole it came down. ABBI beaten and not
 * forgiven: she is gone for good, and the holes lead nowhere any more; nor is there a HANGMAN any more (client).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class TheAbyss {

    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "the_abyss"));

    /** The screen going black (ticks: in, held, out), going down or up. */
    public static final int BLACK_IN = 12, BLACK_HOLD = 26, BLACK_OUT = 24;
    /** Through a whirlpool: shorter. */
    private static final int WHIRL_IN = 6, WHIRL_HOLD = 8, WHIRL_OUT = 14;
    /** After one, no other whirlpool for this long (ticks): not back at once. */
    private static final int WHIRL_AGAIN = 50;
    /** Up or down a ladder: the screen dark (ticks: in, held, out); after arriving anywhere, no ladder nor light takes it on
     * for a while. */
    public static final int CLIMB_IN = 10, CLIMB_HOLD = 12, CLIMB_OUT = 16, SETTLE = 30;
    /** Under a ray of light this near its middle (blocks), one is asked; this far off again, it may ask again. */
    private static final double UNDER = 0.9, AWAY = 1.8;
    public static final String LIGHT_BEAT = "abyss_light";

    /** Those on their way (down, up, through a whirlpool) now. */
    private static final Set<UUID> GOING = new HashSet<>();
    private static final Map<UUID, Long> WHIRLED = new HashMap<>(), ARRIVED = new HashMap<>();
    /** Those asked under a ray of light (not again till they step out of it). */
    private static final Set<UUID> ASKED = new HashSet<>();
    /** Where each player last stood safe on a floor (fallen off somehow: back there). */
    private static final Map<UUID, Vec3> SAFE = new HashMap<>();

    private TheAbyss() {
    }

    public static boolean isIn(Level level) {
        return level.dimension() == LEVEL;
    }

    // ---------------------------------------------------------------- down and up

    /** A hole the KEYS left used (its block at {@code hole}): down into THE ABYSS (or, ABBI gone, nothing down there). */
    public static void down(ServerPlayer player, BlockPos hole) {
        if (abbi(player.server) == Abbi.GONE) {
            OmoriMessages.show(player, Component.translatable("abyss.omori.hole.gone"));
            return;
        }
        ServerLevel abyss = player.server.getLevel(LEVEL);
        if (abyss == null || !GOING.add(player.getUUID())) {
            return;
        }
        int[] at = DeepWellSites.holeAt(hole.getX(), hole.getZ());
        double x = (at != null ? at[0] : hole.getX()) + 0.5, z = (at != null ? at[1] : hole.getZ()) + 0.5;
        // (Back up beside it, not on it.)
        ReturnPoint back = new ReturnPoint(player.level().dimension(), x, hole.getY() + 1, z + 2.5, 0, 0);
        blackout(player, BLACK_IN, BLACK_HOLD, BLACK_OUT);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound("something.se.se_bs_creature"), SoundSource.AMBIENT, 1, 0.5F);
        SkillEffects.later(BLACK_IN, () -> {
            GOING.remove(player.getUUID());
            if (player.isRemoved() || !player.isAlive()) {
                return;
            }
            player.setData(ModAttachments.ABYSS_RETURN, back);
            AbyssBuilder.ensure(abyss);
            arrive(player, abyss, new Vec3(AbyssLayout.ARRIVE_X, AbyssLayout.Floor.ENTRANCE.y + 1, AbyssLayout.ARRIVE_Z), AbyssLayout.ARRIVE_YAW);
            ForestStory.fx(player, "abyss_in");
        });
    }

    /** For tests and commands: straight down to (x, y, z) of THE ABYSS (built first), as if through a hole. */
    public static void sendTo(ServerPlayer player, Vec3 at, float yaw) {
        ServerLevel abyss = player.server.getLevel(LEVEL);
        if (abyss == null) {
            return;
        }
        if (!isIn(player.level())) {
            player.setData(ModAttachments.ABYSS_RETURN, new ReturnPoint(player.level().dimension(), player.getX(), player.getY(), player.getZ(),
                    player.getYRot(), 0));
        }
        AbyssBuilder.ensure(abyss);
        arrive(player, abyss, at, yaw);
    }

    private static void arrive(ServerPlayer player, ServerLevel abyss, Vec3 at, float yaw) {
        if (player.level() == abyss) {
            player.teleportTo(abyss, at.x, at.y, at.z, yaw, 0);
        } else {
            player.changeDimension(new DimensionTransition(abyss, at, Vec3.ZERO, yaw, 0, DimensionTransition.DO_NOTHING));
        }
        player.fallDistance = 0;
        SAFE.put(player.getUUID(), at);
        ARRIVED.put(player.getUUID(), abyss.getGameTime());
    }

    /** Back up to the DEEP WELL, by the hole it came down (the ray of light's way). */
    public static void up(ServerPlayer player) {
        if (!isIn(player.level()) || !GOING.add(player.getUUID())) {
            return;
        }
        blackout(player, BLACK_IN, BLACK_HOLD, BLACK_OUT);
        SkillEffects.later(BLACK_IN, () -> {
            GOING.remove(player.getUUID());
            if (player.isRemoved() || !player.isAlive()) {
                return;
            }
            ServerLevel well = player.server.getLevel(DeepWell.LEVEL);
            if (well == null) {
                return;
            }
            ReturnPoint back = player.getData(ModAttachments.ABYSS_RETURN);
            Vec3 to = back.known() && back.dimension() == DeepWell.LEVEL ? new Vec3(back.x(), back.y(), back.z()) : DeepWell.arrival();
            player.changeDimension(new DimensionTransition(well, to, Vec3.ZERO, back.known() ? back.yRot() : 180, 0, DimensionTransition.DO_NOTHING));
            player.setData(ModAttachments.ABYSS_RETURN, ReturnPoint.NONE);
            SAFE.remove(player.getUUID());
            ForestStory.fx(player, "abyss_out");
        });
    }

    static void blackout(ServerPlayer player, int in, int hold, int out) {
        PacketDistributor.sendToPlayer(player, new FearBlackoutPayload(in, hold, out));
    }

    // ---------------------------------------------------------------- its ladders

    /**
     * A ladder used (its hole down at {@code pos}, or, {@code up}, the ladder up standing there): OMORI's eyes go down the
     * hole (or up the ladder), the screen goes dark as it climbs, and it is on the next floor, beside the ladder's other end,
     * facing away from it.
     */
    public static void climb(ServerPlayer player, BlockPos pos, boolean up) {
        UUID id = player.getUUID();
        if (!isIn(player.level()) || GOING.contains(id) || settling(player)) {
            return;
        }
        AbyssLayout.Ladder ladder = ladderAt(pos, up);
        if (ladder == null) {
            return;
        }
        GOING.add(id);
        AbyssLayout.Floor to = up ? ladder.upper() : ladder.lower();
        double[] spot = AbyssLayout.beside(to, ladder.x(), ladder.z());
        blackout(player, CLIMB_IN, CLIMB_HOLD, CLIMB_OUT);
        ForestStory.fx(player, up ? "abyss_climb_up" : "abyss_climb_down");
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, CLIMB_IN + 2, 9,
                false, false));
        for (int i = 0; i < 4; i++) {
            float pitch = 0.85F + i * 0.06F;
            SkillEffects.later(i * 5, () -> player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    net.minecraft.sounds.SoundEvents.LADDER_STEP, SoundSource.PLAYERS, 0.9F, pitch));
        }
        SkillEffects.later(CLIMB_IN, () -> {
            GOING.remove(id);
            if (player.isRemoved() || !player.isAlive() || !(player.level() instanceof ServerLevel level) || !isIn(level)) {
                return;
            }
            player.teleportTo(level, spot[0], to.y + 1, spot[1], (float) spot[2], 0);
            player.setDeltaMovement(Vec3.ZERO);
            player.fallDistance = 0;
            ARRIVED.put(id, level.getGameTime());
            SAFE.put(id, player.position());
        });
    }

    /** The ladder whose hole down is at {@code pos} (or, {@code up}, whose ladder up stands there), or null. */
    @Nullable
    public static AbyssLayout.Ladder ladderAt(BlockPos pos, boolean up) {
        for (AbyssLayout.Ladder l : AbyssLayout.LADDERS) {
            if (l.x() != pos.getX() || l.z() != pos.getZ()) {
                continue;
            }
            if (up ? pos.getY() > l.lower().y && pos.getY() < l.lower().y + 16 : pos.getY() == l.upper().y) {
                return l;
            }
        }
        return null;
    }

    /** Just arrived somewhere (a ladder, a whirlpool, the way in): nothing takes it on yet. */
    private static boolean settling(ServerPlayer player) {
        Long at = ARRIVED.get(player.getUUID());
        return at != null && player.level().getGameTime() - at < SETTLE;
    }

    /** Under a ray of light (on its floor, by its middle): asked whether to leave, once till it steps out of it. */
    private static void underLight(ServerPlayer player) {
        AbyssLayout.Floor floor = AbyssLayout.Floor.at(player.getY());
        double nearest = Double.MAX_VALUE;
        for (AbyssLayout.Light l : AbyssLayout.LIGHTS) {
            if (l.floor() == floor) {
                double dx = player.getX() - l.x(), dz = player.getZ() - l.z();
                nearest = Math.min(nearest, Math.sqrt(dx * dx + dz * dz));
            }
        }
        if (nearest > AWAY) {
            ASKED.remove(player.getUUID());
        } else if (nearest <= UNDER && Math.abs(player.getY() - (floor.y + 1)) < 1.2 && ForestStory.playing(player) == null
                && ASKED.add(player.getUUID())) {
            ForestStory.beat(player, LIGHT_BEAT);
        }
    }

    // ---------------------------------------------------------------- whirlpools

    /** Stepped on a whirlpool (AbyssBlocks.WHIRLPOOL at {@code pos}): away to its other one, beside it. */
    public static void whirl(ServerPlayer player, BlockPos pos) {
        long now = player.level().getGameTime();
        Long last = WHIRLED.get(player.getUUID());
        if (last != null && now - last < WHIRL_AGAIN || GOING.contains(player.getUUID())) {
            return;
        }
        int i = AbyssLayout.whirlpoolAt(pos.getX(), pos.getZ());
        if (i < 0) {
            return;
        }
        AbyssLayout.Whirlpool to = AbyssLayout.WHIRLPOOLS.get(AbyssLayout.WHIRLPOOLS.get(i).to());
        WHIRLED.put(player.getUUID(), now);
        GOING.add(player.getUUID());
        blackout(player, WHIRL_IN, WHIRL_HOLD, WHIRL_OUT);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound("something.se.se_bs_drowning"), SoundSource.AMBIENT, 0.8F, 0.7F);
        SkillEffects.later(WHIRL_IN, () -> {
            GOING.remove(player.getUUID());
            if (player.isRemoved() || !player.isAlive() || !(player.level() instanceof ServerLevel level) || !isIn(level)) {
                return;
            }
            double[] spot = beside(AbyssLayout.Floor.LOWER_4, to.x(), to.z());
            float yaw = (float) Math.toDegrees(Math.atan2(-(to.x() + 0.5 - spot[0]), to.z() + 0.5 - spot[1])) + 180;
            player.teleportTo(level, spot[0], AbyssLayout.Floor.LOWER_4.y + 1, spot[1], yaw, 0);
            WHIRLED.put(player.getUUID(), level.getGameTime());
            SAFE.put(player.getUUID(), player.position());
        });
    }

    /** A spot of floor three blocks off a whirlpool's middle (x, z), on its floor; its x and z. */
    static double[] beside(AbyssLayout.Floor floor, int x, int z) {
        int[][] ways = {{3, 0}, {-3, 0}, {0, 3}, {0, -3}, {3, 3}, {-3, 3}, {3, -3}, {-3, -3}, {2, 0}, {-2, 0}, {0, 2}, {0, -2}};
        for (int[] w : ways) {
            int bx = x + w[0], bz = z + w[1];
            if (AbyssLayout.floorAt(floor, bx, bz) && AbyssLayout.floorAt(floor, bx + Integer.signum(w[0]), bz + Integer.signum(w[1]))
                    && AbyssLayout.whirlpoolAt(bx, bz) < 0) {
                return new double[]{bx + 0.5, bz + 0.5};
            }
        }
        return new double[]{x + 0.5, z + 2.5};
    }

    // ---------------------------------------------------------------- its WATERMELONS

    /** What the WATERMELON at {@code pos} holds, if it is one of THE ABYSS's (an item's or a CHARM's id), else null. */
    @Nullable
    public static String melonHolds(Level level, BlockPos pos) {
        if (!isIn(level)) {
            return null;
        }
        for (AbyssLayout.Melon m : AbyssLayout.MELONS) {
            if (m.x() == pos.getX() && m.z() == pos.getZ() && m.floor().y + 1 == pos.getY()) {
                return m.item();
            }
        }
        return null;
    }

    /** One of its WATERMELONS smashed: what it holds (a CHARM already got: a SNACK instead). */
    public static void giveFromMelon(ServerLevel level, BlockPos pos, ServerPlayer player, String holds) {
        Charm charm = Charms.get(holds);
        if (charm != null) {
            CharmData data = CharmUtil.get(player);
            if (!data.owned().contains(holds) && !holds.equals(data.equipped())) {
                CharmUtil.setAndSync(player, data.with(holds));
                got(player, Component.literal(charm.name()));
                return;
            }
            PocketItem snack = WatermelonLoot.roll(WatermelonLoot.items(WatermelonLoot.Stage.THREE), level.random);
            drop(level, pos, player, new ItemStack(snack.item()));
            return;
        }
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, holds));
        drop(level, pos, player, new ItemStack(item == Items.AIR ? Items.MELON_SLICE : item));
    }

    private static void drop(ServerLevel level, BlockPos pos, ServerPlayer player, ItemStack stack) {
        ItemEntity item = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, stack);
        item.setDeltaMovement((level.random.nextDouble() - 0.5) * 0.1, 0.25, (level.random.nextDouble() - 0.5) * 0.1);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
        got(player, stack.getHoverName());
    }

    static void got(ServerPlayer player, Component what) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.ITEM_GET.get(), SoundSource.PLAYERS, 1, 1);
        OmoriMessages.show(player, Component.translatable("block." + OmoriMod.MOD_ID + ".watermelon.got", what));
    }

    // ---------------------------------------------------------------- down there

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !isIn(player.level()) || player.isSpectator()) {
            return;
        }
        // Where it stands safe now and then; fallen off somehow (into the dark under the floors): back there.
        if (player.tickCount % 10 == 0 && player.onGround() && !player.onClimbable()) {
            AbyssLayout.Floor floor = AbyssLayout.Floor.at(player.getY());
            if (Math.abs(player.getY() - (floor.y + 1)) < 0.6 && AbyssLayout.floorAt(floor, player.getBlockX(), player.getBlockZ())) {
                SAFE.put(player.getUUID(), player.position());
            }
        }
        // On a whirlpool (stood on, moving or not): away.
        if (player.onGround() && player.level().getBlockState(player.getOnPos()).is(AbyssBlocks.WHIRLPOOL.get())) {
            whirl(player, player.getOnPos());
        }
        // Walked into a ladder up, or onto a ladder's hole down: up or down a floor. Under a ray of light: asked.
        if (!GOING.contains(player.getUUID()) && !settling(player)) {
            BlockPos feet = player.blockPosition();
            BlockPos under = BlockPos.containing(player.getX(), player.getY() - 0.2, player.getZ());
            if (player.level().getBlockState(feet).is(AbyssBlocks.LADDER.get())) {
                climb(player, feet, true);
            } else if (player.onGround() && player.level().getBlockState(under).is(AbyssBlocks.LADDER_HOLE.get())) {
                climb(player, under, false);
            } else if (player.tickCount % 5 == 0) {
                underLight(player);
            }
        }
        Vec3 safe = SAFE.get(player.getUUID());
        if (!player.onClimbable() && !GOING.contains(player.getUUID()) && player.getY() < AbyssLayout.Floor.FINAL.y - 14) {
            Vec3 to = safe != null ? safe : new Vec3(AbyssLayout.ARRIVE_X, AbyssLayout.Floor.ENTRANCE.y + 1, AbyssLayout.ARRIVE_Z);
            player.teleportTo(player.serverLevel(), to.x, to.y, to.z, player.getYRot(), player.getXRot());
            player.setDeltaMovement(Vec3.ZERO);
            player.fallDistance = 0;
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        GOING.remove(event.getEntity().getUUID());
        WHIRLED.remove(event.getEntity().getUUID());
        SAFE.remove(event.getEntity().getUUID());
        ARRIVED.remove(event.getEntity().getUUID());
        ASKED.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }

    // ---------------------------------------------------------------- ABBI's fate, the world's

    /** ABBI: there (not beaten yet), forgiven (there, her offerings across HEADSPACE), or gone (not forgiven). */
    public enum Abbi {
        THERE, SPARED, GONE
    }

    public static Abbi abbi(MinecraftServer server) {
        return Abbi.values()[Math.min(data(server).abbi, 2)];
    }

    public static void setAbbi(MinecraftServer server, Abbi abbi) {
        Data data = data(server);
        data.abbi = abbi.ordinal();
        data.setDirty();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            sync(player);
        }
    }

    static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new AbyssStatePayload(abbi(player.server).ordinal()));
    }

    /** How far THE ABYSS has been built (AbyssBuilder). */
    static int built(MinecraftServer server) {
        return data(server).built;
    }

    static void setBuilt(MinecraftServer server, int version) {
        Data data = data(server);
        data.built = version;
        data.setDirty();
    }

    private static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load, null), "omori_the_abyss");
    }

    static final class Data extends SavedData {
        int abbi;
        int built;

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data d = new Data();
            d.abbi = tag.getInt("Abbi");
            d.built = tag.getInt("Built");
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putInt("Abbi", abbi);
            tag.putInt("Built", built);
            return tag;
        }
    }

    // ---------------------------------------------------------------- its scenes' answers

    /** What came of one of its scenes (a ray of light's yes; ABBI forgiven or not). */
    public static void act(ServerPlayer player, com.omori.omorimod.network.WhiteSpaceActionPayload.Action action) {
        switch (action) {
            case ABYSS_LEAVE -> up(player);
            case ABBI_FORGIVE, ABBI_KILL -> {
                if (!isIn(player.level())) {
                    return;
                }
                for (AbbiEntity abbi : player.serverLevel().getEntitiesOfClass(AbbiEntity.class, player.getBoundingBox().inflate(48))) {
                    abbi.decide(player, action == com.omori.omorimod.network.WhiteSpaceActionPayload.Action.ABBI_FORGIVE);
                }
            }
            default -> {
            }
        }
    }

    /** ABBI's TENTACLES' WEAKEN: the next hit an enemy lands on whoever is VULNERABLE goes right in the HEART. */
    @SubscribeEvent
    public static void onIncomingDamage(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event) {
        net.minecraft.world.entity.LivingEntity hurt = event.getEntity();
        if (!hurt.level().isClientSide && hurt.hasEffect(com.omori.omorimod.effect.ModEffects.VULNERABLE)
                && event.getSource().getEntity() instanceof com.omori.omorimod.foe.OmoriFoe) {
            event.setAmount(event.getAmount() * com.omori.omorimod.effect.ModEffects.VULNERABLE_HIT);
            hurt.removeEffect(com.omori.omorimod.effect.ModEffects.VULNERABLE);
            hurt.level().playSound(null, hurt.getX(), hurt.getY(), hurt.getZ(), ModSounds.CRITICAL_HIT.get(), SoundSource.HOSTILE, 1, 1);
        }
    }

    // ---------------------------------------------------------------- bits

    /**
     * One of the mod's sounds by its name (sounds.json; most of OMORI's own are only there, not registered: sent by name,
     * whoever hears it plays it by that name).
     */
    public static SoundEvent sound(String name) {
        return SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, name));
    }

    /** Whether that one is someone who could be down there fighting (alive, not watching). */
    public static boolean there(Player player) {
        return player.isAlive() && !player.isSpectator();
    }
}
