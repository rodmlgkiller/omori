package com.omori.omorimod.friends;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.blackspace.BlackSpaceSequence;
import com.omori.omorimod.blackspace.DroppedKeys;
import com.omori.omorimod.foe.FightRewards;
import com.omori.omorimod.foe.book.FoePlace;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsMap;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.network.FearRevealPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The fight at PLAYGROUND's end (map 464, BLACK SPACE's eighteenth sequence), after its scene: KEL?, AUBREY? and HERO?
 * together, as the fears' and KITE KID's are laid out (the user, 2026-12-23; docs/REVISION.md):
 * <ul>
 *     <li>The scene seen to its end (SceneOverPayload), they stand where it left them, and can be hit from now on once HERO has
 *     whistled again (REVEAL_TICKS, everyone's eyes on him): then their three bars.</li>
 *     <li>The fight is everyone at the playground (ROWS). Nobody left in it for AWAY_TICKS (beaten, or gone off): all three
 *     back at the start, whole, whoever of them had gone. OMORI back up there, HERO whistles and it is on again; its scene is
 *     not played again.</li>
 *     <li>Each beaten is gone in a glitch at once (FriendBoss#tickDeath). The last to go leaves the BLACK KEY where it was, for
 *     each who fought them (who sees and takes its own: BlackSpace's keys are each player's), with their EXP and CLAMS.</li>
 * </ul>
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class FriendsFight {

    public static final int MAP = 464;
    /** The place (rows of tiles): from the hedge to the way out; how near its far end OMORI is met when it comes back. */
    private static final int FIRST_ROW = 16, LAST_ROW = 39, MET_ROW = 25;
    /**
     * FRENZY's run (and its drive) goes no further south than this row (client/friends/FriendsClient): past
     * {@link #LAST_ROW} its OMORI would have left the fight, and it would start over in the middle of its follow-up.
     */
    public static final int RUNS_STOP_ROW = 38;
    /** One of them driven or thrown out of the playground this long (a follow-up's) glitches back onto it (ticks). */
    private static final int LOST_TICKS = 40;
    /** HERO whistling again before the fight (ticks): when he starts, when it is on. */
    public static final int REVEAL_WHISTLE = 6, REVEAL_TICKS = 50;
    /** Nobody in the fight this long (ticks; thrown down the way out by AUBREY? is not leaving): back to its start. */
    public static final int AWAY_TICKS = 100;
    /** A scene being seen is taken to be over after this long (ticks), should its player never say. */
    private static final int SCENE_LATEST = 90 * 20;
    /** Where each stands as the scene leaves them (tiles): KEL, AUBREY, HERO. */
    private static final int[][] STAND = {{9, 19}, {11, 19}, {10, 18}};

    private enum Stage {
        NONE, REVEAL, FIGHT
    }

    private static Stage stage = Stage.NONE;
    private static final List<FriendBoss> bosses = new ArrayList<>();
    private static int ticks, away;
    /** Everyone who has been in this fight. */
    private static final Set<UUID> fought = new HashSet<>();
    /** Who is seeing the scene (until when at the latest, game time). */
    private static final Map<UUID, Long> WATCHING = new HashMap<>();

    private FriendsFight() {
    }

    // ---------------------------------------------------------------- the place

    private static BlackSpaceSequence sequence() {
        return BlackSpaceSequence.onMap(MAP);
    }

    private static boolean there(ServerPlayer player, int lastRow) {
        if (!player.isAlive() || player.isSpectator() || OmoriDefeat.active(player) || WATCHING.containsKey(player.getUUID())
                || Headspace.mapAt(player.getX(), player.getY(), player.getZ()) != MAP) {
            return false;
        }
        float row = Headspace.tileY(MAP, player.getZ());
        return row >= FIRST_ROW && row < lastRow + 1;
    }

    /** Everyone in the fight: at the playground, on its feet. */
    public static List<ServerPlayer> fighters(ServerLevel level) {
        return level.players().stream().filter(p -> there(p, LAST_ROW)).toList();
    }

    /** Whether {@code at} is ground of the place that one of them can go to. */
    static boolean ground(Vec3 at) {
        HsMap map = Headspace.map(MAP);
        int x = Mth.floor(Headspace.tileX(MAP, at.x)), y = Mth.floor(Headspace.tileY(MAP, at.z));
        return x >= 0 && x < map.width && y > FIRST_ROW && y < LAST_ROW && !map.solid(x, y) && map.cell(x, y) == '.';
    }

    /** Those of the three still standing. */
    public static List<FriendBoss> standing(ServerLevel level) {
        return bosses.stream().filter(b -> b.isAlive() && !b.isRemoved() && b.level() == level).toList();
    }

    /** For tests: one of them, or null. */
    @Nullable
    public static FriendBoss one(FriendKind kind) {
        return bosses.stream().filter(b -> b.friend == kind && !b.isRemoved()).findFirst().orElse(null);
    }

    public static boolean fighting() {
        return stage == Stage.FIGHT;
    }

    public static boolean on() {
        return stage != Stage.NONE;
    }

    // ---------------------------------------------------------------- the scene, the key

    /** {@code player} is seeing the scene now: nothing of the fight till it is over. */
    public static void sceneStarted(ServerPlayer player) {
        WATCHING.put(player.getUUID(), player.level().getGameTime() + SCENE_LATEST);
    }

    /** It has seen it to its end: the fight at once, from where it stands. */
    public static void sceneOver(ServerPlayer player) {
        if (WATCHING.remove(player.getUUID()) != null && stage == Stage.NONE && there(player, LAST_ROW) && toFight(player)) {
            start(player.serverLevel());
        }
    }

    /** Come into the sequence (or back): not seeing its scene any more. */
    public static void tell(ServerPlayer player) {
        WATCHING.remove(player.getUUID());
    }

    /** All of it forgotten for {@code player} (/blackspace reset). */
    public static void forget(ServerPlayer player) {
        WATCHING.remove(player.getUUID());
    }

    /** Whether {@code player} has them to fight still: the scene seen, no key had nor lying there. */
    private static boolean toFight(ServerPlayer player) {
        return BlackSpace.sceneSeen(player, sequence()) && !WATCHING.containsKey(player.getUUID()) && DroppedKeys.at(player, MAP) == null
                && !BlackSpace.progress(player).keyFound(sequence().index());
    }

    // ---------------------------------------------------------------- every tick

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel level = event.getServer().getLevel(Headspace.levelOf(MAP));
        if (level == null || stage == Stage.NONE && level.players().isEmpty()) {
            return;
        }
        long now = level.getGameTime();
        WATCHING.values().removeIf(until -> now > until);
        if (stage == Stage.NONE) {
            if (level.players().stream().anyMatch(p -> there(p, MET_ROW) && toFight(p))) {
                start(level);
            }
            return;
        }
        List<ServerPlayer> fighters = fighters(level);
        fighters.forEach(p -> fought.add(p.getUUID()));
        ticks++;
        if (fighters.isEmpty() ? ++away > AWAY_TICKS : (away = 0) > 0) {
            over(level);
            return;
        }
        if (bosses.stream().allMatch(Entity::isRemoved)) {
            // (Taken away by something else than being beaten: to the start.)
            over(level);
            return;
        }
        if (stage == Stage.REVEAL) {
            HeroBoss hero = (HeroBoss) one(FriendKind.HERO);
            if (ticks == REVEAL_WHISTLE && hero != null) {
                hero.whistles();
                for (ServerPlayer player : fighters) {
                    PacketDistributor.sendToPlayer(player, new FearRevealPayload(hero.getId(), REVEAL_TICKS - REVEAL_WHISTLE, 0, 8, HeroBoss.WHISTLES + 14));
                }
            }
            if (ticks >= REVEAL_TICKS) {
                stage = Stage.FIGHT;
                bosses.forEach(FriendBoss::fight);
                bosses.forEach(b -> b.glitchBurst(14));
                if (hero != null) {
                    hero.playSe("mari.glitch", 1.2F, 0.8F);
                }
            }
        }
        if (stage == Stage.FIGHT) {
            bosses.forEach(FriendsFight::backIfLost);
        }
        // (In turn, so that their bars are always in the same order.)
        bosses.forEach(b -> b.bar(fighters));
    }

    /**
     * {@code boss} out of the playground (off its rows or past its sides) {@link #LOST_TICKS} glitches back to the nearest
     * ground of it: its own walking keeps to {@link #ground}; FRENZY's drive and last throw do not.
     */
    private static void backIfLost(FriendBoss boss) {
        HsMap map = Headspace.map(MAP);
        double x = Headspace.tileX(MAP, boss.getX()), y = Headspace.tileY(MAP, boss.getZ());
        boolean out = x < 0 || x >= map.width || y < FIRST_ROW + 1 || y >= LAST_ROW;
        boss.lost = out && boss.isAlive() && !boss.isRemoved() && !boss.isNoAi() ? boss.lost + 1 : 0;
        if (boss.lost <= LOST_TICKS) {
            return;
        }
        boss.lost = 0;
        Vec3 best = null;
        for (int row = FIRST_ROW + 1; row < LAST_ROW; row++) {
            for (int column = 0; column < map.width; column++) {
                Vec3 at = BlackSpace.tileCentre(MAP, new int[]{column, row});
                if (ground(at) && (best == null || at.distanceToSqr(boss.position()) < best.distanceToSqr(boss.position()))) {
                    best = at;
                }
            }
        }
        if (best != null) {
            boss.glitchBurst(14);
            boss.getNavigation().stop();
            boss.teleportTo(best.x, best.y, best.z);
            boss.setDeltaMovement(Vec3.ZERO);
            boss.glitchBurst(14);
            boss.playSe("mari.glitch", 1.2F, 0.8F);
        }
    }

    /** The three put where the scene left them, facing OMORI, whole. */
    private static void start(ServerLevel level) {
        clear(level);
        stage = Stage.REVEAL;
        List<EntityType<? extends FriendBoss>> types = List.of(FriendEntities.KEL.get(), FriendEntities.AUBREY.get(), FriendEntities.HERO.get());
        for (int i = 0; i < STAND.length; i++) {
            FriendBoss boss = types.get(i).create(level);
            if (boss == null) {
                continue;
            }
            Vec3 at = BlackSpace.tileCentre(MAP, STAND[i]);
            boss.moveTo(at.x, at.y, at.z, 0, 0);
            boss.setYHeadRot(0);
            boss.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.EVENT, null);
            boss.setOmoriLevel(boss.rules().level(FoePlace.PLAYGROUND, FoeRules.strongest(fighters(level))));
            boss.setHealth(boss.getMaxHealth());
            boss.setInvulnerable(true);
            level.addFreshEntity(boss);
            bosses.add(boss);
        }
    }

    /** Nobody left in it: they are gone from there, to be met again from the start. */
    private static void over(ServerLevel level) {
        clear(level);
        stage = Stage.NONE;
    }

    private static void clear(ServerLevel level) {
        bosses.forEach(b -> {
            if (!b.isRemoved()) {
                b.discard();
            }
        });
        bosses.clear();
        // What they threw too.
        HsWorld.Placement place = HsWorld.placement(MAP);
        HsMap map = Headspace.map(MAP);
        AABB all = new AABB(place.blockX(0), place.y() - 8, place.blockZ(0), place.blockX(map.width), place.y() + 40, place.blockZ(LAST_ROW + 12));
        level.getEntitiesOfClass(KelBall.class, all).forEach(Entity::discard);
        level.getEntitiesOfClass(HeroThrown.class, all).forEach(Entity::discard);
        fought.clear();
        ticks = away = 0;
    }

    // ---------------------------------------------------------------- beaten

    /** One of them has just gone: the last, and the BLACK KEY is where it was, for each who fought them. */
    static void gone(FriendBoss boss) {
        if (stage != Stage.FIGHT || !bosses.contains(boss) || bosses.stream().anyMatch(b -> b != boss && !b.isRemoved())) {
            return;
        }
        ServerLevel level = (ServerLevel) boss.level();
        Vec3 at = new Vec3(boss.getX(), HsWorld.placement(MAP).y() + 1, boss.getZ());
        for (UUID id : fought) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
            if (player == null || BlackSpace.progress(player).keyFound(sequence().index())
                    || Headspace.mapAt(player.getX(), player.getY(), player.getZ()) != MAP) {
                continue;
            }
            DroppedKeys.drop(player, MAP, at);
            boss.playSe("whitespace.knife_drop", 1, 1.3F);
            // (A third for each of them, as each is set.)
            int exp = 0, clams = 0;
            for (FriendKind friend : FriendKind.values()) {
                exp += FoeRules.of(friend).exp(FriendKind.EXP / 3);
                clams += FoeRules.of(friend).clams(FriendKind.CLAMS / 3);
            }
            FightRewards.give(player, exp, clams);
        }
        bosses.clear();
        fought.clear();
        stage = Stage.NONE;
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        WATCHING.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        bosses.clear();
        fought.clear();
        WATCHING.clear();
        stage = Stage.NONE;
        ticks = away = 0;
    }
}
