package com.omori.omorimod.whitespace;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.neighbors.NeighborsRoom;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PlaceOnWaterBlockItem;
import net.minecraft.world.item.SolidBucketItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;

import java.util.EnumSet;
import java.util.Set;

/**
 * WHITE SPACE stays as it is: nobody (not even in creative) breaks or places anything there, explosions break
 * nothing, and nothing spawns there on its own (its biome has no mobs either). Its weather is in its biome (no
 * precipitation) and on the client (WhiteSpaceClient).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class WhiteSpaceRules {

    /** The ways mobs appear by themselves; a spawn egg or /summon still works. */
    private static final Set<MobSpawnType> NATURAL = EnumSet.of(MobSpawnType.NATURAL, MobSpawnType.CHUNK_GENERATION,
            MobSpawnType.STRUCTURE, MobSpawnType.PATROL, MobSpawnType.REINFORCEMENT, MobSpawnType.JOCKEY,
            MobSpawnType.SPAWNER, MobSpawnType.TRIAL_SPAWNER, MobSpawnType.EVENT);

    private WhiteSpaceRules() {
    }

    private static boolean in(LevelAccessor level) {
        return level instanceof Level each && (WhiteSpace.isIn(each) || NeighborsRoom.isIn(each) || Headspace.isIn(each)
                || com.omori.omorimod.blackspace.BlackSpace.anywhere(each) || com.omori.omorimod.fear.FearArena.isIn(each)
                || com.omori.omorimod.redspace.RedSpace.isIn(each) || com.omori.omorimod.deepwell.DeepWell.isIn(each)
                || com.omori.omorimod.abyss.TheAbyss.isIn(each) || com.omori.omorimod.stalker.SomethingChase.isIn(each));
    }

    // Breaking: stopped before it starts on the client (also creative's instant break), and on the server.
    // (But a WATERMELON set down there: smashed.)

    private static boolean melon(net.minecraft.world.level.block.state.BlockState state) {
        return state.getBlock() instanceof com.omori.omorimod.melon.WatermelonBlock;
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (in(event.getLevel()) && !melon(event.getLevel().getBlockState(event.getPos()))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (in(event.getEntity().level()) && !melon(event.getState())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (in(event.getLevel()) && !melon(event.getState())) {
            event.setCanceled(true);
        }
    }

    // Placing: no item is used on a block (blocks, spawn eggs, buckets...); things can still be used, and eaten.

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (in(event.getLevel())) {
            event.setUseItem(TriState.FALSE);
        }
    }

    /** Items that place something without being used on a block (buckets, boats, lily pads). */
    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        Item item = event.getItemStack().getItem();
        if (in(event.getLevel()) && (item instanceof BucketItem || item instanceof SolidBucketItem
                || item instanceof BoatItem || item instanceof PlaceOnWaterBlockItem)) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (in(event.getLevel())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (in(event.getLevel())) {
            event.getAffectedBlocks().clear();
        }
    }

    // Spawning.

    @SubscribeEvent
    public static void onSpawnCheck(MobSpawnEvent.PositionCheck event) {
        if (in(event.getLevel().getLevel()) && NATURAL.contains(event.getSpawnType())) {
            event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
        }
    }

    @SubscribeEvent
    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        if (in(event.getLevel().getLevel()) && NATURAL.contains(event.getSpawnType())) {
            event.setSpawnCancelled(true);
        }
    }
}
