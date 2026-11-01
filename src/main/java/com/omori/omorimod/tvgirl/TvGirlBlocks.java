package com.omori.omorimod.tvgirl;

import com.omori.omorimod.OmoriMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** TV GIRL'S REMOTE EXECUTOR's blocks: a world entrance's flag (no item: set down with it only). */
public final class TvGirlBlocks {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(OmoriMod.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, OmoriMod.MOD_ID);

    public static final DeferredBlock<EntranceFlagBlock> ENTRANCE_FLAG = BLOCKS.register("entrance_flag", () -> new EntranceFlagBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(-1, 3_600_000).noLootTable().noCollission().noOcclusion()
                    .pushReaction(PushReaction.BLOCK).sound(SoundType.WOOL)));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EntranceFlagBlockEntity>> ENTRANCE_FLAG_ENTITY =
            BLOCK_ENTITIES.register("entrance_flag", () -> BlockEntityType.Builder.of(EntranceFlagBlockEntity::new, ENTRANCE_FLAG.get()).build(null));

    private TvGirlBlocks() {
    }
}
