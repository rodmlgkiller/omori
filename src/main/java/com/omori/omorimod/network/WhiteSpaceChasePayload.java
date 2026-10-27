package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.List;
import java.util.function.Consumer;

/**
 * Server -> client: WHITE SPACE's chase (whitespace/WhiteSpaceChase), as it is: the OMORI chased ({@code omori}, an entity
 * id), when it was cut to ({@code start}, game time; -1: over), where OMORI stands and the way it faced then, and who
 * came after it (entity ids). Sent to everyone in WHITE SPACE, again whenever someone else comes after it meanwhile
 * (client/WhiteSpaceChaseClient plays it).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record WhiteSpaceChasePayload(int omori, long start, Vec3 at, float yaw, List<Integer> chasers) implements CustomPacketPayload {

    public static final Type<WhiteSpaceChasePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "white_space_chase"));

    public static final StreamCodec<FriendlyByteBuf, WhiteSpaceChasePayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.omori);
                buf.writeVarLong(p.start + 1);
                buf.writeDouble(p.at.x);
                buf.writeDouble(p.at.y);
                buf.writeDouble(p.at.z);
                buf.writeFloat(p.yaw);
                buf.writeCollection(p.chasers, FriendlyByteBuf::writeVarInt);
            },
            buf -> new WhiteSpaceChasePayload(buf.readVarInt(), buf.readVarLong() - 1, new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()),
                    buf.readFloat(), buf.readList(FriendlyByteBuf::readVarInt)));

    /** Set by the client (WhiteSpaceChaseClient); never called on a dedicated server. */
    public static Consumer<WhiteSpaceChasePayload> clientHandler = payload -> {
    };

    /** That OMORI's chase over (before its end: it is gone). */
    public static WhiteSpaceChasePayload over(int omori) {
        return new WhiteSpaceChasePayload(omori, -1, Vec3.ZERO, 0, List.of());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> clientHandler.accept(payload));
    }
}
