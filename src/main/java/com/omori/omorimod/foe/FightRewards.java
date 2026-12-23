package com.omori.omorimod.foe;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.charm.Charm;
import com.omori.omorimod.charm.CharmEffect;
import com.omori.omorimod.charm.CharmUtil;
import com.omori.omorimod.clams.ClamsUtil;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.message.OmoriMessages;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** What a fight of BLACK SPACE's gives when it is won (friends/FriendsFight, faceless/MeatRoom), to an OMORI, its charm counted. */
public final class FightRewards {

    private FightRewards() {
    }

    public static void give(ServerPlayer player, int wonExp, int wonClams) {
        if (!JuiceUtil.isOmori(player)) {
            return;
        }
        Charm charm = CharmUtil.worn(player);
        int exp = (int) Math.round(wonExp * (charm == null ? 1 : charm.expMultiplier()));
        int clams = wonClams * (charm != null && charm.has(CharmEffect.CLAMS_X2) ? 2 : 1);
        OmoriExp.addAndSync(player, exp);
        ClamsUtil.add(player, clams);
        OmoriMessages.show(player, Component.translatable("message." + OmoriMod.MOD_ID + ".friends.rewards", clams, exp));
    }
}
