package com.omori.omorimod.tvgirl;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.List;

/**
 * A player's TV GIRL'S REMOTE EXECUTOR (ModAttachments.TV_GIRL; the thing itself is in its POCKET's IMPORTANT things):
 * whether it is equipped (its Minecraft item in the last hotbar slot, held there: RemoteExecutor), whether TV GIRL has
 * talked the player through it (before that it can't be used), and the world entrances set down with it (at most
 * {@link #MAX_FLAGS}).
 */
public record ExecutorData(boolean equipped, boolean talked, List<EntranceFlag> flags) {

    public static final int MAX_FLAGS = 3;
    public static final ExecutorData EMPTY = new ExecutorData(false, false, List.of());

    public static final Codec<ExecutorData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("equipped", false).forGetter(ExecutorData::equipped),
            Codec.BOOL.optionalFieldOf("talked", false).forGetter(ExecutorData::talked),
            EntranceFlag.CODEC.listOf().optionalFieldOf("flags", List.of()).forGetter(ExecutorData::flags)
    ).apply(instance, ExecutorData::new));

    public static final StreamCodec<ByteBuf, ExecutorData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, ExecutorData::equipped,
            ByteBufCodecs.BOOL, ExecutorData::talked,
            EntranceFlag.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_FLAGS)), ExecutorData::flags,
            ExecutorData::new);

    public ExecutorData {
        flags = List.copyOf(flags.size() > MAX_FLAGS ? flags.subList(0, MAX_FLAGS) : flags);
    }

    public ExecutorData withEquipped(boolean equipped) {
        return new ExecutorData(equipped, talked, flags);
    }

    public ExecutorData withTalked(boolean talked) {
        return new ExecutorData(equipped, talked, flags);
    }

    public ExecutorData withFlags(List<EntranceFlag> flags) {
        return new ExecutorData(equipped, talked, flags);
    }

    public ExecutorData plus(EntranceFlag flag) {
        List<EntranceFlag> more = new ArrayList<>(flags);
        more.add(flag);
        return withFlags(more);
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
