package com.omori.omorimod.headspace;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The way out of the playground (ForestStory): drawn from here (client/ForestPortalRenderer, a dirt block's tesseract
 * turning); its clients know when it came (glitching into being), -1 if it was always there.
 */
public class ForestPortalBlockEntity extends BlockEntity {

    private long appeared = -1;

    public ForestPortalBlockEntity(BlockPos pos, BlockState state) {
        super(HeadspaceBlocks.PORTAL_ENTITY.get(), pos, state);
    }

    /** When it came (the game's time), or -1. */
    public long appeared() {
        return appeared;
    }

    void setAppeared(long at) {
        appeared = at;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong("Appeared", appeared);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        appeared = tag.contains("Appeared") ? tag.getLong("Appeared") : -1;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putLong("Appeared", appeared);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
