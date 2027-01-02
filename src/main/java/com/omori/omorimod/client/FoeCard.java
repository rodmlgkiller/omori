package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.balance.Balance;
import com.omori.omorimod.balance.FoeDuel;
import com.omori.omorimod.foe.book.FoePlace;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.FoeSettings;
import com.omori.omorimod.foe.book.FoeSheet;
import com.omori.omorimod.foe.book.FoeSkill;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.ToIntFunction;

import static com.omori.omorimod.client.CanvasScreen.GREY;
import static com.omori.omorimod.client.CanvasScreen.WHITE;
import static com.omori.omorimod.client.CanvasScreen.YELLOW;
import static com.omori.omorimod.client.FoeRowsScreen.DARK;
import static com.omori.omorimod.client.FoeRowsScreen.GREEN;
import static com.omori.omorimod.client.FoeRowsScreen.KEY;
import static com.omori.omorimod.client.FoeRowsScreen.PANEL_W;
import static com.omori.omorimod.client.FoeRowsScreen.PANEL_X;
import static com.omori.omorimod.client.FoeRowsScreen.PANELS_H;
import static com.omori.omorimod.client.FoeRowsScreen.RED;
import static com.omori.omorimod.client.FoeRowsScreen.TOP;
import static com.omori.omorimod.foe.book.FoeWords.blowOnOthers;
import static com.omori.omorimod.foe.book.FoeWords.heart;
import static com.omori.omorimod.foe.book.FoeWords.levels;
import static com.omori.omorimod.foe.book.FoeWords.number;
import static com.omori.omorimod.foe.book.FoeWords.part;
import static com.omori.omorimod.foe.book.FoeWords.seconds;
import static com.omori.omorimod.foe.book.FoeWords.takes;
import static com.omori.omorimod.foe.book.FoeWords.usual;

/**
 * What is told of OMORI's enemies on the right of their screens (FoesScreen, FoeScreen), as they come beside as they are set:
 * one's picture, its figures or those of something it does, and how a fight with it goes, for an OMORI and for a player who
 * is none; or how hard each of many is, at a glance.
 */
final class FoeCard {

    private static final ResourceLocation UNKNOWN = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/gui/foes/unknown.png");
    private static final Map<ResourceLocation, ResourceLocation> PICTURES = new HashMap<>();
    /** How big a picture is, and its file. */
    private static final int PICTURE = 64;
    private static final int LEFT = PANEL_X + 14, RIGHT = PANEL_X + PANEL_W - 14, COMES_X = PANEL_X + 178, SET_X = PANEL_X + 262;
    /** What each word for a fight is written in: nothing to it, easy, fair, hard, very hard, next to nobody; not to be beaten. */
    private static final int[] HARD = {GREEN, GREEN, WHITE, 0xFFFFB347, 0xFFFF6A4D, 0xFFE0102E, 0xFFC77DFF};
    /** Minecraft's own heart, beside what is taken of whoever is no OMORI. */
    private static final ResourceLocation HEART = ResourceLocation.withDefaultNamespace("hud/heart/full");
    /** From the figures' first line to the fights. */
    private static final int FIGURES_H = 92;

    private FoeCard() {
    }

    static void picture(GuiGraphics graphics, ResourceLocation picture, float x, float y, int size) {
        ResourceLocation there = PICTURES.computeIfAbsent(picture, its -> Minecraft.getInstance().getResourceManager().getResource(its).isPresent() ? its : UNKNOWN);
        RenderSystem.enableBlend();
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(size / (float) PICTURE, size / (float) PICTURE, 1);
        graphics.blit(there, 0, 0, 0, 0, PICTURE, PICTURE, PICTURE, PICTURE);
        graphics.pose().popPose();
    }

    // ---------------------------------------------------------------- one of them

