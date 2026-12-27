package com.omori.omorimod.juice;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.headspace.StrangerPlayer;
import com.omori.omorimod.network.SyncJuicePayload;
import com.omori.omorimod.popup.Popup;
import com.omori.omorimod.popup.Popups;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Read/write access to the JUICE of any living entity. Omori players get theirs from the stats table and see it;
 * everyone else (mobs, players of other classes) has as much JUICE as max health, without seeing it, but STRANGER in
 * its fight, which has its own (stranger/StrangerFight). The client copy
 * (own player only) is fed by {@link SyncJuicePayload}.
 */
public final class JuiceUtil {

    private JuiceUtil() {
    }

    public static boolean isOmori(LivingEntity entity) {
        return entity instanceof Player player && ClassUtil.hasClass(player, OmoriClassRules.OMORI);
    }

    /** The JUICE an entity starts with: full, as much as its max health (omori players then get the table's). */
    public static Juice initial(LivingEntity entity) {
        int max = maxFromHealth(entity);
        return new Juice(max, max);
    }

    public static Juice get(LivingEntity entity) {
        Juice juice = entity.getData(ModAttachments.JUICE);
        // Not omori: the maximum follows max health (health boosts, attribute changes, leaving the omori class...).
        // STRANGER keeps its own: what its skills spend in their fight (stranger/StrangerFight).
        return isOmori(entity) || entity instanceof StrangerPlayer ? juice : juice.withMax(maxFromHealth(entity));
    }

    private static int maxFromHealth(LivingEntity entity) {
        return Math.max(1, Mth.ceil(entity.getMaxHealth()));
    }

    /**
     * Sets the juice; the change pops up over the entity for everyone around, purple when it drops and orange when
     * it grows (an omori player sees its own over its portrait).
     */
    public static void setAndSync(LivingEntity entity, Juice juice) {
        setAndSync(entity, juice, true);
    }

    /** @param popup false for bookkeeping changes (refills, new max on level up) that shouldn't show a prop */
    public static void setAndSync(LivingEntity entity, Juice juice, boolean popup) {
        int change = juice.current() - get(entity).current();
        entity.setData(ModAttachments.JUICE, juice);
        if (entity instanceof ServerPlayer player) {
            sync(player);
        }
        if (popup && change != 0) {
            Popups.showAround(entity, change < 0 ? Popup.JUICE_DAMAGE : Popup.JUICE_HEAL, Math.abs(change));
            if (change > 0 && isOmori(entity)) {
                ModSounds.playAt(entity, ModSounds.HEAL_JUICE);
            }
        }
    }

    public static void setCurrentAndSync(LivingEntity entity, int current) {
        setAndSync(entity, get(entity).withCurrent(current));
    }

    /** Only the player itself needs its juice (HUD). */
    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new SyncJuicePayload(get(player)));
    }
}
