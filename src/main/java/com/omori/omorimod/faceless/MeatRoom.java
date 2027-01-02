package com.omori.omorimod.faceless;

import com.google.gson.JsonParser;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.blackspace.BlackSpaceSequence;
import com.omori.omorimod.blackspace.DroppedKeys;
import com.omori.omorimod.foe.FightRewards;
import com.omori.omorimod.foe.GlitchingFoe;
import com.omori.omorimod.foe.book.BlackSpaceSheets;
import com.omori.omorimod.foe.book.FoePlace;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.Others;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.BlackSpaceEffectPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * MEAT ROOM (map 509, BLACK SPACE's eleventh sequence) survived (the user, 2026-12-23; docs/REVISION.md): no BLACK KEY there.
 * <ul>
 *     <li>WAITS after OMORI has come in, the faceless ones begin to come out of the holes of its floor, watched
 *     (client/faceless/FacelessScene): one near OMORI first, then others round it (OPENS).</li>
 *     <li>From then on, more and more of them, out of any hole near OMORI, for LASTS; the next one OMORI beats after that
 *     (on its feet: one sent back down its hole takes nothing with it) leaves the BLACK KEY where it was, for each who
 *     was there, with what the room gives. The others stay, and more of them go on coming, the key lying there or taken,
 *     until OMORI is gone from there; and come again when it is back, its key had: no film then, no other key.</li>
 *     <li>Five of them go straight for OMORI; the others shut its ways (Cordon).</li>
 *     <li>None of them beaten for LEARNS, one learns to run; then another, sooner each time, till all of them do. One that
 *     walks beaten: from the start; one that runs beaten counts for nothing.</li>
 *     <li>A runner dives at OMORI and holds it down; now and then one comes out of a hole OMORI steps on, holding its leg
 *     (Grip).</li>
 *     <li>Nobody left in it (beaten, gone off): over, and from the start the next time.</li>
 * </ul>
 * All of it as the settings say (omori-foes.toml: foe/book/BlackSpaceSheets), but the film.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class MeatRoom {

    public static final int MAP = 509;
    /** In ticks: from coming in till they begin; the time they are watched; how long it has to be survived. */
    public static final int WAITS = 5 * 20, OPENS = 160, LASTS = 3 * 60 * 20;
    /** When each of the first comes, how long it trembles (ticks): the first one is watched from near. */
    private static final int[][] FIRST = {{8, 60}, {46, 48}, {54, 40}, {60, 52}, {66, 44}, {74, 40}};
    /** How often another one comes, at first and at the end (ticks; and up to OFTEN_MORE), and how many there are at once at most. */
    public static final int OFTEN_FIRST = 25, OFTEN_LAST = 14, OFTEN_MORE = 5;
    public static final int MOST = 20;
    /** How long one trembles at its hole's edge before it jumps out (ticks; and up to TREMBLES_MORE). */
    public static final int TREMBLES = 38, TREMBLES_MORE = 30;
    /** How far from OMORI they come (tiles); from one another and from what stands there. */
    private static final double NEAREST = 2.5, FURTHEST = 8, APART = 1.4;

    private enum Stage {
        NONE, WAIT, OPENING, SURVIVAL
    }

    private static Stage stage = Stage.NONE;
    private static int ticks, nextIn, lately = -1;
    private static final List<FacelessMob> ones = new ArrayList<>();
    private static final List<int[]> first = new ArrayList<>();
    /** Everyone who has been in it this time. */
    private static final Set<UUID> fought = new HashSet<>();
    /** Begun for those who had its key already: no film, no time to survive. */
    private static boolean again;
    /** How each OMORI there has been running. */
    private static final Map<UUID, Cordon.Track> paths = new HashMap<>();
    /** Every so many ticks they think again about where each goes. */
    private static final int THINKS = 5;
    /** None beaten for so long (ticks), one learns to run; each time after that so much sooner, down to the least. */
    public static final int LEARNS = 5 * 20, LEARNS_LEAST = 20;
    private static final float LEARNS_SOONER = 0.85F;
    private static int learnEvery = LEARNS, learnIn = LEARNS;
    /** How often a hole OMORI steps on has one in it that takes its leg; so long between one and the next of whoever goes about there (ticks, about). */
    public static final double GRABS = 0.01;
    public static final int GRABS_EVERY = 2000;
    /** The tile each OMORI there was on last (y * width + x). */
    private static final Map<UUID, Integer> steps = new HashMap<>();
    /** The floor's holes (tiles; tools/headspace/FacelessArt), those nothing stands at. */
    @Nullable
    private static List<int[]> holes;

    /** For tests: nothing begins; none comes by itself; how many ticks of the survival go by in one. */
    public static boolean holdForTests, noneForTests;
    /** For tests: all of them straight after OMORI, as they were at first. */
    public static boolean blindForTests;
    public static int speedForTests = 1;
    /** For tests: none learns, dives nor takes a leg; how often a leg is taken (less than 0: as it is). */
    public static boolean plainForTests;
    public static double grabsForTests = -1;

    private MeatRoom() {
    }

    // ---------------------------------------------------------------- the place

    private static BlackSpaceSequence sequence() {
        return BlackSpaceSequence.onMap(MAP);
    }

    /** What is set of them. */
    private static FoeRules rules() {
        return FoeRules.of(FacelessKind.ONE);
    }

    /** How long it has to be survived (ticks), as set: 0, the first of them beaten has the key. */
    private static int lasts() {
        return rules().may(BlackSpaceSheets.FACELESS_SURVIVAL) ? rules().lasts(BlackSpaceSheets.FACELESS_SURVIVAL, LASTS) : 0;
    }

    /** How many of them there are at most. */
    private static int most(List<ServerPlayer> there) {
        int most = rules().may(BlackSpaceSheets.FACELESS_HORDE) ? rules().many(BlackSpaceSheets.FACELESS_HORDE, MOST) : 0;
        // (Nobody left to take the key from, and none to come: one does.)
        return most == 0 && survived() && there.stream().anyMatch(MeatRoom::keyless) ? 1 : most;
    }

    public static List<int[]> holes() {
        if (holes == null) {
            String path = "/assets/omori/headspace/" + MAP + "_holes.json";
            try (InputStream in = MeatRoom.class.getResourceAsStream(path)) {
                List<int[]> found = new ArrayList<>();
                int y = 0;
                for (var row : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray()) {
                    String line = row.getAsString();
                    for (int x = 0; x < line.length(); x++) {
                        if (line.charAt(x) == 'O' && !taken(x, y)) {
                            found.add(new int[]{x, y});
                        }
                    }
                    y++;
                }
                holes = List.copyOf(found);
            } catch (java.io.IOException e) {
                throw new IllegalStateException("Can't read " + path, e);
            }
        }
        return holes;
    }

    /** Whether something stands or lies at that tile (the mannequins), or right by it. */
    private static boolean taken(int x, int y) {
        return sequence().events().stream().anyMatch(e -> e.sprite() != null && Math.hypot(e.x() - x, e.y() - y) < APART);
    }

    private static Vec3 at(int[] tile) {
        return BlackSpace.tileCentre(MAP, tile);
    }

    /** Whom they come for: there, on its feet, its key had or not. */
    static boolean there(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !OmoriDefeat.active(player)
                && Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == MAP;
    }

    /** Its key neither had nor lying there. */
    private static boolean keyless(ServerPlayer player) {
        return DroppedKeys.at(player, MAP) == null && !BlackSpace.progress(player).keyFound(sequence().index());
    }

    /** Whom one of them goes after: the nearest of those in it. */
    @Nullable
    static ServerPlayer nearest(FacelessMob one) {
        return ((ServerLevel) one.level()).players().stream().filter(p -> there(p) && one.after(p)).min(Comparator.comparingDouble(one::distanceToSqr)).orElse(null);
    }

    /** Whether they are only being watched yet: nobody is hit. */
    static boolean opening() {
        return stage == Stage.OPENING;
    }

    public static boolean surviving() {
        return stage == Stage.SURVIVAL;
    }

    public static boolean on() {
        return stage == Stage.OPENING || stage == Stage.SURVIVAL;
    }

    /** Whether it has been survived: the next one beaten has the key. */
    public static boolean survived() {
        return stage == Stage.SURVIVAL && (again || ticks >= lasts());
    }

    /** For tests: those there now. */
    public static List<FacelessMob> ones() {
        return ones.stream().filter(o -> !o.isRemoved()).toList();
    }

    /** How many there are, those beaten or falling left out. */
    public static int many() {
        return (int) ones.stream().filter(o -> o.isAlive() && o.state() != FacelessMob.State.FALL).count();
    }

    // ---------------------------------------------------------------- every tick

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel level = event.getServer().getLevel(Headspace.levelOf(MAP));
        if (level == null || stage == Stage.NONE && level.players().isEmpty()) {
            return;
        }
        List<ServerPlayer> there = level.players().stream().filter(MeatRoom::there).toList();
        if (there.isEmpty() || holdForTests) {
            if (stage != Stage.NONE) {
                Grip.over(level);
                over();
            }
            return;
        }
        ones.removeIf(Entity::isRemoved);
        there.forEach(p -> fought.add(p.getUUID()));
        switch (stage) {
            case NONE -> {
                over();
                stage = Stage.WAIT;
            }
            case WAIT -> {
                if (++ticks >= WAITS && there.stream().anyMatch(Entity::onGround)) {
                    if (there.stream().anyMatch(MeatRoom::keyless)) {
                        open(there);
                    } else {
                        again = true;
                        stage = Stage.SURVIVAL;
                        ticks = LASTS;
                        nextIn = 1;
                    }
                }
            }
            case OPENING -> {
                for (int i = 0; i < first.size(); i++) {
                    if (ticks == FIRST[i][0]) {
                        come(level, first.get(i), FIRST[i][1]);
                    }
                }
                if (++ticks >= OPENS) {
                    stage = Stage.SURVIVAL;
                    ticks = 0;
                    nextIn = rules().wait(BlackSpaceSheets.FACELESS_HORDE, OFTEN_FIRST);
                }
            }
            case SURVIVAL -> {
                if (again && there.stream().anyMatch(MeatRoom::keyless)) {
                    // (Someone come in who has it to survive: from the start.)
                    over();
                    return;
                }
                think(there);
                learn();
                there.forEach(p -> steps(level, p));
                boolean was = survived();
                ticks += speedForTests;
                if (survived() && !was) {
                    // (Its time is up: heard, nothing said.)
                    there.forEach(p -> p.playNotifySound(GlitchingFoe.sound("mari.distort"), SoundSource.HOSTILE, 0.7F, 0.8F));
                }
                float along = survived() ? 1 : Math.min(1, ticks / (float) lasts());
                if (--nextIn <= 0 && !noneForTests) {
                    nextIn = rules().wait(BlackSpaceSheets.FACELESS_HORDE, Math.round(Mth.lerp(along, OFTEN_FIRST, OFTEN_LAST)) + level.random.nextInt(OFTEN_MORE));
                    if (many() < most(there)) {
                        int[] hole = hole(level, there.get(level.random.nextInt(there.size())));
                        if (hole != null) {
                            come(level, hole, TREMBLES + level.random.nextInt(TREMBLES_MORE));
                        }
                    }
                }
            }
        }
    }

    /** None beaten for a while: the one that has been on its feet the longest learns to run. */
    private static void learn() {
        List<FacelessMob> walking = plainForTests || !rules().may(BlackSpaceSheets.FACELESS_RUN) ? List.of() : ones.stream().filter(o -> o.walks() && !o.runs()).toList();
        if (walking.isEmpty() || --learnIn > 0) {
            return;
        }
        walking.stream().max(Comparator.comparingInt(o -> o.tickCount)).orElseThrow().learn();
        learnsIn(Math.max(LEARNS_LEAST, Math.round(learnEvery * LEARNS_SOONER)));
    }

    /** The next one learns so long from now (ticks, as it comes). */
    private static void learnsIn(int ticks) {
        learnEvery = ticks;
        learnIn = rules().wait(BlackSpaceSheets.FACELESS_RUN, ticks);
    }

    /** One of them is beaten: one that walked, and the others are to learn from the start. */
    static void died(FacelessMob one) {
        if (!one.runs()) {
            learnsIn(LEARNS);
        }
    }

    /** OMORI on another tile than before, one with a hole: once in a hundred there is one in it. */
    private static void steps(ServerLevel level, ServerPlayer player) {
        if (!player.onGround()) {
            return;
        }
        var map = Headspace.map(MAP);
        Vec3 least = at(new int[]{0, 0});
        int x = (int) Math.round((player.getX() - least.x) / 2), y = (int) Math.round((player.getZ() - least.z) / 2), tile = y * map.width + x;
        Integer was = steps.put(player.getUUID(), tile);
        FoeRules rules = rules();
        // (Of those who are no OMORI, whoever they are after by themselves.)
        if (was == null || was == tile || plainForTests || !rules.may(BlackSpaceSheets.FACELESS_GRAB) || !JuiceUtil.isOmori(player) && rules.others() != Others.ATTACKS
                || level.random.nextDouble() >= (grabsForTests < 0 ? GRABS : grabsForTests) * (100.0 / rules.wait(BlackSpaceSheets.FACELESS_GRAB, 100))) {
            return;
        }
        int[] hole = holes().stream().filter(h -> h[0] == x && h[1] == y).findFirst().orElse(null);
        if (hole == null || !Grip.open(player) || ones.stream().anyMatch(o -> o.inHole() && tiles(hole, o.position()) < 0.5 || o.dives(player))) {
            return;
        }
        FacelessMob one = come(level, hole, 0);
        if (one != null) {
            one.grab(player);
        }
    }

    /** Whether one of them may dive at that OMORI now: not held, nor another at it already. */
    static boolean divedAt(ServerPlayer player) {
        return !plainForTests && stage == Stage.SURVIVAL && there(player) && Grip.open(player) && ones.stream().noneMatch(o -> o.dives(player));
    }

    /** Those on their feet, each about the OMORI nearest to it: who goes straight for it, who where to shut its ways. */
    private static void think(List<ServerPlayer> there) {
        paths.keySet().removeIf(id -> there.stream().noneMatch(p -> p.getUUID().equals(id)));
        for (ServerPlayer player : there) {
            paths.computeIfAbsent(player.getUUID(), u -> new Cordon.Track()).add(player.getX(), player.getZ());
        }
        if (ticks / speedForTests % THINKS != 0) {
            return;
        }
        double[] room = room();
        for (ServerPlayer player : there) {
            // (Just hit, it is thrown aside: that is not where it is going. They go on as they were.)
            if (player.hurtTime > 0 && !blindForTests) {
                continue;
            }
            List<FacelessMob> its = ones.stream().filter(o -> o.walks() && nearest(o) == player).toList();
            double[][] where = new double[its.size()][];
            boolean[] chasing = new boolean[its.size()];
            double[] pace = its.stream().mapToDouble(FacelessMob::pace).toArray();
            for (int i = 0; i < where.length; i++) {
                where[i] = new double[]{its.get(i).getX(), its.get(i).getZ()};
                chasing[i] = its.get(i).post() == null;
            }
            double[][] posts = blindForTests || !rules().may(BlackSpaceSheets.FACELESS_CORDON) ? new double[its.size()][]
                    : Cordon.posts(paths.get(player.getUUID()).runner(room), where, chasing, pace, room);
            for (int i = 0; i < posts.length; i++) {
                its.get(i).setPost(posts[i] == null ? null : new Vec3(posts[i][0], player.getY(), posts[i][1]));
            }
        }
    }

    /** The room's floor, half a block in from its walls: {least x, least z, most x, most z}. */
    private static double[] room() {
        var map = Headspace.map(MAP);
        Vec3 least = at(new int[]{0, 0}), most = at(new int[]{map.width - 1, map.height - 1});
        return new double[]{least.x - 0.5, least.z - 0.5, most.x + 0.5, most.z + 0.5};
    }

    /** Where {@code target} will be in so many ticks, going on as it goes. */
    static Vec3 soon(LivingEntity target, int in) {
        Cordon.Track track = paths.get(target.getUUID());
        if (track == null || blindForTests) {
            return target.position();
        }
        Cordon.Runner runner = track.runner();
        return target.position().add(runner.vx() * in / 20, 0, runner.vz() * in / 20);
    }

    /** They begin: the first one before OMORI's eyes, the others about it, beyond it; watched by everyone there. */
    private static void open(List<ServerPlayer> there) {
        stage = Stage.OPENING;
        ticks = 0;
        first.clear();
        ServerPlayer player = there.get(0);
        Vec3 eyes = Vec3.directionFromRotation(0, player.getYRot());
        int[] leader = holes().stream().max(Comparator.comparingDouble(h -> {
            Vec3 to = at(h).subtract(player.position()).multiply(0.5, 0, 0.5);
            double far = to.length();
            return (far < 1e-3 ? 0 : to.dot(eyes) / far) - Math.abs(far - 4) * 0.4;
        })).orElseThrow();
        first.add(leader);
        Vec3 from = at(leader), back = player.position().subtract(from).multiply(1, 0, 1).normalize(), camera = from.add(back.scale(3));
        holes().stream().filter(h -> tiles(h, camera) > 1.6 && tiles(h, player.position()) > NEAREST
                && at(h).subtract(from).dot(back) < 2.5).sorted(Comparator.comparingDouble(h -> tiles(h, from))).forEach(h -> {
            if (first.size() < FIRST.length && first.stream().allMatch(o -> Math.hypot(o[0] - h[0], o[1] - h[1]) >= APART)) {
                first.add(h);
            }
        });
        there.forEach(p -> PacketDistributor.sendToPlayer(p, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.FACELESS, from)));
    }

    private static double tiles(int[] hole, Vec3 to) {
        return at(hole).subtract(to).horizontalDistance() / 2;
    }

    /** A hole for another to come out of: not under OMORI, not far, nobody at it. */
    @Nullable
    private static int[] hole(ServerLevel level, ServerPlayer player) {
        List<int[]> free = holes().stream().filter(h -> {
            double far = tiles(h, player.position());
            return far > NEAREST && far < FURTHEST && ones.stream().allMatch(o -> tiles(h, o.position()) >= APART);
        }).toList();
        return free.isEmpty() ? null : free.get(level.random.nextInt(free.size()));
    }

    /** Another one, coming out of that hole (one after another never the same). */
    @Nullable
    public static FacelessMob come(ServerLevel level, int[] hole, int trembles) {
        FacelessMob one = FacelessEntities.FACELESS.get().create(level);
        if (one == null) {
            return null;
        }
        int kinds = FacelessMob.Who.values().length;
        lately = lately < 0 ? level.random.nextInt(kinds) : (lately + 1 + level.random.nextInt(kinds - 1)) % kinds;
        Vec3 at = at(hole);
        ServerPlayer near = level.players().stream().filter(MeatRoom::there).min(Comparator.comparingDouble(p -> p.distanceToSqr(at))).orElse(null);
        float yaw = near == null ? 0 : (float) Math.toDegrees(Math.atan2(at.x - near.getX(), near.getZ() - at.z));
        one.moveTo(at.x, at.y, at.z, yaw, 0);
        one.yBodyRot = one.yBodyRotO = yaw;
        one.setYHeadRot(yaw);
        one.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.EVENT, null);
        one.setOmoriLevel(one.rules().level(FoePlace.MEAT_ROOM, one.getRandom()));
        one.setHealth(one.getMaxHealth());
        one.of(FacelessMob.Who.values()[lately], trembles);
        level.addFreshEntity(one);
        ones.add(one);
        return one;
    }

    // ---------------------------------------------------------------- beaten, over

    /** One of them is gone, beaten on its feet: survived, it leaves the BLACK KEY; they go on coming. */
    static void beaten(FacelessMob one, @Nullable ServerPlayer by) {
        if (!survived() || by == null || !fought.contains(by.getUUID())) {
            return;
        }
        ServerLevel level = (ServerLevel) one.level();
        if (level.players().stream().noneMatch(p -> fought.contains(p.getUUID()) && keyless(p))) {
            return;
        }
        Vec3 at = floorBy(one.position());
        boolean left = false;
        for (ServerPlayer player : level.players()) {
            if (fought.contains(player.getUUID()) && Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == MAP
                    && keyless(player)) {
                DroppedKeys.drop(player, MAP, at);
                FightRewards.give(player, rules().exp(FacelessKind.EXP), rules().clams(FacelessKind.CLAMS));
                left = true;
            }
        }
        if (left) {
            one.playSe("whitespace.knife_drop", 1, 1.3F);
        }
    }

    /** The nearest tile's middle to {@code at} that is floor, not a hole (the key would hang over it). */
    private static Vec3 floorBy(Vec3 at) {
        var map = Headspace.map(MAP);
        Set<Integer> open = new HashSet<>();
        holes().forEach(h -> open.add(h[1] * map.width + h[0]));
        int[] best = null;
        double least = Double.MAX_VALUE;
        for (int y = 0; y < map.height; y++) {
            for (int x = 0; x < map.width; x++) {
                int[] tile = {x, y};
                double far = tiles(tile, at);
                if (far < least && !open.contains(y * map.width + x) && !taken(x, y)) {
                    least = far;
                    best = tile;
                }
            }
        }
        return best == null ? new Vec3(at.x, HsWorld.placement(MAP).y() + 1, at.z) : at(best);
    }

    private static void over() {
        ones.forEach(Entity::discard);
        ones.clear();
        steps.clear();
        learnsIn(LEARNS);
        first.clear();
        fought.clear();
        paths.clear();
        again = false;
        ticks = 0;
        stage = Stage.NONE;
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        over();
        Grip.forget();
    }
}
