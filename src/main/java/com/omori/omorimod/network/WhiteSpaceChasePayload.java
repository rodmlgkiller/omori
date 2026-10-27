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
 * id), when it was cut to ({@code start}, game time; -1: over), where OMORI stands and the way it faced then, who came
 * after it (entity ids), and of them those no client has (/whitespace chase's, made up: drawn as stand-ins there). Sent
 * to everyone in WHITE SPACE, again whenever someone else comes after it meanwhile (client/WhiteSpaceChaseClient plays it).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record WhiteSpaceChasePayload(int omori, long start, Vec3 at, float yaw, List<Integer> chasers, List<StandIn> standIns)
        implements CustomPacketPayload {

    /** Someone after OMORI who isn't really there: its entity id, its name, where it stands, the way it faces. */
    public record StandIn(int id, String name, Vec3 at, float yaw) {
    }

    public static final Type<WhiteSpaceChasePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "white_space_chase"));

    public static final StreamCodec<FriendlyByteBuf, WhiteSpaceChasePayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.omori);
                buf.writeVarLong(p.start + 1);
                writeVec(buf, p.at);
                buf.writeFloat(p.yaw);
                buf.writeCollection(p.chasers, FriendlyByteBuf::writeVarInt);
                buf.writeCollection(p.standIns, (b, s) -> {
                    b.writeVarInt(s.id);
                    b.writeUtf(s.name);
                    writeVec(b, s.at);
                    b.writeFloat(s.yaw);
                });
            },
            buf -> new WhiteSpaceChasePayload(buf.readVarInt(), buf.readVarLong() - 1, readVec(buf), buf.readFloat(),
                    buf.readList(FriendlyByteBuf::readVarInt),
                    buf.readList(b -> new StandIn(b.readVarInt(), b.readUtf(), readVec(b), b.readFloat()))));

    /** Set by the client (WhiteSpaceChaseClient); never called on a dedicated server. */
    public static Consumer<WhiteSpaceChasePayload> clientHandler = payload -> {
    };

    private static void writeVec(FriendlyByteBuf buf, Vec3 v) {
        buf.writeDouble(v.x);
        buf.writeDouble(v.y);
        buf.writeDouble(v.z);
    }

    private static Vec3 readVec(FriendlyByteBuf buf) {
        return new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    /** That OMORI's chase over (before its end: it is gone). */
    public static WhiteSpaceChasePayload over(int omori) {
        return new WhiteSpaceChasePayload(omori, -1, Vec3.ZERO, 0, List.of(), List.of());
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
