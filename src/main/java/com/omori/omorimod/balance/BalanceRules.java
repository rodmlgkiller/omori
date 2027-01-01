package com.omori.omorimod.balance;

import com.mojang.logging.LogUtils;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.exp.OmoriLevels;
import com.omori.omorimod.item.KnifeKind;
import com.omori.omorimod.stats.OmoriStats;
import com.omori.omorimod.stats.OmoriStatsConfig;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * What omori-balance.toml asks for (balance/BalanceConfig), done: what is recommended for it written in it each time it
 * changes, by hand or from the game; and, as a world opens or at once if one is open, OMORI's tables (omori-server.toml)
 * written for it if that is what is to be used, or as they come if it no longer is. Only then: those tables keep what
 * they were written for, and while it is what is asked for (nothing, for OMORI's own) whatever anyone makes of them by hand
 * stays. What changes in them is everyone's at once (stats/OmoriStatsApplier).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class BalanceRules {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** The last thing asked, the rest of an OMORI's stats then, and what it came to. */
    private record Answer(Balance.Asked asked, OmoriStats row, Balance.Reckoned reckoned) {
    }

    private static volatile Answer last;
    /** The game is loaded (its items are there to be read). */
    private static volatile boolean ready;
    /** Applied with no world open: written as one opens, whatever its tables were written for. */
    private static volatile boolean waiting;

    private BalanceRules() {
    }

    /** What is recommended for that (a moment's work the first time it is asked; its SPEED, LUCK, HIT and JUICE are the ones there are). */
    public static Balance.Reckoned recommended(Balance.Asked asked) {
        OmoriStats row = OmoriStats.forLevel(Balance.LEVEL);
        Answer known = last;
        if (known == null || !known.asked.equals(asked) || !known.row.equals(row)) {
            known = new Answer(asked, row, Balance.reckon(asked, row));
            last = known;
        }
        return known.reckoned;
    }

    /** OMORI's tables as they are now (no world open: as they come). */
    public static Balance.Tables now() {
        List<Integer> heart = new ArrayList<>(), attack = new ArrayList<>(), defense = new ArrayList<>();
        for (int level = OmoriLevels.MIN_LEVEL; level <= OmoriLevels.MAX_LEVEL; level++) {
            OmoriStats row = OmoriStats.forLevel(level);
            heart.add(row.heart());
            attack.add((int) Math.round(row.attack()));
            defense.add((int) Math.round(row.defense()));
        }
        return new Balance.Tables(heart, attack, defense, Arrays.stream(KnifeKind.values()).map(OmoriStatsConfig::knife).toList(), OmoriStatsConfig.basicLeast());
    }

    /** ...and for what the file says. */
    public static Balance.Reckoned recommended() {
        return recommended(BalanceConfig.counted().with(BalanceConfig.loadout()));
    }

    /** Whether the tables there are now were written by the game for a loadout (and not OMORI's own, or someone's). */
    public static boolean written() {
        return !OmoriStatsConfig.writtenFor().isEmpty();
    }

    /**
     * That chosen, and OMORI's tables written for it at once (with no world open: as one opens), even if they already were:
     * what was changed in them by hand since is lost.
     */
    public static void apply(BalanceConfig.Use use, Loadout loadout, BalanceConfig.Counted counted) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        waiting = server == null;
        BalanceConfig.choose(use, loadout, counted);
        if (server != null) {
            server.execute(() -> write(true));
        }
    }

    @SubscribeEvent
    public static void onLoaded(FMLLoadCompleteEvent event) {
        event.enqueueWork(() -> {
            ready = true;
            settle();
        });
    }

    /** The file changed, by hand or from the game. */
    @SubscribeEvent
    public static void onReloaded(ModConfigEvent.Reloading event) {
        if (ready && event.getConfig().getSpec() == BalanceConfig.SPEC) {
            settle();
        }
    }

    /** (Its tables loaded already; nobody in yet.) */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onServerStarts(ServerAboutToStartEvent event) {
        BalanceConfig.recommend(recommended());
        write(waiting);
        waiting = false;
    }

    private static void settle() {
        if (!BalanceConfig.unknown().isEmpty()) {
            LOGGER.warn("omori-balance.toml: there is no such item, so nothing is there: {}", String.join(", ", BalanceConfig.unknown()));
        }
        BalanceConfig.recommend(recommended());
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            server.execute(() -> write(false));
        }
    }

    /** OMORI's tables written for what is asked, if they are not yet ({@code again}: even so). Server thread. */
    private static void write(boolean again) {
        boolean loadout = BalanceConfig.use() == BalanceConfig.Use.LOADOUT;
        String whose = loadout ? BalanceConfig.words() : "", before = OmoriStatsConfig.writtenFor();
        if (!again && (loadout ? BalanceConfig.asked(before) : before.isEmpty())) {
            return;
        }
        if (loadout) {
            Balance.Tables tables = recommended().tables();
            OmoriStatsConfig.write(tables.heart(), tables.attack(), tables.defense(), tables.knives(), tables.basicLeast(), whose);
        } else {
            OmoriStatsConfig.writeAsItComes();
        }
        LOGGER.info("OMORI's stats written: {}", loadout ? whose : "as they come");
    }
}
