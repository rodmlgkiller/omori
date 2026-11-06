package com.omori.omorimod.headspace;

import javax.annotation.Nullable;
import java.util.List;

/**
 * OMORI's fears around the stump (events 'Fear' / 'Fear Subside'): going in, the screen darkens and the fear's
 * picture closes in (dark_overlay to 235, the picture from 150% to 65% over 450 frames) and its music plays. Here it
 * grows with how far in the player is, and at its fullest it stops the player there, a wall it can go no further than
 * while afraid ("You are afraid of ..."; in the Vast Forest: Headspace.overcome, not elsewhere);
 * the spiders' too, before their web on the way to the Lost Forest.
 *
 * @param x0    the first tile column of the way in
 * @param x1    the last one
 * @param start the tile row (from the top) where it starts, going up the map
 * @param full  the tile row where it is at its fullest
 */
public record HsFear(int map, int x0, int x1, float start, float full, boolean stops, Kind kind) {

    public enum Kind {
        /** NORTH COAST (map 90): drowning, fear_hair, XX_GENERAL message_202. */
        DROWNING,
        /** The ladder past the stump (map 117): heights, fear_hands_effect, message_200. */
        HEIGHTS,
        /** The spider web (map 152): spiders, fear_spiders_effect, message_201. */
        SPIDERS
    }

    public static final List<HsFear> ALL = List.of(
            new HsFear(90, 0, 20, 14, 9.5F, true, Kind.DROWNING),
            new HsFear(117, 31, 35, 36, 31.5F, true, Kind.HEIGHTS),
            // The ladder up to KITE KID's pinwheels (map 99, events 4 and 5).
            new HsFear(99, 76, 81, 13, 10.5F, true, Kind.HEIGHTS),
            // (At its fullest a little way before its web: all of it seen from there, near enough to cut it once not afraid.)
            new HsFear(152, 10, 13, 15, 11.9F, true, Kind.SPIDERS));

    /** How afraid (0..1) at tile position (x, y) of the map (tiles, fractional). */
    public float at(float x, float y) {
        if (x < x0 || x >= x1 + 1 || y >= start) {
            return 0;
        }
        return Math.min(1, (start - y) / (start - full));
    }

    /** The fear the player is in on that map, if any. */
    @Nullable
    public static HsFear in(int map, float x, float y) {
        for (HsFear fear : ALL) {
            if (fear.map == map && fear.at(x, y) > 0) {
                return fear;
            }
        }
        return null;
    }
}
