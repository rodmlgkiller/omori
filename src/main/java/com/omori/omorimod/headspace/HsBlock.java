package com.omori.omorimod.headspace;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Vast Forest's invisible blocks (the maps' art is drawn by HeadspaceAnchor's renderer): its floor, the forest
 * and things nobody walks through, and the ones used: the mirror (looked at), the signpost (read), a picnic's food
 * (eaten), a bench (sat on), the RECYCLING MACHINE (its list), what says something in BLACK SPACE's sequences (talked
 * to), KITE KID's kite and the EMOTION CHART (taken, by each OMORI for itself: Kite, EmotionChart), the FOGGY BRIDGE's pier's walkways that come and go
 * (walked on where they are there for each: FoggyPier).
 */
public class HsBlock extends Block {

    public enum Kind {
        PLAIN, MIRROR, SIGN, PICNIC, BENCH, MAILBOX, STAGE, TALK, TALK_WALL, RECYCLE, KITE, CHART, PIER,
        /**
         * The playground's frames (PlaygroundFrames) and the station by it (StopParts): shaped as built there
         * (Headspace.frameShape); the slide gone up and down, the station's bench sat on.
         */
        FRAME,
        /** What is solid in a map built as a model (HsBuilt): shaped as built there (Headspace.builtShape); looked through. */
        BUILT
    }

    private final Kind kind;
    /** A signpost's post: looked at and read, walked round. */
    private static final VoxelShape POST = Block.box(6, 0, 6, 10, 16, 10);
    /** A picnic's sparkles: pointed at (used), walked through. */
    private static final VoxelShape FOOD = Block.box(3, 0, 3, 13, 16, 13);
    /** A bench's seat (0.55 blocks up). */
    private static final VoxelShape SEAT = Block.box(0, 0, 0, 16, 9, 16);
    /** A stage's planks (half a block up, as drawn). */
    private static final VoxelShape PLANKS = Block.box(0, 0, 0, 16, 8, 16);

    public HsBlock(Properties properties, boolean mirror) {
        this(properties, mirror ? Kind.MIRROR : Kind.PLAIN);
    }

    public HsBlock(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (kind) {
            // (A trunk of a map walked into as it is drawn, aimed at if it has something to say: Headspace.thingEvent.)
            case PLAIN -> this == HeadspaceBlocks.TRUNK.get() && Headspace.thingEvent(pos) != null ? getCollisionShape(state, level, pos, context) : Shapes.empty();
            case PIER -> Shapes.empty();
            // (A model's blocks are looked through, but a built door's, aimed at to be used: the OLD SHOE's.)
            case BUILT -> Headspace.doorAt(pos) || HiddenCharms.bookshelf(level, pos) ? Headspace.builtShape(pos, BasilStage.of(level)) : Shapes.empty();
            // (One of TWOSIDE's mirrors, broken: not there any more.)
            case TALK_WALL -> com.omori.omorimod.twoside.MirrorFight.gone(context, pos) ? Shapes.empty() : Shapes.block();
            case MIRROR, MAILBOX, RECYCLE -> Shapes.block();
            case SIGN -> java.util.Objects.requireNonNullElse(Headspace.signShape(pos, false), POST);
            case PICNIC -> FOOD;
            case TALK -> java.util.Objects.requireNonNullElse(Headspace.talkShape(pos), FOOD);
            case BENCH -> SEAT;
            case STAGE -> PLANKS;
            case KITE -> Kite.shape(context);
            case CHART -> EmotionChart.shape(context);
            case FRAME -> Headspace.frameShape(pos);
        };
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (kind) {
            case SIGN -> java.util.Objects.requireNonNullElse(Headspace.signShape(pos, true), POST);
            case PICNIC, TALK, KITE, CHART -> Shapes.empty();
            case BENCH -> SEAT;
            case STAGE -> PLANKS;
            case PIER -> FoggyPier.wall(context, pos);
            case TALK_WALL -> com.omori.omorimod.twoside.MirrorFight.gone(context, pos) ? Shapes.empty() : Shapes.block();
            case FRAME -> Headspace.frameShape(pos);
            case BUILT -> Headspace.builtShape(pos, BasilStage.of(level));
            default -> Shapes.block();
        };
    }

