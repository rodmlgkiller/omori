package com.omori.omorimod.glitch;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.foe.book.FoePlace;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.headspace.ForestSegments;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.MariEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import javax.annotation.Nullable;

/**
 * The glitches come out in the Vast Forest by its segments (ForestSegments), each with its OMORI enemies (OMORI's maps'
 * encounters there): LOST SPROUT MOLES on the way to BASIL's (the crops, PATH TO BASIL), DUST BUNNIES at the OLD SHOE,
 * FOREST BUNNIES and moles in PINWHEEL FOREST (more bunnies by the pinwheels, more moles on the coasts by the bridges, as
 * many of each on the way to the train station), BUG BUNNIES and POTTED PLANTS in PYREFLY FOREST, GHOST BUNNIES in LOST
 * FOREST (the others come in places of OMORI's not here: only from spawn eggs and /summon). None at the stump, the
 * playground ("Mari?"'s), the beach, the long ladder or PYREFLY FOREST's way in, as in OMORI; nor close to "Mari?". A few
 * at most round each player (GlitchConfig), out of sight a little way off; off for now (only spawn eggs and /summon). Each
 * of the OMORI level it would be met at there (PYREFLY FOREST's moles: the stronger ones).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class GlitchSpawner {

    private static final GlitchKind[] NONE = {};
    private static final GlitchKind[] MOLES = {GlitchKind.SPROUT_MOLE};
    /** The pinwheels and KITE KID's: twice as many bunnies as moles. */
    private static final GlitchKind[] PINWHEEL = {GlitchKind.FOREST_BUNNY, GlitchKind.FOREST_BUNNY, GlitchKind.SPROUT_MOLE};
    /** The coasts by the bridges: twice as many moles as bunnies. */
    private static final GlitchKind[] COASTS = {GlitchKind.SPROUT_MOLE, GlitchKind.SPROUT_MOLE, GlitchKind.FOREST_BUNNY};
    /** PINWHEEL FOREST WEST and the train station's: as many of each. */
    private static final GlitchKind[] TRAIN = {GlitchKind.FOREST_BUNNY, GlitchKind.SPROUT_MOLE};
    private static final GlitchKind[] OLD_SHOE = {GlitchKind.DUST_BUNNY, GlitchKind.DUST_BUNNY, GlitchKind.DUST_BUNNY, GlitchKind.FOREST_BUNNY};
    private static final GlitchKind[] PYREFLY = {GlitchKind.BUG_BUNNY, GlitchKind.BUG_BUNNY, GlitchKind.BUG_BUNNY, GlitchKind.POTTED_PLANT,
            GlitchKind.POTTED_PLANT, GlitchKind.SPROUT_MOLE};
    private static final GlitchKind[] LOST_FOREST = {GlitchKind.GHOST_BUNNY};
    private static final GlitchKind[] LADDER_RIFT = {GlitchKind.GINGERDEAD_MAN};
    /** The sea's rifts' (rift/SeaRift): the DEEP WELL's (as DeepWellSpawner picks them). */
    private static final GlitchKind[] SEA_RIFT = {GlitchKind.MUSSEL, GlitchKind.SHARK_FIN, GlitchKind.FISH_BUNNY, GlitchKind.REVERSE_MERMAID};
    /** PYREFLY FOREST's way in (left of the stump): none there in OMORI. */
    private static final int PYREFLY_WAY_IN = 152;
    /** From TO LOST FOREST on, the PYREFLY segment's maps are the LOST FOREST's. */
    private static final int LOST_FOREST_FROM = 161;
    /** PATH TO BASIL (II), the moles' way to the OLD SHOE. */
    private static final int PATH_TO_BASIL = 96;

    private GlitchSpawner() {
    }

    /** Which glitches come in a map of the Vast Forest, by its segment (as many of one as it is listed). */
    public static GlitchKind[] at(int map) {
        ForestSegments.Segment segment = ForestSegments.of(map);
        if (segment == null) {
            // The stump and the playground (and anything not of the Vast Forest).
            return NONE;
        }
        return switch (segment) {
            case BEACH, LADDER -> NONE;
            case CROPS -> MOLES;
            case BASIL -> map == PATH_TO_BASIL ? MOLES : OLD_SHOE;
            case WINDMILLS -> PINWHEEL;
            case BRIDGES -> COASTS;
            case TRAIN -> TRAIN;
            case PYREFLY -> map == PYREFLY_WAY_IN ? NONE : map >= LOST_FOREST_FROM ? LOST_FOREST : PYREFLY;
        };
    }

    /**
     * Which glitches come out of a GLITCH RIFT of a map: those of the map; the long ladder's, where none come in the forest
     * itself, GINGERDEAD MEN (between the pinwheels' and PYREFLY FOREST's, and otherwise met nowhere); the beach's, the
     * DEEP WELL's.
     */
    public static GlitchKind[] ofRift(int map) {
        ForestSegments.Segment segment = ForestSegments.of(map);
        return segment == ForestSegments.Segment.LADDER ? LADDER_RIFT : segment == ForestSegments.Segment.BEACH ? SEA_RIFT : at(map);
    }

    /** The highest OMORI level of the glitches out of a GLITCH RIFT of a map (0: none). */
    public static int mostLevelOfRift(int map) {
        return switch (ForestSegments.of(map)) {
            case LADDER -> FoeRules.of(GlitchKind.GINGERDEAD_MAN).levels(FoePlace.LADDER_RIFTS)[1];
            case BEACH -> FoeRules.of(GlitchKind.SHARK_FIN).levels(FoePlace.SEA_RIFTS)[1];
            case null, default -> mostLevelAt(map);
        };
    }

    /** Which of the places the glitches are met in a map of the Vast Forest is (their levels: foe/book/GlitchSheets). */
    public static FoePlace placeOf(int map) {
        return switch (ForestSegments.of(map)) {
            case LADDER -> FoePlace.LADDER_RIFTS;
            case BEACH -> FoePlace.SEA_RIFTS;
            case BASIL -> map == PATH_TO_BASIL ? FoePlace.VAST_FOREST : FoePlace.OLD_SHOE;
            case PYREFLY -> map >= LOST_FOREST_FROM ? FoePlace.LOST_FOREST : FoePlace.PYREFLY_FOREST;
            case null, default -> FoePlace.VAST_FOREST;
        };
    }

    /** The OMORI level of a glitch of a kind met in a map: its kind's, but PYREFLY FOREST's moles PYREFLY FOREST's; or as set. */
    public static int levelAt(GlitchKind kind, int map, RandomSource random) {
        return FoeRules.of(kind).level(placeOf(map), random);
    }

    /** The highest OMORI level of the glitches met in a map (0: none there). */
    public static int mostLevelAt(int map) {
        int most = 0;
        for (GlitchKind kind : at(map)) {
            most = Math.max(most, FoeRules.of(kind).levels(placeOf(map))[1]);
        }
        return most;
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !Headspace.isIn(level) || level.getGameTime() % 20 != 0
                || !GlitchConfig.spawn() || level.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }
        RandomSource random = level.getRandom();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || random.nextInt(GlitchConfig.everySeconds()) != 0) {
                continue;
            }
            int room = GlitchConfig.mostAround() - level.getEntitiesOfClass(GlitchMob.class, player.getBoundingBox().inflate(40)).size();
            if (room <= 0) {
                continue;
            }
            // (One of them; more or none, as often as they are set to come out: never more about than there may be.)
            for (int n = Math.min(room, FoeRules.coming(at(Headspace.mapAt(player.getX(), player.getY(), player.getZ())), random)); n > 0; n--) {
                spawnNear(level, player, random);
            }
        }
    }

    /** One glitch a little way off a player, of what comes in the map there; null if nowhere fit. */
    @Nullable
    public static GlitchMob spawnNear(ServerLevel level, ServerPlayer player, RandomSource random) {
        for (int i = 0; i < 8; i++) {
            float angle = random.nextFloat() * Mth.TWO_PI, distance = 12 + random.nextFloat() * 14;
            double x = player.getX() + Mth.cos(angle) * distance, z = player.getZ() + Mth.sin(angle) * distance;
            GlitchKind[] kinds = at(Headspace.mapAt(x, player.getY(), z));
            if (kinds.length == 0 || !level.getEntitiesOfClass(MariEntity.class, new AABB(x - 24, player.getY() - 16, z - 24, x + 24, player.getY() + 16, z + 24)).isEmpty()) {
                continue;
            }
            int map = Headspace.mapAt(x, player.getY(), z);
            GlitchKind kind = FoeRules.which(kinds, random);
            GlitchMob glitch = kind == null ? null : spawn(level, kind, x, player.getBlockY(), z, levelAt(kind, map, random), random);
            if (glitch != null) {
                return glitch;
            }
        }
        return null;
    }

    /** A glitch of a kind standing on the ground about (x, z), from a few blocks over y down; null if there is none. */
    @Nullable
    public static GlitchMob spawn(ServerLevel level, GlitchKind kind, double x, int y, double z, int omoriLevel, RandomSource random) {
        return spawn(level, kind, x, y, z, omoriLevel, random, null);
    }

    /** The same, made what it is to be ({@code before}) before it comes into the world. */
    @Nullable
    public static GlitchMob spawn(ServerLevel level, GlitchKind kind, double x, int y, double z, int omoriLevel, RandomSource random,
                                  @Nullable java.util.function.Consumer<GlitchMob> before) {
        GlitchMob glitch = GlitchEntities.type(kind).create(level);
        if (glitch == null) {
            return null;
        }
        x = Mth.floor(x) + 0.5;
        z = Mth.floor(z) + 0.5;
        for (int at = y + 6; at > y - 12; at--) {
            BlockPos pos = BlockPos.containing(x, at, z);
            glitch.moveTo(x, at, z, random.nextFloat() * 360, 0);
            if (level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP) && level.noCollision(glitch)
                    && !level.containsAnyLiquid(glitch.getBoundingBox())) {
                if (kind == GlitchKind.GHOST_BUNNY) {
                    glitch.moveTo(x, at + 1, z, glitch.getYRot(), 0);
                }
                if (omoriLevel > 0) {
                    glitch.setOmoriLevel(omoriLevel);
                }
                glitch.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.NATURAL, null);
                if (before != null) {
                    before.accept(glitch);
                }
                level.addFreshEntity(glitch);
                return glitch;
            }
        }
        return null;
    }
}
