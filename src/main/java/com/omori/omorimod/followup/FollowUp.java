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
 * feels nothing, a set for one that is HAPPY, ECSTATIC or MANIC (the others': the user's, later; until then, NEUTRAL's).
 * <p>
 * NEUTRAL's:
 * <ul>
 * <li>ATTACK AGAIN: OMORI's next knife hit on someone is followed by two more cuts, quickly (OMORI's ATTACK AGAIN at its
 * best: twice (ATK x 2 + LUCK) - DEF).</li>
 * <li>TRIP: for five seconds, whoever comes within four blocks is run at and shoved over, thrown seven blocks (OMORI's
 * TRIP at its best: (ATK + LUCK) - DEF, a stage sadder, its SPEED greatly down); a player is down until it has got
 * up again.</li>
 * <li>FINAL STRIKE (in RELEASE ENERGY's place): OMORI's next knife hit on someone is followed by FINAL STRIKE's cuts on
 * it, half as much again, neither of them moving meanwhile, OMORI unhurt; its last cut throws it four blocks. Each cut
 * is its player's to time, a click as its mark is in the middle of a bar ({@link StrikeTiming}, client/StrikeBar): timed,
 * it deals a quarter more; mistimed, a fifth, never critical, shown in grey.</li>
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
 */
public enum FollowUp {
    ATTACK_AGAIN("attack_again", 0, false, 3, 3),
    TRIP("trip", 1, false, 6, 3),
    FINAL_STRIKE("final_strike", 2, false, 10, 10),
    SPRINT("sprint", 0, true, 3, 3),
    TRICKSHOT("trickshot", 1, true, 6, 6),
    FRENZY("frenzy", 2, true, 10, 10);

    /** How many there are to choose from at a time (the wheel's three bubbles). */
    public static final int SLOTS = 3;
    private static final FollowUp[] NEUTRAL_SET = {ATTACK_AGAIN, TRIP, FINAL_STRIKE}, HAPPY_SET = {SPRINT, TRICKSHOT, FRENZY};

    private final String id;
    private final int slot;
    private final boolean happy;
    private final int energy, neutralEnergy;

    FollowUp(String id, int slot, boolean happy, int energy, int neutralEnergy) {
        this.id = id;
        this.slot = slot;
        this.happy = happy;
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

    /** The three there are for one that feels that, in their bubbles' order. */
    public static FollowUp[] of(Emotion feels) {
        return (feels.family() == Emotion.HAPPY ? HAPPY_SET : NEUTRAL_SET).clone();
    }

    /** The one in that bubble for one that feels that, or null (no such bubble). */
    @Nullable
    public static FollowUp of(Emotion feels, int slot) {
        return slot >= 0 && slot < SLOTS ? (feels.family() == Emotion.HAPPY ? HAPPY_SET : NEUTRAL_SET)[slot] : null;
    }

    /** Whether it is one of those there are for one that feels that. */
    public boolean fits(Emotion feels) {
        return happy == (feels.family() == Emotion.HAPPY);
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
