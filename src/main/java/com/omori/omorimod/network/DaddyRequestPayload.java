package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Client -> server: what is asked of DADDY LONGLEGS (client/DaddyScreen): a CHARM (its id), or so many of a lost thing (one
 * of it); the server decides (headspace/DaddyLongLegs.request).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record DaddyRequestPayload(int kind, String charm, ItemStack item, long count) implements CustomPacketPayload {

    public static final Type<DaddyRequestPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "daddy_request"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DaddyRequestPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, DaddyRequestPayload::kind, ByteBufCodecs.STRING_UTF8, DaddyRequestPayload::charm,
            ItemStack.OPTIONAL_STREAM_CODEC, DaddyRequestPayload::item, ByteBufCodecs.VAR_LONG, DaddyRequestPayload::count, DaddyRequestPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                com.omori.omorimod.headspace.DaddyLongLegs.request(player, payload.kind(), payload.charm(), payload.item(), payload.count());
            }
        });
    }
}
