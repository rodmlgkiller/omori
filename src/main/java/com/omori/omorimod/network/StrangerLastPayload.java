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
 * Server -> client: STRANGER's last stand (stranger/StrangerLastStand). {@code stranger}: its entity; {@code other}: the
 * one it looks at, or whom one of its tendrils has just struck (-1: nobody); {@code at}: the game time it began at (a
 * blow's: when it struck); {@code center}: where it is down; {@code crack}: the middle of where the ceiling breaks, over
 * it; {@code axis}: the way the break is long (level, the cutscene's: from whom it is for towards STRANGER); {@code min},
 * {@code max}: the room it is in (its floor the box's bottom, its ceiling its top); {@code players}: whom the cutscene is
 * shown to (their entities). The client registers itself in {@link #clientHandler}.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record StrangerLastPayload(int kind, int stranger, int other, long at, Vec3 center, Vec3 crack, Vec3 axis, Vec3 min, Vec3 max,
                                  int[] players) implements CustomPacketPayload {

    /**
     * Down, its tendrils whipping and its rings; it looks up at {@code other} and speaks; the cutscene; over, the fight
     * begun again; one of its tendrils has struck {@code other}.
     */
    public static final int ATTACK = 0, LOOK = 1, CUTSCENE = 2, END = 3, HIT = 4;

    public static final Type<StrangerLastPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "stranger_last"));

    public static final StreamCodec<FriendlyByteBuf, StrangerLastPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, p) -> {
                buffer.writeVarInt(p.kind);
                buffer.writeVarInt(p.stranger);
                buffer.writeVarInt(p.other);
                buffer.writeVarLong(p.at);
                buffer.writeVec3(p.center);
                buffer.writeVec3(p.crack);
                buffer.writeVec3(p.axis);
                buffer.writeVec3(p.min);
                buffer.writeVec3(p.max);
                buffer.writeVarIntArray(p.players);
            },
            buffer -> new StrangerLastPayload(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(), buffer.readVarLong(),
                    buffer.readVec3(), buffer.readVec3(), buffer.readVec3(), buffer.readVec3(), buffer.readVec3(), buffer.readVarIntArray()));

    /** Set by the client (client/LastStandClient); never called on a dedicated server. */
    public static Consumer<StrangerLastPayload> clientHandler = payload -> {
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
