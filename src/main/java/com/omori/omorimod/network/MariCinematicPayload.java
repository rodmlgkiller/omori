package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.List;
import java.util.function.Consumer;

/**
 * Server -> client: MARI's cinematic at the playground starts; her picture stands at (x, y, z); OMORI walks its way
 * (world x, z pairs: where it is first, where it stops last) (see MariStory).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record MariCinematicPayload(double x, double y, double z, List<Double> way) implements CustomPacketPayload {

    public static final Type<MariCinematicPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "mari_cinematic"));

    public static final StreamCodec<ByteBuf, MariCinematicPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, MariCinematicPayload::x, ByteBufCodecs.DOUBLE, MariCinematicPayload::y,
            ByteBufCodecs.DOUBLE, MariCinematicPayload::z, ByteBufCodecs.DOUBLE.apply(ByteBufCodecs.list(256)), MariCinematicPayload::way,
            MariCinematicPayload::new);

    /** Set by the client (MariCinematic); never called on a dedicated server. */
    public static Consumer<MariCinematicPayload> clientHandler = payload -> {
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
