package com.omori.omoritest;

import net.minecraft.world.level.Level;
import net.minecraft.world.inventory.ChestMenu;
import com.omori.omorimod.client.WhiteSpaceObjectRenderer;
import com.omori.omorimod.whitespace.Scene;
import com.omori.omorimod.neighbors.DrawerBlockEntity;
import com.omori.omorimod.neighbors.NeighborsBlocks;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.client.HeadspaceClient;
import com.omori.omorimod.neighbors.NeighborsRoom;
import com.mojang.logging.LogUtils;
import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriClientConfig;
import com.omori.omorimod.network.AvatarPayload;
import com.omori.omorimod.classes.OmoriAvatar;
import com.omori.omorimod.charm.CharmUtil;
import com.omori.omorimod.battle.OmoriBattle;
import com.omori.omorimod.clams.ClamsUtil;
import com.omori.omorimod.client.CameraShake;
import com.omori.omorimod.toy.Toy;
import com.omori.omorimod.client.FearEffects;
import com.omori.omorimod.client.HangmanScreen;
import com.omori.omorimod.client.KeyPickupScreen;
import com.omori.omorimod.client.OmoriMessageBox;
import com.omori.omorimod.client.WhiteSpaceClient;
import com.omori.omorimod.client.WhiteSpaceIntroScreen;
import com.omori.omorimod.client.WhiteSpaceCameraPan;
import com.omori.omorimod.client.KnifeFallScene;
import com.omori.omorimod.client.SceneScreen;
import com.omori.omorimod.hangman.Hangman;
import com.omori.omorimod.whitespace.WhiteSpace;
import com.omori.omorimod.whitespace.WhiteSpaceBlocks;
import com.omori.omorimod.whitespace.WhiteSpaceObject;
import com.omori.omorimod.whitespace.WhiteSpaceObjectBlock;
import com.omori.omorimod.whitespace.WhiteSpaceObjectBlockEntity;
import com.omori.omorimod.whitespace.WhiteSpaceProgress;
import com.omori.omorimod.whitespace.WhiteSpaceStory;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import com.omori.omorimod.hangman.KeyEntity;
import com.omori.omorimod.client.OmoriMenuScreen;
import com.omori.omorimod.client.ObservedMarkers;
import com.omori.omorimod.client.SkillTargeting;
import com.omori.omorimod.client.SkillWheelScreen;
import com.omori.omorimod.network.EquipSkillPayload;
import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.effect.StatDowns;
import com.omori.omorimod.item.ModItems;
import com.omori.omorimod.pocket.PocketData;
import com.omori.omorimod.popup.Popup;
import com.omori.omorimod.popup.Popups;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.pocket.PocketUtil;
import com.omori.omorimod.skill.Skill;
import com.omori.omorimod.skill.SkillUtil;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.InvulnerablePayload;
import com.omori.omorimod.stats.EmotionCombat;
import com.omori.omorimod.stats.OmoriArmor;
import com.omori.omorimod.stats.OmoriStats;
import com.omori.omorimod.item.KnifeRules;
import com.omori.omorimod.item.ModItems;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.Screenshot;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;
import org.lwjgl.glfw.GLFW;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

import static com.omori.omoritest.OmoriTestMod.*;
import static com.omori.omoritest.ForestMariDefeatTests.*;
import static com.omori.omoritest.BlackSpaceFoesTests.*;
import static com.omori.omoritest.CoastPyreflyChaseTests.*;
import static com.omori.omoritest.KnifeTests.*;
import static com.omori.omoritest.FollowUpTests.*;
import static com.omori.omoritest.DpsTests.*;
import static com.omori.omoritest.HappyTests.*;
import static com.omori.omoritest.AngryTests.*;
import static com.omori.omoritest.SadTests.*;
import static com.omori.omoritest.TentacleTests.*;
import static com.omori.omoritest.DeepWellTests.*;
import static com.omori.omoritest.AbyssTests.*;
import static com.omori.omoritest.PlaygroundTests.*;
import static com.omori.omoritest.DaddyTests.*;
import static com.omori.omoritest.WillowTests.*;
import static com.omori.omoritest.LostForestTests.*;
import static com.omori.omoritest.PyreflyMariTests.*;
import static com.omori.omoritest.MariGuideTests.*;
import static com.omori.omoritest.TvGirlTests.*;

/**
 * The test mod's sections (OmoriTestMod: its steps and its checks are there, and what its sections share): the mod's
 * first things: its stats and its fights, its knife, its death, its menu, its skills one by one, its CHARMS, its TOYS
 * and snacks, the HANGMAN's keys, WHITE SPACE, the Vast Forest's first places and requests, its KITE (what the test
 * mod's own constructor held).
 */
final class CoreTests {

    private CoreTests() {
    }

    /** The sections the test mod's own constructor held, in their order. */
    /** How many things of style 14 a map has, when no two of them stand at one left and top; else -1. */
    static long decorApart(int id) {
        var decor = Headspace.map(id).things.stream().filter(com.omori.omorimod.headspace.HsMap.Thing::decor).toList();
        long apart = decor.stream().map(t -> t.left() + "," + t.top()).distinct().count();
        LOGGER.info("[OMORITEST] map {}: {} things of style 14 at {} places", id, decor.size(), apart);
        return apart == decor.size() ? decor.size() : -1;
    }

    static void sectionsOne(Minecraft mc, int startingGuiScale) {
        // (STRANGER met already: whatever section goes into BASIL's house as OMORI finds it as ever. His own section: StrangerTests.)
        serverCheck(1, "STRANGER met already", player -> {
            com.omori.omorimod.headspace.Stranger.setForTests(player, com.omori.omorimod.headspace.Stranger.AFTER);
            return true;
        });
        section("stats");
        // (Its knife the SHINY KNIFE, as these numbers have it: the world's own OMORI may carry another by now, ABBI's RED KNIFE.)
        commands(1, "omoriknife set shiny_knife");
        // Damage to omori varies by +-20% (armor 6 lowers it a bit more). (Not the void's kind, as it was: that one takes an
        // OMORI back to WHITE SPACE, battle/PlotArmor, and nothing touches it meanwhile: this check and the armor's, below,
        // failed by it.)
        step(1, () -> command("damage @s 6 minecraft:magic"));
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
        serverCheck(5, "level 50: HEART 360, JUICE 250, DEF 77, knife attack speed 1.2 x(1 + 100/200) = 1.8, move x1.1", player ->
                OmoriExp.getTotal(player) == 469543 && player.getMaxHealth() == 360 && JuiceUtil.get(player).max() == 250
                        && defense(player) == 77 && near(player.getAttributeValue(Attributes.ATTACK_SPEED), 1.8)
                        && near(player.getAttributeValue(Attributes.MOVEMENT_SPEED), 0.11));
        serverCheck(1, "level 50 iframes: 80% of the 11.1 tick cooldown -> blocks 8 ticks (10 + 8)",
                player -> com.omori.omorimod.stats.OmoriCombat.postAttackInvulnerability(player) == 18);
        step(1, () -> check("the client moves at level 50's speed too", near(mc.player.getAttributeValue(Attributes.MOVEMENT_SPEED), 0.11)));
        commands(1, "emotion @s ecstatic");
        serverCheck(5, "ECSTATIC at level 50: SPD 150 -> move x1.15, +20% (tier 2)", player -> near(player.getAttributeValue(Attributes.MOVEMENT_SPEED), 0.138));
        step(5, () -> check("the client gets ECSTATIC's movement speed", near(mc.player.getAttributeValue(Attributes.MOVEMENT_SPEED), 0.138)));
        commands(1, "emotion @s neutral");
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
        serverCheck(5, "level 7: HEART 66, JUICE 41, DEF 11, knife 5 + ATK 1.3, attack speed 1.2 x1.075", player ->
                OmoriExp.getLevel(player) == 7 && player.getMaxHealth() == 66 && JuiceUtil.get(player).max() == 41
                        && defense(player) == 11 && near(player.getAttributeValue(Attributes.ATTACK_DAMAGE), 6.3)
                        && near(player.getAttributeValue(Attributes.ATTACK_SPEED), 1.29));
        serverCheck(1, "level 7 iframes: 80% of the 15.5 tick cooldown > vanilla's 10 -> vanilla 20",
                player -> com.omori.omorimod.stats.OmoriCombat.postAttackInvulnerability(player) == 20);

        // Emotions change the stats (level 7: ATK 13, DEF 11, SPD 15). SAD and ANGRY leave DEFENSE alone (the damage they
        // take changes instead: emotions.multiplyDamageTaken); how fast an attack comes back is multiplied once, its SPEED
        // as it is feeling nothing; ANGRY multiplies the whole hit, its knife's part too (the user's numbers: the "dps" section).
        commands(1, "emotion @s sad");
        serverCheck(5, "SAD: DEF as it was (11), its SPD x0.8 as a stat; its attack comes back x0.9: 1.2 x1.075 x0.9", player ->
                near(defense(player), 11) && near(OmoriStats.current(player).speed(), 12) && near(player.getAttributeValue(Attributes.ATTACK_SPEED), 1.161));
        commands(1, "emotion @s angry");
        serverCheck(5, "ANGRY: its whole hit x1.25 (its knife's 5 and its ATK's 1.3): 7.875; its ATK shown as 13 x1.25; DEF as it was", player ->
                near(player.getAttributeValue(Attributes.ATTACK_DAMAGE), 7.875) && near(OmoriStats.current(player).attack(), 16.25) && near(defense(player), 11));
        commands(1, "emotion @s happy");
        serverCheck(5, "HAPPY: its SPD x1.25 as a stat; its attack comes back x1.15: 1.2 x1.075 x1.15; LUCK x2, HIT -10", player -> {
            OmoriStats stats = OmoriStats.current(player);
            return near(stats.speed(), 18.75) && near(player.getAttributeValue(Attributes.ATTACK_SPEED), 1.4835) && near(stats.luck(), 10)
                    && near(stats.hit(), 90);
        });
        step(5, () -> check("the client gets HAPPY's attack speed too (attack cooldown)",
                near(mc.player.getAttributeValue(Attributes.ATTACK_SPEED), 1.4835)));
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

        section("combat");
        // Combat: a husk (doesn't burn at noon) and an invulnerable one, 2.5 blocks ahead.
        // NEUTRAL: HAPPY's -10 HIT would make the hit below a coin toss.
        commands(1, "emotion @s neutral", "tp @s 1000 -60 1000 0 0", "summon minecraft:husk 999.3 -60 1002.5 {NoAI:1b}",
                "summon minecraft:husk 1000.9 -60 1002.5 {NoAI:1b,Invulnerable:1b}",
                // Right next to the struck husk: a sword's sweep would hurt it, the knife must not.
                "summon minecraft:pig 998.5 -60 1002.5 {NoAI:1b}");
        step(1, () -> setGuiScale(3));
        step(40, () -> attackHusk(false)); // after InvulnerableSync told us which one is invulnerable
        step(2, () -> screenshot("omoritest_slash_world.png")); // OMORI's slash over the husk (100 ms in)
        step(3, () -> attackHusk(true));
        // Being struck by an omori player: the slash crosses the struck player's own screen.
        step(10, () -> com.omori.omorimod.network.SlashPayload.clientHandler.accept(new com.omori.omorimod.network.SlashPayload(mc.player.getId(), 0)));
        step(2, () -> screenshot("omoritest_slash_screen.png"));
        commands(1, "damage @s 4 minecraft:generic", "juice @s add -5");
        step(8, () -> screenshot("omoritest_combat_hits.png"));
        serverCheck(1, "husk hurt, invulnerable husk not", player -> {
            List<Husk> husks = player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(6));
            return husks.size() == 2 && husks.stream().anyMatch(h -> !h.isInvulnerable() && h.getHealth() < h.getMaxHealth())
                    && husks.stream().anyMatch(h -> h.isInvulnerable() && h.getHealth() == h.getMaxHealth());
        });
        serverCheck(1, "single target: the pig next to the husk is not swept", player -> {
            List<Pig> pigs = player.serverLevel().getEntitiesOfClass(Pig.class, player.getBoundingBox().inflate(6));
            return pigs.size() == 1 && pigs.get(0).getHealth() == pigs.get(0).getMaxHealth();
        });
        // Instant damage heals undead: green props over the husk; instant health and juice gain over the portrait.
        commands(1, "effect give @e[type=husk,distance=..6] minecraft:instant_damage 1 0",
                "effect give @s minecraft:instant_health 1 0 true", "juice @s add 3");
        step(8, () -> screenshot("omoritest_combat_heals.png"));

        // Full bars, to compare with OMORI's own portrait.
        commands(30, "kill @e[type=husk]", "kill @e[type=pig,distance=..10]", "effect give @s minecraft:instant_health 1 10 true", "juice @s set 41",
                "emotion @s neutral");
        step(30, () -> screenshot("omoritest_gui3_full.png"));

        section("knife");
        // Level 7 (ATK 13) and the SHINY KNIFE, as the stats section leaves it (the world's own OMORI has ABBI's RED KNIFE).
        commands(1, "omoriexp @s level 7", "omoriknife set shiny_knife");
        // SHINY KNIFE: always in hotbar slot 1, the only one, impossible to move.
        serverCheck(1, "knife in hotbar slot 1, only one", player -> knifeOk(player));
        for (ClickType click : new ClickType[]{ClickType.PICKUP, ClickType.QUICK_MOVE, ClickType.THROW, ClickType.PICKUP_ALL}) {
            serverCheck(1, "knife stays after " + click + " on its slot", player -> {
                player.inventoryMenu.clicked(HOTBAR_1_MENU_SLOT, 0, click, player);
                return knifeOk(player) && player.inventoryMenu.getCarried().isEmpty();
            });
        }
        serverCheck(1, "knife stays after number keys / F (SWAP) in the inventory", player -> {
            player.inventoryMenu.clicked(HOTBAR_1_MENU_SLOT, 1, ClickType.SWAP, player); // slot 1 hovered, key 2
            player.inventoryMenu.clicked(HOTBAR_1_MENU_SLOT, 40, ClickType.SWAP, player); // slot 1 hovered, F
            return knifeOk(player);
        });
        // (A knife may go into any slot of the inventory, for carrying others: its own is back in its slot the tick after.)
        serverCheck(1, "(an inventory slot hovered, key 1)", player -> {
            player.inventoryMenu.clicked(9, 0, ClickType.SWAP, player);
            return true;
        });
        serverCheck(3, "...and its own is back in its slot, only one", player -> knifeOk(player));
        serverCheck(1, "Q / ctrl+Q don't drop it", player -> {
            player.getInventory().selected = 0;
            boolean dropped = player.drop(false) || player.drop(true);
            return !dropped && knifeOk(player);
        });
        step(1, () -> check("client Q doesn't remove it", selectSlot(0) && !Minecraft.getInstance().player.drop(false)
                && KnifeRules.isKnife(Minecraft.getInstance().player.getInventory().getItem(0))));
        commands(1, "item replace entity @s armor.chest with minecraft:iron_chestplate");
        serverCheck(3, "armor is taken off", player -> player.getItemBySlot(EquipmentSlot.CHEST).isEmpty()
                && player.getInventory().contains(new ItemStack(Items.IRON_CHESTPLATE)));
        commands(1, "item replace entity @s hotbar.1 with minecraft:diamond_sword", "item replace entity @s hotbar.2 with minecraft:bow",
                "item replace entity @s hotbar.3 with minecraft:apple", "emotion @s neutral");
        step(1, () -> selectSlot(1));
        serverCheck(5, "with a sword selected the attack is the knife's (1 + 4 + ATK 1.3)", player ->
                near(player.getAttributeValue(Attributes.ATTACK_DAMAGE), 6.3) && KnifeRules.isKnife(player.getWeaponItem()));
        step(1, () -> selectSlot(2));
        serverCheck(5, "bows can't be drawn", player -> {
            player.gameMode.useItem(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
            return !player.isUsingItem();
        });

        // Looks: knife in the right hand, the selected apple in the (emptied) left one.
        commands(1, "kill @e[type=item]", "item replace entity @s weapon.offhand with minecraft:air", "tp @s 1000 -60 1000 0 0");
        step(1, () -> selectSlot(3));
        step(40, OmoriTestMod::logHands); // let the equip animation finish
        lookAround("knife_apple");
        step(1, () -> selectSlot(0));
        step(40, () -> screenshot("omoritest_knife_selected.png"));
        lookAround("knife_selected");
        // Eating: the apple goes to the right hand and the knife disappears meanwhile.
        step(1, () -> selectSlot(3));
        step(40, () -> mc.options.keyUse.setDown(true));
        step(12, () -> screenshot("omoritest_knife_eating.png"));
        step(1, () -> mc.options.keyUse.setDown(false));

        section("death");
        // Dying for real (not an omori: an omori is never killed, see section plot_armor): a husk with AI kills the
        // player; the death screen must show up and respawning must work.
        commands(5, "class @s none", "emotion @s neutral", "effect clear @s", "tp @s 1000 -60 1000 0 0",
                "summon minecraft:husk 1000 -60 1001.5 {PersistenceRequired:1b}");
        // One husk hit must be enough (its AI sometimes stops attacking for a while).
        step(1, () -> withServerPlayer(player -> player.setHealth(1)));
        step(300, () -> logDeath("after the husk attacked"));
        step(1, () -> check("killed: the death screen is shown", mc.screen instanceof DeathScreen));
        serverCheck(1, "killed: the server player is dead", ServerPlayer::isDeadOrDying);
        step(1, () -> {
            if (mc.screen instanceof DeathScreen) {
                mc.player.respawn(); // the Respawn button
            }
        });
        serverCheck(30, "respawned with full HEART", player -> !player.isDeadOrDying() && player.getHealth() == player.getMaxHealth());
        commands(1, "kill @e[type=husk,distance=..20]");
        // /kill must work the same way (not on an OMORI: see section defeat_void).
        commands(5, "kill @s");
        step(20, () -> check("/kill: the death screen is shown", mc.screen instanceof DeathScreen));
        step(1, () -> mc.player.respawn());
        commands(30, "class @s omori");
        serverCheck(5, "an omori again: the knife in slot 1, none on the ground", player -> knifeOk(player)
                && player.serverLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(64),
                        item -> KnifeRules.isKnife(item.getItem())).isEmpty());

        section("menu");
        // CHARMS and the OMORI menu (level 10: HEART 81, JUICE 53).
        commands(5, "omoriexp @s level 10", "emotion @s neutral", "charm @s equip none", "charm @s take all",
                "charm @s give flower_crown", "charm @s give tulip_hairstick", "charm @s give contract",
                "charm @s give gladiolus_hairband", "charm @s equip flower_crown", "effect give @s minecraft:instant_health 1 20 true");
        serverCheck(5, "FLOWER CROWN: HEART 81 + 100, JUICE 53 + 25", player -> player.getMaxHealth() == 181
                && JuiceUtil.get(player).max() == 78 && "flower_crown".equals(CharmUtil.get(player).equipped()));
        step(1, () -> mc.gui.getChat().clearMessages(false));
        step(1, OmoriMenuScreen::open);
        step(10, () -> check("the menu opens", mc.screen instanceof OmoriMenuScreen));
        step(1, () -> screenshot("omoritest_menu_tabs.png"));
        step(1, () -> press(GLFW.GLFW_KEY_Z)); // EQUIP: the cursor goes to WEAPON
        step(3, () -> screenshot("omoritest_menu_equip_weapon.png"));
        step(1, () -> press(GLFW.GLFW_KEY_DOWN));
        step(1, () -> press(GLFW.GLFW_KEY_Z)); // CHARM: REPLACE WITH? (TULIP HAIRSTICK, CONTRACT, GLADIOLUS, REMOVE)
        step(1, () -> press(GLFW.GLFW_KEY_RIGHT)); // CONTRACT
        step(3, () -> screenshot("omoritest_menu_equip_list.png"));
        step(1, () -> press(GLFW.GLFW_KEY_Z));
        serverCheck(10, "equipped CONTRACT from the menu: HEART 81 x 0.2 = 16, JUICE 53 x 0.2 = 11", player ->
                "contract".equals(CharmUtil.get(player).equipped()) && player.getMaxHealth() == 16
                        && JuiceUtil.get(player).max() == 11 && CharmUtil.get(player).owned().contains("flower_crown"));
        step(1, () -> press(GLFW.GLFW_KEY_X));
        step(1, () -> press(GLFW.GLFW_KEY_RIGHT));
        step(1, () -> press(GLFW.GLFW_KEY_Z));
        step(3, () -> screenshot("omoritest_menu_pocket.png"));
        step(1, () -> press(GLFW.GLFW_KEY_X));
        step(1, () -> press(GLFW.GLFW_KEY_RIGHT));
        step(3, () -> screenshot("omoritest_menu_skills.png"));
        step(1, () -> press(GLFW.GLFW_KEY_RIGHT));
        step(1, () -> press(GLFW.GLFW_KEY_Z));
        step(3, () -> screenshot("omoritest_menu_options.png"));
        step(1, () -> press(GLFW.GLFW_KEY_X));
        step(1, () -> press(GLFW.GLFW_KEY_X));
        step(3, () -> check("X closes the menu from the tabs", mc.screen == null));
        // MESSAGE BOX SIZE (OPTIONS): the pop-up box at 150%.
        step(1, () -> {
            OmoriClientConfig.MESSAGE_BOX_SIZE.set(150);
            OmoriMessageBox.show(Component.literal("MESSAGE BOX SIZE: 150%"));
        });
        step(40, () -> screenshot("omoritest_message_box_150.png"));
        step(1, () -> OmoriClientConfig.MESSAGE_BOX_SIZE.set(50));
        // TULIP HAIRSTICK: 50% more EXP (x 1.5, as in OMORI).
        commands(1, "charm @s equip tulip_hairstick");
        step(5, () -> recordedExp = OmoriExp.getTotal(mc.player));
        commands(1, "xp add @s 10 points");
        step(5, () -> check("TULIP HAIRSTICK: 10 XP -> 15 OMORI EXP", OmoriExp.getTotal(mc.player) - recordedExp == 15));
        commands(5, "charm @s equip none", "charm @s take all");
        serverCheck(5, "no charm: back to HEART 81", player -> player.getMaxHealth() == 81
                && CharmUtil.get(player).equals(com.omori.omorimod.charm.CharmData.EMPTY));