    /**
     * A pier's walkway that comes and goes may be on a path (only where it is there does anyone walk on: it is a dead end;
     * where it isn't, its wall for whoever walks into it stops them).
     */
    @Override
    protected boolean isPathfindable(BlockState state, net.minecraft.world.level.pathfinder.PathComputationType type) {
        return kind == Kind.PIER || super.isPathfindable(state, type);
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    /**
     * A signpost's shape is where its picture is drawn (Headspace.signShape: by its block); KITE KID's kite's, there only
     * for an OMORI that hasn't taken it (Kite.shape); a pier's walkway's, a wall for whoever it isn't there for
     * (FoggyPier.wall); a playground frame's and a built map's solid's, as built where it is: never cached as one.
     */
    @Override
    public boolean hasDynamicShape() {
        return kind == Kind.SIGN || kind == Kind.KITE || kind == Kind.CHART || kind == Kind.PIER || kind == Kind.FRAME || kind == Kind.BUILT || kind == Kind.TALK || kind == Kind.TALK_WALL || super.hasDynamicShape();
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if ((kind == Kind.FRAME || this == HeadspaceBlocks.TRUNK.get()) && Headspace.thingEvent(pos) != null) {
            // What stands in a map walked into as it is drawn, and says something: used wherever it is drawn.
            if (player instanceof ServerPlayer serverPlayer) {
                com.omori.omorimod.blackspace.BlackSpace.talk(serverPlayer, pos);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (kind == Kind.PLAIN) {
            return InteractionResult.PASS;
        }
        if (kind == Kind.BUILT) {
            // A built map's door, in its model's blocks (the OLD SHOE's: headspace/97.json "doors"): used, its way is gone
            // through, as the church's doors are. BASIL's bookshelf: its BOOK taken (HiddenCharms). Any other block of a
            // model: nothing.
            if (HiddenCharms.bookshelf(level, pos)) {
                if (player instanceof ServerPlayer serverPlayer) {
                    HiddenCharms.useBookshelf(serverPlayer);
                }
                return InteractionResult.sidedSuccess(level.isClientSide());
            }
            if (!Headspace.doorAt(pos)) {
                return InteractionResult.PASS;
            }
            if (player instanceof ServerPlayer serverPlayer) {
                Headspace.useDoor(serverPlayer, pos);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (player instanceof ServerPlayer serverPlayer) {
            switch (kind) {
                case MIRROR -> Headspace.useMirror(serverPlayer);
                case SIGN -> Headspace.readSign(serverPlayer);
                case PICNIC -> Headspace.eatPicnic(serverPlayer, pos);
                case BENCH -> Headspace.sit(serverPlayer, pos);
                case MAILBOX -> MailboxShop.open(serverPlayer);
                case RECYCLE -> com.omori.omorimod.recycle.RecycleMachine.open(serverPlayer);
                case TALK, TALK_WALL -> com.omori.omorimod.blackspace.BlackSpace.talk(serverPlayer, pos);
                case KITE -> Kite.take(serverPlayer);
                case CHART -> EmotionChart.take(serverPlayer);
                case FRAME -> {
                    net.minecraft.world.phys.Vec3 seat = Headspace.stopSeat(hit.getLocation());
                    if (seat != null) {
                        Headspace.sit(serverPlayer, seat);
                    } else if (!SlideRide.use(serverPlayer, pos)) {
                        return InteractionResult.PASS;
                    }
                }
                default -> {
                }
            }
        } else if (kind == Kind.FRAME && !SlideRide.slideAt(pos) && Headspace.stopSeat(hit.getLocation()) == null) {
            // (Only the slide and the station's bench are used: the rest lets a held item be used as ever.)
            return InteractionResult.PASS;
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
