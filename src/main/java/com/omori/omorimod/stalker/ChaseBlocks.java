package com.omori.omorimod.stalker;

import com.omori.omorimod.OmoriMod;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * SOMETHING's corridor's blocks, from OMORI's map 213 (tools/SomethingChaseArt): its wallpaper, its floor's boards and
 * the same boards darker for the ceiling. Each OMORI tile (32 px) is two blocks across: {@link #PIECE} says which
 * quarter of it (0 top left, 1 top right, 2 bottom left, 3 bottom right). Never broken.
 */
public final class ChaseBlocks {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(OmoriMod.MOD_ID);
    public static final IntegerProperty PIECE = IntegerProperty.create("piece", 0, 3);

    public static final DeferredBlock<Block> WALL = BLOCKS.register("chase_wall", () -> new Tiled(solid()));
    public static final DeferredBlock<Block> FLOOR = BLOCKS.register("chase_floor", () -> new Tiled(solid()));
    public static final DeferredBlock<Block> CEILING = BLOCKS.register("chase_ceiling", () -> new Tiled(solid()));
    /** Black: the bottom of the holes. */
    public static final DeferredBlock<Block> DARK = BLOCKS.register("chase_dark", () -> new Block(solid()));

    private ChaseBlocks() {
    }

    private static BlockBehaviour.Properties solid() {
        return BlockBehaviour.Properties.of().strength(-1, 3600000).noLootTable().sound(SoundType.WOOD)
                .isValidSpawn((state, level, pos, type) -> false).pushReaction(PushReaction.BLOCK);
    }

    /** A block of a quarter of one of OMORI's tiles. */
    private static final class Tiled extends Block {
        private Tiled(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(PIECE, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(PIECE);
        }
    }
}
