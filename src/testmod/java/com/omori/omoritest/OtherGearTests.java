package com.omori.omoritest;

import com.omori.omorimod.balance.Armory;
import com.omori.omorimod.balance.Balance;
import com.omori.omorimod.balance.BalanceConfig;
import com.omori.omorimod.balance.BalanceRules;
import com.omori.omorimod.balance.Gear;
import com.omori.omorimod.balance.Loadout;
import com.omori.omorimod.balance.Worn;
import com.omori.omorimod.client.BalanceScreen;
import com.omori.omorimod.client.GearNumbersScreen;
import com.omori.omorimod.client.GearPickScreen;
import com.omori.omorimod.item.KnifeKind;
import com.omori.omorimod.item.ShinyKnifeItem;
import com.omori.omorimod.stats.OmoriStats;
import com.omori.omorimod.stats.OmoriStatsConfig;
import com.omori.omorimod.testplayer.TestPlayers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredItem;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

import static com.omori.omoritest.BalanceTests.*;
import static com.omori.omoritest.ConfigScreenTests.language;
import static com.omori.omoritest.ConfigScreenTests.openConfig;
import static com.omori.omoritest.OmoriTestMod.*;

/**
 * The test mod's sections (OmoriTestMod) of how strong an OMORI is made for the weapons and armors of other mods (the user's,
 * 2027-01-01: "en el calculador de fuerza hacer que admita armas y armaduras de otros mods"), with those of a mod that is not
 * (MakeBelieveGear), each made its own way:
 * <ul>
 * <li>balance.gear: what there is to choose, what each says it gives, an OMORI even with it;</li>
 * <li>balance.gear_list, .gear_numbers, .gear_mine: chosen on a list, looked for, written by hand, what one wears taken;</li>
 * <li>balance.gear_file: in the file; balance.gear_title: with no world open; balance.gear_duels: real ones;</li>
 * <li>balance.mods, .mods_worn, .mods_duels: real mods' (only if they are there: run-test/mods), looked at, every one of them put on, and fought
 * with.</li>
 * </ul>
 */
final class OtherGearTests {

    private static final BalanceConfig.Use OMORI = BalanceConfig.Use.OMORI, LOADOUT = BalanceConfig.Use.LOADOUT;

    private OtherGearTests() {
    }

    static void sections(Minecraft mc) {
        choices();
        list(mc);
        numbers(mc);
        mine(mc);
        file();
        title(mc);
        real(mc);
        duels("balance.gear_duels", List.of(new Duels("another mod's carver and steel, Sharpness 4, Protection 3", worn(MakeBelieveGear.CARVER.get(), 4, 3), EVEN, false),
                new Duels("a gun and more health, by hand", worn(MakeBelieveGear.GUN.get(), 0, 0).with(Map.of(Gear.Stat.DAMAGE, 14.0, Gear.Stat.SWINGS, 2.0, Gear.Stat.HEALTH, 60.0)), EVEN, false),
                new Duels("a hammer that hits for 40, whole armor of 60", worn(MakeBelieveGear.HAMMER.get(), 5, 4).with(Map.of(Gear.Stat.DAMAGE, 40.0, Gear.Stat.ARMOR, 60.0,
                        Gear.Stat.TOUGHNESS, 30.0, Gear.Stat.HEALTH, 100.0)), EVEN, false)));
    }

    private static List<Item> items(List<DeferredItem<Item>> pieces) {
        return Stream.concat(pieces.stream().map(DeferredItem::get), Collections.nCopies(4, Items.AIR).stream()).limit(4).toList();
    }

    /** That in the hand, and the make-believe steel armor. */
    private static Loadout worn(Item weapon, int sharpness, int protection) {
        return new Loadout(weapon, sharpness, items(MakeBelieveGear.STEEL), List.of(protection, protection, protection, protection));
    }

    // ---------------------------------------------------------------- what there is

    private static Armory.Choice of(List<Armory.Choice> all, Item item) {
        return all.stream().filter(choice -> choice.items().equals(List.of(item))).findFirst().orElse(null);
    }

    private static boolean is(Armory.Choice choice, Armory.Kind kind, double damage, double swings) {
        boolean so = choice != null && choice.kind() == kind && (kind == Armory.Kind.UNTOLD || Math.abs(choice.gear().damage() - damage) < 1e-4 && Math.abs(choice.gear().swings() - swings) < 1e-4);
        if (!so) LOGGER.info("[OMORITEST] (not {} {} {}: {})", kind, damage, swings, choice);
        return so;
    }

    private static boolean gives(Gear gear, double armor, double toughness, double health) {
        boolean so = near(gear.armor(), armor) && near(gear.toughness(), toughness) && near(gear.health(), health);
        if (!so) LOGGER.info("[OMORITEST] (not {} {} {}: {})", armor, toughness, health, gear);
        return so;
    }

