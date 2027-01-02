package com.omori.omorimod.foe.book;

import com.omori.omorimod.foe.FoeKind;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

/**
 * All of OMORI's enemies there are in the mod, as they come (foe/book/FoeSheet), by where they are met: what can be set of them
 * (foe/book/FoesConfig), what the screen shows (client/FoesScreen). Whatever fights an OMORI has its sheet here.
 */
public final class FoeBook {

    private static final Map<String, FoeSheet> ALL = new LinkedHashMap<>();
    private static final Map<FoeKind, FoeSheet> OF_KIND = new ConcurrentHashMap<>();

    static {
        List<FoeSheet> sheets = new ArrayList<>();
        Stream.of(GlitchSheets.ALL, SomethingSheets.ALL, AbyssSheets.ALL, KiteSheets.ALL, FriendSheets.ALL, BlackSpaceSheets.ALL, StrangerSheets.ALL).forEach(sheets::addAll);
        // (By where they are first met; within each, as they are written.)
        sheets.sort(Comparator.comparing(FoeSheet::home));
        for (FoeSheet sheet : sheets) {
            if (ALL.put(sheet.id, sheet) != null || sheet.kind != null && OF_KIND.put(sheet.kind, sheet) != null) {
                throw new IllegalStateException("Two sheets of " + sheet.id);
            }
        }
    }

    private FoeBook() {
    }

    public static List<FoeSheet> all() {
        return List.copyOf(ALL.values());
    }

    @org.jetbrains.annotations.Nullable
    public static FoeSheet of(String id) {
        return ALL.get(id);
    }

    /** That kind's. (One not written here has one of nothing, that can't be set.) */
    public static FoeSheet of(FoeKind kind) {
        return OF_KIND.computeIfAbsent(kind, one -> FoeSheet.common(one.toString(), "", one));
    }
}
