package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.recycle.RecycleMachine;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Client -> server: the RECYCLING MACHINE's list closed (no more of it kept up to date: RecycleMachine.closed). */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record RecycleClosedPayload() implements CustomPacketPayload {

    public static final RecycleClosedPayload INSTANCE = new RecycleClosedPayload();
    public static final Type<RecycleClosedPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "recycle_closed"));
    public static final StreamCodec<ByteBuf, RecycleClosedPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                RecycleMachine.closed(player);
            }
        });
    }
}
