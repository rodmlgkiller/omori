package com.omori.omorimod.client;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * A camera of its own that goes along with this client's player, out of its head (a HAPPY OMORI's TRICKSHOT and FRENZY:
 * client/HappyClient says each frame where it would have it and what it looks at): a marker the game sees through (as
 * client/ForestStoryClient's cinematics), put there frame by frame.
 * <p>
 * It leaves OMORI's eyes as it begins, over {@link #OUT_MS}; it goes after where it is wanted a little behind it (no jolt
 * as what is wanted changes: a new moment of the skill, a turn), nearer the faster that changes; nothing of the world
 * comes between it and what it looks at (drawn in before it, as the game's own view from behind is); and it is back in
 * OMORI's head at once as it ends.
 */
final class ChaseCamera {

    /** How long it takes to leave OMORI's eyes (ms), and how quickly it goes after where it is wanted (each second: this many times the way left). */
    private static final float OUT_MS = 320, FOLLOWS = 16;
    /** How far before what is in its way it stays (blocks). */
    private static final double CLEAR = 0.3;

    @Nullable
    private static Marker marker;
    private static Vec3 at = Vec3.ZERO, looks = Vec3.ZERO;
    private static long began, last;

    private ChaseCamera() {
    }

    static boolean on() {
        return marker != null;
    }

    /** Where it is now, or null (not on). */
    @Nullable
    static Vec3 at() {
        return marker == null ? null : at;
    }

    /**
     * This frame: it would be at {@code eye}, looking at {@code target}; what it goes round is at {@code pivot} (out in the
     * open: OMORI's chest; nothing of the world comes between that and it). Begun now, from OMORI's eyes, if it was not on (and
     * not begun at all while something else has the camera: a scene's own.
     */
    static void put(Vec3 pivot, Vec3 eye, Vec3 target) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        if (me == null || mc.level == null) {
            return;
        }
        long now = Util.getMillis();
        if (marker == null) {
            if (mc.getCameraEntity() != me) {
                return;
            }
            marker = new Marker(EntityType.MARKER, mc.level);
            began = last = now;
            at = me.getEyePosition();
            looks = at.add(me.getLookAngle().scale(6));
            place();
            CameraFix.cameraOn(marker);
        }
        // (What is in its way: from what it goes round out to where it would be, no further than what is hit.)
        BlockHitResult hit = mc.level.clip(new ClipContext(pivot, eye, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, me));
        if (hit.getType() != HitResult.Type.MISS) {
            Vec3 back = eye.subtract(pivot);
            double far = Math.max(0.4, hit.getLocation().distanceTo(pivot) - CLEAR);
            eye = back.lengthSqr() < 1e-6 ? eye : pivot.add(back.normalize().scale(Math.min(far, back.length())));
        }
        float dt = Math.min(0.1F, (now - last) / 1000F);
        last = now;
        // (Out of its eyes: slowly at first; then right after where it is wanted.)
        float out = Mth.clamp((now - began) / OUT_MS, 0, 1), k = 1 - (float) Math.exp(-dt * FOLLOWS * (0.25F + 0.75F * out * out));
        at = at.lerp(eye, k);
        looks = looks.lerp(target, k);
        place();
        if (mc.getCameraEntity() != marker) {
            // (Something took the camera meanwhile and gave it back to its player: its own again.)
            CameraFix.cameraOn(marker);
        }
    }

    private static void place() {
        Vec3 to = looks.subtract(at);
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z)), pitch = (float) -Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z)));
        marker.moveTo(at.x, at.y, at.z, yaw, pitch);
        marker.setOldPosAndRot();
    }

    /** Back in OMORI's head. */
    static void end() {
        Minecraft mc = Minecraft.getInstance();
        if (marker != null && mc.player != null && mc.getCameraEntity() == marker) {
            CameraFix.cameraOn(mc.player);
        }
        marker = null;
    }
}
