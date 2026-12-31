package com.omori.omorimod.headspace;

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

/** The Vast Forest's blocks (all invisible, no items; nobody breaks them, see WhiteSpaceRules). */
public final class HeadspaceBlocks {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(OmoriMod.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, OmoriMod.MOD_ID);

    private static BlockBehaviour.Properties forest() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(-1, 3_600_000).noLootTable()
                .sound(SoundType.GRASS).pushReaction(PushReaction.BLOCK).noOcclusion().isViewBlocking((state, level, pos) -> false);
    }

    public static final DeferredBlock<HsBlock> FLOOR = BLOCKS.register("hs_floor", () -> new HsBlock(forest(), false));
    public static final DeferredBlock<HsAnchorBlock> ANCHOR = BLOCKS.register("hs_anchor", () -> new HsAnchorBlock(forest()));
    public static final DeferredBlock<HsBlock> WALL = BLOCKS.register("hs_wall", () -> new HsBlock(forest(), false));
    public static final DeferredBlock<HsEdgeBlock> EDGE = BLOCKS.register("hs_edge", () -> new HsEdgeBlock(forest()));
    public static final DeferredBlock<HsBlock> MIRROR = BLOCKS.register("hs_mirror", () -> new HsBlock(forest(), true));
    public static final DeferredBlock<HsBlock> SIGN = BLOCKS.register("hs_sign", () -> new HsBlock(forest(), HsBlock.Kind.SIGN));
    public static final DeferredBlock<HsBlock> WEB = BLOCKS.register("hs_web", () -> new HsBlock(forest(), false));
    public static final DeferredBlock<HsBlock> PICNIC = BLOCKS.register("hs_picnic", () -> new HsBlock(forest(), HsBlock.Kind.PICNIC));
    public static final DeferredBlock<HsBlock> BENCH = BLOCKS.register("hs_bench", () -> new HsBlock(forest(), HsBlock.Kind.BENCH));
    public static final DeferredBlock<HsBlock> MAILBOX = BLOCKS.register("hs_mailbox", () -> new HsBlock(forest(), HsBlock.Kind.MAILBOX));
    public static final DeferredBlock<HsBlock> STAGE = BLOCKS.register("hs_stage", () -> new HsBlock(forest(), HsBlock.Kind.STAGE));
    /** BLACK SPACE's sequences: something there that says something when used (its events, BlackSpace.talk). */
    public static final DeferredBlock<HsBlock> TALK = BLOCKS.register("hs_talk", () -> new HsBlock(forest(), HsBlock.Kind.TALK));
    /** The same where nobody walks (part of a wall). */
    public static final DeferredBlock<HsBlock> TALK_WALL = BLOCKS.register("hs_talk_wall", () -> new HsBlock(forest(), HsBlock.Kind.TALK_WALL));
    /** KITE KID's kite lying in PINWHEEL FOREST (headspace/Kite): there (pointed at, taken) only for an OMORI that hasn't taken it yet. */
    public static final DeferredBlock<HsBlock> KITE = BLOCKS.register("hs_kite", () -> new HsBlock(forest(), HsBlock.Kind.KITE));
    /** The EMOTION CHART lying on the way to BASIL's crops (headspace/EmotionChart): there only for an OMORI that hasn't taken it yet. */
    public static final DeferredBlock<HsBlock> EMOTION_CHART = BLOCKS.register("hs_emotion_chart", () -> new HsBlock(forest(), HsBlock.Kind.CHART));
    /** The FOGGY BRIDGE's pier's walkways that come and go (headspace/FoggyPier): a wall for whoever they aren't there for. */
    public static final DeferredBlock<HsBlock> PIER = BLOCKS.register("hs_pier", () -> new HsBlock(forest(), HsBlock.Kind.PIER));
    public static final DeferredBlock<HsStepBlock> STEP = BLOCKS.register("hs_step", () -> new HsStepBlock(forest()));
    public static final DeferredBlock<HsTrunkBlock> TRUNK = BLOCKS.register("hs_trunk", () -> new HsTrunkBlock(forest()));
    public static final DeferredBlock<HsLadderBlock> LADDER = BLOCKS.register("hs_ladder", () -> new HsLadderBlock(forest()));
    /** The playground's hanging bars, swings and slide, where they are built (PlaygroundFrames: shaped as built). */
    public static final DeferredBlock<HsBlock> FRAME = BLOCKS.register("hs_frame", () -> new HsBlock(forest(), HsBlock.Kind.FRAME));
    /** What is solid in a map built as a model (HsBuilt: the stoop before the CHURCH OF SOMETHING's doors, the walls round its ladder): shaped as built. */
    public static final DeferredBlock<HsBlock> BUILT = BLOCKS.register("hs_built", () -> new HsBlock(forest(), HsBlock.Kind.BUILT));
    /** The RECITAL STAGE's ways, each open only to whoever has got that far (stairs/HandStairs); and a step of the RED HANDS' staircase. */
    public static final DeferredBlock<com.omori.omorimod.stairs.HallGateBlock> HALL_GATE = BLOCKS.register("hs_hall_gate",
            () -> new com.omori.omorimod.stairs.HallGateBlock(forest()));
    public static final DeferredBlock<com.omori.omorimod.stairs.HandStepBlock> HAND_STEP = BLOCKS.register("hs_hand_step",
            () -> new com.omori.omorimod.stairs.HandStepBlock(forest().sound(SoundType.WOOL)));
    /** The playground's RECYCLING MACHINE (recycle/RecycleMachine): where it stands, and its block that draws it. */
    public static final DeferredBlock<HsBlock> RECYCLE_PART = BLOCKS.register("hs_recycle", () -> new HsBlock(forest(), HsBlock.Kind.RECYCLE));
    public static final DeferredBlock<com.omori.omorimod.recycle.RecycleMachineBlock> RECYCLE_MACHINE = BLOCKS.register("hs_recycle_machine",
            () -> new com.omori.omorimod.recycle.RecycleMachineBlock(forest()));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HsAnchorBlockEntity>> ANCHOR_ENTITY =
            BLOCK_ENTITIES.register("hs_anchor", () -> BlockEntityType.Builder.of(HsAnchorBlockEntity::new, ANCHOR.get()).build(null));
    /** The way out of the playground (ForestStory): its block, drawing it. */
    public static final DeferredBlock<ForestPortalBlock> PORTAL = BLOCKS.register("hs_portal", () -> new ForestPortalBlock(forest()));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ForestPortalBlockEntity>> PORTAL_ENTITY =
            BLOCK_ENTITIES.register("hs_portal", () -> BlockEntityType.Builder.of(ForestPortalBlockEntity::new, PORTAL.get()).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.omori.omorimod.recycle.RecycleMachineBlockEntity>> RECYCLE_MACHINE_ENTITY =
            BLOCK_ENTITIES.register("hs_recycle_machine", () -> BlockEntityType.Builder.of(com.omori.omorimod.recycle.RecycleMachineBlockEntity::new,
                    RECYCLE_MACHINE.get()).build(null));

    private HeadspaceBlocks() {
    }
}
