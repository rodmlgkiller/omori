package com.omori.omorimod.charm;

import java.util.EnumSet;
import java.util.Set;

/**
 * An OMORI CHARM: equipment that changes the wearer's stats (values from omori.fandom.com/wiki/Category:CHARMS and
 * OmoriSource Armors.json), and sometimes does more (see {@link CharmEffect}).
 *
 * @param heartFactor  multiplies HEART after the flat bonuses (CONTRACT: 0.2 = -80%)
 * @param expMultiplier OMORI EXP gained from vanilla experience is multiplied by this
 * @param energyStats  stats that grow with the battle ENERGY (5-LEAF CLOVER, FOX TAIL...), added to the flat ones;
 *                     null for most charms
 */
public record Charm(String id, String name, String description, String effect,
                    int heart, int juice, int attack, int defense, int speed, int luck, int hit,
                    double heartFactor, double juiceFactor, double expMultiplier,
                    Set<CharmEffect> effects, EnergyStats energyStats) {

    /** OMORI's "Custom Parameters" of the ENERGY charms: ATTACK, DEFENSE, SPEED and LUCK for a given ENERGY (0-10). */
    @FunctionalInterface
    public interface EnergyStats {
        int[] at(int energy);
    }

    public boolean has(CharmEffect charmEffect) {
        return effects.contains(charmEffect);
    }

    /** ATTACK, DEFENSE, SPEED and LUCK this charm adds at {@code energy}, besides its flat stats. */
    public int[] energyBonus(int energy) {
        return energyStats == null ? new int[4] : energyStats.at(energy);
    }

    static Builder builder(String id, String name, String description, String effect) {
        return new Builder(id, name, description, effect);
    }

    static final class Builder {
        private final String id, name, description, effect;
        private int heart, juice, attack, defense, speed, luck, hit;
        private double heartFactor = 1, juiceFactor = 1, expMultiplier = 1;
        private final Set<CharmEffect> effects = EnumSet.noneOf(CharmEffect.class);
        private EnergyStats energyStats;

        private Builder(String id, String name, String description, String effect) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.effect = effect;
        }

        Builder heart(int value) { heart = value; return this; }
        Builder juice(int value) { juice = value; return this; }
        Builder attack(int value) { attack = value; return this; }
        Builder defense(int value) { defense = value; return this; }
        Builder speed(int value) { speed = value; return this; }
        Builder luck(int value) { luck = value; return this; }
        Builder hit(int value) { hit = value; return this; }
        Builder heartFactor(double value) { heartFactor = value; return this; }
        Builder juiceFactor(double value) { juiceFactor = value; return this; }
        Builder exp(double value) { expMultiplier = value; return this; }
        Builder effect(CharmEffect value) { effects.add(value); return this; }
        Builder energy(EnergyStats value) { energyStats = value; return this; }

        /** HEART, JUICE, ATTACK, DEFENSE, SPEED, LUCK and HIT at once. */
        Builder all(int heart, int juice, int attack, int defense, int speed, int luck, int hit) {
            this.heart = heart;
            this.juice = juice;
            this.attack = attack;
            this.defense = defense;
            this.speed = speed;
            this.luck = luck;
            this.hit = hit;
            return this;
        }

        Charm build() {
            return new Charm(id, name, description, effect, heart, juice, attack, defense, speed, luck, hit,
                    heartFactor, juiceFactor, expMultiplier, Set.copyOf(effects), energyStats);
        }
    }
}
