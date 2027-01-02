package com.omori.omorimod.friends;

import com.omori.omorimod.foe.book.FriendSheets;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * KEL?: well away from OMORI, throwing it one of his basket's balls after another (now and then three on end); and every
 * so often, stood still, he bounces one on the ground faster and faster, drawing light in, and throws it so hard that it
 * goes on bouncing after OMORI, off whatever it meets, ten times (KelBall).
 */
public class KelBoss extends FriendBoss {

    /** A throw: his arm back, then the ball out of his hand; the next of three so long after. */
    public static final int WIND_UP = 9, THROW_END = 17, NEXT_BALL = 8;
    /** The charge: how long he bounces it; done with his arm so long after the throw. */
    public static final int CHARGE_TICKS = 40, CHARGE_END = 50;
    /** The bounces (ticks into the charge): quicker and quicker. */
    private static final int[] BOUNCES = {4, 13, 21, 27, 32, 36};
    private static final Vector3f VIOLET = new Vector3f(0.45F, 0.12F, 1);

    private int throwIn = 30, chargeIn = 120, ballsLeft;

    public KelBoss(EntityType<? extends KelBoss> type, Level level) {
        super(type, level, FriendKind.KEL);
    }

    @Override
    protected void begins() {
        throwIn = rules().wait(FriendSheets.KEL_THROW, 14);
        chargeIn = rules().wait(FriendSheets.KEL_CHARGE, 130);
    }

    @Override
    protected void waited() {
        throwIn--;
        chargeIn--;
    }

    @Override
    protected void fightTick(LivingEntity target) {
        switch (act()) {
            case THROW -> {
                getNavigation().stop();
                face(target.position());
                if (actTicks == WIND_UP) {
                    level().addFreshEntity(KelBall.thrown(this, target));
                    playSe("blackspace.se.ba_basic_attack_kel", 1.1F, 1.1F + random.nextFloat() * 0.3F);
                }
                if (actTicks >= (ballsLeft > 1 ? WIND_UP + NEXT_BALL - 4 : THROW_END)) {
                    if (--ballsLeft > 0) {
                        setAct(Act.NONE);
                        setAct(Act.THROW);
                        // (Half wound up already for the next.)
                        actTicks = 4;
                    } else {
                        setAct(Act.NONE);
                        throwIn = holdForTests ? 0 : wait(FriendSheets.KEL_THROW, 24, 22);
                    }
                }
            }
            case CHARGE -> charge(target);
            default -> {
                Act told = told();
                if (told == Act.THROW || told == Act.CHARGE) {
                    start(told, target);
                } else if (holdForTests) {
                    getNavigation().stop();
                } else if (chargeIn <= 0 && rules().may(FriendSheets.KEL_CHARGE) && clear(target)) {
                    start(Act.CHARGE, target);
                } else if (throwIn <= 0 && distanceTo(target) < 26 && clear(target)) {
                    start(Act.THROW, target);
                } else {
                    keepAway(target, 7, 15, 1.1);
                }
            }
        }
    }

    private void start(Act act, LivingEntity target) {
        getNavigation().stop();
        face(target.position());
        ballsLeft = act == Act.THROW && !holdForTests && random.nextFloat() < (alone() ? 0.6F : 0.35F) ? 3 : 1;
        setAct(act);
        if (act == Act.CHARGE) {
            chargeIn = wait(FriendSheets.KEL_CHARGE, 230, 80);
            playSe("something.se.se_bs_airbeam", 1.1F, 0.6F);
        }
    }

    private void charge(LivingEntity target) {
        getNavigation().stop();
        face(target.position());
        int t = actTicks;
        if (level() instanceof ServerLevel level) {
            if (t < CHARGE_TICKS) {
                for (int i = 0; i < BOUNCES.length; i++) {
                    if (t == BOUNCES[i]) {
                        playSe("blackspace.se.ba_scatter", 1.2F, 0.7F + 0.16F * i);
                        level.sendParticles(ParticleTypes.CRIT, getX(), getY() + 0.1, getZ(), 6, 0.35, 0.05, 0.35, 0.15);
                    }
                }
                // Light drawn in to him, from nearer and nearer, thicker and thicker.
                double k = t / (double) CHARGE_TICKS, r = 2.6 * (1 - k) + 0.35;
                Vec3 hand = hand();
                for (int i = 0; i < 2 + (int) (k * 5); i++) {
                    double a = random.nextDouble() * Mth.TWO_PI, up = (random.nextDouble() - 0.4) * r;
                    level.sendParticles(new DustParticleOptions(random.nextFloat() < 0.6F ? VIOLET : CYAN, 1.0F + (float) k),
                            hand.x + Math.cos(a) * r, hand.y + up, hand.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
                }
                if (t == CHARGE_TICKS - 6) {
                    // (About to: seen, and heard.)
                    level.sendParticles(ParticleTypes.FLASH, hand.x, hand.y, hand.z, 1, 0, 0, 0, 0);
                    playSe("something.se.se_bs_airbeam", 1.3F, 1.6F);
                }
            } else if (t == CHARGE_TICKS) {
                level.addFreshEntity(KelBall.charged(this, target));
                playSe("blackspace.se.ba_basic_attack_kel", 1.6F, 0.7F);
                playSe("blackspace.se.se_impact2", 1.1F, 1.3F);
            }
        }
        if (t >= CHARGE_END) {
            setAct(Act.NONE);
            throwIn = wait(FriendSheets.KEL_THROW, 30, 20);
        }
    }

    /** Whether nothing stands between his hand and {@code target} (the hanging bars, a trunk). */
    private boolean clear(LivingEntity target) {
        return KelBall.clear(this, hand(), KelBall.middle(target));
    }

    /** Where the ball is in his hand. */
    Vec3 hand() {
        return position().add(0, 1.15, 0).add(Vec3.directionFromRotation(0, getYRot()).scale(0.45));
    }

    /** (Before the fight, as HERO whistles: bouncing a ball on the spot, as in their scene.) */
    @Override
    protected void shownTick() {
        super.shownTick();
        if (actTicks % 18 == 9) {
            playSe("blackspace.se.ba_scatter", 0.7F, 1);
        }
    }
}
