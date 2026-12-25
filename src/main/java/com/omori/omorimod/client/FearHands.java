package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.FearHandsPayload;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

/**
 * The black hands at the bottom of the fear of drowning's water holding someone (fear/FearArena, FearHandsPayload): their
 * cords from the bottom up to its feet, a hand round each ankle and a couple more at its legs, pulling it down.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class FearHands {

    /** Swaying as the weed they are (the blocks' frames, tools/FearTiles: WAVE frames, a frame every WAVE_TICKS). */
    private static final ResourceLocation CORD = OmoriSprites.rl("textures/block/fear_cord_wave.png"),
            HAND = OmoriSprites.rl("textures/block/fear_hand_up_wave.png");
    private static final int WAVE = 8, WAVE_TICKS = 3;
    /** Never held longer than this without word (ms): let go. */
    private static final long LONGEST_MS = 15000;
    /** The hands about its feet: their places (x, z off its middle) and how high up its legs they hold (blocks). */
    private static final float[][] HANDS = {{-0.22F, 0.05F, 0}, {0.22F, -0.05F, 0}, {0.05F, 0.3F, 0.35F}, {-0.1F, -0.3F, 0.6F}};

    /** Who is held: the bottom's y, since when. */
    private record Holding(int bottom, long since) {
    }

    private static final Map<Integer, Holding> HELD = new HashMap<>();
    /** Who a black hand holds now and then (FearGrabPayload): where its cord comes from, since when. */
    private record Grabbed(Vec3 from, long since) {
    }

    private static final Map<Integer, Grabbed> GRABBED = new HashMap<>();
    /** Those it lets go of, drawing back: what it came out of, where it had them, since when. */
    private record Released(Vec3 from, Vec3 had, long since) {
    }

    private static final Map<Integer, Released> RELEASED = new HashMap<>();
    /** The hand's rush at them (ms); then, shut on them, the keys (ms from its coming). */
    public static final long REACH_MS = 300, KEYS_MS = 450;
    /** The keys to get free of the hand holding this player now (for when it comes back to them: the pause menu...). */
    private static String myKeys = "";

    static {
        FearHandsPayload.clientHandler = payload -> {
            if (payload.holding()) {
                HELD.put(payload.entityId(), new Holding(payload.bottom(), Util.getMillis()));
            } else {
                HELD.remove(payload.entityId());
            }
        };
        com.omori.omorimod.network.FearGrabPayload.clientHandler = payload -> {
            Minecraft mc = Minecraft.getInstance();
            boolean mine = mc.player != null && mc.player.getId() == payload.entityId();
            if (payload.holding()) {
                GRABBED.put(payload.entityId(), new Grabbed(new Vec3(payload.x(), payload.y(), payload.z()), Util.getMillis()));
                RELEASED.remove(payload.entityId());
                if (mine) {
                    // (The keys once it has hold: onClientTick.)
                    myKeys = payload.keys();
                }
            } else {
                release(payload.entityId());
                if (mine) {
                    myKeys = "";
                    if (mc.screen instanceof FearStruggleScreen) {
                        mc.setScreen(null);
                    }
                }
            }
        };
    }


    /** For tests: whether a black hand holds {@code entity} now (one of those that come now and then). */
    public static boolean grabbed(Entity entity) {
        return GRABBED.containsKey(entity.getId());
    }

    /** Free of it (FearStruggleScreen, before the server says so). */
    static void letGo(Entity entity) {
        release(entity.getId());
        myKeys = "";
    }

    private static void release(int id) {
        Grabbed had = GRABBED.remove(id);
        Minecraft mc = Minecraft.getInstance();
        Entity entity = mc.level == null ? null : mc.level.getEntity(id);
        if (had != null && entity != null) {
            RELEASED.put(id, new Released(had.from, entity.position().add(0, 0.2, 0), Util.getMillis()));
        }
    }

    /** The hand on this player, or drawing back from it (null: none). */
    @javax.annotation.Nullable
    static GrabView.Hand mine() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !com.omori.omorimod.fear.FearArena.isIn(mc.level)) {
            return null;
        }
        long now = Util.getMillis();
        Grabbed grabbed = GRABBED.get(mc.player.getId());
        if (grabbed != null) {
            return GrabView.hand(grabbed.from, now - grabbed.since, REACH_MS, -1);
        }
        Released released = RELEASED.get(mc.player.getId());
        return released != null && now - released.since < GrabView.RELEASE_MS
                ? GrabView.hand(released.from, REACH_MS, REACH_MS, now - released.since) : null;
    }

    /** Still held and no screen (back from the pause menu, the chat...): the keys again, from the start. */
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.screen == null && !myKeys.isEmpty() && GRABBED.containsKey(mc.player.getId())
                && Util.getMillis() - GRABBED.get(mc.player.getId()).since >= KEYS_MS) {
            mc.setScreen(new FearStruggleScreen(myKeys));
        }
    }

    private FearHands() {
    }

    /** (Loads the class, so the payload's handler is set.) */
    public static void init0() {
    }

    /** For tests: whether the hands hold {@code entity} now. */
    public static boolean holds(Entity entity) {
        return HELD.containsKey(entity.getId());
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || HELD.isEmpty() && GRABBED.isEmpty() && RELEASED.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !com.omori.omorimod.fear.FearArena.isIn(mc.level)) {
            HELD.clear();
            GRABBED.clear();
            RELEASED.clear();
            return;
        }
        drawGrabbed(event, mc);
        long now = Util.getMillis();
        HELD.entrySet().removeIf(e -> now - e.getValue().since() > LONGEST_MS || mc.level.getEntity(e.getKey()) == null);
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        int frame = (int) ((mc.level.getGameTime() + partial) / WAVE_TICKS) % WAVE;
        for (Map.Entry<Integer, Holding> each : HELD.entrySet()) {
            Entity held = mc.level.getEntity(each.getKey());
            Vec3 feet = held.getPosition(partial);
            float sway = (float) Math.sin((now - each.getValue().since()) / 160.0) * 0.06F;
            for (int i = 0; i < HANDS.length; i++) {
                float[] h = HANDS[i];
                double x = feet.x + h[0] + (i % 2 == 0 ? sway : -sway), z = feet.z + h[1], top = feet.y + h[2];
                int bottom = each.getValue().bottom();
                pose.pushPose();
                pose.translate(x - cam.x, -cam.y, z - cam.z);
                // The cord, from the bottom up to the hand, a block at a time as the blocks' are (so it sways as they do);
                // the hand round the leg.
                VertexConsumer cord = buffers.getBuffer(RenderType.entityCutoutNoCull(CORD));
                for (double y = bottom; y < top - 0.35; y++) {
                    double end = Math.min(y + 1, top - 0.35);
                    cross(cord, pose, (float) y, (float) end, 0.5F, frame, (float) (end - y));
                }
                cross(buffers.getBuffer(RenderType.entityCutoutNoCull(HAND)), pose, (float) (top - 0.55), (float) (top + 0.45), 0.5F, frame, 1);
                pose.popPose();
            }
        }
        buffers.endBatch(RenderType.entityCutoutNoCull(CORD));
        buffers.endBatch(RenderType.entityCutoutNoCull(HAND));
    }

    /**
     * The black hands that hold someone now and then: a cord from where it pulls it to (the floor, a rock in the wall) up
     * to its ankle, swaying as the weed does, the hand round it.
     */
    private static void drawGrabbed(RenderLevelStageEvent event, Minecraft mc) {
        if (GRABBED.isEmpty() && RELEASED.isEmpty()) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        int frame = (int) ((mc.level.getGameTime() + partial) / WAVE_TICKS) % WAVE;
        Matrix4f m = pose.last().pose();
        long now = Util.getMillis();
        for (Map.Entry<Integer, Grabbed> each : GRABBED.entrySet()) {
            Entity held = mc.level.getEntity(each.getKey());
            if (held == null) {
                continue;
            }
            // Rushing out at them, faster and faster and larger than it holds; then about their ankle.
            float k = Mth.clamp((now - each.getValue().since) / (float) REACH_MS, 0, 1), rush = k * k * k;
            Vec3 from = each.getValue().from, ankle = held.getPosition(partial).add(0, 0.2, 0);
            Vec3 to = from.add(ankle.subtract(from).scale(rush));
            one(buffers, pose, m, cam, from, to, frame, k < 1 ? 1.7F : Mth.lerp(Mth.clamp((now - each.getValue().since - REACH_MS) / 150F, 0, 1), 1.7F, 1), 0.15);
        }
        RELEASED.values().removeIf(r -> now - r.since > GrabView.RELEASE_MS);
        for (Released each : RELEASED.values()) {
            // Let go: it springs open and back into what it came out of.
            float r = (now - each.since) / GrabView.RELEASE_MS;
            Vec3 to = each.had.add(each.from.subtract(each.had).scale(r * r));
            one(buffers, pose, m, cam, each.from, to, frame, 1 + 0.5F * Mth.sin(Mth.PI * r), 0.15);
        }
        drawn(buffers);
    }

    /** One of them from {@code from} (what it comes out of) to {@code to} (what it holds), so big, drawn now (client/WorldFearClient). */
    static void reaching(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 cam, Vec3 from, Vec3 to, float size, float partial) {
        one(buffers, pose, pose.last().pose(), cam, from, to, (int) ((Minecraft.getInstance().level.getGameTime() + partial) / WAVE_TICKS) % WAVE, size, 0.4);
        drawn(buffers);
    }

    private static void one(MultiBufferSource.BufferSource buffers, PoseStack pose, Matrix4f m, Vec3 cam, Vec3 from, Vec3 ankle, int frame,
                            float size, double past) {
        Vec3 way = ankle.subtract(from);
        double length = way.length();
        if (length < 0.05) {
            // (Pulled all the way: the hand holds it where it is.)
            way = new Vec3(0, 1, 0);
            length = 1;
            from = ankle.subtract(way);
        }
        Vec3 along = way.scale(1 / length), wrist = ankle.subtract(along.scale((1 - past) * size));
        double cord = Math.max(0, length - (1 - past) * size);
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(CORD));
        for (double d = 0; d < cord; d += size) {
            double end = Math.min(d + size, cord);
            ribbon(out, pose, m, from.add(along.scale(d)).subtract(cam), from.add(along.scale(end)).subtract(cam), 0.5F * size, frame, (float) (end - d) / size);
        }
        ribbon(buffers.getBuffer(RenderType.entityCutoutNoCull(HAND)), pose, m, wrist.subtract(cam), ankle.add(along.scale(past * size)).subtract(cam), 0.5F * size,
                frame, 1);
    }

    /**
     * One of them standing at the pose's middle, from {@code bottom} up to {@code top} (blocks), swaying as they do at
     * {@code time} (ticks): its cord a block at a time, its hand (BasilStageClient: out of the OLD SHOE's cave's water).
     */
    static void standing(MultiBufferSource.BufferSource buffers, PoseStack pose, float bottom, float top, float time) {
        int frame = (int) (time / WAVE_TICKS) % WAVE;
        VertexConsumer cord = buffers.getBuffer(RenderType.entityCutoutNoCull(CORD));
        // (From the hand down, the last bit of it under the water: no gap as it goes up and down.)
        for (float y = top - 1; y > bottom; y--) {
            float foot = Math.max(bottom, y - 1);
            cross(cord, pose, foot, y, 0.5F, frame, y - foot);
        }
        cross(buffers.getBuffer(RenderType.entityCutoutNoCull(HAND)), pose, top - 1, top, 0.5F, frame, 1);
    }

    /** What standing drew, drawn now. */
    static void drawn(MultiBufferSource.BufferSource buffers) {
        buffers.endBatch(RenderType.entityCutoutNoCull(CORD));
        buffers.endBatch(RenderType.entityCutoutNoCull(HAND));
    }

    /**
     * A strip from {@code a} (its texture's foot) to {@code b} (camera-relative), {@code half} wide each way, turned to the
     * camera: frame {@code frame} of its texture, the lowest {@code shown} of it.
     */
    private static void ribbon(VertexConsumer out, PoseStack pose, Matrix4f m, Vec3 a, Vec3 b, float half, int frame, float shown) {
        ribbon(out, pose, m, a, b, half, (frame + 1 - shown) / WAVE, (frame + 1F) / WAVE);
    }

    /** ...from {@code v1} of its texture (at {@code a}) to {@code v0} (at {@code b}). */
    static void ribbon(VertexConsumer out, PoseStack pose, Matrix4f m, Vec3 a, Vec3 b, float half, float v0, float v1) {
        Vec3 side = b.subtract(a).cross(a.add(b).scale(0.5));
        if (side.lengthSqr() < 1e-8) {
            side = new Vec3(1, 0, 0);
        }
        side = side.normalize().scale(half);
        vertex(out, pose, m, (float) (b.x - side.x), (float) (b.y - side.y), (float) (b.z - side.z), 0, v0);
        vertex(out, pose, m, (float) (a.x - side.x), (float) (a.y - side.y), (float) (a.z - side.z), 0, v1);
        vertex(out, pose, m, (float) (a.x + side.x), (float) (a.y + side.y), (float) (a.z + side.z), 1, v1);
        vertex(out, pose, m, (float) (b.x + side.x), (float) (b.y + side.y), (float) (b.z + side.z), 1, v0);
    }

    /**
     * Two crossed upright quads (as the blocks' cross models) from {@code y0} to {@code y1}, {@code half} wide each way:
     * frame {@code frame} of its texture, the lowest {@code shown} of it (of a block).
     */
    private static void cross(VertexConsumer out, PoseStack pose, float y0, float y1, float half, int frame, float shown) {
        Matrix4f m = pose.last().pose();
        float v0 = (frame + 1 - shown) / WAVE, v1 = (frame + 1F) / WAVE;
        float d = half * Mth.SQRT_OF_TWO / 2;
        quad(out, pose, m, -d, -d, d, d, y0, y1, v0, v1);
        quad(out, pose, m, -d, d, d, -d, y0, y1, v0, v1);
    }

    private static void quad(VertexConsumer out, PoseStack pose, Matrix4f m, float x0, float z0, float x1, float z1, float y0, float y1, float v0, float v1) {
        vertex(out, pose, m, x0, y1, z0, 0, v0);
        vertex(out, pose, m, x0, y0, z0, 0, v1);
        vertex(out, pose, m, x1, y0, z1, 1, v1);
        vertex(out, pose, m, x1, y1, z1, 1, v0);
    }

    static void vertex(VertexConsumer out, PoseStack pose, Matrix4f m, float x, float y, float z, float u, float v) {
        out.addVertex(m, x, y, z).setColor(0xFFFFFFFF).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose.last(), 0, 1, 0);
    }
}
