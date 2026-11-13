package com.omori.omorimod.popup;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * OMORI damage props: which numbers (or the MISS... text) pop up. The first four match the digit rows in combat.png;
 * HP_CRITICAL is HP damage from a critical hit, in a deeper red (textures/crit_digits.png); HP_WEAK is HP damage from a
 * cut its player did not time (the follow-up FINAL STRIKE's: followup/StrikeTiming), in grey (textures/grey_digits.png).
 */
public enum Popup {
    HP_DAMAGE,
    HP_HEAL,
    JUICE_DAMAGE,
    JUICE_HEAL,
    MISS,
    HP_CRITICAL,
    HP_WEAK;

    public static final StreamCodec<ByteBuf, Popup> STREAM_CODEC = ByteBufCodecs.idMapper(i -> values()[i], Popup::ordinal);

    /** Health is a float: show whole numbers, and never 0 for something that did change. */
    public static int displayAmount(float amount) {
        return amount <= 0 ? 0 : Math.max(1, Math.round(amount));
    }
}
