package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.SkillAnimationPayload;
import com.omori.omorimod.skill.Skill;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

/**
 * Skill animations from OMORI (SAD POEM's book...): over the caster's own battle portrait, and above the caster's
 * head for everyone who sees it, upright (it only turns around the vertical axis to face the camera).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class SkillAnimations {

    /** A vertical strip of equal frames. */
    private record Animation(ResourceLocation texture, int frameW, int frameH, int frames, long frameMs) {

        long durationMs() {
            return frames * frameMs;
        }
    }

    /** SAD POEM: OMORI's book (omori.fandom.com, Sad_Poem_(Omori).gif) cropped to the book, 34 frames of 80 ms. */
    private static final Animation SAD_POEM = new Animation(OmoriSprites.rl("textures/effect/sad_poem.png"), 100, 54, 34, 80);

    /** Width of the animation above an entity, in blocks, and its gap above the head (clear of the health bar). */
    private static final float WORLD_WIDTH = 1.0F, WORLD_GAP = 0.65F;
    /** On the portrait: share of the window width, and space left below it. */
    private static final float PORTRAIT_WIDTH_SHARE = 0.9F;
    private static final int PORTRAIT_BOTTOM_MARGIN = 6;

    private record Playing(Animation animation, long start) {
    }

    /** Caster entity id -> what it is casting. Only touched on the client main thread. */
    private static final Map<Integer, Playing> ACTIVE = new HashMap<>();

    static {
        SkillAnimationPayload.clientHandler = payload -> {
            Animation animation = animationOf(Skill.byId(payload.skillId()));
            if (animation != null) {
                ACTIVE.put(payload.casterId(), new Playing(animation, Util.getMillis()));
            }
        };
    }

    private SkillAnimations() {
    }

    @Nullable
    private static Animation animationOf(@Nullable Skill skill) {
        if (skill == null) {
            return null;
        }
        return switch (skill) {
            case SAD_POEM -> SAD_POEM;
        };
    }

    /** Current frame of the entity's skill animation, or -1. */
    private static int frame(Playing playing) {
        long frame = (Util.getMillis() - playing.start) / playing.animation.frameMs;
        return frame < playing.animation.frames ? (int) frame : -1;
    }

    /** Over the omori player's own portrait, inside its face window (GUI units of the portrait's pixels). */
    static void drawOnPortrait(GuiGraphics graphics, int entityId, int x, int y, int w, int h) {
        Playing playing = ACTIVE.get(entityId);
        int frame = playing == null ? -1 : frame(playing);
        if (frame < 0) {
            return;
        }
        Animation animation = playing.animation;
        int width = Math.round(w * PORTRAIT_WIDTH_SHARE);
        int height = Math.round(width * (float) animation.frameH / animation.frameW);
        RenderSystem.enableBlend();
        graphics.blit(animation.texture, x + (w - width) / 2, y + h - PORTRAIT_BOTTOM_MARGIN - height, width, height,
                0, frame * animation.frameH, animation.frameW, animation.frameH,
                animation.frameW, animation.frameH * animation.frames);
    }

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity entity = event.getEntity();
        Playing playing = ACTIVE.get(entity.getId());
        int frame = playing == null ? -1 : frame(playing);
        if (frame < 0) {
            return;
        }
        Animation animation = playing.animation;
        float width = WORLD_WIDTH, height = width * animation.frameH / animation.frameW;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(0, entity.getBbHeight() + WORLD_GAP, 0);
        // Upright: turns around the vertical axis only, towards the camera.
        Vec3 toCamera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()
                .subtract(entity.getPosition(event.getPartialTick()));
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(toCamera.x, toCamera.z)));
        Matrix4f matrix = pose.last().pose();
        VertexConsumer consumer = event.getMultiBufferSource().getBuffer(RenderType.text(animation.texture));
        float x0 = -width / 2, x1 = width / 2;
        float v0 = (float) frame / animation.frames, v1 = (float) (frame + 1) / animation.frames;
        int light = SpriteSink.FULL_BRIGHT;
        // Texture row 0 is the top of the frame.
        consumer.addVertex(matrix, x0, height, 0).setColor(0xFFFFFFFF).setUv(0, v0).setLight(light);
        consumer.addVertex(matrix, x0, 0, 0).setColor(0xFFFFFFFF).setUv(0, v1).setLight(light);
        consumer.addVertex(matrix, x1, 0, 0).setColor(0xFFFFFFFF).setUv(1, v1).setLight(light);
        consumer.addVertex(matrix, x1, height, 0).setColor(0xFFFFFFFF).setUv(1, v0).setLight(light);
        pose.popPose();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        long now = Util.getMillis();
        ACTIVE.values().removeIf(playing -> now - playing.start >= playing.animation.durationMs());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ACTIVE.clear();
    }
}
