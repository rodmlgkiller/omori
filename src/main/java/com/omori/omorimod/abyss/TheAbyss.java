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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * THE ABYSS (OMORI's, under the DEEP WELL): a hole the KEYS left used (deepwell/DeepWellBlocks.HOLE), the screen goes
 * black with a low roar and OMORI is at its ENTRANCE (OMORI's own maps of it: AbyssLayout, built the first time anyone
 * goes down, AbyssBuilder), the Z KEY at the end of its first platform; from there down floor after floor, cave
 * after cave, by its ladders, each where OMORI has it and leading where OMORI's does (walked into up its niche, or down
 * its hole in the floor, the screen goes dark and OMORI is on the other floor; and LOWER 4's whirlpools), to ABBI at the bottom (AbbiEntity). Under a ray of light (where
 * OMORI's HITCHHIKER waits) it is asked whether to leave: yes, back up to the hole it came down. ABBI beaten and not
 * forgiven: she is gone, her EYE left where she was; her ladder leads straight back to the ENTRANCE then, and there is no
 * HANGMAN any more (client); THE ABYSS can still be gone down into. Built another way before (an older version of the
 * mod): built again as soon as anyone is down there, whoever is there set down at its ENTRANCE (renew). "Mari?" never goes
 * down with OMORI (headspace/MariStory.noMari). Its state is changed by /abyss (commands/AbyssCommand); ABBI brought back
 * by it, however she was left: revive.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class TheAbyss {

    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "the_abyss"));

    /** The screen going black (ticks: in, held, out), going down or up. */
    public static final int BLACK_IN = 12, BLACK_HOLD = 26, BLACK_OUT = 24;
    /** Through a whirlpool: shorter. */
    private static final int WHIRL_IN = 6, WHIRL_HOLD = 8, WHIRL_OUT = 14;
    /** Up or down a ladder: the screen dark (ticks: in, held, out); after arriving anywhere, no ladder nor light takes it on
     * for a while. */
    public static final int CLIMB_IN = 10, CLIMB_HOLD = 12, CLIMB_OUT = 16, SETTLE = 30;
    /** Up ABBI's ladder once she is gone, back to the ENTRANCE: OMORI's long dark (three seconds each way). */
    public static final int AWAY_IN = 60, AWAY_HOLD = 20, AWAY_OUT = 60;
    /** Under a ray of light this near its middle (blocks), one is asked; this far off again, it may ask again. */
    private static final double UNDER = 0.9, AWAY = 1.8;
    public static final String LIGHT_BEAT = "abyss_light";

    /** Those on their way (down, up, through a whirlpool) now. */
    private static final Set<UUID> GOING = new HashSet<>();
    private static final Map<UUID, Long> ARRIVED = new HashMap<>();
    /** Those a whirlpool just set down on its other one (not taken again till they step off it). */
    private static final Set<UUID> WHIRLED = new HashSet<>();
    /** Those asked under a ray of light (not again till they step out of it). */
    private static final Set<UUID> ASKED = new HashSet<>();
    /** Where each player last stood safe on a floor (fallen off somehow: back there). */
    private static final Map<UUID, Vec3> SAFE = new HashMap<>();

    private TheAbyss() {
    }

    public static boolean isIn(Level level) {
        return level.dimension() == LEVEL;
    }

    /** Where one comes in: the ENTRANCE's first platform. */
    public static Vec3 arrival() {
        return new Vec3(AbyssLayout.ARRIVE_X, AbyssLayout.Floor.ENTRANCE.y + 1, AbyssLayout.ARRIVE_Z);
    }

    /** Where one is set down on that floor, sent there (/abyss floor): where OMORI comes to it from the floor above. */
    public static double[] arrivalOn(AbyssLayout.Floor floor) {
        if (floor == AbyssLayout.Floor.ENTRANCE) {
            return new double[]{AbyssLayout.ARRIVE_X, AbyssLayout.ARRIVE_Z, AbyssLayout.ARRIVE_YAW};
        }
        for (AbyssLayout.Floor from : AbyssLayout.Floor.values()) {
            if (from.ordinal() < floor.ordinal()) {
                for (AbyssLayout.Transfer t : from.map().transfers) {
                    if (t.to() == floor) {
                        double[] at = AbyssLayout.arrival(t);
                        return new double[]{at[0], at[1], Double.isNaN(at[2]) ? 0 : at[2]};
                    }
                }
            }
        }
        return new double[]{AbyssLayout.ARRIVE_X, AbyssLayout.ARRIVE_Z, AbyssLayout.ARRIVE_YAW};
    }

    // ---------------------------------------------------------------- down and up

    /** A hole the KEYS left used (its block at {@code hole}): down into THE ABYSS (ABBI there or not). */
    public static void down(ServerPlayer player, BlockPos hole) {
        ServerLevel abyss = player.server.getLevel(LEVEL);
        if (abyss == null || !GOING.add(player.getUUID())) {
            return;
        }
        int[] at = DeepWellSites.holeAt(hole.getX(), hole.getZ());
        double x = (at != null ? at[0] : hole.getX()) + 0.5, z = (at != null ? at[1] : hole.getZ()) + 0.5;
        // (Back up beside it, not on it.)
        ReturnPoint back = new ReturnPoint(player.level().dimension(), x, hole.getY() + 1, z + 2.5, 0, 0);
        blackout(player, BLACK_IN, BLACK_HOLD, BLACK_OUT);
        // (OMORI's low roar on the way: BA_roar at half its pitch, the HITCHHIKER's.)
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound("abyss.ba_roar"), SoundSource.AMBIENT, 1, 0.5F);
        SkillEffects.later(BLACK_IN, () -> {
            GOING.remove(player.getUUID());
            if (player.isRemoved() || !player.isAlive()) {
                return;
            }
            player.setData(ModAttachments.ABYSS_RETURN, back);
            AbyssBuilder.ensure(abyss);
            arrive(player, abyss, arrival(), AbyssLayout.ARRIVE_YAW);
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

    /** For commands: down to that floor of THE ABYSS, where OMORI comes to it. */
    public static void sendTo(ServerPlayer player, AbyssLayout.Floor floor) {
        double[] at = arrivalOn(floor);
        sendTo(player, new Vec3(at[0], floor.y + 1, at[1]), (float) at[2]);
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
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound("abyss.ba_roar"), SoundSource.AMBIENT, 1, 0.5F);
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
     * hole (or up the ladder), the screen goes dark as it climbs, and it is on the floor OMORI's ladder leads to, where
     * OMORI's sets it down, facing away from the ladder there. ABBI's own ladder, her gone: a long dark, and OMORI is back
     * at the ENTRANCE's top (as in OMORI).
     */
    public static void climb(ServerPlayer player, BlockPos pos, boolean up) {
        UUID id = player.getUUID();
        if (!isIn(player.level()) || GOING.contains(id) || settling(player)) {
            return;
        }
        AbyssLayout.Transfer way = ladderAt(pos, up);
        if (way == null) {
            return;
        }
        boolean away = way.floor() == AbyssLayout.Floor.FINAL && abbi(player.server) == Abbi.GONE;
        AbyssLayout.Floor to = away ? AbyssLayout.Floor.ENTRANCE : way.to();
        double[] spot;
        if (away) {
            // (Beside the ENTRANCE's ladder down: where one comes up it from the HUB.)
            spot = arrivalOn(AbyssLayout.Floor.ENTRANCE);
            for (AbyssLayout.Transfer t : AbyssLayout.Floor.HUB.map().transfers) {
                if (t.to() == AbyssLayout.Floor.ENTRANCE) {
                    spot = AbyssLayout.arrival(t);
                }
            }
        } else {
            spot = AbyssLayout.arrival(way);
        }
        GOING.add(id);
        int in = away ? AWAY_IN : CLIMB_IN;
        blackout(player, in, away ? AWAY_HOLD : CLIMB_HOLD, away ? AWAY_OUT : CLIMB_OUT);
        ForestStory.fx(player, up ? "abyss_climb_up" : "abyss_climb_down");
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, in + 2, 9,
                false, false));
        for (int i = 0; i < (away ? 10 : 4); i++) {
            float pitch = 0.85F + (i % 4) * 0.06F;
            SkillEffects.later(i * 5, () -> player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    net.minecraft.sounds.SoundEvents.LADDER_STEP, SoundSource.PLAYERS, 0.9F, pitch));
        }
        double[] at = spot;
        SkillEffects.later(in, () -> {
            GOING.remove(id);
            if (player.isRemoved() || !player.isAlive() || !(player.level() instanceof ServerLevel level) || !isIn(level)) {
                return;
            }
            player.teleportTo(level, at[0], to.y + 1, at[1], Double.isNaN(at[2]) ? player.getYRot() : (float) at[2], 0);
            player.setDeltaMovement(Vec3.ZERO);
            player.fallDistance = 0;
            ARRIVED.put(id, level.getGameTime());
            SAFE.put(id, player.position());
        });
    }

    /** The ladder whose hole down is at {@code pos} (or, {@code up}, whose ladder up stands there), or null. */
    @Nullable
    public static AbyssLayout.Transfer ladderAt(BlockPos pos, boolean up) {
        if (!up) {
            // (Anywhere down its hole: from its floor's own blocks to its bottom.)
            for (AbyssLayout.Floor floor : AbyssLayout.Floor.values()) {
                if (pos.getY() <= floor.y && pos.getY() > floor.y - AbyssLayout.HOLE_DEEP) {
                    return AbyssLayout.transferAt(floor, pos.getX(), pos.getZ(), AbyssLayout.Transfer.Kind.HOLE);
                }
            }
            return null;
        }
        AbyssLayout.Floor floor = AbyssLayout.Floor.at(pos.getY());
        if (floor == AbyssLayout.Floor.FINAL) {
            // (ABBI's own, up her lair's north wall: OMORI's leads up to LOWER 4.)
            return floor.map().transfers.isEmpty() ? null : floor.map().transfers.get(0);
        }
        return AbyssLayout.transferAt(floor, pos.getX(), pos.getZ(), AbyssLayout.Transfer.Kind.LADDER);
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
        for (AbyssLayout.Light l : floor.map().lights) {
            double dx = player.getX() - l.x(), dz = player.getZ() - l.z();
            nearest = Math.min(nearest, Math.sqrt(dx * dx + dz * dz));
        }
        if (nearest > AWAY) {
            ASKED.remove(player.getUUID());
        } else if (nearest <= UNDER && Math.abs(player.getY() - (floor.y + 1)) < 1.2 && ForestStory.playing(player) == null
                && ASKED.add(player.getUUID())) {
            ForestStory.beat(player, LIGHT_BEAT);
        }
    }

    // ---------------------------------------------------------------- whirlpools

    /**
     * Stepped on a whirlpool (AbyssBlocks.WHIRLPOOL at {@code pos}): away to its other one, set down on it (as in OMORI);
     * that one doesn't take it again till it has stepped off it.
     */
    public static void whirl(ServerPlayer player, BlockPos pos) {
        UUID id = player.getUUID();
        if (WHIRLED.contains(id) || GOING.contains(id) || settling(player)) {
            return;
        }
        AbyssLayout.Floor floor = AbyssLayout.Floor.top(pos.getY());
        AbyssLayout.Transfer pool = floor == null ? null : AbyssLayout.transferAt(floor, pos.getX(), pos.getZ(), AbyssLayout.Transfer.Kind.POOL);
        if (pool == null) {
            return;
        }
        GOING.add(id);
        blackout(player, WHIRL_IN, WHIRL_HOLD, WHIRL_OUT);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound("something.se.se_bs_drowning"), SoundSource.AMBIENT, 0.8F, 0.7F);
        SkillEffects.later(WHIRL_IN, () -> {
            GOING.remove(id);
            if (player.isRemoved() || !player.isAlive() || !(player.level() instanceof ServerLevel level) || !isIn(level)) {
                return;
            }
            double[] at = AbyssLayout.arrival(pool);
            player.teleportTo(level, at[0], pool.to().y + 1, at[1], player.getYRot(), player.getXRot());
            player.setDeltaMovement(Vec3.ZERO);
            WHIRLED.add(id);
            ARRIVED.put(id, level.getGameTime());
            SAFE.put(id, player.position());
        });
    }

    // ---------------------------------------------------------------- its WATERMELONS

    /** What the WATERMELON at {@code pos} holds, if it is one of THE ABYSS's (an item's or a CHARM's id), else null. */
    @Nullable
    public static String melonHolds(Level level, BlockPos pos) {
        if (!isIn(level)) {
            return null;
        }
        AbyssLayout.Floor floor = AbyssLayout.Floor.top(pos.getY() - 1);
        if (floor == null) {
            return null;
        }
        for (AbyssLayout.Melon m : floor.map().melons) {
            int[] at = AbyssLayout.melonBlock(m);
            if (at[0] == pos.getX() && at[1] == pos.getZ()) {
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
        if (!(event.getEntity() instanceof ServerPlayer player) || !isIn(player.level())) {
            return;
        }
        // Built another way before (or not at all, come here some other way): built now, everyone down there at its ENTRANCE.
        if (player.tickCount % 20 == 5 && built(player.server) < AbyssBuilder.VERSION) {
            renew(player.serverLevel());
            return;
        }
        if (player.isSpectator()) {
            return;
        }
        UUID id = player.getUUID();
        // Where it stands safe now and then; fallen off somehow (into the dark under the floors): back there.
        if (player.tickCount % 10 == 0 && player.onGround()) {
            AbyssLayout.Floor floor = AbyssLayout.Floor.at(player.getY());
            if (Math.abs(player.getY() - (floor.y + 1)) < 0.6 && AbyssLayout.floorAt(floor, player.getBlockX(), player.getBlockZ())) {
                SAFE.put(id, player.position());
            }
        }
        BlockPos under = BlockPos.containing(player.getX(), player.getY() - 0.2, player.getZ());
        boolean onPool = player.level().getBlockState(under).is(AbyssBlocks.WHIRLPOOL.get());
        // On a whirlpool (stood on, moving or not): away. Set down on one: not again till it steps off it.
        if (!onPool) {
            WHIRLED.remove(id);
        } else if (player.onGround()) {
            whirl(player, under);
        }
        // Walked into a ladder up, or into a ladder's hole down (over it, or anywhere down it): up or down a floor. Under a
        // ray of light: asked.
        if (!GOING.contains(id) && !settling(player)) {
            BlockPos feet = player.blockPosition();
            if (player.level().getBlockState(feet).is(AbyssBlocks.LADDER.get())) {
                climb(player, feet, true);
            } else if (hole(player.level().getBlockState(feet))) {
                climb(player, feet, false);
            } else if (hole(player.level().getBlockState(under))) {
                climb(player, under, false);
            } else if (player.tickCount % 5 == 0) {
                underLight(player);
            }
        }
        Vec3 safe = SAFE.get(id);
        if (!GOING.contains(id) && player.getY() < AbyssLayout.Floor.FINAL.y - 14) {
            Vec3 to = safe != null ? safe : arrival();
            player.teleportTo(player.serverLevel(), to.x, to.y, to.z, player.getYRot(), player.getXRot());
            player.setDeltaMovement(Vec3.ZERO);
            player.fallDistance = 0;
        }
    }

    /** Whether that block is of a ladder's hole down (its rim at the floor's height, or what fills it under that). */
    private static boolean hole(net.minecraft.world.level.block.state.BlockState state) {
        return state.is(AbyssBlocks.LADDER_HOLE.get()) || state.is(AbyssBlocks.HOLE_RIM.get());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        GOING.remove(id);
        WHIRLED.remove(id);
        SAFE.remove(id);
        ARRIVED.remove(id);
        ASKED.remove(id);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }

    // ---------------------------------------------------------------- built again; as the first time

    /**
     * THE ABYSS built anew (what was built before cleared, whatever lived there gone: AbyssSpawns puts everyone back),
     * everyone down there set down at its ENTRANCE with the screen dark a moment. Done by itself when it was built another
     * way (an older version of the mod: its floors were other ones), and by /abyss regenerate.
     */
    public static void renew(ServerLevel abyss) {
        MinecraftServer server = abyss.getServer();
        AbyssSpawns.clear(abyss);
        if (built(server) <= 0) {
            // (Never built, or forgotten: as if it had been, so what is there is cleared first.)
            setBuilt(server, 1);
        }
        AbyssBuilder.build(abyss);
        setBuilt(server, AbyssBuilder.VERSION);
        List<ServerPlayer> there = new ArrayList<>(abyss.players());
        for (ServerPlayer player : there) {
            GOING.remove(player.getUUID());
            WHIRLED.remove(player.getUUID());
            ASKED.remove(player.getUUID());
            blackout(player, 0, 20, BLACK_OUT);
            arrive(player, abyss, arrival(), AbyssLayout.ARRIVE_YAW);
            player.setDeltaMovement(Vec3.ZERO);
        }
    }

    /** THE ABYSS as the first time (/abyss reset): ABBI there asleep, her EYE not taken, everything built and living there anew. */
    public static void reset(MinecraftServer server) {
        Data data = data(server);
        data.eyeTaken = false;
        data.setDirty();
        setAbbi(server, Abbi.THERE);
        ServerLevel abyss = server.getLevel(LEVEL);
        if (abyss != null) {
            renew(abyss);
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
        if (abbi != Abbi.GONE) {
            data.eyeTaken = false;
        }
        data.setDirty();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            sync(player);
        }
    }

    /**
     * ABBI back as before she was ever fought (/abyss abbi revive), however she was left: gone (there again, her EYE to be
     * left again), forgiven, beaten with nothing said yet, in the middle of her fight. She hears of it herself (AbbiEntity,
     * wherever she is: by its count, kept with the world), and is there at once if her lair is loaded.
     */
    public static void revive(MinecraftServer server) {
        Data data = data(server);
        data.revived++;
        data.setDirty();
        setAbbi(server, Abbi.THERE);
        ServerLevel abyss = server.getLevel(LEVEL);
        if (abyss != null && built(server) >= AbyssBuilder.VERSION) {
            AbyssSpawns.look(abyss);
        }
    }

    /** How many times ABBI has been brought back by /abyss abbi revive (each ABBI answers each one once). */
    public static int revived(MinecraftServer server) {
        return data(server).revived;
    }

    /** Whether ABBI'S EYE, left where she was, has been taken. */
    public static boolean eyeTaken(MinecraftServer server) {
        return data(server).eyeTaken;
    }

    static void setEyeTaken(MinecraftServer server) {
        Data data = data(server);
        data.eyeTaken = true;
        data.setDirty();
    }

    /** That player's client told ABBI's fate and its own pools of hers (AbbiPools), none of them sinking now. */
    static void sync(ServerPlayer player) {
        sync(player, 0);
    }

    /** ...those of {@code sinking} (their bits) with their TENTACLE sinking into them now: it has just given. */
    static void sync(ServerPlayer player, int sinking) {
        PacketDistributor.sendToPlayer(player, new AbyssStatePayload(abbi(player.server).ordinal(), AbbiPools.mask(player), sinking));
    }

    /** How far THE ABYSS has been built (AbyssBuilder). */
    public static int built(MinecraftServer server) {
        return data(server).built;
    }

    public static void setBuilt(MinecraftServer server, int version) {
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
        boolean eyeTaken;
        int revived;

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data d = new Data();
            d.abbi = tag.getInt("Abbi");
            d.built = tag.getInt("Built");
            d.eyeTaken = tag.getBoolean("EyeTaken");
            d.revived = tag.getInt("Revived");
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putInt("Abbi", abbi);
            tag.putInt("Built", built);
            tag.putBoolean("EyeTaken", eyeTaken);
            tag.putInt("Revived", revived);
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
                for (AbbiEntity abbi : player.serverLevel().getEntitiesOfClass(AbbiEntity.class, player.getBoundingBox().inflate(96))) {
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
