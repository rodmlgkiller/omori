package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.AngryOwnEyes;
import com.omori.omorimod.client.BentLimbs;
import com.omori.omorimod.client.CameraFix;
import com.omori.omorimod.client.KnifeDisplay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * STRANGER's roses before the eyes of the one they hold, in blocks and flat sprites as the bushes are (RoseSprigs):
 * stems winding round the edges of their view, thorns turned in, blue roses on them; and both their arms (their own
 * skin's, what they hold in their fists) wrapped in them, raised before them as if bound. The arm that strikes lunges.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class RoseGripView {

    /** Tan of half the 70 degrees the game draws the hands with: how much of a block half the view's height is, a block off. */
    private static final double HALF_VIEW = 0.7002;

    /** Whether both arms were drawn this frame (then the game's other hand is left out too). */
    private static boolean ownArms;
    /** For tests: how many frames of it have been drawn, and how many arms in the last. */
    private static int frames, arms;

    private RoseGripView() {
    }

    public static int framesForTests() {
        return frames;
    }

    public static int armsForTests() {
        return arms;
    }

    /** (Last: a skill's own arms, drawn by another of these, come before these roses'; the roses round the view stay.) */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onRenderHand(RenderHandEvent event) {
        if (event.getHand() == InteractionHand.OFF_HAND) {
            if (ownArms) {
                ownArms = false;
                event.setCanceled(true);
            }
            return;
        }
        ownArms = false;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        if (me == null || mc.getCameraEntity() != me || CameraFix.cinematic()) {
            return;
        }
        float partial = event.getPartialTick();
        float[] held = RoseGripClient.state(me.getUUID(), partial);
        if (held == null) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        MultiBufferSource buffers = event.getMultiBufferSource();
        long seed = me.getUUID().getMostSignificantBits();
        pose.pushPose();
        // (Less of the hands' swaying as one looks about: the stems are all round the view.)
        pose.mulPose(Axis.YP.rotationDegrees(-(me.getViewYRot(partial) - Mth.lerp(partial, me.yBobO, me.yBob)) * 0.06F));
        pose.mulPose(Axis.XP.rotationDegrees(-(me.getViewXRot(partial) - Mth.lerp(partial, me.xBobO, me.xBob)) * 0.06F));
        RoseSprigs round = new RoseSprigs(RoseGripClient.dry(me.getUUID()));
        frame(round, (double) mc.getWindow().getWidth() / mc.getWindow().getHeight(), held[0], held[1], seed);
        round.draw(buffers, pose.last(), RoseGripClient.tint(held[1]), LightTexture.FULL_BRIGHT);
        pose.popPose();
        frames++;
        arms = 0;
        if (!event.isCanceled() && !me.isInvisible()) {
            arm(event, me, true, held, seed);
            arm(event, me, false, held, seed);
            arms = 2;
            ownArms = true;
            event.setCanceled(true);
        }
    }

    /** A point of the view ({@code x}, {@code y}: from its middle, in halves of its height), {@code d} blocks off. */
    private static Vec3 at(double x, double y, double d) {
        return new Vec3(x * HALF_VIEW * d, y * HALF_VIEW * d, -d);
    }

    /**
     * Two stems along each edge of the view, winding, growing from its corners to its middle ({@code grown}), thorns
     * turned in and leaves on them; blue roses at the corners and here and there along the edges. Drawn in as they dig
     * in ({@code digs}).
     */
    private static void frame(RoseSprigs sprigs, double aspect, float grown, float digs, long seed) {
        RandomSource random = RandomSource.create(seed);
        Vec3 up = new Vec3(0, 1, 0);
        for (int edge = 0; edge < 4; edge++) {
            boolean flat = edge < 2;
            double reach = (flat ? aspect : 1) + 0.08;
            // Which way is the middle of the view from there.
            double tx = flat ? 0 : edge == 2 ? 1 : -1, ty = flat ? edge == 0 ? -1 : 1 : 0;
            for (int strand = 0; strand < 2; strand++) {
                int n = (int) Math.ceil(2 * reach / 0.09);
                double phase = random.nextDouble() * 6.3, width = strand == 0 ? 0.06 : 0.046;
                Vec3[] points = new Vec3[n + 1];
                double[] depth = new double[n + 1];
                for (int i = 0; i <= n; i++) {
                    double along = -reach + 2 * reach * i / n;
                    double in = 0.05 + strand * 0.085 + Math.sin(along * (4 + strand * 1.4) + phase) * (0.048 + strand * 0.012)
                            + random.nextDouble() * 0.018 + digs * 0.05;
                    double x = flat ? along : tx * (in - aspect), y = flat ? ty * (in - 1) : along;
                    depth[i] = 0.62 + strand * 0.015 + 0.035 * Math.sin(along * 6.5 + phase * 2);
                    points[i] = at(x, y, depth[i]);
                }
                int shown = (int) Math.ceil(grown * n / 2);
                double half = width / 2 * HALF_VIEW * 0.62;
                if (2 * shown >= n) {
                    sprigs.run(points, 0, n, half);
                } else {
                    sprigs.run(points, 0, shown, half);
                    sprigs.run(points, n - shown, n, half);
                }
                for (int i = 1; i < n; i++) {
                    double lean = random.nextDouble() - 0.5, length = 0.07 + random.nextDouble() * 0.045;
                    if (i > shown && i < n - shown) {
                        continue;
                    }
                    double k = HALF_VIEW * depth[i];
                    if ((i + strand) % 3 == 0) {
                        Vec3 tip = new Vec3(tx + (flat ? lean : 0), ty + (flat ? 0 : lean), 0).normalize().scale(length * k);
                        Vec3 way = points[i + 1].subtract(points[i - 1]).normalize();
                        sprigs.thorn(points[i].add(tip.scale(0.2)), way.scale(0.028 * k), tip, up);
                    }
                    if ((i + strand * 2) % 5 == 2) {
                        double side = lean > 0 ? 1 : -1;
                        Vec3 way = new Vec3(tx * side + (flat ? 0.5 : 0), ty * side + (flat ? 0 : 0.5), 0.25).normalize();
                        Vec3 across = new Vec3(-way.y, way.x, 0).normalize().scale(0.055 * k);
                        sprigs.leaf(points[i], way.scale(0.15 * k), across, up);
                    }
                }
            }
        }
        // {x, y, across, how far off}: the corners' (the lower ones before the arms), then along the edges.
        double wide = aspect / (16.0 / 9);
        double[][] roses = {{0.17 - aspect, 0.83, 0.36, 0.56}, {aspect - 0.19, 0.85, 0.31, 0.56}, {0.14 - aspect, -0.83, 0.31, 0.47},
                {aspect - 0.18, -0.82, 0.39, 0.47}, {-0.69 * wide, 0.9, 0.2, 0.57}, {0.61 * wide, 0.875, 0.24, 0.57},
                {-0.44 * wide, -0.89, 0.22, 0.57}, {0.86 * wide, -0.875, 0.18, 0.57}, {0.1 - aspect, 0.03, 0.21, 0.57},
                {aspect - 0.11, -0.11, 0.19, 0.57}};
        double open = Mth.clamp((grown - 0.35) / 0.65, 0, 1);
        for (double[] r : roses) {
            double turn = random.nextDouble() * Math.PI;
            if (open > 0) {
                double x = r[0] - Math.signum(r[0]) * digs * 0.03, y = r[1] - Math.signum(r[1]) * digs * 0.03;
                sprigs.bloom(at(x, y, r[3]), new Vec3(-x * 0.1, -y * 0.1, 1), r[2] * HALF_VIEW * r[3] * open, turn, up);
            }
        }
    }

    /** One arm raised before the eyes, wrapped, what it holds in its fist. */
    private static void arm(RenderHandEvent event, LocalPlayer me, boolean right, float[] held, long seed) {
        float partial = event.getPartialTick(), grown = held[0], digs = held[1], t = held[2];
        HumanoidArm side = right ? HumanoidArm.RIGHT : HumanoidArm.LEFT;
        InteractionHand hand = me.getMainArm() == side ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        ItemStack item = KnifeDisplay.shown(me, hand, me.getItemInHand(hand));
        // Its fist (to the right, up, ahead) and which way its forearm points (degrees) from its elbow to it, as the right's:
        // far enough and low enough across the view for its forearm to be seen wrapped.
        double x = 0.58, y = -0.32, ahead = 1.05, yaw = -55, pitch = 25;
        if (me.swinging && me.swingingArm == hand) {
            double k = Math.sin(Math.sqrt(me.getAttackAnim(partial)) * Math.PI);
            x -= 0.26 * k;
            y += 0.12 * k;
            ahead += 0.22 * k;
            yaw -= 12 * k;
            pitch -= 14 * k;
        }
        if (me.isUsingItem() && me.getUsedItemHand() == hand) {
            x = 0.24;
            y = -0.26 + 0.02 * Math.sin(t * 1.6);
            ahead = 0.85;
            yaw = -65;
            pitch = 35;
        }
        // (Straining against them, harder as they dig in.)
        double strain = 0.004 + 0.014 * digs;
        x += strain * Math.sin(t * (right ? 1.3 : 1.1));
        y += strain * Math.cos(t * (right ? 1.7 : 1.9));
        float[] v = new float[AngryOwnEyes.CHANNELS];
        v[AngryOwnEyes.RIGHT] = (float) x;
        v[AngryOwnEyes.UP] = (float) y;
        v[AngryOwnEyes.AHEAD] = (float) ahead;
        v[AngryOwnEyes.YAW] = (float) Math.toRadians(yaw);
        v[AngryOwnEyes.PITCH] = (float) Math.toRadians(pitch);
        // (Its knife cocked in its fist, its blade up and on: as the game holds it in its follow-ups' first moment.)
        v[AngryOwnEyes.WRIST] = 0.95F;
        Matrix4f m = mirrored(AngryOwnEyes.forearm(v), right);
        PoseStack pose = event.getPoseStack();
        MultiBufferSource buffers = event.getMultiBufferSource();
        pose.pushPose();
        pose.mulPose(m);
        if (right) {
            BentLimbs.ownArm(pose, buffers, event.getPackedLight(), me, 0);
        } else {
            BentLimbs.ownLeftArm(pose, buffers, event.getPackedLight(), me, 0);
        }
        boolean slim = me.getSkin().model() == PlayerSkin.Model.SLIM;
        Vector3f sky = new Matrix3f(m).transpose().transform(new Vector3f(0, 1, 0)).normalize();
        RoseSprigs coil = new RoseSprigs(RoseGripClient.dry(me.getUUID()));
        coil.arm(right ? slim ? -2 : -3 : -1, right ? 1 : slim ? 2 : 3, grown, digs, seed + (right ? 1 : 2), new Vec3(sky.x, sky.y, sky.z));
        coil.draw(buffers, pose.last(), RoseGripClient.tint(digs), LightTexture.FULL_BRIGHT);
        pose.popPose();
        if (!item.isEmpty()) {
            // (As the game puts what is held into a fist, from its arm's own space; a little smaller, so as not to hide all.)
            pose.pushPose();
            pose.mulPose(mirrored(AngryOwnEyes.knife(v), right));
            pose.mulPose(Axis.XP.rotationDegrees(-90));
            pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.translate((right ? 1 : -1) / 16F, 0.125F, -0.625F);
            pose.scale(0.6F, 0.6F, 0.6F);
            Minecraft.getInstance().getEntityRenderDispatcher().getItemInHandRenderer().renderItem(me, item,
                    right ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND : ItemDisplayContext.THIRD_PERSON_LEFT_HAND, !right, pose, buffers,
                    event.getPackedLight());
            pose.popPose();
        }
    }

    /** A left arm's place: a right one's, mirrored. */
    private static Matrix4f mirrored(Matrix4f m, boolean right) {
        return right ? m : new Matrix4f().scaling(-1, 1, 1).mul(m).scale(-1, 1, 1);
    }
}
