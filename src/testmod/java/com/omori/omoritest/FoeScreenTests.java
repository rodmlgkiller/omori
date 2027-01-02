package com.omori.omoritest;

import com.google.gson.JsonObject;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.FoeScreen;
import com.omori.omorimod.client.FoesScreen;
import com.omori.omorimod.client.OmoriMenuScreen;
import com.omori.omorimod.commands.OmoriFoesCommand;
import com.omori.omorimod.foe.book.Difficulty;
import com.omori.omorimod.foe.book.FoeBook;
import com.omori.omorimod.foe.book.FoePlace;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.FoeSettings;
import com.omori.omorimod.foe.book.FoeSheet;
import com.omori.omorimod.foe.book.FoeSkill;
import com.omori.omorimod.foe.book.FoeStat;
import com.omori.omorimod.foe.book.FoesConfig;
import com.omori.omorimod.foe.book.Others;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.neoforged.fml.config.ModConfig;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;

import static com.omori.omoritest.ConfigScreenTests.language;
import static com.omori.omoritest.ConfigScreenTests.openConfig;
import static com.omori.omoritest.OmoriTestMod.*;

/**
 * The screens of the settings of OMORI's enemies (client/FoesScreen, FoeScreen; the user's, 2027-01-02): their texts and
 * pictures, all there; gone through by keys and by mouse; what is changed there, written and used; from the O menu; and
 * /omorifoes, which does the same.
 */
final class FoeScreenTests {

    private FoeScreenTests() {
    }

    private static FoesScreen all(Minecraft mc) {
        return mc.screen instanceof FoesScreen screen ? screen : null;
    }

    private static FoeScreen one(Minecraft mc) {
        return mc.screen instanceof FoeScreen screen ? screen : null;
    }

    private static void press(int key) {
        Minecraft.getInstance().screen.keyPressed(key, 0, 0);
    }

    private static void type(String what) {
        for (char letter : what.toCharArray()) {
            Minecraft.getInstance().screen.charTyped(letter, 0);
        }
    }

