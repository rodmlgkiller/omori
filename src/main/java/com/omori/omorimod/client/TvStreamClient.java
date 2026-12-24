package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.TvStreamControlPayload;
import com.omori.omorimod.network.TvStreamPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * TV GIRL's TV's channels, the client's side (tvgirl/TvStream). YES to her offer (TvGirlScenes.tvGirlGameplay):
 * the camera glides up to her screen, then into it (lookInto): static all over while her scene ends, then her TV's menu
 * (TvStreamScreen), the server told (TvStreamControlPayload). On, meanwhile: the camera on whoever it shows once they are
 * there (static until then, and as the channel changes); the game's HUD hidden (her TV shows theirs); the player's own
 * body not drawn while it goes along with someone else; static over the loading screen of a channel in another dimension,
 * her TV opened again once the world is there. Her house's own screen, for the player only, showing what it sees on its
 * own (mirror: the whole of it, her menu too, copied each frame) wherever it sees that house: in its own dimension only
 * (in another one, it isn't there to be seen, so nothing is copied for it). Off: the camera back in the player's head, its
 * mode as it was.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class TvStreamClient {

    private static final ResourceLocation STATIC = OmoriSprites.rl("textures/entity/tv_house/screen_static.png");
    private static final int STATIC_FRAMES = 4, STATIC_W = 48, STATIC_H = 32;
    /** Static at least this long as the channel changes (ms), then fading out (ms). */
    private static final long STATIC_MS = 450, FADE_MS = 250;
    /** What the player sees, copied for her house's screen (MIRROR_H pixels tall: as wide as its window is). */
    public static final ResourceLocation MIRROR = OmoriSprites.rl("dynamic/tv_stream_mirror");
    private static final int MIRROR_H = 288;

    /** Her house looked into (its id), her scene still to end; -1: none. Whether the camera is gliding up to her screen. */
    private static int pending = -1;
    private static boolean zooming;
    /**
     * Her house it looked into (where it stands: its world and its place; none: null): its screen showing what the player
     * sees, while it is on. Told by where it stands, not by its number: gone along with someone in another world, nobody
     * is left in her house's, which is put away with it, and comes back another number (seen in the game, the user's "al
     * espectear a otra persona y luego volver a espectearse a si mismo el monitos pasa a tener la textura que tiene cuando
     * nadie interactua con el": back on its own channel, the number kept was no one's, and her screen showed what it does
     * with nobody at it: its colour bars, or her).
     */
    @Nullable
    private static net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> houseWorld;
    @Nullable
    private static net.minecraft.world.phys.Vec3 houseAt;
    /** That house's number here, as last seen (-1: none): what is asked for each frame, to copy it only with her house there. */
    private static int house = -1;
    @Nullable
    private static com.mojang.blaze3d.pipeline.TextureTarget mirror;
    private static boolean mirrorKnown;
    /** For tests: how many times what the player sees has been copied for her screen. */
    private static long copies;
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

    private TvStreamClient() {
    }

    /** The camera gliding up to her screen (YES): the player's own body not drawn meanwhile (the camera starts in its head). */
    static void zoom() {
        zooming = true;
    }

    /** Her house's screen looked into: her TV once her scene is over. */
    static void lookInto(com.omori.omorimod.headspace.TvHouseEntity tv) {
        pending = tv.getId();
        house = tv.getId();
        houseWorld = tv.level().dimension();
        houseAt = tv.position();
    }

    /** Whether that house is the one it looked into: the one standing there (within a block: it is never moved). */
    private static boolean lookedInto(Entity entity) {
        return houseAt != null && entity.level().dimension() == houseWorld && entity.position().distanceToSqr(houseAt) < 1;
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
        house = -1;
        houseWorld = null;
        houseAt = null;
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
        if (pending >= 0 && !(mc.screen instanceof SceneScreen)) {
            // Her scene over: into her TV.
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
            // (The world there again after a channel's loading screen: her TV again.)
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

    /** Her house's static, as much as that, all over. */
    public static void drawStatic(GuiGraphics graphics, int width, int height, float alpha) {
        if (alpha <= 0) {
            return;
        }
        long t = Util.getMillis() / 50;
        int frame = (int) Math.floorMod(t * 7 + (t >> 1) * 3, STATIC_FRAMES);
        RenderSystem.enableBlend();
        graphics.setColor(1, 1, 1, alpha);
        graphics.blit(STATIC, 0, 0, width, height, 0, frame * STATIC_H, STATIC_W, STATIC_H, STATIC_W, STATIC_H * STATIC_FRAMES);
        graphics.setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
    }

    /** The game's HUD hidden while it is on (her TV shows theirs, and her lines itself). */
    @SubscribeEvent
    public static void onRenderLayer(RenderGuiLayerEvent.Pre event) {
        if (on()) {
            event.setCanceled(true);
        }
    }

    /** Between her scene and her TV: static (no glimpse of the player's own eyes). */
    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (pending >= 0 && !(mc.screen instanceof SceneScreen) || on && mc.screen == null) {
            drawStatic(event.getGuiGraphics(), event.getGuiGraphics().guiWidth(), event.getGuiGraphics().guiHeight(), 1);
        }
    }

    /** A channel in another dimension: static over its loading screen. */
    @SubscribeEvent
    public static void onRenderScreen(ScreenEvent.Render.Post event) {
        if (on && !(event.getScreen() instanceof TvStreamScreen) && !(event.getScreen() instanceof SceneScreen)) {
            drawStatic(event.getGuiGraphics(), event.getScreen().width, event.getScreen().height, 1);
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
        net.minecraft.world.phys.Vec3 from = event.getCamera().getPosition();
        org.joml.Vector3f look = event.getCamera().getLookVector();
        float scale = event.getEntityScalingFactor();
        double far = event.getDistance() * scale, nearest = far;
        net.minecraft.world.phys.Vec3 to = from.add(-look.x() * far, -look.y() * far, -look.z() * far);
        for (var house : mc.level.getEntitiesOfClass(com.omori.omorimod.headspace.TvHouseEntity.class, new net.minecraft.world.phys.AABB(from, to).inflate(2))) {
            var hit = house.getBoundingBox().inflate(0.2).clip(from, to);
            if (hit.isPresent()) {
                nearest = Math.min(nearest, hit.get().distanceTo(from));
            }
        }
        if (nearest < far) {
            event.setDistance((float) Math.max(0.3, nearest - 0.15) / scale);
        }
    }

    /** Its own body (a spectator's head, along with whoever it watches) not drawn. */
    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Pre<?, ?> event) {
        Minecraft mc = Minecraft.getInstance();
        if ((on() || zooming) && event.getEntity() == mc.player && mc.getCameraEntity() != mc.player) {
            event.setCanceled(true);
        }
    }

    // ---------------------------------------------------------------- her house's own screen

    /** Its texture there (MIRROR): what the player saw last frame. */
    private static final class Mirror extends net.minecraft.client.renderer.texture.AbstractTexture {
        @Override
        public void load(net.minecraft.server.packs.resources.ResourceManager manager) {
        }

        @Override
        public int getId() {
            return mirror != null ? mirror.getColorTextureId() : super.getId();
        }
    }

    /**
     * The frame drawn, all of it (the view, her menu over it), copied small for her house's screen: while it is on, and only
     * with her house in this world (else it isn't there to be seen).
     */
    @SubscribeEvent
    public static void onRenderFrame(net.neoforged.neoforge.client.event.RenderFrameEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!on || houseAt == null || mc.level == null || !(mc.level.getEntity(house) instanceof com.omori.omorimod.headspace.TvHouseEntity there)
                || !lookedInto(there)) {
            return;
        }
        com.mojang.blaze3d.pipeline.RenderTarget main = mc.getMainRenderTarget();
        int width = Math.max(1, Math.round(MIRROR_H * main.width / (float) Math.max(1, main.height)));
        if (mirror == null || mirror.width != width || mirror.height != MIRROR_H) {
            if (mirror != null) {
                mirror.destroyBuffers();
            }
            mirror = new com.mojang.blaze3d.pipeline.TextureTarget(width, MIRROR_H, false, Minecraft.ON_OSX);
            mirror.setFilterMode(org.lwjgl.opengl.GL11.GL_LINEAR);
        }
        if (!mirrorKnown) {
            mirrorKnown = true;
            mc.getTextureManager().register(MIRROR, new Mirror());
        }
        com.mojang.blaze3d.platform.GlStateManager._glBindFramebuffer(org.lwjgl.opengl.GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
        com.mojang.blaze3d.platform.GlStateManager._glBindFramebuffer(org.lwjgl.opengl.GL30.GL_DRAW_FRAMEBUFFER, mirror.frameBufferId);
        com.mojang.blaze3d.platform.GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, mirror.width, mirror.height,
                org.lwjgl.opengl.GL11.GL_COLOR_BUFFER_BIT, org.lwjgl.opengl.GL11.GL_LINEAR);
        main.bindWrite(true);
        copies++;
    }

    /**
     * Whether that house's screen shows what the player sees (it is the one it looked into, its TV on, a frame copied).
     * Asked as her house is drawn: its number here is kept from it, whatever that is now.
     */
    public static boolean mirrors(com.omori.omorimod.headspace.TvHouseEntity entity) {
        if (!on || !lookedInto(entity)) {
            return false;
        }
        house = entity.getId();
        return mirror != null;
    }

    /**
     * Which part of the copy her screen shows ({@code aspect}: her screen's, wide by tall): the middle of it, as wide as
     * fits; u0, v0 (its top), u1, v1 (its bottom: pictures drawn into are upside down).
     */
    public static float[] mirrorUv(float aspect) {
        float own = mirror == null ? aspect : mirror.width / (float) Math.max(1, mirror.height);
        float u0 = 0, v0 = 1, u1 = 1, v1 = 0;
        if (own > aspect) {
            u0 = (1 - aspect / own) / 2;
            u1 = 1 - u0;
        } else {
            float cut = (1 - own / aspect) / 2;
            v0 = 1 - cut;
            v1 = cut;
        }
        return new float[]{u0, v0, u1, v1};
    }

    /** For tests: how many frames have been copied for her house's screen. */
    public static long mirrorCopiesForTests() {
        return copies;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        Minecraft mc = Minecraft.getInstance();
        on = false;
        pending = -1;
        zooming = false;
        house = -1;
        houseWorld = null;
        houseAt = null;
        last = null;
        showing = null;
        if (cameraBefore != null) {
            mc.options.setCameraType(cameraBefore);
            cameraBefore = null;
        }
    }
}
