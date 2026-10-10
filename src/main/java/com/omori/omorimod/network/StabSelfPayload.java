package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriDefeat;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Client -> server: STAB from the OMORI menu, its own OMORI chosen (battle/OmoriDefeat.stab; checked there). */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record StabSelfPayload() implements CustomPacketPayload {

    public static final Type<StabSelfPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "stab_self"));
    public static final StreamCodec<ByteBuf, StabSelfPayload> STREAM_CODEC = StreamCodec.unit(new StabSelfPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                OmoriDefeat.stab(player);
            }
        });
    }
}
