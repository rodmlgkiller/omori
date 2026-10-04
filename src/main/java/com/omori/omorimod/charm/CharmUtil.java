package com.omori.omorimod.charm;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.network.SyncCharmsPayload;
import com.omori.omorimod.stats.OmoriStatsApplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Read/write access to a player's CHARMS. The client copy (own player only) is fed by {@link SyncCharmsPayload}. */
public final class CharmUtil {

    private CharmUtil() {
    }

    public static CharmData get(Player player) {
        return player.getData(ModAttachments.CHARMS);
    }

    /** The charm the player wears, if it has the omori class (charms do nothing for anyone else). */
    @Nullable
    public static Charm worn(Player player) {
        return ClassUtil.hasClass(player, OmoriClassRules.OMORI) ? get(player).equippedCharm() : null;
    }

    /** Sets the data, re-applies the stats if the worn charm changed and syncs. */
    public static void setAndSync(ServerPlayer player, CharmData data) {
        String wornBefore = get(player).equipped();
        player.setData(ModAttachments.CHARMS, data);
        if (!wornBefore.equals(data.equipped())) {
            OmoriStatsApplier.apply(player, false);
            // PAPER BAG: no more emotion.
            Charm charm = worn(player);
            if (charm != null && charm.has(CharmEffect.NO_EMOTION)) {
                EmotionUtil.setAndSync(player, Emotion.NEUTRAL);
            }
        }
        sync(player);
    }

    /**
     * Wears {@code id} ("" to take the worn one off), as asked from the EQUIP menu.
     *
     * @return false if the player can't: not omori, or it doesn't own that charm
     */
    public static boolean equip(ServerPlayer player, String id) {
        CharmData data = get(player);
        if (!ClassUtil.hasClass(player, OmoriClassRules.OMORI)
                || (!id.isEmpty() && (Charms.get(id) == null || !data.owned().contains(id)))) {
            return false;
        }
        setAndSync(player, data.equip(id));
        return true;
    }

    /** Only the player itself needs its charms (menu). */
    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new SyncCharmsPayload(get(player)));
    }
}
