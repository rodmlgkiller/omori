package com.omori.omorimod.battle;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.exp.OmoriLevels;
import com.omori.omorimod.hangman.ModEntities;
import com.omori.omorimod.item.KnifeRules;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.DefeatPayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.whitespace.WhiteSpace;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * An OMORI defeated without its PLOT ARMOR doesn't die: it drops to its knees (dropping some of what it carries and of
 * its EXP, DefeatConfig), its WHITE DOOR comes out of nothing at least 5 blocks away and opens, red hands reach out of
 * it, grab OMORI and drag it in, and it wakes up in WHITE SPACE, in the middle of its room, its HEART and JUICE full and
 * NEUTRAL. Meanwhile nothing hurts it. The door stays open a while (DefeatConfig) for anyone to follow; once OMORI's
 * arrival is over, WHITE SPACE gets a way back to where it fell, open as long, somewhere within 10 blocks of the
 * room's middle. The clients play it all (client/DefeatClient) from {@link DefeatPayload}.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class OmoriDefeat {

    /** Its timeline, in ticks from the blow. */
    public static final int DOOR_APPEARS = 10, DOOR_OPENS = 28, HANDS_OUT = 44, GRAB = 62, DRAG_END = 96, END = 104;
    /** No room for the door: it just goes dark. */
    public static final int END_WITHOUT_DOOR = 70;
    private static final double MIN_DOOR_DISTANCE = 5;
    /** The way back out of WHITE SPACE: within this of the room's middle, not nearer than {@link #EXIT_MIN}. */
    private static final double EXIT_RADIUS = 10, EXIT_MIN = 4;
    /** OMORI's arrival not over after this long: the way back comes anyway. */
    private static final int EXIT_WAIT_LIMIT = 20 * 120;
    private static final String PENDING_TAG = OmoriMod.MOD_ID + ":defeat_pending";

    private record Sequence(ResourceKey<Level> level, long start, Vec3 origin, float yaw, @Nullable UUID door, Vec3 doorPos, float doorYaw) {
    }

    /** Where WHITE SPACE's way back leads, once OMORI's arrival there is over. */
    private record WayBack(ResourceKey<Level> level, Vec3 to, float yaw, long since) {
    }

    private static final Map<UUID, Sequence> ACTIVE = new HashMap<>();
    private static final Map<UUID, WayBack> WAYS_BACK = new HashMap<>();

    private OmoriDefeat() {
    }

    public static boolean active(ServerPlayer player) {
        return ACTIVE.containsKey(player.getUUID());
    }

    // ---------------------------------------------------------------- the blow

    public static void start(ServerPlayer player) {
        if (active(player) || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();
        player.setHealth(Math.max(1, player.getHealth()));
        player.stopRiding();
        player.closeContainer();
        player.stopUsingItem();
        player.setSprinting(false);
        player.clearFire();
        player.setDeltaMovement(Vec3.ZERO);
        dropLosses(player);
        Vec3 origin = player.position();
        Vec3 spot = doorSpot(level, player);
        UUID doorId = null;
        float doorYaw = 0;
        float yaw = player.getYRot();
        if (spot != null) {
            // The door faces OMORI; OMORI turns to it.
            doorYaw = yawTowards(spot, origin);
            yaw = yawTowards(origin, spot);
            WhiteDoorEntity door = ModEntities.WHITE_DOOR.get().create(level);
            if (door != null) {
                door.moveTo(spot.x, spot.y, spot.z, doorYaw, 0);
                door.setYHeadRot(doorYaw);
                door.schedule(now + DOOR_APPEARS, now + DOOR_OPENS, now + DOOR_OPENS + DefeatConfig.doorOpenTicks());
                level.addFreshEntity(door);
                doorId = door.getUUID();
            }
        }
        player.connection.teleport(origin.x, origin.y, origin.z, yaw, 15);
        Sequence sequence = new Sequence(level.dimension(), now, origin, yaw, doorId, spot == null ? origin : spot, doorYaw);
        ACTIVE.put(player.getUUID(), sequence);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new DefeatPayload(player.getId(), true, now, origin, spot != null, sequence.doorPos, doorYaw));
    }

    /** {@code from}'s yaw to look at {@code to} (Minecraft's: 0 south, 90 west). */
    private static float yawTowards(Vec3 from, Vec3 to) {
        return (float) Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z));
    }

    /**
     * Where the door comes: at least {@link #MIN_DOOR_DISTANCE} blocks away, standing on something, room for it, in sight
     * (and a clear way there), as much in front of OMORI as can be; then anywhere in that ring.
     */
    @Nullable
    private static Vec3 doorSpot(ServerLevel level, ServerPlayer player) {
        Vec3 eye = player.getEyePosition(), feet = player.position();
        for (int pass = 0; pass < 2; pass++) {
            for (double distance : new double[]{6, 5.5, 7, 5, 8, 9}) {
                for (int a = 0; a < 16; a++) {
                    double angle = Math.toRadians(player.getYRot() + (a + 1) / 2 * 22.5 * (a % 2 == 0 ? 1 : -1));
                    double x = feet.x - Math.sin(angle) * distance, z = feet.z + Math.cos(angle) * distance;
                    for (int dy : new int[]{0, 1, -1, 2, -2, 3, -3}) {
                        BlockPos p = BlockPos.containing(x, feet.y + dy, z);
                        Vec3 spot = new Vec3(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
                        if (spot.distanceTo(feet) < MIN_DOOR_DISTANCE - 0.01 || !standing(level, p)) {
                            continue;
                        }
                        if (pass == 0 && (!clear(level, player, eye, spot.add(0, 1.4, 0)) || !clear(level, player, feet.add(0, 0.6, 0), spot.add(0, 0.6, 0)))) {
                            continue;
                        }
                        return spot;
                    }
                }
            }
        }
        return null;
    }

    private static boolean standing(ServerLevel level, BlockPos p) {
        return level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)
                && level.noCollision(new AABB(p.getX() + 0.1, p.getY(), p.getZ() + 0.1, p.getX() + 0.9, p.getY() + 2.8, p.getZ() + 0.9))
                && level.getFluidState(p).isEmpty() && level.getFluidState(p.above()).isEmpty();
    }

    private static boolean clear(ServerLevel level, ServerPlayer player, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
    }

    // ---------------------------------------------------------------- what it loses

    /**
     * Some of what it carries (Minecraft's and other mods' things first, then this mod's; never the SHINY KNIFE; armor only
     * if DefeatConfig says so) and of its OMORI EXP, as orbs, where it falls.
     */
    static void dropLosses(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < inventory.items.size(); i++) slots.add(i);
        slots.add(Inventory.SLOT_OFFHAND);
        if (DefeatConfig.dropArmor()) {
            for (int i = 0; i < inventory.armor.size(); i++) slots.add(inventory.items.size() + i);
        }
        slots.removeIf(slot -> inventory.getItem(slot).isEmpty() || KnifeRules.isKnife(inventory.getItem(slot)));
        int carried = slots.stream().mapToInt(slot -> inventory.getItem(slot).getCount()).sum();
        int toDrop = DefeatConfig.itemsLost().of(carried);
        Collections.shuffle(slots, new java.util.Random(player.getRandom().nextLong()));
        // (Stable: the shuffle stays within each group.)
        slots.sort((a, b) -> Boolean.compare(ours(inventory.getItem(a)), ours(inventory.getItem(b))));
        for (int slot : slots) {
            if (toDrop <= 0) break;
            ItemStack stack = inventory.getItem(slot);
            int take = Math.min(stack.getCount(), toDrop);
            ItemStack dropped = stack.split(take);
            inventory.setChanged();
            player.drop(dropped, true, false);
            toDrop -= take;
        }
        int total = OmoriExp.getTotal(player);
        int lost = DefeatConfig.expLost().of(total);
        if (DefeatConfig.keepLevel()) {
            lost = Math.min(lost, total - OmoriLevels.totalFor(OmoriExp.getLevel(player)));
        }
        if (lost > 0) {
            OmoriExp.setTotalAndSync(player, total - lost);
            ExperienceOrb.award(player.serverLevel(), player.position().add(0, 0.5, 0), lost);
        }
    }

    private static boolean ours(ItemStack stack) {
        return OmoriMod.MOD_ID.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace());
    }

    // ---------------------------------------------------------------- meanwhile

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        for (Iterator<Map.Entry<UUID, Sequence>> it = ACTIVE.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Sequence> entry = it.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            Sequence s = entry.getValue();
            if (player == null) {
                it.remove();
                continue;
            }
            if (player.level().dimension() != s.level) {
                it.remove();
                PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, DefeatPayload.over(player.getId()));
                continue;
            }
            long t = player.level().getGameTime() - s.start;
            player.setDeltaMovement(Vec3.ZERO);
            player.fallDistance = 0;
            if (t < GRAB && player.position().distanceToSqr(s.origin) > 0.09) {
                // Kept on its knees where it fell (its client drags it along later, see client/DefeatClient).
                player.connection.teleport(s.origin.x, s.origin.y, s.origin.z, s.yaw, player.getXRot());
            }
            if (s.door != null && t == HANDS_OUT) {
                player.level().playSound(null, s.doorPos.x, s.doorPos.y + 1.2, s.doorPos.z, ModSounds.DEFEAT_RED_HANDS.get(),
                        SoundSource.NEUTRAL, 1, 1);
            }
            if (t >= (s.door != null ? END : END_WITHOUT_DOOR)) {
                it.remove();
                finish(player, s);
            }
        }
        // WHITE SPACE's way back, for whoever's arrival never said it was over.
        for (Iterator<Map.Entry<UUID, WayBack>> it = WAYS_BACK.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, WayBack> entry = it.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null || !WhiteSpace.isIn(player.level())) {
                it.remove();
            } else if (player.level().getGameTime() - entry.getValue().since > EXIT_WAIT_LIMIT) {
                it.remove();
                openWayBack(player, entry.getValue());
            }
        }
    }

    /** Skipped (its skip button): straight to WHITE SPACE. */
    public static void skip(ServerPlayer player) {
        Sequence s = ACTIVE.remove(player.getUUID());
        if (s != null) {
            finish(player, s);
        }
    }

    /** Through the door: WHITE SPACE, everything as new. */
    private static void finish(ServerPlayer player, Sequence s) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, DefeatPayload.over(player.getId()));
        restore(player);
        WhiteSpace.send(player);
        Vec3 back = s.origin;
        float backYaw = s.yaw;
        if (s.door != null && player.server.getLevel(s.level) instanceof ServerLevel level
                && level.getEntity(s.door) instanceof WhiteDoorEntity door) {
            back = door.front(1.6);
            backYaw = door.getYRot();
        }
        WAYS_BACK.put(player.getUUID(), new WayBack(s.level, back, backYaw, player.level().getGameTime()));
        if (!JuiceUtil.isOmori(player)) {
            introDone(player);
        }
    }

    /** HEART and JUICE full, NEUTRAL, nothing harmful on it. */
    private static void restore(ServerPlayer player) {
        player.setHealth(player.getMaxHealth());
        Juice juice = JuiceUtil.get(player);
        JuiceUtil.setAndSync(player, juice.withCurrent(juice.max()));
        EmotionUtil.setAndSync(player, Emotion.NEUTRAL);
        player.clearFire();
        player.setAirSupply(player.getMaxAirSupply());
        for (MobEffectInstance effect : new ArrayList<>(player.getActiveEffects())) {
            if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                player.removeEffect(effect.getEffect());
            }
        }
    }

    /** OMORI's arrival in WHITE SPACE is over (played or skipped): its way back. */
    public static void introDone(ServerPlayer player) {
        WayBack way = WAYS_BACK.remove(player.getUUID());
        if (way != null && WhiteSpace.isIn(player.level())) {
            openWayBack(player, way);
        }
    }

    /** WHITE SPACE's way back to where it fell: somewhere within 10 blocks of the room's middle, facing it. */
    private static void openWayBack(ServerPlayer player, WayBack way) {
        ServerLevel level = player.serverLevel();
        Vec3 middle = WhiteSpace.SPAWN;
        java.util.Random random = new java.util.Random(player.getRandom().nextLong());
        Vec3 spot = null;
        for (int i = 0; i < 60 && spot == null; i++) {
            double angle = random.nextDouble() * Math.PI * 2, distance = EXIT_MIN + random.nextDouble() * (EXIT_RADIUS - EXIT_MIN);
            BlockPos p = BlockPos.containing(middle.x + Math.cos(angle) * distance, middle.y, middle.z + Math.sin(angle) * distance);
            if (standing(level, p) && clearOfTheRoom(level, p)) {
                spot = new Vec3(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            }
        }
        if (spot == null) {
            spot = middle.add(0, 0, EXIT_RADIUS * 0.7);
        }
        WhiteDoorEntity door = ModEntities.WHITE_DOOR.get().create(level);
        if (door == null) {
            return;
        }
        float yaw = yawTowards(spot, middle);
        long now = level.getGameTime();
        door.moveTo(spot.x, spot.y, spot.z, yaw, 0);
        door.setYHeadRot(yaw);
        door.schedule(now + 10, now + 28, now + 28 + DefeatConfig.doorOpenTicks());
        door.leadTo(way.level, way.to, way.yaw);
        level.addFreshEntity(door);
    }

    /** Not on OMORI's room's things (nor right next to them). */
    private static boolean clearOfTheRoom(ServerLevel level, BlockPos p) {
        for (BlockPos q : BlockPos.betweenClosed(p.offset(-1, 0, -1), p.offset(1, 3, 1))) {
            if (!level.getBlockState(q).isAir()) {
                return false;
            }
        }
        return true;
    }

    /** Someone just came out of a door here: not straight back in. */
    public static void cameOut(ServerPlayer player, ServerLevel level) {
        for (WhiteDoorEntity door : level.getEntitiesOfClass(WhiteDoorEntity.class, player.getBoundingBox().inflate(4))) {
            door.cameOut(player);
        }
    }

    static void cameOutOfExit(ServerPlayer player) {
        cameOut(player, player.serverLevel());
    }

    /** On its knees, it picks nothing up (what it just dropped stays there). */
    @SubscribeEvent
    public static void onItemPickup(net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent.Pre event) {
        if (event.getPlayer() instanceof ServerPlayer player && active(player)) {
            event.setCanPickup(net.neoforged.neoforge.common.util.TriState.FALSE);
        }
    }

    @SubscribeEvent
    public static void onXpPickup(net.neoforged.neoforge.event.entity.player.PlayerXpEvent.PickupXp event) {
        if (event.getEntity() instanceof ServerPlayer player && active(player)) {
            event.setCanceled(true);
        }
    }

    // ---------------------------------------------------------------- leaving, dying

    /** Left the game while being taken: it wakes up in WHITE SPACE when it is back. */
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && ACTIVE.remove(player.getUUID()) != null) {
            restore(player);
            player.getPersistentData().putBoolean(PENDING_TAG, true);
        }
        WAYS_BACK.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getPersistentData().getBoolean(PENDING_TAG)) {
            player.getPersistentData().remove(PENDING_TAG);
            WhiteSpace.send(player);
        }
    }

    /** Killed through everything meanwhile (/kill, the void): no more of it. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        // (Anything else is turned away by PlotArmor.)
        if (event.getEntity() instanceof ServerPlayer player && event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)
                && ACTIVE.remove(player.getUUID()) != null) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, DefeatPayload.over(player.getId()));
        }
    }

    /** For tests: the game time it started, or -1. */
    public static long startedAt(ServerPlayer player) {
        Sequence s = ACTIVE.get(player.getUUID());
        return s == null ? -1 : s.start;
    }

    /** Ease in and out, 0 to 1. */
    public static float ease(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }
}
