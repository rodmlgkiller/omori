package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.omori.omorimod.OmoriMod;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * STRANGER's roses on someone held, as others see them (and they, from outside): a stem wound round their body and one
 * round each of their arms, moving as their arms do (a layer of the players' renderers).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class RoseGripLayer {

    /** For tests: how many times someone held has been drawn wrapped. */
    private static int drawn;

    private RoseGripLayer() {
    }

    public static int drawnForTests() {
        return drawn;
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new Layer(renderer));
            }
        }
    }

    private static final class Layer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

        Layer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                           float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            float[] held = RoseGripClient.state(player.getUUID(), partialTick);
            if (held == null || player.isInvisible() || player.isSpectator()) {
                return;
            }
            float grown = held[0], digs = held[1];
            long seed = player.getUUID().getLeastSignificantBits();
            int tint = RoseGripClient.tint(digs);
            RoseSprigs body = new RoseSprigs(RoseGripClient.dry(player.getUUID()));
            body.body(grown, digs, seed);
            body.draw(buffers, pose.last(), tint, LightTexture.FULL_BRIGHT);
            boolean slim = player.getSkin().model() == PlayerSkin.Model.SLIM;
            Vec3 up = new Vec3(0, -1, 0);
            for (boolean right : new boolean[]{true, false}) {
                pose.pushPose();
                (right ? getParentModel().rightArm : getParentModel().leftArm).translateAndRotate(pose);
                RoseSprigs arm = new RoseSprigs(RoseGripClient.dry(player.getUUID()));
                arm.arm(right ? (slim ? -2 : -3) : -1, right ? 1 : (slim ? 2 : 3), grown, digs, seed + (right ? 1 : 2), up);
                arm.draw(buffers, pose.last(), tint, LightTexture.FULL_BRIGHT);
                pose.popPose();
            }
            drawn++;
        }
    }
}
