package com.omori.omorimod.whitespace;

import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Only there so a renderer can draw the block's OMORI sprite (see WhiteSpaceObjectBlock); the WHITE DOOR's also
 * keeps whether it last opened or closed (block events {@link #OPEN} / {@link #CLOSE}), and when; others when they
 * started their drawings ({@link #ANIMATE}).
 */
public class WhiteSpaceObjectBlockEntity extends BlockEntity {

    /** The WHITE DOOR opening and closing; a thing playing its drawings (NEIGHBOR'S ROOM's toaster). */
    public static final int OPEN = 1, CLOSE = 2, ANIMATE = 3;

    /** The last of {@link #OPEN} / {@link #CLOSE} / {@link #ANIMATE} (0: none), and when (client millis). */
    private int doorEvent;
    private long doorEventAt;

    public WhiteSpaceObjectBlockEntity(BlockPos pos, BlockState state) {
        super(WhiteSpaceBlocks.OBJECT_ENTITY.get(), pos, state);
    }

    public WhiteSpaceObject object() {
        return getBlockState().getBlock() instanceof WhiteSpaceObjectBlock block ? block.object() : WhiteSpaceObject.LAPTOP;
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        if (id < OPEN || id > ANIMATE) {
            return super.triggerEvent(id, param);
        }
        doorEvent = id;
        doorEventAt = Util.getMillis();
        return true;
    }

    public int doorEvent() {
        return doorEvent;
    }

    public long doorEventAt() {
        return doorEventAt;
    }
}
