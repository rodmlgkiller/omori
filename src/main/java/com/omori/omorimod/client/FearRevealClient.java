package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.FearRevealPayload;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

/**
 * A fear showing itself (fear/FearArena), seen through OMORI's eyes: nothing of the player's to do (CinematicScreen);
 * the head turned to it (FearRevealPayload: when, how fast), kept on it as it comes; the scare (the screen shaking).
 * The fear of heights: a noise behind, then round and up the stairs to it. The fear of spiders: up into the dark, it
 * dropping out of it; or round to it, come down behind.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class FearRevealClient {

    private static int fearId = -1, ticks, turnFrom, turnTicks, scareAt;
    private static long startMs;
    private static float fromYaw, fromPitch;
    private static boolean scared;

    static {
        FearRevealPayload.clientHandler = FearRevealClient::start;
    }

    private FearRevealClient() {
    }

    /** (Loads the class, so the payload's handler is set.) */
    public static void init0() {
    }

    /** For tests: whether it is being shown right now. */
    public static boolean playing() {
        return fearId >= 0;
    }

    private static void start(FearRevealPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        fearId = payload.fearId();
        ticks = payload.ticks();
        turnFrom = payload.turnFrom();
        turnTicks = Math.max(1, payload.turnTicks());
        scareAt = payload.scareAt();
        startMs = Util.getMillis();
        fromYaw = mc.player.getYRot();
        fromPitch = mc.player.getXRot();
        scared = false;
        mc.setScreen(new CinematicScreen());
    }

    private static void stop() {
        fearId = -1;
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof CinematicScreen) {
            mc.setScreen(null);
        }
    }

    @SubscribeEvent
    public static void onFrame(RenderFrameEvent.Pre event) {
        if (fearId < 0) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        float t = (Util.getMillis() - startMs) / 50F;
        if (player == null || mc.level == null || t >= ticks) {
            stop();
            return;
        }
        Entity fear = mc.level.getEntity(fearId);
        if (fear == null) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        Vec3 eye = player.getEyePosition(partial), at = fear.getPosition(partial).add(0, fear.getBbHeight() * 0.45, 0);
        double dx = at.x - eye.x, dy = at.y - eye.y, dz = at.z - eye.z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)), pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        float k = Mth.clamp((t - turnFrom) / turnTicks, 0, 1);
        k = k * k * (3 - 2 * k);
        float lookYaw = fromYaw + Mth.wrapDegrees(yaw - fromYaw) * k, lookPitch = Mth.lerp(k, fromPitch, pitch);
        player.setYRot(lookYaw);
        player.setXRot(lookPitch);
        player.yRotO = lookYaw;
        player.xRotO = lookPitch;
        player.setYHeadRot(lookYaw);
        player.yHeadRotO = lookYaw;
        if (!scared && scareAt >= 0 && t >= scareAt) {
            scared = true;
            CameraShake.shake(600, 45, 1.4F, true);
        }
    }
}
