package com.omori.omorimod.client.friends;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.client.CutOutSprites;
import com.omori.omorimod.foe.GlitchingFoe;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * BLACK SPACE's figures that are fought there (foe/GlitchingFoe), drawn: a frame of OMORI's map sprites, 16 px a block and
 * 2 px thick, turned to the camera; hurt, red and torn a moment by the glitch; beaten, torn apart by it and gone as a
 * television's picture, into a line.
 */
public final class GlitchSprites {

    /** 16 px a block; how thick they are (px). */
    private static final float PX = 1 / 16F, DEPTH = 2;
    /** The glitch's colours, as the scenes' others: pink, cyan, violet, dark. */
    private static final int[] TINTS = {0xFFFF6EC8, 0xFF2CF5FF, 0xFF9A72FF, 0xFF4A2E72};

    private GlitchSprites() {
    }

    /** A frame: its sheet (w x h), its square cell's top left corner and size, and the nothing under its feet (px). */
    public record Frame(ResourceLocation sheet, int w, int h, int u, int v, int size, float under) {
    }

    /** 0 its front seen, 1 facing the picture's left, 2 its right, 3 its back (OMORI's rows). */
    public static int side(GlitchingFoe entity, float partialTick, Vec3 camera, Vec3 at) {
        float body = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        float toCamera = (float) Math.toDegrees(Math.atan2(-(camera.x - at.x), camera.z - at.z));
        float facing = Mth.wrapDegrees(body - toCamera);
        return Math.abs(facing) <= 45 ? 0 : Math.abs(facing) >= 135 ? 3 : facing > 0 ? 1 : 2;
    }

    /** {@code entity}'s frame, standing at {@code at} (where the pose is), {@code plain} its colour unhurt, shaken so much (blocks). */
    public static void draw(GlitchingFoe entity, float partialTick, PoseStack pose, MultiBufferSource buffers, Vec3 camera, Vec3 at, Frame f,
                            int plain, float shake) {
        boolean going = entity.deathTime > 0 || entity.isDeadOrDying();
        float gone = going ? Math.min(1, (entity.deathTime + partialTick) / GlitchingFoe.GOING_TICKS) : 0;
        float hurt = entity.hurtTime > 0 ? 0.45F * entity.hurtTime / Math.max(1, entity.hurtDuration) : 0;
        float glitch = going ? 0.55F + 0.45F * gone : hurt;
        RandomSource random = RandomSource.create((entity.tickCount * 341873128712L) ^ entity.getId() * 132897987541L);
        random.nextInt();
        if (hurt > 0 && !going) {
            plain = 0xFFFF8A8A;
        }
        pose.pushPose();
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(camera.x - at.x, camera.z - at.z)));
        if (shake > 0) {
            pose.translate((random.nextFloat() - 0.5F) * 2 * shake, 0, 0);
        }
        // Going, at the end: as a television's picture, into a line.
        float line = going ? Mth.clamp((gone - 0.65F) / 0.35F, 0, 1) : 0;
        pose.scale(PX * (1 + 0.9F * line), PX, PX);
        if (line > 0) {
            pose.translate(0, 15 * line, 0);
            pose.scale(1, Math.max(0.02F, (1 - line) * (1 - line)), 1);
        }
        pose.translate(0, -f.under, 0);
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(f.sheet));
        if (glitch <= 0) {
            CutOutSprites.draw(out, pose, f.sheet, f.w, f.h, f.u, f.v, f.size, f.size, DEPTH, plain);
        } else {
            // Torn in bands of its rows of pixels: slid aside, some gone, some in the glitch's colours.
            for (int band = 0; band < f.size; band += 2) {
                float slide = random.nextFloat() < glitch * 0.8F ? (random.nextFloat() - 0.5F) * 26 * glitch : 0;
                boolean missing = random.nextFloat() < glitch * (going ? 0.15F + 0.45F * gone : 0.05F);
                int tint = random.nextFloat() < glitch * 0.6F ? TINTS[random.nextInt(going ? TINTS.length : 2)] : plain;
                if (missing) {
                    continue;
                }
                pose.pushPose();
                pose.translate(Math.round(slide), f.size - band - 2, 0);
                CutOutSprites.draw(out, pose, f.sheet, f.w, f.h, f.u, f.v + band, f.size, 2, DEPTH, tint);
                pose.popPose();
            }
        }
        pose.popPose();
    }
}
