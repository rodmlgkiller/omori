package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.StrangerPlayer;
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
 * STRANGER sending its tulips (stranger/Tulips), turned the way they will go: its free hand drawn back and out to its
 * side; then it dips and sweeps it low across before it, that way, the shears held back; held there as the first row is
 * marked; and up again.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class StrangerSweepPose {

    /** Ticks after the call: drawn back by; swept through by; held till; up again by. */
    private static final float BACK = 6, SWEPT = 11, HELD = 17, UP = 24;

    private static long ticks, began = Long.MIN_VALUE / 2;
    /** The poses pushed lower as they render, to be popped after. */
    private static final List<Entity> LOWERED = new ArrayList<>();

    private StrangerSweepPose() {
    }

    /** It starts now (client/stranger/TulipsRenderer). */
    public static void sweep() {
        began = ticks;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) {
            return;
        }
        ticks++;
        // Its body square to the way they go, as its head is.
        var stranger = mc.level == null ? null : mc.level.getPlayerByUUID(StrangerPlayer.ID);
        if (stranger != null && time(stranger, 0) >= 0) {
            stranger.yBodyRot = stranger.yBodyRotO = stranger.yHeadRot;
        }
    }

    static boolean acting(Entity entity) {
        return time(entity, 0) >= 0;
    }

    /** For tests: how far swept through STRANGER shows (0..1). */
    public static float sweptForTests() {
        var mc = Minecraft.getInstance();
        var stranger = mc.level == null ? null : mc.level.getPlayerByUUID(StrangerPlayer.ID);
        float t = stranger == null ? -1 : time(stranger, 0);
        return t < 0 ? 0 : swept(t);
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

    private static float drawn(float t) {
        return ease(t / BACK) * (1 - ease((t - BACK) / (SWEPT - BACK)));
    }

    private static float swept(float t) {
        return ease((t - BACK) / (SWEPT - BACK)) * (1 - ease((t - HELD) / (UP - HELD)));
    }

    /** Its legs at {@code t} (DefeatClient#legs' order): a dip, as it sweeps. */
    private static float[] legs(float t) {
        float dip = swept(t) + 0.4F * drawn(t);
        return new float[]{-0.3F * dip, 0.65F * dip, -0.55F * dip, 0.8F * dip};
    }

    /** Its pose (DefeatClient's chain): its knees' bends, or null. */
    static float[] pose(HumanoidModel<?> model, LivingEntity entity, float ageInTicks) {
        float t = time(entity, ageInTicks - entity.tickCount);
        if (t < 0) {
            return null;
        }
        return StrangerDuelClient.outOfWeary(model, entity, ageInTicks, Mth.clamp(drawn(t) + swept(t), 0, 1), () -> sweeping(model, t));
    }

    private static float[] sweeping(HumanoidModel<?> model, float t) {
        float back = drawn(t), out = swept(t), rest = 1 - back - out;
        // The free hand (the shears are in its left): back and out to the side, then low across before it.
        model.rightArm.xRot = model.rightArm.xRot * rest + 0.55F * back - 0.95F * out;
        model.rightArm.yRot = model.rightArm.yRot * rest + 0.35F * back - 0.3F * out;
        model.rightArm.zRot = model.rightArm.zRot * rest + 1.45F * back + 0.1F * out;
        model.leftArm.xRot = model.leftArm.xRot * rest - 0.2F * back + 0.45F * out;
        model.leftArm.zRot = model.leftArm.zRot * rest - 0.12F * back - 0.3F * out;
        DefeatClient.bend(model, 0.12F * back + 0.38F * out);
        model.body.yRot = 0.25F * back - 0.2F * out;
        model.head.xRot = model.head.xRot * (1 - out) + 0.3F * out;
        float[] legs = legs(t);
        model.rightLeg.xRot = legs[0];
        model.leftLeg.xRot = legs[2];
        model.rightLeg.yRot = model.leftLeg.yRot = 0;
        model.hat.copyFrom(model.head);
        model.rightLeg.visible = model.leftLeg.visible = false;
        if (model instanceof PlayerModel<?> player) {
            player.rightPants.visible = player.leftPants.visible = false;
        }
        return new float[]{legs[1], legs[3], 0, 0, 0};
    }

    /** Dipped: the whole of it lower. */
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
