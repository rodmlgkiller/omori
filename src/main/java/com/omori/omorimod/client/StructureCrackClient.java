package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.CrackPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.util.Random;

import static com.omori.omorimod.client.RemoteExecutorScreen.mono;

/**
 * OMORI cracking a structure (tvgirl/StructureCracker, CrackPayload): glitching, defenceless, for the time it takes. Its
 * keys move it nowhere (it still falls, still gets knocked about), nothing is hit or used, no menu opens; the screen
 * errors over the world, harder and harder, the camera shaking; TV GIRL's console over it all (under her command, the
 * nearer ones its search passed over, cracked already, if any), her crack going on line by line (a beep each), its bar
 * filling, its chance (SIGNAL), OMORI's danger blinking. Over: cracked, a pink flash; failed, the glitch bursts over the
 * screen, red, the camera thrown about (the server hurts it).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class StructureCrackClient {

    private static final String KEY = "executor." + OmoriMod.MOD_ID + ".crack.";
    /** Her console's lines after the command, and when each comes (of the time it takes). */
    private static final float[] LINES_AT = {0.1F, 0.32F, 0.55F, 0.78F};
    private static final long END_MS = 900;
    /** Her console: up top (the view's middle left clear, to see what comes), its lines. */
    private static final int TOP = 6, LINE = 10;
    private static boolean on;
    private static int total = 1, left;
    private static float chance;
    private static int skipped;
    private static String what = "";
    private static int lines;
    /** When it ended, and how. */
    private static long endedAt = Long.MIN_VALUE / 2;
    private static boolean endedWell;

    private StructureCrackClient() {
    }

    static void handle(CrackPayload payload) {
        switch (payload.phase()) {
            case CrackPayload.START -> {
                on = true;
                total = left = Math.max(1, payload.ticks());
                chance = payload.chance();
                skipped = payload.skipped();
                what = payload.what();
                lines = 0;
                endedAt = Long.MIN_VALUE / 2;
                CameraShake.shake(450, 60, 2.5F, true);
            }
            case CrackPayload.CRACKED, CrackPayload.FAILED -> {
                on = false;
                endedAt = Util.getMillis();
                endedWell = payload.phase() == CrackPayload.CRACKED;
                if (endedWell) {
                    CameraShake.shake(260, 90, 1.2F, true);
                } else {
                    CameraShake.shake(750, 45, 6, true);
                }
            }
            default -> on = false;
        }
    }

    /** Whether OMORI glitches now, cracking (defenceless). */
    public static boolean cracking() {
        return on;
    }

    /** Her console's lines over her crack's: its command, what its search passed over (if anything). */
    private static int heading() {
        return skipped > 0 ? 2 : 1;
    }

    /** How tall her console is: its title, its lines, its bar and OMORI's danger. */
    private static int height() {
        return 15 + (heading() + LINES_AT.length) * LINE + 30;
    }

    /** Where her console ends, down the screen (what else is up there goes under it meanwhile). */
    static int consoleBottom() {
        return TOP + height();
    }

    /** How far the crack is (0..1). */
    private static float progress() {
        return on ? Mth.clamp(1 - (float) left / total, 0, 1) : 1;
    }

    /** For tests: how far the crack is (-1: none going on), its chance. */
    public static float progressForTests() {
        return on ? progress() : -1;
    }

    public static float chanceForTests() {
        return chance;
    }

    public static int skippedForTests() {
        return skipped;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!on) {
            return;
        }
        if (mc.player == null) {
            on = false;
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        left = Math.max(0, left - 1);
        float p = progress();
        while (lines < LINES_AT.length && p >= LINES_AT[lines]) {
            lines++;
            mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.RECYCLE_BEEP.get(), 1.35F + lines * 0.08F, 0.35F));
        }
        if (mc.player.tickCount % 14 == 0) {
            // (Harder and quicker as it goes.)
            CameraShake.shake(800, (long) Mth.lerp(p, 110, 55), 0.5F + 2.2F * p, false);
        }
    }

    /** Its keys move it nowhere (falling, knocked about: still). */
    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (!on) {
            return;
        }
        net.minecraft.client.player.Input input = event.getInput();
        input.forwardImpulse = 0;
        input.leftImpulse = 0;
        input.up = input.down = input.left = input.right = input.jumping = input.shiftKeyDown = false;
        event.getEntity().setSprinting(false);
    }

    /** Nothing hit, broken, used or picked meanwhile. */
    @SubscribeEvent
    public static void onInput(InputEvent.InteractionKeyMappingTriggered event) {
        if (on) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    /** No menu opens meanwhile (its inventory, OMORI's, its skills', TV GIRL's). */
    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        if (on && (event.getNewScreen() instanceof AbstractContainerScreen<?> || event.getNewScreen() instanceof OmoriMenuScreen
                || event.getNewScreen() instanceof SkillWheelScreen || event.getNewScreen() instanceof RemoteExecutorScreen)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onGuiRender(RenderGuiEvent.Post event) {
        long since = Util.getMillis() - endedAt;
        if (!on && since > END_MS) {
            return;
        }
        GuiGraphics g = event.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight();
        if (on) {
            float p = progress();
            Random r = new Random(Util.getMillis() / 50);
            ForestStoryClient.drawErrors(g, r, Math.min(1, 0.2F + 0.45F * p + (r.nextFloat() < 0.08F ? 0.35F : 0)));
            drawConsole(g, w, h, p);
            return;
        }
        float fade = 1 - (float) since / END_MS;
        if (endedWell) {
            g.fill(0, 0, w, h, (int) (110 * fade) << 24 | 0xFF6EC7);
        } else {
            ForestStoryClient.drawErrors(g, new Random(Util.getMillis() / 40), Math.min(1, 0.3F + fade));
            g.fill(0, 0, w, h, (int) (120 * fade) << 24 | 0xFF2B4E);
        }
    }

    /** TV GIRL's console: what she typed, what its search passed over, her crack line by line, its bar, its chance, OMORI's danger. */
    private static void drawConsole(GuiGraphics g, int w, int h, float p) {
        var font = Minecraft.getInstance().font;
        int bw = Math.min(w - 16, 260), x0 = (w - bw) / 2, x1 = x0 + bw, y0 = TOP, line = LINE, bh = height();
        long millis = Util.getMillis();
        boolean blink = millis / 350 % 2 == 0;
        g.fill(x0 + 3, y0 + 3, x1 + 3, y0 + bh + 3, 0x66000000);
        g.fill(x0, y0, x1, y0 + bh, RemoteExecutorScreen.PANEL);
        g.renderOutline(x0 - 1, y0 - 1, bw + 2, bh + 2, RemoteExecutorScreen.PINK_DARK);
        g.fill(x0, y0, x1, y0 + 13, RemoteExecutorScreen.HEADER);
        g.drawString(font, mono(Component.literal("TV GIRL // ")).append(mono(Component.translatable("executor." + OmoriMod.MOD_ID + ".cracker"))),
                x0 + 5, y0 + 3, 0xFFFFFFFF, false);
        Component rec = mono(Component.literal("● REC"));
        g.drawString(font, rec, x1 - 5 - font.width(rec), y0 + 3, blink ? 0xFFFFFFFF : 0xFFFFB0DD, false);
        int y = y0 + 17;
        g.drawString(font, mono(Component.literal("> " + CrackerConsoleScreen.PREFIX + what)), x0 + 5, y, RemoteExecutorScreen.TEXT, false);
        if (skipped > 0) {
            // Those it has already: passed over, the next nearest looked for.
            y += line;
            Component passed = skipped == 1 ? Component.translatable(KEY + "skipped.one") : Component.translatable(KEY + "skipped", skipped);
            g.drawString(font, mono(Component.literal("> ")).append(mono(passed)), x0 + 5, y, RemoteExecutorScreen.GREY, false);
        }
        for (int i = 0; i < lines; i++) {
            y += line;
            boolean last = i == lines - 1 && p < 1;
            Component text = mono(Component.literal("> ")).append(mono(Component.translatable(KEY + "line." + i)))
                    .append(mono(Component.literal(last ? (blink ? "_" : "") : " OK")));
            g.drawString(font, text, x0 + 5, y, last ? RemoteExecutorScreen.LILAC : RemoteExecutorScreen.GREY, false);
        }
        // Its bar, how far; its chance.
        int barY = y0 + 17 + (heading() + LINES_AT.length) * line + 2, barX0 = x0 + 5, barX1 = x1 - 90;
        g.fill(barX0, barY, barX1, barY + 8, 0xFF120718);
        g.fill(barX0, barY, barX0 + Math.round((barX1 - barX0) * p), barY + 8, RemoteExecutorScreen.PINK);
        g.renderOutline(barX0 - 1, barY - 1, barX1 - barX0 + 2, 10, RemoteExecutorScreen.PINK_DARK);
        g.drawString(font, mono(Component.literal(Math.round(p * 100) + "%")), barX1 + 4, barY, RemoteExecutorScreen.TEXT, false);
        Component signal = chance <= 0 ? mono(Component.translatable(KEY + "no_signal"))
                : mono(Component.translatable(KEY + "signal", Math.round(chance * 100)));
        g.drawString(font, signal, x1 - 5 - font.width(signal), barY, chance <= 0 ? RemoteExecutorScreen.RED : RemoteExecutorScreen.PINK, false);
        Component danger = mono(Component.translatable(KEY + "defenceless"));
        g.drawString(font, danger, x0 + bw / 2 - font.width(danger) / 2, barY + 13, blink ? RemoteExecutorScreen.RED : 0xFF7A2236, false);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        on = false;
        endedAt = Long.MIN_VALUE / 2;
        CrackerConsoleScreen.forget();
    }
}
