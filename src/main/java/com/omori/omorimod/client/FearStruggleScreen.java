package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.fear.FearArena;
import com.omori.omorimod.network.FearStrugglePayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

/**
 * Held by one of the black hands of the fear of drowning (fear/FearArena, FearGrabPayload): the keys to press in turn to
 * get free ({@code keys}: letters, ' ' for SPACE; "R T X " is R, SPACE, T, SPACE, X, SPACE), drawn as keys in OMORI's
 * windows on its 640 x 480 screen, the menu's hand pointing at the next one. A wrong key and it starts over; the last one
 * and it lets go (FearStrugglePayload). It doesn't pause the game, the hand keeps pulling.
 */
public class FearStruggleScreen extends Screen {

    private static final String KEY = "fear." + OmoriMod.MOD_ID + ".";
    private static final int W = 640, H = 480;
    private static final float TEXT_SCALE = 1.4F;
    private static final int WHITE = 0xFFFFFFFF, BLACK = 0xFF000000, GREY = 0xFF6F6F6F, RED = 0xFFFF2020;
    /** A letter's key, SPACE's, the gap between them, the window's padding (OMORI pixels). */
    private static final int KEY_W = 34, SPACE_W = 66, KEY_H = 34, GAP = 6, PAD = 18;
    /** The black hand's drawing beside the title (fear_hand_up, 32 x 32), on a white tile. */
    private static final ResourceLocation BLACK_HAND = OmoriSprites.rl("textures/block/fear_hand_up.png");
    private static final ResourceLocation POINTER = OmoriSprites.rl("textures/menu/hand.png");
    /** How long a wrong key shakes the window (ticks). */
    private static final int WRONG_TICKS = 10;
    /** As many keys as there is room for in a row (as it comes, all of them): with more, a row at a time, and which of how many. */
    private static final int ROW = 10;

    private final String keys;
    private int done;
    private int wrong;
    private final long opened = Util.getMillis();

    public FearStruggleScreen(String keys) {
        super(Component.translatable(KEY + "struggle"));
        this.keys = keys.toUpperCase(Locale.ROOT);
    }

    /** For tests: the one open now, if any. */
    @Nullable
    public static FearStruggleScreen open() {
        return Minecraft.getInstance().screen instanceof FearStruggleScreen screen ? screen : null;
    }

    /** For tests: the keys, in turn. */
    public String keys() {
        return keys;
    }

