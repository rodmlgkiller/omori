package com.omori.omorimod.foe.book;

import com.omori.omorimod.OmoriMod;
import net.minecraft.network.chat.Component;

/**
 * A number of an enemy's that can be set (omori-foes.toml): nearly all of them how many times what it comes with. Each
 * enemy has its own, and the bosses, and all the rest, one for all of them besides: the two together are what counts
 * (foe/book/FoeRules).
 */
public enum FoeStat {
    /** Its HEART. */
    HEART("heart", 1, 0.05, 100),
    /** What its blows take. */
    DAMAGE("damage", 1, 0, 50),
    /** The part of each hit on it that it does not feel (0.25: a quarter; under 0, more than the hit). */
    DEFENSE("defense", 0, -1, 0.95),
    /** How fast it goes; how far off it sees anyone. */
    SPEED("speed", 1, 0, 4),
    SIGHT("sight", 1, 0, 4),
    /** How long it waits from one thing it does to the next; how long it is seen coming. */
    WAITS("waits", 1, 0.1, 20),
    WARNINGS("warnings", 1, 0, 10),
    /** What it gives an OMORI, beaten. */
    EXP("exp", 1, 0, 1000),
    CLAMS("clams", 1, 0, 1000),
    /** How often it comes out, among those that come out where it does (0: never). */
    OFTEN("often", 1, 0, 50),
    /** On a player who is no OMORI: what its blows take besides; what theirs take of it; Minecraft's experience it gives. */
    OTHERS_DAMAGE("others.damage", 1, 0, 100),
    OTHERS_HITS("others.hits", 1, 0, 100),
    OTHERS_XP("others.xp", 1, 0, 1000);

    /** In the file (under the enemy's own), and in the texts. */
    public final String key;
    public final double comes, least, most;

    FoeStat(String key, double comes, double least, double most) {
        this.key = key;
        this.comes = comes;
        this.least = least;
        this.most = most;
    }

    /** Whether it is about those who are no OMORI. */
    public boolean others() {
        return key.startsWith("others.");
    }

    public double within(double value) {
        return Math.round(Math.clamp(value, least, most) * 1000) / 1000.0;
    }

    /** Two of them together: one of all its kind's, and its own (no more, nor less, than either could be set to). */
    double with(double other, double own) {
        return Math.clamp(this == DEFENSE ? 1 - (1 - other) * (1 - own) : other * own, least, most);
    }

    public Component title() {
        return Component.translatable("foes." + OmoriMod.MOD_ID + ".stat." + key);
    }

    public Component about() {
        return Component.translatable("foes." + OmoriMod.MOD_ID + ".stat." + key + ".about");
    }
}
