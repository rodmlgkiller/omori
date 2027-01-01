package com.omori.omorimod.balance;

/**
 * What a player comes to with a weapon and armor, as Minecraft reckons it (balance/Loadout says of which).
 *
 * @param damage     a whole hit with its weapon (its attack damage)
 * @param sharpness  what its weapon's enchantments (Sharpness) add to each
 * @param swings     how many whole hits a second (its attack speed)
 * @param armor      its armor points
 * @param toughness  ...and their toughness
 * @param protection the levels of Protection on all of it together (twenty count at the most)
 * @param health     its health (20, but for what some mods' armor gives)
 */
public record Gear(double damage, double sharpness, double swings, double armor, double toughness, double protection, double health) {

    /** Its numbers, one by one: what each is called where it is written by hand (omori-balance.toml), and how far it goes. */
    public enum Stat {
        DAMAGE("damage", 0.1, 100000), SHARPNESS("enchantments", 0, 100000), SWINGS("attackSpeed", 0.05, 20), ARMOR("armor", 0, 1000),
        TOUGHNESS("toughness", 0, 1000), PROTECTION("protection", 0, 20), HEALTH("health", 1, 100000);

        public final String id;
        public final double least, most;

        Stat(String id, double least, double most) {
            this.id = id;
            this.least = least;
            this.most = most;
        }

        /** As much of that as can be, to the thousandth. */
        public double within(double value) {
            return Math.round(Math.clamp(value, least, most) * 1000) / 1000.0;
        }
    }

    public double get(Stat stat) {
        return switch (stat) {
            case DAMAGE -> damage;
            case SHARPNESS -> sharpness;
            case SWINGS -> swings;
            case ARMOR -> armor;
            case TOUGHNESS -> toughness;
            case PROTECTION -> protection;
            case HEALTH -> health;
        };
    }

    public Gear with(Stat stat, double value) {
        return new Gear(stat == Stat.DAMAGE ? value : damage, stat == Stat.SHARPNESS ? value : sharpness, stat == Stat.SWINGS ? value : swings,
                stat == Stat.ARMOR ? value : armor, stat == Stat.TOUGHNESS ? value : toughness, stat == Stat.PROTECTION ? value : protection,
                stat == Stat.HEALTH ? value : health);
    }

    /** What is left of a hit once its armor and its Protection have had their say (Minecraft's CombatRules; of any armor, no more than twenty points). */
    public double takes(double hit) {
        double points = Math.min(20, Math.max(armor - hit / (2 + toughness / 4), armor * 0.2));
        return hit * (1 - points / 25) * (1 - Math.clamp(protection, 0, 20) / 25);
    }
}
