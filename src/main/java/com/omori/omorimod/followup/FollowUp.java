package com.omori.omorimod.followup;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;

/**
 * OMORI's follow-ups: what its ENERGY (battle/OmoriBattle) is spent on, as OMORI's own follow-ups after an attack are
 * (its bubbles: ATTACK AGAIN, TRIP, RELEASE ENERGY; Skills.json 46 to 53, their {@code <EnergyCost>}). Here (the user's)
 * TV GIRL remakes them out of what THE ABYSS's red sphere held ({@link FollowUps}): three of them, chosen with OMORI's
 * other skills (client/SkillWheelScreen, their bubbles), for 3, 6 and 10 ENERGY, which they take when they happen; TRIP
 * for 3 while OMORI is NEUTRAL, and only then (the user's: "la habilidad trip cuando omori este en neutral
 * exclusivamente costara 3 de energia y no 6"). Which three depends on what OMORI feels ({@link #of}): a set for one that
 * feels nothing, a set for one that is HAPPY, ECSTATIC or MANIC, a set for one that is ANGRY, ENRAGED or FURIOUS (the
 * others': the user's, later; until then, NEUTRAL's).
 * <p>
 * NEUTRAL's:
 * <ul>
 * <li>ATTACK AGAIN: OMORI's next knife hit on someone is followed by two more cuts, quickly (OMORI's ATTACK AGAIN at its
 * best: twice (ATK x 2 + LUCK) - DEF).</li>
 * <li>TRIP: for five seconds, whoever comes within four blocks is run at and shoved over, thrown seven blocks (OMORI's
 * TRIP at its best: (ATK + LUCK) - DEF, a stage sadder, its SPEED greatly down); a player is down until it has got
 * up again.</li>
 * <li>FINAL STRIKE (in RELEASE ENERGY's place): OMORI's next knife hit on someone is followed by FINAL STRIKE's cuts on
 * it, nearly three times as hard (FollowUps.FINAL_STRIKE_TIMES), neither of them moving meanwhile, OMORI unhurt; its
 * last cut throws it four blocks. Each cut is its player's to time, a click as its mark is in the middle of a bar
 * ({@link StrikeTiming}, client/StrikeBar): timed, it deals a quarter more; mistimed, a fifth, never critical, shown in
 * grey.</li>
 * </ul>
 * HAPPY's (the user's: "las habilidades de follow up con omori al tener la emocion feliz o superiores";
 * {@link HappyFollowUps}):
 * <ul>
 * <li>SPRINT: for five seconds, running forward, it goes faster and faster, up to two fifths faster after a second of
 * it; at its fastest its knife reaches twice as far, and a knife hit is a dash past its target's side, cutting it as it
 * goes by (twice a knife hit's worth), nothing hurting it meanwhile; as often as it can until its time is up.</li>
 * <li>TRICKSHOT: on one 10 to 50 blocks away, in sight: its knife thrown at it (two knife hits' worth, never a MISS),
 * which knocks it back and pins it where it stops; OMORI runs at it faster and faster and drop-kicks it (two to six knife
 * hits' worth and thrown six to fifteen blocks, by how far it ran), taking its knife back; a player is down after.</li>
 * <li>FRENZY: it runs off at twice its speed for five seconds, unable to stop, its knife reaching three times as far;
 * whom it hits it drives on before it, cut after cut, for fifteen seconds, its player hitting the keys as their marks
 * come (client/FrenzyBar, {@link FrenzyChart}); kept up to the end, a last cut that throws it six blocks.</li>
 * </ul>
 * ANGRY's (the user's: "las habilidades follow up de la emocion angry enraged furious"; {@link AngryFollowUps}):
 * <ul>
 * <li>CRIPPLING STAB: OMORI's next knife hit on someone is followed, at once, by a stab three knife hits' worth, which
 * leaves it VULNERABLE for a minute.</li>
 * <li>LACERATION: half a second with its arm drawn back across itself, then one cut from its left to its right through
 * all that is in the four blocks by four before it: four knife hits' worth each, and BLEEDING for half a minute.</li>
 * <li>TERMINATE: behind its arms for up to ten seconds, taking three tenths less, a stage angrier every two seconds, its
 * wrath growing (client/WrathGame: the lines its player stops on its heart, one at a time; what it takes meanwhile);
 * then, for forty seconds, whom its knife hits first it runs through (BLEEDING from then, ten seconds for each point of
 * its wrath), twists its knife in and cuts open upwards: five knife hits' worth times its wrath.</li>
 * </ul>
 * SAD's (the user's: "las 3 skills de emocion sad depressed y miserable"; {@link SadFollowUps}, and {@link MementoMori}
 * for its third):
 * <ul>
 * <li>DEFENSIVE RECOVERY: for ten seconds its knife hits nothing; its attack key held, its left hand on its chest, it
 * stands still and gets a tenth of its HEART back every second for a tenth of its JUICE; its use key held, its knife arm
 * up before its neck, whoever hits it from before it is turned aside and cut back (a knife hit and a half, JUICE LEAK for
 * twenty seconds), and what is shot at it from there knocked away.</li>
 * <li>STABBING STANCE: for twenty seconds its knife held up to stab: its hits only once they are charged all the way,
 * which takes twice as long, always critical, half as hard again (as hard again on one with no JUICE left), a shield
 * put down for three seconds as an axe does, and JUICE LEAK for twenty seconds more each (forty-five at most).</li>
 * <li>MEMENTO MORI: it sits down, its knees drawn up, for up to twenty seconds, taking half, nothing of its own to do but
 * type three of its words in OMORI's keys (client/MementoScreen), a stage sadder with each, a shadow over its eyes and then
 * its face, its aura bigger, all else seen darker; all three typed, it gets up, and for a minute (bowed, its head hung,
 * dragging its feet) whom its knife hits first it cuts down, gets on
 * and stabs with both hands, five times quickly and once more, slower and far harder: ten critical knife hits' worth in
 * all, none of which can miss, the last of which leaves JUICE EXHAUSTION for a minute (what would give HEART back goes to
 * JUICE instead).</li>
 * </ul>
 */
