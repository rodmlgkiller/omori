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
import com.omori.omorimod.skill.SkillUtil;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.stats.OmoriStats;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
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
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.HashMap;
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
 * is a skill's (skill/OmoriDamageTypes: its HIT, its criticals, its emotion's advantage, as any skill of its).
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
    /** FINAL STRIKE as a follow-up: the skill's own cuts, this many times as hard (the user's: "ampliados un 50%"). */
    static final float FINAL_STRIKE_TIMES = 1.5F;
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

        Running(FollowUp what, LivingEntity target, long until) {
            this.what = what;
            this.target = target;
            this.until = until;
        }
    }

    /** Server thread only. */
    private static final Map<UUID, Armed> ARMED = new HashMap<>();
    private static final Map<UUID, Running> RUNNING = new HashMap<>();
    /** Players shoved over by TRIP: down until then (the server's ticks). */
    private static final Map<UUID, Long> DOWN = new HashMap<>();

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
        PacketDistributor.sendToPlayer(player, FollowUpStatePayload.of(stage(player), armed == null ? null : armed.what, ticks));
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
        if (!OmoriBattle.get(player).inCombat() || FearArena.isIn(player.level())) {
            return false;
        }
        if (!player.level().getEntitiesOfClass(KiteKidEntity.class, player.getBoundingBox().inflate(64),
                kid -> kid.state() != KiteKidEntity.State.IDLE).isEmpty()) {
            return false;
        }
        return !(TheAbyss.isIn(player.level()) && AbyssLayout.Floor.at(player.getY()) == AbyssLayout.Floor.FINAL
                && !player.level().getEntitiesOfClass(AbbiEntity.class, player.getBoundingBox().inflate(220), AbbiEntity::fighting).isEmpty());
    }

    /** Why that follow-up can't be used by that player now (the end of its message's key), or null: it can. */
    @Nullable
    public static String why(ServerPlayer player, FollowUp what) {
        if (!unlocked(player) || !JuiceUtil.isOmori(player)) {
            return "locked";
        }
        if (RUNNING.containsKey(player.getUUID()) || held(player) || OmoriDefeat.active(player) || ForestStory.playing(player) != null
                || !player.isAlive() || player.isSpectator()) {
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
        String why = why(player, what);
        if (why != null) {
            OmoriMessages.show(player, Component.translatable("message." + OmoriMod.MOD_ID + ".followup." + why));
            sync(player);
            return;
        }
        ARMED.put(id, new Armed(what, player.server.getTickCount()));
        sync(player);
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
        Armed armed = ARMED.get(player.getUUID());
        // (Its hit ended it: nothing to follow up; it stays ready.)
        if (armed == null || armed.what == FollowUp.TRIP || !foe(player, target) || why(player, armed.what) != null) {
            return;
        }
        if (armed.what == FollowUp.ATTACK_AGAIN) {
            attackAgain(player, target);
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
        if (why != null && !why.equals("busy") || armed.what == FollowUp.TRIP && now - armed.since >= TRIP_WAITS) {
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

    private static void act(Entity who, @Nullable Entity target, int act, int ticks) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(who,
                new FollowUpActPayload(who.getId(), target == null ? -1 : target.getId(), act, who.level().getGameTime(), ticks));
    }

    /** Over (its time up, or {@code early}: its OMORI or its target gone): its target's mind back on, whoever was held let go. */
    private static void end(ServerPlayer caster, Running running, boolean early) {
        RUNNING.remove(caster.getUUID());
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

    // ---------------------------------------------------------------- ATTACK AGAIN

    /**
     * Two more cuts, quickly, on whom OMORI just hit: each (ATK x 2 + LUCK) - DEF as a skill's hit (OMORI's ATTACK AGAIN at
     * its best, Skills.json 48: that, twice), less {@link #AGAIN_LESS} (the user's); OMORI's own animation of it over its
     * target, its knife heard as each lands. Only the last of them knocks its target back ({@link #onKnockBack}): until
     * then it stays where the cuts are seen.
     */
    private static void attackAgain(ServerPlayer caster, LivingEntity target) {
        Running running = begin(caster, target, FollowUp.ATTACK_AGAIN, FollowUpActPayload.ATTACK_AGAIN, AGAIN_TICKS);
        SkillUtil.showAnimation(caster, target, "followup:attack_again", 0);
        for (int i = 0; i < AGAIN_CUTS.length; i++) {
            boolean last = i == AGAIN_CUTS.length - 1;
            SkillEffects.later(AGAIN_CUTS[i], () -> {
                running.letGo |= last;
                if (both(caster, target) && caster.distanceToSqr(target) <= AGAIN_REACH * AGAIN_REACH) {
                    // (LUCK on the scale ATTACK has in the attack damage attribute: a tenth of it, as LUCKY SLICE's.)
                    float damage = (float) (caster.getAttributeValue(Attributes.ATTACK_DAMAGE) * 2 + OmoriStats.current(caster).luck() / 10) * (1 - AGAIN_LESS);
                    if (target.hurt(OmoriDamageTypes.source(caster, OmoriDamageTypes.SKILL), damage)) {
                        ModSounds.playAt(target, ModSounds.KNIFE_HIT);
                    }
                }
            });
        }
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
        float damage = (float) (caster.getAttributeValue(Attributes.ATTACK_DAMAGE) + OmoriStats.current(caster).luck() / 10);
        if (!target.hurt(OmoriDamageTypes.source(caster, OmoriDamageTypes.SKILL), damage)) {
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
        DOWN.put(down.getUUID(), (long) down.server.getTickCount() + DOWN_TICKS);
        ARMED.remove(down.getUUID());
        act(down, by, FollowUpActPayload.DOWN, DOWN_TICKS);
        sync(down);
    }

    /**
     * Thrown away from who did it: that fast along the ground and up (blocks a tick), to come down some blocks off (FINAL
     * STRIKE's last cut: about four; TRIP's shove: about seven; players: their own client moves them). {@code meant}: the
     * way it is meant to go, if any (TRIP's), kept to unless who did it is still before it that way.
     */
    private static void thrown(LivingEntity by, LivingEntity target, double along, double up, @Nullable Vec3 meant) {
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
     * FINAL STRIKE's cuts on whom OMORI just hit, half as much again (skill/SkillEffects.finalStrikeOn), neither of them
     * moving or doing anything meanwhile (a mob's mind off; a player's client holds it), nothing hurting OMORI; its last
     * cut throws its target four blocks, and that is the end of it.
     */
    private static void finalStrike(ServerPlayer caster, LivingEntity target) {
        int last = SkillEffects.finalStrikeLastCut();
        Running running = begin(caster, target, FollowUp.FINAL_STRIKE, FollowUpActPayload.FINAL_STRIKE, last + FINAL_STRIKE_AFTER);
        if (target instanceof Mob mob && !mob.isNoAi()) {
            mob.setNoAi(true);
            running.mindOff = true;
        } else if (target instanceof ServerPlayer other) {
            ARMED.remove(other.getUUID());
            act(other, caster, FollowUpActPayload.HELD, last + HELD_LANDS);
            sync(other);
        }
        target.setDeltaMovement(Vec3.ZERO);
        SkillEffects.finalStrikeOn(caster, target, FINAL_STRIKE_TIMES, () -> {
            if (RUNNING.get(caster.getUUID()) != running) {
                return;
            }
            // Its last cut: its target let go (OMORI itself holds its pose a moment more), and thrown.
            running.letGo = true;
            if (running.mindOff && target instanceof Mob mob) {
                mob.setNoAi(false);
                running.mindOff = false;
            }
            if (both(caster, target)) {
                thrown(caster, target, THROWN_ALONG, THROWN_UP, null);
            }
        });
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
        if (DOWN.containsKey(id)) {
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
            if (running.target == target && running.what != FollowUp.TRIP && !running.letGo) {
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
    }

    // ---------------------------------------------------------------- for tests and commands

    /** Made ready whatever its bar says (tests, /followup arm): as chosen, if it has them. */
    public static boolean armForTests(ServerPlayer player, FollowUp what) {
        if (!unlocked(player)) {
            return false;
        }
        ARMED.put(player.getUUID(), new Armed(what, player.server.getTickCount()));
        sync(player);
        return true;
    }
}
