package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import net.minecraft.client.Minecraft;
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
    /** Half the fog cover's side. */
    private static final float SIZE = 100;
    /** The picture's width (pixels); how fast it goes by (pictures a tick: as BLACK SPACE's PLAYGROUND scrolls this same picture, OMORI's -1: half a pixel a frame) and how far it has gone. */
    private static final float WIDTH = 1023, DRIFT = -1.5F / WIDTH;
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
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.depthMask(false);
        // Going by, as OMORI's own does (its parallax scrolls sideways; the user's, 2026-12-10: "que en el vast forest el
        // cielo este animado como esta tambien en el blackspace"), on one face before the camera (client/SkyBox.face).
        drift = 1 + (level.getGameTime() % 1_000_000L + partialTick) * DRIFT % 1;
        float s = SIZE;
        SkyBox.face(pose, Minecraft.getInstance().renderBuffers().bufferSource(), SPACE, camera, projectionMatrix, drift * WIDTH, 0);
        // Greyed where the trees dry up on the way to BASIL's house (DrySky): the same sky, star for star.
        float dry = DrySky.amount(partialTick);
        if (dry > 0.002F) {
            SkyBox.face(pose, Minecraft.getInstance().renderBuffers().bufferSource(), DrySky.SPACE, camera, projectionMatrix, drift * WIDTH, 0, dry);
        }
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
