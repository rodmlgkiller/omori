package com.omori.omorimod.balance;

/**
 * What a player comes to with a weapon and armor, as Minecraft reckons it (balance/Loadout says of which).
 *
 * @param damage     a whole hit with its weapon (its attack damage)
 * @param sharpness  what its weapon's Sharpness adds to each
 * @param swings     how many whole hits a second (its attack speed)
 * @param armor      its armor points
 * @param toughness  ...and their toughness
 * @param protection the levels of Protection on all of it together (twenty count at the most)
 * @param health     its health (20, but for what some mods' armor gives)
 */
public record Gear(double damage, double sharpness, double swings, double armor, double toughness, double protection, double health) {

    /** What is left of a hit once its armor and its Protection have had their say (Minecraft's CombatRules). */
    public double takes(double hit) {
        double points = Math.max(Math.min(armor - hit / (2 + toughness / 4), 20), armor * 0.2);
        return hit * (1 - points / 25) * (1 - Math.clamp(protection, 0, 20) / 25);
    }
}
