package com.omori.omorimod.abyss;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.foe.OmoriFoe;
import com.omori.omorimod.foe.book.FoePlace;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.FoeStat;
import com.omori.omorimod.glitch.GlitchEntities;
import com.omori.omorimod.glitch.GlitchKind;
import com.omori.omorimod.glitch.GlitchMob;
import com.omori.omorimod.hangman.KeyEntity;
import com.omori.omorimod.hangman.ModEntities;
import com.omori.omorimod.something.SomethingEntities;
import com.omori.omorimod.something.SomethingKind;
import com.omori.omorimod.something.SomethingMob;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Who is down in THE ABYSS, each where OMORI has it (AbyssLayout), whenever its place is loaded with its things (one set
 * down before would be lost): LOWER 4's skeletons (chained to its walls, AUBREY?'s, the ones lying there) and LITTLE ONES
 * (one faded away comes back a long while later), ABBI'S LAIR's picnic, her EYE once she is gone (till it is taken); its
 * creatures (a REVERSE MERMAID, SHARK FINS; LILIS, MERCIS, ANGIS: THE ABYSS's, of OMORI's level there, giving nothing;
 * one beaten comes back some minutes later; none of them wanders far from its place), the Z KEY at the end of the
 * ENTRANCE's first platform (where OMORI's is), and ABBI in her lair (unless she is gone), with the unseen wall in front of
 * her (AbyssBuilder.barrier).
 * Each is known by its tag ("omori_abyss:", the way THE ABYSS is built, its place's key); one of THE ABYSS as it was built
 * another way (an older version of the mod: its floors were other ones) goes as soon as it is seen.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class AbyssSpawns {

    /** How often (ticks) everyone is looked for. */
    private static final int EVERY = 40;
    /** A creature beaten, one faded away: back after this long (ticks). */
    private static final int CREATURE_BACK = 20 * 60 * 4, LITTLE_ONE_BACK = 20 * 60 * 20;
    /** THE ABYSS's SOMETHINGS' levels (as the DEEP WELL's ABYSS ones: OMORI's level down there). */
    public static final int FEWEST = 33, MOST = 38;
    /** A creature this far off its place (blocks): back there. */
    private static final double LEASH = 12;
    private static final String TAG = OmoriMod.MOD_ID + "_abyss:";

    /** When each place's one went (game time). */
    private static final Map<String, Long> WENT = new HashMap<>();

    /** A figure's place: its key, where, which way it faces, who, whether it sniffles (AUBREY?'s). */
    private record Place(String key, Vec3 at, float yaw, AbyssFigure.Who who, boolean sniff) {
    }

    private static final List<Place> FIGURES = new ArrayList<>();
    /** The Z KEY: at the end of the ENTRANCE's first platform. */
    public static final Vec3 Z_KEY = new Vec3(AbyssLayout.Z_KEY_X, AbyssLayout.Floor.ENTRANCE.y + 1, AbyssLayout.Z_KEY_Z);
    /** ABBI'S LAIR's picnic; where ABBI is, and her EYE once she is gone. */
    public static final Vec3 PICNIC = new Vec3(AbyssLayout.PICNIC_X, AbyssLayout.Floor.FINAL.y + 1, AbyssLayout.PICNIC_Z),
            ABBI = new Vec3(AbyssLayout.ABBI_X, AbyssLayout.Floor.FINAL.y + 1, AbyssLayout.ABBI_Z);

    static {
        for (AbyssLayout.Floor floor : AbyssLayout.Floor.values()) {
            AbyssLayout.FloorMap map = floor.map();
            for (int i = 0; i < map.skeletons.size(); i++) {
                AbyssLayout.Skeleton s = map.skeletons.get(i);
                boolean lying = s.kind().equals("lying");
                // (Chained: against the wall its tile is of, over the floor in front of it. Lying: on its tile.)
                Vec3 at = lying ? new Vec3(s.x() * AbyssLayout.SCALE + 1, floor.y + 1, s.y() * AbyssLayout.SCALE + 1)
                        : new Vec3(s.x() * AbyssLayout.SCALE + 1, floor.y + 1, (s.y() + 1) * AbyssLayout.SCALE + AbyssFigure.OFF_WALL);
                FIGURES.add(new Place("skeleton_" + floor.key + "_" + i, at, 0, lying ? AbyssFigure.Who.LYING : s.kind().equals("bow")
                        ? AbyssFigure.Who.AUBREY : AbyssFigure.Who.BONES, s.sniff()));
            }
            for (int i = 0; i < map.littleOnes.size(); i++) {
                int[] l = map.littleOnes.get(i);
                FIGURES.add(new Place("little_" + floor.key + "_" + i, new Vec3(l[0] * AbyssLayout.SCALE + 1, floor.y + 1, l[1] * AbyssLayout.SCALE + 1), 0,
                        AbyssFigure.Who.LITTLE_ONE, false));
            }
        }
        FIGURES.add(new Place("picnic", PICNIC, 0, AbyssFigure.Who.PICNIC, false));
    }

    private AbyssSpawns() {
    }

    /** The tag of the one of that place, THE ABYSS built as it is now. */
    static String tag(String key) {
        return TAG + AbyssBuilder.VERSION + ":" + key;
    }

    /** Whether that one is THE ABYSS's own (ABBI, hers, its figures; anything with its tag). */
    private static boolean ours(Entity entity) {
        if (entity instanceof AbbiEntity || entity instanceof AbbiTentacle || entity instanceof AbyssFigure) {
            return true;
        }
        for (String tag : entity.getTags()) {
            if (tag.startsWith(TAG)) {
                return true;
            }
        }
        return false;
    }

    /** Whether that one is of THE ABYSS as it is built now. */
    private static boolean current(Entity entity) {
        String now = TAG + AbyssBuilder.VERSION + ":";
        for (String tag : entity.getTags()) {
            if (tag.startsWith(now)) {
                return true;
            }
        }
        return false;
    }

    /** Everyone of THE ABYSS's down there now gone (it is being built anew: they are put back where they belong). */
    static void clear(ServerLevel level) {
        List<Entity> gone = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity != null && ours(entity)) {
                gone.add(entity);
            }
        }
        gone.forEach(Entity::discard);
        HAD.clear();
        WENT.clear();
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !TheAbyss.isIn(level) || level.getGameTime() % EVERY != 0
                || TheAbyss.built(level.getServer()) < AbyssBuilder.VERSION) {
            return;
        }
        look(level);
    }

    /** Everyone of THE ABYSS's looked for, now (every so often; and as ABBI is brought back: TheAbyss.revive). */
    static void look(ServerLevel level) {
        long now = level.getGameTime();
        // Whoever is of THE ABYSS as it was built before: gone.
        List<Entity> old = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity != null && ours(entity) && !current(entity)) {
                old.add(entity);
            }
        }
        old.forEach(Entity::discard);
        TheAbyss.Abbi fate = TheAbyss.abbi(level.getServer());
        // ABBI lies across her lair: a wall nobody gets past while she is there (gone with her); whoever is behind it as it
        // comes back (where she lay) set down in front of it. Her wall of TENTACLES: only while she fights (left standing
        // by an ABBI put away in the middle of her fight: gone).
        if (loaded(level, ABBI)) {
            AbyssBuilder.barrier(level, fate != TheAbyss.Abbi.GONE);
            if (fate != TheAbyss.Abbi.GONE) {
                AbbiEntity.clearBehind(level);
            }
            AbyssBuilder.cage(level, level.getEntitiesOfClass(AbbiEntity.class, new AABB(ABBI, ABBI).inflate(12)).stream().anyMatch(AbbiEntity::caged));
        }
        for (Place f : FIGURES) {
            figure(level, f, now);
        }
        // ABBI'S EYE, left where she was, till someone takes it.
        if (fate == TheAbyss.Abbi.GONE && !TheAbyss.eyeTaken(level.getServer())
                && level.getEntitiesOfClass(AbbiEntity.class, new AABB(ABBI, ABBI).inflate(12)).isEmpty()) {
            figure(level, new Place("eye", ABBI, 0, AbyssFigure.Who.EYE, false), now);
        }
        for (AbyssLayout.Floor floor : AbyssLayout.Floor.values()) {
            List<AbyssLayout.Spawn> spawns = floor.map().spawns;
            for (int i = 0; i < spawns.size(); i++) {
                AbyssLayout.Spawn s = spawns.get(i);
                String key = "creature_" + floor.key + "_" + i;
                Vec3 at = new Vec3(s.x() * AbyssLayout.SCALE + 1, floor.y + 1, s.y() * AbyssLayout.SCALE + 1);
                if (!loaded(level, at)) {
                    continue;
                }
                Entity there = find(level, key, at);
                if (there == null) {
                    if (back(key, now, CREATURE_BACK)) {
                        spawn(level, s.kind(), at, key);
                    }
                } else if (there instanceof Mob mob && (horizontal(mob.position(), at) > LEASH || mob.getY() < floor.y - 1
                        || mob.getY() > floor.y + 8)) {
                    // (Far from its place, or out of its cave: back where it belongs.)
                    mob.teleportTo(at.x, at.y + (mob instanceof GlitchMob g && g.isNoGravity() ? 1.5 : 0), at.z);
                    mob.getNavigation().stop();
                }
            }
        }
        // The Z KEY.
        if (loaded(level, Z_KEY) && find(level, "z_key", Z_KEY) == null) {
            KeyEntity key = ModEntities.KEY.get().create(level);
            if (key != null) {
                key.setLetter('Z');
                key.moveTo(Z_KEY.x, Z_KEY.y, Z_KEY.z, 0, 0);
                key.addTag(tag("z_key"));
                level.addFreshEntity(key);
            }
        }
        // ABBI, unless she is gone.
        if (fate != TheAbyss.Abbi.GONE && loaded(level, ABBI)) {
            List<AbbiEntity> found = level.getEntitiesOfClass(AbbiEntity.class, new AABB(ABBI, ABBI).inflate(12));
            for (int i = 1; i < found.size(); i++) {
                found.get(i).discard();
            }
            if (found.isEmpty()) {
                AbbiEntity her = AbyssEntities.ABBI.get().create(level);
                if (her != null) {
                    her.moveTo(ABBI.x, ABBI.y, ABBI.z, 90, 0);
                    her.setOmoriLevel(her.rules().levels(com.omori.omorimod.foe.book.FoePlace.THE_ABYSS)[0]);
                    her.addTag(tag("abbi"));
                    her.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(ABBI)), MobSpawnType.STRUCTURE, null);
                    level.addFreshEntity(her);
                }
            }
        }
    }

    /** The figure of that place there, if it isn't (and may be: a LITTLE ONE faded away, only a long while later). */
    private static void figure(ServerLevel level, Place f, long now) {
        if (loaded(level, f.at()) && find(level, f.key(), f.at()) == null
                && back(f.key(), now, f.who() == AbyssFigure.Who.LITTLE_ONE ? LITTLE_ONE_BACK : 0)) {
            AbyssFigure figure = AbyssEntities.FIGURE.get().create(level);
            if (figure != null) {
                figure.setWho(f.who());
                figure.setSniffs(f.sniff());
                figure.moveTo(f.at().x, f.at().y, f.at().z, f.yaw(), 0);
                figure.addTag(tag(f.key()));
                level.addFreshEntity(figure);
            }
        }
    }

    private static double horizontal(Vec3 a, Vec3 b) {
        double dx = a.x - b.x, dz = a.z - b.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    /** Whether its place and what is there are loaded. */
    private static boolean loaded(ServerLevel level, Vec3 at) {
        int cx = (int) Math.floor(at.x) >> 4, cz = (int) Math.floor(at.z) >> 4;
        return level.hasChunk(cx, cz) && level.areEntitiesLoaded(ChunkPos.asLong(cx, cz));
    }

    @Nullable
    private static Entity find(ServerLevel level, String key, Vec3 at) {
        String tag = tag(key);
        List<Entity> found = level.getEntities((Entity) null, new AABB(at, at).inflate(28, 10, 28), e -> e.isAlive() && e.getTags().contains(tag));
        for (int i = 1; i < found.size(); i++) {
            found.get(i).discard();
        }
        if (found.isEmpty()) {
            return null;
        }
        HAD.add(key);
        WENT.remove(key);
        return found.get(0);
    }

    /** The places whose one has been there since the server started. */
    private static final java.util.Set<String> HAD = new java.util.HashSet<>();

    /**
     * Whether the one of that place may be there (again): never there yet, at once; gone, once it has been gone that long
     * (from when it was first missed).
     */
    private static boolean back(String key, long now, int after) {
        if (after <= 0 || !HAD.contains(key)) {
            HAD.add(key);
            return true;
        }
        long went = WENT.computeIfAbsent(key, k -> now);
        if (now - went >= after) {
            WENT.remove(key);
            return true;
        }
        return false;
    }

    /** A figure faded away (a LITTLE ONE): when, so it comes back only after a long while. */
    static void gone(AbyssFigure figure) {
        String mine = TAG + AbyssBuilder.VERSION + ":";
        for (String tag : figure.getTags()) {
            if (tag.startsWith(mine)) {
                String key = tag.substring(mine.length());
                WENT.put(key, figure.level().getGameTime());
                HAD.add(key);
            }
        }
    }

    private static void spawn(ServerLevel level, String kind, Vec3 at, String key) {
        Mob mob;
        try {
            GlitchKind glitch = GlitchKind.valueOf(kind.toUpperCase(Locale.ROOT));
            GlitchMob g = GlitchEntities.type(glitch).create(level);
            // (Set never to come out: its place empty.)
            if (g == null || FoeRules.of(glitch).times(FoeStat.OFTEN) <= 0) {
                return;
            }
            g.setOmoriLevel(FoeRules.of(glitch).level(FoePlace.THE_ABYSS, level.random));
            mob = g;
        } catch (IllegalArgumentException notGlitch) {
            SomethingKind something = SomethingKind.valueOf(kind.toUpperCase(Locale.ROOT));
            SomethingMob s = SomethingEntities.type(something).create(level);
            if (s == null || FoeRules.of(something).times(FoeStat.OFTEN) <= 0) {
                return;
            }
            s.setOmoriLevel(FoeRules.of(something).level(FoePlace.THE_ABYSS, level.random));
            s.markSummoned();
            mob = s;
        }
        boolean floats = mob.isNoGravity();
        mob.moveTo(at.x, at.y + (floats ? 1.5 : 0), at.z, level.random.nextFloat() * 360, 0);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.STRUCTURE, null);
        if (mob instanceof OmoriFoe foe && foe.omoriLevel() == 0) {
            foe.setOmoriLevel(FEWEST);
        }
        mob.restrictTo(BlockPos.containing(at), (int) LEASH - 2);
        mob.setPersistenceRequired();
        mob.addTag(tag(key));
        level.addFreshEntity(mob);
    }
}
