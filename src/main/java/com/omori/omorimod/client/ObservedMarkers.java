package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.network.ObservedPayload;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import org.joml.Matrix4f;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * OMORI's eye over OBSERVED entities, for omori players: OBSERVE's animation looping silently, upright, above the
 * health bar, until the effect ends.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class ObservedMarkers {

    /** OBSERVE's animation (Observe_(Omori).gif: the eye opens, looks around, closes), looping. */
    private static final ResourceLocation EYE = OmoriSprites.rl("textures/effect/observe.png");
    private static final int FRAME_W = 140, FRAME_H = 127;
    private static final long[] FRAME_MS = {160, 160, 240, 80, 80, 80, 80, 80, 80, 160, 160, 80, 160};
    private static final long LOOP_MS = Arrays.stream(FRAME_MS).sum();
    /** Blocks per frame pixel (the open eye, 128 pixels, is 0.45 blocks wide), and the height of the middle of the
     * frame above the head (clear of the health bar). */
    private static final float SCALE = 0.45F / 128, CENTER_ABOVE_HEAD = 0.95F;

    /** Entity id -> when it stops being observed (client clock). Only touched on the client main thread. */
    private static final Map<Integer, Long> OBSERVED_UNTIL = new HashMap<>();

    static {
        ObservedPayload.clientHandler = payload -> {
            if (payload.ticks() <= 0) {
                OBSERVED_UNTIL.remove(payload.entityId());
            } else {
                OBSERVED_UNTIL.put(payload.entityId(), Util.getMillis() + payload.ticks() * 50L);
            }
        };
    }

    private ObservedMarkers() {
    }

    /** Loads this class at startup, so the payload handler above is set before anything is observed. */
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
    }

    public static boolean isObserved(int entityId) {
        Long until = OBSERVED_UNTIL.get(entityId);
        return until != null && until > Util.getMillis();
    }

    /** How high over the top of its head its eye reaches (blocks). */
    static final float TOP = CENTER_ABOVE_HEAD + FRAME_H * SCALE / 2;

    /** Whether this client's player sees its eye over that one now: an omori player, of another that is OBSERVED. */
    static boolean shown(LivingEntity entity) {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && entity != mc.player && isObserved(entity.getId()) && ClassUtil.hasClass(mc.player, OmoriClassRules.OMORI);
    }

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Post<?, ?> event) {
        Minecraft mc = Minecraft.getInstance();
        LivingEntity entity = event.getEntity();
        if (!shown(entity)) {
            return;
        }
        // Each entity's eye loops on its own phase, so a group doesn't blink in sync.
        long time = Math.floorMod(Util.getMillis() + entity.getId() * 137L, LOOP_MS);
        int frame = 0;
        while (time >= FRAME_MS[frame]) {
            time -= FRAME_MS[frame++];
        }
        float width = FRAME_W * SCALE, height = FRAME_H * SCALE;
        float v0 = (float) frame / FRAME_MS.length, v1 = (float) (frame + 1) / FRAME_MS.length;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        // (Over most: over its head. Over ABBI: over what of her is before one's eyes.)
        DrawnOver.Spot spot = DrawnOver.of(entity, event.getPartialTick(), true);
        pose.translate(spot.from().x, spot.from().y + spot.top() + CENTER_ABOVE_HEAD - height / 2, spot.from().z);
        Vec3 toCamera = mc.gameRenderer.getMainCamera().getPosition().subtract(entity.getPosition(event.getPartialTick()).add(spot.from()));
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(toCamera.x, toCamera.z)));
        Matrix4f matrix = pose.last().pose();
        VertexConsumer consumer = event.getMultiBufferSource().getBuffer(RenderType.text(EYE));
        int light = SpriteSink.FULL_BRIGHT;
        consumer.addVertex(matrix, -width / 2, height, 0).setColor(0xFFFFFFFF).setUv(0, v0).setLight(light);
        consumer.addVertex(matrix, -width / 2, 0, 0).setColor(0xFFFFFFFF).setUv(0, v1).setLight(light);
        consumer.addVertex(matrix, width / 2, 0, 0).setColor(0xFFFFFFFF).setUv(1, v1).setLight(light);
        consumer.addVertex(matrix, width / 2, height, 0).setColor(0xFFFFFFFF).setUv(1, v0).setLight(light);
        pose.popPose();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        long now = Util.getMillis();
        OBSERVED_UNTIL.values().removeIf(until -> until <= now);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        OBSERVED_UNTIL.clear();
    }
}
