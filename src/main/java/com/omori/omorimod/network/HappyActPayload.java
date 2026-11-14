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
 * Server -> everyone who sees them: something of a HAPPY OMORI's follow-ups happening (followup/HappyFollowUps: SPRINT,
 * TRICKSHOT, FRENZY), for how it and whoever it is done to are seen meanwhile and for what its own client does of it
 * (client/HappyClient): {@code who} doing {@code act} (the numbers below) to {@code target} (an entity's id; -1: nobody),
 * for {@code ticks}, with a number of its own ({@code data}: what each act says it is).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record HappyActPayload(int who, int target, int act, int ticks, int data) implements CustomPacketPayload {

    /** Nothing any more (over, or cut short). */
    public static final int NONE = 0;
    /**
     * SPRINT: it goes faster as it runs (its run seen so, for as long as it lasts); its dash past its target's side, its
     * knife cutting it as it goes by (always with its target on its right: its knife hand's side).
     */
    public static final int SPRINT = 1, DASH = 2;
    /**
     * TRICKSHOT: its knife thrown ({@code data}: how long it flies, ticks, from the tick it leaves its hand); its run at
     * whom it threw it at ({@code data}: how far it has to go, tenths of a block); its leap and drop kick ({@code data}: how
     * hard, 0 to 100); its knife back in its hand with a glitch (it killed whom it was thrown at, or its run came to
     * nothing); and whom its knife is in: knocked back, then held where it stops.
     */
    public static final int THROW = 3, CHARGE = 4, DROPKICK = 5, GLITCH = 6, PINNED = 7;
    /**
     * FRENZY: set to take off; its run ({@code data}: 1 once it is slowing down to stop, nobody hit); driving whom it hit
     * on before it, cut after cut; one of those cuts ({@code data}: which of its marks', followup/FrenzyChart's own
     * number: which way it goes is that mark's own; no time of its own: now); its
     * last cut, the one that throws; slipping, rolling, its knife in the ground; and whom it drives on before it.
     */
    public static final int WINDUP = 8, RUN = 9, PUSH = 10, CUT = 11, FINISH = 12, FAIL = 13, PUSHED = 14;

    public static final Type<HappyActPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "happy_act"));
    public static final StreamCodec<FriendlyByteBuf, HappyActPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, HappyActPayload::who, ByteBufCodecs.INT, HappyActPayload::target,
            ByteBufCodecs.VAR_INT, HappyActPayload::act, ByteBufCodecs.VAR_INT, HappyActPayload::ticks,
            ByteBufCodecs.INT, HappyActPayload::data, HappyActPayload::new);

    /** Set by the client (client/HappyClient); never called on a dedicated server. */
    public static Consumer<HappyActPayload> clientHandler = payload -> {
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
