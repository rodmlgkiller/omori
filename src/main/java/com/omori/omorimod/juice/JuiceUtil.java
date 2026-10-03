package com.omori.omorimod.juice;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.network.SyncJuicePayload;
import com.omori.omorimod.popup.Popup;
import com.omori.omorimod.popup.Popups;
import com.omori.omorimod.sound.ModSounds;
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

    /** Sets the juice and shows the change over the portrait (purple when it drops, orange when it grows). */
    public static void setAndSync(ServerPlayer player, Juice juice) {
        setAndSync(player, juice, true);
    }

    /** @param popup false for bookkeeping changes (refills, new max on level up) that shouldn't show a prop */
    public static void setAndSync(ServerPlayer player, Juice juice, boolean popup) {
        int change = juice.current() - get(player).current();
        player.setData(ModAttachments.JUICE, juice);
        sync(player);
        if (popup && change != 0) {
            Popups.show(player, player, change < 0 ? Popup.JUICE_DAMAGE : Popup.JUICE_HEAL, Math.abs(change));
            if (change > 0) {
                ModSounds.playAt(player, ModSounds.HEAL_JUICE);
            }
        }
    }

    public static void setCurrentAndSync(ServerPlayer player, int current) {
        setAndSync(player, get(player).withCurrent(current));
    }

    /** Only the player itself needs its juice (HUD). */
    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new SyncJuicePayload(get(player)));
    }
}