    /** For tests: how many of them are pressed so far. */
    public int done() {
        return done;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void tick() {
        if (wrong > 0) {
            wrong--;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !FearArena.isIn(mc.level) || !FearHands.grabbed(mc.player)) {
            onClose();
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            // The pause menu; back from it, this again (FearHands, while still held).
            Minecraft.getInstance().pauseGame(false);
            return true;
        }
        // (The keys themselves come as typed: charTyped, whichever the keyboard's layout.)
        return true;
    }

    @Override
    public boolean charTyped(char typed, int modifiers) {
        if (done >= keys.length()) {
            return true;
        }
        if (Character.toUpperCase(typed) == keys.charAt(done)) {
            done++;
            if (done < keys.length()) {
                sound(ModSounds.MENU_CURSOR.value());
            } else {
                sound(ModSounds.MENU_SELECT.value());
                PacketDistributor.sendToServer(new FearStrugglePayload());
                Minecraft mc = Minecraft.getInstance();
                if (mc.player != null) {
                    FearHands.letGo(mc.player);
                }
                onClose();
            }
        } else if (typed >= ' ') {
            // From the start again.
            done = 0;
            wrong = WRONG_TICKS;
            sound(ModSounds.MENU_BUZZER.value());
        }
        return true;
    }

    private static void sound(SoundEvent sound) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, 1, 1));
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        double guiScale = mc.getWindow().getGuiScale();
        double fit = Math.min(width * guiScale / W, height * guiScale / H);
        // Whole screen pixels per OMORI pixel when it fits (as the OMORI menu).
        double pixels = fit >= 1 ? Math.floor(fit) : fit;
        float scale = (float) (pixels / guiScale);
        int rowW = 0;
        for (int i = 0; i < Math.min(ROW, keys.length()); i++) {
            rowW += (keys.charAt(i) == ' ' ? SPACE_W : KEY_W) + (i > 0 ? GAP : 0);
        }
        int boxW = Math.max(rowW, 260) + PAD * 2, boxH = 124;
        float shake = wrong > 0 ? (float) Math.sin((wrong - partialTick) * 2.6) * 5 * wrong / WRONG_TICKS : 0;

        graphics.pose().pushPose();
        graphics.pose().translate((width - W * scale) / 2, (height - H * scale) / 2, 0);
        graphics.pose().scale(scale, scale, 1);
        // Low on the screen, so the water (and what pulls) stays in sight.
        int x = (W - boxW) / 2, y = H - boxH - 40;
        graphics.pose().translate(shake, 0, 0);
        OmoriMenuScreen.box(graphics, x, y, boxW, boxH);
        if (wrong > 0) {
            int red = (wrong * 255 / WRONG_TICKS) << 24 | RED & 0xFFFFFF;
            graphics.fill(x, y, x + boxW, y + 2, red);
            graphics.fill(x, y + boxH - 2, x + boxW, y + boxH, red);
            graphics.fill(x, y, x + 2, y + boxH, red);
            graphics.fill(x + boxW - 2, y, x + boxW, y + boxH, red);
        }

        // The title and the black hand's drawing beside it.
        Component title = OmoriMenuScreen.text(Component.translatable(KEY + "struggle"));
        int titleW = Math.round(font.width(title) * TEXT_SCALE), tile = 28;
        int titleX = x + (boxW - titleW - tile - 8) / 2;
        graphics.fill(titleX, y + 10, titleX + tile, y + 10 + tile, WHITE);
        RenderSystem.enableBlend();
        float sway = (float) Math.sin((Util.getMillis() - opened) / 180.0) * 1.5F;
        graphics.pose().pushPose();
        graphics.pose().translate(titleX + 2 + sway, y + 12, 0);
        graphics.blit(BLACK_HAND, 0, 0, tile - 4, tile - 4, 0, 0, 32, 32, 32, 32);
        graphics.pose().popPose();
        drawText(graphics, title, titleX + tile + 8, y + 17, WHITE);

        // The keys.
        int kx = x + (boxW - rowW) / 2, ky = y + 48;
        float pointerX = -1;
        int row = Math.min(done, keys.length() - 1) / ROW, rows = (keys.length() + ROW - 1) / ROW;
        if (rows > 1) {
            Component which = OmoriMenuScreen.text(Component.literal(row + 1 + "/" + rows));
            drawText(graphics, which, x + boxW - PAD - font.width(which) * TEXT_SCALE, y + 17, GREY);
        }
        for (int i = row * ROW; i < Math.min(keys.length(), (row + 1) * ROW); i++) {
            char c = keys.charAt(i);
            int kw = c == ' ' ? SPACE_W : KEY_W;
            boolean pressed = i < done, next = i == done;
            // A key: its face over its side (pressed: down, its side gone).
            int down = pressed ? 3 : 0;
            if (!pressed) {
                graphics.fill(kx, ky + 3, kx + kw, ky + KEY_H + 3, next ? WHITE : GREY);
            }
            graphics.fill(kx, ky + down, kx + kw, ky + KEY_H + down, pressed ? GREY : WHITE);
            graphics.fill(kx + 2, ky + down + 2, kx + kw - 2, ky + KEY_H + down - 2, next ? WHITE : BLACK);
            Component label = OmoriMenuScreen.text(c == ' '
                    ? Component.literal(Component.translatable("key.keyboard.space").getString().toUpperCase(Locale.ROOT))
                    : Component.literal(String.valueOf(c)));
            float size = c == ' ' ? 0.8F : 1;
            float lw = font.width(label) * TEXT_SCALE * size;
            drawText(graphics, label, kx + (kw - lw) / 2, ky + down + (KEY_H - 9 * TEXT_SCALE * size) / 2 + 1,
                    next ? BLACK : pressed ? GREY : WHITE, size);
            if (next) {
                pointerX = kx + kw / 2F;
            }
            kx += kw + GAP;
        }
        // The menu's hand under the next key, pointing up at it.
        if (pointerX >= 0) {
            float bob = (float) Math.sin((Util.getMillis() - opened) / 120.0) * 2;
            graphics.pose().pushPose();
            graphics.pose().translate(pointerX - OmoriMenuScreen.HAND_H / 2F, ky + KEY_H + 8 + OmoriMenuScreen.HAND_W + bob, 0);
            graphics.pose().mulPose(Axis.ZP.rotationDegrees(-90));
            graphics.blit(POINTER, 0, 0, 0, 0, OmoriMenuScreen.HAND_W, OmoriMenuScreen.HAND_H, OmoriMenuScreen.HAND_W, OmoriMenuScreen.HAND_H);
            graphics.pose().popPose();
        }
        RenderSystem.disableBlend();
        graphics.pose().popPose();
    }

    private void drawText(GuiGraphics graphics, Component text, float x, float y, int color) {
        drawText(graphics, text, x, y, color, 1);
    }

    private void drawText(GuiGraphics graphics, Component text, float x, float y, int color, float size) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(TEXT_SCALE * size, TEXT_SCALE * size, 1);
        graphics.drawString(font, text, 0, 0, color, false);
        graphics.pose().popPose();
    }
}
