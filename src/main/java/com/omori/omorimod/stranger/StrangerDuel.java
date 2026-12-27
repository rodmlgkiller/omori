package com.omori.omorimod.stranger;

import com.omori.omorimod.abyss.TheAbyss;
import com.omori.omorimod.battle.OmoriBattle;
import com.omori.omorimod.effect.ModParticles;
import com.omori.omorimod.followup.SadFollowUps;
import com.omori.omorimod.headspace.StrangerPlayer;
import com.omori.omorimod.battle.OmoriBattle;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.StrangerDuelPayload;
import com.omori.omorimod.skill.OmoriDamageTypes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * What STRANGER does against the knife (the user, 2026-12-27), when it is not after anyone on its own
 * (StrangerBrain):
 * <ul>
 * <li>Its attack with the GARDEN SHEARS is seen coming (BASIL's attack over its target, and STRANGER's own body): its hit
 * lands as that bursts. An OMORI that right clicks before then turns it aside ({@link #playerParry}): no harm, and
 * STRANGER thrown off it.</li>
 * <li>A hit of a tool or a weapon on it (OMORI's always: its knife) it turns aside with its shears
 * {@link #PARRY_CHANCE} of the time, pushing its attacker off a little ({@link #turnedAside}).</li>
 * <li>Its JUICE spent on its skills, the last its cacti: its knees give way, it stays down tired for 7 seconds, takes its
 * HERBAL REMEDY, and gets up ({@link #exhaust}).</li>
 * <li>Down, a blow of an OMORI's knife starts a clash of knife and shears: its player presses A, S, D in order against
 * STRANGER's pushing ({@link #key}). Won, OMORI shoves it and slashes it across, throwing it far back; lost, STRANGER
 * stabs OMORI and kicks it away; either way it takes its HERBAL REMEDY and gets up.</li>
 * </ul>
 * The client's side of all of it: client/StrangerDuelClient.
 */
public final class StrangerDuel {

    /** How often it turns a hit of a tool or a weapon aside. */
    public static final float PARRY_CHANCE = 0.75F;
    /** Ticks: from its attack's start to its hit (BASIL's attack bursting); after it, before it moves on. */
    public static final int STRIKE = 16, RECOVERS = 8;
    /**
     * The user (2026-12-27): "que cada parry a un ataque basico de basil le gaste 5 de juice y los parrys se hagan
     * progresivamente mas dificiles y rapidos cuantos mas aciertos de parry hayan habido en la pelea". JUICE each parry
     * takes of it, OMORI's of its attack or its own of OMORI's hit (the user too: "que stranger cada vez que parrea a
     * omori pierda 5 de juice"); the fastest its attack comes; the narrowest the moment a right click turns it aside
     * (ticks before its hit); ticks its hit waits past that, for a click sent in time to get to it.
     */
    public static final int PARRY_JUICE = 5, FASTEST = 8, NARROWEST = 4, LATE = 2;

    /** Its attack's ticks from its start to its hit, after {@code parried} of OMORI's parries: half a tick less each. */
    public static int windUp(int parried) {
        return Math.max(FASTEST, STRIKE - (parried + 1) / 2);
    }

    /** The last ticks of it in which a right click turns it aside: all of it at first, one less each parry. */
    public static int window(int parried) {
        return Math.max(NARROWEST, Math.min(STRIKE - parried, windUp(parried)));
    }
    /** Ticks it reels, its attack turned aside. */
    public static final int REELS = 14;
    /** JUICE each of its skills takes. */
    public static final int COST = 50;
    /** Ticks: the cacti's gesture before its knees give way; going down; down, tired; getting up again. */
    public static final int GIVES = 8, FALLS = 12, TIRED = 140, RISES = 16;
    /** Ticks of its HERBAL REMEDY; when its JUICE is back (its hearts). */
    public static final int HERBAL = 40, RESTORES = 22;
    /** The clash: blocks between the two; what a right key adds to OMORI's share and a wrong one takes; STRANGER's push a second, and how much more each second; ticks before it pushes. */
    public static final double APART = 1.45;
    public static final float RIGHT = 0.045F, WRONG = 0.05F, PUSHES = 0.10F, MORE = 0.008F;
    public static final int READY = 20;
    /** Winning: when the slash lands, its throw back, when the HERBAL REMEDY begins, when the player is its own again, when it is over (ticks). */
    public static final int SLASH_AT = 14, THROWN = 16, WIN_REMEDY = 30, WIN_RELEASE = 36, WIN_OVER = 76;
    /** Losing: when the stab lands, the kick, the remedy, the player's own again, over (ticks). */
    public static final int STAB_AT = 8, KICK_AT = 18, LOSE_REMEDY = 24, LOSE_RELEASE = 36, LOSE_OVER = 66;
    /** Damage of OMORI's slash (at least, and as much more at most); of the stab, of its target's most HEART. */
    public static final int SLASH_LEAST = 50, SLASH_MORE = 25;
    public static final float STAB_SHARE = 0.4F;
    /** Blocks: the slash's throw, the kick's. */
    private static final double THROW = 3.2, KICK = 3.5;

    public enum Act { NONE, STRIKE, REEL, GIVE, FALL, TIRED, HERBAL, RISE, CLASH, WIN, LOSE }

    /** For tests: how often it turns a hit aside instead ({@link #PARRY_CHANCE}); negative: as it does. */
    public static float chanceForTests = -1;

    private Act act = Act.NONE;
    private int t;
    @Nullable
    private UUID other;
    private float score;
    private int key, mark, presses;
    private Vec3 anchor = Vec3.ZERO, axis = new Vec3(0, 0, 1), selfFrom = Vec3.ZERO, otherFrom = Vec3.ZERO;
    private boolean healed;
    /** For tests: hits of its targets it turned aside; of its own its targets turned aside; what its last slash took. */
    private int parries, turns;
    /** OMORI's parries of its attack in this fight; the ticks of the attack it is at. */
    private int parried, windUp = STRIKE;
    private float slashed, stabbed;

    public Act act() {
        return act;
    }

    public boolean busy() {
        return act != Act.NONE;
    }

    /** Whom it is at it with, or null. */
    @Nullable
    public UUID other() {
        return other;
    }

    /** OMORI's share of the clash's bar (0 to 1). */
    public float score() {
        return score;
    }

    /** The key the clash asks now (0: A, 1: S, 2: D). */
    public int nextKey() {
        return key;
    }

    public int parries() {
        return parries;
    }

    public int turns() {
        return turns;
    }

    public float slashed() {
        return slashed;
    }

    public float stabbed() {
        return stabbed;
    }

    public int ticks() {
        return t;
    }

    /** OMORI's parries of its attack in this fight (each one the next comes harder). */
    public int parried() {
        return parried;
    }

    /** For tests: the ticks of the attack it is at, from its start to its hit. */
    public int windUpForTests() {
        return windUp;
    }

    /** For tests: as after {@code n} of OMORI's parries. */
    public void parriedForTests(int n) {
        parried = n;
    }

    /** A new fight: its attack as slow and as easy to turn aside as at first. */
    void newFight() {
        parried = 0;
    }

    // ---------------------------------------------------------------- its attack

    /** Its attack with the shears at {@code target} begins, if it is free for it. */
    boolean strike(StrangerPlayer self, ServerPlayer target) {
        if (busy()) {
            return false;
        }
        begin(Act.STRIKE, target);
        windUp = windUp(parried);
        // (The client starts BASIL's attack over whom it strikes as this gets to it, as fast as its own.)
        send(self, StrangerDuelPayload.STRIKE, target, window(parried), windUp);
        sound(self, SoundEvents.SHEEP_SHEAR, 0.7F, 1.4F * STRIKE / windUp);
        return true;
    }

    private void hit(StrangerPlayer self, @Nullable ServerPlayer target) {
        if (target == null || !target.isAlive() || target.level() != self.level() || Math.abs(target.getY() - self.getY()) > 2
                || target.position().subtract(self.position()).horizontalDistance() > StrangerBrain.REACH + 0.6) {
            return;
        }
        // (What it takes: StrangerFight#onCut.)
        target.hurt(self.damageSources().playerAttack(self), 1);
    }

    /** {@code player} right clicked: its attack turned aside, if it was coming at it. */
    void playerParry(StrangerPlayer self, ServerPlayer player) {
        if (act != Act.STRIKE || t >= windUp + LATE || !player.getUUID().equals(other) || !JuiceUtil.isOmori(player)) {
            return;
        }
        turns++;
        parried++;
        parryCost(self);
        OmoriBattle.goesOn(player);
        send(self, StrangerDuelPayload.TURNED, player, 0, 0);
        clang(self, contact(self, player), 16);
        act = Act.REEL;
        t = 0;
    }

    // ---------------------------------------------------------------- hits on it

    /** A hit on it: whether it is turned aside (a parry, the clash's start, or nothing reaching it as it clashes). */
    boolean turnedAside(StrangerPlayer self, DamageSource source) {
        if (act == Act.CLASH || act == Act.WIN || act == Act.LOSE) {
            return !source.is(OmoriDamageTypes.DUEL);
        }
        if (!(source.getDirectEntity() instanceof ServerPlayer player) || player == self || !source.is(DamageTypes.PLAYER_ATTACK)
                || self.invulnerableTime > 10) {
            return false;
        }
        boolean omori = JuiceUtil.isOmori(player);
        // (On the floor: from its knees going until its JUICE is back.)
        if (omori && (act == Act.FALL || act == Act.TIRED || act == Act.HERBAL && !healed)) {
            clash(self, player);
            return true;
        }
        if ((act == Act.NONE || act == Act.STRIKE || act == Act.GIVE) && (omori || SadFollowUps.armed(player))
                && self.getRandom().nextFloat() < (chanceForTests >= 0 ? chanceForTests : PARRY_CHANCE)) {
            parry(self, player);
            return true;
        }
        return false;
    }

    private void parry(StrangerPlayer self, ServerPlayer player) {
        parries++;
        parryCost(self);
        send(self, StrangerDuelPayload.PARRIED, player, 0, 0);
        clang(self, contact(self, player), 14);
        // (Pushed off a little.)
        Vec3 away = player.position().subtract(self.position()).multiply(1, 0, 1);
        away = away.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, self.getYRot()) : away.normalize();
        player.knockback(0.35, -away.x, -away.z);
        player.hurtMarked = true;
    }

    /** A parry, either way, takes of its JUICE. */
    private static void parryCost(StrangerPlayer self) {
        Juice juice = JuiceUtil.get(self);
        JuiceUtil.setAndSync(self, juice.withCurrent(Math.max(0, juice.current() - PARRY_JUICE)));
    }

    /** Where their blades meet. */
    private static Vec3 contact(StrangerPlayer self, ServerPlayer player) {
        Vec3 to = player.position().subtract(self.position()).multiply(1, 0, 1);
        to = to.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, self.getYRot()) : to.normalize().scale(Math.min(0.6, to.length() / 2));
        return self.position().add(to).add(0, 1.15, 0);
    }

    private static void clang(StrangerPlayer self, Vec3 at, int sparks) {
        ServerLevel level = self.serverLevel();
        sound(self, "sad.parry", 1, 1.15F + self.getRandom().nextFloat() * 0.2F);
        sound(self, SoundEvents.ANVIL_PLACE, 0.35F, 1.8F + self.getRandom().nextFloat() * 0.15F);
        level.sendParticles(ModParticles.SPARK.get(), at.x, at.y, at.z, sparks, 0.06, 0.06, 0.06, 0.3);
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, Math.max(2, sparks / 4), 0.1, 0.1, 0.1, 0.3);
    }

    // ---------------------------------------------------------------- its juice spent

    /** Its last skill used: its knees give way after its gesture. */
    void exhaust() {
        if (!busy()) {
            begin(Act.GIVE, null);
        }
    }

    // ---------------------------------------------------------------- the clash

    private void clash(StrangerPlayer self, ServerPlayer player) {
        StrangerArena arena = StrangerFight.arena();
        begin(Act.CLASH, player);
        score = 0.5F;
        key = mark = presses = 0;
        StrangerFight.cacti().sink();
        StrangerFight.clearSkills(self.serverLevel());
        Vec3 to = player.position().subtract(self.position()).multiply(1, 0, 1);
        axis = to.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, self.getYRot()) : to.normalize();
        double floor = arena.ground(self.getX(), self.getZ(), self.getY());
        anchor = room(new Vec3(self.getX(), Double.isNaN(floor) ? self.getY() : floor, self.getZ()), arena);
        send(self, StrangerDuelPayload.CLASH, player, score, 0);
        place(self, player, arena);
        clang(self, contact(self, player), 18);
    }

    /** Its spot for the clash: shifted along it so there is room behind both (on the boards, the ground) for what follows. */
    private Vec3 room(Vec3 at, StrangerArena arena) {
        double behind = reach(at, axis.scale(-1), arena), ahead = reach(at, axis, arena);
        double shift = 0;
        if (behind < 1.6) {
            shift = 1.6 - behind;
        } else if (ahead < APART + 2.0) {
            shift = -Math.min(behind - 1.6, APART + 2.0 - ahead);
        }
        return arena.toward(at, at.add(axis.scale(shift)));
    }

    /** How far from {@code at} that way there is room (to the boards' edge, or a wall or drop). */
    private static double reach(Vec3 at, Vec3 way, StrangerArena arena) {
        Vec3 end = arena.toward(at, at.add(way.scale(8)));
        return Math.max(0, (end.x - at.x) * way.x + (end.z - at.z) * way.z);
    }

    /** The two of them in the clash: the pair pushed toward whom it is going against. */
    private void place(StrangerPlayer self, ServerPlayer player, StrangerArena arena) {
        Vec3 middle = anchor.add(axis.scale(APART / 2 - (score - 0.5) * 0.9));
        stand(self, arena.toward(anchor, middle.subtract(axis.scale(APART / 2))), player.position());
        put(player, arena.toward(anchor, middle.add(axis.scale(APART / 2))));
    }

    /** One of the clash's keys ({@code k}: 0 A, 1 S, 2 D), by its player. */
    void key(ServerPlayer player, int k) {
        if (act != Act.CLASH || !player.getUUID().equals(other) || t < 5 || k < 0 || k > 2) {
            return;
        }
        presses++;
        if (k == key) {
            score = Math.min(1, score + RIGHT);
            key = (key + 1) % 3;
            mark = 1;
        } else {
            score = Math.max(0, score - WRONG);
            mark = -1;
        }
        state(player);
    }

    private void state(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new StrangerDuelPayload(StrangerDuelPayload.CLASH_STATE, player.getId(), player.getId(), score,
                key | (mark + 1) << 2 | (presses & 0xFFFF) << 4, player.getX(), player.getY(), player.getZ()));
    }

    // ---------------------------------------------------------------- each tick

    void tick(StrangerPlayer self) {
        if (!busy()) {
            return;
        }
        t++;
        ServerPlayer player = other == null ? null : self.serverLevel().getServer().getPlayerList().getPlayer(other);
        self.zza = self.xxa = 0;
        self.setSprinting(false);
        if ((act == Act.CLASH || act == Act.WIN || act == Act.LOSE) && (player == null || !player.isAlive() || player.level() != self.level())) {
            stop(self);
            return;
        }
        switch (act) {
            case STRIKE -> {
                if (player != null && t < windUp) {
                    face(self, player.position());
                }
                if (t == windUp + LATE) {
                    hit(self, player);
                }
                if (t >= windUp + LATE + Math.max(4, Math.round(RECOVERS * windUp / (float) STRIKE))) {
                    done();
                }
            }
            case REEL -> {
                if (t >= REELS) {
                    done();
                }
            }
            case GIVE -> {
                if (t >= GIVES) {
                    next(Act.FALL);
                    send(self, StrangerDuelPayload.FALL, null, 0, 0);
                }
            }
            case FALL -> {
                if (t >= FALLS) {
                    next(Act.TIRED);
                    send(self, StrangerDuelPayload.TIRED, null, 0, TIRED);
                    sound(self, "blackspace.se.se_bs_scare1", 0.25F, 0.6F);
                }
            }
            case TIRED -> {
                if (t % 24 == 8) {
                    sound(self, SoundEvents.PLAYER_BREATH, 0.9F, 0.55F + self.getRandom().nextFloat() * 0.05F);
                }
                if (t >= TIRED) {
                    next(Act.HERBAL);
                    healed = false;
                    remedy(self, StrangerDuelPayload.KNEELING);
                }
            }
            case HERBAL -> {
                remedies(self, t);
                if (t >= HERBAL) {
                    next(Act.RISE);
                    send(self, StrangerDuelPayload.RISE, null, 0, 0);
                }
            }
            case RISE -> {
                if (t >= RISES) {
                    done();
                }
            }
            case CLASH -> clashTick(self, player);
            case WIN -> winTick(self, player);
            case LOSE -> loseTick(self, player);
            default -> {
            }
        }
    }

    private void clashTick(StrangerPlayer self, ServerPlayer player) {
        // (The whole bar taken by the keys since the tick before: won, whatever it pushes after.)
        if (score >= 1) {
            win(self, player);
            return;
        }
        if (t > READY) {
            score = Math.max(0, score - (PUSHES + MORE * (t - READY) / 20F) / 20F);
        }
        place(self, player, StrangerFight.arena());
        if (t % 3 == 0) {
            Vec3 at = contact(self, player);
            self.serverLevel().sendParticles(ModParticles.SPARK.get(), at.x, at.y, at.z, 3, 0.04, 0.04, 0.04, 0.22);
        }
        if (t % 7 == 2) {
            sound(self, "sad.parry", 0.35F, 1.6F + self.getRandom().nextFloat() * 0.35F);
        }
        if (score <= 0) {
            lose(self, player);
        } else {
            state(player);
        }
    }

    private void win(StrangerPlayer self, ServerPlayer player) {
        next(Act.WIN);
        selfFrom = self.position();
        otherFrom = player.position();
        healed = false;
        send(self, StrangerDuelPayload.WIN, player, 1, 0);
        clang(self, contact(self, player), 20);
        sound(self, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1, 0.9F);
    }

    private void winTick(StrangerPlayer self, ServerPlayer player) {
        StrangerArena arena = StrangerFight.arena();
        // (Shoved off; slashed across; thrown far back.)
        Vec3 shoved = arena.toward(selfFrom, selfFrom.subtract(axis.scale(0.6))),
                near = arena.toward(otherFrom, otherFrom.subtract(axis.scale(0.4)));
        Vec3 at = selfFrom.lerp(shoved, ease(t / 6F));
        if (t > SLASH_AT) {
            at = shoved.lerp(arena.toward(shoved, shoved.subtract(axis.scale(THROW))), out((t - SLASH_AT) / (float) THROWN));
        }
        Vec3 mine = otherFrom.lerp(near, ease(t / 6F));
        if (t > SLASH_AT - 2) {
            mine = near.lerp(arena.toward(near, near.subtract(axis.scale(0.55))), ease((t - SLASH_AT + 2) / 6F));
        }
        stand(self, at, mine);
        if (t <= WIN_RELEASE) {
            put(player, mine);
            place(player);
        }
        if (t == SLASH_AT) {
            slashed = SLASH_LEAST + self.getRandom().nextInt(SLASH_MORE + 1);
            self.invulnerableTime = 0;
            sound(self, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 1.2F);
            sound(self, "battle.knife_hit", 1, 1);
            sound(self, "sad.cut", 0.9F, 1);
            self.hurt(OmoriDamageTypes.duel(player), slashed);
            if (act != Act.WIN) {
                // (Its last HEART gone by it: beaten, all of this over.)
                return;
            }
        }
        if (t == WIN_REMEDY) {
            remedy(self, StrangerDuelPayload.RISING);
        }
        if (t > WIN_REMEDY) {
            remedies(self, t - WIN_REMEDY);
        }
        if (t == WIN_RELEASE) {
            release(player, self);
        }
        if (t >= WIN_OVER) {
            done();
        }
    }

    private void lose(StrangerPlayer self, ServerPlayer player) {
        next(Act.LOSE);
        selfFrom = self.position();
        otherFrom = player.position();
        healed = false;
        send(self, StrangerDuelPayload.LOSE, player, 0, 0);
        sound(self, SoundEvents.PLAYER_ATTACK_STRONG, 1, 0.8F);
    }

    private void loseTick(StrangerPlayer self, ServerPlayer player) {
        StrangerArena arena = StrangerFight.arena();
        // (A step into its stab; the kick, its own feet giving a little; its target sent flying back.)
        Vec3 in = arena.toward(selfFrom, selfFrom.add(axis.scale(0.25)));
        Vec3 at = selfFrom.lerp(in, ease(t / (float) STAB_AT));
        if (t > KICK_AT) {
            at = in.lerp(arena.toward(in, in.subtract(axis.scale(0.35))), out((t - KICK_AT) / 8F));
        }
        Vec3 mine = t <= KICK_AT ? otherFrom
                : otherFrom.lerp(arena.toward(otherFrom, otherFrom.add(axis.scale(KICK))), out((t - KICK_AT) / (float) THROWN));
        stand(self, at, mine);
        if (t <= LOSE_RELEASE) {
            put(player, mine);
            place(player);
        }
        if (t == STAB_AT) {
            stabbed = player.getMaxHealth() * STAB_SHARE;
            player.invulnerableTime = 0;
            sound(self, "battle.knife_hit", 1, 0.9F);
            sound(self, "sad.cut", 0.9F, 0.8F);
            player.hurt(OmoriDamageTypes.duel(self), stabbed);
            // (Its blood, out of where the blades go in: seen.)
            Vec3 in2 = player.position().subtract(axis.scale(0.3));
            self.serverLevel().sendParticles(ModParticles.BLOOD.get(), in2.x, in2.y + 0.95, in2.z, 16, 0.08, 0.12, 0.08, 0.14);
            if (!player.isAlive()) {
                stop(self);
                return;
            }
        }
        if (t == KICK_AT) {
            sound(self, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.2F, 0.6F);
            sound(self, SoundEvents.PLAYER_ATTACK_CRIT, 1, 0.7F);
        }
        if (t == LOSE_REMEDY) {
            remedy(self, StrangerDuelPayload.STANDING);
        }
        if (t > LOSE_REMEDY) {
            remedies(self, t - LOSE_REMEDY);
        }
        if (t == LOSE_RELEASE) {
            release(player, self);
        }
        if (t >= LOSE_OVER) {
            done();
        }
    }

    // ---------------------------------------------------------------- its remedy

    private void remedy(StrangerPlayer self, int way) {
        send(self, StrangerDuelPayload.HERBAL, null, 0, way);
        sound(self, "mari.cook", 0.9F, 1);
    }

    private void remedies(StrangerPlayer self, int since) {
        if (since == 7 || since == 9 || since == 12 || since == 15) {
            sound(self, "mari.munch", 0.9F, 1);
        }
        if (since == RESTORES) {
            healed = true;
            sound(self, "mari.heart_heal", 1, 0.8F);
            JuiceUtil.setAndSync(self, JuiceUtil.get(self).withCurrent(StrangerConfig.juice()));
        }
    }

    // ---------------------------------------------------------------- over and out

    private void begin(Act what, @Nullable ServerPlayer with) {
        act = what;
        t = 0;
        other = with == null ? null : with.getUUID();
    }

    private void next(Act what) {
        act = what;
        t = 0;
    }

    private void done() {
        act = Act.NONE;
        t = 0;
        other = null;
    }

    /** Whatever goes on is over (the fight won, begun again, its player gone). */
    void stop(StrangerPlayer self) {
        if (busy()) {
            send(self, StrangerDuelPayload.STOP, null, 0, 0);
        }
        clear();
    }

    void clear() {
        done();
        score = 0;
        healed = false;
    }

    private void release(ServerPlayer player, StrangerPlayer self) {
        Vec3 to = self.position().subtract(player.position());
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
        player.connection.teleport(player.getX(), player.getY(), player.getZ(), yaw, 0);
        PacketDistributor.sendToPlayer(player, new StrangerDuelPayload(StrangerDuelPayload.RELEASE, self.getId(), player.getId(), 0, 0,
                player.getX(), player.getY(), player.getZ()));
    }

    private void place(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new StrangerDuelPayload(StrangerDuelPayload.PLACE, player.getId(), player.getId(), 0, 0,
                player.getX(), player.getY(), player.getZ()));
    }

    private static void put(ServerPlayer player, Vec3 at) {
        player.setDeltaMovement(Vec3.ZERO);
        player.setPos(at.x, at.y, at.z);
    }

    private static void stand(StrangerPlayer self, Vec3 at, Vec3 looks) {
        self.setDeltaMovement(Vec3.ZERO);
        self.setPos(at.x, at.y, at.z);
        face(self, looks);
    }

    private static void face(StrangerPlayer self, Vec3 at) {
        Vec3 to = at.subtract(self.position());
        if (to.horizontalDistanceSqr() < 1e-4) {
            return;
        }
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
        self.setYRot(yaw);
        self.setYHeadRot(yaw);
        self.yBodyRot = yaw;
        self.setXRot(0);
    }

    private static void send(Entity self, int kind, @Nullable ServerPlayer with, float value, int next) {
        PacketDistributor.sendToPlayersTrackingEntity(self, new StrangerDuelPayload(kind, self.getId(), with == null ? -1 : with.getId(), value, next,
                self.getX(), self.getY(), self.getZ()));
    }

    private static void sound(Entity at, SoundEvent sound, float volume, float pitch) {
        at.level().playSound(null, at.getX(), at.getY() + 1, at.getZ(), sound, SoundSource.HOSTILE, volume, pitch);
    }

    private static void sound(Entity at, String name, float volume, float pitch) {
        sound(at, TheAbyss.sound(name), volume, pitch);
    }

    private static float ease(float x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    /** Fast at first, coming to rest. */
    private static float out(float x) {
        x = Mth.clamp(x, 0, 1);
        return 1 - (1 - x) * (1 - x);
    }
}
