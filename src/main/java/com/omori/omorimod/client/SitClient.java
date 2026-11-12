package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.SitPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.Input;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * OMORI sitting on the ground (sit/Sitting, SitPayload), as its sprite does in OMORI: down in a second (squatting, then
 * sat with its legs out in front of it, a little apart, its knees a little up, its arms straight out before it as "Mari?"
 * sits at her picnic, breathing slowly, its feet now and then moving), up again quickly. Its knees bending as BentLimbs
 * draws them (DefeatClient.pose), all of it lower; its own camera lower too. Nothing in its hands meanwhile. Its own
 * player is up at once as it moves (the server hears of it as it does).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class SitClient {

    /** Ticks to sit down, to get up again. */
    private static final float DOWN_TICKS = 20, UP_TICKS = 6;
    /** Squatting on the way down (thigh, knee: radians), then sat (its legs out in front of it, the knees a little up). */
    static final float SQUAT_THIGH = -1.95F, SQUAT_KNEE = 2.35F, SIT_THIGH = -1.72F, SIT_KNEE = 0.42F;
    /** How far down (of the way) it squats before its legs go out in front of it. */
    private static final float SQUATTED = 0.55F;

    private static final class Seat {
        boolean down;
        float amount, amountO;
    }

    /** Who sits, or is getting up (entity id). */
    private static final Map<Integer, Seat> SEATS = new HashMap<>();
    private static final Set<Integer> LOWERED = new HashSet<>();

    static {
        SitPayload.clientHandler = payload -> SEATS.computeIfAbsent(payload.entity(), id -> new Seat()).down = payload.sitting();
    }

    private SitClient() {
    }

    /** (Loads the class, so its handler is set.) */
    public static void init0() {
    }

    /** Whether it sits now (on its way down, or sat). */
    public static boolean sitting(Entity entity) {
        Seat seat = SEATS.get(entity.getId());
        return seat != null && seat.down;
    }

    /** How far down it has sat now: 0 standing to 1 sat (eased). */
    public static float amount(Entity entity, float partialTick) {
        Seat seat = SEATS.get(entity.getId());
        if (seat == null) {
            return 0;
        }
        float a = Mth.lerp(partialTick, seat.amountO, seat.amount);
        return a * a * (3 - 2 * a);
    }

    /**
     * Its hands in its lap: nothing in them (ItemInHandLayerMixin), from halfway down; or going up and down the playground's
     * slide (headspace/SlideRide: its hands on the ladder, then on the chute).
     */
    public static boolean handsInLap(LivingEntity entity) {
        return amount(entity, 1) > 0.5F || entity.getVehicle() instanceof com.omori.omorimod.headspace.SlideSeatEntity;
    }

    private static float ease(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** Its legs {@code a} of the way down (right thigh, right knee, left thigh, left knee, as DefeatClient.legs). */
    static float[] legs(float a, float ageInTicks) {
        float down = ease(a / SQUATTED), out = ease((a - SQUATTED) / (1 - SQUATTED));
        float thigh = Mth.lerp(out, SQUAT_THIGH * down, SIT_THIGH), knee = Mth.lerp(out, SQUAT_KNEE * down, SIT_KNEE);
        // (Sat: its feet now and then moving a little, one then the other.)
        float feet = out * 0.08F * Mth.sin(ageInTicks * 0.05F) * Math.max(0, Mth.sin(ageInTicks * 0.013F));
        return new float[]{thigh, knee + feet, thigh, knee - feet};
    }

    /** DefeatClient.pose: its pose sitting down, sat or getting up (what bends: BentLimbs); null: on its feet. */
    @Nullable
    static float[] pose(HumanoidModel<?> model, LivingEntity entity, float ageInTicks) {
        // (Not its arm drawn in its own first-person view: set up with nothing, ageInTicks 0.)
        if (!(entity instanceof Player) || ageInTicks == 0) {
            return null;
        }
        float a = amount(entity, ageInTicks - entity.tickCount);
        if (a <= 0) {
            return null;
        }
        float down = ease(a / SQUATTED), out = ease((a - SQUATTED) / (1 - SQUATTED));
        float breath = Mth.sin(ageInTicks * 0.1F) * out;
        float[] legs = legs(a, ageInTicks);
        model.rightLeg.xRot = legs[0];
        model.leftLeg.xRot = legs[2];
        // (Its legs out in front of it a little apart.)
        model.rightLeg.yRot = 0.15F * out;
        model.leftLeg.yRot = -0.15F * out;
        model.rightLeg.zRot = 0;
        model.leftLeg.zRot = 0;
        // Leaning over its knees, squatting; sat up, a little back, breathing slowly.
        DefeatClient.bend(model, 0.45F * down * (1 - out) - 0.06F * out + 0.015F * breath);
        // Its arms out before it, squatting; then straight out before it, resting, as "Mari?" sits at her picnic (a
        // rider's arms: a fifth of a half turn forward, swaying as they would).
        float x = Mth.lerp(out, -0.9F, -Mth.PI / 5 + 0.02F * breath);
        model.rightArm.xRot += down * x;
        model.leftArm.xRot += down * x;
        model.hat.copyFrom(model.head);
        model.rightLeg.visible = model.leftLeg.visible = false;
        if (model instanceof net.minecraft.client.model.PlayerModel<?> player) {
            player.rightPants.visible = player.leftPants.visible = false;
        }
        return new float[]{legs[1], legs[3], 0, 0, 0};
    }

    /** Sat: all of it lower (as far as its legs, folded, let it down). */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onRenderLivingPre(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity entity = event.getEntity();
        if (event.isCanceled() || !(entity instanceof Player) || DefeatClient.of(entity) != null) {
            return;
        }
        float a = amount(entity, event.getPartialTick());
        if (a <= 0) {
            return;
        }
        event.getPoseStack().pushPose();
        event.getPoseStack().translate(0, -DefeatClient.drop(legs(a, 0)), 0);
        LOWERED.add(entity.getId());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderLivingPost(RenderLivingEvent.Post<?, ?> event) {
        if (LOWERED.remove(event.getEntity().getId())) {
            event.getPoseStack().popPose();
        }
    }

    /** Its own eyes lower as it sits (back up as it gets up, the camera easing back after). */
    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getCameraEntity() != mc.player || DefeatClient.of(mc.player) != null) {
            return;
        }
        float a = amount(mc.player, event.getPartialTick().getGameTimeDeltaPartialTick(false));
        if (a <= 0) {
            return;
        }
        float eye = mc.player.getEyeHeight() - DefeatClient.drop(legs(a, 0));
        com.omori.omorimod.mixin.client.CameraAccessor camera = (com.omori.omorimod.mixin.client.CameraAccessor) mc.gameRenderer.getMainCamera();
        camera.omori$setEyeHeight(eye);
        camera.omori$setEyeHeightOld(eye);
    }

    /**
     * Its own player moving (or jumping, crouching): up at once; and still until it is up (a moment: UP_TICKS), not off
     * along the floor sat down or half up (the user's: "las animaciones estan conservando los imputs de movimientos del
     * jugador lo que bugea las animaciones").
     */
    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        Seat seat = SEATS.get(event.getEntity().getId());
        Input in = event.getInput();
        if (seat == null) {
            return;
        }
        if (seat.down && (in.forwardImpulse != 0 || in.leftImpulse != 0 || in.jumping || in.shiftKeyDown)) {
            seat.down = false;
        }
        if (seat.amount > 0 || seat.amountO > 0) {
            in.forwardImpulse = 0;
            in.leftImpulse = 0;
            in.up = in.down = in.left = in.right = false;
            in.jumping = false;
            in.shiftKeyDown = false;
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            SEATS.clear();
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        SEATS.entrySet().removeIf(e -> {
            Seat seat = e.getValue();
            seat.amountO = seat.amount;
            seat.amount = seat.down ? Math.min(1, seat.amount + 1 / DOWN_TICKS) : Math.max(0, seat.amount - 1 / UP_TICKS);
            // (Up again, or gone from sight: forgotten; told again if it is still sat when it is back.)
            return !seat.down && seat.amount <= 0 && seat.amountO <= 0 || mc.level.getEntity(e.getKey()) == null;
        });
    }
}
