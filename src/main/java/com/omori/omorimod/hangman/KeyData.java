package com.omori.omorimod.hangman;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.List;

/**
 * The HANGMAN KEYS an omori player has collected, in the order it found them (OMORI's $gameParty._blackLetters), and
 * whether its HANGMAN went "inert" after failing (OMORI's switch 45: all 26 KEYS taken, the game crashed once).
 */
public record KeyData(List<String> letters, boolean inert) {

    public static final KeyData EMPTY = new KeyData(List.of(), false);

    public static final Codec<KeyData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.listOf().optionalFieldOf("letters", List.of()).forGetter(KeyData::letters),
            Codec.BOOL.optionalFieldOf("inert", false).forGetter(KeyData::inert)
    ).apply(instance, KeyData::new));

    public static final StreamCodec<ByteBuf, KeyData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), KeyData::letters,
            ByteBufCodecs.BOOL, KeyData::inert,
            KeyData::new);

    public KeyData {
        letters = List.copyOf(letters);
    }

    public boolean has(char letter) {
        return letters.contains(String.valueOf(letter));
    }

    public KeyData with(char letter) {
        if (has(letter)) {
            return this;
        }
        List<String> list = new ArrayList<>(letters);
        list.add(String.valueOf(letter));
        return new KeyData(list, inert);
    }

    public KeyData without(char letter) {
        List<String> list = new ArrayList<>(letters);
        list.remove(String.valueOf(letter));
        return new KeyData(list, inert);
    }

    public KeyData withInert(boolean value) {
        return new KeyData(letters, value);
    }
}
