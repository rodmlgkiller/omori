package com.omori.omorimod.network;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.hector.HectorSettings;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * What HECTOR tells the player's OMORI (ModAttachments.HECTOR). Client -> server: the player chose it (OMORI menu,
 * POCKET, IMPORTANT, HECTOR); server -> client: the player's own, as kept.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record HectorPayload(HectorSettings settings) implements CustomPacketPayload {

    public static final Type<HectorPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "hector"));

    public static final StreamCodec<ByteBuf, HectorPayload> STREAM_CODEC = HectorSettings.STREAM_CODEC.map(HectorPayload::new, HectorPayload::settings);

    /** To the player. */
    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new HectorPayload(player.getData(ModAttachments.HECTOR)));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playBidirectional(TYPE, STREAM_CODEC, HectorPayload::handle);
    }

    private static void handle(HectorPayload payload, IPayloadContext context) {
        context.player().setData(ModAttachments.HECTOR, payload.settings());
    }
}
