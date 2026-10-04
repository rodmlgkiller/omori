package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.OmoriMessagePayload;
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
import java.util.ArrayDeque;
import java.util.List;

/**
 * OMORI's message window (OmoriSource "Omori BASE" Window_Message) for the mod's pop-up lines: 608 x 112 (4 rows of
 * 24) at the bottom of OMORI's 640 x 480 screen, black with a white border, opening and closing from its middle in 10
 * frames, the text typed one letter a frame (OMORI's speed) in its font, with the name box above it when someone
 * speaks. Here nobody presses a key to go on: each line stays a moment once typed, then the box closes (or the next
 * line comes).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class OmoriMessageBox {

    private static final ResourceLocation LAYER_ID = OmoriSprites.rl("message_box");

    // OMORI pixels.
    private static final int BOX_W = 608, BOX_H = 112, PADDING = 8, NEW_LINE_X = 10, ROW = 24, ROWS = 4;
    private static final int NAME_PADDING = 12, NAME_ROW = 20;
    /** OMORI's message font (size 28): capitals about 18 of its pixels high. */
    private static final float TEXT_SCALE = 2.3F;
    /** Window skin text color 4: the name box, and words OMORI highlights. */
    public static final int YELLOW = 0xFFD966;
    private static final int WHITE = 0xFFFFFFFF, BLACK = 0xFF000000;
    /** GUI units kept free under the box for the hotbar and OMORI's bars. */
    private static final int BOTTOM_MARGIN = 56;

    // Timing, at OMORI's 60 frames a second.
    private static final float OPEN_FRAMES = 255 / 25F;
    private static final long HOLD_MS = 1500, HOLD_PER_CHAR_MS = 30, HOLD_QUEUED_MS = 700;
    private static final int MAX_QUEUED = 4;

    private record Line(@Nullable Component speaker, Component text) {
    }

    private static final ArrayDeque<Line> QUEUE = new ArrayDeque<>();
    @Nullable
    private static Line current;
    private static long shownAt;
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
        Line line = new Line(speaker, text);
        if (current == null) {
            start(line);
        } else {
            if (QUEUE.size() >= MAX_QUEUED) {
                QUEUE.pollFirst();
            }
            QUEUE.addLast(line);
        }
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
    }

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(LAYER_ID, OmoriMessageBox::render);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        QUEUE.clear();
        current = null;
    }

    private static float framesSince(long millis) {
        return (Util.getMillis() - millis) * 60 / 1000F;
    }

    private static int length(Component text) {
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
                long hold = QUEUE.isEmpty() ? HOLD_MS + HOLD_PER_CHAR_MS * length(current.text()) : HOLD_QUEUED_MS;
                if (now - typedAt >= hold) {
                    if (QUEUE.isEmpty()) {
                        closingAt = now;
                    } else {
                        // The next line in the same box, as OMORI goes on to its next message.
                        start(QUEUE.pollFirst());
                        shownAt -= (long) (OPEN_FRAMES * 1000 / 60);
                    }
                }
            }
        } else if (openness(now) <= 0) {
            current = null;
            if (!QUEUE.isEmpty()) {
                start(QUEUE.pollFirst());
            }
        }
    }

    private static Component styled(Component text) {
        return OmoriMenuScreen.text(text.copy());
    }

    private static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        long now = Util.getMillis();
        update(now);
        if (current == null || mc.options.hideGui) {
            return;
        }
        Font font = mc.font;
        int width = graphics.guiWidth(), height = graphics.guiHeight();
        double guiScale = mc.getWindow().getGuiScale();
        double fit = Math.min(width * guiScale / 640, height * guiScale / 480);
        // As big as the OMORI menu: whole screen pixels per OMORI pixel when it fits.
        double pixels = fit >= 1 ? Math.floor(fit) : fit;
        float scale = (float) (pixels / guiScale);
        float boxX = (width - BOX_W * scale) / 2, boxY = height - BOTTOM_MARGIN - BOX_H * scale;
        float open = openness(now);

        graphics.pose().pushPose();
        graphics.pose().translate(boxX, boxY, 0);
        graphics.pose().scale(scale, scale, 1);
        // Opens from its middle, both ways (openness type 2).
        graphics.pose().translate(BOX_W / 2F, BOX_H / 2F, 0);
        graphics.pose().scale(open, open, 1);
        graphics.pose().translate(-BOX_W / 2F, -BOX_H / 2F, 0);
        OmoriMenuScreen.box(graphics, 0, 0, BOX_W, BOX_H);
        if (current.speaker() != null) {
            Component name = styled(current.speaker());
            int nameW = Math.round(font.width(name) * TEXT_SCALE) + NAME_PADDING * 2;
            int nameH = NAME_ROW + NAME_PADDING * 2;
            OmoriMenuScreen.box(graphics, 0, -nameH + 4, nameW, nameH);
            drawLine(graphics, font, name.getVisualOrderText(), NAME_PADDING, -nameH + 4 + NAME_PADDING + (NAME_ROW - 9 * TEXT_SCALE) / 2,
                    YELLOW, Integer.MAX_VALUE);
        }
        if (open >= 1 || closingAt != null) {
            int typed = closingAt != null ? Integer.MAX_VALUE : (int) (framesSince(shownAt) - OPEN_FRAMES);
            int wrap = Math.round((BOX_W - PADDING * 2 - NEW_LINE_X * 2) / TEXT_SCALE);
            List<FormattedCharSequence> lines = font.split(styled(current.text()), wrap);
            for (int i = 0; i < Math.min(ROWS, lines.size()) && typed > 0; i++) {
                int chars = charCount(lines.get(i));
                drawLine(graphics, font, lines.get(i), PADDING + NEW_LINE_X, PADDING + i * ROW + (ROW - 9 * TEXT_SCALE) / 2,
                        WHITE, typed);
                typed -= chars;
            }
        }
        graphics.pose().popPose();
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
        FormattedCharSequence shown = sink -> {
            int[] left = {chars};
            return line.accept((index, style, codePoint) -> left[0]-- > 0 && sink.accept(index, style, codePoint));
        };
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(TEXT_SCALE, TEXT_SCALE, 1);
        graphics.drawString(font, shown, 0, 0, color | BLACK, false);
        graphics.pose().popPose();
    }
}
