package com.omori.omorimod.network;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.OmoriAvatar;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * How an omori player looks (ModAttachments.AVATAR). Client -> server: the player chose it in the OMORI menu
 * ({@code playerId} is ignored); server -> client: player {@code playerId}'s choice, for everyone who sees it.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record AvatarPayload(int playerId, OmoriAvatar avatar) implements CustomPacketPayload {

    public static final Type<AvatarPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "avatar"));

    public static final StreamCodec<FriendlyByteBuf, AvatarPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, AvatarPayload::playerId,
            ByteBufCodecs.VAR_INT.map(i -> OmoriAvatar.values()[Math.floorMod(i, OmoriAvatar.values().length)], OmoriAvatar::ordinal),
            AvatarPayload::avatar,
            AvatarPayload::new);

    public static AvatarPayload of(Player player) {
        return new AvatarPayload(player.getId(), player.getData(ModAttachments.AVATAR));
    }

    /** To the player and everyone who sees it. */
    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, of(player));
        com.omori.omorimod.classes.OmoriRoster.broadcast(player.server);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playBidirectional(TYPE, STREAM_CODEC, AvatarPayload::handle);
    }

    private static void handle(AvatarPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            player.setData(ModAttachments.AVATAR, payload.avatar());
            sync(player);
        } else {
            Entity entity = context.player().level().getEntity(payload.playerId());
            if (entity instanceof Player player) {
                player.setData(ModAttachments.AVATAR, payload.avatar());
            }
        }
    }
}
