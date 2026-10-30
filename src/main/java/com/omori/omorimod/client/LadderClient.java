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
 * camera shaking more and more, glitch noises); TV GIRL's house glitching into being high up where it looks and coming
 * down on it (TvHouseRenderer: its screen towards OMORI, turning over as it falls), the screen cut to black just before
 * it lands (WhiteSpaceSceneScreen's sky scene).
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

    /** The sky glitching from now on, harder and harder. */
    public static void glitch() {
        glitchStart = Freeze.now();
        nextNoise = nextShake = glitchStart;
        sound(ModSounds.MARI_DISTORT.get(), 0.7F);
        sound(ModSounds.MARI_STATIC.get(), 0.8F);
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
        // (High in sight, over what is said; down onto OMORI's eyes.)
        Vec3 eye = player.getEyePosition();
        fallFrom = eye.add(Vec3.directionFromRotation(LOOK_PITCH - 15, player.getYRot()).scale(FALL_FROM));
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

    /** The house coming down: glitching into being, then falling faster and faster, turning over, its screen to OMORI. */
    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        float t = fallen();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || t < 0 || mc.level == null) {
            return;
        }
        long now = Freeze.now();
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
        TvHouseRenderer.draw(pose, buffers, appear < 1 ? 0.55F + 0.45F * appear : 1, appear < 1 ? 1 : 0.35F, now / 60, TvHouseRenderer.BARS, now / 50F, now / 50F);
        buffers.endBatch();
        pose.popPose();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        stop();
    }
}
