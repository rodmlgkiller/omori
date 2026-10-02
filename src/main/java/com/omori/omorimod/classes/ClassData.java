package com.omori.omorimod.classes;

import net.minecraft.nbt.CompoundTag;

import java.util.List;
import java.util.Map;

/** Per-player class record (same shape as SporeAdds' SporeIdentifierData, minus its SporeAdds-only fields). */
public class ClassData {

    public static final String NONE = "none";

    public static final List<String> VALID_IDS = List.of(
            "omori",
            NONE
    );

    /** Subclasses per class. A class missing from this map only accepts "none". */
    private static final Map<String, List<String>> SUBCLASSES = Map.of();

    private static final String TAG_CLASS = "ClassId";
    private static final String TAG_SUBCLASS = "SubclassId";

    private String currentIdentifier = NONE;
    private String currentSubclass = NONE;

    public static List<String> subclassesOf(String identifier) {
        return SUBCLASSES.getOrDefault(identifier, List.of(NONE));
    }

    public static boolean isValidSubclass(String identifier, String subclass) {
        return subclassesOf(identifier).contains(subclass);
    }

    public String getIdentifier() {
        return currentIdentifier;
    }

    public String getSubclass() {
        return currentSubclass;
    }

    /** Returns true only if the identifier is valid and actually changed. Resets the subclass when asked to. */
    public boolean setIdentifier(String newIdentifier, boolean resetSubclass) {
        if (newIdentifier == null || !VALID_IDS.contains(newIdentifier)) {
            return false;
        }
        if (newIdentifier.equals(this.currentIdentifier)) {
            return false;
        }

        this.currentIdentifier = newIdentifier;
        if (resetSubclass) {
            this.currentSubclass = NONE;
        }
        return true;
    }

    public boolean setIdentifier(String newIdentifier) {
        return setIdentifier(newIdentifier, true);
    }

    public void setSubclass(String newSubclass) {
        this.currentSubclass = newSubclass != null ? newSubclass : NONE;
    }

    public void saveNBTData(CompoundTag nbt) {
        nbt.putString(TAG_CLASS, currentIdentifier);
        nbt.putString(TAG_SUBCLASS, currentSubclass);
    }

    public void loadNBTData(CompoundTag nbt) {
        if (!nbt.contains(TAG_CLASS)) {
            return;
        }

        String loadedId = nbt.getString(TAG_CLASS);

        // A stored "none" never overwrites a class that is already set; unknown ids are ignored.
        if (loadedId.equals(NONE) && !this.currentIdentifier.equals(NONE)) {
            return;
        }
        if (VALID_IDS.contains(loadedId)) {
            this.currentIdentifier = loadedId;
        }

        if (nbt.contains(TAG_SUBCLASS)) {
            this.currentSubclass = nbt.getString(TAG_SUBCLASS);
        }
    }
}
