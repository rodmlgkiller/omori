package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.stats.BasicCut;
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
 * Server -> client: an omori player swung its knife at entity {@code entityId}; show OMORI's slash on it (and over
 * the whole screen if it is the local player). {@code knife}: which of OMORI's knives it was (KnifeKind's place among
 * them: the RED KNIFE's slash is red), or {@link #SHEARS}: a swing of STRANGER's GARDEN SHEARS, their own cut instead.
 * {@code which}: a basic hit's, which way it goes (stats/BasicCut#of), or BasicCut#AS_EVER.
 * The client registers itself in {@link #clientHandler}.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record SlashPayload(int entityId, int knife, int which) implements CustomPacketPayload {

    /** In place of a knife's ordinal: STRANGER's GARDEN SHEARS, their own cut (client/SlashEffects). */
    public static final int SHEARS = -1;

    public static final Type<SlashPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "slash"));

    public static final StreamCodec<FriendlyByteBuf, SlashPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SlashPayload::entityId,
            ByteBufCodecs.VAR_INT, SlashPayload::knife,
            ByteBufCodecs.VAR_INT, SlashPayload::which,
            SlashPayload::new);

    /** The slash as ever. */
    public SlashPayload(int entityId, int knife) {
        this(entityId, knife, BasicCut.AS_EVER);
    }

    /** Set by the client (SlashEffects); never called on a dedicated server. */
    public static Consumer<SlashPayload> clientHandler = payload -> {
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
