package com.omori.omorimod.headspace;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.hangman.Hangman;
import com.omori.omorimod.hangman.KeyData;
import com.omori.omorimod.network.BasilStagePayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The way to BASIL's house (map 96), the OLD SHOE's cave (97) and the house (98) as they get later in OMORI's story, by
 * how many of WELCOME TO BLACK SPACE's letters are found (the user, 2026-12-16): under 40% of them as ever; from there up
 * the first change (a very few bare trees on the path, the user's; OMORI's maps 357 and 431: the clearing paling, its trees dying; the house faded, weeds between its
 * boards); with all twelve, the whole of it (358, 434 and what 497 does to the path: the forest dying on the way, the
 * cave's water red with black hands out of it, the house eaten by the void). Each is another look of the map's, with its
 * own files (tools/church/BasilStages: "97_s1", "97_s2"...); where one walks stays the same, but for the picnic on the
 * path, gone, and the house's furniture and floor.
 * <p>
 * One for the whole world (its blocks are): that of the player in it who has found the most.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class BasilStage {

    public static final int PATH = 96, CAVE = 97, HOUSE = 98;
    /** From how much of the word the first change comes. */
    public static final double FIRST = 0.4;
    /** The looks there are (a map's stage with none: the one before's). */
    private static final Map<Integer, List<String>> LOOKS = Map.of(PATH, List.of("96", "96_s1", "96_s2"), CAVE, List.of("97", "97_s1", "97_s2"),
            HOUSE, List.of("98", "98_s1", "98_s2"));
    private static final Map<String, HsMap> LOADED = new ConcurrentHashMap<>();

    /** The world's stage: as this server has it, and as this client has been told (BasilStagePayload). */
    private static volatile int kept, seen;

    private BasilStage() {
    }

    /** The stage of someone with these KEYS: 0, 1 or 2. */
    public static int of(KeyData keys) {
        long all = Hangman.correctLetters(), found = all - Hangman.correctLeft(keys);
        return found >= all ? 2 : found >= all * FIRST ? 1 : 0;
    }

    /** The server's. */
    public static int kept() {
        return kept;
    }

    /** The client's. */
    public static int seen() {
        return seen;
    }

    /** Told by the server (client/BasilStageClient). */
    public static void see(int stage) {
        seen = stage;
    }

    /** The stage on the side that level is of. */
    static int of(BlockGetter level) {
        return level instanceof Level l && l.isClientSide ? seen : kept;
    }

    /** The map as it looks at a stage (the map itself, any other). */
    public static HsMap look(int id, int stage) {
        List<String> looks = LOOKS.get(id);
        String key = looks == null ? null : looks.get(stage);
        return key == null || key.equals(Integer.toString(id)) ? Headspace.map(id) : LOADED.computeIfAbsent(key, HsMap::load);
    }

    /** The map as this client sees it now. */
    public static HsMap seen(int id) {
        return look(id, seen);
    }

    /** The files' name of the model whose solids a map is laid out with now (the house's: its stage's), or the map's own. */
    static String model(int id) {
        return id == HOUSE ? houseKey(kept) : Integer.toString(id);
    }

    static String houseKey(int stage) {
        return LOOKS.get(HOUSE).get(stage);
    }

    /** Whether a map's picnic is gone at that stage (the path's, as in OMORI's map 497). */
    public static boolean noPicnic(int id, int stage) {
        return id == PATH && stage == 2;
    }

    // ---------------------------------------------------------------- the server

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            update(player.server);
            PacketDistributor.sendToPlayer(player, new BasilStagePayload(kept));
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 10 == 0) {
            update(event.getServer());
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        kept = 0;
    }

    private static void update(MinecraftServer server) {
        if (server.getPlayerList().getPlayers().isEmpty()) {
            return;
        }
        int now = 0;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            now = Math.max(now, of(Hangman.get(player)));
        }
        if (now == kept) {
            return;
        }
        boolean picnic = noPicnic(PATH, kept) != noPicnic(PATH, now);
        kept = now;
        PacketDistributor.sendToAllPlayers(new BasilStagePayload(now));
        ServerLevel level = server.getLevel(Headspace.LEVEL);
        if (level == null) {
            return;
        }
        if (picnic) {
            Headspace.relayOutIfLaid(level, PATH);
        }
        Headspace.relayOutIfLaid(level, HOUSE);
        // Whoever is in the house where something stands now, or where its floor is gone: to its door.
        for (ServerPlayer player : List.copyOf(level.players())) {
            if (!player.isSpectator() && Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == HOUSE && !level.noCollision(player)) {
                HsWorld.Placement at = HsWorld.placement(HOUSE);
                player.teleportTo(level, at.blockX(DOOR_X) + 1, at.y() + 1, at.blockZ(DOOR_Y) + 1, 180, 0);
            }
        }
    }

    /** Where one comes into the house (map 97's way). */
    private static final int DOOR_X = 10, DOOR_Y = 12;
}
