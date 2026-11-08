package com.omori.omorimod.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.deepwell.DeepWell;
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
 * sand; small corals on the rocks; kelp in fields, swaying (OMORI's seaweed's frames); dark spires and black coral trees
 * down in the trenches; jellyfish drifting over it all;</li>
 * <li>its sites, one in each big square of the sea: the sunken ship in the middle (OMORI's, as big as it draws it), with
 * the LAST RESORT's sign fallen by it, its coral with a swing, coral all round; elsewhere a reef (the coral with the swing,
 * a ring of bushes, the shark fin's hut), the SEACOW FARMS (its barn, its board, its sea cows wandering), a sunken road (taxis,
 * lamps, a stop sign, JAWSUM LOANS, WANTED, GATORNEY AT LAW), the yellow submarine, and the anglerfish's mouth among spires.</li>
 * </ul>
 * Only what is near enough to be seen through the sea's fog is drawn; nothing is walked into (the rocks are blocks).
 */
public final class DeepWellDecor {

    static final ResourceLocation ATLAS = OmoriSprites.rl("textures/deepwell/decor.png");
    private static final ResourceLocation TABLE = OmoriSprites.rl("deepwell/decor.json");
    /** Its pictures' scale: OMORI's pixels, 16 a block. */
    private static final float PIXEL = 1 / 16F;
    /** How far round the camera things are drawn (blocks: the fog's end a little over). */
    private static final double SEEN = 92;
    /** One square of the sea: one site in each (blocks). */
    private static final int SITE = DeepWellTerrain.SITE;

    private DeepWellDecor() {
    }

    /** A picture: its frames (u0, v0, u1, v1), its size (OMORI's pixels). */
    record Sprite(String name, float[][] frames, int w, int h) {
    }

    /** How a thing is: standing; drifting (a jellyfish); walking to and fro (a sea cow); swaying (kelp). */
    enum Kind {STAND, DRIFT, WALK, SWAY}

    /** A thing: its picture, where it stands (its feet's middle), how big, its own moment (its moves'), how it is. */
    record Thing(Sprite sprite, double x, double y, double z, float scale, float phase, Kind kind) {
    }

