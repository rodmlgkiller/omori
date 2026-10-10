package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.WhiteDoorEntity;
import com.omori.omorimod.hangman.ModEntities;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Matrix4f;

/**
 * The WHITE DOOR come for a defeated OMORI (and WHITE SPACE's way back): the room's own door, fading in out of nothing
 * (and growing to its height), swinging open and shut as OMORI's does, fading away; while open, the seconds left
 * over it, outlined in black (yellow for the last five, a beat on each second).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class WhiteDoorRenderer extends EntityRenderer<WhiteDoorEntity> {

    private static final ResourceLocation NONE = OmoriSprites.rl("textures/whitespace/white.png");
    /** The countdown: its height over the door's foot, and its size (a name tag's scale). */
    private static final float COUNTDOWN_Y = 2.5F, COUNTDOWN_SCALE = 0.045F;

    public WhiteDoorRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.WHITE_DOOR.get(), WhiteDoorRenderer::new);
    }

    @Override
    public ResourceLocation getTextureLocation(WhiteDoorEntity entity) {
        return NONE;
    }

    @Override
    public void render(WhiteDoorEntity door, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float t = door.level().getGameTime() + partialTick;
        float appear = t - door.appearAt();
        if (appear < 0) {
            return;
        }
        float gone = t - (door.closeAt() + WhiteDoorEntity.CLOSE_TICKS);
        float alpha = Math.min(Mth.clamp(appear / WhiteDoorEntity.APPEAR_TICKS, 0, 1), 1 - Mth.clamp(gone / WhiteDoorEntity.FADE_TICKS, 0, 1));
        float angle = t < door.openAt() ? 0
                : t < door.closeAt() ? WhiteSpaceObjectRenderer.doorAngle(true, t - door.openAt())
                : WhiteSpaceObjectRenderer.doorAngle(false, t - door.closeAt());
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-door.getYRot()));
        // Coming out of nothing: risen to its height as it shows, a flicker at the start.
        float grow = 0.85F + 0.15F * Mth.clamp(appear / WhiteDoorEntity.APPEAR_TICKS, 0, 1);
        if (appear < WhiteDoorEntity.APPEAR_TICKS && (int) appear % 5 == 2) {
            alpha *= 0.5F;
        }
        pose.scale(1, grow, 1);
        WhiteSpaceObjectRenderer.drawWhiteDoor(pose, buffers, angle, alpha);
        pose.popPose();
        if (t >= door.openAt() && t < door.closeAt()) {
            drawCountdown(door, t, pose, buffers);
        }
        super.render(door, yaw, partialTick, pose, buffers, light);
    }

    /** The seconds left, over the door, facing the camera. */
    private void drawCountdown(WhiteDoorEntity door, float t, PoseStack pose, MultiBufferSource buffers) {
        float left = (door.closeAt() - t) / 20;
        int seconds = Mth.ceil(left);
        // A small beat as each second starts.
        float beat = 1 + 0.12F * Mth.clamp(1 - (seconds - left) * 4, 0, 1);
        float fadeIn = Mth.clamp((t - door.openAt()) / 10, 0, 1);
        pose.pushPose();
        pose.translate(0, COUNTDOWN_Y, 0);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.scale(COUNTDOWN_SCALE * beat, -COUNTDOWN_SCALE * beat, COUNTDOWN_SCALE * beat);
        Component text = OmoriMenuScreen.text(Component.literal(String.valueOf(seconds)));
        Font font = getFont();
        Matrix4f matrix = pose.last().pose();
        int alpha = Math.max(5, Math.round(fadeIn * 255));
        int color = alpha << 24 | (seconds <= 5 ? OmoriMessageBox.YELLOW : 0xFFFFFF);
        // Just the number, a thin black outline round it (seen on WHITE SPACE's white too).
        font.drawInBatch8xOutline(text.getVisualOrderText(), -font.width(text) / 2F, -font.lineHeight / 2F, color, alpha << 24,
                matrix, buffers, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }
}
