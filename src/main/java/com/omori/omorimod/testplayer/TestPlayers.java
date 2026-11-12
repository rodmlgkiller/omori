package com.omori.omorimod.testplayer;

import com.mojang.authlib.GameProfile;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.mixin.PlayerListAccessor;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * The test players there are ({@link TestPlayer}; /testplayer): put before who asks for one, each with its name ("Test1",
 * "Test2"... the first one free; at most {@link #MOST} at once), there until they are taken away (/testplayer remove, or
 * the server stopping: they are not kept from one time the world is opened to the next).
 * <p>
 * One that is killed is gone as any dead player's body is, and comes back a moment later where it was put, as new (a
 * player would be back from its death too): there to be hit again without asking for another.
 * <p>
 * Put among the server's players by hand, without a connection's coming and going: every client told of it (who it is,
 * then its body in its level, as a player that joins), nothing said in the chat, nothing of the mod's begun for it as for
 * a player that logs in. Taken away as a player that leaves (the mod's and anyone's PlayerLoggedOutEvent: whatever was
 * kept of it by its id is let go).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class TestPlayers {

    /** How many there can be at once. */
    public static final int MOST = 8;
    /** How far before who asks for it one is put (blocks), and how long after its body is gone a killed one is back (ticks). */
    public static final double BEFORE = 2;
    public static final int BACK_AFTER = 40;

    /** A killed one's coming back: which, where (its level, the place and the way it was put), when (the server's ticks). */
    private record Back(int number, ResourceKey<Level> level, Vec3 home, float yaw, long when) {
    }

    /** Server thread only. By number, from 1 ({@code THERE[number - 1]}). */
    private static final TestPlayer[] THERE = new TestPlayer[MOST];
    private static final List<Back> BACK = new ArrayList<>();

    private TestPlayers() {
    }

    public static String name(int number) {
        return "Test" + number;
    }

    private static GameProfile profile(int number) {
        return new GameProfile(UUID.nameUUIDFromBytes((OmoriMod.MOD_ID + ":test_player:" + number).getBytes(StandardCharsets.UTF_8)), name(number));
    }

    /** Those there now, in their numbers' order. */
    public static List<TestPlayer> all() {
        List<TestPlayer> all = new ArrayList<>();
        for (TestPlayer player : THERE) {
            if (player != null) {
                all.add(player);
            }
        }
        return all;
    }

    /** How many there are: those there, and those killed that are still to come back. */
    public static int count() {
        return all().size() + BACK.size();
    }

    /** The first number nobody has (nor anyone still to come back), or -1: there are {@link #MOST} already. */
    private static int free() {
        for (int number = 1; number <= MOST; number++) {
            int wanted = number;
            if (THERE[number - 1] == null && BACK.stream().noneMatch(back -> back.number == wanted)) {
                return number;
            }
        }
        return -1;
    }

    /**
     * One more before that player: {@link #BEFORE} blocks from it the way it looks (along the ground), turned to face it;
     * a step up if the floor rises there; where the player itself stands if there is no room before it. Null: there
     * are {@link #MOST} already.
     */
    @Nullable
    public static TestPlayer before(ServerPlayer asker) {
        ServerLevel level = asker.serverLevel();
        Vec3 way = Vec3.directionFromRotation(0, asker.getYRot());
        Vec3 there = asker.position().add(way.scale(BEFORE)), at = null;
        for (double up : new double[]{0, 0.5, 1}) {
            Vec3 tried = there.add(0, up, 0);
            if (level.noCollision(EntityType.PLAYER.getDimensions().makeBoundingBox(tried))) {
                at = tried;
                break;
            }
        }
        return put(level, at == null ? asker.position() : at, asker.getYRot() + 180);
    }

    /** One more, there, turned that way. Null: there are {@link #MOST} already. */
    @Nullable
    public static TestPlayer put(ServerLevel level, Vec3 at, float yaw) {
        int number = free();
        return number < 0 ? null : put(level, number, at, yaw);
    }

    private static TestPlayer put(ServerLevel level, int number, Vec3 at, float yaw) {
        TestPlayer player = new TestPlayer(level, profile(number), number, at, yaw);
        MinecraftServer server = level.getServer();
        PlayerListAccessor lists = (PlayerListAccessor) server.getPlayerList();
        lists.omori$players().add(player);
        lists.omori$playersByUUID().put(player.getUUID(), player);
        // Who it is first (a client makes no player it has not been told of), then its body into its level.
        server.getPlayerList().broadcastAll(ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(List.of(player)));
        level.addNewPlayer(player);
        THERE[number - 1] = player;
        return player;
    }

    /** All of them taken away (those still to come back too). How many. */
    public static int removeAll() {
        int gone = BACK.size();
        BACK.clear();
        for (int i = 0; i < MOST; i++) {
            if (THERE[i] != null) {
                take(THERE[i]);
                THERE[i] = null;
                gone++;
            }
        }
        return gone;
    }

    /** Out of the game, as a player that leaves: whatever is kept of a player by its id let go, its body gone, every client told. */
    private static void take(TestPlayer player) {
        MinecraftServer server = player.server;
        EventHooks.firePlayerLoggedOut(player);
        if (!player.isRemoved()) {
            player.stopRiding();
            player.serverLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
        }
        PlayerListAccessor lists = (PlayerListAccessor) server.getPlayerList();
        lists.omori$players().remove(player);
        lists.omori$playersByUUID().remove(player.getUUID(), player);
        server.getPlayerList().broadcastAll(new ClientboundPlayerInfoRemovePacket(List.of(player.getUUID())));
        player.closed();
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        for (int i = 0; i < MOST; i++) {
            TestPlayer player = THERE[i];
            // (Its body gone: killed, a second after it died as any dead player's; or done away with by something else.)
            if (player != null && player.isRemoved()) {
                THERE[i] = null;
                boolean killed = player.getRemovalReason() == Entity.RemovalReason.KILLED;
                take(player);
                if (killed) {
                    BACK.add(new Back(player.number(), player.homeLevel(), player.home(), player.homeYaw(), server.getTickCount() + BACK_AFTER));
                }
            }
        }
        for (Iterator<Back> it = BACK.iterator(); it.hasNext(); ) {
            Back back = it.next();
            if (server.getTickCount() >= back.when) {
                it.remove();
                ServerLevel level = server.getLevel(back.level);
                if (level != null && THERE[back.number - 1] == null) {
                    put(level, back.number, back.home, back.yaw);
                }
            }
        }
    }

    /** It picks nothing up: what is dropped by it stays where it fell (it stands there; it is nobody's inventory). */
    @SubscribeEvent
    public static void onItemPickup(ItemEntityPickupEvent.Pre event) {
        if (event.getPlayer() instanceof TestPlayer) {
            event.setCanPickup(TriState.FALSE);
        }
    }

    @SubscribeEvent
    public static void onXpPickup(PlayerXpEvent.PickupXp event) {
        if (event.getEntity() instanceof TestPlayer) {
            event.setCanceled(true);
        }
    }

    /** The server stopping: none of them left among its players as it saves them and sends them away. */
    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        removeAll();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        java.util.Arrays.fill(THERE, null);
        BACK.clear();
    }
}
