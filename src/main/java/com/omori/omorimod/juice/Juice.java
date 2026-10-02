package com.omori.omorimod.juice;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** A player's JUICE (OMORI's skill points). Independent from hunger. Immutable: change it with {@link JuiceUtil}. */
public record Juice(int current, int max) {

    public static final int DEFAULT_MAX = 20;
    public static final Juice DEFAULT = new Juice(DEFAULT_MAX, DEFAULT_MAX);

    public static final Codec<Juice> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("current").forGetter(Juice::current),
            Codec.INT.fieldOf("max").forGetter(Juice::max)
    ).apply(instance, Juice::new));

    public static final StreamCodec<ByteBuf, Juice> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Juice::current,
            ByteBufCodecs.VAR_INT, Juice::max,
            Juice::new);

    public Juice {
        max = Math.max(1, max);
        current = Math.clamp(current, 0, max);
    }

    public Juice withCurrent(int newCurrent) {
        return new Juice(newCurrent, max);
    }

    /** Changing the maximum keeps the current value (clamped to the new maximum). */
    public Juice withMax(int newMax) {
        return new Juice(current, newMax);
    }

    public Juice refilled() {
        return new Juice(max, max);
    }

    public float ratio() {
        return (float) current / max;
    }
}
