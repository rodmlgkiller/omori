package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.blackspace.BlackSpace;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client -> server: the choice made to a question the server answers itself (DialoguePayload.Ask.answerTo: a BLACK
 * SPACE sequence's event, "map:x,y"): MEWO's.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record DialogueChoicePayload(String event, int choice) implements CustomPacketPayload {

    public static final Type<DialogueChoicePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "dialogue_choice"));
    public static final StreamCodec<FriendlyByteBuf, DialogueChoicePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, DialogueChoicePayload::event, ByteBufCodecs.VAR_INT, DialogueChoicePayload::choice,
            DialogueChoicePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, DialogueChoicePayload::handle);
    }

    private static void handle(DialogueChoicePayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            BlackSpace.answered(player, payload.event(), payload.choice());
        }
    }
}
