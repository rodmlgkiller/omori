package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.pocket.PocketUtil;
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

/** Client -> server: use one of this POCKET item (eat a snack), chosen in the POCKET menu. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record UsePocketItemPayload(String itemId) implements CustomPacketPayload {

    public static final Type<UsePocketItemPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "use_pocket_item"));

    public static final StreamCodec<FriendlyByteBuf, UsePocketItemPayload> STREAM_CODEC =
            ByteBufCodecs.STRING_UTF8.<FriendlyByteBuf>cast().map(UsePocketItemPayload::new, UsePocketItemPayload::itemId);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, UsePocketItemPayload::handle);
    }

    private static void handle(UsePocketItemPayload payload, IPayloadContext context) {
        PocketItem item = PocketItem.byId(payload.itemId());
        // (Not while glitching, cracking a structure: defenceless.)
        if (item != null && context.player() instanceof ServerPlayer player && JuiceUtil.isOmori(player)
                && !com.omori.omorimod.tvgirl.StructureCracker.cracking(player) && !PocketUtil.eatFromPocket(player, item)) {
            PocketUtil.sync(player);
        }
    }
}
