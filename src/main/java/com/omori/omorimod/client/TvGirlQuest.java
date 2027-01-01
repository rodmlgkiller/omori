package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.omori.omorimod.followup.FollowUps;
import com.omori.omorimod.network.FollowUpStatePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import org.joml.Quaternionf;

/**
 * TV GIRL's sign over her house (the user's: "una bombilla negra encima de la television en la que esta tv girl con un
 * cartel como lo que hay en el juego original cuando un npc tiene una mision"): OMORI's own quest balloon
 * (client/QuestBalloon), over the house while she has something for this client's player (THE ABYSS's red sphere absorbed,
 * what she made of it not heard yet: FollowUps.ABSORBED; or, after STRANGER, her word on the vulnerability:
 * headspace/Stranger.tvGirlWaits); not while this player is in a scene (she is talking).
 */
public final class TvGirlQuest {

    /** Its bottom this high over the house's feet, and how wide it is (blocks). */
    private static final float UP = 5.6F, WIDE = 2;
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
        pose.translate(0, UP, 0);
        QuestBalloon.draw(pose, buffers, camera, age, WIDE, 1);
        pose.popPose();
    }
}
