package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.function.Consumer;

/**
 * Server -> the OMORI chased by SOMETHING (stalker/SomethingChase, client/SomethingChaseClient): where its corridor is
 * ({@code originX}), where SOMETHING is (z) and how fast it comes (blocks a tick), where the corridor ends (its black
 * door; 0: not yet), and (BEGIN) the obstacles: kind, z and free lane, three ints each.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record ChasePayload(int phase, int originX, float something, float speed, int endZ, int[] obstacles) implements CustomPacketPayload {

    /** The intro begins; the chase goes on (told every so often); it stumbled; caught; escaped; nothing of it left. */
    public static final int BEGIN = 0, RUN = 1, STUMBLE = 2, CAUGHT = 3, ESCAPED = 4, OVER = 5;
    /** SOMETHING surges at it. */
    public static final int LUNGE = 6;
    /** An arm bursts out: obstacles = its z, where from, the lanes it takes (bits). */
    public static final int BURST = 7;
    /** A scare: obstacles = which, whether the obstacles moved, and if so all of them again (as BEGIN's). */
    public static final int SCARE = 8;

    public static final Type<ChasePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "chase"));
    public static final StreamCodec<FriendlyByteBuf, ChasePayload> STREAM_CODEC = StreamCodec.of((buf, p) -> {
        buf.writeByte(p.phase);
        buf.writeInt(p.originX);
        buf.writeFloat(p.something);
        buf.writeFloat(p.speed);
        buf.writeVarInt(p.endZ);
        buf.writeVarIntArray(p.obstacles);
    }, buf -> new ChasePayload(buf.readByte(), buf.readInt(), buf.readFloat(), buf.readFloat(), buf.readVarInt(), buf.readVarIntArray()));

    /** Set by the client code. */
    public static Consumer<ChasePayload> clientHandler = payload -> {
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
