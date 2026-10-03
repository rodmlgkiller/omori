package com.omori.omorimod.network;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.charm.CharmData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server -> client: the receiving player's own CHARMS. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record SyncCharmsPayload(CharmData charms) implements CustomPacketPayload {

    public static final Type<SyncCharmsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "sync_charms"));

    public static final StreamCodec<FriendlyByteBuf, SyncCharmsPayload> STREAM_CODEC =
            CharmData.STREAM_CODEC.<FriendlyByteBuf>cast().map(SyncCharmsPayload::new, SyncCharmsPayload::charms);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, SyncCharmsPayload::handle);
    }

    private static void handle(SyncCharmsPayload payload, IPayloadContext context) {
        context.player().setData(ModAttachments.CHARMS, payload.charms());
    }
}
