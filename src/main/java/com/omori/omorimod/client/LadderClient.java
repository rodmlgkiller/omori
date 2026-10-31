package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.TvHouseEntity;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import javax.annotation.Nullable;
import java.util.Random;

/**
 * The way up to OTHERWORLD's sky scene (headspace/LadderStory) on the client: OMORI held on its ladder (not falling, its
 * keys doing nothing), its eyes turning up to the sky; the sky glitching harder and harder (the screen's errors, the
 * camera shaking more and more, glitch noises), a glitched portal opening high up where it looks as it does
 * (textures/effect/glitch_portal.png, tools/GlitchPortal: growing, flickering, shaken, its colours split); TV GIRL's
 * house glitching into being out of it and coming down on it (TvHouseRenderer: its screen towards OMORI, turning over as
 * it falls), the portal closing behind it; the screen cut to black just before it lands (WhiteSpaceSceneScreen's sky
 * scene).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class LadderClient {

    /** Its eyes up to the sky: this far (degrees). */
    public static final float LOOK_PITCH = -72;
    /** How long the sky takes to glitch its hardest (ms). */
    private static final float GLITCH_MS = 5000;
    /** Where the house first shows (blocks from OMORI's eyes, where it looks), where it is when it lands. */
    private static final double FALL_FROM = 20, FALL_TO = 2.2;
    /** Of its fall, the part it glitches into being in (0..1). */
    private static final float APPEARING = 0.35F;
    /**
     * The portal it comes out of: its picture's frames (one under the other, each FRAME_MS); where (blocks from OMORI's
     * eyes, up a little past straight up: over the ladder's top as it looks up, not behind it); how big it opens (blocks
     * across); the house first showing this far before it (blocks); of the house's fall, how long it takes to close after
     * the house is out of it (0..1).
     */
    private static final ResourceLocation PORTAL = OmoriSprites.rl("textures/effect/glitch_portal.png");
    private static final int PORTAL_FRAMES = 8, FRAME_MS = 90;
    private static final float PORTAL_PITCH = -96, PORTAL_FAR = 30, PORTAL_SIZE = 12, PORTAL_BEHIND = 1.5F, PORTAL_CLOSING = 0.3F;

    /** Held on the ladder there, or null. */
    @Nullable
    private static Vec3 held;
    /** Its eyes up to the sky: since when (Freeze ms; -1: not), over how long, from where. */
    private static long lookStart = -1, lookMs = 1;
    private static float pitch0;
    /** The sky glitching: since when (Freeze ms; -1: not); the next noise, the next shake. */
    private static long glitchStart = -1, nextNoise, nextShake;
    /** The house coming down: since when (Freeze ms; -1: not), over how long; from where to where. */
    private static long fallStart = -1, fallMs = 1;
    private static Vec3 fallFrom = Vec3.ZERO, fallTo = Vec3.ZERO;
    /** The portal it comes out of (opened as the sky glitches): where. */
    private static Vec3 portalAt = Vec3.ZERO;
    private static final Random RANDOM = new Random();

    private LadderClient() {
    }

    /** OMORI held where it is on its ladder until let go. */
    public static void hold() {
        LocalPlayer player = Minecraft.getInstance().player;
        held = player == null ? null : player.position();
    }

    /** Its eyes up to the sky over {@code frames} (OMORI's, 60 a second), kept there. */
    public static void lookUp(int frames) {
        LocalPlayer player = Minecraft.getInstance().player;
        pitch0 = player == null ? 0 : player.getXRot();
        lookStart = Freeze.now();
        lookMs = Math.max(1, (long) (frames * 1000 / 60F / WhiteSpaceSceneScreen.speed));
    }

    /** Whether its eyes are turned up for the scene (a cinematic: CameraFix). */
    public static boolean lookingUp() {
        return lookStart >= 0;
    }

    /** The sky glitching from now on, harder and harder; a glitched portal opening up where OMORI looks (the house to come out of it). */
    public static void glitch() {
        glitchStart = Freeze.now();
        nextNoise = nextShake = glitchStart;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            portalAt = player.getEyePosition().add(Vec3.directionFromRotation(PORTAL_PITCH, player.getYRot()).scale(PORTAL_FAR));
        }
        sound(ModSounds.MARI_DISTORT.get(), 0.7F);
        sound(ModSounds.MARI_STATIC.get(), 0.8F);
    }

    /**
     * How open the portal is now (0..1; -1: none): opening as the sky glitches harder, open as the house glitches out of
     * it, closing after.
     */
    public static float portal() {
        if (glitchStart < 0) {
            return -1;
        }
        float open = glitching(), t = fallen();
        open = open * open * (3 - 2 * open);
        return t <= APPEARING ? open : open * Mth.clamp(1 - (t - APPEARING) / PORTAL_CLOSING, 0, 1);
    }

    /** How hard the sky glitches now (0..1). */
    public static float glitching() {
        return glitchStart < 0 ? 0 : Mth.clamp((Freeze.now() - glitchStart) * WhiteSpaceSceneScreen.speed / GLITCH_MS, 0.05F, 1);
    }

    /** The house glitching into being up where OMORI looks and coming down on it over {@code frames}. */
    public static void fall(int frames) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        // (Out of the portal, just before it, if there is one; else high in sight, over what is said. Down onto OMORI's eyes.)
        Vec3 eye = player.getEyePosition();
        fallFrom = glitchStart >= 0 ? portalAt.add(eye.subtract(portalAt).normalize().scale(PORTAL_BEHIND))
                : eye.add(Vec3.directionFromRotation(LOOK_PITCH - 15, player.getYRot()).scale(FALL_FROM));
        fallTo = eye.add(Vec3.directionFromRotation(LOOK_PITCH - 5, player.getYRot()).scale(FALL_TO));
        fallStart = Freeze.now();
        fallMs = Math.max(1, (long) (frames * 1000 / 60F / WhiteSpaceSceneScreen.speed));
    }

    /** How far down it has come (0..1; -1: not falling). */
    public static float fallen() {
        return fallStart < 0 ? -1 : Mth.clamp((Freeze.now() - fallStart) / (float) fallMs, 0, 1);
    }

    /** Whether it is on OMORI (the screen black now). */
    public static boolean landing() {
        return fallen() >= 1;
    }

    /** Let go (taken away): all of it over. */
    public static void stop() {
        held = null;
        lookStart = -1;
        glitchStart = -1;
        fallStart = -1;
    }

    private static void sound(net.minecraft.sounds.SoundEvent sound, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, 0.9F));
    }

    /** Held: its keys do nothing, its motion just what keeps it there (on the ladder, not sliding down it). */
    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (held == null) {
            return;
        }
        net.minecraft.client.player.Input input = event.getInput();
        input.forwardImpulse = 0;
        input.leftImpulse = 0;
        input.up = input.down = input.left = input.right = input.jumping = input.shiftKeyDown = false;
        var player = event.getEntity();
        player.setSprinting(false);
        player.setDeltaMovement(held.x - player.getX(), held.y - player.getY(), held.z - player.getZ());
        player.fallDistance = 0;
    }

    /** Its eyes, frame by frame: up to the sky; the sky's glitching: its noises, the camera shaking more and more. */
    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        long now = Freeze.now();
        if (lookStart >= 0) {
            float t = Mth.clamp((now - lookStart) / (float) lookMs, 0, 1), e = t * t * (3 - 2 * t);
            float pitch = Mth.lerp(e, pitch0, LOOK_PITCH);
            player.setXRot(pitch);
            player.xRotO = pitch;
        }
        float g = glitching();
        if (g <= 0) {
            return;
        }
        if (now >= nextShake) {
            // (Harder and quicker: each shake runs into the next.)
            CameraShake.shake(700, (long) Mth.lerp(g, 140, 45), 0.6F + 4.5F * g * g, false);
            nextShake = now + 350;
        }
        if (now >= nextNoise) {
            sound(ModSounds.MARI_GLITCH.get(), 0.5F + RANDOM.nextFloat() * (0.6F + g));
            if (RANDOM.nextFloat() < 0.25F * g) {
                sound(ModSounds.MARI_STATIC.get(), 0.6F + RANDOM.nextFloat() * 0.6F);
            }
            nextNoise = now + (long) Mth.lerp(g, 650, 140) + RANDOM.nextInt(120);
        }
    }

    /** The sky's glitching: the screen's errors over the world, under what is said. */
    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        float g = glitching();
        if (g > 0) {
            ForestStoryClient.drawErrors(event.getGuiGraphics(), new Random(Freeze.now() / 50), Math.min(1, 0.25F + g));
        }
    }

    /**
     * The portal (behind) and the house coming down out of it: glitching into being, then falling faster and faster,
     * turning over, its screen to OMORI.
     */
    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || mc.level == null) {
            return;
        }
        long now = Freeze.now();
        float open = portal();
        if (open > 0.01F) {
            MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
            drawPortal(event.getPoseStack(), buffers, event.getCamera(), open, now);
            buffers.endBatch();
        }
        float t = fallen();
        if (t < 0) {
            return;
        }
        float appear = Mth.clamp(t / APPEARING, 0, 1);
        // (Glitching into being: there and not, more and more there.)
        if (appear < 1 && RANDOM.nextFloat() > 0.25F + 0.75F * appear) {
            return;
        }
        Vec3 at = fallFrom.lerp(fallTo, t * t), camera = event.getCamera().getPosition(), to = camera.subtract(at);
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
        // Its front towards OMORI (+z of its model to the camera), turning over a little as it falls.
        float yaw = (float) Math.atan2(to.x, to.z), pitch = (float) Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z));
        pose.mulPose(Axis.YP.rotation(yaw));
        pose.mulPose(Axis.XP.rotation(-pitch));
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(now / 160F) * 12 * t));
        pose.translate(0, -TvHouseEntity.TALL / 2, 0);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        TvHouseRenderer.draw(pose, buffers, appear < 1 ? 0.55F + 0.45F * appear : 1, appear < 1 ? 1 : 0.35F, now / 60, TvHouseRenderer.BARS, now / 50F);
        buffers.endBatch();
        pose.popPose();
    }

    /**
     * The portal, {@code open} (0..1) of its size, turned to the camera: shaken about a little, flickering bigger and
     * smaller, its colours apart (red one way, blue the other) round it, its frames in turn.
     */
    private static void drawPortal(PoseStack pose, MultiBufferSource buffers, net.minecraft.client.Camera camera, float open, long now) {
        Vec3 cam = camera.getPosition(), at = portalAt.add((RANDOM.nextFloat() - 0.5F) * 0.4F, (RANDOM.nextFloat() - 0.5F) * 0.4F,
                (RANDOM.nextFloat() - 0.5F) * 0.4F);
        float half = PORTAL_SIZE / 2 * open * (1 + 0.06F * Mth.sin(now / 37F) + (RANDOM.nextFloat() - 0.5F) * 0.1F);
        int frame = (int) (now / FRAME_MS % PORTAL_FRAMES);
        var out = buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityTranslucent(PORTAL));
        pose.pushPose();
        pose.translate(at.x - cam.x, at.y - cam.y, at.z - cam.z);
        pose.mulPose(camera.rotation());
        float split = half * 0.07F;
        portalQuad(out, pose, -split, half, frame, 0x59FF4060);
        portalQuad(out, pose, split, half, frame, 0x594060FF);
        portalQuad(out, pose, 0, half, frame, 0xFFFFFFFF);
        pose.popPose();
    }

    /** One square of the portal's picture (that frame), {@code half} across each way from (dx, 0), tinted {@code argb}. */
    private static void portalQuad(com.mojang.blaze3d.vertex.VertexConsumer out, PoseStack pose, float dx, float half, int frame, int argb) {
        PoseStack.Pose at = pose.last();
        float v0 = frame / (float) PORTAL_FRAMES, v1 = (frame + 1) / (float) PORTAL_FRAMES;
        float[][] corners = {{-half, half, 0, v0}, {-half, -half, 0, v1}, {half, -half, 1, v1}, {half, half, 1, v0}};
        for (float[] c : corners) {
            out.addVertex(at.pose(), dx + c[0], c[1], 0).setColor(argb).setUv(c[2], c[3])
                    .setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                    .setLight(net.minecraft.client.renderer.LightTexture.FULL_BRIGHT).setNormal(at, 0, 1, 0);
        }
    }

    /** For tests: how open the portal is (0..1; -1: none). */
    public static float portalForTests() {
        return portal();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        stop();
    }
}
