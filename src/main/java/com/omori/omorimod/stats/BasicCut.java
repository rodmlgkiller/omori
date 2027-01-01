package com.omori.omorimod.stats;

import com.omori.omorimod.item.GardenShearsItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;

import java.util.Map;
import java.util.SplittableRandom;
import java.util.WeakHashMap;

/**
 * How one of OMORI's basic hits is seen and heard (the user's, 2027-01-01: "los ataques basicos de omori siempre siguen la misma
 * animacion de efecto visual de corte sobre el objetivo, podrias hacer que tengan una variacion de angulo un poco de posicion y
 * tamaño con su efecto visual y una variacion del pitch aleatoria de entre +20% y -20% mas grave o agudo"): OMORI's own slash, each
 * of them going its own way down whom it lands on, a little to one side, a little bigger or smaller; and its sounds (the hit, its
 * critical hit, its MISS) deeper or sharper.
 * <p>
 * Which one it is, the server says as it swings ({@link #swings}), a number that goes with its slash (network/SlashPayload):
 * everyone who sees it sees the same one, whom it lands on too, over their own screen (client/SlashEffects). Its basic hits only:
 * its skills and follow-ups have cuts of their own, and so have the GARDEN SHEARS.
 *
 * @param flatter how much flatter than the picture's it goes, or steeper (degrees; the picture's own goes 59 down)
 * @param flipped whether it goes down to the left (the picture's own: to the right)
 * @param aside   how far to the screen's right of the middle of whom it is on its own middle is (of that one's height)
 * @param up      ...and over it
 * @param size    how big, of a slash as ever
 */
public record BasicCut(float flatter, boolean flipped, float aside, float up, float size) {

    /** How far each of those goes, to either side; and its sounds' pitch ("entre +20% y -20%"). */
    public static final float FLATTER = 35, ASIDE = 0.12F, UP = 0.1F, SIZE = 0.15F, PITCH = 0.2F;
    /** In place of one's number: the slash as it was always drawn. */
    public static final int AS_EVER = 0;
    private static final int MANY = 1 << 14;
    /** Two in a row are never this much alike (degrees), to the same side. */
    private static final float ALIKE = 14;

    /** One swing of someone's knife: which cut it is, how its sounds are heard, when (server ticks). */
    private record Swing(int which, float pitch, int at) {
    }

    /** ...the last one of each. Server thread. */
    private static final Map<ServerPlayer, Swing> LAST = new WeakHashMap<>();
    /** What is only seen and heard is not drawn from the luck its OMORI hits, misses and lands criticals by. Server thread. */
    private static final RandomSource LOOKS = RandomSource.create();

    /** The one of that number (not {@link #AS_EVER}): the same wherever it is asked for. */
    public static BasicCut of(int which) {
        SplittableRandom random = new SplittableRandom(which);
        return new BasicCut(either(random, FLATTER), random.nextBoolean(), either(random, ASIDE), either(random, UP), 1 + either(random, SIZE));
    }

    private static float either(SplittableRandom random, float most) {
        return (float) ((random.nextDouble() * 2 - 1) * most);
    }

    private boolean like(BasicCut other) {
        return flipped == other.flipped && Math.abs(flatter - other.flatter) < ALIKE;
    }

    /** {@code attacker} swings its knife at someone: the number of its cut, not like its last one's. */
    public static int swings(ServerPlayer attacker) {
        Swing last = LAST.get(attacker);
        int which;
        do {
            which = 1 + LOOKS.nextInt(MANY);
        } while (last != null && of(which).like(of(last.which)));
        LAST.put(attacker, new Swing(which, pitched(), attacker.server.getTickCount()));
        return which;
    }

    private static float pitched() {
        return 1 + (LOOKS.nextFloat() * 2 - 1) * PITCH;
    }

    /** The pitch of the sounds of a basic hit of {@code attacker}'s: its swing's own, the same for all of them. */
    public static float pitch(ServerPlayer attacker) {
        if (GardenShearsItem.heldBy(attacker)) {
            return 1;
        }
        Swing last = LAST.get(attacker);
        return last != null && last.at == attacker.server.getTickCount() ? last.pitch : pitched();
    }
}
