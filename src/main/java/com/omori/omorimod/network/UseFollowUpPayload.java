package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.followup.FollowUp;
import com.omori.omorimod.followup.HappyFollowUps;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client -> server: its player uses a follow-up that is done to someone picked (FollowUp's place: TRICKSHOT) on that one
 * (an entity's id), picked as a skill's target is (client/SkillTargeting): followup/HappyFollowUps#use.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record UseFollowUpPayload(int followUp, int target) implements CustomPacketPayload {

    public static final Type<UseFollowUpPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "use_follow_up"));
    public static final StreamCodec<FriendlyByteBuf, UseFollowUpPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, UseFollowUpPayload::followUp, ByteBufCodecs.VAR_INT, UseFollowUpPayload::target, UseFollowUpPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, UseFollowUpPayload::handle);
    }

    private static void handle(UseFollowUpPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            FollowUp what = FollowUp.byOrdinal(payload.followUp());
            if (what != null && context.player() instanceof ServerPlayer player && player.level().getEntity(payload.target()) instanceof LivingEntity target) {
                HappyFollowUps.use(player, what, target);
            }
        });
    }
}
