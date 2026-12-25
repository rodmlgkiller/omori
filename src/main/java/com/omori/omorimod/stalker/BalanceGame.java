package com.omori.omorimod.stalker;

import java.util.Random;

/**
 * SOMETHING's balance game (the user's, 2026-12-25): a circle on a wooden board, kept on it for fifteen seconds. A and D
 * tilt the board (the circle rolls the way of the key); the board rocks by itself, more and more, and SOMETHING knocks it
 * now and then. Off either end: lost. Pure arithmetic, a tick at a time (client/BalanceScreen plays it).
 */
public final class BalanceGame {

    /** How long the circle has to stay on (ticks). */
    public static final int TICKS = 15 * 20;
    /** The board tilts this far when a key is held (radians), this share of the way there each tick. */
    private static final float MOST = 0.32F, TURNS = 0.3F;
    /** Down the slope (board half-lengths a second a second), and what slows it (a share of its speed a second). */
    private static final float WEIGHT = 4.2F, SLOWS = 0.5F, DT = 0.05F;

    private final Random random;
    private final float phase;
    private float held;
    private int next = 26;

    /** Where the circle is along the board (-1 and 1: its ends), and how fast it rolls (half-lengths a second). */
    public float x, speed;
    /** The board's tilt (radians; positive: its right end down). */
    public float tilt;
    /** Ticks played. */
    public int t;
    /** The last knock: when, and which way it sent the circle. */
    public int knockedAt = -100, knockWay;
    public boolean fell;

    public BalanceGame(long seed) {
        random = new Random(seed);
        phase = random.nextFloat() * 6.2832F;
        speed = random.nextBoolean() ? 0.06F : -0.06F;
    }

    /** One tick, {@code key} held: -1 (A), 0 or 1 (D). */
    public void step(int key) {
        if (over()) {
            return;
        }
        t++;
        float on = t / (float) TICKS;
        held += (Integer.signum(key) * MOST - held) * TURNS;
        tilt = held + (0.04F + 0.07F * on) * (float) Math.sin(t * 0.11F + phase);
        if (t >= next) {
            // (Mostly on toward the end it is nearer: left alone, it does not stay on.)
            knockWay = (x >= 0) == (random.nextFloat() < 0.72F) ? 1 : -1;
            speed += knockWay * (0.32F + 0.38F * on);
            knockedAt = t;
            next = t + 22 + random.nextInt(22) - Math.round(8 * on);
        }
        speed += WEIGHT * (float) Math.sin(tilt) * DT;
        speed -= speed * SLOWS * DT;
        x += speed * DT;
        if (Math.abs(x) > 1) {
            fell = true;
        }
    }

    public boolean won() {
        return !fell && t >= TICKS;
    }

    public boolean over() {
        return fell || t >= TICKS;
    }
}
