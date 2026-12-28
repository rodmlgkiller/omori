package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.StrangerStabPose;
import com.omori.omorimod.network.GladiusPayload;
import com.omori.omorimod.stranger.Gladius;
import com.omori.omorimod.stranger.StrangerArena;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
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
 * STRANGER's GLADIUS (stranger/Gladius) drawn from the same times as it does its harm: the red corridor on the boards,
 * then pink gladioli (ours): a stem of green blocks leaning away from STRANGER, long blades of leaves (flat sprites),
 * blossoms of a little block and flaring petals (flat sprites) up its upper side, a pointed bud at its end.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class GladiusRenderer {

    private static final ResourceLocation STEM = texture("gladius_stem"), LEAF = texture("gladius_leaf"), PETAL = texture("gladius_petal"),
            BUD = texture("gladius_bud"), WHITE = texture("white");
    /** A dry one's (its second phase). */
    private static final ResourceLocation DRY_STEM = texture("dry_gladius_stem"), DRY_LEAF = texture("dry_gladius_leaf"),
            DRY_PETAL = texture("dry_gladius_petal"), DRY_BUD = texture("dry_gladius_bud");
    private static final float[] WHOLE = {0, 0, 1, 0, 1, 1, 0, 1};

    private record Shown(Gladius.Cast cast, long start) {
    }

    private static final List<Shown> SHOWN = new ArrayList<>();
    private static long ticks;

    static {
        GladiusPayload.clientHandler = payload -> {
            if (payload.cast().flowers().isEmpty()) {
                SHOWN.clear();
            } else {
                SHOWN.add(new Shown(payload.cast(), ticks));
                StrangerStabPose.stab();
            }
        };
    }

    private GladiusRenderer() {
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/effect/" + name + ".png");
    }

    /** For tests: how many calls are shown, and how many of their flowers are out. */
    public static int shownForTests() {
        return SHOWN.size();
    }

    public static int outForTests() {
        return (int) SHOWN.stream().flatMap(s -> s.cast.flowers().stream().filter(f -> Gladius.grown(s.cast, f, ticks - s.start) > 0))
                .count();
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
        SHOWN.removeIf(s -> ticks - s.start >= s.cast.life());
        for (Shown s : SHOWN) {
            long age = ticks - s.start;
            for (Gladius.Flower flower : s.cast.flowers()) {
                long t = age - flower.delay();
                if (s.cast.dry()) {
                    // Bits of it as it comes out, and as it strikes the floor falling over.
                    if (t == 1 || t == Gladius.GROWS + Gladius.STANDS_DRY + Gladius.TOPPLES) {
                        Vec3 top = flower.at().add(Gladius.lean(s.cast, flower, age).scale(Gladius.height(flower) * (t == 1 ? 0.1 : 0.7)));
                        for (int i = 0; i < 3; i++) {
                            mc.level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEAD_BUSH.defaultBlockState()),
                                    top.x, top.y + 0.1, top.z, (mc.level.random.nextDouble() - 0.5) * 2, 0.6,
                                    (mc.level.random.nextDouble() - 0.5) * 2);
                        }
                    }
                    continue;
                }
                // A few petals shaken off as it opens, and as it goes back down.
                if (t == Gladius.GROWS || t == Gladius.GROWS + Gladius.STANDS) {
                    Vec3 top = flower.at().add(Gladius.lean(s.cast, flower).scale(Gladius.height(flower) * 0.7));
                    for (int i = 0; i < 2; i++) {
                        mc.level.addParticle(ParticleTypes.CHERRY_LEAVES, top.x + (mc.level.random.nextDouble() - 0.5) * 0.4, top.y,
                                top.z + (mc.level.random.nextDouble() - 0.5) * 0.4, 0, 0, 0);
                    }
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
        // (After the block entities: the stage's boards are drawn by one, and would cover the see-through mark.)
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

        VertexConsumer marks = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
        for (Shown s : SHOWN) {
            if (s.cast.dry()) {
                cracks(marks, pose, s.cast, ticks - s.start + partial, light);
            } else {
                mark(marks, pose, s.cast, ticks - s.start + partial, light, mc.level);
            }
        }
        buffers.endBatch(RenderType.entityTranslucentEmissive(WHITE));

        // One texture at a time, every flower's part of it.
        for (boolean dry : new boolean[]{false, true}) {
            for (ResourceLocation part : new ResourceLocation[]{STEM, LEAF, PETAL, BUD}) {
                ResourceLocation skin = !dry ? part : part == STEM ? DRY_STEM : part == LEAF ? DRY_LEAF : part == PETAL ? DRY_PETAL : DRY_BUD;
                VertexConsumer faces = buffers.getBuffer(RenderType.entityCutoutNoCull(skin));
                for (Shown s : SHOWN) {
                    if (s.cast.dry() != dry) {
                        continue;
                    }
                    float age = ticks - s.start + partial;
                    for (Gladius.Flower flower : s.cast.flowers()) {
                        double grown = Gladius.grown(s.cast, flower, age);
                        if (grown > 0.02) {
                            // (A dry one crumbling: shrinking at its very end.)
                            double left = dry ? Math.max(0, Math.min(1, (flower.delay() + Gladius.GROWS + Gladius.STANDS_DRY
                                    + Gladius.TOPPLES + Gladius.LIES - age) / 4)) : 1;
                            flower(faces, pose, part, s.cast, flower, grown * (0.35 + 0.65 * left),
                                    Gladius.lean(s.cast, flower, age), light);
                        }
                    }
                }
                buffers.endBatch(RenderType.entityCutoutNoCull(skin));
            }
        }
        poseStack.popPose();
    }

    /** The corridor on the boards (or over the ground): a red wash, its two edges, chevrons going away from STRANGER, blinking. */
    private static void mark(VertexConsumer out, PoseStack.Pose pose, Gladius.Cast cast, float age, int light, Level level) {
        float t = age - Gladius.STABS;
        double last = Gladius.MARKED + cast.length() * Gladius.WAVE + Gladius.GROWS;
        if (t < 0 || t > last) {
            return;
        }
        // It runs out from the blade as it strikes, then beats.
        double reach = cast.length() * Math.min(1, t / 4.0);
        boolean bright = t > last - 6 ? (int) t % 2 == 0 : (int) (t / 4) % 2 == 0;
        Vec3 way = cast.way(), side = new Vec3(-way.z, 0, way.x).scale(Gladius.WIDTH / 2);
        List<Vec3> line = line(level, cast.start(), way, reach);
        int wash = bright ? 0x66FF1E2A : 0x40C81420;
        for (int i = 1; i < line.size(); i++) {
            Vec3 a = line.get(i - 1), b = line.get(i);
            Shapes.sprite(out, pose, a.add(side), b.add(side), b.subtract(side), a.subtract(side), WHOLE, wash, light);
            for (int way2 = -1; way2 <= 1; way2 += 2) {
                Vec3 edge = side.scale(way2);
                Shapes.beam(out, pose, a.add(edge), b.add(edge), 0.035, 0, 0xE0FF1E2A, light);
            }
        }
        for (double at = 1.2; at < reach - 0.4; at += 1.8) {
            Vec3 point = on(line, at + 0.45).add(0, 0.006, 0);
            Vec3 back = on(line, at).add(0, 0.006, 0);
            Shapes.beam(out, pose, back.add(side.scale(0.55)), point, 0.04, 0, 0xC0FF4050, light);
            Shapes.beam(out, pose, back.subtract(side.scale(0.55)), point, 0.04, 0, 0xC0FF4050, light);
        }
    }

    /** A dry call's cracks on the floor: running out from the blade, a red line along each, flickering. */
    private static void cracks(VertexConsumer out, PoseStack.Pose pose, Gladius.Cast cast, float age, int light) {
        float t = age - Gladius.STABS;
        double last = Gladius.MARKED_DRY + cast.length() * 0.2 + 18 + Gladius.GROWS;
        if (t < 0 || t > last) {
            return;
        }
        double reach = cast.length() * Math.min(1, t / 5.0);
        int colour = Math.floorMod((int) (age * 1.9F), 7) < 4 ? 0xF0FF1E2A : 0x90C81420;
        for (int c = 0; c < cast.cracks().size(); c++) {
            List<Vec3> crack = cast.cracks().get(c);
            double along = 0;
            for (int i = 1; i < crack.size() && along < reach; i++) {
                Vec3 a = crack.get(i - 1), b = crack.get(i);
                double piece = Math.hypot(b.x - a.x, b.z - a.z);
                if (along + piece > reach) {
                    b = a.lerp(b, (reach - along) / piece);
                }
                Vec3 from = a.add(0, 0.014, 0), to = b.add(0, 0.014, 0);
                Vec3 side = new Vec3(-(to.z - from.z), 0, to.x - from.x).normalize().scale(0.32);
                Shapes.sprite(out, pose, from.add(side), to.add(side), to.subtract(side), from.subtract(side), WHOLE, 0x38FF1E2A, light);
                Shapes.beam(out, pose, from, to, 0.045, 0, colour, light);
                along += piece;
            }
        }
    }

    /**
     * The corridor's middle from {@code start}, {@code reach} on: on the stage straight; over other ground, half a block at
     * a time at the ground's height (StrangerArena).
     */
    private static List<Vec3> line(Level level, Vec3 start, Vec3 way, double reach) {
        Vec3 from = start.add(0, 0.012, 0);
        if (StrangerArena.onStage(level, start.x, start.y, start.z)) {
            return List.of(from, from.add(way.scale(reach)));
        }
        List<Vec3> line = new ArrayList<>(List.of(from));
        double height = start.y;
        for (double far = 0.5; far < reach + 0.5; far += 0.5) {
            Vec3 at = start.add(way.scale(Math.min(far, reach)));
            double ground = StrangerArena.floor(level, at.x, at.z, height);
            height = Double.isNaN(ground) ? height : ground;
            line.add(new Vec3(at.x, height + 0.012, at.z));
        }
        return line;
    }

    /** The point {@code far} along that line. */
    private static Vec3 on(List<Vec3> line, double far) {
        for (int i = 1; i < line.size(); i++) {
            Vec3 a = line.get(i - 1), b = line.get(i);
            double length = Math.hypot(b.x - a.x, b.z - a.z);
            if (far <= length || i == line.size() - 1) {
                return a.lerp(b, length < 1e-6 ? 0 : far / length);
            }
            far -= length;
        }
        return line.get(0);
    }

    /** That part ({@code part}'s texture) of one gladiolus, as far out as it is. */
    private static void flower(VertexConsumer out, PoseStack.Pose pose, ResourceLocation part, Gladius.Cast cast, Gladius.Flower flower,
                               double grown, Vec3 way, int light) {
        Vec3 foot = flower.at();

        double tall = Gladius.height(flower) * grown, size = flower.size();
        Vec3[] across = Shapes.across(way, 0);
        // Its upper side: where the blossoms open.
        Vec3 upper = new Vec3(0, 1, 0).subtract(way.scale(way.y));
        upper = upper.lengthSqr() < 1e-4 ? across[0] : upper.normalize();
        Vec3 beside = way.cross(upper).normalize();
        RandomSource random = RandomSource.create(flower.seed() * 13L + 5);
        double turn = random.nextDouble() * Math.PI;
        if (part == STEM) {
            Vec3 a = foot.add(way.scale(tall * 0.4)), b = foot.add(way.scale(tall * 0.75)), c = foot.add(way.scale(tall));
            Shapes.beam(out, pose, foot, a, 0.07 * size, turn, 0xFFFFFFFF, light);
            Shapes.beam(out, pose, a, b, 0.052 * size, turn + 0.4, 0xFFFFFFFF, light);
            Shapes.beam(out, pose, b, c, 0.034 * size, turn + 0.8, 0xFFFFFFFF, light);
        } else if (part == LEAF) {
            for (int i = 0; i < 3; i++) {
                double angle = turn + i * Math.PI * 2 / 3 + (random.nextDouble() - 0.5) * 0.6;
                Vec3 out1 = across[0].scale(Math.cos(angle)).add(across[1].scale(Math.sin(angle)));
                Vec3 root = foot.add(way.scale(tall * (0.04 + 0.08 * i))).add(out1.scale(0.05));
                Vec3 blade = way.add(out1.scale(0.32 + random.nextDouble() * 0.22)).normalize()
                        .scale(Math.max(0.05, tall * (0.55 + random.nextDouble() * 0.22)));
                Vec3 half = out1.cross(way).normalize().scale(0.11 * size);
                Shapes.sprite(out, pose, root.add(blade).subtract(half), root.add(blade).add(half), root.add(half), root.subtract(half),
                        WHOLE, 0xFFFFFFFF, light);
            }
        } else {
            for (int i = 0; i < 5; i++) {
                double at = 0.44 + i * 0.1, open = Mth.clamp((grown - at * 0.55) / 0.35, 0, 1);
                if (open <= 0) {
                    continue;
                }
                double s = (0.24 - i * 0.02) * size * open;
                double lean = (i % 2 == 0 ? 1 : -1) * (0.45 + random.nextDouble() * 0.3);
                Vec3 face = upper.scale(Math.cos(lean)).add(beside.scale(Math.sin(lean)));
                Vec3 on = foot.add(way.scale(tall * at)).add(face.scale(0.05 * size));
                Vec3 throat = on.add(face.scale(s * 0.55)).add(way.scale(s * 0.25));
                if (part == BUD) {
                    Shapes.beam(out, pose, on, throat, s * 0.3, turn + i, 0xFFFFFFFF, light);
                    continue;
                }
                // Its petals flaring from its throat: up along the stem, and to either side.
                for (int p = 0; p < 4; p++) {
                    double spread = p * Math.PI / 2 + 0.6;
                    Vec3 flare = way.scale(Math.cos(spread)).add(face.cross(way).normalize().scale(Math.sin(spread)))
                            .add(face.scale(0.7)).normalize();
                    Vec3 across2 = face.cross(flare).normalize().scale(s * 0.55);
                    Vec3 tip = throat.add(flare.scale(s));
                    Shapes.sprite(out, pose, tip.subtract(across2), tip.add(across2), throat.add(across2.scale(0.6)),
                            throat.subtract(across2.scale(0.6)), WHOLE, 0xFFFFFFFF, light);
                }
            }
            if (part != BUD) {
                return;
            }
            // The buds at its end.
            Vec3 top = foot.add(way.scale(tall));
            Shapes.beam(out, pose, top, top.add(way.scale(0.12 * size * grown)), 0.036 * size, turn + 0.7, 0xFFFFFFFF, light);
            Shapes.beam(out, pose, top.add(way.scale(0.12 * size * grown)), top.add(way.scale(0.22 * size * grown)), 0.016 * size,
                    turn + 1.1, 0xFFFFFFFF, light);
            for (int i = 0; i < 2; i++) {
                Vec3 on = foot.add(way.scale(tall * (0.9 + i * 0.05)));
                Vec3 out1 = upper.scale(0.7).add(beside.scale(i == 0 ? 0.7 : -0.7)).add(way).normalize();
                Shapes.beam(out, pose, on, on.add(out1.scale(0.12 * size * grown)), 0.028 * size, turn + i, 0xFFFFFFFF, light);
            }
        }
    }
}
