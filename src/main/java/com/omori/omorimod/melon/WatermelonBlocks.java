package com.omori.omorimod.melon;

import com.omori.omorimod.OmoriMod;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * OMORI's WATERMELONS (WatermelonBlock): the green one (SNACKS, TOYS) and the blue one (CHARMS), each in OMORI's four
 * stages (WatermelonLoot.Stage): watermelon, watermelon_2..4; charm_watermelon, charm_watermelon_2..4. All of a kind
 * look alike, as OMORI's do.
 */
public final class WatermelonBlocks {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(OmoriMod.MOD_ID);

    private static BlockBehaviour.Properties melon(MapColor color) {
        // (Smashed in a moment; nothing drops but what it holds; not pushed about.)
        return BlockBehaviour.Properties.of().mapColor(color).strength(0.3F).sound(SoundType.WOOD).noOcclusion()
                .noLootTable().pushReaction(PushReaction.BLOCK);
    }

    /** The green ones, stages 1 to 4; the blue ones, stages 1 to 4. */
    public static final List<DeferredBlock<WatermelonBlock>> WATERMELONS = stages("watermelon", WatermelonBlock.Kind.ITEMS, MapColor.COLOR_LIGHT_GREEN);
    public static final List<DeferredBlock<WatermelonBlock>> CHARM_WATERMELONS = stages("charm_watermelon", WatermelonBlock.Kind.CHARMS,
            MapColor.COLOR_LIGHT_BLUE);

    /** The first stage's (the VAST FOREST's). */
    public static final DeferredBlock<WatermelonBlock> WATERMELON = WATERMELONS.get(0);
    public static final DeferredBlock<WatermelonBlock> CHARM_WATERMELON = CHARM_WATERMELONS.get(0);

    /** Its id at that stage: the first stage's plain, the others numbered. */
    public static String id(String kind, WatermelonLoot.Stage stage) {
        return stage == WatermelonLoot.Stage.ONE ? kind : kind + "_" + (stage.ordinal() + 1);
    }

    private static List<DeferredBlock<WatermelonBlock>> stages(String kind, WatermelonBlock.Kind loot, MapColor color) {
        List<DeferredBlock<WatermelonBlock>> list = new ArrayList<>();
        for (WatermelonLoot.Stage stage : WatermelonLoot.Stage.values()) {
            list.add(BLOCKS.register(id(kind, stage), () -> new WatermelonBlock(melon(color), loot, stage)));
        }
        return Collections.unmodifiableList(list);
    }

    private WatermelonBlocks() {
    }
}
