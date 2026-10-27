package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.FoggyPier;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsMap;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.headspace.MariEntity;
import com.omori.omorimod.network.FoggyPierPayload;
import com.omori.omorimod.network.FoggyPierUnseenPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

/**
 * The FOGGY BRIDGE's pier with "Mari?" on the client (headspace/FoggyPier): how far the local player has come, so which of
 * the pier's walkways are there for it (its parts built with or without them: HeadspaceAnchorRenderer, HeadspaceGrounds;
 * the way back's door of smoke), coming back glitching in and out for a moment; the dark figure on the platform past the
 * pier's end (OMORI's $basil_shadow, as its event 5 shows it: its back to OMORI, turning, looking at it and fading away,
 * played by the beat "pier_figure", WhiteSpaceSceneScreen); and, come through the door with her, whether the door and its
 * walkway are out of OMORI's sight yet (off the screen or lost in the fog: told to the server, FoggyPierUnseenPayload).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class FoggyPierClient {

    private static FoggyPier.Stage stage = FoggyPier.Stage.NONE;
    /** The stage before, and since when (ms) the new one: walkways coming back show in and out a moment, glitching. */
    private static FoggyPier.Stage before = FoggyPier.Stage.NONE;
    private static long changedAt = Long.MIN_VALUE / 2;
    private static final long COMING_MS = 1400;
    /** The figure: OMORI's $basil_shadow (3 x 4 drawings of 30.67 x 32: its middle column), standing on the platform. */
    private static final ResourceLocation FIGURE = OmoriSprites.rl("textures/blackspace/characters/basil_shadow.png");
    private static final int FIGURE_W = 92, FIGURE_H = 128, FRAME_U = 31, FRAME_W = 30, FRAME_H = 32;
    /** Which way it faces (OMORI's: 2 down, 4 left, 6 right, 8 up: its back to OMORI); fading away since (ms; -1 not). */
    private static int figureDir = 8;
    private static long figureFadeAt = -1;
    /** OMORI's fadeOut(50): 50 frames. */
    public static final int FIGURE_FADE_FRAMES = 50;
    /** How far it can be seen through the fog: twice as far as the rest (a dark shape coming out of the white). */
    private static final float FIGURE_FOG = 2;
    /** Come through the door: how long (ticks) its way has been out of sight. */
    private static int unseen;
    private static final int UNSEEN_TICKS = 5;
    /** The camera's field of view now (degrees, up and down: ViewportEvent.ComputeFov). */
    private static double fov = 70;

    static {
        FoggyPierPayload.clientHandler = payload -> {
            FoggyPier.Stage[] all = FoggyPier.Stage.values();
            FoggyPier.Stage now = all[Mth.clamp(payload.stage(), 0, all.length - 1)];
            if (now != stage) {
                before = stage;
                stage = now;
                changedAt = Util.getMillis();
                if (comesBack()) {
                    comingNoise();
                }
            }
            if (now != FoggyPier.Stage.FOUND) {
                figureDir = 8;
                figureFadeAt = -1;
            }
        };
        FoggyPier.clientStage = entity -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) {
                return FoggyPier.Stage.NONE;
            }
            boolean ours = entity == mc.player || entity instanceof MariEntity mari && mc.player.getUUID().equals(mari.owner());
            return ours ? stage : FoggyPier.Stage.NONE;
        };
    }

    private FoggyPierClient() {
    }

    /** (Loads the class, so its handlers are set.) */
    public static void init0() {
    }

    /** How far the local player has come. */
    public static FoggyPier.Stage stage() {
        return stage;
    }

    /** Whether the stage now has walkways there that the one before didn't. */
    private static boolean comesBack() {
        for (FoggyPier.Piece piece : FoggyPier.Piece.values()) {
            if (before.hides(piece) && !stage.hides(piece)) return true;
        }
        return false;
    }

    /** The stage whose walkways show now: walkways coming back there and not, more and more there. */
    private static FoggyPier.Stage shown() {
        long since = Util.getMillis() - changedAt;
        if (since >= COMING_MS || !comesBack()) {
            return stage;
        }
        float p = since / (float) COMING_MS;
        return ForestGlitchTraces.roll(Util.getMillis() / 70 * 31 + 7) < 0.25F + 0.75F * p ? stage : before;
    }

    /** Their coming back's noise (her glitches'), at the walkways. */
    private static void comingNoise() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        HsWorld.Placement at = HsWorld.placement(FoggyPier.MAP);
        for (FoggyPier.Piece piece : FoggyPier.Piece.values()) {
            if (!before.hides(piece) || stage.hides(piece)) continue;
            double x = at.blockX(piece.x) + 1, z = (at.blockZ(piece.y0) + at.blockZ(piece.y1 + 1)) / 2.0;
            mc.level.playLocalSound(x, at.y() + 1.5, z, ModSounds.MARI_GLITCH.get(), SoundSource.BLOCKS, 0.7F, 0.9F, false);
            mc.level.playLocalSound(x, at.y() + 1.5, z, ModSounds.MARI_STATIC.get(), SoundSource.BLOCKS, 0.5F, 1, false);
        }
    }

    /** Which of the pier's walkways a part of map id (its tiles cx, cy and 15 more each way) is built without now (bit per Piece). */
    public static int variant(int map, int cx, int cy) {
        if (map != FoggyPier.MAP) {
            return 0;
        }
        FoggyPier.Stage shown = shown();
        int bits = 0;
        for (FoggyPier.Piece piece : FoggyPier.Piece.values()) {
            if (!shown.hides(piece)) continue;
            for (int[] copy : piece.patch()) {
                if (copy[2] >= cx && copy[2] < cx + Headspace.CHUNK && copy[3] >= cy && copy[3] < cy + Headspace.CHUNK) {
                    bits |= 1 << piece.ordinal();
                    break;
                }
            }
        }
        return bits;
    }

    /** Whether a way of map id is gone for the local player now (the pier's way back: its door of smoke not drawn). */
    static boolean hidesWay(int map, HsMap.Transfer way) {
        return map == FoggyPier.MAP && shown().hides(FoggyPier.Piece.WAY) && FoggyPier.Piece.WAY.has(way.x0(), way.y0());
    }

    /** For tests: whether the pier's way back (its door of smoke) is gone for the local player now. */
    public static boolean wayGoneForTests() {
        return Headspace.map(FoggyPier.MAP).transfers.stream().anyMatch(t -> "Bridge".equalsIgnoreCase(t.name()) && hidesWay(FoggyPier.MAP, t));
    }

    // ---------------------------------------------------------------- the figure

    /** Its feet: in the middle of its tile on the platform. */
    public static Vec3 figure() {
        HsWorld.Placement at = HsWorld.placement(FoggyPier.MAP);
        return new Vec3(at.blockX(FoggyPier.FIGURE_X) + 1, at.y() + 1 + 2 * Headspace.map(FoggyPier.MAP).level(FoggyPier.FIGURE_X, FoggyPier.FIGURE_Y),
                at.blockZ(FoggyPier.FIGURE_Y) + 1);
    }

    /** The end of the walkway on north (what "Mari?" sees in the fog), a little up. */
    public static Vec3 reachEnd() {
        HsWorld.Placement at = HsWorld.placement(FoggyPier.MAP);
        return new Vec3(at.blockX(FoggyPier.Piece.REACH.x) + 1, at.y() + 2, at.blockZ(FoggyPier.Piece.REACH.y0) + 1);
    }

    /** Turned (OMORI's direction). */
    static void figureTurn(int dir) {
        figureDir = dir;
    }

    /** Fading away from now. */
    static void figureFade() {
        figureFadeAt = Freeze.now();
    }

    /** For tests: which way it faces, and how much of it is there (0 to 1; 0 when it isn't drawn). */
    public static int figureDirForTests() {
        return figureDir;
    }

    public static float figureAlpha() {
        if (stage != FoggyPier.Stage.FOUND) {
            return 0;
        }
        if (figureFadeAt < 0) {
            return 1;
        }
        float ms = FIGURE_FADE_FRAMES * 1000 / 60F / WhiteSpaceSceneScreen.speed;
        return Mth.clamp(1 - (Freeze.now() - figureFadeAt) / ms, 0, 1);
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || mc.level == null || !Headspace.isIn(mc.level)) {
            return;
        }
        float alpha = figureAlpha();
        Vec3 camera = event.getCamera().getPosition(), feet = figure();
        if (alpha <= 0 || feet.distanceToSqr(camera) > 80 * 80) {
            return;
        }
        int row = switch (figureDir) {
            case 2 -> 0;
            case 4 -> 1;
            case 6 -> 2;
            default -> 3;
        };
        float start = RenderSystem.getShaderFogStart(), end = RenderSystem.getShaderFogEnd();
        RenderSystem.setShaderFogStart(start * FIGURE_FOG);
        RenderSystem.setShaderFogEnd(end * FIGURE_FOG);
        BlackSpaceClient.standingFrame(event.getPoseStack(), mc.renderBuffers().bufferSource(), camera, feet, FIGURE, FIGURE_W, FIGURE_H,
                FRAME_U, row * FRAME_H, FRAME_W, FRAME_H, 0, 0, 0, 2, false, alpha, 1);
        RenderSystem.setShaderFogStart(start);
        RenderSystem.setShaderFogEnd(end);
    }

    // ---------------------------------------------------------------- out of sight

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        if (event.usedConfiguredFov()) {
            fov = event.getFOV();
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (stage != FoggyPier.Stage.ARRIVED || mc.player == null || mc.level == null || !Headspace.isIn(mc.level) || mc.isPaused()
                || Headspace.mapAt(mc.player.getX(), mc.player.getY(), mc.player.getZ()) != FoggyPier.MAP) {
            unseen = 0;
            return;
        }
        if (waySeen(mc.gameRenderer.getMainCamera())) {
            unseen = 0;
        } else if (++unseen >= UNSEEN_TICKS && (unseen - UNSEEN_TICKS) % 10 == 0) {
            // (Again now and then while the server won't yet: "Mari?" on it.)
            PacketDistributor.sendToServer(new FoggyPierUnseenPayload());
        }
    }

    /** Whether any of the way back (its walkway, its door of smoke) is in the camera's sight: on the screen and nearer than the fog. */
    private static boolean waySeen(Camera camera) {
        HsWorld.Placement at = HsWorld.placement(FoggyPier.MAP);
        FoggyPier.Piece way = FoggyPier.Piece.WAY;
        Vec3 eye = camera.getPosition();
        Vector3f forward = camera.getLookVector(), up = camera.getUpVector(), left = camera.getLeftVector();
        Minecraft mc = Minecraft.getInstance();
        double tanY = Math.tan(Math.toRadians(fov / 2)) * 1.15;
        double tanX = tanY * mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight());
        float far = ForestFog.FAR + 1;
        // Its planks (a little wider than their column) from its first row to past its door, low and as high as the door.
        for (double x = at.blockX(way.x) - 0.5; x <= at.blockX(way.x) + 2.5; x += 1.5) {
            for (double z = at.blockZ(way.y0); z <= at.blockZ(way.y1 + 1); z += 1) {
                for (double y = at.y() + 1; y <= at.y() + 8; y += 3.5) {
                    double dx = x - eye.x, dy = y - eye.y, dz = z - eye.z;
                    if (dx * dx + dy * dy + dz * dz > far * far) continue;
                    double depth = dx * forward.x() + dy * forward.y() + dz * forward.z();
                    if (depth <= 0.05) continue;
                    double sideways = dx * left.x() + dy * left.y() + dz * left.z(), upwards = dx * up.x() + dy * up.y() + dz * up.z();
                    if (Math.abs(sideways) <= depth * tanX && Math.abs(upwards) <= depth * tanY) return true;
                }
            }
        }
        return false;
    }

    /** For tests: whether the way back is in sight now. */
    public static boolean waySeenForTests() {
        return waySeen(Minecraft.getInstance().gameRenderer.getMainCamera());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        stage = before = FoggyPier.Stage.NONE;
        changedAt = Long.MIN_VALUE / 2;
        figureDir = 8;
        figureFadeAt = -1;
        unseen = 0;
    }
}
