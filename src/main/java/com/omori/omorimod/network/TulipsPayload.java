package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.stranger.Tulips;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Server to client: STRANGER's tulips called (stranger/Tulips): the way their rows go, when and where each comes up, to be
 * drawn from the same times; with no rows, all of them gone.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record TulipsPayload(Tulips.Cast cast) implements CustomPacketPayload {

    public static final Type<TulipsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "tulips"));

    public static final StreamCodec<RegistryFriendlyByteBuf, TulipsPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                Tulips.Cast cast = payload.cast();
                buf.writeVec3(cast.way());
                buf.writeInt(cast.seed());
                buf.writeVarInt(cast.rows().size());
                for (Tulips.Row row : cast.rows()) {
                    buf.writeVarInt(row.at());
                    buf.writeVarInt(row.tulips().size());
                    row.tulips().forEach(buf::writeVec3);
                }
                buf.writeBoolean(cast.dry());
            },
            buf -> {
                Vec3 way = buf.readVec3();
                int seed = buf.readInt(), count = Math.min(buf.readVarInt(), 64);
                List<Tulips.Row> rows = new ArrayList<>(count);
                for (int k = 0; k < count; k++) {
                    int at = buf.readVarInt(), size = Math.min(buf.readVarInt(), 128);
                    List<Vec3> tulips = new ArrayList<>(size);
                    for (int i = 0; i < size; i++) {
                        tulips.add(buf.readVec3());
                    }
                    rows.add(new Tulips.Row(at, tulips));
                }
                return new TulipsPayload(new Tulips.Cast(way, seed, rows, buf.readBoolean()));
            });


    /** Set by the client (client/stranger/TulipsRenderer). */
    public static Consumer<TulipsPayload> clientHandler = payload -> {
    };

    @Override
    public Type<TulipsPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> clientHandler.accept(payload)));
    }
}
