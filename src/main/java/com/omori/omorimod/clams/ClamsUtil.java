package com.omori.omorimod.clams;

import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.charm.Charm;
import com.omori.omorimod.charm.CharmEffect;
import com.omori.omorimod.charm.CharmUtil;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.network.SyncClamsPayload;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * CLAMS, OMORI's money: omori players earn them by defeating foes (half the foe's max health, rounded; twice that
 * with CLAM COIN), and see them in the OMORI menu. Nothing spends them yet.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class ClamsUtil {

    public static final int MAX = 999_999;

    private ClamsUtil() {
    }

    public static int get(Player player) {
        return player.getData(ModAttachments.CLAMS);
    }

    public static void set(ServerPlayer player, int clams) {
        player.setData(ModAttachments.CLAMS, Math.clamp(clams, 0, MAX));
        sync(player);
    }

    public static void add(ServerPlayer player, int clams) {
        set(player, get(player) + clams);
    }

    /** The CLAMS a defeated foe is worth: half its max health, at least 1 (one of OMORI's enemies: as the settings say, omori-foes.toml). */
    public static int worth(LivingEntity foe) {
        if (foe instanceof com.omori.omorimod.foe.OmoriFoe its) {
            float times = its.rules().times(com.omori.omorimod.foe.book.FoeStat.CLAMS);
            int comes = Math.max(1, Math.round(its.healthAsItComes() / 2));
            return times == 1 ? comes : Math.round(comes * times);
        }
        return Math.max(1, Math.round(foe.getMaxHealth() / 2));
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity foe = event.getEntity();
        // (STRANGER's little ones give nothing: the user's.)
        if (foe.level().isClientSide() || foe instanceof ArmorStand || foe instanceof com.omori.omorimod.stranger.StrangerLittleOne
                || !(event.getSource().getEntity() instanceof ServerPlayer player) || player == foe
                || !ClassUtil.hasClass(player, OmoriClassRules.OMORI)) {
            return;
        }
        Charm charm = CharmUtil.worn(player);
        // One of OMORI's enemies (a glitch, a SOMETHING): also the CLAMS and EXP it gave in OMORI (foe/OmoriFoe); one another
        // brought, nothing.
        com.omori.omorimod.foe.OmoriFoe glitch = foe instanceof com.omori.omorimod.foe.OmoriFoe g ? g : null;
        if (glitch != null && glitch.givesNothing()) {
            return;
        }
        // (All of it more, for one met on its own: the crops' three moles.)
        int times = glitch != null ? glitch.rewardTimes() : 1;
        int earned = (worth(foe) + (glitch != null ? glitch.clamsGiven() : 0)) * (charm != null && charm.has(CharmEffect.CLAMS_X2) ? 2 : 1) * times;
        add(player, earned);
        // (Down in the DEEP WELL, no OMORI EXP: its foes give Minecraft's, orbs and loot: deepwell/DeepWellLoot.)
        int exp = glitch == null || com.omori.omorimod.deepwell.DeepWell.isIn(foe.level()) || com.omori.omorimod.abyss.TheAbyss.isIn(foe.level()) ? 0
                : (int) Math.round(glitch.expGiven() * (charm == null ? 1 : charm.expMultiplier())) * times;
        if (exp > 0) {
            com.omori.omorimod.exp.OmoriExp.addAndSync(player, exp);
            OmoriMessages.show(player, Component.translatable("message." + OmoriMod.MOD_ID + ".clams.earned_exp", earned, exp));
        } else {
            OmoriMessages.show(player, Component.translatable("message." + OmoriMod.MOD_ID + ".clams.earned", earned));
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }

    /** Only the player itself needs its CLAMS (menu). */
    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new SyncClamsPayload(get(player)));
    }
}