public enum FollowUp {
    ATTACK_AGAIN("attack_again", 0, Emotion.NEUTRAL, 3, 3),
    TRIP("trip", 1, Emotion.NEUTRAL, 6, 3),
    FINAL_STRIKE("final_strike", 2, Emotion.NEUTRAL, 10, 10),
    SPRINT("sprint", 0, Emotion.HAPPY, 3, 3),
    TRICKSHOT("trickshot", 1, Emotion.HAPPY, 6, 6),
    FRENZY("frenzy", 2, Emotion.HAPPY, 10, 10),
    CRIPPLING_STAB("crippling_stab", 0, Emotion.ANGRY, 3, 3),
    LACERATION("laceration", 1, Emotion.ANGRY, 6, 6),
    TERMINATE("terminate", 2, Emotion.ANGRY, 10, 10),
    DEFENSIVE_RECOVERY("defensive_recovery", 0, Emotion.SAD, 3, 3),
    STABBING_STANCE("stabbing_stance", 1, Emotion.SAD, 6, 6),
    MEMENTO_MORI("memento_mori", 2, Emotion.SAD, 10, 10);

    /** How many there are to choose from at a time (the wheel's three bubbles). */
    public static final int SLOTS = 3;
    private static final FollowUp[] NEUTRAL_SET = {ATTACK_AGAIN, TRIP, FINAL_STRIKE}, HAPPY_SET = {SPRINT, TRICKSHOT, FRENZY},
            ANGRY_SET = {CRIPPLING_STAB, LACERATION, TERMINATE}, SAD_SET = {DEFENSIVE_RECOVERY, STABBING_STANCE, MEMENTO_MORI};

    private final String id;
    private final int slot;
    /** Whose set it is one of: HAPPY's (ECSTATIC's, MANIC's), ANGRY's (ENRAGED's, FURIOUS's), SAD's (DEPRESSED's, MISERABLE's), or NEUTRAL's: everyone else's. */
    private final Emotion set;
    private final int energy, neutralEnergy;

    FollowUp(String id, int slot, Emotion set, int energy, int neutralEnergy) {
        this.id = id;
        this.slot = slot;
        this.set = set;
        this.energy = energy;
        this.neutralEnergy = neutralEnergy;
    }

    public String id() {
        return id;
    }

    /** Which of the wheel's three bubbles is its own (0: up on the left; 1: up on the right; 2: down on the right). */
    public int slot() {
        return slot;
    }

    /** Whose set one that feels that has: HAPPY's, ANGRY's, SAD's, or NEUTRAL's (anything else). */
    private static Emotion setFor(Emotion feels) {
        Emotion family = feels.family();
        return family == Emotion.HAPPY || family == Emotion.ANGRY || family == Emotion.SAD ? family : Emotion.NEUTRAL;
    }

    private static FollowUp[] setOf(Emotion feels) {
        Emotion set = setFor(feels);
        return set == Emotion.HAPPY ? HAPPY_SET : set == Emotion.ANGRY ? ANGRY_SET : set == Emotion.SAD ? SAD_SET : NEUTRAL_SET;
    }

    /** Whose set it is one of (HAPPY, ANGRY, SAD, or NEUTRAL: everyone else's). */
    public Emotion set() {
        return set;
    }

    /** The three there are for one that feels that, in their bubbles' order. */
    public static FollowUp[] of(Emotion feels) {
        return setOf(feels).clone();
    }

    /** The one in that bubble for one that feels that, or null (no such bubble). */
    @Nullable
    public static FollowUp of(Emotion feels, int slot) {
        return slot >= 0 && slot < SLOTS ? setOf(feels)[slot] : null;
    }

    /** Whether it is one of those there are for one that feels that (its own set's). */
    public boolean fits(Emotion feels) {
        for (FollowUp one : setOf(feels)) {
            if (one == this) {
                return true;
            }
        }
        return false;
    }

    /** Whether it is one of that feeling's own (its bubble in that feeling's colours: client/SkillWheelScreen). */
    public boolean ownTo(Emotion feels) {
        return set != Emotion.NEUTRAL && set == feels.family();
    }

    /** The ENERGY it takes from one who feels that (TRIP: 3 while NEUTRAL, 6 feeling anything else). */
    public int energy(Emotion feels) {
        return feels == Emotion.NEUTRAL ? neutralEnergy : energy;
    }

    /** The ENERGY it takes from that one now, as it feels now. */
    public int energy(LivingEntity who) {
        return energy(EmotionUtil.get(who));
    }

    public Component displayName() {
        return Component.translatable("followup." + OmoriMod.MOD_ID + "." + id);
    }

    public Component description() {
        return Component.translatable("followup." + OmoriMod.MOD_ID + "." + id + ".description");
    }

    @Nullable
    public static FollowUp byOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < values().length ? values()[ordinal] : null;
    }

    @Nullable
    public static FollowUp byId(String id) {
        for (FollowUp f : values()) {
            if (f.id.equals(id)) {
                return f;
            }
        }
        return null;
    }
}
