package com.omori.omorimod.tvgirl;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.network.CrackPayload;
import com.omori.omorimod.network.StructureListPayload;
import com.omori.omorimod.skill.OmoriDamageTypes;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.stats.AsItComes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * STRUCTURE CRACKER (TV GIRL'S REMOTE EXECUTOR's menu of hacks), outside OMORI's own places: Minecraft's own /locate
 * structure, typed into her console (client/CrackerConsoleScreen: a structure's id or tag, as /locate takes them), run
 * without the permissions for it. {@link #JUICE} JUICE paid; the nearest of them found from where OMORI stands that its
 * list hasn't got (those cracked already passed over: the next nearest, then; {@link #RANGE} blocks away at most); OMORI
 * then glitches where it stands for {@link #TICKS} ticks, defenceless (it can't move, hit, use anything: here and
 * client/StructureCrackClient; anyone near sees and hears it). Then a roll: its chance {@link #chance} (5% less for each
 * 100 blocks the structure is away; none found near enough, none). Cracked: the structure kept in its menu's list
 * (ExecutorData.MAX_STRUCTURES at most, the oldest dropped), its name the player's to change. Not: the glitch hurts OMORI
 * ({@link #HURT} HP, exactly) and nothing is kept.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class StructureCracker {

    public static final int JUICE = 50;
    /** How long OMORI glitches, defenceless (10 s). */
    public static final int TICKS = 200;
    /** What a failed crack takes from OMORI's HEART. */
    public static final float HURT = 25;
    /** As far as it looks (blocks, across): where its chance comes to nothing. */
    public static final int RANGE = 2000;
    private static final Vector3f PINK = new Vector3f(1, 0.43F, 0.78F), CYAN = new Vector3f(0.17F, 0.96F, 1);
    private static final Map<UUID, Crack> CRACKING = new HashMap<>();
    /** For tests: how the roll goes (null: rolled). */
    @Nullable
    public static Boolean rollForTests;

    /** What the search found: which structure, where, how far from OMORI (blocks, across). */
    public record Found(ResourceLocation id, BlockPos pos, double distance) {
    }

    /** What the search came to: what it found (null: none near enough), how many nearer ones it passed over, cracked already. */
    public record Search(@Nullable Found found, int skipped) {
    }

    /**
     * Where one of them may start: its chunk, the placement it would come by (as worldgen places them), which of them could
     * start there by it, where /locate would put it, how far that is from OMORI (blocks, across).
     */
    private record Spot(ChunkPos chunk, StructurePlacement placement, Set<Holder<Structure>> holders, BlockPos at, double distance) {

        /** Whether it's that one, cracked already (where it starts, the structure's one of those that could). */
        boolean is(CrackedStructure cracked) {
            return cracked.pos().getX() == at.getX() && cracked.pos().getZ() == at.getZ()
                    && holders.stream().anyMatch(holder -> holder.is(cracked.id()));
        }
    }

    /** A crack going on: what was typed, what was found (null: nothing near enough), its chance, when it ends. */
    private record Crack(String query, @Nullable Found found, double chance, long until, ResourceKey<Level> dimension) {
    }

    private StructureCracker() {
    }

    /** The chance a crack works for a structure that far away (blocks): 100%, 5% less for each 100 blocks; never below 0. */
    public static double chance(double distance) {
        return Mth.clamp(1 - 0.05 * distance / 100, 0, 1);
    }

    /** Whether the player is glitching now, cracking (defenceless). */
    public static boolean cracking(Player player) {
        return CRACKING.containsKey(player.getUUID());
    }

    /**
     * The structures a query stands for, as /locate structure takes them: an id ("minecraft:village_plains", or
     * "village_plains") or a tag ("#minecraft:village"); null: no such structure.
     */
    @Nullable
    public static HolderSet<Structure> holders(Level level, String query) {
        Registry<Structure> registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        if (query.startsWith("#")) {
            ResourceLocation tag = ResourceLocation.tryParse(query.substring(1));
            return tag == null ? null : registry.getTag(TagKey.create(Registries.STRUCTURE, tag)).orElse(null);
        }
        ResourceLocation id = ResourceLocation.tryParse(query);
        return id == null ? null : registry.getHolder(ResourceKey.create(Registries.STRUCTURE, id))
                .<HolderSet<Structure>>map(holder -> HolderSet.direct(holder)).orElse(null);
    }

    /**
     * The nearest of them from where the player stands that its list hasn't got ({@link #RANGE} blocks away at most): those
     * cracked already in this dimension passed over, the next nearest found instead. Vanilla /locate structure's search,
     * made exact: every chunk one of them may start in (by their placements, worked out as worldgen does) taken nearest
     * first, until one of them is there (its structure starts kept, else its chunk's, generated that far: as /locate checks).
     */
    public static Search locate(ServerPlayer player, HolderSet<Structure> holders) {
        ServerLevel level = player.serverLevel();
        BlockPos from = player.blockPosition();
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        Map<StructurePlacement, Set<Holder<Structure>>> placements = new LinkedHashMap<>();
        for (Holder<Structure> holder : holders) {
            for (StructurePlacement placement : state.getPlacementsForStructure(holder)) {
                placements.computeIfAbsent(placement, p -> new LinkedHashSet<>()).add(holder);
            }
        }
        List<Spot> spots = new ArrayList<>();
        placements.forEach((placement, those) -> {
            if (placement instanceof ConcentricRingsStructurePlacement rings) {
                List<ChunkPos> chunks = state.getRingPositionsFor(rings);
                if (chunks != null) {
                    chunks.forEach(chunk -> spot(spots, from, chunk, placement, those));
                }
            } else if (placement instanceof RandomSpreadStructurePlacement spread) {
                // One chunk each of its cells (spacing chunks across) may start one: every cell within reach.
                int spacing = spread.spacing(), cells = RANGE / 16 / spacing + 2;
                int cellX = Math.floorDiv(SectionPos.blockToSectionCoord(from.getX()), spacing),
                        cellZ = Math.floorDiv(SectionPos.blockToSectionCoord(from.getZ()), spacing);
                for (int x = cellX - cells; x <= cellX + cells; x++) {
                    for (int z = cellZ - cells; z <= cellZ + cells; z++) {
                        spot(spots, from, spread.getPotentialStructureChunk(state.getLevelSeed(), x * spacing, z * spacing), placement, those);
                    }
                }
            }
        });
        spots.sort(Comparator.comparingDouble(Spot::distance));
        List<CrackedStructure> cracked = RemoteExecutor.data(player).structures().stream()
                .filter(structure -> structure.dimension() == level.dimension()).toList();
        StructureManager structures = level.structureManager();
        int skipped = 0;
        for (Spot spot : spots) {
            if (cracked.stream().anyMatch(spot::is)) {
                skipped++;
                continue;
            }
            // (Not even placed there, as worldgen has it: nothing to look at.)
            if (!spot.placement().isStructureChunk(state, spot.chunk().x, spot.chunk().z)) {
                continue;
            }
            Holder<Structure> there = startingAt(level, structures, spot);
            if (there != null) {
                ResourceLocation id = there.unwrapKey().map(ResourceKey::location).orElse(ResourceLocation.withDefaultNamespace("unknown"));
                return new Search(new Found(id, spot.at(), spot.distance()), skipped);
            }
        }
        return new Search(null, skipped);
    }

    private static void spot(List<Spot> spots, BlockPos from, ChunkPos chunk, StructurePlacement placement, Set<Holder<Structure>> holders) {
        BlockPos at = placement.getLocatePos(chunk);
        double distance = Math.hypot(at.getX() - from.getX(), at.getZ() - from.getZ());
        if (distance < RANGE) {
            spots.add(new Spot(chunk, placement, holders, at, distance));
        }
    }

    /** Which of them starts there (null: none), as /locate makes sure: its structure starts kept, else its chunk's. */
    @Nullable
    private static Holder<Structure> startingAt(ServerLevel level, StructureManager structures, Spot spot) {
        for (Holder<Structure> holder : spot.holders()) {
            StructureCheckResult check = structures.checkStructurePresence(spot.chunk(), holder.value(), spot.placement(), false);
            if (check == StructureCheckResult.START_PRESENT) {
                return holder;
            }
            if (check == StructureCheckResult.CHUNK_LOAD_NEEDED) {
                ChunkAccess chunk = level.getChunk(spot.chunk().x, spot.chunk().z, ChunkStatus.STRUCTURE_STARTS);
                StructureStart start = structures.getStartForStructure(SectionPos.bottomOf(chunk), holder.value(), chunk);
                if (start != null && start.isValid()) {
                    return holder;
                }
            }
        }
        return null;
    }

    /** Run from her console: {@code query} typed after "/locate structure ". */
    public static void start(ServerPlayer player, String query) {
        if (!RemoteExecutor.usable(player) || cracking(player) || OmoriDefeat.active(player)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        if (EntranceFlags.omoriPlace(level)) {
            refuse(player, Component.translatable("message." + OmoriMod.MOD_ID + ".cracker.place"));
            return;
        }
        Juice juice = JuiceUtil.get(player);
        // (What it costs and what it hurts, failing: the same share of what OMORI has whatever its tables, stats/AsItComes.)
        int cost = Math.max(1, Math.round(JUICE * AsItComes.juiceTimes(player)));
        if (juice.current() < cost) {
            refuse(player, Component.translatable("message." + OmoriMod.MOD_ID + ".cracker.juice", cost));
            return;
        }
        String typed = query.strip().toLowerCase(Locale.ROOT);
        HolderSet<Structure> holders = holders(level, typed);
        if (holders == null) {
            refuse(player, Component.translatable("commands.locate.structure.invalid", typed));
            return;
        }
        JuiceUtil.setAndSync(player, juice.withCurrent(juice.current() - cost));
        Search search = locate(player, holders);
        Found found = search.found();
        double chance = found == null ? 0 : chance(found.distance());
        CRACKING.put(player.getUUID(), new Crack(typed, found, chance, level.getGameTime() + TICKS, level.dimension()));
        PacketDistributor.sendToPlayer(player, new CrackPayload(CrackPayload.START, TICKS, (float) chance, search.skipped(), typed));
        // The line dialling out, static: anyone near hears it.
        sound(player, se("ba_do_nothing_dialtone"), 0.9F, 1);
        sound(player, ModSounds.MARI_STATIC.get(), 0.6F, 1.2F);
    }

    private static void refuse(ServerPlayer player, Component why) {
        ModSounds.playAt(player, ModSounds.MENU_BUZZER);
        OmoriMessages.show(player, why);
    }

    private static SoundEvent se(String name) {
        return SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "blackspace.se." + name));
    }

    private static void sound(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Crack crack = CRACKING.get(player.getUUID());
        if (crack == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        if (!player.isAlive() || !JuiceUtil.isOmori(player) || level.dimension() != crack.dimension() || OmoriDefeat.active(player)) {
            // Taken away meanwhile (defeated, gone elsewhere, no longer OMORI): over, nothing cracked.
            CRACKING.remove(player.getUUID());
            PacketDistributor.sendToPlayer(player, new CrackPayload(CrackPayload.CANCELLED, 0, 0, 0, crack.query()));
            return;
        }
        long left = crack.until() - level.getGameTime();
        if (left > 0) {
            // Glitching where it stands: specks of her pink and cyan round it, its noises.
            if (left % 3 == 0) {
                level.sendParticles(new DustParticleOptions(player.getRandom().nextBoolean() ? PINK : CYAN, 0.9F),
                        player.getX(), player.getY() + player.getBbHeight() / 2, player.getZ(), 4, 0.3, 0.55, 0.3, 0);
            }
            if (left % 30 == 0) {
                sound(player, ModSounds.MARI_GLITCH.get(), 0.55F, 0.7F + player.getRandom().nextFloat() * 0.6F);
            }
            return;
        }
        finish(player, crack);
    }

    /** Its time up: the roll. */
    private static void finish(ServerPlayer player, Crack crack) {
        CRACKING.remove(player.getUUID());
        Found found = crack.found();
        boolean cracked = found != null && (rollForTests != null ? rollForTests : player.getRandom().nextDouble() < crack.chance());
        if (cracked) {
            ExecutorData data = RemoteExecutor.data(player).plus(new CrackedStructure(CrackedStructure.defaultName(found.id()), found.id(),
                    crack.dimension(), found.pos()));
            RemoteExecutor.set(player, data);
            CrackedStructure kept = data.structures().get(data.structures().size() - 1);
            PacketDistributor.sendToPlayer(player, new CrackPayload(CrackPayload.CRACKED, 0, (float) crack.chance(), 0, found.id().toString()));
            sound(player, ModSounds.RECYCLE_DING.get(), 0.9F, 1.1F);
            sound(player, ModSounds.HEADSPACE_TV_BLIP.get(), 0.7F, 1.3F);
            OmoriMessages.show(player, Component.translatable("message." + OmoriMod.MOD_ID + ".cracker.cracked", kept.name(),
                    found.pos().getX(), found.pos().getZ(), Mth.floor(found.distance())));
        } else {
            PacketDistributor.sendToPlayer(player, new CrackPayload(CrackPayload.FAILED, 0, (float) crack.chance(), 0, crack.query()));
            sound(player, se("se_bs_shocking"), 1, 1);
            sound(player, ModSounds.MARI_GLITCH.get(), 1, 0.6F);
            float hurt = HURT * AsItComes.heartTimes(player);
            OmoriMessages.show(player, Component.translatable("message." + OmoriMod.MOD_ID + ".cracker." + (found == null ? "no_signal" : "failed"),
                    com.omori.omorimod.popup.Popup.displayAmount(hurt)));
            player.hurt(OmoriDamageTypes.glitch(player.level()), hurt);
        }
    }

    // ---------------------------------------------------------------- its list

    /** Her console asks what there is to look for: every structure's id, every tag of them (the server's own). */
    public static void sendList(ServerPlayer player) {
        Registry<Structure> registry = player.server.registryAccess().registryOrThrow(Registries.STRUCTURE);
        List<String> ids = registry.keySet().stream().map(ResourceLocation::toString).sorted().toList();
        List<String> tags = registry.getTagNames().map(tag -> "#" + tag.location()).sorted().toList();
        PacketDistributor.sendToPlayer(player, new StructureListPayload(ids, tags));
    }

    /** Structure {@code index} of its list renamed (its menu of hacks). */
    public static void rename(ServerPlayer player, int index, String name) {
        ExecutorData data = RemoteExecutor.data(player);
        String clean = CrackedStructure.clean(name);
        if (index < 0 || index >= data.structures().size() || clean.isEmpty()) {
            return;
        }
        List<CrackedStructure> structures = new ArrayList<>(data.structures());
        structures.set(index, structures.get(index).withName(clean));
        RemoteExecutor.set(player, data.withStructures(structures));
    }

    /** Structure {@code index} taken off its list (its menu of hacks). */
    public static void delete(ServerPlayer player, int index) {
        ExecutorData data = RemoteExecutor.data(player);
        if (index < 0 || index >= data.structures().size()) {
            return;
        }
        List<CrackedStructure> structures = new ArrayList<>(data.structures());
        structures.remove(index);
        RemoteExecutor.set(player, data.withStructures(structures));
    }

    // ---------------------------------------------------------------- defenceless meanwhile

    private static boolean held(Entity entity) {
        return entity instanceof ServerPlayer player && cracking(player);
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (held(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (held(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (held(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (held(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (held(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (held(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (held(event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        CRACKING.remove(event.getEntity().getUUID());
    }
}
