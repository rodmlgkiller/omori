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

/** Server -> client: the receiving player's own OMORI EXP total. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record SyncExpPayload(int total) implements CustomPacketPayload {

    public static final Type<SyncExpPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "sync_exp"));

    public static final StreamCodec<FriendlyByteBuf, SyncExpPayload> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.<FriendlyByteBuf>cast().map(SyncExpPayload::new, SyncExpPayload::total);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, SyncExpPayload::handle);
    }

    private static void handle(SyncExpPayload payload, IPayloadContext context) {
        context.player().setData(ModAttachments.OMORI_EXP, payload.total());
    }
}
