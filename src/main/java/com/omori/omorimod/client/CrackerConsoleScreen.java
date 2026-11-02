package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.ExecutorActionPayload;
import com.omori.omorimod.network.StructureListPayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.tvgirl.StructureCracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

import static com.omori.omorimod.client.RemoteExecutorScreen.mono;

/**
 * STRUCTURE CRACKER's console (from TV GIRL'S REMOTE EXECUTOR's menu of hacks): the game's own command line, in her colours,
 * "/locate structure " typed already; what is typed after it, a structure's id or a tag of them, completed as the game's
 * chat completes it (the server's own: StructureListPayload): its suggestions over the line (up / down go through them,
 * Tab puts one in, again the next), the rest of the one lit shown after what is typed. Enter: run (one there is: the
 * server cracks it, tvgirl/StructureCracker; none: the game's own error, in red); Esc: back to her menu. Every key heard.
 */
public class CrackerConsoleScreen extends Screen {

    public static final String PREFIX = "/locate structure ";
    private static final String KEY = "executor." + OmoriMod.MOD_ID + ".";
    private static final int SHOWN = 10, LINE = 12;
    private static final Random RANDOM = new Random();
    /** What there is to look for (the server's), once it has said. */
    private static List<String> ids = List.of(), tags = List.of();
    private static boolean listed;

    private final Screen back;
    private EditBox input;
    private List<String> suggestions = List.of();
    private int selected, first;
    /** What Tab put in last (Tab again: the next one), or null. */
    @Nullable
    private String completed;
    @Nullable
    private Component error;

    public CrackerConsoleScreen(Screen back) {
        super(Component.translatable(KEY + "cracker"));
        this.back = back;
    }

