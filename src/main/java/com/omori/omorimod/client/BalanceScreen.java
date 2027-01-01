package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.balance.Armory;
import com.omori.omorimod.balance.Balance;
import com.omori.omorimod.balance.BalanceConfig;
import com.omori.omorimod.balance.BalanceRules;
import com.omori.omorimod.balance.Gear;
import com.omori.omorimod.balance.Loadout;
import com.omori.omorimod.balance.Worn;
import com.omori.omorimod.item.KnifeKind;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.stats.OmoriStats;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/**
 * How strong an OMORI is, chosen in the game (Mods, OMORI, Config: ConfigScreens opens it for omori-balance.toml; or the
 * OPTIONS of OMORI's own menu: OmoriMenuScreen): on the
 * left the player it is made as strong as, its weapon, its armor and their enchantments, and what is counted as the two
 * fight; on the right what the tables there are now come to beside what is recommended for that, each time anything is
 * changed; below, what the thing pointed at is, and what can be done: have the recommended ones written, have OMORI's
 * own back, take what the player wears.
 * Its weapon and armor are of any mod: Z or a click on one of them opens the list of all there are (GearPickScreen); what
 * they come to is told, and can be written by hand where they do not say it themselves (GearNumbersScreen).
 * In the style of OMORI's menu: up and down with the arrows (or W, S), left and right (A, D) change, Z presses, X leaves.
 * Leaving changes nothing of what is used. (With no world open they are written as one opens; on a server of someone
 * else's only whoever runs it can: /omoribalance.)
 */
public class BalanceScreen extends CanvasScreen {

    private static final String KEY = "balance." + OmoriMod.MOD_ID + ".";
    /** The list's window, its rows; the report's; what is told of it; the buttons. */
    private static final int LIST_X = 10, TOP = 47, LIST_W = 300, ROW = 21, PANELS_H = 302, REPORT_X = 316, REPORT_W = 314,
            ABOUT_Y = 354, ABOUT_H = 62, BUTTONS_Y = 421, BUTTONS_H = 48;
    private static final int[] BUTTONS_X = {10, 222, 400, 544}, BUTTONS_W = {206, 172, 138, 86};
    private static final int LABEL_X = LIST_X + 38, VALUE_X = LIST_X + LIST_W - 26;
    /** What an enchantment goes up to here (a command's: as far as it is). */
    private static final int ENCHANTMENT = 10;
    /** The levels told of, each with one of the knives in their order. */
    private static final int[] LEVELS = {1, 10, 25, 40, 50};

    /** A row of the list: its name, what it has now, how it is changed (by so many steps), the thing it is if it is one, what it opens if it does. */
    private record Row(String name, Supplier<Component> value, @Nullable IntConsumer change, @Nullable Supplier<Item> item, @Nullable Runnable opens) {

        Row(String name, Supplier<Component> value, IntConsumer change) {
            this(name, value, change, null, null);
        }
    }

    /** What is told on the right: the tables there are, those recommended, how many of 100 fights each wins, how many such players each is worth. */
    private record Report(Balance.Tables now, Balance.Reckoned recommended, double wins, double worth, double recommendedWorth) {
    }

    private final List<Row> rows = new ArrayList<>();
    private final Armory armory = Armory.look();
    private Loadout loadout = BalanceConfig.loadout();
    private BalanceConfig.Counted counted = BalanceConfig.counted();
    /** What the loadout comes to. */
    private Gear gear = loadout.gear();
    private int selected;
    /** The report shown, and the one being reckoned (its number: an older one is not wanted any more). */
    @Nullable
    private Report report;
    private int asked;
    /** What was just done, told in place of what the thing pointed at is. */
    @Nullable
    private Component done;

