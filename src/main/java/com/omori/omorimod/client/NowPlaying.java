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
import net.neoforged.neoforge.client.event.RenderFrameEvent;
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
 * spinning (the official vinyls: the white one, or the black and white one; a remix's, the black one in red, the user's
 * own songs', in purple: tools/ColorVinyl), its title (a remix's: beside it, the song it remixes and its maker), who
 * wrote it (not the user's own: "no necesitan tampoco nombre de autor porque las he hecho yo"), and how far into it it
 * is, [-----] 0.03-4.32; three seconds later it slides away by itself. A line being said there meanwhile (OmoriMessageBox:
 * STRANGER's "I'm so tired", as "Dominium" begins): over its box and its face's, back down as it is over. In the pause menu
 * it is up again, over the menu above its switch, for the song playing then (paused with the game, its record still). Played over again
 * (looping, or started again straight after it was over), a song isn't up again by itself; stopped, it is forgotten.
 * Turned on and off from the pause menu (or the client config's nowPlaying.show).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class NowPlaying {

    private record Song(int track, String title, @Nullable String original, @Nullable String composer, float seconds, ResourceLocation vinyl) {
    }

    private static final ResourceLocation VINYL_WHITE = OmoriSprites.rl("textures/gui/now_playing/vinyl_white.png");
    private static final ResourceLocation VINYL_DARK = OmoriSprites.rl("textures/gui/now_playing/vinyl_dark.png");
    private static final ResourceLocation VINYL_RED = OmoriSprites.rl("textures/gui/now_playing/vinyl_red.png");
    private static final ResourceLocation VINYL_PURPLE = OmoriSprites.rl("textures/gui/now_playing/vinyl_purple.png");
    private static final ResourceLocation LAYER_ID = OmoriSprites.rl("now_playing");
    /** Sliding up or away: this long (ticks). */
    private static final float SLIDE = 8;
    /** Up by itself as a song starts: this long (ticks). */
    private static final int POP = 3 * 20;
    /** Its bar: this many dashes. */
    private static final int DASHES = 20;
    /** The hotbar and what sits beside it (its attack indicator, an off hand on the right): this far right of the middle. */
    private static final int HOTBAR_CLEAR = 120;
    /** Its switch in the pause menu: this wide and high, this far from the menu's right and bottom. */
    private static final int SWITCH_W = 120, SWITCH_H = 20, SWITCH_RIGHT = 4, SWITCH_BOTTOM = 6;
    /** The same song started again this soon (ms) after it was over: played over again: not shown again. */
    private static final long AGAIN_MS = 5000;
    /** Its record turns this fast (turns a second: 33 1/3 a minute). */
    private static final float TURNS = 100 / 3F / 60;
    private static final float SMALL = 0.75F;
    /** All of it drawn this much smaller than laid out (small, in its corner). */
    private static final float SIZE = 0.6F;
    private static final Map<ResourceLocation, Song> SONGS = load();

    /** The song playing now (still drawn sliding away once over), or null. */
    @Nullable
    private static Song song;
    @Nullable
    private static ResourceLocation songId, lastId;
    @Nullable
    private static SoundInstance playing;
    /** How far into this play of it (ticks, not counting the game paused). */
    private static float ticks;
    /** Since it started (ticks, not counting the game paused), how much longer it is up by itself (ticks). */
    private static int age, popping;
    /** How far up its box is (0 to 1). */
    private static float up;
    /** Where its foot is on the screen (GUI units), gliding to where it is to be; whether it is anywhere yet. */
    private static float foot;
    private static boolean placed;
    /** Where it was last drawn (its left, top, right and foot, and how far over its place that is; GUI units). */
    private static final int[] DRAWN = new int[5];
    /** Over (stopped): only sliding away now, then forgotten. */
    private static boolean over;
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
                ResourceLocation vinyl = switch (s.get("disc").getAsString()) {
                    case "dark" -> VINYL_DARK;
                    case "red" -> VINYL_RED;
                    case "purple" -> VINYL_PURPLE;
                    default -> VINYL_WHITE;
                };
                songs.put(OmoriSprites.rl(e.getKey()), new Song(s.get("track").getAsInt(), s.get("title").getAsString(),
                        s.has("original") ? s.get("original").getAsString() : null, s.has("composer") ? s.get("composer").getAsString() : null,
                        s.get("seconds").getAsFloat(), vinyl));
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Can't read OMORI's songs", e);
        }
        return songs;
    }

    /** For tests: the song whose box is up (or coming up) now (its title), or null. */
    @Nullable
    public static String shownForTests() {
        return wanted() ? song.title : null;
    }

    /** For tests: what is beside that title (a remix's original and its maker), or null. */
    @Nullable
    public static String originalShownForTests() {
        return wanted() ? song.original : null;
    }

    /** For tests: who that song is said to be by, or null; its record's picture. */
    @Nullable
    public static String composerShownForTests() {
        return wanted() ? song.composer : null;
    }

    public static String vinylShownForTests() {
        return wanted() ? song.vinyl.getPath() : "";
    }

    /** For tests: where its box was last drawn (its left, top, right and foot, how far over its place: GUI units), and whether that is on a line being said. */
    public static int[] drawnForTests() {
        return DRAWN.clone();
    }

    public static boolean onALineForTests() {
        return OmoriMessageBox.topOver(DRAWN[0], DRAWN[1]) >= 0 && OmoriMessageBox.topOver(DRAWN[0], DRAWN[1]) < DRAWN[3];
    }

    @SubscribeEvent
    public static void onPlaySound(PlaySoundEvent event) {
        SoundInstance sound = event.getSound();
        Song found = sound == null ? null : SONGS.get(sound.getLocation());
        if (found == null) {
            return;
        }
        // Played over again (still playing, or again straight after it was over): not up again by itself.
        boolean again = sound.getLocation().equals(songId) && !over
                || sound.getLocation().equals(lastId) && Util.getMillis() - lastOver < AGAIN_MS;
        song = found;
        songId = sound.getLocation();
        playing = sound;
        ticks = 0;
        age = 0;
        over = false;
        popping = again ? 0 : POP;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (song == null || over || mc.isPaused()) {
            return;
        }
        ticks++;
        age++;
        if (popping > 0) {
            popping--;
        }
        if (age > 40 && (playing == null || !mc.getSoundManager().isActive(playing))) {
            // Stopped (or played through, not going on): away, then forgotten.
            lastId = songId;
            lastOver = Util.getMillis();
            over = true;
        } else if (ticks >= song.seconds * 20) {
            // Played through, going on (looping): from its start again.
            ticks -= song.seconds * 20;
        }
    }

    /** Its box sliding up or away, frame by frame (the game paused too). */
    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        if (song == null) {
            return;
        }
        float step = event.getPartialTick().getRealtimeDeltaTicks() / SLIDE;
        placed &= up > 0;
        up = wanted() ? Math.min(1, up + step) : Math.max(0, up - step);
        if (over && up <= 0) {
            song = null;
            songId = null;
            playing = null;
        }
    }

    /** Whether its box should be up: a song playing (and turned on), just started or the pause menu open. */
    private static boolean wanted() {
        return song != null && !over && OmoriClientConfig.NOW_PLAYING.get() && (popping > 0 || inPauseMenu());
    }

    private static boolean inPauseMenu() {
        return Minecraft.getInstance().screen instanceof PauseScreen pause && pause.showsPauseMenu();
    }

    /** The time as OMORI's menus would put it: minutes.seconds. */
    private static String clock(float seconds) {
        int s = (int) seconds;
        return s / 60 + "." + (s % 60 < 10 ? "0" : "") + s % 60;
    }

    private static String widestFigure(Font font) {
        String widest = "0";
        for (int i = 1; i < 10; i++) {
            if (font.width(String.valueOf(i)) > font.width(widest)) {
                widest = String.valueOf(i);
            }
        }
        return widest;
    }

    /** A scene that is white from end to end, its song with it ("Mari?" after the RED HANDS' staircase): the HUD is under it. */
    private static boolean underScene() {
        return Minecraft.getInstance().screen instanceof ByYourSideScenes;
    }

    /** Over the rest of the HUD (but over the pause menu while it is open, not under its blur; nor under a white scene). */
    private static void renderHud(GuiGraphics g, DeltaTracker delta) {
        if (!Minecraft.getInstance().options.hideGui && !inPauseMenu() && !underScene()) {
            render(g, false);
        }
    }

    /** Over the pause menu, coming up out of its switch; over that scene, as it ever is. */
    @SubscribeEvent
    public static void onScreenRender(ScreenEvent.Render.Post event) {
        if (event.getScreen() instanceof PauseScreen pause && pause.showsPauseMenu()) {
            render(event.getGuiGraphics(), true);
        } else if (underScene()) {
            render(event.getGuiGraphics(), false);
        }
    }

    private static void render(GuiGraphics g, boolean overMenu) {
        Minecraft mc = Minecraft.getInstance();
        Song s = song;
        if (s == null || up <= 0) {
            return;
        }
        float partial = mc.isPaused() ? 0 : mc.getTimer().getGameTimeDeltaPartialTick(false);
        Font font = mc.font;
        float seconds = Math.min(s.seconds, (ticks + partial) / 20);
        int passed = Math.min(DASHES, (int) (DASHES * seconds / s.seconds));
        String time = " " + clock(seconds) + "-" + clock(s.seconds);
        // (As wide as it ever gets while it plays: its figures are not all as wide, and its box keeps its size and place.)
        String bar = "[" + "-".repeat(DASHES) + "]" + (" " + clock(s.seconds) + "-" + clock(s.seconds)).replaceAll("[0-9]", widestFigure(font));
        // (A remix: "(its original - its maker)" beside its title, small.)
        String original = s.original == null ? null : "(" + s.original + ")";
        int titleW = font.width(s.title) + (original == null ? 0 : 4 + (int) Math.ceil(font.width(original) * SMALL));
        int textW = Math.max(titleW, (int) Math.ceil(Math.max(s.composer == null ? 0 : font.width(s.composer), font.width(bar)) * SMALL));
        // (Nobody's name under its title: its two lines in the middle.)
        int titleY = s.composer == null ? 7 : 4, underY = s.composer == null ? 19 : 14, barY = s.composer == null ? 0 : 11;
        // (Laid out full size, drawn SIZE of it.)
        int disc = 22, w = 4 + disc + 5 + textW + 6, h = 32;
        int boxW = Mth.ceil(w * SIZE), boxH = Mth.ceil(h * SIZE);
        int x = g.guiWidth() - SWITCH_RIGHT - boxW;
        int edge = g.guiHeight();
        int bottom = edge - 4;
        int center = g.guiWidth() / 2;
        if (overMenu) {
            edge -= SWITCH_BOTTOM + SWITCH_H;
            bottom = edge - 2;
        } else if (x < center + HOTBAR_CLEAR) {
            // Above the hotbar and what is stacked on it (its bars), if it would come over them: coming up out of there.
            edge -= x < center ? Math.max(mc.gui.leftHeight, mc.gui.rightHeight) : mc.gui.rightHeight;
            bottom = edge - 2;
        }
        int rests = bottom;
        if (!overMenu) {
            // (Coming up out of the top of a line's box there; gliding over it, or back down, if that comes or goes meanwhile.)
            float top = OmoriMessageBox.topOver(x - 2, bottom - boxH);
            if (top >= 0 && top < edge) {
                edge = Mth.floor(top);
                bottom = edge - 2;
            }
            foot = placed ? foot + (bottom - foot) * Math.min(1, mc.getTimer().getRealtimeDeltaTicks() * 0.4F) : bottom;
            placed = true;
            edge += Math.round(foot) - bottom;
            bottom = Math.round(foot);
        }
        float eased = up * up * (3 - 2 * up);
        int y = Math.round(Mth.lerp(eased, edge + 1, bottom - boxH));
        DRAWN[0] = x;
        DRAWN[1] = y;
        DRAWN[2] = x + boxW;
        DRAWN[3] = y + boxH;
        DRAWN[4] = rests - bottom;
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
        // Its record, spinning (still while the game, and so its song, is paused).
        float turn = (ticks + partial) / 20 * TURNS * 360;
        g.pose().pushPose();
        g.pose().translate(4 + disc / 2F, h / 2F, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(turn));
        g.blit(s.vinyl, -disc / 2, -disc / 2, disc, disc, 0, 0, 64, 64, 64, 64);
        g.pose().popPose();
        int tx = 4 + disc + 5;
        g.drawString(font, s.title, tx, titleY, 0xFFFFFFFF, false);
        if (original != null) {
            g.pose().pushPose();
            // (Its foot on the title's.)
            g.pose().translate(tx + font.width(s.title) + 4, titleY + font.lineHeight * (1 - SMALL), 0);
            g.pose().scale(SMALL, SMALL, 1);
            g.drawString(font, original, 0, 0, 0xFFB4B4B4, false);
            g.pose().popPose();
        }
        g.pose().pushPose();
        g.pose().translate(tx, underY, 0);
        g.pose().scale(SMALL, SMALL, 1);
        if (s.composer != null) {
            g.drawString(font, s.composer, 0, 0, 0xFFB4B4B4, false);
        }
        // [-----] 0.03-4.32: what has played white, the rest grey.
        int bx = g.drawString(font, "[", 0, barY, 0xFFFFFFFF, false);
        bx = g.drawString(font, "-".repeat(passed), bx, barY, 0xFFFFFFFF, false);
        bx = g.drawString(font, "-".repeat(DASHES - passed), bx, barY, 0xFF5A5A5A, false);
        g.drawString(font, "]" + time, bx, barY, 0xFFFFFFFF, false);
        g.pose().popPose();
        g.pose().popPose();
        RenderSystem.disableBlend();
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
                .bounds(pause.width - SWITCH_RIGHT - SWITCH_W, pause.height - SWITCH_BOTTOM - SWITCH_H, SWITCH_W, SWITCH_H)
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
            event.registerAboveAll(LAYER_ID, NowPlaying::renderHud);
        }
    }
}