    /** The server said what there is to look for. */
    static void list(StructureListPayload payload) {
        ids = payload.ids();
        tags = payload.tags();
        listed = true;
        if (Minecraft.getInstance().screen instanceof CrackerConsoleScreen console) {
            console.suggest();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int prefixWidth() {
        return font.width(PREFIX);
    }

    @Override
    protected void init() {
        String typed = input == null ? "" : input.getValue();
        input = new EditBox(font, 4 + prefixWidth(), height - 12, width - 8 - prefixWidth(), 12, Component.translatable(KEY + "cracker"));
        input.setBordered(false);
        input.setMaxLength(200);
        input.setTextColor(0xFFFFFFFF);
        input.setValue(typed);
        input.setResponder(text -> {
            error = null;
            if (!text.equals(completed)) {
                completed = null;
                suggest();
            }
        });
        addWidget(input);
        setInitialFocus(input);
        // (Asked each time: another server, other structures. Meanwhile, what it said last.)
        PacketDistributor.sendToServer(ExecutorActionPayload.of(ExecutorActionPayload.Action.STRUCTURES));
        suggest();
    }

    /** Logged out: what there is to look for, forgotten. */
    static void forget() {
        ids = List.of();
        tags = List.of();
        listed = false;
    }

    /** What is typed, as the game reads an id (no namespace: minecraft's). */
    private static String full(String typed) {
        String body = typed.startsWith("#") ? typed.substring(1) : typed;
        return (typed.startsWith("#") ? "#" : "") + (body.contains(":") ? body : "minecraft:" + body);
    }

    /** The ids and tags that what is typed could be (as the game's chat suggests them: the whole or after the ':'). */
    private void suggest() {
        String typed = input.getValue().toLowerCase(Locale.ROOT);
        String body = typed.startsWith("#") ? typed.substring(1) : typed;
        List<String> found = new ArrayList<>();
        for (List<String> list : typed.startsWith("#") ? List.of(tags) : typed.isEmpty() ? List.of(ids, tags) : List.of(ids)) {
            for (String candidate : list) {
                String id = candidate.startsWith("#") ? candidate.substring(1) : candidate;
                if (id.startsWith(body) || id.substring(id.indexOf(':') + 1).startsWith(body)) {
                    found.add(candidate);
                }
            }
        }
        suggestions = found;
        selected = 0;
        first = 0;
        ghost();
    }

    /** The rest of the lit suggestion after what is typed, grey (when it goes on from it). */
    private void ghost() {
        String typed = input.getValue();
        String lit = selected < suggestions.size() ? suggestions.get(selected) : null;
        input.setSuggestion(lit != null && lit.startsWith(typed) && !lit.equals(typed) && completed == null ? lit.substring(typed.length()) : null);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // (The world, a little dimmed; her scan lines over it.)
        graphics.fill(0, 0, width, height, 0x40100418);
        for (int y = 0; y < height; y += 3) {
            graphics.fill(0, y, width, y + 1, 0x12000000);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int barTop = height - 14;
        // Over the line: her console's tag, and what it costs.
        Component tag = mono(Component.literal("TV GIRL // ")).append(mono(Component.translatable(KEY + "cracker")));
        int tagW = font.width(tag) + 10;
        graphics.fill(2, barTop - 13, 2 + tagW, barTop - 1, RemoteExecutorScreen.HEADER);
        graphics.drawString(font, tag, 7, barTop - 11, 0xFFFFFFFF, false);
        Component cost = mono(Component.translatable(KEY + "cracker.warning", StructureCracker.JUICE, StructureCracker.TICKS / 20));
        graphics.fill(width - 10 - font.width(cost), barTop - 13, width - 2, barTop - 1, 0xCC1B0B28);
        graphics.drawString(font, cost, width - 6 - font.width(cost), barTop - 11, RemoteExecutorScreen.RED, false);
        // The line itself (the game's chat line, hers).
        graphics.fill(2, barTop, width - 2, height - 2, 0xE01B0B28);
        graphics.fill(2, barTop, width - 2, barTop + 1, RemoteExecutorScreen.PINK_DARK);
        graphics.drawString(font, PREFIX, 4, height - 12, RemoteExecutorScreen.PINK, false);
        input.render(graphics, mouseX, mouseY, partialTick);
        if (error != null) {
            // The game's own error, red, where its suggestions would be.
            int w = font.width(error) + 4;
            graphics.fill(4 + prefixWidth() - 2, barTop - 28, 4 + prefixWidth() + w, barTop - 16, 0xE0000000);
            graphics.drawString(font, error, 4 + prefixWidth(), barTop - 26, 0xFFFF5555, false);
            return;
        }
        if (!listed) {
            graphics.drawString(font, mono(Component.literal("...")), 4 + prefixWidth(), barTop - 26, RemoteExecutorScreen.GREY, false);
            return;
        }
        drawSuggestions(graphics);
    }

    /** Its suggestions over the line, the lit one pink (at most SHOWN at a time; dots where there are more). */
    private void drawSuggestions(GuiGraphics graphics) {
        if (suggestions.isEmpty()) {
            return;
        }
        int shown = Math.min(SHOWN, suggestions.size()), x = 4 + prefixWidth() - 1, w = 0;
        for (int i = first; i < first + shown; i++) {
            w = Math.max(w, font.width(suggestions.get(i)));
        }
        int bottom = height - 14 - 16, top = bottom - shown * LINE;
        graphics.fill(x - 1, top - 1, x + w + 3, bottom, 0xE0120718);
        for (int row = 0; row < shown; row++) {
            int i = first + row, y = top + row * LINE;
            boolean lit = i == selected;
            if (lit) {
                graphics.fill(x - 1, y, x + w + 3, y + LINE, 0xC0631F73);
            }
            graphics.drawString(font, suggestions.get(i), x + 1, y + 2, lit ? RemoteExecutorScreen.PINK : RemoteExecutorScreen.LILAC, false);
        }
        if (first > 0) {
            dots(graphics, x, top - 2);
        }
        if (first + shown < suggestions.size()) {
            dots(graphics, x, bottom);
        }
    }

    private static void dots(GuiGraphics graphics, int x, int y) {
        for (int i = 0; i < 5; i++) {
            graphics.fill(x + 1 + i * 3, y, x + 2 + i * 3, y + 1, RemoteExecutorScreen.LILAC);
        }
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        switch (key) {
            case GLFW.GLFW_KEY_ESCAPE -> {
                RemoteExecutorScreen.play(ModSounds.MENU_CANCEL, 1);
                minecraft.setScreen(back);
                return true;
            }
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> {
                run();
                return true;
            }
            case GLFW.GLFW_KEY_TAB -> {
                complete((modifiers & GLFW.GLFW_MOD_SHIFT) != 0 ? -1 : 1);
                return true;
            }
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_DOWN -> {
                if (!suggestions.isEmpty()) {
                    // (Up goes up the list, as it is drawn.)
                    select(selected + (key == GLFW.GLFW_KEY_UP ? -1 : 1));
                    key(false);
                }
                return true;
            }
            default -> {
            }
        }
        boolean used = input.keyPressed(key, scan, modifiers);
        if (used && (key == GLFW.GLFW_KEY_BACKSPACE || key == GLFW.GLFW_KEY_DELETE)) {
            key(false);
        }
        return used || input.canConsumeInput() || super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean charTyped(char c, int modifiers) {
        if (input.charTyped(c, modifiers)) {
            key(c == ' ');
            return true;
        }
        return super.charTyped(c, modifiers);
    }

    private void select(int i) {
        selected = Math.floorMod(i, suggestions.size());
        first = Math.max(Math.min(first, selected), selected - SHOWN + 1);
        ghost();
    }

    /** Tab: the lit suggestion put in; Tab again, the next one in its place. */
    private void complete(int step) {
        if (suggestions.isEmpty()) {
            return;
        }
        if (completed != null && completed.equals(input.getValue())) {
            select(selected + step);
        }
        completed = suggestions.get(selected);
        input.setValue(completed);
        input.moveCursorToEnd(false);
        ghost();
        key(false);
    }

    /** Enter: run, if there is such a structure (or tag of them); else the game's own error. */
    private void run() {
        String typed = input.getValue().strip().toLowerCase(Locale.ROOT);
        if (typed.isEmpty()) {
            refuse(Component.translatable(KEY + "cracker.type"));
            return;
        }
        if (listed && !(typed.startsWith("#") ? tags : ids).contains(full(typed))) {
            refuse(Component.translatable("commands.locate.structure.invalid", typed));
            return;
        }
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.STONE_BUTTON_CLICK_ON, 1.3F, 0.5F));
        PacketDistributor.sendToServer(ExecutorActionPayload.of(ExecutorActionPayload.Action.CRACK, -1, full(typed)));
        minecraft.setScreen(null);
    }

    private void refuse(Component why) {
        error = why;
        RemoteExecutorScreen.play(ModSounds.MENU_BUZZER, 1);
    }

    /** A key pressed (the space bar's lower), as on her own keyboard. */
    private static void key(boolean space) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(space ? SoundEvents.BAMBOO_WOOD_BUTTON_CLICK_ON
                : SoundEvents.WOODEN_BUTTON_CLICK_ON, space ? 1.1F : 1.55F + RANDOM.nextFloat() * 0.45F, 0.35F + RANDOM.nextFloat() * 0.15F));
    }

    // ---------------------------------------------------------------- for tests

    public List<String> suggestionsForTests() {
        return suggestions;
    }

    public String typedForTests() {
        return input.getValue();
    }

    @Nullable
    public Component errorForTests() {
        return error;
    }

    public static boolean listedForTests() {
        return listed;
    }
}