    private static void choices() {
        section("balance.gear");
        step(1, () -> {
            long from = System.nanoTime();
            Armory armory = Armory.look();
            double took = (System.nanoTime() - from) / 1e6;
            LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] ARMORY;%.1f ms;%d weapons (%d of them that and nothing else);%d %d %d %d pieces;%d whole armors", took, armory.weapons().size(),
                    Armory.arms(armory.weapons()).size(), armory.pieces().get(0).size(), armory.pieces().get(1).size(), armory.pieces().get(2).size(), armory.pieces().get(3).size(), armory.armors().size()));
            check("all the things there are looked through in no time", took < 1000);
            List<Armory.Choice> weapons = armory.weapons();
            check("a knife made as a tool, told to be a weapon by its tags: a weapon, 4.5 a hit, 2 a second", is(of(weapons, MakeBelieveGear.CARVER.get()), Armory.Kind.ARMS, 4.5, 2));
            check("a hammer that is a pickaxe: a tool, 9 a hit, 0.8 a second", is(of(weapons, MakeBelieveGear.HAMMER.get()), Armory.Kind.TOOL, 9, 0.8));
            check("a gun, a sword put together of parts, one that fails at telling: there, and told that they do not say", Stream.of(MakeBelieveGear.GUN, MakeBelieveGear.MODULAR, MakeBelieveGear.BROKEN)
                    .allMatch(item -> is(of(weapons, item.get()), Armory.Kind.UNTOLD, 0, 0)));
            check("Minecraft's: swords, axes, the trident and the mace are weapons, its pickaxes tools, its bows do not say", is(of(weapons, Items.NETHERITE_SWORD), Armory.Kind.ARMS, 8, 1.6)
                    && is(of(weapons, Items.DIAMOND_AXE), Armory.Kind.ARMS, 9, 1) && is(of(weapons, Items.TRIDENT), Armory.Kind.ARMS, 9, 1.1) && is(of(weapons, Items.MACE), Armory.Kind.ARMS, 6, 0.6)
                    && is(of(weapons, Items.NETHERITE_PICKAXE), Armory.Kind.TOOL, 6, 1.2) && is(of(weapons, Items.BOW), Armory.Kind.UNTOLD, 0, 0) && is(of(weapons, Items.CROSSBOW), Armory.Kind.UNTOLD, 0, 0));
            check("...and nothing that is none: no bread, no boat, no shield, none of OMORI's knives; of this mod, the GARDEN SHEARS", Stream.of(Items.BREAD, Items.OAK_BOAT, Items.SHIELD, Items.WATER_BUCKET,
                    Items.STICK).allMatch(item -> of(weapons, item) == null) && weapons.stream().noneMatch(choice -> choice.item() instanceof ShinyKnifeItem)
                    && weapons.stream().filter(choice -> choice.mod().equals("omori")).map(choice -> choice.id().getPath()).toList().equals(List.of("garden_shears")));
            Armory.Choice steel = armory.armor(items(MakeBelieveGear.STEEL)), diver = armory.armor(items(MakeBelieveGear.DIVER)), bone = armory.armor(items(MakeBelieveGear.BONE));
            check("a whole armor that gives health besides: 20, toughness 4, health 28", steel != null && gives(steel.gear(), 20, 4, 28) && steel.id().equals(MakeBelieveGear.id("steel")));
            check("an armor of two pieces is one too", diver != null && gives(diver.gear(), 7, 0, 20));
            check("...and what is worn and is no armor as Minecraft makes it", bone != null && gives(bone.gear(), 6, 0, 20) && bone.id().equals(MakeBelieveGear.id("bone")));
            List<Item> royal = MakeBelieveGear.ROYAL.stream().map(DeferredItem::get).toList();
            check("two armors of one material are two", armory.armor(List.of(royal.get(0), royal.get(1), Items.AIR, Items.AIR)) != null
                    && armory.armor(List.of(royal.get(2), royal.get(3), Items.AIR, Items.AIR)) != null);
            check("Minecraft's six", armory.armors().stream().filter(choice -> choice.mod().equals("minecraft") && !choice.nothing()).map(choice -> choice.id().getPath()).sorted().toList()
                    .equals(List.of("chainmail", "diamond", "gold", "iron", "leather", "netherite")));
            check("what is worn and gives nothing that counts is there, and told so", of(armory.pieces().get(1), Items.ELYTRA).kind() == Armory.Kind.UNTOLD
                    && of(armory.pieces().get(0), Items.CARVED_PUMPKIN).kind() == Armory.Kind.UNTOLD);
            check("none of each first", Stream.concat(Stream.of(weapons, armory.armors()), armory.pieces().stream()).allMatch(all -> all.getFirst().nothing() && all.getFirst().kind() == Armory.Kind.ARMS));
        });
        step(1, () -> {
            OmoriStats row = OmoriStats.forLevel(Balance.LEVEL);
            boolean even = true, could = true;
            Loadout gun = worn(MakeBelieveGear.GUN.get(), 0, 0).with(Map.of(Gear.Stat.DAMAGE, 14.0, Gear.Stat.SWINGS, 2.0));
            for (Loadout gear : List.of(worn(MakeBelieveGear.CARVER.get(), 4, 3), worn(MakeBelieveGear.HAMMER.get(), 5, 4), gun, gun.withWeapon(MakeBelieveGear.HAMMER.get()).with(Map.of(
                    Gear.Stat.DAMAGE, 40.0, Gear.Stat.ARMOR, 60.0, Gear.Stat.TOUGHNESS, 30.0, Gear.Stat.HEALTH, 100.0)), gun.with(Map.of(Gear.Stat.DAMAGE, 150.0, Gear.Stat.SWINGS, 2.0,
                    Gear.Stat.ARMOR, 80.0, Gear.Stat.TOUGHNESS, 40.0, Gear.Stat.PROTECTION, 20.0, Gear.Stat.HEALTH, 400.0)), gun.with(Gear.Stat.DAMAGE, 1000))) {
                Balance.Asked asked = EVEN.with(gear);
                long from = System.nanoTime();
                Balance.Reckoned reckoned = Balance.reckon(asked, row);
                double took = (System.nanoTime() - from) / 1e9;
                Balance.Tables tables = reckoned.tables();
                LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] OTHERS;%s;%s;%d;%d;%.2f;%.2f;%.1f;%.1f;%.2f", gear.words(), gear.numbers(), tables.heart().getLast(), tables.defense().getLast(),
                        tables.hit(Balance.LEVEL, KnifeKind.RED), tables.basicLeast(), reckoned.seconds(), reckoned.wins(), took));
                even &= Math.abs(reckoned.wins() - 50) < 5;
                could &= sound(tables) && tables.heart().getLast() <= 1024 && tables.hit(Balance.LEVEL, KnifeKind.RED) <= 2048;
            }
            check("an OMORI for each, by what they say or what is written by hand: even with every one of them, however strong", even);
            check("...and no more HEART nor a harder hit than the game lets anyone have", could);
        });
        step(1, () -> {
            // Written by hand, what nobody could bring down, what brings anyone down at once: an answer there is all the same, and soon.
            OmoriStats row = OmoriStats.forLevel(Balance.LEVEL);
            boolean could = true, soon = true;
            int tallest = 0;
            for (Map<Gear.Stat, Double> numbers : List.of(Map.of(Gear.Stat.DAMAGE, 8.0, Gear.Stat.HEALTH, 2000.0), Map.of(Gear.Stat.DAMAGE, 0.1, Gear.Stat.HEALTH, 100000.0),
                    Map.of(Gear.Stat.DAMAGE, 100000.0, Gear.Stat.SWINGS, 20.0, Gear.Stat.HEALTH, 100000.0), Map.of(Gear.Stat.DAMAGE, 0.1, Gear.Stat.SWINGS, 0.05, Gear.Stat.HEALTH, 1.0),
                    Map.of(Gear.Stat.DAMAGE, 20.0, Gear.Stat.ARMOR, 1000.0, Gear.Stat.TOUGHNESS, 1000.0, Gear.Stat.PROTECTION, 20.0, Gear.Stat.HEALTH, 1000.0))) {
                Loadout gear = worn(MakeBelieveGear.GUN.get(), 0, 0).with(numbers);
                Balance.Asked asked = EVEN.with(gear);
                long from = System.nanoTime();
                Balance.Reckoned reckoned = Balance.reckon(asked, row);
                double worth = Balance.worth(reckoned.tables(), row, asked), took = (System.nanoTime() - from) / 1e9;
                Balance.Tables tables = reckoned.tables();
                LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] BEYOND;%s;%d;%d;%.2f;%.2f;%.1f;%.1f;x%.2f;%.2f", gear.numbers(), tables.heart().getLast(), tables.defense().getLast(),
                        tables.hit(Balance.LEVEL, KnifeKind.RED), tables.basicLeast(), reckoned.seconds(), reckoned.wins(), worth, took));
                could &= sound(tables) && tables.heart().getLast() <= 1024 && tables.hit(Balance.LEVEL, KnifeKind.RED) <= 2048 && tables.basicLeast() >= 0;
                soon &= took < 3;
                tallest = Math.max(tallest, tables.heart().getLast());
            }
            check("past all measure, written by hand: no more than the game lets anyone have, 1024 of HEART for who would need more", could && tallest == 1024);
            check("...and reckoned in no time", soon);
        });
    }

    // ---------------------------------------------------------------- on the screen

    private static BalanceScreen balance(Minecraft mc) {
        return mc.screen instanceof BalanceScreen screen ? screen : null;
    }

    private static GearPickScreen pick(Minecraft mc) {
        return mc.screen instanceof GearPickScreen screen ? screen : null;
    }

    private static GearNumbersScreen written(Minecraft mc) {
        return mc.screen instanceof GearNumbersScreen screen ? screen : null;
    }

    /** What is typed, as the keyboard sends it: each key pressed, and its letter. */
    private static void type(Minecraft mc, String text) {
        for (char letter : text.toCharArray()) {
            char key = Character.toUpperCase(letter);
            if (key >= 'A' && key <= 'Z' || key >= '0' && key <= '9' || key == ' ') {
                mc.screen.keyPressed(key, 0, 0);
            }
            mc.screen.charTyped(letter, 0);
        }
    }

    private static boolean pointed(Minecraft mc, Item... items) {
        Armory.Choice at = pick(mc) == null ? null : pick(mc).pointed();
        boolean so = at != null && at.items().equals(List.of(items));
        if (!so) LOGGER.info("[OMORITEST] (pointed at {}, of {})", at, pick(mc) == null ? mc.screen : pick(mc).seen());
        return so;
    }

    private static boolean pointed(Minecraft mc, List<Item> items) {
        return pointed(mc, items.toArray(Item[]::new));
    }

    /** That row of OMORI's strength opened, by its key. */
    private static void opens(Minecraft mc, String row) {
        step(2, () -> {
            balance(mc).pointAt(row);
            press(GLFW.GLFW_KEY_Z);
            // (Its letter comes after it, and is nobody's.)
            mc.screen.charTyped('z', 0);
        });
        step(3, () -> check("(" + row + ": opened, nothing typed in it)", row.equals("numbers") ? written(mc) != null : pick(mc) != null && pick(mc).kind().equals(row)));
    }

    private static void strength(Minecraft mc, String code) {
        language(mc, code);
        step(5, () -> openConfig(mc));
        step(5, () -> ConfigScreenTests.press(code.equals("es_es") ? "Fuerza de OMORI" : "OMORI's strength"));
        until(400, "(OMORI's strength, in " + code + ")", () -> balance(mc) != null && balance(mc).told());
    }

    private static void list(Minecraft mc) {
        section("balance.gear_list");
        serverCheck(1, "(netherite chosen, not in use)", player -> {
            BalanceRules.apply(OMORI, NETHERITE, EVEN);
            return true;
        });
        List<Item> steel = items(MakeBelieveGear.STEEL);
        for (String code : new String[]{"en_us", "es_es"}) {
            boolean spanish = code.equals("es_es");
            strength(mc, code);
            opens(mc, "armor");
            step(2, () -> {
                LOGGER.info("[OMORITEST] {} armors: {}", code, pick(mc).seen());
                check("the armors: under each mod's name, Minecraft's first, the one there is pointed at", pointed(mc, NETHERITE.armor()) && pick(mc).seen().get(1).equals("[Minecraft]")
                        && pick(mc).seen().containsAll(spanish ? List.of("ACERO", "BUZO", "REAL ROJO", "REAL AZUL", "BONE") : List.of("STEEL", "DIVER", "RED ROYAL", "BLUE ROYAL", "BONE")));
                screenshot("omoritest_gear_armor_" + code + ".png");
            });
            step(1, () -> {
                type(mc, spanish ? "acero" : "steel");
                check("typed: what is called that", pointed(mc, steel));
            });
            step(3, () -> screenshot("omoritest_gear_armor_typed_" + code + ".png"));
            step(1, () -> press(GLFW.GLFW_KEY_ENTER));
            step(1, () -> check("ENTER: chosen, all of it", balance(mc) != null && balance(mc).loadout().equals(NETHERITE.withArmor(steel))));
            until(400, "...and told", () -> balance(mc).told());
            step(3, () -> screenshot("omoritest_gear_steel_" + code + ".png"));
            opens(mc, "weapon");
            step(2, () -> {
                LOGGER.info("[OMORITEST] {} weapons: {}", code, pick(mc).seen());
                check("the weapons: the knife among them, no tool, nothing that does not say what it does", pointed(mc, Items.NETHERITE_SWORD) && pick(mc).seen().contains(spanish ? "TALLADOR" : "CARVER")
                        && Stream.of("MARTILLO DE YUNQUE", "ANVIL HAMMER", "PISTOLA INVENTADA", "MAKE-BELIEVE GUN", "ARCO", "BOW").noneMatch(pick(mc).seen()::contains));
                screenshot("omoritest_gear_weapon_" + code + ".png");
            });
            step(1, () -> {
                type(mc, spanish ? "yunque martillo" : "hammer anvil");
                check("looked for, in any order: the hammer, a tool", pointed(mc, MakeBelieveGear.HAMMER.get()));
            });
            step(3, () -> screenshot("omoritest_gear_tool_" + code + ".png"));
            if (!spanish) {
                step(1, () -> press(GLFW.GLFW_KEY_ESCAPE));
                step(1, () -> check("ESC: as it was", balance(mc) != null && balance(mc).loadout().equals(NETHERITE.withArmor(steel))));
                step(1, () -> mc.setScreen(null));
                continue;
            }
            step(1, () -> {
                press(GLFW.GLFW_KEY_DELETE);
                check("DELETE: nothing typed, all of them again", pointed(mc, Items.NETHERITE_SWORD) && pick(mc).seen().size() > 12);
                type(mc, "zzqx no hay");
                check("...nothing like that: none", pick(mc).pointed() == null && pick(mc).seen().isEmpty());
                press(GLFW.GLFW_KEY_ENTER);
                check("...and ENTER does nothing", pick(mc) != null);
            });
            step(3, () -> screenshot("omoritest_gear_nothing_es_es.png"));
            step(1, () -> {
                press(GLFW.GLFW_KEY_DELETE);
                type(mc, "omori test harness");
                check("by its mod's name: all of its, the one that fails at its name by its id", pick(mc).seen().stream().filter(name -> !name.startsWith("[")).toList().equals(List.of("TALLADOR",
                        "MARTILLO DE YUNQUE", "HOJA POR PIEZAS", "PISTOLA INVENTADA", "OMORITEST:BROKEN_BLADE")));
            });
            step(3, () -> screenshot("omoritest_gear_mod_es_es.png"));
            step(1, () -> {
                press(GLFW.GLFW_KEY_DELETE);
                press(GLFW.GLFW_KEY_TAB);
                press(GLFW.GLFW_KEY_HOME);
                press(GLFW.GLFW_KEY_DOWN);
                List<Armory.Choice> order = new ArrayList<>();
                for (int i = 2; i < pick(mc).seen().size(); i++) {
                    order.add(pick(mc).pointed());
                    press(GLFW.GLFW_KEY_DOWN);
                }
                boolean falls = true;
                for (int i = 1; i < order.size(); i++) falls &= order.get(i).hits() <= order.get(i - 1).hits() + 1e-9;
                check("TAB: the strongest first (" + order.getFirst().id() + "), no mod's name between them", falls && order.size() > 12 && pick(mc).seen().stream().noneMatch(name -> name.startsWith("[")));
                press(GLFW.GLFW_KEY_HOME);
            });
            step(3, () -> screenshot("omoritest_gear_strongest_es_es.png"));
            step(1, () -> {
                press(GLFW.GLFW_KEY_TAB);
                press(GLFW.GLFW_KEY_END);
                Armory.Choice last = pick(mc).pointed();
                press(GLFW.GLFW_KEY_DOWN);
                boolean round = pick(mc).pointed().nothing();
                press(GLFW.GLFW_KEY_RIGHT);
                boolean first = pick(mc).pointed().item() == Items.WOODEN_SWORD;
                press(GLFW.GLFW_KEY_RIGHT);
                boolean next = !pick(mc).pointed().mod().equals("minecraft");
                press(GLFW.GLFW_KEY_LEFT);
                check("END, HOME, one end after the other; left and right, from one mod to the next", !last.nothing() && round && first && next && pick(mc).pointed().mod().equals("minecraft"));
            });
            // The mouse: a wheel, a row under it, a click.
            step(1, () -> {
                press(GLFW.GLFW_KEY_HOME);
                double[] at = pick(mc).rowForTests();
                mc.screen.mouseScrolled(at[0], at[1], 0, -1);
                Armory.Choice under = pick(mc).pointed();
                mc.screen.mouseMoved(at[0], at[1] + 1);
                boolean same = pick(mc).pointed() == under && !under.nothing();
                mc.screen.mouseClicked(at[0], at[1], GLFW.GLFW_MOUSE_BUTTON_LEFT);
                check("the wheel, the one under the mouse, a click: chosen", same && balance(mc) != null && balance(mc).loadout().weapon() == under.item());
            });
            // What does not say what it does: where to write it.
            opens(mc, "weapon");
            step(1, () -> {
                type(mc, "pistola");
                check("a gun found", pointed(mc, MakeBelieveGear.GUN.get()));
            });
            step(3, () -> screenshot("omoritest_gear_gun_es_es.png"));
            step(1, () -> press(GLFW.GLFW_KEY_ENTER));
            until(400, "...chosen, with no Sharpness, and told where what it does is written", () -> balance(mc) != null && balance(mc).told()
                    && balance(mc).loadout().weapon() == MakeBelieveGear.GUN.get() && balance(mc).loadout().sharpness() == 0);
            step(3, () -> screenshot("omoritest_gear_gun_chosen_es_es.png"));
            step(1, () -> press(GLFW.GLFW_KEY_Z));
            step(2, () -> check("...there, with Z", written(mc) != null));
            step(1, () -> press(GLFW.GLFW_KEY_ESCAPE));
            // A piece of it, with its accents or without.
            opens(mc, "helmet");
            step(1, () -> {
                type(mc, "MASCARA");
                check("a piece looked for without its accents", pointed(mc, MakeBelieveGear.BONE.getFirst().get()));
            });
            step(3, () -> screenshot("omoritest_gear_helmet_es_es.png"));
            step(1, () -> press(GLFW.GLFW_KEY_ENTER));
            step(1, () -> check("...worn, the rest of it as it was", balance(mc).loadout().armor().equals(List.of(MakeBelieveGear.BONE.getFirst().get(), steel.get(1), steel.get(2), steel.get(3)))));
            step(1, () -> mc.setScreen(null));
        }
    }

    private static void numbers(Minecraft mc) {
        section("balance.gear_numbers");
        serverCheck(1, "(a gun and steel chosen)", player -> {
            BalanceRules.apply(OMORI, worn(MakeBelieveGear.GUN.get(), 0, 0), EVEN);
            return true;
        });
        strength(mc, "es_es");
        opens(mc, "numbers");
        step(1, () -> {
            check("what it says: a bare hand's hits, armor 20, toughness 4, health 28", written(mc).loadout().gear().equals(new Gear(1, 0, 4, 20, 4, 0, 28)));
            screenshot("omoritest_gear_numbers_said_es_es.png");
        });
        step(1, () -> {
            written(mc).pointAt(Gear.Stat.DAMAGE);
            type(mc, "14,5");
        });
        step(3, () -> screenshot("omoritest_gear_numbers_typing_es_es.png"));
        step(1, () -> {
            check("(not taken till it is done)", written(mc).loadout().byHand().isEmpty());
            press(GLFW.GLFW_KEY_ENTER);
            check("typed, ENTER: 14.5 a hit", written(mc).loadout().byHand().equals(Map.of(Gear.Stat.DAMAGE, 14.5)));
            press(GLFW.GLFW_KEY_RIGHT);
            press(GLFW.GLFW_KEY_RIGHT);
            press(GLFW.GLFW_KEY_LEFT);
            check("right and left: by halves", written(mc).loadout().gear().damage() == 15);
            press(GLFW.GLFW_KEY_DOWN);
            press(GLFW.GLFW_KEY_DOWN);
            type(mc, "2");
            press(GLFW.GLFW_KEY_DOWN);
            check("typed and on to the next: taken too", written(mc).loadout().gear().swings() == 2);
            double[] more = written(mc).rowForTests(Gear.Stat.ARMOR, 1), less = written(mc).rowForTests(Gear.Stat.HEALTH, -1);
            mc.screen.mouseClicked(more[0], more[1], GLFW.GLFW_MOUSE_BUTTON_LEFT);
            mc.screen.mouseClicked(less[0], less[1], GLFW.GLFW_MOUSE_BUTTON_LEFT);
            mc.screen.mouseScrolled(less[0], less[1], 0, -1);
            check("a click on > and on <, the wheel: armor 21, health 26", written(mc).loadout().gear().equals(new Gear(15, 0, 2, 21, 4, 0, 26)));
            press(GLFW.GLFW_KEY_RIGHT);
            press(GLFW.GLFW_KEY_RIGHT);
            check("what the things say is not by hand", written(mc).loadout().byHand().equals(Map.of(Gear.Stat.DAMAGE, 15.0, Gear.Stat.SWINGS, 2.0, Gear.Stat.ARMOR, 21.0)));
            type(mc, "999999999");
            press(GLFW.GLFW_KEY_ENTER);
            check("no more than can be", written(mc).loadout().gear().health() == Gear.Stat.HEALTH.most);
            press(GLFW.GLFW_KEY_DELETE);
            check("DELETE: as they say", written(mc).loadout().gear().health() == 28);
        });
        step(3, () -> screenshot("omoritest_gear_numbers_by_hand_es_es.png"));
        step(1, () -> press(GLFW.GLFW_KEY_X));
        Loadout by = worn(MakeBelieveGear.GUN.get(), 0, 0).with(Map.of(Gear.Stat.DAMAGE, 15.0, Gear.Stat.SWINGS, 2.0, Gear.Stat.ARMOR, 21.0));
        until(400, "back: taken, and told for them", () -> balance(mc) != null && balance(mc).told() && balance(mc).loadout().equals(by));
        step(3, () -> screenshot("omoritest_gear_by_hand_es_es.png"));
        step(1, () -> {
            balance(mc).pointAt("button.0");
            press(GLFW.GLFW_KEY_Z);
        });
        serverUntil(60, "APPLY: OMORI's tables written for them, and what for in words", player -> BalanceRules.written() && has(player, recommended(by))
                && OmoriStatsConfig.writtenFor().contains("omoritest:gun, omoritest:steel_helmet, ") && OmoriStatsConfig.writtenFor().contains("(15 + 0 a hit, 2 hits a second, armor 21, toughness 4, "
                + "protection 0, health 28 (by hand: damage, attackSpeed, armor))") && BalanceConfig.loadout().equals(by));
        step(1, () -> {
            balance(mc).pointAt("weapon");
            press(GLFW.GLFW_KEY_RIGHT);
            check("another weapon: what was written of the one before is gone, what was of its armor not", balance(mc).loadout().byHand().equals(Map.of(Gear.Stat.ARMOR, 21.0)));
            balance(mc).pointAt("armor");
            press(GLFW.GLFW_KEY_RIGHT);
            check("...another armor: nothing by hand", balance(mc).loadout().byHand().isEmpty());
        });
        opens(mc, "numbers");
        step(1, () -> {
            written(mc).pointAt(Gear.Stat.PROTECTION);
            type(mc, "12");
            press(GLFW.GLFW_KEY_ENTER);
            for (int i = 0; i < 2; i++) press(GLFW.GLFW_KEY_DOWN);
            press(GLFW.GLFW_KEY_ENTER);
            check("ALL AS THEY SAY: nothing by hand", written(mc).loadout().byHand().isEmpty());
            press(GLFW.GLFW_KEY_RIGHT);
            press(GLFW.GLFW_KEY_ENTER);
            check("DONE: back", balance(mc) != null);
            mc.setScreen(null);
        });
        strength(mc, "en_us");
        opens(mc, "numbers");
        step(3, () -> screenshot("omoritest_gear_numbers_en_us.png"));
        int scale = mc.options.guiScale().get();
        for (int size : new int[]{1, 2, 3, 4}) {
            step(1, () -> setGuiScale(size));
            step(3, () -> screenshot("omoritest_gear_numbers_scale_" + size + ".png"));
        }
        step(1, () -> press(GLFW.GLFW_KEY_X));
        opens(mc, "weapon");
        for (int size : new int[]{4, 3, 2, 1}) {
            step(1, () -> setGuiScale(size));
            step(3, () -> screenshot("omoritest_gear_list_scale_" + size + ".png"));
        }
        step(1, () -> {
            setGuiScale(scale);
            mc.setScreen(null);
        });
        serverCheck(1, "(OMORI's own)", player -> {
            BalanceRules.apply(OMORI, NETHERITE, EVEN);
            return true;
        });
    }

    // ---------------------------------------------------------------- what one wears

    private static Holder<Enchantment> enchantment(LivingEntity of, ResourceKey<Enchantment> key) {
        return of.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(key);
    }

    private static void wears(LivingEntity player, boolean armed) {
        for (int i = 0; i < Loadout.PIECES.size(); i++) {
            ItemStack piece = new ItemStack(MakeBelieveGear.STEEL.get(i).get());
            piece.enchant(enchantment(player, MakeBelieveGear.WARD), 2);
            player.setItemSlot(Loadout.PIECES.get(i), piece);
        }
        if (armed) {
            ItemStack blade = MakeBelieveGear.modular(11);
            blade.enchant(enchantment(player, MakeBelieveGear.KEEN), 3);
            player.setItemSlot(EquipmentSlot.MAINHAND, blade);
        }
    }

    private static void mine(Minecraft mc) {
        section("balance.gear_mine");
        Fighter[] two = new Fighter[2];
        serverCheck(1, "(a player with a sword put together of parts, that mod's enchantments, three hearts of another mod's and something drunk, and one before it)", player -> {
            two[0] = Fighter.player(player.serverLevel(), new Vec3(1004.5, -60, 1004.5), 0, NOTHING);
            two[1] = Fighter.player(player.serverLevel(), new Vec3(1004.5, -60, 1006.5), 180, NOTHING);
            wears(two[0], true);
            wears(two[1], false);
            two[0].getAttribute(Attributes.MAX_HEALTH).addPermanentModifier(new AttributeModifier(ResourceLocation.fromNamespaceAndPath("othermod", "heart"), 6, AttributeModifier.Operation.ADD_VALUE));
            two[0].addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 2000, 1));
            two[0].addEffect(new MobEffectInstance(MobEffects.HEALTH_BOOST, 2000, 1));
            return true;
        });
        Map<Gear.Stat, Double> what = Map.of(Gear.Stat.DAMAGE, 12.0, Gear.Stat.SHARPNESS, 6.0, Gear.Stat.SWINGS, 1.6, Gear.Stat.PROTECTION, 16.0, Gear.Stat.HEALTH, 34.0);
        serverCheck(70, "what it wears taken: its things, and, by hand, what they do not say of their kind; not what it drank", player -> {
            Loadout worn = Worn.of(two[0]);
            LOGGER.info("[OMORITEST] WORN;{};{}", worn.words(), worn.numbers());
            return two[0].getMaxHealth() == 42 && worn.equals(new Loadout(MakeBelieveGear.MODULAR.get(), 0, items(MakeBelieveGear.STEEL), List.of(0, 0, 0, 0), what));
        });
        serverCheck(1, "...and a hit of its takes what that comes to", player -> {
            two[0].removeAllEffects();
            two[1].whole();
            Gear gives = Worn.of(two[0]).gear(), takes = Worn.of(two[1]).gear();
            float before = two[1].getHealth();
            two[0].attack(two[1]);
            double took = before - two[1].getHealth(), said = takes.takes(gives.damage() + gives.sharpness());
            LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] HIT;%.3f taken;%.3f reckoned", took, said));
            return took > 1 && Math.abs(took - said) < 0.01;
        });
        serverCheck(1, "(they go; the same on whoever plays)", player -> {
            for (Fighter one : two) TestPlayers.leave(one);
            BalanceRules.apply(OMORI, NETHERITE, EVEN);
            return true;
        });
        commands(1, "class @s none");
        serverCheck(5, "(worn)", player -> {
            wears(player, true);
            return true;
        });
        Map<Gear.Stat, Double> all = Map.of(Gear.Stat.DAMAGE, 12.0, Gear.Stat.SHARPNESS, 6.0, Gear.Stat.SWINGS, 1.6, Gear.Stat.PROTECTION, 16.0);
        step(20, () -> {
            Loadout seen = Worn.of(mc.player);
            LOGGER.info("[OMORITEST] WORN;on a client;{};{}", seen.words(), seen.numbers());
            check("on a server of someone else's: what each thing is, as it is, but for what only that server knows", seen.weapon() == MakeBelieveGear.MODULAR.get()
                    && seen.byHand().equals(Map.of(Gear.Stat.DAMAGE, 12.0, Gear.Stat.SWINGS, 1.6)));
        });
        for (String code : new String[]{"es_es", "en_us"}) {
            strength(mc, code);
            step(1, () -> {
                balance(mc).pointAt("button.2");
                press(GLFW.GLFW_KEY_Z);
            });
            until(400, "COPY MY GEAR: all of it", () -> balance(mc).told() && balance(mc).loadout().equals(new Loadout(MakeBelieveGear.MODULAR.get(), 0, items(MakeBelieveGear.STEEL),
                    List.of(0, 0, 0, 0), all)));
            step(3, () -> screenshot("omoritest_gear_mine_" + code + ".png"));
            opens(mc, "numbers");
            step(3, () -> screenshot("omoritest_gear_mine_numbers_" + code + ".png"));
            step(1, () -> mc.setScreen(null));
        }
        commands(1, "clear @s", "class @s omori", "omoriexp @s level 50", "omoriknife set red_knife");
        serverCheck(1, "(OMORI's own)", player -> {
            BalanceRules.apply(OMORI, NETHERITE, EVEN);
            return true;
        });
    }

    // ---------------------------------------------------------------- its file; no world

    private static void file() {
        section("balance.gear_file");
        step(1, () -> check("(omori-balance.toml written by hand: a mod's weapon, a helmet of a mod that is not there, two numbers)", byHand(Map.of("use", "\"LOADOUT\"",
                "weapon", "\"omoritest:carver\"", "helmet", "\"nosuchmod:helmet\"", "damage", "7.5", "health", "40.0"))));
        Loadout written = NETHERITE.withWeapon(MakeBelieveGear.CARVER.get()).withPiece(0, Items.AIR).with(Map.of(Gear.Stat.DAMAGE, 7.5, Gear.Stat.HEALTH, 40.0));
        serverUntil(600, "its file: seen, and OMORI's tables written for it", player -> BalanceConfig.loadout().equals(written) && BalanceRules.written() && has(player, recommended(written)));
        serverCheck(1, "...in words: the weapon, no helmet, what was written by hand", player -> {
            LOGGER.info("[OMORITEST] {}", OmoriStatsConfig.writtenFor());
            return OmoriStatsConfig.writtenFor().contains("omoritest:carver (Sharpness 5), minecraft:netherite_chestplate (Protection 4)") && OmoriStatsConfig.writtenFor().contains("7.5 + 3 a hit")
                    && OmoriStatsConfig.writtenFor().contains("health 40 (by hand: damage, health)");
        });
        step(30, () -> check("(-1 again: as they say)", byHand(Map.of("damage", "-1", "health", "-1.0", "helmet", "\"\""))));
        Loadout said = written.with(Map.of());
        serverUntil(600, "...as they say", player -> BalanceConfig.loadout().equals(said) && has(player, recommended(said)));
        // Tables written before it told what a loadout comes to (the 2027-01-01's first), and then touched by hand.
        serverCheck(1, "(tables written in the words there were before)", player -> {
            Balance.Tables now = BalanceRules.now();
            List<Integer> heart = new ArrayList<>(now.heart());
            heart.set(49, 777);
            String old = OmoriStatsConfig.writtenFor().replaceFirst(" \\([^()]* a hit, [^()]*\\);", ";");
            LOGGER.info("[OMORITEST] {}", old);
            boolean other = !old.equals(OmoriStatsConfig.writtenFor());
            OmoriStatsConfig.write(heart, now.attack(), now.defense(), now.knives(), now.basicLeast(), old);
            BalanceConfig.SPEC.save();
            return other;
        });
        serverCheck(40, "...are left as they are", player -> player.getMaxHealth() == 777 && !OmoriStatsConfig.writtenFor().contains(" a hit, "));
        serverCheck(1, "(OMORI's own)", player -> {
            BalanceRules.apply(OMORI, NETHERITE, EVEN);
            return true;
        });
        serverUntil(40, "...as it comes", BalanceTests::asItComes);
    }

    private static void title(Minecraft mc) {
        section("balance.gear_title");
        language(mc, "en_us");
        boolean[] went = new boolean[5];
        int[] at = {0};
        step(5, () -> throughTheTitle(mc, tick -> {
            if (tick == 30) {
                openConfig(mc);
            } else if (tick == 40) {
                ConfigScreenTests.press("OMORI's strength");
            } else if (tick > 40 && at[0] == 0 && balance(mc) != null && balance(mc).told()) {
                at[0] = tick;
                balance(mc).pointAt("weapon");
                press(GLFW.GLFW_KEY_ENTER);
                went[0] = pick(mc) != null;
            } else if (at[0] > 0 && tick == at[0] + 5) {
                grab(mc, "omoritest_gear_title_list.png");
                type(mc, "carver");
                went[1] = pointed(mc, MakeBelieveGear.CARVER.get());
            } else if (at[0] > 0 && tick == at[0] + 10) {
                press(GLFW.GLFW_KEY_ENTER);
                went[2] = balance(mc) != null && balance(mc).loadout().weapon() == MakeBelieveGear.CARVER.get();
                balance(mc).pointAt("numbers");
                press(GLFW.GLFW_KEY_Z);
                written(mc).pointAt(Gear.Stat.HEALTH);
                type(mc, "30");
                press(GLFW.GLFW_KEY_ENTER);
            } else if (at[0] > 0 && tick == at[0] + 15) {
                grab(mc, "omoritest_gear_title_numbers.png");
                press(GLFW.GLFW_KEY_X);
                went[3] = balance(mc) != null && balance(mc).loadout().equals(NETHERITE.withWeapon(MakeBelieveGear.CARVER.get()).with(Gear.Stat.HEALTH, 30));
                balance(mc).pointAt("button.0");
                press(GLFW.GLFW_KEY_Z);
                went[4] = BalanceConfig.use() == LOADOUT && !BalanceRules.written();
                press(GLFW.GLFW_KEY_X);
            }
            return at[0] > 0 && tick >= at[0] + 20;
        }));
        until(1200, "(the world left, its screens used from the title, and back)", () -> mc.player != null && mc.level != null && mc.screen == null && mc.player.tickCount > 40);
        step(1, () -> check("with no world open: the list, looked through, and one chosen; a number by hand; kept (" + java.util.Arrays.toString(went) + ")", went[0] && went[1] && went[2] && went[3] && went[4]));
        Loadout chosen = NETHERITE.withWeapon(MakeBelieveGear.CARVER.get()).with(Gear.Stat.HEALTH, 30);
        serverUntil(40, "...OMORI's tables written for it as the world opens", player -> BalanceRules.written() && has(player, recommended(chosen)));
        serverCheck(1, "(OMORI's own)", player -> {
            BalanceRules.apply(OMORI, NETHERITE, EVEN);
            return true;
        });
        serverUntil(40, "...as it comes", BalanceTests::asItComes);
    }

    private static void grab(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), message -> {
        });
    }

    // ---------------------------------------------------------------- real mods'

    /** Every weapon, armor and piece there is, on a player: counted by the game as the list says it? And a real hit with it, or on it: what a mod does then by its own code is told in the log. */
    private static void everyOne() {
        section("balance.mods_worn");
        Fighter[] two = new Fighter[2];
        serverCheck(1, "(a player to try them on, and one to be hit, who lasts)", player -> {
            two[0] = Fighter.player(player.serverLevel(), new Vec3(1004.5, -60, 1004.5), 0, NOTHING);
            two[1] = Fighter.player(player.serverLevel(), new Vec3(1004.5, -60, 1006.5), 180, NOTHING);
            two[1].getAttribute(Attributes.MAX_HEALTH).addPermanentModifier(new AttributeModifier(MakeBelieveGear.id("lasts"), 900, AttributeModifier.Operation.ADD_VALUE));
            return true;
        });
        serverCheck(70, "every weapon, armor and piece there is, on a player: what the game counts of it is what the list says", player -> {
            Armory all = Armory.look();
            List<Loadout> things = new ArrayList<>();
            all.weapons().stream().filter(OtherGearTests::told).forEach(weapon -> things.add(NOTHING.withWeapon(weapon.item())));
            all.armors().stream().filter(OtherGearTests::told).forEach(armor -> things.add(NOTHING.withArmor(armor.items())));
            for (int i = 0; i < Loadout.PIECES.size(); i++) {
                int piece = i;
                all.pieces().get(i).stream().filter(OtherGearTests::told).forEach(worn -> things.add(NOTHING.withPiece(piece, worn.item())));
            }
            int otherwise = 0, itself = 0;
            for (Loadout thing : things) {
                two[0].wears(thing);
                Loadout worn = Worn.of(two[0]);
                if (!worn.equals(thing)) {
                    otherwise++;
                    LOGGER.info("[OMORITEST] OTHERWISE;{};{};{}", thing.words(), thing.numbers(), worn.numbers());
                }
                boolean weapon = thing.weapon() != Items.AIR;
                Fighter hurt = two[weapon ? 1 : 0];
                two[0].whole();
                two[1].whole();
                two[0].ready();
                float before = hurt.getHealth();
                if (weapon) {
                    two[0].attack(hurt);
                } else {
                    hurt.hurt(player.serverLevel().damageSources().playerAttack(two[1]), 10);
                }
                double took = before - hurt.getHealth(), said = weapon ? thing.says().damage() : thing.says().takes(10);
                if (Math.abs(took - said) > 0.01) {
                    itself++;
                    LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] BYITSELF;%s;%.2f taken;%.2f said", thing.words(), took, said));
                }
            }
            LOGGER.info("[OMORITEST] EVERYONE;{} things;{} counted otherwise;{} hit or bear by their mod's own code", things.size(), otherwise, itself);
            for (Fighter one : two) TestPlayers.leave(one);
            return otherwise == 0 && itself < things.size() / 10;
        });
    }

    private static boolean told(Armory.Choice choice) {
        return !choice.nothing() && choice.kind() != Armory.Kind.UNTOLD;
    }

    private static void real(Minecraft mc) {
        everyOne();
        section("balance.mods");
        if (!Stream.of("immersive_armors", "create_ironworks", "farmersdelight", "hybrid_aquatic").allMatch(ModList.get()::isLoaded)) {
            return;
        }
        for (String code : new String[]{"es_es", "en_us"}) {
            serverCheck(1, "(netherite chosen, not in use)", player -> {
                BalanceRules.apply(OMORI, NETHERITE, EVEN);
                return true;
            });
            strength(mc, code);
            opens(mc, "armor");
            step(2, () -> {
                LOGGER.info("[OMORITEST] REAL;{};armors;{}", code, pick(mc).seen());
                screenshot("omoritest_mods_armor_" + code + "_0.png");
            });
            for (int page = 1; page <= 3; page++) {
                int n = page;
                step(1, () -> press(GLFW.GLFW_KEY_PAGE_DOWN));
                step(2, () -> screenshot("omoritest_mods_armor_" + code + "_" + n + ".png"));
            }
            step(1, () -> press(GLFW.GLFW_KEY_TAB));
            step(1, () -> press(GLFW.GLFW_KEY_HOME));
            step(2, () -> screenshot("omoritest_mods_armor_" + code + "_strongest.png"));
            step(1, () -> {
                press(GLFW.GLFW_KEY_TAB);
                type(mc, "immersive warrior");
            });
            step(2, () -> screenshot("omoritest_mods_armor_" + code + "_warrior.png"));
            step(1, () -> press(GLFW.GLFW_KEY_ENTER));
            opens(mc, "weapon");
            step(2, () -> {
                LOGGER.info("[OMORITEST] REAL;{};weapons;{}", code, pick(mc).seen());
                screenshot("omoritest_mods_weapon_" + code + "_0.png");
            });
            for (int page = 1; page <= 4; page++) {
                int n = page;
                step(1, () -> press(GLFW.GLFW_KEY_PAGE_DOWN));
                step(2, () -> screenshot("omoritest_mods_weapon_" + code + "_" + n + ".png"));
            }
            step(1, () -> press(GLFW.GLFW_KEY_TAB));
            step(1, () -> press(GLFW.GLFW_KEY_HOME));
            step(2, () -> screenshot("omoritest_mods_weapon_" + code + "_strongest.png"));
            step(1, () -> {
                press(GLFW.GLFW_KEY_TAB);
                // (That mod is not in Spanish.)
                type(mc, "steel sword");
            });
            step(2, () -> screenshot("omoritest_mods_weapon_" + code + "_steel.png"));
            step(1, () -> press(GLFW.GLFW_KEY_ENTER));
            until(400, "(chosen, and told)", () -> balance(mc) != null && balance(mc).told());
            step(3, () -> screenshot("omoritest_mods_chosen_" + code + ".png"));
            opens(mc, "numbers");
            step(3, () -> screenshot("omoritest_mods_numbers_" + code + ".png"));
            step(1, () -> press(GLFW.GLFW_KEY_X));
            opens(mc, "helmet");
            step(2, () -> screenshot("omoritest_mods_helmet_" + code + ".png"));
            step(1, () -> press(GLFW.GLFW_KEY_ESCAPE));
            step(1, () -> mc.setScreen(null));
        }
        duels("balance.mods_duels", List.of(new Duels("the steel sword of Create Ironworks' and the reinforced diving suit of Hybrid Aquatic's, Sharpness 3, Protection 2",
                        theirs("create_ironworks:steel_sword", 3, 2, "hybrid_aquatic:reinforced_diving", "helmet", "suit", "leggings", "boots"), EVEN, false),
                new Duels("the netherite knife of Farmer's Delight's and the heavy armor of Immersive Armors', Sharpness 5, Protection 4",
                        theirs("farmersdelight:netherite_knife", 5, 4, "immersive_armors:heavy", "helmet", "chestplate", "leggings", "boots"), EVEN, false)));
    }

    /** A weapon of theirs and an armor of theirs, by their ids. */
    private static Loadout theirs(String weapon, int sharpness, int protection, String armor, String... pieces) {
        return new Loadout(Loadout.item(weapon), sharpness, Stream.of(pieces).map(piece -> Loadout.item(armor + "_" + piece)).toList(), List.of(protection, protection, protection, protection));
    }
}
