package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.hangman.Hangman;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client -> server: the failed HANGMAN is about to "crash" the game, as in OMORI: from now on it stays inert (OMORI turns
 * on switch 45 and saves first). The server only accepts it when the HANGMAN really failed.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record HangmanCrashPayload() implements CustomPacketPayload {

    public static final HangmanCrashPayload INSTANCE = new HangmanCrashPayload();

    public static final Type<HangmanCrashPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "hangman_crash"));

    public static final StreamCodec<FriendlyByteBuf, HangmanCrashPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, HangmanCrashPayload::handle);
    }

    private static void handle(HangmanCrashPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player
                && Hangman.state(Hangman.get(player)) == Hangman.State.FAILED) {
            Hangman.set(player, Hangman.get(player).withInert(true));
        }
    }
}
