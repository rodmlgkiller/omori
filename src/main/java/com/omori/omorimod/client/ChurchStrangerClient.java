package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.headspace.ChurchStranger;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.headspace.StrangerPlayer;
import com.omori.omorimod.popup.Popup;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * STRANGER's scene in the CHURCH OF SOMETHING as it is seen (headspace/ChurchStranger, ChurchScenes): STRANGER, OMORI's
 * $basil_shadow at 70 %, at the door and walking up to OMORI, through it and on up to BASIL; OMORI's knife's slash going
 * through him and its MISS; BASIL, come up out of his SOMETHING, as a figure of his own standing out of the wall, shaking
 * till he comes off and falls; the eyes drawn in on the far door. And the RECITAL STAGE's noise, while OMORI is on it.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class ChurchStrangerClient {

    private static final ResourceLocation BODY = OmoriSprites.rl("textures/blackspace/characters/bs_basil_body.png");
    /** Its two poses (tools/stranger/BasilBody): each 25 x 30, its left 13 px left of the frame's middle, its foot 78 px up. */
    private static final int BODY_W = 25, BODY_H = 30, BODY_LEFT = -13, BODY_FOOT = 78;
    /** BASIL fallen: the user's own picture of him (tools/stranger/FallenArt), one frame. */
    private static final ResourceLocation STANDING = OmoriSprites.rl("textures/blackspace/characters/bs_basil_fallen.png");
    private static final int STANDING_SIZE = 32;
    private static final ResourceLocation SLASH = OmoriSprites.rl("textures/effect/slash.png");
    /** textures/effect/slash.png: 4 frames of 174 x 294 (SlashEffects shows them 80 ms each; here, seen bigger and slower). */
    private static final int SLASH_FRAMES = 4;
    private static final long SLASH_MS = 110, MISS_MS = 1300, POSE_MS = 460;
    /** How fast BASIL falls (blocks a second squared), how far from the wall he lands, how long he squashes landing (ms). */
    private static final double GRAVITY = 22, OFF_WALL = 1.0;
    /**
     * STRANGER's pace (blocks a second): up the nave, up the stairs, on through OMORI, and up to BASIL. A slow walk (the
     * user, 2026-12-27: "la haga mas despacio pero se mueva la misma distancia"); his steps turn with the way walked, so
     * they are as slow.
     */
    private static final double PACE_NAVE = 3.6, PACE_STAIRS = 2.5, PACE_THROUGH = 2.0, PACE_UP = 2.7;
    private static final long SQUASH_MS = 260;

    private static boolean active;

    // STRANGER (the ghost).
    private record Leg(Vec3 from, Vec3 to, long start, long ms, boolean floor) {
    }

    private static final List<Leg> legs = new ArrayList<>();
    @Nullable
    private static Vec3 standing;
    private static float standingYaw;
    private static long appearAt = -1, appearMs = 1, fadeAt = -1, fadeMs = 1, slashAt = -1, missAt = -1;

    // BASIL, out of his SOMETHING.
    private static boolean body;
    private static long bodyAt = -1, shakeAt = -1, fallAt = -1, landedAt = -1;
    /** How long he shakes before he comes off (ms). */
    public static final long SHAKE_MS = 3200;

    // The eyes drawn in on something far.
    private static float zoomFrom = 1, zoomTo = 1;
    private static long zoomStart, zoomMs = 1;

    // The sounds that go on: BASIL shaking; the stage's noise.
    private static SomethingArt.Loop rumble, noise;
    private static float rumbleLoud, noiseLoud;

    private ChurchStrangerClient() {
    }

    private static HsWorld.Placement at() {
        return HsWorld.placement(ChurchStranger.MAP);
    }

    /** A place of the church in tiles, on its floor there. */
    private static Vec3 tile(double tx, double ty) {
        double x = at().blockX(0) + 2 * tx, z = at().blockZ(0) + 2 * ty;
        return new Vec3(x, floor(x, z), z);
    }

    /** The floor's height there (what is walked on). */
    private static double floor(double x, double z) {
        Minecraft mc = Minecraft.getInstance();
        double base = at().y() + 1;
        if (mc.level == null || mc.player == null) {
            return base;
        }
        BlockHitResult hit = mc.level.clip(new ClipContext(new Vec3(x, base + 13, z), new Vec3(x, base - 2, z),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
        return hit.getType() == HitResult.Type.MISS ? base : hit.getLocation().y;
    }

    private static long ms(int frames) {
        return Math.max(1, (long) (frames * 1000 / 60F / SceneScreen.speed));
    }

    // ---------------------------------------------------------------- the scene's steps

    static void begin() {
        clear();
        active = true;
    }

    static void clear() {
        active = false;
        legs.clear();
        standing = null;
        appearAt = fadeAt = slashAt = missAt = -1;
        body = false;
        bodyAt = shakeAt = fallAt = landedAt = -1;
        rumbleLoud = 0;
        zoomFrom = zoomTo = 1;
        BasilSomethingWall.show(0, 0);
    }

    /** STRANGER at the church's door (tile 10, 46), coming to be there over so many frames, looking up the nave. */
    static void appear(int frames) {
        legs.clear();
        standing = tile(10.5, 46.4);
        standingYaw = 180;
        appearAt = Freeze.now();
        appearMs = ms(frames);
    }

    /** Where the camera follows him (a little under his eyes: him higher in the picture, over what is said). */
    static Vec3 eye() {
        Vec3 feet = feet();
        return feet == null ? Vec3.ZERO : feet.add(0, 1.2, 0);
    }

    /** Whether he has gone on past OMORI (north of it, up the church). */
    static boolean passed() {
        LocalPlayer player = Minecraft.getInstance().player;
        Vec3 feet = feet();
        return player == null || feet == null || feet.z < player.getZ() - 1;
    }

    /** From the door to the foot of the stairs. */
    static void walkToStairs() {
        walk(PACE_NAVE, true, tile(10.5, 24.3));
    }

    /** Up the stairs (its columns 9 to 11), across to in front of OMORI, to stand close before it. */
    static void walkUp() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || feet() == null) {
            return;
        }
        double x = Mth.clamp(player.getX(), at().blockX(9) + 0.7, at().blockX(12) - 0.7);
        double foot = at().blockZ(0) + 2 * 23.8, top = at().blockZ(0) + 2 * 19.1;
        Vec3 near = onFloor(player.getX(), player.getZ() + 1.6);
        List<Vec3> way = new ArrayList<>();
        way.add(onFloor(x, foot));
        if (near.z < top || x != player.getX()) {
            way.add(onFloor(x, top));
            way.add(onFloor(player.getX(), top));
        }
        way.add(near);
        walk(PACE_STAIRS, true, way.toArray(Vec3[]::new));
    }

    /** A place of the church in the world, on its floor. */
    private static Vec3 onFloor(double x, double z) {
        return new Vec3(x, floor(x, z), z);
    }

    /** On through OMORI, over the platform to the wall, and up to BASIL, on him. */
    static void walkThrough() {
        LocalPlayer player = Minecraft.getInstance().player;
        Vec3 from = feet(), foot = BasilSomethingWall.at();
        if (player == null || from == null || foot == null) {
            return;
        }
        Vec3 through = onFloor(player.getX(), player.getZ()), behind = onFloor(player.getX(), player.getZ() - 1.4);
        Vec3 wall = onFloor(foot.x, foot.z + 1.6);
        walk(PACE_THROUGH, true, through, behind, wall);
        Vec3 up = restBody(foot).add(0, -0.1, 0.55);
        Leg last = legs.get(legs.size() - 1);
        long start = last.start() + last.ms();
        legs.add(new Leg(last.to(), up, start, Math.max(1, (long) (up.distanceTo(last.to()) / PACE_UP * 1000 / SceneScreen.speed)), false));
    }

    /** Along those points, so many blocks a second, from where he is. */
    private static void walk(double speed, boolean floor, Vec3... way) {
        Vec3 from = feet();
        legs.clear();
        long start = Freeze.now();
        for (Vec3 to : way) {
            if (from != null) {
                long ms = Math.max(1, (long) (to.distanceTo(from) / speed * 1000 / SceneScreen.speed));
                legs.add(new Leg(from, to, start, ms, floor));
                start += ms;
            }
            from = to;
        }
        standing = from;
    }

    /** Whether he has got where he was going. */
    static boolean arrived() {
        if (legs.isEmpty()) {
            return true;
        }
        Leg last = legs.get(legs.size() - 1);
        return Freeze.now() >= last.start() + last.ms();
    }

    /** Whether he is (all but) where OMORI stands. */
    static boolean atPlayer() {
        LocalPlayer player = Minecraft.getInstance().player;
        Vec3 feet = feet();
        return player == null || feet == null || Math.hypot(feet.x - player.getX(), feet.z - player.getZ()) < 0.7;
    }

    static void slash() {
        slashAt = Freeze.now();
    }

    static void miss() {
        missAt = Freeze.now();
    }

    /** He fades where he stands. */
    static void fade(int frames) {
        fadeAt = Freeze.now();
        fadeMs = ms(frames);
    }

    /** BASIL standing out of the wall, a figure of his own. */
    static void showBody() {
        body = true;
        bodyAt = Freeze.now();
    }

    static void shake() {
        shakeAt = Freeze.now();
        rumbleLoud = 0.05F;
        if (rumble == null || rumble.isStopped()) {
            rumble = new SomethingArt.Loop(ModSounds.WHITE_SPACE_RUMBLE.get(), () -> rumbleLoud,
                    () -> 0.75F + 0.6F * shaken());
            Minecraft.getInstance().getSoundManager().play(rumble);
        }
    }

    /** How far into his shaking he is (0 to 1; 0 not shaking). */
    static float shaken() {
        return shakeAt < 0 ? 0 : Mth.clamp((Freeze.now() - shakeAt) * SceneScreen.speed / SHAKE_MS, 0, 1);
    }

    /** He comes off the wall. */
    static void fall() {
        fallAt = Freeze.now();
        rumbleLoud = 0;
    }

    static boolean landed() {
        return landedAt >= 0;
    }

    /** His figure gone (STRANGER's body, the server's, is there). */
    static void hideBody() {
        body = false;
    }

    /** Whether the server's STRANGER is there to be seen. */
    static boolean strangerThere() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.level.getPlayerByUUID(StrangerPlayer.ID) != null;
    }

    /** The eyes drawn in (to under 1) or back (1) over so many frames. */
    static void zoom(float to, int frames) {
        zoomFrom = zoom();
        zoomTo = to;
        zoomStart = Freeze.now();
        zoomMs = ms(frames);
    }

    private static float zoom() {
        float t = Mth.clamp((Freeze.now() - zoomStart) / (float) zoomMs, 0, 1);
        return Mth.lerp(t * t * (3 - 2 * t), zoomFrom, zoomTo);
    }

    // ---------------------------------------------------------------- where things are

    /** His feet now, or null: not there. */
    @Nullable
    static Vec3 feet() {
        if (legs.isEmpty()) {
            return standing;
        }
        long now = Freeze.now();
        for (Leg leg : legs) {
            if (now < leg.start() + leg.ms()) {
                Vec3 p = leg.from().lerp(leg.to(), Mth.clamp((now - leg.start()) / (double) leg.ms(), 0, 1));
                if (!leg.floor()) {
                    return p;
                }
                Vec3 way = leg.to().subtract(leg.from()).multiply(1, 0, 1).normalize().scale(0.35);
                double y = (floor(p.x - way.x, p.z - way.z) + floor(p.x, p.z) + floor(p.x + way.x, p.z + way.z)) / 3;
                return new Vec3(p.x, y, p.z);
            }
        }
        return legs.get(legs.size() - 1).to();
    }

    /** Which way he faces (the game's yaw): where he goes; standing, down the nave or to OMORI. */
    private static float yaw() {
        long now = Freeze.now();
        for (Leg leg : legs) {
            if (now < leg.start() + leg.ms()) {
                return yawOf(leg.to().subtract(leg.from()));
            }
        }
        if (!legs.isEmpty()) {
            return yawOf(legs.get(legs.size() - 1).to().subtract(legs.get(legs.size() - 1).from()));
        }
        return standingYaw;
    }

    private static float yawOf(Vec3 way) {
        return (float) Math.toDegrees(Math.atan2(-way.x, way.z));
    }

    /** How far he has walked in all (blocks): his steps. */
    private static double walked() {
        long now = Freeze.now();
        double all = 0;
        for (Leg leg : legs) {
            double f = Mth.clamp((now - leg.start()) / (double) leg.ms(), 0, 1);
            all += f * leg.to().distanceTo(leg.from());
        }
        return all;
    }

    private static float alpha() {
        if (appearAt < 0) {
            return 0;
        }
        float in = Mth.clamp((Freeze.now() - appearAt) / (float) appearMs, 0, 1);
        float out = fadeAt < 0 ? 1 : 1 - Mth.clamp((Freeze.now() - fadeAt) / (float) fadeMs, 0, 1);
        return in * out;
    }

    /** Where his figure's middle of the foot rests on the wall. */
    private static Vec3 restBody(Vec3 foot) {
        return foot.add((BODY_LEFT + BODY_W / 2.0) / 16, BODY_FOOT / 16.0, 0.17);
    }

    /** Where BASIL's figure's foot is now, or null. */
    @Nullable
    private static Vec3 bodyNow() {
        Vec3 foot = BasilSomethingWall.at();
        if (!body || foot == null) {
            return null;
        }
        Vec3 rest = restBody(foot);
        if (fallAt >= 0) {
            double s = (Freeze.now() - fallAt) * SceneScreen.speed / 1000.0;
            double ground = at().y() + 1 + 2 * ChurchStranger.LANDING;
            double y = rest.y - GRAVITY * s * s / 2;
            double z = rest.z + Math.min(1, s / 0.35) * OFF_WALL;
            if (y <= ground) {
                y = ground;
                if (landedAt < 0) {
                    landedAt = Freeze.now();
                }
            }
            return new Vec3(rest.x, y, z);
        }
        float loose = shaken();
        if (loose > 0) {
            double t = (Freeze.now() - shakeAt) / 1000.0, a = 0.16 * loose * loose;
            return rest.add(a * Math.sin(t * 47), 0.6 * a * Math.sin(t * 53 + 1.7), a * 0.5 * Math.sin(t * 61) + 0.25 * loose * loose);
        }
        return rest;
    }

    /** For tests: what is where. */
    @Nullable
    public static Vec3 strangerForTests() {
        return active && alpha() > 0 ? feet() : null;
    }

    @Nullable
    public static Vec3 bodyForTests() {
        return bodyNow();
    }

    public static boolean activeForTests() {
        return active;
    }

    public static float shakenForTests() {
        return shaken();
    }

    /** Whether BASIL is drawn standing (come off the wall), not spread as on it. */
    public static boolean standingForTests() {
        return body && fallAt >= 0;
    }

    // ---------------------------------------------------------------- drawn

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || mc.level == null || !active
                || !BlackSpace.inSequences(mc.level)) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        doorLight(pose, buffers, camera);
        figure(pose, buffers, camera);
        body(pose, buffers, camera);
        slashDrawn(pose, buffers, camera);
        missDrawn(pose, buffers, camera);
    }

    private static void figure(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera) {
        float alpha = alpha();
        Vec3 feet = feet();
        if (alpha <= 0 || feet == null) {
            return;
        }
        boolean walking = !arrived();
        int column = walking ? new int[]{0, 1, 2, 1}[(int) (walked() / 0.55) % 4] : 1;
        BlackSpaceClient.standingFrame(pose, buffers, camera, feet, StrangerClient.FIGURE, StrangerClient.FIGURE_W, StrangerClient.FIGURE_H,
                column * StrangerClient.FRAME_U, StrangerClient.row(camera, feet, yaw()) * StrangerClient.FRAME_H,
                StrangerClient.FRAME_W, StrangerClient.FRAME_H, 0, 0, 0, 2, false, Math.min(alpha, 0.999F), 1);
    }

    private static void body(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera) {
        Vec3 foot = bodyNow();
        if (foot == null) {
            return;
        }
        boolean off = fallAt >= 0;
        float squash = landedAt < 0 ? 1 : 1 - 0.2F * Mth.sin(Mth.PI * Mth.clamp((Freeze.now() - landedAt) / (float) SQUASH_MS, 0, 1));
        RenderType type = RenderType.entityCutoutNoCull(off ? STANDING : BODY);
        VertexConsumer consumer = buffers.getBuffer(type);
        pose.pushPose();
        pose.translate(foot.x - camera.x, foot.y - camera.y, foot.z - camera.z);
        pose.scale(1 / 16F, squash / 16F, 1 / 16F);
        if (off) {
            CutOutSprites.draw(consumer, pose, STANDING, STANDING_SIZE, STANDING_SIZE, 0, 0, STANDING_SIZE, STANDING_SIZE, 4, -1);
        } else {
            int frame = (int) (Util.getMillis() / POSE_MS % 2);
            CutOutSprites.draw(consumer, pose, BODY, 2 * BODY_W, BODY_H, frame * BODY_W, 0, BODY_W, BODY_H, 4, -1);
        }
        pose.popPose();
        buffers.endBatch(type);
    }

    /**
     * The church's door open (the user: heard opening): the snow's light in it and across the floor before it, that STRANGER
     * in the doorway is seen against it. The doorway is three tiles wide (9 to 11) in the low wall of row 47, 4 blocks high.
     */
    private static void doorLight(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera) {
        if (appearAt < 0) {
            return;
        }
        float lit = Mth.clamp((Freeze.now() - appearAt) / (float) appearMs, 0, 1);
        double x0 = at().blockX(9), x1 = at().blockX(12), z = at().blockZ(0) + 2 * 47 - 0.02, y0 = at().y() + 1 + 0.01, y1 = y0 + 4;
        double in0 = x0 + 0.7, in1 = x1 - 0.7, top = y1 - 0.6;
        VertexConsumer c = buffers.getBuffer(RenderType.lightning());
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        Matrix4f m = pose.last().pose();
        int mid = (int) (150 * lit), none = 0;
        // Its middle, then its edges fading out to the frame.
        light(c, m, new double[][]{{in0, y0, z}, {in1, y0, z}, {in1, top, z}, {in0, top, z}}, new int[]{mid, mid, mid, mid});
        light(c, m, new double[][]{{x0, y0, z}, {in0, y0, z}, {in0, top, z}, {x0, y1, z}}, new int[]{none, mid, mid, none});
        light(c, m, new double[][]{{in1, y0, z}, {x1, y0, z}, {x1, y1, z}, {in1, top, z}}, new int[]{mid, none, none, mid});
        light(c, m, new double[][]{{in0, top, z}, {in1, top, z}, {x1, y1, z}, {x0, y1, z}}, new int[]{mid, mid, none, none});
        // Across the floor into the nave, fading.
        light(c, m, new double[][]{{x0 + 0.3, y0, z}, {x1 - 0.3, y0, z}, {x1 + 1, y0, z - 7}, {x0 - 1, y0, z - 7}},
                new int[]{(int) (70 * lit), (int) (70 * lit), none, none});
        pose.popPose();
        buffers.endBatch(RenderType.lightning());
    }

    /** A quad of light (both faces, so seen from either side), each corner's own strength. */
    private static void light(VertexConsumer c, Matrix4f m, double[][] corners, int[] alpha) {
        for (int k = 0; k < 4; k++) {
            c.addVertex(m, (float) corners[k][0], (float) corners[k][1], (float) corners[k][2]).setColor(226, 232, 244, alpha[k]);
        }
        for (int k = 3; k >= 0; k--) {
            c.addVertex(m, (float) corners[k][0], (float) corners[k][1], (float) corners[k][2]).setColor(226, 232, 244, alpha[k]);
        }
    }

    private static void slashDrawn(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera) {
        Vec3 feet = feet();
        if (slashAt < 0 || feet == null) {
            return;
        }
        int frame = (int) ((Freeze.now() - slashAt) * SceneScreen.speed / SLASH_MS);
        if (frame >= SLASH_FRAMES) {
            return;
        }
        float h = 3.2F, w = h * 174 / 294, v0 = frame / (float) SLASH_FRAMES, v1 = (frame + 1) / (float) SLASH_FRAMES;
        Vec3 middle = feet.add(0, 1.0, 0);
        Vec3 toCamera = camera.subtract(middle).multiply(1, 0, 1).normalize();
        middle = middle.add(toCamera.scale(0.25));
        RenderType type = RenderType.entityTranslucent(SLASH);
        VertexConsumer c = buffers.getBuffer(type);
        pose.pushPose();
        pose.translate(middle.x - camera.x, middle.y - camera.y, middle.z - camera.z);
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(toCamera.x, toCamera.z)));
        Matrix4f m = pose.last().pose();
        vertex(c, pose, m, -w / 2, h / 2, 0, v0);
        vertex(c, pose, m, -w / 2, -h / 2, 0, v1);
        vertex(c, pose, m, w / 2, -h / 2, 1, v1);
        vertex(c, pose, m, w / 2, h / 2, 1, v0);
        pose.popPose();
        buffers.endBatch(type);
    }

    private static void vertex(VertexConsumer c, PoseStack pose, Matrix4f m, float x, float y, float u, float v) {
        c.addVertex(m, x, y, 0).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 0, 1);
    }

    private static void missDrawn(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera) {
        Vec3 feet = feet();
        long age = missAt < 0 ? MISS_MS : (long) ((Freeze.now() - missAt) * SceneScreen.speed);
        if (age >= MISS_MS || feet == null) {
            return;
        }
        float t = Mth.clamp(age / 400F, 0, 1), jump = 12 * 4 * t * (1 - t);
        pose.pushPose();
        pose.translate(feet.x - camera.x, feet.y + 2.25 - camera.y, feet.z - camera.z);
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        pose.scale(0.012F, -0.012F, 0.012F);
        SpriteSink sink = SpriteSink.world(pose.last().pose(), buffers);
        sink.alpha(age < 1000 ? 1 : 1 - (age - 1000) / 300F);
        OmoriSprites.drawPopup(sink, Popup.MISS, 0, 0, -Math.round(jump));
        sink.alpha(1);
        pose.popPose();
        buffers.endBatch();
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        float zoom = active ? zoom() : 1;
        if (zoom < 0.999F && event.usedConfiguredFov()) {
            event.setFOV(event.getFOV() * zoom);
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        boolean onStage = player != null && mc.level != null && BlackSpace.inSequences(mc.level)
                && Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == Headspace.RECITAL_STAGE;
        // (Fainter and fainter down its hall, once that is open: client/stairs.)
        noiseLoud = onStage ? com.omori.omorimod.client.stairs.HandStairsClient.hum(player.getZ()) : 0;
        if (onStage && (noise == null || noise.isStopped())) {
            noise = new SomethingArt.Loop(ModSounds.RECITAL_NOISE.get(), () -> noiseLoud, () -> 1F);
            mc.getSoundManager().play(noise);
        }
        if (shakeAt >= 0 && fallAt < 0) {
            rumbleLoud = 0.1F + 0.9F * shaken();
        }
    }

    /** For tests: whether the stage's noise is going. */
    public static boolean noiseForTests() {
        return noise != null && !noise.isStopped() && noiseLoud > 0;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
        noiseLoud = 0;
        noise = null;
        rumble = null;
    }
}
