package com.omori.omoritest;

import com.mojang.logging.LogUtils;
import com.omori.omorimod.OmoriClientConfig;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.InvulnerablePayload;
import com.omori.omorimod.stats.EmotionCombat;
import com.omori.omorimod.stats.OmoriArmor;
import com.omori.omorimod.stats.OmoriStats;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Dev-only scenario for the testClient run: once in the world it sets up an omori player, checks the server-side
 * rules, fights two husks, takes screenshots of the HUD (run-test/screenshots) and quits.
 * Results are logged with the [OMORITEST] prefix.
 */
@Mod(value = "omoritest", dist = Dist.CLIENT)
public final class OmoriTestMod {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ResourceLocation DEFENSE = ResourceLocation.fromNamespaceAndPath("omori", "defense");

    private record Step(int waitTicks, Runnable action) {
    }

    private final List<Step> steps = new ArrayList<>();
    private int stepIndex = -1;
    private int countdown = 100; // let the world load first
    private int failures = 0;
    private float recordedHealth;

    public OmoriTestMod() {
        Minecraft mc = Minecraft.getInstance();
        int startingGuiScale = mc.options.guiScale().get();

        // Omori players never regenerate, so the saved world may have left Dev nearly dead: heal first.
        commands(1, "gamemode survival", "time set noon", "weather clear", "effect clear @s", "kill @e[type=husk]",
                "effect give @s minecraft:instant_health 1 10 true");
        commands(5, "effect clear @s", "omoriexp @s set 0", "class @s none", "class @s omori",
                "emotion @s happy", "juice @s set 13", "xp set @s 7 levels", "xp set @s 10 points");
        serverCheck(5, "level 1: full 33/33 HEART, juice 13/20", player -> player.getMaxHealth() == 33
                && player.getHealth() == 33 && JuiceUtil.get(player).current() == 13 && JuiceUtil.get(player).max() == 20);
        step(1, () -> command("emotion @s afraid"));
        serverCheck(10, "omori ignores AFRAID", player -> EmotionUtil.get(player) == Emotion.HAPPY);

        // Damage to omori varies by +-20% (armor 6 lowers it a bit more).
        step(1, () -> command("damage @s 6"));
        serverCheck(10, "damage 6 -> between 0 and 7.2 taken", player -> {
            recordedHealth = player.getHealth();
            return recordedHealth < 33 && recordedHealth >= 33 - 7.2F;
        });
        serverCheck(1, "hunger pinned at 17 / saturation 0", player ->
                player.getFoodData().getFoodLevel() == 17 && player.getFoodData().getSaturationLevel() == 0);

        // OMORI EXP and the stats table.
        commands(1, "xp add @s 60 points");
        serverCheck(5, "60 vanilla XP -> level 2: HEART 36, JUICE 25", player -> OmoriExp.getLevel(player) == 2
                && player.getMaxHealth() == 36 && JuiceUtil.get(player).max() == 25);
        commands(1, "emotion @s neutral", "omoriexp @s set 999999");
        serverCheck(5, "level 50: HEART 360, JUICE 250, DEF 77, attack speed x2, move x1.1", player ->
                OmoriExp.getTotal(player) == 469543 && player.getMaxHealth() == 360 && JuiceUtil.get(player).max() == 250
                        && defense(player) == 77 && near(player.getAttributeValue(Attributes.ATTACK_SPEED), 8)
                        && near(player.getAttributeValue(Attributes.MOVEMENT_SPEED), 0.11));
        // Omori-only armor: no cap on the value, and at most 95% reduction (DEF 77 vs a 10 hit: 0.4 to 0.6 taken).
        commands(1, "attribute @s minecraft:generic.armor base set 100");
        serverCheck(5, "omori armor is not capped at 30 (100 + 77)", player -> near(OmoriArmor.uncappedArmor(player), 177));
        commands(1, "attribute @s minecraft:generic.armor base set 0", "effect give @s minecraft:instant_health 1 20 true");
        recordHealth(10);
        commands(1, "damage @s 10 minecraft:mob_attack");
        serverCheck(10, "armor stops 95% at most (10 hit -> 0.4..0.6)", player -> {
            float taken = recordedHealth - player.getHealth();
            return taken >= 0.4F - 1e-4F && taken <= 0.6F + 1e-4F;
        });
        commands(1, "omoriexp @s level 7", "omoriexp @s add 425");
        serverCheck(5, "level 7: HEART 66, JUICE 41, DEF 11, attack +1.3, attack speed x1.15", player ->
                OmoriExp.getLevel(player) == 7 && player.getMaxHealth() == 66 && JuiceUtil.get(player).max() == 41
                        && defense(player) == 11 && near(player.getAttributeValue(Attributes.ATTACK_DAMAGE), 2.3)
                        && near(player.getAttributeValue(Attributes.ATTACK_SPEED), 4.6));

        // Emotions change the stats (level 7: ATK 13, DEF 11, SPD 15).
        commands(1, "emotion @s sad");
        serverCheck(5, "SAD: DEF x1.25 = 13.75, SPD x0.8 -> attack speed 4.48", player ->
                near(defense(player), 13.75) && near(player.getAttributeValue(Attributes.ATTACK_SPEED), 4.48));
        commands(1, "emotion @s angry");
        serverCheck(5, "ANGRY: ATK x1.3 -> +1.69, DEF x0.5 = 5.5", player ->
                near(player.getAttributeValue(Attributes.ATTACK_DAMAGE), 2.69) && near(defense(player), 5.5));
        commands(1, "emotion @s happy");
        serverCheck(5, "HAPPY: SPD x1.25 -> attack speed 4.75, LUCK x2, HIT -10", player -> {
            OmoriStats stats = OmoriStats.current(player);
            return near(player.getAttributeValue(Attributes.ATTACK_SPEED), 4.75) && near(stats.luck(), 10) && near(stats.hit(), 90);
        });
        // MISERABLE: all HP damage goes to JUICE while there is some.
        commands(1, "emotion @s miserable", "juice @s set 41", "effect give @s minecraft:instant_health 1 20 true");
        recordHealth(10);
        commands(1, "damage @s 10 minecraft:mob_attack");
        serverCheck(10, "MISERABLE: the hit takes JUICE, not HEART", player ->
                player.getHealth() == recordedHealth && JuiceUtil.get(player).current() < 41);
        commands(1, "emotion @s sad", "juice @s set 41");
        recordHealth(5);
        commands(1, "damage @s 10 minecraft:mob_attack");
        serverCheck(10, "SAD: the hit takes both HEART and JUICE", player ->
                player.getHealth() < recordedHealth && JuiceUtil.get(player).current() < 41);
        step(1, () -> check("emotional advantage table", near(EmotionCombat.damageMultiplier(Emotion.HAPPY, Emotion.ANGRY), 1.5)
                && near(EmotionCombat.damageMultiplier(Emotion.HAPPY, Emotion.ENRAGED), 2)
                && near(EmotionCombat.damageMultiplier(Emotion.SAD, Emotion.MANIC), 2.5)
                && near(EmotionCombat.damageMultiplier(Emotion.ANGRY, Emotion.HAPPY), 0.8)
                && near(EmotionCombat.damageMultiplier(Emotion.ANGRY, Emotion.MANIC), 0.5)
                && near(EmotionCombat.damageMultiplier(Emotion.ANGRY, Emotion.FURIOUS), 1)
                && near(EmotionCombat.damageMultiplier(Emotion.NEUTRAL, Emotion.AFRAID), 1.5)
                && near(EmotionCombat.damageMultiplier(Emotion.NEUTRAL, Emotion.HAPPY), 1)));
        commands(1, "emotion @s happy", "juice @s set 13");

        commands(1, "say Ñandú ¿qué tal? áéíóú 0123456789 The quick brown fox");
        for (int scale : new int[]{2, 3, 4}) {
            step(1, () -> setGuiScale(scale));
            step(15, () -> screenshot("omoritest_gui" + scale + "_font.png"));
        }
        step(1, () -> OmoriClientConfig.USE_OMORI_FONT.set(false));
        step(5, () -> setGuiScale(3));
        step(15, () -> screenshot("omoritest_gui3_vanillafont.png"));
        step(1, () -> OmoriClientConfig.USE_OMORI_FONT.set(true));

        // Natural regeneration needs 80 ticks at food >= 18: health must not move in 200 ticks.
        recordHealth(1);
        serverCheck(200, "no natural regeneration", player -> player.getHealth() == recordedHealth);

        // Combat: a husk (doesn't burn at noon) and an invulnerable one, 2.5 blocks ahead.
        // NEUTRAL: HAPPY's -10 HIT would make the hit below a coin toss.
        commands(1, "emotion @s neutral", "tp @s ~ ~ ~ 0 0", "summon minecraft:husk ~-0.7 ~ ~2.5 {NoAI:1b}",
                "summon minecraft:husk ~0.9 ~ ~2.5 {NoAI:1b,Invulnerable:1b}");
        step(1, () -> setGuiScale(3));
        step(40, () -> attackHusk(false)); // after InvulnerableSync told us which one is invulnerable
        step(3, () -> attackHusk(true));
        commands(1, "damage @s 4", "juice @s add -5");
        step(8, () -> screenshot("omoritest_combat_hits.png"));
        serverCheck(1, "husk hurt, invulnerable husk not", player -> {
            List<Husk> husks = player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(6));
            return husks.size() == 2 && husks.stream().anyMatch(h -> !h.isInvulnerable() && h.getHealth() < h.getMaxHealth())
                    && husks.stream().anyMatch(h -> h.isInvulnerable() && h.getHealth() == h.getMaxHealth());
        });
        // Instant damage heals undead: green props over the husk; instant health and juice gain over the portrait.
        commands(1, "effect give @e[type=husk,distance=..6] minecraft:instant_damage 1 0",
                "effect give @s minecraft:instant_health 1 0 true", "juice @s add 3");
        step(8, () -> screenshot("omoritest_combat_heals.png"));

