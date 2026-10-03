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

    /**
     * A vertical strip of equal-sized frames, each with its own duration (like the GIFs they come from).
     * ({@code anchorX}, {@code anchorY}) is the frame pixel placed on the anchor point: the middle of the target's
     * hitbox (or of the struck player's screen), or the point above the caster's head.
     *
     * @param worldSize    on a target: width per block of the target's height (at least 1 block counted); on the
     *                     caster: width in blocks
     * @param screenShare  on a struck player's own screen: share of the screen width
     */
    private record Animation(ResourceLocation texture, int frameW, int frameH, long[] frameMs, boolean onTarget,
                             int anchorX, int anchorY, float worldSize, float screenShare) {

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

        /** Frame shown {@code elapsed} ms after the start, or -1 before it starts and once it is over. */
        int frameAt(long elapsed) {
            if (elapsed < 0) {
                return -1;
            }
            for (int frame = 0; frame < frameMs.length; frame++) {
                elapsed -= frameMs[frame];
                if (elapsed < 0) {
                    return frame;
                }
            }
            return -1;
        }
    }

    private static long[] withLast(long[] durations, long lastMs) {
        durations[durations.length - 1] = lastMs;
        return durations;
    }

    private static long[] repeat(long ms, int frames) {
        long[] durations = new long[frames];
        Arrays.fill(durations, ms);
        return durations;
    }

    /** SAD POEM: OMORI's book (omori.fandom.com, Sad_Poem_(Omori).gif) cropped to the book, 34 frames of 80 ms. */
    private static final Animation SAD_POEM = new Animation(OmoriSprites.rl("textures/effect/sad_poem.png"),
            100, 54, repeat(80, 34), false, 50, 54, 1.0F, 0);
    /**
     * STAB: OMORI's knife thrust (Stab_(Omori).gif) cropped to the knife; it strikes on the 5th frame. Anchored on
     * where the blade sinks in (the middle of the end of the visible blade in the impact frames), so it stabs the middle
     * of the target.
     */
    private static final Animation STAB = new Animation(OmoriSprites.rl("textures/effect/stab.png"),
            257, 96, new long[]{400, 80, 80, 80, 400, 80, 160}, true, 237, 71, 1.3F, 0.5F);
    /** OMORI's knife slash (the battle "Attack"), as on a melee hit (see SlashEffects). */
    private static final Animation SLASH = new Animation(OmoriSprites.rl("textures/effect/slash.png"),
            174, 294, repeat(80, 4), true, 87, 147, 0.9F * 174 / 294, 0.2F);
    /** BREAD SLICE's slice of bread (Bread_Slice_(Omori).gif) cropped to the bread. */
    private static final Animation BREAD = new Animation(OmoriSprites.rl("textures/effect/bread_slice.png"),
            115, 112, new long[]{80, 80, 720, 80, 160}, true, 57, 56, 0.6F, 0.25F);
    /** MOCK: OMORI's red hands wiggling around the target (Mock_(Omori).gif), centered on what they point at. */
    private static final Animation MOCK = new Animation(OmoriSprites.rl("textures/effect/mock.png"),
            415, 463, withLast(repeat(80, 23), 160), true, 207, 256, 1.2F, 0.6F);
    /** HACK AWAY: one of its slashes (Hack_Away_(Omori).gif, first 4 frames), on each foe a hit lands on. */
    private static final Animation HACK_AWAY_SLASH = new Animation(OmoriSprites.rl("textures/effect/hack_away.png"),
            203, 246, repeat(80, 4), true, 101, 123, 0.6F, 0.3F);

    /** Gap between a caster animation and the head (clear of the health bar), in blocks. */
    private static final float CASTER_GAP = 0.65F;
    private static final ResourceLocation LAYER_ID = OmoriSprites.rl("skill_animation");

    /** One animation of a skill, starting {@code delayMs} after the cast. */
    private record Part(Animation animation, long delayMs) {
    }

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
            Skill skill = Skill.byId(payload.skillId());
            long now = Util.getMillis();
            for (Part part : skill == null ? List.<Part>of() : partsOf(skill)) {
                int on = part.animation.onTarget ? payload.targetId() : payload.casterId();
                ACTIVE.add(new Playing(part.animation, on, now + part.delayMs));
            }
        };
    }

    private SkillAnimations() {
    }

    private static List<Part> partsOf(Skill skill) {
        return switch (skill) {
            case SAD_POEM -> List.of(new Part(SAD_POEM, 0));
            case STAB -> List.of(new Part(STAB, 0));
            // The slash, then the bread appears as it ends (the bread GIF starts with an empty 80 ms frame).
            case BREAD_SLICE -> List.of(new Part(SLASH, 0), new Part(BREAD, 240));
            case MOCK -> List.of(new Part(MOCK, 0));
            case HACK_AWAY -> List.of(new Part(HACK_AWAY_SLASH, 0));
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
        float width, anchorY, towardsCamera;
        if (animation.onTarget) {
            // The anchor (STAB: where the blade sinks in) on the middle of the hitbox, a bit towards the camera so the
            // body doesn't hide it.
            width = Math.max(1, entity.getBbHeight()) * animation.worldSize;
            anchorY = entity.getBbHeight() / 2;
            towardsCamera = entity.getBbWidth() * 0.7F;
        } else {
            width = animation.worldSize;
            anchorY = entity.getBbHeight() + CASTER_GAP;
            towardsCamera = 0;
        }
        float scale = width / animation.frameW;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        Vec3 anchor = new Vec3(0, anchorY, 0);
        Vec3 toCamera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()
                .subtract(entity.getPosition(event.getPartialTick()).add(anchor));
        // Moved towards the camera along the line of sight, so on screen the anchor stays exactly on its point.
        Vec3 placed = anchor.add(toCamera.normalize().scale(towardsCamera));
        pose.translate(placed.x, placed.y, placed.z);
        // Upright: turns around the vertical axis only, towards the camera.
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(toCamera.x, toCamera.z)));
        Matrix4f matrix = pose.last().pose();
        VertexConsumer consumer = event.getMultiBufferSource().getBuffer(RenderType.text(animation.texture));
        // Frame pixels: x right, y down from the anchor pixel.
        float x0 = -animation.anchorX * scale, x1 = (animation.frameW - animation.anchorX) * scale;
        float top = animation.anchorY * scale, bottom = -(animation.frameH - animation.anchorY) * scale;
        float v0 = (float) frame / animation.frames(), v1 = (float) (frame + 1) / animation.frames();
        int light = SpriteSink.FULL_BRIGHT;
        // Texture row 0 is the top of the frame.
        consumer.addVertex(matrix, x0, top, 0).setColor(0xFFFFFFFF).setUv(0, v0).setLight(light);
        consumer.addVertex(matrix, x0, bottom, 0).setColor(0xFFFFFFFF).setUv(0, v1).setLight(light);
        consumer.addVertex(matrix, x1, bottom, 0).setColor(0xFFFFFFFF).setUv(1, v1).setLight(light);
        consumer.addVertex(matrix, x1, top, 0).setColor(0xFFFFFFFF).setUv(1, v0).setLight(light);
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
            int width = Math.round(graphics.guiWidth() * playing.animation.screenShare);
            int height = Math.round(width * (float) playing.animation.frameH / playing.animation.frameW);
            // The anchor (where the blade sinks in) on the middle of the screen, where the crosshair is.
            float scale = (float) width / playing.animation.frameW;
            blitFrame(graphics, playing.animation, frame, graphics.guiWidth() / 2 - Math.round(playing.animation.anchorX * scale),
                    graphics.guiHeight() / 2 - Math.round(playing.animation.anchorY * scale), width, height);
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
