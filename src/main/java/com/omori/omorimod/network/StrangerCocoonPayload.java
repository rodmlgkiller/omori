package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.function.Consumer;

/**
 * Server -> client: STRANGER's cocoon of vines (stranger/StrangerCocoon) round entity {@code stranger}: {@code what} of
 * it, {@code value} by it, dry ones in its second phase. The client registers itself in {@link #clientHandler}.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record StrangerCocoonPayload(int stranger, int what, int value, boolean dry) implements CustomPacketPayload {

    /** It covers itself ({@code value} 1: it was covered already, as one begins to see it). */
    public static final int CLOSE = 0;
    /** Its vines take a hit ({@code value}: how much of what JUICE was left, in hundredths). */
    public static final int HIT = 1;
    /** Past its JUICE: they burst in {@code value} ticks. */
    public static final int LIGHT = 2;
    /** They draw back ({@code value} 1: gone at once). */
    public static final int OPEN = 3;
    /** They burst. */
    public static final int BURST = 4;

    public static final Type<StrangerCocoonPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "stranger_cocoon"));

    public static final StreamCodec<FriendlyByteBuf, StrangerCocoonPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, p) -> {
                buffer.writeVarInt(p.stranger);
                buffer.writeVarInt(p.what);
                buffer.writeVarInt(p.value);
                buffer.writeBoolean(p.dry);
            },
            buffer -> new StrangerCocoonPayload(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(), buffer.readBoolean()));

    /** Set by the client (client/stranger/CocoonRenderer); never called on a dedicated server. */
    public static Consumer<StrangerCocoonPayload> clientHandler = payload -> {
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> clientHandler.accept(payload)));
    }
}
