package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.ForestStory;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Client -> server: where the player chose to come out of the playground's way out (EntranceOfferPayload): one of its
 * flags ({@code index}), or the world's spawn (-1).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record EntranceChoicePayload(int index) implements CustomPacketPayload {

    public static final Type<EntranceChoicePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "entrance_choice"));

    public static final StreamCodec<ByteBuf, EntranceChoicePayload> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(EntranceChoicePayload::new, EntranceChoicePayload::index);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                ForestStory.entranceChosen(player, payload.index());
            }
        });
    }
}
