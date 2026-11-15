package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.followup.AngryFollowUps;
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
 * Client -> server: what its player has done in its TERMINATE's charge (followup/AngryFollowUps#step; client/WrathGame):
 * one of its lines stopped ({@link #LINE}: {@code data} which one, {@code more} what it adds to its wrath, thousandths:
 * none if it missed its heart), or its charge let go of before its time (its use key: {@link #RELEASE}).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record AngryStepPayload(int step, int data, int more) implements CustomPacketPayload {

    public static final int LINE = 0, RELEASE = 1;

    public static final Type<AngryStepPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "angry_step"));
    public static final StreamCodec<FriendlyByteBuf, AngryStepPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, AngryStepPayload::step, ByteBufCodecs.VAR_INT, AngryStepPayload::data,
            ByteBufCodecs.VAR_INT, AngryStepPayload::more, AngryStepPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, AngryStepPayload::handle);
    }

    private static void handle(AngryStepPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                AngryFollowUps.step(player, payload.step(), payload.data(), payload.more());
            }
        });
    }
}
