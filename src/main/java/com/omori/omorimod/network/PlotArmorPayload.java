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

import java.util.function.Consumer;

/**
 * Server -> client: the player's own PLOT ARMOR (battle/PlotArmor): whether it is ready, how far it is back while
 * used ({@code recharge}, 0 to 1), and for how many ticks it just saved OMORI ("OMORI did not succumb": its face and
 * background in the portrait).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record PlotArmorPayload(boolean ready, float recharge, int savedTicks) implements CustomPacketPayload {

    public static final Type<PlotArmorPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "plot_armor"));

    public static final StreamCodec<FriendlyByteBuf, PlotArmorPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, PlotArmorPayload::ready,
            ByteBufCodecs.FLOAT, PlotArmorPayload::recharge,
            ByteBufCodecs.VAR_INT, PlotArmorPayload::savedTicks,
            PlotArmorPayload::new);

    /** Set by the client code. */
    public static Consumer<PlotArmorPayload> clientHandler = payload -> {
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> clientHandler.accept(payload));
    }
}
