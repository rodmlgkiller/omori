package com.omori.omorimod.juice;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.network.SyncJuicePayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

/** Read/write access to a player's juice. The client copy (own player only) is fed by {@link SyncJuicePayload}. */
public final class JuiceUtil {

    private JuiceUtil() {
    }

    public static Juice get(Player player) {
        return player.getData(ModAttachments.JUICE);
    }

    public static void setAndSync(ServerPlayer player, Juice juice) {
        player.setData(ModAttachments.JUICE, juice);
        sync(player);
    }

    public static void setCurrentAndSync(ServerPlayer player, int current) {
        setAndSync(player, get(player).withCurrent(current));
    }

    public static void setMaxAndSync(ServerPlayer player, int max) {
        setAndSync(player, get(player).withMax(max));
    }

    /** Only the player itself needs its juice (HUD). */
    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new SyncJuicePayload(get(player)));
    }
}
