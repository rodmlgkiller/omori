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

import java.util.function.IntConsumer;

/**
 * Server -> the OMORI WHITE SPACE's way back {@code doorId} was not made for, as it comes near it (battle/WhiteDoorEntity):
 * SOMETHING in the doorway, only for it (client/SomethingAtDoor).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record SomethingAtDoorPayload(int doorId) implements CustomPacketPayload {

    public static final Type<SomethingAtDoorPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "something_at_door"));
    public static final StreamCodec<FriendlyByteBuf, SomethingAtDoorPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SomethingAtDoorPayload::doorId, SomethingAtDoorPayload::new);

    /** Set by the client code. */
    public static IntConsumer clientHandler = doorId -> {
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> clientHandler.accept(payload.doorId()));
    }
}
