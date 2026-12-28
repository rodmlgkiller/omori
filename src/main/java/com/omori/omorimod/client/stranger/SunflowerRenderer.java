package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.stranger.StrangerSunflower;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * STRANGER's sunflowers (stranger/StrangerSunflower): a stem of blocks curving toward where it looks, broad leaves flat
 * sprites, a head of two rings of petals round a disc of seeds with its own thickness. It rises closed and opens;
 * draws its head back before its petals; dried, hangs its head and shakes; cut, its head falls; darker when dried.
 */
public final class SunflowerRenderer extends EntityRenderer<StrangerSunflower> {

    private static final ResourceLocation[] FRESH = {texture("sunflower_stem"), texture("sunflower_leaf"), texture("sunflower_petal"),
            texture("sunflower_seeds")};
    private static final ResourceLocation[] DRY = {texture("dry_sunflower_stem"), texture("dry_sunflower_leaf"),
            texture("dry_sunflower_petal"), texture("dry_sunflower_seeds")};
    private static final ResourceLocation WHITE = texture("white");
    private static final int STEM = 0, LEAF = 1, PETAL = 2, SEEDS = 3;
    /** Blocks: where it is cut through. */
    private static final double CUT_AT = 0.85;
    /** For tests: how many heads have been drawn falling. */
    private static int fallen;

