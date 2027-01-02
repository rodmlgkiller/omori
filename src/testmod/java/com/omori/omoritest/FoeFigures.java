package com.omori.omoritest;

import com.omori.omorimod.clams.ClamsUtil;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.foe.OmoriFoe;
import com.omori.omorimod.item.KnifeKind;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import static com.omori.omoritest.OmoriTestMod.LOGGER;

/**
 * What each of OMORI's enemies is, in figures: written down once as they were before anything of them could be set (2027-01-02,
 * the commit before omori-foes.toml: assets/omoritest/foes_as_they_came.txt), to see that with nothing set they still are.
 */
final class FoeFigures {

    private static final String AS_THEY_CAME = "/assets/omoritest/foes_as_they_came.txt";

    private FoeFigures() {
    }

    static Map<String, Double> now(Fighter omori, LivingEntity other) {
        Map<String, Double> figures = new TreeMap<>();
        EvenTests.eachFoe(omori, (name, foe) -> {
            figures.put(name + ": its HEART", (double) foe.getMaxHealth() * foe.heartScale());
            figures.put(name + ": its health", (double) foe.getMaxHealth());
            figures.put(name + ": its blow", (double) foe.omoriDamage());
            figures.put(name + ": its speed", foe.getAttributeValue(Attributes.MOVEMENT_SPEED));
            figures.put(name + ": how far it sees", foe.getAttributeValue(Attributes.FOLLOW_RANGE));
            figures.put(name + ": its armor", foe.getAttributeValue(Attributes.ARMOR));
            figures.put(name + ": not pushed", foe.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
            for (int level : new int[]{1, 20, 40, 50}) {
                omori.is(level, KnifeKind.SHINY, Emotion.NEUTRAL);
                figures.put(name + ": on an OMORI of level " + level, (double) foe.damageTo(omori));
                figures.put(name + ": a quarter of an OMORI of level " + level, (double) foe.damageTo(omori, 0.25F));
                figures.put(name + ": a quarter of an OMORI of level " + level + ", through its DEFENSE", (double) foe.damageTo(omori, 0.25F, true));
            }
            figures.put(name + ": on anyone else", (double) foe.damageTo(other));
            figures.put(name + ": a quarter of an OMORI, on anyone else", (double) foe.damageTo(other, 0.25F));
            figures.put(name + ": CLAMS it is worth", (double) ClamsUtil.worth(foe));
            figures.put(name + ": Minecraft's experience", (double) foe.getExperienceReward(omori.serverLevel(), null));
            for (Emotion emotion : new Emotion[]{Emotion.NEUTRAL, Emotion.HAPPY, Emotion.SAD, Emotion.ANGRY}) {
                EmotionUtil.forceAndSync(foe, emotion);
                foe.getRandom().setSeed(5);
                figures.put(name + ": EXP, " + emotion, (double) foe.expGiven());
                foe.getRandom().setSeed(5);
                figures.put(name + ": CLAMS, " + emotion, (double) foe.clamsGiven());
            }
        });
        return figures;
    }

    /** Written in the game's folder, to be put among the tests' things. */
    static void write(Map<String, Double> figures) {
        StringBuilder text = new StringBuilder();
        figures.forEach((name, value) -> text.append(name).append('=').append(String.format(Locale.ROOT, "%.5f", value)).append('\n'));
        try {
            Files.writeString(Path.of("foes_as_they_came.txt"), text);
        } catch (IOException e) {
            LOGGER.error("[OMORITEST] not written", e);
        }
    }

    /** How many of them are not as they came (and of those that came, how many there are no more). */
    static int changed(Map<String, Double> figures) {
        Map<String, Double> came = new TreeMap<>();
        try (InputStream in = FoeFigures.class.getResourceAsStream(AS_THEY_CAME)) {
            if (in == null) {
                LOGGER.info("[OMORITEST] no {}", AS_THEY_CAME);
                return -1;
            }
            BufferedReader lines = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = lines.readLine()) != null; ) {
                int at = line.lastIndexOf('=');
                if (at > 0) came.put(line.substring(0, at), Double.parseDouble(line.substring(at + 1)));
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        int changed = 0;
        for (Map.Entry<String, Double> one : came.entrySet()) {
            Double value = figures.get(one.getKey());
            if (value == null || Math.abs(value - one.getValue()) > 2e-5 + Math.abs(one.getValue()) * 1e-5) {
                if (changed++ < 40) {
                    LOGGER.info("[OMORITEST] {}: {} (as they came: {})", one.getKey(), value, one.getValue());
                }
            }
        }
        LOGGER.info("[OMORITEST] {} figures of the enemies as they came, {} now; {} not the same", came.size(), figures.size(), changed);
        return changed;
    }
}
