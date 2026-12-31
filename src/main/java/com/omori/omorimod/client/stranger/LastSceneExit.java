package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.AvatarSkins;
import com.omori.omorimod.client.BentLimbs;
import com.omori.omorimod.client.CutBuffers;
import com.omori.omorimod.client.FollowUpMotion;
import com.omori.omorimod.client.LastStandClient;
import com.omori.omorimod.client.WhiteSpaceObjectRenderer;
import com.omori.omorimod.stranger.LastScene;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Where STRANGER is taken at the end of its last stand (the user, 2026-12-31: "las manos rojas aparecen y lo llevan a una
 * sala del blackspace pero el jugador no tiene mas informacion, desde su punto de vista que lo que ve"): a door of BLACK
 * SPACE where its black's trail is cut off, facing back along it; and, as the black lifts from the eyes of whom it was
 * for, the last there is to see of it ("al final de la trail de sangre de stranger en el suelo hay una puerta negra del
 * blackspace cerrandose con la pierna de stranger sobresaliendo siendo arrastrada a dentro de la puerta que funciona como
 * portal"): one leg out of that doorway, its foot on the floor, jerked in a pull at a time; the door swinging shut on it,
 * leaning on it, following it in; and shut.
 *
 * <p>All of it by the scene's clock (stranger/LastScene), drawn among the entities. Of the leg only what is before the
 * doorway is drawn (client/CutBuffers), out of the white there is in it, which is seen from behind the door too.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class LastSceneExit {

    /** The doorway's width and its leaf's thickness (blocks: textures/whitespace/white_door.png); how far open it stands (degrees). */
    private static final float WIDE = 89 / 137F, THICK = 17 / 137F, OPEN = 105;
    /** Its leg: how long, half as wide as it is with its trousers on, and how far off the doorway's middle (away from its hinge). */
    private static final float LEG = 0.75F, HALF = 0.14F, ASIDE = 0.1F;
    /** Its hip, inside: how high over the floor, and how much higher they have it by the last pull. */
    private static final float HIP = 0.27F, HIP_UP = 0.2F;

    private static float angleDrawn, legDrawn;
    private static long drawnAt;

    private LastSceneExit() {
    }

    // ---------------------------------------------------------------- by the clock

    /** How much of its door is there (0 to 1). */
    static float shown(float t, int steps) {
        float gone = t - LastScene.lifts(steps) - LastScene.EXIT_SHUT - LastScene.EXIT_STANDS;
        return Mth.clamp((t - LastScene.EXIT) / 20, 0, 1) * (1 - Mth.clamp(gone / LastScene.EXIT_FADES, 0, 1));
    }

    /**
     * How far open its leaf stands with a leg that far out of the doorway in its way (degrees; none: 0, shut): the back of
     * it on the leg's end, or, that further out than it is wide, its own edge on the leg's side.
     */
    static float rests(float out) {
        float near = WIDE / 2 + ASIDE - HALF, far = out - THICK / 2, along = (float) Math.hypot(near, far);
        double byEnd = Math.atan2(far, near) + Math.asin(Math.min(1, THICK / along));
        double byEdge = Math.atan2(THICK, WIDE) + Math.acos(Math.min(1, near / Math.hypot(WIDE, THICK)));
        return Mth.clamp((float) Math.toDegrees(Math.min(byEnd, byEdge)), 0, OPEN);
    }

    /**
     * How far open its door is (degrees): opened as any of them is; swinging shut as the black lifts until it is on the
     * leg; leaning on it, knocked at each pull; and, the foot in, shut hard.
     */
    static float angle(float t, int steps) {
        if (t < LastScene.EXIT_OPENS) {
            return 0;
        }
        float s = t - LastScene.lifts(steps);
        if (s < LastScene.EXIT_SWINGS) {
            return WhiteSpaceObjectRenderer.doorAngle(true, t - LastScene.EXIT_OPENS);
        }
        if (s >= LastScene.EXIT_SHUT) {
            return 0;
        }
        float on = rests(LastScene.legOut(t, steps));
        if (s < LastScene.EXIT_RESTS) {
            // (Slowly at first, then with its own weight.)
            float x = (s - LastScene.EXIT_SWINGS) / (LastScene.EXIT_RESTS - LastScene.EXIT_SWINGS);
            return Mth.lerp(x * x * (1.6F - 0.6F * x), OPEN, on);
        }
        int last = LastScene.LEG_PULLS[LastScene.LEG_PULLS.length - 1];
        if (s >= last) {
            float x = (s - last) / (LastScene.EXIT_SHUT - last), from = rests(LastScene.legOut(LastScene.lifts(steps) + last, steps));
            return Math.max(on, from * (1 - x * x));
        }
        float since = LastScene.pulled(t, steps), knock = since < 0 ? (s - LastScene.EXIT_RESTS) / 5 : since / 9;
        return Math.min(OPEN, on + (knock < 1 ? 7 * Mth.sin(Mth.PI * knock) * (1 - knock) : 0));
    }

    // ---------------------------------------------------------------- drawn

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float t = LastStandClient.cutAge(event.getPartialTick().getGameTimeDeltaPartialTick(false));
        int steps = LastStandClient.steps();
        if (mc.level == null || t < LastScene.EXIT) {
            return;
        }
        float shown = shown(t, steps);
        Vec3 at = LastStandClient.exit(), camera = event.getCamera().getPosition();
        if (shown <= 0 || camera.distanceToSqr(at) > 96 * 96) {
            return;
        }
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
        pose.mulPose(Axis.YP.rotationDegrees(-LastStandClient.exitYaw()));
        float appears = t - LastScene.EXIT, angle = angle(t, steps);
        pose.pushPose();
        // (Out of nothing as the others of them come: risen to its height as it shows, a flicker at the start.)
        pose.scale(1, 0.85F + 0.15F * Mth.clamp(appears / 20, 0, 1), 1);
        WhiteSpaceObjectRenderer.drawWhiteDoor(pose, buffers, angle, appears < 20 && (int) appears % 5 == 2 ? shown * 0.5F : shown, true);
        pose.popPose();
        float out = t < LastScene.through(steps) ? 0 : LastScene.legOut(t, steps);
        if (out > 0) {
            leg(mc, pose, buffers, at, camera, out, t, steps);
        }
        pose.popPose();
        buffers.endLastBatch();
        angleDrawn = angle;
        legDrawn = Math.max(0, out);
        drawnAt = Util.getMillis();
    }

    /**
     * Its leg, face down as it was dragged: its hip held up inside, its foot on the floor {@code out} blocks before the
     * doorway; at each pull its shin thrown up at the knee and let fall.
     */
    private static void leg(Minecraft mc, PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 at, Vec3 camera, float out, float t, int steps) {
        Vec3 front = Vec3.directionFromRotation(0, LastStandClient.exitYaw());
        float gone = 1 - Mth.clamp(out / LastScene.legOut(LastScene.lifts(steps), steps), 0, 1), since = LastScene.pulled(t, steps);
        float yank = since < 0 || since > 11 ? 0 : Mth.sin(Mth.PI * (float) Math.pow(since / 11, 0.6)), limp = Mth.sin(t * 0.7F) * 0.5F + Mth.sin(t * 1.9F) * 0.3F;
        float hip = HIP + HIP_UP * FollowUpMotion.ease(gone) + 0.05F * yank, slope = (float) Math.asin(Mth.clamp((hip - HALF) / LEG, 0, 0.9F));
        pose.pushPose();
        pose.translate(ASIDE, hip, out - LEG * Mth.cos(slope));
        // (Its length out of the doorway and down to the floor; its front to the floor, its foot a little over to a side.)
        pose.mulPose(Axis.XP.rotation(Mth.HALF_PI + slope));
        pose.mulPose(Axis.YP.rotation(Mth.PI + 0.12F + 0.16F * yank + 0.02F * limp));
        Vec3 plane = at.subtract(camera).add(front.scale(0.004));
        BentLimbs.leg(pose, new CutBuffers(buffers, plane, front), LevelRenderer.getLightColor(mc.level, BlockPos.containing(at.add(front.scale(0.4)).add(0, 0.3, 0))),
                AvatarSkins.stranger(false).texture(), 0.05F + 0.55F * yank + 0.02F * limp);
        pose.popPose();
    }

    /** For tests: how far open its door was in the last frame it was drawn (degrees), how much of the leg was out of it (blocks); not now: -1, 0. */
    public static float[] drawnForTests() {
        return Util.getMillis() - drawnAt < 500 ? new float[]{angleDrawn, legDrawn} : new float[]{-1, 0};
    }
}
