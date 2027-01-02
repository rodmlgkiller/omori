package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.blackspace.BlackSpaceProgress;
import com.omori.omorimod.blackspace.BlackSpaceSequence;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsMap;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.network.BlackSpaceEffectPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.Music;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * BLACK SPACE on the client: its room's look (WHITE SPACE's, black: WhiteSpaceEffects with its black biome; the things
 * inverted by WhiteSpaceObjectRenderer and FloorDrawingRenderer), bs_entrance; its sequences black all round, with
 * their BLACK KEY (until found) and, once one is held, their RED HANDS (DW_OBJECTS_WSNB characters 5 and 3, turned to
 * the camera); the door closing behind on coming into one, the screen white when the RED HANDS take OMORI back, and the
 * way in from WHITE SPACE's LAPTOP (BlackSpaceEntryScreen).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class BlackSpaceClient {

    public static final Music MUSIC = new Music(ModSounds.BLACK_SPACE_MUSIC, 0, 0, true);
    private static final ResourceLocation SHEET = OmoriSprites.rl("textures/whitespace/dw_objects_wsnb.png");
    private static final float SHEET_W = 384, SHEET_H = 256, FRAME = 32;
    /** OMORI's characters on the Vast Forest's maps: 16 px a block (a tile is 2 blocks). */
    private static final float PIXELS_PER_BLOCK = 16;
    /** The RED HANDS (character 3) and the BLACK KEY (character 5, facing left), stepping through their frames. */
    private static final int HANDS_COLUMN = 9, KEY_COLUMN = 3, KEY_ROW = 5, HANDS_MS = 200, KEY_MS = 250;
    private static final int HANDS_UP = 3;
    /** The RED HANDS this high over the floor (pixels of 16 a block). */
    private static final float HANDS_HEIGHT_PX = 3;
    /** Events stepping through their frames (OMORI's step animation, move speed 3: 300 ms), drawn this near (blocks). */
    private static final int STEP_MS = 300, EVENTS_DISTANCE = 96;

    /** CE 218: open while OMORI comes through (45 frames), then closing (its 7 drawings), then gone (fadeOut 15). */
    private static final long DOOR_OPEN_MS = 750, DOOR_CLOSING_MS = 930, DOOR_FADE_MS = 250;
    /** CE 219: white (30 frames there, 30 back); here white at once, then fading. */
    private static final long FLASH_HOLD_MS = 200, FLASH_FADE_MS = 500;

    private record ClosingDoor(Vec3 at, long since) {
    }

    private static final List<ClosingDoor> DOORS = new ArrayList<>();
    private static long flashSince = -1;

    static {
        BlackSpaceEffectPayload.clientHandler = BlackSpaceClient::effect;
        com.omori.omorimod.network.DialoguePayload.clientHandler = BlackSpaceClient::said;
    }

    private BlackSpaceClient() {
    }

    /** (Loads the class, so the payload's handler is set.) */
    public static void init0() {
    }

    public static boolean inBlackSpace() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && BlackSpace.isIn(mc.level);
    }

    /** Whether the player is in one of BLACK SPACE's sequences (their own dimension). */
    public static boolean inSequence() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && BlackSpace.inSequences(mc.level);
    }

    /** The sequence the player is on, or null. */
    @javax.annotation.Nullable
    private static BlackSpaceSequence sequence() {
        Minecraft mc = Minecraft.getInstance();
        if (!inSequence() || mc.player == null) {
            return null;
        }
        return BlackSpaceSequence.onMap(Headspace.mapAt(mc.player.getX(), mc.player.getY(), mc.player.getZ()));
    }

    /** Where a BLACK KEY lies that who was beaten there left (blackspace/DroppedKeys), by its map. */
    private static final Map<Integer, Vec3> DROPPED_KEYS = new HashMap<>();

    /** Where the BLACK KEY left on {@code map} lies for this client's player, still to be taken, or null. */
    @javax.annotation.Nullable
    public static Vec3 droppedKey(int map) {
        BlackSpaceSequence sequence = BlackSpaceSequence.onMap(map);
        return sequence == null || BlackSpace.clientProgress.keyFound(sequence.index()) ? null : DROPPED_KEYS.get(map);
    }

    private static void effect(BlackSpaceEffectPayload.Effect effect, Vec3 at) {
        Minecraft mc = Minecraft.getInstance();
        switch (effect) {
            case CLOSING_DOOR -> DOORS.add(new ClosingDoor(at, Util.getMillis()));
            case WHITE_FLASH -> flashSince = Util.getMillis();
            case ENTRY -> mc.setScreen(new BlackSpaceEntryScreen(at.x > 0));
            case FACE_STRANGER -> mc.setScreen(new FaceStrangerScreen());
            // (Changed once what it says is over: no screen open.)
            case SWITCHED -> SWITCHED_AT.put(key(at), PENDING);
            case WAS_SWITCHED -> {
                if (at.y < 0) {
                    String map = (int) at.x + ":";
                    SWITCHED_AT.keySet().removeIf(k -> k.startsWith(map));
                    VANISHING.keySet().removeIf(k -> k.startsWith(map));
                    darken = null;
                    spidersGone();
                    chaserGone();
                    CloudGuide.clear();
                    BlackSpaceScene.clear();
                    com.omori.omorimod.client.melon.MelonClient.clear();
                    DROPPED_KEYS.remove((int) at.x);
                } else {
                    SWITCHED_AT.put(key(at), 0L);
                }
            }
            case TINT -> {
                tintSince = Util.getMillis();
                tint = at;
            }
            // (Once what it says is over: the screen black a moment, and it is with OMORI.)
            case FOLLOW, FOLLOW_ALONG -> {
                SWITCHED_AT.put(key(at), PENDING);
                followKey = key(at);
                followMap = (int) at.x;
                followSince = PENDING;
                followBlack = effect == BlackSpaceEffectPayload.Effect.FOLLOW;
                followStays = false;
                TRAIL.clear();
            }
            case STAY -> {
                followStays = true;
                staySince = PENDING;
            }
            case SPIDERS -> spiders((int) at.x, (int) at.y);
            case EATEN -> eatenAt = PENDING;
            case RIDE -> {
                // (Its first part, or (1) its arrival.)
                for (BlackSpaceSequence s : BlackSpaceSequence.ALL) {
                    if (s.map() == (int) at.x && s.ride() != null) {
                        BlackSpaceScene.startRide((int) at.y == 1 && s.ride().arrival() != null ? s.ride().arrival() : s.ride());
                    }
                }
            }
            case SCENE -> {
                BlackSpaceSequence here = sequence();
                if (here != null && here.map() == (int) at.x) {
                    for (BlackSpaceSequence.Event e : here.events()) {
                        if (e.x() == (int) at.y && e.y() == (int) at.z && e.scene() != null) {
                            BlackSpaceScene.start(here, e);
                        }
                    }
                }
            }
            case KEY_DROPPED -> DROPPED_KEYS.put(com.omori.omorimod.blackspace.DroppedKeys.mapOf(at), at);
            case FACELESS -> com.omori.omorimod.client.faceless.FacelessScene.start(at);
            case MELON -> com.omori.omorimod.client.melon.MelonClient.told(at);
            case MELON_SPLAT -> com.omori.omorimod.client.melon.MelonClient.splat((int) at.x);
            case CRAWLER -> com.omori.omorimod.client.crawler.CrawlerClient.told(at);
            case BODY_EATEN -> com.omori.omorimod.client.crawler.CrawlerClient.eaten(at);
            case MIRROR_COMES -> com.omori.omorimod.client.twoside.BrokenMirrors.comes((int) at.x, (int) at.y);
            case MIRROR_SHATTERS -> com.omori.omorimod.client.twoside.BrokenMirrors.shattered(at);
            case DARKEN -> {
                darken = at;
                BlackSpaceSequence here = sequence();
                darkenMap = here == null ? -1 : here.map();
            }
        }
    }

    /** What goes along with OMORI (its event's key), on which map, since when (ms; PENDING: not yet). */
    @javax.annotation.Nullable
    private static String followKey;
    private static int followMap;
    private static long followSince = -1;
    /** Whether the screen goes black a moment as it starts (SOMETHING's), and whether it stays where it is now (BASIL). */
    private static boolean followBlack, followStays;
    /** Where OMORI has been lately (the follower walks along it), newest last. */
    private static final java.util.ArrayDeque<Vec3> TRAIL = new java.util.ArrayDeque<>();
    /** When the follower last moved (ms). */
    private static long followMoved;
    /** The follower's distance behind OMORI (blocks); the black moment (ms: to black, held, back). */
    private static final double FOLLOW_GAP = 1.6;
    private static final long BLACK_IN_MS = 400, BLACK_HOLD_MS = 300, BLACK_OUT_MS = 400;

    /** For tests: whether something goes along with OMORI now. */
    public static boolean following() {
        return followKey != null && followSince != PENDING && Util.getMillis() - followSince > BLACK_IN_MS;
    }

    /** An event's key (BlackSpaceSequence.Event.key) from (map, x, y). */
    private static String key(Vec3 at) {
        // (A later stage of what it is after: y + STAGE_STEP * stage.)
        int z = (int) at.z, stage = z / BlackSpaceSequence.STAGE_STEP;
        return (int) at.x + ":" + (int) at.y + "," + z % BlackSpaceSequence.STAGE_STEP + (stage > 1 ? "#" + stage : "");
    }

    /** Whether this player has used that event (its key). */
    public static boolean used(String key) {
        return SWITCHED_AT.containsKey(key);
    }

    /** When the events this player used changed (ms; 0: before coming; PENDING: once nothing is said any more). */
    private static final Map<String, Long> SWITCHED_AT = new HashMap<>();
    private static final long PENDING = -1;
    /** (Not at all, for what may also be PENDING.) */
    private static final long NONE = Long.MIN_VALUE;
    /** When the events that fade away as OMORI comes near began to (ms). */
    private static final Map<String, Long> VANISHING = new HashMap<>();
    /** OMORI's fadeOut(120): two seconds. */
    private static final long FADE_MS = 2000;
    /** The screen's tint: since when (ms, or -1), OMORI's tone (red, green, blue: -255 to 255), held then cut. */
    private static long tintSince = -1;
    private static Vec3 tint = Vec3.ZERO;
    /** The screen's tint kept while on a map (DARKEN: TWOSIDE's mirrors broken), and that map, or null. */
    @javax.annotation.Nullable
    private static Vec3 darken;
    private static int darkenMap = -1;
    private static final long TINT_IN_MS = 1000, TINT_HOLD_MS = 200;

    /** For tests: whether that event has changed for this player (and shows so). */
    public static boolean switched(int map, BlackSpaceSequence.Event event) {
        Long at = SWITCHED_AT.get(event.key(map));
        return at != null && at != PENDING;
    }

    /**
     * Which stage of what it is after that event shows (1: its after; 2: its next...), once it has changed; the later
     * ones changing once nothing is said any more (now: whether that is so).
     */
    private static int stage(int map, BlackSpaceSequence.Event event, boolean now) {
        int stage = 1;
        while (true) {
            String key = event.key(map, stage + 1);
            Long at = SWITCHED_AT.get(key);
            if (at != null && at == PENDING && now) {
                SWITCHED_AT.put(key, at = Util.getMillis());
            }
            if (at == null || at == PENDING) {
                return stage;
            }
            stage++;
        }
    }

    /** For tests: whether that event, as it is with the BLACK KEY picked up, has been used (and fades away). */
    public static boolean usedWithKey(int map, BlackSpaceSequence.Event event) {
        return SWITCHED_AT.containsKey(event.key(map, BlackSpaceSequence.KEYED_STAGE));
    }

    /** For tests: which stage of what it is after that event shows (0: not changed). */
    public static int stage(int map, BlackSpaceSequence.Event event) {
        return switched(map, event) ? stage(map, event, false) : 0;
    }

    /** For tests: whether that event has begun to fade away (OMORI came near). */
    public static boolean vanishing(int map, BlackSpaceSequence.Event event) {
        return VANISHING.containsKey(event.key(map));
    }

    /** For tests: whether the screen is tinted. */
    public static boolean tinted() {
        return tintSince >= 0;
    }

    /** bs_entrance in the room; nothing while the way in is shown (after WHITE SPACE's own choice). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onSelectMusic(SelectMusicEvent event) {
        Minecraft mc = Minecraft.getInstance();
        BlackSpaceSequence sequence = sequence();
        if (mc.screen instanceof BlackSpaceEntryScreen) {
            event.setMusic(null);
        } else if (inBlackSpace() && mc.player != null) {
            event.setMusic(MUSIC);
        } else if (sequence != null && sequence.map() == silentMap) {
            // (SPIDER once the spiders have eaten BASIL: nothing.)
            event.setMusic(null);
        }
    }

    /** The sequences: black where their parallax doesn't reach (the fog). */
    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (inSequence()) {
            event.setRed(0);
            event.setGreen(0);
            event.setBlue(0);
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (inBlackSpace() || inSequence()) {
            // The weather is shared with the overworld: never seen here.
            mc.level.setRainLevel(0);
            mc.level.setThunderLevel(0);
        }
        // What was said while something else was being said: once that is over.
        if (mc.screen == null && !SAID.isEmpty()) {
            var next = SAID.poll();
            mc.setScreen(new SceneScreen(next.lines(), next.ask()));
        }
        // What sounds over and over there till it is used (TIME's phone ringing).
        BlackSpaceSequence sequence = sequence();
        if (sequence != null && (looping == null || looping.isStopped())) {
            looping = null;
            for (BlackSpaceSequence.Event e : sequence.events()) {
                if (e.loop() != null && !SWITCHED_AT.containsKey(e.key(sequence.map()))) {
                    looping = new Looping(sequence.map(), e);
                    mc.getSoundManager().play(looping);
                    break;
                }
            }
        }
    }

    /** What sounds over and over now, or null. */
    @javax.annotation.Nullable
    private static Looping looping;

    /** For tests: whether something sounds over and over now (TIME's phone ringing). */
    public static boolean ringing() {
        return looping != null && !looping.isStopped();
    }

    /** An event's sound over and over (its music, heard all over its map) till it is used or OMORI is elsewhere. */
    private static final class Looping extends net.minecraft.client.resources.sounds.AbstractTickableSoundInstance {
        private final int map;
        private final BlackSpaceSequence.Event event;

        Looping(int map, BlackSpaceSequence.Event event) {
            super(net.minecraft.sounds.SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID,
                    "blackspace.se." + event.loop().name())), net.minecraft.sounds.SoundSource.AMBIENT,
                    net.minecraft.client.resources.sounds.SoundInstance.createUnseededRandom());
            this.map = map;
            this.event = event;
            this.looping = true;
            this.delay = 0;
            this.relative = true;
            this.attenuation = Attenuation.NONE;
            this.volume = event.loop().volume() / 100F;
            this.pitch = event.loop().pitch() / 100F;
        }

        @Override
        public void tick() {
            BlackSpaceSequence here = sequence();
            if (here == null || here.map() != map || SWITCHED_AT.containsKey(event.key(map))) {
                stop();
            }
        }
    }

    /** Lines said (DialoguePayload) waiting for the message box. */
    private record Said(List<com.omori.omorimod.network.DialoguePayload.Line> lines,
                        java.util.Optional<com.omori.omorimod.network.DialoguePayload.Ask> ask) {
    }

    private static final java.util.ArrayDeque<Said> SAID = new java.util.ArrayDeque<>();

    /** For tests: nothing being said, nor waiting to be. */
    public static void hush() {
        SAID.clear();
        Minecraft.getInstance().setScreen(null);
    }

    /** Lines said: shown now, or after what is being said (another dialogue open). */
    private static void said(List<com.omori.omorimod.network.DialoguePayload.Line> lines,
                             java.util.Optional<com.omori.omorimod.network.DialoguePayload.Ask> ask) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof SceneScreen scene && scene.scene() == com.omori.omorimod.whitespace.Scene.DIALOGUE) {
            SAID.add(new Said(lines, ask));
        } else {
            mc.setScreen(new SceneScreen(lines, ask));
        }
    }

    // ---------------------------------------------------------------- the sequences' things

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        BlackSpaceSequence sequence = sequence();
        if (!inSequence() || mc.player == null) {
            return;
        }
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        PoseStack pose = event.getPoseStack();
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            if (sequence != null && sequence.parallax() != null) {
                // (At this stage the camera's turn is not yet on the matrices: put on here, or the picture would be stuck
                // to the screen whichever way the camera looks.)
                PoseStack sky = new PoseStack();
                sky.mulPose(event.getModelViewMatrix());
                // Its parallax all round, scrolling as OMORI's does (sx / 2 px a frame).
                BlackSpaceSequence.Parallax p = sequence.parallax();
                float ticks = mc.level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
                ResourceLocation texture = OmoriSprites.rl("textures/blackspace/parallax/" + p.name() + ".png");
                float dx = ticks * 1.5F * p.sx(), dy = ticks * 1.5F * p.sy();
                if (sequence.map() == 458) {
                    // WATERMELON's: a view (a sky over a far wood), its wood's foot at the eye's height; twice round.
                    SkyBox.horizon(sky, buffers, texture, 2, 600);
                } else if (sequence.map() == 463) {
                    // RAFT's: a view too (its wood over a lake; once round, its two ends join): its wood's foot at the eye's
                    // height, black under it (the user, 2026-12-22: "el background esta mal loopeado").
                    SkyBox.horizon(sky, buffers, texture, 1, 768, 768);
                } else {
                    // One face before the camera, as OMORI's own (the user's, 2026-12-12: "no puede ser simplemente una cara?").
                    SkyBox.face(sky, buffers, texture, event.getCamera(), event.getProjectionMatrix(), dx, dy);
                }
            }
            return;
        }
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL && sequence != null) {
            // (Its darkness over all there is, and then what has a light of its own: the RED HANDS, STRANGER hung in the church.)
            renderOverlay(sequence);
            PoseStack view = new PoseStack();
            view.mulPose(event.getModelViewMatrix());
            if (com.omori.omorimod.client.stranger.HungStranger.there()) {
                com.omori.omorimod.client.stranger.HungStranger.draw(view, buffers, event.getCamera().getPosition(), event.getFrustum());
            }
            drawHands(view, buffers, event.getCamera().getPosition(), sequence);
            return;
        }
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        if (sequence != null) {
            int map = sequence.map();
            BlackSpaceProgress progress = BlackSpace.clientProgress;
            long now = Util.getMillis();
            drawEvents(pose, buffers, camera, sequence, now);
            drawFollower(pose, buffers, camera, sequence, now);
            BlackSpaceScene.draw(pose, buffers, camera, sequence);
            VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(SHEET));
            // (Not one given by someone there: the BUTLER's.)
            Vec3 key = BlackSpace.keyThere(progress, sequence) && !sequence.keyGiven() ? BlackSpace.tileCentre(map, sequence.key())
                    : droppedKey(map);
            if (key == null && map == com.omori.omorimod.crawler.CrawlerFight.MAP) {
                key = com.omori.omorimod.client.crawler.CrawlerClient.key();
            }
            Vec3 lies = key;
            if (key != null) {
                int step = new int[]{0, 1, 2, 1}[(int) (now / KEY_MS % 4)];
                standing(pose, camera, lies, () -> CutOutSprites.draw(consumer, pose, SHEET,
                        (int) SHEET_W, (int) SHEET_H, (KEY_COLUMN + step) * (int) FRAME, KEY_ROW * (int) FRAME, (int) FRAME, (int) FRAME, 2, 0xFFFFFFFF));
            }
            buffers.endBatch(RenderType.entityCutoutNoCull(SHEET));
        } else {
            // (A ride's map, no sequence's own: RAFT STUMP.)
            BlackSpaceScene.drawRide(pose, buffers, camera, Headspace.mapAt(mc.player.getX(), mc.player.getY(), mc.player.getZ()));
        }
        drawClosingDoors(pose, buffers, camera);
        buffers.endBatch();
    }

    /**
     * The RED HANDS, once the sequence's key is had: with a light of their own, never darkened, neither by the place's fog
     * nor by what is laid over it (the user, 2026-12-24: "haz que las manos rojas que sirven como teleports sean brillantes y
     * no se puedan oscurecer"): drawn after all of it, as they are. Nothing round them (the user, 2026-12-31: "ahora tienen
     * como un glow rojo que no deberian tener, simplemente deberian verse como si no fueran afectadas por la oscuridad y
     * estubieran iluminadas en todo el rato").
     */
    private static void drawHands(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera, BlackSpaceSequence sequence) {
        if (Minecraft.getInstance().player == null || !BlackSpace.handsCome(Minecraft.getInstance().player, sequence)) {
            return;
        }
        long now = Util.getMillis();
        int step = new int[]{0, 1, 2, 1}[(int) (now / HANDS_MS % 4)];
        RenderType type = BrightTypes.bright(SHEET);
        VertexConsumer consumer = buffers.getBuffer(type);
        for (int[] hand : sequence.hands()) {
            // Reaching out at whoever looks: the drawing with its hand up (row 3), one layer, laid level just over
            // the floor, its hand forward, towards the camera.
            standing(pose, camera, BlackSpace.tileCentre(sequence.map(), hand), () -> {
                pose.translate(0, HANDS_HEIGHT_PX, -FRAME / 2);
                pose.mulPose(Axis.XP.rotationDegrees(90));
                CutOutSprites.draw(consumer, pose, SHEET, (int) SHEET_W, (int) SHEET_H, (HANDS_COLUMN + step) * (int) FRAME,
                        HANDS_UP * (int) FRAME, (int) FRAME, (int) FRAME, 1, 0xFFFFFFFF);
            });
        }
        buffers.endBatch(type);
    }

    /**
     * Something standing on the floor at {@code at}: turned to the camera (round its upright), one unit a pixel of a
     * 16 px a block drawing.
     */
    private static void standing(PoseStack pose, Vec3 camera, Vec3 at, Runnable draw) {
        pose.pushPose();
        pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
        Vec3 toCamera = camera.subtract(at);
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(toCamera.x, toCamera.z)));
        float pixel = 1 / PIXELS_PER_BLOCK;
        pose.scale(pixel, pixel, pixel);
        draw.run();
        pose.popPose();
    }

    /** Something flat against a wall that faces south, its foot's middle at {@code at}: as drawn, not turned to anyone. */
    private static void against(PoseStack pose, Vec3 camera, Vec3 at, Runnable draw) {
        pose.pushPose();
        pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
        float pixel = 1 / PIXELS_PER_BLOCK;
        pose.scale(pixel, pixel, pixel);
        draw.run();
        pose.popPose();
    }

    /**
     * Its events' drawings, standing where they are, stepping through their frames if they do; once used, what they are
     * after (or gone, maybe fading away); those that fade away as OMORI comes near doing so.
     */
    private static void drawEvents(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera, BlackSpaceSequence sequence, long now) {
        Minecraft mc = Minecraft.getInstance();
        int map = sequence.map();
        int order = -1;
        HsMap tiles = Headspace.map(map);
        for (BlackSpaceSequence.Event event : sequence.events()) {
            order++;
            if (com.omori.omorimod.client.melon.MelonClient.taken(map, event.x(), event.y())) {
                // (The melon the mimic is of.)
                continue;
            }
            if (tiles.later(event.x(), event.y())) {
                // (What only comes there later in OMORI's story: the RED HANDS that come to be steps, BASIL inside SOMETHING.)
                continue;
            }
            BlackSpaceSequence.Sprite sprite = event.sprite();
            // (Drawn see-through: TIME's light, over its phone.)
            float alpha = event.opacity() / 255F;
            boolean flat = event.below();
            Long switchedAt = SWITCHED_AT.get(event.key(map));
            if (switchedAt != null && switchedAt == PENDING && mc.screen == null) {
                SWITCHED_AT.put(event.key(map), switchedAt = Util.getMillis());
            }
            boolean followed = event.follows() > 0 || event.key(map).equals(followKey);
            if (switchedAt != null && followed && (switchedAt != PENDING || followKey != null && followSince != PENDING)) {
                // (With OMORI now: see drawFollower.)
                continue;
            }
            if (event.withKey() != null && BlackSpace.clientProgress.keyFound(sequence.index())) {
                // As it is with the BLACK KEY picked up (gone, or another drawing), fading away once used.
                sprite = event.withKey().sprite();
                String usedKey = event.key(map, BlackSpaceSequence.KEYED_STAGE);
                Long usedAt = SWITCHED_AT.get(usedKey);
                if (usedAt != null && usedAt == PENDING && mc.screen == null) {
                    SWITCHED_AT.put(usedKey, usedAt = Util.getMillis());
                }
                if (usedAt != null && usedAt != PENDING) {
                    if (usedAt == 0 || Util.getMillis() - usedAt >= FADE_MS) {
                        continue;
                    }
                    alpha = 1 - (Util.getMillis() - usedAt) / (float) FADE_MS;
                }
            } else if (switchedAt != null && switchedAt != PENDING && event.after() != null) {
                BlackSpaceSequence.After after = event.after().stage(stage(map, event, mc.screen == null));
                if (map == com.omori.omorimod.twoside.MirrorFight.MAP) {
                    // (A mirror: OMORI? coming out of the last; else what is left of it, laid there by BrokenMirrors.)
                    sprite = com.omori.omorimod.client.twoside.BrokenMirrors.coming(event);
                    if (sprite == null) {
                        continue;
                    }
                } else if (after.sprite() != null) {
                    sprite = after.sprite();
                    flat |= after.below();
                } else if (event.fade() && switchedAt > 0 && Util.getMillis() - switchedAt < FADE_MS) {
                    alpha = 1 - (Util.getMillis() - switchedAt) / (float) FADE_MS;
                } else {
                    continue;
                }
            }
            if (sprite == null || BlackSpaceScene.hides(sequence, event.name())) {
                // (Nothing to see, or one of its scene's: PLAYGROUND's friends.)
                continue;
            }
            if (sprite.sheet().equals(BasilSomethingWall.SHEET) && com.omori.omorimod.client.stranger.HungStranger.there()) {
                // (STRANGER beaten: it and the SOMETHING of the fight, where BASIL's was.)
                continue;
            }
            if (event.vanish() > 0 && mc.player != null) {
                // (OMORI's Activation Square: within so many tiles each way.)
                double tx = Headspace.tileX(map, mc.player.getX()), ty = Headspace.tileY(map, mc.player.getZ());
                if (Math.max(Math.abs(tx - event.x() - 0.5), Math.abs(ty - event.y() - 0.5)) <= event.vanish()) {
                    VANISHING.putIfAbsent(event.key(map), Util.getMillis());
                }
                Long since = VANISHING.get(event.key(map));
                if (since != null) {
                    alpha = Math.min(alpha, 1 - (Util.getMillis() - since) / (float) FADE_MS);
                }
            }
            if (alpha <= 0) {
                continue;
            }
            // (On what is built there: the stoop before the church's doors. Off its tile as OMORI draws it: so far east,
            // so far down the screen, which on the ground is south.)
            float[] shift = tiles.shift(event.x(), event.y());
            float east = shift == null ? 0 : shift[0], down = shift == null ? 0 : shift[1];
            Vec3 at = BlackSpace.tileCentre(map, new int[]{event.x(), event.y()}).add(east, tiles.raised(event.x(), event.y()), down);
            if (tiles.hollow && tiles.level(event.x(), event.y()) == 0 && tiles.cell(event.x(), event.y()) == '#') {
                // (Over nothing, just behind a deck OMORI draws it with: at that deck's height, not on the ground far below:
                // the wings by CONSTRUCTION IN THE LAKE's first one.)
                at = at.add(0, 2 * Math.max(tiles.level(event.x(), event.y() + 1), tiles.level(event.x(), event.y() + 2)), 0);
            }
            HsMap.Thing stump = stumpUnder(map, event);
            if (stump != null) {
                // (FOREST OF STUMPS' SOMETHING: floating over its stump, the user's "que something este flotando encima del stump".)
                HsWorld.Placement place = HsWorld.placement(map);
                at = new Vec3(place.blockX(0) + (stump.left() + stump.w() / 2.0) / PIXELS_PER_BLOCK,
                        at.y + stump.h() / PIXELS_PER_BLOCK + STUMP_OVER + 0.1 * Math.sin(now / 620.0), place.blockZ(0) + stump.planeZ() / PIXELS_PER_BLOCK);
            }
            // (SPIDER's web, between its two trees whoever looks: the user's "lockear la telaraña de los arboles".)
            boolean strung = event.name().equals("omoriWeb");
            boolean hung = strung || tiles.onWall(event.x(), event.y());
            if (hung && !strung) {
                // Up its wall (the CHURCH OF SOMETHING's far one), where OMORI draws it: flat against it, a character's six
                // pixels over its tile's foot (and as far down the wall as OMORI draws it down the screen); what OMORI draws
                // below the rest nearest the wall, what is seen through over them, each a hair before the one before.
                HsWorld.Placement place = HsWorld.placement(map);
                at = new Vec3(place.blockX(event.x()) + 1 + east, place.y() + 1 + tiles.wallBase(event.y()) + 6 / PIXELS_PER_BLOCK - down,
                        place.blockZ(0) + tiles.wallZ() + 0.04 + (flat ? 0 : 0.07) + (event.opacity() < 255 ? 0.07 : 0) + order * 0.001);
            }
            if (CloudGuide.is(sequence, event)) {
                // (Going before OMORI, once it has said "Follow the cloud!": crying, its arms up, as OMORI's goes; or standing.)
                at = CloudGuide.now(switchedAt != null && switchedAt != PENDING);
                sprite = CloudGuide.going() && event.after() != null ? event.after().sprite() : event.sprite();
            }
            if (event.chase() != null) {
                // (Chasing OMORI: there only once so many of those are used.)
                at = chaser(mc, sequence, event, at);
                if (at == null) {
                    continue;
                }
            }
            if (event.opacity() < 255 && !hung) {
                // (A little towards the camera: over what stands where it is, the phone, not in it.)
                at = at.add(camera.subtract(at).multiply(1, 0, 1).normalize().scale(0.3));
            }
            if (at.distanceToSqr(camera) > EVENTS_DISTANCE * EVENTS_DISTANCE) {
                continue;
            }
            BlackSpaceSequence.Sprite drawn = sprite;
            long stepMs = CloudGuide.is(sequence, event) ? CloudGuide.stepMs() : STEP_MS;
            int frame = drawn.step() && drawn.frames().length > 1
                    ? new int[]{0, 1, 2, 1}[(int) (now / stepMs % 4)] % drawn.frames().length
                    : Mth.clamp(drawn.pattern(), 0, drawn.frames().length - 1);
            ResourceLocation texture = OmoriSprites.rl("textures/blackspace/characters/" + drawn.sheet() + ".png");
            // (On a wall, with whatever of it is drawn see-through: the light over SOMETHING, fading down.)
            RenderType type = alpha < 1 || hung ? RenderType.entityTranslucent(texture) : RenderType.entityCutoutNoCull(texture);
            VertexConsumer consumer = buffers.getBuffer(type);
            int[] uv = drawn.frames()[frame];
            int color = Math.round(alpha * 255) << 24 | 0xFFFFFF;
            HsMap.Thing table = tableUnder(map, event);
            boolean lies = flat;
            float torn = map == com.omori.omorimod.twoside.MirrorFight.MAP ? com.omori.omorimod.client.twoside.BrokenMirrors.torn(event) : 0;
            // (BASIL's SOMETHING on the church's wall: moving, not one still frame.)
            Vec3 foot = at;
            Runnable draw = hung && drawn.sheet().equals(BasilSomethingWall.SHEET)
                    ? () -> BasilSomethingWall.draw(consumer, pose, foot, drawn.sw(), drawn.sh(), color, now)
                    : torn > 0 ? () -> com.omori.omorimod.client.twoside.BrokenMirrors.tear(consumer, pose, texture, drawn, uv, torn)
                    : () -> CutOutSprites.draw(consumer, pose, texture, drawn.sw(), drawn.sh(), uv[0], uv[1],
                    drawn.fw(), drawn.fh(), lies || table != null || hung ? 1 : 2, color);
            if (hung) {
                against(pose, camera, at, draw);
            } else if (table != null) {
                // (On a table: lying in the middle of its top (over its thickness), MEWO.)
                HsWorld.Placement place = HsWorld.placement(map);
                Vec3 middle = new Vec3(place.blockX(0) + (table.left() + table.w() / 2F) / PIXELS_PER_BLOCK, at.y,
                        place.blockZ(0) + (table.planeZ() - table.tableTopRows() / 2F) / PIXELS_PER_BLOCK);
                lying(pose, camera, middle.add(0, table.tableTop(), 0), drawn.fh(), draw);
            } else if (flat) {
                lying(pose, camera, at, drawn.fh(), draw);
            } else {
                standing(pose, camera, at, draw);
            }
            buffers.endBatch(type);
        }
    }

    /** How far over its stump SOMETHING floats (blocks). */
    private static final double STUMP_OVER = 0.3;

    /** The stump one of FOREST OF STUMPS' SOMETHINGS stands on the tile of, or null. */
    @javax.annotation.Nullable
    private static HsMap.Thing stumpUnder(int map, BlackSpaceSequence.Event event) {
        if (map != 454 || !event.name().equals("Something")) {
            return null;
        }
        for (HsMap.Thing thing : Headspace.map(map).things) {
            if (!thing.decor() && thing.h() < 32 && Math.floorDiv(thing.left() + thing.w() / 2, 32) == event.x() && Math.floorDiv(thing.planeZ(), 32) == event.y()) {
                return thing;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- TWOSIDE's MARI

    /** Where what chases OMORI is (null: not there yet), and since when it lunges (ms; NONE: waiting), from where to where. */
    @javax.annotation.Nullable
    private static Vec3 chaserAt, lungeFrom, lungeTo;
    private static long lungeSince = NONE, chasedAt;
    private static boolean chasing;
    /** It stops this near OMORI (blocks: a tile and a little), standing in the way as OMORI's characters do. */
    private static final double CHASER_STOPS = 1.6;

    /**
     * Where what chases OMORI is now (OMORI's "move toward player"), or null while fewer of the events it waits for are
     * used than it needs: standing where it is till OMORI comes within its Activation Square, then (its sound) lunging so
     * many tiles at OMORI, fast, and from then on following OMORI, slowly, never through what stands in the way.
     */
    @javax.annotation.Nullable
    private static Vec3 chaser(Minecraft mc, BlackSpaceSequence sequence, BlackSpaceSequence.Event event, Vec3 home) {
        BlackSpaceSequence.Chase chase = event.chase();
        int used = 0;
        for (int[] tile : chase.after()) {
            for (BlackSpaceSequence.Event e : sequence.events()) {
                if (e.x() == tile[0] && e.y() == tile[1] && SWITCHED_AT.containsKey(e.key(sequence.map()))) {
                    used++;
                    break;
                }
            }
        }
        if (used < chase.many() || mc.player == null) {
            return null;
        }
        if (sequence.map() == com.omori.omorimod.twoside.MirrorFight.MAP && droppedKey(sequence.map()) == null
                && !BlackSpace.clientProgress.keyFound(sequence.index())) {
            // (Not while OMORI? is to be beaten there.)
            return null;
        }
        long now = Util.getMillis();
        if (chaserAt == null) {
            chaserAt = home;
            chasedAt = now;
        }
        Vec3 omori = mc.player.position();
        if (!chasing && lungeSince == NONE) {
            double tx = Headspace.tileX(sequence.map(), omori.x), ty = Headspace.tileY(sequence.map(), omori.z);
            if (Math.max(Math.abs(tx - event.x() - 0.5), Math.abs(ty - event.y() - 0.5)) <= chase.near()) {
                if (chase.sound() != null) {
                    mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                            net.minecraft.sounds.SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID,
                                    "blackspace.se." + chase.sound().name())), chase.sound().pitch() / 100F, chase.sound().volume() / 100F));
                }
                Vec3 toward = omori.subtract(chaserAt).multiply(1, 0, 1);
                double far = Math.min(chase.lunge() * 2.0, Math.max(0, toward.length() - CHASER_STOPS));
                lungeFrom = chaserAt;
                lungeTo = walkable(mc, chaserAt, toward.normalize().scale(far));
                lungeSince = now;
            }
            chasedAt = now;
            return chaserAt;
        }
        if (!chasing) {
            double ms = lungeFrom.distanceTo(lungeTo) / BlackSpaceSequence.Chase.blocksPerSecond(chase.lungeSpeed()) * 1000;
            float t = ms <= 0 ? 1 : (float) Mth.clamp((now - lungeSince) / ms, 0, 1);
            chaserAt = lungeFrom.lerp(lungeTo, t);
            if (t >= 1) {
                chasing = true;
            }
            chasedAt = now;
            return chaserAt;
        }
        // Following, at its own pace.
        double step = BlackSpaceSequence.Chase.blocksPerSecond(chase.speed()) * Math.min(now - chasedAt, 100) / 1000.0;
        chasedAt = now;
        Vec3 toward = omori.subtract(chaserAt).multiply(1, 0, 1);
        if (toward.length() > CHASER_STOPS) {
            chaserAt = walkable(mc, chaserAt, toward.normalize().scale(Math.min(step, toward.length() - CHASER_STOPS)));
        }
        return chaserAt;
    }

    /** From {@code at} by {@code by}, or as far along one way of it as the floor lets (never into a wall), or staying. */
    private static Vec3 walkable(Minecraft mc, Vec3 at, Vec3 by) {
        for (Vec3 move : new Vec3[]{by, new Vec3(by.x, 0, 0), new Vec3(0, 0, by.z)}) {
            Vec3 to = at.add(move);
            if (move.lengthSqr() > 0 && open(mc, to)) {
                return to;
            }
        }
        return at;
    }

    /** Whether nothing stands where something half a block wide would (its feet and above). */
    private static boolean open(Minecraft mc, Vec3 at) {
        for (double dx : new double[]{-0.3, 0.3}) {
            for (double dz : new double[]{-0.3, 0.3}) {
                net.minecraft.core.BlockPos pos = net.minecraft.core.BlockPos.containing(at.x + dx, at.y + 0.5, at.z + dz);
                if (!mc.level.getBlockState(pos).getCollisionShape(mc.level, pos).isEmpty()) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Back as before anything chased OMORI (coming into a sequence). */
    private static void chaserGone() {
        chaserAt = null;
        lungeSince = NONE;
        chasing = false;
    }

    /** For tests: where what chases OMORI is (null: not there), and whether it is following now (lunged). */
    @javax.annotation.Nullable
    public static Vec3 chaserAt() {
        return chaserAt;
    }

    public static boolean chasing() {
        return chasing;
    }

    /** The table an event is on, or null. */
    @javax.annotation.Nullable
    private static HsMap.Thing tableUnder(int map, BlackSpaceSequence.Event event) {
        float px = event.x() * 32 + 16, pz = event.y() * 32 + 16;
        for (var thing : Headspace.map(map).things) {
            if (thing.table() && px >= thing.left() && px <= thing.left() + thing.w()
                    && pz >= thing.planeZ() - thing.tableTopRows() && pz <= thing.planeZ()) {
                return thing;
            }
        }
        return null;
    }

    /** Something lying on the floor at {@code at} (centred there, its top to the north), h pixels high. */
    private static void lying(PoseStack pose, Vec3 camera, Vec3 at, int h, Runnable draw) {
        pose.pushPose();
        pose.translate(at.x - camera.x, at.y - camera.y + 0.02, at.z - camera.z);
        float pixel = 1 / PIXELS_PER_BLOCK;
        pose.scale(pixel, pixel, pixel);
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        pose.translate(0, -h / 2F, 0);
        draw.run();
        pose.popPose();
    }

    /**
     * What goes along with OMORI (SOMETHING): once what it said is over, the screen black a moment, then it walks
     * behind OMORI along where OMORI went, stepping while it moves; gone once OMORI is off that map.
     */
    private static void drawFollower(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera, BlackSpaceSequence sequence, long now) {
        Minecraft mc = Minecraft.getInstance();
        if (followKey == null || mc.player == null) {
            return;
        }
        if (sequence.map() != followMap) {
            followKey = null;
            return;
        }
        if (BlackSpaceScene.ownsFollower(sequence.map())) {
            // (In its scene now: see BlackSpaceScene.)
            return;
        }
        BlackSpaceSequence.Event event = null;
        for (BlackSpaceSequence.Event e : sequence.events()) {
            if (e.key(sequence.map()).equals(followKey)) {
                event = e;
            }
        }
        if (event == null || event.sprite() == null && event.follower() == null) {
            return;
        }
        if (followSince == PENDING) {
            if (mc.screen != null) {
                return;
            }
            followSince = Util.getMillis() - (followBlack ? 0 : BLACK_IN_MS);
            if (followBlack) {
                blackSince = followSince;
            }
            TRAIL.add(BlackSpace.tileCentre(sequence.map(), new int[]{event.x(), event.y()}));
        }
        if (Util.getMillis() - followSince < BLACK_IN_MS) {
            return;
        }
        Vec3 feet = mc.player.position();
        if (followStays && lastFollowAt != null) {
            // (Left behind: where it was, no longer following.)
            feet = lastFollowAt;
            TRAIL.clear();
            TRAIL.add(lastFollowAt);
        }
        if (TRAIL.isEmpty() || TRAIL.getLast().distanceTo(feet) > 0.2) {
            TRAIL.add(feet);
            while (TRAIL.size() > 64) {
                TRAIL.removeFirst();
            }
        }
        // FOLLOW_GAP back along the trail from OMORI.
        Vec3 at = TRAIL.getFirst(), ahead = feet;
        double left = FOLLOW_GAP;
        var back = TRAIL.descendingIterator();
        while (back.hasNext()) {
            Vec3 p = back.next();
            double d = p.distanceTo(ahead);
            if (d >= left) {
                at = ahead.add(p.subtract(ahead).scale(left / d));
                break;
            }
            left -= d;
            ahead = p;
            at = p;
        }
        if (lastFollowAt == null || lastFollowAt.distanceTo(at) > 0.01) {
            followMoved = Util.getMillis();
        }
        lastFollowAt = at;
        Vec3 standsAt = new Vec3(at.x, Math.floor(at.y + 0.01), at.z);
        BlackSpaceSequence.Sprite sprite = event.follower() != null ? event.follower() : event.sprite();
        BlackSpaceSequence.Spider spider = sequence.spider();
        float alpha = 1;
        if (spider != null && spider.eaten() != null && eatenAt != NONE) {
            if (eatenAt == PENDING && mc.screen == null && SAID.isEmpty()) {
                eatenAt = Util.getMillis() + EATEN_WAIT_MS;
            } else if (eatenAt != PENDING && Util.getMillis() >= eatenAt && !eatenHeard) {
                eaten(mc, sequence, spider.eaten());
            }
            if (eatenAt != PENDING && Util.getMillis() >= eatenAt) {
                if (!drawEaten(pose, buffers, camera, standsAt, spider.eaten(), Util.getMillis() - eatenAt)) {
                    return;
                }
                alpha = 1 - (Util.getMillis() - eatenAt) / (float) EATEN_FADE_MS;
            }
        }
        if (alpha <= 0) {
            return;
        }
        int frame = Util.getMillis() - followMoved < 250 && sprite.frames().length > 1
                ? new int[]{0, 1, 2, 1}[(int) (now / STEP_MS % 4)] % sprite.frames().length
                : Mth.clamp(sprite.pattern(), 0, sprite.frames().length - 1);
        int[] uv = sprite.frames()[frame];
        standingFrame(pose, buffers, camera, standsAt, OmoriSprites.rl("textures/blackspace/characters/" + sprite.sheet() + ".png"),
                sprite.sw(), sprite.sh(), uv[0], uv[1] + lookingRound(mc) * sprite.fh(), sprite.fw(), sprite.fh(), 0, 0, 0, 2, false, alpha);
        if (spider != null && spiders > 0 && !spider.clinging().isEmpty() && (eatenAt == NONE || eatenAt == PENDING || Util.getMillis() < eatenAt)) {
            // The spiders on him: OMORI's animation (4 frames each) played on him again every 15 frames, centred on him.
            int[][] played = spider.clinging().get(Math.min(spiders, spider.clinging().size()) - 1);
            int f = (int) (Util.getMillis() % CLINGING_EVERY_MS / CLINGING_FRAME_MS);
            if (f < played.length) {
                int[] cell = played[f];
                standingFrame(pose, buffers, camera, standsAt, SPIDERS_STRIP, CLINGING_CELL * CLINGING_CELLS, CLINGING_CELL,
                        cell[0] * CLINGING_CELL, 0, CLINGING_CELL, CLINGING_CELL, cell[1], sprite.fh() / 2F - CLINGING_CELL / 2F - cell[2],
                        1.6F, 1, cell[3] == 1, 1);
            }
        }
    }

    /**
     * A frame of a picture standing at {@code feet} (turned to the camera), moved right, up and towards the camera
     * (pixels), this thick, maybe mirrored, so opaque.
     */
    private static void standingFrame(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera, Vec3 feet, ResourceLocation texture,
                                      int tw, int th, int u, int v, int w, int h, float right, float up, float toward, float depth,
                                      boolean mirrored, float alpha) {
        standingFrame(pose, buffers, camera, feet, texture, tw, th, u, v, w, h, right, up, toward, depth, mirrored, alpha, 1);
    }

    /** The same, so bright (1: as drawn; less: darker, OMORI's subtractive blend). */
    static void standingFrame(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera, Vec3 feet, ResourceLocation texture,
                              int tw, int th, int u, int v, int w, int h, float right, float up, float toward, float depth,
                              boolean mirrored, float alpha, float bright) {
        RenderType type = alpha < 1 ? RenderType.entityTranslucent(texture) : RenderType.entityCutoutNoCull(texture);
        VertexConsumer consumer = buffers.getBuffer(type);
        int grey = Math.round(Mth.clamp(bright, 0, 1) * 255);
        int color = Math.round(Mth.clamp(alpha, 0, 1) * 255) << 24 | grey << 16 | grey << 8 | grey;
        standing(pose, camera, feet, () -> {
            pose.translate(right, up, toward);
            if (mirrored) {
                pose.scale(-1, 1, 1);
            }
            CutOutSprites.draw(consumer, pose, texture, tw, th, u, v, w, h, depth, color);
        });
        buffers.endBatch(type);
    }

    // ---------------------------------------------------------------- SPIDER

    /** How many spiders are on BASIL (SPIDER); since when he is left behind (ms; PENDING: once what he says is over). */
    private static int spiders;
    private static long staySince = NONE;
    /** When the spiders eat him (ms; PENDING: once what he says is over), whether that was heard, and the map whose music is gone then. */
    private static long eatenAt = NONE;
    private static boolean eatenHeard;
    private static int silentMap = -1;
    /** The spiders on him: OMORI's animation's 10 cells (bs_spiders.png, cut down by Bs.java), 4 frames each, again every 15. */
    private static final ResourceLocation SPIDERS_STRIP = OmoriSprites.rl("textures/blackspace/characters/bs_spiders.png");
    private static final int CLINGING_CELL = 48, CLINGING_CELLS = 10, CLINGING_FRAME_MS = 67, CLINGING_EVERY_MS = 250;
    /** Left behind, looking round (OMORI's turn 180, wait 25 frames, 90 right, wait, 180, wait, toward OMORI). */
    private static final long TURN_MS = 417;
    /**
     * What he said over: a second (60 frames), then they eat him; his picture fading meanwhile, theirs once through its
     * frames (OMORI's fadeOut(7): 7 steps of opacity, a frame each and one more, about 15 frames).
     */
    private static final long EATEN_WAIT_MS = 1000, EATEN_FADE_MS = 250;
    /** The screen over SPIDER (OMORI's pictures): its darkness round the edges, the spider's legs (scale %, opacity, y). */
    private static final Moving DARK = new Moving(), LEGS_SCALE = new Moving(), LEGS_OPACITY = new Moving(), LEGS_Y = new Moving();
    private static final ResourceLocation DARK_OVERLAY = OmoriSprites.rl("textures/blackspace/pictures/dark_overlay.png"),
            LEGS = OmoriSprites.rl("textures/effect/fear_spiders.png");
    /** The legs (fear_spiders_effect, 1024 px; here 512) first twice as big at 320, 150 of OMORI's screen, then at 320, 210. */
    private static final float LEGS_SIZE = 1024, LEGS_FIRST_Y = 150, LEGS_Y_ON = 210, LEGS_FIRST_SCALE = 200;

    static {
        spidersGone();
    }

    /** A picture's value going from what it was to another over so long (OMORI's Move Picture). */
    private static final class Moving {
        private float from, to;
        private long since, ms;

        float now() {
            long t = Util.getMillis() - since;
            return ms <= 0 || t >= ms ? to : Mth.lerp(t / (float) ms, from, to);
        }

        void to(float value, long ms) {
            from = now();
            to = value;
            since = Util.getMillis();
            this.ms = ms;
        }

        void set(float value) {
            from = to = value;
            ms = 0;
        }
    }

    /** Back as it was before SPIDER (coming into a sequence). */
    private static void spidersGone() {
        spiders = 0;
        staySince = NONE;
        eatenAt = NONE;
        eatenHeard = false;
        silentMap = -1;
        DARK.set(0);
        LEGS_SCALE.set(LEGS_FIRST_SCALE);
        LEGS_OPACITY.set(0);
        LEGS_Y.set(LEGS_FIRST_Y);
    }

    /** One more spider on BASIL ({@code count} now), at that place of SPIDER's: the screen as it says, over its frames. */
    private static void spiders(int count, int place) {
        spiders = count;
        BlackSpaceSequence sequence = sequence();
        if (sequence == null || sequence.spider() == null || place >= sequence.spider().steps().size()) {
            return;
        }
        BlackSpaceSequence.SpiderStep step = sequence.spider().steps().get(place);
        long ms = step.frames() * 1000L / 60;
        if (step.dark() >= 0) {
            DARK.to(step.dark(), ms);
        }
        if (step.scale() >= 0) {
            LEGS_SCALE.to(step.scale(), ms);
            LEGS_Y.to(LEGS_Y_ON, ms);
        }
        if (step.opacity() >= 0) {
            LEGS_OPACITY.to(step.opacity(), ms);
        }
    }

    /** Which way BASIL looks, left behind (rows of his sheet: 0 down, 1 left, 2 right, 3 up). */
    private static int lookingRound(Minecraft mc) {
        if (staySince == PENDING && mc.screen == null) {
            staySince = Util.getMillis();
        }
        if (staySince == NONE || staySince == PENDING) {
            return 0;
        }
        int turn = (int) ((Util.getMillis() - staySince) / TURN_MS);
        return turn >= 1 && turn <= 3 ? new int[]{3, 2, 1}[turn - 1] : 0;
    }

    /** They eat him now: their sound, the music gone, the spider's legs grown away and the darkness gone. */
    private static void eaten(Minecraft mc, BlackSpaceSequence sequence, BlackSpaceSequence.Eaten eaten) {
        eatenHeard = true;
        if (eaten.sound() != null) {
            mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                    net.minecraft.sounds.SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID,
                            "blackspace.se." + eaten.sound().name())), eaten.sound().pitch() / 100F, eaten.sound().volume() / 100F));
        }
        silentMap = sequence.map();
        mc.getMusicManager().stopPlaying();
        // (OMORI's: the legs to 300 % and gone over 20 frames, the darkness gone over 30.)
        LEGS_SCALE.to(300, 333);
        LEGS_OPACITY.to(0, 333);
        DARK.to(0, 500);
    }

    /**
     * Them eating him {@code t} ms in: their frames over him (BS_BASIL's, each so many frames), then the last
     * fading. Whether anything of him is still there.
     */
    private static boolean drawEaten(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera, Vec3 feet,
                                     BlackSpaceSequence.Eaten eaten, long t) {
        BlackSpaceSequence.Sprite sprite = eaten.sprite();
        int[][] frames = sprite.frames();
        long shown = 0;
        int frame = frames.length - 1;
        for (int i = 0; i < frames.length - 1; i++) {
            shown += frames[i][2] * 1000L / 60;
            if (t < shown) {
                frame = i;
                break;
            }
        }
        long last = shown;
        float alpha = t < last ? 1 : 1 - (t - last) / (float) EATEN_FADE_MS;
        if (alpha <= 0) {
            return false;
        }
        standingFrame(pose, buffers, camera, feet, OmoriSprites.rl("textures/blackspace/characters/" + sprite.sheet() + ".png"),
                sprite.sw(), sprite.sh(), frames[frame][0], frames[frame][1], sprite.fw(), sprite.fh(), 0, 0, 1.5F, 1, false, alpha);
        return true;
    }

    /** For tests: how many spiders are on BASIL here, and whether they have eaten him (all of it over). */
    public static int spidersSeen() {
        return spiders;
    }

    public static boolean eatenSeen() {
        return eatenAt != NONE && eatenAt != PENDING && Util.getMillis() > eatenAt + 2000;
    }

    /** Whether the screen stays black (a ride over, till out of it). */
    private static boolean blackStays;

    /** The screen going black and staying so till OMORI is out of the sequences (a ride at its end). */
    static void blackOut() {
        blackSince = Util.getMillis();
        blackStays = true;
    }

    /** A scene's Fadeout / Fadein Screen: how black the screen was when it started, how black it goes, when, how long (ms). */
    private static float fadeFrom, fadeTo;
    private static long fadeSince = -1, fadeMs;

    /** The screen going black (out) or back from black, over so many ms (a scene's Fadeout / Fadein Screen). */
    static void fade(boolean out, long ms) {
        if (out) {
            fadesOut++;
        }
        fadeFrom = fadeNow();
        fadeTo = out ? 1 : 0;
        fadeSince = Util.getMillis();
        fadeMs = Math.max(1, ms);
    }

    /** How black a scene has the screen now (0 to 1). */
    public static float fadeNow() {
        if (fadeSince < 0) {
            return fadeTo;
        }
        float k = Mth.clamp((Util.getMillis() - fadeSince) / (float) fadeMs, 0, 1);
        return fadeFrom + (fadeTo - fadeFrom) * k;
    }

    /** For tests: how many times a scene has had the screen go black. */
    public static int fadesOut;

    /** For tests: whether a scene has the screen black (or going so). */
    public static boolean fadedOut() {
        return fadeTo > 0;
    }

    /** Whether nothing is being said, nor waiting to be. */
    static boolean quiet() {
        Minecraft mc = Minecraft.getInstance();
        return SAID.isEmpty() && !(mc.screen instanceof SceneScreen);
    }

    /** Lines said here (a scene's), as the server's are. */
    static void sayHere(List<String[]> lines) {
        said(lines.stream().map(l -> new com.omori.omorimod.network.DialoguePayload.Line(l[0], l[1])).toList(), java.util.Optional.empty());
    }

    /** Whether that event was used before OMORI came there this time. */
    static boolean wasSwitched(String key) {
        Long at = SWITCHED_AT.get(key);
        return at != null && at == 0;
    }

    /** How what goes along with OMORI there looks (its own follower picture, or its event's), or null. */
    @javax.annotation.Nullable
    static BlackSpaceSequence.Sprite followerLooks(BlackSpaceSequence sequence) {
        for (BlackSpaceSequence.Event e : sequence.events()) {
            if (e.key(sequence.map()).equals(followKey)) {
                return e.follower() != null ? e.follower() : e.sprite();
            }
        }
        return null;
    }

    /** For tests: whether the music is gone here (BASIL eaten). */
    public static boolean musicGone() {
        BlackSpaceSequence sequence = sequence();
        return sequence != null && sequence.map() == silentMap;
    }

    /** For tests: where what goes along with OMORI is (or was last), or null. */
    @javax.annotation.Nullable
    public static Vec3 followerAt() {
        return lastFollowAt;
    }

    /**
     * SPIDER's screen: the spider's legs (OMORI's fear_spiders_effect at its scale, centred at 320, y) under its
     * darkness round the edges (dark_overlay, 640 x 544 from 32 px above), on OMORI's 640 x 480 screen stretched over this
     * one.
     */
    private static void renderSpiderScreen(GuiGraphics graphics) {
        BlackSpaceSequence sequence = sequence();
        if (sequence == null || sequence.spider() == null) {
            return;
        }
        float legs = LEGS_OPACITY.now() / 255F, dark = DARK.now() / 255F;
        if (legs <= 0 && dark <= 0) {
            return;
        }
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        graphics.pose().pushPose();
        graphics.pose().scale(graphics.guiWidth() / 640F, graphics.guiHeight() / 480F, 1);
        if (legs > 0) {
            float size = LEGS_SIZE * LEGS_SCALE.now() / 100;
            graphics.setColor(1, 1, 1, legs);
            graphics.pose().pushPose();
            graphics.pose().translate(320 - size / 2, LEGS_Y.now() - size / 2, 0);
            graphics.pose().scale(size / 512, size / 512, 1);
            graphics.blit(LEGS, 0, 0, 0, 0, 512, 512, 512, 512);
            graphics.pose().popPose();
        }
        if (dark > 0) {
            graphics.setColor(1, 1, 1, dark);
            graphics.blit(DARK_OVERLAY, 0, -32, 0, 0, 640, 544, 640, 544);
        }
        graphics.pose().popPose();
        graphics.setColor(1, 1, 1, 1);
    }

    @javax.annotation.Nullable
    private static Vec3 lastFollowAt;
    /** The screen going black a moment (ms, or -1). */
    private static long blackSince = -1;
    /** CE 218's door: black (BLACK SPACE's), facing south, open, closing, then gone. */
    private static void drawClosingDoors(PoseStack pose, MultiBufferSource buffers, Vec3 camera) {
        long now = Util.getMillis();
        DOORS.removeIf(door -> now - door.since > DOOR_OPEN_MS + DOOR_CLOSING_MS + DOOR_FADE_MS);
        for (ClosingDoor door : DOORS) {
            long t = now - door.since;
            float angle = t < DOOR_OPEN_MS ? WhiteSpaceObjectRenderer.doorAngle(true, 1000)
                    : WhiteSpaceObjectRenderer.doorAngle(false, (t - DOOR_OPEN_MS) / 50F);
            float alpha = 1 - Mth.clamp((t - DOOR_OPEN_MS - DOOR_CLOSING_MS) / (float) DOOR_FADE_MS, 0, 1);
            pose.pushPose();
            pose.translate(door.at.x - camera.x, door.at.y - camera.y, door.at.z - camera.z);
            WhiteSpaceObjectRenderer.drawWhiteDoor(pose, buffers, angle, alpha, true);
            pose.popPose();
        }
    }

    /** For tests: how many closing doors are being shown. */
    public static int closingDoors() {
        return DOORS.size();
    }

    // ---------------------------------------------------------------- the screen

    static final ResourceLocation FLASH_LAYER = OmoriSprites.rl("black_space_flash");

    @EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {

        private Setup() {
        }

        @SubscribeEvent
        public static void registerEffects(RegisterDimensionSpecialEffectsEvent event) {
            init0();
            // WHITE SPACE's: no sky, clouds or rain; the fog (black, from its biome) is all there is.
            event.register(BlackSpace.LEVEL.location(), new WhiteSpaceEffects());
            // Its sequences: the same; their parallax is drawn all round (onRenderLevel).
            event.register(BlackSpace.SEQUENCES.location(), new WhiteSpaceEffects());
        }

        @SubscribeEvent
        public static void registerLayers(RegisterGuiLayersEvent event) {
            event.registerAboveAll(FLASH_LAYER, BlackSpaceClient::renderFlash);
        }
    }

    /**
     * A sequence's rain (RPG Maker's weather: power x 10 drops, each a white line 1 x 60 leaning a sixteenth of a turn,
     * falling 6 px a frame along it as it fades 6 a frame, born again once faint; the screen dimmed power x 6), on
     * OMORI's 640 x 480 screen stretched over this one.
     */
    private static final int RAIN_W = 640, RAIN_H = 480, DROP_LENGTH = 60;
    private static final float RAIN_LEAN = Mth.PI / 16;
    /** Its drops: x, y, opacity (0-255). */
    private static final List<float[]> DROPS = new ArrayList<>();
    private static long rainedAt;
    private static final java.util.Random RAIN_RANDOM = new java.util.Random();

    /** For tests: how many drops are falling now. */
    public static int raining() {
        return DROPS.size();
    }

    private static void renderRain(GuiGraphics graphics) {
        BlackSpaceSequence sequence = sequence();
        // (Or snow: flakes 9 px round, half as fast, fading half as fast: SNOWY HILL.)
        boolean snow = sequence != null && sequence.rain() <= 0 && sequence.snow() > 0;
        int power = sequence == null ? 0 : snow ? sequence.snow() : sequence.rain();
        if (power <= 0) {
            DROPS.clear();
            return;
        }
        float speed = snow ? 3 : 6;
        long now = Util.getMillis();
        int frames = DROPS.isEmpty() ? 0 : (int) Math.min(30, (now - rainedAt) * 60 / 1000);
        if (frames > 0 || DROPS.isEmpty()) {
            rainedAt = now;
        }
        while (DROPS.size() < power * 10) {
            DROPS.add(rebornDrop(new float[3]));
        }
        for (float[] drop : DROPS) {
            for (int f = 0; f < frames; f++) {
                drop[0] -= speed * Mth.sin(RAIN_LEAN);
                drop[1] += speed * Mth.cos(RAIN_LEAN);
                drop[2] -= speed;
                if (drop[2] < 40) {
                    rebornDrop(drop);
                }
            }
        }
        graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), Math.min(255, power * 6) << 24);
        float sx = graphics.guiWidth() / (float) RAIN_W, sy = graphics.guiHeight() / (float) RAIN_H;
        for (float[] drop : DROPS) {
            graphics.pose().pushPose();
            graphics.pose().scale(sx, sy, 1);
            graphics.pose().translate(drop[0], drop[1], 0);
            graphics.pose().mulPose(Axis.ZP.rotation(RAIN_LEAN));
            int color = Math.round(drop[2]) << 24 | 0xFFFFFF;
            if (snow) {
                // (A circle 9 px across.)
                for (int row = 0; row < 9; row++) {
                    int half = (int) Math.round(Math.sqrt(16.5 - (row - 4) * (row - 4)));
                    graphics.fill(4 - half, row, 5 + half, row + 1, color);
                }
            } else {
                graphics.fill(0, 0, 1, DROP_LENGTH, color);
            }
            graphics.pose().popPose();
        }
    }

    private static float[] rebornDrop(float[] drop) {
        drop[0] = RAIN_RANDOM.nextInt(RAIN_W + 100) - 100;
        drop[1] = RAIN_RANDOM.nextInt(RAIN_H + 200) - 200;
        drop[2] = 160 + RAIN_RANDOM.nextInt(60);
        return drop;
    }

    /**
     * What is shown over a sequence all the time (its picture: OMORI's 640 x 544 from 32 px above, stretched over this
     * screen) and the tint kept there (TWOSIDE's mirrors broken): over the level, under the RED HANDS.
     */
    private static void renderOverlay(BlackSpaceSequence sequence) {
        BlackSpaceSequence.Overlay overlay = sequence.overlay();
        boolean darkened = darken != null && sequence.map() == darkenMap;
        if (overlay == null && !darkened) {
            return;
        }
        // (Over the level alone, before the hand and the screen's things, so that what has a light of its own is drawn over it.)
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0, 640, 480, 0, -1000, 1000), com.mojang.blaze3d.vertex.VertexSorting.ORTHOGRAPHIC_Z);
        RenderSystem.getModelViewStack().pushMatrix().identity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        Matrix4f still = new Matrix4f();
        if (darkened) {
            float strength = (float) (Math.max(Math.abs(darken.x), Math.max(Math.abs(darken.y), Math.abs(darken.z))) / 255.0);
            // (Half as dark while OMORI? is fought there, to be seen.)
            strength *= com.omori.omorimod.client.twoside.BrokenMirrors.mirrorThere() ? 0.45F : 1;
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            BufferBuilder quad = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            int colour = Math.round(strength * 0.75F * 255) << 24 | Mth.clamp((int) (128 + darken.x / 2), 0, 255) << 16
                    | Mth.clamp((int) (128 + darken.y / 2), 0, 255) << 8 | Mth.clamp((int) (128 + darken.z / 2), 0, 255);
            for (float[] c : new float[][]{{0, 0}, {0, 480}, {640, 480}, {640, 0}}) {
                quad.addVertex(still, c[0], c[1], 0).setColor(colour);
            }
            BufferUploader.drawWithShader(quad.buildOrThrow());
        }
        if (overlay != null) {
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, OmoriSprites.rl("textures/blackspace/pictures/" + overlay.name() + ".png"));
            BufferBuilder quad = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            for (float[] c : new float[][]{{0, 0}, {0, 480}, {640, 480}, {640, 0}}) {
                quad.addVertex(still, c[0], c[1], 0).setUv(c[0] / 640, (c[1] + 32) / 544).setColor(1, 1, 1, overlay.opacity() / 255F);
            }
            BufferUploader.drawWithShader(quad.buildOrThrow());
        }
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.getModelViewStack().popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.restoreProjectionMatrix();
    }

    /** OMORI's own hand there, as dark as what is round it (the overlay is laid under it): from the hand on to the screen's things. */
    @SubscribeEvent
    public static void onRenderHand(net.neoforged.neoforge.client.event.RenderHandEvent event) {
        BlackSpaceSequence sequence = inSequence() ? sequence() : null;
        if (sequence == null) {
            return;
        }
        float left = sequence.overlay() == null ? 1 : HAND_UNDER_OVERLAY;
        if (darken != null && sequence.map() == darkenMap) {
            left *= 1 - 0.75F * (float) (Math.max(Math.abs(darken.x), Math.max(Math.abs(darken.y), Math.abs(darken.z))) / 255.0);
        }
        if (left < 1) {
            RenderSystem.setShaderColor(left, left, left, 1);
        }
    }

    @SubscribeEvent
    public static void onRenderGui(net.neoforged.neoforge.client.event.RenderGuiEvent.Pre event) {
        if (inSequence()) {
            RenderSystem.setShaderColor(1, 1, 1, 1);
        }
    }

    /** How lit OMORI's hand is under a sequence's dark overlay (its picture's dark, down on the right). */
    private static final float HAND_UNDER_OVERLAY = 0.45F;

    /** For tests: whether the screen is kept tinted there (TWOSIDE's mirrors). */
    public static boolean darkened() {
        return darken != null;
    }

    /** CE 219's white; an event's tint (Tint Screen to its tone over a second, then back at once). */
    private static void renderFlash(GuiGraphics graphics, DeltaTracker deltaTracker) {
        renderSpiderScreen(graphics);
        renderRain(graphics);
        if (blackStays && (inBlackSpace() || !inSequence())) {
            // (Out of the ride, back in the room: the screen black no more.)
            blackStays = false;
            blackSince = Util.getMillis() - BLACK_IN_MS - BLACK_HOLD_MS;
        }
        if (fadeTo > 0 && (inBlackSpace() || !inSequence())) {
            // (Out of the sequences, the scene's black with it.)
            fade(false, BLACK_OUT_MS);
        }
        float faded = fadeNow();
        if (faded > 0) {
            // (A scene's Fadeout Screen, as long as it lasts.)
            graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), Math.round(Mth.clamp(faded, 0, 1) * 255) << 24);
        }
        if (blackSince >= 0) {
            // (OMORI's Fadeout Screen, Fadein Screen.)
            long t = Util.getMillis() - blackSince;
            float a = t < BLACK_IN_MS ? t / (float) BLACK_IN_MS : t < BLACK_IN_MS + BLACK_HOLD_MS || blackStays ? 1
                    : 1 - (t - BLACK_IN_MS - BLACK_HOLD_MS) / (float) BLACK_OUT_MS;
            if (a <= 0 && t > BLACK_IN_MS) {
                blackSince = -1;
            } else {
                graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), Math.round(Mth.clamp(a, 0, 1) * 255) << 24);
            }
        }
        if (tintSince >= 0) {
            long t = Util.getMillis() - tintSince;
            if (t > TINT_IN_MS + TINT_HOLD_MS) {
                tintSince = -1;
            } else {
                // (A tone takes colour away: what is left of each, laid over darker as more is taken.)
                float k = Mth.clamp(t / (float) TINT_IN_MS, 0, 1);
                int r = Mth.clamp((int) (128 + tint.x / 2), 0, 255), g = Mth.clamp((int) (128 + tint.y / 2), 0, 255),
                        b = Mth.clamp((int) (128 + tint.z / 2), 0, 255);
                float strength = (float) (Math.max(Math.abs(tint.x), Math.max(Math.abs(tint.y), Math.abs(tint.z))) / 255.0);
                int alpha = Math.round(k * strength * 0.75F * 255);
                graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), alpha << 24 | r << 16 | g << 8 | b);
            }
        }
        if (flashSince < 0) {
            return;
        }
        long t = Util.getMillis() - flashSince;
        if (t > FLASH_HOLD_MS + FLASH_FADE_MS) {
            flashSince = -1;
            return;
        }
        float alpha = 1 - Mth.clamp((t - FLASH_HOLD_MS) / (float) FLASH_FADE_MS, 0, 1);
        graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), Math.round(alpha * 255) << 24 | 0xFFFFFF);
    }

    /** For tests: whether the screen is (still) white from the RED HANDS. */
    public static boolean flashing() {
        return flashSince >= 0;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        DOORS.clear();
        DROPPED_KEYS.clear();
        flashSince = -1;
        BlackSpace.clientProgress = BlackSpaceProgress.NEW;
    }
}
