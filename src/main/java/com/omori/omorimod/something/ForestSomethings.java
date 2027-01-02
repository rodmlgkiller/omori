package com.omori.omorimod.something;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.foe.book.FoePlace;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.FoeStat;
import com.omori.omorimod.foe.book.SomethingSheets;
import com.omori.omorimod.glitch.GlitchKind;
import com.omori.omorimod.headspace.ForestSegments;
import com.omori.omorimod.headspace.ForestStory;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * PYREFLY FOREST's common SOMETHINGS: the six "???" of BLACK SPACE, here and there along the way (where OMORI's enemies
 * were, where it had some), as the crops' LOST SPROUT MOLES (glitch/TutorialMoles): each there from when a player comes
 * near, staying until it is beaten, never two of one nor back again until PYREFLY FOREST comes anew (ForestSegments). Of
 * the level of where they are (those of the forest's own enemies, stronger the further in), and beaten they give what they
 * don't in BLACK SPACE: three times what a POTTED PLANT gives.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class ForestSomethings {

    /** How many times a POTTED PLANT's EXP and CLAMS each gives. */
    public static final int TIMES = 3;
    /**
     * How many times their kind's HEART at their level they have (theirs in BLACK SPACE: 2 or 3 hits of an OMORI of their
     * level; here 10 to 15); the most HEART one of their hits takes (theirs: 29% to 46% of it; here a tenth, at most).
     */
    public static final float HEART_TIMES = 5, SHARE_MOST = 0.10F;
    private static final String TAG = OmoriMod.MOD_ID + ":forest_something";
    /** How near (blocks) a player must come to where one is for it to be there. */
    private static final double NEAR = 48;
    /** What they give, times {@link #TIMES}: a POTTED PLANT's (they feel nothing: its NEUTRAL one's). */
    private static final int[] GIVES = GlitchKind.POTTED_PLANT.gives(Emotion.NEUTRAL, GlitchKind.POTTED_PLANT.fewestLevel());

    /** One of them: its name here, its kind, its map and tile, its OMORI level. */
    public record Spot(String id, SomethingKind kind, int map, int tx, int ty, int level) {
    }

    public static final List<Spot> SPOTS = List.of(
            new Spot("salli_153", SomethingKind.SALLI, 153, 20, 18, 11),
            new Spot("lilli_153", SomethingKind.LILLI, 153, 37, 6, 11),
            new Spot("dorothi_154", SomethingKind.DOROTHI, 154, 15, 6, 12),
            new Spot("nanci_154", SomethingKind.NANCI, 154, 20, 14, 12),
            new Spot("merci_155", SomethingKind.MERCI, 155, 13, 18, 13),
            new Spot("cindi_156", SomethingKind.CINDI, 156, 7, 14, 14),
            new Spot("salli_156", SomethingKind.SALLI, 156, 10, 6, 14),
            new Spot("lilli_157", SomethingKind.LILLI, 157, 14, 18, 14),
            new Spot("dorothi_158", SomethingKind.DOROTHI, 158, 7, 3, 15),
            new Spot("nanci_159", SomethingKind.NANCI, 159, 12, 12, 16),
            new Spot("merci_160", SomethingKind.MERCI, 160, 4, 7, 16),
            new Spot("cindi_160", SomethingKind.CINDI, 160, 19, 11, 16));

    private ForestSomethings() {
    }

    /** {the fewest, the most}: the levels those of that kind are of, as they come (foe/book/SomethingSheets). */
    public static int[] levels(SomethingKind kind) {
        java.util.IntSummaryStatistics its = SPOTS.stream().filter(spot -> spot.kind() == kind).mapToInt(Spot::level).summaryStatistics();
        return new int[]{its.getMin(), its.getMax()};
    }

    /** {EXP, CLAMS}: what each gives, {@link #TIMES} times. */
    public static int[] gives() {
        return GIVES.clone();
    }

    /** Where one is: its tile's middle, on the ground. */
    public static Vec3 spot(Spot spot) {
        HsWorld.Placement at = HsWorld.placement(spot.map());
        return new Vec3(at.blockX(spot.tx()) + 1, at.y() + 1 + 2 * Headspace.map(spot.map()).level(spot.tx(), spot.ty()), at.blockZ(spot.ty()) + 1);
    }

    /** Which one an entity is, or null. */
    @Nullable
    public static Spot of(Entity entity) {
        String id = entity.getPersistentData().getString(TAG);
        for (Spot spot : SPOTS) {
            if (spot.id().equals(id)) return spot;
        }
        return null;
    }

    public static boolean beaten(MinecraftServer server, Spot spot) {
        return data(server).beaten.contains(spot.id());
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Headspace.LEVEL || level.getGameTime() % 20 != 7
                || level.getDifficulty() == Difficulty.PEACEFUL || !ForestSegments.open(level.getServer(), SPOTS.get(0).map())) {
            return;
        }
        Data d = data(level.getServer());
        for (Spot spot : SPOTS) {
            // (One beaten, or that never comes out, as set.)
            if (d.beaten.contains(spot.id()) || FoeRules.of(spot.kind()).times(FoeStat.OFTEN) <= 0) continue;
            Vec3 at = spot(spot);
            ServerPlayer near = null;
            for (ServerPlayer player : level.players()) {
                if (!player.isSpectator() && Math.hypot(player.getX() - at.x, player.getZ() - at.z) < NEAR) near = player;
            }
            // (Not while the forest is coming back before someone's eyes, nor in anyone's scene.)
            if (near == null || ForestStory.busy(near) || !level.areEntitiesLoaded(ChunkPos.asLong(BlockPos.containing(at)))) continue;
            UUID alive = d.alive.get(spot.id());
            if (alive != null && level.getEntity(alive) != null) continue;
            // (None there yet, or it is gone, its chunk not loaded: one there again; the older one found later goes, onJoin.)
            place(level, spot, d);
        }
    }

    private static void place(ServerLevel level, Spot spot, Data d) {
        SomethingMob something = SomethingEntities.type(spot.kind()).create(level);
        if (something == null) {
            return;
        }
        Vec3 at = spot(spot);
        BlockPos pos = BlockPos.containing(at);
        if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
            // (Its map not laid out yet.)
            return;
        }
        something.moveTo(at.x, at.y, at.z, level.getRandom().nextFloat() * 360, 0);
        tougher(something);
        something.setOmoriLevel(SomethingSheets.level(spot.kind(), FoePlace.PYREFLY_FOREST, spot.level()));
        something.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.NATURAL, null);
        something.setGives(GIVES[0], GIVES[1]);
        something.setRewardTimes(TIMES);
        something.setPersistenceRequired();
        something.getPersistentData().putString(TAG, spot.id());
        d.alive.put(spot.id(), something.getUUID());
        d.setDirty();
        level.addFreshEntity(something);
    }

    /** Five times their HEART, none of their hits taking more than a tenth of anyone's (the user's: see HEART_TIMES). */
    private static void tougher(com.omori.omorimod.foe.OmoriFoe something) {
        if (something.heartTimes() != HEART_TIMES || something.shareMost() != SHARE_MOST) {
            something.setHeartTimes(HEART_TIMES);
            something.setShareMost(SHARE_MOST);
        }
    }

    /**
     * Never two of one, nor one beaten back: one not the one there now doesn't come into the world. (One there from before
     * they were tougher: as they are now.)
     */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Spot spot = of(event.getEntity());
        if (spot == null) return;
        Data d = data(level.getServer());
        if (d.beaten.contains(spot.id()) || !event.getEntity().getUUID().equals(d.alive.get(spot.id()))) {
            event.setCanceled(true);
        } else if (event.getEntity() instanceof com.omori.omorimod.foe.OmoriFoe foe) {
            tougher(foe);
        }
    }

    /** No hit of theirs (of any OMORI enemy with a most: OmoriFoe#setShareMost) takes more than its most of HEART. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Pre event) {
        com.omori.omorimod.foe.OmoriFoe.capHit(event);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getEntity().level() instanceof ServerLevel level)) return;
        Spot spot = of(event.getEntity());
        if (spot == null) return;
        Data d = data(level.getServer());
        d.beaten.add(spot.id());
        d.alive.remove(spot.id());
        d.setDirty();
    }

    /** PYREFLY FOREST there anew (ForestSegments, one of these maps theirs): the beaten ones back too. */
    public static void back(MinecraftServer server, int[] maps) {
        Data d = data(server);
        if (java.util.Arrays.stream(maps).anyMatch(m -> m == SPOTS.get(0).map()) && !d.beaten.isEmpty()) {
            d.beaten.clear();
            d.setDirty();
        }
    }

    /** All of them there again, none beaten (tests): the ones there now gone. */
    public static void resetForTests(MinecraftServer server) {
        Data d = data(server);
        d.beaten.clear();
        d.alive.clear();
        d.setDirty();
        ServerLevel level = server.getLevel(Headspace.LEVEL);
        if (level != null) {
            // (Those to go found first: not going while they are gone through.)
            List<Entity> going = new java.util.ArrayList<>();
            for (Entity entity : level.getAllEntities()) {
                if (entity != null && of(entity) != null) going.add(entity);
            }
            going.forEach(Entity::discard);
        }
    }

    private static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load, null), "omori_forest_somethings");
    }

    static final class Data extends SavedData {
        /** The one of each there now. */
        final Map<String, UUID> alive = new HashMap<>();
        final Set<String> beaten = new HashSet<>();

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data d = new Data();
            CompoundTag alive = tag.getCompound("Alive");
            for (String id : alive.getAllKeys()) d.alive.put(id, alive.getUUID(id));
            ListTag list = tag.getList("Beaten", Tag.TAG_STRING);
            for (int i = 0; i < list.size(); i++) d.beaten.add(list.getString(i));
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            CompoundTag alive = new CompoundTag();
            this.alive.forEach(alive::putUUID);
            tag.put("Alive", alive);
            ListTag list = new ListTag();
            for (String s : beaten) list.add(StringTag.valueOf(s));
            tag.put("Beaten", list);
            return tag;
        }
    }
}
