package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.function.BiConsumer;

/** Server -> client: something of BLACK SPACE only that player sees (client/BlackSpaceClient). */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record BlackSpaceEffectPayload(Effect effect, Vec3 at) implements CustomPacketPayload {

    public enum Effect {
        /** Come into a sequence: its door closes behind (CE 218), at {@code at} (its bottom middle), facing south. */
        CLOSING_DOOR,
        /** Taken by the RED HANDS: the screen white, fading (CE 219). */
        WHITE_FLASH,
        /** WHITE SPACE's LAPTOP used once the HANGMAN is done: the way into BLACK SPACE (map 87's event 3, page 6); {@code at}: (1, 0, 0), seen before: it can be skipped. */
        ENTRY,
        /** Yes, to face STRANGER, asked at that LAPTOP: the screen glitches, and OMORI is on the RECITAL STAGE (client/FaceStrangerScreen). */
        FACE_STRANGER,
        /** A sequence's event used: what it is after (BlackSpaceSequence.After), at {@code at} = (map, x, y). */
        SWITCHED,
        /** One used before: so already when OMORI comes back (map, x, y); (map, -1, -1): none of that map's yet. */
        WAS_SWITCHED,
        /** The screen tinted (OMORI's Tint Screen: red, green, blue of its tone), then back. */
        TINT,
        /** A sequence's event (map, x, y) goes along with OMORI from now on (SOMETHING): the screen black a moment. */
        FOLLOW,
        /** The same, walking along at once (BASIL out of the web). */
        FOLLOW_ALONG,
        /** What went along with OMORI stays where it is (BASIL, the spiders all over him). */
        STAY,
        /** The screen tinted (red, green, blue of OMORI's tone) and kept so while there (TWOSIDE's mirrors broken). */
        DARKEN,
        /** One more spider onto BASIL ({@code at}: how many now, which of SPIDER's places): on him, the screen darker. */
        SPIDERS,
        /** The spiders eat BASIL, left behind (once what he said is over), the music gone. */
        EATEN,
        /** A sequence's event (map, x, y) plays out its scene (PLAYGROUND's end; BlackSpaceScene). */
        SCENE,
        /** A sequence's way out ridden first ({@code at}: its map), watched (RAFT's raft; BlackSpaceScene). */
        RIDE,
        /** A sequence's BLACK KEY left on the ground by who was beaten there, {@code at} (blocks; blackspace/DroppedKeys). */
        KEY_DROPPED,
        /** MEAT ROOM's faceless ones begin to come out of its holes, the first at {@code at} (blocks; client/faceless/FacelessScene). */
        FACELESS,
        /** WATERMELON's last melon, a mimic, comes together ({@code at}: its entity id, from how far on; client/melon/MelonClient). */
        MELON,
        /** A piece of its melons in OMORI's eyes: red over the screen ({@code at}: how long, in ticks). */
        MELON_SPLAT,
        /** TWOSIDE's last mirror broken ({@code at}: its tile): OMORI? comes out of it (client/twoside/BrokenMirrors). */
        MIRROR_COMES,
        /** OMORI? goes to pieces of glass, {@code at} (blocks; client/twoside/BrokenMirrors). */
        MIRROR_SHATTERS,
        /** INCUBATION CHAMBER's KING CRAWLER comes up under its key ({@code at}: its entity id; client/crawler/CrawlerClient). */
        CRAWLER,
        /** It has eaten one of the bodies lying there ({@code at}: which, how long ago and how long it is gone in ticks). */
        BODY_EATEN
    }

    public static final Type<BlackSpaceEffectPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "black_space_effect"));

    public static final StreamCodec<FriendlyByteBuf, BlackSpaceEffectPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.map(i -> Effect.values()[i], Effect::ordinal), BlackSpaceEffectPayload::effect,
            ByteBufCodecs.DOUBLE, payload -> payload.at().x,
            ByteBufCodecs.DOUBLE, payload -> payload.at().y,
            ByteBufCodecs.DOUBLE, payload -> payload.at().z,
            (effect, x, y, z) -> new BlackSpaceEffectPayload(effect, new Vec3(x, y, z)));

    /** Set by the client code. */
    public static BiConsumer<Effect, Vec3> clientHandler = (effect, at) -> {
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> clientHandler.accept(payload.effect(), payload.at()));
    }
}