    public SunflowerRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.35F;
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/effect/" + name + ".png");
    }

    public static int fallenForTests() {
        return fallen;
    }

    @Override
    public ResourceLocation getTextureLocation(StrangerSunflower flower) {
        return (flower.dry() ? DRY : FRESH)[STEM];
    }

    @Override
    public void render(StrangerSunflower flower, float yaw, float partial, PoseStack poseStack, MultiBufferSource buffers, int light) {
        // (Its age as the server counts it; its own ticks for what only the client does: its slow sway, a blow's.)
        float age = flower.age() + partial, clock = flower.tickCount + partial;
        float out = flower.out(partial);
        if (out <= 0) {
            return;
        }
        boolean dry = flower.dry();
        ResourceLocation[] skin = dry ? DRY : FRESH;
        float cut = age - flower.cutAt();
        float headYaw = Mth.rotLerp(partial, flower.headYawO, flower.headYaw), headPitch = Mth.lerp(partial, flower.headPitchO, flower.headPitch);
        int seed = flower.getId();

        // Its stirring: a slow sway; a blow's; its shake (dried); its head drawn back before its petals.
        double sway = Math.sin(clock * 0.07 + seed) * 0.04, side = Math.cos(clock * 0.05 + seed * 3) * 0.03;
        float struck = clock - flower.swayedAt;
        if (struck >= 0 && struck < 14) {
            sway += Math.sin(struck * 1.6) * 0.3 * (1 - struck / 14);
        }
        float acting = age - flower.actAt();
        double jitter = 0, pulled = 0, flare = 1;
        float nod = 0;
        if (dry && acting >= 0 && acting < StrangerSunflower.SHAKE) {
            double strength = Math.sin(Math.PI * acting / StrangerSunflower.SHAKE);
            sway += Math.sin(acting * 2.9) * 0.28 * strength;
            side += Math.cos(acting * 3.7) * 0.2 * strength;
            jitter = strength;
        } else if (!dry && acting >= 0 && acting < StrangerSunflower.WINDUP + StrangerSunflower.PETALS * StrangerSunflower.PETAL_GAP) {
            if (acting < StrangerSunflower.WINDUP) {
                // (Its warning: drawn back, its face tipped up, its petals spread wide.)
                float drawn = acting / StrangerSunflower.WINDUP, eased = Mth.sin(drawn * Mth.HALF_PI);
                pulled = 0.3 * eased;
                nod = -24 * eased;
                flare = 1 + 0.2 * eased;
                jitter = 0.5 * drawn;
            } else {
                // (A snap forward with each petal.)
                float snap = 1 - (acting - StrangerSunflower.WINDUP) % StrangerSunflower.PETAL_GAP / StrangerSunflower.PETAL_GAP;
                pulled = -0.14 * snap;
                nod = 12 * snap;
                flare = 1 - 0.08 * snap;
            }
        }
        Vec3 look = StrangerSunflower.way(headYaw, headPitch + nod);
        if (jitter > 0) {
            sway += (Math.sin(clock * 5.3) * 0.03) * jitter;
            side += (Math.cos(clock * 6.7) * 0.03) * jitter;
        }

        // Where its neck and head are, leaning a little toward where it looks; the stem, up from its foot and into the
        // back of its head from behind.
        double neck = StrangerSunflower.HEAD * out;
        Vec3 flat = new Vec3(look.x, 0, look.z);
        flat = flat.lengthSqr() < 1e-4 ? Vec3.ZERO : flat.normalize();
        Vec3 across = new Vec3(-flat.z, 0, flat.x);
        Vec3 lean = flat.scale(0.14 + sway - pulled).add(across.scale(side));
        float open = Mth.clamp((out - 0.55F) / 0.45F, 0, 1), size = Mth.clamp((out - 0.25F) / 0.5F, 0.35F, 1);
        Vec3 head = lean.add(0, neck, 0).add(look.scale(0.12 - pulled * 0.6));
        Vec3 back = head.subtract(look.scale(0.11 * size));
        Vec3[] curve = {Vec3.ZERO, new Vec3(0, neck * 0.55, 0), back.subtract(look.scale(0.32 * size)), back};
        boolean isCut = cut >= 0;
        double cutShare = 0;
        while (cutShare < 1 && bezier(curve, cutShare).y < CUT_AT) {
            cutShare += 0.02;
        }

        poseStack.pushPose();
        if (cut >= FALLING_SINKS) {
            // (The stump, down into the floor at last.)
            poseStack.translate(0, -(cut - FALLING_SINKS) / (StrangerSunflower.FALLS - FALLING_SINKS) * 1.1, 0);
        }
        PoseStack.Pose pose = poseStack.last();
        VertexConsumer stem = buffers.getBuffer(RenderType.entityCutoutNoCull(skin[STEM]));
        double along = stem(stem, pose, curve, 0, isCut ? cutShare : 1, 10, light);
        leaves(flower, buffers.getBuffer(RenderType.entityCutoutNoCull(skin[LEAF])), pose, curve, isCut ? cutShare : 1, dry, seed,
                light, out);
        poseStack.popPose();

        // Its head, with the stem above the cut: whole, or falling.
        poseStack.pushPose();
        if (isCut) {
            fallen++;
            if (cut >= FALLING_SINKS) {
                poseStack.translate(0, -(cut - FALLING_SINKS) / (StrangerSunflower.FALLS - FALLING_SINKS) * 0.6, 0);
            }
            pose = poseStack.last();
            float down = Math.min(1, cut / 12F);
            // (Faster as it goes, a little bounce as it lands.)
            double fall = down * down, angle = Math.PI / 2 * fall - (cut > 12 && cut < 20 ? Math.sin((cut - 12) / 8 * Math.PI) * 0.14 : 0);
            Vec3 away = Vec3.directionFromRotation(0, flower.fallYaw());
            Vec3 axis = new Vec3(0, 1, 0).cross(away).normalize();
            Quaternionf turned = new Quaternionf().rotationAxis((float) angle, (float) axis.x, (float) axis.y, (float) axis.z);
            Quaternionf lying = new Quaternionf().rotationAxis((float) (Math.PI / 2), (float) axis.x, (float) axis.y, (float) axis.z);
            // (It drops off its stump as it goes: its head comes to lie on the floor, face down.)
            Vec3 pivot = bezier(curve, cutShare);
            double drop = Math.max(0, pivot.y + rotate(lying, back.subtract(pivot)).y - 0.11 * size - 0.1);
            Vec3 lower = pivot.subtract(0, drop * fall, 0);
            stem = buffers.getBuffer(RenderType.entityCutoutNoCull(skin[STEM]));
            Vec3 end = lower;
            for (int i = 1; i <= 6; i++) {
                Vec3 next = lower.add(rotate(turned, bezier(curve, cutShare + (1 - cutShare) * i / 6).subtract(pivot)));
                along = Shapes.stem(stem, pose, end, next, 0.07, 0.3, 0.5, along, 0xFFFFFFFF, light);
                end = next;
            }
            Vec3 facing = look.lerp(new Vec3(0, -1, 0), fall * 0.97).normalize();
            head(buffers, pose, skin, end.add(facing.scale(0.11 * size)), facing, size, open, 1, dry, seed, light, 0, clock);
        } else {
            head(buffers, poseStack.last(), skin, head, look, size, open, flare, dry, seed, light, jitter, clock);
        }
        poseStack.popPose();
        super.render(flower, yaw, partial, poseStack, buffers, light);
    }

    /** The age past its cut at which what is left starts into the floor. */
    private static final float FALLING_SINKS = 28;

    /** The stem's line: from its foot ({@code t} 0) into the back of its head ({@code t} 1), a cubic curve. */
    private static Vec3 bezier(Vec3[] p, double t) {
        double s = 1 - t;
        return p[0].scale(s * s * s).add(p[1].scale(3 * s * s * t)).add(p[2].scale(3 * s * t * t)).add(p[3].scale(t * t * t));
    }

    private static Vec3 rotate(Quaternionf turn, Vec3 v) {
        Vector3f turned = turn.transform(new Vector3f((float) v.x, (float) v.y, (float) v.z));
        return new Vec3(turned.x, turned.y, turned.z);
    }

    /** The stem from {@code from} to {@code to} of its curve, in {@code pieces}; its picture's length so far. */
    private static double stem(VertexConsumer out, PoseStack.Pose pose, Vec3[] curve, double from, double to, int pieces, int light) {
        double along = 0;
        for (int i = 0; i < pieces; i++) {
            along = Shapes.stem(out, pose, bezier(curve, from + (to - from) * i / pieces), bezier(curve, from + (to - from) * (i + 1) / pieces),
                    0.07, 0.3, 0.5, along, 0xFFFFFFFF, light);
        }
        return along;
    }

    /** Broad leaves up it, one side and the other; dried, hanging. */
    private static void leaves(StrangerSunflower flower, VertexConsumer out, PoseStack.Pose pose, Vec3[] curve, double upTo,
                               boolean dry, int seed, int light, float grown) {
        RandomSource random = RandomSource.create(seed * 7L + 3);
        double[] at = {0.12, 0.22, 0.34, 0.47};
        double turn = random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < at.length; i++) {
            if (at[i] >= upTo || grown < 0.2F) {
                continue;
            }
            double a = turn + i * 2.4 + (random.nextDouble() - 0.5) * 0.5;
            Vec3 way = new Vec3(Math.cos(a), 0, Math.sin(a)), wide = new Vec3(-way.z, 0, way.x);
            double reach = (0.62 - i * 0.08) * Math.min(1, grown * 1.3), half = reach * 0.4;
            Vec3 foot = bezier(curve, at[i]);
            Vec3 tip = foot.add(way.scale(reach)).add(0, dry ? -0.3 - 0.1 * random.nextDouble() : 0.18, 0);
            Shapes.sprite(out, pose, foot.add(wide.scale(half)), foot.subtract(wide.scale(half)), tip.subtract(wide.scale(half)),
                    tip.add(wide.scale(half)), new float[]{0, 1, 1, 1, 1, 0, 0, 0}, 0xFFFFFFFF, light);
        }
    }

    /**
     * Its head at {@code c} looking {@code f}: green bracts behind, two rings of petals (closed over the seeds as it
     * rises), and the seeds: a disc of blocks with their picture on its face; {@code flare}: its petals spread so much wider.
     */
    private static void head(MultiBufferSource buffers, PoseStack.Pose pose, ResourceLocation[] skin, Vec3 c, Vec3 f, float size,
                             float open, double flare, boolean dry, int seed, int light, double jitter, float age) {
        Vec3 r = f.cross(new Vec3(0, 1, 0));
        r = r.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : r.normalize();
        Vec3 u = r.cross(f).normalize();
        RandomSource random = RandomSource.create(seed * 11L + 5);
        double disc = 0.4 * size, half = StrangerSunflower.HEAD_HALF * size * flare;

        // Bracts behind.
        VertexConsumer bracts = buffers.getBuffer(RenderType.entityCutoutNoCull(skin[LEAF]));
        for (int i = 0; i < 9; i++) {
            double a = i * Math.PI * 2 / 9 + 0.2;
            Vec3 dir = r.scale(Math.cos(a)).add(u.scale(Math.sin(a)));
            petal(bracts, pose, c.add(f.scale(-0.09)).add(dir.scale(disc * 0.6)), c.add(f.scale(-0.12)).add(dir.scale(disc + 0.24 * size)),
                    f.cross(dir).normalize().scale(0.13 * size), 0xFFFFFFFF, light);
        }
        // Petals: a back ring, longer, and a front one between them, cupped forward.
        VertexConsumer petals = buffers.getBuffer(RenderType.entityCutoutNoCull(skin[PETAL]));
        int count = 15;
        for (int ring = 0; ring < 2; ring++) {
            for (int i = 0; i < count; i++) {
                if (dry && random.nextFloat() < 0.22F) {
                    continue;
                }
                double a = (i + ring * 0.5) * Math.PI * 2 / count + (random.nextDouble() - 0.5) * 0.12;
                Vec3 dir = r.scale(Math.cos(a)).add(u.scale(Math.sin(a)));
                double long_ = (ring == 0 ? half : half * 0.88) * (0.92 + random.nextDouble() * 0.16);
                double back = ring == 0 ? -0.04 : 0.02;
                Vec3 foot = c.add(f.scale(back)).add(dir.scale(disc * 0.82));
                Vec3 opened = c.add(f.scale(back + (ring == 0 ? 0.04 : 0.14))).add(dir.scale(long_));
                Vec3 closed = c.add(f.scale(0.34 * size)).add(dir.scale(disc * 0.35));
                Vec3 tip = closed.lerp(opened, open);
                if (dry) {
                    // (Limp: its tip hanging.)
                    tip = tip.add(0, -(0.1 + random.nextDouble() * 0.22) * size, 0).add(f.scale(-0.05));
                }
                if (jitter > 0) {
                    tip = tip.add(u.scale(Math.sin(age * 4.1 + i) * 0.035 * jitter));
                }
                Vec3 wide = f.cross(dir).normalize().scale((ring == 0 ? 0.11 : 0.095) * size);
                int shade = ring == 0 ? 0xFFD8D8D8 : 0xFFFFFFFF;
                petal(petals, pose, foot, tip, wide, shade, light);
            }
        }
        // The seeds: a disc of blocks (two squares a quarter turn apart), their picture on its face.
        VertexConsumer edge = buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));
        int brown = dry ? 0xFF060606 : 0xFF3A2210, green = dry ? 0xFF121214 : 0xFF3E6A22;
        // (A green cup behind it, seen from the side and behind.)
        Shapes.beam(edge, pose, c.add(f.scale(-0.2 * size)), c.add(f.scale(-0.1 * size)), disc * 0.34, Math.PI / 4, green, light);
        Shapes.beam(edge, pose, c.add(f.scale(-0.19 * size)), c.add(f.scale(-0.095 * size)), disc * 0.34, 0, green, light);
        Shapes.beam(edge, pose, c.add(f.scale(-0.1 * size)), c.add(f.scale(-0.03)), disc * 0.62, 0, green, light);
        Shapes.beam(edge, pose, c.add(f.scale(-0.095 * size)), c.add(f.scale(-0.033)), disc * 0.62, Math.PI / 4, green, light);
        Shapes.beam(edge, pose, c.add(f.scale(-0.03)), c.add(f.scale(0.06)), disc * 0.72, 0, brown, light);
        Shapes.beam(edge, pose, c.add(f.scale(-0.035)), c.add(f.scale(0.055)), disc * 0.72, Math.PI / 4, brown, light);
        VertexConsumer seeds = buffers.getBuffer(RenderType.entityCutoutNoCull(skin[SEEDS]));
        Vec3 face = c.add(f.scale(0.09)), a = r.scale(disc * 1.04), b = u.scale(disc * 1.04);
        Shapes.sprite(seeds, pose, face.subtract(a).subtract(b), face.add(a).subtract(b), face.add(a).add(b), face.subtract(a).add(b),
                new float[]{0, 1, 1, 1, 1, 0, 0, 0}, 0xFFFFFFFF, light);
    }

    /** A petal (or bract) from {@code foot} to {@code tip}, {@code wide} each side of its middle. */
    private static void petal(VertexConsumer out, PoseStack.Pose pose, Vec3 foot, Vec3 tip, Vec3 wide, int colour, int light) {
        Shapes.sprite(out, pose, foot.subtract(wide), foot.add(wide), tip.add(wide), tip.subtract(wide),
                new float[]{0, 1, 1, 1, 1, 0, 0, 0}, colour, light);
    }
}
