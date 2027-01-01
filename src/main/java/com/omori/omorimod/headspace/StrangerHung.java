package com.omori.omorimod.headspace;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.hangman.Hangman;
import com.omori.omorimod.hangman.KeyEntity;
import com.omori.omorimod.hangman.ModEntities;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.stairs.HandStairs;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * STRANGER hung in the CHURCH OF SOMETHING, talked to (the user, 2027-01-01: "al acercarte a la zona de stranger atrapado
 * podras hablar con el, la camara se te enfocara a el al iniciar el dialogo"): from the platform under it, or from its ladder.
 * The first time all it has to say, and the KEY it had been hiding, let fall: Y, that nothing else gives, and always that
 * one ("siempre debe dar la key y stranger ninguna otra"). From then on, "..." and no more.
 * <p>
 * Here is where it is, what it has to say yet and whose the KEY under it is; what is seen of it: client/stranger.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class StrangerHung {

    /** Its beats (ForestStory): all it has to say; and "..." alone. */
    public static final String SAYS = "stranger_hung", SILENT = "stranger_silent";
    /** The KEY it lets fall. */
    public static final char LETTER = 'Y';
    /**
     * Where its neck is at rest, the floor under it, and where its KEY comes to lie: blocks from the church's north-west
     * corner, over its lowest floor (its model's: tools/church/Inside).
     */
    public static final double X = 21, Y = 23.3, Z = 28.95, FLOOR = 10, KEY_X = 21, KEY_Z = 33;
    /** How near it can be talked to (blocks, their eyes to its neck): from anywhere on the platform, and no farther. */
    public static final double NEAR = 23;

    /** This client's player's: whether it has said all it had to say to them, its KEY let fall (the server's word). */
    public static boolean client;
    private static final Map<UUID, Boolean> TOLD = new HashMap<>();

    private StrangerHung() {
    }

    // ---------------------------------------------------------------- where

    private static Vec3 in(double x, double y, double z) {
        HsWorld.Placement at = HsWorld.placement(ChurchStranger.MAP);
        return new Vec3(at.blockX(0) + x, at.y() + 1 + y, at.blockZ(0) + z);
    }

    /** Where its neck is at rest (the world). */
    public static Vec3 neck() {
        return in(X, Y, Z);
    }

    /** Where the KEY lies, once let fall. */
    public static Vec3 key() {
        return in(KEY_X, FLOOR, KEY_Z);
    }

    private static boolean inChurch(Player player) {
        return BlackSpace.inSequences(player.level()) && Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == ChurchStranger.MAP;
    }

    /** Whether it hangs there for that player, and they are near enough to talk to it. */
    public static boolean near(Player player) {
        return inChurch(player) && HandStairs.has(player).beaten() && player.getEyePosition().distanceToSqr(neck()) < NEAR * NEAR;
    }

    // ---------------------------------------------------------------- talked to

    /** Whether it has said all it had to say to that player, and let its KEY fall for them (either side's). */
    public static boolean told(Player player) {
        return player instanceof ServerPlayer ? player.getData(ModAttachments.STRANGER_TOLD) : client;
    }

    /**
     * Whether it hangs there with something to say to that player still (either side's): a light bulb over the door that leads
     * to it says so, in BLACK SPACE's room (client/DoorBulb).
     */
    public static boolean waits(Player player) {
        return JuiceUtil.isOmori(player) && HandStairs.has(player).beaten() && !told(player);
    }

    /** All it has to say again (its fight from nothing; /blackspace church). */
    public static void reset(ServerPlayer player) {
        player.setData(ModAttachments.STRANGER_TOLD, false);
    }

    /** Talked to (client/stranger/HungTalk; or what hangs there used, from its ladder: BlackSpace). */
    public static void talk(ServerPlayer player) {
        if (!near(player) || !player.isAlive() || player.isSpectator() || ForestStory.busy(player)) {
            return;
        }
        // (Nothing to say to someone who is not OMORI.)
        ForestStory.beat(player, told(player) || !JuiceUtil.isOmori(player) ? SILENT : SAYS);
    }

    /** The KEY has fallen (its scene's word): there from now on, for that player; and it has nothing more to say. */
    public static void fallen(ServerPlayer player) {
        if (SAYS.equals(ForestStory.playing(player)) && !told(player)) {
            player.setData(ModAttachments.STRANGER_TOLD, true);
            // (Had already, by command: it is the one that falls all the same, and it can be picked up.)
            if (Hangman.get(player).has(LETTER)) {
                Hangman.set(player, Hangman.get(player).without(LETTER));
            }
            keep(player);
        }
    }

    /** The client says its beat is over (or closed). Whether it was one of its: cut short before the KEY fell, all of it is to be said again. */
    static boolean finished(String beat) {
        return beat.equals(SAYS) || beat.equals(SILENT);
    }

    // ---------------------------------------------------------------- its KEY

    /** Whether that KEY is one it let fall (wherever it lies, it is there). */
    public static boolean its(KeyEntity key) {
        return BlackSpace.inSequences(key.level()) && key.position().distanceToSqr(key()) < 0.25;
    }

    /** Whether that KEY is there for someone else than that player: one let fall under it is for whom it said all that to. */
    public static boolean anothers(Player player, KeyEntity key) {
        return its(key) && !told(player);
    }

    /** The KEY it let fall for that player there, until they have it. */
    private static void keep(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 at = key();
        ChunkPos chunk = new ChunkPos(BlockPos.containing(at));
        if (!told(player) || Hangman.get(player).has(LETTER) || !level.areEntitiesLoaded(chunk.toLong())
                || !level.getEntitiesOfClass(KeyEntity.class, new AABB(at, at).inflate(0.5), k -> k.letter() == LETTER).isEmpty()) {
            return;
        }
        KeyEntity key = ModEntities.KEY.get().create(level);
        if (key != null) {
            key.setLetter(LETTER);
            key.moveTo(at.x, at.y, at.z, 0, 0);
            level.addFreshEntity(key);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 5 != 0) {
            return;
        }
        // (Wherever they are: BLACK SPACE's room shows it too.)
        boolean told = told(player);
        if (!Boolean.valueOf(told).equals(TOLD.put(player.getUUID(), told))) {
            ForestStory.fx(player, SAYS + (told ? ":1" : ":0"));
        }
        if (player.tickCount % 20 == 0 && inChurch(player)) {
            keep(player);
        }
    }

    /** What is there of them, for tests: the KEYS lying under it. */
    public static List<KeyEntity> keysForTests(ServerLevel level) {
        return level.getEntitiesOfClass(KeyEntity.class, new AABB(key(), key()).inflate(0.5));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        TOLD.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        TOLD.clear();
    }
}
