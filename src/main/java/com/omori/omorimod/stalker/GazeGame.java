package com.omori.omorimod.stalker;

import java.util.Random;

/**
 * SOMETHING's game (the user, 2026-12-25): it moves before OMORI so as to be looked at, and the mouse turns OMORI's eyes
 * away. A flat plane of pixels: where the eyes are ({@code x}, {@code y}), where SOMETHING is ({@code sx},
 * {@code sy}), and how much it has been looked at ({@code look}: full, lost; fifteen seconds without that, won). It
 * creeps toward the eyes, draws back and lunges where they are going, and comes apart to take shape ahead of them.
 * Plain arithmetic, a tick at a time (the client plays it, client/GazeScreen).
 */
public final class GazeGame {

    /** How long it lasts (ticks). */
    public static final int TICKS = 15 * 20;
    /** How far the eyes can turn, each way. */
    public static final float RANGE_X = 140, RANGE_Y = 64;
    /** Half what counts as looking straight at it: across, and up and down. */
    public static final float LOOK_X = 30, LOOK_Y = 30;
    /** The farthest the eyes turn in a tick, however fast the mouse goes. */
    public static final float EYES = 6.0F;
    /** How much a tick of looking adds, and a tick of not looking takes away. */
    private static final float LOOKED = 1 / 24F, FORGOTTEN = 1 / 130F;
    /** Ticks: drawing back before it lunges, coming apart, taking shape. */
    public static final int WINDS = 12, GOES = 6, COMES = 12;

    public enum Move {
        CREEPS, WINDS, LUNGES, GOES, COMES
    }

    public float x, y, vx, vy;
    public float sx, sy;
    public float look;
    public int t;
    public boolean lost, seen;
    public Move move = Move.COMES;
    /** Ticks into {@code move}. */
    public int since;
    private int lasts;
    private float toX, toY;
    private final Random random;
    private final float phase;

    public GazeGame(long seed) {
        random = new Random(seed);
        phase = random.nextFloat() * 6.28F;
        sx = random.nextBoolean() ? 80 : -80;
        sy = random.nextInt(41) - 20;
    }

    public boolean won() {
        return !lost && t >= TICKS;
    }

    public boolean over() {
        return lost || t >= TICKS;
    }

    /** Whether it has a shape to be looked at. */
    public boolean there() {
        return !(move == Move.GOES && since >= GOES / 2) && !(move == Move.COMES && since < COMES * 2 / 3);
    }

    /** A tick, the eyes turned {@code across} and {@code down} (pixels; no farther than {@link #EYES} in all). */
    public void step(float across, float down) {
        if (over()) {
            return;
        }
        t++;
        eyes(across, down);
        something();
        seen = there() && Math.abs(sx - x) < LOOK_X && Math.abs(sy - y) < LOOK_Y;
        look = Math.max(0, Math.min(1, look + (seen ? LOOKED : -FORGOTTEN)));
        lost = look >= 1;
    }

    /** How much of a turn of {@code across}, {@code down} the eyes make in a tick. */
    public static float share(float across, float down) {
        float far = (float) Math.hypot(across, down);
        return far > EYES ? EYES / far : 1;
    }

    private void eyes(float across, float down) {
        float share = share(across, down);
        // (Which way they are going: what it lunges at and takes shape ahead of.)
        vx += (across * share - vx) * 0.5F;
        vy += (down * share - vy) * 0.5F;
        x = clamp(x + across * share, RANGE_X);
        y = clamp(y + down * share, RANGE_Y);
    }

    private void something() {
        float on = t / (float) TICKS;
        since++;
        switch (move) {
            case CREEPS -> {
                // Toward the eyes, weaving.
                float dx = x - sx, dy = y - sy, far = (float) Math.max(1, Math.hypot(dx, dy));
                float fast = Math.min(far, 1.7F + 1.1F * on), weave = 0.9F * (float) Math.sin(t * 0.17F + phase);
                sx += dx / far * fast - dy / far * weave;
                sy += dy / far * fast + dx / far * weave;
                if (since >= lasts) {
                    to(random.nextFloat() < 0.6F ? Move.WINDS : Move.GOES);
                }
            }
            case WINDS -> {
                if (since >= WINDS) {
                    // Where the eyes are going.
                    toX = x + vx * 5;
                    toY = y + vy * 5;
                    to(Move.LUNGES);
                }
            }
            case LUNGES -> {
                float dx = toX - sx, dy = toY - sy, far = (float) Math.hypot(dx, dy), fast = 7.6F + 2F * on;
                if (far <= fast || since > 30) {
                    sx = far <= fast ? toX : sx;
                    sy = far <= fast ? toY : sy;
                    creep(on);
                } else {
                    sx += dx / far * fast;
                    sy += dy / far * fast;
                }
            }
            case GOES -> {
                if (since >= GOES) {
                    ahead();
                    to(Move.COMES);
                }
            }
            case COMES -> {
                if (since >= COMES) {
                    creep(on);
                }
            }
        }
    }

    private void creep(float on) {
        to(Move.CREEPS);
        lasts = 26 + random.nextInt(24) - Math.round(14 * on);
    }

    private void to(Move next) {
        move = next;
        since = 0;
    }

    /** It takes shape ahead of where the eyes are going (still: to one side). */
    private void ahead() {
        float dx = vx, dy = vy, far = (float) Math.hypot(dx, dy);
        if (far < 1) {
            double way = random.nextDouble() * 6.28;
            dx = (float) Math.cos(way);
            dy = (float) Math.sin(way) * 0.5F;
            far = (float) Math.hypot(dx, dy);
        }
        sx = clamp(x + dx / far * 72, RANGE_X);
        sy = clamp(y + dy / far * 56, RANGE_Y);
        // (Against an edge it would be on the eyes already: on their other side.)
        if (Math.abs(sx - x) < LOOK_X + 14 && Math.abs(sy - y) < LOOK_Y + 8) {
            sx = clamp(x - dx / far * 72, RANGE_X);
            sy = clamp(y - dy / far * 56, RANGE_Y);
        }
    }

    private static float clamp(float v, float most) {
        return Math.max(-most, Math.min(most, v));
    }
}
