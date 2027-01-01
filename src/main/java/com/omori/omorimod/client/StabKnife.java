package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * OMORI's knife in its STAB (DefeatClient), put exactly where it must be rather than turned by eye: the middle of its
 * handle in its hand (drawn: hanging, its edge out from its leg) or between both its hands (gripped), its blade from
 * there straight at its chest, its edge up (client/StabArms); once in its chest it stays in it, whatever its hands do.
 * Each frame, from where the model's parts are (its hands, its chest) and where the knife's own model puts its handle and
 * tip (its picture, shiny_knife_hand.png, through its third person transform), the one turn and move that takes them
 * there (ItemInHandLayerMixin).
 * <p>
 * For tests ({@link #measuring}): where the knife really was drawn, read back from the vertices of its picture's faces
 * ({@link #last}), and a laser out of its tip along its blade ({@link #laser}).
 */
public final class StabKnife {

    /** shiny_knife_hand.png's size, the middle of its handle (its dark pixels' centre) and its tip (the pixel farthest along it). */
    private static final float SIZE = 108, HANDLE_X = 22.13F, HANDLE_Y = 86.61F, TIP_X = 90.5F, TIP_Y = 14.5F;
    /**
     * Its edge's side in the picture: square to the knife (handle to tip), towards its cutting edge (upper left: where
     * its blade's heel drops past its handle, curved up to its tip, its bevel a band along it; its back, lower right,
     * is straight, in line with its handle's), x right and y down.
     */
    private static final float EDGE_X = -0.726F, EDGE_Y = -0.688F;
    /** A model pixel, in the model's blocks. */
    private static final float PX = 1 / 16F;

    /** The camera's view of the model being drawn (ItemInHandLayer.render's start): its parts' own space. */
    private static final Matrix4f MODEL = new Matrix4f();

    /** For tests: read back where the knife was drawn, each frame ({@link #last}). */
    public static boolean measuring;
    /** For tests: the laser out of its tip (red), its chest (green), its hands (blue), its handle (yellow). */
    public static boolean laser;
    /** For tests: the last knife measured. */
    @Nullable
    public static volatile Measure last;

    private StabKnife() {
    }

    /**
     * Where the knife was drawn (model pixels, the model's own space; its STAB's time {@code t}).
     *
     * @param handleOff   from the middle of its handle to where it must be (its hand; between both hands, gripped)
     * @param handsGap    between the middles of its two fists
     * @param aimError    degrees between its blade's way (handle to tip) and the way from its handle to its chest
     * @param tipDepth    how far its tip is past its chest's front (in it), along its blade; less than 0: short of it
     * @param incidence   degrees between its blade and straight into its chest (its chest's front's normal)
     * @param bladeLength from the middle of its handle to its tip
     * @param predicted   from its tip as drawn to where this class meant it to be
     * @param gripped     how far gripped with both hands (0 drawn, in one hand, to 1)
     * @param downAngle   degrees between its blade and straight down
     * @param edgeOff     degrees between the way its edge looks and the way it must (gripped: up, as far as its blade
     *                    lets it; drawn: out from its leg)
     * @param edgeUp      degrees between the way its edge looks and straight up
     */
    public record Measure(float t, float handleOff, float handsGap, float aimError, float tipDepth, float incidence,
                          float bladeLength, float predicted, float gripped, float downAngle, float edgeOff, float edgeUp) {
        @Override
        public String toString() {
            return String.format(java.util.Locale.ROOT, "t %.1f gripped %.2f: handle off %.3f px, hands %.2f px apart, aim error %.3f deg, "
                            + "tip depth %+.2f px, incidence %.1f deg, blade %.2f px, predicted off %.3f px, blade %.1f deg from straight down, "
                            + "edge %.2f deg off, %.1f deg from straight up",
                    t, gripped, handleOff, handsGap, aimError, tipDepth, incidence, bladeLength, predicted, downAngle, edgeOff, edgeUp);
        }
    }

    /** ItemInHandLayerMixin, at the start of drawing what a model holds: the model's own space. */
    public static void modelPose(PoseStack pose) {
        MODEL.set(pose.last().pose());
    }

    /**
     * ItemInHandLayerMixin, drawing what a hand holds ({@code pose} at the hand, where vanilla puts it): the knife in
     * OMORI's STAB put in place and drawn ({@code draw}, with the buffers to draw it in). False: not this (draw as usual).
     */
    public static boolean render(Object parentModel, LivingEntity entity, ItemStack stack, ItemDisplayContext context, boolean left,
                                 PoseStack pose, MultiBufferSource buffers, Consumer<MultiBufferSource> draw) {
        DefeatClient.Sequence s = DefeatClient.of(entity);
        if (s == null || !s.stab() || !(parentModel instanceof HumanoidModel<?> model)
                || left != (entity.getMainArm() == HumanoidArm.LEFT)) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        float t = s.time(mc.getTimer().getGameTimeDeltaPartialTick(false));
        float shown = DefeatClient.knifeDrawn(t), gripped = DefeatClient.knifeGripped(t);
        if (shown <= 0) {
            return false;
        }

        // Model <- hand: what ItemInHandLayer did from the model's space to its hand (rigid: no scale in it).
        Matrix4f modelToCamera = new Matrix4f(MODEL);
        Matrix4f handToModel = new Matrix4f(modelToCamera).invert().mul(pose.last().pose());
        Matrix4f modelToHand = new Matrix4f(handToModel).invert();

        // Where the knife's own model puts its handle and tip in its hand (before anything of ours).
        Matrix4f item = itemTransform(mc, entity, stack, context, left);
        Vector3f handle0 = item.transformPosition(new Vector3f(HANDLE_X / SIZE, 1 - HANDLE_Y / SIZE, 0.5F));
        Vector3f tip0 = item.transformPosition(new Vector3f(TIP_X / SIZE, 1 - TIP_Y / SIZE, 0.5F));
        Vector3f blade0 = new Vector3f(tip0).sub(handle0).normalize();
        Vector3f edge0 = item.transformDirection(new Vector3f(EDGE_X, -EDGE_Y, 0));
        orthonormal(edge0, blade0);

        // Where it must be (the model's space): its hands, its chest.
        HumanoidArm arm = left ? HumanoidArm.LEFT : HumanoidArm.RIGHT;
        boolean slim = entity instanceof net.minecraft.client.player.AbstractClientPlayer player
                && player.getSkin().model() == net.minecraft.client.resources.PlayerSkin.Model.SLIM;
        Vector3f own = fist(model, arm, slim), other = fist(model, arm.getOpposite(), slim);
        Vector3f chest = at(model.body, StabArms.chest());
        int outward = arm == HumanoidArm.RIGHT ? -1 : 1;
        // Drawn: hanging in its hand, the blade down (a little out from its leg), its edge outward (its flat towards
        // what is in front of it).
        Vector3f drawnBlade = new Vector3f(outward * DRAWN_OUT, 1, 0).normalize();
        Vector3f drawnEdge = edgeTowards(new Vector3f(outward, 0, 0), drawnBlade);
        // Gripped: between both hands, the blade straight at its chest, its edge up.
        Vector3f handle = new Vector3f(own).add(towards(model.body, StabArms.inFist(outward, slim, t)).mul(gripped * PX));
        Vector3f blade = new Vector3f(drawnBlade).lerp(towards(model.body, StabArms.blade(t)), gripped).normalize();
        Vector3f edge = new Vector3f(drawnEdge).lerp(towards(model.body, StabArms.edge(t)), gripped);
        if (DefeatClient.stabThrust(t) >= 1) {
            // In its chest: there for good (its hands on it until it goes over, when they slip off).
            handle = at(model.body, StabArms.handle(t));
        }
        float scale = DefeatClient.KNIFE_SCALE;
        if (shown < 1) {
            // Being drawn: from as it is held anyway.
            handle = handToModel.transformPosition(new Vector3f(handle0)).lerp(handle, shown);
            blade = handToModel.transformDirection(new Vector3f(blade0)).lerp(blade, shown).normalize();
            edge = handToModel.transformDirection(new Vector3f(edge0)).lerp(edge, shown);
            scale = 1 + (scale - 1) * shown;
        }
        orthonormal(edge, blade);

        // The same in its hand's space: the turn taking (blade0, edge0) to (blade, edge), about its handle.
        Vector3f handleInHand = modelToHand.transformPosition(new Vector3f(handle));
        Vector3f bladeInHand = modelToHand.transformDirection(new Vector3f(blade)).normalize();
        Vector3f edgeInHand = modelToHand.transformDirection(new Vector3f(edge));
        orthonormal(edgeInHand, bladeInHand);
        Matrix3f from = frame(blade0, edge0), to = frame(bladeInHand, edgeInHand);
        Quaternionf turn = to.mul(from.transpose()).getNormalizedRotation(new Quaternionf());

        pose.pushPose();
        pose.translate(handleInHand.x, handleInHand.y, handleInHand.z);
        pose.mulPose(turn);
        pose.scale(scale, scale, scale);
        pose.translate(-handle0.x, -handle0.y, -handle0.z);
        if (!measuring && !laser) {
            draw.accept(buffers);
            pose.popPose();
            return true;
        }
        Recording recording = new Recording(buffers);
        draw.accept(recording);
        pose.popPose();

        // Read back: its picture's two faces (the quads covering all of it), its handle's and tip's pixels on them, and a
        // pixel off its handle towards its edge (which way its edge looks).
        Vector3f[] drawn = recording.pointsOf(new float[][]{{HANDLE_X / SIZE, HANDLE_Y / SIZE}, {TIP_X / SIZE, TIP_Y / SIZE},
                {(HANDLE_X + 10 * EDGE_X) / SIZE, (HANDLE_Y + 10 * EDGE_Y) / SIZE}});
        if (drawn == null) {
            return true;
        }
        Matrix4f cameraToModel = new Matrix4f(modelToCamera).invert();
        Vector3f handleDrawn = cameraToModel.transformPosition(new Vector3f(drawn[0]));
        Vector3f tipDrawn = cameraToModel.transformPosition(new Vector3f(drawn[1]));
        Vector3f bladeDrawn = new Vector3f(tipDrawn).sub(handleDrawn);
        float bladeLength = bladeDrawn.length();
        bladeDrawn.normalize();
        Vector3f edgeDrawn = cameraToModel.transformPosition(new Vector3f(drawn[2])).sub(handleDrawn);
        orthonormal(edgeDrawn, bladeDrawn);
        // (Gripped, straight up as far as its blade lets it; drawn, out from its leg.)
        Vector3f up = new Vector3f(0, -1, 0);
        Vector3f edgeMeant = gripped >= 1 ? edgeTowards(up, bladeDrawn) : edgeTowards(new Vector3f(outward, 0, 0), bladeDrawn);
        Vector3f tipMeant = new Vector3f(handle).add(new Vector3f(blade).mul(bladeLength));
        Vector3f toChest = new Vector3f(chest).sub(handleDrawn).normalize();
        Vector3f into = towards(model.body, new Vector3f(0, 0, 1));
        // (Where its hands themselves say its handle is: in its one fist, or between both, under their middles.)
        Vector3f between = new Vector3f(own).lerp(other, 0.5F);
        Vector3f inHands = gripped >= 1 ? new Vector3f(between).add(towards(model.body, StabArms.inFist(outward, slim, t).setComponent(0, 0)).mul(PX)) : own;
        last = new Measure(t, handleDrawn.distance(inHands) / PX, own.distance(other) / PX,
                degrees(bladeDrawn, toChest), new Vector3f(tipDrawn).sub(chest).dot(bladeDrawn) / PX, degrees(bladeDrawn, into),
                bladeLength / PX, tipDrawn.distance(tipMeant) / PX, gripped, 180 - degrees(bladeDrawn, up), degrees(edgeDrawn, edgeMeant),
                degrees(edgeDrawn, up));
        if (laser) {
            drawLaser(buffers, modelToCamera, tipDrawn, bladeDrawn, chest, between, handleDrawn);
        }
        return true;
    }

    /** Drawn: how far out from its leg the blade hangs (for each 1 down). */
    private static final float DRAWN_OUT = 0.12F;

    /** The middle of the fist on that arm (the model's space): 1 px in from the arm's end, in the middle of it. */
    private static Vector3f fist(HumanoidModel<?> model, HumanoidArm arm, boolean slim) {
        PoseStack stack = new PoseStack();
        int side = arm == HumanoidArm.RIGHT ? -1 : 1;
        if (slim && model instanceof net.minecraft.client.model.PlayerModel<?>) {
            // (A slim arm's joint is moved half a pixel in by it, in the model's space: right for an arm hanging, not for
            // one turned over, as both are on the knife. Taken off again: a slim arm's middle is half a pixel out of it.)
            stack.translate(side * 0.5F * PX, 0, 0);
        }
        model.translateToHand(arm, stack);
        return stack.last().pose().transformPosition(new Vector3f(side * (slim ? 0.5F : 1) * PX, 9 * PX, 0));
    }

    /** A point of a part (its own pixels), in the model's space. */
    private static Vector3f at(ModelPart part, Vector3f point) {
        PoseStack stack = new PoseStack();
        part.translateAndRotate(stack);
        return stack.last().pose().transformPosition(point.mul(PX));
    }

    /** A way in a part's own space (as long as it is), in the model's. */
    private static Vector3f towards(ModelPart part, Vector3f way) {
        PoseStack stack = new PoseStack();
        part.translateAndRotate(stack);
        return stack.last().pose().transformDirection(way);
    }

    /** The knife's transform in its hand as ItemRenderer applies it (its display transform, then its middle at 0). */
    private static Matrix4f itemTransform(Minecraft mc, LivingEntity entity, ItemStack stack, ItemDisplayContext context, boolean left) {
        BakedModel model = mc.getItemRenderer().getModel(stack, entity.level(), entity, entity.getId() + context.ordinal());
        PoseStack transform = new PoseStack();
        net.neoforged.neoforge.client.ClientHooks.handleCameraTransforms(transform, model, context, left);
        transform.translate(-0.5F, -0.5F, -0.5F);
        return new Matrix4f(transform.last().pose());
    }

    /** The way square to {@code blade} (a unit vector) nearest {@code toward}: where an edge looks, turned that way. */
    private static Vector3f edgeTowards(Vector3f toward, Vector3f blade) {
        Vector3f edge = new Vector3f(toward);
        orthonormal(edge, blade);
        return edge;
    }

    /** {@code v} made square to {@code axis} (a unit vector) and of length 1. */
    private static void orthonormal(Vector3f v, Vector3f axis) {
        v.sub(new Vector3f(axis).mul(v.dot(axis))).normalize();
    }

    /** Columns: the blade, the way its edge looks, and the third way square to both (its flat's normal). */
    private static Matrix3f frame(Vector3f blade, Vector3f edge) {
        Vector3f third = new Vector3f(blade).cross(edge);
        return new Matrix3f(blade, edge, third);
    }

    private static float degrees(Vector3f a, Vector3f b) {
        return (float) Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, new Vector3f(a).normalize().dot(new Vector3f(b).normalize())))));
    }

    // ---------------------------------------------------------------- for tests

    private static void drawLaser(MultiBufferSource buffers, Matrix4f modelToCamera, Vector3f tip, Vector3f blade, Vector3f chest,
                                  Vector3f hands, Vector3f handle) {
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        // Out of its tip, along its blade, on through wherever it points.
        line(lines, modelToCamera, tip, new Vector3f(tip).add(new Vector3f(blade).mul(14 * PX)), 0xFFFF2020);
        cross(lines, modelToCamera, chest, 0xFF20FF20);
        cross(lines, modelToCamera, hands, 0xFF3060FF);
        cross(lines, modelToCamera, handle, 0xFFFFE020);
    }

    private static void cross(VertexConsumer lines, Matrix4f m, Vector3f at, int color) {
        float r = 0.8F * PX;
        line(lines, m, new Vector3f(at).add(-r, 0, 0), new Vector3f(at).add(r, 0, 0), color);
        line(lines, m, new Vector3f(at).add(0, -r, 0), new Vector3f(at).add(0, r, 0), color);
        line(lines, m, new Vector3f(at).add(0, 0, -r), new Vector3f(at).add(0, 0, r), color);
    }

    private static void line(VertexConsumer lines, Matrix4f m, Vector3f a, Vector3f b, int color) {
        Vector3f from = m.transformPosition(new Vector3f(a)), to = m.transformPosition(new Vector3f(b));
        Vector3f normal = new Vector3f(to).sub(from).normalize();
        lines.addVertex(from.x, from.y, from.z).setColor(color).setNormal(normal.x, normal.y, normal.z);
        lines.addVertex(to.x, to.y, to.z).setColor(color).setNormal(normal.x, normal.y, normal.z);
    }

    /** Buffers that also keep each vertex drawn (where, and where on the atlas). */
    private static final class Recording implements MultiBufferSource {
        private final MultiBufferSource buffers;
        private final List<List<float[]>> drawn = new ArrayList<>();

        Recording(MultiBufferSource buffers) {
            this.buffers = buffers;
        }

        @Override
        public VertexConsumer getBuffer(RenderType type) {
            List<float[]> vertices = new ArrayList<>();
            drawn.add(vertices);
            return new Kept(buffers.getBuffer(type), vertices);
        }

        /**
         * Points of the picture (0 to 1 across and down it) where they were drawn: on each of its faces covering all of
         * it (the quads spanning the most of the atlas), from their corners; the faces' average (the knife's middle).
         * Of what was drawn first only: the knife's own picture. What is drawn with it after that is not the knife: its
         * sparkles (client/KnifeSparkles), each a quad spanning all of a picture of its own, far more than the knife's
         * faces span of the atlas, were read in the knife's place (a SHINY or RED KNIFE measured wrong everywhere).
         */
        @Nullable
        Vector3f[] pointsOf(float[][] points) {
            List<float[][]> quads = new ArrayList<>();
            float widest = 0;
            for (List<float[]> vertices : drawn.isEmpty() ? drawn : drawn.subList(0, 1)) {
                for (int i = 0; i + 3 < vertices.size(); i += 4) {
                    float[][] quad = {vertices.get(i), vertices.get(i + 1), vertices.get(i + 2), vertices.get(i + 3)};
                    quads.add(quad);
                    widest = Math.max(widest, span(quad));
                }
            }
            Vector3f[] sum = new Vector3f[points.length];
            int faces = 0;
            for (float[][] quad : quads) {
                if (span(quad) < widest * 0.98F) {
                    continue;
                }
                float u0 = Float.MAX_VALUE, u1 = -Float.MAX_VALUE, v0 = Float.MAX_VALUE, v1 = -Float.MAX_VALUE;
                for (float[] v : quad) {
                    u0 = Math.min(u0, v[3]);
                    u1 = Math.max(u1, v[3]);
                    v0 = Math.min(v0, v[4]);
                    v1 = Math.max(v1, v[4]);
                }
                for (int p = 0; p < points.length; p++) {
                    Vector3f at = onQuad(quad, u0 + points[p][0] * (u1 - u0), v0 + points[p][1] * (v1 - v0));
                    sum[p] = sum[p] == null ? at : sum[p].add(at);
                }
                faces++;
            }
            if (faces == 0) {
                return null;
            }
            for (Vector3f v : sum) {
                v.div(faces);
            }
            return sum;
        }

        private static float span(float[][] quad) {
            float u0 = Float.MAX_VALUE, u1 = -Float.MAX_VALUE, v0 = Float.MAX_VALUE, v1 = -Float.MAX_VALUE;
            for (float[] v : quad) {
                u0 = Math.min(u0, v[3]);
                u1 = Math.max(u1, v[3]);
                v0 = Math.min(v0, v[4]);
                v1 = Math.max(v1, v[4]);
            }
            return (u1 - u0) * (v1 - v0);
        }

        /** Where (u, v) is on a quad (its corners' places and atlas spots: a parallelogram in both). */
        private static Vector3f onQuad(float[][] q, float u, float v) {
            float au = q[1][3] - q[0][3], av = q[1][4] - q[0][4], bu = q[3][3] - q[0][3], bv = q[3][4] - q[0][4];
            float det = au * bv - bu * av;
            float a = ((u - q[0][3]) * bv - bu * (v - q[0][4])) / det, b = (au * (v - q[0][4]) - (u - q[0][3]) * av) / det;
            return new Vector3f(q[0][0], q[0][1], q[0][2])
                    .add(new Vector3f(q[1][0] - q[0][0], q[1][1] - q[0][1], q[1][2] - q[0][2]).mul(a))
                    .add(new Vector3f(q[3][0] - q[0][0], q[3][1] - q[0][1], q[3][2] - q[0][2]).mul(b));
        }
    }

    /** A vertex consumer passing everything on, keeping each vertex's place and atlas spot. */
    private static final class Kept implements VertexConsumer {
        private final VertexConsumer to;
        private final List<float[]> vertices;
        @Nullable
        private float[] current;

        Kept(VertexConsumer to, List<float[]> vertices) {
            this.to = to;
            this.vertices = vertices;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            current = new float[]{x, y, z, 0, 0};
            vertices.add(current);
            to.addVertex(x, y, z);
            return this;
        }

        @Override
        public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float nx, float ny, float nz) {
            current = new float[]{x, y, z, u, v};
            vertices.add(current);
            to.addVertex(x, y, z, color, u, v, overlay, light, nx, ny, nz);
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            to.setColor(r, g, b, a);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            if (current != null) {
                current[3] = u;
                current[4] = v;
            }
            to.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            to.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            to.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            to.setNormal(x, y, z);
            return this;
        }
    }
}
