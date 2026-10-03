package com.omori.omorimod.charm;

/**
 * An OMORI CHARM: equipment that changes the wearer's stats (values from omori.fandom.com/wiki/Category:CHARMS).
 * Charms whose stats grow with ENERGY in OMORI use their base value (there is no ENERGY yet); "starts battle HAPPY"
 * and similar battle-start effects are only described for now.
 *
 * @param heartFactor  multiplies HEART after the flat bonuses (CONTRACT: 0.2 = -80%)
 * @param expMultiplier OMORI EXP gained from vanilla experience is multiplied by this
 */
public record Charm(String id, String name, String description, String effect,
                    int heart, int juice, int attack, int defense, int speed, int luck, int hit,
                    double heartFactor, double juiceFactor, double expMultiplier) {

    static Builder builder(String id, String name, String description, String effect) {
        return new Builder(id, name, description, effect);
    }

    static final class Builder {
        private final String id, name, description, effect;
        private int heart, juice, attack, defense, speed, luck, hit;
        private double heartFactor = 1, juiceFactor = 1, expMultiplier = 1;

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
                    heartFactor, juiceFactor, expMultiplier);
        }
    }
}
