package com.omori.omorimod.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.mojang.logging.LogUtils;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import org.joml.Matrix4f;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.Map;

/**
 * Emotion auras: pixel flames rising behind every living entity that feels something (not NEUTRAL), coloured with
 * the dithered background of its emotion in emotions.png. Stronger emotions burn taller, more opaque and faster.
 * <p>
 * The flames are a looping animation generated once per emotion: a flame mask (value noise rising around an
 * entity-shaped outline and up above its head, dithered at its edges like OMORI's backgrounds) where every visible
 * pixel takes the colour of the emotion's background at the same place. The mask is drawn on an upright billboard
 * just behind the entity (it turns to face the camera only horizontally), so the entity hides its middle and the
 * flames show around it.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class EmotionAuras {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ResourceLocation EMOTIONS = OmoriSprites.rl("textures/emotions.png");
    private static final int BACKGROUND_SIZE = 100;

    /** One flame frame, in aura pixels, and how many frames make the loop. */
    private static final int W = 24, H = 40, FRAMES = 16;
    /** Value-noise cells: across the width, up the height, and the vertical period the loop rises through. */
    private static final float CELLS_X = 3, CELLS_Y = 2;
    private static final int PERIOD_Y = 4;

    /** Aura size around the entity's box (blocks): 1.6 x 2.8 for a player or a zombie. */
    private static final float MARGIN_SIDES = 1.0F, HEIGHT_SCALE = 1.3F, MARGIN_TOP = 0.3F;
    /** That box inside a player-sized aura, in mask coordinates (u: -1..1 across, v: 0..1 up). */
    private static final float BODY_HALF_WIDTH = 0.6F / 1.6F, BODY_BOTTOM = 0.1F / 2.835F, BODY_TOP = 2.05F / 2.835F;
    /** Aura height / width for a player, to measure distances in the same units both ways. */
    private static final float HEIGHT_TO_WIDTH = 2.835F / 1.6F;

    /** Auras are not drawn farther than this (blocks). */
    private static final double RANGE = 48;
    /** Per tier (1-3): frame time, size and opacity. */
    private static final long[] FRAME_MS = {90, 70, 50};
    private static final float[] SIZE = {1.0F, 1.15F, 1.3F};
    private static final float[] ALPHA = {0.7F, 0.82F, 0.95F};

    /** A SAD OMORI's aura in its MEMENTO MORI, all its words typed: this much wider and taller than its emotion's own. */
    public static final float GLOOM_WIDER = 0.45F, GLOOM_TALLER = 0.55F;
    /** For tests: how wide and how tall the last aura drawn with any gloom in it was (blocks), and how much gloom. */
    private static float[] gloomDrawn;

    private static final Map<Emotion, ResourceLocation> TEXTURES = new EnumMap<>(Emotion.class);
    private static boolean built, failed;

    private EmotionAuras() {
    }

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity entity = event.getEntity();
        Emotion emotion = EmotionUtil.get(entity);
        // (An ANGRY OMORI's wrath, in its TERMINATE: its aura bigger, redder and quicker the more of it; client/AngryClient.)
        float fury = AngryClient.fury(entity, event.getPartialTick());
        // (A SAD OMORI's gloom, in its MEMENTO MORI: its aura bigger with each of its words typed, at its biggest once it is up;
        // client/MementoClient.)
        float gloom = MementoClient.aura(entity, event.getPartialTick());
        // (Nor drawn with its figure on a screen, turned to the level's camera as it is: BasilHoleScenes.)
        if (emotion == Emotion.NEUTRAL && fury <= 0.01F || BasilHoleScenes.drawing() || !visible(entity) || !ensureTextures()) {
            return;
        }
        if (emotion == Emotion.NEUTRAL) {
            emotion = Emotion.ANGRY;
        }
        // (ABBI and her TENTACLES: OMORI's own pictures of them have each emotion's outline already.)
        if (entity instanceof com.omori.omorimod.abyss.AbbiEntity || entity instanceof com.omori.omorimod.abyss.AbbiTentacle) {
            return;
        }
        ResourceLocation texture = TEXTURES.get(emotion);
        int tier = Mth.clamp(emotion.tier(), 1, 3) - 1;
        long frameMs = Math.max(22, (long) (FRAME_MS[tier] / (1 + 1.3F * fury)));
        int frame = (int) ((Util.getMillis() + entity.getId() * 37L) / frameMs % FRAMES);

        float width = (entity.getBbWidth() + MARGIN_SIDES) * SIZE[tier] * (1 + 0.32F * fury) * (1 + GLOOM_WIDER * gloom);
        float height = (entity.getBbHeight() * HEIGHT_SCALE + MARGIN_TOP) * SIZE[tier] * (1 + 0.42F * fury) * (1 + GLOOM_TALLER * gloom);
        if (gloom > 0.01F) {
            gloomDrawn = new float[]{width, height, gloom};
        }
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        // (Where its model is, if that is not where it stands: on whom its MEMENTO MORI ends.)
        Vec3 moved = MementoClient.moved(entity);
        // Flames start a little below the feet.
        pose.translate(moved.x, -0.1, moved.z);
        // Turns only around the vertical axis to face the camera, never tilting: seen from above, the fire stays
        // upright around the entity instead of lying flat under it like a shadow.
        Vec3 toCamera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()
                .subtract(entity.getPosition(event.getPartialTick()).add(moved));
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(toCamera.x, toCamera.z)));
        // Just behind the entity (+z faces the camera), so its body hides the middle of the fire.
        pose.translate(0, 0, -entity.getBbWidth() * 0.6F);
        Matrix4f matrix = pose.last().pose();
        float x0 = -width / 2, x1 = width / 2, y0 = 0, y1 = height;
        float v0 = (float) frame / FRAMES, v1 = (float) (frame + 1) / FRAMES;
        // (Redder with its wrath: what is not red in it, less and less.)
        int fade = Math.round(255 * (1 - 0.5F * fury));
        int color = (Math.round(Mth.lerp(Math.max(fury, gloom), ALPHA[tier], 1) * 255) << 24) | 0xFF0000 | fade << 8 | fade;
        int light = SpriteSink.FULL_BRIGHT;
        if (fury > 0.03F && TEXTURES.get(Emotion.FURIOUS) != null) {
            // ...and behind it another, FURIOUS's own, all red, taller and wider still: what towers over it.
            VertexConsumer behind = event.getMultiBufferSource().getBuffer(RenderType.text(TEXTURES.get(Emotion.FURIOUS)));
            float bw = width * (1.15F + 0.2F * fury) / 2, bh = height * (1.08F + 0.2F * fury);
            int other = (int) ((frame + 5) % FRAMES), red = (Math.round(Mth.clamp(0.25F + 0.7F * fury, 0, 1) * 255) << 24) | 0xFF2A22;
            float bv0 = (float) other / FRAMES, bv1 = (float) (other + 1) / FRAMES;
            behind.addVertex(matrix, -bw, bh, -0.02F).setColor(red).setUv(0, bv0).setLight(light);
            behind.addVertex(matrix, -bw, 0, -0.02F).setColor(red).setUv(0, bv1).setLight(light);
            behind.addVertex(matrix, bw, 0, -0.02F).setColor(red).setUv(1, bv1).setLight(light);
            behind.addVertex(matrix, bw, bh, -0.02F).setColor(red).setUv(1, bv0).setLight(light);
        }
        // (Its own, asked for only now: a buffer asked for after it would end it.) Texture row 0 is the top of the flames.
        VertexConsumer consumer = event.getMultiBufferSource().getBuffer(RenderType.text(texture));
        consumer.addVertex(matrix, x0, y1, 0).setColor(color).setUv(0, v0).setLight(light);
        consumer.addVertex(matrix, x0, y0, 0).setColor(color).setUv(0, v1).setLight(light);
        consumer.addVertex(matrix, x1, y0, 0).setColor(color).setUv(1, v1).setLight(light);
        consumer.addVertex(matrix, x1, y1, 0).setColor(color).setUv(1, v0).setLight(light);
        pose.popPose();
    }

    /** For tests: {how wide, how tall, with how much gloom} the last aura drawn with any gloom in it was, or null. */
    public static float[] gloomDrawnForTests() {
        return gloomDrawn == null ? null : gloomDrawn.clone();
    }

    private static boolean visible(LivingEntity entity) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || entity.isSpectator() || entity.isInvisibleTo(mc.player)
                || entity.distanceToSqr(mc.player) > RANGE * RANGE) {
            return false;
        }
        // Your own aura would cover the whole screen in first person.
        return entity != mc.getCameraEntity() || !CameraFix.firstPerson();
    }

    private static boolean ensureTextures() {
        if (!built && !failed) {
            try {
                build();
                built = true;
            } catch (IOException | RuntimeException e) {
                failed = true;
                LOGGER.error("Could not build the emotion aura textures", e);
            }
        }
        return built;
    }

    private static void build() throws IOException {
        NativeImage backgrounds;
        try (InputStream stream = Minecraft.getInstance().getResourceManager().open(EMOTIONS)) {
            backgrounds = NativeImage.read(stream);
        }
        try {
            float[][][] masks = new float[FRAMES][][];
            for (int frame = 0; frame < FRAMES; frame++) {
                masks[frame] = flameMask(frame);
            }
            for (Emotion emotion : Emotion.values()) {
                if (emotion == Emotion.NEUTRAL) {
                    continue;
                }
                int[] uv = EmotionPortraitLayer.backgroundUV(emotion);
                NativeImage image = new NativeImage(W, H * FRAMES, true);
                for (int frame = 0; frame < FRAMES; frame++) {
                    for (int y = 0; y < H; y++) {
                        for (int x = 0; x < W; x++) {
                            int pixel = 0;
                            if (lit(masks[frame][y][x], x, y)) {
                                // Same place in the emotion's background: keeps its gradient and dithering.
                                int u = uv[0] + x * BACKGROUND_SIZE / W, v = uv[1] + y * BACKGROUND_SIZE / H;
                                pixel = backgrounds.getPixelRGBA(u, v) | 0xFF000000;
                            }
                            image.setPixelRGBA(x, frame * H + y, pixel);
                        }
                    }
                }
                ResourceLocation id = OmoriSprites.rl("emotion_aura/" + emotion.id());
                Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image));
                TEXTURES.put(emotion, id);
            }
        } finally {
            backgrounds.close();
        }
    }

    /** OMORI-style ordered dithering at the flame edges: solid core, then 50% and 25% checker patterns. */
    private static boolean lit(float intensity, int x, int y) {
        if (intensity > 0.5F) {
            return true;
        }
        if (intensity > 0.38F) {
            return (x + y) % 2 == 0;
        }
        return intensity > 0.28F && x % 2 == 0 && y % 2 == 0;
    }

    /**
     * Flame intensity per pixel (row 0 = top) of one frame. The flames hug a body-sized box in the middle (where an
     * entity of usual proportions stands, see the aura size) and rise above it in tongues of noise; the noise
     * rises one period over the whole loop.
     */
    private static float[][] flameMask(int frame) {
        float[][] mask = new float[H][W];
        float rise = (float) frame / FRAMES * PERIOD_Y;
        float vToU = HEIGHT_TO_WIDTH * 2; // u spans 2 units across the width
        for (int y = 0; y < H; y++) {
            float v = 1 - (y + 0.5F) / H; // 0 at the bottom, 1 at the top
            for (int x = 0; x < W; x++) {
                float u = (x + 0.5F) / W * 2 - 1; // -1..1 across
                // Distance to the body box, stretched upwards so the fire is taller above the head than at the sides.
                float dx = Math.max(0, Math.abs(u) - BODY_HALF_WIDTH);
                float dyUp = Math.max(0, v - BODY_TOP) * vToU * 0.32F;
                float dyDown = Math.max(0, BODY_BOTTOM - v) * vToU * 3;
                float distance = (float) Math.sqrt(dx * dx + dyUp * dyUp + dyDown * dyDown);
                // Noise coordinates move down as time passes, so the tongues rise.
                float ny = v * CELLS_Y * 2 - rise;
                float noise = 0.55F * noise((u + 1) * CELLS_X * 1.5F, ny, PERIOD_Y, 0)
                        + 0.45F * noise((u + 1) * CELLS_X * 3, ny * 2, PERIOD_Y * 2, 1);
                mask[y][x] = 1 - distance / (0.08F + 0.75F * noise * noise + 0.1F * v) - v * 0.05F
                        - Math.max(0, v - 0.9F) * 4; // tips fade before the top edge
            }
        }
        return mask;
    }

    /** Smooth value noise in 0..1, periodic in y with {@code periodY} cells. */
    private static float noise(float x, float y, int periodY, int seed) {
        int x0 = Mth.floor(x), y0 = Mth.floor(y);
        float fx = smooth(x - x0), fy = smooth(y - y0);
        float a = hash(x0, y0, periodY, seed), b = hash(x0 + 1, y0, periodY, seed);
        float c = hash(x0, y0 + 1, periodY, seed), d = hash(x0 + 1, y0 + 1, periodY, seed);
        return Mth.lerp(fy, Mth.lerp(fx, a, b), Mth.lerp(fx, c, d));
    }

    private static float hash(int x, int y, int periodY, int seed) {
        int h = x * 374761393 + Math.floorMod(y, periodY) * 668265263 + seed * 1442695041;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xFFFF) / 65535F;
    }

    private static float smooth(float t) {
        return t * t * (3 - 2 * t);
    }
}
