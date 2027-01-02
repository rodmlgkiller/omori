package com.omori.omorimod.client;

import com.omori.omorimod.foe.book.Difficulty;
import com.omori.omorimod.foe.book.FoeBook;
import com.omori.omorimod.foe.book.FoePlace;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.FoeSettings;
import com.omori.omorimod.foe.book.FoeSheet;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringUtil;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * OMORI's enemies and bosses, each of them as hard as one wants (Mods, OMORI, Config: ConfigScreens opens it for
 * omori-foes.toml; or the OPTIONS of OMORI's own menu): all there are, by where they are met, each with its picture and the
 * levels it is of, and over them how hard all of them are at once. Beside them the one pointed at: its figures and how a
 * fight with it goes, as it comes and as it is set. ENTER (or a click) opens one's own settings (FoeScreen). What is typed is
 * looked for in their names and places. Nothing of it is used until it is applied; what is not is there the next time.
 */
public class FoesScreen extends FoeRowsScreen {

    private static final int SEARCH_Y = TOP, SEARCH_H = 30, LONGEST = 24;
    private static final int[] BUTTONS_X = {10, 182, 338, 510}, BUTTONS_W = {166, 150, 166, 120};

    private String looked = "";
    private boolean ready;

    public FoesScreen(Screen parent) {
        super(Component.translatable(KEY + "title"), parent);
        rows();
    }

    @Override
    int rowsY() {
        return SEARCH_Y + SEARCH_H + 11;
    }

    @Override
    int seen() {
        return 12;
    }

    // ---------------------------------------------------------------- the rows

    /** Those that have what is typed, each word of it; all of them, and what is for all of them at once, with nothing typed. */
    private void rows() {
        Row was = row();
        rows = new ArrayList<>();
        if (looked.isBlank()) {
            rows.add(new Row("difficulty", Component.translatable(KEY + "difficulty"))
                    .value(() -> {
                        Difficulty now = Difficulty.of(chosen());
                        return now == null ? Component.translatable(KEY + "difficulty.own") : now.title();
                    })
                    .about(() -> {
                        Difficulty now = Difficulty.of(chosen());
                        return now == null ? Component.translatable(KEY + "difficulty.own.about") : now.about();
                    })
                    .change(step -> {
                        Difficulty now = Difficulty.of(chosen());
                        int at = now == null ? Difficulty.AS_IT_COMES.ordinal() : Math.clamp(now.ordinal() + step, 0, Difficulty.values().length - 1);
                        choose(Difficulty.values()[at].on(chosen()));
                    })
                    .comes(() -> Difficulty.of(chosen()) != Difficulty.AS_IT_COMES, () -> choose(Difficulty.AS_IT_COMES.on(chosen()))));
            for (boolean bosses : new boolean[]{true, false}) {
                String group = FoeSettings.group(bosses);
                rows.add(new Row(bosses ? "bosses" : "enemies", Component.translatable(KEY + (bosses ? "all.bosses" : "all.enemies")))
                        .value(() -> chosen().any(group) ? many(chosen().many(group)) : Component.literal(">"))
                        .about(() -> Component.translatable(KEY + (bosses ? "all.bosses.about" : "all.enemies.about")))
                        .use(() -> minecraft.setScreen(new FoeScreen(this, bosses)))
                        .comes(() -> chosen().any(group), () -> choose(chosen().without(group))));
            }
        }
        String[] words = GearPickScreen.plain(looked).strip().split("\\s+");
        Map<FoePlace, List<FoeSheet>> places = new TreeMap<>();
        for (FoeSheet sheet : FoeBook.all()) {
            String all = GearPickScreen.plain(sheet.title().getString() + " " + sheet.id + " " + sheet.homes().stream().map(home -> home.place().title().getString()).collect(Collectors.joining(" ")));
            if (looked.isBlank() || Arrays.stream(words).allMatch(all::contains)) {
                places.computeIfAbsent(sheet.home(), place -> new ArrayList<>()).add(sheet);
            }
        }
        places.forEach((place, sheets) -> {
            rows.add(Row.header(place.title()));
            for (FoeSheet sheet : sheets) {
                String own = FoeSettings.of(sheet);
                rows.add(new Row(sheet.id, sheet.title()).of(sheet).picture(sheet.picture())
                        .value(() -> {
                            int[] levels = new FoeRules(chosen().about(sheet), sheet).levels(place);
                            return Component.literal(levels[0] == levels[1] ? String.valueOf(levels[0]) : levels[0] + "-" + levels[1]);
                        })
                        .about(sheet::about)
                        .use(() -> minecraft.setScreen(new FoeScreen(this, sheet)))
                        .comes(() -> chosen().any(own), () -> choose(chosen().without(own))));
            }
        });
        // (The one there was, if it is among them; else the first.)
        selected = 0;
        for (int i = rows.size() - 1; i >= 0; i--) {
            if (!rows.get(i).header && (was == null || rows.get(i).id.equals(was.id) || rows.stream().noneMatch(row -> row.id.equals(was.id)))) {
                selected = i;
            }
        }
        scroll(0);
        show(selected);
    }

