package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.function.Consumer;

/**
 * Server -> client: the player just picked up an IMPORTANT thing lying about as KEYS do (tvgirl/ImportantItemEntity;
 * {@code item}: its POCKET id): OMORI's KEY pickup scene, with it, then that it is in the POCKET now.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record ImportantPickupPayload(String item) implements CustomPacketPayload {

    public static final Type<ImportantPickupPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "important_pickup"));

    public static final StreamCodec<ByteBuf, ImportantPickupPayload> STREAM_CODEC =
            ByteBufCodecs.STRING_UTF8.map(ImportantPickupPayload::new, ImportantPickupPayload::item);

    /** Set by the client code. */
    public static Consumer<ImportantPickupPayload> clientHandler = payload -> {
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
