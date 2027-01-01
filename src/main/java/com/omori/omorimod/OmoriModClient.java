package com.omori.omorimod;

import com.omori.omorimod.client.ConfigScreens;
import com.omori.omorimod.stats.StatWords;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/**
 * What only a client registers: the mod's config files edited in game (Mods, OMORI, Config: NeoForge's own screen over
 * every ModConfigSpec of the mod; the user, 2026-12-26). Their names and tooltips: omori.configuration.* in the
 * language files. The per world ones (server) only from inside a world, not open to LAN nor on someone else's server.
 */
@Mod(value = OmoriMod.MOD_ID, dist = Dist.CLIENT)
public final class OmoriModClient {

    public OmoriModClient(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigScreens::create);
        // (Who reads how many points a SNACK or a CHARM gives: stats/StatWords.)
        StatWords.reader = () -> Minecraft.getInstance().player;
    }
}
