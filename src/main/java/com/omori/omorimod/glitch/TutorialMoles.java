package com.omori.omorimod.glitch;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.headspace.ForestSegments;
import com.omori.omorimod.headspace.ForestStory;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsWorld;
import net.minecraft.core.BlockPos;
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
 * The crops' three LOST SPROUT MOLES of OMORI's (map 95, where OMORI's first fights teach the emotions): an ANGRY one by
 * the way in, a HAPPY one twirling over the flowers, a SAD one further down. There with the crops (their segment back,
 * ForestSegments; once a player comes near), where OMORI's were; each one stays until it is beaten (never gone by
 * itself, never two of one) and gives three times what a mole gives (CLAMS, EXP). Beaten, not again until the crops
 * come anew (unlocked again after they were locked: back).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class TutorialMoles {

    /** The crops (PATH TO BASIL I). */
    public static final int MAP = 95;
    /** How many times a mole's CLAMS and EXP each gives. */
    public static final int TIMES = 3;
    /** On each of them (its entity data): which one it is. */
    private static final String TAG = OmoriMod.MOD_ID + ":tutorial_mole";
    /** How near (blocks) a player must come to where one is for it to be there. */
    private static final double NEAR = 48;

    /** One of them: its emotion, its tile (OMORI's event's). */
    public record Mole(String id, Emotion emotion, int tx, int ty) {
    }

    public static final List<Mole> MOLES = List.of(new Mole("angry", Emotion.ANGRY, 13, 24), new Mole("happy", Emotion.HAPPY, 40, 40),
            new Mole("sad", Emotion.SAD, 25, 68));

    private TutorialMoles() {
    }

    /** Where one is: its tile's middle, on the ground. */
    public static Vec3 spot(Mole mole) {
        HsWorld.Placement at = HsWorld.placement(MAP);
        return new Vec3(at.blockX(mole.tx()) + 1, at.y() + 1 + 2 * Headspace.map(MAP).level(mole.tx(), mole.ty()), at.blockZ(mole.ty()) + 1);
    }

    /** Which one an entity is, or null. */
    @Nullable
    public static Mole of(Entity entity) {
        String id = entity.getPersistentData().getString(TAG);
        for (Mole mole : MOLES) {
            if (mole.id().equals(id)) return mole;
        }
        return null;
    }

    public static boolean beaten(MinecraftServer server, Mole mole) {
        return data(server).beaten.contains(mole.id());
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Headspace.levelOf(MAP) || level.getGameTime() % 20 != 0
                || level.getDifficulty() == Difficulty.PEACEFUL || !ForestSegments.open(level.getServer(), MAP)) {
            return;
        }
        Data d = data(level.getServer());
        for (Mole mole : MOLES) {
            if (d.beaten.contains(mole.id())) continue;
            Vec3 at = spot(mole);
            ServerPlayer near = null;
            for (ServerPlayer player : level.players()) {
                if (!player.isSpectator() && Math.hypot(player.getX() - at.x, player.getZ() - at.z) < NEAR) near = player;
            }
            // (Not while the crops are coming back before someone's eyes, nor in anyone's scene.)
            if (near == null || ForestStory.busy(near) || !level.areEntitiesLoaded(ChunkPos.asLong(BlockPos.containing(at)))) continue;
            UUID alive = d.alive.get(mole.id());
            if (alive != null && level.getEntity(alive) != null) continue;
            // (None there yet, or it is gone: Minecraft's peaceful, wandered off out of the world loaded... One there
            // again; an older one found later goes, onJoin.)
            int of = com.omori.omorimod.foe.book.FoeRules.of(GlitchKind.SPROUT_MOLE).level(com.omori.omorimod.foe.book.FoePlace.FIRST_ONES, level.getRandom());
            GlitchSpawner.spawn(level, GlitchKind.SPROUT_MOLE, at.x, (int) at.y, at.z, of, level.getRandom(), glitch -> {
                glitch.setData(ModAttachments.EMOTION, mole.emotion());
                glitch.setRewardTimes(TIMES);
                glitch.setPersistenceRequired();
                glitch.getPersistentData().putString(TAG, mole.id());
                d.alive.put(mole.id(), glitch.getUUID());
                d.setDirty();
            });
        }
    }

    /** Never two of one, nor one beaten back: one not the one there now doesn't come into the world. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Mole mole = of(event.getEntity());
        if (mole == null) return;
        Data d = data(level.getServer());
        if (d.beaten.contains(mole.id()) || !event.getEntity().getUUID().equals(d.alive.get(mole.id()))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getEntity().level() instanceof ServerLevel level)) return;
        Mole mole = of(event.getEntity());
        if (mole == null) return;
        Data d = data(level.getServer());
        d.beaten.add(mole.id());
        d.alive.remove(mole.id());
        d.setDirty();
    }

    /** The crops there anew (ForestSegments, one of these maps theirs): the beaten ones back too. */
    public static void back(MinecraftServer server, int[] maps) {
        Data d = data(server);
        if (java.util.Arrays.stream(maps).anyMatch(m -> m == MAP) && !d.beaten.isEmpty()) {
            d.beaten.clear();
            d.setDirty();
        }
    }

    /** All three there again, none beaten (tests): the ones there now gone. */
    public static void resetForTests(MinecraftServer server) {
        Data d = data(server);
        d.beaten.clear();
        d.alive.clear();
        d.setDirty();
        ServerLevel level = server.getLevel(Headspace.levelOf(MAP));
        if (level != null) {
            for (Entity entity : level.getAllEntities()) {
                if (of(entity) != null) entity.discard();
            }
        }
    }

    private static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load, null), "omori_tutorial_moles");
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
