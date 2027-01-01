package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.balance.Armory;
import com.omori.omorimod.balance.Gear;
import com.omori.omorimod.balance.Loadout;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/**
 * One chosen of all the weapons there are, or armors, or pieces of one (balance/Armory), whatever mod they are of: from
 * BalanceScreen, for the player an OMORI is made as strong as. Each with its picture, its name and what it gives; under the
 * name of its mod, Minecraft's own first, or the strongest first (TAB). What is typed is looked for in their names, their
 * ids and their mods' (without minding accents); then the tools that hit are there too, and what does not say what it does
 * (bows, guns, staffs). Up and down go through them, left and right from one mod to the next; ENTER or a click chooses, ESC
 * leaves it as it was.
 */
public class GearPickScreen extends CanvasScreen {

    private static final String KEY = "balance." + OmoriMod.MOD_ID + ".pick.";
    /** What is typed; the list, its columns' names, its rows; what the one pointed at is; what can be done. */
    private static final int SEARCH_Y = 47, SEARCH_H = 30, LIST_Y = 82, LIST_H = 267, ROWS_Y = LIST_Y + 33, ROW = 19, ROWS = 12,
            ABOUT_Y = 354, ABOUT_H = 62, BUTTONS_Y = 421, BUTTONS_H = 48;
    private static final int[] BUTTONS_X = {10, 192, 498}, BUTTONS_W = {176, 300, 132};
    private static final int LEFT = 48, BAR_X = 614, BAR_W = 6, COLUMN = 74, RIGHT = 604;
    private static final int LONGEST = 40;

    /** A column: its name, what each has there ("": nothing to say). */
    private record Column(String name, Function<Armory.Choice, String> value) {
    }

    /** A row: a mod's name, or something to choose. */
    private record Line(@Nullable String mod, @Nullable Armory.Choice choice) {
    }

    private final String kind;
    private final List<Armory.Choice> choices;
    private final List<Item> now;
    private final BiFunction<Loadout, Armory.Choice, Loadout> with;
    private final Consumer<Armory.Choice> chosen;
    private final ToDoubleFunction<Armory.Choice> strength;
    private final List<Column> columns = new ArrayList<>();
    /** Each one's name; all that is looked in for what is typed; each mod's name. */
    private final Map<Armory.Choice, Component> names = new LinkedHashMap<>();
    private final Map<Armory.Choice, String> found = new LinkedHashMap<>();
    private final Map<String, String> mods = new LinkedHashMap<>();
    private List<Line> lines = List.of();
    private String typed = "";
    private boolean strongest, dragging, ready;
    /** The row pointed at, the first one seen; the button the mouse is on (-1: none). */
    private int selected, scroll, button = -1;

    /**
     * @param kind    "weapon", "armor", "helmet"...
     * @param now     the one there is
     * @param with    a loadout with one of them
     * @param chosen  what is done with the one chosen
     */
    GearPickScreen(Screen parent, String kind, List<Armory.Choice> choices, List<Item> now, BiFunction<Loadout, Armory.Choice, Loadout> with, Consumer<Armory.Choice> chosen) {
        super(Component.translatable(KEY + kind), parent);
        this.kind = kind;
        this.choices = choices;
        this.now = now;
        this.with = with;
        this.chosen = chosen;
        boolean weapon = kind.equals("weapon");
        strength = weapon ? Armory.Choice::hits : Armory.Choice::lasts;
        if (weapon) {
            columns.add(new Column("hit", choice -> choice.kind() == Armory.Kind.UNTOLD ? "?" : Loadout.number(choice.gear().damage())));
            columns.add(new Column("swings", choice -> choice.kind() == Armory.Kind.UNTOLD ? "?" : Loadout.number(choice.gear().swings())));
        } else {
            columns.add(new Column("armor", choice -> Loadout.number(choice.gear().armor())));
            columns.add(new Column("toughness", choice -> Loadout.number(choice.gear().toughness())));
        }
        // (What few of them give: only if some of these does.)
        Gear bare = Loadout.NOTHING.gear();
        more("health", bare.health(), Gear::health);
        if (!weapon) {
            more("hit", bare.damage(), Gear::damage);
        }
        for (Armory.Choice choice : choices) {
            Component name = choice.nothing() ? Component.translatable("balance." + OmoriMod.MOD_ID + (kind.equals("armor") ? ".armor.minecraft.none" : ".none." + kind))
                    : choice.items().size() > 1 ? GearWords.armor(choice) : GearWords.capitals(GearWords.name(choice.item()));
            names.put(choice, name);
            StringBuilder all = new StringBuilder(name.getString());
            if (!choice.nothing()) {
                all.append(' ').append(choice.id()).append(' ').append(mods.computeIfAbsent(choice.mod(), GearWords::mod)).append(' ').append(choice.mod());
                choice.items().stream().filter(item -> item != Items.AIR).forEach(item -> all.append(' ').append(GearWords.name(item)).append(' ').append(Loadout.id(item)));
            }
            found.put(choice, plain(all.toString()));
        }
        look();
    }

