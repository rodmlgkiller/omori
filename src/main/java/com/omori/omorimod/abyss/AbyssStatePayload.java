package com.omori.omorimod.abyss;

import com.omori.omorimod.OmoriMod;
import net.minecraft.Util;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server -> client: ABBI's fate (TheAbyss.Abbi's ordinal), the world's: on joining and whenever it changes. It says
 * whether there is a HANGMAN any more, and whether her lair is silent. With it, the player's own: which of her pools
 * across HEADSPACE have given it their offering (AbbiPools' bits: empty puddles for it since), and those whose TENTACLE
 * sinks into its pool right now (it has just given).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record AbyssStatePayload(int abbi, int pools, int sinking) implements CustomPacketPayload {

    public static final Type<AbyssStatePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "abyss_state"));
    public static final StreamCodec<FriendlyByteBuf, AbyssStatePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, AbyssStatePayload::abbi, ByteBufCodecs.VAR_INT, AbyssStatePayload::pools,
            ByteBufCodecs.VAR_INT, AbyssStatePayload::sinking, AbyssStatePayload::new);

    /** As this client was last told (TheAbyss.Abbi's ordinal; its player's pools). */
    private static volatile int known, knownPools;
    /** When each pool's TENTACLE began to sink for this client's player (Util.getMillis), 0: not since it joined. */
    private static final long[] SANK_AT = new long[Integer.SIZE];

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, AbyssStatePayload::handle);
    }

    private static void handle(AbyssStatePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            known = payload.abbi();
            knownPools = payload.pools();
            for (int pool = 0; pool < SANK_AT.length; pool++) {
                if ((payload.sinking() & 1 << pool) != 0) {
                    SANK_AT[pool] = Util.getMillis();
                } else if ((payload.pools() & 1 << pool) == 0) {
                    SANK_AT[pool] = 0;
                }
            }
        });
    }

    /** ABBI's fate as this client knows it. */
    public static TheAbyss.Abbi known() {
        return TheAbyss.Abbi.values()[Math.max(0, Math.min(2, known))];
    }

    /** Whether ABBI was beaten and not forgiven (no HANGMAN any more). */
    public static boolean abbiGone() {
        return known() == TheAbyss.Abbi.GONE;
    }

    /** This client's player's pools (AbbiPools' bits), as it was last told. */
    public static int knownPools() {
        return knownPools;
    }

    /** How long ago (milliseconds) that pool's TENTACLE began to sink for this client's player; -1: it has not since it joined. */
    public static long sinkingFor(int pool) {
        long at = pool < 0 || pool >= SANK_AT.length ? 0 : SANK_AT[pool];
        return at == 0 ? -1 : Util.getMillis() - at;
    }
}
