package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.followup.MementoMori;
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
 * Client -> server: what its player does sat down in a SAD OMORI's MEMENTO MORI (followup/MementoMori#step;
 * client/MementoScreen): one of its words typed out ({@link #PHRASE}: {@code data} which, in their turn, from 0).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record MementoStepPayload(int step, int data) implements CustomPacketPayload {

    public static final int PHRASE = 0;

    public static final Type<MementoStepPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "memento_step"));
    public static final StreamCodec<FriendlyByteBuf, MementoStepPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, MementoStepPayload::step, ByteBufCodecs.VAR_INT, MementoStepPayload::data, MementoStepPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, MementoStepPayload::handle);
    }

    private static void handle(MementoStepPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                MementoMori.step(player, payload.step(), payload.data());
            }
        });
    }
}
