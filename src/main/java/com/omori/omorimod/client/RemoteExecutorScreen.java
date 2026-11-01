package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.ExecutorActionPayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.tvgirl.EntranceFlag;
import com.omori.omorimod.tvgirl.ExecutorData;
import com.omori.omorimod.tvgirl.RemoteExecutor;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * TV GIRL'S REMOTE EXECUTOR's menu of hacks (used from the hand once she has talked it through: tvgirl/RemoteExecutor), as
 * a hacked client's: her name and its build up in the corner (ON AIR blinking), a panel for each kind of hack (dragged
 * by its title), each hack a row turned on with a click, its settings under it (right click, or its arrow). Hers: her
 * pink and purple, the world dimmed under scan lines and specks of static. For now one hack, in WORLD: WORLD ENTRANCE
 * MANIPULATOR, turned on, sets down a world entrance's flag (EntranceBuildMode); its settings, the flags set down (at most
 * ExecutorData.MAX_FLAGS: renamed, taken away).
 */
public class RemoteExecutorScreen extends Screen {

    /** Unifont, as a hacked client's text. */
    static final Style MONO = Style.EMPTY.withFont(ResourceLocation.withDefaultNamespace("uniform"));
    static final int PINK = 0xFFFF6EC7, PINK_DARK = 0xFFB23C8E, LILAC = 0xFFD9B8FF, TEXT = 0xFFF6ECFF, GREY = 0xFF9A86B0, RED = 0xFFFF4D6D,
            PANEL = 0xEE1B0B28, ROW = 0xCC2A1240, ROW_HOVER = 0xE03E1A5E, FLAG_ROW = 0xB0200E30, HEADER = 0xFFE0489F;
    private static final String KEY = "executor." + OmoriMod.MOD_ID + ".";
    private static final int PANEL_W = 204, HEADER_H = 15, ROW_H = 17, FLAG_H = 24, FOOTER_H = 14;
    /** Where its panel is (kept between openings); whether its hack's settings show. */
    private static int panelX = 28, panelY = 52;
    private static boolean expanded = true;

    private boolean dragging;
    private double dragX, dragY;
    /** The flag being renamed (-1: none), its name being typed. */
    private int renaming = -1;
    @Nullable
    private EditBox nameBox;
    /** When it last refused to set another flag down (all of them set down already). */
    private long full = Long.MIN_VALUE / 2;
    private final long opened = Util.getMillis();

    public RemoteExecutorScreen() {
        super(Component.translatable("item." + OmoriMod.MOD_ID + ".tv_girls_remote_executor"));
    }

    /** Opened (from the hand): her television's blip. */
    static void open() {
        Minecraft.getInstance().setScreen(new RemoteExecutorScreen());
        play(ModSounds.HEADSPACE_TV_BLIP, 1.15F);
    }

