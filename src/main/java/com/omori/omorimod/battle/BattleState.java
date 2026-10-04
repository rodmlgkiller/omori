package com.omori.omorimod.battle;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * An omori player's "battle" (see {@link OmoriBattle}): whether it is in combat, its ENERGY (0-10, like OMORI's party
 * ENERGY) and whether SALES TAG's discount is still there for this combat.
 */
public record BattleState(boolean inCombat, int energy, boolean discountReady) {

    public static final int MAX_ENERGY = 10;
    /** Out of combat; SALES TAG's discount waits for the next skill. */
    public static final BattleState NONE = new BattleState(false, 0, true);

    public static final StreamCodec<ByteBuf, BattleState> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, BattleState::inCombat,
            ByteBufCodecs.VAR_INT, BattleState::energy,
            ByteBufCodecs.BOOL, BattleState::discountReady,
            BattleState::new);

    public BattleState withEnergy(int value) {
        return new BattleState(inCombat, Math.clamp(value, 0, MAX_ENERGY), discountReady);
    }

    public BattleState withDiscountReady(boolean value) {
        return new BattleState(inCombat, energy, value);
    }
}
