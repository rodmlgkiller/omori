package com.omori.omorimod.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.followup.FrenzyChart;
import com.omori.omorimod.network.HappyStepPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The bars this client's player keeps its FRENZY up on (followup/FrenzyChart; the user's: "aqui tambien habra un
 * minujuego similar solo que ese minijuego con el mismo formato y los iconos solo que estos tendran colores de la emocion
 * ecstatic en este caso sera estilo guitar hero ... empezara con el carril del click que tambien funcionara con la tecla
 * a pero despues ... saldran los carriles de la tecla s d y finalmente f ... aparecera al final todas las teclas haciendo
 * una barra que requiere presionarlas todas al mismo tiempo").
 * <p>
 * FINAL STRIKE's bar (client/StrikeBar), one for each key, one over the other, in ECSTATIC's colours (its yellow going to
 * its pink from the first to the last): the first, alone at first, is its click's and its A key's (the mouse with its
 * left button lit and an A before it); S's, D's and F's come in under it as their first marks do. A mark comes along its
 * bar from the left and is in its socket, in the middle, as its cut is due:
 * <ul>
 * <li>its key pressed then: caught, a burst there; a cut;</li>
 * <li>its key pressed with it on the bar and not yet there: crossed out, grey, it goes on by (missed, whatever is pressed
 * after); OMORI's buzzer;</li>
 * <li>no key: grey and hollow as it leaves the middle (missed).</li>
 * </ul>
 * Over them, a pip for each mark that may still be missed (a tenth of them all: the last one gone, it is over). The last
 * mark is all four at once: a bar down all of them, each key's part lit as it is pressed.
 * <p>
 * Its keys are taken as they are pressed, to the millisecond (the keys themselves: whatever the game has on them does
 * nothing meanwhile); how each mark went is told to the server as it is known (network/HappyStepPayload).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class FrenzyBar {

    private static final ResourceLocation LAYER_ID = OmoriSprites.rl("frenzy_bar");
    /** textures/gui/mouse.png (client/SkillTargeting's): the mouse with its left button lit, 11 x 15, the first of two. */
    private static final ResourceLocation MOUSE = OmoriSprites.rl("textures/gui/mouse.png");
    private static final int MOUSE_W = 11, MOUSE_H = 15, MOUSE_TEX_W = 23;
    /** A bar (the screen's units); how far down the screen the lowest one's foot is (of its height, and that much more). */
    private static final int WIDTH = 208, LANE_H = 16;
    private static final float DOWN = 0.8F;
    private static final int FOOT = 36;
    /** How fast its marks go (the screen's units a tick): from a bar's left end to its middle in {@link FrenzyChart#AHEAD} ticks. */
    private static final float SPEED = WIDTH / 2F / FrenzyChart.AHEAD;
    /** A mark's lozenge, the last one's and the socket's: from their middle to their points. */
    private static final int MARK = 4, LAST_MARK = 6, SOCKET = 6;
    /** How long a caught mark's burst lasts, how long a missed one shakes, how long a bar takes to come in, and how long they stay and take to go once it is over (ticks). */
    private static final float BURST = 5, SHAKES = 4, COMES = 6, STAYS = 9, GOES = 5;
    /** ECSTATIC's: its yellow, its pink; each bar's own, from the one to the other; what is missed; a bar's middle and its line. */
    private static final int YELLOW = 0xFFE552, PINK = 0xFF5ACD, WHITE = 0xFFFFFF, GREY = 0x7C7C7C, MIDDLE = 0x3A1433, LINE = 0x7A2F66;
    private static final int[] LANE = {0xFFF27A, 0xFFCF45, 0xFF9670, 0xFF62C4};
    private static final String[] KEYS = {"A", "S", "D", "F"};
    private static final int[] KEY_CODES = {GLFW.GLFW_KEY_A, GLFW.GLFW_KEY_S, GLFW.GLFW_KEY_D, GLFW.GLFW_KEY_F};

    /** This client's player's own FRENZY, as it keeps it up; null: none now. */
    @Nullable
    private static FrenzyChart.Judge judge;
    /** When it began (Util.getMillis: client/HappyClient's own clock of it); when each key was last pressed; when it was over (0: not yet). */
    private static long start, over;
    private static final long[] pressedAt = new long[FrenzyChart.LANES];
    /** Which marks the server has been told of. */
    private static boolean[] told = new boolean[0];
    /** For tests: where its bars were last drawn (x, y, width, height), and when. */
    private static final int[] DRAWN = new int[4];
    private static long drawnAt;

    private FrenzyBar() {
    }

    /** This client's player's own FRENZY drives its target on from then (Util.getMillis). */
    static void begin(long then) {
        judge = new FrenzyChart.Judge();
        told = new boolean[FrenzyChart.count()];
        for (int i = 0; i < FrenzyChart.FREE; i++) {
            told[i] = true;
        }
        start = then;
        over = 0;
        java.util.Arrays.fill(pressedAt, 0);
    }

    /** It is over (its last cut, its slip, its target gone): its bars go. */
    static void end() {
        if (judge != null && over == 0) {
            over = Util.getMillis();
        }
    }

    /** Whether its keys are its marks' now. */
    static boolean playing() {
        return judge != null && over == 0;
    }

    private static float time() {
        return (Util.getMillis() - start) / 50F;
    }

    // ---------------------------------------------------------------- its keys

    @SubscribeEvent
    public static void onMouse(InputEvent.MouseButton.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (playing() && event.getAction() == GLFW.GLFW_PRESS && mc.screen == null && mc.options.keyAttack.matchesMouse(event.getButton())) {
            press(0);
        }
    }

    @SubscribeEvent
    public static void onKey(InputEvent.Key event) {
        Minecraft mc = Minecraft.getInstance();
        if (!playing() || event.getAction() != GLFW.GLFW_PRESS || mc.screen != null) {
            return;
        }
        for (int lane = 0; lane < KEY_CODES.length; lane++) {
            if (event.getKey() == KEY_CODES[lane]) {
                press(lane);
                return;
            }
        }
        if (mc.options.keyAttack.matches(event.getKey(), event.getScanCode())) {
            press(0);
        }
    }

    /** Whatever the game has on its marks' keys (walking, swapping hands...) does nothing meanwhile: their presses are gone before the game looks. */
    @SubscribeEvent
    public static void onClientTickBegins(ClientTickEvent.Pre event) {
        if (!playing()) {
            return;
        }
        for (KeyMapping mapping : Minecraft.getInstance().options.keyMappings) {
            InputConstants.Key key = mapping.getKey();
            if (key.getType() != InputConstants.Type.KEYSYM) {
                continue;
            }
            for (int code : KEY_CODES) {
                if (key.getValue() == code) {
                    while (mapping.consumeClick()) {
                        // (Taken.)
                    }
                }
            }
        }
    }

    /** That bar's key pressed now. */
    private static void press(int lane) {
        FrenzyChart.Judge now = judge;
        if (now == null || over != 0 || now.failed() || now.done()) {
            return;
        }
        float t = time();
        now.pass(t);
        // (A bar that is not there yet has no key.)
        if (lane < FrenzyChart.lanes(t, FrenzyChart.AHEAD)) {
            pressedAt[lane] = Util.getMillis();
            int mark = now.press(lane, t);
            if (mark >= 0 && now.verdict(mark) != FrenzyChart.HIT) {
                SkillWheelScreen.play(ModSounds.MENU_BUZZER.value());
            }
        }
        tell(now);
    }

    /** The server told of every mark judged since it was last told. */
    private static void tell(FrenzyChart.Judge now) {
        for (int i = FrenzyChart.FREE; i < told.length; i++) {
            if (!told[i] && now.verdict(i) != FrenzyChart.PENDING) {
                told[i] = true;
                PacketDistributor.sendToServer(new HappyStepPayload(HappyStepPayload.NOTE, i, now.verdict(i) == FrenzyChart.HIT ? 1 : 0));
            }
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        FrenzyChart.Judge now = judge;
        if (now == null) {
            return;
        }
        if (Minecraft.getInstance().player == null) {
            judge = null;
            return;
        }
        if (over == 0) {
            // (Whether its bars are drawn or not: its screen's things hidden.)
            now.pass(time());
            tell(now);
        } else if (Util.getMillis() - over > (STAYS + GOES) * 50) {
            judge = null;
        }
    }

    // ---------------------------------------------------------------- the bars

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerBelow(VanillaGuiLayers.CHAT, LAYER_ID, FrenzyBar::render);
    }

    /** How much of that bar is there {@code t} ticks in: coming in a little before its first mark comes onto it. */
    private static float there(int lane, float t) {
        return lane == 0 ? 1 : FollowUpMotion.ease((t - (FrenzyChart.LANE_FROM[lane] - FrenzyChart.AHEAD - COMES - 2)) / COMES);
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        FrenzyChart.Judge now = judge;
        Minecraft mc = Minecraft.getInstance();
        if (now == null || mc.player == null) {
            return;
        }
        // (Over: as it was at that moment, going.)
        float t = over == 0 ? time() : (over - start) / 50F, since = over == 0 ? 0 : (Util.getMillis() - over) / 50F;
        if (over == 0) {
            now.pass(t);
            tell(now);
        }
        float shown = Mth.clamp(Math.min(t / 2F, 1 - (since - STAYS) / GOES), 0, 1);
        if (shown <= 0.02F) {
            return;
        }
        List<FrenzyChart.Mark> marks = FrenzyChart.marks();
        // Its bars, the first on top: each as high as it is there.
        float[] high = new float[FrenzyChart.LANES];
        float all = 0;
        for (int lane = 0; lane < FrenzyChart.LANES; lane++) {
            high[lane] = there(lane, t) * LANE_H;
            all += high[lane];
        }
        int x = (graphics.guiWidth() - WIDTH) / 2, cx = graphics.guiWidth() / 2;
        int foot = Math.min(graphics.guiHeight() - 4, Math.round(graphics.guiHeight() * DOWN) + FOOT), top = foot - Math.round(all);
        DRAWN[0] = x;
        DRAWN[1] = top;
        DRAWN[2] = WIDTH;
        DRAWN[3] = foot - top;
        drawnAt = Util.getMillis();
        RenderSystem.enableBlend();
        // (It slipped: all of it shaken a moment, and grey.)
        boolean lost = now.failed();
        int shake = lost && over != 0 && since < 6 ? Math.round(Mth.sin(since * 3.1F) * 2 * (1 - since / 6)) : 0;
        graphics.pose().pushPose();
        graphics.pose().translate(shake, 0, 0);
        // How many marks may still be missed: a pip each, over its bars' right end.
        int most = FrenzyChart.mostMissed(), missed = Math.min(most, now.missed());
        for (int i = 0; i < most; i++) {
            int px = x + WIDTH - 4 - i * 7, py = top - 6;
            diamond(graphics, px, py, 3, argb(0, shown));
            diamond(graphics, px, py, 2, argb(i < most - missed ? (lost ? GREY : YELLOW) : 0x3C3C3C, shown));
        }
        float y = top;
        int[] middle = new int[FrenzyChart.LANES];
        for (int lane = 0; lane < FrenzyChart.LANES; lane++) {
            int y0 = Math.round(y), y1 = Math.round(y + high[lane]);
            y += high[lane];
            middle[lane] = (y0 + y1) / 2;
            if (y1 - y0 < 4) {
                continue;
            }
            float in = shown * Mth.clamp(high[lane] / LANE_H, 0, 1);
            int colour = lost ? GREY : LANE[lane], cy = middle[lane];
            boolean open = over == 0 && now.open(lane, t);
            float lit = open ? 1 : 0.55F;
            boolean pressed = Util.getMillis() - pressedAt[lane] < 90;
            // Its key before it: the mouse with its left button lit and an A (the first), or its letter; bright while a
            // press would be a mark's, pressed in a moment as its player presses it.
            int tab = (lane == 0 ? MOUSE_W + 5 : 0) + 14;
            box(graphics, x - tab + 1, y0, tab, y1 - y0 + (lane < FrenzyChart.LANES - 1 && high[lane + 1] >= 4 ? 1 : 0), colour, in);
            if (y1 - y0 >= LANE_H - 1) {
                int push = pressed ? 1 : 0;
                if (lane == 0) {
                    graphics.setColor(lit, lit, lit, in);
                    graphics.blit(MOUSE, x - tab + 4, cy - MOUSE_H / 2 + push, 0, 0, MOUSE_W, MOUSE_H, MOUSE_TEX_W, MOUSE_H);
                    graphics.setColor(1, 1, 1, 1);
                }
                int letter = argb(open ? WHITE : colour, in * (open ? 1 : 0.8F));
                graphics.drawString(mc.font, KEYS[lane], x - 10 + (6 - mc.font.width(KEYS[lane])) / 2, cy - 4 + push, letter, false);
            }
            // The bar; its middle, where a press is a mark's, lighter; the socket its marks are caught in.
            box(graphics, x, y0, WIDTH, y1 - y0 + (lane < FrenzyChart.LANES - 1 && high[lane + 1] >= 4 ? 1 : 0), colour, in);
            int half = Math.round(FrenzyChart.WINDOW * SPEED);
            graphics.fill(cx - half, y0 + 1, cx + half + 1, y1, argb(lost ? 0x242424 : MIDDLE, in));
            graphics.fill(cx, y0 + 1, cx + 1, y1, argb(lost ? 0x4A4A4A : LINE, in));
            if (y1 - y0 < LANE_H - 1) {
                continue;
            }
            hollow(graphics, cx, cy, SOCKET, argb(colour, in), argb(pressed ? colour : lost ? 0x242424 : MIDDLE, in));
            graphics.enableScissor(x + 1 + shake, y0 + 1, x + WIDTH - 1 + shake, y1);
            // Its marks, the later ones under the sooner.
            for (int i = marks.size() - 1; i >= 0; i--) {
                if (marks.get(i).lane() == lane) {
                    mark(graphics, now, i, t, cx, cy, colour, in);
                }
            }
            graphics.disableScissor();
        }
        // The last of them, all at once: a bar down all its bars, each key's part lit as it is pressed.
        int last = FrenzyChart.chord();
        float at = (t - marks.get(last).at()) * SPEED;
        if (Math.abs(at) <= WIDTH / 2F + LAST_MARK + 2 && all >= LANE_H * FrenzyChart.LANES - 2) {
            chord(graphics, now, last, t, at, cx, x + shake, top, foot, middle, shown, lost);
        }
        graphics.pose().popPose();
        RenderSystem.disableBlend();
    }

    /** One mark as it is now, on its bar. */
    private static void mark(GuiGraphics graphics, FrenzyChart.Judge now, int index, float t, int cx, int cy, int colour, float shown) {
        FrenzyChart.Mark mark = FrenzyChart.marks().get(index);
        int verdict = now.verdict(index);
        float at = (t - mark.at()) * SPEED;
        if (verdict == FrenzyChart.HIT && t >= now.judged(index)) {
            // Caught where it was as its key came: a burst there, growing and going.
            float burst = (t - now.judged(index)) / BURST;
            if (burst >= 1) {
                return;
            }
            float where = (now.judged(index) - mark.at()) * SPEED, alpha = shown * (1 - burst) * (1 - burst);
            graphics.pose().pushPose();
            graphics.pose().translate(cx + where, cy, 0);
            ring(graphics, MARK + 1 + Math.round(burst * 6), argb(burst < 0.5F ? WHITE : PINK, alpha));
            if (burst < 0.4F) {
                diamond(graphics, 0, 0, MARK, argb(WHITE, alpha));
            }
            graphics.pose().popPose();
            return;
        }
        if (Math.abs(at) > WIDTH / 2F + LAST_MARK + 2) {
            return;
        }
        float shake = 0;
        if (verdict == FrenzyChart.EARLY || verdict == FrenzyChart.LATE) {
            float since = t - now.judged(index);
            shake = since < SHAKES ? Mth.sin(since * 4.2F) * 1.5F * (1 - since / SHAKES) : 0;
        }
        graphics.pose().pushPose();
        graphics.pose().translate(cx + at, cy + shake, 0);
        switch (verdict) {
            case FrenzyChart.EARLY -> {
                // Its key pressed too soon: grey, crossed out.
                diamond(graphics, 0, 0, MARK + 1, argb(0, shown));
                diamond(graphics, 0, 0, MARK, argb(GREY, shown));
                cross(graphics, MARK - 1, argb(0, shown));
            }
            case FrenzyChart.LATE -> {
                // No key for it: grey, hollow.
                diamond(graphics, 0, 0, MARK + 1, argb(0, shown));
                hollow(graphics, 0, 0, MARK, argb(GREY, shown), argb(0, shown));
            }
            default -> {
                diamond(graphics, 0, 0, MARK + 1, argb(0, shown));
                diamond(graphics, 0, 0, MARK, argb(colour, shown));
                diamond(graphics, 0, 0, MARK - 3, argb(WHITE, shown));
            }
        }
        graphics.pose().popPose();
    }

    /** The last mark: a bar down all its bars, a lozenge on each. */
    private static void chord(GuiGraphics graphics, FrenzyChart.Judge now, int index, float t, float at, int cx, int x, int top, int foot, int[] middle,
                              float shown, boolean lost) {
        int verdict = now.verdict(index);
        float alpha = shown;
        if (verdict == FrenzyChart.HIT) {
            float burst = (t - now.judged(index)) / (BURST * 1.6F);
            if (burst >= 1) {
                return;
            }
            at = (now.judged(index) - FrenzyChart.marks().get(index).at()) * SPEED;
            alpha *= (1 - burst) * (1 - burst);
        }
        boolean missed = verdict == FrenzyChart.EARLY || verdict == FrenzyChart.LATE;
        graphics.enableScissor(x + 1, top + 1, x + WIDTH - 1, foot);
        int bx = cx + Math.round(at);
        graphics.fill(bx - 2, top + 2, bx + 3, foot - 1, argb(0, alpha));
        graphics.fill(bx - 1, top + 2, bx + 2, foot - 1, argb(missed || lost ? GREY : WHITE, alpha));
        for (int lane = 0; lane < FrenzyChart.LANES; lane++) {
            boolean pressed = verdict == FrenzyChart.HIT || now.chordPressed(lane);
            diamond(graphics, bx, middle[lane], LAST_MARK + 1, argb(0, alpha));
            diamond(graphics, bx, middle[lane], LAST_MARK, argb(missed || lost ? GREY : pressed ? WHITE : LANE[lane], alpha));
            if (!pressed && !missed) {
                hollow(graphics, bx, middle[lane], LAST_MARK - 2, argb(0, alpha), argb(WHITE, alpha));
            }
        }
        graphics.disableScissor();
    }

    /** One of OMORI's boxes (client/SkillWheelScreen#box), its line that colour, that much of it shown. */
    private static void box(GuiGraphics graphics, int x, int y, int w, int h, int line, float shown) {
        graphics.fill(x, y, x + w, y + h, argb(line, shown));
        graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, argb(0, shown));
    }

    private static int argb(int rgb, float alpha) {
        return Math.round(255 * Mth.clamp(alpha, 0, 1)) << 24 | rgb & 0xFFFFFF;
    }

    /** A lozenge about that point, that far to its points. */
    private static void diamond(GuiGraphics graphics, int cx, int cy, int size, int colour) {
        for (int dy = -size; dy <= size; dy++) {
            int wide = size - Math.abs(dy);
            graphics.fill(cx - wide, cy + dy, cx + wide + 1, cy + dy + 1, colour);
        }
    }

    /** A lozenge's line, a pixel thick, filled within with another colour. */
    private static void hollow(GuiGraphics graphics, int cx, int cy, int size, int line, int within) {
        diamond(graphics, cx, cy, size, line);
        diamond(graphics, cx, cy, size - 1, within);
    }

    /** A lozenge's line alone about where things are drawn now (a burst's ring). */
    private static void ring(GuiGraphics graphics, int size, int colour) {
        for (int dy = -size; dy <= size; dy++) {
            int wide = size - Math.abs(dy);
            if (wide == 0) {
                graphics.fill(0, dy, 1, dy + 1, colour);
            } else {
                graphics.fill(-wide, dy, -wide + 1, dy + 1, colour);
                graphics.fill(wide, dy, wide + 1, dy + 1, colour);
            }
        }
    }

    /** A cross about where things are drawn now, that far to its ends. */
    private static void cross(GuiGraphics graphics, int size, int colour) {
        for (int d = -size; d <= size; d++) {
            graphics.fill(d, d, d + 1, d + 1, colour);
            graphics.fill(d, -d, d + 1, -d + 1, colour);
        }
    }

    // ---------------------------------------------------------------- for tests

    /** For tests: this client's player's own FRENZY as it has kept it up so far, or null. */
    @Nullable
    public static FrenzyChart.Judge judgeForTests() {
        return judge;
    }

    /** For tests: how far into it its clock is (ticks), or -1. */
    public static float timeForTests() {
        return judge == null || over != 0 ? -1 : time();
    }

    /** For tests: that bar's key pressed now (0: its click and A; then S, D, F). */
    public static void pressForTests(int lane) {
        press(lane);
    }

    /** For tests: where its bars were drawn in the last moments (x, y, width, height: the screen's units), or null. */
    @Nullable
    public static int[] drawnForTests() {
        return drawnAt > 0 && Util.getMillis() - drawnAt < 300 ? DRAWN.clone() : null;
    }
}
