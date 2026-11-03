package com.omori.omorimod.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.TvHouseEntity;
import com.omori.omorimod.network.TvStreamControlPayload;
import com.omori.omorimod.network.TvStreamPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * TV GIRL's TV's channels, the client's side (tvgirl/TvStream). YES to her offer (WhiteSpaceSceneScreen.tvGirlGameplay):
 * the camera glides up to her house's screen, until all of it is seen in its frame; there, a picture of it all is kept
 * (capture: held still from then on, the whole time her TV is on) and where its screen is in it; then her TV's menu on
 * that screen (TvStreamScreen), the server told (TvStreamControlPayload). On, meanwhile: the camera on whoever it shows
 * once they are there (their view drawn small into her screen, copied from the game's own each frame: feed), static
 * until then and as the channel changes; the game's HUD hidden (her TV shows theirs); the player's own body not drawn
 * while the camera isn't in its head; her TV, static on its screen, over the loading screen of a channel in another
 * dimension, her menu again once the world is there. Off: the camera back in the player's head, its mode as it was.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class TvStreamClient {

    private static final ResourceLocation STATIC = OmoriSprites.rl("textures/entity/tv_house/screen_static.png");
    private static final int STATIC_FRAMES = 4, STATIC_W = 48, STATIC_H = 32;
    /** Static at least this long as the channel changes (ms), then fading out (ms). */
    private static final long STATIC_MS = 450, FADE_MS = 250;
    /** Her house's screen in its model (its pixels: across, up; out of its front). */
    private static final float SCREEN_X0 = -24, SCREEN_X1 = 24, SCREEN_Y0 = 14, SCREEN_Y1 = 46, SCREEN_Z = 17;
    /** The picture of her house kept while it is on; what is seen through the camera, each frame, for her screen. */
    private static final ResourceLocation FROZEN = OmoriSprites.rl("dynamic/tv_stream_frozen"), FEED = OmoriSprites.rl("dynamic/tv_stream_feed");

    /** Her house looked into (its id), her scene still to end; -1: none. Whether the camera is gliding up to her screen. */
    private static int pending = -1;
    private static boolean zooming;
    /** Whether it is on; what the server last said it shows. */
    private static boolean on;
    @Nullable
    private static TvStreamPayload last;
    /** Whose channel it is (since when, ms); since when the camera is on them (ms; -1: not yet). */
    @Nullable
    private static UUID showing;
    private static long switchedAt, readyAt = -1;
    /** The camera mode before it was on (put back after). */
    @Nullable
    private static CameraType cameraBefore;
    /** The picture of her house to keep next frame; kept (its size); where her screen is in it (left, top, right, bottom: 0-1). */
    private static boolean capturing;
    @Nullable
    private static DynamicTexture frozen;
    private static int frozenW = 1, frozenH = 1;
    @Nullable
    private static float[] screen;
    /** What the camera sees, copied for her screen. */
    @Nullable
    private static TextureTarget feed;
    private static boolean feedRegistered;

    private TvStreamClient() {
    }

    /** The camera gliding up to her screen (YES): the player's own body not drawn meanwhile (the camera starts in its head). */
    static void zoom() {
        zooming = true;
    }

    /** Up to her screen: the picture of it all kept next frame (and where her screen is in it). */
    static void capture() {
        capturing = true;
    }

    /** Whether the picture of her house has been kept. */
    static boolean captured() {
        return !capturing && frozen != null && screen != null;
    }

    /** Her house's screen looked into (its id): her TV once her scene is over. */
    static void lookInto(int tv) {
        pending = tv;
    }

    /** Whether her TV is on (or about to be): the HUD hidden, her TV over everything. */
    public static boolean on() {
        return on || pending >= 0;
    }

    @Nullable
    static TvStreamPayload data() {
        return last;
    }

    /** Whom it shows (empty: no one yet). */
    static Optional<UUID> showing() {
        return Optional.ofNullable(showing);
    }

    public static void handle(TvStreamPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (!payload.on()) {
            off(mc);
            return;
        }
        on = true;
        UUID now = payload.watching().orElse(null);
        if (!Objects.equals(now, showing)) {
            if (showing != null) {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.MARI_STATIC.get(), 0.9F + (float) Math.random() * 0.2F, 0.5F));
            }
            showing = now;
            switchedAt = Util.getMillis();
            readyAt = -1;
        }
        last = payload;
    }

    /** Another channel (whose; empty: its own). */
    static void watch(Optional<UUID> who) {
        if (on && !who.equals(showing())) {
            PacketDistributor.sendToServer(TvStreamControlPayload.watch(who));
        }
    }

    /** Off, from here (Esc): at once, and the server told. */
    static void turnOff() {
        if (on) {
            PacketDistributor.sendToServer(TvStreamControlPayload.stop());
        }
        off(Minecraft.getInstance());
    }

    private static void off(Minecraft mc) {
        on = false;
        pending = -1;
        zooming = false;
        capturing = false;
        last = null;
        showing = null;
        if (mc.screen instanceof TvStreamScreen) {
            mc.setScreen(null);
        }
        if (mc.player != null && mc.getCameraEntity() != mc.player) {
            CameraFix.cameraOn(mc.player);
        }
        if (cameraBefore != null) {
            mc.options.setCameraType(cameraBefore);
            cameraBefore = null;
        }
        forget(mc);
    }

    /** The picture of her house let go. */
    private static void forget(Minecraft mc) {
        if (frozen != null) {
            mc.getTextureManager().release(FROZEN);
            frozen = null;
        }
        screen = null;
    }

    /** The camera mode: first person, second (in front of them), third (behind them). */
    static void camera(CameraType type) {
        Minecraft mc = Minecraft.getInstance();
        if (cameraBefore == null) {
            cameraBefore = mc.options.getCameraType();
        }
        mc.options.setCameraType(type);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        if (pending >= 0 && !(mc.screen instanceof WhiteSpaceSceneScreen)) {
            // Her scene over: her TV's menu on her screen.
            int tv = pending;
            pending = -1;
            zooming = false;
            on = true;
            last = null;
            showing = null;
            switchedAt = Util.getMillis();
            readyAt = -1;
            if (cameraBefore == null) {
                cameraBefore = mc.options.getCameraType();
            }
            mc.setScreen(new TvStreamScreen());
            PacketDistributor.sendToServer(TvStreamControlPayload.start(tv));
            return;
        }
        if (!on) {
            return;
        }
        if (mc.screen == null) {
            // (The world there again after a channel's loading screen: her menu again.)
            mc.setScreen(new TvStreamScreen());
        }
        // The camera on whoever it shows, once they are there.
        Entity seen = last == null ? null : mc.level.getEntity(last.camera());
        if (seen != null && mc.getCameraEntity() != seen) {
            CameraFix.cameraOn(seen);
        }
        if (seen != null && mc.getCameraEntity() == seen) {
            if (readyAt < 0) {
                readyAt = Util.getMillis();
            }
        } else {
            readyAt = -1;
        }
    }

    // ---------------------------------------------------------------- her house, kept; her screen in it

    /**
     * Up to her screen (capture): the level as drawn this frame (nothing over it yet) kept as a picture, and where her
     * screen is in it (its corners as the camera sees them).
     */
    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (!capturing || event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || mc.level == null) {
            return;
        }
        capturing = false;
        Vec3 camera = event.getCamera().getPosition();
        TvHouseEntity house = null;
        for (TvHouseEntity tv : mc.level.getEntitiesOfClass(TvHouseEntity.class, new AABB(camera, camera).inflate(24))) {
            if (house == null || tv.distanceToSqr(camera) < house.distanceToSqr(camera)) {
                house = tv;
            }
        }
        if (house == null) {
            return;
        }
        float[] at = {1, 1, 0, 0};
        float[][] corners = {{SCREEN_X0, SCREEN_Y0}, {SCREEN_X1, SCREEN_Y0}, {SCREEN_X1, SCREEN_Y1}, {SCREEN_X0, SCREEN_Y1}};
        Matrix4f view = event.getModelViewMatrix(), projection = event.getProjectionMatrix();
        for (float[] corner : corners) {
            Vec3 p = house.modelToWorld(new Vec3(corner[0], corner[1], SCREEN_Z));
            Vector4f v = new Vector4f((float) (p.x - camera.x), (float) (p.y - camera.y), (float) (p.z - camera.z), 1);
            view.transform(v);
            projection.transform(v);
            if (v.w <= 0) {
                return;
            }
            float x = (v.x / v.w + 1) / 2, y = (1 - v.y / v.w) / 2;
            at[0] = Math.min(at[0], x);
            at[1] = Math.min(at[1], y);
            at[2] = Math.max(at[2], x);
            at[3] = Math.max(at[3], y);
        }
        forget(mc);
        NativeImage picture = Screenshot.takeScreenshot(mc.getMainRenderTarget());
        frozenW = picture.getWidth();
        frozenH = picture.getHeight();
        frozen = new DynamicTexture(picture);
        mc.getTextureManager().register(FROZEN, frozen);
        screen = new float[]{Mth.clamp(at[0], 0, 1), Mth.clamp(at[1], 0, 1), Mth.clamp(at[2], 0, 1), Mth.clamp(at[3], 0, 1)};
    }

    /** Where her screen is now ({@code width} x {@code height}: the GUI's): left, top, right, bottom; none kept: most of it. */
    static float[] screen(int width, int height) {
        float[] s = screen != null && screen[2] - screen[0] > 0.1F && screen[3] - screen[1] > 0.1F ? screen : new float[]{0.12F, 0.1F, 0.88F, 0.9F};
        return new float[]{s[0] * width, s[1] * height, s[2] * width, s[3] * height};
    }

    /** Her house as kept, all over (none kept: dark). */
    static void drawHouse(GuiGraphics graphics, int width, int height) {
        if (frozen != null) {
            RenderSystem.disableBlend();
            graphics.blit(FROZEN, 0, 0, width, height, 0, 0, frozenW, frozenH, frozenW, frozenH);
        } else {
            graphics.fill(0, 0, width, height, 0xFF140820);
        }
    }

    /** Its texture there (FEED): what the camera saw this frame. */
    private static final class Feed extends AbstractTexture {
        @Override
        public void load(ResourceManager manager) {
        }

        @Override
        public int getId() {
            return feed != null ? feed.getColorTextureId() : super.getId();
        }
    }

    /** What the camera sees (the level as drawn this frame: nothing over it yet) copied, for her screen. */
    static void copyFeed() {
        Minecraft mc = Minecraft.getInstance();
        RenderTarget main = mc.getMainRenderTarget();
        if (feed == null || feed.width != main.width || feed.height != main.height) {
            if (feed != null) {
                feed.destroyBuffers();
            }
            feed = new TextureTarget(main.width, main.height, false, Minecraft.ON_OSX);
            feed.setFilterMode(GL11.GL_LINEAR);
            main.bindWrite(true);
        }
        if (!feedRegistered) {
            feedRegistered = true;
            mc.getTextureManager().register(FEED, new Feed());
        }
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, feed.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, feed.width, feed.height, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        main.bindWrite(true);
    }

    /**
     * What the camera sees, in that box (GUI), cropped to its proportions (her screen's: 3 by 2), its rows torn aside now
     * and then (an old television's tracking).
     */
    static void drawFeed(GuiGraphics graphics, float x0, float y0, float x1, float y1) {
        if (feed == null) {
            return;
        }
        float aspect = feed.width / (float) Math.max(1, feed.height), want = (x1 - x0) / Math.max(1, y1 - y0);
        float u0 = 0, u1 = 1, v0 = 0, v1 = 1;
        if (aspect > want) {
            u0 = (1 - want / aspect) / 2;
            u1 = 1 - u0;
        } else {
            v0 = (1 - aspect / want) / 2;
            v1 = 1 - v0;
        }
        long t = Util.getMillis() / 80;
        java.util.Random r = new java.util.Random(t * 31L);
        boolean torn = r.nextInt(9) == 0;
        int strips = 8;
        float h = (y1 - y0) / strips;
        RenderSystem.setShaderTexture(0, feed.getColorTextureId());
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.disableBlend();
        Matrix4f m = graphics.pose().last().pose();
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int s = 0; s < strips; s++) {
            float sy0 = y0 + s * h, sy1 = sy0 + h, shift = torn && r.nextInt(3) == 0 ? (r.nextFloat() - 0.5F) * 0.05F * (u1 - u0) : 0;
            // (Its texture upside down, as pictures drawn into are.)
            float tv0 = v1 - (v1 - v0) * s / strips, tv1 = v1 - (v1 - v0) * (s + 1) / strips;
            b.addVertex(m, x0, sy0, 0).setUv(u0 + shift, tv0).setColor(0xFFEFF6E8);
            b.addVertex(m, x0, sy1, 0).setUv(u0 + shift, tv1).setColor(0xFFEFF6E8);
            b.addVertex(m, x1, sy1, 0).setUv(u1 + shift, tv1).setColor(0xFFEFF6E8);
            b.addVertex(m, x1, sy0, 0).setUv(u1 + shift, tv0).setColor(0xFFEFF6E8);
        }
        BufferUploader.drawWithShader(b.buildOrThrow());
    }

    // ---------------------------------------------------------------- static

    /** How much static covers the picture now (1: all of it): the channel changing, the camera not on them yet. */
    static float staticNow() {
        if (pending >= 0 || readyAt < 0) {
            return 1;
        }
        long clear = Math.max(switchedAt + STATIC_MS, readyAt);
        return 1 - Mth.clamp((Util.getMillis() - clear) / (float) FADE_MS, 0, 1);
    }

    /** Whether the camera is on whoever it shows (no static over them). */
    public static boolean readyForTests() {
        return on && readyAt >= 0 && staticNow() <= 0;
    }

    /** For tests: whether the picture of her house is kept, and where her screen is in it (left, top, right, bottom: 0-1). */
    @Nullable
    public static float[] screenForTests() {
        return frozen == null ? null : screen;
    }

    /** Her house's static, as much as that, over that box. */
    static void drawStatic(GuiGraphics graphics, float x0, float y0, float x1, float y1, float alpha) {
        if (alpha <= 0) {
            return;
        }
        long t = Util.getMillis() / 50;
        int frame = (int) Math.floorMod(t * 7 + (t >> 1) * 3, STATIC_FRAMES);
        RenderSystem.enableBlend();
        graphics.setColor(1, 1, 1, alpha);
        graphics.pose().pushPose();
        graphics.pose().translate(x0, y0, 0);
        graphics.pose().scale((x1 - x0) / STATIC_W, (y1 - y0) / STATIC_H, 1);
        graphics.blit(STATIC, 0, 0, STATIC_W, STATIC_H, 0, frame * STATIC_H, STATIC_W, STATIC_H, STATIC_W, STATIC_H * STATIC_FRAMES);
        graphics.pose().popPose();
        graphics.setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
    }

    /** Her house as kept, static on its screen (between her scene and her menu; over a channel's loading screen). */
    static void drawTuning(GuiGraphics graphics, int width, int height) {
        drawHouse(graphics, width, height);
        float[] s = screen(width, height);
        drawStatic(graphics, s[0], s[1], s[2], s[3], 1);
    }

    /** The game's HUD hidden while it is on (her TV shows theirs, and her lines itself). */
    @SubscribeEvent
    public static void onRenderLayer(RenderGuiLayerEvent.Pre event) {
        if (on()) {
            event.setCanceled(true);
        }
    }

    /** Between her scene and her menu: her house, static on its screen (no glimpse of the player's own eyes). */
    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (pending >= 0 && !(mc.screen instanceof WhiteSpaceSceneScreen) || on && mc.screen == null) {
            drawTuning(event.getGuiGraphics(), event.getGuiGraphics().guiWidth(), event.getGuiGraphics().guiHeight());
        }
    }

    /** A channel in another dimension: her house, static on its screen, over its loading screen. */
    @SubscribeEvent
    public static void onRenderScreen(ScreenEvent.Render.Post event) {
        if (on && !(event.getScreen() instanceof TvStreamScreen) && !(event.getScreen() instanceof WhiteSpaceSceneScreen)) {
            drawTuning(event.getGuiGraphics(), event.getScreen().width, event.getScreen().height);
        }
    }

    /**
     * The camera out of their head (second or third person) stopping before TV GIRL's house, not going into it (Minecraft
     * only keeps it out of blocks): watching itself in front of her TV, the camera in front of it would be inside it.
     */
    @SubscribeEvent
    public static void onCameraDistance(net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (!on || mc.level == null) {
            return;
        }
        Vec3 from = event.getCamera().getPosition();
        org.joml.Vector3f look = event.getCamera().getLookVector();
        float scale = event.getEntityScalingFactor();
        double far = event.getDistance() * scale, nearest = far;
        Vec3 to = from.add(-look.x() * far, -look.y() * far, -look.z() * far);
        for (var house : mc.level.getEntitiesOfClass(TvHouseEntity.class, new AABB(from, to).inflate(2))) {
            var hit = house.getBoundingBox().inflate(0.2).clip(from, to);
            if (hit.isPresent()) {
                nearest = Math.min(nearest, hit.get().distanceTo(from));
            }
        }
        if (nearest < far) {
            event.setDistance((float) Math.max(0.3, nearest - 0.15) / scale);
        }
    }

    /** Its own body (a spectator's head, along with whoever it watches; in the camera's way gliding up) not drawn. */
    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Pre<?, ?> event) {
        Minecraft mc = Minecraft.getInstance();
        if ((on() || zooming) && event.getEntity() == mc.player && mc.getCameraEntity() != mc.player) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        Minecraft mc = Minecraft.getInstance();
        on = false;
        pending = -1;
        zooming = false;
        capturing = false;
        last = null;
        showing = null;
        if (cameraBefore != null) {
            mc.options.setCameraType(cameraBefore);
            cameraBefore = null;
        }
        forget(mc);
    }
}
