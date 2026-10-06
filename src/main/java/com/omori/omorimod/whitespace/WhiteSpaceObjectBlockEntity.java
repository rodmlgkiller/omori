package com.omori.omorimod.whitespace;

import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Only there so a renderer can draw the block's OMORI sprite (see WhiteSpaceObjectBlock); the WHITE DOOR's also
 * keeps whether it last opened or closed (block events {@link #OPEN} / {@link #CLOSE}), and when.
 */
public class WhiteSpaceObjectBlockEntity extends BlockEntity {

    public static final int OPEN = 1, CLOSE = 2;

    /** The last of {@link #OPEN} / {@link #CLOSE} (0: never opened), and when (client millis). */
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
        if (id != OPEN && id != CLOSE) {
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
