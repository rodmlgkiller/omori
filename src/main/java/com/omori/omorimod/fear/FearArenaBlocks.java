package com.omori.omorimod.fear;

import com.omori.omorimod.OmoriMod;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The fear arenas' blocks (FearArena), drawn with OMORI's hallucination tiles (FEAR OF HEIGHTS, map 322; cut by
 * tools/FearTiles): Sunny's house at night, deep blue. Never broken, nothing dropped.
 */
public final class FearArenaBlocks {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(OmoriMod.MOD_ID);

    /** The deep blue wallpaper with its leaves. */
    public static final DeferredBlock<Block> WALLPAPER = BLOCKS.register("fear_wallpaper", () -> new Block(solid(SoundType.WOOD)));
    /** The house's floor, dark blue with specks. */
    public static final DeferredBlock<Block> FLOOR = BLOCKS.register("fear_floor", () -> new Block(solid(SoundType.WOOD)));
    /** The long staircase's steps. */
    public static final DeferredBlock<Block> STAIRS = BLOCKS.register("fear_stairs", () -> new Block(solid(SoundType.WOOD)));
    /** The dark: what nothing is drawn on (the rocks in the deep water, the spiders' nests are of it too). */
    public static final DeferredBlock<Block> DARK = BLOCKS.register("fear_dark", () -> new Block(solid(SoundType.STONE)));
    /** A black cord hanging over the wallpaper (the fear of heights'), walked through. */
    public static final DeferredBlock<Block> CORD = BLOCKS.register("fear_cord", () -> new Block(BlockBehaviour.Properties.of()
            .strength(-1, 3600000).noLootTable().noCollission().noOcclusion().sound(SoundType.WOOL)
            .isValidSpawn((state, level, pos, type) -> false).pushReaction(PushReaction.BLOCK)) {
        private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 16, 12);

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Shapes.empty();
        }

        @Override
        protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
            return true;
        }
    });

    private FearArenaBlocks() {
    }

    private static BlockBehaviour.Properties solid(SoundType sound) {
        return BlockBehaviour.Properties.of().strength(-1, 3600000).noLootTable().sound(sound)
                .isValidSpawn((state, level, pos, type) -> false).pushReaction(PushReaction.BLOCK);
    }
}
