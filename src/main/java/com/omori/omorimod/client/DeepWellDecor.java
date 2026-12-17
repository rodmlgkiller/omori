package com.omori.omorimod.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.deepwell.DeepWell;
import com.omori.omorimod.deepwell.DeepWellSites;
import com.omori.omorimod.deepwell.DeepWellTerrain;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The DEEP WELL's things (OMORI's own, cut out of its DEEP WELL's pictures: tools/deepwell/DeepWellAtlas), standing on its
 * floor (deepwell/DeepWellTerrain) as the Vast Forest's things stand, each turned to whoever looks (only round: upright):
 * <ul>
 * <li>each place its own, the same for everyone (from where it is): coral bushes, small corals, anemones, rocks on the
 * sand; small corals on the rocks; kelp in fields, swaying (OMORI's seaweed's frames); dark spires and BLACK SPACE's black
 * reeds down in the trenches, and, deepest down, black hands reaching up out of the floor (SOMETHING IN THE WATER's);
 * jellyfish drifting over it all (their glassy, fading parts see-through); giant clams lying on the sand (in 3D:
 * DeepWellClam), their shells opening and closing;</li>
 * <li>its sites, one in each big square of the sea: the sunken ship in the middle with the LAST RESORT's sign fallen by it;
 * elsewhere a reef (black reeds where OMORI's BRANCH CORAL was, which isn't here, nor its apple tree), the SEACOW FARMS
 * (its board, its sea cows wandering, glitched past knowing), a sunken road (taxis, lamps, a stop sign, JAWSUM LOANS,
 * WANTED, GATORNEY AT LAW), the yellow submarine, and the anglerfish's mouth among spires.</li>
 * </ul>
 * The great things that were ways in in OMORI (the ship, the barn, the shark fin's hut, the submarine, the anglerfish's
 * mouth) are paintings here (deepwell/DeepWellSites): standing still as they are drawn, with some thickness. A share of
 * all of it (GLITCHED) is glitched: slices of it slid aside, its colours apart, gone a moment.
 * Only what is near enough to be seen through the sea's fog is drawn.
 */
public final class DeepWellDecor {

    static final ResourceLocation ATLAS = OmoriSprites.rl("textures/deepwell/decor.png");
    private static final ResourceLocation TABLE = OmoriSprites.rl("deepwell/decor.json");
    /** SOMETHING IN THE WATER's black hands reaching up (8 frames of 32 x 32, 3 ticks each). */
    static final ResourceLocation HANDS = OmoriSprites.rl("textures/block/fear_hand_up_wave.png");
    /** Its pictures' scale: OMORI's pixels, 16 a block. */
    static final float PIXEL = 1 / 16F;
    /** How far round the camera things are drawn (blocks: the fog's end a little over). */
    private static final double SEEN = 92;
    /** One square of the sea: one site in each (blocks). */
    private static final int SITE = DeepWellTerrain.SITE;
    /** The share of its things glitched (each its own, from where it is). */
    static final float GLITCHED = 0.15F;

    private DeepWellDecor() {
    }

    /** A picture: its frames (u0, v0, u1, v1), and in the atlas's pixels (x, y), its size (OMORI's pixels). */
    record Sprite(String name, float[][] frames, int[][] at, int w, int h) {
    }

    /**
     * How a thing is: standing; drifting (a jellyfish, see-through); walking to and fro (a sea cow); swaying (kelp); a black
     * hand reaching up; a giant clam (3D).
     */
    enum Kind {STAND, DRIFT, WALK, SWAY, HAND, CLAM}

    /**
     * A thing: its picture, where it stands (its feet's middle), how big, its own moment (its moves'), how it is, how
     * glitched (0 not at all .. 1), which way it lies (clams: degrees).
     */
    record Thing(Sprite sprite, double x, double y, double z, float scale, float phase, Kind kind, float glitch, float yaw) {
    }

    @Nullable
    private static Map<String, Sprite> sprites;
    private static final Map<Long, List<Thing>> CHUNKS = new HashMap<>();
    static int atlasW = 2048, atlasH = 512;

    /** Its pictures (deepwell/decor.json), read once. */
    static Map<String, Sprite> sprites() {
        if (sprites == null) {
            Map<String, Sprite> out = new HashMap<>();
            try (var in = Minecraft.getInstance().getResourceManager().open(TABLE)) {
                JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                atlasW = json.get("width").getAsInt();
                atlasH = json.get("height").getAsInt();
                for (var e : json.getAsJsonObject("sprites").entrySet()) {
                    JsonArray frames = e.getValue().getAsJsonArray();
                    float[][] uv = new float[frames.size()][];
                    int[][] at = new int[frames.size()][];
                    int w = 0, h = 0;
                    for (int i = 0; i < frames.size(); i++) {
                        JsonArray r = frames.get(i).getAsJsonArray();
                        int x = r.get(0).getAsInt(), y = r.get(1).getAsInt();
                        w = r.get(2).getAsInt();
                        h = r.get(3).getAsInt();
                        uv[i] = new float[]{x / (float) atlasW, y / (float) atlasH, (x + w) / (float) atlasW, (y + h) / (float) atlasH};
                        at[i] = new int[]{x, y};
                    }
                    out.put(e.getKey(), new Sprite(e.getKey(), uv, at, w, h));
                }
            } catch (Exception e) {
                // (Not there yet, as while the game is still loading: tried again the next time.)
                com.mojang.logging.LogUtils.getLogger().warn("Couldn't read {}", TABLE, e);
                return out;
            }
            sprites = out;
        }
        return sprites;
    }

    @Nullable
    static Sprite sprite(String name) {
        return sprites().get(name);
    }

    // ---------------------------------------------------------------- where things are

    static final String[] BUSHES = {"bush_blue", "bush_teal", "bush_indigo", "bush_peach", "bush_pink", "bush_lilac",
            "bush_cyan", "dome_blue"};
    static final String[] SMALL = {"coral_purple", "fan_pink", "tubes_teal", "fingers_pink", "coral_violet", "coral_orange", "coral_white",
            "tube_cyan", "anemone", "beads"};
    static final String[] ROCKS = {"rocks_blue", "rock_small", "rock_round", "rocks_pair"};
    static final String[] GROUND = {"grass_blue", "weeds_green", "kelp_green", "kelp_tall"};
    /** BLACK SPACE's sea plants (its RAFT's black reeds). */
    private static final String[] BS_WEEDS = {"bs_weed_a", "bs_weed_b", "bs_weed_c", "bs_weed_d", "bs_weed_e"};
    private static final String[] DARK = {"spire_big", "spire", "spire_small", "cone", "bs_weed_a", "bs_weed_b", "bs_weed_c", "bs_weed_d",
            "bs_weed_e"};
    /** Deeper than this (a trench's, 0..1): black hands reaching up out of its floor, now and then. */
    private static final double HANDS_DEEP = 0.62;

    static String pick(Random r, String[] from) {
        return from[r.nextInt(from.length)];
    }

    /** The things in that chunk (made once, kept while near; none while its pictures can't be read yet). */
    static List<Thing> things(int cx, int cz) {
        if (sprites().isEmpty()) {
            return List.of();
        }
        return CHUNKS.computeIfAbsent(((long) cx << 32) ^ (cz & 0xFFFFFFFFL), k -> make(cx, cz));
    }

    private static void add(List<Thing> out, Random r, String name, double x, double y, double z, float scale, float phase, Kind kind) {
        Sprite s = sprite(name);
        if (s != null && !byResident(x, z) && !byHole(x, z)) {
            // (A share of them glitched, each as much as its own: from its chunk's dice, the same for everyone.)
            float glitch = r.nextFloat() < GLITCHED ? 0.35F + r.nextFloat() * 0.65F : 0;
            out.add(new Thing(s, x, y, z, scale, phase, kind, glitch, r.nextFloat() * 360));
        }
    }

    /** Room round where the DEEPER WELL's residents stand (deepwell/DeepWellSites.homes): nothing hiding them (blocks). */
    private static final double RESIDENT_ROOM = 6.5;

    /** Room round a hole the KEYS left (blocks): nothing of the sea's standing on it, at its smoke's foot, nor hiding it. */
    private static final double HOLE_ROOM = 6.5;

    private static boolean byHole(double x, double z) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z), reach = (int) Math.ceil(HOLE_ROOM);
        int cell = DeepWellSites.HOLE_CELL;
        for (int ci = Math.floorDiv(bx - reach, cell); ci <= Math.floorDiv(bx + reach, cell); ci++) {
            for (int cj = Math.floorDiv(bz - reach, cell); cj <= Math.floorDiv(bz + reach, cell); cj++) {
                int[] at = DeepWellSites.hole(ci, cj);
                if (at != null) {
                    double dx = at[0] + 0.5 - x, dz = at[1] + 0.5 - z;
                    if (dx * dx + dz * dz < HOLE_ROOM * HOLE_ROOM) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean byResident(double x, double z) {
        for (DeepWellSites.Home home : DeepWellSites.homes()) {
            double dx = x - home.x(), dz = z - home.z();
            if (dx * dx + dz * dz < RESIDENT_ROOM * RESIDENT_ROOM) {
                return true;
            }
        }
        return false;
    }

    /**
     * Who must be seen now (an entity's id: DADDY LONGLEGS down here, his scene: DaddyScenes), or -1: nothing of
     * this sea's drawn between the camera and him meanwhile (its paintings aside).
     */
    private static int clearFor = -1;

    static void clearFor(int id) {
        clearFor = id;
    }

    /** Whether a thing (at x, z, so wide) stands between the camera and whoever must be seen (on the way to them). */
    private static boolean inTheWay(double x, double z, float w, Vec3 cam, @Nullable Vec3 seen) {
        if (seen == null) {
            return false;
        }
        double vx = seen.x - cam.x, vz = seen.z - cam.z, len2 = vx * vx + vz * vz;
        if (len2 < 1e-4) {
            return false;
        }
        double t = ((x - cam.x) * vx + (z - cam.z) * vz) / len2;
        if (t <= 0 || t >= 1.05) {
            return false;
        }
        double px = cam.x + vx * t - x, pz = cam.z + vz * t - z;
        return px * px + pz * pz < Math.pow(Math.max(1.0, w / 2 + 0.6), 2);
    }

    /** On the ground at (x, z): its top's y (a rock's, or the sand's) plus one: where feet stand. */
    private static double ground(double x, double z) {
        return DeepWellTerrain.top(Mth.floor(x), Mth.floor(z)) + 1;
    }

    private static List<Thing> make(int cx, int cz) {
        List<Thing> out = new ArrayList<>();
        Random r = new Random(cx * 341873128712L + cz * 132897987541L + 0x5EA5EAL);
        int x0 = cx * 16, z0 = cz * 16;
        boolean hub = Math.abs(x0 + 8) < DeepWellTerrain.HUB && Math.abs(z0 + 8) < DeepWellTerrain.HUB;
        int count = hub ? 2 : 5 + r.nextInt(5);
        for (int i = 0; i < count; i++) {
            double x = x0 + r.nextInt(16) + 0.5, z = z0 + r.nextInt(16) + 0.5;
            int ix = Mth.floor(x), iz = Mth.floor(z);
            double y = ground(x, z), trench = DeepWellTerrain.trench(x, z);
            float scale = 0.85F + r.nextFloat() * 0.4F, phase = r.nextFloat() * 1000;
            if (trench > HANDS_DEEP && r.nextInt(3) == 0) {
                // Black hands reaching up out of the deep floor, a few together.
                int n = 3 + r.nextInt(5);
                for (int k = 0; k < n; k++) {
                    double hx = x + r.nextGaussian() * 1.4, hz = z + r.nextGaussian() * 1.4;
                    add(out, r, "white", hx, ground(hx, hz), hz, 1.6F + r.nextFloat() * 1.2F, r.nextFloat() * 1000, Kind.HAND);
                }
            } else if (trench > 0.35) {
                add(out, r, pick(r, DARK), x, y, z, scale * (1 + r.nextFloat() * 0.5F), phase, Kind.STAND);
            } else if (!DeepWellTerrain.sand(ix, iz)) {
                add(out, r, r.nextInt(4) == 0 ? pick(r, ROCKS) : pick(r, SMALL), x, y, z, scale * 0.9F, phase, Kind.STAND);
            } else if (DeepWellTerrain.noise(x / 40.0, z / 40.0, 9) > 0.18) {
                // A kelp field: OMORI's seaweed swaying, a few together.
                for (int k = 0; k < 3; k++) {
                    double kx = x + r.nextGaussian() * 1.5, kz = z + r.nextGaussian() * 1.5;
                    add(out, r, "seaweed", kx, ground(kx, kz), kz, 1.2F + r.nextFloat() * 0.8F, r.nextFloat() * 1000, Kind.SWAY);
                }
            } else {
                int roll = r.nextInt(14);
                if (roll == 13) {
                    add(out, r, "white", x, y, z, 1.1F + r.nextFloat() * 0.6F, phase, Kind.CLAM);
                } else {
                    String name = roll < 6 ? pick(r, BUSHES) : roll < 9 ? pick(r, SMALL) : roll < 11 ? pick(r, GROUND) : pick(r, ROCKS);
                    add(out, r, name, x, y, z, scale, phase, Kind.STAND);
                }
            }
        }
        // Jellyfish drifting over it.
        if (r.nextInt(3) == 0) {
            double x = x0 + r.nextInt(16) + 0.5, z = z0 + r.nextInt(16) + 0.5;
            add(out, r, r.nextBoolean() ? "jelly" : "jelly_long", x, ground(x, z) + 5 + r.nextInt(26), z, 1.4F + r.nextFloat(), r.nextFloat() * 1000, Kind.DRIFT);
        }
        // The sites' things in this chunk.
        for (int si = Math.floorDiv(x0 - SITE / 2, SITE); si <= Math.floorDiv(x0 + 16 + SITE / 2, SITE); si++) {
            for (int sj = Math.floorDiv(z0 - SITE / 2, SITE); sj <= Math.floorDiv(z0 + 16 + SITE / 2, SITE); sj++) {
                List<Thing> site = new ArrayList<>();
                site(si, sj, site);
                for (Thing t : site) {
                    if (Mth.floor(t.x) >> 4 == cx && Mth.floor(t.z) >> 4 == cz) {
                        out.add(t);
                    }
                }
            }
        }
        return out;
    }

    /** A site's things (all of them: who calls it keeps those in its chunk; where and which: DeepWellTerrain's). */
    private static void site(int i, int j, List<Thing> out) {
        double[] at = DeepWellTerrain.siteAt(i, j);
        double cx = at[0], cz = at[1];
        Random r = new Random(i * 73856093L ^ j * 19349663L ^ 0xD33DL);
        switch (DeepWellTerrain.site(i, j)) {
            case SHIP -> {
                // (The ship itself: a painting, DeepWellSites.)
                put(out, r, "last_resort", cx + 21, cz - 26, 1.1F, Kind.STAND);
                reeds(out, r, cx - 24, cz + 6, 5, 1.8F);
                reeds(out, r, cx + 26, cz + 14, 4, 1.6F);
                put(out, r, "spire_small", cx + 28, cz + 11, 1.2F, Kind.STAND);
                put(out, r, "rock_round", DeepWell.BUBBLES_X, DeepWell.BUBBLES_Z, 1.3F, Kind.STAND);
                ring(out, r, cx, cz - 6, 30, 14, BUSHES);
                ring(out, r, cx, cz - 6, 22, 10, SMALL);
            }
            case REEF -> {
                // (Where OMORI's BRANCH CORAL stood, swing and all: BLACK SPACE's reeds now. The shark fin's hut: a painting.)
                reeds(out, r, cx, cz, 7, 2.4F);
                put(out, r, "parasol", cx + 13, cz + 3, 1, Kind.STAND);
                ring(out, r, cx, cz, 11, 10, BUSHES);
                ring(out, r, cx, cz, 17, 8, SMALL);
            }
            case FARM -> {
                // (Its barn: a painting.) Its sea cows: glitched past knowing.
                put(out, r, "board_seacow", cx + 12, cz + 4, 1, Kind.STAND);
                for (int k = 0; k < 5; k++) {
                    double a = r.nextDouble() * Math.PI * 2, d = 6 + r.nextDouble() * 9;
                    double x = cx + Math.cos(a) * d, z = cz + 6 + Math.sin(a) * d;
                    Sprite s = sprite("seacow");
                    if (s != null) {
                        out.add(new Thing(s, x, ground(x, z), z, 1.4F, r.nextFloat() * 1000, Kind.WALK, 1, 0));
                    }
                }
                ring(out, r, cx, cz, 16, 8, new String[]{"kelp_green", "kelp_tall", "grass_blue", "weeds_green"});
            }
            case ROAD -> {
                put(out, r, "taxi", cx - 4, cz, 1.2F, Kind.STAND);
                put(out, r, "taxi", cx + 9, cz + 3, 1.2F, Kind.STAND);
                for (int k = -2; k <= 2; k++) {
                    put(out, r, "lamp", cx + k * 9, cz - 7, 1.1F, Kind.STAND);
                }
                put(out, r, "stop", cx + 15, cz - 3, 1.1F, Kind.STAND);
                put(out, r, "board_jawsum", cx - 14, cz - 12, 1, Kind.STAND);
                put(out, r, "board_wanted", cx - 2, cz - 14, 1, Kind.STAND);
                put(out, r, "board_gator", cx + 10, cz - 13, 1, Kind.STAND);
            }
            case SUBMARINE -> {
                // (The submarine: a painting.)
                put(out, r, "parasol", cx + 12, cz + 6, 1, Kind.STAND);
                put(out, r, "lamp", cx - 10, cz + 5, 1.1F, Kind.STAND);
                ring(out, r, cx, cz, 18, 9, BUSHES);
            }
            case ANGLER -> {
                // (The anglerfish's mouth: a painting.) BLACK SPACE's reeds where OMORI's dead coral and apple tree were.
                reeds(out, r, cx - 15, cz + 6, 4, 1.9F);
                reeds(out, r, cx + 14, cz + 8, 4, 2.1F);
                ring(out, r, cx, cz, 16, 9, new String[]{"spire_big", "spire", "spire_small", "cone"});
            }
        }
    }

    /** A clump of BLACK SPACE's black reeds round (cx, cz), {@code n} of them about {@code scale} big. */
    private static void reeds(List<Thing> out, Random r, double cx, double cz, int n, float scale) {
        for (int k = 0; k < n; k++) {
            double a = (k + r.nextDouble() * 0.7) / n * Math.PI * 2, d = k == 0 ? 0 : 1.5 + r.nextDouble() * scale * 1.6;
            put(out, r, pick(r, BS_WEEDS), cx + Math.cos(a) * d, cz + Math.sin(a) * d, scale * (0.8F + r.nextFloat() * 0.4F), Kind.STAND);
        }
    }

    private static void put(List<Thing> out, Random r, String name, double x, double z, float scale, Kind kind) {
        put(out, r, name, x, z, scale, kind, r.nextFloat() * 1000);
    }

    private static void put(List<Thing> out, Random r, String name, double x, double z, float scale, Kind kind, float phase) {
        add(out, r, name, x, ground(x, z), z, scale, phase, kind);
    }

    /** {@code n} of those round (cx, cz), about {@code d} out. */
    private static void ring(List<Thing> out, Random r, double cx, double cz, double d, int n, String[] from) {
        for (int k = 0; k < n; k++) {
            double a = (k + r.nextDouble() * 0.6) / n * Math.PI * 2, dd = d * (0.75 + r.nextDouble() * 0.5);
            put(out, r, pick(r, from), cx + Math.cos(a) * dd, cz + Math.sin(a) * dd, 0.9F + r.nextFloat() * 0.35F, Kind.STAND, r.nextFloat() * 1000);
        }
    }

    // ---------------------------------------------------------------- drawn

    /** For tests: how many things (and paintings) were drawn last frame; how many of them glitched. */
    private static int drawnForTests, glitchedForTests;

    public static int drawnForTests() {
        return drawnForTests;
    }

    public static int glitchedForTests() {
        return glitchedForTests;
    }

    /** For tests: none of its things drawn. */
    public static boolean hiddenForTests;

    /** For tests: its things round (x, z) (as they stand, unmoved): name, kind, x, y, z, width, height (blocks), glitch. */
    public static List<String> aroundForTests(double x, double z, double reach) {
        List<String> out = new ArrayList<>();
        int r = (int) (reach / 16) + 1, cx = Mth.floor(x) >> 4, cz = Mth.floor(z) >> 4;
        for (int i = cx - r; i <= cx + r; i++) {
            for (int j = cz - r; j <= cz + r; j++) {
                for (Thing t : things(i, j)) {
                    if ((t.x - x) * (t.x - x) + (t.z - z) * (t.z - z) <= reach * reach) {
                        out.add(String.format(java.util.Locale.ROOT, "%s %s %.2f %.2f %.2f %.3f %.3f %.2f", t.sprite.name, t.kind, t.x, t.y, t.z,
                                t.sprite.w * PIXEL * t.scale, t.sprite.h * PIXEL * t.scale, t.glitch));
                    }
                }
            }
        }
        return out;
    }

    /** What is drawn see-through after the rest (DeepWellClient: after the particles): jellyfish, glitches' colours apart. */
    private record Later(Sprite sprite, float[] frame, float x, float y, float z, float w, float h, float ax, float az, int color) {
    }

    private static final List<Later> LATER = new ArrayList<>();

    /** Its things round the camera (turned to it), as the sea's fog lets them be seen; its paintings; its hands; its clams. */
    static void draw(Matrix4f pose, MultiBufferSource.BufferSource buffers, Vec3 cam, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        LATER.clear();
        if (mc.level == null || !DeepWell.isIn(mc.level) || hiddenForTests) {
            return;
        }
        float time = (mc.level.getGameTime() % 24000L + partialTick) / 20F;
        RenderType cutout = RenderType.entityCutoutNoCull(ATLAS);
        VertexConsumer out = buffers.getBuffer(cutout);
        int ccx = Mth.floor(cam.x) >> 4, ccz = Mth.floor(cam.z) >> 4, reach = (int) (SEEN / 16) + 1;
        int drawn = 0, glitched = 0;
        List<Thing> hands = new ArrayList<>(), clams = new ArrayList<>();
        net.minecraft.world.entity.Entity mustSee = clearFor < 0 ? null : mc.level.getEntity(clearFor);
        Vec3 seen = mustSee == null ? null : mustSee.position();
        for (int cx = ccx - reach; cx <= ccx + reach; cx++) {
            for (int cz = ccz - reach; cz <= ccz + reach; cz++) {
                for (Thing t : things(cx, cz)) {
                    if (seen != null && inTheWay(t.x, t.z, t.sprite.w * PIXEL * t.scale, cam, seen)) {
                        continue;
                    }
                    if (t.kind == Kind.HAND) {
                        hands.add(t);
                    } else if (t.kind == Kind.CLAM) {
                        clams.add(t);
                    } else if (draw(out, pose, t, cam, time)) {
                        drawn++;
                        glitched += t.glitch > 0 ? 1 : 0;
                    }
                }
            }
        }
        // Giant clams (3D).
        for (Thing t : clams) {
            drawn += clam(out, pose, t, cam, time) ? 1 : 0;
        }
        drawn += paintings(out, pose, cam, time);
        buffers.endBatch(cutout);
        // SOMETHING IN THE WATER's hands, reaching up out of the deep floor (its own frames, each its own moment).
        if (!hands.isEmpty()) {
            RenderType handType = RenderType.entityCutoutNoCull(HANDS);
            VertexConsumer h = buffers.getBuffer(handType);
            for (Thing t : hands) {
                if (!seen(t.x, t.y, t.z, cam)) continue;
                int frame = (int) (time * 20 / 3 + t.phase) % 8;
                float size = 32 * PIXEL * t.scale;
                float[] uv = {0, frame / 8F, 1, (frame + 1) / 8F};
                double dx = t.x - cam.x, dz = t.z - cam.z, len = Math.sqrt(dx * dx + dz * dz);
                float ax = len < 1e-4 ? 1 : (float) (-dz / len), az = len < 1e-4 ? 0 : (float) (dx / len);
                quad(h, pose, (float) dx, (float) (t.y - cam.y), (float) dz, size, size, ax, az, uv, 0xFFFFFFFF);
                drawn++;
            }
            buffers.endBatch(handType);
        }
        drawnForTests = drawn;
        glitchedForTests = glitched;
        // (Chunks far off forgotten.)
        if (CHUNKS.size() > 1200) {
            CHUNKS.keySet().removeIf(k -> Math.abs((int) (k >> 32) - ccx) > reach + 4 || Math.abs((int) (long) k - ccz) > reach + 4);
        }
    }

    /** Things of a piece of this sea elsewhere (SeaRiftClient), all of them as they are down here: how many were drawn. */
    static int drawElsewhere(Matrix4f pose, MultiBufferSource.BufferSource buffers, Vec3 cam, float time, List<Thing> things) {
        LATER.clear();
        RenderType cutout = RenderType.entityCutoutNoCull(ATLAS);
        VertexConsumer out = buffers.getBuffer(cutout);
        int drawn = 0;
        for (Thing t : things) {
            if (t.kind == Kind.CLAM) {
                drawn += clam(out, pose, t, cam, time) ? 1 : 0;
            } else if (draw(out, pose, t, cam, time)) {
                drawn++;
            }
        }
        buffers.endBatch(cutout);
        // (Before the water is drawn over them.)
        drawLater(pose, buffers);
        return drawn;
    }

    /** A giant clam, slowly opening and closing. */
    private static boolean clam(VertexConsumer out, Matrix4f pose, Thing t, Vec3 cam, float time) {
        Sprite white = sprite("white");
        if (white == null || !seen(t.x, t.y, t.z, cam)) {
            return false;
        }
        float u = (white.frames[0][0] + white.frames[0][2]) / 2, v = (white.frames[0][1] + white.frames[0][3]) / 2;
        float open = 22 + 26 * (0.5F + 0.5F * Mth.sin(time * 0.45F + t.phase));
        DeepWellClam.draw(out, pose, (float) (t.x - cam.x), (float) (t.y - cam.y), (float) (t.z - cam.z), t.yaw, t.scale, open, u, v);
        return true;
    }

    /** What is see-through (jellyfish, glitches' colours apart), drawn after the rest. */
    static void drawLater(Matrix4f pose, MultiBufferSource.BufferSource buffers) {
        if (LATER.isEmpty()) {
            return;
        }
        RenderType see = RenderType.entityTranslucent(ATLAS);
        VertexConsumer out = buffers.getBuffer(see);
        for (Later l : LATER) {
            quad(out, pose, l.x, l.y, l.z, l.w, l.h, l.ax, l.az, l.frame, l.color);
        }
        buffers.endBatch(see);
        LATER.clear();
    }

    private static boolean seen(double x, double y, double z, Vec3 cam) {
        double dx = x - cam.x, dz = z - cam.z;
        return dx * dx + dz * dz <= SEEN * SEEN && Math.abs(y - cam.y) <= SEEN;
    }

    private static boolean draw(VertexConsumer out, Matrix4f pose, Thing t, Vec3 cam, float time) {
        double x = t.x, y = t.y, z = t.z;
        Sprite s = t.sprite;
        float[] frame = s.frames[0];
        switch (t.kind) {
            case DRIFT -> {
                // Drifting about its place, bobbing, pulsing (its two frames).
                x += Math.sin(time * 0.21 + t.phase) * 2.5;
                z += Math.cos(time * 0.17 + t.phase * 1.3) * 2.5;
                y += Math.sin(time * 0.5 + t.phase) * 1.2;
                frame = s.frames[(int) (time * 2.5 + t.phase) % s.frames.length];
            }
            case SWAY -> frame = s.frames[(int) (time * 3 + t.phase) % s.frames.length];
            case WALK -> {
                // To and fro along x, facing the way it goes as seen (its left or right drawing), stepping.
                double dx = Math.sin(time * 0.12 + t.phase) * 3.5, v = Math.cos(time * 0.12 + t.phase);
                x += dx;
                Vec3 right = new Vec3(cam.z - z, 0, x - cam.x).normalize();
                String row = Math.abs(v) < 0.15 ? "seacow" : v * right.x > 0 ? "seacow_right" : "seacow_left";
                Sprite turned = sprite(row);
                if (turned != null) {
                    s = turned;
                }
                frame = s.frames[(int) (time * 5 + t.phase) % s.frames.length];
            }
            default -> {
                // (A standing thing with frames of its own: the LAST RESORT's sign flashing.)
                if (s.frames.length > 1) {
                    frame = s.frames[(int) (time * 2 + t.phase) % s.frames.length];
                }
            }
        }
        if (!seen(x, y, z, cam)) {
            return false;
        }
        double dx = x - cam.x, dz = z - cam.z;
        float w = s.w * PIXEL * t.scale, h = s.h * PIXEL * t.scale;
        // Turned to the camera, upright: its across at right angles to the way to the camera.
        double len = Math.sqrt(dx * dx + dz * dz);
        float ax = len < 1e-4 ? 1 : (float) (-dz / len), az = len < 1e-4 ? 0 : (float) (dx / len);
        float px = (float) dx, py = (float) (y - cam.y), pz = (float) dz;
        if (t.kind == Kind.DRIFT) {
            // (See-through: its glassy, fading parts as they are drawn.)
            LATER.add(new Later(s, frame, px, py, pz, w, h, ax, az, 0xFFFFFFFF));
            return true;
        }
        if (t.glitch <= 0) {
            quad(out, pose, px, py, pz, w, h, ax, az, frame, 0xFFFFFFFF);
            return true;
        }
        glitched(out, pose, t, s, frame, px, py, pz, w, h, ax, az, time);
        return true;
    }

    // ---------------------------------------------------------------- glitched

    static float h(int a, int b) {
        int x = a * 0x9E3779B1 ^ b * 0x85EBCA77;
        x ^= x >>> 15;
        x *= 0x2C1B3C6D;
        x ^= x >>> 12;
        x *= 0x297A2D39;
        x ^= x >>> 15;
        return (x >>> 8) / (float) (1 << 24);
    }

    /**
     * A glitched thing (as much as its glitch): cut in slices, some slid aside, some showing another slice's, now and then
     * all of it shaken or gone a moment, its colours apart (see-through copies, red one way, cyan the other); the sea cows
     * the most, a slice of another of their frames among theirs too.
     */
    private static void glitched(VertexConsumer out, Matrix4f pose, Thing t, Sprite s, float[] frame, float px, float py, float pz,
                                 float w, float h, float ax, float az, float time) {
        float g = t.glitch;
        int seed = (int) (t.phase * 997), moment = (int) (time * (6 + 10 * g)) + seed;
        if (h(moment, seed ^ 11) < 0.04F * g) {
            // (Gone a moment.)
            return;
        }
        if (h(moment, seed ^ 12) < 0.12F * g) {
            // Shaken.
            float jx = (h(moment, 13) - 0.5F) * 6 * PIXEL * t.scale;
            px += ax * jx;
            pz += az * jx;
            py += (h(moment, 14) - 0.5F) * 2 * PIXEL * t.scale;
        }
        int bands = 5 + (int) (g * 9);
        float v0 = frame[1], v1 = frame[3];
        for (int k = 0; k < bands; k++) {
            float fa = k / (float) bands, fb = (k + 1) / (float) bands;
            int from = k;
            float shift = 0;
            if (h(moment * 7 + k, seed) < 0.22F * g) {
                shift = (h(moment * 13 + k, seed) - 0.5F) * w * 0.35F * g;
            }
            if (h(moment * 3 + k, seed ^ 5) < 0.08F * g) {
                from = (int) (h(moment * 5 + k, seed) * bands);
            }
            float[] uv = frame;
            if (g >= 1 && s.frames.length > 1 && h(moment * 11 + k, seed ^ 9) < 0.18F) {
                // (A slice of another of its frames.)
                uv = s.frames[(int) (h(moment * 17 + k, seed) * s.frames.length) % s.frames.length];
            }
            float sv0 = uv[1] + (uv[3] - uv[1]) * (from / (float) bands), sv1 = uv[1] + (uv[3] - uv[1]) * ((from + 1) / (float) bands);
            // (Its slices from the top down: band k is from the top.)
            float top = py + h * (1 - fa), bottom = py + h * (1 - fb);
            float sx = px + ax * shift, sz = pz + az * shift;
            float hx = ax * w / 2, hz = az * w / 2;
            int color = 0xFFFFFFFF;
            if (g >= 1 && h(moment * 19 + k, seed) < 0.12F) {
                color = h(moment * 23 + k, seed) < 0.5F ? 0xFFFF9FD0 : 0xFF9FF4FF;
            }
            vertex(out, pose, sx - hx, top, sz - hz, uv[0], sv0, color);
            vertex(out, pose, sx - hx, bottom, sz - hz, uv[0], sv1, color);
            vertex(out, pose, sx + hx, bottom, sz + hz, uv[2], sv1, color);
            vertex(out, pose, sx + hx, top, sz + hz, uv[2], sv0, color);
        }
        if (h(moment, seed ^ 21) < 0.35F * g) {
            float split = 1.5F * PIXEL * t.scale * (0.5F + g);
            LATER.add(new Later(s, frame, px - ax * split, py, pz - az * split - 0.01F, w, h, ax, az, 0x80FF2B4E));
            LATER.add(new Later(s, frame, px + ax * split, py, pz + az * split + 0.01F, w, h, ax, az, 0x802BF6FF));
        }
    }

    /** A picture standing at (x, y, z) (its feet's middle, from the camera), w x h, its across (ax, az). */
    static void quad(VertexConsumer out, Matrix4f pose, float px, float py, float pz, float w, float h, float ax, float az, float[] frame, int color) {
        float hx = ax * w / 2, hz = az * w / 2;
        vertex(out, pose, px - hx, py + h, pz - hz, frame[0], frame[1], color);
        vertex(out, pose, px - hx, py, pz - hz, frame[0], frame[3], color);
        vertex(out, pose, px + hx, py, pz + hz, frame[2], frame[3], color);
        vertex(out, pose, px + hx, py + h, pz + hz, frame[2], frame[1], color);
    }

    private static void vertex(VertexConsumer out, Matrix4f pose, float x, float y, float z, float u, float v, int color) {
        out.addVertex(pose, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
    }

    // ---------------------------------------------------------------- paintings

    /**
     * The paintings round the camera (deepwell/DeepWellSites): standing still as drawn (not turned to it), with some
     * thickness (client/CutOutSprites: both faces and every pixel's edge); a share of them glitched (shaken, a slice of its
     * front slid aside, gone a moment).
     */
    private static int paintings(VertexConsumer out, Matrix4f pose, Vec3 cam, float time) {
        int drawn = 0;
        PoseStack stack = new PoseStack();
        stack.last().pose().set(pose);
        for (DeepWellSites.Painting p : DeepWellSites.paintingsNear(cam.x, cam.z)) {
            Sprite s = sprite(p.sprite());
            double reach = SEEN + DeepWellSites.width(p) / 2;
            if (s == null || (p.x() - cam.x) * (p.x() - cam.x) + (p.z() - cam.z) * (p.z() - cam.z) > reach * reach) {
                continue;
            }
            int foot = DeepWellSites.foot(p);
            int seed = (int) (p.x() * 31 + p.z() * 17);
            float g = h(seed, 77) < GLITCHED ? 0.5F + h(seed, 78) * 0.5F : 0;
            int moment = (int) (time * (6 + 10 * g)) + seed;
            if (g > 0 && h(moment, 91) < 0.03F * g) {
                // (Gone a moment.)
                drawn++;
                continue;
            }
            stack.pushPose();
            float jx = g > 0 && h(moment, 92) < 0.12F * g ? (h(moment, 93) - 0.5F) * 0.25F : 0;
            stack.translate(p.x() - cam.x + p.acrossX() * jx, foot - cam.y, p.z() - cam.z + p.acrossZ() * jx);
            stack.mulPose(Axis.YP.rotationDegrees(p.yaw()));
            stack.scale(p.scale() * PIXEL, p.scale() * PIXEL, p.scale() * PIXEL);
            CutOutSprites.draw(out, stack, ATLAS, atlasW, atlasH, s.at[0][0], s.at[0][1], s.w, s.h, p.depth(), 0xFFFFFFFF);
            if (g > 0 && h(moment, 94) < 0.3F * g) {
                // A slice of its front slid aside (both sides).
                float cut0 = h(moment, 95) * s.h, cut1 = Math.min(s.h, cut0 + 4 + h(moment, 96) * 18), shift = (h(moment, 97) - 0.5F) * 30 * g;
                float[] f = s.frames[0];
                float sv0 = f[1] + (f[3] - f[1]) * cut0 / s.h, sv1 = f[1] + (f[3] - f[1]) * cut1 / s.h;
                Matrix4f m = stack.last().pose();
                for (int side = -1; side <= 1; side += 2) {
                    float zz = side * (p.depth() / 2 + 0.3F);
                    vertex(out, m, -s.w / 2F + shift, s.h - cut0, zz, f[0], sv0, 0xFFFFFFFF);
                    vertex(out, m, -s.w / 2F + shift, s.h - cut1, zz, f[0], sv1, 0xFFFFFFFF);
                    vertex(out, m, s.w / 2F + shift, s.h - cut1, zz, f[2], sv1, 0xFFFFFFFF);
                    vertex(out, m, s.w / 2F + shift, s.h - cut0, zz, f[2], sv0, 0xFFFFFFFF);
                }
            }
            stack.popPose();
            drawn++;
        }
        return drawn;
    }

    /** The world left: nothing kept. */
    static void forget() {
        CHUNKS.clear();
        LATER.clear();
    }
}
