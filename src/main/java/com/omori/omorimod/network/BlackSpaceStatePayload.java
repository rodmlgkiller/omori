package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.blackspace.BlackSpaceProgress;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Server -> client: the receiving player's way through BLACK SPACE (its doors gone, its keys), which decides what of
 * BLACK SPACE it sees and walks into (see BlackSpace.hiddenFor).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record BlackSpaceStatePayload(BlackSpaceProgress progress) implements CustomPacketPayload {

    public static final Type<BlackSpaceStatePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "black_space_state"));

    public static final StreamCodec<FriendlyByteBuf, BlackSpaceStatePayload> STREAM_CODEC =
            BlackSpaceProgress.STREAM_CODEC.<FriendlyByteBuf>cast().map(BlackSpaceStatePayload::new, BlackSpaceStatePayload::progress);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> BlackSpace.clientProgress = payload.progress());
    }
}
