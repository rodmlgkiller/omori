package com.omori.omorimod.battle;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.exp.OmoriLevels;
import com.omori.omorimod.hangman.ModEntities;
import com.omori.omorimod.item.KeptItems;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.message.OverheadText;
import com.omori.omorimod.network.DefeatPayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.whitespace.WhiteSpace;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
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
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * An OMORI defeated without its PLOT ARMOR doesn't die: it drops to its knees, its hands on the ground, its head
 * hanging (off its feet, once it has come down to the ground under it; dropping some of what it carries and of its EXP,
 * DefeatConfig); its WHITE DOOR comes out of nothing before it at least 5 blocks away (wherever it is, room for it or
 * not); OMORI lifts its head to it and it opens, a red hand reaches out of it, takes OMORI by its left hand and yanks
 * it off its feet and in; and it wakes up in WHITE SPACE, in the middle of its room, part of its HEART and JUICE
 * back (DefeatConfig), NEUTRAL. Meanwhile nothing hurts it. The door stays open a while (DefeatConfig) for anyone to
 * follow; once OMORI's arrival is over, WHITE SPACE gets a way back to where it fell, open as long, somewhere within 10 blocks of the
 * room's middle, for whoever followed it (never OMORI itself: it leaves WHITE SPACE its own way).
 * /kill takes it the same way. Falling into the void instead, its door shows up at once lying right under it (the way
 * it was going its top), OMORI falls straight down into it (whatever way it was going no longer taking it anywhere) arms
 * up, and it all goes where it last stood (its things, the way back).
 * The clients play it all (client/DefeatClient) from {@link DefeatPayload}.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class OmoriDefeat {

    /** Its timeline, in ticks from the blow. */
    public static final int DOOR_APPEARS = 10, DOOR_OPENS = 28, HANDS_OUT = 44, GRAB = 54, DRAG_END = 60, END = 68;
    /** No door after all (it could not be made): it just goes dark. */
    public static final int END_WITHOUT_DOOR = 70;
    /**
     * Falling into the void: the door shows up lying right under it at once and opens (FALL_OPENS); OMORI falls on
     * straight down (never slowed down, nothing taking it sideways) and is in it after at most FALL_MOST ticks (where it
     * will be by then, or above the void that would take the door itself); all dark FALL_AFTER ticks later.
     */
    public static final int FALL_OPENS = 2, FALL_MOST = 30, FALL_AFTER = 10;
    /**
     * Defeated in WHITE SPACE itself (no going back to it): on one knee, hurt, nothing can take its last HEART, pushing
     * away the players around it; "OMORI did not succumb." over it (STAND_SAYS); it gets up (STAND_RISES) with part of its
     * HEART and JUICE back (STAND_END, DefeatConfig).
     */
    public static final int STAND_SAYS = 12, STAND_RISES = 60, STAND_END = 74;
    /**
     * STAB from its menu (OmoriSource common event 174, "Stab: Animation", 3 of its frames a tick): it draws its knife
     * (STAB_DRAWN), holds it (until STAB_GRIP), grips it with both hands, stabs itself (STAB_HIT, GEN_stab; the music
     * stops), sinks to its knees (STAB_KNEES), slumps further over them (from STAB_SLUMPS), goes over onto its face
     * (STAB_DOWN to STAB_LYING: slowly, no sudden drop) and lies there; the dark comes over it (STAB_DARKENS, all black by
     * STAB_BLACK); at STAB_END it is in WHITE SPACE (no arrival): RISE, black a moment, the dark lifts (by RISE_LIGHT), it
     * lies there a while, pushes itself up onto its hands and knees (RISE_UP to RISE_FOURS), gets its breath, onto one
     * knee (RISE_KNEE to RISE_KNEE_DONE), and up (RISE_STANDS to RISE_STOOD, its back straightening last), RISE_END.
     */
    public static final int STAB_DRAWN = 30, STAB_GRIP = 84, STAB_HIT = 98, STAB_KNEES = 102, STAB_SLUMPS = 116, STAB_DOWN = 126,
            STAB_LYING = 146, STAB_DARKENS = 180, STAB_BLACK = 240, STAB_END = 250;
    public static final int RISE_LIGHT = 36, RISE_UP = 56, RISE_FOURS = 76, RISE_KNEE = 80, RISE_KNEE_DONE = 94, RISE_STANDS = 92,
            RISE_STOOD = 110, RISE_END = 116;
    /** STAB is there for an OMORI this long out of combat. */
    public static final int STAB_CALM_TICKS = 40 * 20;
    /** Whoever was after a taken OMORI forgets it, this far around it. */
    private static final double FORGET_RADIUS = 48;
    /** The players it pushes away: within this, every few ticks. */
    private static final double STAND_PUSH_RADIUS = 2.5;
    private static final int STAND_PUSH_EVERY = 4;
    /** The lying door never lower than this under the world's bottom (the void takes what goes 64 under it). */
    private static final double FALL_DOOR_LOWEST = 58;
    /** This far under the world's bottom, an OMORI is falling into the void. */
    private static final double VOID_BELOW = 6;
    private static final double MIN_DOOR_DISTANCE = 5;
    /** The way back out of WHITE SPACE: within this of the room's middle, not nearer than {@link #EXIT_MIN}. */
    private static final double EXIT_RADIUS = 10, EXIT_MIN = 4;
    /** OMORI's arrival not over after this long: the way back comes anyway. */
    private static final int EXIT_WAIT_LIMIT = 20 * 120;
    private static final String PENDING_TAG = OmoriMod.MOD_ID + ":defeat_pending";
    public static final String DID_NOT_SUCCUMB = "battle." + OmoriMod.MOD_ID + ".did_not_succumb";

    private record Sequence(ResourceKey<Level> level, long start, Vec3 origin, float yaw, @Nullable UUID door, Vec3 doorPos, float doorYaw,
                            DefeatKind kind, int fallIn) {

        int end() {
            return switch (kind) {
                case STAND -> STAND_END;
                case FALL -> fallIn + FALL_AFTER;
                case STAB -> STAB_END;
                case RISE -> RISE_END;
                case GROUND -> door != null ? END : END_WITHOUT_DOOR;
            };
        }

        boolean fall() {
            return kind == DefeatKind.FALL;
        }

        boolean stand() {
            return kind == DefeatKind.STAND;
        }
    }

    /** Where each player last stood on something (where falling into the void takes it back, and its things go). */
    private record Ground(ResourceKey<Level> level, Vec3 at, float yaw) {
    }

    private static final Map<UUID, Ground> LAST_GROUND = new HashMap<>();
    /** Where each player was last tick, and how it moved since the one before (the way it falls into the void). */
    private static final Map<UUID, Vec3> LAST_POSITION = new HashMap<>(), LAST_MOTION = new HashMap<>();
    /** The way each player's body faces, as its own client shows it (BodyYawPayload): where its door comes, before it. */
    private static final Map<UUID, Float> BODY_YAW = new HashMap<>();

    /** BodyYawPayload: the way {@code player}'s body faces now, as its client shows it. */
    public static void bodyYaw(ServerPlayer player, float yaw) {
        BODY_YAW.put(player.getUUID(), yaw);
    }

    /** The way {@code player}'s body faces: as its client shows it (or as the server reckons it, not told yet). */
    private static float bodyYaw(ServerPlayer player) {
        return BODY_YAW.getOrDefault(player.getUUID(), player.yBodyRot);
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

    /** Whether a player is being taken, as its client knows (set by client/DefeatClient). */
    public static java.util.function.Predicate<net.minecraft.world.entity.player.Player> clientTaken = player -> false;

    /** Whether a player is being taken now, on either side: EXP doesn't fly to it (ExperienceOrbMixin). */
    public static boolean taken(net.minecraft.world.entity.player.Player player) {
        return player instanceof ServerPlayer serverPlayer ? active(serverPlayer) : clientTaken.test(player);
    }

    // ---------------------------------------------------------------- the blow

    /** Whether it is falling into the void (under the world's bottom). */
    public static boolean belowWorld(ServerPlayer player) {
        return player.getY() < player.level().getMinBuildHeight() - VOID_BELOW;
    }

    /** Defeated: falling into the void, its door under it; else on its knees, its door coming. */
    public static void start(ServerPlayer player) {
        if (player instanceof com.omori.omorimod.twoside.MirrorOmori mirror) {
            // (No red hand comes for that one: glass.)
            mirror.shatters();
            return;
        }
        if (active(player) || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        player.setHealth(Math.max(com.omori.omorimod.stats.AsItComes.last(player), player.getHealth()));
        player.stopRiding();
        player.closeContainer();
        player.stopUsingItem();
        player.setSprinting(false);
        player.clearFire();
        // (In one of BLACK SPACE's segments: not gone through, to be done again.)
        com.omori.omorimod.blackspace.BlackSpace.died(player);
        if (WhiteSpace.isIn(level)) {
            standInWhiteSpace(player, level);
        } else if (belowWorld(player)) {
            startFall(player, level);
        } else {
            startOnTheGround(player, level);
        }
    }

    /** In WHITE SPACE already: it doesn't go anywhere, it gets up again (STAND_*). Nothing lost. */
    private static void standInWhiteSpace(ServerPlayer player, ServerLevel level) {
        long now = level.getGameTime();
        player.setDeltaMovement(Vec3.ZERO);
        // (Up in the air: on one knee once it comes down, where it lands.)
        Vec3 landed = landing(level, player), origin = landed != null ? landed : player.position();
        Sequence sequence = new Sequence(level.dimension(), now, origin, player.getYRot(), null, origin, 0, DefeatKind.STAND, 0);
        ACTIVE.put(player.getUUID(), sequence);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new DefeatPayload(player.getId(), true, now, origin, false, origin, 0, DefeatKind.STAND, 0));
    }

    /** On one knee: "OMORI did not succumb." over it, the players around it pushed away. */
    private static void stand(ServerPlayer player, Sequence s, long t) {
        if (t == STAND_SAYS) {
            OverheadText.say(player, DID_NOT_SUCCUMB, STAND_RISES - STAND_SAYS);
            OmoriMessages.show(player, Component.translatable(DID_NOT_SUCCUMB));
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.DEFEAT_HEARTBEAT.get(), SoundSource.PLAYERS, 1, 1);
        }
        if (t >= STAND_RISES || t % STAND_PUSH_EVERY != 0) {
            return;
        }
        for (ServerPlayer other : List.copyOf(player.serverLevel().players())) {
            if (other == player || other.isSpectator() || other.distanceTo(player) >= STAND_PUSH_RADIUS) {
                continue;
            }
            Vec3 away = other.position().subtract(player.position()).multiply(1, 0, 1);
            if (away.lengthSqr() < 1e-4) {
                away = Vec3.directionFromRotation(0, player.getYRot());
            }
            // (knockback pushes away from the point it is given.)
            other.knockback(0.55, -away.x, -away.z);
            other.hurtMarked = true;
        }
    }

    /** Whether {@code player} can STAB itself now: an OMORI long enough out of combat, not taken, not in WHITE SPACE. */
    public static boolean canStab(ServerPlayer player) {
        // (BLACK SPACE's CAT DISSECTION: there it is the way out, at any time.)
        return JuiceUtil.isOmori(player) && !active(player) && !WhiteSpace.isIn(player.level()) && player.isAlive()
                && (OmoriBattle.ticksOutOfCombat(player) >= STAB_CALM_TICKS || com.omori.omorimod.blackspace.BlackSpace.stabWayOut(player));
    }

    /**
     * STAB, its own OMORI chosen as its target (its menu): it stabs itself, falls, WHITE SPACE, it gets up there. Its
     * "Mari?" goes back to her picnic at once, with her glitch, without a word.
     */
    public static void stab(ServerPlayer player) {
        if (!canStab(player) || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        com.omori.omorimod.headspace.MariStory.backToPicnic(player);
        if (!com.omori.omorimod.blackspace.BlackSpace.stabWayOut(player)) {
            com.omori.omorimod.blackspace.BlackSpace.died(player);
        }
        player.stopRiding();
        player.closeContainer();
        player.stopUsingItem();
        player.setSprinting(false);
        player.setDeltaMovement(Vec3.ZERO);
        long now = level.getGameTime();
        Vec3 landed = landing(level, player), origin = landed != null ? landed : player.position();
        Sequence sequence = new Sequence(level.dimension(), now, origin, player.getYRot(), null, origin, 0, DefeatKind.STAB, 0);
        ACTIVE.put(player.getUUID(), sequence);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new DefeatPayload(player.getId(), true, now, origin, false, origin, 0, DefeatKind.STAB, 0));
    }

    /** Stabbed itself: to WHITE SPACE (no arrival), where it gets up off the floor (RISE). */
    private static Sequence afterStab(ServerPlayer player) {
        if (com.omori.omorimod.blackspace.BlackSpace.stabWayOut(player)) {
            // (CAT DISSECTION's way out: back in BLACK SPACE's room, getting up there.)
            com.omori.omorimod.blackspace.BlackSpace.stabbedOut(player);
        } else {
            WhiteSpace.skipNextArrival(player);
            WhiteSpace.send(player);
        }
        long now = player.level().getGameTime();
        Vec3 at = player.position();
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new DefeatPayload(player.getId(), true, now, at, false, at, 0, DefeatKind.RISE, 0));
        return new Sequence(player.level().dimension(), now, at, player.getYRot(), null, at, 0, DefeatKind.RISE, 0);
    }

    /**
     * On the ground: its door always comes, wherever it is (see {@link #doorSpot}). Off its feet (mid-jump, thrown up) it
     * falls to the ground under it first, as anything would (its client lets it fall, see client/DefeatClient), and it all
     * happens there; with no ground under it at all, its door comes lying under it as it falls ({@link #startFall}).
     */
    private static void startOnTheGround(ServerPlayer player, ServerLevel level) {
        Vec3 origin = landing(level, player);
        if (origin == null) {
            startFall(player, level);
            return;
        }
        long now = level.getGameTime();
        KNEES_DOWN.remove(player.getUUID());
        player.setDeltaMovement(0, Math.min(0, player.getDeltaMovement().y), 0);
        dropLosses(player, null);
        Vec3 spot = doorSpot(level, player, origin);
        UUID doorId = null;
        // The door faces OMORI; OMORI turns to it.
        float doorYaw = yawTowards(spot, origin), yaw = yawTowards(origin, spot);
        WhiteDoorEntity door = ModEntities.WHITE_DOOR.get().create(level);
        if (door != null) {
            door.moveTo(spot.x, spot.y, spot.z, doorYaw, 0);
            door.setYHeadRot(doorYaw);
            door.schedule(now + DOOR_APPEARS, now + DOOR_OPENS, now + DOOR_OPENS + DefeatConfig.doorOpenTicks());
            door.cameFor(player.getUUID());
            level.addFreshEntity(door);
            doorId = door.getUUID();
        }
        // (Turned to it where it is: still up in the air, if it was, falling.)
        player.connection.teleport(player.getX(), player.getY(), player.getZ(), yaw, 15);
        Sequence sequence = new Sequence(level.dimension(), now, origin, yaw, doorId, spot, doorYaw, DefeatKind.GROUND, 0);
        ACTIVE.put(player.getUUID(), sequence);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new DefeatPayload(player.getId(), true, now, origin, doorId != null, spot, doorYaw, DefeatKind.GROUND, 0));
    }

    /** Where it comes down falling straight down (where it stands, on the ground), or null: nothing under it (the void). */
    @Nullable
    private static Vec3 landing(ServerLevel level, ServerPlayer player) {
        Vec3 feet = player.position();
        if (player.onGround()) {
            return feet;
        }
        HitResult under = level.clip(new ClipContext(feet, new Vec3(feet.x, level.getMinBuildHeight() - 1, feet.z),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return under.getType() == HitResult.Type.MISS ? null : new Vec3(feet.x, under.getLocation().y, feet.z);
    }

    /**
     * Falling into the void: its WHITE DOOR shows up at once lying under it (its doorway up, its top the way OMORI was
     * going), opens, and OMORI falls into it, arms up. What it drops goes where it last stood.
     */
    private static void startFall(ServerPlayer player, ServerLevel level) {
        long now = level.getGameTime();
        Ground ground = lastGround(player, level);
        dropLosses(player, ground.at);
        Vec3 origin = player.position();
        FELL_IN.remove(player.getUUID());
        // The way it went in its last tick, as its own client told it, one of its ticks at a time. (What the server saw it
        // move in a tick of its own is now and then two of its client's ticks together: its door then came where something
        // falling twice as fast would be, and it got there a third of a second after it was told to, in the dark.)
        Vec3 told = player.getKnownMovement();
        Vec3 moved = told.lengthSqr() > 1e-8 ? told : LAST_MOTION.getOrDefault(player.getUUID(), Vec3.ZERO);
        Vec3 heading = moved.multiply(1, 0, 1);
        float yaw = heading.lengthSqr() > 1e-4 ? yawTowards(Vec3.ZERO, heading) : player.getYRot();
        // In free fall from here on: its KITE, if it was floating down under it, folded away (headspace/Kite keeps it so
        // while it is being taken). Held up, it never got to its door: that comes where a free fall takes it.
        com.omori.omorimod.headspace.Kite.foldNow(player);
        // Where it will be, falling straight down from where it is (its client keeps it from going on sideways, see
        // client/DefeatClient; gravity pulls it, the air slows it), when it gets low enough or after FALL_MOST ticks: the
        // door there, right under it. (Gravity as the game applies it: all but none to what falls slowly by a potion.)
        double lowest = level.getMinBuildHeight() - FALL_DOOR_LOWEST, gravity = player.getGravity();
        if (player.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING)) {
            gravity = Math.min(gravity, 0.01);
        }
        double fall = (moved.y - gravity) * 0.98;
        Vec3 spot = origin;
        int fallIn = 0;
        while (fallIn < FALL_MOST && (fallIn == 0 || spot.y > lowest)) {
            spot = spot.add(0, fall, 0);
            fall = (fall - gravity) * 0.98;
            fallIn++;
        }
        WhiteDoorEntity door = ModEntities.WHITE_DOOR.get().create(level);
        UUID doorId = null;
        if (door != null) {
            door.setLying(true);
            door.moveTo(spot.x, spot.y, spot.z, yaw, 0);
            door.setYHeadRot(yaw);
            door.schedule(now, now + FALL_OPENS, now + FALL_OPENS + DefeatConfig.doorOpenTicks());
            door.cameFor(player.getUUID());
            level.addFreshEntity(door);
            doorId = door.getUUID();
        }
        player.fallDistance = 0;
        Sequence sequence = new Sequence(level.dimension(), now, origin, yaw, doorId, spot, yaw, DefeatKind.FALL, fallIn);
        ACTIVE.put(player.getUUID(), sequence);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new DefeatPayload(player.getId(), true, now, origin, door != null, spot, yaw, DefeatKind.FALL, fallIn));
    }

    /** Nothing is after a taken OMORI: whatever had it as its target forgets it (angry ones calm down). */
    private static void forgottenBy(ServerPlayer player) {
        for (net.minecraft.world.entity.Mob mob : player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class,
                player.getBoundingBox().inflate(FORGET_RADIUS), mob -> mob.getTarget() == player)) {
            mob.setTarget(null);
            if (mob instanceof net.minecraft.world.entity.NeutralMob neutral) {
                neutral.stopBeingAngry();
            }
        }
    }

    /** Nor can anything take a taken OMORI as its target meanwhile. */
    @SubscribeEvent
    public static void onChangeTarget(net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof ServerPlayer player && active(player)) {
            event.setCanceled(true);
        }
    }

    /** Where it last stood in this dimension (or, never there yet, the dimension's spawn). */
    private static Ground lastGround(ServerPlayer player, ServerLevel level) {
        Ground ground = LAST_GROUND.get(player.getUUID());
        if (ground != null && ground.level == level.dimension()) {
            return ground;
        }
        BlockPos spawn = level.getSharedSpawnPos();
        return new Ground(level.dimension(), Vec3.atBottomCenterOf(level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, spawn)),
                level.getSharedSpawnAngle());
    }

    /** {@code from}'s yaw to look at {@code to} (Minecraft's: 0 south, 90 west). */
    private static float yawTowards(Vec3 from, Vec3 to) {
        return (float) Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z));
    }

    /**
     * Where the door comes, OMORI on the ground at {@code feet}: at least {@link #MIN_DOOR_DISTANCE} blocks away, standing
     * on something, room for it, in sight (and a clear way there), as much in front of OMORI (the way its body faces, not
     * where it looks) as can be; then anywhere in that ring standing on something; then anywhere in it with room for it;
     * and walled in with no room anywhere, just in front of it all the same (it is OMORI's door: it comes wherever OMORI
     * is).
     */
    private static Vec3 doorSpot(ServerLevel level, ServerPlayer player, Vec3 feet) {
        Vec3 eye = feet.add(0, player.getEyeHeight(), 0);
        for (int pass = 0; pass < 3; pass++) {
            for (double distance : new double[]{6, 5.5, 7, 5, 8, 9}) {
                for (int a = 0; a < 16; a++) {
                    double angle = Math.toRadians(bodyYaw(player) + (a + 1) / 2 * 22.5 * (a % 2 == 0 ? 1 : -1));
                    double x = feet.x - Math.sin(angle) * distance, z = feet.z + Math.cos(angle) * distance;
                    for (int dy : new int[]{0, 1, -1, 2, -2, 3, -3}) {
                        BlockPos p = BlockPos.containing(x, feet.y + dy, z);
                        Vec3 spot = new Vec3(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
                        if (spot.distanceTo(feet) < MIN_DOOR_DISTANCE - 0.01 || !(pass < 2 ? standing(level, p) : room(level, p))) {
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
        Vec3 ahead = Vec3.directionFromRotation(0, bodyYaw(player));
        return new Vec3(feet.x + ahead.x * MIN_DOOR_DISTANCE, feet.y, feet.z + ahead.z * MIN_DOOR_DISTANCE);
    }

    private static boolean standing(ServerLevel level, BlockPos p) {
        return level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP) && room(level, p)
                && level.getFluidState(p).isEmpty() && level.getFluidState(p.above()).isEmpty();
    }

    /** Room for the door (standing on something or not). */
    private static boolean room(ServerLevel level, BlockPos p) {
        return level.noCollision(new AABB(p.getX() + 0.1, p.getY(), p.getZ() + 0.1, p.getX() + 0.9, p.getY() + 2.8, p.getZ() + 0.9));
    }

    private static boolean clear(ServerLevel level, ServerPlayer player, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
    }

    // ---------------------------------------------------------------- what it loses

    /**
     * Some of what it carries (Minecraft's and other mods' things first, then this mod's; never what it never lets go of:
     * its SHINY KNIFE, its equipped REMOTE EXECUTOR, LOST DATA (item/KeptItems); nor what it wears) and of its OMORI EXP,
     * as orbs: where it falls, or {@code at} (falling into the void: where it last stood).
     */
    static void dropLosses(ServerPlayer player, @Nullable Vec3 at) {
        Losses losses = takeLosses(player);
        // Lost to a fear (drowning, the dark, spiders): out of a black door lying over where it was taken from, the
        // user's, 2026-12-26.
        com.omori.omorimod.whitespace.ReturnPoint taken = player.getData(com.omori.omorimod.ModAttachments.FEAR_ARENA_RETURN);
        if (com.omori.omorimod.fear.FearArena.isIn(player.level()) && taken.known()
                && !taken.dimension().equals(com.omori.omorimod.fear.FearArena.LEVEL) && player.server.getLevel(taken.dimension()) != null) {
            BlackDoorSpit.spit(player.server, taken, losses, true);
            return;
        }
        for (ItemStack dropped : losses.items()) {
            if (at == null) {
                // (Dropped defeated by damage: never taken by a PASSIVE CLEANUP, the user's. What falls with it into the void can be.)
                net.minecraft.world.entity.item.ItemEntity item = player.drop(dropped, true, false);
                if (item != null) {
                    com.omori.omorimod.tvgirl.PassiveCleanup.keep(item);
                }
            } else {
                net.minecraft.world.entity.item.ItemEntity item = new net.minecraft.world.entity.item.ItemEntity(player.serverLevel(), at.x, at.y + 0.5, at.z, dropped);
                item.setDefaultPickUpDelay();
                player.serverLevel().addFreshEntity(item);
            }
        }
        if (losses.exp() > 0) {
            ExperienceOrb.award(player.serverLevel(), (at != null ? at : player.position()).add(0, 0.5, 0), losses.exp());
        }
    }

    /** What a defeat takes: the stacks, and the OMORI EXP. */
    public record Losses(List<ItemStack> items, int exp) {
        public boolean nothing() {
            return items.isEmpty() && exp <= 0;
        }
    }

    /** Takes from {@code player} what a defeat takes ({@link #dropLosses}), and hands it over: still to be put somewhere. */
    public static Losses takeLosses(ServerPlayer player) {
        List<ItemStack> taken = new ArrayList<>();
        Inventory inventory = player.getInventory();
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < inventory.items.size(); i++) slots.add(i);
        slots.add(Inventory.SLOT_OFFHAND);
        slots.removeIf(slot -> inventory.getItem(slot).isEmpty() || KeptItems.kept(player, inventory.getItem(slot)));
        int carried = slots.stream().mapToInt(slot -> inventory.getItem(slot).getCount()).sum();
        int toDrop = DefeatConfig.itemsLost().of(carried);
        Collections.shuffle(slots, new java.util.Random(player.getRandom().nextLong()));
        // (Stable: the shuffle stays within each group.)
        slots.sort((a, b) -> Boolean.compare(ours(inventory.getItem(a)), ours(inventory.getItem(b))));
        for (int slot : slots) {
            if (toDrop <= 0) break;
            ItemStack stack = inventory.getItem(slot);
            int take = Math.min(stack.getCount(), toDrop);
            taken.add(stack.split(take));
            inventory.setChanged();
            toDrop -= take;
        }
        int total = OmoriExp.getTotal(player);
        int lost = DefeatConfig.expLost().of(total);
        if (DefeatConfig.keepLevel()) {
            lost = Math.min(lost, total - OmoriLevels.totalFor(OmoriExp.getLevel(player)));
        }
        if (lost > 0) {
            OmoriExp.setTotalAndSync(player, total - lost);
        }
        return new Losses(taken, Math.max(0, lost));
    }

    /**
     * Caught by SOMETHING (stalker/SomethingChase), its losses dealt with there: as a defeated OMORI ends, WHITE SPACE with
     * what it gets back, and its way back to {@code to} (where it was taken from).
     */
    public static void takenAway(ServerPlayer player, com.omori.omorimod.whitespace.ReturnPoint to) {
        restore(player, DefeatConfig.escapeRecoveryPercent());
        WhiteSpace.send(player);
        player.setData(com.omori.omorimod.ModAttachments.WHITE_SPACE_RETURN, to);
        WAYS_BACK.put(player.getUUID(), new WayBack(to.dimension(), new Vec3(to.x(), to.y(), to.z()), to.yRot(), player.level().getGameTime()));
    }

    /** For tests: what a defeat takes from {@code player} (dropped where it stands). */
    public static void dropLossesForTests(ServerPlayer player) {
        dropLosses(player, null);
    }

    private static boolean ours(ItemStack stack) {
        return OmoriMod.MOD_ID.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace());
    }

    // ---------------------------------------------------------------- meanwhile

    /**
     * When each taken OMORI's knees come down on the ground (ticks from its blow): KNEES_HIT after it, as its motion has
     * it (client/DefeatMotion), or a little after it has come down to the ground, if it was off its feet (its motion waits
     * for that: client/DefeatClient.groundTime); its hands, HANDS_HIT after its knees.
     */
    private static final Map<UUID, Long> KNEES_DOWN = new HashMap<>();
    private static final int KNEES_HIT = 8, HANDS_HIT = 3;
    /**
     * The falling OMORIs gone into their doors already (said once each): in as its feet are this near over its doorway
     * (blocks); or, were it never seen to get there, this many ticks after it was reckoned to.
     */
    private static final Set<UUID> FELL_IN = new HashSet<>();
    private static final double FELL_IN_OVER = 0.3;
    private static final int FELL_IN_LATE = 4;

    /**
     * Taken where it fell: what is heard and seen of it besides its door and the red hand. Its knees coming down on the
     * ground, then its hands: as what lands on that ground sounds, softer, a little of it thrown up. The red hand yanking
     * it off the floor (GRAB): the air it is pulled through, and what its knees drag up of the ground in the moment before
     * they leave it. In at its door (as its client stops drawing it, the tick before DRAG_END): {@link WhiteDoorEntity#took}.
     */
    private static void taken(ServerPlayer player, Sequence s, long t) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        Long knees = KNEES_DOWN.get(player.getUUID());
        if (knees == null && (player.onGround() || player.getY() <= s.origin.y + 0.08)) {
            knees = Math.max(KNEES_HIT, t + 3);
            KNEES_DOWN.put(player.getUUID(), knees);
        }
        Vec3 facing = Vec3.directionFromRotation(0, s.yaw);
        BlockPos under = BlockPos.containing(s.origin.x, s.origin.y - 0.2, s.origin.z);
        BlockState ground = level.getBlockState(under);
        if (knees != null && t < GRAB && (t == knees || t == knees + HANDS_HIT)) {
            // (Its knees come down a little before where it stood, its hands a block before it.)
            boolean hands = t != knees;
            Vec3 at = s.origin.add(facing.scale(hands ? 1.0 : 0.4));
            if (!hands) {
                level.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_SMALL_FALL, SoundSource.PLAYERS, 0.45F, 0.85F);
            }
            if (!ground.isAir()) {
                SoundType sound = ground.getSoundType(level, under, player);
                level.playSound(null, at.x, at.y, at.z, hands ? sound.getStepSound() : sound.getFallSound(), SoundSource.PLAYERS,
                        sound.getVolume() * (hands ? 0.3F : 0.5F), sound.getPitch() * (hands ? 1 : 0.75F));
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x, at.y + 0.05, at.z, hands ? 3 : 6, 0.2, 0.02, 0.2, 0.02);
            }
        }
        if (s.door == null) {
            return;
        }
        if (t == GRAB) {
            level.playSound(null, player.getX(), player.getY() + 0.8, player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.6F, 0.7F);
        }
        if ((t == GRAB || t == GRAB + 1) && !ground.isAir()) {
            Vec3 at = s.origin.add(facing.scale(0.4 + 0.5 * (t - GRAB)));
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x, at.y + 0.08, at.z, 9, 0.22, 0.03, 0.22, 0.04);
        }
        if (t == DRAG_END - 1 && level.getEntity(s.door) instanceof WhiteDoorEntity door) {
            door.took(level);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        Map<UUID, Sequence> next = new HashMap<>();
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
            if (!s.fall()) {
                // (Falling, its client moves it on as it was; on the ground, it may still be coming down to it.)
                player.setDeltaMovement(0, Math.min(0, player.getDeltaMovement().y), 0);
            }
            player.fallDistance = 0;
            boolean held = s.kind != DefeatKind.GROUND || t < GRAB;
            // Kept on its knees where it fell (its client drags it along later, see client/DefeatClient); coming down to
            // its ground if it was off its feet (only never under it).
            double dx = player.getX() - s.origin.x, dz = player.getZ() - s.origin.z, dy = Math.min(0, player.getY() - s.origin.y);
            if (!s.fall() && held && dx * dx + dy * dy + dz * dz > 0.09) {
                player.connection.teleport(s.origin.x, Math.max(player.getY(), s.origin.y), s.origin.z, s.yaw, player.getXRot());
            }
            if (!s.fall() && s.door != null && t == HANDS_OUT) {
                player.level().playSound(null, s.doorPos.x, s.doorPos.y + 1.2, s.doorPos.z, ModSounds.DEFEAT_RED_HANDS.get(),
                        SoundSource.NEUTRAL, 1, 1);
            }
            if (s.kind == DefeatKind.GROUND) {
                taken(player, s, t);
            } else if (s.fall() && s.door != null && (player.getY() <= s.doorPos.y + FELL_IN_OVER || t >= s.fallIn + FELL_IN_LATE)
                    && FELL_IN.add(player.getUUID()) && player.level() instanceof ServerLevel fallsIn
                    && fallsIn.getEntity(s.door) instanceof WhiteDoorEntity door) {
                // Fallen into its door, lying under it: heard and seen to go in, as it does (where its client has it by
                // now, not when it was reckoned to: never before it is there).
                door.took(fallsIn);
            }
            if (s.stand()) {
                stand(player, s, t);
            }
            if (s.kind == DefeatKind.STAB) {
                // The stab itself (common event 174: GEN_stab as the knife goes in), with OMORI's STAB animation's own
                // sounds round its hit (animation 9: BA_stab a frame before it, ft_gross a frame after, 80 ms each: as
                // near as ticks go).
                if (t == STAB_HIT - 2) {
                    player.level().playSound(null, player.getX(), player.getY() + 1, player.getZ(), ModSounds.DEFEAT_STAB_SLASH.get(),
                            SoundSource.PLAYERS, 1, 1);
                }
                if (t == STAB_HIT) {
                    player.level().playSound(null, player.getX(), player.getY() + 1, player.getZ(), ModSounds.DEFEAT_SELF_STAB.get(),
                            SoundSource.PLAYERS, 0.9F, 1);
                }
                if (t == STAB_HIT + 2) {
                    player.level().playSound(null, player.getX(), player.getY() + 1, player.getZ(), ModSounds.DEFEAT_STAB_GROSS.get(),
                            SoundSource.PLAYERS, 0.5F, 1);
                }
            }
            forgottenBy(player);
            if (t >= s.end()) {
                it.remove();
                switch (s.kind) {
                    case STAND -> {
                        // Up again, with what it gets back (whiteSpace.notSuccumbRecoveryPercent).
                        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, DefeatPayload.over(player.getId()));
                        recover(player, DefeatConfig.notSuccumbRecoveryPercent());
                    }
                    case STAB -> next.put(entry.getKey(), afterStab(player));
                    case RISE -> PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, DefeatPayload.over(player.getId()));
                    default -> finish(player, s);
                }
            }
        }
        ACTIVE.putAll(next);
        KNEES_DOWN.keySet().retainAll(ACTIVE.keySet());
        FELL_IN.retainAll(ACTIVE.keySet());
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

    /**
     * Where each player last stood; an OMORI under the world's bottom (not flying, not in the Vast Forest, which sends
     * OMORI back to its stump) is falling into the void: its door comes for it.
     */
    @SubscribeEvent
    public static void onPlayerTick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator() || active(player)) {
            return;
        }
        Vec3 last = LAST_POSITION.put(player.getUUID(), player.position());
        if (last != null) {
            LAST_MOTION.put(player.getUUID(), player.position().subtract(last));
        }
        if (player.onGround()) {
            LAST_GROUND.put(player.getUUID(), new Ground(player.level().dimension(), player.position(), player.getYRot()));
        }
        if (JuiceUtil.isOmori(player) && belowWorld(player) && !player.getAbilities().flying
                && !com.omori.omorimod.headspace.Headspace.hasMaps(player.level())) {
            start(player);
        }
    }

    /** Through the door: WHITE SPACE, with what it gets back there (defeat.escapeRecoveryPercent). */
    private static void finish(ServerPlayer player, Sequence s) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, DefeatPayload.over(player.getId()));
        restore(player, DefeatConfig.escapeRecoveryPercent());
        Ground ground = s.fall() && player.server.getLevel(s.level) instanceof ServerLevel fellIn ? lastGround(player, fellIn) : null;
        WhiteSpace.send(player);
        Vec3 back = s.origin;
        float backYaw = s.yaw;
        if (ground != null) {
            // Fallen into the void: back where it last stood (leaving WHITE SPACE the usual way too).
            back = ground.at;
            backYaw = ground.yaw;
            // (Not back into a segment of BLACK SPACE: that one is to be gone through again.)
            if (s.level != com.omori.omorimod.blackspace.BlackSpace.SEQUENCES) {
                player.setData(com.omori.omorimod.ModAttachments.WHITE_SPACE_RETURN,
                        new com.omori.omorimod.whitespace.ReturnPoint(s.level, back.x, back.y, back.z, backYaw, 0));
            }
        } else if (s.door != null && player.server.getLevel(s.level) instanceof ServerLevel level
                && level.getEntity(s.door) instanceof WhiteDoorEntity door) {
            back = door.front(1.6);
            backYaw = door.getYRot();
        }
        WAYS_BACK.put(player.getUUID(), new WayBack(s.level, back, backYaw, player.level().getGameTime()));
        if (!JuiceUtil.isOmori(player)) {
            introDone(player);
        } else if (s.door != null) {
            // Whoever comes through its door after it, while it is open: WHITE SPACE's chase.
            long closeAt = player.server.getLevel(s.level) instanceof ServerLevel fellIn && fellIn.getEntity(s.door) instanceof WhiteDoorEntity itsDoor
                    ? itsDoor.closeAt() : player.level().getGameTime() + DefeatConfig.doorOpenTicks();
            com.omori.omorimod.whitespace.WhiteSpaceChase.fled(player, closeAt);
        }
    }

    /**
     * Defeated, {@code percent} of its max HEART and JUICE back: its HEART (gone but its last 1) back to that much, never
     * less than it has; its JUICE that much more, up to its max.
     */
    private static void recover(ServerPlayer player, int percent) {
        double share = percent / 100.0;
        // (Whole points of what it has as it comes: with other tables, the same share of it.)
        float times = com.omori.omorimod.stats.AsItComes.heartTimes(player);
        player.setHealth(Math.max(player.getHealth(), Math.max(1, Math.round(player.getMaxHealth() / times * share)) * times));
        Juice juice = JuiceUtil.get(player);
        JuiceUtil.setAndSync(player, juice.withCurrent(Math.min(juice.max(), juice.current() + (int) Math.round(juice.max() * share))));
    }

    /** {@code percent} of its HEART and JUICE back ({@link #recover}), NEUTRAL, nothing harmful on it. */
    private static void restore(ServerPlayer player, int percent) {
        recover(player, percent);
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
        long now = level.getGameTime();
        wayBack(player, way, spot, yawTowards(spot, middle), now + 10, now + 28, now + 28 + DefeatConfig.doorOpenTicks());
    }

    /** Each OMORI's way back out of WHITE SPACE once it is there (its door's id). */
    private static final Map<UUID, UUID> WAY_BACK_DOORS = new HashMap<>();

    /** The way back's door at {@code spot}, facing {@code yaw}, showing up, opening and closing then. */
    @Nullable
    private static WhiteDoorEntity wayBack(ServerPlayer player, WayBack way, Vec3 spot, float yaw, long appearAt, long openAt, long closeAt) {
        ServerLevel level = player.serverLevel();
        WhiteDoorEntity door = ModEntities.WHITE_DOOR.get().create(level);
        if (door == null) {
            return null;
        }
        door.moveTo(spot.x, spot.y, spot.z, yaw, 0);
        door.setYHeadRot(yaw);
        door.schedule(appearAt, openAt, closeAt);
        door.leadTo(way.level, way.to, way.yaw);
        // For whoever followed it; OMORI itself leaves WHITE SPACE its own way.
        door.bar(player.getUUID());
        level.addFreshEntity(door);
        WAY_BACK_DOORS.put(player.getUUID(), door.getUUID());
        return door;
    }

    /**
     * /whitespace chase (WhiteSpaceChase#tryOut): a way back out of WHITE SPACE for whoever comes after {@code omori}, as if
     * it had fled there through its door, to where it was before WHITE SPACE (or the world's spawn); unless it has one.
     */
    public static void wayBackForChase(ServerPlayer omori) {
        UUID id = WAY_BACK_DOORS.get(omori.getUUID());
        if (WAYS_BACK.containsKey(omori.getUUID()) || id != null && omori.serverLevel().getEntity(id) instanceof WhiteDoorEntity door && door.isAlive()) {
            return;
        }
        com.omori.omorimod.whitespace.ReturnPoint back = omori.getData(com.omori.omorimod.ModAttachments.WHITE_SPACE_RETURN);
        WayBack way;
        if (back.known()) {
            way = new WayBack(back.dimension(), new Vec3(back.x(), back.y(), back.z()), back.yRot(), omori.level().getGameTime());
        } else {
            ServerLevel overworld = omori.server.overworld();
            BlockPos spawn = overworld.getSharedSpawnPos();
            way = new WayBack(overworld.dimension(), Vec3.atBottomCenterOf(spawn), overworld.getSharedSpawnAngle(), omori.level().getGameTime());
        }
        WAYS_BACK.put(omori.getUUID(), way);
    }

    /**
     * WHITE SPACE's way back for {@code omori} at {@code spot}, facing {@code yaw}, and open (WhiteSpaceChase: the door
     * whoever went after it came out of): there now if it wasn't open yet, else moved there.
     */
    public static void wayBackAt(ServerPlayer omori, Vec3 spot, float yaw) {
        long now = omori.level().getGameTime();
        WayBack way = WAYS_BACK.remove(omori.getUUID());
        if (way != null) {
            long appearAt = now - WhiteDoorEntity.APPEAR_TICKS - WhiteDoorEntity.OPEN_TICKS - 1;
            wayBack(omori, way, spot, yaw, appearAt, now - WhiteDoorEntity.OPEN_TICKS - 1, now + DefeatConfig.doorOpenTicks());
            return;
        }
        UUID id = WAY_BACK_DOORS.get(omori.getUUID());
        if (id != null && omori.serverLevel().getEntity(id) instanceof WhiteDoorEntity door && door.isAlive()) {
            door.moveTo(spot.x, spot.y, spot.z, yaw, 0);
            door.setYHeadRot(yaw);
            if (!door.isOpen()) {
                door.openNow(now, Math.max(door.closeAt(), now + DefeatConfig.doorOpenTicks()));
            }
        }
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
        Sequence left = event.getEntity() instanceof ServerPlayer p ? ACTIVE.remove(p.getUUID()) : null;
        if (left != null && event.getEntity() instanceof ServerPlayer player) {
            if (left.fall() && player.level() instanceof ServerLevel level) {
                // Not left in the void: where it last stood.
                Vec3 at = lastGround(player, level).at;
                player.moveTo(at.x, at.y, at.z, player.getYRot(), 0);
            }
            // What it would have got back (its STAB, nothing: it was not defeated).
            restore(player, left.stand() ? DefeatConfig.notSuccumbRecoveryPercent()
                    : left.kind == DefeatKind.GROUND || left.fall() ? DefeatConfig.escapeRecoveryPercent() : 0);
            if (!left.stand() && left.kind != DefeatKind.RISE) {
                // (Got up again in WHITE SPACE, it is there already.)
                player.getPersistentData().putBoolean(PENDING_TAG, true);
            }
        }
        WAYS_BACK.remove(event.getEntity().getUUID());
        WAY_BACK_DOORS.remove(event.getEntity().getUUID());
        LAST_POSITION.remove(event.getEntity().getUUID());
        LAST_MOTION.remove(event.getEntity().getUUID());
        BODY_YAW.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getPersistentData().getBoolean(PENDING_TAG)) {
            player.getPersistentData().remove(PENDING_TAG);
            WhiteSpace.send(player);
        }
    }

    /** No longer an OMORI and killed through everything meanwhile: no more of it (an OMORI never dies, see PlotArmor). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !JuiceUtil.isOmori(player)
                && event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && ACTIVE.remove(player.getUUID()) != null) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, DefeatPayload.over(player.getId()));
        }
    }

    /** For tests: whatever it is going through, over now (nothing more of it). */
    public static void endForTests(ServerPlayer player) {
        if (ACTIVE.remove(player.getUUID()) != null) {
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

    /** Easing in and out more gently than {@link #ease} (no jolt at either end: its speed changes smoothly too). */
    public static float smoother(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * t * (t * (t * 6 - 15) + 10);
    }
}
