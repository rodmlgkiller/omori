package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import com.omori.omorimod.stranger.Gladius;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Server -> client: STRANGER's GLADIUS called now (stranger/Gladius), to be drawn from the same times; no flowers: all of
 * them gone.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record GladiusPayload(Gladius.Cast cast) implements CustomPacketPayload {

    public static final Type<GladiusPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "gladius"));

    public static final StreamCodec<RegistryFriendlyByteBuf, GladiusPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                Gladius.Cast cast = payload.cast();
                buf.writeVec3(cast.feet());
                buf.writeVec3(cast.way());
                buf.writeDouble(cast.length());
                buf.writeVarInt(cast.flowers().size());
                for (Gladius.Flower flower : cast.flowers()) {
                    buf.writeVec3(flower.at());
                    buf.writeVarInt(flower.delay());
                    buf.writeFloat(flower.size());
                    buf.writeInt(flower.seed());
                }
                buf.writeBoolean(cast.dry());
                buf.writeVarInt(cast.cracks().size());
                for (List<Vec3> crack : cast.cracks()) {
                    buf.writeVarInt(crack.size());
                    crack.forEach(buf::writeVec3);
                }
                buf.writeVarInt(cast.marked());
                buf.writeVarInt(cast.stands());
            },
            buf -> {
                Vec3 feet = buf.readVec3(), way = buf.readVec3();
                double length = buf.readDouble();
                int count = Math.min(buf.readVarInt(), 256);
                List<Gladius.Flower> flowers = new ArrayList<>(count);
                for (int i = 0; i < count; i++) {
                    Vec3 at = buf.readVec3();
                    int delay = buf.readVarInt();
                    float size = buf.readFloat();
                    flowers.add(new Gladius.Flower(at, delay, size, buf.readInt()));
                }
                boolean dry = buf.readBoolean();
                int of = Math.min(buf.readVarInt(), 32);
                List<List<Vec3>> cracks = new ArrayList<>(of);
                for (int i = 0; i < of; i++) {
                    int points = Math.min(buf.readVarInt(), 64);
                    List<Vec3> crack = new ArrayList<>(points);
                    for (int k = 0; k < points; k++) {
                        crack.add(buf.readVec3());
                    }
                    cracks.add(crack);
                }
                int marked = buf.readVarInt();
                return new GladiusPayload(new Gladius.Cast(feet, way, length, flowers, dry, cracks, marked, buf.readVarInt()));
            });


    /** Set by the client (client/stranger/GladiusRenderer). */
    public static Consumer<GladiusPayload> clientHandler = payload -> {
    };

    @Override
    public Type<GladiusPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> clientHandler.accept(payload)));
    }
}
