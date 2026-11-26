package com.omori.omorimod.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.followup.MementoMori;
import com.omori.omorimod.network.MementoStepPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * MEMENTO MORI's words, typed (followup/MementoMori; the user's: "le saldran frases representadas con las "keys" de teclado
 * de omori que ya tiene el mod pero ordenadas para hacer esas frases en un minijuego de mecanografia habran 5 frases que
 * saldran aleatoriamente de una pool y no se repetiran dentro del mismo minijuego, se debera acabar una antes de pasar a la
 * siguiente"): while this client's OMORI sits with them, one of its words at a time is laid out in OMORI's black keys
 * (client/KeySprites: the hangman's), a key a letter, a gap between its words, as many lines as it takes; its player types
 * it, letter by letter: the key that is next stands up out of its line, those typed go down and dark, each heard as a
 * letter of OMORI's text box is (the user's, later: "CAMBIA EL SONIDO DE PRESIONAR LA TECLA CORRECTA POR "Talking (Text
 * Box)"": its letter sound, sound/ModSounds#MESSAGE_TEXT; they were the hangman's keys' own); another key than that
 * one is heard and shakes it, no more (what is between its words is not typed). Over them: how many of its words are
 * typed out (three of them: "el minujuego tendra ahora 3 frases en vez de 5"), and how much of its time is left. A word
 * typed out, the server is told (network/MementoStepPayload) and the next is laid out; the last: nothing more to type,
 * until the server says it is up again (client/MementoClient closes this).
 * <p>
 * With each word typed out all else that is seen is a little darker, for as long as it sits with the rest ({@link #dim};
 * the user's: "por cada 1 de los mijuegos se oscurezera el resto de pantalla un poco durante el resto del minijuego"):
 * all of it, and more towards its edges; its keys, and what is over them, as bright as ever. Its last word typed, it is
 * at its darkest for a moment as it gets up, and then light again.
 * <p>
 * What is typed is this class's own, not the screen's (the screen only shows it and takes its keys): put away for the
 * game's menu, it is back as that is closed, as it was.
 */
public final class MementoScreen extends Screen {

    /** A key as it is drawn (the screen's own pixels: half its picture's), from one to the next, and what is between two words. */
    private static final int KEY = 16, STEP = 17, GAP = 8, LINE = 19;
    /** What is left free on either side of its lines (the screen's own pixels): OMORI's portrait is in the bottom left corner. */
    private static final int PORTRAIT = 76;
    /** A key just typed goes down over this long; one that was not the one shakes for this long; a word's keys come in over this long (ms). */
    private static final long SINK_MS = 110, WRONG_MS = 240, COMES_MS = 260;
    /** Told again that a word is typed out, if the server has not said so this long after (ms). */
    private static final long TELL_AGAIN_MS = 600;
    /** JUICE's own blues, for what is typed. */
    private static final int JUICE = 0xFF20ABB2, LIGHT = 0xFF5FD8DE;
    /**
     * All else is darker for each of its words typed out: all of it by this much of what light it had left, and towards its
     * edges by that much more of the game's own vignette (never darker in all than {@link #DIM_MOST}, but at its edges).
     */
    private static final float DIM_EACH = 0.18F, EDGES_EACH = 0.26F, DIM_MOST = 0.6F;
    private static final ResourceLocation VIGNETTE = ResourceLocation.withDefaultNamespace("textures/misc/vignette.png");
    /** Its last word typed, all else stays at its darkest this long after it sits with them no more (ms), before it is light again. */
    private static final long DARKEST_MS = 300;

    /** This client's player's words for this use of it; which of them is being typed (those before it: typed out), and how many of its letters are. */
    private static String[] phrases = new String[0];
    private static int typing, letter;
    /** How many of them the server has said are typed out; whether it sits with them still. */
    private static int told;
    private static boolean on;
    /** When it sat down and when its time is up; when the last key was typed, the last one that was not it, the last word typed out; when the server was last told. */
    private static long began, ends, rightAt, wrongAt, wordAt, toldAt;
    /** How dark all else is now, in words typed out (come to slowly), this tick and the last; kept at its darkest until then (ms; 0: not). */
    private static float dim, dimO;
    private static long darkestUntil;
    /** For tests: how many keys that were not the one have been typed, how many times it has been drawn; what a key that was the one was last heard as, and how many have been. */
    private static int wrongs, drawn, rights;
    private static float dimDrawn;
    @Nullable
    private static ResourceLocation heard;

    private MementoScreen() {
        super(Component.empty());
    }

    // ---------------------------------------------------------------- what is typed

    /** It sits down with these words (which of MementoMori's, each in four bits of that number), for that long (ticks). */
    static void begin(int packed, int ticks) {
        phrases = new String[MementoMori.PHRASES_EACH];
        for (int i = 0; i < phrases.length; i++) {
            phrases[i] = MementoMori.PHRASES[Math.floorMod(packed >> 4 * i & 15, MementoMori.PHRASES.length)];
        }
        typing = letter = told = 0;
        began = wordAt = Util.getMillis();
        ends = began + ticks * 50L;
        rightAt = wrongAt = toldAt = darkestUntil = 0;
        on = true;
        Minecraft.getInstance().setScreen(new MementoScreen());
    }

    /** The server says that many of its words are typed out. */
    static void typed(int done) {
        told = done;
        if (done > typing) {
            // (Typed out some other way than by these keys: on to the next all the same.)
            typing = done;
            letter = 0;
            wordAt = Util.getMillis();
        }
    }

    /** It sits with them no more (up again, or its time gone). */
    static void over() {
        if (on && phrases.length > 0 && typing >= phrases.length) {
            // (All of them typed: at its darkest a moment more, as it gets up.)
            darkestUntil = Util.getMillis() + DARKEST_MS;
        }
        on = false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof MementoScreen) {
            mc.setScreen(null);
        }
    }

    static boolean on() {
        return on;
    }

    /** Each tick it sits with them: shown again if something else was (the game's menu, closed); the server told again what it has not answered. */
    static void eachTick() {
        if (!on) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null) {
            mc.setScreen(new MementoScreen());
        }
        if (typing > told && Util.getMillis() - toldAt > TELL_AGAIN_MS) {
            tell();
        }
    }

    /**
     * Each tick, sat with them or not: how dark all else is, towards what its words typed out make it (quickly darker, slowly
     * light again); none of it, once it sits with them no more.
     */
    static void darken() {
        dimO = dim;
        float wants = on || Util.getMillis() < darkestUntil ? Math.min(typing, phrases.length) : 0;
        dim += (wants - dim) * (wants > dim ? 0.2F : 0.13F);
        if (Math.abs(wants - dim) < 0.004F) {
            dim = wants;
        }
    }

    /** Nothing of it left (out of the world). */
    static void light() {
        dim = dimO = 0;
        darkestUntil = 0;
    }

    /**
     * All else that is seen, darker for its words typed out (over the whole of what is drawn so far, {@code width} by
     * {@code height}): all of it, and towards its edges more (the game's own vignette, as it darkens the edges of what is
     * seen). Its keys are drawn after this, as bright as ever; client/MementoClient draws it where this screen is not what
     * shows (the game's menu over it; going light again, once it is up).
     */
    static void dim(GuiGraphics graphics, int width, int height, float partial) {
        float level = Mth.lerp(partial, dimO, dim);
        if (level <= 0.004F) {
            return;
        }
        float all = Math.min(DIM_MOST, 1 - (float) Math.pow(1 - DIM_EACH, level)), edges = Math.min(1, EDGES_EACH * level);
        graphics.fill(0, 0, width, height, Math.round(255 * all) << 24);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR, GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO);
        graphics.setColor(edges, edges, edges, 1);
        graphics.blit(VIGNETTE, 0, 0, -90, 0, 0, width, height, width, height);
        graphics.setColor(1, 1, 1, 1);
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        dimDrawn = all;
    }

    private static void tell() {
        toldAt = Util.getMillis();
        PacketDistributor.sendToServer(new MementoStepPayload(MementoStepPayload.PHRASE, told));
    }

    private static void play(SoundEvent sound, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    /** The letter that is next in the word being typed (what is between its words is not typed); 0: none left. */
    private static char next() {
        if (!on || typing >= phrases.length) {
            return 0;
        }
        String phrase = phrases[typing];
        int seen = 0;
        for (int i = 0; i < phrase.length(); i++) {
            char c = phrase.charAt(i);
            if (Character.isLetter(c) && seen++ == letter) {
                return c;
            }
        }
        return 0;
    }

    /** A key typed: the one that is next, and it is; any other letter: heard, no more. */
    private static void type(char c) {
        char wants = next();
        if (wants == 0 || !Character.isLetter(c)) {
            return;
        }
        long now = Util.getMillis();
        if (Character.toLowerCase(c) != wants) {
            wrongAt = now;
            wrongs++;
            play(ModSounds.MENU_BUZZER.value(), 1.1F, 0.5F);
            return;
        }
        letter++;
        rightAt = now;
        // (As a letter of OMORI's text box is heard: its own letter sound, a little higher or lower each time, as there.)
        SoundEvent letterSound = ModSounds.MESSAGE_TEXT.value();
        play(letterSound, 1 + ((float) Math.random() * 2 - 1) * 0.1F, 0.75F);
        heard = letterSound.getLocation();
        rights++;
        if (letter >= MementoMori.letters(phrases[typing])) {
            // Typed out: the server told (if it has said all those before are), the next laid out.
            boolean inTurn = typing == told;
            typing++;
            letter = 0;
            wordAt = now;
            if (inTurn) {
                tell();
            }
        }
    }

    // ---------------------------------------------------------------- the screen

    @Override
    protected void init() {
        // (Nothing here to point at.)
        GLFW.glfwSetInputMode(Minecraft.getInstance().getWindow().getWindow(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_HIDDEN);
    }

    @Override
    public void removed() {
        GLFW.glfwSetInputMode(Minecraft.getInstance().getWindow().getWindow(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean charTyped(char c, int modifiers) {
        type(c);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            // (The game's own menu: this is back as that is closed.)
            Minecraft mc = Minecraft.getInstance();
            mc.setScreen(null);
            mc.pauseGame(false);
        }
        return true;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        return true;
    }

    /** Nothing behind it but the world: its OMORI, sat there. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    /** A word laid out: each of its keys' place from the left of its line ({x, line}), a key a letter; what is between two words is a gap, and never begins a line. */
    private static List<int[]> laid(String phrase, int most) {
        List<int[]> keys = new ArrayList<>();
        int x = 0, line = 0;
        for (String word : phrase.split(" ")) {
            int wide = word.length() * STEP - (STEP - KEY);
            if (x > 0 && x + GAP + wide > most) {
                line++;
                x = 0;
            } else if (x > 0) {
                x += GAP;
            }
            for (int i = 0; i < word.length(); i++) {
                keys.add(new int[]{x, line});
                x += STEP;
            }
            x -= STEP - KEY;
        }
        return keys;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (!on) {
            return;
        }
        drawn++;
        // All else darker for its words typed out: under everything of its own.
        dim(graphics, width, height, partialTick);
        long now = Util.getMillis();
        int most = Math.min(width - 2 * PORTRAIT, 384);
        boolean all = typing >= phrases.length;
        String phrase = all ? "" : phrases[typing];
        List<int[]> keys = laid(phrase, most);
        int lines = keys.isEmpty() ? 1 : keys.get(keys.size() - 1)[1] + 1;
        // How wide each of its lines is.
        int[] wide = new int[lines];
        for (int[] key : keys) {
            wide[key[1]] = Math.max(wide[key[1]], key[0] + KEY);
        }
        int bottom = height - 30, top = bottom - lines * LINE + (LINE - KEY);
        // Dark behind them, for them to be read over whatever is there: from nothing above them to its darkest under them.
        graphics.fillGradient(0, top - 46, width, top - 6, 0x00000000, 0x99000000);
        graphics.fill(0, top - 6, width, height, 0x99000000);

        // How many of its words are typed out, and its time left.
        int pips = phrases.length, pipsWide = pips * 9 - 3, px = (width - pipsWide) / 2, py = top - 26;
        for (int i = 0; i < pips; i++) {
            boolean done = i < typing, now_ = i == typing;
            int x = px + i * 9;
            graphics.fill(x - 1, py - 1, x + 7, py + 7, 0xFF030B0C);
            graphics.fill(x, py, x + 6, py + 6, done ? JUICE : now_ && now / 350 % 2 == 0 ? 0xFF3A4648 : 0xFF151C1D);
            if (done) {
                graphics.fill(x + 1, py + 1, x + 3, py + 2, LIGHT);
            }
        }
        float left = Mth.clamp((ends - now) / (float) Math.max(1, ends - began), 0, 1);
        int barWide = 96, bx = (width - barWide) / 2, by = py + 11;
        graphics.fill(bx - 1, by - 1, bx + barWide + 1, by + 3, 0xFF030B0C);
        graphics.fill(bx, by, bx + barWide, by + 2, 0xFF151C1D);
        boolean late = ends - now < 5000;
        graphics.fill(bx, by, bx + Math.round(barWide * left), by + 2, late && now / 200 % 2 == 0 ? 0xFFFF5050 : late ? 0xFFFFA0A0 : 0xFFFFFFFF);

        // Its keys.
        RenderSystem.enableBlend();
        float comes = Mth.clamp((now - wordAt) / (float) COMES_MS, 0, 1);
        int shake = now - wrongAt < WRONG_MS ? (int) Math.round(Math.sin((now - wrongAt) / 22.0) * 2.4 * (1 - (now - wrongAt) / (float) WRONG_MS)) : 0;
        for (int i = 0, n = 0; i < phrase.length(); i++) {
            char c = phrase.charAt(i);
            if (!Character.isLetter(c)) {
                continue;
            }
            int[] key = keys.get(n);
            char big = Character.toUpperCase(c);
            int x = (width - wide[key[1]]) / 2 + key[0], y = top + key[1] * LINE;
            // (Laid out one after another as its word comes: each a moment after the one before it.)
            float in = Mth.clamp(comes * (1 + keys.size() * 0.12F) - n * 0.12F, 0, 1);
            if (n < letter) {
                // Typed: down in its line, dark, JUICE's blue.
                float sunk = n == letter - 1 ? Mth.clamp((now - rightAt) / (float) SINK_MS, 0, 1) : 1;
                int[] uv = KeySprites.menuFrame(big);
                graphics.setColor(Mth.lerp(sunk, 1, 0.16F), Mth.lerp(sunk, 1, 0.52F), Mth.lerp(sunk, 1, 0.58F), 1);
                graphics.blit(KeySprites.MENU, x, y + Math.round(2 * sunk), KEY, KEY, uv[0], uv[1], KeySprites.SIZE, KeySprites.SIZE, KeySprites.MENU_W, KeySprites.MENU_H);
            } else if (n == letter) {
                // The one that is next: up out of its line, as the hangman's keys stand (their own three pictures), marked under it.
                int[] uv = KeySprites.mapFrame(big, KeySprites.steppingFrame(now));
                int up = 3 + (now / 300 % 2 == 0 ? 0 : 1);
                graphics.setColor(1, shake != 0 ? 0.55F : 1, shake != 0 ? 0.55F : 1, in);
                graphics.blit(KeySprites.MAP, x + shake, y - up, KEY, KEY, uv[0], uv[1], KeySprites.SIZE, KeySprites.SIZE, KeySprites.MAP_W, KeySprites.MAP_H);
                graphics.setColor(1, 1, 1, 1);
                graphics.fill(x + 3, y + KEY, x + KEY - 3, y + KEY + 1, shake != 0 ? 0xFFFF5050 : LIGHT);
            } else {
                int[] uv = KeySprites.menuFrame(big);
                graphics.setColor(0.8F, 0.8F, 0.8F, in);
                graphics.blit(KeySprites.MENU, x, y + Math.round(4 * (1 - in)), KEY, KEY, uv[0], uv[1], KeySprites.SIZE, KeySprites.SIZE, KeySprites.MENU_W, KeySprites.MENU_H);
            }
            n++;
        }
        graphics.setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
        // What to do, said under them (nothing left to type: nothing said).
        if (!all) {
            Component hint = Component.translatable("followup.omori.memento_mori.type");
            graphics.drawString(font, hint, (width - font.width(hint)) / 2, bottom + 8, 0xFF8FA6A8, false);
        }
    }

    // ---------------------------------------------------------------- for tests

    /** For tests: {whether it sits with its words (1), which of them is being typed, how many of its letters are, how many the server has said are typed out, how many wrong keys so far, how many times it has been drawn}. */
    public static int[] stateForTests() {
        return new int[]{on ? 1 : 0, typing, letter, told, wrongs, drawn};
    }

    /** For tests: {how dark all else is now, in words typed out; how much of its light all of it was last drawn without (0 to 1)}. */
    public static float[] dimForTests() {
        return new float[]{dim, dimDrawn};
    }

    /** For tests: what the last key that was the one was heard as (a sound's name), or null. */
    @Nullable
    public static ResourceLocation heardForTests() {
        return heard;
    }

    /** For tests: how many keys that were the one have been typed so far. */
    public static int rightsForTests() {
        return rights;
    }

    /** For tests: the word being typed now (as it is typed: its letters and what is between its words), or null. */
    public static String phraseForTests() {
        return on && typing < phrases.length ? phrases[typing] : null;
    }

    /** For tests: that key typed, as from its keyboard. */
    public static void typeForTests(char c) {
        type(c);
    }

    /** For tests: whether this is what is shown now. */
    public static boolean shownForTests() {
        return Minecraft.getInstance().screen instanceof MementoScreen;
    }

    /** For tests: where a word's keys are laid out in a line that wide: {how many lines, how wide its widest}. */
    public static int[] laidForTests(String phrase, int most) {
        List<int[]> keys = laid(phrase, most);
        int wide = 0;
        for (int[] key : keys) {
            wide = Math.max(wide, key[0] + KEY);
        }
        return new int[]{keys.isEmpty() ? 0 : keys.get(keys.size() - 1)[1] + 1, wide, keys.size()};
    }
}
