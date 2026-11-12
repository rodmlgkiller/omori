package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.followup.FollowUp;
import com.omori.omorimod.followup.FollowUps;
import net.minecraft.Util;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import javax.annotation.Nullable;

/**
 * Server -> client: the receiving player's own follow-ups (followup/FollowUps): how far it has come ({@code stage}: 0 THE
 * ABYSS's red sphere not found, 1 absorbed and TV GIRL waiting for it, 2 it has them), which one it has ready now
 * ({@code ready}: one more than FollowUp's place, 0 none) and for how many ticks more (TRIP; 0: until it happens).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record FollowUpStatePayload(int stage, int ready, int ticks) implements CustomPacketPayload {

    public static final Type<FollowUpStatePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "follow_up_state"));
    public static final StreamCodec<FriendlyByteBuf, FollowUpStatePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FollowUpStatePayload::stage, ByteBufCodecs.VAR_INT, FollowUpStatePayload::ready,
            ByteBufCodecs.VAR_INT, FollowUpStatePayload::ticks, FollowUpStatePayload::new);

    /** As this client was last told. */
    private static volatile int knownStage, knownArmed = -1;
    /** When what it has ready stops being so (Util.getMillis; 0: when it happens). */
    private static volatile long armedUntil;

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, FollowUpStatePayload::handle);
    }

    private static void handle(FollowUpStatePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            knownStage = payload.stage();
            knownArmed = payload.ready() - 1;
            armedUntil = payload.ticks() > 0 ? Util.getMillis() + payload.ticks() * 50L : 0;
        });
    }

    /** What is sent for "none ready" ({@code ready} is sent one more than FollowUp's place: no negative numbers on the wire). */
    public static FollowUpStatePayload of(int stage, @Nullable FollowUp armed, int ticks) {
        return new FollowUpStatePayload(stage, armed == null ? 0 : armed.ordinal() + 1, ticks);
    }

    /** How far this client's player has come with THE ABYSS's red sphere (FollowUps.NONE, ABSORBED, UNLOCKED). */
    public static int knownStage() {
        return knownStage;
    }

    /** Whether this client's player has its follow-ups. */
    public static boolean unlocked() {
        return knownStage >= FollowUps.UNLOCKED;
    }

    /** The follow-up this client's player has ready now, or null. */
    @Nullable
    public static FollowUp armed() {
        return FollowUp.byOrdinal(knownArmed);
    }

    /** How long what it has ready stays so (ms; -1: until it happens). */
    public static long armedLeftMs() {
        return armedUntil == 0 ? -1 : Math.max(0, armedUntil - Util.getMillis());
    }

    /** For tests and leaving a world: as if never told. */
    public static void forget() {
        knownStage = 0;
        knownArmed = -1;
        armedUntil = 0;
    }
}
