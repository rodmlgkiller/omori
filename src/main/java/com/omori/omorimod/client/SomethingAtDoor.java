package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.SomethingAtDoorPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

/**
 * The OMORI that escaped to WHITE SPACE coming near its way back (battle/WhiteDoorEntity): SOMETHING stands in the
 * doorway, the camera shakes, its sound; only for that OMORI (nobody else is told). WhiteDoorRenderer draws it.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class SomethingAtDoor {

    /** Its battle drawing (73 x 233), as "Mari?"'s SOMETHING. */
    private static final ResourceLocation SOMETHING = OmoriSprites.rl("textures/entity/mari_something.png");
    /** Coming, staying, going (milliseconds). */
    private static final long IN_MS = 150, STAY_MS = 1300, OUT_MS = 450;
    /** As tall as the doorway (2 blocks), a little in front of it. */
    private static final float HEIGHT = 1.95F, WIDTH = HEIGHT * 73 / 233F, IN_FRONT = 0.08F;

    /** Door entity id -> when it showed up. */
    private static final Map<Integer, Long> SHOWN = new HashMap<>();

    static {
        SomethingAtDoorPayload.clientHandler = SomethingAtDoor::show;
    }

    private SomethingAtDoor() {
    }

    /** (Loads the class, so the payload's handler is set.) */
    public static void init0() {
    }

    private static void show(int doorId) {
        Minecraft mc = Minecraft.getInstance();
        SHOWN.put(doorId, Util.getMillis());
        CameraShake.shake(700, 50, 1.6F, true);
        Entity door = mc.level == null ? null : mc.level.getEntity(doorId);
        if (door != null) {
            mc.level.playLocalSound(door.getX(), door.getY() + 1, door.getZ(), ModSounds.DEFEAT_SOMETHING.get(), SoundSource.HOSTILE, 1, 1, false);
        }
    }

    /** For tests: whether SOMETHING stands in door {@code doorId} now. */
    public static boolean showing(int doorId) {
        return alpha(doorId) > 0;
    }

    static float alpha(int doorId) {
        Long at = SHOWN.get(doorId);
        if (at == null) {
            return 0;
        }
        long since = Util.getMillis() - at;
        if (since >= IN_MS + STAY_MS + OUT_MS) {
            SHOWN.remove(doorId);
            return 0;
        }
        return Math.min(Mth.clamp(since / (float) IN_MS, 0, 1), 1 - Mth.clamp((since - IN_MS - STAY_MS) / (float) OUT_MS, 0, 1));
    }

    /**
     * WhiteDoorRenderer, in the door's own frame (its bottom middle at the origin, its front towards +z): SOMETHING in its
     * doorway, upright.
     */
    static void draw(int doorId, PoseStack pose, MultiBufferSource buffers) {
        float alpha = alpha(doorId);
        if (alpha <= 0) {
            return;
        }
        // A little shaking as it stands there.
        float jitter = Mth.sin(Util.getMillis() * 0.09F) * 0.012F;
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(SOMETHING));
        Matrix4f m = pose.last().pose();
        int color = Math.round(alpha * 255) << 24 | 0xFFFFFF;
        float x0 = -WIDTH / 2 + jitter, x1 = WIDTH / 2 + jitter;
        vertex(consumer, pose, m, x0, HEIGHT, 0, 0, color);
        vertex(consumer, pose, m, x0, 0, 0, 1, color);
        vertex(consumer, pose, m, x1, 0, 1, 1, color);
        vertex(consumer, pose, m, x1, HEIGHT, 1, 0, color);
    }

    private static void vertex(VertexConsumer consumer, PoseStack pose, Matrix4f m, float x, float y, float u, float v, int color) {
        consumer.addVertex(m, x, y, IN_FRONT).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 0, 1);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        SHOWN.clear();
    }
}
