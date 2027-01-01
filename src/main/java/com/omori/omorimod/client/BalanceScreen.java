package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.balance.Balance;
import com.omori.omorimod.balance.BalanceConfig;
import com.omori.omorimod.balance.BalanceRules;
import com.omori.omorimod.balance.Loadout;
import com.omori.omorimod.item.KnifeKind;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.stats.OmoriStats;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/**
 * How strong an OMORI is, chosen in the game (Mods, OMORI, Config: ConfigScreens opens it for omori-balance.toml; or the
 * OPTIONS of OMORI's own menu: OmoriMenuScreen): on the
 * left the player it is made as strong as, its weapon, its armor and their enchantments, and what is counted as the two
 * fight; on the right what the tables there are now come to beside what is recommended for that, each time anything is
 * changed; below, what the thing pointed at is, and what can be done: have the recommended ones written, have OMORI's
 * own back, take what the player wears.
 * In the style of OMORI's menu: up and down with the arrows (or W, S), left and right (A, D) change, Z presses, X leaves.
 * Leaving changes nothing of what is used. (With no world open they are written as one opens; on a server of someone
 * else's only whoever runs it can: /omoribalance.)
 */
public class BalanceScreen extends Screen {

    private static final String KEY = "balance." + OmoriMod.MOD_ID + ".";
    private static final int W = 640, H = 480, WHITE = 0xFFFFFFFF, GREY = 0xFF8C8C8C, YELLOW = 0xFFFFE65C;
    /** The list's window, its rows; the report's; what is told of it; the buttons. */
    private static final int LIST_X = 10, TOP = 47, LIST_W = 300, ROW = 22, PANELS_H = 302, REPORT_X = 316, REPORT_W = 314,
            ABOUT_Y = 354, ABOUT_H = 62, BUTTONS_Y = 421, BUTTONS_H = 48;
    private static final int[] BUTTONS_X = {10, 222, 400, 544}, BUTTONS_W = {206, 172, 138, 86};
    private static final int LABEL_X = LIST_X + 38, VALUE_X = LIST_X + LIST_W - 26;
    private static final float TEXT = 1.25F;
    /** From one line of a longer text to the next. */
    private static final int LEADING = 12;
    /** What an enchantment goes up to here (a command's: as far as it is). */
    private static final int ENCHANTMENT = 10;
    /** The levels told of, each with one of the knives in their order. */
    private static final int[] LEVELS = {1, 10, 25, 40, 50};

    /** A row of the list: its name, what it has now, how it is changed (by so many steps), the thing it is if it is one. */
    private record Row(String name, Supplier<Component> value, IntConsumer change, @Nullable Supplier<Item> item) {
    }

    /** What is told on the right: the tables there are, those recommended, how many of 100 fights each wins, how many such players each is worth. */
    private record Report(Balance.Tables now, Balance.Reckoned recommended, double wins, double worth, double recommendedWorth) {
    }

    private final Screen parent;
    private final List<Row> rows = new ArrayList<>();
    private final List<Loadout.Armor> armors = Loadout.armors();
    private final List<Item> weapons = Loadout.weapons();
    private final List<List<Item>> pieces = List.of(Loadout.pieces(0), Loadout.pieces(1), Loadout.pieces(2), Loadout.pieces(3));
    private Loadout loadout = BalanceConfig.loadout();
    private BalanceConfig.Counted counted = BalanceConfig.counted();
    private int selected;
    private float scale = 1, originX, originY;
    /** The report shown, and the one being reckoned (its number: an older one is not wanted any more). */
    @Nullable
    private Report report;
    private int asked;
    /** What was just done, told in place of what the thing pointed at is. */
    @Nullable
    private Component done;

