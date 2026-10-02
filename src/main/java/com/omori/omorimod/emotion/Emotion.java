package com.omori.omorimod.emotion;

import com.mojang.serialization.Codec;
import com.omori.omorimod.OmoriMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** OMORI emotions. Every emotion except NEUTRAL belongs to a family (its tier-1 emotion) and has a tier from 1 to 3. */
public enum Emotion implements StringRepresentable {
    NEUTRAL("neutral", 0),
    HAPPY("happy", 1),
    ECSTATIC("ecstatic", 2),
    MANIC("manic", 3),
    SAD("sad", 1),
    DEPRESSED("depressed", 2),
    MISERABLE("miserable", 3),
    ANGRY("angry", 1),
    ENRAGED("enraged", 2),
    FURIOUS("furious", 3),
    AFRAID("afraid", 1),
    STRESSED_OUT("stressed_out", 2);

    public static final Codec<Emotion> CODEC = StringRepresentable.fromEnum(Emotion::values);
    public static final StreamCodec<ByteBuf, Emotion> STREAM_CODEC =
            ByteBufCodecs.idMapper(i -> values()[i], Emotion::ordinal);
    public static final List<String> IDS = Arrays.stream(values()).map(Emotion::id).toList();

    private final String id;
    private final int tier;

    Emotion(String id, int tier) {
        this.id = id;
        this.tier = tier;
    }

    public String id() {
        return id;
    }

    /** 0 for NEUTRAL, otherwise 1 (happy/sad/angry/afraid) to 3 (manic/miserable/furious). */
    public int tier() {
        return tier;
    }

    /** The tier-1 emotion of this family (HAPPY for MANIC, AFRAID for STRESSED_OUT...); NEUTRAL for NEUTRAL. */
    public Emotion family() {
        return switch (this) {
            case NEUTRAL -> NEUTRAL;
            case HAPPY, ECSTATIC, MANIC -> HAPPY;
            case SAD, DEPRESSED, MISERABLE -> SAD;
            case ANGRY, ENRAGED, FURIOUS -> ANGRY;
            case AFRAID, STRESSED_OUT -> AFRAID;
        };
    }

    public Component displayName() {
        return Component.translatable("emotion." + OmoriMod.MOD_ID + "." + id);
    }

    public static Optional<Emotion> byId(String id) {
        return Arrays.stream(values()).filter(e -> e.id.equals(id)).findFirst();
    }

    @Override
    public String getSerializedName() {
        return id;
    }
}
