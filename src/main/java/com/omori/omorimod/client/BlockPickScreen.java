package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.ExecutorActionPayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.tvgirl.BlockScanner;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import static com.omori.omorimod.client.RemoteExecutorScreen.mono;

/**
 * BLOCK SCANNER's little menu (from TV GIRL'S REMOTE EXECUTOR's menu of hacks): which block to look for. Any block there
 * is (air aside): a search bar (by name or id: "diamond ore", "deepslate_"), the blocks found under it (their items, their
 * names; the wheel scrolls them, up / down go through them), clicked or Enter: BLOCK SCANNER on for it (her menu closed);
 * Esc: back to her menu.
 */
public class BlockPickScreen extends Screen {

    private static final String KEY = "executor." + OmoriMod.MOD_ID + ".";
    private static final int W = 230, H = 206, ROW = 14, LIST_TOP = 38, LIST_BOTTOM = 18;
    /** Every block there is but air, by name (made once). */
    @Nullable
    private static List<Block> all;
    /** The block chosen last (her menu shows it while BLOCK SCANNER is off). */
    @Nullable
    private static Block last;

    private final Screen back;
    private EditBox search;
    private List<Block> shown = List.of();
    private int scroll, selected;

    public BlockPickScreen(Screen back) {
        super(Component.translatable(KEY + "scanner"));
        this.back = back;
    }

