package com.omori.omorimod.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.omori.omorimod.OmoriMod;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import org.joml.Matrix4f;

import java.util.Random;

/**
 * A blow's impact frames (the user's, of FRENZY's last cut: "con efectos de impact frame ambientados en la emocion
 * manic"): for a quarter of a second as it lands, all that is on the screen in a few flat frames, one after the other, as
 * drawn animation has its hardest blows:
 * <ol>
 * <li>white;</li>
 * <li>the scene itself in MANIC's two colours and nothing else (what was dark its hot pink, what was light its yellow),
 * black lines of speed in from its edges;</li>
 * <li>black, the lines in those colours, a white slash right across it;</li>
 * <li>the scene again the other way round (a negative: what was light pink, what was dark yellow);</li>
 * <li>and out through white.</li>
 * </ol>
 * (The scene in two colours: what is on the screen multiplied by the one less the other, then the other added: no
 * shader of its own, only how its colours are put on what is there.)
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class ImpactFrame {

    private static final ResourceLocation LAYER_ID = OmoriSprites.rl("impact_frame");
    /** MANIC's (textures/emotions.png: its background's top and its foot). */
    private static final int YELLOW = 0xFFE61E, PINK = 0xD2003C;
    /** How long each of its frames stays (ms), and how many there are. */
    private static final long STEP = 45;
    private static final int FRAMES = 7;

    /** When it began (Util.getMillis; 0: none), and what its lines are made from. */
    private static long at;
    private static long seed;
    /** For tests: how many of its frames have been drawn. */
    private static int drawn;
    private static int held = -1;

    private ImpactFrame() {
    }

    /** The two colours its frames are in: its dark and its light (MANIC's own, unless a blow says otherwise). */
    private static int dark = PINK, light = YELLOW;

    /** A blow lands now (in MANIC's colours: FRENZY's last cut). */
    static void strike() {
        strike(PINK, YELLOW);
    }

    /** A blow lands now, its frames in those two colours (no part of {@code inLight} less than {@code inDark}'s: an ANGRY OMORI's TERMINATE: FURIOUS's). */
    static void strike(int inDark, int inLight) {
        dark = inDark;
        light = inLight;
        at = Util.getMillis();
        seed = at;
    }

    /** For tests: that one of its frames kept on the screen until told otherwise (-1: none; as a blow has them). */
    public static void holdForTests(int frame) {
        held = frame;
    }

    /** For tests: how many impact frames have been drawn so far. */
    public static int drawnForTests() {
        return drawn;
    }

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(LAYER_ID, ImpactFrame::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        if (at == 0 && held < 0) {
            return;
        }
        int frame = held >= 0 ? held : (int) ((Util.getMillis() - at) / STEP);
        if (frame >= FRAMES) {
            at = 0;
            return;
        }
        drawn++;
        graphics.flush();
        Matrix4f m = graphics.pose().last().pose();
        float w = graphics.guiWidth(), h = graphics.guiHeight();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        switch (frame) {
            case 0 -> cover(m, w, h, 0xFFFFFF, 1);
            case 1 -> {
                harder(m, w, h, 2);
                twoColours(m, w, h, dark, light);
                lines(m, w, h, 0x000000, 0x000000, 1, 30);
            }
            case 2 -> {
                cover(m, w, h, 0x000000, 0.94F);
                lines(m, w, h, light, dark, 1, 36);
                slash(m, w, h, 0xFFFFFF, 1);
            }
            case 3 -> {
                negative(m, w, h);
                harder(m, w, h, 2);
                twoColours(m, w, h, dark, light);
                lines(m, w, h, 0xFFFFFF, 0xFFFFFF, 0.9F, 22);
                slash(m, w, h, 0x000000, 0.9F);
            }
            case 4 -> {
                harder(m, w, h, 1);
                twoColours(m, w, h, dark, light);
                cover(m, w, h, 0xFFFFFF, 0.25F);
            }
            default -> cover(m, w, h, 0xFFFFFF, frame == 5 ? 0.4F : 0.16F);
        }
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }

    private static void quad(Matrix4f m, float w, float h, int rgb, float alpha) {
        int argb = Math.round(255 * Mth.clamp(alpha, 0, 1)) << 24 | rgb & 0xFFFFFF;
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        out.addVertex(m, 0, h, 0).setColor(argb);
        out.addVertex(m, w, h, 0).setColor(argb);
        out.addVertex(m, w, 0, 0).setColor(argb);
        out.addVertex(m, 0, 0, 0).setColor(argb);
        BufferUploader.drawWithShader(out.buildOrThrow());
    }

    /** All of the screen that colour, that much of it. */
    private static void cover(Matrix4f m, float w, float h, int rgb, float alpha) {
        RenderSystem.defaultBlendFunc();
        quad(m, w, h, rgb, alpha);
    }

    /**
     * What is on the screen made harder: each time, twice as light (what was half light or more: all light; what was dark
     * stays dark): light and dark and little between, as an impact frame is drawn.
     */
    private static void harder(Matrix4f m, float w, float h, int times) {
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.DST_COLOR, GlStateManager.DestFactor.ONE,
                GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
        for (int i = 0; i < times; i++) {
            quad(m, w, h, 0xFFFFFF, 1);
        }
    }

    /** What is on the screen turned inside out: light for dark. */
    private static void negative(Matrix4f m, float w, float h) {
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE_MINUS_DST_COLOR, GlStateManager.DestFactor.ZERO,
                GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
        quad(m, w, h, 0xFFFFFF, 1);
    }

    /** What is on the screen in two colours alone: its dark {@code dark}, its light {@code light} (no part of which is less than {@code dark}'s). */
    private static void twoColours(Matrix4f m, float w, float h, int dark, int light) {
        int between = Math.max(0, (light >> 16 & 255) - (dark >> 16 & 255)) << 16 | Math.max(0, (light >> 8 & 255) - (dark >> 8 & 255)) << 8
                | Math.max(0, (light & 255) - (dark & 255));
        // (Times the one less the other...)
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.DST_COLOR, GlStateManager.DestFactor.ZERO,
                GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
        quad(m, w, h, between, 1);
        // (...and the other added.)
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE,
                GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
        quad(m, w, h, dark, 1);
    }

    /** Lines of speed in from the screen's edges towards its middle, thin, each its own length (from the one colour to the other round it). */
    private static void lines(Matrix4f m, float w, float h, int from, int to, float alpha, int count) {
        RenderSystem.defaultBlendFunc();
        Random r = new Random(seed * 31 + count);
        float cx = w / 2, cy = h / 2, far = (float) Math.hypot(cx, cy) * 1.05F;
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < count; i++) {
            float turn = (i + r.nextFloat() * 0.8F) / count * Mth.TWO_PI, wide = 0.006F + r.nextFloat() * 0.022F, near = far * (0.22F + r.nextFloat() * 0.5F);
            float mix = 0.5F + 0.5F * Mth.sin(turn);
            int rgb = Math.round(Mth.lerp(mix, from >> 16 & 255, to >> 16 & 255)) << 16 | Math.round(Mth.lerp(mix, from >> 8 & 255, to >> 8 & 255)) << 8
                    | Math.round(Mth.lerp(mix, from & 255, to & 255));
            int argb = Math.round(255 * alpha) << 24 | rgb;
            float ax = Mth.cos(turn - wide), ay = Mth.sin(turn - wide), bx = Mth.cos(turn + wide), by = Mth.sin(turn + wide), tx = Mth.cos(turn), ty = Mth.sin(turn);
            out.addVertex(m, cx + ax * far, cy + ay * far, 0).setColor(argb);
            out.addVertex(m, cx + bx * far, cy + by * far, 0).setColor(argb);
            out.addVertex(m, cx + tx * near, cy + ty * near, 0).setColor(argb);
            out.addVertex(m, cx + tx * near, cy + ty * near, 0).setColor(argb);
        }
        RenderSystem.disableCull();
        BufferUploader.drawWithShader(out.buildOrThrow());
        RenderSystem.enableCull();
    }

    /** A slash right across the screen, through its middle: long, thin, pointed at both ends. */
    private static void slash(Matrix4f m, float w, float h, int rgb, float alpha) {
        RenderSystem.defaultBlendFunc();
        int argb = Math.round(255 * alpha) << 24 | rgb;
        float cx = w / 2, cy = h * 0.46F, along = w * 0.62F, thick = h * 0.035F, lean = -0.2F;
        float dx = Mth.cos(lean), dy = Mth.sin(lean);
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        out.addVertex(m, cx - dx * along, cy - dy * along, 0).setColor(argb);
        out.addVertex(m, cx - dy * thick, cy + dx * thick, 0).setColor(argb);
        out.addVertex(m, cx + dx * along, cy + dy * along, 0).setColor(argb);
        out.addVertex(m, cx + dy * thick, cy - dx * thick, 0).setColor(argb);
        RenderSystem.disableCull();
        BufferUploader.drawWithShader(out.buildOrThrow());
        RenderSystem.enableCull();
    }
}