    private void more(String name, double bare, ToDoubleFunction<Gear> value) {
        if (choices.stream().anyMatch(choice -> Math.abs(value.applyAsDouble(choice.gear()) - bare) > 1e-6)) {
            columns.add(new Column(name, choice -> {
                double more = value.applyAsDouble(choice.gear()) - bare;
                return Math.abs(more) < 1e-6 ? "" : (more > 0 ? "+" : "") + Loadout.number(more);
            }));
        }
    }

    /** Small letters, no accents, "_" as a space: what is typed and what it is looked for in. */
    private static String plain(String words) {
        return Normalizer.normalize(words, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).replace('_', ' ');
    }

    // ---------------------------------------------------------------- what is seen

    /** The ones that have what is typed, each word of it, in the order there is. */
    private void look() {
        String[] words = plain(typed).strip().split("\\s+");
        List<Armory.Choice> seen = choices.stream().filter(choice -> typed.isBlank() ? choice.kind() == Armory.Kind.ARMS || choice.items().equals(now)
                : List.of(words).stream().allMatch(found.get(choice)::contains)).toList();
        List<Line> lines = new ArrayList<>();
        seen.stream().filter(Armory.Choice::nothing).forEach(none -> lines.add(new Line(null, none)));
        List<Armory.Choice> some = seen.stream().filter(choice -> !choice.nothing()).toList();
        if (strongest) {
            some.stream().sorted(Comparator.comparingDouble(strength).reversed()).forEach(choice -> lines.add(new Line(null, choice)));
        } else {
            Map<String, List<Armory.Choice>> theirs = new LinkedHashMap<>();
            some.forEach(choice -> theirs.computeIfAbsent(choice.mod(), mod -> new ArrayList<>()).add(choice));
            theirs.keySet().stream().sorted(Comparator.comparing((String mod) -> !mod.equals("minecraft")).thenComparing(mod -> plain(mods.get(mod)))).forEach(mod -> {
                lines.add(new Line(mods.get(mod), null));
                theirs.get(mod).forEach(choice -> lines.add(new Line(null, choice)));
            });
        }
        this.lines = lines;
        // The one there is; looking for something, the first found.
        int at = -1;
        for (int i = 0; i < lines.size(); i++) {
            Armory.Choice choice = lines.get(i).choice;
            if (choice != null && (at < 0 || typed.isBlank() && choice.items().equals(now))) {
                at = i;
            }
        }
        selected = at;
        scroll(at - ROWS / 2);
    }

    private void scroll(int to) {
        scroll = Math.clamp(to, 0, Math.max(0, lines.size() - ROWS));
    }

    /** ...by the mouse: what is pointed at, one of those seen still (the one under it, if {@code under} is one). */
    private void scrolled(int to, double x, double y) {
        scroll(to);
        int under = at(x, y), at = under >= 0 ? under : Math.clamp(selected, scroll, Math.max(scroll, Math.min(scroll + ROWS, lines.size()) - 1));
        if (at < lines.size() && selected >= 0) {
            // (A mod's name, there: the first of its.)
            selected = lines.get(at).choice != null ? at : at + 1 < lines.size() && at + 1 < scroll + ROWS ? at + 1 : Math.max(0, at - 1);
        }
    }

    private void point(int at) {
        if (at >= 0 && at < lines.size() && lines.get(at).choice != null && at != selected) {
            selected = at;
            play(ModSounds.MENU_CURSOR);
        }
    }