    /** All of it, of that one there, as set in {@code settings}; {@code skill}: the thing it does that is being looked at, or null. */
    static void draw(CanvasScreen on, GuiGraphics graphics, FoeSheet sheet, FoePlace place, FoeSettings settings, @Nullable FoeSkill skill) {
        FoeRules comes = new FoeRules(FoeSettings.AS_IT_COMES, sheet), set = new FoeRules(settings, sheet);
        picture(graphics, sheet.picture(), LEFT - 2, TOP + 9, 48);
        on.fitted(graphics, sheet.title(), LEFT + 56, TOP + 13, 226, WHITE, 1.5F);
        on.fitted(graphics, skill == null ? Component.translatable(KEY + (sheet.boss ? "card.boss" : "card.common"), place.title()) : skill.title(), LEFT + 56, TOP + 32, 226,
                skill == null ? GREY : YELLOW, 1.1F);
        int[] levels = set.levels(place), came = comes.levels(place);
        on.fitted(graphics, Component.translatable(KEY + "card.level", levels(levels)), LEFT + 56, TOP + 46, 226, java.util.Arrays.equals(levels, came) ? GREY : YELLOW, 1.1F);
        int y = TOP + 64;
        on.centred(graphics, Component.translatable(KEY + "card.comes"), COMES_X, y, GREY, 1);
        on.centred(graphics, Component.translatable(KEY + "card.set"), SET_X, y, YELLOW, 1);
        List<Figure> figures = figures(sheet, place, settings, skill, set);
        int step = Math.min(15, FIGURES_H / Math.max(1, figures.size()));
        for (int i = 0; i < figures.size(); i++) {
            both(on, graphics, figures.get(i), y + 15 + step * i, comes, set);
        }
        y = TOP + 172;
        graphics.fill(LEFT, y, RIGHT, y + 1, GREY);
        int omori = FoeFights.omoriLevel(sheet, place);
        graphics.renderItem(new ItemStack(Balance.knife(omori).item()), LEFT - 2, y + 6);
        on.fitted(graphics, Component.translatable(KEY + "card.omori", omori), LEFT + 20, y + 10, 264, WHITE, 1.15F);
        fight(on, graphics, sheet, place, settings, false, y + 25);
        y += 65;
        graphics.fill(LEFT, y, RIGHT, y + 1, DARK);
        int x = LEFT - 2;
        for (Item item : List.of(FoeFights.loadout.weapon(), FoeFights.loadout.armor().get(1))) {
            if (item != Items.AIR) {
                GearWords.picture(graphics, item, x, y + 5);
                x += 18;
            }
        }
        on.fitted(graphics, Component.translatable(KEY + "card.other"), x + 4, y + 10, RIGHT - x - 4, WHITE, 1.15F);
        fight(on, graphics, sheet, place, settings, true, y + 25);
    }

    /** One line of figures: its name (foes.omori.card.), what it says by some rules, whether it is Minecraft's hearts. */
    private record Figure(String name, Function<FoeRules, Component> what, boolean hearts) {

        Figure(String name, Function<FoeRules, Component> what) {
            this(name, what, false);
        }
    }

    /** Its figures: what it has, what its blows take and how often, what it gives; or those of {@code skill}, one thing it does. */
    private static List<Figure> figures(FoeSheet sheet, FoePlace place, FoeSettings settings, @Nullable FoeSkill skill, FoeRules set) {
        int omori = FoeFights.omoriLevel(sheet, place), was = FoeFights.level(FoeSettings.AS_IT_COMES, sheet, place, omori), is = FoeFights.level(settings, sheet, place, omori);
        if (skill != null) {
            FoeSkill there = sheet.skill(place, skill);
            return there == null ? List.of(new Figure("does", rules -> Component.translatable(KEY + "card.elsewhere"))) : figures(there, place, rules -> rules == set ? is : was);
        }
        FoeSkill blow = usual(sheet, place);
        List<Figure> figures = new ArrayList<>();
        figures.add(new Figure("heart", rules -> number(heart(rules, place, rules == set ? is : was))));
        if (blow != null) {
            figures.add(new Figure("blow", rules -> takes(rules, blow, place, rules == set ? is : was)));
            figures.add(new Figure("blow.others", rules -> halves(blowOnOthers(rules, blow, place, rules == set ? is : was)), true));
            figures.add(new Figure("every", rules -> blow.isLast() ? Component.translatable(KEY + "card.once") : seconds(rules.wait(blow, blow.least()), rules.wait(blow, blow.most()))));
        }
        int[] gave = sheet.gives(place, was), gives = sheet.gives(place, is);
        figures.add(new Figure("exp", rules -> number(rules.exp((rules == set ? gives : gave)[0]))));
        figures.add(new Figure("clams", rules -> number(rules.clams((rules == set ? gives : gave)[1]))));
        return figures;
    }

