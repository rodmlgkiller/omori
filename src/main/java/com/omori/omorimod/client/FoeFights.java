package com.omori.omorimod.client;

import com.mojang.logging.LogUtils;
import com.omori.omorimod.balance.BalanceConfig;
import com.omori.omorimod.balance.FoeDuel;
import com.omori.omorimod.balance.Gear;
import com.omori.omorimod.balance.Loadout;
import com.omori.omorimod.foe.book.FoePlace;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.FoeSettings;
import com.omori.omorimod.foe.book.FoeSheet;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * The fights told of beside an enemy's settings (balance/FoeDuel), as it comes and as it is set: with whom, and the
 * reckoning of them, out of the way and each of them once.
 */
final class FoeFights {

    private static final Logger LOGGER = LogUtils.getLogger();
    /** Of the blows seen coming, how many of a hundred miss; the OMORI's level (0: that of the enemy); how many of them at once. */
    static int dodges = 50, omori, many = 1;
    /** What a player who is no OMORI has on: the STRENGTH screen's, as the file says it, and what it comes to. */
    static Loadout loadout = BalanceConfig.loadout();
    private static Gear gear = loadout.gear();

    private record Asked(FoeSettings settings, FoeSheet sheet, FoePlace place, int level, int many, FoeDuel.Rival rival) {
    }

    private static final int KEPT = 600;
    private static final Map<Asked, FoeDuel.Told> TOLD = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Asked, FoeDuel.Told> eldest) {
            return size() > KEPT;
        }
    };
    /** What was asked for as the last frame was drawn and is not known yet. */
    private static final Set<Asked> WANTED = new LinkedHashSet<>();
    private static boolean busy;

    private FoeFights() {
    }

    /** As a screen that tells of them is opened: what that player has on may be another by now. */
    static void look() {
        loadout = BalanceConfig.loadout();
        gear = loadout.gear();
    }

    /** The level one of them is taken to be of there: the middle of those it may be of (a boss: as near the OMORI's as it may be). */
    static int level(FoeSettings settings, FoeSheet sheet, FoePlace place, int omori) {
        FoeRules rules = new FoeRules(settings.about(sheet), sheet);
        int[] two = rules.levels(place);
        return sheet.boss ? rules.level(place, omori) : (two[0] + two[1] + 1) / 2;
    }

    /** The level of the OMORI it is fought by: what it is meant for, as it comes, unless another is asked for. */
    static int omoriLevel(FoeSheet sheet, FoePlace place) {
        if (omori > 0) {
            return omori;
        }
        int[] two = new FoeRules(FoeSettings.AS_IT_COMES, sheet).levels(place);
        return sheet.boss ? two[1] : (two[0] + two[1] + 1) / 2;
    }

    /** How that one goes, or null: not reckoned yet. {@code other}: with a player who is no OMORI, wearing what the STRENGTH screen says. */
    @Nullable
    static FoeDuel.Told told(FoeSettings settings, FoeSheet sheet, FoePlace place, boolean other) {
        int omori = omoriLevel(sheet, place);
        Asked asked = new Asked(settings.about(sheet), sheet, place, level(settings, sheet, place, omori), sheet.boss ? 1 : many,
                new FoeDuel.Rival(omori, other ? gear : null, dodges));
        FoeDuel.Told told = TOLD.get(asked);
        if (told == null) {
            WANTED.add(asked);
        }
        return told;
    }

    /** As a frame is drawn: the next of those asked for reckoned, and the rest forgotten (the next frame asks for them again if it wants them). */
    static void reckon() {
        if (!busy && !WANTED.isEmpty()) {
            Asked next = WANTED.iterator().next();
            busy = true;
            CompletableFuture.supplyAsync(() -> FoeDuel.reckon(next.settings, next.sheet, next.place, next.level, next.many, next.rival), Util.backgroundExecutor())
                    .whenCompleteAsync((told, failed) -> {
                        busy = false;
                        if (told != null) TOLD.put(next, told);
                        if (failed != null) LOGGER.error("A fight with {} could not be reckoned", next.sheet, failed);
                    }, Minecraft.getInstance());
        }
        WANTED.clear();
    }

    /** For tests: whether all that was asked for is told. */
    static boolean done() {
        return !busy && WANTED.isEmpty();
    }
}
