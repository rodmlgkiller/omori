package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.tvgirl.EntranceFlag;
import com.omori.omorimod.tvgirl.ExecutorData;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.List;
import java.util.function.Consumer;

/**
 * Server -> client: into the playground's way out with world entrances set down (headspace/ForestStory.leave): its
 * loading screen held still, tinted, and TV GIRL's choice over it: one of these flags, or the world's spawn
 * (EntranceChoicePayload back).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record EntranceOfferPayload(List<EntranceFlag> flags) implements CustomPacketPayload {

    public static final Type<EntranceOfferPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "entrance_offer"));

    public static final StreamCodec<ByteBuf, EntranceOfferPayload> STREAM_CODEC =
            EntranceFlag.STREAM_CODEC.apply(ByteBufCodecs.list(ExecutorData.MAX_FLAGS)).map(EntranceOfferPayload::new, EntranceOfferPayload::flags);

    /** Set by the client code. */
    public static Consumer<EntranceOfferPayload> clientHandler = payload -> {
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> clientHandler.accept(payload));
    }
}
