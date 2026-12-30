package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Server -> everyone (classes/OmoriUnmask): which OMORI players are seen as of no OMORI class, and from which tick of the
 * world it begins to flicker to that.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record OmoriUnmaskPayload(Map<UUID, Long> since) implements CustomPacketPayload {

    public static final Type<OmoriUnmaskPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "omori_unmask"));
    public static final StreamCodec<FriendlyByteBuf, OmoriUnmaskPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.map(HashMap::new, UUIDUtil.STREAM_CODEC, ByteBufCodecs.VAR_LONG), OmoriUnmaskPayload::since,
            OmoriUnmaskPayload::new);

    /** The client's copy. */
    private static final Map<UUID, Long> CLIENT = new HashMap<>();

    /** Client: the tick its flicker began at, or null: it is seen as it is. */
    @Nullable
    public static Long client(UUID id) {
        return CLIENT.get(id);
    }

    /** Client: all of them. */
    public static Map<UUID, Long> clientAll() {
        return CLIENT;
    }

    /** Client: forgotten with the world. */
    public static void clientClear() {
        CLIENT.clear();
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> {
            CLIENT.clear();
            CLIENT.putAll(payload.since());
        }));
    }
}
