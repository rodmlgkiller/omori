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
 * STRANGER's ROSE bushes (stranger/Roses): the red marks on the boards, then thorny stems (textured blocks, thorns as
 * flat sprites) with leaves and blue roses (a little block and flat petals) shooting up out of them, and back
 * (RoseSprigs).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class RosesRenderer {

    static final ResourceLocation STEM = texture("rose_stem"), LEAF = texture("rose_leaf"), ROSE = texture("rose_head"),
            PETAL = texture("rose_petal"), THORN = texture("wilted_thorn"), WHITE = texture("white");
    /** Dry ones' (its second phase's). */
    static final ResourceLocation DRY_STEM = texture("dry_rose_stem"), DRY_LEAF = texture("dry_leaf"), DRY_ROSE = texture("dry_rose_head"),
            DRY_PETAL = texture("dry_rose_petal"), DRY_THORN = texture("dry_thorn");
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

    public static int rollingForTests() {
        return (int) SHOWN.stream().filter(s -> s.bush.dry() && !s.bush.path().isEmpty() && s.bush.rolled(ticks - s.start) > 0
                && s.bush.up(ticks - s.start) > 0).count();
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
        SHOWN.removeIf(s -> ticks - s.start >= s.bush.life());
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
            if (t >= 0 && t < s.bush.marked() + Roses.GROWS) {
                mark(marks, pose, s.bush.at(), t, s.bush.marked(), light);
            }
        }
        buffers.endBatch(RenderType.entityTranslucentEmissive(WHITE));

        RoseSprigs sprigs = new RoseSprigs(), dry = new RoseSprigs(true);
        for (Shown s : SHOWN) {
            float age = ticks - s.start + partial;
            double up = s.bush.up(age);
            if (up <= 0.02) {
                continue;
            }
            if (s.bush.dry() && !s.bush.path().isEmpty() && s.bush.rolled(age) > 0) {
                tumbleweed(dry, s.bush, age, up);
            } else {
                bush(s.bush.dry() ? dry : sprigs, s.bush, up);
            }
        }
        sprigs.draw(buffers, pose, 0xFFFFFFFF, light);
        for (ResourceLocation part : new ResourceLocation[]{STEM, THORN, LEAF, ROSE, PETAL}) {
            buffers.endBatch(RenderType.entityCutoutNoCull(part));
        }
        dry.draw(buffers, pose, 0xFFFFFFFF, light);
        for (ResourceLocation part : new ResourceLocation[]{DRY_STEM, DRY_THORN, DRY_LEAF, DRY_ROSE, DRY_PETAL}) {
            buffers.endBatch(RenderType.entityCutoutNoCull(part));
        }
        poseStack.popPose();
    }

    /** A square of red on the boards, its corners turned in, beating faster as the bush comes. */
    private static void mark(VertexConsumer out, PoseStack.Pose pose, Vec3 at, float t, int marked, int light) {
        boolean bright = t > marked - 5 ? (int) t % 2 == 0 : (int) (t / 3) % 2 == 0;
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

    /** A dry one torn loose, rolling: a ball of dead twigs and thorns turning as it goes, bouncing, a withered rose or two. */
    private static void tumbleweed(RoseSprigs sprigs, Roses.Bush bush, float age, double up) {
        float t = bush.rolled(age);
        Vec3 foot = bush.where(age);
        double hop = Math.abs(Math.sin(t * Math.PI / 9)) * 0.3, radius = 0.44 * Math.min(1, up + 0.2);
        Vec3 centre = foot.add(0, radius + hop * up, 0);
        Vec3 ahead = bush.where(age + 1).subtract(bush.where(age - 1)).multiply(1, 0, 1);
        ahead = ahead.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : ahead.normalize();
        Vec3 axis = new Vec3(-ahead.z, 0, ahead.x);
        double turned = -t * Roses.ROLL_SPEED / radius;
        RandomSource random = RandomSource.create(bush.seed() * 13L + 5);
        for (int i = 0; i < 16; i++) {
            Vec3 a = turn(point(random).scale(radius), axis, turned), b = turn(point(random).scale(radius), axis, turned);
            Vec3 mid = turn(point(random).scale(radius * 0.55), axis, turned);
            sprigs.stem(centre.add(a), centre.add(mid), 0.024, i, 0);
            sprigs.stem(centre.add(mid), centre.add(b), 0.018, i + 0.5, a.distanceTo(mid));
            Vec3 out = a.normalize().scale(0.14);
            sprigs.thorn(centre.add(a), mid.subtract(a).normalize().scale(0.045), out, new Vec3(0, 1, 0));
            if (i % 5 == 1) {
                sprigs.bloom(centre.add(b.scale(1.05)), b.normalize(), 0.16, i, new Vec3(0, 1, 0));
            }
            if (i % 3 == 0) {
                sprigs.leaf(centre.add(b), b.normalize().scale(0.13), axis.scale(0.05), new Vec3(0, 1, 0));
            }
        }
    }

    /** A point of a ball (its radius 1). */
    private static Vec3 point(RandomSource random) {
        double y = random.nextDouble() * 2 - 1, a = random.nextDouble() * Math.PI * 2, r = Math.sqrt(1 - y * y);
        return new Vec3(Math.cos(a) * r, y, Math.sin(a) * r);
    }

    /** {@code v} turned {@code angle} about {@code axis} (Rodrigues). */
    private static Vec3 turn(Vec3 v, Vec3 axis, double angle) {
        double cos = Math.cos(angle), sin = Math.sin(angle);
        return v.scale(cos).add(axis.cross(v).scale(sin)).add(axis.scale(axis.dot(v) * (1 - cos)));
    }

    /** A bush so far up: the same bush every time, of its seed. */

    private static void bush(RoseSprigs sprigs, Roses.Bush bush, double up) {
        RandomSource random = RandomSource.create(bush.seed() * 7L + 1);
        Vec3 foot = bush.at(), sky = new Vec3(0, 1, 0);
        int stems = 5 + random.nextInt(3);
        for (int i = 0; i < stems; i++) {
            double angle = i * Math.PI * 2 / stems + random.nextDouble() * 0.7, out = 0.12 + random.nextDouble() * 0.3;
            double tall = (0.45 + random.nextDouble() * 0.55) * up;
            Vec3 flat = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            Vec3 root = foot.add(flat.scale(0.06));
            Vec3 mid = foot.add(flat.scale(out * 0.75)).add((random.nextDouble() - 0.5) * 0.12, tall * 0.55, (random.nextDouble() - 0.5) * 0.12);
            // (A dry one's sagging: out further, not as high.)
            Vec3 top = foot.add(flat.scale(bush.dry() ? out * 1.6 : out)).add(0, bush.dry() ? tall * 0.8 : tall, 0);
            double turn = random.nextDouble() * Math.PI, petals = random.nextDouble() * Math.PI;
            double head = 0.3 + random.nextDouble() * 0.12;
            sprigs.stem(root, mid, 0.046, turn, 0);
            sprigs.stem(mid, top, 0.036, turn + 0.5, root.distanceTo(mid));
            for (int k = 0; k < 3; k++) {
                double at = 0.2 + k * 0.28 + random.nextDouble() * 0.12, around = random.nextDouble() * Math.PI * 2;
                Vec3 on = at < 0.5 ? root.lerp(mid, at * 2) : mid.lerp(top, (at - 0.5) * 2);
                Vec3 along = (at < 0.5 ? mid.subtract(root) : top.subtract(mid)).normalize();
                Vec3[] across = Shapes.across(along, 0);
                Vec3 side = across[0].scale(Math.cos(around)).add(across[1].scale(Math.sin(around)));
                sprigs.thorn(on.add(side.scale(0.04)), along.scale(0.05), side.scale(0.13).subtract(along.scale(0.05)), sky);
            }
            Vec3 leaf = flat.scale(0.7).add(0, 0.25, 0).normalize().scale(0.22 * up);
            sprigs.leaf(root.lerp(mid, 0.8), leaf, new Vec3(-flat.z, 0, flat.x).scale(0.09 * up), sky);
            if (i % (bush.dry() ? 2 : 3) != (bush.dry() ? 1 : 2) && up > 0.5) {
                // (Its withered heads hanging.)
                sprigs.bloom(top, bush.dry() ? flat.scale(0.9).add(0, -0.45, 0) : flat.scale(0.45).add(0, 1, 0),
                        head * (bush.dry() ? 0.8 : 1) * Math.min(1, (up - 0.5) * 2), petals, sky);
            }

        }
    }
}
