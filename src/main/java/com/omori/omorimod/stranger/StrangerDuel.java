package com.omori.omorimod.stranger;

import com.omori.omorimod.abyss.TheAbyss;
import com.omori.omorimod.battle.OmoriBattle;
import com.omori.omorimod.effect.ModParticles;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.FoeStat;
import com.omori.omorimod.foe.book.StrangerSheets;
import com.omori.omorimod.followup.SadFollowUps;
import com.omori.omorimod.headspace.StrangerPlayer;
import com.omori.omorimod.popup.Popup;
import com.omori.omorimod.popup.Popups;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.StrangerDuelPayload;
import com.omori.omorimod.skill.OmoriDamageTypes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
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
 * <li>In its second phase (the user, 2026-12-30), no cacti: down on its hands and knees, trembling, neither parrying nor
 * to be clashed with, BASIL's SOMETHING's tendrils over it (a quarter of each hit gets to it) and screaming, LITTLE ONES
 * and common SOMETHINGS dug up about ({@link StrangerCall}); its LITTLE ONES all gone (or 20 s without reaching it),
 * it gets up, first taking its HERBAL REMEDY, slower, if they did not give it back {@link #DRAINED_UP_TO} of its
 * JUICE.</li>
 * <li>Down, a blow of an OMORI's knife starts a clash of knife and shears: its player presses A, S, D in order against
 * STRANGER's pushing ({@link #key}). Won, OMORI shoves it and slashes it across, throwing it far back; lost, STRANGER
 * stabs OMORI and kicks it away; either way it takes its HERBAL REMEDY and gets up.</li>
 * <li>Low in HEART (the user, 2026-12-28): its remedy, left alone or after a clash it wins, gives it its HEART
 * up to 550 too, if it has less. And a clash it loses does not end in the slash: it throws itself at OMORI again, harder, then
 * once more, on top of it, the shears raised to the sky, OMORI on its back seeing it from its own eyes. That third
 * one cannot be won; held 7 seconds, OMORI turns FURIOUS, the screen goes black and only OMORI's STAB is seen,
 * into where STRANGER's right eye was: 143 critical. STRANGER lies with that side of its head broken open, bleeding
 * black from then on, speaks, and BASIL's SOMETHING comes out wrapped round it. Lost, the shears come down on OMORI.</li>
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

    /**
     * Its second phase (the user, 2026-12-29: "en la fase 2 stranger parreara un 20% menos de los golpes basicos", "cuando
     * haga parry stranger a un ataque de omori le gastara 15 de juice hara una animacion bloqueando temblando y con los 2
     * brazos y se empuje hacia atras"): as often it turns a hit aside, braced; its JUICE then; the ticks of its brace, of
     * them those it is pushed back over, and how far (blocks).
     */
    public static final float PARRY_CHANCE_DRY = PARRY_CHANCE - 0.2F;
    public static final int PARRY_JUICE_DRY = 15, BRACE = 13, BRACE_SLIDES = 8;
    public static final double BRACE_PUSH = 1.2;
    /**
     * ...and its own attack (the user: "temblando y mas cansado pero a mas velocidad", then "muy ligeramente mas rapidos
     * que en la primera fase no tan rapidos"): its wind-up this share of the first phase's, no shorter than this.
     */
    public static final float FASTER_DRY = 0.9F;
    public static final int FASTEST_DRY = 7;
    /**
     * ...one time in four with a second blow to turn aside (the user: "vendra acompañada de un segundo parry a un ataque que
     * hara el something de basil con un tentaculo con un 25% de provabilidad"): its tendril rears up half a second
     * (LASH_GAP) after the shears' blow is done with, landed or turned aside (the user: "un intervalo de 0.5 segundos entre
     * el ataque basico de stranger y el followup de something"), and lashes down, its wind-up and its right click's moment
     * those of that swing of the shears (the user: "el timing de parry a something que sea el mismo que stranger"); it
     * draws back after; it reaches this far, and flings off about this far one it strikes.
     */
    public static final float LASH_CHANCE = 0.25F;
    public static final int LASH_GAP = 10, LASH_ENDS = 9;
    public static final double LASH_REACH = 5.5, LASH_PUSH = 3.8;
    /** Blocks a tick it steps back in as it swings again at once after a block, to within this of whom it swings at. */
    private static final double LUNGE_STEP = 0.16, LUNGE_TO = 2.2;
    /**
     * Ticks it takes to get up off the boards to stand worn out, as it says its second line after the STAB; that line is
     * not passed until it is nearly up.
     */
    public static final int RISES_WEARY = 30, SECOND_LINE_LEAST = 26;

    /** Its attack's ticks from its start to its hit, after {@code parried} of OMORI's parries: half a tick less each. */
    public static int windUp(int parried) {
        return Math.max(FASTEST, STRIKE - (parried + 1) / 2);
    }

    /** Its wind-up after {@code parried} of its attacks turned aside, faster in its second phase. */
    public static int windUp(int parried, boolean dry) {
        return dry ? Math.max(FASTEST_DRY, Math.round(windUp(parried) * FASTER_DRY)) : windUp(parried);
    }

    /** The last ticks of it in which a right click turns it aside: all of it at first, one less each parry. */
    public static int window(int parried) {
        return Math.max(NARROWEST, Math.min(STRIKE - parried, windUp(parried)));
    }

    /** ...in its second phase no more than its faster wind-up. */
    public static int window(int parried, boolean dry) {
        return dry ? Math.min(window(parried), windUp(parried, true)) : window(parried);
    }

    /**
     * JUICE each of its skills takes: its remedy comes as its JUICE is spent, so the longer that is set to be waited for, the
     * less they take (but two of them, at least, before it is; of what it gets back in its second phase too).
     */
    static int cost() {
        int takes = Math.round(COST * rules().wait(10000) / (float) rules().wait(StrangerSheets.REMEDY, 10000));
        int has = StrangerFight.dry() ? Math.min(DRAINED_UP_TO, StrangerConfig.juice()) : StrangerConfig.juice();
        return takes == COST ? COST : Mth.clamp(takes, 1, Math.max(1, has / 2));
    }

    /** Ticks it reels, its attack turned aside. */
    public static final int REELS = 14;
    /** JUICE each of its skills takes, as it comes ({@link #cost}). */
    public static final int COST = 50;
    /** Ticks: the cacti's gesture before its knees give way; going down; down, tired; getting up again. */
    public static final int GIVES = 8, FALLS = 12, TIRED = 140, RISES = 16;
    /** Ticks of its HERBAL REMEDY; when its JUICE is back (its hearts). */
    public static final int HERBAL = 40, RESTORES = 22;
    /**
     * Its second phase's JUICE spent (the user, 2026-12-30): ticks from its fall to its SOMETHING's scream and call;
     * between its screams; at least down on its hands and knees (its LITTLE ONES say how long, StrangerCall); what of
     * each hit gets to it then ("un 75% menos de daño").
     */
    public static final int DRAIN_CALLS = 10, DRAIN_SCREAMS = 70, DRAIN_LEAST = 60;
    public static final float SHELTERED = 0.25F;
    /** ...and its remedy then: how fast ("un 25% mas lento", its sounds as much lower), and the JUICE it gives up to. */
    public static final float SLOW_PACE = 0.8F;
    public static final int DRAINED_UP_TO = 250;
    /** The clash: blocks between the two. */
    public static final double APART = 1.45;
    /**
     * The user (2026-12-28): the clashes much harder. By round (0: the one clash alone; 1 to 3: the three when low in
     * HEART): what a right key adds to OMORI's share, STRANGER's push a second as it begins and how much more
     * each second after, ticks before it pushes. To take the first takes some 8 keys a second (it was 4), the second
     * some 9; the third, holding it 7 seconds, some 8.
     */
    public static final float[] RIGHTS = {0.032F, 0.032F, 0.031F, 0.028F}, PUSHES = {0.13F, 0.13F, 0.13F, 0.19F},
            GROWS = {0.024F, 0.024F, 0.027F, 0.024F};
    public static final int[] READY = {20, 20, 16, 0};
    /** What a key out of order takes. */
    public static final float WRONG = 0.07F;
    /** The third: OMORI's share at most (never won); ticks held for its end; when STRANGER says it hates. */
    public static final float PIN_MOST = 0.8F;
    public static final int PIN_HOLDS = 140, HATE_AT = 50;
    /**
     * Of its most HEART: under WEAK_SHARE (650 of 999; the user, 2026-12-30: "cuando stranger tenga menos de 650 de vida
     * en vez de 500") its clashes are the three that lead to its second phase, and its remedy fills it up to HEALS_SHARE
     * (550) if it has less.
     */
    public static final float WEAK_SHARE = 650F / 999F, HEALS_SHARE = 550F / 999F;
    /** To the second clash: thrown off (ticks 0-8), its leap begun, landing on OMORI's knife, the clash. */
    public static final int LEAP_FROM = 14, LEAP_LANDS = 22, LEAP_TWO = 30;
    /** How far apart they are in the second clash (blocks): its shears down on OMORI's knife at both their arms' length. */
    public static final float OVER = 1.45F;
    /** ...and how far OMORI is driven back as they land on it. */
    public static final float DRIVEN_BACK = 0.15F;
    /** To the third: its lunge begun, OMORI down, the shears raised, coming down, the clash. */
    public static final int TACKLE_FROM = 12, TACKLE_HITS = 20, TACKLE_RAISE = 30, TACKLE_STABS = 44, TACKLE = 48;
    /** The third lost: the plunge in, off OMORI, its remedy, OMORI its own again, over. */
    public static final int PLUNGE_AT = 6, OFF_AT = 20, PIN_REMEDY = 30, PIN_RELEASE = 46, PIN_OVER = 76;
    /**
     * Held 7 seconds: the screen black (FURIOUS shown until then), OMORI's STAB begun on it, its impact (the damage),
     * the black gone, its first line, how long each waits for a press, how long the SOMETHING takes to wrap it.
     */
    public static final int BLACK_AT = 16, STAB_FROM = 24, STRIKE_AT = 37, CLEAR_AT = 66, LINE_ONE = 84, LINE_WAIT = 100, WRAPS = 70;
    /** The damage of that STAB (the user's). */
    public static final int FINAL_DAMAGE = 143;
    /**
     * Winning: when the slash lands, over how long it throws it back (SLIDE), when the HERBAL REMEDY begins, when the player
     * is its own again (from then on nothing keeps a hit off STRANGER, nor does it parry), when it is over (ticks).
     * THROWN: the kick's, when losing.
     */
    public static final int SLASH_AT = 14, THROWN = 16, SLIDE = 22, WIN_REMEDY = 38, WIN_RELEASE = 24, WIN_OVER = WIN_REMEDY + HERBAL;
    /** Losing: when the stab lands, the kick, the remedy, the player's own again, over (ticks). */
    public static final int STAB_AT = 8, KICK_AT = 18, LOSE_REMEDY = 24, LOSE_RELEASE = 36, LOSE_OVER = 66;
    /** Damage of OMORI's slash (at least, and as much more at most); of the stab, of its target's most HEART. */
    public static final int SLASH_LEAST = 50, SLASH_MORE = 25;
    public static final float STAB_SHARE = 0.4F;
    /**
     * Blocks: the slash's throw (the user, 2026-12-29: "que stranger sea empujado mucho mas"; it was 3.2), the kick's; the
     * ticks of the clash over which the two drift to where there is room for that throw.
     */
    private static final double THROW = 10, KICK = 3.5;
    private static final int DRIFT = 24;

    public enum Act { NONE, STRIKE, REEL, BRACE, GIVE, FALL, TIRED, HERBAL, RISE, CLASH, WIN, LOSE, LEAP, STABDOWN, FINALE, DRAINED }

    /** For tests: how often it turns a hit aside instead ({@link #PARRY_CHANCE}); negative: as it does. */
    public static float chanceForTests = -1;
    /** For tests: how often its second phase's attack brings the tendril instead ({@link #LASH_CHANCE}); negative: as it does. */
    public static float lashForTests = -1;

    private Act act = Act.NONE;
    private int t;
    @Nullable
    private UUID other;
    private float score;
    private int key, mark, presses;
    private Vec3 anchor = Vec3.ZERO, anchorFrom = Vec3.ZERO, axis = new Vec3(0, 0, 1), selfFrom = Vec3.ZERO, otherFrom = Vec3.ZERO;
    private boolean healed;
    /** Whether its remedy is the slow one of its second phase's (no HEART, its JUICE up to DRAINED_UP_TO). */
    private boolean slow;
    /** Whether it takes it after this clash (omori-foes.toml: it may have none). */
    private boolean eats = true;
    /** For tests: hits of its targets it turned aside; of its own its targets turned aside; what its last slash took. */
    private int parries, turns;
    /**
     * OMORI's parries of its attack in this fight; the ticks of the attack it is at; those it would be as it comes, and the
     * moment to turn it aside then (omori-foes.toml: it may be seen coming for longer, or for less).
     */
    private int parried, windUp = STRIKE, windComes = STRIKE, windowComes = STRIKE;
    private float slashed, stabbed, finalTook;
    /** The clash's round; whether it began low in HEART; whether this remedy gives HEART back. */
    private int round;
    private boolean weakClash, heals;
    /** Its right eye broken open and BASIL's SOMETHING round it, for the rest of the fight. */
    private boolean broken, wrapped;
    /** The finale's line said (1, 2; 3: the SOMETHING coming), and when. */
    private int line, lineAt;
    /** What OMORI felt as the finale began, before it made it FURIOUS (null: no finale going on). */
    @Nullable
    private Emotion felt;
    /** The second clash's spots (OMORI on a knee, STRANGER over it) and the third's (OMORI's feet as it lies, STRANGER astride). */
    private Vec3 blockAt = Vec3.ZERO, bearAt = Vec3.ZERO, backTo = Vec3.ZERO, lie = Vec3.ZERO, astride = Vec3.ZERO;
    /** Its brace's way back; whom it swings at again after it (null: nobody). */
    private Vec3 braceAway = Vec3.ZERO;
    @Nullable
    private UUID again;
    /** Its swing begun again after a brace, not to be blocked off again; whether this swing brings the tendril after. */
    private boolean committed, lashes;
    /** Its tendril's wind-up, as it comes the same as the swing's that brought it. */
    private int lashWind = STRIKE;
    /** The tendril's lash (ticks into it; -1: none), and whom it is at. */
    private int lash = -1;
    @Nullable
    private UUID lashAt;
    /** Ticks till it rears up, after the blow that brings it (0: none coming). */
    private int lashWait;
    /** For tests: the tendrils sent, turned aside, and landed. */
    private int lashed, lashTurned, lashHit;

    public Act act() {
        return act;
    }

    public boolean busy() {
        return act != Act.NONE || lashing();
    }

    /** Whether its tendril is lashing now, or about to (LASH_GAP). */
    public boolean lashing() {
        return lash >= 0 || lashWait > 0;
    }

    /** For tests: its tendrils sent, turned aside and landed; whether this attack of its brings one after. */
    public int[] lashesForTests() {
        return new int[]{lashed, lashTurned, lashHit};
    }

    public boolean lashComingForTests() {
        return lashes;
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

    /** A new fight: its attack as slow and as easy to turn aside as at first, its head whole, nothing round it. */
    void newFight() {
        parried = 0;
        broken = wrapped = false;
        lashed = lashTurned = lashHit = 0;
    }

    public int round() {
        return round;
    }

    public boolean broken() {
        return broken;
    }

    public boolean wrapped() {
        return wrapped;
    }

    /** Whether it has said "I'm so tired" (the finale's second line): its second phase's from then on. */
    public boolean saidTired() {
        return wrapped || act == Act.FINALE && line >= 2;
    }

    /** For tests: its head broken open and BASIL's SOMETHING round it at once, no clashes. */
    void wrapForTests(StrangerPlayer self) {
        broken = wrapped = true;
        tellState(self);
    }


    /** The finale's line said now (0: none yet). */
    public int line() {
        return line;
    }

    /** For tests: what the finale's STAB took. */
    public float finalTook() {
        return finalTook;
    }

    /** Whether it is low in HEART. */
    static boolean weak(StrangerPlayer self) {
        return self.getHealth() < self.getMaxHealth() * WEAK_SHARE - 0.001F;
    }

    /** The HEART its remedy gives it back up to, then: so much over what it is never under before its second phase. */
    public static float healsTo(StrangerPlayer self) {
        float power = rules().power(StrangerSheets.REMEDY);
        float share = power == 1 ? HEALS_SHARE : Math.min(1, StrangerFight.FLOOR_SHARE + (HEALS_SHARE - StrangerFight.FLOOR_SHARE) * power);
        return Math.round(self.getMaxHealth() * share);
    }

    private static FoeRules rules() {
        return StrangerFight.rules();
    }

    /** Ticks down and tired at the least, however soon its remedy is set to come: the clashes begin there. */
    public static final int LEAST_TIRED = 40;

    /** So long down and tired before its remedy (no longer than it is seen to be: client/StrangerDuelClient). */
    private static int tired() {
        return Mth.clamp(rules().warning(StrangerSheets.REMEDY, TIRED), LEAST_TIRED, 1100);
    }

    /** A part of something seen coming for {@code comes} ticks, as it comes, and now for {@code set}. */
    private static int part(int ticks, int comes, int set) {
        return comes == set ? ticks : Math.max(1, Math.round(ticks * set / (float) comes));
    }

    // ---------------------------------------------------------------- its attack

    /** Its attack with the shears at {@code target} begins, if it is free for it. */
    boolean strike(StrangerPlayer self, ServerPlayer target) {
        if (busy()) {
            return false;
        }
        begin(Act.STRIKE, target);
        committed = false;
        windComes = windUp(parried, wrapped);
        windowComes = window(parried, wrapped);
        windUp = Math.max(1, rules().warning(StrangerSheets.SHEARS, windComes));
        lashes = wrapped && self.getRandom().nextFloat() < (lashForTests >= 0 ? lashForTests : lashChance()) && rules().may(StrangerSheets.TENDRIL);
        // (The client starts BASIL's attack over whom it strikes as this gets to it, as fast as its own.)
        coming(self, StrangerDuelPayload.STRIKE, target, part(windowComes, windComes, windUp), windUp, windComes);
        sound(self, SoundEvents.SHEEP_SHEAR, 0.7F, 1.4F * STRIKE / windUp);
        return true;
    }

    /** How often its second phase's attack brings its tendril: the longer that one is to wait, the less. */
    private static float lashChance() {
        return LASH_CHANCE * rules().wait(1000) / rules().wait(StrangerSheets.TENDRIL, 1000);
    }

    private void hit(StrangerPlayer self, @Nullable ServerPlayer target) {
        if (target == null || !target.isAlive() || target.level() != self.level() || Math.abs(target.getY() - self.getY()) > 2
                || target.position().subtract(self.position()).horizontalDistance() > StrangerBrain.REACH + 0.6) {
            return;
        }
        // (What it takes: StrangerFight#onCut.)
        target.hurt(self.damageSources().playerAttack(self), 1);
    }

    /** {@code player} right clicked: its attack turned aside (its shears' or its tendril's), if it was coming at it. */
    void playerParry(StrangerPlayer self, ServerPlayer player) {
        if (!JuiceUtil.isOmori(player)) {
            return;
        }
        if (act == Act.STRIKE && t < windUp + LATE && player.getUUID().equals(other)) {
            turns++;
            parried++;
            parryCost(self, PARRY_JUICE);
            OmoriBattle.goesOn(player);
            send(self, StrangerDuelPayload.TURNED, player, 0, 0);
            clang(self, contact(self, player), 16);
            act = Act.REEL;
            t = 0;
            if (lashes) {
                lashSoon(player);
            }
        } else if (lash >= 0 && lash < lashWind + LATE && player.getUUID().equals(lashAt)) {
            turns++;
            parried++;
            lashTurned++;
            parryCost(self, PARRY_JUICE);
            OmoriBattle.goesOn(player);
            send(self, StrangerDuelPayload.LASH_TURNED, player, 0, 0);
            // (Where the tendril meets its knife: just before it.)
            Vec3 toward = self.position().subtract(player.position()).multiply(1, 0, 1);
            clang(self, player.position().add(toward.lengthSqr() < 1e-4 ? Vec3.ZERO : toward.normalize().scale(0.7)).add(0, 1.15, 0), 16);
            sound(self, SoundEvents.SLIME_BLOCK_BREAK, 1, 0.6F);
            lash = -1;
        }
    }

    // ---------------------------------------------------------------- its tendril (its second phase)

    /** Its blow done with: BASIL's SOMETHING's tendril will rear up after it, at {@code target}. */
    private void lashSoon(ServerPlayer target) {
        lashes = false;
        lashWait = LASH_GAP;
        lashAt = target.getUUID();
    }

    /** BASIL's SOMETHING's tendril rears up, at {@code target}. */
    private void lash(StrangerPlayer self, ServerPlayer target) {
        lash = 0;
        lashed++;
        lashWind = Math.max(1, rules().warning(StrangerSheets.TENDRIL, windComes));
        coming(self, StrangerDuelPayload.LASH, target, part(windowComes, windComes, lashWind), lashWind, windComes);
        sound(self, "blackspace.se.se_bs_scare2", 0.35F, 1.5F);
        sound(self, SoundEvents.SLIME_BLOCK_PLACE, 0.9F, 0.5F);
    }

    /** It comes down: {@code target} still within its reach, hurt and flung off. */
    private void lashDown(StrangerPlayer self, @Nullable ServerPlayer target) {
        if (target == null || !target.isAlive() || target.level() != self.level() || Math.abs(target.getY() - self.getY()) > 2.5) {
            return;
        }
        Vec3 to = target.position().subtract(self.position()).multiply(1, 0, 1);
        if (to.length() > LASH_REACH || !target.hurt(OmoriDamageTypes.lash(self), StrangerFight.hitOf(StrangerSheets.TENDRIL, target, StrangerFight.LASH))) {
            return;
        }
        lashHit++;
        sound(self, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1, 0.6F);
        // (Flung off, not past the edge of what it stands on.)
        Vec3 away = to.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, self.getYRot()) : to.normalize();
        Vec3 end = StrangerFight.arena().toward(target.position(), target.position().add(away.scale(LASH_PUSH)));
        double room = end.subtract(target.position()).multiply(1, 0, 1).length();
        double speed = 0.75 * Mth.clamp(room / LASH_PUSH, 0.1, 1);
        // (Sent at once, as Player#attack does: left for the next tick, the server's own tick of OMORI would have dragged it
        // along the floor first, and it went half as far.)
        Vec3 own = target.getDeltaMovement();
        target.setDeltaMovement(away.x * speed, 0.36, away.z * speed);
        target.connection.send(new ClientboundSetEntityMotionPacket(target));
        target.hurtMarked = false;
        target.setDeltaMovement(own);
    }

    private void lashTick(StrangerPlayer self) {
        lash++;
        ServerPlayer at = lashAt == null ? null : self.serverLevel().getServer().getPlayerList().getPlayer(lashAt);
        if (lash == lashWind - 2) {
            sound(self, SoundEvents.PLAYER_ATTACK_SWEEP, 1.1F, 0.55F);
        }
        if (lash == lashWind + LATE) {
            lashDown(self, at);
        }
        if (lash >= lashWind + LATE + LASH_ENDS) {
            lash = -1;
        }
    }

    // ---------------------------------------------------------------- its cocoon (StrangerCocoon)

    /**
     * Whether it may cover itself now: free, at its attack, or thrown off it, or giving way, tired or getting up; not held
     * with its player, and not at its HERBAL REMEDY (the user wants it open to hits then).
     */
    boolean coversNow() {
        return switch (act) {
            case NONE, STRIKE, REEL, BRACE, GIVE, FALL, TIRED, RISE -> true;
            default -> false;
        };
    }

    /** Its attack broken off (and what was seen of it coming), its tendril too: as it covers itself, or goes down spent. */
    void covers(StrangerPlayer self) {
        if (act != Act.STRIKE && act != Act.REEL && act != Act.BRACE && !lashing()) {
            return;
        }
        UUID at = other != null ? other : lashAt;
        send(self, StrangerDuelPayload.STOP, at == null ? null : self.serverLevel().getServer().getPlayerList().getPlayer(at), 0, 0);
        quiet();
    }

    /** Its attack, its brace and its tendril over, nothing of them left to come. */
    private void quiet() {
        done();
        lash = -1;
        lashWait = 0;
        lashes = committed = false;
        again = null;
    }

    // ---------------------------------------------------------------- hits on it


    /** A hit on it: whether it is turned aside (a parry, the clash's start, or nothing reaching it as it clashes). */
    boolean turnedAside(StrangerPlayer self, DamageSource source) {
        if (held()) {
            // (The clash won and its player let go: thrown back, at its remedy, every hit reaches it.)
            return !(act == Act.WIN && t >= WIN_RELEASE) && !source.is(OmoriDamageTypes.DUEL);
        }

        if (!(source.getDirectEntity() instanceof ServerPlayer player) || player == self || !source.is(DamageTypes.PLAYER_ATTACK)
                || self.invulnerableTime > 10) {
            return false;
        }
        boolean omori = JuiceUtil.isOmori(player);
        // (On the floor: from its knees going until its JUICE is back; never in its second phase.)
        if (omori && !wrapped && (act == Act.FALL || act == Act.TIRED || act == Act.HERBAL && !healed)) {
            if (rules().may(StrangerSheets.CLASH)) {
                clash(self, player);
                return true;
            }
            // (No clashes: what comes of the three of them, low in HEART, all the same. Else the blow gets to it.)
            if (weak(self) && !broken) {
                StrangerFight.cacti().sink();
                StrangerFight.clearSkills(self.serverLevel());
                straightToFinale(self, player);
                return true;
            }
            return false;
        }
        // (Its second phase's: braced against it with both its arms, not as it is giving way, nor once it swings again.)
        boolean free = wrapped ? act == Act.NONE || act == Act.BRACE || act == Act.STRIKE && !committed
                : act == Act.NONE || act == Act.STRIKE || act == Act.GIVE;
        if (free && (omori || SadFollowUps.armed(player)) && rules().may(StrangerSheets.PARRY)
                && self.getRandom().nextFloat() < (chanceForTests >= 0 ? chanceForTests : wrapped ? PARRY_CHANCE_DRY : PARRY_CHANCE)) {
            if (wrapped) {
                brace(self, player);
            } else {
                parry(self, player);
            }
            return true;
        }
        return false;
    }

    /**
     * Its second phase's parry: its shears and its other hand up before it, trembling, pushed back over the boards. A swing
     * of its own broken off by it comes again at once, the faster for it.
     */
    private void brace(StrangerPlayer self, ServerPlayer player) {
        parries++;
        parryCost(self, PARRY_JUICE_DRY);
        UUID swinging = act == Act.STRIKE && t < windUp + LATE ? other : act == Act.BRACE ? again : null;
        Vec3 away = self.position().subtract(player.position()).multiply(1, 0, 1);
        braceAway = away.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, self.getYRot()).scale(-1) : away.normalize();
        face(self, player.position());
        begin(Act.BRACE, player);
        again = swinging;
        lashes = false;
        send(self, StrangerDuelPayload.BRACE, player, 0, BRACE);
        clang(self, contact(self, player), 18);
        sound(self, SoundEvents.SHIELD_BLOCK, 0.9F, 0.65F);
        sound(self, "blackspace.se.ft_sand", 1.0F, 0.6F);
    }

    /** Its brace: pushed back, then (if it was swinging) at it again. */
    private void braceTick(StrangerPlayer self) {
        if (t <= BRACE_SLIDES) {
            float by = out(t / (float) BRACE_SLIDES) - out((t - 1) / (float) BRACE_SLIDES);
            walk(self, self.position().add(braceAway.scale(BRACE_PUSH * by)));
        }
        if (t < BRACE || again != null && lashing()) {
            return;
        }
        ServerPlayer at = again == null ? null : self.serverLevel().getServer().getPlayerList().getPlayer(again);
        again = null;
        done();
        if (at != null && at.isAlive() && at.level() == self.level() && strike(self, at)) {
            committed = true;
        }
    }

    /** Back in at whom it swings at again, a step a tick while it winds up. */
    private void lunge(StrangerPlayer self, ServerPlayer target) {
        Vec3 to = target.position().subtract(self.position()).multiply(1, 0, 1);
        double far = to.length();
        if (far > LUNGE_TO) {
            walk(self, self.position().add(to.scale(Math.min(LUNGE_STEP * rules().times(FoeStat.SPEED), far - LUNGE_TO) / far)));
        }
    }

    /** Put a little further along, over what it stands on, not off it. */
    private static void walk(StrangerPlayer self, Vec3 to) {
        StrangerArena arena = StrangerFight.arena();
        Vec3 at = arena.toward(self.position(), new Vec3(to.x, self.getY(), to.z));
        double floor = arena.ground(at.x, at.z, self.getY());
        self.setDeltaMovement(Vec3.ZERO);
        self.setPos(at.x, Double.isNaN(floor) ? self.getY() : floor, at.z);
    }

    private void parry(StrangerPlayer self, ServerPlayer player) {
        parries++;
        parryCost(self, PARRY_JUICE);
        send(self, StrangerDuelPayload.PARRIED, player, 0, 0);
        clang(self, contact(self, player), 14);
        // (Pushed off a little.)
        Vec3 away = player.position().subtract(self.position()).multiply(1, 0, 1);
        away = away.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, self.getYRot()) : away.normalize();
        player.knockback(0.35, -away.x, -away.z);
        player.hurtMarked = true;
    }

    /** A parry, either way, takes of its JUICE. */
    private static void parryCost(StrangerPlayer self, int takes) {
        Juice juice = JuiceUtil.get(self);
        JuiceUtil.setAndSync(self, juice.withCurrent(Math.max(0, juice.current() - takes)));
    }

    /** Where their blades meet. */
    private Vec3 contact(StrangerPlayer self, ServerPlayer player) {
        if (act == Act.CLASH && round == 2) {
            // (On OMORI's knife, held across before its brow: client/StrangerMotion's.)
            return blockAt.subtract(axis.scale(0.42)).add(0, 1.15 + 0.2 * score, 0);
        }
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

    /** Its last skill used: its knees give way after its gesture (in its second phase, at once, onto its hands). */
    void exhaust() {
        if (!busy()) {
            begin(wrapped ? Act.DRAINED : Act.GIVE, null);
        }
    }

    /**
     * Ticks of its second phase with less JUICE than a skill takes and not yet down: hit after hit can hold it braced,
     * and its brain never gets to call (the user, 2026-12-30: "no le da tiempo a iniciar la secuencia de los little
     * ones porque se stunea todo el rato"). Past HELD_TOO_LONG of them ("mas de 4 segundos") it goes down all the same.
     */
    public static final int HELD_TOO_LONG = 80;
    private int spentFor;

    /** Counted each tick of it (StrangerFight#think): whether that has gone on too long. */
    boolean heldTooLong(StrangerPlayer self) {
        boolean waiting = wrapped && (act == Act.NONE || act == Act.STRIKE || act == Act.REEL || act == Act.BRACE)
                && JuiceUtil.get(self).current() < cost();
        spentFor = waiting ? spentFor + 1 : 0;
        return spentFor > HELD_TOO_LONG;
    }

    /** It goes down to call at once: its swing, its brace, its tendril broken off. */
    void goesDown(StrangerPlayer self) {
        // (Something of it coming at its target: called off there too. A brace alone blends into the fall.)
        if (act == Act.STRIKE || lashing()) {
            covers(self);
        } else {
            quiet();
        }
        spentFor = 0;
        exhaust();
    }

    /** Whether it is down on its hands and knees, its SOMETHING's tendrils over it. */
    public boolean sheltered() {
        return act == Act.DRAINED;
    }

    /** Its cocoon burst: its knees give way anew, however far into that it was (from its gesture). */
    void collapse(StrangerPlayer self) {
        if (busy() && !held()) {
            send(self, StrangerDuelPayload.STOP, null, 0, 0);
            quiet();
        }
        exhaust();
    }

    // ---------------------------------------------------------------- the clash

    /** Whether it and its player are held to each other now (nothing else reaches it, its player's keys held). */
    private boolean held() {
        return act == Act.CLASH || act == Act.WIN || act == Act.LOSE || act == Act.LEAP || act == Act.STABDOWN || act == Act.FINALE;
    }

    private void clash(StrangerPlayer self, ServerPlayer player) {
        StrangerArena arena = StrangerFight.arena();
        quiet();
        begin(Act.CLASH, player);
        weakClash = weak(self);
        // (Its head broken open already, it is one clash again: the STAB comes once.)
        round = weakClash && !broken ? 1 : 0;
        score = 0.5F;
        key = mark = presses = 0;
        StrangerFight.cacti().sink();
        StrangerFight.clearSkills(self.serverLevel());
        Vec3 to = player.position().subtract(self.position()).multiply(1, 0, 1);
        axis = to.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, self.getYRot()) : to.normalize();
        double floor = arena.ground(self.getX(), self.getZ(), self.getY());
        anchorFrom = new Vec3(self.getX(), Double.isNaN(floor) ? self.getY() : floor, self.getZ());
        // (Not at once where there is room: the two drift there as they clash, place.)
        anchor = room(anchorFrom, arena);
        send(self, StrangerDuelPayload.CLASH, player, score, round);
        place(self, player, arena);
        clang(self, contact(self, player), 18);
    }

    /** The next round's clash, where its leap has left them. */
    private void startRound(StrangerPlayer self, ServerPlayer player) {
        next(Act.CLASH);
        score = 0.5F;
        key = mark = presses = 0;
        send(self, StrangerDuelPayload.CLASH, player, score, round);
        clang(self, contact(self, player), 22);
    }

    /**
     * Its spot for the clash: shifted along it so there is room behind both (on the boards, the ground) for what follows;
     * the one clash alone, whose slash throws it far back, as much room behind STRANGER as that takes, if the room ahead
     * of them allows it.
     */
    private Vec3 room(Vec3 at, StrangerArena arena) {
        double back = round == 0 ? THROW + 1.2 : 1.6;
        double behind = reach(at, axis.scale(-1), arena), ahead = reach(at, axis, arena);
        double shift = 0;
        if (behind < back) {
            shift = Math.max(1.6 - behind, Math.max(0, Math.min(back - behind, ahead - (APART + 2.0))));
        } else if (ahead < APART + 2.0) {
            shift = -Math.min(behind - back, APART + 2.0 - ahead);
        }
        return arena.toward(at, at.add(axis.scale(shift)));
    }

    /** How far from {@code at} that way there is room (to the boards' edge, or a wall or drop). */
    private static double reach(Vec3 at, Vec3 way, StrangerArena arena) {
        Vec3 end = arena.toward(at, at.add(way.scale(16)));
        return Math.max(0, (end.x - at.x) * way.x + (end.z - at.z) * way.z);
    }

    /** The two of them in the clash: the pair pushed toward whom it is going against (rounds 2 and 3: where they are). */
    private void place(StrangerPlayer self, ServerPlayer player, StrangerArena arena) {
        if (round == 2) {
            stand(self, bearAt, blockAt);
            put(player, blockAt);
            return;
        }
        if (round == 3) {
            face(self, yawOf(axis));
            self.setDeltaMovement(Vec3.ZERO);
            self.setPos(astride.x, astride.y, astride.z);
            put(player, lie);
            return;
        }
        Vec3 spot = anchorFrom.lerp(anchor, ease(t / (float) DRIFT));
        Vec3 middle = spot.add(axis.scale(APART / 2 - (score - 0.5) * 0.9));
        stand(self, arena.toward(spot, middle.subtract(axis.scale(APART / 2))), player.position());
        put(player, arena.toward(spot, middle.add(axis.scale(APART / 2))));

    }

    /** One of the clash's keys ({@code k}: 0 A, 1 S, 2 D), by its player. */
    void key(ServerPlayer player, int k) {
        if (act != Act.CLASH || !player.getUUID().equals(other) || t < 5 || k < 0 || k > 2) {
            return;
        }
        presses++;
        if (k == key) {
            score = Math.min(round == 3 ? PIN_MOST : 1, score + RIGHTS[round]);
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

    /** Its head and what is round it, to everyone who sees it (or one who has just begun to). */
    void tellState(StrangerPlayer self) {
        send(self, StrangerDuelPayload.STATE, null, 0, flags());
    }

    void tellState(StrangerPlayer self, ServerPlayer to) {
        PacketDistributor.sendToPlayer(to, new StrangerDuelPayload(StrangerDuelPayload.STATE, self.getId(), -1, 0, flags(),
                self.getX(), self.getY(), self.getZ()));
    }

    private int flags() {
        return (broken ? StrangerDuelPayload.BROKEN : 0) | (wrapped ? StrangerDuelPayload.WRAPPED : 0);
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
        if (held() && (player == null || !player.isAlive() || player.level() != self.level())) {
            stop(self);
            return;
        }
        if (lash >= 0) {
            lashTick(self);
        }
        // (Its wait over: the tendril up, at whom the blow was, if still there.)
        if (lashWait > 0 && --lashWait == 0) {
            ServerPlayer at = self.serverLevel().getServer().getPlayerList().getPlayer(lashAt);
            if (at != null && at.isAlive() && at.level() == self.level()) {
                lash(self, at);
            }
        }
        switch (act) {
            case STRIKE -> {
                if (player != null && t < windUp) {
                    face(self, player.position());
                    if (committed) {
                        lunge(self, player);
                    }
                }
                if (t == windUp + LATE) {
                    hit(self, player);
                    if (lashes && player != null) {
                        lashSoon(player);
                    }
                }
                if (t >= windUp + LATE + Math.max(4, Math.round(RECOVERS * windComes / (float) STRIKE))) {
                    done();
                }
            }
            case REEL -> {
                if (t >= REELS) {
                    done();
                }
            }
            case BRACE -> braceTick(self);
            case GIVE -> {
                if (t >= GIVES) {
                    next(Act.FALL);
                    send(self, StrangerDuelPayload.FALL, null, 0, 0);
                }
            }
            case FALL -> {
                if (t >= FALLS) {
                    next(Act.TIRED);
                    send(self, StrangerDuelPayload.TIRED, null, 0, tired());
                    sound(self, "blackspace.se.se_bs_scare2", 0.25F, 0.6F);
                }
            }
            case TIRED -> {
                if (t % 24 == 8) {
                    sound(self, SoundEvents.PLAYER_BREATH, 0.9F, 0.55F + self.getRandom().nextFloat() * 0.05F);
                }
                if (t >= tired()) {
                    if (!rules().may(StrangerSheets.REMEDY)) {
                        withoutRemedy(self);
                        next(Act.RISE);
                        send(self, StrangerDuelPayload.RISE, null, 0, 0);
                        return;
                    }
                    next(Act.HERBAL);
                    healed = false;
                    heals = weak(self);
                    remedy(self, StrangerDuelPayload.KNEELING);
                }
            }
            case DRAINED -> drainedTick(self);
            case HERBAL -> {
                remedies(self, t);
                if (t >= paced(HERBAL)) {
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
            case LEAP -> leapTick(self, player);
            case STABDOWN -> stabDownTick(self, player);
            case FINALE -> finaleTick(self, player);
            default -> {
            }
        }
    }

    private void clashTick(StrangerPlayer self, ServerPlayer player) {
        // (The whole bar taken by the keys since the tick before: won, whatever it pushes after. The third is never won.)
        if (round < 3 && score >= 1) {
            if (round == 0) {
                win(self, player);
            } else {
                leap(self, player, round + 1);
            }
            return;
        }
        if (round == 3) {
            if (t == HATE_AT) {
                send(self, StrangerDuelPayload.SAY, player, 0, 0);
            }
            if (t >= PIN_HOLDS) {
                finale(self, player);
                return;
            }
            // (Its own heart, faster as STRANGER's strength grows.)
            if (t % Math.max(8, 18 - t / 14) == 0) {
                sound(self, "blackspace.se.se_bs_scare2", 0.18F + t / 700F, 0.5F);
            }
        }
        if (t > READY[round]) {
            score = Math.max(0, score - (PUSHES[round] + GROWS[round] * (t - READY[round]) / 20F) / 20F);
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
            if (round == 3) {
                stabDown(self, player);
            } else {
                lose(self, player);
            }
        } else {
            state(player);
        }
    }

    // ---------------------------------------------------------------- it throws itself at OMORI again

    /** It loses its footing and comes again, for the clash of {@code into}. */
    private void leap(StrangerPlayer self, ServerPlayer player, int into) {
        StrangerArena arena = StrangerFight.arena();
        next(Act.LEAP);
        round = into;
        score = 0.5F;
        selfFrom = self.position();
        otherFrom = player.position();
        if (into == 2) {
            blockAt = arena.toward(otherFrom, otherFrom.add(axis.scale(DRIVEN_BACK)));
            bearAt = arena.toward(blockAt, blockAt.subtract(axis.scale(OVER)));
            backTo = arena.toward(selfFrom, selfFrom.subtract(axis.scale(1.4)));
        } else {
            // (Room behind OMORI for it to lie down in.)
            double behind = reach(otherFrom, axis, arena);
            lie = behind < 2.0 ? arena.toward(otherFrom, otherFrom.subtract(axis.scale(2.0 - behind))) : otherFrom;
            astride = arena.toward(lie, lie.add(axis.scale(0.5)));
            backTo = arena.toward(selfFrom, selfFrom.subtract(axis.scale(0.9)));
            send(self, StrangerDuelPayload.FACE, player, yawOf(axis), Float.floatToIntBits(yawOf(axis.scale(-1))));
        }
        Vec3 lands = into == 2 ? bearAt : self.position();
        PacketDistributor.sendToPlayersTrackingEntity(self, new StrangerDuelPayload(StrangerDuelPayload.LEAP, self.getId(), player.getId(), 0, into,
                lands.x, lands.y, lands.z));
        clang(self, contact(self, player), 16);
        sound(self, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1, 1.1F);
    }

    /** Its leap onto OMORI's knife, {@code t} ticks since it was thrown off: up from {@code from} and down at {@code to}. */
    public static Vec3 over(Vec3 from, Vec3 to, float t) {
        float p = Mth.clamp((t - LEAP_FROM) / (LEAP_LANDS - LEAP_FROM), 0, 1);
        return from.lerp(to, p).add(0, 0.95 * Math.sin(Math.PI * p), 0);
    }

    private void leapTick(StrangerPlayer self, ServerPlayer player) {
        Vec3 at, mine = otherFrom;
        if (round == 2) {
            // Thrown off; gathered; up and over, down on OMORI's knife, which gives way to a knee.
            if (t <= 8) {
                at = selfFrom.lerp(backTo, out(t / 8F));
            } else {
                at = over(backTo, bearAt, t);
            }
            if (t > LEAP_LANDS) {
                mine = otherFrom.lerp(blockAt, out((t - LEAP_LANDS) / 4F));
            }
            stand(self, at, mine);
            if (t == LEAP_FROM) {
                sound(self, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.7F);
            }
            if (t == LEAP_LANDS) {
                clang(self, mine.subtract(axis.scale(0.4)).add(0, 1.5, 0), 26);
                sound(self, SoundEvents.PLAYER_ATTACK_CRIT, 1.2F, 0.6F);
            }
        } else {
            // Shoved off; gathered; low at OMORI's middle, down on its back; astride it, the shears to the sky, down.
            if (t <= 8) {
                at = selfFrom.lerp(backTo, out(t / 8F));
            } else if (t <= TACKLE_FROM) {
                at = backTo;
            } else if (t <= TACKLE_HITS) {
                at = backTo.lerp(lie.subtract(axis.scale(0.45)), ease((t - TACKLE_FROM) / (float) (TACKLE_HITS - TACKLE_FROM)));
            } else {
                at = lie.subtract(axis.scale(0.45)).lerp(astride, ease((t - TACKLE_HITS) / 8F)).add(0, 0.18 * Math.sin(Math.PI
                        * Mth.clamp((t - TACKLE_HITS) / 8F, 0, 1)), 0);
            }
            if (t > TACKLE_HITS) {
                mine = otherFrom.lerp(lie, out((t - TACKLE_HITS) / 6F));
            }
            self.setDeltaMovement(Vec3.ZERO);
            self.setPos(at.x, at.y, at.z);
            face(self, yawOf(axis));
            if (t == TACKLE_FROM) {
                sound(self, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.6F);
            }
            if (t == TACKLE_HITS) {
                sound(self, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.3F, 0.5F);
                sound(self, SoundEvents.PLAYER_BIG_FALL, 1, 0.8F);
            }
            if (t == TACKLE_RAISE || t == TACKLE_RAISE + 8) {
                sound(self, "blackspace.se.se_bs_scare2", 0.3F, 0.5F);
            }
            if (t == TACKLE_STABS) {
                sound(self, SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 0.5F);
            }
        }
        put(player, mine);
        place(player);
        if (t >= (round == 2 ? LEAP_TWO : TACKLE)) {
            startRound(self, player);
        }
    }

    // ---------------------------------------------------------------- the third lost: the plunge

    private void stabDown(StrangerPlayer self, ServerPlayer player) {
        next(Act.STABDOWN);
        healed = false;
        heals = weakClash;
        send(self, StrangerDuelPayload.PIN_STAB, player, 0, 0);
        sound(self, SoundEvents.PLAYER_ATTACK_STRONG, 1.2F, 0.6F);
    }

    private void stabDownTick(StrangerPlayer self, ServerPlayer player) {
        StrangerArena arena = StrangerFight.arena();
        // (Off OMORI and a step back past its feet, to its remedy.)
        Vec3 back = arena.toward(lie, lie.subtract(axis.scale(0.6)));
        Vec3 at = t <= OFF_AT ? astride : astride.lerp(back, ease((t - OFF_AT) / 10F));
        self.setDeltaMovement(Vec3.ZERO);
        self.setPos(at.x, at.y, at.z);
        face(self, yawOf(axis));
        if (t <= PIN_RELEASE) {
            put(player, lie);
            place(player);
        }
        if (t == PLUNGE_AT) {
            stabbed = stabs(player);
            player.invulnerableTime = 0;
            sound(self, "battle.knife_hit", 1, 0.8F);
            sound(self, "sad.cut", 1, 0.7F);
            player.hurt(OmoriDamageTypes.duel(self), stabbed);
            Vec3 into = lie.add(axis.scale(0.95)).add(0, 0.3, 0);
            self.serverLevel().sendParticles(ModParticles.BLOOD.get(), into.x, into.y, into.z, 22, 0.1, 0.05, 0.1, 0.16);
            if (!player.isAlive()) {
                stop(self);
                return;
            }
        }
        if (t == PIN_REMEDY) {
            remedyStanding(self);
        }
        if (t > PIN_REMEDY && eats) {
            remedies(self, t - PIN_REMEDY);
        }
        if (t == PIN_RELEASE) {
            release(player, self);
        }
        if (t >= (eats ? PIN_OVER : PIN_RELEASE)) {
            done();
        }
    }

    /** What its stab takes of {@code player}: that share of their HEART, whatever their DEFENSE. */
    private static float stabs(ServerPlayer player) {
        return player.getMaxHealth() * STAB_SHARE * rules().power(StrangerSheets.CLASH) * StrangerFight.harder(player);
    }

    /** Its clash won: its remedy on its feet, or, if it has none, on its feet as ever. */
    private void remedyStanding(StrangerPlayer self) {
        eats = rules().may(StrangerSheets.REMEDY);
        if (eats) {
            remedy(self, StrangerDuelPayload.STANDING);
        } else {
            withoutRemedy(self);
            send(self, StrangerDuelPayload.STANDS, null, 0, 0);
        }
    }

    // ---------------------------------------------------------------- held 7 seconds: the STAB

    private void finale(StrangerPlayer self, ServerPlayer player) {
        next(Act.FINALE);
        line = lineAt = 0;
        finalTook = 0;
        felt = EmotionUtil.get(player);
        // (The story's: whatever keeps its emotions off it.)
        if (!EmotionUtil.setAndSync(player, Emotion.FURIOUS)) {
            EmotionUtil.forceAndSync(player, Emotion.FURIOUS);
        }
        send(self, StrangerDuelPayload.FINALE, player, 0, Math.round(StrangerFight.hearts(FINAL_DAMAGE) * StrangerFight.heartScale()));
        sound(player, SoundEvents.PLAYER_ATTACK_CRIT, 1.4F, 0.5F);
    }

    private void finaleTick(StrangerPlayer self, ServerPlayer player) {
        StrangerArena arena = StrangerFight.arena();
        Vec3 fallen = arena.toward(lie, lie.subtract(axis.scale(0.75))), up = arena.toward(lie, lie.add(axis.scale(0.65)));
        Vec3 at = t < STRIKE_AT ? astride : fallen;
        self.setDeltaMovement(Vec3.ZERO);
        self.setPos(at.x, at.y, at.z);
        face(self, yawOf(axis));
        if (t < STRIKE_AT + 6) {
            put(player, t < STRIKE_AT ? lie : up);
            place(player);
        }
        if (t == STRIKE_AT) {
            // (143 (of the HEART it comes with), whatever its DEFENSE, but never its last HEART: the fight goes on.)
            finalTook = Math.max(0, Math.min(StrangerFight.hearts(FINAL_DAMAGE), self.getHealth() - 1));
            self.setHealth(self.getHealth() - finalTook);
            self.serverLevel().broadcastDamageEvent(self, self.damageSources().playerAttack(player));
            sound(self, "battle.knife_hit", 1.2F, 0.7F);
            sound(self, "sad.cut", 1, 0.6F);
            broken = true;
            tellState(self);
            // (Out of its right eye, black, over the boards: seen there as the black is gone.)
            Vec3 eye = at.add(-axis.z * 0.12, 1.05, axis.x * 0.12).add(axis.scale(0.2));
            self.serverLevel().sendParticles(ModParticles.BLACK_BLOOD.get(), eye.x, eye.y, eye.z, 40, 0.08, 0.08, 0.08, 0.14);
        }
        if (t == LINE_ONE) {
            say(self, player, 1);
        } else if (line > 0 && line < 3 && t - lineAt >= LINE_WAIT) {
            nextLine(self, player);
        } else if (line == 3 && t - lineAt >= WRAPS) {
            // (Held up by it, its JUICE whole again: the fight goes on.)
            JuiceUtil.setAndSync(self, JuiceUtil.get(self).withCurrent(StrangerConfig.juice()));
            release(player, self);
            feelsAsBefore(player);
            done();
            // (Its second phase: everything of its dried up.)
            StrangerFight.withers(self);
        }
    }

    /**
     * The finale over, or cut short: OMORI feels again what it felt as it began (the user, 2026-12-31: "despues de que
     * acabe la animacion la emocion de omori vuelva a como estaba al empezar la animacion para que el jugador no pierda la
     * emocion que tenia"), unless something else has changed it since.
     */
    private void feelsAsBefore(@Nullable ServerPlayer player) {
        if (felt != null && player != null && EmotionUtil.get(player) == Emotion.FURIOUS) {
            EmotionUtil.giveBack(player, felt);
        }
        felt = null;
    }

    /** {@code player} leaves the game: what it feels is kept with it, not the finale's. */
    void leaves(ServerPlayer player) {
        if (player.getUUID().equals(other)) {
            feelsAsBefore(player);
        }
    }

    private void say(StrangerPlayer self, ServerPlayer player, int which) {
        line = which;
        lineAt = t;
        send(self, StrangerDuelPayload.SAY, player, 0, which);
    }

    private void nextLine(StrangerPlayer self, ServerPlayer player) {
        if (line == 1) {
            say(self, player, 2);
        } else {
            line = 3;
            lineAt = t;
            wrapped = true;
            tellState(self);
            send(self, StrangerDuelPayload.WRAP, player, 0, 0);
            sound(self, "blackspace.se.se_bs_shocking", 0.8F, 0.6F);
        }
    }

    /** {@code player} read the finale's line: on to the next. */
    void confirm(StrangerPlayer self, ServerPlayer player) {
        if (act == Act.FINALE && player.getUUID().equals(other) && (line == 1 || line == 2)
                && t - lineAt >= (line == 2 ? SECOND_LINE_LEAST : 10)) {
            nextLine(self, player);
        }
    }

    private void win(StrangerPlayer self, ServerPlayer player) {
        next(Act.WIN);
        selfFrom = self.position();
        otherFrom = player.position();
        healed = false;
        heals = false;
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
            at = shoved.lerp(arena.toward(shoved, shoved.subtract(axis.scale(THROW))), out((t - SLASH_AT) / (float) SLIDE));
        }
        Vec3 mine = otherFrom.lerp(near, ease(t / 6F));
        if (t > SLASH_AT - 2) {
            mine = near.lerp(arena.toward(near, near.subtract(axis.scale(0.55))), ease((t - SLASH_AT + 2) / 6F));
        }
        // (Thrown back until it comes to rest; from then on it is where a hit may take it.)
        if (t <= SLASH_AT + SLIDE) {
            stand(self, at, mine);
        }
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
            if (!rules().may(StrangerSheets.REMEDY)) {
                withoutRemedy(self);
                next(Act.RISE);
                send(self, StrangerDuelPayload.RISE, null, 0, 0);
                return;
            }
            remedy(self, StrangerDuelPayload.RISING);
        }
        if (t > WIN_REMEDY) {
            remedies(self, t - WIN_REMEDY);
        }
        if (t == WIN_RELEASE) {
            release(player, self);
            // (The user, 2026-12-29: from here on nothing keeps a hit off it, and it does not parry: turnedAside.)
            self.invulnerableTime = 0;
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
        heals = weakClash;
        send(self, StrangerDuelPayload.LOSE, player, 0, 0);
        sound(self, SoundEvents.PLAYER_ATTACK_STRONG, 1, 0.8F);
    }

    private void loseTick(StrangerPlayer self, ServerPlayer player) {
        StrangerArena arena = StrangerFight.arena();
        // (A step into its stab; the kick, its own feet giving a little; its target sent flying back.)
        Vec3 in = arena.toward(otherFrom, otherFrom.subtract(axis.scale(APART - 0.25)));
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
            stabbed = stabs(player);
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
            remedyStanding(self);
        }
        if (t > LOSE_REMEDY && eats) {
            remedies(self, t - LOSE_REMEDY);
        }
        if (t == LOSE_RELEASE) {
            release(player, self);
        }
        if (t >= (eats ? LOSE_OVER : LOSE_RELEASE)) {
            done();
        }
    }

    // ---------------------------------------------------------------- its second phase's JUICE spent

    /** Down on its hands and knees, sheltered: its SOMETHING screams and calls help up, until its LITTLE ONES are gone. */
    private void drainedTick(StrangerPlayer self) {
        self.setDeltaMovement(Vec3.ZERO);
        if (t == 1) {
            send(self, StrangerDuelPayload.DRAIN, null, 0, 0);
            sound(self, SoundEvents.PLAYER_BIG_FALL, 1, 0.7F);
        }
        if (t == DRAIN_CALLS) {
            scream(self, 1);
            StrangerFight.call(self);
        } else if (t > DRAIN_CALLS && (t - DRAIN_CALLS) % DRAIN_SCREAMS == 0) {
            scream(self, 0.55F);
        }
        if (t % 24 == 16) {
            sound(self, SoundEvents.PLAYER_BREATH, 0.9F, 0.55F + self.getRandom().nextFloat() * 0.05F);
        }
        if (t >= DRAIN_LEAST && StrangerFight.called().over()) {
            recovers(self);
        }
    }

    /** Its SOMETHING screaming. */
    static void scream(StrangerPlayer self, float volume) {
        sound(self, "blackspace.se.se_bs_little_scream", 1.6F * volume, 0.5F + self.getRandom().nextFloat() * 0.08F);
        sound(self, "something.se.se_bs_scare5", 1.0F * volume, 0.68F + self.getRandom().nextFloat() * 0.08F);
        // (Ink off the boards about it, not over it.)
        self.serverLevel().sendParticles(ParticleTypes.SQUID_INK, self.getX(), self.getY() + 0.05, self.getZ(), 14, 1.1, 0.02, 1.1, 0.02);

    }

    /** Its LITTLE ONES gone: up again, with its slow remedy first if they did not give it back enough of its JUICE. */
    private void recovers(StrangerPlayer self) {
        if (!rules().may(StrangerSheets.REMEDY)) {
            slow = true;
            withoutRemedy(self);
            slow = false;
        }
        if (JuiceUtil.get(self).current() < DRAINED_UP_TO && rules().may(StrangerSheets.REMEDY)) {
            next(Act.HERBAL);
            healed = heals = false;
            slow = true;
            remedy(self, StrangerDuelPayload.FROM_ALL_FOURS);
        } else {
            next(Act.RISE);
            send(self, StrangerDuelPayload.RISE, null, 0, StrangerDuelPayload.FROM_ALL_FOURS);
        }
    }

    // ---------------------------------------------------------------- its remedy

    private void remedy(StrangerPlayer self, int way) {
        send(self, StrangerDuelPayload.HERBAL, null, 0, way);
        sound(self, "mari.cook", 0.9F, pitch());
    }

    /** How high its remedy's sounds: lower when it is slow. */
    private float pitch() {
        return slow ? SLOW_PACE : 1;
    }

    /** That tick of its remedy, as slow as it is taken. */
    private int paced(int at) {
        return slow ? Math.round(at / SLOW_PACE) : at;
    }

    private void remedies(StrangerPlayer self, int since) {
        if (since == paced(7) || since == paced(9) || since == paced(12) || since == paced(15)) {
            sound(self, "mari.munch", 0.9F, pitch());
        }
        if (since == paced(RESTORES)) {
            healed = true;
            sound(self, "mari.heart_heal", 1, 0.8F * pitch());
            juiceBack(self);
            // (Low in HEART: back up to 550 of 999. Its healing is its own: LivingHealEvent is shut.)
            float to = healsTo(self);
            if (heals && self.getHealth() < to) {
                Popups.showAround(self, Popup.HP_HEAL, Popup.displayAmount((to - self.getHealth()) * StrangerFight.heartScale()));
                self.setHealth(to);
            }
        }
    }

    private void juiceBack(StrangerPlayer self) {
        Juice juice = JuiceUtil.get(self);
        JuiceUtil.setAndSync(self, juice.withCurrent(slow ? Math.max(juice.current(), Math.min(DRAINED_UP_TO, StrangerConfig.juice()))
                : StrangerConfig.juice()));
    }

    /** It has no remedy (omori-foes.toml): none of its HEART back; its JUICE, all the same, or it would never get up. */
    private void withoutRemedy(StrangerPlayer self) {
        healed = true;
        juiceBack(self);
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
        round = 0;
        line = 0;
        slow = false;
    }

    /** Whatever goes on is over (the fight won, begun again, its player gone). */
    void stop(StrangerPlayer self) {
        if (busy()) {
            send(self, StrangerDuelPayload.STOP, null, 0, 0);
        }
        if (felt != null && other != null) {
            feelsAsBefore(self.server.getPlayerList().getPlayer(other));
        }
        clear();
    }

    void clear() {
        quiet();
        score = 0;
        spentFor = 0;
        healed = heals = weakClash = false;
        felt = null;
    }

    /** For tests: its finale at {@code player} now, where the two of them stand. */
    void finaleForTests(StrangerPlayer self, ServerPlayer player) {
        straightToFinale(self, player);
    }

    /** Its finale at {@code player}, where the two of them stand, with no clash before it. */
    private void straightToFinale(StrangerPlayer self, ServerPlayer player) {
        quiet();
        begin(Act.CLASH, player);
        round = 3;
        Vec3 to = player.position().subtract(self.position()).multiply(1, 0, 1);
        axis = to.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, self.getYRot()) : to.normalize();
        // (On the floor: its player may have been in the air.)
        StrangerArena arena = StrangerFight.arena();
        double floor = arena.ground(player.getX(), player.getZ(), player.getY());
        lie = new Vec3(player.getX(), Double.isNaN(floor) ? self.getY() : floor, player.getZ());
        astride = arena.toward(lie, lie.add(axis.scale(0.5)));
        // (As from its third clash: both held, its screen up.)
        send(self, StrangerDuelPayload.FACE, player, yawOf(axis), Float.floatToIntBits(yawOf(axis.scale(-1))));
        send(self, StrangerDuelPayload.CLASH, player, 1, round);
        finale(self, player);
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
        face(self, yawOf(to));
    }

    private static void face(StrangerPlayer self, float yaw) {
        self.setYRot(yaw);
        self.setYHeadRot(yaw);
        self.yBodyRot = yaw;
        self.setXRot(0);
    }

    /** The game's yaw looking along {@code way}. */
    private static float yawOf(Vec3 way) {
        return (float) Math.toDegrees(Math.atan2(-way.x, way.z));
    }

    /**
     * Something of its coming at {@code target}, its blow in {@code set} ticks, turned aside in the last {@code window} of
     * them; as it comes it would be seen for {@code comes}: drawn so much slower, or faster.
     */
    private static void coming(StrangerPlayer self, int kind, ServerPlayer target, int window, int set, int comes) {
        PacketDistributor.sendToPlayersTrackingEntity(self, new StrangerDuelPayload(kind, self.getId(), target.getId(), window, set, comes, 0, 0));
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
