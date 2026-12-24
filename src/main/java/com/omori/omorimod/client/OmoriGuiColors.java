package com.omori.omorimod.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

/**
 * Minecraft's GUI pictures in OMORI's menu's colours (for OmoriGuiStyle), pixel by pixel (ARGB): its windows black with
 * a white edge two pixels thick, its slots and the panels sunk in them dark with a white edge, what is drawn on the
 * windows (the empty arrows, flames) grey, what is drawn over them (the arrows filling up) white; pointed at, a little
 * lighter; its buttons, sliders, text fields and checkboxes black with a grey edge (white pointed at); the hotbar black
 * with a white edge and its slots apart in grey, the one chosen framed in white. Only Minecraft's GUI's own greys change:
 * what is drawn in other colours (icons, fire, a hammer, the enchanting table's papers) stays as it is, and pictures not
 * mostly in those greys (a lock, a map, a mod's own style) aren't drawn again at all.
 */
final class OmoriGuiColors {

    static final int BLACK = 0xFF000000, WHITE = 0xFFFFFFFF, DARK = 0xFF242424, MID = 0xFF5A5A5A, EDGE = 0xFFA0A0A0, DIM = 0xFF505050, FRAME = 0xFF3A3A3A;
    /** A window and a slot pointed at. */
    private static final int BLACK_POINTED = 0xFF343434, DARK_POINTED = 0xFF4A4A4A;
    /** A recipe that can't be made (and pointed at). */
    private static final int UNABLE = 0xFF3A1C1C, UNABLE_POINTED = 0xFF5A2E2E;
    /** The hotbar's black, as see-through as Minecraft's. */
    private static final int GLASS = 0xBA000000;
    /** Minecraft's GUI's greys: outlines, slots' shadows, windows' shadows, slots, windows, light. */
    private static final int OUTLINE = 0x000000, SLOT_SHADOW = 0x373737, SHADOW = 0x555555, SLOT = 0x8B8B8B, WINDOW = 0xC6C6C6, LIGHT = 0xFFFFFF;
    private static final int[] PALETTE = {OUTLINE, SLOT_SHADOW, SHADOW, SLOT, WINDOW, LIGHT};
    /** How much of a picture must be in them to be drawn again. */
    private static final float MOSTLY = 0.5F;
    /** The hotbar's slots: the first one's item's left (and top), one every... */
    private static final int HOTBAR_ITEM = 3, HOTBAR_STEP = 20;
    private static final String POINTED = "_highlighted";
    /** A colour in a picture this many times is a panel's. */
    private static final int PANEL = 200;

    private OmoriGuiColors() {
    }

    /** A container's texture (a whole window) drawn again; whether it was (not if it isn't in Minecraft's greys). */
    static boolean texture(int[] px, int w, int h) {
        if (!mostlyMinecrafts(px)) return false;
        window(px, w, h, false);
        panels(px);
        return true;
    }

    /**
     * A GUI sprite (by its name in the gui atlas) drawn again; whether it was. {@code original} gives another sprite's
     * pixels as loaded (by its name): one pointed at is drawn from the one that isn't.
     */
    static boolean sprite(String name, int[] px, int w, int h, Function<String, int[]> original) {
        switch (name) {
            case "hud/hotbar" -> hotbar(px, w, h);
            case "hud/hotbar_selection" -> selection(px, w, h);
            case "hud/hotbar_offhand_left", "hud/hotbar_offhand_right" -> glass(px, w, h);
            case "widget/button", "widget/slider", "widget/text_field" -> box(px, w, h, BLACK, WHITE);
            case "widget/button_highlighted", "widget/slider_highlighted", "widget/text_field_highlighted" -> box(px, w, h, BLACK_POINTED, WHITE);
            case "widget/button_disabled" -> box(px, w, h, BLACK, DIM);
            // (An anvil's name, an enchanting table's three: as buttons.)
            case "container/anvil/text_field", "container/enchanting_table/enchantment_slot" -> box(px, w, h, BLACK, WHITE);
            case "container/enchanting_table/enchantment_slot_highlighted" -> box(px, w, h, BLACK_POINTED, WHITE);
            case "container/anvil/text_field_disabled", "container/enchanting_table/enchantment_slot_disabled" -> box(px, w, h, BLACK, DIM);
            case "widget/slider_handle" -> box(px, w, h, EDGE, WHITE);
            case "widget/slider_handle_highlighted" -> box(px, w, h, WHITE, WHITE);
            case "widget/checkbox", "widget/checkbox_selected" -> checkbox(px, w, h, WHITE);
            case "widget/checkbox_highlighted", "widget/checkbox_selected_highlighted" -> checkbox(px, w, h, WHITE);
            case "container/inventory/effect_background_large", "container/inventory/effect_background_small" -> window(px, w, h, false);
            // The recipe book's recipes that can't be made: in its reds, as the ones that can (their red frame kept).
            case "recipe_book/slot_uncraftable", "recipe_book/slot_many_uncraftable" -> {
                as(px, 0x6A6A6A, SLOT, 0x501B1B, SLOT_SHADOW, 0xC24F4F, LIGHT);
                window(px, w, h, false);
            }
            case "recipe_book/crafting_overlay_disabled", "recipe_book/furnace_overlay_disabled" -> {
                as(px, 0x936B6B, SLOT);
                window(px, w, h, false);
                as(px, DARK, UNABLE);
            }
            case "recipe_book/crafting_overlay_disabled_highlighted", "recipe_book/furnace_overlay_disabled_highlighted" -> {
                as(px, 0x8D7E99, SLOT, 0x00031E, OUTLINE, 0x5F647F, SLOT_SHADOW, 0x444964, SHADOW);
                window(px, w, h, true);
                as(px, DARK_POINTED, UNABLE_POINTED);
            }
            default -> {
                if (!name.startsWith("container/") && !name.startsWith("recipe_book/") && !name.startsWith("advancements/tab_")
                        || name.contains("scroller") || name.contains("trade_arrow")) {
                    return false;
                }
                if (name.startsWith("container/") && name.contains("slot") && !name.endsWith(POINTED) && mostlyMinecrafts(px)) {
                    return clear(px, w, h);
                }
                if (name.contains("progress") || name.endsWith("/bubbles")) {
                    onWindow(px);
                    return true;
                }
                int[] plain = name.endsWith(POINTED) ? original.apply(name.substring(0, name.length() - POINTED.length())) : null;
                if (plain != null && plain.length == px.length && mostlyMinecrafts(plain)) {
                    System.arraycopy(plain, 0, px, 0, px.length);
                    window(px, w, h, true);
                    return true;
                }
                return texture(px, w, h);
            }
        }
        return true;
    }

