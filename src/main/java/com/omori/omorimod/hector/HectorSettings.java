package com.omori.omorimod.hector;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * What HECTOR (KEL's pet rock, in OMORI's IMPORTANT things: see Hector) tells OMORI: when someone is near, when someone is
 * watching; each chosen by the player (OMORI menu, POCKET, IMPORTANT, HECTOR).
 */
public record HectorSettings(boolean near, boolean watching) {

    public static final HectorSettings DEFAULT = new HectorSettings(true, true);

    public static final Codec<HectorSettings> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("Near", true).forGetter(HectorSettings::near),
            Codec.BOOL.optionalFieldOf("Watching", true).forGetter(HectorSettings::watching)
    ).apply(instance, HectorSettings::new));

    public static final StreamCodec<ByteBuf, HectorSettings> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, HectorSettings::near, ByteBufCodecs.BOOL, HectorSettings::watching, HectorSettings::new);

    public HectorSettings withNear(boolean on) {
        return new HectorSettings(on, watching);
    }

    public HectorSettings withWatching(boolean on) {
        return new HectorSettings(near, on);
    }
}