    /** That row pointed at, and seen (the name of its mod too, if it is the first of it). */
    private void go(int at) {
        point(at);
        int first = at > 0 && lines.get(at - 1).choice == null ? at - 1 : at;
        if (first < scroll) {
            scroll(first);
        } else if (at >= scroll + ROWS) {
            scroll(at - ROWS + 1);
        }
    }

    /** So many of them up or down (past an end: one by one, round; by more, to the end). */
    private void move(int by) {
        if (selected < 0) {
            return;
        }
        int at = selected;
        for (int left = Math.abs(by); left > 0; left--) {
            int next = at;
            do {
                next += Integer.signum(by);
                if (Math.abs(by) == 1) next = Math.floorMod(next, lines.size());
            } while (next >= 0 && next < lines.size() && lines.get(next).choice == null);
            if (next < 0 || next >= lines.size()) {
                break;
            }
            at = next;
        }
        go(at);
    }

    /** To the first of the next mod's, or of this one's, or of the one before (the strongest first: a page of them). */
    private void mod(int by) {
        if (strongest || selected < 0) {
            move(by * (ROWS - 1));
            return;
        }
        for (int i = selected + (by < 0 ? -2 : 1); i >= 0 && i < lines.size(); i += by) {
            if (lines.get(i).choice == null) {
                go(i + 1);
                return;
            }
        }
        move(by * lines.size());
    }

    private void choose() {
        if (selected < 0) {
            play(ModSounds.MENU_BUZZER);
            return;
        }
        play(ModSounds.MENU_SELECT);
        chosen.accept(lines.get(selected).choice);
        minecraft.setScreen(parent);
    }

    private void order() {
        Armory.Choice was = selected < 0 ? null : lines.get(selected).choice;
        strongest = !strongest;
        play(ModSounds.MENU_SELECT);
        look();
        for (int i = 0; i < lines.size() && typed.isBlank(); i++) {
            if (was != null && was.equals(lines.get(i).choice)) {
                selected = i;
                scroll(i - ROWS / 2);
            }
        }
    }

    private void press(int button) {
        switch (button) {
            case 0 -> choose();
            case 1 -> order();
            default -> onClose();
        }
    }

    // ---------------------------------------------------------------- drawn

    @Override
    protected void draw(GuiGraphics graphics) {
        OmoriMenuScreen.box(graphics, 10, 8, 620, 34);
        text(graphics, title, 24, 19, WHITE, 1.5F);
        Component many = Component.literal(String.valueOf(lines.stream().filter(line -> line.choice != null && !line.choice.nothing()).count()));
        text(graphics, many, 618 - width(many, TEXT), 20, GREY, TEXT);
        OmoriMenuScreen.box(graphics, 10, SEARCH_Y, 620, SEARCH_H);
        // (What is typed, and where the next letter goes.)
        boolean blinks = net.minecraft.Util.getMillis() / 400 % 2 == 0;
        if (typed.isEmpty()) {
            text(graphics, Component.translatable(KEY + "search"), LEFT + 8, SEARCH_Y + 10, GREY, TEXT);
        } else {
            text(graphics, GearWords.capitals(typed), LEFT, SEARCH_Y + 10, YELLOW, TEXT);
        }
        if (blinks) {
            int at = LEFT + (typed.isEmpty() ? 0 : width(GearWords.capitals(typed), TEXT) + 2);
            graphics.fill(at, SEARCH_Y + 8, at + 2, SEARCH_Y + 22, YELLOW);
        }
        list(graphics);
        OmoriMenuScreen.box(graphics, 10, ABOUT_Y, 620, ABOUT_H);
        about(graphics);
        for (int i = 0; i < BUTTONS_X.length; i++) {
            Component name = Component.translatable(KEY + List.of("choose", strongest ? "by_mod" : "strongest", "back").get(i));
            button(graphics, name, BUTTONS_X[i], BUTTONS_Y, BUTTONS_W[i], BUTTONS_H, WHITE, button == i);
        }
    }

