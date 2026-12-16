package com.omori.omorimod.hangman;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.GlitchBridge;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.headspace.MariShop;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The word's last six KEYS, each where the user put it (2026-12-16):
 * <pre>
 *   L  inside every ocean monument, by the gold at its heart
 *   C  in every pillager outpost, at the top of its tower
 *   O  where the playground's MAILBOX stood, once "Mari?" has taken it (headspace/MariShop)
 *   M  where a frog last died at an OMORI's hands: one in the whole world, there from then on until another dies
 *   A  as in OMORI: on the way south of the stump (map 89's BLACKLETTER event)
 *   K  behind an OMORI on the glitched bridge, once DADDY LONGLEGS has been talked to there (headspace/DaddyLongLegs)
 * </pre>
 * Each is a KEY as any other: seen and picked up once by each OMORI, there for the others.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class HiddenKeys {

    private static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();
    /** OMORI's KEY A: the stump's map, its event's tile. */
    public static final int A_MAP = 89, A_X = 10, A_Y = 24;
    /** The frogs' KEY's own mark: only the last one is left (one saved where nobody was when it moved is not let back in). */
    private static final String FROG = "omori_frog_key";
    /** How far behind OMORI the KEY K comes (blocks); how far round it another K is the same. */
    private static final double BEHIND = 2, SAME = 48;
    private static final DustParticleOptions BLACK = new DustParticleOptions(new Vector3f(0, 0, 0), 1.6F);

    /** The structures come into the world (their first chunk loaded) with no KEY yet: which, and the chunk they start in. */
    private record Place(ResourceKey<Level> level, ResourceKey<Structure> structure, ChunkPos chunk) {
        String id() {
            return level.location() + " " + structure.location() + " " + chunk.x + " " + chunk.z;
        }
    }

    private static final Map<Place, StructureStart> WAITING = new LinkedHashMap<>();

    private HiddenKeys() {
    }

    // ---------------------------------------------------------------- the forest's: A and O

    /** Where the KEY A lies. */
    public static Vec3 a() {
        return tile(A_MAP, A_X, A_Y);
    }

    /** Where the KEY O lies: in the MAILBOX's place. */
    public static Vec3 o() {
        return tile(Headspace.PLAYGROUND, Headspace.MAILBOX_X, Headspace.MAILBOX_Y);
    }

    private static Vec3 tile(int map, int tx, int ty) {
        HsWorld.Placement at = HsWorld.placement(map);
        return new Vec3(at.blockX(tx) + 1, at.y() + 1 + 2 * Headspace.map(map).level(tx, ty), at.blockZ(ty) + 1);
    }

    /** That KEY at its place (or not there), put right if it isn't so; only with someone about. */
    private static void keep(ServerLevel level, char letter, Vec3 at, boolean there) {
        if (level.players().stream().noneMatch(p -> p.distanceToSqr(at) < 96 * 96) || !loaded(level, at)) {
            return;
        }
        List<KeyEntity> keys = keys(level, letter, at, 1);
        if (there && keys.isEmpty()) {
            set(level, letter, at);
        } else if (!there) {
            keys.forEach(KeyEntity::discard);
        }
    }

    // ---------------------------------------------------------------- the bridge's: K

    /**
     * The KEY K behind an OMORI who is where DADDY LONGLEGS is first talked to, his last words there over; and behind any
     * that comes there later (he is gone by then): unless it has it, or one lies there already.
     */
    public static void behindOnTheBridge(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        if (Hangman.get(player).has('K') || !JuiceUtil.isOmori(player) || !keys(level, 'K', GlitchBridge.deck(GlitchBridge.LENGTH), SAME).isEmpty()) {
            return;
        }
        // On the deck, whichever way OMORI looks: not in its walls, nor past its broken end.
        Vec3 end = GlitchBridge.deck(GlitchBridge.LENGTH - 1), back = Vec3.directionFromRotation(0, player.getYRot()).scale(-BEHIND);
        Vec3 at = onDeck(player.getX() + back.x, player.getZ() + back.z, end);
        if (Math.hypot(at.x - player.getX(), at.z - player.getZ()) < 1.2) {
            at = onDeck(player.getX(), player.getZ() + BEHIND, end);
        }
        set(level, 'K', at);
        level.playSound(null, at.x, at.y + 0.5, at.z, ModSounds.MIRROR_GHOST.get(), SoundSource.NEUTRAL, 0.8F, 1.2F);
    }

    private static Vec3 onDeck(double x, double z, Vec3 end) {
        double half = (GlitchBridge.DECK_X1 - GlitchBridge.DECK_X0) / 2.0 + 0.4;
        return new Vec3(Mth.clamp(x, end.x - half, end.x + half), end.y, Math.max(z, end.z));
    }

    // ---------------------------------------------------------------- the frogs': M

    /** A frog dead by an OMORI (its blow, or what it was dying of since): the KEY M there, out of black bits; no longer where it was. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Frog frog) || !(frog.level() instanceof ServerLevel level)) {
            return;
        }
        ServerPlayer by = event.getSource().getEntity() instanceof ServerPlayer p ? p : frog.getKillCredit() instanceof ServerPlayer p ? p : null;
        if (by == null || !JuiceUtil.isOmori(by)) {
            return;
        }
        Data data = data(level.getServer());
        KeyEntity key = key(level, 'M', ground(level, frog.position()));
        if (key == null) {
            return;
        }
        for (ServerLevel l : level.getServer().getAllLevels()) {
            if (data.frogKey != null && l.getEntity(data.frogKey) instanceof KeyEntity old) {
                puff(l, old.position(), 12);
                old.discard();
            }
        }
        key.addTag(FROG);
        data.frogKey = key.getUUID();
        data.setDirty();
        level.addFreshEntity(key);
        puff(level, key.position(), 40);
        level.playSound(null, key.getX(), key.getY() + 0.5, key.getZ(), ModSounds.MIRROR_GHOST.get(), SoundSource.NEUTRAL, 1, 0.8F);
    }

    /** Black bits out of where a KEY is. */
    private static void puff(ServerLevel level, Vec3 at, int count) {
        level.sendParticles(BLACK, at.x, at.y + 0.5, at.z, count, 0.3, 0.35, 0.3, 0);
        level.sendParticles(ParticleTypes.SQUID_INK, at.x, at.y + 0.4, at.z, count / 2, 0.1, 0.2, 0.1, 0.08);
    }

    /** The ground under a place, if it is near (a frog killed as it leapt). */
    private static Vec3 ground(ServerLevel level, Vec3 at) {
        BlockPos.MutableBlockPos pos = BlockPos.containing(at).mutable();
        for (int i = 0; i < 8; i++, pos.move(0, -1, 0)) {
            var shape = level.getBlockState(pos).getCollisionShape(level, pos);
            if (!shape.isEmpty() && pos.getY() + shape.max(net.minecraft.core.Direction.Axis.Y) <= at.y + 0.01) {
                return new Vec3(at.x, pos.getY() + shape.max(net.minecraft.core.Direction.Axis.Y), at.z);
            }
            if (!level.getFluidState(pos).isEmpty()) {
                break;
            }
        }
        return at;
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel level && event.getEntity() instanceof KeyEntity key && key.getTags().contains(FROG)
                && !key.getUUID().equals(data(level.getServer()).frogKey)) {
            event.setCanceled(true);
        }
    }

    // ---------------------------------------------------------------- the structures': L and C

    private static final Map<ResourceKey<Structure>, Character> STRUCTURES = Map.of(BuiltinStructures.OCEAN_MONUMENT, 'L', BuiltinStructures.PILLAGER_OUTPOST, 'C');

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level) {
            look(level, event.getChunk());
        }
    }

    /** Gone again: it comes back with its chunk. */
    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            WAITING.keySet().removeIf(p -> p.level() == level.dimension() && p.chunk().equals(event.getChunk().getPos()));
        }
    }

    /** Whether one of those structures starts in that chunk: its KEY to be put in it (once ever), when all of it is loaded. */
    private static void look(ServerLevel level, ChunkAccess chunk) {
        if (chunk.getAllStarts().isEmpty()) {
            return;
        }
        var registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        chunk.getAllStarts().forEach((structure, start) -> {
            ResourceKey<Structure> key = registry.getResourceKey(structure).orElse(null);
            if (key != null && STRUCTURES.containsKey(key) && start.isValid()) {
                WAITING.put(new Place(level.dimension(), key, chunk.getPos()), start);
            }
        });
    }

    private static void place(MinecraftServer server) {
        if (WAITING.isEmpty()) {
            return;
        }
        Data data = data(server);
        for (Iterator<Map.Entry<Place, StructureStart>> it = WAITING.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Place, StructureStart> e = it.next();
            Place place = e.getKey();
            ServerLevel level = server.getLevel(place.level());
            if (level == null || data.placed.contains(place.id())) {
                it.remove();
                continue;
            }
            char letter = STRUCTURES.get(place.structure());
            BoundingBox box = letter == 'C' ? tower(e.getValue()) : e.getValue().getBoundingBox();
            if (!loaded(level, box)) {
                continue;
            }
            it.remove();
            Vec3 at = letter == 'C' ? spot(level, box, s -> s.getBlock() instanceof ChestBlock, true) : spot(level, box, s -> s.is(Blocks.GOLD_BLOCK), false);
            if (at == null) {
                LOGGER.warn("No room for the KEY {} in {}", letter, place.id());
                continue;
            }
            set(level, letter, at);
            data.placed.add(place.id());
            data.setDirty();
        }
    }

    /** A pillager outpost's tower (its jigsaw piece), or all of it if it can't be told. */
    private static BoundingBox tower(StructureStart start) {
        for (StructurePiece piece : start.getPieces()) {
            if (piece instanceof PoolElementStructurePiece p && p.getElement().toString().contains("watchtower")) {
                return piece.getBoundingBox();
            }
        }
        return start.getBoundingBox();
    }

    /**
     * Where a KEY lies in there: under a roof, on something, nearest to what marks the place (the gold at a monument's heart,
     * the chest at a tower's top; somebody took it: the box's middle, or its highest floor).
     */
    @Nullable
    private static Vec3 spot(ServerLevel level, BoundingBox box, Predicate<BlockState> mark, boolean top) {
        Vec3 sum = Vec3.ZERO;
        int marks = 0, lowest = Integer.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            if (mark.test(level.getBlockState(p))) {
                sum = sum.add(p.getX() + 0.5, 0, p.getZ() + 0.5);
                marks++;
                lowest = Math.min(lowest, p.getY());
            }
        }
        Vec3 near = marks > 0 ? new Vec3(sum.x / marks, lowest, sum.z / marks)
                : new Vec3(box.getCenter().getX() + 0.5, top ? box.maxY() : box.getCenter().getY(), box.getCenter().getZ() + 0.5);
        BlockPos best = null;
        double least = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY() - 2, box.maxZ())) {
            // (With no mark in a tower: height counts most.)
            double dy = p.getY() - near.y, d = Mth.square(p.getX() + 0.5 - near.x) + Mth.square(p.getZ() + 0.5 - near.z) + dy * dy * (top ? 16 : 4);
            if (d < least && free(level, p) && free(level, p.above()) && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), net.minecraft.core.Direction.UP)
                    && roofed(level, p, box.maxY())) {
                least = d;
                best = p.immutable();
            }
        }
        return best == null ? null : Vec3.atBottomCenterOf(best);
    }

    private static boolean free(ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return s.isAir() || s.is(Blocks.WATER);
    }

    private static boolean roofed(ServerLevel level, BlockPos p, int top) {
        for (int y = p.getY() + 2; y <= top; y++) {
            if (!level.getBlockState(p.atY(y)).getCollisionShape(level, p.atY(y)).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- all of them

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 20 != 7) {
            return;
        }
        place(server);
        ServerLevel forest = server.getLevel(Headspace.LEVEL);
        if (forest != null && !forest.players().isEmpty()) {
            keep(forest, 'A', a(), true);
            keep(forest, 'O', o(), MariShop.mailboxTaken(server));
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        WAITING.clear();
    }

    private static List<KeyEntity> keys(ServerLevel level, char letter, Vec3 at, double round) {
        return level.getEntitiesOfClass(KeyEntity.class, new AABB(at, at).inflate(round), k -> k.letter() == letter);
    }

    @Nullable
    private static KeyEntity key(ServerLevel level, char letter, Vec3 at) {
        KeyEntity key = ModEntities.KEY.get().create(level);
        if (key != null) {
            key.setLetter(letter);
            key.moveTo(at.x, at.y, at.z, 0, 0);
        }
        return key;
    }

    private static void set(ServerLevel level, char letter, Vec3 at) {
        KeyEntity key = key(level, letter, at);
        if (key != null) {
            level.addFreshEntity(key);
        }
    }

    /** Its chunk loaded with what is in it (a KEY put there before that would be lost, or doubled). */
    private static boolean loaded(ServerLevel level, Vec3 at) {
        ChunkPos chunk = new ChunkPos(BlockPos.containing(at));
        return level.getChunkSource().getChunkNow(chunk.x, chunk.z) != null && level.areEntitiesLoaded(chunk.toLong());
    }

    private static boolean loaded(ServerLevel level, BoundingBox box) {
        for (int x = SectionPos.blockToSectionCoord(box.minX()); x <= SectionPos.blockToSectionCoord(box.maxX()); x++) {
            for (int z = SectionPos.blockToSectionCoord(box.minZ()); z <= SectionPos.blockToSectionCoord(box.maxZ()); z++) {
                if (level.getChunkSource().getChunkNow(x, z) == null || !level.areEntitiesLoaded(ChunkPos.asLong(x, z))) {
                    return false;
                }
            }
        }
        return true;
    }

    private static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load, null), "omori_hidden_keys");
    }

    /** The world's: which structures have had their KEY, which is the frogs' KEY now. */
    static final class Data extends SavedData {
        final Set<String> placed = new HashSet<>();
        @Nullable
        UUID frogKey;

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data d = new Data();
            for (Tag t : tag.getList("Placed", Tag.TAG_STRING)) {
                d.placed.add(t.getAsString());
            }
            d.frogKey = tag.hasUUID("FrogKey") ? tag.getUUID("FrogKey") : null;
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            ListTag list = new ListTag();
            placed.stream().sorted(Comparator.naturalOrder()).forEach(s -> list.add(StringTag.valueOf(s)));
            tag.put("Placed", list);
            if (frogKey != null) {
                tag.putUUID("FrogKey", frogKey);
            }
            return tag;
        }
    }
}
