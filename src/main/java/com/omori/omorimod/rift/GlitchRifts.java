package com.omori.omorimod.rift;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.glitch.GlitchConfig;
import com.omori.omorimod.glitch.GlitchKind;
import com.omori.omorimod.glitch.GlitchMob;
import com.omori.omorimod.glitch.GlitchSpawner;
import com.omori.omorimod.headspace.ForestSegments;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HeadspaceBlocks;
import com.omori.omorimod.headspace.HsMap;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.melon.WatermelonBlock;
import com.omori.omorimod.melon.WatermelonBlocks;
import com.omori.omorimod.melon.WatermelonLoot;
import com.omori.omorimod.network.RiftPayload;
import com.omori.omorimod.tvgirl.Firewall;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * GLITCH RIFTS: once a part of the Vast Forest is restored (ForestSegments), distorted pieces of it tear into the
 * Overworld near the OMORIS there (the crops', the train station's, the pinwheels', the long ladder's, PYREFLY FOREST's,
 * the sea's: each part the RECYCLING MACHINE brings back), its glitches coming out of them. Near each player of OMORI's
 * class in survival, and no one else (the user's, 2026-12-17: "solo se generaran a los jugadores omori"), unless their
 * REMOTE EXECUTOR's Firewall is on (tvgirl/Firewall): every few minutes (GlitchConfig), wherever they go, never a set
 * number of them to run out (and so a few
 * at once, now and then). The higher a restored segment, the likelier its rifts: the highest's most of the time, the
 * rest shared by those below (rift.lowerShare); each segment beyond the first makes them all come a tenth sooner. Each MARKED a
 * moment (an outline of glitches, the players near it glitching, shaking: client/RiftClient), then OPEN (the
 * Overworld's blocks there taken, the forest's put in their place, its art drawn over them, glitched), its glitches
 * coming as long as someone is near (a few at a time); then gone again (CLOSING), everything there put back as it was:
 * after a while, or soon when nobody is near. So the world never fills up with them. /rift spawn|clear|list.
 * The sea's are pieces of sea sunk into the ground (SeaRift).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class GlitchRifts {

    /** A segment whose rifts come, with the maps they tear out of. */
    public record Source(ForestSegments.Segment segment, int... maps) {
    }

    /**
     * The segments whose rifts come, from the lowest (its glitches' OMORI levels) to the highest. PYREFLY FOREST's from its
     * own maps with glitches on them: not its way in, without any, nor the LOST FOREST past it (far stronger). The BEACH's
     * are the DEEP WELL's sea's, its glitches' (SeaRift).
     */
    public static final List<Source> SOURCES = List.of(new Source(ForestSegments.Segment.CROPS, 95),
            new Source(ForestSegments.Segment.TRAIN, 103, 105), new Source(ForestSegments.Segment.WINDMILLS, 99, 100),
            new Source(ForestSegments.Segment.LADDER, 117), new Source(ForestSegments.Segment.PYREFLY, 153, 154, 155, 156, 157, 158, 159, 160),
            new Source(ForestSegments.Segment.BEACH, SeaRift.MAP));
    /** How long it is outlined before it tears in, how long it takes to go (ticks). */
    public static final int MARK_TICKS = 40, CLOSE_TICKS = 30;
    /** No two closer than this (blocks, middle to middle): never one over another. */
    public static final double SPACING = 40;
    /** How far in front of a player one comes (blocks, its middle). */
    private static final double FROM = 15, TO = 26;
    /** With nobody this near (blocks) for EMPTY_TICKS, it goes. */
    private static final double NEAR = 64;
    public static final int EMPTY_TICKS = 2400;
    /** Its glitches come while someone is this near (blocks), one every SPAWN_EVERY ticks at most. */
    private static final double LIVELY = 40;
    public static final int SPAWN_EVERY = 160;
    /** How many blocks over its own are cleared (trees, hills). */
    private static final int CLEAR = 10;
    /** Its glitches' mark (their rift's id). */
    public static final String TAG = "omori_rift";
    /** The first rift near a player comes this long (ticks) after its segment is there, give or take. */
    private static final int FIRST_DELAY = 1200;
    /** Per player: when (game time) the next rift may come near them. */
    private static final Map<UUID, Long> NEXT = new HashMap<>();
    /** For tests: none comes by itself, only when it is told to ({@link #nextForTests}). */
    public static boolean holdForTests;

    private GlitchRifts() {
    }

    // ---------------------------------------------------------------- the world's

    /** The rifts there are now. */
    public static List<GlitchRift> rifts(MinecraftServer server) {
        return List.copyOf(data(server).rifts);
    }

    @Nullable
    public static GlitchRift byId(MinecraftServer server, int id) {
        for (GlitchRift rift : data(server).rifts) {
            if (rift.id == id) return rift;
        }
        return null;
    }

    private static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load, null), "omori_glitch_rifts");
    }

    // ---------------------------------------------------------------- coming and going

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return;
        }
        Data data = data(level.getServer());
        long now = level.getGameTime();
        for (GlitchRift rift : new ArrayList<>(data.rifts)) {
            tick(level, data, rift, now);
        }
        if (now % 20 != 0 || !GlitchConfig.rifts()) {
            return;
        }
        List<Source> open = unlocked(level.getServer());
        for (ServerPlayer player : level.players()) {
            if (open.isEmpty() || !comeTo(player)) {
                // (Its first one some time after there is one to come: the Firewall off again too.)
                NEXT.remove(player.getUUID());
                continue;
            }
            if (holdForTests && !NEXT.containsKey(player.getUUID())) {
                continue;
            }
            long next = NEXT.computeIfAbsent(player.getUUID(), id -> now + FIRST_DELAY / 2 + level.random.nextInt(FIRST_DELAY));
            if (now < next) {
                continue;
            }
            GlitchRift rift = openNear(player, pick(open, level.random).segment(), false);
            // (Nowhere fit: tried again soon.)
            NEXT.put(player.getUUID(), rift == null ? now + 200 : now + interval(open.size(), level.random));
        }
    }

    /** Whether rifts come near that player: an OMORI, in survival, its Firewall not on. */
    public static boolean comeTo(ServerPlayer player) {
        return JuiceUtil.isOmori(player) && !player.isSpectator() && !player.isCreative() && !Firewall.on(player);
    }

    /** The segments whose rifts come now (theirs restored), lowest first. */
    public static List<Source> unlocked(MinecraftServer server) {
        var restored = ForestSegments.unlocked(server);
        return SOURCES.stream().filter(s -> restored.contains(s.segment())).toList();
    }

    /**
     * Which of them a rift comes from: the highest most of the time; the rest of the time (rift.lowerShare) one of those
     * below it, as likely as each other.
     */
    public static Source pick(List<Source> open, RandomSource random) {
        if (open.size() == 1 || random.nextDouble() >= GlitchConfig.riftLowerShare()) {
            return open.get(open.size() - 1);
        }
        return open.get(random.nextInt(open.size() - 1));
    }

    /** How long (ticks) until the next rift near a player: rift.minMinutes to rift.maxMinutes, a tenth less for each segment beyond the first. */
    public static long interval(int segments, RandomSource random) {
        int min = GlitchConfig.riftMinMinutes(), max = Math.max(min, GlitchConfig.riftMaxMinutes());
        double sooner = Math.pow(1 - GlitchConfig.riftFasterEachTier(), Math.max(0, segments - 1));
        return Math.round((1200L * min + random.nextInt(1200 * (max - min) + 1)) * sooner);
    }

    @Nullable
    private static Source source(ForestSegments.Segment segment) {
        for (Source s : SOURCES) {
            if (s.segment() == segment) return s;
        }
        return null;
    }

    /** When the next rift may come near that player (game time; tests). */
    public static void nextForTests(ServerPlayer player, long gameTime) {
        NEXT.put(player.getUUID(), gameTime);
    }

    private static void tick(ServerLevel level, Data data, GlitchRift rift, long now) {
        switch (rift.phase) {
            case MARKED -> {
                if (now - rift.since >= MARK_TICKS) {
                    tear(level, rift);
                    rift.phase = GlitchRift.Phase.OPEN;
                    rift.since = now;
                    rift.lastNear = now;
                    rift.lastSpawn = now - SPAWN_EVERY + 20;
                    data.setDirty();
                    send(level.getServer(), rift, now);
                }
            }
            case OPEN -> {
                boolean near = false, lively = false;
                for (ServerPlayer player : level.players()) {
                    double d = rift.distanceTo(player.getX(), player.getZ());
                    near |= d < NEAR && !player.isSpectator();
                    lively |= d < LIVELY && !player.isSpectator();
                }
                if (near) {
                    rift.lastNear = now;
                }
                if (now >= rift.until || now - rift.lastNear >= EMPTY_TICKS) {
                    close(level, rift, now);
                    return;
                }
                if (lively && now - rift.lastSpawn >= SPAWN_EVERY && glitches(level, rift).size() < GlitchConfig.riftMostAlive()) {
                    // (None fit there just now: tried again in a second.)
                    rift.lastSpawn = spawn(level, rift, level.random) != null ? now : now - SPAWN_EVERY + 20;
                }
            }
            case CLOSING -> {
                if (now - rift.since >= CLOSE_TICKS) {
                    putBack(level, rift);
                    data.rifts.remove(rift);
                    data.setDirty();
                    PacketDistributor.sendToAllPlayers(RiftPayload.gone(rift.id));
                }
            }
        }
    }

    /** It goes (CLOSE_TICKS of glitching, then everything put back). */
    public static void close(ServerLevel level, GlitchRift rift, long now) {
        if (rift.phase == GlitchRift.Phase.CLOSING) {
            return;
        }
        if (rift.phase == GlitchRift.Phase.MARKED) {
            // (Nothing taken yet.)
            rift.until = now;
        }
        rift.phase = GlitchRift.Phase.CLOSING;
        rift.since = now;
        data(level.getServer()).setDirty();
        send(level.getServer(), rift, now);
    }

    /** Gone at once, everything put back (/rift clear, tests). */
    public static void removeNow(ServerLevel level, GlitchRift rift) {
        putBack(level, rift);
        data(level.getServer()).rifts.remove(rift);
        data(level.getServer()).setDirty();
        PacketDistributor.sendToAllPlayers(RiftPayload.gone(rift.id));
    }

    private static void send(MinecraftServer server, GlitchRift rift, long now) {
        PacketDistributor.sendToAllPlayers(RiftPayload.of(rift, now));
    }

    // ---------------------------------------------------------------- where one comes

    /**
     * A rift of that segment in front of the player (MARKED now): its shape a piece of the segment's map, where the
     * ground is fit (land, not too steep, no water about, nothing kept in containers). {@code anywhere}: even with
     * another one near. Null if nowhere fit was found.
     */
    @Nullable
    public static GlitchRift openNear(ServerPlayer player, ForestSegments.Segment segment, boolean anywhere) {
        return openNear(player, segment, anywhere, -1);
    }

    /** For tests: one out of that map of the segment's. */
    @Nullable
    public static GlitchRift openNearForTests(ServerPlayer player, ForestSegments.Segment segment, int map) {
        return openNear(player, segment, true, map);
    }

    @Nullable
    private static GlitchRift openNear(ServerPlayer player, ForestSegments.Segment segment, boolean anywhere, int only) {
        ServerLevel level = player.serverLevel();
        Source source = source(segment);
        if (source == null || level.dimension() != Level.OVERWORLD) {
            return null;
        }
        Data data = data(level.getServer());
        RandomSource random = level.random;
        for (int attempt = 0; attempt < 16; attempt++) {
            int map = only >= 0 ? only : source.maps()[random.nextInt(source.maps().length)];
            HsMap hs = Headspace.map(map);
            boolean sea = SeaRift.of(segment);
            long seed = random.nextLong();
            Shape shape = sea ? SeaRift.shape(random) : shape(hs, map, random);
            if (shape == null) {
                continue;
            }
            float yaw = player.getYRot() + (random.nextFloat() - 0.5F) * 140;
            double distance = FROM + random.nextDouble() * (TO - FROM);
            double cx = player.getX() - Mth.sin(yaw * Mth.DEG_TO_RAD) * distance, cz = player.getZ() + Mth.cos(yaw * Mth.DEG_TO_RAD) * distance;
            int originX = Mth.floor(cx) - shape.w, originZ = Mth.floor(cz) - shape.h;
            if (!anywhere && data.rifts.stream().anyMatch(r -> Math.hypot(r.centreX() - cx, r.centreZ() - cz) < SPACING)) {
                continue;
            }
            // (Never over another one, even where it may come anywhere.)
            if (data.rifts.stream().anyMatch(r -> originX - 2 < r.originX + 2 * r.w + 2 && r.originX - 2 < originX + 2 * shape.w + 2
                    && originZ - 2 < r.originZ + 2 * r.h + 2 && r.originZ - 2 < originZ + 2 * shape.h + 2)) {
                continue;
            }
            int[] site = sea ? SeaRift.site(level, shape, originX, originZ, seed) : site(level, hs, shape, originX, originZ);
            if (site == null) {
                continue;
            }
            long now = level.getGameTime();
            GlitchRift rift = new GlitchRift(data.nextId++, segment, map, shape.x0, shape.y0, shape.w, shape.h, shape.mask,
                    originX, site[0], originZ, site[1], seed);
            rift.since = now;
            rift.born = now;
            long life = GlitchConfig.riftLifeMinutes() * 1200L;
            rift.until = now + MARK_TICKS + life * 4 / 5 + random.nextInt((int) (life * 2 / 5) + 1);
            rift.lastNear = now;
            data.rifts.add(rift);
            data.setDirty();
            send(level.getServer(), rift, now);
            return rift;
        }
        return null;
    }

    /** A piece of a map: tiles x0, y0, w by h, those in mask. */
    record Shape(int x0, int y0, int w, int h, boolean[] mask) {
    }

    /**
     * A new shape each time: round a walkable tile of the map, a blob with a ragged, wavy edge (a few waves of their own
     * round it, bites out of its rim), all in one piece; only the map's own tiles, never its long ladder's (drawn far higher
     * than a rift has blocks for). Null if none came out big enough.
     */
    @Nullable
    static Shape shape(HsMap hs, int map, RandomSource random) {
        int rx = 4 + random.nextInt(4), ry = 4 + random.nextInt(4);
        int w = 2 * rx + 1, h = 2 * ry + 1;
        if (hs.width <= w || hs.height <= h) {
            return null;
        }
        HsMap.Thing ladder = Headspace.tallLadder(map);
        for (int attempt = 0; attempt < 40; attempt++) {
            int sx = rx + random.nextInt(hs.width - w + 1), sy = ry + random.nextInt(hs.height - h + 1);
            if (hs.cell(sx, sy) != '.' || !HsWorld.owns(map, sx, sy)) {
                continue;
            }
            boolean[] mask = blob(rx, ry, random, (i, j) -> HsWorld.owns(map, sx - rx + i, sy - ry + j)
                    && !ladderTile(ladder, sx - rx + i, sy - ry + j));
            int size = 0, walkable = 0;
            for (int j = 0; j < h; j++) {
                for (int i = 0; i < w; i++) {
                    if (!mask[j * w + i]) continue;
                    size++;
                    if (hs.cell(sx - rx + i, sy - ry + j) == '.') walkable++;
                }
            }
            if (size >= 24 && walkable * 100 >= size * 35) {
                return new Shape(sx - rx, sy - ry, w, h, mask);
            }
        }
        return null;
    }

    /** Whether a tile of a shape may be in it. */
    interface May {
        boolean be(int i, int j);
    }

    /** A blob 2 rx + 1 by 2 ry + 1 with a ragged, wavy edge, all in one piece round its middle, of the tiles that may be in it. */
    static boolean[] blob(int rx, int ry, RandomSource random, May may) {
        int w = 2 * rx + 1, h = 2 * ry + 1;
        double p2 = random.nextDouble() * Mth.TWO_PI, p3 = random.nextDouble() * Mth.TWO_PI, p5 = random.nextDouble() * Mth.TWO_PI;
        double a2 = 0.12 + random.nextDouble() * 0.16, a3 = 0.06 + random.nextDouble() * 0.12, a5 = random.nextDouble() * 0.1;
        boolean[] in = new boolean[w * h];
        for (int j = 0; j < h; j++) {
            for (int i = 0; i < w; i++) {
                double dx = (i - rx) / (rx + 0.5), dy = (j - ry) / (ry + 0.5), d = Math.hypot(dx, dy), a = Math.atan2(dy, dx);
                double r = 0.92 + a2 * Math.sin(2 * a + p2) + a3 * Math.sin(3 * a + p3) + a5 * Math.sin(5 * a + p5);
                // (Bites out of its rim.)
                boolean bitten = d > 0.6 * r && random.nextFloat() < 0.12F;
                in[j * w + i] = d <= r && !bitten && may.be(i, j);
            }
        }
        // All in one piece: what joins its middle.
        boolean[] mask = new boolean[w * h];
        Deque<int[]> todo = new ArrayDeque<>();
        todo.add(new int[]{rx, ry});
        mask[ry * w + rx] = in[ry * w + rx];
        while (!todo.isEmpty() && mask[ry * w + rx]) {
            int[] t = todo.poll();
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int i = t[0] + d[0], j = t[1] + d[1];
                if (i >= 0 && j >= 0 && i < w && j < h && in[j * w + i] && !mask[j * w + i]) {
                    mask[j * w + i] = true;
                    todo.add(new int[]{i, j});
                }
            }
        }
        return mask;
    }

    /** Whether that tile has that long ladder (its blocks, its picture) standing on it. */
    private static boolean ladderTile(@Nullable HsMap.Thing ladder, int tx, int ty) {
        return ladder != null && ty == Math.floorDiv(ladder.planeZ(), 32) && tx >= Math.floorDiv(ladder.left(), 32)
                && tx <= Math.floorDiv(ladder.left() + ladder.w() - 1, 32);
    }

    /** How high (blocks) a map's own blocks go over its floor: its highest ground and its walls over it. */
    static int ownHeight(HsMap hs) {
        int most = 0;
        for (int y = 0; y < hs.height; y++) {
            for (int x = 0; x < hs.width; x++) {
                most = Math.max(most, hs.level(x, y));
            }
        }
        return 2 * most + Headspace.WALL_HEIGHT + 1;
    }

    /**
     * Where a shape could be laid with tile (x0, y0)'s corner at originX, originZ: its floor (the ground at its lower
     * quarter) and the highest ground over it; null if the ground isn't fit: not all there yet, water or lava on it or
     * round it, too steep, anything with something kept in it (chests, furnaces, beds...).
     */
    @Nullable
    static int[] site(ServerLevel level, HsMap hs, Shape shape, int originX, int originZ) {
        List<Integer> heights = new ArrayList<>();
        for (int j = 0; j < shape.h; j++) {
            for (int i = 0; i < shape.w; i++) {
                if (!shape.mask[j * shape.w + i]) continue;
                for (int dx = 0; dx < 2; dx++) {
                    for (int dz = 0; dz < 2; dz++) {
                        int x = originX + 2 * i + dx, z = originZ + 2 * j + dz;
                        if (!level.hasChunkAt(new BlockPos(x, 0, z))) {
                            return null;
                        }
                        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                        if (!level.getBlockState(new BlockPos(x, y - 1, z)).getFluidState().isEmpty()) {
                            return null;
                        }
                        heights.add(y);
                    }
                }
            }
        }
        if (heights.isEmpty()) {
            return null;
        }
        heights.sort(Integer::compare);
        int ground = heights.get(heights.size() / 4), floor = ground - 1, highest = heights.get(heights.size() - 1);
        int own = ownHeight(hs);
        if (highest - ground > 7 || ground - heights.get(0) > 5 || floor - 1 < level.getMinBuildHeight()
                || floor + own + CLEAR >= level.getMaxBuildHeight()) {
            return null;
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int j = -1; j <= shape.h; j++) {
            for (int i = -1; i <= shape.w; i++) {
                boolean mine = i >= 0 && j >= 0 && i < shape.w && j < shape.h && shape.mask[j * shape.w + i];
                // (Round it too: nothing flows in.)
                boolean round = !mine && near(shape, i, j);
                if (!mine && !round) continue;
                for (int dx = -1; dx < 3; dx++) {
                    for (int dz = -1; dz < 3; dz++) {
                        int x = originX + 2 * i + dx, z = originZ + 2 * j + dz;
                        for (int y = Math.max(level.getMinBuildHeight(), floor - 3); y <= floor + own + CLEAR; y++) {
                            pos.set(x, y, z);
                            if (!level.getFluidState(pos).isEmpty() && y >= floor) {
                                return null;
                            }
                            if (mine && level.getBlockEntity(pos) != null) {
                                return null;
                            }
                        }
                    }
                }
            }
        }
        return new int[]{floor, highest};
    }

    private static boolean near(Shape shape, int i, int j) {
        for (int dj = -1; dj <= 1; dj++) {
            for (int di = -1; di <= 1; di++) {
                int a = i + di, b = j + dj;
                if (a >= 0 && b >= 0 && a < shape.w && b < shape.h && shape.mask[b * shape.w + a]) return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- tearing in, putting back

    /**
     * Its tiles torn in: under its floor, earth down to the ground; from its floor up, the forest's own blocks for
     * those tiles (copied from the Vast Forest, laid out there first if need be); over them, cleared. What was there is
     * kept, to be put back; whoever is caught inside lifted out.
     */
    static void tear(ServerLevel level, GlitchRift rift) {
        if (rift.isSea()) {
            SeaRift.tear(level, rift);
            if (level.getRandom().nextDouble() < GlitchConfig.riftMelonChance()) {
                SeaRift.melon(level, rift);
            }
            return;
        }
        ServerLevel forest = level.getServer().getLevel(Headspace.LEVEL);
        if (forest == null) {
            return;
        }
        Headspace.ensure(forest, rift.map);
        HsMap hs = Headspace.map(rift.map);
        HsWorld.Placement at = HsWorld.placement(rift.map);
        int own = ownHeight(hs);
        BlockState sign = HeadspaceBlocks.SIGN.get().defaultBlockState(), wall = HeadspaceBlocks.WALL.get().defaultBlockState();
        BlockState earth = Blocks.DIRT.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos from = new BlockPos.MutableBlockPos();
        for (int ty = rift.y0; ty < rift.y0 + rift.h; ty++) {
            for (int tx = rift.x0; tx < rift.x0 + rift.w; tx++) {
                if (!rift.owns(tx, ty)) continue;
                for (int dx = 0; dx < 2; dx++) {
                    for (int dz = 0; dz < 2; dz++) {
                        int x = rift.blockX(tx) + dx, z = rift.blockZ(ty) + dz;
                        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                        // (What is under its floor kept as it is too: the floor lets the light through, and grass would spread
                        // onto the earth under it meanwhile.)
                        for (int y = rift.floorY - 2; y < rift.floorY; y++) {
                            BlockPos under = new BlockPos(x, y, z);
                            rift.saved.putIfAbsent(under.asLong(), level.getBlockState(under));
                        }
                        for (int y = ground; y < rift.floorY; y++) {
                            put(level, rift, new BlockPos(x, y, z), earth);
                        }
                        for (int y = 0; y <= own; y++) {
                            from.set(at.blockX(tx) + dx, at.y() + y, at.blockZ(ty) + dz);
                            BlockState state = forest.getBlockState(from);
                            // (A signpost's shape is worked out where it stands in the forest: here, a plain wall. The
                            // forest's WATERMELONS stay there: once only, melon/ForestMelons; the rift has its own. KITE
                            // KID's kite and a picnic's food too: drawn only where they are in the forest.)
                            put(level, rift, new BlockPos(x, rift.floorY + y, z), state.is(sign.getBlock()) ? wall
                                    : state.getBlock() instanceof WatermelonBlock || state.is(HeadspaceBlocks.KITE.get())
                                    || state.is(HeadspaceBlocks.PICNIC.get()) ? air : state);
                        }
                        for (int y = rift.floorY + own + 1; y <= rift.floorY + own + CLEAR; y++) {
                            put(level, rift, new BlockPos(x, y, z), air);
                        }
                    }
                }
            }
        }
        if (level.getRandom().nextDouble() < GlitchConfig.riftMelonChance()) {
            melon(level, rift, hs);
        }
        lift(level, rift);
    }

    /**
     * Now and then (GlitchConfig: rift.melonChance) a WATERMELON in it, on one of its walkable tiles: of its level's stage
     * (its glitches' OMORI levels). Kept with the rest: gone with it if nobody smashed it.
     */
    private static void melon(ServerLevel level, GlitchRift rift, HsMap hs) {
        List<int[]> tiles = new ArrayList<>();
        for (int ty = rift.y0; ty < rift.y0 + rift.h; ty++) {
            for (int tx = rift.x0; tx < rift.x0 + rift.w; tx++) {
                if (rift.owns(tx, ty) && hs.cell(tx, ty) == '.' && hs.kind(tx, ty) == '.') tiles.add(new int[]{tx, ty});
            }
        }
        if (tiles.isEmpty()) {
            return;
        }
        RandomSource random = level.getRandom();
        int[] tile = tiles.get(random.nextInt(tiles.size()));
        WatermelonLoot.Stage stage = WatermelonLoot.Stage.forLevel(GlitchSpawner.mostLevelOfRift(rift.map));
        BlockPos at = new BlockPos(rift.blockX(tile[0]) + random.nextInt(2), rift.floorY + 1 + 2 * hs.level(tile[0], tile[1]),
                rift.blockZ(tile[1]) + random.nextInt(2));
        put(level, rift, at, WatermelonBlocks.WATERMELONS.get(stage.ordinal()).get().defaultBlockState());
    }

    static void put(ServerLevel level, GlitchRift rift, BlockPos pos, BlockState state) {
        BlockState was = level.getBlockState(pos);
        if (was.equals(state)) {
            return;
        }
        rift.saved.putIfAbsent(pos.asLong(), was);
        level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    /** Everything it took put back as it was; its glitches gone with it. */
    static void putBack(ServerLevel level, GlitchRift rift) {
        if (rift.isSea()) {
            SeaRift.dry(level, rift);
        }
        for (Map.Entry<Long, BlockState> e : rift.saved.entrySet()) {
            level.setBlock(BlockPos.of(e.getKey()), e.getValue(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        rift.saved.clear();
        if (rift.isSea()) {
            SeaRift.lift(level, rift);
        } else {
            lift(level, rift);
        }
        for (Entity glitch : glitches(level, rift)) {
            glitch.discard();
        }
    }

    /** Players caught inside blocks there: up onto what is over them. */
    private static void lift(ServerLevel level, GlitchRift rift) {
        for (ServerPlayer player : level.players()) {
            if (!rift.covers(player.getBlockX(), player.getBlockZ()) || level.noCollision(player)) continue;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, player.getBlockX(), player.getBlockZ());
            player.teleportTo(player.getX(), y, player.getZ());
        }
    }

    /** The bounds of what it covers (and a way round). */
    private static AABB bounds(GlitchRift rift, double round) {
        return new AABB(rift.originX - round, rift.floorY - 8 - round, rift.originZ - round,
                rift.originX + 2 * rift.w + round, rift.top + 16 + round, rift.originZ + 2 * rift.h + round);
    }

    // ---------------------------------------------------------------- its glitches

    /** Its glitches about now (wherever they went). */
    public static List<GlitchMob> glitches(ServerLevel level, GlitchRift rift) {
        return level.getEntitiesOfClass(GlitchMob.class, bounds(rift, 48), m -> m.getPersistentData().getInt(TAG) == rift.id);
    }

    /** One more of its glitches (its segment's: GlitchSpawner) on a walkable tile of it. */
    @Nullable
    public static GlitchMob spawn(ServerLevel level, GlitchRift rift, RandomSource random) {
        if (rift.isSea()) {
            return SeaRift.spawn(level, rift, random);
        }
        HsMap hs = Headspace.map(rift.map);
        GlitchKind[] kinds = GlitchSpawner.ofRift(rift.map);
        if (kinds.length == 0) {
            return null;
        }
        // Its walkable tiles, a few of them tried in turn.
        List<int[]> tiles = new ArrayList<>();
        for (int ty = rift.y0; ty < rift.y0 + rift.h; ty++) {
            for (int tx = rift.x0; tx < rift.x0 + rift.w; tx++) {
                if (rift.owns(tx, ty) && hs.cell(tx, ty) == '.' && hs.kind(tx, ty) == '.') tiles.add(new int[]{tx, ty});
            }
        }
        for (int attempt = 0; attempt < 8 && !tiles.isEmpty(); attempt++) {
            int[] tile = tiles.remove(random.nextInt(tiles.size()));
            int tx = tile[0], ty = tile[1];
            GlitchKind kind = com.omori.omorimod.foe.book.FoeRules.which(kinds, random);
            if (kind == null) {
                return null;
            }
            GlitchMob glitch = GlitchSpawner.spawn(level, kind, rift.blockX(tx) + 1, rift.floorY + 1 + 2 * hs.level(tx, ty), rift.blockZ(ty) + 1,
                    GlitchSpawner.levelAt(kind, rift.map, random), random);
            if (glitch != null) {
                glitch.getPersistentData().putInt(TAG, rift.id);
                return glitch;
            }
        }
        return null;
    }

    /** A rift's glitch whose rift is gone (left in a chunk saved while it was there): not back. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel level && event.getEntity() instanceof GlitchMob glitch
                && glitch.getPersistentData().contains(TAG) && byId(level.getServer(), glitch.getPersistentData().getInt(TAG)) == null) {
            event.setCanceled(true);
        }
    }

    // ---------------------------------------------------------------- the players told

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            tell(player);
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getTo() == Level.OVERWORLD) {
            tell(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        NEXT.remove(event.getEntity().getUUID());
    }

    private static void tell(ServerPlayer player) {
        long now = player.server.overworld().getGameTime();
        for (GlitchRift rift : data(player.server).rifts) {
            PacketDistributor.sendToPlayer(player, RiftPayload.of(rift, now));
        }
    }

    // ---------------------------------------------------------------- /rift

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("rift").requires(source -> source.hasPermission(2))
                .then(Commands.literal("spawn").executes(c -> spawnCommand(c.getSource().getPlayerOrException(), ForestSegments.Segment.CROPS))
                        .then(Commands.argument("segment", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(
                                SOURCES.stream().map(s -> s.segment().id()), b)).executes(c -> {
                            ForestSegments.Segment s = ForestSegments.Segment.byId(StringArgumentType.getString(c, "segment"));
                            if (s == null || source(s) == null) {
                                c.getSource().sendFailure(Component.translatable("command.omori.rift.no_source", StringArgumentType.getString(c, "segment")));
                                return 0;
                            }
                            return spawnCommand(c.getSource().getPlayerOrException(), s);
                        })))
                .then(Commands.literal("clear").executes(c -> {
                    ServerLevel level = c.getSource().getServer().overworld();
                    List<GlitchRift> all = rifts(c.getSource().getServer());
                    for (GlitchRift rift : all) {
                        removeNow(level, rift);
                    }
                    c.getSource().sendSuccess(() -> Component.translatable("command.omori.rift.cleared", all.size()), true);
                    return all.size();
                }))
                .then(Commands.literal("list").executes(c -> {
                    List<GlitchRift> all = rifts(c.getSource().getServer());
                    StringBuilder sb = new StringBuilder();
                    for (GlitchRift r : all) {
                        sb.append(sb.isEmpty() ? "" : ", ").append("#").append(r.id).append(" ").append(r.segment.id()).append(" ")
                                .append(r.phase.name().toLowerCase(Locale.ROOT)).append(" @ ").append((int) r.centreX()).append(" ")
                                .append(r.floorY + 1).append(" ").append((int) r.centreZ());
                    }
                    c.getSource().sendSuccess(() -> all.isEmpty() ? Component.translatable("command.omori.rift.none") : Component.literal(sb.toString()), false);
                    return all.size();
                })));
    }

    private static int spawnCommand(ServerPlayer player, ForestSegments.Segment segment) {
        GlitchRift rift = openNear(player, segment, true);
        if (rift == null) {
            player.sendSystemMessage(Component.translatable("command.omori.rift.nowhere"));
            return 0;
        }
        player.sendSystemMessage(Component.translatable("command.omori.rift.spawned", segment.id(), (int) rift.centreX(), rift.floorY + 1, (int) rift.centreZ()));
        return 1;
    }

    // ---------------------------------------------------------------- kept with the world

    static final class Data extends SavedData {
        final List<GlitchRift> rifts = new ArrayList<>();
        int nextId = 1;

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data d = new Data();
            d.nextId = Math.max(1, tag.getInt("NextId"));
            ListTag list = tag.getList("Rifts", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                d.rifts.add(GlitchRift.load(list.getCompound(i), registries));
            }
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putInt("NextId", nextId);
            ListTag list = new ListTag();
            for (GlitchRift rift : rifts) list.add(rift.save());
            tag.put("Rifts", list);
            return tag;
        }
    }

    /** (Its segments' maps, for the client's tests.) */
    public static int[] sources() {
        return SOURCES.stream().flatMapToInt(s -> java.util.Arrays.stream(s.maps())).toArray();
    }
}
