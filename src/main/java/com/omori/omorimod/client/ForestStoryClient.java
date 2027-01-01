package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.ForestStory;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HeadspaceBlocks;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.item.LostDataItem;
import com.omori.omorimod.item.ModItems;
import com.omori.omorimod.network.StoryPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Random;

/**
 * The Vast Forest's story on the client (headspace/ForestStory, StoryPayload): how far it has come, its beats played
 * (SceneScreen#story: "Mari?"'s lines, the camera turned to what comes); the LOST DATA in the playground's
 * mirror until it gives it (glitching back to itself); the way out's glitched loading screen.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class ForestStoryClient {

    private static final Random RANDOM = new Random();
    /** How far it has come (ForestStory.Stage's ordinal); whether "Mari?" has appeared. */
    private static int stage;
    private static boolean mari;
    /** The camera turned to something: where, from which way, since when (ms), over how long (ms). */
    @Nullable
    private static Vec3 focus;
    private static float yaw0, pitch0;
    private static long focusStart, focusMs;
    /** The mirror glitching as it gives the LOST DATA (since when, ms). */
    private static long mirrorGlitch = Long.MIN_VALUE / 2;
    private static final long MIRROR_GLITCH_MS = 900;
    /** Its loading screen glitched: since when (ms), and until (ms; reset while it shows). */
    private static long loadingStart = Long.MIN_VALUE / 2, loadingUntil = Long.MIN_VALUE / 2;
    private static final ResourceLocation TRACE = OmoriSprites.rl("textures/headspace/glitch_trace.png");

    static {
        StoryPayload.clientHandler = ForestStoryClient::handle;
    }

    private ForestStoryClient() {
    }

    /** (Loads the class, so its handlers are set.) */
    public static void init0() {
    }

    private static void handle(StoryPayload payload) {
        stage = payload.stage();
        mari = payload.mari();
        Minecraft mc = Minecraft.getInstance();
        switch (payload.beat()) {
            case "" -> {
            }
            case "fx:mirror" -> mirrorGlitch = Freeze.now();
            case "fx:loading" -> loading();
            // WEEPING WILLOW at PYREFLY FOREST's pond (headspace/WeepingWillow): rising; risen (the sparkle gone), or not.
            case "fx:glitch_burst" -> DaddyLongLegsClient.burst();
            // TV GIRL's word on DADDY LONGLEGS first in the scene coming (headspace/DaddyLongLegs.tvGirlAsks).
            case "fx:tv_girl_daddy" -> TvGirlScenes.girlOnDaddy();
            case "fx:willow" -> WeepingWillowClient.rise();
            // Down into the DEEP WELL, out of it (deepwell/DeepWell).
            case "fx:deep_well_in" -> DeepWellClient.cameIn();
            case "fx:deep_well_out" -> DeepWellClient.cameOut();
            case "fx:abyss_in" -> AbyssClient.arrived();
            case "fx:abyss_climb_up" -> AbyssClient.climbing(true);
            case "fx:abyss_climb_down" -> AbyssClient.climbing(false);
            case "fx:abyss_out" -> {
                // (Back up in the DEEP WELL: the black lifts by itself, FearBlackout.)
            }
            case "fx:willow_seen" -> WeepingWillowClient.seen(true);
            case "fx:willow_unseen" -> WeepingWillowClient.seen(false);
            case "fx:mari_deleted" -> {
                // "Mari?" deleted near the player (headspace/MariPyrefly): its screen erroring, its camera shaking, as long as it lasts.
                long ms = com.omori.omorimod.headspace.MariPyrefly.EFFECT_TICKS * 50L;
                screenErrors(ms);
                CameraShake.shake((long) (ms / SceneScreen.speed), 55, 2.2F, true);
            }
            default -> {
                if (payload.beat().startsWith("fx:daddy:")) {
                    // Where DADDY LONGLEGS is (headspace/DaddyLongLegs): "fx:daddy:<stage>:<when he left the bridge>".
                    String[] parts = payload.beat().split(":");
                    DaddyLongLegsClient.told(Integer.parseInt(parts[2]), Long.parseLong(parts[3]));
                } else if (payload.beat().startsWith("fx:stranger:")) {
                    // STRANGER in BASIL's house, met or not (headspace/Stranger).
                    StrangerClient.told(Integer.parseInt(payload.beat().substring("fx:stranger:".length())));
                } else if (payload.beat().startsWith("fx:" + com.omori.omorimod.headspace.StrangerHung.SAYS)) {
                    // Whether STRANGER has said all it had to say to this player, its KEY let fall (headspace/StrangerHung).
                    com.omori.omorimod.headspace.StrangerHung.client = payload.beat().endsWith(":1");
                } else if (payload.beat().startsWith("fx:tv_vulnerability:")) {
                    // TV GIRL's word after STRANGER still to be heard or not (headspace/Stranger): her sign.
                    TvGirlQuest.vulnerability(payload.beat().endsWith("1"));
                } else if (payload.beat().startsWith("fx:dive:")) {
                    // Someone going into the sea off NORTH COAST (deepwell/DeepWell.startDive).
                    DeepWellDive.start(payload.beat());
                } else if (payload.beat().startsWith("fx:restore:")) {
                    // A segment coming back (ForestStory.restore).
                    var segment = com.omori.omorimod.headspace.ForestSegments.Segment.byId(payload.beat().substring("fx:restore:".length()));
                    if (segment != null) restore(segment);
                } else {
                    mc.setScreen(SceneScreen.story(payload.beat()));
                }
            }
        }
    }

    /** How far the story has come. */
    public static ForestStory.Stage stage() {
        ForestStory.Stage[] all = ForestStory.Stage.values();
        return all[Mth.clamp(stage, 0, all.length - 1)];
    }

    /** Whether "Mari?" has appeared (from then on the glitches spread round the forest's missing parts). */
    public static boolean mariAppeared() {
        return mari;
    }

    // ---------------------------------------------------------------- a segment coming back

    /** The segment coming back (ForestStory.restoreCrops), since when (ms); null when none is. */
    @Nullable
    private static com.omori.omorimod.headspace.ForestSegments.Segment restoring;
    private static long restoreStart;

    private static void restore(com.omori.omorimod.headspace.ForestSegments.Segment segment) {
        restoring = segment;
        restoreStart = Freeze.now();
        // Its old edges with the forest that was there: still glitching while it comes, fewer and fewer.
        java.util.Set<com.omori.omorimod.headspace.ForestSegments.Segment> before =
                java.util.EnumSet.noneOf(com.omori.omorimod.headspace.ForestSegments.Segment.class);
        before.addAll(com.omori.omorimod.headspace.ForestSegments.clientUnlocked());
        before.remove(segment);
        java.util.Set<ForestGlitchTraces.Edge> now = new java.util.HashSet<>(ForestGlitchTraces.edges());
        ForestGlitchTraces.fadingEdges = ForestGlitchTraces.compute(before).stream().filter(e -> !now.contains(e)).toList();
        ForestGlitchTraces.fading = 0;
    }

    /** How far the segment coming back has come (0 to 1). */
    private static float restoreProgress() {
        float ms = ForestStory.RESTORE_TICKS * 50F / SceneScreen.speed;
        return Mth.clamp((Freeze.now() - restoreStart) / ms, 0, 1);
    }

    /** How settled a map is: 1 (there for good), less while its segment comes back, glitching. */
    public static float settled(int map) {
        if (restoring == null || com.omori.omorimod.headspace.ForestSegments.of(map) != restoring) {
            return 1;
        }
        return restoreProgress();
    }

    /** For tests: whether a segment is coming back now. */
    public static boolean restoringForTests() {
        return restoring != null;
    }

    /** Its noise while it comes: glitches, static, thinning out; settled, the click of a screen going off. */
    private static void restoreTick(Level level) {
        if (restoring == null) {
            return;
        }
        float p = restoreProgress();
        ForestGlitchTraces.fading = p;
        Vec3 seam = ForestStory.seam(restoring);
        if (p >= 1) {
            level.playLocalSound(seam.x, seam.y, seam.z, ModSounds.MARI_TV_OFF.get(), net.minecraft.sounds.SoundSource.BLOCKS, 1.5F, 1, false);
            restoring = null;
            ForestGlitchTraces.fading = 1;
            ForestGlitchTraces.fadingEdges = List.of();
            return;
        }
        if (RANDOM.nextFloat() < 0.5F * (1 - p) + 0.1F) {
            level.playLocalSound(seam.x, seam.y, seam.z, ModSounds.MARI_GLITCH.get(), net.minecraft.sounds.SoundSource.BLOCKS,
                    0.4F + 1.2F * (1 - p), 0.5F + RANDOM.nextFloat() * 1.1F, false);
        }
        if (RANDOM.nextInt(14) == 0) {
            level.playLocalSound(seam.x, seam.y, seam.z, ModSounds.MARI_STATIC.get(), net.minecraft.sounds.SoundSource.BLOCKS,
                    1 - 0.7F * p, 0.7F + RANDOM.nextFloat() * 0.6F, false);
        }
        for (ForestGlitchTraces.Edge e : ForestGlitchTraces.fadingEdges) {
            if (RANDOM.nextFloat() < 0.05F * (1 - p)) {
                LostDataItem.specks(level, new Vec3((e.x0() + e.x1()) / 2, e.y() + RANDOM.nextFloat() * 3, (e.z0() + e.z1()) / 2), 0.6, 2);
            }
        }
    }

    // ---------------------------------------------------------------- a cinematic's own camera

    /**
     * A camera of its own (a marker), gliding from one place to another over its time (curving towards a third on the way,
     * if any), looking at one point (or from one to another).
     */
    @Nullable
    private static net.minecraft.world.entity.Marker cinematic;
    private static Vec3 camFrom = Vec3.ZERO, camTo = Vec3.ZERO, camLook = Vec3.ZERO, camLookTo = Vec3.ZERO;
    @Nullable
    private static Vec3 camVia;
    private static long camStart, camMs;

    /** The camera out of OMORI's head: from {@code from} to {@code to} over {@code ms}, looking at {@code look}. */
    public static void cinematic(Vec3 from, Vec3 to, Vec3 look, long ms) {
        cinematic(from, null, to, look, look, ms);
    }

    /**
     * The camera out of OMORI's head (or on from where it is): from {@code from} to {@code to} over {@code ms}, curving
     * towards {@code via} on the way (null: straight), its eyes going from {@code lookFrom} to {@code lookTo}.
     */
    public static void cinematic(Vec3 from, @Nullable Vec3 via, Vec3 to, Vec3 lookFrom, Vec3 lookTo, long ms) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        if (cinematic == null) {
            cinematic = new net.minecraft.world.entity.Marker(net.minecraft.world.entity.EntityType.MARKER, mc.level);
        }
        camFrom = from;
        camVia = via;
        camTo = to;
        camLook = lookFrom;
        camLookTo = lookTo;
        camWatches = null;
        camStart = Freeze.now();
        camMs = Math.max(1, (long) (ms / SceneScreen.speed));
        placeCamera();
        CameraFix.cameraOn(cinematic);
    }

    /** What moves and the cinematic's eyes are kept on (null: nothing), since when they turn to it, for how long; what they are on now. */
    @Nullable
    private static java.util.function.Supplier<Vec3> camWatches;
    private static long camWatchStart, camWatchMs;
    private static Vec3 camLooks = Vec3.ZERO;

    /** The cinematic's eyes turned over {@code frames} to something that moves, and kept on it until its next way. */
    public static void watch(java.util.function.Supplier<Vec3> what, int frames) {
        camWatches = what;
        camWatchStart = Freeze.now();
        camWatchMs = Math.max(1, (long) (frames * 1000 / 60F / SceneScreen.speed));
    }

    /** What the cinematic's eyes are on now. */
    public static Vec3 looksNow() {
        return camLooks;
    }

    /** Where the cinematic's camera is now, or null (none). */
    @Nullable
    public static Vec3 cameraNow() {
        return cinematic == null ? null : cinematic.position();
    }

    /** Back in OMORI's head. */
    public static void endCinematic() {
        Minecraft mc = Minecraft.getInstance();
        if (cinematic != null && mc.player != null) {
            CameraFix.cameraOn(mc.player);
        }
        cinematic = null;
    }

    /** For tests: whether a cinematic's camera is on. */
    public static boolean cinematicForTests() {
        return cinematic != null;
    }

    private static void placeCamera() {
        float t = Mth.clamp((Freeze.now() - camStart) / (float) camMs, 0, 1), ease = t * t * (3 - 2 * t);
        // (Curving: a quadratic Bezier through from and to, pulled towards via.)
        Vec3 at = camVia == null ? camFrom.lerp(camTo, ease) : camFrom.lerp(camVia, ease).lerp(camVia.lerp(camTo, ease), ease);
        camLooks = camLook.lerp(camLookTo, ease);
        if (camWatches != null) {
            float w = Mth.clamp((Freeze.now() - camWatchStart) / (float) camWatchMs, 0, 1);
            camLooks = camLooks.lerp(camWatches.get(), w * w * (3 - 2 * w));
        }
        Vec3 to = camLooks.subtract(at);
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z)), pitch = (float) -Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z)));
        cinematic.moveTo(at.x, at.y, at.z, yaw, pitch);
        cinematic.setOldPosAndRot();
    }

    // ---------------------------------------------------------------- the camera

    /** The camera turned to {@code at}, over {@code frames} (OMORI's, 60 a second), and kept there until unfocused. */
    public static void focus(Vec3 at, int frames) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        about = false;
        following = null;
        focus = at;
        yaw0 = player.getYRot();
        pitch0 = player.getXRot();
        focusStart = Freeze.now();
        focusMs = Math.max(1, (long) (frames * 1000 / 60F / SceneScreen.speed));
    }

    public static void unfocus() {
        focus = null;
        following = null;
        about = false;
    }

    /** What the camera is turned to, moving: followed, having turned to it over {@code frames}. */
    private static java.util.function.Supplier<Vec3> following;

    static void follow(java.util.function.Supplier<Vec3> at, int frames) {
        focus(at.get(), frames);
        following = at;
    }

    /** OMORI looking about: turned to {@code yaw}, its head swinging {@code swing} degrees each way, until focused or unfocused. */
    private static boolean about;
    private static float aboutYaw, aboutSwing;
    private static long aboutStart;

    public static void lookAbout(float yaw, float swing) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        focus = null;
        following = null;
        about = true;
        aboutYaw = yaw;
        aboutSwing = swing;
        yaw0 = player.getYRot();
        pitch0 = player.getXRot();
        aboutStart = Freeze.now();
    }

    /** For tests: whether OMORI is looking about. */
    public static boolean lookingAboutForTests() {
        return about;
    }

    /** For tests: what the camera is turned to, or null. */
    @Nullable
    public static Vec3 focused() {
        return focus;
    }

    /** Whether OMORI's eyes are turned for a scene now (to something, or looking about). */
    public static boolean turning() {
        return focus != null || about;
    }

    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        if (cinematic != null) {
            placeCamera();
        }
        LocalPlayer about0 = Minecraft.getInstance().player;
        if (about && about0 != null) {
            // Turned away (half a second), then its head swinging one way and the other, looking for her.
            float t = (Freeze.now() - aboutStart) / SceneScreen.speed, turn = Mth.clamp(t / 500, 0, 1), ease = turn * turn * (3 - 2 * turn);
            float y = yaw0 + Mth.wrapDegrees(aboutYaw - yaw0) * ease + aboutSwing * ease * Mth.sin(t / 1700F * Mth.TWO_PI);
            float p = Mth.lerp(ease, pitch0, 5);
            about0.setYRot(y);
            about0.yRotO = y;
            about0.setXRot(p);
            about0.xRotO = p;
            about0.setYHeadRot(y);
            about0.yHeadRotO = y;
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (focus == null || player == null) {
            return;
        }
        if (following != null) {
            focus = following.get();
        }
        Vec3 to = focus.subtract(player.getEyePosition());
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z)), pitch = (float) -Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z)));
        float t = Mth.clamp((Freeze.now() - focusStart) / (float) focusMs, 0, 1), ease = t * t * (3 - 2 * t);
        float y = yaw0 + Mth.wrapDegrees(yaw - yaw0) * ease, p = Mth.lerp(ease, pitch0, pitch);
        player.setYRot(y);
        player.yRotO = y;
        player.setXRot(p);
        player.xRotO = p;
        player.setYHeadRot(y);
        player.yHeadRotO = y;
    }

    // ---------------------------------------------------------------- the mirror

    /** Whether the playground's mirror is glitching now (giving the LOST DATA). */
    public static boolean mirrorGlitching() {
        return Freeze.now() - mirrorGlitch < MIRROR_GLITCH_MS;
    }

    /** The mirror's drawing while it glitches: another of its drawings (column, row), pushed aside (blocks); else null. */
    @Nullable
    public static float[] mirrorGlitch() {
        if (!mirrorGlitching()) {
            return null;
        }
        Random r = new Random(Freeze.now() / 45);
        if (r.nextInt(4) == 0) {
            return null;
        }
        return new float[]{r.nextInt(12), r.nextInt(8), (r.nextFloat() - 0.5F) * 0.5F};
    }

    /** The LOST DATA, as if in the mirror: from when "Mari?" read the RECYCLING MACHINE until the mirror gives it. */
    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            // The way out (see-through: after everything behind it).
            ForestPortalRenderer.drawSeen(event.getPoseStack(), event.getCamera().getPosition(),
                    event.getPartialTick().getGameTimeDeltaPartialTick(false));
            return;
        }
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || mc.level == null || mc.level.dimension() != Headspace.LEVEL
                || stage() != ForestStory.Stage.HINTED) {
            return;
        }
        HsWorld.Placement at = HsWorld.placement(Headspace.PLAYGROUND);
        // Its glass's middle (dw_mirror: 31 pixels up from its foot), a little out of it towards the camera.
        Vec3 camera = event.getCamera().getPosition();
        Vec3 glass = new Vec3(at.blockX(Headspace.MIRROR_X) + 1, at.y() + 1 + 31 / 16F, at.blockZ(Headspace.MIRROR_Y) + 1);
        if (glass.distanceToSqr(camera) > 64 * 64) {
            return;
        }
        float toCamera = (float) Math.atan2(camera.x - glass.x, camera.z - glass.z);
        long now = Freeze.now();
        Random r = new Random(now / 80);
        float jitter = r.nextInt(6) == 0 ? (r.nextFloat() - 0.5F) * 0.12F : 0;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(glass.x - camera.x, glass.y - camera.y + Mth.sin(now / 400F) * 0.06F, glass.z - camera.z);
        pose.mulPose(com.mojang.math.Axis.YP.rotation(toCamera));
        pose.translate(jitter, 0, 0.2F);
        pose.scale(0.55F, 0.55F, 0.55F);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        mc.getItemRenderer().renderStatic(new ItemStack(ModItems.LOST_DATA.get()), ItemDisplayContext.FIXED, LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, pose, buffers, mc.level, 0);
        buffers.endBatch();
        pose.popPose();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Level level = mc.level;
        if (level == null || mc.isPaused() || level.dimension() != Headspace.LEVEL) {
            return;
        }
        restoreTick(level);
        HsWorld.Placement at = HsWorld.placement(Headspace.PLAYGROUND);
        Vec3 glass = new Vec3(at.blockX(Headspace.MIRROR_X) + 1, at.y() + 1 + 31 / 16F, at.blockZ(Headspace.MIRROR_Y) + 1);
        if (stage() == ForestStory.Stage.HINTED && RANDOM.nextInt(6) == 0) {
            LostDataItem.specks(level, glass, 0.35, 1);
        }
        if (mirrorGlitching()) {
            LostDataItem.specks(level, glass, 0.8, 3);
        }
        // The way out tearing into being: its glitches heard, its dust.
        if (stage().ordinal() >= ForestStory.Stage.PORTAL.ordinal() && level.isLoaded(ForestStory.portalPos())
                && level.getBlockEntity(ForestStory.portalPos()) instanceof com.omori.omorimod.headspace.ForestPortalBlockEntity portal
                && ForestPortalRenderer.coming(portal, level.getGameTime())) {
            Vec3 p = ForestStory.portal();
            if (RANDOM.nextInt(2) == 0) {
                level.playLocalSound(p.x, p.y, p.z, ModSounds.MARI_GLITCH.get(), net.minecraft.sounds.SoundSource.BLOCKS,
                        1.2F, 0.5F + RANDOM.nextFloat() * 1.1F, false);
            }
            if (RANDOM.nextInt(8) == 0) {
                level.playLocalSound(p.x, p.y, p.z, ModSounds.MARI_STATIC.get(), net.minecraft.sounds.SoundSource.BLOCKS,
                        0.8F, 0.7F + RANDOM.nextFloat() * 0.6F, false);
            }
            LostDataItem.specks(level, p, 1.6, 4);
        }
    }

    /** The way out tears into being in front of the player: the camera shaking hard, errors all over its screen. */
    static void portalShock() {
        long ms = ForestPortalRenderer.APPEAR_TICKS * 50L + 500;
        CameraShake.shake((long) (ms / SceneScreen.speed), 45, 7, true);
        screenErrors(ms);
    }

    // ---------------------------------------------------------------- the way out's loading screen

    /** Into the way out: Minecraft's loading screen, glitched, until the Overworld is there. */
    private static void loading() {
        Minecraft mc = Minecraft.getInstance();
        loadingStart = Util.getMillis();
        loadingUntil = loadingStart + 8000;
        Level from = mc.level;
        mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.MARI_STATIC.get(), 1, 0.9F));
        mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.MARI_GLITCH.get(), 0.7F, 0.9F));
        long opened = loadingStart;
        // (Over when the player is somewhere else; the server's own loading screen takes over meanwhile.)
        mc.setScreen(new ReceivingLevelScreen(() -> mc.level != from && Util.getMillis() - opened > 1500
                || Util.getMillis() - opened > 8000, ReceivingLevelScreen.Reason.OTHER));
    }

    /** Back into the way out's loading screen (where to come out chosen: EntranceChoiceScreen), until the world is there. */
    public static void loadingAgain() {
        loading();
    }

    /** Whether the loading screen is glitched now. */
    public static boolean loadingGlitched() {
        return Util.getMillis() < loadingUntil;
    }

    // ---------------------------------------------------------------- errors on the player's screen

    /** The player's screen erroring (the way out tearing into being): since when, until when (ms). */
    private static long errorsStart, errorsUntil = Long.MIN_VALUE / 2;

    /** Errors all over the player's screen for {@code ms}, fading at the end. */
    public static void screenErrors(long ms) {
        errorsStart = Freeze.now();
        errorsUntil = errorsStart + Math.max(1, (long) (ms / SceneScreen.speed));
    }

    /** How hard the screen errors now (0: not at all). */
    public static float screenErrors() {
        long now = Freeze.now();
        if (now >= errorsUntil) {
            return 0;
        }
        float t = (now - errorsStart) / (float) Math.max(1, errorsUntil - errorsStart);
        return t < 0.7F ? 1 : 1 - (t - 0.7F) / 0.3F;
    }

    /**
     * Torn bands (dark, red, cyan, white) shifted aside, the glitch's own drawings, black blocks and coloured pixels:
     * {@code strength} 0 to 1 (how many).
     */
    public static void drawErrors(GuiGraphics g, Random r, float strength) {
        int w = g.guiWidth(), h = g.guiHeight();
        int bands = Math.round((3 + r.nextInt(6)) * strength * (1 + strength));
        for (int i = 0; i < bands; i++) {
            int y = r.nextInt(h), bh = 1 + r.nextInt(Math.max(2, h / 14)), shift = r.nextInt(41) - 20;
            int color = switch (r.nextInt(4)) {
                case 0 -> 0xB0000000;
                case 1 -> 0x70FF2B4E;
                case 2 -> 0x702BF6FF;
                default -> 0x50FFFFFF;
            };
            g.fill(Math.max(0, shift), y, Math.min(w, w + shift), y + bh, color);
        }
        if (r.nextFloat() < 0.35F * (0.5F + strength)) {
            RenderSystem.enableBlend();
            int frame = r.nextInt(16), x = r.nextInt(Math.max(1, w - 32));
            g.setColor(1, 1, 1, 0.8F);
            g.blit(TRACE, x, 0, 32 + r.nextInt(64), h, 0, frame * 64, 32, 64, 32, 1024);
            g.setColor(1, 1, 1, 1);
        }
        int blocks = Math.round(r.nextInt(5) * strength);
        for (int i = 0; i < blocks; i++) {
            int x = r.nextInt(w), y = r.nextInt(h), bw = 4 + r.nextInt(w / 6), bh = 2 + r.nextInt(h / 10);
            g.fill(x, y, x + bw, y + bh, r.nextInt(3) == 0 ? 0xFF000000 : r.nextBoolean() ? 0xC0FF2B4E : 0xC02BF6FF);
        }
        int pixels = Math.round(r.nextInt(40) * strength);
        for (int i = 0; i < pixels; i++) {
            int x = r.nextInt(w), y = r.nextInt(h), s = 1 + r.nextInt(3);
            g.fill(x, y, x + s, y + s, switch (r.nextInt(4)) {
                case 0 -> 0xFF000000;
                case 1 -> 0xFFFF2B4E;
                case 2 -> 0xFF2BF6FF;
                default -> 0xFFFFFFFF;
            });
        }
    }

    @SubscribeEvent
    public static void onGuiRender(net.neoforged.neoforge.client.event.RenderGuiEvent.Post event) {
        float strength = screenErrors();
        if (strength <= 0 || Minecraft.getInstance().screen != null) {
            return;
        }
        drawErrors(event.getGuiGraphics(), new Random(Freeze.now() / 50), strength);
    }

    @SubscribeEvent
    public static void onScreenRender(ScreenEvent.Render.Post event) {
        float strength = screenErrors();
        if (strength > 0) {
            GuiGraphics g = event.getGuiGraphics();
            g.pose().pushPose();
            g.pose().translate(0, 0, 400);
            drawErrors(g, new Random(Freeze.now() / 50), strength);
            g.pose().popPose();
        }
        if (!(event.getScreen() instanceof ReceivingLevelScreen) || !loadingGlitched()) {
            return;
        }
        // (Still glitched a little while after it is gone: whichever loading screen shows.)
        loadingUntil = Math.max(loadingUntil, Util.getMillis() + 600);
        GuiGraphics g = event.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight();
        long now = Util.getMillis();
        Random r = new Random(now / 60);
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        drawErrors(g, r, 0.6F);
        // Its words, glitched, red and cyan apart.
        String text = Component.translatable("multiplayer.downloadingTerrain").getString();
        Component glitched = LostDataItem.glitched(text, now);
        var font = Minecraft.getInstance().font;
        int tx = w / 2, ty = h / 2 - 50, apart = 1 + r.nextInt(3), half = font.width(text) / 2 + 8;
        // (Over the screen's own words.)
        g.fill(tx - half, ty - 2, tx + half, ty + 11, 0xFF000000);
        g.drawCenteredString(font, Component.literal(text).withColor(0xFF2B4E), tx - apart, ty, 0xFF2B4E);
        g.drawCenteredString(font, Component.literal(text).withColor(0x2BF6FF), tx + apart, ty, 0x2BF6FF);
        g.drawCenteredString(font, glitched, tx, ty, 0xFFFFFF);
        g.pose().popPose();
        if (r.nextInt(12) == 0) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.MARI_GLITCH.get(), 0.6F + RANDOM.nextFloat() * 0.9F, 0.5F));
        }
    }

    // ---------------------------------------------------------------- comings and goings

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(HeadspaceBlocks.PORTAL_ENTITY.get(), context -> new ForestPortalRenderer());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        stage = 0;
        cinematic = null;
        mari = false;
        focus = null;
        restoring = null;
        ForestGlitchTraces.fading = 1;
        ForestGlitchTraces.fadingEdges = List.of();
        loadingUntil = Long.MIN_VALUE / 2;
    }
}
