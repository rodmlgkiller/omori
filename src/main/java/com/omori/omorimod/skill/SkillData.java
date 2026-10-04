package com.omori.omorimod.skill;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The skills an omori player has in its 4 slots ("" = empty slot), and the skills it was given that aren't learned
 * by level (OBSERVE...). Immutable: change it with {@link SkillUtil}.
 */
public record SkillData(List<String> slots, List<String> granted) {

    public static final int SLOTS = 4;
    public static final SkillData EMPTY = new SkillData(Collections.nCopies(SLOTS, ""), List.of());

    public static final Codec<SkillData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.listOf().optionalFieldOf("slots", EMPTY.slots()).forGetter(SkillData::slots),
            Codec.STRING.listOf().optionalFieldOf("granted", List.of()).forGetter(SkillData::granted)
    ).apply(instance, SkillData::new));

    public static final StreamCodec<ByteBuf, SkillData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(SLOTS)), SkillData::slots,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), SkillData::granted,
            SkillData::new);

    public SkillData {
        // Always exactly 4 slots, whatever an old save or a packet says.
        List<String> fixed = new ArrayList<>(slots.subList(0, Math.min(SLOTS, slots.size())));
        while (fixed.size() < SLOTS) {
            fixed.add("");
        }
        slots = List.copyOf(fixed);
        granted = List.copyOf(granted);
    }

    @Nullable
    public Skill skill(int slot) {
        return slot >= 0 && slot < SLOTS ? Skill.byId(slots.get(slot)) : null;
    }

    public boolean has(Skill skill) {
        return slots.contains(skill.id());
    }

    public boolean isGranted(Skill skill) {
        return granted.contains(skill.id());
    }

    /** Puts the skill in the slot ("" to empty it); if it was in another slot, the two slots swap. */
    public SkillData with(int slot, String id) {
        List<String> list = new ArrayList<>(slots);
        int previous = id.isEmpty() ? -1 : list.indexOf(id);
        if (previous >= 0) {
            list.set(previous, list.get(slot));
        }
        list.set(slot, id);
        return new SkillData(list, granted);
    }

    public SkillData grant(Skill skill) {
        if (isGranted(skill)) {
            return this;
        }
        List<String> list = new ArrayList<>(granted);
        list.add(skill.id());
        return new SkillData(slots, list);
    }

    /** Takes a given skill back (and out of its slot). */
    public SkillData revoke(Skill skill) {
        List<String> list = new ArrayList<>(granted);
        list.remove(skill.id());
        List<String> slotList = new ArrayList<>(slots);
        slotList.replaceAll(id -> id.equals(skill.id()) ? "" : id);
        return new SkillData(slotList, list);
    }
}
