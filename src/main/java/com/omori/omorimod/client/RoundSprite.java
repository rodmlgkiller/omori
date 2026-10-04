package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * A picture drawn as a soft-edged oval instead of a rectangle: fully shown in the middle, fading out towards its edges,
 * so full-frame pictures (RED HANDS, the fears) don't end in hard square borders when seen over an entity. The oval can
 * open from its centre ({@code reveal} 0 to 1) so the picture appears in a circle rather than all at once.
 * Drawn with quads (RenderType.text): the triangles are quads with a repeated corner.
 */
final class RoundSprite {

    private static final int SEGMENTS = 48;
    /** Share of the oval's radius that is fully shown; beyond it, it fades out to the edge. */
    private static final float SOLID = 0.55F;
    /** How long a picture takes to open from its centre (and to close back at its end), in ms. */
    static final long REVEAL_MS = 250;

    private RoundSprite() {
    }

    /** How far open the oval is {@code elapsed} ms into an animation of {@code duration} ms: eased in and out. */
    static float reveal(long elapsed, long duration) {
        float open = Math.min(1, Math.min((float) elapsed / REVEAL_MS, (float) (duration - elapsed) / REVEAL_MS));
        open = Mth.clamp(open, 0, 1);
        return open * open * (3 - 2 * open);
    }

    /**
     * Draws the picture region (u 0..1, {@code v0}..{@code v1}) over the rectangle {@code x0}..{@code x1},
     * {@code bottom}..{@code top}, as an oval inscribed in it, centred on the rectangle.
     *
     * @param alpha  overall opacity, 0..1
     */
    static void draw(VertexConsumer consumer, Matrix4f matrix, float x0, float x1, float bottom, float top, float v0,
                     float v1, float alpha, float reveal, int light) {
        if (reveal <= 0 || alpha <= 0) {
            return;
        }
        float cx = (x0 + x1) / 2, cy = (bottom + top) / 2, rx = (x1 - x0) / 2, ry = (top - bottom) / 2;
        float cv = (v0 + v1) / 2, rv = (v1 - v0) / 2;
        float solid = SOLID * reveal, edge = reveal;
        int opaque = color(alpha), clear = color(0);
        for (int i = 0; i < SEGMENTS; i++) {
            float a0 = Mth.TWO_PI * i / SEGMENTS, a1 = Mth.TWO_PI * (i + 1) / SEGMENTS;
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0), c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            // Inner part: a triangle from the centre, fully shown.
            vertex(consumer, matrix, cx, cy, rx, ry, cv, rv, 0, 0, 0, opaque, light);
            vertex(consumer, matrix, cx, cy, rx, ry, cv, rv, c0, s0, solid, opaque, light);
            vertex(consumer, matrix, cx, cy, rx, ry, cv, rv, c1, s1, solid, opaque, light);
            vertex(consumer, matrix, cx, cy, rx, ry, cv, rv, c1, s1, solid, opaque, light);
            // Outer ring: fading out to the edge.
            vertex(consumer, matrix, cx, cy, rx, ry, cv, rv, c0, s0, solid, opaque, light);
            vertex(consumer, matrix, cx, cy, rx, ry, cv, rv, c0, s0, edge, clear, light);
            vertex(consumer, matrix, cx, cy, rx, ry, cv, rv, c1, s1, edge, clear, light);
            vertex(consumer, matrix, cx, cy, rx, ry, cv, rv, c1, s1, solid, opaque, light);
        }
    }

    private static int color(float alpha) {
        return (Math.round(Mth.clamp(alpha, 0, 1) * 255) << 24) | 0xFFFFFF;
    }

    /** A point at {@code radius} (0..1 of the oval) in the direction ({@code cos}, {@code sin}); v grows downwards. */
    private static void vertex(VertexConsumer consumer, Matrix4f matrix, float cx, float cy, float rx, float ry, float cv,
                               float rv, float cos, float sin, float radius, int color, int light) {
        consumer.addVertex(matrix, cx + cos * radius * rx, cy + sin * radius * ry, 0)
                .setColor(color)
                .setUv(0.5F + cos * radius * 0.5F, cv - sin * radius * rv)
                .setLight(light);
    }
}
