package com.omori.omorimod.blackspace;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * A player's way through BLACK SPACE, as OMORI keeps it: whether it took the BLACK KEY lying in the room (map 264's
 * event 39), whether it holds a BLACK KEY now (switch 1626), the next of the sequences its doors lead to (variable
 * 1068), which of the room's doors it has gone through (they are gone for it), the sequences whose BLACK KEY it found,
 * and whether it cut MEWO open in CAT DISSECTION (switch 410: for good).
 */
public record BlackSpaceProgress(boolean roomKeyTaken, boolean hasKey, int next, int usedDoors, int keysFound, boolean mewoCut) {

    public static final BlackSpaceProgress NEW = new BlackSpaceProgress(false, false, 0, 0, 0, false);

    public static final Codec<BlackSpaceProgress> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("roomKeyTaken", false).forGetter(BlackSpaceProgress::roomKeyTaken),
            Codec.BOOL.optionalFieldOf("hasKey", false).forGetter(BlackSpaceProgress::hasKey),
            Codec.INT.optionalFieldOf("next", 0).forGetter(BlackSpaceProgress::next),
            Codec.INT.optionalFieldOf("usedDoors", 0).forGetter(BlackSpaceProgress::usedDoors),
            Codec.INT.optionalFieldOf("keysFound", 0).forGetter(BlackSpaceProgress::keysFound),
            Codec.BOOL.optionalFieldOf("mewoCut", false).forGetter(BlackSpaceProgress::mewoCut)
    ).apply(instance, BlackSpaceProgress::new));

    public static final StreamCodec<ByteBuf, BlackSpaceProgress> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, BlackSpaceProgress::roomKeyTaken,
            ByteBufCodecs.BOOL, BlackSpaceProgress::hasKey,
            ByteBufCodecs.VAR_INT, BlackSpaceProgress::next,
            ByteBufCodecs.VAR_INT, BlackSpaceProgress::usedDoors,
            ByteBufCodecs.VAR_INT, BlackSpaceProgress::keysFound,
            ByteBufCodecs.BOOL, BlackSpaceProgress::mewoCut,
            BlackSpaceProgress::new);

    public boolean doorUsed(int door) {
        return (usedDoors & 1 << door) != 0;
    }

    public boolean keyFound(int sequence) {
        return (keysFound & 1 << sequence) != 0;
    }

    /** The room's BLACK KEY taken: one held. */
    public BlackSpaceProgress withRoomKey() {
        return new BlackSpaceProgress(true, true, next, usedDoors, keysFound, mewoCut);
    }

    /** A sequence's BLACK KEY found: one held. */
    public BlackSpaceProgress withKeyFound(int sequence) {
        return new BlackSpaceProgress(roomKeyTaken, true, next, usedDoors, keysFound | 1 << sequence, mewoCut);
    }

    /** Given a BLACK KEY back (stuck without one: see BlackSpace.roomKeyShown). */
    public BlackSpaceProgress withKey() {
        return new BlackSpaceProgress(true, true, next, usedDoors, keysFound, mewoCut);
    }

    /** MEWO cut open (for good: CAT DISSECTION shows her so from then on, its BUTLER says so). */
    public BlackSpaceProgress withMewoCut() {
        return new BlackSpaceProgress(roomKeyTaken, hasKey, next, usedDoors, keysFound, true);
    }
}
