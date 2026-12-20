package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.BasilStage;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.Stranger;
import com.omori.omorimod.juice.JuiceUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * STRANGER in BASIL's house on the client (headspace/Stranger): OMORI's $basil_shadow standing there, for an OMORI that
 * has not met him yet, and while he speaks to it (the beat "stranger", ForestScenes); which way he faces, turning round
 * (each of his four drawings as the camera sees him: his back, his sides, his front), and fading away. No music in the
 * house while it is the first time in ({@link #silent}).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class StrangerClient {

    /** The same drawings as the figure on the pier (FoggyPierClient): 3 x 4 of 30.67 x 32, the middle column. */
    /** OMORI's $basil_shadow at 70 % (the user: "stranger estara a un 70% de opacidad"; tools/stranger/StrangerArt.java). */
    private static final ResourceLocation FIGURE = OmoriSprites.rl("textures/blackspace/characters/stranger.png");
    private static final int FIGURE_W = 92, FIGURE_H = 128, FRAME_U = 31, FRAME_W = 30, FRAME_H = 32;
    /** As the server has it (-1: not told yet: nobody there). */
    private static int state = -1;
    /** Being played: drawn whatever the state. */
    private static boolean inScene;
    /** Which way he faces (the game's yaw: 0 south, 90 west, 180 north), turning from one to another since then, over so long (ms). */
    private static float yawFrom = 180, yawTo = 180;
    private static long turnStart, turnMs = 1;
    /** Fading away since (ms; -1 not): a second and a half ("se transparenta y desaparece"). */
    private static long fadeAt = -1;
    public static final int FADE_FRAMES = 90;

    private StrangerClient() {
    }

    /** Told by the server ("fx:stranger:<state>", ForestStoryClient). */
    static void told(int now) {
        if (now == Stranger.UNMET && state != Stranger.UNMET && !inScene) {
            standBack();
        }
        state = now;
    }

    private static void standBack() {
        yawFrom = yawTo = 180;
        turnMs = 1;
        fadeAt = -1;
    }

    /** His scene begins: there, his back to the door. */
    static void begin() {
        inScene = true;
        standBack();
    }

    /** Over (or closed). */
    static void end() {
        inScene = false;
    }

    /** Turning to that way, over so many frames (OMORI's, 60 a second): the short way round, or {@code leftward} whichever it is. */
    static void turnTo(float yaw, int frames, boolean leftward) {
        float now = yaw();
        float by = Mth.wrapDegrees(yaw - now);
        if (leftward && by > 0) {
            by -= 360;
        }
        yawFrom = now;
        yawTo = now + by;
        turnStart = Freeze.now();
        turnMs = Math.max(1, (long) (frames * 1000 / 60F / SceneScreen.speed));
    }

    /** Turning to face a place, the short way round. */
    static void turnToward(Vec3 at, int frames) {
        Vec3 to = at.subtract(feet());
        turnTo((float) Math.toDegrees(Math.atan2(-to.x, to.z)), frames, false);
    }

    static void fade() {
        fadeAt = Freeze.now();
    }

    /** Which way he faces now. */
    static float yaw() {
        float t = Mth.clamp((Freeze.now() - turnStart) / (float) turnMs, 0, 1), ease = t * t * (3 - 2 * t);
        return Mth.lerp(ease, yawFrom, yawTo);
    }

    /** How much of him is there (0 to 1; 0 not drawn). */
    static float alpha() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!inScene && !(state == Stranger.UNMET && player != null && JuiceUtil.isOmori(player))) {
            return 0;
        }
        if (fadeAt < 0) {
            return 1;
        }
        float ms = FADE_FRAMES * 1000 / 60F / SceneScreen.speed;
        return Mth.clamp(1 - (Freeze.now() - fadeAt) / ms, 0, 1);
    }

    static Vec3 feet() {
        return Stranger.feet(BasilStage.seen());
    }

    /** No music: an OMORI in the house the first time (met or not yet). */
    public static boolean silent() {
        LocalPlayer player = Minecraft.getInstance().player;
        return (state == Stranger.UNMET || state == Stranger.MET || inScene) && player != null && JuiceUtil.isOmori(player)
                && Headspace.isIn(player.level()) && Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == Stranger.MAP;
    }

    /**
     * Which of his drawings the camera sees from {@code camera} (rows of the sheet: 0 his front, 1 facing left, 2 facing
     * right, 3 his back), as he faces {@code yaw}.
     */
    static int row(Vec3 camera, Vec3 feet, float yaw) {
        double fx = -Math.sin(Math.toRadians(yaw)), fz = Math.cos(Math.toRadians(yaw));
        Vec3 toCamera = camera.subtract(feet).multiply(1, 0, 1);
        if (toCamera.lengthSqr() < 1e-6) {
            return 0;
        }
        toCamera = toCamera.normalize();
        double facing = fx * toCamera.x + fz * toCamera.z;
        if (facing > Math.cos(Math.PI / 4)) {
            return 0;
        }
        if (facing < -Math.cos(Math.PI / 4)) {
            return 3;
        }
        // (The camera's right, looking at him: its look is -toCamera.)
        double rightX = toCamera.z, rightZ = -toCamera.x;
        return fx * rightX + fz * rightZ > 0 ? 2 : 1;
    }

    /** For tests: the drawing the camera sees now (-1: not drawn), and whether he is being played. */
    public static int rowForTests() {
        Minecraft mc = Minecraft.getInstance();
        return alpha() <= 0 ? -1 : row(mc.gameRenderer.getMainCamera().getPosition(), feet(), yaw());
    }

    public static boolean inSceneForTests() {
        return inScene;
    }

    public static int stateForTests() {
        return state;
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        // (After the house: its rooms are block entities, drawn after the entities; were he drawn first, his see-through
        // black would hide them and the sky would show through him.)
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || mc.level == null || !Headspace.isIn(mc.level)) {
            return;
        }
        float alpha = alpha();
        Vec3 camera = event.getCamera().getPosition(), feet = feet();
        if (alpha <= 0 || feet.distanceToSqr(camera) > 48 * 48) {
            return;
        }
        // (Always blended: he is a shadow at 70 %, what is behind him seen through him.)
        BlackSpaceClient.standingFrame(event.getPoseStack(), mc.renderBuffers().bufferSource(), camera, feet, FIGURE, FIGURE_W, FIGURE_H,
                FRAME_U, row(camera, feet, yaw()) * FRAME_H, FRAME_W, FRAME_H, 0, 0, 0, 2, false, Math.min(alpha, 0.999F), 1);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        state = -1;
        inScene = false;
        standBack();
    }
}
