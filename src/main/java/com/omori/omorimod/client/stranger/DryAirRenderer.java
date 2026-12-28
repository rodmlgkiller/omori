package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.StrangerDuelClient;
import com.omori.omorimod.headspace.StrangerPlayer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * STRANGER's second phase (BASIL's SOMETHING round it, all of its plants dried up): dead leaves drifting about it, round
 * and down, turning as they fall; more of them as the SOMETHING comes out.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class DryAirRenderer {

    private static final ResourceLocation LEAF = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/effect/dry_leaf.png");
    private static final int LEAVES = 46;
    private static final float[] WHOLE = {0, 0, 1, 0, 1, 1, 0, 1};
    /** For tests: how many were drawn last. */
    private static int drawn;

    private DryAirRenderer() {
    }

    public static int drawnForTests() {
        return drawn;
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
            return;
        }
        drawn = 0;
        Minecraft mc = Minecraft.getInstance();
        Player stranger = mc.level == null ? null : mc.level.getPlayerByUUID(StrangerPlayer.ID);
        if (stranger == null) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float wrapped = StrangerDuelClient.wrapped(stranger, partial);
        if (wrapped <= 0) {
            return;
        }
        double time = mc.level.getGameTime() % 24000 + partial;
        Vec3 centre = stranger.getPosition(partial), camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(centre.x - camera.x, centre.y - camera.y, centre.z - camera.z);
        PoseStack.Pose pose = poseStack.last();
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(LEAF));
        for (int i = 0; i < LEAVES * wrapped; i++) {
            RandomSource random = RandomSource.create(i * 7919L + 17);
            double radius = 1.1 + random.nextDouble() * 3.4, start = random.nextDouble() * Math.PI * 2;
            double round = (0.006 + random.nextDouble() * 0.018) * (random.nextBoolean() ? 1 : -1);
            double falls = 0.012 + random.nextDouble() * 0.02, from = random.nextDouble() * 3.4;
            double angle = start + time * round, height = 3.2 - (time * falls + from) % 3.4;
            double flutter = Math.sin(time * 0.11 + i) * 0.3;
            Vec3 at = new Vec3(Math.cos(angle) * (radius + flutter), height, Math.sin(angle) * (radius + flutter));
            // Turning over and over about an axis of its own.
            double spin = time * (0.07 + random.nextDouble() * 0.09) + i, tilt = Math.sin(spin * 0.7) * 1.2;
            double size = 0.09 + random.nextDouble() * 0.08;
            Vec3 u = new Vec3(Math.cos(spin), Math.sin(spin * 1.3) * 0.5, Math.sin(spin)).normalize().scale(size);
            Vec3 v = new Vec3(-Math.sin(spin) * Math.sin(tilt), Math.cos(tilt), Math.cos(spin) * Math.sin(tilt)).normalize().scale(size);
            Shapes.sprite(out, pose, at.add(v).subtract(u), at.add(v).add(u), at.subtract(v).add(u), at.subtract(v).subtract(u), WHOLE,
                    0xFFFFFFFF, LightTexture.FULL_BRIGHT);
            drawn++;
        }
        buffers.endBatch(RenderType.entityCutoutNoCull(LEAF));
        poseStack.popPose();
    }
}
