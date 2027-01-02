package com.omori.omorimod.friends;

import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.effect.StatDowns;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.FriendSheets;
import com.omori.omorimod.headspace.MariThrown;
import com.omori.omorimod.skill.SkillEffects;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

import java.util.Comparator;
import java.util.List;

/**
 * HERO?: keeps away and sees to the others. Every so often he jumps and throws one of the three (whoever is worst hurt, or
 * himself) a cookie, HERO's COOK as "Mari?"'s are: a quarter of its HEART back; and he whistles, and all three hit harder,
 * take less or go faster for a while (or that much more of it). OMORI come near him, or nobody but him left, he throws it
 * food out of the picnic's basket, each its own trouble as hers are, and nothing of OMORI's back.
 */
public class HeroBoss extends FriendBoss {

    /** The jump: crouching, off the ground, the cookie out of his hand, done. */
    public static final int CROUCHES = 5, COOKIE_OUT = 11, LANDED = 24;
    /** The whistle: turned all round as in their scene (a quarter each), heard, done. */
    public static final int WHISTLES = 12, WHISTLED = 34;
    public static final int FOOD_OUT = 8, FOOD_END = 15;
    /** What a cookie gives back; what the whistle gives and how long it lasts (ticks). */
    public static final float COOKIE = 0.25F;
    public static final int RAISED_TICKS = 18 * 20;
    /** OMORI this near him: food. */
    static final double NEAR = 7;
    /** The three things a whistle raises, and each one's colour. */
    public static final List<Holder<MobEffect>> RAISES = List.of(ModEffects.ATTACK_UP, ModEffects.DEFENSE_UP, ModEffects.SPEED_UP);
    private static final Vector3f[] COLOURS = {new Vector3f(0.95F, 0.2F, 0.2F), new Vector3f(0.25F, 0.5F, 1), new Vector3f(0.25F, 0.85F, 0.4F)};

    private int cookieIn = 200, whistleIn = 100, foodIn;

    public HeroBoss(EntityType<? extends HeroBoss> type, Level level) {
        super(type, level, FriendKind.HERO);
    }

    @Override
    protected void begins() {
        cookieIn = rules().wait(FriendSheets.HERO_COOKIE, 160);
        whistleIn = rules().wait(FriendSheets.HERO_WHISTLE, 110);
        foodIn = rules().wait(FriendSheets.HERO_FOOD, 20);
    }

    @Override
    protected void waited() {
        cookieIn--;
        whistleIn--;
        foodIn--;
    }

    @Override
    protected void fightTick(LivingEntity target) {
        switch (act()) {
            case COOKIE -> cookie();
            case WHISTLE -> {
                getNavigation().stop();
                if (actTicks == WHISTLES) {
                    whistle();
                }
                if (actTicks >= WHISTLED) {
                    setAct(Act.NONE);
                }
            }
            case FOOD -> {
                getNavigation().stop();
                face(target.position());
                if (actTicks == FOOD_OUT) {
                    level().addFreshEntity(HeroThrown.food(this, target));
                    playSe("blackspace.se.gen_swish", 0.8F, 1.4F);
                }
                if (actTicks >= FOOD_END) {
                    setAct(Act.NONE);
                    foodIn = holdForTests ? 0 : wait(FriendSheets.HERO_FOOD, 20, 14);
                }
            }
            default -> {
                Act told = told();
                boolean near = distanceTo(target) < NEAR || alone();
                if (told == Act.COOKIE || told == Act.WHISTLE || told == Act.FOOD) {
                    start(told);
                } else if (holdForTests) {
                    getNavigation().stop();
                } else if (cookieIn <= 0 && rules().may(FriendSheets.HERO_COOKIE) && hurtMost() != null) {
                    start(Act.COOKIE);
                } else if (whistleIn <= 0 && rules().may(FriendSheets.HERO_WHISTLE)) {
                    start(Act.WHISTLE);
                } else if (near && foodIn <= 0 && hasLineOfSight(target)) {
                    start(Act.FOOD);
                } else {
                    keepAway(target, alone() ? 5 : 9, 18, 1.1);
                }
            }
        }
    }

    private void start(Act act) {
        getNavigation().stop();
        setAct(act);
        if (act == Act.COOKIE) {
            // (The only one left gives himself his cookies less often: he could not be beaten otherwise.)
            cookieIn = rules().wait(FriendSheets.HERO_COOKIE, alone() ? 420 : 280 + random.nextInt(80));
        } else if (act == Act.WHISTLE) {
            whistleIn = rules().wait(FriendSheets.HERO_WHISTLE, alone() ? 400 : 240 + random.nextInt(80));
        }
    }