    /** A container's texture's slots (without frames) and drawings alone, nothing of its window; whether it was (as texture). */
    static boolean clear(int[] px, int w, int h) {
        if (!mostlyMinecrafts(px)) return false;
        int[] was = px.clone();
        window(px, w, h, false);
        panels(px);
        for (int i = 0; i < px.length; i++) {
            int c = rgb(was[i]);
            // (What is black inside, as the player's picture's, stays; the edge, its bevel and the window go.)
            if (!seen(was[i]) || c == WINDOW || (c == LIGHT || c == SHADOW || c == OUTLINE) && (px[i] == WHITE || px[i] == BLACK)
                    && !(c == OUTLINE && px[i] == BLACK && !corner(was, px, w, h, i))) px[i] = 0;
        }
        return true;
    }

    /** Whether a black pixel is a window's round corner's, made square ({@link #square}): next to nothing in the picture as it was. */
    private static boolean corner(int[] was, int[] px, int w, int h, int i) {
        return nearNothing(was, w, h, i % w, i / w);
    }

    /** The big panels in dull browns (an enchanting table's, a loom's, a stonecutter's, an anvil's name's): dark, as slots. */
    static void panels(int[] px) {
        java.util.Map<Integer, Integer> many = new java.util.HashMap<>();
        for (int c : px) if (seen(c)) many.merge(rgb(c), 1, Integer::sum);
        for (int i = 0; i < px.length; i++) {
            if (!seen(px[i]) || grey(px[i]) || level(px[i]) > 0x90 || many.get(rgb(px[i])) < PANEL) continue;
            int c = px[i];
            if ((c >> 16 & 255) - (c & 255) < 64) px[i] = c & 0xFF000000 | DARK & 0xFFFFFF;
        }
        // (Their brown edges, as the slots' frames.)
        for (int i = 0; i < px.length; i++) {
            if (!seen(px[i]) || grey(px[i]) || level(px[i]) > 0x90 || (px[i] >> 16 & 255) - (px[i] & 255) >= 64) continue;
            for (int d : new int[]{-1, 1, -256, 256}) {
                if (i + d >= 0 && i + d < px.length && rgb(px[i + d]) == (DARK & 0xFFFFFF)) {
                    px[i] = px[i] & 0xFF000000 | FRAME & 0xFFFFFF;
                    break;
                }
            }
        }
    }

