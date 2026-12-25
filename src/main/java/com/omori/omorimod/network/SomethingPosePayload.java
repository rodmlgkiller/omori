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
 * Server -> that OMORI and whoever sees it: what SOMETHING's game does to its body (stalker/SomethingStalker,
 * client/SomethingPoseClient). {@code pose}: one of the constants; {@code ticks}: for TAKEN, how long it is until it goes.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record SomethingPosePayload(int entityId, int pose, int ticks) implements CustomPacketPayload {

    /** Down onto the floor, its arms over its eyes; broken out of that and taken; up again; taken as it stands; nothing. */
    public static final int COVERS = 0, BROKEN = 1, UP = 2, TAKEN = 3, END = 4;

    public static final Type<SomethingPosePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "something_pose"));
    public static final StreamCodec<FriendlyByteBuf, SomethingPosePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SomethingPosePayload::entityId, ByteBufCodecs.VAR_INT, SomethingPosePayload::pose,
            ByteBufCodecs.VAR_INT, SomethingPosePayload::ticks, SomethingPosePayload::new);

    /** Set by the client code. */
    public static Consumer<SomethingPosePayload> clientHandler = payload -> {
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
