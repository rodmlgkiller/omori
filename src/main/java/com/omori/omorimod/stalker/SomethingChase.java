package com.omori.omorimod.stalker;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.battle.WhiteDoorEntity;
import com.omori.omorimod.fear.WorldFears;
import com.omori.omorimod.hangman.ModEntities;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.ChasePayload;
import com.omori.omorimod.network.FearBlackoutPayload;
import com.omori.omorimod.tvgirl.PassiveCleanup;
import com.omori.omorimod.whitespace.ReturnPoint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * SOMETHING's chase (the user, 2026-12-24: as Doors' chase, in OMORI's scene past the CATTAIL barn's picture): taken by
 * SOMETHING (SomethingStalker), OMORI is in a covered corridor of its own; SOMETHING takes shape behind it, RUN!, and
 * it comes after it for about 45 s through fallen walls, holes, black hands. Caught: the screen goes black, a black door
 * opens where OMORI was taken and spits out what a defeat would have taken (none if nothing), and OMORI is in WHITE
 * SPACE. At its end: a black door, and OMORI is back where it was.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class SomethingChase {

    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "something_chase"));

    /** On the player: caught when it left the game; to be dealt with when it is back. */
    private static final String CAUGHT_TAG = OmoriMod.MOD_ID + "_something_caught";
    /** Caught: its screamer's ticks before what follows. Escaped: ticks of dark before it is back. */
    public static final int SCREAMS = 52, COMES_OUT = 22;
    /** SOMETHING waits this long after the chase begins before it moves (ticks). */
    private static final int WAITS = 10;

    /** An obstacle across the corridor ({@link ChaseLayout#BAR}...), at its z, and the lane left free (-1: none). */
    public record Obstacle(int kind, int z, int free) {
    }

    private static final class Chase {
        int index, originX, t, chaseTicks, endZ, outcome, since;
        double something = ChaseLayout.FORMS_Z;
        float speed;
        long stumbled = -100;
        /** Its corridor: how long, built up to which z, how many of its obstacles. */
        int length, built = -1, placed;
        /** Ticks into it of its next surge, and of its last. */
        int lunges, lunged = -100;
        /** Ticks into it of its next scare. */
        int scares;
        /** The arms out, by their z: where from, the lanes taken, since when. */
        final Map<Integer, int[]> arms = new HashMap<>();
        final List<Obstacle> obstacles = new ArrayList<>();
    }

    /** A black door spitting out what was lost, where OMORI was taken from. */
    private static final class Spit {
        ResourceKey<Level> level;
        Vec3 at;
        float yaw;
        UUID door;
        long from;
        final Deque<ItemStack> items = new ArrayDeque<>();
        int exp;
    }

    private static final Map<UUID, Chase> CHASES = new HashMap<>();
    private static final List<Spit> SPITS = new ArrayList<>();

    private static final TicketType<Integer> DOOR_TICKET = TicketType.create("omori_something_door", Integer::compareTo, 200);

    /** For tests: SOMETHING stays where it is. */
    public static boolean holdForTests;

    private SomethingChase() {
    }

    public static boolean isIn(Level level) {
        return level.dimension() == LEVEL;
    }

    /** Whether {@code player} is in a chase (its intro, its run, or how it ends). */
    public static boolean active(Player player) {
        return CHASES.containsKey(player.getUUID());
    }

    // ---------------------------------------------------------------- tests

    /** For tests: the next arms burst from there (-1: any). */
    public static int armForTests = -1;

    /** A scare now; {@code move}: what is ahead moved. */
    public static void scareForTests(ServerPlayer player, int which, boolean move) {
        Chase chase = CHASES.get(player.getUUID());
        if (chase != null) {
            scare(player, chase, player.getZ(), which, move);
        }
    }

    /** The obstacles of {@code player}'s chase. */
    public static List<Obstacle> obstacles(ServerPlayer player) {
        Chase chase = CHASES.get(player.getUUID());
        return chase == null ? List.of() : List.copyOf(chase.obstacles);
    }

    /** Ticks into it (-1: none), where SOMETHING is (z), its corridor's end (0: not yet), its x. */
    public static int ticks(ServerPlayer player) {
        Chase chase = CHASES.get(player.getUUID());
        return chase == null ? -1 : chase.t;
    }

    public static double something(ServerPlayer player) {
        Chase chase = CHASES.get(player.getUUID());
        return chase == null ? 0 : chase.something;
    }

    public static int endZ(ServerPlayer player) {
        Chase chase = CHASES.get(player.getUUID());
        return chase == null ? 0 : chase.endZ;
    }

    public static int originX(ServerPlayer player) {
        Chase chase = CHASES.get(player.getUUID());
        return chase == null ? 0 : chase.originX;
    }

    public static void setTicksForTests(ServerPlayer player, int t) {
        Chase chase = CHASES.get(player.getUUID());
        if (chase != null) {
            chase.t = t;
        }
    }

    public static void setSomethingForTests(ServerPlayer player, double z) {
        Chase chase = CHASES.get(player.getUUID());
        if (chase != null) {
            chase.something = z;
        }
    }

    public static long stumbledAt(ServerPlayer player) {
        Chase chase = CHASES.get(player.getUUID());
        return chase == null ? -100 : chase.stumbled;
    }

    /** Over at once, nothing lost, OMORI back where it was taken from. */
    public static void endForTests(ServerPlayer player) {
        Chase chase = CHASES.remove(player.getUUID());
        if (chase != null) {
            PacketDistributor.sendToPlayer(player, message(ChasePayload.OVER, chase, new int[0]));
        }
        if (isIn(player.level())) {
            bringBack(player);
        }
    }

    // ---------------------------------------------------------------- beginning

    public static void begin(ServerPlayer player) {
        ServerLevel level = player.server.getLevel(LEVEL);
        if (level == null || active(player)) {
            return;
        }
        Vec3 from = player.position();
        if (!player.onGround() && !player.isInWater()) {
            // (Taken in the air: it comes back to the ground under there.)
            BlockPos.MutableBlockPos down = player.blockPosition().mutable();
            for (int i = 0; i < 24 && down.getY() > player.level().getMinBuildHeight() && player.level().getBlockState(down.below()).isAir(); i++) {
                down.move(0, -1, 0);
            }
            from = new Vec3(from.x, Math.min(from.y, down.getY()), from.z);
        }
        player.setData(ModAttachments.SOMETHING_RETURN,
                new ReturnPoint(player.level().dimension(), from.x, from.y, from.z, player.getYRot(), player.getXRot()));
        Chase chase = new Chase();
        while (inUse(chase.index)) {
            chase.index++;
        }
        chase.originX = chase.index * ChaseLayout.APART;
        chase.chaseTicks = StalkConfig.chaseTicks();
        chase.length = ChaseLayout.length(chase.chaseTicks);
        chase.lunges = ChaseLayout.RUNS + 160 + player.getRandom().nextInt(80);
        chase.scares = ChaseLayout.RUNS + 100 + player.getRandom().nextInt(60);
        obstacles(chase, player.getRandom(), 28);
        // (What it sees at first; the rest as the intro goes.)
        build(level, chase, 80);
        CHASES.put(player.getUUID(), chase);
        player.closeContainer();
        player.stopRiding();
        player.teleportTo(level, ChaseLayout.middle(chase.originX), ChaseLayout.FLOOR, ChaseLayout.START_Z, 0, 0);
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
        PacketDistributor.sendToPlayer(player, message(ChasePayload.BEGIN, chase, all(chase, 0)));
    }

    /** All its obstacles, three ints each, after {@code before} ints of room. */
    private static int[] all(Chase chase, int before) {
        int[] all = new int[before + chase.obstacles.size() * 3];
        for (int i = 0; i < chase.obstacles.size(); i++) {
            Obstacle o = chase.obstacles.get(i);
            all[before + i * 3] = o.kind();
            all[before + i * 3 + 1] = o.z();
            all[before + i * 3 + 2] = o.free();
        }
        return all;
    }

    private static boolean inUse(int index) {
        return CHASES.values().stream().anyMatch(c -> c.index == index);
    }

    private static ChasePayload message(int phase, Chase chase, int[] obstacles) {
        return new ChasePayload(phase, chase.originX, (float) chase.something, chase.speed, chase.endZ, obstacles);
    }

    /**
     * Fallen walls and holes to jump, walls and hands to go round, one after another with barely a breath between (the
     * user, 2026-12-25: nearly impossible): alone, two walls open at different sides, a wall with its way barred, a hole
     * and then hands; and arms bursting out, alone, before walls, or one after another. From {@code from} (z) on.
     */
    private static void obstacles(Chase chase, RandomSource random, int from) {
        int last = -1, free = 1;
        for (int z = from; z < chase.length - 50; ) {
            int kind = random.nextInt(10);
            if (kind == last && kind < 7) {
                kind = (kind + 1 + random.nextInt(9)) % 10;
            }
            last = kind;
            int deep = 1;
            switch (kind) {
                case ChaseLayout.BAR, ChaseLayout.PIT -> {
                    chase.obstacles.add(new Obstacle(kind, z, -1));
                    deep = kind == ChaseLayout.PIT ? 2 : 1;
                }
                case ChaseLayout.WALLS, ChaseLayout.HANDS -> {
                    free = other(free, random);
                    chase.obstacles.add(new Obstacle(kind, z, free));
                    deep = kind == ChaseLayout.HANDS ? ChaseLayout.HANDS_DEEP : 1;
                }
                case 4 -> {
                    // Zigzag: one side, then the other.
                    free = other(free, random);
                    chase.obstacles.add(new Obstacle(ChaseLayout.WALLS, z, free));
                    free = other(free, random);
                    chase.obstacles.add(new Obstacle(ChaseLayout.WALLS, z + 8, free));
                    deep = 9;
                }
                case 5 -> {
                    // Its only way barred: through it, jumping.
                    free = other(free, random);
                    chase.obstacles.add(new Obstacle(ChaseLayout.BAR, z, -1));
                    chase.obstacles.add(new Obstacle(ChaseLayout.WALLS, z, free));
                }
                case 6 -> {
                    chase.obstacles.add(new Obstacle(ChaseLayout.PIT, z, -1));
                    free = other(free, random);
                    chase.obstacles.add(new Obstacle(ChaseLayout.HANDS, z + 7, free));
                    deep = 7 + ChaseLayout.HANDS_DEEP;
                }
                case 7 -> chase.obstacles.add(new Obstacle(ChaseLayout.ARM, z, -1));
                case 8 -> {
                    chase.obstacles.add(new Obstacle(ChaseLayout.ARM, z, -1));
                    free = other(free, random);
                    chase.obstacles.add(new Obstacle(ChaseLayout.WALLS, z + 8, free));
                    deep = 9;
                }
                default -> {
                    chase.obstacles.add(new Obstacle(ChaseLayout.ARM, z, -1));
                    chase.obstacles.add(new Obstacle(ChaseLayout.ARM, z + 8, -1));
                    deep = 9;
                }
            }
            z += deep + 6 + random.nextInt(4);
        }
    }

    // ---------------------------------------------------------------- what bursts out, and the scares

    /** The arms OMORI has come all but on burst out, aimed at the lane it is in; those out trip it. */
    private static void arms(ServerPlayer player, Chase chase, double x, double z) {
        ServerLevel level = player.serverLevel();
        int lane = Mth.clamp(Mth.floor(x) / ChaseLayout.LANE, 0, ChaseLayout.LANES - 1);
        for (Obstacle o : chase.obstacles) {
            if (o.kind() != ChaseLayout.ARM || o.z() - z > ChaseLayout.BURSTS_AT || o.z() < z - 3) {
                continue;
            }
            int[] arm = chase.arms.get(o.z());
            if (arm == null) {
                if (o.z() - z > 2) {
                    // (A wall or the hands still to be passed on the way to it: it is that gap OMORI will come out of.)
                    int through = -1;
                    for (Obstacle wall : chase.obstacles) {
                        if ((wall.kind() == ChaseLayout.WALLS || wall.kind() == ChaseLayout.HANDS) && wall.z() < o.z() && wall.z() + 1 > z) {
                            through = wall.free();
                        }
                    }
                    arm = burst(level, chase, o.z(), lane, through, player.getRandom());
                    PacketDistributor.sendToPlayer(player, message(ChasePayload.BURST, chase, new int[]{o.z(), arm[0], arm[1]}));
                }
            } else if (chase.t - arm[2] >= ChaseLayout.WARNS && chase.t - chase.stumbled > 30 && (arm[1] & 1 << lane) != 0
                    // (The low one is thin, to be jumped as a hole is.)
                    && (arm[0] == ChaseLayout.SWEEP ? z >= o.z() - 0.1 && z < o.z() + 0.9 && player.getY() < ChaseLayout.FLOOR + 0.75
                    : z >= o.z() - 0.4 && z < o.z() + 1.4)) {
                chase.stumbled = chase.t;
                PacketDistributor.sendToPlayer(player, message(ChasePayload.STUMBLE, chase, new int[0]));
            }
        }
    }

    /**
     * An arm out at {@code z}, at OMORI in {@code lane}: from a wall over two lanes, up or down into its own, or low across.
     * With a gap still to be come through ({@code through}, its lane), never two lanes of it: one step aside is left.
     */
    private static int[] burst(ServerLevel level, Chase chase, int z, int lane, int through, RandomSource random) {
        int pick = armForTests >= 0 ? new int[]{0, 0, 4, 6, 8}[armForTests] : random.nextInt(10), source, mask;
        if (armForTests < 0 && through >= 0) {
            lane = through;
            pick = 4 + pick % 6;
        }
        if (pick < 4) {
            source = armForTests >= 0 && armForTests < 2 ? armForTests
                    : lane == 0 ? ChaseLayout.FROM_LEFT : lane == 2 ? ChaseLayout.FROM_RIGHT : random.nextInt(2);
            mask = source == ChaseLayout.FROM_LEFT ? 3 : 6;
        } else if (pick < 8) {
            source = pick < 6 ? ChaseLayout.FROM_FLOOR : ChaseLayout.FROM_CEILING;
            mask = 1 << lane;
        } else {
            source = ChaseLayout.SWEEP;
            mask = 7;
        }
        // (The wall or the ceiling broken open where it comes through.)
        BlockState air = Blocks.AIR.defaultBlockState();
        if (source == ChaseLayout.FROM_LEFT || source == ChaseLayout.FROM_RIGHT) {
            for (int row = 0; row < 3; row++) {
                set(level, chase, source == ChaseLayout.FROM_LEFT ? -1 : ChaseLayout.WIDTH, ChaseLayout.FLOOR + row, z, air);
            }
        } else if (source == ChaseLayout.SWEEP) {
            set(level, chase, random.nextBoolean() ? -1 : ChaseLayout.WIDTH, ChaseLayout.FLOOR, z, air);
        } else if (source == ChaseLayout.FROM_CEILING) {
            for (int x = lane * ChaseLayout.LANE; x < (lane + 1) * ChaseLayout.LANE; x++) {
                set(level, chase, x, ChaseLayout.FLOOR + ChaseLayout.HEIGHT, z, air);
            }
        }
        int[] arm = {source, mask, chase.t};
        chase.arms.put(z, arm);
        return arm;
    }

    /** A little scare; now and then, under it, what is ahead is not where it was. */
    private static void scare(ServerPlayer player, Chase chase, double z, int which, boolean move) {
        boolean moved = move && chase.endZ == 0 && reshuffle(player, chase, z);
        int[] data = moved ? all(chase, 2) : new int[2];
        data[0] = which;
        data[1] = moved ? 1 : 0;
        PacketDistributor.sendToPlayer(player, message(ChasePayload.SCARE, chase, data));
    }

    /** Everything well ahead of OMORI taken away and laid again, otherwise. */
    private static boolean reshuffle(ServerPlayer player, Chase chase, double z) {
        ServerLevel level = player.serverLevel();
        int cut = (int) z + 14, keep = 0;
        while (keep < chase.obstacles.size() && chase.obstacles.get(keep).z() < cut) {
            keep++;
        }
        if (keep == chase.obstacles.size()) {
            return false;
        }
        for (int i = keep; i < chase.placed; i++) {
            restore(level, chase, chase.obstacles.get(i));
        }
        // (Room after the last one left.)
        int from = keep == 0 ? cut : Math.max(cut, chase.obstacles.get(keep - 1).z() + 10);
        chase.obstacles.subList(keep, chase.obstacles.size()).clear();
        chase.placed = Math.min(chase.placed, keep);
        obstacles(chase, player.getRandom(), from + player.getRandom().nextInt(3));
        build(level, chase, chase.built);
        return true;
    }

    /** Where {@code o} stood, as if nothing had. */
    private static void restore(ServerLevel level, Chase chase, Obstacle o) {
        for (int x = 0; x < ChaseLayout.WIDTH; x++) {
            for (int z = o.z(); z <= o.z() + 1; z++) {
                for (int y = ChaseLayout.FLOOR - 1; y < ChaseLayout.FLOOR + 3; y++) {
                    set(level, chase, x, y, z, shell(chase, x, y, z));
                }
            }
        }
    }

    /** Never the same way twice: there is always something to do. */
    private static int other(int lane, RandomSource random) {
        return (lane + 1 + random.nextInt(ChaseLayout.LANES - 1)) % ChaseLayout.LANES;
    }

    // ---------------------------------------------------------------- the corridor

    private static BlockState piece(Block block, int u, int v) {
        return block.defaultBlockState().setValue(ChaseBlocks.PIECE, u + 2 * v);
    }

    /**
     * The corridor, as new, on up to {@code to} (z): its floor, walls, ceiling, the portrait's wall at its start, and the
     * obstacles of what is built.
     */
    private static void build(ServerLevel level, Chase chase, int to) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        to = Math.min(to, chase.length + 1);
        for (int z = chase.built; z < to; z++) {
            for (int x = -1; x <= ChaseLayout.WIDTH; x++) {
                for (int y = ChaseLayout.FLOOR - 2; y <= ChaseLayout.FLOOR + ChaseLayout.HEIGHT; y++) {
                    pos.set(chase.originX + x, y, z);
                    BlockState state = shell(chase, x, y, z);
                    if (!level.getBlockState(pos).equals(state)) {
                        level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    }
                }
            }
        }
        chase.built = Math.max(chase.built, to);
        while (chase.placed < chase.obstacles.size() && chase.obstacles.get(chase.placed).z() + 1 < chase.built) {
            obstacle(level, chase, chase.obstacles.get(chase.placed++));
        }
    }

    /** What stands at {@code x} (from the corridor's x), {@code y}, {@code z} with no obstacle there. */
    private static BlockState shell(Chase chase, int x, int y, int z) {
        boolean side = x < 0 || x >= ChaseLayout.WIDTH, end = z < 0 || z >= chase.length;
        int row = y - ChaseLayout.FLOOR;
        if (row == -2) {
            return ChaseBlocks.DARK.get().defaultBlockState();
        }
        if (!side && !end && row == -1) {
            return piece(ChaseBlocks.FLOOR.get(), x & 1, z & 1);
        }
        if (!side && !end && row == ChaseLayout.HEIGHT) {
            return piece(ChaseBlocks.CEILING.get(), x & 1, z & 1);
        }
        if (side || end) {
            // The wallpaper, each tile the right way round from inside.
            int u = end ? (z < 0 ? x & 1 : 1 - (x & 1)) : (x < 0 ? 1 - (z & 1) : z & 1);
            return piece(ChaseBlocks.WALL.get(), u, (row & 1) == 0 ? 1 : 0);
        }
        return Blocks.AIR.defaultBlockState();
    }

    private static void set(ServerLevel level, Chase chase, int x, int y, int z, BlockState state) {
        level.setBlock(new BlockPos(chase.originX + x, y, z), state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    private static void obstacle(ServerLevel level, Chase chase, Obstacle o) {
        for (int x = 0; x < ChaseLayout.WIDTH; x++) {
            switch (o.kind()) {
                case ChaseLayout.BAR -> set(level, chase, x, ChaseLayout.FLOOR, o.z(), piece(ChaseBlocks.WALL.get(), x & 1, 1));
                case ChaseLayout.PIT -> {
                    set(level, chase, x, ChaseLayout.FLOOR - 1, o.z(), Blocks.AIR.defaultBlockState());
                    set(level, chase, x, ChaseLayout.FLOOR - 1, o.z() + 1, Blocks.AIR.defaultBlockState());
                }
                case ChaseLayout.WALLS -> {
                    if (x / ChaseLayout.LANE != o.free()) {
                        for (int row = 0; row < 3; row++) {
                            set(level, chase, x, ChaseLayout.FLOOR + row, o.z(), piece(ChaseBlocks.WALL.get(), x & 1, (row & 1) == 0 ? 1 : 0));
                        }
                    }
                }
                default -> {
                }
            }
        }
    }

    /** The end wall comes, 40 blocks on; nothing in the way before it. */
    private static void end(ServerLevel level, Chase chase, double omoriZ) {
        build(level, chase, chase.length + 1);
        chase.endZ = Math.min(chase.length - 2, Mth.floor(omoriZ) + 40);
        for (Iterator<Obstacle> it = chase.obstacles.iterator(); it.hasNext(); ) {
            Obstacle o = it.next();
            if (o.z() + 2 >= chase.endZ - 12) {
                restore(level, chase, o);
                it.remove();
            }
        }
        chase.placed = chase.obstacles.size();
        for (int x = 0; x < ChaseLayout.WIDTH; x++) {
            for (int y = ChaseLayout.FLOOR; y < ChaseLayout.FLOOR + ChaseLayout.HEIGHT; y++) {
                set(level, chase, x, y, chase.endZ, piece(ChaseBlocks.WALL.get(), 1 - (x & 1), ((y - ChaseLayout.FLOOR) & 1) == 0 ? 1 : 0));
            }
        }
    }

    // ---------------------------------------------------------------- every tick

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        for (UUID id : List.copyOf(CHASES.keySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null) {
                CHASES.remove(id);
                continue;
            }
            tick(player, CHASES.get(id));
        }
        for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
            // (Nobody stays in the corridor without a chase.)
            if (isIn(player.level()) && !active(player) && !player.isSpectator() && player.isAlive() && !OmoriDefeat.active(player)
                    && player.tickCount > 5) {
                bringBack(player);
            }
        }
        for (Iterator<Spit> it = SPITS.iterator(); it.hasNext(); ) {
            if (spit(server, it.next(), false)) {
                it.remove();
            }
        }
    }

    private static void tick(ServerPlayer player, Chase chase) {
        if (!player.isAlive() || !isIn(player.level()) || OmoriDefeat.active(player) || !JuiceUtil.isOmori(player)) {
            // (Something else has it: /kill, a command, no class any more.)
            CHASES.remove(player.getUUID());
            PacketDistributor.sendToPlayer(player, message(ChasePayload.OVER, chase, new int[0]));
            return;
        }
        chase.t++;
        player.fallDistance = 0;
        player.setAirSupply(player.getMaxAirSupply());
        double x = player.getX() - chase.originX, z = player.getZ();
        if (chase.outcome != 0) {
            if (chase.t - chase.since >= (chase.outcome == ChasePayload.CAUGHT ? SCREAMS : COMES_OUT)) {
                CHASES.remove(player.getUUID());
                PacketDistributor.sendToPlayer(player, message(ChasePayload.OVER, chase, new int[0]));
                if (chase.outcome == ChasePayload.CAUGHT) {
                    lose(player);
                } else {
                    comeOut(player);
                }
            }
            return;
        }
        // Fallen out of it somehow: back on its floor.
        if (player.getY() < ChaseLayout.FLOOR - 1.5 || x < -0.5 || x > ChaseLayout.WIDTH + 0.5) {
            player.teleportTo(ChaseLayout.middle(chase.originX), ChaseLayout.FLOOR, Math.max(ChaseLayout.START_Z, z));
            return;
        }
        if (chase.built <= chase.length) {
            build(player.serverLevel(), chase, chase.built + 24);
        }
        if (chase.t < ChaseLayout.RUNS) {
            return;
        }
        int run = chase.t - ChaseLayout.RUNS;
        if (chase.endZ == 0 && run >= chase.chaseTicks - 100) {
            end(player.serverLevel(), chase, z);
            send(player, chase);
        }
        if (!holdForTests && run >= WAITS) {
            double gap = z - chase.something;
            // Now and then it surges (never from so near that it alone would catch).
            if (chase.t >= chase.lunges && gap > 6 && chase.t - chase.stumbled > 60) {
                chase.lunged = chase.t;
                chase.lunges = chase.t + 180 + player.getRandom().nextInt(100);
                PacketDistributor.sendToPlayer(player, message(ChasePayload.LUNGE, chase, new int[0]));
            }
            // Faster the farther, slower the nearer. OMORI runs 7.5, but round and over things it makes some 7.1: it is a
            // few blocks behind at its best, gets them back slowly, and two mistakes close together are its end.
            double blocksASecond = Mth.clamp(6.9 + (gap - 7) * 0.4, 6.6, 10.5) + 0.25 * Math.min(1, run / (double) chase.chaseTicks);
            blocksASecond = blocksASecond * StalkConfig.chaseSpeed() + (chase.t - chase.lunged < ChaseLayout.LUNGE_TICKS ? 2.2 : 0);
            chase.speed = (float) (blocksASecond / 20);
            chase.something += chase.speed;
        }
        if (run >= WAITS) {
            arms(player, chase, x, z);
        }
        if (!holdForTests && chase.t >= chase.scares && (chase.endZ == 0 || z < chase.endZ - 20)) {
            chase.scares = chase.t + 100 + player.getRandom().nextInt(80);
            int which = player.getRandom().nextInt(StalkConfig.disorients() ? ChaseLayout.SCARES : 2);
            scare(player, chase, z, which, player.getRandom().nextFloat() < StalkConfig.scareMoves());
        }
        if (z - chase.something < ChaseLayout.CATCHES) {
            finish(player, chase, ChasePayload.CAUGHT);
            return;
        }
        if (chase.endZ > 0 && z >= chase.endZ - 1.3) {
            finish(player, chase, ChasePayload.ESCAPED);
            return;
        }
        if (player.getY() < ChaseLayout.FLOOR + 0.6 && chase.t - chase.stumbled > 30) {
            for (Obstacle o : chase.obstacles) {
                if (o.kind() == ChaseLayout.HANDS && z >= o.z() && z < o.z() + ChaseLayout.HANDS_DEEP
                        && Mth.floor(x) / ChaseLayout.LANE != o.free()) {
                    chase.stumbled = chase.t;
                    PacketDistributor.sendToPlayer(player, message(ChasePayload.STUMBLE, chase, new int[0]));
                    break;
                }
            }
        }
        if (player.getY() < ChaseLayout.FLOOR - 0.6 && chase.t - chase.stumbled > 30) {
            // (Down one of its holes.)
            chase.stumbled = chase.t;
            PacketDistributor.sendToPlayer(player, message(ChasePayload.STUMBLE, chase, new int[0]));
        }
        if (chase.t % 4 == 0) {
            send(player, chase);
        }
    }

    private static void send(ServerPlayer player, Chase chase) {
        PacketDistributor.sendToPlayer(player, message(ChasePayload.RUN, chase, new int[0]));
    }

    private static void finish(ServerPlayer player, Chase chase, int outcome) {
        chase.outcome = outcome;
        chase.since = chase.t;
        chase.speed = 0;
        player.setDeltaMovement(Vec3.ZERO);
        PacketDistributor.sendToPlayer(player, message(outcome, chase, new int[0]));
    }

    // ---------------------------------------------------------------- how it ends

    private static ReturnPoint from(ServerPlayer player) {
        ReturnPoint back = player.getData(ModAttachments.SOMETHING_RETURN);
        if (back.known() && player.server.getLevel(back.dimension()) != null && !back.dimension().equals(LEVEL)) {
            return back;
        }
        ServerLevel overworld = player.server.overworld();
        BlockPos spawn = overworld.getSharedSpawnPos();
        return new ReturnPoint(Level.OVERWORLD, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, overworld.getSharedSpawnAngle(), 0);
    }

    private static void bringBack(ServerPlayer player) {
        ReturnPoint back = from(player);
        player.teleportTo(player.server.getLevel(back.dimension()), back.x(), back.y(), back.z(), back.yRot(), back.xRot());
        player.setData(ModAttachments.SOMETHING_RETURN, ReturnPoint.NONE);
        player.fallDistance = 0;
    }

    /** Caught: what a defeat takes, spat out where it was taken from; and OMORI is in WHITE SPACE. */
    private static void lose(ServerPlayer player) {
        ReturnPoint back = from(player);
        OmoriDefeat.Losses losses = OmoriDefeat.takeLosses(player);
        if (!losses.nothing()) {
            spitOut(player.server, back, losses);
        }
        OmoriDefeat.takenAway(player, back);
        player.setData(ModAttachments.SOMETHING_RETURN, ReturnPoint.NONE);
    }

    /** A black door where OMORI was, to spit {@code losses} out. */
    private static void spitOut(MinecraftServer server, ReturnPoint back, OmoriDefeat.Losses losses) {
        ServerLevel level = server.getLevel(back.dimension());
        BlockPos at = BlockPos.containing(back.x(), back.y(), back.z());
        level.getChunkSource().addRegionTicket(DOOR_TICKET, new ChunkPos(at), 2, at.hashCode());
        level.getChunk(at);
        Spit spit = new Spit();
        spit.level = back.dimension();
        spit.at = new Vec3(back.x(), back.y(), back.z());
        spit.yaw = back.yRot();
        spit.items.addAll(losses.items());
        spit.exp = losses.exp();
        long now = level.getGameTime();
        WhiteDoorEntity door = door(level, spit.at, spit.yaw);
        if (door != null) {
            long appear = now + 16, open = appear + WhiteDoorEntity.APPEAR_TICKS + 4;
            // (Open as long as it takes to spit it all out, a stack or two at a time.)
            door.schedule(appear, open, open + WhiteDoorEntity.OPEN_TICKS + spit.items.size() + 34);
            spit.door = door.getUUID();
        }
        spit.from = now + 16 + WhiteDoorEntity.APPEAR_TICKS + 4 + WhiteDoorEntity.OPEN_TICKS;
        SPITS.add(spit);
    }

    @Nullable
    private static WhiteDoorEntity door(ServerLevel level, Vec3 at, float yaw) {
        WhiteDoorEntity door = ModEntities.WHITE_DOOR.get().create(level);
        if (door == null) {
            return null;
        }
        door.moveTo(at.x, at.y, at.z, yaw, 0);
        door.setYHeadRot(yaw);
        door.setBlack(true);
        level.addFreshEntity(door);
        return door;
    }

    /** A bit more of it out of the door; {@code all}: everything now. Whether there is nothing left. */
    private static boolean spit(MinecraftServer server, Spit spit, boolean all) {
        ServerLevel level = server.getLevel(spit.level);
        if (level == null) {
            return true;
        }
        long now = level.getGameTime();
        if (!all && (now < spit.from || (now & 1) != 0)) {
            return false;
        }
        Vec3 way = Vec3.directionFromRotation(0, spit.yaw);
        Vec3 mouth = spit.at.add(way.scale(0.35)).add(0, 0.9, 0);
        RandomSource random = level.random;
        do {
            ItemStack stack = spit.items.poll();
            if (stack != null) {
                Vec3 motion = way.scale(all ? 0.05 : 0.18 + random.nextDouble() * 0.14)
                        .add((random.nextDouble() - 0.5) * 0.16, 0.18 + random.nextDouble() * 0.14, (random.nextDouble() - 0.5) * 0.16);
                ItemEntity item = new ItemEntity(level, mouth.x, mouth.y, mouth.z, stack, motion.x, motion.y, motion.z);
                item.setDefaultPickUpDelay();
                // (What a defeated OMORI drops no PASSIVE CLEANUP takes, the user's: nor this.)
                PassiveCleanup.keep(item);
                level.addFreshEntity(item);
                level.playSound(null, mouth.x, mouth.y, mouth.z, net.minecraft.sounds.SoundEvents.ITEM_PICKUP,
                        net.minecraft.sounds.SoundSource.NEUTRAL, 0.5F, 0.5F + random.nextFloat() * 0.3F);
            }
            if (spit.exp > 0) {
                int some = all || spit.items.isEmpty() ? spit.exp : Math.max(1, spit.exp / (spit.items.size() + 4));
                ExperienceOrb.award(level, mouth.add(way.scale(0.5)), some);
                spit.exp -= some;
            }
        } while (all && (!spit.items.isEmpty() || spit.exp > 0));
        return spit.items.isEmpty() && spit.exp <= 0;
    }

    /** Escaped: out of a black door, back where it was taken from. */
    private static void comeOut(ServerPlayer player) {
        ReturnPoint back = from(player);
        bringBack(player);
        ServerLevel level = player.serverLevel();
        Vec3 way = Vec3.directionFromRotation(0, back.yRot());
        WhiteDoorEntity door = door(level, new Vec3(back.x() - way.x * 0.9, back.y(), back.z() - way.z * 0.9), back.yRot());
        if (door != null) {
            long now = level.getGameTime();
            door.openNow(now, now + 30);
        }
        PacketDistributor.sendToPlayer(player, new FearBlackoutPayload(0, 4, 24));
        WorldFears.dark(level, player);
    }

    // ---------------------------------------------------------------- meanwhile

    /** Nothing else hurts it nor goes after it while it is chased. */
    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && active(player) && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof ServerPlayer player && active(player)) {
            event.setCanceled(true);
        }
    }

    // ---------------------------------------------------------------- leaving

    /** Left the game while chased: it is back where it was taken from when it returns (caught already: as caught). */
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Chase chase = CHASES.remove(event.getEntity().getUUID());
        if (chase != null && chase.outcome == ChasePayload.CAUGHT) {
            event.getEntity().getPersistentData().putBoolean(CAUGHT_TAG, true);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getPersistentData().getBoolean(CAUGHT_TAG)) {
            player.getPersistentData().remove(CAUGHT_TAG);
            lose(player);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (Spit spit : SPITS) {
            spit(event.getServer(), spit, true);
        }
        SPITS.clear();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        CHASES.clear();
        SPITS.clear();
    }
}
