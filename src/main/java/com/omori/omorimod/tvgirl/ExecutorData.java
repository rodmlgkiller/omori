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
 * structures STRUCTURE CRACKER cracked (at most {@link #MAX_STRUCTURES}, the oldest first); how far TV GIRL's talk has gone
 * since ({@link #stage}: it used, her word on it said: then her offer of others' gameplay, TvStream); whether its PASSIVE CLEANUP is on
 * (PassiveCleanup: off until turned on); whether its Firewall is (Firewall: the same).
 */
public record ExecutorData(boolean equipped, boolean talked, List<EntranceFlag> flags, Optional<ResourceLocation> scan,
                           List<CrackedStructure> structures, int stage, boolean cleanup, boolean firewall) {

    public static final int MAX_FLAGS = 3, MAX_STRUCTURES = 10;
    /** Its stages after TV GIRL talked it through: used once (her menu of hacks opened), her word on how cool it is said. */
    public static final int USED = 1, BRAGGED = 2;
    public static final ExecutorData EMPTY = new ExecutorData(false, false, List.of(), Optional.empty(), List.of(), 0, false, false);

    public static final Codec<ExecutorData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("equipped", false).forGetter(ExecutorData::equipped),
            Codec.BOOL.optionalFieldOf("talked", false).forGetter(ExecutorData::talked),
            EntranceFlag.CODEC.listOf().optionalFieldOf("flags", List.of()).forGetter(ExecutorData::flags),
            CrackedStructure.CODEC.listOf().optionalFieldOf("structures", List.of()).forGetter(ExecutorData::structures),
            Codec.INT.optionalFieldOf("stage", 0).forGetter(ExecutorData::stage),
            Codec.BOOL.optionalFieldOf("cleanup", false).forGetter(ExecutorData::cleanup),
            Codec.BOOL.optionalFieldOf("firewall", false).forGetter(ExecutorData::firewall)
    ).apply(instance, (equipped, talked, flags, structures, stage, cleanup, firewall) -> new ExecutorData(equipped, talked, flags, Optional.empty(), structures, stage, cleanup, firewall)));

    private static final StreamCodec<ByteBuf, List<EntranceFlag>> FLAGS = EntranceFlag.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_FLAGS));
    private static final StreamCodec<ByteBuf, Optional<ResourceLocation>> SCAN = ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC);
    private static final StreamCodec<ByteBuf, List<CrackedStructure>> STRUCTURES = CrackedStructure.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_STRUCTURES));

    /** (Eight things of it: two more than a composite codec takes.) */
    public static final StreamCodec<ByteBuf, ExecutorData> STREAM_CODEC = StreamCodec.of((buf, d) -> {
        buf.writeBoolean(d.equipped);
        buf.writeBoolean(d.talked);
        FLAGS.encode(buf, d.flags);
        SCAN.encode(buf, d.scan);
        STRUCTURES.encode(buf, d.structures);
        ByteBufCodecs.VAR_INT.encode(buf, d.stage);
        buf.writeBoolean(d.cleanup);
        buf.writeBoolean(d.firewall);
    }, buf -> new ExecutorData(buf.readBoolean(), buf.readBoolean(), FLAGS.decode(buf), SCAN.decode(buf), STRUCTURES.decode(buf),
            ByteBufCodecs.VAR_INT.decode(buf), buf.readBoolean(), buf.readBoolean()));

    public ExecutorData {
        flags = List.copyOf(flags.size() > MAX_FLAGS ? flags.subList(0, MAX_FLAGS) : flags);
        structures = List.copyOf(structures.size() > MAX_STRUCTURES ? structures.subList(structures.size() - MAX_STRUCTURES, structures.size()) : structures);
    }

    public ExecutorData withEquipped(boolean equipped) {
        return new ExecutorData(equipped, talked, flags, scan, structures, stage, cleanup, firewall);
    }

    public ExecutorData withTalked(boolean talked) {
        return new ExecutorData(equipped, talked, flags, scan, structures, stage, cleanup, firewall);
    }

    public ExecutorData withFlags(List<EntranceFlag> flags) {
        return new ExecutorData(equipped, talked, flags, scan, structures, stage, cleanup, firewall);
    }

    public ExecutorData withScan(Optional<ResourceLocation> scan) {
        return new ExecutorData(equipped, talked, flags, scan, structures, stage, cleanup, firewall);
    }

    public ExecutorData withStructures(List<CrackedStructure> structures) {
        return new ExecutorData(equipped, talked, flags, scan, structures, stage, cleanup, firewall);
    }

    public ExecutorData withCleanup(boolean cleanup) {
        return new ExecutorData(equipped, talked, flags, scan, structures, stage, cleanup, firewall);
    }

    public ExecutorData withFirewall(boolean firewall) {
        return new ExecutorData(equipped, talked, flags, scan, structures, stage, cleanup, firewall);
    }

    /** At least that far ({@link #USED}, {@link #BRAGGED}): never back. */
    public ExecutorData atLeast(int stage) {
        return new ExecutorData(equipped, talked, flags, scan, structures, Math.max(this.stage, stage), cleanup, firewall);
    }

    /** Whether it has been used once (TV GIRL's menu of hacks opened). */
    public boolean used() {
        return stage >= USED;
    }

    /** Whether TV GIRL has said how cool it is (since: her offer of others' gameplay). */
    public boolean bragged() {
        return stage >= BRAGGED;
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
