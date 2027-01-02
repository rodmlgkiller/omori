package com.omori.omoritest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.OmoriNamesConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.config.ModConfigs;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import static com.omori.omoritest.OmoriTestMod.*;

/**
 * The test mod's section (OmoriTestMod) of the mod's config files edited in game (Mods, OMORI, Config; OmoriModClient):
 * every value and section with its name in both languages and a tooltip in Spanish, the screens walked through, and a
 * value changed there saved to its file and applied.
 */
final class ConfigScreenTests {

    private ConfigScreenTests() {
    }

    private static List<AbstractWidget> widgets(GuiEventListener node, List<AbstractWidget> into) {
        if (node instanceof AbstractWidget widget) {
            into.add(widget);
        }
        if (node instanceof ContainerEventHandler container) {
            container.children().forEach(child -> widgets(child, into));
        }
        return into;
    }

    private static List<AbstractWidget> widgets() {
        return widgets(Minecraft.getInstance().screen, new ArrayList<>());
    }

    /** Presses the first button that says {@code text}. */
    static boolean press(String text) {
        for (AbstractWidget widget : widgets()) {
            if (widget instanceof AbstractButton button && button.getMessage().getString().contains(text)) {
                button.onPress();
                return true;
            }
        }
        LOGGER.info("[OMORITEST] no button '{}' among {}", text, widgets().stream().map(w -> w.getMessage().getString()).toList());
        return false;
    }

    /** Presses the button next after the label {@code label} (a row of the config screen). */
    private static boolean pressAfter(String label) {
        boolean found = false;
        for (AbstractWidget widget : widgets()) {
            if (found && widget instanceof AbstractButton button) {
                button.onPress();
                return true;
            }
            found |= widget.getMessage().getString().equals(label) || widget.getMessage().getString().equals(label + "...");
        }
        LOGGER.info("[OMORITEST] no row '{}' among {}", label, widgets().stream().map(w -> w.getMessage().getString()).toList());
        return false;
    }

    static List<ModConfig> configs() {
        List<ModConfig> out = new ArrayList<>();
        for (ModConfig.Type type : ModConfig.Type.values()) {
            ModConfigs.getConfigSet(type).stream().filter(c -> c.getModId().equals(OmoriMod.MOD_ID)).forEach(out::add);
        }
        return out;
    }

    static JsonObject lang(String code) {
        try (var in = Minecraft.getInstance().getResourceManager()
                .open(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "lang/" + code + ".json"))) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    /** What lacks a name (either language) or, a value, its tooltip in Spanish; and the count looked at. */
    private static void walk(com.electronwill.nightconfig.core.UnmodifiableConfig level, JsonObject en, JsonObject es, List<String> missing,
                             int[] count) {
        level.valueMap().forEach((name, entry) -> {
            boolean value = entry instanceof ModConfigSpec.ValueSpec;
            String key = value && ((ModConfigSpec.ValueSpec) entry).getTranslationKey() != null
                    ? ((ModConfigSpec.ValueSpec) entry).getTranslationKey() : "omori.configuration." + name;
            count[0]++;
            if (!en.has(key) || !es.has(key) || value && !es.has(key + ".tooltip")) {
                missing.add(key);
            }
            if (entry instanceof com.electronwill.nightconfig.core.UnmodifiableConfig inner) {
                walk(inner, en, es, missing, count);
            }
        });
    }

    /** The mod's own Config, as its button among the Mods opens it (over nothing: closed, it is gone). */
    static boolean openConfig(Minecraft mc) {
        ModContainer mod = ModList.get().getModContainerById(OmoriMod.MOD_ID).orElseThrow();
        var factory = IConfigScreenFactory.getForMod(mod.getModInfo());
        factory.ifPresent(f -> mc.setScreen(f.createScreen(mod, mc.level == null ? mc.screen : null)));
        return factory.isPresent();
    }

    static void language(Minecraft mc, String code) {
        step(1, () -> {
            mc.getLanguageManager().setSelected(code);
            mc.reloadResourcePacks();
        });
        until(1200, "(in " + code + ")", () -> mc.getOverlay() == null);
    }

