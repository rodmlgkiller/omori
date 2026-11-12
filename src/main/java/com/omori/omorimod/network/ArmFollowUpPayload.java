package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.followup.FollowUp;
import com.omori.omorimod.followup.FollowUps;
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

/** Client -> server: its player chose a follow-up on its skill wheel (FollowUp's place): made ready (followup/FollowUps). */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record ArmFollowUpPayload(int followUp) implements CustomPacketPayload {

    public static final Type<ArmFollowUpPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "arm_follow_up"));
    public static final StreamCodec<FriendlyByteBuf, ArmFollowUpPayload> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.<FriendlyByteBuf>cast().map(ArmFollowUpPayload::new, ArmFollowUpPayload::followUp);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, ArmFollowUpPayload::handle);
    }

    private static void handle(ArmFollowUpPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            FollowUp what = FollowUp.byOrdinal(payload.followUp());
            if (what != null && context.player() instanceof ServerPlayer player) {
                FollowUps.choose(player, what);
            }
        });
    }
}
