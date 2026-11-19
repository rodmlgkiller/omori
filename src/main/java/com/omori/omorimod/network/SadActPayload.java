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
 * Server -> everyone who sees them: something of a SAD OMORI's follow-ups happening (followup/SadFollowUps: DEFENSIVE
 * RECOVERY, STABBING STANCE), for how it is seen meanwhile and for what its own client does of it (client/SadClient):
 * {@code who} doing {@code act} (the numbers below) to {@code target} (an entity's id; -1: nobody), for {@code ticks},
 * with a number of its own ({@code data}: what each act says it is).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record SadActPayload(int who, int target, int act, int ticks, int data) implements CustomPacketPayload {

    /** Nothing any more (over, or cut short). */
    public static final int NONE = 0;
    /**
     * DEFENSIVE RECOVERY: it begins ({@code ticks}: all its time), in neither of its two ways; then, each for what is left
     * of its time: its left hand to its chest ({@link #HEAL}), its knife arm up before its neck ({@link #PARRY}), out of
     * either ({@link #IDLE}).
     */
    public static final int RECOVERY = 1, HEAL = 2, PARRY = 3, IDLE = 4;
    /**
     * ...a blow turned aside ({@code target}: whose, or -1: something shot at it; {@code data}: 1 with sparks, its metal on
     * metal; 2 more: something shot; {@code ticks}: how long its knife's answer lasts); the cut that answers it landed on
     * {@code target}; HEART got back ({@code data}: how much, tenths).
     */
    public static final int PARRIED = 5, CUT = 6, HEALED = 7;
    /**
     * STABBING STANCE: it begins ({@code ticks}: all its time); a stab of it ({@code target}: at whom, or -1: at nothing;
     * {@code ticks}: how long it lasts); that stab landed on {@code target} ({@code data}: 1 on one with no JUICE left).
     */
    public static final int STANCE = 8, STAB = 9, STABBED = 10;

    public static final Type<SadActPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "sad_act"));
    public static final StreamCodec<FriendlyByteBuf, SadActPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SadActPayload::who, ByteBufCodecs.INT, SadActPayload::target,
            ByteBufCodecs.VAR_INT, SadActPayload::act, ByteBufCodecs.VAR_INT, SadActPayload::ticks,
            ByteBufCodecs.INT, SadActPayload::data, SadActPayload::new);

    /** Set by the client (client/SadClient); never called on a dedicated server. */
    public static Consumer<SadActPayload> clientHandler = payload -> {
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