    /** ...and those of one thing it does there, of whatever level it is by those rules. */
    private static List<Figure> figures(FoeSkill skill, FoePlace place, ToIntFunction<FoeRules> level) {
        List<Figure> figures = new ArrayList<>();
        if (!skill.always()) {
            figures.add(new Figure("does", rules -> Component.translatable(KEY + (rules.may(skill) ? "yes" : "no"))));
        }
        if (skill.share() > 0) {
            figures.add(new Figure("takes", rules -> takes(rules, skill, place, level.applyAsInt(rules))));
            figures.add(new Figure("blow.others", rules -> halves(blowOnOthers(rules, skill, place, level.applyAsInt(rules))), true));
        } else if (skill.heals() > 0) {
            figures.add(new Figure("heals", rules -> part(rules.heals(skill))));
        }
        if (skill.brings() > 0) {
            figures.add(new Figure("many", rules -> number(rules.many(skill))));
        } else if (skill.blows() > 1) {
            figures.add(new Figure("blows", rules -> number(rules.blows(skill))));
        }
        if (skill.most() > 0) {
            figures.add(new Figure("every", rules -> seconds(rules.wait(skill, skill.least()), rules.wait(skill, skill.most()))));
        }
        if (skill.warning() > 0) {
            figures.add(new Figure("warning", rules -> seconds(rules.warning(skill), rules.warning(skill))));
        }
        if (skill.lasts() > 0) {
            figures.add(new Figure("lasts", rules -> seconds(rules.lasts(skill, skill.lasts()), rules.lasts(skill, skill.lasts()))));
        }
        return figures;
    }

    /** What is told of it as it comes and as it is set. */
    private static void both(CanvasScreen on, GuiGraphics graphics, Figure figure, int y, FoeRules comes, FoeRules set) {
        Component was = figure.what.apply(comes), is = figure.what.apply(set);
        on.fitted(graphics, Component.translatable(KEY + "card." + figure.name), LEFT, y, COMES_X - 40 - LEFT, GREY, 1.1F);
        within(on, graphics, was, COMES_X, y, WHITE, figure.hearts);
        within(on, graphics, is, SET_X, y, was.getString().equals(is.getString()) ? WHITE : YELLOW, figure.hearts);
    }

    private static void within(CanvasScreen on, GuiGraphics graphics, Component what, int middle, int y, int color, boolean hearts) {
        float size = Math.min(1.15F, 80F / Math.max(1, on.width(what, 1)));
        on.centred(graphics, what, middle - (hearts ? 6 : 0), y, color, size);
        if (hearts) {
            graphics.blitSprite(HEART, middle - 4 + Math.round(on.width(what, size) / 2F), y, 9, 9);
        }
    }

    /** That damage in Minecraft's hearts. */
    private static Component halves(double damage) {
        return number(damage / 2);
    }

    // ---------------------------------------------------------------- how a fight with it goes

    /** Both of them, one over the other: of a hundred, how many whoever fights it wins; a word for it; how long it lasts. */
    private static void fight(CanvasScreen on, GuiGraphics graphics, FoeSheet sheet, FoePlace place, FoeSettings settings, boolean other, int y) {
        line(on, graphics, "card.comes", FoeFights.told(FoeSettings.AS_IT_COMES, sheet, place, other), y, GREY);
        line(on, graphics, "card.set", FoeFights.told(settings, sheet, place, other), y + 18, YELLOW);
    }

    private static void line(CanvasScreen on, GuiGraphics graphics, String name, @Nullable FoeDuel.Told told, int y, int color) {
        on.fitted(graphics, Component.translatable(KEY + name), LEFT, y + 3, 66, color, 1);
        int left = LEFT + 70;
        bar(graphics, told, left, y, 82);
        if (told == null) {
            on.text(graphics, Component.literal("..."), left + 90, y + 3, GREY, 1.15F);
            return;
        }
        on.text(graphics, Component.literal(Math.round(told.wins()) + "%"), left + 88, y + 2, WHITE, 1.15F);
        on.fitted(graphics, Component.translatable(KEY + "hard." + told.hard()), left + 122, y + 2, RIGHT - 30 - left - 122, HARD[told.hard()], 1.1F);
        long seconds = Math.round(told.seconds());
        Component lasts = seconds < 90 ? Component.translatable(KEY + "card.seconds", seconds)
                : Component.translatable(KEY + "card.minutes", seconds / 60, String.format(java.util.Locale.ROOT, "%02d", seconds % 60));
        on.text(graphics, lasts, RIGHT - on.width(lasts, 1), y + 3, GREY, 1);
    }