    private static void play(Holder<SoundEvent> sound, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch));
    }

    private static MutableComponent mono(Component text) {
        return text.copy().withStyle(MONO);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private ExecutorData data() {
        return minecraft == null || minecraft.player == null ? ExecutorData.EMPTY : RemoteExecutor.data(minecraft.player);
    }

    // ---------------------------------------------------------------- where things are

    private int hackY() {
        return panelY + HEADER_H;
    }

    private int flagY(int i) {
        return hackY() + ROW_H + i * FLAG_H;
    }

    private int footerY() {
        return hackY() + ROW_H + (expanded ? Math.max(1, data().flags().size()) * FLAG_H : 0);
    }

    private static boolean in(double mx, double my, int x0, int y0, int x1, int y1) {
        return mx >= x0 && mx < x1 && my >= y0 && my < y1;
    }

    /** A flag's buttons: rename (0), take away (1): their left x. */
    private int button(int which) {
        return panelX + PANEL_W - (which == 0 ? 30 : 15);
    }

    /** For tests: where WORLD ENTRANCE MANIPULATOR's row is (its middle). */
    public static int[] hackForTests() {
        return new int[]{panelX + PANEL_W / 2, panelY + HEADER_H + ROW_H / 2};
    }

    /** For tests: where flag {@code i}'s button is (its middle): rename (0), take away (1). */
    public static int[] flagButtonForTests(int i, int which) {
        return new int[]{panelX + PANEL_W - (which == 0 ? 30 : 15) + 6, panelY + HEADER_H + ROW_H + i * FLAG_H + 8};
    }

    // ---------------------------------------------------------------- drawn

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // The world dimmed, purple, under scan lines and specks of static.
        graphics.fill(0, 0, width, height, 0x9A12061E);
        for (int y = 0; y < height; y += 3) {
            graphics.fill(0, y, width, y + 1, 0x16000000);
        }
        Random r = new Random(Util.getMillis() / 90);
        for (int i = 0; i < 70; i++) {
            int x = r.nextInt(Math.max(1, width)), y = r.nextInt(Math.max(1, height));
            graphics.fill(x, y, x + 1, y + 1, switch (r.nextInt(3)) {
                case 0 -> 0x50FF6EC7;
                case 1 -> 0x402BF6FF;
                default -> 0x40FFFFFF;
            });
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        drawWatermark(graphics);
        drawPanel(graphics, mouseX, mouseY);
        if (nameBox != null) {
            nameBox.render(graphics, mouseX, mouseY, partialTick);
        }
        Component hint = mono(Component.translatable(KEY + "hint"));
        graphics.drawString(font, hint, width / 2 - font.width(hint) / 2, height - 14, GREY, false);
        // Its hack's tip, a flag's buttons' (rename, take away), pointed at.
        if (renaming < 0 && in(mouseX, mouseY, panelX, hackY(), panelX + PANEL_W, hackY() + ROW_H)) {
            graphics.renderTooltip(font, font.split(mono(Component.translatable(KEY + "manipulator.tip")), 220), mouseX, mouseY);
        }
        if (renaming < 0 && expanded) {
            for (int i = 0; i < data().flags().size(); i++) {
                for (int which = 0; which < 2; which++) {
                    int bx = button(which), y = flagY(i);
                    if (in(mouseX, mouseY, bx, y + 2, bx + 12, y + 14)) {
                        graphics.renderTooltip(font, mono(Component.translatable(KEY + (which == 0 ? "rename" : "delete"))), mouseX, mouseY);
                    }
                }
            }
        }
    }

    /** Up in the corner: her remote, TV GIRL, its build; ON AIR, blinking. */
    private void drawWatermark(GuiGraphics graphics) {
        ResourceLocation texture = ImportantItemRenderer.texture(com.omori.omorimod.pocket.PocketItem.REMOTE_EXECUTOR);
        int frames = ImportantItemRenderer.frames(texture);
        RenderSystem.enableBlend();
        graphics.blit(texture, 8, 6, 24, 24, 0, ImportantItemRenderer.frame(texture) * 32, 32, 32, 32, 32 * frames);
        graphics.pose().pushPose();
        graphics.pose().translate(36, 8, 0);
        graphics.pose().scale(2, 2, 1);
        graphics.drawString(font, mono(Component.literal("TV GIRL")), 0, 0, PINK, true);
        graphics.pose().popPose();
        Component build = mono(Component.translatable(KEY + "build"));
        graphics.drawString(font, build, 36 + 2 * font.width(mono(Component.literal("TV GIRL"))) + 6, 15, LILAC, true);
        boolean lit = (Util.getMillis() - opened) / 600 % 2 == 0;
        graphics.drawString(font, mono(Component.literal("● ")).append(mono(Component.translatable(KEY + "on_air"))), 36, 28,
                lit ? RED : 0xFF7A2236, false);
    }

    private void drawPanel(GuiGraphics graphics, int mouseX, int mouseY) {
        ExecutorData data = data();
        List<EntranceFlag> flags = data.flags();
        int x0 = panelX, x1 = panelX + PANEL_W, bottom = footerY() + FOOTER_H;
        // Its frame: dark, a pink edge, a shadow.
        graphics.fill(x0 + 3, panelY + 3, x1 + 3, bottom + 3, 0x66000000);
        graphics.fill(x0, panelY, x1, bottom, PANEL);
        graphics.renderOutline(x0 - 1, panelY - 1, PANEL_W + 2, bottom - panelY + 2, PINK_DARK);
        // Its title: WORLD.
        graphics.fill(x0, panelY, x1, panelY + HEADER_H, HEADER);
        graphics.drawString(font, mono(Component.translatable(KEY + "panel.world")), x0 + 6, panelY + 4, 0xFFFFFFFF, true);
        graphics.drawString(font, mono(Component.literal("≡")), x1 - 12, panelY + 4, 0xFFFFE6F5, false);
        // Its hack.
        int y = hackY();
        boolean hover = renaming < 0 && in(mouseX, mouseY, x0, y, x1, y + ROW_H);
        graphics.fill(x0, y, x1, y + ROW_H, hover ? ROW_HOVER : ROW);
        graphics.fill(x0, y, x0 + 2, y + ROW_H, EntranceBuildMode.active() ? PINK : PINK_DARK);
        graphics.drawString(font, mono(Component.translatable(KEY + "manipulator")), x0 + 7, y + 5, TEXT, false);
        graphics.drawString(font, mono(Component.literal(expanded ? "▾" : "▸")), x1 - 11, y + 5, hover ? PINK : LILAC, false);
        if (expanded) {
            if (flags.isEmpty()) {
                graphics.fill(x0, flagY(0), x1, flagY(0) + FLAG_H, FLAG_ROW);
                graphics.drawString(font, mono(Component.translatable(KEY + "no_flags")), x0 + 10, flagY(0) + 8, GREY, false);
            }
            for (int i = 0; i < flags.size(); i++) {
                drawFlag(graphics, i, flags.get(i), mouseX, mouseY);
            }
        }
        // How many: n/3 (red a moment when refused another).
        int fy = footerY();
        boolean refused = Util.getMillis() - full < 1500;
        Component count = mono(Component.translatable(KEY + "flags", flags.size(), ExecutorData.MAX_FLAGS));
        graphics.drawString(font, count, x0 + 6, fy + 3, refused ? RED : LILAC, false);
        if (refused) {
            Component why = mono(Component.translatable(KEY + "full"));
            graphics.drawString(font, why, x1 - 6 - font.width(why), fy + 3, RED, false);
        }
    }

    /** A flag set down: its name, where it stands, its buttons (rename, take away). */
    private void drawFlag(GuiGraphics graphics, int i, EntranceFlag flag, int mouseX, int mouseY) {
        int x0 = panelX, x1 = panelX + PANEL_W, y = flagY(i);
        graphics.fill(x0, y, x1, y + FLAG_H, FLAG_ROW);
        graphics.fill(x0 + 10, y + 5, x0 + 14, y + 9, 0xFFE3242B);
        if (renaming != i) {
            graphics.drawString(font, mono(Component.literal(flag.name())), x0 + 18, y + 3, TEXT, false);
        }
        BlockPosText where = new BlockPosText(flag);
        graphics.drawString(font, mono(Component.literal(where.text())), x0 + 18, y + 13, GREY, false);
        for (int which = 0; which < 2; which++) {
            int bx = button(which);
            boolean over = renaming < 0 && in(mouseX, mouseY, bx, y + 2, bx + 12, y + 14);
            graphics.fill(bx, y + 2, bx + 12, y + 14, over ? (which == 1 ? 0xFF7A1F3A : 0xFF4A2370) : 0x80000000);
            graphics.drawString(font, mono(Component.literal(which == 0 ? "✎" : "✕")), bx + 3, y + 4, which == 1 ? RED : LILAC, false);
        }
    }

    /** Where a flag stands, as said: its world, its block. */
    private record BlockPosText(EntranceFlag flag) {
        String text() {
            return dimension(flag.dimension()).getString() + "  " + flag.pos().getX() + " " + flag.pos().getY() + " " + flag.pos().getZ();
        }
    }

    /** A world's name as shown: the Overworld, the Nether, the End by their names; others, their own (upper case). */
    static Component dimension(ResourceKey<Level> dimension) {
        if (dimension.equals(Level.OVERWORLD)) {
            return Component.translatable(KEY + "dimension.overworld");
        } else if (dimension.equals(Level.NETHER)) {
            return Component.translatable(KEY + "dimension.nether");
        } else if (dimension.equals(Level.END)) {
            return Component.translatable(KEY + "dimension.end");
        }
        return Component.literal(dimension.location().getPath().replace('_', ' ').toUpperCase(Locale.ROOT));
    }

    // ---------------------------------------------------------------- used

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (nameBox != null) {
            if (nameBox.mouseClicked(mx, my, button)) {
                return true;
            }
            commitRename();
            return true;
        }
        int x0 = panelX, x1 = panelX + PANEL_W, y = hackY();
        if (button == 0 && in(mx, my, x0, panelY, x1, panelY + HEADER_H)) {
            dragging = true;
            dragX = mx - panelX;
            dragY = my - panelY;
            return true;
        }
        if (in(mx, my, x0, y, x1, y + ROW_H)) {
            if (button == 1 || mx >= x1 - 14) {
                expanded = !expanded;
                play(ModSounds.MENU_CURSOR, 1);
            } else if (button == 0) {
                turnOn();
            }
            return true;
        }
        if (expanded && button == 0) {
            List<EntranceFlag> flags = data().flags();
            for (int i = 0; i < flags.size(); i++) {
                int fy = flagY(i);
                if (in(mx, my, button(1), fy + 2, button(1) + 12, fy + 14)) {
                    PacketDistributor.sendToServer(new ExecutorActionPayload(ExecutorActionPayload.Action.DELETE_FLAG, i, "", net.minecraft.core.BlockPos.ZERO));
                    play(ModSounds.MENU_CANCEL, 1);
                    return true;
                }
                if (in(mx, my, button(0), fy + 2, button(0) + 12, fy + 14) || in(mx, my, x0 + 14, fy, button(0) - 2, fy + 12)) {
                    startRename(i, flags.get(i));
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging) {
            panelX = (int) Math.max(0, Math.min(width - PANEL_W, mx - dragX));
            panelY = (int) Math.max(0, Math.min(height - HEADER_H, my - dragY));
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = false;
        return super.mouseReleased(mx, my, button);
    }

    /** WORLD ENTRANCE MANIPULATOR turned on: off to set a flag down (unless they all are already). */
    public void turnOn() {
        if (data().flags().size() >= ExecutorData.MAX_FLAGS) {
            full = Util.getMillis();
            play(ModSounds.MENU_BUZZER, 1);
            return;
        }
        play(ModSounds.MENU_SELECT, 1);
        onClose();
        EntranceBuildMode.start();
    }

    private void startRename(int i, EntranceFlag flag) {
        renaming = i;
        nameBox = new EditBox(font, panelX + 17, flagY(i) + 1, button(0) - panelX - 21, 11, Component.translatable(KEY + "rename"));
        nameBox.setMaxLength(EntranceFlag.NAME_MAX);
        nameBox.setValue(flag.name());
        nameBox.setFocused(true);
        nameBox.setTextColor(PINK);
        play(ModSounds.MENU_SELECT, 1);
    }

    private void commitRename() {
        if (nameBox != null && renaming >= 0) {
            String name = EntranceFlag.clean(nameBox.getValue());
            if (!name.isEmpty()) {
                PacketDistributor.sendToServer(new ExecutorActionPayload(ExecutorActionPayload.Action.RENAME_FLAG, renaming, name, net.minecraft.core.BlockPos.ZERO));
            }
        }
        renaming = -1;
        nameBox = null;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (nameBox != null) {
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                commitRename();
                play(ModSounds.MENU_SELECT, 1);
                return true;
            }
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                renaming = -1;
                nameBox = null;
                return true;
            }
            return nameBox.keyPressed(key, scan, modifiers) || true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean charTyped(char c, int modifiers) {
        if (nameBox != null) {
            return nameBox.charTyped(c, modifiers);
        }
        return super.charTyped(c, modifiers);
    }
}
