package com.omori.omorimod.followup;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.abyss.TheAbyss;
import com.omori.omorimod.battle.OmoriBattle;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.effect.ModParticles;
import com.omori.omorimod.effect.Vulnerable;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.network.AngryActPayload;
import com.omori.omorimod.network.AngryStepPayload;
import com.omori.omorimod.network.ShakePayload;
import com.omori.omorimod.network.SlashPayload;
import com.omori.omorimod.skill.OmoriDamageTypes;
import com.omori.omorimod.skill.SkillEffects;
import com.omori.omorimod.stranger.StrangerFight;

import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.stats.AsItComes;
import com.omori.omorimod.stats.OmoriCombat;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The follow-ups of an OMORI that is ANGRY, ENRAGED or FURIOUS ({@link FollowUp}: CRIPPLING STAB, LACERATION, TERMINATE;
 * the user's: "las habilidades follow up de la emocion angry enraged furious"), the server's side: what each is from the
 * moment it is used. Who has follow-ups, their ENERGY, whether one can be used: {@link FollowUps}.
 * <ul>
 * <li>CRIPPLING STAB ({@link #stab}; made ready as ATTACK AGAIN is, it happens on its OMORI's next knife hit): that hit
 * landed, a stab right after it ({@link #STAB_AT} ticks: {@link #STAB_HARD} knife hits' worth, a skill's hit), which
 * leaves whom it lands on VULNERABLE for a minute (effect/Vulnerable: the next hit of its OMORI's that lands on it, half
 * as much again).</li>
 * <li>LACERATION ({@link #begin}): for {@link #LACERATION_CUTS} ticks its arm drawn back across itself (its player turning
 * it still, no more), then one cut from its left to its right through every foe in the {@link #LACERATION_WIDE} blocks by
 * {@link #LACERATION_DEEP} before it, the way it faces then: {@link #LACERATION_HARD} knife hits' worth each (a skill's
 * hit), and BLEEDING for half a minute (effect/Bleeding).</li>
 * <li>TERMINATE ({@link #begin}): behind its arms for up to {@link #GUARD_TICKS} ticks (ended sooner by its use key), what
 * hurts it {@link #GUARD_TAKES} of what it would be, hitting nothing itself, a stage angrier every two seconds of it (as
 * far as FURIOUS; heard, not said); its wrath, 1 at first, grows meanwhile: by each line its player stops on its heart
 * (its own client's count, client/WrathGame: one line at a time, the next as that one is stopped; {@link #LINE_LEAST} to
 * {@link #LINE_MOST} by how near its middle; {@link #step}), and by what it takes ({@link #HURT_PER} hundredths of its
 * HEART for a whole point). Then, for {@link #PRIMED_TICKS} ticks, whom its knife hits first it runs through
 * ({@link #execute}): its knife into it ({@link #FIRST_SHARE} of all it deals; it bleeds from then, ten seconds for each
 * point of its wrath), turned in it ({@link #TWISTS} times {@link #TWIST_SHARE}), and up out of it (the rest), which
 * throws it up; all of it {@link #TERMINATE_HARD} knife hits' worth times its wrath; none of those can MISS, each critical
 * or not as any hit. Neither of them does anything meanwhile, nothing hurts OMORI, and whom it is done to does not die of
 * it before its last cut (what a blow could not take from it is that cut's).</li>
 * </ul>
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class AngryFollowUps {

    // ---------------------------------------------------------------- CRIPPLING STAB

    /** Its stab: when it lands, after the knife hit that sets it off, and how long its motion lasts (ticks); how hard (knife hits' worth). */
    public static final int STAB_AT = 3, STAB_TICKS = 15;
    public static final float STAB_HARD = 3;
    /** How long whom it lands on is VULNERABLE (ticks: the user's minute). */
    public static final int VULNERABLE_TICKS = 20 * 60;
    /** How near its target OMORI stabs from (blocks between the two: its own client takes it there), and how near it has to be still. */
    public static final double STAB_NEAR = 0.7;
    private static final double STAB_REACH = 8;

    // ---------------------------------------------------------------- LACERATION

    /** Its arm drawn back for this long, then its cut (ticks: the user's half second); how long all of it lasts. */
    public static final int LACERATION_CUTS = 10, LACERATION_TICKS = 26;
    public static final float LACERATION_HARD = 4;
    /** What its cut goes through: this wide, this far before it, from this far under its feet to this far over them (blocks). */
    public static final double LACERATION_WIDE = 4, LACERATION_DEEP = 4, LACERATION_BELOW = 1, LACERATION_ABOVE = 3;
    /** How long whom it cuts bleeds (ticks: half a minute). */
    public static final int BLEEDING_TICKS = 20 * 30;

    // ---------------------------------------------------------------- TERMINATE

    /** Behind its arms for this long at most; then its wrath kept for this long (ticks: ten seconds, forty). */
    public static final int GUARD_TICKS = 200, PRIMED_TICKS = 800;
    /** Behind its arms, what hurts it is this much of what it would be. */
    public static final float GUARD_TAKES = 0.7F;
    /**
     * Its lines: the first this long after it begins (ticks); then one at a time, the next as the one before it is stopped,
     * with nothing between them (the user's: "en vez de acomularse solo saldra una cuando la anterior sea fijada sin
     * cooldown entre si"); no more of them told of than this many a tick (more than a hand stops).
     */
    public static final int LINE_FIRST = 12;
    private static final int LINES_A_TICK = 2;
    /** What a line stopped on its heart adds to its wrath: right through its middle; by its very edge. */
    public static final float LINE_MOST = 0.4F, LINE_LEAST = 0.05F;
    /**
     * Behind its arms it is a stage angrier this often (ticks: every two seconds), as far as FURIOUS: heard, not said (the
     * user's: "subira un nivel de emocion de rabia sin texto pero con el sonido como con frenzy").
     */
    public static final int ANGRIER_EVERY = 40;
    /** What it takes behind its arms adds to its wrath: a whole point for this many hundredths of all its HEART. */
    public static final float HURT_PER = 20;
    /** A line stopped as its charge ended is still taken this long after (ticks: its client's word on its way). */
    private static final int LINE_GRACE = 10;
    /** What it deals in all: this many knife hits' worth, times its wrath. */
    public static final float TERMINATE_HARD = 5;
    /** ...its first stab's share of that; each turn of its knife's, and how many of them; its last cut's: the rest. */
    public static final float FIRST_SHARE = 0.2F, TWIST_SHARE = 0.01F;
    public static final int TWISTS = 10;
    /** Its stab leaves whom it is done to BLEEDING: this long for each point of its wrath (ticks: the user's ten seconds times its multiplier). */
    public static final int EXEC_BLEEDS = 20 * 10;
    /** When each falls (ticks after its knife hit): its stab; the first turn of its knife (one a tick from then); its last cut; and how long all of it lasts. */
    public static final int EXEC_STAB = 9, EXEC_TWIST = 22, EXEC_RIP = 38, EXEC_TICKS = 72;
    /**
     * How near its target OMORI does it from (blocks between the two: its own client takes it there): its knife hand, at
     * arm's length before it, at its target's own front: all its blade in it.
     */
    public static final double EXEC_NEAR = 0.78;
    /** Its last cut throws whom it lands on up: this fast, and away from it (blocks a tick): about three and a half blocks up. */
    public static final double LIFT_UP = 0.75, LIFT_AWAY = 0.1;

    /** What of one of them is going on. */
    public static final int STABBING = 0, CUTTING = 1, GUARDING = 2, PRIMED = 3, EXECUTING = 4;

    /** One of them going on: whose is the key of {@link #GOING}. */
    private static final class Going {
        final FollowUp what;
        int phase;
        long phaseAt, until;
        /** Whom it is done to (CRIPPLING STAB, TERMINATE's end); whether its mind was put off; whether it has been let go of (its last blow fallen). */
        @Nullable
        LivingEntity target;
        boolean mindOff, letGo;
        @Nullable
        Pin pin;
        /** TERMINATE: its wrath; what of it came from what it took; the next of its lines to be said of; how many times it has got angrier behind its arms. */
        float wrath = 1, hurt;
        int nextLine, angrier;
        /** ...all it deals, its target's armor had its say; what its blows so far could not take from one not to die yet; whether its last cut is falling now. */
        float total, carry;
        boolean ripping;

        Going(FollowUp what, int phase, long now, long until) {
            this.what = what;
            this.phase = phase;
            this.phaseAt = now;
            this.until = until;
        }
    }

    /** Server thread only. */
    private static final Map<UUID, Going> GOING = new HashMap<>();
    /**
     * For tests: that player's last LACERATION: {how many it cut}; its last TERMINATE: {its wrath, all it was to deal, how
     * many of its blows fell, how it ended: 0 not yet, 1 its last cut fell, 2 nobody hit in time, 3 cut short}.
     */
    private static final Map<UUID, int[]> LAST_CUT = new HashMap<>();
    private static final Map<UUID, float[]> LAST_END = new HashMap<>();

    private AngryFollowUps() {
    }

    // ---------------------------------------------------------------- for FollowUps

    /** Whether one of them is going on for that player (no other follow-up meanwhile). */
    static boolean going(Player player) {
        return GOING.containsKey(player.getUUID());
    }

    /** The one of them to be shown as ready under its ENERGY bar (TERMINATE, its wrath kept), or null. */
    @Nullable
    static FollowUp shown(ServerPlayer player) {
        Going going = GOING.get(player.getUUID());
        return going != null && going.phase == PRIMED ? going.what : null;
    }

    /** ...and how long it has left (ticks; 0: nothing to count). */
    static int shownLeft(ServerPlayer player) {
        Going going = GOING.get(player.getUUID());
        return going == null || going.phase != PRIMED ? 0 : (int) Math.max(1, going.until - player.server.getTickCount());
    }

    /**
     * Whether that player can do nothing of its own now for one of them: its OMORI in its stab, its LACERATION, or what
     * its TERMINATE ends in; or the one that is done to, until its last cut.
     */
    static boolean held(Player player) {
        Going own = GOING.get(player.getUUID());
        if (own != null && (own.phase == STABBING || own.phase == CUTTING || own.phase == EXECUTING)) {
            return true;
        }
        for (Going going : GOING.values()) {
            if (going.target == player && going.phase == EXECUTING && !going.letGo) {
                return true;
            }
        }
        return false;
    }

    /** Whether that player is behind its arms (TERMINATE's charge: it walks, it hits nothing, it uses nothing). */
    public static boolean guarding(Player player) {
        Going own = GOING.get(player.getUUID());
        return own != null && own.phase == GUARDING;
    }

    // ---------------------------------------------------------------- bits

    private static void act(Entity who, @Nullable Entity target, int act, int ticks, int data) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(who, new AngryActPayload(who.getId(), target == null ? -1 : target.getId(), act, ticks, data));
    }

    private static void sound(Entity at, SoundEvent sound, float volume, float pitch) {
        at.level().playSound(null, at.getX(), at.getY(), at.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    /** One of OMORI's own sounds by its name (sounds.json: "angry...."). */
    private static void sound(Entity at, String name, float volume, float pitch) {
        sound(at, TheAbyss.sound(name), volume, pitch);
    }

    private static boolean both(ServerPlayer caster, LivingEntity target) {
        return SkillEffects.stillThere(target) && caster.isAlive() && !caster.isRemoved() && target.level() == caster.level();
    }

    /** Blood out of that one, every way: so many drops, thrown so fast. */
    private static void blood(LivingEntity from, int drops, double fast) {
        if (from.level() instanceof ServerLevel level) {
            level.sendParticles(ModParticles.blood(from), from.getX(), from.getY() + from.getBbHeight() * 0.58, from.getZ(), drops,
                    from.getBbWidth() * 0.2, from.getBbHeight() * 0.1, from.getBbWidth() * 0.2, fast);
        }
    }

    private static void crits(LivingEntity at, int count, double fast) {
        if (at.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.CRIT, at.getX(), at.getY() + at.getBbHeight() * 0.6, at.getZ(), count, 0.25, 0.2, 0.25, fast);
        }
    }

    // ---------------------------------------------------------------- beginning and ending

    /**
     * LACERATION or TERMINATE, chosen on its wheel by one that can use it now (FollowUps#choose: it has it, its ENERGY bar
     * is up with ENERGY enough): its ENERGY taken, and it begins.
     */
    static void begin(ServerPlayer player, FollowUp what) {
        long now = player.server.getTickCount();
        OmoriBattle.spendEnergy(player, what.energy(player));
        if (what == FollowUp.LACERATION) {
            Going going = new Going(what, CUTTING, now, now + LACERATION_TICKS);
            GOING.put(player.getUUID(), going);
            LAST_CUT.put(player.getUUID(), new int[]{-1});
            act(player, null, AngryActPayload.LACERATE, LACERATION_TICKS, 0);
            sound(player, "angry.laceration_wind", 0.9F, 1);
            // (STRANGER may cover itself before its cut: stranger/StrangerCocoon.)
            for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(LACERATION_DEEP + 2),
                    e -> StrangerFight.fought(e) && lacerated(player, e))) {
                StrangerFight.threatened(player, target,
                        SkillEffects.expected(player, target, AsItComes.hit(player, target) * LACERATION_HARD, OmoriDamageTypes.SKILL), LACERATION_CUTS);
            }
            SkillEffects.later(LACERATION_CUTS, () -> lacerate(player, going));
        } else {
            Going going = new Going(what, GUARDING, now, now + GUARD_TICKS);
            GOING.put(player.getUUID(), going);
            LAST_END.put(player.getUUID(), new float[]{1, 0, 0, 0});
            act(player, null, AngryActPayload.GUARD, GUARD_TICKS, 100);
            sound(player, "angry.guard", 0.9F, 1);
            sound(player, ModSounds.EMOTION_ANGRY.value(), 0.7F, 0.8F);
        }
        FollowUps.sync(player);
    }

    /** Over: whoever it held let go of; {@code told}: everyone told it is (cut short). */
    private static void end(ServerPlayer player, Going going, boolean told) {
        if (GOING.get(player.getUUID()) == going) {
            GOING.remove(player.getUUID());
        }
        // (Whatever of its hits was one hit to VULNERABLE: over, if its last one did not say so.)
        Vulnerable.over(player);
        release(going, told);
        if (told) {
            act(player, null, AngryActPayload.NONE, 0, 0);
        }
        if (!player.isRemoved() && player.connection != null) {
            FollowUps.sync(player);
        }
    }

    /** Whether a follow-up has {@code target} now. */
    public static boolean on(LivingEntity target) {
        return GOING.values().stream().anyMatch(going -> going.target == target);
    }

    /** Every follow-up that has {@code target} is cut short (stranger/StrangerCocoon, its vines bursting). */
    public static void interrupt(ServerPlayer target) {
        for (Map.Entry<UUID, Going> one : List.copyOf(GOING.entrySet())) {
            ServerPlayer player = target.server.getPlayerList().getPlayer(one.getKey());
            if (one.getValue().target == target && player != null) {
                ended(player, 3);
                end(player, one.getValue(), true);
            }
        }
    }

    /** Whoever it held let go of: its mind back on; a player told so ({@code told}: its own motion of being held ends there). */
    private static void release(Going going, boolean told) {
        LivingEntity target = going.target;
        going.pin = null;
        if (target == null) {
            return;
        }
        if (going.mindOff && target instanceof Mob mob) {
            mob.setNoAi(false);
            going.mindOff = false;
        }
        if (told && !going.letGo && target instanceof ServerPlayer other && !other.isRemoved()) {
            act(other, null, AngryActPayload.NONE, 0, 0);
            FollowUps.sync(other);
        }
        going.letGo = true;
    }

    // ---------------------------------------------------------------- tick by tick

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Going going = GOING.get(player.getUUID());
        if (going == null) {
            return;
        }
        long now = player.server.getTickCount();
        if (!player.isAlive() || player.isSpectator() || OmoriDefeat.active(player)) {
            ended(player, 3);
            end(player, going, true);
            return;
        }
        switch (going.phase) {
            case GUARDING -> {
                if (now >= going.until) {
                    primed(player, going);
                } else if ((now - going.phaseAt) / ANGRIER_EVERY > going.angrier) {
                    // One stage angrier every two seconds of it, heard, not said (as a FRENZY makes it happier).
                    going.angrier = (int) ((now - going.phaseAt) / ANGRIER_EVERY);
                    Emotion feels = EmotionUtil.get(player);
                    Emotion next = feels == Emotion.ANGRY ? Emotion.ENRAGED : feels == Emotion.ENRAGED ? Emotion.FURIOUS : null;
                    if (next != null) {
                        EmotionUtil.setAndSync(player, next);
                    }
                }
            }
            case PRIMED -> {
                if (now >= going.until) {
                    // Nobody hit in time: its wrath gone.
                    ended(player, 2);
                    sound(player, ModSounds.MISS.value(), 0.7F, 0.7F);
                    end(player, going, true);
                }
            }
            case EXECUTING -> {
                LivingEntity target = going.target;
                // (Whom it is done to gone before its last cut: nothing left to cut. After it: its motion to its end all the same.)
                if (now >= going.until || !going.letGo && (target == null || !SkillEffects.stillThere(target) || target.level() != player.level())) {
                    if (now < going.until) {
                        ended(player, 3);
                    }
                    end(player, going, now < going.until);
                }
            }
            default -> {
                if (now >= going.until) {
                    end(player, going, false);
                }
            }
        }
    }

    private static void ended(ServerPlayer player, int how) {
        float[] last = LAST_END.get(player.getUUID());
        if (last != null && last[3] == 0) {
            last[3] = how;
        }
    }

    /** Whoever is kept where it is (whom a TERMINATE is done to): as each tick begins and once it is done ({@link Pin}). */
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        keepAll(event.getServer().getTickCount());
    }

    @SubscribeEvent
    public static void onServerTickBegins(ServerTickEvent.Pre event) {
        keepAll(event.getServer().getTickCount());
    }

    private static void keepAll(long now) {
        if (GOING.isEmpty()) {
            return;
        }
        for (Going going : GOING.values()) {
            if (going.pin != null && !going.letGo) {
                going.pin.keep(now);
            }
        }
    }

    // ---------------------------------------------------------------- CRIPPLING STAB

    /**
     * Its OMORI's knife hit landed on someone, CRIPPLING STAB ready (FollowUps#onKnifeHit): its ENERGY taken, and its stab
     * right after that hit (which does not knock its target back: it is there for it), {@link #STAB_HARD} knife hits' worth,
     * a skill's hit; landed, whom it lands on is VULNERABLE for a minute.
     */
    static void stab(ServerPlayer player, LivingEntity target) {
        long now = player.server.getTickCount();
        OmoriBattle.spendEnergy(player, FollowUp.CRIPPLING_STAB.energy(player));
        Going going = new Going(FollowUp.CRIPPLING_STAB, STABBING, now, now + STAB_TICKS);
        going.target = target;
        GOING.put(player.getUUID(), going);
        act(player, target, AngryActPayload.STAB, STAB_TICKS, 0);
        // (STRANGER may cover itself before its stab: stranger/StrangerCocoon.)
        StrangerFight.threatened(player, target, SkillEffects.expected(player, target, AsItComes.hit(player, target) * STAB_HARD, OmoriDamageTypes.SKILL), STAB_AT);
        sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F, 1.7F);
        // (The knife hit that set it off and its stab: one hit to VULNERABLE, if its target was so already; over with its stab.)
        Vulnerable.oneUse(player, STAB_AT);
        SkillEffects.later(STAB_AT, () -> {
            if (GOING.get(player.getUUID()) != going) {
                return;
            }
            // (Its stab knocks back as any hit does.)
            going.letGo = true;
            if (!both(player, target) || player.distanceToSqr(target) > STAB_REACH * STAB_REACH) {
                Vulnerable.over(player);
                return;
            }
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(target, new SlashPayload(target.getId(), com.omori.omorimod.item.KnifeRules.kind(player).ordinal()));
            boolean landed = target.hurt(OmoriDamageTypes.source(player, OmoriDamageTypes.SKILL), AsItComes.hit(player, target) * STAB_HARD);
            // (What it found on it is used up by now; what this stab leaves it is new.)
            Vulnerable.over(player);
            if (landed) {
                sound(target, "angry.stab", 1, 1);
                sound(target, "angry.wound", 0.8F, 1.15F);
                blood(target, 16, 0.17);
                crits(target, 12, 0.6);
                if (SkillEffects.stillThere(target)) {
                    target.addEffect(new MobEffectInstance(ModEffects.VULNERABLE, VULNERABLE_TICKS, 0), player);
                }
            }
        });
        FollowUps.sync(player);
    }

    // ---------------------------------------------------------------- LACERATION

    /** Whether that one is within what a LACERATION of {@code player}'s cuts through, the way it faces now. */
    public static boolean lacerated(LivingEntity player, LivingEntity other) {
        Vec3 ahead = Vec3.directionFromRotation(0, player.getYRot()), aside = new Vec3(-ahead.z, 0, ahead.x);
        Vec3 to = other.position().subtract(player.position());
        double along = to.dot(ahead), across = to.dot(aside), half = other.getBbWidth() / 2;
        return along + half >= 0 && along - half <= LACERATION_DEEP && Math.abs(across) - half <= LACERATION_WIDE / 2
                && other.getY() + other.getBbHeight() >= player.getY() - LACERATION_BELOW && other.getY() <= player.getY() + LACERATION_ABOVE;
    }

    /** Its cut: every foe within it, in its sight, {@link #LACERATION_HARD} knife hits' worth (a skill's hit); cut, it bleeds. */
    private static void lacerate(ServerPlayer player, Going going) {
        if (GOING.get(player.getUUID()) != going || !player.isAlive()) {
            return;
        }
        sound(player, "angry.laceration", 1, 1);
        sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.6F);
        AABB about = player.getBoundingBox().inflate(LACERATION_DEEP + 2, LACERATION_ABOVE + 1, LACERATION_DEEP + 2);
        List<LivingEntity> cut = new ArrayList<>(player.level().getEntitiesOfClass(LivingEntity.class, about,
                e -> FollowUps.foe(player, e) && lacerated(player, e) && player.hasLineOfSight(e)));
        cut.sort(Comparator.comparingDouble(e -> e.distanceToSqr(player)));
        int landed = 0;
        for (LivingEntity target : com.omori.omorimod.crawler.KingCrawler.atOnce(cut)) {
            if (target.hurt(OmoriDamageTypes.source(player, OmoriDamageTypes.SKILL), AsItComes.hit(player, target) * LACERATION_HARD)) {
                landed++;
                ModSounds.playAt(target, ModSounds.KNIFE_HIT);
                sound(target, "angry.wound", 0.7F, 0.95F);
                blood(target, 18, 0.2);
                if (SkillEffects.stillThere(target)) {
                    target.addEffect(new MobEffectInstance(ModEffects.BLEEDING, BLEEDING_TICKS, 0), player);
                }
            }
        }
        int[] last = LAST_CUT.get(player.getUUID());
        if (last != null) {
            last[0] = landed;
        }
        if (landed > 0) {
            PacketDistributor.sendToPlayer(player, ShakePayload.INSTANCE);
        }
    }

    // ---------------------------------------------------------------- TERMINATE: its charge

    /** Its wrath as it is now, said to everyone who sees it (its own client: what of it came from what it took). */
    private static void wrathSaid(ServerPlayer player, Going going) {
        float[] last = LAST_END.get(player.getUUID());
        if (last != null) {
            last[0] = going.wrath;
        }
        act(player, null, AngryActPayload.WRATH, Math.round(going.hurt * 1000), Math.round(going.wrath * 100));
    }

    /**
     * What its own client says its player has done in its charge (network/AngryStepPayload): one of its lines stopped
     * (which, and what it adds: nothing if it missed its heart; each line once, in turn, none before it is there), or its
     * charge let go of.
     */
    public static void step(ServerPlayer player, int step, int data, int more) {
        Going going = GOING.get(player.getUUID());
        if (going == null || going.what != FollowUp.TERMINATE) {
            return;
        }
        long now = player.server.getTickCount();
        if (step == AngryStepPayload.RELEASE) {
            if (going.phase == GUARDING) {
                primed(player, going);
            }
        } else if (step == AngryStepPayload.LINE) {
            boolean charging = going.phase == GUARDING || going.phase == PRIMED && now - going.phaseAt <= LINE_GRACE;
            long charged = going.phase == GUARDING ? now - going.phaseAt : GUARD_TICKS;
            // (Each line once, in turn; none before the first is there; no more of them than a hand could have stopped by now.)
            if (!charging || data < going.nextLine || charged < LINE_FIRST - 3 || data > (charged - LINE_FIRST + 4) * LINES_A_TICK) {
                return;
            }
            going.nextLine = data + 1;
            float adds = Math.min(LINE_MOST, more / 1000F);
            if (adds > 0) {
                going.wrath += Math.max(LINE_LEAST, adds);
                wrathSaid(player, going);
            }
        }
    }

    /** Its charge over (its time up, or let go of): out from behind its arms, its wrath kept until its knife hits someone. */
    private static void primed(ServerPlayer player, Going going) {
        long now = player.server.getTickCount();
        going.phase = PRIMED;
        going.phaseAt = now;
        going.until = now + PRIMED_TICKS;
        act(player, null, AngryActPayload.PRIMED, PRIMED_TICKS, Math.round(going.wrath * 100));
        sound(player, "angry.shine", 0.9F, 0.8F);
        sound(player, ModSounds.EMOTION_ANGRY_2.value(), 0.8F, 0.9F);
        FollowUps.sync(player);
    }

    // ---------------------------------------------------------------- TERMINATE: its end

    /**
     * Its OMORI's knife hit landed on someone (FollowUps#onKnifeHit): its wrath kept, that one is whom it is done to
     * ({@link #execute}). Whether it was.
     */
    static boolean knifeLanded(ServerPlayer player, LivingEntity target) {
        Going going = GOING.get(player.getUUID());
        if (going == null || going.phase != PRIMED || !FollowUps.foe(player, target) || !both(player, target)) {
            return false;
        }
        execute(player, going, target);
        return true;
    }

    /**
     * What its TERMINATE ends in, on whom its knife just hit: neither of them moving or doing anything meanwhile (a mob's
     * mind off; a player's client holds it), nothing hurting OMORI. All it deals is reckoned now ({@link #TERMINATE_HARD}
     * knife hits' worth times its wrath, its target's armor having its say once, as FINAL STRIKE's cuts): its stab,
     * {@link #FIRST_SHARE} of it; its knife turned in it, {@link #TWISTS} times {@link #TWIST_SHARE}; its last cut, up out
     * of it, the rest, and that one thrown up.
     */
    private static void execute(ServerPlayer player, Going going, LivingEntity target) {
        long now = player.server.getTickCount();
        going.phase = EXECUTING;
        going.phaseAt = now;
        going.until = now + EXEC_TICKS;
        going.target = target;
        going.letGo = false;
        going.carry = 0;
        going.total = SkillEffects.afterArmorOf(player, target, AsItComes.hit(player, target) * Ultis.terminateHard(player, target) * going.wrath);
        OneShotGuard.begins(player, target, true);
        StrangerFight.threatened(player, target, SkillEffects.expected(player, target, going.total, OmoriDamageTypes.SKILL_FRENZY), EXEC_RIP);
        float[] last = LAST_END.get(player.getUUID());
        if (last != null) {
            last[0] = going.wrath;
            last[1] = going.total;
        }
        if (target instanceof Mob mob && !mob.isNoAi()) {
            mob.setNoAi(true);
            going.mindOff = true;
        } else if (target instanceof ServerPlayer other) {
            FollowUps.putAway(other);
            act(other, player, AngryActPayload.EXECUTED, EXEC_RIP + 3, 0);
            FollowUps.sync(other);
        }
        target.setDeltaMovement(Vec3.ZERO);
        going.pin = new Pin(target, now);
        player.resetAttackStrengthTicker();
        act(player, target, AngryActPayload.EXECUTE, EXEC_TICKS, Math.round(going.wrath * 100));
        sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.9F, 0.5F);
        // (The knife hit that set it off and all its blows: one hit to VULNERABLE, over with its last cut: the user's "el
        // terminate no se eliminaria el effecto vulnerable con el primer golpe si no con el ultimo".)
        Vulnerable.oneUse(player, EXEC_RIP);
        SkillEffects.later(EXEC_STAB, () -> blow(player, going, FIRST_SHARE, 0));
        for (int i = 0; i < TWISTS; i++) {
            int turn = i;
            SkillEffects.later(EXEC_TWIST + i, () -> blow(player, going, TWIST_SHARE, 1 + turn));
        }
        SkillEffects.later(EXEC_RIP, () -> rip(player, going));
        FollowUps.sync(player);
    }

    /** One of its blows before its last: its stab ({@code which} 0), a turn of its knife (1 on): that share of all it deals. */
    private static void blow(ServerPlayer player, Going going, float share, int which) {
        LivingEntity target = going.target;
        if (GOING.get(player.getUUID()) != going || target == null || !both(player, target)) {
            return;
        }
        float[] last = LAST_END.get(player.getUUID());
        if (last != null) {
            last[2]++;
        }
        OneShotGuard.blow(player, target, false, () -> target.hurt(OmoriDamageTypes.source(player, OmoriDamageTypes.SKILL_FRENZY), going.total * share));
        if (which == 0) {
            sound(target, "angry.pierce", 1, 1);
            sound(target, "angry.wound", 0.9F, 0.8F);
            ModSounds.playAt(target, ModSounds.KNIFE_HIT);
            blood(target, 22, 0.18);
            // Run through, it bleeds: ten seconds for each point of its wrath (the user's: "despues de la apuñalada aplicara el
            // effecto de bleeding por 10 segudos x multiplicador de daño final").
            if (SkillEffects.stillThere(target)) {
                target.addEffect(new MobEffectInstance(ModEffects.BLEEDING, Math.round(EXEC_BLEEDS * going.wrath), 0), player);
            }
        } else {
            if (which == 1) {
                sound(target, "angry.twist", 1, 1);
            }
            sound(target, "angry.crunch", 0.6F, 0.8F + 0.06F * which);
            target.level().playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.KNIFE_HIT, SoundSource.PLAYERS, 0.5F, 0.8F + 0.07F * which);
            blood(target, 5, 0.1);
        }
    }

    /**
     * Its last cut, up out of whom it is done to: the rest of all it deals, and what its blows before could not take from
     * it; that one let go of (a mob's mind back on) and thrown up, a player down after.
     */
    private static void rip(ServerPlayer player, Going going) {
        LivingEntity target = going.target;
        if (GOING.get(player.getUUID()) != going || target == null) {
            return;
        }
        ended(player, 1);
        float[] last = LAST_END.get(player.getUUID());
        if (last != null) {
            last[2]++;
        }
        if (going.mindOff && target instanceof Mob mob) {
            mob.setNoAi(false);
            going.mindOff = false;
        }
        going.pin = null;
        if (!both(player, target)) {
            going.letGo = true;
            return;
        }
        going.ripping = true;
        OneShotGuard.blow(player, target, true, () -> target.hurt(OmoriDamageTypes.source(player, OmoriDamageTypes.SKILL_FRENZY),
                going.total * (1 - FIRST_SHARE - TWISTS * TWIST_SHARE) + going.carry));
        going.ripping = false;
        going.letGo = true;
        Vulnerable.over(player);
        sound(target, "angry.rip", 1, 1);
        sound(target, ModSounds.SKILL_HACK_AWAY.value(), 0.8F, 0.75F);
        ModSounds.playAt(target, ModSounds.KNIFE_HIT);
        blood(target, 60, 0.3);
        crits(target, 30, 1);
        PacketDistributor.sendToPlayer(player, ShakePayload.INSTANCE);
        if (target.isRemoved()) {
            return;
        }
        // (Up, and a little away from it: alive or not, it goes up.)
        Vec3 away = target.position().subtract(player.position()).multiply(1, 0, 1);
        away = away.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, player.getYRot()) : away.normalize();
        target.setDeltaMovement(away.scale(LIFT_AWAY).add(0, LIFT_UP, 0));
        target.hasImpulse = true;
        target.hurtMarked = true;
        if (target instanceof ServerPlayer down && SkillEffects.stillThere(down)) {
            FollowUps.thrownUp(down, player);
        }
    }

    // ---------------------------------------------------------------- meanwhile

    /** Nothing hurts OMORI in what its TERMINATE ends in; behind its arms, what does is {@link #GUARD_TAKES} of what it would be. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Going going = GOING.get(player.getUUID());
        if (going == null) {
            return;
        }
        if (going.phase == EXECUTING) {
            event.setCanceled(true);
        } else if (going.phase == GUARDING && !event.getSource().is(OmoriDamageTypes.EXACT)) {
            // (But what is dealt as an exact amount, a glitch's: nothing changes that.)
            event.setAmount(event.getAmount() * GUARD_TAKES);
        }
    }

    /**
     * Whom a TERMINATE is done to does not die of it before its last cut: a blow before that takes no more from it than
     * leaves it its last of its HEART (shown as what it was all the same: stats/OmoriCombat#showAs), and what it could not
     * take is its last cut's.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamagePre(LivingDamageEvent.Pre event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || GOING.isEmpty()) {
            return;
        }
        for (Going going : GOING.values()) {
            if (going.target == target && going.phase == EXECUTING && !going.letGo && !going.ripping) {
                float most = Math.max(0, target.getHealth() + target.getAbsorptionAmount() - 1);
                if (event.getNewDamage() > most) {
                    // (Its last cut is half as much again too on one VULNERABLE: what is kept for it, as it was before that.)
                    float kept = event.getNewDamage() - most;
                    going.carry += Vulnerable.has(target, event.getSource().getEntity()) ? kept / ModEffects.VULNERABLE_HIT : kept;
                    OmoriCombat.showAs(target, event.getNewDamage());
                    event.setNewDamage(most);
                }
                return;
            }
        }
    }

    /** Behind its arms, what it takes adds to its wrath: by how much of all its HEART that was. */
    @SubscribeEvent
    public static void onDamagePost(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getNewDamage() <= 0) {
            return;
        }
        Going going = GOING.get(player.getUUID());
        if (going == null || going.phase != GUARDING || player.getMaxHealth() <= 0) {
            return;
        }
        float adds = event.getNewDamage() / player.getMaxHealth() * 100 / HURT_PER;
        going.hurt += adds;
        going.wrath += adds;
        wrathSaid(player, going);
    }

    /** Whom its stab is about to land on, and whom its TERMINATE is done to: nothing knocks them about until its last blow. */
    @SubscribeEvent
    public static void onKnockBack(LivingKnockBackEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || GOING.isEmpty()) {
            return;
        }
        for (Going going : GOING.values()) {
            if (going.target == target && (going.phase == STABBING || going.phase == EXECUTING) && (!going.letGo || going.ripping)) {
                event.setCanceled(true);
                return;
            }
        }
    }

    /** Behind its arms it hits nothing. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(AttackEntityEvent event) {
        if (!event.getEntity().level().isClientSide && guarding(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Going own = GOING.get(player.getUUID());
        if (own != null) {
            end(player, own, true);
        }
        // (Whoever was doing one of them to it: its target gone, as its tick sees.)
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        GOING.clear();
        LAST_CUT.clear();
        LAST_END.clear();
    }

    // ---------------------------------------------------------------- for tests

    /** For tests: which of them is going on for that player, or null. */
    @Nullable
    public static FollowUp goingForTests(ServerPlayer player) {
        Going going = GOING.get(player.getUUID());
        return going == null ? null : going.what;
    }

    /** For tests: what moment of it that player's is at (0 its stab, 1 its LACERATION, 2 behind its arms, 3 its wrath kept, 4 its end; -1: none going on). */
    public static int phaseForTests(ServerPlayer player) {
        Going going = GOING.get(player.getUUID());
        return going == null ? -1 : going.phase;
    }

    /** For tests: that player's wrath now, or -1 (no TERMINATE going on). */
    public static float wrathForTests(ServerPlayer player) {
        Going going = GOING.get(player.getUUID());
        return going == null || going.what != FollowUp.TERMINATE ? -1 : going.wrath;
    }

    /** For tests: that player's wrath as if it were that much (false: no TERMINATE going on). */
    public static boolean wrathForTests(ServerPlayer player, float wrath) {
        Going going = GOING.get(player.getUUID());
        if (going == null || going.what != FollowUp.TERMINATE) {
            return false;
        }
        // (As if it had taken that much more: its own client's count of it follows.)
        going.hurt += wrath - going.wrath;
        going.wrath = wrath;
        wrathSaid(player, going);
        return true;
    }

    /** For tests: that player's wrath, kept, as good as out of time (false: none kept). */
    public static boolean expireForTests(ServerPlayer player) {
        Going going = GOING.get(player.getUUID());
        if (going == null || going.phase != PRIMED) {
            return false;
        }
        going.until = player.server.getTickCount() + 2;
        return true;
    }

    /** For tests: how many that player's last LACERATION cut (-1: its cut has not fallen yet), or null. */
    @Nullable
    public static int[] lastCutForTests(ServerPlayer player) {
        int[] last = LAST_CUT.get(player.getUUID());
        return last == null ? null : last.clone();
    }

    /** For tests: that player's last TERMINATE: {its wrath, all it was to deal, how many of its blows fell, how it ended}, or null. */
    @Nullable
    public static float[] lastEndForTests(ServerPlayer player) {
        float[] last = LAST_END.get(player.getUUID());
        return last == null ? null : last.clone();
    }

    /** For tests: one of them begun whatever its ENERGY bar says (if it has its follow-ups). */
    public static boolean beginForTests(ServerPlayer player, FollowUp what) {
        if (!FollowUps.unlocked(player) || going(player) || what != FollowUp.LACERATION && what != FollowUp.TERMINATE) {
            return false;
        }
        begin(player, what);
        return true;
    }

    /** For tests: that player's TERMINATE's charge over now (as its use key would have it). */
    public static void releaseForTests(ServerPlayer player) {
        step(player, AngryStepPayload.RELEASE, 0, 0);
    }
}
