package com.omori.omorimod.tvgirl;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.omori.omorimod.whitespace.ReturnPoint;
import net.minecraft.world.level.GameType;

/**
 * Where a player watching someone else on TV GIRL's TV stood, the way it looked, its game mode (TvStream: its body goes
 * along with whoever it watches meanwhile, unseen), to come back to as it was ({@link #NONE}: it isn't away).
 */
public record TvHome(ReturnPoint at, GameType mode) {

    public static final TvHome NONE = new TvHome(ReturnPoint.NONE, GameType.SURVIVAL);

    public static final Codec<TvHome> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ReturnPoint.CODEC.fieldOf("at").forGetter(TvHome::at),
            Codec.STRING.xmap(GameType::byName, GameType::getName).fieldOf("mode").forGetter(TvHome::mode)
    ).apply(instance, TvHome::new));

    public boolean known() {
        return at.known();
    }
}
