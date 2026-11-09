package com.omori.omorimod.abyss;

import com.omori.omorimod.OmoriMod;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.core.Direction;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * THE ABYSS's blocks (AbyssBuilder lays them; their pictures OMORI's own, DW_Abyss's: tools/abyss/AbyssOriginals): its
 * floor (light, tinted by how deep its floor is, giving that floor's light), its caves' walls and roofs (OMORI's dark purple
 * spikes), its ladders (a hole in the floor with the pink ladder down it; the pink ladder up through a hole in the roof:
 * either one used, the screen goes dark and OMORI is on the next floor, TheAbyss.climb; nobody climbs them), ABBI'S LAIR's
 * static and black floor, LOWER 4's whirlpools (three blocks by three; stepped on, away to the other one). Nobody breaks
 * them (whitespace/WhiteSpaceRules), no items.
 */
public final class AbyssBlocks {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(OmoriMod.MOD_ID);

    private AbyssBlocks() {
    }

    private static BlockBehaviour.Properties dark(MapColor color, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(-1, 3_600_000).noLootTable().sound(sound).pushReaction(PushReaction.BLOCK);
    }

    /** How much light a floor block gives (its floor's: AbyssLayout.Floor.light). */
    public static final IntegerProperty LIGHT = IntegerProperty.create("light", 0, 15);

    public static final DeferredBlock<Block> FLOOR = BLOCKS.register("abyss_floor", () -> new Lit(dark(MapColor.COLOR_BLUE, SoundType.STONE)
            .lightLevel(s -> s.getValue(LIGHT))));
    public static final DeferredBlock<Block> ROCK = BLOCKS.register("abyss_rock", () -> new Block(dark(MapColor.COLOR_PURPLE, SoundType.STONE)));
    /** The pink ladder up, standing in the middle of its block, up through a hole in the cave's roof (FACING: the way it faces). */
    public static final DeferredBlock<Block> LADDER = BLOCKS.register("abyss_ladder", () -> new UpLadder(dark(MapColor.COLOR_PINK, SoundType.LADDER)
            .noOcclusion().noCollission().lightLevel(s -> 7)));
    /** A ladder down: a hole in the floor (its floor's colour round it, giving its light), the pink ladder down it. */
    public static final DeferredBlock<Block> LADDER_HOLE = BLOCKS.register("abyss_ladder_hole", () -> new LadderHole(dark(MapColor.COLOR_BLACK, SoundType.STONE)
            .lightLevel(s -> s.getValue(LIGHT))));
    /** ABBI'S LAIR's walls: grey static, lit by itself (she and her tentacles black against it). */
    public static final DeferredBlock<Block> STATIC = BLOCKS.register("abyss_static", () -> new Block(dark(MapColor.COLOR_GRAY, SoundType.STONE)
            .lightLevel(s -> 15)));
    public static final DeferredBlock<Block> BLACK = BLOCKS.register("abyss_black", () -> new Block(dark(MapColor.COLOR_BLACK, SoundType.STONE)));
    public static final DeferredBlock<Block> WHIRLPOOL = BLOCKS.register("abyss_whirlpool", () -> new Whirlpool(dark(MapColor.COLOR_PURPLE, SoundType.STONE)
            .lightLevel(s -> 4)));

    /** A block giving the light its LIGHT says. */
    public static class Lit extends Block {
        public Lit(BlockBehaviour.Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(LIGHT, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(LIGHT);
        }
    }

    /** The pink ladder up: walked into or used, OMORI goes up a floor (TheAbyss.climb). Nothing stands in the way of it. */
    public static class UpLadder extends HorizontalDirectionalBlock {
        private static final MapCodec<UpLadder> CODEC = simpleCodec(UpLadder::new);
        private static final VoxelShape ALONG_X = Shapes.box(0, 0, 0.4, 1, 1, 0.6), ALONG_Z = Shapes.box(0.4, 0, 0, 0.6, 1, 1);

        public UpLadder(BlockBehaviour.Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH));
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
            return state.getValue(FACING).getAxis() == Direction.Axis.Z ? ALONG_X : ALONG_Z;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide && player instanceof ServerPlayer server) {
                TheAbyss.climb(server, pos, true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    /** A ladder down: stepped on or used, OMORI goes down a floor (TheAbyss.climb). */
    public static class LadderHole extends Lit {
        public LadderHole(BlockBehaviour.Properties properties) {
            super(properties);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide && player instanceof ServerPlayer server) {
                TheAbyss.climb(server, pos, false);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    /** One of a whirlpool's nine blocks (PART: row by row from its north-west corner); stepped on: away (TheAbyss.whirl). */
    public static class Whirlpool extends Block {
        public static final IntegerProperty PART = IntegerProperty.create("part", 0, 8);

        public Whirlpool(BlockBehaviour.Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(PART, 4));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(PART);
        }

        @Override
        public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
            if (!level.isClientSide && entity instanceof ServerPlayer player) {
                TheAbyss.whirl(player, pos);
            }
            super.stepOn(level, pos, state, entity);
        }
    }
}
