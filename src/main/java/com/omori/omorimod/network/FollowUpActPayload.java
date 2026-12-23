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
 * Server -> everyone who sees them: a follow-up happening (followup/FollowUps), for how its OMORI and whoever it is done
 * to are seen meanwhile (client/FollowUpClient): {@code who} doing {@code act} (the ACT_ numbers there) to
 * {@code target} (an entity's id; -1: nobody), begun at {@code start} (the level's game time), lasting {@code ticks}.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record FollowUpActPayload(int who, int target, int act, long start, int ticks) implements CustomPacketPayload {

    /**
     * What is seen: OMORI's two more cuts; its run and shove; its FINAL STRIKE (it and its target held still); someone
     * shoved over (down, then up again, held still); someone held still while FINAL STRIKE's cuts fall on it; nothing any
     * more (over early); someone thrown down harder than a TRIP throws ({@link #DOWN_HARD}: 6 is the client's own, the red
     * sphere drawn into its player); someone thrown straight up, to come down on its back from higher ({@link #DOWN_HIGH});
     * someone held down on its back under a faceless one, until told otherwise, then up again; someone held by its leg
     * (faceless/Grip: neither can leave its place, both can hit).
     */
    public static final int ATTACK_AGAIN = 0, TRIP = 1, FINAL_STRIKE = 2, DOWN = 3, HELD = 4, NONE = 5, DOWN_HARD = 7, DOWN_HIGH = 8, PINNED = 9, UP = 10, GRABBED = 11;
    /** Lasting till told that it is over (ticks: a day of it). */
    public static final int UNTIL_TOLD = 24 * 60 * 60 * 20;

    public static final Type<FollowUpActPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "follow_up_act"));
    public static final StreamCodec<FriendlyByteBuf, FollowUpActPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FollowUpActPayload::who, ByteBufCodecs.INT, FollowUpActPayload::target,
            ByteBufCodecs.VAR_INT, FollowUpActPayload::act, ByteBufCodecs.VAR_LONG, FollowUpActPayload::start,
            ByteBufCodecs.VAR_INT, FollowUpActPayload::ticks, FollowUpActPayload::new);

    /** Set by the client (client/FollowUpClient); never called on a dedicated server. */
    public static Consumer<FollowUpActPayload> clientHandler = payload -> {
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> clientHandler.accept(payload)));
    }
}