    public BalanceScreen(Screen parent) {
        super(Component.translatable(KEY + "title"), parent);
        rows.add(gear("armor", this::armor, armory.armors(), () -> loadout.armor(), (gear, armor) -> gear.withArmor(armor.items()), null));
        rows.add(gear("weapon", () -> name(loadout.weapon(), "weapon"), armory.weapons(), () -> List.of(loadout.weapon()),
                (gear, weapon) -> gear.withWeapon(weapon.item()), () -> loadout.weapon()));
        rows.add(new Row("sharpness", () -> level(loadout.sharpness()), step -> loadout = loadout.withSharpness(
                Math.clamp(loadout.sharpness() + step, 0, Math.max(ENCHANTMENT, loadout.sharpness())))));
        String[] names = {"helmet", "chestplate", "leggings", "boots"};
        for (int i = 0; i < names.length; i++) {
            int piece = i;
            rows.add(gear(names[i], () -> name(loadout.armor().get(piece), names[piece]), armory.pieces().get(piece), () -> List.of(loadout.armor().get(piece)),
                    (gear, worn) -> gear.withPiece(piece, worn.item()), () -> loadout.armor().get(piece)));
        }
        rows.add(new Row("protection", this::protection, step -> {
            int most = loadout.protection().stream().mapToInt(level -> level).max().orElse(0);
            loadout = loadout.withProtection(Math.clamp(most + step, 0, Math.max(ENCHANTMENT, most)));
        }));
        rows.add(new Row("numbers", () -> Component.translatable(KEY + "numbers." + (loadout.byHand().isEmpty() ? "as_said" : "by_hand")), null, null,
                () -> minecraft.setScreen(new GearNumbersScreen(this, loadout, this::chosen))));
        rows.add(new Row("power", () -> Component.literal(counted.power() + "%"), step -> counted = new BalanceConfig.Counted(power(step),
                counted.skills(), counted.regeneration(), counted.plotArmor(), counted.criticals())));
        rows.add(new Row("skills", () -> yes(counted.skills()), step -> counted = new BalanceConfig.Counted(counted.power(),
                !counted.skills(), counted.regeneration(), counted.plotArmor(), counted.criticals())));
        rows.add(new Row("regeneration", () -> yes(counted.regeneration()), step -> counted = new BalanceConfig.Counted(counted.power(),
                counted.skills(), !counted.regeneration(), counted.plotArmor(), counted.criticals())));
        rows.add(new Row("plot_armor", () -> yes(counted.plotArmor()), step -> counted = new BalanceConfig.Counted(counted.power(),
                counted.skills(), counted.regeneration(), !counted.plotArmor(), counted.criticals())));
        rows.add(new Row("criticals", () -> yes(counted.criticals()), step -> counted = new BalanceConfig.Counted(counted.power(),
                counted.skills(), counted.regeneration(), counted.plotArmor(), !counted.criticals())));
        reckon();
    }

    // ---------------------------------------------------------------- what there is to choose

    /** A row of its weapon or its armor: one after another with left and right, or chosen among {@code all} there are. */
    private Row gear(String name, Supplier<Component> value, List<Armory.Choice> all, Supplier<List<Item>> now, BiFunction<Loadout, Armory.Choice, Loadout> with,
                     @Nullable Supplier<Item> item) {
        List<Armory.Choice> arms = Armory.arms(all);
        return new Row(name, value, step -> {
            int at = arms.stream().map(Armory.Choice::items).toList().indexOf(now.get());
            loadout = with.apply(loadout, arms.get(Math.floorMod(at + step + (at < 0 && step < 0 ? 1 : 0), arms.size())));
        }, item, () -> minecraft.setScreen(new GearPickScreen(this, name, all, now.get(), with, choice -> {
            // (A gun, a staff: what it does is to be written, there, and no Sharpness of the sword before it is on it.)
            boolean untold = name.equals("weapon") && choice.kind() == Armory.Kind.UNTOLD;
            if (!choice.items().equals(now.get())) {
                Loadout having = with.apply(loadout, choice);
                chosen(untold ? having.withSharpness(0) : having);
            }
            if (untold && !loadout.byHand().containsKey(Gear.Stat.DAMAGE)) {
                pointAt("numbers");
                done = Component.translatable(KEY + "done.untold");
            }
        })));
    }

    private void chosen(Loadout loadout) {
        this.loadout = loadout;
        done = null;
        reckon();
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
        return item == Items.AIR ? Component.translatable(KEY + "none." + none) : GearWords.capitals(GearWords.name(item));
    }

