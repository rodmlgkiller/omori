package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.SkillAnimationPayload;
import com.omori.omorimod.skill.Skill;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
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
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Skill animations from OMORI, always upright (they only turn around the vertical axis to face the camera):
 * <ul>
 *     <li>On the caster (SAD POEM's book): above its head, and over the caster's own battle portrait.</li>
 *     <li>On the target (STAB's knife): across its body, and over the whole screen of a player that is the target,
 *     while in first person.</li>
 * </ul>
 * Several animations on the same entity play at the same time instead of restarting each other.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class SkillAnimations {

    /** A vertical strip of equal-sized frames, each with its own duration (like the GIFs they come from). */
    private record Animation(ResourceLocation texture, int frameW, int frameH, long[] frameMs, boolean onTarget) {

        int frames() {
            return frameMs.length;
        }

        long durationMs() {
            long total = 0;
            for (long ms : frameMs) {
                total += ms;
            }
            return total;
        }

        /** Frame shown {@code elapsed} ms after the start, or -1 once it is over. */
        int frameAt(long elapsed) {
            for (int frame = 0; frame < frameMs.length; frame++) {
                elapsed -= frameMs[frame];
                if (elapsed < 0) {
                    return frame;
                }
            }
            return -1;
        }
    }

    private static long[] repeat(long ms, int frames) {
        long[] durations = new long[frames];
        Arrays.fill(durations, ms);
        return durations;
    }

    /** SAD POEM: OMORI's book (omori.fandom.com, Sad_Poem_(Omori).gif) cropped to the book, 34 frames of 80 ms. */
    private static final Animation SAD_POEM = new Animation(OmoriSprites.rl("textures/effect/sad_poem.png"),
            100, 54, repeat(80, 34), false);
    /** STAB: OMORI's knife thrust (Stab_(Omori).gif) cropped to the knife; it strikes on the 5th frame. */
    private static final Animation STAB = new Animation(OmoriSprites.rl("textures/effect/stab.png"),
            257, 96, new long[]{400, 80, 80, 80, 400, 80, 160}, true);

    /** Width of a caster animation above the head (blocks) and its gap above the head (clear of the health bar). */
    private static final float CASTER_WIDTH = 1.0F, CASTER_GAP = 0.65F;
    /** A target animation is this wide compared with the entity's height (at least 1 block tall counted). */
    private static final float TARGET_WIDTH_PER_HEIGHT = 1.3F;
    /** On the struck player's own screen: share of the screen width. */
    private static final float SCREEN_WIDTH_SHARE = 0.7F;
    private static final ResourceLocation LAYER_ID = OmoriSprites.rl("skill_animation");

    /** An animation playing on an entity (the caster or the target, depending on the animation). */
    private record Playing(Animation animation, int entityId, long start) {

        int frame(long now) {
            return animation.frameAt(now - start);
        }
    }

    /** Only touched on the client main thread. */
    private static final List<Playing> ACTIVE = new ArrayList<>();

    static {
        SkillAnimationPayload.clientHandler = payload -> {
            Animation animation = animationOf(Skill.byId(payload.skillId()));
            if (animation != null) {
                int on = animation.onTarget ? payload.targetId() : payload.casterId();
                ACTIVE.add(new Playing(animation, on, Util.getMillis()));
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
            case STAB -> STAB;
        };
    }

    private static void blitFrame(GuiGraphics graphics, Animation animation, int frame, int x, int y, int width, int height) {
        RenderSystem.enableBlend();
        graphics.blit(animation.texture, x, y, width, height, 0, frame * animation.frameH, animation.frameW, animation.frameH,
                animation.frameW, animation.frameH * animation.frames());
    }

    /** The caster's animations over the omori player's own portrait, exactly as wide as the face window, at its bottom. */
    static void drawOnPortrait(GuiGraphics graphics, int entityId, int x, int y, int w, int h) {
        long now = Util.getMillis();
        for (Playing playing : ACTIVE) {
            int frame = playing.frame(now);
            if (playing.entityId != entityId || playing.animation.onTarget || frame < 0) {
                continue;
            }
            int height = Math.round(w * (float) playing.animation.frameH / playing.animation.frameW);
            blitFrame(graphics, playing.animation, frame, x, y + h - height, w, height);
        }
    }

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity entity = event.getEntity();
        long now = Util.getMillis();
        for (Playing playing : ACTIVE) {
            int frame = playing.frame(now);
            if (playing.entityId == entity.getId() && frame >= 0) {
                drawInWorld(event, entity, playing.animation, frame);
            }
        }
    }

    private static void drawInWorld(RenderLivingEvent.Post<?, ?> event, LivingEntity entity, Animation animation, int frame) {
        float width, bottom, towardsCamera;
        if (animation.onTarget) {
            // Across the body, a bit in front of it.
            width = Math.max(1, entity.getBbHeight()) * TARGET_WIDTH_PER_HEIGHT;
            float height = width * animation.frameH / animation.frameW;
            bottom = entity.getBbHeight() * 0.55F - height / 2;
            towardsCamera = entity.getBbWidth() * 0.7F;
        } else {
            width = CASTER_WIDTH;
            bottom = entity.getBbHeight() + CASTER_GAP;
            towardsCamera = 0;
        }
        float height = width * animation.frameH / animation.frameW;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(0, bottom, 0);
        // Upright: turns around the vertical axis only, towards the camera.
        Vec3 toCamera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()
                .subtract(entity.getPosition(event.getPartialTick()));
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(toCamera.x, toCamera.z)));
        pose.translate(0, 0, towardsCamera);
        Matrix4f matrix = pose.last().pose();
        VertexConsumer consumer = event.getMultiBufferSource().getBuffer(RenderType.text(animation.texture));
        float x0 = -width / 2, x1 = width / 2;
        float v0 = (float) frame / animation.frames(), v1 = (float) (frame + 1) / animation.frames();
        int light = SpriteSink.FULL_BRIGHT;
        // Texture row 0 is the top of the frame.
        consumer.addVertex(matrix, x0, height, 0).setColor(0xFFFFFFFF).setUv(0, v0).setLight(light);
        consumer.addVertex(matrix, x0, 0, 0).setColor(0xFFFFFFFF).setUv(0, v1).setLight(light);
        consumer.addVertex(matrix, x1, 0, 0).setColor(0xFFFFFFFF).setUv(1, v1).setLight(light);
        consumer.addVertex(matrix, x1, height, 0).setColor(0xFFFFFFFF).setUv(1, v0).setLight(light);
        pose.popPose();
    }

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerBelow(VanillaGuiLayers.CHAT, LAYER_ID, SkillAnimations::renderOnScreen);
    }

    /** The local player is the target of a STAB-like skill: the animation crosses its own screen, in first person. */
    private static void renderOnScreen(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.options.getCameraType().isFirstPerson()) {
            return;
        }
        long now = Util.getMillis();
        for (Playing playing : ACTIVE) {
            int frame = playing.frame(now);
            if (playing.entityId != mc.player.getId() || !playing.animation.onTarget || frame < 0) {
                continue;
            }
            int width = Math.round(graphics.guiWidth() * SCREEN_WIDTH_SHARE);
            int height = Math.round(width * (float) playing.animation.frameH / playing.animation.frameW);
            blitFrame(graphics, playing.animation, frame, (graphics.guiWidth() - width) / 2,
                    (graphics.guiHeight() - height) / 2, width, height);
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        long now = Util.getMillis();
        ACTIVE.removeIf(playing -> now - playing.start >= playing.animation.durationMs());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ACTIVE.clear();
    }
}