    public BalanceScreen(Screen parent) {
        super(Component.translatable(KEY + "title"));
        this.parent = parent;
        rows.add(new Row("armor", this::armor, step -> {
            int now = armors.stream().map(Loadout.Armor::pieces).toList().indexOf(loadout.armor());
            loadout = loadout.withArmor(armors.get(Math.floorMod(now + step + (now < 0 && step < 0 ? 1 : 0), armors.size())).pieces());
        }, null));
        rows.add(new Row("weapon", () -> name(loadout.weapon(), "weapon"), step -> loadout = loadout.withWeapon(next(weapons, loadout.weapon(), step)), () -> loadout.weapon()));
        rows.add(new Row("sharpness", () -> level(loadout.sharpness()), step -> loadout = loadout.withSharpness(
                Math.clamp(loadout.sharpness() + step, 0, Math.max(ENCHANTMENT, loadout.sharpness()))), null));
        String[] names = {"helmet", "chestplate", "leggings", "boots"};
        for (int i = 0; i < names.length; i++) {
            int piece = i;
            rows.add(new Row(names[i], () -> name(loadout.armor().get(piece), names[piece]),
                    step -> loadout = loadout.withPiece(piece, next(pieces.get(piece), loadout.armor().get(piece), step)), () -> loadout.armor().get(piece)));
        }
        rows.add(new Row("protection", this::protection, step -> {
            int most = loadout.protection().stream().mapToInt(level -> level).max().orElse(0);
            loadout = loadout.withProtection(Math.clamp(most + step, 0, Math.max(ENCHANTMENT, most)));
        }, null));
        rows.add(new Row("power", () -> Component.literal(counted.power() + "%"), step -> counted = new BalanceConfig.Counted(power(step),
                counted.skills(), counted.regeneration(), counted.plotArmor(), counted.criticals()), null));
        rows.add(new Row("skills", () -> yes(counted.skills()), step -> counted = new BalanceConfig.Counted(counted.power(),
                !counted.skills(), counted.regeneration(), counted.plotArmor(), counted.criticals()), null));
        rows.add(new Row("regeneration", () -> yes(counted.regeneration()), step -> counted = new BalanceConfig.Counted(counted.power(),
                counted.skills(), !counted.regeneration(), counted.plotArmor(), counted.criticals()), null));
        rows.add(new Row("plot_armor", () -> yes(counted.plotArmor()), step -> counted = new BalanceConfig.Counted(counted.power(),
                counted.skills(), counted.regeneration(), !counted.plotArmor(), counted.criticals()), null));
        rows.add(new Row("criticals", () -> yes(counted.criticals()), step -> counted = new BalanceConfig.Counted(counted.power(),
                counted.skills(), counted.regeneration(), counted.plotArmor(), !counted.criticals()), null));
        reckon();
    }

    // ---------------------------------------------------------------- what there is to choose

    private static Item next(List<Item> items, Item now, int step) {
        return items.get(Math.floorMod(Math.max(0, items.indexOf(now)) + step, items.size()));
    }

    /** By tens up to 200 %, by fifties past it. */
    private int power(int step) {
        int now = counted.power();
        int by = now + step > 200 ? 50 : 10;
        return Math.clamp(Math.round(now / (float) by + step) * (long) by, BalanceConfig.LEAST_POWER, BalanceConfig.MOST_POWER);
    }

    private static Component yes(boolean yes) {
        return Component.translatable(KEY + (yes ? "yes" : "no"));
    }

    private static Component level(int level) {
        return level <= 0 ? yes(false) : Component.literal(String.valueOf(level));
    }

    private static Component name(Item item, String none) {
        return item == Items.AIR ? Component.translatable(KEY + "none." + none) : OmoriWindows.caps(item.getDescription());
    }

    private Component armor() {
        return armors.stream().filter(armor -> armor.pieces().equals(loadout.armor())).findFirst().map(armor -> (Component) Component.translatableWithFallback(
                        KEY + "armor." + armor.material().toString().replace(':', '.'), armor.material().getPath().replace('_', ' ').toUpperCase(Locale.ROOT)))
                .orElseGet(() -> Component.translatable(KEY + "armor.mixed"));
    }