    @Nullable
    private static Map<String, Sprite> sprites;
    private static final Map<Long, List<Thing>> CHUNKS = new HashMap<>();
    private static int atlasW = 2048, atlasH = 512;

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
                    int w = 0, h = 0;
                    for (int i = 0; i < frames.size(); i++) {
                        JsonArray r = frames.get(i).getAsJsonArray();
                        int x = r.get(0).getAsInt(), y = r.get(1).getAsInt();
                        w = r.get(2).getAsInt();
                        h = r.get(3).getAsInt();
                        uv[i] = new float[]{x / (float) atlasW, y / (float) atlasH, (x + w) / (float) atlasW, (y + h) / (float) atlasH};
                    }
                    out.put(e.getKey(), new Sprite(e.getKey(), uv, w, h));
                }
            } catch (Exception e) {
                com.mojang.logging.LogUtils.getLogger().warn("Couldn't read {}", TABLE, e);
            }
            sprites = out;
        }
        return sprites;
    }

    @Nullable
    private static Sprite sprite(String name) {
        return sprites().get(name);
    }

    // ---------------------------------------------------------------- where things are

    private static final String[] BUSHES = {"bush_blue", "bush_teal", "bush_indigo", "bush_peach", "bush_pink", "bush_lilac", "tower_blue",
            "bush_cyan", "dome_blue"};
    private static final String[] SMALL = {"coral_purple", "fan_pink", "tubes_teal", "fingers_pink", "coral_violet", "coral_orange", "coral_white",
            "tube_cyan", "anemone", "beads"};
    private static final String[] ROCKS = {"rocks_blue", "rock_small", "rock_round", "rocks_pair"};
    private static final String[] GROUND = {"grass_blue", "weeds_green", "kelp_green", "kelp_tall"};
    private static final String[] DARK = {"spire_big", "spire", "spire_small", "cone", "tree_black", "tree_dead"};

    private static String pick(Random r, String[] from) {
        return from[r.nextInt(from.length)];
    }

    /** The things in that chunk (made once, kept while near). */
    static List<Thing> things(int cx, int cz) {
        return CHUNKS.computeIfAbsent(((long) cx << 32) ^ (cz & 0xFFFFFFFFL), k -> make(cx, cz));
    }

    private static void add(List<Thing> out, String name, double x, double y, double z, float scale, float phase, Kind kind) {
        Sprite s = sprite(name);
        if (s != null) {
            out.add(new Thing(s, x, y, z, scale, phase, kind));
        }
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
            if (trench > 0.35) {
                add(out, pick(r, DARK), x, y, z, scale, phase, Kind.STAND);
            } else if (!DeepWellTerrain.sand(ix, iz)) {
                add(out, r.nextInt(4) == 0 ? pick(r, ROCKS) : pick(r, SMALL), x, y, z, scale * 0.9F, phase, Kind.STAND);
            } else if (DeepWellTerrain.noise(x / 40.0, z / 40.0, 9) > 0.18) {
                // A kelp field: OMORI's seaweed swaying, a few together.
                for (int k = 0; k < 3; k++) {
                    double kx = x + r.nextGaussian() * 1.5, kz = z + r.nextGaussian() * 1.5;
                    add(out, "seaweed", kx, ground(kx, kz), kz, 1.2F + r.nextFloat() * 0.8F, r.nextFloat() * 1000, Kind.SWAY);
                }
            } else {
                int roll = r.nextInt(10);
                String name = roll < 4 ? pick(r, BUSHES) : roll < 6 ? pick(r, SMALL) : roll < 8 ? pick(r, GROUND) : roll < 9 ? pick(r, ROCKS) : "clam";
                add(out, name, x, y, z, scale, phase, Kind.STAND);
            }
        }
        // Jellyfish drifting over it.
        if (r.nextInt(3) == 0) {
            double x = x0 + r.nextInt(16) + 0.5, z = z0 + r.nextInt(16) + 0.5;
            add(out, r.nextBoolean() ? "jelly" : "jelly_long", x, ground(x, z) + 5 + r.nextInt(26), z, 1.4F + r.nextFloat(), r.nextFloat() * 1000, Kind.DRIFT);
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
                put(out, "ship", cx, cz - 16, 0.8F, Kind.STAND);
                put(out, "last_resort", cx + 21, cz - 26, 1.1F, Kind.STAND);
                put(out, "coral_swing", cx - 24, cz + 6, 1.0F, Kind.STAND);
                put(out, "tree_black", cx + 26, cz + 14, 0.9F, Kind.STAND);
                put(out, "rock_round", DeepWell.BUBBLES_X, DeepWell.BUBBLES_Z, 1.3F, Kind.STAND);
                ring(out, r, cx, cz - 6, 30, 14, BUSHES);
                ring(out, r, cx, cz - 6, 22, 10, SMALL);
            }
            case REEF -> {
                put(out, "coral_swing", cx, cz, 1.1F, Kind.STAND);
                put(out, "fin_hut", cx + 10, cz + 7, 1, Kind.STAND);
                put(out, "parasol", cx + 13, cz + 3, 1, Kind.STAND);
                ring(out, r, cx, cz, 11, 10, BUSHES);
                ring(out, r, cx, cz, 17, 8, SMALL);
            }
            case FARM -> {
                put(out, "barn", cx, cz - 4, 1, Kind.STAND);
                put(out, "board_seacow", cx + 12, cz + 4, 1, Kind.STAND);
                for (int k = 0; k < 5; k++) {
                    double a = r.nextDouble() * Math.PI * 2, d = 6 + r.nextDouble() * 9;
                    put(out, "seacow", cx + Math.cos(a) * d, cz + 6 + Math.sin(a) * d, 1.4F, Kind.WALK, r.nextFloat() * 1000);
                }
                ring(out, r, cx, cz, 16, 8, new String[]{"kelp_green", "kelp_tall", "grass_blue", "weeds_green"});
            }
            case ROAD -> {
                put(out, "taxi", cx - 4, cz, 1.2F, Kind.STAND);
                put(out, "taxi", cx + 9, cz + 3, 1.2F, Kind.STAND);
                for (int k = -2; k <= 2; k++) {
                    put(out, "lamp", cx + k * 9, cz - 7, 1.1F, Kind.STAND);
                }
                put(out, "stop", cx + 15, cz - 3, 1.1F, Kind.STAND);
                put(out, "board_jawsum", cx - 14, cz - 12, 1, Kind.STAND);
                put(out, "board_wanted", cx - 2, cz - 14, 1, Kind.STAND);
                put(out, "board_gator", cx + 10, cz - 13, 1, Kind.STAND);
            }
            case SUBMARINE -> {
                put(out, "submarine", cx, cz, 1, Kind.STAND);
                put(out, "parasol", cx + 12, cz + 6, 1, Kind.STAND);
                put(out, "lamp", cx - 10, cz + 5, 1.1F, Kind.STAND);
                ring(out, r, cx, cz, 18, 9, BUSHES);
            }
            case ANGLER -> {
                put(out, "angler", cx, cz, 1.1F, Kind.STAND);
                put(out, "tree_black", cx - 15, cz + 6, 1, Kind.STAND);
                put(out, "tree_dead", cx + 14, cz + 8, 1.3F, Kind.STAND);
                ring(out, r, cx, cz, 16, 9, new String[]{"spire_big", "spire", "spire_small", "cone"});
            }
        }
    }

    private static void put(List<Thing> out, String name, double x, double z, float scale, Kind kind) {
        put(out, name, x, z, scale, kind, 0);
    }

    private static void put(List<Thing> out, String name, double x, double z, float scale, Kind kind, float phase) {
        add(out, name, x, ground(x, z), z, scale, phase, kind);
    }

    /** {@code n} of those round (cx, cz), about {@code d} out. */
    private static void ring(List<Thing> out, Random r, double cx, double cz, double d, int n, String[] from) {
        for (int k = 0; k < n; k++) {
            double a = (k + r.nextDouble() * 0.6) / n * Math.PI * 2, dd = d * (0.75 + r.nextDouble() * 0.5);
            put(out, pick(r, from), cx + Math.cos(a) * dd, cz + Math.sin(a) * dd, 0.9F + r.nextFloat() * 0.35F, Kind.STAND, r.nextFloat() * 1000);
        }
    }

    // ---------------------------------------------------------------- drawn

    /** For tests: how many things were drawn last frame. */
    private static int drawnForTests;

    public static int drawnForTests() {
        return drawnForTests;
    }

    /** For tests: none of its things drawn. */
    public static boolean hiddenForTests;

    /** For tests: its things round (x, z) (as they stand, unmoved): name, kind, x, y, z, width, height (blocks). */
    public static List<String> aroundForTests(double x, double z, double reach) {
        List<String> out = new ArrayList<>();
        int r = (int) (reach / 16) + 1, cx = Mth.floor(x) >> 4, cz = Mth.floor(z) >> 4;
        for (int i = cx - r; i <= cx + r; i++) {
            for (int j = cz - r; j <= cz + r; j++) {
                for (Thing t : things(i, j)) {
                    if ((t.x - x) * (t.x - x) + (t.z - z) * (t.z - z) <= reach * reach) {
                        out.add(String.format(java.util.Locale.ROOT, "%s %s %.2f %.2f %.2f %.3f %.3f", t.sprite.name, t.kind, t.x, t.y, t.z,
                                t.sprite.w * PIXEL * t.scale, t.sprite.h * PIXEL * t.scale));
                    }
                }
            }
        }
        return out;
    }

    /** Its things round the camera (turned to it), as the sea's fog lets them be seen. */
    static void draw(Matrix4f pose, MultiBufferSource.BufferSource buffers, Vec3 cam, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !DeepWell.isIn(mc.level) || hiddenForTests) {
            return;
        }
        float time = (mc.level.getGameTime() % 24000L + partialTick) / 20F;
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(ATLAS));
        int ccx = Mth.floor(cam.x) >> 4, ccz = Mth.floor(cam.z) >> 4, reach = (int) (SEEN / 16) + 1;
        int drawn = 0;
        for (int cx = ccx - reach; cx <= ccx + reach; cx++) {
            for (int cz = ccz - reach; cz <= ccz + reach; cz++) {
                for (Thing t : things(cx, cz)) {
                    drawn += draw(out, pose, t, cam, time) ? 1 : 0;
                }
            }
        }
        buffers.endBatch(RenderType.entityCutoutNoCull(ATLAS));
        drawnForTests = drawn;
        // (Chunks far off forgotten.)
        if (CHUNKS.size() > 1200) {
            CHUNKS.keySet().removeIf(k -> Math.abs((int) (k >> 32) - ccx) > reach + 4 || Math.abs((int) (long) k - ccz) > reach + 4);
        }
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
        double dx = x - cam.x, dz = z - cam.z;
        if (dx * dx + dz * dz > SEEN * SEEN || Math.abs(y - cam.y) > SEEN) {
            return false;
        }
        float w = s.w * PIXEL * t.scale, h = s.h * PIXEL * t.scale;
        // Turned to the camera, upright: its across at right angles to the way to the camera.
        double len = Math.sqrt(dx * dx + dz * dz);
        float ax = len < 1e-4 ? 1 : (float) (-dz / len), az = len < 1e-4 ? 0 : (float) (dx / len);
        float px = (float) dx, py = (float) (y - cam.y), pz = (float) dz;
        float hx = ax * w / 2, hz = az * w / 2;
        vertex(out, pose, px - hx, py + h, pz - hz, frame[0], frame[1]);
        vertex(out, pose, px - hx, py, pz - hz, frame[0], frame[3]);
        vertex(out, pose, px + hx, py, pz + hz, frame[2], frame[3]);
        vertex(out, pose, px + hx, py + h, pz + hz, frame[2], frame[1]);
        return true;
    }

    private static void vertex(VertexConsumer out, Matrix4f pose, float x, float y, float z, float u, float v) {
        out.addVertex(pose, x, y, z).setColor(255, 255, 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
    }

    /** The world left: nothing kept. */
    static void forget() {
        CHUNKS.clear();
    }
}
