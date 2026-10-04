package com.omori.omorimod.network;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server -> client: the receiving player's own CLAMS (shown in the OMORI menu). */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record SyncClamsPayload(int clams) implements CustomPacketPayload {

    public static final Type<SyncClamsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "sync_clams"));

    public static final StreamCodec<FriendlyByteBuf, SyncClamsPayload> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.<FriendlyByteBuf>cast().map(SyncClamsPayload::new, SyncClamsPayload::clams);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, SyncClamsPayload::handle);
    }

    private static void handle(SyncClamsPayload payload, IPayloadContext context) {
        context.player().setData(ModAttachments.CLAMS, payload.clams());
    }
}
