package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.hangman.Hangman;
import com.omori.omorimod.hangman.KeyData;
import com.omori.omorimod.network.HangmanCrashPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * OMORI's HANGMAN MENU (OmoriSource "Omori BlackLetterMenu"), on OMORI's 640 x 480 screen like the OMORI menu: the KEYS
 * with their clues and a check box (right / wrong), the hangman drawn in chalk one part per wrong KEY (re-drawn every
 * time it opens, with the chalk sound), the wrong KEYS beside it and the word at the bottom, its letters flipping in a
 * wave once it is complete. With 14 wrong KEYS the hangman is finished: the heartbeat, "something" fades in, the
 * windows glitch and the game closes; from then on it stays inert (the glitched drawing, no hangman).
 */
public class HangmanScreen extends Screen {

    private static final int W = 640, H = 480;
    private static final float TEXT_SCALE = 1.4F;
    private static final int WHITE = 0xFFFFFFFF, BLACK = 0xFF000000;
    private static final String KEY = "hangman." + OmoriMod.MOD_ID + ".";

    private static final ResourceLocation SHEET = OmoriSprites.rl("textures/hangman/hangman_sheet.png");
    private static final int SHEET_W = 500, SHEET_H = 858;
    private static final ResourceLocation STATES = OmoriSprites.rl("textures/hangman/hangmanstates.png");
    private static final ResourceLocation SOMETHING = OmoriSprites.rl("textures/hangman/hangman_something.png");
    private static final int SOMETHING_W = 472, SOMETHING_H = 1490;

    /** Window_OmoBlackLetterList: x 0, y 105, 386 x 305, padding 10, rows of 35. */
    private static final int LIST_Y = 105, LIST_W = 386, LIST_H = 305, LIST_PAD = 10, ROW = 35;
    private static final int VISIBLE_ROWS = (LIST_H - LIST_PAD * 2) / ROW;
    /** Window_OmoHangmanBody: 254 x 410 on the right. */
    private static final int BODY_X = W - 254, BODY_W = 254, BODY_H = 410;
    /** Window_OmoBlackLetterWord: the bottom 70 px. */
    private static final int WORD_Y = H - 70;

    /** The hangman's parts, in the order the wrong KEYS draw them: name, place (x, y), source on HANGMAN_Sheet, grows down. */
    private record Part(String name, int x, int y, int u, int v, int w, int h, boolean vertical) {
    }

    private static final Part[] PARTS = {
            new Part("rope", 71, 76, 253, 447, 21, 63, true),
            new Part("base1", 84, 75, 277, 447, 82, 21, false),
            new Part("base2", 158, 88, 253, 513, 21, 246, true),
            new Part("base3", 88, 324, 277, 471, 126, 15, false),
            new Part("head", 46, 131, 277, 489, 64, 63, true),
            new Part("body", 68, 180, 344, 489, 38, 52, true),
            new Part("rightArm", 77, 192, 385, 489, 7, 28, true),
            new Part("leftArm", 87, 190, 395, 489, 7, 32, true),
            new Part("rightLeg", 75, 228, 344, 544, 12, 35, true),
            new Part("leftLeg", 93, 228, 359, 544, 10, 32, true),
            new Part("rightEye", 62, 165, 277, 555, 12, 7, false),
            new Part("leftEye", 81, 161, 292, 555, 16, 7, false),
            new Part("mouth", 74, 172, 277, 565, 11, 7, false),
            new Part("hair", 47, 134, 277, 582, 65, 104, true),
    };

    /** Closes the game when the HANGMAN fails (tests replace it). */
    public static Runnable closeGame = () -> Minecraft.getInstance().stop();

    private final KeyData keys;
    private final Hangman.State state;
    private final boolean inert;
    /** The wrong KEYS in the order they were found. */
    private final List<Character> wrong = new ArrayList<>();

    // Hangman body (Window_OmoHangmanBody).
    private final float[] partSize = new float[PARTS.length];
    private final float[] letterAlpha;
    private int drawnIndex;
    private int partAnimating = -1;
    private int partDuration;
    private int animationDelay = 30;