    private Component armor() {
        Armory.Choice armor = armory.armor(loadout.armor());
        return armor == null ? Component.translatable(KEY + "armor.mixed") : GearWords.armor(armor);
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
        gear = loadout.gear();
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
                Minecraft mc = Minecraft.getInstance();
                IntegratedServer server = mc.getSingleplayerServer();
                ServerPlayer there = server == null || mc.player == null ? null : server.getPlayerList().getPlayer(mc.player.getUUID());
                if (there == null) {
                    worn(mc.player == null ? null : Worn.of(mc.player));
                } else {
                    // (Its own world knows what its enchantments do.)
                    server.submit(() -> Worn.of(there)).thenAcceptAsync(this::worn, mc);
                }
            }
            default -> onClose();
        }
    }

    /** What the player wears taken, if it is anything. */
    private void worn(@Nullable Loadout worn) {
        if (worn == null || worn.bare()) {
            done = Component.translatable(KEY + "done.nothing_worn");
            play(ModSounds.MENU_BUZZER);
            return;
        }
        chosen(worn);
        done = Component.translatable(KEY + (worn.byHand().isEmpty() ? "done.worn" : "done.worn.by_hand"));
        play(ModSounds.MENU_SELECT);
    }

    private void change(int step) {
        Row row = rows.get(selected);
        if (row.change == null) {
            return;
        }
        row.change.accept(step);
        done = null;
        play(ModSounds.MENU_CURSOR);
        reckon();
    }

    /** Pressed: what it opens, or what comes next of it. */
    private void use() {
        Row row = rows.get(selected);
        if (row.opens == null) {
            change(1);
            return;
        }
        play(ModSounds.MENU_SELECT);
        row.opens.run();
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
    protected void draw(GuiGraphics graphics) {
        OmoriMenuScreen.box(graphics, 10, 8, 620, 34);
        text(graphics, title, 24, 19, WHITE, 1.5F);
        Component used = Component.translatable(KEY + "used." + used());
        text(graphics, used, 618 - width(used, 1.1F), 21, GREY, 1.1F);
        list(graphics);
        report(graphics);
        OmoriMenuScreen.box(graphics, 10, ABOUT_Y, 620, ABOUT_H);
        wrapped(graphics, done != null ? done : about(), 24, ABOUT_Y + 10, 594, done != null ? YELLOW : WHITE, 1.2F, 3);
        for (int i = 0; i < BUTTONS_X.length; i++) {
            button(graphics, Component.translatable(KEY + "button." + i), BUTTONS_X[i], BUTTONS_Y, BUTTONS_W[i], BUTTONS_H, i < 2 && !mine() ? GREY : WHITE, selected == rows.size() + i);
        }
    }

    /** What the thing pointed at is. */
    private Component about() {
        if (selected >= rows.size()) {
            return Component.translatable(KEY + "button." + (selected - rows.size()) + ".about");
        }
        // (What its weapon and its armor come to, all of it.)
        return Component.translatable(KEY + rows.get(selected).name + ".about", Loadout.number(gear.damage()), Loadout.number(gear.sharpness()), Loadout.number(gear.swings()),
                Loadout.number(gear.armor()), Loadout.number(gear.toughness()), Loadout.number(gear.protection()), Loadout.number(gear.health()));
    }

    private void list(GuiGraphics graphics) {
        OmoriMenuScreen.box(graphics, LIST_X, TOP, LIST_W, PANELS_H);
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            int y = TOP + 5 + i * ROW;
            Component value = row.value.get();
            if (row.item != null) {
                Item item = row.item.get();
                GearWords.picture(graphics, item, LABEL_X, y);
                fitted(graphics, value, LABEL_X + 22, y + 4, VALUE_X - LABEL_X - 26, item == Items.AIR ? GREY : WHITE);
            } else {
                Component name = Component.translatable(KEY + row.name);
                int left = LABEL_X + width(name, TEXT) + 10, wide = Math.min(width(value, TEXT), VALUE_X - 8 - left);
                text(graphics, name, LABEL_X, y + 4, WHITE, TEXT);
                fitted(graphics, value, VALUE_X - 8 - wide, y + 4, wide, YELLOW);
            }
            if (i == selected) {
                OmoriMenuScreen.hand(graphics, LIST_X + 6, y + 3, true);
                if (row.change != null) {
                    text(graphics, Component.literal("<"), VALUE_X, y + 4, WHITE, TEXT);
                    text(graphics, Component.literal(">"), VALUE_X + 11, y + 4, WHITE, TEXT);
                }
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
                    use();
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
        double x = canvasX(mouseX), y = canvasY(mouseY);
        int row = (int) Math.floor((y - TOP - 3) / ROW);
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
            return true;
        }
        // (On "<", or with the other button: back; on ">": on; anywhere else of it: pressed.)
        double x = canvasX(mouseX);
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT || rows.get(at).change != null && x >= VALUE_X - 3 && x < VALUE_X + 9) {
            change(-1);
        } else if (rows.get(at).change != null && x >= VALUE_X + 9) {
            change(1);
        } else {
            use();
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
        // (What was being chosen is kept for the next time, if that does not write anything: OMORI's own are the ones used.)
        if (BalanceConfig.use() == BalanceConfig.Use.OMORI && !(loadout.equals(BalanceConfig.loadout()) && counted.equals(BalanceConfig.counted()))) {
            BalanceConfig.choose(BalanceConfig.Use.OMORI, loadout, counted);
        }
        super.onClose();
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

    /** For tests: the middle of that row, on the screen; or its ">", its "<". */
    public double[] rowForTests(String name, int side) {
        int row = rows.stream().map(Row::name).toList().indexOf(name);
        return place(side == 0 ? LABEL_X + 72 : side < 0 ? VALUE_X + 3 : VALUE_X + 14, TOP + 3 + (row + 0.5) * ROW);
    }
}