    /** Whoever of those still standing is worst hurt, if hurt enough for a cookie; or null. */
    private FriendBoss hurtMost() {
        return FriendsFight.standing((ServerLevel) level()).stream().filter(b -> b.getHealth() < b.getMaxHealth() * 0.8F)
                .min(Comparator.comparingDouble(b -> b.getHealth() / b.getMaxHealth())).orElse(null);
    }

    /** A jump, the cookie thrown from up there to whoever needs it most; his own he throws up and catches as he lands. */
    private void cookie() {
        getNavigation().stop();
        FriendBoss for_ = hurtMost();
        if (for_ == null) {
            for_ = this;
        }
        if (for_ != this) {
            face(for_.position());
        }
        if (actTicks == CROUCHES) {
            setDeltaMovement(getDeltaMovement().x, 0.52, getDeltaMovement().z);
            hasImpulse = true;
            playSe("blackspace.se.gen_jump", 1.1F, 1);
        } else if (actTicks == COOKIE_OUT) {
            playSe("mari.pocket", 0.8F, 1.2F);
            level().addFreshEntity(HeroThrown.cookie(this, for_));
        } else if (actTicks >= LANDED) {
            setAct(Act.NONE);
        }
    }

    /** A cookie got to {@code friend}: HERO's COOK over it and its sounds, as "Mari?"'s (MariThrown), and a quarter of its HEART back. */
    static void eats(FriendBoss friend) {
        friend.showAnimation(friend, "mari:cookies");
        friend.playSe("mari.cook", 1, 1);
        for (int bite : new int[]{10, 13, 16, 19}) {
            SkillEffects.later(bite, () -> {
                if (friend.isAlive()) {
                    friend.playSe("mari.munch", 1, 1);
                }
            });
        }
        SkillEffects.later(24, () -> {
            if (friend.isAlive() && !friend.isRemoved() && friend.level() instanceof ServerLevel level) {
                friend.heal(friend.getMaxHealth() * FoeRules.of(FriendKind.HERO).heals(FriendSheets.HERO_COOKIE));
                friend.playSe("mari.heart_heal", 1.2F, 1);
                level.sendParticles(ParticleTypes.HEART, friend.getX(), friend.getY(0.8), friend.getZ(), 8, 0.4, 0.4, 0.4, 0);
            }
        });
    }

    /** The whistle: one of the three things raised a tier (10 %, 20 %, 30 % at most) in all of them, for a while. */
    private void whistle() {
        playSe("blackspace.se.se_whistle_ems", 1.4F, 1);
        ServerLevel level = (ServerLevel) level();
        notes();
        List<FriendBoss> standing = FriendsFight.standing(level);
        // (Not what is as high as it goes already, if it can be helped.)
        List<Integer> open = java.util.stream.IntStream.range(0, RAISES.size()).boxed()
                .filter(i -> standing.stream().anyMatch(b -> StatDowns.tier(b, RAISES.get(i)) < StatDowns.MAX_TIER)).toList();
        int which = open.isEmpty() ? random.nextInt(RAISES.size()) : open.get(random.nextInt(open.size()));
        Holder<MobEffect> effect = RAISES.get(which);
        for (FriendBoss friend : standing) {
            int tier = Math.min(StatDowns.MAX_TIER, StatDowns.tier(friend, effect) + 1);
            friend.addEffect(new MobEffectInstance(effect, rules().lasts(FriendSheets.HERO_WHISTLE, RAISED_TICKS), tier - 1), this);
            friend.playSe("battle.stat_up", 0.8F, 1);
            for (int ring = 0; ring < 14; ring++) {
                double a = ring * Math.PI * 2 / 14;
                level.sendParticles(new DustParticleOptions(COLOURS[which], 1.5F), friend.getX() + Math.cos(a) * 0.7, friend.getY() + 0.1 + ring % 7 * 0.28,
                        friend.getZ() + Math.sin(a) * 0.7, 1, 0, 0.1, 0, 0);
            }
        }
    }

    private void notes() {
        ((ServerLevel) level()).sendParticles(ParticleTypes.NOTE, getX(), getY() + 2, getZ(), 6, 0.5, 0.25, 0.5, 1);
    }

    /** What he throws at OMORI: any of what "Mari?" throws at bullies. */
    MariThrown.Kind anyFood() {
        return MariThrown.Kind.AT_BULLIES[random.nextInt(MariThrown.Kind.AT_BULLIES.length)];
    }

    // ---------------------------------------------------------------- before the fight

    /** (He whistles, and the fight is on.) */
    @Override
    protected void shownTick() {
        super.shownTick();
        if (act() == Act.WHISTLE && actTicks == WHISTLES) {
            playSe("blackspace.se.se_whistle_ems", 1.6F, 1);
            notes();
        }
    }

    void whistles() {
        show(Act.WHISTLE);
    }
}
