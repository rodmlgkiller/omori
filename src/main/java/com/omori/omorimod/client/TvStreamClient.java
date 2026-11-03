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
 * TV GIRL's TV's channels, the client's side (tvgirl/TvStream). YES to her offer (WhiteSpaceSceneScreen.tvGirlGameplay):
 * the camera glides up to her screen, then into it (lookInto): static all over while her scene ends, then her TV's menu
 * (TvStreamScreen), the server told (TvStreamControlPayload). On, meanwhile: the camera on whoever it shows once they are
 * there (static until then, and as the channel changes); the game's HUD hidden (her TV shows theirs); the player's own
 * body not drawn while it goes along with someone else; static over the loading screen of a channel in another dimension,
 * her TV opened again once the world is there. Off: the camera back in the player's head, its mode as it was.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class TvStreamClient {

    private static final ResourceLocation STATIC = OmoriSprites.rl("textures/entity/tv_house/screen_static.png");
    private static final int STATIC_FRAMES = 4, STATIC_W = 48, STATIC_H = 32;
    /** Static at least this long as the channel changes (ms), then fading out (ms). */
    private static final long STATIC_MS = 450, FADE_MS = 250;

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

    private TvStreamClient() {
    }

    /** The camera gliding up to her screen (YES): the player's own body not drawn meanwhile (the camera starts in its head). */
    static void zoom() {
        zooming = true;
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
        if (pending >= 0 && !(mc.screen instanceof WhiteSpaceSceneScreen)) {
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
    static void drawStatic(GuiGraphics graphics, int width, int height, float alpha) {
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
        if (pending >= 0 && !(mc.screen instanceof WhiteSpaceSceneScreen) || on && mc.screen == null) {
            drawStatic(event.getGuiGraphics(), event.getGuiGraphics().guiWidth(), event.getGuiGraphics().guiHeight(), 1);
        }
    }

    /** A channel in another dimension: static over its loading screen. */
    @SubscribeEvent
    public static void onRenderScreen(ScreenEvent.Render.Post event) {
        if (on && !(event.getScreen() instanceof TvStreamScreen) && !(event.getScreen() instanceof WhiteSpaceSceneScreen)) {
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

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        Minecraft mc = Minecraft.getInstance();
        on = false;
        pending = -1;
        zooming = false;
        last = null;
        showing = null;
        if (cameraBefore != null) {
            mc.options.setCameraType(cameraBefore);
            cameraBefore = null;
        }
    }
}
