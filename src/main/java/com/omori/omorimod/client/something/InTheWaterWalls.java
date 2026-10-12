package com.omori.omorimod.client.something;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.fear.FearArena;
import com.omori.omorimod.something.SomethingMob;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import javax.annotation.Nullable;

/**
 * SOMETHING IN THE WATER in its well (SomethingMob.wrapped): its battle drawing (a row of its arms, four frames going
 * round) laid round the well's four walls under the water, over and over and on round the corners without a seam, in
 * rows, over a dark of its own; the deeper, the further on its drawing is (its three: from the water's top to the first floor, from there to the
 * second, from there to the bottom). Red as it is hurt, fading as it dies.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class InTheWaterWalls {

    /** About how tall a row of it is (blocks); how far off the wall it is drawn; how dark the dark behind it is. */
    private static final float ROW = 14, OFF_WALL = 0.03F, BEHIND = 0.85F;
    /** How much further the water's haze reaches on it. */
    private static final float HAZE = 2.2F;
    /** Plain white (made dark by its colour). */
    private static final net.minecraft.resources.ResourceLocation DARK = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
            OmoriMod.MOD_ID, "textures/whitespace/white.png");

    private InTheWaterWalls() {
    }

    /** It, wrapped round its well, if it is there. */
    @Nullable
    public static SomethingMob wrapped() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !FearArena.isIn(mc.level)) {
            return null;
        }
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof SomethingMob mob && mob.wrapped() && !mob.isRemoved()) {
                return mob;
            }
        }
        return null;
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        SomethingMob water = wrapped();
        if (water == null) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float alpha = water.deathTime > 0 ? 1 - Math.min(1, (water.deathTime + partial) / 20) : 1;
        if (alpha <= 0.01F) {
            return;
        }
        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        // (Less of the water's haze on it than on the rest: it is what one sees all round.)
        float fogEnd = com.mojang.blaze3d.systems.RenderSystem.getShaderFogEnd();
        com.mojang.blaze3d.systems.RenderSystem.setShaderFogEnd(fogEnd * HAZE);
        int overlay = LivingEntityRenderer.getOverlayCoords(water, 0), colour = (int) (alpha * 255) << 24 | 0xFFFFFF;
        // The dark behind its arms (as its battle's), over the walls all the way down, so it is all one sees of them.
        RenderType dark = RenderType.entityTranslucent(DARK);
        VertexConsumer behind = buffers.getBuffer(dark);
        int shade = (int) (alpha * BEHIND * 255) << 24 | 0x01030C;
        for (int side = 0; side < 4; side++) {
            Vec3 a = FearArena.wellWall(side, 0, OFF_WALL / 2), b = FearArena.wellWall(side, FearArena.WELL_SIDE, OFF_WALL / 2);
            vertex(behind, pose, pose.last().pose(), a, FearArena.WELL_BOTTOM + 1, 0, 1, shade, overlay);
            vertex(behind, pose, pose.last().pose(), b, FearArena.WELL_BOTTOM + 1, 1, 1, shade, overlay);
            vertex(behind, pose, pose.last().pose(), b, FearArena.WELL_TOP, 1, 0, shade, overlay);
            vertex(behind, pose, pose.last().pose(), a, FearArena.WELL_TOP, 0, 0, shade, overlay);
        }
        buffers.endBatch(dark);
        // Its three drawings, deeper and deeper.
        int[] bounds = {FearArena.WELL_TOP, FearArena.WELL_FLOORS[0] + 1, FearArena.WELL_FLOORS[1] + 1, FearArena.WELL_BOTTOM + 1};
        for (int band = 0; band < 3; band++) {
            SomethingRenderer.Sheet sheet = SomethingRenderer.WATER[band];
            float top = bounds[band], bottom = bounds[band + 1];
            int rows = Math.max(1, Math.round((top - bottom) / ROW));
            float rowHeight = (top - bottom) / rows;
            // As wide as drawn, a whole number of them round the well (so they go on round it without a seam).
            int across = Math.max(1, Math.round((float) (FearArena.WELL_ROUND / (rowHeight * sheet.cellW() / sheet.cellH()))));
            double width = FearArena.WELL_ROUND / across;
            RenderType type = RenderType.entityTranslucent(sheet.texture());
            VertexConsumer out = buffers.getBuffer(type);
            Matrix4f m = pose.last().pose();
            int frames = sheet.rows()[0];
            for (int row = 0; row < rows; row++) {
                float y0 = bottom + row * rowHeight, y1 = y0 + rowHeight;
                // (Each row its own moment of the drawing, and half a drawing on from the one under it.)
                int frame = (water.tickCount / 4 + row * 2 + band) % frames;
                float u0 = frame / (float) frames, u1 = (frame + 1) / (float) frames;
                double shift = row % 2 * width / 2;
                for (int i = 0; i < across; i++) {
                    drawn(out, pose, m, shift + i * width, shift + (i + 1) * width, y0, y1, u0, u1, colour, overlay);
                }
            }
            buffers.endBatch(type);
        }
        pose.popPose();
        com.mojang.blaze3d.systems.RenderSystem.setShaderFogEnd(fogEnd);
    }

    /** One drawing from {@code from} to {@code to} round the walls (split where it turns a corner), y0 to y1. */
    private static void drawn(VertexConsumer out, PoseStack pose, Matrix4f m, double from, double to, float y0, float y1,
                              float u0, float u1, int colour, int overlay) {
        double at = from;
        while (at < to - 1e-6) {
            int lap = (int) Math.floor(at / FearArena.WELL_ROUND);
            double inLap = at - lap * FearArena.WELL_ROUND;
            int side = Math.min(3, (int) (inLap / FearArena.WELL_SIDE));
            double sideEnd = lap * FearArena.WELL_ROUND + (side + 1) * FearArena.WELL_SIDE, end = Math.min(to, sideEnd);
            double t0 = inLap - side * FearArena.WELL_SIDE, t1 = t0 + (end - at);
            Vec3 a = FearArena.wellWall(side, t0, OFF_WALL), b = FearArena.wellWall(side, t1, OFF_WALL);
            float ua = (float) (u0 + (u1 - u0) * (at - from) / (to - from)), ub = (float) (u0 + (u1 - u0) * (end - from) / (to - from));
            vertex(out, pose, m, a, y0, ua, 1, colour, overlay);
            vertex(out, pose, m, b, y0, ub, 1, colour, overlay);
            vertex(out, pose, m, b, y1, ub, 0, colour, overlay);
            vertex(out, pose, m, a, y1, ua, 0, colour, overlay);
            at = end;
        }
    }

    private static void vertex(VertexConsumer out, PoseStack pose, Matrix4f m, Vec3 at, float y, float u, float v, int colour, int overlay) {
        // Lit as drawn, as its drawing anywhere else (SomethingRenderer).
        out.addVertex(m, (float) at.x, y, (float) at.z).setColor(colour).setUv(u, v).setOverlay(overlay).setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose.last(), 0, 1, 0);
    }
}
