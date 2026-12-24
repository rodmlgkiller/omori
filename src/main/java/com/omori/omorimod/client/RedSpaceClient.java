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
 * drifting; realistic red hands (img/animations/o_real_red_hands) and red arms (cut out of !red_space by
 * tools/redspace/Arms.java) floating far off, big and small, each its own way, always the right way up, swaying a
 * little; behind each OMORI, those arms as they are in OMORI's picture of the place, reaching in round it from every
 * side, turned to whoever looks, itself in third person too (the user, 2026-12-24); bs_listening.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class RedSpaceClient {

    private static final ResourceLocation SKY = OmoriSprites.rl("textures/redspace/sky.png");
    /** The sky's hands, then its arms: their pictures and their width over their height. (One arm each: two close together are only round OMORI.) */
    private static final ResourceLocation[] HANDS = {OmoriSprites.rl("textures/redspace/hand_left.png"),
            OmoriSprites.rl("textures/redspace/hand_right.png"), OmoriSprites.rl("textures/redspace/arm_reach.png"),
            OmoriSprites.rl("textures/redspace/arm_palm.png"), OmoriSprites.rl("textures/redspace/arm_over.png")};
    private static final float[] ASPECT = {1, 1, 399 / 304F, 418 / 285F, 465 / 186F};
    private static final int HAND_PICTURES = 2;
    /**
     * The arms round an OMORI, as OMORI's picture has them (!red_space, where tools/redspace/Arms.java says each one is),
     * from the furthest back: their picture, where it is in OMORI's, its size, its shoulder (they sway from there), how far
     * into a sway they are.
     */
    private record Round(ResourceLocation picture, int x, int y, int w, int h, int shoulderX, int shoulderY, float sway) {

        private static Round of(String picture, int x, int y, int w, int h, int shoulderX, int shoulderY, float sway) {
            return new Round(OmoriSprites.rl("textures/redspace/" + picture + ".png"), x, y, w, h, shoulderX, shoulderY, sway);
        }
    }

    private static final Round[] ROUND = {
            Round.of("arm_reach", 27, 214, 399, 304, 150, 240, 0.1F), Round.of("arm_reach_right", 508, 200, 360, 320, 745, 240, 0.6F),
            Round.of("arms_two", 33, 487, 579, 186, 50, 540, 0.35F),
            // (The two that touch, as one.)
            Round.of("arm_low", 379, 687, 393, 287, 745, 660, 0.8F), Round.of("arm_reach_right", 508, 612, 360, 320, 745, 660, 0.8F),
            Round.of("arm_palm", 306, 552, 418, 285, 670, 560, 0), Round.of("arm_reach", 27, 626, 399, 304, 150, 650, 0.45F)};
    /** Where OMORI's middle is in that picture; its pixels in a block; how far behind it they are, one before another (blocks). */
    private static final float ROUND_X = 465, ROUND_Y = 673, ROUND_PX = 54, ROUND_BEHIND = 1.4F, ROUND_STEP = 0.02F;
    /** How far they sway (degrees). */
    private static final float ROUND_SWAY = 1.6F;
    /** How far a hand or an arm is turned at most, how far it sways (degrees), how long a sway is (ticks). */
    private static final float ROLL = 10, SWAY = 4, SWAY_TIME = 260;
    public static final Music MUSIC = new Music(ModSounds.RED_SPACE_MUSIC, 0, 0, true);

    /** The sky: a box this far round the camera, its picture this many times along each side, drifting this fast. */
    private static final float SKY_SIZE = 60, SKY_DRIFT = 0.0004F;
    private static final int SKY_REPEAT = 2;
    /** The hands and arms: how many of each, the space they fill round the camera (they wrap round it), how near they may come. */
    private static final int HAND_COUNT = 36, ARM_COUNT = 24;
    private static final float FIELD_W = 260, FIELD_H = 160, NEAREST = 26, FULL_FROM = 40;

    /** A hand or an arm: size is its height (blocks). */
    private record Hand(Vec3 base, Vec3 velocity, float size, int picture, boolean mirrored, float roll, float sway, float shade) {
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
            FLOATING[i] = new Hand(base, dir.scale(speed), size, picture, random.nextBoolean(), (random.nextFloat() * 2 - 1) * ROLL,
                    random.nextFloat(), 0.55F + random.nextFloat() * 0.45F);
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
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) {
            // (Before the players: the arms round one never hide another. Here neither the camera's turn nor the lights are on
            // yet; the game puts its own on next.)
            if (mc.level.effects().constantAmbientLight()) {
                com.mojang.blaze3d.platform.Lighting.setupNetherLevel();
            } else {
                com.mojang.blaze3d.platform.Lighting.setupLevel();
            }
            PoseStack pose = new PoseStack();
            pose.mulPose(event.getModelViewMatrix());
            drawHands(pose, buffers, event.getCamera(), time);
            for (ResourceLocation hand : HANDS) {
                buffers.endBatch(RenderType.entityTranslucent(hand));
            }
            drawRound(pose, buffers, event.getCamera(), partial, time);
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
            pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(hand.roll + SWAY * Mth.sin((time / SWAY_TIME + hand.sway) * Mth.TWO_PI)));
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

    /**
     * Behind each OMORI, on the far side of it from whoever looks, the arms round it as in OMORI's picture, it in the middle:
     * turned to who looks, from above or below too. The furthest OMORI's first.
     */
    private static void drawRound(PoseStack pose, MultiBufferSource.BufferSource buffers, Camera camera, float partial, float time) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 cam = camera.getPosition();
        roundForTests = 0;
        java.util.List<net.minecraft.client.player.AbstractClientPlayer> players = new java.util.ArrayList<>(mc.level.players());
        players.removeIf(player -> !com.omori.omorimod.juice.JuiceUtil.isOmori(player) || player.isSpectator() || player.isInvisible() || !player.isAlive()
                || player == camera.getEntity() && !camera.isDetached());
        players.sort(java.util.Comparator.comparingDouble(player -> -player.distanceToSqr(cam)));
        for (net.minecraft.client.player.AbstractClientPlayer player : players) {
            Vec3 at = player.getPosition(partial).add(0, player.getBbHeight() / 2, 0).subtract(cam);
            double flat = Math.sqrt(at.x * at.x + at.z * at.z);
            // (Straight above or below it: as the camera is turned.)
            float yaw = flat < 0.05 ? camera.getYRot() : (float) Math.toDegrees(Math.atan2(-at.x, at.z));
            float pitch = (float) -Math.toDegrees(Math.atan2(at.y, flat));
            float block = player.getBbHeight() / 1.8F / ROUND_PX;
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            // (Now +z is away from who looks, +x to their left.)
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-yaw));
            pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(pitch));
            pose.translate(0, 0, ROUND_BEHIND);
            pose.scale(-block, -block, 1);
            pose.translate(-ROUND_X, -ROUND_Y, 0);
            for (int i = 0; i < ROUND.length; i++) {
                Round arm = ROUND[i];
                pose.pushPose();
                pose.translate(arm.shoulderX, arm.shoulderY, ROUND_STEP * (ROUND.length - i));
                pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(ROUND_SWAY * Mth.sin((time / SWAY_TIME + arm.sway) * Mth.TWO_PI)));
                pose.translate(-arm.shoulderX, -arm.shoulderY, 0);
                // (Leaving no depth: another OMORI further off, behind them, is seen all the same.)
                RenderType type = RenderType.entityTranslucentEmissive(arm.picture);
                VertexConsumer consumer = buffers.getBuffer(type);
                Matrix4f m = pose.last().pose();
                vertex(consumer, pose, m, arm.x, arm.y + arm.h, 0, 1, -1);
                vertex(consumer, pose, m, arm.x + arm.w, arm.y + arm.h, 1, 1, -1);
                vertex(consumer, pose, m, arm.x + arm.w, arm.y, 1, 0, -1);
                vertex(consumer, pose, m, arm.x, arm.y, 0, 0, -1);
                // (Each over the one behind it.)
                buffers.endBatch(type);
                pose.popPose();
            }
            pose.popPose();
            roundForTests++;
        }
    }

    /** How many OMORI had them round it in the last frame. */
    public static int roundForTests;

    /** {@code value} brought into -size/2..size/2. */
    private static double wrap(double value, float size) {
        return value - size * Math.floor(value / size + 0.5);
    }

    private static void vertex(VertexConsumer consumer, PoseStack pose, Matrix4f m, float x, float y, float u, float v, int color) {
        consumer.addVertex(m, x, y, 0).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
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
