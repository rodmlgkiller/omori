package com.omori.omorimod.followup;

import com.omori.omorimod.OmoriMod;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;

/**
 * OMORI's follow-ups: what its ENERGY (battle/OmoriBattle) is spent on, as OMORI's own follow-ups after an attack are
 * (its bubbles: ATTACK AGAIN, TRIP, RELEASE ENERGY; Skills.json 46 to 53, their {@code <EnergyCost>}). Here (the user's)
 * TV GIRL remakes them out of what THE ABYSS's red sphere held ({@link FollowUps}): three of them, chosen with OMORI's
 * other skills (client/SkillWheelScreen, their bubbles), for 3, 6 and 10 ENERGY, which they take when they happen.
 * Which three depends on what OMORI feels; these are NEUTRAL's (the others': the user's, later).
 * <ul>
 * <li>ATTACK AGAIN: OMORI's next knife hit on someone is followed by two more cuts, quickly (OMORI's ATTACK AGAIN at its
 * best: twice (ATK x 2 + LUCK) - DEF).</li>
 * <li>TRIP: for five seconds, whoever comes within four blocks is run at and shoved over, thrown four blocks (OMORI's
 * TRIP at its best: (ATK + LUCK) - DEF, a stage sadder, its SPEED greatly down); a player is down until it has got
 * up again.</li>
 * <li>FINAL STRIKE (in RELEASE ENERGY's place): OMORI's next knife hit on someone is followed by FINAL STRIKE's cuts on
 * it, half as much again, neither of them moving meanwhile, OMORI unhurt; its last cut throws it four blocks.</li>
 * </ul>
 */
public enum FollowUp {
    ATTACK_AGAIN("attack_again", 3),
    TRIP("trip", 6),
    FINAL_STRIKE("final_strike", 10);

    private final String id;
    private final int energy;

    FollowUp(String id, int energy) {
        this.id = id;
        this.energy = energy;
    }

    public String id() {
        return id;
    }

    /** The ENERGY it takes. */
    public int energy() {
        return energy;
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
