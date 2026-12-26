package com.omori.omorimod.whitespace;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * A player's story in WHITE SPACE, as OMORI keeps it at the start of the game: whether it has seen the first
 * arrival (map 999's first page), which of the room's things it has looked at (LAPTOP, MEWO, TISSUE BOX, SKETCHBOOK:
 * map 87's variable 101), whether the SHINY KNIFE has fallen and been found, where MEWO's lines are up to, and whether it has
 * gone out by the WHITE DOOR (its scene can be skipped from then on).
 */
public record WhiteSpaceProgress(boolean introSeen, int looked, boolean knifeFallen, boolean knifeFound, int meows,
        boolean leftByDoor) {

    public static final WhiteSpaceProgress NEW = new WhiteSpaceProgress(false, 0, false, false, 0, false);

    /** OMORI drops the knife once four things have been looked at. */
    public static final int THINGS_TO_LOOK_AT = 4;

    public static final Codec<WhiteSpaceProgress> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("introSeen", false).forGetter(WhiteSpaceProgress::introSeen),
            Codec.INT.optionalFieldOf("looked", 0).forGetter(WhiteSpaceProgress::looked),
            Codec.BOOL.optionalFieldOf("knifeFallen", false).forGetter(WhiteSpaceProgress::knifeFallen),
            Codec.BOOL.optionalFieldOf("knifeFound", false).forGetter(WhiteSpaceProgress::knifeFound),
            Codec.INT.optionalFieldOf("meows", 0).forGetter(WhiteSpaceProgress::meows),
            Codec.BOOL.optionalFieldOf("leftByDoor", false).forGetter(WhiteSpaceProgress::leftByDoor)
    ).apply(instance, WhiteSpaceProgress::new));

    public WhiteSpaceProgress withIntroSeen() {
        return new WhiteSpaceProgress(true, looked, knifeFallen, knifeFound, meows, leftByDoor);
    }

    public WhiteSpaceProgress withLeftByDoor() {
        return new WhiteSpaceProgress(introSeen, looked, knifeFallen, knifeFound, meows, true);
    }

    public boolean hasLookedAt(WhiteSpaceObject object) {
        return (looked & 1 << object.ordinal()) != 0;
    }

    public WhiteSpaceProgress withLookedAt(WhiteSpaceObject object) {
        return new WhiteSpaceProgress(introSeen, looked | 1 << object.ordinal(), knifeFallen, knifeFound, meows, leftByDoor);
    }

    public int lookedCount() {
        return Integer.bitCount(looked);
    }

    public WhiteSpaceProgress withKnifeFallen() {
        return new WhiteSpaceProgress(introSeen, looked, true, knifeFound, meows, leftByDoor);
    }

    public WhiteSpaceProgress withKnifeFound() {
        return new WhiteSpaceProgress(introSeen, looked, true, true, meows, leftByDoor);
    }

    public WhiteSpaceProgress withNextMeow() {
        return new WhiteSpaceProgress(introSeen, looked, knifeFallen, knifeFound, meows + 1, leftByDoor);
    }
}