    // The word (Window_OmoBlackLetterWord): one flipping letter per letter of the word.
    private final List<Flip> wordLetters = new ArrayList<>();
    private int spinIndex;

    // List.
    private int index;
    private int topRow;

    // Crash.
    private boolean crashing;
    private int crashFrame;
    private float somethingAlpha;
    private int glitchSlices;
    private long glitchSeed;
    /** Scene_BaseEX's queue: each step runs every frame until it returns true. */
    private final ArrayDeque<BooleanSupplier> queue = new ArrayDeque<>();
    private SoundInstance heartbeat;

    // Placement and frame timing.
    private float scale = 1, originX, originY;
    private long lastFrameMillis = -1;
    private double frameDebt;

    /** A letter sprite's horizontal flip (Sprite_OmoBlackletter.setupFlip). */
    private static final class Flip {
        final char letter;
        final float x;
        float scaleX = 1;
        int direction;
        int duration;
        int times;

        Flip(char letter, float x) {
            this.letter = letter;
            this.x = x;
        }

        void setup() {
            direction = -1;
            duration = 15;
            times = 1;
        }

        void update() {
            if (direction == 0 || duration <= 0) {
                return;
            }
            scaleX = (scaleX * (duration - 1) + direction) / duration;
            duration--;
            if (duration <= 0) {
                if (times > 0) {
                    direction = -direction;
                    duration = 15;
                    times--;
                } else {
                    direction = 0;
                }
            }
        }
    }

    public HangmanScreen(KeyData keys) {
        super(Component.translatable(KEY + "title"));
        this.keys = keys;
        this.state = Hangman.state(keys);
        this.inert = keys.inert();
        for (String letter : keys.letters()) {
            if (!Hangman.isCorrect(letter.charAt(0))) {
                wrong.add(letter.charAt(0));
            }
        }
        letterAlpha = new float[wrong.size()];
        float x = 29;
        for (char letter : Hangman.WORD.toCharArray()) {
            if (letter == ' ') {
                x += 20;
            } else {
                wordLetters.add(new Flip(keys.has(letter) ? letter : ' ', x));
                x += 29;
            }
        }
    }

