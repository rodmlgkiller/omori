package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.followup.FollowUps;
import com.omori.omorimod.network.FollowUpStatePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * TV GIRL's sign over her house (the user's: "una bombilla negra encima de la television en la que esta tv girl con un
 * cartel como lo que hay en el juego original cuando un npc tiene una mision"): OMORI's own quest balloon
 * (img/system/quest.png, its white one with the black bulb, four frames: tools/FollowUpArt), over the house while she has
 * something for this client's player (THE ABYSS's red sphere absorbed, what she made of it not heard yet:
 * FollowUps.ABSORBED; or, after STRANGER, her word on the vulnerability: headspace/Stranger.tvGirlWaits); facing whoever
 * looks, bobbing a little; not while this player is in a scene (she is talking).
 */
public final class TvGirlQuest {

    private static final ResourceLocation SIGN = OmoriSprites.rl("textures/entity/tv_house/quest.png");
    private static final int FRAMES = 4;
    /** Each of its frames this long (ticks); its bottom this high over the house's feet, and how big it is (blocks). */
    private static final float FRAME_TICKS = 6, UP = 5.6F, WIDE = 2, TALL = 1.5F;
    /** For tests: when it was last drawn (Freeze's clock; -1: never). */
    private static long drawnAt = -1;
    /** Told by the server ("fx:tv_vulnerability:<0|1>"): her word after STRANGER still to be heard. */
    private static volatile boolean vulnerability;

    private TvGirlQuest() {
    }

    /** Whether her sign is up for this client's player now. */
    public static boolean shown() {
        return (FollowUpStatePayload.knownStage() == FollowUps.ABSORBED || vulnerability) && !(Minecraft.getInstance().screen instanceof SceneScreen);
    }

    static void vulnerability(boolean waiting) {
        vulnerability = waiting;
    }

    /** For tests: whether it was drawn over a house in the last moments. */
    public static boolean drawnForTests() {
        return drawnAt >= 0 && Freeze.now() - drawnAt < 500;
    }

    /** Over a house (TvHouseRenderer: the pose at its feet, not turned), facing the camera. */
    static void draw(float age, PoseStack pose, MultiBufferSource buffers, Quaternionf camera) {
        if (!shown()) {
            return;
        }
        drawnAt = Freeze.now();
        pose.pushPose();
        pose.translate(0, UP + Mth.sin(age * 0.12F) * 0.08F, 0);
        pose.mulPose(camera);
        Matrix4f at = pose.last().pose();
        int frame = (int) (age / FRAME_TICKS) % FRAMES;
        float u0 = frame / (float) FRAMES, u1 = (frame + 1) / (float) FRAMES, half = WIDE / 2;
        VertexConsumer out = buffers.getBuffer(RenderType.text(SIGN));
        // (Either way round: seen whichever way its face counts as turned.)
        point(out, at, -half, TALL, u0, 0);
        point(out, at, -half, 0, u0, 1);
        point(out, at, half, 0, u1, 1);
        point(out, at, half, TALL, u1, 0);
        point(out, at, half, TALL, u1, 0);
        point(out, at, half, 0, u1, 1);
        point(out, at, -half, 0, u0, 1);
        point(out, at, -half, TALL, u0, 0);
        pose.popPose();
    }

    private static void point(VertexConsumer out, Matrix4f at, float x, float y, float u, float v) {
        out.addVertex(at, x, y, 0).setColor(255, 255, 255, 255).setUv(u, v).setLight(LightTexture.FULL_BRIGHT);
    }
}
