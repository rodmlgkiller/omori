package com.omori.omorimod.friends;

import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.foe.FoeKind;

/**
 * KEL?, AUBREY? and HERO?, what is left of OMORI's friends at PLAYGROUND's end (BLACK SPACE's eighteenth sequence), fought
 * together after their scene (FriendsFight; the user, 2026-12-23: "estos funcionaran como un boss combinado [...] tendran
 * estadisticas dinamicas para enfrentar a un omori de nivel 40").
 * <p>
 * Of OMORI's level 40, whatever its level who comes: their HEART and hits come out of that level's stats in the
 * configurable table each time it is read (OmoriFoe#applyLevel), as the fears'. A fear alone takes 36 to 48 of that
 * OMORI's hits; the three together 90, HERO giving some of them back. Three at once hit more often than a fear, so each
 * hit takes less than its (14 to 24 % of that OMORI's HEART): only what is shown before it comes takes as much (AUBREY's
 * dash; KEL's charged ball, over several bounces). Beaten, the three together give what a fear and a half gives.
 */
public enum FriendKind implements FoeKind {
    //      id              hits  share  Minecraft's
    KEL("friend_kel", 26, 0.07F, 5),
    AUBREY("friend_aubrey", 36, 0.12F, 8),
    HERO("friend_hero", 28, 0.05F, 4);

    /** The OMORI they are for. */
    public static final int LEVEL = 40;
    /** What the three together give each OMORI that beat them. */
    public static final int EXP = 15000, CLAMS = 1500;

    public final String id;
    private final float hits, share, minecraftDamage;

    FriendKind(String id, float hits, float share, float minecraftDamage) {
        this.id = id;
        this.hits = hits;
        this.share = share;
        this.minecraftDamage = minecraftDamage;
    }

    @Override
    public int fewestLevel() {
        return LEVEL;
    }

    @Override
    public int mostLevel() {
        return LEVEL;
    }

    @Override
    public float hits() {
        return hits;
    }

    @Override
    public float share() {
        return share;
    }

    @Override
    public float minecraftDamage() {
        return minecraftDamage;
    }

    /** (Given all at once when the last of them goes: FriendsFight.) */
    @Override
    public int[] gives(Emotion emotion, int level) {
        return new int[]{0, 0};
    }

    @Override
    public int orbs() {
        return 30;
    }
}
