package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.ExecutorActionPayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.tvgirl.BlockScanner;
import com.omori.omorimod.tvgirl.CrackedStructure;
import com.omori.omorimod.tvgirl.EntranceFlag;
import com.omori.omorimod.tvgirl.EntranceFlags;
import com.omori.omorimod.tvgirl.ExecutorData;
import com.omori.omorimod.tvgirl.RemoteExecutor;
import com.omori.omorimod.tvgirl.StructureCracker;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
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
 * pink and purple, the world dimmed under scan lines and specks of static. Its hacks:
 * <ul>
 *     <li>WORLD: WORLD ENTRANCE MANIPULATOR, turned on, sets down a world entrance's flag (EntranceBuildMode); its
 *     settings, the flags set down (at most ExecutorData.MAX_FLAGS: renamed, taken away).</li>
 *     <li>SCAN: BLOCK SCANNER, turned on, asks which block (BlockPickScreen), then shows them all round OMORI through
 *     anything (BlockScannerClient); clicked again, off. Its settings: the block, what it costs.</li>
 *     <li>SCAN: STRUCTURE CRACKER opens her console (CrackerConsoleScreen: /locate structure); its settings, the
 *     structures cracked (at most ExecutorData.MAX_STRUCTURES, a few shown at a time: the wheel scrolls them; renamed,
 *     taken off the list).</li>
 *     <li>PASSIVE: the Firewall (tvgirl/Firewall) and, once TV GIRL has added it with OMORI's follow-ups
 *     (tvgirl/PassiveCleanup.has), PASSIVE CLEANUP: each clicked, on or off; they cost nothing.</li>
 * </ul>
 */
public class RemoteExecutorScreen extends Screen {

    /** Unifont, as a hacked client's text. */
    static final Style MONO = Style.EMPTY.withFont(ResourceLocation.withDefaultNamespace("uniform"));
    static final int PINK = 0xFFFF6EC7, PINK_DARK = 0xFFB23C8E, LILAC = 0xFFD9B8FF, TEXT = 0xFFF6ECFF, GREY = 0xFF9A86B0, RED = 0xFFFF4D6D,
            PANEL = 0xEE1B0B28, ROW = 0xCC2A1240, ROW_HOVER = 0xE03E1A5E, ROW_ON = 0xE0631F73, FLAG_ROW = 0xB0200E30, HEADER = 0xFFE0489F,
            DIM = 0xFF6F5C86;
    private static final String KEY = "executor." + OmoriMod.MOD_ID + ".";
    private static final int PANEL_W = 190, HEADER_H = 15, ROW_H = 17, FLAG_H = 24, FOOTER_H = 14, SCAN_H = 26, STRUCT_H = 31,
            STRUCTS_SHOWN = 4, PANEL_GAP = 8, HINT_H = 16;
    /** Where its panels are (kept between openings): WORLD, SCAN; whether each hack's settings show. */
    private static int panelX = 28, panelY = 46, scanX = 28 + PANEL_W + PANEL_GAP, scanY = 46;
    private static boolean expanded = true, scannerOpen = true, crackerOpen = true;
    /** Where its PASSIVE panel is (under WORLD at first); whether the Firewall's word shows, PASSIVE CLEANUP's. */
    private static int passX = 28, passY = 46 + HEADER_H + ROW_H + 3 * FLAG_H + FOOTER_H + PANEL_GAP;
    private static boolean firewallOpen = true, cleanupOpen = true;
    private static final int PASSIVE_H = 15;
    /** The first of the structures shown (the list scrolled). */
    private static int structureScroll;

