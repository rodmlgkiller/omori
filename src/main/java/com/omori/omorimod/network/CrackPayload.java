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

import java.util.function.Consumer;

/**
 * Server -> client: OMORI's STRUCTURE CRACKER (tvgirl/StructureCracker): {@link #START}ed, cracking what was typed
 * ({@code what}) for {@code ticks}, its {@code chance} (0..1), how many nearer ones its search passed over, cracked
 * already ({@code skipped}); over: {@link #CRACKED} ({@code what}: the structure's id), {@link #FAILED} (the glitch hit
 * it) or {@link #CANCELLED} (taken away meanwhile). client/StructureCrackClient.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record CrackPayload(int phase, int ticks, float chance, int skipped, String what) implements CustomPacketPayload {

    public static final int START = 0, CRACKED = 1, FAILED = 2, CANCELLED = 3;

    public static final Type<CrackPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "crack"));

    public static final StreamCodec<ByteBuf, CrackPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CrackPayload::phase,
            ByteBufCodecs.VAR_INT, CrackPayload::ticks,
            ByteBufCodecs.FLOAT, CrackPayload::chance,
            ByteBufCodecs.VAR_INT, CrackPayload::skipped,
            ByteBufCodecs.stringUtf8(256), CrackPayload::what,
            CrackPayload::new);

    /** Set by the client code. */
    public static Consumer<CrackPayload> clientHandler = payload -> {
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
