package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.fear.FearArena;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client -> server: the keys pressed in turn (client/FearStruggleScreen): free of the black hand holding it (FearArena). */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record FearStrugglePayload() implements CustomPacketPayload {

    public static final Type<FearStrugglePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "fear_struggle"));
    public static final StreamCodec<FriendlyByteBuf, FearStrugglePayload> STREAM_CODEC = StreamCodec.unit(new FearStrugglePayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, FearStrugglePayload::handle);
    }

    private static void handle(FearStrugglePayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            FearArena.struggledFree(player);
        }
    }
}
