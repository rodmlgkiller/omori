package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.DefeatKind;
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
 * facing {@code doorYaw}; {@code hasDoor} false: no room for one), which way ({@code kind}: falling into the void, the
 * door lies under it, its top towards {@code doorYaw}, OMORI in it {@code fallIn} ticks after the start), or it is over
 * ({@code active} false).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record DefeatPayload(int playerId, boolean active, long start, Vec3 origin, boolean hasDoor, Vec3 door, float doorYaw,
                            DefeatKind kind, int fallIn)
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
                buf.writeVarInt(p.kind.ordinal());
                buf.writeVarInt(p.fallIn);
            },
            buf -> new DefeatPayload(buf.readVarInt(), buf.readBoolean(), buf.readVarLong(), VEC3.decode(buf), buf.readBoolean(),
                    VEC3.decode(buf), buf.readFloat(), DefeatKind.values()[buf.readVarInt()], buf.readVarInt()));

    public static DefeatPayload over(int playerId) {
        return new DefeatPayload(playerId, false, 0, Vec3.ZERO, false, Vec3.ZERO, 0, DefeatKind.GROUND, 0);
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
