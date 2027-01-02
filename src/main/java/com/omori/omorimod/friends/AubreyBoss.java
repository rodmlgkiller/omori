package com.omori.omorimod.friends;

import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.effect.StatDowns;
import com.omori.omorimod.foe.book.FriendSheets;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * AUBREY?: runs at OMORI and swings her bat at it (a good hit, thrown well back); and every so often stops, her way marked
 * on the ground before her, and dashes along it, the bat before her: whoever is still on it is hit harder, thrown further,
 * and left with its DEFENSE down (or down one more).
 */
public class AubreyBoss extends FriendBoss {

    static final double SPEED = 0.35;
    /** The swing: the bat raised, the blow, done. */
    public static final int RAISES = 11, SWUNG = 24;
    /** The dash: how long its way is marked (the last of it set, no more turning), how long and how fast she goes. */
    public static final int MARKED = 24, SET_FOR = 9, DASH_TICKS = 10;
    private static final double DASH_SPEED = 1.3;
    /** As far as she goes (blocks), and how wide on either side. */
    public static final double DASH_LENGTH = DASH_SPEED * DASH_TICKS, DASH_HALF = 1.1;
    public static final int RESTS = 26;
    public static final float DASH_SHARE = 0.2F;
    private static final double REACH = 3.2;

    private int swingIn, dashIn = 100;
    private final Set<UUID> dashed = new HashSet<>();

    public AubreyBoss(EntityType<? extends AubreyBoss> type, Level level) {
        super(type, level, FriendKind.AUBREY);
    }

    @Override
    protected void begins() {
        swingIn = rules().wait(FriendSheets.AUBREY_SWING, 10);
        dashIn = rules().wait(FriendSheets.AUBREY_DASH, 80);
    }

    @Override
    protected void waited() {
        swingIn--;
        dashIn--;
    }

    @Override
    protected void fightTick(LivingEntity target) {
        double distance = distanceTo(target);
        switch (act()) {
            case SWING -> {
                if (actTicks < RAISES) {
                    face(target.position());
                    if (distance > 2 && !holdForTests) {
                        // (Still coming as she raises it.)
                        getNavigation().moveTo(target, 0.75);
                    } else {
                        getNavigation().stop();
                    }
                } else {
                    getNavigation().stop();
                }
                if (actTicks == RAISES) {
                    swing();
                } else if (actTicks >= SWUNG) {
                    setAct(Act.NONE);
                    swingIn = wait(FriendSheets.AUBREY_SWING, 8, 14);
                }
            }
            case DASH_AIM -> {
                getNavigation().stop();
                if (actTicks <= MARKED - SET_FOR) {
                    boolean now = actTicks == MARKED - SET_FOR;
                    aimAt(target.position(), now);
                    if (now) {
                        playSe("something.se.se_bs_airbeam", 1.2F, 1.4F);
                    }
                }
                if (actTicks >= MARKED) {
                    dashed.clear();
                    setAct(Act.DASH);
                    playSe("blackspace.se.gen_swish", 1.5F, 0.6F);
                }
            }
            case DASH -> dash();
            case REST -> {
                getNavigation().stop();
                setDeltaMovement(0, getDeltaMovement().y, 0);
                if (actTicks >= RESTS) {
                    setAct(Act.NONE);
                    swingIn = 4;
                }
            }
            default -> {
                Act told = told();
                if (told == Act.SWING || told == Act.DASH_AIM) {
                    start(told, target);
                } else if (holdForTests) {
                    getNavigation().stop();
                } else if (dashIn <= 0 && rules().may(FriendSheets.AUBREY_DASH) && distance > 3.5 && distance < DASH_LENGTH + 1 && hasLineOfSight(target)) {
                    start(Act.DASH_AIM, target);
                } else if (distance < 2.9 && swingIn <= 0) {
                    start(Act.SWING, target);
                } else {
                    getLookControl().setLookAt(target, 30, 30);
                    if (distance > 1.9) {
                        getNavigation().moveTo(target, 1);
                    } else {
                        getNavigation().stop();
                        face(target.position());
                    }
                }
            }
        }
    }

