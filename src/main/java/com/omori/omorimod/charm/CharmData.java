package com.omori.omorimod.charm;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The CHARMS an omori player owns (in the order they were obtained) and the one it wears ("" = none). The worn one
 * is not in {@code owned}, like in OMORI's EQUIP menu. Immutable: change it with {@link CharmUtil}.
 */
public record CharmData(List<String> owned, String equipped) {

    public static final CharmData EMPTY = new CharmData(List.of(), "");

    public static final Codec<CharmData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.listOf().optionalFieldOf("owned", List.of()).forGetter(CharmData::owned),
            Codec.STRING.optionalFieldOf("equipped", "").forGetter(CharmData::equipped)
    ).apply(instance, CharmData::new));

    public static final StreamCodec<ByteBuf, CharmData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), CharmData::owned,
            ByteBufCodecs.STRING_UTF8, CharmData::equipped,
            CharmData::new);

    public CharmData {
        owned = List.copyOf(owned);
    }

    @Nullable
    public Charm equippedCharm() {
        return Charms.get(equipped);
    }

    /** Owned charms that still exist (a removed charm id stays in old saves but is skipped). */
    public List<Charm> ownedCharms() {
        List<Charm> charms = new ArrayList<>();
        for (String id : owned) {
            Charm charm = Charms.get(id);
            if (charm != null) {
                charms.add(charm);
            }
        }
        return charms;
    }

    public boolean has(String id) {
        return owned.contains(id) || equipped.equals(id);
    }

    public CharmData with(String id) {
        if (has(id)) {
            return this;
        }
        List<String> list = new ArrayList<>(owned);
        list.add(id);
        return new CharmData(list, equipped);
    }

    public CharmData without(String id) {
        List<String> list = new ArrayList<>(owned);
        list.remove(id);
        return new CharmData(list, equipped.equals(id) ? "" : equipped);
    }

    /** Wears {@code id} (which must be owned, or "" to take the charm off); the one worn before goes back to the list. */
    public CharmData equip(String id) {
        List<String> list = new ArrayList<>(owned);
        list.remove(id);
        if (!equipped.isEmpty()) {
            list.add(equipped);
        }
        return new CharmData(list, id);
    }
}
