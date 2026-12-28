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
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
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
 * growing end pointed; drawn back into where it came from. A dry one (its second phase): dead grey wood, long bone thorns,
 * curled brown leaves, its thread flickering unevenly; it trembles, snaps and falls in pieces.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class VinesRenderer {

    private static final ResourceLocation VINE = texture("wilted_vine"), THORN = texture("wilted_thorn"), WHITE = texture("white"),
            DRY_VINE = texture("dry_vine"), DRY_THORN = texture("dry_thorn"), DRY_LEAF = texture("dry_leaf");
    /** How much each block is turned on the last; how long its pointed end is. */
    private static final double TWIST = Math.toRadians(31), TIP = 0.6;
    private static final int RED = 0xFFFF1E2A, BARK = 0xFFFFFFFF, KNOT = 0xFF8A807C;
    /** Ticks before it snaps that a dry one trembles. */
    private static final int TREMBLES = 5;

    private record Shown(WiltedVines.Vine vine, long start) {
    }

    private static final List<Shown> SHOWN = new ArrayList<>();
    private static long ticks;
    /** For tests: how many dry ones have been seen to snap. */
    private static int snapped;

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
        return (int) SHOWN.stream().filter(s -> ticks - s.start - s.vine.delay() < s.vine.telegraph()).count();
    }

    public static int snappedForTests() {
        return snapped;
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
        SHOWN.removeIf(s -> ticks - s.start - s.vine.delay() >= s.vine.life());
        for (Shown s : SHOWN) {
            long age = ticks - s.start - s.vine.delay();
            if (age == s.vine.telegraph()) {
                Vec3 from = s.vine.from(), way = s.vine.shape().joints.get(1).subtract(from).normalize().scale(0.25);
                for (int i = 0; i < 4; i++) {
                    mc.level.addParticle(s.vine.dry() ? splinters() : ParticleTypes.SMOKE, from.x, from.y, from.z,
                            way.x * (i + 1) * 0.3, way.y * (i + 1) * 0.3, way.z * (i + 1) * 0.3);
                }
            }
            if (s.vine.dry() && age == s.vine.snapsAt()) {
                snapped++;
                RandomSource random = mc.level.random;
                List<Vec3> joints = s.vine.shape().joints;
                for (int k = 1; k < joints.size(); k += 2) {
                    Vec3 at = joints.get(k);
                    mc.level.addParticle(splinters(), at.x, at.y, at.z, (random.nextDouble() - 0.5) * 2,
                            random.nextDouble(), (random.nextDouble() - 0.5) * 2);
                }
            }
        }
    }

    /** Bits of dead twigs. */
    private static BlockParticleOption splinters() {
        return new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEAD_BUSH.defaultBlockState());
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
            if (age < 0 || age >= s.vine.telegraph()) {
                continue;
            }
            // Blinking, faster just before it comes; a dry one's unevenly.
            int beat = age > s.vine.telegraph() - 5 ? 2 : 4;
            boolean lit = s.vine.dry() ? Math.floorMod((int) (age * 2.3F) * 7 + s.vine.seed(), 5) > 1 : (int) age % beat < beat / 2;
            if (lit) {
                thread(threads, pose, s.vine.shape(), camera, light);
            }
        }
        buffers.endBatch(RenderType.entityTranslucentEmissive(WHITE));

        List<Shown> out = new ArrayList<>(), pieces = new ArrayList<>();
        List<Double> far = new ArrayList<>();
        for (Shown s : SHOWN) {
            float age = ticks - s.start + partial - s.vine.delay();
            double grown = s.vine.out(age);
            if (grown > 0.05) {
                out.add(s);
                far.add(grown);
            } else if (s.vine.dry() && age >= s.vine.snapsAt() && age < s.vine.life()) {
                pieces.add(s);
            }
        }
        for (boolean dry : new boolean[]{false, true}) {
            ResourceLocation wood = dry ? DRY_VINE : VINE;
            VertexConsumer bark = buffers.getBuffer(RenderType.entityCutoutNoCull(wood));
            for (int i = 0; i < out.size(); i++) {
                Shown s = out.get(i);
                if (s.vine.dry() == dry) {
                    Vec3 shake = trembles(s, partial);
                    draw(bark, pose, s.vine, far.get(i), shake, light);
                }
            }
            if (dry) {
                for (Shown s : pieces) {
                    pieces(bark, pose, s.vine, ticks - s.start + partial - s.vine.delay() - s.vine.snapsAt(), light);
                }
            }
            buffers.endBatch(RenderType.entityCutoutNoCull(wood));

            ResourceLocation prick = dry ? DRY_THORN : THORN;
            VertexConsumer thorns = buffers.getBuffer(RenderType.entityCutoutNoCull(prick));
            for (int i = 0; i < out.size(); i++) {
                Shown s = out.get(i);
                if (s.vine.dry() == dry) {
                    thorns(thorns, pose, s.vine, far.get(i), trembles(s, partial), light);
                }
            }
            buffers.endBatch(RenderType.entityCutoutNoCull(prick));
        }
        // The dead leaves still on its branches.
        VertexConsumer leaves = buffers.getBuffer(RenderType.entityCutoutNoCull(DRY_LEAF));
        for (int i = 0; i < out.size(); i++) {
            Shown s = out.get(i);
            if (s.vine.dry()) {
                leaves(leaves, pose, s.vine, far.get(i), trembles(s, partial), light);
            }
        }
        buffers.endBatch(RenderType.entityCutoutNoCull(DRY_LEAF));
        poseStack.popPose();
    }

    /** How a dry one shakes just before it snaps (nothing otherwise). */
    private static Vec3 trembles(Shown s, float partial) {
        float age = ticks - s.start + partial - s.vine.delay();
        if (!s.vine.dry() || age < s.vine.snapsAt() - TREMBLES) {
            return Vec3.ZERO;
        }
        double much = 0.015 + 0.04 * (age - (s.vine.snapsAt() - TREMBLES)) / TREMBLES;
        return new Vec3(Math.sin(age * 9.1 + s.vine.seed()) * much, Math.cos(age * 11.7) * much * 0.6,
                Math.sin(age * 7.3 + s.vine.seed() * 3) * much);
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
    private static void draw(VertexConsumer bark, PoseStack.Pose pose, WiltedVines.Vine vine, double out, Vec3 shake, int light) {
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
                Shapes.beam(bark, pose, a.add(shake), b.add(shake), shape.half[k] * point, k * TWIST + turned, BARK, light);
                at = cut;
            }
            if (k > 0 && shape.knot[k] && start < out - TIP) {
                Vec3 joint = shape.joints.get(k).add(shake), before = shape.joints.get(k).subtract(shape.joints.get(k - 1)).normalize();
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
            Shapes.beam(bark, pose, twig.from().add(shake), mid.add(shake), 0.05, turned + 0.3, BARK, light);
            Shapes.beam(bark, pose, mid.add(shake), end.add(shake), 0.025, turned + 0.9, BARK, light);
        }
    }

    /** A dry one snapped: its pieces flying apart and falling, {@code t} ticks after. */
    private static void pieces(VertexConsumer bark, PoseStack.Pose pose, WiltedVines.Vine vine, float t, int light) {
        VineShape shape = vine.shape();
        RandomSource random = RandomSource.create(vine.seed() * 17L + 1);
        float shrink = Mth.clamp(1 - t / WiltedVines.CRUMBLES, 0, 1);
        // Their flight is reckoned on half the ticks gone: the same way as far, half as fast (the user's).
        float u = t / 2;
        for (int k = 0; k + 1 < shape.joints.size(); k++) {
            Vec3 a = shape.joints.get(k), b = shape.joints.get(k + 1);
            Vec3 thrown = new Vec3(random.nextDouble() - 0.5, random.nextDouble() * 0.6, random.nextDouble() - 0.5).scale(0.18);
            Vec3 at = thrown.scale(u).add(0, -0.02 * u * u, 0);
            Vec3 middle = a.add(b).scale(0.5).add(at);
            // (Each piece turning as it goes.)
            double angle = (random.nextDouble() - 0.5) * 0.9 * u;
            Vec3 half = b.subtract(a).scale(0.42);
            double cos = Math.cos(angle), sin = Math.sin(angle);
            half = new Vec3(half.x * cos - half.z * sin, half.y, half.x * sin + half.z * cos);
            Shapes.beam(bark, pose, middle.subtract(half), middle.add(half), shape.half[k] * shrink, k * TWIST + u * 0.4, BARK, light);
        }
    }

    /**
     * Thorns out of its sides, every way and of many sizes (the same ones every time, of its seed), hooked back towards
     * where it came from; none on its point.
     */
    private static void thorns(VertexConsumer faces, PoseStack.Pose pose, WiltedVines.Vine vine, double out, Vec3 shake, int light) {
        VineShape shape = vine.shape();
        RandomSource random = RandomSource.create(vine.seed() * 31L + 7);
        boolean dry = vine.dry();
        for (double at = 0.2 + random.nextDouble() * 0.25; at < shape.length - 0.35;
             at += dry ? 0.12 + random.nextDouble() * 0.22 : 0.17 + random.nextDouble() * 0.3) {
            double angle = random.nextDouble() * Math.PI * 2, size = dry ? 0.22 + random.nextDouble() * 0.24 : 0.17 + random.nextDouble() * 0.18;
            if (at > out - 0.35) {
                continue;
            }
            Vec3 way = shape.at(at + 0.05).subtract(shape.at(at - 0.05)).normalize();
            Vec3[] across = Shapes.across(way, 0);
            Vec3 side = across[0].scale(Math.cos(angle)).add(across[1].scale(Math.sin(angle)));
            Vec3 foot = shape.at(at).add(side.scale(shape.halfAt(at) * 0.8)).add(shake);
            Vec3 base = way.scale(size * 0.42);
            Vec3 tip = side.scale(size).subtract(way.scale(size * 0.38));
            Shapes.sprite(faces, pose, foot.subtract(base).add(tip), foot.add(base).add(tip), foot.add(base), foot.subtract(base),
                    new float[]{0, 0, 1, 0, 1, 1, 0, 1}, 0xFFFFFFFF, light);
        }
    }

    /** A curled brown leaf hanging at the end of each dead branch, and a few along it. */
    private static void leaves(VertexConsumer faces, PoseStack.Pose pose, WiltedVines.Vine vine, double out, Vec3 shake, int light) {
        VineShape shape = vine.shape();
        RandomSource random = RandomSource.create(vine.seed() * 53L + 11);
        float[] whole = {0, 0, 1, 0, 1, 1, 0, 1};
        List<Vec3> hangs = new ArrayList<>();
        for (VineShape.Twig twig : shape.twigs) {
            if (twig.at() < out - 0.3) {
                hangs.add(twig.to());
            }
        }
        for (double at = 0.9 + random.nextDouble(); at < out - 0.5; at += 1.3 + random.nextDouble()) {
            hangs.add(shape.at(at));
        }
        for (Vec3 on : hangs) {
            double angle = random.nextDouble() * Math.PI, size = 0.16 + random.nextDouble() * 0.12;
            Vec3 half = new Vec3(Math.cos(angle), 0, Math.sin(angle)).scale(size / 2);
            Vec3 top = on.add(shake), bottom = top.add((random.nextDouble() - 0.5) * 0.1, -size, (random.nextDouble() - 0.5) * 0.1);
            Shapes.sprite(faces, pose, top.subtract(half), top.add(half), bottom.add(half), bottom.subtract(half), whole, 0xFFFFFFFF,
                    light);
        }
    }
}
