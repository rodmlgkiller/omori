package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix4f;

/**
 * Where {@link OmoriSprites} draws, in sprite pixels: the GUI, or a camera-facing billboard in the world. Things drawn
 * later are always on top of things drawn earlier.
 */
interface SpriteSink {

    /** A {@code w x h} piece of combat.png at (u, v). */
    default void sprite(int x, int y, int u, int v, int w, int h) {
        sprite(OmoriSprites.COMBAT, OmoriSprites.COMBAT_W, OmoriSprites.COMBAT_H, x, y, u, v, w, h);
    }

    /** A {@code w x h} piece of another {@code texW x texH} texture at (u, v). */
    void sprite(ResourceLocation texture, int texW, int texH, int x, int y, int u, int v, int w, int h);

    /** A solid rectangle. */
    void fill(int x0, int y0, int x1, int y1, int argb);

    /** Text with an 8-direction 1-pixel outline. */
    void outlinedText(FormattedCharSequence text, float x, float y, int color, int outlineColor);

    /** Opacity of what is drawn next (0 to 1). */
    void alpha(float alpha);

    int FULL_BRIGHT = 0xF000F0;

    static SpriteSink gui(GuiGraphics graphics) {
        return new Gui(graphics);
    }

    /**
     * A billboard: {@code pose} must already face the camera with y pointing down (like name tags), so (0, 0) is its
     * origin and x / y grow right / down in sprite pixels.
     */
    static SpriteSink world(Matrix4f pose, MultiBufferSource buffers) {
        return new World(pose, buffers);
    }

    final class Gui implements SpriteSink {
        private final GuiGraphics graphics;
        private float alpha = 1;

        private Gui(GuiGraphics graphics) {
            this.graphics = graphics;
        }

        @Override
        public void sprite(ResourceLocation texture, int texW, int texH, int x, int y, int u, int v, int w, int h) {
            RenderSystem.setShaderColor(1, 1, 1, alpha);
            graphics.blit(texture, x, y, u, v, w, h, texW, texH);
            RenderSystem.setShaderColor(1, 1, 1, 1);
        }

        @Override
        public void fill(int x0, int y0, int x1, int y1, int argb) {
            graphics.fill(x0, y0, x1, y1, withAlpha(argb, alpha));
        }

        @Override
        public void outlinedText(FormattedCharSequence text, float x, float y, int color, int outlineColor) {
            Minecraft.getInstance().font.drawInBatch8xOutline(text, x, y, withAlpha(color, alpha),
                    withAlpha(outlineColor, alpha), graphics.pose().last().pose(), graphics.bufferSource(), FULL_BRIGHT);
            graphics.flush();
        }

        @Override
        public void alpha(float alpha) {
            this.alpha = alpha;
        }
    }

    final class World implements SpriteSink {
        /** Each draw call moves this much (in sprite pixels) towards the camera, so layers never z-fight. */
        private static final float LAYER_STEP = 0.5F;
        /** A pure black pixel of combat.png (inside the portrait frame's label box), for solid fills. */
        private static final int BLACK_U = 40, BLACK_V = 765;

        private final Matrix4f pose;
        private final MultiBufferSource buffers;
        private float z = 0;
        private float alpha = 1;

        private World(Matrix4f pose, MultiBufferSource buffers) {
            this.pose = pose;
            this.buffers = buffers;
        }

        @Override
        public void sprite(ResourceLocation texture, int texW, int texH, int x, int y, int u, int v, int w, int h) {
            quad(texture, x, y, x + w, y + h, u / (float) texW, v / (float) texH, (u + w) / (float) texW, (v + h) / (float) texH,
                    0xFFFFFFFF);
        }

        @Override
        public void fill(int x0, int y0, int x1, int y1, int argb) {
            // Sample the middle of one black texel; the vertex colour does the rest (black * colour = black).
            float u = (BLACK_U + 0.5F) / OmoriSprites.COMBAT_W, v = (BLACK_V + 0.5F) / OmoriSprites.COMBAT_H;
            quad(OmoriSprites.COMBAT, x0, y0, x1, y1, u, v, u, v, argb);
        }

        @Override
        public void outlinedText(FormattedCharSequence text, float x, float y, int color, int outlineColor) {
            Font font = Minecraft.getInstance().font;
            Matrix4f layered = new Matrix4f(pose).translate(0, 0, nextLayer());
            font.drawInBatch8xOutline(text, x, y, withAlpha(color, alpha), withAlpha(outlineColor, alpha),
                    layered, buffers, FULL_BRIGHT);
        }

        @Override
        public void alpha(float alpha) {
            this.alpha = alpha;
        }

        private void quad(ResourceLocation texture, float x0, float y0, float x1, float y1, float u0, float v0, float u1,
                          float v1, int argb) {
            VertexConsumer consumer = buffers.getBuffer(RenderType.text(texture));
            float depth = nextLayer();
            int color = withAlpha(argb, alpha);
            // Same winding as font glyphs, so the billboard faces the camera.
            consumer.addVertex(pose, x0, y0, depth).setColor(color).setUv(u0, v0).setLight(FULL_BRIGHT);
            consumer.addVertex(pose, x0, y1, depth).setColor(color).setUv(u0, v1).setLight(FULL_BRIGHT);
            consumer.addVertex(pose, x1, y1, depth).setColor(color).setUv(u1, v1).setLight(FULL_BRIGHT);
            consumer.addVertex(pose, x1, y0, depth).setColor(color).setUv(u1, v0).setLight(FULL_BRIGHT);
        }

        private float nextLayer() {
            // In the billboard space (y flipped like name tags) +z points at the camera.
            z += LAYER_STEP;
            return z;
        }
    }

    private static int withAlpha(int argb, float alpha) {
        int a = Math.round(((argb >>> 24) & 0xFF) * alpha);
        return (a << 24) | (argb & 0xFFFFFF);
    }
}
