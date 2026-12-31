package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.client.BrightTypes;
import com.omori.omorimod.client.FollowUpMotion;
import com.omori.omorimod.client.LastStandClient;
import com.omori.omorimod.stranger.LastScene;
import com.omori.omorimod.stranger.OmoriShell;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import javax.annotation.Nullable;

/**
 * The black square before the eyes of those who only look on at the end of STRANGER's last stand (the user, 2026-12-31:
 * "los jugadores que vean por fuera el como omori (el npc separado del jugador) ataca a stranger veran un cuadrado negro
 * censurando la escena y luego ese cuadrado seguira en stranger hasta que el jugador principal de la animacion pueda ver de
 * nuevo"): as the eyes of whom it holds go black, over OMORI's shell and STRANGER both, the four numbers on it; as the RED
 * HANDS come, over STRANGER alone, and with it as they haul it off, all the way to its door; gone as the black lifts from
 * those eyes, at the same time and as slowly.
 *
 * <p>A square to whoever looks, from wherever they do (turned as their screen is): drawn nearer them than what it is
 * over, and as much smaller, so that it is as big to them as one of that size standing there; over whatever else is there,
 * nearer or not (a leaf falling, a limb of its SOMETHING: a censor's square is on the picture, not in it), unless a wall is
 * between; and never sunk in the floor.
 */
public final class LastSceneCensor {

    /** Blocks across: over the two of them; over STRANGER alone, and how high its middle is over the floor there. */
    private static final float BOTH = 3.5F, ALONE = 2.4F, LOW = 0.55F;
    /** How much nearer the one who looks than what it covers (blocks), and how near them at the nearest. */
    private static final double NEARER = 1.5, LEAST = 0.4;
    /** Ticks it takes to go from both of them to STRANGER, done as the RED HANDS are heard. */
    private static final float NARROWS = 6;
    /** How big the four numbers are on it (a sprite's pixel, of it across), and how far under its middle the newest stands (of half of it): the four within it. */
    private static final float NUMBERS = 0.0048F, NUMBERS_LOW = 0.7F;

    private static float acrossDrawn, sizeDrawn, alphaDrawn;
    private static int numbersDrawn;
    @Nullable
    private static Vec3 middleDrawn, cameraDrawn;
    private static long drawnAt;

    private LastSceneCensor() {
    }

    /** Whether that one is under it now, for this client. */
    public static boolean covers(Entity entity) {
        return LastStandClient.cutAt() >= 0 && entity.getId() == LastStandClient.stranger() && LastStandClient.onlooks()
                && LastStandClient.cutAge(0) >= LastScene.BLACK;
    }

    /** What it is over (the middle of that), at that tick. */
    private static Vec3 over(Minecraft mc, float t, float partial) {
        float alone = alone(t);
        if (alone < 1) {
            // (Both of them: halfway between STRANGER and OMORI's shell, wherever that stands.)
            Vec3 stranger = LastStandClient.center(), shell = stranger;
            for (AbstractClientPlayer player : mc.level.players()) {
                if (OmoriShell.is(player.getUUID())) {
                    shell = player.getPosition(partial);
                }
            }
            return stranger.lerp(shell, 0.5).add(0, 0.95, 0).lerp(stranger.add(0, LOW, 0), alone);
        }
        return LastStandClient.taken(t).add(0, LOW, 0);
    }

    /** How far from being over the two of them to being over STRANGER alone (0 to 1). */
    private static float alone(float t) {
        return FollowUpMotion.ease((t - LastScene.HANDS + NARROWS) / NARROWS);
    }

