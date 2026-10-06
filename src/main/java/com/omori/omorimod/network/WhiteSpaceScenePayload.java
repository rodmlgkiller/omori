package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.whitespace.WhiteSpaceObject;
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
 * Server -> client: the player used one of WHITE SPACE's things that OMORI shows as a scene (the WHITE DOOR, the
 * LAPTOP, the SKETCHBOOK, the LIGHTBULB; client/WhiteSpaceSceneScreen). {@code canOpen}: the door can be opened
 * (OMORI only offers OPEN THE DOOR with its knife).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record WhiteSpaceScenePayload(WhiteSpaceObject object, boolean canOpen) implements CustomPacketPayload {

    public static final Type<WhiteSpaceScenePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "white_space_scene"));

    public static final StreamCodec<FriendlyByteBuf, WhiteSpaceScenePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.map(i -> WhiteSpaceObject.values()[i], WhiteSpaceObject::ordinal), WhiteSpaceScenePayload::object,
            ByteBufCodecs.BOOL, WhiteSpaceScenePayload::canOpen,
            WhiteSpaceScenePayload::new);

    /** Set by the client code. */
    public static Consumer<WhiteSpaceScenePayload> clientHandler = payload -> {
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
