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

/**
 * Server -> an OMORI in the overworld: how afraid it is ({@code fear}, 0 to 1) and of what (HsFear.Kind's ordinal);
 * {@code full}: at its fullest, it trembles (fear/WorldFears, client/WorldFearClient).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record WorldFearPayload(int kind, float fear, boolean full) implements CustomPacketPayload {

    public static final Type<WorldFearPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "world_fear"));
    public static final StreamCodec<FriendlyByteBuf, WorldFearPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, WorldFearPayload::kind, ByteBufCodecs.FLOAT, WorldFearPayload::fear,
            ByteBufCodecs.BOOL, WorldFearPayload::full, WorldFearPayload::new);

    /** Set by the client code. */
    public static Consumer<WorldFearPayload> clientHandler = payload -> {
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
