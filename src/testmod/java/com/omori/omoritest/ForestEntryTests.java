package com.omori.omoritest;

import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.MariEntity;
import com.omori.omorimod.headspace.MariStory;
import com.omori.omorimod.neighbors.NeighborsRoom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static com.omori.omoritest.OmoriTestMod.*;

/**
 * The test mod's section of the way from NEIGHBOR'S ROOM into the Vast Forest (the user, 2026-12-26): the door at the
 * top of the stairs walked into, without its sound; "Mari?" coming quietly; the forest laid a bit at a time; an
 * OMORI's black loading screen.
 */
final class ForestEntryTests {

    private static final List<String> HEARD = new CopyOnWriteArrayList<>();

    private ForestEntryTests() {
    }

    private static boolean heard(String part) {
        return HEARD.stream().anyMatch(name -> name.contains(part));
    }

    static void sectionsForestEntry(Minecraft mc) {
        section("forest_entry");
        commands(1, "gamerule sendCommandFeedback false", "class @s omori", "gamemode creative", "vastforest unlock all",
                "execute in omori:neighbors_room run tp @s 10.0 8 -7.3 180 0");
        step(40, () -> screenshot("omoritest_entry_1_door.png"));
        serverCheck(1, "\"Mari?\" with them", player -> MariStory.summonFor(player) != null);
        step(20, () -> {
            check("standing before the door, still in NEIGHBOR'S ROOM", mc.level.dimension() == NeighborsRoom.LEVEL);
            HEARD.clear();
            NeoForge.EVENT_BUS.addListener(PlaySoundEvent.class, event -> HEARD.add(event.getOriginalSound().getLocation().toString()));
            mc.options.keyUp.setDown(true);
        });
        step(30, () -> mc.options.keyUp.setDown(false));
        until(40, "walking into the door takes one into the Vast Forest", () -> mc.level != null && mc.level.dimension() == Headspace.LEVEL);
        serverCheck(1, "...laid a bit at a time (maps still being laid: logged)", player -> {
            OmoriTestMod.LOGGER.info("[OMORITEST] maps still being laid: {}", Headspace.laying());
            return true;
        });
        serverCheck(20, "\"Mari?\" dropped out of the world", player -> {
            MariEntity mari = MariStory.find(player.server);
            if (mari == null) {
                return false;
            }
            mari.moveTo(mari.getX(), -200, mari.getZ());
            return true;
        });
        serverCheck(30, "...back with them", player -> {
            MariEntity mari = MariStory.find(player.server);
            return mari != null && mari.level() == player.level() && mari.distanceTo(player) < 8;
        });
        step(1, () -> {
            check("no door sound", !heard("neighbors.door_unlock"));
            check("\"Mari?\" made no noise coming (" + HEARD.stream().filter(n -> n.contains("mari")).toList() + ")",
                    !heard("mari.glitch") && !heard("mari.static") && !heard("mari.something"));
        });
        step(160, () -> {
            screenshot("omoritest_entry_2_forest.png");
            HEARD.clear();
        });
        serverCheck(1, "later, dropped out again", player -> {
            MariEntity mari = MariStory.find(player.server);
            if (mari == null) {
                return false;
            }
            mari.moveTo(mari.getX(), -200, mari.getZ());
            return true;
        });
        step(40, () -> check("...her glitch heard as ever", heard("mari.glitch")));
        serverCheck(1, "the forest all laid", player -> Headspace.laying() == 0);
        step(1, () -> mc.setScreen(new ReceivingLevelScreen(() -> false, ReceivingLevelScreen.Reason.OTHER)));
        step(10, () -> screenshot("omoritest_entry_3_loading.png"));
        step(5, () -> mc.setScreen(null));
    }
}