        section("auras");
        // Emotion auras: husks feeling HAPPY, SAD, ANGRY, AFRAID (tier 1) and MANIC, MISERABLE, FURIOUS (tier 3).
        String[] auraEmotions = {"happy", "sad", "angry", "afraid", "manic", "miserable", "furious"};
        List<String> auraCommands = new ArrayList<>(List.of("kill @e[type=husk,distance=..40]", "tp @s 1000 -60 1000 0 0", "time set noon"));
        for (int i = 0; i < auraEmotions.length; i++) {
            double x = 997.0 + (i % 4) * 2.0 + (i < 4 ? 0 : 1.0), z = i < 4 ? 1005.5 : 1008.5;
            auraCommands.add(String.format(java.util.Locale.ROOT,
                    "summon minecraft:husk %.1f -60 %.1f {NoAI:1b,Rotation:[180f,0f],Tags:[\"aura%d\"]}", x, z, i));
        }
        commands(5, auraCommands.toArray(String[]::new));
        List<String> feel = new ArrayList<>();
        for (int i = 0; i < auraEmotions.length; i++) {
            feel.add("emotion @e[tag=aura" + i + "] " + auraEmotions[i]);
        }
        commands(10, feel.toArray(String[]::new));
        step(20, () -> mc.gui.getChat().clearMessages(false));
        step(1, () -> screenshot("omoritest_auras.png"));
        step(3, () -> screenshot("omoritest_auras_2.png"));
        serverCheck(1, "mobs have JUICE: full, as much as their max health (husk 20)", player -> {
            List<Husk> husks = player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(12));
            return !husks.isEmpty() && husks.stream().allMatch(h -> JuiceUtil.get(h).current() == 20 && JuiceUtil.get(h).max() == 20);
        });
        // From above, the auras must stay upright around the husks, not lie on the ground.
        // Standing on an invisible barrier block, 6 blocks up.
        commands(1, "setblock 998 -55 1002 minecraft:barrier", "tp @s 998.5 -54 1002.5 facing entity @e[tag=aura1,limit=1] feet");
        step(15, () -> screenshot("omoritest_auras_above.png"));
        commands(1, "setblock 998 -55 1002 minecraft:air");
        commands(1, "kill @e[type=husk,distance=..20]", "emotion @s ecstatic", "tp @s 1000 -60 1000 180 10");
        step(10, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(10, () -> screenshot("omoritest_aura_self.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        step(10, () -> screenshot("omoritest_aura_self_first_person.png"));
        commands(1, "emotion @s neutral");

        section("skills");
        // SAD POEM (level 1, 5 JUICE): equipped from the SKILLS menu, chosen on the wheel, cast on a husk and on self.
        commands(5, "tp @s 1000 -60 1000 0 0", "omoriexp @s level 10", "emotion @s neutral", "juice @s set 53",
                "kill @e[type=husk,distance=..40]",
                "summon minecraft:husk 1000.5 -60 1004.5 {NoAI:1b,Rotation:[180f,0f],Tags:[\"poem\"]}");
        step(5, () -> mc.gui.getChat().clearMessages(false));
        step(1, OmoriMenuScreen::open);
        step(2, () -> press(GLFW.GLFW_KEY_RIGHT)); // POCKET
        step(2, () -> press(GLFW.GLFW_KEY_RIGHT)); // SKILLS
        step(2, () -> press(GLFW.GLFW_KEY_Z)); // slot 1
        step(2, () -> press(GLFW.GLFW_KEY_Z)); // REPLACE WITH?: SAD POEM
        step(3, () -> screenshot("omoritest_skills_menu.png"));
        step(1, () -> press(GLFW.GLFW_KEY_Z));
        serverCheck(5, "SAD POEM equipped in slot 1 from the menu", player ->
                SkillUtil.get(player).skill(0) == Skill.SAD_POEM);
        step(1, () -> press(GLFW.GLFW_KEY_X));
        step(1, () -> press(GLFW.GLFW_KEY_X));
        // The wheel, then slot 1: targeting mode, the husk straight ahead is the target.
        step(2, () -> mc.setScreen(new SkillWheelScreen()));
        step(2, () -> mc.screen.mouseMoved(mc.screen.width / 2.0, mc.screen.height / 2.0 - 50));
        step(3, () -> screenshot("omoritest_skill_wheel.png"));
        step(1, () -> press(GLFW.GLFW_KEY_1));
        step(5, () -> check("targeting: the husk ahead is the target", SkillTargeting.active()
                && SkillTargeting.target() instanceof Husk));
        step(3, () -> screenshot("omoritest_skill_targeting.png"));
        // Esc goes back to the wheel instead of pausing.
        step(1, () -> mc.setScreen(new PauseScreen(true)));
        step(2, () -> check("Esc while targeting: back to the wheel", mc.screen instanceof SkillWheelScreen && !SkillTargeting.active()));
        step(1, () -> press(GLFW.GLFW_KEY_1));
        step(3, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        // The effect lands when the 2.7 s book animation ends.
        serverCheck(60, "SAD POEM on the husk: SAD, 5 JUICE spent", player -> {
            List<Husk> husks = player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(8),
                    husk -> husk.getTags().contains("poem"));
            return husks.size() == 1 && EmotionUtil.get(husks.get(0)) == Emotion.SAD && JuiceUtil.get(player).current() == 48;
        });
        // Right away SAD POEM can't be chosen again: its 3 s cooldown runs once the 2.7 s skill is over.
        step(1, () -> mc.setScreen(new SkillWheelScreen()));
        step(1, () -> press(GLFW.GLFW_KEY_1));
        step(2, () -> check("SAD POEM in its cooldown: the wheel refuses it", mc.screen instanceof SkillWheelScreen
                && !SkillTargeting.active()));
        step(1, () -> screenshot("omoritest_skill_cooldown.png"));
        step(1, () -> press(GLFW.GLFW_KEY_ESCAPE));
        step(60, () -> {
        });
        // Again: DEPRESSED.
        step(1, () -> mc.setScreen(new SkillWheelScreen()));
        step(1, () -> press(GLFW.GLFW_KEY_1));
        step(3, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        serverCheck(60, "SAD POEM again: DEPRESSED", player -> player.serverLevel().getEntitiesOfClass(Husk.class,
                player.getBoundingBox().inflate(8), husk -> EmotionUtil.get(husk) == Emotion.DEPRESSED).size() == 1);
        // Not omori, but DEPRESSED: half of a 10 hit goes to JUICE (husk: 20 HEART, 20 JUICE -> 15 / 15).
        commands(1, "damage @e[tag=poem,limit=1] 10 minecraft:generic");
        step(4, () -> screenshot("omoritest_juice_prop_husk.png"));
        serverCheck(5, "a DEPRESSED husk pays half the damage with JUICE", player -> {
            List<Husk> husks = player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(8),
                    husk -> husk.getTags().contains("poem"));
            return husks.size() == 1 && Math.abs(husks.get(0).getHealth() - 15) < 0.01F && JuiceUtil.get(husks.get(0)).current() == 15;
        });
        step(60, () -> {
        }); // SAD POEM's cooldown
        // On self (right click): OMORI becomes SAD; the book plays over the portrait and over OMORI's head.
        step(1, () -> mc.setScreen(new SkillWheelScreen()));
        step(1, () -> press(GLFW.GLFW_KEY_1));
        step(3, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        step(15, () -> screenshot("omoritest_skill_self_portrait.png"));
        step(45, () -> {
        });
        serverCheck(1, "SAD POEM on self: OMORI is SAD, 15 JUICE spent in all", player ->
                EmotionUtil.get(player) == Emotion.SAD && JuiceUtil.get(player).current() == 38);
        step(55, () -> {
        }); // SAD POEM's cooldown
        // Seen from outside: cast again and look from the front (turned away from the husk, which would block the camera).
        commands(1, "tp @s 1000 -60 1000 180 0");
        step(1, () -> mc.setScreen(new SkillWheelScreen()));
        step(1, () -> press(GLFW.GLFW_KEY_1));
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(3, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        step(12, () -> screenshot("omoritest_skill_self_world.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        serverCheck(60, "SAD POEM on SAD self: DEPRESSED", player -> EmotionUtil.get(player) == Emotion.DEPRESSED);
        // STAB (level 3, 13 JUICE): never misses, always a critical hit, on a husk with 100 HEART and 30 armor.
        commands(1, "emotion @s neutral", "tp @s 1000 -60 1000 0 0", "juice @s set 53", "kill @e[type=husk,distance=..40]",
                "summon minecraft:husk 1000.5 -60 1003.5 {NoAI:1b,Rotation:[180f,0f],Tags:[\"stabbed\"],Health:100f,"
                        + "attributes:[{id:\"minecraft:generic.max_health\",base:100},{id:\"minecraft:generic.armor\",base:30}]}");
        step(1, () -> PacketDistributor.sendToServer(new EquipSkillPayload(1, "stab")));
        serverCheck(5, "STAB equipped in slot 2", player -> SkillUtil.get(player).skill(1) == Skill.STAB);
        step(5, () -> mc.gui.getChat().clearMessages(false));
        step(1, () -> mc.setScreen(new SkillWheelScreen()));
        step(1, () -> press(GLFW.GLFW_KEY_2));
        step(3, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        step(9, () -> screenshot("omoritest_stab.png")); // the knife is coming
        step(8, () -> screenshot("omoritest_stab_impact.png")); // it strikes 640 ms in: the tip in the middle of the husk
        serverCheck(6, "STAB, not sad: ATTACK x1.5, critical, against 30 armor (loses less than 8)", player -> {
            float lost = 100 - huskHealth(player, "stabbed");
            return lost > 0 && lost < 8 && JuiceUtil.get(player).current() == 40;
        });
        // While SAD, STAB ignores the armor: ATTACK x2, critical.
        commands(1, "emotion @s sad", "data merge entity @e[tag=stabbed,limit=1] {Health:100f}");
        step(70, () -> mc.setScreen(new SkillWheelScreen())); // STAB's cooldown
        step(1, () -> press(GLFW.GLFW_KEY_2));
        step(3, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        // Another skill while STAB is in use: refused.
        step(2, () -> mc.setScreen(new SkillWheelScreen()));
        step(1, () -> press(GLFW.GLFW_KEY_1));
        step(2, () -> check("no other skill while STAB is in use", mc.screen instanceof SkillWheelScreen && !SkillTargeting.active()));
        step(1, () -> press(GLFW.GLFW_KEY_ESCAPE));
        serverCheck(20, "STAB while SAD ignores armor (loses more than 15)", player ->
                100 - huskHealth(player, "stabbed") > 15 && JuiceUtil.get(player).current() == 27);
        commands(1, "emotion @s neutral", "kill @e[type=husk,distance=..40]");

        section("bread");
        // BREAD SLICE (level 5, 10 JUICE): a foe it defeats gives OMORI a BREAD.
        commands(1, "tp @s 1000 -60 1000 0 0", "omoriexp @s level 10", "emotion @s neutral", "juice @s set 53", "clear @s",
                "kill @e[type=husk,distance=..40]",
                "summon minecraft:husk 1000.5 -60 1003.5 {NoAI:1b,Rotation:[180f,0f],Tags:[\"crumb\"],Health:4f}");
        // The copied world may already have things in the POCKET.
        step(1, () -> withServerPlayer(player -> {
            player.setData(ModAttachments.POCKET, PocketData.EMPTY);
            PocketUtil.sync(player);
        }));
        step(1, () -> PacketDistributor.sendToServer(new EquipSkillPayload(2, "bread_slice")));
        serverCheck(5, "BREAD SLICE equipped in slot 3", player -> SkillUtil.get(player).skill(2) == Skill.BREAD_SLICE);
        step(5, () -> mc.gui.getChat().clearMessages(false));
        step(1, () -> mc.setScreen(new SkillWheelScreen()));
        step(1, () -> press(GLFW.GLFW_KEY_3));
        step(3, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        step(4, () -> screenshot("omoritest_bread_slice_slash.png"));
        step(10, () -> screenshot("omoritest_bread_slice_bread.png")); // the bread shows once the husk is defeated
        serverCheck(6, "BREAD SLICE defeated the husk: one BREAD, 10 JUICE spent", player ->
                huskHealth(player, "crumb") <= 0 && player.getInventory().countItem(ModItems.BREAD.get()) == 1
                        && JuiceUtil.get(player).current() == 43);
        // Eating it: 60 HEART back, then 5 s before any snack again.
        commands(1, "effect give @s minecraft:instant_health 1 20 true");
        commands(5, "damage @s 50 minecraft:generic"); // up to 60 with the +-20% variance
        step(1, () -> selectSlot(mc.player.getInventory().findSlotMatchingItem(new ItemStack(ModItems.BREAD.get()))));
        recordHealth(3);
        step(1, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        serverCheck(5, "BREAD heals 60 HEART (up to the max) and is gone", player ->
                Math.abs(player.getHealth() - Math.min(player.getMaxHealth(), recordedHealth + 60)) < 0.01F
                && player.getInventory().countItem(ModItems.BREAD.get()) == 0 && PocketUtil.onSnackCooldown(player));
        // Another one right away: refused.
        commands(1, "give @s omori:bread");
        step(2, () -> selectSlot(mc.player.getInventory().findSlotMatchingItem(new ItemStack(ModItems.BREAD.get()))));
        recordHealth(1);
        step(1, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        serverCheck(5, "no snack during the 5 s cooldown", player -> player.getHealth() == recordedHealth
                && player.getInventory().countItem(ModItems.BREAD.get()) == 1);
        // Sneak + use: into the POCKET for good.
        step(100, () -> mc.options.keyShift.setDown(true));
        serverCheck(9, "sneaking before storing", Player::isShiftKeyDown);
        step(1, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        step(6, () -> mc.options.keyShift.setDown(false));
        serverCheck(2, "sneak + use: BREAD put in the POCKET", player -> PocketUtil.get(player).count(PocketItem.BREAD) == 1
                && player.getInventory().countItem(ModItems.BREAD.get()) == 0);
        // Eaten from the POCKET menu: SNACKS, BREAD, Z.
        commands(1, "damage @s 30 minecraft:generic");
        step(5, () -> mc.gui.getChat().clearMessages(false));
        step(1, OmoriMenuScreen::open);
        step(2, () -> press(GLFW.GLFW_KEY_RIGHT)); // POCKET
        step(2, () -> press(GLFW.GLFW_KEY_Z)); // SNACKS
        step(2, () -> press(GLFW.GLFW_KEY_Z)); // BREAD
        step(3, () -> screenshot("omoritest_pocket_bread.png"));
        recordHealth(1);
        step(1, () -> press(GLFW.GLFW_KEY_Z));
        serverCheck(5, "BREAD eaten from the POCKET: 60 HEART (or up to the max)", player ->
                player.getHealth() - recordedHealth > 29 && PocketUtil.get(player).count(PocketItem.BREAD) == 0);
        step(3, () -> screenshot("omoritest_pocket_empty.png"));
        step(1, () -> press(GLFW.GLFW_KEY_X));
        step(1, () -> press(GLFW.GLFW_KEY_X));

        section("mock_hack");
        // MOCK (level 7, 20 JUICE) on an ANGRY husk: damage, and MOCKED for a minute (it hits 30% weaker).
        String husk100 = "Health:100f,attributes:[{id:\"minecraft:generic.max_health\",base:100}]";
        commands(1, "tp @s 1000 -60 1000 0 0", "omoriexp @s level 10", "emotion @s neutral", "juice @s set 53", "clear @s",
                "kill @e[type=husk,distance=..40]",
                "summon minecraft:husk 1000.5 -60 1003.5 {NoAI:1b,Rotation:[180f,0f],Tags:[\"mocked\"]," + husk100 + "}",
                "summon minecraft:husk 1006.5 -60 994.5 {NoAI:1b,Tags:[\"victim\"]," + husk100 + "}",
                "emotion @e[tag=mocked] angry");
        step(1, () -> PacketDistributor.sendToServer(new EquipSkillPayload(0, "mock")));
        step(1, () -> PacketDistributor.sendToServer(new EquipSkillPayload(1, "hack_away")));
        serverCheck(5, "MOCK and HACK AWAY equipped", player -> SkillUtil.get(player).skill(0) == Skill.MOCK
                && SkillUtil.get(player).skill(1) == Skill.HACK_AWAY);
        step(5, () -> mc.gui.getChat().clearMessages(false));
        step(1, () -> mc.setScreen(new SkillWheelScreen()));
        step(1, () -> press(GLFW.GLFW_KEY_1));
        step(3, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        step(14, () -> screenshot("omoritest_mock.png"));
        serverCheck(30, "MOCK on an ANGRY husk: damaged and MOCKED, 20 JUICE spent", player -> {
            List<Husk> husks = player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(10),
                    husk -> husk.getTags().contains("mocked"));
            return husks.size() == 1 && husks.get(0).getHealth() < 100 && husks.get(0).hasEffect(ModEffects.MOCKED)
                    && JuiceUtil.get(player).current() == 33;
        });
        // The MOCKED husk hits the other one for 10: 7 is left (husk armor takes a hair more).
        commands(1, "damage @e[tag=victim,limit=1] 10 minecraft:mob_attack by @e[tag=mocked,limit=1]");
        serverCheck(3, "a MOCKED attacker deals 30% less (10 -> 7)", player -> {
            float lost = 100 - huskHealth(player, "victim");
            return lost > 6.5F && lost < 7.1F;
        });
        // HACK AWAY (level 10, 30 JUICE): every husk on screen gets a red hand; 3 hits go to random ones.
        commands(1, "kill @e[type=husk,distance=..40]",
                "summon minecraft:husk 998.5 -60 1004.5 {NoAI:1b,Rotation:[180f,0f],Tags:[\"hack\"]," + husk100 + "}",
                "summon minecraft:husk 1000.5 -60 1005.5 {NoAI:1b,Rotation:[180f,0f],Tags:[\"hack\"]," + husk100 + "}",
                "summon minecraft:husk 1002.5 -60 1004.5 {NoAI:1b,Rotation:[180f,0f],Tags:[\"hack\"]," + husk100 + "}");
        step(10, () -> mc.setScreen(new SkillWheelScreen()));
        step(1, () -> press(GLFW.GLFW_KEY_2));
        step(5, () -> check("HACK AWAY: the 3 husks on screen are targets", SkillTargeting.targets().size() == 3));
        step(1, () -> screenshot("omoritest_hack_away_targets.png"));
        step(1, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        step(8, () -> screenshot("omoritest_hack_away.png"));
        serverCheck(30, "HACK AWAY on 3 husks: one hit each, 30 JUICE spent", player -> {
            List<Husk> husks = player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(10),
                    husk -> husk.getTags().contains("hack"));
            husks.forEach(husk -> LOGGER.info("[OMORITEST] HACK AWAY: husk {} took {}", husk.getId(), 100 - husk.getHealth()));
            return husks.size() == 3 && husks.stream().allMatch(husk -> husk.getHealth() < 100)
                    && JuiceUtil.get(player).current() == 3;
        });
        // Two husks: cuts 1-4 on one, the big cut on the other. Seen from the front: the whole animation on OMORI.
        commands(1, "kill @e[type=husk,distance=..40]", "juice @s set 53",
                "summon minecraft:husk 999.5 -60 1004.5 {NoAI:1b,Rotation:[180f,0f],Tags:[\"hack2\"]," + husk100 + "}",
                "summon minecraft:husk 1001.5 -60 1004.5 {NoAI:1b,Rotation:[180f,0f],Tags:[\"hack2\"]," + husk100 + "}");
        step(100, () -> mc.setScreen(new SkillWheelScreen())); // HACK AWAY's cooldown
        step(1, () -> press(GLFW.GLFW_KEY_2));
        step(5, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(9, () -> screenshot("omoritest_hack_away_on_omori.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        step(18, () -> screenshot("omoritest_hack_away_big_cut.png"));
        serverCheck(20, "HACK AWAY on 2 husks: both hit (2 + 1)", player -> {
            List<Husk> husks = player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(10),
                    husk -> husk.getTags().contains("hack2"));
            husks.forEach(husk -> LOGGER.info("[OMORITEST] HACK AWAY x2: husk {} took {}", husk.getId(), 100 - husk.getHealth()));
            return husks.size() == 2 && husks.stream().allMatch(husk -> husk.getHealth() < 100);
        });
        commands(1, "kill @e[type=husk,distance=..40]");

        section("iframes");
        // Clicking very fast (every 2 ticks) on an iron golem, NEUTRAL at level 1: the knife's 10-tick iframes block
        // the clicks in between, so its health only drops once per 5 clicks.
        List<Float> golemHealth = new ArrayList<>();
        commands(1, "tp @s 1000 -60 1000 0 0", "omoriexp @s set 0", "emotion @s neutral", "kill @e[type=iron_golem,distance=..20]",
                "summon minecraft:iron_golem 1000.5 -60 1002.5 {NoAI:1b,Rotation:[180f,0f],Tags:[\"golem\"]}");
        step(20, () -> {
        });
        for (int i = 0; i < 20; i++) {
            int click = i;
            step(2, () -> {
                mc.level.getEntitiesOfClass(net.minecraft.world.entity.animal.IronGolem.class, mc.player.getBoundingBox().inflate(6))
                        .stream().findFirst().ifPresent(golem -> {
                            mc.gameMode.attack(mc.player, golem);
                            mc.player.swing(InteractionHand.MAIN_HAND);
                        });
            });
            serverCheck(0, "click " + click, player -> {
                player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.animal.IronGolem.class,
                        player.getBoundingBox().inflate(6)).stream().findFirst().ifPresent(golem ->
                        golemHealth.add(golem.getHealth()));
                LOGGER.info("[OMORITEST] golem click {}: health {}", click, golemHealth.get(golemHealth.size() - 1));
                return true;
            });
        }
        step(1, () -> {
            long drops = java.util.stream.IntStream.range(1, golemHealth.size())
                    .filter(i -> golemHealth.get(i) < golemHealth.get(i - 1)).count();
            check("spam clicks: health drops only once per iframe window (4 of 19 clicks)", drops == 4);
        });
        commands(1, "kill @e[type=iron_golem,distance=..20]");

        section("observe");
        // OBSERVE: not learned by level; /skill grants it. 0 JUICE, 40 s cooldown; OBSERVED for 10 s.
        commands(1, "tp @s 1000 -60 1000 0 0", "omoriexp @s level 50", "emotion @s neutral", "juice @s set 250",
                "kill @e[type=husk,distance=..40]", "skill @s revoke observe",
                "summon minecraft:husk 1000.5 -60 1004.5 {NoAI:1b,Rotation:[180f,0f],Tags:[\"observer\"]}");
        serverCheck(5, "OBSERVE isn't learned by level (even at 50)", player -> !SkillUtil.learned(player).contains(Skill.OBSERVE));
        commands(1, "skill @s grant observe");
        step(3, () -> PacketDistributor.sendToServer(new EquipSkillPayload(3, "observe")));
        serverCheck(5, "/skill grant: OBSERVE learned and equipped in slot 4", player ->
                SkillUtil.learned(player).contains(Skill.OBSERVE) && SkillUtil.get(player).skill(3) == Skill.OBSERVE);
        step(5, () -> mc.gui.getChat().clearMessages(false));
        step(1, () -> mc.setScreen(new SkillWheelScreen()));
        step(1, () -> press(GLFW.GLFW_KEY_4));
        step(3, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        step(10, () -> screenshot("omoritest_observe.png"));
        serverCheck(10, "OBSERVE: the husk is OBSERVED, no JUICE spent", player -> {
            List<Husk> husks = player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(10),
                    husk -> husk.getTags().contains("observer"));
            return husks.size() == 1 && husks.get(0).hasEffect(ModEffects.OBSERVED) && JuiceUtil.get(player).current() == 250;
        });
        step(1, () -> check("omori players know the husk is OBSERVED (eye)", mc.level.getEntitiesOfClass(Husk.class,
                mc.player.getBoundingBox().inflate(10)).stream().anyMatch(husk -> ObservedMarkers.isObserved(husk.getId()))));
        step(20, () -> screenshot("omoritest_observed_eye.png"));
        step(7, () -> screenshot("omoritest_observed_eye_2.png")); // the eye keeps looping
        step(1, () -> mc.setScreen(new SkillWheelScreen()));
        step(1, () -> press(GLFW.GLFW_KEY_4));
        step(2, () -> check("OBSERVE's 40 s cooldown: the wheel refuses it", !SkillTargeting.active()));
        step(1, () -> press(GLFW.GLFW_KEY_ESCAPE));
        // Its attacks on OMORI miss 75% of the time: 20 hits (melee and arrows), one per hurt cooldown. The 20 hits
        // take longer than OBSERVE's 10 s: OBSERVED again for 30 s, with /effect.
        commands(1, "effect give @e[tag=observer,limit=1] omori:observed 30");
        int[] landed = {0};
        for (int i = 0; i < 20; i++) {
            String type = i % 2 == 0 ? "minecraft:mob_attack" : "minecraft:arrow";
            recordHealth(1);
            commands(12, "damage @s 3 " + type + " by @e[tag=observer,limit=1]");
            serverCheck(0, "observed hit " + i, player -> {
                if (player.getHealth() < recordedHealth) {
                    landed[0]++;
                }
                return true;
            });
        }
        step(1, () -> {
            LOGGER.info("[OMORITEST] OBSERVED: {} of 20 hits landed", landed[0]);
            check("an OBSERVED attacker misses OMORI most of the time (1..11 of 20 land)", landed[0] >= 1 && landed[0] <= 11);
        });
        commands(1, "kill @e[type=husk,distance=..40]", "effect give @s minecraft:instant_health 1 20 true");

        section("lucky");
        // LUCKY SLICE (level 12, 15 JUICE) "acts first": it cuts in during SAD POEM, interrupts and throws back.
        // The husk has its AI (so knockback moves it) but can't walk.
        commands(1, "tp @s 1000 -60 1000 0 0", "omoriexp @s level 12", "emotion @s neutral", "juice @s set 61",
                "kill @e[type=husk,distance=..40]", "summon minecraft:husk 1000.5 -60 1003.5 {Rotation:[180f,0f],Tags:[\"lucky\"],"
                        + "Health:100f,attributes:[{id:\"minecraft:generic.max_health\",base:100},"
                        + "{id:\"minecraft:generic.movement_speed\",base:0}]}");
        step(1, () -> PacketDistributor.sendToServer(new EquipSkillPayload(0, "sad_poem")));
        step(1, () -> PacketDistributor.sendToServer(new EquipSkillPayload(1, "lucky_slice")));
        serverCheck(5, "LUCKY SLICE learned at level 12 and equipped", player -> SkillUtil.learned(player).contains(Skill.LUCKY_SLICE)
                && SkillUtil.get(player).skill(1) == Skill.LUCKY_SLICE);
        step(5, () -> mc.gui.getChat().clearMessages(false));
        step(1, () -> mc.setScreen(new SkillWheelScreen()));
        step(1, () -> press(GLFW.GLFW_KEY_1));
        step(3, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        // SAD POEM is still playing (2.7 s): LUCKY SLICE cuts in anyway.
        step(10, () -> mc.setScreen(new SkillWheelScreen()));
        step(1, () -> press(GLFW.GLFW_KEY_2));
        step(2, () -> check("LUCKY SLICE can be chosen while SAD POEM is in use", SkillTargeting.active()));
        step(1, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        step(2, () -> screenshot("omoritest_lucky_slice.png"));
        serverCheck(4, "LUCKY SLICE hit and threw the husk back (and spent 5 + 15 JUICE)", player -> {
            List<Husk> husks = player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(16),
                    husk -> husk.getTags().contains("lucky"));
            LOGGER.info("[OMORITEST] lucky husk at {} health {}", husks.isEmpty() ? null : husks.get(0).position(),
                    husks.isEmpty() ? null : husks.get(0).getHealth());
            return husks.size() == 1 && husks.get(0).getHealth() < 100 && husks.get(0).getZ() > 1005
                    && JuiceUtil.get(player).current() == 41;
        });
        // Interrupted for a second: its hits do nothing, then they do again.
        recordHealth(1);
        commands(1, "damage @s 5 minecraft:mob_attack by @e[tag=lucky,limit=1]");
        serverCheck(2, "interrupted: the husk's hit does nothing", player -> player.getHealth() == recordedHealth);
        recordHealth(25);
        commands(1, "damage @s 5 minecraft:mob_attack by @e[tag=lucky,limit=1]");
        serverCheck(2, "a second later its hits land again", player -> player.getHealth() < recordedHealth);
        commands(1, "kill @e[type=husk,distance=..40]");

        section("trick");
        // TRICK (level 15, 20 JUICE) on a HAPPY husk: damage, and SPEED DOWN straight to -30%.
        commands(1, "tp @s 1000 -60 1000 0 0", "omoriexp @s level 15", "emotion @s neutral", "juice @s set 40",
                "kill @e[type=husk,distance=..40]",
                "summon minecraft:husk 1000.5 -60 1003.5 {NoAI:1b,Rotation:[180f,0f],Tags:[\"tricked\"],"
                        + "Health:100f,attributes:[{id:\"minecraft:generic.max_health\",base:100}]}",
                "emotion @e[tag=tricked] happy");
        step(1, () -> PacketDistributor.sendToServer(new EquipSkillPayload(0, "trick")));
        serverCheck(5, "TRICK learned at level 15 and equipped", player -> SkillUtil.learned(player).contains(Skill.TRICK)
                && SkillUtil.get(player).skill(0) == Skill.TRICK);
        step(5, () -> mc.gui.getChat().clearMessages(false));
        step(1, () -> mc.setScreen(new SkillWheelScreen()));
        step(1, () -> press(GLFW.GLFW_KEY_1));
        step(3, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        step(8, () -> screenshot("omoritest_trick_hands.png"));
        step(17, () -> screenshot("omoritest_trick_burst.png"));
        serverCheck(6, "TRICK on a HAPPY husk: damaged, SPEED DOWN tier 3 (-30% movement), 20 JUICE spent", player -> {
            List<Husk> husks = player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(10),
                    husk -> husk.getTags().contains("tricked"));
            if (husks.size() != 1) {
                return false;
            }
            Husk husk = husks.get(0);
            double speed = husk.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
            double base = husk.getAttributeBaseValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
            LOGGER.info("[OMORITEST] tricked husk health {} speed {} of {}", husk.getHealth(), speed, base);
            return husk.getHealth() < 100 && StatDowns.tier(husk, ModEffects.SPEED_DOWN) == 3
                    && Math.abs(speed - base * 0.7) < 1e-6 && JuiceUtil.get(player).current() == 20;
        });
        // Stat downs in tiers: ATTACK DOWN tier 2 hits 20% weaker; DEFENSE DOWN tier 1 takes 10% more.
        commands(1, "kill @e[type=husk,distance=..40]",
                "summon minecraft:husk 1006.5 -60 994.5 {NoAI:1b,Tags:[\"weak\"]," + husk100 + "}",
                "summon minecraft:husk 1008.5 -60 994.5 {NoAI:1b,Tags:[\"soft\"]," + husk100 + "}",
                "effect give @e[tag=weak] omori:attack_down 60 1", "effect give @e[tag=soft] omori:defense_down 60 0");
        commands(2, "damage @e[tag=soft,limit=1] 10 minecraft:mob_attack by @e[tag=weak,limit=1]");
        serverCheck(3, "ATTACK DOWN 2 x DEFENSE DOWN 1: 10 -> 8 x 1.1 = 8.8", player -> {
            float lost = 100 - huskHealth(player, "soft");
            LOGGER.info("[OMORITEST] stat downs: lost {}", lost);
            return lost > 8.3F && lost < 8.9F;
        });
        commands(1, "kill @e[type=husk,distance=..40]");

        section("painful_truth");
        // PAINFUL TRUTH (level 19, 10 JUICE): damage, and both OMORI and the foe become SAD.
        commands(1, "tp @s 1000 -60 1000 0 0", "omoriexp @s level 19", "emotion @s neutral", "juice @s set 30",
                "kill @e[type=husk,distance=..40]",
                "summon minecraft:husk 1000.5 -60 1003.5 {NoAI:1b,Rotation:[180f,0f],Tags:[\"truth\"]," + husk100 + "}");
        step(1, () -> PacketDistributor.sendToServer(new EquipSkillPayload(0, "painful_truth")));
        serverCheck(5, "PAINFUL TRUTH learned at level 19 and equipped", player ->
                SkillUtil.learned(player).contains(Skill.PAINFUL_TRUTH) && SkillUtil.get(player).skill(0) == Skill.PAINFUL_TRUTH);
        step(5, () -> mc.gui.getChat().clearMessages(false));
        step(1, () -> mc.setScreen(new SkillWheelScreen()));
        step(1, () -> press(GLFW.GLFW_KEY_1));
        step(3, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        step(6, () -> screenshot("omoritest_painful_truth_paper.png"));
        step(8, () -> screenshot("omoritest_painful_truth_burst.png"));
        serverCheck(8, "PAINFUL TRUTH: husk damaged, husk and OMORI SAD, 10 JUICE spent", player -> {
            List<Husk> husks = player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(10),
                    husk -> husk.getTags().contains("truth"));
            return husks.size() == 1 && husks.get(0).getHealth() < 100
                    && EmotionUtil.get(husks.get(0)) == Emotion.SAD && EmotionUtil.get(player) == Emotion.SAD
                    && JuiceUtil.get(player).current() == 20;
        });
        commands(1, "kill @e[type=husk,distance=..40]", "emotion @s neutral");

        section("shun");
        // SHUN (level 20, 20 JUICE) on a SAD husk: damage, and DEFENSE DOWN straight to -30%.
        commands(1, "tp @s 1000 -60 1000 0 0", "omoriexp @s level 20", "emotion @s neutral", "juice @s set 40",
                "kill @e[type=husk,distance=..40]",
                "summon minecraft:husk 1000.5 -60 1003.5 {NoAI:1b,Rotation:[180f,0f],Tags:[\"shunned\"]," + husk100 + "}",
                "emotion @e[tag=shunned] sad");
        step(1, () -> PacketDistributor.sendToServer(new EquipSkillPayload(0, "shun")));
        serverCheck(5, "SHUN learned at level 20 and equipped", player ->
                SkillUtil.learned(player).contains(Skill.SHUN) && SkillUtil.get(player).skill(0) == Skill.SHUN);
        step(5, () -> mc.gui.getChat().clearMessages(false));
        step(1, () -> mc.setScreen(new SkillWheelScreen()));
        step(1, () -> press(GLFW.GLFW_KEY_1));
        step(3, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        step(20, () -> screenshot("omoritest_shun.png"));
        serverCheck(30, "SHUN on a SAD husk: damaged, DEFENSE DOWN tier 3, 20 JUICE spent", player -> {
            List<Husk> husks = player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(10),
                    husk -> husk.getTags().contains("shunned"));
            return husks.size() == 1 && husks.get(0).getHealth() < 100
                    && StatDowns.tier(husks.get(0), ModEffects.DEFENSE_DOWN) == 3 && JuiceUtil.get(player).current() == 20;
        });
        commands(1, "kill @e[type=husk,distance=..40]");

        section("stare");
        // STARE (level 25, 45 JUICE): no damage; ATTACK, DEFENSE and SPEED down one tier each. Its ATTACK DOWN was
        // already tier 1: tier 2 now.
        commands(1, "tp @s 1000 -60 1000 0 0", "omoriexp @s level 25", "emotion @s neutral", "juice @s set 50",
                "kill @e[type=husk,distance=..40]",
                "summon minecraft:husk 1000.5 -60 1003.5 {NoAI:1b,Rotation:[180f,0f],Tags:[\"stared\"]," + husk100 + "}",
                "effect give @e[tag=stared] omori:attack_down 60 0");
        step(1, () -> PacketDistributor.sendToServer(new EquipSkillPayload(0, "stare")));
        serverCheck(5, "STARE learned at level 25 and equipped", player ->
                SkillUtil.learned(player).contains(Skill.STARE) && SkillUtil.get(player).skill(0) == Skill.STARE);
        step(5, () -> mc.gui.getChat().clearMessages(false));
        step(1, () -> mc.setScreen(new SkillWheelScreen()));
        step(1, () -> press(GLFW.GLFW_KEY_1));
        step(3, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        step(25, () -> screenshot("omoritest_stare.png"));
        serverCheck(5, "STARE: no damage, ATTACK 2 / DEFENSE 1 / SPEED 1 tiers down, 45 JUICE spent", player -> {
            List<Husk> husks = player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(10),
                    husk -> husk.getTags().contains("stared"));
            if (husks.size() != 1) {
                return false;
            }
            Husk husk = husks.get(0);
            return husk.getHealth() == 100 && StatDowns.tier(husk, ModEffects.ATTACK_DOWN) == 2
                    && StatDowns.tier(husk, ModEffects.DEFENSE_DOWN) == 1 && StatDowns.tier(husk, ModEffects.SPEED_DOWN) == 1
                    && JuiceUtil.get(player).current() == 5;
        });
        commands(1, "kill @e[type=husk,distance=..40]");

        section("exploit");
        // EXPLOIT (level 30, 30 JUICE): a solid hit on a NEUTRAL foe (right away); on an ANGRY one, MOCK's hands and the
        // hit when they are done (1.8 s).
        commands(1, "tp @s 1000 -60 1000 0 0", "omoriexp @s level 30", "emotion @s neutral", "juice @s set 60",
                "kill @e[type=husk,distance=..40]",
                "summon minecraft:husk 1000.5 -60 1003.5 {NoAI:1b,Rotation:[180f,0f],Tags:[\"exploited\"]," + husk100 + "}");
        step(1, () -> PacketDistributor.sendToServer(new EquipSkillPayload(0, "exploit")));
        serverCheck(5, "EXPLOIT learned at level 30 and equipped", player ->
                SkillUtil.learned(player).contains(Skill.EXPLOIT) && SkillUtil.get(player).skill(0) == Skill.EXPLOIT);
        step(5, () -> mc.gui.getChat().clearMessages(false));
        step(1, () -> mc.setScreen(new SkillWheelScreen()));
        step(1, () -> press(GLFW.GLFW_KEY_1));
        step(3, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        step(3, () -> screenshot("omoritest_exploit_solid.png"));
        serverCheck(4, "EXPLOIT on a NEUTRAL husk: a quick solid hit, 30 JUICE spent", player -> {
            float health = huskHealth(player, "exploited");
            LOGGER.info("[OMORITEST] EXPLOIT neutral: lost {}", 100 - health);
            return health < 100 && JuiceUtil.get(player).current() == 30;
        });
        commands(1, "data merge entity @e[tag=exploited,limit=1] {Health:100f}", "emotion @e[tag=exploited] angry");
        step(110, () -> mc.setScreen(new SkillWheelScreen())); // busy 2.4 s + 3 s cooldown
        step(1, () -> press(GLFW.GLFW_KEY_1));
        step(3, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        step(20, () -> screenshot("omoritest_exploit_mock.png"));
        serverCheck(0, "EXPLOIT on an ANGRY husk: MOCK's hands, no hit yet", player -> huskHealth(player, "exploited") == 100);
        serverCheck(20, "EXPLOIT on an ANGRY husk: hit when the hands are done", player -> {
            float health = huskHealth(player, "exploited");
            LOGGER.info("[OMORITEST] EXPLOIT angry: lost {}", 100 - health);
            return health < 100 && JuiceUtil.get(player).current() == 0;
        });
        commands(1, "kill @e[type=husk,distance=..40]");

        section("final_strike");
        // FINAL STRIKE (level 35, 50 JUICE): every husk in sight, hit by the big slash at 3.92 s.
        // NEUTRAL: no MISS (HIT 100), so the damage checks below are exact.
        commands(1, "tp @s 1000 -60 1000 0 0", "omoriexp @s level 35", "emotion @s neutral", "juice @s set 60",
                "kill @e[type=husk,distance=..40]",
                "summon minecraft:husk 998.5 -60 1004.5 {NoAI:1b,Rotation:[180f,0f],Tags:[\"final\"]," + husk100 + "}",
                // This one wears 12 armor: as one big hit, the whole strike loses only a little to it.
                "summon minecraft:husk 1002.5 -60 1004.5 {NoAI:1b,Rotation:[180f,0f],Tags:[\"final\",\"armored\"],"
                        + "Health:100f,attributes:[{id:\"minecraft:generic.max_health\",base:100},"
                        + "{id:\"minecraft:generic.armor\",base:12}]}");
        step(60, () -> PacketDistributor.sendToServer(new EquipSkillPayload(0, "final_strike"))); // a skill used before may still be busy
        serverCheck(5, "FINAL STRIKE learned at level 35 and equipped", player ->
                SkillUtil.learned(player).contains(Skill.FINAL_STRIKE) && SkillUtil.get(player).skill(0) == Skill.FINAL_STRIKE);
        step(5, () -> mc.gui.getChat().clearMessages(false));
        step(1, () -> mc.setScreen(new SkillWheelScreen()));
        step(1, () -> press(GLFW.GLFW_KEY_1));
        step(5, () -> check("FINAL STRIKE: both husks are targets", SkillTargeting.targets().size() == 2));
        step(1, () -> screenshot("omoritest_final_strike_targets.png"));
        step(1, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        step(30, () -> screenshot("omoritest_final_strike_cuts.png"));
        // 1.5 s in: 4 of the 14 cuts have hit.
        float[] firstCuts = new float[1];
        serverCheck(1, "FINAL STRIKE: the first cuts already hit both husks", player -> {
            List<Husk> husks = player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(10),
                    husk -> husk.getTags().contains("final"));
            firstCuts[0] = 100 - huskHealth(player, "final");
            LOGGER.info("[OMORITEST] FINAL STRIKE: after 4 cuts a husk took {}", firstCuts[0]);
            return husks.size() == 2 && husks.stream().allMatch(husk -> husk.getHealth() < 100);
        });
        step(47, () -> screenshot("omoritest_final_strike_slash.png"));
        serverCheck(6, "FINAL STRIKE: 14 cuts in all, the last x 3 (about 4 x the first 4), 50 JUICE spent", player -> {
            List<Husk> husks = player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(10),
                    husk -> husk.getTags().contains("final"));
            husks.forEach(husk -> LOGGER.info("[OMORITEST] FINAL STRIKE: husk took {}", 100 - husk.getHealth()));
            float ratio = (100 - huskHealth(player, "final")) / firstCuts[0];
            return husks.size() == 2 && ratio > 3.0F && ratio < 5.2F && JuiceUtil.get(player).current() == 10;
        });
        // Armor 12 against the whole strike (~45): -9.6% (vanilla max(12/5, 12 - 4 x 45/8) / 25), not the -38% each
        // small cut alone would lose. The plain husk has the husk's natural 2 armor (-1.6%).
        serverCheck(0, "FINAL STRIKE: armor counted once on the whole strike (armored husk takes ~90% as much)", player -> {
            List<Husk> husks = player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(10),
                    husk -> husk.getTags().contains("final"));
            float armored = 0, plain = 0;
            for (Husk husk : husks) {
                if (husk.getTags().contains("armored")) {
                    armored = 100 - husk.getHealth();
                } else {
                    plain = 100 - husk.getHealth();
                }
            }
            LOGGER.info("[OMORITEST] FINAL STRIKE: armored took {}, plain took {}", armored, plain);
            return plain > 0 && armored / plain > 0.78F && armored / plain < 1.05F;
        });
        commands(1, "kill @e[type=husk,distance=..40]", "emotion @s neutral");
        // A skill's damage shakes a non-omori player's camera.
        commands(1, "class @s none");
        commands(5, "damage @s 2 omori:skill");
        step(2, () -> check("a non-omori player hit by a skill: the camera shakes", CameraShake.shaking()));
        commands(20, "class @s omori");

        section("omori_route");
        // RED HANDS, VERTIGO, CRIPPLE, SUFFOCATE: not learned by level; /skill grants them.
        String twoHusks = "summon minecraft:husk 998.5 -60 1004.5 {NoAI:1b,Rotation:[180f,0f],Tags:[\"route\"]," + husk100 + "}";
        String twoHusks2 = "summon minecraft:husk 1002.5 -60 1004.5 {NoAI:1b,Rotation:[180f,0f],Tags:[\"route\"]," + husk100 + "}";
        commands(1, "tp @s 1000 -60 1000 0 0", "omoriexp @s level 50", "emotion @s neutral", "juice @s set 250",
                "kill @e[type=husk,distance=..40]", "skill @s revoke all");
        serverCheck(5, "the OMORI ROUTE skills aren't learned by level (even at 50)", player ->
                !SkillUtil.learned(player).contains(Skill.RED_HANDS) && !SkillUtil.learned(player).contains(Skill.SUFFOCATE));
        commands(1, "skill @s grant red_hands", "skill @s grant vertigo", "skill @s grant cripple", "skill @s grant suffocate",
                "summon minecraft:husk 1000.5 -60 1004.5 {NoAI:1b,Rotation:[180f,0f],Tags:[\"held\"],"
                        + "Health:400f,attributes:[{id:\"minecraft:generic.max_health\",base:400}]}");
        step(3, () -> PacketDistributor.sendToServer(new EquipSkillPayload(0, "red_hands")));
        step(1, () -> PacketDistributor.sendToServer(new EquipSkillPayload(1, "vertigo")));
        step(1, () -> PacketDistributor.sendToServer(new EquipSkillPayload(2, "cripple")));
        step(1, () -> PacketDistributor.sendToServer(new EquipSkillPayload(3, "suffocate")));
        serverCheck(5, "/skill grant: the 4 OMORI ROUTE skills learned and equipped", player ->
                SkillUtil.get(player).skill(0) == Skill.RED_HANDS && SkillUtil.get(player).skill(3) == Skill.SUFFOCATE);
        step(5, () -> mc.gui.getChat().clearMessages(false));
        // RED HANDS: 4 hits on one foe, 75 JUICE.
        step(1, () -> mc.setScreen(new SkillWheelScreen()));
        step(1, () -> press(GLFW.GLFW_KEY_1));
        step(3, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        step(2, () -> screenshot("omoritest_red_hands_opening.png"));
        step(6, () -> screenshot("omoritest_red_hands.png"));
        List<Float> heldHealth = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            serverCheck(1, "red hands tick " + i, player -> {
                heldHealth.add(huskHealth(player, "held"));
                return true;
            });
        }
        step(1, () -> {
            long drops = java.util.stream.IntStream.range(1, heldHealth.size())
                    .filter(i -> heldHealth.get(i) < heldHealth.get(i - 1)).count();
            LOGGER.info("[OMORITEST] RED HANDS health over time: {}", heldHealth);
            check("RED HANDS: the foe is hit 4 times", drops + (heldHealth.get(0) < 400 ? 1 : 0) == 4);
        });
        serverCheck(1, "RED HANDS: 75 JUICE spent", player -> JuiceUtil.get(player).current() == 175);
        // VERTIGO on 2 husks: the fear on OMORI's screen, then damage and ATTACK DOWN -30% on both.
        commands(1, "kill @e[type=husk,distance=..40]", twoHusks, twoHusks2);
        step(10, () -> mc.setScreen(new SkillWheelScreen()));
        step(1, () -> press(GLFW.GLFW_KEY_2));
        step(3, () -> check("VERTIGO: both husks are targets", SkillTargeting.targets().size() == 2));
        step(1, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        step(22, () -> screenshot("omoritest_vertigo.png"));
        step(0, () -> check("VERTIGO: the fear is on OMORI's screen", FearEffects.onScreen()));
        step(5, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        step(2, () -> screenshot("omoritest_vertigo_world.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        serverCheck(25, "VERTIGO: both husks damaged and ATTACK DOWN tier 3", player -> routeHusks(player).size() == 2
                && routeHusks(player).stream().allMatch(husk -> husk.getHealth() < 100
                && StatDowns.tier(husk, ModEffects.ATTACK_DOWN) == 3));
        // CRIPPLE: SPEED DOWN -30%.
        commands(1, "kill @e[type=husk,distance=..40]", twoHusks, twoHusks2);
        step(10, () -> mc.setScreen(new SkillWheelScreen()));
        step(1, () -> press(GLFW.GLFW_KEY_3));
        step(3, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        step(20, () -> screenshot("omoritest_cripple.png"));
        serverCheck(35, "CRIPPLE: both husks damaged and SPEED DOWN tier 3", player -> routeHusks(player).size() == 2
                && routeHusks(player).stream().allMatch(husk -> husk.getHealth() < 100
                && StatDowns.tier(husk, ModEffects.SPEED_DOWN) == 3));
        // SUFFOCATE: 75 damage whatever the armor, and DEFENSE DOWN -30%.
        commands(1, "kill @e[type=husk,distance=..40]", twoHusks,
                "summon minecraft:husk 1002.5 -60 1004.5 {NoAI:1b,Rotation:[180f,0f],Tags:[\"route\"],"
                        + "Health:100f,attributes:[{id:\"minecraft:generic.max_health\",base:100},"
                        + "{id:\"minecraft:generic.armor\",base:20}]}");
        step(10, () -> mc.setScreen(new SkillWheelScreen()));
        step(1, () -> press(GLFW.GLFW_KEY_4));
        step(3, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        step(20, () -> screenshot("omoritest_suffocate.png"));
        serverCheck(35, "SUFFOCATE: 75 damage on both (armor ignored) and DEFENSE DOWN tier 3", player -> {
            List<Husk> husks = routeHusks(player);
            husks.forEach(husk -> LOGGER.info("[OMORITEST] SUFFOCATE: husk took {}", 100 - husk.getHealth()));
            // Fixed damage: no variance, no critical, armor ignored: exactly 75 on both.
            return husks.size() == 2 && husks.stream().allMatch(husk -> Math.abs(100 - husk.getHealth() - 75) < 0.1F
                    && StatDowns.tier(husk, ModEffects.DEFENSE_DOWN) == 3);
        });
        commands(1, "kill @e[type=husk,distance=..40]", "skill @s revoke all");

        section("skill_hits");
        // Skills can MISS like in OMORI: HIT 100 when NEUTRAL (never), 70 when MANIC; "certain hit" skills never miss.
        commands(1, "tp @s 1000 -60 1000 0 0", "omoriexp @s level 50", "emotion @s neutral", "kill @e[type=husk,distance=..40]",
                "summon minecraft:husk 1000.5 -60 1004.5 {NoAI:1b,Rotation:[180f,0f],Tags:[\"dummy\"],"
                        + "Health:1000f,attributes:[{id:\"minecraft:generic.max_health\",base:1000}]}");
        int[][] hits = new int[3][1];
        String[][] cases = {{"neutral", "omori:skill"}, {"manic", "omori:skill"}, {"manic", "omori:skill_certain"}};
        for (int c = 0; c < cases.length; c++) {
            int index = c;
            commands(1, "emotion @s " + cases[c][0]);
            for (int i = 0; i < 40; i++) {
                serverCheck(0, "record", player -> {
                    recordedHealth = huskHealth(player, "dummy");
                    return true;
                });
                commands(1, "damage @e[tag=dummy,limit=1] 1 " + cases[c][1] + " by @s");
                serverCheck(0, "hit " + i, player -> {
                    if (huskHealth(player, "dummy") < recordedHealth) {
                        hits[index][0]++;
                    }
                    return true;
                });
            }
        }
        step(1, () -> {
            LOGGER.info("[OMORITEST] skill hits of 40: neutral {}, manic {}, manic certain {}", hits[0][0], hits[1][0], hits[2][0]);
            check("NEUTRAL: skills never miss (40 / 40)", hits[0][0] == 40);
            check("MANIC: skills miss about 30% (20..36 / 40 land)", hits[1][0] >= 20 && hits[1][0] <= 36);
            check("MANIC: certain-hit skills never miss (40 / 40)", hits[2][0] == 40);
        });
        commands(1, "kill @e[type=husk,distance=..40]", "emotion @s neutral");

        section("charm_effects");
        // CLAMS for defeated foes (half their max health); CLAM COIN doubles them.
        String foe = "summon minecraft:husk 1000.5 -60 1004.5 {NoAI:1b,Rotation:[180f,0f],Tags:[\"foe\"]," + husk100 + "}";
        commands(1, "tp @s 1000 -60 1000 0 0", "omoriexp @s level 20", "emotion @s neutral", "kill @e[type=husk,distance=..40]",
                "clams @s set 0", "charm @s give all", "charm @s equip none", foe);
        commands(420, "damage @e[tag=foe,limit=1] 1000 minecraft:player_attack by @s"); // out of any earlier combat first
        serverCheck(3, "a foe with 100 max health gives 50 CLAMS", player -> ClamsUtil.get(player) == 50);
        commands(1, "charm @s equip clam_coin", foe);
        commands(2, "damage @e[tag=foe,limit=1] 1000 minecraft:player_attack by @s");
        serverCheck(3, "CLAM COIN: 100 more", player -> ClamsUtil.get(player) == 150);
        step(1, OmoriMenuScreen::open);
        step(5, () -> screenshot("omoritest_menu_clams.png"));
        step(1, () -> mc.setScreen(null));
        // Combat: the first hit starts it (DAISY: HAPPY); only being hit adds ENERGY, at most once every 5 s; 20 s of
        // calm (no attack of its own either) end it.
        commands(420, "charm @s equip daisy", "emotion @s neutral", foe);
        serverCheck(1, "out of combat: no ENERGY", player -> !OmoriBattle.get(player).inCombat() && OmoriBattle.energy(player) == 0);
        commands(1, "damage @e[tag=foe,limit=1] 1 minecraft:player_attack by @s");
        serverCheck(2, "DAISY: hitting starts the combat, OMORI HAPPY; hitting gives no ENERGY", player ->
                OmoriBattle.get(player).inCombat() && OmoriBattle.energy(player) == 0 && EmotionUtil.get(player) == Emotion.HAPPY);
        commands(12, "damage @s 1 minecraft:mob_attack by @e[tag=foe,limit=1]");
        commands(12, "damage @s 1 minecraft:mob_attack by @e[tag=foe,limit=1]"); // after the hurt cooldown
        serverCheck(2, "being hit: ENERGY 1, not again within 5 s", player -> OmoriBattle.energy(player) == 1);
        commands(90, "damage @s 1 minecraft:mob_attack by @e[tag=foe,limit=1]");
        serverCheck(2, "being hit 5 s later: ENERGY 2", player -> OmoriBattle.energy(player) == 2);
        // FOX TAIL: SPEED = ENERGY x 3 + 5 (NEUTRAL, so no emotion multiplier).
        commands(1, "charm @s equip fox_tail", "emotion @s neutral");
        serverCheck(2, "FOX TAIL at 2 ENERGY: SPEED +11", player -> Math.abs(OmoriStats.current(player).speed()
                - OmoriStats.forLevel(20).speed() - com.omori.omorimod.item.KnifeRules.kind(player).speed() - 11) < 1e-6);
        step(2, () -> check("the client knows its ENERGY (2)", OmoriBattle.energy(mc.player) == 2));
        step(1, () -> screenshot("omoritest_energy_bar.png"));
        // The user's (2026-12-27): 10 s more before the ENERGY bar goes, and an attack starts that time anew.
        serverCheck(215, "10 s without hits: the combat still on (20 s now), ENERGY 2", player -> OmoriBattle.get(player).inCombat()
                && OmoriBattle.energy(player) == 2);
        serverCheck(1, "(its time nearly out: a swing at one it cannot hurt)", player -> {
            // (By its tag, wherever the blows knocked OMORI to.)
            Husk husk = player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(32),
                    found -> found.getTags().contains("foe")).get(0);
            husk.setInvulnerable(true);
            OmoriBattle.agoForTests(player, OmoriBattle.COMBAT_TIMEOUT_TICKS - 10);
            float before = husk.getHealth();
            player.attack(husk);
            return husk.getHealth() == before;
        });
        serverCheck(30, "...that swing, harmless, starts it anew: the battle and its ENERGY kept",
                player -> OmoriBattle.get(player).inCombat() && OmoriBattle.energy(player) == 2);
        step(2, () -> screenshot("omoritest_energy_bar_kept.png"));
        serverCheck(1, "(its time nearly out again)", player -> {
            OmoriBattle.agoForTests(player, OmoriBattle.COMBAT_TIMEOUT_TICKS - 10);
            return true;
        });
        serverCheck(30, "20 s without hits nor attacks: the combat ends, ENERGY 0", player -> !OmoriBattle.get(player).inCombat()
                && OmoriBattle.energy(player) == 0);
        serverCheck(1, "(a swing out of any fight)", player -> {
            player.attack(player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(32),
                    found -> found.getTags().contains("foe")).get(0));
            return true;
        });
        serverCheck(5, "...begins none", player -> !OmoriBattle.get(player).inCombat());
        // SALES TAG: the first skill of a combat costs half (STAB: 13 -> 6).
        commands(1, "charm @s equip sales_tag", "juice @s set 50", "kill @e[type=husk,distance=..40]", foe);
        step(1, () -> PacketDistributor.sendToServer(new EquipSkillPayload(0, "stab")));
        step(5, () -> mc.setScreen(new SkillWheelScreen()));
        step(1, () -> press(GLFW.GLFW_KEY_1));
        step(3, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        serverCheck(5, "SALES TAG: STAB costs 6 instead of 13", player -> JuiceUtil.get(player).current() == 44);
        // LUCKY TOKEN: a deadly blow leaves OMORI at 1 HEART.
        commands(40, "charm @s equip lucky_token", "effect give @s minecraft:instant_health 1 20 true");
        commands(2, "damage @s 5000 minecraft:mob_attack");
        serverCheck(2, "LUCKY TOKEN: a deadly blow leaves 1 HEART", player -> player.isAlive() && player.getHealth() == 1);
        // BREADPHONES: BREAD heals 120 instead of 60.
        commands(1, "charm @s equip breadphones");
        serverCheck(2, "BREADPHONES: BREAD heals 120", player -> {
            float before = player.getHealth();
            PocketUtil.eat(player, PocketItem.BREAD);
            LOGGER.info("[OMORITEST] BREADPHONES: {} -> {} of {}", before, player.getHealth(), player.getMaxHealth());
            return player.getHealth() - before == 120;
        });
        commands(1, "effect give @s minecraft:instant_health 1 20 true");
        // PAPER BAG: no emotion at all.
        commands(1, "emotion @s happy", "charm @s equip paper_bag");
        serverCheck(2, "PAPER BAG: back to NEUTRAL", player -> EmotionUtil.get(player) == Emotion.NEUTRAL);
        commands(1, "emotion @s sad");
        serverCheck(2, "PAPER BAG: can't feel SAD", player -> EmotionUtil.get(player) == Emotion.NEUTRAL);
        // ABBI'S EYE: everything within 16 blocks is OBSERVED, not further; never "Mari?".
        commands(1, "tp @s 1000 -60 1000 0 0", "kill @e[type=husk,distance=..40]", "charm @s equip abbis_eye",
                "summon minecraft:husk 1000.5 -60 1010.5 {NoAI:1b,Tags:[\"near\"]}",
                "summon minecraft:husk 1000.5 -60 1022.5 {NoAI:1b,Tags:[\"far\"]}", "mari summon");
        serverCheck(25, "ABBI'S EYE: the husk 10 blocks away is OBSERVED, the one 22 away isn't, nor \"Mari?\" by OMORI", player -> {
            List<Husk> husks = player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(30));
            husks.forEach(husk -> LOGGER.info("[OMORITEST] ABBI'S EYE: {} at {} from {}, observed {}", husk.getTags(),
                    husk.distanceTo(player), player.position(), husk.hasEffect(ModEffects.OBSERVED)));
            var mari = maris(player);
            mari.forEach(m -> LOGGER.info("[OMORITEST] ABBI'S EYE: \"Mari?\" {} from OMORI, observed {}", m.distanceTo(player), m.hasEffect(ModEffects.OBSERVED)));
            return husks.size() == 2 && husks.stream().allMatch(husk ->
                    husk.hasEffect(ModEffects.OBSERVED) == husk.getTags().contains("near"))
                    && mari.size() == 1 && mari.get(0).distanceTo(player) < 16 && !mari.get(0).hasEffect(ModEffects.OBSERVED);
        });
        commands(1, "mari reset");
        // CHEF'S HAT: +5% of max JUICE every 3 s.
        commands(1, "kill @e[type=husk,distance=..40]", "charm @s equip chefs_hat", "juice @s set 0");
        serverCheck(65, "CHEF'S HAT: JUICE comes back", player -> JuiceUtil.get(player).current() > 0);
        commands(1, "charm @s equip none", "charm @s take all", "clams @s set 0");

        section("toys");
        // TOYS from the POCKET, picked like skill targets. Damage is OMORI's x 75 / 400, fixed, through armor.
        commands(1, "tp @s 1000 -60 1000 0 0", "omoriexp @s level 20", "emotion @s neutral", "kill @e[type=husk,distance=..40]",
                "pocket @s take all 999", "pocket @s give all 2",
                "summon minecraft:husk 998.5 -60 1004.5 {NoAI:1b,Rotation:[180f,0f],Tags:[\"toyed\",\"left\"]," + husk100 + "}",
                "summon minecraft:husk 1002.5 -60 1004.5 {NoAI:1b,Rotation:[180f,0f],Tags:[\"toyed\"]," + husk100 + "}");
        // JACKS: every foe in sight, 25 x 75/400 = 4.69, SPEED down a stage.
        step(5, () -> SkillTargeting.useToy(Toy.JACKS, true));
        step(3, () -> check("JACKS: both husks are targets", SkillTargeting.targets().size() == 2));
        step(1, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        step(2, () -> screenshot("omoritest_toy_jacks.png"));
        serverCheck(6, "JACKS: 4.69 to both, SPEED DOWN 1, one used from the POCKET", player -> {
            List<Husk> husks = player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(10),
                    husk -> husk.getTags().contains("toyed"));
            husks.forEach(husk -> LOGGER.info("[OMORITEST] JACKS: husk lost {}", 100 - husk.getHealth()));
            return husks.size() == 2 && husks.stream().allMatch(husk -> Math.abs(100 - husk.getHealth() - 25 * 75 / 400F) < 0.05F
                    && StatDowns.tier(husk, ModEffects.SPEED_DOWN) == 1)
                    && PocketUtil.get(player).count(PocketItem.JACKS) == 1;
        });
        toysReady();
        // DYNAMITE: 150 x 75/400 = 28.1 to every foe (NEUTRAL: HIT 100, so no MISS).
        commands(1, "data merge entity @e[tag=toyed,tag=left,limit=1] {Health:100f}",
                "data merge entity @e[tag=toyed,tag=!left,limit=1] {Health:100f}");
        step(2, () -> SkillTargeting.useToy(Toy.DYNAMITE, true));
        step(3, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        step(12, () -> screenshot("omoritest_toy_dynamite.png"));
        serverCheck(14, "DYNAMITE: 28.1 to both", player -> player.serverLevel().getEntitiesOfClass(Husk.class,
                player.getBoundingBox().inflate(10), husk -> husk.getTags().contains("toyed")).stream()
                .allMatch(husk -> Math.abs(100 - husk.getHealth() - 150 * 75 / 400F) < 0.05F));
        toysReady();
        // DYNAMITE picked, then given up with Esc (the game's own key, as a player presses it): no pause menu, and the music
        // not left paused (a record playing meanwhile, still playing after).
        net.minecraft.client.resources.sounds.SoundInstance[] disc = {null};
        java.util.concurrent.atomic.AtomicReference<Boolean> discPlaying = new java.util.concurrent.atomic.AtomicReference<>();
        step(1, () -> {
            disc[0] = net.minecraft.client.resources.sounds.SimpleSoundInstance.forMusic(net.minecraft.sounds.SoundEvents.MUSIC_DISC_CAT.value());
            mc.getSoundManager().play(disc[0]);
        });
        // (Paused, it is heard as not playing; on again, as playing.)
        step(5, () -> mc.getSoundManager().pause());
        step(2, () -> playing(disc[0], discPlaying));
        step(3, () -> {
            check("(a sound paused is heard as such)", Boolean.FALSE.equals(discPlaying.get()));
            mc.getSoundManager().resume();
        });
        step(10, () -> SkillTargeting.useToy(Toy.DYNAMITE, true));
        step(3, () -> {
            long window = mc.getWindow().getWindow();
            mc.keyboardHandler.keyPress(window, GLFW.GLFW_KEY_ESCAPE, 0, GLFW.GLFW_PRESS, 0);
            mc.keyboardHandler.keyPress(window, GLFW.GLFW_KEY_ESCAPE, 0, GLFW.GLFW_RELEASE, 0);
        });
        step(5, () -> playing(disc[0], discPlaying));
        step(5, () -> {
            LOGGER.info("[OMORITEST] after Esc: targeting {}, screen {}, the record playing {}", SkillTargeting.active(), mc.screen, discPlaying.get());
            check("DYNAMITE given up with Esc: no pause menu, the music not left paused", !SkillTargeting.active() && mc.screen == null
                    && Boolean.TRUE.equals(discPlaying.get()));
            mc.getSoundManager().stop(disc[0]);
        });
        // PRESENT on a foe: ANGRY.
        step(2, () -> SkillTargeting.useToy(Toy.PRESENT, true));
        step(3, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        serverCheck(3, "PRESENT: the husk is ANGRY", player -> player.serverLevel().getEntitiesOfClass(Husk.class,
                player.getBoundingBox().inflate(10), husk -> husk.getTags().contains("toyed")).stream()
                .anyMatch(husk -> EmotionUtil.get(husk) == Emotion.ANGRY));
        toysReady();
        // SPARKLER on yourself (right click), twice: HAPPY, then ECSTATIC.
        step(2, () -> SkillTargeting.useToy(Toy.SPARKLER, true));
        step(3, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        serverCheck(3, "SPARKLER on yourself: HAPPY", player -> EmotionUtil.get(player) == Emotion.HAPPY);
        toysReady();
        step(2, () -> SkillTargeting.useToy(Toy.SPARKLER, true));
        step(3, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        serverCheck(3, "SPARKLER again: ECSTATIC; none left", player -> EmotionUtil.get(player) == Emotion.ECSTATIC
                && PocketUtil.get(player).count(PocketItem.SPARKLER) == 0);
        toysReady();
        // RAIN CLOUD: you and every living entity within 16 blocks SAD, straight away.
        step(2, () -> SkillTargeting.useToy(Toy.RAIN_CLOUD, true));
        serverCheck(3, "RAIN CLOUD: you and both husks SAD", player -> EmotionUtil.get(player) == Emotion.SAD
                && player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(10),
                husk -> husk.getTags().contains("toyed")).stream().allMatch(husk -> EmotionUtil.get(husk) == Emotion.SAD));
        toysReady();
        // From the hand: DANDELION on yourself, back to NEUTRAL; the item is used up.
        commands(1, "item replace entity @s hotbar.1 with omori:dandelion");
        step(2, () -> mc.player.getInventory().selected = 1);
        step(2, () -> KeyMapping.click(mc.options.keyUse.getKey())); // use the item: start picking
        step(3, () -> check("DANDELION in hand: picking a target", SkillTargeting.active()));
        step(1, () -> KeyMapping.click(mc.options.keyUse.getKey())); // right click: yourself
        serverCheck(3, "DANDELION from the hand: NEUTRAL, item used up", player -> EmotionUtil.get(player) == Emotion.NEUTRAL
                && player.getInventory().getItem(1).isEmpty());
        step(1, () -> mc.player.getInventory().selected = 0);
        // One TOY used, every TOY waits 5 s (the hand's and the POCKET's alike); the snacks don't.
        toysReady();
        commands(1, "item replace entity @s hotbar.1 with omori:jacks", "item replace entity @s hotbar.2 with omori:dynamite",
                "item replace entity @s hotbar.3 with omori:candy");
        step(2, () -> SkillTargeting.useToy(Toy.CONFETTI, true));
        serverCheck(3, "a TOY used (CONFETTI): every TOY waits, the snacks don't", player -> {
            boolean toysWait = java.util.Arrays.stream(PocketItem.values()).filter(i -> i.category() == PocketItem.Category.TOYS)
                    .allMatch(i -> player.getCooldowns().isOnCooldown(i.item()));
            LOGGER.info("[OMORITEST] after CONFETTI: CONFETTI left {}, toys wait {}, snacks wait {}", PocketUtil.get(player).count(PocketItem.CONFETTI),
                    toysWait, PocketUtil.onSnackCooldown(player));
            return PocketUtil.get(player).count(PocketItem.CONFETTI) == 1 && toysWait && !PocketUtil.onSnackCooldown(player);
        });
        step(2, () -> {
            SkillTargeting.useToy(Toy.JACKS, true);
            check("...another TOY right away: refused before picking", !SkillTargeting.active());
        });
        serverCheck(1, "...and refused by the server too (AIR HORN still 2)", player ->
                !com.omori.omorimod.toy.ToyUtil.use(player, Toy.AIR_HORN, true, List.of()) && PocketUtil.get(player).count(PocketItem.AIR_HORN) == 2);
        step(10, () -> screenshot("omoritest_toy_cooldown.png"));
        serverCheck(PocketUtil.TOY_COOLDOWN_TICKS - 12, "5 s on: a TOY can be used again (AIR HORN)", player ->
                com.omori.omorimod.toy.ToyUtil.use(player, Toy.AIR_HORN, true, List.of()) && PocketUtil.get(player).count(PocketItem.AIR_HORN) == 1);
        commands(1, "item replace entity @s hotbar.1 with air", "item replace entity @s hotbar.2 with air", "item replace entity @s hotbar.3 with air");
        toysReady();
        commands(1, "kill @e[type=husk,distance=..40]", "pocket @s take all 999", "emotion @s neutral");

        section("snacks");
        // The OMORI creative tab, with the SHINY KNIFE on it and every item.
        step(1, () -> {
            var tab = ModItems.TAB.get();
            tab.buildContents(new net.minecraft.world.item.CreativeModeTab.ItemDisplayParameters(mc.level.enabledFeatures(), true, mc.level.registryAccess()));
            var shown = tab.getDisplayItems().stream().map(net.minecraft.world.item.ItemStack::getItem).collect(java.util.stream.Collectors.toSet());
            check("the OMORI tab: SHINY KNIFE icon, every item of the mod", tab.getIconItem().is(ModItems.SHINY_KNIFE.get())
                    && ModItems.ITEMS.getEntries().stream().allMatch(item -> shown.contains(item.get()))
                    && java.util.Arrays.stream(PocketItem.values()).allMatch(item -> shown.contains(item.item())));
        });
        // SNACKS, each one eaten straight away (the 5 s snack cooldown is cleared in between). (Survival, in the overworld:
        // the test hits hurt, and OMORI's places catch the void.)
        commands(1, "execute in minecraft:overworld run tp @s 1000 -60 1000 0 0", "gamemode survival", "omoriexp @s level 20", "emotion @s neutral", "effect clear @s");
        float[] before = new float[2];
        // (80: whatever its +-20% makes of it, more than the 56 the CHOCOLATE gives back.)
        snackCheck("CHOCOLATE heals 40% of max HEART", PocketItem.CHOCOLATE, "damage @s 80 minecraft:generic", before,
                player -> Math.abs(player.getHealth() - before[0] - player.getMaxHealth() * 0.4F) < 0.01F);
        snackCheck("CHERRY SODA heals 25% of max JUICE", PocketItem.CHERRY_SODA, "juice @s set 0", before,
                player -> JuiceUtil.get(player).current() == Mth.floor(JuiceUtil.get(player).max() * 0.25));
        snackCheck("PRUNE JUICE: -30% of HEART, +30 JUICE", PocketItem.PRUNE_JUICE, "juice @s set 0", before,
                player -> player.getHealth() == before[0] - Mth.floor(before[0] * 0.3F) && JuiceUtil.get(player).current() == 30);
        snackCheck("MILK: +10 JUICE and DEFENSE UP 1", PocketItem.MILK, "juice @s set 0", before,
                player -> JuiceUtil.get(player).current() == 10 && StatDowns.tier(player, ModEffects.DEFENSE_UP) == 1);
        snackCheck("COFFEE: SPEED UP 3", PocketItem.COFFEE, "juice @s set 0", before,
                player -> StatDowns.tier(player, ModEffects.SPEED_UP) == 3);
        // (Its knife's LUCK too: whichever the sections before this one left it with.)
        snackCheck("SNO-CONE: full HEART and JUICE, SNO-CONE (LUCK x 1.2)", PocketItem.SNO_CONE, "damage @s 60 minecraft:generic", before,
                player -> player.getHealth() == player.getMaxHealth() && JuiceUtil.get(player).current() == JuiceUtil.get(player).max()
                        && Math.abs(OmoriStats.current(player).luck() - (OmoriStats.forLevel(20).luck() + KnifeRules.kind(player).luck()) * 1.2) < 1e-6);
        // DEFENSE UP 1 and SNO-CONE: a 10 hit becomes 10 x 0.9 / 1.2 = 7.5.
        recordHealth(25); // after the hurt cooldown of the test hit above
        commands(1, "damage @s 10 minecraft:magic"); // no armor in the way (not the void: it takes an OMORI to its door)
        // (+-20% variance on omori players: 6..9; without them it would be 8..12.)
        serverCheck(2, "DEFENSE UP and SNO-CONE: 10 -> 7.5 taken", player -> recordedHealth - player.getHealth() >= 6 && recordedHealth - player.getHealth() <= 9);
        // LIFE JAM: picked like a toy, but nobody is TOAST, so it can't be used.
        commands(1, "effect clear @s", "pocket @s give life_jam 1");
        toysReady(); // (a snack, it waits after the SNO-CONE)
        step(2, () -> SkillTargeting.useToy(Toy.LIFE_JAM, true));
        step(3, () -> check("LIFE JAM: picking, with no one to pick", SkillTargeting.active() && SkillTargeting.targets().isEmpty()));
        step(1, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        serverCheck(3, "LIFE JAM: not used", player -> PocketUtil.get(player).count(PocketItem.LIFE_JAM) == 1);
        commands(1, "pocket @s take all 999", "effect give @s minecraft:instant_health 1 20 true");

        section("hangman");
        // The HANGMAN: KEYS placed like spawn eggs, seen only by omori players, picked up with OMORI's scene.
        boolean[] closed = {false};
        step(1, () -> HangmanScreen.closeGame = () -> {
            closed[0] = true;
            mc.setScreen(null);
        });
        // (No "Mari?" following the player from the user's world: her in front would take the clicks.)
        commands(1, "mari reset", "keys @s reset", "kill @e[type=omori:key]", "gamemode survival", "class @s omori",
                "tp @s 1000.5 -60 1000.5 0 45", "item replace entity @s hotbar.1 with omori:key_w 2");
        // (ABBI may be beaten in the world this one is a copy of: no HANGMAN then.)
        commands(1, "abyss abbi revive");
        until(60, "(ABBI there: the HANGMAN with her)", () -> !com.omori.omorimod.abyss.AbyssStatePayload.abbiGone());
        step(5, () -> HangmanScreen.open());
        step(2, () -> check("no KEYS yet: the HANGMAN doesn't open", mc.screen == null));
        step(1, () -> selectSlot(1));
        step(3, () -> KeyMapping.click(mc.options.keyUse.getKey())); // place it on the ground in front
        serverCheck(5, "KEY W placed, one used up", player -> {
            List<KeyEntity> placed = player.serverLevel().getEntitiesOfClass(KeyEntity.class, player.getBoundingBox().inflate(6));
            return placed.size() == 1 && placed.get(0).letter() == 'W' && player.getInventory().getItem(1).getCount() == 1;
        });
        commands(1, "tp @s 1000.5 -60 1000.5 0 20");
        step(10, () -> mc.gui.getChat().clearMessages(false));
        step(2, () -> screenshot("omoritest_hangman_key_world.png"));
        step(1, () -> check("an omori player sees the KEY", mc.level.getEntitiesOfClass(KeyEntity.class,
                mc.player.getBoundingBox().inflate(6)).stream().allMatch(KeyEntity.clientSees)));
        // Hitting it in survival does nothing.
        step(1, () -> mc.level.getEntitiesOfClass(KeyEntity.class, mc.player.getBoundingBox().inflate(6))
                .forEach(key -> mc.gameMode.attack(mc.player, key)));
        serverCheck(5, "survival hit: the KEY stays", player -> player.serverLevel()
                .getEntitiesOfClass(KeyEntity.class, player.getBoundingBox().inflate(6)).size() == 1);
        // Pick it up (aiming at it): the scene, then "11 KEYS left..." and the HANGMAN MENU.
        commands(1, "tp @s 1000.5 -60 1000.5 0 35");
        step(25, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        step(5, () -> check("pickup: OMORI's KEY scene", mc.screen instanceof KeyPickupScreen));
        step(55, () -> screenshot("omoritest_hangman_pickup.png")); // frame ~180: the KEY in BLACK SPACE
        step(110, () -> check("the scene is over", mc.screen == null));
        serverCheck(1, "KEY W is the player's; the KEY stays for the others", player -> Hangman.get(player).has('W')
                && player.serverLevel().getEntitiesOfClass(KeyEntity.class, player.getBoundingBox().inflate(6)).size() == 1);
        step(1, () -> check("a picked-up KEY is no longer seen", mc.level.getEntitiesOfClass(KeyEntity.class,
                mc.player.getBoundingBox().inflate(6)).stream().noneMatch(KeyEntity.clientSees)));
        step(2, () -> screenshot("omoritest_hangman_after_pickup.png"));
        // The menu: right KEYS fill the word, wrong ones draw the hangman (one part each, with chalk).
        commands(1, "keys @s give e", "keys @s give l", "keys @s give z", "keys @s give q", "keys @s give j");
        step(5, () -> HangmanScreen.open());
        step(5, () -> check("HANGMAN opens", mc.screen instanceof HangmanScreen));
        step(60, () -> check("3 wrong KEYS: 3 parts drawn", mc.screen instanceof HangmanScreen screen && screen.drawnParts() == 3));
        step(1, () -> screenshot("omoritest_hangman_menu.png"));
        step(1, () -> mc.setScreen(null));
        // Complete: every right KEY, the word waves.
        commands(1, "keys @s give w", "keys @s give c", "keys @s give o", "keys @s give m", "keys @s give t",
                "keys @s give b", "keys @s give a", "keys @s give k", "keys @s give s", "keys @s give p");
        serverCheck(2, "all 12 right KEYS: COMPLETE", player -> Hangman.state(Hangman.get(player)) == Hangman.State.COMPLETE);
        step(2, () -> HangmanScreen.open());
        step(30, () -> screenshot("omoritest_hangman_complete.png"));
        step(1, () -> mc.setScreen(null));
        // 14 wrong KEYS: the man is hanged, the game "crashes" (closeGame) and the HANGMAN stays inert.
        commands(1, "keys @s give all");
        step(2, () -> HangmanScreen.open());
        step(5, () -> check("FAILED: Esc doesn't close it", mc.screen instanceof HangmanScreen screen && !screen.shouldCloseOnEsc()));
        step(228, () -> screenshot("omoritest_hangman_crash.png"));
        step(20, () -> check("the hangman is finished: the game closes", closed[0]));
        serverCheck(2, "the HANGMAN is inert", player -> Hangman.get(player).inert());
        step(2, () -> HangmanScreen.open());
        step(30, () -> check("inert: no crash", mc.screen instanceof HangmanScreen screen && !screen.crashing()));
        step(1, () -> screenshot("omoritest_hangman_inert.png"));
        step(1, () -> mc.setScreen(null));
        // Not omori: no KEYS to see. A creative hit removes the KEY.
        commands(1, "keys @s reset", "class @s none");
        step(5, () -> check("not omori: the KEY is hidden", mc.level.getEntitiesOfClass(KeyEntity.class,
                mc.player.getBoundingBox().inflate(6)).stream().noneMatch(KeyEntity.clientSees)));
        // Creative: a KEY you already have is seen at half opacity and can be hit away (aiming at it).
        commands(1, "class @s omori", "keys @s give w", "gamemode creative", "tp @s 1000.5 -60 1000.5 0 35");
        step(10, () -> check("creative: the owned KEY is seen (half opacity)", mc.level.getEntitiesOfClass(KeyEntity.class,
                mc.player.getBoundingBox().inflate(6)).stream().allMatch(KeyEntity.clientSees)));
        step(1, () -> screenshot("omoritest_hangman_creative_owned.png"));
        step(1, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        serverCheck(5, "creative hit: the KEY is gone", player -> player.serverLevel()
                .getEntitiesOfClass(KeyEntity.class, player.getBoundingBox().inflate(6)).isEmpty());
        // Two KEYS in the same place (the recycling machine sets each one down on the same spot): picked up in turn,
        // whichever is pointed at; in creative too, where the one it has is still seen there (and pointed at first).
        commands(1, "gamemode survival", "keys @s reset", "tp @s 1000.5 -60 1000.5 0 35");
        serverCheck(2, "(KEYS F and T set down on the same spot in front)", player -> {
            // (No monster about to hit OMORI aside or stand in the way: the world's glitches roam here.)
            player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, player.getBoundingBox().inflate(40),
                    mob -> mob.getType().getCategory() == net.minecraft.world.entity.MobCategory.MONSTER).forEach(net.minecraft.world.entity.Entity::discard);
            for (char letter : new char[]{'F', 'T'}) {
                KeyEntity key = com.omori.omorimod.hangman.ModEntities.KEY.get().create(player.level());
                key.setLetter(letter);
                key.moveTo(1000.5, -60, 1002.5, 0, 0);
                player.level().addFreshEntity(key);
            }
            return true;
        });
        step(10, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        serverCheck(5, "the KEY pointed at picked up (one of them)", player -> Hangman.get(player).letters().size() == 1);
        step(5, () -> check("...its scene", mc.screen instanceof KeyPickupScreen));
        step(1, () -> mc.setScreen(null));
        step(10, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        serverCheck(5, "...then the other, in the same place", player -> Hangman.get(player).has('F') && Hangman.get(player).has('T'));
        step(1, () -> mc.setScreen(null));
        commands(1, "keys @s reset", "keys @s give f", "gamemode creative", "tp @s 1000.5 -60 1000.5 0 35");
        serverCheck(1, "(no monster about)", player -> {
            player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, player.getBoundingBox().inflate(40),
                    mob -> mob.getType().getCategory() == net.minecraft.world.entity.MobCategory.MONSTER).forEach(net.minecraft.world.entity.Entity::discard);
            return true;
        });
        step(10, () -> check("creative: the KEY F it has pointed at (seen, in front of the T)", mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit
                && hit.getEntity() instanceof KeyEntity key && key.letter() == 'F'));
        step(1, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        serverCheck(5, "...used: the KEY T in the same place picked up", player -> Hangman.get(player).has('T'));
        step(5, () -> check("...its scene", mc.screen instanceof KeyPickupScreen));
        step(1, () -> mc.setScreen(null));
        commands(1, "kill @e[type=omori:key]");
        commands(1, "gamemode survival", "keys @s reset", "clear @s omori:key_w");
        step(1, () -> selectSlot(0));
        step(1, () -> HangmanScreen.closeGame = () -> mc.stop());

        section("spawn_key");
        // The KEY S at the world's spawn from its start (once per world).
        commands(1, "keys @s reset", "gamemode survival", "class @s omori");
        serverCheck(1, "(by the world's spawn, looking at it)", player -> {
            var level = player.server.overworld();
            BlockPos spawn = level.getSharedSpawnPos();
            int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn.getX(), spawn.getZ());
            player.teleportTo(level, spawn.getX() + 0.5, y, spawn.getZ() + 3.5, 180, 15);
            return true;
        });
        serverCheck(20, "the KEY S lies at the world's spawn", player -> {
            BlockPos spawn = player.server.overworld().getSharedSpawnPos();
            var keys = player.serverLevel().getEntitiesOfClass(KeyEntity.class, new net.minecraft.world.phys.AABB(spawn).inflate(2, 64, 2),
                    k -> k.letter() == 'S');
            LOGGER.info("[OMORITEST] spawn {}, KEYS S there {}", spawn, keys.stream().map(k -> k.position().toString()).toList());
            return keys.size() == 1;
        });
        step(5, () -> {
            mc.options.hideGui = true;
            screenshot("omoritest_spawn_key.png");
        });
        step(1, () -> mc.options.hideGui = false);
        commands(1, "execute in minecraft:overworld run tp @s 1000 -60 1000 0 0");

        section("watermelons");
        // OMORI's WATERMELONS in 3D, four of each kind (OMORI's stages) on the creative tab; smashed, what each holds is
        // its own stage's, whatever OMORI's level: the green ones a SNACK or a TOY, the blue ones a CHARM not had yet
        // (then of the nearest other stage).
        com.omori.omorimod.charm.CharmData[] charmsBefore = {null};
        commands(1, "mari reset", "gamemode survival", "class @s omori", "kill @e[type=item,distance=..30]",
                "fill 997 -60 1001 1005 -58 1006 air", "setblock 999 -60 1003 omori:watermelon", "setblock 1001 -60 1003 omori:charm_watermelon",
                "tp @s 1000.5 -60 997.5 0 0");
        step(1, () -> check("all eight on OMORI's creative tab", com.omori.omorimod.item.ModItems.WATERMELONS.size() == 8
                && com.omori.omorimod.item.ModItems.ITEMS.getEntries().stream().map(h -> h.get()).toList()
                .containsAll(com.omori.omorimod.item.ModItems.WATERMELONS.stream().map(h -> h.get()).toList())));
        step(1, () -> mc.options.hideGui = true);
        double[][] melonViews = {{1000.5, -58.2, 1000.2}, {997.4, -58.8, 1002.6}, {1003.6, -58.6, 1004.6}, {1000.5, -56.6, 1003.5}};
        String[] melonViewNames = {"front", "left", "back", "above"};
        for (int i = 0; i < melonViews.length; i++) {
            double[] v = melonViews[i];
            String name = melonViewNames[i];
            step(i == 0 ? 20 : 2, () -> com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(new Vec3(v[0], v[1], v[2]), new Vec3(1000.5, -59.6, 1003.5))));
            step(4, () -> screenshot("omoritest_watermelons_" + name + ".png"));
        }
        step(1, () -> {
            com.omori.omorimod.client.CameraFix.cameraOn(mc.player);
            mc.options.hideGui = false;
        });
        // The eight in the hotbar (a fifth bigger as items).
        serverCheck(1, "(the eight in the hotbar)", player -> {
            for (int i = 0; i < 8; i++) {
                player.getInventory().setItem(i + 1, new net.minecraft.world.item.ItemStack(com.omori.omorimod.item.ModItems.WATERMELONS.get(i).get()));
            }
            return true;
        });
        step(5, () -> mc.gui.getChat().clearMessages(false));
        step(5, () -> screenshot("omoritest_watermelons_hotbar.png"));
        step(1, () -> mc.player.getInventory().selected = 5);
        step(10, () -> screenshot("omoritest_watermelons_held.png"));
        serverCheck(1, "(hotbar cleared)", player -> {
            for (int i = 1; i <= 8; i++) player.getInventory().setItem(i, net.minecraft.world.item.ItemStack.EMPTY);
            player.getInventory().selected = 0;
            charmsBefore[0] = com.omori.omorimod.charm.CharmUtil.get(player);
            com.omori.omorimod.charm.CharmUtil.setAndSync(player, com.omori.omorimod.charm.CharmData.EMPTY);
            return true;
        });
        // (OMORI at level 50: what they hold is their own stage's anyway.)
        commands(1, "omoriexp @s level 50");
        for (var stage : com.omori.omorimod.melon.WatermelonLoot.Stage.values()) {
            serverCheck(2, "WATERMELON " + (stage.ordinal() + 1) + ": its stage's SNACKS and TOYS", player -> {
                var block = com.omori.omorimod.melon.WatermelonBlocks.WATERMELONS.get(stage.ordinal()).get();
                var allowed = com.omori.omorimod.melon.WatermelonLoot.items(stage).stream().map(e -> e.thing().item()).toList();
                List<String> got = new ArrayList<>();
                boolean ok = block.stage() == stage;
                for (int i = 0; i < 8; i++) {
                    BlockPos at = new BlockPos(999, -60, 1003);
                    player.level().setBlockAndUpdate(at, block.defaultBlockState());
                    player.gameMode.destroyBlock(at);
                    var drops = player.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(at).inflate(1.5));
                    ok &= drops.size() == 1 && allowed.contains(drops.get(0).getItem().getItem()) && player.level().getBlockState(at).isAir();
                    drops.forEach(d -> {
                        got.add(d.getItem().getHoverName().getString());
                        d.discard();
                    });
                }
                LOGGER.info("[OMORITEST] stage {}: {}", stage, got);
                return ok;
            });
        }
        serverCheck(2, "CHARM WATERMELON 1: the first stage's CHARMS, one each, none twice; then the next stage's", player -> {
            var first = com.omori.omorimod.melon.WatermelonLoot.charms(com.omori.omorimod.melon.WatermelonLoot.Stage.ONE);
            boolean ok = true;
            for (int i = 0; i < first.size() + 1; i++) {
                BlockPos at = new BlockPos(1001, -60, 1003);
                player.level().setBlockAndUpdate(at, com.omori.omorimod.melon.WatermelonBlocks.CHARM_WATERMELONS.get(0).get().defaultBlockState());
                player.gameMode.destroyBlock(at);
            }
            var owned = com.omori.omorimod.charm.CharmUtil.get(player).owned();
            LOGGER.info("[OMORITEST] CHARMS from blue melons: {}", owned);
            ok &= owned.size() == first.size() + 1 && new java.util.HashSet<>(owned).size() == owned.size() && owned.containsAll(first)
                    && com.omori.omorimod.melon.WatermelonLoot.charms(com.omori.omorimod.melon.WatermelonLoot.Stage.TWO).contains(owned.get(owned.size() - 1));
            // (Every CHARM they hold is one there is.)
            for (var stage : com.omori.omorimod.melon.WatermelonLoot.Stage.values()) {
                for (String id : com.omori.omorimod.melon.WatermelonLoot.charms(stage)) {
                    if (com.omori.omorimod.charm.Charms.get(id) == null) {
                        LOGGER.info("[OMORITEST] no such CHARM {}", id);
                        ok = false;
                    }
                }
            }
            player.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(10)).forEach(net.minecraft.world.entity.Entity::discard);
            return ok;
        });
        step(5, () -> screenshot("omoritest_watermelons_charm_got.png"));
        // Only what OMORI's own blue melons hold, each in its stage (none of the gifts, none never given).
        serverCheck(1, "the blue melons hold OMORI's melon CHARMS only, where they are: 11, 6, 6; the OLD SHOE's four hairclips in the fourth", player -> {
            List<List<String>> stages = java.util.Arrays.stream(com.omori.omorimod.melon.WatermelonLoot.Stage.values())
                    .map(com.omori.omorimod.melon.WatermelonLoot::charms).toList();
            LOGGER.info("[OMORITEST] blue melons by stage: {}", stages);
            List<String> notMelons = List.of("rubber_duck", "hard_hat", "seashell_necklace", "friendship_bracelet", "cool_glasses", "nerdy_glasses",
                    "five_leaf_clover", "flower_clip", "bottle_cap", "cactus", "oven_mitts", "three_d_glasses", "baby_chicken");
            return stages.stream().map(List::size).toList().equals(List.of(11, 6, 6, 4))
                    && stages.get(0).containsAll(List.of("red_ribbon", "backpack", "gold_watch_fake", "blanket", "breadphones", "magical_bean"))
                    && stages.get(1).containsAll(List.of("fox_tail", "inner_tube", "gold_watch", "clam_coin"))
                    && stages.get(2).containsAll(List.of("baseball_cap", "paper_bag", "onion_ring", "appendix"))
                    && stages.get(3).equals(List.of("tulip_hairstick", "gladiolus_hairband", "cactus_hairclip", "rose_hairclip"))
                    && stages.stream().flatMap(List::stream).noneMatch(notMelons::contains);
        });
        for (var stage : com.omori.omorimod.melon.WatermelonLoot.Stage.values()) {
            serverCheck(2, "CHARM WATERMELON " + (stage.ordinal() + 1) + ": a CHARM of its stage", player -> {
                com.omori.omorimod.charm.CharmUtil.setAndSync(player, com.omori.omorimod.charm.CharmData.EMPTY);
                BlockPos at = new BlockPos(1001, -60, 1003);
                player.level().setBlockAndUpdate(at, com.omori.omorimod.melon.WatermelonBlocks.CHARM_WATERMELONS.get(stage.ordinal()).get().defaultBlockState());
                player.gameMode.destroyBlock(at);
                var owned = com.omori.omorimod.charm.CharmUtil.get(player).owned();
                var expected = com.omori.omorimod.melon.WatermelonLoot.charms(stage);
                for (int earlier = stage.ordinal() - 1; expected.isEmpty() && earlier >= 0; earlier--) {
                    expected = com.omori.omorimod.melon.WatermelonLoot.charms(com.omori.omorimod.melon.WatermelonLoot.Stage.values()[earlier]);
                }
                LOGGER.info("[OMORITEST] blue melon {}: {}", stage, owned);
                return owned.size() == 1 && expected.contains(owned.get(0));
            });
        }
        serverCheck(1, "(CHARMS as they were)", player -> {
            com.omori.omorimod.charm.CharmUtil.setAndSync(player, charmsBefore[0]);
            return true;
        });
        commands(1, "omoriexp @s set 0", "fill 997 -60 1001 1005 -58 1006 air", "kill @e[type=item,distance=..30]");

        section("keys_sync");
        // The client knows the player's KEYS (and CLAMS) after changing dimension, there and back.
        commands(1, "keys @s reset", "keys @s give W", "keys @s give E", "clams @s set 37", "gamemode survival", "class @s omori");
        step(5, () -> check("KEYS W, E and 37 CLAMS known", clientKeys("WE") && clientClams() == 37));
        commands(1, "execute in minecraft:the_nether run tp @s 0 120 0");
        step(40, () -> check("in the Nether: still known", mc.level.dimension() == net.minecraft.world.level.Level.NETHER && clientKeys("WE") && clientClams() == 37));
        commands(1, "execute in minecraft:overworld run tp @s 1000 -60 1000 0 0");
        step(40, () -> check("back in the Overworld: still known", mc.level.dimension() == net.minecraft.world.level.Level.OVERWORLD && clientKeys("WE") && clientClams() == 37));
        commands(1, "keys @s give L");
        step(5, () -> check("a new KEY known", clientKeys("WEL")));
        commands(1, "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        step(40, () -> check("in NEIGHBOR'S ROOM: still known", clientKeys("WEL") && clientClams() == 37));
        commands(1, "execute in minecraft:overworld run tp @s 1000 -60 1000 0 0", "keys @s reset", "clams @s set 0");
        step(20, () -> check("reset: none known", clientKeys("") && clientClams() == 0));

        section("whitespace");
        // WHITE SPACE: the first (long) arrival and the camera coming down, OMORI's start there (four things, their
        // scenes, the knife), later (short) arrivals, the loop, and what never happens there (weather, breaking,
        // placing, mobs); out through the door.
        BlockPos laptop = WhiteSpace.ROOM.get(WhiteSpaceObject.LAPTOP).pos();
        BlockPos[] knife = {null};
        step(1, () -> check("the message box is 50% by default", OmoriClientConfig.MESSAGE_BOX_SIZE.getDefault() == 50));
        // The room is brought up to date as the world starts, before anyone goes there (older rooms had no drawings).
        serverCheck(1, "on world start: the room's floor drawings are there", player -> {
            var whiteSpace = player.server.getLevel(WhiteSpace.LEVEL);
            return whiteSpace != null && whiteSpace.getBlockState(WhiteSpace.FLOOR_DRAWING).is(WhiteSpaceBlocks.FLOOR_DRAWING.get());
        });
        // A new story, then there (HAPPY); the intro 10 times faster than OMORI (it lasts 100 s), the scenes too.
        commands(1, "class @s omori", "gamemode survival", "weather clear", "whitespace @s reset", "emotion @s happy",
                "tp @s 1000 -60 1000 0 0");
        step(1, () -> {
            WhiteSpaceIntroScreen.speed = 10;
            SceneScreen.speed = 10;
        });
        commands(5, "whitespace @s");
        serverCheck(20, "in WHITE SPACE where OMORI wakes up, the room built, the way back kept, no knife yet, NEUTRAL", player ->
                WhiteSpace.isIn(player.level()) && player.position().distanceTo(WhiteSpace.SPAWN) < 0.1
                        && player.level().getBlockState(laptop).is(WhiteSpaceBlocks.object(WhiteSpaceObject.LAPTOP))
                        && player.getData(ModAttachments.WHITE_SPACE_RETURN).known()
                        && player.getInventory().items.stream().noneMatch(KnifeRules::isKnife)
                        && EmotionUtil.get(player) == Emotion.NEUTRAL);
        step(2, () -> check("the first, long arrival plays", mc.screen instanceof WhiteSpaceIntroScreen intro && intro.first()));
        step(16, () -> screenshot("omoritest_whitespace_first_slides.png"));
        step(30, () -> check("no music during the slides", !mc.getMusicManager().isPlayingMusic(WhiteSpaceClient.MUSIC)));
        // Arrival at frame 4763 (~159 ticks at x10), the camera starts down at 4973 and is back by ~5800 (~193 ticks).
        step(120, () -> check("the camera comes down from the top of the map", WhiteSpaceCameraPan.panning()
                && mc.getCameraEntity() != mc.player));
        step(1, () -> screenshot("omoritest_whitespace_camera_pan.png"));
        step(40, () -> check("the arrival is over, OMORI's own view again", mc.screen == null && mc.getCameraEntity() == mc.player));
        step(20, () -> check("WHITE SPACE's music plays", mc.getMusicManager().isPlayingMusic(WhiteSpaceClient.MUSIC)));
        // The room, from behind OMORI's spot, facing north (the door and its shadow, the LAPTOP, the LIGHTBULB...).
        commands(1, "tp @s 0.5 1 7.5 180 18");
        step(20, () -> mc.gui.getChat().clearMessages(false));
        step(2, () -> screenshot("omoritest_whitespace_room.png"));
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        // AVATAR (OMORI menu, OPTIONS): OMORI's skin unless chosen otherwise; the player's own in black and white or
        // in grays, kept by the server; then back.
        step(3, () -> check("an omori player wears OMORI's skin by default",
                mc.player.getSkin().texture().getPath().equals("textures/entity/omori_skin.png")));
        step(1, () -> screenshot("omoritest_whitespace_omori_skin.png"));
        step(1, () -> PacketDistributor.sendToServer(new AvatarPayload(mc.player.getId(), OmoriAvatar.MONOCHROME)));
        serverCheck(3, "AVATAR MY SKIN B/W: kept by the server", player -> player.getData(ModAttachments.AVATAR) == OmoriAvatar.MONOCHROME);
        step(2, () -> check("...and drawn in black and white", mc.player.getSkin().texture().getPath().startsWith("monochrome_skin/")));
        step(1, () -> screenshot("omoritest_whitespace_monochrome_skin.png"));
        step(1, () -> PacketDistributor.sendToServer(new AvatarPayload(mc.player.getId(), OmoriAvatar.GRAYSCALE)));
        step(4, () -> check("AVATAR MY SKIN GRAY: drawn in grays", mc.player.getSkin().texture().getPath().startsWith("grayscale_skin/")));
        step(1, () -> screenshot("omoritest_whitespace_grayscale_skin.png"));
        step(1, () -> PacketDistributor.sendToServer(new AvatarPayload(mc.player.getId(), OmoriAvatar.OMORI)));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        serverCheck(1, "the LAPTOP faces south, MEWO north", player -> player.level().getBlockState(laptop)
                .getValue(WhiteSpaceObjectBlock.FACING) == Direction.SOUTH
                && player.level().getBlockState(WhiteSpace.ROOM.get(WhiteSpaceObject.MEWO).pos()).getValue(WhiteSpaceObjectBlock.FACING) == Direction.NORTH);
        // The door without the knife: its picture and only DO NOTHING (no special line).
        useInWhiteSpace(WhiteSpaceObject.WHITE_DOOR);
        step(15, () -> check("the door: its picture, \"What would you like to do?\", only DO NOTHING", scene() != null
                && scene().scene() == Scene.WHITE_DOOR && scene().showsPicture()
                && sceneLineIs("whitespace.omori.white_door") && scene().choices().size() == 1));
        step(1, () -> screenshot("omoritest_whitespace_door.png"));
        step(1, () -> scene().choose(0));
        step(6, () -> check("DO NOTHING: \"You stared at the door.\"", sceneLineIs("whitespace.omori.white_door.stared")));
        step(1, () -> scene().confirm());
        step(15, () -> check("...and the picture goes", mc.screen == null));
        // MEWO talks (with its name over the box).
        useInWhiteSpace(WhiteSpaceObject.MEWO);
        step(3, () -> check("MEWO's first line, typed in the message box", lineIs("whitespace.omori.mewo.0")));
        step(20, () -> screenshot("omoritest_whitespace_mewo.png"));
        // The LAPTOP: booted up, its screen, LOG OFF; then it counts.
        useInWhiteSpace(WhiteSpaceObject.LAPTOP);
        step(6, () -> check("\"You booted up your laptop.\"", sceneLineIs("whitespace.omori.laptop.boot")));
        step(1, () -> scene().confirm());
        step(10, () -> check("the LAPTOP's screen: STARE AT THE SCREEN, OPEN YOUR JOURNAL, LOG OFF", scene() != null
                && scene().showsPicture() && scene().choices().size() == 3));
        step(1, () -> screenshot("omoritest_whitespace_laptop.png"));
        step(1, () -> scene().choose(2));
        step(10, () -> check("LOG OFF: \"The heat from the laptop warmed your lap.\"", sceneLineIs("whitespace.omori.laptop")
                && !scene().showsPicture()));
        step(1, () -> scene().confirm());
        serverCheck(5, "the LAPTOP counts once logged off", player ->
                player.getData(ModAttachments.WHITE_SPACE_PROGRESS).hasLookedAt(WhiteSpaceObject.LAPTOP));
        step(1, () -> check("...and the scene is over", mc.screen == null));
        useInWhiteSpace(WhiteSpaceObject.TISSUE_BOX);
        // The SKETCHBOOK, the fourth: YES, its pages; the knife is to fall, but not yet.
        useInWhiteSpace(WhiteSpaceObject.SKETCHBOOK);
        step(6, () -> check("\"Take a look inside?\" YES / NO", sceneLineIs("whitespace.omori.sketchbook") && scene().choices().size() == 2));
        step(1, () -> scene().choose(0));
        step(6, () -> check("the SKETCHBOOK's first page", scene() != null && scene().page() == 0));
        step(1, () -> scene().turn(1));
        step(2, () -> check("right: the next page", scene().page() == 1));
        step(1, () -> screenshot("omoritest_whitespace_sketchbook.png"));
        serverCheck(1, "four things looked at: the knife's scene, the knife not on the floor yet", player -> {
            WhiteSpaceProgress progress = player.getData(ModAttachments.WHITE_SPACE_PROGRESS);
            return progress.lookedCount() == 4 && !progress.knifeFallen() && findKnife(player) == null;
        });
        step(1, () -> check("the knife's scene waits for the SKETCHBOOK", KnifeFallScene.playing()));
        step(1, () -> scene().cancel());
        step(3, () -> check("X closes the SKETCHBOOK", mc.screen == null));
        // Once the TISSUE BOX's line is gone: rumble at 30 frames, SE_Knife_Drop at 210 (3.5 s), "Something fell
        // nearby." at 270 (4.5 s). Watched every tick: when the knife shows up, and whether the player could see it.
        boolean[] outOfSight = {false};
        int[] ticks = {0, -1};
        for (int i = 0; i < 160; i++) {
            step(1, () -> withServerPlayer(player -> {
                ticks[0]++;
                if (knife[0] == null && (knife[0] = findKnife(player)) != null) {
                    ticks[1] = ticks[0];
                    outOfSight[0] = WhiteSpaceStory.outOfView(player, knife[0]);
                    LOGGER.info("[OMORITEST] the knife fell at {}, {} ticks after the SKETCHBOOK", knife[0], ticks[0]);
                }
            }));
        }
        step(1, () -> check("the knife lands with SE_Knife_Drop (not before), where the player isn't looking",
                ticks[1] >= 70 && outOfSight[0]));
        step(1, () -> check("\"Something fell nearby.\"", lineIs("whitespace.omori.fell")));
        serverCheck(1, "picking the knife up", player -> {
            if (knife[0] == null) {
                return false;
            }
            BlockState state = player.level().getBlockState(knife[0]);
            state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(knife[0]), Direction.UP, knife[0], false));
            return player.getData(ModAttachments.WHITE_SPACE_PROGRESS).knifeFound() && player.level().getBlockState(knife[0]).isAir();
        });
        serverCheck(3, "the SHINY KNIFE is OMORI's again", player -> KnifeRules.isKnife(player.getInventory().getItem(KnifeRules.KNIFE_SLOT)));
        // The LIGHTBULB: YES, pitch black inside.
        useInWhiteSpace(WhiteSpaceObject.LIGHTBULB);
        step(6, () -> check("\"Look into the lightbulb?\" YES / NO", sceneLineIs("whitespace.omori.lightbulb") && scene().choices().size() == 2));
        step(1, () -> scene().choose(0));
        step(14, () -> check("inside the LIGHTBULB: \"It's pitch black inside.\"", scene() != null && scene().showsPicture()
                && sceneLineIs("whitespace.omori.lightbulb.inside")));
        step(1, () -> screenshot("omoritest_whitespace_lightbulb.png"));
        step(1, () -> scene().confirm());
        step(10, () -> check("...back to the room", mc.screen == null));
        // With the knife the door offers OPEN THE DOOR too.
        useInWhiteSpace(WhiteSpaceObject.WHITE_DOOR);
        step(15, () -> check("with the knife: OPEN THE DOOR, DO NOTHING", scene() != null && scene().choices().size() == 2));
        step(1, () -> scene().cancel());
        step(15, () -> check("cancel is DO NOTHING", sceneLineIs("whitespace.omori.white_door.stared")));
        step(1, () -> scene().confirm());
        step(15, () -> check("...and the door is left alone", mc.screen == null));
        // A new line replaces the one shown at once; they never pile up.
        step(1, () -> {
            OmoriMessageBox.show(Component.literal("first"));
            OmoriMessageBox.show(Component.literal("second"));
        });
        step(2, () -> check("a new line replaces the old one", OmoriMessageBox.currentText() != null
                && OmoriMessageBox.currentText().getString().equals("second")));
        // The loop: past 80 blocks from the middle, back in from the opposite side, walking towards the room.
        commands(1, "tp @s 85.5 1 0.5 -90 0");
        serverCheck(3, "past 80 blocks east: back in from the west, still facing east", player ->
                player.getX() > -80 && player.getX() < -77 && Math.abs(player.getZ() + 0.47) < 0.1
                        && Math.abs(Mth.wrapDegrees(player.getYRot() + 90)) < 1);
        commands(1, "tp @s 30.5 1 -70.5 -135 0");
        step(5, () -> mc.options.keyUp.setDown(true));
        until(120, "walking out north-east", () -> {
            mc.options.keyUp.setDown(true);
            return mc.player.getX() < 0;
        });
        step(1, () -> mc.options.keyUp.setDown(false));
        serverCheck(2, "...back in from the south-west, heading for the room", player ->
                player.getX() < 0 && player.getZ() > 0 && Math.hypot(player.getX(), player.getZ()) < 80);
        // No weather.
        commands(1, "weather thunder");
        step(40, () -> check("no rain in WHITE SPACE", mc.level.getRainLevel(1) == 0 && mc.level.getThunderLevel(1) == 0));
        commands(1, "weather clear");
        // Breaking: the floor in survival (held), the floor and the LAPTOP in creative.
        commands(1, "tp @s 3.5 1 3.5 0 90");
        step(10, () -> mc.options.keyAttack.setDown(true));
        step(80, () -> mc.options.keyAttack.setDown(false));
        serverCheck(2, "survival: the floor can't be broken", player -> player.level().getBlockState(new BlockPos(3, 0, 3))
                .is(WhiteSpaceBlocks.FLOOR.get()));
        commands(1, "gamemode creative");
        step(5, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        step(2, () -> mc.gameMode.startDestroyBlock(laptop, Direction.UP));
        serverCheck(5, "creative: neither the floor nor the LAPTOP can be broken", player -> player.level()
                .getBlockState(new BlockPos(3, 0, 3)).is(WhiteSpaceBlocks.FLOOR.get())
                && player.level().getBlockState(laptop).is(WhiteSpaceBlocks.object(WhiteSpaceObject.LAPTOP)));
        // Placing: stone, a spawn egg and a water bucket (creative), stone again (survival).
        commands(1, "item replace entity @s hotbar.1 with minecraft:stone 4", "item replace entity @s hotbar.2 with minecraft:zombie_spawn_egg",
                "item replace entity @s hotbar.3 with minecraft:water_bucket");
        for (int slot = 1; slot <= 3; slot++) {
            int each = slot;
            step(2, () -> selectSlot(each));
            step(2, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        }
        commands(2, "gamemode survival");
        step(2, () -> selectSlot(1));
        step(2, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        serverCheck(5, "nothing placed: no stone, no zombie, no water; no mob anywhere near", player ->
                player.level().getBlockState(new BlockPos(3, 1, 3)).isAir() && player.getInventory().getItem(1).getCount() == 4
                        && player.level().getEntitiesOfClass(Mob.class, new AABB(player.blockPosition()).inflate(128)).isEmpty());
        // OPEN THE DOOR: through it into NEIGHBOR'S ROOM (the way home kept).
        commands(1, "clear @s minecraft:stone", "clear @s minecraft:zombie_spawn_egg", "clear @s minecraft:water_bucket",
                "tp @s -3.5 1 -3.5 180 15");
        step(1, () -> SceneScreen.speed = 1);
        useInWhiteSpace(WhiteSpaceObject.WHITE_DOOR);
        until(200, "the door asks again", () -> scene() != null && scene().choices().size() == 2);
        // At OMORI's speed: the picture goes (2.5 s), the door opens in the world (6 drawings, 8 frames each, here
        // as its swing), 2 s later white over 2 s, 1.7 s more and the player is through.
        until(200, "OPEN THE DOOR: the door opens", () -> {
            if (scene() != null && scene().choices().size() == 2) {
                // (Heard once all of its question is there.)
                scene().choose(0);
            }
            return mc.level.getBlockEntity(WhiteSpace.ROOM.get(WhiteSpaceObject.WHITE_DOOR).pos())
                    instanceof WhiteSpaceObjectBlockEntity door && door.doorEvent() == WhiteSpaceObjectBlockEntity.OPEN;
        });
        step(20, () -> screenshot("omoritest_whitespace_door_open.png"));
        serverUntil(200, "OPEN THE DOOR: in NEIGHBOR'S ROOM, at the bottom of the room facing up, the way home kept", player ->
                NeighborsRoom.isIn(player.level()) && player.position().distanceTo(NeighborsRoom.ARRIVAL) < 0.1
                        && player.getData(ModAttachments.WHITE_SPACE_RETURN).known());
        step(5, () -> SceneScreen.speed = 10);
        serverCheck(1, "the room: floor, wall, drawers, the EYE's shelf, stairs, the door up there, the cat, the toaster", player -> {
            Level room = player.level();
            return room.getBlockState(new BlockPos(0, 0, 0)).is(NeighborsBlocks.FLOOR.get())
                    && room.getBlockState(new BlockPos(0, 5, NeighborsRoom.WALL_Z)).is(NeighborsBlocks.WALL.get())
                    && room.getBlockState(new BlockPos(-10, 1, NeighborsRoom.COUNTER_Z)).is(NeighborsBlocks.DRAWER.get())
                    && room.getBlockState(NeighborsRoom.CUBBY).is(NeighborsBlocks.CUBBY.get())
                    && room.getBlockState(new BlockPos(9, 7, NeighborsRoom.STAIRS_TOP)).is(NeighborsBlocks.STEP.get())
                    && room.getBlockState(new BlockPos(9, 8, NeighborsRoom.WALL_Z)).is(WhiteSpaceBlocks.object(WhiteSpaceObject.NR_TOP_DOOR))
                    && room.getBlockState(new BlockPos(2, 8, NeighborsRoom.WALL_Z)).is(WhiteSpaceBlocks.object(WhiteSpaceObject.NR_CAT))
                    && room.getBlockState(new BlockPos(-2, 2, NeighborsRoom.COUNTER_Z)).is(WhiteSpaceBlocks.object(WhiteSpaceObject.NR_TOASTER));
        });
        step(40, () -> check("NEIGHBOR'S ROOM's music plays", mc.getMusicManager().isPlayingMusic(WhiteSpaceClient.NEIGHBORS_MUSIC)));
        step(1, () -> screenshot("omoritest_neighbors_room.png"));
        // The big yellow cat's eyes follow whoever looks at it: left, straight, right.
        BlockPos cat = new BlockPos(2, 8, NeighborsRoom.WALL_Z);
        step(1, () -> check("the cat's eyes follow: to its left, ahead, to its right",
                WhiteSpaceObjectRenderer.catEyesFrame(cat, Direction.SOUTH, new Vec3(-12, 2, 4)) < 6
                        && WhiteSpaceObjectRenderer.catEyesFrame(cat, Direction.SOUTH, new Vec3(2.5, 2, 6)) == 6
                        && WhiteSpaceObjectRenderer.catEyesFrame(cat, Direction.SOUTH, new Vec3(12, 2, 4)) > 6));
        commands(1, "tp @s -11.5 1 5.5 -150 -20");
        step(3, () -> screenshot("omoritest_neighbors_cat_left.png"));
        commands(1, "tp @s 12.5 1 5.5 150 -20");
        step(3, () -> screenshot("omoritest_neighbors_cat_right.png"));
        commands(1, "tp @s -9.5 1 2.5 -135 15");
        step(3, () -> screenshot("omoritest_neighbors_corner.png"));
        // The drawers along the wall are storage (27 slots each, kept).
        BlockPos drawer = new BlockPos(-10, 1, NeighborsRoom.COUNTER_Z);
        commands(1, "tp @s -9.5 1 -5.5 180 30");
        serverCheck(2, "a drawer opens: a chest's 27 slots", player -> {
            useAt(player, drawer);
            return player.containerMenu instanceof ChestMenu menu && menu.getContainer() instanceof DrawerBlockEntity;
        });
        step(3, () -> screenshot("omoritest_neighbors_drawer.png"));
        serverCheck(1, "...something put in it stays in it", player -> {
            player.containerMenu.getSlot(0).set(new ItemStack(Items.APPLE, 3));
            player.closeContainer();
            return player.level().getBlockEntity(drawer) instanceof DrawerBlockEntity box && box.getItem(0).is(Items.APPLE)
                    && box.getItem(0).getCount() == 3;
        });
        serverCheck(1, "the EYE's shelf", player -> {
            useAt(player, NeighborsRoom.CUBBY);
            return true;
        });
        step(2, () -> check("\"An eye stares at you from inside the shelf.\"", lineIs("neighbors.omori.eye")));
        useNeighbors(WhiteSpaceObject.NR_TV);
        step(2, () -> check("the TV: \"There's a movie on TV.\"", lineIs("neighbors.omori.tv")));
        // The toaster: YES, and its TOAST.
        BlockPos toaster = new BlockPos(-2, 2, NeighborsRoom.COUNTER_Z);
        commands(1, "tp @s -1.5 1 -5.5 180 25");
        useNeighbors(WhiteSpaceObject.NR_TOASTER);
        step(6, () -> check("\"Would you like to make toast?\" YES / NO", sceneLineIs("neighbors.omori.toast") && scene().choices().size() == 2));
        step(1, () -> scene().choose(0));
        serverCheck(5, "YES: the toaster has its TOAST", player -> player.level().getBlockState(toaster).getValue(WhiteSpaceObjectBlock.USED));
        step(30, () -> screenshot("omoritest_neighbors_toast.png"));
        useNeighbors(WhiteSpaceObject.NR_TOASTER);
        step(2, () -> check("then: \"You made TOAST.\"", lineIs("neighbors.omori.toast_made")));
        // SNAKE's allowance: 50 CLAMS once a day.
        int[] clams = {0};
        serverCheck(1, "CLAMS before", player -> {
            clams[0] = ClamsUtil.get(player);
            return true;
        });
        useNeighbors(WhiteSpaceObject.NR_SNAKE);
        serverCheck(2, "SNAKE gives the allowance: 50 CLAMS", player -> ClamsUtil.get(player) == clams[0] + 50);
        step(2, () -> check("\"Going out, OMORI? Here is your allowance for today.\"", lineIs("neighbors.omori.snake.allowance")));
        useNeighbors(WhiteSpaceObject.NR_SNAKE);
        serverCheck(2, "...only once a day", player -> ClamsUtil.get(player) == clams[0] + 50);
        step(2, () -> check("\"Waiting for something to happen?\"", lineIs("neighbors.omori.snake.waiting")));
        // The CAT HOLE is a window in the floor.
        serverCheck(1, "the CAT HOLE: a window in the floor", player -> player.level().getBlockState(NeighborsRoom.CAT_HOLE)
                .is(NeighborsBlocks.WINDOW.get()));
        commands(1, "tp @s 9.0 1 6.5 180 60");
        step(3, () -> screenshot("omoritest_neighbors_cat_hole.png"));
        // The stairs, SNAKE on them, their posts; the TENTACLE.
        commands(1, "tp @s 4.5 1 4.5 -150 -5");
        step(3, () -> screenshot("omoritest_neighbors_stairs.png"));
        commands(1, "tp @s -9.5 2 8.5 25 25");
        step(3, () -> screenshot("omoritest_neighbors_tentacle.png"));
        // WHITE SPACE's door at the bottom: the keyhole (SOMETHING, then locked), and back to WHITE SPACE.
        commands(1, "tp @s 1.0 1 11.0 0 0");
        step(3, () -> screenshot("omoritest_neighbors_exit_door.png"));
        serverCheck(1, "(its keyhole one of the choices this time: all of it, bs_doors.keyhole)", player -> {
            com.omori.omorimod.neighbors.NeighborsStory.unlock(player);
            com.omori.omorimod.neighbors.NeighborsStory.keyholeForTests = true;
            return true;
        });
        useNeighbors(WhiteSpaceObject.NR_EXIT_DOOR);
        until(100, "WHITE SPACE's door: back, the keyhole, nothing", () -> scene() != null && scene().choices().size() == 3);
        // At OMORI's speed: wait 20, the video (68 frames), black, 60, the door unlocks, 60, the room (~4.3 s).
        until(200, "LOOK INTO THE KEYHOLE: straight to SOMETHING behind the door", () -> {
            SceneScreen.speed = 1;
            if (scene() != null && scene().choices().size() == 3) {
                // (Heard once all of its question is there.)
                scene().choose(1);
            }
            return scene() != null && scene().scene() == Scene.KEYHOLE && scene().showsPicture();
        });
        step(1, () -> screenshot("omoritest_neighbors_keyhole.png"));
        until(200, "...then the room again", () -> mc.screen == null);
        step(1, () -> SceneScreen.speed = 10);
        useNeighbors(WhiteSpaceObject.NR_EXIT_DOOR);
        until(40, "again within 5 minutes: \"The door is locked.\", nothing asked", () -> mc.screen == null && lineIs("neighbors.omori.locked"));
        serverCheck(1, "(5 minutes later)", player -> {
            com.omori.omorimod.neighbors.NeighborsStory.unlock(player);
            com.omori.omorimod.neighbors.NeighborsStory.keyholeForTests = null;
            return !WhiteSpace.isIn(player.level());
        });
        useNeighbors(WhiteSpaceObject.NR_EXIT_DOOR);
        until(100, "\"Do you want to go back to WHITE SPACE?\"", () -> {
            if (scene() != null && scene().choices().size() == 2 && !sceneLineIs("neighbors.omori.back_to_white_space")) {
                scene().choose(0);
            }
            return sceneLineIs("neighbors.omori.back_to_white_space");
        });
        until(100, "(YES)", () -> {
            if (scene() != null) {
                scene().choose(0);
            }
            return scene() == null;
        });
        serverUntil(100, "YES: in WHITE SPACE, in front of the door", player -> WhiteSpace.isIn(player.level())
                && player.position().distanceTo(Vec3.atBottomCenterOf(WhiteSpace.ROOM.get(WhiteSpaceObject.WHITE_DOOR).pos()).add(0, 0, 2)) < 0.1);
        step(10, () -> check("...without the arrival", !(mc.screen instanceof WhiteSpaceIntroScreen)));
        commands(1, "whitespace @s leave");
        serverCheck(20, "/whitespace leave: back where it was, the way back forgotten", player -> !WhiteSpace.isIn(player.level())
                && player.position().distanceTo(new Vec3(1000.5, -60, 1000.5)) < 0.1
                && !player.getData(ModAttachments.WHITE_SPACE_RETURN).known());
        commands(1, "whitespace @s");
        step(25, () -> check("the second time: the short arrival", mc.screen instanceof WhiteSpaceIntroScreen intro && !intro.first()));
        step(50, () -> check("...over without a camera pan", mc.screen == null && mc.getCameraEntity() == mc.player));
        commands(1, "whitespace @s leave", "class @s none", "whitespace @s");
        step(30, () -> check("not omori: no arrival, its own colors", WhiteSpaceClient.inWhiteSpace()
                && !(mc.screen instanceof WhiteSpaceIntroScreen) && !mc.player.getSkin().texture().getPath().startsWith("textures/entity/omori")));
        commands(1, "whitespace @s leave", "class @s omori");
        step(20, () -> {
            WhiteSpaceIntroScreen.speed = 1;
            SceneScreen.speed = 1;
            selectSlot(0);
        });

        section("forest");
        // The Vast Forest: up NEIGHBOR'S ROOM's stairs and out at the stump; its maps in one piece where OMORI's screens
        // meet, each tree standing on its own; the fears (pushed back from NORTH COAST; only frightened by the spiders
        // on the way to the LOST FOREST), FOREST PLAYGROUND's mirror, and down the stump back to the room.
        commands(1, "class @s omori", "gamemode survival");
        // (Alone: "Mari?", back by her OMORI as it joined the game, went along with it, and past the web she is deleted, her
        // last words first (MariPyrefly, later than this section): her scene in the middle of this, OMORI's line about
        // drowning never said over it.)
        serverCheck(1, "(\"Mari?\" not along with it)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            if (mari != null && !mari.isPassenger()) {
                mari.setOwner(null);
                mari.setWaitingFor(null);
                mari.getNavigation().stop();
            }
            return mari == null || mari.owner() == null;
        });
        commands(1, "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        step(20, () -> SceneScreen.speed = 10);
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        HsWorld.Placement stump = HsWorld.placement(89);
        serverCheck(20, "the door up the stairs: out in front of the stump (map 89, tile 10, 15)", player -> Headspace.isIn(player.level())
                && Headspace.mapAt(player.getX(), player.getZ()) == 89
                && Math.abs(Headspace.tileX(89, player.getX()) - 10.5) < 0.3 && Math.abs(Headspace.tileY(89, player.getZ()) - 15.5) < 0.3);
        serverCheck(1, "the map is built: floor, the stump solid, the forest walled", player -> {
            var level = player.level();
            return level.getBlockState(new BlockPos(stump.blockX(10), 0, stump.blockZ(15))).getBlock() instanceof com.omori.omorimod.headspace.HsBlock
                    && !level.getBlockState(new BlockPos(stump.blockX(10), 1, stump.blockZ(14))).isAir()
                    && !level.getBlockState(new BlockPos(stump.blockX(0), 1, stump.blockZ(0))).isAir()
                    && level.getBlockState(new BlockPos(stump.blockX(10), 1, stump.blockZ(15))).isAir();
        });
        serverCheck(1, "in one piece: the stump meets PYREFLY FOREST, NORTH COAST, the playground and the way to OTHERWORLD",
                player -> HsWorld.seam(89, 152) && HsWorld.seam(89, 90) && HsWorld.seam(89, 92) && HsWorld.seam(89, 117));
        step(40, () -> screenshot("omoritest_forest_stump_arrival.png"));
        serverCheck(1, "the forest's edge stops players at the trees' trunks, deeper in it is solid", player -> {
            var level = player.level();
            int trunks = 0;
            for (int x = stump.blockX(0); x < stump.blockX(21); x++) {
                for (int z = stump.blockZ(0); z < stump.blockZ(30); z++) {
                    if (level.getBlockState(new BlockPos(x, 1, z)).is(com.omori.omorimod.headspace.HeadspaceBlocks.TRUNK.get())) trunks++;
                }
            }
            return trunks > 20 && !level.getBlockState(new BlockPos(stump.blockX(0), 1, stump.blockZ(0))).isAir();
        });
        commands(1, "gamemode spectator", forestTp(89, 10.5F, 15, 30, 180, 60));
        step(30, () -> screenshot("omoritest_forest_stump_above.png"));
        commands(1, forestTp(89, 10.5F, 30, 40, 180, 30));
        step(40, () -> screenshot("omoritest_forest_overview.png"));
        commands(1, forestTp(89, 10.5F, 23, 9, 180, 25));
        step(20, () -> screenshot("omoritest_forest_stump_angle.png"));
        commands(1, "gamemode survival", forestTp(89, 10.5F, 17.25F, 1, 180, 15));
        step(20, () -> screenshot("omoritest_forest_stump.png"));
        commands(1, forestTp(89, 10.5F, 20.25F, 1, 0, 35));
        step(20, () -> screenshot("omoritest_forest_stump_south.png"));
        // West: PYREFLY FOREST (map 152) is walked into; the spiders' fear on the way north (no push back).
        commands(1, forestTp(89, 2.5F, 14.5F, 1, 90, 0));
        step(30, () -> screenshot("omoritest_forest_west.png"));
        commands(1, forestTp(152, 54.5F, 5.5F, 1, 90, 0));
        serverCheck(20, "west of the stump: map 152", player -> Headspace.mapAt(player.getX(), player.getZ()) == 152);
        step(20, () -> screenshot("omoritest_forest_152.png"));
        // (Afraid of them, whatever the world it was copied from says.)
        commands(1, "fear @s spiders afraid", forestTp(152, 11.5F, 11.75F, 1, 180, 0));
        step(40, () -> check("the spiders: afraid", HeadspaceClient.fear() > 0.5F));
        step(1, () -> screenshot("omoritest_forest_fear_spiders.png"));
        // (Afraid, the web pushes back: web_ladder. Overcome, the way on is open.)
        commands(1, "fear @s spiders overcome", forestTp(152, 11.5F, 9.25F, 1, 180, 0));
        serverCheck(30, "...overcome: not pushed back (the way to the LOST FOREST)", player -> Headspace.tileY(152, player.getZ()) < 9.75F);
        commands(1, forestTp(152, 12.5F, 1.5F, 1, 180, 0));
        step(30, () -> screenshot("omoritest_forest_153.png"));
        // (OMORI says nothing of a fear within ten seconds of having said so of another, Headspace.afraid: the spiders' line was
        // said just now, and the one about drowning, looked for below, was never said so soon after it. Waited for here, not
        // at the water: standing there is being taken on.)
        step(150, () -> {
        });
        // NORTH COAST (map 90): drowning; at its fullest, no further (as against a wall) with OMORI's line.
        // (Afraid of it, whatever the world it was copied from says, as of the spiders above: no longer afraid, it goes into
        // the sea there and down into the DEEP WELL, deepwell/DeepWell, and that is what this check came to. As the world
        // had it, after.)
        boolean[] noFear = {false};
        serverCheck(1, "(whether it was afraid of drowning)", player -> {
            noFear[0] = Headspace.overcome(player, com.omori.omorimod.headspace.HsFear.Kind.DROWNING);
            return true;
        });
        commands(1, "fear @s drowning afraid", forestTp(90, 10.5F, 9, 1, 180, 0));
        serverCheck(40, "NORTH COAST: stopped before the water (no further than the fear at its fullest)", player -> Headspace.tileY(90, player.getZ()) > 9.25F
                && Headspace.isIn(player.level()) && !Headspace.overcome(player, com.omori.omorimod.headspace.HsFear.Kind.DROWNING));
        step(1, () -> check("\"You are afraid of drowning.\"", lineIs("headspace.omori.afraid.drowning")));
        step(1, () -> screenshot("omoritest_forest_fear_drowning.png"));
        // FOREST PLAYGROUND (map 92) and its mirror.
        HsWorld.Placement playground = HsWorld.placement(92);
        commands(1, forestTp(92, 20.5F, 29.5F, 1, 180, 0));
        // (Its fear of drowning as the world had it, now that it is away from the sea: no longer afraid in it, it dives.)
        step(1, () -> {
            if (noFear[0]) {
                command("fear @s drowning overcome");
            }
        });
        step(30, () -> screenshot("omoritest_forest_mirror.png"));
        serverCheck(1, "the mirror, from in front", player -> {
            useAt(player, new BlockPos(playground.blockX(20), 1, playground.blockZ(28)));
            return true;
        });
        step(6, () -> check("...shows OMORI", scene() != null && scene().scene() == Scene.MIRROR));
        step(60, () -> screenshot("omoritest_forest_mirror_view.png"));
        step(200, () -> {
            if (scene() != null) {
                scene().confirm();
            }
        });
        step(60, () -> check("...and over", mc.screen == null));
        commands(1, forestTp(92, 21.5F, 20, 1, 160, 10));
        step(20, () -> screenshot("omoritest_forest_playground.png"));
        // Raised ground: the playground's ledges, the stairs up to the ladder (map 117).
        commands(1, forestTp(92, 13.5F, 19, 1, 160, 15));
        step(30, () -> screenshot("omoritest_forest_picnic.png"));
        commands(1, forestTp(92, 23.5F, 24, 1, 180, 10));
        step(30, () -> screenshot("omoritest_forest_tetherball.png"));
        commands(1, forestTp(92, 22.5F, 13, 1, 180, 10));
        step(30, () -> screenshot("omoritest_forest_entrance.png"));
        serverCheck(1, "the playground's entrance stairs: flat (the way from the stump is clear)", player -> {
            HsWorld.Placement pg = HsWorld.placement(92);
            return player.level().getBlockState(new BlockPos(pg.blockX(22), 1, pg.blockZ(9))).isAir();
        });
        commands(1, forestTp(92, 17.5F, 14, 1, 180, 20));
        step(30, () -> screenshot("omoritest_forest_ledge.png"));
        commands(1, forestTp(117, 32.5F, 38, 1, 180, 5));
        step(40, () -> screenshot("omoritest_forest_stairs.png"));
        commands(1, "gamemode spectator", forestTp(117, 32.5F, 44, 14, 180, 30));
        step(30, () -> screenshot("omoritest_forest_plateau.png"));
        commands(1, forestTp(117, 6.5F, 40, 2, 180, 10));
        step(30, () -> screenshot("omoritest_forest_pinwheel.png"));
        commands(1, "gamemode survival");
        serverCheck(1, "the stairs up: half steps, the top two tiles up", player -> {
            HsWorld.Placement way = HsWorld.placement(117);
            return player.level().getBlockState(new BlockPos(way.blockX(32), 1, way.blockZ(34) + 1)).is(com.omori.omorimod.headspace.HeadspaceBlocks.STEP.get())
                    && !player.level().getBlockState(new BlockPos(way.blockX(32), 4, way.blockZ(30))).isAir();
        });
        // The LOST FOREST's way (map 161) and the LOST FOREST (162).
        commands(1, forestTp(161, 15, 15.5F, 1, -90, 10));
        step(80, () -> screenshot("omoritest_forest_161.png"));
        commands(1, forestTp(162, 14.5F, 25, 1, 180, 10));
        step(60, () -> screenshot("omoritest_forest_162.png"));
        // Down the stump: the room's stairs.
        commands(1, forestTp(89, 10.5F, 15.25F, 1, 180, 0));
        serverCheck(30, "into the stump: NEIGHBOR'S ROOM, on the stairs' top", player -> NeighborsRoom.isIn(player.level())
                && player.getZ() < -6);
        step(1, () -> SceneScreen.speed = 1);

        section("forest_sky");
        // The Vast Forest's sky going by (the user's, 2026-12-10: "que en el vast forest el cielo este animado como esta
        // tambien en el blackspace").
        commands(1, "class @s omori", "gamemode spectator", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        commands(20, forestTp(89, 10.5F, 27.5F, 12, 0, -25));
        float[] sky = new float[1];
        step(60, () -> {
            sky[0] = com.omori.omorimod.client.NeighborsRoomEffects.driftForTests();
            screenshot("omoritest_forest_sky_1.png");
        });
        step(100, () -> {
            float now = com.omori.omorimod.client.NeighborsRoomEffects.driftForTests();
            LOGGER.info("[OMORITEST] the sky's drift: {} then {}", sky[0], now);
            check("the Vast Forest's sky has gone by in five seconds", Math.abs(now - sky[0]) > 0.03F && Math.abs(now - sky[0]) < 0.2F);
            screenshot("omoritest_forest_sky_2.png");
        });
        commands(1, "gamemode survival");

        section("forest_spots");
        // Only the places being worked on: the playground's entrance (walked through), its ledges, its picnic and
        // bench, the stairs to OTHERWORLD, the stump.
        commands(1, "class @s omori", "gamemode survival", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        commands(20, forestTp(89, 10.5F, 27.5F, 1, 0, 20));
        step(30, () -> screenshot("omoritest_spot_entrance_north.png"));
        step(1, () -> mc.options.keyUp.setDown(true));
        step(60, () -> mc.options.keyUp.setDown(false));
        serverCheck(1, "walking south from the stump's path: into the playground", player -> {
            LOGGER.info("[OMORITEST] entrance walk ended at {}", player.position());
            return Headspace.mapAt(player.getX(), player.getZ()) == 92 && Headspace.tileY(92, player.getZ()) > 9;
        });
        step(1, () -> screenshot("omoritest_spot_entrance_in.png"));
        commands(1, forestTp(92, 22.5F, 13, 1, 180, 15));
        step(30, () -> screenshot("omoritest_spot_entrance_south.png"));
        commands(1, forestTp(92, 13.5F, 19, 1, 160, 15));
        step(30, () -> screenshot("omoritest_spot_picnic.png"));
        commands(1, forestTp(92, 14.5F, 16, 1, 150, 25));
        step(30, () -> screenshot("omoritest_spot_bench.png"));
        commands(1, forestTp(92, 9.5F, 24, 1, -120, 20));
        step(30, () -> screenshot("omoritest_spot_ledge.png"));
        commands(1, forestTp(92, 14, 23.5F, 1, 180, 15));
        step(30, () -> screenshot("omoritest_spot_bars.png"));
        commands(1, forestTp(92, 29.5F, 27.5F, 1, 160, 10));
        step(30, () -> screenshot("omoritest_spot_slide.png"));
        commands(1, forestTp(92, 25.5F, 20, 1, 180, 15));
        step(30, () -> screenshot("omoritest_spot_swing.png"));
        commands(1, "gamemode spectator", forestTp(92, 21, 24, 45, 0, 90));
        step(40, () -> screenshot("omoritest_spot_above.png"));
        commands(1, forestTp(117, 26, 40, 14, -140, 25));
        step(40, () -> screenshot("omoritest_spot_ladder_a.png"));
        commands(1, forestTp(117, 40, 24, 10, 120, 20));
        step(40, () -> screenshot("omoritest_spot_ladder_b.png"));
        commands(1, "gamemode survival");
        commands(1, forestTp(117, 32.5F, 36.5F, 1, 180, 20));
        step(30, () -> screenshot("omoritest_spot_landing.png"));
        commands(1, "execute in omori:vast_forest run tp @s 4117.5 1 57.7 0 10");
        step(10, () -> mc.options.keyUp.setDown(true));
        step(40, () -> mc.options.keyUp.setDown(false));
        serverCheck(1, "walking south past 4117.5, 57.7 (the corridor to the playground): nothing in the way", player -> {
            LOGGER.info("[OMORITEST] walked to {}", player.position());
            for (int z = 56; z <= 61; z++) {
                StringBuilder sb = new StringBuilder();
                for (int x = 4112; x <= 4121; x++) {
                    var s = player.level().getBlockState(new BlockPos(x, 1, z));
                    sb.append(s.isAir() ? "." : s.getBlock().getDescriptionId().replace("block.omori.hs_", "")).append(s.getBlock() instanceof com.omori.omorimod.headspace.HsTrunkBlock ? s.getValues().values().toString() : "").append(" ");
                }
                LOGGER.info("[OMORITEST] z{} {}", z, sb);
            }
            return player.getZ() > 62;
        });
        commands(1, forestTp(117, 29.5F, 38, 1, 210, 15));
        step(40, () -> screenshot("omoritest_spot_stairs.png"));
        commands(1, forestTp(89, 10.5F, 17.25F, 1, 180, 15));
        step(30, () -> screenshot("omoritest_spot_stump.png"));

        section("basil_mound");
        // The mound before the OLD SHOE (map 96) in 3D (the user's, 2026-12-12: "en la seccion llamada basil ajustar el
        // diseño de la cueva para que parezca una interpretacion 3d adecuada a la de esta imagen"): a terrace with its
        // lilac face, the pink steps up into the dark under its trees, OMORI's own way into the OLD SHOE at their top.
        // (No command feedback in the chat over the views.)
        commands(1, "gamerule sendCommandFeedback false", "class @s omori", "gamemode spectator", "vastforest unlock all", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        commands(20, forestTp(96, 11, 73, 2.6F, 180, 5));
        // (Ten seconds more: the chat's lines gone from over the view.)
        step(OmoriTestMod.seenAfter(96, 11, 73) + 210, () -> screenshot("omoritest_basil_front.png"));
        commands(1, forestTp(96, 11, 70.5F, 2.6F, 180, 0));
        step(30, () -> screenshot("omoritest_basil_near.png"));
        commands(1, forestTp(96, 6, 69.5F, 2.6F, 240, 5));
        step(30, () -> screenshot("omoritest_basil_west.png"));
        commands(1, forestTp(96, 16, 69.5F, 2.6F, 120, 5));
        step(30, () -> screenshot("omoritest_basil_east.png"));
        commands(1, forestTp(96, 11, 59, 2.6F, 0, 5));
        step(30, () -> screenshot("omoritest_basil_behind.png"));
        commands(1, forestTp(96, 11, 66, 16, 180, 70));
        step(30, () -> screenshot("omoritest_basil_above.png"));
        commands(1, forestTp(96, 11, 68.2F, 3.4F, 180, 12));
        step(30, () -> screenshot("omoritest_basil_steps.png"));
        // The hill behind the terrace (the user's, the same day, on seeing a flat box: "puedes usar cubos mas pequeños con
        // tamaños variados para crear la estructura"): from the corners above, from either side low, from the crest.
        commands(1, forestTp(96, 5.5F, 61.5F, 6, -45, 25));
        step(30, () -> screenshot("omoritest_basil_hill_nw.png"));
        commands(1, forestTp(96, 16.5F, 61.5F, 6, 45, 25));
        step(30, () -> screenshot("omoritest_basil_hill_ne.png"));
        commands(1, forestTp(96, 5.5F, 65.5F, 1, -90, 5));
        step(30, () -> screenshot("omoritest_basil_hill_west_low.png"));
        commands(1, forestTp(96, 16.5F, 65.5F, 1, 90, 5));
        step(30, () -> screenshot("omoritest_basil_hill_east_low.png"));
        commands(1, forestTp(96, 11, 62, 8, 0, 35));
        step(30, () -> screenshot("omoritest_basil_hill_crest.png"));
        // (The user's two places of 2026-12-13: inside the way in looking at its west wall, where a flanking tree's
        // picture reached through; over the steps looking down at the way in, which stood out of the terrace as a box.)
        commands(1, forestTp(96, 11.6F, 65.9F, 2, 90, 5));
        step(30, () -> screenshot("omoritest_basil_inside_west.png"));
        // (The mouth: its first block lit, the dark sunk a block inside; the back slope from the north.)
        commands(1, forestTp(96, 11, 68.6F, 2.2F, 180, 8));
        step(30, () -> screenshot("omoritest_basil_mouth.png"));
        commands(1, forestTp(96, 11, 56, 3, 180, 15));
        step(30, () -> screenshot("omoritest_basil_back_slope.png"));
        commands(1, forestTp(96, 10.8F, 69.6F, 4.5F, 180, 38));
        step(30, () -> screenshot("omoritest_basil_over_steps.png"));
        serverCheck(1, "the way in's roof and walls are solid (hs_built), the steps open to the sky; the hill's crest solid up to its height and no further", player -> {
            HsWorld.Placement at = HsWorld.placement(96);
            var roof = player.level().getBlockState(new BlockPos(at.blockX(10), at.y() + 5, at.blockZ(65)));
            var wall = player.level().getBlockState(new BlockPos(at.blockX(10) - 1, at.y() + 3, at.blockZ(66)));
            var overSteps = player.level().getBlockState(new BlockPos(at.blockX(10), at.y() + 5, at.blockZ(67)));
            // (The crest: block column 21, 126, six blocks and a half: BUILT up to the seventh block, air over it.)
            var crest = player.level().getBlockState(new BlockPos(at.blockX(0) + 21, at.y() + 7, at.blockZ(0) + 126));
            var overCrest = player.level().getBlockState(new BlockPos(at.blockX(0) + 21, at.y() + 8, at.blockZ(0) + 126));
            // (The hill's slopes lie inside the engine's own walls over the terrace's solid cells (hs_wall, WALL_HEIGHT over the ground): only the crest stands out of them. The way in's room: air.)
            var room = player.level().getBlockState(new BlockPos(at.blockX(0) + 21, at.y() + 4, at.blockZ(0) + 131));
            // (The back slope, north of OMORI's terrace (rows 60..62): the hill's blocks, or the engine's wall over its shut cells; the ground before it free.)
            var slope = player.level().getBlockState(new BlockPos(at.blockX(0) + 21, at.y() + 2, at.blockZ(0) + 121));
            var beforeSlope = player.level().getBlockState(new BlockPos(at.blockX(0) + 21, at.y() + 1, at.blockZ(0) + 118));
            LOGGER.info("[OMORITEST] mound: back slope {} (row 121), before it {} (row 118)", slope, beforeSlope);
            LOGGER.info("[OMORITEST] mound: roof {}, wall {}, over the steps {}, crest {}, over it {}, room {}", roof, wall, overSteps, crest, overCrest, room);
            var built = com.omori.omorimod.headspace.HeadspaceBlocks.BUILT.get();
            return roof.is(built) && wall.is(built) && overSteps.isAir() && crest.is(built) && overCrest.isAir() && room.isAir() && !slope.isAir() && beforeSlope.isAir();
        });
        // Walked: from the path up the steps, into the dark, and through OMORI's way to the OLD SHOE (map 97).
        commands(1, "gamemode survival", forestTp(96, 11, 69.5F, 1, 180, 10));
        step(10, () -> mc.options.keyUp.setDown(true));
        step(22, () -> screenshot("omoritest_basil_climbing.png"));
        until(200, "walking north up the steps: into the OLD SHOE (map 97)", () -> Headspace.mapAt(mc.player.getX(), mc.player.getZ()) == 97);
        step(1, () -> mc.options.keyUp.setDown(false));
        step(40, () -> screenshot("omoritest_basil_old_shoe.png"));
        commands(1, "gamerule sendCommandFeedback true");

        section("basil_cave");
        // The OLD SHOE's clearing (map 97) as the inside of the mound (the user's, 2026-12-12: "tambien debes hacer el
        // interior, se debe entender como una cueva asique dibujalo con una cupula de tierra con menos brillo y rayos de
        // luz en algunas partes con la salida de la cueva en oscuro desde dentro [...] y que el zapato ya no siga la
        // camara del jugador"): the dome of earth, OMORI's beams of light through holes in it and its pools of light
        // under them, the way out dark from inside, the shoe its own picture standing fixed, facing south (the user,
        // 2026-12-13: "el zapato dejalo como antes solo que no siga la camara del jugador").
        commands(1, "gamerule sendCommandFeedback false", "class @s omori", "gamemode spectator", "vastforest unlock all", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        commands(20, forestTp(97, 11.5F, 31, 1, 180, 0));
        step(OmoriTestMod.seenAfter(97, 11, 31) + 210, () -> screenshot("omoritest_cave_arrival.png"));
        commands(1, forestTp(97, 12, 18, 1, 180, 0));
        step(30, () -> screenshot("omoritest_cave_shoe_front.png"));
        commands(1, forestTp(97, 6, 11.5F, 1, -90, 0));
        step(30, () -> screenshot("omoritest_cave_shoe_west.png"));
        commands(1, forestTp(97, 19, 11.5F, 1, 90, 0));
        step(30, () -> screenshot("omoritest_cave_shoe_east.png"));
        commands(1, forestTp(97, 12, 5, 1, 0, 0));
        step(30, () -> screenshot("omoritest_cave_shoe_behind.png"));
        commands(1, forestTp(97, 11.5F, 13.2F, 1, 180, 5));
        step(30, () -> screenshot("omoritest_cave_door.png"));
        commands(1, forestTp(97, 12, 15.5F, 1, 180, -50));
        step(30, () -> screenshot("omoritest_cave_dome.png"));
        commands(1, forestTp(97, 8, 15, 1, 165, -10));
        step(30, () -> screenshot("omoritest_cave_beam.png"));
        commands(1, forestTp(97, 12, 24, 2, 180, 25));
        step(30, () -> screenshot("omoritest_cave_pools.png"));
        commands(1, forestTp(97, 11.5F, 25, 1, 0, 0));
        step(30, () -> screenshot("omoritest_cave_way_out.png"));
        commands(1, forestTp(97, 11.5F, 30.5F, 1, 0, 0));
        step(30, () -> screenshot("omoritest_cave_way_out_near.png"));
        commands(1, forestTp(97, 4, 4, 1, -45, -10));
        step(30, () -> screenshot("omoritest_cave_corner.png"));
        // (The plant pots and the jars at the shoe's foot, standing as things (BasilPlants); the flowers round them.)
        commands(1, forestTp(97, 11.8F, 14.8F, 1, 180, 12));
        step(30, () -> screenshot("omoritest_cave_pots.png"));
        commands(1, forestTp(97, 13.5F, 13.6F, 1, 180, 25));
        step(30, () -> screenshot("omoritest_cave_jars_near.png"));
        // (The second round of the house, 2026-12-13: the shoe's top from behind and above, where a flower of the ground
        // hung in its picture; the clearing's south edge from the user's own spot, where the tree nearest it stood.)
        commands(1, forestTp(97, 8.5F, 8.5F, 6, -45, 30));
        step(30, () -> screenshot("omoritest_cave_shoe_top.png"));
        commands(1, forestTp(97, 13.5F, 29.5F, 1, 0, 8));
        step(30, () -> screenshot("omoritest_cave_south_edge.png"));
        until(5, "the tree at the clearing's south edge (its picture at 417, 994) gone from the map's things", () -> {
            boolean tree = Headspace.map(97).things.stream().anyMatch(t -> t.left() == 417 && t.top() == 994);
            LOGGER.info("[OMORITEST] cave: the tree at 417,994 among the things: {}", tree);
            return !tree;
        });
        until(5, "the clearing's plant pots, jars and the flowers of OMORI's layer GROUND- III among the map's things (BasilPlants: 134 of style 14, 92 before)", () -> {
            long decor = Headspace.map(97).things.stream().filter(com.omori.omorimod.headspace.HsMap.Thing::decor).count();
            LOGGER.info("[OMORITEST] cave: {} things of style 14", decor);
            return decor >= 134;
        });
        serverCheck(1, "the dome's shell solid (hs_built), its south wall solid (the map's edge: hs_wall, or hs_built); the air under the dome free; the shoe's tiles in the way (the engine's trunk box over a thing's tile, hs_trunk, or hs_wall) but its door's tile, free", player -> {
            HsWorld.Placement at = HsWorld.placement(97);
            var shell = player.level().getBlockState(new BlockPos(at.blockX(0) + 24, at.y() + 18, at.blockZ(0) + 26));
            var under = player.level().getBlockState(new BlockPos(at.blockX(0) + 24, at.y() + 16, at.blockZ(0) + 26));
            var wall = player.level().getBlockState(new BlockPos(at.blockX(0) + 10, at.y() + 3, at.blockZ(0) + 65));
            // (The shoe's tile 12,11 (its toe), OMORI's own collision: in the way; its door's tile 11,11: free.)
            var shoe = player.level().getBlockState(new BlockPos(at.blockX(0) + 24, at.y() + 1, at.blockZ(0) + 22));
            var door = player.level().getBlockState(new BlockPos(at.blockX(0) + 22, at.y() + 1, at.blockZ(0) + 23));
            var doorEast = player.level().getBlockState(new BlockPos(at.blockX(0) + 23, at.y() + 1, at.blockZ(0) + 22));
            LOGGER.info("[OMORITEST] cave: shell {}, under it {}, south wall {}, shoe {}, door {} {}", shell, under, wall, shoe, door, doorEast);
            var built = com.omori.omorimod.headspace.HeadspaceBlocks.BUILT.get();
            var edge = com.omori.omorimod.headspace.HeadspaceBlocks.WALL.get();
            var trunk = com.omori.omorimod.headspace.HeadspaceBlocks.TRUNK.get();
            return shell.is(built) && under.isAir() && (wall.is(built) || wall.is(edge)) && (shoe.is(edge) || shoe.is(trunk)) && door.isAir() && doorEast.isAir();
        });
        // Walked: south down the path and out of the cave, into the mound's way in (map 96); north into the shoe's door,
        // into BASIL's house (map 98).
        commands(1, "gamemode survival", forestTp(97, 11.5F, 29.5F, 1, 0, 10));
        step(10, () -> mc.options.keyUp.setDown(true));
        until(200, "walking south out of the cave: the mound's way in (map 96)", () -> Headspace.mapAt(mc.player.getX(), mc.player.getZ()) == 96);
        step(1, () -> mc.options.keyUp.setDown(false));
        step(40, () -> screenshot("omoritest_cave_out.png"));
        commands(1, forestTp(97, 11.5F, 13.5F, 1, 180, 10));
        step(10, () -> mc.options.keyUp.setDown(true));
        step(12, () -> screenshot("omoritest_cave_door_walking.png"));
        until(200, "walking north into the shoe's door: BASIL's house (map 98)", () -> Headspace.mapAt(mc.player.getX(), mc.player.getZ()) == 98);
        step(1, () -> mc.options.keyUp.setDown(false));
        step(40, () -> screenshot("omoritest_cave_basil_house.png"));
        commands(1, "gamerule sendCommandFeedback true");

        section("cave_beams");
        // The beams of light inside the clearing's cave from high up and from the ground (the user's screenshot of
        // 2026-12-13, taken from high inside the dome: "faltan los rayos de luz por dentro de la cueva en algunas partes").
        commands(20, forestTp(97, 5, 9, 9, -50, 35));
        step(OmoriTestMod.seenAfter(97, 5, 9) + 210, () -> screenshot("omoritest_cave_beams_nw.png"));
        commands(1, forestTp(97, 19, 9, 9, 50, 35));
        step(30, () -> screenshot("omoritest_cave_beams_ne.png"));
        commands(1, forestTp(97, 12, 22, 11, 180, 45));
        step(30, () -> screenshot("omoritest_cave_beams_s.png"));
        commands(1, forestTp(97, 12, 6, 11, 0, 45));
        step(30, () -> screenshot("omoritest_cave_beams_n.png"));
        commands(1, forestTp(97, 6, 20, 1, -135, 0));
        step(30, () -> screenshot("omoritest_cave_beams_low.png"));
        commands(1, forestTp(97, 18, 20, 1, 135, 0));
        step(30, () -> screenshot("omoritest_cave_beams_low_e.png"));

        section("basil_house");
        // BASIL's house, the OLD SHOE's inside (map 98), as a 3D room (the user, 2026-12-13: "el interior de el zapato
        // sera solo esa habitacion debes entenderlo como una habitacion en 3d con sus paredes y su techo que sera como el
        // suelo, debes interpretar los patrones y hacer modelos 3d de los objetos segun su complegidad por ejemplo la
        // mesa y la silla seran mas elavorados ya que tendran profundida no como las plantas"): its walls and its
        // ceiling of the floor's boards, the furniture with its depth (BasilHouse), the plants the map's standing things,
        // the stove's fire alive (the map's moving tiles on the model: HsBuilt.moving), the way out south of the mat.
        commands(1, "gamerule sendCommandFeedback false", "class @s omori", "gamemode spectator", "vastforest unlock all", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        // In by the shoe's door, walking (map 97 to 98), as a player comes: the room from its mat.
        commands(20, forestTp(97, 11.5F, 13.5F, 1, 180, 5));
        step(OmoriTestMod.seenAfter(97, 11, 13) + 60, () -> screenshot("omoritest_house_before_the_door.png"));
        commands(1, "gamemode survival");
        step(10, () -> mc.options.keyUp.setDown(true));
        until(200, "walking north into the shoe's door: BASIL's house (map 98)", () -> Headspace.mapAt(mc.player.getX(), mc.player.getZ()) == 98);
        step(1, () -> mc.options.keyUp.setDown(false));
        step(OmoriTestMod.seenAfter(98, 10, 12) + 60, () -> screenshot("omoritest_house_arrival.png"));
        commands(1, "gamemode spectator", forestTp(98, 10.5F, 12.7F, 1, 180, 0));
        step(40, () -> screenshot("omoritest_house_from_the_mat.png"));
        commands(1, forestTp(98, 10.5F, 10.5F, 1, 180, 2));
        step(30, () -> screenshot("omoritest_house_north.png"));
        commands(1, forestTp(98, 9.25F, 9.5F, 1, 150, 2));
        step(30, () -> screenshot("omoritest_house_stove_bookshelf.png"));
        commands(1, forestTp(98, 12, 9.5F, 1, -150, 2));
        step(30, () -> screenshot("omoritest_house_dresser_bed.png"));
        commands(1, forestTp(98, 9.5F, 7.75F, 1, 180, -8));
        step(30, () -> screenshot("omoritest_house_shelves_window.png"));
        commands(1, forestTp(98, 7.5F, 8, 1, 180, 0));
        step(30, () -> screenshot("omoritest_house_bookshelf_near.png"));
        commands(1, forestTp(98, 9, 7.6F, 1, 180, 5));
        // (The fire alive: the upper tile's flames (layer 1 of kind 0) at their third frame, then at their first: two
        // shots that cannot show the same picture.)
        step(30, () -> {});
        until(40, "the stove's fire at its third frame", () -> {
            int[] s = com.omori.omorimod.client.HeadspaceWater.showingForTests(98, 0);
            return s != null && s.length > 1 && s[1] == 2;
        });
        step(1, () -> screenshot("omoritest_house_fire_near.png"));
        until(40, "the stove's fire at its first frame (another picture than the shot before)", () -> {
            int[] s = com.omori.omorimod.client.HeadspaceWater.showingForTests(98, 0);
            return s != null && s.length > 1 && s[1] == 0;
        });
        step(1, () -> screenshot("omoritest_house_fire_later.png"));
        commands(1, forestTp(98, 11.75F, 11.25F, 1, -145, 12));
        step(30, () -> screenshot("omoritest_house_desk_chair.png"));
        commands(1, forestTp(98, 12.5F, 10.25F, 1, -110, 0));
        step(30, () -> screenshot("omoritest_house_chair_west.png"));
        commands(1, forestTp(98, 13.5F, 8.5F, 1, 180, -30));
        step(30, () -> screenshot("omoritest_house_hanging_pot.png"));
        commands(1, forestTp(98, 8, 9, 1, 45, 3));
        step(30, () -> screenshot("omoritest_house_sw_corner.png"));
        commands(1, forestTp(98, 13, 9, 1, -45, 3));
        step(30, () -> screenshot("omoritest_house_se_corner.png"));
        commands(1, forestTp(98, 6.75F, 7.75F, 1, -160, 2));
        step(30, () -> screenshot("omoritest_house_nw_corner.png"));
        commands(1, forestTp(98, 14.25F, 7.75F, 1, 160, 2));
        step(30, () -> screenshot("omoritest_house_ne_corner.png"));
        // (The second round, 2026-12-13, from the user's own places: the stove's hood and pipe from the side, the bed
        // from over it, the hanging pot's strings, the chair's back from the east and from behind, the candle on the
        // cloth, the big plant by the east wall from low.)
        commands(1, forestTp(98, 10.25F, 7.5F, 1, 140, -5));
        step(30, () -> screenshot("omoritest_house_stove_side.png"));
        commands(1, forestTp(98, 13.5F, 7.8F, 1.5F, 180, 40));
        step(30, () -> screenshot("omoritest_house_bed_over.png"));
        commands(1, forestTp(98, 13.5F, 7.5F, 1, 180, -25));
        step(30, () -> screenshot("omoritest_house_strings.png"));
        commands(1, forestTp(98, 14.95F, 10.35F, 1, 100, 5));
        step(30, () -> screenshot("omoritest_house_chair_east.png"));
        commands(1, forestTp(98, 14.95F, 9, 1, 40, 10));
        step(30, () -> screenshot("omoritest_house_chair_back.png"));
        commands(1, forestTp(98, 13.5F, 10.75F, 1, 180, 35));
        step(30, () -> screenshot("omoritest_house_candle.png"));
        // The third round (2026-12-13): the candle a thing a pixel thick turning to whoever looks, the cloth whole and
        // symmetric under it; the chair as the first round's, its back in the seat's picture; the lamp cut alone.
        commands(1, forestTp(98, 13.5F, 10.4F, 1, 180, 20));
        step(30, () -> screenshot("omoritest_house_candle_near.png"));
        commands(1, forestTp(98, 14.9F, 10.5F, 1, 130, 15));
        step(30, () -> screenshot("omoritest_house_candle_side.png"));
        commands(1, forestTp(98, 14.5F, 10.8F, 1, 180, 15));
        step(30, () -> screenshot("omoritest_house_chair.png"));
        commands(1, forestTp(98, 13.7F, 8.8F, 1, -40, 25));
        step(30, () -> screenshot("omoritest_house_chair_back.png"));
        commands(1, forestTp(98, 15, 10.3F, 1, 125, 20));
        step(30, () -> screenshot("omoritest_house_chair_se.png"));
        // (The room's inside begins at the north wall's face, tile 6: a camera at tile 5 is behind the wall.)
        commands(1, forestTp(98, 12.5F, 7.8F, 1, 180, 15));
        step(30, () -> screenshot("omoritest_house_lamp.png"));
        // The fourth round (2026-12-13): the floor's things one a pot, a candle or a jar, none turning into a wall.
        commands(1, forestTp(98, 8.5F, 10.5F, 1, 135, 10));
        step(30, () -> screenshot("omoritest_house_plants_wall.png"));
        commands(1, forestTp(98, 11.5F, 10.5F, 1, -135, 10));
        step(30, () -> screenshot("omoritest_house_plants_east.png"));
        // The fifth round (2026-12-14): the desk's candle a thing like the floor's (style 14, the four px of thickness,
        // turning to whoever looks: "que sean todas modelos 2d con profundidad [...] y que sigan la camara del jugador"),
        // standing on the desk's tile 13,9, its ground raised 9 px for it; no thing a pixel thick any more.
        until(5, "the desk's candle a thing of style 14 at 428,293 (7x13, the floor candles' picture), none thin, the desk's tile 13,9 raised 9 px", () -> Headspace.map(98).things.stream()
                .anyMatch(t -> t.decor() && t.left() == 428 && t.top() == 293 && t.w() == 7 && t.h() == 13)
                && Headspace.map(98).things.stream().noneMatch(com.omori.omorimod.headspace.HsMap.Thing::table) && Math.abs(Headspace.map(98).raised(13, 9) - 9 / 16F) < 1e-4F);
        serverCheck(1, "only air over tile 10,8 (the user's ghost collision at 69652.62 1.00 18.30: BASIL_SOMETHING, a talk event, had been read as a way to map 148 and sealed)", player -> {
            HsWorld.Placement at = HsWorld.placement(98);
            boolean air = true;
            for (int dy = 1; dy <= 3; dy++) {
                for (int dx = 0; dx < 2; dx++) {
                    for (int dz = 0; dz < 2; dz++) {
                        air &= player.level().getBlockState(new BlockPos(at.blockX(10) + dx, at.y() + dy, at.blockZ(8) + dz)).isAir();
                    }
                }
            }
            boolean noWay = Headspace.map(98).transfers.stream().noneMatch(t -> t.map() == 148);
            LOGGER.info("[OMORITEST] house: tile 10,8 all air {}, no way to map 148 {}", air, noWay);
            return air && noWay;
        });
        commands(1, forestTp(98, 13.2F, 8.6F, 1, -140, -10));
        step(30, () -> screenshot("omoritest_house_big_plant.png"));
        until(5, "the plants turn to whoever looks (things of style 14 not fixed: HsMap.Thing.fixed)", () -> Headspace.map(98).things.stream()
                .filter(com.omori.omorimod.headspace.HsMap.Thing::decor).noneMatch(com.omori.omorimod.headspace.HsMap.Thing::fixed));
        commands(1, forestTp(98, 10.5F, 8.75F, 1, 0, 3));
        step(30, () -> screenshot("omoritest_house_door_inside.png"));
        commands(1, forestTp(98, 10.5F, 12.25F, 3, 180, 25));
        step(30, () -> screenshot("omoritest_house_from_high.png"));
        commands(1, forestTp(98, 10.5F, 10, 1, 180, -60));
        step(30, () -> screenshot("omoritest_house_ceiling.png"));
        until(5, "the room's plants among the map's things (15 of style 14); its model with the stove's two faces of the map's moving tiles (the fire alive)", () -> {
            long decor = Headspace.map(98).things.stream().filter(com.omori.omorimod.headspace.HsMap.Thing::decor).count();
            var model = com.omori.omorimod.headspace.HsBuilt.of(98);
            LOGGER.info("[OMORITEST] house: {} things of style 14; model {} quads, {} moving {}", decor, model == null ? -1 : model.quads.length / com.omori.omorimod.headspace.HsBuilt.QUAD,
                    model == null ? -1 : model.movingKinds.length, model == null ? "" : java.util.Arrays.toString(model.movingKinds));
            return decor >= 15 && model != null && model.movingKinds.length == 2;
        });
        serverCheck(1, "the ceiling's slab and the north wall solid (hs_built); the room's air free; the bed, the desk and the chair solid (the model's own); the mat's tongue and the door's tile free (one walks into the passage), its lintel solid; every plant's pot solid where it stands", player -> {
            HsWorld.Placement at = HsWorld.placement(98);
            var ceiling = player.level().getBlockState(new BlockPos(at.blockX(0) + 21, at.y() + 5, at.blockZ(0) + 19));
            var wall = player.level().getBlockState(new BlockPos(at.blockX(0) + 21, at.y() + 2, at.blockZ(0) + 11));
            var air = player.level().getBlockState(new BlockPos(at.blockX(0) + 21, at.y() + 2, at.blockZ(0) + 19));
            var bed = player.level().getBlockState(new BlockPos(at.blockX(0) + 27, at.y() + 1, at.blockZ(0) + 13));
            var tongue = player.level().getBlockState(new BlockPos(at.blockX(0) + 21, at.y() + 1, at.blockZ(0) + 25));
            var door = player.level().getBlockState(new BlockPos(at.blockX(0) + 21, at.y() + 1, at.blockZ(0) + 27));
            var lintel = player.level().getBlockState(new BlockPos(at.blockX(0) + 21, at.y() + 4, at.blockZ(0) + 26));
            var desk = player.level().getBlockState(new BlockPos(at.blockX(0) + 27, at.y() + 1, at.blockZ(0) + 19));
            var chair = player.level().getBlockState(new BlockPos(at.blockX(0) + 29, at.y() + 1, at.blockZ(0) + 19));
            var built = com.omori.omorimod.headspace.HeadspaceBlocks.BUILT.get();
            int pots = 0, potsOpen = 0;
            for (var thing : Headspace.map(98).things) {
                if (!thing.decor()) continue;
                pots++;
                var pot = player.level().getBlockState(new BlockPos(at.blockX(0) + Math.floorDiv(thing.left() + thing.w() / 2, 16), at.y() + 1, at.blockZ(0) + Math.floorDiv(thing.planeZ() + 1, 16)));
                potsOpen += pot.is(built) ? 0 : 1;
            }
            LOGGER.info("[OMORITEST] house: ceiling {}, north wall {}, air {}, bed {}, tongue {}, door {}, lintel {}, desk {}, chair {}, {} of {} pots not solid", ceiling, wall, air, bed, tongue, door, lintel, desk, chair, potsOpen, pots);
            return ceiling.is(built) && wall.is(built) && air.isAir() && bed.is(built) && tongue.isAir() && door.isAir() && lintel.is(built) && desk.is(built) && chair.is(built) && pots >= 15 && potsOpen == 0;
        });
        // Walked: south from the mat into the door, out to the clearing (map 97).
        commands(1, "gamemode survival", forestTp(98, 10.5F, 12.3F, 1, 0, 10));
        step(10, () -> mc.options.keyUp.setDown(true));
        until(200, "walking south from the mat into the door: the OLD SHOE's clearing (map 97)", () -> Headspace.mapAt(mc.player.getX(), mc.player.getZ()) == 97);
        step(1, () -> mc.options.keyUp.setDown(false));
        step(40, () -> screenshot("omoritest_house_out.png"));
        commands(1, "gamerule sendCommandFeedback true");

        section("flat_decor");
        // The grass and flowers still lying flat in the hand-painted grounds, stood up (tools/headspace/FlatDecor; the
        // user, 2026-12-13: "las flores y plantas [...] hay algunos que aun siguen siendo parte del suelo asique quedan por
        // convertirlos a 3d"); the picnic blanket's unseen block gone (map 96's "Mari" event was read as a way to map 87,
        // which the mod doesn't have, so its tile was sealed: "hay una colosion invisible bajo la cordenada [...] 4120.53
        // 4.00 346.82"); ABBI's pool by the station where the user put it ("el tentaculo [...] deberia estar en [...]
        // 3930.39 1.00 48.03").
        commands(1, "gamerule sendCommandFeedback false", "class @s omori", "gamemode spectator", "vastforest unlock all", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        // Map 99 (the ladder to OTHERWORLD) from above, as the user's screenshot, then its three flowers close.
        commands(20, forestTp(99, 16, 24, 9, 180, 35));
        step(OmoriTestMod.seenAfter(99, 16, 24) + 210, () -> screenshot("omoritest_flat_99_above.png"));
        commands(1, forestTp(99, 22.5F, 18, 1, 180, 15));
        step(30, () -> screenshot("omoritest_flat_99_flowers.png"));
        // (The second round, 2026-12-13: the first had stood up 433 pictures of several flowers or tufts each, most over
        // things standing there already: "se estan tomando 3 flores como 1 solo sprite [...] se han rehecho todos los
        // modelos 3d de nuevo y estan ahora sobrepuestos con los que ya existian". Now one thing a flower or a tuft, each
        // on its own foot, none twice: FlatDecor split, then write over the ground with the standing ones painted out.)
        until(5, "map 99: 499 things of style 14 (56 of several flowers split into 137, 9 flat ones stood up), no two at one left/top, its ground's flat copies painted out",
                () -> decorApart(99) == 499 && com.omori.omorimod.client.HeadspaceGrounds.erased(99) > 0);
        // Map 105 (the station): the flowers by the lamp, and ABBI's TENTACLE now beside them.
        commands(1, forestTp(105, 11.5F, 22, 1, 180, 10));
        step(OmoriTestMod.seenAfter(105, 11, 22) + 60, () -> screenshot("omoritest_flat_105_flowers.png"));
        commands(1, forestTp(105, 13.5F, 35.5F, 1, 180, 10));
        step(30, () -> screenshot("omoritest_flat_105_tentacle.png"));
        until(5, "map 105: 202 things of style 14 (25 split into 69, 10 stood up), no two at one left/top, its ground painted out",
                () -> decorApart(105) == 202 && com.omori.omorimod.client.HeadspaceGrounds.erased(105) > 0);
        serverCheck(1, "ABBI's TENTACLE at map 105's tile 13,32 (the user's spot), none at 17,16", player -> {
            HsWorld.Placement at = HsWorld.placement(105);
            var tentacle = com.omori.omorimod.whitespace.WhiteSpaceBlocks.object(WhiteSpaceObject.NR_TENTACLE);
            return player.level().getBlockState(new BlockPos(at.blockX(13), at.y() + 1, at.blockZ(32))).is(tentacle)
                    && !player.level().getBlockState(new BlockPos(at.blockX(17), at.y() + 1, at.blockZ(16))).is(tentacle);
        });
        // Maps 103, 95, 92, 100, 102, 104: three flowers that lay flat, each seen from before it.
        commands(1, forestTp(103, 16.5F, 21, 7, 180, 45));
        step(OmoriTestMod.seenAfter(103, 16, 21) + 60, () -> screenshot("omoritest_flat_103.png"));
        commands(1, forestTp(95, 13.5F, 27, 1, 180, 15));
        step(OmoriTestMod.seenAfter(95, 13, 27) + 60, () -> screenshot("omoritest_flat_95.png"));
        commands(1, forestTp(92, 17.5F, 15, 1, 180, 15));
        step(OmoriTestMod.seenAfter(92, 17, 15) + 60, () -> screenshot("omoritest_flat_92.png"));
        commands(1, forestTp(100, 18.5F, 19, 1, 180, 15));
        step(OmoriTestMod.seenAfter(100, 18, 19) + 60, () -> screenshot("omoritest_flat_100.png"));
        commands(1, forestTp(102, 20.5F, 9, 1, 180, 15));
        step(OmoriTestMod.seenAfter(102, 20, 9) + 60, () -> screenshot("omoritest_flat_102.png"));
        commands(1, forestTp(104, 6.5F, 11, 1, 180, 15));
        step(OmoriTestMod.seenAfter(104, 6, 11) + 60, () -> screenshot("omoritest_flat_104.png"));
        until(5, "the ten maps' things as written: 711, 1881, 1038, 1799, 495, 181, 2273, 174, 649, 636",
                () -> Headspace.map(92).things.size() == 711 && Headspace.map(95).things.size() == 1881 && Headspace.map(96).things.size() == 1038
                        && Headspace.map(99).things.size() == 1799 && Headspace.map(100).things.size() == 495 && Headspace.map(102).things.size() == 181
                        && Headspace.map(103).things.size() == 2273 && Headspace.map(104).things.size() == 174 && Headspace.map(105).things.size() == 649
                        && Headspace.map(117).things.size() == 636);
        // Map 96: MARI's picnic blanket, nothing unseen on it, walked across.
        commands(1, forestTp(96, 11.5F, 22, 1, 0, 25));
        step(OmoriTestMod.seenAfter(96, 11, 22) + 60, () -> screenshot("omoritest_flat_96_picnic.png"));
        until(5, "map 96: no way to map 87", () -> Headspace.map(96).transfers.stream().noneMatch(t -> t.map() == 87));
        serverCheck(1, "map 96: only air over the blanket's tile 11,24 (its sealed way gone)", player -> {
            HsWorld.Placement at = HsWorld.placement(96);
            for (int y = 2; y <= 4; y++) {
                for (int dx = 0; dx < 2; dx++) {
                    for (int dz = 0; dz < 2; dz++) {
                        if (!player.level().getBlockState(new BlockPos(at.blockX(11) + dx, at.y() + y, at.blockZ(24) + dz)).isAir()) {
                            return false;
                        }
                    }
                }
            }
            return true;
        });
        commands(1, "gamemode survival", forestTp(96, 11.5F, 22.5F, 1, 0, 0));
        step(10, () -> mc.options.keyUp.setDown(true));
        until(100, "walked south across the blanket, past its tile 25", () -> mc.player.getZ() > HsWorld.placement(96).blockZ(25) + 1);
        step(1, () -> mc.options.keyUp.setDown(false));
        step(20, () -> screenshot("omoritest_flat_96_walked.png"));
        commands(1, "gamerule sendCommandFeedback true");

        section("web_ladder");
        // The ladder up to OTHERWORLD in 3D; the spider web: afraid, pushed back before it; it blocks the way; OMORI not
        // afraid cuts it (slash), walks through, and it is back 20 s later.
        commands(1, "class @s omori", "gamemode spectator", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        commands(20, forestTp(117, 26, 40, 14, -140, 25));
        step(60, () -> screenshot("omoritest_wl_ladder_a.png"));
        commands(1, forestTp(117, 32.5F, 31, 3, 0, -50));
        step(60, () -> screenshot("omoritest_wl_ladder_b.png"));
        commands(1, "gamemode survival", "fear @s spiders afraid", forestTp(152, 11.5F, 14.5F, 1, 180, 0));
        step(10, () -> mc.options.keyUp.setDown(true));
        step(100, () -> mc.options.keyUp.setDown(false));
        serverCheck(1, "afraid of spiders: stopped as by a wall, not through the web", player -> {
            float ty = Headspace.tileY(152, player.getZ());
            LOGGER.info("[OMORITEST] afraid walk ended at tile y {}", ty);
            return ty >= 10.99F;
        });
        commands(1, "class @s none", forestTp(152, 11.5F, 12.6F, 1, 180, 0));
        commands(1, "fear @s spiders overcome");
        step(10, () -> mc.options.keyUp.setDown(true));
        step(60, () -> mc.options.keyUp.setDown(false));
        serverCheck(1, "not OMORI: the web stops the way", player -> {
            float ty = Headspace.tileY(152, player.getZ());
            boolean whole = player.level().getBlockState(Headspace.webBlocks(true).get(0)).is(com.omori.omorimod.headspace.HeadspaceBlocks.WEB.get());
            LOGGER.info("[OMORITEST] blocked at tile y {}, web whole {}", ty, whole);
            return whole && ty > 10.5F;
        });
        commands(1, "class @s omori", forestTp(152, 11.5F, 12.6F, 1, 180, 10));
        step(4, () -> screenshot("omoritest_wl_web_slash.png"));
        step(8, () -> screenshot("omoritest_wl_web_cut.png"));
        serverCheck(1, "OMORI not afraid: the web is cut", player ->
                player.level().getBlockState(Headspace.webBlocks(true).get(0)).isAir());
        step(1, () -> mc.options.keyUp.setDown(true));
        step(40, () -> mc.options.keyUp.setDown(false));
        serverCheck(1, "...and walked through", player -> {
            float ty = Headspace.tileY(152, player.getZ());
            LOGGER.info("[OMORITEST] through the web to tile y {}", ty);
            return ty < 10;
        });
        commands(1, forestTp(152, 11.5F, 16, 1, 180, 0));
        step(430, () -> { });
        serverCheck(1, "the web is back 20 s later", player ->
                player.level().getBlockState(Headspace.webBlocks(true).get(0)).is(com.omori.omorimod.headspace.HeadspaceBlocks.WEB.get()));
        commands(1, "fear @s spiders afraid");

        section("picnic_bridge");
        // The way into the playground (trees), the bridge's smoke and lamps, a picnic eaten, a bench sat on, the beach.
        commands(1, "class @s omori", "gamemode spectator", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        commands(20, forestTp(89, 10.5F, 24, 22, 0, 55));
        step(60, () -> screenshot("omoritest_pb_corridor.png"));
        commands(1, forestTp(92, 21.5F, 14, 3, 180, 10));
        step(60, () -> screenshot("omoritest_pb_entrance.png"));
        commands(1, forestTp(101, 5, 11.5F, 3, 90, 5));
        step(60, () -> screenshot("omoritest_pb_smoke_west.png"));
        commands(1, forestTp(101, 73.5F, 6, 3, 180, 5));
        step(60, () -> screenshot("omoritest_pb_smoke_north.png"));
        commands(1, forestTp(101, 70.5F, 12.5F, 3, 180, 25));
        step(60, () -> screenshot("omoritest_pb_lamp.png"));
        commands(1, forestTp(92, 13.5F, 20, 3, 180, 25));
        step(60, () -> screenshot("omoritest_pb_picnic.png"));
        commands(1, "gamemode survival", forestTp(92, 13.5F, 19, 1, 180, 25));
        serverCheck(1, "a bench sat on", player -> {
            BlockPos seat = null;
            for (BlockPos p : BlockPos.betweenClosed(player.blockPosition().offset(-12, -2, -12), player.blockPosition().offset(12, 2, 12))) {
                if (player.level().getBlockState(p).is(com.omori.omorimod.headspace.HeadspaceBlocks.BENCH.get())) { seat = p.immutable(); break; }
            }
            LOGGER.info("[OMORITEST] bench seat at {}", seat);
            if (seat != null) useAt(player, seat);
            LOGGER.info("[OMORITEST] sitting at {} (seat top {})", player.position(), seat == null ? 0 : seat.getY() + 0.5625);
            return seat != null && player.isPassenger();
        });
        step(5, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(30, () -> screenshot("omoritest_pb_bench.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        serverCheck(1, "...and up again", player -> {
            player.stopRiding();
            return !player.isPassenger();
        });
        step(5, () -> { });
        serverCheck(1, "...its chair gone", player -> player.level().getEntitiesOfClass(net.minecraft.world.entity.Display.ItemDisplay.class,
                player.getBoundingBox().inflate(16), e -> e.getTags().contains("omori_seat")).isEmpty());
        commands(1, "gamemode spectator", forestTp(90, 10, 30, 3, 180, 5));
        step(60, () -> screenshot("omoritest_pb_beach.png"));
        commands(1, forestTp(90, 10, 34, 24, 180, 40));
        step(60, () -> screenshot("omoritest_pb_beach_above.png"));
        commands(1, forestTp(90, 4, 12, 4, 210, 15));
        step(60, () -> screenshot("omoritest_pb_beach_left.png"));
        commands(1, forestTp(90, 16, 12, 4, 150, 15));
        step(60, () -> screenshot("omoritest_pb_beach_right.png"));
        commands(1, "gamemode survival");

        section("bridge_doors");
        // The bridges' doors of smoke (maps 101, 102, 104: OMORI's "Bridge" ways that teleport), each over its bridge and
        // as wide as it; walked into, OMORI is at the bridge it leads to (VAST FOREST PIER, map 326, isn't here: that one
        // stays shut). The white drawing in the middle of the playground's ground is walked over.
        commands(1, "class @s omori", "gamemode spectator", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        step(1, () -> mc.options.hideGui = true);
        commands(20, forestTp(92, 18.5F, 20.5F, 9, 0, 70));
        step(60, () -> screenshot("omoritest_bd_playground_drawing.png"));
        commands(1, "gamemode survival", forestTp(92, 16.5F, 23.5F, 1.05F, -90, 10));
        step(5, () -> mc.options.keyUp.setDown(true));
        step(45, () -> mc.options.keyUp.setDown(false));
        serverCheck(5, "the playground's white drawing walked over (no wall on it)", player -> {
            float tx = Headspace.tileX(Headspace.PLAYGROUND, player.getX());
            LOGGER.info("[OMORITEST] walked from tile 16.5 to {} (row {})", tx, Headspace.tileY(Headspace.PLAYGROUND, player.getZ()));
            return tx > 20.5F;
        });
        for (int bridge : new int[]{101, 102, 103, 104}) {
            com.omori.omorimod.headspace.HsMap m = Headspace.map(bridge);
            for (com.omori.omorimod.headspace.HsMap.Transfer t : m.transfers) {
                if (!"Bridge".equalsIgnoreCase(t.name()) || HsWorld.seam(bridge, t.map())) continue;
                boolean west = t.x1() == 0, east = t.x0() == m.width - 1, across = west || east;
                // (The bridge's tile in the way: what is walked on.)
                int bx = t.x0(), by = t.y0();
                for (int a = across ? t.y0() : t.x0(); a <= (across ? t.y1() : t.x1()); a++) {
                    char c = across ? m.cell(t.x0(), a) : m.cell(a, t.y0());
                    if (c == '.' || c == ',') {
                        if (across) by = a; else bx = a;
                        break;
                    }
                }
                int dx = west ? 1 : east ? -1 : 0, dy = across ? 0 : 1;
                float yaw = west ? 90 : east ? -90 : 180;
                int level = m.level(bx, by);
                String name = bridge + "_" + (west ? "west" : east ? "east" : "north") + "_to_" + t.map();
                // (Seen from the middle of the bridge as drawn: east-west ones, their planks' side under them, 4 px further south.)
                commands(1, "gamemode spectator", forestTp(bridge, bx + 0.5F + 4 * dx, by + 0.5F + 4 * dy + (across ? 0.125F : 0), 2.6F + 2 * level, yaw, 5));
                step(40, () -> screenshot("omoritest_bd_" + name + ".png"));
                if (bridge == 102) {
                    // (From the side, over the water: deep, nothing empty behind it.)
                    commands(1, forestTp(bridge, bx + 0.5F + 3 * dx + (across ? 0 : 4), by + 0.5F + 3 * dy + (across ? 4 : 0), 4 + 2 * level, yaw + (west ? 45 : -45), 25));
                    step(20, () -> screenshot("omoritest_bd_" + name + "_side.png"));
                }
                commands(1, "gamemode survival", forestTp(bridge, bx + 0.5F + 3 * dx, by + 0.5F + 3 * dy, 1.05F + 2 * level, yaw, 0));
                step(5, () -> mc.options.keyUp.setDown(true));
                boolean opens = Headspace.known(t.map());
                if (opens) {
                    // As OMORI's map changes: the screen fades to black first (a second), OMORI standing still, then
                    // it is there and it fades back in.
                    until(40, name + ": walked into, the screen fading to black", com.omori.omorimod.client.HeadspaceClient::fadingOut);
                    serverCheck(8, "...still on the bridge meanwhile, standing still", player ->
                            Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == bridge && Headspace.taking(player));
                    step(1, () -> screenshot("omoritest_bd_" + name + "_fading.png"));
                }
                step(opens ? 25 : 40, () -> mc.options.keyUp.setDown(false));
                serverCheck(5, name + (opens ? ": ...then at the bridge it leads to" : ": shut (nowhere to go), still on the bridge"), player -> {
                    int now = Headspace.mapAt(player.getX(), player.getY(), player.getZ());
                    LOGGER.info("[OMORITEST] {}: now on map {} at tile {}, {}", name, now, Headspace.tileX(now, player.getX()), Headspace.tileY(now, player.getZ()));
                    return now == (opens ? t.map() : bridge);
                });
            }
        }
        // "Mari?" following through a door of smoke (101's west one, to 104): there with OMORI, the same one, just behind
        // it (never left behind: no glitch).
        int[] westDoor = {0, 0};
        for (com.omori.omorimod.headspace.HsMap.Transfer t : Headspace.map(101).transfers) {
            if (t.map() != 104 || !"Bridge".equalsIgnoreCase(t.name())) continue;
            westDoor[0] = t.x0();
            westDoor[1] = t.y0();
            for (int a = t.y0(); a <= t.y1(); a++) {
                char c = Headspace.map(101).cell(t.x0(), a);
                if (c == '.' || c == ',') {
                    westDoor[1] = a;
                    break;
                }
            }
        }
        java.util.UUID[] mariId = {null};
        commands(1, "gamemode survival", "mari reset", forestTp(101, westDoor[0] + 3.5F, westDoor[1] + 0.5F,
                1.05F + 2 * Headspace.map(101).level(westDoor[0], westDoor[1]), 90, 0));
        serverCheck(20, "(\"Mari?\" following OMORI on the bridge, behind it)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.summonFor(player);
            if (mari == null) return false;
            mari.teleportTo(player.getX() + 2.5, player.getY(), player.getZ());
            mariId[0] = mari.getUUID();
            return true;
        });
        step(5, () -> mc.options.keyUp.setDown(true));
        until(40, "(walked into the door of smoke)", com.omori.omorimod.client.HeadspaceClient::fadingOut);
        step(25, () -> mc.options.keyUp.setDown(false));
        serverUntil(60, "\"Mari?\" came along through the door: the same one, just behind OMORI on the bridge it went to (no glitch)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            int now = Headspace.mapAt(player.getX(), player.getY(), player.getZ());
            boolean ok = now == 104 && mari != null && mari.getUUID().equals(mariId[0]) && mari.level() == player.level() && mari.distanceTo(player) < 4;
            if (ok || mari == null || !mari.getUUID().equals(mariId[0])) {
                LOGGER.info("[OMORITEST] through the door with \"Mari?\": OMORI on {}, she {} at {} ({} blocks)", now, mari == null ? "-" : mari.getUUID(),
                        mari == null ? "-" : mari.position(), mari == null ? -1 : mari.distanceTo(player));
            }
            return ok;
        });
        step(5, () -> screenshot("omoritest_bd_mari_came_along.png"));
        commands(1, "mari reset");
        step(1, () -> mc.options.hideGui = false);

        section("recycle");
        // The playground's RECYCLING MACHINE by the hopscotch (facing it): seen all round; its list; out of reach,
        // nothing taken; dropped in front of its chute, taken; standing there, what it asks for taken from the
        // inventory one by one (not the rest), each in higher; all of it, it recycles as OMORI's (no music, its
        // jiggle), and a BREAD comes out of its door ("...dispensed BREAD"); then it asks for nothing more.
        // (Its story told: it is there, "Mari?" has nothing more to say about it.)
        commands(1, "class @s omori", "gamemode spectator", "effect clear @s", "recycle reset", "clear @s", "vastforest story visited",
                "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        serverCheck(20, "(by the RECYCLING MACHINE)", player -> {
            Vec3 at = com.omori.omorimod.recycle.RecycleMachine.world(27.5, 8, 120);
            player.teleportTo(player.serverLevel(), at.x, at.y, at.z, -90, 10);
            // (Nothing lying about from before: what it gives is counted.)
            player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(40)).forEach(net.minecraft.world.entity.Entity::discard);
            return true;
        });
        step(40, () -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = true;
        });
        double[][] recycleViews = {{27.5, 26, 96, 27.5, 24, -14}, {-36, 44, 70, 27.5, 22, -14}, {92, 44, 70, 27.5, 22, -14},
                {27.5, 46, -112, 27.5, 22, -14}, {27.5, 120, 46, 27.5, 20, -14}, {14, 14, 34, 17.5, 8, 0}};
        String[] recycleViewNames = {"front", "left", "right", "back", "above", "chute"};
        for (int i = 0; i < recycleViews.length; i++) {
            double[] v = recycleViews[i];
            String name = recycleViewNames[i];
            step(1, () -> com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(com.omori.omorimod.recycle.RecycleMachine.world(v[0], v[1], v[2]),
                    com.omori.omorimod.recycle.RecycleMachine.world(v[3], v[4], v[5]))));
            step(6, () -> screenshot("omoritest_recycle_" + name + ".png"));
        }
        step(1, () -> {
            com.omori.omorimod.client.CameraFix.cameraOn(mc.player);
            mc.options.hideGui = false;
        });
        serverCheck(1, "its block there, drawing it; where it stands solid", player -> {
            BlockPos pos = com.omori.omorimod.recycle.RecycleMachine.pos();
            Vec3 middle = com.omori.omorimod.recycle.RecycleMachine.world(27.5, 16, -14);
            boolean solid = !player.level().getBlockState(BlockPos.containing(middle)).getCollisionShape(player.level(), BlockPos.containing(middle)).isEmpty();
            LOGGER.info("[OMORITEST] RECYCLING MACHINE at {} ({}), its middle {} solid {}", pos, player.level().getBlockState(pos), middle, solid);
            return player.level().getBlockEntity(pos) instanceof com.omori.omorimod.recycle.RecycleMachineBlockEntity && solid;
        });
        commands(1, "gamemode survival", "give @s omori:lost_data 1", "give @s minecraft:dirt 4");
        serverCheck(1, "(OMORI 7 blocks in front of it, with a LOST DATA and dirt)", player -> {
            Vec3 at = com.omori.omorimod.recycle.RecycleMachine.world(17.5, 0, 112);
            player.teleportTo(player.serverLevel(), at.x, at.y, at.z, -90, 10);
            return true;
        });
        serverCheck(20, "out of its reach: nothing taken", player -> com.omori.omorimod.recycle.RecycleMachine.givenForTests(player.server, 0) == 0
                && player.getInventory().countItem(com.omori.omorimod.item.ModItems.LOST_DATA.get()) == 1);
        serverCheck(1, "(its list opened)", player -> {
            useAt(player, com.omori.omorimod.recycle.RecycleMachine.pos());
            return true;
        });
        step(10, () -> check("its list: LOST DATA, 0 of 1, what it says", mc.screen instanceof com.omori.omorimod.client.RecycleScreen s
                && s.entries().size() == 1 && s.entries().get(0).item().is(com.omori.omorimod.item.ModItems.LOST_DATA.get())
                && s.entries().get(0).given() == 0 && s.entries().get(0).needed() == 1
                && s.message().getString().equals(net.minecraft.network.chat.Component.translatable("headspace.omori.recycle.asks").getString())));
        step(40, () -> screenshot("omoritest_recycle_list.png"));
        step(1, () -> mc.setScreen(null));
        serverCheck(1, "(a LOST DATA dropped in front of its chute)", player -> {
            Vec3 at = com.omori.omorimod.recycle.RecycleMachine.world(18, 4, 22);
            var dropped = new net.minecraft.world.entity.item.ItemEntity(player.level(), at.x, at.y, at.z,
                    new net.minecraft.world.item.ItemStack(com.omori.omorimod.item.ModItems.LOST_DATA.get()));
            dropped.setPickUpDelay(400);
            player.level().addFreshEntity(dropped);
            return true;
        });
        step(1, () -> {
            mc.options.hideGui = true;
            com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(com.omori.omorimod.recycle.RecycleMachine.world(-30, 30, 60),
                    com.omori.omorimod.recycle.RecycleMachine.world(17.5, 10, 18)));
        });
        step(10, () -> screenshot("omoritest_recycle_flying.png"));
        serverCheck(30, "dropped in front of its chute: taken, and it recycles", player -> {
            int given = com.omori.omorimod.recycle.RecycleMachine.givenForTests(player.server, 0);
            long left = player.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(12),
                    e -> e.getItem().is(com.omori.omorimod.item.ModItems.LOST_DATA.get())).size();
            boolean recycling = player.level().getBlockEntity(com.omori.omorimod.recycle.RecycleMachine.pos()) instanceof com.omori.omorimod.recycle.RecycleMachineBlockEntity m
                    && m.recycling() >= 0;
            LOGGER.info("[OMORITEST] given {}, LOST DATA still on the ground {}, recycling {}", given, left, recycling);
            return given == 1 && left == 0 && recycling;
        });
        // (Again from the start: this time from OMORI's inventory.)
        commands(1, "recycle reset");
        serverCheck(1, "(OMORI 2 blocks in front of its chute)", player -> {
            Vec3 at = com.omori.omorimod.recycle.RecycleMachine.world(17.5, 0, 32);
            player.teleportTo(player.serverLevel(), at.x, at.y, at.z, -90, 10);
            return true;
        });
        step(5, () -> screenshot("omoritest_recycle_taking.png"));
        long[] recycleStart = {-1};
        serverCheck(25, "...what it asks for taken from the inventory, the dirt kept", player -> {
            int given = com.omori.omorimod.recycle.RecycleMachine.givenForTests(player.server, 0);
            LOGGER.info("[OMORITEST] given {}, LOST DATA left {}, dirt {}", given,
                    player.getInventory().countItem(com.omori.omorimod.item.ModItems.LOST_DATA.get()), player.getInventory().countItem(net.minecraft.world.item.Items.DIRT));
            return given == 1 && player.getInventory().countItem(com.omori.omorimod.item.ModItems.LOST_DATA.get()) == 0
                    && player.getInventory().countItem(net.minecraft.world.item.Items.DIRT) == 4;
        });
        serverCheck(1, "all it asked for: it recycles", player -> {
            if (player.level().getBlockEntity(com.omori.omorimod.recycle.RecycleMachine.pos()) instanceof com.omori.omorimod.recycle.RecycleMachineBlockEntity m) {
                recycleStart[0] = m.recycling();
            }
            LOGGER.info("[OMORITEST] recycling from {} (now {})", recycleStart[0], player.level().getGameTime());
            return recycleStart[0] >= 0;
        });
        step(1, () -> com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(com.omori.omorimod.recycle.RecycleMachine.world(96, 26, 64),
                com.omori.omorimod.recycle.RecycleMachine.world(27.5, 24, -14))));
        step(com.omori.omorimod.recycle.RecycleMachine.TUNE_AT + 30, () -> check("no music while it recycles", com.omori.omorimod.client.RecycleClient.silent()));
        for (int i = 0; i < 4; i++) {
            int k = i;
            step(i == 0 ? 0 : 2, () -> screenshot("omoritest_recycle_tune_" + k + ".png"));
        }
        serverCheck(com.omori.omorimod.recycle.RecycleMachine.GIVE_AT - com.omori.omorimod.recycle.RecycleMachine.TUNE_AT - 22,
                "(its ding, its wave, the rumble: then it gives)", player -> {
                    LOGGER.info("[OMORITEST] {} ticks into its recycling", player.level().getGameTime() - recycleStart[0]);
                    return true;
                });
        serverCheck(8, "a BREAD out of its chute (where things go in)", player -> {
            Vec3 chute = com.omori.omorimod.recycle.RecycleMachine.hole();
            var breads = player.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(chute, chute).inflate(2.5),
                    e -> e.getItem().is(com.omori.omorimod.item.ModItems.BREAD.get()) && e.getAge() < 200);
            // (OMORI stands in front of its chute: it may have picked it up by now.)
            int picked = player.getInventory().countItem(com.omori.omorimod.item.ModItems.BREAD.get());
            LOGGER.info("[OMORITEST] breads by its chute {} (chute {}), picked up {}", breads.stream().map(e -> e.position().toString()).toList(), chute, picked);
            return breads.size() + picked == 1;
        });
        step(1, () -> screenshot("omoritest_recycle_bread_out.png"));
        step(2, () -> {
            var said = OmoriMessageBox.currentText();
            LOGGER.info("[OMORITEST] said: {}", said == null ? null : said.getString());
            check("...\"The RECYCLING MACHINE dispensed BREAD.\"", said != null && said.getString().contains("BREAD"));
        });
        step(10, () -> screenshot("omoritest_recycle_gave.png"));
        serverCheck(com.omori.omorimod.recycle.RecycleMachine.DONE_AT - com.omori.omorimod.recycle.RecycleMachine.GIVE_AT,
                "done: it asks for nothing more now, not recycling", player -> {
                    boolean idle = player.level().getBlockEntity(com.omori.omorimod.recycle.RecycleMachine.pos()) instanceof com.omori.omorimod.recycle.RecycleMachineBlockEntity m
                            && m.recycling() < 0;
                    return com.omori.omorimod.recycle.RecycleMachine.requestForTests(player.server) == 1 && idle;
                });
        // LOST DATA itself: held, and in the inventory, glitching.
        step(1, () -> {
            com.omori.omorimod.client.CameraFix.cameraOn(mc.player);
            mc.options.hideGui = false;
        });
        commands(1, "give @s omori:lost_data 2");
        step(2, () -> mc.player.getInventory().selected = mc.player.getInventory().findSlotMatchingItem(new net.minecraft.world.item.ItemStack(com.omori.omorimod.item.ModItems.LOST_DATA.get())));
        step(20, () -> screenshot("omoritest_recycle_lost_data_held.png"));
        step(1, () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        step(10, () -> {
            String a = new net.minecraft.world.item.ItemStack(com.omori.omorimod.item.ModItems.LOST_DATA.get()).getHoverName().getString();
            LOGGER.info("[OMORITEST] LOST DATA's name now: {}", a);
            screenshot("omoritest_recycle_lost_data_inventory.png");
        });
        step(5, () -> {
            String b = new net.minecraft.world.item.ItemStack(com.omori.omorimod.item.ModItems.LOST_DATA.get()).getHoverName().getString();
            LOGGER.info("[OMORITEST] LOST DATA's name a moment later: {}", b);
            mc.setScreen(null);
        });
        commands(1, "recycle reset", "clear @s", "kill @e[type=item,distance=..20]");
        // /recycle request: back to one of its requests in particular, nothing given for it yet.
        commands(1, "recycle request 3");
        serverCheck(1, "/recycle request 3: asking for the train station's things, none given yet", player ->
                com.omori.omorimod.recycle.RecycleMachine.request(player.server) == 2
                        && com.omori.omorimod.recycle.RecycleMachine.givenForTests(player.server, 0) == 0);
        commands(1, "recycle request");
        commands(1, "recycle request 1");
        serverCheck(1, "/recycle request 1: the first again", player -> com.omori.omorimod.recycle.RecycleMachine.request(player.server) == 0);

        section("station_fence");
        // The TRAIN STATION's fences (the user, 2026-12-25: "haz como hicieste en los cultivos de basil y cambialas"): the
        // four corners of its square, from above and each one close.
        commands(1, "class @s omori", "gamemode spectator", "vastforest unlock all", "time set noon");
        {
            HsWorld.Placement at = HsWorld.placement(105);
            commands(1, forestTp(105, 17F, 36F, at.y() + 1, 180, 30));
            step(OmoriTestMod.seenAfter(105, 17, 36) + 60, () -> mc.options.hideGui = true);
            step(1, () -> check("26 pieces, their picket and rail at 0,480", Headspace.map(105).things.stream()
                    .filter(t -> t.picket() && t.u() == 0 && t.v() == 480).count() == 26));
            double y = at.y() + 1;
            step(1, () -> cameraAt(new Vec3(at.blockX(0) + 34, y + 24, at.blockZ(0) + 92), new Vec3(at.blockX(0) + 34, y, at.blockZ(0) + 72)));
            step(20, () -> screenshot("omoritest_station_fence_above.png"));
            int[][] corners = {{11, 30}, {22, 30}, {22, 41}, {11, 41}};
            for (int i = 0; i < corners.length; i++) {
                double x = at.blockX(0) + corners[i][0] * 2 + 1, z = at.blockZ(0) + corners[i][1] * 2 + 1;
                double inX = i == 0 || i == 3 ? 1 : -1, inZ = i < 2 ? 1 : -1;
                String name = "omoritest_station_fence_" + i + ".png";
                step(1, () -> cameraAt(new Vec3(x + 3.4 * inX, y + 2.4, z + 4 * inZ), new Vec3(x + inX, y + 0.6, z + inZ)));
                step(10, () -> screenshot(name));
                // At eye height, a side faced to where it meets the back (or front), that run coming toward the eyes.
                String face = "omoritest_station_fence_" + i + "_face.png";
                step(1, () -> cameraAt(new Vec3(x + 3.5 * inX, y + 1.62, z + 0.9 * inZ), new Vec3(x, y + 0.8, z + 0.9 * inZ)));
                step(10, () -> screenshot(face));
            }
            step(1, () -> {
                cameraAt(null, null);
                mc.options.hideGui = false;
            });
        }

        section("fence_corners");
        // BASIL's crops' fences (the user, 2026-12-25: "las vallas de madera estan separadas dejando huecos entre si"):
        // each corner of a plot with its gate at the bottom and of one turned, seen from inside and close.
        commands(1, "class @s omori", "gamemode spectator", "vastforest unlock all", "time set noon");
        for (int style : new int[]{7, 11}) {
            var plot = Headspace.map(95).things.stream().filter(t -> t.style() == style).findFirst().orElseThrow();
            HsWorld.Placement at = HsWorld.placement(95);
            double cx = at.blockX(0) + (plot.left() + plot.w() / 2.0) / 16, cz = at.blockZ(0) + plot.planeZ() / 16.0, y = at.y() + 1;
            commands(1, String.format(java.util.Locale.ROOT, "execute in omori:vast_forest run tp @s %.2f %.2f %.2f 180 25", cx, y + 6, cz));
            step(OmoriTestMod.seenAfter(95, 26, 32) + 60, () -> mc.options.hideGui = true);
            double[][] corners = {{-6.5, -5.125}, {6.5, -5.125}, {6.5, 4.75}, {-6.5, 4.75}};
            for (int i = 0; i < corners.length; i++) {
                double x = cx + corners[i][0], z = cz + corners[i][1], inX = x < cx ? 1 : -1, inZ = z < cz ? 1 : -1;
                String name = "omoritest_fence_" + style + "_" + i + ".png";
                step(1, () -> cameraAt(new Vec3(x + 2.2 * inX, y + 2.2, z + 2.6 * inZ), new Vec3(x, y + 0.6, z)));
                step(8, () -> screenshot(name));
            }
            // As the user saw it: at eye height in the plot, a side faced to where it meets the back, the back's run
            // coming toward them.
            for (int way : new int[]{-1, 1}) {
                double x = cx + 6.5 * way, z = cz + (style == 7 ? -5.125 : 4.75), in = style == 7 ? 1 : -1;
                String name = "omoritest_fence_" + style + "_face_" + (way < 0 ? "west" : "east") + ".png";
                step(1, () -> cameraAt(new Vec3(x - 3.5 * way, y + 1.62, z + 0.9 * in), new Vec3(x, y + 0.8, z + 0.9 * in)));
                step(8, () -> screenshot(name));
            }
            step(1, () -> {
                cameraAt(null, null);
                mc.options.hideGui = false;
            });
        }

        section("recycle_crops");
        // The RECYCLING MACHINE's second request: 5 saplings, 10 seeds, 6 different flowers, 10 logs, 30 dirt (only what
        // it asks for: the rest kept, a second flower of a kind too); each heard setting off; recycled, the KEY F out
        // of its chute; then the CROPS come back, glitching with their noise, the camera on them, until they hold.
        long[] cropsRecycleStart = {-1};
        int[] absorbBefore = {0};
        commands(1, "class @s omori", "gamemode spectator", "effect clear @s", "clear @s", "vastforest story visited", "vastforest lock crops",
                "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        serverCheck(20, "(by the RECYCLING MACHINE, asking for its second things)", player -> {
            com.omori.omorimod.recycle.RecycleMachine.requestForTests(player.server, 1);
            Vec3 at = com.omori.omorimod.recycle.RecycleMachine.world(17.5, 0, 112);
            player.teleportTo(player.serverLevel(), at.x, at.y, at.z, -90, 10);
            return com.omori.omorimod.recycle.RecycleMachine.requestForTests(player.server) == 1;
        });
        commands(20, "gamemode survival", "effect give @s minecraft:resistance 900 4 true", "kill @e[type=item,distance=..60]",
                "give @s minecraft:oak_sapling 4", "give @s minecraft:birch_sapling 2", "give @s minecraft:wheat_seeds 6", "give @s minecraft:pumpkin_seeds 4",
                "give @s minecraft:dandelion 2", "give @s minecraft:poppy", "give @s minecraft:blue_orchid", "give @s minecraft:allium",
                "give @s minecraft:azure_bluet", "give @s minecraft:red_tulip", "give @s minecraft:oak_log 6", "give @s minecraft:spruce_log 4",
                "give @s minecraft:dirt 34");
        // In front of its chute, its list open: the list kept up to date as things go in, each one sooner than the last.
        step(1, () -> absorbBefore[0] = com.omori.omorimod.client.RecycleClient.absorbSounds);
        serverCheck(1, "(OMORI 2 blocks in front of its chute, its list opened)", player -> {
            Vec3 at = com.omori.omorimod.recycle.RecycleMachine.world(17.5, 0, 32);
            player.teleportTo(player.serverLevel(), at.x, at.y, at.z, -90, 10);
            useAt(player, com.omori.omorimod.recycle.RecycleMachine.pos());
            return true;
        });
        step(10, () -> {
            var s = mc.screen instanceof com.omori.omorimod.client.RecycleScreen r ? r : null;
            LOGGER.info("[OMORITEST] second request's list: {}", s == null ? null : s.entries().stream().map(e -> e.name().getString() + " " + e.given() + "/" + e.needed()).toList());
            check("its list: saplings 5, seeds 10, flowers 6 (different), logs 10, dirt 30", s != null && s.entries().size() == 5
                    && s.entries().stream().map(e -> e.needed()).toList().equals(List.of(5, 10, 6, 10, 30)));
        });
        step(12, () -> {
            var s = mc.screen instanceof com.omori.omorimod.client.RecycleScreen r ? r : null;
            int shown = s == null ? 0 : s.entries().stream().mapToInt(e -> e.given()).sum();
            LOGGER.info("[OMORITEST] the open list now: {} given, {} updates", shown, s == null ? 0 : s.updates);
            check("its open list kept up to date as things go in", s != null && s.updates > 3 && shown > 3);
            screenshot("omoritest_recycle_crops_list.png");
        });
        step(1, () -> mc.setScreen(null));
        serverCheck(85, "all it asked for taken (6 different flowers), the rest kept, each a tenth sooner (in ~65 ticks, not 300); it recycles", player -> {
            var inv = player.getInventory();
            int[] given = new int[5];
            for (int i = 0; i < 5; i++) given[i] = com.omori.omorimod.recycle.RecycleMachine.givenForTests(player.server, i);
            int saplings = inv.countItem(net.minecraft.world.item.Items.OAK_SAPLING) + inv.countItem(net.minecraft.world.item.Items.BIRCH_SAPLING);
            int dandelions = inv.countItem(net.minecraft.world.item.Items.DANDELION), dirt = inv.countItem(net.minecraft.world.item.Items.DIRT);
            if (player.level().getBlockEntity(com.omori.omorimod.recycle.RecycleMachine.pos()) instanceof com.omori.omorimod.recycle.RecycleMachineBlockEntity m) {
                cropsRecycleStart[0] = m.recycling();
            }
            LOGGER.info("[OMORITEST] given {}, saplings left {}, dandelions left {}, dirt left {}, recycling from {} (now {})", java.util.Arrays.toString(given),
                    saplings, dandelions, dirt, cropsRecycleStart[0], player.level().getGameTime());
            return java.util.Arrays.equals(given, new int[]{5, 10, 6, 10, 30}) && saplings == 1 && dandelions == 1 && dirt == 4
                    && inv.countItem(net.minecraft.world.item.Items.WHEAT_SEEDS) + inv.countItem(net.minecraft.world.item.Items.PUMPKIN_SEEDS) == 0
                    && cropsRecycleStart[0] >= 0;
        });
        step(1, () -> {
            int heard = com.omori.omorimod.client.RecycleClient.absorbSounds - absorbBefore[0];
            LOGGER.info("[OMORITEST] heard setting off: {}", heard);
            check("each one heard setting off into it", heard >= 61);
        });
        step(1, () -> com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(com.omori.omorimod.recycle.RecycleMachine.world(96, 26, 64),
                com.omori.omorimod.recycle.RecycleMachine.world(27.5, 24, -14))));
        step(com.omori.omorimod.recycle.RecycleMachine.TUNE_AT + 20, () -> screenshot("omoritest_recycle_crops_recycling.png"));
        serverCheck(com.omori.omorimod.recycle.RecycleMachine.GIVE_AT - com.omori.omorimod.recycle.RecycleMachine.TUNE_AT - 15,
                "the KEY F set down just in front of its chute (not an item)", player -> {
                    Vec3 spot = com.omori.omorimod.recycle.RecycleMachine.keySpot();
                    var keys = player.level().getEntitiesOfClass(com.omori.omorimod.hangman.KeyEntity.class, new net.minecraft.world.phys.AABB(spot, spot).inflate(1.5),
                            k -> k.letter() == 'F');
                    var keyF = com.omori.omorimod.item.ModItems.KEYS.get('F').get();
                    long items = player.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(16),
                            e -> e.getItem().is(keyF)).size() + player.getInventory().countItem(keyF);
                    LOGGER.info("[OMORITEST] {} ticks into its recycling: KEY F set down {} (at {}), as items {}", player.level().getGameTime() - cropsRecycleStart[0],
                            keys.stream().map(k -> k.position().toString()).toList(), spot, items);
                    return keys.size() == 1 && items == 0;
                });
        step(1, () -> {
            mc.setScreen(null);
            com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(com.omori.omorimod.recycle.RecycleMachine.world(-6, 20, 56),
                    com.omori.omorimod.recycle.RecycleMachine.keySpot()));
        });
        step(2, () -> screenshot("omoritest_recycle_crops_key.png"));
        step(1, () -> com.omori.omorimod.client.CameraFix.cameraOn(mc.player));
        serverCheck(40, "then the CROPS come back: there, the camera on them", player -> {
            LOGGER.info("[OMORITEST] CROPS there {}, playing {}", com.omori.omorimod.headspace.ForestSegments.open(player.server, 95),
                    com.omori.omorimod.headspace.ForestStory.playingForTests(player));
            return com.omori.omorimod.headspace.ForestSegments.open(player.server, 95)
                    && "crops".equals(com.omori.omorimod.headspace.ForestStory.playingForTests(player));
        });
        step(2, () -> check("...glitching into being", com.omori.omorimod.client.ForestStoryClient.restoringForTests()
                && com.omori.omorimod.client.ForestStoryClient.cinematicForTests()));
        step(10, () -> screenshot("omoritest_recycle_crops_restore_0.png"));
        step(25, () -> screenshot("omoritest_recycle_crops_restore_1.png"));
        step(35, () -> screenshot("omoritest_recycle_crops_restore_2.png"));
        step(45, () -> screenshot("omoritest_recycle_crops_restore_3.png"));
        step(40, () -> {
            check("...until they hold", !com.omori.omorimod.client.ForestStoryClient.restoringForTests());
            screenshot("omoritest_recycle_crops_restored.png");
        });
        step(40, () -> check("the cinematic over", scene() == null && !com.omori.omorimod.client.ForestStoryClient.cinematicForTests()));
        commands(1, "vastforest unlock all", "recycle reset", "clear @s", "effect clear @s", "kill @e[type=item,distance=..60]",
                "kill @e[type=omori:key,distance=..60]");

        section("train_station");
        // "Mari?"'s ADVICE follows the story: what the forest waits for; then what the machine asks for (once its list has
        // been seen: each thing, how many it has, how many OMORI carries). The machine's third request (100 sticks, 5
        // water buckets, 15 fences, 40 planks, 10 saplings): the TRAIN segment comes back (its cinematic), its
        // rifts with it (likelier than the crops', all a tenth sooner); a CHARM WATERMELON by the lemonade stand.
        java.util.function.Function<ServerPlayer, List<String>> adviceKeys = player -> com.omori.omorimod.headspace.MariAdvice.of(player).stream()
                .map(c -> c.getContents() instanceof TranslatableContents t ? t.getKey().substring(t.getKey().lastIndexOf('.') + 1) : c.getString()).toList();
        commands(1, "class @s omori", "gamemode spectator", "effect clear @s", "clear @s", "vastforest story hinted", "vastforest unlock crops",
                "vastforest lock train", "vastforest lock windmills", "vastforest lock ladder", "vastforest lock pyrefly", "mari reset", "mari shop none",
                "execute in omori:vast_forest run kill @e[type=omori:key]", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        serverCheck(20, "ADVICE before the way out: the story's step (the LOST DATA in the mirror)", player -> {
            LOGGER.info("[OMORITEST] advice (hinted): {}", adviceKeys.apply(player));
            return adviceKeys.apply(player).equals(List.of("hinted"));
        });
        commands(1, "vastforest story visited");
        // (The command there first: the server may be a few ticks behind.)
        serverCheck(6, "...then: the machine wants something new (its list not looked at yet)", player -> {
            com.omori.omorimod.recycle.RecycleMachine.requestForTests(player.server, 2);
            com.omori.omorimod.melon.ForestMelons.resetForTests(player.server);
            LOGGER.info("[OMORITEST] advice (new request): {}", adviceKeys.apply(player));
            return adviceKeys.apply(player).equals(List.of("new_request"));
        });
        commands(1, "gamemode survival", "effect give @s minecraft:resistance 900 4 true", "kill @e[type=item,distance=..60]",
                "give @s minecraft:stick 64", "give @s minecraft:oak_fence 9");
        serverCheck(2, "...once its list is seen: what it still wants, what it has, what OMORI carries", player -> {
            Vec3 at = com.omori.omorimod.recycle.RecycleMachine.world(17.5, 0, 112);
            player.teleportTo(player.serverLevel(), at.x, at.y, at.z, -90, 10);
            com.omori.omorimod.recycle.RecycleMachine.open(player);
            var lines = com.omori.omorimod.headspace.MariAdvice.of(player);
            LOGGER.info("[OMORITEST] advice (needs): {}", lines.stream().map(Component::getString).toList());
            PacketDistributor.sendToPlayer(player, new com.omori.omorimod.network.MariAdvicePayload(lines, false));
            return adviceKeys.apply(player).equals(List.of("needs", "need", "need_none", "need", "need_none", "need_none", "needs_find"))
                    && lines.get(1).getString().contains("64") && lines.get(3).getString().contains("9");
        });
        step(1, () -> mc.setScreen(null));
        until(60, "...told to the client, to be said if asked for", () -> com.omori.omorimod.client.MariScenes.adviceForTests().size() == 7);
        // The rest of it given: everything it asks for, then it recycles.
        commands(1, "give @s minecraft:stick 36", "give @s minecraft:water_bucket", "give @s minecraft:water_bucket",
                "give @s minecraft:water_bucket", "give @s minecraft:water_bucket", "give @s minecraft:water_bucket", "give @s minecraft:oak_fence 6",
                "give @s minecraft:oak_planks 40", "give @s minecraft:oak_sapling 10");
        serverCheck(2, "...all of it carried: ADVICE says so", player -> {
            LOGGER.info("[OMORITEST] advice (ready): {}", adviceKeys.apply(player));
            return adviceKeys.apply(player).get(adviceKeys.apply(player).size() - 1).equals("needs_ready");
        });
        serverCheck(1, "(OMORI in front of its chute)", player -> {
            Vec3 at = com.omori.omorimod.recycle.RecycleMachine.world(17.5, 0, 32);
            player.teleportTo(player.serverLevel(), at.x, at.y, at.z, -90, 10);
            return true;
        });
        // (Any KEY the world had there already gone, its chunk loaded now.)
        commands(5, "execute in omori:vast_forest run kill @e[type=omori:key]");
        serverUntil(500, "it takes the train station's things (100 sticks, 5 water buckets, 15 fences, 40 planks, 10 saplings) and recycles", player -> {
            int[] given = new int[5];
            for (int i = 0; i < 5; i++) given[i] = com.omori.omorimod.recycle.RecycleMachine.givenForTests(player.server, i);
            return java.util.Arrays.equals(given, new int[]{100, 5, 15, 40, 10}) && adviceKeys.apply(player).equals(List.of("recycling"));
        });
        serverUntil(com.omori.omorimod.recycle.RecycleMachine.GIVE_AT + 80, "recycled: the TRAIN segment comes back, glitching, the camera on it", player -> {
            return com.omori.omorimod.headspace.ForestSegments.open(player.server, 105) && com.omori.omorimod.headspace.ForestSegments.open(player.server, 103)
                    && "restore:train".equals(com.omori.omorimod.headspace.ForestStory.playingForTests(player));
        });
        step(2, () -> check("...glitching into being, a camera of its own", com.omori.omorimod.client.ForestStoryClient.restoringForTests()
                && com.omori.omorimod.client.ForestStoryClient.cinematicForTests()));
        serverCheck(1, "...the KEY T set down just in front of its chute (not an item)", player -> {
            Vec3 spot = com.omori.omorimod.recycle.RecycleMachine.keySpot();
            var keys = player.level().getEntitiesOfClass(com.omori.omorimod.hangman.KeyEntity.class, new net.minecraft.world.phys.AABB(spot, spot).inflate(1.5),
                    k -> k.letter() == 'T');
            var keyT = com.omori.omorimod.item.ModItems.KEYS.get('T').get();
            long items = player.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(16),
                    e -> e.getItem().is(keyT)).size() + player.getInventory().countItem(keyT);
            LOGGER.info("[OMORITEST] KEY T set down {} (at {}), as items {}", keys.stream().map(k -> k.position().toString()).toList(), spot, items);
            return keys.size() == 1 && items == 0;
        });
        step(15, () -> screenshot("omoritest_train_restore_0.png"));
        step(45, () -> screenshot("omoritest_train_restore_1.png"));
        step(80, () -> screenshot("omoritest_train_restored.png"));
        step(60, () -> check("the cinematic over", scene() == null && !com.omori.omorimod.client.ForestStoryClient.cinematicForTests()));
        serverCheck(40, "the machine on to what comes next (nothing yet): ADVICE says to go to the train station together", player -> {
            LOGGER.info("[OMORITEST] request now {}, advice {}", com.omori.omorimod.recycle.RecycleMachine.requestForTests(player.server), adviceKeys.apply(player));
            return com.omori.omorimod.recycle.RecycleMachine.requestForTests(player.server) == 3 && adviceKeys.apply(player).get(0).equals("lemonade");
        });
        // Its rifts: the crops' and the train station's, the higher likelier (60/40), all a tenth sooner.
        serverCheck(1, "rifts of the crops and the train station's; the higher one's 60% of the time; a tenth sooner", player -> {
            var open = com.omori.omorimod.rift.GlitchRifts.unlocked(player.server);
            var random = net.minecraft.util.RandomSource.create(7);
            int train = 0;
            for (int i = 0; i < 10000; i++) {
                if (com.omori.omorimod.rift.GlitchRifts.pick(open, random).segment() == com.omori.omorimod.headspace.ForestSegments.Segment.TRAIN) train++;
            }
            long most = 0, fewest = Long.MAX_VALUE;
            for (int i = 0; i < 200; i++) {
                long t = com.omori.omorimod.rift.GlitchRifts.interval(open.size(), random);
                most = Math.max(most, t);
                fewest = Math.min(fewest, t);
            }
            LOGGER.info("[OMORITEST] rifts from {}: train {} of 10000; next in {} to {} ticks", open.stream().map(s -> s.segment().id()).toList(), train, fewest, most);
            return open.size() == 2 && train > 5700 && train < 6300 && most <= Math.round(1200 * 6 * 0.9) && fewest >= Math.round(1200 * 3 * 0.9) - 1;
        });
        // The CHARM WATERMELON by the lemonade stand (where the user circled it).
        commands(1, forestTp(105, 8.5F, 36F, 3, 160, 30));
        serverCheck(40, "a CHARM WATERMELON (the first stage's) by the lemonade stand", player -> {
            BlockPos at = com.omori.omorimod.melon.ForestMelons.pos(com.omori.omorimod.melon.ForestMelons.SPOTS.get(0));
            LOGGER.info("[OMORITEST] by the stand at {}: {}", at, player.serverLevel().getBlockState(at));
            return player.serverLevel().getBlockState(at).is(com.omori.omorimod.melon.WatermelonBlocks.CHARM_WATERMELONS.get(0).get());
        });
        step(1, () -> {
            HsWorld.Placement at = HsWorld.placement(105);
            com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(new Vec3(at.blockX(0) + 2 * 9.5, at.y() + 9, at.blockZ(0) + 2 * 36.5),
                    new Vec3(at.blockX(0) + 2 * 6.5, at.y() + 2, at.blockZ(0) + 2 * 27.5)));
        });
        step(10, () -> screenshot("omoritest_train_melon.png"));
        step(1, () -> com.omori.omorimod.client.CameraFix.cameraOn(mc.player));
        serverCheck(1, "smashed: a CHARM of its stage, and never back", player -> {
            com.omori.omorimod.charm.CharmUtil.setAndSync(player, com.omori.omorimod.charm.CharmData.EMPTY);
            BlockPos at = com.omori.omorimod.melon.ForestMelons.pos(com.omori.omorimod.melon.ForestMelons.SPOTS.get(0));
            player.gameMode.destroyBlock(at);
            var owned = com.omori.omorimod.charm.CharmUtil.get(player).owned();
            Headspace.relayOut();
            Headspace.ensure(player.serverLevel(), 105);
            LOGGER.info("[OMORITEST] smashed: {}, there now {}", owned, player.serverLevel().getBlockState(at));
            return owned.size() == 1 && com.omori.omorimod.melon.WatermelonLoot.charms(com.omori.omorimod.melon.WatermelonLoot.Stage.ONE).contains(owned.get(0))
                    && player.serverLevel().getBlockState(at).isAir();
        });
        // The train station anew (locked, then unlocked again: laid out anew): its CHARM WATERMELON back.
        commands(1, "vastforest lock train");
        commands(5, "vastforest unlock train");
        serverCheck(5, "the train station there anew: its CHARM WATERMELON back", player -> {
            BlockPos at = com.omori.omorimod.melon.ForestMelons.pos(com.omori.omorimod.melon.ForestMelons.SPOTS.get(0));
            Headspace.relayOut();
            Headspace.ensure(player.serverLevel(), 105);
            LOGGER.info("[OMORITEST] the train station anew: by the stand {}", player.serverLevel().getBlockState(at));
            return player.serverLevel().getBlockState(at).is(com.omori.omorimod.melon.WatermelonBlocks.CHARM_WATERMELONS.get(0).get());
        });
        commands(1, "vastforest unlock all", "recycle reset", "clear @s", "effect clear @s", "kill @e[type=item,distance=..60]",
                "charm @s take all", "execute in omori:vast_forest run kill @e[type=omori:key]");
        serverCheck(1, "(the melons back for the next tests)", player -> {
            com.omori.omorimod.melon.ForestMelons.resetForTests(player.server);
            return true;
        });

        section("windmills_request");
        // The machine's fourth request (5 water buckets, 20 ladders, 30 paper, 10 wool of any colour, 50 planks of any
        // wood): the WINDMILLS come back (their cinematic), the KEY W set down just in front of its chute.
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "clear @s", "vastforest story visited", "vastforest unlock crops",
                "vastforest unlock train", "vastforest lock windmills", "mari reset", "recycle request 4", "effect give @s minecraft:resistance 900 4 true",
                "kill @e[type=item,distance=..60]", "give @s minecraft:water_bucket 5", "give @s minecraft:ladder 20", "give @s minecraft:paper 30",
                "give @s minecraft:white_wool 4", "give @s minecraft:red_wool 6", "give @s minecraft:oak_planks 30", "give @s minecraft:birch_planks 20");
        serverCheck(1, "(asking for the pinwheels' things; OMORI in front of its chute)", player -> {
            Vec3 at = com.omori.omorimod.recycle.RecycleMachine.world(17.5, 0, 32);
            player.teleportTo(player.server.getLevel(Headspace.LEVEL), at.x, at.y, at.z, -90, 10);
            return com.omori.omorimod.recycle.RecycleMachine.request(player.server) == 3 && !com.omori.omorimod.headspace.ForestSegments.open(player.server, 99);
        });
        commands(5, "execute in omori:vast_forest run kill @e[type=omori:key]");
        serverUntil(500, "it takes the pinwheels' things (5 water buckets, 20 ladders, 30 paper, 10 wool, 50 planks)", player -> {
            int[] given = new int[5];
            for (int i = 0; i < 5; i++) given[i] = com.omori.omorimod.recycle.RecycleMachine.givenForTests(player.server, i);
            return java.util.Arrays.equals(given, new int[]{5, 20, 30, 10, 50});
        });
        serverUntil(com.omori.omorimod.recycle.RecycleMachine.GIVE_AT + 80, "recycled: the WINDMILLS come back, the camera on them", player ->
                com.omori.omorimod.headspace.ForestSegments.open(player.server, 99) && com.omori.omorimod.headspace.ForestSegments.open(player.server, 100)
                        && "restore:windmills".equals(com.omori.omorimod.headspace.ForestStory.playingForTests(player)));
        serverCheck(1, "...the KEY W set down just in front of its chute", player -> {
            Vec3 spot = com.omori.omorimod.recycle.RecycleMachine.keySpot();
            return player.level().getEntitiesOfClass(com.omori.omorimod.hangman.KeyEntity.class, new net.minecraft.world.phys.AABB(spot, spot).inflate(1.5),
                    k -> k.letter() == 'W').size() == 1;
        });
        step(30, () -> screenshot("omoritest_windmills_restore.png"));
        until(400, "(the cinematic over)", () -> scene() == null && !com.omori.omorimod.client.ForestStoryClient.cinematicForTests());
        serverCheck(1, "...and the machine asks for what comes next (the long ladder's ladders)", player ->
                com.omori.omorimod.recycle.RecycleMachine.request(player.server) == 4);
        commands(1, "execute in omori:vast_forest run kill @e[type=omori:key]", "clear @s", "effect clear @s");

        section("ladder_request");
        // The machine's fifth request (143 ladders): the way up to OTHERWORLD (the LADDER segment, map 117) comes back (its
        // cinematic), the KEY E set down just in front of its chute; then it wants nothing more.
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "clear @s", "vastforest story visited", "vastforest unlock crops",
                "vastforest unlock train", "vastforest unlock windmills", "vastforest lock ladder", "mari reset", "recycle request 5",
                "effect give @s minecraft:resistance 900 4 true", "kill @e[type=item,distance=..60]", "give @s minecraft:ladder 143");
        serverCheck(1, "(asking for the long ladder's ladders; OMORI in front of its chute)", player -> {
            Vec3 at = com.omori.omorimod.recycle.RecycleMachine.world(17.5, 0, 32);
            player.teleportTo(player.server.getLevel(Headspace.LEVEL), at.x, at.y, at.z, -90, 10);
            return com.omori.omorimod.recycle.RecycleMachine.request(player.server) == 4 && !com.omori.omorimod.headspace.ForestSegments.open(player.server, 117);
        });
        commands(5, "execute in omori:vast_forest run kill @e[type=omori:key]");
        serverUntil(700, "it takes the 143 ladders", player -> com.omori.omorimod.recycle.RecycleMachine.givenForTests(player.server, 0) == 143);
        serverUntil(com.omori.omorimod.recycle.RecycleMachine.GIVE_AT + 80, "recycled: the way up to OTHERWORLD comes back, the camera on it", player ->
                com.omori.omorimod.headspace.ForestSegments.open(player.server, 117)
                        && "restore:ladder".equals(com.omori.omorimod.headspace.ForestStory.playingForTests(player)));
        serverCheck(1, "...the KEY E set down just in front of its chute", player -> {
            Vec3 spot = com.omori.omorimod.recycle.RecycleMachine.keySpot();
            return player.level().getEntitiesOfClass(com.omori.omorimod.hangman.KeyEntity.class, new net.minecraft.world.phys.AABB(spot, spot).inflate(1.5),
                    k -> k.letter() == 'E').size() == 1;
        });
        step(30, () -> screenshot("omoritest_ladder_restore.png"));
        until(400, "(the cinematic over)", () -> scene() == null && !com.omori.omorimod.client.ForestStoryClient.cinematicForTests());
        serverCheck(1, "...and the machine waits for what TV GIRL is to type in", player -> com.omori.omorimod.recycle.RecycleMachine.request(player.server)
                == com.omori.omorimod.recycle.RecycleMachine.TV_GIRLS_REQUEST);
        commands(1, "execute in omori:vast_forest run kill @e[type=omori:key]", "clear @s", "effect clear @s", "vastforest unlock all");

        section("mari_shop");
        // MARI's shop as it comes to be: by the WATERMELON at the train station with her, "OMORI, check this out!" from
        // nowhere (OMORI looking about); her glitch at the lemonade stand: there she is behind its counter. OMORI can't
        // walk away without a lemonade; her stand: 5 lemonades, the first free, then 75 (half price). The stand left:
        // "Did you like it?", her own shop; a blink of black, she follows again. Past the playground's MAILBOX with her: she
        // takes it. At her picnics, her MAILBOX: SNACKS and TOYS at OMORI's prices, anew every day.
        java.util.function.Function<ServerPlayer, List<String>> shopAdvice = player -> com.omori.omorimod.headspace.MariAdvice.of(player).stream()
                .map(c -> c.getContents() instanceof TranslatableContents t ? t.getKey().substring(t.getKey().lastIndexOf('.') + 1) : c.getString()).toList();
        // (All of the forest but the beach: the beach back, with nothing more wanted of the machine, it is the beach's step
        // she says, headspace/MariAdvice, and never her shop's, which is asked for below. Nothing of this is at the beach.)
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "clear @s", "vastforest unlock all", "vastforest lock beach",
                "effect give @s minecraft:resistance 900 4 true", "clams @s set 500", "omoriexp @s level 5",
                // (From the start before going there, by its command: whatever the world was at.)
                "mari shop none");
        serverCheck(1, "MARI's shop from the start (/mari shop none)", player -> {
            com.omori.omorimod.recycle.RecycleMachine.requestForTests(player.server, com.omori.omorimod.recycle.RecycleMachine.REQUESTS.size());
            com.omori.omorimod.melon.ForestMelons.resetForTests(player.server);
            return com.omori.omorimod.headspace.MariShop.stage(player.server) == com.omori.omorimod.headspace.MariShop.Stage.NONE;
        });
        commands(1, "vastforest story visited", forestTp(105, 6.5F, 37F, 3, 180, 10));
        step(1, () -> mc.setScreen(null));
        serverCheck(30, "(\"Mari?\" following OMORI at the train station)", player -> {
            com.omori.omorimod.headspace.MariStory.summonFor(player);
            LOGGER.info("[OMORITEST] advice: {}", shopAdvice.apply(player));
            return shopAdvice.apply(player).equals(List.of("lemonade"));
        });
        serverCheck(10, "(OMORI by the WATERMELON, \"Mari?\" with it)", player -> {
            Vec3 m = com.omori.omorimod.headspace.MariShop.melon();
            maris(player).get(0).teleportTo(m.x + 1.5, m.y, m.z + 4);
            player.teleportTo(player.serverLevel(), m.x, m.y, m.z + 3.5, 180, 10);
            return true;
        });
        serverUntil(40, "her stand: \"OMORI, check this out!\" from nowhere", player ->
                "lemonade".equals(com.omori.omorimod.headspace.ForestStory.playingForTests(player)));
        serverCheck(1, "...she is at it, unseen", player -> {
            var mari = maris(player).get(0);
            LOGGER.info("[OMORITEST] at the stand: invisible {}, at {} (counter {}), stage {}, no AI {}", mari.isInvisible(), mari.position(),
                    com.omori.omorimod.headspace.MariShop.behindCounter(), com.omori.omorimod.headspace.MariShop.stage(player.server), mari.isNoAi());
            LOGGER.info("[OMORITEST] ...free there: {}, HEART {}/{}", player.serverLevel().noCollision(mari), mari.getHealth(), mari.getMaxHealth());
            return mari.isInvisible() && mari.position().distanceTo(com.omori.omorimod.headspace.MariShop.behindCounter()) < 1
                    && com.omori.omorimod.headspace.MariShop.stage(player.server) == com.omori.omorimod.headspace.MariShop.Stage.STAND;
        });
        until(120, "...OMORI looking about for her, turned away from the stand", () -> com.omori.omorimod.client.ForestStoryClient.lookingAboutForTests()
                && sceneLineIs("headspace.omori.story.lemonade.0"));
        step(30, () -> screenshot("omoritest_lemonade_call.png"));
        advance("headspace.omori.story.lemonade.0");
        until(300, "...her glitch at the stand, OMORI turned to it: there she is behind the counter", () -> sceneLineIs("headspace.omori.story.lemonade.1"));
        serverCheck(1, "...seen now", player -> !maris(player).get(0).isInvisible()
                && maris(player).get(0).getHealth() == maris(player).get(0).getMaxHealth() && !maris(player).get(0).isToast());
        step(5, () -> screenshot("omoritest_lemonade_welcome.png"));
        advance("headspace.omori.story.lemonade.1");
        until(120, "...half price for her great brother", () -> sceneLineIs("headspace.omori.story.lemonade.2"));
        step(5, () -> screenshot("omoritest_lemonade_discount.png"));
        advance("headspace.omori.story.lemonade.2");
        until(120, "(the beat over)", () -> scene() == null);
        serverCheck(2, "ADVICE now: have a lemonade", player -> shopAdvice.apply(player).equals(List.of("lemonade_stand")));
        // Walking away without one: back to the stand, "come back!".
        serverCheck(1, "(OMORI walking away without a lemonade)", player -> {
            Vec3 stand = com.omori.omorimod.headspace.MariShop.behindCounter();
            player.teleportTo(player.serverLevel(), stand.x, player.getY(), stand.z + 17, 0, 10);
            return true;
        });
        serverUntil(40, "...pulled back to the stand: \"OMORI, come back!\"", player -> {
            Vec3 stand = com.omori.omorimod.headspace.MariShop.behindCounter();
            return Math.hypot(player.getX() - stand.x, player.getZ() - stand.z) < 12
                    && "lemonade_back".equals(com.omori.omorimod.headspace.ForestStory.playingForTests(player));
        });
        until(60, "...said", () -> sceneLineIs("headspace.omori.story.lemonade_back.0"));
        step(5, () -> screenshot("omoritest_lemonade_come_back.png"));
        advance("headspace.omori.story.lemonade_back.0");
        until(60, "(over)", () -> scene() == null);
        // Her stand: 5 lemonades, the first free, the next ones 75.
        // (As a player does it: from as near as the counter lets OMORI stand, a right click on her.)
        serverCheck(1, "OMORI before her counter, she behind it (behind its model; in OMORI's reach)", player -> {
            var mari = maris(player).get(0);
            // (Its counter: drawn from its front back STAND_DEPTH.)
            double back = com.omori.omorimod.headspace.MariShop.counter().z - com.omori.omorimod.headspace.HsMap.STAND_DEPTH;
            double z = mari.getZ() + 0.6;
            while (z < mari.getZ() + 8 && !player.serverLevel().noCollision(player, player.getDimensions(player.getPose())
                    .makeBoundingBox(mari.getX(), player.getY(), z))) {
                z += 0.05;
            }
            player.teleportTo(player.serverLevel(), mari.getX(), player.getY(), z, 180, 0);
            LOGGER.info("[OMORITEST] ...as near as OMORI stands: {} from her; her back to the counter's: {}", String.format("%.2f", z - mari.getZ()),
                    String.format("%.2f", back - mari.getBoundingBox().maxZ));
            return mari.getBoundingBox().maxZ <= back && z - mari.getZ() < 2.6;
        });
        step(3, () -> faceMari(true));
        step(2, () -> LOGGER.info("[OMORITEST] ...clicked: {}", clickMari()));
        until(60, "her stand's shop: 5 lemonades, the first free", () -> mc.screen instanceof com.omori.omorimod.client.ShopScreen s
                && s.shop().equals("lemonade") && s.entries().size() == 1 && s.entries().get(0).price() == 0 && s.entries().get(0).stock() == 5);
        step(5, () -> screenshot("omoritest_lemonade_shop.png"));
        step(1, () -> { if (mc.screen instanceof com.omori.omorimod.client.ShopScreen s) s.take(); });
        until(60, "...the first one taken free; the next ones 75", () -> mc.screen instanceof com.omori.omorimod.client.ShopScreen s
                && s.entries().get(0).price() == 75 && s.entries().get(0).stock() == 4);
        step(1, () -> { if (mc.screen instanceof com.omori.omorimod.client.ShopScreen s) s.take(); });
        serverUntil(40, "...two LEMONADES in OMORI's pockets, 75 CLAMS paid", player ->
                player.getInventory().countItem(com.omori.omorimod.pocket.PocketItem.LEMONADE.item()) == 2
                        && com.omori.omorimod.clams.ClamsUtil.get(player) == 425);
        step(1, () -> mc.setScreen(null));
        until(80, "the stand left: \"Did you like it?\"", () -> sceneLineIs("headspace.omori.story.lemonade_after.0"));
        step(5, () -> screenshot("omoritest_lemonade_after.png"));
        advance("headspace.omori.story.lemonade_after.0");
        until(60, "...her own shop: \"we will be rich in no time!\"", () -> sceneLineIs("headspace.omori.story.lemonade_after.1"));
        step(5, () -> screenshot("omoritest_lemonade_own_shop.png"));
        advance("headspace.omori.story.lemonade_after.1");
        serverUntil(80, "a blink of black: she is with OMORI again, following it", player -> {
            var mari = maris(player).get(0);
            return com.omori.omorimod.headspace.MariShop.stage(player.server) == com.omori.omorimod.headspace.MariShop.Stage.BACK
                    && player.getUUID().equals(mari.owner()) && !mari.isNoAi() && mari.distanceTo(player) < 4;
        });
        until(60, "(over)", () -> scene() == null);
        serverCheck(2, "ADVICE now: past the playground's MAILBOX", player -> shopAdvice.apply(player).equals(List.of("mailbox")));
        // Across the playground at its MAILBOX's row with her (anywhere along it: far from the MAILBOX, by the west wall): she
        // takes it.
        commands(1, forestTp(Headspace.PLAYGROUND, 8.5F, Headspace.MAILBOX_Y - 0.4F, 3, 0, 10));
        serverCheck(20, "(\"Mari?\" with OMORI on the MAILBOX's north side, not past it yet)", player -> {
            maris(player).get(0).teleportTo(player.getX() + 1, player.getY(), player.getZ() - 1);
            return com.omori.omorimod.headspace.ForestStory.playingForTests(player) == null;
        });
        serverCheck(10, "(...across its row, walking)", player -> {
            HsWorld.Placement at = HsWorld.placement(Headspace.PLAYGROUND);
            player.teleportTo(player.serverLevel(), player.getX(), player.getY(), at.blockZ(Headspace.MAILBOX_Y + 1) + 0.4, 0, 10);
            return true;
        });
        serverUntil(40, "past the MAILBOX with her: the screen black, what she does", player ->
                "mailbox_taken".equals(com.omori.omorimod.headspace.ForestStory.playingForTests(player)));
        until(120, "...\"she unscrews the MAILBOX and fits it in her picnic basket\"", () -> sceneLineIs("headspace.omori.story.mailbox_taken.0"));
        // (Gone already while OMORI sees nothing; on its screen too.)
        serverUntil(10, "...the MAILBOX gone while the screen is black", player -> {
            HsWorld.Placement at = HsWorld.placement(Headspace.PLAYGROUND);
            BlockPos box = new BlockPos(at.blockX(Headspace.MAILBOX_X), at.y() + 1 + 2 * Headspace.map(Headspace.PLAYGROUND).level(Headspace.MAILBOX_X, Headspace.MAILBOX_Y),
                    at.blockZ(Headspace.MAILBOX_Y));
            return !player.serverLevel().getBlockState(box).is(com.omori.omorimod.headspace.HeadspaceBlocks.MAILBOX.get())
                    && mc.level != null && !mc.level.getBlockState(box).is(com.omori.omorimod.headspace.HeadspaceBlocks.MAILBOX.get())
                    && sceneLineIs("headspace.omori.story.mailbox_taken.0");
        });
        step(5, () -> screenshot("omoritest_mailbox_taken.png"));
        advance("headspace.omori.story.mailbox_taken.0");
        until(80, "(over)", () -> scene() == null);
        serverUntil(40, "the playground's MAILBOX gone (in her basket)", player -> {
            Headspace.ensure(player.serverLevel(), Headspace.PLAYGROUND);
            HsWorld.Placement at = HsWorld.placement(Headspace.PLAYGROUND);
            BlockPos box = new BlockPos(at.blockX(Headspace.MAILBOX_X), at.y() + 1 + 2 * Headspace.map(Headspace.PLAYGROUND).level(Headspace.MAILBOX_X, Headspace.MAILBOX_Y),
                    at.blockZ(Headspace.MAILBOX_Y));
            return com.omori.omorimod.headspace.MariShop.stage(player.server) == com.omori.omorimod.headspace.MariShop.Stage.OPEN
                    && !player.serverLevel().getBlockState(box).is(com.omori.omorimod.headspace.HeadspaceBlocks.MAILBOX.get());
        });
        step(10, () -> screenshot("omoritest_mailbox_gone.png"));
        serverCheck(2, "ADVICE now (past PYREFLY FOREST's fear, the beach not back yet): PYREFLY FOREST, and her shop at her picnics", player -> {
            Headspace.setOvercome(player, com.omori.omorimod.headspace.HsFear.Kind.SPIDERS, true);
            List<String> says = shopAdvice.apply(player);
            Headspace.setOvercome(player, com.omori.omorimod.headspace.HsFear.Kind.SPIDERS, false);
            LOGGER.info("[OMORITEST] advice with her shop open: {}", says);
            return says.contains("shop") && says.contains("pyrefly");
        });
        // At her picnic, her MAILBOX: SNACKS and TOYS for OMORI's level at OMORI's prices.
        serverCheck(1, "(her picnic)", player -> {
            com.omori.omorimod.headspace.MariPicnic.start(player, maris(player).get(0));
            return com.omori.omorimod.headspace.MariPicnic.stage(maris(player).get(0)) == com.omori.omorimod.headspace.MariPicnic.Stage.GOING;
        });
        for (int i = 0; i < 30; i++) {
            step(10, () -> faceMari(false));
        }
        serverUntil(200, "her picnic made: her MAILBOX in a corner of it", player -> {
            return com.omori.omorimod.headspace.MariPicnic.stage(maris(player).get(0)) == com.omori.omorimod.headspace.MariPicnic.Stage.COMPLETE
                    && !player.serverLevel().getEntitiesOfClass(com.omori.omorimod.headspace.MariMailboxEntity.class, player.getBoundingBox().inflate(32)).isEmpty();
        });
        step(1, () -> faceMari(true));
        step(20, () -> screenshot("omoritest_mari_mailbox.png"));
        double[] boxAt = new double[3];
        serverCheck(1, "(where her MAILBOX is)", player -> {
            var box = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.headspace.MariMailboxEntity.class, player.getBoundingBox().inflate(32)).get(0);
            boxAt[0] = box.getX();
            boxAt[1] = box.getY();
            boxAt[2] = box.getZ();
            return true;
        });
        step(1, () -> com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(new Vec3(boxAt[0] + 5, boxAt[1] + 6, boxAt[2] + 5),
                new Vec3(boxAt[0], boxAt[1] + 0.8, boxAt[2]))));
        step(4, () -> screenshot("omoritest_mari_mailbox_close.png"));
        step(1, () -> com.omori.omorimod.client.CameraFix.cameraOn(mc.player));
        serverCheck(1, "(her MAILBOX used)", player -> {
            var box = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.headspace.MariMailboxEntity.class, player.getBoundingBox().inflate(32)).get(0);
            box.interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            return true;
        });
        until(60, "her shop: 10 things at OMORI's prices (a sale day: less), each a few", () -> mc.screen instanceof com.omori.omorimod.client.ShopScreen s
                && s.shop().equals("mari") && s.entries().size() == 10 && s.entries().stream().allMatch(e -> e.stock() >= 1 && e.price() >= 1));
        step(5, () -> screenshot("omoritest_mari_shop.png"));
        int[] firstStock = {0};
        step(1, () -> {
            if (!(mc.screen instanceof com.omori.omorimod.client.ShopScreen s)) return;
            LOGGER.info("[OMORITEST] her shop today: {}", s.entries().stream().map(e -> e.item().getHoverName().getString() + " " + e.price() + " x" + e.stock()).toList());
            firstStock[0] = s.entries().get(0).stock();
            s.choose(0);
            s.take();
        });
        until(60, "...one taken: one fewer", () -> mc.screen instanceof com.omori.omorimod.client.ShopScreen s && s.entries().get(0).stock() == firstStock[0] - 1);
        serverCheck(1, "her goods: from OMORI's level's WATERMELONS (level 5: the first stage's), at OMORI's prices", player -> {
            var goods = com.omori.omorimod.headspace.MariShop.goods(player);
            var first = com.omori.omorimod.melon.WatermelonLoot.items(com.omori.omorimod.melon.WatermelonLoot.Stage.ONE).stream().map(e -> e.thing()).toList();
            return goods.size() == 10 && goods.stream().allMatch(g -> first.contains(g.item()));
        });
        step(1, () -> mc.setScreen(null));
        commands(5, "time add 24000", "omoriexp @s level 40");
        serverCheck(2, "a day on: everything back (and at level 40, the last stage's goods)", player -> {
            var goods = com.omori.omorimod.headspace.MariShop.goods(player);
            var last = new java.util.HashSet<com.omori.omorimod.pocket.PocketItem>();
            for (var st : new com.omori.omorimod.melon.WatermelonLoot.Stage[]{com.omori.omorimod.melon.WatermelonLoot.Stage.THREE, com.omori.omorimod.melon.WatermelonLoot.Stage.FOUR}) {
                com.omori.omorimod.melon.WatermelonLoot.items(st).forEach(e -> last.add(e.thing()));
            }
            LOGGER.info("[OMORITEST] her shop at level 40: {}", goods.stream().map(g -> g.item().id() + " " + g.price() + " x" + g.stock()).toList());
            return goods.stream().allMatch(g -> last.contains(g.item()));
        });
        commands(1, "mari reset", "clear @s", "effect clear @s", "omoriexp @s set 0", "clams @s set 0", "vastforest unlock beach");
        serverCheck(1, "(MARI's shop from the start again)", player -> {
            com.omori.omorimod.headspace.MariShop.reset(player.server);
            return true;
        });

        section("spawn_egg_levels");
        // The mod's spawn eggs say what OMORI level their foes are to be faced at; SOMETHING's doesn't.
        String[][] eggs = {{"glitch_sprout_mole", "1", "4"}, {"glitch_rabbit", "42", "50"}, {"something_in_the_dark", "40", "46"},
                {"something_cindi", "35", "45"}, {"something", "", ""}};
        for (String[] egg : eggs) {
            step(1, () -> {
                var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("omori", egg[0] + "_spawn_egg"));
                var lines = new net.minecraft.world.item.ItemStack(item).getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(mc.level), mc.player,
                        net.minecraft.world.item.TooltipFlag.Default.NORMAL);
                String text = lines.stream().map(Component::getString).toList().toString();
                String wanted = egg[1].isEmpty() ? null : Component.translatable("item.omori.spawn_egg.levels", Integer.parseInt(egg[1]), Integer.parseInt(egg[2])).getString();
                LOGGER.info("[OMORITEST] {} egg: {}", egg[0], text);
                check(egg[0] + "'s egg: " + (wanted == null ? "no level (SOMETHING)" : wanted), wanted == null
                        ? lines.stream().noneMatch(l -> l.getContents() instanceof TranslatableContents t && t.getKey().startsWith("item.omori.spawn_egg.level"))
                        && lines.size() >= 1
                        : text.contains(wanted));
            });
        }
        step(1, () -> mc.player.getInventory().setItem(1, new net.minecraft.world.item.ItemStack(
                net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("omori", "glitch_bug_bunny_spawn_egg")))));
        step(1, () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        step(5, () -> {
            // (The mouse over the egg: its tooltip.)
            var screen = (net.minecraft.client.gui.screens.inventory.InventoryScreen) mc.screen;
            double guiScale = mc.getWindow().getGuiScale();
            int left = (screen.width - 176) / 2, top = (screen.height - 166) / 2;
            org.lwjgl.glfw.GLFW.glfwSetCursorPos(mc.getWindow().getWindow(), (left + 8 + 18 + 8) * guiScale, (top + 142 + 8) * guiScale);
            try {
                for (String name : new String[]{"xpos", "ypos"}) {
                    var field = net.minecraft.client.MouseHandler.class.getDeclaredField(name);
                    field.setAccessible(true);
                    field.setDouble(mc.mouseHandler, name.equals("xpos") ? (left + 8 + 18 + 8) * guiScale : (top + 142 + 8) * guiScale);
                }
            } catch (ReflectiveOperationException e) {
                LOGGER.warn("[OMORITEST] no mouse to move", e);
            }
        });
        step(5, () -> screenshot("omoritest_spawn_egg_levels.png"));
        step(1, () -> {
            mc.setScreen(null);
            mc.player.getInventory().setItem(1, net.minecraft.world.item.ItemStack.EMPTY);
        });

        section("glitch_rifts");
        // The crops restored: GLITCH RIFTS tear into the Overworld near players. One in front of OMORI: outlined 2 s
        // (screen erroring, camera shaking), then torn in (the forest's blocks there, its art drawn), its glitches coming
        // as long as someone is near (no set number: beaten, more come), a few at a time; gone again (nobody near, or
        // its time up), everything as it was.
        int[] riftId = {0};
        java.util.Map<Long, BlockState> riftBefore = new java.util.HashMap<>();
        double[] riftAt = new double[3];
        java.util.function.Function<ServerPlayer, com.omori.omorimod.rift.GlitchRift> rift = player ->
                com.omori.omorimod.rift.GlitchRifts.byId(player.server, riftId[0]);
        // (Only the crops' rifts, none coming by themselves until asked for; each with its WATERMELON.)
        serverCheck(1, "(rift.melonChance 1)", player -> {
            com.omori.omorimod.glitch.GlitchConfig.RIFT_MELON_CHANCE.set(1.0);
            return true;
        });
        commands(1, "vastforest lock all", "vastforest unlock crops", "gamemode survival", "mari reset", "effect give @s minecraft:resistance 600 4 true",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0", "rift clear");
        // (A clean field all round: grass, nothing on it; no bare earth for grass to spread onto while it is there.)
        commands(20, "execute in minecraft:overworld run fill 965 -60 975 1036 -50 1012 air",
                "execute in minecraft:overworld run fill 965 -60 1013 1036 -50 1050 air",
                "execute in minecraft:overworld run fill 965 -62 975 1036 -62 1050 dirt",
                "execute in minecraft:overworld run fill 965 -61 975 1036 -61 1050 grass_block", "kill @e[type=!player,distance=..80]");
        serverCheck(10, "a rift of the crops in front of OMORI: outlined first, nothing taken yet", player -> {
            com.omori.omorimod.rift.GlitchRifts.nextForTests(player, player.serverLevel().getGameTime() + 100000);
            var made = com.omori.omorimod.rift.GlitchRifts.openNear(player, com.omori.omorimod.headspace.ForestSegments.Segment.CROPS, true);
            if (made == null) {
                return false;
            }
            riftId[0] = made.id;
            // What was there before, to see it all put back.
            for (int x = made.originX - 1; x <= made.originX + 2 * made.w; x++) {
                for (int z = made.originZ - 1; z <= made.originZ + 2 * made.h; z++) {
                    for (int y = made.floorY - 2; y <= made.floorY + 20; y++) {
                        BlockPos p = new BlockPos(x, y, z);
                        riftBefore.put(p.asLong(), player.serverLevel().getBlockState(p));
                    }
                }
            }
            double d = made.distanceTo(player.getX(), player.getZ());
            LOGGER.info("[OMORITEST] rift #{}: map {} tiles {},{} {}x{} ({} of them), at {} {} {}, {} blocks off", made.id, made.map, made.x0, made.y0,
                    made.w, made.h, made.size(), made.originX, made.floorY, made.originZ, d);
            // (OMORI turned to it.)
            player.connection.teleport(player.getX(), player.getY(), player.getZ(),
                    (float) Math.toDegrees(Math.atan2(-(made.centreX() - player.getX()), made.centreZ() - player.getZ())), 25);
            return made.phase == com.omori.omorimod.rift.GlitchRift.Phase.MARKED && made.size() >= 24 && d >= 8 && d <= 30 && made.taken() == 0;
        });
        step(8, () -> {
            Integer phase = com.omori.omorimod.client.RiftClient.riftsForTests().get(riftId[0]);
            check("...the client sees it outlined; its screen erroring, its camera shaking", phase != null && phase == 0
                    && com.omori.omorimod.client.ForestStoryClient.screenErrors() > 0 && com.omori.omorimod.client.CameraShake.shaking());
            screenshot("omoritest_glitch_rifts_marked.png");
        });
        serverCheck(com.omori.omorimod.rift.GlitchRifts.MARK_TICKS, "2 s on: torn in, the forest's floor where the Overworld's ground was", player -> {
            var r = rift.apply(player);
            if (r == null) return false;
            int floors = 0, tiles = 0;
            for (int ty = r.y0; ty < r.y0 + r.h; ty++) {
                for (int tx = r.x0; tx < r.x0 + r.w; tx++) {
                    if (!r.owns(tx, ty)) continue;
                    tiles++;
                    if (player.serverLevel().getBlockState(new BlockPos(r.blockX(tx), r.floorY, r.blockZ(ty)))
                            .is(com.omori.omorimod.headspace.HeadspaceBlocks.FLOOR.get())) floors++;
                }
            }
            LOGGER.info("[OMORITEST] rift {}: {} of its {} tiles floored, {} blocks taken", r.phase, floors, tiles, r.taken());
            riftAt[0] = r.centreX();
            riftAt[1] = r.floorY;
            riftAt[2] = r.centreZ();
            return r.phase == com.omori.omorimod.rift.GlitchRift.Phase.OPEN && floors == tiles && r.taken() > 0;
        });
        // (rift.melonChance 1 here:) a WATERMELON in it, of its level's stage (the crops' moles: the first).
        serverCheck(1, "...a WATERMELON in it, of its level (the crops': SANDÍA I)", player -> {
            var r = rift.apply(player);
            List<String> melons = new ArrayList<>();
            for (int x = r.originX; x < r.originX + 2 * r.w; x++) {
                for (int z = r.originZ; z < r.originZ + 2 * r.h; z++) {
                    for (int y = r.floorY + 1; y <= r.floorY + 6; y++) {
                        BlockState state = player.serverLevel().getBlockState(new BlockPos(x, y, z));
                        if (state.getBlock() instanceof com.omori.omorimod.melon.WatermelonBlock) melons.add(state.getBlock() + " at " + x + " " + y + " " + z);
                    }
                }
            }
            LOGGER.info("[OMORITEST] ...melons in it: {}", melons);
            return melons.size() == 1 && melons.get(0).startsWith(com.omori.omorimod.melon.WatermelonBlocks.WATERMELONS.get(0).get().toString());
        });
        step(25, () -> {
            Integer phase = com.omori.omorimod.client.RiftClient.riftsForTests().get(riftId[0]);
            check("...the client draws it there", phase != null && phase == 1 && com.omori.omorimod.client.RiftClient.drawn > 0);
            screenshot("omoritest_glitch_rifts_open.png");
        });
        // (A look from above.)
        step(1, () -> com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(new Vec3(riftAt[0] - 18, riftAt[1] + 18, riftAt[2] - 18),
                new Vec3(riftAt[0], riftAt[1] + 1, riftAt[2]))));
        step(4, () -> screenshot("omoritest_glitch_rifts_above.png"));
        step(1, () -> com.omori.omorimod.client.CameraFix.cameraOn(mc.player));
        // Its glitches: the crops' (LOST SPROUT MOLES), a few at a time, more as they are beaten.
        serverCheck(com.omori.omorimod.rift.GlitchRifts.SPAWN_EVERY + 20, "its glitches come out of it: the crops' moles", player -> {
            var r = rift.apply(player);
            var glitches = r == null ? List.<com.omori.omorimod.glitch.GlitchMob>of() : com.omori.omorimod.rift.GlitchRifts.glitches(player.serverLevel(), r);
            LOGGER.info("[OMORITEST] its glitches: {}", glitches.stream().map(g -> g.kind() + " at " + g.blockPosition()).toList());
            return !glitches.isEmpty() && glitches.stream().allMatch(g -> g.kind() == com.omori.omorimod.glitch.GlitchKind.SPROUT_MOLE);
        });
        step(5, () -> screenshot("omoritest_glitch_rifts_mole.png"));
        for (int round = 0; round < 2; round++) {
            serverCheck(1, "(its glitches beaten)", player -> {
                com.omori.omorimod.rift.GlitchRifts.glitches(player.serverLevel(), rift.apply(player)).forEach(net.minecraft.world.entity.Entity::discard);
                return true;
            });
            serverCheck(com.omori.omorimod.rift.GlitchRifts.SPAWN_EVERY + 20, "...and more come (no set number of them to run out)", player ->
                    !com.omori.omorimod.rift.GlitchRifts.glitches(player.serverLevel(), rift.apply(player)).isEmpty());
        }
        serverCheck(com.omori.omorimod.rift.GlitchRifts.SPAWN_EVERY * 3 + 20, "never more than a few at a time", player -> {
            int n = com.omori.omorimod.rift.GlitchRifts.glitches(player.serverLevel(), rift.apply(player)).size();
            LOGGER.info("[OMORITEST] its glitches about: {}", n);
            return n >= 2 && n <= com.omori.omorimod.glitch.GlitchConfig.riftMostAlive();
        });
        serverCheck(1, "no other rift comes this near one", player ->
                com.omori.omorimod.rift.GlitchRifts.openNear(player, com.omori.omorimod.headspace.ForestSegments.Segment.CROPS, false) == null);
        // Gone (its time up): glitching away, then everything put back as it was, its glitches gone.
        serverCheck(1, "its time up: it goes", player -> {
            var r = rift.apply(player);
            r.until = player.serverLevel().getGameTime();
            return true;
        });
        step(4, () -> {
            Integer phase = com.omori.omorimod.client.RiftClient.riftsForTests().get(riftId[0]);
            check("...glitching away", phase != null && phase == 2);
            screenshot("omoritest_glitch_rifts_closing.png");
        });
        serverCheck(com.omori.omorimod.rift.GlitchRifts.CLOSE_TICKS, "...gone: every block put back as it was, its glitches gone", player -> {
            int changed = 0;
            for (java.util.Map.Entry<Long, BlockState> e : riftBefore.entrySet()) {
                if (!player.serverLevel().getBlockState(BlockPos.of(e.getKey())).equals(e.getValue())) {
                    if (changed++ < 8) LOGGER.info("[OMORITEST] not as it was: {} {} -> {}", BlockPos.of(e.getKey()), e.getValue(),
                            player.serverLevel().getBlockState(BlockPos.of(e.getKey())));
                }
            }
            long left = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.glitch.GlitchMob.class, player.getBoundingBox().inflate(80),
                    g -> g.getPersistentData().contains(com.omori.omorimod.rift.GlitchRifts.TAG)).size();
            LOGGER.info("[OMORITEST] after it: {} blocks not as they were, {} of its glitches left", changed, left);
            return rift.apply(player) == null && changed == 0 && left == 0;
        });
        step(2, () -> check("...and the client lets it go", !com.omori.omorimod.client.RiftClient.riftsForTests().containsKey(riftId[0])));
        step(1, () -> screenshot("omoritest_glitch_rifts_after.png"));
        // They come by themselves near a player in survival, every few minutes (here: now).
        serverCheck(1, "(the next one near OMORI due now)", player -> {
            com.omori.omorimod.rift.GlitchRifts.nextForTests(player, player.serverLevel().getGameTime());
            return true;
        });
        serverCheck(30, "one comes near OMORI by itself", player -> {
            var all = com.omori.omorimod.rift.GlitchRifts.rifts(player.server);
            if (all.size() != 1) return false;
            riftId[0] = all.get(0).id;
            return all.get(0).distanceTo(player.getX(), player.getZ()) <= 30;
        });
        // Nobody near it a while: it goes (here: as if it had been 2 minutes).
        serverCheck(com.omori.omorimod.rift.GlitchRifts.MARK_TICKS + 5, "(torn in; nobody near it for 2 minutes)", player -> {
            var r = rift.apply(player);
            if (r == null || r.phase != com.omori.omorimod.rift.GlitchRift.Phase.OPEN) return false;
            r.lastNear = player.serverLevel().getGameTime() - com.omori.omorimod.rift.GlitchRifts.EMPTY_TICKS - 40;
            // (OMORI away from it, out of NEAR.)
            player.teleportTo(player.serverLevel(), r.centreX() + 120, -60, r.centreZ(), 0, 0);
            return true;
        });
        serverCheck(5 + com.omori.omorimod.rift.GlitchRifts.CLOSE_TICKS, "...it goes by itself", player -> rift.apply(player) == null);
        // None while the crops aren't there, nor round a player in creative.
        commands(1, "vastforest lock all", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        serverCheck(1, "(due now)", player -> {
            com.omori.omorimod.rift.GlitchRifts.nextForTests(player, player.serverLevel().getGameTime());
            return true;
        });
        serverCheck(40, "none with the crops not restored", player -> com.omori.omorimod.rift.GlitchRifts.rifts(player.server).isEmpty());
        commands(1, "vastforest unlock crops", "gamemode creative");
        serverCheck(1, "(due now)", player -> {
            com.omori.omorimod.rift.GlitchRifts.nextForTests(player, player.serverLevel().getGameTime());
            return true;
        });
        serverCheck(40, "none round a player in creative", player -> com.omori.omorimod.rift.GlitchRifts.rifts(player.server).isEmpty());
        // The pinwheels restored too: their rifts the likeliest (the highest), with their glitches (FOREST BUNNIES, moles)
        // and a WATERMELON of their stage; KITE KID's kite and a picnic's food not torn in with them.
        commands(1, "gamemode survival", "rift clear", "vastforest unlock train", "vastforest unlock windmills", "kill @e[type=!player,distance=..80]",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        serverCheck(1, "the pinwheels' rifts: the likeliest now (6 in 10)", player -> {
            var open = com.omori.omorimod.rift.GlitchRifts.unlocked(player.server);
            var random = net.minecraft.util.RandomSource.create(7);
            int pinwheels = 0;
            for (int i = 0; i < 10000; i++) {
                if (com.omori.omorimod.rift.GlitchRifts.pick(open, random).segment() == com.omori.omorimod.headspace.ForestSegments.Segment.WINDMILLS) pinwheels++;
            }
            LOGGER.info("[OMORITEST] rifts from {}: the pinwheels' {} of 10000", open.stream().map(s -> s.segment().id()).toList(), pinwheels);
            return open.size() == 3 && open.get(2).segment() == com.omori.omorimod.headspace.ForestSegments.Segment.WINDMILLS
                    && pinwheels > 5700 && pinwheels < 6300;
        });
        serverCheck(10, "a rift of the pinwheels in front of OMORI", player -> {
            com.omori.omorimod.rift.GlitchRifts.nextForTests(player, player.serverLevel().getGameTime() + 100000);
            var made = com.omori.omorimod.rift.GlitchRifts.openNear(player, com.omori.omorimod.headspace.ForestSegments.Segment.WINDMILLS, true);
            if (made == null) return false;
            riftId[0] = made.id;
            LOGGER.info("[OMORITEST] the pinwheels' rift #{}: map {} tiles {},{} {}x{}", made.id, made.map, made.x0, made.y0, made.w, made.h);
            player.connection.teleport(player.getX(), player.getY(), player.getZ(),
                    (float) Math.toDegrees(Math.atan2(-(made.centreX() - player.getX()), made.centreZ() - player.getZ())), 25);
            return made.map == 99 || made.map == 100;
        });
        serverCheck(com.omori.omorimod.rift.GlitchRifts.MARK_TICKS + 5, "...torn in: a WATERMELON of its stage in it, no kite nor picnic", player -> {
            var r = rift.apply(player);
            if (r == null || r.phase != com.omori.omorimod.rift.GlitchRift.Phase.OPEN) return false;
            net.minecraft.world.level.block.Block stageMelon = com.omori.omorimod.melon.WatermelonBlocks.WATERMELONS.get(com.omori.omorimod.melon.WatermelonLoot.Stage
                    .forLevel(com.omori.omorimod.glitch.GlitchSpawner.mostLevelAt(r.map)).ordinal()).get();
            int melons = 0, odd = 0;
            for (int x = r.originX; x < r.originX + 2 * r.w; x++) {
                for (int z = r.originZ; z < r.originZ + 2 * r.h; z++) {
                    for (int y = r.floorY; y <= r.floorY + 12; y++) {
                        BlockState state = player.serverLevel().getBlockState(new BlockPos(x, y, z));
                        if (state.is(stageMelon)) melons++;
                        if (state.is(com.omori.omorimod.headspace.HeadspaceBlocks.KITE.get()) || state.is(com.omori.omorimod.headspace.HeadspaceBlocks.PICNIC.get())) odd++;
                    }
                }
            }
            LOGGER.info("[OMORITEST] ...its melons of {}: {}, kite or picnic blocks: {}", stageMelon, melons, odd);
            return melons == 1 && odd == 0;
        });
        step(25, () -> screenshot("omoritest_glitch_rifts_pinwheels.png"));
        serverCheck(com.omori.omorimod.rift.GlitchRifts.SPAWN_EVERY + 20, "...its glitches come out of it: the pinwheels' (FOREST BUNNIES, moles)", player -> {
            var r = rift.apply(player);
            var glitches = r == null ? List.<com.omori.omorimod.glitch.GlitchMob>of() : com.omori.omorimod.rift.GlitchRifts.glitches(player.serverLevel(), r);
            LOGGER.info("[OMORITEST] its glitches: {}", glitches.stream().map(g -> g.kind() + " at " + g.blockPosition()).toList());
            return !glitches.isEmpty() && glitches.stream().allMatch(g -> g.kind() == com.omori.omorimod.glitch.GlitchKind.FOREST_BUNNY
                    || g.kind() == com.omori.omorimod.glitch.GlitchKind.SPROUT_MOLE);
        });
        step(5, () -> screenshot("omoritest_glitch_rifts_pinwheels_glitch.png"));
        commands(1, "gamemode survival", "rift clear", "vastforest unlock all", "effect clear @s");
        serverCheck(1, "(rift.melonChance as it was)", player -> {
            com.omori.omorimod.glitch.GlitchConfig.RIFT_MELON_CHANCE.set(0.25);
            return true;
        });

        section("rift_forest_melons");
        // A rift over the train station's CHARM WATERMELON (melon/ForestMelons: the Vast Forest's, once only): the forest's
        // blocks torn in with it, but not that (smashed in the Overworld, it would be there again with every rift).
        int[] forestRift = {-1};
        var charmSpot = com.omori.omorimod.melon.ForestMelons.SPOTS.get(0);
        serverCheck(1, "(rift.melonChance 0; the forest's melons back)", player -> {
            com.omori.omorimod.glitch.GlitchConfig.RIFT_MELON_CHANCE.set(0.0);
            com.omori.omorimod.melon.ForestMelons.resetForTests(player.server);
            return true;
        });
        commands(1, "vastforest unlock all", "gamemode survival", "mari reset", "effect give @s minecraft:resistance 600 4 true",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0", "rift clear");
        commands(20, "execute in minecraft:overworld run fill 965 -60 975 1036 -50 1012 air",
                "execute in minecraft:overworld run fill 965 -60 1013 1036 -50 1050 air",
                "execute in minecraft:overworld run fill 965 -62 975 1036 -62 1050 dirt",
                "execute in minecraft:overworld run fill 965 -61 975 1036 -61 1050 grass_block", "kill @e[type=!player,distance=..80]");
        serverCheck(1, "a rift of the train station over its CHARM WATERMELON's tile", player -> {
            com.omori.omorimod.rift.GlitchRifts.nextForTests(player, player.serverLevel().getGameTime() + 100000);
            for (int attempt = 0; attempt < 400; attempt++) {
                var made = com.omori.omorimod.rift.GlitchRifts.openNear(player, com.omori.omorimod.headspace.ForestSegments.Segment.TRAIN, true);
                if (made == null) continue;
                if (made.map == charmSpot.map() && made.owns(charmSpot.tx(), charmSpot.ty())) {
                    forestRift[0] = made.id;
                    LOGGER.info("[OMORITEST] rift #{} of map {} over tile {},{} ({} tries)", made.id, made.map, charmSpot.tx(), charmSpot.ty(), attempt + 1);
                    return true;
                }
                com.omori.omorimod.rift.GlitchRifts.removeNow(player.serverLevel(), made);
            }
            return false;
        });
        serverCheck(com.omori.omorimod.rift.GlitchRifts.MARK_TICKS + 5, "...torn in: the forest's blocks, but not its CHARM WATERMELON", player -> {
            var r = com.omori.omorimod.rift.GlitchRifts.byId(player.server, forestRift[0]);
            if (r == null) return false;
            BlockPos at = new BlockPos(r.blockX(charmSpot.tx()) + charmSpot.dx(),
                    r.floorY + 1 + 2 * Headspace.map(charmSpot.map()).level(charmSpot.tx(), charmSpot.ty()), r.blockZ(charmSpot.ty()) + charmSpot.dz());
            BlockState there = player.serverLevel().getBlockState(at);
            BlockState forest = player.server.getLevel(Headspace.LEVEL).getBlockState(com.omori.omorimod.melon.ForestMelons.pos(charmSpot));
            LOGGER.info("[OMORITEST] rift {}: {} at {}; in the forest {}", r.phase, there, at, forest);
            return r.phase == com.omori.omorimod.rift.GlitchRift.Phase.OPEN && r.taken() > 0
                    && forest.getBlock() instanceof com.omori.omorimod.melon.WatermelonBlock && !(there.getBlock() instanceof com.omori.omorimod.melon.WatermelonBlock);
        });
        commands(1, "rift clear", "effect clear @s");
        serverCheck(1, "(rift.melonChance as it was)", player -> {
            com.omori.omorimod.glitch.GlitchConfig.RIFT_MELON_CHANCE.set(0.25);
            return true;
        });

        section("tutorial_moles");
        // The crops' three LOST SPROUT MOLES of OMORI's (ANGRY, HAPPY, SAD, where its were): there with the crops, each until
        // it is beaten (never two of one), three times a mole's CLAMS and EXP; beaten, not again.
        java.util.function.BiFunction<ServerPlayer, String, com.omori.omorimod.glitch.GlitchMob> tutorialMole = (player, id) ->
                player.serverLevel().getEntitiesOfClass(com.omori.omorimod.glitch.GlitchMob.class, player.getBoundingBox().inflate(80),
                        m -> m.isAlive() && com.omori.omorimod.glitch.TutorialMoles.of(m) != null
                                && com.omori.omorimod.glitch.TutorialMoles.of(m).id().equals(id)).stream().findFirst().orElse(null);
        int[] beforeMole = new int[3];
        commands(1, "class @s omori", "gamemode survival", "difficulty normal", "vastforest unlock all", "clear @s",
                "effect give @s minecraft:resistance 900 4 true", "clams @s set 0", "omoriexp @s level 5");
        serverCheck(1, "(none of them yet, none beaten)", player -> {
            com.omori.omorimod.glitch.TutorialMoles.resetForTests(player.server);
            return true;
        });
        commands(1, forestTp(com.omori.omorimod.glitch.TutorialMoles.MAP, 15.5F, 25.5F, 3, 120, 20));
        for (com.omori.omorimod.glitch.TutorialMoles.Mole mole : com.omori.omorimod.glitch.TutorialMoles.MOLES) {
            if (!mole.id().equals("angry")) {
                // (Over to where it is.)
                commands(1, forestTp(com.omori.omorimod.glitch.TutorialMoles.MAP, mole.tx() - 1.5F, mole.ty() + 2.5F, 3, 150, 20));
            }
            serverUntil(80, "the " + mole.emotion() + " one there, where OMORI's was: three times a mole's CLAMS and EXP, staying", player -> {
                var m = tutorialMole.apply(player, mole.id());
                if (m == null) return false;
                LOGGER.info("[OMORITEST] ...{} at {} ({} off its tile), level {}, emotion {}, times {}, persistent {}", mole.id(), m.position(),
                        String.format("%.1f", m.position().distanceTo(com.omori.omorimod.glitch.TutorialMoles.spot(mole))), m.omoriLevel(),
                        com.omori.omorimod.emotion.EmotionUtil.get(m), m.rewardTimes(), m.isPersistenceRequired());
                return m instanceof com.omori.omorimod.glitch.GlitchSproutMole && com.omori.omorimod.emotion.EmotionUtil.get(m) == mole.emotion()
                        && m.rewardTimes() == 3 && m.isPersistenceRequired() && m.position().distanceTo(com.omori.omorimod.glitch.TutorialMoles.spot(mole)) < 8;
            });
            serverCheck(1, "...only that one of them near", player -> com.omori.omorimod.glitch.TutorialMoles.MOLES.stream()
                    .filter(other -> tutorialMole.apply(player, other.id()) != null).count() == 1);
            until(40, "...seen " + mole.emotion() + " (OMORI's screen)", () -> mc.level != null && mc.player != null
                    && mc.level.getEntitiesOfClass(com.omori.omorimod.glitch.GlitchSproutMole.class, mc.player.getBoundingBox().inflate(80),
                    m -> com.omori.omorimod.emotion.EmotionUtil.get(m) == mole.emotion()).size() >= 1);
            if (mole.id().equals("happy")) {
                serverCheck(1, "...never two of one: another HAPPY one doesn't come into the world", player -> {
                    var copy = com.omori.omorimod.glitch.GlitchEntities.type(com.omori.omorimod.glitch.GlitchKind.SPROUT_MOLE).create(player.serverLevel());
                    copy.getPersistentData().putString("omori:tutorial_mole", "happy");
                    copy.moveTo(player.getX(), player.getY(), player.getZ(), 0, 0);
                    return !player.serverLevel().addFreshEntity(copy);
                });
            }
            step(5, () -> faceTutorialMole(mole.emotion()));
            step(5, () -> screenshot("omoritest_tutorial_mole_" + mole.id() + ".png"));
            // Beaten by OMORI: three times what such a mole gives.
            serverCheck(1, "(OMORI beats it)", player -> {
                var m = tutorialMole.apply(player, mole.id());
                beforeMole[0] = ClamsUtil.get(player);
                beforeMole[1] = OmoriExp.getTotal(player);
                beforeMole[2] = ClamsUtil.worth(m);
                m.setHealth(1);
                // (A HAPPY OMORI misses now and then.)
                for (int i = 0; i < 20 && m.isAlive(); i++) {
                    m.invulnerableTime = 0;
                    m.hurt(player.damageSources().playerAttack(player), 1000);
                }
                return !m.isAlive();
            });
            serverCheck(2, "...three times its CLAMS and EXP", player -> {
                var charm = com.omori.omorimod.charm.CharmUtil.worn(player);
                int[] gives = com.omori.omorimod.glitch.GlitchKind.SPROUT_MOLE.gives(mole.emotion(), com.omori.omorimod.glitch.GlitchKind.SPROUT_MOLE.fewestLevel());
                int oneClams = (beforeMole[2] + gives[1]) * (charm != null && charm.has(com.omori.omorimod.charm.CharmEffect.CLAMS_X2) ? 2 : 1);
                int oneExp = (int) Math.round(gives[0] * (charm == null ? 1 : charm.expMultiplier()));
                int gotClams = ClamsUtil.get(player) - beforeMole[0], gotExp = OmoriExp.getTotal(player) - beforeMole[1];
                LOGGER.info("[OMORITEST] ...{}: {} CLAMS (one mole: {}), {} EXP (one mole: {})", mole.id(), gotClams, oneClams, gotExp, oneExp);
                return gotClams == 3 * oneClams && gotExp == 3 * oneExp && oneExp > 0;
            });
            serverCheck(40, "...beaten: not again", player -> tutorialMole.apply(player, mole.id()) == null
                    && com.omori.omorimod.glitch.TutorialMoles.beaten(player.server, mole));
        }
        // The crops anew (locked, then unlocked again: laid out anew): the three of them back.
        commands(1, "vastforest lock crops");
        commands(5, "vastforest unlock crops");
        serverCheck(1, "the crops there anew: none of them beaten any more", player -> com.omori.omorimod.glitch.TutorialMoles.MOLES.stream()
                .noneMatch(mole -> com.omori.omorimod.glitch.TutorialMoles.beaten(player.server, mole)));
        commands(1, forestTp(com.omori.omorimod.glitch.TutorialMoles.MAP, 15.5F, 25.5F, 3, 120, 20));
        serverUntil(80, "...the ANGRY one there again", player -> tutorialMole.apply(player, "angry") != null);
        commands(1, "effect clear @s");

        section("emotion_chart");
        // The EMOTION CHART on the way down to BASIL's crops: each OMORI's own, lying there until it takes it; taken: got,
        // asked whether to look at it now, looked at; in its IMPORTANT things, looked at from there whenever it wants.
        String chartLine = "headspace.omori.story.emotion_chart.";
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "mari reset", "vastforest unlock all", "vastforest story visited",
                "pocket @s take emotion_chart");
        step(1, () -> mc.setScreen(null));
        java.util.function.BiConsumer<Double, Float> chartFrom = (away, pitch) -> serverCheck(1, "(OMORI " + away + " blocks north of it)", player -> {
            BlockPos spot = com.omori.omorimod.headspace.EmotionChart.spot();
            player.teleportTo(player.server.getLevel(com.omori.omorimod.headspace.Headspace.levelOf(95)), spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5 - away, 0, pitch);
            return true;
        });
        chartFrom.accept(10.0, 18F);
        until(200, "the EMOTION CHART lying on the way to the crops", () -> net.minecraft.Util.getMillis() - com.omori.omorimod.client.EmotionChartClient.drawnLying < 200);
        step(120, () -> mc.gui.getChat().clearMessages(false));
        step(2, () -> screenshot("omoritest_chart_far.png"));
        chartFrom.accept(6.0, 25F);
        step(15, () -> screenshot("omoritest_chart_near.png"));
        chartFrom.accept(1.8, 42F);
        step(15, () -> screenshot("omoritest_chart_lying.png"));
        step(2, () -> {
            Vec3 at = Vec3.atBottomCenterOf(com.omori.omorimod.headspace.EmotionChart.spot()).add(0, 0.08, 0);
            double dz = at.z - mc.player.getZ(), dy = at.y - mc.player.getEyeY();
            mc.player.setYRot(0);
            mc.player.setXRot((float) -Math.toDegrees(Math.atan2(dy, dz)));
        });
        step(2, () -> net.minecraft.client.KeyMapping.click(mc.options.keyUse.getKey()));
        serverUntil(40, "taken: in its IMPORTANT things", player -> com.omori.omorimod.headspace.EmotionChart.has(player)
                && com.omori.omorimod.pocket.PocketUtil.get(player).items(com.omori.omorimod.pocket.PocketItem.Category.IMPORTANT)
                .contains(com.omori.omorimod.pocket.PocketItem.EMOTION_CHART));
        until(80, "...\"You got an EMOTION CHART.\"", () -> sceneLineIs(chartLine + "got"));
        step(20, () -> screenshot("omoritest_chart_got.png"));
        advance(chartLine + "got");
        until(80, "...\"Do you want to look at the EMOTION CHART now?\"", () -> sceneLineIs(chartLine + "look"));
        step(30, () -> screenshot("omoritest_chart_ask.png"));
        advance(chartLine + "look");
        until(60, "...YES: looked at", () -> mc.screen instanceof com.omori.omorimod.client.EmotionChartScreen);
        step(20, () -> {
            check("...all of it seen", mc.screen instanceof com.omori.omorimod.client.EmotionChartScreen chart && chart.shown() == 1);
            screenshot("omoritest_chart_seen.png");
        });
        step(1, () -> press(GLFW.GLFW_KEY_X));
        until(40, "...left: back in the world", () -> mc.screen == null);
        step(5, () -> check("...not lying there any more for it", !com.omori.omorimod.headspace.EmotionChart.there(mc.player)
                && net.minecraft.Util.getMillis() - com.omori.omorimod.client.EmotionChartClient.drawnLying > 200));
        // From its POCKET's IMPORTANT things, whenever it wants; left, back in the menu where it was.
        step(1, OmoriMenuScreen::open);
        step(5, () -> press(GLFW.GLFW_KEY_RIGHT));
        step(1, () -> press(GLFW.GLFW_KEY_Z));
        step(1, () -> press(GLFW.GLFW_KEY_DOWN));
        step(1, () -> press(GLFW.GLFW_KEY_DOWN));
        step(1, () -> press(GLFW.GLFW_KEY_Z));
        int[] chartAt = new int[1];
        step(1, () -> chartAt[0] = com.omori.omorimod.pocket.PocketUtil.get(mc.player).items(com.omori.omorimod.pocket.PocketItem.Category.IMPORTANT)
                .indexOf(com.omori.omorimod.pocket.PocketItem.EMOTION_CHART));
        step(3, () -> LOGGER.info("[OMORITEST] the chart is number {} of IMPORTANT", chartAt[0]));
        step(3, () -> screenshot("omoritest_chart_pocket.png"));
        step(3, () -> {
            for (int i = 0; i < chartAt[0] / 2; i++) press(GLFW.GLFW_KEY_DOWN);
            if (chartAt[0] % 2 == 1) press(GLFW.GLFW_KEY_RIGHT);
        });
        step(3, () -> screenshot("omoritest_chart_pocket_2.png"));
        step(1, () -> press(GLFW.GLFW_KEY_Z));
        step(3, () -> check("used in the POCKET: looked at", mc.screen instanceof com.omori.omorimod.client.EmotionChartScreen));
        step(20, () -> press(GLFW.GLFW_KEY_ESCAPE));
        until(40, "...left: back in the menu", () -> mc.screen instanceof OmoriMenuScreen);
        step(1, () -> mc.setScreen(null));
        // Its item: into the POCKET when it isn't there.
        commands(1, "pocket @s take emotion_chart", "give @s omori:emotion_chart");
        serverCheck(5, "(the item in hand)", player -> {
            return player.getInventory().contains(new net.minecraft.world.item.ItemStack(com.omori.omorimod.item.ModItems.EMOTION_CHART.get()))
                    && !com.omori.omorimod.headspace.EmotionChart.has(player);
        });
        step(5, () -> {
            for (int i = 0; i < 9; i++) {
                if (mc.player.getInventory().getItem(i).is(com.omori.omorimod.item.ModItems.EMOTION_CHART.get())) mc.player.getInventory().selected = i;
            }
        });
        step(10, () -> screenshot("omoritest_chart_item.png"));
        step(1, () -> mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND));
        serverUntil(20, "its item used: in the POCKET, the item gone", player -> com.omori.omorimod.headspace.EmotionChart.has(player)
                && player.getMainHandItem().isEmpty());
        step(1, () -> mc.player.getInventory().selected = 0);
        commands(1, "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        step(40, () -> check("(back)", mc.level.dimension() == net.minecraft.world.level.Level.OVERWORLD));

        section("kite");
        // KITE KID's kite in PINWHEEL FOREST: each OMORI's own, lying there afraid until it takes it; taken ("Mari?" there):
        // its lines, in its IMPORTANT things. Then falling from high up OMORI holds it up (left arm, slow falling), folding it
        // away when it lands; a short fall, not.
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "vastforest unlock all", "vastforest story visited",
                "pocket @s take kite", "mari reset", "effect give @s minecraft:resistance 900 4 true",
                String.format(java.util.Locale.ROOT, "execute in omori:vast_forest run tp @s %.2f %d %.2f 180 35", com.omori.omorimod.headspace.Kite.spot().getX() + 0.5,
                        com.omori.omorimod.headspace.Kite.spot().getY(), com.omori.omorimod.headspace.Kite.spot().getZ() + 3.8));
        step(1, () -> mc.setScreen(null));
        serverCheck(20, "(\"Mari?\" following OMORI there)", player -> {
            com.omori.omorimod.headspace.MariStory.summonFor(player);
            return com.omori.omorimod.headspace.Kite.there(player) && !com.omori.omorimod.headspace.Kite.has(player);
        });
        // Near it with "Mari?": she points it out, OMORI turned to it.
        serverUntil(60, "near it with \"Mari?\": she points it out", player -> "kite_look".equals(com.omori.omorimod.headspace.ForestStory.playingForTests(player)));
        until(80, "...\"Look, OMORI, there's something there!\"", () -> sceneLineIs("headspace.omori.story.kite_look.0"));
        step(15, () -> screenshot("omoritest_kite_look.png"));
        advance("headspace.omori.story.kite_look.0");
        until(60, "(over)", () -> scene() == null);
        until(60, "the kite lying there flat, afraid (seen by this OMORI, that hasn't taken it)",
                () -> net.minecraft.Util.getMillis() - com.omori.omorimod.client.KiteClient.drawnLying < 200);
        step(5, () -> screenshot("omoritest_kite_lying.png"));
        // (Seen from a way off, as OMORI comes to it.)
        serverCheck(1, "(OMORI 6 blocks off it)", player -> {
            BlockPos spot = com.omori.omorimod.headspace.Kite.spot();
            player.teleportTo(player.serverLevel(), spot.getX() - 1.5, spot.getY(), spot.getZ() + 6.5, 198, 20);
            return true;
        });
        step(1, () -> mc.gui.getChat().clearMessages(false));
        step(10, () -> screenshot("omoritest_kite_far.png"));
        serverCheck(5, "...not pointed out again while OMORI stays about", player -> com.omori.omorimod.headspace.ForestStory.playingForTests(player) == null);
        // Gone off (more than 14 blocks) and back with her: pointed out again.
        serverCheck(1, "(OMORI off, 20 blocks from it)", player -> {
            BlockPos spot = com.omori.omorimod.headspace.Kite.spot();
            player.teleportTo(player.serverLevel(), spot.getX() + 0.5, spot.getY(), spot.getZ() + 20.5, 180, 35);
            return true;
        });
        serverCheck(15, "(OMORI back by it)", player -> {
            BlockPos spot = com.omori.omorimod.headspace.Kite.spot();
            player.teleportTo(player.serverLevel(), spot.getX() + 0.5, spot.getY(), spot.getZ() + 3.8, 180, 35);
            return true;
        });
        serverUntil(100, "...gone off and back: pointed out again", player -> "kite_look".equals(com.omori.omorimod.headspace.ForestStory.playingForTests(player)));
        until(80, "(her line)", () -> sceneLineIs("headspace.omori.story.kite_look.0"));
        advance("headspace.omori.story.kite_look.0");
        until(60, "(over)", () -> scene() == null);
        serverCheck(1, "(OMORI by it again, looking at it)", player -> {
            BlockPos spot = com.omori.omorimod.headspace.Kite.spot();
            player.teleportTo(player.serverLevel(), spot.getX() + 0.5, spot.getY(), spot.getZ() + 3.8, 180, 35);
            return true;
        });
        // (Pointed at and right-clicked, as a player does.)
        step(2, () -> {
            Vec3 at = Vec3.atBottomCenterOf(com.omori.omorimod.headspace.Kite.spot()).add(0, 0.08, 0);
            double dx = at.x - mc.player.getX(), dz = at.z - mc.player.getZ(), dy = at.y - mc.player.getEyeY();
            float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)), pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
            mc.player.setYRot(yaw);
            mc.player.setXRot(pitch);
            mc.player.yRotO = yaw;
            mc.player.xRotO = pitch;
        });
        step(2, () -> {
            LOGGER.info("[OMORITEST] ...pointed at: {}", mc.hitResult instanceof BlockHitResult b ? mc.level.getBlockState(b.getBlockPos()) + " at " + b.getBlockPos()
                    : mc.hitResult == null ? "nothing" : mc.hitResult.getType());
            net.minecraft.client.KeyMapping.click(mc.options.keyUse.getKey());
        });
        serverUntil(40, "taken: in its IMPORTANT things", player -> com.omori.omorimod.headspace.Kite.has(player)
                && com.omori.omorimod.pocket.PocketUtil.get(player).items(com.omori.omorimod.pocket.PocketItem.Category.IMPORTANT)
                .contains(com.omori.omorimod.pocket.PocketItem.KITE) && "kite_mari".equals(com.omori.omorimod.headspace.ForestStory.playingForTests(player)));
        until(80, "...\"Kite looks very afraid of something\"", () -> sceneLineIs("headspace.omori.story.kite.0"));
        step(5, () -> screenshot("omoritest_kite_afraid.png"));
        advance("headspace.omori.story.kite.0");
        until(60, "...\"Kite was put in IMPORTANT items\"", () -> sceneLineIs("headspace.omori.story.kite.1"));
        advance("headspace.omori.story.kite.1");
        until(60, "...\"Mari?\": what it is good for", () -> sceneLineIs("headspace.omori.story.kite.mari"));
        step(5, () -> screenshot("omoritest_kite_mari.png"));
        advance("headspace.omori.story.kite.mari");
        until(60, "(over)", () -> scene() == null);
        step(10, () -> check("...not lying there any more for it", !com.omori.omorimod.headspace.Kite.there(mc.player)
                && net.minecraft.Util.getMillis() - com.omori.omorimod.client.KiteClient.drawnLying > 300));
        // A short fall (5 blocks down): not.
        serverCheck(1, "(OMORI 5 blocks over the ground)", player -> {
            player.teleportTo(player.getX(), player.getY() + 5, player.getZ());
            return true;
        });
        serverCheck(8, "a short fall (5 blocks): not held up", player -> !com.omori.omorimod.headspace.Kite.out(player));
        serverCheck(8, "...not", player -> !com.omori.omorimod.headspace.Kite.out(player));
        serverUntil(60, "(landed)", player -> player.onGround());
        // From high up (30 blocks): held up in its left hand, opened; slow falling until it lands, unhurt.
        float[] kiteHeart = new float[1];
        serverCheck(10, "(OMORI 30 blocks over the ground)", player -> {
            kiteHeart[0] = player.getHealth();
            player.teleportTo(player.getX(), player.getY() + 30, player.getZ());
            return true;
        });
        serverUntil(30, "falling from high up: held up, opened, slow falling", player -> com.omori.omorimod.headspace.Kite.out(player)
                && player.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING));
        until(20, "...its left arm up, the kite over it (first person)", () -> com.omori.omorimod.client.KiteClient.out(mc.player, 0) >= 1
                && net.minecraft.Util.getMillis() - com.omori.omorimod.client.KiteClient.drawnInHand < 200);
        step(1, () -> mc.gui.getChat().clearMessages(false));
        step(2, () -> screenshot("omoritest_kite_first_person.png"));
        // (The same whatever the player's FOV: the hands are drawn at 70.)
        step(1, () -> mc.options.fov().set(30));
        step(3, () -> screenshot("omoritest_kite_first_person_fov30.png"));
        step(1, () -> mc.options.fov().set(110));
        step(3, () -> screenshot("omoritest_kite_first_person_fov110.png"));
        step(1, () -> mc.options.fov().set(70));
        step(1, () -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
        until(20, "...seen from outside: its left arm up, the kite over its hand", () -> net.minecraft.Util.getMillis() - com.omori.omorimod.client.KiteClient.drawnHeld < 200);
        step(3, () -> screenshot("omoritest_kite_held_front.png"));
        step(1, () -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
        step(4, () -> screenshot("omoritest_kite_held_back.png"));
        serverCheck(1, "...still up there, falling slowly", player -> com.omori.omorimod.headspace.Kite.out(player) && player.getDeltaMovement().y > -0.6);
        serverUntil(600, "landed: folded away, unhurt", player -> player.onGround() && !com.omori.omorimod.headspace.Kite.out(player)
                && !player.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING) && player.getHealth() >= kiteHeart[0]);
        until(20, "...put away (the client)", () -> com.omori.omorimod.client.KiteClient.out(mc.player, 0) == 0);
        step(1, () -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
        // Not in SOMETHING IN THE DARK's fight: its arena (the fear of heights'), over its abyss; near it, wherever it is.
        commands(1, "mari reset", "execute in omori:fear_arenas run tp @s 8.5 300 30.5 0 0");
        serverCheck(15, "the fear of heights' arena: falling from high up, not held up", player -> com.omori.omorimod.fear.FearArena.inHeights(player)
                && !player.onGround() && player.getDeltaMovement().y < -0.5 && !com.omori.omorimod.headspace.Kite.out(player));
        commands(1, "execute in minecraft:overworld run tp @s 1000.5 -30 1000.5 180 35",
                "execute in minecraft:overworld run summon omori:something_in_the_dark 1012.5 -60 1000.5 {NoAI:1b,Tags:[\"omoritest_kite_dark\"]}");
        serverCheck(15, "SOMETHING IN THE DARK near: falling from high up, not held up", player -> !player.onGround()
                && player.getDeltaMovement().y < -0.5 && !com.omori.omorimod.headspace.Kite.out(player)
                && !player.level().getEntitiesOfClass(com.omori.omorimod.something.SomethingMob.class, player.getBoundingBox().inflate(40)).isEmpty());
        serverUntil(80, "(landed)", player -> player.onGround() && !com.omori.omorimod.headspace.Kite.out(player));
        commands(1, "kill @e[tag=omoritest_kite_dark]");
        // Not an OMORI: no kite for it there.
        commands(1, "class @s none");
        serverCheck(1, "not an OMORI: nothing lying there for it to take", player -> !com.omori.omorimod.headspace.Kite.there(player));
        commands(1, "class @s omori", "effect clear @s");
        // The KITE as an item (the creative tab, /give): its picture the kite's own; used, into its IMPORTANT items (once).
        commands(1, "gamemode survival", "pocket @s take kite", "clear @s omori:kite", "give @s omori:kite");
        step(5, () -> {
            var inventory = mc.player.getInventory();
            for (int i = 0; i < 9; i++) {
                if (inventory.getItem(i).is(com.omori.omorimod.item.ModItems.KITE.get())) inventory.selected = i;
            }
        });
        step(5, () -> screenshot("omoritest_kite_item.png"));
        step(1, () -> mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND));
        serverCheck(10, "the KITE item used: in its IMPORTANT items, the item gone", player -> com.omori.omorimod.headspace.Kite.has(player)
                && player.getInventory().countItem(com.omori.omorimod.item.ModItems.KITE.get()) == 0);
        commands(1, "give @s omori:kite");
        step(5, () -> mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND));
        serverCheck(10, "...had already: not used again, the item kept", player -> com.omori.omorimod.headspace.Kite.has(player)
                && player.getInventory().countItem(com.omori.omorimod.item.ModItems.KITE.get()) == 1);
        commands(1, "clear @s omori:kite");
    }
}
