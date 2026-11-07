package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.ForestSegments;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.WeepingWillow;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * WEEPING WILLOW at PYREFLY FOREST's pond (headspace/WeepingWillow): its sparkle until she has risen; then, for everyone
 * near, her rising: the water stirring (bubbles, rings), she comes up out of it so glitched there is no knowing her (her
 * drawings torn apart: tools/headspace/WeepingWillow.java; and torn more as she is drawn: slid aside in slices, her colours
 * apart, squashed, gone a moment), only what is over the water seen; there a while, crackling; then back down into it, and
 * gone. The screen erroring and shaking as she comes and goes.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class WeepingWillowClient {

    private static final ResourceLocation GLITCHED = OmoriSprites.rl("textures/headspace/weeping_willow_glitched.png");
    private static final ResourceLocation SPARKLE = OmoriSprites.rl("textures/headspace/sparkle.png");
    /** Her drawings: FRAMES of W x H, side by side; OMORI's pixels, 16 a block; her body's bottom row (her drips under it). */
    private static final int FRAMES = 8, W = 64, H = 96, BODY = 64;
    private static final float PIXELS_PER_BLOCK = 16;
    /** Her coming (ms, at WhiteSpaceSceneScreen's speed): the water stirring until, rising until, there until, sinking until, gone at. */
    public static final long STIRRING = 1500, RISEN = 4100, SINKS = 10600, SUNK = 11400, OVER = 11800;
    /** How high over the water her body's bottom is, risen (blocks). */
    private static final float FLOAT = 0.6F;

    /** Whether she has risen (the sparkle gone): the server's (fx:willow_seen / _unseen). */
    private static boolean seen;
    /** When she began to come (Freeze.now()), or -1. */
    private static long since = -1;
    private static int lastPhase = -1;

    private WeepingWillowClient() {
    }

    private static float h(int a, int b) {
        int x = a * 0x9E3779B1 ^ b * 0x85EBCA77;
        x ^= x >>> 15;
        x *= 0x2C1B3C6D;
        x ^= x >>> 12;
        x *= 0x297A2D39;
        x ^= x >>> 15;
        return (x >>> 8) / (float) (1 << 24);
    }

    static void seen(boolean risen) {
        seen = risen;
    }

    /** She comes (fx:willow): now. */
    static void rise() {
        since = Freeze.now();
        lastPhase = -1;
    }

    /** How far into her coming (ms, at the scenes' speed), or -1: not coming. */
    public static long time() {
        if (since < 0) {
            return -1;
        }
        long t = (long) ((Freeze.now() - since) * WhiteSpaceSceneScreen.speed);
        if (t > OVER) {
            since = -1;
            return -1;
        }
        return t;
    }

    /** For tests: whether she is coming now, and whether the sparkle shows. */
    public static boolean risingForTests() {
        return time() >= 0;
    }

    public static boolean sparkleForTests() {
        return !seen && ForestSegments.clientOpen(WeepingWillow.MAP);
    }

    /** How far up she is (0: all under the water, 1: risen). */
    private static float up(long t) {
        if (t < STIRRING) {
            return 0;
        }
        if (t < RISEN) {
            float f = (t - STIRRING) / (float) (RISEN - STIRRING);
            return f * f * (3 - 2 * f);
        }
        if (t < SINKS) {
            return 1;
        }
        if (t < SUNK) {
            float f = (t - SINKS) / (float) (SUNK - SINKS);
            return 1 - f * f;
        }
        return 0;
    }

    // ---------------------------------------------------------------- what is heard and seen round her

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        long t = time();
        if (mc.level == null || mc.player == null || t < 0 || mc.isPaused()) {
            return;
        }
        Vec3 pond = WeepingWillow.pond();
        int phase = t < STIRRING ? 0 : t < RISEN ? 1 : t < SINKS ? 2 : t < SUNK ? 3 : 4;
        boolean near = mc.player.distanceToSqr(pond) < 40 * 40;
        if (phase != lastPhase) {
            switch (phase) {
                case 0 -> {
                    sound(pond, SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, 1.2F, 0.7F);
                    sound(pond, ModSounds.MARI_STATIC.get(), 0.7F, 0.55F);
                }
                case 1 -> {
                    sound(pond, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.4F, 0.6F);
                    sound(pond, ModSounds.MARI_DISTORT.get(), 1.3F, 0.5F);
                    if (near) {
                        ForestStoryClient.screenErrors(RISEN - STIRRING);
                        CameraShake.shake((long) ((RISEN - STIRRING) / WhiteSpaceSceneScreen.speed), 60, 1.6F, true);
                    }
                }
                case 3 -> {
                    sound(pond, ModSounds.MARI_TV_OFF.get(), 1.3F, 0.7F);
                    sound(pond, ModSounds.MARI_GLITCH.get(), 1.2F, 0.5F);
                    if (near) {
                        ForestStoryClient.screenErrors(SUNK - SINKS + 400);
                        CameraShake.shake((long) ((SUNK - SINKS) / WhiteSpaceSceneScreen.speed), 50, 1.2F, true);
                    }
                }
                case 4 -> sound(pond, SoundEvents.GENERIC_SPLASH, 1.3F, 0.7F);
                default -> {
                }
            }
            lastPhase = phase;
        }
        var random = mc.level.random;
        if (phase == 2 && random.nextFloat() < 0.08F) {
            // (Crackling while she is there.)
            sound(pond, ModSounds.MARI_GLITCH.get(), 0.6F, 0.4F + random.nextFloat() * 1.2F);
        }
        // The water: bubbles while it stirs, splashing round her as she comes up and goes down.
        int bubbles = phase == 0 ? 3 : phase == 1 || phase == 3 ? 6 : 1;
        float spread = phase == 0 ? 2.2F : 1.4F;
        for (int i = 0; i < bubbles; i++) {
            double x = pond.x + (random.nextFloat() - 0.5) * 2 * spread, z = pond.z + (random.nextFloat() - 0.5) * 2 * spread;
            mc.level.addParticle(phase == 0 ? ParticleTypes.BUBBLE_POP : ParticleTypes.SPLASH, x, pond.y + 0.05, z, 0, 0.05, 0);
        }
        if (phase == 1 || phase == 3) {
            for (int i = 0; i < 2; i++) {
                mc.level.addParticle(ParticleTypes.FALLING_WATER, pond.x + (random.nextFloat() - 0.5) * 3, pond.y + 0.5 + random.nextFloat() * 4,
                        pond.z + (random.nextFloat() - 0.5) * 1.5, 0, 0, 0);
            }
        }
    }

    private static void sound(Vec3 at, SoundEvent sound, float volume, float pitch) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            mc.level.playLocalSound(at.x, at.y, at.z, sound, SoundSource.NEUTRAL, volume, pitch, false);
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || mc.level == null || mc.level.dimension() != Headspace.LEVEL
                || !ForestSegments.clientOpen(WeepingWillow.MAP)) {
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        Vec3 pond = WeepingWillow.pond();
        if (pond.distanceToSqr(camera) > 96 * 96) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        if (!seen) {
            sparkle(pose, buffers, camera);
        }
        long t = time();
        if (t < 0) {
            return;
        }
        rings(pose, buffers, camera, pond, t);
        her(pose, buffers, camera, pond, t);
    }

    /** Its sparkle (DW_IMPORTANTOBJ 7: three drawings, stepping 0 1 2 1) over its tile, turned to the camera. */
    private static void sparkle(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera) {
        Vec3 at = WeepingWillow.sparkle();
        int frame = new int[]{0, 1, 2, 1}[(int) (net.minecraft.Util.getMillis() / 180 % 4)];
        pose.pushPose();
        pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(camera.x - at.x, camera.z - at.z)));
        VertexConsumer c = buffers.getBuffer(RenderType.entityTranslucent(SPARKLE));
        Matrix4f m = pose.last().pose();
        float y0 = 6 / 16F, y1 = 2 + 6 / 16F, u0 = frame / 3F, u1 = (frame + 1) / 3F;
        vertex(c, pose, m, -1, y1, u0, 0);
        vertex(c, pose, m, -1, y0, u0, 1);
        vertex(c, pose, m, 1, y0, u1, 1);
        vertex(c, pose, m, 1, y1, u1, 0);
        pose.popPose();
        buffers.endBatch(RenderType.entityTranslucent(SPARKLE));
    }

    private static void vertex(VertexConsumer c, PoseStack pose, Matrix4f m, float x, float y, float u, float v) {
        c.addVertex(m, x, y, 0).setColor(0xFFFFFFFF).setUv(u, v).setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                .setLight(net.minecraft.client.renderer.LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
    }

    /** Rings spreading on the water where she comes up (and goes down). */
    private static void rings(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera, Vec3 pond, long t) {
        boolean stirring = t < RISEN || t >= SINKS && t < OVER;
        if (!stirring) {
            return;
        }
        VertexConsumer c = buffers.getBuffer(RenderType.debugQuads());
        pose.pushPose();
        pose.translate(pond.x - camera.x, pond.y - camera.y + 0.04, pond.z - camera.z);
        Matrix4f m = pose.last().pose();
        for (int ring = 0; ring < 3; ring++) {
            float age = ((t + ring * 450) % 1350) / 1350F, r = 0.4F + age * 3.6F;
            int alpha = (int) ((1 - age) * 150);
            int n = 36;
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * i / n;
                float x = (float) Math.cos(a) * r, z = (float) Math.sin(a) * r, s = 0.07F;
                c.addVertex(m, x - s, 0, z - s).setColor(alpha << 24 | 0xC8F4FF);
                c.addVertex(m, x - s, 0, z + s).setColor(alpha << 24 | 0xC8F4FF);
                c.addVertex(m, x + s, 0, z + s).setColor(alpha << 24 | 0xC8F4FF);
                c.addVertex(m, x + s, 0, z - s).setColor(alpha << 24 | 0xC8F4FF);
            }
        }
        pose.popPose();
        buffers.endBatch(RenderType.debugQuads());
    }

    /**
     * Her, as far up as she is, only what is over the water drawn; turned to the camera; torn more each moment: slid aside
     * in slices, her colours apart, squashed or stretched, shaking, gone a moment.
     */
    private static void her(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera, Vec3 pond, long t) {
        float up = up(t);
        float surface = (float) pond.y + 0.02F;
        // Her drawing's top: under the water at first; risen, her body's bottom FLOAT over it.
        float topRisen = surface + FLOAT + BODY / PIXELS_PER_BLOCK, topUnder = surface - 0.2F;
        float bob = up >= 1 ? Mth.sin(t / 600F) * 0.08F : 0;
        float top = Mth.lerp(up, topUnder, topRisen) + bob;
        // (Where her shown part's bottom is: the water, or her drips' end over it; how many of her rows are over it.)
        float bottom = Math.max(surface, top - H / PIXELS_PER_BLOCK);
        int rows = Mth.clamp(Math.round((top - bottom) * PIXELS_PER_BLOCK), 0, H);
        if (rows <= 0) {
            return;
        }
        int moment = (int) (t / 90);
        if (h(moment, 1) < 0.06F) {
            // (Gone a moment.)
            return;
        }
        int frame = (int) (h(moment, 2) * FRAMES) % FRAMES, u = frame * W;
        float jitter = (h(moment, 3) - 0.5F) * 3;
        float stretch = h(moment, 4) < 0.2F ? 0.6F + h(moment, 5) * 0.9F : 1;
        pose.pushPose();
        pose.translate(pond.x - camera.x, bottom - camera.y, pond.z - camera.z);
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(camera.x - pond.x, camera.z - pond.z)));
        float pixel = 1 / PIXELS_PER_BLOCK;
        pose.scale(pixel * stretch, pixel, pixel);
        pose.translate(jitter, 0, 0);
        RenderType solid = RenderType.entityCutoutNoCull(GLITCHED);
        // Torn: the shown rows in slices, each slid aside, this moment.
        int slices = h(moment, 6) < 0.35F ? 2 + (int) (h(moment, 7) * 3) : 1;
        int from = 0;
        for (int s = 0; s < slices; s++) {
            int to = s == slices - 1 ? rows : Math.max(from + 1, Math.round(rows * (s + 0.3F + 0.4F * h(moment * 5 + s, 8)) / slices));
            to = Math.min(rows, to);
            if (to <= from) continue;
            float shift = slices > 1 ? (h(moment * 7 + s, 9) - 0.5F) * 18 : 0;
            pose.pushPose();
            // (A slice's bottom: as far up as the rows under it.)
            pose.translate(shift, rows - to, 0);
            CutOutSprites.draw(buffers.getBuffer(solid), pose, GLITCHED, W * FRAMES, H, u, from, W, to - from, 1, 0xFFFFFFFF);
            pose.popPose();
            from = to;
        }
        buffers.endBatch(solid);
        if (h(moment, 10) < 0.6F) {
            // Her colours apart: see-through copies, red one way, cyan the other.
            RenderType see = RenderType.entityTranslucent(GLITCHED);
            float apart = 1 + h(moment, 11) * 4;
            for (int pass = 0; pass < 2; pass++) {
                pose.pushPose();
                pose.translate(pass == 0 ? apart : -apart, 0, -0.6F);
                CutOutSprites.draw(buffers.getBuffer(see), pose, GLITCHED, W * FRAMES, H, u, 0, W, rows, 0.3F, pass == 0 ? 0x90FF2B4E : 0x902BF6FF);
                pose.popPose();
            }
            buffers.endBatch(see);
        }
        pose.popPose();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        since = -1;
        seen = false;
    }
}
