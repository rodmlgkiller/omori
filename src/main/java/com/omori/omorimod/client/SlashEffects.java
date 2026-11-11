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

import java.util.ArrayList;
import java.util.List;

/**
 * OMORI's knife slash (the battle "Attack" animation, 4 frames of 80 ms): drawn over the entity that was struck, for
 * everyone who sees it, and over the whole screen of a player who is struck while in first person. What is white in it
 * is red when it was the RED KNIFE's (KnifeKind#slashTint).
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

    /** One slash on one entity. Several can play on the same entity at once (fast hits stack, they don't restart). */
    private record Slash(int entityId, long start, int tint) {

        /** Current frame, or -1 once it is over. */
        int frame(long now) {
            long frame = (now - start) / FRAME_MS;
            return frame < FRAMES ? (int) frame : -1;
        }
    }

    /** Only touched on the client main thread. */
    private static final List<Slash> ACTIVE = new ArrayList<>();

    static {
        SlashPayload.clientHandler = payload -> ACTIVE.add(new Slash(payload.entityId(), Util.getMillis(),
                com.omori.omorimod.item.KnifeKind.byOrdinal(payload.knife()).slashTint()));
    }

    private SlashEffects() {
    }

    /** For tests: the colours of the slashes on that one now (what their white is drawn as). */
    public static List<Integer> tintsOn(int entityId) {
        long now = Util.getMillis();
        List<Integer> tints = new ArrayList<>();
        for (Slash slash : ACTIVE) {
            if (slash.entityId == entityId && slash.frame(now) >= 0) {
                tints.add(slash.tint);
            }
        }
        return tints;
    }

    /** When the last slash still on that one began (Util.getMillis), or -1: none on it now. */
    static long lastOn(int entityId) {
        long now = Util.getMillis(), last = -1;
        for (Slash slash : ACTIVE) {
            if (slash.entityId == entityId && slash.frame(now) >= 0) {
                last = Math.max(last, slash.start);
            }
        }
        return last;
    }

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity entity = event.getEntity();
        long now = Util.getMillis();
        for (Slash slash : ACTIVE) {
            int frame = slash.frame(now);
            if (slash.entityId == entity.getId() && frame >= 0) {
                drawInWorld(event, entity, frame, slash.tint);
            }
        }
    }

    private static void drawInWorld(RenderLivingEvent.Post<?, ?> event, LivingEntity entity, int frame, int tint) {
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        // (Over most: by its hitbox. Over ABBI: in front of what of her was struck.)
        DrawnOver.Spot spot = DrawnOver.of(entity, event.getPartialTick());
        pose.translate(spot.from().x, spot.from().y + spot.tall() * 0.55, spot.from().z);
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        // Slightly in front of the entity, towards the camera, so the body doesn't hide it.
        pose.translate(0, 0, spot.wide() * 0.7);
        float scale = Math.max(1, spot.tall()) * HEIGHT_PER_ENTITY_HEIGHT / FRAME_H;
        pose.scale(scale, -scale, scale);

        Matrix4f matrix = pose.last().pose();
        VertexConsumer consumer = event.getMultiBufferSource().getBuffer(RenderType.text(TEXTURE));
        float x0 = -FRAME_W / 2F, x1 = FRAME_W / 2F, y0 = -FRAME_H / 2F, y1 = FRAME_H / 2F;
        float v0 = (float) frame / FRAMES, v1 = (float) (frame + 1) / FRAMES;
        int light = SpriteSink.FULL_BRIGHT;
        consumer.addVertex(matrix, x0, y0, 0).setColor(tint).setUv(0, v0).setLight(light);
        consumer.addVertex(matrix, x0, y1, 0).setColor(tint).setUv(0, v1).setLight(light);
        consumer.addVertex(matrix, x1, y1, 0).setColor(tint).setUv(1, v1).setLight(light);
        consumer.addVertex(matrix, x1, y0, 0).setColor(tint).setUv(1, v0).setLight(light);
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
        long now = Util.getMillis();
        for (Slash slash : ACTIVE) {
            int frame = slash.frame(now);
            if (slash.entityId != mc.player.getId() || frame < 0) {
                continue;
            }
            int height = Math.round(graphics.guiHeight() * SCREEN_HEIGHT_SHARE);
            int width = Math.round(height * (float) FRAME_W / FRAME_H);
            int x = (graphics.guiWidth() - width) / 2, y = (graphics.guiHeight() - height) / 2;
            RenderSystem.enableBlend();
            graphics.setColor((slash.tint >> 16 & 255) / 255F, (slash.tint >> 8 & 255) / 255F, (slash.tint & 255) / 255F, 1);
            graphics.blit(TEXTURE, x, y, width, height, 0, frame * FRAME_H, FRAME_W, FRAME_H, FRAME_W, FRAME_H * FRAMES);
            graphics.setColor(1, 1, 1, 1);
            RenderSystem.disableBlend();
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        long now = Util.getMillis();
        ACTIVE.removeIf(slash -> slash.frame(now) < 0);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ACTIVE.clear();
    }
}
