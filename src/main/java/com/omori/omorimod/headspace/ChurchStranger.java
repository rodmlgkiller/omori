package com.omori.omorimod.headspace;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.BlackSpaceEffectPayload;
import com.omori.omorimod.testplayer.TestPlayers;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * STRANGER in the CHURCH OF SOMETHING (the user, 2026-12-27): an OMORI come to the landing at the head of the stairs, he is
 * there (the client's scene: ChurchScenes); OMORI's knife goes through him (FURIOUS), BASIL comes up out of his SOMETHING
 * and falls as a body with the user's skin, and OMORI is on the RECITAL STAGE face to face with it (StrangerPlayer, named
 * STRANGER). Once for each OMORI (/vastforest church reset: again). Then its fight (stranger/StrangerFight): till it is
 * beaten, OMORI back on the landing is taken straight to the stage again.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class ChurchStranger {

    public static final String BEAT = "church_stranger";
    /** The church's inside (OMORI's map 456), and its landing before the carpet (the user's screenshot), in tiles. */
    public static final int MAP = 456, X0 = 8, X1 = 13, Y0 = 17, Y1 = 20, LANDING = 5;
    /** On the stage, face to face, in tiles: OMORI (looking east), and STRANGER (looking west). */
    public static final double OMORI_X = 11.5, STRANGER_X = 17.5, FACE_Y = 11.9;
    public static final float OMORI_YAW = -90, STRANGER_YAW = 90;
    /** Where BLACK SPACE's door to it stands open as one comes in by it (tiles). */
    public static final double DOOR_X = 14.5, DOOR_Y = 3.5;

    @Nullable
    private static StrangerPlayer standing;
    /** Whom his body in the church is for (its scene playing), or null. */
    @Nullable
    private static UUID bodyFor;

    private ChurchStranger() {
    }

    public static boolean done(ServerPlayer player) {
        return player.getData(ModAttachments.CHURCH_STRANGER);
    }

    /** Whether that OMORI has been in its fight and not finished it (WHITE SPACE's LAPTOP asks about it then: BlackSpace). */
    public static boolean unfinished(ServerPlayer player) {
        return done(player) && !com.omori.omorimod.stranger.StrangerFight.beaten(player);
    }

    /** To happen again (/vastforest church reset; tests). */
    public static void reset(ServerPlayer player) {
        player.setData(ModAttachments.CHURCH_STRANGER, false);
        com.omori.omorimod.stranger.StrangerFight.reset(player);
    }

    /** On the stage at that tile (feet on its boards). */
    public static Vec3 onStage(double tx, double ty) {
        HsWorld.Placement at = HsWorld.placement(Headspace.RECITAL_STAGE);
        int level = Headspace.map(Headspace.RECITAL_STAGE).level(Mth.floor(tx), Mth.floor(ty));
        return new Vec3(at.blockX(0) + 2 * tx, at.y() + 1 + 2 * level, at.blockZ(0) + 2 * ty);
    }

    /** Whether the player stands on the church's landing (on its floor). */
    public static boolean onLanding(ServerPlayer player) {
        if (!BlackSpace.inSequences(player.level()) || Headspace.mapAt(player.getX(), player.getY(), player.getZ()) != MAP) {
            return false;
        }
        int tx = Mth.floor(Headspace.tileX(MAP, player.getX())), ty = Mth.floor(Headspace.tileY(MAP, player.getZ()));
        double floor = HsWorld.placement(MAP).y() + 1 + 2 * LANDING;
        return tx >= X0 && tx <= X1 && ty >= Y0 && ty <= Y1 && player.onGround() && Math.abs(player.getY() - floor) < 0.5;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 4 != 0) {
            return;
        }
        if (onLanding(player) && JuiceUtil.isOmori(player) && !player.isSpectator() && player.isAlive()
                && !ForestStory.busy(player) && !OmoriDefeat.active(player)) {
            if (!done(player)) {
                ForestStory.beat(player, BEAT);
            } else if (!com.omori.omorimod.stranger.StrangerFight.beaten(player)) {
                // (Seen already, STRANGER not beaten: straight to it again. Once beaten nothing takes them from there, where
                // it hangs: the way back to the stage is BLACK SPACE's own door to it, byDoor.)
                arrive(player);
            }
        }
    }

    /** OMORI's knife through him: OMORI FURIOUS (the user), only while the scene plays for it. */
    public static void furious(ServerPlayer player) {
        if (BEAT.equals(ForestStory.playing(player)) && Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == MAP) {
            EmotionUtil.setAndSync(player, Emotion.FURIOUS);
        }
    }

    /** Where BASIL lands from the wall (the foot of it), and there STRANGER's body stands. */
    public static Vec3 bodyAt() {
        HsWorld.Placement at = HsWorld.placement(MAP);
        return new Vec3(at.blockX(10) + 1, at.y() + 1 + 2 * LANDING, at.blockZ(0) + Headspace.map(MAP).wallZ() + 1.28);
    }

    /** The first glitch: BASIL fallen is a body with STRANGER's skin, turned to OMORI. */
    public static void body(ServerPlayer player) {
        if (!BEAT.equals(ForestStory.playing(player)) || Headspace.mapAt(player.getX(), player.getY(), player.getZ()) != MAP
                // (He is one: someone else on the stage with him, he stays there.)
                || anyoneOnStage(player.serverLevel())) {
            return;
        }
        gone();
        LooseStranger.gone();
        standing = StrangerPlayer.stand(player.serverLevel(), bodyAt(), 0);
        bodyFor = player.getUUID();
    }

    /** The second glitch: OMORI on the RECITAL STAGE, STRANGER face to face with it. */
    public static void toStage(ServerPlayer player) {
        if (!BEAT.equals(ForestStory.playing(player)) || Headspace.mapAt(player.getX(), player.getY(), player.getZ()) != MAP) {
            return;
        }
        player.setData(ModAttachments.CHURCH_STRANGER, true);
        arrive(player);
    }

    /**
     * To its fight, begun again from nothing (/blackspace stranger, the user: "un comando para llevar a la pelea y
     * restaurarla"): not beaten, its scene seen; the way back kept, as into BLACK SPACE.
     */
    public static void toFight(ServerPlayer player) {
        com.omori.omorimod.blackspace.BlackSpace.rememberWayBack(player);
        player.setData(ModAttachments.CHURCH_STRANGER, true);
        com.omori.omorimod.stranger.StrangerFight.reset(player);
        // (A new one: its fight from nothing.)
        LooseStranger.gone();
        gone();
        arrive(player);
    }

    /** There, on the stage, facing STRANGER. */
    public static void arrive(ServerPlayer player) {
        bodyFor = null;
        ServerLevel level = back(player);
        if (level != null) {
            stand(level);
        }
    }

    /** There, whoever stands there or not; its level (null: it is not there). */
    @Nullable
    public static ServerLevel back(ServerPlayer player) {
        return onto(player, onStage(OMORI_X, FACE_Y), OMORI_YAW);
    }

    /**
     * There by BLACK SPACE's own door to it (the user, 2026-12-31: "1 nueva que llevara al escenario"): at the back of its
     * boards, before their middle, looking down into its hall; the door closes behind, as its others' do. (STRANGER still to
     * beat: face to face with it.)
     */
    public static void byDoor(ServerPlayer player) {
        if (!com.omori.omorimod.stranger.StrangerFight.beaten(player)) {
            arrive(player);
        } else if (onto(player, onStage(DOOR_X, DOOR_Y + 1.4), 0) != null) {
            PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.CLOSING_DOOR, onStage(DOOR_X, DOOR_Y)));
        }
    }

    @Nullable
    private static ServerLevel onto(ServerPlayer player, Vec3 at, float yaw) {
        ServerLevel level = player.server.getLevel(Headspace.levelOf(Headspace.RECITAL_STAGE));
        if (level == null) {
            return null;
        }
        Headspace.ensure(level, Headspace.RECITAL_STAGE);
        player.stopRiding();
        player.resetFallDistance();
        player.setDeltaMovement(Vec3.ZERO);
        player.teleportTo(level, at.x, at.y, at.z, yaw, 0);
        return level;
    }

    /** STRANGER there, if not already (while it fights, wherever it has got to). */
    private static void stand(ServerLevel level) {
        if (standing != null && !standing.isRemoved() && standing.level() == level && standing.fights()) {
            return;
        }
        if (standing == null || standing.isRemoved() || standing.level() != level
                || standing.position().distanceToSqr(onStage(STRANGER_X, FACE_Y)) > 1) {
            gone();
            // (One STRANGER at a time: the story's before the egg's.)
            LooseStranger.gone();
            standing = StrangerPlayer.stand(level, onStage(STRANGER_X, FACE_Y), STRANGER_YAW);
        }
    }

    /** Whether anyone (not a fake player) who has not beaten it is on the RECITAL STAGE ({@code level}: the sequences' dimension). */
    private static boolean anyoneOnStage(ServerLevel level) {
        return level.players().stream().anyMatch(p -> !p.isFakePlayer() && !com.omori.omorimod.stranger.StrangerFight.beaten(p)
                && Headspace.mapAt(p.getX(), p.getY(), p.getZ()) == Headspace.RECITAL_STAGE);
    }

    /** Beaten, and gone to pieces (stranger/StrangerFight). */
    public static void beaten() {
        gone();
    }

    private static void gone() {
        bodyFor = null;
        if (standing != null) {
            TestPlayers.leave(standing);
            standing = null;
        }
    }

    /** STRANGER standing on the stage now, or null. */
    @Nullable
    public static StrangerPlayer standing() {
        return standing;
    }

    /** Every second: he is on the stage while anyone is there (or where OMORI's scene has him), and gone when not. */
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 20 != 0) {
            return;
        }
        // (Going to pieces: StrangerFight takes it away once it has.)
        if (com.omori.omorimod.stranger.StrangerFight.falling()) {
            return;
        }
        ServerLevel level = server.getLevel(Headspace.levelOf(Headspace.RECITAL_STAGE));
        if (level != null && anyoneOnStage(level)) {
            stand(level);
            return;
        }
        ServerPlayer watching = bodyFor == null ? null : server.getPlayerList().getPlayer(bodyFor);
        if (watching == null || !BEAT.equals(ForestStory.playing(watching))) {
            gone();
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        gone();
    }

    /** The client says its beat is over (or closed). Whether it was this one's. */
    static boolean finished(ServerPlayer player, String beat) {
        return beat.equals(BEAT) || StrangerHung.finished(beat);
    }
}
