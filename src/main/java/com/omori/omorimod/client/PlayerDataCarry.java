package com.omori.omorimod.client;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

import java.util.List;
import java.util.function.Supplier;

/**
 * The client's own copy of the player's data carried over to the new player it gets on respawning or changing
 * dimension (the server sends it again then too, event/SyncEvents; until it arrives, and if a respawn comes without
 * it, nothing is lost: the HANGMAN KEYS it has, its CLAMS, JUICE, OMORI EXP, CHARMS, skills, POCKET, battle state, what
 * HECTOR tells).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class PlayerDataCarry {

    private static final List<Supplier<? extends AttachmentType<?>>> CARRIED = List.of(ModAttachments.KEYS, ModAttachments.CLAMS,
            ModAttachments.JUICE, ModAttachments.OMORI_EXP, ModAttachments.CHARMS, ModAttachments.SKILLS, ModAttachments.POCKET,
            ModAttachments.BATTLE, ModAttachments.HECTOR, ModAttachments.TV_GIRL);

    private PlayerDataCarry() {
    }

    @SubscribeEvent
    public static void onClone(ClientPlayerNetworkEvent.Clone event) {
        LocalPlayer from = event.getOldPlayer(), to = event.getNewPlayer();
        for (Supplier<? extends AttachmentType<?>> type : CARRIED) {
            carry(from, to, type.get());
        }
    }

    private static <T> void carry(LocalPlayer from, LocalPlayer to, AttachmentType<T> type) {
        if (from.hasData(type)) {
            to.setData(type, from.getData(type));
        }
    }
}