        // Full bars, to compare with OMORI's own portrait.
        commands(30, "kill @e[type=husk]", "effect give @s minecraft:instant_health 1 10 true", "juice @s set 41",
                "emotion @s neutral");
        step(30, () -> screenshot("omoritest_gui3_full.png"));
        step(1, () -> setGuiScale(startingGuiScale));
        step(5, () -> {
            LOGGER.info("[OMORITEST] DONE, {} failure(s)", failures);
            mc.stop();
        });

        NeoForge.EVENT_BUS.addListener(this::onClientTick);
    }

    private void step(int waitTicks, Runnable action) {
        steps.add(new Step(waitTicks, action));
    }

    private void commands(int waitTicks, String... commands) {
        for (String command : commands) {
            step(waitTicks, () -> command(command));
        }
    }

    private void serverCheck(int waitTicks, String name, Predicate<ServerPlayer> check) {
        step(waitTicks, () -> withServerPlayer(player -> {
            boolean ok = check.test(player);
            if (!ok) {
                failures++;
            }
            LOGGER.info("[OMORITEST] {} {} (health={}/{}, food={}, emotion={}, juice={}, level={}, armor={})",
                    ok ? "PASS" : "FAIL", name, player.getHealth(), player.getMaxHealth(),
                    player.getFoodData().getFoodLevel(), EmotionUtil.get(player), JuiceUtil.get(player),
                    OmoriExp.getLevel(player), player.getAttributeValue(Attributes.ARMOR));
        }));
    }

    private void recordHealth(int waitTicks) {
        serverCheck(waitTicks, "record health", player -> {
            recordedHealth = player.getHealth();
            return true;
        });
    }

    /** A check that needs no world state. */
    private void check(String name, boolean ok) {
        if (!ok) {
            failures++;
        }
        LOGGER.info("[OMORITEST] {} {}", ok ? "PASS" : "FAIL", name);
    }

    private void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || stepIndex >= steps.size()) {
            return;
        }
        if (--countdown > 0) {
            return;
        }
        stepIndex++;
        if (stepIndex < steps.size()) {
            Step step = steps.get(stepIndex);
            step.action().run();
            countdown = stepIndex + 1 < steps.size() ? steps.get(stepIndex + 1).waitTicks() : 0;
        }
    }

    /** Hits the (in)vulnerable husk like a real left click. */
    private static void attackHusk(boolean invulnerable) {
        Minecraft mc = Minecraft.getInstance();
        mc.level.getEntitiesOfClass(Husk.class, mc.player.getBoundingBox().inflate(6)).stream()
                .filter(husk -> InvulnerablePayload.CLIENT_INVULNERABLE.contains(husk.getId()) == invulnerable)
                .findFirst()
                .ifPresentOrElse(husk -> {
                    LOGGER.info("[OMORITEST] attacking {} husk", invulnerable ? "invulnerable" : "normal");
                    mc.gameMode.attack(mc.player, husk);
                    mc.player.swing(InteractionHand.MAIN_HAND);
                }, () -> LOGGER.info("[OMORITEST] no {} husk to attack", invulnerable ? "invulnerable" : "normal"));
    }

    private static double defense(ServerPlayer player) {
        AttributeModifier modifier = player.getAttribute(Attributes.ARMOR).getModifier(DEFENSE);
        return modifier == null ? -1 : modifier.amount();
    }

    private static boolean near(double value, double expected) {
        return Math.abs(value - expected) < 1e-6;
    }

    private static void command(String command) {
        LOGGER.info("[OMORITEST] /{}", command);
        Minecraft.getInstance().player.connection.sendCommand(command);
    }

    private static void withServerPlayer(Consumer<ServerPlayer> consumer) {
        Minecraft mc = Minecraft.getInstance();
        MinecraftServer server = mc.getSingleplayerServer();
        server.executeBlocking(() -> consumer.accept(server.getPlayerList().getPlayer(mc.player.getUUID())));
    }

    private static void setGuiScale(int scale) {
        Minecraft mc = Minecraft.getInstance();
        mc.options.guiScale().set(scale);
        mc.resizeDisplay();
    }

    private static void screenshot(String name) {
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(),
                message -> LOGGER.info("[OMORITEST] screenshot {}: {}", name, message.getString()));
    }
}
