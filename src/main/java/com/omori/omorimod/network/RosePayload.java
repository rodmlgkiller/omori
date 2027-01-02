package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import com.omori.omorimod.stranger.Roses;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Server -> client: STRANGER's ROSE bushes called now (stranger/Roses), to be drawn from the same times; empty: all of
 * them gone.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record RosePayload(List<Roses.Bush> bushes) implements CustomPacketPayload {

    public static final Type<RosePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "roses"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RosePayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.bushes().size());
                for (Roses.Bush bush : payload.bushes()) {
                    buf.writeVec3(bush.at());
                    buf.writeVarInt(bush.delay());
                    buf.writeInt(bush.seed());
                    buf.writeBoolean(bush.dry());
                    buf.writeVarInt(bush.path().size());
                    bush.path().forEach(buf::writeVec3);
                    buf.writeVarInt(bush.marked());
                }
            },
            buf -> {
                int count = Math.min(buf.readVarInt(), 256);
                List<Roses.Bush> bushes = new ArrayList<>(count);
                for (int i = 0; i < count; i++) {
                    Vec3 at = buf.readVec3();
                    int delay = buf.readVarInt(), seed = buf.readInt();
                    boolean dry = buf.readBoolean();
                    int points = Math.min(buf.readVarInt(), 32);
                    List<Vec3> path = new ArrayList<>(points);
                    for (int k = 0; k < points; k++) {
                        path.add(buf.readVec3());
                    }
                    bushes.add(new Roses.Bush(at, delay, seed, dry, path, buf.readVarInt()));
                }
                return new RosePayload(bushes);
            });


    /** Set by the client (client/stranger/RosesRenderer). */
    public static Consumer<RosePayload> clientHandler = payload -> {
    };

    @Override
    public Type<RosePayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> clientHandler.accept(payload)));
    }
}
