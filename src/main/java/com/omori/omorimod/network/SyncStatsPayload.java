package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.ConfigSync;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server -> client: OMORI's tables (omori-server.toml, as it is) once they have changed (OmoriStatsApplier): NeoForge only
 * sends them as one comes in, and a client shows an OMORI's stats and what its knife hits for out of its own.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record SyncStatsPayload(String file, byte[] contents) implements CustomPacketPayload {

    public static final Type<SyncStatsPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "sync_stats"));

    public static final StreamCodec<FriendlyByteBuf, SyncStatsPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SyncStatsPayload::file, ByteBufCodecs.BYTE_ARRAY, SyncStatsPayload::contents, SyncStatsPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, SyncStatsPayload::handle);
    }

    /** (The world's own player has them already: NeoForge leaves it alone.) */
    private static void handle(SyncStatsPayload payload, IPayloadContext context) {
        ConfigSync.receiveSyncedConfig(payload.contents, payload.file);
    }
}
