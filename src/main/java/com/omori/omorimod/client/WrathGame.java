package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.abyss.TheAbyss;
import com.omori.omorimod.followup.AngryFollowUps;
import com.omori.omorimod.network.AngryStepPayload;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * TERMINATE's charge on its own player's screen (followup/AngryFollowUps; the user's): its screen goes dark, quickly, to
 * seven tenths; in its middle a heart, OMORI's own (the one that says its "did not succumb" is there: client/PlotArmorClient),
 * bigger than that one and the same size whatever the size its player has its screen's things at (it is measured in the
 * window's own pixels, by its height: {@link #unit}); at its top, in bright red, its "Wrath Damage multiplier", x1.0 at
 * first.
 * <p>
 * A red line comes, turning about its own middle, long enough to go off its screen both ways, until its player clicks:
 * its attack key stops it, with a flash and a sound, and leaves it there in dark maroon; and the next one comes at once,
 * one at a time, with nothing between them (the user's: "tendran rango hasta salirse de la pantalla por ambas direcciones
 * y en vez de acomularse solo saldra una cuando la anterior sea fijada sin cooldown entre si"). Stopped where
 * any of it is on the heart, it adds to its wrath: {@link AngryFollowUps#LINE_MOST} right through the heart's middle,
 * down to {@link AngryFollowUps#LINE_LEAST} by its very edge; clear of it, nothing. What its OMORI takes meanwhile adds to
 * it too (the server's count: {@link #hurt}). Each thing added shows under its total for a moment. The more wrath, the
 * redder its screen, the more its heart beats and all of it shakes. It ends after ten seconds, or as its use key is
 * pressed ({@link #release}); what the server keeps of it from then is shown small, under its ENERGY bar, until it is used.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class WrathGame {

    private static final ResourceLocation SHADE_ID = OmoriSprites.rl("wrath_shade"), LAYER_ID = OmoriSprites.rl("wrath_game");
    private static final ResourceLocation HEART = OmoriSprites.rl("textures/gui/plot_armor.png");
    /** The heart's picture (the first of plot_armor.png's four): which of its pixels are there, row by row; its middle; how far its edge is from that at most. */
    private static final int[] HEART_ROWS = {0b001101100, 0b011111110, 0b111111111, 0b111111111, 0b011111110, 0b001111100, 0b000111000, 0b000010000};
    static final float MIDDLE_X = 4.5F, MIDDLE_Y = 3.5F, EDGE = 4.6F;
    /** How dark its screen goes, and how quickly (ms); how long all of it takes to go as it ends. */
    private static final float DARK = 0.7F;
    private static final long DARKENS = 380, GOES = 320;
    /**
     * Its lines (in the heart's own pixels): how far from the heart's middle theirs are; how fast they turn (turns a
     * second), as its charge begins and as it ends. (Each as long as it takes to go off the screen both ways.)
     */
    private static final float NEAREST = 8, FURTHEST = 19, SLOWEST = 0.42F, FASTEST = 0.78F;
    /** Those stopped that are still drawn: the last this many (each fainter the more have been stopped since). */
    private static final int KEPT = 70;
    /** A line stopped: how long its flash lasts, how long what it added shows under the total (ms). */
    private static final long FLASH = 110, SHOWS = 1300;
    private static final int RED = 0xFF2A2A, HOT = 0xFFD2B4, MAROON = 0x6A0D18, DULL = 0x3A1218, VALUE = 0xFF1E1E;

    /** One of its lines: which, since when, where its middle is (the heart's pixels, from its middle), how it turns; stopped: when, how, and what it added. */
    private static final class Line {
        final int index;
        final long born;
        final float x, y, from, speed;
        long stopped;
        float angle, added;
        boolean touched;

        Line(int index, long born, float x, float y, float from, float speed) {
            this.index = index;
            this.born = born;
            this.x = x;
            this.y = y;
            this.from = from;
            this.speed = speed;
        }

        float angle(long now) {
            return stopped != 0 ? angle : from + speed * (now - born) / 1000F * Mth.TWO_PI;
        }
    }

    private record Added(String text, long at, boolean hurt) {
    }

    /** Whether its charge is going on; when it began and when it ended (Util.getMillis; 0: not yet). */
    private static boolean on;
    private static long start, ended;
    private static final List<Line> LINES = new ArrayList<>();
    private static final List<Added> ADDED = new ArrayList<>();
    private static int spawned;
    private static Random random = new Random();
    /** What its lines have added, and what it has taken has (the server's own count of that). */
    private static float lineSum, hurtSum;
    /** Its wrath kept after its charge: how much, until when (Util.getMillis; 0: none). */
    private static float kept;
    private static long keptUntil;
    private static long lastBeat;
    /** For tests: what the last line stopped added (-1: none stopped yet), how big a pixel of its heart was last drawn (the window's pixels), and when. */
    private static float lastAdded = -1;
    private static int drawnUnit;
    private static long drawnAt;

    private WrathGame() {
    }

    // ---------------------------------------------------------------- its charge, begun and ended

    /** This client's player's own TERMINATE's charge has begun (then: Util.getMillis). */
    static void begin(long then) {
        on = true;
        start = then;
        ended = 0;
        LINES.clear();
        ADDED.clear();
        spawned = 0;
        lineSum = hurtSum = 0;
        kept = 0;
        keptUntil = 0;
        lastAdded = -1;
        random = new Random(then);
        lastBeat = 0;
        play("angry.ringing", 0.55F, 1);
    }

    /** Its charge is over: the server keeps its wrath ({@code wrath}) for that long (ticks). */
    static void primed(float wrath, int ticks) {
        finish();
        kept = wrath;
        keptUntil = Util.getMillis() + ticks * 50L;
    }

    /** Nothing of it any more (its wrath used, or gone). */
    static void over() {
        finish();
        kept = 0;
        keptUntil = 0;
    }

    private static void finish() {
        if (on) {
            on = false;
            ended = Util.getMillis();
        }
    }

    /** Whether this client's player is in its charge now (its attack and use keys are its lines' and its end's). */
    public static boolean charging() {
        return on;
    }

    /** Its wrath as its own client counts it (its lines' as they are stopped, what it took as the server says). */
    public static float wrath() {
        return on || ended != 0 && Util.getMillis() - ended < GOES ? 1 + lineSum + hurtSum : kept > 0 && Util.getMillis() < keptUntil ? kept : 1;
    }

    /** How much of its wrath shows on its own screen (0 to 1). */
    static float fury() {
        return AngryMotion.fury(wrath());
    }

    /** The server's count of what its wrath has from what it took (all of it so far). */
    static void hurt(float sum) {
        if (!on) {
            return;
        }
        float more = sum - hurtSum;
        hurtSum = sum;
        if (more > 0.0005F) {
            ADDED.add(new Added(String.format(Locale.ROOT, "+%.2f", more), Util.getMillis(), true));
        }
    }

    private static float time() {
        return (Util.getMillis() - start) / 50F;
    }

    private static void play(String name, float volume, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(TheAbyss.sound(name), pitch, volume));
    }

    // ---------------------------------------------------------------- its lines

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            on = false;
            ended = 0;
            kept = 0;
            return;
        }
        long now = Util.getMillis();
        ADDED.removeIf(added -> now - added.at > SHOWS);
        if (!on) {
            return;
        }
        float t = time();
        if (t >= AngryFollowUps.GUARD_TICKS + 6) {
            // (The server's word of its end has not come: over all the same.)
            finish();
            return;
        }
        // (Its first line; each one after it comes as the one before it is stopped: stop.)
        if (spawned == 0 && t >= AngryFollowUps.LINE_FIRST) {
            spawn(now);
        }
        // Its heart, heard: the faster and the louder the more wrath.
        float fury = fury();
        long every = (long) Mth.lerp(fury, 900, 360);
        if (now - lastBeat >= every) {
            lastBeat = now;
            play("defeat.heartbeat", 0.45F + 0.4F * fury, 0.9F + 0.5F * fury);
        }
    }

    /** One more line: its middle somewhere about the heart, turning one way or the other (faster the further into its charge), not on the heart as it comes. */
    private static void spawn(long now) {
        int index = spawned++;
        float through = Mth.clamp(time() / AngryFollowUps.GUARD_TICKS, 0, 1);
        float where = random.nextFloat() * Mth.TWO_PI, far = Mth.lerp(random.nextFloat(), NEAREST, FURTHEST);
        float x = Mth.cos(where) * far, y = Mth.sin(where) * far * 0.8F;
        float speed = Mth.lerp(through, SLOWEST, FASTEST) * (0.85F + 0.3F * random.nextFloat()) * (random.nextBoolean() ? 1 : -1);
        // (As it comes it points well away from the heart: a quarter turn to a third of one before it gets there.)
        float to = (float) Math.atan2(-y, -x), from = to - Math.signum(speed) * Mth.lerp(random.nextFloat(), 1.5F, 2.2F);
        LINES.add(new Line(index, now, x, y, from, speed));
    }

    /** How far from the heart's middle a line through {@code x}, {@code y} at that angle passes at its nearest (the heart's pixels): it has no ends. */
    static float passes(float x, float y, float angle) {
        return Math.abs(x * Mth.sin(angle) - y * Mth.cos(angle));
    }

    /** Whether any of that line is on the heart's picture. */
    static boolean touches(float x, float y, float angle) {
        float dx = Mth.cos(angle), dy = Mth.sin(angle), nearest = -(x * dx + y * dy);
        // (Where it passes nearest the heart's middle, and as far to either side of that as the heart reaches.)
        for (float along = nearest - 7; along <= nearest + 7; along += 0.2F) {
            int px = Mth.floor(x + dx * along + MIDDLE_X), py = Mth.floor(y + dy * along + MIDDLE_Y);
            if (py >= 0 && py < HEART_ROWS.length && px >= 0 && px < 9 && (HEART_ROWS[py] >> (8 - px) & 1) != 0) {
                return true;
            }
        }
        return false;
    }

    /** What a line stopped so adds to its wrath: none clear of the heart; on it, the more the nearer its middle it passes. */
    static float adds(float x, float y, float angle) {
        if (!touches(x, y, angle)) {
            return 0;
        }
        float near = 1 - Mth.clamp(passes(x, y, angle) / EDGE, 0, 1);
        return AngryFollowUps.LINE_LEAST + (AngryFollowUps.LINE_MOST - AngryFollowUps.LINE_LEAST) * near;
    }

    /** Its attack key pressed now: the line that is turning is stopped as it is (and the next one comes). */
    private static void click() {
        if (!on) {
            return;
        }
        long now = Util.getMillis();
        for (Line line : LINES) {
            if (line.stopped == 0) {
                stop(line, line.angle(now), now);
                return;
            }
        }
    }

    private static void stop(Line line, float angle, long now) {
        line.angle = angle;
        line.stopped = now;
        line.added = Math.round(adds(line.x, line.y, angle) * 1000) / 1000F;
        line.touched = line.added > 0;
        lastAdded = line.added;
        lineSum += line.added;
        PacketDistributor.sendToServer(new AngryStepPayload(AngryStepPayload.LINE, line.index, Math.round(line.added * 1000)));
        if (line.touched) {
            ADDED.add(new Added(String.format(Locale.ROOT, "+%.2f", line.added), now, false));
            play("angry.line_hit", 0.9F, 0.8F + 0.44F * line.added / AngryFollowUps.LINE_MOST);
            if (line.added >= AngryFollowUps.LINE_MOST * 0.9F) {
                play("angry.shine", 0.5F, 1.5F);
            }
        } else {
            play("angry.line_miss", 0.8F, 0.75F);
        }
        // The next one at once: one at a time, nothing between them. (Those stopped long ago: no longer kept.)
        while (LINES.size() > KEPT) {
            LINES.remove(0);
        }
        if (on) {
            spawn(now);
        }
    }

    /** Its use key pressed now: its charge let go of (the server's to say so: over here at once all the same). */
    private static void release() {
        if (!on) {
            return;
        }
        PacketDistributor.sendToServer(new AngryStepPayload(AngryStepPayload.RELEASE, 0, 0));
        finish();
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onMouse(InputEvent.MouseButton.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (!on || mc.screen != null || event.getAction() != GLFW.GLFW_PRESS) {
            return;
        }
        if (mc.options.keyAttack.matchesMouse(event.getButton())) {
            click();
            event.setCanceled(true);
        } else if (mc.options.keyUse.matchesMouse(event.getButton())) {
            release();
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onKey(InputEvent.Key event) {
        Minecraft mc = Minecraft.getInstance();
        if (!on || mc.screen != null || event.getAction() != GLFW.GLFW_PRESS) {
            return;
        }
        if (mc.options.keyAttack.matches(event.getKey(), event.getScanCode())) {
            click();
        } else if (mc.options.keyUse.matches(event.getKey(), event.getScanCode())) {
            release();
        }
    }

    // ---------------------------------------------------------------- what is drawn

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerBelowAll(SHADE_ID, WrathGame::renderShade);
        event.registerBelow(VanillaGuiLayers.CHAT, LAYER_ID, WrathGame::render);
    }

    /** How big a pixel of its heart is on the screen (the window's own pixels): by the window's height alone, whatever the size its player has its screen's things at. */
    static int unit(int windowHeight) {
        return Math.max(3, Math.round(windowHeight / 108F));
    }

    /** How much of it all shows now (0 to 1): coming as it begins, going as it ends. */
    private static float shown(long now) {
        if (on) {
            return Mth.clamp((now - start) / (float) DARKENS, 0, 1);
        }
        return ended == 0 ? 0 : 1 - Mth.clamp((now - ended) / (float) GOES, 0, 1);
    }

    private static int argb(int rgb, float alpha) {
        return Math.round(255 * Mth.clamp(alpha, 0, 1)) << 24 | rgb & 0xFFFFFF;
    }

    /** Under all else on its screen: gone dark, and red with its wrath (a little of that left while its wrath is kept). */
    private static void renderShade(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        long now = Util.getMillis();
        float shown = shown(now), fury = fury();
        int w = graphics.guiWidth(), h = graphics.guiHeight();
        if (shown > 0 && mc.player != null) {
            graphics.fill(0, 0, w, h, argb(0, DARK * shown));
            // (A filter of its colour: redder and redder; beating with its heart.)
            float beat = on ? Mth.clamp(1 - (now - lastBeat) / 260F, 0, 1) : 0;
            graphics.fill(0, 0, w, h, argb(0xD00A0A, shown * (0.05F + 0.3F * fury + 0.06F * beat * fury)));
            int band = h / 3;
            graphics.fillGradient(0, 0, w, band, argb(0x900000, shown * (0.1F + 0.5F * fury)), argb(0x900000, 0));
            graphics.fillGradient(0, h - band, w, h, argb(0x900000, 0), argb(0x900000, shown * (0.1F + 0.5F * fury)));
        } else if (kept > 0 && now < keptUntil && mc.player != null) {
            float pulse = 0.5F + 0.5F * Mth.sin(now / 240F);
            int band = h / 4;
            graphics.fill(0, 0, w, h, argb(0xD00A0A, 0.03F + 0.07F * fury));
            graphics.fillGradient(0, 0, w, band, argb(0x900000, (0.12F + 0.25F * fury) * (0.7F + 0.3F * pulse)), argb(0x900000, 0));
            graphics.fillGradient(0, h - band, w, h, argb(0x900000, 0), argb(0x900000, (0.12F + 0.25F * fury) * (0.7F + 0.3F * pulse)));
        }
    }

    private static float jitter(long now, int salt, float much) {
        long n = now / 33 * 31 + salt * 7919L;
        n = (n ^ (n >>> 13)) * 1274126177L;
        return (((n ^ (n >>> 16)) & 0xFFFF) / 32768F - 1) * much;
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            return;
        }
        long now = Util.getMillis();
        float shown = shown(now);
        float scale = (float) mc.getWindow().getGuiScale();
        int width = mc.getWindow().getWidth(), height = mc.getWindow().getHeight(), u = unit(height);
        if (shown <= 0) {
            if (kept > 0 && now < keptUntil && !(mc.screen instanceof SkillWheelScreen)) {
                // Its wrath kept: small, under what it has ready (its bubble and how long it is kept: client/FollowUpClient).
                graphics.pose().pushPose();
                graphics.pose().scale(1 / scale, 1 / scale, 1);
                float y = (EnergyBar.bottom(graphics.guiWidth()) + 2 + 36 + 12) * scale;
                value(graphics, mc.font, width / 2F + jitter(now, 5, 0.12F * u * fury()), y + jitter(now, 6, 0.12F * u * fury()), u * 0.3F, kept,
                        0.95F * EnergyBar.alpha(), 0);
                graphics.pose().popPose();
            }
            return;
        }
        drawnUnit = u;
        drawnAt = now;
        float fury = fury(), shake = u * (0.06F + 0.5F * fury);
        graphics.pose().pushPose();
        graphics.pose().scale(1 / scale, 1 / scale, 1);
        RenderSystem.enableBlend();
        // Its heart and its lines: all of it shaken together, the more wrath the more.
        float cx = width / 2F + jitter(now, 1, shake * 0.5F), cy = height / 2F + jitter(now, 2, shake * 0.5F);
        float beat = on ? Mth.clamp(1 - (now - lastBeat) / 220F, 0, 1) : 0, swell = 1 + (0.06F + 0.12F * fury) * beat * beat;
        // (Those stopped first, under the heart's own picture: each fainter the more have been stopped since; the one turning, over it.)
        int reach = (int) Math.ceil(Math.hypot(width, height)), stopped = 0;
        for (Line line : LINES) {
            stopped += line.stopped != 0 ? 1 : 0;
        }
        for (Line line : LINES) {
            if (line.stopped != 0) {
                line(graphics, line, cx, cy, u, reach, now, shown * Math.max(0.3F, 1 - 0.045F * --stopped));
            }
        }
        graphics.pose().pushPose();
        graphics.pose().translate(cx, cy, 0);
        graphics.pose().scale(u * swell, u * swell, 1);
        graphics.pose().translate(-MIDDLE_X, -MIDDLE_Y, 0);
        // (Its lines' own drawing leaves what is drawn after it as if not see-through at all: said again.)
        RenderSystem.enableBlend();
        graphics.setColor(1, 1, 1, shown);
        graphics.blit(HEART, 0, 0, 0, 0, PlotArmorClient.W, PlotArmorClient.H, PlotArmorClient.W * 4, PlotArmorClient.H);
        if (beat > 0) {
            // (Lit as it beats: its white one over it.)
            RenderSystem.enableBlend();
            graphics.setColor(1, 1, 1, shown * 0.3F * beat * (0.4F + 0.6F * fury));
            graphics.blit(HEART, 0, 0, PlotArmorClient.W * 3, 0, PlotArmorClient.W, PlotArmorClient.H, PlotArmorClient.W * 4, PlotArmorClient.H);
        }
        graphics.setColor(1, 1, 1, 1);
        graphics.pose().popPose();
        for (Line line : LINES) {
            if (line.stopped == 0) {
                line(graphics, line, cx, cy, u, reach, now, shown);
            }
        }
        // At its top: its wrath, and under it what has just been added to it.
        float top = (EnergyBar.shown() ? EnergyBar.bottom(graphics.guiWidth()) * scale + 0.8F * u : 1.6F * u), middle = width / 2F;
        Font font = mc.font;
        Component label = SkillWheelScreen.text(Component.translatable("gui." + OmoriMod.MOD_ID + ".wrath"));
        float labelSize = u * 0.3F;
        text(graphics, font, label, middle + jitter(now, 3, shake * 0.25F), top + jitter(now, 4, shake * 0.25F), labelSize, argb(VALUE, shown), argb(0, shown), 0);
        float valueTop = top + 9 * labelSize + 0.4F * u, valueSize = u * (0.62F + 0.1F * fury);
        value(graphics, font, middle + jitter(now, 5, shake), valueTop + jitter(now, 6, shake), valueSize, 1 + lineSum + hurtSum, shown,
                Mth.sin(now / 90F) * 0.07F * fury);
        float under = valueTop + 9 * valueSize + 0.5F * u;
        for (int i = ADDED.size() - 1, row = 0; i >= 0 && row < 5; i--, row++) {
            Added added = ADDED.get(i);
            float age = (now - added.at) / (float) SHOWS, size = u * 0.34F;
            Component said = SkillWheelScreen.text(Component.literal(added.text));
            text(graphics, font, said, middle + jitter(now, 10 + i, shake * 0.3F), under + row * 9.5F * size - age * 0.6F * u, size,
                    argb(added.hurt ? 0xFFB040 : 0xFF6A5A, shown * (1 - age * age)), argb(0, shown * (1 - age * age)), 0);
        }
        graphics.pose().popPose();
    }

    /** Its wrath's number ("x1.0"; two places only where it has them), its middle at {@code x}, its top at {@code y}, that big, tilted so. */
    private static void value(GuiGraphics graphics, Font font, float x, float y, float size, float wrath, float alpha, float tilt) {
        String number = String.format(Locale.ROOT, "%.2f", wrath);
        if (number.endsWith("0")) {
            number = number.substring(0, number.length() - 1);
        }
        text(graphics, font, SkillWheelScreen.text(Component.literal("x" + number)), x, y, size, argb(VALUE, alpha), argb(0, alpha), tilt);
    }

    /** A line of text, its middle at {@code x}, its top at {@code y} (the window's pixels), that many times its own size, outlined, tilted so. */
    private static void text(GuiGraphics graphics, Font font, Component text, float x, float y, float size, int colour, int outline, float tilt) {
        if ((colour >>> 24) < 8) {
            return;
        }
        int w = font.width(text);
        graphics.pose().pushPose();
        graphics.pose().translate(x, y + 4.5F * size, 0);
        graphics.pose().mulPose(Axis.ZP.rotation(tilt));
        graphics.pose().scale(size, size, 1);
        graphics.pose().translate(-w / 2F, -4.5F, 0);
        for (int[] off : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
            graphics.drawString(font, text, off[0], off[1], outline, false);
        }
        graphics.drawString(font, text, 0, 0, colour, false);
        graphics.pose().popPose();
    }

    /**
     * One of its lines, {@code reach} of the window's pixels to either side of its middle (off the screen both ways):
     * turning (the one a click stops: its middle marked), or stopped (a flash, then dark maroon; dull, clear of the heart).
     */
    private static void line(GuiGraphics graphics, Line line, float cx, float cy, int u, int reach, long now, float shown) {
        float angle = line.angle(now), grown = Mth.clamp((now - line.born) / 130F, 0, 1);
        int half = Math.round(reach * grown * grown), thick = Math.max(1, Math.round(u * (line.stopped == 0 ? 0.5F : 0.36F)));
        graphics.pose().pushPose();
        graphics.pose().translate(cx + line.x * u, cy + line.y * u, 0);
        graphics.pose().mulPose(Axis.ZP.rotation(angle));
        if (line.stopped == 0) {
            graphics.fill(-half, -thick, half, thick, argb(RED, shown));
            graphics.fill(-half, -Math.max(1, thick / 3), half, Math.max(1, thick / 3), argb(HOT, shown));
            int knot = Math.max(2, Math.round(u * 0.8F));
            graphics.fill(-knot, -knot, knot, knot, argb(HOT, shown));
        } else {
            float flash = 1 - Mth.clamp((now - line.stopped) / (float) FLASH, 0, 1);
            int colour = line.touched ? MAROON : DULL;
            graphics.fill(-half, -thick, half, thick, argb(colour, shown * (line.touched ? 0.85F : 0.6F)));
            if (flash > 0) {
                int wide = thick + Math.round(u * 0.5F * flash);
                graphics.fill(-half, -wide, half, wide, argb(line.touched ? 0xFFFFFF : 0x9A7A7A, shown * flash));
            }
        }
        graphics.pose().popPose();
        if (line.stopped != 0 && line.touched) {
            // (Where it went through the heart: a ring out from there, gone in a moment.)
            float burst = (now - line.stopped) / 260F;
            if (burst < 1) {
                float dx = Mth.cos(line.angle), dy = Mth.sin(line.angle), along = -(line.x * dx + line.y * dy);
                float px = cx + (line.x + dx * along) * u, py = cy + (line.y + dy * along) * u;
                int out = Math.round(u * (1 + 4 * burst)), wide = Math.max(1, Math.round(u * 0.3F * (1 - burst)));
                int colour = argb(0xFFE0D0, shown * (1 - burst));
                graphics.pose().pushPose();
                graphics.pose().translate(px, py, 0);
                graphics.pose().mulPose(Axis.ZP.rotationDegrees(45));
                graphics.fill(-out, -out, out, -out + wide, colour);
                graphics.fill(-out, out - wide, out, out, colour);
                graphics.fill(-out, -out + wide, -out + wide, out - wide, colour);
                graphics.fill(out - wide, -out + wide, out, out - wide, colour);
                graphics.pose().popPose();
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        on = false;
        ended = 0;
        kept = 0;
        keptUntil = 0;
        LINES.clear();
        ADDED.clear();
    }

    // ---------------------------------------------------------------- for tests

    /** For tests: its attack key pressed now. */
    public static void clickForTests() {
        click();
    }

    /** For tests: its use key pressed now. */
    public static void releaseForTests() {
        release();
    }

    /**
     * For tests: the line that is turning stopped where it passes {@code off} of the heart's edge's distance from its
     * middle (0: right through it; 1: by its edge; 2: well clear of it). What it added (-1: none turning).
     */
    public static float stopForTests(float off) {
        for (Line line : LINES) {
            if (line.stopped == 0) {
                // (Turned until it passes that far from the heart's middle, as near as a hundredth of a turn tells.)
                float far = (float) Math.hypot(line.x, line.y), to = (float) Math.atan2(-line.y, -line.x);
                float aside = (float) Math.asin(Mth.clamp(off * EDGE / far, -1, 1));
                stop(line, to + aside, Util.getMillis());
                return line.added;
            }
        }
        return -1;
    }

    /**
     * For tests: {1 if its charge is going on, how many lines have come, how many are still turning, what its lines have
     * added, what it has taken has, its wrath as its own client counts it, what the last line stopped added, its wrath as
     * kept}.
     */
    public static float[] stateForTests() {
        int turning = 0;
        for (Line line : LINES) {
            turning += line.stopped == 0 ? 1 : 0;
        }
        return new float[]{on ? 1 : 0, spawned, turning, lineSum, hurtSum, wrath(), lastAdded, kept};
    }

    /** For tests: how big a pixel of its heart was drawn in the last moments (the window's own pixels), or 0. */
    public static int unitForTests() {
        return drawnAt > 0 && Util.getMillis() - drawnAt < 300 ? drawnUnit : 0;
    }

    /** For tests: how far from the heart's middle the line that is turning passes right now (the heart's pixels), or -1. */
    public static float passesForTests() {
        long now = Util.getMillis();
        for (Line line : LINES) {
            if (line.stopped == 0) {
                return passes(line.x, line.y, line.angle(now));
            }
        }
        return -1;
    }
}
