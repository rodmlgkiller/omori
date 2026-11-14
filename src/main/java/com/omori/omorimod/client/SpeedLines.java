package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.omori.omorimod.OmoriMod;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import org.joml.Matrix4f;

/**
 * Going fast, as this client's player sees it (the user's: "añade trails y effectos segun la velocidad a la que corra
 * omori"; client/HappyClient says how fast: its SPRINT gathering speed, its TRICKSHOT's run, its FRENZY): thin streaks in
 * from the edges of its screen towards its middle, never the same two moments running; the faster, the more of them,
 * the longer and the brighter. Under everything else on its screen: only over the world.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class SpeedLines {

    private static final ResourceLocation LAYER_ID = OmoriSprites.rl("speed_lines");
    /** How long one lot of streaks stays (ms). */
    private static final long STEP = 55;

    /** How fast (0: none of it; 1: all of it), and what colour its streaks are. */
    private static float strength;
    private static int colour = 0xFFFFFF;
    /** For tests: how many times it has been drawn. */
    private static int drawn;

    private SpeedLines() {
    }

    /** This frame: that fast (0 to 1), its streaks that colour. */
    static void show(float fast, int rgb) {
        strength = fast;
        colour = rgb;
    }

    /** For tests: how many times its streaks have been drawn so far. */
    public static int drawnForTests() {
        return drawn;
    }

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerBelowAll(LAYER_ID, SpeedLines::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        if (strength < 0.06F || Minecraft.getInstance().options.hideGui) {
            return;
        }
        drawn++;
        graphics.flush();
        Matrix4f m = graphics.pose().last().pose();
        float w = graphics.guiWidth(), h = graphics.guiHeight(), cx = w / 2, cy = h / 2;
        java.util.Random r = new java.util.Random(Mth.murmurHash3Mixer((int) (Util.getMillis() / STEP)) * 31L);
        int count = Math.round(10 + 26 * strength);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.disableCull();
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < count; i++) {
            float turn = (i + r.nextFloat()) / count * Mth.TWO_PI, wide = 0.004F + r.nextFloat() * 0.009F;
            float ax = Mth.cos(turn - wide), ay = Mth.sin(turn - wide), bx = Mth.cos(turn + wide), by = Mth.sin(turn + wide), tx = Mth.cos(turn), ty = Mth.sin(turn);
            // (From the screen's own edge that way, not from a circle about it, which is off the screen along its top and
            // its bottom: as many of them there as down its sides. In from it: a little way going slowly, well over a
            // third of the way to its middle flat out.)
            float far = Math.min(cx / Math.max(1e-4F, Math.abs(tx)), cy / Math.max(1e-4F, Math.abs(ty))) * 1.04F;
            float near = far * (1 - (0.1F + 0.3F * r.nextFloat()) * (0.45F + 0.55F * strength));
            int argb = Math.round(255 * Mth.clamp((0.25F + 0.45F * r.nextFloat()) * (0.4F + 0.6F * strength), 0, 1)) << 24 | colour & 0xFFFFFF;
            out.addVertex(m, cx + ax * far, cy + ay * far, 0).setColor(argb);
            out.addVertex(m, cx + bx * far, cy + by * far, 0).setColor(argb);
            out.addVertex(m, cx + tx * near, cy + ty * near, 0).setColor(argb & 0xFFFFFF);
            out.addVertex(m, cx + tx * near, cy + ty * near, 0).setColor(argb & 0xFFFFFF);
        }
        BufferUploader.drawWithShader(out.buildOrThrow());
        RenderSystem.enableCull();
    }
}