    /** Which panel is being dragged (-1: none): WORLD 0, SCAN 1, PASSIVE 2. */
    private int dragging = -1;
    private double dragX, dragY;
    /** The flag or structure being renamed (-1: none), its name being typed. */
    private int renaming = -1;
    private boolean renamingStructure;
    @Nullable
    private EditBox nameBox;
    /** When it last refused to set another flag down (all of them set down already). */
    private long full = Long.MIN_VALUE / 2;
    /** When STRUCTURE CRACKER last refused to start, and why. */
    private long crackRefused = Long.MIN_VALUE / 2;
    private Component crackWhy = Component.empty();
    private final long opened = Util.getMillis();

    public RemoteExecutorScreen() {
        super(Component.translatable("item." + OmoriMod.MOD_ID + ".tv_girls_remote_executor"));
    }

    /** Opened (from the hand): her television's blip. Not while OMORI glitches, cracking a structure. */
    static void open() {
        if (StructureCrackClient.cracking()) {
            return;
        }
        Minecraft.getInstance().setScreen(new RemoteExecutorScreen());
        play(ModSounds.HEADSPACE_TV_BLIP, 1.15F);
    }

    static void play(Holder<SoundEvent> sound, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch));
    }

    static MutableComponent mono(Component text) {
        return text.copy().withStyle(MONO);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        // (Its panels kept on the screen, whatever its size now.)
        panelX = Math.max(0, Math.min(width - PANEL_W, panelX));
        panelY = Math.max(0, Math.min(height - HEADER_H, panelY));
        scanX = Math.max(0, Math.min(width - PANEL_W, scanX));
        scanY = Math.max(0, Math.min(height - HEADER_H, scanY));
        passX = Math.max(0, Math.min(width - PANEL_W, passX));
        // (All of its PASSIVE panel: nothing else is under it to make it shorter.)
        passY = Math.max(0, Math.min(height - HINT_H - (passBottom() - passY), passY));
    }

    /** Whether this OMORI's executor has its PASSIVE panel: its Firewall (as soon as it works). */
    private boolean passive() {
        return minecraft != null && minecraft.player != null && com.omori.omorimod.tvgirl.Firewall.has(minecraft.player);
    }

    /** ...and PASSIVE CLEANUP in it (TV GIRL has given it its follow-ups: PassiveCleanup.has). */
    private boolean cleanup() {
        return passive() && com.omori.omorimod.network.FollowUpStatePayload.unlocked();
    }

    private static int firewallY() {
        return passY + HEADER_H;
    }

    private static int cleanupY() {
        return firewallY() + ROW_H + (firewallOpen ? PASSIVE_H : 0);
    }

    private int passBottom() {
        return cleanupY() + (cleanup() ? ROW_H + (cleanupOpen ? PASSIVE_H : 0) : 0);
    }

    /** For tests: where the Firewall's row is (its middle). */
    public static int[] firewallForTests() {
        return new int[]{passX + PANEL_W / 2, firewallY() + ROW_H / 2};
    }

    /** For tests: where PASSIVE CLEANUP's row is (its middle). */
    public static int[] cleanupForTests() {
        return new int[]{passX + PANEL_W / 2, cleanupY() + ROW_H / 2};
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

    private int scannerY() {
        return scanY + HEADER_H;
    }

    private int crackerY() {
        return scannerY() + ROW_H + (scannerOpen ? SCAN_H : 0);
    }

    /**
     * How many structures can show at a time: as many as fit down to the hint at the bottom of the screen (at least one,
     * at most STRUCTS_SHOWN); how many show; the first of them (the scroll kept within the list).
     */
    private int structuresFit() {
        int room = height - HINT_H - FOOTER_H - (crackerY() + ROW_H);
        return Math.max(1, Math.min(STRUCTS_SHOWN, room / STRUCT_H));
    }

    private int structuresShown() {
        return Math.min(structuresFit(), data().structures().size());
    }

    private int firstStructure() {
        structureScroll = Math.max(0, Math.min(structureScroll, data().structures().size() - structuresFit()));
        return structureScroll;
    }

    /** Where shown row {@code row} of the structures is (0: the first shown). */
    private int structureY(int row) {
        return crackerY() + ROW_H + row * STRUCT_H;
    }

    private int crackerFooterY() {
        return crackerY() + ROW_H + (crackerOpen ? Math.max(1, structuresShown()) * STRUCT_H : 0);
    }

    private static boolean in(double mx, double my, int x0, int y0, int x1, int y1) {
        return mx >= x0 && mx < x1 && my >= y0 && my < y1;
    }

    /** A flag's (or structure's) buttons: rename (0), take away (1): their left x in the panel at {@code x0}. */
    private static int button(int x0, int which) {
        return x0 + PANEL_W - (which == 0 ? 30 : 15);
    }

    private int button(int which) {
        return button(panelX, which);
    }

    /** For tests: where WORLD ENTRANCE MANIPULATOR's row is (its middle). */
    public static int[] hackForTests() {
        return new int[]{panelX + PANEL_W / 2, panelY + HEADER_H + ROW_H / 2};
    }

    /** For tests: where flag {@code i}'s button is (its middle): rename (0), take away (1). */
    public static int[] flagButtonForTests(int i, int which) {
        return new int[]{panelX + PANEL_W - (which == 0 ? 30 : 15) + 6, panelY + HEADER_H + ROW_H + i * FLAG_H + 8};
    }

    /** For tests: where BLOCK SCANNER's row is (its middle). */
    public static int[] scannerForTests() {
        return new int[]{scanX + PANEL_W / 2, scanY + HEADER_H + ROW_H / 2};
    }

    /** For tests: where STRUCTURE CRACKER's row is (its middle). */
    public static int[] crackerForTests() {
        return new int[]{scanX + PANEL_W / 2, scanY + HEADER_H + ROW_H + (scannerOpen ? SCAN_H : 0) + ROW_H / 2};
    }

    /** For tests: where shown structure {@code row}'s button is (its middle): rename (0), take away (1). */
    public static int[] structureButtonForTests(int row, int which) {
        int crackerY = scanY + HEADER_H + ROW_H + (scannerOpen ? SCAN_H : 0);
        return new int[]{button(scanX, which) + 6, crackerY + ROW_H + row * STRUCT_H + 8};
    }

    // ---------------------------------------------------------------- drawn

    /** The world dimmed, purple, under scan lines and specks of static (her other screens' too). */
    static void backdrop(GuiGraphics graphics, int width, int height) {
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
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        backdrop(graphics, width, height);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        drawWatermark(graphics);
        drawWorldPanel(graphics, mouseX, mouseY);
        drawScanPanel(graphics, mouseX, mouseY);
        if (passive()) {
            drawPassivePanel(graphics, mouseX, mouseY);
        }
        if (nameBox != null) {
            nameBox.render(graphics, mouseX, mouseY, partialTick);
        }
        Component hint = mono(Component.translatable(KEY + "hint"));
        graphics.drawString(font, hint, width / 2 - font.width(hint) / 2, height - 14, GREY, false);
        if (renaming >= 0) {
            return;
        }
        // A hack's tip, a flag's or structure's buttons' (rename, take away), pointed at.
        String tip = in(mouseX, mouseY, panelX, hackY(), panelX + PANEL_W, hackY() + ROW_H) ? "manipulator.tip"
                : in(mouseX, mouseY, scanX, scannerY(), scanX + PANEL_W, scannerY() + ROW_H) ? "scanner.tip"
                : in(mouseX, mouseY, scanX, crackerY(), scanX + PANEL_W, crackerY() + ROW_H) ? "cracker.tip"
                : passive() && in(mouseX, mouseY, passX, firewallY(), passX + PANEL_W, firewallY() + ROW_H) ? "firewall.tip"
                : cleanup() && in(mouseX, mouseY, passX, cleanupY(), passX + PANEL_W, cleanupY() + ROW_H) ? "cleanup.tip" : null;
        if (tip != null) {
            graphics.renderTooltip(font, font.split(mono(Component.translatable(KEY + tip)), 220), mouseX, mouseY);
        }
        if (expanded) {
            for (int i = 0; i < data().flags().size(); i++) {
                for (int which = 0; which < 2; which++) {
                    int bx = button(which), y = flagY(i);
                    if (in(mouseX, mouseY, bx, y + 2, bx + 12, y + 14)) {
                        graphics.renderTooltip(font, mono(Component.translatable(KEY + (which == 0 ? "rename" : "delete"))), mouseX, mouseY);
                    }
                }
            }
        }
        if (crackerOpen) {
            for (int row = 0; row < structuresShown(); row++) {
                for (int which = 0; which < 2; which++) {
                    int bx = button(scanX, which), y = structureY(row);
                    if (in(mouseX, mouseY, bx, y + 2, bx + 12, y + 14)) {
                        graphics.renderTooltip(font, mono(Component.translatable(KEY + (which == 0 ? "rename" : "cracker.delete"))), mouseX, mouseY);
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

    /** A panel's frame (dark, a pink edge, a shadow) and its title. */
    private void drawFrame(GuiGraphics graphics, int x0, int y0, int bottom, String title) {
        int x1 = x0 + PANEL_W;
        graphics.fill(x0 + 3, y0 + 3, x1 + 3, bottom + 3, 0x66000000);
        graphics.fill(x0, y0, x1, bottom, PANEL);
        graphics.renderOutline(x0 - 1, y0 - 1, PANEL_W + 2, bottom - y0 + 2, PINK_DARK);
        graphics.fill(x0, y0, x1, y0 + HEADER_H, HEADER);
        graphics.drawString(font, mono(Component.translatable(KEY + "panel." + title)), x0 + 6, y0 + 4, 0xFFFFFFFF, true);
        graphics.drawString(font, mono(Component.literal("≡")), x1 - 12, y0 + 4, 0xFFFFE6F5, false);
    }

    /** A hack's row: its name, on or not, its settings' arrow. */
    private void drawHack(GuiGraphics graphics, int x0, int y, String name, boolean on, boolean open, int mouseX, int mouseY) {
        int x1 = x0 + PANEL_W;
        boolean hover = renaming < 0 && in(mouseX, mouseY, x0, y, x1, y + ROW_H);
        graphics.fill(x0, y, x1, y + ROW_H, on ? ROW_ON : hover ? ROW_HOVER : ROW);
        graphics.fill(x0, y, x0 + 2, y + ROW_H, on ? PINK : PINK_DARK);
        graphics.drawString(font, mono(Component.translatable(KEY + name)), x0 + 7, y + 5, on ? 0xFFFFFFFF : TEXT, false);
        graphics.drawString(font, mono(Component.literal(open ? "▾" : "▸")), x1 - 11, y + 5, hover ? PINK : LILAC, false);
    }

    private void drawWorldPanel(GuiGraphics graphics, int mouseX, int mouseY) {
        ExecutorData data = data();
        List<EntranceFlag> flags = data.flags();
        int x0 = panelX, x1 = panelX + PANEL_W;
        drawFrame(graphics, x0, panelY, footerY() + FOOTER_H, "world");
        drawHack(graphics, x0, hackY(), "manipulator", EntranceBuildMode.active(), expanded, mouseX, mouseY);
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
        if (renaming != i || renamingStructure) {
            graphics.drawString(font, mono(Component.literal(flag.name())), x0 + 18, y + 3, TEXT, false);
        }
        BlockPosText where = new BlockPosText(flag);
        graphics.drawString(font, mono(Component.literal(where.text())), x0 + 18, y + 13, GREY, false);
        drawButtons(graphics, x0, y, mouseX, mouseY);
    }

    /** A row's buttons: rename, take away. */
    private void drawButtons(GuiGraphics graphics, int x0, int y, int mouseX, int mouseY) {
        for (int which = 0; which < 2; which++) {
            int bx = button(x0, which);
            boolean over = renaming < 0 && in(mouseX, mouseY, bx, y + 2, bx + 12, y + 14);
            graphics.fill(bx, y + 2, bx + 12, y + 14, over ? (which == 1 ? 0xFF7A1F3A : 0xFF4A2370) : 0x80000000);
            graphics.drawString(font, mono(Component.literal(which == 0 ? "✎" : "✕")), bx + 3, y + 4, which == 1 ? RED : LILAC, false);
        }
    }

    private void drawScanPanel(GuiGraphics graphics, int mouseX, int mouseY) {
        ExecutorData data = data();
        int x0 = scanX, x1 = scanX + PANEL_W;
        drawFrame(graphics, x0, scanY, crackerFooterY() + FOOTER_H, "scan");
        // BLOCK SCANNER: on (looking for its block) or not; its settings: the block, what it costs.
        int y = scannerY();
        drawHack(graphics, x0, y, "scanner", data.scan().isPresent(), scannerOpen, mouseX, mouseY);
        if (scannerOpen) {
            int sy = y + ROW_H;
            boolean hover = renaming < 0 && in(mouseX, mouseY, x0, sy, x1, sy + SCAN_H);
            graphics.fill(x0, sy, x1, sy + SCAN_H, hover ? ROW_HOVER : FLAG_ROW);
            Block block = data.scan().map(BuiltInRegistries.BLOCK::get).orElse(BlockPickScreen.last());
            if (block != null) {
                drawIcon(graphics, block, x0 + 8, sy + 5);
                graphics.drawString(font, mono(block.getName()), x0 + 27, sy + 4, data.scan().isPresent() ? PINK : TEXT, false);
            } else {
                graphics.drawString(font, mono(Component.translatable(KEY + "scanner.none")), x0 + 10, sy + 4, GREY, false);
            }
            graphics.drawString(font, mono(Component.translatable(KEY + "scanner.cost", (int) BlockScanner.RANGE, BlockScanner.JUICE_EVERY / 20)),
                    x0 + (block != null ? 27 : 10), sy + 15, GREY, false);
        }
        // STRUCTURE CRACKER: its structures (a few at a time), how many, what it costs.
        y = crackerY();
        drawHack(graphics, x0, y, "cracker", StructureCrackClient.cracking(), crackerOpen, mouseX, mouseY);
        List<CrackedStructure> structures = data.structures();
        if (crackerOpen) {
            if (structures.isEmpty()) {
                graphics.fill(x0, structureY(0), x1, structureY(0) + STRUCT_H, FLAG_ROW);
                graphics.drawString(font, mono(Component.translatable(KEY + "cracker.none")), x0 + 10, structureY(0) + 11, GREY, false);
            }
            int first = firstStructure();
            for (int row = 0; row < structuresShown(); row++) {
                drawStructure(graphics, row, first + row, structures.get(first + row), mouseX, mouseY);
            }
            int fit = structuresFit();
            if (structures.size() > fit) {
                // Its scroll bar, down the right edge of the list.
                int top = structureY(0), listH = fit * STRUCT_H;
                int barH = Math.max(8, listH * fit / structures.size());
                int barY = top + (listH - barH) * first / (structures.size() - fit);
                graphics.fill(x1 - 2, top, x1, top + listH, 0x60000000);
                graphics.fill(x1 - 2, barY, x1, barY + barH, PINK_DARK);
            }
        }
        int fy = crackerFooterY();
        boolean refused = Util.getMillis() - crackRefused < 1800;
        Component count = mono(Component.translatable(KEY + "cracker.count", structures.size(), ExecutorData.MAX_STRUCTURES));
        graphics.drawString(font, count, x0 + 6, fy + 3, refused ? RED : LILAC, false);
        Component right = refused ? mono(crackWhy) : mono(Component.translatable(KEY + "cracker.cost", StructureCracker.JUICE, StructureCracker.TICKS / 20));
        graphics.drawString(font, right, x1 - 6 - font.width(right), fy + 3, refused ? RED : GREY, false);
    }

    /** PASSIVE: the Firewall, PASSIVE CLEANUP (once it is there). */
    private void drawPassivePanel(GuiGraphics graphics, int mouseX, int mouseY) {
        drawFrame(graphics, passX, passY, passBottom(), "passive");
        drawPassive(graphics, firewallY(), "firewall", data().firewall(), firewallOpen, mouseX, mouseY);
        if (cleanup()) {
            drawPassive(graphics, cleanupY(), "cleanup", data().cleanup(), cleanupOpen, mouseX, mouseY);
        }
    }

    /** A passive, on or not; under it, that it costs nothing, and whether it is on, said. */
    private void drawPassive(GuiGraphics graphics, int y, String name, boolean on, boolean open, int mouseX, int mouseY) {
        int x0 = passX, x1 = passX + PANEL_W;
        drawHack(graphics, x0, y, name, on, open, mouseX, mouseY);
        if (open) {
            graphics.fill(x0, y + ROW_H, x1, y + ROW_H + PASSIVE_H, FLAG_ROW);
            graphics.drawString(font, mono(Component.translatable(KEY + "passive.cost")), x0 + 10, y + ROW_H + 4, GREY, false);
            Component said = mono(Component.translatable(KEY + (on ? "passive.on" : "passive.off")));
            graphics.drawString(font, said, x1 - 6 - font.width(said), y + ROW_H + 4, on ? PINK : LILAC, false);
        }
    }

    /** A block's item (none: a pink "?"), small. */
    static void drawIcon(GuiGraphics graphics, Block block, int x, int y) {
        ItemStack stack = new ItemStack(block.asItem());
        if (stack.isEmpty()) {
            graphics.fill(x, y, x + 12, y + 12, 0x80000000);
            graphics.drawString(Minecraft.getInstance().font, mono(Component.literal("?")), x + 4, y + 2, PINK, false);
            return;
        }
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(0.75F, 0.75F, 1);
        graphics.renderItem(stack, 0, 0);
        graphics.pose().popPose();
    }

    /** A structure cracked: its name, where it is, its id, its buttons (rename, take off the list). */
    private void drawStructure(GuiGraphics graphics, int row, int index, CrackedStructure structure, int mouseX, int mouseY) {
        int x0 = scanX, x1 = scanX + PANEL_W, y = structureY(row);
        graphics.fill(x0, y, x1, y + STRUCT_H, FLAG_ROW);
        // (A little map pin.)
        graphics.fill(x0 + 9, y + 4, x0 + 15, y + 9, PINK);
        graphics.fill(x0 + 11, y + 9, x0 + 13, y + 12, PINK);
        if (renaming != index || !renamingStructure) {
            graphics.drawString(font, mono(Component.literal(structure.name())), x0 + 18, y + 3, TEXT, false);
        }
        String where = structure.pos().getX() + " ~ " + structure.pos().getZ() + "  " + dimension(structure.dimension()).getString();
        graphics.drawString(font, mono(Component.literal(where)), x0 + 18, y + 12, GREY, false);
        String id = structure.id().toString();
        if (font.width(mono(Component.literal(id))) > PANEL_W - 24) {
            while (id.length() > 1 && font.width(mono(Component.literal(id + "…"))) > PANEL_W - 24) {
                id = id.substring(0, id.length() - 1);
            }
            id += "…";
        }
        graphics.drawString(font, mono(Component.literal(id)), x0 + 18, y + 21, DIM, false);
        drawButtons(graphics, x0, y, mouseX, mouseY);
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
        if (button == 0 && in(mx, my, panelX, panelY, panelX + PANEL_W, panelY + HEADER_H)) {
            startDrag(0, mx - panelX, my - panelY);
            return true;
        }
        if (button == 0 && in(mx, my, scanX, scanY, scanX + PANEL_W, scanY + HEADER_H)) {
            startDrag(1, mx - scanX, my - scanY);
            return true;
        }
        if (button == 0 && passive() && in(mx, my, passX, passY, passX + PANEL_W, passY + HEADER_H)) {
            startDrag(2, mx - passX, my - passY);
            return true;
        }
        return clickWorld(mx, my, button) || clickScan(mx, my, button) || clickPassive(mx, my, button) || super.mouseClicked(mx, my, button);
    }

    private void startDrag(int panel, double dx, double dy) {
        dragging = panel;
        dragX = dx;
        dragY = dy;
    }

    private boolean clickWorld(double mx, double my, int button) {
        int x0 = panelX, x1 = panelX + PANEL_W, y = hackY();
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
                    PacketDistributor.sendToServer(ExecutorActionPayload.of(ExecutorActionPayload.Action.DELETE_FLAG, i, ""));
                    play(ModSounds.MENU_CANCEL, 1);
                    return true;
                }
                if (in(mx, my, button(0), fy + 2, button(0) + 12, fy + 14) || in(mx, my, x0 + 14, fy, button(0) - 2, fy + 12)) {
                    startRename(i, false, flags.get(i).name(), panelX, fy);
                    return true;
                }
            }
        }
        return false;
    }

    private boolean clickPassive(double mx, double my, int button) {
        int x1 = passX + PANEL_W;
        boolean firewall = passive() && in(mx, my, passX, firewallY(), x1, firewallY() + ROW_H);
        if (!firewall && !(cleanup() && in(mx, my, passX, cleanupY(), x1, cleanupY() + ROW_H))) {
            return false;
        }
        if (button == 1 || mx >= x1 - 14) {
            if (firewall) {
                firewallOpen = !firewallOpen;
            } else {
                cleanupOpen = !cleanupOpen;
            }
            play(ModSounds.MENU_CURSOR, 1);
        } else if (button == 0) {
            // Clicked: on, or off again.
            boolean on = firewall ? !data().firewall() : !data().cleanup();
            PacketDistributor.sendToServer(ExecutorActionPayload.of(firewall ? ExecutorActionPayload.Action.FIREWALL
                    : ExecutorActionPayload.Action.CLEANUP, on ? 1 : 0, ""));
            play(on ? ModSounds.MENU_SELECT : ModSounds.MENU_CANCEL, 1);
        }
        return true;
    }

    private boolean clickScan(double mx, double my, int button) {
        int x0 = scanX, x1 = scanX + PANEL_W;
        int y = scannerY();
        if (in(mx, my, x0, y, x1, y + ROW_H)) {
            if (button == 1 || mx >= x1 - 14) {
                scannerOpen = !scannerOpen;
                play(ModSounds.MENU_CURSOR, 1);
            } else if (button == 0) {
                toggleScanner();
            }
            return true;
        }
        if (scannerOpen && button == 0 && in(mx, my, x0, y + ROW_H, x1, y + ROW_H + SCAN_H)) {
            // Its block chosen again.
            pickBlock();
            return true;
        }
        y = crackerY();
        if (in(mx, my, x0, y, x1, y + ROW_H)) {
            if (button == 1 || mx >= x1 - 14) {
                crackerOpen = !crackerOpen;
                play(ModSounds.MENU_CURSOR, 1);
            } else if (button == 0) {
                crack();
            }
            return true;
        }
        if (crackerOpen && button == 0) {
            List<CrackedStructure> structures = data().structures();
            int first = firstStructure();
            for (int row = 0; row < structuresShown(); row++) {
                int index = first + row, sy = structureY(row);
                if (in(mx, my, button(x0, 1), sy + 2, button(x0, 1) + 12, sy + 14)) {
                    PacketDistributor.sendToServer(ExecutorActionPayload.of(ExecutorActionPayload.Action.DELETE_STRUCTURE, index, ""));
                    play(ModSounds.MENU_CANCEL, 1);
                    return true;
                }
                if (in(mx, my, button(x0, 0), sy + 2, button(x0, 0) + 12, sy + 14) || in(mx, my, x0 + 14, sy, button(x0, 0) - 2, sy + 11)) {
                    startRename(index, true, structures.get(index).name(), scanX, sy);
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if (crackerOpen && nameBox == null && in(mx, my, scanX, structureY(0), scanX + PANEL_W, structureY(0) + structuresFit() * STRUCT_H)
                && data().structures().size() > structuresFit()) {
            structureScroll -= (int) Math.signum(scrollY);
            firstStructure();
            return true;
        }
        return super.mouseScrolled(mx, my, scrollX, scrollY);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging == 0) {
            panelX = (int) Math.max(0, Math.min(width - PANEL_W, mx - dragX));
            panelY = (int) Math.max(0, Math.min(height - HEADER_H, my - dragY));
            return true;
        } else if (dragging == 1) {
            scanX = (int) Math.max(0, Math.min(width - PANEL_W, mx - dragX));
            scanY = (int) Math.max(0, Math.min(height - HEADER_H, my - dragY));
            return true;
        } else if (dragging == 2) {
            passX = (int) Math.max(0, Math.min(width - PANEL_W, mx - dragX));
            passY = (int) Math.max(0, Math.min(height - HEADER_H, my - dragY));
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = -1;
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

    /** BLOCK SCANNER clicked: off if it is on; else which block (then on). */
    private void toggleScanner() {
        if (data().scan().isPresent()) {
            PacketDistributor.sendToServer(ExecutorActionPayload.of(ExecutorActionPayload.Action.SCAN, -1, ""));
            play(ModSounds.MENU_CANCEL, 1);
            return;
        }
        pickBlock();
    }

    private void pickBlock() {
        play(ModSounds.MENU_SELECT, 1);
        minecraft.setScreen(new BlockPickScreen(this));
    }

    /** STRUCTURE CRACKER clicked: her console (not in OMORI's places, nor without the JUICE for it). */
    private void crack() {
        Component why = null;
        if (minecraft.level != null && EntranceFlags.omoriPlace(minecraft.level)) {
            why = Component.translatable(KEY + "cracker.place");
        } else if (minecraft.player != null && JuiceUtil.get(minecraft.player).current() < StructureCracker.JUICE) {
            why = Component.translatable(KEY + "cracker.juice", StructureCracker.JUICE);
        }
        if (why != null) {
            crackWhy = why;
            crackRefused = Util.getMillis();
            play(ModSounds.MENU_BUZZER, 1);
            return;
        }
        play(ModSounds.MENU_SELECT, 1);
        minecraft.setScreen(new CrackerConsoleScreen(this));
    }

    private void startRename(int index, boolean structure, String name, int x0, int y) {
        renaming = index;
        renamingStructure = structure;
        nameBox = new EditBox(font, x0 + 17, y + 1, button(x0, 0) - x0 - 21, 11, Component.translatable(KEY + "rename"));
        nameBox.setMaxLength(structure ? CrackedStructure.NAME_MAX : EntranceFlag.NAME_MAX);
        nameBox.setValue(name);
        nameBox.setFocused(true);
        nameBox.setTextColor(PINK);
        play(ModSounds.MENU_SELECT, 1);
    }

    private void commitRename() {
        if (nameBox != null && renaming >= 0) {
            String name = renamingStructure ? CrackedStructure.clean(nameBox.getValue()) : EntranceFlag.clean(nameBox.getValue());
            if (!name.isEmpty()) {
                PacketDistributor.sendToServer(ExecutorActionPayload.of(renamingStructure ? ExecutorActionPayload.Action.RENAME_STRUCTURE
                        : ExecutorActionPayload.Action.RENAME_FLAG, renaming, name));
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
