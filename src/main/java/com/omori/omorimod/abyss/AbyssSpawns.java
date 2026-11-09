package com.omori.omorimod.abyss;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.foe.OmoriFoe;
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

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;

/**
 * Who is down in THE ABYSS, each where it belongs (AbyssLayout), whenever its place is loaded with its things (one set
 * down before would be lost): its figures (the HITCHHIKER, AUBREY?, bones, LITTLE ONES: one faded away comes back a long
 * while later), its creatures (a REVERSE MERMAID, SHARK FINS; LILIS, MERCIS, ANGIS: THE ABYSS's, of OMORI's level there,
 * giving nothing; one beaten comes back some minutes later; none of them wanders off its island), the Z KEY at the
 * ENTRANCE's end (where OMORI's is), and ABBI in her lair (unless she is gone).
 * Each is known by its tag ("omori_abyss:" its place's key).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class AbyssSpawns {

    /** How often (ticks) everyone is looked for. */
    private static final int EVERY = 40;
    /** A creature beaten, one faded away: back after this long (ticks). */
    private static final int CREATURE_BACK = 20 * 60 * 4, LITTLE_ONE_BACK = 20 * 60 * 20;
    /** THE ABYSS's SOMETHINGS' levels (as the DEEP WELL's ABYSS ones: OMORI's level down there). */
    private static final int FEWEST = 33, MOST = 38;
    /** A creature this far off its place (blocks): back there. */
    private static final double LEASH = 9;
    private static final String TAG = OmoriMod.MOD_ID + "_abyss:";

    /** When each place's one went (game time). */
    private static final Map<String, Long> WENT = new HashMap<>();

    /** The Z KEY: at the ENTRANCE's far end, past its ladder. */
    public static final Vec3 Z_KEY = new Vec3(12.5, AbyssLayout.Floor.ENTRANCE.y + 1, -29.5);

    private AbyssSpawns() {
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !TheAbyss.isIn(level) || level.getGameTime() % EVERY != 0
                || TheAbyss.built(level.getServer()) <= 0) {
            return;
        }
        long now = level.getGameTime();
        for (int i = 0; i < AbyssLayout.FIGURES.size(); i++) {
            AbyssLayout.Figure f = AbyssLayout.FIGURES.get(i);
            String key = "figure_" + i;
            Vec3 at = new Vec3(f.x(), f.floor().y + 1, f.z());
            if (loaded(level, at) && find(level, key, at) == null && back(key, now, f.who().equals("little_one") ? LITTLE_ONE_BACK : 0)) {
                AbyssFigure figure = AbyssEntities.FIGURE.get().create(level);
                if (figure != null) {
                    figure.setWho(AbyssFigure.Who.of(f.who()));
                    figure.moveTo(at.x, at.y, at.z, f.yaw(), 0);
                    figure.addTag(TAG + key);
                    level.addFreshEntity(figure);
                }
            }
        }
        for (int i = 0; i < AbyssLayout.SPAWNS.size(); i++) {
            AbyssLayout.Spawn s = AbyssLayout.SPAWNS.get(i);
            String key = "spawn_" + i;
            Vec3 at = new Vec3(s.x(), s.floor().y + 1, s.z());
            if (!loaded(level, at)) {
                continue;
            }
            Entity there = find(level, key, at);
            if (there == null) {
                if (back(key, now, CREATURE_BACK)) {
                    spawn(level, s.kind(), at, key);
                }
            } else if (there instanceof Mob mob && (horizontal(mob.position(), at) > LEASH || mob.getY() < s.floor().y - 1
                    || mob.getY() > s.floor().y + 8)) {
                // (Off its island, or about to be: back where it belongs.)
                mob.teleportTo(at.x, at.y + (mob instanceof GlitchMob g && g.isNoGravity() ? 1.5 : 0), at.z);
                mob.getNavigation().stop();
            }
        }
        // The Z KEY.
        if (loaded(level, Z_KEY) && find(level, "z_key", Z_KEY) == null) {
            KeyEntity key = ModEntities.KEY.get().create(level);
            if (key != null) {
                key.setLetter('Z');
                key.moveTo(Z_KEY.x, Z_KEY.y, Z_KEY.z, 0, 0);
                key.addTag(TAG + "z_key");
                level.addFreshEntity(key);
            }
        }
        // ABBI, unless she is gone.
        Vec3 abbi = new Vec3(AbyssLayout.ABBI_X, AbyssLayout.Floor.FINAL.y + 1, AbyssLayout.ABBI_Z);
        if (TheAbyss.abbi(level.getServer()) != TheAbyss.Abbi.GONE && loaded(level, abbi)) {
            List<AbbiEntity> found = level.getEntitiesOfClass(AbbiEntity.class, new AABB(abbi, abbi).inflate(12));
            for (int i = 1; i < found.size(); i++) {
                found.get(i).discard();
            }
            if (found.isEmpty()) {
                AbbiEntity her = AbyssEntities.ABBI.get().create(level);
                if (her != null) {
                    her.moveTo(abbi.x, abbi.y, abbi.z, 90, 0);
                    her.setOmoriLevel(AbyssFoeKind.ABBI.fewestLevel());
                    her.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(abbi)), MobSpawnType.STRUCTURE, null);
                    level.addFreshEntity(her);
                }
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
        List<Entity> found = level.getEntities((Entity) null, new AABB(at, at).inflate(24, 12, 24), e -> e.isAlive() && e.getTags().contains(TAG + key));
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
        for (String tag : figure.getTags()) {
            if (tag.startsWith(TAG)) {
                String key = tag.substring(TAG.length());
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
            if (g == null) {
                return;
            }
            g.setOmoriLevel(glitch.fewestLevel + level.random.nextInt(glitch.mostLevel - glitch.fewestLevel + 1));
            mob = g;
        } catch (IllegalArgumentException notGlitch) {
            SomethingMob s = SomethingEntities.type(SomethingKind.valueOf(kind.toUpperCase(Locale.ROOT))).create(level);
            if (s == null) {
                return;
            }
            s.setOmoriLevel(FEWEST + level.random.nextInt(MOST - FEWEST + 1));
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
        mob.addTag(TAG + key);
        level.addFreshEntity(mob);
    }
}
