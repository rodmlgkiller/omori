package com.omori.omorimod.client.kitekid;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.kitekid.FlyingKite;
import com.omori.omorimod.kitekid.KiteKidKind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

import static com.omori.omorimod.client.kitekid.KiteKidRenderer.colour;
import static com.omori.omorimod.client.kitekid.KiteKidRenderer.vertex;

/**
 * KITE KID's kites: KID'S KITE as OMORI draws it in battle (textures/entity/kite_kid/kids_kite.png: idle, hurt, falling;
 * its string hanging under it), turned to the camera, much of it glitched; the ones he calls smaller, tinted, more torn
 * and flickering. About to
 * dive: shaking, eyes flashing red. Lying on the ground after FLY 2: flat on it. FLY's shadow on the ground under whoever
 * it follows (KITE KID's marks.png), ringed red once it won't move; on his string, the string to his hand.
 */
public class FlyingKiteRenderer extends MobRenderer<FlyingKite, EntityModel<FlyingKite>> {

    private static final ResourceLocation SHEET = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/entity/kite_kid/kids_kite.png");
    /** Its frames (212 x 174, 4 a row; rows idle, hurt, falling), the middle of its body in one. */
    private static final int W = 212, H = 174, BODY_X = 105, BODY_Y = 47;
    private static final int BANDS = 10;
    /** The glitched ones' tints (by their id): pink, cyan, red. */
    private static final float[][] TINTS = {{1, 0.55F, 0.85F}, {0.55F, 0.95F, 1}, {1, 0.45F, 0.45F}};

    public FlyingKiteRenderer(EntityRendererProvider.Context context) {
        super(context, new EntityModel<>() {
            @Override
            public void setupAnim(FlyingKite entity, float a, float b, float c, float d, float e) {
            }

            @Override
            public void renderToBuffer(PoseStack pose, VertexConsumer out, int light, int overlay, int colour) {
            }
        }, 0);
    }

    @Override
    public ResourceLocation getTextureLocation(FlyingKite entity) {
        return SHEET;
    }

    @Override
    public void render(FlyingKite entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (NeoForge.EVENT_BUS.post(new RenderLivingEvent.Pre<>(entity, this, partialTick, pose, buffers, light)).isCanceled()) {
            return;
        }
        // Drawn once the ground is (KiteKidClient), as KITE KID is: its shadow lies on it.
        LATER.add(entity);
        NeoForge.EVENT_BUS.post(new RenderLivingEvent.Post<>(entity, this, partialTick, pose, buffers, light));
    }

    private static final java.util.List<FlyingKite> LATER = new java.util.ArrayList<>();