    private void list(GuiGraphics graphics) {
        OmoriMenuScreen.box(graphics, 10, LIST_Y, 620, LIST_H);
        for (int i = 0; i < columns.size(); i++) {
            centred(graphics, Component.translatable(KEY + "column." + columns.get(i).name), column(i), LIST_Y + 11, GREY, 1);
        }
        if (selected < 0) {
            text(graphics, Component.translatable(KEY + "none"), LEFT, ROWS_Y + 3, GREY, TEXT);
        }
        for (int row = 0; row < ROWS && scroll + row < lines.size(); row++) {
            Line line = lines.get(scroll + row);
            int y = ROWS_Y + row * ROW;
            if (line.choice == null) {
                Component mod = GearWords.capitals(line.mod);
                fitted(graphics, mod, LEFT - 20, y + 4, 300, GREY);
                graphics.fill(LEFT - 14 + Math.min(300, width(mod, TEXT)), y + 9, RIGHT, y + 10, 0xFF3C3C3C);
                continue;
            }
            Armory.Choice choice = line.choice;
            int x = LEFT;
            for (Item item : choice.items()) {
                if (!choice.nothing()) GearWords.picture(graphics, item, x, y);
                x += 18;
            }
            x = choice.nothing() ? LEFT : x + 5;
            int colour = choice.items().equals(now) ? YELLOW : choice.nothing() ? GREY : WHITE, room = column(0) - COLUMN / 2 - x;
            Component name = names.get(choice);
            // (The strongest first: each one's mod beside it.)
            Component mod = strongest && !choice.nothing() ? GearWords.capitals(mods.get(choice.mod())) : null;
            int theirs = mod == null ? 0 : Math.min(150, width(mod, 1));
            fitted(graphics, name, x, y + 4, room - (mod == null ? 0 : theirs + 10), colour);
            if (mod != null) {
                fitted(graphics, mod, x + room - theirs, y + 5, theirs, GREY, 1);
            }
            for (int i = 0; i < columns.size() && !choice.nothing(); i++) {
                centred(graphics, Component.literal(columns.get(i).value.apply(choice)), column(i), y + 4, colour);
            }
            if (scroll + row == selected) {
                OmoriMenuScreen.hand(graphics, LEFT - 32, y + 3, true);
            }
        }
        if (lines.size() > ROWS) {
            int all = ROWS * ROW, bar = Math.max(16, all * ROWS / lines.size());
            graphics.fill(BAR_X, ROWS_Y, BAR_X + BAR_W, ROWS_Y + all, 0xFF3C3C3C);
            int at = ROWS_Y + Math.round((all - bar) * scroll / (float) (lines.size() - ROWS));
            graphics.fill(BAR_X, at, BAR_X + BAR_W, at + bar, WHITE);
        }
    }

    /** The middle of that column (the first one is the leftmost). */
    private int column(int i) {
        return RIGHT - COLUMN / 2 - (columns.size() - 1 - i) * COLUMN;
    }

    /** What the one pointed at is, whose, and what else it gives. */
    private void about(GuiGraphics graphics) {
        if (selected < 0) {
            return;
        }
        Armory.Choice choice = lines.get(selected).choice;
        if (choice.nothing()) {
            text(graphics, names.get(choice), 24, ABOUT_Y + 11, WHITE, TEXT);
            return;
        }
        Component name = names.get(choice);
        String mod = mods.get(choice.mod()), id = choice.items().size() > 1 ? choice.mod() : choice.id().toString();
        int room = Math.min(330, width(name, TEXT));
        fitted(graphics, name, 24, ABOUT_Y + 11, 330, WHITE);
        fitted(graphics, Component.literal(id.equalsIgnoreCase(mod) ? mod : mod + "  -  " + id), 24 + room + 16, ABOUT_Y + 12, 578 - room, GREY, 1);
        String others = GearWords.others(with.apply(Loadout.NOTHING, choice));
        Component more = choice.kind() == Armory.Kind.UNTOLD ? Component.translatable(KEY + (kind.equals("weapon") ? "untold" : "untold.worn"))
                : !others.isEmpty() ? Component.translatable(KEY + "others", others) : choice.kind() == Armory.Kind.TOOL ? Component.translatable(KEY + "tool") : Component.empty();
        wrapped(graphics, more, 24, ABOUT_Y + 30, 594, GREY, 1.1F, 2);
    }

    // ---------------------------------------------------------------- used

