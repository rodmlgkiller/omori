package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Vector3f;

/**
 * A player's legs bending at the knee, which the player model's can't (each is one box, swinging whole from the hip).
 * Done as the animation mods do it (KosmX's bendy-lib, under Emotecraft and PlayerAnimator): each leg drawn in two
 * halves, the upper (thigh) posed as the leg is, the lower (shin) turned about the knee; where they meet, both cut on the
 * plane halfway between them (each corner there moved along the leg by tan(bend / 2) times how far before or behind the
 * leg's middle it is), so the knee closes with neither a gap nor an overlap; the skin as on the whole leg, the rows of its
 * upper half on the thigh, those of its lower half on the shin, and the trousers' layer the same way over them.
 * <p>
 * Drawn by a layer of the players' renderers instead of their legs (hidden meanwhile, DefeatClient) while DefeatClient
 * says how much each knee bends: OMORI on one knee in WHITE SPACE.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class BentLegs {

    /** The knee: this far down the leg (pixels; the leg 12 long). The skin: 64 x 64. */
    private static final float KNEE = 6, SKIN = 64;
    /** For tests: when legs were last drawn bent (ms) and how much their knees bent then (right, left). */
    public static long lastDrawn;
    public static float[] lastKnees = new float[2];

    private BentLegs() {
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new Layer(renderer));
            }
        }
    }

    private static final class Layer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

        Layer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                           float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            float[] knees = DefeatClient.knees(player, partialTick);
            if (knees == null || player.isInvisible()) {
                return;
            }
            PlayerModel<AbstractClientPlayer> model = getParentModel();
            VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(getTextureLocation(player)));
            int overlay = LivingEntityRenderer.getOverlayCoords(player, 0);
            // (Where the player model's legs and trousers take them from the skin.)
            leg(pose, out, light, overlay, model.rightLeg, 0, 16, 0, knees[0]);
            leg(pose, out, light, overlay, model.leftLeg, 16, 48, 0, knees[1]);
            if (player.isModelPartShown(PlayerModelPart.RIGHT_PANTS_LEG)) {
                leg(pose, out, light, overlay, model.rightLeg, 0, 32, 0.25F, knees[0]);
            }
            if (player.isModelPartShown(PlayerModelPart.LEFT_PANTS_LEG)) {
                leg(pose, out, light, overlay, model.leftLeg, 0, 48, 0.25F, knees[1]);
            }
            lastDrawn = net.minecraft.Util.getMillis();
            lastKnees = knees.clone();
        }
    }

    /**
     * One leg posed as {@code part} (from the hip), its skin the 4 x 12 x 4 box at ({@code u}, {@code v}), {@code grow}
     * pixels bigger each way (the trousers' layer), bent {@code knee} radians at the knee (the foot going back).
     */
    private static void leg(PoseStack pose, VertexConsumer out, int light, int overlay, ModelPart part, int u, int v, float grow, float knee) {
        pose.pushPose();
        part.translateAndRotate(pose);
        PoseStack.Pose at = pose.last();
        float x0 = -2 - grow, x1 = 2 + grow, z0 = -2 - grow, z1 = 2 + grow, top = -grow, foot = 12 + grow;
        float cut = (float) Math.tan(knee / 2), cos = Mth.cos(knee), sin = Mth.sin(knee);
        // The corners as the player model numbers them: 0-3 at the front (z0), 4-7 at the back (z1); 0, 1, 4, 5 at the
        // top, 2, 3, 6, 7 at the bottom; 1, 2, 5, 6 on the x1 side.
        Vector3f[] thigh = {
                new Vector3f(x0, top, z0), new Vector3f(x1, top, z0), new Vector3f(x1, KNEE - z0 * cut, z0), new Vector3f(x0, KNEE - z0 * cut, z0),
                new Vector3f(x0, top, z1), new Vector3f(x1, top, z1), new Vector3f(x1, KNEE - z1 * cut, z1), new Vector3f(x0, KNEE - z1 * cut, z1)};
        Vector3f[] shin = {
                new Vector3f(x0, KNEE + z0 * cut, z0), new Vector3f(x1, KNEE + z0 * cut, z0), new Vector3f(x1, foot, z0), new Vector3f(x0, foot, z0),
                new Vector3f(x0, KNEE + z1 * cut, z1), new Vector3f(x1, KNEE + z1 * cut, z1), new Vector3f(x1, foot, z1), new Vector3f(x0, foot, z1)};
        for (Vector3f corner : shin) {
            // Turned about the knee (round x through its middle): the foot back.
            float dy = corner.y - KNEE, dz = corner.z;
            corner.set(corner.x, KNEE + dy * cos - dz * sin, dy * sin + dz * cos);
        }
        // The thigh: the top of the leg's sides (their upper six rows), the hip's end; the knee's cut end not drawn.
        float s0 = v + 4, sKnee = v + 10, s1 = v + 16;
        face(out, at, thigh, 5, 4, 0, 1, u + 4, v, u + 8, v + 4, 0, -1, 0, light, overlay);
        face(out, at, thigh, 0, 4, 7, 3, u, s0, u + 4, sKnee, -1, 0, 0, light, overlay);
        face(out, at, thigh, 1, 0, 3, 2, u + 4, s0, u + 8, sKnee, 0, 0, -1, light, overlay);
        face(out, at, thigh, 5, 1, 2, 6, u + 8, s0, u + 12, sKnee, 1, 0, 0, light, overlay);
        face(out, at, thigh, 4, 5, 6, 7, u + 12, s0, u + 16, sKnee, 0, 0, 1, light, overlay);
        // The shin: the rest of the sides, the sole.
        face(out, at, shin, 2, 3, 7, 6, u + 8, v + 4, u + 12, v, 0, cos, sin, light, overlay);
        face(out, at, shin, 0, 4, 7, 3, u, sKnee, u + 4, s1, -1, 0, 0, light, overlay);
        face(out, at, shin, 1, 0, 3, 2, u + 4, sKnee, u + 8, s1, 0, sin, -cos, light, overlay);
        face(out, at, shin, 5, 1, 2, 6, u + 8, sKnee, u + 12, s1, 1, 0, 0, light, overlay);
        face(out, at, shin, 4, 5, 6, 7, u + 12, sKnee, u + 16, s1, 0, -sin, cos, light, overlay);
        pose.popPose();
    }

    /**
     * A face: corners {@code a b c d} of {@code box}, the skin from ({@code u1}, {@code v1}) to ({@code u2}, {@code v2})
     * laid on them as the player model lays it (a: u2 v1, b: u1 v1, c: u1 v2, d: u2 v2), facing ({@code nx ny nz}).
     */
    private static void face(VertexConsumer out, PoseStack.Pose at, Vector3f[] box, int a, int b, int c, int d, float u1, float v1, float u2, float v2,
                             float nx, float ny, float nz, int light, int overlay) {
        vertex(out, at, box[a], u2, v1, nx, ny, nz, light, overlay);
        vertex(out, at, box[b], u1, v1, nx, ny, nz, light, overlay);
        vertex(out, at, box[c], u1, v2, nx, ny, nz, light, overlay);
        vertex(out, at, box[d], u2, v2, nx, ny, nz, light, overlay);
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose at, Vector3f p, float u, float v, float nx, float ny, float nz, int light, int overlay) {
        // (Pixels to blocks, as the model's own parts are drawn.)
        out.addVertex(at, p.x / 16, p.y / 16, p.z / 16).setColor(-1).setUv(u / SKIN, v / SKIN).setOverlay(overlay).setLight(light)
                .setNormal(at, nx, ny, nz);
    }
}
