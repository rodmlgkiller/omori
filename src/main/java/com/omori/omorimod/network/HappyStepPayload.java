package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.followup.HappyFollowUps;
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
 * Client -> server: what its player's own client has come to in one of a HAPPY OMORI's follow-ups, which it moves itself
 * (followup/HappyFollowUps#step): its TRICKSHOT's run is near enough whom its knife is in to leap ({@link #LEAP}), or has
 * come to nothing (in its way, a wall, a drop: {@link #STUCK}); one of its FRENZY's marks hit or missed ({@link #NOTE}:
 * {@code data} which one, {@code more} 1 hit, 0 missed).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record HappyStepPayload(int step, int data, int more) implements CustomPacketPayload {

    public static final int LEAP = 0, STUCK = 1, NOTE = 2;

    public static final Type<HappyStepPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "happy_step"));
    public static final StreamCodec<FriendlyByteBuf, HappyStepPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, HappyStepPayload::step, ByteBufCodecs.VAR_INT, HappyStepPayload::data,
            ByteBufCodecs.VAR_INT, HappyStepPayload::more, HappyStepPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, HappyStepPayload::handle);
    }

    private static void handle(HappyStepPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                HappyFollowUps.step(player, payload.step(), payload.data(), payload.more());
            }
        });
    }
}
