package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.stranger.StrangerFight;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Client -> server: what its player does against STRANGER (stranger/StrangerDuel): a key of the clash (0, 1, 2: A, S,
 * D), {@link #PARRY}: its right click as STRANGER's attack comes, or {@link #CONFIRM}: what it said read.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record StrangerDuelInputPayload(int input) implements CustomPacketPayload {

    public static final int PARRY = 3, CONFIRM = 4;

    public static final Type<StrangerDuelInputPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "stranger_duel_input"));
    public static final StreamCodec<FriendlyByteBuf, StrangerDuelInputPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, StrangerDuelInputPayload::input, StrangerDuelInputPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                StrangerFight.input(player, payload.input());
            }
        }));
    }
}
