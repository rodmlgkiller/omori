package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.RosePayload;
import com.omori.omorimod.stranger.Roses;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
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
 * STRANGER's ROSE bushes (stranger/Roses): the red marks on the boards, then thorny stems (blocks, thorns as flat
 * sprites) with leaves and blue roses (a little block and flat petals) shooting up out of them, and back.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class RosesRenderer {

    static final ResourceLocation STEM = texture("rose_stem"), LEAF = texture("rose_leaf"), ROSE = texture("rose_head"),
            PETAL = texture("rose_petal"), THORN = texture("wilted_thorn"), WHITE = texture("white");
    static final float[] WHOLE = {0, 0, 1, 0, 1, 1, 0, 1};

    private static final class Shown {
        final Roses.Bush bush;
        final long start;

        Shown(Roses.Bush bush, long start) {
            this.bush = bush;
            this.start = start;
        }
    }

    private static final List<Shown> SHOWN = new ArrayList<>();
    private static long ticks;

    static {
        RosePayload.clientHandler = payload -> {
            if (payload.bushes().isEmpty()) {
                SHOWN.clear();
            } else {
                payload.bushes().forEach(bush -> SHOWN.add(new Shown(bush, ticks)));
            }
        };
    }

    private RosesRenderer() {
    }

    static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/effect/" + name + ".png");
    }

    /** The bush that wrapped someone is on the boards no more. */
    static void taken(Vec3 at) {
        SHOWN.removeIf(s -> s.bush.at().distanceTo(at) < 0.1);
    }

    /** For tests: how many bushes there are to draw, and how many of them are up. */
    public static int shownForTests() {
        return SHOWN.size();
    }

    public static int upForTests() {
        return (int) SHOWN.stream().filter(s -> s.bush.up(ticks - s.start) > 0).count();
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (Minecraft.getInstance().level == null) {
            SHOWN.clear();
            return;
        }
        if (Minecraft.getInstance().isPaused()) {
            return;
        }
        ticks++;
        SHOWN.removeIf(s -> ticks - s.start >= s.bush.delay() + Roses.MARKED + Roses.GROWS + Roses.STAYS + Roses.SINKS);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        SHOWN.clear();
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        // (After the block entities: the stage's boards are drawn by one, and would cover the see-through marks.)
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
            float t = ticks - s.start + partial - s.bush.delay();
            if (t >= 0 && t < Roses.MARKED + Roses.GROWS) {
                mark(marks, pose, s.bush.at(), t, light);
            }
        }
        buffers.endBatch(RenderType.entityTranslucentEmissive(WHITE));

        for (ResourceLocation part : new ResourceLocation[]{STEM, LEAF, ROSE, PETAL, THORN}) {
            VertexConsumer faces = buffers.getBuffer(RenderType.entityCutoutNoCull(part));
            for (Shown s : SHOWN) {
                double up = s.bush.up(ticks - s.start + partial);
                if (up > 0.02) {
                    bush(faces, pose, part, s.bush, up, light);
                }
            }
            buffers.endBatch(RenderType.entityCutoutNoCull(part));
        }
        poseStack.popPose();
    }

    /** A square of red on the boards, its corners turned in, beating faster as the bush comes. */
    private static void mark(VertexConsumer out, PoseStack.Pose pose, Vec3 at, float t, int light) {
        boolean bright = t > Roses.MARKED - 5 ? (int) t % 2 == 0 : (int) (t / 3) % 2 == 0;
        double r = Math.min(0.52, 0.16 + t * 0.06);
        Vec3 c = at.add(0, 0.013, 0);
        Shapes.sprite(out, pose, c.add(-r, 0, -r), c.add(r, 0, -r), c.add(r, 0, r), c.add(-r, 0, r), WHOLE,
                bright ? 0x55FF1E2A : 0x30C81420, light);
        int line = bright ? 0xE8FF1E2A : 0x90C81420;
        for (int i = 0; i < 4; i++) {
            Vec3 a = corner(c, r, i), b = corner(c, r, i + 1);
            Shapes.beam(out, pose, a, b, 0.022, 0, line, light);
        }
    }

    private static Vec3 corner(Vec3 c, double r, int i) {
        return switch (Math.floorMod(i, 4)) {
            case 0 -> c.add(-r, 0, -r);
            case 1 -> c.add(r, 0, -r);
            case 2 -> c.add(r, 0, r);
            default -> c.add(-r, 0, r);
        };
    }

    /** That part ({@code part}'s texture) of a bush so far up: the same bush every time, of its seed. */
    private static void bush(VertexConsumer out, PoseStack.Pose pose, ResourceLocation part, Roses.Bush bush, double up, int light) {
        RandomSource random = RandomSource.create(bush.seed() * 7L + 1);
        Vec3 foot = bush.at();
        int stems = 5 + random.nextInt(3);
        for (int i = 0; i < stems; i++) {
            double angle = i * Math.PI * 2 / stems + random.nextDouble() * 0.7, out1 = 0.12 + random.nextDouble() * 0.3;
            double tall = (0.45 + random.nextDouble() * 0.55) * up;
            Vec3 flat = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            Vec3 root = foot.add(flat.scale(0.06));
            Vec3 mid = foot.add(flat.scale(out1 * 0.75)).add((random.nextDouble() - 0.5) * 0.12, tall * 0.55, (random.nextDouble() - 0.5) * 0.12);
            Vec3 top = foot.add(flat.scale(out1)).add(0, tall, 0);
            double turn = random.nextDouble() * Math.PI, petals = random.nextDouble() * Math.PI;
            boolean blooms = i % 3 != 2;
            float head = (float) (0.3 + random.nextDouble() * 0.12);
            if (part == STEM) {
                Shapes.beam(out, pose, root, mid, 0.035, turn, 0xFFFFFFFF, light);
                Shapes.beam(out, pose, mid, top, 0.026, turn + 0.5, 0xFFFFFFFF, light);
                if (blooms && up > 0.5) {
                    // The hip under its bloom.
                    double size = head * Math.min(1, (up - 0.5) * 2);
                    Vec3 face = flat.scale(0.45).add(0, 1, 0).normalize();
                    Shapes.beam(out, pose, top.subtract(face.scale(0.03)), top.add(face.scale(0.045)), size * 0.2, petals, 0xFFFFFFFF, light);
                }
            } else if (part == THORN) {
                for (int k = 0; k < 3; k++) {
                    double at = 0.2 + k * 0.28 + random.nextDouble() * 0.12, around = random.nextDouble() * Math.PI * 2;
                    Vec3 on = at < 0.5 ? root.lerp(mid, at * 2) : mid.lerp(top, (at - 0.5) * 2);
                    Vec3 along = (at < 0.5 ? mid.subtract(root) : top.subtract(mid)).normalize();
                    Vec3[] across = Shapes.across(along, 0);
                    Vec3 side = across[0].scale(Math.cos(around)).add(across[1].scale(Math.sin(around)));
                    Vec3 base = along.scale(0.05), tip = side.scale(0.13).subtract(along.scale(0.05));
                    Vec3 on2 = on.add(side.scale(0.025));
                    Shapes.sprite(out, pose, on2.subtract(base).add(tip), on2.add(base).add(tip), on2.add(base), on2.subtract(base), WHOLE,
                            0xFFFFFFFF, light);
                }
            } else {
                // (The randoms of the thorns drawn all the same, so that every part agrees.)
                for (int k = 0; k < 3; k++) {
                    random.nextDouble();
                    random.nextDouble();
                }
            }
            if (part == LEAF) {
                Vec3 on = root.lerp(mid, 0.8);
                Vec3 along = flat.scale(0.7).add(0, 0.25, 0).normalize().scale(0.22 * up);
                Vec3 half = new Vec3(-flat.z, 0, flat.x).scale(0.09 * up);
                Shapes.sprite(out, pose, on.add(along).subtract(half), on.add(along).add(half), on.add(half), on.subtract(half), WHOLE,
                        0xFFFFFFFF, light);
            }
            if (blooms && up > 0.5) {
                double size = head * Math.min(1, (up - 0.5) * 2);
                Vec3 face = flat.scale(0.45).add(0, 1, 0).normalize();
                Vec3[] across = Shapes.across(face, petals);
                Vec3 a = across[0].scale(size / 2), b = across[1].scale(size / 2);
                if (part == ROSE) {
                    Shapes.sprite(out, pose, top.add(face.scale(0.05)).subtract(a).subtract(b), top.add(face.scale(0.05)).add(a).subtract(b),
                            top.add(face.scale(0.05)).add(a).add(b), top.add(face.scale(0.05)).subtract(a).add(b), WHOLE, 0xFFFFFFFF, light);
                } else if (part == PETAL) {
                    for (int p = 0; p < 4; p++) {
                        Vec3 way = p % 2 == 0 ? across[0].scale(p == 0 ? 1 : -1) : across[1].scale(p == 1 ? 1 : -1);
                        Vec3 wide = face.cross(way).normalize().scale(size * 0.34);
                        Vec3 rim = top.add(way.scale(size * 0.55)).add(face.scale(size * 0.3));
                        Shapes.sprite(out, pose, rim.subtract(wide), rim.add(wide), top.add(wide.scale(0.5)), top.subtract(wide.scale(0.5)),
                                WHOLE, 0xFFFFFFFF, light);
                    }
                }
            }
        }
    }
}
