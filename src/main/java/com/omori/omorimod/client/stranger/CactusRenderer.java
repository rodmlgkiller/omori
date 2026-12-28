package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.stranger.StrangerCactus;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.RandomSource;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * STRANGER's cacti (stranger/StrangerCactus): cubes of green ribbed skin (ours), their spines flat sprites, a flower of
 * little slabs on some; the red mark on the boards before one comes up; a shake when struck, darker as it is cut.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class CactusRenderer extends EntityRenderer<StrangerCactus> {

    private static final ResourceLocation SKIN = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/entity/stranger_cactus.png");
    private static final ResourceLocation SPINE = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/entity/stranger_cactus_spine.png");
    private static final ResourceLocation WHITE = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/effect/white.png");
    /** A dry one's (its second phase): its husk, its bone needles. */
    private static final ResourceLocation DRY_SKIN = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/entity/stranger_cactus_dry.png");
    private static final ResourceLocation DRY_SPINE = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID,
            "textures/entity/stranger_cactus_spine_dry.png");
    /** For tests: how many dry ones have been drawn bursting. */
    private static int bursts;

    /** A part of it: x0, y0, z0, x1, y1, z1 (blocks, at size 1). */
    private record Part(double x0, double y0, double z0, double x1, double y1, double z1) {
    }

    public CactusRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(StrangerCactus cactus) {
        return cactus.dry() ? DRY_SKIN : SKIN;
    }

    public static int burstsForTests() {
        return bursts;
    }

    /** (Its spines flying further than its box: drawn whenever it bursts.) */
    @Override
    public boolean shouldRender(StrangerCactus cactus, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return cactus.bursting() || super.shouldRender(cactus, frustum, x, y, z);
    }

    @Override
    public void render(StrangerCactus cactus, float yaw, float partial, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float age = cactus.tickCount + partial;
        float out = cactus.out(partial);
        if (out <= 0) {
            return;
        }
        float size = cactus.size();
        double height = cactus.getBbHeight() + 0.15;
        if (cactus.bursting()) {
            burst(cactus, age - cactus.fuse(), poseStack.last(), buffers, light);
            super.render(cactus, yaw, partial, poseStack, buffers, light);
            return;
        }
        boolean dry = cactus.dry();
        // (A dry one's fuse lit: how far to its burst, 0 to 1.)
        float lit = dry ? Mth.clamp(1 - (cactus.fuse() - age) / StrangerCactus.WARNS, 0, 1) : 0;
        poseStack.pushPose();
        poseStack.translate(0, -(1 - out) * height, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(-cactus.getYRot()));
        float since = age - cactus.shookAt;
        if (since >= 0 && since < 10) {
            poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(since * 2.3F) * 9 * (1 - since / 10)));
        }
        if (lit > 0) {
            poseStack.translate(Mth.sin(age * 4.9F) * 0.03 * lit, 0, Mth.cos(age * 6.1F) * 0.03 * lit);
            poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(age * 3.7F) * 7 * lit));
            float swell = 1 + 0.12F * lit * (0.6F + 0.4F * Mth.sin(age * 2.6F));
            poseStack.scale(swell, 1, swell);
        }
        poseStack.scale(size, size, size);
        PoseStack.Pose pose = poseStack.last();
        // (Darker the more it is cut: nearly half by the time it breaks.)
        float dark = 1 - 0.42F * Math.min(cactus.cut(), StrangerCactus.BREAKS) / StrangerCactus.BREAKS;
        // (Lit: flashing red.)
        float flash = lit > 0 && (int) (age * (1 + lit)) % 4 < 2 ? 0.55F * lit : 0;
        int skin = FastColor.ARGB32.colorFromFloat(1, dark, dark * (1 - flash), dark * (1 - flash));
        List<Part> parts = parts(cactus.shape());

        VertexConsumer body = buffers.getBuffer(RenderType.entityCutoutNoCull(dry ? DRY_SKIN : SKIN));
        for (Part p : parts) {
            Shapes.box(body, pose, p.x0, p.y0, p.z0, p.x1, p.y1, p.z1, skin, light);
            // Ridges down the middle of its wider sides.
            if (p.x1 - p.x0 >= 0.3 && p.y1 - p.y0 > 0.3) {
                double mx = (p.x0 + p.x1) / 2, mz = (p.z0 + p.z1) / 2;
                Shapes.box(body, pose, mx - 0.025, p.y0, p.z0 - 0.025, mx + 0.025, p.y1 - 0.03, p.z0, skin, light);
                Shapes.box(body, pose, mx - 0.025, p.y0, p.z1, mx + 0.025, p.y1 - 0.03, p.z1 + 0.025, skin, light);
                Shapes.box(body, pose, p.x0 - 0.025, p.y0, mz - 0.025, p.x0, p.y1 - 0.03, mz + 0.025, skin, light);
                Shapes.box(body, pose, p.x1, p.y0, mz - 0.025, p.x1 + 0.025, p.y1 - 0.03, mz + 0.025, skin, light);
            }
        }
        VertexConsumer spines = buffers.getBuffer(RenderType.entityCutoutNoCull(dry ? DRY_SPINE : SPINE));
        int spine = FastColor.ARGB32.colorFromFloat(1, dark, dark, dark);
        for (Part p : parts) {
            spines(spines, pose, p, spine, light);
        }
        if (cactus.flower() > 0) {
            VertexConsumer petals = buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));
            Vector3f colour = StrangerCactus.petal(cactus.flower());
            if (dry) {
                // (Withered: its colour browned.)
                colour = new Vector3f(colour.x * 0.35F + 0.26F, colour.y * 0.3F + 0.17F, colour.z * 0.3F + 0.1F);
            }
            for (Vec3 at : flowers(cactus.shape())) {
                flower(petals, pose, at, colour, light);
            }
        }
        poseStack.popPose();
        super.render(cactus, yaw, partial, poseStack, buffers, light);
    }

    /**
     * The red marks on the boards where they come up, after the block entities: the stage's boards are drawn by one, and
     * would cover them.
     */
    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || mc.level == null) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        PoseStack poseStack = event.getPoseStack();
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        boolean any = false;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof StrangerCactus cactus) {
                float age = cactus.tickCount + partial;
                boolean comes = age < cactus.marked() + StrangerCactus.RISES * 0.6F;
                boolean warns = cactus.dry() && !cactus.bursting() && cactus.fuse() - age <= StrangerCactus.WARNS;
                if (!comes && !warns) {
                    continue;
                }
                poseStack.pushPose();
                poseStack.translate(cactus.getX() - camera.x, cactus.getY() - camera.y, cactus.getZ() - camera.z);
                if (comes) {
                    mark(cactus, age, poseStack, buffers);
                }
                if (warns) {
                    ring(buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE)), poseStack.last(),
                            1 - (cactus.fuse() - age) / StrangerCactus.WARNS, age);
                }
                poseStack.popPose();
                any = true;
            }
        }
        if (any) {
            buffers.endBatch(RenderType.entityTranslucentEmissive(WHITE));
        }
    }

    /** Where a lit one's spines will reach: a ragged red ring on the floor, beating faster as it is about to burst. */
    private static void ring(VertexConsumer out, PoseStack.Pose pose, float lit, float age) {
        int colour = (int) (age * (1 + 2 * lit)) % 5 < 3 ? 0xE0FF1E2A : 0x80C81420;
        double r = StrangerCactus.BLAST;
        int pieces = 22;
        for (int i = 0; i < pieces; i++) {
            if (i % 2 == 1 && lit < 0.6F) {
                continue;
            }
            double a = i * Math.PI * 2 / pieces, b = (i + 0.8) * Math.PI * 2 / pieces;
            Shapes.beam(out, pose, new Vec3(Math.cos(a) * r, 0.02, Math.sin(a) * r), new Vec3(Math.cos(b) * r, 0.02, Math.sin(b) * r),
                    0.02 + 0.02 * lit, 0, colour, LightTexture.FULL_BRIGHT);
        }
    }

    /** Bursting: needles flying out from where it stood, every way, falling as they go. */
    private static void burst(StrangerCactus cactus, float t, PoseStack.Pose pose, MultiBufferSource buffers, int light) {
        if (t < 0 || t >= StrangerCactus.BURSTS) {
            return;
        }
        bursts++;
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(DRY_SPINE));
        RandomSource random = RandomSource.create(cactus.getId() * 31L + 9);
        double reach = StrangerCactus.BLAST * Math.min(1, (t + 1) / 6);
        for (int i = 0; i < 44; i++) {
            double a = random.nextDouble() * Math.PI * 2, up = random.nextDouble() * 1.1 - 0.25, far = 0.55 + random.nextDouble() * 0.45;
            Vec3 way = new Vec3(Math.cos(a), up, Math.sin(a)).normalize();
            Vec3 foot = way.scale(reach * far).add(0, cactus.getBbHeight() * 0.5 - 0.012 * t * t, 0);
            Vec3 side = way.cross(new Vec3(0, 1, 0)).normalize().scale(0.07);
            Vec3 tip = foot.add(way.scale(0.34 * (1 - t / (StrangerCactus.BURSTS * 1.4))));
            Shapes.sprite(out, pose, tip.subtract(side), tip.add(side), foot.add(side), foot.subtract(side),
                    new float[]{0, 0, 1, 0, 1, 1, 0, 1}, 0xFFFFFFFF, LightTexture.FULL_BRIGHT);
        }
    }

    /** The red mark on the boards where it comes up, beating. */

    private static void mark(StrangerCactus cactus, float age, PoseStack poseStack, MultiBufferSource buffers) {
        Shapes.mark(buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE)), poseStack.last(), Vec3.ZERO,
                cactus.getBbWidth() / 2 + 0.1, Shapes.beating(age));
    }

    private static List<Part> parts(int shape) {
        List<Part> parts = new ArrayList<>();
        switch (shape) {
            case StrangerCactus.ARM -> {
                column(parts, 0, 0, 0.2, 1.55);
                parts.add(new Part(0.2, 0.62, -0.11, 0.44, 0.84, 0.11));
                parts.add(new Part(0.24, 0.84, -0.11, 0.44, 1.28, 0.11));
                parts.add(new Part(0.27, 1.28, -0.08, 0.41, 1.34, 0.08));
            }
            case StrangerCactus.ARMS -> {
                column(parts, 0, 0, 0.21, 1.85);
                parts.add(new Part(0.21, 0.72, -0.11, 0.48, 0.94, 0.11));
                parts.add(new Part(0.28, 0.94, -0.11, 0.48, 1.42, 0.11));
                parts.add(new Part(0.31, 1.42, -0.08, 0.45, 1.48, 0.08));
                parts.add(new Part(-0.46, 1.02, -0.1, -0.21, 1.22, 0.1));
                parts.add(new Part(-0.46, 1.22, -0.1, -0.28, 1.6, 0.1));
                parts.add(new Part(-0.43, 1.6, -0.07, -0.31, 1.66, 0.07));
            }
            case StrangerCactus.BARREL -> {
                parts.add(new Part(-0.27, 0, -0.27, 0.27, 0.1, 0.27));
                parts.add(new Part(-0.37, 0.1, -0.37, 0.37, 0.46, 0.37));
                parts.add(new Part(-0.31, 0.46, -0.31, 0.31, 0.6, 0.31));
                parts.add(new Part(-0.2, 0.6, -0.2, 0.2, 0.68, 0.2));
            }
            case StrangerCactus.CLUSTER -> {
                column(parts, -0.03, 0.02, 0.15, 0.95);
                column(parts, 0.27, 0.13, 0.12, 0.66);
                column(parts, -0.25, -0.18, 0.12, 0.5);
            }
            default -> column(parts, 0, 0, 0.22, 1.38);
        }
        return parts;
    }

    /** A trunk at (x, z), {@code half} wide each way, {@code high} with a narrower cap on it. */
    private static void column(List<Part> parts, double x, double z, double half, double high) {
        parts.add(new Part(x - half, 0, z - half, x + half, high - 0.1, z + half));
        parts.add(new Part(x - half * 0.72, high - 0.1, z - half * 0.72, x + half * 0.72, high, z + half * 0.72));
    }

    /** Where flowers sit on each shape (at size 1). */
    private static List<Vec3> flowers(int shape) {
        return switch (shape) {
            case StrangerCactus.ARM -> List.of(new Vec3(0, 1.55, 0), new Vec3(0.34, 1.34, 0));
            case StrangerCactus.ARMS -> List.of(new Vec3(0, 1.85, 0), new Vec3(-0.37, 1.66, 0));
            case StrangerCactus.BARREL -> List.of(new Vec3(0, 0.68, 0));
            case StrangerCactus.CLUSTER -> List.of(new Vec3(-0.03, 0.95, 0.02), new Vec3(0.27, 0.66, 0.13));
            default -> List.of(new Vec3(0, 1.38, 0));
        };
    }

    /** Four petals and four smaller between them, about a yellow heart. */
    private static void flower(VertexConsumer out, PoseStack.Pose pose, Vec3 at, Vector3f colour, int light) {
        int petal = FastColor.ARGB32.colorFromFloat(1, colour.x, colour.y, colour.z);
        int inner = FastColor.ARGB32.colorFromFloat(1, colour.x * 0.82F, colour.y * 0.82F, colour.z * 0.82F);
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            double x = at.x + d[0] * 0.085, z = at.z + d[1] * 0.085;
            Shapes.box(out, pose, x - 0.045, at.y, z - 0.045, x + 0.045, at.y + 0.035, z + 0.045, petal, light);
        }
        for (int[] d : new int[][]{{1, 1}, {-1, 1}, {1, -1}, {-1, -1}}) {
            double x = at.x + d[0] * 0.055, z = at.z + d[1] * 0.055;
            Shapes.box(out, pose, x - 0.028, at.y + 0.035, z - 0.028, x + 0.028, at.y + 0.065, z + 0.028, inner, light);
        }
        Shapes.box(out, pose, at.x - 0.035, at.y + 0.02, at.z - 0.035, at.x + 0.035, at.y + 0.085, at.z + 0.035, 0xFFF2C94C, light);
    }

    /** Tufts of spines out of each side of a part, one face each. */
    private static void spines(VertexConsumer out, PoseStack.Pose pose, Part p, int colour, int light) {
        double cx = (p.x0 + p.x1) / 2, cz = (p.z0 + p.z1) / 2, hx = (p.x1 - p.x0) / 2, hz = (p.z1 - p.z0) / 2;
        int rows = Math.max(1, (int) Math.round((p.y1 - p.y0) / 0.2));
        for (int r = 0; r < rows; r++) {
            double y = p.y0 + (r + 0.5) * (p.y1 - p.y0) / rows;
            double shift = r % 2 == 0 ? 0.5 : -0.5;
            tuft(out, pose, new Vec3(cx + shift * hx, y, p.z0), new Vec3(0, 0, -1), colour, light);
            tuft(out, pose, new Vec3(cx - shift * hx, y, p.z1), new Vec3(0, 0, 1), colour, light);
            tuft(out, pose, new Vec3(p.x0, y, cz - shift * hz), new Vec3(-1, 0, 0), colour, light);
            tuft(out, pose, new Vec3(p.x1, y, cz + shift * hz), new Vec3(1, 0, 0), colour, light);
        }
        if (hx >= 0.14) {
            tuft(out, pose, new Vec3(cx - hx * 0.4, p.y1, cz), new Vec3(-0.3, 1, 0).normalize(), colour, light);
            tuft(out, pose, new Vec3(cx + hx * 0.4, p.y1, cz), new Vec3(0.3, 1, 0).normalize(), colour, light);
        }
    }

    private static void tuft(VertexConsumer out, PoseStack.Pose pose, Vec3 foot, Vec3 way, int colour, int light) {
        Vec3 up = Math.abs(way.y) > 0.5 ? new Vec3(0, 0, 1) : new Vec3(0, 1, 0);
        Vec3 side = up.scale(0.065), tip = way.scale(0.13);
        Shapes.sprite(out, pose, foot.subtract(side).add(tip), foot.add(side).add(tip), foot.add(side), foot.subtract(side),
                new float[]{0, 0, 1, 0, 1, 1, 0, 1}, colour, light);
    }
}