    /** The HANGMAN key: only once the first KEY is found (else the buzzer). */
    public static void open() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        KeyData keys = Hangman.get(mc.player);
        // (None, or none any more: ABBI beaten and not forgiven, abyss/TheAbyss.)
        if (keys.letters().isEmpty() || com.omori.omorimod.abyss.AbyssStatePayload.abbiGone()) {
            play(ModSounds.MENU_BUZZER.value(), 1, 1);
            return;
        }
        mc.setScreen(new HangmanScreen(keys));
        play(ModSounds.MENU_OPEN.value(), 1, 1);
    }

    private static void play(SoundEvent sound, float volume, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    /** For tests: whether the hangman's crash has started. */
    public boolean crashing() {
        return crashing;
    }

    /** For tests: how many parts of the hangman are drawn so far. */
    public int drawnParts() {
        return partAnimating >= 0 ? drawnIndex - 1 : drawnIndex;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return !failing();
    }

    /** Failed and not yet crashed: no way out (OMORI's menu ignores cancel too). */
    private boolean failing() {
        return state == Hangman.State.FAILED && !inert;
    }

    @Override
    protected void init() {
        double guiScale = Minecraft.getInstance().getWindow().getGuiScale();
        double fit = Math.min(width * guiScale / W, height * guiScale / H);
        double pixels = fit >= 1 ? Math.floor(fit) : fit;
        scale = (float) (pixels / guiScale);
        originX = (width - W * scale) / 2;
        originY = (height - H * scale) / 2;
        if (failing() && !crashing) {
            // OMORI fades the music out as the failed HANGMAN opens.
            Minecraft.getInstance().getMusicManager().stopPlaying();
        }
    }

    @Override
    public void tick() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !ClassUtil.hasClass(player, OmoriClassRules.OMORI)) {
            onClose();
        }
    }

    @Override
    public void removed() {
        if (heartbeat != null) {
            Minecraft.getInstance().getSoundManager().stop(heartbeat);
        }
    }

    // ---------------------------------------------------------------- input

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (failing()) {
            return true;
        }
        if (OmoriKeys.HANGMAN.matches(key, scanCode)) {
            onClose();
            return true;
        }
        switch (key) {
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> move(-1);
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> move(1);
            case GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_BACKSPACE -> onClose();
            default -> {
                return super.keyPressed(key, scanCode, modifiers);
            }
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!failing() && scrollY != 0) {
            move(scrollY > 0 ? -1 : 1);
        }
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (failing()) {
            return true;
        }
        float x = (float) ((mouseX - originX) / scale), y = (float) ((mouseY - originY) / scale);
        if (x >= 0 && x < LIST_W && y >= LIST_Y + LIST_PAD && y < LIST_Y + LIST_H - LIST_PAD) {
            int row = topRow + (int) ((y - LIST_Y - LIST_PAD) / ROW);
            if (row < Hangman.ALPHABET.length() && row != index) {
                index = row;
                play(ModSounds.MENU_CURSOR.value(), 1, 1);
            }
        }
        return true;
    }

    private void move(int by) {
        int count = Hangman.ALPHABET.length();
        index = Math.floorMod(index + by, count);
        if (index < topRow) {
            topRow = index;
        } else if (index >= topRow + VISIBLE_ROWS) {
            topRow = index - VISIBLE_ROWS + 1;
        }
        play(ModSounds.MENU_CURSOR.value(), 1, 1);
    }

    // ---------------------------------------------------------------- 60 fps updates, like OMORI

    private void updateFrames() {
        long now = Util.getMillis();
        if (lastFrameMillis < 0) {
            lastFrameMillis = now;
            step();
            return;
        }
        frameDebt += (now - lastFrameMillis) * 60 / 1000.0;
        lastFrameMillis = now;
        // After a hitch, catch up a little at most.
        frameDebt = Math.min(frameDebt, 10);
        while (frameDebt >= 1) {
            frameDebt--;
            step();
        }
    }

    private void step() {
        updateBody();
        updateWord();
        if (crashing) {
            updateQueue();
        } else if (failing() && !bodyBusy()) {
            startCrash();
        }
    }

    private boolean bodyBusy() {
        return drawnIndex < wrong.size() || partAnimating >= 0;
    }

    /** Window_OmoHangmanBody.updateBlackLetterIndex / updateBodyAnimations. */
    private void updateBody() {
        if (inert) {
            return;
        }
        if (partAnimating < 0 && animationDelay > 0) {
            animationDelay--;
        } else if (partAnimating < 0 && drawnIndex < wrong.size()) {
            partAnimating = drawnIndex;
            partDuration = PARTS[drawnIndex].name().equals("mouth") ? 2 : 20;
            drawnIndex++;
            animationDelay = 30;
        }
        if (partAnimating >= 0) {
            Part part = PARTS[partAnimating];
            int d = partDuration;
            float full = part.vertical() ? part.h() : part.w();
            partSize[partAnimating] = (partSize[partAnimating] * (d - 1) + full) / d;
            letterAlpha[partAnimating] = (letterAlpha[partAnimating] * (d - 1) + 1) / d;
            if (partDuration >= 20) {
                // SE_chalk: volume 60, pitch 70 to 149.
                play(ModSounds.HANGMAN_CHALK.value(), 0.6F, (70 + RandomSource.create().nextInt(80)) / 100F);
            }
            partDuration--;
            if (partDuration <= 0) {
                partAnimating = -1;
            }
        }
    }

    /** Window_OmoBlackLetterWord.updateLetterAnimation: once the word is complete, its letters flip in a wave. */
    private void updateWord() {
        wordLetters.forEach(Flip::update);
        if (state != Hangman.State.COMPLETE || wordLetters.isEmpty()) {
            return;
        }
        if (spinIndex > 0) {
            Flip last = wordLetters.get(spinIndex - 1);
            if (last.direction == -1 && last.duration <= 3) {
                wordLetters.get(spinIndex).setup();
                spinIndex = (spinIndex + 1) % wordLetters.size();
            }
        } else if (wordLetters.get(wordLetters.size() - 1).direction == 0) {
            wordLetters.get(0).setup();
            spinIndex = 1 % wordLetters.size();
        }
    }

    /** Scene_OmoBlackLetterMenu.startCrash. */
    private void startCrash() {
        crashing = true;
        crashFrame = 0;
        // OMORI turns on switch 45 (inert) and saves before it closes.
        PacketDistributor.sendToServer(HangmanCrashPayload.INSTANCE);
        heartbeat = new SimpleSoundInstance(ModSounds.HANGMAN_HEARTBEAT.value(), SoundSource.MASTER, 0.5F, 1,
                SoundInstance.createUnseededRandom(), 0, 0, 0) {
            {
                looping = true;
                relative = true;
                attenuation = SoundInstance.Attenuation.NONE;
            }
        };
        Minecraft.getInstance().getSoundManager().play(heartbeat);
        // "something" fades in: +50 opacity per frame, for 24 frames.
        queue.add(() -> {
            crashFrame++;
            somethingAlpha = Math.min(1, somethingAlpha + 50 / 255F);
            return crashFrame >= 24;
        });
        for (int i = 0; i < 4; i++) {
            queueGlitch(2);
        }
        queue.add(() -> {
            closeGame.run();
            return true;
        });
    }

    /** queueGlitch(2, 0): the windows split into 15 to 24 sliding slices for 2 frames, with mini_sme_move. */
    private void queueGlitch(int duration) {
        queue.add(() -> {
            play(ModSounds.HANGMAN_GLITCH.value(), 1, 1);
            RandomSource random = RandomSource.create();
            glitchSeed = random.nextLong();
            glitchSlices = 15 + random.nextInt(10);
            return true;
        });
        int[] left = {duration};
        queue.add(() -> left[0]-- <= 0);
        queue.add(() -> {
            glitchSlices = 0;
            return true;
        });
    }

    /** Runs the queue's steps in order; a step that isn't done yet waits for the next frame. */
    private void updateQueue() {
        while (!queue.isEmpty() && queue.peek().getAsBoolean()) {
            queue.poll();
        }
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // The world stays visible around the windows, as in the OMORI menu.
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        updateFrames();
        if (glitchSlices > 0) {
            drawGlitched(graphics);
        } else {
            drawScaled(graphics, 0);
        }
    }

    /** PIXI's GlitchFilter, roughly: horizontal bands of the windows shifted sideways by random amounts. */
    private void drawGlitched(GuiGraphics graphics) {
        RandomSource random = RandomSource.create(glitchSeed);
        float[] cuts = new float[glitchSlices + 1];
        for (int i = 1; i < glitchSlices; i++) {
            cuts[i] = random.nextFloat() * H;
        }
        cuts[glitchSlices] = H;
        Arrays.sort(cuts);
        for (int i = 0; i < glitchSlices; i++) {
            int y0 = (int) Math.floor(originY + cuts[i] * scale), y1 = (int) Math.ceil(originY + cuts[i + 1] * scale);
            if (y1 <= y0) {
                continue;
            }
            float offset = (random.nextFloat() * 2 - 1) * 100;
            graphics.enableScissor(0, y0, width, y1);
            drawScaled(graphics, offset);
            graphics.disableScissor();
        }
    }

    private void drawScaled(GuiGraphics graphics, float offsetX) {
        graphics.pose().pushPose();
        graphics.pose().translate(originX + offsetX * scale, originY, 0);
        graphics.pose().scale(scale, scale, 1);
        drawHeader(graphics);
        drawHelp(graphics);
        drawList(graphics);
        drawBody(graphics);
        drawWord(graphics);
        if (somethingAlpha > 0) {
            RenderSystem.enableBlend();
            graphics.setColor(1, 1, 1, somethingAlpha);
            // At (440, 150), a tenth of its size.
            graphics.blit(SOMETHING, 440, 150, Math.round(SOMETHING_W * 0.1F), Math.round(SOMETHING_H * 0.1F), 0, 0,
                    SOMETHING_W, SOMETHING_H, SOMETHING_W, SOMETHING_H);
            graphics.setColor(1, 1, 1, 1);
        }
        graphics.pose().popPose();
    }

    private void drawHeader(GuiGraphics graphics) {
        OmoriMenuScreen.box(graphics, 0, 0, LIST_W, 45);
        // drawBlackLetterText("HANGMAN", 5, 2, 26) inside a 4 px padding.
        String title = Component.translatable(KEY + "title").getString();
        float x = 9;
        for (char letter : title.toCharArray()) {
            if (letter >= 'A' && letter <= 'Z') {
                menuLetter(graphics, letter, x, 6, 1, 1);
            }
            x += 26;
        }
    }

    private void drawHelp(GuiGraphics graphics) {
        OmoriMenuScreen.box(graphics, 0, 45, LIST_W, 60);
        drawText(graphics, Component.translatable(KEY + "collect"), 9, 45 + 4 - 7, 40, 22, LIST_W - 18);
        drawText(graphics, Component.translatable(KEY + "incorrect"), 9, 45 + 4 + 15, 40, 22, LIST_W - 18);
    }

    private void drawList(GuiGraphics graphics) {
        OmoriMenuScreen.box(graphics, 0, LIST_Y, LIST_W, LIST_H);
        int contentW = LIST_W - LIST_PAD * 2;
        for (int row = 0; row < VISIBLE_ROWS && topRow + row < Hangman.ALPHABET.length(); row++) {
            int i = topRow + row;
            char letter = Hangman.ALPHABET.charAt(i);
            int x = LIST_PAD, y = LIST_Y + LIST_PAD + row * ROW;
            drawText(graphics, Hangman.clue(letter), x + 75, y - 5, ROW, 24, contentW - 135);
            menuLetter(graphics, letter, x + 35, y, 1, 1);
            // The check box: white, 3 px thick, 29 px.
            int bx = x + contentW - (ROW + 10), by = y + 3, size = ROW - 6;
            graphics.fill(bx, by, bx + size, by + size, WHITE);
            graphics.fill(bx + 3, by + 3, bx + size - 3, by + size - 3, BLACK);
            if (keys.has(letter)) {
                int icon = Hangman.isCorrect(letter) ? 0 : 1;
                RenderSystem.enableBlend();
                graphics.blit(STATES, bx + 5, by + 4, icon * 20, 0, 20, 20, 40, 20);
            }
            if (i == index) {
                // OMORI's hand: 8 px in, centred on the row.
                OmoriMenuScreen.hand(graphics, 8, LIST_Y + LIST_PAD + row * ROW + ROW / 2F - 7, !failing());
            }
        }
        // Scroll arrows when there is more above / below.
        if (topRow > 0) {
            triangle(graphics, LIST_W - 14, LIST_Y + 10, true);
        }
        if (topRow + VISIBLE_ROWS < Hangman.ALPHABET.length()) {
            triangle(graphics, LIST_W - 14, LIST_Y + LIST_H - 10, false);
        }
    }

    private static void triangle(GuiGraphics graphics, int cx, int cy, boolean up) {
        for (int i = 0; i < 5; i++) {
            int y = up ? cy - 2 + i : cy + 2 - i;
            graphics.fill(cx - i, y, cx + i + 1, y + 1, WHITE);
        }
    }

    private void drawBody(GuiGraphics graphics) {
        OmoriMenuScreen.box(graphics, BODY_X, 0, BODY_W, BODY_H);
        RenderSystem.enableBlend();
        if (inert) {
            // The glitched drawing, moved into the body's container (25 px lower), as OMORI does.
            graphics.blit(SHEET, BODY_X + 3, 25 + 3, 253, 4, 247, 403, SHEET_W, SHEET_H);
            return;
        }
        graphics.blit(SHEET, BODY_X + 3, 3, 2, 1, 247, 403, SHEET_W, SHEET_H);
        for (int i = 0; i < PARTS.length; i++) {
            Part part = PARTS[i];
            boolean done = i < drawnIndex && i != partAnimating;
            float size = done ? (part.vertical() ? part.h() : part.w()) : partSize[i];
            int w = part.vertical() ? part.w() : Math.round(size);
            int h = part.vertical() ? Math.round(size) : part.h();
            if (w > 0 && h > 0 && i < drawnIndex) {
                // Sprite.width / height crop the frame: the chalk line is revealed from its start.
                graphics.blit(SHEET, BODY_X + part.x(), 25 + part.y(), part.u(), part.v(), w, h, SHEET_W, SHEET_H);
            }
        }
        for (int i = 0; i < wrong.size(); i++) {
            float alpha = i < drawnIndex && i != partAnimating ? 1 : letterAlpha[i];
            if (alpha > 0) {
                // Centre-anchored, 7 per row.
                menuLetter(graphics, wrong.get(i), BODY_X + 24 + (i % 7) * 34 - 16, 24 + (i / 7) * 34 - 16, 1, alpha);
            }
        }
    }

    private void drawWord(GuiGraphics graphics) {
        OmoriMenuScreen.box(graphics, 0, WORD_Y, W, 70);
        // Mid-flip letters are mirrored (negative scale): their back faces must be drawn too.
        RenderSystem.disableCull();
        for (Flip flip : wordLetters) {
            float cx = flip.x, cy = WORD_Y + 34;
            graphics.pose().pushPose();
            graphics.pose().translate(cx, cy, 0);
            graphics.pose().scale(flip.scaleX, 1, 1);
            if (flip.letter == ' ') {
                // The blank: a 27 x 2 line at the bottom of its 32 px square.
                graphics.fill(-16 + 1, -16 + 30, -16 + 28, -16 + 32, WHITE);
            } else {
                menuLetter(graphics, flip.letter, -16, -16, 1, 1);
            }
            graphics.pose().popPose();
        }
        graphics.flush();
        RenderSystem.enableCull();
    }

    /** A letter from Blackletters_menu (32 x 32). */
    private static void menuLetter(GuiGraphics graphics, char letter, float x, float y, float size, float alpha) {
        int[] uv = KeySprites.menuFrame(letter);
        RenderSystem.enableBlend();
        graphics.setColor(1, 1, 1, alpha);
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(size, size, 1);
        graphics.blit(KeySprites.MENU, 0, 0, uv[0], uv[1], KeySprites.SIZE, KeySprites.SIZE, KeySprites.MENU_W, KeySprites.MENU_H);
        graphics.pose().popPose();
        graphics.setColor(1, 1, 1, 1);
    }

    /**
     * RPG Maker's drawText(text, x, y, maxWidth, lineHeight) at a font size: vertically centred in the line, squeezed
     * to maxWidth when longer.
     */
    private void drawText(GuiGraphics graphics, Component text, float x, float y, float lineHeight, float fontSize, float maxWidth) {
        Component styled = OmoriMenuScreen.text(text.copy());
        float textScale = TEXT_SCALE * fontSize / 24;
        float width = font.width(styled) * textScale;
        float squeeze = width > maxWidth ? maxWidth / width : 1;
        graphics.pose().pushPose();
        graphics.pose().translate(x, y + (lineHeight - font.lineHeight * textScale) / 2, 0);
        graphics.pose().scale(textScale * squeeze, textScale, 1);
        graphics.drawString(font, styled, 0, 0, WHITE, false);
        graphics.pose().popPose();
    }
}
