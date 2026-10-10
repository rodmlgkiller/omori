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

import java.util.function.Consumer;

/**
 * Server -> the defeated OMORI and everyone who sees it (battle/OmoriDefeat): its defeat started at game time
 * {@code start} ({@code active}), where it fell ({@code origin}) and where the WHITE DOOR comes for it ({@code door},
 * facing {@code doorYaw}; {@code hasDoor} false: no room for one; {@code fall}: falling into the void, the door lying
 * under it, its top towards {@code doorYaw}, OMORI in it {@code fallIn} ticks after the start; {@code stand}: in WHITE
 * SPACE already, it gets up again where it is), or it is over ({@code active} false).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record DefeatPayload(int playerId, boolean active, long start, Vec3 origin, boolean hasDoor, Vec3 door, float doorYaw,
                            boolean fall, int fallIn, boolean stand)
        implements CustomPacketPayload {

    public static final Type<DefeatPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "defeat"));

    private static final StreamCodec<FriendlyByteBuf, Vec3> VEC3 = StreamCodec.of(
            (buf, v) -> {
                buf.writeDouble(v.x);
                buf.writeDouble(v.y);
                buf.writeDouble(v.z);
            },
            buf -> new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()));

    public static final StreamCodec<FriendlyByteBuf, DefeatPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.playerId);
                buf.writeBoolean(p.active);
                buf.writeVarLong(p.start);
                VEC3.encode(buf, p.origin);
                buf.writeBoolean(p.hasDoor);
                VEC3.encode(buf, p.door);
                buf.writeFloat(p.doorYaw);
                buf.writeBoolean(p.fall);
                buf.writeVarInt(p.fallIn);
                buf.writeBoolean(p.stand);
            },
            buf -> new DefeatPayload(buf.readVarInt(), buf.readBoolean(), buf.readVarLong(), VEC3.decode(buf), buf.readBoolean(),
                    VEC3.decode(buf), buf.readFloat(), buf.readBoolean(), buf.readVarInt(), buf.readBoolean()));

    public static DefeatPayload over(int playerId) {
        return new DefeatPayload(playerId, false, 0, Vec3.ZERO, false, Vec3.ZERO, 0, false, 0, false);
    }

    /** Set by the client code. */
    public static Consumer<DefeatPayload> clientHandler = payload -> {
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
