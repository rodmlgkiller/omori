package com.omori.omorimod.neighbors;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.whitespace.WhiteSpaceObject;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * NEIGHBOR'S ROOM's blocks (its things are WhiteSpaceObject blocks): only the room has them, no items. Like WHITE
 * SPACE, nobody breaks them there (WhiteSpaceRules); they can't be broken anywhere else either.
 */
public final class NeighborsBlocks {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(OmoriMod.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, OmoriMod.MOD_ID);

    private static BlockBehaviour.Properties room(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(-1, 3_600_000).noLootTable().sound(SoundType.WOOD)
                .pushReaction(PushReaction.BLOCK);
    }

    /** The pink floor (a few tiles with OMORI's little marks on them, at random). */
    public static final DeferredBlock<Block> FLOOR = BLOCKS.registerBlock("nr_floor", Block::new, room(MapColor.COLOR_PINK));
    /** The dotted purple wall. */
    public static final DeferredBlock<Block> WALL = BLOCKS.registerBlock("nr_wall", Block::new, room(MapColor.COLOR_PURPLE));
    public static final DeferredBlock<DrawerBlock> DRAWER = BLOCKS.registerBlock("nr_drawer", DrawerBlock::new,
            room(MapColor.COLOR_ORANGE));
    public static final DeferredBlock<CubbyBlock> CUBBY = BLOCKS.registerBlock("nr_cubby", CubbyBlock::new,
            room(MapColor.COLOR_ORANGE));
    public static final DeferredBlock<StepBlock> STEP = BLOCKS.registerBlock("nr_step", StepBlock::new,
            room(MapColor.COLOR_LIGHT_BLUE).noOcclusion());
    /** Around the room's edges: it floats in space. */
    public static final DeferredBlock<RoomPartBlock> BARRIER = BLOCKS.register("nr_barrier", () -> new RoomPartBlock(
            room(MapColor.NONE).noOcclusion().isViewBlocking((state, level, pos) -> false), null, Shapes.block(), false));
    /** The door at the top of the stairs, but for its own block. */
    public static final DeferredBlock<RoomPartBlock> DOOR_PART = BLOCKS.register("nr_door_part", () -> new RoomPartBlock(
            room(MapColor.SNOW).noOcclusion().isViewBlocking((state, level, pos) -> false), WhiteSpaceObject.NR_TOP_DOOR,
            Shapes.block(), true));
    /** The table's top, but for its corner (the table's own block). */
    public static final DeferredBlock<RoomPartBlock> TABLE_PART = BLOCKS.register("nr_table_part", () -> new RoomPartBlock(
            room(MapColor.SNOW).noOcclusion().isViewBlocking((state, level, pos) -> false), null,
            Block.box(0, 13, 0, 16, 16, 16), true));

    /** The top half of the way back to WHITE SPACE (its door's block is the thing NR_EXIT_DOOR): as thin as the door. */
    public static final DeferredBlock<RoomPartBlock> EXIT_PART = BLOCKS.register("nr_exit_part", () -> new RoomPartBlock(
            room(MapColor.SNOW).noOcclusion().isViewBlocking((state, level, pos) -> false), WhiteSpaceObject.NR_EXIT_DOOR,
            Block.box(2.8, 0, 7, 13.2, 16, 9), true));
    /** The CAT HOLE, a window in the floor (it hides the floor's sides around it, so only the space shows). */
    public static final DeferredBlock<WindowBlock> WINDOW = BLOCKS.registerBlock("nr_window", WindowBlock::new,
            room(MapColor.COLOR_PINK).isViewBlocking((state, level, pos) -> false));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DrawerBlockEntity>> DRAWER_ENTITY =
            BLOCK_ENTITIES.register("nr_drawer", () -> BlockEntityType.Builder.of(DrawerBlockEntity::new, DRAWER.get()).build(null));

    private NeighborsBlocks() {
    }
}
