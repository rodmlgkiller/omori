package com.omori.omorimod.skill;

import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.effect.StatDowns;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.pocket.PocketUtil;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.stats.AsItComes;
import com.omori.omorimod.stats.OmoriArmor;
import com.omori.omorimod.stats.OmoriStats;
import com.omori.omorimod.stranger.StrangerFight;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;
import javax.annotation.Nullable;
import java.util.Arrays;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * What each skill does, as in OMORI's battles. Like in OMORI, the effect lands when the skill's animation gets there
 * ({@link Skill#effectDelayTicks()}), if the target is still there.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class SkillEffects {

    /**
     * HACK AWAY: three hits, starting with the animation's cuts 1-2 (640 ms), 3-4 (720 ms) and the final cut (320 ms).
     * A hit with two cuts deals its damage in two halves, each when its cut is fully drawn (ticks after the hit starts;
     * the client shows these animations one frame early, see SkillAnimations).
     */
    private static final int HACK_AWAY_HITS = 3;
    private static final int[] HACK_AWAY_HIT_START_TICKS = {0, 13, 27};
    private static final int[][] HACK_AWAY_CUT_LANDS_TICKS = {{3, 9}, {3, 9}, {2}};
    /**
     * FINAL STRIKE's cuts, in ticks after the cast: OMORI's animation 13 (OmoriSource) plays a knife hit and shakes the
     * screen on frames 1, 7, 13, 18, 23, 27, 31, 34, 37, 40, 42, 44, 47 and 49 (the big slash), 80 ms each.
     */
    private static final int[] FINAL_STRIKE_HIT_TICKS = {2, 11, 21, 29, 37, 43, 50, 54, 59, 64, 67, 70, 75, 78};
    /** The big slash deals 3 cuts' worth (the user's choice): the whole skill deals 16/14 of its OMORI damage. */
    private static final float FINAL_STRIKE_LAST_CUT = 3;
    /** RED HANDS hits while the hands hold the foe (they close in at 250 ms, writhe until 950 ms). */
    private static final int[] RED_HANDS_HIT_TICKS = {6, 10, 14, 18};
    /**
     * SUFFOCATE's fixed damage (OMORI: 400). In this mod's numbers 400 would be about 67 (OMORI's ATTACK is ~6 times the
     * attack damage attribute it gives here); the user chose 75.
     */
    public static final float SUFFOCATE_DAMAGE = 75;
    /** LUCKY SLICE throws the foe back this hard (a normal hit is 0.4; knockback resistance still applies). */
    private static final double LUCKY_SLICE_KNOCKBACK = 1.8;

    private static final class Pending {
        final Runnable action;
        /** Its number in the order they were queued (one queued by another one running: that one's). */
        final int stamp;
        int ticksLeft;

        Pending(Runnable action, int ticksLeft, int stamp) {
            this.action = action;
            this.ticksLeft = ticksLeft;
            this.stamp = stamp;
        }
    }

    /** Effects waiting for their animation. Only touched on the server thread. */
    private static final List<Pending> PENDING = new ArrayList<>();
    /** The number of the last queued; of the one running now (0: none). */
    private static int queued, running;

    private SkillEffects() {
    }

    /** Runs {@code action} in {@code ticks} server ticks (now if 0). Server thread. */
    public static void later(int ticks, Runnable action) {
        if (ticks <= 0) {
            action.run();
        } else {
            PENDING.add(new Pending(action, ticks, running > 0 ? running : ++queued));
        }
    }

    /** The number of the last effect queued so far (stranger/StrangerCocoon: what was on its way as it burst). */
    public static int queued() {
        return queued;
    }

    /** The number of the queued effect running now, 0 if none is. */
    public static int running() {
        return running;
    }

    public static boolean stillThere(LivingEntity target) {
        return target.isAlive() && !target.isRemoved();
    }

    /** Schedules the skill's effect on its target(s); a target that died or left in the meantime is spared. */
    static void schedule(Skill skill, ServerPlayer caster, List<LivingEntity> targets) {
        // Those that land more than one hit: all of them one hit to VULNERABLE (effect/Vulnerable: over with their last).
        int lastHit = skill == Skill.RED_HANDS ? RED_HANDS_HIT_TICKS[RED_HANDS_HIT_TICKS.length - 1]
                : skill == Skill.FINAL_STRIKE ? FINAL_STRIKE_HIT_TICKS[FINAL_STRIKE_HIT_TICKS.length - 1]
                : skill == Skill.HACK_AWAY ? hackAwayLastCut() : 0;
        if (lastHit > 0) {
            com.omori.omorimod.effect.Vulnerable.oneUse(caster, lastHit);
        }
        warn(skill, caster, targets);
        if (skill == Skill.RED_HANDS) {
            redHands(caster, targets.get(0));
            return;
        }
        if (skill == Skill.VERTIGO || skill == Skill.CRIPPLE || skill == Skill.SUFFOCATE) {
            fear(skill, caster, targets);
            return;
        }
        if (skill == Skill.FINAL_STRIKE) {
            finalStrike(caster, targets);
            return;
        }
        if (skill == Skill.EXPLOIT) {
            exploit(caster, targets.get(0));
            return;
        }
        if (skill == Skill.HACK_AWAY) {
            hackAway(caster, targets);
            return;
        }
        LivingEntity target = targets.get(0);
        later(skill.effectDelayTicks(), () -> {
            if (stillThere(target)) {
                apply(skill, caster, target);
            }
        });
    }

    /** A hit's damage of the skill as it is dealt to that one, before anything of its target's own (each hit, of the ones of many). */
    private static float hit(Skill skill, ServerPlayer caster, LivingEntity target) {
        float attack = AsItComes.hit(caster, target);
        Emotion feels = EmotionUtil.get(caster).family();
        return switch (skill) {
            case STAB -> attack * (feels == Emotion.SAD ? 2 : 1.5F);
            case BREAD_SLICE -> attack * 2.5F;
            case MOCK, TRICK, SHUN, RED_HANDS -> attack * 3;
            case PAINFUL_TRUTH -> attack * 2;
            // (LUCK on the same scale as ATTACK in the attack damage attribute: ATK / 10.)
            case LUCKY_SLICE -> (attack + AsItComes.points(caster, target, AsItComes.against(caster, target).luck())) * (feels == Emotion.HAPPY ? 2 : 1.5F);
            case HACK_AWAY -> attack * (feels == Emotion.ANGRY ? 2.25F : 2);
            // (Its SPEED in place of its ATTACK, its knife's part as it is.)
            case VERTIGO -> (attack + AsItComes.points(caster, target,
                    AsItComes.against(caster, target).speed() - OmoriStats.asItComes(caster).attack())) * 3;
            case CRIPPLE -> attack * 3.5F;
            case SUFFOCATE -> SUFFOCATE_DAMAGE * AsItComes.attackTimes(caster, target);
            default -> 0;
        };
    }

    /** The kind of damage of a hit of that skill's. */
    private static ResourceKey<DamageType> type(Skill skill, ServerPlayer caster) {
        return switch (skill) {
            case STAB -> EmotionUtil.get(caster).family() == Emotion.SAD ? OmoriDamageTypes.SKILL_PIERCING : OmoriDamageTypes.SKILL_CRITICAL;
            case TRICK, PAINFUL_TRUTH -> OmoriDamageTypes.SKILL_CERTAIN;
            case SUFFOCATE -> OmoriDamageTypes.SKILL_FIXED;
            default -> OmoriDamageTypes.SKILL;
        };
    }

    /** What EXPLOIT plays on whom it is cast on: the skill that exploits what that one feels (null: none). */
    @Nullable
    private static Skill exploits(LivingEntity target) {
        return switch (EmotionUtil.get(target).family()) {
            case HAPPY -> Skill.TRICK;
            case SAD -> Skill.SHUN;
            case ANGRY -> Skill.MOCK;
            default -> null;
        };
    }

    /**
     * What a skill of {@code caster}'s would take of {@code target}'s HEART, on average: {@code damage} of that kind, with
     * what emotions, stats up or down and its armor make of it (no MISS, no variance, a critical hit only if it always is one).
     */
    public static float expected(ServerPlayer caster, LivingEntity target, float damage, ResourceKey<DamageType> type) {
        DamageSource source = OmoriDamageTypes.source(caster, type);
        return afterArmor(target, com.omori.omorimod.stats.OmoriCombat.expectedIncoming(caster, target, damage,
                source.is(OmoriDamageTypes.ALWAYS_CRITICAL)), source);
    }

    /** ...and the whole of a FINAL STRIKE (its cuts: its share of what its armor leaves of it, the last one three's). */
    public static float expectedFinalStrike(ServerPlayer caster, LivingEntity target, float times) {
        float total = AsItComes.hit(caster, target) * (3 + EmotionUtil.get(caster).tier()) * times;
        float cuts = FINAL_STRIKE_HIT_TICKS.length - 1 + FINAL_STRIKE_LAST_CUT;
        float whole = afterArmor(target, total, OmoriDamageTypes.source(caster, OmoriDamageTypes.SKILL)) / FINAL_STRIKE_HIT_TICKS.length * cuts;
        return expected(caster, target, whole, OmoriDamageTypes.SKILL_ARMOR_APPLIED);
    }

    /** STRANGER told what of a skill cast at it is coming, before it lands (stranger/StrangerCocoon). */
    private static void warn(Skill skill, ServerPlayer caster, List<LivingEntity> targets) {
        for (LivingEntity target : targets) {
            if (!StrangerFight.fought(target)) {
                continue;
            }
            switch (skill) {
                case STAB, BREAD_SLICE, MOCK, LUCKY_SLICE, TRICK, PAINFUL_TRUTH, SHUN, VERTIGO, CRIPPLE, SUFFOCATE ->
                        StrangerFight.threatened(caster, target, expected(caster, target, hit(skill, caster, target), type(skill, caster)),
                                skill.effectDelayTicks());
                case RED_HANDS -> StrangerFight.threatened(caster, target,
                        RED_HANDS_HIT_TICKS.length * expected(caster, target, hit(skill, caster, target), type(skill, caster)),
                        RED_HANDS_HIT_TICKS[RED_HANDS_HIT_TICKS.length - 1]);
                case EXPLOIT -> {
                    Skill shown = exploits(target);
                    float damage = AsItComes.hit(caster, target) * (shown != null ? 3.5F : 2.5F);
                    StrangerFight.threatened(caster, target, expected(caster, target, damage, OmoriDamageTypes.SKILL),
                            shown == null ? Skill.EXPLOIT.effectDelayTicks() : shown.effectDelayTicks());
                }
                case FINAL_STRIKE -> StrangerFight.threatened(caster, target, expectedFinalStrike(caster, target, 1), finalStrikeLastCut());
                // (HACK AWAY's: as its hits are split, hackAway.)
                default -> {
                }
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) {
            return;
        }
        // Copy: an effect may schedule another.
        for (Pending pending : List.copyOf(PENDING)) {
            if (--pending.ticksLeft <= 0) {
                PENDING.remove(pending);
                int before = running;
                running = pending.stamp;
                try {
                    pending.action.run();
                } finally {
                    running = before;
                }
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        PENDING.clear();
        queued = running = 0;
    }

    private static void apply(Skill skill, ServerPlayer caster, LivingEntity target) {
        switch (skill) {
            case SAD_POEM -> sadPoem(caster, target);
            case STAB -> stab(caster, target);
            case BREAD_SLICE -> breadSlice(caster, target);
            case MOCK -> mock(caster, target);
            case HACK_AWAY -> hackAwayHit(caster, target, 1);
            // No potion particles: omori players see the eye instead (ObservedMarkers).
            case LUCKY_SLICE -> luckySlice(caster, target);
            case TRICK -> trick(caster, target);
            case PAINFUL_TRUTH -> painfulTruth(caster, target);
            case SHUN -> shun(caster, target);
            case STARE -> stare(caster, target);
            case EXPLOIT, FINAL_STRIKE, RED_HANDS, VERTIGO, CRIPPLE, SUFFOCATE -> {
                // Scheduled by their own methods (see schedule)
            }
            case OBSERVE -> target.addEffect(new MobEffectInstance(ModEffects.OBSERVED, ModEffects.OBSERVED_TICKS, 0,
                    false, false, true), caster);
        }
    }

    /**
     * SAD POEM: inflicts SAD. A target that is already sad gets sadder (SAD, DEPRESSED, MISERABLE); one that is
     * MISERABLE "can't get any sadder". Any other emotion is replaced by SAD.
     */
    private static void sadPoem(ServerPlayer caster, LivingEntity target) {
        Emotion current = EmotionUtil.get(target);
        Emotion next = current.family() != Emotion.SAD ? Emotion.SAD
                : current == Emotion.SAD ? Emotion.DEPRESSED
                : current == Emotion.DEPRESSED ? Emotion.MISERABLE
                : null;
        if (next == null || !EmotionUtil.canFeel(target, next)) {
            OmoriMessages.show(caster, Component.translatable("message." + OmoriMod.MOD_ID + ".skill.sad_poem.max",
                    target.getDisplayName()));
            return;
        }
        EmotionUtil.setAndSync(target, next);
    }

    /**
     * STAB: always a critical hit (see OmoriCombat). When OMORI is sad (SAD, DEPRESSED, MISERABLE) it deals ATTACK x 2
     * and ignores DEFENSE, here the target's armor; otherwise ATTACK x 1.5 against it. ATTACK is OMORI's attack damage
     * (knife + ATK/10, with its emotion).
     */
    private static void stab(ServerPlayer caster, LivingEntity target) {
        target.hurt(OmoriDamageTypes.source(caster, type(Skill.STAB, caster)), hit(Skill.STAB, caster, target));
    }

    /**
     * BREAD SLICE: ATTACK x 2.5 against the target's DEFENSE (armor); it can be critical by LUCK. A foe it defeats
     * leaves OMORI a slice of BREAD, and only then is the slice of bread shown on it.
     */
    private static void breadSlice(ServerPlayer caster, LivingEntity target) {
        target.hurt(OmoriDamageTypes.source(caster, OmoriDamageTypes.SKILL), hit(Skill.BREAD_SLICE, caster, target));
        if (target.isDeadOrDying()) {
            // Only then does the slice of bread appear on it (it shows while the foe falls).
            SkillUtil.showAnimation(caster, target, Skill.BREAD_SLICE, 1);
            PocketUtil.give(caster, PocketItem.BREAD);
        }
    }

    /**
     * MOCK: ATTACK x 3 against the target's DEFENSE (armor). An ANGRY (or ENRAGED, FURIOUS) foe is also MOCKED for a
     * minute: the damage it deals is greatly reduced (OMORI: "greatly reduce its ATTACK").
     */
    private static void mock(ServerPlayer caster, LivingEntity target) {
        // A MISS (see OmoriCombat) does nothing at all.
        boolean hit = target.hurt(OmoriDamageTypes.source(caster, OmoriDamageTypes.SKILL), hit(Skill.MOCK, caster, target));
        if (hit && stillThere(target) && EmotionUtil.get(target).family() == Emotion.ANGRY) {
            target.addEffect(new MobEffectInstance(ModEffects.MOCKED, ModEffects.MOCKED_TICKS), caster);
        }
    }

    /**
     * HACK AWAY: three hits, OMORI's five cuts split among up to three foes picked at random among the targets. The
     * whole animation plays on OMORI; on the foes, hit 1 is cuts 1-2, hit 2 cuts 3-4, hit 3 the big final cut. One
     * foe takes all three hits, two foes split them 2 + 1, three foes one each. A foe gone before its turn is
     * replaced by another one still standing.
     */
    private static void hackAway(ServerPlayer caster, List<LivingEntity> targets) {
        List<LivingEntity> shuffled = new ArrayList<>(targets);
        Collections.shuffle(shuffled, new Random(caster.getRandom().nextLong()));
        List<LivingEntity> foes = shuffled.subList(0, Math.min(HACK_AWAY_HITS, shuffled.size()));
        int[] foeOfHit = switch (foes.size()) {
            case 1 -> new int[]{0, 0, 0};
            case 2 -> new int[]{0, 0, 1};
            default -> new int[]{0, 1, 2};
        };
        SkillUtil.showAnimation(caster, caster, Skill.HACK_AWAY, 0);
        // (STRANGER told what of it is its own: stranger/StrangerCocoon.)
        for (int foe = 0; foe < foes.size(); foe++) {
            int which = foe, hits = (int) Arrays.stream(foeOfHit).filter(f -> f == which).count();
            LivingEntity target = foes.get(foe);
            if (StrangerFight.fought(target)) {
                StrangerFight.threatened(caster, target, hits * expected(caster, target, hit(Skill.HACK_AWAY, caster, target), OmoriDamageTypes.SKILL),
                        hackAwayLastCut());
            }
        }
        for (int hit = 0; hit < HACK_AWAY_HITS; hit++) {
            int part = hit + 1;
            LivingEntity planned = foes.get(foeOfHit[hit]);
            later(HACK_AWAY_HIT_START_TICKS[hit], () -> {
                LivingEntity target = stillThere(planned) ? planned
                        : targets.stream().filter(SkillEffects::stillThere).findAny().orElse(null);
                if (target == null) {
                    return;
                }
                SkillUtil.showAnimation(caster, target, Skill.HACK_AWAY, part);
                int[] cuts = HACK_AWAY_CUT_LANDS_TICKS[part - 1];
                for (int landsAt : cuts) {
                    later(landsAt, () -> {
                        if (stillThere(target)) {
                            hackAwayHit(caster, target, 1F / cuts.length);
                        }
                    });
                }
            });
        }
    }

    /** When HACK AWAY's last cut lands (ticks after it is cast). */
    private static int hackAwayLastCut() {
        int last = 0;
        for (int hit = 0; hit < HACK_AWAY_HITS; hit++) {
            for (int landsAt : HACK_AWAY_CUT_LANDS_TICKS[hit]) {
                last = Math.max(last, HACK_AWAY_HIT_START_TICKS[hit] + landsAt);
            }
        }
        return last;
    }

    /** One HACK AWAY hit, or a share of it: ATTACK x 2 against DEFENSE (armor), x 2.25 when OMORI is ANGRY. */
    private static void hackAwayHit(ServerPlayer caster, LivingEntity target, float share) {
        target.hurt(OmoriDamageTypes.source(caster, OmoriDamageTypes.SKILL), hit(Skill.HACK_AWAY, caster, target) * share);

    }

    /**
     * LUCKY SLICE: (ATTACK + LUCK) x 1.5 against DEFENSE (armor), x 2 when OMORI is HAPPY (or ECSTATIC, MANIC). "Acts
     * first": the foe is interrupted (see {@link Interruptions}) and thrown back hard.
     */
    private static void luckySlice(ServerPlayer caster, LivingEntity target) {
        boolean hit = target.hurt(OmoriDamageTypes.source(caster, OmoriDamageTypes.SKILL), hit(Skill.LUCKY_SLICE, caster, target));

        if (!hit || !stillThere(target)) {
            return;
        }
        Interruptions.interrupt(target);
        target.knockback(LUCKY_SLICE_KNOCKBACK, caster.getX() - target.getX(), caster.getZ() - target.getZ());
        // Players only move on their client: send them their new motion.
        target.hurtMarked = true;
    }

    /**
     * TRICK: ATTACK x 3 against DEFENSE (armor). A HAPPY (or ECSTATIC, MANIC) foe also has its SPEED greatly reduced
     * (SPEED DOWN straight to -30%, see StatDowns).
     */
    private static void trick(ServerPlayer caster, LivingEntity target) {
        // A "certain hit" in OMORI: it never misses.
        target.hurt(OmoriDamageTypes.source(caster, type(Skill.TRICK, caster)), hit(Skill.TRICK, caster, target));
        if (stillThere(target) && EmotionUtil.get(target).family() == Emotion.HAPPY) {
            StatDowns.lower(target, ModEffects.SPEED_DOWN, StatDowns.GREATLY, caster);
        }
    }

    /**
     * PAINFUL TRUTH: ATTACK x 2 against DEFENSE (armor); then OMORI and the foe become SAD. Someone already sad
     * (SAD, DEPRESSED, MISERABLE) stays as sad as it is.
     */
    private static void painfulTruth(ServerPlayer caster, LivingEntity target) {
        // A "certain hit" in OMORI: it never misses.
        target.hurt(OmoriDamageTypes.source(caster, type(Skill.PAINFUL_TRUTH, caster)), hit(Skill.PAINFUL_TRUTH, caster, target));
        for (LivingEntity saddened : List.of(caster, target)) {
            if (stillThere(saddened) && EmotionUtil.get(saddened).family() != Emotion.SAD
                    && EmotionUtil.canFeel(saddened, Emotion.SAD)) {
                EmotionUtil.setAndSync(saddened, Emotion.SAD);
            }
        }
    }

    /**
     * SHUN: ATTACK x 3 against DEFENSE (armor). A SAD (or DEPRESSED, MISERABLE) foe also has its DEFENSE greatly
     * reduced (DEFENSE DOWN straight to -30%, see StatDowns).
     */
    private static void shun(ServerPlayer caster, LivingEntity target) {
        boolean hit = target.hurt(OmoriDamageTypes.source(caster, OmoriDamageTypes.SKILL), hit(Skill.SHUN, caster, target));
        if (hit && stillThere(target) && EmotionUtil.get(target).family() == Emotion.SAD) {
            StatDowns.lower(target, ModEffects.DEFENSE_DOWN, StatDowns.GREATLY, caster);
        }
    }

    /** STARE: no damage; ATTACK, DEFENSE and SPEED of the foe all go down one tier (see StatDowns). */
    private static void stare(ServerPlayer caster, LivingEntity target) {
        StatDowns.lower(target, ModEffects.ATTACK_DOWN, 1, caster);
        StatDowns.lower(target, ModEffects.DEFENSE_DOWN, 1, caster, false);
        StatDowns.lower(target, ModEffects.SPEED_DOWN, 1, caster, false);
    }

    /**
     * EXPLOIT: ATTACK x 3.5 against DEFENSE (armor) on a HAPPY, SAD or ANGRY foe (any tier), ATTACK x 2.5 otherwise.
     * As in OMORI, it plays the skill that exploits that emotion (TRICK, SHUN, MOCK; their sound too) and hits when that
     * animation does; on other foes, a solid hit.
     */
    private static void exploit(ServerPlayer caster, LivingEntity target) {
        Skill shown = exploits(target);
        int part = shown == Skill.TRICK ? 1 : shown == Skill.SHUN ? 2 : shown == Skill.MOCK ? 3 : 0;
        SkillUtil.showAnimation(caster, target, Skill.EXPLOIT, part);
        ModSounds.playAt(target, ModSounds.forSkill(shown == null ? Skill.EXPLOIT : shown));
        later(shown == null ? Skill.EXPLOIT.effectDelayTicks() : shown.effectDelayTicks(), () -> {
            if (stillThere(target)) {
                float damage = AsItComes.hit(caster, target) * (shown != null ? 3.5F : 2.5F);
                target.hurt(OmoriDamageTypes.source(caster, OmoriDamageTypes.SKILL), damage);
            }
        });
    }

    /**
     * FINAL STRIKE: every foe in sight takes ATTACK x 3 against DEFENSE (armor) when OMORI is NEUTRAL, x 4 / 5 / 6 at
     * the 1st / 2nd / 3rd stage of any EMOTION, split evenly among the animation's 14 cuts: each cut hits when it is
     * drawn, with OMORI's knife sound (emotion counted on each cut). The last cut, the big slash, hits 3 times as hard.
     * Each cut rolls its own HIT and critical (the user's choice; OMORI rolls once for the whole strike).
     */
    private static void finalStrike(ServerPlayer caster, List<LivingEntity> targets) {
        for (LivingEntity target : targets) {
            SkillUtil.showAnimation(caster, target, Skill.FINAL_STRIKE);
        }
        for (int cut = 0; cut < FINAL_STRIKE_HIT_TICKS.length; cut++) {
            // The last cut, the big slash, hits 3 times as hard as the others.
            float weight = cut == FINAL_STRIKE_HIT_TICKS.length - 1 ? FINAL_STRIKE_LAST_CUT : 1;
            later(FINAL_STRIKE_HIT_TICKS[cut], () -> {
                for (LivingEntity target : targets) {
                    if (stillThere(target)) {
                        float total = AsItComes.hit(caster, target) * (3 + EmotionUtil.get(caster).tier());
                        // Like OMORI ("ATTACK x n - DEFENSE" once): the armor reduces the whole strike once, and each
                        // cut deals its share of what is left (so small cuts aren't reduced more than one big hit).
                        float damage = afterArmor(target, total, OmoriDamageTypes.source(caster, OmoriDamageTypes.SKILL))
                                / FINAL_STRIKE_HIT_TICKS.length * weight;
                        // A MISS plays its own sound (see OmoriCombat).
                        if (target.hurt(OmoriDamageTypes.source(caster, OmoriDamageTypes.SKILL_ARMOR_APPLIED), damage)) {
                            ModSounds.playAt(target, ModSounds.KNIFE_HIT);
                        }
                    }
                }
            });
        }
    }

    /** When each of FINAL STRIKE's cuts falls (ticks after it begins): its OMORI's arm, client/FollowUpClient. */
    public static int[] finalStrikeCuts() {
        return FINAL_STRIKE_HIT_TICKS.clone();
    }

    /** When FINAL STRIKE's last cut, the big slash, falls (ticks after it begins). */
    public static int finalStrikeLastCut() {
        return FINAL_STRIKE_HIT_TICKS[FINAL_STRIKE_HIT_TICKS.length - 1];
    }

    /** FINAL STRIKE's animation over one foe only (OMORI's follow-up: followup/FollowUps, which has its cuts fall: {@link #finalStrikeCut}). */
    public static void finalStrikeShown(ServerPlayer caster, LivingEntity target) {
        SkillUtil.showAnimation(caster, target, Skill.FINAL_STRIKE);
    }

    /**
     * One of FINAL STRIKE's cuts on one foe only (OMORI's follow-up: followup/FollowUps), now: as the skill's (its share of
     * what the armor leaves of ATTACK x 3, 4, 5 or 6 by OMORI's emotion's stage, {@code times} as hard; the last one three
     * cuts' worth), and of that, {@code share}; its knife heard as it lands. {@code mistimed}: one its player did not time
     * (followup/StrikeTiming): never critical, its damage shown in grey (OmoriDamageTypes.SKILL_MISTIMED), its knife
     * heard dull. Whether it landed.
     */
    public static boolean finalStrikeCut(ServerPlayer caster, LivingEntity target, int cut, float times, float share, boolean mistimed) {
        if (!stillThere(target) || !caster.isAlive() || caster.isRemoved()) {
            return false;
        }
        float weight = cut == FINAL_STRIKE_HIT_TICKS.length - 1 ? FINAL_STRIKE_LAST_CUT : 1;
        float total = AsItComes.hit(caster, target) * (3 + EmotionUtil.get(caster).tier()) * times;
        float damage = afterArmor(target, total, OmoriDamageTypes.source(caster, OmoriDamageTypes.SKILL)) / FINAL_STRIKE_HIT_TICKS.length * weight * share;
        if (!target.hurt(OmoriDamageTypes.source(caster, mistimed ? OmoriDamageTypes.SKILL_MISTIMED : OmoriDamageTypes.SKILL_ARMOR_APPLIED), damage)) {
            return false;
        }
        if (mistimed) {
            target.level().playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.KNIFE_HIT, net.minecraft.sounds.SoundSource.PLAYERS, 0.45F, 0.7F);
        } else {
            ModSounds.playAt(target, ModSounds.KNIFE_HIT);
        }
        return true;
    }

    /**
     * {@code damage} after the target's armor, as a hit of {@code source} would take it (omori players: OmoriArmor), and
     * after what its emotion makes of what it takes (SAD less, ANGRY more: EmotionEffects#damageTaken, which a hit with
     * its armor already worked out goes by unseen, as one that has no armor in its way).
     */
    private static float afterArmor(LivingEntity target, float damage, DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_ARMOR)) {
            return damage;
        }
        float left = OmoriArmor.applies(target) ? OmoriArmor.damageAfterAbsorb(target, damage, source)
                : CombatRules.getDamageAfterAbsorb(target, damage, source, target.getArmorValue(),
                (float) target.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
        return (float) (left * com.omori.omorimod.stats.EmotionEffects.damageTaken(EmotionUtil.get(target)));
    }

    /**
     * What is left of {@code damage} of a skill of {@code caster}'s once {@code target}'s armor and what it feels have had
     * their say (followup/HappyFollowUps: FRENZY's cuts, all of them reckoned at once, as FINAL STRIKE's are).
     */
    public static float afterArmorOf(ServerPlayer caster, LivingEntity target, float damage) {
        return afterArmor(target, damage, OmoriDamageTypes.source(caster, OmoriDamageTypes.SKILL));
    }

    /**
     * RED HANDS: 4 hits of ATTACK x 3 against DEFENSE (armor) on one foe, while the red hands hold it (OMORI: 4
     * "action effect"s of "a.atk * 3 - b.def").
     */
    private static void redHands(ServerPlayer caster, LivingEntity target) {
        for (int hitAt : RED_HANDS_HIT_TICKS) {
            later(hitAt, () -> {
                if (stillThere(target)) {
                    target.hurt(OmoriDamageTypes.source(caster, OmoriDamageTypes.SKILL), hit(Skill.RED_HANDS, caster, target));
                }
            });
        }
    }

    /**
     * The fears, on every foe in sight once the fear fades (OMORI's VERTIGO, CRIPPLE, SUFFOCATE):
     * <ul>
     *     <li>VERTIGO: SPEED x 3 against DEFENSE (armor), and ATTACK greatly reduced. SPEED counts like ATTACK does
     *     in the attack damage attribute: OMORI's attack damage with SPEED / 10 in place of ATTACK / 10.</li>
     *     <li>CRIPPLE: ATTACK x 3.5 against DEFENSE (armor), and SPEED greatly reduced.</li>
     *     <li>SUFFOCATE: 400 damage in OMORI's numbers, ignoring DEFENSE (armor), and DEFENSE greatly reduced.</li>
     * </ul>
     */
    private static void fear(Skill skill, ServerPlayer caster, List<LivingEntity> targets) {
        for (LivingEntity target : targets) {
            SkillUtil.showAnimation(caster, target, skill);
        }
        later(skill.effectDelayTicks(), () -> {
            for (LivingEntity target : targets) {
                if (!stillThere(target)) {
                    continue;
                }
                // A MISS (see OmoriCombat) leaves the stat alone too.
                boolean hit = target.hurt(OmoriDamageTypes.source(caster, type(skill, caster)), hit(skill, caster, target));
                if (hit && stillThere(target)) {
                    StatDowns.lower(target, skill == Skill.VERTIGO ? ModEffects.ATTACK_DOWN
                            : skill == Skill.CRIPPLE ? ModEffects.SPEED_DOWN : ModEffects.DEFENSE_DOWN, StatDowns.GREATLY, caster);
                }
            }
        });
    }
}
