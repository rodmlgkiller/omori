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
 * Server -> client: play one of OMORI's scenes (see Scene; client/SceneScreen). {@code canOpen}: the WHITE
 * DOOR can be opened (OMORI only offers OPEN THE DOOR with its knife); its other side, in NEIGHBOR'S ROOM, can be looked
 * through the keyhole of. {@code skippable}: its scene has a skip button (the WHITE DOOR, once this player has gone out by
 * it; BLACK SPACE's, with all of them there).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record ScenePayload(Scene scene, boolean canOpen, boolean skippable) implements CustomPacketPayload {

    public static final Type<ScenePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "scene"));

    public static final StreamCodec<FriendlyByteBuf, ScenePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.map(i -> Scene.values()[i], Scene::ordinal), ScenePayload::scene,
            ByteBufCodecs.BOOL, ScenePayload::canOpen,
            ByteBufCodecs.BOOL, ScenePayload::skippable,
            ScenePayload::new);

    /** Set by the client code. */
    public static Consumer<ScenePayload> clientHandler = payload -> {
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
