package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.whitespace.WhiteSpaceStory;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client -> server: what came of one of OMORI's scenes (ScenePayload, or a beat of the story) or of the knife falling
 * (KnifeFallPayload). The server only takes it when it fits (WhiteSpaceStory.act).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record SceneActionPayload(Action action) implements CustomPacketPayload {

    public enum Action {
        /** The thing of the scene was looked at (the LAPTOP logged off, the SKETCHBOOK opened). */
        LOOKED,
        /** OPEN THE DOOR: it opens. */
        OPEN_DOOR,
        /** Through the open door: out of WHITE SPACE (the door closes behind). */
        WALK_IN,
        /** SE_Knife_Drop is heard: the knife is on the floor now. */
        KNIFE_LANDS,
        /** NEIGHBOR'S ROOM: YES, make toast. */
        TOAST,
        /** NEIGHBOR'S ROOM: YES, back to WHITE SPACE. */
        BACK_TO_WHITE_SPACE,
        /** NEIGHBOR'S ROOM: YES, look into the keyhole. */
        KEYHOLE,
        /** The Vast Forest: MARI's cinematic is over, "Mari?" stands at the picnic. */
        MARI_APPEARS,
        /** "Mari?": follow OMORI. */
        MARI_FOLLOW,
        /** "Mari?": stay here. */
        MARI_STAY,
        /** "Mari?": make a picnic. */
        MARI_PICNIC,
        /** "Mari?": the talk is over (she looks back at what she was doing). */
        MARI_TALK_END,
        /** The Vast Forest: a picnic eaten (the screen white, its sounds over). */
        PICNIC_EAT,
        /** ...what "Mari?" gave OMORI there in the white after the RED HANDS' staircase, eaten (headspace/ByYourSide). */
        BY_YOUR_SIDE_EAT,
        /** BASIL's house: STRANGER says OMORI can't start again: OMORI is FURIOUS (headspace/Stranger). */
        STRANGER_FURIOUS,
        /** BASIL's house: jumped down its hole and fallen all the way (headspace/BasilHole): BLACK SPACE. */
        BASIL_FALLEN,
        /** WHITE SPACE: OMORI's arrival is over (played or skipped): its way back may come (battle/OmoriDefeat). */
        INTRO_DONE,
        /** WHITE SPACE's LAPTOP showed the way to BLACK SPACE (client/BlackSpaceEntryScreen): in. */
        BLACK_SPACE_ENTER,
        /** BLACK SPACE: one of its doors opening, skipped (client/BlackDoorScene): through it at once. */
        BLACK_DOOR_SKIP,
        /** The lemonade stand (headspace/MariShop): her glitch there, she is behind its counter. */
        MARI_LEMONADE_SHOW,
        /** The lemonade stand: in the dark a moment, she is back with OMORI. */
        MARI_LEMONADE_BACK,
        /** Past the playground's MAILBOX with her: the screen black, it is gone (in her basket). */
        MARI_MAILBOX_TAKE,
        /** The fear OMORI is in the scene of (headspace/LadderStory: heights, spiders) burst away, overcome. */
        FEAR_OVERCOME,
        /** Near the ladder's top, looking at the sky: OBSERVE learned. */
        LADDER_OBSERVE,
        /** TV GIRL's house came down on OMORI: the screen black, it is at the playground's picnic with "Mari?". */
        LADDER_FALLEN,
        /** Waking at the picnic: "Mari?" throws it cookies until it is well. */
        LADDER_COOKIES,
        /** TV GIRL's house's cord's scene: the screen black, OMORI behind the house with its plug in its hand. */
        TV_CORD_TAKE,
        /** ...the plug in the grass block by the house: plugged in (kept). */
        TV_CORD_PLUG,
        /** PYREFLY FOREST: "Mari?"'s last words cut off, she is deleted (headspace/MariPyrefly). */
        MARI_DELETE,
        /** DADDY LONGLEGS's words on the glitched bridge over: he glitches away, to the playground (headspace/DaddyLongLegs). */
        DADDY_LEAVE_BRIDGE,
        /** His goodbye over: he goes for what was asked of him. */
        DADDY_LEAVE,
        /** His word down in the DEEP WELL over: he glitches away (deepwell/DeepWellDaddy). */
        DADDY_DEEP_WELL_LEAVE,
        /** Under one of THE ABYSS's rays of light: yes, back up to the DEEP WELL (abyss/TheAbyss.up). */
        ABYSS_LEAVE,
        /** ABBI beaten, begging: forgiven (abyss/AbbiEntity.decide). */
        ABBI_FORGIVE,
        /** ...not forgiven. */
        ABBI_KILL,
        /** The CHURCH OF SOMETHING: OMORI's knife goes through STRANGER: OMORI is FURIOUS (headspace/ChurchStranger). */
        CHURCH_FURIOUS,
        /** ...BASIL fallen: a body with STRANGER's skin in his place. */
        CHURCH_BODY,
        /** ...BASIL fallen, the screen glitched: OMORI on the RECITAL STAGE, face to face with STRANGER. */
        CHURCH_STAGE,
        /** WHITE SPACE's LAPTOP, asked to face STRANGER (client/FaceStrangerScreen): all black now, onto the RECITAL STAGE. */
        FACE_STRANGER,
        /** The CHURCH OF SOMETHING: STRANGER, hung there, is talked to (headspace/StrangerHung). */
        STRANGER_TALK,
        /** ...the KEY it lets fall is on the floor. */
        STRANGER_KEY
    }

    public static final Type<SceneActionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "scene_action"));

    public static final StreamCodec<FriendlyByteBuf, SceneActionPayload> STREAM_CODEC = ByteBufCodecs.VAR_INT
            .<FriendlyByteBuf>cast().map(i -> new SceneActionPayload(Action.values()[i]), payload -> payload.action().ordinal());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, SceneActionPayload::handle);
    }

    private static void handle(SceneActionPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            WhiteSpaceStory.act(player, payload.action());
        }
    }
}
