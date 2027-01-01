package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.balance.Armory;
import com.omori.omorimod.balance.Loadout;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Holder;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.fml.ModList;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * How the weapons and armors of any mod are named and drawn where one is chosen (BalanceScreen, GearPickScreen), in the
 * language the game is in. What another mod's thing fails at there (its name, its picture, with no world open) is its own: it
 * goes by its id, or with no picture, and nothing else comes of it.
 */
final class GearWords {

    private static final String KEY = "balance." + OmoriMod.MOD_ID + ".";
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Things whose picture could not be drawn. */
    private static final Set<Item> UNSEEN = new HashSet<>();

    private GearWords() {
    }

    /** A thing's name. */
    static String name(Item item) {
        try {
            return new ItemStack(item).getHoverName().getString();
        } catch (RuntimeException | LinkageError e) {
            return Loadout.id(item);
        }
    }

    /**
     * A whole armor's: Minecraft's own have theirs (balance.omori.armor.minecraft.iron); any other goes by what the names of
     * its pieces have in common ("Steel Helmet", "Steel Boots": STEEL; "Casco de acero", "Botas de acero": ACERO), or, if
     * that is nothing, by its material's.
     */
    static Component armor(Armory.Choice armor) {
        String key = KEY + "armor." + armor.id().toString().replace(':', '.');
        if (Language.getInstance().has(key)) {
            return Component.translatable(key);
        }
        String shared = shared(armor.items().stream().filter(item -> item != Items.AIR).map(GearWords::name).toList());
        return capitals(shared.isEmpty() ? armor.id().getPath().replace('_', ' ').replace('/', ' ') : shared);
    }

    /** What all of those names begin with, and what they end with, whole words of it ("de", "of the" and the like left out before it). */
    static String shared(List<String> names) {
        List<List<String>> words = names.stream().map(name -> List.of(name.strip().split("\\s+"))).toList();
        List<String> one = words.getFirst();
        int least = words.stream().mapToInt(List::size).min().orElse(0), front = 0, back = 0;
        while (front < least && same(words, front, false)) front++;
        while (back < least - front && same(words, back, true)) back++;
        List<String> shared = new ArrayList<>(one.subList(0, front));
        shared.addAll(one.subList(one.size() - back, one.size()));
        while (shared.size() > 1 && shared.getFirst().length() <= 3 && shared.getFirst().equals(shared.getFirst().toLowerCase(Locale.ROOT))) {
            shared.removeFirst();
        }
        if (!shared.isEmpty() || names.size() < 2) {
            return String.join(" ", shared);
        }
        // (Languages that write it all together: "Netherithelm", "Netheritstiefel".)
        String first = names.getFirst();
        int letters = 0;
        for (int i = 0; i < first.length(); i++) {
            int at = i;
            if (!names.stream().allMatch(name -> name.length() > at && name.charAt(at) == first.charAt(at))) break;
            letters++;
        }
        boolean latin = Character.UnicodeScript.of(first.codePointAt(0)) == Character.UnicodeScript.LATIN;
        return letters >= (latin ? 4 : 2) ? first.substring(0, letters).strip() : "";
    }

    private static boolean same(List<List<String>> words, int at, boolean fromTheEnd) {
        return words.stream().map(name -> name.get(fromTheEnd ? name.size() - 1 - at : at).toLowerCase(Locale.ROOT)).distinct().count() == 1;
    }

    /** The name of the mod that is whose. */
    static String mod(String namespace) {
        return ModList.get().getModContainerById(namespace).map(mod -> mod.getModInfo().getDisplayName()).orElse(namespace);
    }

    /** What else its things give, that counts for nothing in a fight of two: "+8% Speed, +0.2 Knockback Resistance" ("": nothing). */
    static String others(Loadout loadout) {
        record Kind(Holder<Attribute> attribute, AttributeModifier.Operation operation) {
        }
        Map<Kind, Double> all = new LinkedHashMap<>();
        loadout.others((attribute, modifier) -> all.merge(new Kind(attribute, modifier.operation()), modifier.amount(), Double::sum));
        List<String> words = new ArrayList<>();
        all.forEach((kind, much) -> {
            try {
                words.add(kind.attribute.value().toComponent(new AttributeModifier(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "all"), much, kind.operation),
                        TooltipFlag.NORMAL).getString());
            } catch (RuntimeException | LinkageError e) {
                words.add(kind.attribute.getRegisteredName());
            }
        });
        return String.join(", ", words);
    }

    static Component capitals(String words) {
        return Component.literal(words.toUpperCase(Locale.ROOT));
    }

    static Component number(double value) {
        return Component.literal(Loadout.number(value));
    }

    /** Its picture, if it can be drawn. */
    static void picture(GuiGraphics graphics, Item item, int x, int y) {
        if (item == Items.AIR || UNSEEN.contains(item)) {
            return;
        }
        PoseStack.Pose before = graphics.pose().last();
        try {
            graphics.renderItem(new ItemStack(item), x, y);
        } catch (RuntimeException | LinkageError e) {
            UNSEEN.add(item);
            LOGGER.warn("{} could not be drawn", Loadout.id(item), e);
            while (graphics.pose().last() != before) {
                graphics.pose().popPose();
            }
        }
    }
}
