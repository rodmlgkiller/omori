package com.omori.omorimod.abyss;

import com.omori.omorimod.OmoriMod;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LadderBlock;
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
 * THE ABYSS's blocks (AbyssBuilder lays them; tools/abyss/AbyssTextures draws them): its floor (light, tinted by how deep
 * its floor is, giving that floor's light: the deeper the darker), its islands' rock, its pink ladders, ABBI'S LAIR's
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
    public static final DeferredBlock<Block> LADDER = BLOCKS.register("abyss_ladder", () -> new Ladder(dark(MapColor.COLOR_PINK, SoundType.LADDER)
            .noOcclusion().lightLevel(s -> 7)));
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

    /** OMORI's pink ladder: climbed as any. */
    public static class Ladder extends LadderBlock {
        public Ladder(BlockBehaviour.Properties properties) {
            super(properties);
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