    /** (The key it was opened with is a letter too: what comes of it is not typed.) */
    @Override
    public void tick() {
        ready = true;
    }

    @Override
    public boolean charTyped(char letter, int modifiers) {
        if (ready && typed.length() < LONGEST && StringUtil.isAllowedChatCharacter(letter) && !(letter == ' ' && typed.isEmpty())) {
            typed += letter;
            look();
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        switch (key) {
            case GLFW.GLFW_KEY_UP -> move(-1);
            case GLFW.GLFW_KEY_DOWN -> move(1);
            case GLFW.GLFW_KEY_PAGE_UP -> move(1 - ROWS);
            case GLFW.GLFW_KEY_PAGE_DOWN -> move(ROWS - 1);
            case GLFW.GLFW_KEY_HOME -> move(-Math.max(2, lines.size()));
            case GLFW.GLFW_KEY_END -> move(Math.max(2, lines.size()));
            case GLFW.GLFW_KEY_LEFT -> mod(-1);
            case GLFW.GLFW_KEY_RIGHT -> mod(1);
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> choose();
            case GLFW.GLFW_KEY_TAB -> order();
            case GLFW.GLFW_KEY_ESCAPE -> onClose();
            case GLFW.GLFW_KEY_BACKSPACE, GLFW.GLFW_KEY_DELETE -> {
                if (!typed.isEmpty()) {
                    typed = key == GLFW.GLFW_KEY_DELETE || (modifiers & GLFW.GLFW_MOD_CONTROL) != 0 ? "" : typed.substring(0, typed.length() - 1);
                    look();
                }
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    /** The row at that place (-1: none, or a mod's name). */
    private int at(double x, double y) {
        int row = (int) Math.floor((y - ROWS_Y) / ROW);
        return x >= 12 && x < BAR_X - 4 && row >= 0 && row < ROWS && scroll + row < lines.size() && lines.get(scroll + row).choice != null ? scroll + row : -1;
    }

    private static int buttonAt(double x, double y) {
        for (int i = 0; i < BUTTONS_X.length; i++) {
            if (y >= BUTTONS_Y && y < BUTTONS_Y + BUTTONS_H && x >= BUTTONS_X[i] && x < BUTTONS_X[i] + BUTTONS_W[i]) return i;
        }
        return -1;
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        double x = canvasX(mouseX), y = canvasY(mouseY);
        int on = buttonAt(x, y);
        if (on != button) {
            button = on;
            if (on >= 0) play(ModSounds.MENU_CURSOR);
        }
        point(at(x, y));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int pressed) {
        double x = canvasX(mouseX), y = canvasY(mouseY);
        int on = buttonAt(x, y), at = at(x, y);
        if (on >= 0) {
            press(on);
        } else if (at >= 0) {
            point(at);
            choose();
        } else if (x >= BAR_X - 4 && x < BAR_X + BAR_W + 6 && y >= ROWS_Y && y < ROWS_Y + ROWS * ROW) {
            dragging = true;
            drag(x, y);
        } else {
            return super.mouseClicked(mouseX, mouseY, pressed);
        }
        return true;
    }

    private void drag(double x, double y) {
        scrolled((int) Math.round((y - ROWS_Y) / (ROWS * ROW) * lines.size() - ROWS / 2.0), x, y);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int pressed, double byX, double byY) {
        if (dragging) {
            drag(canvasX(mouseX), canvasY(mouseY));
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, pressed, byX, byY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int pressed) {
        dragging = false;
        return super.mouseReleased(mouseX, mouseY, pressed);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scrolled(scroll - (int) Math.signum(scrollY) * 3, canvasX(mouseX), canvasY(mouseY));
        return true;
    }

    // ---------------------------------------------------------------- for tests

    /** What is seen, in its order (a mod's name: in square brackets). */
    public List<String> seen() {
        return lines.stream().map(line -> line.choice == null ? "[" + line.mod + "]" : names.get(line.choice).getString()).toList();
    }

    @Nullable
    public Armory.Choice pointed() {
        return selected < 0 ? null : lines.get(selected).choice;
    }

    /** The middle of the row pointed at, on the screen. */
    public double[] rowForTests() {
        return place(300, ROWS_Y + (selected - scroll + 0.5) * ROW);
    }

    public String kind() {
        return kind;
    }
}
