package com.omori.omorimod.client.glitch;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.MariEntity;
import com.omori.omorimod.headspace.MariPyrefly;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * "Mari?" deleted by PYREFLY FOREST (headspace/MariPyrefly), as the last of INSCRYPTION's characters are deleted: all at
 * once torn in slices sliding aside, shaking, her colours coming apart (red and cyan ghosts); the picture of her losing
 * its pixels (her skin ever coarser, 2, 4, 8, 16 pixels a square, squares of it gone wrong, now and then the missing
 * texture or SOMETHING for a moment), her squares going one after the other, more and more of her missing, squares of
 * her flying off; at the end she goes out like an old screen: flattened into a white line across, then a dot, gone.
 * Drawn by MariRenderer while she is (deletion progress 0 to 1, MariEntity.deletion).
 */
public final class MariDeletion {

    /** Her drawn (her model, or TOAST) into {@code out}, from her feet, turned as she stands. */
    @FunctionalInterface
    public interface Her {
        void draw(PoseStack pose, VertexConsumer out, int light, int overlay);
    }

    /** When she goes out like an old screen: flattening from, flat at; the line gone to a dot, the dot gone. */
    private static final float COLLAPSE = 0.72F, FLAT = 0.85F, DOT = 0.95F, OUT = 0.99F;
    /** How many of her squares fly off. */
    private static final int BITS = 90;
    /** The glitch's colours: red, cyan, white, black, magenta. */
    private static final int[] GLITCH = {0xFFFF2B4E, 0xFF2BF6FF, 0xFFFFFFFF, 0xFF000000, 0xFFF800F8};
    private static final Vector3f UP = new Vector3f(0, 1, 0);

    private static final CutConsumer CUT = new CutConsumer();
    private static final Cells CELLS = new Cells();
    private static final Map<String, ResourceLocation> PIXELATED = new HashMap<>();
    private static final Map<ResourceLocation, int[]> PALETTES = new HashMap<>();
    @Nullable
    private static ResourceLocation missing;

    private MariDeletion() {
    }

    private static float h(int a, int b) {
        return CutConsumer.hash(a, b);
    }

