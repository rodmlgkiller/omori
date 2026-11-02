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

import java.util.List;
import java.util.function.Consumer;

/**
 * Server -> client: what STRUCTURE CRACKER's console can look for (tvgirl/StructureCracker.sendList): every structure's id
 * and every tag of them ("#minecraft:village"), the server's own; its suggestions (client/CrackerConsoleScreen).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record StructureListPayload(List<String> ids, List<String> tags) implements CustomPacketPayload {

    public static final Type<StructureListPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "structure_list"));

    public static final StreamCodec<ByteBuf, StructureListPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), StructureListPayload::ids,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), StructureListPayload::tags,
            StructureListPayload::new);

    /** Set by the client code. */
    public static Consumer<StructureListPayload> clientHandler = payload -> {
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
