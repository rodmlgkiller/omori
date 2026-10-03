package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server -> omori client: whether entity {@code entityId} is invulnerable. Vanilla never sends that flag, and omori
 * players don't get health bars over invulnerable entities.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record InvulnerablePayload(int entityId, boolean invulnerable) implements CustomPacketPayload {

    public static final Type<InvulnerablePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "invulnerable"));

    public static final StreamCodec<FriendlyByteBuf, InvulnerablePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, InvulnerablePayload::entityId,
            ByteBufCodecs.BOOL, InvulnerablePayload::invulnerable,
            InvulnerablePayload::new);

    /** Client side copy: ids of the invulnerable entities around the local player. */
    public static final Set<Integer> CLIENT_INVULNERABLE = ConcurrentHashMap.newKeySet();

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> {
            if (payload.invulnerable()) {
                CLIENT_INVULNERABLE.add(payload.entityId());
            } else {
                CLIENT_INVULNERABLE.remove(payload.entityId());
            }
        });
    }
}
