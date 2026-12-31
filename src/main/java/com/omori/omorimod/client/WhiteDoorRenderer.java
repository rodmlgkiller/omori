package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.WhiteDoorEntity;
import com.omori.omorimod.hangman.ModEntities;
import com.omori.omorimod.whitespace.WhiteSpaceObject;
import net.minecraft.client.Camera;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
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
import org.joml.Quaternionf;

/**
 * The WHITE DOOR come for a defeated OMORI (and WHITE SPACE's way back): the room's own door, fading in out of nothing
 * (and growing to its height), swinging open and shut as OMORI's does, fading away; while open, the seconds left
 * over it, outlined in black (yellow for the last five, a beat on each second). Lying (an OMORI falling into the void
 * onto it, see battle/OmoriDefeat), it lies flat with its doorway up, shows up at once, and its countdown lies flat past
 * its top end, read from above.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class WhiteDoorRenderer extends EntityRenderer<WhiteDoorEntity> {

    private static final ResourceLocation NONE = OmoriSprites.rl("textures/whitespace/white.png");
    /** The countdown: its height over the door's foot, and its size (a name tag's scale). */
    private static final float COUNTDOWN_Y = 2.5F, COUNTDOWN_SCALE = 0.045F;
    /** Lying (seen from above): the countdown flat past its top end, this far from its middle, and bigger. */
    private static final float COUNTDOWN_PAST = 1.75F, COUNTDOWN_SCALE_LYING = 0.075F;
    /** Lying: its doorway's white frame and the glow round it, in blocks. */
    private static final float FRAME = 0.035F, GLOW = 0.35F;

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
        // (One that swings slowly: so many times slower, open and shut.)
        int slow = door.slow();
        float gone = t - (door.closeAt() + WhiteDoorEntity.CLOSE_TICKS * slow);
        int appearTicks = door.appearTicks();
        float alpha = Math.min(Mth.clamp(appear / appearTicks, 0, 1), 1 - Mth.clamp(gone / WhiteDoorEntity.FADE_TICKS, 0, 1));
        float angle = t < door.openAt() ? 0
                : t < door.closeAt() ? WhiteSpaceObjectRenderer.doorAngle(true, (t - door.openAt()) / slow)
                : WhiteSpaceObjectRenderer.doorAngle(false, (t - door.closeAt()) / slow);
        pose.pushPose();
        // Coming out of nothing: risen to its height as it shows, a flicker at the start.
        float grow = 0.85F + 0.15F * Mth.clamp(appear / appearTicks, 0, 1);
        if (door.lying()) {
            // Flat, its doorway up (overhead: down), its top the way it faces, its middle on its position.
            pose.mulPose(Axis.YP.rotationDegrees(180 - door.getYRot()));
            pose.mulPose(Axis.XP.rotationDegrees(door.overhead() ? 90 : -90));
            pose.translate(0, -length() / 2 * grow, 0);
        } else {
            pose.mulPose(Axis.YP.rotationDegrees(-door.getYRot()));
        }
        if (appear < appearTicks && (int) appear % 5 == 2) {
            alpha *= 0.5F;
        }
        pose.scale(1, grow, 1);
        if (door.lying()) {
            drawGlow(pose, buffers, t, alpha);
        }
        WhiteSpaceObjectRenderer.drawWhiteDoor(pose, buffers, angle, alpha, door.black());
        if (!door.lying()) {
            // SOMETHING in the way back, for the OMORI it bars (only it is told).
            SomethingAtDoor.draw(door.getId(), pose, buffers);
        }
        pose.popPose();
        if (!door.black() && t >= door.openAt() && t < door.closeAt()) {
            drawCountdown(door, t, pose, buffers);
        }
        super.render(door, yaw, partialTick, pose, buffers, light);
    }

    /**
     * Lying in the void (all black round it), its doorway would be lost: a thin white frame round it and a soft glow
     * fading out from it, just under it.
     */
    private static void drawGlow(PoseStack pose, MultiBufferSource buffers, float t, float alpha) {
        WhiteSpaceObject.Sheet sheet = WhiteSpaceObject.WHITE_DOOR.sheet();
        float w = sheet.frameWidth / sheet.pixelsPerBlock / 2, h = length();
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(NONE));
        int frame = Math.round(alpha * 255) << 24 | 0xFFFFFF;
        int glow = Math.round(alpha * (0.32F + 0.08F * Mth.sin(t * 0.15F)) * 255) << 24 | 0xFFFFFF;
        ring(consumer, pose, -w, 0, w, h, FRAME, frame, frame, -0.004F);
        ring(consumer, pose, -w - FRAME, -FRAME, w + FRAME, h + FRAME, GLOW, glow, glow & 0xFFFFFF, -0.008F);
    }

    /** A ring round the rectangle (x0, y0)-(x1, y1), {@code size} wide, from {@code inner} to {@code outer} colour. */
    private static void ring(VertexConsumer consumer, PoseStack pose, float x0, float y0, float x1, float y1, float size, int inner, int outer,
                             float z) {
        float[][] in = {{x0, y0}, {x1, y0}, {x1, y1}, {x0, y1}};
        float[][] out = {{x0 - size, y0 - size}, {x1 + size, y0 - size}, {x1 + size, y1 + size}, {x0 - size, y1 + size}};
        Matrix4f matrix = pose.last().pose();
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            glowVertex(consumer, pose, matrix, in[i], z, inner);
            glowVertex(consumer, pose, matrix, out[i], z, outer);
            glowVertex(consumer, pose, matrix, out[j], z, outer);
            glowVertex(consumer, pose, matrix, in[j], z, inner);
        }
    }

    private static void glowVertex(VertexConsumer consumer, PoseStack pose, Matrix4f matrix, float[] at, float z, int color) {
        consumer.addVertex(matrix, at[0], at[1], z).setColor(color).setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 0, 1);
    }

    /** How long the door is (its picture's height). */
    private static float length() {
        WhiteSpaceObject.Sheet sheet = WhiteSpaceObject.WHITE_DOOR.sheet();
        return sheet.frameHeight / sheet.pixelsPerBlock;
    }

    /** The seconds left, over the door facing the camera (lying: flat beside it, facing up). */
    private void drawCountdown(WhiteDoorEntity door, float t, PoseStack pose, MultiBufferSource buffers) {
        float left = (door.closeAt() - t) / 20;
        int seconds = Mth.ceil(left);
        // A small beat as each second starts.
        float beat = 1 + 0.12F * Mth.clamp(1 - (seconds - left) * 4, 0, 1);
        float fadeIn = Mth.clamp((t - door.openAt()) / 10, 0, 1);
        pose.pushPose();
        float scale = COUNTDOWN_SCALE * beat;
        if (door.lying()) {
            // Seen from above (falling to it): lying flat past its top end, turned to read the right way up whichever way
            // the one looking down at it looks (looking up from under it, the other side up).
            float yaw = door.getYRot() * Mth.DEG_TO_RAD;
            pose.translate(-Mth.sin(yaw) * COUNTDOWN_PAST, 0.15F, Mth.cos(yaw) * COUNTDOWN_PAST);
            Camera camera = entityRenderDispatcher.camera;
            boolean below = camera.getPosition().y < door.getY() + 0.15;
            pose.mulPose(new Quaternionf().rotationYXZ(Mth.PI - camera.getYRot() * Mth.DEG_TO_RAD, below ? Mth.HALF_PI : -Mth.HALF_PI, 0));
            scale = COUNTDOWN_SCALE_LYING * beat;
        } else {
            pose.translate(0, COUNTDOWN_Y, 0);
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
        }
        pose.scale(scale, -scale, scale);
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
