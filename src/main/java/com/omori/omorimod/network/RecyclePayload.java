package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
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

/** Server -> client: the RECYCLING MACHINE used (recycle/RecycleMachine): what it asks for, how many it has of each, what is said. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record RecyclePayload(List<Entry> entries, Component message) implements CustomPacketPayload {

    /** Something it asks for: how many it has, how many it wants. */
    public record Entry(ItemStack item, int given, int needed) {
        static final StreamCodec<RegistryFriendlyByteBuf, Entry> CODEC = StreamCodec.composite(ItemStack.OPTIONAL_STREAM_CODEC, Entry::item,
                ByteBufCodecs.VAR_INT, Entry::given, ByteBufCodecs.VAR_INT, Entry::needed, Entry::new);
    }

    public static final Type<RecyclePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "recycle"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RecyclePayload> STREAM_CODEC = StreamCodec.composite(
            Entry.CODEC.apply(ByteBufCodecs.list()), RecyclePayload::entries, ComponentSerialization.STREAM_CODEC, RecyclePayload::message,
            RecyclePayload::new);

    /** Set by the client (RecycleScreen); never called on a dedicated server. */
    public static Consumer<RecyclePayload> clientHandler = payload -> {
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