    /** This frame's, now (at the camera: {@code camera}), after the ground (KiteKidClient). */
    static void drawLater(PoseStack pose, MultiBufferSource buffers, Vec3 camera, float partialTick) {
        java.util.List<FlyingKite> now = java.util.List.copyOf(LATER);
        LATER.clear();
        for (FlyingKite entity : now) {
            if (Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity) instanceof FlyingKiteRenderer renderer) {
                Vec3 at = entity.getPosition(partialTick);
                pose.pushPose();
                pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
                FlyingKite.Move move = entity.move();
                if (move == FlyingKite.Move.SHADOW || move == FlyingKite.Move.LOCK || move == FlyingKite.Move.SLAM) {
                    renderer.drawShadow(entity, partialTick, pose, buffers);
                }
                if (entity.tether() >= 0) {
                    renderer.drawString(entity, partialTick, pose, buffers);
                }
                renderer.drawKite(entity, partialTick, pose, buffers);
                pose.popPose();
            }
        }
    }

    /** How wide it is drawn (blocks). */
    private static float width(FlyingKite entity) {
        return entity.kind() == KiteKidKind.KIDS_KITE ? 2.6F : 1.6F;
    }

    private void drawKite(FlyingKite entity, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Vec3 at = entity.getPosition(partialTick);
        boolean glitched = entity.kind() == KiteKidKind.GLITCHED_KITE;
        float ticks = entity.tickCount + partialTick;
        int row = 0, frame = (int) (ticks / 4) % 4;
        float alpha = 1;
        if (entity.deathTime > 0) {
            row = 2;
            frame = Math.min(2, entity.deathTime / 7);
            alpha = 1 - Math.min(1, (entity.deathTime + partialTick) / 20F);
        } else if (entity.hurtTime > 0) {
            row = 1;
        }
        float r = 1, g = 1, b = 1, shake = 0;
        if (glitched) {
            float[] tint = TINTS[Math.floorMod(entity.getId(), TINTS.length)];
            r = tint[0];
            g = tint[1];
            b = tint[2];
        }
        FlyingKite.Move move = entity.move();
        if (move == FlyingKite.Move.SWOOP_AIM) {
            // About to dive: shaking, its eyes flashing.
            shake = 0.05F;
            if ((int) (entity.moveAge() + partialTick) / 2 % 2 == 0) {
                g *= 0.35F;
                b *= 0.35F;
            }
        }
        // Much of it glitched (KID'S KITE), the ones he calls more: a new glitch every other tick.
        int moment = (int) ((entity.level().getGameTime() + entity.getId() * 7L) / 2);
        RandomSource random = RandomSource.create(moment * 912367L + entity.getId());
        float glitch = glitched ? 0.9F : 0.65F;
        if (random.nextFloat() < glitch * 0.1F) {
            // (Flickering.)
            alpha *= 0.3F;
        }
        float width = width(entity), perPixel = width / W, height = H * perPixel;
        float middle = entity.getBbHeight() / 2;
        // Its body's middle at the middle of it; the rest of the drawing (the string) hangs under.
        float left = -BODY_X * perPixel, right = (W - BODY_X) * perPixel, top = middle + BODY_Y * perPixel, bottom = top - height;
        pose.pushPose();
        if (move == FlyingKite.Move.GROUNDED) {
            // Lying flat on the ground, face up.
            pose.translate(0, 0.06, 0);
            pose.mulPose(Axis.YP.rotation((float) Math.atan2(camera.x - at.x, camera.z - at.z)));
            pose.mulPose(Axis.XP.rotationDegrees(-90));
            top = BODY_Y * perPixel;
            bottom = top - height;
        } else {
            pose.mulPose(Axis.YP.rotation((float) Math.atan2(camera.x - at.x, camera.z - at.z)));
        }
        if (shake > 0) {
            pose.translate((random.nextFloat() - 0.5F) * 2 * shake, (random.nextFloat() - 0.5F) * shake, 0);
        }
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(SHEET));
        Matrix4f m = pose.last().pose();
        int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0);
        // Its bands torn sideways, missing, from another frame, in TV GIRL's pink or cyan; its colours split.
        for (int band = 0; band < BANDS; band++) {
            boolean missing = random.nextFloat() < glitch * 0.06F;
            float shift = random.nextFloat() < glitch * 0.55F ? (random.nextInt(13) - 6) * perPixel * 3 : 0;
            int bandFrame = random.nextFloat() < glitch * 0.2F ? random.nextInt(4) : frame;
            float[] tint = random.nextFloat() < glitch * 0.15F ? TINTS[random.nextInt(2)] : null;
            if (missing) {
                continue;
            }
            float v0 = (row + band / (float) BANDS) / 3F, v1 = (row + (band + 1) / (float) BANDS) / 3F;
            float y0 = top - height * band / BANDS, y1 = top - height * (band + 1) / BANDS;
            int colour = tint == null ? colour(r, g, b, alpha) : colour(r * tint[0], g * tint[1], b * tint[2], alpha);
            KiteKidRenderer.quad(out, pose, m, left + shift, y0, right + shift, y1, bandFrame / 4F, v0, (bandFrame + 1) / 4F, v1, colour, overlay);
        }
        if (random.nextFloat() < 0.25F + glitch * 0.45F) {
            float split = (4 + random.nextInt(8)) * perPixel;
            float v0 = row / 3F, v1 = (row + 1) / 3F, u0 = frame / 4F, u1 = (frame + 1) / 4F;
            KiteKidRenderer.quad(out, pose, m, left - split, top, right - split, bottom, u0, v0, u1, v1, colour(1, 0.2F, 0.3F, alpha * 0.4F), overlay);
            KiteKidRenderer.quad(out, pose, m, left + split, top, right + split, bottom, u0, v0, u1, v1, colour(0.2F, 0.9F, 1, alpha * 0.4F), overlay);
        }
        pose.popPose();
    }

    /** FLY's shadow on the ground (its middle where it comes down): dark, its ring faint while it follows, red once set. */
    private void drawShadow(FlyingKite entity, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        Vec3 at = entity.getPosition(partialTick), spot = entity.shadow();
        float x = (float) (spot.x - at.x), y = (float) (spot.y - at.y) + 0.03F, z = (float) (spot.z - at.z);
        float age = entity.moveAge() + partialTick;
        boolean set = entity.move() != FlyingKite.Move.SHADOW;
        float radius = (float) FlyingKite.SLAM_RADIUS;
        // (Growing as it comes down nearer while it follows.)
        float size = set ? radius : radius * (0.6F + 0.4F * Math.min(1, age / 40F));
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(KiteKidRenderer.MARKS));
        PoseStack.Pose last = pose.last();
        Matrix4f m = last.pose();
        int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0);
        flat(out, last, m, x, y, z, size, 0, 1 / 3F, colour(1, 1, 1, 0.9F), overlay);
        float ring = set ? 0.65F + 0.35F * Mth.sin(age * 1.6F) : 0.25F;
        flat(out, last, m, x, y + 0.01F, z, size, 1 / 3F, 2 / 3F, set ? colour(1, 0.15F, 0.25F, ring) : colour(1, 1, 1, ring), overlay);
    }

    private static void flat(VertexConsumer out, PoseStack.Pose last, Matrix4f m, float x, float y, float z, float half, float u0, float u1,
                             int colour, int overlay) {
        vertex(out, last, m, x - half, y, z - half, u0, 0, colour, overlay);
        vertex(out, last, m, x - half, y, z + half, u0, 1, colour, overlay);
        vertex(out, last, m, x + half, y, z + half, u1, 1, colour, overlay);
        vertex(out, last, m, x + half, y, z - half, u1, 0, colour, overlay);
    }

    /** On KITE KID's string: the string, sagging, from his hand up to it. */
    private void drawString(FlyingKite entity, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        Entity kid = entity.level().getEntity(entity.tether());
        if (kid == null) {
            return;
        }
        Vec3 at = entity.getPosition(partialTick);
        float perPixel = width(entity) / W;
        // From the end of the string in its drawing (low, at its left) to his hand (at his side, a bit over his middle).
        Vec3 from = at.add(0, entity.getBbHeight() / 2 - (H - BODY_Y) * perPixel * 0.55, 0);
        Vec3 hand = kid.getPosition(partialTick).add(0, KiteKidRenderer.HEIGHT * 0.45, 0);
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(KiteKidRenderer.MARKS));
        PoseStack.Pose last = pose.last();
        Matrix4f m = last.pose();
        int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0);
        int colour = colour(0.12F, 0.1F, 0.25F, 1);
        int pieces = 14;
        Vec3 sag = from.lerp(hand, 0.5).add(0, -1.6, 0);
        Vec3 last0 = null;
        for (int i = 0; i <= pieces; i++) {
            double k = i / (double) pieces;
            // A curve down between them (quadratic: through the sagging middle).
            Vec3 p = from.scale((1 - k) * (1 - k)).add(sag.scale(2 * k * (1 - k))).add(hand.scale(k * k));
            if (last0 != null) {
                Vec3 along = p.subtract(last0), toCamera = camera.subtract(p);
                Vec3 side = along.cross(toCamera).normalize().scale(0.025);
                Vec3 a = last0.subtract(at), b = p.subtract(at);
                vertex(out, last, m, (float) (a.x - side.x), (float) (a.y - side.y), (float) (a.z - side.z), 0.7F, 0, colour, overlay);
                vertex(out, last, m, (float) (a.x + side.x), (float) (a.y + side.y), (float) (a.z + side.z), 0.7F, 1, colour, overlay);
                vertex(out, last, m, (float) (b.x + side.x), (float) (b.y + side.y), (float) (b.z + side.z), 0.9F, 1, colour, overlay);
                vertex(out, last, m, (float) (b.x - side.x), (float) (b.y - side.y), (float) (b.z - side.z), 0.9F, 0, colour, overlay);
            }
            last0 = p;
        }
    }
}
