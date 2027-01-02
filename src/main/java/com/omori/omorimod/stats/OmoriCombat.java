package com.omori.omorimod.stats;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.effect.StatDowns;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.popup.Popup;
import com.omori.omorimod.network.SlashPayload;
import com.omori.omorimod.network.ShakePayload;
import com.omori.omorimod.popup.Popups;
import com.omori.omorimod.skill.OmoriDamageTypes;
import com.omori.omorimod.skill.Interruptions;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * OMORI combat rules. Following OMORI's formula, damage = (damage x emotion x critical x variance) + critical bonus:
 * <ul>
 *     <li>Emotion: emotional advantage between any attacker and target with emotions (see {@link EmotionCombat}).</li>
 *     <li>For damage dealt by an omori player (projectiles included): HIT chance in % to land, otherwise MISS...;
 *     LUCK chance in % of a critical hit (x1.5, then +2).</li>
 *     <li>Damage dealt by or to an omori player varies randomly by -20% to +20%.</li>
 *     <li>Anyone SAD / DEPRESSED / MISERABLE (omori or not) takes part of its HP damage from JUICE instead; with
 *     emotions.multiplyDamageTaken, anyone SAD or ANGRY takes less or more damage instead of its DEFENSE changing.</li>
 *     <li>Against one of the mod's own (AsItComes), all that OMORI's stats do is as with the tables as they come.</li>
 * </ul>
 * It also sends the damage / heal props the omori players see.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class OmoriCombat {

    private static final float VARIANCE = 0.2F;
    public static final float CRIT_MULTIPLIER = 1.5F, CRIT_BONUS = 2;
    /** Vanilla ignores hits while the target is still flashing from the last one (unless they hit harder). */
    private static final int HURT_COOLDOWN_TICKS = 10;
    private static final int VANILLA_INVULNERABILITY_TICKS = 20;
    /** An omori hit blocks further damage for at most this share of the attacker's attack cooldown. */
    private static final float MAX_INVULNERABILITY_SHARE = 0.8F;
    /** Targets whose damage being dealt right now is a critical hit: its prop is drawn in a deeper red. Server thread. */
    private static final Set<LivingEntity> CRITICAL_HITS = Collections.newSetFromMap(new WeakHashMap<>());
    /**
     * Targets whose damage being dealt right now is to be shown as this much, whatever of it they are left to take
     * (followup/AngryFollowUps: a blow of TERMINATE's on one that is not to die of it before its last). Server thread.
     */
    private static final java.util.Map<LivingEntity, Float> SHOWN_AS = new WeakHashMap<>();

    /** The damage being dealt to that one right now is to be shown as that much (said by more than one: the most of them). */
    public static void showAs(LivingEntity target, float amount) {
        SHOWN_AS.merge(target, amount, Math::max);
    }

    /** ...or as nothing: none of it is to be taken (stranger/StrangerCocoon). */
    public static void showNothing(LivingEntity target) {
        SHOWN_AS.remove(target);
        CRITICAL_HITS.remove(target);
    }


    private OmoriCombat() {
    }

    // Lowest priority: other mods' changes to the base damage come first, then the OMORI rules.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        CRITICAL_HITS.remove(target);
        SHOWN_AS.remove(target);
        if (event.getSource().is(OmoriDamageTypes.EXACT)) {
            // (Exactly what it says: a glitch's.)
            return;
        }
        Entity source = event.getSource().getEntity();
        ServerPlayer attacker = omoriPlayer(source);
        boolean omoriInvolved = attacker != null || omoriPlayer(target) != null;
        RandomSource random = target.getRandom();

        // OBSERVED attackers (OBSERVE) miss omori players most of the time, in melee or with projectiles (whose
        // source entity is the shooter). Outside the target's hurt cooldown, like any miss.
        if (omoriPlayer(target) != null && source instanceof LivingEntity observed && observed != target
                && observed.hasEffect(ModEffects.OBSERVED) && target.invulnerableTime <= HURT_COOLDOWN_TICKS
                && random.nextFloat() < ModEffects.OBSERVED_MISS_CHANCE) {
            event.setCanceled(true);
            Popups.showAround(target, Popup.MISS, 0);
            ModSounds.playAt(target, ModSounds.MISS);
            return;
        }
        // Interrupted by LUCKY SLICE: its attacks come to nothing for a moment.
        if (source instanceof LivingEntity interrupted && interrupted != target && Interruptions.isInterrupted(interrupted)) {
            event.setCanceled(true);
            return;
        }

        double emotion = source != null && source != target
                ? EmotionCombat.damageMultiplier(EmotionUtil.get(source), EmotionUtil.get(target)) : 1;
        // (counted: a blow that is a critical hit's worth already, MEMENTO MORI's: shown and heard as one, made no more of.)
        boolean critical = false, counted = false;
        // (What a critical hit adds: as much more or less as its OMORI hits with its tables as they are; AsItComes.)
        float bonus = 0;
        if (attacker != null && attacker != target && event.getSource().is(OmoriDamageTypes.IS_SKILL)) {
            // Like OMORI's "physical" skills: they can MISS by HIT (lower when HAPPY), except the certain hits (TRICK,
            // PAINFUL TRUTH, FINAL STRIKE's cuts after their roll). Critical: always (STAB), never (SUFFOCATE's fixed
            // damage), otherwise by LUCK (higher when HAPPY), like any hit.
            if (!event.getSource().is(OmoriDamageTypes.CERTAIN_HIT) && !rollSkillHit(attacker, target)) {
                event.setCanceled(true);
                return;
            }
            counted = event.getSource().is(OmoriDamageTypes.CRITICAL_COUNTED);
            critical = !counted && (event.getSource().is(OmoriDamageTypes.ALWAYS_CRITICAL)
                    || !event.getSource().is(OmoriDamageTypes.FIXED_DAMAGE) && !event.getSource().is(OmoriDamageTypes.NEVER_CRITICAL)
                    && random.nextDouble() * 100 < AsItComes.against(attacker, target).luck());
            bonus = critical ? critBonus(attacker, target) : 0;
            if (critical || counted) {
                ModSounds.playAt(target, ModSounds.CRITICAL_HIT);
            }
        } else if (attacker != null && attacker != target && target.invulnerableTime <= HURT_COOLDOWN_TICKS) {
            OmoriStats stats = AsItComes.against(attacker, target);
            if (random.nextDouble() * 100 >= stats.hit()) {
                event.setCanceled(true);
                Popups.showAround(target, Popup.MISS, 0);
                ModSounds.playAt(target, ModSounds.MISS, BasicCut.pitch(attacker));
                return;
            }
            if (event.getSource().getDirectEntity() == attacker) {
                event.getContainer().setPostAttackInvulnerabilityTicks(postAttackInvulnerability(attacker));
            }
            // (A stab of a SAD OMORI's STABBING STANCE is always one: followup/SadFollowUps.)
            critical = com.omori.omorimod.followup.SadFollowUps.stabs(attacker, target) || random.nextDouble() * 100 < stats.luck();
            if (critical) {
                bonus = critBonus(attacker, target);
                ModSounds.playAt(target, ModSounds.CRITICAL_HIT, BasicCut.pitch(attacker));
            }
        }
        double mocked = statMultipliers(source, target);
        if (!omoriInvolved && emotion == 1 && mocked == 1) {
            return;
        }
        // While the target is still invulnerable from the last hit, vanilla only lets a stronger hit through: the variance
        // takes its lowest value then, so an equal hit never beats the one that opened the window (even a low roll).
        boolean inIframes = target.invulnerableTime > HURT_COOLDOWN_TICKS && !event.getSource().is(DamageTypeTags.BYPASSES_COOLDOWN);
        double variance = !omoriInvolved || event.getSource().is(OmoriDamageTypes.FIXED_DAMAGE) ? 1
                : inIframes ? 1 - VARIANCE : 1 + (random.nextDouble() * 2 - 1) * VARIANCE;
        if (critical || counted) {
            CRITICAL_HITS.add(target);
        }
        double amount = event.getAmount() * emotion * mocked * (critical ? CRIT_MULTIPLIER : 1) * variance;
        event.setAmount(DamageSanity.check((float) (amount + bonus), event.getAmount(), "incoming damage", target, event.getSource()));
    }

    /** What a critical hit of {@code attacker}'s adds to it on {@code target}. */
    public static float critBonus(LivingEntity attacker, LivingEntity target) {
        return CRIT_BONUS * AsItComes.attackTimes(attacker, target);
    }

    /**
     * What ATTACK down (or MOCKED) and up of who hits, DEFENSE down and up of whom it hits, and SNO-CONEs make of a hit:
     * ATTACK DOWN / MOCKED (MOCK on an ANGRY foe): it hits weaker, whoever it hits. They don't add up: like OMORI, ATTACK
     * never goes lower than -30%. DEFENSE DOWN: the target takes more.
     */
    private static double statMultipliers(@javax.annotation.Nullable Entity source, LivingEntity target) {
        double mocked = 1;
        if (source instanceof LivingEntity attackerEntity) {
            mocked = Math.min(StatDowns.multiplier(attackerEntity, ModEffects.ATTACK_DOWN),
                    attackerEntity.hasEffect(ModEffects.MOCKED) ? ModEffects.MOCKED_DAMAGE_MULTIPLIER : 1);
        }
        if (source instanceof LivingEntity attackerEntity) {
            // ATTACK UP (HERO?'s whistle): harder.
            mocked *= 2 - StatDowns.multiplier(attackerEntity, ModEffects.ATTACK_UP);
        }
        mocked *= 2 - StatDowns.multiplier(target, ModEffects.DEFENSE_DOWN);
        // DEFENSE UP (MILK): the target takes less. SNO-CONE: hits 20% harder, takes 20% less.
        mocked *= StatDowns.multiplier(target, ModEffects.DEFENSE_UP);
        if (source instanceof LivingEntity attackerEntity && attackerEntity.hasEffect(ModEffects.SNO_CONE)) {
            mocked *= 1 + ModEffects.SNO_CONE_BOOST;
        }
        if (target.hasEffect(ModEffects.SNO_CONE)) {
            mocked /= 1 + ModEffects.SNO_CONE_BOOST;
        }
        return mocked;
    }

    /**
     * What {@code damage} of a skill of {@code attacker}'s comes to on {@code target} before its armor, on average (no
     * variance, no critical by LUCK): the emotions, the stats up and down, and its critical hit if it always is one.
     */
    public static float expectedIncoming(LivingEntity attacker, LivingEntity target, float damage, boolean critical) {
        double amount = damage * EmotionCombat.damageMultiplier(EmotionUtil.get(attacker), EmotionUtil.get(target))
                * statMultipliers(attacker, target) * (critical ? CRIT_MULTIPLIER : 1);
        return (float) amount + (critical ? critBonus(attacker, target) : 0);
    }

    /**
     * Whether a skill of an omori player hits {@code target}: OMORI's HIT chance
 (in %, lowered by HAPPY, ECSTATIC,
     * MANIC). A miss shows the MISS prop and sound.
     */
    private static boolean rollSkillHit(ServerPlayer attacker, LivingEntity target) {
        if (target.getRandom().nextDouble() * 100 < AsItComes.against(attacker, target).hit()) {
            return true;
        }
        Popups.showAround(target, Popup.MISS, 0);
        ModSounds.playAt(target, ModSounds.MISS);
        return false;
    }

    /**
     * The invulnerability a melee hit of an omori player leaves: at most 80% of its attack cooldown, so a faster
     * attack speed is never wasted. Vanilla sets 20 ticks but only blocks damage while more than 10 are left.
     */
    public static int postAttackInvulnerability(Player attacker) {
        int blocking = (int) (attacker.getCurrentItemAttackStrengthDelay() * MAX_INVULNERABILITY_SHARE);
        return HURT_COOLDOWN_TICKS + Math.min(blocking, VANILLA_INVULNERABILITY_TICKS - HURT_COOLDOWN_TICKS);
    }

    /** None of the blows of one of OMORI's enemies, whatever they are, for whoever it is to have nothing to do with (omori-foes.toml). */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onFoeBlow(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof com.omori.omorimod.foe.OmoriFoe foe && foe != event.getEntity() && foe.ignores(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    /**
     * One of OMORI's enemies with more HEART than a mob can have (OmoriFoe#heartScale): as much less of each hit. And
     * between an OMORI and OMORI?, whose blows are reckoned as they come: that share of the HEART whom they hit has
     * (AsItComes; what the mod's other enemies do to an OMORI is so already, as they hit). Before either, an OMORI's basic
     * hit is as much harder or softer as it swings slower or faster than it would as it comes (AsItComes#swings): here,
     * past the armor, which takes more of a light blow than of a heavy one.
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onFoeDamagePre(LivingDamageEvent.Pre event) {
        ServerPlayer striker = com.omori.omorimod.item.KnifeRules.knifeHit(event.getSource(), event.getEntity());
        if (striker != null) {
            event.setNewDamage(event.getNewDamage() * AsItComes.swings(striker, event.getEntity()));
        }
        if (event.getEntity() instanceof com.omori.omorimod.foe.OmoriFoe foe) {
            // (And what the settings say it does not feel of it: omori-foes.toml.)
            event.setNewDamage(event.getNewDamage() / foe.heartScale() * foe.felt(event.getSource().getEntity()));
            if (event.getSource().getEntity() instanceof LivingEntity by) {
                foe.provoked(by);
            }
        } else if (!event.getSource().is(OmoriDamageTypes.EXACT) && AsItComes.reckoned(event.getSource().getEntity(), event.getEntity())) {
            event.setNewDamage(event.getNewDamage() * AsItComes.heartTimes(event.getEntity()));
        }
    }

    /**
     * After armor and before what may keep it from dying (LOWEST): an OMORI's basic hit that does harm takes at least so much
     * (stats.basicLeast: 3; of one of the mod's own always that), whatever armor, DEFENSE or a foe's emotion leave of it (its
     * miss and a parry of it are still nothing; onDamagePre takes the emotion's share off after this, so it is put in
     * beforehand). Not on STRANGER: they get to it without its DEFENSE, a share of them (OmoriArmor#damageAfterAbsorb).
     */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onBasicHit(LivingDamageEvent.Pre event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide() || event.getNewDamage() <= 0 || target instanceof com.omori.omorimod.headspace.StrangerPlayer
                || com.omori.omorimod.item.KnifeRules.knifeHit(event.getSource(), target) == null) {
            return;
        }
        double taken = event.getSource().is(DamageTypeTags.BYPASSES_ARMOR) ? 1 : EmotionEffects.damageTaken(EmotionUtil.get(target));
        // (And OMORI?, whichever of the two it is: omori-foes.toml.)
        float scale = target instanceof com.omori.omorimod.foe.OmoriFoe foe ? foe.heartScale() / Math.max(0.001F, foe.felt(event.getSource().getEntity()))
                : 1 / Math.max(0.001F, com.omori.omorimod.twoside.MirrorRules.times(event.getSource(), target));
        ServerPlayer attacker = omoriPlayer(event.getSource().getEntity());
        double most = attacker != null && AsItComes.fight(attacker, target)
                ? OmoriStatsConfig.DEFAULT_BASIC_LEAST * AsItComes.swings(attacker, target) * AsItComes.heartTimes(target) : OmoriStatsConfig.basicLeast();
        float least = (float) (most / scale / Math.max(0.01, taken));
        if (event.getNewDamage() < least) {
            event.setNewDamage(least);
        }
    }

    /**
     * After armor and before absorption: anyone SAD / ANGRY takes less / more (emotions.multiplyDamageTaken, see
     * EmotionEffects#damageTaken); anyone sad (omori or not, mobs too) pays part of the HP damage with JUICE, while it
     * lasts. Only omori players see it happen.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamagePre(LivingDamageEvent.Pre event) {
        felt(event);
        // (And that done with, what is left of it: an ulti's on a player it is not to kill at once.)
        com.omori.omorimod.followup.OneShotGuard.onDamage(event);
    }

    private static void felt(LivingDamageEvent.Pre event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide() || event.getNewDamage() <= 0 || event.getSource().is(OmoriDamageTypes.EXACT)) {
            return;
        }
        // SAD / ANGRY (emotions.multiplyDamageTaken): less or more of what armor would take from, for anyone feeling it.
        double taken = EmotionEffects.damageTaken(EmotionUtil.get(entity));
        if (taken != 1 && !event.getSource().is(DamageTypeTags.BYPASSES_ARMOR)) {
            event.setNewDamage(DamageSanity.check((float) (event.getNewDamage() * taken), event.getNewDamage(),
                    "emotion damage taken", entity, event.getSource()));
        }
        double share = EmotionEffects.of(EmotionUtil.get(entity)).juiceShare();
        Juice juice = JuiceUtil.get(entity);
        if (share <= 0 || juice.current() <= 0) {
            return;
        }
        float damage = event.getNewDamage();
        // JUICE is whole points: the share is rounded up, and whatever JUICE can't cover stays HP damage. (A point of it
        // for a point of HEART; of an OMORI's with other tables, for as much of its HEART as a point was: AsItComes.)
        double each = AsItComes.heartPerJuice(entity);
        int juicePaid = (int) Math.min(juice.current(), Math.ceil(damage * share / each));
        event.setNewDamage(DamageSanity.check((float) Math.max(0, damage - Math.min(damage * share, juicePaid * each)), damage,
                "juice share", entity, event.getSource()));
        JuiceUtil.setAndSync(entity, juice.withCurrent(juice.current() - juicePaid));
    }

    /**
     * Every knife swing at a living entity shows OMORI's slash on it (to everyone watching, and over the screen of a
     * player that is hit), each its own way ({@link BasicCut}), and every swing of STRANGER's GARDEN SHEARS, whoever's, their
     * cut. Hitting something that can't be hurt (invulnerable mob, creative player...) is a MISS.
     */
    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        ServerPlayer attacker = omoriPlayer(event.getEntity());
        if (attacker == null && event.getEntity() instanceof ServerPlayer holder && com.omori.omorimod.item.GardenShearsItem.heldBy(holder)) {
            attacker = holder;
        }
        if (attacker == null || !(event.getTarget() instanceof LivingEntity target)) {
            return;
        }
        // (Which knife it swings: the RED KNIFE's slash is red; the GARDEN SHEARS have their own cut, not a knife's. A stab of a
        // SAD OMORI's STABBING STANCE has its own cut, as it lands: followup/SadFollowUps.)
        int which = BasicCut.swings(attacker);
        if (!com.omori.omorimod.followup.SadFollowUps.stabbing(attacker)) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(target, com.omori.omorimod.item.GardenShearsItem.heldBy(attacker)
                    ? new SlashPayload(target.getId(), SlashPayload.SHEARS)
                    : new SlashPayload(target.getId(), com.omori.omorimod.item.KnifeRules.kind(attacker).ordinal(), which));
        }
        if (target.isInvulnerableTo(attacker.damageSources().playerAttack(attacker))) {
            Popups.showAround(target, Popup.MISS, 0);
            ModSounds.playAt(target, ModSounds.MISS, BasicCut.pitch(attacker));
        }
    }

    /**
     * The HP damage actually taken, shown over the entity to everyone around when an omori player is involved: it
     * hit, or it was hit (an omori sees its own over its portrait).
     */
    @SubscribeEvent
    public static void onDamageTaken(LivingDamageEvent.Post event) {
        // (Of HEART over a mob's: as much as it took of it, OmoriFoe#heartScale.)
        Float as = SHOWN_AS.remove(event.getEntity());
        int shown = Popup.displayAmount((as != null ? as : event.getNewDamage())
                * (event.getEntity() instanceof com.omori.omorimod.foe.OmoriFoe foe ? foe.heartScale() : 1));
        if (shown <= 0) {
            return; // e.g. all of it went to JUICE, which shows its own prop
        }
        LivingEntity target = event.getEntity();
        ServerPlayer attacker = omoriPlayer(event.getSource().getEntity());
        // (A blow of the GARDEN SHEARS itself, not of a skill: shown and heard as a knife's.)
        boolean shears = event.getSource().getEntity() instanceof LivingEntity swinger && swinger != target
                && event.getSource().getDirectEntity() == swinger && !event.getSource().is(OmoriDamageTypes.IS_SKILL)
                && com.omori.omorimod.item.GardenShearsItem.heldBy(swinger);
        if ((attacker != null && attacker != target) || omoriPlayer(target) != null || shears) {
            // (A cut of the follow-up FINAL STRIKE its player did not time: in grey.)
            boolean critical = CRITICAL_HITS.remove(target);
            Popups.showAround(target, event.getSource().is(OmoriDamageTypes.SKILL_MISTIMED) ? Popup.HP_WEAK : critical ? Popup.HP_CRITICAL : Popup.HP_DAMAGE, shown);
        }
        if (shears || attacker != null && attacker != target && event.getSource().getDirectEntity() == attacker
                && !event.getSource().is(OmoriDamageTypes.IS_SKILL)) {
            ModSounds.playAt(target, ModSounds.KNIFE_HIT, attacker == null ? 1 : BasicCut.pitch(attacker));
        }
        // A skill shakes the screen of the (non-omori) player it hurts, as OMORI's skills shake the battle.
        if (event.getSource().is(OmoriDamageTypes.IS_SKILL) && target instanceof ServerPlayer hurt && omoriPlayer(hurt) == null) {
            PacketDistributor.sendToPlayer(hurt, ShakePayload.INSTANCE);
        }
    }

    /**
     * What gives an OMORI so many points of its HEART back in a fight with one of the mod's own (a potion of Minecraft's...):
     * the same share of it as with the tables as they come (AsItComes). Not what the mod gives it, a share already.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHealed(LivingHealEvent event) {
        ServerPlayer omori = omoriPlayer(event.getEntity());
        if (omori != null && !AsItComes.healing() && com.omori.omorimod.battle.OmoriBattle.own(omori)) {
            event.setAmount(event.getAmount() * AsItComes.heartTimes(omori));
        }
    }

    /**
     * Healing is shown in green: over omori players to everyone around (over the portrait for themselves), and over
     * any other entity to the omori players around.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHeal(LivingHealEvent event) {
        LivingEntity entity = event.getEntity();
        float healed = Math.min(event.getAmount(), entity.getMaxHealth() - entity.getHealth());
        if (event.isCanceled() || healed <= 0 || entity.level().isClientSide()) {
            return;
        }
        if (omoriPlayer(entity) != null) {
            Popups.showAround(entity, Popup.HP_HEAL, Popup.displayAmount(healed));
            ModSounds.playAt(entity, ModSounds.HEAL_HEART); // omori never regenerates, so this is never spam
        } else {
            Popups.showToOmoriAround(entity, Popup.HP_HEAL, Popup.displayAmount(healed));
        }
    }

    private static ServerPlayer omoriPlayer(Entity entity) {
        return entity instanceof ServerPlayer player && ClassUtil.hasClass(player, OmoriClassRules.OMORI) ? player : null;
    }
}
