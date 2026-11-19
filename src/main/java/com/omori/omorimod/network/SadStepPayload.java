package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.followup.SadFollowUps;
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
 * Client -> server: what its player does in a SAD OMORI's follow-up (followup/SadFollowUps#step; client/SadClient): which
 * of DEFENSIVE RECOVERY's two ways its keys ask for now ({@link #MODE}: {@code data} SadFollowUps.NO_MODE, HEALS or
 * PARRIES: its attack key held, its use key held, neither), or a stab of its STABBING STANCE at nothing ({@link #STAB}:
 * one at someone is that one's hit itself).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record SadStepPayload(int step, int data) implements CustomPacketPayload {

    public static final int MODE = 0, STAB = 1;

    public static final Type<SadStepPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "sad_step"));
    public static final StreamCodec<FriendlyByteBuf, SadStepPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SadStepPayload::step, ByteBufCodecs.VAR_INT, SadStepPayload::data, SadStepPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, SadStepPayload::handle);
    }

    private static void handle(SadStepPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                SadFollowUps.step(player, payload.step(), payload.data());
            }
        });
    }
}
