package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.balance.Gear;
import com.omori.omorimod.balance.Loadout;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.function.Consumer;

/**
 * What the player an OMORI is made as strong as comes to, number by number (from BalanceScreen): what its weapon and its
 * armor say, and what is counted, which is that or what is written here by hand. For what no thing says of itself: a gun, a
 * staff, what a mod's sword or its whole armor does by its own means. Left and right change the one pointed at by steps, or
 * it is typed; DELETE has it back as the things say. Below, what else they give, that does not count in such a fight.
 */
public class GearNumbersScreen extends CanvasScreen {

    private static final String KEY = "balance." + OmoriMod.MOD_ID + ".numbers.";
    private static final Gear.Stat[] STATS = Gear.Stat.values();
    /** How much of each one step is. */
    private static final double[] STEPS = {0.5, 0.5, 0.1, 1, 1, 1, 1};
    private static final int LIST_Y = 47, LIST_H = 206, ROWS_Y = LIST_Y + 32, ROW = 24, OTHERS_Y = 258, OTHERS_H = 91, ABOUT_Y = 354, ABOUT_H = 62,
            BUTTONS_Y = 421, BUTTONS_H = 48, LEFT = 48, SAID_X = 410, USED_X = 530;
    private static final int[] BUTTONS_X = {10, 412}, BUTTONS_W = {396, 218};
    private static final int LONGEST = 9;

    private final Loadout before;
    private final Consumer<Loadout> chosen;
    private final Gear says;
    private final String others;
    private Loadout loadout;
    private int selected;
    /** The number being typed ("": none). */
    private String typing = "";

    GearNumbersScreen(Screen parent, Loadout loadout, Consumer<Loadout> chosen) {
        super(Component.translatable(KEY + "title"), parent);
        this.before = loadout;
        this.loadout = loadout;
        this.chosen = chosen;
        says = loadout.says();
        others = GearWords.others(loadout);
    }

    // ---------------------------------------------------------------- what is counted

    private boolean row() {
        return selected < STATS.length;
    }

    private void set(double value) {
        Gear.Stat stat = STATS[selected];
        // (What the things say is not written by hand.)
        loadout = Math.abs(stat.within(value) - says.get(stat)) < 0.0005 ? loadout.asSaid(stat) : loadout.with(stat, value);
    }

    private void step(int by) {
        if (!typed()) {
            return;
        }
        double step = STEPS[selected], now = loadout.gear().get(STATS[selected]);
        // (To the next whole step.)
        set((by > 0 ? Math.floor(now / step + 1e-6) + by : Math.ceil(now / step - 1e-6) + by) * step);
        play(ModSounds.MENU_CURSOR);
    }

    /** What was being typed taken, if it is a number; whether nothing is left half done. */
    private boolean typed() {
        if (typing.isEmpty()) {
            return true;
        }
        try {
            set(Double.parseDouble(typing.replace(',', '.')));
            typing = "";
            return true;
        } catch (NumberFormatException e) {
            play(ModSounds.MENU_BUZZER);
            typing = "";
            return false;
        }
    }

    private void point(int at) {
        int to = Math.floorMod(at, STATS.length + BUTTONS_X.length);
        if (to != selected) {
            if (row()) typed();
            selected = to;
            play(ModSounds.MENU_CURSOR);
        }
    }

    private void press() {
        if (row()) {
            boolean some = !typing.isEmpty();
            if (typed()) play(some ? ModSounds.MENU_SELECT : ModSounds.MENU_BUZZER);
        } else if (selected == STATS.length) {
            loadout = loadout.with(java.util.Map.of());
            play(ModSounds.MENU_SELECT);
        } else {
            onClose();
        }
    }

    private void asSaid() {
        if (row()) {
            typing = "";
            loadout = loadout.asSaid(STATS[selected]);
            play(ModSounds.MENU_CANCEL);
        }
    }

    @Override
    public void onClose() {
        if (row()) typed();
        if (!loadout.equals(before)) {
            chosen.accept(loadout);
        }
        super.onClose();
    }

    // ---------------------------------------------------------------- drawn

