package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.StrangerPlayer;
import com.omori.omorimod.stranger.Gladius;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * STRANGER driving its shears into the boards for its GLADIUS (stranger/Gladius): them raised over its head in both
 * hands, its back arched; driven down as it drops onto its right knee, bent over them; held; and up again.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class StrangerStabPose {

    /** Ticks after the call: raised by; driven in by; held till; up again by. */
    private static final float RAISED = Gladius.STABS - 2, IN = Gladius.STABS + 1, HELD = Gladius.STABS + 14, UP = Gladius.STABS + 22;

    private static long ticks, began = Long.MIN_VALUE / 2;
    /** The poses pushed lower as they render, to be popped after. */
    private static final List<Entity> LOWERED = new ArrayList<>();

    private StrangerStabPose() {
    }

    /** It starts now (client/stranger/GladiusRenderer). */
    public static void stab() {
        began = ticks;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) {
            return;
        }
        ticks++;
        // Its body square to the corridor, as its head is (a player's body only follows its head past 50 degrees).
        var stranger = mc.level == null ? null : mc.level.getPlayerByUUID(StrangerPlayer.ID);
        if (stranger != null && time(stranger, 0) >= 0) {
            stranger.yBodyRot = stranger.yBodyRotO = stranger.yHeadRot;
        }
    }

    static boolean acting(Entity entity) {
        return time(entity, 0) >= 0;
    }

    /** For tests: how far driven in STRANGER shows (0..1). */
    public static float drivenForTests() {
        var mc = Minecraft.getInstance();
        var stranger = mc.level == null ? null : mc.level.getPlayerByUUID(StrangerPlayer.ID);
        float t = stranger == null ? -1 : time(stranger, 0);
        return t < 0 ? 0 : driven(t);
    }

    private static float time(Entity entity, float partial) {
        if (!StrangerPlayer.is(entity.getUUID())) {
            return -1;
        }
        float t = ticks - began + partial;
        return t >= 0 && t < UP ? t : -1;
    }

    private static float ease(float x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    private static float driven(float t) {
        return ease((t - RAISED) / (IN - RAISED)) * (1 - ease((t - HELD) / (UP - HELD)));
    }

    /** Its legs at {@code t} (DefeatClient#legs' order): down on its right knee as the blade goes in. */
    private static float[] legs(float t) {
        float down = driven(t);
        return new float[]{down * DefeatClient.KNEEL_BACK_THIGH, down * DefeatClient.KNEEL_BACK_KNEE,
                down * DefeatClient.KNEEL_FRONT_THIGH, down * DefeatClient.KNEEL_FRONT_KNEE};
    }

    /** Its pose (DefeatClient's chain): its knees' and elbows' bends, or null. */
    static float[] pose(HumanoidModel<?> model, LivingEntity entity, float ageInTicks) {
        float t = time(entity, ageInTicks - entity.tickCount);
        if (t < 0) {
            return null;
        }
        float raised = ease(t / RAISED) * (1 - ease((t - RAISED) / (IN - RAISED)));
        return StrangerDuelClient.outOfWeary(model, entity, ageInTicks, Mth.clamp(raised + driven(t), 0, 1), () -> stabbing(model, t));
    }

    private static float[] stabbing(HumanoidModel<?> model, float t) {
        float raised = ease(t / RAISED) * (1 - ease((t - RAISED) / (IN - RAISED))), down = driven(t);
        float shake = down * Math.max(0, 1 - (t - IN) / 5) * Mth.sin(t * 2.6F) * 0.06F;
        // Over its head, then down in front of it, low.
        float x = -2.85F * raised - 0.75F * down + shake;
        model.leftArm.xRot = x + model.leftArm.xRot * (1 - raised - down);
        model.rightArm.xRot = x + model.rightArm.xRot * (1 - raised - down);
        model.leftArm.yRot = 0.45F * (raised + down);
        model.rightArm.yRot = -0.45F * (raised + down);
        model.leftArm.zRot *= 1 - raised - down;
        model.rightArm.zRot *= 1 - raised - down;
        DefeatClient.bend(model, 0.8F * down - 0.18F * raised + shake);
        model.head.xRot = model.head.xRot * (1 - down) + 0.55F * down;
        float[] legs = legs(t);
        model.rightLeg.xRot = legs[0];
        model.leftLeg.xRot = legs[2];
        model.rightLeg.yRot = model.leftLeg.yRot = 0;
        model.rightLeg.zRot = 0.06F * down;
        model.leftLeg.zRot = -0.06F * down;
        model.hat.copyFrom(model.head);
        model.rightLeg.visible = model.leftLeg.visible = false;
        if (model instanceof PlayerModel<?> player) {
            player.rightPants.visible = player.leftPants.visible = false;
        }
        return new float[]{legs[1], legs[3], 0, 0, 0};
    }

    /** Down on its knee: the whole of it lower. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderPre(RenderLivingEvent.Pre<?, ?> event) {
        float t = time(event.getEntity(), event.getPartialTick());
        if (t < 0 || event.isCanceled()) {
            return;
        }
        event.getPoseStack().pushPose();
        event.getPoseStack().translate(0, -DefeatClient.drop(legs(t)), 0);
        LOWERED.add(event.getEntity());
    }

    @SubscribeEvent
    public static void onRenderPost(RenderLivingEvent.Post<?, ?> event) {
        if (LOWERED.remove(event.getEntity())) {
            event.getPoseStack().popPose();
        }
    }
}
