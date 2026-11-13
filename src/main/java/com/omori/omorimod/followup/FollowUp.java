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
 * exclusivamente costara 3 de energia y no 6"). Which three depends on what OMORI feels; these are NEUTRAL's (the
 * others': the user's, later).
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
 */
public enum FollowUp {
    ATTACK_AGAIN("attack_again", 3, 3),
    TRIP("trip", 6, 3),
    FINAL_STRIKE("final_strike", 10, 10);

    private final String id;
    private final int energy, neutralEnergy;

    FollowUp(String id, int energy, int neutralEnergy) {
        this.id = id;
        this.energy = energy;
        this.neutralEnergy = neutralEnergy;
    }

    public String id() {
        return id;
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
