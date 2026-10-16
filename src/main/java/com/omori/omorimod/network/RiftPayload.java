package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.rift.GlitchRift;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.function.Consumer;

/**
 * Server -> client: a GLITCH RIFT (rift/GlitchRift) as it is now: its phase ({@code phase}: GlitchRift.Phase's ordinal,
 * or {@link #GONE}) and how long it has been in it (ticks), its shape, where it lies. Sent to everyone as it changes,
 * and all of them to whoever comes to the Overworld.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record RiftPayload(int id, int phase, int ticksIn, int map, int x0, int y0, int w, int h, long[] mask, int originX, int floorY,
                          int originZ, int top, long seed) implements CustomPacketPayload {

    /** It is gone (the rest of it doesn't matter). */
    public static final int GONE = -1;

    public static final Type<RiftPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "rift"));

    public static final StreamCodec<FriendlyByteBuf, RiftPayload> STREAM_CODEC = StreamCodec.ofMember(RiftPayload::write, RiftPayload::read);

    /** Set by the client (client/RiftClient); never called on a dedicated server. */
    public static Consumer<RiftPayload> clientHandler = payload -> {
    };

    public static RiftPayload of(GlitchRift rift, long now) {
        return new RiftPayload(rift.id, rift.phase.ordinal(), (int) Math.max(0, now - rift.since), rift.map, rift.x0, rift.y0, rift.w, rift.h,
                rift.maskBits(), rift.originX, rift.floorY, rift.originZ, rift.top, rift.seed);
    }

    public static RiftPayload gone(int id) {
        return new RiftPayload(id, GONE, 0, 0, 0, 0, 0, 0, new long[0], 0, 0, 0, 0, 0);
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeVarInt(id);
        buf.writeVarInt(phase);
        buf.writeVarInt(ticksIn);
        buf.writeVarInt(map);
        buf.writeVarInt(x0);
        buf.writeVarInt(y0);
        buf.writeVarInt(w);
        buf.writeVarInt(h);
        buf.writeLongArray(mask);
        buf.writeInt(originX);
        buf.writeInt(floorY);
        buf.writeInt(originZ);
        buf.writeInt(top);
        buf.writeLong(seed);
    }

    private static RiftPayload read(FriendlyByteBuf buf) {
        return new RiftPayload(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readVarInt(), buf.readLongArray(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readLong());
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
