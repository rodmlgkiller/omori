package com.omori.omorimod.tvgirl;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A player's TV GIRL'S REMOTE EXECUTOR (ModAttachments.TV_GIRL; the thing itself is in its POCKET's IMPORTANT things):
 * whether it is equipped (its Minecraft item in the last hotbar slot, held there: RemoteExecutor), whether TV GIRL has
 * talked the player through it (before that it can't be used), the world entrances set down with it (at most
 * {@link #MAX_FLAGS}), the block BLOCK SCANNER is looking for now (none: off; not kept: off again on a new login) and the
 * structures STRUCTURE CRACKER cracked (at most {@link #MAX_STRUCTURES}, the oldest first).
 */
public record ExecutorData(boolean equipped, boolean talked, List<EntranceFlag> flags, Optional<ResourceLocation> scan,
                           List<CrackedStructure> structures) {

    public static final int MAX_FLAGS = 3, MAX_STRUCTURES = 10;
    public static final ExecutorData EMPTY = new ExecutorData(false, false, List.of(), Optional.empty(), List.of());

    public static final Codec<ExecutorData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("equipped", false).forGetter(ExecutorData::equipped),
            Codec.BOOL.optionalFieldOf("talked", false).forGetter(ExecutorData::talked),
            EntranceFlag.CODEC.listOf().optionalFieldOf("flags", List.of()).forGetter(ExecutorData::flags),
            CrackedStructure.CODEC.listOf().optionalFieldOf("structures", List.of()).forGetter(ExecutorData::structures)
    ).apply(instance, (equipped, talked, flags, structures) -> new ExecutorData(equipped, talked, flags, Optional.empty(), structures)));

    public static final StreamCodec<ByteBuf, ExecutorData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, ExecutorData::equipped,
            ByteBufCodecs.BOOL, ExecutorData::talked,
            EntranceFlag.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_FLAGS)), ExecutorData::flags,
            ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), ExecutorData::scan,
            CrackedStructure.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_STRUCTURES)), ExecutorData::structures,
            ExecutorData::new);

    public ExecutorData {
        flags = List.copyOf(flags.size() > MAX_FLAGS ? flags.subList(0, MAX_FLAGS) : flags);
        structures = List.copyOf(structures.size() > MAX_STRUCTURES ? structures.subList(structures.size() - MAX_STRUCTURES, structures.size()) : structures);
    }

    public ExecutorData withEquipped(boolean equipped) {
        return new ExecutorData(equipped, talked, flags, scan, structures);
    }

    public ExecutorData withTalked(boolean talked) {
        return new ExecutorData(equipped, talked, flags, scan, structures);
    }

    public ExecutorData withFlags(List<EntranceFlag> flags) {
        return new ExecutorData(equipped, talked, flags, scan, structures);
    }

    public ExecutorData withScan(Optional<ResourceLocation> scan) {
        return new ExecutorData(equipped, talked, flags, scan, structures);
    }

    public ExecutorData withStructures(List<CrackedStructure> structures) {
        return new ExecutorData(equipped, talked, flags, scan, structures);
    }

    public ExecutorData plus(EntranceFlag flag) {
        List<EntranceFlag> more = new ArrayList<>(flags);
        more.add(flag);
        return withFlags(more);
    }

    /**
     * A structure cracked, the newest: the oldest dropped if there would be more than MAX_STRUCTURES. One cracked again
     * (the same one) is newest again, still called what it was.
     */
    public ExecutorData plus(CrackedStructure structure) {
        List<CrackedStructure> more = new ArrayList<>(structures);
        CrackedStructure known = more.stream().filter(structure::same).findFirst().orElse(null);
        if (known != null) {
            more.remove(known);
            structure = structure.withName(known.name());
        }
        more.add(structure);
        while (more.size() > MAX_STRUCTURES) {
            more.remove(0);
        }
        return withStructures(more);
    }

    /** The name a new flag gets: "FLAG n", the lowest n no flag has. */
    public String nextName() {
        for (int n = 1; ; n++) {
            String name = "FLAG " + n;
            if (flags.stream().noneMatch(flag -> flag.name().equalsIgnoreCase(name))) {
                return name;
            }
        }
    }
}
