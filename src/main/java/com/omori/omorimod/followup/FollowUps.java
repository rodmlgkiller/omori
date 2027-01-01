package com.omori.omorimod.followup;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.abyss.AbbiEntity;
import com.omori.omorimod.abyss.AbyssLayout;
import com.omori.omorimod.abyss.TheAbyss;
import com.omori.omorimod.battle.OmoriBattle;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.effect.StatDowns;
import com.omori.omorimod.effect.Vulnerable;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.fear.FearArena;
import com.omori.omorimod.headspace.ForestStory;
import com.omori.omorimod.headspace.MariEntity;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.kitekid.KiteKidEntity;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.network.FollowUpActPayload;
import com.omori.omorimod.network.FollowUpStatePayload;
import com.omori.omorimod.skill.OmoriDamageTypes;
import com.omori.omorimod.skill.SkillEffects;
import com.omori.omorimod.stranger.StrangerFight;
import com.omori.omorimod.skill.SkillUtil;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.stats.AsItComes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

import java.util.Map;
import java.util.UUID;

/**
 * OMORI's follow-ups ({@link FollowUp}), the server's side: who has them, which one each has ready, and what happens
 * when it does.
 * <p>
 * Having them (the user's story): THE ABYSS's red sphere absorbed (abyss/RedOrb: {@link #ABSORBED}), TV GIRL calls; at
 * her TV she says what she made of it (headspace/LadderStory, beat "tv_girl_followups"): from then on
 * ({@link #UNLOCKED}) they are on its skill wheel.
 * <p>
 * Chosen there, one is ready ({@link #choose}: only while its ENERGY bar is up, with ENERGY enough for it; chosen again,
 * it is put away). Its ENERGY is taken when it happens: ATTACK AGAIN and FINAL STRIKE on OMORI's next knife hit on
 * someone (its own melee hit, landed; they stay ready until then, or until its fight is over), TRIP on whoever comes
 * within {@link #TRIP_NEAR} blocks in the next {@link #TRIP_WAITS} ticks (not "Mari?", nor its own pets). What they deal
 * is a skill's (skill/OmoriDamageTypes: its HIT, its criticals, its emotion's advantage, as any skill of its). FINAL
 * STRIKE's cuts are its player's to time, each a quarter more or a fifth of what it would be ({@link StrikeTiming}).
 * <p>
 * Meanwhile ({@link #held}): in FINAL STRIKE neither OMORI nor its target moves or does anything (a mob's mind is off;
 * a player's keys do nothing, its client's doing: client/FollowUpClient), and nothing hurts OMORI; a player shoved over
 * by TRIP is down, the same, until it has got up.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class FollowUps {

    /** How far a player has come: the red sphere not found; absorbed (TV GIRL waits for it); it has its follow-ups. */
    public static final int NONE = 0, ABSORBED = 1, UNLOCKED = 2;

    /** TRIP: how long it waits for someone to come near (ticks), and how near (blocks). */
    public static final int TRIP_WAITS = 100;
    public static final double TRIP_NEAR = 4;
    /**
     * ATTACK AGAIN's two more cuts, ticks after the hit that sets it off, and how long it all takes: OMORI's animation 290
     * (OMORI ATTACK AGAIN: 18 frames, 15 a second; its knife heard on frames 2 and 12).
     */
    public static final int[] AGAIN_CUTS = {3, 16};
    /** (Its avatar's motion, client/FollowUpMotion: the second cut's follow-through held, and back up.) */
    public static final int AGAIN_TICKS = 30;
    /**
     * TRIP: OMORI runs at its target, shoves it this long after (OMORI's animation 289, TRIP BIG: its blow on frame 6 of
     * 10), and is done (its avatar's shove held, and back up).
     */
    public static final int TRIP_SHOVE = 8, TRIP_TICKS = 24;
    /**
     * ...and what OMORI's TRIP at its best goes on with (Skills.json 51, TRIP (3): animation 289, wait 60 frames, animation
     * 219 "Stat Down Enemy"): this long after it began, the hands pointing down over whom it shoved, heard as in OMORI
     * (BA_stat_down3 as they begin, [BA]stat_down on their frame 2: {@link #STAT_DOWN_SECOND} ticks after).
     */
    public static final int TRIP_STAT_DOWN = 20, STAT_DOWN_SECOND = 3;
    /**
     * A player shoved over: thrown, lying, getting up again, this long (its client's animation: client/FollowUpClient);
     * and the tick it comes down on, thrown as TRIP throws ({@link #TRIP_THROWN_ALONG}, on flat ground).
     */
    public static final int DOWN_TICKS = 50, DOWN_LANDS = 11;
    /**
     * ...and one thrown down harder (HAPPY's: TRICKSHOT's drop kick, FRENZY's last cut; thrown half a block a tick up, not
     * two fifths: {@link HappyFollowUps#THROWN_UP}): it comes down on this tick, and is that much longer about it all.
     */
    public static final int DOWN_HARD_TICKS = 54, DOWN_HARD_LANDS = 14;
    /**
     * ...and one thrown straight up (ANGRY's: TERMINATE's last cut, {@link AngryFollowUps#LIFT_UP}: some three and a half
     * blocks up): it comes down on this tick, and is that much longer about it all.
     */
    public static final int DOWN_HIGH_TICKS = 62, DOWN_HIGH_LANDS = 20;
    /** Held down on its back, let go: on its feet again. */
    public static final int UP_TICKS = 18;
    /**
     * FINAL STRIKE as a follow-up: the skill's own cuts, this many times as hard; and each of them, timed by its player or
     * not, a quarter more or a fifth of that ({@link StrikeTiming}).
     * <p>
     * It was half as much again (the user's, at first: "ampliados un 50%"). Then, with what all twelve deal set side by
     * side (docs/FOLLOWUP_DAMAGE.md), the user's: "Final strike deberia llegar a almenos un 70 % del daño medio de otros
     * follow up 3". The other emotions' third ones, each at its emotion's strongest, by their rules (tools/FollowUpDamage,
     * G a knife hit): FRENZY with every key hit, 11 G + 29.2; TERMINATE, 9.225 G times its wrath + 1.2 (its wrath has no
     * one number: taken at 1, what it begins with, and at 3, as that table has it; the two together, as at 2); MEMENTO
     * MORI, 15 G + 20. Their mean, each of those four one: 15.725 G + 12.9. FINAL STRIKE with every cut timed is this
     * times 4.393 G, + 1.4. Seven tenths of the one is the other at 2.51 + 1.74 / G: 2.82 for an OMORI of level 1 with
     * its SHINY KNIFE (G 5.5: what is no part of G, a critical's two HEART on each of FRENZY's many cuts, weighs most on
     * the weakest), 2.68 at level 30, 2.63 at level 50. So: 2.85, which is seven tenths at the least at every level (74
     * hundredths at level 30). The test fdmg.setup reckons it again at levels 1, 30 and 50.
     */
    public static final float FINAL_STRIKE_TIMES = 2.85F;
    /**
     * FINAL STRIKE: its last cut is what ends it for its target (thrown, let go);
     * OMORI itself is over this long after it (its last cut's pose held as its target flies, and back up: nothing hurts
     * it until then, nor does it do anything).
     */
    public static final int FINAL_STRIKE_AFTER = 16;
    /**
     * A player FINAL STRIKE is done to, thrown by its last cut: how long it is carried before it is down on its feet (on
     * flat ground), and how long after that cut its motion lasts (thrown back, carried, down, up again: client/FollowUpMotion.held).
     */
    public static final int HELD_FLIES = 10, HELD_LANDS = 18;
    /** FINAL STRIKE: how near its target OMORI does it from (blocks between the two), stepping in over so many ticks as it begins. */
    public static final double FINAL_STRIKE_NEAR = 0.9;
    public static final int FINAL_STRIKE_STEPS_IN = 7;
    /**
     * How FINAL STRIKE's last cut throws who it hits: along the ground and up (blocks a tick), to come down about four
     * blocks away (the user's).
     */
    static final double THROWN_ALONG = 0.85, THROWN_UP = 0.36;
    /**
     * TRIP's shove throws three blocks further than that (the user's: "aumenta el empuje del trip 3 bloques mas"): a
     * little over seven in all on flat ground (4.2 + 3: the game's own motion of a thrown thing, gone through tick by
     * tick), faster and a little higher.
     */
    static final double TRIP_THROWN_ALONG = 1.4, TRIP_THROWN_UP = 0.4;
    /** How near its target has to be still for ATTACK AGAIN's cuts to reach it (blocks). */
    private static final double AGAIN_REACH = 10;
    /** ATTACK AGAIN's cuts: this much less than OMORI's own ATTACK AGAIN deals (the user's: "puedes reducir un 30% el daño del attack again"). */
    public static final float AGAIN_LESS = 0.3F;
    /**
     * TRIP's shove throws the way OMORI ran at its target unless OMORI is still before it that way by then: this much of
     * the way from it to its target along its run, at least (1: straight before it; 0: beside it; less: past it).
     */
    private static final double THROWN_ASIDE = 0.35;
    /** TRIP's run (its own client's doing): how near its target it ends (blocks between the two), and how fast it goes at most (blocks a tick). */
    public static final double TRIP_GAP = 0.3, TRIP_FASTEST = 1.4;

    private record Armed(FollowUp what, long since) {
    }

    /**
     * A follow-up happening: on whom, until when (the server's ticks); whether its target's mind was put off by it; whether
     * its target has been let go already (the last cut of ATTACK AGAIN or FINAL STRIKE fallen: it can be knocked about again).
     */
    private static final class Running {
        final FollowUp what;
        final LivingEntity target;
        long until;
        boolean mindOff, letGo;
        /** FINAL STRIKE: its cuts as its player times them; and whether its last is falling right now on a target it has thrown already. */
        @Nullable
        Timed timed;
        boolean late;
        /** FINAL STRIKE: its target kept where it is until its last cut, whatever comes at it from outside. */
        @Nullable
        Pin pin;

        Running(FollowUp what, LivingEntity target, long until) {
            this.what = what;
            this.target = target;
            this.until = until;
        }
    }

    /**
     * A FINAL STRIKE's cuts as its player times them ({@link StrikeTiming}): what its client has said of each so far
     * (StrikeTiming.PENDING: nothing yet; HIT: timed; anything else: mistimed), which have come due (their tick here: the
     * server's own count of them) and which have fallen ({@link #dealt}: 0 not yet, 1 timed, 2 mistimed).
     */
    private static final class Timed {
        final int[] cuts = SkillEffects.finalStrikeCuts();
        final int[] said = new int[cuts.length], dealt = new int[cuts.length];
        final boolean[] due = new boolean[cuts.length];
    }

    /** Server thread only. */
    private static final Map<UUID, Armed> ARMED = new HashMap<>();
    private static final Map<UUID, Running> RUNNING = new HashMap<>();
    /** Players shoved over by TRIP: down until then (the server's ticks). */
    private static final Map<UUID, Long> DOWN = new HashMap<>();
    /** For tests: how each cut of that player's last FINAL STRIKE fell ({@link Timed#dealt}). */
    private static final Map<UUID, int[]> LAST_STRIKE = new HashMap<>();

    private FollowUps() {
    }

    // ---------------------------------------------------------------- who has them

    public static int stage(Player player) {
        return player.getData(ModAttachments.FOLLOW_UPS);
    }

    public static boolean unlocked(Player player) {
        return stage(player) >= UNLOCKED;
    }

    /** How far that player has come, said so (the red sphere absorbed; TV GIRL's remake; commands). */
    public static void setStage(ServerPlayer player, int stage) {
        player.setData(ModAttachments.FOLLOW_UPS, Math.max(NONE, Math.min(UNLOCKED, stage)));
        if (stage < UNLOCKED) {
            ARMED.remove(player.getUUID());
        }
        sync(player);
    }

    public static void sync(ServerPlayer player) {
        Armed armed = ARMED.get(player.getUUID());
        int ticks = armed != null && armed.what == FollowUp.TRIP ? (int) Math.max(1, TRIP_WAITS - (player.server.getTickCount() - armed.since)) : 0;
        // (One of HAPPY's that goes on for a while, SPRINT, FRENZY's run: shown as the one ready, with how long it has left.)
        // (And TERMINATE, its wrath kept: with how long it is kept still.)
        // (And a SAD one's two, for as long as they last: with how long that is still.)
        // (And its MEMENTO MORI, all its words typed: with how long it has to hit someone still.)
        FollowUp happy = HappyFollowUps.shown(player), angry = AngryFollowUps.shown(player), memento = MementoMori.shown(player);
        FollowUp shown = armed != null ? armed.what : happy != null ? happy : angry != null ? angry : memento != null ? memento : SadFollowUps.shown(player);
        PacketDistributor.sendToPlayer(player, FollowUpStatePayload.of(stage(player), shown,
                armed != null ? ticks : happy != null ? HappyFollowUps.shownLeft(player) : angry != null ? AngryFollowUps.shownLeft(player)
                        : memento != null ? MementoMori.shownLeft(player) : SadFollowUps.shownLeft(player)));
    }

    /** The follow-up that player has ready, or null. */
    @Nullable
    public static FollowUp armed(ServerPlayer player) {
        Armed armed = ARMED.get(player.getUUID());
        return armed == null ? null : armed.what;
    }

    /** The follow-up that player is in the middle of, or null. */
    @Nullable
    public static FollowUp running(ServerPlayer player) {
        Running running = RUNNING.get(player.getUUID());
        return running == null ? null : running.what;
    }

    // ---------------------------------------------------------------- whether one can be used

    /**
     * Whether that player's ENERGY bar is up (client/EnergyBar): in a fight, and not in one of those with a bar of their
     * own there instead (a fear's arena, KITE KID's, ABBI's).
     */
    public static boolean barShown(ServerPlayer player) {
        if (!OmoriBattle.get(player).inCombat() || FearArena.isIn(player.level()) || com.omori.omorimod.stalker.SomethingChase.isIn(player.level())) {
            return false;
        }
        if (!player.level().getEntitiesOfClass(KiteKidEntity.class, player.getBoundingBox().inflate(64),
                kid -> kid.state() != KiteKidEntity.State.IDLE).isEmpty()) {
            return false;
        }
        return !(TheAbyss.isIn(player.level()) && AbyssLayout.Floor.at(player.getY()) == AbyssLayout.Floor.FINAL
                && !player.level().getEntitiesOfClass(AbbiEntity.class, player.getBoundingBox().inflate(220), AbbiEntity::fighting).isEmpty());
    }

    /** Whether that player is in the middle of a follow-up, its own or one done to it. */
    public static boolean busy(ServerPlayer player) {
        return RUNNING.containsKey(player.getUUID()) || HappyFollowUps.going(player) || AngryFollowUps.going(player) || SadFollowUps.going(player)
                || MementoMori.going(player) || held(player);
    }

    /** Why that follow-up can't be used by that player now (the end of its message's key), or null: it can. */
    @Nullable
    public static String why(ServerPlayer player, FollowUp what) {
        if (!unlocked(player) || !JuiceUtil.isOmori(player)) {
            return "locked";
        }
        if (busy(player) || com.omori.omorimod.faceless.Grip.held(player) || OmoriDefeat.active(player)
                || ForestStory.playing(player) != null || !player.isAlive() || player.isSpectator()) {
            return "busy";
        }
        if (!barShown(player)) {
            return "no_bar";
        }
        return OmoriBattle.energy(player) < what.energy(player) ? "no_energy" : null;
    }

    /**
     * Chosen on its skill wheel: ready (the one it had ready, if any, put away); the one it has ready chosen again: put
     * away. Not usable now: told why.
     */
    public static void choose(ServerPlayer player, FollowUp what) {
        UUID id = player.getUUID();
        Armed now = ARMED.get(id);
        if (now != null && now.what == what) {
            ARMED.remove(id);
            sync(player);
            return;
        }
        // (Only one of the three there are for what it feels now: its wheel has no other.)
        if (!what.fits(EmotionUtil.get(player))) {
            sync(player);
            return;
        }
        // (TRICKSHOT is done to someone picked: HappyFollowUps#use, not chosen so.)
        if (what == FollowUp.TRICKSHOT) {
            sync(player);
            return;
        }
        String why = why(player, what);
        if (why != null) {
            OmoriMessages.show(player, Component.translatable("message." + OmoriMod.MOD_ID + ".followup." + why));
            sync(player);
            return;
        }
        // HAPPY's begin as they are chosen (SPRINT, FRENZY; TRICKSHOT is done to someone picked: HappyFollowUps#use).
        if (what == FollowUp.SPRINT || what == FollowUp.FRENZY) {
            ARMED.remove(id);
            HappyFollowUps.begin(player, what);
            return;
        }
        // ANGRY's LACERATION and TERMINATE too (CRIPPLING STAB is made ready, as ATTACK AGAIN: its next knife hit).
        if (what == FollowUp.LACERATION || what == FollowUp.TERMINATE) {
            ARMED.remove(id);
            AngryFollowUps.begin(player, what);
            return;
        }
        // SAD's two too: each begins as it is chosen, and lasts its time.
        if (what == FollowUp.DEFENSIVE_RECOVERY || what == FollowUp.STABBING_STANCE) {
            ARMED.remove(id);
            SadFollowUps.begin(player, what);
            return;
        }
        // ...and its third, MEMENTO MORI: it sits down with its words as it is chosen.
        if (what == FollowUp.MEMENTO_MORI) {
            ARMED.remove(id);
            MementoMori.begin(player);
            return;
        }
        ARMED.put(id, new Armed(what, player.server.getTickCount()));
        sync(player);
    }

    /** What that player had ready, if anything, put away (something is being done to it). */
    static void putAway(ServerPlayer player) {
        ARMED.remove(player.getUUID());
    }

    /**
     * Whether a follow-up of {@code caster}'s may be done to that one: alive, not itself, not "Mari?" (the mod's other
     * friends are no living things), not what can't be hurt at all, nor its own pets; nor KITE KID or ABBI while they
     * are not fighting (he stands at his playground, she sleeps: nothing hurts them then, and they are nobody's foe).
     */
    public static boolean foe(ServerPlayer caster, Entity entity) {
        if (!(entity instanceof LivingEntity living) || living == caster || !living.isAlive() || living instanceof MariEntity
                || living instanceof ArmorStand || living.isInvulnerable()) {
            return false;
        }
        if (living instanceof KiteKidEntity kid && kid.state() != KiteKidEntity.State.FIGHT || living instanceof AbbiEntity abbi && !abbi.fighting()) {
            return false;
        }
        if (living instanceof Player other && (other.isSpectator() || other.getAbilities().invulnerable)) {
            return false;
        }
        return !(living instanceof OwnableEntity pet && caster.getUUID().equals(pet.getOwnerUUID()));
    }

    // ---------------------------------------------------------------- when they happen

    /** OMORI's own knife hit landed on someone (not a skill's, nothing thrown): ATTACK AGAIN or FINAL STRIKE, ready, happen. */
    @SubscribeEvent
    public static void onKnifeHit(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || !(event.getSource().getEntity() instanceof ServerPlayer player) || player == target
                || event.getSource().getDirectEntity() != player || event.getSource().is(OmoriDamageTypes.IS_SKILL)) {
            return;
        }
        // (An ANGRY OMORI's TERMINATE, its wrath kept: whom its knife hits first is whom it is done to.)
        if (AngryFollowUps.knifeLanded(player, target)) {
            return;
        }
        // (A SAD OMORI's MEMENTO MORI, all its words typed: the same.)
        if (MementoMori.knifeLanded(player, target)) {
            return;
        }
        Armed armed = ARMED.get(player.getUUID());
        // (Its hit ended it: nothing to follow up; it stays ready.)
        if (armed == null || armed.what == FollowUp.TRIP || !foe(player, target) || why(player, armed.what) != null) {
            return;
        }
        if (armed.what == FollowUp.ATTACK_AGAIN) {
            attackAgain(player, target);
        } else if (armed.what == FollowUp.CRIPPLING_STAB) {
            ARMED.remove(player.getUUID());
            AngryFollowUps.stab(player, target);
        } else {
            finalStrike(player, target);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        UUID id = player.getUUID();
        long now = player.server.getTickCount();
        Running running = RUNNING.get(id);
        if (running != null && (now >= running.until || !player.isAlive() || OmoriDefeat.active(player)
                // (Its target gone before its last cut: nothing left to cut. After it: its pose held to its end all the same.)
                || running.what == FollowUp.FINAL_STRIKE && !running.letGo && !SkillEffects.stillThere(running.target))) {
            end(player, running, now < running.until);
        }
        Long down = DOWN.get(id);
        if (down != null && (now >= down || !player.isAlive())) {
            DOWN.remove(id);
        }
        Armed armed = ARMED.get(id);
        if (armed == null) {
            return;
        }
        // Its fight over (its bar gone), or anything else in its way: put away. TRIP: its time up; someone near: now.
        String why = why(player, armed.what);
        if (why != null && !why.equals("busy") || armed.what == FollowUp.TRIP && now - armed.since >= TRIP_WAITS
                // (No longer one of the three there are for what it feels: put away too.)
                || !armed.what.fits(EmotionUtil.get(player))) {
            ARMED.remove(id);
            sync(player);
            return;
        }
        if (armed.what == FollowUp.TRIP && why == null) {
            LivingEntity near = null;
            double nearest = TRIP_NEAR * TRIP_NEAR;
            for (LivingEntity living : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(TRIP_NEAR, 2, TRIP_NEAR),
                    e -> foe(player, e) && player.hasLineOfSight(e))) {
                double far = living.distanceToSqr(player);
                if (far <= nearest) {
                    nearest = far;
                    near = living;
                }
            }
            if (near != null) {
                trip(player, near);
            }
        }
    }

    /** A follow-up begins: its ENERGY taken, no longer ready, everyone who sees its OMORI told. */
    private static Running begin(ServerPlayer caster, LivingEntity target, FollowUp what, int act, int ticks) {
        OmoriBattle.spendEnergy(caster, what.energy(caster));
        ARMED.remove(caster.getUUID());
        Running running = new Running(what, target, caster.server.getTickCount() + ticks);
        RUNNING.put(caster.getUUID(), running);
        act(caster, target, act, ticks);
        sync(caster);
        return running;
    }

    /** That one seen so by everyone about (FollowUpActPayload's), what it had ready put away: held by a faceless one (faceless/Grip). */
    public static void seen(ServerPlayer who, @Nullable Entity by, int act, int ticks) {
        ARMED.remove(who.getUUID());
        act(who, by, act, ticks);
        sync(who);
    }

    private static void act(Entity who, @Nullable Entity target, int act, int ticks) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(who,
                new FollowUpActPayload(who.getId(), target == null ? -1 : target.getId(), act, who.level().getGameTime(), ticks));
    }

    /** Over (its time up, or {@code early}: its OMORI or its target gone): its target's mind back on, whoever was held let go. */
    private static void end(ServerPlayer caster, Running running, boolean early) {
        RUNNING.remove(caster.getUUID());
        // (Whatever of its hits was one hit to VULNERABLE: over, if its last one did not say so.)
        Vulnerable.over(caster);
        if (running.mindOff && running.target instanceof Mob mob) {
            mob.setNoAi(false);
            running.mindOff = false;
        }
        if (early) {
            act(caster, null, FollowUpActPayload.NONE, 0);
            if (running.target instanceof ServerPlayer other && !other.isRemoved()) {
                act(other, null, FollowUpActPayload.NONE, 0);
            }
        }
    }

    private static boolean both(ServerPlayer caster, LivingEntity target) {
        return SkillEffects.stillThere(target) && caster.isAlive() && !caster.isRemoved() && target.level() == caster.level();
    }

    /** Whether a follow-up has {@code target} now. */
    public static boolean on(LivingEntity target) {
        return RUNNING.values().stream().anyMatch(running -> running.target == target);
    }

    /** Whether one on {@code target} has a blow still to land that its player times (FINAL STRIKE's cuts). */
    public static boolean coming(LivingEntity target) {
        return RUNNING.values().stream().anyMatch(running -> running.target == target && running.timed != null
                && Arrays.stream(running.timed.dealt).anyMatch(dealt -> dealt == 0));
    }

    /**
     * Every follow-up that has {@code target} is cut short, and its lying knocked down over (stranger/StrangerCocoon,
     * its vines bursting).
     */
    public static void interrupt(ServerPlayer target) {
        for (Map.Entry<UUID, Running> one : List.copyOf(RUNNING.entrySet())) {
            if (one.getValue().target == target) {
                ServerPlayer caster = target.server.getPlayerList().getPlayer(one.getKey());
                if (caster != null) {
                    end(caster, one.getValue(), true);
                } else {
                    RUNNING.remove(one.getKey());
                }
            }
        }
        if (DOWN.remove(target.getUUID()) != null) {
            act(target, null, FollowUpActPayload.NONE, 0);
        }
    }

    // ---------------------------------------------------------------- ATTACK AGAIN

    /**
     * Two more cuts, quickly, on whom OMORI just hit: each (ATK x 2 + LUCK) - DEF as a skill's hit (OMORI's ATTACK AGAIN at
     * its best, Skills.json 48: that, twice), less {@link #AGAIN_LESS} (the user's); OMORI's own animation of it over its
     * target, its knife heard as each lands. Only the last of them knocks its target back ({@link #onKnockBack}): until
     * then it stays where the cuts are seen.
     */
    private static void attackAgain(ServerPlayer caster, LivingEntity target) {
        Running running = begin(caster, target, FollowUp.ATTACK_AGAIN, FollowUpActPayload.ATTACK_AGAIN, AGAIN_TICKS);
        // (STRANGER may cover itself before its cuts come: stranger/StrangerCocoon.)
        StrangerFight.threatened(caster, target, AGAIN_CUTS.length * SkillEffects.expected(caster, target, again(caster, target), OmoriDamageTypes.SKILL),
                AGAIN_CUTS[AGAIN_CUTS.length - 1]);
        // (The knife hit that set it off and its two cuts: one hit to VULNERABLE, over with the last of them.)
        Vulnerable.oneUse(caster, AGAIN_CUTS[AGAIN_CUTS.length - 1]);
        SkillUtil.showAnimation(caster, target, "followup:attack_again", 0);
        for (int i = 0; i < AGAIN_CUTS.length; i++) {
            boolean last = i == AGAIN_CUTS.length - 1;
            SkillEffects.later(AGAIN_CUTS[i], () -> {
                running.letGo |= last;
                if (both(caster, target) && caster.distanceToSqr(target) <= AGAIN_REACH * AGAIN_REACH) {
                    if (target.hurt(OmoriDamageTypes.source(caster, OmoriDamageTypes.SKILL), again(caster, target))) {
                        ModSounds.playAt(target, ModSounds.KNIFE_HIT);
                    }
                }
                if (last && RUNNING.get(caster.getUUID()) == running) {
                    Vulnerable.over(caster);
                }
            });
        }
    }

    /** What each of ATTACK AGAIN's cuts deals. */
    private static float again(ServerPlayer caster, LivingEntity target) {
        // (LUCK on the scale ATTACK has in the attack damage attribute: a tenth of it, as LUCKY SLICE's.)
        return (AsItComes.hit(caster, target) * 2 + AsItComes.points(caster, target, AsItComes.against(caster, target).luck())) * (1 - AGAIN_LESS);
    }

    /** What TRIP's shove deals. */
    private static float shoving(ServerPlayer caster, LivingEntity target) {
        return AsItComes.hit(caster, target) + AsItComes.points(caster, target, AsItComes.against(caster, target).luck());
    }

    // ---------------------------------------------------------------- TRIP

    /**
     * Someone came near: OMORI runs at it and, {@link #TRIP_SHOVE} ticks on, shoves it over with both arms
     * ({@link #shove}); OMORI's own animation of it over its target.
     * <p>
     * Its run is its own client's doing (client/FollowUpClient: steered tick by tick to right before its target, however
     * it was moving as it began). It used to be thrown that way from here, by as much as gets one standing on the ground
     * there: one in the air (running at it in leaps) was carried on with hardly anything to slow it, past its target, and
     * shoved it back the way it had come (the user's: "si el jugador corre hacia el objetivo haciendo bunny hop el dash
     * previo al empujon tiene mas potencia y coloca a omori detras del objetivo haciendo que le empuje hacia la direccion
     * opuesta a la intencional"). And whatever comes of its run, its shove throws the way it ran ({@code way}).
     */
    private static void trip(ServerPlayer caster, LivingEntity target) {
        begin(caster, target, FollowUp.TRIP, FollowUpActPayload.TRIP, TRIP_TICKS);
        StrangerFight.threatened(caster, target, SkillEffects.expected(caster, target, shoving(caster, target), OmoriDamageTypes.SKILL), TRIP_SHOVE);
        Vec3 to = target.position().subtract(caster.position()).multiply(1, 0, 1);
        Vec3 way = to.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, caster.getYRot()) : to.normalize();
        SkillUtil.showAnimation(caster, target, "followup:trip", 0);
        caster.level().playSound(null, caster.getX(), caster.getY(), caster.getZ(), TheAbyss.sound("battle.trip"), SoundSource.PLAYERS, 0.9F, 1);
        SkillEffects.later(TRIP_SHOVE, () -> shove(caster, target, way));
    }

    /**
     * The shove: (ATK + LUCK) - DEF as a skill's hit; landed, its target is a stage sadder (SAD, DEPRESSED, MISERABLE: any
     * other feeling, SAD), its SPEED greatly down (OMORI's TRIP at its best, Skills.json 51), and thrown seven blocks; a
     * player lies there until it has got up again. Its SPEED's fall is shown and heard as in OMORI, a second after TRIP
     * began ({@link #statDown}), not as it is taken.
     */
    private static void shove(ServerPlayer caster, LivingEntity target, Vec3 way) {
        if (!both(caster, target)) {
            return;
        }
        if (!target.hurt(OmoriDamageTypes.source(caster, OmoriDamageTypes.SKILL), shoving(caster, target))) {
            return;
        }
        caster.level().playSound(null, target.getX(), target.getY(), target.getZ(), TheAbyss.sound("something.se.ba_basic_attack_solid"), SoundSource.PLAYERS, 0.9F, 1);
        if (!SkillEffects.stillThere(target)) {
            return;
        }
        Emotion feels = EmotionUtil.get(target);
        Emotion sadder = feels.family() != Emotion.SAD ? Emotion.SAD : feels == Emotion.SAD ? Emotion.DEPRESSED
                : feels == Emotion.DEPRESSED ? Emotion.MISERABLE : null;
        if (sadder != null && EmotionUtil.canFeel(target, sadder)) {
            EmotionUtil.setAndSync(target, sadder);
        }
        StatDowns.lower(target, ModEffects.SPEED_DOWN, StatDowns.GREATLY, caster, false);
        SkillEffects.later(TRIP_STAT_DOWN - TRIP_SHOVE, () -> statDown(caster, target));
        thrown(caster, target, TRIP_THROWN_ALONG, TRIP_THROWN_UP, way);
        if (target instanceof ServerPlayer down) {
            down(down, caster);
        }
    }

    /**
     * What OMORI's TRIP at its best shows a second after it began, over whom it shoved (wherever it has been thrown to
     * by then): OMORI's "Stat Down Enemy" (Animations.json 219: red hands pointing down, coming down over it), with its
     * two sounds (BA_stat_down3: the mod's own stat down sound; then [BA]stat_down).
     */
    private static void statDown(ServerPlayer caster, LivingEntity target) {
        if (!SkillEffects.stillThere(target)) {
            return;
        }
        SkillUtil.showAnimation(caster, target, "followup:stat_down", 0);
        ModSounds.playAt(target, ModSounds.STAT_DOWN);
        SkillEffects.later(STAT_DOWN_SECOND, () -> {
            if (SkillEffects.stillThere(target)) {
                target.level().playSound(null, target.getX(), target.getY(), target.getZ(), TheAbyss.sound("battle.stat_down_enemy"), SoundSource.PLAYERS, 0.9F, 1);
            }
        });
    }

    /**
     * A player shoved over by {@code by}'s TRIP: down, doing nothing until it has got up again ({@link #DOWN_TICKS}; its
     * client's animation, client/FollowUpClient); what it had ready put away. (Its own end of the shove; also for tests.)
     */
    public static void down(ServerPlayer down, Entity by) {
        down(down, by, false);
    }

    /**
     * ...or thrown down harder than a TRIP throws ({@code hard}: TRICKSHOT's drop kick, FRENZY's last cut): it is longer in
     * the air before it comes down ({@link #DOWN_HARD_LANDS}), and as much longer down.
     */
    public static void down(ServerPlayer down, Entity by, boolean hard) {
        // (Nothing knocks STRANGER down in its cocoon of vines.)
        if (StrangerFight.covered(down)) {
            return;
        }
        int ticks = hard ? DOWN_HARD_TICKS : DOWN_TICKS;
        DOWN.put(down.getUUID(), (long) down.server.getTickCount() + ticks);
        ARMED.remove(down.getUUID());
        act(down, by, hard ? FollowUpActPayload.DOWN_HARD : FollowUpActPayload.DOWN, ticks);
        sync(down);
    }

    /** ...or thrown straight up by {@code by}'s TERMINATE's last cut: it comes down on its back from higher ({@link #DOWN_HIGH_LANDS}). */
    static void thrownUp(ServerPlayer down, Entity by) {
        if (StrangerFight.covered(down)) {
            return;
        }
        DOWN.put(down.getUUID(), (long) down.server.getTickCount() + DOWN_HIGH_TICKS);
        ARMED.remove(down.getUUID());
        act(down, by, FollowUpActPayload.DOWN_HIGH, DOWN_HIGH_TICKS);
        sync(down);
    }

    /**
     * Thrown away from who did it: that fast along the ground and up (blocks a tick), to come down some blocks off (FINAL
     * STRIKE's last cut: about four; TRIP's shove: about seven; players: their own client moves them). {@code meant}: the
     * way it is meant to go, if any (TRIP's), kept to unless who did it is still before it that way.
     */
    static void thrown(LivingEntity by, LivingEntity target, double along, double up, @Nullable Vec3 meant) {
        if (StrangerFight.covered(target)) {
            return;
        }
        Vec3 away = target.position().subtract(by.position()).multiply(1, 0, 1);
        away = away.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, by.getYRot()) : away.normalize();
        // (TRIP: the way OMORI ran at it. If it is no longer before it by then, beside it or past it, that way all the same:
        // never back the way OMORI came.)
        if (meant != null && away.dot(meant) < THROWN_ASIDE) {
            away = meant;
        }
        target.setDeltaMovement(away.scale(along).add(0, up, 0));
        target.hasImpulse = true;
        target.hurtMarked = true;
    }

    // ---------------------------------------------------------------- FINAL STRIKE

    /**
     * FINAL STRIKE's cuts on whom OMORI just hit, {@link #FINAL_STRIKE_TIMES} times as hard (skill/SkillEffects.finalStrikeCut),
     * neither of them moving or doing anything meanwhile (a mob's mind off; a player's client holds it), nothing hurting OMORI; its last
     * cut throws its target four blocks, and that is the end of it.
     * <p>
     * Each cut is its player's to time ({@link StrikeTiming}; the user's): timed, a quarter more; mistimed, a fifth, never
     * critical, shown in grey. Its client says how each went ({@link #timed}); a cut falls on its own tick if that is
     * known by then (a click a little before its moment, or a mistimed one), else as soon as it is (a click a little
     * after it), and mistimed if nothing has been said a moment after its window is over ({@link StrikeTiming#waits}).
     */
    private static void finalStrike(ServerPlayer caster, LivingEntity target) {
        int last = SkillEffects.finalStrikeLastCut();
        Running running = begin(caster, target, FollowUp.FINAL_STRIKE, FollowUpActPayload.FINAL_STRIKE, last + FINAL_STRIKE_AFTER);
        OneShotGuard.begins(caster, target, false);
        StrangerFight.threatened(caster, target, SkillEffects.expectedFinalStrike(caster, target, Ultis.finalStrikeTimes(caster, target)), last);

        // (The knife hit that set it off and all its cuts: one hit to VULNERABLE, over with the last of them: cutFalls.)
        Vulnerable.oneUse(caster, last + FINAL_STRIKE_AFTER);
        Timed timed = running.timed = new Timed();
        LAST_STRIKE.put(caster.getUUID(), timed.dealt);
        if (target instanceof Mob mob && !mob.isNoAi()) {
            mob.setNoAi(true);
            running.mindOff = true;
        } else if (target instanceof ServerPlayer other) {
            ARMED.remove(other.getUUID());
            act(other, caster, FollowUpActPayload.HELD, last + HELD_LANDS);
            sync(other);
        }
        target.setDeltaMovement(Vec3.ZERO);
        running.pin = new Pin(target, caster.server.getTickCount());
        SkillEffects.finalStrikeShown(caster, target);
        int ping = caster.connection == null ? 0 : caster.connection.latency();
        for (int i = 0; i < timed.cuts.length; i++) {
            int cut = i;
            SkillEffects.later(timed.cuts[cut], () -> cutDue(caster, running, cut, false));
            if (cut >= StrikeTiming.FREE) {
                SkillEffects.later(timed.cuts[cut] + StrikeTiming.waits(timed.cuts, cut, ping), () -> cutDue(caster, running, cut, true));
            }
        }
    }

    /**
     * One of its FINAL STRIKE's cuts has come due ({@code overdue}: its player's word of it has been waited for long
     * enough). Its last one's own tick is when its target is let go (OMORI itself holds its pose a moment more) and thrown,
     * whether what that cut deals is known yet or not: what is seen of it all keeps its time, whatever is clicked.
     */
    private static void cutDue(ServerPlayer caster, Running running, int cut, boolean overdue) {
        Timed timed = running.timed;
        if (timed == null || RUNNING.get(caster.getUUID()) != running) {
            return;
        }
        boolean moment = !timed.due[cut];
        timed.due[cut] = true;
        // (Nothing said of it yet: its click may still come, a little after its moment.)
        if (timed.dealt[cut] == 0 && (overdue || cut < StrikeTiming.FREE || timed.said[cut] != StrikeTiming.PENDING)) {
            cutFalls(caster, running, cut);
        }
        if (moment && cut == timed.cuts.length - 1 && RUNNING.get(caster.getUUID()) == running) {
            LivingEntity target = running.target;
            running.letGo = true;
            if (running.mindOff && target instanceof Mob mob) {
                mob.setNoAi(false);
                running.mindOff = false;
            }
            if (both(caster, target)) {
                thrown(caster, target, THROWN_ALONG, THROWN_UP, null);
            }
        }
    }

    /**
     * Its player's client on how it timed one of its FINAL STRIKE's cuts (network/StrikeTimingPayload): kept, and if that
     * cut was waiting for it, it falls now. (Only what it is still waited for: a cut once, and none of the free ones.)
     */
    public static void timed(ServerPlayer player, int cut, boolean hit) {
        Running running = RUNNING.get(player.getUUID());
        Timed timed = running == null ? null : running.timed;
        if (timed == null || cut < StrikeTiming.FREE || cut >= timed.cuts.length || timed.dealt[cut] != 0 || timed.said[cut] != StrikeTiming.PENDING) {
            return;
        }
        timed.said[cut] = hit ? StrikeTiming.HIT : StrikeTiming.LATE;
        if (timed.due[cut]) {
            cutFalls(player, running, cut);
        }
    }

    /**
     * That cut of its FINAL STRIKE falls, as it was timed (nothing said of it: mistimed); and any before it that has not
     * yet, first (never out of turn).
     */
    private static void cutFalls(ServerPlayer caster, Running running, int cut) {
        Timed timed = running.timed;
        LivingEntity target = running.target;
        for (int i = 0; i <= cut; i++) {
            if (timed.dealt[i] == 0) {
                int falls = i;
                boolean hit = i < StrikeTiming.FREE || timed.said[i] == StrikeTiming.HIT, last = i == timed.cuts.length - 1;
                timed.dealt[i] = hit ? 1 : 2;
                // (Its last, falling on one thrown by it already, its click a little after its moment or waited for: that throw
                // is all that moves it. This hit does not knock it on (onKnockBack), so there is nothing new to tell anyone of
                // how it moves either: a player in the air, moved by its own client, is not set back to what is reckoned here.)
                boolean told = target.hurtMarked;
                running.late = running.letGo;
                OneShotGuard.blow(caster, target, last, () -> SkillEffects.finalStrikeCut(caster, target, falls, Ultis.finalStrikeTimes(caster, target),
                        hit ? StrikeTiming.TIMED : StrikeTiming.MISTIMED, !hit));
                if (running.late) {
                    target.hurtMarked = told;
                    running.late = false;
                }
                if (last) {
                    Vulnerable.over(caster);
                }
            }
        }
    }

    /**
     * Each tick, as it begins (before anyone is told where things are) and once all of it is done: whoever a FINAL STRIKE
     * is being done to is where it was, until its last cut throws it ({@link Pin}; the user's: "aunque omori no se mueve
     * del sitio si que su objetivo puede ser movido por una fuerza externa").
     */
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        holdAll(event.getServer().getTickCount());
    }

    @SubscribeEvent
    public static void onServerTickBegins(ServerTickEvent.Pre event) {
        holdAll(event.getServer().getTickCount());
    }

    private static void holdAll(long now) {
        if (RUNNING.isEmpty()) {
            return;
        }
        for (Running running : RUNNING.values()) {
            if (running.pin != null && !running.letGo) {
                running.pin.keep(now);
            }
        }
    }

    // (FINAL STRIKE is done from right up against its target, FINAL_STRIKE_NEAR blocks between the two: OMORI is brought to
    // that as it begins, nearer or further, by its own client (client/FollowUpClient: steered there tick by tick over its
    // first FINAL_STRIKE_STEPS_IN ticks, whatever was carrying it as it began; never over an edge). It used to be thrown
    // that way from here, only from the ground: begun in the air (a knife hit as it comes down from a leap), whatever was
    // carrying it carried it on, into its target.)

    // ---------------------------------------------------------------- held meanwhile

    /** Whether that player can do nothing now: in FINAL STRIKE (its OMORI, or the player it is done to), or shoved over by TRIP. */
    public static boolean held(Player player) {
        UUID id = player.getUUID();
        if (DOWN.containsKey(id) || HappyFollowUps.held(player) || AngryFollowUps.held(player) || MementoMori.held(player)) {
            return true;
        }
        Running own = RUNNING.get(id);
        if (own != null && own.what == FollowUp.FINAL_STRIKE) {
            return true;
        }
        for (Running running : RUNNING.values()) {
            if (running.what == FollowUp.FINAL_STRIKE && running.target == player && !running.letGo) {
                return true;
            }
        }
        return false;
    }

    /**
     * The knife hit that sets off ATTACK AGAIN or FINAL STRIKE does not knock its target back, nor does anything else
     * until the last cut of either (the cuts that follow are seen to land on it, there where it was hit): ATTACK AGAIN's
     * last cut knocks it back as any hit does, FINAL STRIKE's throws it.
     */
    @SubscribeEvent
    public static void onKnockBack(LivingKnockBackEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || RUNNING.isEmpty()) {
            return;
        }
        for (Running running : RUNNING.values()) {
            // (FINAL STRIKE's last cut, falling on it a moment after it was thrown: that throw is all that moves it.)
            if (running.target == target && running.what != FollowUp.TRIP && (!running.letGo || running.late)) {
                event.setCanceled(true);
                return;
            }
        }
    }

    /** In its FINAL STRIKE nothing hurts OMORI. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Running running = RUNNING.get(player.getUUID());
            if (running != null && running.what == FollowUp.FINAL_STRIKE) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(AttackEntityEvent event) {
        if (!event.getEntity().level().isClientSide && held(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        if (!event.getLevel().isClientSide && held(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getLevel().isClientSide && held(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUseEntity(PlayerInteractEvent.EntityInteract event) {
        if (!event.getLevel().isClientSide && held(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHitBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (!event.getLevel().isClientSide && held(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    // ---------------------------------------------------------------- coming and going

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ARMED.remove(player.getUUID());
            sync(player);
        }
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        ARMED.remove(id);
        DOWN.remove(id);
        Running running = RUNNING.get(id);
        if (running != null && event.getEntity() instanceof ServerPlayer player) {
            end(player, running, true);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ARMED.clear();
        RUNNING.clear();
        DOWN.clear();
        LAST_STRIKE.clear();
    }

    // ---------------------------------------------------------------- for tests and commands

    /**
     * Made ready whatever its bar says (tests, /followup ready): as chosen, if it has them. A HAPPY OMORI's own begin at
     * once (followup/HappyFollowUps: SPRINT, FRENZY; TRICKSHOT needs whom to throw at: its wheel's alone).
     */
    public static boolean armForTests(ServerPlayer player, FollowUp what) {
        if (!unlocked(player)) {
            return false;
        }
        if (what == FollowUp.SPRINT || what == FollowUp.TRICKSHOT || what == FollowUp.FRENZY) {
            return what != FollowUp.TRICKSHOT && HappyFollowUps.beginForTests(player, what);
        }
        if (what == FollowUp.LACERATION || what == FollowUp.TERMINATE) {
            return AngryFollowUps.beginForTests(player, what);
        }
        if (what == FollowUp.DEFENSIVE_RECOVERY || what == FollowUp.STABBING_STANCE) {
            return SadFollowUps.beginForTests(player, what);
        }
        if (what == FollowUp.MEMENTO_MORI) {
            return MementoMori.beginForTests(player);
        }
        ARMED.put(player.getUUID(), new Armed(what, player.server.getTickCount()));
        sync(player);
        return true;
    }

    /**
     * For tests: FINAL STRIKE done by that one to that one now, whatever it has ready or has ENERGY for (a test player's, to
     * a client's own player: what being held is like for the one it is done to).
     */
    public static void finalStrikeForTests(ServerPlayer caster, LivingEntity target) {
        finalStrike(caster, target);
    }

    /** For tests: how each cut of that player's last FINAL STRIKE fell (0: not yet, or never; 1: timed; 2: mistimed), or null. */
    @Nullable
    public static int[] lastStrikeForTests(ServerPlayer player) {
        int[] dealt = LAST_STRIKE.get(player.getUUID());
        return dealt == null ? null : dealt.clone();
    }
}
