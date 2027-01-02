package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.FoeSettings;
import com.omori.omorimod.foe.book.FoesConfig;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleConsumer;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/**
 * What the two screens of OMORI's enemies have in common (FoesScreen: all of them; FoeScreen: one): on the left, rows to go up and
 * down in, with names over them, each with what it is set to now; on the right, what comes of it; below, what the one pointed
 * at is, and what can be done. And what is being chosen: not what is used until it is applied, and still there the next time
 * it is opened.
 */
abstract class FoeRowsScreen extends CanvasScreen {

    static final String KEY = "foes." + OmoriMod.MOD_ID + ".screen.";
    static final int LIST_X = 10, LIST_W = 300, TOP = 47, PANELS_H = 302, ROW = 21, PANEL_X = 316, PANEL_W = 314, ABOUT_Y = 354, ABOUT_H = 62,
            BUTTONS_Y = 421, BUTTONS_H = 48, RED = 0xFFE03C3C, GREEN = 0xFF7CE97C, DARK = 0xFF3C3C3C;
    private static final int LABEL_X = LIST_X + 38, VALUE_X = LIST_X + LIST_W - 36, BAR_X = LIST_X + LIST_W - 9, BAR_W = 4, LONGEST = 7;

    /** A row: a name over those that follow, or something to change, to open, or both. */
    static final class Row {
        final String id;
        final Component name;
        boolean header;
        @Nullable
        Supplier<Component> value, about;
        /** Left and right; pressed; a number typed; as it comes. */
        @Nullable
        IntConsumer change;
        @Nullable
        Runnable use, comes;
        @Nullable
        DoubleConsumer typed;
        /** Whether it is otherwise than as it comes. */
        Supplier<Boolean> changed = () -> false;
        @Nullable
        net.minecraft.resources.ResourceLocation picture;
        /** What the screen that has it knows it by. */
        @Nullable
        Object of;

        Row(String id, Component name) {
            this.id = id;
            this.name = name;
        }

        static Row header(Component name) {
            Row row = new Row("", name);
            row.header = true;
            return row;
        }

        Row value(Supplier<Component> value) {
            this.value = value;
            return this;
        }

        Row about(Supplier<Component> about) {
            this.about = about;
            return this;
        }

        Row change(IntConsumer change) {
            this.change = change;
            return this;
        }

        Row use(Runnable use) {
            this.use = use;
            return this;
        }

        Row typed(DoubleConsumer typed) {
            this.typed = typed;
            return this;
        }

        Row comes(Supplier<Boolean> changed, Runnable comes) {
            this.changed = changed;
            this.comes = comes;
            return this;
        }

        Row of(Object of) {
            this.of = of;
            return this;
        }

        Row picture(net.minecraft.resources.ResourceLocation picture) {
            this.picture = picture;
            return this;
        }
    }

    /** What is being chosen and is not used yet (null: what is used). */
    @Nullable
    private static FoeSettings choosing;

    static FoeSettings chosen() {
        return choosing == null ? FoeRules.settings() : choosing;
    }

    static void choose(@Nullable FoeSettings settings) {
        choosing = settings == null || settings.equals(FoeRules.settings()) ? null : settings;
    }

    /** Whether there is anything chosen that is not used yet. */
    static boolean waiting() {
        return choosing != null && !choosing.equals(FoeRules.settings());
    }

    protected List<Row> rows = new ArrayList<>();
    /** The row pointed at and the first one seen; the button pointed at (-1: none, the rows). */
    protected int selected, scroll, button = -1;
    /** What was just done, told in place of what the one pointed at is. */
    @Nullable
    protected Component done;
    /** The number being typed ("": none). */
    protected String typing = "";

    FoeRowsScreen(Component title, Screen parent) {
        super(title, parent);
    }

    @Override
    protected void init() {
        super.init();
        FoeFights.look();
    }

    // ---------------------------------------------------------------- what each of the two says

    /** Where the rows begin, and how many of them are seen. */
    abstract int rowsY();

    abstract int seen();

    abstract int[] buttonsX();

    abstract int[] buttonsW();

    /** What that button is called; whether it can be pressed. */
    abstract Component button(int at);

    boolean can(int at) {
        return true;
    }

    abstract void press(int at);

    /** What is told on the right. */
    abstract void panel(GuiGraphics graphics);

    /** What is told of a row that says nothing of itself. */
    Component about(Row row) {
        return row.about == null ? Component.empty() : row.about.get();
    }

    /** ...and of the button pointed at. */
    abstract Component aboutButton(int at);

    // ---------------------------------------------------------------- applied

