package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Server -> client: tiles of a Vast Forest map whose height or kind the LEVEL WAND changed (item/LevelWandItem): x, y,
 * height, kind each. The client's map changed the same and drawn again (client/LevelWandClient).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record LevelEditPayload(int map, List<int[]> tiles) implements CustomPacketPayload {

    public static final Type<LevelEditPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "level_edit"));

    public static final StreamCodec<ByteBuf, LevelEditPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                ByteBufCodecs.VAR_INT.encode(buf, p.map());
                ByteBufCodecs.VAR_INT.encode(buf, p.tiles().size());
                for (int[] t : p.tiles()) for (int i = 0; i < 4; i++) ByteBufCodecs.VAR_INT.encode(buf, t[i]);
            },
            buf -> {
                int map = ByteBufCodecs.VAR_INT.decode(buf), n = ByteBufCodecs.VAR_INT.decode(buf);
                List<int[]> tiles = new ArrayList<>(n);
                for (int k = 0; k < n; k++) {
                    int[] t = new int[4];
                    for (int i = 0; i < 4; i++) t[i] = ByteBufCodecs.VAR_INT.decode(buf);
                    tiles.add(t);
                }
                return new LevelEditPayload(map, tiles);
            });

    /** Set by the client (LevelWandClient); never called on a dedicated server. */
    public static Consumer<LevelEditPayload> clientHandler = payload -> {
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
