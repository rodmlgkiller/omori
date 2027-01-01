package com.omori.omorimod.client.glitch;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.BrightTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * The KEY at the far end of the RECITAL STAGE's hall (the user, 2026-12-31: "una llave como la de esta imagen pero recortada
 * y sin que tenga el celo tapando su diseño en forma de un sprite extruido glicheandose muy fuertemente"): the one taped to
 * the back of a picture of the album in OMORI (Faraway_AlbumPictureBack_key), cut out by tools/PictureKey.java, as thick as
 * an item in the hand is; and never whole for long. What is wrong with it changes every {@link #MOOD} ms, and how, every
 * {@link #BEAT}: torn in bands thrown aside, broken in squares hanging about, three of it at once, gone; and one time in
 * three whole, that its design be seen. Its colours come apart, parts of it are the wrong colours or noise, rows of it run
 * on sideways, bits of it come off. Had, it goes to pieces for good; and so, an error, it is seen in the POCKET too, and as
 * an item (the user, 2026-12-31: "mi intencion es que se muestre como un error asique deja el sprite realista glicheado").
 */
public final class GlitchedKey {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/blackspace/stairs/picture_key.png");
    /** How tall it is (blocks), and how thick (its pixels). */
    public static final float TALL = 1.7F;
    private static final int THICK = 13;
    private static final int MOOD = 420, BEAT = 58;
    private static final int[] WRONG = {0xFF2B4E, 0x2BF6FF, 0xFFFFFF, 0xF800F8, 0xFFFFFF};

    /** What is wrong with it for the moment, and how strong that is seen and heard. */
    private enum Mood {
        WHOLE(0.25F), TORN(0.75F), SQUARES(1), THREE(0.9F), GONE(0.6F);

        final float strength;

        Mood(float strength) {
            this.strength = strength;
        }
    }

    private static int w, h;
    private static boolean[] there;
    /** Its outline's sides: upright (column, from row, to row, right?), level (row, from column, to column, foot?). */
    private static final List<int[]> UPRIGHT = new ArrayList<>(), LEVEL = new ArrayList<>();
    /** Its pictures: as it is, its colours turned inside out, in a few wrong ones, and three of noise. */
    private static ResourceLocation[] skins;
    private static int[] palette = {0x6A6152};
    private static boolean failed;

    /** A part of it (its picture's columns and rows), so far out of its place (blocks), in one of its pictures. */
    private record Piece(int x0, int y0, int x1, int y1, float dx, float dy, float dz, int skin) {
    }

    private GlitchedKey() {
    }

    /** Which of its moods it is in (its number: another every {@link #MOOD} ms). */
    public static int mood(long now) {
        return (int) (now / MOOD % 1000003);
    }

    /** How strong what is wrong with it is just now (0 to 1). */
    public static float strength(long now) {
        return kind(mood(now)).strength;
    }

    private static Mood kind(int mood) {
        if (whole(mood)) {
            return Mood.WHOLE;
        }
        float roll = CutConsumer.hash(mood, 3);
        return roll < 0.42F ? Mood.TORN : roll < 0.7F ? Mood.SQUARES : roll < 0.88F ? Mood.THREE : Mood.GONE;
    }

    /** One of every three, which one not to be told; never two together. */
    private static boolean whole(int mood) {
        int of = mood / 3, which = (int) (CutConsumer.hash(of, 5) * 2.99F), last = (int) (CutConsumer.hash(of - 1, 5) * 2.99F);
        return mood % 3 == (which == 0 && last == 2 ? 1 : which);
    }

    /** It, floating with its middle at {@code at}, turned to whoever looks; {@code going}: had, how far gone (0: not). */
    public static void draw(PoseStack view, MultiBufferSource.BufferSource buffers, Vec3 at, Vec3 camera, long now, float going) {
        view.pushPose();
        view.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
        draw(view, buffers, (float) Mth.atan2(camera.x - at.x, camera.z - at.z) * Mth.RAD_TO_DEG, now, going);
        view.popPose();
    }

    /** It in a place of its own (the POCKET, an item held): its middle where the pose is, {@link #TALL} high, its front that way. */
    public static void draw(PoseStack view, MultiBufferSource.BufferSource buffers, float facing, long now, float going) {
        if (!load()) {
            return;
        }
        int mood = mood(now), beat = (int) (now / BEAT % 1000003);
        float in = now % MOOD / (float) MOOD;
        Mood kind = going > 0 ? Mood.SQUARES : kind(mood);
        boolean gone = kind == Mood.GONE && in < 0.4F;
        if (kind == Mood.GONE && !gone) {
            kind = Mood.TORN;
        }
        // Swaying so that it shows how thick it is; thrown round a moment as it breaks.
        float yaw = facing + 34 * Mth.sin((now % 100_000_000L) / 1300F);
        float roll = 0, wide = 1, tall = 1;
        float jump = kind == Mood.WHOLE ? 0.015F : 0.07F;
        double x = (h(beat, 7) - 0.5F) * 2 * jump, y = 0.07 * Math.sin(now / 760.0) + (h(beat, 8) - 0.5F) * jump, z = (h(beat, 9) - 0.5F) * 2 * jump;
        if (kind != Mood.WHOLE) {
            if (h(beat, 10) < 0.22F) {
                yaw += (h(beat, 11) - 0.5F) * 130;
            }
            if (h(beat, 12) < 0.16F) {
                roll = (h(beat, 13) - 0.5F) * 90;
            }
            if (h(beat, 14) < 0.1F) {
                x += (h(beat, 15) - 0.5F) * 1.8F;
                y += (h(beat, 16) - 0.5F) * 0.9F;
            }
            if (h(beat, 17) < 0.12F) {
                wide = 0.4F + 1.8F * h(beat, 18);
                tall = 1.5F - 0.5F * wide;
            }
        }
        view.pushPose();
        view.translate(x, y, z);
        view.mulPose(Axis.YP.rotationDegrees(yaw));
        view.pushPose();
        view.mulPose(Axis.ZP.rotationDegrees(roll));
        view.scale(wide, Math.max(0.35F, tall), 1);
        if (!gone && going < 0.92F) {
            List<Piece> pieces = kind == Mood.SQUARES ? squares(mood, beat, in, going) : bands(beat, kind);
            pieces(view.last().pose(), buffers, pieces);
            if (kind == Mood.THREE) {
                for (int i = 0; i < 2; i++) {
                    view.pushPose();
                    view.translate((h(beat, 60 + i) - 0.5F) * 1.7F, (h(beat, 62 + i) - 0.5F) * 0.8F, (h(beat, 64 + i) - 0.5F) * 0.8F);
                    view.mulPose(Axis.ZP.rotationDegrees((h(beat / 2, 66 + i) - 0.5F) * 120));
                    float size = 0.55F + 0.8F * h(beat, 68 + i);
                    view.scale(size, size, size);
                    pieces(view.last().pose(), buffers, bands(beat * 3 + i, Mood.TORN));
                    view.popPose();
                }
            }
            ghosts(view.last().pose(), buffers, pieces, beat, kind == Mood.WHOLE ? 0.028F : 0.03F + 0.11F * h(beat, 20), 1 - going);
            if (kind != Mood.WHOLE) {
                runs(view.last().pose(), buffers, beat, 3 + (int) (7 * h(beat, 21)), 1 + going);
            }
        }
        view.popPose();
        lines(view.last().pose(), buffers, beat, gone ? 9 : kind == Mood.WHOLE ? 1 : 5, going);
        bits(view.last().pose(), buffers, now, going);
        view.popPose();
    }

    // ---------------------------------------------------------------- how it comes apart

    /** Torn across: bands of it, some thrown aside. */
    private static List<Piece> bands(int beat, Mood kind) {
        boolean whole = kind == Mood.WHOLE;
        int n = whole ? 5 : 7 + (int) (h(beat, 30) * 10);
        List<Piece> pieces = new ArrayList<>(n);
        int from = 0;
        for (int i = 0; i < n && from < h; i++) {
            int to = i == n - 1 ? h : Math.min(h, from + Math.max(3, Math.round(h * (0.25F + 1.5F * h(beat * 7 + i, 31)) / n)));
            boolean thrown = whole ? h(beat * 7 + i, 32) < 0.16F : h(beat * 7 + i, 32) < 0.62F;
            float reach = whole ? 0.2F : h(beat * 7 + i, 33) < 0.2F ? 1.1F : 0.34F;
            float dx = thrown ? (h(beat * 7 + i, 34) - 0.5F) * 2 * reach : 0, dz = thrown && !whole ? (h(beat * 7 + i, 35) - 0.5F) * 0.3F : 0;
            pieces.add(new Piece(0, from, w, to, dx, 0, dz, whole ? 0 : skin(beat * 7 + i)));
            from = to;
        }
        return pieces;
    }

    /** Broken in squares, hanging about where they were; and, had, further and further, fewer and fewer. */
    private static List<Piece> squares(int mood, int beat, float in, float going) {
        int size = 13 + (int) (h(mood, 40) * 18);
        // (Out at once, back a little, and out again.)
        float out = going > 0 ? 0.25F + 2.4F * going : 0.12F + 0.5F * Math.abs(Mth.sin(in * 7.5F + mood));
        List<Piece> pieces = new ArrayList<>();
        for (int cy = 0, i = 0; cy < h; cy += size) {
            for (int cx = 0; cx < w; cx += size, i++) {
                int x1 = Math.min(w, cx + size), y1 = Math.min(h, cy + size);
                float left = h(i, mood + 41);
                if (left < going * 1.15F || going <= 0 && h(beat * 5 + i, 42) < 0.1F || !any(cx, cy, x1, y1)) {
                    continue;
                }
                boolean moved = going > 0 || h(i, mood + 43) < 0.6F;
                // Off from its middle, each its own way.
                float ox = (cx + size / 2F - w / 2F) / w, oy = (h / 2F - cy - size / 2F) / h;
                float dx = moved ? out * (ox * 1.1F + (h(i, mood + 44) - 0.5F) * 1.3F) : 0, dy = moved ? out * (oy * 0.8F + (h(i, mood + 45) - 0.5F)) : 0;
                float dz = moved ? out * (h(i, mood + 46) - 0.5F) * 1.5F : 0;
                if (h(beat * 5 + i, 47) < 0.14F) {
                    dx += (h(beat * 5 + i, 48) - 0.5F) * 0.7F;
                }
                pieces.add(new Piece(cx, cy, x1, y1, dx, dy, dz, skin(beat * 5 + i)));
            }
        }
        return pieces;
    }

    /** Which of its pictures a part of it is in for the moment: mostly its own. */
    private static int skin(int of) {
        float roll = h(of, 50);
        return roll < 0.72F ? 0 : roll < 0.81F ? 1 : roll < 0.91F ? 2 : 3 + (int) (h(of, 51) * 2.99F);
    }

    // ---------------------------------------------------------------- drawn

    private static void pieces(Matrix4f m, MultiBufferSource.BufferSource buffers, List<Piece> pieces) {
        for (int skin = 0; skin < skins.length; skin++) {
            RenderType type = null;
            VertexConsumer c = null;
            for (Piece piece : pieces) {
                if (piece.skin == skin) {
                    if (c == null) {
                        c = buffers.getBuffer(type = BrightTypes.bright(skins[skin]));
                    }
                    piece(c, m, piece);
                }
            }
            if (type != null) {
                buffers.endBatch(type);
            }
        }
    }

    /** A part of it, solid: its two faces, its outline's sides, and where it has been cut from the rest. */
    private static void piece(VertexConsumer c, Matrix4f m, Piece p) {
        float unit = TALL / h, front = THICK * unit / 2 + p.dz, back = -THICK * unit / 2 + p.dz;
        face(c, m, p, front, 0, 0xFFFFFFFF);
        face(c, m, p, back, 0, 0xFFFFFFFF);
        for (int[] e : UPRIGHT) {
            int from = Math.max(e[1], p.y0), to = Math.min(e[2], p.y1);
            if (from < to && e[0] >= p.x0 && e[0] < p.x1) {
                upright(c, m, p, e[0] + e[3], from, to, e[0], front, back, 0xFF9C9C9C);
            }
        }
        for (int[] e : LEVEL) {
            int from = Math.max(e[1], p.x0), to = Math.min(e[2], p.x1);
            if (from < to && e[0] >= p.y0 && e[0] < p.y1) {
                level(c, m, p, e[0] + e[3], from, to, e[0], front, back, e[3] == 0 ? 0xFFD0D0D0 : 0xFF707070);
            }
        }
        if (p.y0 > 0) {
            cutLevel(c, m, p, p.y0, p.y0, p.y0 - 1, front, back, 0xFFD0D0D0);
        }
        if (p.y1 < h) {
            cutLevel(c, m, p, p.y1, p.y1 - 1, p.y1, front, back, 0xFF707070);
        }
        if (p.x0 > 0) {
            cutUpright(c, m, p, p.x0, p.x0, p.x0 - 1, front, back);
        }
        if (p.x1 < w) {
            cutUpright(c, m, p, p.x1, p.x1 - 1, p.x1, front, back);
        }
    }

    private static void face(VertexConsumer c, Matrix4f m, Piece p, float z, float aside, int colour) {
        float unit = TALL / h, x0 = (p.x0 - w / 2F) * unit + p.dx + aside, x1 = (p.x1 - w / 2F) * unit + p.dx + aside;
        float y1 = (h / 2F - p.y0) * unit + p.dy, y0 = (h / 2F - p.y1) * unit + p.dy;
        float u0 = p.x0 / (float) w, u1 = p.x1 / (float) w, v0 = p.y0 / (float) h, v1 = p.y1 / (float) h;
        c.addVertex(m, x0, y0, z).setUv(u0, v1).setColor(colour);
        c.addVertex(m, x1, y0, z).setUv(u1, v1).setColor(colour);
        c.addVertex(m, x1, y1, z).setUv(u1, v0).setColor(colour);
        c.addVertex(m, x0, y1, z).setUv(u0, v0).setColor(colour);
    }

    /** Rows of a side at a column's edge, in the colours of the column {@code of}. */
    private static void upright(VertexConsumer c, Matrix4f m, Piece p, int column, int from, int to, int of, float front, float back, int colour) {
        float unit = TALL / h, x = (column - w / 2F) * unit + p.dx, y1 = (h / 2F - from) * unit + p.dy, y0 = (h / 2F - to) * unit + p.dy;
        float u = (of + 0.5F) / w, v0 = from / (float) h, v1 = to / (float) h;
        c.addVertex(m, x, y0, back).setUv(u, v1).setColor(colour);
        c.addVertex(m, x, y0, front).setUv(u, v1).setColor(colour);
        c.addVertex(m, x, y1, front).setUv(u, v0).setColor(colour);
        c.addVertex(m, x, y1, back).setUv(u, v0).setColor(colour);
    }

    private static void level(VertexConsumer c, Matrix4f m, Piece p, int row, int from, int to, int of, float front, float back, int colour) {
        float unit = TALL / h, y = (h / 2F - row) * unit + p.dy, x0 = (from - w / 2F) * unit + p.dx, x1 = (to - w / 2F) * unit + p.dx;
        float v = (of + 0.5F) / h, u0 = from / (float) w, u1 = to / (float) w;
        c.addVertex(m, x0, y, back).setUv(u0, v).setColor(colour);
        c.addVertex(m, x1, y, back).setUv(u1, v).setColor(colour);
        c.addVertex(m, x1, y, front).setUv(u1, v).setColor(colour);
        c.addVertex(m, x0, y, front).setUv(u0, v).setColor(colour);
    }

    /** Where it is cut across, between two of its rows: what is solid both sides of the cut. */
    private static void cutLevel(VertexConsumer c, Matrix4f m, Piece p, int row, int of, int other, float front, float back, int colour) {
        for (int x = p.x0; x < p.x1; x++) {
            int from = x;
            while (x < p.x1 && at(x, of) && at(x, other)) {
                x++;
            }
            if (x > from) {
                level(c, m, p, row, from, x, of, front, back, colour);
            }
        }
    }

    private static void cutUpright(VertexConsumer c, Matrix4f m, Piece p, int column, int of, int other, float front, float back) {
        for (int y = p.y0; y < p.y1; y++) {
            int from = y;
            while (y < p.y1 && at(of, y) && at(other, y)) {
                y++;
            }
            if (y > from) {
                upright(c, m, p, column, from, y, of, front, back, 0xFF9C9C9C);
            }
        }
    }

    /** Its colours apart: it in red to one side, in cyan to the other, laid over. */
    private static void ghosts(Matrix4f m, MultiBufferSource.BufferSource buffers, List<Piece> pieces, int beat, float apart, float seen) {
        RenderType type = BrightTypes.glow(TEXTURE);
        VertexConsumer c = buffers.getBuffer(type);
        float front = THICK * TALL / h / 2 + 0.01F;
        float more = h(beat, 22) < 0.2F ? 2.6F : 1;
        int alpha = Math.round(200 * Mth.clamp(seen, 0, 1)) << 24;
        for (Piece piece : pieces) {
            face(c, m, piece, front + piece.dz, apart * more, alpha | 0xFF1838);
            face(c, m, piece, front + piece.dz, -apart * more, alpha | 0x18E8FF);
            face(c, m, piece, -front + piece.dz, apart, alpha | 0xFF1838);
            face(c, m, piece, -front + piece.dz, -apart, alpha | 0x18E8FF);
        }
        buffers.endBatch(type);
    }

    /** A few rows of it that run on sideways from its edge, in the colours they end in. */
    private static void runs(Matrix4f m, MultiBufferSource.BufferSource buffers, int beat, int count, float far) {
        RenderType type = BrightTypes.bright(TEXTURE);
        VertexConsumer c = buffers.getBuffer(type);
        float unit = TALL / h;
        for (int i = 0; i < count; i++) {
            int of = beat * 11 + i, y0 = (int) (h(of, 70) * (h - 6)), y1 = y0 + 1 + (int) (h(of, 71) * 6);
            boolean right = h(of, 72) < 0.5F;
            int edge = -1;
            for (int k = 0; k < w && edge < 0; k++) {
                int x = right ? w - 1 - k : k;
                edge = at(x, y0) && at(x, y1 - 1) ? x : -1;
            }
            if (edge < 0) {
                continue;
            }
            float from = (edge - w / 2F) * unit, to = from + (right ? 1 : -1) * (0.12F + 0.95F * h(of, 73)) * far, z = (h(of, 74) - 0.5F) * THICK * unit;
            float u = (edge + 0.5F + (right ? -3 : 3)) / w, v0 = (y0 + 0.5F) / h, v1 = (y1 - 0.5F) / h, top = (h / 2F - y0) * unit, foot = (h / 2F - y1) * unit;
            c.addVertex(m, from, foot, z).setUv(u, v1).setColor(0xFFFFFFFF);
            c.addVertex(m, to, foot, z).setUv(u, v1).setColor(0xFFFFFFFF);
            c.addVertex(m, to, top, z).setUv(u, v0).setColor(0xFFFFFFFF);
            c.addVertex(m, from, top, z).setUv(u, v0).setColor(0xFFFFFFFF);
        }
        buffers.endBatch(type);
    }

    /** Thin bright lines across where it is; now and then a square of what Minecraft puts where a picture is missing. */
    private static void lines(Matrix4f m, MultiBufferSource.BufferSource buffers, int beat, int count, float going) {
        RenderType type = BrightTypes.plain();
        VertexConsumer c = buffers.getBuffer(type);
        for (int i = 0; i < count; i++) {
            int of = beat * 13 + i;
            float x = (h(of, 80) - 0.5F) * 1.3F, y = (h(of, 81) - 0.5F) * TALL * 1.15F, z = (h(of, 82) - 0.5F) * 0.3F;
            float half = 0.06F + 0.65F * h(of, 83) * h(of, 84), thin = 0.004F + 0.014F * h(of, 85);
            int colour = Math.round(255 * (0.55F + 0.45F * h(of, 86)) * (1 - going)) << 24 | WRONG[(int) (h(of, 87) * WRONG.length) % WRONG.length];
            quad(c, m, x - half, y - thin, x + half, y + thin, z, colour);
        }
        if (h(beat, 88) < 0.13F && going <= 0) {
            float x = (h(beat, 89) - 0.5F) * 1.2F, y = (h(beat, 90) - 0.5F) * 1.3F, half = 0.05F + 0.09F * h(beat, 91);
            for (int i = 0; i < 4; i++) {
                float x0 = x + (i % 2) * half, y0 = y + i / 2 * half;
                quad(c, m, x0, y0, x0 + half, y0 + half, 0.11F, (i % 2 ^ i / 2) == 0 ? 0xFFF800F8 : 0xFF000000);
            }
        }
        buffers.endBatch(type);
    }

    private static void quad(VertexConsumer c, Matrix4f m, float x0, float y0, float x1, float y1, float z, int colour) {
        c.addVertex(m, x0, y0, z).setColor(colour);
        c.addVertex(m, x1, y0, z).setColor(colour);
        c.addVertex(m, x1, y1, z).setColor(colour);
        c.addVertex(m, x0, y1, z).setColor(colour);
    }

    /** Little cubes of it coming off all the while, going on by jumps, out and up; all at once and far as it is had. */
    private static void bits(Matrix4f m, MultiBufferSource.BufferSource buffers, long now, float going) {
        RenderType type = BrightTypes.plain();
        VertexConsumer c = buffers.getBuffer(type);
        int count = going > 0 ? 90 : 34;
        for (int i = 0; i < count; i++) {
            float life = 650 + 900 * h(i, 100);
            long turn = (long) ((now + h(i, 101) * life) / life);
            float age = (float) ((now + h(i, 101) * life) % life / life);
            int of = (int) (turn * 37 % 100003) + i;
            if (going > 0) {
                age = going;
                of = i * 7;
            }
            if (h(of * 3 + (int) (now / 45 % 100003), 102) < 0.18F) {
                continue;
            }
            // From somewhere on it.
            float px = 0, py = 0;
            for (int tries = 0; tries < 6; tries++) {
                int sx = (int) (h(of, 103 + tries) * w), sy = (int) (h(of, 113 + tries) * h);
                px = (sx - w / 2F) * TALL / h;
                py = (h / 2F - sy) * TALL / h;
                if (at(sx, sy)) {
                    break;
                }
            }
            float far = going > 0 ? 3.2F : 0.9F, size = (0.014F + 0.03F * h(of, 123)) * (1 - age * 0.55F);
            float grid = size * 2;
            float x = px + (px * 0.8F + (h(of, 124) - 0.5F)) * far * age, y = py + (h(of, 125) - (going > 0 ? 0.45F : 0.2F)) * far * age;
            float z = (h(of, 126) - 0.5F) * (0.12F + far * 1.3F * age);
            x = Math.round(x / grid) * grid;
            y = Math.round(y / grid) * grid;
            z = Math.round(z / grid) * grid;
            int rgb = h(of, 127) < 0.3F ? WRONG[(int) (h(of, 128) * WRONG.length) % WRONG.length] : palette[(int) (h(of, 129) * palette.length) % palette.length];
            cube(c, m, x, y, z, size, rgb);
        }
        buffers.endBatch(type);
    }

    private static void cube(VertexConsumer c, Matrix4f m, float x, float y, float z, float half, int rgb) {
        float x0 = x - half, x1 = x + half, y0 = y - half, y1 = y + half, z0 = z - half, z1 = z + half;
        int side = shade(rgb, 0.72F), top = shade(rgb, 1), foot = shade(rgb, 0.5F), front = shade(rgb, 0.9F);
        corners(c, m, front, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        corners(c, m, front, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0);
        corners(c, m, side, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        corners(c, m, side, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1);
        corners(c, m, top, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
        corners(c, m, foot, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
    }

    private static void corners(VertexConsumer c, Matrix4f m, int colour, float... at) {
        for (int i = 0; i < 12; i += 3) {
            c.addVertex(m, at[i], at[i + 1], at[i + 2]).setColor(colour);
        }
    }

    private static int shade(int rgb, float k) {
        return 0xFF000000 | Math.round((rgb >> 16 & 255) * k) << 16 | Math.round((rgb >> 8 & 255) * k) << 8 | Math.round((rgb & 255) * k);
    }

    private static float h(int a, int b) {
        return CutConsumer.hash(a, b);
    }

    private static boolean at(int x, int y) {
        return x >= 0 && y >= 0 && x < w && y < h && there[y * w + x];
    }

    private static boolean any(int x0, int y0, int x1, int y1) {
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) {
                if (at(x, y)) {
                    return true;
                }
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- its picture

    /** Its picture read: what of it is there, its outline, its colours, and its wrong pictures made; once. */
    private static boolean load() {
        if (skins != null || failed) {
            return !failed;
        }
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(TEXTURE); NativeImage image = NativeImage.read(in)) {
            w = image.getWidth();
            h = image.getHeight();
            there = new boolean[w * h];
            List<Integer> colours = new ArrayList<>();
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int p = image.getPixelRGBA(x, y);
                    there[y * w + x] = p >>> 24 >= 128;
                    if (there[y * w + x] && (x + y) % 5 == 0) {
                        colours.add((p & 255) << 16 | p & 0xFF00 | p >> 16 & 255);
                    }
                }
            }
            palette = colours.stream().mapToInt(Integer::intValue).toArray();
            outline();
            skins = new ResourceLocation[]{TEXTURE, skin(image, "negative", 0), skin(image, "wrong", 1), skin(image, "noise_0", 2), skin(image, "noise_1", 3), skin(image, "noise_2", 4)};
        } catch (Exception e) {
            LogUtils.getLogger().warn("The KEY of the RECITAL STAGE's hall: its picture", e);
            failed = true;
        }
        return !failed;
    }

    private static void outline() {
        for (int side = 0; side < 2; side++) {
            int out = side == 0 ? -1 : 1;
            for (int x = 0; x < w; x++) {
                for (int y = 0; y < h; y++) {
                    int from = y;
                    while (y < h && at(x, y) && !at(x + out, y)) {
                        y++;
                    }
                    if (y > from) {
                        UPRIGHT.add(new int[]{x, from, y, side});
                    }
                }
            }
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int from = x;
                    while (x < w && at(x, y) && !at(x, y + out)) {
                        x++;
                    }
                    if (x > from) {
                        LEVEL.add(new int[]{y, from, x, side});
                    }
                }
            }
        }
    }

    /** One of its wrong pictures: 0 its colours inside out, 1 in a few of the glitch's by how light it is, 2 and on noise. */
    private static ResourceLocation skin(NativeImage from, String name, int kind) {
        NativeImage image = new NativeImage(w, h, true);
        int[] few = {0x000000, 0xF800F8, 0x2BF6FF, 0xFFFFFF};
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int p = from.getPixelRGBA(x, y), out = 0;
                if (at(x, y)) {
                    int light = ((p & 255) + (p >> 8 & 255) + (p >> 16 & 255)) / 3;
                    // (ARGB here; NativeImage's are ABGR.)
                    int rgb = switch (kind) {
                        case 0 -> 0xFFFFFF - ((p & 255) << 16 | p & 0xFF00 | p >> 16 & 255);
                        case 1 -> few[Mth.clamp((light + (((x ^ y) & 1) == 0 ? 14 : -14)) / 48, 0, 3)];
                        default -> 0x010101 * new int[]{8, 90, 200, 255}[(int) (h(x / 2 * 733 + y / 2, 200 + kind) * 3.99F)];
                    };
                    out = 0xFF000000 | (rgb & 255) << 16 | rgb & 0xFF00 | rgb >> 16 & 255;
                }
                image.setPixelRGBA(x, y, out);
            }
        }
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "hall_key/" + name);
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image));
        return id;
    }
}