    private void start(Act act, LivingEntity target) {
        setAct(act);
        if (act == Act.DASH_AIM) {
            dashIn = wait(FriendSheets.AUBREY_DASH, 130, 70);
            aimAt(target.position(), false);
            playSe("angry.shine", 1, 0.8F);
        }
    }

    /** The blow: whoever is before her within reach of the bat. */
    private void swing() {
        playSe("blackspace.se.gen_swish", 1.3F, 0.9F);
        Vec3 way = Vec3.directionFromRotation(0, getYRot());
        for (LivingEntity one : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(REACH), e -> e != this && strikes(e))) {
            Vec3 to = one.position().subtract(position());
            double across = to.horizontalDistance();
            if (across > REACH + one.getBbWidth() / 2 || Math.abs(to.y) > 2.2 || across > 0.4 && (to.x * way.x + to.z * way.z) / across < 0.35) {
                continue;
            }
            if (one.hurt(damageSources().mobAttack(this), damageTo(one))) {
                push(one, way, 1.5, 0.12);
                batHit(one, 1);
            }
        }
    }

    /** A tick of her dash: along her way as far as it goes, till something stops her; whoever is on it hit, once. */
    private void dash() {
        Vec3 way = Vec3.directionFromRotation(0, aim());
        boolean ends = actTicks > DASH_TICKS || horizontalCollision && actTicks > 2 || !FriendsFight.ground(position().add(way.scale(DASH_SPEED * 1.2)));
        if (ends) {
            setDeltaMovement(Vec3.ZERO);
            setAct(Act.REST);
            return;
        }
        setYRot(aim());
        yBodyRot = aim();
        setYHeadRot(aim());
        setDeltaMovement(way.x * DASH_SPEED, getDeltaMovement().y, way.z * DASH_SPEED);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new DustParticleOptions(PINK, 1.6F), getX(), getY() + 0.7, getZ(), 5, 0.35, 0.5, 0.35, 0);
            level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.1, getZ(), 2, 0.2, 0.05, 0.2, 0.02);
        }
        // (All she goes through this tick, not only where she is at the end of it.)
        for (LivingEntity one : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(DASH_HALF - getBbWidth() / 2, 0.2, DASH_HALF - getBbWidth() / 2)
                .expandTowards(way.scale(DASH_SPEED)), e -> e != this && strikes(e) && !dashed.contains(e.getUUID()))) {
            dashed.add(one.getUUID());
            if (one.hurt(damageSources().mobAttack(this), damageTo(one, rules().share(FriendSheets.AUBREY_DASH)))) {
                push(one, way, 2.1, 0.25);
                batHit(one, 1.4F);
                StatDowns.lower(one, ModEffects.DEFENSE_DOWN, 1, this);
            }
        }
    }

    private static void push(LivingEntity one, Vec3 way, double strength, double up) {
        one.knockback(strength, -way.x, -way.z);
        one.setDeltaMovement(one.getDeltaMovement().add(0, up, 0));
        one.hurtMarked = true;
    }

    private void batHit(LivingEntity one, float volume) {
        showAnimation(one, "something:123");
        playSe("blackspace.se.se_impact_double", volume, 1.1F);
        playSe("blackspace.se.se_impact2", 0.8F * volume, 1);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.CRIT, one.getX(), one.getY(0.6), one.getZ(), 14, 0.3, 0.3, 0.3, 0.4);
        }
    }

    /** For tests: whether that place is on the way marked. */
    public boolean onMarkedWay(Vec3 at) {
        Vec3 way = Vec3.directionFromRotation(0, aim()), to = at.subtract(position());
        double along = to.x * way.x + to.z * way.z, aside = Math.abs(to.x * way.z - to.z * way.x);
        return along > 0 && along < DASH_LENGTH && aside < DASH_HALF;
    }
}
