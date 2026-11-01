package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.hangman.ModEntities;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.EntranceOfferPayload;
import com.omori.omorimod.network.ImportantPickupPayload;
import com.omori.omorimod.tvgirl.ImportantItemEntity;
import com.omori.omorimod.tvgirl.RemoteExecutor;
import com.omori.omorimod.tvgirl.TvGirlBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * TV GIRL'S REMOTE EXECUTOR's client side: its menu of hacks (RemoteExecutorScreen), IMPORTANT things lying about as
 * KEYS do (ImportantItemRenderer, ImportantPickupScreen: only omori players that haven't got them see them), world
 * entrances' flags (EntranceFlagRenderer), the way out's choice of where to come out (EntranceChoiceScreen).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class TvGirlClient {

    private TvGirlClient() {
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        RemoteExecutor.openScreen = RemoteExecutorScreen::open;
        ImportantItemEntity.clientSees = TvGirlClient::sees;
        ImportantPickupPayload.clientHandler = ImportantPickupScreen::play;
        EntranceOfferPayload.clientHandler = EntranceChoiceScreen::offer;
        event.registerEntityRenderer(ModEntities.IMPORTANT_ITEM.get(), ImportantItemRenderer::new);
        event.registerBlockEntityRenderer(TvGirlBlocks.ENTRANCE_FLAG_ENTITY.get(), context -> new EntranceFlagRenderer());
    }

    /** Only omori players see one, until they have it (creative: still, half see-through). */
    private static boolean sees(ImportantItemEntity entity) {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && JuiceUtil.isOmori(player) && (entity.forPlayer(player) || player.isCreative());
    }
}