    @Override
    protected void draw(GuiGraphics graphics) {
        OmoriMenuScreen.box(graphics, 10, 8, 620, 34);
        text(graphics, title, 24, 19, WHITE, 1.5F);
        OmoriMenuScreen.box(graphics, 10, LIST_Y, 620, LIST_H);
        centred(graphics, Component.translatable(KEY + "says"), SAID_X, LIST_Y + 13, GREY, 1.1F);
        centred(graphics, Component.translatable(KEY + "counts"), USED_X, LIST_Y + 13, YELLOW, 1.1F);
        Gear gear = loadout.gear();
        for (int i = 0; i < STATS.length; i++) {
            Gear.Stat stat = STATS[i];
            int y = ROWS_Y + i * ROW;
            boolean byHand = loadout.byHand().containsKey(stat), being = i == selected && !typing.isEmpty();
            fitted(graphics, Component.translatable(KEY + stat.id), LEFT, y + 4, SAID_X - 40 - LEFT, WHITE);
            centred(graphics, GearWords.number(says.get(stat)), SAID_X, y + 4, GREY);
            centred(graphics, being ? Component.literal(typing + (net.minecraft.Util.getMillis() / 400 % 2 == 0 ? "_" : " ")) : GearWords.number(gear.get(stat)), USED_X, y + 4,
                    byHand || being ? YELLOW : WHITE);
            if (i == selected) {
                OmoriMenuScreen.hand(graphics, LEFT - 32, y + 3, true);
                text(graphics, Component.literal("<"), USED_X - 46, y + 4, WHITE, TEXT);
                text(graphics, Component.literal(">"), USED_X + 40, y + 4, WHITE, TEXT);
            }
        }
        OmoriMenuScreen.box(graphics, 10, OTHERS_Y, 620, OTHERS_H);
        if (!others.isEmpty()) {
            wrapped(graphics, Component.translatable(KEY + "others", others), 24, OTHERS_Y + 10, 594, WHITE, 1.1F, 2);
        }
        wrapped(graphics, Component.translatable(KEY + "unsaid"), 24, OTHERS_Y + (others.isEmpty() ? 12 : 42), 594, GREY, 1.1F, others.isEmpty() ? 4 : 3);
        OmoriMenuScreen.box(graphics, 10, ABOUT_Y, 620, ABOUT_H);
        wrapped(graphics, Component.translatable(KEY + (row() ? STATS[selected].id : "button." + (selected - STATS.length)) + ".about"), 24, ABOUT_Y + 10, 594, WHITE, 1.2F, 3);
        for (int i = 0; i < BUTTONS_X.length; i++) {
            button(graphics, Component.translatable(KEY + "button." + i), BUTTONS_X[i], BUTTONS_Y, BUTTONS_W[i], BUTTONS_H, WHITE, selected == STATS.length + i);
        }
    }

    // ---------------------------------------------------------------- used

    @Override
    public boolean charTyped(char letter, int modifiers) {
        if (row() && typing.length() < LONGEST && (letter >= '0' && letter <= '9' || (letter == '.' || letter == ',') && !typing.contains(".") && !typing.contains(","))) {
            typing += letter;
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        switch (key) {
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> point(selected - 1);
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> point(selected + 1);
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> sideways(-1);
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> sideways(1);
            case GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> press();
            case GLFW.GLFW_KEY_DELETE -> asSaid();
            case GLFW.GLFW_KEY_BACKSPACE -> {
                if (!typing.isEmpty()) typing = typing.substring(0, typing.length() - 1);
            }
            case GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_ESCAPE -> onClose();
            default -> {
                return super.keyPressed(key, scanCode, modifiers);
            }
        }
        return true;
    }

    private void sideways(int by) {
        if (row()) {
            step(by);
        } else {
            point(STATS.length + Math.floorMod(selected - STATS.length + by, BUTTONS_X.length));
        }
    }

    private static int at(double x, double y) {
        int row = Mth.floor((y - ROWS_Y + 2) / ROW);
        if (x >= 12 && x < 628 && row >= 0 && row < STATS.length) {
            return row;
        }
        for (int i = 0; i < BUTTONS_X.length; i++) {
            if (y >= BUTTONS_Y && y < BUTTONS_Y + BUTTONS_H && x >= BUTTONS_X[i] && x < BUTTONS_X[i] + BUTTONS_W[i]) return STATS.length + i;
        }
        return -1;
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        int at = at(canvasX(mouseX), canvasY(mouseY));
        // (Not while a number is being typed: the mouse may be anywhere.)
        if (at >= 0 && typing.isEmpty()) {
            point(at);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int pressed) {
        double x = canvasX(mouseX);
        int at = at(x, canvasY(mouseY));
        if (at < 0) {
            return super.mouseClicked(mouseX, mouseY, pressed);
        }
        point(at);
        if (!row()) {
            press();
        } else if (pressed == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            asSaid();
        } else if (Math.abs(x - (USED_X - 43)) < 9 || Math.abs(x - (USED_X + 43)) < 9) {
            step(x < USED_X ? -1 : 1);
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int at = at(canvasX(mouseX), canvasY(mouseY));
        if (at >= 0 && at < STATS.length && scrollY != 0) {
            point(at);
            step(scrollY > 0 ? 1 : -1);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    // ---------------------------------------------------------------- for tests

    public Loadout loadout() {
        return loadout;
    }

    public void pointAt(Gear.Stat stat) {
        selected = List.of(STATS).indexOf(stat);
    }

    /** That number's place, on the screen ({@code side}: -1 its "<", 1 its ">", 0 its name). */
    public double[] rowForTests(Gear.Stat stat, int side) {
        return place(side == 0 ? LEFT + 20 : USED_X + 43 * side, ROWS_Y + (List.of(STATS).indexOf(stat) + 0.4) * ROW);
    }
}
