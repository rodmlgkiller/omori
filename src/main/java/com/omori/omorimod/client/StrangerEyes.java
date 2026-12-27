package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.StrangerPlayer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * STRANGER's eyes once BASIL's body is his own (the user, 2026-12-27: "ponle los ojos rojos brillantes al stranger
 * jugador"): the red of its skin's eyes lit from within, whatever the light round it, as a spider's
 * (textures/entity/stranger_eyes.png, tools/stranger/SkinArt). A layer of the players' renderers, on STRANGER's head.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class StrangerEyes {

    private static final RenderType GLOW = RenderType.eyes(OmoriSprites.rl("textures/entity/stranger_eyes.png"));
    /** For tests: when they were last drawn (ms). */
    private static long drawnAt;

    private StrangerEyes() {
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new Layer(renderer));
            }
        }
    }

    /** For tests: whether they glowed in the last quarter of a second. */
    public static boolean glowingForTests() {
        return net.minecraft.Util.getMillis() - drawnAt < 250;
    }

    private static final class Layer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

        Layer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                           float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (!StrangerPlayer.is(player.getUUID()) || player.isInvisible()) {
                return;
            }
            drawnAt = net.minecraft.Util.getMillis();
            VertexConsumer out = buffers.getBuffer(GLOW);
            getParentModel().head.render(pose, out, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
    }
}