    @Nullable
    static Block last() {
        return last;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int x0() {
        return (width - W) / 2;
    }

    private int y0() {
        return (height - H) / 2;
    }

    private int rows() {
        return (H - LIST_TOP - LIST_BOTTOM) / ROW;
    }

    @Override
    protected void init() {
        if (all == null) {
            all = BuiltInRegistries.BLOCK.stream().filter(block -> !block.defaultBlockState().isAir())
                    .sorted(Comparator.comparing(block -> block.getName().getString().toLowerCase(Locale.ROOT))).toList();
        }
        String typed = search == null ? "" : search.getValue();
        search = new EditBox(font, x0() + 10, y0() + 22, W - 20, 10, Component.translatable(KEY + "scanner.search"));
        search.setBordered(false);
        search.setMaxLength(64);
        search.setTextColor(RemoteExecutorScreen.TEXT);
        search.setHint(mono(Component.translatable(KEY + "scanner.search")).withColor(RemoteExecutorScreen.GREY));
        search.setValue(typed);
        search.setResponder(text -> filter());
        addWidget(search);
        setInitialFocus(search);
        filter();
    }

    /** The blocks whose names or ids have what is typed (those starting with it first). */
    private void filter() {
        String typed = search.getValue().strip().toLowerCase(Locale.ROOT), asId = typed.replace(' ', '_');
        List<Block> starting = new ArrayList<>(), having = new ArrayList<>();
        for (Block block : all) {
            String name = block.getName().getString().toLowerCase(Locale.ROOT);
            String id = BuiltInRegistries.BLOCK.getKey(block).toString();
            if (name.startsWith(typed) || BuiltInRegistries.BLOCK.getKey(block).getPath().startsWith(asId)) {
                starting.add(block);
            } else if (name.contains(typed) || id.contains(asId)) {
                having.add(block);
            }
        }
        starting.addAll(having);
        shown = starting;
        scroll = 0;
        selected = 0;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        RemoteExecutorScreen.backdrop(graphics, width, height);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int x0 = x0(), y0 = y0(), x1 = x0 + W, y1 = y0 + H;
        graphics.fill(x0 + 3, y0 + 3, x1 + 3, y1 + 3, 0x66000000);
        graphics.fill(x0, y0, x1, y1, RemoteExecutorScreen.PANEL);
        graphics.renderOutline(x0 - 1, y0 - 1, W + 2, H + 2, RemoteExecutorScreen.PINK_DARK);
        graphics.fill(x0, y0, x1, y0 + 15, RemoteExecutorScreen.HEADER);
        graphics.drawString(font, mono(Component.translatable(KEY + "scanner")), x0 + 6, y0 + 4, 0xFFFFFFFF, true);
        Component pick = mono(Component.translatable(KEY + "scanner.pick"));
        graphics.drawString(font, pick, x1 - 6 - font.width(pick), y0 + 4, 0xFFFFE6F5, false);
        // Its search bar.
        graphics.fill(x0 + 6, y0 + 19, x1 - 6, y0 + 33, 0xFF120718);
        graphics.renderOutline(x0 + 6, y0 + 19, W - 12, 14, search.isFocused() ? RemoteExecutorScreen.PINK : RemoteExecutorScreen.PINK_DARK);
        search.render(graphics, mouseX, mouseY, partialTick);
        // The blocks found (the one Enter chooses lit; the one pointed at, lighter).
        int rows = rows(), top = y0 + LIST_TOP, pointed = -1;
        for (int row = 0; row < rows && scroll + row < shown.size(); row++) {
            int i = scroll + row, y = top + row * ROW;
            Block block = shown.get(i);
            boolean hover = in(mouseX, mouseY, x0 + 4, y, x1 - 4, y + ROW);
            if (hover) {
                pointed = i;
            }
            graphics.fill(x0 + 4, y, x1 - 4, y + ROW, i == selected ? RemoteExecutorScreen.ROW_ON : hover ? RemoteExecutorScreen.ROW_HOVER
                    : row % 2 == 0 ? 0x40000000 : 0x20000000);
            if (i == selected) {
                graphics.fill(x0 + 4, y, x0 + 6, y + ROW, RemoteExecutorScreen.PINK);
            }
            RemoteExecutorScreen.drawIcon(graphics, block, x0 + 9, y + 1);
            graphics.drawString(font, mono(block.getName()), x0 + 26, y + 3, i == selected ? 0xFFFFFFFF : RemoteExecutorScreen.TEXT, false);
        }
        if (shown.isEmpty()) {
            graphics.drawString(font, mono(Component.translatable(KEY + "scanner.nothing")), x0 + 10, top + 4, RemoteExecutorScreen.GREY, false);
        }
        if (shown.size() > rows) {
            int height = rows * ROW, barH = Math.max(8, height * rows / shown.size());
            int barY = top + (height - barH) * scroll / Math.max(1, shown.size() - rows);
            graphics.fill(x1 - 4, top, x1 - 2, top + height, 0x60000000);
            graphics.fill(x1 - 4, barY, x1 - 2, barY + barH, RemoteExecutorScreen.PINK_DARK);
        }
        // Its foot: the id of the block pointed at (or lit), how many there are; what it costs.
        int footOf = pointed >= 0 ? pointed : selected;
        Component foot = footOf < shown.size()
                ? Component.literal(BuiltInRegistries.BLOCK.getKey(shown.get(footOf)).toString())
                : Component.translatable(KEY + "scanner.count", shown.size());
        graphics.drawString(font, mono(foot), x0 + 6, y1 - 12, RemoteExecutorScreen.LILAC, false);
        Component cost = mono(Component.translatable(KEY + "scanner.cost", (int) BlockScanner.RANGE, BlockScanner.JUICE_EVERY / 20));
        graphics.drawString(font, cost, x1 - 6 - font.width(cost), y1 - 12, RemoteExecutorScreen.GREY, false);
    }

    private static boolean in(double mx, double my, int x0, int y0, int x1, int y1) {
        return mx >= x0 && mx < x1 && my >= y0 && my < y1;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int x0 = x0(), top = y0() + LIST_TOP;
        for (int row = 0; row < rows() && scroll + row < shown.size(); row++) {
            int y = top + row * ROW;
            if (button == 0 && in(mx, my, x0 + 4, y, x0 + W - 4, y + ROW)) {
                choose(shown.get(scroll + row));
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        scroll = Math.max(0, Math.min(Math.max(0, shown.size() - rows()), scroll - (int) Math.signum(scrollY) * 2));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            RemoteExecutorScreen.play(ModSounds.MENU_CANCEL, 1);
            minecraft.setScreen(back);
            return true;
        }
        if ((key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) && selected < shown.size()) {
            choose(shown.get(selected));
            return true;
        }
        if ((key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_UP) && !shown.isEmpty()) {
            selected = Math.floorMod(selected + (key == GLFW.GLFW_KEY_DOWN ? 1 : -1), shown.size());
            scroll = Math.max(Math.min(scroll, selected), selected - rows() + 1);
            RemoteExecutorScreen.play(ModSounds.MENU_CURSOR, 1);
            return true;
        }
        return search.keyPressed(key, scan, modifiers) || search.canConsumeInput() || super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean charTyped(char c, int modifiers) {
        return search.charTyped(c, modifiers) || super.charTyped(c, modifiers);
    }

    /** That block: BLOCK SCANNER on for it. */
    private void choose(Block block) {
        last = block;
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        PacketDistributor.sendToServer(ExecutorActionPayload.of(ExecutorActionPayload.Action.SCAN, -1, id.toString()));
        RemoteExecutorScreen.play(ModSounds.MENU_SELECT, 1);
        minecraft.setScreen(null);
    }

    /** For tests: the blocks shown now (the first is chosen by Enter). */
    public List<Block> shownForTests() {
        return shown;
    }
}
