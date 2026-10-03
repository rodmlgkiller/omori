package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.charm.CharmUtil;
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

/** Client -> server: wear this owned charm ("" = take the worn one off), chosen in the OMORI menu. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record EquipCharmPayload(String charmId) implements CustomPacketPayload {

    public static final Type<EquipCharmPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "equip_charm"));

    public static final StreamCodec<FriendlyByteBuf, EquipCharmPayload> STREAM_CODEC =
            ByteBufCodecs.STRING_UTF8.<FriendlyByteBuf>cast().map(EquipCharmPayload::new, EquipCharmPayload::charmId);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, EquipCharmPayload::handle);
    }

    private static void handle(EquipCharmPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && !CharmUtil.equip(player, payload.charmId())) {
            // Out of date client: send it the real state back.
            CharmUtil.sync(player);
        }
    }
}
