package com.omori.omorimod.stranger;

import com.omori.omorimod.effect.ModParticles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

/**
 * The dust of the boards (off the stage, the ground's) thrown up out of the floor, as STRANGER's feet raise it when it
 * is pushed back (the user, 2026-12-30: what its SOMETHING calls up, "y que las pariculas del suelo del escenario
 * tambien sean de ese tipo"): wherever something of its breaks through. Server or client.
 */
public final class StrangerDust {

    private StrangerDust() {
    }

    /** {@code bits} of it thrown up and out all round from a ring {@code wide} about (x, y, z). */
    public static void burst(Level level, double x, double y, double z, double wide, int bits) {
        RandomSource random = level.getRandom();
        for (int i = 0; i < bits; i++) {
            double turn = random.nextDouble() * Math.PI * 2, cos = Math.cos(turn), sin = Math.sin(turn);
            double out = 0.03 + random.nextDouble() * 0.1;
            throwOne(level, x + cos * wide, y, z + sin * wide, cos * out, 0.04 + random.nextDouble() * 0.12, sin * out);
        }
    }

    /** One bit, thrown just that way. */
    public static void throwOne(Level level, double x, double y, double z, double dx, double dy, double dz) {
        if (level instanceof ServerLevel server) {
            server.sendParticles(ModParticles.STAGE_DUST.get(), x, y, z, 0, dx, dy, dz, 1);
        } else {
            level.addParticle(ModParticles.STAGE_DUST.get(), x, y, z, dx, dy, dz);
        }
    }
}