    /** How hard they are now, in a word (the O menu's). */
    static Component used() {
        if (!mine()) {
            return Component.translatable(KEY + "used.server");
        }
        Difficulty now = Difficulty.of(FoeRules.settings());
        return now == null || FoeRules.settings().any("foes") ? Component.translatable(KEY + "used.own") : now.title();
    }

    private static Component many(int many) {
        return Component.translatable(KEY + (many == 1 ? "set.one" : "set.many"), many);
    }

    @Nullable
    private FoeSheet pointed() {
        Row row = selected >= 0 && selected < rows.size() ? rows.get(selected) : null;
        return row != null && row.of instanceof FoeSheet sheet ? sheet : null;
    }

    /** The one before that, or after it, as they are listed (for its own screen, which goes from one to another). */
    FoeSheet beside(FoeSheet sheet, int by) {
        List<FoeSheet> all = rows.stream().filter(row -> row.of instanceof FoeSheet).map(row -> (FoeSheet) row.of).toList();
        int at = all.indexOf(sheet);
        FoeSheet other = at < 0 ? sheet : all.get(Math.floorMod(at + by, all.size()));
        pointAt(other.id);
        return other;
    }

    // ---------------------------------------------------------------- what can be done

    @Override
    int[] buttonsX() {
        return BUTTONS_X;
    }

    @Override
    int[] buttonsW() {
        return BUTTONS_W;
    }

    @Override
    Component button(int at) {
        return Component.translatable(KEY + List.of("button.choose", "button.apply", "button.comes", "button.back").get(at));
    }

    @Override
    Component aboutButton(int at) {
        return Component.translatable(KEY + List.of("button.choose.about", "button.apply.about", "button.comes.about", "button.back.about").get(at));
    }

    @Override
    boolean can(int at) {
        return at != 1 || mine();
    }

    @Override
    void press(int at) {
        switch (at) {
            case 0 -> {
                button = -1;
                use();
            }
            case 1 -> apply();
            case 2 -> {
                choose(FoeSettings.AS_IT_COMES);
                done = Component.translatable(KEY + (waiting() ? "done.comes" : "done.nothing"));
                play(ModSounds.MENU_SELECT);
            }
            default -> onClose();
        }
    }

    // ---------------------------------------------------------------- drawn

    @Override
    void list(GuiGraphics graphics) {
        OmoriMenuScreen.box(graphics, LIST_X, SEARCH_Y, LIST_W, SEARCH_H);
        // (What is typed, and where the next letter goes.)
        boolean blinks = net.minecraft.Util.getMillis() / 400 % 2 == 0;
        if (looked.isEmpty()) {
            fitted(graphics, Component.translatable(KEY + "search"), LIST_X + 22, SEARCH_Y + 10, LIST_W - 36, GREY);
        } else {
            fitted(graphics, GearWords.capitals(looked), LIST_X + 14, SEARCH_Y + 10, LIST_W - 30, YELLOW);
        }
        if (blinks) {
            int at = LIST_X + 14 + (looked.isEmpty() ? 0 : Math.min(LIST_W - 30, width(GearWords.capitals(looked), TEXT)) + 2);
            graphics.fill(at, SEARCH_Y + 8, at + 2, SEARCH_Y + 22, YELLOW);
        }
        super.list(graphics);
        if (rows.isEmpty()) {
            text(graphics, Component.translatable(KEY + "none"), LIST_X + 38, rowsY() + 5, GREY, TEXT);
        }
    }

    @Override
    void panel(GuiGraphics graphics) {
        FoeSheet sheet = pointed();
        Row row = selected >= 0 && selected < rows.size() ? rows.get(selected) : null;
        if (sheet != null) {
            FoeCard.draw(this, graphics, sheet, sheet.home(), chosen(), null);
        } else if (row != null) {
            FoeCard.many(this, graphics, FoeScreen.some(!row.id.equals("enemies")), chosen(), false);
        }
    }

    // ---------------------------------------------------------------- used

    /** (The key it was opened with is a letter too: what comes of it is not typed.) */
    @Override
    public void tick() {
        ready = true;
    }

    private void look(String what) {
        looked = what;
        done = null;
        button = -1;
        rows();
    }

    @Override
    public boolean charTyped(char letter, int modifiers) {
        if (ready && looked.length() < LONGEST && StringUtil.isAllowedChatCharacter(letter) && !(letter == ' ' && looked.isEmpty())) {
            look(looked + letter);
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key == GLFW.GLFW_KEY_BACKSPACE && !looked.isEmpty()) {
            look((modifiers & GLFW.GLFW_MOD_CONTROL) != 0 ? "" : looked.substring(0, looked.length() - 1));
            return true;
        }
        if (key == GLFW.GLFW_KEY_DELETE) {
            asItComes();
            return true;
        }
        return key(key) || super.keyPressed(key, scanCode, modifiers);
    }

    /** For tests: what is typed there. */
    public void lookFor(String what) {
        look(what);
    }
}
