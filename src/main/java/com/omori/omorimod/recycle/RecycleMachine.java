package com.omori.omorimod.recycle;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HeadspaceBlocks;
import com.omori.omorimod.headspace.HsMap;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.item.ModItems;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.network.RecycleAbsorbPayload;
import com.omori.omorimod.network.RecyclePayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * FOREST PLAYGROUND's RECYCLING MACHINE (OMORI's objects_jy_recyclebin, in 3D: client/RecycleMachineRenderer): east of
 * the hopscotch, facing it. It asks for things (its list, used); whoever stands within 3 blocks in front of its chute
 * has them taken from their inventory one by one, flying into it (dropped there, the same). Given all it asked for,
 * it recycles as OMORI's does (★ RECYCLE, CE 404: the music hushed, its can, its beep, its recycling tune while it
 * jiggles, the ding, its screen's wave, a rumble) and gives what it gives out of its chute; then asks for the next.
 * What it has been given is the world's.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class RecycleMachine {

    private static final String KEY = "headspace." + OmoriMod.MOD_ID + ".recycle.";

    /** Where: map 92, its front on tile column 30's west edge, its middle on row 34's north edge, facing the hopscotch. */
    public static final int FRONT_TILE_X = 30, MIDDLE_TILE_Y = 34;
    public static final Direction FACING = Direction.WEST;
    /**
     * Its model's pixels (recycle/machine.json, made by tools/RecycleMachine: x as drawn, y up, z out of its
     * front): its middle across, how far it reaches (its back, its hose), its chute's hole and its door.
     */
    public static final double MIDDLE_PX = 27.5, LEFT_PX = 1, RIGHT_PX = 64, BACK_PX = -28, TOP_PX = 55;
    public static final Vec3 HOLE_PX = new Vec3(16.5, 8.5, 0.5), DOOR_PX = new Vec3(47.5, 6, 2);
    /** How near its chute (blocks) things are taken, in front of it. */
    public static final double REACH = 3;
    /** One thing taken every so many ticks; its flight into the chute (ticks). */
    public static final int ABSORB_EVERY = 5, FLIGHT_TICKS = 20;
    /**
     * Its recycling, ticks after the last thing went in (OMORI's frames / 3): the can (40 frames), the beep (50 more),
     * the tune (20 more; 13 s, jiggling), the ding, its screen's wave (30 frames later), a rumble, what it gives.
     */
    public static final int CAN_AT = 13, BEEP_AT = 30, TUNE_AT = 37, TUNE_TICKS = 260, DING_AT = TUNE_AT + TUNE_TICKS + 2,
            WAVE_AT = DING_AT + 10, RUMBLE_AT = WAVE_AT + 13, GIVE_AT = RUMBLE_AT + 17, DONE_AT = GIVE_AT + 30;

    /**
     * So many of something: one item, or any of a tag's ({@code label}: its name in the list; {@code distinct}: each a
     * different one, as "6 different flowers").
     */
    public record Need(java.util.function.Predicate<ItemStack> matches, Supplier<List<ItemStack>> shown, @javax.annotation.Nullable String label,
                       int count, boolean distinct) {

        static Need of(Supplier<? extends Item> item, int count) {
            return new Need(stack -> stack.is(item.get()), () -> List.of(new ItemStack(item.get())), null, count, false);
        }

        static Need of(net.minecraft.tags.TagKey<Item> tag, String label, int count, boolean distinct) {
            return new Need(stack -> stack.is(tag), () -> {
                List<ItemStack> list = new ArrayList<>();
                for (var holder : net.minecraft.core.registries.BuiltInRegistries.ITEM.getTagOrEmpty(tag)) {
                    if (list.size() >= 16) break;
                    list.add(new ItemStack(holder));
                }
                return list;
            }, label, count, distinct);
        }
    }

    /**
     * What it asks for, and what it gives for it: out of its chute; or, a HANGMAN KEY ({@code key}), set down on the
     * ground just in front of its chute, to be picked up as KEYS are ({@code reward} then only names it).
     */
    public record Request(List<Need> needs, Supplier<ItemStack> reward, @javax.annotation.Nullable Character key) {
        Request(List<Need> needs, Supplier<ItemStack> reward) {
            this(needs, reward, null);
        }
    }

    /**
     * What it asks for, in turn: first the LOST DATA the mirror gives, for OMORI's BREAD (headspace/ForestStory); then
     * the forest's things (5 saplings, 10 seeds, 6 different flowers, 10 logs, 30 dirt) for the KEY F, and the
     * CROPS come back (ForestStory.restore); then what the train station is made of (100 sticks, 5 water buckets, 15
     * fences, 40 planks, 10 saplings): the KEY T, and it comes back; then what the pinwheels are (5 water buckets, 20
     * ladders, 30 paper, 10 wool, 50 planks): the KEY W, and the WINDMILLS come back; then the long ladder's 143
     * ladders: the KEY E, and the way up to OTHERWORLD (the LADDER segment) comes back; then, once TV GIRL has typed it in
     * (her monitors' scene, headspace/LadderStory: client/TvGirlEdit types these very lines over it), 1 LOST DATA, 30
     * redstone, 5 diamonds, 10 gold ingots and 30 iron ingots for her REMOTE EXECUTOR.
     */
    private static final List<Request> UP_TO_TV_GIRL = List.of(
            new Request(List.of(Need.of(ModItems.LOST_DATA, 1)), () -> new ItemStack(ModItems.BREAD.get())),
            new Request(List.of(Need.of(net.minecraft.tags.ItemTags.SAPLINGS, "saplings", 5, false),
                    Need.of(net.neoforged.neoforge.common.Tags.Items.SEEDS, "seeds", 10, false),
                    Need.of(net.minecraft.tags.ItemTags.FLOWERS, "flowers", 6, true),
                    Need.of(net.minecraft.tags.ItemTags.LOGS, "logs", 10, false),
                    Need.of(() -> net.minecraft.world.item.Items.DIRT, 30)),
                    () -> new ItemStack(ModItems.KEYS.get('F').get()), 'F'),
            // The train station's (headspace/ForestStory.restore: the TRAIN segment, its rifts), and the KEY T set down.
            new Request(List.of(Need.of(() -> net.minecraft.world.item.Items.STICK, 100),
                    Need.of(() -> net.minecraft.world.item.Items.WATER_BUCKET, 5),
                    Need.of(net.minecraft.tags.ItemTags.FENCES, "fences", 15, false),
                    Need.of(net.minecraft.tags.ItemTags.PLANKS, "planks", 40, false),
                    Need.of(net.minecraft.tags.ItemTags.SAPLINGS, "saplings", 10, false)),
                    () -> new ItemStack(ModItems.KEYS.get('T').get()), 'T'),
            // The pinwheels' (the WINDMILLS segment), and the KEY W set down.
            new Request(List.of(Need.of(() -> net.minecraft.world.item.Items.WATER_BUCKET, 5),
                    Need.of(() -> net.minecraft.world.item.Items.LADDER, 20),
                    Need.of(() -> net.minecraft.world.item.Items.PAPER, 30),
                    Need.of(net.minecraft.tags.ItemTags.WOOL, "wool", 10, false),
                    Need.of(net.minecraft.tags.ItemTags.PLANKS, "planks", 50, false)),
                    () -> new ItemStack(ModItems.KEYS.get('W').get()), 'W'),
            // The long ladder's (the LADDER segment), and the KEY E set down.
            new Request(List.of(Need.of(() -> net.minecraft.world.item.Items.LADDER, 143)),
                    () -> new ItemStack(ModItems.KEYS.get('E').get()), 'E'),
            // TV GIRL's REMOTE EXECUTOR (typed in by her: asked for once she has).
            new Request(List.of(Need.of(ModItems.LOST_DATA, 1),
                    Need.of(() -> net.minecraft.world.item.Items.REDSTONE, 30),
                    Need.of(() -> net.minecraft.world.item.Items.DIAMOND, 5),
                    Need.of(() -> net.minecraft.world.item.Items.GOLD_INGOT, 10),
                    Need.of(() -> net.minecraft.world.item.Items.IRON_INGOT, 30)),
                    () -> new ItemStack(ModItems.TV_GIRLS_REMOTE_EXECUTOR.get())));
    /**
     * After hers (kept out of the list above, which ends as client/TvGirlEdit shows her leaving it): what PYREFLY FOREST is
     * made of (141 rails, 24 cobwebs, 150 dark oak logs, 10 redstone lamps): the KEY P, and it comes back (not all of it:
     * its glitch foci, client/GlitchFoci).
     */
    private static final Request PYREFLY_REQUEST = new Request(List.of(Need.of(() -> net.minecraft.world.item.Items.RAIL, 141),
            Need.of(() -> net.minecraft.world.item.Items.COBWEB, 24),
            Need.of(net.minecraft.tags.ItemTags.DARK_OAK_LOGS, "dark_oak_logs", 150, false),
            Need.of(() -> net.minecraft.world.item.Items.REDSTONE_LAMP, 10)),
            () -> new ItemStack(ModItems.KEYS.get('P').get()), 'P');
    /**
     * After PYREFLY FOREST's: what the sea is made of (128 kelp, 24 ink sacs, 32 sea pickles, 48 prismarine shards, 4
     * nautilus shells: an ocean monument's, a reef's, the drowned's, as hard to find as PYREFLY FOREST's): the KEY B (the user's, 2026-12-13: OMORI
     * has the KEY S by the DEEP WELL, but this world's spawn has an S already), and NORTH COAST, the beach, comes back (its fear of drowning, then the sea under it:
     * deepwell/DeepWell).
     */
    private static final Request OCEAN_REQUEST = new Request(List.of(Need.of(() -> net.minecraft.world.item.Items.KELP, 128),
            Need.of(() -> net.minecraft.world.item.Items.INK_SAC, 24),
            Need.of(() -> net.minecraft.world.item.Items.SEA_PICKLE, 32),
            Need.of(() -> net.minecraft.world.item.Items.PRISMARINE_SHARD, 48),
            Need.of(() -> net.minecraft.world.item.Items.NAUTILUS_SHELL, 4)),
            () -> new ItemStack(ModItems.KEYS.get('B').get()), 'B');
    /** All it asks for, in turn. */
    public static final List<Request> REQUESTS = java.util.stream.Stream.concat(UP_TO_TV_GIRL.stream(),
            java.util.stream.Stream.of(PYREFLY_REQUEST, OCEAN_REQUEST)).toList();
    /** The sea's (its index in REQUESTS): the beach back. */
    public static final int OCEAN_REQUEST_INDEX = 7;
    /** TV GIRL's (her REMOTE EXECUTOR's): not asked for until she has typed it in (typeIn). */
    public static final int TV_GIRLS_REQUEST = 5;

    /**
     * When the next thing may set off into it (ticks, a fraction kept): each one in a row a tenth sooner than the last
     * (its combo), at most 2 a tick; nothing to take, the combo is over.
     */
    private static double nextTake;
    private static int combo;
    public static final double COMBO_FASTER = 0.9, FASTEST_EVERY = 0.5;
    /** Who has its list open (RecyclePayload, until RecycleClosedPayload): kept up to date as it changes. */
    private static final java.util.Set<java.util.UUID> WATCHING = new java.util.HashSet<>();

    private RecycleMachine() {
    }

    // ---------------------------------------------------------------- where

    private static HsWorld.Placement at() {
        return HsWorld.placement(Headspace.PLAYGROUND);
    }

    private static int ground() {
        HsMap map = Headspace.map(Headspace.PLAYGROUND);
        return 2 * map.level(FRONT_TILE_X, MIDDLE_TILE_Y);
    }

    /** One of its model's points (px) in the world. */
    public static Vec3 world(double x, double y, double z) {
        HsWorld.Placement at = at();
        Direction right = FACING.getCounterClockWise();
        double across = (x - MIDDLE_PX) / 16, out = z / 16;
        return new Vec3(at.blockX(FRONT_TILE_X) + FACING.getStepX() * out + right.getStepX() * across,
                at.y() + 1 + ground() + y / 16,
                at.blockZ(MIDDLE_TILE_Y) + FACING.getStepZ() * out + right.getStepZ() * across);
    }

    public static Vec3 hole() {
        return world(HOLE_PX.x, HOLE_PX.y, HOLE_PX.z);
    }

    /** Where a KEY it gives is set down: on the ground just in front of its chute. */
    public static Vec3 keySpot() {
        return world(HOLE_PX.x, 0, 20);
    }

    /** The blocks it stands in (its model's box, but what stands out of its front). */
    private static List<BlockPos> footprint() {
        Vec3 a = world(LEFT_PX, 0, BACK_PX), b = world(RIGHT_PX, TOP_PX, 0);
        List<BlockPos> list = new ArrayList<>();
        int x0 = (int) Math.floor(Math.min(a.x, b.x) + 1e-3), x1 = (int) Math.ceil(Math.max(a.x, b.x) - 1e-3);
        int z0 = (int) Math.floor(Math.min(a.z, b.z) + 1e-3), z1 = (int) Math.ceil(Math.max(a.z, b.z) - 1e-3);
        int y0 = (int) Math.floor(a.y), y1 = (int) Math.ceil(b.y);
        for (int y = y0; y < y1; y++) for (int x = x0; x < x1; x++) for (int z = z0; z < z1; z++) list.add(new BlockPos(x, y, z));
        return list;
    }

    /** The block that draws it (its model, its things flying in): its footprint's first. */
    public static BlockPos pos() {
        return footprint().get(0);
    }

    /**
     * Laid out with the playground (Headspace), once it is there (ForestStory: it glitched into being): solid where it
     * stands (used: its list), its block drawing it. Blocks by the playground's ground (y from its map's 0).
     */
    public static void place(Map<BlockPos, BlockState> blocks, MinecraftServer server) {
        if (!com.omori.omorimod.headspace.ForestStory.machineThere(server)) {
            return;
        }
        int lift = at().y();
        BlockPos main = pos();
        for (BlockPos p : footprint()) {
            blocks.put(p.below(lift), (p.equals(main) ? HeadspaceBlocks.RECYCLE_MACHINE : HeadspaceBlocks.RECYCLE_PART).get().defaultBlockState());
        }
    }

    /** There now (ForestStory), glitching into being: its blocks set at once, its clients told when it came. */
    public static void install(ServerLevel level) {
        BlockPos main = pos();
        for (BlockPos p : footprint()) {
            level.setBlock(p, (p.equals(main) ? HeadspaceBlocks.RECYCLE_MACHINE : HeadspaceBlocks.RECYCLE_PART).get().defaultBlockState(), 3);
        }
        if (level.getBlockEntity(main) instanceof RecycleMachineBlockEntity machine) {
            machine.setAppeared(level.getGameTime());
        }
        Vec3 at = world(MIDDLE_PX, 20, -12);
        level.playSound(null, at.x, at.y, at.z, ModSounds.MARI_GLITCH.get(), SoundSource.BLOCKS, 1.2F, 0.6F);
        level.playSound(null, at.x, at.y, at.z, ModSounds.MARI_STATIC.get(), SoundSource.BLOCKS, 1, 0.8F);
    }

    /** Whether a place is in front of its chute, near enough to have things taken. */
    public static boolean inFront(Vec3 at) {
        Vec3 hole = hole();
        double outward = (at.x - hole.x) * FACING.getStepX() + (at.z - hole.z) * FACING.getStepZ();
        return outward > -0.2 && at.distanceTo(hole) < REACH;
    }

    // ---------------------------------------------------------------- what it asks for

    private static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load, null), "omori_recycle");
    }

    /** What it asks for now (null: nothing more; TV GIRL's not before she has typed it in). */
    private static Request current(Data data) {
        if (data.request == TV_GIRLS_REQUEST && !data.typedIn) {
            return null;
        }
        return data.request < REQUESTS.size() ? REQUESTS.get(data.request) : null;
    }

    /**
     * TV GIRL has typed her REMOTE EXECUTOR's request into it (her monitors' scene, headspace/LadderStory): asked for once
     * it gets to it (kept). Those with its list open see it at once.
     */
    public static void typeIn(MinecraftServer server) {
        Data data = data(server);
        if (data.typedIn) {
            return;
        }
        data.typedIn = true;
        data.seen = false;
        data.setDirty();
        ServerLevel level = server.getLevel(Headspace.LEVEL);
        if (level != null) {
            refresh(level, data);
        }
    }

    /** Whether TV GIRL has typed her request in. */
    public static boolean typedIn(MinecraftServer server) {
        return data(server).typedIn;
    }

    /** Her request not typed in again (/vastforest story, tests). */
    public static void untype(MinecraftServer server) {
        Data data = data(server);
        data.typedIn = false;
        data.setDirty();
    }

    /** Which of its needs that is (still wanted), or -1. */
    private static int need(Request request, Data data, ItemStack stack) {
        if (stack.isEmpty()) {
            return -1;
        }
        for (int i = 0; i < request.needs().size(); i++) {
            Need need = request.needs().get(i);
            if (need.matches().test(stack) && data.given(i) < need.count() && !(need.distinct() && data.gave(i, stack))) {
                return i;
            }
        }
        return -1;
    }

    private static boolean complete(Request request, Data data) {
        for (int i = 0; i < request.needs().size(); i++) {
            if (data.given(i) < request.needs().get(i).count()) {
                return false;
            }
        }
        return true;
    }

    /** Used: its list (what it asks for, how many it has of each), and what it says; kept up to date while open. */
    public static void open(ServerPlayer player) {
        Data data = data(player.server);
        // (Before its first request is done: what "Mari?" makes of it, ForestStory.)
        Component line = data.recycling < 0 ? com.omori.omorimod.headspace.ForestStory.machineLine(player) : null;
        PacketDistributor.sendToPlayer(player, new RecyclePayload(entries(data), line != null ? line : said(data), false));
        WATCHING.add(player.getUUID());
        if (!data.seen && current(data) != null) {
            data.seen = true;
            data.setDirty();
        }
    }

    /** What it asks for now, how many it has of each. */
    private static List<RecyclePayload.Entry> entries(Data data) {
        Request request = current(data);
        List<RecyclePayload.Entry> entries = new ArrayList<>();
        if (request != null) {
            for (int i = 0; i < request.needs().size(); i++) {
                Need need = request.needs().get(i);
                Component label = need.label() == null ? null : Component.translatable(KEY + "need." + need.label());
                entries.add(new RecyclePayload.Entry(need.shown().get(), java.util.Optional.ofNullable(label), Math.min(data.given(i), need.count()), need.count()));
            }
        }
        return entries;
    }

    /**
     * What it asks for now, for "Mari?"'s ADVICE: each thing's name, how many it has and wants, how many of them the player
     * carries (different ones it hasn't had, for those it wants all different); whether anyone has looked at its list
     * since it asked; whether it is recycling. Null when it asks for nothing more.
     */
    public record Wanted(List<Component> names, int[] given, int[] needed, int[] carried, boolean seen, boolean recycling) {
    }

    @javax.annotation.Nullable
    public static Wanted wanted(ServerPlayer player) {
        Data data = data(player.server);
        Request request = current(data);
        if (request == null) {
            return null;
        }
        int n = request.needs().size();
        List<Component> names = new ArrayList<>();
        int[] given = new int[n], needed = new int[n], carried = new int[n];
        Inventory inventory = player.getInventory();
        for (int i = 0; i < n; i++) {
            Need need = request.needs().get(i);
            names.add(need.label() != null ? Component.translatable(KEY + "need." + need.label()) : need.shown().get().get(0).getHoverName());
            given[i] = Math.min(data.given(i), need.count());
            needed[i] = need.count();
            java.util.Set<Item> kinds = new java.util.HashSet<>();
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                ItemStack stack = inventory.getItem(slot);
                if (slot >= Inventory.INVENTORY_SIZE && slot < Inventory.INVENTORY_SIZE + 4 || stack.isEmpty() || !need.matches().test(stack)) {
                    continue;
                }
                if (!need.distinct()) {
                    carried[i] += stack.getCount();
                } else if (!data.gave(i, stack) && kinds.add(stack.getItem())) {
                    carried[i]++;
                }
            }
        }
        return new Wanted(names, given, needed, carried, data.seen, data.recycling >= 0);
    }

    /** What it says of itself: recycling, asking for things, wanting nothing. */
    private static Component said(Data data) {
        return Component.translatable(KEY + (data.recycling >= 0 ? "busy" : current(data) == null ? "nothing" : "asks"));
    }

    /** Its list closed (RecycleClosedPayload). */
    public static void closed(ServerPlayer player) {
        WATCHING.remove(player.getUUID());
    }

    /** Those with its list open (near it) see it as it is now. */
    private static void refresh(ServerLevel level, Data data) {
        if (WATCHING.isEmpty()) {
            return;
        }
        RecyclePayload payload = new RecyclePayload(entries(data), said(data), true);
        for (java.util.Iterator<java.util.UUID> it = WATCHING.iterator(); it.hasNext(); ) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(it.next());
            if (player == null || player.level() != level || player.distanceToSqr(hole()) > 24 * 24) {
                it.remove();
                continue;
            }
            PacketDistributor.sendToPlayer(player, payload);
        }
    }

    @SubscribeEvent
    public static void onLogout(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        WATCHING.remove(event.getEntity().getUUID());
    }

    // ---------------------------------------------------------------- taking things, recycling

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Headspace.LEVEL) {
            return;
        }
        BlockPos pos = pos();
        if (!level.isLoaded(pos) || !(level.getBlockEntity(pos) instanceof RecycleMachineBlockEntity)) {
            return;
        }
        Data data = data(level.getServer());
        long now = level.getGameTime();
        if (data.recycling >= 0) {
            recycle(level, data, now - data.recycling);
            return;
        }
        // (Its time from another world, ahead of this one's: from now.)
        if (nextTake > now + ABSORB_EVERY) {
            nextTake = now;
        }
        // As many as are due (in a combo, more and more often).
        for (int n = 0; n < 4 && now >= nextTake && data.recycling < 0; n++) {
            Request request = current(data);
            if (request == null || !takeOne(level, data, request, now)) {
                // (Nothing to take: its combo is over.)
                combo = 0;
                return;
            }
        }
    }

    /** The next thing it asks for that is there: dropped in front of its chute first, then what those standing there carry. */
    private static boolean takeOne(ServerLevel level, Data data, Request request, long now) {
        AABB near = new AABB(hole(), hole()).inflate(REACH);
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, near, e -> e.isAlive() && inFront(e.position()))) {
            int need = need(request, data, item.getItem());
            if (need >= 0) {
                ItemStack rest = item.getItem().copy();
                ItemStack one = rest.split(1);
                if (rest.isEmpty()) {
                    item.discard();
                } else {
                    item.setItem(rest);
                }
                take(level, data, request, need, one, item.position().add(0, 0.25, 0), now);
                return true;
            }
        }
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || !player.isAlive() || !inFront(player.position().add(0, 0.9, 0))) {
                continue;
            }
            Inventory inventory = player.getInventory();
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                // (Never what it wears.)
                if (slot >= Inventory.INVENTORY_SIZE && slot < Inventory.INVENTORY_SIZE + 4) {
                    continue;
                }
                int need = need(request, data, inventory.getItem(slot));
                if (need >= 0) {
                    ItemStack one = inventory.removeItem(slot, 1);
                    take(level, data, request, need, one, player.position().add(0, 1.1, 0), now);
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * One thing taken: it flies into the chute (everyone near sees it), the next one a tenth sooner (its combo); all it
     * asked for, it recycles once it is in. Its list, open, shows it.
     */
    private static void take(ServerLevel level, Data data, Request request, int need, ItemStack one, Vec3 from, long now) {
        data.give(need, one);
        double every = Math.max(FASTEST_EVERY, ABSORB_EVERY * Math.pow(COMBO_FASTER, combo));
        nextTake = Math.max(nextTake, now) + every;
        combo++;
        PacketDistributor.sendToPlayersTrackingChunk(level, new ChunkPos(pos()), new RecycleAbsorbPayload(pos(), one, from));
        if (complete(request, data)) {
            data.recycling = now + FLIGHT_TICKS;
            combo = 0;
            data.setDirty();
            sync(level, data);
        }
        refresh(level, data);
    }

    /** For tests: how many in a row it has taken now (its combo). */
    public static int comboForTests() {
        return combo;
    }

    /** Its recycling, {@code t} ticks after the last thing went in: OMORI's, step by step. */
    private static void recycle(ServerLevel level, Data data, long t) {
        if (t == CAN_AT) {
            play(level, ModSounds.RECYCLE_CAN.get(), 1);
        } else if (t == BEEP_AT) {
            play(level, ModSounds.RECYCLE_BEEP.get(), 1.5F);
        } else if (t == TUNE_AT) {
            play(level, ModSounds.RECYCLE_TUNE.get(), 1);
        } else if (t == DING_AT) {
            play(level, ModSounds.RECYCLE_DING.get(), 1);
        } else if (t == RUMBLE_AT) {
            play(level, ModSounds.RECYCLE_RUMBLE.get(), 1);
        } else if (t == GIVE_AT) {
            Request request = current(data);
            ItemStack reward = request == null ? ItemStack.EMPTY : request.reward().get();
            // Out of its chute (where things go in), with the sound things make going in, a puff.
            Vec3 out = hole().add(FACING.getStepX() * 0.35, 0, FACING.getStepZ() * 0.35);
            if (!reward.isEmpty()) {
                if (request.key() != null) {
                    // A KEY: set down on the ground just in front of its chute, as KEYS lie about.
                    Vec3 spot = keySpot();
                    com.omori.omorimod.hangman.KeyEntity key = com.omori.omorimod.hangman.ModEntities.KEY.get().create(level);
                    if (key != null) {
                        key.setLetter(request.key());
                        key.moveTo(spot.x, spot.y, spot.z, 0, 0);
                        level.addFreshEntity(key);
                    }
                    level.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, spot.x, spot.y + 0.4, spot.z, 8, 0.2, 0.2, 0.2, 0.02);
                } else if (com.omori.omorimod.pocket.PocketItem.byItem(reward.getItem()) instanceof com.omori.omorimod.pocket.PocketItem important
                        && important.category() == com.omori.omorimod.pocket.PocketItem.Category.IMPORTANT) {
                    // One of the POCKET's IMPORTANT things (TV GIRL's REMOTE EXECUTOR): set down there too, as KEYS are.
                    Vec3 spot = keySpot();
                    com.omori.omorimod.tvgirl.ImportantItemEntity thing = com.omori.omorimod.hangman.ModEntities.IMPORTANT_ITEM.get().create(level);
                    if (thing != null) {
                        thing.setItem(important);
                        thing.moveTo(spot.x, spot.y, spot.z, 0, 0);
                        level.addFreshEntity(thing);
                    }
                    level.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, spot.x, spot.y + 0.4, spot.z, 8, 0.2, 0.2, 0.2, 0.02);
                } else {
                    ItemEntity given = new ItemEntity(level, out.x, out.y, out.z, reward.copy());
                    given.setDeltaMovement(FACING.getStepX() * 0.18, 0.22, FACING.getStepZ() * 0.18);
                    given.setPickUpDelay(20);
                    level.addFreshEntity(given);
                }
                level.playSound(null, out.x, out.y, out.z, net.minecraft.sounds.SoundEvents.DECORATED_POT_INSERT, SoundSource.BLOCKS, 1, 0.75F);
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, out.x, out.y, out.z, 4, 0.05, 0.05, 0.05, 0.02);
                for (ServerPlayer player : level.players()) {
                    if (player.distanceToSqr(out) < 24 * 24) {
                        OmoriMessages.show(player, Component.translatable(KEY + "gave", reward.getHoverName()));
                    }
                }
            }
            // (Some requests also give a CHARM, as OMORI's recycling did: RecycleCharms.)
            RecycleCharms.give(level, data.request, out);
            switch (data.request) {
                case 0 -> com.omori.omorimod.headspace.ForestStory.recycled(level, out);
                // (The KEY F: then the CROPS come back; the train station's things: it comes back; the pinwheels' too.)
                case 1 -> com.omori.omorimod.headspace.ForestStory.restore(level, com.omori.omorimod.headspace.ForestSegments.Segment.CROPS, out);
                case 2 -> com.omori.omorimod.headspace.ForestStory.restore(level, com.omori.omorimod.headspace.ForestSegments.Segment.TRAIN, out);
                case 3 -> com.omori.omorimod.headspace.ForestStory.restore(level, com.omori.omorimod.headspace.ForestSegments.Segment.WINDMILLS, out);
                case 4 -> com.omori.omorimod.headspace.ForestStory.restore(level, com.omori.omorimod.headspace.ForestSegments.Segment.LADDER, out);
                case 6 -> com.omori.omorimod.headspace.ForestStory.restore(level, com.omori.omorimod.headspace.ForestSegments.Segment.PYREFLY, out);
                // (The sea's things: the beach comes back.)
                case OCEAN_REQUEST_INDEX -> com.omori.omorimod.headspace.ForestStory.restore(level, com.omori.omorimod.headspace.ForestSegments.Segment.BEACH, out);
                default -> {
                }
            }
        } else if (t >= DONE_AT) {
            // Done: on to what it asks for next.
            data.request++;
            data.given = new int[0];
            data.kinds.clear();
            data.seen = false;
            data.recycling = -1;
            data.setDirty();
            sync(level, data);
            refresh(level, data);
        }
    }

    private static void play(ServerLevel level, SoundEvent sound, float pitch) {
        Vec3 at = world(MIDDLE_PX, 20, -12);
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.BLOCKS, 1, pitch);
    }

    /** Its block told (everyone near sees it): when it started recycling, if it is. */
    private static void sync(ServerLevel level, Data data) {
        if (level.getBlockEntity(pos()) instanceof RecycleMachineBlockEntity machine) {
            machine.setRecycling(data.recycling);
        }
    }

    /** When it started (or starts) recycling, -1 if it isn't (its block, on being loaded). */
    static long recycling(ServerLevel level) {
        return data(level.getServer()).recycling;
    }

    /** Back as new: asking for its first things, nothing given (/recycle reset, tests). */
    public static void reset(MinecraftServer server) {
        ask(server, 0);
    }

    /**
     * Asking for that request (its index in REQUESTS; their number: nothing more), nothing given for it yet, not recycling
     * (/recycle request, tests). What it gave for those before stays given.
     */
    public static void ask(MinecraftServer server, int request) {
        Data data = data(server);
        data.request = request;
        data.given = new int[0];
        data.seen = false;
        combo = 0;
        nextTake = 0;
        data.kinds.clear();
        data.recycling = -1;
        data.setDirty();
        ServerLevel level = server.getLevel(Headspace.LEVEL);
        if (level != null) {
            sync(level, data);
            refresh(level, data);
        }
    }

    /** For tests: how many of its first need it has now; what it asks for now (its index). */
    public static int givenForTests(MinecraftServer server, int need) {
        return data(server).given(need);
    }

    public static int requestForTests(MinecraftServer server) {
        return request(server);
    }

    /** For tests: set to that request, nothing given. */
    public static void requestForTests(MinecraftServer server, int request) {
        ask(server, request);
    }

    /** What it asks for now: its index in REQUESTS (their number: nothing more). */
    public static int request(MinecraftServer server) {
        return data(server).request;
    }

    /** A request's things as its list names them ("5 SAPLINGS (any tree), 10 SEEDS (any), ..."). */
    public static Component describe(Request request) {
        net.minecraft.network.chat.MutableComponent out = Component.empty();
        for (int i = 0; i < request.needs().size(); i++) {
            Need need = request.needs().get(i);
            if (i > 0) out.append(", ");
            out.append(need.count() + " ").append(need.label() != null ? Component.translatable(KEY + "need." + need.label())
                    : need.shown().get().get(0).getHoverName());
        }
        return out;
    }

    /**
     * The world's: what it asks for now, how many of each it has (and which kinds, for needs of different ones: "need:item
     * id"), when it started recycling (-1: it isn't).
     */
    static final class Data extends SavedData {
        int request;
        int[] given = new int[0];
        final List<String> kinds = new ArrayList<>();
        long recycling = -1;
        /** Whether anyone has looked at its list since it asked for this ("Mari?"'s ADVICE: then she knows what it wants). */
        boolean seen;
        /** Whether TV GIRL has typed her request into it (TV_GIRLS_REQUEST: asked for once she has). */
        boolean typedIn;

        int given(int need) {
            return need < given.length ? given[need] : 0;
        }

        /** Whether one of that kind went in for that need already. */
        boolean gave(int need, ItemStack stack) {
            return kinds.contains(need + ":" + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()));
        }

        void give(int need, ItemStack stack) {
            if (need >= given.length) {
                given = java.util.Arrays.copyOf(given, need + 1);
            }
            given[need]++;
            kinds.add(need + ":" + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()));
            setDirty();
        }

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data d = new Data();
            d.request = tag.getInt("Request");
            d.given = tag.getIntArray("Given");
            d.recycling = tag.contains("Recycling") ? tag.getLong("Recycling") : -1;
            d.seen = tag.getBoolean("Seen");
            d.typedIn = tag.getBoolean("TypedIn");
            net.minecraft.nbt.ListTag kinds = tag.getList("Kinds", net.minecraft.nbt.Tag.TAG_STRING);
            for (int i = 0; i < kinds.size(); i++) d.kinds.add(kinds.getString(i));
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putInt("Request", request);
            tag.putIntArray("Given", given);
            tag.putLong("Recycling", recycling);
            tag.putBoolean("Seen", seen);
            tag.putBoolean("TypedIn", typedIn);
            net.minecraft.nbt.ListTag kinds = new net.minecraft.nbt.ListTag();
            for (String k : this.kinds) kinds.add(net.minecraft.nbt.StringTag.valueOf(k));
            tag.put("Kinds", kinds);
            return tag;
        }
    }
}
