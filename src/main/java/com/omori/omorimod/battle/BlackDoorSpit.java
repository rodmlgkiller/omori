package com.omori.omorimod.battle;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.hangman.ModEntities;
import com.omori.omorimod.tvgirl.PassiveCleanup;
import com.omori.omorimod.whitespace.ReturnPoint;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * BLACK SPACE's black door spitting out what a defeated OMORI loses, where it was taken from: standing there
 * (SOMETHING's chase, stalker/SomethingChase), or lying over it and letting it all fall (the fears, fear/FearExit; the
 * user, 2026-12-26). Nothing spat out ever goes to a PASSIVE CLEANUP: it is a defeated OMORI's.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class BlackDoorSpit {

    /** A lying door over a spot: this high over it at most, at least; a player's height under it. */
    private static final double OVER_MOST = 4.8, OVER_LEAST = 2.0;
    private static final TicketType<Integer> TICKET = TicketType.create("omori_black_door", Integer::compareTo, 200);

    private static final class Spit {
        ResourceKey<Level> level;
        Vec3 at, mouth;
        float yaw;
        boolean over;
        long from;
        final Deque<ItemStack> items = new ArrayDeque<>();
        int exp;
    }

    private static final List<Spit> SPITS = new ArrayList<>();

    private BlackDoorSpit() {
    }

    /**
     * How high over {@code feet} a lying door goes: as high as there is room for a player under it, no more than
     * OVER_MOST, never less than OVER_LEAST.
     */
    public static double over(ServerLevel level, Vec3 feet) {
        double high = OVER_LEAST;
        for (double h = OVER_LEAST + 0.2; h <= OVER_MOST + 1e-6; h += 0.2) {
            if (!level.noCollision(new AABB(feet.x - 0.4, feet.y + 0.05, feet.z - 0.4, feet.x + 0.4, feet.y + h, feet.z + 0.4))) {
                break;
            }
            high = h;
        }
        return high;
    }

    /** A black door lying {@code high} over {@code feet}, its doorway down, or null. */
    @Nullable
    public static WhiteDoorEntity lyingOver(ServerLevel level, Vec3 feet, double high, float yaw) {
        WhiteDoorEntity door = ModEntities.WHITE_DOOR.get().create(level);
        if (door == null) {
            return null;
        }
        door.setBlack(true);
        door.setLying(true);
        door.setOverhead(true);
        door.moveTo(feet.x, feet.y + high, feet.z, yaw, 0);
        door.setYHeadRot(yaw);
        level.addFreshEntity(door);
        return door;
    }

    /** A black door standing at {@code at}, or null. */
    @Nullable
    public static WhiteDoorEntity standing(ServerLevel level, Vec3 at, float yaw) {
        WhiteDoorEntity door = ModEntities.WHITE_DOOR.get().create(level);
        if (door == null) {
            return null;
        }
        door.moveTo(at.x, at.y, at.z, yaw, 0);
        door.setYHeadRot(yaw);
        door.setBlack(true);
        level.addFreshEntity(door);
        return door;
    }

    /**
     * A black door where OMORI was ({@code back}), to spit {@code losses} out; {@code over}: lying over the spot, they fall
     * out of it, and it is the door already there ({@code door}: OMORI just fallen out of it), if there is one.
     */
    public static void spit(MinecraftServer server, ReturnPoint back, OmoriDefeat.Losses losses, boolean over) {
        ServerLevel level = server.getLevel(back.dimension());
        if (level == null || losses.nothing()) {
            return;
        }
        BlockPos block = BlockPos.containing(back.x(), back.y(), back.z());
        level.getChunkSource().addRegionTicket(TICKET, new ChunkPos(block), 2, block.hashCode());
        level.getChunk(block);
        Spit spit = new Spit();
        spit.level = back.dimension();
        spit.at = new Vec3(back.x(), back.y(), back.z());
        spit.yaw = back.yRot();
        spit.over = over;
        spit.items.addAll(losses.items());
        spit.exp = losses.exp();
        long now = level.getGameTime();
        WhiteDoorEntity door;
        if (over) {
            double high = over(level, spit.at);
            door = lyingOver(level, spit.at, high, spit.yaw);
            spit.mouth = spit.at.add(0, high - 0.35, 0);
        } else {
            door = standing(level, spit.at, spit.yaw);
            spit.mouth = spit.at.add(Vec3.directionFromRotation(0, spit.yaw).scale(0.35)).add(0, 0.9, 0);
        }
        long appear = now + 16, open = appear + (door != null ? door.appearTicks() : 0) + 4;
        if (door != null) {
            // (Open as long as it takes to spit it all out, a stack or two at a time.)
            door.schedule(appear, open, open + WhiteDoorEntity.OPEN_TICKS + spit.items.size() + 34);
        }
        spit.from = open + WhiteDoorEntity.OPEN_TICKS;
        SPITS.add(spit);
    }

    /** A bit more of it out of the door; {@code all}: everything now. Whether there is nothing left. */
    private static boolean spit(MinecraftServer server, Spit spit, boolean all) {
        ServerLevel level = server.getLevel(spit.level);
        if (level == null) {
            return true;
        }
        long now = level.getGameTime();
        if (!all && (now < spit.from || (now & 1) != 0)) {
            return false;
        }
        Vec3 way = Vec3.directionFromRotation(0, spit.yaw);
        Vec3 mouth = spit.mouth;
        RandomSource random = level.random;
        do {
            ItemStack stack = spit.items.poll();
            if (stack != null) {
                // (Out of a standing door ahead of it; out of one lying overhead, down and a little about.)
                Vec3 motion = spit.over
                        ? new Vec3((random.nextDouble() - 0.5) * 0.2, -0.05 - random.nextDouble() * 0.1, (random.nextDouble() - 0.5) * 0.2)
                        : way.scale(all ? 0.05 : 0.18 + random.nextDouble() * 0.14)
                                .add((random.nextDouble() - 0.5) * 0.16, 0.18 + random.nextDouble() * 0.14, (random.nextDouble() - 0.5) * 0.16);
                ItemEntity item = new ItemEntity(level, mouth.x, mouth.y, mouth.z, stack, motion.x, motion.y, motion.z);
                item.setDefaultPickUpDelay();
                // (What a defeated OMORI drops no PASSIVE CLEANUP takes, the user's: nor this.)
                PassiveCleanup.keep(item);
                level.addFreshEntity(item);
                level.playSound(null, mouth.x, mouth.y, mouth.z, SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.5F, 0.5F + random.nextFloat() * 0.3F);
            }
            if (spit.exp > 0) {
                int some = all || spit.items.isEmpty() ? spit.exp : Math.max(1, spit.exp / (spit.items.size() + 4));
                ExperienceOrb.award(level, spit.over ? mouth.add(0, -0.2, 0) : mouth.add(way.scale(0.5)), some);
                spit.exp -= some;
            }
        } while (all && (!spit.items.isEmpty() || spit.exp > 0));
        return spit.items.isEmpty() && spit.exp <= 0;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        for (Iterator<Spit> it = SPITS.iterator(); it.hasNext(); ) {
            if (spit(event.getServer(), it.next(), false)) {
                it.remove();
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (Spit spit : SPITS) {
            spit(event.getServer(), spit, true);
        }
        SPITS.clear();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        SPITS.clear();
    }
}
