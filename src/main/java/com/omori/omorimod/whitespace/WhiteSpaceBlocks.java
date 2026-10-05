package com.omori.omorimod.whitespace;

import com.omori.omorimod.OmoriMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.Map;

/** WHITE SPACE's blocks: its white floor and its things (see WhiteSpaceObject). Items in ModItems. */
public final class WhiteSpaceBlocks {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(OmoriMod.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, OmoriMod.MOD_ID);

    /** Pure white, drawn without any shading (see its model). */
    public static final DeferredBlock<Block> FLOOR = BLOCKS.registerSimpleBlock("white_space_floor",
            BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(1.5F, 6).sound(SoundType.STONE));

    public static final Map<WhiteSpaceObject, DeferredBlock<WhiteSpaceObjectBlock>> OBJECTS = new EnumMap<>(WhiteSpaceObject.class);

    static {
        for (WhiteSpaceObject object : WhiteSpaceObject.values()) {
            OBJECTS.put(object, BLOCKS.register(object.id(), () -> new WhiteSpaceObjectBlock(object,
                    BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(0.5F).noOcclusion()
                            .sound(SoundType.WOOD).pushReaction(PushReaction.BLOCK))));
        }
    }

    public static final DeferredBlock<WhiteDoorTopBlock> WHITE_DOOR_TOP = BLOCKS.register("white_door_top",
            () -> new WhiteDoorTopBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(0.5F).noOcclusion()
                    .noLootTable().sound(SoundType.WOOD).pushReaction(PushReaction.BLOCK)));

    /** The floor under OMORI's spot, with OMORI's floor drawings on it (no item: only WHITE SPACE has it). */
    public static final DeferredBlock<FloorDrawingBlock> FLOOR_DRAWING = BLOCKS.register("white_space_floor_drawing",
            () -> new FloorDrawingBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(1.5F, 6)
                    .sound(SoundType.STONE).noLootTable()));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WhiteSpaceObjectBlockEntity>> OBJECT_ENTITY =
            BLOCK_ENTITIES.register("white_space_object", () -> BlockEntityType.Builder.of(WhiteSpaceObjectBlockEntity::new,
                    OBJECTS.values().stream().map(DeferredBlock::get).toArray(Block[]::new)).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FloorDrawingBlockEntity>> FLOOR_DRAWING_ENTITY =
            BLOCK_ENTITIES.register("white_space_floor_drawing", () -> BlockEntityType.Builder.of(FloorDrawingBlockEntity::new,
                    FLOOR_DRAWING.get()).build(null));

    private WhiteSpaceBlocks() {
    }

    public static Block object(WhiteSpaceObject object) {
        return OBJECTS.get(object).get();
    }
}
