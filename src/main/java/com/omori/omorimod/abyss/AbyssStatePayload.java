package com.omori.omorimod.abyss;

import com.omori.omorimod.OmoriMod;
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
 * Server -> client: ABBI's fate (TheAbyss.Abbi's ordinal), the world's: on joining and whenever it changes. Down there it
 * says whether the KEYS still float along THE ABYSS's ENTRANCE; anywhere, whether there is a HANGMAN any more.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record AbyssStatePayload(int abbi) implements CustomPacketPayload {

    public static final Type<AbyssStatePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "abyss_state"));
    public static final StreamCodec<FriendlyByteBuf, AbyssStatePayload> STREAM_CODEC = ByteBufCodecs.VAR_INT.<FriendlyByteBuf>cast()
            .map(AbyssStatePayload::new, AbyssStatePayload::abbi);

    /** As this client was last told (TheAbyss.Abbi's ordinal). */
    private static volatile int known;

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, AbyssStatePayload::handle);
    }

    private static void handle(AbyssStatePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> known = payload.abbi());
    }

    /** ABBI's fate as this client knows it. */
    public static TheAbyss.Abbi known() {
        return TheAbyss.Abbi.values()[Math.max(0, Math.min(2, known))];
    }

    /** Whether ABBI was beaten and not forgiven (no HANGMAN any more, no KEYS at THE ABYSS's ENTRANCE). */
    public static boolean abbiGone() {
        return known() == TheAbyss.Abbi.GONE;
    }
}
