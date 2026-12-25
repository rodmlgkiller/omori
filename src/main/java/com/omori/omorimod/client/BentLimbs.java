package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Vector3f;

import java.util.function.BiPredicate;
import java.util.function.Predicate;

/**
 * A player's legs bending at the knee and arms at the elbow, which the player model's can't (each limb is one box,
 * swinging whole from the hip or shoulder). Done as the animation mods do it (KosmX's bendy-lib, under Emotecraft and
 * PlayerAnimator): each limb drawn in two halves, the upper posed as the limb is, the lower turned about the joint in its
 * middle; where they meet, both cut on the plane halfway between them (each corner there moved along the limb by
 * tan(bend / 2) times how far before or behind the limb's middle it is), so the joint closes with neither a gap nor an
 * overlap; the skin as on the whole limb, the rows of its upper half on the upper, those of its lower half on the lower,
 * and the trousers' and sleeves' layer the same way over them. Whatever is in its hands follows its forearms
 * (PlayerModelMixin: toForearm).
 * <p>
 * Drawn by a layer of the players' renderers instead of their limbs (hidden meanwhile, DefeatClient) while DefeatClient
 * says how much they bend: OMORI's defeats (on its knees, being taken, falling, stabbing itself, getting up again), OMORI
 * sitting on the ground (SitClient); and of "Mari?"'s, kneeling by her picnic basket (MariPoses).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class BentLimbs {

    /** A limb's joint: this far down it (pixels; legs from 0, arms from -2, 12 long). The skin: 64 x 64. */
    private static final float KNEE = 6, ELBOW = 4, SKIN = 64;
    /** For tests: when limbs were last drawn bent (ms) and how much (right knee, left knee, right elbow, left elbow). */
    public static long lastDrawn;
    public static float[] lastBends = new float[4];

    private BentLimbs() {
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new Layer<>(renderer, player -> player.getSkin().model() == PlayerSkin.Model.SLIM,
                        AbstractClientPlayer::isModelPartShown));
            }
        }
    }

    /** The layer for something else drawn with a player's model ("Mari?": MariRenderer): {@code slim} arms, all of its outer layer. */
    public static <T extends LivingEntity> RenderLayer<T, PlayerModel<T>> layer(RenderLayerParent<T, PlayerModel<T>> parent, boolean slim) {
        return new Layer<>(parent, entity -> slim, (entity, part) -> true);
    }

    /**
     * Its hand's things on its forearm ({@code pose} at its arm, as the model puts it there for them): turned about the
     * elbow as the forearm is (DefeatClient.posedBends: whoever's model was just posed).
     */
    public static void toForearm(HumanoidArm arm, PoseStack pose) {
        float[] bends = DefeatClient.posedBends;
        float elbow = bends == null ? 0 : bends[arm == HumanoidArm.RIGHT ? 2 : 3];
        if (elbow != 0) {
            pose.translate(0, ELBOW / 16, 0);
            pose.mulPose(Axis.XP.rotation(elbow));
            pose.translate(0, -ELBOW / 16, 0);
        }
        // Its knife cocked in its fist (FollowUpMotion's wrist: in a follow-up's cut, out along its forearm), turned about
        // where its fist holds it; held the other way round (past half a turn: back along its forearm), out of the back of
        // its fist as far as keeps its blade outside its arm (FollowUpMotion.gripOut); and turned over about its own length
        // (FollowUpMotion's flip: its edge to the other side). All of that turned about its forearm's own length, about the
        // middle of its fist (FollowUpMotion's twist: which side of its fist its blade comes out of). As
        // FollowUpMotion.inFist says where its knife is.
        float wrist = bends == null || bends.length < 6 || arm != HumanoidArm.RIGHT ? 0 : bends[5];
        float flip = bends == null || bends.length < 7 || arm != HumanoidArm.RIGHT ? 0 : bends[6];
        float twist = bends == null || bends.length < 8 || arm != HumanoidArm.RIGHT ? 0 : bends[7];
        if (twist != 0) {
            pose.translate(FollowUpMotion.GRIP_X / 16, 0, 0);
            pose.mulPose(Axis.YP.rotation(twist));
            pose.translate(-FollowUpMotion.GRIP_X / 16, 0, 0);
        }
        if (wrist != 0 || flip != 0) {
            pose.translate(FollowUpMotion.GRIP_X / 16, FollowUpMotion.GRIP_Y / 16, (FollowUpMotion.GRIP_Z + FollowUpMotion.gripOut(wrist)) / 16);
            pose.mulPose(Axis.XP.rotation(wrist));
            if (flip != 0) {
                pose.mulPose(Axis.ZP.rotation(flip));
            }
            // (Slid along its own length towards its blade, as far as FollowUpMotion.heldOut says: its handle out before
            // its fist.)
            pose.translate(-FollowUpMotion.GRIP_X / 16, -FollowUpMotion.GRIP_Y / 16, (-FollowUpMotion.GRIP_Z - FollowUpMotion.heldOut(wrist)) / 16);
        }
    }

    private static final class Layer<T extends LivingEntity> extends RenderLayer<T, PlayerModel<T>> {

        /** Whether its arms are slim (3 pixels wide), which of its skin's outer layer is drawn. */
        private final Predicate<T> slim;
        private final BiPredicate<T, PlayerModelPart> shown;

        Layer(RenderLayerParent<T, PlayerModel<T>> parent, Predicate<T> slim, BiPredicate<T, PlayerModelPart> shown) {
            super(parent);
            this.slim = slim;
            this.shown = shown;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, T player, float limbSwing, float limbSwingAmount,
                           float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            float[] bends = DefeatClient.bends(player);
            if (bends == null || player.isInvisible()) {
                return;
            }
            PlayerModel<T> model = getParentModel();
            VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(getTextureLocation(player)));
            int overlay = LivingEntityRenderer.getOverlayCoords(player, 0);
            // (Where the player model's limbs and their outer layer take them from the skin.)
            limb(pose, out, light, overlay, model.rightLeg, 0, 16, -2, 4, 0, KNEE, 0, bends[0]);
            limb(pose, out, light, overlay, model.leftLeg, 16, 48, -2, 4, 0, KNEE, 0, bends[1]);
            if (shown.test(player, PlayerModelPart.RIGHT_PANTS_LEG)) {
                limb(pose, out, light, overlay, model.rightLeg, 0, 32, -2, 4, 0, KNEE, 0.25F, bends[0]);
            }
            if (shown.test(player, PlayerModelPart.LEFT_PANTS_LEG)) {
                limb(pose, out, light, overlay, model.leftLeg, 0, 48, -2, 4, 0, KNEE, 0.25F, bends[1]);
            }
            if (bends[4] > 0) {
                // Its arms: 4 pixels wide (3 on a slim skin), the right one from 3 (2) pixels right of its shoulder.
                int w = slim.test(player) ? 3 : 4;
                limb(pose, out, light, overlay, model.rightArm, 40, 16, 1 - w, w, -2, ELBOW, 0, bends[2]);
                limb(pose, out, light, overlay, model.leftArm, 32, 48, -1, w, -2, ELBOW, 0, bends[3]);
                if (shown.test(player, PlayerModelPart.RIGHT_SLEEVE)) {
                    limb(pose, out, light, overlay, model.rightArm, 40, 32, 1 - w, w, -2, ELBOW, 0.25F, bends[2]);
                }
                if (shown.test(player, PlayerModelPart.LEFT_SLEEVE)) {
                    limb(pose, out, light, overlay, model.leftArm, 48, 48, -1, w, -2, ELBOW, 0.25F, bends[3]);
                }
            }
            lastDrawn = net.minecraft.Util.getMillis();
            lastBends = java.util.Arrays.copyOf(bends, 4);
        }
    }

    /**
     * One limb posed as {@code part} (from its hip or shoulder): its skin the {@code w} x 12 x 4 box at ({@code u},
     * {@code v}), from {@code x} across and {@code top} down, {@code grow} pixels bigger each way (the outer layer), bent
     * {@code bend} radians at {@code joint} pixels down (the lower half going back: a knee; forward, negative: an elbow).
     */
    private static void limb(PoseStack pose, VertexConsumer out, int light, int overlay, ModelPart part, int u, int v, float x, int w,
                             float top, float joint, float grow, float bend) {
        pose.pushPose();
        part.translateAndRotate(pose);
        box(pose.last(), out, light, overlay, u, v, x, w, top, joint, grow, bend);
        pose.popPose();
    }

    /**
     * A player's own right arm drawn where {@code pose} is (its arm's own space: its shoulder's joint at none, y down it,
     * a model's pixel a sixteenth), bent {@code elbow} radians at its elbow (forward), its sleeve over it if it shows one:
     * before its own eyes (client/AngryClient: its stab and its LACERATION, as client/AngryOwnEyes has them).
     */
    public static void ownArm(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float elbow) {
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(player.getSkin().texture()));
        int w = player.getSkin().model() == PlayerSkin.Model.SLIM ? 3 : 4;
        int overlay = net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY;
        box(pose.last(), out, light, overlay, 40, 16, 1 - w, w, -2, ELBOW, 0, -elbow);
        if (player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE)) {
            box(pose.last(), out, light, overlay, 40, 32, 1 - w, w, -2, ELBOW, 0.25F, -elbow);
        }
    }

    /**
     * ...and its own left arm, the same (its arm's own space: what a right arm's is, the other way round: from one pixel
     * to its right of its joint, out to its left): before its own eyes (client/SadClient: its hand to its chest).
     */
    public static void ownLeftArm(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float elbow) {
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(player.getSkin().texture()));
        int w = player.getSkin().model() == PlayerSkin.Model.SLIM ? 3 : 4;
        int overlay = net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY;
        box(pose.last(), out, light, overlay, 32, 48, -1, w, -2, ELBOW, 0, -elbow);
        if (player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE)) {
            box(pose.last(), out, light, overlay, 48, 48, -1, w, -2, ELBOW, 0.25F, -elbow);
        }
    }

    /** OMORI's black: the lines it is drawn with. */
    private static final ResourceLocation INK = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/misc/ink.png");

    /**
     * {@link #ownArm}'s outline in OMORI's ink (its skin's arms are white all over: two of them together are one shape
     * without it): the arm a little bigger, black, inside out (mirrored about its own middle), so only its rim shows.
     * Draw it with the arm, in the same place.
     */
    public static void ownArmInk(PoseStack pose, MultiBufferSource buffers, AbstractClientPlayer player, float elbow, boolean left) {
        int w = player.getSkin().model() == PlayerSkin.Model.SLIM ? 3 : 4;
        float x = left ? -1 : 1 - w, middle = (x + w / 2F) / 16;
        pose.pushPose();
        pose.translate(middle, 0, 0);
        pose.scale(-1, 1, 1);
        pose.translate(-middle, 0, 0);
        box(pose.last(), buffers.getBuffer(RenderType.entityCutout(INK)), LightTexture.FULL_BRIGHT,
                net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, 40, 16, x, w, -2, ELBOW, 0.33F, -elbow);
        pose.popPose();
    }

    /** ...and a line round its wrist, so its hand is told from its sleeve ({@code pose} its forearm's space). */
    public static void ownWristInk(PoseStack pose, MultiBufferSource buffers, AbstractClientPlayer player, boolean left) {
        int w = player.getSkin().model() == PlayerSkin.Model.SLIM ? 3 : 4;
        float x0 = (left ? -1 : 1 - w) - 0.27F, x1 = x0 + w + 0.54F, z0 = -2.27F, z1 = 2.27F, y0 = 6.9F, y1 = 7.1F;
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(INK));
        Vector3f[] c = {new Vector3f(x0, y0, z0), new Vector3f(x1, y0, z0), new Vector3f(x1, y1, z0), new Vector3f(x0, y1, z0),
                new Vector3f(x0, y0, z1), new Vector3f(x1, y0, z1), new Vector3f(x1, y1, z1), new Vector3f(x0, y1, z1)};
        int none = net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, lit = LightTexture.FULL_BRIGHT;
        face(out, pose.last(), c, 1, 0, 3, 2, 0, 0, 4, 4, 0, 0, -1, lit, none);
        face(out, pose.last(), c, 4, 5, 6, 7, 0, 0, 4, 4, 0, 0, 1, lit, none);
        face(out, pose.last(), c, 0, 4, 7, 3, 0, 0, 4, 4, -1, 0, 0, lit, none);
        face(out, pose.last(), c, 5, 1, 2, 6, 0, 0, 4, 4, 1, 0, 0, lit, none);
    }

    /** That limb's two halves where {@code at} is (its own space, from its hip or shoulder). */
    private static void box(PoseStack.Pose at, VertexConsumer out, int light, int overlay, int u, int v, float x, int w, float top, float joint,
                            float grow, float bend) {
        float x0 = x - grow, x1 = x + w + grow, z0 = -2 - grow, z1 = 2 + grow, y0 = top - grow, y1 = top + 12 + grow;
        float cut = (float) Math.tan(bend / 2), cos = Mth.cos(bend), sin = Mth.sin(bend);
        // The corners as the player model numbers them: 0-3 at the front (z0), 4-7 at the back (z1); 0, 1, 4, 5 at the
        // top, 2, 3, 6, 7 at the bottom; 1, 2, 5, 6 on the x1 side.
        Vector3f[] upper = {
                new Vector3f(x0, y0, z0), new Vector3f(x1, y0, z0), new Vector3f(x1, joint - z0 * cut, z0), new Vector3f(x0, joint - z0 * cut, z0),
                new Vector3f(x0, y0, z1), new Vector3f(x1, y0, z1), new Vector3f(x1, joint - z1 * cut, z1), new Vector3f(x0, joint - z1 * cut, z1)};
        Vector3f[] lower = {
                new Vector3f(x0, joint + z0 * cut, z0), new Vector3f(x1, joint + z0 * cut, z0), new Vector3f(x1, y1, z0), new Vector3f(x0, y1, z0),
                new Vector3f(x0, joint + z1 * cut, z1), new Vector3f(x1, joint + z1 * cut, z1), new Vector3f(x1, y1, z1), new Vector3f(x0, y1, z1)};
        for (Vector3f corner : lower) {
            // Turned about the joint (round x through its middle).
            float dy = corner.y - joint, dz = corner.z;
            corner.set(corner.x, joint + dy * cos - dz * sin, dy * sin + dz * cos);
        }
        // The skin as the player model lays it on a w x 12 x 4 box: its ends (top u+4.., bottom u+4+w..), its sides
        // (u.., u+4.., u+4+w.., u+8+w..), the upper half of their rows on the upper, the lower half on the lower; the
        // joint's cut ends not drawn.
        float s0 = v + 4, sJoint = v + 10, s1 = v + 16, a = u + 4, b = u + 4 + w, c = u + 8 + w, d = u + 8 + 2 * w;
        face(out, at, upper, 5, 4, 0, 1, a, v, b, v + 4, 0, -1, 0, light, overlay);
        face(out, at, upper, 0, 4, 7, 3, u, s0, a, sJoint, -1, 0, 0, light, overlay);
        face(out, at, upper, 1, 0, 3, 2, a, s0, b, sJoint, 0, 0, -1, light, overlay);
        face(out, at, upper, 5, 1, 2, 6, b, s0, c, sJoint, 1, 0, 0, light, overlay);
        face(out, at, upper, 4, 5, 6, 7, c, s0, d, sJoint, 0, 0, 1, light, overlay);
        face(out, at, lower, 2, 3, 7, 6, b, v + 4, b + w, v, 0, cos, sin, light, overlay);
        face(out, at, lower, 0, 4, 7, 3, u, sJoint, a, s1, -1, 0, 0, light, overlay);
        face(out, at, lower, 1, 0, 3, 2, a, sJoint, b, s1, 0, sin, -cos, light, overlay);
        face(out, at, lower, 5, 1, 2, 6, b, sJoint, c, s1, 1, 0, 0, light, overlay);
        face(out, at, lower, 4, 5, 6, 7, c, sJoint, d, s1, 0, -sin, cos, light, overlay);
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
