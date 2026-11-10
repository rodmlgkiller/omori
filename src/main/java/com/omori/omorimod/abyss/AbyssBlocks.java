package com.omori.omorimod.abyss;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.deepwell.DeepWellBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * THE ABYSS's blocks (AbyssBuilder lays them). What OMORI draws on its floors is drawn over them (client/AbyssClient:
 * each floor's own ground, its ladders, whirlpools and rocks; ABBI'S LAIR's static), so most of them are only what is
 * stood on or walked into:
 * <ul>
 * <li>its floor (the colour of OMORI's ground there under the picture of it, giving light), and the same with something
 * on it: a ladder's hole down (stepped on or used: down a floor, TheAbyss.climb), a whirlpool (stepped on: away to its
 * other one);</li>
 * <li>its caves' rock (OMORI's dark purple spikes, the picture going on from block to block: one of its four quarters
 * on each face, by where the block is);</li>
 * <li>a ladder up (unseen, in its niche in the wall: walked into, up a floor);</li>
 * <li>black (the bottom of the dark round the ENTRANCE's platforms, ABBI'S LAIR's floor, the niches' and shafts' dark), and ABBI'S
 * LAIR's shell (unseen, giving light: its static is drawn in front of it).</li>
 * </ul>
 * Nobody breaks them (whitespace/WhiteSpaceRules), no items.
 */
public final class AbyssBlocks {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(OmoriMod.MOD_ID);

    private AbyssBlocks() {
    }

    private static BlockBehaviour.Properties dark(MapColor color, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(-1, 3_600_000).noLootTable().sound(sound).pushReaction(PushReaction.BLOCK);
    }

    /** How much light a floor block gives. */
    public static final IntegerProperty LIGHT = IntegerProperty.create("light", 0, 15);
    /** Which quarter of the rock's picture a block shows: whether its x, y and z are odd. */
    public static final BooleanProperty ODD_X = BooleanProperty.create("odd_x"), ODD_Y = BooleanProperty.create("odd_y"),
            ODD_Z = BooleanProperty.create("odd_z");

    public static final DeferredBlock<Block> FLOOR = BLOCKS.register("abyss_floor", () -> new Lit(dark(MapColor.COLOR_BLUE, SoundType.STONE)
            .lightLevel(s -> s.getValue(LIGHT))));
    public static final DeferredBlock<Block> ROCK = BLOCKS.register("abyss_rock", () -> new Rock(dark(MapColor.COLOR_PURPLE, SoundType.STONE)));
    /** A ladder up: unseen (its picture is drawn at the back of its niche), walked into. */
    public static final DeferredBlock<Block> LADDER = BLOCKS.register("abyss_ladder", () -> new UpLadder(dark(MapColor.COLOR_PINK, SoundType.LADDER)
            .noOcclusion().noCollission().lightLevel(s -> 7)));
    /** A ladder down: floor with OMORI's hole and ladder drawn on it. */
    public static final DeferredBlock<Block> LADDER_HOLE = BLOCKS.register("abyss_ladder_hole", () -> new LadderHole(dark(MapColor.COLOR_BLACK, SoundType.STONE)
            .lightLevel(s -> s.getValue(LIGHT))));
    /** (ABBI'S LAIR's walls as they were built before: grey static. Kept for worlds built so.) */
    public static final DeferredBlock<Block> STATIC = BLOCKS.register("abyss_static", () -> new Block(dark(MapColor.COLOR_GRAY, SoundType.STONE)
            .lightLevel(s -> 15)));
    public static final DeferredBlock<Block> BLACK = BLOCKS.register("abyss_black", () -> new Block(dark(MapColor.COLOR_BLACK, SoundType.STONE)));
    public static final DeferredBlock<Block> WHIRLPOOL = BLOCKS.register("abyss_whirlpool", () -> new Whirlpool(dark(MapColor.COLOR_PURPLE, SoundType.STONE)
            .lightLevel(s -> 15)));
    /** ABBI'S LAIR's walls and roof: unseen, not gone through, giving light (OMORI's static is drawn in front of them). */
    public static final DeferredBlock<Block> SHELL = BLOCKS.register("abyss_shell", () -> new DeepWellBlocks.PaintingWall(dark(MapColor.NONE, SoundType.STONE)
            .noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false).isRedstoneConductor((s, l, p) -> false)
            .lightLevel(s -> 15)));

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

    /** Its caves' rock: which quarter of OMORI's spikes it shows on each face goes by where it is. */
    public static class Rock extends Block {
        public Rock(BlockBehaviour.Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(ODD_X, false).setValue(ODD_Y, false).setValue(ODD_Z, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(ODD_X, ODD_Y, ODD_Z);
        }

        /** As it is at that place. */
        public static BlockState at(int x, int y, int z) {
            return ROCK.get().defaultBlockState().setValue(ODD_X, (x & 1) == 1).setValue(ODD_Y, (y & 1) == 1).setValue(ODD_Z, (z & 1) == 1);
        }
    }

    /** A ladder up: walked into, OMORI goes up a floor (TheAbyss.climb). Nothing of it is in the way, or pointed at. */
    public static class UpLadder extends Block {
        /** (As it was built before: which way its picture faced.) */
        public static final DirectionProperty FACING = net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING;

        public UpLadder(BlockBehaviour.Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override
        protected RenderShape getRenderShape(BlockState state) {
            return RenderShape.INVISIBLE;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Shapes.empty();
        }

        @Override
        protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
            return true;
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

    /** One of a whirlpool's blocks; stepped on: away (TheAbyss.whirl). */
    public static class Whirlpool extends Block {
        /** (As it was built before: which of its nine blocks.) */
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
