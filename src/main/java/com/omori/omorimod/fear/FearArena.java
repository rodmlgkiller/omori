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
import net.minecraft.world.level.block.BubbleColumnBlock;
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

        /** Where one comes in (in the house), and which way one looks. */
        public Vec3 entry() {
            return switch (this) {
                case HEIGHTS -> new Vec3(x + 0.5, HEIGHTS_ROOM + 1, -4.5);
                case SPIDERS -> new Vec3(x + 0.5, SPIDERS_FLOOR + 1, 18.5);
                case DROWNING -> new Vec3(x + 0.5, WELL_TOP + 1, -8.5);
            };
        }

        public float entryYaw() {
            return this == SPIDERS ? 180 : 0;
        }

        /** Where its fear waits. */
        public Vec3 fearAt() {
            return switch (this) {
                case HEIGHTS -> new Vec3(x + 0.5, LANDING + 1, 54.5);
                case SPIDERS -> new Vec3(x + 0.5, SPIDERS_FLOOR + 1, -5.5);
                case DROWNING -> new Vec3(x + 0.5, WELL_FLOORS[0] + 1, 5.5);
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

    /** A fight going on in an arena. */
    private static final class Fight {
        final Arena arena;
        @Nullable
        UUID fear;
        long spawnAt, endAt = -1, nextPulse;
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
        if (fight.fear == null) {
            if (now >= fight.spawnAt) {
                fight.fear = spawnFear(level, arena, players).getUUID();
            }
            return;
        }
        if (!(fear instanceof SomethingMob mob) || !mob.isAlive()) {
            win(level, fight, players);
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

    private static SomethingMob spawnFear(ServerLevel level, Arena arena, List<ServerPlayer> players) {
        SomethingMob fear = SomethingEntities.type(arena.kind).create(level);
        Vec3 at = arena.fearAt();
        Vec3 entry = arena.entry();
        fear.moveTo(at.x, at.y, at.z, (float) Math.toDegrees(Math.atan2(-(entry.x - at.x), entry.z - at.z)), 0);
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
                // The landing crumbles: holes (not under anyone), then its edges.
                for (int x = -7; x <= 7; x++) for (int z = 45; z <= 59; z++) {
                    BlockPos p = new BlockPos(arena.x + x, LANDING, z);
                    boolean edge = Math.abs(x) == 7 || z == 45 || z == 59;
                    boolean hole = phase == 3 && edge && z != 45 || random.nextFloat() < 0.18F;
                    if (hole && !underSomeone(level, p) && Math.abs(x) + Math.abs(z - 52) > 2) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
                sound(level, arena, SoundEvents.DEEPSLATE_BRICKS_BREAK, 0.6F);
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
                // The floor gives way: everyone sinks deeper.
                int y = WELL_FLOORS[phase - 2];
                box(level, arena.x - 10, y, -10, arena.x + 10, y, 10, Blocks.WATER.defaultBlockState());
                sound(level, arena, se("se_bs_drowning"), 1);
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
                for (ServerPlayer player : players) {
                    if (player.getY() < FALLEN) {
                        // Fallen into the dark: back on what is left of the landing, hurt, afraid.
                        Vec3 back = standing(level, arena);
                        player.teleportTo(level, back.x, back.y, back.z, player.getYRot(), player.getXRot());
                        player.fallDistance = 0;
                        player.hurt(level.damageSources().fall(), player.getMaxHealth() * 0.25F);
                        EmotionUtil.setAndSync(player, Emotion.AFRAID);
                        OmoriMessages.show(player, Component.translatable(KEY + "fell"));
                    }
                }
                if (fear.getY() < LANDING - 6) {
                    Vec3 at = arena.fearAt();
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
                if (fight.phase == 3 && now >= fight.nextPulse) {
                    fight.nextPulse = now + 20;
                    for (ServerPlayer player : players) {
                        if (player.isEyeInFluid(FluidTags.WATER)) {
                            player.addEffect(new MobEffectInstance(ModEffects.DROWNING, 40, 0, false, true));
                        }
                    }
                }
            }
        }
    }

    /** A spot on the landing with ground under it (its middle first). */
    private static Vec3 standing(ServerLevel level, Arena arena) {
        for (int r = 0; r <= 7; r++) {
            for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
                BlockPos p = new BlockPos(arena.x + x, LANDING, 52 + z);
                if (!level.getBlockState(p).isAir()) {
                    return new Vec3(p.getX() + 0.5, LANDING + 1, p.getZ() + 0.5);
                }
            }
        }
        // (Nothing left: the stairs' foot.)
        return new Vec3(arena.x + 0.5, LANDING + 2, 44.5);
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
        // Sunny's house: black doors and cabinets along the back wall.
        int back = doorSouth ? z0 - 1 : z1 + 1, step = doorSouth ? 1 : -1;
        for (int x = x0 + 2; x <= x1 - 2; x += 6) {
            box(level, x, y + 1, back, x, y + 2, back, dark());
            set(level, x + 2, y + 1, back + step, dark());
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
        for (int i = 0; i < 44; i++) {
            box(level, cx - 1, HEIGHTS_ROOM - 1 - i, 1 + i, cx + 1, HEIGHTS_ROOM - 1 - i, 1 + i, FearArenaBlocks.STAIRS.get().defaultBlockState());
            if (i % 8 == 4) {
                light(level, new BlockPos(cx, HEIGHTS_ROOM + 2 - i, 1 + i), 6);
            }
        }
        // The landing far below.
        box(level, cx - 7, LANDING, 45, cx + 7, LANDING, 59, floor());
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

    /** A cord hanging from y down {@code length} blocks (where there is air). */
    private static void cord(ServerLevel level, int x, int z, int top, int length) {
        for (int y = top; y > top - length && y >= 101; y--) {
            BlockPos p = new BlockPos(x, y, z);
            if (level.getBlockState(p).isAir()) {
                level.setBlock(p, FearArenaBlocks.CORD.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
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
        // The well: wallpaper walls, a black bottom, water up to the house's floor.
        box(level, cx - 11, WELL_BOTTOM - 5, -11, cx + 11, WELL_TOP + 5, 11, wall());
        box(level, cx - 10, WELL_BOTTOM - 4, -10, cx + 10, WELL_BOTTOM, 10, dark());
        box(level, cx - 10, WELL_BOTTOM + 1, -10, cx + 10, WELL_TOP - 1, 10, water);
        box(level, cx - 10, WELL_TOP, -10, cx + 10, WELL_TOP + 4, 10, Blocks.AIR.defaultBlockState());
        box(level, cx - 11, WELL_TOP + 5, -11, cx + 11, WELL_TOP + 5, 11, dark());
        // The house at the top, its floor over the water's north end.
        box(level, cx - 10, WELL_TOP, -10, cx + 10, WELL_TOP, -7, floor());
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
        // The stairs down into the water, from the house to the first floor.
        for (int i = 0; i <= 16; i++) {
            box(level, cx - 1, WELL_TOP - 1 - i, -6 + i, cx + 1, WELL_TOP - 1 - i, -6 + i, FearArenaBlocks.STAIRS.get().defaultBlockState());
        }
        // Light, less and less going down.
        for (int x = -6; x <= 6; x += 12) for (int z = -6; z <= 6; z += 12) {
            light(level, new BlockPos(cx + x, WELL_FLOORS[0] + 4, z), 10);
            light(level, new BlockPos(cx + x, WELL_FLOORS[1] + 4, z), 6);
            light(level, new BlockPos(cx + x, WELL_BOTTOM + 4, z), 5);
        }
        // At the bottom: seaweed, and the bubbles' columns (where one can breathe).
        for (int i = 0; i < 70; i++) {
            BlockPos p = new BlockPos(cx - 9 + random.nextInt(19), WELL_BOTTOM + 1, -9 + random.nextInt(19));
            if (level.getBlockState(p).is(Blocks.WATER)) {
                level.setBlock(p, (random.nextInt(3) == 0 ? Blocks.KELP : Blocks.SEAGRASS).defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        for (int[] c : new int[][]{{-7, -7}, {7, 7}, {-7, 7}}) {
            level.setBlock(new BlockPos(cx + c[0], WELL_BOTTOM, c[1]), Blocks.SOUL_SAND.defaultBlockState(), Block.UPDATE_CLIENTS);
            for (int y = WELL_BOTTOM + 1; y < WELL_FLOORS[1]; y++) {
                level.setBlock(new BlockPos(cx + c[0], y, c[1]),
                        Blocks.BUBBLE_COLUMN.defaultBlockState().setValue(BubbleColumnBlock.DRAG_DOWN, false), Block.UPDATE_CLIENTS);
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
