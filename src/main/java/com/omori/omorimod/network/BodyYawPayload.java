package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriDefeat;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client -> server: the way the player's body faces as its own client shows it ({@code yaw}, degrees; sent as it turns,
 * client/DefeatClient), which the server's own reckoning of it may not match: where OMORI's door comes, before it
 * (battle/OmoriDefeat).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record BodyYawPayload(float yaw) implements CustomPacketPayload {

    public static final Type<BodyYawPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "body_yaw"));
    public static final StreamCodec<FriendlyByteBuf, BodyYawPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, BodyYawPayload::yaw, BodyYawPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, BodyYawPayload::handle);
    }

    private static void handle(BodyYawPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && Float.isFinite(payload.yaw())) {
            OmoriDefeat.bodyYaw(player, payload.yaw());
        }
    }
}
