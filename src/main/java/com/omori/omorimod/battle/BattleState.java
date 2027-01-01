package com.omori.omorimod.battle;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * An omori player's "battle" (see {@link OmoriBattle}): whether it is in combat, its ENERGY (0-10, like OMORI's party
 * ENERGY), whether SALES TAG's discount is still there for this combat, and whether any of the mod's own is in it
 * (stats/AsItComes: its skills then cost the share of its JUICE they cost with the tables as they come).
 */
public record BattleState(boolean inCombat, int energy, boolean discountReady, boolean own) {

    public static final int MAX_ENERGY = 10;
    /** Out of combat; SALES TAG's discount waits for the next skill. */
    public static final BattleState NONE = new BattleState(false, 0, true, false);

    public static final StreamCodec<ByteBuf, BattleState> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, BattleState::inCombat,
            ByteBufCodecs.VAR_INT, BattleState::energy,
            ByteBufCodecs.BOOL, BattleState::discountReady,
            ByteBufCodecs.BOOL, BattleState::own,
            BattleState::new);

    public BattleState withEnergy(int value) {
        return new BattleState(inCombat, Math.clamp(value, 0, MAX_ENERGY), discountReady, own);
    }

    public BattleState withDiscountReady(boolean value) {
        return new BattleState(inCombat, energy, value, own);
    }

    public BattleState withOwn(boolean value) {
        return new BattleState(inCombat, energy, discountReady, value);
    }
}
