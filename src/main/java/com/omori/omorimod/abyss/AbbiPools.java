package com.omori.omorimod.abyss;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.charm.Charm;
import com.omori.omorimod.charm.CharmData;
import com.omori.omorimod.charm.CharmUtil;
import com.omori.omorimod.charm.Charms;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsMap;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.item.KnifeKind;
import com.omori.omorimod.item.KnifeRules;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.neighbors.NeighborsRoom;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.whitespace.WhiteSpaceBlocks;
import com.omori.omorimod.whitespace.WhiteSpaceObject;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * ABBI's pools across HEADSPACE, one of her TENTACLES standing in each (OMORI's "TENTACLE" events and its texts,
 * sidequest_dreamworld_tentacle: "I am eight small pools... red tentacles... across HEADSPACE... I am bring...
 * offerings there"). As in OMORI:
 * <ul>
 * <li>before she is forgiven (switch 217, "Q- Abbi": TheAbyss.Abbi.SPARED), one just pokes out of the ground
 * ("A tentacle is poking out of the ground.", NEIGHBOR'S ROOM's line, the same for all of them);</li>
 * <li>once she is, used by an OMORI that has not got what it brings: "I am... a gift for you... DREAMER." (here she
 * calls it OMORI, in this and in her thanks: the user's), its gift given, forty frames, her poke, sixty more, "ABBI gave
 * you a ...", eighty more, and it sinks into its pool: an empty puddle from then on ("An empty puddle."). Whoever has
 * its gift already gets the first line, and it stays;</li>
 * <li>not forgiven (switch 1562, "Kill_Abbi": TheAbyss.Abbi.GONE), all of them are empty puddles.</li>
 * </ul>
 * Here each player has its own (the CHARMS are each player's): a pool is empty for those it has given to
 * (ModAttachments.ABBI_POOLS, told to its client with ABBI's fate: AbyssStatePayload), its TENTACLE there for the others.
 * <p>
 * OMORI places seven (its eighth, the COUGH MASK's, has its line but no event), most of them in places that are not
 * here (ORANGE OASIS, CATTAIL FIELD, SNOWGLOBE MOUNTAIN, SWEETHEART's castle, the UNDERWATER HIGHWAY), and three of them
 * bring OMORI's friends their weapons. Here there are five, with what they bring OMORI itself (the user's): NEIGHBOR'S
 * ROOM's (map 88, event 20; AUBREY's BASEBALL BAT there: the COUGH MASK here, the line nobody says in OMORI) and four in
 * the Vast Forest: the EAST COAST's own (map 102, event 4, where OMORI has it; KEL's BASKETBALL there: the HEADBAND
 * here, of the CATTAIL FIELD's: cattails grow on that coast), and three more by the ways on to where OMORI has theirs
 * (the user's: "colocalos donde consideres del vast forest"): the PRETTY BOW's at the foot of the ladder to OTHERWORLD
 * (SNOWGLOBE MOUNTAIN is past it), the CHEF'S HAT's where the train to ORANGE OASIS is waited for, and the RED KNIFE's
 * at the end of PYREFLY FOREST, by the way on to SWEETHEART's castle (its TORTURE ROOM has it).
 * <p>
 * Each is a block (WhiteSpaceObject.NR_TENTACLE, drawn by client/PoolTentacle: its pool flat on the ground, the
 * TENTACLE standing in it, turned to whoever looks), NEIGHBOR'S ROOM's set by its room, the forest's by their maps
 * (Headspace.ensureMap).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class AbbiPools {

    private static final String KEY = "abyss." + OmoriMod.MOD_ID + ".pool.";
    /** What the pool with the RED KNIFE brings (the others: a CHARM's id). */
    public static final String RED_KNIFE = "red_knife";

    /** One: its name (lang, commands), what it brings, the map it is in (88: NEIGHBOR'S ROOM) and its tile there. */
    public record Pool(int index, String key, String gift, int map, int tx, int ty) {
        public int bit() {
            return 1 << index;
        }

        public boolean bringsKnife() {
            return gift.equals(RED_KNIFE);
        }
    }

    public static final List<Pool> POOLS = List.of(
            new Pool(0, "neighbors_room", "cough_mask", Headspace.NEIGHBORS_ROOM, 9, 22),
            new Pool(1, "east_coast", "headband", 102, 13, 15),
            new Pool(2, "otherworld_ladder", "pretty_bow", 117, 34, 30),
            // (By the lamp and the flowers south of the station's square, where the user put it, 2026-12-13: "el tentaculo
            // [...] deberia estar en /execute in omori:vast_forest run tp @s 3930.39 1.00 48.03": that block's tile.)
            new Pool(3, "train_station", "chefs_hat", 105, 13, 32),
            new Pool(4, "pyrefly_forest", RED_KNIFE, 160, 19, 5));

    /**
     * OMORI's waits between what happens (sixtieths of a second there, ticks here): her line (OMORI waits for it to be
     * closed; here lines close by themselves: the time this one takes), the gift, forty frames to her poke, sixty more
     * to "ABBI gave you...", eighty more to her TENTACLE going under.
     */
    static final int GIVEN_AT = 56, POKE_AT = GIVEN_AT + 13, GAVE_AT = POKE_AT + 20, SINKS_AT = GAVE_AT + 27;
    /** How far from its pool (blocks) whoever is being given to may go before the rest happens at once. */
    private static final double STAYS_NEAR = 24;
    /**
     * Her poke and her TENTACLE going under, OMORI's own sounds as its event plays them: GEN_Poke (volume 90), and
     * se_evil2 (10) with SE_humphrey_down (90), all three at their own pitch (100).
     */
    private static final String POKE = "abyss.gen_poke", UNDER = "abyss.se_humphrey_down", EERIE = "abyss.se_evil2";

    /** Someone being given a pool's offering: which, since when (the server's ticks), how far it has got. */
    private static final class Giving {
        final Pool pool;
        final int since;
        boolean given, poked, told;

        Giving(Pool pool, int since) {
            this.pool = pool;
            this.since = since;
        }
    }

    private static final Map<UUID, Giving> GIVING = new HashMap<>();
    private static final BlockPos[] AT = new BlockPos[POOLS.size()];

    private AbbiPools() {
    }

    // ---------------------------------------------------------------- where

    public static ResourceKey<Level> levelOf(Pool pool) {
        return pool.map() == Headspace.NEIGHBORS_ROOM ? NeighborsRoom.LEVEL : Headspace.LEVEL;
    }

    /** The block its TENTACLE stands in (NEIGHBOR'S ROOM's: as its room sets it; the forest's: its tile's first block). */
    public static BlockPos pos(Pool pool) {
        BlockPos at = AT[pool.index()];
        if (at == null) {
            if (pool.map() == Headspace.NEIGHBORS_ROOM) {
                at = NeighborsRoom.THINGS.stream().filter(thing -> thing.object() == WhiteSpaceObject.NR_TENTACLE).findFirst().orElseThrow().pos();
            } else {
                HsWorld.Placement in = HsWorld.placement(pool.map());
                at = new BlockPos(in.blockX(pool.tx()), in.y() + 1 + 2 * Headspace.map(pool.map()).level(pool.tx(), pool.ty()), in.blockZ(pool.ty()));
            }
            AT[pool.index()] = at;
        }
        return at;
    }

    /** The pool whose TENTACLE's block that is (none: one set down by hand, just a TENTACLE). */
    @Nullable
    public static Pool at(@Nullable Level level, BlockPos pos) {
        if (level == null) {
            return null;
        }
        ResourceKey<Level> in = level.dimension();
        if (in != NeighborsRoom.LEVEL && in != Headspace.LEVEL) {
            return null;
        }
        for (Pool pool : POOLS) {
            if (levelOf(pool) == in && pos(pool).equals(pos)) {
                return pool;
            }
        }
        return null;
    }

    /** A map's pools (Headspace.ensureMap: as the map's other blocks, without its height). */
    public static void place(Map<BlockPos, BlockState> blocks, int id, HsWorld.Placement at, HsMap map) {
        for (Pool pool : POOLS) {
            if (pool.map() == id) {
                blocks.put(new BlockPos(at.blockX(pool.tx()), 1 + 2 * map.level(pool.tx(), pool.ty()), at.blockZ(pool.ty())),
                        WhiteSpaceBlocks.object(WhiteSpaceObject.NR_TENTACLE).defaultBlockState());
            }
        }
    }

    // ---------------------------------------------------------------- each player's

    /** That player's pools that have given (their bits: the server's). */
    public static int mask(Player player) {
        return player.getData(ModAttachments.ABBI_POOLS);
    }

    /** Whether that player's knife is the RED KNIFE already (item/KnifeRules: whichever its knife was, it is that one since). */
    public static boolean hasRedKnife(Player player) {
        return KnifeRules.kind(player) == KnifeKind.RED;
    }

    /** Whether that pool is an empty puddle for that player: it has given to it, or ABBI was not forgiven. */
    public static boolean emptyFor(Player player, Pool pool) {
        if (player.level().isClientSide) {
            return AbyssStatePayload.abbiGone() || (AbyssStatePayload.knownPools() & pool.bit()) != 0;
        }
        if ((mask(player) & pool.bit()) != 0) {
            // (Till its TENTACLE has sunk it still stands there for it, as its client shows it.)
            Giving giving = GIVING.get(player.getUUID());
            return giving == null || giving.pool != pool;
        }
        return TheAbyss.abbi(player.getServer()) == TheAbyss.Abbi.GONE;
    }

    /** Whether the TENTACLE at that block is not there for whoever asks (its block's shapes: WhiteSpaceObjectBlock). */
    public static boolean emptyFor(CollisionContext context, BlockPos pos) {
        if (!(context instanceof EntityCollisionContext entity) || !(entity.getEntity() instanceof Player player)) {
            return false;
        }
        Pool pool = at(player.level(), pos);
        return pool != null && emptyFor(player, pool);
    }

    /** Whether that player has what the pool brings already. */
    public static boolean has(Player player, Pool pool) {
        return pool.bringsKnife() ? hasRedKnife(player) : CharmUtil.get(player).has(pool.gift());
    }

    /** What it brings, as OMORI writes it. */
    public static Component giftName(Pool pool) {
        Charm charm = pool.bringsKnife() ? null : Charms.get(pool.gift());
        return charm == null ? Component.translatable(KEY + RED_KNIFE) : Component.literal(charm.name());
    }

    /**
     * A player's pools as before any gave (her RED KNIFE taken back too: its knife the one it had worn its own into
     * again): /abyss tentacles reset, the tests. The CHARMS they gave stay its own.
     */
    public static void reset(ServerPlayer player) {
        GIVING.remove(player.getUUID());
        player.setData(ModAttachments.ABBI_POOLS, 0);
        KnifeRules.takeRed(player);
        TheAbyss.sync(player);
    }

    // ---------------------------------------------------------------- used

    /** One of her TENTACLES (or the puddle it left) used by a player. */
    public static void use(ServerPlayer player, BlockPos pos) {
        if (GIVING.containsKey(player.getUUID())) {
            // (An offering on its way to it: nothing else till that TENTACLE has sunk.)
            return;
        }
        Pool pool = at(player.level(), pos);
        if (pool != null && emptyFor(player, pool)) {
            OmoriMessages.show(player, Component.translatable(KEY + "empty"));
            return;
        }
        if (pool != null && TheAbyss.abbi(player.server) == TheAbyss.Abbi.SPARED && JuiceUtil.isOmori(player) && !has(player, pool)) {
            GIVING.put(player.getUUID(), new Giving(pool, player.server.getTickCount()));
            OmoriMessages.show(player, Component.translatable("abyss." + OmoriMod.MOD_ID + ".abbi.name"), Component.translatable(KEY + "gift"));
            return;
        }
        OmoriMessages.show(player, Component.translatable("neighbors." + OmoriMod.MOD_ID + ".tentacle"));
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || GIVING.isEmpty()) {
            return;
        }
        Giving giving = GIVING.get(player.getUUID());
        if (giving == null) {
            return;
        }
        int since = player.server.getTickCount() - giving.since;
        boolean away = !player.isAlive() || player.level().dimension() != levelOf(giving.pool)
                || player.distanceToSqr(pos(giving.pool).getCenter()) > STAYS_NEAR * STAYS_NEAR;
        if (away) {
            // (Gone off in the middle of it: it has its gift, and finds the puddle empty.)
            given(player, giving);
            GIVING.remove(player.getUUID());
            TheAbyss.sync(player);
            return;
        }
        if (since >= GIVEN_AT) {
            given(player, giving);
        }
        if (since >= POKE_AT && !giving.poked) {
            giving.poked = true;
            player.playNotifySound(TheAbyss.sound(POKE), SoundSource.NEUTRAL, 0.9F, 1F);
        }
        if (since >= GAVE_AT && !giving.told) {
            giving.told = true;
            OmoriMessages.show(player, Component.translatable(KEY + "gave", giftName(giving.pool)));
            // (OMORI's "Treasure Received", common event 303, right after the line.)
            ModSounds.playAt(player, ModSounds.ITEM_GET);
        }
        if (since >= SINKS_AT) {
            GIVING.remove(player.getUUID());
            player.playNotifySound(TheAbyss.sound(EERIE), SoundSource.NEUTRAL, 0.1F, 1F);
            player.playNotifySound(TheAbyss.sound(UNDER), SoundSource.NEUTRAL, 0.9F, 1F);
            // (Its client sees it sink now: till then it stood there for it.)
            TheAbyss.sync(player, giving.pool.bit());
        }
    }

    /** What the pool brings, now that player's; the pool an empty puddle for it (its client is told as it sinks). */
    private static void given(ServerPlayer player, Giving giving) {
        if (giving.given) {
            return;
        }
        giving.given = true;
        Pool pool = giving.pool;
        int mask = mask(player) | pool.bit();
        if (pool.bringsKnife()) {
            // (Its knife is the RED KNIFE from now on, whichever it had worn its own into: that one gone, as in OMORI.)
            KnifeRules.become(player, KnifeKind.RED);
        } else {
            CharmData charms = CharmUtil.get(player);
            Charm charm = Charms.get(pool.gift());
            if (charm != null && !charms.has(charm.id())) {
                CharmUtil.setAndSync(player, charms.with(charm.id()));
            }
        }
        player.setData(ModAttachments.ABBI_POOLS, mask);
    }

    /** Leaving in the middle of it: the rest of it at once. */
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Giving giving = GIVING.remove(event.getEntity().getUUID());
        if (giving != null && event.getEntity() instanceof ServerPlayer player) {
            given(player, giving);
        }
    }

    /** Whether one of them is giving that player its offering right now (the tests). */
    public static boolean givingTo(Player player) {
        return GIVING.containsKey(player.getUUID());
    }
}
