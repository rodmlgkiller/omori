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
 * Server -> everyone who sees them: something of a SAD OMORI's MEMENTO MORI happening (followup/MementoMori), for how it
 * is seen meanwhile and for what its own client does of it (client/MementoClient): {@code who} doing {@code act} (the
 * numbers below) to {@code target} (an entity's id; -1: nobody), for {@code ticks}, with a number of its own
 * ({@code data}: what each act says it is).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record MementoActPayload(int who, int target, int act, int ticks, int data) implements CustomPacketPayload {

    /** Nothing any more (over, or cut short). */
    public static final int NONE = 0;
    /**
     * It sits down with its words ({@code ticks}: all its time; {@code data}, to its own client alone: which they are,
     * each in four bits, the first in the lowest; to everyone else: 0); one more of them typed out ({@code data}: how many
     * are now); all of them typed: up again, whom its knife hits first within {@code ticks} is whom it is done to.
     */
    public static final int HUDDLE = 1, PHRASE = 2, PRIMED = 3;
    /**
     * What it ends in, on {@code target} ({@code ticks}: how long all of it lasts); and the player it is done to
     * ({@code who}: that player; {@code target}: its OMORI): lying there, and up again by {@code ticks}.
     */
    public static final int EXECUTE = 4, PINNED = 5;

    public static final Type<MementoActPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "memento_act"));
    public static final StreamCodec<FriendlyByteBuf, MementoActPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, MementoActPayload::who, ByteBufCodecs.INT, MementoActPayload::target,
            ByteBufCodecs.VAR_INT, MementoActPayload::act, ByteBufCodecs.VAR_INT, MementoActPayload::ticks,
            ByteBufCodecs.INT, MementoActPayload::data, MementoActPayload::new);

    /** Set by the client (client/MementoClient); never called on a dedicated server. */
    public static Consumer<MementoActPayload> clientHandler = payload -> {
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
