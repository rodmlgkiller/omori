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
 * Server -> every OMORI about: where SOMETHING watches the one it follows ({@code owner}, its entity id) from, as tall as
 * {@code height} (stalker/SomethingStalker). Only OMORI are told, so only OMORI see it.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record StalkerPayload(int owner, int mode, double x, double y, double z, float height, boolean met) implements CustomPacketPayload {

    /** It comes apart and is gone; it takes shape there (heard); still there (told again); it goes at its OMORI; gone at once. */
    public static final int VANISH = 0, APPEAR = 1, THERE = 2, LUNGE = 3, GONE = 4;
    /** Its OMORI has looked at it for the first time this time round. {@code met}: it has, so it is heard. */
    public static final int SEEN = 5;

    public static final Type<StalkerPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "stalker"));
    public static final StreamCodec<FriendlyByteBuf, StalkerPayload> STREAM_CODEC = StreamCodec.of((buf, p) -> {
        buf.writeVarInt(p.owner);
        buf.writeByte(p.mode);
        buf.writeDouble(p.x);
        buf.writeDouble(p.y);
        buf.writeDouble(p.z);
        buf.writeFloat(p.height);
        buf.writeBoolean(p.met);
    }, buf -> new StalkerPayload(buf.readVarInt(), buf.readByte(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat(),
            buf.readBoolean()));

    /** Set by the client code. */
    public static Consumer<StalkerPayload> clientHandler = payload -> {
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
