package com.omori.omorimod.exp;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.charm.Charm;
import com.omori.omorimod.charm.CharmUtil;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.network.SyncExpPayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.stats.OmoriStatsApplier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * OMORI EXP: a total per player, separate from vanilla experience, turned into a level with {@link OmoriLevels}.
 * While a player has the omori class, every vanilla experience point they gain also counts as OMORI EXP.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class OmoriExp {

    /** OMORI EXP given per vanilla experience point. */
    public static final int EXP_PER_VANILLA_POINT = 1;

    private OmoriExp() {
    }

    public static int getTotal(Player player) {
        return player.getData(ModAttachments.OMORI_EXP);
    }

    public static int getLevel(Player player) {
        return OmoriLevels.levelFor(getTotal(player));
    }

    /** Sets the total (clamped to 0 .. level 50), announces any level gained and syncs. */
    public static void setTotalAndSync(ServerPlayer player, int total) {
        int before = getLevel(player);
        player.setData(ModAttachments.OMORI_EXP, Math.clamp(total, 0, OmoriLevels.maxTotal()));
        int after = getLevel(player);
        if (after != before) {
            OmoriStatsApplier.apply(player, false);
        }
        if (after > before) {
            player.sendSystemMessage(Component.translatable("message." + OmoriMod.MOD_ID + ".exp.level_up",
                    player.getDisplayName(), after));
            ModSounds.playAt(player, ModSounds.LEVEL_UP);
        }
        sync(player);
    }

    public static void addAndSync(ServerPlayer player, int amount) {
        // long: adding to a total near the cap must not overflow before clamping.
        setTotalAndSync(player, (int) Math.min(Integer.MAX_VALUE, (long) getTotal(player) + amount));
    }

    public static void setLevelAndSync(ServerPlayer player, int level) {
        setTotalAndSync(player, OmoriLevels.totalFor(level));
    }

    /** Only the player itself needs its EXP (HUD). */
    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new SyncExpPayload(getTotal(player)));
    }

    /** Orbs, /xp add ... points, smelting, breeding...: everything that goes through Player#giveExperiencePoints. */
    @SubscribeEvent
    public static void onVanillaXp(PlayerXpEvent.XpChange event) {
        if (event.getAmount() > 0 && event.getEntity() instanceof ServerPlayer player
                && ClassUtil.hasClass(player, OmoriClassRules.OMORI)) {
            // BOOK, TULIP HAIRSTICK: the wearer gains more EXP.
            Charm charm = CharmUtil.worn(player);
            double multiplier = charm == null ? 1 : charm.expMultiplier();
            addAndSync(player, (int) Math.round(event.getAmount() * EXP_PER_VANILLA_POINT * multiplier));
        }
    }
}
