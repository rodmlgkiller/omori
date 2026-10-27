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
 * Server -> client: OMORI's fight in WHITE SPACE after its chase (whitespace/WhiteSpaceChase), as it is: its phase (OMORI's
 * boss fight's: 1 for now; 0: none), when it began and when it was over (game times; -1: still going). Sent to everyone
 * in WHITE SPACE, and to whoever comes in meanwhile (client/WhiteSpaceFightMusic plays its music from it).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record WhiteSpaceFightPayload(int phase, long since, long overAt) implements CustomPacketPayload {

    public static final Type<WhiteSpaceFightPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "white_space_fight"));

    public static final StreamCodec<FriendlyByteBuf, WhiteSpaceFightPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.phase);
                buf.writeVarLong(p.since + 1);
                buf.writeVarLong(p.overAt + 1);
            },
            buf -> new WhiteSpaceFightPayload(buf.readVarInt(), buf.readVarLong() - 1, buf.readVarLong() - 1));

    /** Set by the client (WhiteSpaceFightMusic); never called on a dedicated server. */
    public static Consumer<WhiteSpaceFightPayload> clientHandler = payload -> {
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
