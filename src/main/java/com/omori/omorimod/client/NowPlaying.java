package com.omori.omorimod.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriClientConfig;
import com.omori.omorimod.OmoriMod;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

import javax.annotation.Nullable;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * OMORI's songs as they start (assets/omori/now_playing.json: the official soundtrack's titles and composers): a little
 * box slides up at the bottom right (clear of OMORI's portrait, bottom left, and of the hotbar's bars) with its record
 * spinning (the official vinyls: the white one, or the black and white one), its title, who wrote it, and how far into
 * it it is, [-----] 0.03-4.32. Once it has played through (played over again, looping) or stopped, it slides away; the
 * same song started again straight after isn't shown again. Turned on and off from the pause menu (or the client
 * config's nowPlaying.show).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class NowPlaying {

    private record Song(int track, String title, String composer, float seconds, boolean dark) {
    }

    private static final ResourceLocation VINYL_WHITE = OmoriSprites.rl("textures/gui/now_playing/vinyl_white.png");
    private static final ResourceLocation VINYL_DARK = OmoriSprites.rl("textures/gui/now_playing/vinyl_dark.png");
    private static final ResourceLocation LAYER_ID = OmoriSprites.rl("now_playing");
    /** Sliding up or away: this long (ticks). */
    private static final float SLIDE = 8;
    /** Its bar: this many dashes. */
    private static final int DASHES = 20;
    /** The hotbar and what sits beside it (its attack indicator, an off hand on the right): this far right of the middle. */
    private static final int HOTBAR_CLEAR = 120;
    /** The same song started again this soon (ms) after it was over: played over again: not shown again. */
    private static final long AGAIN_MS = 5000;
    /** Its record turns this fast (turns a second: 33 1/3 a minute). */
    private static final float TURNS = 100 / 3F / 60;
    private static final float SMALL = 0.75F;
    /** All of it drawn this much smaller than laid out (small, in its corner). */
    private static final float SIZE = 0.6F;
    private static final Map<ResourceLocation, Song> SONGS = load();

    @Nullable
    private static Song song;
    @Nullable
    private static ResourceLocation songId, lastId;
    @Nullable
    private static SoundInstance playing;
    /** How far into the song (ticks, not counting the game paused), and how far up its box (0 to SLIDE). */
    private static float ticks, shown;
    private static boolean leaving;
    private static long lastOver;

    private NowPlaying() {
    }

    private static Map<ResourceLocation, Song> load() {
        Map<ResourceLocation, Song> songs = new HashMap<>();
        try (InputStream in = NowPlaying.class.getResourceAsStream("/assets/" + OmoriMod.MOD_ID + "/now_playing.json")) {
            if (in == null) {
                return songs;
            }
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (Map.Entry<String, JsonElement> e : root.entrySet()) {
                if (!e.getValue().isJsonObject()) continue;
                JsonObject s = e.getValue().getAsJsonObject();
                songs.put(OmoriSprites.rl(e.getKey()), new Song(s.get("track").getAsInt(), s.get("title").getAsString(),
                        s.get("composer").getAsString(), s.get("seconds").getAsFloat(), "dark".equals(s.get("disc").getAsString())));
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Can't read OMORI's songs", e);
        }
        return songs;
    }

    /** For tests: the song shown now (its title), or null. */
    @Nullable
    public static String shownForTests() {
        return song == null || leaving ? null : song.title;
    }

    @SubscribeEvent
    public static void onPlaySound(PlaySoundEvent event) {
        SoundInstance sound = event.getSound();
        Song found = sound == null ? null : SONGS.get(sound.getLocation());
        if (found == null) {
            return;
        }
        long now = Util.getMillis();
        if (sound.getLocation().equals(songId) && !leaving || sound.getLocation().equals(lastId) && now - lastOver < AGAIN_MS) {
            // Played over again (looping): not shown again; gone, if it still was.
            lastId = sound.getLocation();
            lastOver = now;
            leaving = true;
            return;
        }
        song = found;
        songId = sound.getLocation();
        playing = sound;
        ticks = 0;
        leaving = false;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (song == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (!mc.isPaused()) {
            ticks++;
            if (!leaving && (ticks >= song.seconds * 20 || ticks > 40 && playing != null && !mc.getSoundManager().isActive(playing))) {
                // Played through (it starts over now), or stopped: away.
                lastId = songId;
                lastOver = Util.getMillis();
                leaving = true;
            }
        }
        shown = leaving ? shown - 1 : Math.min(SLIDE, shown + 1);
        if (leaving && shown <= 0) {
            song = null;
            songId = null;
            playing = null;
            shown = 0;
        }
    }

    /** The time as OMORI's menus would put it: minutes.seconds. */
    private static String clock(float seconds) {
        int s = (int) seconds;
        return s / 60 + "." + (s % 60 < 10 ? "0" : "") + s % 60;
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Song s = song;
        if (s == null || mc.options.hideGui || !OmoriClientConfig.NOW_PLAYING.get()) {
            return;
        }
        float partial = mc.isPaused() ? 0 : delta.getGameTimeDeltaPartialTick(false);
        float up = Mth.clamp((shown + (leaving ? -partial : partial)) / SLIDE, 0, 1);
        up = up * up * (3 - 2 * up);
        if (up <= 0) {
            return;
        }
        Font font = mc.font;
        float seconds = Math.min(s.seconds, (ticks + partial) / 20);
        int passed = Math.min(DASHES, (int) (DASHES * seconds / s.seconds));
        String time = " " + clock(seconds) + "-" + clock(s.seconds);
        String bar = "[" + "-".repeat(DASHES) + "]" + time;
        int textW = Math.max(font.width(s.title), (int) Math.ceil(Math.max(font.width(s.composer), font.width(bar)) * SMALL));
        // (Laid out full size, drawn SIZE of it.)
        int disc = 22, w = 4 + disc + 5 + textW + 6, h = 32;
        int boxW = Mth.ceil(w * SIZE), boxH = Mth.ceil(h * SIZE);
        int x = g.guiWidth() - boxW - 4;
        // Above the hotbar and what is stacked on it (its bars), if it would come over them: coming up out of there.
        int center = g.guiWidth() / 2;
        int edge = g.guiHeight();
        int bottom = edge - 4;
        if (x < center + HOTBAR_CLEAR) {
            edge -= x < center ? Math.max(mc.gui.leftHeight, mc.gui.rightHeight) : mc.gui.rightHeight;
            bottom = edge - 2;
        }
        int y = Math.round(Mth.lerp(up, edge + 1, bottom - boxH));
        g.enableScissor(0, 0, g.guiWidth(), edge);
        RenderSystem.enableBlend();
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(SIZE, SIZE, 1);
        g.fill(0, 0, w, h, 0xE0000000);
        g.fill(0, 0, w, 1, 0xFFFFFFFF);
        g.fill(0, h - 1, w, h, 0xFFFFFFFF);
        g.fill(0, 0, 1, h, 0xFFFFFFFF);
        g.fill(w - 1, 0, w, h, 0xFFFFFFFF);
        // Its record, spinning.
        float turn = (ticks + partial) / 20 * TURNS * 360;
        g.pose().pushPose();
        g.pose().translate(4 + disc / 2F, h / 2F, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(turn));
        g.blit(s.dark ? VINYL_DARK : VINYL_WHITE, -disc / 2, -disc / 2, disc, disc, 0, 0, 64, 64, 64, 64);
        g.pose().popPose();
        int tx = 4 + disc + 5;
        g.drawString(font, s.title, tx, 4, 0xFFFFFFFF, false);
        g.pose().pushPose();
        g.pose().translate(tx, 14, 0);
        g.pose().scale(SMALL, SMALL, 1);
        g.drawString(font, s.composer, 0, 0, 0xFFB4B4B4, false);
        // [-----] 0.03-4.32: what has played white, the rest grey.
        int bx = g.drawString(font, "[", 0, 11, 0xFFFFFFFF, false);
        bx = g.drawString(font, "-".repeat(passed), bx, 11, 0xFFFFFFFF, false);
        bx = g.drawString(font, "-".repeat(DASHES - passed), bx, 11, 0xFF5A5A5A, false);
        g.drawString(font, "]" + time, bx, 11, 0xFFFFFFFF, false);
        g.pose().popPose();
        g.pose().popPose();
        g.disableScissor();
    }

    // ---------------------------------------------------------------- the pause menu

    /** Its switch in the pause menu (bottom right). */
    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof PauseScreen pause) || !pause.showsPauseMenu()) {
            return;
        }
        Button button = Button.builder(label(), b -> {
                    OmoriClientConfig.NOW_PLAYING.set(!OmoriClientConfig.NOW_PLAYING.get());
                    OmoriClientConfig.SPEC.save();
                    b.setMessage(label());
                })
                .bounds(pause.width - 124, pause.height - 26, 120, 20)
                .tooltip(Tooltip.create(Component.translatable("menu." + OmoriMod.MOD_ID + ".now_playing.tip")))
                .build();
        event.addListener(button);
    }

    private static Component label() {
        return Component.translatable("menu." + OmoriMod.MOD_ID + ".now_playing",
                OmoriClientConfig.NOW_PLAYING.get() ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
    }

    /** Drawn over the rest of the HUD (small, in its corner). */
    @EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Layer {

        private Layer() {
        }

        @SubscribeEvent
        public static void registerLayers(RegisterGuiLayersEvent event) {
            event.registerAboveAll(LAYER_ID, NowPlaying::render);
        }
    }
}
