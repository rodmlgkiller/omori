package com.omori.omorimod.pocket;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** How many of each POCKET item an omori player keeps (id -> count). Immutable: change it with {@link PocketUtil}. */
public record PocketData(Map<String, Integer> counts) {

    public static final PocketData EMPTY = new PocketData(Map.of());

    public static final Codec<PocketData> CODEC =
            Codec.unboundedMap(Codec.STRING, Codec.INT).xmap(PocketData::new, PocketData::counts);

    public static final StreamCodec<ByteBuf, PocketData> STREAM_CODEC =
            ByteBufCodecs.map(LinkedHashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_INT)
                    .map(PocketData::new, data -> new LinkedHashMap<>(data.counts()));

    public PocketData {
        // Insertion order kept (the menu lists items in the order they were first stored); no empty entries.
        Map<String, Integer> clean = new LinkedHashMap<>();
        counts.forEach((id, count) -> {
            if (count > 0) {
                clean.put(id, count);
            }
        });
        counts = Collections.unmodifiableMap(clean);
    }

    public int count(PocketItem item) {
        return counts.getOrDefault(item.id(), 0);
    }

    public PocketData plus(PocketItem item, int amount) {
        Map<String, Integer> changed = new LinkedHashMap<>(counts);
        changed.merge(item.id(), amount, Integer::sum);
        return new PocketData(changed);
    }

    /** The items of one category the player has, in POCKET order. */
    public List<PocketItem> items(PocketItem.Category category) {
        List<PocketItem> items = new ArrayList<>();
        for (String id : counts.keySet()) {
            PocketItem item = PocketItem.byId(id);
            if (item != null && item.category() == category) {
                items.add(item);
            }
        }
        return items;
    }
}
