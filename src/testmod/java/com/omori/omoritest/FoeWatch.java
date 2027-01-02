package com.omori.omoritest;

import com.omori.omorimod.balance.Loadout;
import com.omori.omorimod.foe.FoeKind;
import com.omori.omorimod.foe.OmoriFoe;
import com.omori.omorimod.item.KnifeKind;
import com.omori.omorimod.testplayer.TestPlayers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * One of OMORI's enemies left for a while with whoever stands there without doing anything, far from everything: how often
 * it hits, and what each hit takes. Several at once, each in its own place.
 */
final class FoeWatch {

    /** A hit of its: when (ticks since it was left there), what part of the health it took. */
    record Hit(int tick, double took) {
    }

    private static final List<FoeWatch> ALL = new ArrayList<>();
    private static final Map<FoeKind, EntityType<?>> TYPES = new HashMap<>();
    private static boolean listening;

    final OmoriFoe foe;
    final Fighter on;
    final List<Hit> hits = new ArrayList<>();
    /** Every second, how far off them it was (-: after nobody; !: after somebody else). */
    final StringBuilder trail = new StringBuilder();
    int ticks;
    /** The fastest it has gone along the ground for {@link #over} ticks (blocks a second), and the nearest it has come. */
    double fastest, nearest = 1e9;
    int over = 40;
    private final ArrayDeque<Vec3> way = new ArrayDeque<>();

    private FoeWatch(OmoriFoe foe, Fighter on) {
        this.foe = foe;
        this.on = on;
    }

    private static void listen() {
        if (listening) {
            return;
        }
        listening = true;
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, LivingDamageEvent.Post.class, event -> {
            Entity by = event.getSource().getEntity();
            for (FoeWatch one : ALL) {
                if (event.getEntity() == one.on && by == one.foe) {
                    one.hits.add(new Hit(one.ticks, event.getNewDamage() / one.on.getMaxHealth()));
                }
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, ServerTickEvent.Post.class, event -> {
            for (FoeWatch one : ALL) {
                if (one.ticks++ % 20 == 0) {
                    one.trail.append(Math.round(one.foe.distanceTo(one.on))).append(one.foe.getTarget() == one.on ? " " : one.foe.getTarget() == null ? "- " : "! ");
                    // (Either of them not living as many ticks as went by, or far from where it was a second ago.)
                    one.odd("they", one.on, 0);
                    one.odd("it", one.foe, 1);
                }
                one.way.addLast(one.foe.position());
                if (one.way.size() > one.over) {
                    one.fastest = Math.max(one.fastest, one.foe.position().subtract(one.way.removeFirst()).horizontalDistance() * 20 / one.over);
                }
                one.nearest = Math.min(one.nearest, one.foe.distanceTo(one.on));
                one.on.setHealth(one.on.getMaxHealth());
                one.on.clearFire();
                // (Nobody by the sun, nor for want of light.)
                one.foe.clearFire();
            }
        });
    }

    private final int[] lived = {-1, -1};
    private final Vec3[] stood = new Vec3[2];

    private void odd(String who, Entity one, int at) {
        int ticks = one.tickCount - lived[at];
        if (lived[at] >= 0 && Math.abs(ticks - 20) > 2) trail.append("(").append(who).append(" ").append(ticks).append(" ticks) ");
        if (stood[at] != null && stood[at].distanceTo(one.position()) > 5) {
            Vec3 by = one.position().subtract(stood[at]);
            trail.append(String.format(java.util.Locale.ROOT, "(%s moved %.0f %.0f %.0f) ", who, by.x, by.y, by.z));
        }
        lived[at] = one.tickCount;
        stood[at] = one.position();
    }

    /** The entity of each kind there is. */
    static EntityType<?> type(ServerLevel level, FoeKind kind) {
        if (TYPES.isEmpty()) {
            for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
                if (EntityType.getKey(type).getNamespace().equals("omori")) {
                    Entity made = type.create(level);
                    if (made instanceof OmoriFoe foe) TYPES.put(foe.foeKind(), type);
                    if (made != null) made.discard();
                }
            }
        }
        return TYPES.get(kind);
    }

