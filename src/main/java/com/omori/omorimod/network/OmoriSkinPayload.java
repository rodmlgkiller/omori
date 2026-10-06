package com.omori.omorimod.network;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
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
 * How an omori player looks (ModAttachments.OMORI_SKIN). Client -> server: the player chose it in the OMORI menu
 * ({@code playerId} is ignored); server -> client: player {@code playerId}'s choice, for everyone who sees it.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record OmoriSkinPayload(int playerId, boolean omoriSkin) implements CustomPacketPayload {

    public static final Type<OmoriSkinPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "omori_skin"));

    public static final StreamCodec<FriendlyByteBuf, OmoriSkinPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, OmoriSkinPayload::playerId,
            ByteBufCodecs.BOOL, OmoriSkinPayload::omoriSkin,
            OmoriSkinPayload::new);

    public static OmoriSkinPayload of(Player player) {
        return new OmoriSkinPayload(player.getId(), player.getData(ModAttachments.OMORI_SKIN));
    }

    /** To the player and everyone who sees it. */
    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, of(player));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playBidirectional(TYPE, STREAM_CODEC, OmoriSkinPayload::handle);
    }

    private static void handle(OmoriSkinPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            player.setData(ModAttachments.OMORI_SKIN, payload.omoriSkin());
            sync(player);
        } else {
            Entity entity = context.player().level().getEntity(payload.playerId());
            if (entity instanceof Player player) {
                player.setData(ModAttachments.OMORI_SKIN, payload.omoriSkin());
            }
        }
    }
}
