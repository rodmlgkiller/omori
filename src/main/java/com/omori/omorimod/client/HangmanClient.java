package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.hangman.Hangman;
import com.omori.omorimod.hangman.KeyEntity;
import com.omori.omorimod.hangman.ModEntities;
import com.omori.omorimod.network.KeyPickupPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The HANGMAN's client side: the KEY renderer, who sees which KEY, and the pickup scene. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class HangmanClient {

    private HangmanClient() {
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        KeyEntity.clientSees = HangmanClient::sees;
        KeyPickupPayload.clientHandler = KeyPickupScreen::play;
        event.registerEntityRenderer(ModEntities.KEY.get(), KeyRenderer::new);
    }

    /**
     * Only omori players see the KEYS, each one until they have picked it up; in creative they still see (half
     * transparent, see {@link #owned}) and can hit away the ones they have.
     */
    private static boolean sees(KeyEntity key) {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && ClassUtil.hasClass(player, OmoriClassRules.OMORI)
                && (!Hangman.get(player).has(key.letter()) || player.isCreative())
                && !com.omori.omorimod.headspace.StrangerHung.anothers(player, key);
    }

    /** Whether the local player already has this KEY (drawn at half opacity in creative). */
    static boolean owned(KeyEntity key) {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && Hangman.get(player).has(key.letter());
    }
}
