package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.classes.OmoriNamesConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;

/** The name tag over an OMORI player shows the name OMORI players go by (OmoriNamesConfig.nameTag), not the player's. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class OmoriNameTags {

    private OmoriNameTags() {
    }

    @SubscribeEvent
    public static void onNameTag(RenderNameTagEvent event) {
        if (event.getEntity() instanceof Player player && OmoriNamesConfig.nameTag() && ClassUtil.hasClass(player, OmoriClassRules.OMORI)) {
            event.setContent(Component.literal(OmoriNamesConfig.name()));
        }
    }
}
