package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.popup.Popup;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.function.Consumer;

/**
 * Server -> omori client: show a damage prop over entity {@code entityId} (over the portrait when it is the player
 * itself). The client side registers itself in {@link #clientHandler}, so this class has no client-only references.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record PopupPayload(int entityId, Popup popup, int amount) implements CustomPacketPayload {

    public static final Type<PopupPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "popup"));

    public static final StreamCodec<FriendlyByteBuf, PopupPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PopupPayload::entityId,
            Popup.STREAM_CODEC, PopupPayload::popup,
            ByteBufCodecs.VAR_INT, PopupPayload::amount,
            PopupPayload::new);

    /** Set by the client (DamagePopups); never called on a dedicated server. */
    public static Consumer<PopupPayload> clientHandler = payload -> {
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
