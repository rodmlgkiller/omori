package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.OmoriAvatar;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Server -> everyone (classes/OmoriRoster): which players are OMORI, and how each looks (its avatar's ordinal), for
 * the player list's faces (wherever those players are, near or not).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record OmoriRosterPayload(Map<UUID, Integer> avatars) implements CustomPacketPayload {

    public static final Type<OmoriRosterPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "omori_roster"));
    public static final StreamCodec<FriendlyByteBuf, OmoriRosterPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.map(HashMap::new, UUIDUtil.STREAM_CODEC, ByteBufCodecs.VAR_INT), OmoriRosterPayload::avatars,
            OmoriRosterPayload::new);

    /** The client's copy. */
    private static final Map<UUID, Integer> CLIENT = new HashMap<>();

    /** Client: how the OMORI player {@code id} looks, or null if it isn't one (as far as this client was told). */
    @javax.annotation.Nullable
    public static OmoriAvatar clientAvatar(UUID id) {
        Integer ordinal = CLIENT.get(id);
        return ordinal == null || ordinal < 0 || ordinal >= OmoriAvatar.values().length ? null : OmoriAvatar.values()[ordinal];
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
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> {
            CLIENT.clear();
            CLIENT.putAll(payload.avatars());
        });
    }
}