    /** Whether the settings can be written from here: not those of a server of someone else's. */
    static boolean mine() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null || mc.hasSingleplayerServer();
    }

    /** What is chosen used from now on, and written. */
    void apply() {
        if (!mine()) {
            done = Component.translatable(KEY + "done.not_yours");
            play(ModSounds.MENU_BUZZER);
            return;
        }
        boolean some = waiting();
        FoesConfig.choose(chosen());
        choosing = null;
        done = Component.translatable(KEY + (some ? minecraft.level == null ? "done.applied" : "done.applied.now" : "done.nothing"));
        play(ModSounds.MENU_SELECT);
    }

    // ---------------------------------------------------------------- pointed at

    @Nullable
    Row row() {
        return button >= 0 || selected < 0 || selected >= rows.size() ? null : rows.get(selected);
    }

    void scroll(int to) {
        scroll = Math.clamp(to, 0, Math.max(0, rows.size() - seen()));
    }

    void point(int at) {
        if (at < 0 || at >= rows.size() || rows.get(at).header || at == selected && button < 0) {
            return;
        }
        typed();
        selected = at;
        button = -1;
        done = null;
        play(ModSounds.MENU_CURSOR);
    }

    /** That one pointed at, and seen (the name over it too, if it is the first under it). */
    void go(int at) {
        point(at);
        show(at);
    }

    void show(int at) {
        int first = at > 0 && rows.get(at - 1).header ? at - 1 : at;
        if (first < scroll) {
            scroll(first);
        } else if (at >= scroll + seen()) {
            scroll(at - seen() + 1);
        }
    }

    void pointAtButton(int at) {
        if (at != button) {
            typed();
            button = at;
            done = null;
            play(ModSounds.MENU_CURSOR);
        }
    }

    /** So many up or down, from one end round to the other. */
    void move(int by) {
        if (rows.stream().allMatch(row -> row.header)) {
            return;
        }
        int at = selected;
        for (int left = Math.abs(by); left > 0; left--) {
            int next = at;
            do {
                next += Integer.signum(by);
                if (Math.abs(by) == 1) next = Math.floorMod(next, rows.size());
            } while (next >= 0 && next < rows.size() && rows.get(next).header);
            if (next < 0 || next >= rows.size()) {
                break;
            }
            at = next;
        }
        button = -1;
        if (at == selected) {
            show(at);
        } else {
            go(at);
        }
    }

    /** To the first under the next name over them, or under this one, or under the one before. */
    void group(int by) {
        for (int i = selected + (by < 0 ? -2 : 1); i >= 0 && i < rows.size(); i += by) {
            if (rows.get(i).header && i + 1 < rows.size()) {
                go(i + 1);
                return;
            }
        }
        if (by < 0) {
            scroll(0);
            move(-rows.size());
        }
    }

    // ---------------------------------------------------------------- changed

    void change(int step) {
        Row row = row();
        if (row == null || row.change == null || !typed()) {
            return;
        }
        row.change.accept(step);
        done = null;
        play(ModSounds.MENU_CURSOR);
    }

    /** What was being typed taken, if it is a number; whether nothing is left half done. */
    boolean typed() {
        if (typing.isEmpty()) {
            return true;
        }
        String number = typing.replace(',', '.');
        typing = "";
        Row row = selected >= 0 && selected < rows.size() ? rows.get(selected) : null;
        try {
            double value = Double.parseDouble(number);
            if (row != null && row.typed != null) {
                row.typed.accept(value);
            }
            return true;
        } catch (NumberFormatException e) {
            play(ModSounds.MENU_BUZZER);
            return false;
        }
    }

    void use() {
        if (button >= 0) {
            if (can(button)) {
                press(button);
            } else {
                // (The one that can't be: APPLY, on a server of someone else's.)
                done = Component.translatable(KEY + "done.not_yours");
                play(ModSounds.MENU_BUZZER);
            }
            return;
        }
        Row row = row();
        if (row == null) {
            play(ModSounds.MENU_BUZZER);
        } else if (!typing.isEmpty()) {
            if (typed()) play(ModSounds.MENU_SELECT);
        } else if (row.use != null) {
            play(ModSounds.MENU_SELECT);
            row.use.run();
        } else {
            change(1);
        }
    }

    /** The one pointed at, as it comes. */
    void asItComes() {
        Row row = row();
        typing = "";
        if (row != null && row.comes != null) {
            row.comes.run();
            done = null;
            play(ModSounds.MENU_CANCEL);
        }
    }

    // ---------------------------------------------------------------- drawn

    @Override
    protected void draw(GuiGraphics graphics) {
        OmoriMenuScreen.box(graphics, 10, 8, 620, 34);
        heading(graphics);
        list(graphics);
        OmoriMenuScreen.box(graphics, PANEL_X, TOP, PANEL_W, PANELS_H);
        panel(graphics);
        OmoriMenuScreen.box(graphics, 10, ABOUT_Y, 620, ABOUT_H);
        Row row = row();
        Component about = done != null ? done : button >= 0 ? can(button) ? aboutButton(button) : Component.translatable(KEY + "done.not_yours") : row == null ? Component.empty() : about(row);
        wrapped(graphics, about, 24, ABOUT_Y + 10, 594, done != null ? YELLOW : WHITE, 1.2F, 3);
        for (int i = 0; i < buttonsX().length; i++) {
            button(graphics, button(i), buttonsX()[i], BUTTONS_Y, buttonsW()[i], BUTTONS_H, can(i) ? WHITE : GREY, button == i);
        }
        FoeFights.reckon();
    }

    /** What it is, and how things are, along the top. */
    void heading(GuiGraphics graphics) {
        text(graphics, title, 24, 19, WHITE, 1.5F);
        Component is = waiting() ? Component.translatable(KEY + "is.waiting") : Component.translatable(KEY + "is.used", FoesScreen.used());
        text(graphics, is, 618 - width(is, 1.1F), 21, waiting() ? YELLOW : GREY, 1.1F);
    }

    void list(GuiGraphics graphics) {
        int top = rowsY();
        OmoriMenuScreen.box(graphics, LIST_X, top - 5, LIST_W, TOP + PANELS_H - top + 5);
        for (int line = 0; line < seen() && scroll + line < rows.size(); line++) {
            Row row = rows.get(scroll + line);
            int y = top + line * ROW;
            if (row.header) {
                int room = Math.min(220, width(row.name, 1.1F));
                fitted(graphics, row.name, LABEL_X - 22, y + 6, 220, GREY, 1.1F);
                graphics.fill(LABEL_X - 16 + room, y + 11, BAR_X - 6, y + 12, DARK);
                continue;
            }
            boolean now = scroll + line == selected && button < 0;
            int x = LABEL_X, right = VALUE_X - 4;
            if (row.picture != null) {
                FoeCard.picture(graphics, row.picture, x - 3, y + 1, 19);
                x += 21;
                right += 24;
            }
            Component value = now && !typing.isEmpty() ? Component.literal(typing + (net.minecraft.Util.getMillis() / 400 % 2 == 0 ? "_" : " "))
                    : row.value == null ? Component.empty() : row.value.get();
            int wide = Math.min(width(value, TEXT), (right - x) * 3 / 5);
            fitted(graphics, value, right - wide, y + 5, Math.max(1, wide), row.picture != null && !row.changed.get() ? GREY : row.changed.get() || now && !typing.isEmpty() ? YELLOW : WHITE);
            fitted(graphics, row.name, x, y + 5, right - wide - 8 - x, row.changed.get() && row.picture != null ? YELLOW : WHITE);
            if (now) {
                OmoriMenuScreen.hand(graphics, LIST_X + 5, y + 4, true);
                if (row.change != null) {
                    text(graphics, Component.literal("<"), VALUE_X + 2, y + 5, WHITE, TEXT);
                    text(graphics, Component.literal(">"), VALUE_X + 13, y + 5, WHITE, TEXT);
                }
            }
        }
        if (rows.size() > seen()) {
            int all = seen() * ROW, bar = Math.max(16, all * seen() / rows.size());
            graphics.fill(BAR_X, top, BAR_X + BAR_W, top + all, DARK);
            int at = top + Math.round((all - bar) * scroll / (float) (rows.size() - seen()));
            graphics.fill(BAR_X, at, BAR_X + BAR_W, at + bar, WHITE);
        }
    }

    // ---------------------------------------------------------------- used

    /** The next button after that one, or back to the rows. */
    void nextButton(int by) {
        int all = buttonsX().length, next = button + by;
        if (next < -1) next = all - 1;
        if (next >= all) next = -1;
        pointAtButton(next);
    }

    /** What the keys that both have do; whether it was one of them. */
    boolean key(int key) {
        switch (key) {
            case GLFW.GLFW_KEY_UP -> move(-1);
            case GLFW.GLFW_KEY_DOWN -> move(1);
            case GLFW.GLFW_KEY_PAGE_UP -> move(1 - seen());
            case GLFW.GLFW_KEY_PAGE_DOWN -> move(seen() - 1);
            case GLFW.GLFW_KEY_HOME -> move(-Math.max(2, rows.size()));
            case GLFW.GLFW_KEY_END -> move(Math.max(2, rows.size()));
            case GLFW.GLFW_KEY_LEFT -> sideways(-1);
            case GLFW.GLFW_KEY_RIGHT -> sideways(1);
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> use();
            case GLFW.GLFW_KEY_TAB -> nextButton(hasShiftDown() ? -1 : 1);
            case GLFW.GLFW_KEY_ESCAPE -> onClose();
            default -> {
                return false;
            }
        }
        return true;
    }

    private void sideways(int by) {
        Row row = row();
        if (button >= 0) {
            pointAtButton(Math.floorMod(button + by, buttonsX().length));
        } else if (row != null && row.change != null) {
            change(by);
        } else {
            group(by);
        }
    }

    /** A digit of a number for the row pointed at. */
    boolean digit(char letter) {
        Row row = row();
        if (row != null && row.typed != null && typing.length() < LONGEST
                && (letter >= '0' && letter <= '9' || letter == '-' && typing.isEmpty() || (letter == '.' || letter == ',') && !typing.contains(".") && !typing.contains(","))) {
            typing += letter;
            return true;
        }
        return false;
    }

    /** The row at that place (-1: none, or a name over them). */
    private int at(double x, double y) {
        int line = (int) Math.floor((y - rowsY()) / ROW);
        return x >= LIST_X + 2 && x < BAR_X - 2 && line >= 0 && line < seen() && scroll + line < rows.size() && !rows.get(scroll + line).header ? scroll + line : -1;
    }

    private int buttonAt(double x, double y) {
        for (int i = 0; i < buttonsX().length; i++) {
            if (y >= BUTTONS_Y && y < BUTTONS_Y + BUTTONS_H && x >= buttonsX()[i] && x < buttonsX()[i] + buttonsW()[i]) return i;
        }
        return -1;
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        // (Not while a number is being typed: the mouse may be anywhere.)
        if (!typing.isEmpty()) {
            return;
        }
        double x = canvasX(mouseX), y = canvasY(mouseY);
        int at = at(x, y), pointed = buttonAt(x, y);
        if (pointed >= 0) {
            pointAtButton(pointed);
        } else if (at >= 0) {
            point(at);
        }
    }

    private boolean dragging;

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int pressed) {
        double x = canvasX(mouseX), y = canvasY(mouseY);
        int pointed = buttonAt(x, y), at = at(x, y);
        if (pointed >= 0) {
            pointAtButton(pointed);
            use();
            return true;
        }
        if (x >= BAR_X - 3 && x < BAR_X + BAR_W + 3 && y >= rowsY() && y < rowsY() + seen() * ROW && rows.size() > seen()) {
            dragging = true;
            drag(y);
            return true;
        }
        if (at < 0) {
            return super.mouseClicked(mouseX, mouseY, pressed);
        }
        if (at == selected && button < 0 && !typing.isEmpty()) {
            // (The number being typed there is taken, and no more.)
            use();
            return true;
        }
        point(at);
        Row row = rows.get(at);
        if (row.change != null && (pressed == GLFW.GLFW_MOUSE_BUTTON_RIGHT || x >= VALUE_X && x < VALUE_X + 11)) {
            change(-1);
        } else if (row.change != null && (x >= VALUE_X + 11 || row.use == null)) {
            change(1);
        } else {
            use();
        }
        return true;
    }

    private void drag(double y) {
        double part = (y - rowsY()) / (seen() * ROW);
        scroll((int) Math.round(part * rows.size() - seen() / 2.0));
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int pressed, double dx, double dy) {
        if (dragging) {
            drag(canvasY(mouseY));
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, pressed, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int pressed) {
        dragging = false;
        return super.mouseReleased(mouseX, mouseY, pressed);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        double x = canvasX(mouseX);
        if (x >= LIST_X && x < LIST_X + LIST_W && scrollY != 0) {
            scroll(scroll - (int) Math.signum(scrollY) * 2);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void onClose() {
        typed();
        super.onClose();
    }

    // ---------------------------------------------------------------- for tests

    /** That row (or "button.0"...) pointed at, and seen. */
    public void pointAt(String id) {
        if (id.startsWith("button.")) {
            button = Integer.parseInt(id.substring("button.".length()));
            return;
        }
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).id.equals(id)) {
                selected = i;
                button = -1;
                show(i);
                return;
            }
        }
        throw new IllegalArgumentException("no row " + id);
    }

    /** The middle of that row, on the screen; or its ">", its "<". */
    public double[] rowForTests(String id, int side) {
        pointAt(id);
        return place(side == 0 ? LABEL_X + 60 : side < 0 ? VALUE_X + 5 : VALUE_X + 16, rowsY() + (selected - scroll + 0.5) * ROW);
    }

    public List<String> ids() {
        return rows.stream().filter(row -> !row.header).map(row -> row.id).toList();
    }

    public String valueOf(String id) {
        return rows.stream().filter(row -> row.id.equals(id) && row.value != null).map(row -> row.value.get().getString()).findFirst().orElse("");
    }

    /** What is being chosen. */
    public static FoeSettings chosenForTests() {
        return chosen();
    }

    public static void forget() {
        choosing = null;
    }

    /** Whether all it has asked for is told. */
    public boolean toldForTests() {
        return FoeFights.done();
    }
}
