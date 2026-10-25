package com.omori.omorimod.classes;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.network.SyncClassPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

/** Read/write access to a player's class. Works on both sides (the client copy is fed by {@link SyncClassPayload}). */
public final class ClassUtil {

    private ClassUtil() {
    }

    public static ClassData get(Player player) {
        return player.getData(ModAttachments.PLAYER_CLASS);
    }

    public static boolean hasClass(Player player, String classId) {
        return classId.equals(get(player).getIdentifier());
    }

    public static boolean hasSubclass(Player player, String classId, String subclassId) {
        ClassData data = get(player);
        return classId.equals(data.getIdentifier()) && subclassId.equals(data.getSubclass());
    }

    /** Validates and sets the class (resetting the subclass to "none"), then syncs. Returns true if it changed. */
    public static boolean setIdentifierAndSync(ServerPlayer player, String newIdentifier) {
        boolean changed = get(player).setIdentifier(newIdentifier);
        if (changed) {
            sync(player);
        }
        return changed;
    }

    public static void setSubclassAndSync(ServerPlayer player, String newSubclass) {
        get(player).setSubclass(newSubclass);
        sync(player);
    }

    /** Sends the player's class to themselves and to everyone tracking them. */
    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, SyncClassPayload.of(player));
        // (An OMORI's name in the player list, in the chat and messages: OmoriNames.)
        player.refreshTabListName();
        player.refreshDisplayName();
        OmoriRoster.broadcast(player.server);
    }
}
