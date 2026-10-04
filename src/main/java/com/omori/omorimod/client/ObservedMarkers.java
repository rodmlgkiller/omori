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

import java.util.HashMap;
import java.util.Map;

/** OMORI's eye over OBSERVED entities, for omori players: upright, above the health bar, until the effect ends. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class ObservedMarkers {

    /** OBSERVE's open eye (Observe_(Omori).gif, 3rd frame). */
    private static final ResourceLocation EYE = OmoriSprites.rl("textures/effect/observed_eye.png");
    private static final int EYE_W = 128, EYE_H = 60;
    /** Width in blocks, and the gap between the top of the head and the eye (clear of the health bar). */
    private static final float WIDTH = 0.45F, GAP = 0.85F;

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

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Post<?, ?> event) {
        Minecraft mc = Minecraft.getInstance();
        LivingEntity entity = event.getEntity();
        if (mc.player == null || entity == mc.player || !isObserved(entity.getId())
                || !ClassUtil.hasClass(mc.player, OmoriClassRules.OMORI)) {
            return;
        }
        float width = WIDTH, height = width * EYE_H / EYE_W;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(0, entity.getBbHeight() + GAP, 0);
        Vec3 toCamera = mc.gameRenderer.getMainCamera().getPosition().subtract(entity.getPosition(event.getPartialTick()));
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(toCamera.x, toCamera.z)));
        Matrix4f matrix = pose.last().pose();
        VertexConsumer consumer = event.getMultiBufferSource().getBuffer(RenderType.text(EYE));
        int light = SpriteSink.FULL_BRIGHT;
        consumer.addVertex(matrix, -width / 2, height, 0).setColor(0xFFFFFFFF).setUv(0, 0).setLight(light);
        consumer.addVertex(matrix, -width / 2, 0, 0).setColor(0xFFFFFFFF).setUv(0, 1).setLight(light);
        consumer.addVertex(matrix, width / 2, 0, 0).setColor(0xFFFFFFFF).setUv(1, 1).setLight(light);
        consumer.addVertex(matrix, width / 2, height, 0).setColor(0xFFFFFFFF).setUv(1, 0).setLight(light);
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
