package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.whitespace.Scene;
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
 * Server -> client: play one of OMORI's scenes (see Scene; client/WhiteSpaceSceneScreen). {@code canOpen}: the WHITE
 * DOOR can be opened (OMORI only offers OPEN THE DOOR with its knife).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record WhiteSpaceScenePayload(Scene scene, boolean canOpen) implements CustomPacketPayload {

    public static final Type<WhiteSpaceScenePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "white_space_scene"));

    public static final StreamCodec<FriendlyByteBuf, WhiteSpaceScenePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.map(i -> Scene.values()[i], Scene::ordinal), WhiteSpaceScenePayload::scene,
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
