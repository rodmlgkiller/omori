package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Matrix4f;

/**
 * What MEMENTO MORI does to its OMORI's face (followup/MementoMori; the user's: "despues de cada minijuego aumentara una
 * sombra que oscurecera los ojos y mas adelante la cara de omori"): with each of its words typed out a shadow grows on it
 * (client/MementoClient#gloom): over its eyes first, from its brow to under them, darker and darker; then down over the
 * rest of its face, to its chin; all its words typed, its whole face is dark, and stays so until what it ends in is over.
 * A layer of the players' renderers, on its head (as client/AngryEye's shadow is, which this is drawn like).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class MementoShade {

    /** Its face (pixels, its head's own: x to its own left, y down from its neck, its face at z -4): where its brow is, where its eyes end, where the shadow thins out under them at first; its chin. */
    private static final float FACE_Z = -4.09F, BROW = -4.4F, UNDER_EYES = -1.9F, THINS_TO = -0.9F, CHIN = 0;
    /** Its eyes are dark by this much of its gloom (two of its five words); the rest of it goes down its face. */
    private static final float EYES_BY = 0.4F;
    /** How dark it is at its darkest. */
    private static final float DARKEST = 0.94F;
    /** For tests: how many times it has been drawn, how dark the last one was and how far down its face it was at its darkest (pixels from its neck: 0 its chin). */
    private static int drawn;
    private static float darkDrawn, downDrawn;

    private MementoShade() {
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new Layer(renderer));
            }
        }
    }

    /** A flat piece of its face (pixels, its head's own), black, so much of it at its top and at its bottom. */
    private static void quad(VertexConsumer out, Matrix4f m, float y0, float y1, float top, float bottom) {
        int a0 = Math.round(255 * Mth.clamp(top, 0, 1)), a1 = Math.round(255 * Mth.clamp(bottom, 0, 1));
        out.addVertex(m, -4 / 16F, y0 / 16, FACE_Z / 16).setColor(0, 0, 0, a0);
        out.addVertex(m, -4 / 16F, y1 / 16, FACE_Z / 16).setColor(0, 0, 0, a1);
        out.addVertex(m, 4 / 16F, y1 / 16, FACE_Z / 16).setColor(0, 0, 0, a1);
        out.addVertex(m, 4 / 16F, y0 / 16, FACE_Z / 16).setColor(0, 0, 0, a0);
    }

    private static final class Layer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

        Layer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                           float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            float gloom = MementoClient.gloom(player, partialTick);
            if (gloom <= 0.01F || player.isInvisible()) {
                return;
            }
            // Over its eyes first, darker and darker; then down its face: where it is at its darkest, and where it thins out to.
            float eyes = Mth.clamp(gloom / EYES_BY, 0, 1), face = Mth.clamp((gloom - EYES_BY) / (1 - EYES_BY), 0, 1);
            float dark = DARKEST * (0.3F + 0.7F * eyes) * Math.min(1, gloom / 0.08F);
            float full = Mth.lerp(face, UNDER_EYES, CHIN), ends = Mth.lerp(Math.min(1, face * 2), THINS_TO, CHIN);
            pose.pushPose();
            getParentModel().head.translateAndRotate(pose);
            Matrix4f m = pose.last().pose();
            VertexConsumer flat = buffers.getBuffer(RenderType.debugQuads());
            quad(flat, m, BROW, full, dark, dark);
            if (ends > full + 0.01F) {
                quad(flat, m, full, ends, dark, 0);
            }
            pose.popPose();
            drawn++;
            darkDrawn = dark;
            downDrawn = full;
        }
    }

    /** For tests: {how many times it has been drawn so far, how dark the last one drawn was, how far down its face that one was at its darkest (pixels from its neck: -1.9 under its eyes, 0 its chin)}. */
    public static float[] drawnForTests() {
        return new float[]{drawn, darkDrawn, downDrawn};
    }
}
