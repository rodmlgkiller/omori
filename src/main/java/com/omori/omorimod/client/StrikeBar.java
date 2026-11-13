package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.followup.StrikeTiming;
import com.omori.omorimod.network.StrikeTimingPayload;
import com.omori.omorimod.skill.SkillEffects;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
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

/**
 * The bar this client's player times its FINAL STRIKE's cuts on (followup/StrikeTiming; the user's: "mientras dure habra
 * una barra central que no tape la animacion en la que vendran deslizandose de izquierda a derecha marcas ... estara hecho
 * estilo omori con indicacion de click izquierdo del raton como el que tiene a la hora de usar skills a objetivos").
 * <p>
 * One of OMORI's boxes (black, a white line round it) across the lower part of the screen, under the two of them as its
 * FINAL STRIKE's camera has them; a mark for each cut comes along it from the left, a white lozenge, and is in its middle,
 * in the socket there, as that cut falls (the last one's, the big slash, is bigger); over its middle, in a box of its
 * own, the mouse with its left button lit that picking a skill's target has (client/SkillTargeting), bright while a click
 * would be a cut's.
 * <ul>
 * <li>A click as a mark is in the middle (the lighter stretch of the bar): caught, it bursts there.</li>
 * <li>A click too soon: the mark coming is crossed out, grey, and goes on by as it is (its cut is mistimed whatever is
 * clicked after); OMORI's buzzer is heard.</li>
 * <li>No click: the mark goes grey and hollow as it leaves the middle, and goes on by.</li>
 * </ul>
 * Its clicks are its attack key's (the left mouse button, unless its player has it elsewhere), taken as they are pressed,
 * to the millisecond, not as the game's ticks get to them; they do nothing else meanwhile (client/FollowUpClient#locked).
 * How each cut went is told to the server as it is known (network/StrikeTimingPayload).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class StrikeBar {

    private static final ResourceLocation LAYER_ID = OmoriSprites.rl("strike_bar");
    /** textures/gui/mouse.png (client/SkillTargeting's): the mouse with its left button lit, 11 x 15, the first of two. */
    private static final ResourceLocation MOUSE = OmoriSprites.rl("textures/gui/mouse.png");
    private static final int MOUSE_W = 11, MOUSE_H = 15, MOUSE_TEX_W = 23;
    /** The bar (the screen's units), and how far down the screen its top is (of its height). */
    private static final int WIDTH = 208, HEIGHT = 20;
    private static final float DOWN = 0.8F;
    /** How fast its marks go (the screen's units a tick): from its left end to its middle in about a second. */
    private static final float SPEED = 5;
    /** A mark's lozenge, the last cut's and the socket's: from their middle to their points. */
    private static final int MARK = 4, LAST_MARK = 6, SOCKET = 7;
    /** How long a caught mark's burst lasts, how long a mistimed one shakes, how long the bar stays after its last cut and how long it takes to go (ticks). */
    private static final float BURST = 5, SHAKES = 4, STAYS = 7, GOES = 4;
    private static final int WHITE = 0xFFFFFF, GREY = 0x7C7C7C, MIDDLE = 0x2C2C2C, LINE = 0x5A5A5A;

    /** This client's player's own FINAL STRIKE, as it times it; null: none now. */
    @Nullable
    private static StrikeTiming timing;
    /** When it began (Util.getMillis: client/FollowUpClient's own clock of it), and when its player last clicked. */
    private static long start, clicked;
    /** For tests: where the bar was last drawn (x, y, width, height), and when. */
    private static final int[] DRAWN = new int[4];
    private static long drawnAt;

    private StrikeBar() {
    }

    /** This client's player's own FINAL STRIKE has begun (then: Util.getMillis). */
    static void begin(long then) {
        timing = new StrikeTiming(SkillEffects.finalStrikeCuts());
        start = then;
        clicked = 0;
    }

    /** It is over before its time (its target gone): no bar. */
    static void end() {
        timing = null;
    }

    private static float time() {
        return (Util.getMillis() - start) / 50F;
    }

    // ---------------------------------------------------------------- its clicks

    @SubscribeEvent
    public static void onMouse(InputEvent.MouseButton.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (timing != null && event.getAction() == GLFW.GLFW_PRESS && mc.screen == null && mc.options.keyAttack.matchesMouse(event.getButton())) {
            click();
        }
    }

    @SubscribeEvent
    public static void onKey(InputEvent.Key event) {
        Minecraft mc = Minecraft.getInstance();
        if (timing != null && event.getAction() == GLFW.GLFW_PRESS && mc.screen == null && mc.options.keyAttack.matches(event.getKey(), event.getScanCode())) {
            click();
        }
    }

    /** Its attack key pressed now. */
    private static void click() {
        StrikeTiming now = timing;
        if (now == null) {
            return;
        }
        float t = time();
        passed(now, t);
        int cut = now.click(t);
        if (cut < 0) {
            return;
        }
        clicked = Util.getMillis();
        boolean hit = now.verdict(cut) == StrikeTiming.HIT;
        PacketDistributor.sendToServer(new StrikeTimingPayload(cut, hit));
        if (!hit) {
            SkillWheelScreen.play(ModSounds.MENU_BUZZER.value());
        }
    }

    /** Time gone by: the cuts nobody clicked for are mistimed, and the server told so. */
    private static void passed(StrikeTiming now, float t) {
        int first = now.pass(t);
        for (int cut = first; first >= 0 && cut < now.next(); cut++) {
            PacketDistributor.sendToServer(new StrikeTimingPayload(cut, false));
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        StrikeTiming now = timing;
        if (now == null) {
            return;
        }
        if (Minecraft.getInstance().player == null) {
            timing = null;
            return;
        }
        // (Whether its bar is drawn or not: its screen's things hidden.)
        float t = time();
        passed(now, t);
        if (t >= over(now) + GOES) {
            timing = null;
        }
    }

    /** When its bar begins to go: a while after its last cut's window. */
    private static float over(StrikeTiming now) {
        return now.cut(now.count() - 1) + StrikeTiming.WINDOW + STAYS;
    }

    // ---------------------------------------------------------------- the bar

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerBelow(VanillaGuiLayers.CHAT, LAYER_ID, StrikeBar::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        StrikeTiming now = timing;
        Minecraft mc = Minecraft.getInstance();
        if (now == null || mc.player == null) {
            return;
        }
        float t = time();
        passed(now, t);
        float shown = Mth.clamp(Math.min(t / 2F, 1 - (t - over(now)) / GOES), 0, 1);
        if (shown <= 0.02F) {
            return;
        }
        int x = (graphics.guiWidth() - WIDTH) / 2, y = Math.round(graphics.guiHeight() * DOWN), cx = graphics.guiWidth() / 2, cy = y + HEIGHT / 2;
        DRAWN[0] = x;
        DRAWN[1] = y;
        DRAWN[2] = WIDTH;
        DRAWN[3] = HEIGHT;
        drawnAt = Util.getMillis();
        RenderSystem.enableBlend();
        boolean open = now.open(t);
        // Over its middle, the mouse with its left button lit, in a box of its own: bright while a click would be a cut's,
        // pressed down a moment as its player clicks.
        int tabW = MOUSE_W + 8, tabH = MOUSE_H + 6;
        box(graphics, cx - tabW / 2, y - tabH + 1, tabW, tabH, shown);
        float lit = open ? 1 : 0.5F;
        int pressed = Util.getMillis() - clicked < 90 ? 1 : 0;
        graphics.setColor(lit, lit, lit, shown);
        graphics.blit(MOUSE, cx - MOUSE_W / 2, y - tabH + 4 + pressed, 0, 0, MOUSE_W, MOUSE_H, MOUSE_TEX_W, MOUSE_H);
        graphics.setColor(1, 1, 1, 1);
        // The bar; its middle, where a click is a cut's, lighter; the socket its marks are caught in.
        box(graphics, x, y, WIDTH, HEIGHT, shown);
        int half = Math.round(StrikeTiming.WINDOW * SPEED);
        graphics.fill(cx - half, y + 1, cx + half + 1, y + HEIGHT - 1, argb(MIDDLE, shown));
        graphics.fill(cx, y + 1, cx + 1, y + HEIGHT - 1, argb(LINE, shown));
        // (Caught just now: the socket lit.)
        int last = now.next() - 1;
        float since = last >= 0 && now.verdict(last) == StrikeTiming.HIT ? t - now.judged(last) : Float.MAX_VALUE;
        hollow(graphics, cx, cy, SOCKET, argb(WHITE, shown), argb(since < 1.5F ? WHITE : since < 3 ? 0x9A9A9A : since < 4.5F ? 0x565656 : MIDDLE, shown));
        graphics.enableScissor(x + 1, y + 1, x + WIDTH - 1, y + HEIGHT - 1);
        // Its marks, the later ones under the sooner.
        for (int i = now.count() - 1; i >= 0; i--) {
            mark(graphics, now, i, t, cx, cy, shown);
        }
        graphics.disableScissor();
        RenderSystem.disableBlend();
    }

    /** One cut's mark as it is now. */
    private static void mark(GuiGraphics graphics, StrikeTiming now, int cut, float t, int cx, int cy, float shown) {
        int size = cut == now.count() - 1 ? LAST_MARK : MARK, verdict = now.verdict(cut);
        float at = (t - now.cut(cut)) * SPEED;
        // (A free one: caught by itself as it falls; a mark as any other until then.)
        if (verdict == StrikeTiming.HIT && t >= now.judged(cut)) {
            // Caught where it was as its click came: a burst there, growing and going.
            float burst = (t - now.judged(cut)) / BURST;
            if (burst >= 1) {
                return;
            }
            float where = now.off(cut) * SPEED, alpha = shown * (1 - burst) * (1 - burst);
            graphics.pose().pushPose();
            graphics.pose().translate(cx + where, cy, 0);
            ring(graphics, size + 1 + Math.round(burst * 7), argb(WHITE, alpha));
            if (burst < 0.4F) {
                diamond(graphics, 0, 0, size, argb(WHITE, alpha));
            }
            graphics.pose().popPose();
            return;
        }
        if (Math.abs(at) > WIDTH / 2F + LAST_MARK + 2) {
            return;
        }
        float shake = 0;
        if (verdict == StrikeTiming.EARLY || verdict == StrikeTiming.LATE) {
            float since = t - now.judged(cut);
            shake = since < SHAKES ? Mth.sin(since * 4.2F) * 1.5F * (1 - since / SHAKES) : 0;
        }
        graphics.pose().pushPose();
        graphics.pose().translate(cx + at, cy + shake, 0);
        switch (verdict) {
            case StrikeTiming.EARLY -> {
                // Clicked for too soon: grey, crossed out.
                diamond(graphics, 0, 0, size + 1, argb(0, shown));
                diamond(graphics, 0, 0, size, argb(GREY, shown));
                cross(graphics, size - 1, argb(0, shown));
            }
            case StrikeTiming.LATE -> {
                // Nobody clicked for it: grey, hollow.
                diamond(graphics, 0, 0, size + 1, argb(0, shown));
                hollow(graphics, 0, 0, size, argb(GREY, shown), argb(0, shown));
            }
            default -> {
                diamond(graphics, 0, 0, size + 1, argb(0, shown));
                diamond(graphics, 0, 0, size, argb(WHITE, shown));
                if (cut == now.count() - 1) {
                    // (The big slash's: a mark within its mark.)
                    hollow(graphics, 0, 0, size - 2, argb(0, shown), argb(WHITE, shown));
                }
            }
        }
        graphics.pose().popPose();
    }

    /** One of OMORI's boxes (client/SkillWheelScreen#box), that much of it shown. */
    private static void box(GuiGraphics graphics, int x, int y, int w, int h, float shown) {
        graphics.fill(x, y, x + w, y + h, argb(WHITE, shown));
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

    /** For tests: this client's player's own FINAL STRIKE as it has timed it so far, or null. */
    @Nullable
    public static StrikeTiming timingForTests() {
        return timing;
    }

    /** For tests: how far into it its clock is (ticks), or -1. */
    public static float timeForTests() {
        return timing == null ? -1 : time();
    }

    /** For tests: its attack key pressed now. */
    public static void clickForTests() {
        click();
    }

    /** For tests: where its bar was drawn in the last moments (x, y, width, height: the screen's units), or null. */
    @Nullable
    public static int[] drawnForTests() {
        return drawnAt > 0 && Util.getMillis() - drawnAt < 300 ? DRAWN.clone() : null;
    }
}
