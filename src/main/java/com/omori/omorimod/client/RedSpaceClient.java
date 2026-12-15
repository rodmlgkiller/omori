package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.redspace.RedSpace;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.Music;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * RED SPACE on the client: all round, its own parallax (map 465's !parallax_black_space: red, scratched), slowly
 * drifting; realistic red hands (img/animations/o_real_red_hands) and red arms (cut out of tileset BS_RedSpace01, as in
 * !red_space) floating far off, big and small, each its own way, turning a little; bs_listening.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class RedSpaceClient {

    private static final ResourceLocation SKY = OmoriSprites.rl("textures/redspace/sky.png");
    /** The hands, then the arms: their pictures and their width over their height. */
    private static final ResourceLocation[] HANDS = {OmoriSprites.rl("textures/redspace/hand_left.png"),
            OmoriSprites.rl("textures/redspace/hand_right.png"), OmoriSprites.rl("textures/redspace/arm_1.png"),
            OmoriSprites.rl("textures/redspace/arm_2.png"), OmoriSprites.rl("textures/redspace/arm_3.png"),
            OmoriSprites.rl("textures/redspace/arm_4.png")};
    private static final float[] ASPECT = {1, 1, 401 / 302F, 311 / 159F, 295 / 134F, 386 / 319F};
    private static final int HAND_PICTURES = 2;
    public static final Music MUSIC = new Music(ModSounds.RED_SPACE_MUSIC, 0, 0, true);

    /** The sky: a box this far round the camera, its picture this many times along each side, drifting this fast. */
    private static final float SKY_SIZE = 60, SKY_DRIFT = 0.0004F;
    private static final int SKY_REPEAT = 2;
    /** The hands and arms: how many of each, the space they fill round the camera (they wrap round it), how near they may come. */
    private static final int HAND_COUNT = 36, ARM_COUNT = 24;
    private static final float FIELD_W = 260, FIELD_H = 160, NEAREST = 26, FULL_FROM = 40;

    /** A hand or an arm: size is its height (blocks). */
    private record Hand(Vec3 base, Vec3 velocity, float size, int picture, boolean mirrored, float roll, float spin, float shade) {
    }

    private static final Hand[] FLOATING = new Hand[HAND_COUNT + ARM_COUNT];
    private static RenderType skyType;

    static {
        RandomSource random = RandomSource.create(465);
        for (int i = 0; i < FLOATING.length; i++) {
            boolean arm = i >= HAND_COUNT;
            Vec3 base = new Vec3(random.nextFloat() * FIELD_W, random.nextFloat() * FIELD_H, random.nextFloat() * FIELD_W);
            // Each its own way, slowly (blocks a tick).
            Vec3 dir = new Vec3(random.nextGaussian(), random.nextGaussian() * 0.5, random.nextGaussian()).normalize();
            float speed = 0.015F + random.nextFloat() * 0.06F;
            int picture = arm ? HAND_PICTURES + random.nextInt(HANDS.length - HAND_PICTURES) : random.nextInt(HAND_PICTURES);
            // (Arms reach a little less: their length is their width.)
            float size = (arm ? 14 : 6) + random.nextFloat() * random.nextFloat() * (arm ? 30 : 34);
            FLOATING[i] = new Hand(base, dir.scale(speed), size, picture, random.nextBoolean(), arm ? (random.nextFloat() - 0.5F) * 90
                    : random.nextFloat() * 360, (random.nextFloat() - 0.5F) * (arm ? 0.2F : 0.4F), 0.55F + random.nextFloat() * 0.45F);
        }
    }

    private RedSpaceClient() {
    }

    /**
     * RED SPACE's fog, dark red, is what its sky box fades into by distance; the game darkens it near the bottom of the
     * world in any main world that isn't superflat (as WhiteSpaceClient.onFogColor says), and its floor is at the bottom:
     * set to its biome's fog_color here, after that darkening.
     */
    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (inRedSpace()) {
            event.setRed(0x12 / 255F);   // its biome's fog_color, 0x120000
            event.setGreen(0);
            event.setBlue(0);
        }
    }

    public static boolean inRedSpace() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && RedSpace.isIn(mc.level);
    }

    @SubscribeEvent
    public static void onSelectMusic(SelectMusicEvent event) {
        if (inRedSpace() && Minecraft.getInstance().player != null) {
            event.setMusic(MUSIC);
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (!inRedSpace()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float time = mc.level.getGameTime() + partial;
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            if (skyType == null) {
                skyType = RedSpaceRenderTypes.sky(SKY);
            }
            RenderType sky = skyType;
            drawSky(event.getPoseStack(), buffers.getBuffer(sky), time);
            buffers.endBatch(sky);
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            drawHands(event.getPoseStack(), buffers, event.getCamera(), time);
            for (ResourceLocation hand : HANDS) {
                buffers.endBatch(RenderType.entityTranslucent(hand));
            }
        }
    }

    /** A box round the camera, its picture repeated on each side (its own proportions), drifting sideways. */
    private static void drawSky(PoseStack pose, VertexConsumer consumer, float time) {
        Matrix4f m = pose.last().pose();
        float s = SKY_SIZE, drift = time * SKY_DRIFT % 1;
        int color = 0xFFFFFFFF;
        // (679 x 408: the parallax blended into itself at its edges, so it goes on every way without a seam.)
        float v1 = 679 / 408F;
        // Each side: its corners, going round.
        float[][][] sides = {
                {{-s, -s, -s}, {s, -s, -s}, {s, s, -s}, {-s, s, -s}},
                {{s, -s, s}, {-s, -s, s}, {-s, s, s}, {s, s, s}},
                {{-s, -s, s}, {-s, -s, -s}, {-s, s, -s}, {-s, s, s}},
                {{s, -s, -s}, {s, -s, s}, {s, s, s}, {s, s, -s}},
                {{-s, s, -s}, {s, s, -s}, {s, s, s}, {-s, s, s}},
                {{-s, -s, s}, {s, -s, s}, {s, -s, -s}, {-s, -s, -s}}};
        int n = SKY_REPEAT;
        for (float[][] c : sides) {
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < n; j++) {
                    float a0 = i / (float) n, a1 = (i + 1) / (float) n, b0 = j / (float) n, b1 = (j + 1) / (float) n;
                    float[] p00 = mix(c, a0, b0), p10 = mix(c, a1, b0), p11 = mix(c, a1, b1), p01 = mix(c, a0, b1);
                    // (The picture once across each tile, going on from tile to tile up the side: no seams; moved along by the
                    // drift, wrapped.)
                    float u0 = drift + i, u1 = drift + i + 1, vb = (n - j) * v1, vt = (n - j - 1) * v1;
                    consumer.addVertex(m, p00[0], p00[1], p00[2]).setUv(u0, vb).setColor(color);
                    consumer.addVertex(m, p10[0], p10[1], p10[2]).setUv(u1, vb).setColor(color);
                    consumer.addVertex(m, p11[0], p11[1], p11[2]).setUv(u1, vt).setColor(color);
                    consumer.addVertex(m, p01[0], p01[1], p01[2]).setUv(u0, vt).setColor(color);
                }
            }
        }
    }

    /** A point on a side: between its corners c0..c3, a along c0-c1, b along c0-c3. */
    private static float[] mix(float[][] c, float a, float b) {
        float[] p = new float[3];
        for (int k = 0; k < 3; k++) {
            float bottom = Mth.lerp(a, c[0][k], c[1][k]), top = Mth.lerp(a, c[3][k], c[2][k]);
            p[k] = Mth.lerp(b, bottom, top);
        }
        return p;
    }

    /** The hands and arms, each where its drift has taken it (wrapped round the camera), facing the camera, turning a little. */
    private static void drawHands(PoseStack pose, MultiBufferSource buffers, Camera camera, float time) {
        Vec3 cam = camera.getPosition();
        Quaternionf facing = camera.rotation();
        for (Hand hand : FLOATING) {
            Vec3 at = hand.base.add(hand.velocity.scale(time));
            double x = wrap(at.x - cam.x, FIELD_W), y = wrap(at.y - cam.y, FIELD_H), z = wrap(at.z - cam.z, FIELD_W);
            double distance = Math.sqrt(x * x + y * y + z * z);
            float alpha = Mth.clamp((float) (distance - NEAREST) / (FULL_FROM - NEAREST), 0, 1);
            if (alpha <= 0.02F) {
                continue;
            }
            pose.pushPose();
            pose.translate(x, y, z);
            pose.mulPose(facing);
            pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(hand.roll + time * hand.spin));
            float half = hand.size / 2, wide = half * ASPECT[hand.picture];
            pose.scale(hand.mirrored ? -wide : wide, half, half);
            VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(HANDS[hand.picture]));
            Matrix4f m = pose.last().pose();
            int shade = Math.round(hand.shade * 255);
            int color = Math.round(alpha * 255) << 24 | shade << 16 | shade << 8 | shade;
            vertex(consumer, pose, m, -1, -1, 0, 1, color);
            vertex(consumer, pose, m, 1, -1, 1, 1, color);
            vertex(consumer, pose, m, 1, 1, 1, 0, color);
            vertex(consumer, pose, m, -1, 1, 0, 0, color);
            pose.popPose();
        }
    }

    /** {@code value} brought into -size/2..size/2. */
    private static double wrap(double value, float size) {
        return value - size * Math.floor(value / size + 0.5);
    }

    private static void vertex(VertexConsumer consumer, PoseStack pose, Matrix4f m, float x, float y, float u, float v, int color) {
        consumer.addVertex(m, x, y, 0).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 0, 1);
    }

    @EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Effects {

        private Effects() {
        }

        @SubscribeEvent
        public static void registerEffects(RegisterDimensionSpecialEffectsEvent event) {
            event.register(RedSpace.LEVEL.location(), new RedSpaceEffects());
        }
    }
}