    private static String file() {
        ModConfig config = ConfigScreenTests.configs().stream().filter(c -> c.getSpec() == FoesConfig.SPEC).findFirst().orElseThrow();
        try {
            return Files.readString(config.getFullPath());
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    static void sectionsFoeScreen(Minecraft mc) {
        texts(mc);
        portraits(mc);
        screen(mc);
        menu(mc);
        title(mc);
        command();
    }

    // ---------------------------------------------------------------- with no world open

    private static void title(Minecraft mc) {
        section("foes.title");
        FoeSheet kel = FoeBook.of("kel");
        boolean[] went = new boolean[4];
        int[] at = {0};
        language(mc, "en_us");
        step(5, () -> BalanceTests.throughTheTitle(mc, tick -> {
            if (tick == 30) {
                openConfig(mc);
            } else if (tick == 40) {
                went[0] = ConfigScreenTests.press("Enemies and bosses");
            } else if (tick == 42 && all(mc) != null) {
                all(mc).pointAt("kel");
                press(GLFW.GLFW_KEY_ENTER);
            } else if (tick > 45 && at[0] == 0 && one(mc) != null && one(mc).toldForTests()) {
                at[0] = tick;
                went[1] = true;
                one(mc).pointAt("heart");
                press(GLFW.GLFW_KEY_RIGHT);
                one(mc).pointAt("button.0");
            } else if (at[0] > 0 && tick == at[0] + 30) {
                BalanceTests.grab(mc, "omoritest_foes_title.png");
                press(GLFW.GLFW_KEY_Z);
                went[2] = FoeRules.of(kel).times(FoeStat.HEART) == 1.1F && file().contains("kel");
            } else if (at[0] > 0 && tick == at[0] + 35) {
                press(GLFW.GLFW_KEY_X);
                press(GLFW.GLFW_KEY_ESCAPE);
                went[3] = one(mc) == null && all(mc) == null && mc.screen != null;
            }
            return at[0] > 0 && tick >= at[0] + 40;
        }));
        until(1300, "(the world left, their screens used from the title, and back)", () -> mc.player != null && mc.level != null && mc.screen == null && mc.player.tickCount > 40);
        step(1, () -> check("with no world open: both screens there, from the title's Config", went[0] && went[1]));
        step(1, () -> check("...applied: used and written; and the title's again", went[2] && went[3]));
        serverCheck(5, "...and in a world opened after", player -> Math.abs(FoeRules.of(kel).times(FoeStat.HEART) - 1.1) < 1e-4);
        serverCheck(1, "(as they come)", player -> {
            FoesTests.asTheyCome();
            return true;
        });
    }

    // ---------------------------------------------------------------- what they say

    private static void key(Component said, TreeSet<String> keys) {
        if (said.getContents() instanceof TranslatableContents text) keys.add(text.getKey());
    }

    private static void texts(Minecraft mc) {
        section("foes.texts");
        step(1, () -> {
            TreeSet<String> keys = new TreeSet<>();
            for (Difficulty one : Difficulty.values()) {
                key(one.title(), keys);
                key(one.about(), keys);
            }
            for (Others one : Others.values()) key(one.title(), keys);
            for (FoePlace one : FoePlace.values()) key(one.title(), keys);
            for (FoeStat one : FoeStat.values()) {
                key(one.title(), keys);
                key(one.about(), keys);
            }
            for (FoeSkill.Knob one : FoeSkill.Knob.values()) {
                key(one.title(), keys);
                key(one.about(), keys);
            }
            List<String> pictures = new ArrayList<>();
            for (FoeSheet sheet : FoeBook.all()) {
                key(sheet.title(), keys);
                key(sheet.about(), keys);
                for (FoeSkill skill : sheet.skills()) {
                    key(skill.title(), keys);
                    key(skill.about(), keys);
                }
                if (mc.getResourceManager().getResource(sheet.picture()).isEmpty()) pictures.add(sheet.id);
            }
            for (String code : new String[]{"en_us", "es_es"}) {
                JsonObject lang = ConfigScreenTests.lang(code);
                List<String> missing = keys.stream().filter(key -> !lang.has(key)).toList();
                LOGGER.info("[OMORITEST] the enemies' settings in {}: {} texts, {} missing {}", code, keys.size(), missing.size(), missing);
                check("every text of the enemies' settings in " + code, missing.isEmpty());
                // (What a line of the screen holds, three lines of it.)
                List<String> tooLong = keys.stream().filter(key -> key.endsWith(".about") && lang.has(key) && lang.get(key).getAsString().length() > 190).toList();
                LOGGER.info("[OMORITEST] too long in {}: {}", code, tooLong);
                check("...none too long for its place", tooLong.isEmpty());
            }
            LOGGER.info("[OMORITEST] {} enemies, without a picture: {}", FoeBook.all().size(), pictures);
            check("a picture of each of them", pictures.isEmpty());
        });
    }

    private static void portraits(Minecraft mc) {
        section("foes.portraits");
        commands(20, "class @s omori", "gamemode spectator", "time set noon", "execute in minecraft:overworld run tp @s 1000.5 100 1000.5 -90 8");
        step(40, () -> LOGGER.info("[OMORITEST] those of whom nothing was drawn: {}", FoePortraits.all(mc)));
    }

    // ---------------------------------------------------------------- gone through

    /** One whose blows take no more than so much there; and one that does less in one place than in another. */
    private static void elsewhere(Minecraft mc) {
        step(1, () -> {
            all(mc).pointAt("salli");
            press(GLFW.GLFW_KEY_ENTER);
        });
        told(mc, "(SALLI)");
        step(3, () -> screenshot("omoritest_foes_es_es_17_at_most.png"));
        step(1, () -> press(GLFW.GLFW_KEY_X));
        step(1, () -> {
            all(mc).pointAt("something_in_the_dark");
            press(GLFW.GLFW_KEY_ENTER);
        });
        step(1, () -> one(mc).pointAt("dark_fall.power"));
        told(mc, "(SOMETHING IN THE DARK)");
        step(3, () -> screenshot("omoritest_foes_es_es_18_its_fall.png"));
        step(1, () -> {
            one(mc).pointAt("fight.place");
            press(GLFW.GLFW_KEY_LEFT);
        });
        step(1, () -> {
            check("where it is fought, one to the left: out of its egg", one(mc).valueOf("fight.place").equals(FoePlace.EGG.title().getString()));
            one(mc).pointAt("dark_fall.power");
        });
        told(mc, "(there)");
        step(3, () -> screenshot("omoritest_foes_es_es_19_not_there.png"));
        step(1, () -> press(GLFW.GLFW_KEY_X));
        step(1, () -> check("(back)", all(mc) != null));
        // The longest of all, and nobody's but an OMORI's.
        step(1, () -> {
            all(mc).pointAt("stranger");
            press(GLFW.GLFW_KEY_ENTER);
        });
        step(1, () -> one(mc).pointAt("fight.omori"));
        told(mc, "(STRANGER)");
        step(3, () -> screenshot("omoritest_foes_es_es_20_its_minutes.png"));
        step(1, () -> one(mc).pointAt("fight.other"));
        told(mc, "(...and for whoever is no OMORI)");
        step(3, () -> screenshot("omoritest_foes_es_es_21_only_omori.png"));
        step(1, () -> press(GLFW.GLFW_KEY_X));
        step(1, () -> check("(back again)", all(mc) != null));
    }

    private static void screen(Minecraft mc) {
        section("foes.screen");
        commands(1, "class @s omori", "omoriexp @s level 50", "gamemode creative");
        serverCheck(1, "(as they come)", player -> {
            FoesTests.asTheyCome();
            return true;
        });
        for (String code : new String[]{"es_es", "en_us"}) {
            boolean spanish = code.equals("es_es");
            language(mc, code);
            step(5, () -> openConfig(mc));
            step(5, () -> screenshot("omoritest_foes_list_" + code + ".png"));
            step(1, () -> check("the mod's Config has them among its files", ConfigScreenTests.press(spanish ? "Enemigos y jefes" : "Enemies and bosses")));
            told(mc, "...it opens, and tells how hard they are");
            step(5, () -> screenshot("omoritest_foes_" + code + "_0.png"));
            step(1, () -> press(GLFW.GLFW_KEY_DOWN));
            step(1, () -> press(GLFW.GLFW_KEY_DOWN));
            told(mc, "(the rest)");
            step(3, () -> screenshot("omoritest_foes_" + code + "_1_rest.png"));
            for (FoeSheet sheet : some()) {
                step(1, () -> all(mc).pointAt(sheet.id));
                told(mc, "(" + sheet.id + ")");
                step(3, () -> screenshot("omoritest_foes_" + code + "_2_" + sheet.id + ".png"));
            }
            for (FoeSheet sheet : some()) {
                step(1, () -> {
                    all(mc).pointAt(sheet.id);
                    press(GLFW.GLFW_KEY_ENTER);
                });
                step(1, () -> check("ENTER: its own settings (" + sheet.id + ")", one(mc) != null));
                told(mc, "(" + sheet.id + ")");
                step(3, () -> screenshot("omoritest_foes_" + code + "_3_" + sheet.id + ".png"));
                sheet.skills().stream().filter(skill -> !skill.knobs().isEmpty()).reduce((first, last) -> last).ifPresent(skill -> {
                    step(1, () -> one(mc).pointAt(skill.id() + "." + skill.knobs().getFirst().key));
                    step(3, () -> screenshot("omoritest_foes_" + code + "_4_" + sheet.id + "_skill.png"));
                });
                step(1, () -> press(GLFW.GLFW_KEY_X));
                step(1, () -> check("...and back", all(mc) != null));
            }
            if (spanish) {
                changed(mc);
                elsewhere(mc);
            }
            step(1, () -> mc.setScreen(null));
        }
        int scale = mc.options.guiScale().get();
        step(1, () -> openConfig(mc));
        step(5, () -> ConfigScreenTests.press("Enemies and bosses"));
        for (int size : new int[]{1, 2, 3, 4}) {
            step(1, () -> setGuiScale(size));
            step(5, () -> screenshot("omoritest_foes_scale_" + size + ".png"));
        }
        step(1, () -> {
            setGuiScale(scale);
            mc.setScreen(null);
        });
    }

    /** One of a few, to be looked at: a boss of several, one of those met by the dozen, whoever there is of the rest. */
    private static List<FoeSheet> some() {
        List<FoeSheet> some = new ArrayList<>();
        for (String id : new String[]{"sprout_mole", "kel", "stranger", "abbi", "king_crawler", "something", "something_in_the_walls", "kite_kid", "melon_mimic", "mirror_omori"}) {
            if (FoeBook.of(id) != null) some.add(FoeBook.of(id));
        }
        return some;
    }

    private static void told(Minecraft mc, String what) {
        // (A frame or two, for it to ask for what it tells now.)
        step(3, () -> {
        });
        until(900, what, () -> all(mc) != null && all(mc).toldForTests() || one(mc) != null && one(mc).toldForTests());
    }

    private static void changed(Minecraft mc) {
        FoeSheet mole = FoeBook.of("sprout_mole");
        // The difficulty: one to its right, all of them; not used till it is applied.
        step(1, () -> all(mc).pointAt("difficulty"));
        step(1, () -> press(GLFW.GLFW_KEY_RIGHT));
        step(1, () -> check("DIFFICULTY, right: HARD, and nothing used yet", Difficulty.of(FoesScreen.chosenForTests()) == Difficulty.HARD && !FoeRules.settings().any("")));
        told(mc, "...and told");
        step(3, () -> screenshot("omoritest_foes_es_es_5_hard.png"));
        step(1, () -> {
            all(mc).pointAt("button.1");
            press(GLFW.GLFW_KEY_ENTER);
        });
        step(2, () -> check("APPLY: used, and written", Difficulty.of(FoeRules.settings()) == Difficulty.HARD && file().contains("damage = 1.3") && FoeRules.of(mole).times(FoeStat.DAMAGE) == 1.3F));
        step(3, () -> screenshot("omoritest_foes_es_es_6_applied.png"));
        // Looked for.
        step(1, () -> type("sprout"));
        step(1, () -> check("typed: only those of that name", all(mc).ids().equals(List.of("sprout_mole"))));
        step(3, () -> screenshot("omoritest_foes_es_es_7_looked_for.png"));
        step(1, () -> type("zzz"));
        step(3, () -> screenshot("omoritest_foes_es_es_8_nobody.png"));
        step(1, () -> check("...nobody of that one", all(mc).ids().isEmpty()));
        step(1, () -> {
            for (int i = 0; i < 9; i++) press(GLFW.GLFW_KEY_BACKSPACE);
        });
        step(1, () -> check("...all of them again, where one was", all(mc).ids().size() == FoeBook.all().size() + 3));
        // One's own: by keys, typed, by mouse.
        step(1, () -> {
            all(mc).pointAt("sprout_mole");
            press(GLFW.GLFW_KEY_ENTER);
        });
        step(1, () -> {
            one(mc).pointAt("heart");
            for (int i = 0; i < 5; i++) press(GLFW.GLFW_KEY_RIGHT);
        });
        step(1, () -> check("its HEART, five to the right: x1.5", one(mc).valueOf("heart").equals("x1.5")));
        step(1, () -> {
            one(mc).pointAt("damage");
            type("2,5");
        });
        step(2, () -> screenshot("omoritest_foes_es_es_9_typing.png"));
        step(1, () -> press(GLFW.GLFW_KEY_ENTER));
        step(1, () -> check("its DAMAGE typed: x2.5", one(mc).valueOf("damage").equals("x2.5")));
        step(1, () -> {
            one(mc).pointAt("levels.vast_forest");
            press(GLFW.GLFW_KEY_RIGHT);
            press(GLFW.GLFW_KEY_RIGHT);
            press(GLFW.GLFW_KEY_Z);
            press(GLFW.GLFW_KEY_LEFT);
        });
        step(3, () -> screenshot("omoritest_foes_es_es_10_levels.png"));
        step(1, () -> {
            int[] was = {mole.kind.fewestLevel(), mole.kind.mostLevel()}, is = FoesScreen.chosenForTests().levels(FoeSettings.levels(mole, FoePlace.VAST_FOREST));
            LOGGER.info("[OMORITEST] its levels there: {} to {}, they were {} to {}", is == null ? "-" : is[0], is == null ? "-" : is[1], was[0], was[1]);
            check("its levels in the VAST FOREST: both two more, then the fewest one less", is != null && is[0] == was[0] + 1 && is[1] == was[1] + 2);
        });
        step(1, () -> {
            double[] at = one(mc).rowForTests("others.are", 1);
            mc.screen.mouseMoved(at[0], at[1]);
            mc.screen.mouseClicked(at[0], at[1], GLFW.GLFW_MOUSE_BUTTON_LEFT);
        });
        step(1, () -> check("a click on its >: with whoever is no OMORI, it defends itself", FoesScreen.chosenForTests().withOthers(mole) == Others.DEFENDS));
        step(3, () -> screenshot("omoritest_foes_es_es_11_others.png"));
        step(1, () -> {
            one(mc).pointAt("skip");
            press(GLFW.GLFW_KEY_SPACE);
        });
        step(1, () -> check("SKIP: it does not", !FoesScreen.chosenForTests().yes(FoeSettings.does(mole, mole.skills().get(1)), true)));
        told(mc, "...and told");
        step(3, () -> screenshot("omoritest_foes_es_es_12_skip.png"));
        step(1, () -> {
            one(mc).pointAt("button.0");
            press(GLFW.GLFW_KEY_Z);
        });
        serverCheck(5, "APPLY: all of it used, those of its HEART in the world", player -> {
            FoeRules rules = FoeRules.of(mole);
            LOGGER.info("[OMORITEST] {}", FoeRules.settings());
            return Math.abs(rules.times(FoeStat.HEART) - 1.25 * 1.5) < 1e-4 && Math.abs(rules.times(FoeStat.DAMAGE) - 1.3 * 2.5) < 1e-4 && rules.others() == Others.DEFENDS && !rules.may(mole.skills().get(1));
        });
        step(3, () -> screenshot("omoritest_foes_es_es_13_applied.png"));
        step(1, () -> {
            one(mc).pointAt("heart");
            press(GLFW.GLFW_KEY_DELETE);
        });
        step(1, () -> check("DELETE: its HEART as it comes", one(mc).valueOf("heart").equals("x1")));
        step(1, () -> press(GLFW.GLFW_KEY_ESCAPE));
        step(2, () -> check("left without applying: nothing of that used, and still there", all(mc) != null && FoeRules.settings().any("foes.sprout_mole")
                && FoeRules.of(mole).times(FoeStat.HEART) > 1.8F && !FoesScreen.chosenForTests().equals(FoeRules.settings())));
        step(3, () -> screenshot("omoritest_foes_es_es_14_back.png"));
        // A group.
        step(1, () -> {
            all(mc).pointAt("bosses");
            press(GLFW.GLFW_KEY_ENTER);
        });
        told(mc, "(all the bosses at once)");
        step(3, () -> screenshot("omoritest_foes_es_es_15_bosses.png"));
        step(1, () -> {
            one(mc).pointAt("fight.against");
            press(GLFW.GLFW_KEY_RIGHT);
        });
        told(mc, "...against any other player");
        step(3, () -> screenshot("omoritest_foes_es_es_16_bosses_others.png"));
        step(1, () -> press(GLFW.GLFW_KEY_X));
        step(1, () -> {
            all(mc).pointAt("button.2");
            press(GLFW.GLFW_KEY_ENTER);
            all(mc).pointAt("button.1");
            press(GLFW.GLFW_KEY_ENTER);
        });
        step(2, () -> check("AS THEY COME, APPLY: nothing set", !FoeRules.settings().any("")));
    }

    // ---------------------------------------------------------------- from OMORI's own menu

    private static void menu(Minecraft mc) {
        section("foes.menu");
        commands(2, "class @s omori", "omoriexp @s level 50", "emotion @s neutral");
        for (String code : new String[]{"es_es", "en_us"}) {
            language(mc, code);
            step(3, OmoriMenuScreen::open);
            step(5, () -> {
                press(GLFW.GLFW_KEY_RIGHT);
                press(GLFW.GLFW_KEY_RIGHT);
                press(GLFW.GLFW_KEY_RIGHT);
            });
            step(2, () -> press(GLFW.GLFW_KEY_Z));
            step(2, () -> press(GLFW.GLFW_KEY_UP));
            step(3, () -> screenshot("omoritest_foes_menu_" + code + ".png"));
            step(1, () -> press(GLFW.GLFW_KEY_Z));
            told(mc, "OMORI's menu, OPTIONS, the last of them: it opens");
            step(1, () -> press(GLFW.GLFW_KEY_ESCAPE));
            step(2, () -> check("...left: back in the menu", mc.screen instanceof OmoriMenuScreen));
            step(1, () -> mc.setScreen(null));
        }
    }

    // ---------------------------------------------------------------- /omorifoes

    private static void command() {
        section("foes.command");
        commands(5, "omorifoes reset", "omorifoes difficulty nightmare", "omorifoes set foes.kel.heart 2", "omorifoes set foes.sprout_mole.levels.vast_forest 5 12",
                "omorifoes set foes.sprout_mole.others.are ignores", "omorifoes set foes.sprout_mole.skills.skip.does false", "omorifoes set foes.kel.heart twice",
                "omorifoes set foes.kel.hearts 2", "omorifoes set foes.sprout_mole.emotion furious");
        serverCheck(5, "/omorifoes: a difficulty, numbers, levels, words; nothing of what makes no sense", player -> {
            FoeSettings now = FoeRules.settings();
            FoeSheet mole = FoeBook.of("sprout_mole"), kel = FoeBook.of("kel");
            LOGGER.info("[OMORITEST] {}", now);
            OmoriFoesCommand.now().forEach(line -> LOGGER.info("[OMORITEST] {}", line.getString()));
            OmoriFoesCommand.lines(mole).forEach(line -> LOGGER.info("[OMORITEST] {}", line.getString()));
            OmoriFoesCommand.fight(kel, 0).forEach(line -> LOGGER.info("[OMORITEST] {}", line.getString()));
            int[] levels = now.levels(FoeSettings.levels(mole, FoePlace.VAST_FOREST));
            return Difficulty.of(now.without("foes")) == Difficulty.NIGHTMARE && now.number("foes.kel.heart", 1) == 2 && levels != null && levels[0] == 5 && levels[1] == 12
                    && now.withOthers(mole) == Others.IGNORES && !FoeRules.of(mole).may(mole.skills().get(1)) && now.many("foes") == 4 && now.itsEmotion(mole) == null;
        });
        commands(5, "omorifoes", "omorifoes show sprout_mole", "omorifoes fight sprout_mole", "omorifoes fight kel 30", "omorifoes reset sprout_mole");
        serverCheck(5, "...that one as it comes, the rest as set", player -> !FoeRules.settings().any("foes.sprout_mole") && FoeRules.settings().any("foes.kel"));
        commands(5, "omorifoes reset");
        serverCheck(5, "...all of them", player -> !FoeRules.settings().any("") && String.format(Locale.ROOT, "%.1f", FoeRules.of(FoeBook.of("kel")).times(FoeStat.HEART)).equals("1.0"));
    }
}
