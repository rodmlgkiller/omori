package com.omori.omorimod.tvgirl;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * One of a player's world entrances (TV GIRL's REMOTE EXECUTOR, WORLD ENTRANCE MANIPULATOR): a flag set down on the
 * ground somewhere outside OMORI's places, its name, where it stands (the flag's own block, on top of the ground). The
 * playground's way out can take the player there instead of the world's spawn (headspace/ForestStory.leave).
 */
public record EntranceFlag(String name, ResourceKey<Level> dimension, BlockPos pos) {

    /** How long a name can be. */
    public static final int NAME_MAX = 20;

    public static final Codec<EntranceFlag> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("name").forGetter(EntranceFlag::name),
            Level.RESOURCE_KEY_CODEC.fieldOf("dimension").forGetter(EntranceFlag::dimension),
            BlockPos.CODEC.fieldOf("pos").forGetter(EntranceFlag::pos)
    ).apply(instance, EntranceFlag::new));

    public static final StreamCodec<ByteBuf, EntranceFlag> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, EntranceFlag::name,
            ResourceKey.streamCodec(Registries.DIMENSION), EntranceFlag::dimension,
            BlockPos.STREAM_CODEC, EntranceFlag::pos,
            EntranceFlag::new);

    public EntranceFlag withName(String name) {
        return new EntranceFlag(name, dimension, pos);
    }

    /** A name as a player may give it: no formatting codes, no line breaks, trimmed, at most NAME_MAX letters. */
    public static String clean(String name) {
        return clean(name, NAME_MAX);
    }

    /** ...at most {@code max} letters. */
    public static String clean(String name, int max) {
        String clean = name.replaceAll("[\\u00A7\\r\\n\\t]", "").strip();
        return clean.length() > max ? clean.substring(0, max).strip() : clean;
    }
}
