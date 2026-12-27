package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.WiltedVinesPayload;
import com.omori.omorimod.stranger.VineShape;
import com.omori.omorimod.stranger.WiltedVines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * STRANGER's vines (stranger/WiltedVines) drawn from the same times and the same crooked way (stranger/VineShape) as they
 * do their harm: a red thread blinking along where one will come, then the vine shooting along it, blocks of dry bark
 * turned one on the next, thick and thin, knotted, with short twigs; thorns (flat sprites) out of its sides every way, its
 * growing end pointed; drawn back into where it came from.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class VinesRenderer {

    private static final ResourceLocation VINE = texture("wilted_vine"), THORN = texture("wilted_thorn"), WHITE = texture("white");
    /** How much each block is turned on the last; how long its pointed end is. */
    private static final double TWIST = Math.toRadians(31), TIP = 0.6;
    private static final int RED = 0xFFFF1E2A, BARK = 0xFFFFFFFF, KNOT = 0xFF8A807C;

    private record Shown(WiltedVines.Vine vine, long start) {
    }

    private static final List<Shown> SHOWN = new ArrayList<>();
    private static long ticks;

    static {
        WiltedVinesPayload.clientHandler = payload -> {
            if (payload.vines().isEmpty()) {
                SHOWN.clear();
            } else {
                payload.vines().forEach(vine -> SHOWN.add(new Shown(vine, ticks)));
            }
        };
    }

    private VinesRenderer() {
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/effect/" + name + ".png");
    }

    /** For tests: how many vines there are to draw, and how many of them are still only marked. */
    public static int shownForTests() {
        return SHOWN.size();
    }

    public static int markedForTests() {
        return (int) SHOWN.stream().filter(s -> ticks - s.start - s.vine.delay() < WiltedVines.TELEGRAPH).count();
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            SHOWN.clear();
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        ticks++;
        SHOWN.removeIf(s -> ticks - s.start - s.vine.delay() >= WiltedVines.LIFE);
        for (Shown s : SHOWN) {
            if (ticks - s.start - s.vine.delay() == WiltedVines.TELEGRAPH) {
                Vec3 from = s.vine.from(), way = s.vine.shape().joints.get(1).subtract(from).normalize().scale(0.25);
                for (int i = 0; i < 4; i++) {
                    mc.level.addParticle(ParticleTypes.SMOKE, from.x, from.y, from.z, way.x * (i + 1) * 0.3, way.y * (i + 1) * 0.3, way.z * (i + 1) * 0.3);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        SHOWN.clear();
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        // (After the block entities: the stage's boards are drawn by one, and would cover the see-through threads.)
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || SHOWN.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        PoseStack poseStack = event.getPoseStack();
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        poseStack.pushPose();
        poseStack.translate(-camera.x, -camera.y, -camera.z);
        PoseStack.Pose pose = poseStack.last();
        int light = LightTexture.FULL_BRIGHT;

        VertexConsumer threads = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
        for (Shown s : SHOWN) {
            float age = ticks - s.start + partial - s.vine.delay();
            if (age < 0 || age >= WiltedVines.TELEGRAPH) {
                continue;
            }
            // Blinking, faster just before it comes.
            int beat = age > WiltedVines.TELEGRAPH - 5 ? 2 : 4;
            if ((int) age % beat < beat / 2) {
                thread(threads, pose, s.vine.shape(), camera, light);
            }
        }
        buffers.endBatch(RenderType.entityTranslucentEmissive(WHITE));

        List<Shown> out = new ArrayList<>();
        List<Double> far = new ArrayList<>();
        for (Shown s : SHOWN) {
            double grown = s.vine.out(ticks - s.start + partial - s.vine.delay());
            if (grown > 0.05) {
                out.add(s);
                far.add(grown);
            }
        }
        VertexConsumer bark = buffers.getBuffer(RenderType.entityCutoutNoCull(VINE));
        for (int i = 0; i < out.size(); i++) {
            draw(bark, pose, out.get(i).vine, far.get(i), light);
        }
        buffers.endBatch(RenderType.entityCutoutNoCull(VINE));

        VertexConsumer thorns = buffers.getBuffer(RenderType.entityCutoutNoCull(THORN));
        for (int i = 0; i < out.size(); i++) {
            thorns(thorns, pose, out.get(i).vine, far.get(i), light);
        }
        buffers.endBatch(RenderType.entityCutoutNoCull(THORN));
        poseStack.popPose();
    }

    /** The red thread along where it will go, and a little bar where it ends: thinner where it passes close to the eyes. */
    private static void thread(VertexConsumer threads, PoseStack.Pose pose, VineShape shape, Vec3 camera, int light) {
        for (int k = 0; k + 1 < shape.joints.size(); k++) {
            Vec3 a = shape.joints.get(k), b = shape.joints.get(k + 1);
            double thin = Mth.clamp(away(camera, a, b) / 2, 0.1, 1);
            Shapes.beam(threads, pose, a, b, 0.02 * thin, 0, RED, light);
        }
        Vec3 aim = shape.joints.get(shape.joints.size() - 1);
        double thin = Mth.clamp(camera.distanceTo(aim) / 2, 0.1, 1);
        Shapes.beam(threads, pose, aim.add(0, -0.05 * thin, 0), aim.add(0, 0.05 * thin, 0), 0.05 * thin, 0, RED, light);
    }

    /** How far {@code at} is from the line from {@code from} to {@code to}. */
    private static double away(Vec3 at, Vec3 from, Vec3 to) {
        Vec3 along = to.subtract(from);
        double t = Mth.clamp(at.subtract(from).dot(along) / Math.max(1e-6, along.lengthSqr()), 0, 1);
        return at.distanceTo(from.add(along.scale(t)));
    }

    /** The vine as far as it is grown: the knot it comes out of, its blocks (its end pointed), knots and twigs. */
    private static void draw(VertexConsumer bark, PoseStack.Pose pose, WiltedVines.Vine vine, double out, int light) {
        VineShape shape = vine.shape();
        double turned = Math.floorMod(vine.seed(), 7) * 0.45;
        Vec3 from = shape.joints.get(0), way = shape.joints.get(1).subtract(from).normalize();
        Shapes.beam(bark, pose, from.subtract(way.scale(0.14)), from.add(way.scale(0.16)), shape.half[0] * 1.7, turned + 0.4, KNOT, light);
        for (int k = 0; k + 1 < shape.joints.size() && shape.along(k) < out; k++) {
            double start = shape.along(k), end = Math.min(out, shape.along(k + 1));
            // Cut where its point narrows, so that it narrows by steps.
            double at = start;
            for (double cut : new double[]{out - TIP, out - TIP * 0.66, out - TIP * 0.33, end}) {
                if (cut <= at + 1e-4 || cut > end + 1e-4) {
                    continue;
                }
                double point = Mth.clamp((out - (at + cut) / 2) / TIP, 0.16, 1);
                Vec3 a = shape.at(at), b = shape.at(cut);
                // (A little longer, so that no gap shows at the joints.)
                if (cut < out - 0.05) {
                    b = b.add(b.subtract(a).normalize().scale(0.04));
                }
                Shapes.beam(bark, pose, a, b, shape.half[k] * point, k * TWIST + turned, BARK, light);
                at = cut;
            }
            if (k > 0 && shape.knot[k] && start < out - TIP) {
                Vec3 joint = shape.joints.get(k), before = joint.subtract(shape.joints.get(k - 1)).normalize();
                Shapes.beam(bark, pose, joint.subtract(before.scale(0.11)), joint.add(before.scale(0.09)), shape.half[k] * 1.45,
                        k * TWIST + turned + 0.6, KNOT, light);
            }
        }
        for (VineShape.Twig twig : shape.twigs) {
            if (twig.at() >= out - 0.1) {
                continue;
            }
            Vec3 end = twig.from().lerp(twig.to(), Mth.clamp((out - twig.at()) / 0.6, 0, 1));
            Vec3 mid = twig.from().lerp(end, 0.65);
            Shapes.beam(bark, pose, twig.from(), mid, 0.05, turned + 0.3, BARK, light);
            Shapes.beam(bark, pose, mid, end, 0.025, turned + 0.9, BARK, light);
        }
    }

    /**
     * Thorns out of its sides, every way and of many sizes (the same ones every time, of its seed), hooked back towards
     * where it came from; none on its point.
     */
    private static void thorns(VertexConsumer faces, PoseStack.Pose pose, WiltedVines.Vine vine, double out, int light) {
        VineShape shape = vine.shape();
        RandomSource random = RandomSource.create(vine.seed() * 31L + 7);
        for (double at = 0.2 + random.nextDouble() * 0.25; at < shape.length - 0.35; at += 0.17 + random.nextDouble() * 0.3) {
            double angle = random.nextDouble() * Math.PI * 2, size = 0.17 + random.nextDouble() * 0.18;
            if (at > out - 0.35) {
                continue;
            }
            Vec3 way = shape.at(at + 0.05).subtract(shape.at(at - 0.05)).normalize();
            Vec3[] across = Shapes.across(way, 0);
            Vec3 side = across[0].scale(Math.cos(angle)).add(across[1].scale(Math.sin(angle)));
            Vec3 foot = shape.at(at).add(side.scale(shape.halfAt(at) * 0.8));
            Vec3 base = way.scale(size * 0.42);
            Vec3 tip = side.scale(size).subtract(way.scale(size * 0.38));
            Shapes.sprite(faces, pose, foot.subtract(base).add(tip), foot.add(base).add(tip), foot.add(base), foot.subtract(base),
                    new float[]{0, 0, 1, 0, 1, 1, 0, 1}, 0xFFFFFFFF, light);
        }
    }
}
