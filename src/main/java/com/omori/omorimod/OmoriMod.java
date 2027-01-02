package com.omori.omorimod;

import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.hangman.ModEntities;
import com.omori.omorimod.item.ModItems;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.stats.OmoriStatsConfig;
import com.omori.omorimod.headspace.HeadspaceBlocks;
import com.omori.omorimod.neighbors.NeighborsBlocks;
import com.omori.omorimod.whitespace.WhiteSpaceBlocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

@Mod(OmoriMod.MOD_ID)
public class OmoriMod {

    public static final String MOD_ID = "omori";

    public OmoriMod(IEventBus modBus, ModContainer container) {
        ModAttachments.ATTACHMENTS.register(modBus);
        WhiteSpaceBlocks.BLOCKS.register(modBus);
        WhiteSpaceBlocks.BLOCK_ENTITIES.register(modBus);
        NeighborsBlocks.BLOCKS.register(modBus);
        NeighborsBlocks.BLOCK_ENTITIES.register(modBus);
        HeadspaceBlocks.BLOCKS.register(modBus);
        HeadspaceBlocks.BLOCK_ENTITIES.register(modBus);
        com.omori.omorimod.redspace.RedSpaceBlocks.BLOCKS.register(modBus);
        com.omori.omorimod.blackspace.BlackSpaceBlocks.BLOCKS.register(modBus);
        com.omori.omorimod.fear.FearArenaBlocks.BLOCKS.register(modBus);
        com.omori.omorimod.stalker.ChaseBlocks.BLOCKS.register(modBus);
        com.omori.omorimod.melon.WatermelonBlocks.BLOCKS.register(modBus);
        com.omori.omorimod.tvgirl.TvGirlBlocks.BLOCKS.register(modBus);
        com.omori.omorimod.tvgirl.TvGirlBlocks.BLOCK_ENTITIES.register(modBus);
        com.omori.omorimod.deepwell.DeepWellBlocks.BLOCKS.register(modBus);
        com.omori.omorimod.rift.SeaWater.FLUIDS.register(modBus);
        com.omori.omorimod.rift.SeaWater.BLOCKS.register(modBus);
        com.omori.omorimod.deepwell.DeepWellBlocks.CHUNK_GENERATORS.register(modBus);
        com.omori.omorimod.abyss.AbyssBlocks.BLOCKS.register(modBus);
        com.omori.omorimod.abyss.AbyssEntities.ENTITY_TYPES.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModItems.TABS.register(modBus);
        ModEntities.ENTITY_TYPES.register(modBus);
        com.omori.omorimod.glitch.GlitchEntities.ENTITY_TYPES.register(modBus);
        com.omori.omorimod.something.SomethingEntities.ENTITY_TYPES.register(modBus);
        com.omori.omorimod.kitekid.KiteKidEntities.ENTITY_TYPES.register(modBus);
        com.omori.omorimod.friends.FriendEntities.ENTITY_TYPES.register(modBus);
        com.omori.omorimod.faceless.FacelessEntities.ENTITY_TYPES.register(modBus);
        com.omori.omorimod.spider.SpiderEntities.ENTITY_TYPES.register(modBus);
        com.omori.omorimod.melon.boss.MelonEntities.ENTITY_TYPES.register(modBus);
        com.omori.omorimod.stranger.StrangerEntities.ENTITY_TYPES.register(modBus);
        com.omori.omorimod.crawler.CrawlerEntities.ENTITY_TYPES.register(modBus);
        com.omori.omorimod.juice.JuiceEntities.ENTITY_TYPES.register(modBus);
        ModSounds.SOUNDS.register(modBus);
        ModEffects.EFFECTS.register(modBus);
        com.omori.omorimod.effect.ModParticles.PARTICLES.register(modBus);
        container.registerConfig(ModConfig.Type.CLIENT, OmoriClientConfig.SPEC);
        container.registerConfig(ModConfig.Type.SERVER, OmoriStatsConfig.SPEC);
        container.registerConfig(ModConfig.Type.SERVER, com.omori.omorimod.headspace.MariConfig.SPEC, "omori-mari-server.toml");
        container.registerConfig(ModConfig.Type.SERVER, com.omori.omorimod.battle.DefeatConfig.SPEC, "omori-defeat-server.toml");
        container.registerConfig(ModConfig.Type.SERVER, com.omori.omorimod.followup.UltisConfig.SPEC, "omori-ultis-server.toml");
        container.registerConfig(ModConfig.Type.SERVER, com.omori.omorimod.classes.OmoriNamesConfig.SPEC, "omori-names-server.toml");
        container.registerConfig(ModConfig.Type.SERVER, com.omori.omorimod.glitch.GlitchConfig.SPEC, "omori-glitch-server.toml");
        container.registerConfig(ModConfig.Type.SERVER, com.omori.omorimod.stalker.StalkConfig.SPEC, "omori-something-server.toml");
        container.registerConfig(ModConfig.Type.SERVER, com.omori.omorimod.fear.FearConfig.SPEC, "omori-fears-server.toml");
        container.registerConfig(ModConfig.Type.SERVER, com.omori.omorimod.stranger.StrangerConfig.SPEC, "omori-stranger-server.toml");
        container.registerConfig(ModConfig.Type.COMMON, com.omori.omorimod.balance.BalanceConfig.SPEC, "omori-balance.toml");
        container.registerConfig(ModConfig.Type.COMMON, com.omori.omorimod.foe.book.FoesConfig.SPEC, "omori-foes.toml");
    }
}
