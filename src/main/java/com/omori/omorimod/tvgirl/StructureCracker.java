package com.omori.omorimod.tvgirl;

import com.mojang.datafixers.util.Pair;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.network.CrackPayload;
import com.omori.omorimod.network.StructureListPayload;
import com.omori.omorimod.skill.OmoriDamageTypes;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;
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
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * STRUCTURE CRACKER (TV GIRL'S REMOTE EXECUTOR's menu of hacks), outside OMORI's own places: Minecraft's own /locate
 * structure, typed into her console (client/CrackerConsoleScreen: a structure's id or tag, as /locate takes them), run
 * without the permissions for it. {@link #JUICE} JUICE paid; the nearest of them found from where OMORI stands (vanilla's
 * search); OMORI then glitches where it stands for {@link #TICKS} ticks, defenceless (it can't move, hit, use anything:
 * here and client/StructureCrackClient; anyone near sees and hears it). Then a roll: its chance {@link #chance} (5% less
 * for each 100 blocks the structure is away; none found near enough, none). Cracked: the structure kept in its menu's list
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
    /** As far as vanilla /locate looks (chunks). */
    private static final int SEARCH_CHUNKS = 100;
    private static final Vector3f PINK = new Vector3f(1, 0.43F, 0.78F), CYAN = new Vector3f(0.17F, 0.96F, 1);
    private static final Map<UUID, Crack> CRACKING = new HashMap<>();
    /** For tests: how the roll goes (null: rolled). */
    @Nullable
    public static Boolean rollForTests;

    /** What the search found: which structure, where, how far from OMORI (blocks, across). */
    public record Found(ResourceLocation id, BlockPos pos, double distance) {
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

    /** The nearest of them from where the player stands (vanilla /locate structure's search), or null: none near enough. */
    @Nullable
    public static Found locate(ServerPlayer player, HolderSet<Structure> holders) {
        ServerLevel level = player.serverLevel();
        BlockPos from = player.blockPosition();
        Pair<BlockPos, Holder<Structure>> found = level.getChunkSource().getGenerator().findNearestMapStructure(level, holders, from, SEARCH_CHUNKS, false);
        if (found == null) {
            return null;
        }
        ResourceLocation id = found.getSecond().unwrapKey().map(ResourceKey::location)
                .orElse(ResourceLocation.withDefaultNamespace("unknown"));
        BlockPos at = found.getFirst();
        return new Found(id, at, Math.hypot(at.getX() - from.getX(), at.getZ() - from.getZ()));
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
        if (juice.current() < JUICE) {
            refuse(player, Component.translatable("message." + OmoriMod.MOD_ID + ".cracker.juice", JUICE));
            return;
        }
        String typed = query.strip().toLowerCase(Locale.ROOT);
        HolderSet<Structure> holders = holders(level, typed);
        if (holders == null) {
            refuse(player, Component.translatable("commands.locate.structure.invalid", typed));
            return;
        }
        JuiceUtil.setAndSync(player, juice.withCurrent(juice.current() - JUICE));
        Found found = locate(player, holders);
        double chance = found == null ? 0 : chance(found.distance());
        CRACKING.put(player.getUUID(), new Crack(typed, found, chance, level.getGameTime() + TICKS, level.dimension()));
        PacketDistributor.sendToPlayer(player, new CrackPayload(CrackPayload.START, TICKS, (float) chance, typed));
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
            PacketDistributor.sendToPlayer(player, new CrackPayload(CrackPayload.CANCELLED, 0, 0, crack.query()));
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
            PacketDistributor.sendToPlayer(player, new CrackPayload(CrackPayload.CRACKED, 0, (float) crack.chance(), found.id().toString()));
            sound(player, ModSounds.RECYCLE_DING.get(), 0.9F, 1.1F);
            sound(player, ModSounds.HEADSPACE_TV_BLIP.get(), 0.7F, 1.3F);
            OmoriMessages.show(player, Component.translatable("message." + OmoriMod.MOD_ID + ".cracker.cracked", kept.name(),
                    found.pos().getX(), found.pos().getZ(), Mth.floor(found.distance())));
        } else {
            PacketDistributor.sendToPlayer(player, new CrackPayload(CrackPayload.FAILED, 0, (float) crack.chance(), crack.query()));
            sound(player, se("se_bs_shocking"), 1, 1);
            sound(player, ModSounds.MARI_GLITCH.get(), 1, 0.6F);
            OmoriMessages.show(player, Component.translatable("message." + OmoriMod.MOD_ID + ".cracker." + (found == null ? "no_signal" : "failed"), (int) HURT));
            player.hurt(OmoriDamageTypes.glitch(player.level()), HURT);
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