    /** Drawn, after the level (LastSceneRenderer: the world's own way round, from the camera). */
    static void draw(Minecraft mc, MultiBufferSource.BufferSource buffers, Camera camera, float t, float partial) {
        float alpha = LastScene.blackness(t, LastStandClient.steps());
        Vec3 eye = camera.getPosition(), on = over(mc, t, partial);
        if (alpha <= 0.003F || eye.distanceToSqr(on) > 96 * 96) {
            return;
        }
        float half = Mth.lerp(alone(t), BOTH, ALONE) / 2;
        Vec3 left = new Vec3(camera.getLeftVector()), up = new Vec3(camera.getUpVector());
        // (Shaken by each stab.)
        for (int at : LastScene.STABS) {
            float since = t - at;
            if (since >= 0 && since < 6) {
                float by = 0.09F * (1 - since / 6);
                on = on.add(left.scale(by * Mth.sin(since * 3.1F + at))).add(up.scale(by * Mth.cos(since * 2.7F + at)));
            }
        }
        Vec3 to = eye.subtract(on);
        double far = to.length(), nearer = far < 1e-3 ? 0 : Math.max(0, Math.min(NEARER, far - LEAST)) / far;
        Vec3 middle = on.add(to.scale(nearer));
        acrossDrawn = half * 2;
        half *= (float) (1 - nearer);
        double least = LastStandClient.leaves().y() + 0.02 + half * Math.abs(up.y);
        if (middle.y < least) {
            middle = new Vec3(middle.x, least, middle.z);
        }
        Vec3 from = middle.subtract(eye), a = left.scale(half), b = up.scale(half);
        RenderType type = seen(mc, eye, on) ? BrightTypes.over() : BrightTypes.plain();
        VertexConsumer out = buffers.getBuffer(type);
        int colour = Math.round(alpha * 255) << 24;
        Matrix4f m = new PoseStack().last().pose();
        for (Vec3 corner : new Vec3[]{from.add(a).add(b), from.add(a).subtract(b), from.subtract(a).subtract(b), from.subtract(a).add(b)}) {
            out.addVertex(m, (float) corner.x, (float) corner.y, (float) corner.z).setColor(colour);
        }
        buffers.endBatch(type);
        numbersDrawn = 0;
        if (t < LastScene.TAKEN + 10) {
            // (The numbers on it, as they are on the black of those it holds.)
            PoseStack pose = new PoseStack();
            Vec3 before = from.scale(1 - 0.05 / Math.max(0.2, from.length())).subtract(up.scale(half * NUMBERS_LOW));
            pose.translate(before.x, before.y, before.z);
            pose.mulPose(camera.rotation());
            float pixel = NUMBERS * half * 2;
            pose.scale(pixel, -pixel, pixel);
            numbersDrawn = LastStandClient.numbersAt(pose, buffers, t);
            buffers.endBatch();
        }
        sizeDrawn = half * 2;
        alphaDrawn = alpha;
        middleDrawn = middle;
        cameraDrawn = eye;
        drawnAt = Util.getMillis();
    }

    /** Whether there is nothing of the level's between that eye and that place. */
    private static boolean seen(Minecraft mc, Vec3 eye, Vec3 place) {
        return mc.getCameraEntity() == null || mc.level.clip(new ClipContext(eye, place, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE,
                mc.getCameraEntity())).getType() == HitResult.Type.MISS;
    }

    /**
     * For tests: how big it was in the last frame it was drawn (blocks across, where what it is over is), how black, how
     * many of the numbers were on it; not now: all 0.
     */
    public static float[] drawnForTests() {
        return Util.getMillis() - drawnAt < 500 ? new float[]{acrossDrawn, alphaDrawn, numbersDrawn} : new float[3];
    }

    /** For tests: whether that place in the world was hidden by it from where it was looked at in the last frame it was drawn. */
    public static boolean hidesForTests(Vec3 place) {
        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        if (middleDrawn == null || cameraDrawn == null || Util.getMillis() - drawnAt >= 500 || alphaDrawn < 1) {
            return false;
        }
        Vec3 look = new Vec3(camera.getLookVector()), left = new Vec3(camera.getLeftVector()), up = new Vec3(camera.getUpVector());
        double deep = place.subtract(cameraDrawn).dot(look), square = middleDrawn.subtract(cameraDrawn).dot(look);
        if (deep <= square) {
            return false;
        }
        Vec3 through = place.subtract(cameraDrawn).scale(square / deep).subtract(middleDrawn.subtract(cameraDrawn));
        return Math.abs(through.dot(left)) <= sizeDrawn / 2 && Math.abs(through.dot(up)) <= sizeDrawn / 2;
    }
}