    static Vec3 place(int number) {
        return new Vec3(1608.5 + 64 * (number % 8), -60, 1608.5 + 64 * (number / 8));
    }

    /**
     * Whether the ground round each of the first so many places is there and lives (asked for, if it is not). Not waited for, one
     * that stepped onto ground still being made stood there without living, and was flung off by all that had pushed it once it did.
     */
    static boolean ready(ServerLevel level, int places) {
        boolean all = true;
        for (int i = 0; i < places; i++) {
            ChunkPos at = new ChunkPos(BlockPos.containing(place(i)));
            level.getChunkSource().addRegionTicket(TicketType.PORTAL, at, 4, BlockPos.containing(place(i)));
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    all &= level.isPositionEntityTicking(new ChunkPos(at.x + x, at.z + z).getMiddleBlockPosition(-60));
                }
            }
        }
        return all;
    }

    /** One of that kind {@code away} blocks from an OMORI of its level (or a player who is none, with nothing on). */
    static FoeWatch put(ServerLevel level, int number, FoeKind kind, int omoriLevel, boolean omori, double away, @Nullable Consumer<OmoriFoe> before) {
        return put(level, number, kind, omoriLevel, omori ? null : Loadout.NOTHING, away, before);
    }

    /** ...or with that weapon and armor (null: an OMORI). */
    static FoeWatch put(ServerLevel level, int number, FoeKind kind, int omoriLevel, @Nullable Loadout gear, double away, @Nullable Consumer<OmoriFoe> before) {
        listen();
        Vec3 at = place(number);
        Fighter on = gear == null ? Fighter.omori(level, at, 0, omoriLevel, KnifeKind.SHINY) : Fighter.player(level, at, 0, gear);
        on.whole();
        OmoriFoe foe = (OmoriFoe) type(level, kind).create(level);
        foe.moveTo(at.x, at.y + (foe.isNoGravity() ? 0.5 : 0), at.z + away, 180, 0);
        foe.setOmoriLevel(omoriLevel);
        foe.setPersistenceRequired();
        if (before != null) {
            before.accept(foe);
        }
        foe.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.COMMAND, null);
        if (foe instanceof com.omori.omorimod.glitch.GlitchDustBunny dust) {
            // (One as big as any other: it comes in three sizes.)
            dust.setSize(com.omori.omorimod.glitch.GlitchDustBunny.BIGGEST, true);
        }
        foe.setData(com.omori.omorimod.ModAttachments.EMOTION, com.omori.omorimod.emotion.Emotion.NEUTRAL);
        level.addFreshEntity(foe);
        FoeWatch watch = new FoeWatch(foe, on);
        ALL.add(watch);
        return watch;
    }

    /** Gone, all of them, and whoever they were with. */
    static void clear() {
        for (FoeWatch one : ALL) {
            one.foe.discard();
            TestPlayers.leave(one.on);
        }
        ALL.clear();
    }

    static List<FoeWatch> all() {
        return ALL;
    }

    // ---------------------------------------------------------------- what it did

    /** What its hits took altogether, of the whole health. */
    double took() {
        return hits.stream().mapToDouble(Hit::took).sum();
    }

    double each() {
        return hits.isEmpty() ? 0 : took() / hits.size();
    }

    /** Ticks from one hit to the next, in the middle of them. */
    double between() {
        if (hits.size() < 2) {
            return Double.NaN;
        }
        List<Integer> gaps = new ArrayList<>();
        for (int i = 1; i < hits.size(); i++) {
            gaps.add(hits.get(i).tick - hits.get(i - 1).tick);
        }
        gaps.sort(null);
        return gaps.get(gaps.size() / 2);
    }

    /** ...and as a whole. */
    double apart() {
        return hits.size() < 2 ? Double.NaN : (hits.getLast().tick - hits.getFirst().tick) / (double) (hits.size() - 1);
    }
}
