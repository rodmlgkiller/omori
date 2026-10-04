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
 * Server -> client: the player just picked up the KEY {@code letter}: play OMORI's pickup scene, then say how many right
 * KEYS are left ({@code correctLeft}, -1 if it was a wrong KEY) and, for the very first KEY, that the HANGMAN MENU is open.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record KeyPickupPayload(String letter, int correctLeft, boolean first) implements CustomPacketPayload {

    public static final Type<KeyPickupPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "key_pickup"));

    public static final StreamCodec<FriendlyByteBuf, KeyPickupPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, KeyPickupPayload::letter,
            ByteBufCodecs.VAR_INT, KeyPickupPayload::correctLeft,
            ByteBufCodecs.BOOL, KeyPickupPayload::first,
            KeyPickupPayload::new);

    /** Set by the client code. */
    public static Consumer<KeyPickupPayload> clientHandler = payload -> {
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