    private Component protection() {
        List<Integer> levels = loadout.protection();
        return levels.stream().distinct().count() == 1 ? level(levels.getFirst())
                : Component.literal(levels.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(" ")));
    }

    // ---------------------------------------------------------------- what it comes to

    /** What is asked now reckoned, out of the way; told once it is (unless something else is asked by then). */
    private void reckon() {
        int number = ++asked;
        Balance.Asked question = counted.with(loadout);
        OmoriStats row = OmoriStats.forLevel(Balance.LEVEL);
        Balance.Tables now = BalanceRules.now();
        CompletableFuture.supplyAsync(() -> {
            Balance.Reckoned recommended = BalanceRules.recommended(question);
            return new Report(now, recommended, Balance.wins(now, row, question), Balance.worth(now, row, question),
                    Balance.worth(recommended.tables(), row, question));
        }, Util.backgroundExecutor()).thenAcceptAsync(known -> {
            if (number == asked) report = known;
        }, Minecraft.getInstance());
    }

    /** Whether the tables can be written from here: not those of a server of someone else's. */
    private static boolean mine() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null || mc.hasSingleplayerServer();
    }

    /** Which OMORI there is now: "default" (as it comes), "loadout" (as strong as that player), "hand" (other numbers, written by hand); "later": as a world opens. */
    public static String used() {
        return mine() && Minecraft.getInstance().level == null ? BalanceConfig.use() == BalanceConfig.Use.LOADOUT ? "later" : "default"
                : BalanceRules.written() ? "loadout" : com.omori.omorimod.stats.OmoriStatsConfig.changed() ? "hand" : "default";
    }

    private void press(int button) {
        switch (button) {
            case 0, 1 -> {
                if (!mine()) {
                    done = Component.translatable(KEY + "done.not_yours");
                    play(ModSounds.MENU_BUZZER);
                    return;
                }
                BalanceRules.apply(button == 0 ? BalanceConfig.Use.LOADOUT : BalanceConfig.Use.OMORI, loadout, counted);
                boolean open = Minecraft.getInstance().hasSingleplayerServer();
                done = Component.translatable(KEY + "done." + (button == 0 ? "applied" : "default") + (open ? "" : ".later"));
                play(ModSounds.MENU_SELECT);
                // (Written by the world's own hand, a moment from now.)
                if (open) {
                    Minecraft.getInstance().getSingleplayerServer().submit(() -> {
                    }).thenRunAsync(this::reckon, Minecraft.getInstance());
                }
            }
            case 2 -> {
                Player player = Minecraft.getInstance().player;
                Loadout worn = player == null ? null : Loadout.worn(player);
                if (worn == null || worn.bare()) {
                    done = Component.translatable(KEY + "done.nothing_worn");
                    play(ModSounds.MENU_BUZZER);
                    return;
                }
                loadout = worn;
                done = Component.translatable(KEY + "done.worn");
                play(ModSounds.MENU_SELECT);
                reckon();
            }
            default -> onClose();
        }
    }

    private void change(int step) {
        rows.get(selected).change.accept(step);
        done = null;
        play(ModSounds.MENU_CURSOR);
        reckon();
    }

    private void point(int at) {
        if (at != selected) {
            selected = at;
            done = null;
            play(ModSounds.MENU_CURSOR);
        }
    }

    // ---------------------------------------------------------------- drawn

    @Override
    protected void init() {
        double guiScale = minecraft.getWindow().getGuiScale();
        double fit = Math.min(width * guiScale / W, height * guiScale / H);
        double pixels = fit >= 1 ? Math.floor(fit) : fit;
        scale = (float) (pixels / guiScale);
        originX = (width - W * scale) / 2;
        originY = (height - H * scale) / 2;
    }

    /** Over the world as it is, as OMORI's menu; with no world, over the title's own view. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (minecraft.level == null) {
            renderPanorama(graphics, partialTick);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.pose().pushPose();
        graphics.pose().translate(originX, originY, 0);
        graphics.pose().scale(scale, scale, 1);
        OmoriMenuScreen.box(graphics, 10, 8, 620, 34);
        text(graphics, title, 24, 19, WHITE, 1.5F);
        Component used = Component.translatable(KEY + "used." + used());
        text(graphics, used, 618 - width(used, 1.1F), 21, GREY, 1.1F);
        list(graphics);
        report(graphics);
        OmoriMenuScreen.box(graphics, 10, ABOUT_Y, 620, ABOUT_H);
        Component about = done != null ? done : Component.translatable(KEY + (selected < rows.size() ? rows.get(selected).name : "button." + (selected - rows.size())) + ".about");
        wrapped(graphics, about, 24, ABOUT_Y + 10, 594, done != null ? YELLOW : WHITE, 1.2F);
        for (int i = 0; i < BUTTONS_X.length; i++) {
            OmoriMenuScreen.box(graphics, BUTTONS_X[i], BUTTONS_Y, BUTTONS_W[i], BUTTONS_H);
            boolean pointed = selected == rows.size() + i;
            Component name = Component.translatable(KEY + "button." + i);
            fitted(graphics, name, BUTTONS_X[i] + 37, BUTTONS_Y + 19, BUTTONS_W[i] - 46, i < 2 && !mine() ? GREY : WHITE);
            if (pointed) {
                OmoriMenuScreen.hand(graphics, BUTTONS_X[i] + 4, BUTTONS_Y + 17, true);
            }
        }
        graphics.pose().popPose();
    }

    private void list(GuiGraphics graphics) {
        OmoriMenuScreen.box(graphics, LIST_X, TOP, LIST_W, PANELS_H);
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            int y = TOP + 9 + i * ROW;
            Component value = row.value.get();
            if (row.item != null) {
                Item item = row.item.get();
                if (item != Items.AIR) {
                    graphics.renderItem(new ItemStack(item), LABEL_X, y);
                }
                fitted(graphics, value, LABEL_X + 22, y + 4, VALUE_X - LABEL_X - 26, item == Items.AIR ? GREY : WHITE);
            } else {
                text(graphics, Component.translatable(KEY + row.name), LABEL_X, y + 4, WHITE, TEXT);
                text(graphics, value, VALUE_X - 8 - width(value, TEXT), y + 4, YELLOW, TEXT);
            }
            if (i == selected) {
                OmoriMenuScreen.hand(graphics, LIST_X + 6, y + 3, true);
                text(graphics, Component.literal("<"), VALUE_X, y + 4, WHITE, TEXT);
                text(graphics, Component.literal(">"), VALUE_X + 11, y + 4, WHITE, TEXT);
            }
        }
    }

    private void report(GuiGraphics graphics) {
        OmoriMenuScreen.box(graphics, REPORT_X, TOP, REPORT_W, PANELS_H);
        int left = REPORT_X + 14, now = REPORT_X + 150, then = REPORT_X + 258, y = TOP + 12;
        centred(graphics, Component.translatable(KEY + (minecraft.level == null ? "report.comes" : "report.now")), now, y, WHITE);
        centred(graphics, Component.translatable(KEY + "report.recommended"), then, y, YELLOW);
        y += 17;
        for (int column = 0; column < 3; column++) {
            Component name = Component.translatable(KEY + "report." + List.of("heart", "defense", "hit").get(column));
            centred(graphics, name, now + (column - 1) * 34, y, GREY, 1);
            centred(graphics, name, then + (column - 1) * 34, y, GREY, 1);
        }
        text(graphics, Component.translatable(KEY + "report.level"), left, y, GREY, 1);
        y += 15;
        Report told = report;
        for (int i = 0; i < LEVELS.length; i++, y += 21) {
            KnifeKind knife = KnifeKind.values()[i];
            graphics.renderItem(new ItemStack(knife.item()), left, y);
            text(graphics, Component.literal(String.valueOf(LEVELS[i])), left + 24, y + 4, WHITE, TEXT);
            if (told != null) {
                numbers(graphics, told.now, LEVELS[i], knife, now, y + 4, WHITE);
                numbers(graphics, told.recommended.tables(), LEVELS[i], knife, then, y + 4, YELLOW);
            }
        }
        y += 8;
        graphics.fill(left, y, REPORT_X + REPORT_W - 14, y + 1, GREY);
        y += 9;
        if (told == null) {
            text(graphics, Component.translatable(KEY + "report.reckoning"), left, y, GREY, TEXT);
            return;
        }
        text(graphics, Component.translatable(KEY + "report.wins"), left, y, WHITE, 1.1F);
        y += 15;
        centred(graphics, Component.literal(Math.round(told.wins) + "%"), now, y, WHITE);
        centred(graphics, Component.literal(Math.round(told.recommended.wins()) + "%"), then, y, YELLOW);
        y += 20;
        text(graphics, Component.translatable(KEY + "report.worth"), left, y, WHITE, 1.1F);
        y += 15;
        centred(graphics, Component.literal(worth(told.worth)), now, y, WHITE);
        centred(graphics, Component.literal(worth(told.recommendedWorth)), then, y, YELLOW);
        y += 20;
        wrapped(graphics, Component.translatable(KEY + "report.lasts", Math.round(told.recommended.seconds())), left, y, 286, GREY, 1.05F);
    }

    private static String worth(double players) {
        return players >= 9.95 ? "x" + Math.round(players) : String.format(Locale.ROOT, "x%.1f", players);
    }

    private void numbers(GuiGraphics graphics, Balance.Tables tables, int level, KnifeKind knife, int middle, int y, int color) {
        centred(graphics, Component.literal(String.valueOf(tables.heart().get(level - 1))), middle - 34, y, color);
        centred(graphics, Component.literal(String.valueOf(tables.defense().get(level - 1))), middle, y, color);
        centred(graphics, Component.literal(String.format(Locale.ROOT, "%.1f", tables.hit(level, knife))), middle + 34, y, color);
    }

    private void text(GuiGraphics graphics, Component text, float x, float y, int color, float size) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(size, size, 1);
        graphics.drawString(font, OmoriMenuScreen.text(text.copy()), 0, 0, color, false);
        graphics.pose().popPose();
    }

    /** In as many lines as it needs for that room, with air between them (OMORI's letters are tall). */
    private void wrapped(GuiGraphics graphics, Component text, float x, float y, int room, int color, float size) {
        for (FormattedCharSequence line : font.split(OmoriMenuScreen.text(text.copy()), (int) (room / size))) {
            graphics.pose().pushPose();
            graphics.pose().translate(x, y, 0);
            graphics.pose().scale(size, size, 1);
            graphics.drawString(font, line, 0, 0, color, false);
            graphics.pose().popPose();
            y += LEADING * size;
        }
    }

    private void centred(GuiGraphics graphics, Component text, float x, float y, int color) {
        centred(graphics, text, x, y, color, TEXT);
    }

    private void centred(GuiGraphics graphics, Component text, float x, float y, int color, float size) {
        text(graphics, text, x - width(text, size) / 2F, y, color, size);
    }

    /** As big as the others, or as it fits. */
    private void fitted(GuiGraphics graphics, Component text, float x, float y, int room, int color) {
        float size = Math.min(TEXT, room / (float) Math.max(1, font.width(OmoriMenuScreen.text(text.copy()))));
        text(graphics, text, x, y + (TEXT - size) * 4, color, size);
    }

    private int width(Component text, float size) {
        return Math.round(font.width(OmoriMenuScreen.text(text.copy())) * size);
    }

    // ---------------------------------------------------------------- used

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        int all = rows.size() + BUTTONS_X.length;
        boolean button = selected >= rows.size();
        switch (key) {
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> point(button ? rows.size() - 1 : Math.floorMod(selected - 1, all));
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> point(button ? 0 : selected + 1);
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> sideways(button, -1);
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> sideways(button, 1);
            case GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_SPACE -> {
                if (button) {
                    press(selected - rows.size());
                } else {
                    change(1);
                }
            }
            case GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_ESCAPE -> onClose();
            default -> {
                return super.keyPressed(key, scanCode, modifiers);
            }
        }
        return true;
    }

    private void sideways(boolean button, int step) {
        if (button) {
            point(rows.size() + Math.floorMod(selected - rows.size() + step, BUTTONS_X.length));
        } else {
            change(step);
        }
    }

    /** What is at that place of the screen: a row's or a button's number; -1: nothing. */
    private int at(double mouseX, double mouseY) {
        double x = (mouseX - originX) / scale, y = (mouseY - originY) / scale;
        int row = (int) Math.floor((y - TOP - 7) / ROW);
        if (x >= LIST_X && x < LIST_X + LIST_W && row >= 0 && row < rows.size()) {
            return row;
        }
        for (int i = 0; i < BUTTONS_X.length; i++) {
            if (y >= BUTTONS_Y && y < BUTTONS_Y + BUTTONS_H && x >= BUTTONS_X[i] && x < BUTTONS_X[i] + BUTTONS_W[i]) {
                return rows.size() + i;
            }
        }
        return -1;
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        int at = at(mouseX, mouseY);
        if (at >= 0) {
            point(at);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int at = at(mouseX, mouseY);
        if (at < 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        point(at);
        if (at >= rows.size()) {
            press(at - rows.size());
        } else {
            // (On "<", or with the other button: back.)
            double x = (mouseX - originX) / scale;
            change(button == GLFW.GLFW_MOUSE_BUTTON_RIGHT || x >= VALUE_X - 3 && x < VALUE_X + 9 ? -1 : 1);
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int at = at(mouseX, mouseY);
        if (at >= 0 && at < rows.size() && scrollY != 0) {
            point(at);
            change(scrollY > 0 ? 1 : -1);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void onClose() {
        play(ModSounds.MENU_CANCEL);
        // (What was being chosen is kept for the next time, if that does not write anything: OMORI's own are the ones used.)
        if (BalanceConfig.use() == BalanceConfig.Use.OMORI && !(loadout.equals(BalanceConfig.loadout()) && counted.equals(BalanceConfig.counted()))) {
            BalanceConfig.choose(BalanceConfig.Use.OMORI, loadout, counted);
        }
        minecraft.setScreen(parent);
    }

    /** For tests: whether what is asked is told. */
    public boolean told() {
        return report != null && report.recommended.equals(BalanceRules.recommended(counted.with(loadout)));
    }

    /** For tests: what is recommended now. */
    @Nullable
    public Balance.Reckoned recommended() {
        return report == null ? null : report.recommended;
    }

    /** For tests: the loadout being chosen; points at a row by its name (or a button: "button.0"...). */
    public Loadout loadout() {
        return loadout;
    }

    public void pointAt(String name) {
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).name.equals(name)) selected = i;
        }
        if (name.startsWith("button.")) selected = rows.size() + Integer.parseInt(name.substring("button.".length()));
    }

    private static void play(Holder<SoundEvent> sound) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound.value(), 1));
    }
}
