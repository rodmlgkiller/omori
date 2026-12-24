package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.juice.Juice;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server -> client: the JUICE of someone near, whose bar the receiving player sees over it (juice/JuiceSync); {@code shown}
 * false: not any more.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record EntityJuicePayload(int entityId, boolean shown, Juice juice) implements CustomPacketPayload {

    public static final Type<EntityJuicePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "entity_juice"));

    public static final StreamCodec<FriendlyByteBuf, EntityJuicePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, EntityJuicePayload::entityId,
            ByteBufCodecs.BOOL, EntityJuicePayload::shown,
            Juice.STREAM_CODEC, EntityJuicePayload::juice,
            EntityJuicePayload::new);

    /** Client: whose bars are seen, by entity id. */
    public static final Map<Integer, Juice> CLIENT = new ConcurrentHashMap<>();

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, EntityJuicePayload::handle);
    }

    private static void handle(EntityJuicePayload payload, IPayloadContext context) {
        if (payload.shown) {
            CLIENT.put(payload.entityId, payload.juice);
        } else {
            CLIENT.remove(payload.entityId);
        }
    }
}
