package com.omori.omoritest;

import com.omori.omorimod.balance.Balance;
import com.omori.omorimod.balance.BalanceConfig;
import com.omori.omorimod.balance.BalanceRules;
import com.omori.omorimod.balance.Loadout;
import com.omori.omorimod.battle.PlotArmor;
import com.omori.omorimod.client.BalanceScreen;
import com.omori.omorimod.client.OmoriMenuScreen;
import com.omori.omorimod.commands.OmoriBalanceCommand;
import com.omori.omorimod.exp.OmoriLevels;
import com.omori.omorimod.item.KnifeKind;
import com.omori.omorimod.mixin.LivingEntityAccessor;
import com.omori.omorimod.network.SyncStatsPayload;
import com.omori.omorimod.stats.OmoriArmor;
import com.omori.omorimod.stats.OmoriStats;
import com.omori.omorimod.stats.OmoriStatsConfig;
import com.omori.omorimod.testplayer.TestPlayers;
import io.netty.buffer.Unpooled;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.config.ModConfigs;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;

import static com.omori.omoritest.ConfigScreenTests.language;
import static com.omori.omoritest.ConfigScreenTests.openConfig;
import static com.omori.omoritest.OmoriTestMod.*;

/**
 * The test mod's sections (OmoriTestMod) of how strong an OMORI is made (balance/Balance; the user's: "elegir un loadout de
 * armas y armaduras con o sin encantamientos y que en base a eso se calcule el escalado de las estadísticas de omori para
 * que a nivel máximo llegara a ese nivel de poder en el sentido de que esos 2 estuvieran igualados en 1 contra 1"):
 * <ul>
 * <li>balance.rules: what is recommended for several loadouts, written into OMORI's tables and theirs at once, left alone
 * once someone has made them others by hand, back as they come; from the file and from the command too;</li>
 * <li>balance.screen: chosen in the game, in both languages and several sizes; balance.title: with no world open;</li>
 * <li>balance.duels: real ones, an OMORI with those tables against a player with that gear (Fighter), a hundred and more of
 * each, beside what Balance reckoned.</li>
 * </ul>
 */
final class BalanceTests {

    static final Loadout NETHERITE = loadout(Items.NETHERITE_SWORD, 5, 4, Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS),
            DIAMOND = loadout(Items.DIAMOND_SWORD, 3, 2, Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS),
            IRON = loadout(Items.IRON_SWORD, 0, 0, Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS),
            AXE = loadout(Items.NETHERITE_AXE, 5, 4, Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS),
            LEATHER = loadout(Items.STONE_SWORD, 0, 0, Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS),
            NOTHING = loadout(Items.AIR, 0, 0, Items.AIR, Items.AIR, Items.AIR, Items.AIR);
    static final BalanceConfig.Counted EVEN = new BalanceConfig.Counted(100, true, true, true, false);
    private static final BalanceConfig.Use OMORI = BalanceConfig.Use.OMORI, LOADOUT = BalanceConfig.Use.LOADOUT;

    private BalanceTests() {
    }

    private static Loadout loadout(Item weapon, int sharpness, int protection, Item... armor) {
        return new Loadout(weapon, sharpness, List.of(armor), List.of(protection, protection, protection, protection));
    }

