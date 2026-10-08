package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.function.Consumer;

/** Server -> client: the Vast Forest's fears the local player has overcome (ModAttachments.FEARS_OVERCOME). */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record SyncFearsPayload(int overcome) implements CustomPacketPayload {

    public static final Type<SyncFearsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "sync_fears"));

    public static final StreamCodec<FriendlyByteBuf, SyncFearsPayload> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.<FriendlyByteBuf>cast().map(SyncFearsPayload::new, SyncFearsPayload::overcome);

    /** Set by the client code. */
    public static Consumer<SyncFearsPayload> clientHandler = payload -> {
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
