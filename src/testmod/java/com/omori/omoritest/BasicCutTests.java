package com.omori.omoritest;

import com.omori.omorimod.client.SlashEffects;
import com.omori.omorimod.item.ModItems;
import com.omori.omorimod.network.SlashPayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.stats.BasicCut;
import com.omori.omorimod.testplayer.TestPlayer;
import com.omori.omorimod.testplayer.TestPlayers;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;

import static com.omori.omoritest.OmoriTestMod.*;

/**
 * The test mod's section "basic_cuts" (OmoriTestMod): each of OMORI's basic hits seen its own way and heard its own (stats/BasicCut;
 * the user's, 2027-01-01): its angle, where it is and how big within what they are to be, never two alike in a row; its sounds
 * from 20 % deeper to 20 % sharper, the same for all of one hit; the GARDEN SHEARS' and the skills' as ever.
 */
final class BasicCutTests {

    private static final String ARENA = "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0";
    private static final int HITS = 24;

    /** A sound of a hit, as the server plays it: which, its pitch, in which tick. */
    private record Heard(String sound, float pitch, int at) {
    }

    private static final List<Heard> HEARD = new CopyOnWriteArrayList<>();
    private static boolean listening;

    private BasicCutTests() {
    }

    private static void listen() {
        if (listening) {
            return;
        }
        listening = true;
        NeoForge.EVENT_BUS.addListener((PlayLevelSoundEvent.AtPosition event) -> {
            if (event.getLevel().isClientSide() || event.getSound() == null || event.getLevel().getServer() == null) {
                return;
            }
            SoundEvent sound = event.getSound().value();
            for (DeferredHolder<SoundEvent, SoundEvent> one : List.of(ModSounds.KNIFE_HIT, ModSounds.CRITICAL_HIT, ModSounds.MISS)) {
                if (one.get() == sound) {
                    HEARD.add(new Heard(one.getId().getPath(), event.getNewPitch(), event.getLevel().getServer().getTickCount()));
                }
            }
        });
    }

    private static boolean within(float value, float most) {
        return Math.abs(value) <= most + 1e-3;
    }

    /** A basic hit of that player's on that one, with its attack whole. */
    private static void hits(ServerPlayer player, TestPlayer other) {
        other.invulnerableTime = 0;
        other.setHealth(other.getMaxHealth());
        KnifeTests.fullSwing(player);
        player.attack(other);
    }

