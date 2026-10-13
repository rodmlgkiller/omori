package com.omori.omorimod.fear;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.exp.OmoriExp;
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
 *     <li>SPIDERS: down the hall into a room of webs, the walls full of the spiders' black nests; the webs spread, then
 *     the lights go out (the dark coming over the eyes now and then).</li>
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
                case SPIDERS -> new Vec3(x + 0.5, SPIDERS_FLOOR + 1, 18.5);
                case DROWNING -> new Vec3(x + 0.5, WELL_TOP + 3, -5.5);
            };
        }

        public float entryYaw() {
            return this == SPIDERS ? 180 : 0;
        }

        /** Where its fear waits (the fear of heights: come down out of the dark to the landing's edge, the stairs' foot). */
        public Vec3 fearAt() {
            return switch (this) {
                case HEIGHTS -> new Vec3(x + 0.5, LANDING + 1, 45.5);
                case SPIDERS -> new Vec3(x + 0.5, SPIDERS_FLOOR + 1, -5.5);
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
        long spawnAt, endAt = -1, nextPulse, revealAt = -1;
        /** DROWNING: when everything went black for the next stage; the stage the well is at (its floors gone); who the hands hold. */
        long blackAt = -1;
        int wellPhase = 1;
        final Map<UUID, Held> held = new java.util.HashMap<>();
        /** DROWNING: when a black hand next comes for someone (-1: not yet set); whom one holds now. */
        long nextGrab = -1;
        final Map<UUID, Grab> grabbed = new java.util.HashMap<>();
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

    /** Into the fear's arena (put back as new if nobody is fighting there): its house, the fear coming. */
    public static void enter(ServerPlayer player, Arena arena) {
        ServerLevel level = player.server.getLevel(LEVEL);
        if (level == null) {
            return;
        }
        if (player.level() != level) {
            player.setData(ModAttachments.FEAR_ARENA_RETURN, new ReturnPoint(player.level().dimension(),
                    player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot()));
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
        }
        player.setData(ModAttachments.FEAR_ARENA_RETURN, ReturnPoint.NONE);
        player.removeEffect(ModEffects.DROWNING);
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
        if (players.isEmpty()) {
            // Nobody left: the fear goes too.
            if (fear != null) {
                fear.discard();
            }
            FIGHTS.remove(arena);
            return;
        }
        if (fight.won) {
            if (now >= fight.endAt) {
                players.forEach(FearArena::sendBack);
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
            } else if (now >= fight.spawnAt) {
                fight.fear = spawnFear(level, arena, players, arena.fearAt()).getUUID();
            }
            return;
        }
        if (!(fear instanceof SomethingMob mob) || !mob.isAlive()) {
            win(level, fight, players);
            return;
        }
        if (fight.revealAt >= 0) {
            revealing(level, fight, mob, players, now);
            return;
        }
        float left = mob.getHealth() / mob.getMaxHealth();
        int phase = left > 2 / 3F ? 1 : left > 1 / 3F ? 2 : 3;
        while (fight.phase < phase) {
            fight.phase++;
            changes(level, arena, fight.phase, players);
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
        fight.fear = fear.getUUID();
        fight.revealAt = level.getGameTime();
        for (ServerPlayer player : players) {
            level.playSound(null, at.x, at.y, at.z, se("se_bs_creature"), SoundSource.HOSTILE, 1.2F, 0.6F);
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player,
                    new com.omori.omorimod.network.FearRevealPayload(fear.getId(), REVEAL_TICKS));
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

    private static SomethingMob spawnFear(ServerLevel level, Arena arena, List<ServerPlayer> players, Vec3 at) {
        SomethingMob fear = SomethingEntities.type(arena.kind).create(level);
        // Looking at whoever comes in (the fear of heights: down at the landing).
        Vec3 look = arena == Arena.HEIGHTS ? new Vec3(arena.x + 0.5, LANDING + 1, 52.5) : arena.entry();
        fear.moveTo(at.x, at.y, at.z, (float) Math.toDegrees(Math.atan2(-(look.x - at.x), look.z - at.z)), 0);
        // As strong as the strongest OMORI there, within its own levels.
        int strongest = players.stream().filter(JuiceUtil::isOmori).mapToInt(OmoriExp::getLevel).max().orElse(0);
        fear.setOmoriLevel(Mth.clamp(strongest, arena.kind.fewestLevel(), arena.kind.mostLevel()));
        fear.finalizeSpawn(level, level.getCurrentDifficultyAt(fear.blockPosition()), MobSpawnType.EVENT, null);
        fear.setPersistenceRequired();
        fear.addTag(TAG);
        level.addFreshEntity(fear);
        level.playSound(null, at.x, at.y, at.z, se("se_evil5"), SoundSource.HOSTILE, 2, 0.8F);
        return fear;
    }

    private static void win(ServerLevel level, Fight fight, List<ServerPlayer> players) {
        fight.won = true;
        letAllGo(fight, players);
        fight.endAt = level.getGameTime() + RETURN_DELAY;
        for (ServerPlayer player : players) {
            Headspace.setOvercome(player, fight.arena.fear, true);
            player.removeEffect(ModEffects.DROWNING);
            player.removeEffect(MobEffects.DARKNESS);
            OmoriMessages.show(player, Component.translatable(KEY + "overcome." + fight.arena.id()));
        }
    }

    /** What changes at the fight's next phase (2: its HEART at two thirds; 3: at one third). */
    private static void changes(ServerLevel level, Arena arena, int phase, List<ServerPlayer> players) {
        RandomSource random = level.getRandom();
        switch (arena) {
            case HEIGHTS -> {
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
                int x0 = arena.x - 10;
                for (int i = 0; i < 18; i++) {
                    BlockPos p = new BlockPos(x0 + random.nextInt(21), SPIDERS_FLOOR + 2 + random.nextInt(4), -10 + random.nextInt(21));
                    if (level.getBlockState(p).isAir() && level.getEntitiesOfClass(ServerPlayer.class, new net.minecraft.world.phys.AABB(p).inflate(2)).isEmpty()) {
                        level.setBlock(p, Blocks.COBWEB.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
                if (phase == 3) {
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
            OmoriMessages.show(player, Component.translatable(KEY + "phase." + arena.id() + "." + phase));
        }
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
                if (fight.phase == 3 && now >= fight.nextPulse) {
                    fight.nextPulse = now + 240;
                    players.forEach(p -> p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0, false, false)));
                }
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
                handsAtTimes(level, fight, players, now, black);
                // It stays at the bottom of the water against the far wall (SomethingMob.inItsWell).
                Vec3 at = inTheWaterAt(fight.wellPhase, fear.getBbWidth());
                fear.moveTo(at.x, at.y, at.z, 180, 0);
                fear.setYHeadRot(180);
                fear.setYBodyRot(180);
                fear.setDeltaMovement(Vec3.ZERO);
                holding(level, fight, players);
                if (now % BREATH_EVERY == 0) {
                    // Under the water, breath goes, the more each stage (how long there is to beat it).
                    int taken = BREATH_TAKEN[Math.min(fight.phase, 3) - 1];
                    for (ServerPlayer player : players) {
                        if (inWell(player) && player.isEyeInFluid(FluidTags.WATER) && player.getAirSupply() > 0) {
                            player.setAirSupply(Math.max(0, player.getAirSupply() - taken));
                        }
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- DROWNING: a black hand now and then

    /**
     * DROWNING: a black hand comes for someone every so long (by stage: 13, 10, 7 seconds; from when the last let go),
     * holds it and pulls it (1.5 blocks a second) to somewhere in the stage's water (its floor, or a black rock in the
     * wall), and holds it there until it struggles free: keys pressed in turn, a letter then SPACE, so many times by stage
     * (client/FearStruggleScreen).
     */
    public static final int[] GRAB_EVERY = {13 * 20, 10 * 20, 7 * 20};
    public static final int[] GRAB_KEYS = {3, 4, 5};
    private static final double GRAB_PULL = 1.5 / 20;
    /** The letters asked for (none of them confusable with another). */
    private static final String GRAB_LETTERS = "BCFGHJKLMNPRTVXYZ";
    /** For tests: no hands at their times (only when {@link #grabSoon} says). */
    private static boolean grabsOff;

    /** Someone a black hand holds: where it pulls it to, where the hand comes out of, the keys it must press to get free. */
    private record Grab(Vec3 to, Vec3 hand, String keys) {
    }

    /** For tests: the black hands at their times on or off. */
    public static void grabsForTests(boolean on) {
        grabsOff = !on;
    }

    /** For tests: a black hand for someone in the fear of drowning's well now. */
    public static void grabSoon() {
        Fight fight = FIGHTS.get(Arena.DROWNING);
        if (fight != null) {
            fight.nextGrab = 0;
        }
    }

    /** For tests: where the black hand holding {@code player} pulls it to (null: none holds it). */
    @Nullable
    public static Vec3 grabbedTo(ServerPlayer player) {
        Fight fight = FIGHTS.get(Arena.DROWNING);
        Grab grab = fight == null ? null : fight.grabbed.get(player.getUUID());
        return grab == null ? null : grab.to;
    }

    private static void handsAtTimes(ServerLevel level, Fight fight, List<ServerPlayer> players, long now, long black) {
        int stage = Math.min(fight.wellPhase, 3) - 1;
        if (fight.nextGrab < 0) {
            fight.nextGrab = now + GRAB_EVERY[stage];
        }
        boolean blackout = black >= 0 && black <= BLACK_IN + BLACK_HOLD;
        if (now >= fight.nextGrab && !blackout && (!grabsOff || fight.nextGrab == 0)) {
            List<ServerPlayer> free = players.stream().filter(p -> inWell(p) && !fight.held.containsKey(p.getUUID())
                    && !fight.grabbed.containsKey(p.getUUID())).toList();
            if (!free.isEmpty()) {
                ServerPlayer player = free.get(level.getRandom().nextInt(free.size()));
                Grab spot = grabTo(level, fight, player);
                StringBuilder keys = new StringBuilder();
                for (int i = 0; i < GRAB_KEYS[stage]; i++) {
                    keys.append(GRAB_LETTERS.charAt(level.getRandom().nextInt(GRAB_LETTERS.length()))).append(' ');
                }
                Vec3 hand = spot.hand;
                fight.grabbed.put(player.getUUID(), new Grab(spot.to, hand, keys.toString()));
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                        new com.omori.omorimod.network.FearGrabPayload(player.getId(), true, hand.x, hand.y, hand.z, keys.toString()));
                level.playSound(null, player.getX(), player.getY(), player.getZ(), se("se_bs_creature"), SoundSource.HOSTILE, 1, 0.7F);
                OmoriMessages.show(player, Component.translatable(KEY + "grabbed"));
            }
            fight.nextGrab = now + GRAB_EVERY[stage];
        }
        // Held: pulled to where the hand pulls it, and kept there.
        for (ServerPlayer player : players) {
            Grab grab = fight.grabbed.get(player.getUUID());
            if (grab == null) {
                continue;
            }
            Vec3 way = grab.to.subtract(player.position());
            double far = way.length();
            Vec3 pull = far > 0.3 ? way.scale(Math.min(GRAB_PULL, far) / far) : way.scale(0.5);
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
                        rocks.add(new Grab(to, to.add(side.getStepX() * 0.5, 0.3, side.getStepZ() * 0.5), ""));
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
        return new Grab(at, at, "");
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
            fight.nextGrab = Math.max(fight.nextGrab, player.level().getGameTime() + GRAB_EVERY[Math.min(fight.wellPhase, 3) - 1]);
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

    /** Fallen into the dark (off the stairs, through the landing): back on what is left of the landing, hurt, afraid. */
    private static void fallen(ServerLevel level, Arena arena, List<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            if (player.getY() < FALLEN) {
                Vec3 back = standing(level, arena, new Vec3(arena.x + 0.5, LANDING + 1, 52.5));
                player.teleportTo(level, back.x, back.y, back.z, player.getYRot(), player.getXRot());
                player.fallDistance = 0;
                player.hurt(level.damageSources().fall(), player.getMaxHealth() * 0.25F);
                EmotionUtil.setAndSync(player, Emotion.AFRAID);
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
        box(level, cx - 11, 100, -8, cx + 11, HEIGHTS_ROOM - 1, 62, Blocks.AIR.defaultBlockState());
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
                cord(level, cx + side * 11, z, HEIGHTS_ROOM + 4, 20 + random.nextInt(70));
            }
        }
        for (int x = -10; x <= 10; x += 2 + random.nextInt(3)) {
            cord(level, cx + x, 62, HEIGHTS_ROOM + 4, 20 + random.nextInt(70));
        }
    }

    /** A cord hanging from y down {@code length} blocks (where there is air), a black hand at its end reaching down. */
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
        int cx = arena.x, y = SPIDERS_FLOOR;
        // The room (21 x 21, 6 high), its walls of wallpaper, its dark ceiling.
        box(level, cx - 10, y + 1, -10, cx + 10, y + 6, 10, Blocks.AIR.defaultBlockState());
        box(level, cx - 10, y, -10, cx + 10, y, 10, floor());
        box(level, cx - 11, y, -11, cx + 11, y + 7, -11, wall());
        box(level, cx - 11, y, 11, cx + 11, y + 7, 11, wall());
        box(level, cx - 11, y, -11, cx - 11, y + 7, 11, wall());
        box(level, cx + 11, y, -11, cx + 11, y + 7, 11, wall());
        box(level, cx - 11, y + 7, -11, cx + 11, y + 7, 11, dark());
        // The hall from the house, into the room's south side.
        house(level, cx - 2, y, 12, cx + 2, 20, cx, false);
        box(level, cx - 1, y + 1, 11, cx + 1, y + 3, 11, Blocks.AIR.defaultBlockState());
        // The spiders' nests: black in the walls, webs over them.
        for (int i = 0; i < 14; i++) {
            int side = i % 4, along = -8 + random.nextInt(17), height = y + 1 + random.nextInt(5), w = 2 + random.nextInt(2);
            for (int a = 0; a < w; a++) for (int b = 0; b < 2; b++) {
                BlockPos p = switch (side) {
                    case 0 -> new BlockPos(cx + along + a, height + b, -11);
                    case 1 -> new BlockPos(cx + along + a, height + b, 11);
                    case 2 -> new BlockPos(cx - 11, height + b, along + a);
                    default -> new BlockPos(cx + 11, height + b, along + a);
                };
                if (Math.abs(p.getX() - cx) <= 11 && Math.abs(p.getZ()) <= 11 && !(side == 1 && Math.abs(p.getX() - cx) <= 2)) {
                    level.setBlock(p, dark(), Block.UPDATE_CLIENTS);
                    BlockPos in = p.offset(side == 2 ? 1 : side == 3 ? -1 : 0, 0, side == 0 ? 1 : side == 1 ? -1 : 0);
                    if (random.nextBoolean() && level.getBlockState(in).isAir()) {
                        level.setBlock(in, Blocks.COBWEB.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        // Webs along the ceiling and thick in the corners.
        for (int a = -10; a <= 10; a++) {
            if (random.nextFloat() < 0.45F) web(level, cx + a, y + 6, -10);
            if (random.nextFloat() < 0.45F) web(level, cx + a, y + 6, 10);
            if (random.nextFloat() < 0.45F) web(level, cx - 10, y + 6, a);
            if (random.nextFloat() < 0.45F) web(level, cx + 10, y + 6, a);
        }
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) {
            for (int d = 0; d < 3; d++) {
                web(level, cx + sx * (10 - d), y + 5, sz * 10);
                web(level, cx + sx * 10, y + 5 - d, sz * (10 - d));
            }
        }
        lights(level, arena, 8);
    }

    private static void web(ServerLevel level, int x, int y, int z) {
        BlockPos p = new BlockPos(x, y, z);
        if (level.getBlockState(p).isAir()) {
            level.setBlock(p, Blocks.COBWEB.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** The spiders' room's lights (level 0: out). */
    private static void lights(ServerLevel level, Arena arena, int light) {
        for (int x = -6; x <= 6; x += 6) for (int z = -6; z <= 6; z += 6) {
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
