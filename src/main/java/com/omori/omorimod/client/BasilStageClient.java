package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.BasilStage;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.network.BasilStagePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * BASIL's house, its cave and the way there as the story has them (headspace/BasilStage): their parts drawn again when
 * that changes, and the black hands out of the cave's red water at its last (OMORI's map 358): those of the fear of
 * drowning (FearHands' cord and hand, swaying as they do there), standing where OMORI has its own.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class BasilStageClient {

    /** Where each comes out of the water (pixels of map 97, 32 a tile) and which of OMORI's three it is (tools/church/BasilStages.hands). */
    public static final int[][] HANDS = {{304, 220, 2}, {464, 220, 1}, {498, 250, 0}, {240, 284, 0}, {208, 316, 1}, {560, 316, 2}, {208, 412, 2},
            {560, 412, 1}, {271, 443, 0}, {496, 476, 0}, {304, 508, 2}, {464, 508, 1}};
    /**
     * The hands of each of OMORI's three pictures (one, three, two of them together): where each stands off its place, how
     * tall over the water, its hand and all (blocks; OMORI's are a tile: 2).
     */
    private static final float[][][] GROUPS = {{{0, 0, 2.1F}}, {{-0.5F, 0.15F, 1.7F}, {0, -0.3F, 2.4F}, {0.5F, 0.2F, 2}}, {{-0.4F, 0.2F, 1.75F}, {0.4F, -0.1F, 2.25F}}};
    /** How far up and down they go, how long it takes them (ticks). */
    private static final float RISE = 0.12F, RISE_TICKS = 70;

    static {
        BasilStagePayload.clientHandler = payload -> {
            if (payload.stage() == BasilStage.seen()) {
                return;
            }
            BasilStage.see(payload.stage());
            Minecraft mc = Minecraft.getInstance();
            for (int id : new int[]{BasilStage.PATH, BasilStage.CAVE, BasilStage.HOUSE}) {
                HeadspaceAnchorRenderer.forgetMap(id);
            }
            if (mc.player != null && Headspace.isIn(mc.player.level())) {
                int id = Headspace.mapAt(mc.player.getX(), mc.player.getY(), mc.player.getZ());
                if (id == BasilStage.PATH || id == BasilStage.CAVE || id == BasilStage.HOUSE) {
                    // (Changed before its eyes: out of the dark, as if come in again.)
                    HeadspaceClient.fadeIn();
                }
            }
        };
    }

    private BasilStageClient() {
    }

    /** (Loads the class, so the payload's handler is set.) */
    public static void init0() {
    }

    /** Whether the black hands are out of the cave's water now, for whoever is there to see them. */
    public static boolean handsOut() {
        Minecraft mc = Minecraft.getInstance();
        if (BasilStage.seen() < 2 || mc.level == null || mc.level.dimension() != Headspace.LEVEL) {
            return false;
        }
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        return Headspace.mapAt(cam.x, cam.y, cam.z) == BasilStage.CAVE;
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || !handsOut()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        HsWorld.Placement at = HsWorld.placement(BasilStage.CAVE);
        Vec3 cam = event.getCamera().getPosition();
        float time = mc.level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        for (int i = 0; i < HANDS.length; i++) {
            int[] h = HANDS[i];
            float[][] group = GROUPS[h[2]];
            for (int k = 0; k < group.length; k++) {
                // (Each at its own moment, turned its own way.)
                float own = time + i * 17 + k * 29;
                float top = group[k][2] + RISE * (float) Math.sin(own / RISE_TICKS * Math.PI * 2);
                pose.pushPose();
                pose.translate(at.blockX(0) + h[0] / 16.0 + group[k][0] - cam.x, at.y() + 1 - cam.y, at.blockZ(0) + h[1] / 16.0 + group[k][1] - cam.z);
                pose.mulPose(Axis.YP.rotationDegrees((i * 37 + k * 53) % 90));
                FearHands.standing(buffers, pose, -0.4F, top, own);
                pose.popPose();
            }
        }
        FearHands.drawn(buffers);
    }
}
