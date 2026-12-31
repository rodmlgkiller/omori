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
 * Server -> client: what this client's player is to hear of STRANGER's fight from now on (stranger/StrangerMusic):
 * {@code song}, of the fight number {@code fight} (another one: its song from its beginning). The client registers itself
 * in {@link #clientHandler}.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record StrangerMusicPayload(int song, int fight) implements CustomPacketPayload {

    /** Nothing of it: no such fight, or not there; its first phase's song; none now, cut off; its second's. */
    public static final int NONE = 0, DUELO = 1, QUIET = 2, DOMINIUM = 3;

    public static final Type<StrangerMusicPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "stranger_music"));

    public static final StreamCodec<FriendlyByteBuf, StrangerMusicPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, p) -> {
                buffer.writeVarInt(p.song);
                buffer.writeVarInt(p.fight);
            },
            buffer -> new StrangerMusicPayload(buffer.readVarInt(), buffer.readVarInt()));

    /** Set by the client (client/stranger/StrangerMusicClient); never called on a dedicated server. */
    public static Consumer<StrangerMusicPayload> clientHandler = payload -> {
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
