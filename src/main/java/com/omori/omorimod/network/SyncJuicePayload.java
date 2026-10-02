package com.omori.omorimod.network;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.juice.Juice;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server -> client: the receiving player's own juice. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record SyncJuicePayload(Juice juice) implements CustomPacketPayload {

    public static final Type<SyncJuicePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "sync_juice"));

    public static final StreamCodec<FriendlyByteBuf, SyncJuicePayload> STREAM_CODEC =
            Juice.STREAM_CODEC.<FriendlyByteBuf>cast().map(SyncJuicePayload::new, SyncJuicePayload::juice);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, SyncJuicePayload::handle);
    }

    private static void handle(SyncJuicePayload payload, IPayloadContext context) {
        context.player().setData(ModAttachments.JUICE, payload.juice());
    }
}