    /**
     * A window: its outline white (OMORI's edge, square), its bevel and its light grey
     * black; its slots dark, the empty drawings on it (in the slots' grey, touching its light grey) grey; the light and
     * shadow round its slots and panels white; black boxes in it black. Pointed at, its black and its slots lighter.
     */
    static void window(int[] px, int w, int h, boolean pointed) {
        int n = w * h;
        // The outline: (solid) black next to nothing.
        boolean[] outline = new boolean[n];
        int[] queue = new int[n];
        int[] dist = new int[n];
        Arrays.fill(dist, 3);
        int tail = 0;
        for (int i = 0; i < n; i++) {
            if (px[i] >>> 24 == 255 && rgb(px[i]) == OUTLINE && nearNothing(px, w, h, i % w, i / w)) {
                outline[i] = true;
                dist[i] = 0;
                queue[tail++] = i;
            }
        }
        // How far in from it through the window's bevel, corners too (1: the bevel next to it, 2: the bevel's other
        // row; 3: further, or past something else, as a slot's frame).
        for (int head = 0; head < tail; head++) {
            int i = queue[head], x = i % w, y = i / w;
            if (dist[i] >= 2) continue;
            for (int dy = -1; dy <= 1; dy++) {
                for (int dx = -1; dx <= 1; dx++) {
                    int nx = x + dx, ny = y + dy;
                    if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue;
                    int j = ny * w + nx;
                    if ((is(px[j], LIGHT) || is(px[j], SHADOW) || is(px[j], WINDOW)) && dist[j] > dist[i] + 1) {
                        dist[j] = dist[i] + 1;
                        queue[tail++] = j;
                    }
                }
            }
        }
        // The slots' grey in pieces: a drawing on the window if a piece touches the window's grey.
        int[] piece = new int[n];
        Arrays.fill(piece, -1);
        List<Boolean> drawing = new ArrayList<>();
        for (int start = 0; start < n; start++) {
            if (piece[start] >= 0 || !is(px[start], SLOT)) continue;
            int id = drawing.size();
            boolean onWindow = false;
            tail = 0;
            queue[tail++] = start;
            piece[start] = id;
            for (int head = 0; head < tail; head++) {
                int i = queue[head], x = i % w, y = i / w;
                for (int k = 0; k < 4; k++) {
                    int nx = x + DX[k], ny = y + DY[k];
                    if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue;
                    int j = ny * w + nx;
                    if (is(px[j], WINDOW)) onWindow = true;
                    if (piece[j] < 0 && is(px[j], SLOT)) {
                        piece[j] = id;
                        queue[tail++] = j;
                    }
                }
            }
            drawing.add(onWindow);
        }
        int black = pointed ? BLACK_POINTED : BLACK, dark = pointed ? DARK_POINTED : DARK;
        int[] out = px.clone();
        for (int i = 0; i < n; i++) {
            int c = px[i];
            if (!seen(c)) continue;
            int to = switch (rgb(c)) {
                case OUTLINE -> outline[i] ? WHITE : BLACK;
                case SLOT_SHADOW -> edge(px, w, h, i % w, i / w) ? FRAME : dark;
                case SHADOW -> dist[i] <= 2 ? black : MID;
                // (A pixel alone: the corner where a slot's dark and light edges meet.)
                case SLOT -> alone(px, w, h, i % w, i / w) ? FRAME : drawing.get(piece[i]) ? MID : dark;
                case WINDOW -> black;
                case LIGHT -> dist[i] <= 2 ? black : FRAME;
                default -> c;
            };
            out[i] = c & 0xFF000000 | to & 0xFFFFFF;
        }
        square(px, outline, out, w, h, black);
        System.arraycopy(out, 0, px, 0, n);
    }

