package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * What TERMINATE does to its OMORI's face (followup/AngryFollowUps; the user's): as its wrath grows a shadow comes over
 * its eyes, darker and darker (black, over its face's rows where they are, all its width); its charge over, its left eye
 * is one bright red pixel through that shadow, a red glint about it, and leaves a bright red trail where it has been, for
 * as long as its wrath is kept. A layer of the players' renderers (on its head, so it goes wherever that is turned and
 * shaken to), and the trail in the world itself.
 * <p>
 * Where its eyes are: the mod's own OMORI's face (textures/entity/omori_skin.png: an eye a pixel wide in its third column
 * and in its sixth, from its face's own right, in its sixth and seventh rows down). Its left eye is its own left: the one
 * in the sixth column, to the right for whoever faces it.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class AngryEye {

    /** Its head (pixels, the model's: x to its own left, y down from its neck, its face at z -4): its left eye's pixel, and the rows the shadow is over. */
    private static final float EYE_X0 = 1, EYE_X1 = 2, EYE_Y0 = -3, EYE_Y1 = -2, FACE_Z = -4.08F, EYE_Z = -4.62F;
    private static final float SHADE_TOP = -4.4F, SHADE_FULL = -1.9F, SHADE_ENDS = -0.4F;
    /** Its trail: how long a place it has been stays in it (ms), and how thick it is by its eye (blocks). */
    private static final long TRAIL_MS = 620;
    private static final float TRAIL_THICK = 0.05F;

    private record Was(Vec3 at, long when) {
    }

    /** Where each one's lit eye has been lately (the world's own places), the last first. By entity id. */
    private static final Map<Integer, ArrayDeque<Was>> TRAILS = new HashMap<>();
    /** For tests: how many eyes were drawn lit and how many trails in the last frames that had any, and when; how dark the last shadow drawn was. */
    private static int eyesDrawn, trailsDrawn;
    private static long eyesAt, trailsAt;
    private static float shadeDrawn;

    private AngryEye() {
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new Layer(renderer));
            }
        }
    }

    /** A flat piece of its face (pixels, its head's own), that colour, so much of it at its top and at its bottom; {@code bothWays}: seen from either side (what is drawn only from before it otherwise). */
    private static void quad(VertexConsumer out, Matrix4f m, float x0, float y0, float x1, float y1, float z, int rgb, float top, float bottom, boolean bothWays) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255, a0 = Math.round(255 * Mth.clamp(top, 0, 1)), a1 = Math.round(255 * Mth.clamp(bottom, 0, 1));
        out.addVertex(m, x0 / 16, y0 / 16, z / 16).setColor(r, g, b, a0);
        out.addVertex(m, x0 / 16, y1 / 16, z / 16).setColor(r, g, b, a1);
        out.addVertex(m, x1 / 16, y1 / 16, z / 16).setColor(r, g, b, a1);
        out.addVertex(m, x1 / 16, y0 / 16, z / 16).setColor(r, g, b, a0);
        if (bothWays) {
            out.addVertex(m, x1 / 16, y0 / 16, z / 16).setColor(r, g, b, a0);
            out.addVertex(m, x1 / 16, y1 / 16, z / 16).setColor(r, g, b, a1);
            out.addVertex(m, x0 / 16, y1 / 16, z / 16).setColor(r, g, b, a1);
            out.addVertex(m, x0 / 16, y0 / 16, z / 16).setColor(r, g, b, a0);
        }
    }

    private static final class Layer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

        Layer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                           float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (!AngryClient.wrathful(player) || player.isInvisible()) {
                return;
            }
            float fury = AngryClient.shade(player, partialTick);
            boolean lit = AngryClient.lit(player);
            pose.pushPose();
            getParentModel().head.translateAndRotate(pose);
            Matrix4f m = pose.last().pose();
            // The shadow over its eyes: all of it from its brow to under them, thinning out below.
            float dark = Mth.clamp(0.12F + 0.8F * fury, 0, 0.92F);
            shadeDrawn = dark;
            VertexConsumer flat = buffers.getBuffer(RenderType.debugQuads());
            quad(flat, m, -4, SHADE_TOP, 4, SHADE_FULL, FACE_Z, 0x000000, dark, dark, false);
            quad(flat, m, -4, SHADE_FULL, 4, SHADE_ENDS, FACE_Z, 0x000000, dark, 0, false);
            if (lit) {
                // Its left eye: one bright red pixel, through that shadow and its hair alike; a glint about it.
                long now = Util.getMillis();
                float flicker = 0.85F + 0.15F * Mth.sin(now / 47F);
                quad(flat, m, EYE_X0, EYE_Y0, EYE_X1, EYE_Y1, EYE_Z, 0xFF1818, 1, 1, false);
                quad(flat, m, EYE_X0 + 0.3F, EYE_Y0 + 0.3F, EYE_X1 - 0.3F, EYE_Y1 - 0.3F, EYE_Z - 0.02F, 0xFFB0A0, 1, 1, false);
                VertexConsumer glow = buffers.getBuffer(RenderType.lightning());
                quad(glow, m, EYE_X0 - 1, EYE_Y0 - 1, EYE_X1 + 1, EYE_Y1 + 1, EYE_Z - 0.04F, 0xFF2020, 0.36F * flicker, 0.36F * flicker, true);
                quad(glow, m, EYE_X0 - 1.4F, EYE_Y0 + 0.3F, EYE_X1 + 1.4F, EYE_Y1 - 0.3F, EYE_Z - 0.05F, 0xFF3030, 0.2F * flicker, 0.2F * flicker, true);
                eyesDrawn++;
                eyesAt = now;
                // Where it is in the world now: its trail's next place (if this is the world it is drawn in, not a picture of it on a screen).
                Vector3f seen = m.transformPosition(new Vector3f((EYE_X0 + EYE_X1) / 32, (EYE_Y0 + EYE_Y1) / 32, EYE_Z / 16));
                Vec3 at = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().add(seen.x, seen.y, seen.z);
                if (at.distanceToSqr(player.getPosition(partialTick).add(0, player.getBbHeight() * 0.8, 0)) < 9) {
                    ArrayDeque<Was> trail = TRAILS.computeIfAbsent(player.getId(), id -> new ArrayDeque<>());
                    if (trail.isEmpty() || now - trail.peekFirst().when >= 12) {
                        trail.addFirst(new Was(at, now));
                    }
                }
            }
            pose.popPose();
        }
    }

    /**
     * Each lit eye's trail (in the world itself): a ribbon through where it has been, bright red by its eye, thinner and
     * fainter back along it; drawn as it is (red against whatever is behind it, light or dark), and a wider glow about it.
     */
    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (TRAILS.isEmpty() || event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        long now = Util.getMillis();
        for (Iterator<ArrayDeque<Was>> each = TRAILS.values().iterator(); each.hasNext(); ) {
            ArrayDeque<Was> trail = each.next();
            while (!trail.isEmpty() && now - trail.peekLast().when > TRAIL_MS) {
                trail.removeLast();
            }
            if (trail.isEmpty()) {
                each.remove();
            }
        }
        Minecraft mc = Minecraft.getInstance();
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Matrix4f m = event.getPoseStack().last().pose();
        int drawn = 0;
        for (int pass = 0; pass < 2; pass++) {
            // (The ribbon itself; then its glow: wider, fainter, added to what is there.)
            RenderType type = pass == 0 ? RenderType.debugQuads() : RenderType.lightning();
            float wide = pass == 0 ? 1 : 2.6F, much = pass == 0 ? 0.92F : 0.4F;
            VertexConsumer out = null;
            drawn = 0;
            for (Map.Entry<Integer, ArrayDeque<Was>> one : TRAILS.entrySet()) {
                ArrayDeque<Was> trail = one.getValue();
                // (Not its own in its own eyes: it is where its camera is.)
                if (trail.size() < 2 || mc.getCameraEntity() != null && mc.getCameraEntity().getId() == one.getKey() && mc.options.getCameraType().isFirstPerson()) {
                    continue;
                }
                Was[] was = trail.toArray(new Was[0]);
                for (int i = 0; i + 1 < was.length; i++) {
                    Vec3 a = was[i].at.subtract(camera), b = was[i + 1].at.subtract(camera), along = b.subtract(a);
                    // (No line across the world to where it was before it was put elsewhere.)
                    if (along.lengthSqr() < 1e-8 || along.lengthSqr() > 4) {
                        continue;
                    }
                    Vec3 side = along.cross(a).normalize();
                    float ageA = (now - was[i].when) / (float) TRAIL_MS, ageB = Math.min(1, (now - was[i + 1].when) / (float) TRAIL_MS);
                    float wa = TRAIL_THICK * wide * (1 - 0.8F * ageA), wb = TRAIL_THICK * wide * (1 - 0.8F * ageB);
                    int alphaA = Math.round(255 * much * (float) Math.pow(1 - ageA, 1.2)), alphaB = Math.round(255 * much * (float) Math.pow(1 - ageB, 1.2));
                    if (out == null) {
                        out = buffers.getBuffer(type);
                    }
                    float ax = (float) (side.x * wa), ay = (float) (side.y * wa), az = (float) (side.z * wa);
                    float bx = (float) (side.x * wb), by = (float) (side.y * wb), bz = (float) (side.z * wb);
                    out.addVertex(m, (float) a.x + ax, (float) a.y + ay, (float) a.z + az).setColor(255, 30, 30, alphaA);
                    out.addVertex(m, (float) a.x - ax, (float) a.y - ay, (float) a.z - az).setColor(255, 30, 30, alphaA);
                    out.addVertex(m, (float) b.x - bx, (float) b.y - by, (float) b.z - bz).setColor(255, 30, 30, alphaB);
                    out.addVertex(m, (float) b.x + bx, (float) b.y + by, (float) b.z + bz).setColor(255, 30, 30, alphaB);
                    if (pass == 1) {
                        // (And from its other side: what is drawn so is seen from before it only.)
                        out.addVertex(m, (float) b.x + bx, (float) b.y + by, (float) b.z + bz).setColor(255, 30, 30, alphaB);
                        out.addVertex(m, (float) b.x - bx, (float) b.y - by, (float) b.z - bz).setColor(255, 30, 30, alphaB);
                        out.addVertex(m, (float) a.x - ax, (float) a.y - ay, (float) a.z - az).setColor(255, 30, 30, alphaA);
                        out.addVertex(m, (float) a.x + ax, (float) a.y + ay, (float) a.z + az).setColor(255, 30, 30, alphaA);
                    }
                }
                drawn++;
            }
            if (out != null) {
                buffers.endBatch(type);
            }
        }
        if (drawn > 0) {
            trailsDrawn = drawn;
            trailsAt = now;
        }
    }

    /** For tests: {how many lit eyes have been drawn so far, 1 if one was in the last moments, how many trails were drawn in the last moments, how dark the last shadow drawn was}. */
    public static float[] drawnForTests() {
        long now = Util.getMillis();
        return new float[]{eyesDrawn, eyesAt > 0 && now - eyesAt < 300 ? 1 : 0, trailsAt > 0 && now - trailsAt < 300 ? trailsDrawn : 0, shadeDrawn};
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        TRAILS.clear();
    }
}
