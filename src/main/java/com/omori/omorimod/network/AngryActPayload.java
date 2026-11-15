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
 * Server -> everyone who sees them: something of an ANGRY OMORI's follow-ups happening (followup/AngryFollowUps: CRIPPLING
 * STAB, LACERATION, TERMINATE), for how it and whoever it is done to are seen meanwhile and for what its own client does
 * of it (client/AngryClient): {@code who} doing {@code act} (the numbers below) to {@code target} (an entity's id; -1:
 * nobody), for {@code ticks}, with a number of its own ({@code data}: what each act says it is).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record AngryActPayload(int who, int target, int act, int ticks, int data) implements CustomPacketPayload {

    /** Nothing any more (over, or cut short). */
    public static final int NONE = 0;
    /** CRIPPLING STAB: its stab on whom its knife just hit. */
    public static final int STAB = 1;
    /** LACERATION: its arm drawn back across itself, then its cut from its left to its right, through all that is before it. */
    public static final int LACERATE = 2;
    /**
     * TERMINATE: behind its arms, its wrath growing ({@code data}: its wrath so far, hundredths); its wrath as it grows
     * (no time of its own: {@code data} its wrath now, hundredths; {@code ticks}: what of it came from what it has taken,
     * thousandths, for its own client's count of it); behind its arms no longer, its wrath kept ({@code data}: that) until
     * its knife hits someone; what it does to that one ({@code data}: its wrath, hundredths); and the player it is done to
     * ({@code target}: who does it).
     */
    public static final int GUARD = 3, WRATH = 4, PRIMED = 5, EXECUTE = 6, EXECUTED = 7;

    public static final Type<AngryActPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "angry_act"));
    public static final StreamCodec<FriendlyByteBuf, AngryActPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, AngryActPayload::who, ByteBufCodecs.INT, AngryActPayload::target,
            ByteBufCodecs.VAR_INT, AngryActPayload::act, ByteBufCodecs.VAR_INT, AngryActPayload::ticks,
            ByteBufCodecs.INT, AngryActPayload::data, AngryActPayload::new);

    /** Set by the client (client/AngryClient); never called on a dedicated server. */
    public static Consumer<AngryActPayload> clientHandler = payload -> {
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