    /** As much of it light as whoever fights it wins; the rest, the enemy's, red. */
    private static void bar(GuiGraphics graphics, @Nullable FoeDuel.Told told, int x, int y, int w) {
        graphics.fill(x, y, x + w, y + 13, WHITE);
        graphics.fill(x + 1, y + 1, x + w - 1, y + 12, 0xFF000000);
        if (told != null) {
            int theirs = Math.clamp(Math.round((w - 4) * told.wins() / 100), 0, w - 4);
            graphics.fill(x + 2, y + 2, x + 2 + theirs, y + 11, WHITE);
            graphics.fill(x + 2 + theirs, y + 2, x + w - 2, y + 11, RED);
        }
    }

    /** More of it in words, for the line below: what it is reckoned by, and what each of the two is left with. */
    static Component words(FoeSheet sheet, FoePlace place, FoeSettings settings, boolean other) {
        FoeDuel.Told told = FoeFights.told(settings, sheet, place, other);
        if (told == null) {
            return Component.translatable(KEY + "fight.reckoning");
        }
        Component blows = Component.literal(told.blows() > 9999 ? "-" : String.valueOf((int) Math.ceil(told.blows() - 1e-6))),
                theirs = Component.literal(told.foeBlows() > 9999 ? "-" : String.valueOf((int) Math.ceil(told.foeBlows() - 1e-6)));
        if (told.hard() == 6) {
            // (Nothing does; or, before one who is no OMORI, nobody but an OMORI.)
            return Component.translatable(KEY + "fight.never" + (sheet.falls(false) && !sheet.falls(other) ? ".other" : ""), theirs);
        }
        return Component.translatable(KEY + "fight." + (told.left() >= 0 ? "won" : "lost"), blows, theirs, Math.round(100 * (told.left() >= 0 ? told.left() : Math.max(0, told.foeLeft()))));
    }

    // ---------------------------------------------------------------- many of them at a glance

    /** How hard each of those is, one under another: as it comes and as it is set, for an OMORI of its level (or whoever is none). */
    static void many(CanvasScreen on, GuiGraphics graphics, List<FoeSheet> sheets, FoeSettings settings, boolean other) {
        on.fitted(graphics, Component.translatable(KEY + (other ? "many.other" : "many.omori")), LEFT, TOP + 12, 284, WHITE, 1.15F);
        on.centred(graphics, Component.translatable(KEY + "card.comes"), LEFT + 176, TOP + 28, GREY, 1);
        on.centred(graphics, Component.translatable(KEY + "card.set"), LEFT + 251, TOP + 28, YELLOW, 1);
        int y = TOP + 41, step = Math.min(20, (PANELS_H - 46) / Math.max(1, sheets.size()));
        for (FoeSheet sheet : sheets) {
            picture(graphics, sheet.picture(), LEFT - 2, y, Math.min(18, step));
            on.fitted(graphics, sheet.title(), LEFT + 20, y + 4, 118, WHITE, 1.05F);
            word(on, graphics, FoeFights.told(FoeSettings.AS_IT_COMES, sheet, sheet.home(), other), LEFT + 176, y + 4);
            word(on, graphics, FoeFights.told(settings, sheet, sheet.home(), other), LEFT + 251, y + 4);
            y += step;
        }
    }

    private static void word(CanvasScreen on, GuiGraphics graphics, @Nullable FoeDuel.Told told, int middle, int y) {
        Component word = told == null ? Component.literal("...") : Component.translatable(KEY + "hard." + told.hard());
        on.centred(graphics, word, middle, y, told == null ? GREY : HARD[told.hard()], Math.min(1.05F, 72F / Math.max(1, on.width(word, 1))));
    }
}
