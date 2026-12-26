package com.omori.omorimod.headspace;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.juice.JuiceUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * STRANGER in BASIL's house (map 98, inside the OLD SHOE), the first time an OMORI goes in (the user, 2026-12-20: "la
 * primera vez que el jugador omori entre dentro de la bota que es la casa de basil estara el sprite de stranger de
 * espaldas y se comenzara a girar, no habra musica hasta que el jugador salga de la bota y vuelva a entrar, stranger
 * empezara a hablar con el jugador en una cinematica"): OMORI's $basil_shadow standing in the room with his back to
 * the door, as in OMORI's own house at its end (map 434, events 5 and 17); come in, he turns round and speaks (beat
 * "stranger": client/ForestScenes, StrangerClient), then turns away and fades. No music in the house that first time
 * (StrangerClient.silent), until OMORI has gone out and comes in again.
 * <p>
 * Each player's own (ModAttachments.STRANGER: {@link #UNMET}, {@link #MET}, {@link #AFTER}), told to its client as
 * "fx:stranger:<state>". A scene cut short (the game left) leaves him unmet: he is there the next time.
 * <p>
 * His scene over, TV GIRL calls (ForestScenes; the user, 2026-12-26) and has something to say at her TV (LadderStory,
 * beat "tv_girl_vulnerability"): until that player has heard it, her sign is over her house ({@link #tvGirlWaits},
 * told to its client as "fx:tv_vulnerability:<0|1>").
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class Stranger {

    public static final int MAP = BasilStage.HOUSE;
    /** Where he stands: the room's middle, three tiles north of the way in from the door (map 98's tile 10, 13). */
    public static final int TX = 10, TY = 8;
    public static final int UNMET = 0, MET = 1, AFTER = 2;
    public static final String BEAT = "stranger";

    private Stranger() {
    }

    public static int state(ServerPlayer player) {
        return player.getData(ModAttachments.STRANGER);
    }

    private static void set(ServerPlayer player, int state) {
        player.setData(ModAttachments.STRANGER, state);
        tell(player);
    }

    /** His state and whether TV GIRL waits, to its client. */
    private static void tell(ServerPlayer player) {
        ForestStory.fx(player, "stranger:" + state(player));
        ForestStory.fx(player, "tv_vulnerability:" + (tvGirlWaits(player) ? 1 : 0));
    }

    /** Whether TV GIRL has her word on the vulnerability still to say to that player: he has been met, it isn't heard. */
    public static boolean tvGirlWaits(ServerPlayer player) {
        return state(player) != UNMET && !player.getData(ModAttachments.VULNERABILITY_HEARD);
    }

    /** Said (or, for tests, to be said again): her sign goes, or comes back. */
    public static void vulnerabilityHeard(ServerPlayer player, boolean heard) {
        player.setData(ModAttachments.VULNERABILITY_HEARD, heard);
        tell(player);
    }

    /** Where his feet are (the middle of his tile, on its floor as the house has it now). */
    public static Vec3 feet(int stage) {
        HsWorld.Placement at = HsWorld.placement(MAP);
        return new Vec3(at.blockX(TX) + 1, at.y() + 1 + 2 * BasilStage.look(MAP, stage).level(TX, TY), at.blockZ(TY) + 1);
    }

    /** Whether the player is in the house. */
    static boolean inHouse(ServerPlayer player) {
        return player.level().dimension() == Headspace.LEVEL && Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == MAP;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 5 != 0) {
            return;
        }
        int state = state(player);
        boolean in = inHouse(player);
        if (state == MET && !in) {
            // Out again: the house as ever from now on, its music too.
            set(player, AFTER);
        } else if (state == UNMET && in && JuiceUtil.isOmori(player) && !player.isSpectator() && !ForestStory.busy(player)) {
            ForestStory.beat(player, BEAT);
        }
    }

    /** The client says its beat is over (or closed): met. Whether it was this one's. */
    static boolean finished(ServerPlayer player, String beat) {
        if (!beat.equals(BEAT)) {
            return false;
        }
        if (state(player) == UNMET) {
            set(player, inHouse(player) ? MET : AFTER);
        }
        return true;
    }

    /** For tests: the state set (and told to the client); met: TV GIRL's word after it counted as heard too. */
    public static void setForTests(ServerPlayer player, int state) {
        player.setData(ModAttachments.VULNERABILITY_HEARD, state != UNMET);
        set(player, state);
    }

    /** To be met again (/vastforest stranger reset; tests). */
    /**
     * "You are not capable of restarting, right?": OMORI FURIOUS (the user, 2026-12-20: "la emocion de omori cambia a
     * furious"), only while his scene plays for it.
     */
    public static void furious(ServerPlayer player) {
        if (BEAT.equals(ForestStory.playing(player)) && inHouse(player)) {
            com.omori.omorimod.emotion.EmotionUtil.setAndSync(player, com.omori.omorimod.emotion.Emotion.FURIOUS);
        }
    }

    public static void reset(ServerPlayer player) {
        player.setData(ModAttachments.VULNERABILITY_HEARD, false);
        set(player, UNMET);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            tell(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            tell(player);
        }
    }
}
