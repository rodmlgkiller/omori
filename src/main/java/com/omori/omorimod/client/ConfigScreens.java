package com.omori.omorimod.client;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.balance.BalanceConfig;
import com.omori.omorimod.item.KnifeKind;
import com.omori.omorimod.stats.OmoriStatsConfig;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * The mod's config files edited in game (OmoriModClient): NeoForge's own screens, but the tables of OMORI's stats and
 * emotions name their rows "Level 1".."Level 50" and "Tier 1".."Tier 3" (NeoForge numbers them from 0), its knives' by their
 * names; and how strong an OMORI is (omori-balance.toml) and how hard its enemies are (omori-foes.toml) are chosen in screens of
 * their own, BalanceScreen and FoesScreen.
 */
public final class ConfigScreens {

    private ConfigScreens() {
    }

    public static Screen create(ModContainer container, Screen parent) {
        return new ConfigurationScreen(container, parent, (list, type, config, title) ->
                config.getSpec() == BalanceConfig.SPEC ? new BalanceScreen(list) : config.getSpec() == com.omori.omorimod.foe.book.FoesConfig.SPEC ? new FoesScreen(list)
                        : new Section(list, type, config, title));
    }

    /** NeoForge's screen of a section, its sections and tables opened as ours. */
    private static final class Section extends ConfigurationScreen.ConfigurationSectionScreen {

        Section(Screen parent, ModConfig.Type type, ModConfig config, Component title) {
            super(parent, type, config, title);
        }

        private Section(Context context, Screen parent, Map<String, Object> specs, String key,
                        Set<? extends UnmodifiableConfig.Entry> entries, Component title) {
            super(context, parent, specs, key, entries, title);
        }

        @Override
        protected Element createSection(String key, UnmodifiableConfig subconfig, UnmodifiableConfig subsection) {
            Element made = super.createSection(key, subconfig, subsection);
            return made == null ? null : opening(made, key, () -> new Section(context, this, subconfig.valueMap(), key,
                    subsection.entrySet(), Component.translatable(getTranslationKey(key))).rebuild());
        }

        @Override
        protected <T> Element createList(String key, ModConfigSpec.ListValueSpec spec, ModConfigSpec.ConfigValue<List<T>> list) {
            Element made = super.createList(key, spec, list);
            if (made == null || context.modSpec() != OmoriStatsConfig.SPEC) {
                return made;
            }
            return opening(made, key, () -> new Table<>(Context.list(context, this), key,
                    Component.translatable("neoforge.configuration.uitext.breadcrumb.order", getTitle(), ConfigurationScreen.CRUMB_SEPARATOR,
                            getTranslationComponent(key)), spec, list).built());
        }

        /** The same row, its button opening {@code screen}. */
        private Element opening(Element made, String key, Supplier<ConfigurationScreen.ConfigurationSectionScreen> screen) {
            Button button = Button.builder(made.widget().getMessage(),
                            pressed -> minecraft.setScreen(sectionCache.computeIfAbsent(key, k -> screen.get())))
                    .tooltip(Tooltip.create(made.tooltip())).width(Button.DEFAULT_WIDTH).build();
            return new Element(made.name(), made.tooltip(), button, false);
        }
    }

    private static final class Table<T> extends ConfigurationScreen.ConfigurationListScreen<T> {

        Table(Context context, String key, Component title, ModConfigSpec.ListValueSpec spec, ModConfigSpec.ConfigValue<List<T>> list) {
            super(context, key, title, spec, list);
        }

        /** Its rows made (NeoForge's screens build theirs before they are shown). */
        ConfigurationScreen.ConfigurationSectionScreen built() {
            return rebuild();
        }

        @Override
        protected AbstractWidget createListLabel(int index) {
            // (Three values: an emotion's three tiers; as many as knives: theirs; else one a level.)
            int rows = spec.getDefault() instanceof List<?> values ? values.size() : 0;
            Component row = rows == KnifeKind.values().length && index < rows ? Component.literal(KnifeKind.values()[index].caps() + ":")
                    : Component.translatable(OmoriMod.MOD_ID + ".configuration.row." + (rows == 3 ? "tier" : "level"), index + 1);
            return new ListLabelWidget(0, 0, Button.DEFAULT_WIDTH, Button.DEFAULT_HEIGHT, row, index);
        }
    }
}
