package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.DeltaTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

import javax.annotation.Nullable;

/**
 * A black hand of the water as the one it takes sees it (the user, 2026-12-25): the screen going dark the nearer it is
 * dragged to the bottom (all black down there), and the hand itself over it, rushing at its eyes, shut on it, and
 * drawing back as it lets go. In the fear of drowning's fight (FearHands); out in the world (WorldFearClient) only the
 * dark, no hand over the screen.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class GrabView {

    /**
     * A hand on this player: what it comes out of; how long since it came for it (ms), how long it takes to reach it; how
     * long since it let go (ms; below 0: it has not).
     */
    record Hand(Vec3 from, float since, float reach, float released) {
    }

    /** How long it takes drawing back (ms); how quickly the dark comes and goes (ms from none to all). */
    static final float RELEASE_MS = 550;
    private static final float BENT = 0.4F;
    // (Slowly enough to be seen going dark, even taken right at the bottom.)
    private static final float DARKENS_MS = 2000, CLEARS_MS = 700;
    private static final ResourceLocation HAND = OmoriSprites.rl("textures/effect/grab_hand_black.png"),
            HAND_GLOW = OmoriSprites.rl("textures/effect/grab_hand_glow.png"), CORD = OmoriSprites.rl("textures/effect/grab_cord_black.png"),
            CORD_GLOW = OmoriSprites.rl("textures/effect/grab_cord_glow.png");
    /** The hand's pictures: their side; the row where its fingers join the palm. The cord's: its width. */
    private static final int SIDE = 42, KNUCKLES = 27, CORD_WIDE = 42;
    private static final ResourceLocation LAYER = OmoriSprites.rl("grab_view");

    private static float dark;
    private static long last;
    /** For tests: frames a hand was drawn over the screen. */
    private static int drawn;

    private GrabView() {
    }

    /** For tests: how dark the water has the screen (0 to 1). */
    public static float darkness() {
        return dark;
    }

    /** For tests: frames a hand was drawn over the screen. */
    public static int drawnForTests() {
        return drawn;
    }

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        // (Under all of the screen's own: hearts, hotbar and the keys to press stay seen.)
        event.registerBelowAll(LAYER, GrabView::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        // (Seen from its own eyes and about: not from a camera elsewhere.)
        if (mc.player == null || mc.level == null || mc.getCameraEntity() != mc.player) {
            dark = 0;
            return;
        }
        long now = Util.getMillis();
        float passed = Math.min(100, now - last);
        last = now;
        // (The hand over the screen only in its fight; out in the world, only the dark it drags one into.)
        Hand hand = FearHands.mine(), holds = hand != null ? hand : WorldFearClient.waterHand();
        // The dark: by how near the bottom it is, while a hand has it (or drags it down, out of the screen's say).
        boolean has = holds != null && holds.released < 0 && holds.since >= holds.reach || FearHands.holds(mc.player);
        float aim = has ? depth(mc.player) : 0;
        dark = dark < aim ? Math.min(aim, dark + passed / DARKENS_MS) : Math.max(aim, dark - passed / CLEARS_MS);
        int width = graphics.guiWidth(), height = graphics.guiHeight();
        if (dark > 0.004F) {
            graphics.fill(0, 0, width, height, Math.round(dark * 255) << 24);
        }
        if (hand != null && mc.options.getCameraType().isFirstPerson()) {
            draw(graphics, mc, hand, width, height, now);
            drawn++;
        }
    }

    /** How near the bottom of its water {@code entity} is (0 at the surface, 1 on the bottom; 0 out of water). */
    private static float depth(Entity entity) {
        Level level = entity.level();
        BlockPos.MutableBlockPos at = BlockPos.containing(entity.getX(), entity.getY() + 0.4, entity.getZ()).mutable();
        if (!level.getFluidState(at).is(FluidTags.WATER)) {
            return 0;
        }
        int start = at.getY();
        while (at.getY() > level.getMinBuildHeight() && level.getFluidState(at.below()).is(FluidTags.WATER)) {
            at.move(0, -1, 0);
        }
        double bottom = at.getY();
        at.setY(start);
        while (at.getY() < level.getMaxBuildHeight() && level.getFluidState(at.above()).is(FluidTags.WATER)) {
            at.move(0, 1, 0);
        }
        double deep = at.getY() + 1 - bottom;
        // (The last half block is the bottom: nobody's feet quite touch it, held.)
        return (float) Mth.clamp(1 - (entity.getY() - bottom - 0.5) / Math.max(1, deep - 1.5), 0, 1);
    }

    private static void draw(GuiGraphics graphics, Minecraft mc, Hand hand, int width, int height, long now) {
        // (From the side the hand comes from.)
        Vec3 way = hand.from.subtract(mc.player.getEyePosition());
        Vec3 right = Vec3.directionFromRotation(0, mc.player.getViewYRot(1) + 90);
        float side = way.dot(right) < 0 ? -1 : 1;
        float far = width * (0.5F + 0.08F * side), farY = height * 0.52F;
        float near = width * (0.5F + 0.22F * side), nearY = height * 0.5F;
        float k = Mth.clamp(hand.since / Math.max(1, hand.reach), 0, 1);
        float x, y, scale;
        // (Its fingers: 1 straight, less bent to the eyes, shutting.)
        float fingers = 1, tremble = 0;
        if (hand.released >= 0) {
            // Letting go: it opens, and draws back the way it came.
            float r = Mth.clamp(hand.released / RELEASE_MS, 0, 1), back = r * r;
            x = Mth.lerp(back, near, far);
            y = Mth.lerp(back, nearY, farY + height * 0.2F);
            scale = Mth.lerp(back, 1.12F, 0.08F);
            fingers = Mth.lerp(Mth.clamp(hand.released / 140, 0, 1), BENT, 1);
        } else if (k < 1) {
            // At its eyes, faster and faster, larger than it will hold.
            float rush = k * k * k;
            x = Mth.lerp(rush, far, near);
            y = Mth.lerp(rush, farY, nearY);
            scale = Mth.lerp(rush, 0.08F, 1.45F);
        } else {
            // Shut on it: a jolt, then trembling.
            float held = hand.since - hand.reach, jolt = Mth.clamp(held / 150, 0, 1);
            fingers = Mth.lerp(jolt, 1, BENT);
            x = near;
            y = nearY;
            scale = Mth.lerp(jolt, 1.45F, 1);
            tremble = (float) Math.sin(now / 37.0) * height * 0.004F;
        }
        float unit = height * 0.52F / 34 * scale;
        graphics.pose().pushPose();
        graphics.pose().translate(x + tremble, y, 0);
        // (Fingers in towards the middle of the screen; its cord out to the lower corner.)
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(-38 * side + 3 * (float) Math.sin(now / 260.0)));
        graphics.pose().scale(side < 0 ? unit : -unit, unit, 1);
        RenderSystem.enableBlend();
        // (Mirrored, and folded over, its faces turn their backs.)
        RenderSystem.disableCull();
        int reaches = Mth.ceil(height * 1.6F / (32 * unit));
        // Its glow first, then itself: black on the glow about it.
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < reaches; i++) {
                graphics.blit(pass == 0 ? CORD_GLOW : CORD, -CORD_WIDE / 2, 16 + 32 * i, 0, 0, CORD_WIDE, 32, CORD_WIDE, 32);
            }
            ResourceLocation picture = pass == 0 ? HAND_GLOW : HAND;
            // The palm, and the fingers bending from where they join it.
            graphics.blit(picture, -SIDE / 2, -SIDE / 2 + KNUCKLES, 0, KNUCKLES, SIDE, SIDE - KNUCKLES, SIDE, SIDE);
            graphics.pose().pushPose();
            graphics.pose().translate(0, -SIDE / 2 + KNUCKLES, 0);
            graphics.pose().scale(1, fingers, 1);
            graphics.blit(picture, -SIDE / 2, -KNUCKLES, 0, 0, SIDE, KNUCKLES, SIDE, SIDE);
            graphics.pose().popPose();
        }
        graphics.pose().popPose();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    @Nullable
    static Hand hand(Vec3 from, float since, float reach, float released) {
        return new Hand(from, since, reach, released);
    }
}
