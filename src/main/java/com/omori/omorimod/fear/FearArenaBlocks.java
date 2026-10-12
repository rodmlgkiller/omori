package com.omori.omorimod.fear;

import com.mojang.serialization.MapCodec;
import com.omori.omorimod.OmoriMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The fear arenas' blocks (FearArena), drawn with OMORI's hallucination tiles (FEAR OF HEIGHTS, map 322; cut by
 * tools/FearTiles): Sunny's house at night, deep blue, and its things (its doors, its grandfather clock, its window,
 * the moving boxes). Never broken, nothing dropped.
 */
public final class FearArenaBlocks {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(OmoriMod.MOD_ID);

    /** The deep blue wallpaper with its leaves. */
    public static final DeferredBlock<Block> WALLPAPER = BLOCKS.register("fear_wallpaper", () -> new Block(solid(SoundType.WOOD)));
    /** The house's floor, dark blue with specks. */
    public static final DeferredBlock<Block> FLOOR = BLOCKS.register("fear_floor", () -> new Block(solid(SoundType.WOOD)));
    /** The staircase's wood, whole: the landing at its foot. */
    public static final DeferredBlock<Block> LANDING = BLOCKS.register("fear_landing", () -> new Block(solid(SoundType.WOOD)));
    /** The long staircase's steps (stairs, half a block a step). */
    public static final DeferredBlock<Block> STAIRS = BLOCKS.register("fear_stairs",
            () -> new StairBlock(LANDING.get().defaultBlockState(), solid(SoundType.WOOD)));
    /** The dark: what nothing is drawn on (the rocks in the deep water, the spiders' nests are of it too). */
    public static final DeferredBlock<Block> DARK = BLOCKS.register("fear_dark", () -> new Block(solid(SoundType.STONE)));
    /** A black cord hanging over the wallpaper (the fear of heights'), walked through. */
    public static final DeferredBlock<Block> CORD = BLOCKS.register("fear_cord", () -> new Hanging(hanging()));
    /** A cord's end: a black hand reaching down. */
    public static final DeferredBlock<Block> CORD_END = BLOCKS.register("fear_cord_end", () -> new Hanging(hanging()));
    /** A black hand reaching up on its cord (CORD), from the bottom of the fear of drowning's water, as weed. */
    public static final DeferredBlock<Block> HAND_UP = BLOCKS.register("fear_hand_up", () -> new Hanging(hanging()));
    /** The house's doors (two blocks high), its grandfather clock (two high), its window (two wide): facing the room. */
    public static final DeferredBlock<Block> DOOR_LOWER = facing("fear_door_lower"), DOOR_UPPER = facing("fear_door_upper"),
            WINDOW_LEFT = facing("fear_window_left"), WINDOW_RIGHT = facing("fear_window_right");
    /** The grandfather clock (3D, models/block/fear_clock_*), its back to the wall. */
    public static final DeferredBlock<Block> CLOCK_LOWER = BLOCKS.register("fear_clock_lower",
            () -> new Clock(solid(SoundType.WOOD).noOcclusion(), Block.box(3, 0, 7, 13, 16, 16)));
    public static final DeferredBlock<Block> CLOCK_UPPER = BLOCKS.register("fear_clock_upper",
            () -> new Clock(solid(SoundType.WOOD).noOcclusion(), Block.box(2, 0, 6, 14, 16, 16)));
    /** A moving box (Sunny's family is leaving). */
    public static final DeferredBlock<Block> BOX = BLOCKS.register("fear_box", () -> new Block(solid(SoundType.WOOD)));

    private FearArenaBlocks() {
    }

    private static DeferredBlock<Block> facing(String name) {
        return BLOCKS.register(name, () -> new Facing(solid(SoundType.WOOD)));
    }

    private static BlockBehaviour.Properties solid(SoundType sound) {
        return BlockBehaviour.Properties.of().strength(-1, 3600000).noLootTable().sound(sound)
                .isValidSpawn((state, level, pos, type) -> false).pushReaction(PushReaction.BLOCK);
    }

    private static BlockBehaviour.Properties hanging() {
        return BlockBehaviour.Properties.of().strength(-1, 3600000).noLootTable().noCollission().noOcclusion().sound(SoundType.WOOL)
                .isValidSpawn((state, level, pos, type) -> false).pushReaction(PushReaction.BLOCK);
    }

    /** Hanging down the wall (or growing up from the bottom of the water, in it), walked through. */
    private static final class Hanging extends Block implements net.minecraft.world.level.block.SimpleWaterloggedBlock {
        private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 16, 12);
        private static final net.minecraft.world.level.block.state.properties.BooleanProperty WATERLOGGED =
                net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED;

        Hanging(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(WATERLOGGED, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(WATERLOGGED);
        }

        @Override
        protected net.minecraft.world.level.material.FluidState getFluidState(BlockState state) {
            return state.getValue(WATERLOGGED) ? net.minecraft.world.level.material.Fluids.WATER.getSource(false) : super.getFluidState(state);
        }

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
    }

    /** A thing standing against the wall, facing the room: as shaped facing north ({@code north}), turned with it. */
    public static final class Clock extends HorizontalDirectionalBlock {
        private static final MapCodec<Clock> CODEC = simpleCodec(properties -> new Clock(properties, Shapes.block()));
        private final java.util.Map<Direction, VoxelShape> shapes = new java.util.EnumMap<>(Direction.class);

        Clock(Properties properties, VoxelShape north) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
            net.minecraft.world.phys.AABB box = north.bounds();
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                shapes.put(facing, turned(box, facing));
            }
        }

        /** {@code box} (facing north) turned to face {@code facing}, about the block's middle as the model is (y 90 a quarter clockwise). */
        private static VoxelShape turned(net.minecraft.world.phys.AABB box, Direction facing) {
            return switch (facing) {
                case SOUTH -> Shapes.box(1 - box.maxX, box.minY, 1 - box.maxZ, 1 - box.minX, box.maxY, 1 - box.minZ);
                case EAST -> Shapes.box(1 - box.maxZ, box.minY, box.minX, 1 - box.minZ, box.maxY, box.maxX);
                case WEST -> Shapes.box(box.minZ, box.minY, 1 - box.maxX, box.maxZ, box.maxY, 1 - box.minX);
                default -> Shapes.box(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
            };
        }

        @Override
        protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return shapes.get(state.getValue(FACING));
        }
    }

    /** Drawn on its front, which faces one way (FACING). */
    public static final class Facing extends HorizontalDirectionalBlock {
        private static final MapCodec<Facing> CODEC = simpleCodec(Facing::new);

        Facing(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }
    }
}