    static void sectionsBasicCuts(Minecraft mc) {
        int[] id = {0};
        List<float[]> cuts = new ArrayList<>();
        section("basic_cuts");
        step(1, () -> {
            BasicCutTests.listen();
            int all = 16384, left = 0;
            float[] least = {9, 9, 9, 9}, most = {-9, -9, -9, -9};
            double[] sum = new double[4];
            for (int which = 1; which <= all; which++) {
                BasicCut cut = BasicCut.of(which);
                left += cut.flipped() ? 1 : 0;
                float[] of = {cut.flatter() / BasicCut.FLATTER, cut.aside() / BasicCut.ASIDE, cut.up() / BasicCut.UP, (cut.size() - 1) / BasicCut.SIZE};
                for (int i = 0; i < 4; i++) {
                    least[i] = Math.min(least[i], of[i]);
                    most[i] = Math.max(most[i], of[i]);
                    sum[i] += of[i] / all;
                }
            }
            LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] CUTS;%d;to the left %d;from %.3f %.3f %.3f %.3f to %.3f %.3f %.3f %.3f;on average %.3f %.3f %.3f %.3f", all, left,
                    least[0], least[1], least[2], least[3], most[0], most[1], most[2], most[3], sum[0], sum[1], sum[2], sum[3]));
            boolean even = Math.abs(left / (double) all - 0.5) < 0.02;
            for (int i = 0; i < 4; i++) {
                even &= least[i] >= -1.0001 && least[i] < -0.99 && most[i] <= 1.0001 && most[i] > 0.99 && Math.abs(sum[i]) < 0.03;
            }
            check("each basic cut's angle, place and size anywhere within theirs, half of them to either side", even);
        });
        commands(1, "class @s omori", "gamemode survival", "difficulty normal", "time set noon", "weather clear", "gamerule doDaylightCycle false", "gamerule doMobSpawning false",
                "effect clear @s", "emotion @s neutral", "charm @s equip none", "omoriexp @s level 50", "omoriknife set shiny_knife", "testplayer remove", ARENA,
                "kill @e[type=!player,distance=..64]", "execute in minecraft:overworld run fill 975 -61 990 1035 -61 1075 grass_block",
                "execute in minecraft:overworld run fill 975 -60 990 1035 -57 1030 air");
        step(20, () -> {
            if (mc.screen != null) {
                mc.setScreen(null);
            }
            cameraAt(null, null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
            mc.gui.getChat().clearMessages(false);
            noChat = true;
            for (int i = 0; i < 9; i++) {
                if (com.omori.omorimod.item.KnifeRules.isKnife(mc.player.getInventory().getItem(i))) {
                    mc.player.getInventory().selected = i;
                }
            }
        });
        serverCheck(5, "swing after swing, none like the one before it", player -> {
            BasicCut last = null;
            int alike = 0;
            for (int i = 0; i < 2000; i++) {
                BasicCut cut = BasicCut.of(BasicCut.swings(player));
                alike += last != null && last.flipped() == cut.flipped() && Math.abs(last.flatter() - cut.flatter()) < 14 ? 1 : 0;
                last = cut;
            }
            return alike == 0;
        });
        serverCheck(1, "(a player to hit, with health enough, that stays where it is)", player -> {
            TestPlayer other = TestPlayers.put(player.serverLevel(), new Vec3(1000.5, -60, 1003.2), 180, 1000, true);
            other.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
            id[0] = other.getId();
            return com.omori.omorimod.item.KnifeRules.isKnife(player.getMainHandItem());
        });
        step(10, () -> {
            HEARD.clear();
            cuts.clear();
        });
        for (int i = 0; i < HITS; i++) {
            int n = i;
            serverCheck(9, "(a basic hit)", player -> {
                hits(player, (TestPlayer) player.serverLevel().getEntity(id[0]));
                return true;
            });
            step(3, () -> {
                float[] cut = SlashEffects.basicOn(id[0]);
                if (cut != null) {
                    cuts.add(cut);
                }
                screenshot("omoritest_basic_cut_" + String.format("%02d", n) + ".png");
            });
        }
        step(1, () -> {
            boolean within = true, flipped = false, not = false;
            double nearest = 999;
            for (int i = 0; i < cuts.size(); i++) {
                float[] cut = cuts.get(i);
                LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] CUT;%d;%.1f degrees flatter%s;aside %.3f;up %.3f;size %.3f", i, cut[0], cut[1] > 0 ? ", to the left" : "", cut[2], cut[3], cut[4]));
                within &= within(cut[0], BasicCut.FLATTER) && within(cut[2], BasicCut.ASIDE) && within(cut[3], BasicCut.UP) && within(cut[4] - 1, BasicCut.SIZE);
                flipped |= cut[1] > 0;
                not |= cut[1] == 0;
                for (int j = 0; j < i; j++) {
                    nearest = Math.min(nearest, Math.abs(cut[0] - cuts.get(j)[0]) + 100 * Math.abs(cut[2] - cuts.get(j)[2]) + 100 * Math.abs(cut[4] - cuts.get(j)[4]) + 100 * Math.abs(cut[1] - cuts.get(j)[1]));
                }
            }
            check(HITS + " basic hits: each seen its own way, none the same as another", cuts.size() >= HITS - 1 && within && flipped && not && nearest > 0.01);
        });
        step(1, () -> {
            float least = 9, most = 0;
            boolean within = true, same = true;
            int hits = 0;
            for (Heard heard : HEARD) {
                least = Math.min(least, heard.pitch);
                most = Math.max(most, heard.pitch);
                within &= heard.pitch >= 0.7999F && heard.pitch <= 1.2001F;
                hits += heard.sound.equals("battle.critical_hit") ? 0 : 1;
                for (Heard other : HEARD) {
                    same &= other.at != heard.at || other.pitch == heard.pitch;
                }
            }
            LOGGER.info("[OMORITEST] CUTS;heard {}", HEARD);
            check("...heard from 20 % deeper to 20 % sharper, each its own, a critical hit's sound as its hit's", hits == HITS && within && same && least < 0.9 && most > 1.1);
            HEARD.clear();
        });
        // At one that can't be hurt: a MISS each, heard each its own too.
        for (int i = 0; i < 6; i++) {
            serverCheck(3, "(at one that can't be hurt)", player -> {
                TestPlayer other = (TestPlayer) player.serverLevel().getEntity(id[0]);
                other.setInvulnerable(true);
                hits(player, other);
                other.setInvulnerable(false);
                return true;
            });
        }
        step(3, () -> {
            LOGGER.info("[OMORITEST] CUTS;missed {}", HEARD);
            check("a MISS: heard from 20 % deeper to 20 % sharper too", HEARD.size() == 6 && HEARD.stream().allMatch(heard -> heard.sound.equals("battle.miss") && heard.pitch >= 0.7999F && heard.pitch <= 1.2001F)
                    && HEARD.stream().map(Heard::pitch).distinct().count() == 6);
            HEARD.clear();
        });
        // As whom it lands on sees it; and what is no basic hit as ever.
        int[] shown = {0};
        for (int which : new int[]{3, 11, 20, 42}) {
            step(14, () -> SlashPayload.clientHandler.accept(new SlashPayload(mc.player.getId(), 0, which)));
            step(3, () -> screenshot("omoritest_basic_cut_own_" + ++shown[0] + ".png"));
        }
        step(14, () -> SlashPayload.clientHandler.accept(new SlashPayload(id[0], 0)));
        step(2, () -> {
            check("a follow-up's slash: as ever", SlashEffects.tintsOn(id[0]).size() == 1 && SlashEffects.basicOn(id[0]) == null);
            screenshot("omoritest_basic_cut_as_ever.png");
        });
        commands(1, "class @s none");
        serverCheck(10, "(the GARDEN SHEARS in the hand of a player of no class)", player -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.GARDEN_SHEARS.get()));
            return true;
        });
        serverCheck(5, "(they cut)", player -> {
            HEARD.clear();
            hits(player, (TestPlayer) player.serverLevel().getEntity(id[0]));
            return true;
        });
        step(3, () -> check("the GARDEN SHEARS: their own cut, and heard as ever", SlashEffects.shearsOn(id[0]) == 1 && SlashEffects.basicOn(id[0]) == null
                && HEARD.size() == 1 && HEARD.get(0).pitch == 1));
        serverCheck(1, "(as it was)", player -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            return true;
        });
        commands(1, "testplayer remove", "class @s omori", "omoriexp @s level 50", "gamemode creative");
        step(5, () -> noChat = false);
    }
}
