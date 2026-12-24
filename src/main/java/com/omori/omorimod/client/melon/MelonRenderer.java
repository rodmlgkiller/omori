package com.omori.omorimod.client.melon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.Cubes;
import com.omori.omorimod.melon.boss.MelonArm;
import com.omori.omorimod.melon.boss.MelonEntities;
import com.omori.omorimod.melon.boss.MelonMimic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The melon mimic: the mod's own watermelons, a pile of them grown into one, about a big one cracked open that is its mouth
 * (MelonHeadShape), and an arm of them out to each of its hands
 * (MelonArm). Coming together, all it takes to be it: one, two, four... a hundred and twenty eight, torn by the glitch, and all
 * of them into their places.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class MelonRenderer<T extends Mob> extends MobRenderer<T, EntityModel<T>> {

    /** Its melons but for its mouth: across, up, ahead (blocks), how big, turned (degrees). */
    private static final float[][] PILE = {
            {-1.45F, 0.6F, 0.25F, 1.25F, 20}, {1.45F, 0.6F, 0.25F, 1.25F, -35}, {-1.1F, 0.55F, -1.0F, 1.2F, 70}, {1.1F, 0.55F, -1.0F, 1.2F, 140},
            {0, 0.6F, -1.45F, 1.25F, 10}, {-1.35F, 0.45F, 1.2F, 0.95F, 50}, {1.35F, 0.45F, 1.2F, 0.95F, -20}, {0, 0.6F, 0, 1.4F, 0},
            {-1.75F, 1.75F, 0.05F, 1.2F, 100}, {1.75F, 1.75F, 0.05F, 1.2F, -100}, {-1.05F, 1.65F, -1.25F, 1.15F, 30}, {1.05F, 1.65F, -1.25F, 1.15F, 200},
            {0, 1.7F, -1.65F, 1.15F, 95}, {-0.95F, 2.7F, -1.0F, 1.05F, 15}, {0.95F, 2.7F, -1.0F, 1.05F, 130}, {0, 2.75F, -1.4F, 1.1F, 60},
            {-0.5F, 2.35F, -1.95F, 0.8F, 5}, {0.55F, 2.3F, -1.95F, 0.75F, 80}, {0, 1.6F, -0.75F, 1.4F, 40}, {0.05F, 3.35F, -1.7F, 0.6F, 25}};
    private static final int MOST = 128;
    /** Where each of them is when there are very many (blocks), and which it came out of. */
    private static final float[][] HEAP = new float[MOST][];
    private static final int MINT = 0x8CF4C4, MINT_DARK = 0x74CBA6, LINE = 0x33208A, SEED = 0xF7485A;

    static {
        RandomSource random = RandomSource.create(458);
        HEAP[0] = new float[]{0, 0.55F, 0, 0};
        for (int i = 1; i < MOST; i++) {
            float[] of = HEAP[i - Integer.highestOneBit(i)];
            double turn = random.nextDouble() * Math.PI * 2, far = 0.9 + random.nextDouble() * 0.9;
            HEAP[i] = new float[]{Mth.clamp(of[0] + (float) (Math.cos(turn) * far), -4.2F, 4.2F), Math.max(0.55F, of[1] + (random.nextFloat() - 0.35F) * 1.5F),
                    Mth.clamp(of[2] + (float) (Math.sin(turn) * far), -4.2F, 4.2F), random.nextFloat() * 360};
        }
    }

    public MelonRenderer(EntityRendererProvider.Context context, float shadow) {
        super(context, new EntityModel<>() {
            @Override
            public void setupAnim(T entity, float a, float b, float c, float d, float e) {
            }

            @Override
            public void renderToBuffer(PoseStack pose, VertexConsumer out, int light, int overlay, int colour) {
            }
        }, shadow);
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(MelonEntities.MIMIC.get(), c -> new MelonRenderer<MelonMimic>(c, 0));
        event.registerEntityRenderer(MelonEntities.ARM.get(), c -> new MelonRenderer<MelonArm>(c, 0));
        event.registerEntityRenderer(MelonEntities.SHOT.get(), MelonShotRenderer::new);
    }

    @Override
    @SuppressWarnings("deprecation")
    public ResourceLocation getTextureLocation(T entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    protected boolean shouldShowName(T entity) {
        return false;
    }

    @Override
    public void render(T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (NeoForge.EVENT_BUS.post(new RenderLivingEvent.Pre<>(entity, this, partialTick, pose, buffers, light)).isCanceled()) {
            return;
        }
        if (entity instanceof MelonMimic mimic) {
            draw(mimic, partialTick, pose, buffers);
        }
        NeoForge.EVENT_BUS.post(new RenderLivingEvent.Post<>(entity, this, partialTick, pose, buffers, light));
    }

    private static float ease(float k) {
        k = Mth.clamp(k, 0, 1);
        return k * k * (3 - 2 * k);
    }

    /** A melon's colour: hurt, red; the glitch's now and then, so much of it. */
    private static float[] colour(Mob of, float angry, float glitch, RandomSource random) {
        if (glitch > 0 && random.nextFloat() < glitch) {
            return random.nextBoolean() ? new float[]{1, 0.43F, 0.78F} : new float[]{0.3F, 0.96F, 1};
        }
        if (of.hurtTime > 0) {
            float k = 0.6F * of.hurtTime / Math.max(1, of.hurtDuration);
            return new float[]{1, 1 - k, 1 - k};
        }
        return new float[]{1, 1 - 0.3F * angry, 1 - 0.38F * angry};
    }

    private static void melon(PoseStack pose, double x, double y, double z, float size, float turn, float tip, float[] c) {
        if (size <= 0.02F) {
            return;
        }
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(Axis.YP.rotationDegrees(turn));
        pose.mulPose(Axis.XP.rotationDegrees(tip));
        pose.scale(size, size, size);
        MelonMesh.draw(pose, c[0], c[1], c[2]);
        pose.popPose();
    }

    private static void draw(MelonMimic mimic, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        MelonMimic.Act act = mimic.act();
        float age = mimic.actAge(partialTick), ticks = mimic.tickCount + partialTick;
        // (The same for a tick: torn, not a blur.)
        RandomSource random = RandomSource.create(mimic.tickCount * 341873128712L);
        random.nextInt();
        float yaw = Mth.rotLerp(partialTick, mimic.yBodyRotO, mimic.yBodyRot);
        pose.pushPose();
        if (act == MelonMimic.Act.FORM && age < MelonMimic.ROARS) {
            forms(mimic, age, yaw, pose, buffers, random);
            pose.popPose();
            return;
        }
        float angry = 1 - mimic.getHealth() / mimic.getMaxHealth(), dying = mimic.deathTime > 0 ? Math.min(1, (mimic.deathTime + partialTick) / MelonMimic.DIES) : 0;
        boolean roars = act == MelonMimic.Act.FORM && age > MelonMimic.ROARS + 3;
        float shake = 0.05F * angry * angry + 0.28F * dying + (roars ? 0.07F : 0);
        pose.translate((random.nextFloat() - 0.5F) * 2 * shake, 0, (random.nextFloat() - 0.5F) * 2 * shake);
        float open = open(act, age, ticks, angry, dying), up = up(act, age), swell = 1 + 0.18F * dying * (0.5F + 0.5F * Mth.sin(ticks * 1.7F));
        // Its arms first, where its hands are in the world.
        MelonMesh.begin();
        for (int side = 0; side < 2; side++) {
            arm(mimic, side, partialTick, yaw, pose, ticks, act == MelonMimic.Act.FORM ? ease((age - MelonMimic.ROARS) / 14) : 1, random);
        }
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.scale(swell, swell, swell);
        for (int i = 0; i < PILE.length; i++) {
            float[] p = PILE[i];
            float breath = 1 + 0.025F * Mth.sin(ticks * 0.13F + i), off = shake * 0.9F;
            melon(pose, p[0] * breath + (random.nextFloat() - 0.5F) * off, p[1] * breath, p[2] + (random.nextFloat() - 0.5F) * off, p[3] * breath,
                    p[4] + 4 * Mth.sin(ticks * 0.09F + i * 2), 6 * Mth.sin(ticks * 0.07F + i), colour(mimic, angry, dying * 0.35F, random));
        }
        MelonMesh.end();
        mouth(mimic, pose, buffers, open, up, angry, ticks, 1);
        pose.popPose();
    }

    /** How open its mouth is (0 to 1), and how far up it looks (degrees). */
    private static float open(MelonMimic.Act act, float age, float ticks, float angry, float dying) {
        float idle = 0.07F + 0.05F * Mth.sin(ticks * 0.13F) + 0.1F * angry;
        if (dying > 0) {
            return 0.5F + 0.4F * Mth.sin(ticks * 1.3F);
        }
        return switch (act) {
            case FORM -> {
                float k = ease((age - MelonMimic.ROARS) / 6) * ease((MelonMimic.FORMED - age) / 8);
                yield Mth.lerp(k, 0.1F, 0.92F + 0.08F * Mth.sin(ticks * 2.4F));
            }
            case SLAM -> age < MelonMimic.DOWN ? 0.4F : 0.12F;
            case BOTH -> age < MelonMimic.BOTH_DOWN ? 0.7F : 0.15F;
            case SPIT -> {
                float since = age - MelonMimic.SPITS;
                yield since < 0 ? 0.12F + 0.4F * ease(age / MelonMimic.SPITS) : 0.6F + 0.4F * Math.max(0, 1 - since % MelonMimic.SPITS_EVERY / 3);
            }
            case SEEDS -> age < MelonMimic.SEEDS_FROM ? 0.1F : age < MelonMimic.SEEDS_TO ? 0.42F + 0.12F * Mth.sin(age * 3) : 0.2F;
            case GUARD -> 0.05F + 0.03F * Mth.sin(ticks * 1.1F);
            default -> idle;
        };
    }

    private static float up(MelonMimic.Act act, float age) {
        return switch (act) {
            case FORM -> 22 * ease((age - MelonMimic.ROARS) / 10) * ease((MelonMimic.FORMED - age) / 10);
            case SPIT -> 48 * ease(age / MelonMimic.SPITS) * ease((MelonMimic.SPITS + 46 - age) / 12);
            case BOTH -> age < MelonMimic.BOTH_DOWN ? 18 * ease(age / 10) : -10 * ease((MelonMimic.BOTH_OVER - age) / 20);
            case GUARD -> -8;
            default -> 0;
        };
    }

    /** An arm: from its shoulder up and out and down to its hand, melons smaller and smaller, the hand a big one and its fingers. */
    private static void arm(MelonMimic mimic, int side, float partialTick, float yaw, PoseStack pose, float ticks, float out, RandomSource random) {
        Vec3 way = Vec3.directionFromRotation(0, yaw), left = new Vec3(way.z, 0, -way.x).scale(side == 0 ? 1 : -1);
        Vec3 shoulder = left.scale(1.9).add(way.scale(0.2)).add(0, 2.05, 0);
        MelonArm arm = mimic.armId(side) >= 0 && mimic.level().getEntity(mimic.armId(side)) instanceof MelonArm a ? a : null;
        float grown = arm != null ? out : mimic.grown(side) * out;
        if (grown <= 0 || mimic.deathTime > 0) {
            return;
        }
        Vec3 hand = (arm != null ? arm.getPosition(partialTick).subtract(mimic.getPosition(partialTick)) : left.scale(2.7).add(way.scale(1.5))).add(0, 0.62, 0);
        float angry = arm == null ? 0 : 1 - arm.getHealth() / arm.getMaxHealth(), shake = 0.09F * angry + (arm == null ? 0.05F : 0);
        Vec3 elbow = shoulder.lerp(hand, 0.5).add(left.scale(0.9)).add(0, Math.max(0.5, 2.2 - 0.3 * shoulder.distanceTo(hand)), 0);
        int many = 6;
        for (int i = 1; i <= many; i++) {
            float k = i / (float) many, is = Mth.clamp(grown * many - i + 1, 0, 1);
            Vec3 at = shoulder.lerp(elbow, k).lerp(elbow.lerp(hand, k), k);
            float size = (i == many ? 1.25F : 0.92F - 0.05F * i) * is * (is < 1 ? 1 + 0.25F * Mth.sin(ticks * 1.4F) : 1);
            float[] c = colour(arm == null ? mimic : arm, angry, arm == null ? 0.22F : angry * 0.1F, random);
            melon(pose, at.x + (random.nextFloat() - 0.5F) * 2 * shake, at.y + (random.nextFloat() - 0.5F) * shake, at.z + (random.nextFloat() - 0.5F) * 2 * shake,
                    size, i * 67 - yaw, 10 * Mth.sin(ticks * 0.1F + i), c);
            if (i == many) {
                for (int f = -1; f <= 1; f++) {
                    Vec3 finger = at.add(way.scale(0.62 - 0.1 * Math.abs(f))).add(left.scale(0.45 * f)).add(0, -0.28, 0);
                    melon(pose, finger.x, finger.y, finger.z, 0.5F * is, f * 40, 0, c);
                }
            }
        }
    }

    /** What it is made of coming together. */
    private static void forms(MelonMimic mimic, float age, float yaw, PoseStack pose, MultiBufferSource buffers, RandomSource random) {
        float in = ease((age - MelonMimic.FUSES) / (MelonMimic.ROARS - MelonMimic.FUSES - 8));
        float glitch = age < MelonMimic.DOUBLES ? 0.1F + 0.5F * age / MelonMimic.DOUBLES : 0.35F * (1 - in);
        MelonMesh.begin();
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        for (int i = 0; i < MOST; i++) {
            // (Each out of the one it is of, ten ticks a doubling.)
            float born = i == 0 ? 0 : MelonMimic.DOUBLES + 10 * (31 - Integer.numberOfLeadingZeros(i));
            float is = i == 0 ? 1 : ease((age - born) / 7);
            if (is <= 0) {
                break;
            }
            float[] at = HEAP[i], of = i == 0 ? at : HEAP[i - Integer.highestOneBit(i)], to = PILE[i % PILE.length];
            boolean stays = i < PILE.length;
            double x = Mth.lerp(is, of[0], at[0]), y = Mth.lerp(is, of[1], at[1]), z = Mth.lerp(is, of[2], at[2]);
            if (in > 0) {
                // (Round and in.)
                double turn = (1 - in) * in * 5, c = Math.cos(turn), s = Math.sin(turn), rx = x * c - z * s, rz = x * s + z * c;
                x = Mth.lerp(in, rx, to[0]);
                y = Mth.lerp(in, y, to[1]) + 1.6 * Mth.sin(Mth.PI * in);
                z = Mth.lerp(in, rz, to[2]);
            }
            float size = Mth.lerp(in, 1, stays ? to[3] : 0.2F), slide = random.nextFloat() < glitch ? (random.nextFloat() - 0.5F) * 0.9F * glitch : 0;
            if (random.nextFloat() < glitch * 0.25F) {
                continue;
            }
            melon(pose, x + slide, y, z, size * (0.4F + 0.6F * is), Mth.lerp(in, at[3], to[4]), 0, colour(mimic, 0, glitch, random));
        }
        MelonMesh.end();
        float mouth = ease((age - MelonMimic.FUSES - 18) / 14);
        if (mouth > 0) {
            mouth(mimic, pose, buffers, 0.08F, 0, 0, age, mouth);
        }
    }

    /**
     * Its head (MelonHeadShape: a watermelon that opens across its middle), {@code open} so much, looking {@code up} (degrees): its
     * halves hinged behind; its stalk in a curl on top; seeds flying off to its sides as it opens.
     */
    private static void mouth(MelonMimic mimic, PoseStack pose, MultiBufferSource buffers, float open, float up, float angry, float ticks, float size) {
        VertexConsumer out = buffers.getBuffer(Cubes.type());
        float hurt = mimic.hurtTime > 0 ? 0.5F * mimic.hurtTime / Math.max(1, mimic.hurtDuration) : 0.16F * angry;
        pose.pushPose();
        pose.translate(0, 2.35, -0.25);
        pose.mulPose(Axis.XP.rotationDegrees(-up));
        pose.scale(size / 16, size / 16, size / 16);
        pose.pushPose();
        pose.mulPose(Axis.XP.rotationDegrees(14 * open));
        faces(out, pose, MelonHeadShape.DOWN, hurt);
        pose.popPose();
        pose.pushPose();
        pose.mulPose(Axis.XP.rotationDegrees(-46 * open));
        faces(out, pose, MelonHeadShape.UP, hurt);
        stalk(out, pose, ticks);
        pose.popPose();
        flying(out, pose, open, ticks);
        pose.popPose();
    }

    private static final float[] SIDES = {0.62F, 1, 0.86F, 0.94F, 0.78F, 0.78F};

    private static void faces(VertexConsumer out, PoseStack pose, java.util.List<MelonHeadShape.Face> faces, float hurt) {
        for (MelonHeadShape.Face face : faces) {
            int rgb = hurt > 0 ? Cubes.mix(face.rgb(), 0xFF3030, hurt) : face.rgb(), argb = 0xFF000000;
            for (int shift = 0; shift <= 16; shift += 8) {
                argb |= (int) ((rgb >> shift & 255) * SIDES[face.side()]) << shift;
            }
            Cubes.face(out, pose, argb, face.at());
        }
    }

    /** Up out of its top, round in a loop, its end curling over: mint, a violet line round it. */
    private static void stalk(VertexConsumer out, PoseStack pose, float ticks) {
        pose.pushPose();
        pose.translate(-1, 19.5F, 18);
        pose.mulPose(Axis.ZP.rotationDegrees(3 * Mth.sin(ticks * 0.09F)));
        float[][] on = {{0, 0}, {1.6F, 2.4F}, {2.6F, 5}, {2.4F, 7.8F}, {0.6F, 10}, {-2, 11.4F}, {-4.8F, 10.8F}, {-6.4F, 8.6F}, {-6, 6}, {-3.8F, 4.6F}, {-1.2F, 5.4F},
                {0.8F, 7.6F}, {1.8F, 10.4F}, {1.6F, 13.2F}, {0, 15.4F}, {-2.4F, 16.4F}, {-4.4F, 15.6F}};
        for (int i = 0; i < on.length; i++) {
            float half = i > 13 ? 0.9F : i < 3 ? 1.7F : 1.35F, x = on[i][0], y = on[i][1], z = i < 9 ? 0 : 1.5F;
            Cubes.box(out, pose, x - half - 0.6F, y - half - 0.6F, z - 0.7F, x + half + 0.6F, y + half + 0.6F, z + 0.7F, LINE);
            Cubes.box(out, pose, x - half, y - half, z - 1.1F, x + half, y + half, z + 1.1F, i % 4 == 3 ? MINT_DARK : MINT);
        }
        pose.popPose();
    }

    /** Seeds of its flesh flung out to its sides, from between its halves, over and over. */
    private static void flying(VertexConsumer out, PoseStack pose, float open, float ticks) {
        for (int i = 0; i < 6; i++) {
            int side = i % 2 == 0 ? 1 : -1;
            float k = Mth.frac(ticks / 26 + i * 0.37F), big = Mth.sin(Mth.PI * Math.min(1, k * 1.15F));
            if (big <= 0.05F) {
                continue;
            }
            pose.pushPose();
            pose.translate(side * (19 + 13 * k), (i / 2 - 1) * 3 + 7 * k * (1 - k) * 4 * (0.4F + open) - 2 * k, 24 - i);
            pose.mulPose(Axis.ZP.rotationDegrees(side * (20 + i * 25 + 60 * k)));
            float w = 1.7F * big, h = big;
            Cubes.box(out, pose, -w - 0.5F, -h - 0.5F, -0.6F, w + 0.5F, h + 0.5F, 0.6F, LINE);
            Cubes.box(out, pose, -w, -h, -1, w, h, 1, SEED);
            pose.popPose();
        }
    }
}