    /** A window's round corners made square, as OMORI's. */
    private static void square(int[] px, boolean[] outline, int[] out, int w, int h, int black) {
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int i = y * w + x;
                for (int k = 0; k < 4; k++) {
                    int sx = (k & 1) == 0 ? -1 : 1, sy = (k & 2) == 0 ? -1 : 1;
                    // (Cut by two: a black pixel in from the corner, the edges beginning two along.)
                    if (outline[i] && inside(x + sx, y + sy, w, h) && inside(x - sx, y - sy, w, h)
                            && !seen(px[i + sx]) && !seen(px[i + sy * w]) && !seen(px[i + sx + sy * w])
                            && outline[i + sx - sy * w] && outline[i - sx + sy * w]) {
                        out[i + sx] = out[i + sy * w] = out[i + sx + sy * w] = WHITE;
                        out[i] = out[i] & 0xFF000000 | black & 0xFFFFFF;
                    }
                    // (Cut by one.)
                    if (!seen(px[i]) && inside(x - sx, y - sy, w, h) && outline[i - sx] && outline[i - sy * w]
                            && !outline[i - sx - sy * w] && seen(px[i - sx - sy * w])) {
                        out[i] = WHITE;
                    }
                }
            }
        }
    }

    private static boolean alone(int[] px, int w, int h, int x, int y) {
        for (int k = 0; k < 4; k++) {
            int nx = x + DX[k], ny = y + DY[k];
            if (nx >= 0 && ny >= 0 && nx < w && ny < h && is(px[ny * w + nx], SLOT)) return false;
        }
        return true;
    }

    private static boolean inside(int x, int y, int w, int h) {
        return x >= 0 && y >= 0 && x < w && y < h;
    }

    /** What is drawn over a window (an arrow filling up, a flame): the window's grey black, the slots' grey (its outline) grey. */
    private static void onWindow(int[] px) {
        for (int i = 0; i < px.length; i++) {
            if (rgb(px[i]) == WINDOW) px[i] = px[i] & 0xFF000000 | BLACK & 0xFFFFFF;
            else if (rgb(px[i]) == SLOT) px[i] = px[i] & 0xFF000000 | MID & 0xFFFFFF;
        }
    }

    /** Some colours as others ({@code from, to, from, to...}, RGB; how see-through kept). */
    private static void as(int[] px, int... pairs) {
        for (int i = 0; i < px.length; i++) {
            for (int k = 0; k < pairs.length; k += 2) {
                if (seen(px[i]) && rgb(px[i]) == rgb(pairs[k])) {
                    px[i] = px[i] & 0xFF000000 | rgb(pairs[k + 1]);
                    break;
                }
            }
        }
    }

    /** A button, slider or text field: one colour with a one pixel edge. */
    private static void box(int[] px, int w, int h, int fill, int edge) {
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                px[y * w + x] = x == 0 || y == 0 || x == w - 1 || y == h - 1 ? edge : fill;
            }
        }
    }

    /** A checkbox: black with an edge, its tick as it is. */
    private static void checkbox(int[] px, int w, int h, int edge) {
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int i = y * w + x;
                if (x == 0 || y == 0 || x == w - 1 || y == h - 1) px[i] = edge;
                else if (grey(px[i]) && level(px[i]) < 0x40) px[i] = BLACK;
            }
        }
    }

    /** The hotbar: see-through black, a white edge; its slots apart by a grey line. */
    private static void hotbar(int[] px, int w, int h) {
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int c;
                if (x == 0 || y == 0 || x == w - 1 || y == h - 1) c = WHITE;
                else if (x % HOTBAR_STEP == 0 && x < w - HOTBAR_ITEM) c = DIM;
                else c = GLASS;
                px[y * w + x] = c;
            }
        }
    }

    /** The hotbar's slot chosen: a white frame two pixels thick round its item (sixteen pixels, from the fifth). */
    private static void selection(int[] px, int w, int h) {
        int in0 = HOTBAR_ITEM + 1, in1 = in0 + 15;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                boolean frame = x >= in0 - 2 && x <= in1 + 2 && y >= in0 - 2 && y <= in1 + 2 && (x < in0 || x > in1 || y < in0 || y > in1);
                px[y * w + x] = frame ? WHITE : 0;
            }
        }
    }

    /** The offhand's slot: see-through black, a white edge. */
    private static void glass(int[] px, int w, int h) {
        int[] out = px.clone();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int i = y * w + x;
                if (seen(px[i])) out[i] = nearNothing(px, w, h, x, y) ? WHITE : GLASS;
            }
        }
        System.arraycopy(out, 0, px, 0, px.length);
    }

    private static final int[] DX = {1, -1, 0, 0}, DY = {0, 0, 1, -1};

    private static boolean mostlyMinecrafts(int[] px) {
        int seen = 0, ours = 0;
        for (int c : px) {
            if (!seen(c)) continue;
            seen++;
            for (int p : PALETTE) {
                if (rgb(c) == p) {
                    ours++;
                    break;
                }
            }
        }
        return seen > 0 && ours >= seen * MOSTLY;
    }

    private static boolean nearNothing(int[] px, int w, int h, int x, int y) {
        for (int k = 0; k < 4; k++) {
            int nx = x + DX[k], ny = y + DY[k];
            if (nx < 0 || ny < 0 || nx >= w || ny >= h || !seen(px[ny * w + nx])) return true;
        }
        return false;
    }

    /** Whether a pixel is where its colour ends (a line of it, a panel's rim). */
    private static boolean edge(int[] px, int w, int h, int x, int y) {
        int c = px[y * w + x];
        for (int k = 0; k < 4; k++) {
            int nx = x + DX[k], ny = y + DY[k];
            if (nx < 0 || ny < 0 || nx >= w || ny >= h || px[ny * w + nx] != c) return true;
        }
        return false;
    }

    private static boolean seen(int c) {
        return c >>> 24 != 0;
    }

    private static int rgb(int c) {
        return c & 0xFFFFFF;
    }

    private static boolean is(int c, int rgb) {
        return seen(c) && rgb(c) == rgb;
    }

    private static boolean grey(int c) {
        int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
        return Math.abs(r - g) <= 6 && Math.abs(g - b) <= 6 && Math.abs(r - b) <= 6;
    }

    private static int level(int c) {
        return ((c >> 16 & 255) + (c >> 8 & 255) + (c & 255)) / 3;
    }
}