    private static float smooth(float x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    /** Whether, this moment of it, what is seen of her is SOMETHING (MariRenderer draws it). */
    public static boolean something(float t) {
        int tick = (int) (t * MariPyrefly.EFFECT_TICKS);
        return tick == 22 || tick == 23 || tick == 37;
    }

    /** Her name over her, glitched as it goes; none once she is going out. */
    @Nullable
    public static Component name(String name, float t) {
        if (t >= COLLAPSE) {
            return null;
        }
        return com.omori.omorimod.item.LostDataItem.glitched(name, (long) (t * 9000));
    }

    /**
     * Her, being deleted ({@code t}: 0 to 1), drawn by {@code her} ({@code texture}: what it draws with, {@code texSize}
     * pixels across), turned {@code turn} (radians round up), {@code height} blocks tall; the squares flying off her; her
     * last line of light.
     */
    public static void render(MariEntity mari, float t, float turn, float height, ResourceLocation texture, int texSize, Her her,
                              PoseStack pose, MultiBufferSource buffers, int light) {
        int seed = mari.getId() * 7919 + 13;
        int tick = (int) (t * MariPyrefly.EFFECT_TICKS), moment = tick / 2;
        float force = smooth(t / 0.08F);
        float collapse = smooth((t - COLLAPSE) / (FLAT - COLLAPSE));
        if (t < FLAT) {
            pose.pushPose();
            float jerk = (0.03F + 0.1F * t) * force;
            pose.translate((h(tick, seed + 1) - 0.5F) * 2 * jerk, (h(tick, seed + 2) - 0.5F) * jerk * 0.6F, (h(tick, seed + 3) - 0.5F) * 2 * jerk);
            pose.mulPose(Axis.YP.rotation(turn));
            // Going out like an old screen: flattened towards her middle, wider.
            float mid = height * 0.5F, squash = 1 - 0.97F * collapse, widen = 1 + 0.7F * collapse;
            pose.translate(0, mid, 0);
            pose.scale(widen, squash, widen);
            pose.translate(0, -mid, 0);
            CUT.begin(pose.last().pose());
            CUT.bands(UP, new float[0], 0, -1);
            CUT.spread(0);
            CUT.drop(0, 0);
            CUT.tears(tears(t, moment, seed, height, force));
            CUT.light(t > 0.55F ? LightTexture.FULL_BRIGHT : -1);
            int level = pixelLevel(t, moment, seed);
            boolean wrong = t > 0.1F && t < COLLAPSE && h(moment, seed + 20) < 0.09F;
            ResourceLocation skin = wrong ? missing() : level == 0 ? texture : pixelated(texture, level);
            int block = level == 0 ? 1 : 1 << level;
            float gone = t < 0.16F ? 0 : 0.8F * smooth((t - 0.16F) / (COLLAPSE - 0.16F));
            // (Whiter as she goes out.)
            int overlay = OverlayTexture.pack(OverlayTexture.u(collapse), OverlayTexture.v(false));
            float ghost = (0.03F + 0.12F * t) * force;
            for (int pass = 0; pass < 3; pass++) {
                boolean isGhost = pass > 0;
                CUT.shift(isGhost ? (pass == 1 ? ghost : -ghost) : 0, isGhost ? (h(moment, seed + 30 + pass) - 0.5F) * 0.06F : 0, 0);
                if (isGhost) {
                    CUT.tint(pass == 1 ? 1 : 0.15F, pass == 1 ? 0.15F : 1, pass == 1 ? 0.2F : 1, 0.5F * (1 - collapse * 0.5F));
                } else {
                    CUT.tint(1, 1, 1, 1);
                }
                VertexConsumer target = CUT.to(buffers.getBuffer(isGhost ? RenderType.entityTranslucent(skin) : RenderType.entityCutoutNoCull(skin)));
                VertexConsumer into = target;
                if (gone > 0) {
                    CELLS.to(target, texSize, block, gone, seed + (isGhost ? pass * 101 + moment : 0));
                    into = CELLS;
                }
                pose.pushPose();
                her.draw(pose, into, light, overlay);
                pose.popPose();
                if (gone > 0) {
                    CELLS.finish();
                }
                CUT.finish();
            }
            CUT.shift(0, 0, 0);
            CUT.tint(1, 1, 1, 1);
            CUT.light(-1);
            pose.popPose();
        }
        line(t, height, pose, buffers);
        bits(texture, t, seed, turn, height, pose, buffers);
    }

    /** Torn slices (by height, none overlapping) slid aside: more, and further, as it goes. */
    private static float[][] tears(float t, int moment, int seed, float height, float force) {
        int n = Math.min(7, 2 + (int) (h(moment, seed + 5) * (3 + 4 * t)));
        int slots = n * 2;
        float[][] out = new float[n][];
        int used = 0;
        for (int i = 0; i < slots && used < n; i++) {
            if (h(moment * 7 + i, seed + 6) < (float) (n - used) / (slots - i)) {
                float lo = height * i / slots, hi = height * (i + 0.35F + 0.65F * h(moment + i, seed + 8)) / slots;
                float reach = (0.1F + 0.42F * t) * force;
                out[used++] = new float[]{lo, hi, (h(moment + i, seed + 9) - 0.5F) * 2 * reach, (h(moment + i, seed + 10) - 0.5F) * reach * 0.4F};
            }
        }
        return Arrays.copyOf(out, used);
    }

    /** How coarse her picture is now: 0 (as it is), then 1 to 4 (squares of 2 to 16 pixels), flickering to the next. */
    private static int pixelLevel(float t, int moment, int seed) {
        float p = (t - 0.12F) / 0.14F;
        if (p < 0) {
            return t > 0.04F && h(moment, seed + 40) < 0.2F ? 1 : 0;
        }
        int level = Math.min(4, 1 + (int) p);
        float r = h(moment, seed + 41);
        if (r < 0.18F) {
            level = Math.max(1, level - 1);
        } else if (r > 0.86F) {
            level = Math.min(4, level + 1);
        }
        return level;
    }

    // ---------------------------------------------------------------- her last line of light

    /** Flattened, she is a white line across (as wide as she was flattened), shrinking to a dot, then gone. */
    private static void line(float t, float height, PoseStack pose, MultiBufferSource buffers) {
        if (t < FLAT - 0.04F || t >= OUT) {
            return;
        }
        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        Vector3f left = new Vector3f(camera.getLeftVector()).mul(1, 0, 1);
        if (left.lengthSquared() < 1.0E-4F) {
            left.set(1, 0, 0);
        }
        left.normalize();
        Vector3f up = new Vector3f(camera.getUpVector());
        float shown = smooth((t - (FLAT - 0.04F)) / 0.04F);
        float width = t < DOT ? Mth.lerp(smooth((t - FLAT) / (DOT - FLAT)), 0.85F, 0.06F) : 0.06F;
        float thick = t < DOT ? 0.035F : 0.06F * (1 - (t - DOT) / (OUT - DOT));
        float alpha = t < DOT ? shown : 1 - smooth((t - DOT) / (OUT - DOT)) * 0.5F;
        VertexConsumer c = buffers.getBuffer(RenderType.debugQuads());
        Matrix4f m = pose.last().pose();
        float y = height * 0.5F;
        // A faint glow round it, cyan, then the line.
        quad(c, m, 0, y, 0, left, up, width * 1.15F + 0.05F, thick * 3, argb(alpha * 0.35F, 0x2BF6FF));
        quad(c, m, 0, y, 0, left, up, width, thick, argb(alpha, 0xFFFFFF));
    }

    // ---------------------------------------------------------------- the squares flying off her

    /** Her squares flying off (her own colours, some the glitch's), each a while, out and up, smaller and fainter. */
    private static void bits(ResourceLocation texture, float t, int seed, float turn, float height, PoseStack pose, MultiBufferSource buffers) {
        int[] palette = palette(texture);
        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        Vector3f left = new Vector3f(camera.getLeftVector()), up = new Vector3f(camera.getUpVector());
        VertexConsumer c = buffers.getBuffer(RenderType.debugQuads());
        Matrix4f m = pose.last().pose();
        float cos = Mth.cos(turn), sin = Mth.sin(turn);
        for (int i = 0; i < BITS; i++) {
            float born = 0.05F + 0.82F * h(i, seed + 50), life = 0.1F + 0.2F * h(i, seed + 51);
            float a = (t - born) / life;
            if (a < 0 || a >= 1) {
                continue;
            }
            // Where on her it came from (her own space), and where it goes.
            float lx = (h(i, seed + 52) - 0.5F) * 0.62F, ly = height * (0.05F + 0.92F * h(i, seed + 53)), lz = (h(i, seed + 54) - 0.5F) * 0.3F;
            if (t > COLLAPSE) {
                // (Coming off her as she flattens: from her middle.)
                ly = Mth.lerp(smooth((t - COLLAPSE) / (FLAT - COLLAPSE)), ly, height * 0.5F);
            }
            float vx = (h(i, seed + 55) - 0.5F) * 1.6F, vy = 0.25F + 0.9F * h(i, seed + 56), vz = (h(i, seed + 57) - 0.5F) * 1.6F;
            float go = a * (0.6F + 0.4F * a);
            float x = lx + vx * go, y = ly + vy * go * 0.8F, z = lz + vz * go;
            // (On a grid of its own size: as pixels move.)
            float size = (0.045F + 0.07F * h(i, seed + 58)) * (1 - a * 0.6F);
            x = Math.round(x / size) * size;
            y = Math.round(y / size) * size;
            z = Math.round(z / size) * size;
            float wx = x * cos + z * sin, wz = -x * sin + z * cos;
            int colour = h(i, seed + 59) < 0.22F ? GLITCH[(int) (h(i, seed + 60) * GLITCH.length) % GLITCH.length]
                    : palette.length == 0 ? 0xFFFFFFFF : palette[(int) (h(i, seed + 61) * palette.length) % palette.length];
            float alpha = a < 0.7F ? 1 : 1 - (a - 0.7F) / 0.3F;
            // (Flickering.)
            if (h(i * 31 + (int) (t * 120), seed + 62) < 0.15F) {
                continue;
            }
            quad(c, m, wx, y, wz, left, up, size, size, argb(alpha, colour & 0xFFFFFF));
        }
    }

    private static int argb(float alpha, int rgb) {
        return (int) (Mth.clamp(alpha, 0, 1) * 255) << 24 | rgb & 0xFFFFFF;
    }

    /** A square (half sizes {@code w}, {@code hh}) at (x, y, z), turned to the camera ({@code left}, {@code up}). */
    private static void quad(VertexConsumer c, Matrix4f m, float x, float y, float z, Vector3f left, Vector3f up, float w, float hh, int argb) {
        float lx = left.x * w, ly = left.y * w, lz = left.z * w, ux = up.x * hh, uy = up.y * hh, uz = up.z * hh;
        c.addVertex(m, x - lx - ux, y - ly - uy, z - lz - uz).setColor(argb);
        c.addVertex(m, x + lx - ux, y + ly - uy, z + lz - uz).setColor(argb);
        c.addVertex(m, x + lx + ux, y + ly + uy, z + lz + uz).setColor(argb);
        c.addVertex(m, x - lx + ux, y - ly + uy, z - lz + uz).setColor(argb);
    }

    // ---------------------------------------------------------------- her picture, coarser

    /**
     * Her picture in squares of 2^level pixels (each the mean of what is seen of it; seen if most of it is), some of them
     * gone wrong (the glitch's colours): made once.
     */
    private static ResourceLocation pixelated(ResourceLocation texture, int level) {
        String key = texture + "#" + level;
        ResourceLocation done = PIXELATED.get(key);
        if (done != null) {
            return done;
        }
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID,
                "mari_deletion/" + texture.getPath().replace('/', '_').replace(".png", "") + "_" + level);
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(texture); NativeImage source = NativeImage.read(in)) {
            int w = source.getWidth(), hgt = source.getHeight(), block = 1 << level;
            NativeImage image = new NativeImage(w, hgt, true);
            Random random = new Random(level * 977L + 5);
            float wrong = new float[]{0, 0.04F, 0.08F, 0.14F, 0.22F}[Math.min(level, 4)];
            for (int by = 0; by < hgt; by += block) {
                for (int bx = 0; bx < w; bx += block) {
                    long r = 0, g = 0, b = 0;
                    int seen = 0, all = 0;
                    for (int y = by; y < Math.min(hgt, by + block); y++) {
                        for (int x = bx; x < Math.min(w, bx + block); x++) {
                            // (NativeImage's pixels are ABGR.)
                            int p = source.getPixelRGBA(x, y);
                            all++;
                            if ((p >>> 24) >= 128) {
                                seen++;
                                r += p & 255;
                                g += p >> 8 & 255;
                                b += p >> 16 & 255;
                            }
                        }
                    }
                    int out = 0;
                    if (seen * 2 >= all && seen > 0) {
                        out = 0xFF000000 | (int) (b / seen) << 16 | (int) (g / seen) << 8 | (int) (r / seen);
                        if (random.nextFloat() < wrong) {
                            int glitch = GLITCH[random.nextInt(GLITCH.length)];
                            // (ARGB to ABGR.)
                            out = 0xFF000000 | (glitch & 255) << 16 | (glitch >> 8 & 255) << 8 | glitch >> 16 & 255;
                        }
                    } else {
                        random.nextFloat();
                    }
                    for (int y = by; y < Math.min(hgt, by + block); y++) {
                        for (int x = bx; x < Math.min(w, bx + block); x++) {
                            image.setPixelRGBA(x, y, out);
                        }
                    }
                }
            }
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image));
        } catch (Exception e) {
            com.mojang.logging.LogUtils.getLogger().warn("Couldn't make {} coarser", texture, e);
            id = texture;
        }
        PIXELATED.put(key, id);
        return id;
    }

    /** The colours seen in her picture (ARGB), to colour her squares with. */
    private static int[] palette(ResourceLocation texture) {
        int[] palette = PALETTES.get(texture);
        if (palette != null) {
            return palette;
        }
        java.util.List<Integer> colours = new java.util.ArrayList<>();
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(texture); NativeImage source = NativeImage.read(in)) {
            for (int y = 0; y < source.getHeight(); y += 2) {
                for (int x = 0; x < source.getWidth(); x += 2) {
                    int p = source.getPixelRGBA(x, y);
                    if ((p >>> 24) >= 200) {
                        colours.add(0xFF000000 | (p & 255) << 16 | (p >> 8 & 255) << 8 | p >> 16 & 255);
                    }
                }
            }
        } catch (Exception e) {
            com.mojang.logging.LogUtils.getLogger().warn("Couldn't read {}", texture, e);
        }
        palette = colours.stream().mapToInt(Integer::intValue).toArray();
        PALETTES.put(texture, palette);
        return palette;
    }

    /** Minecraft's missing texture (magenta and black squares). */
    private static ResourceLocation missing() {
        if (missing == null) {
            NativeImage image = new NativeImage(64, 64, true);
            for (int y = 0; y < 64; y++) {
                for (int x = 0; x < 64; x++) {
                    image.setPixelRGBA(x, y, ((x / 4 + y / 4) & 1) == 0 ? 0xFFF800F8 : 0xFF000000);
                }
            }
            missing = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "mari_deletion/missing");
            Minecraft.getInstance().getTextureManager().register(missing, new DynamicTexture(image));
        }
        return missing;
    }

    // ---------------------------------------------------------------- her squares going

    /**
     * What she is drawn through: each quad split into her picture's squares (as many as its pixels, of the size they are
     * now), each square left out once its turn has come ({@code gone}: the share gone), by where it is in her picture
     * (the same square goes at every size).
     */
    private static final class Cells implements VertexConsumer {
        private static final int X = 0, Y = 1, Z = 2, U = 3, V = 4, R = 5, G = 6, B = 7, A = 8, NX = 9, NY = 10, NZ = 11, SIZE = 12;
        /** At most this many squares a side of a quad (the biggest faces at the finest). */
        private static final int MOST = 16;
        private VertexConsumer out;
        private int texSize, block, salt;
        private float gone;
        private final float[][] in = new float[4][SIZE];
        private final int[] overlay = new int[4], light = new int[4];
        private int count;

        void to(VertexConsumer out, int texSize, int block, float gone, int salt) {
            this.out = out;
            this.texSize = texSize;
            this.block = block;
            this.gone = gone;
            this.salt = salt;
            count = 0;
        }

        void finish() {
            if (count == 4) {
                flush();
            }
            count = 0;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            if (count == 4) {
                flush();
            }
            float[] v = in[count];
            v[X] = x;
            v[Y] = y;
            v[Z] = z;
            v[R] = v[G] = v[B] = v[A] = 255;
            overlay[count] = OverlayTexture.NO_OVERLAY;
            light[count] = LightTexture.FULL_BRIGHT;
            count++;
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            float[] v = in[count - 1];
            v[R] = r;
            v[G] = g;
            v[B] = b;
            v[A] = a;
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            in[count - 1][U] = u;
            in[count - 1][V] = v;
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            overlay[count - 1] = u & 0xFFFF | v << 16;
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            light[count - 1] = u & 0xFFFF | v << 16;
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            float[] v = in[count - 1];
            v[NX] = x;
            v[NY] = y;
            v[NZ] = z;
            return this;
        }

        private final float[] p = new float[SIZE], q = new float[SIZE], s0 = new float[SIZE], s1 = new float[SIZE];

        private void flush() {
            count = 0;
            float[] v0 = in[0], v1 = in[1], v2 = in[2], v3 = in[3];
            // Its squares along each side: its pixels that way, of the size they are now.
            float pxA = Math.max(Math.abs(v1[U] - v0[U]), Math.abs(v1[V] - v0[V])) * texSize;
            float pxB = Math.max(Math.abs(v3[U] - v0[U]), Math.abs(v3[V] - v0[V])) * texSize;
            int na = Mth.clamp(Math.round(pxA / block), 1, MOST), nb = Mth.clamp(Math.round(pxB / block), 1, MOST);
            for (int j = 0; j < nb; j++) {
                for (int i = 0; i < na; i++) {
                    // (Which square of her picture it is: the one, of 2 pixels, its middle is in; the same at every size.)
                    lerp4(v0, v1, v2, v3, (i + 0.5F) / na, (j + 0.5F) / nb, p);
                    int key = (int) Math.floor(p[U] * texSize / 2) * 131 + (int) Math.floor(p[V] * texSize / 2) * 7 + Math.round(p[NX] * 3 + p[NY] * 5 + p[NZ] * 7);
                    if (h(key, salt) < gone) {
                        continue;
                    }
                    // (Its corners as the quad's go round.)
                    emit(v0, v1, v2, v3, (float) i / na, (float) j / nb, 0);
                    emit(v0, v1, v2, v3, (float) (i + 1) / na, (float) j / nb, 1);
                    emit(v0, v1, v2, v3, (float) (i + 1) / na, (float) (j + 1) / nb, 2);
                    emit(v0, v1, v2, v3, (float) i / na, (float) (j + 1) / nb, 3);
                }
            }
        }

        /** A point of the quad (a along v0 to v1, b along v0 to v3), sent on with the corner's light and overlay. */
        private void emit(float[] v0, float[] v1, float[] v2, float[] v3, float a, float b, int corner) {
            lerp4(v0, v1, v2, v3, a, b, q);
            out.addVertex(q[X], q[Y], q[Z]).setColor((int) q[R], (int) q[G], (int) q[B], (int) q[A]).setUv(q[U], q[V]);
            out.setUv1(overlay[corner] & 0xFFFF, overlay[corner] >>> 16);
            out.setUv2(light[corner] & 0xFFFF, light[corner] >>> 16);
            out.setNormal(q[NX], q[NY], q[NZ]);
        }

        private void lerp4(float[] v0, float[] v1, float[] v2, float[] v3, float a, float b, float[] o) {
            for (int k = 0; k < SIZE; k++) {
                s0[k] = v0[k] + (v1[k] - v0[k]) * a;
                s1[k] = v3[k] + (v2[k] - v3[k]) * a;
                o[k] = s0[k] + (s1[k] - s0[k]) * b;
            }
        }
    }
}
