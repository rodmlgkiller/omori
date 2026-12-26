package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.SmithingScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Minecraft's screens laid out as OMORI's menu (the one the O key opens) while the player is an OMORI (the user,
 * 2026-12-24: "haz que las guis tengan el mismo estilo que la gui original de omori"): square black windows apart from
 * each other, over the world as it is (neither darkened nor blurred); a container's title in a window of its own, what
 * it holds in another, the player's things in another and what they carry at hand in the last; slots without frames,
 * the one pointed at framed, with OMORI's hand; the pause menu a list in a window; the screens of options a whole
 * window; titles, buttons and items' names in capitals.
 * The windows of a container are drawn here, under what is left of its picture (OmoriGuiColors.clear: its slots and
 * drawings). OmoriGuiStyle does the pictures; AbstractContainerScreenMixin, ScreenMixin, AbstractButtonMixin,
 * AbstractWidgetMixin and GuiGraphicsMixin call this.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class OmoriWindows {

    private static final int WHITE = 0xFFFFFFFF, BLACK = 0xFF000000, GREY = 0xFF6F6F6F, OFF = 0xFF3F3F3F;
    /** Containers wider than this (a villager's, a beacon's) are one window, their picture's. */
    private static final int WIDEST = 180;
    /** A container's windows: how far in from its picture's sides, over its first drawing, over a row of slots. */
    private static final int SIDE = 2, OVER = 3;
    /** The title's window's height; how far down in it its words are. */
    private static final int HEADER = 15, HEADER_TEXT = 4;
    /** Where the player's things' window begins over their slots, with their name in it. */
    private static final int NAMED = 11, NAME_DOWN = 2;
    /** Where a container's drawings begin until its picture has been seen (its first frame). */
    private static final int USUAL_TOP = 17;
    private static final float HAND = 0.5F;
    /** The pause menu: how far from the middle its buttons' middles are, its words' place in a row, its title's. */
    private static final int PAUSE_REACH = 110, ROW_TEXT = 26, ROW_HAND = 4, PAUSE_TITLE = 40, PAUSE_PAD = 8;
    private static final int INSET = 3;

    /** Where each screen's picture's drawings begin (its first row that isn't window), by its class; -1: not Minecraft's. */
    private static final Map<Class<?>, Integer> TOPS = new HashMap<>();
    /** Those whose drawings go on down past where the player's things' window would begin: one window for both. */
    private static final java.util.Set<Class<?>> JOINED = new java.util.HashSet<>(java.util.Set.of(AnvilScreen.class, SmithingScreen.class,
            net.minecraft.client.gui.screens.inventory.CartographyTableScreen.class));
    /** The container whose windows are drawn now, its picture being drawn over them. */
    private static AbstractContainerScreen<?> drawing;
    /** The container whose words are drawn now. */
    private static AbstractContainerScreen<?> labels;
    /** The pause menu's window (none: x1 = x0). */
    private static int px0, px1, py0, py1;
    private static boolean rowPointed;

    private OmoriWindows() {
    }

    // ---------------------------------------------------------------- windows

    /** OMORI's window: black, a white edge a pixel wide (OMORI's two, at its menu's size). */
    static void box(GuiGraphics graphics, int x0, int y0, int x1, int y1) {
        graphics.fill(x0, y0, x1, y1, WHITE);
        graphics.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, BLACK);
    }

    /** Whether a screen draws itself: the mod's own (not its config screens: NeoForge's but for a few rows). */
    private static boolean own(Screen screen) {
        return screen.getClass().getName().startsWith("com.omori.")
                && !(screen instanceof net.neoforged.neoforge.client.gui.ConfigurationScreen.ConfigurationSectionScreen);
    }

    /** ScreenMixin: a screen's background; whether it was drawn here (else Minecraft's). */
    public static boolean background(Screen screen, GuiGraphics graphics) {
        if (!OmoriGuiStyle.active() || Minecraft.getInstance().level == null || own(screen)) {
            return false;
        }
        if (screen instanceof PauseScreen) {
            pause(screen, graphics);
        } else if (!(screen instanceof AdvancementsScreen)) {
            box(graphics, INSET, INSET, screen.width - INSET, screen.height - INSET);
        }
        return true;
    }

    /** ScreenMixin: what is behind a container (Minecraft: the world darkened): its windows; whether they were drawn. */
    public static boolean behind(Screen screen, GuiGraphics graphics) {
        if (!(screen instanceof AbstractContainerScreen<?> container) || !OmoriGuiStyle.active()
                || own(screen)) {
            return false;
        }
        if (windowed(container)) {
            drawing = container;
            windows(container, graphics);
        }
        return true;
    }

    /** AbstractContainerScreenMixin: its picture drawn. */
    public static void drawn() {
        drawing = null;
    }

    /** Whether a container has windows of its own here (else its picture's one). */
    private static boolean windowed(AbstractContainerScreen<?> screen) {
        return screen.getXSize() <= WIDEST && !(screen instanceof CreativeModeInventoryScreen) && TOPS.getOrDefault(screen.getClass(), 0) >= 0;
    }

    /** OmoriGuiStyle: whether the picture asked for is a container's with its windows drawn under it. */
    static boolean overWindows() {
        return drawing != null;
    }

    /**
     * OmoriGuiStyle: a container's picture seen: where its drawings begin (-1: it isn't in Minecraft's style, drawn as it
     * is), and which of its rows have any.
     */
    static void seen(int top, boolean[] rows) {
        if (drawing == null || TOPS.putIfAbsent(drawing.getClass(), top) != null || top < 0) return;
        int[] mine = mine(drawing);
        // (A chest's picture is drawn in two pieces, its rows not where they are in it; it has nothing there.)
        if (mine == null || drawing instanceof InventoryScreen || drawing instanceof ContainerScreen) return;
        for (int y = mine[0] - NAMED - 2; y < mine[0] - 1; y++) {
            if (y >= 0 && y < rows.length && rows[y]) JOINED.add(drawing.getClass());
        }
    }

    static void forget() {
        TOPS.clear();
    }

    private static int top(AbstractContainerScreen<?> screen) {
        int top = TOPS.getOrDefault(screen.getClass(), USUAL_TOP);
        for (Slot slot : screen.getMenu().slots) {
            if (slot.isActive()) top = Math.min(top, slot.y - 1);
        }
        return top - OVER;
    }

    /** The first row of the player's things' slots and of the ones at hand, if both are where Minecraft has them; else null. */
    private static int[] mine(AbstractContainerScreen<?> screen) {
        int things = Integer.MAX_VALUE, hand = Integer.MAX_VALUE, left = Integer.MAX_VALUE, count = 0;
        for (Slot slot : screen.getMenu().slots) {
            if (!(slot.container instanceof Inventory) || !slot.isActive()) continue;
            int i = slot.getContainerSlot();
            if (i >= 36) continue;
            if (i < 9) hand = Math.min(hand, slot.y);
            else things = Math.min(things, slot.y);
            left = Math.min(left, slot.x);
            count++;
        }
        return count == 36 && left <= 10 && hand == things + 58 ? new int[]{things, hand} : null;
    }

    private static void windows(AbstractContainerScreen<?> screen, GuiGraphics graphics) {
        int x = screen.getGuiLeft(), y = screen.getGuiTop();
        int x0 = x + SIDE, x1 = x + screen.getXSize() - SIDE;
        int top = y + top(screen);
        box(graphics, x0, top - 1 - HEADER, x1, top - 1);
        // (The player's own: "INVENTORY"; its title is only its crafting's.)
        Component title = screen instanceof InventoryScreen ? Component.translatable("container.inventory") : screen.getTitle();
        fitted(graphics, caps(title), x + 8, top - 1 - HEADER + HEADER_TEXT, x1 - x - 14, WHITE);
        int[] mine = mine(screen);
        if (mine == null) {
            box(graphics, x0, top, x1, y + screen.getYSize() - SIDE);
            return;
        }
        int hand = y + mine[1] - OVER;
        if (JOINED.contains(screen.getClass())) {
            // (An anvil's cost is written where the two would part; a smithing table's stand is there.)
            box(graphics, x0, top, x1, hand - 1);
        } else {
            int things = y + mine[0] - (screen instanceof InventoryScreen ? OVER : NAMED);
            box(graphics, x0, top, x1, things - 1);
            box(graphics, x0, things, x1, hand - 1);
        }
        box(graphics, x0, hand, x1, hand + OVER + 16 + OVER);
    }

    // ---------------------------------------------------------------- words

    public static void labels(AbstractContainerScreen<?> screen) {
        labels = screen;
    }

    /** GuiGraphicsMixin: a word of a container's: in capitals; null if it is written elsewhere (its title, in its window). */
    public static Component label(Component words) {
        if (!OmoriGuiStyle.active()) return words;
        if (labels == null) return Minecraft.getInstance().screen instanceof OptionsSubScreen ? caps(words) : words;
        return windowed(labels) && !(labels instanceof InventoryScreen) && words == labels.getTitle() ? null : caps(words);
    }

    /** GuiGraphicsMixin: how far down its own place a word is (the player's things' name, clear of its window's edge). */
    public static int down(Component words) {
        return labels != null && windowed(labels) && words.equals(Minecraft.getInstance().player.getInventory().getDisplayName()) ? NAME_DOWN : 0;
    }

    /** AbstractWidgetMixin: a button's words. */
    public static Component button(Component words) {
        return OmoriGuiStyle.active() && Minecraft.getInstance().screen != null ? caps(words) : words;
    }

    static MutableComponent caps(FormattedText words) {
        MutableComponent all = Component.empty();
        words.visit((style, part) -> {
            all.append(Component.literal(part.toUpperCase(java.util.Locale.ROOT)).withStyle(style));
            return Optional.empty();
        }, Style.EMPTY);
        return all;
    }

    /** Words from {@code x}, narrower if they don't fit. */
    private static void fitted(GuiGraphics graphics, Component words, int x, int y, int most, int color) {
        Font font = Minecraft.getInstance().font;
        float size = Math.min(1, most / (float) Math.max(1, font.width(words)));
        graphics.pose().pushPose();
        graphics.pose().translate(x, y + (1 - size) * 4, 0);
        graphics.pose().scale(size, size, 1);
        graphics.drawString(font, words, 0, 0, color, false);
        graphics.pose().popPose();
    }

    // ---------------------------------------------------------------- the slot pointed at

    /** AbstractContainerScreenMixin: the slot pointed at: framed, OMORI's hand by it; whether it was drawn. */
    public static boolean pointed(GuiGraphics graphics, Slot slot) {
        if (!OmoriGuiStyle.active()) return false;
        if (!slot.isHighlightable()) return true;
        int x = slot.x, y = slot.y;
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 260);
        graphics.fill(x - 1, y - 1, x + 17, y, WHITE);
        graphics.fill(x - 1, y + 16, x + 17, y + 17, WHITE);
        graphics.fill(x - 1, y, x, y + 16, WHITE);
        graphics.fill(x + 16, y, x + 17, y + 16, WHITE);
        graphics.pose().translate(x - 2 - OmoriMenuScreen.HAND_W * HAND, y + 8 - OmoriMenuScreen.HAND_H * HAND / 2, 0);
        graphics.pose().scale(HAND, HAND, 1);
        OmoriMenuScreen.hand(graphics, 0, 0, true);
        graphics.pose().popPose();
        return true;
    }

    // ---------------------------------------------------------------- the pause menu

    private static boolean inPause(Screen screen, AbstractButton button) {
        return button.visible && button.getWidth() >= 40 && Math.abs(button.getX() + button.getWidth() / 2 - screen.width / 2) < PAUSE_REACH;
    }

    private static void pause(Screen screen, GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        double mx = mc.mouseHandler.xpos() * screen.width / mc.getWindow().getScreenWidth();
        double my = mc.mouseHandler.ypos() * screen.height / mc.getWindow().getScreenHeight();
        px0 = py0 = Integer.MAX_VALUE;
        px1 = py1 = Integer.MIN_VALUE;
        rowPointed = false;
        for (GuiEventListener child : screen.children()) {
            if (!(child instanceof AbstractButton b) || !inPause(screen, b)) continue;
            px0 = Math.min(px0, b.getX());
            px1 = Math.max(px1, b.getX() + b.getWidth());
            py0 = Math.min(py0, b.getY());
            py1 = Math.max(py1, b.getY() + b.getHeight());
            rowPointed |= b.active && (b.isFocused() || b.isMouseOver(mx, my));
        }
        if (px1 < px0) {
            px0 = px1 = 0;
            return;
        }
        int head = PAUSE_TITLE - HEADER_TEXT;
        if (py0 - 2 > head + HEADER + 1) {
            box(graphics, px0 - PAUSE_PAD, head, px1 + PAUSE_PAD, head + HEADER);
            box(graphics, px0 - PAUSE_PAD, Math.max(head + HEADER + 1, py0 - PAUSE_PAD), px1 + PAUSE_PAD, py1 + PAUSE_PAD);
        } else {
            box(graphics, px0 - PAUSE_PAD, py0 - 2, px1 + PAUSE_PAD, py1 + PAUSE_PAD);
        }
    }

    /** Whether a button is a row of the pause menu's window. */
    static boolean row(AbstractButton button) {
        Screen screen = Minecraft.getInstance().screen;
        return screen instanceof PauseScreen && px1 > px0 && OmoriGuiStyle.active() && inPause(screen, button);
    }

    /** AbstractButtonMixin: a button that is a row of the pause menu: its words, OMORI's hand; the others grey meanwhile. */
    public static boolean drawRow(GuiGraphics graphics, AbstractButton button) {
        if (!row(button)) return false;
        boolean pointed = button.active && button.isHoveredOrFocused();
        int middle = button.getY() + button.getHeight() / 2;
        if (pointed) {
            graphics.pose().pushPose();
            graphics.pose().translate(button.getX() + ROW_HAND, middle - OmoriMenuScreen.HAND_H * 0.6F / 2, 0);
            graphics.pose().scale(0.6F, 0.6F, 1);
            OmoriMenuScreen.hand(graphics, 0, 0, true);
            graphics.pose().popPose();
        }
        fitted(graphics, caps(button.getMessage()), button.getX() + ROW_TEXT, middle - 4, button.getWidth() - ROW_TEXT - 1,
                !button.active ? OFF : pointed || !rowPointed ? WHITE : GREY);
        return true;
    }

    /** The titles written as widgets, in capitals. */
    @SubscribeEvent
    public static void onInit(ScreenEvent.Init.Post event) {
        if (!OmoriGuiStyle.active() || own(event.getScreen())) return;
        for (var drawn : event.getScreen().renderables) {
            if (!(drawn instanceof StringWidget words)) continue;
            words.setMessage(caps(words.getMessage()));
            // (Capitals are wider: room for them, about the same middle.)
            int more = Minecraft.getInstance().font.width(words.getMessage()) - words.getWidth();
            if (more > 0) {
                words.setWidth(words.getWidth() + more);
                words.setX(words.getX() - more / 2);
            }
        }
    }

    /** An item's name, over what is said of it, in capitals as in OMORI's POCKET. */
    @SubscribeEvent
    public static void onTooltip(RenderTooltipEvent.GatherComponents event) {
        if (!OmoriGuiStyle.active() || event.getItemStack().isEmpty() || event.getTooltipElements().isEmpty()) return;
        event.getTooltipElements().get(0).left().ifPresent(name ->
                event.getTooltipElements().set(0, com.mojang.datafixers.util.Either.left(caps(name))));
    }

    /** For the tests: whether a container has been drawn with its windows, and where its drawings begin. */
    public static int topForTests(Class<?> screen) {
        return TOPS.getOrDefault(screen, Integer.MIN_VALUE);
    }
}
