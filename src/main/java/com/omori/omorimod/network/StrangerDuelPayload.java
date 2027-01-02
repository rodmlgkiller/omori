package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.function.Consumer;

/**
 * Server -> client: what happens between STRANGER (entity {@code stranger}) and {@code other} in its fight
 * (stranger/StrangerDuel): its attack coming, a parry, its exhaustion, the clash and how it ends. {@code value} and
 * {@code next} by {@code kind}; {@code x, y, z}: where this client's own player stands (the clash and what follows).
 * The client registers itself in {@link #clientHandler}.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record StrangerDuelPayload(int kind, int stranger, int other, float value, int next, double x, double y, double z)
        implements CustomPacketPayload {

    /**
     * Its attack with the shears begins at {@code other} (its hit in {@code next} ticks; as it comes it would be in {@code x}
     * of them: omori-foes.toml).
     */
    public static final int STRIKE = 0;
    /** STRANGER turned aside {@code other}'s hit. */
    public static final int PARRIED = 1;
    /** {@code other} turned aside STRANGER's attack: it is thrown off. */
    public static final int TURNED = 2;
    /** Its knees give way; it stays down, tired; it takes its HERBAL REMEDY ({@code next}: how); it gets up. */
    public static final int FALL = 3, TIRED = 4, HERBAL = 5, RISE = 6;
    /** The clash begins with {@code other}; each tick of it ({@code value}: OMORI's share of the bar; {@code next}: the key and the last one's mark). */
    public static final int CLASH = 7, CLASH_STATE = 8;
    /** How it ends: OMORI's slash, or STRANGER's stab and kick. */
    public static final int WIN = 9, LOSE = 10;
    /** Where this client's player stands now, as the ending moves it; its keys its own again. */
    public static final int PLACE = 11, RELEASE = 12;
    /** Whatever goes on is over. */
    public static final int STOP = 13;
    /** Low in HEART: STRANGER and OMORI turned as the third clash has them ({@code value}, {@code next} float bits: their yaws). */
    public static final int FACE = 14;
    /** It throws itself at OMORI again, for the clash of round {@code next} (2 or 3); for the second, down at {@code x, y, z}. */
    public static final int LEAP = 15;
    /** It speaks in the third clash ({@code next} 0) or after it (1, 2). */
    public static final int SAY = 16;
    /** OMORI held: FURIOUS, the black screen, its STAB ({@code next}: what it takes). */
    public static final int FINALE = 17;
    /** BASIL's SOMETHING comes out round it. */
    public static final int WRAP = 18;
    /** The third clash lost: the shears come down. */
    public static final int PIN_STAB = 19;
    /** How it is now, {@code next}: {@link #BROKEN}, {@link #WRAPPED}. */
    public static final int STATE = 20;
    /** Its second phase's parry of {@code other}'s hit: braced against it for {@code next} ticks, pushed back. */
    public static final int BRACE = 21;
    /**
     * Its second phase's second blow at {@code other}: BASIL's SOMETHING's tendril, down in {@code next} ticks (as it comes,
     * in {@code x}), turned aside by a right click in its last {@code value}; and that it was.
     */
    public static final int LASH = 22, LASH_TURNED = 23;
    /**
     * Its second phase's JUICE spent: down on its hands and knees, BASIL's SOMETHING's tendrils over it, until its HERBAL
     * ({@link #FROM_ALL_FOURS}) or its RISE (the same).
     */
    public static final int DRAIN = 24;
    /** It has no remedy to take, its clash won: nothing of its goes on, it stands as ever. */
    public static final int STANDS = 25;

    /** {@link #STATE}: its right eye's side broken open; BASIL's SOMETHING round it. */
    public static final int BROKEN = 1, WRAPPED = 2;

    /** {@link #HERBAL}'s ways: on its knees; rising after being slashed; standing after its kick. */
    public static final int KNEELING = 0, RISING = 1, STANDING = 2;
    /** ...and, slower, up from its hands and knees; RISE's {@code next} too when it gets up from them. */
    public static final int FROM_ALL_FOURS = 3;

    public static final Type<StrangerDuelPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "stranger_duel"));

    public static final StreamCodec<FriendlyByteBuf, StrangerDuelPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, p) -> {
                buffer.writeVarInt(p.kind);
                buffer.writeVarInt(p.stranger);
                buffer.writeVarInt(p.other);
                buffer.writeFloat(p.value);
                buffer.writeVarInt(p.next);
                buffer.writeDouble(p.x);
                buffer.writeDouble(p.y);
                buffer.writeDouble(p.z);
            },
            buffer -> new StrangerDuelPayload(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(), buffer.readFloat(),
                    buffer.readVarInt(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble()));

    /** Set by the client (client/StrangerDuelClient); never called on a dedicated server. */
    public static Consumer<StrangerDuelPayload> clientHandler = payload -> {
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> clientHandler.accept(payload)));
    }
}
