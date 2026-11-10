package com.omori.omorimod.abyss;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.deepwell.DeepWellBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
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
 * <li>its floor (the colour of OMORI's ground there under the picture of it, giving light), and the same with a
 * whirlpool on it (stepped on: away to its other one);</li>
 * <li>what fills a ladder's hole down (unseen, nothing in the way, gone down slowly as down a ladder: whoever is in it
 * goes down a floor, TheAbyss.climb);</li>
 * <li>its caves' rock (OMORI's dark purple spikes, the picture going on from block to block: one of its four quarters
 * on each face, by where the block is);</li>
 * <li>a ladder up (unseen, in its niche in the wall: walked into, up a floor);</li>
 * <li>black (ABBI'S LAIR's floor, the niches', shafts' and holes' dark), and ABBI'S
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
    /** What fills a ladder's hole down (AbyssBuilder): unseen, nothing in the way, gone down slowly as down a ladder. */
    public static final DeferredBlock<Block> LADDER_HOLE = BLOCKS.register("abyss_ladder_hole", () -> new LadderHole(dark(MapColor.COLOR_BLACK, SoundType.LADDER)
            .noOcclusion().noCollission()));
    /**
     * The floor round a ladder's hole down, at the floor's own height: of each of its tile's four blocks, the quarter of a
     * block along its two outer sides (floor, giving light), the rest of it open: the hole itself, in the middle.
     */
    public static final DeferredBlock<Block> HOLE_RIM = BLOCKS.register("abyss_hole_rim", () -> new HoleRim(dark(MapColor.COLOR_BLUE, SoundType.STONE)
            .noOcclusion().lightLevel(s -> 15).isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false)
            .isRedstoneConductor((s, l, p) -> false)));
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

    /**
     * What fills a ladder's hole down: whoever is in it goes down a floor (TheAbyss, each tick). Nothing of it is seen, in
     * the way or pointed at; one goes down through it slowly, as down a ladder. (LIGHT: as it was built before, floor.)
     */
    public static class LadderHole extends Lit {
        public LadderHole(BlockBehaviour.Properties properties) {
            super(properties);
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

        @Override
        public boolean isLadder(BlockState state, net.minecraft.world.level.LevelReader level, BlockPos pos, net.minecraft.world.entity.LivingEntity entity) {
            return true;
        }
    }

    /**
     * The floor round a ladder's hole down: which corner of the hole's tile it is (CORNER: 1 its east half, 2 its south
     * half), its rim along the two sides of it that are the tile's (four pixels wide), the rest open. Stood on or fallen
     * through, OMORI goes down a floor (TheAbyss, each tick); nothing of it is pointed at.
     */
    public static class HoleRim extends Block {
        public static final IntegerProperty CORNER = IntegerProperty.create("corner", 0, 3);
        /** How wide the rim is (pixels of a block). */
        public static final int WIDE = 4;
        private static final VoxelShape[] SHAPES = new VoxelShape[4];

        static {
            for (int corner = 0; corner < 4; corner++) {
                boolean east = (corner & 1) != 0, south = (corner & 2) != 0;
                SHAPES[corner] = Shapes.or(
                        south ? Block.box(0, 0, 16 - WIDE, 16, 16, 16) : Block.box(0, 0, 0, 16, 16, WIDE),
                        east ? Block.box(16 - WIDE, 0, 0, 16, 16, 16) : Block.box(0, 0, 0, WIDE, 16, 16));
            }
        }

        public HoleRim(BlockBehaviour.Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(CORNER, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(CORNER);
        }

        /** As it is at that place: the corner of its tile that block is. */
        public static BlockState at(int x, int z) {
            return HOLE_RIM.get().defaultBlockState().setValue(CORNER, Math.floorMod(x, AbyssLayout.SCALE) + Math.floorMod(z, AbyssLayout.SCALE) * 2);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Shapes.empty();
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPES[state.getValue(CORNER)];
        }

        @Override
        protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
            return true;
        }

        @Override
        public boolean isLadder(BlockState state, net.minecraft.world.level.LevelReader level, BlockPos pos, net.minecraft.world.entity.LivingEntity entity) {
            return true;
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