    static void sectionsConfigScreen(Minecraft mc) {
        section("config_screen");
        commands(10, "gamerule sendCommandFeedback false", "class @s omori", "gamemode spectator",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        step(1, () -> {
            JsonObject en = lang("en_us"), es = lang("es_es");
            List<String> missing = new ArrayList<>();
            int[] count = {0};
            configs().forEach(config -> {
                // (The enemies' has a screen of its own, never NeoForge's: FoeScreenTests.)
                if (config.getSpec() != com.omori.omorimod.foe.book.FoesConfig.SPEC) walk(((ModConfigSpec) config.getSpec()).getSpec(), en, es, missing, count);
                String file = "omori.configuration.section." + config.getFileName().replaceAll("[^a-zA-Z0-9]+", ".");
                if (!en.has(file) || !es.has(file) || !en.has(file + ".title") || !es.has(file + ".title")) {
                    missing.add(file);
                }
            });
            LOGGER.info("[OMORITEST] {} config files, {} entries, missing {}", configs().size(), count[0], missing);
            check("every config entry has its names and its tooltip", configs().size() == 12 && count[0] > 95 && missing.isEmpty());
        });
        language(mc, "es_es");
        step(5, () -> check("the mod's Config button has its screen", openConfig(mc)));
        step(10, () -> screenshot("omoritest_config_0_files.png"));
        step(1, () -> check("...the screen's files named", press("Pantalla e interfaz")));
        step(10, () -> screenshot("omoritest_config_1_client.png"));
        step(1, () -> check("...the portrait's section", pressAfter("Retrato")));
        step(10, () -> screenshot("omoritest_config_2_portrait.png"));
        step(1, () -> mc.screen.onClose());
        step(2, () -> mc.screen.onClose());
        step(2, () -> check("...the stats", press("Estadísticas y emociones")));
        step(5, () -> check("...by level", pressAfter("Estadísticas por nivel")));
        step(5, () -> screenshot("omoritest_config_3_stats.png"));
        step(1, () -> check("...HEART's table", pressAfter("CORAZÓN")));
        step(10, () -> screenshot("omoritest_config_4_heart.png"));
        step(1, () -> check("...its rows by level, from 1", widgets().stream().anyMatch(w -> w.getMessage().getString().equals("Nivel 1:"))
                && widgets().stream().noneMatch(w -> w.getMessage().getString().equals("0:"))));
        step(1, () -> mc.screen.onClose());
        step(2, () -> mc.screen.onClose());
        step(2, () -> mc.screen.onClose());
        step(2, () -> check("...\"Mari?\"", press("\"Mari?\"")));
        step(5, () -> check("...her section", pressAfter("\"Mari?\"")));
        step(10, () -> screenshot("omoritest_config_5_mari.png"));
        step(1, () -> mc.screen.onClose());
        step(2, () -> mc.screen.onClose());
        step(2, () -> check("...the fears", press("Miedos")));
        step(5, () -> check("...the dark's", pressAfter("Oscuridad")));
        step(10, () -> screenshot("omoritest_config_6_dark.png"));
        step(1, () -> mc.screen.onClose());
        step(2, () -> mc.screen.onClose());
        // OMORI's ultis on other players: both settings there, on as they come; one switched off there and back on.
        step(2, () -> check("...the ultis", press("Ultis (contra jugadores)")));
        step(5, () -> check("(both on, as they come)", com.omori.omorimod.followup.UltisConfig.even() && com.omori.omorimod.followup.UltisConfig.guard()));
        step(5, () -> screenshot("omoritest_config_8_ultis.png"));
        step(1, () -> check("\"Anti-oneshot\" switched off", pressAfter("Anti-oneshot")));
        step(2, () -> mc.screen.onClose());
        step(5, () -> check("...off in the game, the other still on", !com.omori.omorimod.followup.UltisConfig.guard() && com.omori.omorimod.followup.UltisConfig.even()));
        step(1, () -> {
            com.omori.omorimod.followup.UltisConfig.setForTests(true, true);
            com.omori.omorimod.followup.UltisConfig.SPEC.save();
        });
        // A value changed there: saved to its file, and what the game reads.
        step(2, () -> check("...OMORI's name", press("Nombre de OMORI")));
        step(5, () -> check("...its section", pressAfter("Nombre")));
        step(5, () -> check("(the chat's: as it comes, on)", OmoriNamesConfig.chat()));
        step(1, () -> check("\"En el chat\" switched off", pressAfter("En el chat")));
        step(5, () -> screenshot("omoritest_config_7_names.png"));
        step(1, () -> mc.screen.onClose());
        step(2, () -> mc.screen.onClose());
        step(10, () -> {
            ModConfig config = configs().stream().filter(c -> c.getSpec() == OmoriNamesConfig.SPEC).findFirst().orElseThrow();
            try {
                String file = Files.readString(config.getFullPath());
                LOGGER.info("[OMORITEST] {}: {}", config.getFullPath(), file.replace("\r\n", " | ").replace("\n", " | "));
                check("...off in the game and written in its file", !OmoriNamesConfig.chat() && file.contains("chat = false"));
            } catch (java.io.IOException e) {
                check("...its file read: " + e, false);
            }
        });
        step(1, () -> {
            OmoriNamesConfig.setForTests(true, true, true);
            OmoriNamesConfig.SPEC.save();
            mc.setScreen(null);
        });
        language(mc, "en_us");
    }
}
