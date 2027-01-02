package com.omori.omorimod.fear;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.foe.book.FoePlace;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.FoeSkill;
import com.omori.omorimod.foe.book.FoeStat;
import com.omori.omorimod.foe.book.Others;
import com.omori.omorimod.foe.book.SomethingSheets;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsFear;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.something.SomethingEntities;
import com.omori.omorimod.something.SomethingKind;
import com.omori.omorimod.something.SomethingMob;
import com.omori.omorimod.whitespace.ReturnPoint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * The fears' arenas (dimension omori:fear_arenas), after OMORI's hallucinations where SUNNY faces them (maps 322 FEAR OF
 * HEIGHTS, 323 FEAR OF SPIDERS, 324 FEAR OF DROWNING): Sunny's house at night in deep blue (FearArenaBlocks), and from
 * it a long way down into the dark. Each fear waits in its own; faced (/fear ... face), the arena is put back as new,
 * the player comes in at the house, and three seconds later the fear is there, as strong as the strongest OMORI in it
 * (within its own levels). As the fight goes on (its HEART at two thirds, at one third) the place changes:
 * <ul>
 *     <li>HEIGHTS: down a long staircase with no rail over the abyss, black cords hanging from the dark, to a landing;
 *     the landing crumbles (holes, then its edges). Falling into the dark: back on the landing, a quarter of HEART
 *     less, AFRAID.</li>
 *     <li>SPIDERS: down the hall into a big room of webs, the walls full of the spiders' black nests, a dark over it hiding
 *     how high it goes; nothing there until one comes in: then it drops out of the dark before them. Every so long it goes
 *     back up into the dark and comes down again (behind someone, somewhere, or after its BABY SPIDERS rain down), and
 *     at once, untouchable a while, as its HEART reaches each stage; the webs spread, then the lights go out (the
 *     dark over the eyes until the end).</li>
 *     <li>DROWNING: down the stairs into a flooded well, black rocks on its walls; each time the floor gives way and
 *     everyone sinks deeper, the water darker (FearArenaClient); at the bottom, by the seaweed, OMORI drowns for real
 *     (DROWNING, see effect/Breath) but in the bubbles' columns.</li>
 * </ul>
 * Beaten, the fear is overcome (Headspace#setOvercome: its place in the Vast Forest no longer stops OMORI), and five
 * seconds later everyone is back where they were. Nobody left in it: the fear goes, the fight is over.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class FearArena {

    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "fear_arenas"));
    private static final String KEY = "fear." + OmoriMod.MOD_ID + ".";
    /** The fear spawned in an arena. */
    public static final String TAG = "omori_fear_arena";
    /** From coming in to the fear being there; from beating it to going back (ticks). */
    private static final int SPAWN_DELAY = 60, RETURN_DELAY = 100;
    /**
     * DROWNING, a stage on: ticks going black, all black, coming back (FearBlackoutPayload); how fast the hands pull whoever
     * they hold down (blocks a tick).
     */
    public static final int BLACK_IN = 4, BLACK_HOLD = 20, BLACK_OUT = 8;
    /** Going back, the fear beaten: ticks going black before it, all black, coming back. */
    private static final int BACK_IN = 14, BACK_HOLD = 20, BACK_OUT = 20;
    private static final double DRAGGED = 0.7;

    /** Someone the hands hold: how deep they were last tick, how many ticks they have not gone down. */
    private record Held(double lastY, int stuck) {
    }

    /** An arena: its fear, its SOMETHING, and its middle (x; they are 1000 blocks apart). */
    public enum Arena {
        HEIGHTS(HsFear.Kind.HEIGHTS, SomethingKind.SOMETHING_IN_THE_DARK, 0),
        SPIDERS(HsFear.Kind.SPIDERS, SomethingKind.SOMETHING_IN_THE_WALLS, 1000),
        DROWNING(HsFear.Kind.DROWNING, SomethingKind.SOMETHING_IN_THE_WATER, 2000);

        public final HsFear.Kind fear;
        public final SomethingKind kind;
        public final int x;

        Arena(HsFear.Kind fear, SomethingKind kind, int x) {
            this.fear = fear;
            this.kind = kind;
            this.x = x;
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static Arena of(HsFear.Kind fear) {
            for (Arena arena : values()) {
                if (arena.fear == fear) {
                    return arena;
                }
            }
            throw new IllegalArgumentException(fear.name());
        }

        /** The arena around x (each takes the 1000 blocks about its middle). */
        public static Arena at(double x) {
            return x < 500 ? HEIGHTS : x < 1500 ? SPIDERS : DROWNING;
        }

        /** Where one comes in (in the house; the fear of drowning: over its water, falling in), and which way one looks. */
        public Vec3 entry() {
            return switch (this) {
                case HEIGHTS -> new Vec3(x + 0.5, HEIGHTS_ROOM + 1, -4.5);
                case SPIDERS -> new Vec3(x + 0.5, SPIDERS_FLOOR + 1, SPIDERS_HALF + 8.5);
                case DROWNING -> new Vec3(x + 0.5, WELL_TOP + 3, -5.5);
            };
        }

        public float entryYaw() {
            return this == SPIDERS ? 180 : 0;
        }

        /**
         * Where its fear waits (the fear of heights: come down out of the dark to the landing's edge, the stairs' foot; the
         * fear of spiders: the room's middle, though it drops before whoever comes in).
         */
        public Vec3 fearAt() {
            return switch (this) {
                case HEIGHTS -> new Vec3(x + 0.5, LANDING + 1, 45.5);
                case SPIDERS -> new Vec3(x + 0.5, SPIDERS_FLOOR + 1, 0.5);
                case DROWNING -> inTheWaterAt(1, 2.5F);
            };
        }
    }

    /** HEIGHTS: the house's floor up top; the landing far below; under this, one has fallen. */
    public static final int HEIGHTS_ROOM = 200, LANDING = 155, FALLEN = 125;
    /** SPIDERS: the house's floor. */
    public static final int SPIDERS_FLOOR = 100;
    /** DROWNING: the house's floor (the water's top), the floors one stands on going down, the bottom. */
    public static final int WELL_TOP = 141, WELL_BOTTOM = 50;
    public static final int[] WELL_FLOORS = {122, 95};
    /** The well's inside: the blocks this many about its middle each way. */
    public static final int WELL_HALF = 10;

    /** The bottom of the water at the fight's {@code phase} (what is left of the floors: the first, the second, the well's). */
    public static int wellBottom(int phase) {
        return phase <= 1 ? WELL_FLOORS[0] : phase == 2 ? WELL_FLOORS[1] : WELL_BOTTOM;
    }

    /**
     * Where SOMETHING IN THE WATER is at the fight's {@code phase}: at the bottom of the water, its back to the wall across
     * from the way in (the house's stairs come down from the north), facing them.
     */
    public static Vec3 inTheWaterAt(int phase, float width) {
        return new Vec3(Arena.DROWNING.x + 0.5, wellBottom(phase) + 1, WELL_HALF + 1 - width / 2 - 0.05);
    }

    /** Whether {@code entity} is in the fear of heights' arena (SOMETHING IN THE DARK's). */
    public static boolean inHeights(Entity entity) {
        return isIn(entity.level()) && Arena.at(entity.getX()) == Arena.HEIGHTS;
    }

    /** Whether {@code entity} is down in the fear of drowning's well. */
    public static boolean inWell(Entity entity) {
        return isIn(entity.level()) && Arena.at(entity.getX()) == Arena.DROWNING && Math.abs(entity.getZ()) < WELL_HALF + 2
                && entity.getY() > WELL_BOTTOM - 2 && entity.getY() < WELL_TOP + 6;
    }

    /**
     * The fear of heights showing itself (ticks from the player reaching the landing): a noise behind, the camera turned
     * up to it (FearRevealPayload) and a scare; it comes down the stairs a step at a time (REVEAL_STEP_TICKS each) and
     * onto the landing's edge, while the stairs give way behind it, from the top down, a step a tick, into the dark; then
     * the fight (its bar).
     */
    static final int REVEAL_SCARE = 25, REVEAL_COLLAPSE = 30, REVEAL_WALK = 32, REVEAL_STEP_TICKS = 6, REVEAL_ONTO_LANDING = 8,
            REVEAL_TICKS = 95;
    /** How many steps up from the stairs' foot it shows itself. */
    static final int REVEAL_STEPS_UP = 7, STEPS = 44;

    /** A fight going on in an arena. */
    private static final class Fight {
        final Arena arena;
        @Nullable
        UUID fear;
        /** The fear itself, and how much of its HEART it had left: lost sight of (its place not loaded), it is not beaten. */
        @Nullable
        SomethingMob body;
        float left = 1;
        long spawnAt, endAt = -1, revealAt = -1;
        /** DROWNING: when everything went black for the next stage; the stage the well is at (its floors gone); who the hands hold. */
        long blackAt = -1;
        int wellPhase = 1;
        final Map<UUID, Held> held = new java.util.HashMap<>();
        /** DROWNING: when a black hand next comes for someone (-1: not yet set), and whether that one was asked for; whom one holds now. */
        long nextGrab = -1;
        boolean grabAsked;
        final Map<UUID, Grab> grabbed = new java.util.HashMap<>();
        /** DROWNING: what there is of a breath to be taken yet, less than a whole one of Minecraft's (its wait not as it comes). */
        float breath;
        /**
         * SPIDERS: where it is in going up into the dark and coming down again, since when, when it next goes; from and to
         * where; whom it comes down behind, and whether its blow comes (not seen in time); when its spiders drop (ticks
         * into the rain); what it does next (tests; -1: any).
         */
        Climb climb = Climb.NONE;
        long climbSince, nextClimb = -1;
        Vec3 climbFrom = Vec3.ZERO, climbTo = Vec3.ZERO;
        @Nullable
        UUID ambushed;
        boolean ambushHits;
        final List<Integer> rainAt = new java.util.ArrayList<>();
        int forcedMove = -1;
        /** SPIDERS: until when it is untouchable, a stage's threshold just past (-1: it is not). */
        long shieldUntil = -1;
        int phase = 1;
        boolean won;

        Fight(Arena arena) {
            this.arena = arena;
        }
    }

    private static final Map<Arena, Fight> FIGHTS = new EnumMap<>(Arena.class);

    private FearArena() {
    }

    public static boolean isIn(Level level) {
        return level.dimension() == LEVEL;
    }

    /** Whether a fight is going on in that arena (the tests look). */
    public static boolean fighting(Arena arena) {
        return FIGHTS.containsKey(arena);
    }

    /** Its fight's phase (1 to 3), 0 with none. */
    public static int phase(Arena arena) {
        Fight fight = FIGHTS.get(arena);
        return fight == null ? 0 : fight.phase;
    }

    // ---------------------------------------------------------------- in and out

    /** Whether the fight in that arena is won, everyone about to go back: nobody comes in now. */
    public static boolean ending(Arena arena) {
        Fight fight = FIGHTS.get(arena);
        return fight != null && fight.won;
    }

    /** Into the fear's arena (put back as new if nobody is fighting there): its house, the fear coming. */
    public static void enter(ServerPlayer player, Arena arena) {
        enter(player, arena, new ReturnPoint(player.level().dimension(), player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot()));
    }

    /** ...to go back to {@code from} after it (fear/WorldFears: where it was before the fear took it). */
    public static void enter(ServerPlayer player, Arena arena, ReturnPoint from) {
        ServerLevel level = player.server.getLevel(LEVEL);
        if (level == null) {
            return;
        }
        if (player.level() != level) {
            player.setData(ModAttachments.FEAR_ARENA_RETURN, from);
        }
        if (!FIGHTS.containsKey(arena)) {
            build(level, arena);
            Fight fight = new Fight(arena);
            fight.spawnAt = level.getGameTime() + SPAWN_DELAY;
            FIGHTS.put(arena, fight);
        }
        Vec3 at = arena.entry();
        player.teleportTo(level, at.x, at.y, at.z, arena.entryYaw(), 0);
        player.setAirSupply(player.getMaxAirSupply());
        OmoriMessages.show(player, Component.translatable(KEY + "enter." + arena.id()));
    }

    /** Back to where the player was before the arena (or to the world's spawn). */
    public static void sendBack(ServerPlayer player) {
        ReturnPoint back = player.getData(ModAttachments.FEAR_ARENA_RETURN);
        ServerLevel level = back.known() ? player.server.getLevel(back.dimension()) : null;
        if (level == null || level.dimension() == LEVEL) {
            level = player.server.overworld();
            BlockPos spawn = level.getSharedSpawnPos();
            player.teleportTo(level, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, level.getSharedSpawnAngle(), 0);
        } else {
            player.teleportTo(level, back.x(), back.y(), back.z(), back.yRot(), back.xRot());
            if (WorldFears.out(level.dimension())) {
                // (Out of the dark that took it: fear/WorldFears.)
                WorldFears.dark(level, player);
            }
        }
        player.setData(ModAttachments.FEAR_ARENA_RETURN, ReturnPoint.NONE);
        player.removeEffect(ModEffects.DROWNING);
        player.setAirSupply(player.getMaxAirSupply());
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
    }

    /** A fear left over in an arena from a fight gone (saved with its chunk), loaded again: not the fight's there now, gone. */
    @SubscribeEvent
    public static void onJoin(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && event.getEntity() instanceof SomethingMob fear && fear.getTags().contains(TAG) && isIn(event.getLevel())) {
            Fight fight = FIGHTS.get(Arena.at(fear.getX()));
            if (fight == null || !fear.getUUID().equals(fight.fear)) {
                event.setCanceled(true);
            }
        }
        // (And the BABY SPIDERS the fear of spiders brought down: gone with its fight.)
        if (event.loadedFromDisk() && event.getEntity().getTags().contains(SPIDER_TAG) && isIn(event.getLevel())) {
            event.setCanceled(true);
        }
    }

    /** Logged in inside an arena with no fight there (after a restart): back out. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isIn(player.level()) && !FIGHTS.containsKey(Arena.at(player.getX()))) {
            sendBack(player);
        }
    }

    // ---------------------------------------------------------------- the fights

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (FIGHTS.isEmpty()) {
            return;
        }
        ServerLevel level = event.getServer().getLevel(LEVEL);
        if (level == null) {
            FIGHTS.clear();
            return;
        }
        for (Fight fight : List.copyOf(FIGHTS.values())) {
            tick(level, fight);
        }
    }

    private static List<ServerPlayer> playersIn(ServerLevel level, Arena arena) {
        return level.players().stream().filter(p -> !p.isSpectator() && Arena.at(p.getX()) == arena).toList();
    }

    private static void tick(ServerLevel level, Fight fight) {
        Arena arena = fight.arena;
        long now = level.getGameTime();
        List<ServerPlayer> players = playersIn(level, arena);
        Entity fear = fight.fear == null ? null : level.getEntity(fight.fear);
        if (fear == null && fight.body != null && !fight.body.isDeadOrDying()) {
            if (!fight.body.isRemoved()) {
                // (There, its chunk not quite: it is waited for.)
                return;
            }
            if (!players.isEmpty() && !fight.won && fight.body.getRemovalReason() != Entity.RemovalReason.KILLED) {
                // Gone without being beaten: it comes again, as hurt as it was.
                com.mojang.logging.LogUtils.getLogger().info("The fear in the arena of {} was gone ({}), not beaten: again", arena.id(), fight.body.getRemovalReason());
                fight.fear = null;
                fight.body = null;
                fight.revealAt = -1;
                fight.spawnAt = now + 20;
                return;
            }
        }
        if (players.isEmpty()) {
            // Nobody left: the fear goes too.
            if (fear != null) {
                fear.discard();
            }
            FIGHTS.remove(arena);
            return;
        }
        if (fight.won) {
            if (now == fight.endAt - BACK_IN) {
                // (Back through the dark.)
                for (ServerPlayer player : players) {
                    net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player,
                            new com.omori.omorimod.network.FearBlackoutPayload(BACK_IN - 2, BACK_HOLD, BACK_OUT));
                }
            }
            if (now >= fight.endAt) {
                players.forEach(each -> {
                    sendBack(each);
                    FearExit.comeOut(each);
                });
                FIGHTS.remove(arena);
            }
            return;
        }
        if (arena == Arena.HEIGHTS) {
            fallen(level, arena, players);
        }
        if (fight.fear == null) {
            if (arena == Arena.HEIGHTS) {
                // Down on the landing at the foot of the stairs: something behind, up them.
                if (players.stream().anyMatch(p -> p.getY() > LANDING && p.getY() < LANDING + 2.5 && p.getZ() > 50.5)) {
                    reveal(level, fight, players);
                }
            } else if (arena == Arena.SPIDERS) {
                // Into the room: it drops out of the dark before them.
                players.stream().filter(p -> inRoom(p) && p.getZ() < SPIDERS_HALF - 1 && p.getY() < SPIDERS_FLOOR + 4).findFirst()
                        .ifPresent(p -> spidersReveal(level, fight, players, p));
            } else if (now >= fight.spawnAt) {
                is(fight, spawnFear(level, arena, players, arena.fearAt()));
            }
            return;
        }
        if (!(fear instanceof SomethingMob mob) || !mob.isAlive()) {
            win(level, fight, players);
            return;
        }
        if (fight.revealAt >= 0) {
            if (arena == Arena.SPIDERS) {
                spidersRevealing(level, fight, mob, players, now);
            } else {
                revealing(level, fight, mob, players, now);
            }
            return;
        }
        float left = fight.left = mob.getHealth() / mob.getMaxHealth();
        int phase = left > 2 / 3F ? 1 : left > 1 / 3F ? 2 : 3;
        while (fight.phase < phase) {
            fight.phase++;
            changes(level, arena, fight.phase, players);
            if (arena == Arena.SPIDERS) {
                shieldAndClimb(level, fight, mob, now);
            }
        }
        during(level, fight, mob, players, now);
    }

    /** Where the fear of heights shows itself: on the stairs, so many steps up from their foot. */
    private static Vec3 revealAt(Arena arena) {
        return onStep(arena, STEPS - 1 - REVEAL_STEPS_UP);
    }

    /** Standing on step {@code step} (0 the top one), on its high half. */
    private static Vec3 onStep(Arena arena, int step) {
        return new Vec3(arena.x + 0.5, HEIGHTS_ROOM - step, 1 + step + 0.35);
    }

    /** When (ticks into the showing) step {@code step} gives way: from the top down, a step a tick, never before it is off it. */
    private static long collapsesAt(int step) {
        long off = REVEAL_WALK + (long) (step - (STEPS - 1 - REVEAL_STEPS_UP) + 1) * REVEAL_STEP_TICKS + 2;
        return Math.max(REVEAL_COLLAPSE + step, off);
    }

    /** The fear of heights shows itself (see REVEAL_*): there, still, no bar yet; a noise behind the player. */
    private static void reveal(ServerLevel level, Fight fight, List<ServerPlayer> players) {
        Vec3 at = revealAt(fight.arena);
        SomethingMob fear = spawnFear(level, fight.arena, players, at);
        fear.setNoAi(true);
        fear.setNoGravity(true);
        fear.setInvulnerable(true);
        fear.setRevealed(false);
        is(fight, fear);
        fight.revealAt = level.getGameTime();
        for (ServerPlayer player : players) {
            level.playSound(null, at.x, at.y, at.z, se("se_bs_creature"), SoundSource.HOSTILE, 1.2F, 0.6F);
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player,
                    new com.omori.omorimod.network.FearRevealPayload(fear.getId(), REVEAL_TICKS, 6, 14, REVEAL_SCARE));
        }
    }

    /** The fear of heights showing itself, tick by tick: the scare, the stairs giving way, its coming down; then the fight. */
    private static void revealing(ServerLevel level, Fight fight, SomethingMob fear, List<ServerPlayer> players, long now) {
        Arena arena = fight.arena;
        long t = now - fight.revealAt;
        if (t == REVEAL_SCARE) {
            for (ServerPlayer player : players) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(), se("se_bs_scare5"), SoundSource.HOSTILE, 1.6F, 1);
                level.playSound(null, player.getX(), player.getY(), player.getZ(), se("ba_something_bite"), SoundSource.HOSTILE, 1.2F, 0.7F);
            }
        }
        // The stairs behind it giving way, from the top down.
        for (int step = 0; step < STEPS; step++) {
            if (t == collapsesAt(step)) {
                for (int x = -1; x <= 1; x++) {
                    crumble(level, new BlockPos(arena.x + x, HEIGHTS_ROOM - 1 - step, 1 + step), step % 3 == 0 && x == 0);
                }
            }
        }
        int first = STEPS - 1 - REVEAL_STEPS_UP;
        long walkEnd = REVEAL_WALK + (long) REVEAL_STEPS_UP * REVEAL_STEP_TICKS;
        if (t >= REVEAL_WALK && t < walkEnd) {
            // Down a step at a time: each in the first half of its time, standing the rest; a heavy step on the wood.
            long into = t - REVEAL_WALK;
            int step = first + (int) (into / REVEAL_STEP_TICKS);
            float k = Mth.clamp((into % REVEAL_STEP_TICKS) / (REVEAL_STEP_TICKS / 2F), 0, 1);
            k = k * k * (3 - 2 * k);
            Vec3 from = onStep(arena, step), to = onStep(arena, step + 1);
            fear.moveTo(Mth.lerp(k, from.x, to.x), Mth.lerp(k, from.y, to.y), Mth.lerp(k, from.z, to.z), fear.getYRot(), 0);
            if (into % REVEAL_STEP_TICKS == REVEAL_STEP_TICKS / 2) {
                level.playSound(null, fear.getX(), fear.getY(), fear.getZ(), SoundEvents.WOOD_STEP, SoundSource.HOSTILE, 1.6F, 0.5F);
            }
        } else if (t >= walkEnd && t <= walkEnd + REVEAL_ONTO_LANDING) {
            // Off the stairs' foot onto the landing's edge.
            float k = Mth.clamp((t - walkEnd) / (float) REVEAL_ONTO_LANDING, 0, 1);
            k = k * k * (3 - 2 * k);
            Vec3 from = onStep(arena, STEPS - 1), to = arena.fearAt();
            fear.moveTo(Mth.lerp(k, from.x, to.x), Mth.lerp(k, from.y, to.y), Mth.lerp(k, from.z, to.z), fear.getYRot(), 0);
        }
        if (t >= REVEAL_TICKS) {
            fight.revealAt = -1;
            fear.setNoAi(false);
            fear.setNoGravity(false);
            fear.setInvulnerable(false);
            fear.setRevealed(true);
        }
    }

    /** A block giving way: wood breaking, falling into the dark (as sand does), a crack now and then. */
    private static void crumble(ServerLevel level, BlockPos p, boolean crack) {
        BlockState state = level.getBlockState(p);
        if (state.isAir()) {
            return;
        }
        net.minecraft.world.entity.item.FallingBlockEntity.fall(level, p, state);
        level.playSound(null, p, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 1.2F, 0.6F + level.getRandom().nextFloat() * 0.3F);
        if (crack) {
            level.playSound(null, p, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.BLOCKS, 0.7F, 0.6F);
        }
    }

    /** {@code fear} is that fight's. */
    private static void is(Fight fight, SomethingMob fear) {
        fight.fear = fear.getUUID();
        fight.body = fear;
        if (fight.left < 1) {
            fear.setHealth(Math.max(1, fear.getMaxHealth() * fight.left));
        }
    }

    private static SomethingMob spawnFear(ServerLevel level, Arena arena, List<ServerPlayer> players, Vec3 at) {
        SomethingMob fear = SomethingEntities.type(arena.kind).create(level);
        // Looking at whoever comes in (the fear of heights: down at the landing).
        Vec3 look = arena == Arena.HEIGHTS ? new Vec3(arena.x + 0.5, LANDING + 1, 52.5) : arena.entry();
        fear.moveTo(at.x, at.y, at.z, (float) Math.toDegrees(Math.atan2(-(look.x - at.x), look.z - at.z)), 0);
        // As strong as the strongest OMORI there, within its own levels (the settings have some for those it took from the world one
        // plays in: fear/WorldFears).
        fear.setOmoriLevel(FoeRules.of(arena.kind).level(players.stream().anyMatch(WorldFears::brought) ? FoePlace.OVERWORLD : FoePlace.FEARS,
                FoeRules.strongest(players)));
        fear.finalizeSpawn(level, level.getCurrentDifficultyAt(fear.blockPosition()), MobSpawnType.EVENT, null);
        fear.setPersistenceRequired();
        fear.addTag(TAG);
        level.addFreshEntity(fear);
        level.playSound(null, at.x, at.y, at.z, se("se_evil5"), SoundSource.HOSTILE, 2, 0.8F);
        return fear;
    }

    private static void win(ServerLevel level, Fight fight, List<ServerPlayer> players) {
        // (Whoever is falling, defeated, has lost: its fear dying meanwhile, bleeding or a blow on its way, is no victory
        // of theirs. With nobody left standing it was not beaten at all: gone, the house put back next time.)
        players = players.stream().filter(p -> !com.omori.omorimod.battle.OmoriDefeat.active(p)).toList();
        if (players.isEmpty()) {
            FIGHTS.remove(fight.arena);
            return;
        }
        fight.won = true;
        letAllGo(fight, players);
        level.getEntitiesOfClass(SomethingMob.class, new net.minecraft.world.phys.AABB(fight.arena.x - 40, -64, -40, fight.arena.x + 40, 320, 100),
                m -> m.getTags().contains(SPIDER_TAG)).forEach(Entity::discard);
        fight.endAt = level.getGameTime() + RETURN_DELAY;
        for (ServerPlayer player : players) {
            // (SUNNY's: overcome out here, not in the Vast Forest.)
            Headspace.setOvercomeElsewhere(player, fight.arena.fear, true);
            player.removeEffect(ModEffects.DROWNING);
            player.removeEffect(MobEffects.DARKNESS);
            // (Out there it is the dark that OMORI feared: fear/WorldFears.)
            boolean dark = fight.arena == Arena.HEIGHTS && WorldFears.brought(player);
            WorldFears.beaten(player);
            OmoriMessages.show(player, Component.translatable(KEY + "overcome." + (dark ? "dark" : fight.arena.id())));
        }
    }

    /** What changes at the fight's next phase (2: its HEART at two thirds; 3: at one third). */
    private static void changes(ServerLevel level, Arena arena, int phase, List<ServerPlayer> players) {
        RandomSource random = level.getRandom();
        FoeRules rules = FoeRules.of(arena.kind);
        // (Nothing to be told of: the landing whole, the lights on, as set.)
        boolean same = arena == Arena.HEIGHTS && !rules.may(SomethingSheets.DARK_CRUMBLES) || arena == Arena.SPIDERS && phase == 3 && !rules.may(SomethingSheets.WALLS_LIGHTS);
        switch (arena) {
            case HEIGHTS -> {
                if (same) {
                    return;
                }
                // The landing gives way (wood breaking, falling into the dark): holes (not under anyone), then its rim.
                int fell = 0;
                for (int x = -7; x <= 7; x++) for (int z = 45; z <= 59; z++) {
                    BlockPos p = new BlockPos(arena.x + x, LANDING, z);
                    float r = (float) Math.sqrt(x * x + (z - 52) * (z - 52)) / 7.5F;
                    boolean hole = phase == 3 && r > 0.72F || random.nextFloat() < 0.18F;
                    if (hole && !underSomeone(level, p) && Math.abs(x) + Math.abs(z - 52) > 2) {
                        crumble(level, p, fell++ % 6 == 0);
                    }
                }
            }
            case SPIDERS -> {
                // The webs spread; then the lights go out.
                int x0 = arena.x - SPIDERS_HALF, across = 2 * SPIDERS_HALF + 1;
                for (int i = 0; i < 40; i++) {
                    BlockPos p = new BlockPos(x0 + random.nextInt(across), SPIDERS_FLOOR + 2 + random.nextInt(4), -SPIDERS_HALF + random.nextInt(across));
                    if (level.getBlockState(p).isAir() && level.getEntitiesOfClass(ServerPlayer.class, new net.minecraft.world.phys.AABB(p).inflate(2)).isEmpty()) {
                        level.setBlock(p, Blocks.COBWEB.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
                if (phase == 3 && !same) {
                    lights(level, arena, 0);
                    sound(level, arena, SoundEvents.LANTERN_BREAK, 1);
                }
                sound(level, arena, se("ba_web"), 1);
            }
            case DROWNING -> {
                // Everything goes black a moment (not to be seen: the floor giving way, it gone deeper), then the hands
                // take everyone down (during: DROWNING).
                Fight fight = FIGHTS.get(arena);
                if (fight != null && (fight.blackAt < 0 || level.getGameTime() - fight.blackAt > BLACK_IN)) {
                    fight.blackAt = level.getGameTime();
                    for (ServerPlayer player : players) {
                        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player,
                                new com.omori.omorimod.network.FearBlackoutPayload(BLACK_IN, BLACK_HOLD, BLACK_OUT));
                    }
                }
            }
        }
        for (ServerPlayer player : players) {
            if (!same) {
                OmoriMessages.show(player, Component.translatable(KEY + "phase." + arena.id() + "." + phase));
            }
        }
    }

    /** Whether nothing of that arena's fear is for {@code player}: no OMORI, and the settings have it leave those alone. */
    private static boolean spared(Arena arena, ServerPlayer player) {
        return !JuiceUtil.isOmori(player) && FoeRules.of(arena.kind).others() == Others.IGNORES;
    }

    private static boolean underSomeone(ServerLevel level, BlockPos p) {
        return !level.getEntitiesOfClass(ServerPlayer.class, new net.minecraft.world.phys.AABB(p).inflate(0.6, 2, 0.6).move(0, 1, 0)).isEmpty();
    }

    /** Every tick of a fight: falling into the dark, drowning at the bottom, the dark over the eyes. */
    private static void during(ServerLevel level, Fight fight, SomethingMob fear, List<ServerPlayer> players, long now) {
        Arena arena = fight.arena;
        switch (arena) {
            case HEIGHTS -> {
                if (fear.getY() < LANDING - 6) {
                    Vec3 at = standing(level, arena, arena.fearAt());
                    fear.teleportTo(at.x, at.y, at.z);
                    fear.fallDistance = 0;
                }
            }
            case SPIDERS -> {
                if (fight.phase == 3 && fear.rules().may(SomethingSheets.WALLS_LIGHTS)) {
                    // The last stage: the dark over the eyes until the fight is over (kept up; gone a while after leaving).
                    for (ServerPlayer player : players) {
                        MobEffectInstance dark = player.getEffect(MobEffects.DARKNESS);
                        if (!spared(arena, player) && (dark == null || dark.getDuration() < 60)) {
                            player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 200, 0, false, false));
                        }
                    }
                }
                climbs(level, fight, fear, players, now);
            }
            case DROWNING -> {
                long black = fight.blackAt < 0 ? -1 : now - fight.blackAt;
                if (black == BLACK_IN) {
                    // All black: the floors over its stage give way (and their hands), it is at the bottom now. (A black
                    // hand holding anyone lets go: the hands at the bottom take everyone down next.)
                    while (fight.wellPhase < fight.phase) {
                        floorGives(level, arena, WELL_FLOORS[fight.wellPhase - 1]);
                        fight.wellPhase++;
                    }
                    sound(level, arena, se("se_bs_drowning"), 1);
                    letAllGo(fight, players);
                } else if (black == BLACK_IN + BLACK_HOLD) {
                    // The hands at the bottom take everyone down to it.
                    players.stream().filter(FearArena::inWell).forEach(player -> grab(level, fight, player));
                }
                handsAtTimes(level, fight, fear, players, now, black);
                // It stays at the bottom of the water against the far wall (SomethingMob.inItsWell).
                Vec3 at = inTheWaterAt(fight.wellPhase, fear.getBbWidth());
                fear.moveTo(at.x, at.y, at.z, 180, 0);
                fear.setYHeadRot(180);
                fear.setYBodyRot(180);
                fear.setDeltaMovement(Vec3.ZERO);
                holding(level, fight, players);
                if (now % BREATH_EVERY == 0 && fear.rules().may(SomethingSheets.WATER_BREATH)) {
                    // Under the water, breath goes, the more each stage (how long there is to beat it).
                    fight.breath += BREATH_TAKEN[Math.min(fight.phase, 3) - 1] * 1000F / fear.rules().wait(SomethingSheets.WATER_BREATH, 1000);
                    int taken = (int) fight.breath;
                    fight.breath -= taken;
                    for (ServerPlayer player : players) {
                        if (inWell(player) && !spared(arena, player) && player.isEyeInFluid(FluidTags.WATER) && player.getAirSupply() > 0) {
                            player.setAirSupply(Math.max(0, player.getAirSupply() - taken));
                        }
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- SPIDERS: up into the dark and down again

    /**
     * SPIDERS: the room (on SPIDERS_FLOOR): blocks about its middle each way, how tall; the dark over it, from so high over
     * the floor, thicker going up little by little (spidersDark), nothing seen from so high (client/FearArenaClient); how
     * high over the floor the fear hangs up there, out of sight.
     */
    public static final int SPIDERS_HALF = 20, SPIDERS_TALL = 44, SPIDERS_DARK_FROM = 6, SPIDERS_DARK_FULL = 30, HANG = 33;

    /** How much of what is {@code over} blocks over the fear of spiders' floor its dark hides (0 to 1, smoothly). */
    public static float spidersDark(double over) {
        float s = Mth.clamp((float) (over - SPIDERS_DARK_FROM) / (SPIDERS_DARK_FULL - SPIDERS_DARK_FROM), 0, 1);
        return s * s * (3 - 2 * s);
    }

    /** Its HEART at a stage's threshold: untouchable this long (ticks), going up into the dark meanwhile. */
    public static final int PHASE_SHIELD = 60;
    /**
     * Its showing itself (ticks from someone coming into the room): the camera taken up into the dark before them; it
     * drops out of it (from WALLS_DROP) onto the floor before them (WALLS_LAND: the scare); the fight from
     * WALLS_REVEAL_TICKS.
     */
    public static final int WALLS_DROP = 26, WALLS_LAND = 40, WALLS_REVEAL_TICKS = 65;
    /**
     * In the fight, every so long on the floor (by stage: 10, 9, 8 seconds) it goes up into the dark, fast (CLIMB_UP
     * ticks), and stays there unseen (UP_WAIT); then one of:
     * <ul>
     *     <li>AMBUSH: it comes down slowly behind someone (AMBUSH_DOWN ticks, from AMBUSH_FROM over the floor to
     *     AMBUSH_TO). Looked at before that: their camera turned to it, the scare, no more; not: the camera turned to it,
     *     the scare and a blow much worse than its others (AMBUSH_SHARE). Down on the floor after, either way.</li>
     *     <li>DROP: down somewhere in the room, DROP_TICKS in all.</li>
     *     <li>RAIN: up there a while (RAIN_TICKS), its BABY SPIDERS dropping out of the dark all over the room, anywhen
     *     (more each stage, RAIN_SPIDERS; never hurt by the fall); then down somewhere.</li>
     * </ul>
     * Each of the three as often as the others; as the settings say, if they do (foe/book/SomethingSheets).
     */
    public static final int CLIMB_FIRST = 10 * 20, CLIMB_LAST = 8 * 20;
    public static final int[] CLIMB_EVERY = {CLIMB_FIRST, 9 * 20, CLIMB_LAST};
    public static final int CLIMB_UP = 10, UP_WAIT = 40, AMBUSH_DOWN = 40, DROP_TICKS = 40, RAIN_TICKS = 60, FALL_TICKS = 6;
    public static final float AMBUSH_FROM = 15, AMBUSH_TO = 5, AMBUSH_SHARE = 0.5F;
    public static final int RAIN_MIDDLE = 7;
    public static final int[] RAIN_SPIDERS = {4, RAIN_MIDDLE, 10};
    public static final int AMBUSH = 0, DROP = 1, RAIN = 2;
    /** At most this many BABY SPIDERS about the room. */
    private static final int MOST_SPIDERS = 16;
    /** How far round from where one looks it is still seen (degrees). */
    private static final double SEEN_WITHIN = 35;
    /** The BABY SPIDERS it brings down (gone with its fight). */
    public static final String SPIDER_TAG = "omori_fear_spider";
    /** For tests: no going up at its times (only when {@link #climbNow} says). */
    private static boolean climbsOff;

    /** Where the fear of spiders is in going up into the dark and coming down again. */
    public enum Climb {
        NONE, UP, WAIT, AMBUSH, RAIN, DROP, FALL
    }

    /** Whether {@code entity} is in the fear of spiders' room. */
    public static boolean inRoom(Entity entity) {
        return isIn(entity.level()) && Arena.at(entity.getX()) == Arena.SPIDERS && Math.abs(entity.getX() - Arena.SPIDERS.x - 0.5) < SPIDERS_HALF + 1
                && Math.abs(entity.getZ() - 0.5) < SPIDERS_HALF + 1 && entity.getY() > SPIDERS_FLOOR - 1 && entity.getY() < SPIDERS_FLOOR + SPIDERS_TALL;
    }

    /** For tests: its going up into the dark at its times on or off. */
    public static void climbsForTests(boolean on) {
        climbsOff = !on;
    }

    /** For tests: up into the dark now, then {@code move} (AMBUSH, DROP, RAIN). */
    public static void climbNow(int move) {
        Fight fight = FIGHTS.get(Arena.SPIDERS);
        if (fight != null) {
            fight.nextClimb = 0;
            fight.forcedMove = move;
        }
    }

    /** For tests: where the fear of spiders is in going up and down (NONE: on the floor, or no fight). */
    public static Climb climbing() {
        Fight fight = FIGHTS.get(Arena.SPIDERS);
        return fight == null ? Climb.NONE : fight.climb;
    }

    /** The fear of spiders showing itself to {@code seer}, come into its room: up in the dark before them, still. */
    private static void spidersReveal(ServerLevel level, Fight fight, List<ServerPlayer> players, ServerPlayer seer) {
        Vec3 land = inside(seer.position().add(Vec3.directionFromRotation(0, seer.getYRot()).scale(7)), 3);
        land = new Vec3(land.x, SPIDERS_FLOOR + 1, land.z);
        SomethingMob fear = spawnFear(level, fight.arena, players, land.add(0, HANG - 1, 0));
        fear.setNoAi(true);
        fear.setNoGravity(true);
        fear.setInvulnerable(true);
        fear.setRevealed(false);
        is(fight, fear);
        fight.revealAt = level.getGameTime();
        fight.climbTo = land;
        for (ServerPlayer player : players) {
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player,
                    new com.omori.omorimod.network.FearRevealPayload(fear.getId(), WALLS_REVEAL_TICKS, 2, 16, WALLS_LAND + 2));
        }
        level.playSound(null, land.x, land.y + 8, land.z, se("ba_web"), SoundSource.HOSTILE, 1.2F, 0.6F);
    }

    /** The fear of spiders showing itself, tick by tick: still up in the dark, then dropping out of it; the scare; then the fight. */
    private static void spidersRevealing(ServerLevel level, Fight fight, SomethingMob fear, List<ServerPlayer> players, long now) {
        long t = now - fight.revealAt;
        Vec3 land = fight.climbTo;
        if (t >= WALLS_DROP && t <= WALLS_LAND) {
            float k = (t - WALLS_DROP) / (float) (WALLS_LAND - WALLS_DROP);
            place(fear, land.x, land.y + (HANG - 1) * (1 - k * k), land.z);
        }
        if (t == WALLS_DROP) {
            level.playSound(null, land.x, land.y + 6, land.z, se("se_bs_creature"), SoundSource.HOSTILE, 1.4F, 0.7F);
        }
        if (t == WALLS_LAND) {
            for (ServerPlayer player : players) {
                scareSounds(level, player);
            }
            level.playSound(null, land.x, land.y, land.z, SoundEvents.SPIDER_STEP, SoundSource.HOSTILE, 2, 0.5F);
        }
        if (t >= WALLS_REVEAL_TICKS) {
            fight.revealAt = -1;
            fear.setNoAi(false);
            fear.setNoGravity(false);
            fear.setInvulnerable(false);
            fear.setRevealed(true);
            climbsAgain(fight, now);
        }
    }

    /** What it goes up into the dark for: AMBUSH, DROP or RAIN. */
    private static FoeSkill climbFor(int move) {
        return move == AMBUSH ? SomethingSheets.WALLS_AMBUSH : move == DROP ? SomethingSheets.WALLS_CLIMB : SomethingSheets.WALLS_SPIDERS;
    }

    /** How often it does each of the three at the fight's stage, as the settings say (times a tick): as it comes, each one time in three it goes up. */
    private static double[] climbsOften(Fight fight) {
        FoeRules rules = FoeRules.of(fight.arena.kind);
        double[] often = new double[3];
        for (int move = 0; move < often.length; move++) {
            often[move] = rules.may(climbFor(move)) ? 1.0 / rules.wait(climbFor(move), often.length * CLIMB_EVERY[Math.min(fight.phase, 3) - 1]) : 0;
        }
        return often;
    }

    /** Whether it goes up into the dark at all: not with none of the three to do. */
    private static boolean climbsEver(Fight fight) {
        return java.util.Arrays.stream(climbsOften(fight)).sum() > 0;
    }

    /** From now, when it next goes up into the dark (-1: it does not). */
    private static void climbsAgain(Fight fight, long now) {
        double all = java.util.Arrays.stream(climbsOften(fight)).sum();
        fight.nextClimb = all <= 0 ? -1 : now + Math.max(1, Math.round(1 / all));
    }

    /** Which of the three now: those it does more often, more often (none of them to do: down again). */
    private static int climbsMove(Fight fight, RandomSource random) {
        double[] often = climbsOften(fight);
        double at = random.nextDouble() * java.util.Arrays.stream(often).sum();
        for (int move = 0; move < often.length; move++) {
            at -= often[move];
            if (at < 0) {
                return move;
            }
        }
        return DROP;
    }

    /** OMORI's scare, loud: at {@code player}. */
    private static void scareSounds(ServerLevel level, ServerPlayer player) {
        level.playSound(null, player.getX(), player.getY(), player.getZ(), se("se_bs_scare5"), SoundSource.HOSTILE, 2, 1);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), se("se_bs_scare3"), SoundSource.HOSTILE, 1.6F, 0.9F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), se("ba_something_bite"), SoundSource.HOSTILE, 1.4F, 0.7F);
    }

    /**
     * Its HEART at a stage's threshold: untouchable a while (PHASE_SHIELD), and up into the dark at once (unless it is up
     * there or on its way already).
     */
    private static void shieldAndClimb(ServerLevel level, Fight fight, SomethingMob fear, long now) {
        if (fear.rules().may(SomethingSheets.WALLS_SHIELD)) {
            fear.setInvulnerable(true);
            fight.shieldUntil = now + fear.rules().lasts(SomethingSheets.WALLS_SHIELD, PHASE_SHIELD);
        }
        level.playSound(null, fear.getX(), fear.getY() + 2, fear.getZ(), se("se_bs_creature"), SoundSource.HOSTILE, 1.6F, 0.8F);
        if (fight.climb == Climb.NONE && climbsEver(fight)) {
            startClimb(level, fight, fear, now);
        }
    }

    /** Up its cord into the dark, fast: nothing of its own any more (its turn under way left undone). */
    private static void startClimb(ServerLevel level, Fight fight, SomethingMob fear, long now) {
        fight.climbFrom = fear.position();
        climb(fight, Climb.UP, now);
        fear.setNoAi(true);
        fear.setNoGravity(true);
        fear.getNavigation().stop();
        fear.dropTurn();
        level.playSound(null, fear.getX(), fear.getY() + 3, fear.getZ(), se("ba_web"), SoundSource.HOSTILE, 1.4F, 1.3F);
    }

    /** For tests: whether the fear of spiders is untouchable now, a stage's threshold just past. */
    public static boolean shielded() {
        Fight fight = FIGHTS.get(Arena.SPIDERS);
        return fight != null && fight.shieldUntil >= 0;
    }

    /** Up into the dark and down again (see CLIMB_EVERY), tick by tick. */
    private static void climbs(ServerLevel level, Fight fight, SomethingMob fear, List<ServerPlayer> players, long now) {
        int stage = Math.min(fight.phase, 3) - 1;
        RandomSource random = level.getRandom();
        FoeRules rules = fear.rules();
        if (fight.shieldUntil >= 0 && now >= fight.shieldUntil) {
            fight.shieldUntil = -1;
            fear.setInvulnerable(false);
        }
        if (fight.climb == Climb.NONE) {
            if (fight.nextClimb < 0) {
                climbsAgain(fight, now);
            }
            if (fight.nextClimb >= 0 && now >= fight.nextClimb && (!climbsOff || fight.nextClimb == 0)) {
                // (Set to do none of the three since: it stays.)
                if (fight.forcedMove >= 0 || climbsEver(fight)) {
                    startClimb(level, fight, fear, now);
                } else {
                    fight.nextClimb = -1;
                }
            }
            return;
        }
        long t = now - fight.climbSince;
        double floor = SPIDERS_FLOOR + 1, hang = SPIDERS_FLOOR + HANG;
        Vec3 from = fight.climbFrom, to = fight.climbTo;
        switch (fight.climb) {
            case UP -> {
                float k = Math.min(1, t / (float) CLIMB_UP);
                place(fear, from.x, Mth.lerp(k * k, from.y, hang), from.z);
                if (t >= CLIMB_UP) {
                    climb(fight, Climb.WAIT, now);
                }
            }
            case WAIT -> {
                place(fear, from.x, hang, from.z);
                if (t >= UP_WAIT) {
                    int move = fight.forcedMove >= 0 ? fight.forcedMove : climbsMove(fight, random);
                    fight.forcedMove = -1;
                    List<ServerPlayer> there = players.stream().filter(p -> inRoom(p) && p.isAlive() && fear.after(p)).toList();
                    if (move == AMBUSH && !there.isEmpty()) {
                        // Behind someone, high in the dark yet, coming down slowly.
                        ServerPlayer target = there.get(random.nextInt(there.size()));
                        Vec3 behind = inside(target.position().subtract(Vec3.directionFromRotation(0, target.getYRot()).scale(3)), 2);
                        fight.ambushed = target.getUUID();
                        fight.climbFrom = new Vec3(behind.x, SPIDERS_FLOOR + AMBUSH_FROM, behind.z);
                        place(fear, behind.x, fight.climbFrom.y, behind.z);
                        climb(fight, Climb.AMBUSH, now);
                    } else if (move == RAIN) {
                        fight.rainAt.clear();
                        for (int i = 0; i < rules.many(SomethingSheets.WALLS_SPIDERS, RAIN_SPIDERS[stage]); i++) {
                            // (From its first tick up there: tick 0 is the one it comes to it.)
                            fight.rainAt.add(1 + random.nextInt(RAIN_TICKS - 1));
                        }
                        climb(fight, Climb.RAIN, now);
                        level.playSound(null, from.x, floor + SPIDERS_DARK_FROM, from.z, se("se_bugs4"), SoundSource.HOSTILE, 2, 0.8F);
                    } else {
                        dropSomewhere(level, fight, now);
                    }
                }
            }
            case AMBUSH -> {
                ServerPlayer target = players.stream().filter(p -> p.getUUID().equals(fight.ambushed)).findFirst().orElse(null);
                // (Seen coming for so long: coming down, and its fall the last of it.)
                int down = Math.max(0, rules.warning(SomethingSheets.WALLS_AMBUSH) - FALL_TICKS);
                float k = down == 0 ? 1 : Math.min(1, t / (float) down);
                place(fear, from.x, SPIDERS_FLOOR + Mth.lerp(k, AMBUSH_FROM, AMBUSH_TO), from.z);
                if (target == null || !target.isAlive() || !inRoom(target)) {
                    fight.ambushed = null;
                    fight.climbFrom = fear.position();
                    climb(fight, Climb.FALL, now);
                } else if (looksAt(target, fear) || t >= down) {
                    // Their camera turned to it, the scare; not seen in time, its blow too (once down).
                    fight.ambushHits = !looksAt(target, fear);
                    net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(target,
                            new com.omori.omorimod.network.FearRevealPayload(fear.getId(), 22, 0, 5, 2));
                    scareSounds(level, target);
                    fight.climbFrom = fear.position();
                    climb(fight, Climb.FALL, now);
                }
            }
            case RAIN -> {
                place(fear, from.x, hang, from.z);
                for (int at : fight.rainAt) {
                    if (at == t) {
                        dropSpider(level, fear, players, random);
                    }
                }
                if (t >= RAIN_TICKS) {
                    dropSomewhere(level, fight, now);
                }
            }
            case DROP -> {
                // Down its cord, slowing as it comes to the floor.
                float k = Math.min(1, t / (float) DROP_TICKS), e = 1 - (1 - k) * (1 - k);
                place(fear, to.x, Mth.lerp(e, hang, floor), to.z);
                if (t >= DROP_TICKS) {
                    landed(level, fight, fear, players, now);
                }
            }
            case FALL -> {
                float k = Math.min(1, t / (float) FALL_TICKS);
                place(fear, from.x, Mth.lerp(k * k, from.y, floor), from.z);
                if (t >= FALL_TICKS) {
                    landed(level, fight, fear, players, now);
                }
            }
            default -> {
            }
        }
    }

    private static void climb(Fight fight, Climb climb, long now) {
        fight.climb = climb;
        fight.climbSince = now;
    }

    /** Down somewhere in the room (over it in the dark first: not seen going there). */
    private static void dropSomewhere(ServerLevel level, Fight fight, long now) {
        RandomSource random = level.getRandom();
        int most = SPIDERS_HALF - 4;
        fight.climbTo = new Vec3(Arena.SPIDERS.x + 0.5 + random.nextInt(2 * most + 1) - most, SPIDERS_FLOOR + 1, 0.5 + random.nextInt(2 * most + 1) - most);
        climb(fight, Climb.DROP, now);
        level.playSound(null, fight.climbTo.x, SPIDERS_FLOOR + SPIDERS_DARK_FROM, fight.climbTo.z, se("ba_web"), SoundSource.HOSTILE, 1.2F, 0.8F);
    }

    /** On the floor again: its blow if it came down on someone unseen; then on as before. */
    private static void landed(ServerLevel level, Fight fight, SomethingMob fear, List<ServerPlayer> players, long now) {
        place(fear, fear.getX(), SPIDERS_FLOOR + 1, fear.getZ());
        fear.setNoAi(false);
        fear.setNoGravity(false);
        level.playSound(null, fear.getX(), fear.getY(), fear.getZ(), SoundEvents.SPIDER_STEP, SoundSource.HOSTILE, 2, 0.5F);
        if (fight.ambushHits) {
            players.stream().filter(p -> p.getUUID().equals(fight.ambushed) && p.isAlive() && inRoom(p)).findFirst()
                    .ifPresent(target -> fear.ambush(target, fear.rules().share(SomethingSheets.WALLS_AMBUSH)));
        }
        fight.ambushed = null;
        fight.ambushHits = false;
        fight.climb = Climb.NONE;
        climbsAgain(fight, now);
    }

    /** Where it is put, held there (nothing of its own moving it). */
    private static void place(SomethingMob fear, double x, double y, double z) {
        fear.moveTo(x, y, z, fear.getYRot(), 0);
        fear.setDeltaMovement(Vec3.ZERO);
        fear.fallDistance = 0;
    }

    /** {@code at} kept inside the room, {@code margin} blocks from its walls. */
    private static Vec3 inside(Vec3 at, double margin) {
        double cx = Arena.SPIDERS.x + 0.5, most = SPIDERS_HALF + 0.5 - margin;
        return new Vec3(Mth.clamp(at.x, cx - most, cx + most), at.y, Mth.clamp(at.z, 0.5 - most, 0.5 + most));
    }

    /** Whether {@code player} looks at the fear (what comes down of it out of the dark), seeing it. */
    private static boolean looksAt(ServerPlayer player, SomethingMob fear) {
        Vec3 eye = player.getEyePosition(), to = new Vec3(fear.getX(), fear.getY() + 1.5, fear.getZ()).subtract(eye).normalize();
        return player.getViewVector(1).dot(to) > Math.cos(Math.toRadians(SEEN_WITHIN)) && player.hasLineOfSight(fear);
    }

    /** A BABY SPIDER out of the dark somewhere over the room, falling (unhurt) to the floor, after someone there. */
    private static void dropSpider(ServerLevel level, SomethingMob fear, List<ServerPlayer> players, RandomSource random) {
        Arena arena = Arena.SPIDERS;
        if (level.getEntitiesOfClass(SomethingMob.class, new net.minecraft.world.phys.AABB(arena.x - 40, SPIDERS_FLOOR - 2, -40, arena.x + 40,
                SPIDERS_FLOOR + SPIDERS_TALL, 40), m -> m.getTags().contains(SPIDER_TAG)).size() >= fear.rules().many(SomethingSheets.WALLS_SPIDERS, MOST_SPIDERS)) {
            return;
        }
        SomethingMob spider = SomethingEntities.type(SomethingKind.BABY_SPIDER).create(level);
        if (spider == null) {
            return;
        }
        int most = SPIDERS_HALF - 2;
        spider.moveTo(arena.x + 0.5 + (random.nextDouble() * 2 - 1) * most, SPIDERS_FLOOR + SPIDERS_DARK_FULL + 2,
                0.5 + (random.nextDouble() * 2 - 1) * most, random.nextFloat() * 360, 0);
        spider.broughtBy(fear);
        spider.finalizeSpawn(level, level.getCurrentDifficultyAt(spider.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
        spider.addTag(SPIDER_TAG);
        List<ServerPlayer> there = players.stream().filter(p -> inRoom(p) && p.isAlive() && spider.after(p)).toList();
        if (!there.isEmpty()) {
            spider.setTarget(there.get(random.nextInt(there.size())));
        }
        level.addFreshEntity(spider);
    }

    // ---------------------------------------------------------------- DROWNING: a black hand now and then

    /**
     * DROWNING: a black hand comes for someone every so long (by stage: 13, 10, 7 seconds; from when the last let go),
     * holds it and pulls it (1.5 blocks a second) to somewhere in the stage's water (its floor, or a black rock in the
     * wall), and holds it there until it struggles free: keys pressed in turn, a letter then SPACE, so many times by stage
     * (client/FearStruggleScreen): some GRAB_HOLDS ticks of it.
     */
    public static final int GRAB_FIRST = 13 * 20, GRAB_LAST = 7 * 20, GRAB_HOLDS = 4 * 20;
    public static final int[] GRAB_EVERY = {GRAB_FIRST, 10 * 20, GRAB_LAST};
    public static final int[] GRAB_KEYS = {3, 4, 5};
    private static final double GRAB_PULL = 1.5 / 20;
    /** Ticks its rush at them takes, and its shutting on them: they cannot move meanwhile, and it pulls only after. */
    public static final int GRAB_REACH = 9;
    private static final int GRAB_SHUTS = 6;
    /** The letters asked for (none of them confusable with another). */
    private static final String GRAB_LETTERS = "BCFGHJKLMNPRTVXYZ";
    /** For tests: no hands at their times (only when {@link #grabSoon} says). */
    private static boolean grabsOff;

    /** Someone a black hand holds: where it pulls it to, where the hand comes out of, the keys it must press to get free. */
    private record Grab(Vec3 to, Vec3 hand, String keys, long since) {
    }

    /** For tests: the black hands at their times on or off. */
    public static void grabsForTests(boolean on) {
        grabsOff = !on;
    }

    /** /something water minigame: under the water of the fear of drowning's fight, a black hand coming for someone. */
    public static void grabNow(ServerPlayer player) {
        if (!inWell(player)) {
            // (The way into this one is its water.)
            enter(player, Arena.DROWNING);
        }
        Fight fight = FIGHTS.get(Arena.DROWNING);
        if (fight != null) {
            // (A moment to see where one is.)
            fight.nextGrab = player.level().getGameTime() + 40;
            fight.grabAsked = true;
        }
    }

    /** For tests: a black hand for someone in the fear of drowning's well now. */
    public static void grabSoon() {
        Fight fight = FIGHTS.get(Arena.DROWNING);
        if (fight != null) {
            fight.nextGrab = 0;
            fight.grabAsked = true;
        }
    }

    /** For tests: where the black hand holding {@code player} pulls it to (null: none holds it). */
    @Nullable
    public static Vec3 grabbedTo(ServerPlayer player) {
        Fight fight = FIGHTS.get(Arena.DROWNING);
        Grab grab = fight == null ? null : fight.grabbed.get(player.getUUID());
        return grab == null ? null : grab.to;
    }

    private static void handsAtTimes(ServerLevel level, Fight fight, SomethingMob fear, List<ServerPlayer> players, long now, long black) {
        int stage = Math.min(fight.wellPhase, 3) - 1;
        FoeRules rules = fear.rules();
        if (fight.nextGrab < 0) {
            fight.nextGrab = now + rules.wait(SomethingSheets.WATER_HAND, GRAB_EVERY[stage]);
        }
        boolean blackout = black >= 0 && black <= BLACK_IN + BLACK_HOLD;
        if (now >= fight.nextGrab && !blackout && (!grabsOff || fight.nextGrab == 0) && (fight.grabAsked || rules.may(SomethingSheets.WATER_HAND))) {
            List<ServerPlayer> free = players.stream().filter(p -> inWell(p) && !fight.held.containsKey(p.getUUID())
                    && !fight.grabbed.containsKey(p.getUUID()) && fear.after(p)).toList();
            fight.grabAsked = false;
            if (!free.isEmpty()) {
                ServerPlayer player = free.get(level.getRandom().nextInt(free.size()));
                Grab spot = grabTo(level, fight, player);
                StringBuilder keys = new StringBuilder();
                // (As long as it is set to hold: so many more keys, or fewer.)
                for (int i = 0; i < Math.max(1, rules.lasts(SomethingSheets.WATER_HAND, GRAB_KEYS[stage])); i++) {
                    keys.append(GRAB_LETTERS.charAt(level.getRandom().nextInt(GRAB_LETTERS.length()))).append(' ');
                }
                Vec3 hand = spot.hand;
                fight.grabbed.put(player.getUUID(), new Grab(spot.to, hand, keys.toString(), now));
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                        new com.omori.omorimod.network.FearGrabPayload(player.getId(), true, hand.x, hand.y, hand.z, keys.toString()));
                level.playSound(null, player.getX(), player.getY(), player.getZ(), se("se_bs_creature"), SoundSource.HOSTILE, 1, 0.7F);
                OmoriMessages.show(player, Component.translatable(KEY + "grabbed"));
            }
            fight.nextGrab = now + rules.wait(SomethingSheets.WATER_HAND, GRAB_EVERY[stage]);
        }
        // Held: pulled to where the hand pulls it, and kept there.
        for (ServerPlayer player : players) {
            Grab grab = fight.grabbed.get(player.getUUID());
            if (grab == null) {
                continue;
            }
            if (now - grab.since == GRAB_SHUTS) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(), se("ba_grab"), SoundSource.HOSTILE, 1, 0.8F);
            }
            Vec3 way = grab.to.subtract(player.position());
            double far = way.length();
            Vec3 pull = far > 0.3 ? way.scale(Math.min(GRAB_PULL, far) / far) : way.scale(0.5);
            // (Seized where it is first: nothing gets it away from the hand coming.)
            if (now - grab.since < GRAB_REACH) {
                pull = Vec3.ZERO;
            }
            player.setDeltaMovement(pull);
            player.hurtMarked = true;
            player.fallDistance = 0;
        }
        fight.grabbed.keySet().removeIf(id -> players.stream().noneMatch(p -> p.getUUID().equals(id)));
    }

    /**
     * Where the black hand pulls {@code player}: in the stage's water (from its bottom up to the floor that gave way, or
     * the water's top), on its floor or at a black rock in its walls (half the time each, if there are rocks); and where
     * the hand comes out of (the floor there, the rock's face). (No keys yet.)
     */
    private static Grab grabTo(ServerLevel level, Fight fight, ServerPlayer player) {
        RandomSource random = level.getRandom();
        int cx = Arena.DROWNING.x, bottom = wellBottom(fight.wellPhase);
        int top = fight.wellPhase <= 1 ? WELL_TOP - 1 : WELL_FLOORS[fight.wellPhase - 2] - 1;
        if (random.nextBoolean()) {
            // Before a black rock in the wall: the water next to it, on the inside (room there for someone, and on the
            // way in to it).
            List<Grab> rocks = new java.util.ArrayList<>();
            for (int x = -WELL_HALF; x <= WELL_HALF; x++) for (int z = -WELL_HALF; z <= WELL_HALF; z++) for (int y = bottom + 2; y < top - 1; y++) {
                BlockPos at = new BlockPos(cx + x, y, z);
                if (!water(level, at)) {
                    continue;
                }
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    // (The rock between it and the wall: it looks out of the well's middle.)
                    boolean out = side.getStepX() * x + side.getStepZ() * z > 0;
                    if (out && level.getBlockState(at.relative(side)).is(FearArenaBlocks.DARK.get()) && water(level, at.relative(side.getOpposite()))) {
                        Vec3 to = new Vec3(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
                        rocks.add(new Grab(to, to.add(side.getStepX() * 0.5, 0.3, side.getStepZ() * 0.5), "", 0));
                        break;
                    }
                }
            }
            if (!rocks.isEmpty()) {
                return rocks.get(random.nextInt(rocks.size()));
            }
        }
        // On its floor somewhere (not where it stands).
        Vec3 at = new Vec3(cx + 0.5, bottom + 1, 0.5);
        for (int tries = 0; tries < 20; tries++) {
            Vec3 there = new Vec3(cx - 8 + random.nextInt(17) + 0.5, bottom + 1, -8 + random.nextInt(17) + 0.5);
            if (there.distanceTo(player.position()) > 4) {
                at = there;
                break;
            }
        }
        return new Grab(at, at, "", 0);
    }

    /** Water at {@code at} and over it: room for someone. */
    private static boolean water(ServerLevel level, BlockPos at) {
        return level.getBlockState(at).is(Blocks.WATER) && level.getBlockState(at.above()).is(Blocks.WATER);
    }

    /** It pressed the keys in turn (FearStrugglePayload): free of the black hand. */
    public static void struggledFree(ServerPlayer player) {
        Fight fight = FIGHTS.get(Arena.DROWNING);
        if (fight != null && fight.grabbed.remove(player.getUUID()) != null) {
            letGo(player);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED,
                    SoundSource.PLAYERS, 0.8F, 1.2F);
            fight.nextGrab = Math.max(fight.nextGrab, player.level().getGameTime()
                    + FoeRules.of(fight.arena.kind).wait(SomethingSheets.WATER_HAND, GRAB_EVERY[Math.min(fight.wellPhase, 3) - 1]));
        }
    }

    private static void letAllGo(Fight fight, List<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            if (fight.grabbed.remove(player.getUUID()) != null) {
                letGo(player);
            }
        }
    }

    private static void letGo(ServerPlayer player) {
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new com.omori.omorimod.network.FearGrabPayload(player.getId(), false, 0, 0, 0, ""));
    }

    /** DROWNING: the breath (of a player's 300) the fight takes under its water every BREATH_EVERY ticks, by stage: 4, 8, 16 a second. */
    public static final int BREATH_EVERY = 5;
    public static final int[] BREATH_TAKEN = {1, 2, 4};

    /**
     * Whether {@code entity}'s breath is the fear of drowning's fight's (effect/Breath): down in its well while it goes on,
     * under its water none comes back and none goes by itself, only as the fight takes it (BREATH_TAKEN) — how long there
     * is to beat it; out of it, drowning.
     */
    public static boolean holdsBreath(Entity entity) {
        Fight fight = FIGHTS.get(Arena.DROWNING);
        return fight != null && !fight.won && fight.fear != null && entity instanceof net.minecraft.world.entity.player.Player
                && !entity.level().isClientSide && inWell(entity);
    }

    /** The black hands at the bottom of the water take {@code player} down to it (seen: FearHandsPayload). */
    private static void grab(ServerLevel level, Fight fight, ServerPlayer player) {
        if (fight.held.containsKey(player.getUUID())) {
            return;
        }
        fight.held.put(player.getUUID(), new Held(player.getY(), 0));
        int bottom = wellBottom(fight.wellPhase);
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new com.omori.omorimod.network.FearHandsPayload(player.getId(), true, bottom + 1));
        level.playSound(null, player.getX(), player.getY(), player.getZ(), se("se_bs_drowning"), SoundSource.HOSTILE, 1, 0.7F);
        OmoriMessages.show(player, Component.translatable(KEY + "held"));
    }

    /**
     * Each tick in the well: those the hands hold are pulled down until they are as deep as it is, then let go; and
     * whoever swims up into what the water was before (over the floor that gave way) is taken down again.
     */
    private static void holding(ServerLevel level, Fight fight, List<ServerPlayer> players) {
        double down = wellBottom(fight.wellPhase) + 1;
        for (ServerPlayer player : players) {
            Held held = fight.held.get(player.getUUID());
            if (held == null) {
                if (fight.wellPhase >= 2 && inWell(player) && player.getY() > WELL_FLOORS[fight.wellPhase - 2] - 1.5) {
                    grab(level, fight, player);
                }
                continue;
            }
            if (player.getY() <= down + 0.4) {
                // Down with it: let go.
                fight.held.remove(player.getUUID());
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                        new com.omori.omorimod.network.FearHandsPayload(player.getId(), false, (int) down));
                continue;
            }
            Vec3 v = player.getDeltaMovement();
            player.setDeltaMovement(v.x * 0.3, -DRAGGED, v.z * 0.3);
            player.hurtMarked = true;
            player.fallDistance = 0;
            // (Held fast against something in the way: straight down past it.)
            int stuck = player.getY() > held.lastY - 0.1 ? held.stuck + 1 : 0;
            if (stuck > 10) {
                player.teleportTo(level, player.getX(), down, player.getZ(), player.getYRot(), player.getXRot());
                stuck = 0;
            }
            fight.held.put(player.getUUID(), new Held(player.getY(), stuck));
        }
        fight.held.keySet().removeIf(id -> players.stream().noneMatch(p -> p.getUUID().equals(id)));
    }

    /** What falling into the dark takes: that part of the most HEART of whoever falls. */
    public static final float FALL_SHARE = 0.25F;

    /** Fallen into the dark (off the stairs, through the landing): back on what is left of the landing, hurt, afraid. */
    private static void fallen(ServerLevel level, Arena arena, List<ServerPlayer> players) {
        FoeRules rules = FoeRules.of(arena.kind);
        for (ServerPlayer player : players) {
            if (player.getY() < FALLEN) {
                Vec3 back = standing(level, arena, new Vec3(arena.x + 0.5, LANDING + 1, 52.5));
                player.teleportTo(level, back.x, back.y, back.z, player.getYRot(), player.getXRot());
                player.fallDistance = 0;
                // (As hard as the fear's blows are set to be, its own or nobody's: it may not be there yet.)
                float takes = !rules.may(SomethingSheets.DARK_FALL) || spared(arena, player) ? 0 : rules.share(SomethingSheets.DARK_FALL)
                        * rules.times(FoeStat.DAMAGE) * (JuiceUtil.isOmori(player) ? 1 : rules.times(FoeStat.OTHERS_DAMAGE));
                if (takes > 0) {
                    player.hurt(level.damageSources().fall(), player.getMaxHealth() * takes);
                    EmotionUtil.setAndSync(player, Emotion.AFRAID);
                }
                OmoriMessages.show(player, Component.translatable(KEY + "fell"));
            }
        }
    }

    /** A spot on the landing with ground under it, the nearest to {@code near}. */
    private static Vec3 standing(ServerLevel level, Arena arena, Vec3 near) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int x = -7; x <= 7; x++) for (int z = 45; z <= 59; z++) {
            BlockPos p = new BlockPos(arena.x + x, LANDING, z);
            double distance = p.getCenter().distanceToSqr(near.x, LANDING + 0.5, near.z);
            if (distance < bestDistance && !level.getBlockState(p).isAir()) {
                best = p;
                bestDistance = distance;
            }
        }
        // (Nothing left: where it was.)
        return best == null ? new Vec3(near.x, LANDING + 1, near.z) : new Vec3(best.getX() + 0.5, LANDING + 1, best.getZ() + 0.5);
    }

    // ---------------------------------------------------------------- building

    /** The arena as new: cleared, then built again (the same each time). */
    static void build(ServerLevel level, Arena arena) {
        RandomSource random = RandomSource.create(arena.ordinal() * 31L + 7);
        switch (arena) {
            case HEIGHTS -> buildHeights(level, arena, random);
            case SPIDERS -> buildSpiders(level, arena, random);
            case DROWNING -> buildDrowning(level, arena, random);
        }
        // (No fire, no leftovers from whoever was there.)
        level.getEntitiesOfClass(Entity.class, new net.minecraft.world.phys.AABB(arena.x - 40, -64, -40, arena.x + 40, 320, 100),
                e -> !(e instanceof ServerPlayer)).forEach(Entity::discard);
    }

    private static BlockState wall() {
        return FearArenaBlocks.WALLPAPER.get().defaultBlockState();
    }

    private static BlockState floor() {
        return FearArenaBlocks.FLOOR.get().defaultBlockState();
    }

    private static BlockState dark() {
        return FearArenaBlocks.DARK.get().defaultBlockState();
    }

    /**
     * The house at night, at the top of each arena: its floor, its walls of wallpaper all round (a way out on its
     * {@code south} side, 3 wide, if not -1), its dark ceiling, cabinets and doors along its back wall, dim light.
     */
    private static void house(ServerLevel level, int x0, int y, int z0, int x1, int z1, int doorX, boolean doorSouth) {
        box(level, x0, y + 1, z0, x1, y + 4, z1, Blocks.AIR.defaultBlockState());
        box(level, x0, y, z0, x1, y, z1, floor());
        box(level, x0 - 1, y, z0 - 1, x1 + 1, y + 4, z0 - 1, wall());
        box(level, x0 - 1, y, z1 + 1, x1 + 1, y + 4, z1 + 1, wall());
        box(level, x0 - 1, y, z0, x0 - 1, y + 4, z1, wall());
        box(level, x1 + 1, y, z0, x1 + 1, y + 4, z1, wall());
        box(level, x0 - 1, y + 5, z0 - 1, x1 + 1, y + 5, z1 + 1, dark());
        int doorZ = doorSouth ? z1 + 1 : z0 - 1;
        box(level, doorX - 1, y + 1, doorZ, doorX + 1, y + 3, doorZ, Blocks.AIR.defaultBlockState());
        // (Its floor going on through the way out, not the wall's.)
        box(level, doorX - 1, y, doorZ, doorX + 1, y, doorZ, floor());
        // Sunny's house as in the hallucination: doors along the back wall, a moving box before each, the grandfather
        // clock in the corner, the window with its red light in the middle.
        int back = doorSouth ? z0 - 1 : z1 + 1, step = doorSouth ? 1 : -1;
        net.minecraft.core.Direction front = doorSouth ? net.minecraft.core.Direction.SOUTH : net.minecraft.core.Direction.NORTH;
        for (int x = x0 + 2; x <= x1 - 2; x += 6) {
            set(level, x, y + 1, back, facing(FearArenaBlocks.DOOR_LOWER.get(), front));
            set(level, x, y + 2, back, facing(FearArenaBlocks.DOOR_UPPER.get(), front));
            set(level, x + 2, y + 1, back + step, FearArenaBlocks.BOX.get().defaultBlockState());
        }
        set(level, x0, y + 1, back + step, facing(FearArenaBlocks.CLOCK_LOWER.get(), front));
        set(level, x0, y + 2, back + step, facing(FearArenaBlocks.CLOCK_UPPER.get(), front));
        if (x1 - x0 >= 12) {
            int mid = (x0 + x1) / 2;
            // (Its left as seen from the room.)
            set(level, mid, y + 2, back, facing(doorSouth ? FearArenaBlocks.WINDOW_LEFT.get() : FearArenaBlocks.WINDOW_RIGHT.get(), front));
            set(level, mid + 1, y + 2, back, facing(doorSouth ? FearArenaBlocks.WINDOW_RIGHT.get() : FearArenaBlocks.WINDOW_LEFT.get(), front));
        }
        for (int x = x0 + 3; x <= x1 - 3; x += 7) {
            light(level, new BlockPos(x, y + 4, (z0 + z1) / 2), 8);
        }
    }

    private static void buildHeights(ServerLevel level, Arena arena, RandomSource random) {
        int cx = arena.x;
        // The well of the dark: wallpaper walls round it, top to far below; nothing inside.
        // (Over the house too: a cord left there from before, its hand gone with what was cleared, hung bare.)
        box(level, cx - 11, 100, -8, cx + 11, HEIGHTS_ROOM + 4, 62, Blocks.AIR.defaultBlockState());
        box(level, cx - 12, 100, -9, cx - 12, HEIGHTS_ROOM + 5, 63, wall());
        box(level, cx + 12, 100, -9, cx + 12, HEIGHTS_ROOM + 5, 63, wall());
        box(level, cx - 12, 100, 63, cx + 12, HEIGHTS_ROOM + 5, 63, wall());
        box(level, cx - 12, 100, -9, cx + 12, HEIGHTS_ROOM - 1, -9, wall());
        box(level, cx - 12, HEIGHTS_ROOM + 5, 1, cx + 12, HEIGHTS_ROOM + 5, 63, dark());
        house(level, cx - 10, HEIGHTS_ROOM, -8, cx + 10, 0, cx, true);
        // (Out of its door straight onto the first step.)
        box(level, cx - 1, HEIGHTS_ROOM, 1, cx + 1, HEIGHTS_ROOM, 1, Blocks.AIR.defaultBlockState());
        // The long staircase down, 3 wide, no rail.
        for (int i = 0; i < STEPS; i++) {
            box(level, cx - 1, HEIGHTS_ROOM - 1 - i, 1 + i, cx + 1, HEIGHTS_ROOM - 1 - i, 1 + i, steps());
            if (i % 8 == 4) {
                light(level, new BlockPos(cx, HEIGHTS_ROOM + 2 - i, 1 + i), 6);
            }
        }
        // The landing far below, of the stairs' wood, already given way here and there all round its rim (not where the
        // stairs come down onto it).
        box(level, cx - 7, LANDING, 45, cx + 7, LANDING, 59, Blocks.AIR.defaultBlockState());
        for (int x = -7; x <= 7; x++) for (int z = 45; z <= 59; z++) {
            float r = (float) Math.sqrt(x * x + (z - 52) * (z - 52)) / 7.5F;
            boolean stairsFoot = Math.abs(x) <= 1 && z <= 47;
            if (stairsFoot || r < 0.8F || r < 1.08F && random.nextFloat() > (r - 0.8F) / 0.28F) {
                set(level, cx + x, LANDING, z, FearArenaBlocks.LANDING.get().defaultBlockState());
            }
        }
        for (int x = -6; x <= 6; x += 6) for (int z = 46; z <= 58; z += 6) {
            light(level, new BlockPos(cx + x, LANDING + 4, z), 8);
        }
        // Black cords hanging from the dark, all along the walls.
        for (int side = -1; side <= 1; side += 2) {
            for (int z = -6; z <= 61; z += 2 + random.nextInt(3)) {
                cord(level, cx + side * 11, z, HEIGHTS_ROOM + 4, cordLength(random));
            }
        }
        for (int x = -10; x <= 10; x += 2 + random.nextInt(3)) {
            cord(level, cx + x, 62, HEIGHTS_ROOM + 4, cordLength(random));
        }
    }

    /** A cord hanging from y down {@code length} blocks (where there is air), a black hand at its end reaching down. */
    /**
     * How long a cord hangs: half of them short, their hands up by the house; the others down to anywhere over the
     * landing (the dark hides what is far under one's feet: longer, their hands were never seen).
     */
    private static int cordLength(RandomSource random) {
        return random.nextBoolean() ? 5 + random.nextInt(8) : 8 + random.nextInt(42);
    }

    private static void cord(ServerLevel level, int x, int z, int top, int length) {
        BlockPos last = null;
        for (int y = top; y > top - length && y >= 101; y--) {
            BlockPos p = new BlockPos(x, y, z);
            if (level.getBlockState(p).isAir()) {
                level.setBlock(p, FearArenaBlocks.CORD.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                last = p;
            }
        }
        if (last != null) {
            level.setBlock(last, FearArenaBlocks.CORD_END.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** A step of the stairs: going down south, its high side north. */
    private static BlockState steps() {
        return FearArenaBlocks.STAIRS.get().defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING,
                net.minecraft.core.Direction.NORTH);
    }

    private static BlockState facing(Block block, net.minecraft.core.Direction front) {
        return block.defaultBlockState().setValue(FearArenaBlocks.Facing.FACING, front);
    }

    private static void buildSpiders(ServerLevel level, Arena arena, RandomSource random) {
        int cx = arena.x, y = SPIDERS_FLOOR, h = SPIDERS_HALF, top = y + SPIDERS_TALL;
        // The room (41 x 41, 40 high): its walls of wallpaper as high as one sees, black over that, up into the dark (its
        // dark, client/FearArenaClient, from SPIDERS_DARK_FROM up), its ceiling far up.
        box(level, cx - h, y + 1, -h, cx + h, top - 1, h, Blocks.AIR.defaultBlockState());
        box(level, cx - h, y, -h, cx + h, y, h, floor());
        int seen = y + SPIDERS_DARK_FULL;
        walls(level, cx - h - 1, -h - 1, cx + h + 1, h + 1, y, seen - 1, wall());
        walls(level, cx - h - 1, -h - 1, cx + h + 1, h + 1, seen, top, dark());
        box(level, cx - h - 1, top, -h - 1, cx + h + 1, top, h + 1, dark());
        // The hall from the house, into the room's south side.
        house(level, cx - 2, y, h + 2, cx + 2, h + 10, cx, false);
        box(level, cx - 1, y + 1, h + 1, cx + 1, y + 3, h + 1, Blocks.AIR.defaultBlockState());
        // The spiders' nests: black in the walls, webs over them.
        for (int i = 0; i < 44; i++) {
            int side = i % 4, along = -(h - 2) + random.nextInt(2 * h - 3), height = y + 1 + random.nextInt(6), w = 2 + random.nextInt(3);
            for (int a = 0; a < w; a++) for (int b = 0; b < 2 + random.nextInt(2); b++) {
                BlockPos p = switch (side) {
                    case 0 -> new BlockPos(cx + along + a, height + b, -h - 1);
                    case 1 -> new BlockPos(cx + along + a, height + b, h + 1);
                    case 2 -> new BlockPos(cx - h - 1, height + b, along + a);
                    default -> new BlockPos(cx + h + 1, height + b, along + a);
                };
                if (Math.abs(p.getX() - cx) <= h + 1 && Math.abs(p.getZ()) <= h + 1 && !(side == 1 && Math.abs(p.getX() - cx) <= 2)) {
                    level.setBlock(p, dark(), Block.UPDATE_CLIENTS);
                    BlockPos in = p.offset(side == 2 ? 1 : side == 3 ? -1 : 0, 0, side == 0 ? 1 : side == 1 ? -1 : 0);
                    if (random.nextBoolean() && level.getBlockState(in).isAir()) {
                        level.setBlock(in, Blocks.COBWEB.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        // Webs along the walls as high as one sees, and thick in the corners.
        for (int a = -h; a <= h; a++) {
            for (int up = 5; up <= SPIDERS_DARK_FROM; up++) {
                if (random.nextFloat() < 0.35F) web(level, cx + a, y + up, -h);
                if (random.nextFloat() < 0.35F) web(level, cx + a, y + up, h);
                if (random.nextFloat() < 0.35F) web(level, cx - h, y + up, a);
                if (random.nextFloat() < 0.35F) web(level, cx + h, y + up, a);
            }
        }
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) {
            for (int d = 0; d < 4; d++) for (int up = 1; up <= SPIDERS_DARK_FROM; up++) {
                if (d + up / 2 < 5) {
                    web(level, cx + sx * (h - d), y + up, sz * h);
                    web(level, cx + sx * h, y + up, sz * (h - d));
                }
            }
        }
        lights(level, arena, 8);
    }

    /** The four walls round x0..x1, z0..z1 (on those lines), from y0 to y1. */
    private static void walls(ServerLevel level, int x0, int z0, int x1, int z1, int y0, int y1, BlockState state) {
        box(level, x0, y0, z0, x1, y1, z0, state);
        box(level, x0, y0, z1, x1, y1, z1, state);
        box(level, x0, y0, z0, x0, y1, z1, state);
        box(level, x1, y0, z0, x1, y1, z1, state);
    }

    private static void web(ServerLevel level, int x, int y, int z) {
        BlockPos p = new BlockPos(x, y, z);
        if (level.getBlockState(p).isAir()) {
            level.setBlock(p, Blocks.COBWEB.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** The spiders' room's lights (level 0: out). */
    private static void lights(ServerLevel level, Arena arena, int light) {
        for (int x = -14; x <= 14; x += 7) for (int z = -14; z <= 14; z += 7) {
            BlockPos p = new BlockPos(arena.x + x, SPIDERS_FLOOR + 5, z);
            BlockState here = level.getBlockState(p);
            if (light == 0) {
                if (here.is(Blocks.LIGHT)) level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            } else if (here.isAir() || here.is(Blocks.LIGHT)) {
                light(level, p, light);
            }
        }
    }

    private static void buildDrowning(ServerLevel level, Arena arena, RandomSource random) {
        int cx = arena.x;
        BlockState water = Blocks.WATER.defaultBlockState();
        // The well: wallpaper walls, a black bottom, water up to WELL_TOP, a little dark over it (one comes in falling
        // into the water).
        box(level, cx - 11, WELL_BOTTOM - 5, -11, cx + 11, WELL_TOP + 5, 11, wall());
        box(level, cx - 10, WELL_BOTTOM - 4, -10, cx + 10, WELL_BOTTOM, 10, dark());
        box(level, cx - 10, WELL_BOTTOM + 1, -10, cx + 10, WELL_TOP - 1, 10, water);
        box(level, cx - 10, WELL_TOP, -10, cx + 10, WELL_TOP + 4, 10, Blocks.AIR.defaultBlockState());
        box(level, cx - 11, WELL_TOP + 5, -11, cx + 11, WELL_TOP + 5, 11, dark());
        for (int x = -6; x <= 6; x += 6) {
            light(level, new BlockPos(cx + x, WELL_TOP + 3, -8), 9);
        }
        // Black rocks on the walls all the way down.
        for (int i = 0; i < 60; i++) {
            int side = random.nextInt(4), along = -9 + random.nextInt(19), height = WELL_BOTTOM + 3 + random.nextInt(WELL_TOP - WELL_BOTTOM - 8);
            int big = 1 + random.nextInt(3);
            for (int a = -big; a <= big; a++) for (int b = -big; b <= big; b++) for (int out = 0; out < 1 + random.nextInt(2); out++) {
                if (a * a + b * b > big * big + 1) continue;
                BlockPos p = switch (side) {
                    case 0 -> new BlockPos(cx + along + a, height + b, -10 + out);
                    case 1 -> new BlockPos(cx + along + a, height + b, 10 - out);
                    case 2 -> new BlockPos(cx - 10 + out, height + b, along + a);
                    default -> new BlockPos(cx + 10 - out, height + b, along + a);
                };
                if (Math.abs(p.getX() - cx) <= 10 && Math.abs(p.getZ()) <= 10 && p.getY() < WELL_TOP - 2) {
                    level.setBlock(p, dark(), Block.UPDATE_CLIENTS);
                }
            }
        }
        // The floors one stands on, going down.
        for (int y : WELL_FLOORS) {
            box(level, cx - 10, y, -10, cx + 10, y, 10, floor());
        }
        // Light, less and less going down.
        for (int x = -6; x <= 6; x += 12) for (int z = -6; z <= 6; z += 12) {
            light(level, new BlockPos(cx + x, WELL_FLOORS[0] + 4, z), 10);
            light(level, new BlockPos(cx + x, WELL_FLOORS[1] + 4, z), 6);
            light(level, new BlockPos(cx + x, WELL_BOTTOM + 4, z), 5);
        }
        // Black hands reaching up from every bottom of the water, on their cords, as weed, swaying (those that will hold
        // whoever goes down): more of them and taller the deeper; at the very bottom nothing else grows.
        for (int phase = 1; phase <= 3; phase++) {
            int bottom = wellBottom(phase);
            for (int i = 0; i < HAND_WEED[phase - 1]; i++) {
                int x = cx - 9 + random.nextInt(19), z = -9 + random.nextInt(19), tall = phase / 2 + 1 + random.nextInt(phase + 1);
                if (!level.getBlockState(new BlockPos(x, bottom + 1, z)).is(Blocks.WATER)) {
                    continue;
                }
                for (int y = bottom + 1; y <= bottom + tall; y++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (!level.getBlockState(p).is(Blocks.WATER)) {
                        break;
                    }
                    level.setBlock(p, (y == bottom + tall ? FearArenaBlocks.HAND_UP : FearArenaBlocks.CORD).get().defaultBlockState()
                            .setValue(BlockStateProperties.WATERLOGGED, true), Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    /** How many black hands grow at the bottom of each stage's water. */
    private static final int[] HAND_WEED = {22, 40, 75};

    /** The water's floor at {@code y} giving way (and the hands growing on it with it). */
    private static void floorGives(ServerLevel level, Arena arena, int y) {
        box(level, arena.x - WELL_HALF, y, -WELL_HALF, arena.x + WELL_HALF, y, WELL_HALF, Blocks.WATER.defaultBlockState());
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = -WELL_HALF; x <= WELL_HALF; x++) for (int z = -WELL_HALF; z <= WELL_HALF; z++) for (int up = 1; up <= 4; up++) {
            BlockState state = level.getBlockState(p.set(arena.x + x, y + up, z));
            if (state.is(FearArenaBlocks.CORD.get()) || state.is(FearArenaBlocks.HAND_UP.get())) {
                level.setBlock(p, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    // ---------------------------------------------------------------- helpers

    private static void light(ServerLevel level, BlockPos p, int light) {
        BlockState state = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, light)
                .setValue(BlockStateProperties.WATERLOGGED, level.getFluidState(p).is(FluidTags.WATER));
        level.setBlock(p, state, Block.UPDATE_CLIENTS);
    }

    private static void set(ServerLevel level, int x, int y, int z, BlockState state) {
        level.setBlock(new BlockPos(x, y, z), state, Block.UPDATE_CLIENTS);
    }

    private static void box(ServerLevel level, int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++)
            for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++)
                for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
                    p.set(x, y, z);
                    if (!level.getBlockState(p).equals(state)) {
                        level.setBlock(p, state, Block.UPDATE_CLIENTS);
                    }
                }
    }

    private static void sound(ServerLevel level, Arena arena, SoundEvent sound, float pitch) {
        for (ServerPlayer player : playersIn(level, arena)) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.HOSTILE, 1.5F, pitch);
        }
    }

    private static SoundEvent se(String name) {
        return SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "something.se." + name));
    }

}
