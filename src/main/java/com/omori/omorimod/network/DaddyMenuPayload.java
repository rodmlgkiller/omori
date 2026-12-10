package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.List;
import java.util.function.Consumer;

/**
 * Server -> client: what can be asked of DADDY LONGLEGS (headspace/DaddyLongLegs; client/DaddyScreen opens on it): each a
 * CHARM (its id) or a lost thing (one of it), how many of it there are, how long (ticks) he takes to find one (for whoever asks: a quarter of it for one he is quicker
 * for, {@code fast}), whether any of it was taken by a PASSIVE CLEANUP.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record DaddyMenuPayload(List<Entry> entries, boolean fast) implements CustomPacketPayload {

    /** {@code kind}: DaddyLongLegs.CHARM or ITEM. */
    public record Entry(int kind, String charm, ItemStack item, long count, long oneTicks, boolean cleanup) {
        static final StreamCodec<RegistryFriendlyByteBuf, Entry> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Entry::kind,
                ByteBufCodecs.STRING_UTF8, Entry::charm, ItemStack.OPTIONAL_STREAM_CODEC, Entry::item, ByteBufCodecs.VAR_LONG, Entry::count,
                ByteBufCodecs.VAR_LONG, Entry::oneTicks, ByteBufCodecs.BOOL, Entry::cleanup, Entry::new);
    }

    public static final Type<DaddyMenuPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "daddy_menu"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DaddyMenuPayload> STREAM_CODEC = StreamCodec.composite(
            Entry.CODEC.apply(ByteBufCodecs.list()), DaddyMenuPayload::entries, ByteBufCodecs.BOOL, DaddyMenuPayload::fast, DaddyMenuPayload::new);

    /** Set by the client (DaddyScreen); never called on a dedicated server. */
    public static Consumer<DaddyMenuPayload> clientHandler = payload -> {
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> clientHandler.accept(payload));
    }
}
