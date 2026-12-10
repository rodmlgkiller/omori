package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * NEIGHBOR'S ROOM's look: the room floats in OMORI's space (its parallax, Space_parallax: purple, stars, planets and
 * floating furniture) on every side, above and below; no sun, clouds or rain.
 */
public class NeighborsRoomEffects extends DimensionSpecialEffects {

    private static final ResourceLocation SPACE = OmoriSprites.rl("textures/neighbors/space.png");
    /** Half the sky box's side; the picture (1023 x 397) across each side, repeated up and down. */
    private static final float SIZE = 100, REPEAT_V = 1023 / 397F;
    /** How fast it goes by (pictures a tick: as BLACK SPACE's PLAYGROUND scrolls this same picture, OMORI's -1, on a box as big) and how far it has gone. */
    private static final float DRIFT = -1.5F / 512 * 0.25F;
    private static float drift;
    /** For tests. */
    public static float driftForTests() {
        return drift;
    }

    public NeighborsRoomEffects() {
        super(Float.NaN, false, SkyType.NONE, false, false);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 fogColor, float brightness) {
        return fogColor;
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return false;
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partialTick, Matrix4f modelViewMatrix, Camera camera,
                             Matrix4f projectionMatrix, boolean isFoggy, Runnable setupFog) {
        PoseStack pose = new PoseStack();
        pose.mulPose(modelViewMatrix);
        Matrix4f m = pose.last().pose();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, SPACE);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.depthMask(false);
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        // Going by, as OMORI's own does (its parallax scrolls sideways; the user's, 2026-12-10: "que en el vast forest el
        // cielo este animado como esta tambien en el blackspace"): round the four sides, and across the top and the bottom.
        drift = 1 + (level.getGameTime() % 1_000_000L + partialTick) * DRIFT % 1;
        float s = SIZE;
        // Four sides (seen from inside), then the top and the bottom.
        face(buffer, m, -s, -s, -s, s, -s, -s, s, s, -s, -s, s, -s);
        face(buffer, m, s, -s, -s, s, -s, s, s, s, s, s, s, -s);
        face(buffer, m, s, -s, s, -s, -s, s, -s, s, s, s, s, s);
        face(buffer, m, -s, -s, s, -s, -s, -s, -s, s, -s, -s, s, s);
        face(buffer, m, -s, s, -s, s, s, -s, s, s, s, -s, s, s);
        face(buffer, m, -s, -s, s, s, -s, s, s, -s, -s, -s, -s, -s);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        // In OMORI's fog (ForestFog): the sky behind it too, further off than anything.
        float fog = ForestFog.amount();
        if (fog > 0) {
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            BufferBuilder cover = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            float[] c = ForestFog.COLOR;
            int argb = (Math.round(fog * 255) << 24) | (Math.round(c[0] * 255) << 16) | (Math.round(c[1] * 255) << 8) | Math.round(c[2] * 255);
            float[][] corners = {{-s, -s, -s}, {s, -s, -s}, {s, s, -s}, {-s, s, -s}, {s, -s, -s}, {s, -s, s}, {s, s, s}, {s, s, -s},
                    {s, -s, s}, {-s, -s, s}, {-s, s, s}, {s, s, s}, {-s, -s, s}, {-s, -s, -s}, {-s, s, -s}, {-s, s, s},
                    {-s, s, -s}, {s, s, -s}, {s, s, s}, {-s, s, s}, {-s, -s, s}, {s, -s, s}, {s, -s, -s}, {-s, -s, -s}};
            for (float[] p : corners) cover.addVertex(m, p[0], p[1], p[2]).setColor(argb);
            BufferUploader.drawWithShader(cover.buildOrThrow());
            RenderSystem.disableBlend();
        }
        RenderSystem.depthMask(true);
        return true;
    }

    /** A side from its bottom-left corner, counter-clockwise; the picture once across, its height kept. */
    private static void face(BufferBuilder buffer, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3) {
        buffer.addVertex(m, x0, y0, z0).setUv(drift, REPEAT_V);
        buffer.addVertex(m, x1, y1, z1).setUv(drift + 1, REPEAT_V);
        buffer.addVertex(m, x2, y2, z2).setUv(drift + 1, 0);
        buffer.addVertex(m, x3, y3, z3).setUv(drift, 0);
    }

    @Override
    public boolean renderClouds(ClientLevel level, int ticks, float partialTick, PoseStack poseStack, double camX, double camY,
                                double camZ, Matrix4f modelViewMatrix, Matrix4f projectionMatrix) {
        return true;
    }

    @Override
    public boolean renderSnowAndRain(ClientLevel level, int ticks, float partialTick, LightTexture lightTexture, double camX,
                                     double camY, double camZ) {
        return true;
    }

    @Override
    public boolean tickRain(ClientLevel level, int ticks, Camera camera) {
        return true;
    }
}
