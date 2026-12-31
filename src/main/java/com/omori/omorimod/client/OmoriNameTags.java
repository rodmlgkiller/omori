package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.classes.OmoriNamesConfig;
import com.omori.omorimod.classes.OmoriUnmask;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;

/**
 * The name tag over an OMORI player shows the name OMORI players go by (OmoriNamesConfig.nameTag), not the player's;
 * the player list shows its face as it looks (OmoriNamesConfig.tabListFace).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class OmoriNameTags {

    private OmoriNameTags() {
    }

    /** PlayerTabOverlayMixin: an OMORI player's face in the list, as it looks (its avatar; OmoriRosterPayload). */
    public static net.minecraft.client.resources.PlayerSkin tabSkin(net.minecraft.client.multiplayer.PlayerInfo info,
                                                                  net.minecraft.client.resources.PlayerSkin skin) {
        java.util.UUID id = info.getProfile().getId();
        if (Unmasked.plain(id)) {
            return skin;
        }
        if (com.omori.omorimod.headspace.StrangerPlayer.is(id)) {
            return AvatarSkins.stranger(false);
        }
        if (com.omori.omorimod.twoside.MirrorOmori.is(id)) {
            // (OMORI?: as it is seen, grey and cracked.)
            var level = net.minecraft.client.Minecraft.getInstance().level;
            return level != null && level.getPlayerByUUID(id) instanceof net.minecraft.client.player.AbstractClientPlayer seen ? seen.getSkin()
                    : AvatarSkins.cracked(AvatarSkins.of(com.omori.omorimod.classes.OmoriAvatar.OMORI, skin));
        }
        com.omori.omorimod.classes.OmoriAvatar avatar = com.omori.omorimod.network.OmoriRosterPayload.clientAvatar(info.getProfile().getId());
        return avatar != null && OmoriNamesConfig.tabListFace() ? AvatarSkins.of(avatar, skin) : skin;
    }

    @SubscribeEvent
    public static void onLogout(net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) {
        com.omori.omorimod.network.OmoriRosterPayload.clientClear();
    }

    @SubscribeEvent
    public static void onNameTag(RenderNameTagEvent event) {
        if (event.getEntity() instanceof Player shell && com.omori.omorimod.stranger.OmoriShell.is(shell.getUUID())) {
            // (OMORI's shell, come through its door after STRANGER's last stand: nobody's name over it.)
            event.setCanRender(net.neoforged.neoforge.common.util.TriState.FALSE);
            return;
        }
        if (com.omori.omorimod.client.DefeatClient.lyingDown(event.getEntity(), event.getPartialTick())) {
            // (Lying on its face: it would lie down with it.)
            event.setCanRender(net.neoforged.neoforge.common.util.TriState.FALSE);
            return;
        }
        if (WorldFearClient.covered(event.getEntity()) > 0.3F) {
            // (A fear's dark over it.)
            event.setCanRender(net.neoforged.neoforge.common.util.TriState.FALSE);
            return;
        }
        // (OMORI?: its own name.)
        if (event.getEntity() instanceof Player player && !com.omori.omorimod.twoside.MirrorOmori.is(player) && ClassUtil.hasClass(player, OmoriClassRules.OMORI)) {
            if (OmoriUnmask.plain(player)) {
                // (Seen as of no OMORI class: its own.)
                event.setContent(Component.literal(player.getGameProfile().getName()));
            } else if (OmoriNamesConfig.nameTag()) {
                event.setContent(Component.literal(OmoriNamesConfig.name()));
            }
        }
        if (event.getEntity() == net.minecraft.client.Minecraft.getInstance().player && Cinematic.playing()) {
            // (Its own film: no name over it.)
            event.setCanRender(net.neoforged.neoforge.common.util.TriState.FALSE);
        }
    }
}
