package com.omori.omorimod.client;

import com.omori.omorimod.OmoriClientConfig;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.OmoriMessagePayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.util.RandomSource;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

import javax.annotation.Nullable;
import java.util.List;

/**
 * OMORI's message window (OmoriSource "Omori BASE" Window_Message) for the mod's pop-up lines: 608 x 112 (4 rows of
 * 24) at the bottom of OMORI's 640 x 480 screen, black with a white border, opening and closing from its middle in 10
 * frames, the text typed one letter a frame (OMORI's speed) in its font, with the name box above it when someone
 * speaks. Here nobody presses a key to go on: each line stays a moment once typed, then the box closes; a new line
 * replaces the one shown at once (they never pile up).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class OmoriMessageBox {

    private static final ResourceLocation LAYER_ID = OmoriSprites.rl("message_box");

    // OMORI pixels.
    private static final int BOX_W = 608, BOX_H = 112, PADDING = 8, NEW_LINE_X = 10, ROW = 24, ROWS = 4;
    /** The text a little lower in the box (the user, 2026-12-20: "un poquito mas abajo [...] para evitar que se choquen con los bordes algunos caracteres"). */
    private static final int TEXT_DOWN = 4;
    private static final int NAME_PADDING = 12, NAME_ROW = 20, NAME_GAP = 2;
    private static final int CHOICE_PADDING = 12, CHOICE_ROW = 28;
    /** "Mari?"'s face box: her 106 px face and its border. */
    private static final int FACE_PADDING = 6, FACE_BOX = MariFaces.SIZE + FACE_PADDING * 2;
    /** OMORI's message font (size 28): capitals about 18 of its pixels high. */
    private static final float TEXT_SCALE = 2.3F;
    /** Window skin text color 4: the name box, and words OMORI highlights. */
    public static final int YELLOW = 0xFFD966;
    private static final int WHITE = 0xFFFFFFFF, BLACK = 0xFF000000;
    /** GUI units kept free under the box for the hotbar and OMORI's bars; under it down low (see toBox). */
    private static final int BOTTOM_MARGIN = 56, LOW_MARGIN = 4;

    // Timing, at OMORI's 60 frames a second.
    static final float OPEN_FRAMES = 255 / 25F;
    private static final long HOLD_MS = 1500, HOLD_PER_CHAR_MS = 30;

    private record Line(@Nullable Component speaker, Component text) {
    }

    @Nullable
    private static Line current;
    private static long shownAt;
    /** Letters typed so far that had their sound. */
    private static int sounded;
    static final int LETTERS_PER_SOUND = 2;
    @Nullable
    private static Long closingAt;

    static {
        OmoriMessagePayload.clientHandler = payload -> show(payload.speaker().orElse(null), payload.text());
    }

    private OmoriMessageBox() {
    }

    public static void show(Component text) {
        show(null, text);
    }

    public static void show(@Nullable Component speaker, Component text) {
        long now = Util.getMillis();
        // The box goes on from however open it is: the old line just goes, and the new one is typed out.
        float open = current == null ? 0 : openness(now);
        start(new Line(speaker, text));
        shownAt = now - (long) (open * OPEN_FRAMES * 1000 / 60);
    }

    /** For tests: the line being shown, or null. */
    @Nullable
    public static Component currentText() {
        return current == null ? null : current.text();
    }

    private static void start(Line line) {
        current = line;
        shownAt = Util.getMillis();
        closingAt = null;
        sounded = 0;
    }

    /**
     * OMORI's letter sound (YEP_X_ExtMesPack1): SYS_text at 50%, pitch 100 +- 10, every second letter typed (once a
     * frame at most).
     */
    private static void letterSounds(int typed) {
        int letters = Math.min(typed, length(current.text()));
        if (letters / LETTERS_PER_SOUND > sounded / LETTERS_PER_SOUND) {
            letterSound();
        }
        sounded = Math.max(sounded, letters);
    }

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(LAYER_ID, OmoriMessageBox::render);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        current = null;
    }

    private static float framesSince(long millis) {
        return (Util.getMillis() - millis) * 60 / 1000F;
    }

    static int length(Component text) {
        return text.getString().length();
    }

    /** The box's size, 0 to 1 (OMORI's openness). */
    private static float openness(long now) {
        if (closingAt != null) {
            return Mth.clamp(1 - framesSince(closingAt) / OPEN_FRAMES, 0, 1);
        }
        return Mth.clamp(framesSince(shownAt) / OPEN_FRAMES, 0, 1);
    }

    private static void update(long now) {
        if (current == null) {
            return;
        }
        if (closingAt == null) {
            float typed = framesSince(shownAt) - OPEN_FRAMES;
            if (typed >= length(current.text())) {
                long typedAt = shownAt + (long) ((OPEN_FRAMES + length(current.text())) * 1000 / 60);
                if (now - typedAt >= HOLD_MS + HOLD_PER_CHAR_MS * length(current.text())) {
                    closingAt = now;
                }
            }
        } else if (openness(now) <= 0) {
            current = null;
        }
    }

    private static Component styled(Component text) {
        return MariFaces.stranger(text) ? text.copy().withStyle(style -> style.withFont(OmoriFont.STRANGER_ID))
                : OmoriMenuScreen.text(text.copy());
    }

    private static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || TvStreamClient.on()) {
            // (Not drawn, still going on. Looking into TV GIRL's TV, the HUD is hidden: her TV draws the box over itself,
            // drawOver.)
            update(Util.getMillis());
            return;
        }
        drawOver(graphics);
    }

    /** The line being said, if any, typed out as it goes: over whatever is drawn (TV GIRL's TV: TvStreamScreen). */
    static void drawOver(GuiGraphics graphics) {
        long now = Util.getMillis();
        update(now);
        if (current == null) {
            return;
        }
        float open = openness(now);
        int typed = -1;
        if (open >= 1 || closingAt != null) {
            typed = closingAt != null ? Integer.MAX_VALUE : (int) (framesSince(shownAt) - OPEN_FRAMES);
            letterSounds(typed);
        }
        graphics.pose().pushPose();
        toBox(graphics);
        draw(graphics, current.speaker(), current.text(), typed, open);
        graphics.pose().popPose();
    }

    /**
     * Moves the pose to the message box's top left corner, in OMORI pixels: as big as the OMORI menu, then as big as
     * the player chose (OMORI menu, OPTIONS), at the bottom of the screen, above the hotbar.
     */
    static void toBox(GuiGraphics graphics) {
        toBox(graphics, false);
    }

    /**
     * Small, at the screen's right side, its face and name over it: a line said over a fight seen from one's own eyes, what
     * is before them, the bars at the top and the keys below left in sight (STRANGER's third clash).
     */
    static void toBoxSide(GuiGraphics graphics) {
        int width = graphics.guiWidth(), height = graphics.guiHeight();
        float scale = Math.min(width * 0.37F / BOX_W * OmoriClientConfig.MESSAGE_BOX_SIZE.get() / 100F,
                Math.min(width * 0.45F / BOX_W, height * 0.45F / (BOX_H + FACE_BOX + NAME_GAP)));
        graphics.pose().translate(width - BOX_W * scale - 4, height * 0.52F - BOX_H * scale, 0);
        graphics.pose().scale(scale, scale, 1);
    }

    /** Same, {@code low}: down at the screen's bottom (a scene whose picture it would cover where it usually is). */
    static void toBox(GuiGraphics graphics, boolean low) {
        Minecraft mc = Minecraft.getInstance();
        int width = graphics.guiWidth(), height = graphics.guiHeight();
        double guiScale = mc.getWindow().getGuiScale();
        double fit = Math.min(width * guiScale / 640, height * guiScale / 480);
        // Whole screen pixels per OMORI pixel when it fits.
        double pixels = fit >= 1 ? Math.floor(fit) : fit;
        float scale = (float) (pixels / guiScale) * OmoriClientConfig.MESSAGE_BOX_SIZE.get() / 100F;
        // Never wider than the screen, nor taller than what is left above the hotbar.
        scale = Math.min(scale, Math.min(width * 0.96F / BOX_W, (height - BOTTOM_MARGIN) * 0.6F / BOX_H));
        graphics.pose().translate((width - BOX_W * scale) / 2, height - (low ? LOW_MARGIN : BOTTOM_MARGIN) - BOX_H * scale, 0);
        graphics.pose().scale(scale, scale, 1);
    }

    /**
     * The box (at the pose, see {@link #toBox}), {@code open} open (0 to 1, from its middle), with the name box above
     * it when someone speaks and the first {@code typed} letters of the text (none while it opens: -1).
     */
    static void draw(GuiGraphics graphics, @Nullable Component speaker, Component text, int typed, float open) {
        Font font = Minecraft.getInstance().font;
        drawnIn = frames;
        reaches(graphics, 0);
        graphics.pose().pushPose();
        // Opens from its middle, both ways (openness type 2).
        graphics.pose().translate(BOX_W / 2F, BOX_H / 2F, 0);
        graphics.pose().scale(open, open, 1);
        graphics.pose().translate(-BOX_W / 2F, -BOX_H / 2F, 0);
        OmoriMenuScreen.box(graphics, 0, 0, BOX_W, BOX_H);
        // "Mari?" speaking: her face in its own box above the message box, at its right (as OMORI shows faces), and
        // her name; a BLACK SPACE line said with a face, or someone else's (HECTOR's): that one.
        ResourceLocation face = MariFaces.of(text);
        boolean mari = face != null;
        if (face == null) {
            face = MariFaces.blackSpace(text);
        }
        if (face == null) {
            face = MariFaces.other(text);
        }
        if (face != null) {
            int faceY = -FACE_BOX - NAME_GAP;
            drawnTop -= (drawnBottom - drawnTop) / BOX_H * -faceY;
            OmoriMenuScreen.box(graphics, BOX_W - FACE_BOX, faceY, FACE_BOX, FACE_BOX);
            com.mojang.blaze3d.systems.RenderSystem.enableBlend();
            graphics.blit(face, BOX_W - FACE_BOX + FACE_PADDING, faceY + FACE_PADDING, 0, MariFaces.frame() * MariFaces.SIZE,
                    MariFaces.SIZE, MariFaces.SIZE, MariFaces.SIZE, MariFaces.SIZE * 3);
            if (speaker == null && mari) {
                speaker = Component.literal("MARI?");
            }
        }
        if (speaker != null) {
            Component name = styled(speaker);
            int nameW = Math.round(font.width(name) * TEXT_SCALE) + NAME_PADDING * 2;
            int nameH = NAME_ROW + NAME_PADDING * 2, nameY = -nameH - NAME_GAP;
            // Wholly above the message box, its own border clear of the box's.
            OmoriMenuScreen.box(graphics, 0, nameY, nameW, nameH);
            drawLine(graphics, font, name.getVisualOrderText(), NAME_PADDING, nameY + NAME_PADDING + (NAME_ROW - 9 * TEXT_SCALE) / 2,
                    YELLOW, Integer.MAX_VALUE);
        }
        // (OMORI's small text, its "\}": smaller letters, closer rows.)
        float scale = small(text) ? TEXT_SCALE * SMALL_TEXT : TEXT_SCALE, row = ROW * scale / TEXT_SCALE;
        int wrap = Math.round((BOX_W - PADDING * 2 - NEW_LINE_X * 2) / scale);
        List<FormattedCharSequence> lines = font.split(styled(text), wrap);
        for (int i = 0; i < Math.min(ROWS, lines.size()) && typed > 0; i++) {
            int chars = charCount(lines.get(i));
            drawLine(graphics, font, lines.get(i), PADDING + NEW_LINE_X, PADDING + TEXT_DOWN + i * row + (row - 9 * scale) / 2,
                    WHITE, typed, scale);
            typed -= chars;
        }
        graphics.pose().popPose();
    }

    /**
     * Where a line's box was last drawn on the screen (GUI units): its right side, how high it reaches at that side (its
     * face's box, its choices' or its own), its foot; and in which frame, of how many (not by time: a frame may take long).
     */
    private static float drawnRight, drawnTop, drawnBottom;
    private static int drawnIn = -10, frames;

    @SubscribeEvent
    public static void onFrame(net.neoforged.neoforge.client.event.RenderFrameEvent.Pre event) {
        frames++;
    }

    /** It reaches up to {@code y} at its right side (the box's pixels, at the pose). */
    private static void reaches(GuiGraphics graphics, float y) {
        org.joml.Matrix4f pose = graphics.pose().last().pose();
        org.joml.Vector3f high = pose.transformPosition(new org.joml.Vector3f(BOX_W, y, 0)), foot = pose.transformPosition(new org.joml.Vector3f(BOX_W, BOX_H, 0));
        drawnRight = high.x;
        drawnTop = high.y;
        drawnBottom = foot.y;
    }

    /**
     * How high up the screen a line being said now reaches, if anything right of {@code left} and under {@code top} (GUI
     * units) would be on it; else -1. The song's box in that corner sits over it (NowPlaying).
     */
    static float topOver(float left, float top) {
        // (This frame's, or the one's before: the HUD is drawn first, a screen after it.)
        return frames - drawnIn <= 1 && drawnRight > left && drawnBottom > top ? drawnTop : -1;
    }

    /** Lines said in OMORI's small text (its "\}"): HECTOR's whispers (hector/Hector). */
    private static final java.util.Set<String> SMALL = java.util.Set.of("headspace." + OmoriMod.MOD_ID + ".hector.near",
            "headspace." + OmoriMod.MOD_ID + ".hector.watching");
    /** How big OMORI's small text is (of the usual): its message font's 28, smaller by 12. */
    private static final float SMALL_TEXT = 16 / 28F;

    private static boolean small(Component text) {
        return text.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t && SMALL.contains(t.getKey());
    }

    /**
     * OMORI's choice window: right above the message box, at its right (in the box's pixels, see {@link #toBox}),
     * one row per choice, OMORI's hand on the one chosen.
     */
    static void drawChoices(GuiGraphics graphics, List<Component> choices, int selected) {
        drawChoices(graphics, choices, selected, null);
    }

    /** Same, left of "Mari?"'s face when {@code text} (the line asking) is hers. */
    static void drawChoices(GuiGraphics graphics, List<Component> choices, int selected, @Nullable Component text) {
        Font font = Minecraft.getInstance().font;
        int textW = 0;
        for (Component choice : choices) {
            textW = Math.max(textW, Math.round(font.width(styled(choice)) * TEXT_SCALE));
        }
        int handSpace = OmoriMenuScreen.HAND_W + 8;
        int w = CHOICE_PADDING * 2 + handSpace + textW, h = CHOICE_PADDING * 2 + choices.size() * CHOICE_ROW;
        int x = BOX_W - w - (text != null && MariFaces.any(text) ? FACE_BOX + NAME_GAP : 0), y = -h - NAME_GAP;
        if (text == null || !MariFaces.any(text) || h > FACE_BOX) {
            reaches(graphics, y);
        }
        OmoriMenuScreen.box(graphics, x, y, w, h);
        for (int i = 0; i < choices.size(); i++) {
            float rowY = y + CHOICE_PADDING + i * CHOICE_ROW;
            if (i == selected) {
                OmoriMenuScreen.hand(graphics, x + CHOICE_PADDING, rowY + (CHOICE_ROW - OmoriMenuScreen.HAND_H) / 2F, true);
            }
            drawLine(graphics, font, styled(choices.get(i)).getVisualOrderText(), x + CHOICE_PADDING + handSpace,
                    rowY + (CHOICE_ROW - 9 * TEXT_SCALE) / 2, WHITE, Integer.MAX_VALUE);
        }
    }

    /** OMORI's letter sound (see {@link #letterSounds}). */
    static void letterSound() {
        float pitch = 1 + (RandomSource.create().nextFloat() * 2 - 1) * 0.1F;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.MESSAGE_TEXT.value(), pitch, 0.5F));
    }

    private static int charCount(FormattedCharSequence line) {
        int[] count = {0};
        line.accept((index, style, codePoint) -> {
            count[0]++;
            return true;
        });
        return count[0];
    }

    /** One line, only its first {@code chars} letters (the typing). */
    private static void drawLine(GuiGraphics graphics, Font font, FormattedCharSequence line, float x, float y, int color, int chars) {
        drawLine(graphics, font, line, x, y, color, chars, TEXT_SCALE);
    }

    /** The same, its letters this big. */
    private static void drawLine(GuiGraphics graphics, Font font, FormattedCharSequence line, float x, float y, int color, int chars, float scale) {
        FormattedCharSequence shown = sink -> {
            int[] left = {chars};
            return line.accept((index, style, codePoint) -> left[0]-- > 0 && sink.accept(index, style, codePoint));
        };
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, shown, 0, 0, color | BLACK, false);
        graphics.pose().popPose();
    }
}
