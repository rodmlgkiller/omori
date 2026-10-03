package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.SlashPayload;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

/**
 * OMORI's knife slash (the battle "Attack" animation, 4 frames of 80 ms): drawn over the entity that was struck, for
 * everyone who sees it, and over the whole screen of a player who is struck while in first person.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class SlashEffects {

    private static final ResourceLocation TEXTURE = OmoriSprites.rl("textures/effect/slash.png");
    private static final ResourceLocation LAYER_ID = OmoriSprites.rl("slash");
    /** textures/effect/slash.png: 4 frames of 174x294 stacked vertically. */
    private static final int FRAME_W = 174, FRAME_H = 294, FRAMES = 4;
    private static final long FRAME_MS = 80;
    /** The slash is this tall compared with the struck entity (at least 1 block). */
    private static final float HEIGHT_PER_ENTITY_HEIGHT = 0.9F;
    /** On the struck player's screen: this share of the screen height. */
    private static final float SCREEN_HEIGHT_SHARE = 0.6F;

    /** Entity id -> when its slash started. Only touched on the client main thread. */
    private static final Map<Integer, Long> ACTIVE = new HashMap<>();

    static {
        SlashPayload.clientHandler = entityId -> ACTIVE.put(entityId, Util.getMillis());
    }

    private SlashEffects() {
    }

    /** Current frame of the entity's slash, or -1 if it has none. */
    private static int frame(int entityId) {
        Long start = ACTIVE.get(entityId);
        if (start == null) {
            return -1;
        }
        long frame = (Util.getMillis() - start) / FRAME_MS;
        return frame < FRAMES ? (int) frame : -1;
    }

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity entity = event.getEntity();
        int frame = frame(entity.getId());
        if (frame < 0) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(0, entity.getBbHeight() * 0.55, 0);
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        // Slightly in front of the entity, towards the camera, so the body doesn't hide it.
        pose.translate(0, 0, entity.getBbWidth() * 0.7);
        float scale = Math.max(1, entity.getBbHeight()) * HEIGHT_PER_ENTITY_HEIGHT / FRAME_H;
        pose.scale(scale, -scale, scale);

        Matrix4f matrix = pose.last().pose();
        VertexConsumer consumer = event.getMultiBufferSource().getBuffer(RenderType.text(TEXTURE));
        float x0 = -FRAME_W / 2F, x1 = FRAME_W / 2F, y0 = -FRAME_H / 2F, y1 = FRAME_H / 2F;
        float v0 = (float) frame / FRAMES, v1 = (float) (frame + 1) / FRAMES;
        int light = SpriteSink.FULL_BRIGHT;
        consumer.addVertex(matrix, x0, y0, 0).setColor(0xFFFFFFFF).setUv(0, v0).setLight(light);
        consumer.addVertex(matrix, x0, y1, 0).setColor(0xFFFFFFFF).setUv(0, v1).setLight(light);
        consumer.addVertex(matrix, x1, y1, 0).setColor(0xFFFFFFFF).setUv(1, v1).setLight(light);
        consumer.addVertex(matrix, x1, y0, 0).setColor(0xFFFFFFFF).setUv(1, v0).setLight(light);
        pose.popPose();
    }

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerBelow(VanillaGuiLayers.CHAT, LAYER_ID, SlashEffects::renderOnScreen);
    }

    /** The local player was struck: the slash crosses its own screen, as if seen from its eyes. */
    private static void renderOnScreen(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.options.getCameraType().isFirstPerson()) {
            return;
        }
        int frame = frame(mc.player.getId());
        if (frame < 0) {
            return;
        }
        int height = Math.round(graphics.guiHeight() * SCREEN_HEIGHT_SHARE);
        int width = Math.round(height * (float) FRAME_W / FRAME_H);
        int x = (graphics.guiWidth() - width) / 2, y = (graphics.guiHeight() - height) / 2;
        RenderSystem.enableBlend();
        graphics.blit(TEXTURE, x, y, width, height, 0, frame * FRAME_H, FRAME_W, FRAME_H, FRAME_W, FRAME_H * FRAMES);
        RenderSystem.disableBlend();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        long now = Util.getMillis();
        ACTIVE.values().removeIf(start -> now - start >= FRAME_MS * FRAMES);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ACTIVE.clear();
    }
}
