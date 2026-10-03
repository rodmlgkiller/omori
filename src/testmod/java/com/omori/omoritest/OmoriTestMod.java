package com.omori.omoritest;

import com.mojang.logging.LogUtils;
import com.omori.omorimod.OmoriClientConfig;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.juice.JuiceUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Dev-only scenario for the testClient run: once in the world it sets up an omori player, checks the server-side
 * rules, takes screenshots of the HUD at several GUI scales (run-test/screenshots) and quits.
 * Results are logged with the [OMORITEST] prefix.
 */
@Mod(value = "omoritest", dist = Dist.CLIENT)
public final class OmoriTestMod {

    private static final Logger LOGGER = LogUtils.getLogger();

    private record Step(int waitTicks, Runnable action) {
    }

    private final List<Step> steps = new ArrayList<>();
    private int stepIndex = -1;
    private int countdown = 100; // let the world load first
    private int failures = 0;

    public OmoriTestMod() {
        Minecraft mc = Minecraft.getInstance();
        int startingGuiScale = mc.options.guiScale().get();

        // Omori players never regenerate, so the saved world may have left Dev nearly dead: heal first.
        commands(1, "gamemode survival", "time set noon", "weather clear", "effect clear @s",
                "effect give @s minecraft:instant_health 1 10 true");
        commands(5, "effect clear @s",
                "class @s none", "class @s omori", "emotion @s happy", "juice @s set 13",
                "xp set @s 7 levels", "xp set @s 10 points");
        serverCheck(5, "starts at full health", player -> player.getHealth() == player.getMaxHealth());
        step(20, () -> command("emotion @s afraid"));
        serverCheck(20, "omori ignores AFRAID", player -> EmotionUtil.get(player) == Emotion.HAPPY);
        serverCheck(1, "juice is 13/20", player -> JuiceUtil.get(player).current() == 13 && JuiceUtil.get(player).max() == 20);
        step(1, () -> command("damage @s 6"));
        serverCheck(20, "hunger pinned at 17 / saturation 0", player ->
                player.getFoodData().getFoodLevel() == 17 && player.getFoodData().getSaturationLevel() == 0);
        // OMORI EXP: vanilla points count 1:1, the chart gives the level, level 50 is the cap.
        commands(1, "omoriexp @s set 0", "xp add @s 60 points");
        serverCheck(5, "60 vanilla XP -> 60 EXP, level 2", player -> OmoriExp.getTotal(player) == 60 && OmoriExp.getLevel(player) == 2);
        commands(1, "omoriexp @s set 999999");
        serverCheck(5, "EXP capped at level 50 (469543)", player -> OmoriExp.getTotal(player) == 469543 && OmoriExp.getLevel(player) == 50);
        commands(1, "omoriexp @s level 7", "omoriexp @s add 425");
        serverCheck(5, "level 7 + 425 EXP = 2214 (bar half full)", player -> OmoriExp.getTotal(player) == 2214 && OmoriExp.getLevel(player) == 7);
        commands(1, "say Ñandú ¿qué tal? áéíóú 0123456789 The quick brown fox");
        for (int scale : new int[]{2, 3, 4}) {
            step(1, () -> setGuiScale(scale));
            step(15, () -> screenshot("omoritest_gui" + scale + "_font.png"));
        }
        step(1, () -> OmoriClientConfig.USE_OMORI_FONT.set(false));
        step(5, () -> setGuiScale(3));
        step(15, () -> screenshot("omoritest_gui3_vanillafont.png"));
        step(1, () -> OmoriClientConfig.USE_OMORI_FONT.set(true));
        // Natural regeneration needs 80 ticks at food >= 18: after 200 ticks health must still be 14.
        serverCheck(200, "no natural regeneration", player -> player.getHealth() == 14);
        // Full bars, to compare with OMORI's own portrait.
        commands(1, "effect give @s minecraft:instant_health 1 10 true", "juice @s set 20", "emotion @s neutral");
        step(1, () -> setGuiScale(3));
        step(15, () -> screenshot("omoritest_gui3_full.png"));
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

    private void serverCheck(int waitTicks, String name, java.util.function.Predicate<ServerPlayer> check) {
        step(waitTicks, () -> withServerPlayer(player -> {
            boolean ok = check.test(player);
            if (!ok) {
                failures++;
            }
            LOGGER.info("[OMORITEST] {} {} (health={}, food={}, saturation={}, emotion={}, juice={})",
                    ok ? "PASS" : "FAIL", name, player.getHealth(), player.getFoodData().getFoodLevel(),
                    player.getFoodData().getSaturationLevel(), EmotionUtil.get(player), JuiceUtil.get(player));
        }));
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
