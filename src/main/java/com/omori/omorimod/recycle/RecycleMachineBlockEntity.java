package com.omori.omorimod.recycle;

import com.omori.omorimod.headspace.HeadspaceBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * The RECYCLING MACHINE's block (RecycleMachine.pos): its model drawn from here (client/RecycleMachineRenderer). Its
 * clients know when it started recycling (its timeline: the frames playing, its jiggling, the music hushed); the rest
 * here is theirs alone: what is flying into it, and its swallowing (squeezed, its combo's sound going higher).
 */
public class RecycleMachineBlockEntity extends BlockEntity {

    /** Something flying into its chute: from where, since when (the client's game time). */
    public record Flight(ItemStack item, Vec3 from, long start) {
    }

    /** Set by the client (RecycleClient): its tick there (things landing). */
    public static BiConsumer<Level, RecycleMachineBlockEntity> clientTicker = (level, machine) -> {
    };

    private long recycling = -1;
    /** When it glitched into being (the game's time: ForestStory), -1 if it was always there. */
    private long appeared = -1;
    /** The client's: what is on its way in; when it last swallowed something (game time), how many so far in a row. */
    public final List<Flight> flights = new ArrayList<>();
    public long swallowed = -1000;
    public int combo;

    public RecycleMachineBlockEntity(BlockPos pos, BlockState state) {
        super(HeadspaceBlocks.RECYCLE_MACHINE_ENTITY.get(), pos, state);
    }

    /** When it started (or starts) recycling, the game's time; -1 if it isn't. */
    public long recycling() {
        return recycling;
    }

    void setRecycling(long at) {
        recycling = at;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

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
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel server) {
            recycling = RecycleMachine.recycling(server);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong("Recycling", recycling);
        tag.putLong("Appeared", appeared);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        recycling = tag.contains("Recycling") ? tag.getLong("Recycling") : -1;
        appeared = tag.contains("Appeared") ? tag.getLong("Appeared") : -1;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putLong("Recycling", recycling);
        tag.putLong("Appeared", appeared);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
