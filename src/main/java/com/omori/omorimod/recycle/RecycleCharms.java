package com.omori.omorimod.recycle;

import com.omori.omorimod.charm.Charm;
import com.omori.omorimod.charm.CharmData;
import com.omori.omorimod.charm.CharmUtil;
import com.omori.omorimod.charm.Charms;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import java.util.Map;

/**
 * The CHARMS OMORI's recycling gave (its common event "RECYCLE": SEER GOGGLES at 5 things recycled, FLASHLIGHT at 10,
 * CELLPHONE at 25, UNIVERSAL REMOTE at 50), in that order, here for the RECYCLING MACHINE's requests done: the second's,
 * the third's, the fifth's and the seventh's (as far apart as OMORI's, towards its end). Each player near it then that
 * hasn't got it gets it (straight to its CHARMS, as a blue WATERMELON's).
 */
public final class RecycleCharms {

    /** Which request (its index in RecycleMachine.REQUESTS) gives which CHARM. */
    public static final Map<Integer, String> FOR_REQUEST = Map.of(1, "seer_goggles", 2, "flashlight", 4, "cellphone", 6, "universal_remote");
    /** How near the machine (blocks) whoever gets it is. */
    private static final double NEAR = 24;

    private RecycleCharms() {
    }

    /** That request done (its reward out of the chute at {@code at}): its CHARM, if it has one, to everyone near. */
    public static void give(ServerLevel level, int request, Vec3 at) {
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && player.distanceToSqr(at) <= NEAR * NEAR) {
                give(player, request);
            }
        }
    }

    /**
     * Each little while for a player in the playground near the machine: the CHARMS of the requests done before (before
     * it was there, or before they gave any), if it hasn't got them.
     */
    public static void tick(ServerPlayer player, int map) {
        if (map != com.omori.omorimod.headspace.Headspace.PLAYGROUND || player.tickCount % 40 != 0 || player.isSpectator()) {
            return;
        }
        Vec3 machine = RecycleMachine.world(RecycleMachine.MIDDLE_PX, 0, 0);
        if (player.distanceToSqr(machine) > NEAR * NEAR || !com.omori.omorimod.headspace.ForestStory.machineThere(player.server)) {
            return;
        }
        int done = RecycleMachine.request(player.server);
        for (int request : FOR_REQUEST.keySet()) {
            if (request < done) {
                give(player, request);
            }
        }
    }

    private static void give(ServerPlayer player, int request) {
        String id = FOR_REQUEST.get(request);
        Charm charm = id == null ? null : Charms.get(id);
        CharmData data = CharmUtil.get(player);
        if (charm == null || data.has(id)) {
            return;
        }
        CharmUtil.setAndSync(player, data.with(id));
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.ITEM_GET.get(), SoundSource.PLAYERS, 1, 1);
        OmoriMessages.show(player, Component.translatable("block.omori.watermelon.got", Component.literal(charm.name())));
    }
}
