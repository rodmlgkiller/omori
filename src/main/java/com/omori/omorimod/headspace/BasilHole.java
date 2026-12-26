package com.omori.omorimod.headspace;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.hangman.Hangman;
import com.omori.omorimod.juice.JuiceUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import javax.annotation.Nullable;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The hole in BASIL's house once every KEY of WELCOME TO BLACK SPACE is found (map 434's event "HOLE"): an OMORI who
 * comes to its edge looks down into it and is asked "It's a long way down... Do you want to jump?" (the beat
 * {@link #BEAT}: client/BasilHoleScenes); it falls (the user, 2026-12-26) and comes out in BLACK SPACE. Asked again only
 * once it has stepped away from the edge and come back. SOMETHING's fear rises on it as it nears (client/BasilHoleClient).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class BasilHole {

    public static final String BEAT = "basil_hole";
    /** How near the edge (blocks) it asks, and how far away one has to have gone for it to ask again. */
    public static final double NEAR = 0.9, AGAIN = 2;
    private static final Set<UUID> ASKED = new HashSet<>();
    private static List<double[]> pieces;

    private BasilHole() {
    }

    /** The hole's pieces, {x0, z0, x1, z1} in the house's own blocks (98_s2.json "hole": tools/church/BasilHouse). */
    private static synchronized List<double[]> pieces() {
        if (pieces == null) {
            pieces = new ArrayList<>();
            try (Reader in = new InputStreamReader(BasilHole.class.getResourceAsStream("/assets/omori/headspace/98_s2.json"),
                    StandardCharsets.UTF_8)) {
                JsonObject json = JsonParser.parseReader(in).getAsJsonObject();
                for (JsonElement e : json.getAsJsonArray("hole")) {
                    JsonArray a = e.getAsJsonArray();
                    pieces.add(new double[]{a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble(), a.get(3).getAsDouble()});
                }
            } catch (IOException e) {
                throw new IllegalStateException("Can't read BASIL's house's hole", e);
            }
        }
        return pieces;
    }

    /** The nearest point of the hole to there, on the house's floor (in the world). */
    public static Vec3 nearest(double x, double z) {
        HsWorld.Placement at = HsWorld.placement(Stranger.MAP);
        double ox = at.blockX(0), oz = at.blockZ(0), best = Double.MAX_VALUE, bx = ox, bz = oz;
        for (double[] p : pieces()) {
            double cx = Math.max(ox + p[0], Math.min(x, ox + p[2])), cz = Math.max(oz + p[1], Math.min(z, oz + p[3]));
            double d = (cx - x) * (cx - x) + (cz - z) * (cz - z);
            if (d < best) {
                best = d;
                bx = cx;
                bz = cz;
            }
        }
        return new Vec3(bx, at.y() + 1, bz);
    }

    /** How far that is from the hole, across (blocks). */
    public static double distance(double x, double z) {
        Vec3 n = nearest(x, z);
        return Math.hypot(n.x - x, n.z - z);
    }

    /** Whether the hole is for that one: an OMORI with every KEY of the word. */
    public static boolean open(Player player) {
        return JuiceUtil.isOmori(player) && Hangman.state(Hangman.get(player)) == Hangman.State.COMPLETE;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 4 != 0) {
            return;
        }
        if (!Stranger.inHouse(player) || BasilStage.kept() < 2 || !open(player) || player.isSpectator()) {
            ASKED.remove(player.getUUID());
            return;
        }
        double d = distance(player.getX(), player.getZ());
        if (d > AGAIN) {
            ASKED.remove(player.getUUID());
        } else if (d <= NEAR && !ASKED.contains(player.getUUID()) && !ForestStory.busy(player) && player.onGround()) {
            ASKED.add(player.getUUID());
            ForestStory.beat(player, BEAT);
        }
    }

    /** The client says its beat is over (or closed). Whether it was this one's. */
    static boolean finished(ServerPlayer player, String beat) {
        return beat.equals(BEAT);
    }

    /** It jumped, and has fallen all the way: BLACK SPACE. */
    public static void fallen(ServerPlayer player) {
        if (BEAT.equals(ForestStory.playing(player)) && Stranger.inHouse(player) && open(player)) {
            player.stopRiding();
            player.resetFallDistance();
            BlackSpace.send(player);
        }
    }
}
