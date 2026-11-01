package com.omori.omorimod.tvgirl;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The world entrances of TV GIRL'S REMOTE EXECUTOR (its menu of hacks: WORLD ENTRANCE MANIPULATOR): flags a player sets
 * down (at most ExecutorData.MAX_FLAGS), standing on the ground somewhere it can see, anywhere but OMORI's own places
 * (client/EntranceBuildMode shows where, and why not); renamed or taken away from its menu. Nobody breaks them
 * (EntranceFlagBlock). The playground's way out offers them (headspace/ForestStory.leave): {@link #teleport}.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class EntranceFlags {

    /** How far off a flag can be set down (blocks from the eyes). */
    public static final double REACH = 160;

    private EntranceFlags() {
    }

    /** Whether that is one of OMORI's own places (its dimensions), where no flag goes. */
    public static boolean omoriPlace(Level level) {
        return level.dimension().location().getNamespace().equals(OmoriMod.MOD_ID);
    }

    /**
     * Why a flag can't stand at {@code pos} (its own block) for that player (a key of message.omori.flag.*), or null: it
     * can. Both sides (the client's building shows it).
     */
    @Nullable
    public static String problem(Level level, Player player, BlockPos pos) {
        if (omoriPlace(level)) {
            return "place";
        }
        if (RemoteExecutor.data(player).flags().size() >= ExecutorData.MAX_FLAGS) {
            return "full";
        }
        Vec3 eye = player.getEyePosition(), foot = Vec3.atBottomCenterOf(pos);
        if (!level.isLoaded(pos) || eye.distanceToSqr(foot) > REACH * REACH) {
            return "far";
        }
        BlockState there = level.getBlockState(pos);
        if (!there.canBeReplaced() || !there.getFluidState().isEmpty()) {
            return "occupied";
        }
        BlockPos below = pos.below();
        if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
            return "ground";
        }
        // Seen: nothing in between from the eyes to where it would stand.
        BlockHitResult hit = level.clip(new ClipContext(eye, foot.add(0, 0.05, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.MISS && !hit.getBlockPos().equals(pos) && !hit.getBlockPos().equals(below)) {
            return "hidden";
        }
        return null;
    }

    /** A flag set down standing at {@code pos} (WORLD ENTRANCE MANIPULATOR), named "FLAG n". */
    public static void place(ServerPlayer player, BlockPos pos) {
        ExecutorData data = RemoteExecutor.data(player);
        if (!JuiceUtil.isOmori(player) || !RemoteExecutor.has(player) || !data.talked()) {
            return;
        }
        ServerLevel level = player.serverLevel();
        String problem = problem(level, player, pos);
        if (problem != null) {
            ModSounds.playAt(player, ModSounds.MENU_BUZZER);
            OmoriMessages.show(player, Component.translatable("message." + OmoriMod.MOD_ID + ".flag." + problem));
            return;
        }
        String name = data.nextName();
        level.setBlock(pos, TvGirlBlocks.ENTRANCE_FLAG.get().defaultBlockState(), 3);
        if (level.getBlockEntity(pos) instanceof EntranceFlagBlockEntity flag) {
            flag.set(player.getUUID(), name);
        }
        RemoteExecutor.set(player, data.plus(new EntranceFlag(name, level.dimension(), pos)));
        Vec3 at = Vec3.atCenterOf(pos);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 1, 0.8F);
        level.playSound(null, at.x, at.y, at.z, ModSounds.HEADSPACE_TV_BLIP.get(), SoundSource.BLOCKS, 0.6F, 1.2F);
        level.sendParticles(ParticleTypes.ENCHANT, at.x, at.y, at.z, 24, 0.3, 0.5, 0.3, 0.6);
        OmoriMessages.show(player, Component.translatable("message." + OmoriMod.MOD_ID + ".flag.placed", name));
    }

    /** Flag {@code index} renamed (its menu of hacks). */
    public static void rename(ServerPlayer player, int index, String name) {
        ExecutorData data = RemoteExecutor.data(player);
        String clean = EntranceFlag.clean(name);
        if (index < 0 || index >= data.flags().size() || clean.isEmpty()) {
            return;
        }
        List<EntranceFlag> flags = new ArrayList<>(data.flags());
        EntranceFlag flag = flags.get(index).withName(clean);
        flags.set(index, flag);
        RemoteExecutor.set(player, data.withFlags(flags));
        if (ownFlagAt(player, flag) instanceof EntranceFlagBlockEntity block) {
            block.set(player.getUUID(), clean);
        }
    }

    /** Flag {@code index} taken away (its menu of hacks): gone from where it stood too. */
    public static void delete(ServerPlayer player, int index) {
        ExecutorData data = RemoteExecutor.data(player);
        if (index < 0 || index >= data.flags().size()) {
            return;
        }
        List<EntranceFlag> flags = new ArrayList<>(data.flags());
        EntranceFlag flag = flags.remove(index);
        RemoteExecutor.set(player, data.withFlags(flags));
        if (ownFlagAt(player, flag) instanceof EntranceFlagBlockEntity block && block.getLevel() instanceof ServerLevel level) {
            level.setBlock(flag.pos(), Blocks.AIR.defaultBlockState(), 3);
            Vec3 at = Vec3.atCenterOf(flag.pos());
            level.sendParticles(ParticleTypes.POOF, at.x, at.y, at.z, 10, 0.2, 0.4, 0.2, 0.02);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 1, 0.8F);
        }
        ModSounds.playAt(player, ModSounds.MENU_SELECT);
    }

    /** That flag's block where it stands (its chunk loaded for it), if it is there and the player's (or nobody's). */
    @Nullable
    private static EntranceFlagBlockEntity ownFlagAt(ServerPlayer player, EntranceFlag flag) {
        ServerLevel level = player.server.getLevel(flag.dimension());
        if (level == null) {
            return null;
        }
        level.getChunkAt(flag.pos());
        if (level.getBlockEntity(flag.pos()) instanceof EntranceFlagBlockEntity block
                && (block.owner() == null || block.owner().equals(player.getUUID()))) {
            return block;
        }
        return null;
    }

    /** Into the world at that flag (standing where it stands); false: its place is gone. */
    public static boolean teleport(ServerPlayer player, EntranceFlag flag) {
        ServerLevel level = player.server.getLevel(flag.dimension());
        if (level == null) {
            return false;
        }
        level.getChunkAt(flag.pos());
        BlockPos pos = flag.pos();
        player.teleportTo(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player.getYRot(), 0);
        return true;
    }

    /** Nobody breaks them, creative players neither. */
    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getState().is(TvGirlBlocks.ENTRANCE_FLAG.get())) {
            event.setCanceled(true);
        }
    }
}
