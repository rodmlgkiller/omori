package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.ForestSegments;
import com.omori.omorimod.headspace.GlitchBridge;
import com.omori.omorimod.headspace.Headspace;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/**
 * The glitched bridge PYREFLY FOREST's train tracks go on over the void on, north of map 160 (headspace/GlitchBridge):
 * its sleepers across two beams, the rails on them, a railing each side, its trestles going down into the void (darker
 * and darker); more and more broken and glitched towards its end (pieces of it jumping aside, gone a moment, their colours
 * coming apart, the glitch for wood), broken off there; past the break a few of its sleepers floating, then what is left
 * of it, and on that DADDY LONG LEGS, his back to whoever comes (OMORI's $DW_NPC_18, facing up), a little glitched
 * himself; further on, its pieces drifting away into the void. Its texture: tools/headspace/GlitchBridge.java.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class GlitchBridgeClient {

    private static final ResourceLocation TEXTURE = OmoriSprites.rl("textures/headspace/glitch_bridge.png");
    private static final ResourceLocation DADDY = OmoriSprites.rl("textures/headspace/daddy_longlegs.png");
    private static final float TW = 64, TH = 32;
    /** Its texture's parts (16 x 16 each): wood (grain across), the beams', steel, the glitch, posts' wood, darker. */
    private static final int WOOD = 0, BEAM = 1, STEEL = 2, GLITCH = 3, POST = 4, POST_DARK = 5;
    private static final int[][] REGION = {{0, 0}, {16, 0}, {32, 0}, {48, 0}, {0, 16}, {16, 16}};
    /** DADDY's sheet: 3 x 4 frames of 64 x 96 (rows: facing down, left, right, up); OMORI's pixels, 16 a block. */
    private static final int SHEET_W = 192, SHEET_H = 384, FRAME_W = 64, FRAME_H = 96, BACK_ROW = 3, FRONT_ROW = 0, STANDING = 1;
    private static final float PIXELS_PER_BLOCK = 16;
    /** How near (blocks) the camera must be for it to be drawn. */
    private static final double DRAWN = 170;
    /** Its trestles: every so many blocks along it; how deep they go (blocks). */
    private static final int TRESTLE_EVERY = 4;
    private static final float TRESTLE_DEEP = 22;
    /** The pieces floating in the gap at the break, and drifting off past what is left of it. */
    private static final int GAP_PIECES = 3, DRIFTING = 11;
    /** What is left of it past the break: from, to (blocks past the break). */
    private static final float LEFT_FROM = 3, LEFT_TO = 6.2F;

    private GlitchBridgeClient() {
    }

    private static float h(int a, int b) {
        int x = a * 0x9E3779B1 ^ b * 0x85EBCA77;
        x ^= x >>> 15;
        x *= 0x2C1B3C6D;
        x ^= x >>> 12;
        x *= 0x297A2D39;
        x ^= x >>> 15;
        return (x >>> 8) / (float) (1 << 24);
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || mc.level == null || mc.level.dimension() != Headspace.LEVEL
                || !ForestSegments.clientOpen(GlitchBridge.MAP)) {
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        Vec3 start = GlitchBridge.deck(0);
        if (start.distanceToSqr(camera) > DRAWN * DRAWN) {
            return;
        }
        float time = mc.level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(start.x - camera.x, start.y - camera.y, start.z - camera.z);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Bridge bridge = new Bridge(buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), pose, time);
        bridge.deck();
        bridge.beyond();
        buffers.endBatch(RenderType.entityCutoutNoCull(TEXTURE));
        // Its colours coming apart: see-through copies of some of its pieces, red one way and cyan the other.
        bridge.ghosts(buffers.getBuffer(RenderType.entityTranslucent(TEXTURE)));
        buffers.endBatch(RenderType.entityTranslucent(TEXTURE));
        daddy(buffers, pose, camera, start, time);
        pose.popPose();
    }

    // ---------------------------------------------------------------- the bridge

    /**
     * The bridge drawn from where it starts (the rails' middle at the map's edge, on its ground; x east, z south: it goes
     * on towards -z).
     */
    private static final class Bridge {
        private final VertexConsumer c;
        private final PoseStack pose;
        private final float time;
        private final int moment;
        /** Pieces to be drawn again see-through (ghosts): along, their shift. */
        private final java.util.List<float[]> ghosts = new java.util.ArrayList<>();
        private VertexConsumer out;
        private float alpha = 1;
        private int tint = 0xFFFFFF;

        Bridge(VertexConsumer c, PoseStack pose, float time) {
            this.c = out = c;
            this.pose = pose;
            this.time = time;
            moment = (int) time / 3;
        }

        /** How glitched it is that far along (0 to 1). */
        private static float glitched(float along) {
            float f = Mth.clamp(along / GlitchBridge.LENGTH, 0, 1);
            return 0.1F + 0.9F * f * f;
        }

        /** How broken it is (its railing's pieces gone) that far along. */
        private static float broken(float along) {
            float f = Mth.clamp((along / GlitchBridge.LENGTH - 0.3F) / 0.7F, 0, 1);
            return 0.04F + 0.6F * f;
        }

        /** Its deck, block by block, each glitching as it does this moment; its trestles. */
        void deck() {
            int length = GlitchBridge.LENGTH;
            for (int k = 0; k < length; k++) {
                float g = glitched(k + 0.5F);
                if (h(moment, k * 5 + 7) < 0.07F * g) {
                    // (Gone a moment.)
                    continue;
                }
                float dx = 0, dy = 0;
                if (h(moment, k * 3 + 1) < 0.22F * g) {
                    dx = (h(moment, k * 3 + 2) - 0.5F) * 0.7F * g;
                    dy = (h(moment, k * 3 + 3) - 0.5F) * 0.35F * g;
                }
                boolean wrong = h(moment, k * 5 + 11) < 0.05F * g;
                pose.pushPose();
                pose.translate(dx, dy, -k);
                block(k, wrong ? GLITCH : WOOD);
                pose.popPose();
                if (h(moment, k * 5 + 9) < 0.18F * g) {
                    ghosts.add(new float[]{k, dx, dy, 0.06F + 0.1F * g});
                }
                if (k % TRESTLE_EVERY == 2) {
                    trestle(-k - 0.5F);
                }
            }
        }

        /** One block of it (from 0 to -1 in z): its two sleepers, the rails on them, its beams, its railing. */
        private void block(int k, int wood) {
            int length = GlitchBridge.LENGTH;
            boolean last = k == length - 1;
            for (int i = 0; i < 2; i++) {
                if (last && i == 1) {
                    // (Broken off: a stump of a sleeper.)
                    box(-2.1F, -0.17F, -0.89F, -0.4F, -0.01F, -0.61F, wood, 1);
                    continue;
                }
                float z = -0.25F - 0.5F * i;
                box(-2.1F, -0.17F, z - 0.14F, 2.1F, -0.01F, z + 0.14F, wood, 1);
            }
            // The rails (the west one broken off a little sooner, bent down).
            for (int side = -1; side <= 1; side += 2) {
                float x = side * 0.375F;
                float end = last ? (side < 0 ? -0.35F : -0.8F) : -1;
                box(x - 0.0625F, -0.01F, end, x + 0.0625F, 0.06F, 0, STEEL, 1);
            }
            // The beams under the sleepers.
            float end = last ? -0.9F : -1;
            box(-1.45F, -0.55F, end, -1.15F, -0.17F, 0, BEAM, 1);
            box(1.15F, -0.55F, end, 1.45F, -0.17F, 0, BEAM, 1);
            // Its railing: a post every two blocks, a rail at the top and one in the middle (pieces of them gone).
            float gone = broken(k + 0.5F);
            for (int side = -1; side <= 1; side += 2) {
                float x0 = side < 0 ? -2.02F : 1.86F, x1 = x0 + 0.16F;
                int key = k * 2 + (side < 0 ? 0 : 1);
                if (k % 2 == 0 && h(key, 41) >= gone) {
                    box(x0, -0.17F, -0.58F, x1, 1.0F, -0.42F, POST, 1);
                }
                if (h(key, 42) >= gone && !last) {
                    box(x0 + 0.01F, 0.9F, -1, x1 - 0.01F, 1.02F, 0, POST, 1);
                } else if (h(key, 44) < 0.5F) {
                    // (Broken: what is left of it hanging down.)
                    pose.pushPose();
                    pose.translate(0, 0.96F, 0);
                    pose.mulPose(Axis.XP.rotationDegrees(-35 - 20 * h(key, 45)));
                    box(x0 + 0.01F, -0.06F, -0.45F, x1 - 0.01F, 0.06F, 0, POST, 1);
                    pose.popPose();
                }
                if (h(key, 43) >= gone * 1.2F && !last) {
                    box(x0 + 0.02F, 0.42F, -1, x1 - 0.02F, 0.5F, 0, POST_DARK, 1);
                }
            }
        }

        /** A trestle at z (blocks along, negative): its two legs down into the void, its cap, its braces; darker deeper. */
        private void trestle(float z) {
            float half = 0.15F;
            box(-2.05F, -0.75F, z - half, 2.05F, -0.55F, z + half, BEAM, 1);
            for (int side = -1; side <= 1; side += 2) {
                float x = side * 1.7F;
                legs(x - 0.15F, x + 0.15F, z - 0.15F, z + 0.15F);
            }
            // Braces: crossing between the legs, a few times down.
            for (int n = 0; n < 3; n++) {
                float top = -1.1F - n * 5.5F, bottom = top - 4.6F;
                brace(-1.7F, top, 1.7F, bottom, z + half + 0.01F, n);
                brace(1.7F, top, -1.7F, bottom, z - half - 0.01F, n);
            }
        }

        /** A leg from under the cap down into the void, in pieces each darker than the one above. */
        private void legs(float x0, float x1, float z0, float z1) {
            float y = -0.75F;
            for (int piece = 0; piece < 6; piece++) {
                float next = y - TRESTLE_DEEP / 6;
                float shade = 1 - piece / 6F;
                boxShaded(x0, next, z0, x1, y, z1, POST_DARK, shade, 1 - (piece + 1) / 6F);
                y = next;
            }
        }

        /** A brace across from (xa, ya) to (xb, yb), flat at z, 0.2 wide; darker the deeper (n). */
        private void brace(float xa, float ya, float xb, float yb, float z, int n) {
            float dx = xb - xa, dy = yb - ya, len = Mth.sqrt(dx * dx + dy * dy), w = 0.1F;
            float nx = -dy / len * w, ny = dx / len * w;
            float shadeA = 1 - (-ya - 0.75F) / TRESTLE_DEEP, shadeB = 1 - (-yb - 0.75F) / TRESTLE_DEEP;
            int[] r = REGION[POST_DARK];
            float u0 = r[0] / TW, v0 = r[1] / TH, u1 = (r[0] + 16) / TW, v1 = (r[1] + 16) / TH;
            Matrix4f m = pose.last().pose();
            vertex(m, xa + nx, ya + ny, z, u0, v0, colour(shadeA));
            vertex(m, xa - nx, ya - ny, z, u0, v1, colour(shadeA));
            vertex(m, xb - nx, yb - ny, z, u1, v1, colour(shadeB));
            vertex(m, xb + nx, yb + ny, z, u1, v0, colour(shadeB));
        }

        /** Past the break: a few sleepers floating in the gap; what is left of it, DADDY's; its pieces drifting off. */
        void beyond() {
            float length = GlitchBridge.LENGTH;
            for (int i = 0; i < GAP_PIECES; i++) {
                float along = length + 0.7F + i * 0.85F;
                float bob = Mth.sin(time * 0.05F + i * 2.1F) * 0.08F;
                pose.pushPose();
                pose.translate((h(i, 61) - 0.5F) * 0.8F, -0.35F + (h(i, 62) - 0.5F) * 0.9F + bob, -along);
                pose.mulPose(Axis.YP.rotationDegrees((h(i, 63) - 0.5F) * 30));
                pose.mulPose(Axis.ZP.rotationDegrees((h(i, 64) - 0.5F) * 20));
                if (h(moment, 70 + i) >= 0.06F) {
                    box(-1.6F + h(i, 65), -0.08F, -0.14F, 1.6F - h(i, 66), 0.08F, 0.14F, h(moment, 80 + i) < 0.05F ? GLITCH : WOOD, 1);
                }
                pose.popPose();
            }
            // What is left of it, DADDY LONG LEGS on it: floating a little, tilted a little.
            pose.pushPose();
            pose.translate(0, leftBob(time), 0);
            pose.mulPose(Axis.ZP.rotationDegrees(1.5F));
            float from = length + LEFT_FROM, to = length + LEFT_TO;
            for (float along = from + 0.25F; along < to; along += 0.5F) {
                int key = (int) (along * 2);
                if (h(moment, key + 90) < 0.04F) {
                    continue;
                }
                float jag = along > to - 0.6F ? 0.6F + h(key, 91) : 0;
                box(-2.1F + (along < from + 0.5F ? 0.5F : 0), -0.17F, -along - 0.14F, 2.1F - jag, -0.01F, -along + 0.14F,
                        h(moment, key + 92) < 0.05F ? GLITCH : WOOD, 1);
            }
            for (int side = -1; side <= 1; side += 2) {
                float x = side * 0.375F;
                box(x - 0.0625F, -0.01F, -(to - 0.3F - (side > 0 ? 0.5F : 0)), x + 0.0625F, 0.06F, -(from + 0.2F), STEEL, 1);
            }
            box(-1.45F, -0.55F, -(to - 0.4F), -1.15F, -0.17F, -from, BEAM, 1);
            box(1.15F, -0.55F, -(to - 0.8F), 1.45F, -0.17F, -(from + 0.3F), BEAM, 1);
            // (A stump of a trestle under it, going down.)
            legs(-1.85F, -1.55F, -(from + 1.6F) - 0.15F, -(from + 1.6F) + 0.15F);
            pose.popPose();
            // Its pieces drifting off into the void, turning, further and further.
            for (int i = 0; i < DRIFTING; i++) {
                float along = length + 7.5F + i * 2.1F + h(i, 101) * 1.5F;
                float drift = time * (0.004F + 0.004F * h(i, 102));
                pose.pushPose();
                pose.translate((h(i, 103) - 0.5F) * 7, (h(i, 104) - 0.6F) * 7 + Mth.sin(drift * 3 + i) * 0.4F, -along);
                pose.mulPose(Axis.YP.rotationDegrees(drift * 60 * (h(i, 105) < 0.5F ? -1 : 1) + h(i, 106) * 360));
                pose.mulPose(Axis.ZP.rotationDegrees(drift * 25 + h(i, 107) * 360));
                pose.mulPose(Axis.XP.rotationDegrees(h(i, 108) * 40 - 20));
                float shade = 1 - i / (float) (DRIFTING + 3);
                if (h(moment, 120 + i) >= 0.08F) {
                    float w = 0.6F + 1.4F * h(i, 109);
                    boxShaded(-w, -0.08F, -0.14F, w, 0.08F, 0.14F, h(moment, 140 + i) < 0.06F ? GLITCH : WOOD, shade, shade);
                    if (h(i, 110) < 0.6F) {
                        boxShaded(-0.44F, 0.08F, -0.4F - h(i, 111), -0.31F, 0.15F, 0.4F, STEEL, shade, shade);
                    }
                    if (h(i, 112) < 0.5F) {
                        boxShaded(-w * 0.8F, -0.08F, 0.3F, w * 0.7F, 0.08F, 0.58F, WOOD, shade, shade);
                    }
                }
                pose.popPose();
            }
        }

        /** The see-through copies of the pieces glitching so this moment (red one way, cyan the other). */
        void ghosts(VertexConsumer translucent) {
            out = translucent;
            for (float[] g : ghosts) {
                for (int pass = 0; pass < 2; pass++) {
                    alpha = 0.45F;
                    tint = pass == 0 ? 0xFF2B4E : 0x2BF6FF;
                    float side = pass == 0 ? g[3] : -g[3];
                    pose.pushPose();
                    pose.translate(g[1] + side, g[2], -g[0]);
                    for (int i = 0; i < 2; i++) {
                        float z = -0.25F - 0.5F * i;
                        box(-2.1F, -0.17F, z - 0.14F, 2.1F, -0.01F, z + 0.14F, WOOD, 1);
                    }
                    pose.popPose();
                }
            }
            out = c;
            alpha = 1;
            tint = 0xFFFFFF;
        }

        private int colour(float shade) {
            int s = Math.round(Mth.clamp(shade, 0.05F, 1) * 255);
            int r = (tint >> 16 & 255) * s / 255, g = (tint >> 8 & 255) * s / 255, b = (tint & 255) * s / 255;
            return Math.round(alpha * 255) << 24 | r << 16 | g << 8 | b;
        }

        private void box(float x0, float y0, float z0, float x1, float y1, float z1, int part, float shade) {
            boxShaded(x0, y0, z0, x1, y1, z1, part, shade, shade);
        }

        /** A box, its texture's part on each face; shaded from {@code top} (its top) to {@code bottom} (its bottom). */
        private void boxShaded(float x0, float y0, float z0, float x1, float y1, float z1, int part, float top, float bottom) {
            int[] r = REGION[part];
            float u0 = r[0] / TW, v0 = r[1] / TH, u1 = (r[0] + 16) / TW, v1 = (r[1] + 16) / TH;
            Matrix4f m = pose.last().pose();
            int up = colour(top), down = colour(bottom * 0.6F), sideTop = colour(top * 0.82F), sideBottom = colour(bottom * 0.82F);
            int endTop = colour(top * 0.7F), endBottom = colour(bottom * 0.7F);
            // Top, bottom.
            vertex(m, x0, y1, z0, u0, v0, up);
            vertex(m, x0, y1, z1, u0, v1, up);
            vertex(m, x1, y1, z1, u1, v1, up);
            vertex(m, x1, y1, z0, u1, v0, up);
            vertex(m, x0, y0, z1, u0, v0, down);
            vertex(m, x0, y0, z0, u0, v1, down);
            vertex(m, x1, y0, z0, u1, v1, down);
            vertex(m, x1, y0, z1, u1, v0, down);
            // Its sides along x (north, south).
            vertex(m, x0, y1, z1, u0, v0, sideTop);
            vertex(m, x0, y0, z1, u0, v1, sideBottom);
            vertex(m, x1, y0, z1, u1, v1, sideBottom);
            vertex(m, x1, y1, z1, u1, v0, sideTop);
            vertex(m, x1, y1, z0, u0, v0, sideTop);
            vertex(m, x1, y0, z0, u0, v1, sideBottom);
            vertex(m, x0, y0, z0, u1, v1, sideBottom);
            vertex(m, x0, y1, z0, u1, v0, sideTop);
            // Its ends (west, east).
            vertex(m, x0, y1, z0, u0, v0, endTop);
            vertex(m, x0, y0, z0, u0, v1, endBottom);
            vertex(m, x0, y0, z1, u1, v1, endBottom);
            vertex(m, x0, y1, z1, u1, v0, endTop);
            vertex(m, x1, y1, z1, u0, v0, endTop);
            vertex(m, x1, y0, z1, u0, v1, endBottom);
            vertex(m, x1, y0, z0, u1, v1, endBottom);
            vertex(m, x1, y1, z0, u1, v0, endTop);
        }

        private void vertex(Matrix4f m, float x, float y, float z, float u, float v, int argb) {
            out.addVertex(m, x, y, z).setColor(argb).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
        }
    }

    /** What is left of it past the break floats up and down a little. */
    private static float leftBob(float time) {
        return Mth.sin(time * 0.04F) * 0.05F;
    }

    // ---------------------------------------------------------------- DADDY LONG LEGS

    /**
     * DADDY LONG LEGS on what is left of it, facing on (his back to whoever comes: OMORI's frame of him facing up), turned
     * to the camera as OMORI's pictures are; a little glitched: a shake now and then, his colours coming apart, a slice
     * of him slid aside, gone a moment; very seldom, a moment, facing the other way.
     */
    private static void daddy(MultiBufferSource.BufferSource buffers, PoseStack pose, Vec3 camera, Vec3 start, float time) {
        Vec3 feet = GlitchBridge.daddy().add(0, leftBob(time) - 0.01, 0);
        if (!DaddyLongLegsClient.onBridge()) {
            // Gone from it (to the playground: headspace/DaddyLongLegs): glitching away a moment, as "Mari?" is deleted.
            float gone = DaddyLongLegsClient.leavingBridge((long) time, time - (long) time);
            if (gone >= 0) {
                pose.pushPose();
                pose.translate(feet.x - start.x, feet.y - start.y, feet.z - start.z);
                Vec3 toCamera = camera.subtract(feet);
                com.omori.omorimod.client.glitch.MariDeletion.render(160_160, gone, (float) Mth.atan2(toCamera.x, toCamera.z), FRAME_H / PIXELS_PER_BLOCK,
                        DADDY, SHEET_W, (p, out, light, overlay) -> {
                            p.scale(1 / PIXELS_PER_BLOCK, 1 / PIXELS_PER_BLOCK, 1 / PIXELS_PER_BLOCK);
                            CutOutSprites.draw(out, p, DADDY, SHEET_W, SHEET_H, STANDING * FRAME_W, BACK_ROW * FRAME_H, FRAME_W, FRAME_H, 2, 0xFFFFFFFF);
                        }, pose, buffers, net.minecraft.client.renderer.LightTexture.FULL_BRIGHT);
                pose.popPose();
                buffers.endBatch();
            }
            return;
        }
        int tick = (int) time, moment = (int) time / 2;
        if (h(moment, 504) < 0.015F) {
            return;
        }
        int row = h(moment, 505) < 0.006F ? FRONT_ROW : BACK_ROW;
        int u = STANDING * FRAME_W, v = row * FRAME_H;
        float jx = 0, jz = 0;
        if (h(tick, 501) < 0.12F) {
            jx = (h(tick, 506) - 0.5F) * 2 / PIXELS_PER_BLOCK;
            jz = (h(tick, 507) - 0.5F) * 2 / PIXELS_PER_BLOCK;
        }
        pose.pushPose();
        pose.translate(feet.x - start.x + jx, feet.y - start.y, feet.z - start.z + jz);
        Vec3 toCamera = camera.subtract(feet);
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(toCamera.x, toCamera.z)));
        float pixel = 1 / PIXELS_PER_BLOCK;
        pose.scale(pixel, pixel, pixel);
        RenderType solid = RenderType.entityCutoutNoCull(DADDY);
        if (h(moment, 503) < 0.05F) {
            // A slice of him slid aside: his top half drawn apart from the rest.
            int cut = new int[]{40, 52, 64}[(int) (h(moment, 508) * 3) % 3];
            float shift = (h(moment, 509) < 0.5F ? -1 : 1) * (3 + 4 * h(moment, 510));
            CutOutSprites.draw(buffers.getBuffer(solid), pose, DADDY, SHEET_W, SHEET_H, u, v + cut, FRAME_W, FRAME_H - cut, 2, 0xFFFFFFFF);
            pose.pushPose();
            pose.translate(shift, FRAME_H - cut, 0);
            CutOutSprites.draw(buffers.getBuffer(solid), pose, DADDY, SHEET_W, SHEET_H, u, v, FRAME_W, cut, 2, 0xFFFFFFFF);
            pose.popPose();
        } else {
            CutOutSprites.draw(buffers.getBuffer(solid), pose, DADDY, SHEET_W, SHEET_H, u, v, FRAME_W, FRAME_H, 2, 0xFFFFFFFF);
        }
        buffers.endBatch(solid);
        if (h(moment, 502) < 0.12F) {
            RenderType see = RenderType.entityTranslucent(DADDY);
            for (int pass = 0; pass < 2; pass++) {
                pose.pushPose();
                pose.translate(pass == 0 ? 1.5F : -1.5F, 0, -0.5F);
                CutOutSprites.draw(buffers.getBuffer(see), pose, DADDY, SHEET_W, SHEET_H, u, v, FRAME_W, FRAME_H, 0.5F,
                        pass == 0 ? 0x80FF2B4E : 0x802BF6FF);
                pose.popPose();
            }
            buffers.endBatch(see);
        }
        pose.popPose();
    }
}
