package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.client.DeepWellDecor.Kind;
import com.omori.omorimod.client.DeepWellDecor.Sprite;
import com.omori.omorimod.client.DeepWellDecor.Thing;
import com.omori.omorimod.rift.SeaFloor;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * What RiftClient draws of a GLITCH RIFT of the sea (rift/SeaRift), besides what it draws of any (its curtains, its torn
 * edges): the DEEP WELL's things on its floor (DeepWellDecor: corals, anemones, rocks, kelp, a giant clam, a jellyfish over
 * them), many of them glitched, each where it is for everyone (from its seed); and, as it comes and as it goes, its water's
 * top flickering over the ground. Its water and its floor are blocks.
 */
final class SeaRiftClient {

    /** How many of its things are glitched, and how much at least. */
    private static final float GLITCHED = 0.4F, LEAST = 0.35F;

    private SeaRiftClient() {
    }

    /** Its things; null while their pictures can't be read yet. */
    static List<Thing> things(SeaFloor floor, int originX, int top, int originZ, long seed) {
        if (DeepWellDecor.sprites().isEmpty()) {
            return null;
        }
        List<Thing> out = new ArrayList<>();
        Random r = new Random(seed ^ 0x5EA);
        List<int[]> columns = new ArrayList<>();
        for (int j = 0; j < floor.h; j++) {
            for (int i = 0; i < floor.w; i++) {
                if (floor.depth(i, j) >= 2 && floor.in(i, j) >= 2) columns.add(new int[]{i, j});
            }
        }
        if (columns.isEmpty()) {
            return out;
        }
        // About one thing to every nine blocks of floor; a few of them kelp, in clumps.
        int count = Math.max(6, columns.size() / 9);
        boolean clam = false;
        for (int k = 0; k < count; k++) {
            int[] at = columns.get(r.nextInt(columns.size()));
            int i = at[0], j = at[1];
            float scale = 0.6F + r.nextFloat() * 0.45F;
            int roll = r.nextInt(12);
            if (floor.rock(i, j)) {
                add(out, r, floor, DeepWellDecor.pick(r, roll < 3 ? DeepWellDecor.ROCKS : DeepWellDecor.SMALL), i, j, originX, top, originZ, scale, Kind.STAND);
            } else if (roll < 2) {
                for (int n = 0; n < 2; n++) {
                    add(out, r, floor, "seaweed", i + r.nextInt(5) - 2, j + r.nextInt(5) - 2, originX, top, originZ, 1 + r.nextFloat(), Kind.SWAY);
                }
            } else if (roll == 3 && !clam && floor.depth(i, j) >= 4 && floor.in(i, j) >= 4) {
                clam = true;
                out.add(new Thing(DeepWellDecor.sprite("white"), originX + i + 0.5, top - floor.depth(i, j) + 1, originZ + j + 0.5,
                        0.9F + r.nextFloat() * 0.3F, r.nextFloat() * 1000, Kind.CLAM, 0, r.nextFloat() * 360));
            } else {
                add(out, r, floor, DeepWellDecor.pick(r, roll < 7 ? DeepWellDecor.BUSHES : roll < 10 ? DeepWellDecor.SMALL
                        : roll < 11 ? DeepWellDecor.GROUND : DeepWellDecor.ROCKS), i, j, originX, top, originZ, scale, Kind.STAND);
            }
        }
        // A jellyfish or two over its deep middle.
        List<int[]> deep = columns.stream().filter(c -> floor.depth(c[0], c[1]) >= 8 && floor.in(c[0], c[1]) >= 5).toList();
        for (int k = 0; k < 2 && !deep.isEmpty(); k++) {
            int[] at = deep.get(r.nextInt(deep.size()));
            Sprite s = DeepWellDecor.sprite(r.nextBoolean() ? "jelly" : "jelly_long");
            if (s != null) {
                out.add(new Thing(s, originX + at[0] + 0.5, top - floor.depth(at[0], at[1]) + 3, originZ + at[1] + 0.5, 0.8F + r.nextFloat() * 0.3F,
                        r.nextFloat() * 1000, Kind.DRIFT, 0, 0));
            }
        }
        return out;
    }

    /** One on its floor there, no taller than its water (none, if it would have to be too small). */
    private static void add(List<Thing> out, Random r, SeaFloor floor, String name, int i, int j, int originX, int top, int originZ, float scale, Kind kind) {
        Sprite s = DeepWellDecor.sprite(name);
        int depth = floor.depth(i, j);
        if (s == null || depth < 2) {
            return;
        }
        float most = (depth - 0.6F) / (s.h() * DeepWellDecor.PIXEL);
        if (most < 0.4F) {
            return;
        }
        float glitch = r.nextFloat() < GLITCHED ? LEAST + r.nextFloat() * (1 - LEAST) : 0;
        out.add(new Thing(s, originX + i + 0.5, top - depth + 1, originZ + j + 0.5, Math.min(scale, most), r.nextFloat() * 1000, kind, glitch, 0));
    }

    /** Its water's top as it comes and goes, before and after there is any: its tiles flickering over the ground, {@code how} much (0 to 1). */
    static void flicker(MultiBufferSource.BufferSource buffers, PoseStack pose, RiftClient.Rift rift, float how, long now) {
        RenderType type = RenderType.entityTranslucent(HeadspaceWater.movingTexture("90"));
        VertexConsumer c = buffers.getBuffer(type);
        Matrix4f m = pose.last().pose();
        float[] uv = HeadspaceWater.uv("90", SEA);
        float y = rift.floorY + 1.03F;
        for (int ty = 0; ty < rift.h; ty++) {
            for (int tx = 0; tx < rift.w; tx++) {
                if (!rift.owns(tx, ty) || ForestGlitchTraces.roll(rift.seed + tx * 31L + ty * 977L + now / 70) > how) continue;
                float x0 = rift.originX + 2 * tx, z0 = rift.originZ + 2 * ty;
                vertex(c, pose, m, x0, y, z0, uv[0], uv[1]);
                vertex(c, pose, m, x0, y, z0 + 2, uv[0], uv[3]);
                vertex(c, pose, m, x0 + 2, y, z0 + 2, uv[2], uv[3]);
                vertex(c, pose, m, x0 + 2, y, z0, uv[2], uv[1]);
            }
        }
        buffers.endBatch(type);
    }

    /** Which of the beach's moving tiles is its open sea (headspace/90_moving.json). */
    private static final int SEA = 3;

    private static void vertex(VertexConsumer c, PoseStack pose, Matrix4f m, float x, float y, float z, float u, float v) {
        c.addVertex(m, x, y, z).setColor(0xB0FFFFFF).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose.last(), 0, 1, 0);
    }

    /** Its things drawn (before the water over them). */
    static int draw(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera, long now, List<Thing> things) {
        return DeepWellDecor.drawElsewhere(pose.last().pose(), buffers, camera, now % 1200000L / 1000F, things);
    }
}
