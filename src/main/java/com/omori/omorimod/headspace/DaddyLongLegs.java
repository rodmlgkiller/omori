package com.omori.omorimod.headspace;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.charm.Charm;
import com.omori.omorimod.charm.CharmData;
import com.omori.omorimod.charm.CharmUtil;
import com.omori.omorimod.charm.Charms;
import com.omori.omorimod.hangman.ModEntities;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.network.DaddyMenuPayload;
import com.omori.omorimod.network.SceneActionPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.item.ItemExpireEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * DADDY LONGLEGS (the user's): on PYREFLY FOREST's glitched bridge, past its break, his back to whoever comes
 * (GlitchBridge). The first OMORI to come up to its end hears him (beat "daddy_bridge": nothing left past here, a world
 * remade and reset again and again, against the laws that made it; it knows; it is not who it seems; he will help it get
 * back the remains of all that has been lost; he will wait at the playground); he glitches away as "Mari?" does in
 * PYREFLY FOREST, and into being at the playground (DaddyLongLegsEntity).
 * <p>
 * There, talked to: "Ask. What does your heart desire that has already been lost?", and what can be asked of him
 * (client/DaddyScreen): the CHARMS with no way of their own to be had ({@link #CHARMS}), and every thing that has ever
 * despawned in the world (each kind, as many as there were: kept from the world's first despawning, however many),
 * each with how long he would take to find it (more the more of it; at random by its kind; by a CHARM's strength).
 * One of them asked for (as many as wanted, of the one), he says goodbye and glitches away, a countdown where he stood
 * (the world's time: on whether or not anything here is loaded); he is back when it is over (glitching into being), and
 * gives it to whoever asked for it.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class DaddyLongLegs {

    public static final String BRIDGE = "daddy_bridge", ASK = "daddy_ask", GOODBYE = "daddy_goodbye", BACK = "daddy_back",
            BUSY = "daddy_busy", NOTHING = "daddy_nothing";
    /** Where he waits at the playground (its tiles): the grass by its east edge. */
    public static final float SPOT_X = 34.0F, SPOT_Y = 21.5F;
    /** How near him on the bridge (blocks, across) OMORI comes for him to speak; how near him (blocks) to ask of him. */
    private static final double BRIDGE_NEAR = 7.5, ASK_NEAR = 8;
    /** A request never left for (its goodbye never over): he goes anyway after this long (ticks). */
    private static final int GOODBYE_MOST = 20 * 30;
    /** At most this many lost things shown at once (the newest), the rest kept. */
    private static final int SHOWN_MOST = 4000;

    /**
     * The CHARMS he can find: those with no way of their own to be had here (not a blue WATERMELON's, not hidden where the
     * forest is, not the RECYCLING MACHINE's, not ABBI's nor the TENTACLES' quest's, the user's): OMORI's quests' (but those),
     * its story's, its bosses' and shops', those hidden in places not here, and those OMORI never gives. The BOOK only
     * once BASIL's bookshelf is gone ({@link #finds}).
     */
    public static final List<String> CHARMS = List.of(
            "bunny_ears", "rabbit_foot", "cotton_ball", "watering_pail", "sunscreen", "rake", "scarf", "daisy", "hard_hat", "finger",
            "high_heels", "deep_poetry_book", "rubber_duck", "veggie_kid", "hector_jr", "top_hat", "wedding_ring",
            "hector", "flower_crown", "eye_patch", "contract", "sales_tag",
            "friendship_bracelet", "nerdy_glasses", "cool_glasses", "five_leaf_clover", "binoculars", "bubble_wrap", "tv_remote", "bow_tie",
            "three_d_glasses", "baby_chicken", "cactus", "bottle_cap", "flower_clip", "lucky_token", "monocle", "mustache", "oven_mitts",
            "seashell_necklace");

    /** Whether he can find that CHARM now: one of {@link #CHARMS}, or the BOOK, BASIL's house eaten with its bookshelf (HiddenCharms). */
    public static boolean finds(String id) {
        return CHARMS.contains(id) || id.equals(HiddenCharms.BOOK) && !HiddenCharms.shelfAt(BasilStage.kept());
    }

    /** What can be asked of him: a CHARM, or a lost thing. */
    public static final int CHARM = 0, ITEM = 1;

    private DaddyLongLegs() {
    }

    // ---------------------------------------------------------------- where

    /** Where he stands at the playground (his feet). */
    public static Vec3 spot() {
        HsWorld.Placement at = HsWorld.placement(Headspace.PLAYGROUND);
        return new Vec3(at.blockX(0) + 2 * SPOT_X, at.y() + 1 + 2 * Headspace.map(Headspace.PLAYGROUND).level((int) SPOT_X, (int) SPOT_Y),
                at.blockZ(0) + 2 * SPOT_Y);
    }

    // ---------------------------------------------------------------- how long he takes

    /** How long (ticks) he takes to find {@code count} of what one takes {@code one} ticks: more the more, less than as many times. */
    public static long scaled(long one, long count) {
        return Math.round(one * Math.pow(1 + 0.3 * (Math.max(1, count) - 1), 0.85));
    }

    /** How long (ticks) he takes to find one of a lost thing: 6 minutes, times its kind's chance (0.5 to 3, the world's own), times its rarity. */
    static long oneTicks(MinecraftServer server, ItemStack stack) {
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        long seed = server.overworld().getSeed();
        int h = (int) (id.hashCode() * 0x9E3779B1L ^ seed ^ seed >>> 32);
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        float chance = (h >>> 8) / (float) (1 << 24);
        float kind = 0.5F + 2.5F * chance;
        float rare = switch (stack.getRarity()) {
            case UNCOMMON -> 1.5F;
            case RARE -> 2.2F;
            case EPIC -> 3;
            default -> 1;
        };
        return Math.round(6 * 60 * 20 * kind * rare);
    }

    /** How strong a CHARM is (its stats and what it does): what finding it takes. */
    static float strength(Charm charm) {
        float p = charm.heart() / 5F + charm.juice() / 5F + Math.abs(charm.attack()) + Math.abs(charm.defense()) + charm.speed() / 2F
                + charm.luck() / 2F + Math.max(0, charm.hit()) / 50F + 6 * charm.effects().size();
        if (charm.expMultiplier() > 1) p += 8;
        if (charm.energyStats() != null) p += 10;
        if (charm.heartFactor() < 1) p += 15;
        return p;
    }

    /** How long (ticks) he takes to find a CHARM: 20 minutes and 4 more for each of its strength, at most 4 hours. */
    public static long charmTicks(Charm charm) {
        float minutes = Math.max(20, Math.min(240, 20 + 4 * strength(charm)));
        return Math.round(minutes * 60 * 20);
    }

    /** By how much he is quicker for an OMORI whose REMOTE EXECUTOR TV GIRL has sped him up with (the user's: "by 4"). */
    public static final int FAST = 4;

    /** Whether he is that much quicker for that player (tvgirl/PassiveCleanup.has: its passive on or not). */
    public static boolean fast(net.minecraft.world.entity.player.Player player) {
        return com.omori.omorimod.tvgirl.PassiveCleanup.has(player);
    }

    /** How long (ticks) something takes him for one he is quicker for, or not. */
    static long quick(long ticks, boolean fast) {
        return fast ? Math.max(1, Math.round(ticks / (double) FAST)) : ticks;
    }

    // ---------------------------------------------------------------- the bridge

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 10 != 3) {
            return;
        }
        ServerLevel level = server.getLevel(Headspace.LEVEL);
        if (level == null) {
            return;
        }
        Data data = data(server);
        if (data.stage == 0) {
            for (ServerPlayer player : level.players()) {
                if (byHim(player) && ForestSegments.open(server, GlitchBridge.MAP)) {
                    ForestStory.beat(player, BRIDGE);
                    break;
                }
            }
        } else {
            // (Whoever comes to where he was once he has gone: the KEY K, as for the one he spoke to.)
            for (ServerPlayer player : level.players()) {
                if (byHim(player)) {
                    com.omori.omorimod.hangman.HiddenKeys.behindOnTheBridge(player);
                }
            }
            if (server.getTickCount() % 100 != 3) {
                return;
            }
            Vec3 spot = spot();
            for (ServerPlayer player : level.players()) {
                if (player.distanceToSqr(spot) < 96 * 96) {
                    place(level);
                    break;
                }
            }
        }
    }

    /** Whether an OMORI is as near as he speaks from, on the bridge, and in no scene. */
    private static boolean byHim(ServerPlayer player) {
        Vec3 daddy = GlitchBridge.daddy();
        return !player.isSpectator() && JuiceUtil.isOmori(player) && !ForestStory.busy(player)
                && Math.hypot(player.getX() - daddy.x, player.getZ() - daddy.z) < BRIDGE_NEAR && Math.abs(player.getY() - daddy.y) < 4;
    }

    /** Off the bridge (his last words there over): glitching away there, into being at the playground a moment later. */
    static void leaveBridge(MinecraftServer server) {
        Data data = data(server);
        if (data.stage != 0) {
            return;
        }
        ServerLevel level = server.getLevel(Headspace.LEVEL);
        long now = server.overworld().getGameTime();
        data.stage = 1;
        data.bridgeLeft = now;
        data.came = now + DaddyLongLegsEntity.GLITCH_TICKS + 20;
        data.setDirty();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            tell(p, data);
            if (level != null && p.level() == level && p.distanceToSqr(GlitchBridge.daddy()) < 40 * 40) {
                ForestStory.fx(p, "glitch_burst");
            }
        }
        if (level != null) {
            place(level);
        }
    }

    /** Where he is (on the bridge, or not: since when), told to a player (client/GlitchBridgeClient). */
    private static void tell(ServerPlayer player, Data data) {
        ForestStory.fx(player, "daddy:" + data.stage + ":" + data.bridgeLeft);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            tell(player, data(player.server));
        }
    }

    // ---------------------------------------------------------------- at the playground

    /** Him at the playground, the world's one, told what he is doing (none of him elsewhere). */
    static void place(ServerLevel level) {
        Data data = data(level.getServer());
        if (data.stage == 0 || level.dimension() != Headspace.LEVEL) {
            return;
        }
        Vec3 spot = spot();
        if (!level.isLoaded(net.minecraft.core.BlockPos.containing(spot))) {
            return;
        }
        List<DaddyLongLegsEntity> there = level.getEntitiesOfClass(DaddyLongLegsEntity.class, new AABB(spot, spot).inflate(64));
        DaddyLongLegsEntity daddy = null;
        for (DaddyLongLegsEntity d : there) {
            if (daddy == null && d.getUUID().equals(data.entity)) {
                daddy = d;
            } else {
                d.discard();
            }
        }
        if (daddy == null) {
            for (DaddyLongLegsEntity d : there) d.discard();
            daddy = ModEntities.DADDY_LONG_LEGS.get().create(level);
            if (daddy == null) {
                return;
            }
            daddy.moveTo(spot.x, spot.y, spot.z, 90, 0);
            data.entity = daddy.getUUID();
            data.setDirty();
            level.addFreshEntity(daddy);
        } else if (daddy.distanceToSqr(spot) > 0.01) {
            daddy.moveTo(spot.x, spot.y, spot.z, 90, 0);
        }
        daddy.times(data.came, data.left, data.back);
        daddy.fast(data.pending() && data.fast);
    }

    /** Each second of his: not the world's one, gone; told what he is doing; a goodbye never over, left anyway. */
    static void check(DaddyLongLegsEntity daddy) {
        if (!(daddy.level() instanceof ServerLevel level)) {
            return;
        }
        Data data = data(level.getServer());
        if (data.stage == 0 || !daddy.getUUID().equals(data.entity)) {
            daddy.discard();
            return;
        }
        long now = level.getGameTime();
        if (data.pending() && data.left < 0 && now - data.asked > GOODBYE_MOST) {
            leave(level.getServer());
        }
        daddy.times(data.came, data.left, data.back);
        daddy.fast(data.pending() && data.fast);
    }

    /** No copy of him but the world's one comes in (one saved with its chunk before he was placed again). */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        // (Not the one down in the DEEP WELL for a word: deepwell/DeepWellDaddy's, its own.)
        if (event.getEntity() instanceof DaddyLongLegsEntity daddy && event.getLevel() instanceof ServerLevel level
                && !com.omori.omorimod.deepwell.DeepWell.isIn(level)) {
            Data data = data(level.getServer());
            if (data.entity != null && !data.entity.equals(daddy.getUUID())) {
                event.setCanceled(true);
            }
        }
    }

    /** Talked to (there, not away): what he has found, given; or what can be asked of him; or that he is keeping it for someone. */
    static void talk(ServerPlayer player, DaddyLongLegsEntity daddy) {
        long now = player.serverLevel().getGameTime();
        if (daddy.doing(now) != DaddyLongLegsEntity.Doing.THERE || ForestStory.busy(player)) {
            return;
        }
        if (!JuiceUtil.isOmori(player)) {
            OmoriMessages.show(player, Component.literal("..."));
            return;
        }
        Data data = data(player.server);
        if (data.pending()) {
            if (data.left < 0 || now < data.back) {
                return;
            }
            if (!player.getUUID().equals(data.requester)) {
                ForestStory.beat(player, BUSY);
                return;
            }
            deliver(player, data);
            ForestStory.beat(player, BACK);
            return;
        }
        ForestStory.beat(player, menu(player).isEmpty() ? NOTHING : ASK);
    }

    /** One of his scenes over (ForestStory.finished): the menu after his question; gone after his goodbye; off the bridge. Whether it was his. */
    static boolean finished(ServerPlayer player, String beat) {
        switch (beat) {
            case ASK -> PacketDistributor.sendToPlayer(player, new DaddyMenuPayload(menu(player), fast(player)));
            case GOODBYE -> leave(player.server);
            case BRIDGE -> {
                leaveBridge(player.server);
                com.omori.omorimod.hangman.HiddenKeys.behindOnTheBridge(player);
            }
            case BACK, BUSY, NOTHING -> {
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    /** What came of his scenes (WhiteSpaceStory.act): off the bridge, or away after his goodbye. */
    public static void act(ServerPlayer player, SceneActionPayload.Action action) {
        // (Only from one whose scene of his it is: his words on the bridge, his goodbye. It was taken from anyone,
        // whatever was or was not being played for it.)
        String playing = ForestStory.playing(player);
        if (action == SceneActionPayload.Action.DADDY_LEAVE_BRIDGE && BRIDGE.equals(playing)) {
            leaveBridge(player.server);
        } else if (action == SceneActionPayload.Action.DADDY_LEAVE && GOODBYE.equals(playing)) {
            leave(player.server);
        }
    }

    // ---------------------------------------------------------------- what can be asked of him

    /**
     * What that player can ask of him: the CHARMS it hasn't got (quickest first), then what was lost (the newest first);
     * how long each takes him for that player (a quarter of it for one he is quicker for: {@link #fast}).
     */
    public static List<DaddyMenuPayload.Entry> menu(ServerPlayer player) {
        List<DaddyMenuPayload.Entry> out = new ArrayList<>();
        boolean fast = fast(player);
        CharmData has = CharmUtil.get(player);
        Charms.all().stream().filter(c -> finds(c.id()) && !has.has(c.id())).sorted(Comparator.comparingLong(DaddyLongLegs::charmTicks))
                .forEach(c -> out.add(new DaddyMenuPayload.Entry(CHARM, c.id(), ItemStack.EMPTY, 1, quick(charmTicks(c), fast), false)));
        Data data = data(player.server);
        for (int i = 0; i < data.lost.size() && i < SHOWN_MOST; i++) {
            Lost lost = data.lost.get(i);
            out.add(new DaddyMenuPayload.Entry(ITEM, "", lost.stack.copyWithCount(1), lost.count, quick(oneTicks(player.server, lost.stack), fast), lost.cleanup));
        }
        return out;
    }

    /**
     * Asked for (client/DaddyScreen: DaddyRequestPayload): that CHARM, or {@code count} of that lost thing (as many as
     * there are, at most). He says goodbye (then goes: {@link #leave}). Nothing if he is away, keeping something, or it
     * isn't there to be had.
     */
    public static void request(ServerPlayer player, int kind, String charmId, ItemStack item, long count) {
        ServerLevel level = player.serverLevel();
        Data data = data(player.server);
        DaddyLongLegsEntity daddy = here(level, data);
        long now = level.getGameTime();
        if (daddy == null || daddy.doing(now) != DaddyLongLegsEntity.Doing.THERE || data.pending() || player.distanceToSqr(daddy) > ASK_NEAR * ASK_NEAR
                || !JuiceUtil.isOmori(player)) {
            return;
        }
        if (kind == CHARM) {
            Charm charm = Charms.get(charmId);
            if (charm == null || !finds(charmId) || CharmUtil.get(player).has(charmId)) {
                return;
            }
            data.charm = charmId;
            data.item = ItemStack.EMPTY;
            data.count = 1;
            data.finding = quick(charmTicks(charm), fast(player));
        } else {
            Lost lost = find(data, item);
            if (lost == null || count < 1) {
                return;
            }
            long n = Math.min(count, lost.count);
            lost.count -= n;
            if (lost.count <= 0) {
                data.lost.remove(lost);
            }
            data.charm = "";
            data.item = lost.stack.copyWithCount(1);
            data.count = n;
            data.finding = scaled(quick(oneTicks(player.server, lost.stack), fast(player)), n);
        }
        data.fast = fast(player);
        data.requester = player.getUUID();
        data.asked = now;
        data.left = -1;
        data.back = -1;
        data.setDirty();
        ForestStory.beat(player, GOODBYE);
    }

    /** Gone for it (his goodbye over): glitching away, back when he has found it (the world's time). */
    static void leave(MinecraftServer server) {
        Data data = data(server);
        if (!data.pending() || data.left >= 0) {
            return;
        }
        long now = server.overworld().getGameTime();
        data.left = now;
        data.back = now + DaddyLongLegsEntity.GLITCH_TICKS + data.finding;
        data.setDirty();
        ServerLevel level = server.getLevel(Headspace.LEVEL);
        if (level != null) {
            Vec3 spot = spot();
            for (ServerPlayer p : level.players()) {
                if (p.distanceToSqr(spot) < 32 * 32) {
                    ForestStory.fx(p, "glitch_burst");
                }
            }
            place(level);
        }
    }

    /** What he found, to whoever asked for it (its CHARMS; its inventory, or at its feet). */
    private static void deliver(ServerPlayer player, Data data) {
        if (!data.charm.isEmpty()) {
            Charm charm = Charms.get(data.charm);
            CharmData has = CharmUtil.get(player);
            if (charm != null && !has.has(charm.id())) {
                CharmUtil.setAndSync(player, has.with(charm.id()));
            }
            if (charm != null) {
                OmoriMessages.show(player, Component.translatable("block.omori.watermelon.got", Component.literal(charm.name())));
            }
        } else if (!data.item.isEmpty()) {
            long left = data.count;
            int most = Math.max(1, data.item.getMaxStackSize());
            while (left > 0) {
                int n = (int) Math.min(most, left);
                ItemStack stack = data.item.copyWithCount(n);
                left -= n;
                if (!player.getInventory().add(stack) && !stack.isEmpty()) {
                    player.drop(stack, false);
                }
            }
            OmoriMessages.show(player, Component.translatable("block.omori.watermelon.got",
                    data.count > 1 ? Component.literal(data.count + " x ").append(data.item.getHoverName()) : data.item.getHoverName()));
        }
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.ITEM_GET.get(), SoundSource.PLAYERS, 1, 1);
        data.charm = "";
        data.item = ItemStack.EMPTY;
        data.fast = false;
        data.count = 0;
        data.requester = null;
        data.left = -1;
        data.back = -1;
        data.setDirty();
        place(player.serverLevel());
    }

    @Nullable
    private static DaddyLongLegsEntity here(ServerLevel level, Data data) {
        if (data.entity == null || level.dimension() != Headspace.LEVEL) {
            return null;
        }
        return level.getEntity(data.entity) instanceof DaddyLongLegsEntity daddy ? daddy : null;
    }

    // ---------------------------------------------------------------- what is lost

    /** A thing despawned (lying about too long): kept, with the others of its kind (the newest first). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onExpire(ItemExpireEvent event) {
        ItemEntity item = event.getEntity();
        if (event.getExtraLife() > 0 || !(item.level() instanceof ServerLevel level) || item.getItem().isEmpty()) {
            return;
        }
        lose(level.getServer(), item.getItem());
    }

    /**
     * A thing fallen into the void (gone as anything is past the world's bottom: Entity.checkBelowWorld, 64 under it):
     * kept too. (Not one merged into another there: nothing left of it.)
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (!(event.getEntity() instanceof ItemEntity item) || !(event.getLevel() instanceof ServerLevel level)
                || item.getRemovalReason() != Entity.RemovalReason.DISCARDED || item.getItem().isEmpty()
                || item.getY() >= level.getMinBuildHeight() - VOID_BELOW) {
            return;
        }
        lose(level.getServer(), item.getItem());
    }

    /** How far under the world's bottom (blocks) anything is gone into the void (Entity.checkBelowWorld). */
    private static final int VOID_BELOW = 64;

    /**
     * Whether TV GIRL, talked to by that player now, first asks about him (the user's line: is he a new friend of its, or a
     * sleep paralysis demon?): the first time each player talks to her once he has come to the playground (asked, then).
     */
    public static boolean tvGirlAsks(ServerPlayer player) {
        Data data = data(player.server);
        if (data.stage == 0 || !data.girlAsked.add(player.getUUID())) {
            return false;
        }
        data.setDirty();
        return true;
    }

    /** That, lost (kept: as many as there were). */
    public static void lose(MinecraftServer server, ItemStack stack) {
        lose(server, stack, false);
    }

    /** That, lost; {@code cleanup}: taken by an OMORI's PASSIVE CLEANUP (tvgirl/PassiveCleanup), its kind marked so from then on. */
    public static void lose(MinecraftServer server, ItemStack stack, boolean cleanup) {
        Data data = data(server);
        Lost lost = find(data, stack);
        if (lost == null) {
            lost = new Lost(stack.copyWithCount(1), 0);
        } else {
            data.lost.remove(lost);
        }
        lost.count += stack.getCount();
        lost.cleanup |= cleanup;
        data.lost.add(0, lost);
        data.setDirty();
    }

    @Nullable
    private static Lost find(Data data, ItemStack stack) {
        for (Lost lost : data.lost) {
            if (ItemStack.isSameItemSameComponents(lost.stack, stack)) {
                return lost;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- tests

    /** For tests: whether he has left the bridge; how many of that thing are kept lost; whether he is finding something, and when he is back. */
    public static boolean leftBridgeForTests(MinecraftServer server) {
        return data(server).stage != 0;
    }

    /** For tests: off his bridge at once, his words there taken as heard. */
    public static void offBridgeForTests(MinecraftServer server) {
        leaveBridge(server);
    }

    public static long lostForTests(MinecraftServer server, ItemStack stack) {
        Lost lost = find(data(server), stack);
        return lost == null ? 0 : lost.count;
    }

    /** For tests: whether that thing, lost, is marked as taken by a PASSIVE CLEANUP. */
    public static boolean cleanupForTests(MinecraftServer server, ItemStack stack) {
        Lost lost = find(data(server), stack);
        return lost != null && lost.cleanup;
    }

    /** For tests: how long (ticks) what he is finding takes him; whether he is finding it for one he is quicker for. */
    public static long findingTicksForTests(MinecraftServer server) {
        return data(server).finding;
    }

    public static boolean findingFastForTests(MinecraftServer server) {
        Data data = data(server);
        return data.pending() && data.fast;
    }

    public static boolean findingForTests(MinecraftServer server) {
        return data(server).pending();
    }

    /** For tests: back now (what he takes over), or as he was at first (on the bridge, nothing asked, nothing lost). */
    public static void hurryForTests(MinecraftServer server) {
        Data data = data(server);
        if (data.left >= 0) {
            long now = server.overworld().getGameTime();
            data.back = Math.max(data.left + DaddyLongLegsEntity.GLITCH_TICKS, now);
            data.setDirty();
            ServerLevel level = server.getLevel(Headspace.LEVEL);
            if (level != null) place(level);
        }
    }

    public static void resetForTests(MinecraftServer server) {
        Data data = data(server);
        data.stage = 0;
        data.bridgeLeft = -1;
        data.came = -1;
        data.charm = "";
        data.item = ItemStack.EMPTY;
        data.count = 0;
        data.requester = null;
        data.fast = false;
        data.left = data.back = -1;
        data.lost.clear();
        data.girlAsked.clear();
        data.setDirty();
        ServerLevel level = server.getLevel(Headspace.LEVEL);
        if (level != null) {
            Vec3 spot = spot();
            for (DaddyLongLegsEntity d : level.getEntitiesOfClass(DaddyLongLegsEntity.class, new AABB(spot, spot).inflate(64))) d.discard();
        }
        data.entity = null;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) tell(p, data);
    }

    // ---------------------------------------------------------------- the world's

    static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load, null), "omori_daddy_long_legs");
    }

    /** Something lost: one of it (its kind, as it was), and how many; whether any of it was taken by a PASSIVE CLEANUP. */
    static final class Lost {
        final ItemStack stack;
        long count;
        boolean cleanup;

        Lost(ItemStack stack, long count) {
            this.stack = stack;
            this.count = count;
        }
    }

    /**
     * Where he is (0: on the bridge; 1: at the playground: since he left it, when he came there), which of him is the
     * world's; what he is finding (a CHARM, or so many of a thing), for whom, since when it was asked, how long it
     * takes, when he left for it and when he is back; what is lost.
     */
    static final class Data extends SavedData {
        int stage;
        long bridgeLeft = -1, came = -1;
        @Nullable
        UUID entity, requester;
        String charm = "";
        ItemStack item = ItemStack.EMPTY;
        long count, finding, asked = -1, left = -1, back = -1;
        /** Whether what he is finding is for one he is quicker for (his countdown shows it: DaddyLongLegsEntity.fast). */
        boolean fast;
        final List<Lost> lost = new ArrayList<>();
        /** The players TV GIRL has asked about him (tvGirlAsks). */
        final java.util.Set<UUID> girlAsked = new java.util.HashSet<>();

        boolean pending() {
            return !charm.isEmpty() || !item.isEmpty();
        }

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data d = new Data();
            d.stage = tag.getInt("Stage");
            d.bridgeLeft = tag.contains("BridgeLeft") ? tag.getLong("BridgeLeft") : -1;
            d.came = tag.contains("Came") ? tag.getLong("Came") : -1;
            d.entity = tag.hasUUID("Entity") ? tag.getUUID("Entity") : null;
            d.requester = tag.hasUUID("Requester") ? tag.getUUID("Requester") : null;
            d.charm = tag.getString("Charm");
            d.item = tag.contains("Item") ? ItemStack.parseOptional(registries, tag.getCompound("Item")) : ItemStack.EMPTY;
            d.count = tag.getLong("Count");
            d.finding = tag.getLong("Finding");
            d.fast = tag.getBoolean("Fast");
            d.asked = tag.contains("Asked") ? tag.getLong("Asked") : -1;
            d.left = tag.contains("Left") ? tag.getLong("Left") : -1;
            d.back = tag.contains("Back") ? tag.getLong("Back") : -1;
            for (Tag t : tag.getList("Lost", Tag.TAG_COMPOUND)) {
                CompoundTag c = (CompoundTag) t;
                ItemStack stack = ItemStack.parseOptional(registries, c.getCompound("Item"));
                if (!stack.isEmpty()) {
                    Lost lost = new Lost(stack, c.getLong("Count"));
                    lost.cleanup = c.getBoolean("Cleanup");
                    d.lost.add(lost);
                }
            }
            for (Tag t : tag.getList("GirlAsked", Tag.TAG_INT_ARRAY)) {
                d.girlAsked.add(net.minecraft.nbt.NbtUtils.loadUUID(t));
            }
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putInt("Stage", stage);
            tag.putLong("BridgeLeft", bridgeLeft);
            tag.putLong("Came", came);
            if (entity != null) tag.putUUID("Entity", entity);
            if (requester != null) tag.putUUID("Requester", requester);
            tag.putString("Charm", charm);
            if (!item.isEmpty()) tag.put("Item", item.save(registries));
            tag.putLong("Count", count);
            tag.putLong("Finding", finding);
            tag.putBoolean("Fast", fast);
            tag.putLong("Asked", asked);
            tag.putLong("Left", left);
            tag.putLong("Back", back);
            ListTag list = new ListTag();
            for (Lost lost : this.lost) {
                CompoundTag c = new CompoundTag();
                c.put("Item", lost.stack.save(registries));
                c.putLong("Count", lost.count);
                if (lost.cleanup) c.putBoolean("Cleanup", true);
                list.add(c);
            }
            tag.put("Lost", list);
            ListTag asked = new ListTag();
            for (UUID id : girlAsked) {
                asked.add(net.minecraft.nbt.NbtUtils.createUUID(id));
            }
            tag.put("GirlAsked", asked);
            return tag;
        }
    }
}
