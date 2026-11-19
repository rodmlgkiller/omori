package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.function.Consumer;

/**
 * Server -> clients that see the entity: its JUICE leaks for {@code ticks} more (0 = not any more; {@code leaked}: it has
 * just lost JUICE to it, now). Minecraft only tells clients about their own player's effects, so this lets omori players
 * see a drop of JUICE over those that leak (client/JuiceLeakMarkers; effect/JuiceLeakSync and effect/JuiceLeak send it).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record JuiceLeakPayload(int entityId, int ticks, boolean leaked) implements CustomPacketPayload {

    public static final Type<JuiceLeakPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "juice_leak"));

    public static final StreamCodec<FriendlyByteBuf, JuiceLeakPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, JuiceLeakPayload::entityId,
            ByteBufCodecs.VAR_INT, JuiceLeakPayload::ticks,
            ByteBufCodecs.BOOL, JuiceLeakPayload::leaked,
            JuiceLeakPayload::new);

    /** Set by the client code (keeps client classes out of this common class). */
    public static Consumer<JuiceLeakPayload> clientHandler = payload -> {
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
