package com.omori.omorimod.client;

import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.blackspace.BlackSpaceSequence;
import com.omori.omorimod.headspace.HsWorld;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * SUBCONSCIOUS SPILL's cloud ("Follow the cloud!"), followed (the user, 2026-12-24: "la nube de 'follow the cloud' no funciona
 * bien"): once it has said so it goes before OMORI, pointing the way, by the houses and then along the red dots OMORI draws on
 * the ground, to the BLACK KEY. On its way it goes as OMORI's does (its event's second page: the sheet's second row, its arms
 * up, its drops falling, a drawing every 18 of OMORI's frames; the user's: "en el segmento 2 la nube debe hacer su animacion de
 * moverse como en el juego original"); it waits as it stood, its arms out (the first row), for an OMORI that falls behind, and
 * by the key once there.
 * Only seen (each player its own): nothing of it is in anybody's way.
 */
public final class CloudGuide {

    public static final String NAME = "raincloud";
    public static final int MAP = 445;
    /** Its way, in tiles (from their middles): from where it stands, between the houses, along the dots, to beside the key. */
    private static final double[][] WAY = {{17, 13}, {23.8, 17.5}, {24.2, 27}, {27, 27.5}, {33.5, 27.5}, {34.7, 25}, {36, 24.5}, {41, 24.5}, {42.4, 25.5},
            {42.4, 31.2}, {41.5, 31.8}, {41.5, 34.8}, {42.4, 36}, {42.4, 41}, {43.5, 42.3}, {49.4, 42.4}, {49.4, 49.2}, {52, 49.4}, {52.7, 50.4},
            {56.6, 50.6}, {57.3, 51.5}, {57.3, 56.5}, {56, 57.3}, {51.6, 57.4}, {51.4, 60.4}, {52.6, 61.2}};
    /** How far before OMORI it gets (blocks), how far behind OMORI may be till it stops; its pace (blocks a second). */
    private static final double AHEAD = 7, WAITS = 12, PACE = 6.4;

    private static double along, speed, last;
    private static boolean leading;

    private CloudGuide() {
    }

    static void clear() {
        along = 0;
        speed = 0;
        leading = false;
        last = 0;
    }

    public static boolean is(BlackSpaceSequence sequence, BlackSpaceSequence.Event event) {
        return sequence.map() == MAP && event.name().equals(NAME);
    }

    /** How far along its way it is (blocks), how long that is; for tests too. */
    public static double along() {
        return along;
    }

    public static double length() {
        double sum = 0;
        for (int i = 1; i < WAY.length; i++) {
            sum += 2 * Math.hypot(WAY[i][0] - WAY[i - 1][0], WAY[i][1] - WAY[i - 1][1]);
        }
        return sum;
    }

    /** Whether it is on its way now, not standing. */
    public static boolean going() {
        return leading && speed > 0.4;
    }

    /** How long each of its drawings shows (ms): OMORI's (9 - move speed) x 3 frames, its speed 3 on its way and 2 standing. */
    static long stepMs() {
        return going() ? 300 : 350;
    }

    /** Where it is, so many blocks along its way. */
    public static Vec3 at(double blocks) {
        HsWorld.Placement place = HsWorld.placement(MAP);
        double left = blocks;
        for (int i = 1; i < WAY.length; i++) {
            double[] a = WAY[i - 1], b = WAY[i];
            double piece = 2 * Math.hypot(b[0] - a[0], b[1] - a[1]);
            if (left <= piece || i == WAY.length - 1) {
                double k = piece == 0 ? 1 : Mth.clamp(left / piece, 0, 1);
                return new Vec3(place.blockX(0) + 2 * Mth.lerp(k, a[0], b[0]) + 1, place.y() + 1, place.blockZ(0) + 2 * Mth.lerp(k, a[1], b[1]) + 1);
            }
            left -= piece;
        }
        throw new IllegalStateException();
    }

    /** Where it is this frame. {@code told}: it has said "Follow the cloud!". */
    static Vec3 now(boolean told) {
        LocalPlayer player = Minecraft.getInstance().player;
        double seconds = Util.getMillis() / 1000.0, passed = last == 0 ? 0 : Mth.clamp(seconds - last, 0, 0.2);
        last = seconds;
        leading = told && !BlackSpace.clientProgress.keyFound(BlackSpaceSequence.onMap(MAP).index());
        Vec3 at = at(along);
        if (leading && player != null) {
            double far = player.position().subtract(at).horizontalDistance();
            // (OMORI near: on; as far before as it gets, at OMORI's own pace; too far behind: it stops.)
            double wanted = along >= length() ? 0 : far < AHEAD ? PACE : far < WAITS ? PACE * (WAITS - far) / (WAITS - AHEAD) : 0;
            speed = Mth.lerp(1 - Math.exp(-5 * passed), speed, wanted);
            along = Math.min(length(), along + speed * passed);
            at = at(along);
            if (player.level().random.nextInt(4) == 0) {
                // (Its rain: a trail of drops where it has been.)
                player.level().addParticle(ParticleTypes.FALLING_WATER, at.x + player.level().random.nextGaussian() * 0.7, at.y + 1.6,
                        at.z + player.level().random.nextGaussian() * 0.7, 0, 0, 0);
            }
        }
        return leading ? at.add(0, 0.35 + 0.18 * Math.sin(seconds * 2.6), 0) : at;
    }
}