    static void sectionsBalance(Minecraft mc) {
        section("balance.setup");
        commands(1, "class @s omori", "gamemode survival", "difficulty normal", "time set noon", "gamerule doMobSpawning false", "gamerule naturalRegeneration true",
                "gamerule sendCommandFeedback false", "effect clear @s", "charm @s equip none", "omoriexp @s level 50", "emotion @s neutral", "omoriknife set red_knife",
                "kill @e[type=!player,distance=..64]", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        serverCheck(5, "(OMORI's own to begin with)", player -> {
            BalanceRules.apply(OMORI, NETHERITE, EVEN);
            return true;
        });
        step(10, () -> mc.gui.getChat().clearMessages(false));
        rules(mc);
        screen(mc);
        menu(mc);
        title(mc);
        duels("balance.duels", List.of(new Duels("netherite, its basic hits alone", NETHERITE, new BalanceConfig.Counted(100, false, true, true, false), false),
                new Duels("netherite, Sharpness 5, Protection 4", NETHERITE, EVEN, false), new Duels("iron", IRON, EVEN, false),
                new Duels("diamond, Sharpness 3, Protection 2", DIAMOND, EVEN, false), new Duels("a netherite axe, Sharpness 5, Protection 4", AXE, EVEN, false),
                new Duels("netherite, OMORI as it comes", NETHERITE, EVEN, true)));
        onceRegistered(() -> OtherGearTests.sections(mc));
        section("balance.end");
        serverCheck(1, "(OMORI's own again)", player -> {
            BalanceRules.apply(OMORI, NETHERITE, EVEN);
            return true;
        });
        commands(5, "gamerule doMobSpawning true", "gamerule sendCommandFeedback true", "omoriknife set shiny_knife", "gamemode creative");
    }

    // ---------------------------------------------------------------- the rules

    /** Fifty of each, none less than the one before; the knives too, and nothing of no HEART or no hit. */
    static boolean sound(Balance.Tables tables) {
        for (List<Integer> table : List.of(tables.heart(), tables.attack(), tables.defense())) {
            if (table.size() != OmoriLevels.MAX_LEVEL || !table.stream().sorted().toList().equals(table)) {
                return false;
            }
        }
        return tables.heart().getFirst() >= 1 && tables.attack().getFirst() >= 0 && tables.defense().getFirst() >= 0 && tables.hit(1, KnifeKind.SHINY) > 0
                && tables.knives().size() == KnifeKind.values().length && tables.knives().stream().sorted().toList().equals(tables.knives());
    }

    /** Whether that player's OMORI is what those tables say of its level with its knife and no CHARM: its HEART, its DEFENSE, its hit. */
    static boolean has(ServerPlayer player, Balance.Tables tables) {
        int level = com.omori.omorimod.exp.OmoriExp.getLevel(player);
        KnifeKind knife = com.omori.omorimod.item.KnifeRules.kind(player);
        double defense = tables.defense().get(level - 1), comes = OmoriStats.defaultsForLevel(level).defense();
        boolean so = near(player.getMaxHealth(), tables.heart().get(level - 1)) && near(player.getAttributeValue(Attributes.ATTACK_DAMAGE), tables.hit(level, knife))
                && near(OmoriArmor.uncappedArmor(player), defense + knife.defense() * defense / comes);
        if (!so) {
            LOGGER.info("[OMORITEST] (HEART {} of {}, {} a hit of {}, DEFENSE {} of {})", player.getMaxHealth(), tables.heart().get(level - 1),
                    player.getAttributeValue(Attributes.ATTACK_DAMAGE), tables.hit(level, knife), OmoriArmor.uncappedArmor(player), defense);
        }
        return so;
    }

    static boolean asItComes(ServerPlayer player) {
        return !OmoriStatsConfig.changed() && !BalanceRules.written() && BalanceRules.now().equals(Balance.asItComes()) && has(player, Balance.asItComes());
    }

    static Balance.Tables recommended(Loadout gear) {
        return BalanceRules.recommended(EVEN.with(gear)).tables();
    }

    private static Path file(net.neoforged.neoforge.common.ModConfigSpec spec) {
        return ConfigScreenTests.configs().stream().filter(c -> c.getSpec() == spec).findFirst().orElseThrow().getFullPath();
    }

    /** Lines of omori-balance.toml written by hand: its name, what it is from now. */
    static boolean byHand(Map<String, String> changes) {
        try {
            Path file = file(BalanceConfig.SPEC);
            String text = Files.readString(file);
            for (Map.Entry<String, String> change : changes.entrySet()) {
                String was = text;
                // (The first one of that name: those of what is recommended come last.)
                text = text.replaceFirst("(?m)^(\\s*)" + change.getKey() + " = .*$", "$1" + change.getKey() + " = " + java.util.regex.Matcher.quoteReplacement(change.getValue()));
                if (was.equals(text)) {
                    LOGGER.info("[OMORITEST] no line {} in {}", change.getKey(), file);
                    return false;
                }
            }
            Files.writeString(file, text);
            return true;
        } catch (IOException e) {
            LOGGER.info("[OMORITEST] the file: {}", e.toString());
            return false;
        }
    }

    private static void rules(Minecraft mc) {
        section("balance.rules");
        serverUntil(40, "as it comes: OMORI's own tables, HEART 360, 22 a hit", player -> asItComes(player) && player.getMaxHealth() == 360
                && near(player.getAttributeValue(Attributes.ATTACK_DAMAGE), 22));
        step(1, () -> {
            OmoriStats row = OmoriStats.forLevel(Balance.LEVEL);
            boolean sound = true, even = true;
            List<Balance.Reckoned> all = new ArrayList<>();
            for (Loadout gear : List.of(NETHERITE, AXE, DIAMOND, IRON, LEATHER, NOTHING)) {
                Balance.Asked asked = EVEN.with(gear);
                long from = System.nanoTime();
                Balance.Reckoned reckoned = Balance.reckon(asked, row);
                double took = (System.nanoTime() - from) / 1e9, worth = Balance.worth(reckoned.tables(), row, asked);
                Balance.Tables tables = reckoned.tables();
                LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] BALANCE;%s;%d;%d;%.2f;%.2f;%.1f;%.1f;%.2f;%.2f;%.1f;%.0f", gear.words(), tables.heart().getLast(), tables.defense().getLast(),
                        tables.hit(Balance.LEVEL, KnifeKind.RED), tables.basicLeast(), reckoned.seconds(), reckoned.wins(), worth, took,
                        Balance.wins(Balance.asItComes(), row, asked), Balance.worth(Balance.asItComes(), row, asked)));
                sound &= sound(tables);
                even &= Math.abs(reckoned.wins() - 50) < 4 && Math.abs(worth - 1) < 0.12;
                all.add(reckoned);
            }
            check("what is recommended for six loadouts: fifty levels of each, each as strong as the one before or more", sound);
            check("...even with each of them (46 to 54 fights of a hundred; worth 0.88 to 1.12 of one)", even);
            check("...the stronger the gear, the stronger the OMORI", all.get(0).tables().heart().getLast() > all.get(2).tables().heart().getLast()
                    && all.get(2).tables().heart().getLast() > all.get(3).tables().heart().getLast() && all.get(3).tables().heart().getLast() > all.get(4).tables().heart().getLast());
            Balance.Tables even100 = all.get(0).tables(), twice = Balance.reckon(new BalanceConfig.Counted(200, true, true, true, false).with(NETHERITE), row).tables(),
                    half = Balance.reckon(new BalanceConfig.Counted(50, true, true, true, false).with(NETHERITE), row).tables();
            check("...worth two of them, or half of one, if that is what is asked", twice.heart().getLast() > even100.heart().getLast() && half.heart().getLast() < even100.heart().getLast()
                    && twice.hit(50, KnifeKind.RED) > even100.hit(50, KnifeKind.RED) && half.hit(50, KnifeKind.RED) < even100.hit(50, KnifeKind.RED)
                    && Math.abs(Balance.worth(twice, row, EVEN.with(NETHERITE)) - 2) < 0.35 && Math.abs(Balance.worth(half, row, EVEN.with(NETHERITE)) - 0.5) < 0.12);
        });
        serverCheck(1, "(chosen, but not to be used)", player -> {
            BalanceConfig.choose(OMORI, IRON, EVEN);
            return true;
        });
        serverCheck(10, "...changes nothing of OMORI", BalanceTests::asItComes);
        serverCheck(1, "(hurt to a half, and applied)", player -> {
            player.setHealth(180);
            BalanceRules.apply(LOADOUT, IRON, EVEN);
            return true;
        });
        serverUntil(40, "applied: OMORI's tables are those recommended, everyone's at once; hurt as much as it was", player -> BalanceRules.written()
                && BalanceRules.now().equals(recommended(IRON)) && has(player, recommended(IRON)) && near(player.getHealth(), player.getMaxHealth() / 2));
        step(5, () -> check("...its own client has them", near(mc.player.getMaxHealth(), recommended(IRON).heart().getLast())
                && near(OmoriStats.current(mc.player).attack(), recommended(IRON).attack().getLast())));
        for (int[] is : new int[][]{{1, 0}, {25, 2}, {40, 3}}) {
            commands(1, "omoriexp @s level " + is[0], "omoriknife set " + KnifeKind.values()[is[1]].id());
            serverCheck(5, "...at level " + is[0] + " with the " + KnifeKind.values()[is[1]] + " KNIFE", player -> has(player, recommended(IRON)));
        }
        commands(1, "omoriexp @s level 50", "omoriknife set red_knife");
        serverCheck(1, "...in its file, and what it was for", player -> {
            try {
                String text = Files.readString(file(OmoriStatsConfig.SPEC)), asked = Files.readString(file(BalanceConfig.SPEC));
                return text.contains("minecraft:iron_sword") && asked.contains("use = \"LOADOUT\"") && asked.contains("It wins ");
            } catch (IOException e) {
                return false;
            }
        });
        step(1, () -> {
            // (What a server sends to those in from elsewhere.)
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
            SyncStatsPayload sent = new SyncStatsPayload("omori-server.toml", "stats = 1".getBytes(java.nio.charset.StandardCharsets.UTF_8));
            SyncStatsPayload.STREAM_CODEC.encode(buffer, sent);
            SyncStatsPayload got = SyncStatsPayload.STREAM_CODEC.decode(buffer);
            check("...sent to whoever is in from elsewhere as it is", got.file().equals(sent.file()) && java.util.Arrays.equals(got.contents(), sent.contents()));
        });
        serverCheck(1, "(its HEART at level 50 made 777 by hand)", player -> {
            List<Integer> heart = new ArrayList<>(OmoriStatsConfig.HEART.get());
            heart.set(49, 777);
            OmoriStatsConfig.HEART.set(heart);
            OmoriStatsConfig.SPEC.save();
            BalanceConfig.SPEC.save();
            return true;
        });
        serverCheck(20, "...is left as it was made: nothing else was asked for", player -> player.getMaxHealth() == 777 && BalanceRules.written());
        serverCheck(1, "(a stronger sword asked for)", player -> {
            BalanceConfig.choose(LOADOUT, IRON.withWeapon(Items.DIAMOND_SWORD), EVEN);
            return true;
        });
        serverUntil(40, "...then they are written again", player -> has(player, recommended(IRON.withWeapon(Items.DIAMOND_SWORD))));
        serverCheck(1, "(OMORI's own asked for)", player -> {
            OmoriStatsConfig.SPEED.set(java.util.Collections.nCopies(50, 0));
            BalanceConfig.choose(OMORI, NETHERITE, EVEN);
            return true;
        });
        serverUntil(40, "...as it comes again, all of it", BalanceTests::asItComes);

        // Out of the game: its file, written by hand with the world open.
        step(1, () -> check("(omori-balance.toml changed by hand: a diamond sword, no enchantments, to be used)", byHand(Map.of(
                "use", "\"LOADOUT\"", "weapon", "\"minecraft:diamond_sword\"", "sharpness", "0", "protection", "[0, 0, 0, 0]"))));
        Loadout written = NETHERITE.withWeapon(Items.DIAMOND_SWORD).withSharpness(0).withProtection(0);
        serverUntil(600, "its file changed by hand with the world open: seen, and OMORI's tables written for it", player -> BalanceConfig.use() == LOADOUT
                && BalanceConfig.loadout().equals(written) && BalanceRules.written() && has(player, recommended(written)));
        step(1, () -> {
            try {
                String text = Files.readString(file(BalanceConfig.SPEC));
                int from = text.indexOf("[recommended]");
                LOGGER.info("[OMORITEST] the file:\n{}", text);
                check("...and what it is recommended written in it, in words and numbers", from > 0 && text.indexOf("heart = [", from) > 0
                        && text.indexOf("" + recommended(written).heart().getLast(), from) > 0 && text.contains("minecraft:diamond_sword, minecraft:netherite_helmet,"));
            } catch (IOException e) {
                check("...its file read: " + e, false);
            }
        });
        step(30, () -> check("(and back, by hand too)", byHand(Map.of("use", "\"OMORI\""))));
        serverUntil(600, "...as it comes again", BalanceTests::asItComes);

        // The command: whoever runs a server of someone else's.
        Fighter[] one = new Fighter[1];
        serverCheck(1, "(a player in diamond)", player -> {
            one[0] = Fighter.player(player.serverLevel(), new Vec3(1004.5, -60, 1004.5), 0, DIAMOND);
            return true;
        });
        serverCheck(2, "/omoribalance copy: that one's gear taken; an OMORI's none; nobody else's to use", player -> {
            String name = one[0].getGameProfile().getName();
            boolean copied = KnifeTests.runAs(player, 2, "omoribalance copy " + name) == 1 && BalanceConfig.loadout().equals(DIAMOND) && BalanceConfig.use() == OMORI;
            return copied && KnifeTests.runAs(player, 2, "omoribalance copy") == 0 && KnifeTests.runAs(player, 0, "omoribalance apply") == Integer.MIN_VALUE;
        });
        serverCheck(10, "/omoribalance apply", player -> asItComes(player) && KnifeTests.runAs(player, 2, "omoribalance apply") == 1);
        serverUntil(40, "...written", player -> BalanceRules.written() && has(player, recommended(DIAMOND)));
        serverCheck(1, "...and told", player -> {
            List<Component> lines = OmoriBalanceCommand.lines();
            lines.forEach(line -> LOGGER.info("[OMORITEST] {}", line.getString()));
            return KnifeTests.runAs(player, 2, "omoribalance") == 1 && lines.size() == 3 && key(lines.get(0)).endsWith("used.loadout")
                    && lines.stream().noneMatch(line -> line.getString().contains("command.omori"));
        });
        serverCheck(1, "/omoribalance default", player -> KnifeTests.runAs(player, 2, "omoribalance default") == 1);
        serverUntil(40, "...as it comes", player -> asItComes(player) && key(OmoriBalanceCommand.lines().get(0)).endsWith("used.default"));
        serverCheck(1, "(it goes)", player -> {
            TestPlayers.leave(one[0]);
            return true;
        });
    }

    private static String key(Component line) {
        return line.getContents() instanceof TranslatableContents text ? text.getKey() : "";
    }

    // ---------------------------------------------------------------- in the game

    private static BalanceScreen open(Minecraft mc) {
        return mc.screen instanceof BalanceScreen screen ? screen : null;
    }

    private static void told(Minecraft mc, String what) {
        until(400, what, () -> open(mc) != null && open(mc).told());
    }

    private static void screen(Minecraft mc) {
        section("balance.screen");
        serverCheck(1, "(netherite chosen, not in use)", player -> {
            BalanceRules.apply(OMORI, NETHERITE, EVEN);
            return true;
        });
        for (String code : new String[]{"es_es", "en_us"}) {
            boolean spanish = code.equals("es_es");
            language(mc, code);
            step(5, () -> openConfig(mc));
            step(10, () -> screenshot("omoritest_balance_list_" + code + ".png"));
            step(1, () -> check("the mod's Config has it among its files", ConfigScreenTests.press(spanish ? "Fuerza de OMORI" : "OMORI's strength")));
            told(mc, "...it opens, and tells what is recommended");
            step(5, () -> screenshot("omoritest_balance_" + code + "_0.png"));
            if (!spanish) {
                continue;
            }
            // Its keys: from iron to netherite, each thing one way and the other.
            step(1, () -> check("(netherite, Sharpness 5, Protection 4)", open(mc).loadout().equals(NETHERITE)));
            step(1, () -> press(GLFW.GLFW_KEY_LEFT));
            step(1, () -> check("left: another armor, its four pieces", !open(mc).loadout().armor().equals(NETHERITE.armor())));
            step(1, () -> press(GLFW.GLFW_KEY_D));
            step(1, () -> check("right: back", open(mc).loadout().equals(NETHERITE)));
            step(1, () -> press(GLFW.GLFW_KEY_DOWN));
            step(1, () -> press(GLFW.GLFW_KEY_RIGHT));
            step(1, () -> check("down, right: another weapon", open(mc).loadout().weapon() != Items.NETHERITE_SWORD && open(mc).loadout().armor().equals(NETHERITE.armor())));
            step(1, () -> press(GLFW.GLFW_KEY_A));
            step(1, () -> press(GLFW.GLFW_KEY_S));
            for (int i = 0; i < 7; i++) {
                step(1, () -> press(GLFW.GLFW_KEY_LEFT));
            }
            step(1, () -> check("no Sharpness, never less than none", open(mc).loadout().equals(NETHERITE.withSharpness(0))));
            step(1, () -> open(mc).pointAt("protection"));
            for (int i = 0; i < 4; i++) {
                step(1, () -> press(GLFW.GLFW_KEY_LEFT));
            }
            step(1, () -> check("no Protection", open(mc).loadout().equals(NETHERITE.withSharpness(0).withProtection(0))));
            told(mc, "...and it is told again");
            step(5, () -> screenshot("omoritest_balance_es_es_1_plain.png"));
            // One by one, by mouse: a helmet less.
            step(1, () -> {
                double[] at = open(mc).rowForTests("helmet", 0);
                mc.screen.mouseMoved(at[0], at[1]);
                check("the mouse over a thing and its wheel", mc.screen.mouseScrolled(at[0], at[1], 0, 1));
            });
            step(1, () -> check("...another helmet", open(mc).loadout().armor().get(0) != Items.NETHERITE_HELMET && open(mc).loadout().armor().get(1) == Items.NETHERITE_CHESTPLATE));
            step(1, () -> {
                double[] at = open(mc).rowForTests("helmet", 0), on = open(mc).rowForTests("helmet", 1), back = open(mc).rowForTests("helmet", -1);
                mc.screen.mouseClicked(at[0], at[1], GLFW.GLFW_MOUSE_BUTTON_RIGHT);
                check("...back with its right button", open(mc).loadout().armor().get(0) == Items.NETHERITE_HELMET);
                mc.screen.mouseClicked(on[0], on[1], GLFW.GLFW_MOUSE_BUTTON_LEFT);
                check("...on with a click on its >", open(mc) != null && open(mc).loadout().armor().get(0) != Items.NETHERITE_HELMET);
                mc.screen.mouseClicked(back[0], back[1], GLFW.GLFW_MOUSE_BUTTON_LEFT);
                check("...back with one on its <", open(mc).loadout().armor().get(0) == Items.NETHERITE_HELMET);
            });
            step(1, () -> {
                open(mc).pointAt("power");
                press(GLFW.GLFW_KEY_RIGHT);
            });
            told(mc, "(110 %)");
            step(3, () -> screenshot("omoritest_balance_es_es_2_power.png"));
            step(1, () -> press(GLFW.GLFW_KEY_LEFT));
            // Applied.
            step(1, () -> {
                open(mc).pointAt("button.0");
                press(GLFW.GLFW_KEY_Z);
            });
            Loadout plain = NETHERITE.withSharpness(0).withProtection(0);
            serverUntil(60, "APPLY: written for it, with the world open", player -> BalanceRules.written() && has(player, recommended(plain)));
            told(mc, "...and told");
            step(10, () -> screenshot("omoritest_balance_es_es_3_applied.png"));
            step(1, () -> {
                open(mc).pointAt("button.2");
                press(GLFW.GLFW_KEY_ENTER);
            });
            step(5, () -> check("COPY MY GEAR: an OMORI has none to take", open(mc).loadout().equals(plain)));
            step(3, () -> screenshot("omoritest_balance_es_es_4_nothing.png"));
            commands(1, "class @s none", "item replace entity @s armor.head with diamond_helmet[enchantments={levels:{\"minecraft:protection\":3}}]",
                    "item replace entity @s armor.chest with diamond_chestplate[enchantments={levels:{\"minecraft:protection\":3}}]",
                    "item replace entity @s armor.legs with iron_leggings", "item replace entity @s armor.feet with diamond_boots",
                    "item replace entity @s weapon.mainhand with diamond_axe[enchantments={levels:{\"minecraft:sharpness\":2}}]");
            step(20, () -> {
                open(mc).pointAt("button.2");
                press(GLFW.GLFW_KEY_SPACE);
            });
            until(40, "...a player's: its weapon, its armor and what is on them, nothing by hand", () -> open(mc).loadout().equals(new Loadout(Items.DIAMOND_AXE, 2,
                    List.of(Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.IRON_LEGGINGS, Items.DIAMOND_BOOTS), List.of(3, 3, 0, 0))));
            told(mc, "...and told");
            step(3, () -> screenshot("omoritest_balance_es_es_5_mine.png"));
            commands(1, "clear @s", "class @s omori", "omoriexp @s level 50", "omoriknife set red_knife");
            serverCheck(1, "(the game is paused: what was taken off it, off its DEFENSE now, not at its next tick)", player -> {
                ((LivingEntityAccessor) player).omori$countEquipment();
                return true;
            });
            step(5, () -> {
                open(mc).pointAt("button.1");
                press(GLFW.GLFW_KEY_Z);
            });
            serverUntil(60, "OMORI AS IT COMES: its own again", BalanceTests::asItComes);
            told(mc, "...and told");
            step(5, () -> screenshot("omoritest_balance_es_es_6_default.png"));
            step(1, () -> {
                open(mc).pointAt("sharpness");
                press(GLFW.GLFW_KEY_RIGHT);
                press(GLFW.GLFW_KEY_ESCAPE);
            });
            step(2, () -> check("left: back in the files, what was being chosen kept, nothing written", open(mc) == null && mc.screen != null && BalanceConfig.use() == OMORI
                    && BalanceConfig.loadout().weapon() == Items.DIAMOND_AXE && BalanceConfig.loadout().sharpness() == 3));
            serverCheck(10, "...OMORI as it was", player -> {
                BalanceConfig.choose(OMORI, NETHERITE, EVEN);
                return asItComes(player);
            });
        }
        int scale = mc.options.guiScale().get();
        for (int size : new int[]{1, 2, 3, 4}) {
            step(1, () -> setGuiScale(size));
            step(5, () -> screenshot("omoritest_balance_scale_" + size + ".png"));
        }
        step(1, () -> {
            setGuiScale(scale);
            mc.setScreen(null);
        });
    }

    // ---------------------------------------------------------------- with no world open

    /** The world left; {@code there} at the title, tick after tick, until it is done; and the world again. */
    static void throughTheTitle(Minecraft mc, Predicate<Integer> there) {
        LOGGER.info("[OMORITEST] leaving the world, for the title");
        int[] ticks = {0};
        boolean[] done = {false};
        NeoForge.EVENT_BUS.addListener(new Consumer<ClientTickEvent.Post>() {
            @Override
            public void accept(ClientTickEvent.Post event) {
                if (done[0] || mc.level != null || mc.getSingleplayerServer() != null) {
                    return;
                }
                if (ticks[0] == 0) {
                    mc.setScreen(new TitleScreen());
                }
                if (there.test(ticks[0]++) || ticks[0] > 1200) {
                    done[0] = true;
                    LOGGER.info("[OMORITEST] joining the world again");
                    mc.createWorldOpenFlows().openWorld("New World", () -> LOGGER.info("[OMORITEST] couldn't join again"));
                }
            }
        });
        mc.level.disconnect();
        mc.disconnect(new GenericMessageScreen(Component.translatable("menu.savingLevel")));
    }

    static void grab(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), message -> {
        });
    }

    /** From OMORI's own menu too: OPTIONS, the last but one of them. */
    private static void menu(Minecraft mc) {
        section("balance.menu");
        commands(2, "class @s omori", "omoriexp @s level 50", "emotion @s neutral");
        // In Spanish, a player's used: the longest of what it says.
        language(mc, "es_es");
        serverCheck(1, "(as strong as a player in diamond)", player -> {
            BalanceRules.apply(LOADOUT, DIAMOND, EVEN);
            return true;
        });
        until(60, "(its client told)", () -> BalanceScreen.used().equals("loadout"));
        step(3, OmoriMenuScreen::open);
        step(5, () -> {
            press(GLFW.GLFW_KEY_RIGHT);
            press(GLFW.GLFW_KEY_RIGHT);
            press(GLFW.GLFW_KEY_RIGHT);
        });
        step(2, () -> press(GLFW.GLFW_KEY_Z));
        step(2, () -> press(GLFW.GLFW_KEY_UP));
        step(1, () -> press(GLFW.GLFW_KEY_UP));
        step(3, () -> screenshot("omoritest_balance_menu_es.png"));
        step(1, () -> mc.setScreen(null));
        serverCheck(1, "(OMORI's own)", player -> {
            BalanceRules.apply(OMORI, NETHERITE, EVEN);
            return true;
        });
        language(mc, "en_us");
        until(60, "OMORI's own again: told so", () -> BalanceScreen.used().equals("default"));
        step(3, OmoriMenuScreen::open);
        step(5, () -> {
            press(GLFW.GLFW_KEY_RIGHT);
            press(GLFW.GLFW_KEY_RIGHT);
            press(GLFW.GLFW_KEY_RIGHT);
        });
        step(2, () -> press(GLFW.GLFW_KEY_Z));
        step(2, () -> press(GLFW.GLFW_KEY_UP));
        step(1, () -> press(GLFW.GLFW_KEY_UP));
        step(3, () -> screenshot("omoritest_balance_menu.png"));
        step(1, () -> press(GLFW.GLFW_KEY_RIGHT));
        step(2, () -> check("OMORI's menu, OPTIONS, the last but one: nothing to change there", mc.screen instanceof OmoriMenuScreen));
        step(1, () -> press(GLFW.GLFW_KEY_Z));
        until(200, "...pressed, how strong an OMORI is: it opens, and tells what is recommended", () -> mc.screen instanceof BalanceScreen screen && screen.told());
        step(3, () -> screenshot("omoritest_balance_menu_opened.png"));
        step(1, () -> press(GLFW.GLFW_KEY_X));
        step(2, () -> check("...left: back in the menu", mc.screen instanceof OmoriMenuScreen));
        step(1, () -> press(GLFW.GLFW_KEY_Z));
        step(2, () -> check("...where it was", mc.screen instanceof BalanceScreen));
        step(1, () -> mc.setScreen(null));
    }

    private static void title(Minecraft mc) {
        section("balance.title");
        boolean[] went = new boolean[4];
        int[] at = {0};
        step(5, () -> throughTheTitle(mc, tick -> {
            if (tick == 30) {
                openConfig(mc);
            } else if (tick == 40) {
                grab(mc, "omoritest_balance_title_list.png");
                went[0] = ConfigScreenTests.press("OMORI's strength");
            } else if (tick > 40 && at[0] == 0 && open(mc) != null && open(mc).told()) {
                at[0] = tick;
                went[1] = open(mc).loadout().equals(NETHERITE);
                open(mc).pointAt("button.0");
            } else if (at[0] > 0 && tick == at[0] + 5) {
                grab(mc, "omoritest_balance_title_0.png");
                press(GLFW.GLFW_KEY_Z);
                went[2] = BalanceConfig.use() == LOADOUT && !BalanceRules.written();
            } else if (at[0] > 0 && tick == at[0] + 15) {
                grab(mc, "omoritest_balance_title_1_applied.png");
                press(GLFW.GLFW_KEY_X);
                went[3] = open(mc) == null && mc.screen != null;
            }
            return at[0] > 0 && tick >= at[0] + 20;
        }));
        until(1200, "(the world left, its screen used from the title, and back)", () -> mc.player != null && mc.level != null && mc.screen == null && mc.player.tickCount > 40);
        step(1, () -> check("with no world open: its screen there from the title's Config", went[0] && went[1]));
        step(1, () -> check("...applied: kept to be written as a world opens, and the title's again", went[2] && went[3]));
        serverUntil(40, "...written as the world opens", player -> BalanceRules.written() && has(player, recommended(NETHERITE)));
        serverCheck(1, "(its HEART made 555 by hand)", player -> {
            List<Integer> heart = new ArrayList<>(OmoriStatsConfig.HEART.get());
            heart.set(49, 555);
            OmoriStatsConfig.HEART.set(heart);
            OmoriStatsConfig.SPEC.save();
            return true;
        });
        step(10, () -> throughTheTitle(mc, tick -> tick > 20));
        until(1200, "(the world left, and back)", () -> mc.player != null && mc.level != null && mc.screen == null && mc.player.tickCount > 40);
        serverUntil(40, "...what was made by hand is there as it opens again", player -> player.getMaxHealth() == 555);
        serverCheck(1, "(OMORI's own)", player -> {
            BalanceRules.apply(OMORI, NETHERITE, EVEN);
            return true;
        });
        serverUntil(40, "...as it comes", BalanceTests::asItComes);
    }

    // ---------------------------------------------------------------- real duels

    /** Two of them, duel after duel; how long those took (ticks), how many its OMORI won. */
    private static final class Pair {
        final Fighter omori, player;
        int fought, won, rests;
        long began, ticks;
        boolean going;

        Pair(ServerLevel level, Vec3 at, Loadout gear, int rests) {
            // (Now one, now the other first: in the same tick, whoever was there before hits before.)
            Fighter first = rests % 2 == 0 ? Fighter.player(level, at.add(0, 0, 2), 180, gear) : null;
            omori = Fighter.omori(level, at, 0, Balance.LEVEL, Balance.KNIFE);
            player = first != null ? first : Fighter.player(level, at.add(0, 0, 2), 180, gear);
            this.rests = rests;
        }

        void tick(int duels, long now) {
            if (going) {
                if (omori.beaten || player.beaten || now - began > 12000) {
                    going = false;
                    fought++;
                    won += player.beaten ? 1 : 0;
                    ticks += now - began;
                    omori.stops();
                    player.stops();
                    // (Until what it had on its way has landed, its skills are ready again and its follow-up over.)
                    rests = 160;
                }
            } else if (fought < duels && --rests <= 0) {
                omori.whole();
                player.whole();
                omori.begins(player);
                player.begins(omori);
                began = now;
                going = true;
            }
        }

        void leaves() {
            TestPlayers.leave(omori);
            TestPlayers.leave(player);
        }
    }

    /** What was dealt in them, by what (how many, how much), and what the players got back. */
    private static final Map<String, double[]> DEALT = new java.util.TreeMap<>();

    private static void dealt(String what, double much) {
        double[] all = DEALT.computeIfAbsent(what, w -> new double[2]);
        all[0]++;
        all[1] += much;
    }

    private static final List<Pair> PAIRS = new ArrayList<>();
    private static int duelsEach;
    private static boolean listening;

    private static void listen() {
        if (listening) {
            return;
        }
        listening = true;
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
            for (Pair pair : PAIRS) {
                pair.tick(duelsEach, pair.omori.level().getGameTime());
                // (Nobody else's business: a slime of the plain's, a creeper.)
                if (pair.omori.tickCount % 10 == 0) {
                    pair.omori.level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, pair.omori.getBoundingBox().inflate(24)).forEach(net.minecraft.world.entity.Entity::discard);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, LivingDamageEvent.Post.class, event -> {
            if (event.getEntity() instanceof Fighter hurt && hurt.level() instanceof ServerLevel) {
                dealt((hurt.omori ? "on OMORI: " : "on the player: ") + event.getSource().getMsgId(), event.getNewDamage());
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, net.neoforged.neoforge.event.entity.living.LivingHealEvent.class, event -> {
            if (event.getEntity() instanceof Fighter healed && healed.fights && !event.isCanceled()) {
                dealt((healed.omori ? "OMORI" : "the player") + " healed", Math.min(event.getAmount(), healed.getMaxHealth() - healed.getHealth()));
            }
        });
        // (An OMORI is brought down by the blow it has no PLOT ARMOR for: told here, before it is taken back to WHITE SPACE.)
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, false, LivingDamageEvent.Pre.class, event -> {
            if (event.getEntity() instanceof Fighter omori && omori.omori) {
                if (!omori.fights) {
                    event.setNewDamage(0);
                } else if (omori.getHealth() - event.getNewDamage() < com.omori.omorimod.stats.AsItComes.last(omori) && !PlotArmor.ready(omori) && !PlotArmor.inGrace(omori)) {
                    event.setNewDamage(0);
                    omori.beaten = true;
                    omori.fights = false;
                }
            }
        });
    }

    /** Duels of that loadout with an OMORI written for it, those things counted; or ({@code comes}) with one as it comes. */
    record Duels(String name, Loadout gear, BalanceConfig.Counted counted, boolean comes) {
    }

    static void duels(String section, List<Duels> all) {
        section(section);
        int pairs = 16, rounds = DpsTests.setting("omoritest.balance.rounds", 8);
        step(1, BalanceTests::listen);
        // (Far from whoever watches: their noise is nobody's.)
        commands(1, "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0", "tick rate 400");
        int only = DpsTests.setting("omoritest.balance.duels", all.size());
        for (Duels duels : all.subList(0, Math.min(only, all.size()))) {
            int each = duels.comes ? 1 : rounds;
            double[] said = new double[2];
            serverCheck(1, "(" + duels.name + ")", player -> {
                BalanceRules.apply(duels.comes ? OMORI : LOADOUT, duels.gear, duels.counted);
                return true;
            });
            serverUntil(40, "(its tables written)", player -> duels.comes ? asItComes(player) : BalanceRules.now().equals(BalanceRules.recommended().tables()));
            serverCheck(1, "(" + pairs + " pairs of them)", player -> {
                OmoriStats row = OmoriStats.forLevel(Balance.LEVEL);
                double[] reckoned = Balance.duelsForTests(BalanceRules.now(), row, duels.counted.with(duels.gear));
                said[0] = reckoned[0];
                said[1] = reckoned[1];
                duelsEach = each;
                for (int i = 0; i < pairs; i++) {
                    Pair pair = new Pair(player.server.overworld(), new Vec3(1400.5 + 14 * (i % 4), -60, 1400.5 + 14 * (i / 4)), duels.gear, 40 + i);
                    pair.omori.skills = duels.counted.skills();
                    PAIRS.add(pair);
                }
                return true;
            });
            serverUntil(6000, "(" + pairs * each + " duels)", player -> PAIRS.stream().allMatch(pair -> pair.fought >= each));
            serverCheck(1, duels.comes ? "OMORI as it comes wins every one of them" : "an OMORI written for " + duels.name + ": even with it, one against one, as reckoned", player -> {
                int won = PAIRS.stream().mapToInt(pair -> pair.won).sum(), fought = PAIRS.stream().mapToInt(pair -> pair.fought).sum();
                double ticks = PAIRS.stream().mapToLong(pair -> pair.ticks).sum() / (double) fought, wins = 100.0 * won / fought;
                LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] DUELS;%s;%d;%.1f;%.1f;%.1f;%.1f", duels.name, fought, wins, said[0], ticks / 20, said[1] / 20));
                DEALT.forEach((what, much) -> LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] DEALT;%s;%s;%.2f a duel;%.3f each;%.3f a second", duels.name, what,
                        much[0] / fought, much[1] / much[0], much[1] / fought / ticks * 20)));
                DEALT.clear();
                PAIRS.forEach(Pair::leaves);
                PAIRS.clear();
                // (Of 128 duels, chance alone makes of a half anything from 37 to 63 %.)
                return duels.comes ? won == fought : Math.abs(wins - 50) <= 15 && Math.abs(ticks / said[1] - 1) < 0.15;
            });
        }
        commands(1, "tick rate 20");
        serverCheck(1, "(OMORI's own)", player -> {
            BalanceRules.apply(OMORI, NETHERITE, EVEN);
            return true;
        });
        serverUntil(40, "(as it comes)", BalanceTests::asItComes);
    }
}
