package com.omori.omorimod.tvgirl;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/**
 * A structure TV GIRL'S REMOTE EXECUTOR's STRUCTURE CRACKER cracked for its player (StructureCracker; its menu of hacks
 * keeps at most ExecutorData.MAX_STRUCTURES, the oldest dropped for a new one): its name (the player's to change), the
 * structure's id (minecraft:village_plains...), the world it is in and where (its x and z: a structure is found by its
 * chunk, at no height).
 */
public record CrackedStructure(String name, ResourceLocation id, ResourceKey<Level> dimension, BlockPos pos) {

    /** How long a name can be. */
    public static final int NAME_MAX = 24;

    public static final Codec<CrackedStructure> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("name").forGetter(CrackedStructure::name),
            ResourceLocation.CODEC.fieldOf("id").forGetter(CrackedStructure::id),
            Level.RESOURCE_KEY_CODEC.fieldOf("dimension").forGetter(CrackedStructure::dimension),
            BlockPos.CODEC.fieldOf("pos").forGetter(CrackedStructure::pos)
    ).apply(instance, CrackedStructure::new));

    public static final StreamCodec<ByteBuf, CrackedStructure> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, CrackedStructure::name,
            ResourceLocation.STREAM_CODEC, CrackedStructure::id,
            ResourceKey.streamCodec(Registries.DIMENSION), CrackedStructure::dimension,
            BlockPos.STREAM_CODEC, CrackedStructure::pos,
            CrackedStructure::new);

    public CrackedStructure withName(String name) {
        return new CrackedStructure(name, id, dimension, pos);
    }

    /** Whether that is the same structure (same kind, same place), whatever it is called. */
    public boolean same(CrackedStructure other) {
        return id.equals(other.id) && dimension.equals(other.dimension) && pos.getX() == other.pos.getX() && pos.getZ() == other.pos.getZ();
    }

    /** The name one gets at first: its id's, in words ("village_plains": "Village Plains"). */
    public static String defaultName(ResourceLocation id) {
        StringBuilder name = new StringBuilder();
        for (String word : id.getPath().split("[_/]")) {
            if (!word.isEmpty()) {
                name.append(name.isEmpty() ? "" : " ").append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
            }
        }
        return clean(name.toString());
    }

    /** A name as a player may give it (EntranceFlag.clean), at most NAME_MAX letters. */
    public static String clean(String name) {
        return EntranceFlag.clean(name, NAME_MAX);
    }
}
