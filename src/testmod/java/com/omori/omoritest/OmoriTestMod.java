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
import com.omori.omorimod.client.WhiteSpaceSceneScreen;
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
    private int recordedExp;

    public OmoriTestMod() {
        Minecraft mc = Minecraft.getInstance();
        int startingGuiScale = mc.options.guiScale().get();
        // The test window must keep running (and the singleplayer server unpaused) when it loses focus.
        mc.options.pauseOnLostFocus = false;

        // A fixed, empty spot far from whatever the user built in this (superflat) world, so screenshots repeat.
        commands(1, "execute in minecraft:overworld run tp @s 1000 -60 1000 0 0");
        // Omori players never regenerate, so the saved world may have left Dev nearly dead: heal first.
        commands(60, "gamemode survival", "time set noon", "weather clear", "effect clear @s", "kill @e[type=husk]",
                "effect give @s minecraft:instant_health 1 10 true");
        // The user's own world may have a CHARM worn: none for the tests.
        commands(5, "effect clear @s", "charm @s equip none", "omoriexp @s set 0", "class @s none", "class @s omori",
                "emotion @s happy", "juice @s set 13", "xp set @s 7 levels", "xp set @s 10 points",
                // (The whole Vast Forest there for the tests; forest_segments locks it its own way.)
                "vastforest unlock all");
        serverCheck(5, "level 1: full 33/33 HEART, juice 13/20", player -> player.getMaxHealth() == 33
                && player.getHealth() == 33 && JuiceUtil.get(player).current() == 13 && JuiceUtil.get(player).max() == 20);
        step(1, () -> command("emotion @s afraid"));
        serverCheck(10, "omori ignores AFRAID", player -> EmotionUtil.get(player) == Emotion.HAPPY);

        section("stats");
        // Damage to omori varies by +-20% (armor 6 lowers it a bit more).
        step(1, () -> command("damage @s 6 minecraft:out_of_world"));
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

        // Emotions change the stats (level 7: ATK 13, DEF 11, SPD 15).
        commands(1, "emotion @s sad");
        serverCheck(5, "SAD: DEF x1.25 = 13.75, SPD x0.8 -> attack speed 1.2 x1.06 x0.8", player ->
                near(defense(player), 13.75) && near(player.getAttributeValue(Attributes.ATTACK_SPEED), 1.0176));
        commands(1, "emotion @s angry");
        serverCheck(5, "ANGRY: ATK x1.3 -> 5 + 1.69, DEF x0.5 = 5.5", player ->
                near(player.getAttributeValue(Attributes.ATTACK_DAMAGE), 6.69) && near(defense(player), 5.5));
        commands(1, "emotion @s happy");
        serverCheck(5, "HAPPY: SPD x1.25 -> attack speed 1.2 x1.09375 x1.25, LUCK x2, HIT -10", player -> {
            OmoriStats stats = OmoriStats.current(player);
            return near(player.getAttributeValue(Attributes.ATTACK_SPEED), 1.640625) && near(stats.luck(), 10) && near(stats.hit(), 90);
        });
        step(5, () -> check("the client gets HAPPY's attack speed too (attack cooldown)",
                near(mc.player.getAttributeValue(Attributes.ATTACK_SPEED), 1.640625)));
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
        step(10, () -> com.omori.omorimod.network.SlashPayload.clientHandler.accept(mc.player.getId()));
        step(2, () -> screenshot("omoritest_slash_screen.png"));
        commands(1, "damage @s 4 minecraft:out_of_world", "juice @s add -5");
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
        // Level 7 (ATK 13), as the stats section leaves it.
        commands(1, "omoriexp @s level 7");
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
            player.inventoryMenu.clicked(9, 0, ClickType.SWAP, player); // an inventory slot hovered, key 1
            return knifeOk(player);
        });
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
        commands(5, "damage @s 50 minecraft:out_of_world"); // up to 60 with the +-20% variance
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
        commands(1, "damage @s 30 minecraft:out_of_world");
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
        commands(220, "damage @e[tag=foe,limit=1] 1000 minecraft:player_attack by @s"); // out of any earlier combat first
        serverCheck(3, "a foe with 100 max health gives 50 CLAMS", player -> ClamsUtil.get(player) == 50);
        commands(1, "charm @s equip clam_coin", foe);
        commands(2, "damage @e[tag=foe,limit=1] 1000 minecraft:player_attack by @s");
        serverCheck(3, "CLAM COIN: 100 more", player -> ClamsUtil.get(player) == 150);
        step(1, OmoriMenuScreen::open);
        step(5, () -> screenshot("omoritest_menu_clams.png"));
        step(1, () -> mc.setScreen(null));
        // Combat: the first hit starts it (DAISY: HAPPY); only being hit adds ENERGY, at most once every 5 s; 10 s of
        // calm end it.
        commands(220, "charm @s equip daisy", "emotion @s neutral", foe);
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
                - OmoriStats.forLevel(20).speed() - 11) < 1e-6);
        step(2, () -> check("the client knows its ENERGY (2)", OmoriBattle.energy(mc.player) == 2));
        step(1, () -> screenshot("omoritest_energy_bar.png"));
        serverCheck(215, "10 s without hits: the combat ends, ENERGY 0", player -> !OmoriBattle.get(player).inCombat()
                && OmoriBattle.energy(player) == 0);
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
        snackCheck("CHOCOLATE heals 40% of max HEART", PocketItem.CHOCOLATE, "damage @s 60 minecraft:generic", before,
                player -> Math.abs(player.getHealth() - before[0] - player.getMaxHealth() * 0.4F) < 0.01F);
        snackCheck("CHERRY SODA heals 25% of max JUICE", PocketItem.CHERRY_SODA, "juice @s set 0", before,
                player -> JuiceUtil.get(player).current() == Mth.floor(JuiceUtil.get(player).max() * 0.25));
        snackCheck("PRUNE JUICE: -30% of HEART, +30 JUICE", PocketItem.PRUNE_JUICE, "juice @s set 0", before,
                player -> player.getHealth() == before[0] - Mth.floor(before[0] * 0.3F) && JuiceUtil.get(player).current() == 30);
        snackCheck("MILK: +10 JUICE and DEFENSE UP 1", PocketItem.MILK, "juice @s set 0", before,
                player -> JuiceUtil.get(player).current() == 10 && StatDowns.tier(player, ModEffects.DEFENSE_UP) == 1);
        snackCheck("COFFEE: SPEED UP 3", PocketItem.COFFEE, "juice @s set 0", before,
                player -> StatDowns.tier(player, ModEffects.SPEED_UP) == 3);
        snackCheck("SNO-CONE: full HEART and JUICE, SNO-CONE (LUCK x 1.2)", PocketItem.SNO_CONE, "damage @s 60 minecraft:generic", before,
                player -> player.getHealth() == player.getMaxHealth() && JuiceUtil.get(player).current() == JuiceUtil.get(player).max()
                        && Math.abs(OmoriStats.current(player).luck() - OmoriStats.forLevel(20).luck() * 1.2) < 1e-6);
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
            WhiteSpaceSceneScreen.speed = 10;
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
        step(40, () -> mc.options.keyUp.setDown(false));
        serverCheck(2, "walking out north-east: back in from the south-west, heading for the room", player ->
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
        useInWhiteSpace(WhiteSpaceObject.WHITE_DOOR);
        step(15, () -> check("the door asks again", scene() != null && scene().choices().size() == 2));
        // At OMORI's speed: the picture goes (2.5 s), the door opens in the world (6 drawings, 8 frames each, here
        // as its swing), 2 s later white over 2 s, 1.7 s more and the player is through.
        step(1, () -> {
            WhiteSpaceSceneScreen.speed = 1;
            scene().choose(0);
        });
        step(56, () -> check("OPEN THE DOOR: the door opens", mc.level.getBlockEntity(WhiteSpace.ROOM.get(WhiteSpaceObject.WHITE_DOOR).pos())
                instanceof WhiteSpaceObjectBlockEntity door && door.doorEvent() == WhiteSpaceObjectBlockEntity.OPEN));
        step(20, () -> screenshot("omoritest_whitespace_door_open.png"));
        serverCheck(110, "OPEN THE DOOR: in NEIGHBOR'S ROOM, at the bottom of the room facing up, the way home kept", player ->
                NeighborsRoom.isIn(player.level()) && player.position().distanceTo(NeighborsRoom.ARRIVAL) < 0.1
                        && player.getData(ModAttachments.WHITE_SPACE_RETURN).known());
        step(5, () -> WhiteSpaceSceneScreen.speed = 10);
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
        useNeighbors(WhiteSpaceObject.NR_EXIT_DOOR);
        step(6, () -> check("WHITE SPACE's door: back, the keyhole, nothing", scene() != null && scene().choices().size() == 3));
        serverCheck(1, "(the keyhole open)", player -> {
            com.omori.omorimod.neighbors.NeighborsStory.unlockKeyhole(player);
            return true;
        });
        // At OMORI's speed: wait 20, the video (68 frames), black, 60, the door unlocks, 60, the room (~4.3 s).
        step(1, () -> {
            WhiteSpaceSceneScreen.speed = 1;
            scene().choose(1);
        });
        step(15, () -> check("LOOK INTO THE KEYHOLE: straight to SOMETHING behind the door", scene() != null && scene().scene() == Scene.KEYHOLE && scene().showsPicture()));
        step(1, () -> screenshot("omoritest_neighbors_keyhole.png"));
        step(80, () -> check("...then the room again", mc.screen == null));
        step(1, () -> WhiteSpaceSceneScreen.speed = 10);
        useNeighbors(WhiteSpaceObject.NR_EXIT_DOOR);
        step(6, () -> scene().choose(1));
        step(20, () -> check("again within 5 minutes: \"The door is locked.\"", sceneLineIs("neighbors.omori.locked")));
        step(1, () -> scene().confirm());
        step(5, () -> check("...and over", mc.screen == null));
        useNeighbors(WhiteSpaceObject.NR_EXIT_DOOR);
        step(6, () -> scene().choose(0));
        step(20, () -> check("...back to WHITE SPACE too: locked", sceneLineIs("neighbors.omori.locked")));
        step(1, () -> scene().confirm());
        step(5, () -> { });
        serverCheck(1, "(5 minutes later)", player -> {
            com.omori.omorimod.neighbors.NeighborsStory.unlockKeyhole(player);
            return !WhiteSpace.isIn(player.level());
        });
        useNeighbors(WhiteSpaceObject.NR_EXIT_DOOR);
        step(6, () -> scene().choose(0));
        step(4, () -> check("\"Do you want to go back to WHITE SPACE?\"", sceneLineIs("neighbors.omori.back_to_white_space")));
        step(1, () -> scene().choose(0));
        serverCheck(20, "YES: in WHITE SPACE, in front of the door", player -> WhiteSpace.isIn(player.level())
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
            WhiteSpaceSceneScreen.speed = 1;
            selectSlot(0);
        });

        section("forest");
        // The Vast Forest: up NEIGHBOR'S ROOM's stairs and out at the stump; its maps in one piece where OMORI's screens
        // meet, each tree standing on its own; the fears (pushed back from NORTH COAST; only frightened by the spiders
        // on the way to the LOST FOREST), FOREST PLAYGROUND's mirror, and down the stump back to the room.
        commands(1, "class @s omori", "gamemode survival", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        step(20, () -> WhiteSpaceSceneScreen.speed = 10);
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
        // NORTH COAST (map 90): drowning; at its fullest, no further (as against a wall) with OMORI's line.
        commands(1, forestTp(90, 10.5F, 9, 1, 180, 0));
        serverCheck(40, "NORTH COAST: stopped before the water (no further than the fear at its fullest)", player -> Headspace.tileY(90, player.getZ()) > 9.25F);
        step(1, () -> check("\"You are afraid of drowning.\"", lineIs("headspace.omori.afraid.drowning")));
        step(1, () -> screenshot("omoritest_forest_fear_drowning.png"));
        // FOREST PLAYGROUND (map 92) and its mirror.
        HsWorld.Placement playground = HsWorld.placement(92);
        commands(1, forestTp(92, 20.5F, 29.5F, 1, 180, 0));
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
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);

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
                "vastforest lock train", "vastforest lock windmills", "mari reset", "mari shop none", "execute in omori:vast_forest run kill @e[type=omori:key]",
                "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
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
        until(60, "...told to the client, to be said if asked for", () -> com.omori.omorimod.client.WhiteSpaceSceneScreen.adviceForTests().size() == 7);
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
            return com.omori.omorimod.recycle.RecycleMachine.requestForTests(player.server) == 3 && adviceKeys.apply(player).equals(List.of("lemonade"));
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
        serverCheck(1, "...and the machine wants nothing more", player -> com.omori.omorimod.recycle.RecycleMachine.request(player.server)
                == com.omori.omorimod.recycle.RecycleMachine.REQUESTS.size());
        commands(1, "execute in omori:vast_forest run kill @e[type=omori:key]", "clear @s", "effect clear @s", "vastforest unlock all");

        section("mari_shop");
        // MARI's shop as it comes to be: by the WATERMELON at the train station with her, "OMORI, check this out!" from
        // nowhere (OMORI looking about); her glitch at the lemonade stand: there she is behind its counter. OMORI can't
        // walk away without a lemonade; her stand: 5 lemonades, the first free, then 75 (half price). The stand left:
        // "Did you like it?", her own shop; a blink of black, she follows again. Past the playground's MAILBOX with her: she
        // takes it. At her picnics, her MAILBOX: SNACKS and TOYS at OMORI's prices, anew every day.
        java.util.function.Function<ServerPlayer, List<String>> shopAdvice = player -> com.omori.omorimod.headspace.MariAdvice.of(player).stream()
                .map(c -> c.getContents() instanceof TranslatableContents t ? t.getKey().substring(t.getKey().lastIndexOf('.') + 1) : c.getString()).toList();
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "clear @s", "vastforest unlock all",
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
        serverCheck(2, "ADVICE now: her shop at her picnics", player -> shopAdvice.apply(player).equals(List.of("shop")));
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
        commands(1, "mari reset", "clear @s", "effect clear @s", "omoriexp @s set 0", "clams @s set 0");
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
                m.invulnerableTime = 0;
                m.hurt(player.damageSources().playerAttack(player), 1000);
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

        // (The sections go on in more methods: one would be too long for Java.)
        sectionsTwo(mc, startingGuiScale);
        sectionsThree(mc, startingGuiScale);
    }

    private void sectionsTwo(Minecraft mc, int startingGuiScale) {
        section("level_wand");
        // The LEVEL WAND (creative): the tile looked at raised a level (its blocks laid out again, the map drawn again),
        // kept in the edits' file; lowered back, as it was: nothing kept. A 3 x 3 brush; RESTORE; /leveledits clear.
        commands(1, "class @s omori", "gamemode creative", "vastforest unlock all", "leveledits clear", "clear @s", "give @s omori:level_wand");
        // (OMORI's knife keeps the first slot: the wand in the second, picked as a player does, its key.)
        step(5, () -> {
            for (int i = 0; i < 9; i++) {
                if (mc.player.getInventory().getItem(i).getItem() instanceof com.omori.omorimod.item.LevelWandItem) {
                    net.minecraft.client.KeyMapping.click(mc.options.keyHotbarSlots[i].getKey());
                }
            }
        });
        java.util.function.IntSupplier wandLevel = () -> Headspace.map(99).level(73, 15);
        serverCheck(5, "(OMORI in PINWHEEL FOREST, looking at a tile)", player -> {
            HsWorld.Placement at = HsWorld.placement(99);
            player.teleportTo(player.server.getLevel(Headspace.levelOf(99)), at.blockX(73) + 1, at.y() + 1, at.blockZ(16) + 1.2, 180, 40);
            return player.getMainHandItem().getItem() instanceof com.omori.omorimod.item.LevelWandItem;
        });
        step(1, () -> mc.setScreen(null));
        until(60, "...the wand points at that tile (map 99: 73, 15)", () -> {
            var t = com.omori.omorimod.item.LevelWandItem.target(mc.player);
            return t != null && t.map() == 99 && t.tx() == 73 && t.ty() == 15;
        });
        step(5, () -> screenshot("omoritest_level_wand_aim.png"));
        step(1, () -> net.minecraft.client.KeyMapping.click(mc.options.keyUse.getKey()));
        serverUntil(40, "right click: raised a level (its floor two blocks up), kept in the file", player -> {
            HsWorld.Placement at = HsWorld.placement(99);
            BlockPos floor = new BlockPos(at.blockX(73), at.y() + 2, at.blockZ(15));
            boolean kept = com.omori.omorimod.headspace.LevelEdits.tiles(99).stream().anyMatch(t -> t[0] == 73 && t[1] == 15);
            String file = "";
            try { file = java.nio.file.Files.readString(com.omori.omorimod.headspace.LevelEdits.file()); } catch (Exception ignored) { }
            LOGGER.info("[OMORITEST] ...height {}, floor there {}, kept {}, file has it {}", wandLevel.getAsInt(), player.serverLevel().getBlockState(floor), kept,
                    file.contains("\"73,15\""));
            return wandLevel.getAsInt() == 1 && player.serverLevel().getBlockState(floor).is(com.omori.omorimod.headspace.HeadspaceBlocks.FLOOR.get())
                    && kept && file.contains("\"73,15\"");
        });
        step(20, () -> screenshot("omoritest_level_wand_raised.png"));
        // LOWER (its mode turned as sneak + scroll does): back as it was, nothing kept.
        step(10, () -> PacketDistributor.sendToServer(new com.omori.omorimod.network.LevelWandPayload(1, 1)));
        serverUntil(20, "...its mode now LOWER", player -> com.omori.omorimod.item.LevelWandItem.settings(player.getMainHandItem()).mode()
                == com.omori.omorimod.item.LevelWandItem.Mode.LOWER);
        step(10, () -> net.minecraft.client.KeyMapping.click(mc.options.keyUse.getKey()));
        serverUntil(40, "LOWER: as it was again, nothing kept", player -> wandLevel.getAsInt() == 0
                && com.omori.omorimod.headspace.LevelEdits.tiles(99).isEmpty());
        // A 3 x 3 brush, RAISE: nine tiles; RESTORE: all of them back.
        step(10, () -> PacketDistributor.sendToServer(new com.omori.omorimod.network.LevelWandPayload(0, 3)));
        step(10, () -> net.minecraft.client.KeyMapping.click(mc.options.keyUse.getKey()));
        serverUntil(40, "a 3 x 3 brush: nine tiles raised", player -> com.omori.omorimod.headspace.LevelEdits.tiles(99).size() == 9
                && Headspace.map(99).level(72, 14) == Headspace.map(99).level(73, 15) && wandLevel.getAsInt() == 1);
        step(20, () -> screenshot("omoritest_level_wand_brush.png"));
        // (A 5 x 5 one: OMORI stood on one of them, now raised, and looks at where it is.)
        step(10, () -> PacketDistributor.sendToServer(new com.omori.omorimod.network.LevelWandPayload(5, 5)));
        step(10, () -> net.minecraft.client.KeyMapping.click(mc.options.keyUse.getKey()));
        serverUntil(40, "RESTORE: all of them back", player -> com.omori.omorimod.headspace.LevelEdits.tiles(99).isEmpty() && wandLevel.getAsInt() == 0);
        // /leveledits clear: whatever is left undone.
        step(10, () -> PacketDistributor.sendToServer(new com.omori.omorimod.network.LevelWandPayload(0, 1)));
        step(10, () -> net.minecraft.client.KeyMapping.click(mc.options.keyUse.getKey()));
        serverUntil(40, "(one raised again)", player -> wandLevel.getAsInt() == 1);
        commands(1, "leveledits clear");
        serverUntil(20, "/leveledits clear: back as the map has it", player -> wandLevel.getAsInt() == 0
                && com.omori.omorimod.headspace.LevelEdits.counts().isEmpty());
        // Written into the maps meanwhile (tools/headspace/BakeLevels: the file emptied from outside): read again, the
        // changes not written back; one after it, from the tile as it is.
        step(10, () -> net.minecraft.client.KeyMapping.click(mc.options.keyUse.getKey()));
        serverUntil(40, "(raised again, kept)", player -> wandLevel.getAsInt() == 1 && !com.omori.omorimod.headspace.LevelEdits.tiles(99).isEmpty());
        serverCheck(1, "the file emptied from outside: read again (nothing kept), the tile as it is", player -> {
            emptyLevelEdits();
            return com.omori.omorimod.headspace.LevelEdits.counts().isEmpty() && wandLevel.getAsInt() == 1;
        });
        step(10, () -> PacketDistributor.sendToServer(new com.omori.omorimod.network.LevelWandPayload(1, 1)));
        step(10, () -> net.minecraft.client.KeyMapping.click(mc.options.keyUse.getKey()));
        serverUntil(40, "...lowered after it: kept as from height 1 (the old change not written back)", player -> {
            String file = "";
            try { file = java.nio.file.Files.readString(com.omori.omorimod.headspace.LevelEdits.file()); } catch (Exception ignored) { }
            return wandLevel.getAsInt() == 0 && file.replaceAll("\\s", "").contains("\"73,15\":{\"level\":0,\"kind\":\".\",\"wasLevel\":1,");
        });
        serverCheck(1, "(emptied again: the map as its file has it)", player -> {
            emptyLevelEdits();
            return com.omori.omorimod.headspace.LevelEdits.counts().isEmpty() && wandLevel.getAsInt() == 0;
        });
        commands(1, "gamemode survival", "clear @s");

        section("headspace_water");
        // The Vast Forest's water moving as in OMORI (client/HeadspaceWater): the ground see-through where its water is as
        // drawn, one tile's picture under it changed every fifth of a second (38, 39, 70, 39); its banks as they are.
        commands(1, "class @s omori", "gamemode spectator", "vastforest unlock all",
                forestTp(97, 12, 21, HsWorld.placement(97).y() + 10, 180, 45));
        step(1, () -> mc.options.hideGui = true);
        step(60, () -> {
            com.omori.omorimod.headspace.HsMap river = Headspace.map(97);
            var ground = mc.getTextureManager().getTexture(com.omori.omorimod.client.HeadspaceGrounds.of(river));
            com.mojang.blaze3d.platform.NativeImage pixels = ground instanceof net.minecraft.client.renderer.texture.DynamicTexture d ? d.getPixels() : null;
            int[] seeThrough = new int[2];
            for (int i = 0; pixels != null && i < 1024; i++) {
                // (Tile 10, 7: the river's middle; 12, 11: the island's.)
                if ((pixels.getPixelRGBA(10 * 32 + i % 32, 7 * 32 + i / 32) >>> 24) == 0) seeThrough[0]++;
                if ((pixels.getPixelRGBA(12 * 32 + i % 32, 11 * 32 + i / 32) >>> 24) == 0) seeThrough[1]++;
            }
            LOGGER.info("[OMORITEST] map 97's ground: see-through pixels in the river's tile {}, in the island's {}", seeThrough[0], seeThrough[1]);
            check("map 97: its river's water see-through (moving under it), its island as it is", pixels != null
                    && com.omori.omorimod.client.HeadspaceGrounds.water(river, 10, 7) && !com.omori.omorimod.client.HeadspaceGrounds.water(river, 12, 11)
                    && seeThrough[0] >= 512 && seeThrough[1] == 0);
        });
        java.util.Set<Integer> waterFrames = new java.util.HashSet<>();
        for (int i = 0; i < 12; i++) {
            step(2, () -> waterFrames.add(com.omori.omorimod.client.HeadspaceWater.shownForTests()));
        }
        step(1, () -> check("...its picture changing as it goes: all three of them in a second", waterFrames.containsAll(List.of(0, 1, 2))));
        // (One after another: the water's picture in each as shown then.)
        for (int i = 0; i < 6; i++) {
            int shot = i;
            step(3, () -> {
                LOGGER.info("[OMORITEST] water shot {}: picture {}", shot, com.omori.omorimod.client.HeadspaceWater.shownForTests());
                screenshot("omoritest_water_97_" + shot + ".png");
            });
        }
        // (Low, from its bank: far off too, the water under the ground and the ground over it don't fight.)
        commands(1, forestTp(97, 12, 3.5F, HsWorld.placement(97).y() + 1, 0, 8));
        step(40, () -> screenshot("omoritest_water_97_low.png"));
        commands(1, forestTp(101, 75, 16, HsWorld.placement(101).y() + 8, 180, 30));
        step(60, () -> screenshot("omoritest_water_101.png"));
        // The beach (NORTH COAST, map 90): its sea and its waves on the shore moving as in OMORI (its own moving tiles,
        // tools/headspace/Moving.java); its bucket and spade and the pier's posts standing up, not drawn on the ground.
        commands(1, forestTp(90, 10, 24, HsWorld.placement(90).y() + 6, 180, 20));
        int[] shoreTile = {-1};
        step(60, () -> {
            com.omori.omorimod.headspace.HsMap beach = Headspace.map(90);
            int shore = 0;
            for (int tx = 0; tx < beach.width; tx++) {
                if (com.omori.omorimod.client.HeadspaceGrounds.moving(beach, tx, 12) >= 0) {
                    shore++;
                    if (shoreTile[0] < 0 || tx == 14) shoreTile[0] = tx;
                }
            }
            long standing = beach.things.stream().filter(t -> t.style() == 1 && t.top() >= 384 && t.top() <= 500
                    && (t.left() == 131 || t.left() == 267 || t.left() == 332)).count();
            LOGGER.info("[OMORITEST] map 90: the sea's tile 10, 3 under {}, {} of row 12's tiles moving; standing bucket and posts {}",
                    com.omori.omorimod.client.HeadspaceGrounds.moving(beach, 10, 3), shore, standing);
            check("map 90: its sea and its shore moving under its ground; its bucket and the pier's posts standing",
                    com.omori.omorimod.client.HeadspaceGrounds.moving(beach, 10, 3) >= 0 && shore >= 10 && standing == 3);
        });
        java.util.Set<String> waves = new java.util.HashSet<>();
        for (int i = 0; i < 15; i++) {
            step(2, () -> waves.add(java.util.Arrays.toString(com.omori.omorimod.client.HeadspaceWater.showingForTests(90,
                    com.omori.omorimod.client.HeadspaceGrounds.moving(Headspace.map(90), shoreTile[0], 12)))));
        }
        step(1, () -> check("...its waves moving: several pictures of them in a second and a half", waves.size() >= 3 && !waves.contains("null")));
        for (int i = 0; i < 3; i++) {
            int shot = i;
            step(7, () -> screenshot("omoritest_beach_north_" + shot + ".png"));
        }
        commands(1, forestTp(90, 9.75F, 7.5F, HsWorld.placement(90).y() + 3, 0, 15));
        step(40, () -> screenshot("omoritest_beach_from_pier.png"));
        commands(1, forestTp(90, 2, 14, HsWorld.placement(90).y() + 2.5F, -90, 12));
        step(40, () -> screenshot("omoritest_beach_shore_low.png"));
        commands(1, forestTp(90, 16, 17, HsWorld.placement(90).y() + 5, 135, 30));
        step(40, () -> screenshot("omoritest_beach_shore_above.png"));
        commands(1, forestTp(90, 6.5F, 17.5F, HsWorld.placement(90).y() + 2.5F, 135, 30));
        step(40, () -> screenshot("omoritest_beach_sand_things.png"));
        commands(1, forestTp(90, 8, 28, HsWorld.placement(90).y() + 3, 180, 30));
        step(40, () -> screenshot("omoritest_beach_flowers.png"));
        // PYREFLY FOREST's pond under its fall (map 153), moving.
        commands(1, forestTp(153, 12, 19, HsWorld.placement(153).y() + 7, 180, 35));
        step(60, () -> screenshot("omoritest_pyrefly_pond_0.png"));
        step(5, () -> screenshot("omoritest_pyrefly_pond_1.png"));
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival");

        section("crops_edge");
        // The CROPS' east edge (map 95, where the WINDMILLS' raised ground meets it): its trees all stand. Only a tree
        // under another map's ground, where two are laid over each other, is buried (still some by the stump, map 89,
        // and by the TRAIN STATION, 105, laid over the lake's).
        commands(1, "class @s omori", "gamemode spectator", "vastforest unlock all", "time set noon");
        step(1, () -> {
            com.omori.omorimod.headspace.HsMap crops = Headspace.map(95);
            int edge = 0, edgeBuried = 0;
            for (int i = 0; i < crops.things.size(); i++) {
                var t = crops.things.get(i);
                int tx = Math.floorDiv(t.left() + t.w() / 2, 32), ty = Math.floorDiv(t.planeZ(), 32);
                if (t.style() != 0 || tx < 48 || ty < 8 || ty > 21) continue;
                edge++;
                if (Headspace.buried(95, i)) edgeBuried++;
            }
            int[] under = new int[2];
            for (int k = 0; k < 2; k++) {
                int id = k == 0 ? 89 : 105;
                for (int i = 0; i < Headspace.map(id).things.size(); i++) if (Headspace.buried(id, i)) under[k]++;
            }
            LOGGER.info("[OMORITEST] the CROPS' east edge: {} trees, {} buried; buried under another map: {} on 89, {} on 105", edge, edgeBuried, under[0], under[1]);
            check("the CROPS' east edge by the WINDMILLS: its trees all there", edge >= 12 && edgeBuried == 0);
            check("...the trees under another map's ground still buried (by the stump, the TRAIN STATION)", under[0] > 0 && under[1] > 0);
        });
        step(1, () -> mc.options.hideGui = true);
        commands(100, forestTp(95, 40, 34, HsWorld.placement(95).y() + 25, 180, 50));
        step(1, () -> screenshot("omoritest_crops_edge.png"));
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival");

        section("pinwheels");
        // The pinwheels turning as in OMORI (DW_VastForestPINWHEEL's three drawings, a fifth of a second each, all of
        // them together); their grass foot only where they stand on grass: in the water, their pole going on down into it.
        com.omori.omorimod.headspace.HsMap lake = Headspace.map(103);
        com.omori.omorimod.headspace.HsMap.Thing wetPin = pinwheelNear(lake, 43, 20);
        float wetX = (wetPin.left() + 42) / 32F, wetY = (wetPin.top() + wetPin.h()) / 32F, lakeY = HsWorld.placement(103).y() + 1 + 2 * lake.level(43, 20);
        commands(1, "class @s omori", "gamemode spectator", "vastforest unlock all", forestTp(103, wetX, wetY + 4.5F, lakeY + 5, 180, 5));
        step(1, () -> mc.options.hideGui = true);
        step(60, () -> {
            int turning = 0, all = 0, wet = 0, wetFooted = 0, footed = 0;
            for (int id : new int[]{99, 100, 102, 103}) {
                com.omori.omorimod.headspace.HsMap m = Headspace.map(id);
                com.mojang.blaze3d.platform.NativeImage atlas;
                try (java.io.InputStream in = mc.getResourceManager().open(ResourceLocation.fromNamespaceAndPath("omori", "textures/headspace/" + id + "_things.png"))) {
                    atlas = com.mojang.blaze3d.platform.NativeImage.read(in);
                } catch (java.io.IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
                for (com.omori.omorimod.headspace.HsMap.Thing t : m.things) {
                    if (t.w() != 85) continue;
                    all++;
                    if (t.frameCount() == 3 && t.frameMs() == 200) turning++;
                    // Its grass foot: the forest's teal (36F5D9, 36D2D2) in its drawings' last rows.
                    boolean foot = false;
                    for (int k = 0; k < t.frameCount(); k++) {
                        com.omori.omorimod.headspace.HsMap.Thing d = t.frame(k);
                        for (int y = d.h() - 4; y < d.h(); y++) for (int x = 0; x < d.w(); x++) {
                            int c = atlas.getPixelRGBA(d.u() + x, d.v() + y);
                            foot |= c == 0xFFD9F536 || c == 0xFFD2D236;
                        }
                    }
                    if (foot) footed++;
                    if (com.omori.omorimod.client.HeadspaceGrounds.water(m, Math.floorDiv(t.left() + 42, 32), Math.floorDiv(t.top() + t.h() - 1, 32))) {
                        wet++;
                        if (foot) wetFooted++;
                    }
                }
                atlas.close();
            }
            LOGGER.info("[OMORITEST] pinwheels: {} in all, {} turning (3 drawings, 200 ms), {} with a grass foot; {} standing in water, {} of them with one",
                    all, turning, footed, wet, wetFooted);
            check("the pinwheels (maps 99, 100, 102, 103) turning: three drawings each, a fifth of a second", all == 33 && turning == all);
            check("...a grass foot on grass only: none in the water, the pole on down into it", wet >= 4 && wetFooted == 0 && footed > 0 && footed < all);
        });
        java.util.Set<Integer> turns = new java.util.HashSet<>();
        for (int i = 0; i < 12; i++) {
            step(2, () -> turns.add(wetPin.frameAt(net.minecraft.Util.getMillis())));
        }
        step(1, () -> check("...turning as the time goes: its three drawings in a second", turns.containsAll(List.of(0, 1, 2))));
        // (Each a little over a drawing after the last: each turned on.)
        for (int i = 0; i < 3; i++) {
            int shot = i;
            step(5, () -> {
                LOGGER.info("[OMORITEST] pinwheel shot {}: drawing {}", shot, wetPin.frameAt(net.minecraft.Util.getMillis()));
                screenshot("omoritest_pinwheel_turning_" + shot + ".png");
            });
        }
        commands(1, forestTp(103, wetX, wetY + 1.3F, lakeY + 1.6F, 180, 25));
        step(40, () -> screenshot("omoritest_pinwheel_in_water.png"));
        com.omori.omorimod.headspace.HsMap meadow = Headspace.map(99);
        com.omori.omorimod.headspace.HsMap.Thing dryPin = pinwheelNear(meadow, 31, 45);
        commands(1, forestTp(99, (dryPin.left() + 42) / 32F, (dryPin.top() + dryPin.h()) / 32F + 1.3F,
                HsWorld.placement(99).y() + 1 + 2 * meadow.level(31, 45) + 1.6F, 180, 25));
        step(60, () -> screenshot("omoritest_pinwheel_on_grass.png"));
        // (PINWHEEL FOREST's paths where a tree stood on their corner (tiles 50,14 and 48,45): the path going on under it,
        // as OMORI draws it; seen from above.)
        commands(1, forestTp(99, 50.5F, 16.5F, HsWorld.placement(99).y() + 1 + 2 * meadow.level(50, 14) + 7, 180, 55));
        step(40, () -> screenshot("omoritest_path_99_50_14.png"));
        commands(1, forestTp(99, 48.5F, 47.5F, HsWorld.placement(99).y() + 1 + 2 * meadow.level(48, 45) + 7, 180, 55));
        step(40, () -> screenshot("omoritest_path_99_48_45.png"));
        // (The playground's way north, between its cliffs: grass, not OMORI's stairs drawn on the ground.)
        commands(1, forestTp(Headspace.PLAYGROUND, 22F, 12.5F, HsWorld.placement(Headspace.PLAYGROUND).y() + 7, 180, 45));
        step(40, () -> screenshot("omoritest_playground_north.png"));
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival");

        section("foggy_bridge");
        // The pier past the EAST FOREST BRIDGE (map 326, the bridges' segment), as in OMORI: through the door of smoke at the
        // bridge's way north (map 101, tile 73, 0), a teleport (a piece of its own, not laid beside the bridge); back
        // through its own at its foot (17, 39). OMORI's fog over both (client/ForestFog), not on the coasts.
        com.omori.omorimod.headspace.HsWorld.Placement bridgeAt = HsWorld.placement(101), pierAt = HsWorld.placement(326);
        commands(1, "class @s omori", "gamemode survival", "vastforest unlock all", "mari reset", "effect give @s minecraft:resistance 600 4 true",
                forestTp(101, 73.5F, 3.5F, bridgeAt.y() + 1, 180, 10));
        serverCheck(1, "the pier: a piece of its own, past the bridge only through its fog", player ->
                pierAt.piece() != bridgeAt.piece() && !HsWorld.seam(101, 326) && com.omori.omorimod.headspace.Headspace.known(326));
        until(80, "on the EAST FOREST BRIDGE: OMORI's fog", () -> com.omori.omorimod.client.ForestFog.amount() >= 1);
        step(1, () -> check("...the forest's pictures fogged by how far they are from the camera (their own shader)",
                com.omori.omorimod.client.HeadspaceShaders.loaded()));
        step(2, () -> {
            LOGGER.info("[OMORITEST] seen through the fog up to {} blocks", com.omori.omorimod.client.ForestFog.farSeen);
            check("...seen through it half as far as before (15 blocks, was 30)", Math.abs(com.omori.omorimod.client.ForestFog.farSeen - 15) < 0.01F);
        });
        step(10, () -> screenshot("omoritest_foggy_bridge_door.png"));
        serverCheck(1, "(OMORI into its way north)", player -> {
            player.teleportTo(player.serverLevel(), bridgeAt.blockX(73) + 1, bridgeAt.y() + 1, bridgeAt.blockZ(0) + 1, 180, 10);
            return true;
        });
        serverUntil(40, "through the door of smoke: on the pier, at its foot", player -> com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 326
                && Math.abs(player.getX() - (pierAt.blockX(17) + 1)) < 1 && Math.abs(player.getZ() - (pierAt.blockZ(39) + 1)) < 1);
        serverCheck(1, "(a step up it)", player -> {
            player.teleportTo(player.serverLevel(), pierAt.blockX(17) + 1, pierAt.y() + 1, pierAt.blockZ(37) + 1, 180, 10);
            return true;
        });
        until(60, "...its fog too", () -> com.omori.omorimod.client.ForestFog.amount() >= 1);
        step(20, () -> screenshot("omoritest_foggy_bridge_pier.png"));
        commands(1, "gamemode spectator", forestTp(326, 17.5F, 38.5F, pierAt.y() + 14, 180, 45));
        step(40, () -> screenshot("omoritest_foggy_bridge_above.png"));
        // (Low along its west walkway: the fog even over the ground, the walkways all seen from above.)
        commands(1, forestTp(326, 6.5F, 37.5F, pierAt.y() + 5, 160, 25));
        step(40, () -> screenshot("omoritest_foggy_bridge_walkway.png"));
        commands(1, "gamemode survival");
        serverCheck(5, "(back at its foot, then onto its way back)", player -> {
            player.teleportTo(player.serverLevel(), pierAt.blockX(17) + 1, pierAt.y() + 1, pierAt.blockZ(38) + 1, 0, 10);
            return true;
        });
        serverCheck(5, "(onto it)", player -> {
            player.teleportTo(player.serverLevel(), pierAt.blockX(17) + 1, pierAt.y() + 1, pierAt.blockZ(39) + 1, 0, 10);
            return true;
        });
        serverUntil(40, "through its door of smoke: back on the bridge, at its way north", player -> com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 101
                && Math.abs(player.getX() - (bridgeAt.blockX(73) + 1)) < 1 && Math.abs(player.getZ() - (bridgeAt.blockZ(0) + 1)) < 1);
        commands(1, forestTp(102, 15.5F, 11.5F, HsWorld.placement(102).y() + 1 + 2 * Headspace.map(102).level(15, 11), 90, 10));
        until(80, "on the EAST COAST: no fog", () -> com.omori.omorimod.client.ForestFog.amount() <= 0);
        commands(1, "effect clear @s");

        section("knife_mining");
        // OMORI digs with its knife, whatever is selected: as an iron pickaxe, axe and shovel (stone, logs, dirt, iron
        // and diamond ore drop; obsidian doesn't), the slashes of its attacks cutting into the block as it goes.
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "clear @s", "mari reset", "kill @e[type=item,distance=..30]",
                "execute in minecraft:overworld run fill 998 -60 1001 1003 -57 1004 air", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0",
                "give @s minecraft:dirt 3");
        // (On the ground first: after the trip from another dimension OMORI is still falling, and digging in the air is 5 times slower.)
        step(20, () -> mc.player.getInventory().selected = 1);
        serverCheck(2, "a block selected, not the knife: still as fast as an iron tool (stone, logs, dirt), what needs iron drops, obsidian doesn't", player -> {
            BlockPos at = new BlockPos(1000, -59, 1002);
            float stone = player.getDigSpeed(net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), at);
            float log = player.getDigSpeed(net.minecraft.world.level.block.Blocks.OAK_LOG.defaultBlockState(), at);
            float dirt = player.getDigSpeed(net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState(), at);
            boolean diamond = player.hasCorrectToolForDrops(net.minecraft.world.level.block.Blocks.DIAMOND_ORE.defaultBlockState(), player.level(), at);
            boolean iron = player.hasCorrectToolForDrops(net.minecraft.world.level.block.Blocks.IRON_ORE.defaultBlockState(), player.level(), at);
            boolean obsidian = player.hasCorrectToolForDrops(net.minecraft.world.level.block.Blocks.OBSIDIAN.defaultBlockState(), player.level(), at);
            LOGGER.info("[OMORITEST] selected {}: dig speed stone {}, log {}, dirt {}; drops diamond ore {}, iron ore {}, obsidian {}",
                    player.getMainHandItem(), stone, log, dirt, diamond, iron, obsidian);
            return !player.getMainHandItem().is(com.omori.omorimod.item.ModItems.SHINY_KNIFE.get())
                    && stone >= 5.9F && log >= 5.9F && dirt >= 5.9F && diamond && iron && !obsidian;
        });
        int[] slashesBefore = {0};
        String[][] digs = {{"stone", "cobblestone"}, {"oak_log", "oak_log"}, {"dirt", "dirt"}, {"iron_ore", "raw_iron"}, {"diamond_ore", "diamond"}};
        for (String[] dig : digs) {
            commands(1, "kill @e[type=item,distance=..30]", "execute in minecraft:overworld run setblock 1000 -59 1002 minecraft:" + dig[0],
                    "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
            step(3, () -> {
                slashesBefore[0] = com.omori.omorimod.client.MiningSlashes.count;
                holdAttack(true);
            });
            // Held as a player holds it (the game digging tick by tick); a look while it goes.
            step(6, () -> {
                if (dig[0].equals("stone")) screenshot("omoritest_knife_mining_stone.png");
                if (dig[0].equals("oak_log")) screenshot("omoritest_knife_mining_log.png");
            });
            step(30, () -> holdAttack(false));
            serverCheck(5, "dug " + dig[0] + " with the knife: " + dig[1] + " dropped", player -> {
                var drops = player.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(4),
                        e -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(e.getItem().getItem()).getPath().equals(dig[1]));
                boolean picked = player.getInventory().countItem(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace(dig[1]))) > (dig[1].equals("dirt") ? 3 : 0);
                LOGGER.info("[OMORITEST] {}: block now {}, drops {}, picked {}", dig[0], player.level().getBlockState(new BlockPos(1000, -59, 1002)), drops.size(), picked);
                return player.level().getBlockState(new BlockPos(1000, -59, 1002)).isAir() && (!drops.isEmpty() || picked);
            });
            step(1, () -> {
                int slashes = com.omori.omorimod.client.MiningSlashes.count - slashesBefore[0];
                LOGGER.info("[OMORITEST] slashes while digging {}: {}", dig[0], slashes);
                check("OMORI's slashes cutting into the " + dig[0], slashes >= 2);
            });
        }
        step(1, () -> mc.player.getInventory().selected = 0);
        commands(1, "clear @s", "kill @e[type=item,distance=..30]", "execute in minecraft:overworld run fill 998 -60 1001 1003 -57 1004 air");

        section("sign_rocks");
        // The signpost out of the playground pointed at where it is drawn (its post, its arms; not beside it); NORTH
        // COAST's boulders standing in the water as its other rocks do.
        commands(1, "class @s omori", "gamemode spectator", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        com.omori.omorimod.headspace.HsMap signMap = Headspace.map(95);
        com.omori.omorimod.headspace.HsMap.Thing sign = signMap.things.stream().filter(com.omori.omorimod.headspace.HsMap.Thing::sign).findFirst().orElseThrow();
        double signX0 = HsWorld.placement(95).blockX(0) + sign.left() / 16.0, signPost = HsWorld.placement(95).blockX(0) + (sign.left() + 15.5) / 16.0;
        double signZ = HsWorld.placement(95).blockZ(0) + sign.planeZ() / 16.0, signY = HsWorld.placement(95).y() + 1;
        double[][] signAims = {{signPost, signY + 1.2, 1}, {signX0 + 0.45, signY + 2.1, 1}, {signX0 - 0.7, signY + 1.2, 0}};
        String[] signAimNames = {"its post", "its arm", "beside it"};
        // (Over it first, flying: the map laid out under OMORI before it stands on it.)
        commands(20, forestTp(95, (sign.left() + 16) / 32F, sign.planeZ() / 32F + 2, 4, 180, 10));
        commands(60, "gamemode survival");
        for (int i = 0; i < signAims.length; i++) {
            double[] aim = signAims[i];
            String name = signAimNames[i];
            serverCheck(1, "(in front of the signpost, looking at " + name + ")", player -> {
                double ex = signPost, ez = signZ + 3.2, ey = signY;
                double dx = aim[0] - ex, dy = aim[1] - (ey + player.getEyeHeight()), dz = signZ - ez;
                float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)), pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
                player.teleportTo(player.serverLevel(), ex, ey, ez, yaw, pitch);
                return true;
            });
            step(i == 0 ? 60 : 10, () -> {
                boolean onSign = mc.hitResult instanceof BlockHitResult b && b.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
                        && mc.level.getBlockState(b.getBlockPos()).is(com.omori.omorimod.headspace.HeadspaceBlocks.SIGN.get());
                LOGGER.info("[OMORITEST] looking at {}: {}", name, mc.hitResult);
                check("the signpost pointed at: " + name + (aim[2] > 0 ? " (it)" : " (not it)"), onSign == (aim[2] > 0));
                screenshot("omoritest_sign_" + name.replace(' ', '_') + ".png");
            });
        }
        commands(1, "gamemode spectator", forestTp(90, 10, 20, 6, 180, 15));
        step(1, () -> mc.options.hideGui = true);
        step(60, () -> screenshot("omoritest_rocks_beach.png"));
        commands(1, forestTp(90, 7, 9, 4, 120, 10));
        step(40, () -> screenshot("omoritest_rocks_left.png"));
        commands(1, forestTp(90, 13, 9, 4, -120, 10));
        step(40, () -> screenshot("omoritest_rocks_right.png"));
        commands(1, forestTp(90, 10, 16, 22, 180, 50));
        step(40, () -> screenshot("omoritest_rocks_above.png"));
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival");

        section("forest_segments");
        // The Vast Forest a piece at a time: all locked, only the stump and the playground; glitches where the rest
        // would begin; walking on there, walled; brought into a part that isn't there, back at the stump. The beach
        // unlocked, walked onto. The pinwheels and the train station's there, not the bridges: glitches where they meet.
        commands(1, "class @s omori", "gamemode spectator", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        commands(20, "vastforest lock all");
        step(10, () -> {
            var edges = com.omori.omorimod.client.ForestGlitchTraces.edges();
            LOGGER.info("[OMORITEST] glitch edges, all locked: {}", edges.size());
            check("all locked: glitches where the rest of the forest would begin", edges.size() > 20
                    && !com.omori.omorimod.headspace.ForestSegments.clientOpen(90) && com.omori.omorimod.headspace.ForestSegments.clientOpen(92));
        });
        step(1, () -> mc.options.hideGui = true);
        String[][] segViews = {{"stump_north", "89", "10.5", "9", "4", "180", "8"}, {"stump_west", "89", "6", "14.5", "4", "90", "8"},
                {"stump_east", "89", "15", "15.5", "4", "-90", "8"}, {"playground_south", "92", "23", "37", "5", "0", "12"}};
        for (String[] v : segViews) {
            commands(1, forestTp(Integer.parseInt(v[1]), Float.parseFloat(v[2]), Float.parseFloat(v[3]), Float.parseFloat(v[4]),
                    Float.parseFloat(v[5]), Float.parseFloat(v[6])));
            step(50, () -> screenshot("omoritest_segments_" + v[0] + ".png"));
        }
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival", forestTp(89, 10.5F, 4.5F, 1.05F, 180, 0));
        step(5, () -> mc.options.keyUp.setDown(true));
        step(50, () -> mc.options.keyUp.setDown(false));
        serverCheck(5, "walking on to the beach, not there: walled at the stump's edge", player -> {
            int at = Headspace.mapAt(player.getX(), player.getY(), player.getZ());
            LOGGER.info("[OMORITEST] walked north: map {} tile y {}", at, Headspace.tileY(89, player.getZ()));
            return at == 89 && Headspace.tileY(89, player.getZ()) >= 0;
        });
        commands(1, forestTp(95, 20.5F, 20.5F, 1.05F, 0, 0));
        serverCheck(20, "brought into the crossroads, not there: back at the stump", player -> {
            int at = Headspace.mapAt(player.getX(), player.getY(), player.getZ());
            LOGGER.info("[OMORITEST] after /tp into map 95: map {}", at);
            return at == Headspace.STUMP;
        });
        commands(1, "vastforest unlock beach", forestTp(89, 10.5F, 4.5F, 1.05F, 180, 0));
        step(5, () -> mc.options.keyUp.setDown(true));
        step(60, () -> mc.options.keyUp.setDown(false));
        serverCheck(5, "the beach unlocked: walked onto", player -> {
            int at = Headspace.mapAt(player.getX(), player.getY(), player.getZ());
            LOGGER.info("[OMORITEST] walked north, the beach unlocked: map {}", at);
            return at == 90;
        });
        step(10, () -> screenshot("omoritest_segments_beach_open.png"));
        commands(1, "vastforest unlock crops", "vastforest unlock windmills", "vastforest unlock train", "gamemode spectator",
                forestTp(99, 78, 38.5F, 4, -90, 8));
        step(1, () -> mc.options.hideGui = true);
        step(60, () -> screenshot("omoritest_segments_bridges_locked.png"));
        commands(1, "vastforest unlock bridges");
        step(60, () -> screenshot("omoritest_segments_bridges_open.png"));
        step(1, () -> {
            mc.options.hideGui = false;
            LOGGER.info("[OMORITEST] glitch edges, all but the stump's three and BASIL's: {}", com.omori.omorimod.client.ForestGlitchTraces.edges().size());
        });
        commands(1, "vastforest unlock all", "gamemode survival");
        step(5, () -> check("all unlocked: no glitches", com.omori.omorimod.client.ForestGlitchTraces.edges().isEmpty()));

        section("forest_story");
        // The Vast Forest's story: at first no RECYCLING MACHINE; "Mari?" there, the glitches spread round the parts
        // not there; met (her first words; NO glitches into YES); with her at the way into the crossroads, her worry;
        // back, the RECYCLING MACHINE glitches into being (the camera on it); used, what she makes of it, the LOST
        // DATA in the mirror; the mirror gives it; recycled (1), a BREAD, "underwhelming"; the way out comes (a dirt
        // tesseract); into it: a glitched loading screen, the Overworld's spawn, her words there. Falls don't hurt her;
        // the KEYS a pixel deep.
        commands(1, "class @s omori", "gamemode spectator", "effect clear @s", "clear @s", "recycle reset",
                "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        commands(20, forestTp(92, 23, 36, 1, 180, 10), "vastforest lock all", "vastforest story start", "mari reset",
                // (Nothing of the user's world to fight meanwhile.)
                "kill @e[type=!minecraft:player,distance=..160]", "effect give @s minecraft:resistance 900 4 true");
        step(40, () -> { });
        serverCheck(1, "from the start: no RECYCLING MACHINE, no way out", player -> {
            boolean machine = player.level().getBlockEntity(com.omori.omorimod.recycle.RecycleMachine.pos()) instanceof com.omori.omorimod.recycle.RecycleMachineBlockEntity;
            boolean portal = player.level().getBlockState(com.omori.omorimod.headspace.ForestStory.portalPos()).is(com.omori.omorimod.headspace.HeadspaceBlocks.PORTAL.get());
            LOGGER.info("[OMORITEST] story {}, machine {}, portal {}", com.omori.omorimod.headspace.ForestStory.stage(player.server), machine, portal);
            return com.omori.omorimod.headspace.ForestStory.stage(player.server) == com.omori.omorimod.headspace.ForestStory.Stage.START && !machine && !portal;
        });
        step(1, () -> check("before \"Mari?\": no glitches spreading", !com.omori.omorimod.client.ForestStoryClient.mariAppeared()));
        commands(1, "gamemode survival", forestTp(92, 23, 37, 1, 0, 10), "mari summon");
        step(10, () -> {
            var edge = com.omori.omorimod.client.ForestGlitchTraces.edges().get(0);
            float near = com.omori.omorimod.client.ForestGlitchTraces.near((edge.x0() + edge.x1()) / 2 - edge.outX() * 0.8, (edge.z0() + edge.z1()) / 2 - edge.outZ() * 0.8);
            LOGGER.info("[OMORITEST] glitch beside an edge: {}", near);
            check("\"Mari?\" there: the glitches spread round the parts not there", com.omori.omorimod.client.ForestStoryClient.mariAppeared() && near > 0.5F);
        });
        step(1, () -> mc.options.hideGui = true);
        String[][] spreadViews = {{"playground", "92", "23", "39", "3", "0", "22"}, {"stump", "89", "10.5", "5", "3", "180", "18"}};
        for (String[] v : spreadViews) {
            commands(1, "gamemode spectator", forestTp(Integer.parseInt(v[1]), Float.parseFloat(v[2]), Float.parseFloat(v[3]), Float.parseFloat(v[4]),
                    Float.parseFloat(v[5]), Float.parseFloat(v[6])));
            step(50, () -> screenshot("omoritest_story_spread_" + v[0] + "_a.png"));
            step(7, () -> screenshot("omoritest_story_spread_" + v[0] + "_b.png"));
        }
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival", forestTp(92, 23, 37, 1, 0, 10));
        serverCheck(20, "(\"Mari?\" beside OMORI, talked to)", player -> {
            var mari = maris(player).get(0);
            mari.teleportTo(player.getX() + 1.5, player.getY(), player.getZ() + 1.5);
            mari.interact(player, InteractionHand.MAIN_HAND);
            return "meet".equals(com.omori.omorimod.headspace.ForestStory.playingForTests(player));
        });
        step(15, () -> check("her first words", sceneLineIs("headspace.omori.story.meet.0")));
        step(20, () -> screenshot("omoritest_story_meet_0.png"));
        for (int i = 1; i <= 3; i++) {
            int line = i;
            step(1, () -> {
                scene().confirm();
                scene().confirm();
            });
            step(15, () -> check("her line " + line, sceneLineIs("headspace.omori.story.meet." + line)));
        }
        step(1, () -> scene().confirm());
        step(5, () -> {
            LOGGER.info("[OMORITEST] asked: {}", scene().choices().stream().map(Component::getString).toList());
            check("\"Do you want to join me?\" YES / NO", scene().choices().size() == 2);
            screenshot("omoritest_story_meet_ask.png");
        });
        step(1, () -> scene().choose(1));
        step(4, () -> {
            check("NO: it glitches, the camera shaking (still asked)", com.omori.omorimod.client.CameraShake.shaking()
                    && sceneLineIs("headspace.omori.story.meet.3"));
            screenshot("omoritest_story_meet_no_0.png");
        });
        step(10, () -> screenshot("omoritest_story_meet_no_1.png"));
        step(14, () -> screenshot("omoritest_story_meet_no_2.png"));
        step(30, () -> check("...into YES: she goes on", sceneLineIs("headspace.omori.story.meet.4")));
        for (int i = 5; i <= 6; i++) {
            int line = i;
            step(1, () -> {
                scene().confirm();
                scene().confirm();
            });
            step(15, () -> check("her line " + line, sceneLineIs("headspace.omori.story.meet." + line)));
        }
        step(10, () -> screenshot("omoritest_story_meet_6.png"));
        step(1, () -> {
            scene().confirm();
            scene().confirm();
        });
        serverCheck(20, "met: she comes along", player -> com.omori.omorimod.headspace.ForestStory.stage(player.server) == com.omori.omorimod.headspace.ForestStory.Stage.MET
                && player.getUUID().equals(maris(player).get(0).owner()) && com.omori.omorimod.headspace.ForestStory.playingForTests(player) == null);
        // At the way into the crossroads, with her: her worry.
        commands(1, forestTp(92, 23, 41.7F, 1, 0, 10));
        serverCheck(2, "(she is with OMORI)", player -> {
            maris(player).get(0).teleportTo(player.getX() + 1, player.getY(), player.getZ() - 1.5);
            return true;
        });
        serverCheck(10, "with her by the glitches: her worry", player -> "warn".equals(com.omori.omorimod.headspace.ForestStory.playingForTests(player)));
        step(15, () -> check("\"W-what is this?\"", sceneLineIs("headspace.omori.story.warn.0")));
        step(10, () -> screenshot("omoritest_story_warn_0.png"));
        for (int i = 1; i <= 2; i++) {
            int line = i;
            step(1, () -> {
                scene().confirm();
                scene().confirm();
            });
            step(15, () -> check("her line " + line, sceneLineIs("headspace.omori.story.warn." + line)));
        }
        step(1, () -> {
            scene().confirm();
            scene().confirm();
        });
        serverCheck(20, "warned", player -> com.omori.omorimod.headspace.ForestStory.stage(player.server) == com.omori.omorimod.headspace.ForestStory.Stage.WARNED);
        // Back past the user's mark (tile 23.6, 36.8) on the way to the playground's middle: the RECYCLING MACHINE glitches
        // into being (not before: just short of the mark, nothing).
        commands(1, forestTp(92, 23.6F, 37.4F, 1, 180, 10));
        serverCheck(10, "short of the mark: no RECYCLING MACHINE yet", player -> com.omori.omorimod.headspace.ForestStory.stage(player.server)
                == com.omori.omorimod.headspace.ForestStory.Stage.WARNED
                && !(player.level().getBlockEntity(com.omori.omorimod.recycle.RecycleMachine.pos()) instanceof com.omori.omorimod.recycle.RecycleMachineBlockEntity));
        commands(1, forestTp(92, 23.5F, 35.5F, 1, 180, 10));
        serverCheck(2, "(she is with OMORI)", player -> {
            maris(player).get(0).teleportTo(player.getX() + 1, player.getY(), player.getZ() + 1);
            return true;
        });
        serverCheck(10, "past the mark: the RECYCLING MACHINE is there", player -> {
            boolean machine = player.level().getBlockEntity(com.omori.omorimod.recycle.RecycleMachine.pos()) instanceof com.omori.omorimod.recycle.RecycleMachineBlockEntity m
                    && m.appeared() >= 0;
            return machine && "machine".equals(com.omori.omorimod.headspace.ForestStory.playingForTests(player))
                    && com.omori.omorimod.headspace.ForestStory.stage(player.server) == com.omori.omorimod.headspace.ForestStory.Stage.MACHINE;
        });
        step(10, () -> check("the camera turned to it", com.omori.omorimod.client.ForestStoryClient.focused() != null));
        step(10, () -> screenshot("omoritest_story_machine_0.png"));
        step(20, () -> screenshot("omoritest_story_machine_1.png"));
        step(25, () -> screenshot("omoritest_story_machine_2.png"));
        step(40, () -> screenshot("omoritest_story_machine_3.png"));
        step(30, () -> check("\"What is that?\"", sceneLineIs("headspace.omori.story.machine.0")));
        step(10, () -> screenshot("omoritest_story_machine_line.png"));
        step(1, () -> {
            scene().confirm();
            scene().confirm();
        });
        step(15, () -> check("her line 1", sceneLineIs("headspace.omori.story.machine.1")));
        step(1, () -> {
            scene().confirm();
            scene().confirm();
        });
        step(20, () -> check("over: the camera free", scene() == null && com.omori.omorimod.client.ForestStoryClient.focused() == null));
        // /recycle remove: its coming undone (gone); back out past the mark and in again: it comes again.
        commands(1, "recycle remove");
        step(10, () -> { });
        serverCheck(1, "/recycle remove: gone, the story back before it", player -> com.omori.omorimod.headspace.ForestStory.stage(player.server)
                == com.omori.omorimod.headspace.ForestStory.Stage.WARNED
                && !(player.level().getBlockEntity(com.omori.omorimod.recycle.RecycleMachine.pos()) instanceof com.omori.omorimod.recycle.RecycleMachineBlockEntity));
        commands(1, forestTp(92, 23.6F, 39, 1, 180, 10));
        commands(5, forestTp(92, 23.5F, 35.5F, 1, 180, 10));
        serverCheck(10, "out and back past the mark: it comes again", player -> "machine".equals(com.omori.omorimod.headspace.ForestStory.playingForTests(player))
                && player.level().getBlockEntity(com.omori.omorimod.recycle.RecycleMachine.pos()) instanceof com.omori.omorimod.recycle.RecycleMachineBlockEntity);
        step(1, () -> mc.setScreen(null));
        step(5, () -> { });
        serverCheck(1, "(its beat over)", player -> com.omori.omorimod.headspace.ForestStory.playingForTests(player) == null);
        commands(1, forestTp(92, 24, 36, 1, 90, 10));
        // Used: what she makes of it; the LOST DATA in the mirror.
        serverCheck(1, "(the RECYCLING MACHINE used)", player -> {
            useAt(player, com.omori.omorimod.recycle.RecycleMachine.pos());
            return true;
        });
        step(10, () -> check("its list: 1 LOST DATA; what \"Mari?\" makes of it", mc.screen instanceof com.omori.omorimod.client.RecycleScreen s
                && s.entries().size() == 1 && s.entries().get(0).needed() == 1
                && s.message().getContents() instanceof TranslatableContents t && t.getKey().equals("headspace.omori.story.machine_hint")));
        step(40, () -> screenshot("omoritest_story_machine_hint.png"));
        step(1, () -> mc.setScreen(null));
        serverCheck(1, "hinted", player -> com.omori.omorimod.headspace.ForestStory.stage(player.server) == com.omori.omorimod.headspace.ForestStory.Stage.HINTED);
        commands(1, forestTp(92, 20.5F, 31.2F, 1, 180, 8));
        step(30, () -> {
            check("the LOST DATA in the mirror", com.omori.omorimod.client.ForestStoryClient.stage() == com.omori.omorimod.headspace.ForestStory.Stage.HINTED);
            screenshot("omoritest_story_mirror_lost_data.png");
        });
        serverCheck(1, "the mirror used: it gives it", player -> {
            Headspace.useMirror(player);
            return com.omori.omorimod.headspace.ForestStory.stage(player.server) == com.omori.omorimod.headspace.ForestStory.Stage.GIVEN;
        });
        step(4, () -> {
            check("the mirror glitching", com.omori.omorimod.client.ForestStoryClient.mirrorGlitching());
            screenshot("omoritest_story_mirror_glitch.png");
        });
        serverCheck(20, "a LOST DATA out of the mirror", player -> !player.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                player.getBoundingBox().inflate(10), e -> e.getItem().is(com.omori.omorimod.item.ModItems.LOST_DATA.get())).isEmpty());
        step(5, () -> screenshot("omoritest_story_mirror_after.png"));
        serverCheck(1, "(she is with OMORI)", player -> {
            maris(player).get(0).teleportTo(player.getX() + 1, player.getY(), player.getZ() + 1);
            return true;
        });
        step(20, () -> check("\"OMORI, wait, that's the thing the machine asked for!\"", sceneLineIs("headspace.omori.story.mirror.0")));
        step(10, () -> screenshot("omoritest_story_mirror_line.png"));
        step(1, () -> {
            scene().confirm();
            scene().confirm();
        });
        // Given to the RECYCLING MACHINE: a BREAD; 2 s later, "underwhelming"; then the way out comes.
        step(15, () -> { });
        serverCheck(1, "(OMORI with the LOST DATA in front of its chute, \"Mari?\" beside)", player -> {
            player.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(20),
                    e -> e.getItem().is(com.omori.omorimod.item.ModItems.LOST_DATA.get())).forEach(e -> e.getItem().setCount(0));
            player.getInventory().add(new net.minecraft.world.item.ItemStack(com.omori.omorimod.item.ModItems.LOST_DATA.get()));
            Vec3 at = com.omori.omorimod.recycle.RecycleMachine.world(17.5, 0, 32);
            player.teleportTo(player.serverLevel(), at.x, at.y, at.z, -90, 10);
            maris(player).get(0).teleportTo(at.x + 1, at.y, at.z + 1.5);
            return true;
        });
        serverCheck(20, "taken: it recycles", player -> com.omori.omorimod.recycle.RecycleMachine.givenForTests(player.server, 0) == 1);
        serverCheck(com.omori.omorimod.recycle.RecycleMachine.GIVE_AT + 10, "a BREAD out of its chute", player -> {
            Vec3 chute = com.omori.omorimod.recycle.RecycleMachine.hole();
            var breads = player.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(chute, chute).inflate(2.5),
                    e -> e.getItem().is(com.omori.omorimod.item.ModItems.BREAD.get()) && e.getAge() < 200);
            return breads.size() == 1 && com.omori.omorimod.headspace.ForestStory.stage(player.server) == com.omori.omorimod.headspace.ForestStory.Stage.RECYCLED;
        });
        step(10, () -> check("not yet: 2 s later", !sceneLineIs("headspace.omori.story.underwhelming.0")));
        step(40, () -> check("\"Well, that's underwhelming.\"", sceneLineIs("headspace.omori.story.underwhelming.0")));
        step(10, () -> screenshot("omoritest_story_underwhelming.png"));
        step(1, () -> {
            scene().confirm();
            scene().confirm();
        });
        serverCheck(20, "the way out comes", player -> player.level().getBlockState(com.omori.omorimod.headspace.ForestStory.portalPos())
                .is(com.omori.omorimod.headspace.HeadspaceBlocks.PORTAL.get()) && "portal".equals(com.omori.omorimod.headspace.ForestStory.playingForTests(player)));
        step(3, () -> check("the camera snapped to it, shaking hard, errors on the screen", com.omori.omorimod.client.ForestStoryClient.focused() != null
                && com.omori.omorimod.client.CameraShake.shaking() && com.omori.omorimod.client.ForestStoryClient.screenErrors() > 0));
        step(4, () -> screenshot("omoritest_story_portal_0.png"));
        step(8, () -> screenshot("omoritest_story_portal_1.png"));
        step(12, () -> screenshot("omoritest_story_portal_2.png"));
        step(18, () -> screenshot("omoritest_story_portal_3.png"));
        // Her "...", faceless: everything held still (the game paused, every sound with it, the screen a fifth red) until
        // any key or button; then gone, everything going on where it was.
        long[] heldAt = new long[1];
        step(40, () -> {
            heldAt[0] = mc.level.getGameTime();
            check("\"...\": everything held still (the game paused, its sounds too)", sceneLineIs("headspace.omori.story.portal.0")
                    && scene().holding() && com.omori.omorimod.client.Freeze.on() && mc.isPaused());
        });
        step(10, () -> screenshot("omoritest_story_portal_line.png"));
        step(10, () -> check("...the world held: its time doesn't go on", mc.level.getGameTime() == heldAt[0] && scene() != null && scene().holding()));
        // (Any key: Q.)
        step(1, () -> scene().keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_Q, 0, 0));
        step(3, () -> check("any key: everything goes on, her line gone", !com.omori.omorimod.client.Freeze.on() && !mc.isPaused()
                && (scene() == null || scene().line() == null)));
        serverCheck(20, "it is there", player -> com.omori.omorimod.headspace.ForestStory.stage(player.server) == com.omori.omorimod.headspace.ForestStory.Stage.PORTAL);
        step(1, () -> {
            mc.options.hideGui = true;
            Vec3 p = com.omori.omorimod.headspace.ForestStory.portal();
            com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(p.add(1, 0.4, -3.2), p));
        });
        for (int i = 0; i < 3; i++) {
            int k = i;
            step(i == 0 ? 10 : 9, () -> screenshot("omoritest_story_tesseract_" + k + ".png"));
        }
        step(1, () -> {
            com.omori.omorimod.client.CameraFix.cameraOn(mc.player);
            mc.options.hideGui = false;
        });
        // Into it: the loading screen, glitched; the Overworld's spawn; what she says there.
        serverCheck(1, "(OMORI into the way out, \"Mari?\" beside)", player -> {
            Vec3 p = com.omori.omorimod.headspace.ForestStory.portal();
            maris(player).get(0).teleportTo(p.x + 1.5, p.y - com.omori.omorimod.headspace.ForestStory.PORTAL_UP, p.z + 1);
            player.teleportTo(player.serverLevel(), p.x, p.y - com.omori.omorimod.headspace.ForestStory.PORTAL_UP, p.z + 0.5, 180, 0);
            return true;
        });
        step(6, () -> {
            check("Minecraft's loading screen, glitched", mc.screen instanceof net.minecraft.client.gui.screens.ReceivingLevelScreen
                    && com.omori.omorimod.client.ForestStoryClient.loadingGlitched());
            screenshot("omoritest_story_loading_0.png");
        });
        step(8, () -> screenshot("omoritest_story_loading_1.png"));
        serverCheck(40, "at the Overworld's spawn", player -> {
            LOGGER.info("[OMORITEST] after the way out: {} {}", player.level().dimension().location(), player.position());
            return player.level().dimension() == net.minecraft.world.level.Level.OVERWORLD;
        });
        step(85, () -> check("\"Where are we?\"", sceneLineIs("headspace.omori.story.overworld.0")));
        step(10, () -> screenshot("omoritest_story_overworld_0.png"));
        for (int i = 1; i <= 3; i++) {
            int line = i;
            step(1, () -> {
                scene().confirm();
                scene().confirm();
            });
            step(15, () -> check("her line " + line, sceneLineIs("headspace.omori.story.overworld." + line)));
        }
        step(5, () -> screenshot("omoritest_story_overworld_3.png"));
        step(1, () -> {
            scene().confirm();
            scene().confirm();
        });
        serverCheck(20, "visited", player -> com.omori.omorimod.headspace.ForestStory.stage(player.server) == com.omori.omorimod.headspace.ForestStory.Stage.VISITED);
        // Her falls don't hurt her.
        float[] mariHeart = {0};
        serverCheck(1, "(\"Mari?\" 25 blocks up)", player -> {
            var all = maris(player);
            if (all.isEmpty()) return false;
            var mari = all.get(0);
            mariHeart[0] = mari.getHealth();
            mari.teleportTo(mari.getX(), mari.getY() + 25, mari.getZ());
            return true;
        });
        serverCheck(60, "fallen: not hurt", player -> {
            var mari = maris(player).get(0);
            LOGGER.info("[OMORITEST] Mari's HEART {} -> {}, on the ground {}", mariHeart[0], mari.getHealth(), mari.onGround());
            return mari.onGround() && mari.getHealth() == mariHeart[0] && !mari.isToast();
        });
        // The KEYS: a pixel deep, their edges black.
        commands(1, "keys @s reset", "kill @e[type=omori:key]", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 20");
        serverCheck(5, "(a KEY placed)", player -> {
            var key = new com.omori.omorimod.hangman.KeyEntity(com.omori.omorimod.hangman.ModEntities.KEY.get(), player.level());
            key.setLetter('W');
            key.moveTo(1000.5, -60, 1002, 0, 0);
            player.level().addFreshEntity(key);
            return true;
        });
        step(1, () -> mc.options.hideGui = true);
        double[][] keyViews = {{1000.5, -58.9, 1000.6}, {1001.6, -59, 1001.2}, {1000.2, -58.5, 1003.4}};
        for (int i = 0; i < keyViews.length; i++) {
            double[] v = keyViews[i];
            int k = i;
            step(i == 0 ? 10 : 3, () -> com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(new Vec3(v[0], v[1], v[2]), new Vec3(1000.5, -59.5, 1002))));
            step(4, () -> screenshot("omoritest_story_key_" + k + ".png"));
        }
        step(1, () -> {
            com.omori.omorimod.client.CameraFix.cameraOn(mc.player);
            mc.options.hideGui = false;
        });
        commands(1, "kill @e[type=omori:key]", "vastforest unlock all", "recycle reset", "clear @s", "effect clear @s");

        section("keyhole");
        // NEIGHBOR'S ROOM's door: LOOK INTO THE KEYHOLE goes straight to SOMETHING (every time it's open), then for 5
        // minutes the keyhole and the way back to WHITE SPACE are locked.
        commands(1, "class @s omori", "gamemode survival", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        step(40, () -> { });
        commands(1, "tp @s 1.0 1 11.0 0 0");
        step(20, () -> { });
        serverCheck(1, "(the keyhole open)", player -> {
            com.omori.omorimod.neighbors.NeighborsStory.unlockKeyhole(player);
            return true;
        });
        step(1, () -> WhiteSpaceSceneScreen.speed = 10);
        useNeighbors(WhiteSpaceObject.NR_EXIT_DOOR);
        step(15, () -> check("the door: back, the keyhole, nothing", scene() != null && scene().choices().size() == 3));
        step(1, () -> {
            WhiteSpaceSceneScreen.speed = 1;
            scene().choose(1);
        });
        step(25, () -> check("straight to SOMETHING behind the door", scene() != null && scene().scene() == Scene.KEYHOLE && scene().showsPicture()));
        step(1, () -> screenshot("omoritest_keyhole_1.png"));
        step(20, () -> screenshot("omoritest_keyhole_2.png"));
        step(80, () -> check("...then the room again", mc.screen == null));
        step(1, () -> WhiteSpaceSceneScreen.speed = 10);
        useNeighbors(WhiteSpaceObject.NR_EXIT_DOOR);
        step(6, () -> scene().choose(0));
        step(20, () -> check("within 5 minutes, back to WHITE SPACE: locked", sceneLineIs("neighbors.omori.locked")));
        step(1, () -> scene().confirm());
        serverCheck(5, "...still in NEIGHBOR'S ROOM", player -> com.omori.omorimod.neighbors.NeighborsRoom.isIn(player.level()));
        serverCheck(1, "(the keyhole open again)", player -> {
            com.omori.omorimod.neighbors.NeighborsStory.unlockKeyhole(player);
            return true;
        });

        section("view105");
        commands(1, "class @s omori", "gamemode spectator", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        commands(20, forestTp(105, 6, 52, 14, -150, 38));
        step(80, () -> screenshot("omoritest_v105_a.png"));
        commands(1, forestTp(105, 10, 55, 22, 180, 50));
        step(60, () -> screenshot("omoritest_v105_b.png"));
        commands(1, forestTp(103, 18.5F, 13.5F, 6, 180, 40));
        step(60, () -> screenshot("omoritest_v103_tree.png"));
        serverCheck(1, "(owners round the station)", player -> {
            for (int y = 36; y <= 53; y++) {
                StringBuilder sb = new StringBuilder();
                for (int x = 2; x <= 22; x++) {
                    int o = HsWorld.owns(105, x, y) ? 105 : -1;
                    var at = HsWorld.placement(105);
                    int other = HsWorld.mapAt(at.blockX(x) + 1, at.blockZ(y) + 1);
                    int lv = other < 0 ? -1 : Headspace.map(other).level((int) Headspace.tileX(other, at.blockX(x) + 1), (int) Headspace.tileY(other, at.blockZ(y) + 1));
                    sb.append(other == 105 ? "." : other == 103 ? "3" : other < 0 ? " " : "?").append(lv).append(' ');
                }
                LOGGER.info("[OMORITEST] 105 row {} {}", y, sb);
            }
            return true;
        });

        section("stage");
        // The stage (map 105): its planks solid where they are drawn, half a block up; walked onto.
        commands(1, "class @s omori", "gamemode survival", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        commands(20, forestTpThing(9, 0, 3, 105));
        step(40, () -> { });
        serverCheck(1, "the stage's planks: blocks where it is drawn", player -> {
            var at = HsWorld.placement(105);
            for (var t : Headspace.map(105).things) {
                if (!t.stage()) continue;
                double left = at.blockX(0) + t.left() / 16.0, front = at.blockZ(0) + t.planeZ() / 16.0 + 6 / 16.0;
                int n = 0;
                StringBuilder sb = new StringBuilder();
                for (int bz = (int) Math.floor(front - t.h() / 16.0); bz < front; bz++) {
                    sb.setLength(0);
                    for (int bx = (int) Math.floor(left); bx < left + t.w() / 16.0; bx++) {
                        boolean s = player.level().getBlockState(new BlockPos(bx, 1, bz)).is(com.omori.omorimod.headspace.HeadspaceBlocks.STAGE.get());
                        if (s) n++;
                        sb.append(s ? "#" : player.level().getBlockState(new BlockPos(bx, 1, bz)).getBlock().getDescriptionId().replace("block.omori.hs_", "").substring(0, 2) + " ");
                    }
                    LOGGER.info("[OMORITEST] stage row {} {}", bz, sb);
                }
                return n > 10;
            }
            return false;
        });
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        commands(1, forestTpThing(9, 2, 0, 105));
        step(1, () -> mc.options.keyUp.setDown(true));
        step(25, () -> mc.options.keyUp.setDown(false));
        serverCheck(5, "walked up onto it", player -> {
            LOGGER.info("[OMORITEST] on the stage at {}", player.position());
            return player.getY() > 1.4 && player.getY() < 1.6;
        });
        step(5, () -> screenshot("omoritest_stage.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));

        section("mari_command");
        // /mari: reset, summon, revive, stay, follow, restock.
        commands(1, "class @s omori", "gamemode survival", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        commands(20, forestTp(92, 30, 30, 1, 180, 10));
        commands(20, "mari reset");
        serverCheck(1, "/mari reset: none", player -> maris(player).isEmpty());
        commands(1, "mari summon");
        step(5, () -> { });
        serverCheck(1, "/mari summon: next to the player, following", player -> maris(player).size() == 1
                && player.getUUID().equals(maris(player).get(0).owner()) && maris(player).get(0).distanceTo(player) < 4);
        serverCheck(1, "(TOAST)", player -> {
            maris(player).get(0).hurt(player.damageSources().generic(), 1000);
            return maris(player).get(0).isToast();
        });
        commands(1, "mari revive");
        step(5, () -> { });
        serverCheck(1, "/mari revive: on her feet", player -> !maris(player).get(0).isToast());
        commands(1, "mari stay");
        step(5, () -> { });
        serverCheck(1, "/mari stay: waiting", player -> maris(player).get(0).owner() == null
                && player.getUUID().equals(maris(player).get(0).waitingFor()));
        commands(1, "mari follow");
        step(5, () -> { });
        serverCheck(1, "/mari follow: following", player -> player.getUUID().equals(maris(player).get(0).owner()));
        commands(1, "mari restock");
        commands(5, "mari reset");
        serverCheck(1, "(reset again)", player -> maris(player).isEmpty());

        section("mari");
        // MARI at the playground: the cinematic the first time an OMORI comes in from the stump, "Mari?" there after;
        // she follows (the party: the menu's TAG), is TOAST when beaten, a picnic brings her back.
        commands(1, "class @s omori", "gamemode spectator", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        // (The playground loaded first: a "Mari?" already in the world is gone too.)
        commands(20, "gamemode spectator", forestTp(92, 20, 20, 6, 0, 0));
        step(40, () -> { });
        serverCheck(1, "MARI can appear", player -> {
            com.omori.omorimod.headspace.MariStory.reset(player);
            return true;
        });
        // OMORI walks its way, whatever it does: come in elsewhere, facing away, its keys held (on, sideways,
        // sprinting, jumping), it still stops where it always does (tile 17, 14), looking at her picture.
        HsWorld.Placement mariPlayground = HsWorld.placement(92);
        double[] stopAt = {mariPlayground.blockX(0) + 2 * 17.5, mariPlayground.blockZ(0) + 2 * 14.5};
        step(1, () -> com.omori.omorimod.client.MariCinematic.speed = 3);
        commands(1, "gamemode survival", forestTp(92, 24.5F, 11.5F, 1, 160, 0));
        until(40, "(come in elsewhere: the cinematic)", com.omori.omorimod.client.MariCinematic::running);
        step(1, () -> {
            mc.options.keyUp.setDown(true);
            mc.options.keyLeft.setDown(true);
            mc.options.keySprint.setDown(true);
            mc.options.keyJump.setDown(true);
        });
        until(60, "...its keys doing nothing, it walks its way to where it always stops", () -> stoppedForMari(stopAt));
        step(1, () -> {
            mc.options.keyUp.setDown(false);
            mc.options.keyLeft.setDown(false);
            mc.options.keySprint.setDown(false);
            mc.options.keyJump.setDown(false);
        });
        until(200, "(over)", () -> !com.omori.omorimod.client.MariCinematic.running());
        serverCheck(1, "(MARI can appear again)", player -> {
            com.omori.omorimod.headspace.MariStory.reset(player);
            return true;
        });
        step(1, () -> com.omori.omorimod.client.MariCinematic.speed = 1);
        commands(1, "gamemode survival", forestTp(92, 21.5F, 9, 1, 0, 0));
        step(30, () -> {
            screenshot("omoritest_mari_0_walk.png");
            double[] stop = com.omori.omorimod.client.MariCinematic.stopForTests();
            check("in by the way from the stump: walking its way (half way there)", stop != null
                    && Math.hypot(stop[0] - stopAt[0], stop[1] - stopAt[1]) < 0.01
                    && Math.hypot(mc.player.getX() - stopAt[0], mc.player.getZ() - stopAt[1]) > 4
                    && mc.player.getDeltaMovement().horizontalDistance() > 0.05);
        });
        step(30, () -> screenshot("omoritest_mari_1_turn.png"));
        until(40, "...stopped where it always does, looking at her picture", () -> stoppedForMari(stopAt));
        step(30, () -> screenshot("omoritest_mari_2_picture.png"));
        step(25, () -> screenshot("omoritest_mari_3_joined.png"));
        step(20, () -> screenshot("omoritest_mari_4_glitch.png"));
        step(60, () -> screenshot("omoritest_mari_5_glitch.png"));
        step(85, () -> screenshot("omoritest_mari_7_appeared.png"));
        serverCheck(1, "\"Mari?\" stands at the picnic", player -> {
            LOGGER.info("[OMORITEST] maris {}", maris(player).stream().map(m -> m.position() + (m.isToast() ? " toast" : "")).toList());
            return maris(player).size() == 1;
        });
        serverCheck(1, "an OMORI hitting her: nothing happens", player -> {
            var mari = maris(player).get(0);
            float healthBefore = mari.getHealth();
            player.attack(mari);
            mari.hurt(player.damageSources().playerAttack(player), 10);
            return mari.getHealth() == healthBefore && !mari.isToast();
        });
        step(5, () -> screenshot("omoritest_mari_angry.png"));
        serverCheck(1, "talked to: she follows", player -> {
            var mari = maris(player).get(0);
            mari.interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            com.omori.omorimod.headspace.MariStory.act(player, com.omori.omorimod.network.WhiteSpaceActionPayload.Action.MARI_FOLLOW);
            return player.getUUID().equals(mari.owner());
        });
        step(30, () -> check("her OMORI's player list shows her", com.omori.omorimod.client.MariTabList.listed()));
        step(1, () -> mc.setScreen(null));
        step(1, () -> mc.options.keyPlayerList.setDown(true));
        step(5, () -> screenshot("omoritest_mari_tab.png"));
        commands(1, "team add omoritest_tab", "team modify omoritest_tab color gold", "team modify omoritest_tab prefix {\"text\":\"[TEST] \"}",
                "team join omoritest_tab @s");
        step(10, () -> screenshot("omoritest_mari_tab_team.png"));
        step(1, () -> mc.options.keyPlayerList.setDown(false));
        commands(1, "team remove omoritest_tab", "class @s none", "class @s omori");
        step(5, () -> mc.setScreen(null));
        commands(1, forestTp(92, 30, 30, 1, 180, 10));
        step(80, () -> { });
        serverCheck(1, "...and catches up", player -> maris(player).get(0).distanceTo(player) < 8);
        commands(1, forestTp(92, 30, 30, 1, 0, 15));
        step(10, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(30, () -> screenshot("omoritest_mari_9_following.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        step(1, OmoriMenuScreen::open);
        step(5, () -> press(GLFW.GLFW_KEY_LEFT));
        step(10, () -> screenshot("omoritest_mari_menu.png"));
        step(1, () -> mc.setScreen(null));
        serverCheck(1, "beaten: TOAST", player -> {
            var mari = maris(player).get(0);
            mari.hurt(player.damageSources().generic(), 1000);
            return mari.isToast() && mari.isAlive();
        });
        commands(1, forestTp(92, 36, 30, 1, 0, 15));
        step(80, () -> { });
        serverCheck(1, "TOAST, she still follows", player -> {
            var m = maris(player).get(0);
            LOGGER.info("[OMORITEST] toast at {} player {} dist {} nav done {}", m.position(), player.position(), m.distanceTo(player), m.getNavigation().isDone());
            return m.distanceTo(player) < 8;
        });
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(30, () -> screenshot("omoritest_mari_toast.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        commands(1, "kill @e[type=omori:mari]");
        step(40, () -> { });
        serverCheck(1, "killed: back a second later, TOAST", player -> {
            LOGGER.info("[OMORITEST] after kill {}", maris(player).stream().map(m -> m.position() + (m.isToast() ? " toast " : " ") + m.owner()).toList());
            return maris(player).size() == 1 && maris(player).get(0).isToast() && player.getUUID().equals(maris(player).get(0).owner());
        });
        commands(1, forestTp(92, 13.5F, 19.5F, 1, 180, 30));
        step(20, () -> WhiteSpaceSceneScreen.speed = 10);
        serverCheck(5, "the picnic's sparkles used", player -> {
            player.setHealth(10);
            BlockPos food = null;
            for (BlockPos p : BlockPos.betweenClosed(player.blockPosition().offset(-8, -2, -8), player.blockPosition().offset(8, 3, 8))) {
                if (player.level().getBlockState(p).is(com.omori.omorimod.headspace.HeadspaceBlocks.PICNIC.get())) { food = p.immutable(); break; }
            }
            LOGGER.info("[OMORITEST] picnic block at {}", food);
            if (food != null) useAt(player, food);
            return food != null;
        });
        step(15, () -> check("\"Would you like to eat some?\" YES / NO", scene() != null && scene().choices().size() == 2));
        step(1, () -> screenshot("omoritest_mari_picnic_ask.png"));
        step(1, () -> scene().choose(0));
        step(6, () -> screenshot("omoritest_mari_picnic_white.png"));
        step(60, () -> { });
        serverCheck(1, "...everyone well: OMORI, and \"Mari?\" back on her feet, JUICE full", player -> {
            var mari = maris(player).get(0);
            return player.getHealth() == player.getMaxHealth() && !mari.isToast() && mari.getHealth() == mari.getMaxHealth()
                    && JuiceUtil.get(mari).current() == JuiceUtil.get(mari).max();
        });
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);
        // The MAILBOX: in 3D, its shop free, until "Mari?" (near) tells OMORI off; free again with her TOAST. (Still at the
        // playground: the story before she takes it for her shop, MariShop, as in a world that hasn't got there yet.)
        serverCheck(1, "(the playground's MAILBOX not taken yet)", player -> {
            com.omori.omorimod.headspace.MariShop.reset(player.server);
            return !com.omori.omorimod.headspace.MariShop.mailboxTaken(player.server);
        });
        commands(1, forestTp(92, 20.5F, 42.5F, 1, 180, 10));
        step(60, () -> screenshot("omoritest_mari_mailbox.png"));
        serverCheck(1, "the MAILBOX used: its shop", player -> {
            com.omori.omorimod.headspace.MailboxShop.restock(player);
            com.omori.omorimod.clams.ClamsUtil.set(player, 500);
            BlockPos box = null;
            for (BlockPos p : BlockPos.betweenClosed(player.blockPosition().offset(-6, -2, -6), player.blockPosition().offset(6, 3, 6))) {
                if (player.level().getBlockState(p).is(com.omori.omorimod.headspace.HeadspaceBlocks.MAILBOX.get())) { box = p.immutable(); break; }
            }
            if (box != null) useAt(player, box);
            return box != null && maris(player).get(0).distanceTo(player) < 10;
        });
        step(10, () -> check("its ten things, free, \"no one inside\"", mc.screen instanceof com.omori.omorimod.client.ShopScreen s
                && s.entries().size() == 10 && s.entries().stream().allMatch(e -> e.price() == 0)));
        step(30, () -> screenshot("omoritest_mari_shop.png"));
        step(1, () -> { if (mc.screen instanceof com.omori.omorimod.client.ShopScreen s) s.take(); });
        step(10, () -> check("taken for nothing with \"Mari?\" there: told off, prices OMORI's", mc.screen instanceof com.omori.omorimod.client.ShopScreen s
                && s.entries().get(0).price() == 9 && s.entries().get(0).stock() == 5));
        step(30, () -> screenshot("omoritest_mari_shop_scold.png"));
        step(1, () -> { if (mc.screen instanceof com.omori.omorimod.client.ShopScreen s) s.choose(9); });
        step(5, () -> screenshot("omoritest_mari_shop_bottom.png"));
        step(1, () -> { if (mc.screen instanceof com.omori.omorimod.client.ShopScreen s) s.choose(0); });
        serverCheck(1, "(\"Mari?\" TOAST)", player -> {
            maris(player).get(0).hurt(player.damageSources().generic(), 1000);
            return maris(player).get(0).isToast();
        });
        step(1, () -> { if (mc.screen instanceof com.omori.omorimod.client.ShopScreen s) s.take(); });
        step(10, () -> check("...her TOAST: free", mc.screen instanceof com.omori.omorimod.client.ShopScreen s
                && s.entries().get(0).price() == 0 && s.entries().get(0).stock() == 4));
        serverCheck(1, "...no CLAMS paid", player -> com.omori.omorimod.clams.ClamsUtil.get(player) == 500);
        step(1, () -> mc.setScreen(null));
        // Waiting, beaten: TOAST, she follows.
        serverCheck(1, "waiting, beaten: TOAST, she goes after OMORI", player -> {
            var mari = maris(player).get(0);
            mari.revive();
            mari.setOwner(null);
            mari.setWaitingFor(player.getUUID());
            mari.hurt(player.damageSources().generic(), 1000);
            return mari.isToast() && player.getUUID().equals(mari.owner());
        });
        // Waiting far away, OMORI at another picnic: she is there, and says sorry.
        serverCheck(1, "(waiting for OMORI here)", player -> {
            var mari = maris(player).get(0);
            mari.revive();
            mari.setOwner(null);
            mari.setWaitingFor(player.getUUID());
            return true;
        });
        step(50, () -> { });
        commands(1, forestTp(96, 12, 27, 1, 180, 20));
        step(40, () -> screenshot("omoritest_mari_came.png"));
        serverCheck(1, "she came to that picnic", player -> {
            var all = maris(player);
            LOGGER.info("[OMORITEST] maris after the picnic {}", all.stream().map(m -> m.position().toString()).toList());
            return all.size() == 1 && all.get(0).distanceTo(player) < 8;
        });
        serverCheck(1, "...sorry, when talked to", player -> {
            maris(player).get(0).interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            return true;
        });
        step(30, () -> screenshot("omoritest_mari_sorry.png"));
        step(5, () -> mc.setScreen(null));
        // OMORI leaves the game and comes back.
        serverCheck(1, "OMORI leaves: she goes", player -> {
            maris(player).get(0).setOwner(player.getUUID());
            com.omori.omorimod.headspace.MariStory.onLogout(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent(player));
            com.omori.omorimod.headspace.MariStory.onLogin(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent(player));
            return maris(player).isEmpty();
        });
        step(115, () -> screenshot("omoritest_mari_welcome.png"));
        serverCheck(1, "...back 5 s after it is, next to it", player -> maris(player).size() == 1 && maris(player).get(0).distanceTo(player) < 5);
        commands(1, "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        step(40, () -> { });
        serverCheck(1, "she comes along to another dimension", player -> !maris(player).isEmpty() && maris(player).get(0).distanceTo(player) < 6);
        serverCheck(1, "(gone for good, for the next tests)", player -> {
            com.omori.omorimod.headspace.MariStory.reset(player);
            return true;
        });

        section("mari_edge");
        // "Mari?" in trouble: fallen off a map, out of the world, left behind far away; the MAILBOX with a full
        // inventory; the game left and joined again (her OMORI's player list still shows her).
        commands(1, "class @s omori", "gamemode survival", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        commands(20, forestTp(92, 30, 30, 1, 180, 10));
        step(30, () -> { });
        serverCheck(1, "\"Mari?\" following", player -> com.omori.omorimod.headspace.MariStory.summonFor(player) != null);
        step(20, () -> { });
        serverCheck(1, "(dropped below the map)", player -> {
            var m = maris(player).get(0);
            m.teleportTo(m.getX(), -30, m.getZ());
            return true;
        });
        step(20, () -> { });
        serverCheck(1, "fallen off a map: back next to OMORI, alive, one of her", player -> {
            var all = maris(player);
            LOGGER.info("[OMORITEST] after the fall {}", all.stream().map(m -> m.position() + " " + m.isToast()).toList());
            return all.size() == 1 && all.get(0).distanceTo(player) < 5 && all.get(0).getY() > 0;
        });
        step(60, () -> { });
        serverCheck(1, "...and still one after a while (no loop)", player -> maris(player).size() == 1);
        commands(1, "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        step(40, () -> { });
        serverCheck(1, "(out of the overworld)", player -> {
            var all = maris(player);
            LOGGER.info("[OMORITEST] in the overworld {}", all.stream().map(m -> m.position().toString()).toList());
            if (all.isEmpty()) return false;
            all.get(0).teleportTo(all.get(0).getX(), -200, all.get(0).getZ());
            return true;
        });
        step(30, () -> { });
        serverCheck(1, "out of the world: back next to OMORI", player -> maris(player).size() == 1 && maris(player).get(0).distanceTo(player) < 5);
        commands(1, forestTp(92, 30, 30, 1, 180, 10));
        step(40, () -> { });
        commands(1, forestTp(101, 70, 11.5F, 3, 90, 0));
        step(60, () -> { });
        serverCheck(1, "left far behind: next to OMORI again", player -> {
            var all = maris(player);
            LOGGER.info("[OMORITEST] after the far teleport {}", all.stream().map(m -> m.position().toString()).toList());
            return all.size() == 1 && all.get(0).distanceTo(player) < 6;
        });
        commands(1, forestTp(92, 20.5F, 42.5F, 1, 180, 10));
        step(40, () -> { });
        serverCheck(1, "the MAILBOX with a full inventory", player -> {
            com.omori.omorimod.headspace.MailboxShop.restock(player);
            // ("Mari?" TOAST: things free, no telling off.)
            maris(player).get(0).hurt(player.damageSources().generic(), 1000);
            for (int i = 1; i < 36; i++) {
                if (player.getInventory().getItem(i).isEmpty()) player.getInventory().setItem(i, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE, 64));
            }
            BlockPos box = null;
            for (BlockPos p : BlockPos.betweenClosed(player.blockPosition().offset(-6, -2, -6), player.blockPosition().offset(6, 3, 6))) {
                if (player.level().getBlockState(p).is(com.omori.omorimod.headspace.HeadspaceBlocks.MAILBOX.get())) { box = p.immutable(); break; }
            }
            if (box != null) useAt(player, box);
            return box != null;
        });
        step(10, () -> ((com.omori.omorimod.client.ShopScreen) mc.screen).choose(4));
        step(1, () -> { if (mc.screen instanceof com.omori.omorimod.client.ShopScreen s) s.take(); });
        step(10, () -> mc.setScreen(null));
        serverCheck(1, "...what was taken lies in front of OMORI", player -> {
            var items = player.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(3),
                    e -> e.getItem().is(com.omori.omorimod.pocket.PocketItem.TOFU.item()));
            boolean inFront = !items.isEmpty() && items.get(0).position().subtract(player.position()).dot(player.getLookAngle()) > 0.3;
            for (int i = 1; i < 36; i++) {
                if (player.getInventory().getItem(i).is(net.minecraft.world.item.Items.STONE)) player.getInventory().setItem(i, net.minecraft.world.item.ItemStack.EMPTY);
            }
            items.forEach(net.minecraft.world.entity.Entity::discard);
            return inFront;
        });
        step(20, () -> check("her OMORI's list shows her", com.omori.omorimod.client.MariTabList.listed()));
        step(1, OmoriTestMod::rejoin);
        step(160, () -> { });
        step(1, () -> check("joined again: she is back, and in the list", com.omori.omorimod.client.MariTabList.listed()));
        serverCheck(1, "...next to OMORI", player -> maris(player).size() == 1 && maris(player).get(0).distanceTo(player) < 5);
        step(1, () -> mc.options.keyPlayerList.setDown(true));
        step(5, () -> screenshot("omoritest_edge_tab_rejoined.png"));
        step(1, () -> mc.options.keyPlayerList.setDown(false));
        serverCheck(1, "(gone for good, for the next tests)", player -> {
            com.omori.omorimod.headspace.MariStory.reset(player);
            return true;
        });

        section("mari_picnic");
        // "Mari?"'s picnic: refused with a monster near; made where OMORI doesn't look (only her basket while it does,
        // "don't rush me" when talked to); then a safe place (nothing broken or built, no mob's target, she can't be
        // hurt), its food; a bully (not OMORI) hitting OMORI: she shouts, throws things; her cookies; put away when she
        // is told to follow; TOAST, no mob's target; seen as SOMETHING a moment.
        commands(1, "class @s omori", "gamemode survival", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        commands(20, forestTp(92, 30, 30, 1, 180, 10));
        step(30, () -> { });
        serverCheck(1, "\"Mari?\" following", player -> com.omori.omorimod.headspace.MariStory.summonFor(player) != null);
        step(20, () -> WhiteSpaceSceneScreen.speed = 10);
        Vec3[] home = {Vec3.ZERO};
        serverCheck(1, "a monster near: \"too dangerous\", she keeps following", player -> {
            home[0] = player.position();
            var mari = maris(player).get(0);
            var husk = net.minecraft.world.entity.EntityType.HUSK.create(player.serverLevel());
            husk.moveTo(player.getX() + 4, player.getY(), player.getZ(), 0, 0);
            husk.setNoAi(true);
            husk.addTag("picnic_husk");
            player.serverLevel().addFreshEntity(husk);
            com.omori.omorimod.headspace.MariPicnic.start(player, mari);
            return com.omori.omorimod.headspace.MariPicnic.stage(mari) == com.omori.omorimod.headspace.MariPicnic.Stage.NONE
                    && player.getUUID().equals(mari.owner());
        });
        step(10, () -> screenshot("omoritest_picnic_danger.png"));
        commands(1, "kill @e[tag=picnic_husk]");
        serverCheck(1, "asked again: she goes to make it (no longer following)", player -> {
            var mari = maris(player).get(0);
            com.omori.omorimod.headspace.MariPicnic.start(player, mari);
            LOGGER.info("[OMORITEST] picnic stage {} mari at {}", com.omori.omorimod.headspace.MariPicnic.stage(mari), mari.position());
            return com.omori.omorimod.headspace.MariPicnic.stage(mari) == com.omori.omorimod.headspace.MariPicnic.Stage.GOING
                    && mari.owner() == null;
        });
        step(5, () -> screenshot("omoritest_picnic_ok.png"));
        // Watched all along: her basket, nothing more.
        for (int i = 0; i < 30; i++) {
            step(10, () -> faceMari(true));
            if (i % 3 == 0) {
                serverCheck(0, "(on her way)", player -> {
                    var mari = maris(player).get(0);
                    var nav = mari.getNavigation();
                    LOGGER.info("[OMORITEST] going: stage {} at {} center {} nav done {} target {} path {} speed {} delta {}",
                            com.omori.omorimod.headspace.MariPicnic.stage(mari), mari.position(),
                            com.omori.omorimod.headspace.MariPicnic.state(mari).center(), nav.isDone(), nav.getTargetPos(),
                            nav.getPath() == null ? null : nav.getPath().getNodeCount() + " nodes to " + nav.getPath().getTarget() + " reach " + nav.getPath().canReach(),
                            mari.getSpeed(), mari.getDeltaMovement());
                    return true;
                });
            }
        }
        serverCheck(1, "her basket down; watched, nothing more", player -> {
            var mari = maris(player).get(0);
            var picnics = picnics(player);
            LOGGER.info("[OMORITEST] picnic stage {} mari at {} picnics {}", com.omori.omorimod.headspace.MariPicnic.stage(mari), mari.position(),
                    picnics.stream().map(p -> p.position() + (p.complete() ? " complete" : "")).toList());
            return com.omori.omorimod.headspace.MariPicnic.stage(mari) == com.omori.omorimod.headspace.MariPicnic.Stage.BASKET
                    && picnics.size() == 1 && !picnics.get(0).complete();
        });
        step(1, () -> faceMari(true));
        step(5, () -> screenshot("omoritest_picnic_basket.png"));
        serverCheck(1, "(talked to)", player -> {
            maris(player).get(0).interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            return true;
        });
        step(15, () -> check("\"don't rush me\"", sceneLineIs("headspace.omori.mari.busy")));
        step(10, () -> screenshot("omoritest_picnic_busy.png"));
        step(1, () -> { if (scene() != null) scene().confirm(); });
        step(5, () -> { if (scene() != null) scene().confirm(); });
        step(10, () -> check("(the talk over)", scene() == null));
        // Looked away: all of it at once; she sits.
        for (int i = 0; i < 8; i++) {
            step(10, () -> faceMari(false));
        }
        serverCheck(1, "not watched: all of it there, she sits on it", player -> {
            var mari = maris(player).get(0);
            var picnics = picnics(player);
            return com.omori.omorimod.headspace.MariPicnic.stage(mari) == com.omori.omorimod.headspace.MariPicnic.Stage.COMPLETE
                    && picnics.size() == 1 && picnics.get(0).complete() && mari.isPassenger();
        });
        step(1, () -> faceMari(true));
        step(20, () -> screenshot("omoritest_picnic_made.png"));
        serverCheck(1, "(a look from above)", player -> {
            var p = picnics(player).get(0);
            double side = 7;
            double x = p.getX() + (p.alongX() ? 0 : side), z = p.getZ() + (p.alongX() ? side : 0);
            player.connection.teleport(x, p.getY() + 5, z, p.alongX() ? 180 : 90, 35);
            return true;
        });
        step(20, () -> screenshot("omoritest_picnic_above.png"));
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(10, () -> screenshot("omoritest_picnic_above_front.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        serverCheck(1, "nothing broken or built in it", player -> {
            var level = player.serverLevel();
            var p = picnics(player).get(0);
            BlockPos ground = p.blockPosition().below(), air = p.blockPosition().above();
            boolean noBreak = net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(
                    new net.neoforged.neoforge.event.level.BlockEvent.BreakEvent(level, ground, level.getBlockState(ground), player)).isCanceled();
            boolean noBuild = net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent(
                    net.neoforged.neoforge.common.util.BlockSnapshot.create(level.dimension(), level, air), level.getBlockState(ground), player)).isCanceled();
            LOGGER.info("[OMORITEST] no break {} no build {}", noBreak, noBuild);
            return noBreak && noBuild;
        });
        serverCheck(1, "she can't be hurt in it", player -> {
            var mari = maris(player).get(0);
            mari.setHealth(mari.getMaxHealth() - 5);
            mari.hurt(player.damageSources().generic(), 1000);
            return !mari.isToast() && mari.isAlive();
        });
        step(25, () -> { });
        serverCheck(1, "...and is kept whole", player -> maris(player).get(0).getHealth() == maris(player).get(0).getMaxHealth());
        net.minecraft.world.entity.monster.Husk[] husk = {null};
        serverCheck(1, "(OMORI outside, a monster after it)", player -> {
            var p = picnics(player).get(0);
            Vec3 out = outsidePicnic(player, p);
            player.connection.teleport(out.x, out.y, out.z, 0, 0);
            husk[0] = net.minecraft.world.entity.EntityType.HUSK.create(player.serverLevel());
            husk[0].moveTo(p.getX() + 9, p.getY(), p.getZ() + 9, 0, 0);
            husk[0].setNoAi(true);
            husk[0].addTag("picnic_husk");
            player.serverLevel().addFreshEntity(husk[0]);
            husk[0].setTarget(player);
            return husk[0].getTarget() == player;
        });
        serverCheck(1, "(OMORI in it)", player -> {
            var p = picnics(player).get(0);
            double x = p.getX() + (p.alongX() ? 0 : 1.5), z = p.getZ() + (p.alongX() ? 1.5 : 0);
            player.connection.teleport(x, p.getY(), z, 0, 0);
            return p.holds(player);
        });
        step(25, () -> { });
        serverCheck(1, "in it: the monster after OMORI gave up, nobody in it its target", player -> {
            var mari = maris(player).get(0);
            boolean gaveUp = husk[0].getTarget() == null;
            husk[0].setTarget(player);
            boolean notOmori = husk[0].getTarget() == null;
            husk[0].setTarget(mari);
            boolean notMari = husk[0].getTarget() == null;
            LOGGER.info("[OMORITEST] gave up {} not omori {} not mari {}", gaveUp, notOmori, notMari);
            husk[0].discard();
            return gaveUp && notOmori && notMari;
        });
        serverCheck(1, "its food used: \"would you like to eat some?\"", player -> {
            player.setHealth(6);
            picnics(player).get(0).interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            return true;
        });
        step(15, () -> check("...YES / NO", scene() != null && scene().choices().size() == 2));
        step(1, () -> scene().choose(0));
        step(60, () -> { });
        serverCheck(1, "...OMORI well again", player -> player.getHealth() == player.getMaxHealth());
        step(1, () -> mc.setScreen(null));
        // A bully: a player who isn't OMORI (a fake one, among the level's players) hits OMORI where she sees it.
        net.neoforged.neoforge.common.util.FakePlayer[] bully = {null};
        serverCheck(1, "a bully hits OMORI: she stands up, angry", player -> {
            var level = player.serverLevel();
            var p = picnics(player).get(0);
            var mari = maris(player).get(0);
            Vec3 out = outsidePicnic(player, p);
            player.connection.teleport(out.x, out.y, out.z, 0, 0);
            bully[0] = net.neoforged.neoforge.common.util.FakePlayerFactory.get(level,
                    new com.mojang.authlib.GameProfile(java.util.UUID.fromString("00000000-0000-0000-0000-00000000b011"), "Bully"));
            Vec3 away = p.position().subtract(out).multiply(1, 0, 1).normalize().scale(7);
            bully[0].moveTo(p.getX() + away.x, p.getY(), p.getZ() + away.z, 0, 0);
            if (!level.players().contains(bully[0])) level.players().add(bully[0]);
            player.hurt(player.damageSources().playerAttack(bully[0]), 2);
            var s = com.omori.omorimod.headspace.MariPicnic.state(mari);
            LOGGER.info("[OMORITEST] bully at {} omori at {} mari at {} sees {} {}", bully[0].position(), player.position(), mari.position(),
                    mari.hasLineOfSight(player), mari.hasLineOfSight(bully[0]));
            return s.fighting() && !mari.isPassenger() && com.omori.omorimod.emotion.EmotionUtil.get(mari) == com.omori.omorimod.emotion.Emotion.ANGRY;
        });
        step(1, () -> faceMari(true));
        step(20, () -> screenshot("omoritest_picnic_angry.png"));
        serverCheck(1, "OMORI in a fight: no eating", player -> {
            player.setHealth(6);
            picnics(player).get(0).interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            return true;
        });
        step(15, () -> check("...no YES / NO", scene() == null));
        step(5, () -> screenshot("omoritest_picnic_no_eating.png"));
        serverCheck(1, "...HEART as it was", player -> player.getHealth() == 6);
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        for (int i = 0; i < 6; i++) {
            int shot = i;
            step(20, () -> {
                faceMari(true);
                screenshot("omoritest_picnic_throw_" + shot + ".png");
            });
        }
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        serverCheck(1, "she throws things", player -> {
            var s = com.omori.omorimod.headspace.MariPicnic.state(maris(player).get(0));
            LOGGER.info("[OMORITEST] thrown {}", s.thrown());
            return s.fighting() && s.thrown() >= 2;
        });
        net.minecraft.world.entity.animal.Pig[] pig = {null};
        net.minecraft.world.entity.Entity[] milk = {null};
        serverCheck(1, "(ROTTEN MILK at a pig: not undead, so poison takes)", player -> {
            var mari = maris(player).get(0);
            pig[0] = net.minecraft.world.entity.EntityType.PIG.create(player.serverLevel());
            Vec3 at = mari.position().add(mari.getLookAngle().multiply(1, 0, 1).normalize().scale(2.5));
            pig[0].moveTo(at.x, mari.getY(), at.z, 0, 0);
            pig[0].setNoAi(true);
            pig[0].addTag("picnic_husk");
            pig[0].getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);
            pig[0].setHealth(200);
            player.serverLevel().addFreshEntity(pig[0]);
            var t = new com.omori.omorimod.headspace.MariThrown(player.serverLevel(), mari, com.omori.omorimod.headspace.MariThrown.Kind.ROTTEN_MILK);
            t.shoot(pig[0].getX() - t.getX(), pig[0].getY(0.5) - t.getY(), pig[0].getZ() - t.getZ(), 1.0F, 0);
            player.serverLevel().addFreshEntity(t);
            milk[0] = t;
            LOGGER.info("[OMORITEST] milk from {} to pig at {} mari at {}", t.position(), pig[0].position(), mari.position());
            return true;
        });
        step(20, () -> { });
        serverCheck(1, "...hurt, poisoned and withered", player -> {
            boolean ok = pig[0].getHealth() < pig[0].getMaxHealth() && pig[0].hasEffect(net.minecraft.world.effect.MobEffects.POISON)
                    && pig[0].hasEffect(net.minecraft.world.effect.MobEffects.WITHER)
                    && pig[0].getEffect(net.minecraft.world.effect.MobEffects.WITHER).getDuration() > 15 * 20 - 40;
            LOGGER.info("[OMORITEST] pig {} at {} effects {} removed {}; milk removed {} at {}", pig[0].getHealth(), pig[0].position(), pig[0].getActiveEffects(), pig[0].isRemoved(), milk[0].isRemoved(), milk[0].position());
            return ok;
        });
        Vec3[] pigWay = {Vec3.ZERO};
        serverCheck(1, "(OMORI beside the way to the pig, looking at it)", player -> {
            var mari = maris(player).get(0);
            Vec3 mid = mari.position().add(pig[0].position()).scale(0.5);
            Vec3 way = pig[0].position().subtract(mari.position()).multiply(1, 0, 1).normalize();
            pigWay[0] = way;
            Vec3 at = mid.add(new Vec3(-way.z, 0, way.x).scale(2.5));
            double dx = mid.x - at.x, dz = mid.z - at.z;
            player.connection.teleport(at.x, pig[0].getY(), at.z, (float) Math.toDegrees(Math.atan2(-dx, dz)), 15);
            return true;
        });
        // CANDY, POPCORN, CHERRY SODA twice each: DEFENSE, ATTACK, SPEED DOWN, one tier lower with each hit.
        for (var kind : new com.omori.omorimod.headspace.MariThrown.Kind[]{com.omori.omorimod.headspace.MariThrown.Kind.CANDY,
                com.omori.omorimod.headspace.MariThrown.Kind.POPCORN, com.omori.omorimod.headspace.MariThrown.Kind.CHERRY_SODA,
                com.omori.omorimod.headspace.MariThrown.Kind.CANDY, com.omori.omorimod.headspace.MariThrown.Kind.POPCORN,
                com.omori.omorimod.headspace.MariThrown.Kind.CHERRY_SODA, com.omori.omorimod.headspace.MariThrown.Kind.JAM,
                com.omori.omorimod.headspace.MariThrown.Kind.TOFU}) {
            serverCheck(1, "(" + kind + " at the pig)", player -> {
                var mari = maris(player).get(0);
                var t = new com.omori.omorimod.headspace.MariThrown(player.serverLevel(), mari, kind);
                // (From a little before the pig on the way it came: "Mari?" is off to her basket now and then, and the
                // way from wherever she is might pass OMORI.)
                Vec3 from = pig[0].position().add(0, 0.6, 0).subtract(pigWay[0].scale(1.5));
                t.setPos(from.x, from.y, from.z);
                LOGGER.info("[OMORITEST] {} at the pig: \"Mari?\" at {} kneeling {}, pig tiers {} {} {}", kind, mari.position(), mari.gatherAt() >= 0,
                        com.omori.omorimod.effect.StatDowns.tier(pig[0], com.omori.omorimod.effect.ModEffects.DEFENSE_DOWN),
                        com.omori.omorimod.effect.StatDowns.tier(pig[0], com.omori.omorimod.effect.ModEffects.ATTACK_DOWN),
                        com.omori.omorimod.effect.StatDowns.tier(pig[0], com.omori.omorimod.effect.ModEffects.SPEED_DOWN));
                t.shoot(pig[0].getX() - t.getX(), pig[0].getY(0.5) - t.getY(), pig[0].getZ() - t.getZ(), 0.5F, 0);
                player.serverLevel().addFreshEntity(t);
                return true;
            });
            step(2, () -> { });
            step(1, () -> screenshot("omoritest_picnic_thrown_" + kind.name().toLowerCase() + ".png"));
            step(4, () -> screenshot("omoritest_picnic_burst_" + kind.name().toLowerCase() + ".png"));
        }
        serverCheck(1, "...DEFENSE, ATTACK, SPEED DOWN at tier 2", player -> {
            int d = com.omori.omorimod.effect.StatDowns.tier(pig[0], com.omori.omorimod.effect.ModEffects.DEFENSE_DOWN);
            int a = com.omori.omorimod.effect.StatDowns.tier(pig[0], com.omori.omorimod.effect.ModEffects.ATTACK_DOWN);
            int s = com.omori.omorimod.effect.StatDowns.tier(pig[0], com.omori.omorimod.effect.ModEffects.SPEED_DOWN);
            LOGGER.info("[OMORITEST] pig tiers defense {} attack {} speed {} health {}", d, a, s, pig[0].getHealth());
            pig[0].discard();
            return d == 2 && a == 2 && s == 2;
        });
        serverCheck(1, "(JAM PACKETS on the screen)", player -> {
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new com.omori.omorimod.network.MariJamPayload());
            return true;
        });
        step(10, () -> screenshot("omoritest_picnic_jam.png"));
        step(70, () -> screenshot("omoritest_picnic_jam_fading.png"));
        serverCheck(1, "(her cookies at OMORI, hurt)", player -> {
            var mari = maris(player).get(0);
            player.setHealth(4);
            var t = new com.omori.omorimod.headspace.MariThrown(player.serverLevel(), mari, com.omori.omorimod.headspace.MariThrown.Kind.COOKIE);
            Vec3 look = player.getLookAngle();
            Vec3 from = player.getEyePosition().add(look.scale(1.5)).add(0, -0.4, 0);
            t.moveTo(from.x, from.y, from.z, 0, 0);
            t.shoot(player.getX() - from.x, player.getY(0.5) - from.y, player.getZ() - from.z, 0.8F, 0);
            player.serverLevel().addFreshEntity(t);
            return true;
        });
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(12, () -> screenshot("omoritest_picnic_cookies_0.png"));
        step(10, () -> screenshot("omoritest_picnic_cookies_1.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        step(4, () -> screenshot("omoritest_picnic_cookies_portrait.png"));
        step(25, () -> { });
        serverCheck(1, "...a quarter of OMORI's HEART back", player -> {
            LOGGER.info("[OMORITEST] after the cookies {}/{}", player.getHealth(), player.getMaxHealth());
            // (Not 75% any more; one more cookie of hers may come in the fight, still well under.)
            return player.getHealth() >= 4 + player.getMaxHealth() * 0.2F && player.getHealth() < 4 + player.getMaxHealth() * 0.6F;
        });
        serverCheck(1, "(the bully gone)", player -> {
            player.serverLevel().players().remove(bully[0]);
            return true;
        });
        step(10, () -> { });
        serverCheck(1, "the fight over: a word about it, calm, sitting again", player -> {
            var mari = maris(player).get(0);
            return !com.omori.omorimod.headspace.MariPicnic.state(mari).fighting() && mari.isPassenger()
                    && com.omori.omorimod.emotion.EmotionUtil.get(mari) == com.omori.omorimod.emotion.Emotion.NEUTRAL;
        });
        step(1, () -> faceMari(true));
        step(10, () -> screenshot("omoritest_picnic_fight_over.png"));
        // Talked to at her picnic: FOLLOW ME puts it away.
        serverCheck(1, "(talked to at her picnic)", player -> {
            maris(player).get(0).interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            return true;
        });
        step(15, () -> check("\"What is it, OMORI?\": FOLLOW ME, TALK, ADVICE, NOTHING", sceneLineIs("headspace.omori.mari.ask")
                && scene().choices().size() == 4));
        step(5, () -> screenshot("omoritest_picnic_menu.png"));
        step(1, () -> scene().choose(0));
        step(10, () -> { });
        serverCheck(1, "FOLLOW ME: all of it gone, she follows", player -> {
            var mari = maris(player).get(0);
            return picnics(player).isEmpty() && com.omori.omorimod.headspace.MariPicnic.stage(mari) == com.omori.omorimod.headspace.MariPicnic.Stage.NONE
                    && player.getUUID().equals(mari.owner()) && !mari.isPassenger();
        });
        step(1, () -> mc.setScreen(null));
        step(20, () -> { });
        serverCheck(1, "(talked to, following)", player -> {
            maris(player).get(0).interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            return true;
        });
        step(15, () -> check("...HAVE A PICNIC, WAIT HERE, TALK, ADVICE, NOTHING", sceneLineIs("headspace.omori.mari.ask")
                && scene().choices().size() == 5));
        step(5, () -> screenshot("omoritest_picnic_menu_following.png"));
        step(1, () -> scene().choose(3));
        step(10, () -> check("...ADVICE: one of hers", scene() != null && scene().line() != null
                && scene().line().getContents() instanceof TranslatableContents t && t.getKey().startsWith("headspace.omori.mari.advice.")));
        step(5, () -> screenshot("omoritest_picnic_advice.png"));
        step(1, () -> mc.setScreen(null));
        serverCheck(1, "TOAST: no monster's target", player -> {
            var mari = maris(player).get(0);
            mari.hurt(player.damageSources().generic(), 1000);
            husk[0] = net.minecraft.world.entity.EntityType.HUSK.create(player.serverLevel());
            husk[0].moveTo(mari.getX() + 3, mari.getY(), mari.getZ(), 0, 0);
            husk[0].setNoAi(true);
            player.serverLevel().addFreshEntity(husk[0]);
            husk[0].setTarget(mari);
            boolean ok = mari.isToast() && husk[0].getTarget() == null;
            husk[0].discard();
            return ok;
        });
        serverCheck(1, "(seen as SOMETHING)", player -> {
            var mari = maris(player).get(0);
            mari.revive();
            mari.setSomething(30);
            return true;
        });
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(4, () -> screenshot("omoritest_picnic_something.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        step(35, () -> { });
        serverCheck(1, "...only a moment", player -> maris(player).get(0).something() == 0);
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);
        serverCheck(1, "(gone for good, for the next tests)", player -> {
            com.omori.omorimod.headspace.MariStory.reset(player);
            return true;
        });

        section("speed_down_hop");
        // Sprint-jumping ("bunny hop") for 2 seconds on flat ground, without and with SPEED DOWN at its lowest (-30%):
        // the hop goes about as much slower as walking does.
        double[] hop = new double[2];
        for (int run = 0; run < 2; run++) {
            int r = run;
            commands(1, "class @s omori", "gamemode survival", "effect clear @s",
                    "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
            if (run == 1) {
                serverCheck(1, "(SPEED DOWN -30%)", player -> {
                    com.omori.omorimod.effect.StatDowns.lower(player, com.omori.omorimod.effect.ModEffects.SPEED_DOWN, 3, null, false);
                    return com.omori.omorimod.effect.StatDowns.tier(player, com.omori.omorimod.effect.ModEffects.SPEED_DOWN) == 3;
                });
            }
            step(20, () -> {
                mc.player.setYRot(0);
                mc.options.keyUp.setDown(true);
                mc.options.keySprint.setDown(true);
                mc.options.keyJump.setDown(true);
            });
            step(40, () -> {
                mc.options.keyUp.setDown(false);
                mc.options.keySprint.setDown(false);
                mc.options.keyJump.setDown(false);
                hop[r] = mc.player.getZ() - 1000.5;
                LOGGER.info("[OMORITEST] sprint-jumped {} blocks in 2 s ({})", hop[r], r == 0 ? "no SPEED DOWN" : "SPEED DOWN -30%");
            });
        }
        step(1, () -> check("SPEED DOWN -30%: the bunny hop goes at most ~80% as far", hop[1] > 1 && hop[1] < hop[0] * 0.8));
        commands(1, "effect clear @s");

        section("mari_fade");
        // Following OMORI into a fight: she fades away (unseen, untouchable, nobody's target) and comes back when it
        // is over, "Everything went... blurry". Her OMORI's list shows her all along; nobody's, every OMORI's.
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        serverCheck(20, "(\"Mari?\" following)", player -> com.omori.omorimod.headspace.MariStory.summonFor(player) != null);
        step(40, () -> { });
        net.minecraft.world.entity.monster.Husk[] fadeFoe = {null};
        serverCheck(1, "(OMORI hits a monster: a fight)", player -> {
            fadeFoe[0] = net.minecraft.world.entity.EntityType.HUSK.create(player.serverLevel());
            fadeFoe[0].moveTo(player.getX(), player.getY(), player.getZ() + 3, 180, 0);
            fadeFoe[0].setNoAi(true);
            fadeFoe[0].getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);
            fadeFoe[0].setHealth(200);
            player.serverLevel().addFreshEntity(fadeFoe[0]);
            fadeFoe[0].hurt(player.damageSources().playerAttack(player), 1);
            return com.omori.omorimod.battle.OmoriBattle.get(player).inCombat();
        });
        step(3, () -> { });
        serverCheck(1, "in the fight: she fades away, untouchable, nobody's target", player -> {
            var mari = maris(player).get(0);
            float health = mari.getHealth();
            mari.hurt(player.damageSources().mobAttack(fadeFoe[0]), 5);
            fadeFoe[0].setTarget(mari);
            LOGGER.info("[OMORITEST] faded {} at {} (OMORI at {}) target {}", mari.vanished(), mari.position(), player.position(), fadeFoe[0].getTarget());
            return mari.vanished() && mari.getHealth() == health && fadeFoe[0].getTarget() == null && mari.distanceTo(player) < 1;
        });
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(5, () -> screenshot("omoritest_fade_gone.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        step(1, () -> check("...still in her OMORI's list", com.omori.omorimod.client.MariTabList.listed()));
        // Walking on while it lasts: she goes along.
        commands(1, "tp @s 1006.5 -60 1000.5 90 0");
        step(30, () -> { });
        serverCheck(1, "...along with OMORI, unseen", player -> maris(player).get(0).vanished() && maris(player).get(0).distanceTo(player) < 1);
        serverCheck(1, "(the monster gone)", player -> {
            fadeFoe[0].discard();
            return true;
        });
        step(215, () -> { });
        serverCheck(1, "the fight over: back next to OMORI", player -> {
            var mari = maris(player).get(0);
            LOGGER.info("[OMORITEST] back {} at {} (OMORI at {})", !mari.vanished(), mari.position(), player.position());
            return !com.omori.omorimod.battle.OmoriBattle.get(player).inCombat() && !mari.vanished() && mari.distanceTo(player) < 4 && mari.distanceTo(player) > 0.8;
        });
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(25, () -> screenshot("omoritest_fade_back.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        serverCheck(1, "(nobody's \"Mari?\")", player -> {
            var mari = maris(player).get(0);
            mari.setOwner(null);
            mari.setWaitingFor(null);
            return mari.tiedTo() == null;
        });
        step(50, () -> check("nobody's: in every OMORI's list", com.omori.omorimod.client.MariTabList.listed()));
        step(1, () -> mc.options.keyPlayerList.setDown(true));
        step(5, () -> screenshot("omoritest_fade_tab_nobodys.png"));
        step(1, () -> mc.options.keyPlayerList.setDown(false));
        serverCheck(1, "(gone for good, for the next tests)", player -> {
            com.omori.omorimod.headspace.MariStory.reset(player);
            return true;
        });

        section("mari_toast");
        // "Mari?" TOAST: says nothing (back from a fight), never pushes OMORI about (her standing body isn't there), makes
        // no steps floating after it, and the toast's shadow turns with the camera as the toast does.
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral", "time set noon",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        serverCheck(20, "(\"Mari?\" following, TOAST)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.summonFor(player);
            if (mari == null) {
                return false;
            }
            mari.setToast(true);
            mari.setHealth(1);
            return true;
        });
        step(40, () -> { });
        net.minecraft.world.entity.monster.Husk[] toastFoe = {null};
        serverCheck(1, "(OMORI hits a monster: a fight)", player -> {
            toastFoe[0] = net.minecraft.world.entity.EntityType.HUSK.create(player.serverLevel());
            toastFoe[0].moveTo(player.getX(), player.getY(), player.getZ() + 3, 180, 0);
            toastFoe[0].setNoAi(true);
            toastFoe[0].getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);
            toastFoe[0].setHealth(200);
            player.serverLevel().addFreshEntity(toastFoe[0]);
            toastFoe[0].hurt(player.damageSources().playerAttack(player), 1);
            return com.omori.omorimod.battle.OmoriBattle.get(player).inCombat();
        });
        step(3, () -> { });
        serverCheck(1, "TOAST fades in the fight too", player -> maris(player).get(0).vanished());
        serverCheck(1, "(the monster gone)", player -> {
            toastFoe[0].discard();
            return true;
        });
        step(215, () -> { });
        serverCheck(1, "the fight over: TOAST back next to OMORI", player -> !maris(player).get(0).vanished() && maris(player).get(0).isToast());
        step(5, () -> {
            Component said = OmoriMessageBox.currentText();
            LOGGER.info("[OMORITEST] said coming back: {}", said == null ? null : said.getString());
            check("TOAST says nothing coming back from the fight", said == null
                    || !said.getString().equals(Component.translatable("headspace.omori.mari.blurry").getString()));
        });
        // OMORI standing in her: never pushed.
        serverCheck(1, "(OMORI stands in the TOAST)", player -> {
            var mari = maris(player).get(0);
            mari.moveTo(player.getX() + 0.2, player.getY(), player.getZ(), mari.getYRot(), 0);
            return true;
        });
        Vec3[] stood = {Vec3.ZERO};
        step(3, () -> stood[0] = mc.player.position());
        step(30, () -> {
            LOGGER.info("[OMORITEST] OMORI in the TOAST moved {}", mc.player.position().distanceTo(stood[0]));
            check("TOAST never pushes OMORI (standing in her it stays put)", mc.player.position().distanceTo(stood[0]) < 0.01);
        });
        // Floating after OMORI: no steps.
        java.util.List<String> toastSteps = new java.util.ArrayList<>();
        boolean[] hearing = {false};
        step(1, () -> {
            hearing[0] = true;
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.sound.PlaySoundEvent event) -> {
                var sound = event.getOriginalSound();
                if (hearing[0] && sound != null && sound.getLocation().getPath().contains("step") && mc.player != null
                        && mc.player.distanceToSqr(sound.getX(), sound.getY(), sound.getZ()) > 2 * 2) {
                    toastSteps.add(sound.getLocation() + " at " + Math.round(sound.getX()) + " " + Math.round(sound.getZ()));
                }
            });
        });
        commands(1, "tp @s 1010.5 -60 1000.5 90 0");
        step(80, () -> {
            hearing[0] = false;
            LOGGER.info("[OMORITEST] steps heard from her: {}", toastSteps);
            check("TOAST floating after OMORI makes no steps", toastSteps.isEmpty());
        });
        serverCheck(1, "...and she did come after it", player -> maris(player).get(0).distanceTo(player) < 4);
        // Its shadow turned with the camera: looked at from the front, then from the side.
        serverCheck(1, "(she stays)", player -> {
            var mari = maris(player).get(0);
            mari.setOwner(null);
            mari.setNoAi(true);
            mari.moveTo(1004.5, -60, 1000.5, 0, 0);
            return true;
        });
        step(10, () -> {
            mc.options.hideGui = true;
            com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(new Vec3(1004.5, -58.4, 997.6), new Vec3(1004.5, -59.6, 1000.5)));
        });
        step(3, () -> screenshot("omoritest_toast_front.png"));
        step(0, () -> com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(new Vec3(1007.4, -58.4, 1000.5), new Vec3(1004.5, -59.6, 1000.5))));
        step(3, () -> screenshot("omoritest_toast_side.png"));
        step(0, () -> com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(new Vec3(1006.6, -58.4, 998.4), new Vec3(1004.5, -59.6, 1000.5))));
        step(3, () -> screenshot("omoritest_toast_corner.png"));
        step(0, () -> {
            com.omori.omorimod.client.CameraFix.cameraOn(mc.player);
            mc.options.hideGui = false;
        });
        // No OMORI heart bar over the TOAST (as over a husk there is).
        serverCheck(1, "(a husk by her)", player -> {
            var barHusk = net.minecraft.world.entity.EntityType.HUSK.create(player.serverLevel());
            barHusk.moveTo(1006.5, -60, 1003.5, 180, 0);
            barHusk.setNoAi(true);
            barHusk.addTag("toastbar");
            player.serverLevel().addFreshEntity(barHusk);
            return true;
        });
        commands(1, "tp @s 1005.5 -60 994.5 0 0");
        step(20, () -> {
            var toast = mc.level.getEntitiesOfClass(com.omori.omorimod.headspace.MariEntity.class, mc.player.getBoundingBox().inflate(30)).stream().findFirst();
            var barHusk = mc.level.getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, mc.player.getBoundingBox().inflate(30)).stream().findFirst();
            check("no OMORI heart bar over \"Mari?\" TOAST (there is one over a husk)", toast.isPresent() && barHusk.isPresent()
                    && !com.omori.omorimod.client.EntityOverlays.barOver(toast.get()) && com.omori.omorimod.client.EntityOverlays.barOver(barHusk.get()));
        });
        step(1, () -> screenshot("omoritest_toast_no_bar.png"));
        commands(1, "kill @e[type=husk,tag=toastbar]");
        serverCheck(1, "(gone for good, for the next tests)", player -> {
            com.omori.omorimod.headspace.MariStory.reset(player);
            return true;
        });

        section("mari_wait_hit");
        // "Mari?" waiting for OMORI: seeing it hit, she does as if following it (her glitch, gone, along with it unseen,
        // back next to it after the fight) and follows it from then on; too far away to see it, she keeps waiting.
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral", "time set noon",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        serverCheck(20, "(\"Mari?\" waiting, far away)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.summonFor(player);
            if (mari == null) {
                return false;
            }
            mari.setOwner(null);
            mari.setWaitingFor(player.getUUID());
            mari.moveTo(1000.5, -60, 1040.5, 180, 0);
            return true;
        });
        net.minecraft.world.entity.monster.Husk[] waitFoe = {null};
        serverCheck(20, "(a monster hits OMORI)", player -> {
            waitFoe[0] = net.minecraft.world.entity.EntityType.HUSK.create(player.serverLevel());
            waitFoe[0].moveTo(player.getX(), player.getY(), player.getZ() - 2, 0, 0);
            waitFoe[0].setNoAi(true);
            player.serverLevel().addFreshEntity(waitFoe[0]);
            player.invulnerableTime = 0;
            return player.hurt(player.damageSources().mobAttack(waitFoe[0]), 3);
        });
        step(5, () -> { });
        serverCheck(1, "too far to see it: she keeps waiting", player -> {
            var mari = maris(player).get(0);
            return mari.owner() == null && player.getUUID().equals(mari.waitingFor()) && !mari.vanished();
        });
        serverCheck(1, "(she waits near, in sight)", player -> {
            maris(player).get(0).moveTo(1000.5, -60, 1008.5, 180, 0);
            return true;
        });
        step(10, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        serverCheck(1, "(the monster hits OMORI again)", player -> {
            player.invulnerableTime = 0;
            return player.hurt(player.damageSources().mobAttack(waitFoe[0]), 3);
        });
        step(2, () -> screenshot("omoritest_wait_hit_glitch.png"));
        step(3, () -> { });
        serverCheck(1, "seeing OMORI hit: she follows it, faded away, along with it", player -> {
            var mari = maris(player).get(0);
            LOGGER.info("[OMORITEST] waiting mari after the hit: owner {}, vanished {}, at {} (OMORI at {})",
                    mari.owner(), mari.vanished(), mari.position(), player.position());
            return player.getUUID().equals(mari.owner()) && mari.vanished() && mari.distanceTo(player) < 1;
        });
        step(1, () -> screenshot("omoritest_wait_hit_gone.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        serverCheck(1, "(the monster gone)", player -> {
            waitFoe[0].discard();
            return true;
        });
        step(215, () -> { });
        serverCheck(1, "the fight over: back next to OMORI, following it", player -> {
            var mari = maris(player).get(0);
            return !mari.vanished() && player.getUUID().equals(mari.owner()) && mari.distanceTo(player) < 4;
        });
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(20, () -> screenshot("omoritest_wait_hit_back.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        serverCheck(1, "(gone for good, for the next tests)", player -> {
            com.omori.omorimod.headspace.MariStory.reset(player);
            return true;
        });

        section("mari_rejoin");
        // OMORI leaves the game and joins again: 5 s later she is back, "Mari joined the game" in its chat.
        java.util.List<Component> chat = new java.util.ArrayList<>();
        step(1, () -> net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.client.event.ClientChatReceivedEvent event) -> chat.add(event.getMessage())));
        commands(1, "class @s omori", "gamemode survival", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        serverCheck(20, "(\"Mari?\" following)", player -> com.omori.omorimod.headspace.MariStory.summonFor(player) != null);
        serverCheck(20, "OMORI leaves: she goes; joins again", player -> {
            chat.clear();
            com.omori.omorimod.headspace.MariStory.onLogout(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent(player));
            com.omori.omorimod.headspace.MariStory.onLogin(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent(player));
            return maris(player).isEmpty();
        });
        step(90, () -> check("...not yet after 4.5 s", chat.stream().noneMatch(OmoriTestMod::mariJoined)));
        step(25, () -> check("back after 5 s: \"Mari joined the game\"", chat.stream().anyMatch(OmoriTestMod::mariJoined)));
        step(1, () -> screenshot("omoritest_rejoin_chat.png"));
        serverCheck(1, "...and she is there", player -> maris(player).size() == 1);
        // Joining again inside WHITE SPACE: she doesn't come back there, only 5 s after OMORI is out of it.
        step(1, chat::clear);
        serverCheck(1, "(OMORI leaves again; joins again in WHITE SPACE)", player -> {
            com.omori.omorimod.headspace.MariStory.onLogout(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent(player));
            WhiteSpace.send(player);
            com.omori.omorimod.headspace.MariStory.onLogin(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent(player));
            return true;
        });
        step(30, () -> {
            if (mc.screen instanceof WhiteSpaceIntroScreen intro) intro.skip();
        });
        step(130, () -> check("in WHITE SPACE: she doesn't come back", chat.stream().noneMatch(OmoriTestMod::mariJoined)));
        serverCheck(1, "...nor is she there", player -> WhiteSpace.isIn(player.level()) && maris(player).isEmpty());
        serverCheck(1, "(out of WHITE SPACE)", player -> {
            com.omori.omorimod.whitespace.WhiteSpace.leave(player);
            return true;
        });
        step(80, () -> check("...not yet right after it is out", chat.stream().noneMatch(OmoriTestMod::mariJoined)));
        step(45, () -> check("...back 5 s after it is out: \"Mari joined the game\"", chat.stream().anyMatch(OmoriTestMod::mariJoined)));
        serverCheck(1, "...and she is there, out of WHITE SPACE", player -> !WhiteSpace.isIn(player.level()) && maris(player).size() == 1);
        serverCheck(1, "(gone for good, for the next tests)", player -> {
            com.omori.omorimod.headspace.MariStory.reset(player);
            return true;
        });

        section("mari_faces");
        // "Mari?"'s glitched face over her lines (the one for each line), her name with it; her choices left of it.
        commands(1, "class @s omori", "gamemode survival", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        commands(20, forestTp(92, 30, 30, 1, 180, 10));
        step(40, () -> { });
        for (String key : new String[]{"mari.line.2", "mari.angry.2"}) {
            step(1, () -> com.omori.omorimod.client.OmoriMessageBox.show(Component.literal("MARI?"),
                    Component.translatable("headspace.omori." + key)));
            step(45, () -> screenshot("omoritest_face_" + key.replace('.', '_') + ".png"));
        }
        step(1, () -> check("a line of hers has her face", com.omori.omorimod.client.MariFaces.of(
                Component.translatable("headspace.omori.mari.line.2")) != null));
        step(1, () -> check("...narration has none", com.omori.omorimod.client.MariFaces.of(
                Component.translatable("headspace.omori.mari.follows")) == null));
        serverCheck(1, "(talked to)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.summonFor(player);
            mari.interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            return true;
        });
        step(40, () -> screenshot("omoritest_face_ask.png"));
        step(1, () -> mc.setScreen(null));
        serverCheck(1, "(gone for good, for the next tests)", player -> {
            com.omori.omorimod.headspace.MariStory.reset(player);
            return true;
        });

        section("plot_armor");
        // PLOT ARMOR: a lethal blow leaves OMORI at 1 ("did not succumb", its face, the badge empty), nothing takes it
        // lower for 3 s, it comes back out of combat. Without it: no death; on its knees, the WHITE DOOR, the red
        // hands, WHITE SPACE (HEART, JUICE full, NEUTRAL), part of its things and EXP dropped (never the knife, this
        // mod's things last), WHITE SPACE's way back after its arrival (skipped), not for OMORI itself (its own way out
        // of WHITE SPACE takes it back where it fell).
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0", "kill @e[type=item,distance=..30]",
                "kill @e[type=experience_orb,distance=..30]");
        serverCheck(20, "(config: back after 2 s, half the EXP and things, door open 8 s)", player -> {
            com.omori.omorimod.battle.DefeatConfig.setForTests(2, "50%", "50%", 8);
            com.omori.omorimod.battle.DefeatConfig.setRecoveryForTests(50, 50);
            com.omori.omorimod.battle.PlotArmor.restore(player);
            return true;
        });
        step(2, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        serverCheck(5, "a lethal blow: 1 HEART left, PLOT ARMOR used", player -> {
            player.setHealth(10);
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().generic(), 200);
            LOGGER.info("[OMORITEST] after the blow {} ready {} defeated {}", player.getHealth(),
                    com.omori.omorimod.battle.PlotArmor.ready(player), com.omori.omorimod.battle.OmoriDefeat.active(player));
            return player.getHealth() == 1 && !com.omori.omorimod.battle.PlotArmor.ready(player) && !com.omori.omorimod.battle.OmoriDefeat.active(player);
        });
        step(3, () -> check("its heart drops off, falling down the screen", com.omori.omorimod.client.PlotArmorClient.falling()));
        step(1, () -> screenshot("omoritest_plot_armor_fall_0.png"));
        step(5, () -> screenshot("omoritest_plot_armor_fall_1.png"));
        step(5, () -> screenshot("omoritest_plot_armor_fall_2.png"));
        step(11, () -> check("\"OMORI did not succumb.\", its face", com.omori.omorimod.client.PlotArmorClient.justSaved()
                && com.omori.omorimod.client.OmoriMessageBox.currentText() != null
                && com.omori.omorimod.client.OmoriMessageBox.currentText().getContents() instanceof TranslatableContents t
                && t.getKey().equals("battle.omori.did_not_succumb")));
        step(1, () -> screenshot("omoritest_plot_armor_saved.png"));
        serverCheck(1, "for 3 s, nothing takes it below 1", player -> {
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().generic(), 200);
            return player.getHealth() == 1 && !com.omori.omorimod.battle.OmoriDefeat.active(player);
        });
        step(1, () -> check("the badge: used", !com.omori.omorimod.client.PlotArmorClient.ready()));
        step(70, () -> check("out of combat 2 s: back", com.omori.omorimod.client.PlotArmorClient.ready()));
        step(3, () -> screenshot("omoritest_plot_armor_back.png"));
        serverCheck(1, "(its things, its EXP; PLOT ARMOR used again)", player -> {
            for (int i = 1; i < 36; i++) player.getInventory().setItem(i, net.minecraft.world.item.ItemStack.EMPTY);
            player.getInventory().setItem(1, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIRT, 64));
            player.getInventory().setItem(2, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 10));
            player.getInventory().setItem(3, new net.minecraft.world.item.ItemStack(com.omori.omorimod.pocket.PocketItem.TOFU.item(), 5));
            com.omori.omorimod.exp.OmoriExp.setTotalAndSync(player, com.omori.omorimod.exp.OmoriLevels.totalFor(3) + 40);
            // (Not back before the next blow.)
            com.omori.omorimod.battle.DefeatConfig.setForTests(600, "50%", "50%", 8);
            player.setHealth(10);
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().generic(), 200);
            return player.getHealth() == 1 && !com.omori.omorimod.battle.PlotArmor.ready(player);
        });
        int[] expBefore = {0};
        // (Looking 40 degrees off the way its body faces: its door comes the way its body faces, as its client shows it, not
        // where it looks.)
        float[] facing = {0, 0};
        step(1, () -> mc.player.setYRot(mc.player.getYRot() + 40));
        serverCheck(100, "no PLOT ARMOR: no death, taken", player -> {
            expBefore[0] = com.omori.omorimod.exp.OmoriExp.getTotal(player);
            facing[0] = Minecraft.getInstance().player.yBodyRot;
            facing[1] = player.getYRot();
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().generic(), 200);
            return player.isAlive() && player.getHealth() == 1 && com.omori.omorimod.battle.OmoriDefeat.active(player);
        });
        serverCheck(1, "...half its things dropped, Minecraft's first (40 of 79), the knife and its TOFU kept; the EXP of its level lost",
                player -> {
                    int dropped = player.serverLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(6)).stream()
                            .mapToInt(item -> item.getItem().getCount()).sum();
                    int tofu = player.getInventory().countItem(com.omori.omorimod.pocket.PocketItem.TOFU.item());
                    int exp = com.omori.omorimod.exp.OmoriExp.getTotal(player);
                    long orbs = player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class,
                            player.getBoundingBox().inflate(6)).size();
                    LOGGER.info("[OMORITEST] dropped {} tofu kept {} knife {} exp {} -> {} orbs {}", dropped, tofu, knifeOk(player),
                            expBefore[0], exp, orbs);
                    return dropped == 40 && tofu == 5 && knifeOk(player) && exp == expBefore[0] - 40 && orbs > 0;
                });
        serverCheck(1, "...the WHITE DOOR coming, at least 5 blocks away, before it the way its body faces (not where it looks)", player -> {
            var doors = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.battle.WhiteDoorEntity.class, player.getBoundingBox().inflate(12));
            LOGGER.info("[OMORITEST] doors {}", doors.stream().map(d -> d.position() + " " + d.distanceTo(player)).toList());
            if (doors.size() != 1) return false;
            Vec3 to = doors.get(0).position().subtract(player.position());
            float doorYaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
            LOGGER.info("[OMORITEST] door at {} degrees; body {}, looking {}", doorYaw, facing[0], facing[1]);
            return doors.get(0).distanceTo(player) >= 4.99 && Math.abs(net.minecraft.util.Mth.wrapDegrees(doorYaw - facing[0])) < 15
                    && Math.abs(net.minecraft.util.Mth.wrapDegrees(facing[1] - facing[0])) > 30;
        });
        serverCheck(1, "...the EXP it lost doesn't fly to it while it is taken (no orb follows it)", player -> {
            var orbs = player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, player.getBoundingBox().inflate(8));
            long following = orbs.stream().filter(orb -> orbFollows(orb) == player).count();
            LOGGER.info("[OMORITEST] orbs round it {}, following it {}", orbs.size(), following);
            return !orbs.isEmpty() && following == 0;
        });
        step(5, () -> check("its own view: the defeat's screen; its client's orbs not following it either",
                mc.screen instanceof com.omori.omorimod.client.DefeatScreen && mc.level.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class,
                        mc.player.getBoundingBox().inflate(8)).stream().noneMatch(orb -> orbFollows(orb) == mc.player)));
        step(1, () -> screenshot("omoritest_defeat_0_knees.png"));
        serverCheck(1, "nothing hurts it meanwhile (its JUICE down to 2)", player -> {
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().generic(), 200);
            com.omori.omorimod.juice.JuiceUtil.setAndSync(player, com.omori.omorimod.juice.JuiceUtil.get(player).withCurrent(2));
            return player.getHealth() == 1 && com.omori.omorimod.battle.OmoriDefeat.active(player);
        });
        step(22, () -> screenshot("omoritest_defeat_1_door.png"));
        step(10, () -> screenshot("omoritest_defeat_2_open.png"));
        step(10, () -> screenshot("omoritest_defeat_3_hands.png"));
        step(7, () -> screenshot("omoritest_defeat_4_dragged.png"));
        step(7, () -> screenshot("omoritest_defeat_5_dragged.png"));
        step(8, () -> screenshot("omoritest_defeat_6_in.png"));
        step(25, () -> { });
        serverCheck(1, "WHITE SPACE: the room's middle, HEART back to 50%, JUICE 50% more (escapeRecoveryPercent), NEUTRAL", player -> {
            var juice = com.omori.omorimod.juice.JuiceUtil.get(player);
            LOGGER.info("[OMORITEST] arrived {} at {} health {} / {} juice {} emotion {}", player.level().dimension().location(), player.position(),
                    player.getHealth(), player.getMaxHealth(), juice, EmotionUtil.get(player));
            return WhiteSpace.isIn(player.level()) && player.position().distanceTo(WhiteSpace.SPAWN) < 1
                    && player.getHealth() == Math.max(1, Math.round(player.getMaxHealth() * 0.5))
                    && juice.current() == Math.min(juice.max(), 2 + (int) Math.round(juice.max() * 0.5))
                    && EmotionUtil.get(player) == com.omori.omorimod.emotion.Emotion.NEUTRAL;
        });
        step(30, () -> check("its arrival plays (with its skip button)", mc.screen instanceof WhiteSpaceIntroScreen));
        step(1, () -> screenshot("omoritest_defeat_7_arrival_skip.png"));
        step(1, () -> {
            if (mc.screen instanceof WhiteSpaceIntroScreen intro) intro.skip();
        });
        step(50, () -> { });
        Vec3[] exitAt = {Vec3.ZERO};
        serverCheck(1, "arrival over: the way back, 4 to 10 blocks from the middle", player -> {
            var doors = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.battle.WhiteDoorEntity.class, player.getBoundingBox().inflate(14));
            LOGGER.info("[OMORITEST] ways back {}", doors.stream().map(d -> d.position() + " " + d.position().distanceTo(WhiteSpace.SPAWN)).toList());
            if (doors.size() != 1) return false;
            exitAt[0] = doors.get(0).front(0.25);
            double d = doors.get(0).position().distanceTo(WhiteSpace.SPAWN);
            Vec3 to = doors.get(0).position().subtract(player.position());
            player.connection.teleport(player.getX(), player.getY(), player.getZ(), (float) Math.toDegrees(Math.atan2(-to.x, to.z)), 5);
            return d >= 3.9 && d <= 10.1;
        });
        step(20, () -> screenshot("omoritest_defeat_8_way_back.png"));
        serverCheck(1, "(walking into it)", player -> {
            player.connection.teleport(exitAt[0].x, player.getY(), exitAt[0].z, player.getYRot(), 0);
            return true;
        });
        step(20, () -> { });
        serverCheck(1, "...not for OMORI itself (still in WHITE SPACE); for anyone else", player -> wayBackOnlyForOthers(player));
        serverCheck(1, "(its own way out of WHITE SPACE)", player -> {
            com.omori.omorimod.whitespace.WhiteSpace.leave(player);
            return true;
        });
        step(20, () -> { });
        serverCheck(1, "...back where it fell", player -> {
            LOGGER.info("[OMORITEST] back at {} in {}", player.position(), player.level().dimension().location());
            return player.level().dimension() == net.minecraft.world.level.Level.OVERWORLD
                    && player.position().distanceTo(new Vec3(1000.5, -60, 1000.5)) < 12;
        });
        step(5, () -> screenshot("omoritest_defeat_9_back.png"));
        // The first arrival's camera coming down: the bulb's string seen from afar, no bounce at the end.
        serverCheck(20, "(first arrival again)", player -> {
            var p = player.getData(com.omori.omorimod.ModAttachments.WHITE_SPACE_PROGRESS);
            player.setData(com.omori.omorimod.ModAttachments.WHITE_SPACE_PROGRESS,
                    new com.omori.omorimod.whitespace.WhiteSpaceProgress(false, p.looked(), p.knifeFallen(), p.knifeFound(), p.meows()));
            com.omori.omorimod.whitespace.WhiteSpace.leave(player);
            return true;
        });
        step(20, () -> WhiteSpaceIntroScreen.speed = 10);
        serverCheck(1, "(to WHITE SPACE)", player -> {
            com.omori.omorimod.whitespace.WhiteSpace.send(player);
            return true;
        });
        step(168, () -> screenshot("omoritest_pan_string_far.png"));
        step(4, () -> screenshot("omoritest_pan_string_far_2.png"));
        // From 2 to 8 ticks after it is back (the camera as drawn then): never off its eyes (a bounce would be up to 1.6).
        double[] eyeGap = {-1};
        int[] since = {-1};
        for (int i = 0; i < 400; i++) {
            step(1, () -> {
                if (since[0] < 0 && !(mc.screen instanceof WhiteSpaceIntroScreen) && !WhiteSpaceCameraPan.panning()) {
                    since[0] = 0;
                } else if (since[0] >= 0 && since[0] < 9 && mc.player != null) {
                    since[0]++;
                    if (since[0] >= 2) {
                        double gap = Math.abs(mc.gameRenderer.getMainCamera().getPosition().y - mc.player.getEyeY());
                        eyeGap[0] = Math.max(eyeGap[0], gap);
                        LOGGER.info("[OMORITEST] camera back +{}: {} from the eyes", since[0], gap);
                    }
                }
            });
        }
        step(1, () -> check("the camera back in its eyes, no bounce", eyeGap[0] >= 0 && eyeGap[0] < 0.05));
        step(1, () -> WhiteSpaceIntroScreen.speed = 1);
        serverCheck(1, "(defaults back)", player -> {
            com.omori.omorimod.battle.DefeatConfig.setForTests(20, "10%", "25%", 20);
            com.omori.omorimod.battle.PlotArmor.restore(player);
            com.omori.omorimod.whitespace.WhiteSpace.leave(player);
            return true;
        });

        section("defeat_void");
        // /kill doesn't kill an OMORI either (PLOT ARMOR or not): taken back to WHITE SPACE the same way. Falling into the
        // void: its WHITE DOOR shows up at once lying under it, ahead the way it was going, OMORI falls into it (arms up),
        // WHITE SPACE; its things dropped where it last stood, and leaving WHITE SPACE takes it there. Its "Mari?" never
        // goes along (faded meanwhile, then waiting at her picnic). The lying door's countdown lies flat, read from above
        // whichever way one looks down at it.
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0", "kill @e[type=item,distance=..30]",
                "kill @e[type=experience_orb,distance=..30]");
        serverCheck(20, "(config: nothing lost, door open 8 s; PLOT ARMOR ready)", player -> {
            com.omori.omorimod.battle.DefeatConfig.setForTests(600, "0", "0", 8);
            com.omori.omorimod.battle.DefeatConfig.setRecoveryForTests(50, 50);
            com.omori.omorimod.battle.PlotArmor.restore(player);
            return com.omori.omorimod.battle.PlotArmor.ready(player);
        });
        serverCheck(1, "(\"Mari?\" following; her picnic's chunk loaded, to see her there)", player -> {
            forcePicnicChunk(player, true);
            return com.omori.omorimod.headspace.MariStory.summonFor(player) != null;
        });
        step(40, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        commands(1, "kill @s");
        serverCheck(5, "/kill: no death, taken (its PLOT ARMOR untouched)", player -> {
            LOGGER.info("[OMORITEST] after /kill alive {} health {} taken {}", player.isAlive(), player.getHealth(),
                    com.omori.omorimod.battle.OmoriDefeat.active(player));
            return player.isAlive() && player.getHealth() >= 1 && com.omori.omorimod.battle.OmoriDefeat.active(player)
                    && com.omori.omorimod.battle.PlotArmor.ready(player);
        });
        step(5, () -> check("...its defeat's screen, no death screen", mc.screen instanceof com.omori.omorimod.client.DefeatScreen));
        serverCheck(1, "...\"Mari?\" fades away meanwhile", player -> maris(player).size() == 1 && maris(player).get(0).vanished());
        step(1, () -> screenshot("omoritest_kill_0.png"));
        // (No skipping it: only WHITE SPACE's welcome can be skipped.)
        serverCheck(100, "...in WHITE SPACE", player -> WhiteSpace.isIn(player.level()) && !com.omori.omorimod.battle.OmoriDefeat.active(player));
        serverCheck(5, "...without \"Mari?\": she waits at her picnic", player -> {
            var forest = player.server.getLevel(com.omori.omorimod.headspace.Headspace.LEVEL);
            boolean waits = forest != null && !forest.getEntities(com.omori.omorimod.hangman.ModEntities.MARI.get(),
                    m -> player.getUUID().equals(m.waitingFor())).isEmpty();
            LOGGER.info("[OMORITEST] maris in WHITE SPACE {}, waiting in the forest {}", maris(player).size(), waits);
            forcePicnicChunk(player, false);
            return maris(player).isEmpty() && waits;
        });
        step(30, () -> {
            if (mc.screen instanceof WhiteSpaceIntroScreen intro) intro.skip();
        });
        // Into the void: it stands on the ground a while (where its things will go), then off the world's bottom, going east.
        commands(20, "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 -90 0", "kill @e[type=item,distance=..30]");
        serverCheck(20, "(its things: 10 dirt, half of them lost)", player -> {
            com.omori.omorimod.battle.DefeatConfig.setForTests(600, "0", "50%", 8);
            for (int i = 1; i < 36; i++) player.getInventory().setItem(i, net.minecraft.world.item.ItemStack.EMPTY);
            player.getInventory().setItem(1, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIRT, 10));
            return player.onGround();
        });
        step(1, () -> mc.gui.getChat().clearMessages(false));
        // The camera each frame while it falls (smooth: no frames standing still between ticks' jumps).
        List<Vec3> fallCamera = new ArrayList<>();
        step(1, () -> net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.client.event.RenderLevelStageEvent event) -> {
                    var s = mc.player == null ? null : com.omori.omorimod.client.DefeatClient.of(mc.player);
                    if (event.getStage() == net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage.AFTER_SKY && s != null && s.fall()
                            && mc.screen instanceof com.omori.omorimod.client.DefeatScreen) {
                        fallCamera.add(event.getCamera().getPosition());
                    }
                }));
        commands(3, "execute in minecraft:overworld run tp @s 1000.5 -66 1000.5 -90 40");
        step(3, () -> mc.player.setDeltaMovement(0.3, 0, 0));
        // Its height each tick while it falls to its door (never slowed down: it drops more each tick).
        List<Double> fallHeights = new ArrayList<>();
        // How far off over its door (sideways) it is each tick while it falls to it: never (whatever way it was going).
        double[] offDoor = {0};
        long[] fell = {-1, -1};
        Vec3[] fellFrom = {Vec3.ZERO};
        int[] shot = {0};
        int[] shots = {2, 9, 16, 22, 27, 31, 36};
        for (int i = 0; i < 90; i++) {
            step(1, () -> {
                withServerPlayer(player -> {
                    long start = com.omori.omorimod.battle.OmoriDefeat.startedAt(player);
                    fell[1] = start < 0 ? -1 : player.level().getGameTime() - start;
                    if (start < 0 || fell[0] >= 0) {
                        return;
                    }
                    fell[0] = start;
                    fellFrom[0] = player.position();
                    var doors = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.battle.WhiteDoorEntity.class,
                            player.getBoundingBox().inflate(8, 64, 8), com.omori.omorimod.battle.WhiteDoorEntity::lying);
                    var dropped = player.serverLevel().getEntitiesOfClass(ItemEntity.class,
                            new net.minecraft.world.phys.AABB(1000.5, -60, 1000.5, 1000.5, -60, 1000.5).inflate(3));
                    int count = dropped.stream().mapToInt(item -> item.getItem().getCount()).sum();
                    LOGGER.info("[OMORITEST] fell from {} doors {} dropped at the ground {}", player.position(),
                            doors.stream().map(d -> d.position() + " lying " + d.lying() + " yaw " + d.getYRot()).toList(), count);
                    boolean ok = doors.size() == 1 && doors.get(0).lying() && doors.get(0).getY() < player.getY() - 5
                            && Math.abs(doors.get(0).getX() - player.getX()) < 0.5 && Math.abs(doors.get(0).getZ() - player.getZ()) < 0.5;
                    if (!ok) failures++;
                    LOGGER.info("[OMORITEST] {} into the void: taken, its door lying right under it", ok ? "PASS" : "FAIL");
                    boolean things = count == 5 && player.getInventory().countItem(net.minecraft.world.item.Items.DIRT) == 5;
                    if (!things) failures++;
                    LOGGER.info("[OMORITEST] {} ...half its things dropped where it last stood", things ? "PASS" : "FAIL");
                });
                var falling = mc.player == null ? null : com.omori.omorimod.client.DefeatClient.of(mc.player);
                if (falling != null && falling.fall() && mc.player.getY() > falling.door().y) {
                    if (fell[1] >= 3) {
                        offDoor[0] = Math.max(offDoor[0], Math.hypot(mc.player.getX() - falling.door().x, mc.player.getZ() - falling.door().z));
                    }
                    fallHeights.add(mc.player.getY());
                }
                if (fell[1] >= 1 && fell[1] < 3) {
                    var s = mc.player == null ? null : com.omori.omorimod.client.DefeatClient.of(mc.player);
                    check("...falling, as its client sees it; its defeat's screen", s != null && s.fall()
                            && mc.screen instanceof com.omori.omorimod.client.DefeatScreen);
                }
                if (shot[0] < shots.length && fell[1] >= shots[shot[0]]) {
                    screenshot("omoritest_void_" + shot[0] + "_t" + fell[1] + ".png");
                    shot[0]++;
                }
            });
        }
        step(1, () -> {
            // (Its first frames and the last ones, the camera standing over the doorway, left out.)
            List<Double> moves = new ArrayList<>();
            for (int i = 4; i + 1 < fallCamera.size() * 3 / 4; i++) moves.add(fallCamera.get(i + 1).distanceTo(fallCamera.get(i)));
            // A stutter: a frame hardly moving next to one that jumps.
            int still = 0;
            for (int i = 1; i + 1 < moves.size(); i++) {
                if (moves.get(i) < 0.3 * Math.max(moves.get(i - 1), moves.get(i + 1))) still++;
            }
            LOGGER.info("[OMORITEST] fall camera: {} frames, {} steps, {} stuck", fallCamera.size(), moves.size(), still);
            check("the camera follows the fall smoothly", moves.size() >= 10 && still <= moves.size() / 10);
            boolean faster = fallHeights.size() >= 6;
            for (int i = 0; i + 2 < fallHeights.size(); i++) {
                double drop = fallHeights.get(i) - fallHeights.get(i + 1), next = fallHeights.get(i + 1) - fallHeights.get(i + 2);
                faster &= next >= drop - 0.02;
            }
            LOGGER.info("[OMORITEST] fall heights {}", fallHeights);
            check("...never slowed down on its way to its door: faster and faster", faster);
            LOGGER.info("[OMORITEST] fall: at most {} off over its door", offDoor[0]);
            check("...straight down into its door, not going on the way it was going", offDoor[0] < 0.3);
        });
        serverCheck(1, "...fallen into its door: WHITE SPACE, HEART back to 50% (escapeRecoveryPercent)", player -> {
            LOGGER.info("[OMORITEST] after the fall {} at {} health {} / {}", player.level().dimension().location(), player.position(),
                    player.getHealth(), player.getMaxHealth());
            return fell[0] >= 0 && WhiteSpace.isIn(player.level()) && player.getHealth() == Math.max(1, Math.round(player.getMaxHealth() * 0.5))
                    && !com.omori.omorimod.battle.OmoriDefeat.active(player);
        });
        step(30, () -> {
            if (mc.screen instanceof WhiteSpaceIntroScreen intro) intro.skip();
        });
        step(50, () -> { });
        Vec3[] voidExit = {Vec3.ZERO, Vec3.ZERO};
        int[] wayBackId = {-1};
        serverCheck(1, "(the way back)", player -> {
            var doors = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.battle.WhiteDoorEntity.class, player.getBoundingBox().inflate(14));
            if (doors.size() != 1) return false;
            voidExit[0] = doors.get(0).front(0.25);
            voidExit[1] = doors.get(0).front(2.4);
            wayBackId[0] = doors.get(0).getId();
            return true;
        });
        // Coming near it: SOMETHING in its doorway (for this OMORI only), the camera shaking; shoved away.
        serverCheck(1, "(near it, facing it)", player -> {
            Vec3 to = voidExit[0].subtract(voidExit[1]);
            player.connection.teleport(voidExit[1].x, player.getY(), voidExit[1].z, (float) Math.toDegrees(Math.atan2(-to.x, to.z)), 0);
            return true;
        });
        step(4, () -> {
            check("...SOMETHING in its doorway", com.omori.omorimod.client.SomethingAtDoor.showing(wayBackId[0]));
            screenshot("omoritest_void_something.png");
        });
        serverCheck(10, "...shoved away from it", player -> {
            LOGGER.info("[OMORITEST] {} from the way back after the shove", player.position().distanceTo(voidExit[0]));
            return player.position().distanceTo(voidExit[0]) > 2.9;
        });
        serverCheck(1, "(walking into it)", player -> {
            player.connection.teleport(voidExit[0].x, player.getY(), voidExit[0].z, player.getYRot(), 0);
            return true;
        });
        step(20, () -> { });
        serverCheck(1, "...not for OMORI itself (still in WHITE SPACE); for anyone else", player -> wayBackOnlyForOthers(player));
        serverCheck(1, "(its own way out of WHITE SPACE)", player -> {
            com.omori.omorimod.whitespace.WhiteSpace.leave(player);
            return true;
        });
        step(20, () -> { });
        serverCheck(1, "...back where it last stood, not in the void", player -> {
            LOGGER.info("[OMORITEST] back at {} in {}", player.position(), player.level().dimension().location());
            return player.level().dimension() == net.minecraft.world.level.Level.OVERWORLD
                    && player.position().distanceTo(new Vec3(1000.5, -60, 1000.5)) < 2;
        });
        // A lying door, looked down at from two sides: its countdown flat past its top end, the right way up for each.
        commands(1, "gamemode spectator");
        serverCheck(1, "(a lying door on the ground)", player -> {
            var door = com.omori.omorimod.hangman.ModEntities.WHITE_DOOR.get().create(player.serverLevel());
            if (door == null) return false;
            long now = player.serverLevel().getGameTime();
            door.setLying(true);
            door.moveTo(1000.5, -59.95, 1004.5, 0, 0);
            door.schedule(now, now + 2, now + 400);
            player.serverLevel().addFreshEntity(door);
            return true;
        });
        commands(1, "tp @s 1000.5 -56 1001.5 0 52");
        step(5, () -> mc.gui.getChat().clearMessages(false));
        step(35, () -> screenshot("omoritest_void_door_top_a.png"));
        commands(1, "tp @s 997.5 -56 1005.5 -90 52");
        step(5, () -> mc.gui.getChat().clearMessages(false));
        step(5, () -> screenshot("omoritest_void_door_top_b.png"));
        commands(1, "kill @e[type=omori:white_door]", "gamemode survival", "tp @s 1000.5 -60 1000.5 0 0",
                "kill @e[type=item,distance=..30]");
        serverCheck(1, "(defaults back)", player -> {
            com.omori.omorimod.battle.DefeatConfig.setForTests(20, "10%", "25%", 20);
            com.omori.omorimod.battle.PlotArmor.restore(player);
            com.omori.omorimod.headspace.MariStory.reset(player);
            return true;
        });

        section("defeat_anywhere");
        // Taken wherever it is: walled in with no room for its door anywhere about it, its door still comes (and its
        // red hand); off its feet (mid-jump, up in the air), it comes down to the ground under it first, not frozen there.
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral",
                "execute in minecraft:overworld run fill 1020 -61 1020 1040 -54 1040 glass",
                "execute in minecraft:overworld run fill 1030 -60 1030 1030 -58 1030 air",
                "execute in minecraft:overworld run tp @s 1030.5 -60 1030.5 0 0", "kill @e[type=item,distance=..30]");
        serverCheck(20, "(config: nothing lost, door open 8 s; walled in glass, no room for a door anywhere about it)", player -> {
            com.omori.omorimod.battle.DefeatConfig.setForTests(600, "0", "0", 8);
            return player.blockPosition().equals(new net.minecraft.core.BlockPos(1030, -60, 1030));
        });
        commands(1, "kill @s");
        serverCheck(3, "walled in: its WHITE DOOR comes all the same", player -> {
            var doors = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.battle.WhiteDoorEntity.class, player.getBoundingBox().inflate(12));
            LOGGER.info("[OMORITEST] walled in: doors {}", doors.stream().map(d -> d.position() + " " + d.distanceTo(player)).toList());
            return com.omori.omorimod.battle.OmoriDefeat.active(player) && doors.size() == 1 && doors.get(0).distanceTo(player) >= 4.99;
        });
        step(2, () -> {
            var s = mc.player == null ? null : com.omori.omorimod.client.DefeatClient.of(mc.player);
            check("...seen with its door (its red hand will reach out)", s != null && s.hasDoor());
        });
        step(50, () -> screenshot("omoritest_defeat_walled_hand.png"));
        serverCheck(60, "...in WHITE SPACE", player -> WhiteSpace.isIn(player.level()) && !com.omori.omorimod.battle.OmoriDefeat.active(player));
        step(30, () -> {
            if (mc.screen instanceof WhiteSpaceIntroScreen intro) intro.skip();
        });
        commands(20, "kill @e[type=omori:white_door]", "execute in minecraft:overworld run tp @s 1050.5 -60 1050.5 0 0");
        // (Back where its chunks are loaded: the glass gone.)
        commands(20, "fill 1020 -60 1020 1040 -54 1040 air", "fill 1020 -61 1020 1040 -61 1040 grass_block");
        // Up in the air, then taken.
        commands(20, "tp @s 1050.5 -53 1050.5 0 0");
        commands(1, "kill @s");
        double[] takenAt = {0};
        serverCheck(1, "(taken up in the air)", player -> {
            takenAt[0] = player.getY();
            LOGGER.info("[OMORITEST] taken at {}", player.position());
            return com.omori.omorimod.battle.OmoriDefeat.active(player) && player.getY() > -56;
        });
        step(3, () -> {
            var s = mc.player == null ? null : com.omori.omorimod.client.DefeatClient.of(mc.player);
            check("...where it all happens: the ground under it", s != null && Math.abs(s.origin().y - (-60)) < 0.01 && s.hasDoor());
        });
        serverCheck(30, "...it comes down to the ground, not frozen up there", player -> {
            LOGGER.info("[OMORITEST] taken in the air: now at {} (was {})", player.position(), takenAt[0]);
            return com.omori.omorimod.battle.OmoriDefeat.active(player) && player.getY() < -59.9;
        });
        step(5, () -> screenshot("omoritest_defeat_air_landed.png"));
        serverCheck(80, "...in WHITE SPACE", player -> WhiteSpace.isIn(player.level()) && !com.omori.omorimod.battle.OmoriDefeat.active(player));
        step(30, () -> {
            if (mc.screen instanceof WhiteSpaceIntroScreen intro) intro.skip();
        });
        commands(20, "kill @e[type=omori:white_door]", "gamemode survival", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        serverCheck(1, "(defaults back)", player -> {
            com.omori.omorimod.battle.DefeatConfig.setForTests(20, "10%", "25%", 20);
            com.omori.omorimod.battle.PlotArmor.restore(player);
            return true;
        });

        section("escape_poses");
        // OMORI's defeats, its limbs bending at the knee and elbow (BentLimbs), each held at its moments (as the server
        // would tell it, on the player itself), seen from its side and from before it a little to the side; its knife in
        // its hand on its forearm.
        commands(1, "class @s omori", "gamemode creative", "effect clear @s", "emotion @s neutral", "time set noon",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0", "item replace entity @s weapon.mainhand with omori:shiny_knife");
        step(20, () -> mc.options.hideGui = true);
        // Its left hand and the red hand get there together, at GRAB: neither waits for the other.
        step(0, () -> {
            float grab = com.omori.omorimod.battle.OmoriDefeat.GRAB;
            boolean together = com.omori.omorimod.client.DefeatClient.reach(grab) >= 1 && com.omori.omorimod.client.DefeatClient.handsOut(grab) >= 1;
            for (float at = grab - 6; at < grab - 0.01F; at += 0.25F) {
                together &= com.omori.omorimod.client.DefeatClient.reach(at) < 0.999F && com.omori.omorimod.client.DefeatClient.handsOut(at) < 0.999F;
            }
            check("escape: OMORI's hand and the red hand get there together (no waiting)", together);
        });
        // Kind, with a door, time, name; how much its knees and elbows bend then at least (negative: elbows forward, at most).
        Object[][] escapes = {
                {com.omori.omorimod.battle.DefeatKind.GROUND, true, 16F, "ground_fours", 1.5F, 0F},
                {com.omori.omorimod.battle.DefeatKind.GROUND, true, 30F, "ground_head_up", 1.5F, 0F},
                {com.omori.omorimod.battle.DefeatKind.GROUND, true, 51F, "ground_reaching", 1.5F, -0.3F},
                {com.omori.omorimod.battle.DefeatKind.GROUND, true, 54F, "ground_holding", 1.5F, 0F},
                {com.omori.omorimod.battle.DefeatKind.GROUND, true, 55.5F, "ground_yanked", 0.5F, 0F},
                {com.omori.omorimod.battle.DefeatKind.GROUND, true, 56.75F, "ground_tipping", 0.5F, 0F},
                {com.omori.omorimod.battle.DefeatKind.GROUND, true, 59F, "ground_dragged", 0.2F, 0F},
                {com.omori.omorimod.battle.DefeatKind.FALL, false, 12F, "fall", 0.3F, -0.1F},
                {com.omori.omorimod.battle.DefeatKind.FALL, false, 21F, "fall_later", 0.3F, -0.1F},
                {com.omori.omorimod.battle.DefeatKind.STAB, false, 120F, "stab_knees", 1.5F, 0F},
                {com.omori.omorimod.battle.DefeatKind.RISE, false, (float) com.omori.omorimod.battle.OmoriDefeat.RISE_FOURS + 2, "rise_fours", 1.5F, 0F},
                {com.omori.omorimod.battle.DefeatKind.RISE, false, (float) com.omori.omorimod.battle.OmoriDefeat.RISE_KNEE_DONE, "rise_one_knee", 1.2F, -0.3F},
        };
        for (Object[] escape : escapes) {
            var kind = (com.omori.omorimod.battle.DefeatKind) escape[0];
            String name = (String) escape[3];
            float knees = (Float) escape[4], elbows = (Float) escape[5];
            step(1, () -> {
                com.omori.omorimod.client.DefeatClient.timeForTests = (Float) escape[2];
                com.omori.omorimod.client.DefeatClient.showForTests(mc.player, kind, (Boolean) escape[1]);
            });
            step(3, () -> {
                Vec3 hips = mc.player.position().add(0, 0.6, 0);
                com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(hips.add(Vec3.directionFromRotation(0, mc.player.getYRot() + 90).scale(2.6)), hips));
            });
            step(3, () -> screenshot("omoritest_escape_" + name + "_side.png"));
            step(1, () -> {
                Vec3 hips = mc.player.position().add(0, 0.6, 0);
                com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(hips.add(Vec3.directionFromRotation(0, mc.player.getYRot() + 35).scale(2.8)).add(0, 0.7, 0), hips));
            });
            step(3, () -> {
                screenshot("omoritest_escape_" + name + "_front.png");
                float[] bent = com.omori.omorimod.client.BentLimbs.lastBends;
                LOGGER.info("[OMORITEST] escape {}: knees {} {}, elbows {} {}", name, bent[0], bent[1], bent[2], bent[3]);
                check("escape, " + name + ": its legs bending at the knee" + (elbows < 0 ? ", its arms at the elbow" : ""),
                        net.minecraft.Util.getMillis() - com.omori.omorimod.client.BentLimbs.lastDrawn < 500
                                && Math.max(bent[0], bent[1]) >= knees && (elbows >= 0 || Math.min(bent[2], bent[3]) <= elbows));
                if (kind == com.omori.omorimod.battle.DefeatKind.FALL) {
                    // (Right after being bent over the red hand: nothing of that left on it.)
                    var model = ((net.minecraft.client.renderer.entity.player.PlayerRenderer) mc.getEntityRenderDispatcher().getRenderer(mc.player)).getModel();
                    LOGGER.info("[OMORITEST] fall: body z {} head z {} arms z {} {}, arms out {} {}", model.body.z, model.head.z, model.rightArm.z,
                            model.leftArm.z, model.rightArm.zRot, model.leftArm.zRot);
                    check("escape, " + name + ": all of it in one piece, its arms up close by its head but out of it",
                            model.body.z == 0 && model.head.z == 0 && model.rightArm.z == 0 && model.leftArm.z == 0
                                    && model.rightArm.zRot < -0.22F && model.rightArm.zRot > -0.36F && model.leftArm.zRot > 0.22F && model.leftArm.zRot < 0.36F);
                }
            });
        }
        step(1, () -> {
            com.omori.omorimod.client.DefeatClient.showForTests(mc.player, null, false);
            com.omori.omorimod.client.DefeatClient.timeForTests = null;
            com.omori.omorimod.client.CameraFix.cameraOn(mc.player);
            mc.options.hideGui = false;
        });

        section("stab_frames");
        // STAB's going over onto its face and RISE's getting up, frame by frame from its side (the moments held as the
        // server would tell them): slowly, no sudden drop nor jump; each a little further on than the last.
        commands(1, "class @s omori", "gamemode creative", "effect clear @s", "emotion @s neutral", "time set noon",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0", "item replace entity @s weapon.mainhand with omori:shiny_knife");
        step(20, () -> mc.options.hideGui = true);
        float[] stabFrames = {112, 117, 121, 125, 128, 131, 134, 137, 140, 143, 146, 150};
        float[] riseFrames = {52, 58, 62, 66, 70, 74, 78, 82, 86, 90, 94, 98, 102, 106, 110, 114};
        for (int pass = 0; pass < 2; pass++) {
            var kind = pass == 0 ? com.omori.omorimod.battle.DefeatKind.STAB : com.omori.omorimod.battle.DefeatKind.RISE;
            float[] frames = pass == 0 ? stabFrames : riseFrames;
            for (float at : frames) {
                String name = (pass == 0 ? "stab_" : "rise_") + (int) at;
                step(1, () -> {
                    com.omori.omorimod.client.DefeatClient.timeForTests = at;
                    com.omori.omorimod.client.DefeatClient.showForTests(mc.player, kind, false);
                });
                step(3, () -> {
                    Vec3 hips = mc.player.position().add(0, 0.6, 0);
                    com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(hips.add(Vec3.directionFromRotation(0, mc.player.getYRot() + 90).scale(3.2)), hips));
                });
                step(3, () -> screenshot("omoritest_frames_" + name + ".png"));
            }
            // How far over it is, tick by tick: never more than 3/10 of the way in 3 ticks (it went 3/4 of it).
            int k = pass;
            step(1, () -> {
                var s = com.omori.omorimod.client.DefeatClient.of(mc.player);
                float most = 0;
                for (float at = 0; at < 160; at += 0.25F) {
                    most = Math.max(most, Math.abs(com.omori.omorimod.client.DefeatClient.lying(s, at + 3) - com.omori.omorimod.client.DefeatClient.lying(s, at)));
                }
                LOGGER.info("[OMORITEST] {}: going over at most {} of the way in 3 ticks", k == 0 ? "STAB" : "RISE", most);
                check((k == 0 ? "STAB: going over onto its face" : "RISE: pushing itself up off the floor") + " slowly (at most 3/10 of the way in 3 ticks)",
                        most > 0 && most <= 0.3F);
            });
        }
        step(1, () -> {
            com.omori.omorimod.client.DefeatClient.showForTests(mc.player, null, false);
            com.omori.omorimod.client.DefeatClient.timeForTests = null;
            com.omori.omorimod.client.CameraFix.cameraOn(mc.player);
            mc.options.hideGui = false;
        });

        section("white_space_stand");
        // Defeated in WHITE SPACE itself (here /kill, past PLOT ARMOR): not taken anywhere; on one knee, hurt, nothing
        // takes its last HEART, the players around it pushed away, "OMORI did not succumb." typed over it; it gets up,
        // its HEART back to whiteSpace.notSuccumbRecoveryPercent (here 25%, not the escape's 50%), its JUICE that much more.
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral");
        serverCheck(20, "(to WHITE SPACE; getting up gives back 25%, escaping 50%)", player -> {
            com.omori.omorimod.battle.DefeatConfig.setRecoveryForTests(50, 25);
            WhiteSpace.send(player);
            return true;
        });
        step(40, () -> {
            if (mc.screen instanceof WhiteSpaceIntroScreen intro) intro.skip();
        });
        step(40, () -> mc.gui.getChat().clearMessages(false));
        net.neoforged.neoforge.common.util.FakePlayer[] near = {null};
        serverCheck(1, "(someone next to OMORI; OMORI hurt, its JUICE low)", player -> {
            near[0] = net.neoforged.neoforge.common.util.FakePlayerFactory.get(player.serverLevel(),
                    new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("near".getBytes()), "near"));
            near[0].moveTo(player.getX() + 1.2, player.getY(), player.getZ(), 0, 0);
            near[0].setDeltaMovement(Vec3.ZERO);
            if (!player.serverLevel().players().contains(near[0])) player.serverLevel().players().add(near[0]);
            player.setHealth(10);
            com.omori.omorimod.juice.JuiceUtil.setAndSync(player, com.omori.omorimod.juice.JuiceUtil.get(player).withCurrent(1));
            return WhiteSpace.isIn(player.level());
        });
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        commands(1, "kill @s");
        serverCheck(3, "/kill in WHITE SPACE: not taken anywhere, on one knee, 1 HEART left", player -> {
            LOGGER.info("[OMORITEST] stand: in {} taken {} health {}", player.level().dimension().location(),
                    com.omori.omorimod.battle.OmoriDefeat.active(player), player.getHealth());
            return WhiteSpace.isIn(player.level()) && com.omori.omorimod.battle.OmoriDefeat.active(player) && player.isAlive()
                    && player.getHealth() == 1;
        });
        step(1, () -> check("...no defeat screen (it goes nowhere)", !(mc.screen instanceof com.omori.omorimod.client.DefeatScreen)
                && com.omori.omorimod.client.DefeatClient.taken()));
        serverCheck(1, "...nothing takes its last HEART", player -> {
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().generic(), 200);
            return player.getHealth() == 1;
        });
        serverCheck(4, "...the one next to it pushed away", player -> {
            LOGGER.info("[OMORITEST] pushed {}", near[0].getDeltaMovement());
            return near[0].getDeltaMovement().x > 0.2;
        });
        step(10, () -> check("\"OMORI did not succumb.\" typed over it", com.omori.omorimod.client.OverheadLines.typed(mc.player.getId()) > 0));
        java.util.Set<String> standSkins = new java.util.HashSet<>();
        for (int i = 0; i < 6; i++) {
            step(1, () -> standSkins.add(mc.player.getSkin().texture().toString()));
        }
        step(1, () -> {
            LOGGER.info("[OMORITEST] skins while not succumbing {}", standSkins);
            check("...its skin blinking, its colours inverted every other moment", standSkins.size() >= 2
                    && standSkins.stream().anyMatch(skin -> skin.contains("inverted_skin")));
            check("...the music and the world's sounds muffled meanwhile", com.omori.omorimod.client.SoundMuffle.muffled());
        });
        step(10, () -> mc.options.hideGui = true);
        step(5, () -> screenshot("omoritest_ws_stand_knee.png"));
        step(1, () -> check("on one knee, its legs bending at the knee: its right knee down, its left foot ahead",
                net.minecraft.Util.getMillis() - com.omori.omorimod.client.BentLimbs.lastDrawn < 500
                        && com.omori.omorimod.client.BentLimbs.lastBends[0] > 1.2F && com.omori.omorimod.client.BentLimbs.lastBends[1] > 1.1F));
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        step(5, () -> screenshot("omoritest_ws_stand_knee_back.png"));
        net.minecraft.world.entity.Marker[] sideCamera = {null};
        step(1, () -> {
            // From its side (a camera of its own, 1 block to its right, looking at it; the third person view 4 behind).
            sideCamera[0] = new net.minecraft.world.entity.Marker(net.minecraft.world.entity.EntityType.MARKER, mc.level);
            Vec3 right = Vec3.directionFromRotation(0, mc.player.getYRot() + 90);
            Vec3 at = mc.player.position().add(right.scale(1.0)).add(0, 1.0, 0);
            sideCamera[0].moveTo(at.x, at.y, at.z, mc.player.getYRot() - 90, 10);
            sideCamera[0].setOldPosAndRot();
            com.omori.omorimod.client.CameraFix.cameraOn(sideCamera[0]);
        });
        step(4, () -> screenshot("omoritest_ws_stand_knee_side.png"));
        // Its knees close up, from its side and from before it a little to the side (the camera itself: first person).
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        step(1, () -> {
            Vec3 hips = mc.player.position().add(0, 0.5, 0);
            com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(hips.add(Vec3.directionFromRotation(0, mc.player.getYRot() + 90).scale(2.2)), hips));
        });
        step(4, () -> screenshot("omoritest_ws_stand_knee_close.png"));
        step(1, () -> {
            Vec3 hips = mc.player.position().add(0, 0.5, 0);
            com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(hips.add(Vec3.directionFromRotation(0, mc.player.getYRot() + 35).scale(2.4)).add(0, 0.6, 0), hips));
        });
        step(4, () -> screenshot("omoritest_ws_stand_knee_close2.png"));
        step(1, () -> com.omori.omorimod.client.CameraFix.cameraOn(mc.player));
        step(1, () -> mc.options.hideGui = false);
        serverCheck(60, "up again: HEART back to 25%, JUICE (1) 25% more (notSuccumbRecoveryPercent), not taken", player -> {
            var juice = com.omori.omorimod.juice.JuiceUtil.get(player);
            LOGGER.info("[OMORITEST] up: taken {} health {} / {} juice {}", com.omori.omorimod.battle.OmoriDefeat.active(player), player.getHealth(),
                    player.getMaxHealth(), juice);
            boolean ok = !com.omori.omorimod.battle.OmoriDefeat.active(player) && player.getHealth() == Math.max(1, Math.round(player.getMaxHealth() * 0.25))
                    && juice.current() == Math.min(juice.max(), 1 + (int) Math.round(juice.max() * 0.25)) && WhiteSpace.isIn(player.level());
            com.omori.omorimod.battle.DefeatConfig.setRecoveryForTests(50, 50);
            return ok;
        });
        step(1, () -> screenshot("omoritest_ws_stand_up.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        serverCheck(1, "(out of WHITE SPACE; nobody next to it)", player -> {
            player.serverLevel().players().remove(near[0]);
            com.omori.omorimod.battle.PlotArmor.restore(player);
            com.omori.omorimod.whitespace.WhiteSpace.leave(player);
            return true;
        });

        section("omori_names");
        // OMORI players' names: "Omori" over their heads; in the player list their own name struck through in gray,
        // "Omori" after it. Neither if the config says so.
        commands(20, "class @s omori");
        step(1, () -> {
            var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
            Component tab = info == null ? null : info.getTabListDisplayName();
            LOGGER.info("[OMORITEST] tab name {}", tab);
            check("the player list: its name struck through in gray, \"Omori\" after it", tab != null
                    && tab.getString().equals(mc.player.getGameProfile().getName() + " Omori")
                    && tab.getSiblings().get(0).getStyle().isStrikethrough()
                    && net.minecraft.network.chat.TextColor.fromLegacyFormat(net.minecraft.ChatFormatting.GRAY).equals(tab.getSiblings().get(0).getStyle().getColor()));
            check("its name tag: \"Omori\"", nameTag().equals("Omori"));
            var face = info == null ? null : com.omori.omorimod.client.OmoriNameTags.tabSkin(info, info.getSkin()).texture();
            LOGGER.info("[OMORITEST] face in the list {}", face);
            check("its face in the list: as it looks (OMORI's skin)", face != null && face.getPath().contains("omori_skin"));
        });
        step(1, () -> mc.options.keyPlayerList.setDown(true));
        step(5, () -> screenshot("omoritest_names_tab.png"));
        step(1, () -> mc.options.keyPlayerList.setDown(false));
        // In the chat and every message naming it (its display name): the same.
        serverCheck(1, "in the chat and messages (its display name): its name struck through in gray, \"Omori\" after it", player -> {
            Component name = player.getDisplayName();
            String own = player.getGameProfile().getName();
            boolean struck = name.visit((style, text) -> style.isStrikethrough() && text.equals(own) ? java.util.Optional.of(true) : java.util.Optional.empty(),
                    net.minecraft.network.chat.Style.EMPTY).isPresent();
            LOGGER.info("[OMORITEST] display name {} (struck {})", name.getString(), struck);
            return name.getString().contains(own + " Omori") && struck;
        });
        step(1, () -> mc.player.connection.sendChat("hello!"));
        step(10, () -> screenshot("omoritest_names_chat.png"));
        serverCheck(1, "(config: neither)", player -> {
            com.omori.omorimod.classes.OmoriNamesConfig.setForTests(false, false);
            com.omori.omorimod.classes.OmoriNames.refreshAll(player.server);
            return true;
        });
        serverCheck(1, "...its own name in the chat and messages", player -> player.getDisplayName().getString().equals(player.getGameProfile().getName()));
        step(20, () -> {
            var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
            check("...its own name in the list, over its head", (info == null || info.getTabListDisplayName() == null
                    || info.getTabListDisplayName().getString().equals(mc.player.getGameProfile().getName()))
                    && nameTag().equals(mc.player.getGameProfile().getName())
                    && (info == null || com.omori.omorimod.client.OmoriNameTags.tabSkin(info, info.getSkin()).texture().equals(info.getSkin().texture())));
        });
        serverCheck(1, "(defaults back)", player -> {
            com.omori.omorimod.classes.OmoriNamesConfig.setForTests(true, true);
            com.omori.omorimod.classes.OmoriNames.refreshAll(player.server);
            return true;
        });

        section("omori_guis");
        // An OMORI's screens in OMORI's menu's style (OmoriGuiStyle): every window black with a white edge, its slots
        // dark with a white edge, its words white; buttons black, OMORI's hand by the one pointed at; tooltips black
        // with a white edge; the hotbar black. Not anyone else's, nor with the config off.
        commands(20, "class @s omori", "gamemode survival", "tp @s 1000 -60 1000 0 0", "clear @s", "effect clear @s",
                "give @s minecraft:iron_sword", "give @s minecraft:oak_log 16", "give @s minecraft:bread 5", "give @s minecraft:torch 32",
                "setblock 1001 -60 1002 minecraft:chest", "setblock 999 -60 1002 minecraft:furnace", "setblock 1000 -60 1003 minecraft:crafting_table",
                "item replace block 1001 -60 1002 container.0 with minecraft:diamond 5", "item replace block 1001 -60 1002 container.13 with minecraft:apple 3",
                "item replace block 999 -60 1002 container.0 with minecraft:raw_iron 8", "item replace block 999 -60 1002 container.1 with minecraft:coal 8");
        step(1, () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        step(5, () -> {
            ResourceLocation inventory = ResourceLocation.withDefaultNamespace("textures/gui/container/inventory.png");
            ResourceLocation made = com.omori.omorimod.client.OmoriGuiStyle.texture(inventory);
            LOGGER.info("[OMORITEST] the inventory drawn from {}", made);
            check("the inventory drawn from OMORI's version of its picture", made.getNamespace().equals("omori"));
            var pixels = mc.getTextureManager().getTexture(made) instanceof net.minecraft.client.renderer.texture.DynamicTexture d ? d.getPixels() : null;
            // (inventory.png: its outline at 0, 5; its light grey at 5, 5; a slot's grey at 85, 70, its shadow at 85, 61. ABGR.)
            check("...its window black, its edge white, its slots dark with a white edge", pixels != null
                    && pixels.getPixelRGBA(0, 5) == 0xFFFFFFFF && pixels.getPixelRGBA(5, 5) == 0xFF000000
                    && pixels.getPixelRGBA(85, 70) == 0xFF262626 && pixels.getPixelRGBA(85, 61) == 0xFFFFFFFF);
            ResourceLocation atlas = com.omori.omorimod.client.OmoriGuiStyle.texture(com.omori.omorimod.client.OmoriGuiStyle.GUI_ATLAS);
            var button = mc.getGuiSprites().getSprite(ResourceLocation.withDefaultNamespace("widget/button"));
            var atlasPixels = mc.getTextureManager().getTexture(atlas) instanceof net.minecraft.client.renderer.texture.DynamicTexture d ? d.getPixels() : null;
            LOGGER.info("[OMORITEST] the GUI sprites drawn from {}; a button's middle {}, its edge {}", atlas,
                    atlasPixels == null ? "-" : Integer.toHexString(atlasPixels.getPixelRGBA(button.getX() + 5, button.getY() + 5)),
                    atlasPixels == null ? "-" : Integer.toHexString(atlasPixels.getPixelRGBA(button.getX(), button.getY() + 5)));
            check("the GUI sprites too: a button black with a grey edge", atlas.getNamespace().equals("omori") && atlasPixels != null
                    && atlasPixels.getPixelRGBA(button.getX() + 5, button.getY() + 5) == 0xFF000000
                    && atlasPixels.getPixelRGBA(button.getX(), button.getY() + 5) == 0xFFA0A0A0);
            check("its dark grey words white", com.omori.omorimod.client.OmoriGuiStyle.color(0xFF404040) == 0xFFFFFFFF
                    && com.omori.omorimod.client.OmoriGuiStyle.color(0xFF123456) == 0xFF123456);
            // (The mouse over the sword, first in the hotbar: its tooltip.)
            var screen = (net.minecraft.client.gui.screens.inventory.InventoryScreen) mc.screen;
            int left = (screen.width - 176) / 2, top = (screen.height - 166) / 2;
            mouseAt(left + 8 + 8, top + 142 + 8);
        });
        step(5, () -> screenshot("omoritest_guis_inventory.png"));
        step(1, () -> mc.setScreen(null));
        serverCheck(1, "the chest opened", player -> {
            BlockPos pos = new BlockPos(1001, -60, 1002);
            player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return true;
        });
        step(10, () -> check("...its screen", mc.screen instanceof net.minecraft.client.gui.screens.inventory.ContainerScreen));
        step(1, () -> screenshot("omoritest_guis_chest.png"));
        step(1, () -> mc.player.closeContainer());
        serverCheck(1, "the furnace opened (burning)", player -> {
            BlockPos pos = new BlockPos(999, -60, 1002);
            player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return true;
        });
        step(60, () -> check("...its screen", mc.screen instanceof net.minecraft.client.gui.screens.inventory.FurnaceScreen));
        step(1, () -> screenshot("omoritest_guis_furnace.png"));
        step(1, () -> mc.player.closeContainer());
        serverCheck(1, "the crafting table opened", player -> {
            BlockPos pos = new BlockPos(1000, -60, 1003);
            player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return true;
        });
        step(10, () -> {
            check("...its screen", mc.screen instanceof net.minecraft.client.gui.screens.inventory.CraftingScreen);
            // Its recipe book open.
            if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.CraftingScreen crafting) {
                crafting.children().stream().filter(c -> c instanceof net.minecraft.client.gui.components.ImageButton).findFirst()
                        .ifPresent(b -> ((net.minecraft.client.gui.components.ImageButton) b).onPress());
            }
        });
        step(5, () -> screenshot("omoritest_guis_crafting.png"));
        step(1, () -> {
            if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.CraftingScreen crafting) {
                crafting.children().stream().filter(c -> c instanceof net.minecraft.client.gui.components.ImageButton).findFirst()
                        .ifPresent(b -> ((net.minecraft.client.gui.components.ImageButton) b).onPress());
            }
            mc.player.closeContainer();
        });
        // The pause menu: the mouse over its first button, OMORI's hand by it.
        step(5, () -> mc.setScreen(new PauseScreen(true)));
        step(5, () -> mc.screen.children().stream().filter(c -> c instanceof net.minecraft.client.gui.components.AbstractButton).findFirst()
                .ifPresent(c -> {
                    var b = (net.minecraft.client.gui.components.AbstractButton) c;
                    mouseAt(b.getX() + b.getWidth() / 2.0, b.getY() + b.getHeight() / 2.0);
                }));
        step(5, () -> screenshot("omoritest_guis_pause.png"));
        step(1, () -> mc.setScreen(null));
        commands(10, "gamemode creative");
        step(1, () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(mc.player,
                mc.player.connection.enabledFeatures(), mc.options.operatorItemsTab().get())));
        step(10, () -> screenshot("omoritest_guis_creative.png"));
        step(1, () -> mc.setScreen(null));
        commands(10, "gamemode survival");
        step(5, () -> screenshot("omoritest_guis_hotbar.png"));
        // Anyone else: Minecraft's.
        commands(20, "class @s none");
        step(1, () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        step(5, () -> {
            ResourceLocation inventory = ResourceLocation.withDefaultNamespace("textures/gui/container/inventory.png");
            check("not an OMORI: Minecraft's screens", com.omori.omorimod.client.OmoriGuiStyle.texture(inventory).equals(inventory)
                    && com.omori.omorimod.client.OmoriGuiStyle.color(0xFF404040) == 0xFF404040);
        });
        step(1, () -> screenshot("omoritest_guis_not_omori.png"));
        step(1, () -> mc.setScreen(null));
        commands(20, "class @s omori");
        step(1, () -> {
            OmoriClientConfig.OMORI_GUIS.set(false);
            ResourceLocation inventory = ResourceLocation.withDefaultNamespace("textures/gui/container/inventory.png");
            check("(config off) Minecraft's screens", com.omori.omorimod.client.OmoriGuiStyle.texture(inventory).equals(inventory));
            OmoriClientConfig.OMORI_GUIS.set(true);
        });
        commands(5, "clear @s", "setblock 1001 -60 1002 minecraft:air", "setblock 999 -60 1002 minecraft:air", "setblock 1000 -60 1003 minecraft:air");

        section("red_space");
        // RED SPACE: standing on its floor, which is not seen; dark red all round with the red hands on it; real red hands
        // floating far off; bs_listening. Back where it was.
        commands(1, "class @s omori", "gamemode survival", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "redspace");
        serverCheck(40, "in RED SPACE, standing on its floor", player -> {
            var below = player.serverLevel().getBlockState(player.blockPosition().below());
            LOGGER.info("[OMORITEST] red space at {} on {}", player.position(), below);
            return com.omori.omorimod.redspace.RedSpace.isIn(player.level()) && player.onGround()
                    && below.is(com.omori.omorimod.redspace.RedSpaceBlocks.FLOOR.get());
        });
        step(1, () -> check("...its floor not drawn", com.omori.omorimod.redspace.RedSpaceBlocks.FLOOR.get().defaultBlockState()
                .getRenderShape() == net.minecraft.world.level.block.RenderShape.INVISIBLE));
        step(1, () -> mc.gui.getChat().clearMessages(false));
        step(1, () -> mc.player.setXRot(0));
        step(10, () -> screenshot("omoritest_red_space_ahead.png"));
        step(1, () -> mc.player.setXRot(55));
        step(5, () -> screenshot("omoritest_red_space_down.png"));
        step(1, () -> {
            mc.player.setXRot(-35);
            mc.player.setYRot(mc.player.getYRot() + 120);
        });
        step(5, () -> screenshot("omoritest_red_space_up.png"));
        step(1, () -> check("...its music", mc.getMusicManager().isPlayingMusic(com.omori.omorimod.client.RedSpaceClient.MUSIC)));
        step(1, () -> mc.player.setXRot(0));
        commands(1, "redspace @s leave");
        serverCheck(20, "...back where it was", player -> player.level().dimension() == net.minecraft.world.level.Level.OVERWORLD
                && player.position().distanceTo(new Vec3(1000.5, -60, 1000.5)) < 2);

        section("black_space");
        // BLACK SPACE: WHITE SPACE's room inverted (no LIGHTBULB, only its string), black doors round it; a door is locked
        // without a BLACK KEY; with the room's, it opens into the first sequence (SUSPENSE), its door closing behind; there
        // its BLACK KEY found, the RED HANDS take OMORI back (the screen white) and that door is gone for it. WHITE SPACE's
        // own LAPTOP leads back there; once the HANGMAN is done, WHITE SPACE's LAPTOP leads in.
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "keys @s reset",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace");
        serverCheck(40, "in BLACK SPACE, its room there", player -> {
            var level = player.serverLevel();
            long doors = com.omori.omorimod.blackspace.BlackSpace.DOORS.stream().filter(p -> level.getBlockState(p)
                    .is(com.omori.omorimod.whitespace.WhiteSpaceBlocks.object(com.omori.omorimod.whitespace.WhiteSpaceObject.WHITE_DOOR))).count();
            boolean room = com.omori.omorimod.blackspace.BlackSpace.ROOM.entrySet().stream().allMatch(e -> level.getBlockState(e.getValue().pos())
                    .is(com.omori.omorimod.whitespace.WhiteSpaceBlocks.object(e.getKey())));
            var wayBack = level.getBlockState(com.omori.omorimod.blackspace.BlackSpace.WAY_BACK);
            LOGGER.info("[OMORITEST] black space: {} doors, room {}, way back {}", doors, room, wayBack);
            return com.omori.omorimod.blackspace.BlackSpace.isIn(level) && doors == 18 && room
                    && wayBack.getValue(com.omori.omorimod.whitespace.WhiteSpaceObjectBlock.USED);
        });
        step(1, () -> mc.gui.getChat().clearMessages(false));
        commands(1, "tp @s 0.5 1 7.5 180 18");
        step(20, () -> screenshot("omoritest_black_space_room.png"));
        step(1, () -> check("...bs_entrance", mc.getMusicManager().isPlayingMusic(com.omori.omorimod.client.BlackSpaceClient.MUSIC)));
        commands(1, "tp @s 0.5 1 -9.5 0 12");
        step(10, () -> screenshot("omoritest_black_space_room_back.png"));
        // Its SKETCHBOOK: BLACK SPACE's own drawings (SKETCHBOOKATLAS_BS).
        step(1, () -> WhiteSpaceSceneScreen.speed = 10);
        serverCheck(1, "BLACK SPACE's SKETCHBOOK used", player -> {
            BlockPos pos = com.omori.omorimod.blackspace.BlackSpace.ROOM.get(WhiteSpaceObject.SKETCHBOOK).pos();
            player.level().getBlockState(pos).useWithoutItem(player.level(), player,
                    new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return true;
        });
        step(8, () -> check("...\"Take a look inside?\"", sceneLineIs("whitespace.omori.sketchbook") && scene().choices().size() == 2));
        step(1, () -> scene().choose(0));
        step(8, () -> check("...its first page", scene() != null && scene().page() == 0));
        step(1, () -> scene().turn(1));
        step(3, () -> screenshot("omoritest_black_space_sketchbook.png"));
        step(1, () -> scene().cancel());
        step(3, () -> check("...closed", mc.screen == null));
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);
        serverCheck(1, "a door without a BLACK KEY: locked", player -> {
            var door = com.omori.omorimod.blackspace.BlackSpace.DOORS.get(3);
            com.omori.omorimod.blackspace.BlackSpace.use(player, com.omori.omorimod.whitespace.WhiteSpaceObject.WHITE_DOOR, door,
                    player.level().getBlockState(door));
            return !com.omori.omorimod.blackspace.BlackSpace.entering(player)
                    && com.omori.omorimod.blackspace.BlackSpace.progress(player).next() == 0;
        });
        serverCheck(1, "the room's BLACK KEY taken", player -> {
            var key = com.omori.omorimod.blackspace.BlackSpace.ROOM.get(com.omori.omorimod.whitespace.WhiteSpaceObject.BLACK_KEY).pos();
            com.omori.omorimod.blackspace.BlackSpace.use(player, com.omori.omorimod.whitespace.WhiteSpaceObject.BLACK_KEY, key,
                    player.level().getBlockState(key));
            var progress = com.omori.omorimod.blackspace.BlackSpace.progress(player);
            return progress.hasKey() && progress.roomKeyTaken();
        });
        step(5, () -> check("...not there any more for this player", com.omori.omorimod.blackspace.BlackSpace.hiddenFor(mc.player,
                com.omori.omorimod.blackspace.BlackSpace.ROOM.get(com.omori.omorimod.whitespace.WhiteSpaceObject.BLACK_KEY).pos(),
                com.omori.omorimod.whitespace.WhiteSpaceObject.BLACK_KEY)));
        // Door 3 (tile 5, -5: blocks 10, -10, facing south), from in front of it.
        commands(1, "tp @s 10.5 1 -6.5 180 0");
        serverCheck(5, "...a door opens with it", player -> {
            var door = com.omori.omorimod.blackspace.BlackSpace.DOORS.get(3);
            com.omori.omorimod.blackspace.BlackSpace.use(player, com.omori.omorimod.whitespace.WhiteSpaceObject.WHITE_DOOR, door,
                    player.level().getBlockState(door));
            return com.omori.omorimod.blackspace.BlackSpace.entering(player)
                    && !com.omori.omorimod.blackspace.BlackSpace.progress(player).hasKey();
        });
        step(45, () -> screenshot("omoritest_black_space_door_open.png"));
        serverCheck(40, "...through it: SUSPENSE (map 448), where OMORI comes in", player -> {
            int map = com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ());
            var progress = com.omori.omorimod.blackspace.BlackSpace.progress(player);
            LOGGER.info("[OMORITEST] sequence: map {} at {}, {}", map, player.position(), progress);
            // (Its own dimension, where "Mari?" doesn't follow.)
            return com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level()) && map == 448 && progress.next() == 1
                    && progress.doorUsed(3);
        });
        step(3, () -> check("...its door closing behind", com.omori.omorimod.client.BlackSpaceClient.closingDoors() > 0));
        step(1, () -> {
            mc.player.setYRot(180);
            mc.player.setXRot(10);
        });
        step(8, () -> screenshot("omoritest_black_space_closing_door.png"));
        step(1, () -> mc.player.setYRot(0));
        // BASIL's shadow there (event 71, autorun): its lines once the door has closed.
        step(45, () -> check("...the STRANGER speaks", sceneLineIs("blackspace.omori.bs_basils_shadow.message_25")));
        step(1, () -> scene().choose(0));
        step(30, () -> screenshot("omoritest_black_space_stranger.png"));
        step(1, () -> mc.setScreen(null));
        step(20, () -> screenshot("omoritest_black_space_suspense.png"));
        step(1, () -> check("...its own parallax all round", com.omori.omorimod.client.BlackSpaceClient.inSequence()));
        // Something that says something (a "Flavor" event at 30, 33).
        serverCheck(1, "SUSPENSE's lines where they are", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(448);
            BlockPos pos = new BlockPos(at.blockX(30), at.y() + 1, at.blockZ(33));
            var state = player.level().getBlockState(pos);
            state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return state.is(com.omori.omorimod.headspace.HeadspaceBlocks.TALK.get());
        });
        step(5, () -> check("...\"So much pain...\"", sceneLineIs("blackspace.omori.black_space_rev.message_123")));
        step(1, () -> mc.setScreen(null));
        // The window standing up (not turning to the camera), seen from in front and from a side.
        commands(1, "gamemode spectator");
        serverCheck(1, "SUSPENSE's window", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(448);
            player.connection.teleport(at.blockX(12) + 1, at.y() + 5, at.blockZ(12) + 14, 180, 10);
            return true;
        });
        step(20, () -> screenshot("omoritest_black_space_window.png"));
        serverCheck(1, "...from its side", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(448);
            player.connection.teleport(at.blockX(21), at.y() + 5, at.blockZ(12) + 6, 120, 10);
            return true;
        });
        step(10, () -> screenshot("omoritest_black_space_window_side.png"));
        commands(1, "gamemode survival");
        // Its BLACK KEY: seen, then picked up.
        commands(1, "gamemode spectator");
        serverCheck(1, "looking at SUSPENSE's BLACK KEY", player -> {
            var key = com.omori.omorimod.blackspace.BlackSpace.tileCentre(448, com.omori.omorimod.blackspace.BlackSpaceSequence.ALL.get(0).key());
            player.connection.teleport(key.x, key.y + 1.5, key.z + 4, 180, 15);
            return true;
        });
        step(20, () -> screenshot("omoritest_black_space_key.png"));
        commands(1, "gamemode survival");
        serverCheck(1, "onto it", player -> {
            var key = com.omori.omorimod.blackspace.BlackSpace.tileCentre(448, com.omori.omorimod.blackspace.BlackSpaceSequence.ALL.get(0).key());
            player.connection.teleport(key.x, key.y, key.z, 180, 15);
            return true;
        });
        serverCheck(10, "...picked up: a BLACK KEY held", player -> {
            var progress = com.omori.omorimod.blackspace.BlackSpace.progress(player);
            return progress.hasKey() && progress.keyFound(0);
        });
        // The RED HANDS, now there: seen, then touched.
        commands(1, "gamemode spectator");
        serverCheck(1, "looking at the RED HANDS", player -> {
            var hand = com.omori.omorimod.blackspace.BlackSpace.tileCentre(448, com.omori.omorimod.blackspace.BlackSpaceSequence.ALL.get(0).hands().get(6));
            player.connection.teleport(hand.x, hand.y + 1.5, hand.z + 4, 180, 15);
            return true;
        });
        step(20, () -> screenshot("omoritest_black_space_hands.png"));
        commands(1, "gamemode survival");
        serverCheck(1, "onto them", player -> {
            var hand = com.omori.omorimod.blackspace.BlackSpace.tileCentre(448, com.omori.omorimod.blackspace.BlackSpaceSequence.ALL.get(0).hands().get(6));
            player.connection.teleport(hand.x, hand.y, hand.z, 180, 0);
            return true;
        });
        serverCheck(15, "...taken back to BLACK SPACE's room", player -> com.omori.omorimod.blackspace.BlackSpace.isIn(player.level())
                && player.position().distanceTo(com.omori.omorimod.blackspace.BlackSpace.SPAWN) < 2);
        step(1, () -> check("...the screen white", com.omori.omorimod.client.BlackSpaceClient.flashing()));
        serverCheck(5, "...that door gone for it, the key held", player -> com.omori.omorimod.blackspace.BlackSpace.hiddenFor(player,
                com.omori.omorimod.blackspace.BlackSpace.DOORS.get(3), com.omori.omorimod.whitespace.WhiteSpaceObject.WHITE_DOOR)
                && com.omori.omorimod.blackspace.BlackSpace.progress(player).hasKey());
        step(1, () -> check("...(for its client too)", com.omori.omorimod.blackspace.BlackSpace.hiddenFor(mc.player,
                com.omori.omorimod.blackspace.BlackSpace.DOORS.get(3), com.omori.omorimod.whitespace.WhiteSpaceObject.WHITE_DOOR)));
        // Back through WHITE SPACE's own LAPTOP; in again through WHITE SPACE's, the HANGMAN done.
        serverCheck(10, "WHITE SPACE's LAPTOP: back to WHITE SPACE", player -> {
            com.omori.omorimod.whitespace.WhiteSpace.skipNextArrival(player);
            var at = com.omori.omorimod.blackspace.BlackSpace.WAY_BACK;
            com.omori.omorimod.blackspace.BlackSpace.use(player, com.omori.omorimod.whitespace.WhiteSpaceObject.LAPTOP, at,
                    player.level().getBlockState(at));
            return true;
        });
        serverCheck(30, "...in WHITE SPACE", player -> com.omori.omorimod.whitespace.WhiteSpace.isIn(player.level()));
        commands(1, "keys @s give w", "keys @s give e", "keys @s give l", "keys @s give c", "keys @s give o", "keys @s give m",
                "keys @s give t", "keys @s give b", "keys @s give a", "keys @s give k", "keys @s give s", "keys @s give p");
        step(5, () -> mc.setScreen(null));
        serverCheck(1, "the HANGMAN done: WHITE SPACE's LAPTOP leads to BLACK SPACE", player -> {
            var at = com.omori.omorimod.whitespace.WhiteSpace.ROOM.get(com.omori.omorimod.whitespace.WhiteSpaceObject.LAPTOP).pos();
            com.omori.omorimod.whitespace.WhiteSpaceStory.use(player, com.omori.omorimod.whitespace.WhiteSpaceObject.LAPTOP, at);
            return com.omori.omorimod.hangman.Hangman.state(com.omori.omorimod.hangman.Hangman.get(player))
                    == com.omori.omorimod.hangman.Hangman.State.COMPLETE;
        });
        step(5, () -> check("...its screen", mc.screen instanceof com.omori.omorimod.client.BlackSpaceEntryScreen));
        step(100, () -> screenshot("omoritest_black_space_welcome.png"));
        serverCheck(110, "...in BLACK SPACE, facing up", player -> com.omori.omorimod.blackspace.BlackSpace.isIn(player.level())
                && Math.abs(net.minecraft.util.Mth.wrapDegrees(player.getYRot() - 180)) < 1);
        step(30, () -> screenshot("omoritest_black_space_arrived.png"));
        commands(1, "blackspace @s reset", "keys @s reset", "blackspace @s leave");
        serverCheck(20, "...back where it was", player -> player.level().dimension() == net.minecraft.world.level.Level.OVERWORLD
                && player.position().distanceTo(new Vec3(1000.5, -60, 1000.5)) < 2);

        section("bs_sequence_2");
        // SUBCONSCIOUS SPILL (map 445): its drawings standing (the houses, the trees, the cat), its clouds up in the sky;
        // the LOQUACIOUS CAT asks what OMORI wants to know and answers with one of its lines; BASIL's shadow by the key.
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 2");
        serverCheck(40, "in SUBCONSCIOUS SPILL (map 445)", player -> com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level())
                && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 445);
        step(60, () -> mc.setScreen(null));
        commands(1, "gamemode spectator");
        serverCheck(1, "its houses", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(445);
            player.connection.teleport(at.blockX(22), at.y() + 8, at.blockZ(31), 180, 22);
            return true;
        });
        step(30, () -> mc.gui.getChat().clearMessages(false));
        step(10, () -> screenshot("omoritest_bs2_houses.png"));
        serverCheck(1, "the LOQUACIOUS CAT (its drawing)", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(445);
            player.connection.teleport(at.blockX(44), at.y() + 5, at.blockZ(29), 180, 8);
            return true;
        });
        step(15, () -> screenshot("omoritest_bs2_cat.png"));
        serverCheck(1, "...from their side", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(445);
            player.connection.teleport(at.blockX(46), at.y() + 5, at.blockZ(12), 110, 10);
            return true;
        });
        step(15, () -> screenshot("omoritest_bs2_houses_side.png"));
        serverCheck(1, "its clouds in the sky", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(445);
            player.connection.teleport(at.blockX(64), at.y() + 3, at.blockZ(30), 180, -35);
            return true;
        });
        step(15, () -> screenshot("omoritest_bs2_clouds.png"));
        serverCheck(1, "the cereal field and the trees", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(445);
            player.connection.teleport(at.blockX(18), at.y() + 6, at.blockZ(52), 180, 15);
            return true;
        });
        step(15, () -> screenshot("omoritest_bs2_south.png"));
        commands(1, "gamemode survival");
        // The LOQUACIOUS CAT (its event at 40, 19, behind its drawing standing at row 20.6): aimed at from in front of
        // it (row 21, where OMORI stands to talk to it), and asked.
        step(1, () -> WhiteSpaceSceneScreen.speed = 10);
        serverCheck(1, "in front of the LOQUACIOUS CAT", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(445);
            int ground = 2 * com.omori.omorimod.headspace.Headspace.map(445).level(40, 21);
            player.connection.teleport(at.blockX(40) + 1, at.y() + 1 + ground, at.blockZ(21) + 1, 180, 25);
            return true;
        });
        step(10, () -> {
            var hit = mc.hitResult;
            boolean talk = hit instanceof BlockHitResult b && hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
                    && mc.level.getBlockState(b.getBlockPos()).is(com.omori.omorimod.headspace.HeadspaceBlocks.TALK_WALL.get());
            LOGGER.info("[OMORITEST] aiming at {}", hit instanceof BlockHitResult b ? mc.level.getBlockState(b.getBlockPos()) : hit);
            check("...aimed at, it can be talked to", talk);
            if (talk) {
                mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, (BlockHitResult) hit);
            }
        });
        step(10, () -> check("...\"HI IM LOQUACIOUS CAT ASK ME ANYTHING\", 8 choices",
                sceneLineIs("blackspace.omori.black_space_rev.message_90") && scene().choices().size() == 8));
        step(1, () -> screenshot("omoritest_bs2_cat_ask.png"));
        step(1, () -> scene().choose(6));
        step(10, () -> {
            Component line = scene() == null ? null : scene().line();
            String key = line != null && line.getContents() instanceof TranslatableContents t ? t.getKey() : "";
            LOGGER.info("[OMORITEST] the cat answers {}", key);
            check("...answered with one of its lines", key.matches("blackspace\\.omori\\.black_space_rev\\.message_9[1-8]"));
        });
        step(1, () -> screenshot("omoritest_bs2_cat_reply.png"));
        step(1, () -> mc.setScreen(null));
        serverCheck(1, "...NEVERMIND just ends it", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(445);
            int ground = 2 * com.omori.omorimod.headspace.Headspace.map(445).level(40, 19);
            BlockPos pos = new BlockPos(at.blockX(40), at.y() + 1 + ground, at.blockZ(19));
            player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return true;
        });
        step(10, () -> scene().choose(7));
        step(10, () -> check("...closed", mc.screen == null));
        // BASIL's shadow (51, 61), by the BLACK KEY.
        serverCheck(1, "BASIL's shadow used", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(445);
            int ground = 2 * com.omori.omorimod.headspace.Headspace.map(445).level(51, 61);
            player.connection.teleport(at.blockX(51) + 1, at.y() + 1 + ground, at.blockZ(59), 0, 20);
            BlockPos pos = new BlockPos(at.blockX(51), at.y() + 1 + ground, at.blockZ(61));
            var state = player.level().getBlockState(pos);
            state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return state.is(com.omori.omorimod.headspace.HeadspaceBlocks.TALK_WALL.get());
        });
        step(10, () -> check("...\"Lost in this confusion lies the root of everything.\"", sceneLineIs("blackspace.omori.bs_basils_shadow.message_20")));
        step(1, () -> screenshot("omoritest_bs2_basil.png"));
        step(1, () -> mc.setScreen(null));
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_sequence_3");
        // EMPTY FIELD (map 265): on its black floor, its stick figures standing (giant) and bent over (arcs), its bells;
        // the SCRIBBLES say one line each time in turn (shared), after SE_bs_strange_movement.
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 3");
        serverCheck(40, "in EMPTY FIELD (map 265)", player -> com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level())
                && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 265);
        step(60, () -> mc.setScreen(null));
        commands(1, "gamemode spectator");
        for (int[] view : new int[][]{{52, 22, 0, 6}, {47, 72, 180, 4}, {86, 66, 180, 12}, {6, 82, 180, 15}}) {
            serverCheck(1, "looking from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(265);
                player.connection.teleport(at.blockX(view[0]), at.y() + 4, at.blockZ(view[1]), view[2], view[3]);
                return true;
            });
            step(view[0] == 52 ? 40 : 15, () -> screenshot("omoritest_bs3_" + view[0] + "_" + view[1] + ".png"));
        }
        commands(1, "gamemode survival");
        step(1, () -> {
            WhiteSpaceSceneScreen.speed = 10;
            check("SE_bs_strange_movement known", mc.getSoundManager().getSoundEvent(
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("omori", "blackspace.se.se_bs_strange_movement")) != null);
        });
        // Two SCRIBBLES (42, 34 and 23, 16): the first line, the second (counted for both), then the third.
        String[] scribbleLines = {"message_60", "message_61", "message_62"};
        int[][] scribbles = {{42, 34}, {42, 34}, {23, 16}};
        for (int i = 0; i < 3; i++) {
            int[] s = scribbles[i];
            String line = scribbleLines[i];
            serverCheck(1, "a SCRIBBLE used (" + s[0] + ", " + s[1] + ")", player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(265);
                int ground = 2 * com.omori.omorimod.headspace.Headspace.map(265).level(s[0], s[1]);
                player.connection.teleport(at.blockX(s[0]) + 1, at.y() + 1 + ground, at.blockZ(s[1] + 2) + 1, 180, 20);
                BlockPos pos = new BlockPos(at.blockX(s[0]), at.y() + 1 + ground, at.blockZ(s[1]));
                var state = player.level().getBlockState(pos);
                state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
                return state.is(com.omori.omorimod.headspace.HeadspaceBlocks.TALK_WALL.get());
            });
            step(12, () -> check("...says " + line, sceneLineIs("blackspace.omori.black_space_rev." + line)));
            if (i == 0) step(1, () -> screenshot("omoritest_bs3_scribble.png"));
            step(1, () -> mc.setScreen(null));
        }
        // A bell (84, 56).
        serverCheck(1, "a bell rung", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(265);
            BlockPos pos = new BlockPos(at.blockX(84), at.y() + 1, at.blockZ(56));
            var state = player.level().getBlockState(pos);
            state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return state.getBlock() instanceof com.omori.omorimod.headspace.HsBlock;
        });
        step(12, () -> check("...\"You ring the bell... but it doesn't make a sound.\"",
                sceneLineIs("blackspace.omori.black_space_flavor_text.message_28")));
        step(1, () -> mc.setScreen(null));
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_sequence_4");
        // NEIGHBORHOOD (map 505): its houses, fences and street lamps standing, its clouds in the sky; a tree used turns
        // upside down (then says so); BASIL's shadow fades away once it has spoken; the ghosts fade as OMORI comes near;
        // the maid touched screams, the screen red, and is gone.
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 4");
        serverCheck(40, "in NEIGHBORHOOD (map 505)", player -> com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level())
                && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 505);
        step(60, () -> mc.setScreen(null));
        commands(1, "gamemode spectator");
        int[][] bs4Views = {{30, 21, 180, 8, 3}, {30, 46, 180, 8, 3}, {30, 15, 0, 8, 3}, {48, 33, 0, 6, 3}, {40, 14, 180, -40, 2}, {30, 89, 0, 5, 3},
                {30, 19, 180, 0, 3}, {30, 25, 180, 0, 3}, {30, 21, 180, -25, 3}, {30, 33, 180, 0, 3}, {42, 86, 180, 8, 3},
                {12, 24, 120, 5, 4}, {84, 24, -120, 5, 4}};
        for (int v = 0; v < bs4Views.length; v++) {
            int[] view = bs4Views[v];
            serverCheck(1, "looking from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(505);
                player.connection.teleport(at.blockX(view[0]), at.y() + view[4], at.blockZ(view[1]), view[2], view[3]);
                return true;
            });
            step(v == 0 ? 40 : 15, () -> screenshot("omoritest_bs4_" + view[0] + "_" + view[1] + ".png"));
        }
        // (The ghost at 42, 77 seen from 9 tiles off: still there.)
        step(1, () -> check("a ghost far off: there", !com.omori.omorimod.client.BlackSpaceClient.vanishing(505, bs4Event(42, 77))));
        serverCheck(1, "near the ghost", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(505);
            player.connection.teleport(at.blockX(42) + 1, at.y() + 3, at.blockZ(80) + 1, 180, 10);
            return true;
        });
        step(10, () -> check("...fading away", com.omori.omorimod.client.BlackSpaceClient.vanishing(505, bs4Event(42, 77))));
        step(5, () -> screenshot("omoritest_bs4_ghost_fading.png"));
        commands(1, "gamemode survival");
        step(1, () -> WhiteSpaceSceneScreen.speed = 10);
        // A tree (33, 12): used, upside down; used again, "Upside down."
        serverCheck(1, "a tree used", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(505);
            player.connection.teleport(at.blockX(33) + 1, at.y() + 1, at.blockZ(15) + 1, 180, 10);
            BlockPos pos = new BlockPos(at.blockX(33), at.y() + 1, at.blockZ(12));
            var state = player.level().getBlockState(pos);
            state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return state.is(com.omori.omorimod.headspace.HeadspaceBlocks.TALK_WALL.get());
        });
        step(10, () -> check("...turned upside down", com.omori.omorimod.client.BlackSpaceClient.switched(505, bs4Event(33, 12))));
        step(5, () -> screenshot("omoritest_bs4_tree_upside_down.png"));
        serverCheck(1, "...used again", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(505);
            BlockPos pos = new BlockPos(at.blockX(33), at.y() + 1, at.blockZ(12));
            player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return true;
        });
        step(12, () -> check("...\"Upside down.\"", sceneLineIs("blackspace.omori.basils_deathtrap.message_188")));
        step(1, () -> mc.setScreen(null));
        // BASIL's shadow (48, 85): its lines, then it fades away.
        serverCheck(1, "BASIL's shadow used", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(505);
            player.connection.teleport(at.blockX(48) + 1, at.y() + 1, at.blockZ(88) + 1, 180, 10);
            BlockPos pos = new BlockPos(at.blockX(48), at.y() + 1, at.blockZ(85));
            var state = player.level().getBlockState(pos);
            state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return state.is(com.omori.omorimod.headspace.HeadspaceBlocks.TALK_WALL.get());
        });
        step(12, () -> check("...\"When you hid the truth...\"", sceneLineIs("blackspace.omori.bs_basils_shadow.message_4")));
        step(1, () -> check("...still there while it speaks", !com.omori.omorimod.client.BlackSpaceClient.switched(505, bs4Event(48, 85))));
        step(1, () -> screenshot("omoritest_bs4_basil.png"));
        step(1, () -> mc.setScreen(null));
        step(15, () -> check("...then fading away", com.omori.omorimod.client.BlackSpaceClient.switched(505, bs4Event(48, 85))));
        step(5, () -> screenshot("omoritest_bs4_basil_fading.png"));
        // The maid (36, 95): bumped into, a scream, the screen red; gone.
        serverCheck(1, "into the maid", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(505);
            player.connection.teleport(at.blockX(36) + 1, at.y() + 1, at.blockZ(94) + 1.5, 180, 10);
            return true;
        });
        step(10, () -> check("...the screen red", com.omori.omorimod.client.BlackSpaceClient.tinted()));
        step(5, () -> screenshot("omoritest_bs4_maid.png"));
        step(30, () -> check("...gone", com.omori.omorimod.client.BlackSpaceClient.switched(505, bs4Event(36, 95))));
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_sequence_5");
        // FOREST OF STUMPS (map 454): its stumps and arms standing; "Liar." said again and again, more of it further on;
        // the footprints lying on the floor; SOMETHING says "SUNNY... I love you...", then goes along with OMORI.
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 5");
        serverCheck(40, "in FOREST OF STUMPS (map 454)", player -> com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level())
                && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 454);
        step(1, () -> WhiteSpaceSceneScreen.speed = 10);
        step(60, () -> {
            mc.player.setYRot(-90);
            mc.player.setXRot(10);
        });
        step(5, () -> screenshot("omoritest_bs5_arrival.png"));
        serverCheck(1, "its first parts' anchors there", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(454);
            int y = com.omori.omorimod.headspace.Headspace.anchorY(454);
            StringBuilder s = new StringBuilder();
            boolean all = true;
            for (int cx = 0; cx < 64; cx += 16) {
                var state = player.level().getBlockState(new BlockPos(at.blockX(cx), y, at.blockZ(0)));
                s.append(cx).append(": ").append(state.getBlock()).append(" loaded ")
                        .append(player.level().isLoaded(new BlockPos(at.blockX(cx), y, at.blockZ(0)))).append("; ");
                all &= state.is(com.omori.omorimod.headspace.HeadspaceBlocks.ANCHOR.get());
            }
            LOGGER.info("[OMORITEST] anchors y {} at {}: {} player {}", y, at, s, player.position());
            return all;
        });
        // (Arrived at 13, 8: "Liar." some 8 seconds later.)
        step(110, () -> check("...\"Liar.\"", sceneLineIs("blackspace.omori.black_space_rev.message_170")));
        step(1, () -> mc.setScreen(null));
        serverCheck(1, "past column 72", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(454);
            player.connection.teleport(at.blockX(80) + 1, at.y() + 1, at.blockZ(8) + 1, -90, 5);
            return true;
        });
        step(230, () -> check("...\"Liar. Liar. Liar.\"", sceneLineIs("blackspace.omori.black_space_rev.message_171")));
        step(1, () -> mc.setScreen(null));
        commands(1, "gamemode spectator");
        for (int[] view : new int[][]{{14, 8, -90, 5}, {60, 12, -60, 10}, {130, 9, -90, 5}, {166, 9, -90, 70}, {178, 7, -90, 5}}) {
            serverCheck(1, "looking from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(454);
                player.connection.teleport(at.blockX(view[0]), at.y() + (view[3] > 45 ? 6 : 3), at.blockZ(view[1]), view[2], view[3]);
                return true;
            });
            step(view[0] == 14 ? 80 : 20, () -> screenshot("omoritest_bs5_" + view[0] + "_" + view[1] + ".png"));
        }
        commands(1, "gamemode survival");
        // SOMETHING (184, 6). (Whatever "Liar." is being said first.)
        step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        serverCheck(1, "SOMETHING used", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(454);
            player.connection.teleport(at.blockX(184) + 1, at.y() + 1, at.blockZ(8) + 1, 180, 10);
            BlockPos pos = new BlockPos(at.blockX(184), at.y() + 1, at.blockZ(6));
            var state = player.level().getBlockState(pos);
            state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return state.is(com.omori.omorimod.headspace.HeadspaceBlocks.TALK_WALL.get());
        });
        // (A "Liar." said at the same moment comes first: SOMETHING's line waits for it.)
        for (int i = 0; i < 20; i++) {
            step(2, () -> {
                if (scene() != null && !sceneLineIs("blackspace.omori.black_space_rev.message_173")
                        && scene().line() != null && scene().line().getString().startsWith("Liar")) {
                    mc.setScreen(null);
                }
            });
        }
        step(1, () -> {
            LOGGER.info("[OMORITEST] said: {}", scene() == null ? null : scene().line());
            check("...\"SUNNY... I love you...\"", sceneLineIs("blackspace.omori.black_space_rev.message_173"));
        });
        step(1, () -> screenshot("omoritest_bs5_something.png"));
        step(1, () -> mc.setScreen(null));
        step(20, () -> check("...it goes along with OMORI", com.omori.omorimod.client.BlackSpaceClient.following()));
        serverCheck(1, "walking off with it", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(454);
            player.connection.teleport(at.blockX(181) + 1, at.y() + 1, at.blockZ(8) + 1, 90, 10);
            return true;
        });
        step(15, () -> {
            mc.player.setYRot(90);
            mc.player.setXRot(15);
        });
        step(10, () -> screenshot("omoritest_bs5_following.png"));
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
    }

    private void sectionsThree(Minecraft mc, int startingGuiScale) {
        section("bs_sequence_6");
        // CAT DISSECTION (map 451): a closed room; the BUTLER standing, the table with MEWO on it; the BUTLER gives the
        // BLACK KEY; MEWO asked seven times is cut open (for good); the BUTLER then tells the way out: STAB, at any time
        // there, back to BLACK SPACE's room with the key.
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 6");
        serverCheck(40, "in CAT DISSECTION (map 451)", player -> com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level())
                && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 451);
        step(40, com.omori.omorimod.client.BlackSpaceClient::hush);
        commands(1, "gamemode spectator");
        for (int[] view : new int[][]{{9, 17, 180, 12}, {13, 14, 90, 20}, {9, 12, 0, 30}}) {
            serverCheck(1, "looking from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(451);
                player.connection.teleport(at.blockX(view[0]) + 1, at.y() + 2.6, at.blockZ(view[1]) + 1, view[2], view[3]);
                return true;
            });
            step(20, () -> screenshot("omoritest_bs6_" + view[0] + "_" + view[1] + ".png"));
        }
        commands(1, "gamemode survival");
        step(1, () -> WhiteSpaceSceneScreen.speed = 10);
        // The BUTLER (11, 12): the key.
        serverCheck(1, "the BUTLER used", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(451);
            player.connection.teleport(at.blockX(10) + 1, at.y() + 1, at.blockZ(12) + 1, -90, 10);
            BlockPos pos = new BlockPos(at.blockX(11), at.y() + 1, at.blockZ(12));
            var state = player.level().getBlockState(pos);
            state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return state.getBlock() instanceof com.omori.omorimod.headspace.HsBlock;
        });
        step(10, () -> check("...\"MEWO has been very, very bad.\"", sceneLineIs("blackspace.omori.black_space_rev.message_140")));
        step(1, () -> screenshot("omoritest_bs6_butler.png"));
        serverCheck(1, "...the BLACK KEY given", player -> com.omori.omorimod.blackspace.BlackSpace.progress(player).hasKey());
        step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        // MEWO (9, 14): asked seven times.
        String[] stares = {"141", "143", "144", "145", "146", "147", "148"};
        for (int i = 0; i < stares.length; i++) {
            String stare = stares[i];
            if (i == 0) {
                serverCheck(1, "MEWO used", player -> {
                    var at = com.omori.omorimod.headspace.HsWorld.placement(451);
                    player.connection.teleport(at.blockX(9) + 1, at.y() + 1, at.blockZ(16) + 1, 180, 25);
                    BlockPos pos = new BlockPos(at.blockX(9), at.y() + 1, at.blockZ(14));
                    var state = player.level().getBlockState(pos);
                    state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
                    return state.getBlock() instanceof com.omori.omorimod.headspace.HsBlock;
                });
            }
            step(14, () -> check("...MEWO stares (" + stare + ")", sceneLineIs("blackspace.omori.black_space_rev.message_" + stare)));
            if (i == 0) step(1, () -> screenshot("omoritest_bs6_mewo_stares.png"));
            step(1, () -> scene().choose(0));
            step(10, () -> check("...\"Do you want to cut open MEWO?\"", sceneLineIs("blackspace.omori.black_space_rev.message_142")
                    && scene().choices().size() == 2));
            step(1, () -> scene().choose(0));
        }
        step(110, () -> check("...\"You cut open MEWO.\"", sceneLineIs("blackspace.omori.black_space_rev.message_149")));
        serverCheck(1, "...for good", player -> com.omori.omorimod.blackspace.BlackSpace.progress(player).mewoCut());
        step(1, () -> check("...drawn cut open", com.omori.omorimod.client.BlackSpaceClient.switched(451,
                com.omori.omorimod.blackspace.BlackSpaceSequence.onMap(451).events().stream().filter(e -> e.name().equals("MEWO")).findFirst().orElseThrow())));
        step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        step(5, () -> screenshot("omoritest_bs6_mewo_cut.png"));
        // The BUTLER after: "Waiting...", "Waiting...", the way out.
        String[] butler = {"150", "150", "151"};
        for (String line : butler) {
            serverCheck(1, "the BUTLER again", player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(451);
                BlockPos pos = new BlockPos(at.blockX(11), at.y() + 1, at.blockZ(12));
                player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
                return true;
            });
            step(10, () -> check("...says " + line, sceneLineIs("blackspace.omori.black_space_rev.message_" + line)));
            step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        }
        // STAB: there at once (no 40 seconds out of combat), back to BLACK SPACE's room with the key.
        step(1, () -> check("STAB in the menu at once", com.omori.omorimod.client.OmoriMenuScreen.stabAvailable()));
        serverCheck(1, "STAB itself", player -> {
            boolean can = com.omori.omorimod.battle.OmoriDefeat.canStab(player);
            com.omori.omorimod.battle.OmoriDefeat.stab(player);
            return can;
        });
        serverCheck(280, "...back in BLACK SPACE's room, the key held", player -> com.omori.omorimod.blackspace.BlackSpace.isIn(player.level())
                && com.omori.omorimod.blackspace.BlackSpace.progress(player).hasKey());
        step(60, () -> screenshot("omoritest_bs6_back.png"));
        // Coming back: MEWO still cut open.
        commands(1, "blackspace @s sequence 6");
        step(40, () -> check("MEWO still cut open", com.omori.omorimod.client.BlackSpaceClient.switched(451,
                com.omori.omorimod.blackspace.BlackSpaceSequence.onMap(451).events().stream().filter(e -> e.name().equals("MEWO")).findFirst().orElseThrow())));
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_sequence_7");
        // WATERMELON (map 458): no BASIL; its trees standing, its clouds in the sky; its melons break open when used, the
        // BLACK KEY in one of them ("You got a KEY."); then the RED HANDS where OMORI came in take it back.
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 7");
        // (Standing on its ground: once laid out in the Vast Forest as a map's neighbour, it wasn't laid out here.)
        serverCheck(40, "in WATERMELON (map 458), standing, without BASIL", player -> com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level())
                && player.onGround()
                && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 458
                && com.omori.omorimod.blackspace.BlackSpaceSequence.onMap(458).events().stream().noneMatch(e -> e.name().equals("Basil")));
        step(40, com.omori.omorimod.client.BlackSpaceClient::hush);
        commands(1, "gamemode spectator");
        for (int[] view : new int[][]{{9, 22, -90, 8, 3}, {40, 23, -90, 6, 3}, {63, 17, 180, -55, 2}, {31, 27, 180, 25, 2}}) {
            serverCheck(1, "looking from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(458);
                player.connection.teleport(at.blockX(view[0]) + 1, at.y() + view[4], at.blockZ(view[1]) + 1, view[2], view[3]);
                return true;
            });
            step(view[0] == 9 ? 40 : 20, () -> screenshot("omoritest_bs7_" + view[0] + "_" + view[1] + ".png"));
        }
        commands(1, "gamemode survival");
        step(1, () -> WhiteSpaceSceneScreen.speed = 10);
        // A melon without the key: broken open, nothing in it.
        int[][] melons = {{31, 24}, {38, 19}, {49, 22}, {64, 20}, {66, 19}, {67, 21}, {82, 17}, {93, 23}, {103, 15}, {71, 12}, {46, 11}, {26, 12}};
        serverCheck(1, "a melon without the key used", player -> {
            String in = com.omori.omorimod.blackspace.BlackSpace.keyIn(player);
            for (int[] m : melons) {
                if (("458:" + m[0] + "," + m[1]).equals(in)) continue;
                var at = com.omori.omorimod.headspace.HsWorld.placement(458);
                player.connection.teleport(at.blockX(m[0]) + 1, at.y() + 1, at.blockZ(m[1] + 2) + 1, 180, 20);
                BlockPos pos = new BlockPos(at.blockX(m[0]), at.y() + 1, at.blockZ(m[1]));
                player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
                LOGGER.info("[OMORITEST] key in {}, broke {},{}", in, m[0], m[1]);
                return in != null;
            }
            return false;
        });
        step(25, () -> screenshot("omoritest_bs7_melon_broken.png"));
        serverCheck(1, "...no key in it", player -> !com.omori.omorimod.blackspace.BlackSpace.progress(player).hasKey());
        serverCheck(1, "the melon with the key used", player -> {
            String in = com.omori.omorimod.blackspace.BlackSpace.keyIn(player);
            String[] xy = in.substring(4).split(",");
            int mx = Integer.parseInt(xy[0]), my = Integer.parseInt(xy[1]);
            var at = com.omori.omorimod.headspace.HsWorld.placement(458);
            player.connection.teleport(at.blockX(mx) + 1, at.y() + 1, at.blockZ(my + 2) + 1, 180, 20);
            BlockPos pos = new BlockPos(at.blockX(mx), at.y() + 1, at.blockZ(my));
            player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return true;
        });
        step(30, () -> check("...\"You got a KEY.\"", sceneLineIs("blackspace.omori.dw_map_of_truth.message_53")));
        serverCheck(1, "...the BLACK KEY held", player -> com.omori.omorimod.blackspace.BlackSpace.progress(player).hasKey());
        step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        // The RED HANDS where OMORI came in (8, 21).
        commands(1, "gamemode spectator");
        serverCheck(1, "looking at the RED HANDS", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(458);
            player.connection.teleport(at.blockX(8) + 1, at.y() + 2.5, at.blockZ(24) + 1, 180, 15);
            return true;
        });
        step(20, () -> screenshot("omoritest_bs7_hands.png"));
        commands(1, "gamemode survival");
        serverCheck(1, "onto them", player -> {
            var hand = com.omori.omorimod.blackspace.BlackSpace.tileCentre(458, new int[]{8, 21});
            player.connection.teleport(hand.x, hand.y, hand.z, 180, 0);
            return true;
        });
        serverCheck(15, "...taken back to BLACK SPACE's room", player -> com.omori.omorimod.blackspace.BlackSpace.isIn(player.level()));
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_sequence_8");
        // SCRIBBLES (map 508): a beach between two seas, its creatures, coral and balloons standing; a chalk scribble
        // used is drawn again (SYS_chalk); BASIL's shadow, the blue girl ("Don't talk to me."), TAKO touched: a scare.
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 8");
        serverCheck(40, "in SCRIBBLES (map 508), standing", player -> com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level())
                && player.onGround() && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 508);
        step(40, com.omori.omorimod.client.BlackSpaceClient::hush);
        commands(1, "gamemode spectator");
        for (int[] view : new int[][]{{31, 15, 0, 10, 3}, {31, 9, 180, 5, 3}, {20, 60, 0, 8, 3}}) {
            serverCheck(1, "looking from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(508);
                player.connection.teleport(at.blockX(view[0]) + 1, at.y() + view[4], at.blockZ(view[1]) + 1, view[2], view[3]);
                return true;
            });
            step(20, () -> screenshot("omoritest_bs8_" + view[0] + "_" + view[1] + ".png"));
        }
        commands(1, "gamemode survival");
        step(1, () -> WhiteSpaceSceneScreen.speed = 10);
        int[][] used = {{41, 70}, {38, 12}, {41, 79}};
        String[] said = {null, "blackspace.omori.bs_basils_shadow.message_11", "blackspace.omori.basils_deathtrap.message_186"};
        for (int i = 0; i < used.length; i++) {
            int[] u = used[i];
            String line = said[i];
            serverCheck(1, "used " + u[0] + ", " + u[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(508);
                player.connection.teleport(at.blockX(u[0]) + 1, at.y() + 1, at.blockZ(u[1] + 2) + 1, 180, 20);
                BlockPos pos = new BlockPos(at.blockX(u[0]), at.y() + 1, at.blockZ(u[1]));
                var state = player.level().getBlockState(pos);
                state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
                return state.getBlock() instanceof com.omori.omorimod.headspace.HsBlock;
            });
            if (line == null) {
                step(10, () -> check("...the chalk scribble drawn again", com.omori.omorimod.client.BlackSpaceClient.switched(508,
                        com.omori.omorimod.blackspace.BlackSpaceSequence.onMap(508).events().stream().filter(e -> e.x() == 41 && e.y() == 70).findFirst().orElseThrow())));
                step(1, () -> screenshot("omoritest_bs8_scribble.png"));
            } else {
                step(12, () -> check("...says " + line, sceneLineIs(line)));
                step(1, () -> screenshot("omoritest_bs8_" + u[0] + "_" + u[1] + "_said.png"));
                step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
            }
        }
        // TAKO (30, 25), bumped into: the screen red, gone.
        serverCheck(1, "into TAKO", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(508);
            player.connection.teleport(at.blockX(30) + 1, at.y() + 1, at.blockZ(24) + 1.5, 180, 10);
            return true;
        });
        step(10, () -> check("...the screen red", com.omori.omorimod.client.BlackSpaceClient.tinted()));
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_sequence_9");
        // SPIDER (map 459): BASIL caught in a web ("Oh, thank goodness you're here"); going off without him: "Aren't you
        // forgetting someone?", back a step; the web cut, he comes along ("Lead the way, OMORI!"), talks about spiders as
        // they go, then they get him and he stays behind ("OMORI... Please... help...").
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 9");
        serverCheck(40, "in SPIDER (map 459), standing", player -> com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level())
                && player.onGround() && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 459);
        step(1, () -> WhiteSpaceSceneScreen.speed = 10);
        for (int wait : new int[]{30, 15}) {
            step(wait, () -> {
                // (What MARI says first, waiting at the picnic, if she is along: then BASIL.)
                if (!sceneLineIs("blackspace.omori.black_space_rev.message_250")) {
                    mc.setScreen(null);
                }
            });
        }
        step(15, () -> check("BASIL in the web: \"Oh, thank goodness you're here, OMORI.\"", sceneLineIs("blackspace.omori.black_space_rev.message_250")));
        step(1, () -> {
            mc.player.setYRot(180);
            mc.player.setXRot(5);
        });
        step(10, () -> screenshot("omoritest_bs9_web.png"));
        step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        double[] spiderZ = new double[1];
        serverCheck(1, "off without BASIL", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(459);
            player.connection.teleport(at.blockX(52) + 1, at.y() + 1, at.blockZ(29) + 1, 0, 10);
            spiderZ[0] = at.blockZ(29) + 1;
            return true;
        });
        step(8, () -> check("...\"Aren't you forgetting someone?\"", sceneLineIs("blackspace.omori.black_space_rev.message_269")));
        serverCheck(1, "...back a step", player -> player.getZ() < spiderZ[0] - 1);
        step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        serverCheck(1, "the web cut", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(459);
            player.connection.teleport(at.blockX(53) + 1, at.y() + 1, at.blockZ(25) + 1, 180, 10);
            BlockPos pos = new BlockPos(at.blockX(53), at.y() + 1, at.blockZ(23));
            var state = player.level().getBlockState(pos);
            state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return state.getBlock() instanceof com.omori.omorimod.headspace.HsBlock;
        });
        step(10, () -> check("...\"Phew...\"", sceneLineIs("blackspace.omori.black_space_rev.message_251")));
        serverCheck(1, "...BASIL along", player -> com.omori.omorimod.blackspace.BlackSpace.spiderStage(player) == 1);
        step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        step(10, () -> check("...following OMORI", com.omori.omorimod.client.BlackSpaceClient.following()));
        serverCheck(1, "walking off with him", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(459);
            player.connection.teleport(at.blockX(53) + 1, at.y() + 1, at.blockZ(30) + 1, 0, 10);
            return true;
        });
        step(10, () -> check("...the blocks let OMORI by now", scene() == null));
        step(5, () -> {
            mc.player.setYRot(180);
            mc.player.setXRot(10);
        });
        step(10, () -> screenshot("omoritest_bs9_along.png"));
        // His chatter (hurried): the first two, then one more each time a spider comes onto him (OMORI near each of their
        // places), on him to be seen, the screen darker; all of them on him, he stays behind ("OMORI... Please...
        // help..."), and they eat him (BS_BASIL's frames, se_evilbugs3), the music gone.
        for (String line : new String[]{"254", "256"}) {
            serverCheck(1, "BASIL talks", player -> {
                com.omori.omorimod.blackspace.BlackSpace.hurrySpider(player);
                return true;
            });
            step(8, () -> check("...says " + line, sceneLineIs("blackspace.omori.black_space_rev.message_" + line)));
            step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        }
        var spiderSteps = com.omori.omorimod.blackspace.BlackSpaceSequence.onMap(459).spider().steps();
        String[] afterSpider = {"258", "260"};
        for (int i = 0; i < spiderSteps.size(); i++) {
            int many = i + 1;
            var place = spiderSteps.get(i);
            serverCheck(1, "nothing more said without one more spider", player -> {
                com.omori.omorimod.blackspace.BlackSpace.hurrySpider(player);
                return true;
            });
            step(8, () -> check("...nothing said", scene() == null));
            serverCheck(1, "OMORI at the spiders' place " + place.x() + ", " + place.y(), player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(459);
                player.connection.teleport(at.blockX(place.x()) + 1, at.y() + 1, at.blockZ(place.y()) + 1, 0, 10);
                return true;
            });
            serverCheck(5, "..." + many + " spider(s) on BASIL", player -> com.omori.omorimod.blackspace.BlackSpace.spidersOn(player) == many);
            step(5, () -> check("...seen on him", com.omori.omorimod.client.BlackSpaceClient.spidersSeen() == many));
            step(10, () -> lookAtFollower(mc));
            step(many == 1 ? 100 : 5, () -> screenshot("omoritest_bs9_spiders" + many + ".png"));
            if (i < afterSpider.length) {
                String line = afterSpider[i];
                serverCheck(1, "BASIL talks", player -> {
                    com.omori.omorimod.blackspace.BlackSpace.hurrySpider(player);
                    return true;
                });
                step(8, () -> check("...says " + line, sceneLineIs("blackspace.omori.black_space_rev.message_" + line)));
                step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
            }
        }
        for (String line : new String[]{"263", "264", "266"}) {
            serverCheck(1, "left behind, BASIL says", player -> {
                com.omori.omorimod.blackspace.BlackSpace.hurrySpider(player);
                return true;
            });
            step(8, () -> check("...says " + line, sceneLineIs("blackspace.omori.black_space_rev.message_" + line)));
            serverCheck(1, "...left behind", player -> com.omori.omorimod.blackspace.BlackSpace.spiderStage(player) == 2);
            if (line.equals("263")) {
                serverCheck(1, "OMORI a little way off", player -> {
                    player.connection.teleport(player.getX() + 3, player.getY(), player.getZ() + 3, 0, 10);
                    return true;
                });
            }
            step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
            if (line.equals("263")) {
                // (Looking round: back, then aside.)
                step(1, () -> lookAtFollower(mc));
                step(10, () -> screenshot("omoritest_bs9_looking_1.png"));
                step(8, () -> screenshot("omoritest_bs9_looking_2.png"));
            }
        }
        serverCheck(1, "the spiders eat him", player -> {
            com.omori.omorimod.blackspace.BlackSpace.hurrySpider(player);
            return true;
        });
        serverCheck(2, "...eaten", player -> com.omori.omorimod.blackspace.BlackSpace.spiderStage(player) == 3);
        step(1, () -> lookAtFollower(mc));
        step(19, () -> screenshot("omoritest_bs9_eaten_1.png"));
        step(4, () -> screenshot("omoritest_bs9_eaten_2.png"));
        step(3, () -> screenshot("omoritest_bs9_eaten_3.png"));
        step(40, () -> check("...eaten, gone", com.omori.omorimod.client.BlackSpaceClient.eatenSeen()));
        step(1, () -> check("...no music", com.omori.omorimod.client.BlackSpaceClient.musicGone()));
        step(1, () -> screenshot("omoritest_bs9_gone.png"));
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_sequence_10");
        // SAFE SPOT (map 507): raining; its ponds lie on the pink ground, the trees in them and the lamp standing; MARI?
        // ("Expand your mind, OMORI!") says "Expand!" five times, then her mind expands, more each time she is talked
        // to; the BLACK KEY on the daisy ("A single daisy." once picked up); BASIL's shadow by it, fading away.
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 10");
        serverCheck(40, "in SAFE SPOT (map 507), standing", player -> com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level())
                && player.onGround() && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 507);
        step(10, () -> check("...raining", com.omori.omorimod.client.BlackSpaceClient.raining() == 90));
        commands(1, "gamemode spectator");
        for (int[] view : new int[][]{{78, 80, 180, 10, 3}, {55, 58, 180, 20, 6}, {18, 26, 180, 0, 4}}) {
            serverCheck(1, "looking from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(507);
                player.connection.teleport(at.blockX(view[0]) + 1, at.y() + view[4], at.blockZ(view[1]) + 1, view[2], view[3]);
                return true;
            });
            step(20, () -> screenshot("omoritest_bs10_" + view[0] + "_" + view[1] + ".png"));
        }
        commands(1, "gamemode survival");
        step(1, () -> WhiteSpaceSceneScreen.speed = 10);
        var expanding = com.omori.omorimod.blackspace.BlackSpaceSequence.onMap(507).events().stream().filter(e -> e.name().equals("EV011")).findFirst().orElseThrow();
        String[] expand = {"180", "181", "181", "181", "181", "181", "182", "183", "184", "185"};
        int[] stages = {1, 1, 1, 1, 1, 1, 2, 3, 4, 4};
        for (int i = 0; i < expand.length; i++) {
            String line = expand[i];
            int stage = stages[i];
            serverCheck(1, "MARI? talked to", player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(507);
                player.connection.teleport(at.blockX(18) + 1, at.y() + 1, at.blockZ(16) + 1, 180, 10);
                BlockPos pos = new BlockPos(at.blockX(18), at.y() + 1, at.blockZ(14));
                var state = player.level().getBlockState(pos);
                state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
                return state.getBlock() instanceof com.omori.omorimod.headspace.HsBlock;
            });
            step(8, () -> check("...says " + line, sceneLineIs("blackspace.omori.basils_deathtrap.message_" + line)));
            serverCheck(1, "...at stage " + stage, player -> com.omori.omorimod.blackspace.BlackSpace.stage(player, 507, expanding) == stage);
            step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        }
        step(5, () -> check("...her mind expanded", com.omori.omorimod.client.BlackSpaceClient.stage(507, expanding) == 4));
        step(5, () -> screenshot("omoritest_bs10_mari.png"));
        serverCheck(1, "onto the BLACK KEY", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(507);
            player.connection.teleport(at.blockX(55) + 1, at.y() + 1, at.blockZ(48) + 1, 0, 10);
            return true;
        });
        serverCheck(5, "...picked up", player -> com.omori.omorimod.blackspace.BlackSpace.progress(player).keyFound(9));
        serverCheck(1, "the daisy", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(507);
            player.connection.teleport(at.blockX(55) + 1, at.y() + 1, at.blockZ(50) + 1, 180, 20);
            BlockPos pos = new BlockPos(at.blockX(55), at.y() + 1, at.blockZ(48));
            var state = player.level().getBlockState(pos);
            state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return state.getBlock() instanceof com.omori.omorimod.headspace.HsBlock;
        });
        step(8, () -> check("...\"A single daisy.\"", sceneLineIs("blackspace.omori.bs_basils_shadow.message_46")));
        step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        var shadow = com.omori.omorimod.blackspace.BlackSpaceSequence.onMap(507).events().stream().filter(e -> e.name().equals("NEIGHBORHOOD BASIL")).findFirst().orElseThrow();
        serverCheck(1, "BASIL's shadow", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(507);
            player.connection.teleport(at.blockX(56) + 1, at.y() + 1, at.blockZ(50) + 1, 180, 20);
            BlockPos pos = new BlockPos(at.blockX(56), at.y() + 1, at.blockZ(48));
            var state = player.level().getBlockState(pos);
            state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return state.getBlock() instanceof com.omori.omorimod.headspace.HsBlock;
        });
        step(8, () -> check("...\"I miss you, SUNNY.\"", sceneLineIs("blackspace.omori.bs_basils_shadow.message_8")));
        step(1, () -> screenshot("omoritest_bs10_shadow.png"));
        step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        step(10, () -> check("...fading away", com.omori.omorimod.client.BlackSpaceClient.switched(507, shadow)));
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_sequence_11");
        // MEAT ROOM (map 509): black, the meat (its parallax) showing through its holes; the friends' mannequins, each
        // said to with its name and a blank face (BLANK FACES: nothing said); BASIL's and MARI's faces darker each time.
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 11");
        serverCheck(40, "in MEAT ROOM (map 509), standing", player -> com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level())
                && player.onGround() && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 509);
        step(40, com.omori.omorimod.client.BlackSpaceClient::hush);
        commands(1, "gamemode spectator");
        for (int[] view : new int[][]{{15, 16, 180, 30, 3}, {14, 12, 180, 15, 4}, {15, 6, 0, 20, 4}}) {
            serverCheck(1, "looking from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(509);
                player.connection.teleport(at.blockX(view[0]) + 1, at.y() + view[4], at.blockZ(view[1]) + 1, view[2], view[3]);
                return true;
            });
            step(20, () -> screenshot("omoritest_bs11_" + view[0] + "_" + view[1] + ".png"));
        }
        commands(1, "gamemode survival");
        step(1, () -> WhiteSpaceSceneScreen.speed = 10);
        // (x, y, the line said, its speaker.)
        String[][] mannequins = {{"21", "20", "501", "hero"}, {"7", "20", "502", "kel"}, {"5", "9", "503", "aubrey"},
                {"14", "5", "504", "basil"}, {"14", "5", "505", "basil"}, {"14", "5", "504", "basil"},
                {"23", "9", "500", "mari"}, {"23", "9", "506", "mari"}, {"23", "9", "507", "mari"}, {"23", "9", "500", "mari"}};
        for (String[] m : mannequins) {
            int mx = Integer.parseInt(m[0]), my = Integer.parseInt(m[1]);
            serverCheck(1, "the mannequin at " + mx + ", " + my, player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(509);
                player.connection.teleport(at.blockX(mx) + 1, at.y() + 1, at.blockZ(my + 2) + 1, 180, 10);
                BlockPos pos = new BlockPos(at.blockX(mx), at.y() + 1, at.blockZ(my));
                var state = player.level().getBlockState(pos);
                state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
                return state.getBlock() instanceof com.omori.omorimod.headspace.HsBlock;
            });
            step(8, () -> check("..." + m[3].toUpperCase() + ", a blank face (" + m[2] + ")",
                    sceneLineIs("blackspace.omori.black_space_rev.message_" + m[2])
                            && com.omori.omorimod.client.MariFaces.blackSpace(scene().line()) != null
                            && scene().speaker() != null && scene().speaker().getContents() instanceof TranslatableContents t
                            && t.getKey().equals("blackspace.omori.speaker." + m[3])));
            if (m[2].equals("501") || m[2].equals("507")) {
                step(1, () -> screenshot("omoritest_bs11_face_" + m[2] + ".png"));
            }
            step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        }
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_sequence_12");
        // CONSTRUCTION IN THE LAKE (map 460): BASIL's tower, its decks on scaffolding standing up out of the lake, ladders
        // between them; the ELEVATOR does nothing alone; BASIL at the top ("Ah... OMORI! Is it really you?") comes along,
        // saying nothing more, and gives the key; with him, the ELEVATOR ("Maybe it can take us back home!") takes OMORI
        // back.
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 12");
        serverCheck(40, "in CONSTRUCTION IN THE LAKE (map 460), standing", player -> com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level())
                && player.onGround() && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 460);
        step(40, com.omori.omorimod.client.BlackSpaceClient::hush);
        commands(1, "gamemode spectator");
        for (int[] view : new int[][]{{27, 84, 180, 5, 4}, {27, 80, 180, -30, 3}, {22, 41, 180, 10, 3}, {24, 15, 180, 10, 3}, {2, 45, 270, 15, 45}, {48, 60, 115, 20, 50}, {25, 84, 180, 30, 75}}) {
            serverCheck(1, "looking from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(460);
                player.connection.teleport(at.blockX(view[0]) + 1, floorY(460, view[0], view[1]) - 1 + view[4], at.blockZ(view[1]) + 1, view[2], view[3]);
                return true;
            });
            step(20, () -> screenshot("omoritest_bs12_" + view[0] + "_" + view[1] + ".png"));
        }
        // Its ladders straight up, not stairs: each one's floor where it is drawn, standing on its top row's north side
        // up to the deck over it; the decks whole (none of them made part of a ladder).
        step(1, () -> {
            var m = com.omori.omorimod.headspace.Headspace.map(460);
            int stairs = 0;
            for (int ty = 0; ty < m.height; ty++) for (int tx = 0; tx < m.width; tx++) if (m.kind(tx, ty) == 'r' || m.kind(tx, ty) == 't') stairs++;
            check("CONSTRUCTION IN THE LAKE: no stairs (" + stairs + " tiles)", stairs == 0);
            check("...its ladders: the ground up to the first deck, and on up deck by deck", m.ladderUp(30, 52) && m.level(30, 52) == 0
                    && m.level(30, 51) == 18 && m.ladderUp(23, 41) && m.ladderUp(20, 29) && m.ladderUp(23, 15) && m.ladderX >= 0);
            check("...straight: each ladder's rows its floor, level (" + m.level(30, 76) + ", " + m.level(30, 60) + ", " + m.level(23, 22) + ")",
                    m.level(30, 76) == 0 && m.level(30, 60) == 0 && m.level(23, 22) == m.level(23, 25) && m.level(20, 33) == m.level(20, 37));
            check("...the decks over them whole", m.level(23, 14) == m.level(22, 14) && m.level(23, 12) == m.level(22, 12)
                    && m.level(23, 40) == m.level(22, 40) && m.level(23, 38) == m.level(22, 38) && m.level(20, 28) == m.level(19, 28));
        });
        serverCheck(1, "...climbed (ladder blocks the whole way up)", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(460);
            for (int y = at.y() + 1; y <= at.y() + 36; y++) {
                if (!player.level().getBlockState(new BlockPos(at.blockX(30), y, at.blockZ(52))).is(com.omori.omorimod.headspace.HeadspaceBlocks.LADDER.get())) {
                    return false;
                }
            }
            return true;
        });
        for (int[] view : new int[][]{{25, 60, 225, -20, 4}, {26, 47, 220, 5, 42}, {17, 33, 140, 10, 60}, {19, 20, 225, 15, 72}}) {
            serverCheck(1, "the ladder seen from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(460);
                player.connection.teleport(at.blockX(view[0]) + 1, floorY(460, view[0], view[1]) - 1 + view[4], at.blockZ(view[1]) + 1, view[2], view[3]);
                return true;
            });
            step(20, () -> screenshot("omoritest_bs12_ladder_" + view[0] + "_" + view[1] + ".png"));
        }
        commands(1, "gamemode survival");
        // Up the first one, walking into it: from the ground at its foot to the first deck.
        serverCheck(1, "at the first ladder's foot", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(460);
            player.connection.teleport(at.blockX(30) + 1, floorY(460, 30, 54), at.blockZ(54) + 1, 180, -10);
            return true;
        });
        step(5, () -> mc.options.keyUp.setDown(true));
        step(100, () -> screenshot("omoritest_bs12_climbing.png"));
        // (Up: a step onto the deck, then still; at most 30 s, as long as such a ladder takes.)
        for (int i = 0; i < 60; i++) {
            step(10, () -> {
                if (mc.player.onGround() && mc.player.getY() > floorY(460, 30, 51) - 0.5) {
                    mc.options.keyUp.setDown(false);
                }
            });
        }
        step(1, () -> mc.options.keyUp.setDown(false));
        serverCheck(10, "...up on the first deck", player -> player.onGround() && Math.abs(player.getY() - floorY(460, 30, 51)) < 0.6
                && com.omori.omorimod.headspace.Headspace.tileY(460, player.getZ()) < 52);
        step(1, () -> screenshot("omoritest_bs12_climbed.png"));
        // On across it, as far as it goes: its far edge stops OMORI (not off it into the lake).
        step(1, () -> mc.options.keyUp.setDown(true));
        step(100, () -> mc.options.keyUp.setDown(false));
        serverCheck(20, "...not walked off the deck's far edge", player -> Math.abs(player.getY() - floorY(460, 30, 51)) < 0.6);
        step(1, () -> WhiteSpaceSceneScreen.speed = 10);
        serverCheck(1, "onto the ELEVATOR alone", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(460);
            player.connection.teleport(at.blockX(20) + 1, floorY(460, 20, 38), at.blockZ(38) + 1, 180, 10);
            return true;
        });
        step(10, () -> check("...nothing", scene() == null));
        serverCheck(1, "BASIL at the top", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(460);
            player.connection.teleport(at.blockX(24) + 1, floorY(460, 24, 12), at.blockZ(12) + 1, 180, 10);
            BlockPos pos = new BlockPos(at.blockX(24), floorY(460, 24, 10), at.blockZ(10));
            var state = player.level().getBlockState(pos);
            state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return state.getBlock() instanceof com.omori.omorimod.headspace.HsBlock;
        });
        step(8, () -> check("...\"Ah... OMORI! Is it really you?\"", sceneLineIs("blackspace.omori.black_space_rev.message_290")
                && com.omori.omorimod.client.MariFaces.blackSpace(scene().line()) != null));
        step(1, () -> screenshot("omoritest_bs12_basil.png"));
        serverCheck(20, "...gives the key", player -> com.omori.omorimod.blackspace.BlackSpace.progress(player).keyFound(11));
        step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        step(10, () -> check("...comes along", com.omori.omorimod.client.BlackSpaceClient.following()));
        step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        serverCheck(1, "with him onto the ELEVATOR", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(460);
            player.connection.teleport(at.blockX(20) + 1, floorY(460, 20, 37), at.blockZ(37) + 1, 180, 10);
            return true;
        });
        serverCheck(5, "...on it", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(460);
            player.connection.teleport(at.blockX(20) + 1, floorY(460, 20, 38), at.blockZ(38) + 1, 180, 10);
            return true;
        });
        step(10, () -> check("...\"An elevator? ... Maybe it can take us back home!\"", sceneLineIs("blackspace.omori.black_space_rev.message_295")));
        step(1, () -> screenshot("omoritest_bs12_elevator.png"));
        step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        serverCheck(120, "...back in BLACK SPACE's room", player -> com.omori.omorimod.blackspace.BlackSpace.isIn(player.level()));
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_sequence_13");
        // FISH OUT OF WATER (map 510): pale, its hanging figures; "An empty fish bowl."; the fish on the floor, stepped on,
        // gone; BASIL's shadow ("Back then... I wanted to save what was left."), fading away; once the BLACK KEY is
        // picked up, the bowl gone and MARI lying where the fish was, fading away once touched.
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 13");
        serverCheck(40, "in FISH OUT OF WATER (map 510), standing", player -> com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level())
                && player.onGround() && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 510);
        step(40, com.omori.omorimod.client.BlackSpaceClient::hush);
        var fishMap = com.omori.omorimod.blackspace.BlackSpaceSequence.onMap(510);
        var fish = fishMap.events().stream().filter(e -> e.name().equals("EV002")).findFirst().orElseThrow();
        var shadow510 = fishMap.events().stream().filter(e -> e.name().equals("NEIGHBORHOOD BASIL")).findFirst().orElseThrow();
        commands(1, "gamemode spectator");
        for (int[] view : new int[][]{{34, 36, 180, 10, 3}, {19, 24, 180, 15, 4}}) {
            serverCheck(1, "looking from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(510);
                player.connection.teleport(at.blockX(view[0]) + 1, at.y() + view[4], at.blockZ(view[1]) + 1, view[2], view[3]);
                return true;
            });
            step(20, () -> screenshot("omoritest_bs13_" + view[0] + "_" + view[1] + ".png"));
        }
        commands(1, "gamemode survival");
        step(1, () -> WhiteSpaceSceneScreen.speed = 10);
        // (Used from two tiles south: the bowl, BASIL's shadow; then the bowl again, with the key.)
        String[][] used510 = {{"19", "17", "blackspace.omori.bs_basils_shadow.message_23"}, {"18", "18", "blackspace.omori.bs_basils_shadow.message_15"}};
        for (String[] u : used510) {
            int ux = Integer.parseInt(u[0]), uy = Integer.parseInt(u[1]);
            serverCheck(1, "used " + ux + ", " + uy, player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(510);
                player.connection.teleport(at.blockX(ux) + 1, at.y() + 1, at.blockZ(uy + 2) + 1, 180, 10);
                BlockPos pos = new BlockPos(at.blockX(ux), at.y() + 1, at.blockZ(uy));
                var state = player.level().getBlockState(pos);
                state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
                return state.getBlock() instanceof com.omori.omorimod.headspace.HsBlock;
            });
            step(8, () -> check("...says " + u[2], sceneLineIs(u[2])));
            step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        }
        step(10, () -> check("...BASIL's shadow fading away", com.omori.omorimod.client.BlackSpaceClient.switched(510, shadow510)));
        serverCheck(1, "onto the fish", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(510);
            player.connection.teleport(at.blockX(19) + 1, at.y() + 1, at.blockZ(18) + 1, 180, 10);
            return true;
        });
        step(10, () -> check("...gone", com.omori.omorimod.client.BlackSpaceClient.switched(510, fish)));
        serverCheck(1, "the BLACK KEY", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(510);
            player.connection.teleport(at.blockX(19) + 1, at.y() + 1, at.blockZ(1) + 1, 0, 10);
            return true;
        });
        serverCheck(5, "...picked up", player -> com.omori.omorimod.blackspace.BlackSpace.progress(player).keyFound(12));
        step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        serverCheck(1, "the bowl again", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(510);
            player.connection.teleport(at.blockX(19) + 1, at.y() + 1, at.blockZ(21) + 1, 180, 25);
            BlockPos pos = new BlockPos(at.blockX(19), at.y() + 1, at.blockZ(17));
            var state = player.level().getBlockState(pos);
            state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return true;
        });
        step(8, () -> check("...gone: nothing said", scene() == null));
        step(5, () -> screenshot("omoritest_bs13_mari.png"));
        serverCheck(1, "onto MARI", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(510);
            player.connection.teleport(at.blockX(19) + 1, at.y() + 1, at.blockZ(18) + 1, 180, 10);
            return true;
        });
        step(10, () -> check("...fading away", com.omori.omorimod.client.BlackSpaceClient.usedWithKey(510, fish)));
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_sequence_14");
        // RAFT (map 463): a dark path between reeds to the water; near the stump BASIL pops out ("OMORI... Psst...") and
        // comes along; further on "H-Hey, OMORI... You're acting kind of cold."; the raft: "Do you want to take the raft?",
        // yes: away on it, back to the room.
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 14");
        serverCheck(40, "in RAFT (map 463), standing", player -> com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level())
                && player.onGround() && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 463);
        step(40, com.omori.omorimod.client.BlackSpaceClient::hush);
        commands(1, "gamemode spectator");
        for (int[] view : new int[][]{{10, 85, 180, 5, 3}, {10, 55, 180, 10, 3}, {10, 33, 180, 5, 3}}) {
            serverCheck(1, "looking from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(463);
                player.connection.teleport(at.blockX(view[0]) + 1, at.y() + view[4], at.blockZ(view[1]) + 1, view[2], view[3]);
                return true;
            });
            step(20, () -> screenshot("omoritest_bs14_" + view[0] + "_" + view[1] + ".png"));
        }
        commands(1, "gamemode survival");
        step(1, () -> WhiteSpaceSceneScreen.speed = 10);
        serverCheck(1, "near the stump", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(463);
            player.connection.teleport(at.blockX(10) + 1, at.y() + 1, at.blockZ(53) + 1, 180, 10);
            return true;
        });
        step(8, () -> check("...BASIL: \"OMORI... Psst... OMORI! I'm right here!\"", sceneLineIs("blackspace.omori.black_space_rev.message_320")));
        step(1, () -> screenshot("omoritest_bs14_basil.png"));
        step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        step(10, () -> check("...comes along", com.omori.omorimod.client.BlackSpaceClient.following()));
        serverCheck(1, "the BLACK KEY", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(463);
            player.connection.teleport(at.blockX(10) + 1, at.y() + 1, at.blockZ(51) + 1, 180, 10);
            return true;
        });
        serverCheck(5, "...picked up", player -> com.omori.omorimod.blackspace.BlackSpace.progress(player).keyFound(13));
        step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        serverCheck(1, "up the path with him", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(463);
            player.connection.teleport(at.blockX(10) + 1, at.y() + 1, at.blockZ(33) + 1, 180, 10);
            return true;
        });
        step(8, () -> check("...\"H-Hey, OMORI... You're acting kind of cold.\"", sceneLineIs("blackspace.omori.black_space_rev.message_325")));
        step(1, () -> {
            mc.player.setYRot(0);
            mc.player.setXRot(10);
        });
        step(5, () -> screenshot("omoritest_bs14_along.png"));
        step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        serverCheck(1, "the raft", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(463);
            player.connection.teleport(at.blockX(10) + 1, at.y() + 1, at.blockZ(31) + 1, 180, 10);
            BlockPos pos = new BlockPos(at.blockX(10), at.y() + 1, at.blockZ(29));
            var state = player.level().getBlockState(pos);
            state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return state.getBlock() instanceof com.omori.omorimod.headspace.HsBlock;
        });
        step(10, () -> check("...\"Do you want to take the raft?\"", sceneLineIs("blackspace.omori.black_space_rev.message_326")
                && scene().choices().size() == 2));
        step(1, () -> screenshot("omoritest_bs14_raft.png"));
        step(1, () -> scene().choose(0));
        // Away on it: down RAFT STUMP's river (map 304), watched from its south bank, BASIL's lines on the way; at its
        // far end black, then down it again from the start, BASIL beheaded; black; then the raft coming in to the
        // landing of CONSTRUCTION IN THE LAKE, OMORI left standing there (10, 30), his to walk on.
        serverCheck(60, "...on the raft, down RAFT STUMP's river", player -> com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 304);
        step(20, () -> check("...the ride plays", com.omori.omorimod.client.BlackSpaceScene.running()));
        step(1, () -> filmChecks("the ride"));
        List<String> rideSaid = new ArrayList<>();
        int[] rideShots = {0}, blacks = {com.omori.omorimod.client.BlackSpaceClient.fadesOut};
        boolean[] arrived = {false};
        step(0, () -> blacks[0] = com.omori.omorimod.client.BlackSpaceClient.fadesOut);
        // (Till its arrival is over: as long as it takes, at most 150 s; a picture every 4 s, and each time it goes black.)
        for (int i = 0; i < 300; i++) {
            int n = i;
            step(10, () -> {
                if (arrived[0]) {
                    return;
                }
                boolean black = com.omori.omorimod.client.BlackSpaceClient.fadedOut();
                if (com.omori.omorimod.client.BlackSpaceScene.arriving() && com.omori.omorimod.client.BlackSpaceScene.rideSeenToEnd()) {
                    arrived[0] = true;
                    return;
                }
                Component text = scene() == null ? null : scene().line();
                if (text != null && text.getContents() instanceof TranslatableContents sayingNow) {
                    rideSaid.add(sayingNow.getKey().replace("blackspace.omori.basils_deathtrap.message_", ""));
                    com.omori.omorimod.client.BlackSpaceClient.hush();
                } else if (com.omori.omorimod.client.BlackSpaceScene.running() && !black && n % 8 == 0 && rideShots[0] < 30) {
                    screenshot("omoritest_bs14_ride_" + String.format("%02d", rideShots[0]++)
                            + (com.omori.omorimod.client.BlackSpaceScene.arriving() ? "_arriving" : "") + ".png");
                }
            });
        }
        step(1, () -> check("...BASIL said " + rideSaid, rideSaid.equals(List.of("90", "91", "92"))));
        step(1, () -> check("...black at the river's end, after the second time down it, and at the landing ("
                + (com.omori.omorimod.client.BlackSpaceClient.fadesOut - blacks[0]) + " times)", com.omori.omorimod.client.BlackSpaceClient.fadesOut - blacks[0] == 3));
        step(1, () -> check("...the raft come in to the landing, seen to its end", arrived[0]));
        serverCheck(20, "...OMORI on the landing of CONSTRUCTION IN THE LAKE (10, 30), not taken anywhere else", player ->
                com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 463
                        && !com.omori.omorimod.blackspace.BlackSpace.riding(player)
                        && Math.abs(com.omori.omorimod.headspace.Headspace.tileX(463, player.getX()) - 10.5) < 1
                        && Math.abs(com.omori.omorimod.headspace.Headspace.tileY(463, player.getZ()) - 30.5) < 1);
        step(30, () -> {
            check("...the screen back from the black", com.omori.omorimod.client.BlackSpaceClient.fadeNow() < 0.05F);
            screenshot("omoritest_bs14_landed.png");
        });
        freedAfterFilm("the ride");
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_sequence_15");
        // TWOSIDE (map 512): the red stumps all round and under, dark round the edges; its mirrors, used, break (glass on
        // the floor) and the screen stays darker each one; the shadows standing about, the mannequin.
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 15");
        serverCheck(40, "in TWOSIDE (map 512), standing", player -> com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level())
                && player.onGround() && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 512);
        step(40, com.omori.omorimod.client.BlackSpaceClient::hush);
        var mirrors = com.omori.omorimod.blackspace.BlackSpaceSequence.onMap(512);
        var mirror1 = mirrors.events().stream().filter(e -> e.name().equals("EV001")).findFirst().orElseThrow();
        commands(1, "gamemode spectator");
        for (int[] view : new int[][]{{14, 3, 0, 10, 3}, {14, 18, 180, 5, 3}}) {
            serverCheck(1, "looking from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(512);
                player.connection.teleport(at.blockX(view[0]) + 1, at.y() + view[4], at.blockZ(view[1]) + 1, view[2], view[3]);
                return true;
            });
            step(20, () -> screenshot("omoritest_bs15_" + view[0] + "_" + view[1] + ".png"));
        }
        commands(1, "gamemode survival");
        // All six mirrors broken (MARI, the mannequin, there only then).
        int[][] mirrorTiles = {{2, 10}, {7, 2}, {24, 3}, {26, 13}, {25, 23}, {6, 26}};
        for (int i = 0; i < mirrorTiles.length; i++) {
            int[] m = mirrorTiles[i];
            int broken = i;
            step(1, () -> check("MARI not there with " + broken + " mirror(s) broken", com.omori.omorimod.client.BlackSpaceClient.chaserAt() == null));
            serverCheck(1, "the mirror at " + m[0] + ", " + m[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(512);
                int from = m[1] + 2 < 30 ? m[1] + 2 : m[1] - 2;
                player.connection.teleport(at.blockX(m[0]) + 1, at.y() + 1, at.blockZ(from) + 1, from > m[1] ? 180 : 0, 30);
                BlockPos pos = new BlockPos(at.blockX(m[0]), at.y() + 1, at.blockZ(m[1]));
                var state = player.level().getBlockState(pos);
                state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
                return state.getBlock() instanceof com.omori.omorimod.headspace.HsBlock;
            });
            step(10, () -> check("...broken, the screen darker", com.omori.omorimod.client.BlackSpaceClient.darkened()));
            if (i == 1) {
                step(1, () -> check("...the first one's glass on the floor", com.omori.omorimod.client.BlackSpaceClient.switched(512, mirror1)));
                step(5, () -> screenshot("omoritest_bs15_broken.png"));
            }
        }
        // MARI: still till OMORI comes within 2 tiles, then (a shock) lunging at OMORI, then following, slowly.
        Vec3[] mariAt = new Vec3[1];
        serverCheck(1, "OMORI 4 tiles from MARI", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(512);
            player.connection.teleport(at.blockX(16) + 1, at.y() + 1, at.blockZ(14) + 1, 180, 15);
            return true;
        });
        step(10, () -> {
            mariAt[0] = com.omori.omorimod.client.BlackSpaceClient.chaserAt();
            check("...MARI there now, waiting", mariAt[0] != null && !com.omori.omorimod.client.BlackSpaceClient.chasing());
        });
        step(1, () -> screenshot("omoritest_bs15_mari.png"));
        serverCheck(1, "OMORI 2 tiles from her", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(512);
            player.connection.teleport(at.blockX(16) + 1, at.y() + 1, at.blockZ(12) + 1, 180, 15);
            return true;
        });
        step(15, () -> check("...she lunges at OMORI", com.omori.omorimod.client.BlackSpaceClient.chasing()
                && com.omori.omorimod.client.BlackSpaceClient.chaserAt().distanceTo(mariAt[0]) > 1
                && com.omori.omorimod.client.BlackSpaceClient.chaserAt().distanceTo(mc.player.position()) < 2.5));
        step(1, () -> screenshot("omoritest_bs15_lunged.png"));
        serverCheck(1, "OMORI runs off", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(512);
            player.connection.teleport(at.blockX(16) + 1, at.y() + 1, at.blockZ(20) + 1, 180, 10);
            return true;
        });
        step(1, () -> mariAt[0] = com.omori.omorimod.client.BlackSpaceClient.chaserAt());
        step(60, () -> {
            Vec3 now = com.omori.omorimod.client.BlackSpaceClient.chaserAt();
            check("...she follows, slowly (" + String.format("%.2f", now.z - mariAt[0].z) + " blocks in 3 s)", now.z - mariAt[0].z > 2 && now.z - mariAt[0].z < 4);
        });
        commands(1, "gamemode spectator");
        for (int[] view : new int[][]{{16, 22, 180, 10, 3}, {20, 18, 135, 20, 5}, {12, 14, 225, 30, 6}}) {
            serverCheck(1, "looking at her from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(512);
                player.connection.teleport(at.blockX(view[0]) + 1, at.y() + view[4], at.blockZ(view[1]) + 1, view[2], view[3]);
                return true;
            });
            step(10, () -> screenshot("omoritest_bs15_following_" + view[0] + "_" + view[1] + ".png"));
        }
        commands(1, "gamemode survival");
        serverCheck(1, "the BLACK KEY", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(512);
            player.connection.teleport(at.blockX(14) + 1, at.y() + 1, at.blockZ(14) + 1, 0, 10);
            return true;
        });
        serverCheck(5, "...picked up", player -> com.omori.omorimod.blackspace.BlackSpace.progress(player).keyFound(14));
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_sequence_16");
        // TIME (map 511): the clock all round, dark round the edges; the phone ringing till answered (MOM: "SUNNY...
        // We're moving away."), then its dial tone; BASIL's shadow ("For so long, you kept the truth shut out.").
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 16");
        serverCheck(40, "in TIME (map 511), standing", player -> com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level())
                && player.onGround() && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 511);
        step(40, com.omori.omorimod.client.BlackSpaceClient::hush);
        step(1, () -> check("...the phone ringing", com.omori.omorimod.client.BlackSpaceClient.ringing()));
        commands(1, "gamemode spectator");
        for (int[] view : new int[][]{{20, 24, 180, 10, 3}, {14, 11, 180, 15, 3}}) {
            serverCheck(1, "looking from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(511);
                player.connection.teleport(at.blockX(view[0]) + 1, at.y() + view[4], at.blockZ(view[1]) + 1, view[2], view[3]);
                return true;
            });
            step(20, () -> screenshot("omoritest_bs16_" + view[0] + "_" + view[1] + ".png"));
        }
        commands(1, "gamemode survival");
        step(1, () -> WhiteSpaceSceneScreen.speed = 10);
        // (Used from two tiles south: the phone, again (its dial tone, nothing said), BASIL's shadow.)
        String[][] used511 = {{"14", "7", "blackspace.omori.bs_basils_shadow.message_26"}, {"14", "7", null},
                {"10", "18", "blackspace.omori.bs_basils_shadow.message_18"}};
        for (String[] u : used511) {
            int ux = Integer.parseInt(u[0]), uy = Integer.parseInt(u[1]);
            serverCheck(1, "used " + ux + ", " + uy, player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(511);
                player.connection.teleport(at.blockX(ux) + 1, at.y() + 1, at.blockZ(uy + 2) + 1, 180, 10);
                BlockPos pos = new BlockPos(at.blockX(ux), at.y() + 1, at.blockZ(uy));
                var state = player.level().getBlockState(pos);
                state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
                return state.getBlock() instanceof com.omori.omorimod.headspace.HsBlock;
            });
            step(8, () -> check("...says " + u[2], u[2] == null ? scene() == null : sceneLineIs(u[2])));
            if (u[2] != null && u[2].endsWith("_26")) {
                step(1, () -> screenshot("omoritest_bs16_mom.png"));
            }
            step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
            if (u[2] != null && u[2].endsWith("_26")) {
                step(5, () -> check("...no longer ringing", !com.omori.omorimod.client.BlackSpaceClient.ringing()));
            }
        }
        serverCheck(1, "the BLACK KEY", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(511);
            player.connection.teleport(at.blockX(13) + 1, at.y() + 1, at.blockZ(20) + 1, 0, 10);
            return true;
        });
        serverCheck(5, "...picked up", player -> com.omori.omorimod.blackspace.BlackSpace.progress(player).keyFound(15));
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_sequence_17");
        // INCUBATION CHAMBER (map 506): its wall of flesh standing behind the tanks, the red hands all round; the tanks
        // ("KEL is here.", "MARI is here."), KEL's mannequin (his name, a blank face).
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 17");
        serverCheck(40, "in INCUBATION CHAMBER (map 506), standing", player -> com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level())
                && player.onGround() && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 506);
        step(40, com.omori.omorimod.client.BlackSpaceClient::hush);
        commands(1, "gamemode spectator");
        for (int[] view : new int[][]{{36, 22, 180, -10, 3}, {10, 21, 180, 0, 3}, {14, 22, 140, 15, 4}, {20, 27, 180, 55, 16}, {1, 19, 270, 10, 3}}) {
            serverCheck(1, "looking from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(506);
                player.connection.teleport(at.blockX(view[0]) + 1, at.y() + view[4], at.blockZ(view[1]) + 1, view[2], view[3]);
                return true;
            });
            step(20, () -> screenshot("omoritest_bs17_" + view[0] + "_" + view[1] + ".png"));
        }
        commands(1, "gamemode survival");
        step(1, () -> WhiteSpaceSceneScreen.speed = 10);
        // (Used from two tiles south.)
        String[][] used506 = {{"5", "15", "blackspace.omori.black_space_flavor_text.message_255"},
                {"36", "15", "blackspace.omori.black_space_flavor_text.message_251"}, {"9", "14", "blackspace.omori.black_space_rev.message_502"}};
        for (String[] u : used506) {
            int ux = Integer.parseInt(u[0]), uy = Integer.parseInt(u[1]);
            serverCheck(1, "used " + ux + ", " + uy, player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(506);
                player.connection.teleport(at.blockX(ux) + 1, at.y() + 1, at.blockZ(uy + 2) + 1, 180, 10);
                BlockPos pos = new BlockPos(at.blockX(ux), at.y() + 1, at.blockZ(uy));
                var state = player.level().getBlockState(pos);
                state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
                return state.getBlock() instanceof com.omori.omorimod.headspace.HsBlock;
            });
            step(8, () -> check("...says " + u[2], sceneLineIs(u[2])));
            if (u[2].endsWith("_502")) {
                step(1, () -> screenshot("omoritest_bs17_kel.png"));
            }
            step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        }
        serverCheck(1, "the BLACK KEY", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(506);
            player.connection.teleport(at.blockX(9) + 1, at.y() + 1, at.blockZ(22) + 1, 0, 10);
            return true;
        });
        serverCheck(5, "...picked up", player -> com.omori.omorimod.blackspace.BlackSpace.progress(player).keyFound(16));
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_sequence_18");
        // PLAYGROUND (map 464): the long pink way up to the playground, the static and the big cat over its hedge standing
        // behind it; nothing further on alone; BASIL ("OMORI, you're here!") comes along, talks of his PHOTO ALBUM, sees
        // HERO, then KEL and AUBREY ("W-Wait... What are you guys doing?") and is left there with them.
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 18");
        serverCheck(40, "in PLAYGROUND (map 464), standing", player -> com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level())
                && player.onGround() && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 464);
        step(40, com.omori.omorimod.client.BlackSpaceClient::hush);
        commands(1, "gamemode spectator");
        for (int[] view : new int[][]{{10, 160, 180, 5, 3}, {10, 30, 180, 0, 3}}) {
            serverCheck(1, "looking from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(464);
                player.connection.teleport(at.blockX(view[0]) + 1, at.y() + view[4], at.blockZ(view[1]) + 1, view[2], view[3]);
                return true;
            });
            step(20, () -> screenshot("omoritest_bs18_" + view[0] + "_" + view[1] + ".png"));
        }
        commands(1, "gamemode survival");
        step(1, () -> WhiteSpaceSceneScreen.speed = 10);
        serverCheck(1, "further on alone", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(464);
            player.connection.teleport(at.blockX(10) + 1, at.y() + 1, at.blockZ(87) + 1, 180, 10);
            return true;
        });
        step(10, () -> check("...nothing", scene() == null));
        serverCheck(1, "BASIL", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(464);
            player.connection.teleport(at.blockX(10) + 1, at.y() + 1, at.blockZ(121) + 0.4, 180, 10);
            return true;
        });
        step(10, () -> check("...\"OMORI, you're here!\"", sceneLineIs("blackspace.omori.black_space_rev.message_350")));
        step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        step(10, () -> check("...comes along", com.omori.omorimod.client.BlackSpaceClient.following()));
        // (Up the way with him: his PHOTO ALBUM, HERO.)
        int[][] stops = {{87, 355}, {74, 359}};
        for (int[] stop : stops) {
            serverCheck(1, "up to " + stop[0], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(464);
                player.connection.teleport(at.blockX(10) + 1, at.y() + 1, at.blockZ(stop[0]) + 1, 180, 10);
                return true;
            });
            step(10, () -> check("...says " + stop[1], sceneLineIs("blackspace.omori.black_space_rev.message_" + stop[1])));
            step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        }
        step(10, () -> check("...walking along, as he walks (not taking pictures)", com.omori.omorimod.client.BlackSpaceClient.following()));
        step(1, () -> {
            mc.player.setYRot(0);
            mc.player.setXRot(20);
        });
        step(5, () -> screenshot("omoritest_bs18_basil_walking.png"));
        // At the playground: KEL, AUBREY and HERO there, their backs turned; its scene (KEL's balls, AUBREY's hammer).
        serverCheck(1, "up to the playground", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(464);
            player.connection.teleport(at.blockX(10) + 1, at.y() + 1, at.blockZ(27) + 1, 180, 10);
            return true;
        });
        step(10, () -> screenshot("omoritest_bs18_before.png"));
        serverCheck(1, "on to 24", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(464);
            player.connection.teleport(at.blockX(10) + 1, at.y() + 1, at.blockZ(24) + 1, 180, 10);
            return true;
        });
        step(10, () -> check("...the scene plays", com.omori.omorimod.client.BlackSpaceScene.running()));
        step(1, () -> filmChecks("PLAYGROUND's end"));
        serverCheck(1, "...BASIL in it, not along", player -> !com.omori.omorimod.blackspace.BlackSpace.accompanied(player));
        List<String> sceneSaid = new ArrayList<>();
        int[] sceneShots = {0};
        for (int i = 0; i < 100; i++) {
            step(8, () -> {
                Component text = scene() == null ? null : scene().line();
                if (text != null && text.getContents() instanceof TranslatableContents sayingNow) {
                    sceneSaid.add(sayingNow.getKey().replace("blackspace.omori.black_space_rev.message_", ""));
                    com.omori.omorimod.client.BlackSpaceClient.hush();
                } else if (com.omori.omorimod.client.BlackSpaceScene.running() && sceneShots[0] < 40) {
                    mc.player.setXRot(12);
                    screenshot("omoritest_bs18_scene_" + String.format("%02d", sceneShots[0]++) + ".png");
                }
            });
        }
        step(1, () -> check("...said " + sceneSaid + " in turn", sceneSaid.indexOf("362") >= 0 && sceneSaid.indexOf("364") > sceneSaid.indexOf("362")
                && sceneSaid.indexOf("365") > sceneSaid.indexOf("364")));
        step(1, () -> check("...over: BASIL dead there", com.omori.omorimod.client.BlackSpaceScene.over(464)
                && com.omori.omorimod.client.BlackSpaceScene.shown().contains("Dead Basil") && !com.omori.omorimod.client.BlackSpaceScene.shown().contains("follower")));
        freedAfterFilm("PLAYGROUND's end");
        // (Its hanging bars, swings and slide built as FOREST PLAYGROUND's: not pictures turning to the camera.)
        step(1, () -> {
            var things = com.omori.omorimod.headspace.Headspace.map(464).things;
            check("PLAYGROUND's hanging bars, swings and slide built in 3D", things.stream().anyMatch(com.omori.omorimod.headspace.HsMap.Thing::bars)
                    && things.stream().anyMatch(com.omori.omorimod.headspace.HsMap.Thing::swing) && things.stream().anyMatch(com.omori.omorimod.headspace.HsMap.Thing::slide));
        });
        commands(1, "gamemode spectator");
        for (int[] view : new int[][]{{10, 26, 180, 15, 3}, {14, 21, 90, 15, 3}, {6, 25, 225, 20, 4}, {10, 24, 180, 60, 10},
                {14, 26, 135, 15, 3}, {7, 23, 270, 10, 3}, {3, 23, 200, 10, 3}, {16, 22, 160, 10, 3}}) {
            serverCheck(1, "looking at them from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(464);
                player.connection.teleport(at.blockX(view[0]) + 1, at.y() + view[4], at.blockZ(view[1]) + 1, view[2], view[3]);
                return true;
            });
            step(10, () -> screenshot("omoritest_bs18_after_" + view[0] + "_" + view[1] + ".png"));
        }
        commands(1, "gamemode survival");
        // Then KEL, AUBREY and HERO can be talked to.
        String[][] friends = {{"9", "19", "368"}, {"11", "19", "366"}, {"10", "18", "367"}};
        for (String[] f : friends) {
            int fx = Integer.parseInt(f[0]), fy = Integer.parseInt(f[1]);
            serverCheck(1, "talking to the one at " + fx + ", " + fy, player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(464);
                player.connection.teleport(at.blockX(fx) + 1, at.y() + 1, at.blockZ(fy + 2) + 1, 180, 10);
                BlockPos pos = new BlockPos(at.blockX(fx), at.y() + 1, at.blockZ(fy));
                var state = player.level().getBlockState(pos);
                state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
                return state.getBlock() instanceof com.omori.omorimod.headspace.HsBlock;
            });
            step(8, () -> check("...says " + f[2], sceneLineIs("blackspace.omori.black_space_rev.message_" + f[2])));
            step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        }
        serverCheck(1, "the BLACK KEY", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(464);
            player.connection.teleport(at.blockX(16) + 1, at.y() + 1, at.blockZ(37) + 1, 0, 10);
            return true;
        });
        serverCheck(5, "...picked up", player -> com.omori.omorimod.blackspace.BlackSpace.progress(player).keyFound(17));
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_sequence_19");
        // SNOWY HILL (map 455): snowing; its terraces' cliffs standing, stairs up to the church; a statue ("... You feel
        // as if it is judging you."); the FLOWER CROWN ("It has been preserved by the cold.", taken only if yes); the
        // church's door locked; the RED HANDS where OMORI came in, once the key is held.
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 19");
        serverCheck(40, "in SNOWY HILL (map 455), standing", player -> com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level())
                && player.onGround() && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 455);
        step(40, com.omori.omorimod.client.BlackSpaceClient::hush);
        step(1, () -> check("...snowing", com.omori.omorimod.client.BlackSpaceClient.raining() == 20));
        var crown = com.omori.omorimod.blackspace.BlackSpaceSequence.onMap(455).events().stream().filter(e -> e.name().equals("Crown")).findFirst().orElseThrow();
        commands(1, "gamemode spectator");
        for (int[] view : new int[][]{{18, 75, 180, 0, 3}, {18, 78, 180, -25, 3}, {20, 40, 180, 0, 3}, {19, 18, 180, 5, 3}, {2, 45, 270, 10, 30}, {38, 60, 115, 25, 40}, {20, 79, 180, 35, 60}}) {
            serverCheck(1, "looking from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(455);
                player.connection.teleport(at.blockX(view[0]) + 1, floorY(455, view[0], view[1]) - 1 + view[4], at.blockZ(view[1]) + 1, view[2], view[3]);
                return true;
            });
            step(20, () -> screenshot("omoritest_bs19_" + view[0] + "_" + view[1] + ".png"));
        }
        // Its church, built in 3D: seen from before it, either side, its sides, behind, close under its tower.
        step(1, () -> check("SNOWY HILL's church built in 3D (style 17)", com.omori.omorimod.headspace.Headspace.map(455).things.stream()
                .anyMatch(com.omori.omorimod.headspace.HsMap.Thing::church)));
        for (int[] view : new int[][]{{20, 17, 180, 0, 2}, {15, 15, 230, 5, 3}, {25, 15, 130, 5, 3}, {25, 10, 90, 8, 3}, {14, 10, 270, 8, 3},
                {20, 4, 0, 30, 90}, {20, 15, 180, -25, 2}, {34, 22, 125, 20, 90}}) {
            serverCheck(1, "the church from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(455);
                player.connection.teleport(at.blockX(view[0]) + 1, floorY(455, view[0], view[1]) - 1 + view[4], at.blockZ(view[1]) + 1, view[2], view[3]);
                return true;
            });
            step(20, () -> screenshot("omoritest_bs19_church_" + view[0] + "_" + view[1] + ".png"));
        }
        commands(1, "gamemode survival");
        serverCheck(1, "onto the landing before its doors", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(455);
            player.connection.teleport(at.blockX(20) + 1, floorY(455, 20, 14), at.blockZ(14) + 1, 180, 10);
            return true;
        });
        step(2, () -> mc.options.keyUp.setDown(true));
        step(8, () -> mc.options.keyUp.setDown(false));
        // (Walking on, into its doors: inside the church now, see bs_church.)
        serverCheck(15, "...up its steps and on into its doors: inside the CHURCH OF SOMETHING", player ->
                com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 456);
        serverCheck(1, "(back on the landing, its back to the doors)", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(455);
            player.connection.teleport(at.blockX(20) + 1, floorY(455, 20, 13) + 1, at.blockZ(13) + 1, 0, 10);
            return true;
        });
        serverCheck(15, "...standing on it, half a block up", player -> player.onGround()
                && Math.abs(player.getY() - (floorY(455, 20, 13) + com.omori.omorimod.headspace.HsMap.LANDING_HEIGHT)) < 0.05
                && com.omori.omorimod.headspace.Headspace.tileY(455, player.getZ()) < 14);
        step(1, () -> WhiteSpaceSceneScreen.speed = 10);
        serverCheck(1, "a statue", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(455);
            player.connection.teleport(at.blockX(17) + 1, floorY(455, 17, 72), at.blockZ(72) + 1, 180, 10);
            BlockPos pos = new BlockPos(at.blockX(17), floorY(455, 17, 70), at.blockZ(70));
            var state = player.level().getBlockState(pos);
            state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return state.getBlock() instanceof com.omori.omorimod.headspace.HsBlock;
        });
        step(8, () -> check("...\"A statue of a religious figure.\"", sceneLineIs("blackspace.omori.fa_map_flavor.message_12")));
        step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        // The FLOWER CROWN: no, then yes.
        for (int answer : new int[]{1, 0}) {
            serverCheck(1, "the FLOWER CROWN", player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(455);
                player.connection.teleport(at.blockX(19) + 1, floorY(455, 19, 15), at.blockZ(15) + 1, 180, 10);
                BlockPos pos = new BlockPos(at.blockX(19), floorY(455, 19, 13), at.blockZ(13));
                var state = player.level().getBlockState(pos);
                state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
                return state.getBlock() instanceof com.omori.omorimod.headspace.HsBlock;
            });
            step(8, () -> check("...\"A FLOWER CROWN. It has been preserved by the cold.\"", sceneLineIs("blackspace.omori.black_space_rev.message_190")));
            if (answer == 0) {
                step(1, () -> screenshot("omoritest_bs19_crown.png"));
            }
            step(1, () -> scene().confirm());
            step(8, () -> check("...asked", sceneLineIs("blackspace.omori.black_space_rev.message_189") && scene().choices().size() == 2));
            step(1, () -> scene().choose(answer));
            step(10, () -> check(answer == 0 ? "...yes: taken" : "...no: still there",
                    com.omori.omorimod.client.BlackSpaceClient.switched(455, crown) == (answer == 0)));
            step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        }
        serverCheck(1, "the church's door", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(455);
            player.connection.teleport(at.blockX(19) + 1, floorY(455, 19, 13), at.blockZ(13) + 1, 180, 10);
            BlockPos pos = new BlockPos(at.blockX(19), floorY(455, 19, 12), at.blockZ(12));
            var state = player.level().getBlockState(pos);
            state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return state.getBlock() instanceof com.omori.omorimod.headspace.HsBlock;
        });
        step(8, () -> check("...\"The door is locked.\"", sceneLineIs("blackspace.omori.black_space_flavor_text.message_301")));
        step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        serverCheck(1, "the BLACK KEY", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(455);
            player.connection.teleport(at.blockX(24) + 1, floorY(455, 24, 34), at.blockZ(34) + 1, 0, 10);
            return true;
        });
        serverCheck(5, "...picked up", player -> com.omori.omorimod.blackspace.BlackSpace.progress(player).keyFound(18));
        serverCheck(1, "looking at the RED HANDS", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(455);
            player.connection.teleport(at.blockX(18) + 1, floorY(455, 18, 76), at.blockZ(76) + 1, 180, 35);
            return true;
        });
        step(10, () -> screenshot("omoritest_bs19_hands.png"));
        serverCheck(1, "the RED HANDS where OMORI came in", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(455);
            player.connection.teleport(at.blockX(18) + 1, floorY(455, 18, 73), at.blockZ(73) + 1, 180, 10);
            return true;
        });
        serverCheck(15, "...taken back to BLACK SPACE's room", player -> com.omori.omorimod.blackspace.BlackSpace.isIn(player.level()));
        // Into it again with its key held, on the RED HANDS where OMORI comes in: not taken back till it steps off them.
        commands(20, "blackspace @s sequence 19");
        serverCheck(40, "in again, on the RED HANDS: still there", player -> com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level())
                && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 455);
        serverCheck(1, "off them", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(455);
            player.connection.teleport(at.blockX(18) + 1, floorY(455, 18, 75), at.blockZ(75) + 1, 180, 10);
            return true;
        });
        serverCheck(5, "...back onto them", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(455);
            player.connection.teleport(at.blockX(18) + 1, floorY(455, 18, 73), at.blockZ(73) + 1, 180, 10);
            return true;
        });
        serverCheck(15, "...taken back", player -> com.omori.omorimod.blackspace.BlackSpace.isIn(player.level()));
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_navigation");
        // Each of BLACK SPACE's sequences, in their order: walked (by its tiles: their heights, stairs, ladders, the sides
        // that can't be crossed, what stands solid) from where OMORI comes in to its key (or who gives it, or what it is
        // in) and from there to a way back (the RED HANDS, or its own way out: the ELEVATOR, the raft).
        // (In the world as built: each map laid out, its blocks walked through.)
        var sequences = com.omori.omorimod.blackspace.BlackSpaceSequence.ALL;
        String[][] walkedTo = new String[sequences.size()][];
        serverCheck(1, "(BLACK SPACE's sequences laid out and walked)", player -> {
            var level = player.server.getLevel(com.omori.omorimod.blackspace.BlackSpace.SEQUENCES);
            for (var s : sequences) {
                com.omori.omorimod.headspace.Headspace.ensure(level, s.map());
                boolean[] walked = walkable(level, s);
                boolean in = walked[s.y() * com.omori.omorimod.headspace.Headspace.map(s.map()).width + s.x()];
                boolean key = s.keyIn() != null
                        ? s.events().stream().filter(e -> e.name().equals(s.keyIn())).anyMatch(e -> near(s, walked, e.x(), e.y()))
                        : s.key() != null && near(s, walked, s.key()[0], s.key()[1]);
                // (No RED HANDS nor a way out of its own, CAT DISSECTION: left by STAB, anywhere in it.)
                boolean out = s.hands().isEmpty() && s.events().stream().noneMatch(com.omori.omorimod.blackspace.BlackSpaceSequence.Event::exit)
                        || s.hands().stream().anyMatch(h -> near(s, walked, h[0], h[1]))
                        || s.events().stream().filter(com.omori.omorimod.blackspace.BlackSpaceSequence.Event::exit).anyMatch(e -> near(s, walked, e.x(), e.y()));
                int count = 0;
                for (boolean b : walked) if (b) count++;
                walkedTo[s.index()] = new String[]{in ? "1" : "0", key ? "1" : "0", out ? "1" : "0", String.valueOf(count)};
            }
            return true;
        });
        step(1, () -> {
            int[] order = {448, 445, 265, 505, 454, 451, 458, 508, 459, 507, 509, 460, 510, 463, 512, 511, 506, 464, 455};
            check("BLACK SPACE's sequences in OMORI's order (" + sequences.size() + ")", sequences.size() == order.length
                    && java.util.stream.IntStream.range(0, order.length).allMatch(i -> sequences.get(i).map() == order[i] && sequences.get(i).index() == i));
            for (var s : sequences) {
                String[] r = walkedTo[s.index()];
                String name = "sequence " + (s.index() + 1) + " (map " + s.map() + ", " + (r == null ? "?" : r[3]) + " tiles walked)";
                check(name + ": comes in on ground it can walk from", r != null && r[0].equals("1"));
                check(name + ": its key reached", r != null && r[1].equals("1"));
                check(name + ": a way back reached", r != null && r[2].equals("1"));
            }
        });

        section("bs19_views");
        // SNOWY HILL all over, nothing over the screen: each terrace, its stairs, its cliffs close, from its sides, from
        // over it (to look its pictures over).
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 19");
        serverCheck(40, "in SNOWY HILL (map 455)", player -> com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level())
                && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 455);
        step(40, com.omori.omorimod.client.BlackSpaceClient::hush);
        commands(1, "gamemode spectator");
        step(1, () -> mc.options.hideGui = true);
        for (int[] view : new int[][]{{18, 76, 180, 5, 2}, {28, 75, 180, -5, 2}, {16, 73, 180, -30, 1}, {20, 64, 180, 5, 2}, {12, 63, 150, 0, 2},
                {13, 62, 180, -10, 2}, {16, 55, 180, 0, 2}, {22, 54, 180, -10, 2}, {18, 46, 180, 0, 2}, {18, 44, 180, -10, 2},
                {20, 35, 180, -5, 2}, {20, 33, 180, -20, 2}, {36, 50, 90, 15, 50}, {4, 40, 270, 15, 60}, {20, 79, 180, 35, 60},
                {33, 68, 90, 0, 14}, {6, 58, 270, 5, 25}, {30, 30, 90, 10, 60}, {20, 31, 180, -10, 2}, {16, 71, 180, 10, 3}}) {
            serverCheck(1, "SNOWY HILL from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(455);
                player.connection.teleport(at.blockX(view[0]) + 1, floorY(455, view[0], view[1]) - 1 + view[4], at.blockZ(view[1]) + 1, view[2], view[3]);
                return true;
            });
            step(20, () -> screenshot("omoritest_bs19v_" + view[0] + "_" + view[1] + ".png"));
        }
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_church");
        // SNOWY HILL's church open: walking up into its doors, OMORI is inside the CHURCH OF SOMETHING (map 456), its back
        // wall standing, its pews, its altar and BASIL's SOMETHING; walking out of its doors, back before the church.
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 19");
        serverCheck(40, "(in SNOWY HILL)", player -> com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 455);
        step(20, com.omori.omorimod.client.BlackSpaceClient::hush);
        serverCheck(1, "(before the church's doors, a step back)", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(455);
            player.connection.teleport(at.blockX(20) + 1, floorY(455, 20, 14), at.blockZ(14) + 1, 180, 0);
            return true;
        });
        step(10, () -> { });
        serverCheck(1, "(at the doors, facing them)", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(455);
            player.connection.teleport(at.blockX(20) + 1, floorY(455, 20, 13), at.blockZ(13) + 0.6, 180, 0);
            return true;
        });
        // (The screen fading to black first: Headspace.WAY_FADE_TICKS.)
        step(35, () -> { });
        serverCheck(1, "into the church: inside the CHURCH OF SOMETHING (map 456), still in BLACK SPACE", player -> {
            int map = com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ());
            LOGGER.info("[OMORITEST] church: on map {} at {}", map, player.position());
            return map == 456 && com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level());
        });
        serverCheck(1, "the church's inside: BASIL's SOMETHING at the altar, its pews' scribbles, no RED HANDS", player -> {
            var inside = com.omori.omorimod.blackspace.BlackSpaceSequence.onMap(456);
            return inside != null && inside.hands().isEmpty() && inside.key() == null
                    && inside.events().stream().anyMatch(e -> e.name().equals("Something") && e.talks())
                    && inside.events().stream().filter(e -> e.name().equals("Scribble")).count() > 10;
        });
        step(20, com.omori.omorimod.client.BlackSpaceClient::hush);
        commands(1, "gamemode spectator");
        step(1, () -> mc.options.hideGui = true);
        for (int[] view : new int[][]{{10, 46, 180, 0, 2}, {10, 36, 180, 5, 2}, {10, 26, 180, 0, 2}, {10, 20, 180, -10, 2}, {10, 15, 180, -5, 2}, {10, 11, 180, 0, 2},
                {5, 30, 250, 10, 3}, {15, 30, 110, 10, 3}, {10, 42, 180, 25, 12}, {7, 24, 200, 0, 2}}) {
            serverCheck(1, "the church from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(456);
                player.connection.teleport(at.blockX(view[0]) + 1, floorY(456, view[0], view[1]) - 1 + view[4], at.blockZ(view[1]) + 1, view[2], view[3]);
                return true;
            });
            step(20, () -> screenshot("omoritest_church_" + view[0] + "_" + view[1] + ".png"));
        }
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival");
        serverCheck(1, "(at the church's doors inside, a step in)", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(456);
            player.connection.teleport(at.blockX(10) + 1, floorY(456, 10, 45), at.blockZ(45) + 1, 180, 0);
            return true;
        });
        step(10, () -> { });
        serverCheck(1, "(walking out)", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(456);
            player.connection.teleport(at.blockX(10) + 1, floorY(456, 10, 46), at.blockZ(46) + 1.4, 0, 0);
            return true;
        });
        step(35, () -> { });
        serverCheck(1, "out of the church's doors: before the church again (SNOWY HILL)", player -> {
            int map = com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ());
            LOGGER.info("[OMORITEST] out of the church: on map {} at {}", map, player.position());
            return map == 455;
        });
        commands(1, "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("headspace_decor");
        // The Vast Forest's grass and flowers stand up (two crossed pictures each), walked through; the hand-painted
        // grounds (FOREST PLAYGROUND's) no longer show them flat under them.
        commands(1, "fear @s spiders overcome");
        for (int map : new int[]{92, 152}) {
            commands(1, "class @s omori", "gamemode spectator");
            serverCheck(1, "to map " + map + "'s grass and flowers", player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(map);
                var things = com.omori.omorimod.headspace.Headspace.map(map).things.stream()
                        .filter(com.omori.omorimod.headspace.HsMap.Thing::decor).toList();
                // Where most of them are: the one with the most others within 4 blocks.
                com.omori.omorimod.headspace.HsMap.Thing best = null;
                long most = -1;
                for (var t : things) {
                    long around = things.stream().filter(o -> Math.abs(o.left() - t.left()) < 64 && Math.abs(o.planeZ() - t.planeZ()) < 64).count();
                    if (around > most) {
                        most = around;
                        best = t;
                    }
                }
                LOGGER.info("[OMORITEST] map {}: {} tufts and flowers, {} round the busiest", map, things.size(), most);
                if (best == null) {
                    return false;
                }
                double x = at.blockX(0) + (best.left() + best.w() / 2.0) / 16, z = at.blockZ(0) + best.planeZ() / 16.0;
                int level = com.omori.omorimod.headspace.Headspace.map(map).level(best.left() / 32, best.planeZ() / 32);
                player.teleportTo(player.server.getLevel(com.omori.omorimod.headspace.Headspace.LEVEL), x, at.y() + 2.3 + 2 * level, z + 3.5, 180, 30);
                return things.size() > 10;
            });
            step(100, () -> mc.gui.getChat().clearMessages(false));
            step(10, () -> screenshot("omoritest_decor_" + map + ".png"));
            commands(1, "gamemode survival");
            serverCheck(1, "...walked through: nothing solid where one stands (away from trees)", player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(map);
                var level = player.serverLevel();
                var all = com.omori.omorimod.headspace.Headspace.map(map).things;
                // (Not by a tree: its trunk may reach there.)
                return all.stream().filter(com.omori.omorimod.headspace.HsMap.Thing::decor)
                        .filter(t -> all.stream().noneMatch(o -> !o.decor() && Math.abs(o.left() + o.w() / 2 - t.left() - t.w() / 2) < 48
                                && Math.abs(o.planeZ() - t.planeZ()) < 48))
                        .limit(200).allMatch(t -> {
                            int floor = com.omori.omorimod.headspace.Headspace.map(map).level(t.left() / 32, t.planeZ() / 32);
                            var pos = net.minecraft.core.BlockPos.containing(at.blockX(0) + (t.left() + t.w() / 2.0) / 16,
                                    at.y() + 1 + 2 * floor, at.blockZ(0) + t.planeZ() / 16.0);
                            return !level.getBlockState(pos).is(com.omori.omorimod.headspace.HeadspaceBlocks.TRUNK.get());
                        });
            });
        }
        step(1, () -> check("FOREST PLAYGROUND's hand-painted ground drawn without its flat flowers",
                com.omori.omorimod.client.HeadspaceGrounds.of(com.omori.omorimod.headspace.Headspace.map(92)).getPath().startsWith("headspace_ground/")));
        commands(1, "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(1, "fear @s spiders afraid");

        section("stab_knife");
        // OMORI's STAB seen from all round (its own camera in front of it, its side, a diagonal behind, over it): drawn,
        // the knife hanging in its hand by its side, the blade down; gripped with both hands at its chest, the blade
        // straight back into its middle; driven in.
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        serverCheck(30, "(it stabs itself)", player -> {
            com.omori.omorimod.battle.OmoriDefeat.stab(player);
            return com.omori.omorimod.battle.OmoriDefeat.active(player);
        });
        net.minecraft.world.entity.Entity[] knifeCamera = {null};
        step(1, () -> {
            knifeCamera[0] = mc.getCameraEntity();
            // Where the knife really is, read back from what was drawn (StabKnife), and its laser out of its tip.
            com.omori.omorimod.client.StabKnife.measuring = true;
            com.omori.omorimod.client.StabKnife.laser = true;
        });
        step(5, () -> check("a film: no crosshair, no hotbar, nothing over it", com.omori.omorimod.client.Cinematic.playing()));
        // Each moment held still (its time), seen from all round, measured each time: drawn (in its right hand, the blade
        // down); gripped (between both hands, aimed at its chest, its tip just short of it); driven in; on its knees.
        // (The film: what its player sees, its own camera.)
        String[] cameras = {"film", "front", "side", "under", "diagonal", "top"};
        // {time, grip variant (-1: as it is)}; a variant: {raise, in, knife's size} (DefeatClient.gripForTests).
        float[][] gripVariants = {};
        Object[][] moments = {{"drawn", 60F, -1}, {"grip", 94F, -1}, {"in", 100F, -1}, {"knees", 118F, -1}};
        for (Object[] moment : moments) {
            String name = (String) moment[0];
            float time = (Float) moment[1];
            int variant = (Integer) moment[2];
            step(1, () -> {
                com.omori.omorimod.client.DefeatClient.timeForTests = time;
                com.omori.omorimod.client.DefeatClient.gripForTests = variant < 0 ? null : gripVariants[variant];
            });
            for (String camera : cameras) {
                step(0, () -> com.omori.omorimod.client.CameraFix.cameraOn(switch (camera) {
                    case "film" -> knifeCamera[0];
                    case "front" -> frontCamera();
                    case "side" -> sideCamera();
                    case "under" -> underCamera();
                    case "diagonal" -> diagonalCamera();
                    default -> topCamera();
                }));
                step(2, () -> {
                    screenshot("omoritest_knife_" + name + "_" + camera + ".png");
                    var measured = com.omori.omorimod.client.StabKnife.last;
                    LOGGER.info("[OMORITEST] knife {} {}: {}", name, camera, measured);
                    check("knife " + name + " (" + camera + ") measured", measured != null && Math.abs(measured.t() - time) < 0.01F);
                    if (measured == null) {
                        return;
                    }
                    // Objective: the knife drawn where it was meant to be (its tip within a fifth of a pixel), the middle
                    // of its handle in its hand / between its hands, its blade aimed at its chest.
                    check("knife " + name + " (" + camera + "): drawn as meant (tip " + measured.predicted() + " px off)", measured.predicted() < 0.2F);
                    check("knife " + name + " (" + camera + "): handle's middle " + measured.handleOff() + " px from "
                            + (name.equals("drawn") ? "its fist's" : "between its fists"), measured.handleOff() < 0.2F);
                    // Its edge as a knife's held: gripped, down (as far as its blade lets it: its flat upright); drawn,
                    // hanging, out from its leg.
                    check("knife " + name + " (" + camera + "): its edge " + (name.equals("drawn") ? "out from its leg" : "down")
                            + " (" + measured.edgeOff() + " deg off; " + measured.edgeDown() + " deg from straight down)", measured.edgeOff() < 1);
                    switch (name) {
                        case "drawn" -> check("knife drawn (" + camera + "): in its one hand, hanging " + measured.downAngle() + " deg off straight down",
                                measured.gripped() == 0 && Math.abs(measured.downAngle() - 6.84F) < 0.5F);
                        case "in", "knees" -> {
                            check("knife " + name + " (" + camera + "): aimed at its chest (" + measured.aimError() + " deg off)", measured.aimError() < 0.3F);
                            check("knife " + name + " (" + camera + "): in its chest " + measured.tipDepth() + " px", measured.tipDepth() > 1F && measured.tipDepth() < 3F);
                            check("knife " + name + " (" + camera + "): its fists together (" + measured.handsGap() + " px)", measured.handsGap() < 1.6F);
                        }
                        default -> {
                            check("knife " + name + " (" + camera + "): gripped with both hands", measured.gripped() == 1);
                            check("knife " + name + " (" + camera + "): aimed at its chest (" + measured.aimError() + " deg off)", measured.aimError() < 0.3F);
                            check("knife " + name + " (" + camera + "): its tip just short of its chest (" + measured.tipDepth() + " px)",
                                    measured.tipDepth() < -0.5F && measured.tipDepth() > -1.5F);
                            check("knife " + name + " (" + camera + "): its fists touching (" + measured.handsGap() + " px apart)",
                                    measured.handsGap() > 2.9F && measured.handsGap() < 4.3F);
                        }
                    }
                });
            }
            step(0, () -> com.omori.omorimod.client.CameraFix.cameraOn(knifeCamera[0]));
        }
        step(1, () -> {
            com.omori.omorimod.client.DefeatClient.timeForTests = null;
            com.omori.omorimod.client.DefeatClient.gripForTests = null;
            com.omori.omorimod.client.StabKnife.measuring = false;
            com.omori.omorimod.client.StabKnife.laser = false;
        });
        serverCheck(1, "(over)", player -> {
            com.omori.omorimod.battle.OmoriDefeat.endForTests(player);
            return true;
        });

        section("stab_self");
        // STAB in the OMORI menu (out of combat a while), in TAG's place: its only target OMORI itself. It stabs itself
        // (both hands on the knife, GEN_stab, the music cut), falls on its face, the dark; WHITE SPACE without the
        // arrival, the dark lifts, it gets up, then WHITE SPACE's music. Meanwhile nothing hurts it, nothing goes after
        // it. Its "Mari?" goes back to her picnic at once (her glitch, not a word). In combat: no STAB.
        java.util.Map<String, Long> playedAt = new java.util.HashMap<>();
        List<String> played = new ArrayList<>();
        step(1, () -> net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.client.event.sound.PlaySoundEvent event) -> {
                    if (event.getSound() != null) played.add(event.getSound().getLocation().toString());
                    if (event.getSound() != null && mc.level != null) playedAt.putIfAbsent(event.getSound().getLocation().toString(), mc.level.getGameTime());
                }));
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        serverCheck(20, "(\"Mari?\" following; her picnic's chunk loaded, to see her there)", player -> {
            forcePicnicChunk(player, true);
            return com.omori.omorimod.headspace.MariStory.summonFor(player) != null;
        });
        step(40, () -> mc.setScreen(new com.omori.omorimod.client.OmoriMenuScreen()));
        step(5, () -> {
            check("out of combat: STAB in the menu, in TAG's place", com.omori.omorimod.client.OmoriMenuScreen.stabAvailable());
            // From EQUIP, one to the left.
            mc.screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT, 0, 0);
        });
        step(3, () -> screenshot("omoritest_stab_menu.png"));
        step(1, () -> mc.screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_Z, 0, 0));
        step(3, () -> screenshot("omoritest_stab_target.png"));
        long[] stabbedAt = {-1}, riseAt = {-1};
        step(1, () -> mc.screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_Z, 0, 0));
        serverCheck(3, "OMORI chosen: it stabs itself", player -> {
            stabbedAt[0] = com.omori.omorimod.battle.OmoriDefeat.startedAt(player);
            return com.omori.omorimod.battle.OmoriDefeat.active(player) && stabbedAt[0] >= 0;
        });
        serverCheck(1, "...\"Mari?\" back at her picnic at once", player -> {
            var forest = player.server.getLevel(com.omori.omorimod.headspace.Headspace.LEVEL);
            boolean waits = forest != null && !forest.getEntities(com.omori.omorimod.hangman.ModEntities.MARI.get(),
                    m -> player.getUUID().equals(m.waitingFor())).isEmpty();
            LOGGER.info("[OMORITEST] maris here {}, waiting at her picnic {}", maris(player).size(), waits);
            return maris(player).isEmpty() && waits;
        });
        step(1, () -> check("...its own view: the camera off its head", mc.screen instanceof com.omori.omorimod.client.DefeatScreen));
        net.minecraft.world.entity.monster.Husk[] stabFoe = {null};
        serverCheck(1, "...nothing hurts it, nothing can go after it", player -> {
            float health = player.getHealth();
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().generic(), 5);
            stabFoe[0] = net.minecraft.world.entity.EntityType.HUSK.create(player.serverLevel());
            stabFoe[0].moveTo(player.getX(), player.getY(), player.getZ() + 4, 180, 0);
            stabFoe[0].setPersistenceRequired();
            player.serverLevel().addFreshEntity(stabFoe[0]);
            stabFoe[0].setTarget(player);
            LOGGER.info("[OMORITEST] health {} -> {}, the husk after {}", health, player.getHealth(), stabFoe[0].getTarget());
            return player.getHealth() == health && stabFoe[0].getTarget() == null;
        });
        int[] stabShot = {0}, riseShot = {0};
        // The moments that matter (the knife in its hands, its face on the floor, the dark; getting up, its legs bent).
        int[] stabShots = {95, 101, 118, 136, 165, 245}, riseShots = {50, 66, 88, 104};
        String[] stabNames = {"grip", "stab", "knees", "going_over", "lying", "black"}, riseNames = {"lying", "push", "oneknee", "up"};
        // Seen from where: the cinematic itself ("front"), then these cameras, one a tick.
        java.util.Set<String> stabViews = java.util.Set.of("grip", "stab", "knees", "lying"), riseViews = java.util.Set.of("push", "oneknee", "up");
        boolean[] cutChecked = {false}, riseChecked = {false};
        java.util.ArrayDeque<String> views = new java.util.ArrayDeque<>();
        String[] shooting = {null};
        net.minecraft.world.entity.Entity[] cameraWas = {null};
        for (int i = 0; i < 400; i++) {
            step(1, () -> {
                // Other views, one a tick (each drawn once before its picture), then the cinematic's camera back.
                if (shooting[0] != null) {
                    screenshot(shooting[0]);
                    shooting[0] = null;
                }
                if (!views.isEmpty()) {
                    String view = views.poll();
                    if (cameraWas[0] == null) cameraWas[0] = mc.getCameraEntity();
                    com.omori.omorimod.client.CameraFix.cameraOn(view.endsWith("_top.png") ? topCamera() : sideCamera());
                    shooting[0] = view;
                    return;
                }
                if (cameraWas[0] != null) {
                    com.omori.omorimod.client.CameraFix.cameraOn(cameraWas[0]);
                    cameraWas[0] = null;
                }
                long[] t = {-1, -1};
                withServerPlayer(p -> {
                    long start = com.omori.omorimod.battle.OmoriDefeat.startedAt(p);
                    if (start >= 0 && start != stabbedAt[0] && riseAt[0] < 0) riseAt[0] = start;
                    long now = p.level().getGameTime();
                    t[0] = start >= 0 && start == stabbedAt[0] ? now - start : -1;
                    t[1] = start >= 0 && start == riseAt[0] ? now - start : -1;
                });
                if (t[0] >= 0 && stabShot[0] < stabShots.length && t[0] >= stabShots[stabShot[0]]) {
                    String name = "omoritest_stab_" + stabShot[0] + "_" + stabNames[stabShot[0]];
                    screenshot(name + ".png");
                    if (stabViews.contains(stabNames[stabShot[0]])) {
                        views.add(name + "_side.png");
                        views.add(name + "_top.png");
                    }
                    stabShot[0]++;
                }
                if (t[0] >= com.omori.omorimod.battle.OmoriDefeat.STAB_HIT + 10 && !cutChecked[0]) {
                    cutChecked[0] = true;
                    check("...stabbed: the music cut, the rest muffled", com.omori.omorimod.client.SoundMuffle.musicCut()
                            && com.omori.omorimod.client.SoundMuffle.muffled());
                }
                if (t[1] >= 10 && !riseChecked[0]) {
                    riseChecked[0] = true;
                    check("...in WHITE SPACE: no arrival, getting up (no music yet)", WhiteSpaceClient.inWhiteSpace()
                            && mc.screen instanceof com.omori.omorimod.client.DefeatScreen && WhiteSpaceClient.musicWaits()
                            && !mc.getMusicManager().isPlayingMusic(WhiteSpaceClient.MUSIC));
                }
                if (t[1] >= 0 && riseShot[0] < riseShots.length && t[1] >= riseShots[riseShot[0]]) {
                    String name = "omoritest_rise_" + riseShot[0] + "_" + riseNames[riseShot[0]];
                    screenshot(name + ".png");
                    if (riseViews.contains(riseNames[riseShot[0]])) {
                        views.add(name + "_side.png");
                    }
                    riseShot[0]++;
                }
            });
        }
        serverCheck(1, "up in WHITE SPACE, no longer taken", player -> {
            LOGGER.info("[OMORITEST] after the stab: in {} taken {} rose at {}", player.level().dimension().location(),
                    com.omori.omorimod.battle.OmoriDefeat.active(player), riseAt[0]);
            return WhiteSpace.isIn(player.level()) && !com.omori.omorimod.battle.OmoriDefeat.active(player) && riseAt[0] >= 0;
        });
        step(5, () -> {
            LOGGER.info("[OMORITEST] sounds {}", played.stream().filter(s -> s.startsWith("omori:defeat")).toList());
            check("...GEN_stab was heard", played.contains("omori:defeat.self_stab"));
            // OMORI's STAB animation's own sounds round it: BA_stab 2 ticks before, ft_gross 2 after (80 ms in OMORI).
            Long slash = playedAt.get("omori:defeat.stab_slash"), stab = playedAt.get("omori:defeat.self_stab"), gross = playedAt.get("omori:defeat.stab_gross");
            LOGGER.info("[OMORITEST] STAB sounds at {} {} {}", slash, stab, gross);
            check("...BA_stab just before it, ft_gross just after (2 ticks each, 80 ms in OMORI)", slash != null && stab != null && gross != null
                    && Math.abs(stab - slash - 2) <= 1 && Math.abs(gross - stab - 2) <= 1);
            check("...WHITE SPACE's music now", !WhiteSpaceClient.musicWaits() && mc.getMusicManager().isPlayingMusic(WhiteSpaceClient.MUSIC)
                    && !(mc.screen instanceof WhiteSpaceIntroScreen));
        });
        serverCheck(1, "(out of WHITE SPACE: back where it stabbed itself)", player -> {
            com.omori.omorimod.whitespace.WhiteSpace.leave(player);
            return true;
        });
        serverCheck(20, "...back where it stabbed itself", player -> player.position().distanceTo(new Vec3(1000.5, -60, 1000.5)) < 2);
        serverCheck(1, "in combat: no STAB", player -> {
            stabFoe[0] = net.minecraft.world.entity.EntityType.HUSK.create(player.serverLevel());
            stabFoe[0].moveTo(player.getX(), player.getY(), player.getZ() + 4, 180, 0);
            stabFoe[0].setNoAi(true);
            player.serverLevel().addFreshEntity(stabFoe[0]);
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().mobAttack(stabFoe[0]), 1);
            return !com.omori.omorimod.battle.OmoriDefeat.canStab(player);
        });
        step(5, () -> check("...nor in its menu", !com.omori.omorimod.client.OmoriMenuScreen.stabAvailable()));
        serverCheck(1, "(clean up)", player -> {
            player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, player.getBoundingBox().inflate(16))
                    .forEach(net.minecraft.world.entity.Entity::discard);
            com.omori.omorimod.headspace.MariStory.reset(player);
            forcePicnicChunk(player, false);
            return true;
        });

        section("mari_talk");
        // Talking to "Mari?" by a real right click, in the overworld too; at her picnic she turns to OMORI; with
        // mari.defendAgainst ALL a monster hurting OMORI makes her fight; TOAST, the red hand picks her for LIFE JAM.
        commands(1, "class @s omori", "gamemode survival", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        step(20, () -> WhiteSpaceSceneScreen.speed = 10);
        serverCheck(1, "\"Mari?\" in the overworld", player -> com.omori.omorimod.headspace.MariStory.summonFor(player) != null);
        step(20, () -> faceMari(true));
        step(2, () -> {
            LOGGER.info("[OMORITEST] right click on her: {}", clickMari());
        });
        step(15, () -> check("overworld: right click opens her talk", sceneLineIs("headspace.omori.mari.ask")));
        step(5, () -> screenshot("omoritest_talk_overworld.png"));
        step(1, () -> { if (scene() != null) scene().choose(scene().choices().size() - 1); });
        step(10, () -> check("(NOTHING: closed)", scene() == null));
        commands(1, "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        commands(20, forestTp(92, 30, 30, 1, 180, 10));
        step(60, () -> { });
        serverCheck(1, "(her picnic asked for)", player -> {
            var mari = maris(player).get(0);
            mari.teleportTo(player.getX() + 1, player.getY(), player.getZ() + 1);
            com.omori.omorimod.headspace.MariPicnic.start(player, mari);
            return com.omori.omorimod.headspace.MariPicnic.stage(mari) == com.omori.omorimod.headspace.MariPicnic.Stage.GOING;
        });
        for (int i = 0; i < 40; i++) {
            step(10, () -> faceMari(false));
        }
        serverCheck(1, "(made)", player -> com.omori.omorimod.headspace.MariPicnic.stage(maris(player).get(0))
                == com.omori.omorimod.headspace.MariPicnic.Stage.COMPLETE);
        serverCheck(1, "(OMORI to her side)", player -> {
            var mari = maris(player).get(0);
            var p = picnics(player).get(0);
            // Across from where she faces (the basket): she has to turn round.
            double x = mari.getX() + (p.alongX() ? 0 : 2.2), z = mari.getZ() + (p.alongX() ? 2.2 : 0);
            player.connection.teleport(x, p.getY(), z, 0, 0);
            return true;
        });
        step(5, () -> faceMari(true));
        step(2, () -> LOGGER.info("[OMORITEST] right click at the picnic: {}", clickMari()));
        step(30, () -> check("at her picnic: her talk", sceneLineIs("headspace.omori.mari.ask")));
        serverCheck(1, "...she looks OMORI in the eyes", player -> {
            var mari = maris(player).get(0);
            double want = Math.toDegrees(Math.atan2(-(player.getX() - mari.getX()), player.getZ() - mari.getZ()));
            float off = Math.abs(net.minecraft.util.Mth.wrapDegrees((float) want - mari.getYHeadRot()));
            LOGGER.info("[OMORITEST] head {} body {} want {} pitch {}", mari.getYHeadRot(), mari.yBodyRot, want, mari.getXRot());
            return off < 20 && mari.isPassenger();
        });
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(5, () -> screenshot("omoritest_talk_picnic_eyes_back.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        step(2, () -> screenshot("omoritest_talk_picnic_eyes.png"));
        step(1, () -> { if (scene() != null) scene().choose(scene().choices().size() - 1); });
        step(40, () -> screenshot("omoritest_talk_picnic_after.png"));
        serverCheck(1, "talk over: back to her basket", player -> {
            var mari = maris(player).get(0);
            double want = Math.toDegrees(Math.atan2(-(player.getX() - mari.getX()), player.getZ() - mari.getZ()));
            return Math.abs(net.minecraft.util.Mth.wrapDegrees((float) want - mari.getYHeadRot())) > 45;
        });
        net.minecraft.world.entity.monster.Husk[] brute = {null};
        serverCheck(1, "defendAgainst PLAYERS: a monster hurting OMORI, she stays put", player -> {
            com.omori.omorimod.headspace.MariConfig.DEFEND_AGAINST.set(com.omori.omorimod.headspace.MariConfig.DefendAgainst.PLAYERS);
            brute[0] = net.minecraft.world.entity.EntityType.HUSK.create(player.serverLevel());
            brute[0].moveTo(player.getX() + 2, player.getY(), player.getZ(), 0, 0);
            brute[0].setNoAi(true);
            brute[0].addTag("picnic_husk");
            player.serverLevel().addFreshEntity(brute[0]);
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().mobAttack(brute[0]), 1);
            return !com.omori.omorimod.headspace.MariPicnic.state(maris(player).get(0)).fighting();
        });
        serverCheck(1, "defendAgainst ALL: she fights it", player -> {
            com.omori.omorimod.headspace.MariConfig.DEFEND_AGAINST.set(com.omori.omorimod.headspace.MariConfig.DefendAgainst.ALL);
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().mobAttack(brute[0]), 1);
            return com.omori.omorimod.headspace.MariPicnic.state(maris(player).get(0)).fighting();
        });
        step(100, () -> { });
        serverCheck(1, "...throws at it", player -> {
            var s = com.omori.omorimod.headspace.MariPicnic.state(maris(player).get(0));
            LOGGER.info("[OMORITEST] at the monster: thrown {} its health {}", s.thrown(), brute[0].getHealth());
            return s.thrown() >= 1;
        });
        serverCheck(1, "(it gone; PLAYERS again)", player -> {
            brute[0].discard();
            com.omori.omorimod.headspace.MariConfig.DEFEND_AGAINST.set(com.omori.omorimod.headspace.MariConfig.DefendAgainst.PLAYERS);
            return true;
        });
        step(10, () -> { });
        serverCheck(1, "...the fight over", player -> !com.omori.omorimod.headspace.MariPicnic.state(maris(player).get(0)).fighting());
        serverCheck(1, "(a look at the picnic)", player -> {
            var p = picnics(player).get(0);
            player.connection.teleport(p.getX() + (p.alongX() ? 0 : 6), p.getY() + 3, p.getZ() + (p.alongX() ? 6 : 0), p.alongX() ? 180 : 90, 30);
            return true;
        });
        step(15, () -> screenshot("omoritest_talk_picnic_blanket.png"));
        serverCheck(1, "(TOAST, away from the picnic)", player -> {
            var mari = maris(player).get(0);
            com.omori.omorimod.headspace.MariPicnic.cancel(mari);
            mari.hurt(player.damageSources().generic(), 1000);
            // (Staying where she is, a few blocks in front of OMORI.)
            mari.setOwner(null);
            mari.getNavigation().stop();
            player.connection.teleport(mari.getX() + 4, mari.getY(), mari.getZ(), 90, 0);
            return mari.isToast();
        });
        step(10, () -> faceMari(true));
        toysReady();
        step(1, () -> SkillTargeting.useToy(Toy.LIFE_JAM, true));
        step(5, () -> faceMari(true));
        step(5, () -> check("LIFE JAM: TOAST \"Mari?\" picked", SkillTargeting.targets().stream()
                .anyMatch(e -> e instanceof com.omori.omorimod.headspace.MariEntity)));
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(3, () -> screenshot("omoritest_talk_toast_hand_front.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        step(3, () -> screenshot("omoritest_talk_toast_hand.png"));
        step(1, () -> press(GLFW.GLFW_KEY_ESCAPE));
        step(2, () -> mc.setScreen(null));
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);
        serverCheck(1, "(gone for good, for the next tests)", player -> {
            com.omori.omorimod.headspace.MariStory.reset(player);
            return true;
        });

        section("vast_forest");
        // The Vast Forest past the playground: walked into from its south way, then each map seen from its ground.
        commands(1, "class @s omori", "gamemode survival", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        commands(20, forestTp(92, 24, 42, 1, 0, 10));
        step(1, () -> mc.options.keyUp.setDown(true));
        step(80, () -> mc.options.keyUp.setDown(false));
        serverCheck(1, "south out of the playground: PINWHEEL FOREST (map 95)", player -> {
            LOGGER.info("[OMORITEST] playground south walk ended at {} map {}", player.position(), Headspace.mapAt(player.getX(), player.getZ()));
            for (int z = 134; z <= 142; z++) {
                StringBuilder sb = new StringBuilder();
                for (int x = 4110; x <= 4124; x++) {
                    var s0 = player.level().getBlockState(new BlockPos(x, 0, z));
                    var s = player.level().getBlockState(new BlockPos(x, 1, z));
                    sb.append(s0.isAir() ? "_" : "f").append(s.isAir() ? "." : s.getBlock().getDescriptionId().replace("block.omori.hs_", "").substring(0, 2)).append(" ");
                }
                LOGGER.info("[OMORITEST] z{} {}", z, sb);
            }
            return Headspace.mapAt(player.getX(), player.getZ()) == 95;
        });
        commands(1, "gamemode spectator");
        for (int m : new int[]{95, 96, 97, 98, 99, 100, 101, 102, 103, 104, 105}) {
            commands(1, forestTpWalkable(m));
            step(120, () -> screenshot("omoritest_vf_" + m + ".png"));
        }
        commands(1, forestTpThing(7, 9, 4, 95, 96, 99, 103), "say crop plot");
        step(80, () -> screenshot("omoritest_vf_plot.png"));
        commands(1, forestTpThing(6, 7, 2, 95, 96, 99, 100, 101, 102, 103, 104, 105));
        step(80, () -> screenshot("omoritest_vf_stop.png"));
        commands(1, forestTpThing(9, 6, 3, 105));
        step(80, () -> screenshot("omoritest_vf_stage.png"));
        commands(1, forestTp(96, 10.5F, 73, 5, 180, 25));
        step(80, () -> screenshot("omoritest_vf_mound.png"));
        commands(1, forestTpThing(10, 6, 3, 95, 96, 97, 98, 99, 101, 102, 103, 104, 105));
        step(80, () -> screenshot("omoritest_vf_stand.png"));
        commands(1, forestTp(92, 30, 24, -8, 0, -55));
        step(80, () -> screenshot("omoritest_vf_under.png"));
        commands(1, forestTp(89, 10.5F, 24, 22, 0, 55));
        step(80, () -> screenshot("omoritest_vf_corridor.png"));
        commands(1, forestTp(95, 26, 40, 9, 180, 35));
        step(80, () -> screenshot("omoritest_vf_plot_turned.png"));
        commands(1, forestTp(103, 15.5F, 47, 3, 180, 5));
        step(80, () -> screenshot("omoritest_vf_lamp.png"));
        commands(1, forestTp(92, 23.5F, 24, 3, 180, 15));
        step(80, () -> screenshot("omoritest_vf_tetherball.png"));
        commands(1, forestTp(96, 10.5F, 70, 3, 180, 10));
        step(80, () -> screenshot("omoritest_vf_cave.png"));
        commands(1, forestTp(96, 10.5F, 72, 14, 180, 50));
        step(80, () -> screenshot("omoritest_vf_cave_above.png"));
        commands(1, forestTp(95, 42.5F, 24, 4, 180, 25));
        step(80, () -> screenshot("omoritest_vf_sunflowers.png"));
        commands(1, forestTp(95, 26.5F, 39, 4, 180, 25));
        step(80, () -> screenshot("omoritest_vf_lilies.png"));
        commands(1, forestTp(90, 8, 30, 3, 90, 5));
        step(80, () -> screenshot("omoritest_vf_beach_screen.png"));
        commands(1, forestTp(90, 12, 40, 30, 120, 35));
        step(80, () -> screenshot("omoritest_vf_beach_above.png"));
        commands(1, forestTp(157, 20, 10, 25, -60, 35));
        step(80, () -> screenshot("omoritest_vf_pyrefly_above.png"));
        // The signpost out of the playground: in 3D, and read.
        commands(1, "gamemode survival", forestTpThing(12, 4, 0, 95));
        step(80, () -> screenshot("omoritest_vf_signpost.png"));
        serverCheck(1, "the signpost out of the playground is read", player -> {
            BlockPos found = null;
            for (BlockPos p : BlockPos.betweenClosed(player.blockPosition().offset(-6, -3, -6), player.blockPosition().offset(6, 4, 6))) {
                if (player.level().getBlockState(p).is(com.omori.omorimod.headspace.HeadspaceBlocks.SIGN.get())) { found = p.immutable(); break; }
            }
            LOGGER.info("[OMORITEST] signpost block at {}", found);
            if (found != null) useAt(player, found);
            return found != null;
        });
        step(40, () -> screenshot("omoritest_vf_signpost_read.png"));
        commands(1, "gamemode spectator");
        commands(1, forestTp(103, 20.5F, 24, 3, 180, 10));
        step(80, () -> screenshot("omoritest_vf_sign.png"));
        commands(1, forestTp(99, 13.5F, 19, 3, 180, -15));
        step(80, () -> screenshot("omoritest_vf_pinwheel.png"));
        commands(1, forestTp(96, 10.5F, 67.2F, 1, 180, 0));
        step(80, () -> screenshot("omoritest_vf_cave_in.png"));
        commands(1, forestTp(117, 32, 33, 12, 180, 60));
        step(80, () -> screenshot("omoritest_vf_ladder_pits.png"));
        // The ladder up to KITE KID's pinwheels: climbed once the fear of heights is overcome, both ways.
        commands(1, "gamemode survival", "fear @s heights overcome", forestTp(99, 77.5F, 12.75F, 1, 180, 0));
        step(30, () -> mc.options.keyUp.setDown(true));
        step(300, () -> mc.options.keyUp.setDown(false));
        serverCheck(1, "climbed up the ladder onto KITE KID's island (map 100)", player -> {
            LOGGER.info("[OMORITEST] climb ended at {} map {}", player.position(), Headspace.mapAt(player.getX(), player.getY(), player.getZ()));
            LOGGER.info("[OMORITEST] owns(100,12,48)={} owns(100,12,47)={} cell48={} owns99(77,10)={} level99={}", HsWorld.owns(100, 12, 48), HsWorld.owns(100, 12, 47),
                    Headspace.map(100).cell(12, 48), HsWorld.owns(99, 77, 10), Headspace.map(99).level(77, 10));
            for (int y = 18; y <= 23; y++) {
                StringBuilder sb = new StringBuilder();
                for (int z = 96; z <= 103; z++) {
                    var s = player.level().getBlockState(new BlockPos(4325, y, z));
                    sb.append(s.isAir() ? "." : s.getBlock().getDescriptionId().replace("block.omori.hs_", "").substring(0, 3)).append(" ");
                }
                LOGGER.info("[OMORITEST] y{} z94.. {}", y, sb);
            }
            return Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 100 && player.getY() > 18;
        });
        step(1, () -> screenshot("omoritest_vf_island_top.png"));
        // (Its HEART now: whatever earlier sections left it with.)
        float[] heartUp = {0};
        serverCheck(1, "(its HEART up there)", player -> {
            heartUp[0] = player.getHealth();
            return true;
        });
        commands(1, "tp @s 4325 21 99.5 0 30");
        step(5, () -> mc.options.keyUp.setDown(true));
        step(4, () -> mc.options.keyUp.setDown(false));
        step(300, () -> { });
        serverCheck(1, "...and back down it, unhurt", player -> {
            LOGGER.info("[OMORITEST] climb down ended at {} health {}", player.position(), player.getHealth());
            for (int y = 0; y <= 22; y++) {
                StringBuilder sb = new StringBuilder();
                for (int z = 99; z <= 102; z++) for (int x = 4324; x <= 4325; x++) {
                    var s = player.level().getBlockState(new BlockPos(x, y, z));
                    sb.append(s.isAir() ? "." : s.getBlock().getDescriptionId().replace("block.omori.hs_", "").replace("block.minecraft.", "").substring(0, 3)).append(" ");
                }
                LOGGER.info("[OMORITEST] down y{} {}", y, sb);
            }
            LOGGER.info("[OMORITEST] last damage {}", player.getLastDamageSource());
            return player.getY() < 6 && player.getHealth() >= heartUp[0] - 0.01F;
        });
        commands(1, "fear @s heights afraid", "gamemode spectator", forestTp(99, 77.5F, 16, 6, 180, -40));
        step(80, () -> screenshot("omoritest_vf_island_below.png"));
        commands(1, "gamemode survival");
        commands(1, forestTp(99, 77.5F, 16, 3, 180, -35));
        step(80, () -> screenshot("omoritest_vf_ladder_up.png"));
        commands(1, forestTp(99, 77.5F, 30, 30, 180, 25));
        step(80, () -> screenshot("omoritest_vf_ladder_far.png"));
        commands(1, "gamemode survival");

        section("miss_self");
        // A MISS on an omori player is seen over it in third person too (its numbers stay on the portrait).
        commands(1, "class @s omori", "tp @s 1000.5 -60 1000.5 0 10");
        step(5, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        serverCheck(5, "a MISS on the omori player", player -> {
            Popups.showAround(player, Popup.MISS, 0);
            return true;
        });
        step(4, () -> screenshot("omoritest_miss_self.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));

        section("knife_reference");
        // The same views with a vanilla iron sword held normally, to compare the knife's angle with.
        commands(1, "class @s none", "item replace entity @s hotbar.0 with minecraft:iron_sword",
                "item replace entity @s weapon.offhand with minecraft:apple", "tp @s 1000 -60 1000 0 0");
        step(1, () -> selectSlot(0));
        step(40, () -> {
        });
        lookAround("vanilla_sword");

        // Clean reference: armor stands hold the knife (left) and an iron sword (right) with the same arm pose.
        String arms = "ShowArms:1b,NoGravity:1b,Pose:{RightArm:[-15f,0f,0f]}";
        commands(1, "item replace entity @s weapon.offhand with minecraft:air", "tp @s 1000 -60 1000 0 12",
                "summon minecraft:armor_stand 999.2 -60 1004.5 {Rotation:[180f],HandItems:[{id:\"omori:shiny_knife\",count:1},{}]," + arms + "}",
                "summon minecraft:armor_stand 1000.8 -60 1004.5 {Rotation:[180f],HandItems:[{id:\"minecraft:iron_sword\",count:1},{}]," + arms + "}");
        step(20, () -> mc.gui.getChat().clearMessages(false));
        step(2, () -> screenshot("omoritest_stands_front.png"));
        commands(1, "execute as @e[type=armor_stand,distance=..8] at @s run tp @s ~ ~ ~ 90 0");
        step(10, () -> screenshot("omoritest_stands_side.png"));
        commands(1, "kill @e[type=armor_stand,distance=..8]");
        section("juice");
        // Not omori: JUICE = max health (20); eating gives back hunger points + saturation (golden apple 4 + 9.6).
        commands(1, "class @s none", "item replace entity @s hotbar.0 with minecraft:golden_apple", "juice @s set 2");
        serverCheck(1, "not omori: JUICE max = max health", player -> JuiceUtil.get(player).max() == 20
                && JuiceUtil.get(player).current() == 2);
        step(1, () -> selectSlot(0));
        step(1, () -> mc.options.keyUse.setDown(true));
        step(50, () -> mc.options.keyUse.setDown(false));
        serverCheck(5, "eating a golden apple: JUICE 2 + 14 = 16", player -> JuiceUtil.get(player).current() == 16);
        // Not omori, watching: a DEPRESSED husk hit by the environment shows its JUICE prop, but no health bar.
        commands(1, "tp @s 1000 -60 1000 0 0", "kill @e[type=husk,distance=..40]",
                "summon minecraft:husk 1000.5 -60 1003.5 {NoAI:1b,Rotation:[180f,0f],Tags:[\"watched\"]}");
        commands(5, "emotion @e[tag=watched] depressed", "damage @e[tag=watched,limit=1] 10 minecraft:generic");
        step(4, () -> mc.gui.getChat().clearMessages(false));
        step(1, () -> screenshot("omoritest_juice_prop_not_omori.png"));
        commands(1, "kill @e[type=husk,distance=..40]");

        section("glitch_mobs");
        // The Vast Forest's glitches (OMORI enemy + Minecraft mob): each kind in a row of different seeds, seen from the
        // front and from three quarters; then how they behave (after everyone but "Mari?" and each other; the dust one
        // coming apart; the mole bursting without breaking anything; the ghost floating); then coming out in the Vast
        // Forest where their enemy was.
        String[] difficultyWas = {"normal"};
        serverCheck(1, "(difficulty normal)", player -> {
            difficultyWas[0] = player.server.getWorldData().getDifficulty().getKey();
            return true;
        });
        // (The player out of the pictures, behind the cameras.)
        commands(1, "difficulty normal", "class @s none", "gamemode creative", "time set noon", "weather clear",
                "tp @s 1000.5 -60 994.5 0 0");
        // (One row a kind, in GlitchKind's order.)
        int[][] seeds = {{11, 2024, -7, 90210, 31337, 4}, {5, 77, 1234, -999, 8080, 42}, {3, 18, 600, -42, 7777, 1}, {13, 99, 555, -31, 2222, 7},
                {9, 64, 2048, -5, 4096, 12}, {17, 123, 808, -64, 6060, 15}, {2, 21, 3333, -77, 5150, 8}, {19, 404, 1717, -11, 9090, 23},
                {29, 505, 2525, -13, 3030, 31}, {37, 606, 4141, -17, 7070, 41}, {43, 707, 5353, -19, 1919, 47}, {53, 808, 6464, -23, 2929, 59}};
        com.omori.omorimod.glitch.GlitchKind[] kinds = com.omori.omorimod.glitch.GlitchKind.values();
        for (com.omori.omorimod.glitch.GlitchKind kind : kinds) {
            serverCheck(1, "(a row of " + kind + ")", player -> {
                discardGlitches(player);
                int[] row = seeds[kind.ordinal()];
                for (int i = 0; i < row.length; i++) {
                    spawnGlitch(player.serverLevel(), kind, row[i], 995.5 + i * 2.6, -60, 1006.5, 180, false);
                }
                return true;
            });
            step(30, () -> {
                mc.options.hideGui = true;
                com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(new Vec3(1002, -58.2, 999.5), new Vec3(1002, -59.4, 1006.5)));
            });
            step(2, () -> screenshot("omoritest_glitch_" + kind.id + "_row.png"));
            step(0, () -> com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(new Vec3(1009, -57.8, 1013), new Vec3(1002, -59.4, 1006.5))));
            step(2, () -> screenshot("omoritest_glitch_" + kind.id + "_row_back.png"));
            // Each close: from its front, a little to one side and over it (its hitbox drawn: does it fit it?).
            step(0, () -> mc.getEntityRenderDispatcher().setRenderHitBoxes(true));
            for (int i = 0; i < seeds[kind.ordinal()].length; i++) {
                double x = 995.5 + i * 2.6;
                float side = i % 2 == 0 ? 1.1F : -1.1F;
                // (Further off and higher for the taller ones; the spider, wide, further.)
                step(0, () -> {
                    float tall = com.omori.omorimod.glitch.GlitchEntities.type(kind).getDimensions().height();
                    float away = 2.3F + Math.max(0, tall - 1.2F) * 1.2F + (kind == com.omori.omorimod.glitch.GlitchKind.BUG_BUNNY ? 1.6F : 0);
                    com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(new Vec3(x + side, -60 + tall * 0.8 + 0.5, 1006.5 - away), new Vec3(x, -60 + tall * 0.45, 1006.5)));
                });
                int n = i;
                step(2, () -> screenshot("omoritest_glitch_" + kind.id + "_" + n + ".png"));
            }
            step(0, () -> {
                com.omori.omorimod.client.CameraFix.cameraOn(mc.player);
                mc.getEntityRenderDispatcher().setRenderHitBoxes(false);
                mc.options.hideGui = false;
            });
            serverCheck(1, kind + ": all drawn (none failed to be made)", player ->
                    player.serverLevel().getEntitiesOfClass(com.omori.omorimod.glitch.GlitchMob.class, player.getBoundingBox().inflate(30)).size() == seeds[kind.ordinal()].length);
        }
        // After everyone and everything alive: a cow yes; "Mari?" and another glitch never.
        serverCheck(1, "(a bunny, a spider, a cow and \"Mari?\")", player -> {
            discardGlitches(player);
            var level = player.serverLevel();
            spawnGlitch(level, com.omori.omorimod.glitch.GlitchKind.FOREST_BUNNY, 5, 1000.5, -60, 1008.5, 0, true).addTag("bunny");
            spawnGlitch(level, com.omori.omorimod.glitch.GlitchKind.BUG_BUNNY, 9, 1003.5, -60, 1008.5, 0, true).addTag("spider");
            // ("Mari?" as /mari summon brings her: the only one, next to the player, following it.)
            com.omori.omorimod.headspace.MariStory.summonFor(player);
            return true;
        });
        serverCheck(60, "glitches go after neither \"Mari?\" nor each other", player -> {
            var glitches = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.glitch.GlitchMob.class, player.getBoundingBox().inflate(30));
            var mari = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.headspace.MariEntity.class, player.getBoundingBox().inflate(30));
            LOGGER.info("[OMORITEST] glitch targets: {}; maris {} at {}", glitches.stream().map(g -> g.getType().getDescriptionId() + "->" + g.getTarget()).toList(), mari.size(), mari.stream().map(m -> m.position()).toList());
            return glitches.size() == 2 && mari.size() == 1 && glitches.stream().allMatch(g -> g.getTarget() == null && !g.canAttack(mari.get(0))
                    && glitches.stream().noneMatch(o -> o != g && g.canAttack(o)));
        });
        commands(1, "summon minecraft:cow 1002 -60 1012 {Tags:[\"glitchcow\"]}");
        // (Looked at each tick: it may be killed soon after.)
        boolean[] afterCow = {false};
        for (int t = 0; t < 80; t++) {
            step(1, () -> withServerPlayer(player -> afterCow[0] |= player.serverLevel().getEntitiesOfClass(com.omori.omorimod.glitch.GlitchMob.class,
                    player.getBoundingBox().inflate(30)).stream().anyMatch(g -> g.getTarget() instanceof net.minecraft.world.entity.animal.Cow)));
        }
        serverCheck(1, "a glitch goes after a cow", player -> afterCow[0]);
        commands(1, "kill @e[type=cow,distance=..40]", "gamemode survival", "effect give @s minecraft:resistance 60 4 true");
        serverCheck(40, "and after a player in survival", player -> {
            var glitches = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.glitch.GlitchMob.class, player.getBoundingBox().inflate(30));
            return glitches.stream().anyMatch(g -> g.getTarget() == player);
        });
        commands(1, "gamemode creative", "effect clear @s");
        serverCheck(1, "(\"Mari?\" gone, for good: she won't follow into the Vast Forest)", player -> {
            com.omori.omorimod.headspace.MariStory.reset(player);
            discardGlitches(player);
            return true;
        });
        // A big DUST SLIME? beaten: two to four middling ones.
        serverCheck(1, "(a big dust slime)", player -> {
            var dust = (com.omori.omorimod.glitch.GlitchDustBunny) spawnGlitch(player.serverLevel(), com.omori.omorimod.glitch.GlitchKind.DUST_BUNNY, 3, 1000.5, -60, 1007.5, 180, false);
            dust.setSize(3, true);
            return dust.getBbWidth() > 1.4F;
        });
        serverCheck(1, "(beaten)", player -> {
            player.serverLevel().getEntitiesOfClass(com.omori.omorimod.glitch.GlitchDustBunny.class, player.getBoundingBox().inflate(30)).forEach(
                    net.minecraft.world.entity.LivingEntity::kill);
            return true;
        });
        serverCheck(30, "a beaten big dust slime comes apart in 2 to 4 middling ones", player -> {
            var dust = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.glitch.GlitchDustBunny.class, player.getBoundingBox().inflate(30));
            LOGGER.info("[OMORITEST] dust after: {}", dust.stream().map(d -> d.size() + (d.isAlive() ? "" : " dead")).toList());
            return dust.size() >= 2 && dust.size() <= 4 && dust.stream().allMatch(d -> d.size() == 2 && d.isAlive());
        });
        // The LOST SPROUT CREEPER? next to a husk: swells, bursts; the husk hurt, the ground whole, the mole gone.
        serverCheck(1, "(a mole and a husk)", player -> {
            discardGlitches(player);
            var huskThere = net.minecraft.world.entity.EntityType.HUSK.create(player.serverLevel());
            huskThere.moveTo(1000.5, -60, 1009.5, 180, 0);
            huskThere.setNoAi(true);
            huskThere.addTag("glitchhusk");
            player.serverLevel().addFreshEntity(huskThere);
            spawnGlitch(player.serverLevel(), com.omori.omorimod.glitch.GlitchKind.SPROUT_MOLE, 11, 1000.5, -60, 1007.5, 0, true);
            return true;
        });
        step(20, () -> {
            mc.options.hideGui = true;
            com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(new Vec3(1004, -58, 1004), new Vec3(1000.5, -59.2, 1008.5)));
        });
        step(2, () -> screenshot("omoritest_glitch_mole_swelling.png"));
        serverCheck(80, "the mole burst: the husk hurt, nothing of the ground broken, the mole gone", player -> {
            var level = player.serverLevel();
            var husks = level.getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, player.getBoundingBox().inflate(30));
            boolean moleGone = level.getEntitiesOfClass(com.omori.omorimod.glitch.GlitchSproutMole.class, player.getBoundingBox().inflate(30)).isEmpty();
            boolean ground = !level.getBlockState(new BlockPos(1000, -61, 1008)).isAir() && !level.getBlockState(new BlockPos(1000, -61, 1007)).isAir();
            LOGGER.info("[OMORITEST] burst: mole gone {}, husk {}, ground {}", moleGone, husks.stream().map(h -> h.getHealth()).toList(), ground);
            return moleGone && ground && husks.size() == 1 && husks.get(0).getHealth() < husks.get(0).getMaxHealth();
        });
        step(0, () -> {
            com.omori.omorimod.client.CameraFix.cameraOn(mc.player);
            mc.options.hideGui = false;
        });
        commands(1, "kill @e[type=husk,distance=..40]");
        // The GHOST VEX? floats.
        serverCheck(1, "(a ghost)", player -> {
            spawnGlitch(player.serverLevel(), com.omori.omorimod.glitch.GlitchKind.GHOST_BUNNY, 2, 1000.5, -58, 1008.5, 180, true);
            return true;
        });
        serverCheck(60, "the ghost floats (no falling)", player -> {
            var ghosts = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.glitch.GlitchGhostBunny.class, player.getBoundingBox().inflate(30));
            LOGGER.info("[OMORITEST] ghost at {}", ghosts.stream().map(g -> g.position()).toList());
            // (Through floors as a vex, a little: never falling through.)
            return ghosts.size() == 1 && ghosts.get(0).isNoGravity() && ghosts.get(0).getY() > -61.5;
        });
        serverCheck(1, "(gone)", player -> {
            discardGlitches(player);
            return true;
        });
        // From afar: the POTTED BOGGED?'s arrows, the SQUIZZWITCH?'s spells, the WATERMELON SHULKER?'s bullets, the SHADY
        // PILLAGER?'s bolts, each at a husk 10 blocks off in its own lane.
        com.omori.omorimod.glitch.GlitchKind[] shooters = {com.omori.omorimod.glitch.GlitchKind.POTTED_PLANT, com.omori.omorimod.glitch.GlitchKind.SQUIZZARD,
                com.omori.omorimod.glitch.GlitchKind.WATERMELON_MIMIC, com.omori.omorimod.glitch.GlitchKind.SHADY_MOLE};
        serverCheck(1, "(shooters, and a husk each)", player -> {
            var level = player.serverLevel();
            for (int i = 0; i < shooters.length; i++) {
                double x = 990.5 + i * 9;
                spawnGlitch(level, shooters[i], 7 + i, x, -60, 1006.5, 0, true);
                var target = net.minecraft.world.entity.EntityType.HUSK.create(level);
                target.moveTo(x, -60, 1016.5, 180, 0);
                target.setNoAi(true);
                target.addTag("glitchtarget" + i);
                level.addFreshEntity(target);
            }
            return true;
        });
        step(30, () -> {
            mc.options.hideGui = true;
            com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(new Vec3(1012, -57.5, 1011.5), new Vec3(1001, -59.2, 1011.5)));
        });
        step(30, () -> screenshot("omoritest_glitch_shooting.png"));
        serverCheck(160, "the shooters hurt their husks from afar", player -> {
            boolean ok = true;
            for (int i = 0; i < shooters.length; i++) {
                int lane = i;
                var targets = player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, player.getBoundingBox().inflate(60),
                        h -> h.getTags().contains("glitchtarget" + lane));
                LOGGER.info("[OMORITEST] {}'s husk: {}", shooters[i], targets.isEmpty() ? "dead" : targets.get(0).getHealth() + "/" + targets.get(0).getMaxHealth());
                ok &= targets.isEmpty() || targets.get(0).getHealth() < targets.get(0).getMaxHealth();
            }
            return ok;
        });
        step(0, () -> {
            com.omori.omorimod.client.CameraFix.cameraOn(mc.player);
            mc.options.hideGui = false;
        });
        commands(1, "kill @e[type=husk,distance=..60]");
        serverCheck(1, "the WATERMELON SHULKER?, shut, takes a quarter of a hit; the ENDERRABBIT? is never hit by arrows", player -> {
            discardGlitches(player);
            var level = player.serverLevel();
            var mimic = spawnGlitch(level, com.omori.omorimod.glitch.GlitchKind.WATERMELON_MIMIC, 37, 1000.5, -60, 1008.5, 180, false);
            mimic.setOmoriLevel(35);
            float mimicHad = mimic.getHealth();
            mimic.hurt(level.damageSources().playerAttack(player), 8);
            float shell = mimicHad - mimic.getHealth();
            var rabbit = spawnGlitch(level, com.omori.omorimod.glitch.GlitchKind.RABBIT, 53, 1003.5, -60, 1008.5, 180, false);
            rabbit.setOmoriLevel(45);
            boolean arrowHit = rabbit.hurt(level.damageSources().arrow(new net.minecraft.world.entity.projectile.Arrow(
                    net.minecraft.world.entity.EntityType.ARROW, level), player), 5);
            LOGGER.info("[OMORITEST] shut mimic took {} of 8; rabbit hit by an arrow: {} ({} / {})", shell, arrowHit, rabbit.getHealth(), rabbit.getMaxHealth());
            discardGlitches(player);
            return Math.abs(shell - 2) < 0.01F && !arrowHit && rabbit.getHealth() == rabbit.getMaxHealth();
        });
        // Each an enemy for an OMORI of its level (OMORI's stats table): as much HEART as that OMORI's hits take, hits that
        // take its share of that OMORI's HEART after its DEFENSE.
        serverCheck(1, "each kind's stats at its levels (logged), from OMORI's table", player -> {
            boolean ok = true;
            for (com.omori.omorimod.glitch.GlitchKind kind : kinds) {
                for (int level : new int[]{kind.fewestLevel, kind.mostLevel}) {
                    var glitch = com.omori.omorimod.glitch.GlitchEntities.type(kind).create(player.serverLevel());
                    if (glitch instanceof com.omori.omorimod.glitch.GlitchDustBunny dust) {
                        dust.setSize(3, true);
                    }
                    glitch.setOmoriLevel(level);
                    var stats = com.omori.omorimod.stats.OmoriStats.forLevel(level);
                    float hit = com.omori.omorimod.glitch.GlitchMob.omoriHit(stats);
                    LOGGER.info("[OMORITEST] {} level {}: HEART {} ({} hits of OMORI's {}), its hit takes {} from a NEUTRAL OMORI of its level (OMORI: HEART {}, DEFENSE {})",
                            kind, level, glitch.getMaxHealth(), kind.hits, hit, glitch.omoriDamage(), stats.heart(), stats.defense());
                    ok &= glitch.getMaxHealth() == Math.max(1, Math.round(kind.hits * hit));
                }
            }
            return ok;
        });
        // A real hit, OMORI at level 5 and a FOREST RABBIT? of level 5 (both NEUTRAL): about 8% of OMORI's HEART (+-20%).
        float[] hurtBy = {0, 0};
        commands(2, "class @s omori");
        serverCheck(1, "(OMORI level 5, NEUTRAL, full HEART; a bunny of level 5)", player -> {
            com.omori.omorimod.exp.OmoriExp.setLevelAndSync(player, 5);
            com.omori.omorimod.emotion.EmotionUtil.forceAndSync(player, com.omori.omorimod.emotion.Emotion.NEUTRAL);
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            player.removeAllEffects();
            player.setHealth(player.getMaxHealth());
            hurtBy[0] = player.getHealth();
            var bunny = spawnGlitch(player.serverLevel(), com.omori.omorimod.glitch.GlitchKind.FOREST_BUNNY, 5, player.getX() + 1.5, player.getY(), player.getZ(), 90, true);
            bunny.setOmoriLevel(5);
            bunny.setData(com.omori.omorimod.ModAttachments.EMOTION, com.omori.omorimod.emotion.Emotion.NEUTRAL);
            return player.getMaxHealth() == com.omori.omorimod.stats.OmoriStats.forLevel(5).heart();
        });
        for (int t = 0; t < 100; t++) {
            step(1, () -> withServerPlayer(player -> {
                if (hurtBy[1] == 0 && player.getHealth() < hurtBy[0]) {
                    hurtBy[1] = hurtBy[0] - player.getHealth();
                }
            }));
        }
        serverCheck(1, "a level 5 bunny's hit takes about 8% of a level 5 OMORI's HEART", player -> {
            float share = hurtBy[1] / player.getMaxHealth();
            LOGGER.info("[OMORITEST] the bunny's first hit: {} of {} HEART ({}%)", hurtBy[1], player.getMaxHealth(), share * 100);
            return share > 0.08F * 0.75F && share < 0.08F * 1.25F;
        });
        // Beaten by OMORI: CLAMS (half its HEART, as any foe) and its enemy's EXP and CLAMS (a NEUTRAL FOREST BUNNY: 16, 4).
        int[] had = {0, 0};
        serverCheck(1, "beaten by OMORI, a NEUTRAL bunny gives FOREST BUNNY's 16 EXP and 4 CLAMS more", player -> {
            discardGlitches(player);
            var bunny = spawnGlitch(player.serverLevel(), com.omori.omorimod.glitch.GlitchKind.FOREST_BUNNY, 5, player.getX() + 2, player.getY(), player.getZ(), 90, false);
            bunny.setOmoriLevel(5);
            bunny.setData(com.omori.omorimod.ModAttachments.EMOTION, com.omori.omorimod.emotion.Emotion.NEUTRAL);
            int exp = com.omori.omorimod.exp.OmoriExp.getTotal(player), clamsHad = com.omori.omorimod.clams.ClamsUtil.get(player);
            bunny.hurt(player.damageSources().playerAttack(player), 1000);
            int gotExp = com.omori.omorimod.exp.OmoriExp.getTotal(player) - exp, gotClams = com.omori.omorimod.clams.ClamsUtil.get(player) - clamsHad;
            LOGGER.info("[OMORITEST] bunny beaten: {} EXP, {} CLAMS (its HEART {})", gotExp, gotClams, bunny.getMaxHealth());
            return gotExp == 16 && gotClams == Math.round(bunny.getMaxHealth() / 2) + 4;
        });
        // A big DUST SLIME? (NEUTRAL): a third of DUST BUNNY's (12 EXP, 5/3 CLAMS); a middling one a ninth (4 EXP).
        serverCheck(1, "a big dust slime gives a third of DUST BUNNY's EXP, a middling one a ninth", player -> {
            discardGlitches(player);
            int[] gotExp = new int[2];
            int bigClams = 0;
            for (int size = 3; size >= 2; size--) {
                var dust = (com.omori.omorimod.glitch.GlitchDustBunny) spawnGlitch(player.serverLevel(), com.omori.omorimod.glitch.GlitchKind.DUST_BUNNY, 3,
                        player.getX() + 2, player.getY(), player.getZ(), 90, false);
                dust.setSize(size, true);
                dust.setOmoriLevel(6);
                dust.setData(com.omori.omorimod.ModAttachments.EMOTION, com.omori.omorimod.emotion.Emotion.NEUTRAL);
                int exp = com.omori.omorimod.exp.OmoriExp.getTotal(player), clamsHad = com.omori.omorimod.clams.ClamsUtil.get(player);
                dust.hurt(player.damageSources().playerAttack(player), 1000);
                gotExp[3 - size] = com.omori.omorimod.exp.OmoriExp.getTotal(player) - exp;
                if (size == 3) {
                    bigClams = com.omori.omorimod.clams.ClamsUtil.get(player) - clamsHad - Math.round(dust.getMaxHealth() / 2);
                }
                discardGlitches(player);
            }
            LOGGER.info("[OMORITEST] dust slimes beaten: big {} EXP (+{} CLAMS), middling {} EXP", gotExp[0], bigClams, gotExp[1]);
            return gotExp[0] == 12 && gotExp[1] == 4 && (bigClams == 1 || bigClams == 2);
        });
        serverCheck(1, "PYREFLY FOREST's moles are of its level, and give its stronger moles' EXP", player -> {
            var random = player.getRandom();
            boolean levels = true;
            for (int i = 0; i < 20; i++) {
                int level = com.omori.omorimod.glitch.GlitchSpawner.levelAt(com.omori.omorimod.glitch.GlitchKind.SPROUT_MOLE, 156, random);
                levels &= level >= 11 && level <= 16;
            }
            return levels && com.omori.omorimod.glitch.GlitchKind.SPROUT_MOLE.gives(com.omori.omorimod.emotion.Emotion.NEUTRAL, 12)[0] == 210
                    && com.omori.omorimod.glitch.GlitchKind.SPROUT_MOLE.gives(com.omori.omorimod.emotion.Emotion.ANGRY, 2)[0] == 27;
        });
        commands(1, "class @s none");
        serverCheck(1, "(OMORI no more)", player -> {
            discardGlitches(player);
            player.setHealth(player.getMaxHealth());
            return true;
        });
        // Where they come: in PINWHEEL FOREST (map 99) bunnies and moles; never at the playground.
        commands(1, "gamemode survival", "effect give @s minecraft:resistance 120 4 true",
                "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        commands(40, forestTpWalkable(99));
        // For now none come by themselves.
        serverCheck(300, "none come by themselves (for now)", player ->
                player.serverLevel().getEntitiesOfClass(com.omori.omorimod.glitch.GlitchMob.class, player.getBoundingBox().inflate(64)).isEmpty());
        // By segment: none at the stump (89), the playground (92), the beach (90), the long ladder (117), PYREFLY FOREST's way
        // in (152); each other segment its own.
        serverCheck(1, "nothing comes at the stump, the playground, the beach, the long ladder, PYREFLY's way in; each segment its own", player -> {
            java.util.function.IntFunction<java.util.List<com.omori.omorimod.glitch.GlitchKind>> at =
                    map -> java.util.Arrays.asList(com.omori.omorimod.glitch.GlitchSpawner.at(map));
            for (int map : new int[]{89, 92, 90, 117, 152, 95, 96, 98, 99, 102, 103, 156, 161, 349}) {
                LOGGER.info("[OMORITEST] glitches at map {} ({}): {}", map, com.omori.omorimod.headspace.ForestSegments.of(map), at.apply(map));
            }
            return java.util.stream.IntStream.of(89, 92, 90, 117, 152).allMatch(map -> at.apply(map).isEmpty())
                    && at.apply(95).equals(java.util.List.of(com.omori.omorimod.glitch.GlitchKind.SPROUT_MOLE))
                    && at.apply(98).contains(com.omori.omorimod.glitch.GlitchKind.DUST_BUNNY)
                    && at.apply(99).containsAll(java.util.List.of(com.omori.omorimod.glitch.GlitchKind.FOREST_BUNNY, com.omori.omorimod.glitch.GlitchKind.SPROUT_MOLE))
                    && at.apply(156).contains(com.omori.omorimod.glitch.GlitchKind.BUG_BUNNY)
                    && at.apply(349).equals(java.util.List.of(com.omori.omorimod.glitch.GlitchKind.GHOST_BUNNY));
        });
        serverCheck(1, "glitches come out round a player in PINWHEEL FOREST, of its own", player -> {
            java.util.List<com.omori.omorimod.glitch.GlitchMob> made = new java.util.ArrayList<>();
            for (int i = 0; i < 12; i++) {
                var glitch = com.omori.omorimod.glitch.GlitchSpawner.spawnNear(player.serverLevel(), player, player.getRandom());
                if (glitch != null) {
                    made.add(glitch);
                }
            }
            LOGGER.info("[OMORITEST] came: {} (\"Mari?\" here: {})", made.stream().map(g -> g.kind() + " map " + Headspace.mapAt(g.getX(), g.getY(), g.getZ()) + " at " + g.blockPosition()).toList(),
                    player.serverLevel().getEntitiesOfClass(com.omori.omorimod.headspace.MariEntity.class, player.getBoundingBox().inflate(64)).size());
            return made.size() >= 6 && made.stream().allMatch(g -> java.util.Arrays.asList(com.omori.omorimod.glitch.GlitchSpawner.at(
                    Headspace.mapAt(g.getX(), g.getY(), g.getZ()))).contains(g.kind()));
        });
        serverCheck(1, "(three in sight)", player -> {
            discardGlitches(player);
            Vec3 ahead = Vec3.directionFromRotation(0, player.getYRot());
            com.omori.omorimod.glitch.GlitchKind[] shown = {com.omori.omorimod.glitch.GlitchKind.FOREST_BUNNY, com.omori.omorimod.glitch.GlitchKind.SPROUT_MOLE,
                    com.omori.omorimod.glitch.GlitchKind.FOREST_BUNNY};
            for (int i = 0; i < 3; i++) {
                Vec3 at = player.position().add(ahead.scale(5 + i)).add(ahead.z * (i - 1) * 2.5, 0, -ahead.x * (i - 1) * 2.5);
                var glitch = com.omori.omorimod.glitch.GlitchSpawner.spawn(player.serverLevel(), shown[i], at.x, player.getBlockY(), at.z, 0, player.getRandom());
                if (glitch != null) {
                    glitch.setNoAi(true);
                    glitch.setYRot(player.getYRot() + 180);
                    glitch.setYBodyRot(player.getYRot() + 180);
                    glitch.setYHeadRot(player.getYRot() + 180);
                }
            }
            return true;
        });
        step(30, () -> mc.options.hideGui = true);
        step(2, () -> screenshot("omoritest_glitch_in_the_forest.png"));
        step(1, () -> mc.options.hideGui = false);
        serverCheck(1, "(all glitches gone, the difficulty as it was)", player -> {
            discardGlitches(player);
            player.server.setDifficulty(net.minecraft.world.Difficulty.byName(difficultyWas[0]), true);
            return true;
        });
        commands(1, "effect clear @s", "gamemode creative", "tp @s 1000 -60 1000 0 0");

        section("something_mobs");
        // OMORI's SOMETHINGS, as in OMORI: each drawn (a row of them, then each close); their skills (SOMETHING's ENGULF
        // takes 30% of the most HEART; CINDI hits; SALLI's DODGE makes the next hit miss; the fear of spiders brings BABY
        // SPIDERS); a fear beaten by OMORI gives 10000 EXP and 1000 CLAMS more; the glitches' eggs, half and half.
        String[] somethingDifficulty = {"normal"};
        serverCheck(1, "(difficulty normal)", player -> {
            somethingDifficulty[0] = player.server.getWorldData().getDifficulty().getKey();
            return true;
        });
        commands(1, "difficulty normal", "class @s none", "gamemode creative", "time set noon", "weather clear",
                "execute in minecraft:overworld run tp @s 1000.5 -60 990.5 0 0");
        com.omori.omorimod.something.SomethingKind[] somethings = com.omori.omorimod.something.SomethingKind.values();
        serverCheck(1, "(every SOMETHING in a row)", player -> {
            double x = 984;
            for (com.omori.omorimod.something.SomethingKind kind : somethings) {
                var type = com.omori.omorimod.something.SomethingEntities.type(kind);
                double w = type.getDimensions().width();
                x += w / 2 + 0.6;
                var mob = type.create(player.serverLevel());
                mob.setNoAi(true);
                mob.setPersistenceRequired();
                mob.moveTo(x, -60, 1004.5, 180, 0);
                mob.setOmoriLevel(kind.fewestLevel());
                player.serverLevel().addFreshEntity(mob);
                x += w / 2 + 0.6;
            }
            return true;
        });
        step(30, () -> {
            mc.options.hideGui = true;
            com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(new Vec3(1002, -57.5, 991), new Vec3(1002, -58.5, 1004.5)));
        });
        step(2, () -> screenshot("omoritest_something_row.png"));
        step(0, () -> com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(new Vec3(1020, -57, 996), new Vec3(1004, -58.5, 1004.5))));
        step(2, () -> screenshot("omoritest_something_row_side.png"));
        for (com.omori.omorimod.something.SomethingKind kind : somethings) {
            step(0, () -> mc.level.getEntitiesOfClass(com.omori.omorimod.something.SomethingMob.class, mc.player.getBoundingBox().inflate(80),
                    m -> m.kind() == kind).stream().findFirst().ifPresent(m -> {
                float tall = m.getBbHeight();
                com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(new Vec3(m.getX(), m.getY() + tall * 0.55, m.getZ() - 1.5 - tall * 1.1),
                        new Vec3(m.getX(), m.getY() + tall * 0.5, m.getZ())));
            }));
            step(3, () -> screenshot("omoritest_something_" + kind.id + ".png"));
        }
        step(0, () -> {
            com.omori.omorimod.client.CameraFix.cameraOn(mc.player);
            mc.options.hideGui = false;
        });
        serverCheck(1, "(the row gone)", player -> {
            player.serverLevel().getEntitiesOfClass(com.omori.omorimod.something.SomethingMob.class, player.getBoundingBox().inflate(80))
                    .forEach(net.minecraft.world.entity.Entity::discard);
            return true;
        });
        // Their skills, on husks.
        float[] somethingHad = {0, 0, 0};
        serverCheck(1, "(SOMETHING and CINDI, a husk each; SALLI to dodge)", player -> {
            var level = player.serverLevel();
            for (int i = 0; i < 2; i++) {
                var victim = net.minecraft.world.entity.EntityType.HUSK.create(level);
                victim.moveTo(996.5 + i * 12, -60, 1009.5, 180, 0);
                victim.setNoAi(true);
                victim.addTag("somethingtarget" + i);
                level.addFreshEntity(victim);
                somethingHad[i] = victim.getHealth();
            }
            var something = com.omori.omorimod.something.SomethingEntities.type(com.omori.omorimod.something.SomethingKind.SOMETHING).create(level);
            something.moveTo(996.5, -60, 1007, 0, 0);
            something.setOmoriLevel(25);
            level.addFreshEntity(something);
            var cindi = com.omori.omorimod.something.SomethingEntities.type(com.omori.omorimod.something.SomethingKind.CINDI).create(level);
            cindi.moveTo(1008.5, -60, 1007, 0, 0);
            cindi.setOmoriLevel(40);
            level.addFreshEntity(cindi);
            var salli = com.omori.omorimod.something.SomethingEntities.type(com.omori.omorimod.something.SomethingKind.SALLI).create(level);
            salli.moveTo(1002.5, -60, 1015, 0, 0);
            salli.setNoAi(true);
            salli.setOmoriLevel(40);
            level.addFreshEntity(salli);
            salli.act(com.omori.omorimod.something.SomethingSkill.DODGE, salli);
            return true;
        });
        step(25, () -> {
            mc.options.hideGui = true;
            com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(new Vec3(1002.5, -57.2, 1000), new Vec3(1002.5, -59, 1008.5)));
        });
        for (int s = 0; s < 6; s++) {
            int n = s;
            step(8, () -> screenshot("omoritest_something_acting_" + n + ".png"));
        }
        step(0, () -> {
            com.omori.omorimod.client.CameraFix.cameraOn(mc.player);
            mc.options.hideGui = false;
        });
        serverCheck(80, "SOMETHING's ENGULF takes 30% of a husk's most health; CINDI hurts hers; SALLI's dodge makes a hit miss", player -> {
            var level = player.serverLevel();
            float[] lost = new float[2];
            for (int i = 0; i < 2; i++) {
                int n = i;
                var victim = level.getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, player.getBoundingBox().inflate(80),
                        h -> h.getTags().contains("somethingtarget" + n));
                lost[i] = victim.isEmpty() ? 99 : somethingHad[i] - victim.get(0).getHealth();
            }
            var salli = level.getEntitiesOfClass(com.omori.omorimod.something.SomethingMob.class, player.getBoundingBox().inflate(80),
                    m -> m.kind() == com.omori.omorimod.something.SomethingKind.SALLI).get(0);
            float salliHad = salli.getHealth();
            boolean first = salli.hurt(level.damageSources().playerAttack(player), 5), second = salli.hurt(level.damageSources().generic(), 5);
            LOGGER.info("[OMORITEST] engulfed husk lost {} (of 20; engulfs are 6 each), cindi's husk lost {}; salli hit: {} then {} ({} -> {})",
                    lost[0], lost[1], first, second, salliHad, salli.getHealth());
            return lost[0] > 0 && Math.abs(lost[0] % 6) < 0.01F && lost[1] > 0 && !first && second;
        });
        serverCheck(1, "(gone)", player -> {
            player.serverLevel().getEntitiesOfClass(com.omori.omorimod.something.SomethingMob.class, player.getBoundingBox().inflate(80))
                    .forEach(net.minecraft.world.entity.Entity::discard);
            return true;
        });
        commands(1, "kill @e[type=husk,distance=..80]");
        // SOMETHING never dies: 143 HEART, 143 DEFENSE (OMORI's armor: 95% of a hit), down to its last HEART at most.
        serverCheck(1, "SOMETHING: 143 HEART and 143 DEFENSE (a hit of 20 takes 1); never dies (but /kill)", player -> {
            var level = player.serverLevel();
            var something = com.omori.omorimod.something.SomethingEntities.type(com.omori.omorimod.something.SomethingKind.SOMETHING).create(level);
            something.moveTo(1002.5, -60, 1006.5, 0, 0);
            something.setNoAi(true);
            something.setOmoriLevel(25);
            level.addFreshEntity(something);
            float heart = something.getMaxHealth(), somethingHad0 = something.getHealth();
            double defense = com.omori.omorimod.stats.OmoriArmor.uncappedArmor(something);
            something.hurt(level.damageSources().playerAttack(player), 20);
            float took = somethingHad0 - something.getHealth();
            something.invulnerableTime = 0;
            something.hurt(level.damageSources().playerAttack(player), 1_000_000);
            float left = something.getHealth();
            boolean alive = something.isAlive();
            something.invulnerableTime = 0;
            something.kill();
            LOGGER.info("[OMORITEST] SOMETHING: HEART {}/{}, DEFENSE {}, took {} of 20; after a huge hit {} (alive {}); /kill: alive {}",
                    somethingHad0, heart, defense, took, left, alive, something.isAlive());
            return heart == 143 && somethingHad0 == 143 && defense == 143 && Math.abs(took - 1) < 0.01F && alive && left == 1 && !something.isAlive();
        });
        step(25, () -> { });
        serverCheck(1, "(gone)", player -> {
            player.serverLevel().getEntitiesOfClass(com.omori.omorimod.something.SomethingMob.class, player.getBoundingBox().inflate(80))
                    .forEach(net.minecraft.world.entity.Entity::discard);
            return true;
        });
        // The SOMETHINGS feel nothing: they come NEUTRAL (each kind, many times over) and no emotion takes.
        serverCheck(1, "the SOMETHINGS come NEUTRAL and feel no emotion", player -> {
            var level = player.serverLevel();
            java.util.Set<com.omori.omorimod.emotion.Emotion> came = new java.util.HashSet<>();
            boolean felt = false;
            for (com.omori.omorimod.something.SomethingKind kind : somethings) {
                for (int i = 0; i < 12; i++) {
                    var mob = com.omori.omorimod.something.SomethingEntities.type(kind).create(level);
                    mob.moveTo(1002.5, -60, 1020.5, 0, 0);
                    mob.setNoAi(true);
                    mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), net.minecraft.world.entity.MobSpawnType.SPAWN_EGG, null);
                    level.addFreshEntity(mob);
                    came.add(EmotionUtil.get(mob));
                    for (com.omori.omorimod.emotion.Emotion emotion : new com.omori.omorimod.emotion.Emotion[]{com.omori.omorimod.emotion.Emotion.HAPPY,
                            com.omori.omorimod.emotion.Emotion.SAD, com.omori.omorimod.emotion.Emotion.ANGRY, com.omori.omorimod.emotion.Emotion.AFRAID}) {
                        felt |= EmotionUtil.setAndSync(mob, emotion);
                    }
                    felt |= EmotionUtil.get(mob) != com.omori.omorimod.emotion.Emotion.NEUTRAL;
                    mob.discard();
                }
            }
            LOGGER.info("[OMORITEST] SOMETHINGS came {}; felt something: {}", came, felt);
            return came.equals(java.util.Set.of(com.omori.omorimod.emotion.Emotion.NEUTRAL)) && !felt;
        });
        step(1, () -> {
            String[] names = {com.omori.omorimod.something.SomethingEntities.type(com.omori.omorimod.something.SomethingKind.SOMETHING_IN_THE_WALLS).getDescription().getString(),
                    com.omori.omorimod.something.SomethingEntities.type(com.omori.omorimod.something.SomethingKind.SOMETHING_IN_THE_WATER).getDescription().getString(),
                    com.omori.omorimod.something.SomethingEntities.type(com.omori.omorimod.something.SomethingKind.SOMETHING_IN_THE_DARK).getDescription().getString()};
            LOGGER.info("[OMORITEST] the fears' names: {}", java.util.Arrays.toString(names));
            check("the fears are SOMETHING IN THE WALLS, IN THE WATER, IN THE DARK", names[0].equals("SOMETHING IN THE WALLS")
                    && names[1].equals("SOMETHING IN THE WATER") && names[2].equals("SOMETHING IN THE DARK"));
        });
        // The fear of spiders brings BABY SPIDERS about it while it is after someone.
        serverCheck(1, "(the fear of spiders, after a husk)", player -> {
            var level = player.serverLevel();
            var victim = net.minecraft.world.entity.EntityType.HUSK.create(level);
            victim.moveTo(1002.5, -60, 1014.5, 180, 0);
            victim.setNoAi(true);
            // (Tough: alive when it calls them, 7.5 s on, whatever it does to the husk meanwhile.)
            victim.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
            victim.setHealth(1000);
            level.addFreshEntity(victim);
            var walls = com.omori.omorimod.something.SomethingEntities.type(com.omori.omorimod.something.SomethingKind.SOMETHING_IN_THE_WALLS).create(level);
            walls.moveTo(1002.5, -60, 1006.5, 0, 0);
            walls.setOmoriLevel(43);
            level.addFreshEntity(walls);
            return true;
        });
        serverCheck(320, "the fear of spiders brought BABY SPIDERS", player -> {
            int babies = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.something.SomethingMob.class, player.getBoundingBox().inflate(80),
                    m -> m.kind() == com.omori.omorimod.something.SomethingKind.BABY_SPIDER).size();
            LOGGER.info("[OMORITEST] baby spiders: {}", babies);
            return babies >= 2;
        });
        step(0, () -> {
            mc.options.hideGui = true;
            com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(new Vec3(1002.5, -57, 997), new Vec3(1002.5, -58, 1008)));
        });
        step(2, () -> screenshot("omoritest_something_walls.png"));
        step(0, () -> {
            com.omori.omorimod.client.CameraFix.cameraOn(mc.player);
            mc.options.hideGui = false;
        });
        // The BABY SPIDERS it brought give OMORI nothing beaten (no CLAMS, no EXP); one that came by itself does.
        commands(1, "class @s omori");
        serverCheck(1, "the BABY SPIDERS the fear of spiders brought give nothing beaten; one come by itself does", player -> {
            var level = player.serverLevel();
            var brought = level.getEntitiesOfClass(com.omori.omorimod.something.SomethingMob.class, player.getBoundingBox().inflate(80),
                    m -> m.kind() == com.omori.omorimod.something.SomethingKind.BABY_SPIDER && m.isAlive()).get(0);
            int clamsHad = ClamsUtil.get(player);
            long exp = OmoriExp.getTotal(player);
            brought.hurt(player.damageSources().playerAttack(player), 10000);
            int orbs = level.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, brought.getBoundingBox().inflate(4)).size();
            boolean nothing = !brought.isAlive() && ClamsUtil.get(player) == clamsHad && OmoriExp.getTotal(player) == exp && orbs == 0;
            var own = com.omori.omorimod.something.SomethingEntities.type(com.omori.omorimod.something.SomethingKind.BABY_SPIDER).create(level);
            own.moveTo(1008.5, -60, 1010.5, 0, 0);
            own.setNoAi(true);
            own.setOmoriLevel(43);
            own.finalizeSpawn(level, level.getCurrentDifficultyAt(own.blockPosition()), net.minecraft.world.entity.MobSpawnType.SPAWN_EGG, null);
            level.addFreshEntity(own);
            own.hurt(player.damageSources().playerAttack(player), 10000);
            LOGGER.info("[OMORITEST] baby spiders beaten: brought: CLAMS {} EXP {} orbs {}; come by itself: CLAMS {} -> {}, EXP {} -> {}", clamsHad, exp, orbs,
                    clamsHad, ClamsUtil.get(player), exp, OmoriExp.getTotal(player));
            return nothing && ClamsUtil.get(player) > clamsHad && OmoriExp.getTotal(player) > exp;
        });
        commands(1, "class @s none");
        serverCheck(1, "(gone)", player -> {
            player.serverLevel().getEntitiesOfClass(com.omori.omorimod.something.SomethingMob.class, player.getBoundingBox().inflate(80))
                    .forEach(net.minecraft.world.entity.Entity::discard);
            return true;
        });
        commands(1, "kill @e[type=husk,distance=..80]");
        // The fears' bars: OMORI's enemy box at the top of the screen, one under the other; off the screen as soon as the
        // player is in another world, and once the fear is dead (none left after going there and back either).
        commands(1, "tp @s 1002.5 -60 1000.5 0 0");
        serverCheck(1, "(the fears of drowning and of heights, near)", player -> {
            var level = player.serverLevel();
            com.omori.omorimod.something.SomethingKind[] fears = {com.omori.omorimod.something.SomethingKind.SOMETHING_IN_THE_WATER,
                    com.omori.omorimod.something.SomethingKind.SOMETHING_IN_THE_DARK};
            for (int i = 0; i < fears.length; i++) {
                var fear = com.omori.omorimod.something.SomethingEntities.type(fears[i]).create(level);
                fear.moveTo(998.5 + i * 8, -60, 1010.5, 180, 0);
                fear.setNoAi(true);
                fear.setOmoriLevel(45);
                fear.addTag("fearbar");
                level.addFreshEntity(fear);
            }
            return true;
        });
        step(30, () -> check("fears near: their bars, as OMORI's enemy box",
                net.minecraft.Util.getMillis() - com.omori.omorimod.client.FearBossBars.lastDrawn < 500));
        step(1, () -> screenshot("omoritest_fear_bars.png"));
        serverCheck(1, "(the fear of drowning hurt: 40% of it left)", player -> {
            player.serverLevel().getEntitiesOfClass(com.omori.omorimod.something.SomethingMob.class, player.getBoundingBox().inflate(80),
                    m -> m.kind() == com.omori.omorimod.something.SomethingKind.SOMETHING_IN_THE_WATER).forEach(m -> m.setHealth(m.getMaxHealth() * 0.4F));
            return true;
        });
        step(30, () -> screenshot("omoritest_fear_bars_hurt.png"));
        // (The server may lag behind making the nether: each check once the player has been there a while.)
        commands(1, "execute in minecraft:the_nether run tp @s 0 130 0 0 0");
        checkOnceIn(net.minecraft.world.level.Level.NETHER, 30, "gone to another world: no fear's bar left on the screen",
                () -> net.minecraft.Util.getMillis() - com.omori.omorimod.client.FearBossBars.lastDrawn > 1000);
        step(1, () -> screenshot("omoritest_fear_bars_elsewhere.png"));
        commands(1, "execute in minecraft:overworld run tp @s 1002.5 -60 1000.5 0 0");
        checkOnceIn(net.minecraft.world.level.Level.OVERWORLD, 40, "back near them: their bars again",
                () -> net.minecraft.Util.getMillis() - com.omori.omorimod.client.FearBossBars.lastDrawn < 500);
        serverCheck(1, "(the fears dead)", player -> {
            player.serverLevel().getEntitiesOfClass(com.omori.omorimod.something.SomethingMob.class, player.getBoundingBox().inflate(80),
                    m -> m.getTags().contains("fearbar")).forEach(net.minecraft.world.entity.LivingEntity::kill);
            return true;
        });
        step(40, () -> check("the fears dead: their bars gone",
                net.minecraft.Util.getMillis() - com.omori.omorimod.client.FearBossBars.lastDrawn > 1000));
        commands(1, "execute in minecraft:the_nether run tp @s 0 130 0 0 0");
        checkOnceIn(net.minecraft.world.level.Level.NETHER, 20, "(in the nether again)", () -> true);
        commands(1, "execute in minecraft:overworld run tp @s 1002.5 -60 1000.5 0 0");
        checkOnceIn(net.minecraft.world.level.Level.OVERWORLD, 40, "there and back after they died: still no bar",
                () -> net.minecraft.Util.getMillis() - com.omori.omorimod.client.FearBossBars.lastDrawn > 1000);
        commands(1, "class @s omori");
        serverCheck(2, "a fear beaten by OMORI gives 10000 EXP and 1000 CLAMS more", player -> {
            var level = player.serverLevel();
            var dark = com.omori.omorimod.something.SomethingEntities.type(com.omori.omorimod.something.SomethingKind.SOMETHING_IN_THE_DARK).create(level);
            dark.moveTo(1002.5, -60, 1006.5, 0, 0);
            dark.setNoAi(true);
            dark.setOmoriLevel(45);
            level.addFreshEntity(dark);
            int exp = com.omori.omorimod.exp.OmoriExp.getTotal(player), clamsHad = com.omori.omorimod.clams.ClamsUtil.get(player);
            boolean hurtOk = dark.hurt(player.damageSources().playerAttack(player), 100000);
            LOGGER.info("[OMORITEST] fear hit: {}, alive {}, health {}, removed {}", hurtOk, dark.isAlive(), dark.getHealth(), dark.isRemoved());
            int gotExp = com.omori.omorimod.exp.OmoriExp.getTotal(player) - exp, gotClams = com.omori.omorimod.clams.ClamsUtil.get(player) - clamsHad;
            LOGGER.info("[OMORITEST] fear beaten: {} EXP, {} CLAMS (its HEART {})", gotExp, gotClams, dark.getMaxHealth());
            return gotExp == 10000 && gotClams == Math.round(dark.getMaxHealth() / 2) + 1000;
        });
        commands(1, "class @s none");
        // The glitches' eggs: in the hotbar, big.
        step(1, () -> {
            for (int i = 0; i < 9; i++) {
                var egg = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("omori",
                        com.omori.omorimod.glitch.GlitchKind.values()[i].id + "_spawn_egg"));
                mc.player.getInventory().setItem(i, new net.minecraft.world.item.ItemStack(egg));
            }
            check("the glitches' eggs are their own items", mc.player.getInventory().getItem(0).getItem() != net.minecraft.world.item.Items.AIR);
        });
        step(10, () -> screenshot("omoritest_glitch_eggs.png"));
        step(3, () -> screenshot("omoritest_glitch_eggs_2.png"));
        serverCheck(1, "(hotbar emptied, the difficulty as it was)", player -> {
            for (int i = 0; i < 9; i++) {
                player.getInventory().setItem(i, net.minecraft.world.item.ItemStack.EMPTY);
            }
            player.server.setDifficulty(net.minecraft.world.Difficulty.byName(somethingDifficulty[0]), true);
            return true;
        });
        section("foe_emotions");
        // The foes' hits on OMORI as OMORI's formula has them (ATTACK x 2 - DEFENSE), whatever its emotion: ANGRY (DEFENSE
        // halved) takes a little more, SAD (a quarter more DEFENSE) a little less, not the armor curve's lot; SCREAM: its
        // DEFENSE takes nothing. Real hits: within the variance (+-20%), SAD paying its share with JUICE.
        String[] foeDifficulty = {"normal"};
        serverCheck(1, "(difficulty normal)", player -> {
            foeDifficulty[0] = player.server.getWorldData().getDifficulty().getKey();
            return true;
        });
        commands(2, "difficulty normal", "class @s omori", "gamemode survival", "effect clear @s",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        com.omori.omorimod.emotion.Emotion[] felt = {com.omori.omorimod.emotion.Emotion.NEUTRAL, com.omori.omorimod.emotion.Emotion.HAPPY,
                com.omori.omorimod.emotion.Emotion.ECSTATIC, com.omori.omorimod.emotion.Emotion.MANIC, com.omori.omorimod.emotion.Emotion.SAD,
                com.omori.omorimod.emotion.Emotion.DEPRESSED, com.omori.omorimod.emotion.Emotion.MISERABLE, com.omori.omorimod.emotion.Emotion.ANGRY,
                com.omori.omorimod.emotion.Emotion.ENRAGED, com.omori.omorimod.emotion.Emotion.FURIOUS};
        serverCheck(1, "each emotion: a level 45 fear's hit takes from a level 45 OMORI what OMORI's formula says", player -> {
            com.omori.omorimod.exp.OmoriExp.setLevelAndSync(player, 45);
            var level = player.serverLevel();
            var dark = com.omori.omorimod.something.SomethingEntities.type(com.omori.omorimod.something.SomethingKind.SOMETHING_IN_THE_DARK).create(level);
            dark.moveTo(player.getX() + 3, player.getY(), player.getZ(), 90, 0);
            dark.setNoAi(true);
            dark.setOmoriLevel(45);
            dark.addTag("foeemotions");
            level.addFreshEntity(dark);
            var stats = com.omori.omorimod.stats.OmoriStats.forLevel(45);
            float meant = com.omori.omorimod.something.SomethingKind.SOMETHING_IN_THE_DARK.share() * (float) stats.heart();
            boolean ok = true;
            for (com.omori.omorimod.emotion.Emotion emotion : felt) {
                com.omori.omorimod.emotion.EmotionUtil.forceAndSync(player, emotion);
                com.omori.omorimod.stats.OmoriStatsApplier.apply(player, false);
                float defense = (float) com.omori.omorimod.stats.OmoriArmor.uncappedArmor(player);
                float omoriDefense = (float) (stats.defense() * com.omori.omorimod.stats.EmotionEffects.of(emotion).defense());
                float taken = dark.damageTo(player);
                float expected = Math.max(1, meant + (float) stats.defense() - omoriDefense);
                float screamed = dark.damageTo(player, 0.4F, true);
                LOGGER.info("[OMORITEST] {}: DEFENSE {} (OMORI's {}), a hit takes {} (OMORI's formula {}); a hit through DEFENSE {} (of {})",
                        emotion, defense, omoriDefense, taken, expected, screamed, 0.4F * stats.heart());
                ok &= Math.abs(defense - omoriDefense) <= 1 && Math.abs(taken - expected) <= 1.01F
                        && Math.abs(screamed - 0.4F * (float) stats.heart()) < 0.5F;
            }
            return ok;
        });
        float[] realHit = {0, 0, 0};
        for (com.omori.omorimod.emotion.Emotion emotion : new com.omori.omorimod.emotion.Emotion[]{com.omori.omorimod.emotion.Emotion.ANGRY,
                com.omori.omorimod.emotion.Emotion.SAD, com.omori.omorimod.emotion.Emotion.NEUTRAL}) {
            serverCheck(5, "a real hit of the fear on OMORI " + emotion + ": OMORI's formula, +-20% (HEART and JUICE)", player -> {
                var dark = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.something.SomethingMob.class, player.getBoundingBox().inflate(10),
                        m -> m.getTags().contains("foeemotions")).get(0);
                com.omori.omorimod.emotion.EmotionUtil.forceAndSync(player, emotion);
                com.omori.omorimod.stats.OmoriStatsApplier.apply(player, false);
                player.setHealth(player.getMaxHealth());
                com.omori.omorimod.juice.Juice juice = com.omori.omorimod.juice.JuiceUtil.get(player);
                com.omori.omorimod.juice.JuiceUtil.setAndSync(player, juice.withCurrent(juice.max()));
                player.invulnerableTime = 0;
                float hp = player.getHealth();
                int juiceHad = com.omori.omorimod.juice.JuiceUtil.get(player).current();
                dark.doHurtTarget(player);
                var stats = com.omori.omorimod.stats.OmoriStats.forLevel(45);
                float expected = Math.max(1, com.omori.omorimod.something.SomethingKind.SOMETHING_IN_THE_DARK.share() * (float) stats.heart()
                        + (float) stats.defense() * (1 - (float) com.omori.omorimod.stats.EmotionEffects.of(emotion).defense()))
                        * (float) com.omori.omorimod.stats.EmotionEffects.damageTaken(emotion);
                float lost = hp - player.getHealth(), juiceLost = juiceHad - com.omori.omorimod.juice.JuiceUtil.get(player).current();
                LOGGER.info("[OMORITEST] the fear hits OMORI {}: {} HEART + {} JUICE (OMORI's formula {})", emotion, lost, juiceLost, expected);
                // (SAD: its share from JUICE, rounded up to whole points.)
                float all = lost + juiceLost;
                return all >= expected * 0.79F && all <= expected * 1.21F + 1;
            });
        }
        // Weak hits on a tough OMORI: a level 40 SHADY MOLE? on a level 50 OMORI, five hits each NEUTRAL, ANGRY, SAD: every
        // one OMORI's formula +-20% (the variance on what it takes, not on the armor curve's steep end).
        for (com.omori.omorimod.emotion.Emotion emotion : new com.omori.omorimod.emotion.Emotion[]{com.omori.omorimod.emotion.Emotion.NEUTRAL,
                com.omori.omorimod.emotion.Emotion.ANGRY, com.omori.omorimod.emotion.Emotion.SAD}) {
            serverCheck(2, "a level 40 SHADY MOLE?'s weak hits on a level 50 OMORI " + emotion + ": OMORI's formula +-20%, each", player -> {
                com.omori.omorimod.exp.OmoriExp.setLevelAndSync(player, 50);
                var mole = spawnGlitch(player.serverLevel(), com.omori.omorimod.glitch.GlitchKind.SHADY_MOLE, 3, player.getX() - 2, player.getY(), player.getZ(), 270, false);
                mole.setOmoriLevel(40);
                mole.setData(com.omori.omorimod.ModAttachments.EMOTION, com.omori.omorimod.emotion.Emotion.NEUTRAL);
                com.omori.omorimod.emotion.EmotionUtil.forceAndSync(player, emotion);
                com.omori.omorimod.stats.OmoriStatsApplier.apply(player, false);
                var mine = com.omori.omorimod.stats.OmoriStats.forLevel(50).withEmotion(emotion);
                var its = com.omori.omorimod.stats.OmoriStats.forLevel(40);
                float expected = Math.max(1, com.omori.omorimod.glitch.GlitchKind.SHADY_MOLE.share() * (float) its.heart()
                        + (float) its.defense() - (float) mine.defense()) * (float) com.omori.omorimod.stats.EmotionEffects.damageTaken(emotion);
                boolean ok = true;
                java.util.List<Float> took = new java.util.ArrayList<>();
                for (int i = 0; i < 5; i++) {
                    player.setHealth(player.getMaxHealth());
                    com.omori.omorimod.juice.Juice juice = com.omori.omorimod.juice.JuiceUtil.get(player);
                    com.omori.omorimod.juice.JuiceUtil.setAndSync(player, juice.withCurrent(juice.max()));
                    int juiceHad = juice.max();
                    player.invulnerableTime = 0;
                    player.hurt(player.damageSources().mobAttack(mole), mole.damageTo(player));
                    float all = player.getMaxHealth() - player.getHealth() + juiceHad - com.omori.omorimod.juice.JuiceUtil.get(player).current();
                    took.add(all);
                    ok &= all >= expected * 0.79F && all <= expected * 1.21F + 1;
                }
                LOGGER.info("[OMORITEST] level 40 SHADY MOLE? on a level 50 OMORI {}: took {} (OMORI's formula {})", emotion, took, expected);
                mole.discard();
                return ok;
            });
        }
        // emotions.multiplyDamageTaken (on by default): SAD / ANGRY leave DEFENSE alone and change the damage taken, for
        // anyone (a husk too); off, they change DEFENSE as in OMORI.
        serverCheck(1, "SAD / ANGRY change the damage taken, not DEFENSE (a husk too); with the config off, DEFENSE", player -> {
            var level = player.serverLevel();
            boolean ok = com.omori.omorimod.stats.OmoriStatsConfig.emotionsMultiplyDamage();
            float[] took = new float[3];
            com.omori.omorimod.emotion.Emotion[] three = {com.omori.omorimod.emotion.Emotion.NEUTRAL,
                    com.omori.omorimod.emotion.Emotion.ANGRY, com.omori.omorimod.emotion.Emotion.SAD};
            for (int i = 0; i < 3; i++) {
                var emoHusk = net.minecraft.world.entity.EntityType.HUSK.create(level);
                emoHusk.moveTo(player.getX() + 3, player.getY(), player.getZ() + 3 * i, 0, 0);
                emoHusk.setNoAi(true);
                level.addFreshEntity(emoHusk);
                com.omori.omorimod.emotion.EmotionUtil.setAndSync(emoHusk, three[i]);
                float hp = emoHusk.getHealth();
                int juice = com.omori.omorimod.juice.JuiceUtil.get(emoHusk).current();
                emoHusk.hurt(level.damageSources().cactus(), 10);
                took[i] = hp - emoHusk.getHealth() + juice - com.omori.omorimod.juice.JuiceUtil.get(emoHusk).current();
                emoHusk.discard();
            }
            com.omori.omorimod.emotion.EmotionUtil.forceAndSync(player, com.omori.omorimod.emotion.Emotion.ANGRY);
            com.omori.omorimod.stats.OmoriStatsApplier.apply(player, false);
            double angryDefense = com.omori.omorimod.stats.OmoriArmor.uncappedArmor(player);
            com.omori.omorimod.stats.OmoriStatsConfig.setEmotionsMultiplyDamage(false);
            com.omori.omorimod.stats.OmoriStatsApplier.apply(player, false);
            double angryDefenseOff = com.omori.omorimod.stats.OmoriArmor.uncappedArmor(player);
            double takenOff = com.omori.omorimod.stats.EmotionEffects.damageTaken(com.omori.omorimod.emotion.Emotion.ANGRY);
            com.omori.omorimod.stats.OmoriStatsConfig.setEmotionsMultiplyDamage(true);
            com.omori.omorimod.emotion.EmotionUtil.forceAndSync(player, com.omori.omorimod.emotion.Emotion.NEUTRAL);
            com.omori.omorimod.stats.OmoriStatsApplier.apply(player, false);
            double defense = com.omori.omorimod.stats.OmoriStats.forLevel(50).defense();
            LOGGER.info("[OMORITEST] a husk took {} NEUTRAL, {} ANGRY, {} SAD (HEART + JUICE); OMORI ANGRY DEFENSE {} (config off {}, of {}), x{} taken with it off",
                    took[0], took[1], took[2], angryDefense, angryDefenseOff, defense, takenOff);
            return ok && Math.abs(took[1] / took[0] - 1.2F) < 0.02F && Math.abs(took[2] / took[0] - 0.9F) < 0.06F
                    && Math.abs(angryDefense - defense) < 0.01 && Math.abs(angryDefenseOff - defense * 0.5) < 0.01 && takenOff == 1;
        });
        serverCheck(1, "(the fear gone, OMORI NEUTRAL, the difficulty as it was)", player -> {
            player.serverLevel().getEntitiesOfClass(com.omori.omorimod.something.SomethingMob.class, player.getBoundingBox().inflate(10),
                    m -> m.getTags().contains("foeemotions")).forEach(net.minecraft.world.entity.Entity::discard);
            com.omori.omorimod.emotion.EmotionUtil.forceAndSync(player, com.omori.omorimod.emotion.Emotion.NEUTRAL);
            com.omori.omorimod.stats.OmoriStatsApplier.apply(player, false);
            player.setHealth(player.getMaxHealth());
            player.server.setDifficulty(net.minecraft.world.Difficulty.byName(foeDifficulty[0]), true);
            return true;
        });
        commands(1, "class @s none", "gamemode creative");

        section("fear_stats");
        // The fears stronger in the order they are met: IN THE DARK, IN THE WALLS, IN THE WATER (levels, HEART, hits).
        serverCheck(1, "the fears stronger in turn: IN THE DARK, IN THE WALLS, IN THE WATER", player -> {
            com.omori.omorimod.something.SomethingKind[] order = {com.omori.omorimod.something.SomethingKind.SOMETHING_IN_THE_DARK,
                    com.omori.omorimod.something.SomethingKind.SOMETHING_IN_THE_WALLS, com.omori.omorimod.something.SomethingKind.SOMETHING_IN_THE_WATER};
            boolean stronger = true;
            float heartWas = 0, hitWas = 0;
            int levelWas = 0;
            for (var kind : order) {
                var mob = com.omori.omorimod.something.SomethingEntities.type(kind).create(player.serverLevel());
                mob.setOmoriLevel(kind.mostLevel());
                float heart = mob.getMaxHealth(), hit = kind.share() * com.omori.omorimod.stats.OmoriStats.forLevel(kind.mostLevel()).heart();
                LOGGER.info("[OMORITEST] {}: levels {}-{}, HEART {} at its most, a hit {} ({} of HEART)", kind, kind.fewestLevel(), kind.mostLevel(), heart, hit, kind.share());
                stronger &= kind.fewestLevel() > levelWas && heart > heartWas && hit > hitWas;
                levelWas = kind.fewestLevel();
                heartWas = heart;
                hitWas = hit;
                mob.discard();
            }
            return stronger;
        });

        section("foe_config");
        // OMORI's enemies as strong for OMORI as its table (omori-server.toml) makes it: with the table as it comes, as ever;
        // OMORI hitting harder there (ATTACK, SPEED, LUCK, HIT), their HEART as much bigger, so beating them takes as long;
        // OMORI's HEART bigger, their hits as much harder; SOMETHING itself keeps its HEART and DEFENSE. Reloaded, those
        // already there take theirs again (hurt staying as hurt); the table back, they are as they were.
        java.util.List<java.util.List<? extends Integer>> tableWas = new java.util.ArrayList<>();
        java.util.List<com.omori.omorimod.foe.OmoriFoe> configFoes = new java.util.ArrayList<>();
        float[] configHeartWas = new float[3], configHitWas = new float[3];
        int[] configLevels = {12, 45, 25};
        var configTable = java.util.List.of(com.omori.omorimod.stats.OmoriStatsConfig.HEART, com.omori.omorimod.stats.OmoriStatsConfig.ATTACK,
                com.omori.omorimod.stats.OmoriStatsConfig.SPEED, com.omori.omorimod.stats.OmoriStatsConfig.LUCK, com.omori.omorimod.stats.OmoriStatsConfig.HIT);
        commands(1, "gamemode creative");
        serverCheck(1, "the table as it comes: OMORI hitting as hard as ever at every level, three enemies as ever (one half hurt)", player -> {
            boolean asItComes = true, asHard = true;
            for (int level = 1; level <= 50; level++) {
                asItComes &= com.omori.omorimod.stats.OmoriStats.forLevel(level).equals(com.omori.omorimod.stats.OmoriStats.defaultsForLevel(level));
                asHard &= com.omori.omorimod.foe.OmoriFoe.offenseRatio(level) == 1;
            }
            configTable.forEach(value -> tableWas.add(java.util.List.copyOf(value.get())));
            configFoes.add(com.omori.omorimod.glitch.GlitchEntities.type(com.omori.omorimod.glitch.GlitchKind.BUG_BUNNY).create(player.serverLevel()));
            configFoes.add(com.omori.omorimod.something.SomethingEntities.type(com.omori.omorimod.something.SomethingKind.SOMETHING_IN_THE_WALLS).create(player.serverLevel()));
            configFoes.add(com.omori.omorimod.something.SomethingEntities.type(com.omori.omorimod.something.SomethingKind.SOMETHING).create(player.serverLevel()));
            for (int i = 0; i < configFoes.size(); i++) {
                var configFoe = configFoes.get(i);
                configFoe.setNoAi(true);
                configFoe.moveTo(player.getX() + 4 + 4 * i, player.getY(), player.getZ() + 6, 0, 0);
                configFoe.setOmoriLevel(configLevels[i]);
                player.serverLevel().addFreshEntity(configFoe);
                configHeartWas[i] = configFoe.getMaxHealth();
                configHitWas[i] = configFoe.omoriDamage();
            }
            var bunny = configFoes.get(0);
            bunny.setHealth(bunny.getMaxHealth() / 2);
            float bunnyHeart = Math.max(1, Math.round(com.omori.omorimod.glitch.GlitchKind.BUG_BUNNY.hits()
                    * com.omori.omorimod.foe.OmoriFoe.omoriHit(com.omori.omorimod.stats.OmoriStats.forLevel(configLevels[0]))));
            LOGGER.info("[OMORITEST] table as it comes {}, ratio 1 everywhere {}; HEART {} / {} / {}, hits {} / {} / {} (bunny as before: {})",
                    asItComes, asHard, configHeartWas[0], configHeartWas[1], configHeartWas[2], configHitWas[0], configHitWas[1], configHitWas[2], bunnyHeart);
            return asItComes && asHard && configHeartWas[0] == bunnyHeart
                    && configHeartWas[2] == com.omori.omorimod.something.SomethingMob.SOMETHING_HEART;
        });
        serverCheck(1, "(the table changed: HEART x1.5, ATTACK x2, SPEED +100, LUCK 50, HIT 80; reloaded)", player -> {
            com.omori.omorimod.stats.OmoriStatsConfig.HEART.set(tableWas.get(0).stream().map(v -> (int) Math.round(v * 1.5)).toList());
            com.omori.omorimod.stats.OmoriStatsConfig.ATTACK.set(tableWas.get(1).stream().map(v -> v * 2).toList());
            com.omori.omorimod.stats.OmoriStatsConfig.SPEED.set(tableWas.get(2).stream().map(v -> v + 100).toList());
            com.omori.omorimod.stats.OmoriStatsConfig.LUCK.set(java.util.Collections.nCopies(50, 50));
            com.omori.omorimod.stats.OmoriStatsConfig.HIT.set(java.util.Collections.nCopies(50, 80));
            // (What OmoriStatsApplier does as omori-server.toml reloads.)
            com.omori.omorimod.stats.OmoriStats.tableChanged();
            return com.omori.omorimod.stats.OmoriStats.forLevel(12).hit() == 80;
        });
        serverCheck(5, "their HEART as much bigger as OMORI hits harder (the hurt one still half hurt), their hits as much harder as OMORI's HEART", player -> {
            boolean ok = true;
            for (int i = 0; i < configFoes.size(); i++) {
                var configFoe = configFoes.get(i);
                var now = com.omori.omorimod.stats.OmoriStats.forLevel(configLevels[i]);
                var was = com.omori.omorimod.stats.OmoriStats.defaultsForLevel(configLevels[i]);
                // (OMORI's hit, landing HIT% of the times, critical LUCK% of them (x1.5 +2), as often as its SPEED lets it.)
                java.util.function.ToDoubleFunction<com.omori.omorimod.stats.OmoriStats> offense = s -> s.hit() / 100
                        * (com.omori.omorimod.foe.OmoriFoe.omoriHit(s) * (1 + 0.5 * s.luck() / 100) + 2 * s.luck() / 100) * (1 + s.speed() / 200);
                double ratio = offense.applyAsDouble(now) / offense.applyAsDouble(was);
                double hitRatio = (double) now.heart() / was.heart();
                // (Its HEART: its Minecraft health, times how much less of each hit it takes over a mob's 1024.)
                float heart = configFoe.getMaxHealth() * configFoe.heartScale();
                LOGGER.info("[OMORITEST] {} level {}: OMORI {}x as hard -> HEART {} (health {} x {}, was {}), its hit {} (was {}, OMORI's HEART {}x)",
                        configFoe.getType().getDescriptionId(), configLevels[i], ratio, heart, configFoe.getMaxHealth(), configFoe.heartScale(),
                        configHeartWas[i], configFoe.omoriDamage(), configHitWas[i], hitRatio);
                // (SOMETHING itself: its 143 HEART and DEFENSE whatever the table says.)
                double grows = i == 2 ? 1 : ratio;
                ok &= ratio > 1.5 && Math.abs(heart - configHeartWas[i] * grows) <= 0.5 * grows + 0.51
                        && Math.abs(configFoe.omoriDamage() - configHitWas[i] * hitRatio) < 0.05;
            }
            var something = configFoes.get(2);
            LOGGER.info("[OMORITEST] SOMETHING: HEART {}, armor {}", something.getMaxHealth(), something.getAttributeBaseValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR));
            ok &= something.getMaxHealth() == com.omori.omorimod.something.SomethingMob.SOMETHING_HEART
                    && something.getAttributeBaseValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR) == com.omori.omorimod.something.SomethingMob.SOMETHING_DEFENSE;
            // IN THE WALLS past a mob's 1024: a hit of 100 takes as much less of its health.
            var walls = configFoes.get(1);
            float wallsWas = walls.getHealth();
            walls.hurt(player.damageSources().generic(), 100);
            LOGGER.info("[OMORITEST] IN THE WALLS: health {} / {} (x {}), a hit of 100 took {}", walls.getHealth(), walls.getMaxHealth(),
                    walls.heartScale(), wallsWas - walls.getHealth());
            ok &= walls.getMaxHealth() == 1024 && walls.heartScale() > 1
                    && Math.abs((wallsWas - walls.getHealth()) * walls.heartScale() - 100) < 0.5;
            var bunny = configFoes.get(0);
            var fresh = com.omori.omorimod.glitch.GlitchEntities.type(com.omori.omorimod.glitch.GlitchKind.BUG_BUNNY).create(player.serverLevel());
            fresh.setOmoriLevel(configLevels[0]);
            LOGGER.info("[OMORITEST] the hurt one {} / {}; a new one {}", bunny.getHealth(), bunny.getMaxHealth(), fresh.getMaxHealth());
            ok &= Math.abs(bunny.getHealth() / bunny.getMaxHealth() - 0.5F) < 0.02F && fresh.getMaxHealth() == bunny.getMaxHealth();
            fresh.discard();
            return ok;
        });
        serverCheck(1, "(the table back as it was; reloaded)", player -> {
            for (int i = 0; i < configTable.size(); i++) {
                configTable.get(i).set(tableWas.get(i));
            }
            com.omori.omorimod.stats.OmoriStats.tableChanged();
            return true;
        });
        serverCheck(5, "the table back: the enemies as they were (the hurt one still half hurt)", player -> {
            boolean ok = true;
            for (int i = 0; i < configFoes.size(); i++) {
                var configFoe = configFoes.get(i);
                LOGGER.info("[OMORITEST] {}: HEART {} (was {}), its hit {} (was {})", configFoe.getType().getDescriptionId(), configFoe.getMaxHealth(), configHeartWas[i], configFoe.omoriDamage(), configHitWas[i]);
                ok &= configFoe.getMaxHealth() == configHeartWas[i] && configFoe.heartScale() == 1 && Math.abs(configFoe.omoriDamage() - configHitWas[i]) < 0.001;
            }
            var bunny = configFoes.get(0);
            ok &= Math.abs(bunny.getHealth() / bunny.getMaxHealth() - 0.5F) < 0.02F;
            configFoes.forEach(net.minecraft.world.entity.Entity::discard);
            return ok;
        });

        section("fear_arenas.setup");
        // The fears' arenas: in by /fear ... face; the fear there 3 s later; its place changing as its HEART goes; beaten,
        // the fear overcome, and 5 s later back where one was.
        commands(1, "class @s omori", "gamemode creative", "effect clear @s", "emotion @s neutral", "time set noon",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        serverCheck(1, "(OMORI level 50, afraid of everything)", player -> {
            com.omori.omorimod.exp.OmoriExp.setLevelAndSync(player, 50);
            for (com.omori.omorimod.headspace.HsFear.Kind kind : com.omori.omorimod.headspace.HsFear.Kind.values()) {
                com.omori.omorimod.headspace.Headspace.setOvercome(player, kind, false);
                com.omori.omorimod.headspace.Headspace.setOvercomeElsewhere(player, kind, false);
            }
            return true;
        });
        section("fear_arenas.mari");
        // "Mari?" following OMORI does not go into the arenas: back at her picnic, waiting, without a word (she only says
        // she will wait as OMORI goes into WHITE SPACE).
        serverCheck(20, "(\"Mari?\" following; her picnic's chunk loaded, to see her there)", player -> {
            forcePicnicChunk(player, true);
            return com.omori.omorimod.headspace.MariStory.summonFor(player) != null;
        });
        step(40, () -> { });
        commands(1, "fear @s spiders face");
        checkOnceIn(com.omori.omorimod.fear.FearArena.LEVEL, 10, "(in the arena with \"Mari?\" left behind)", () -> true);
        serverCheck(1, "\"Mari?\" not along in the arena: back at her picnic, waiting for OMORI", player -> {
            var forest = player.server.getLevel(com.omori.omorimod.headspace.Headspace.LEVEL);
            boolean waits = forest != null && !forest.getEntities(com.omori.omorimod.hangman.ModEntities.MARI.get(),
                    m -> player.getUUID().equals(m.waitingFor())).isEmpty();
            LOGGER.info("[OMORITEST] maris in the arena {}, waiting at her picnic {}", maris(player).size(), waits);
            forcePicnicChunk(player, false);
            return maris(player).isEmpty() && waits;
        });
        step(1, () -> {
            var mariSaid = com.omori.omorimod.client.OmoriMessageBox.currentText();
            check("...without a word", mariSaid == null || !mariSaid.getString().equals(net.minecraft.network.chat.Component.translatable("headspace.omori.mari.waits").getString()));
        });
        commands(1, "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        checkOnceIn(net.minecraft.world.level.Level.OVERWORLD, 20, "(out of the arena again)", () -> true);
        // (The black hands that come at their times, only when the tests say.)
        section("fear_arenas.setup");
        step(0, () -> com.omori.omorimod.fear.FearArena.grabsForTests(false));
        step(0, () -> com.omori.omorimod.fear.FearArena.climbsForTests(false));
        for (com.omori.omorimod.fear.FearArena.Arena arena : com.omori.omorimod.fear.FearArena.Arena.values()) {
            String id = arena.id();
            // (Each arena a part of its own, -Psections=fear_arenas.spiders...: the arenas' setup and end come with it.)
            section("fear_arenas." + id);
            commands(1, "fear @s " + id + " face");
            checkOnceIn(com.omori.omorimod.fear.FearArena.LEVEL, 20, "(" + id + ": in its arena)", () -> true);
            serverCheck(1, id + ": in the house of its arena (the fear of drowning: fallen into its water), a fight going on", player -> {
                Vec3 entry = arena.entry();
                LOGGER.info("[OMORITEST] {} arena: at {} (entry {}), in water {}", id, player.position(), entry, player.isInWater());
                boolean there = arena == com.omori.omorimod.fear.FearArena.Arena.DROWNING
                        ? com.omori.omorimod.fear.FearArena.inWell(player) && player.isInWater() && Math.abs(player.getX() - entry.x) < 2
                        : player.position().distanceTo(entry) < 2;
                return com.omori.omorimod.fear.FearArena.isIn(player.level()) && there && com.omori.omorimod.fear.FearArena.fighting(arena);
            });
            step(2, () -> mc.options.hideGui = true);
            step(3, () -> screenshot("omoritest_arena_" + id + "_entry.png"));
            boolean heights = arena == com.omori.omorimod.fear.FearArena.Arena.HEIGHTS;
            if (heights) {
                heightsReveal(arena);
            } else if (arena == com.omori.omorimod.fear.FearArena.Arena.SPIDERS) {
                spidersReveal(arena);
            } else {
                step(70, () -> { });
            }
            serverCheck(1, id + ": its fear is there, NEUTRAL, of its levels", player -> {
                var fears = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.something.SomethingMob.class,
                        new net.minecraft.world.phys.AABB(arena.x - 40, -64, -40, arena.x + 40, 320, 100), m -> m.getTags().contains(com.omori.omorimod.fear.FearArena.TAG));
                LOGGER.info("[OMORITEST] {} fear: {}", id, fears.stream().map(m -> m.kind() + " level " + m.omoriLevel() + " at " + m.position()).toList());
                return fears.size() == 1 && fears.get(0).kind() == arena.kind && fears.get(0).omoriLevel() == Math.min(50, arena.kind.mostLevel())
                        && com.omori.omorimod.emotion.EmotionUtil.get(fears.get(0)) == com.omori.omorimod.emotion.Emotion.NEUTRAL;
            });
            if (arena == com.omori.omorimod.fear.FearArena.Arena.DROWNING) {
                serverCheck(1, "drowning: more black hands at each bottom the deeper; at the very bottom nothing else grows", player -> {
                    var level = player.serverLevel();
                    int[] hands = new int[3];
                    int weed = 0;
                    var p = new net.minecraft.core.BlockPos.MutableBlockPos();
                    for (int stage = 1; stage <= 3; stage++) {
                        int bottom = com.omori.omorimod.fear.FearArena.wellBottom(stage);
                        for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) for (int y = bottom + 1; y <= bottom + 6; y++) {
                            var state = level.getBlockState(p.set(arena.x + x, y, z));
                            if (state.is(com.omori.omorimod.fear.FearArenaBlocks.HAND_UP.get())) hands[stage - 1]++;
                            if (stage == 3 && (state.is(net.minecraft.world.level.block.Blocks.KELP) || state.is(net.minecraft.world.level.block.Blocks.SEAGRASS)
                                    || state.is(net.minecraft.world.level.block.Blocks.KELP_PLANT))) weed++;
                        }
                    }
                    LOGGER.info("[OMORITEST] drowning hands by stage: {}, weed at the bottom {}", java.util.Arrays.toString(hands), weed);
                    return hands[0] > 0 && hands[1] > hands[0] && hands[2] > hands[1] && weed == 0;
                });
                step(1, () -> check("drowning: the bottom's dark there from the first stage", com.omori.omorimod.client.FearArenaClient.wellDarkness() > 0.5F));
            }
            // Next to the fear, its place seen.
            serverCheck(1, "(" + id + ": next to the fear)", player -> {
                Vec3 at = arena.fearAt();
                player.teleportTo(at.x, at.y + 0.2, at.z + (arena == com.omori.omorimod.fear.FearArena.Arena.SPIDERS || heights ? 7 : -7));
                var fear = fearOf(player, arena);
                fear.setNoAi(true);
                return true;
            });
            // (The fear of heights: from behind the player on the landing; the fear of drowning: where it is now, from the
            // water before it.)
            boolean drowning = arena == com.omori.omorimod.fear.FearArena.Arena.DROWNING;
            step(15, () -> com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(fearSeenFrom(arena), fearSeen(arena))));
            step(3, () -> screenshot("omoritest_arena_" + id + "_fight.png"));
            step(0, () -> com.omori.omorimod.client.CameraFix.cameraOn(mc.player));
            if (arena == com.omori.omorimod.fear.FearArena.Arena.SPIDERS) {
                spidersClimbs(arena);
            }
            if (drowning) {
                commands(1, "gamemode survival");
                breathGoing(1, 4);
                blackHandGrab(arena, 1, true);
                commands(1, "gamemode creative");
            }
            int[] arenaBefore = {0};
            // (The fear of drowning's floors give way once the screen is all black.)
            int settle = drowning ? com.omori.omorimod.fear.FearArena.BLACK_IN + 8 : 5;
            serverCheck(1, "(" + id + ": the fear at 60%)", player -> {
                arenaBefore[0] = arenaCount(player, arena);
                var fear = fearOf(player, arena);
                fear.setHealth(fear.getMaxHealth() * 0.6F);
                return true;
            });
            step(settle, () -> { });
            serverCheck(1, id + ": phase 2, its place changed", player -> {
                int after = arenaCount(player, arena);
                LOGGER.info("[OMORITEST] {} phase {}: {} -> {}", id, com.omori.omorimod.fear.FearArena.phase(arena), arenaBefore[0], after);
                return com.omori.omorimod.fear.FearArena.phase(arena) == 2 && (arena == com.omori.omorimod.fear.FearArena.Arena.SPIDERS ? after > arenaBefore[0] : after < arenaBefore[0]);
            });
            if (arena == com.omori.omorimod.fear.FearArena.Arena.SPIDERS) {
                spidersShield(arena, 2);
            }
            if (drowning) {
                drowningStageOn(arena, 2);
                commands(1, "gamemode survival");
                breathGoing(2, 8);
                commands(1, "gamemode creative");
            }
            step(drowning ? 5 : 40, () -> com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(fearSeenFrom(arena), fearSeen(arena))));
            step(3, () -> screenshot("omoritest_arena_" + id + "_phase2.png"));
            step(0, () -> com.omori.omorimod.client.CameraFix.cameraOn(mc.player));
            if (drowning) {
                // Swimming up into what the water was before: the hands take OMORI down again.
                serverCheck(1, "(drowning: swimming back up over where the first floor was)", player -> {
                    player.teleportTo(arena.x + 0.5, com.omori.omorimod.fear.FearArena.WELL_FLOORS[0] + 1, 0.5);
                    return true;
                });
                serverCheck(50, "drowning: held and taken down again, no going back up", player -> {
                    LOGGER.info("[OMORITEST] drowning, after going back up: y {}", player.getY());
                    return player.getY() < com.omori.omorimod.fear.FearArena.WELL_FLOORS[1] + 3;
                });
            }
            serverCheck(1, "(" + id + ": the fear at 30%)", player -> {
                arenaBefore[0] = arenaCount(player, arena);
                var fear = fearOf(player, arena);
                fear.setHealth(fear.getMaxHealth() * 0.3F);
                return true;
            });
            step(settle, () -> { });
            serverCheck(1, id + ": phase 3, its place changed again", player -> {
                int after = arenaCount(player, arena);
                LOGGER.info("[OMORITEST] {} phase {}: {} -> {}", id, com.omori.omorimod.fear.FearArena.phase(arena), arenaBefore[0], after);
                return com.omori.omorimod.fear.FearArena.phase(arena) == 3 && after != arenaBefore[0];
            });
            if (arena == com.omori.omorimod.fear.FearArena.Arena.SPIDERS) {
                spidersShield(arena, 3);
            }
            if (drowning) {
                drowningStageOn(arena, 3);
            }
            step(drowning ? 5 : 60, () -> com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(fearSeenFrom(arena), fearSeen(arena))));
            step(3, () -> screenshot("omoritest_arena_" + id + "_phase3.png"));
            step(0, () -> com.omori.omorimod.client.CameraFix.cameraOn(mc.player));
            switch (arena) {
                case HEIGHTS -> {
                    // Falling into the dark: back on the landing, a quarter of HEART less, AFRAID.
                    float[] fallHad = {0};
                    commands(1, "gamemode survival");
                    serverCheck(1, "(falling into the dark)", player -> {
                        player.setHealth(player.getMaxHealth());
                        fallHad[0] = player.getHealth();
                        player.teleportTo(arena.x + 0.5, 110, 30.5);
                        return true;
                    });
                    serverCheck(3, "heights: fallen into the dark, back on the landing, hurt", player -> {
                        float lost = (fallHad[0] - player.getHealth()) / player.getMaxHealth();
                        LOGGER.info("[OMORITEST] fallen: at {}, lost {} of HEART, {}", player.position(), lost, com.omori.omorimod.emotion.EmotionUtil.get(player));
                        return player.getY() > 150 && lost > 0.15F;
                    });
                    commands(1, "gamemode creative", "emotion @s neutral");
                }
                case SPIDERS -> {
                    serverCheck(1, "spiders: the lights out, the dark over the eyes", player ->
                            player.hasEffect(net.minecraft.world.effect.MobEffects.DARKNESS));
                    serverCheck(150, "spiders: the dark over the eyes stays on, to the end of the fight", player -> {
                        var dark = player.getEffect(net.minecraft.world.effect.MobEffects.DARKNESS);
                        LOGGER.info("[OMORITEST] spiders, the last stage's dark: {}", dark);
                        return dark != null && dark.getDuration() > 40;
                    });
                }
                case DROWNING -> {
                    // At the bottom of the water of its stage (now the well's), its back to the wall across from the
                    // way in, facing it; the drawings of its stages before stacked over it (its body as tall); a blow on
                    // it hurts it. Then seen from the water before it.
                    serverCheck(40, "drowning: at the bottom of the water against the far wall, its stages' drawings stacked over it", player -> {
                        var fear = fearOf(player, arena);
                        float base = fear.getType().getDimensions().height() * fear.getScale();
                        float wellHad = fear.getHealth();
                        fear.invulnerableTime = 0;
                        player.attack(fear);
                        LOGGER.info("[OMORITEST] drowning fear: at {}, yaw {}, stacked {}, height {} (base {}), HEART {} -> {}", fear.position(),
                                fear.getYRot(), fear.stacked(), fear.getBbHeight(), base, wellHad, fear.getHealth());
                        return fear.inItsWell() && fear.getZ() > com.omori.omorimod.fear.FearArena.WELL_HALF - 2
                                && Math.abs(fear.getY() - (com.omori.omorimod.fear.FearArena.WELL_BOTTOM + 1)) < 0.1
                                && Math.abs(fear.getX() - (arena.x + 0.5)) < 0.1 && fear.stacked() == 3
                                && Math.abs(fear.getBbHeight() - 3 * base) < 0.05 && fear.getHealth() < wellHad;
                    });
                    step(1, () -> check("drowning: the client sees it three drawings tall too", mc.level.getEntitiesOfClass(com.omori.omorimod.something.SomethingMob.class,
                            mc.player.getBoundingBox().inflate(120), m -> m.inItsWell()).stream().anyMatch(m -> m.stacked() == 3)));
                    step(15, () -> com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(new Vec3(arena.x + 2.5, 56, 2.5), new Vec3(arena.x + 0.5, 56.5, 11))));
                    step(3, () -> screenshot("omoritest_arena_drowning_stacked.png"));
                    step(0, () -> com.omori.omorimod.client.CameraFix.cameraOn(mc.player));
                    // Breath, the fight's: under its water it goes by itself, 16 a second at the last stage, none comes
                    // back; its turns take none of it; out of it, OMORI drowns (no DROWNING, no bubbles any more).
                    commands(1, "gamemode survival", "effect clear @s");
                    serverCheck(1, "(at the bottom of the well)", player -> {
                        player.teleportTo(arena.x + 0.5, 51, 0.5);
                        return !player.level().getBlockState(net.minecraft.core.BlockPos.containing(arena.x - 7 + 0.5, com.omori.omorimod.fear.FearArena.WELL_BOTTOM, -7 + 0.5))
                                .is(net.minecraft.world.level.block.Blocks.SOUL_SAND);
                    });
                    breathGoing(3, 16);
                    blackHandGrab(arena, 3, false);
                    int[] breathHad = {0};
                    long[] breathAt = {0};
                    serverCheck(1, "(its WATER ATTACK on OMORI)", player -> {
                        breathHad[0] = player.getAirSupply();
                        breathAt[0] = player.level().getGameTime();
                        var fear = fearOf(player, arena);
                        fear.act(com.omori.omorimod.something.SomethingSkill.WATER_ATTACK, player);
                        return true;
                    });
                    serverCheck(60, "drowning: its turns take none of OMORI's breath (only the fight's 16 a second goes)", player -> {
                        long breathTicks = player.level().getGameTime() - breathAt[0];
                        int lost = breathHad[0] - player.getAirSupply(), fight = (int) (breathTicks / com.omori.omorimod.fear.FearArena.BREATH_EVERY) * 4;
                        LOGGER.info("[OMORITEST] breath after its WATER ATTACK: {} (was {}, {} ticks: the fight's {})", player.getAirSupply(), breathHad[0], breathTicks, fight);
                        return Math.abs(lost - fight) <= 4 && !player.hasEffect(com.omori.omorimod.effect.ModEffects.DROWNING);
                    });
                    float[] heartHad = {0};
                    serverCheck(1, "(out of breath)", player -> {
                        player.setHealth(player.getMaxHealth());
                        heartHad[0] = player.getHealth();
                        player.setAirSupply(0);
                        player.invulnerableTime = 0;
                        return true;
                    });
                    serverCheck(30, "drowning: out of breath, OMORI drowns", player -> {
                        LOGGER.info("[OMORITEST] out of breath: HEART {} -> {}", heartHad[0], player.getHealth());
                        return player.getHealth() < heartHad[0];
                    });
                    step(1, () -> com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(new Vec3(arena.x + 6, 56, -8), new Vec3(arena.x, 52, 2))));
                    step(3, () -> screenshot("omoritest_arena_drowning_bottom.png"));
                    step(0, () -> com.omori.omorimod.client.CameraFix.cameraOn(mc.player));
                    commands(1, "gamemode creative", "effect clear @s");
                }
            }
            serverCheck(1, "(" + id + ": the fear beaten)", player -> {
                var fear = fearOf(player, arena);
                fear.setNoAi(false);
                fear.hurt(player.damageSources().playerAttack(player), 1_000_000);
                return true;
            });
            serverCheck(5, id + ": beaten, the fear is overcome out here (not in the Vast Forest)", player ->
                    com.omori.omorimod.headspace.Headspace.overcomeElsewhere(player, arena.fear) && !com.omori.omorimod.headspace.Headspace.overcome(player, arena.fear));
            checkOnceIn(net.minecraft.world.level.Level.OVERWORLD, 5, id + ": back where OMORI was, the fight over",
                    () -> !com.omori.omorimod.fear.FearArena.fighting(arena));
            step(1, () -> mc.options.hideGui = false);
        }
        section("fear_arenas.end");
        step(0, () -> com.omori.omorimod.fear.FearArena.grabsForTests(true));
        step(0, () -> com.omori.omorimod.fear.FearArena.climbsForTests(true));
        commands(1, "class @s none", "gamemode creative", "effect clear @s");

        section("omori_breath");
        // OMORI under water loses no breath (a player who isn't does); DROWNING takes that away, and out of breath it
        // drowns for a tenth of its HEART at a time.
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0",
                "fill 1009 -60 1009 1015 -55 1015 glass hollow", "fill 1010 -60 1010 1014 -56 1014 water");
        commands(5, "tp @s 1012.5 -60 1012.5 0 0");
        serverCheck(1, "(OMORI under water, full breath)", player -> {
            player.setAirSupply(player.getMaxAirSupply());
            return player.isEyeInFluid(net.minecraft.tags.FluidTags.WATER);
        });
        serverCheck(300, "OMORI under water for 15 s: no breath lost", player -> {
            LOGGER.info("[OMORITEST] OMORI's breath after 15 s under water: {} of {}", player.getAirSupply(), player.getMaxAirSupply());
            return player.isEyeInFluid(net.minecraft.tags.FluidTags.WATER) && player.getAirSupply() == player.getMaxAirSupply();
        });
        commands(1, "effect give @s omori:drowning 5");
        serverCheck(80, "DROWNING: OMORI loses breath", player -> {
            LOGGER.info("[OMORITEST] OMORI's breath drowning: {}", player.getAirSupply());
            return player.getAirSupply() < player.getMaxAirSupply() - 60;
        });
        int[] airAfter = {0};
        serverCheck(30, "(DROWNING over)", player -> {
            airAfter[0] = player.getAirSupply();
            return !player.hasEffect(com.omori.omorimod.effect.ModEffects.DROWNING);
        });
        serverCheck(40, "DROWNING over, still under water: no more breath lost, but none back there either", player -> {
            LOGGER.info("[OMORITEST] OMORI's breath after drowning, 2 s on under water: {} (was {})", player.getAirSupply(), airAfter[0]);
            return player.isEyeInFluid(net.minecraft.tags.FluidTags.WATER) && player.getAirSupply() == airAfter[0] && airAfter[0] < player.getMaxAirSupply();
        });
        commands(1, "tp @s 1012.5 -54 1012.5");
        serverCheck(80, "out of the water: its breath back", player -> {
            LOGGER.info("[OMORITEST] OMORI's breath out of the water: {}", player.getAirSupply());
            return !player.isEyeInFluid(net.minecraft.tags.FluidTags.WATER) && player.getAirSupply() == player.getMaxAirSupply();
        });
        commands(5, "tp @s 1012.5 -60 1012.5 0 0");
        float[] breathHad = {0};
        serverCheck(1, "(drowning, out of breath)", player -> {
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(com.omori.omorimod.effect.ModEffects.DROWNING, 60));
            player.setHealth(player.getMaxHealth());
            player.invulnerableTime = 0;
            player.setAirSupply(-18);
            breathHad[0] = player.getHealth();
            return true;
        });
        serverCheck(4, "out of breath, OMORI drowns for a tenth of its HEART (+-20%)", player -> {
            float lost = (breathHad[0] - player.getHealth()) / player.getMaxHealth();
            LOGGER.info("[OMORITEST] OMORI drowned: {} of its HEART", lost);
            return lost > 0.1F * 0.79F && lost < 0.1F * 1.21F;
        });
        commands(1, "effect clear @s", "class @s none");
        serverCheck(1, "(full breath)", player -> {
            player.setAirSupply(player.getMaxAirSupply());
            return true;
        });
        serverCheck(100, "a player who isn't OMORI loses breath under water", player -> {
            LOGGER.info("[OMORITEST] the other player's breath after 5 s: {}", player.getAirSupply());
            return player.getAirSupply() < player.getMaxAirSupply() - 80;
        });
        commands(1, "fill 1009 -60 1009 1015 -55 1015 air", "tp @s 1000.5 -60 1000.5 0 0", "gamemode creative");

        sectionsFour(mc, startingGuiScale);

        section("end");
        step(1, () -> setGuiScale(startingGuiScale));
        step(5, () -> {
            LOGGER.info("[OMORITEST] DONE, {} failure(s)", failures);
            // Closing sometimes hangs while the world saves (a black window): gone anyway after 20 s.
            Thread halt = new Thread(() -> {
                try {
                    Thread.sleep(20_000);
                } catch (InterruptedException e) {
                    return;
                }
                LOGGER.warn("[OMORITEST] still closing after 20 s: halted");
                Runtime.getRuntime().halt(0);
            }, "omoritest-halt");
            halt.setDaemon(true);
            halt.start();
            mc.stop();
        });

        NeoForge.EVENT_BUS.addListener(this::onClientTick);
        NeoForge.EVENT_BUS.addListener(OmoriTestMod::skipExperimentalWarning);
        NeoForge.EVENT_BUS.addListener(OmoriTestMod::quietAway);
    }

    private void sectionsFour(Minecraft mc, int startingGuiScale) {
        section("beach_pier");
        // NORTH COAST (map 90): the shore round its pier moving on both sides; its rocks at the sides standing whole.
        float beachY = HsWorld.placement(90).y();
        commands(1, "class @s omori", "gamemode spectator", "vastforest unlock all", "time set noon", forestTp(90, 9.5F, 16.5F, beachY + 8, 180, 50));
        step(1, () -> mc.options.hideGui = true);
        step(60, () -> screenshot("omoritest_beach_pier_bulge_0.png"));
        step(4, () -> screenshot("omoritest_beach_pier_bulge_1.png"));
        step(4, () -> screenshot("omoritest_beach_pier_bulge_2.png"));
        commands(1, forestTp(90, 6, 15, beachY + 4, 135, 15));
        step(40, () -> screenshot("omoritest_beach_rocks_west.png"));
        commands(1, forestTp(90, 13, 15, beachY + 4, -135, 15));
        step(40, () -> screenshot("omoritest_beach_rocks_east.png"));
        commands(1, forestTp(90, 3.5F, 14, beachY + 2.6F, 160, 10));
        step(40, () -> screenshot("omoritest_beach_rocks_west_near.png"));
        commands(1, forestTp(90, 16.5F, 14, beachY + 2.6F, -160, 10));
        step(40, () -> screenshot("omoritest_beach_rocks_east_near.png"));
        commands(1, forestTp(90, 9.5F, 2, beachY + 5, 0, 25));
        step(40, () -> screenshot("omoritest_beach_from_sea.png"));
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival");

        section("foggy_pier");
        // The FOGGY BRIDGE's pier (map 326) with "Mari?" (headspace/FoggyPier): its walkway north to its end not there at
        // first; through the door of smoke with her, the door and its walkway there while in OMORI's sight, then gone;
        // walking about with her, her lines in turn (OMORI still while she speaks; HECTOR out of her pocket, his "..."
        // slowly with his face, into the IMPORTANT things); with the last both walkways there again; at the pier's end the
        // figure on the platform turns, looks at OMORI and fades away, KEY R behind OMORI.
        HsWorld.Placement pierAt = HsWorld.placement(326), eastAt = HsWorld.placement(101);
        commands(1, "class @s omori", "gamemode survival", "vastforest unlock all", "mari reset", "mari pier none", "pocket @s take hector",
                "keys @s take R", "effect give @s minecraft:resistance 900 4 true", "effect give @s minecraft:saturation 900 1 true", "time set noon",
                forestTp(326, 17.5F, 19.5F, pierAt.y() + 1, 180, 10));
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);
        until(60, "the pier at first: its walkway north to its end not there (its part drawn without it)", () ->
                (com.omori.omorimod.client.FoggyPierClient.variant(326, 16, 16) & 1) != 0 && !com.omori.omorimod.client.FoggyPierClient.wayGoneForTests());
        step(5, () -> mc.options.keyUp.setDown(true));
        step(30, () -> mc.options.keyUp.setDown(false));
        serverCheck(2, "...walked into: a wall where it isn't", player -> {
            LOGGER.info("[OMORITEST] walking north from the maze's top walkway: at row {}", Headspace.tileY(326, player.getZ()));
            return Headspace.tileY(326, player.getZ()) > 18.9F;
        });
        // (From over the maze's top walkway: where the walkway north would be, the sea; within the fog.)
        commands(1, "gamemode spectator", forestTp(326, 17.5F, 22.5F, pierAt.y() + 6, 180, 30));
        step(1, () -> mc.options.hideGui = true);
        step(40, () -> screenshot("omoritest_pier_before_above.png"));
        step(1, () -> mc.options.hideGui = false);
        // Onto the pier through the EAST FOREST BRIDGE's door of smoke, "Mari?" following.
        commands(1, "gamemode survival", forestTp(101, 73.5F, 2.5F, eastAt.y() + 1, 180, 10));
        java.util.UUID[] pierMari = {null};
        serverCheck(20, "(\"Mari?\" following OMORI on the EAST FOREST BRIDGE)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.summonFor(player);
            if (mari == null) return false;
            mari.teleportTo(player.getX(), player.getY(), player.getZ() + 2);
            pierMari[0] = mari.getUUID();
            return true;
        });
        serverCheck(5, "(OMORI into the bridge's way north)", player -> {
            player.teleportTo(player.serverLevel(), eastAt.blockX(73) + 1, eastAt.y() + 1, eastAt.blockZ(0) + 1, 180, 10);
            return true;
        });
        serverUntil(80, "through the door with \"Mari?\": on the pier, she just behind OMORI; its door to go once out of sight", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            boolean ok = Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 326 && mari != null && mari.getUUID().equals(pierMari[0])
                    && mari.distanceTo(player) < 4 && com.omori.omorimod.headspace.FoggyPier.stage(player) == com.omori.omorimod.headspace.FoggyPier.Stage.ARRIVED;
            if (ok) LOGGER.info("[OMORITEST] on the pier at {}, {} with \"Mari?\"", Headspace.tileX(326, player.getX()), Headspace.tileY(326, player.getZ()));
            return ok;
        });
        // Its door in sight (from the maze's south walkway, looking its way): still there.
        serverCheck(30, "(on the maze's south walkway, looking at the door; \"Mari?\" by OMORI)", player -> {
            player.teleportTo(player.serverLevel(), pierAt.blockX(21) + 1, pierAt.y() + 1, pierAt.blockZ(35) + 1, 45, 15);
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            if (mari != null) mari.teleportTo(pierAt.blockX(22) + 1, pierAt.y() + 1, pierAt.blockZ(35) + 1);
            return true;
        });
        step(30, () -> check("the door in sight: the way back still there", com.omori.omorimod.client.FoggyPierClient.waySeenForTests()
                && com.omori.omorimod.client.FoggyPierClient.stage() == com.omori.omorimod.headspace.FoggyPier.Stage.ARRIVED
                && !com.omori.omorimod.client.FoggyPierClient.wayGoneForTests()));
        step(1, () -> mc.options.hideGui = true);
        step(1, () -> screenshot("omoritest_pier_door_in_sight.png"));
        step(1, () -> mc.options.hideGui = false);
        // Turned away from it: out of sight, gone.
        serverCheck(1, "(OMORI turned away from it)", player -> {
            player.teleportTo(player.serverLevel(), player.getX(), player.getY(), player.getZ(), -135, 10);
            return true;
        });
        serverUntil(60, "out of OMORI's sight: the way back gone (lost on the pier)", player ->
                com.omori.omorimod.headspace.FoggyPier.stage(player) == com.omori.omorimod.headspace.FoggyPier.Stage.LOST);
        serverCheck(1, "...its walkway a wall for OMORI and \"Mari?\"", player -> {
            BlockPos p = new BlockPos(pierAt.blockX(17), pierAt.y() + 1, pierAt.blockZ(37));
            var state = player.level().getBlockState(p);
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            boolean wall = !state.getCollisionShape(player.level(), p, net.minecraft.world.phys.shapes.CollisionContext.of(player)).isEmpty();
            boolean mariWall = mari != null && !state.getCollisionShape(player.level(), p, net.minecraft.world.phys.shapes.CollisionContext.of(mari)).isEmpty();
            LOGGER.info("[OMORITEST] the way back's block {}: a wall for OMORI {}, for \"Mari?\" {}", state, wall, mariWall);
            return wall && mariWall;
        });
        until(20, "...its part drawn without it, its door of smoke gone", () -> (com.omori.omorimod.client.FoggyPierClient.variant(326, 16, 32) & 2) != 0
                && com.omori.omorimod.client.FoggyPierClient.wayGoneForTests());
        commands(1, "gamemode spectator", forestTp(326, 17.5F, 32.5F, pierAt.y() + 6, 0, 30));
        step(1, () -> mc.options.hideGui = true);
        step(40, () -> screenshot("omoritest_pier_lost_above.png"));
        commands(1, forestTp(326, 17.5F, 31.5F, pierAt.y() + 3, 0, 15));
        step(40, () -> screenshot("omoritest_pier_lost_where_door_was.png"));
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival", forestTp(326, 17.5F, 35.5F, pierAt.y() + 1, -90, 5));
        serverCheck(2, "(\"Mari?\" behind OMORI)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            if (mari != null) mari.teleportTo(pierAt.blockX(16) + 1, pierAt.y() + 1, pierAt.blockZ(35) + 1);
            return true;
        });
        // Walking back and forth along the maze's south walkway: each of her lines in turn.
        String[][] pierLines = {{"pier.0"}, {"pier.1"}, {"pier.2"}, {"pier.3.0", "pier.3.1"}, {"pier.4.0", "pier.4.hector", "pier.4.1", "pier.4.got"}, {"pier.5"}};
        for (int n = 0; n < pierLines.length; n++) {
            String beat = "pier." + n;
            String[] lines = pierLines[n];
            step(1, () -> mc.options.keyUp.setDown(true));
            until(1500, "walking on with \"Mari?\": her line " + n, () -> {
                var p = mc.player;
                float tx = Headspace.tileX(326, p.getX());
                if (tx > 26) p.setYRot(90);
                if (tx < 7) p.setYRot(-90);
                return scene() != null && scene().stateForTests().startsWith(beat + " ");
            });
            step(1, () -> mc.options.keyUp.setDown(false));
            for (String line : lines) {
                String key = "headspace.omori.story." + line;
                until(200, "...\"" + line + "\"", () -> sceneLineIs(key));
                if (line.equals("pier.4.hector")) {
                    step(12, () -> {
                        int typed = scene() == null ? -1 : scene().typedForTests();
                        Component speaker = scene() == null ? null : scene().speaker();
                        LOGGER.info("[OMORITEST] HECTOR's line: speaker {}, {} letter(s) typed after 12 ticks, face {}", speaker == null ? null : speaker.getString(),
                                typed, com.omori.omorimod.client.MariFaces.other(scene().line()));
                        check("HECTOR says it, with his face, slowly (a dot or two typed after 12 ticks, not all three)", speaker != null
                                && speaker.getString().equals("HECTOR") && com.omori.omorimod.client.MariFaces.other(scene().line()) != null && typed >= 1 && typed < 3);
                    });
                    step(1, () -> screenshot("omoritest_pier_hector.png"));
                }
                if (line.equals("pier.4.got")) {
                    serverCheck(1, "HECTOR in OMORI's IMPORTANT things", player -> com.omori.omorimod.pocket.PocketUtil.get(player)
                            .count(com.omori.omorimod.pocket.PocketItem.HECTOR) == 1);
                    step(10, () -> screenshot("omoritest_pier_hector_got.png"));
                }
                if (line.equals("pier.5")) {
                    step(20, () -> screenshot("omoritest_pier_see_something.png"));
                    serverCheck(1, "with her last line, both walkways there again", player ->
                            com.omori.omorimod.headspace.FoggyPier.stage(player) == com.omori.omorimod.headspace.FoggyPier.Stage.FOUND);
                }
                if (line.equals("pier.0") || line.equals("pier.3.1")) {
                    step(10, () -> screenshot("omoritest_" + line.replace('.', '_') + ".png"));
                }
                advance(key);
            }
        }
        until(60, "...drawn there again (its door too)", () -> com.omori.omorimod.client.FoggyPierClient.variant(326, 16, 16) == 0
                && com.omori.omorimod.client.FoggyPierClient.variant(326, 16, 32) == 0 && !com.omori.omorimod.client.FoggyPierClient.wayGoneForTests());
        // To the pier's end: the figure on the platform.
        commands(1, forestTp(326, 17.5F, 19.5F, pierAt.y() + 1, 180, 0));
        serverCheck(2, "(\"Mari?\" behind OMORI)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            if (mari != null) mari.teleportTo(pierAt.blockX(19) + 1, pierAt.y() + 1, pierAt.blockZ(19) + 1);
            return true;
        });
        step(20, () -> mc.options.hideGui = true);
        step(1, () -> screenshot("omoritest_pier_reach.png"));
        step(1, () -> mc.options.hideGui = false);
        step(1, () -> mc.options.keyUp.setDown(true));
        until(100, "walked to the pier's end (its walkway there now): the figure on the platform", () ->
                scene() != null && scene().stateForTests().startsWith("pier_figure "));
        step(1, () -> mc.options.keyUp.setDown(false));
        step(4, () -> screenshot("omoritest_pier_figure_0.png"));
        until(30, "...it turns (left)", () -> com.omori.omorimod.client.FoggyPierClient.figureDirForTests() == 4);
        step(3, () -> screenshot("omoritest_pier_figure_1.png"));
        until(30, "...it looks at OMORI", () -> com.omori.omorimod.client.FoggyPierClient.figureDirForTests() == 2);
        step(5, () -> screenshot("omoritest_pier_figure_2.png"));
        until(40, "...it fades away", () -> com.omori.omorimod.client.FoggyPierClient.figureAlpha() < 0.7F);
        step(1, () -> screenshot("omoritest_pier_figure_3.png"));
        serverUntil(80, "...gone: KEY R just behind OMORI", player -> {
            var keys = player.level().getEntitiesOfClass(com.omori.omorimod.hangman.KeyEntity.class, player.getBoundingBox().inflate(3),
                    k -> k.letter() == 'R');
            return com.omori.omorimod.headspace.FoggyPier.stage(player) == com.omori.omorimod.headspace.FoggyPier.Stage.DONE && !keys.isEmpty();
        });
        step(5, () -> {
            mc.player.setYRot(0);
            mc.player.setXRot(35);
            mc.options.hideGui = true;
        });
        step(10, () -> screenshot("omoritest_pier_key_behind.png"));
        step(1, () -> mc.options.hideGui = false);
        serverCheck(1, "the way back a walkway again (no wall)", player -> {
            BlockPos p = new BlockPos(pierAt.blockX(17), pierAt.y() + 1, pierAt.blockZ(37));
            return player.level().getBlockState(p).getCollisionShape(player.level(), p, net.minecraft.world.phys.shapes.CollisionContext.of(player)).isEmpty();
        });
        commands(1, "mari reset", "mari pier none", "pocket @s take hector", "keys @s take R", "kill @e[type=omori:key,distance=..20]", "effect clear @s");
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);

        section("train_stairs");
        // (Where map 103's ground had OMORI's stairs drawn flat, by the way to the TRAIN STATION: grass.)
        commands(1, "class @s omori", "gamemode spectator", "vastforest unlock all", "time set noon",
                forestTp(103, 17.5F, 19.5F, HsWorld.placement(103).y() + 9, 180, 40));
        step(1, () -> mc.options.hideGui = true);
        step(60, () -> screenshot("omoritest_train_stairs_gone.png"));
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival");

        section("hector_whispers");
        // HECTOR in OMORI's IMPORTANT things (hector/Hector): "someone is near" (another player within 200 blocks) and
        // "someone is watching" (one looking at OMORI, nothing in between), in his small voice with his face, each once
        // every 30 s; not with what he tells turned off (OMORI menu: POCKET, IMPORTANT, HECTOR), nor in a fight with a player.
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral", "pocket @s take kite", "pocket @s take hector",
                "pocket @s give hector", "hector set near on", "hector set watching on", "hector cooldown reset",
                "execute in minecraft:overworld run fill 995 -60 1003 1006 -56 1007 air", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        net.neoforged.neoforge.common.util.FakePlayer[] someone = {null};
        serverCheck(30, "nobody else about: HECTOR says nothing", player -> com.omori.omorimod.hector.Hector.near(player) == null
                && com.omori.omorimod.hector.Hector.cooldownLeft(player, com.omori.omorimod.hector.Hector.Line.NEAR) == 0);
        serverCheck(1, "(another player 60 blocks off, looking away)", player -> {
            someone[0] = net.neoforged.neoforge.common.util.FakePlayerFactory.get(player.serverLevel(),
                    new com.mojang.authlib.GameProfile(java.util.UUID.fromString("00000000-0000-0000-0000-0000000004ec"), "Someone"));
            someone[0].moveTo(1000.5, -60, 1060.5, 0, 0);
            if (!player.serverLevel().players().contains(someone[0])) player.serverLevel().players().add(someone[0]);
            return true;
        });
        until(40, "someone within 200 blocks: HECTOR says \"someone is near\"", () -> boxSays("headspace.omori.hector.near"));
        step(4, () -> screenshot("omoritest_hector_near.png"));
        serverCheck(1, "...not again for 30 s", player -> com.omori.omorimod.hector.Hector.cooldownLeft(player, com.omori.omorimod.hector.Hector.Line.NEAR) > 500);
        serverCheck(1, "(they come and look at OMORI, 10 blocks off)", player -> {
            someone[0].moveTo(1000.5, -60, 1010.5, 180, 0);
            com.omori.omorimod.hector.Hector.resetCooldowns(player);
            return true;
        });
        until(40, "looked at: HECTOR says \"someone is watching\"", () -> boxSays("headspace.omori.hector.watching"));
        step(4, () -> screenshot("omoritest_hector_watching.png"));
        commands(1, "execute in minecraft:overworld run fill 998 -60 1005 1003 -56 1005 stone", "hector cooldown reset");
        until(60, "...a wall in between: not watching, only near", () -> boxSays("headspace.omori.hector.near"));
        serverCheck(1, "...(nobody watching)", player -> com.omori.omorimod.hector.Hector.watching(player) == null);
        commands(1, "execute in minecraft:overworld run fill 998 -60 1005 1003 -56 1005 air", "hector set near off", "hector set watching off", "hector cooldown reset");
        serverCheck(40, "both turned off: HECTOR says nothing", player ->
                com.omori.omorimod.hector.Hector.cooldownLeft(player, com.omori.omorimod.hector.Hector.Line.NEAR) == 0
                        && com.omori.omorimod.hector.Hector.cooldownLeft(player, com.omori.omorimod.hector.Hector.Line.WATCHING) == 0);
        commands(1, "hector set near on", "hector set watching on", "hector cooldown reset");
        serverCheck(1, "(the other player hits OMORI)", player -> {
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().playerAttack(someone[0]), 1);
            // (His lines ready again from here: none said just before the hit.)
            com.omori.omorimod.hector.Hector.resetCooldowns(player);
            return com.omori.omorimod.battle.OmoriBattle.inPlayerCombat(player);
        });
        serverCheck(40, "in a fight with another player: HECTOR says nothing", player -> {
            LOGGER.info("[OMORITEST] in the fight: in player combat {} near cooldown {} watching cooldown {}", com.omori.omorimod.battle.OmoriBattle.inPlayerCombat(player),
                    com.omori.omorimod.hector.Hector.cooldownLeft(player, com.omori.omorimod.hector.Hector.Line.NEAR),
                    com.omori.omorimod.hector.Hector.cooldownLeft(player, com.omori.omorimod.hector.Hector.Line.WATCHING));
            return com.omori.omorimod.hector.Hector.cooldownLeft(player, com.omori.omorimod.hector.Hector.Line.NEAR) == 0
                    && com.omori.omorimod.hector.Hector.cooldownLeft(player, com.omori.omorimod.hector.Hector.Line.WATCHING) == 0;
        });
        serverCheck(1, "(gone)", player -> {
            player.serverLevel().players().remove(someone[0]);
            return true;
        });
        // His choices in the OMORI menu: POCKET, IMPORTANT, HECTOR.
        step(60, () -> mc.setScreen(new com.omori.omorimod.client.OmoriMenuScreen()));
        int[] menuKeys = {GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_Z};
        for (int key : menuKeys) {
            step(3, () -> mc.screen.keyPressed(key, 0, 0));
        }
        step(5, () -> screenshot("omoritest_hector_menu.png"));
        step(1, () -> mc.screen.keyPressed(GLFW.GLFW_KEY_Z, 0, 0));
        step(3, () -> mc.screen.keyPressed(GLFW.GLFW_KEY_DOWN, 0, 0));
        step(3, () -> mc.screen.keyPressed(GLFW.GLFW_KEY_Z, 0, 0));
        step(5, () -> screenshot("omoritest_hector_menu_off.png"));
        serverCheck(5, "in the menu: \"someone near\" and \"someone watching\" each turned off (the server keeps it)", player -> {
            var s = com.omori.omorimod.hector.Hector.settings(player);
            LOGGER.info("[OMORITEST] HECTOR tells: near {}, watching {}", s.near(), s.watching());
            return !s.near() && !s.watching();
        });
        step(1, () -> mc.screen.keyPressed(GLFW.GLFW_KEY_Z, 0, 0));
        serverCheck(5, "...on again", player -> !com.omori.omorimod.hector.Hector.settings(player).near()
                && com.omori.omorimod.hector.Hector.settings(player).watching());
        step(1, () -> mc.setScreen(null));
        commands(1, "hector set near on", "hector set watching on", "hector say near");
        until(20, "/hector say near: his line at once", () -> boxSays("headspace.omori.hector.near"));
        // Not in WHITE SPACE: someone there, near, looking at OMORI, and he says nothing.
        serverCheck(1, "(to WHITE SPACE, no arrival; someone there)", player -> {
            WhiteSpace.skipNextArrival(player);
            WhiteSpace.send(player);
            com.omori.omorimod.hector.Hector.resetCooldowns(player);
            var whiteSpace = player.serverLevel();
            someone[0] = net.neoforged.neoforge.common.util.FakePlayerFactory.get(whiteSpace,
                    new com.mojang.authlib.GameProfile(java.util.UUID.fromString("00000000-0000-0000-0000-0000000004ec"), "Someone"));
            someone[0].moveTo(player.getX(), player.getY(), player.getZ() + 6, 180, 0);
            if (!whiteSpace.players().contains(someone[0])) whiteSpace.players().add(someone[0]);
            return WhiteSpace.isIn(player.level()) && com.omori.omorimod.hector.Hector.near(player) != null;
        });
        serverCheck(40, "in WHITE SPACE: HECTOR says nothing (someone near and watching all the same)", player ->
                com.omori.omorimod.hector.Hector.cooldownLeft(player, com.omori.omorimod.hector.Hector.Line.NEAR) == 0
                        && com.omori.omorimod.hector.Hector.cooldownLeft(player, com.omori.omorimod.hector.Hector.Line.WATCHING) == 0);
        serverCheck(1, "(gone; out of WHITE SPACE)", player -> {
            player.serverLevel().players().remove(someone[0]);
            WhiteSpace.leave(player);
            return true;
        });
        commands(1, "pocket @s take hector", "hector cooldown reset");

        section("omori_sits");
        // OMORI sits down on the ground after ten seconds still in WHITE SPACE or at a picnic (sit/Sitting; client/SitClient):
        // squatting, then its legs out in front of it, its hands in its lap, its own eyes lower; up at once as it moves.
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral", "mari reset");
        serverCheck(1, "(to WHITE SPACE: no arrival)", player -> {
            WhiteSpace.skipNextArrival(player);
            return true;
        });
        commands(1, "whitespace @s");
        step(20, () -> {
            if (mc.screen != null) mc.setScreen(null);
        });
        serverCheck(1, "in WHITE SPACE, on its feet", player -> WhiteSpace.isIn(player.level()) && !com.omori.omorimod.sit.Sitting.sitting(player));
        serverCheck(150, "still 7.5 s: not sat yet", player -> {
            LOGGER.info("[OMORITEST] still for {} ticks", com.omori.omorimod.sit.Sitting.stillFor(player));
            return !com.omori.omorimod.sit.Sitting.sitting(player);
        });
        serverUntil(80, "still 10 s: OMORI sits down", com.omori.omorimod.sit.Sitting::sitting);
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(10, () -> screenshot("omoritest_sit_squat.png"));
        step(16, () -> {
            check("...sat on its client too, its knees bending (BentLimbs)", com.omori.omorimod.client.SitClient.amount(mc.player, 1) >= 0.99F
                    && com.omori.omorimod.client.DefeatClient.bends(mc.player) != null);
            screenshot("omoritest_sit_whitespace_front.png");
        });
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        step(10, () -> screenshot("omoritest_sit_whitespace_back.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        step(4, () -> {
            double eye = mc.gameRenderer.getMainCamera().getPosition().y - mc.player.getY();
            LOGGER.info("[OMORITEST] sat: its eyes {} over its feet", eye);
            check("...its own eyes lower (first person)", eye < mc.player.getEyeHeight() - 0.4);
            screenshot("omoritest_sit_whitespace_first.png");
        });
        step(1, () -> {
            mc.options.hideGui = true;
            cameraAt(sideOf(mc.player, 2.4, 0.9, 0.3), mc.player.position().add(0, 0.45, 0));
        });
        step(5, () -> screenshot("omoritest_sit_whitespace_side.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        step(1, () -> mc.options.keyUp.setDown(true));
        step(2, () -> check("moving: up at once (its client)", !com.omori.omorimod.client.SitClient.sitting(mc.player)));
        step(4, () -> mc.options.keyUp.setDown(false));
        serverCheck(2, "...and for everyone (the server)", player -> !com.omori.omorimod.sit.Sitting.sitting(player));
        step(4, () -> check("...on its feet", com.omori.omorimod.client.SitClient.amount(mc.player, 1) == 0));
        // By one of the Vast Forest's picnics (the PLAYGROUND's): the same.
        commands(1, "whitespace @s leave", forestTp(92, 13.5F, 18.5F, 1, 135, 10));
        serverCheck(30, "by the PLAYGROUND's picnic: where OMORI may sit", player -> com.omori.omorimod.sit.Sitting.atPicnic(player)
                && com.omori.omorimod.sit.Sitting.canSit(player));
        serverUntil(220, "still 10 s there: OMORI sits down", com.omori.omorimod.sit.Sitting::sitting);
        step(22, () -> {
            mc.options.hideGui = true;
            cameraAt(sideOf(mc.player, 3, 1.3, 0.5), mc.player.position().add(0, 0.4, 0));
        });
        step(5, () -> screenshot("omoritest_sit_picnic.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        step(1, () -> mc.options.keyJump.setDown(true));
        step(3, () -> mc.options.keyJump.setDown(false));
        serverCheck(3, "jumping: up again", player -> !com.omori.omorimod.sit.Sitting.sitting(player));
        commands(1, "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        serverCheck(30, "...and not in the Overworld (nor WHITE SPACE, nor a picnic)", player -> !com.omori.omorimod.sit.Sitting.canSit(player));

        section("mari_gathers");
        // "Mari?"'s fight at her picnic (headspace/MariPicnic; client/MariPoses): to her basket, down on one knee by it, her
        // right arm in it rummaging, out with a thing in her hand, up again; each thing thrown overarm, her arm back first.
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral", "mari reset", forestTp(92, 30, 30, 1, 180, 10));
        step(30, () -> WhiteSpaceSceneScreen.speed = 10);
        serverCheck(1, "(\"Mari?\" following)", player -> com.omori.omorimod.headspace.MariStory.summonFor(player) != null);
        step(20, () -> { });
        serverCheck(1, "(her picnic made at once)", player -> com.omori.omorimod.headspace.MariPicnic.makeForTests(player, maris(player).get(0)));
        serverCheck(5, "(OMORI in it, away from her basket)", player -> {
            var p = picnics(player).get(0);
            player.connection.teleport(p.getX() + (p.alongX() ? 2 : 0), p.getY(), p.getZ() + (p.alongX() ? 0 : 2), 0, 0);
            return true;
        });
        serverCheck(2, "at her picnic: where OMORI may sit too", com.omori.omorimod.sit.Sitting::atPicnic);
        net.neoforged.neoforge.common.util.FakePlayer[] gatherBully = {null};
        serverCheck(1, "a bully hits OMORI: her fight", player -> {
            var level = player.serverLevel();
            var p = picnics(player).get(0);
            Vec3 out = outsidePicnic(player, p);
            player.connection.teleport(out.x, out.y, out.z, 0, 0);
            gatherBully[0] = net.neoforged.neoforge.common.util.FakePlayerFactory.get(level,
                    new com.mojang.authlib.GameProfile(java.util.UUID.fromString("00000000-0000-0000-0000-00000000b011"), "Bully"));
            Vec3 away = p.position().subtract(out).multiply(1, 0, 1).normalize().scale(7);
            gatherBully[0].moveTo(p.getX() + away.x, p.getY(), p.getZ() + away.z, 0, 0);
            if (!level.players().contains(gatherBully[0])) level.players().add(gatherBully[0]);
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().playerAttack(gatherBully[0]), 2);
            return com.omori.omorimod.headspace.MariPicnic.state(maris(player).get(0)).fighting();
        });
        int[] going = {0};
        serverUntil(140, "...to her basket: down on one knee by it", player -> {
            var mari = maris(player).get(0);
            var p = picnics(player).get(0);
            if (going[0]++ % 10 == 0 || mari.gatherAt() >= 0) {
                LOGGER.info("[OMORITEST] to her basket: at {} basket {} nav done {} delta {} kneeling {}", mari.position(), p.basket(),
                        mari.getNavigation().isDone(), mari.getDeltaMovement(), mari.gatherAt() >= 0);
            }
            return mari.gatherAt() >= 0;
        });
        step(1, () -> {
            var mari = clientMari();
            var picnic = mari == null ? null : mc.level.getEntitiesOfClass(com.omori.omorimod.headspace.PicnicEntity.class,
                    mari.getBoundingBox().inflate(8)).stream().findFirst().orElse(null);
            if (picnic == null) return;
            mc.options.hideGui = true;
            // From her side (the one away from her MAILBOX, if it is there), a little ahead of her, over her.
            Vec3 ahead = picnic.basket().subtract(mari.position()).multiply(1, 0, 1).normalize(), side = new Vec3(-ahead.z, 0, ahead.x);
            Vec3 mailbox = mc.level.getEntitiesOfClass(com.omori.omorimod.headspace.MariMailboxEntity.class, mari.getBoundingBox().inflate(8))
                    .stream().findFirst().map(net.minecraft.world.entity.Entity::position).orElse(null);
            if (mailbox != null && mailbox.subtract(mari.position()).dot(side) > 0) side = side.scale(-1);
            cameraAt(mari.position().add(side.scale(3.4)).add(ahead.scale(0.6)).add(0, 1.7, 0), mari.position().add(ahead.scale(0.45)).add(0, 0.5, 0));
        });
        step(7, () -> screenshot("omoritest_mari_gather_kneel.png"));
        step(6, () -> {
            var mari = clientMari();
            check("knelt, her arm in the basket: her knees and elbows bending (BentLimbs), lower",
                    mari != null && com.omori.omorimod.client.DefeatClient.bends(mari) != null
                            && com.omori.omorimod.client.MariPoses.drop(mari, 1) > 0.2F);
            screenshot("omoritest_mari_gather_rummage.png");
        });
        step(10, () -> {
            var mari = clientMari();
            check("...out with a thing in her hand", mari != null && !mari.getMainHandItem().isEmpty());
            screenshot("omoritest_mari_gather_out.png");
        });
        step(5, () -> screenshot("omoritest_mari_gather_up.png"));
        until(60, "her arm back for a throw, the thing still in her hand", () -> {
            var mari = clientMari();
            return mari != null && mari.gatherAt() < 0 && mari.throwAt() >= 0 && mc.level.getGameTime() >= mari.throwAt() - 1
                    && !mari.getMainHandItem().isEmpty();
        });
        step(0, () -> screenshot("omoritest_mari_throw_back.png"));
        step(2, () -> screenshot("omoritest_mari_throw_over.png"));
        serverCheck(20, "...thrown", player -> com.omori.omorimod.headspace.MariPicnic.state(maris(player).get(0)).thrown() >= 1);
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        serverCheck(1, "(the bully gone)", player -> {
            player.serverLevel().players().remove(gatherBully[0]);
            return true;
        });
        serverUntil(260, "the fight over: nothing in her hand, sat by her basket again", player -> {
            var mari = maris(player).get(0);
            return !com.omori.omorimod.headspace.MariPicnic.state(mari).fighting() && mari.getMainHandItem().isEmpty()
                    && mari.gatherAt() < 0 && mari.isPassenger();
        });
        commands(1, "mari reset");

        section("white_space_chase");
        // Chased into WHITE SPACE (whitespace/WhiteSpaceChase; client/WhiteSpaceChaseClient): OMORI defeated, through its
        // door; someone who isn't an OMORI after it through it (fake players here, each drawn by a stand-in) cuts its
        // arrival short: BLACK SPACE's photo a moment, black, OMORI's face (whoever came hidden right behind its head),
        // the camera drawing back as OMORI turns round, its knife out, whoever came 20 blocks behind it (side by side), the
        // door they came out of open behind them; nobody moving or fighting meanwhile; once (anyone after it later: nothing).
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral", "mari reset",
                "execute in minecraft:overworld run fill 990 -60 990 1010 -55 1010 air",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        step(20, () -> WhiteSpaceIntroScreen.speed = 1);
        commands(1, "kill @s");
        serverCheck(20, "defeated: its door came, for it", player -> {
            var doors = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.battle.WhiteDoorEntity.class, player.getBoundingBox().inflate(12));
            return com.omori.omorimod.battle.OmoriDefeat.active(player) && !doors.isEmpty() && player.getUUID().equals(doors.get(0).cameFor());
        });
        until(200, "...taken through it: its arrival in WHITE SPACE", () -> mc.screen instanceof WhiteSpaceIntroScreen && WhiteSpaceClient.inWhiteSpace());
        step(60, () -> screenshot("omoritest_chase_arrival.png"));
        net.neoforged.neoforge.common.util.FakePlayer[] chasers = {null, null, null};
        serverCheck(1, "someone who isn't an OMORI after it, through its door: cut to at once, they 20 blocks behind it", player -> {
            chasers[0] = chaserIn(player, "00000000-0000-0000-0000-0000000c4a50", "Chaser");
            com.omori.omorimod.whitespace.WhiteSpaceChase.chaserCame(chasers[0], player.getUUID());
            Vec3 spot = com.omori.omorimod.whitespace.WhiteSpaceChase.placeForTests(player, 0);
            LOGGER.info("[OMORITEST] chase: OMORI at {} chaser at {} ({} from it)", player.position(), chasers[0].position(), spot.distanceTo(player.position()));
            return com.omori.omorimod.whitespace.WhiteSpaceChase.startedAt(player) >= 0 && chasers[0].position().distanceTo(spot) < 0.1
                    && Math.abs(spot.distanceTo(player.position()) - 20) < 0.1;
        });
        until(20, "...its arrival cut short, no music, the cinematic's camera", () -> com.omori.omorimod.client.WhiteSpaceChaseClient.running()
                && !(mc.screen instanceof WhiteSpaceIntroScreen) && mc.getCameraEntity() != mc.player
                && !mc.getMusicManager().isPlayingMusic(WhiteSpaceClient.MUSIC));
        step(1, () -> check("...whoever came (not really there here) drawn as a stand-in", mc.level.getEntity(chasers[0].getId())
                instanceof net.minecraft.client.player.RemotePlayer));
        step(0, () -> screenshot("omoritest_chase_cut_flash.png"));
        step(7, () -> screenshot("omoritest_chase_cut_black.png"));
        step(12, () -> {
            var camera = com.omori.omorimod.client.WhiteSpaceChaseClient.cameraForTests();
            Vec3 head = mc.player.position().add(0, 1.72, 0), cam = camera == null ? Vec3.ZERO : camera.position();
            Vec3 toChaser = chasers[0].position().add(0, 1.62, 0).subtract(cam), toHead = head.subtract(cam);
            double angle = Math.toDegrees(Math.acos(toChaser.normalize().dot(toHead.normalize())));
            LOGGER.info("[OMORITEST] face: camera {} from OMORI's head, whoever came {} degrees off it", cam.distanceTo(head), angle);
            check("OMORI's face close, whoever came right behind its head (hidden)", camera != null && cam.distanceTo(head) < 0.9 && angle < 8);
            screenshot("omoritest_chase_face.png");
        });
        step(18, () -> { });
        serverCheck(0, "someone else after it meanwhile: beside the first", player -> {
            chasers[1] = chaserIn(player, "00000000-0000-0000-0000-0000000c4a51", "Another");
            com.omori.omorimod.whitespace.WhiteSpaceChase.chaserCame(chasers[1], player.getUUID());
            return chasers[1].position().distanceTo(com.omori.omorimod.whitespace.WhiteSpaceChase.placeForTests(player, 1)) < 0.1;
        });
        step(1, () -> check("...drawn too", mc.level.getEntity(chasers[1].getId()) instanceof net.minecraft.client.player.RemotePlayer));
        step(1, () -> mc.options.keyUp.setDown(true));
        serverCheck(1, "nobody fights meanwhile", player -> {
            float before = chasers[0].getHealth();
            player.attack(chasers[0]);
            return chasers[0].getHealth() == before;
        });
        step(5, () -> mc.options.keyUp.setDown(false));
        step(8, () -> screenshot("omoritest_chase_turning.png"));
        step(20, () -> screenshot("omoritest_chase_turning_2.png"));
        step(25, () -> {
            check("...OMORI turned round, its arms relaxed (nothing bending), its knife in its hand",
                    com.omori.omorimod.client.WhiteSpaceChaseClient.knifeOut(mc.player) && com.omori.omorimod.client.DefeatClient.bends(mc.player) == null);
            screenshot("omoritest_chase_ready.png");
        });
        until(40, "over: the camera back in OMORI's own eyes", () -> !com.omori.omorimod.client.WhiteSpaceChaseClient.running()
                && mc.getCameraEntity() == mc.player);
        serverCheck(2, "...OMORI where it was (it didn't move), turned round to them; the door they came out of open behind them", player -> {
            Vec3 behind = com.omori.omorimod.whitespace.WhiteSpaceChase.placeForTests(player, 0);
            Vec3 away = behind.subtract(player.position()).normalize();
            var doors = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.battle.WhiteDoorEntity.class,
                    new net.minecraft.world.phys.AABB(behind, behind).inflate(6, 3, 6));
            float yaw = net.minecraft.util.Mth.wrapDegrees(player.getYRot());
            LOGGER.info("[OMORITEST] after the chase: OMORI at {} yaw {} doors {}", player.position(), yaw, doors.stream().map(d -> d.position() + (d.isOpen() ? " open" : "")).toList());
            return player.position().distanceTo(WhiteSpace.SPAWN) < 0.1 && Math.abs(Math.abs(yaw) - 180) < 1 && !doors.isEmpty()
                    && doors.get(0).isOpen() && !doors.get(0).mayGoThrough(player)
                    && doors.get(0).position().subtract(behind).dot(away) > 3;
        });
        serverCheck(1, "anyone after it now that it is over: nothing", player -> {
            long started = com.omori.omorimod.whitespace.WhiteSpaceChase.startedAt(player);
            chasers[2] = chaserIn(player, "00000000-0000-0000-0000-0000000c4a52", "Late");
            com.omori.omorimod.whitespace.WhiteSpaceChase.chaserCame(chasers[2], player.getUUID());
            return com.omori.omorimod.whitespace.WhiteSpaceChase.startedAt(player) == started
                    && !com.omori.omorimod.whitespace.WhiteSpaceChase.playing(player.level());
        });
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        step(10, () -> screenshot("omoritest_chase_after.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        serverCheck(1, "(the fake ones gone)", player -> {
            for (var chaser : chasers) {
                if (chaser != null) player.serverLevel().players().remove(chaser);
            }
            return true;
        });
        step(1, () -> {
            for (var chaser : chasers) {
                if (chaser != null && mc.level != null) mc.level.removeEntity(chaser.getId(), net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            }
        });
        commands(1, "whitespace @s leave");
        // /whitespace chase, to try it alone: from outside WHITE SPACE (its arrival first, cut short a moment later), 3 made
        // up after it, drawn as stand-ins, gone again once it is over.
        commands(1, "whitespace chase 3");
        until(40, "/whitespace chase: to WHITE SPACE, its arrival", () -> mc.screen instanceof WhiteSpaceIntroScreen && WhiteSpaceClient.inWhiteSpace());
        java.util.List<Integer> madeUp = new java.util.ArrayList<>();
        until(160, "...cut short a moment later: 3 after it, each drawn where they stand", () -> {
            var ids = com.omori.omorimod.client.WhiteSpaceChaseClient.chasersForTests();
            if (!com.omori.omorimod.client.WhiteSpaceChaseClient.running() || ids.size() < 3 || mc.screen instanceof WhiteSpaceIntroScreen) return false;
            java.util.Set<String> places = new java.util.HashSet<>();
            for (int id : ids) {
                if (!(mc.level.getEntity(id) instanceof net.minecraft.client.player.RemotePlayer standIn)) return false;
                places.add(standIn.blockPosition().toShortString());
            }
            madeUp.clear();
            madeUp.addAll(ids);
            return places.size() == 3;
        });
        step(95, () -> screenshot("omoritest_chase_command.png"));
        until(40, "...over: its fight on, whoever came still there", () -> !com.omori.omorimod.client.WhiteSpaceChaseClient.running()
                && com.omori.omorimod.client.WhiteSpaceFightMusic.phase() == com.omori.omorimod.whitespace.WhiteSpaceChase.PHASE
                && madeUp.stream().allMatch(id -> mc.level.getEntity(id) != null));
        serverCheck(1, "(they are gone)", player -> {
            com.omori.omorimod.whitespace.WhiteSpaceChase.leaveForTests(player);
            return true;
        });
        until(20, "...gone: its fight over, the stand-ins gone", () -> com.omori.omorimod.client.WhiteSpaceFightMusic.phase() == 0
                && madeUp.stream().allMatch(id -> mc.level.getEntity(id) == null));
        serverCheck(2, "...and the made-up ones gone from WHITE SPACE", player -> player.serverLevel().players().stream()
                .noneMatch(p -> p instanceof net.neoforged.neoforge.common.util.FakePlayer));
        commands(1, "whitespace @s leave");

        section("white_space_fight");
        // After the chase, its fight (WhiteSpaceChase; client/WhiteSpaceFightMusic): OMORI's boss theme ("OMORI") with its
        // first phase's white noise, for everyone in WHITE SPACE, shown as it starts (client/NowPlaying: its record, its
        // title, composer and [----] 0.00-4.13); none who came left in it: it fades away (5 s), quiet (10 s), WHITE SPACE's
        // own comes back up (5 s), shown too. The song info switched off and on again from the pause menu.
        List<String> heard = new ArrayList<>();
        step(1, () -> net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.client.event.sound.PlaySoundEvent event) -> {
                    if (event.getSound() != null) heard.add(event.getSound().getLocation().toString());
                }));
        // ("Mari?" not following: not in front of its camera.)
        commands(1, "mari reset", "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral");
        serverCheck(1, "(to WHITE SPACE, no arrival)", player -> {
            WhiteSpace.skipNextArrival(player);
            return true;
        });
        commands(1, "whitespace @s");
        step(20, () -> {
            if (mc.screen != null) mc.setScreen(null);
            heard.clear();
        });
        // (Watched in third person, from in front: its cutscene from its own camera all the same.)
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        commands(1, "whitespace chase 2");
        until(60, "(chased)", com.omori.omorimod.client.WhiteSpaceChaseClient::running);
        until(60, "in third person (in front of OMORI): its cutscene from its own camera, the way it looks", () -> {
            net.minecraft.world.entity.Entity camera = com.omori.omorimod.client.WhiteSpaceChaseClient.cameraForTests();
            return camera != null && mc.getCameraEntity() == camera && seenFrom(camera.position(), camera.getLookAngle());
        });
        step(30, () -> screenshot("omoritest_fight_chase_third_person.png"));
        until(140, "its end: its fight, OMORI's boss theme and its white noise for everyone there; WHITE SPACE's music waits", () ->
                !com.omori.omorimod.client.WhiteSpaceChaseClient.running() && com.omori.omorimod.client.WhiteSpaceFightMusic.phase() == 1
                        && "fight".equals(com.omori.omorimod.client.WhiteSpaceFightMusic.stateForTests())
                        && heard.contains("omori:music.boss_omori") && heard.contains("omori:music.boss_omori_noise")
                        && !mc.getMusicManager().isPlayingMusic(WhiteSpaceClient.MUSIC));
        until(20, "...shown as it starts: \"OMORI\" (Pedro Silva, 4.13)", () -> "OMORI".equals(com.omori.omorimod.client.NowPlaying.shownForTests()));
        step(1, () -> {
            check("...over: in front of OMORI again (its own camera mode)", mc.getCameraEntity() == mc.player
                    && mc.gameRenderer.getMainCamera().isDetached());
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        });
        step(29, () -> screenshot("omoritest_fight_now_playing.png"));
        step(1, () -> check("...still there 1.5 s in", "OMORI".equals(com.omori.omorimod.client.NowPlaying.shownForTests())));
        until(40, "...away by itself 3 s in", () -> com.omori.omorimod.client.NowPlaying.shownForTests() == null);
        step(10, () -> mc.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true)));
        step(1, () -> check("Escape: up again, over the pause menu", "OMORI".equals(com.omori.omorimod.client.NowPlaying.shownForTests())));
        step(12, () -> screenshot("omoritest_fight_pause_menu.png"));
        step(1, () -> {
            var button = mc.screen.children().stream().filter(c -> c instanceof net.minecraft.client.gui.components.Button b
                    && b.getMessage().getContents() instanceof TranslatableContents t && t.getKey().equals("menu.omori.now_playing")).findFirst();
            button.ifPresent(b -> ((net.minecraft.client.gui.components.Button) b).onPress());
            check("the pause menu's switch: the song info off, away", button.isPresent() && !com.omori.omorimod.OmoriClientConfig.NOW_PLAYING.get()
                    && com.omori.omorimod.client.NowPlaying.shownForTests() == null);
        });
        step(12, () -> screenshot("omoritest_fight_pause_switch.png"));
        step(1, () -> {
            mc.screen.children().stream().filter(c -> c instanceof net.minecraft.client.gui.components.Button b
                    && b.getMessage().getContents() instanceof TranslatableContents t && t.getKey().equals("menu.omori.now_playing"))
                    .findFirst().ifPresent(b -> ((net.minecraft.client.gui.components.Button) b).onPress());
            check("...on again: up again", com.omori.omorimod.OmoriClientConfig.NOW_PLAYING.get()
                    && "OMORI".equals(com.omori.omorimod.client.NowPlaying.shownForTests()));
            mc.setScreen(null);
        });
        step(1, () -> check("...back in the game: away again", com.omori.omorimod.client.NowPlaying.shownForTests() == null));
        serverCheck(5, "(none who came left in it)", player -> {
            com.omori.omorimod.whitespace.WhiteSpaceChase.leaveForTests(player);
            return true;
        });
        until(20, "...its fight over: its music fading away", () -> com.omori.omorimod.client.WhiteSpaceFightMusic.phase() == 0
                && "fading".equals(com.omori.omorimod.client.WhiteSpaceFightMusic.stateForTests()));
        step(110, () -> check("...away after 5 s: quiet, WHITE SPACE's music still waiting", "quiet".equals(com.omori.omorimod.client.WhiteSpaceFightMusic.stateForTests())
                && !mc.getMusicManager().isPlayingMusic(WhiteSpaceClient.MUSIC)));
        step(1, heard::clear);
        until(220, "...10 s quiet, then WHITE SPACE's music coming back up", () -> "back".equals(com.omori.omorimod.client.WhiteSpaceFightMusic.stateForTests())
                && heard.contains("omori:music.white_space"));
        until(20, "...shown too: \"WHITE SPACE\"", () -> "WHITE SPACE".equals(com.omori.omorimod.client.NowPlaying.shownForTests()));
        step(5, () -> screenshot("omoritest_fight_white_space_back.png"));
        commands(1, "whitespace @s leave");
        until(40, "out of WHITE SPACE: nothing more of it", () -> "none".equals(com.omori.omorimod.client.WhiteSpaceFightMusic.stateForTests()));

        section("cinematic_camera");
        // The cinematics whatever the player's camera mode (F5; CameraFix.cinematic, CameraMixin): a cinematic's own camera
        // (a marker) seen from where it is, the way it looks (not 4 blocks behind it, nor turned round); OMORI's eyes
        // turned for a scene (ForestStoryClient.focus, as for a fear showing itself or MARI's picture) seen from them; the
        // player's own mode again once over.
        commands(1, "mari reset", "class @s omori", "gamemode survival", "effect clear @s",
                "execute in minecraft:overworld run fill 990 -60 990 1010 -55 1010 air",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        net.minecraft.world.entity.Marker[] film = {null};
        step(20, () -> {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            film[0] = new net.minecraft.world.entity.Marker(net.minecraft.world.entity.EntityType.MARKER, mc.level);
            film[0].moveTo(mc.player.getX() + 3, mc.player.getY() + 2, mc.player.getZ() - 2, 40, 10);
            film[0].setOldPosAndRot();
            com.omori.omorimod.client.CameraFix.cameraOn(film[0]);
        });
        until(10, "third person, from behind: a cinematic's camera where it is, the way it looks", () -> seenFrom(film[0].position(), film[0].getLookAngle()));
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        until(10, "...from in front: the same, not turned round", () -> seenFrom(film[0].position(), film[0].getLookAngle()));
        step(1, () -> com.omori.omorimod.client.CameraFix.cameraOn(mc.player));
        until(10, "...over: the player's own mode again (in front of it)", () -> mc.gameRenderer.getMainCamera().isDetached());
        Vec3[] lookAt = {null};
        step(1, () -> {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            lookAt[0] = mc.player.getEyePosition().add(-6, 0, 0);
            com.omori.omorimod.client.ForestStoryClient.focus(lookAt[0], 6);
        });
        until(30, "third person: OMORI's eyes turned for a scene, seen from them", () -> seenFrom(mc.player.getEyePosition(), new Vec3(-1, 0, 0)));
        step(1, com.omori.omorimod.client.ForestStoryClient::unfocus);
        until(10, "...over: from behind it again", () -> mc.gameRenderer.getMainCamera().isDetached());
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        sectionsFive(mc);
    }

    private void sectionsFive(Minecraft mc) {
        section("ladder_story");
        // The way up to OTHERWORLD (headspace/LadderStory): afraid of heights in the Vast Forest (not elsewhere), its fear a
        // wall; with "Mari?" there: her words, the fear bursting away, overcome. The ladder, twice as tall as drawn, climbed;
        // near its top, held there: the sky, OBSERVE learned, the sky glitching, "OMORI, watch out!", TV GIRL's house coming
        // down: black; ten seconds; at the playground's picnic by her at a tenth of its HEART, her cookies until it is well,
        // what she says, the camera on the house by the way out; still sat; up: "Wait, OMORI...".
        HsWorld.Placement ladderMap = HsWorld.placement(com.omori.omorimod.headspace.LadderStory.MAP);
        com.omori.omorimod.headspace.HsMap.Thing ladder = Headspace.tallLadder(com.omori.omorimod.headspace.LadderStory.MAP);
        int ladderBottom = Headspace.tallLadderBottom(com.omori.omorimod.headspace.LadderStory.MAP, ladder);
        int ladderTop = com.omori.omorimod.headspace.LadderStory.ladderTop();
        int ladderX = ladderMap.blockX(0) + Math.floorDiv(ladder.left() + ladder.w() / 2, 16), ladderZ = ladderMap.blockZ(0) + Math.floorDiv(ladder.planeZ(), 16);
        double[] heldAt = {0};
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral", "vastforest unlock all", "mari reset",
                "fear @s heights afraid", "fear @s heights afraid world", "effect give @s minecraft:resistance 900 4 true");
        serverCheck(1, "(its story to come; OBSERVE not known)", player -> {
            com.omori.omorimod.headspace.LadderStory.reset(player.server);
            com.omori.omorimod.skill.SkillUtil.revoke(player, com.omori.omorimod.skill.Skill.OBSERVE);
            return !com.omori.omorimod.headspace.LadderStory.fellForTests(player);
        });
        // (Alone: "Mari?" not following it, at her picnic, whatever the world had her doing.)
        serverCheck(1, "(\"Mari?\" not with it)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            if (mari != null && !mari.isPassenger()) {
                mari.setOwner(null);
                mari.setWaitingFor(null);
                mari.getNavigation().stop();
                Vec3 picnic = com.omori.omorimod.headspace.MariStory.picnic();
                mari.moveTo(picnic.x, picnic.y, picnic.z, 0, 0);
            }
            return mari == null || mari.owner() == null;
        });
        commands(1, forestTp(117, 32.5F, 31.9F, ladderBottom, 180, 0));
        step(20, () -> mc.options.keyUp.setDown(true));
        step(40, () -> mc.options.keyUp.setDown(false));
        serverCheck(1, "afraid of heights, alone: no further than its fear's wall (no scene)", player -> {
            float ty = Headspace.tileY(117, player.getZ());
            LOGGER.info("[OMORITEST] at the fear's wall: tile y {}", ty);
            return ty >= 31.49F && ty < 31.8F && com.omori.omorimod.headspace.ForestStory.playing(player) == null;
        });
        step(1, () -> screenshot("omoritest_ladder_afraid.png"));
        serverCheck(1, "(\"Mari?\" following it, by it)", player -> com.omori.omorimod.headspace.MariStory.summonFor(player) != null);
        until(60, "with \"Mari?\" there: her words", () -> sceneLineIs("headspace.omori.story.heights.0"));
        step(40, () -> screenshot("omoritest_ladder_heights_mari.png"));
        advance("headspace.omori.story.heights.0");
        serverUntil(200, "...the fear bursts away: overcome in the Vast Forest (not elsewhere)", player ->
                Headspace.overcome(player, com.omori.omorimod.headspace.HsFear.Kind.HEIGHTS)
                        && !Headspace.overcomeElsewhere(player, com.omori.omorimod.headspace.HsFear.Kind.HEIGHTS));
        step(4, () -> screenshot("omoritest_ladder_heights_burst.png"));
        until(300, "\"You are no longer afraid of heights.\"", () -> sceneLineIs("headspace.omori.story.heights.1"));
        advance("headspace.omori.story.heights.1");
        until(60, "(over)", () -> scene() == null);
        step(1, () -> mc.options.keyUp.setDown(true));
        step(25, () -> mc.options.keyUp.setDown(false));
        serverCheck(1, "...no wall any more: on towards the ladder", player -> Headspace.tileY(117, player.getZ()) < 31.2F);
        serverCheck(1, "the ladder climbable up to its top, twice as tall as drawn (" + (ladderTop - ladderBottom) + " blocks)", player -> {
            var level = player.serverLevel();
            return ladderTop - ladderBottom == ladder.h() * Headspace.TALL_LADDER / 16
                    && level.getBlockState(new BlockPos(ladderX, ladderTop - 1, ladderZ)).is(com.omori.omorimod.headspace.HeadspaceBlocks.LADDER.get())
                    && level.getBlockState(new BlockPos(ladderX, ladderBottom, ladderZ)).is(com.omori.omorimod.headspace.HeadspaceBlocks.LADDER.get());
        });
        // Its foot walked across from either side: none of the drawing's invisible walls beside it.
        commands(1, forestTp(117, 30.6F, 29.75F, ladderBottom, -90, 0));
        step(1, () -> mc.options.keyUp.setDown(true));
        step(30, () -> mc.options.keyUp.setDown(false));
        serverCheck(5, "the ladder's foot walked across from the west (no invisible wall beside it)", player -> {
            LOGGER.info("[OMORITEST] across the ladder's foot eastwards: tile x {}", Headspace.tileX(117, player.getX()));
            return Headspace.tileX(117, player.getX()) > 33.2F;
        });
        commands(1, forestTp(117, 33.6F, 29.75F, ladderBottom, 90, 0));
        step(1, () -> mc.options.keyUp.setDown(true));
        step(30, () -> mc.options.keyUp.setDown(false));
        serverCheck(5, "...and from the east", player -> {
            LOGGER.info("[OMORITEST] across the ladder's foot westwards: tile x {}", Headspace.tileX(117, player.getX()));
            return Headspace.tileX(117, player.getX()) < 31.6F;
        });
        commands(1, forestTp(117, 32.5F, 30.8F, ladderBottom, 180, 0));
        step(1, () -> mc.options.keyUp.setDown(true));
        step(40, () -> mc.options.keyUp.setDown(false));
        serverCheck(1, "...and from in front, straight onto it: climbing (\"Mari?\" not after it)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            LOGGER.info("[OMORITEST] walked to the ladder from in front: tile y {}, {} blocks up; \"Mari?\" at {}", Headspace.tileY(117, player.getZ()),
                    player.getY() - ladderBottom, mari == null ? null : mari.position());
            // (Not up it: on the ground at its foot, or not in its column and no higher than a jump; wherever following
            // OMORI about put her.)
            return player.getY() > ladderBottom + 2 && player.onClimbable() && mari != null && (mari.getY() < ladderBottom + 0.5
                    || mari.getY() < ladderBottom + 1.5 && !com.omori.omorimod.headspace.LadderStory.onTallLadder(mari));
        });
        step(1, () -> {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            mc.options.keyUp.setDown(true);
        });
        step(10, () -> screenshot("omoritest_ladder_climbing.png"));
        step(1, () -> {
            mc.options.keyUp.setDown(false);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        });
        step(5, () -> cameraAt(new Vec3(ladderX + 0.5, ladderBottom + 40, ladderZ + 95), new Vec3(ladderX + 0.5, ladderBottom + 58, ladderZ)));
        step(40, () -> screenshot("omoritest_ladder_tall.png"));
        step(1, () -> cameraAt(null, null));
        // Near its top: held there, the sky.
        commands(1, String.format(java.util.Locale.ROOT, "execute in omori:vast_forest run tp @s %.2f %d %.2f 180 0", ladderMap.blockX(0) + (ladder.left() + ladder.w() / 2.0) / 16,
                ladderTop - com.omori.omorimod.headspace.LadderStory.SKY_BELOW + 2, ladderZ + 0.38));
        until(60, "near its top: its scene (held on the ladder, its eyes going up to the sky)", () -> scene() != null
                && com.omori.omorimod.client.LadderClient.lookingUp());
        step(1, () -> heldAt[0] = mc.player.getY());
        step(100, () -> check("...held there (not falling), looking up", Math.abs(mc.player.getY() - heldAt[0]) < 0.05
                && mc.player.getXRot() < -50));
        int[] waited = {0};
        serverUntil(100, "\"Mari?\" waiting at the ladder's foot meanwhile (not taken up to OMORI)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            Vec3 wait = com.omori.omorimod.headspace.LadderStory.waitingSpot(player);
            if (waited[0]++ % 20 == 0) {
                LOGGER.info("[OMORITEST] \"Mari?\" while OMORI is up the ladder: {} (her spot {})", mari == null ? null : mari.position(), wait);
            }
            return mari != null && wait != null && mari.getY() < ladderBottom + 1.5 && mari.position().distanceTo(wait) < 2.5;
        });
        step(1, () -> screenshot("omoritest_ladder_sky.png"));
        until(100, "\"OMORI remembers the nostalgic feeling of looking at this sky.\"", () -> sceneLineIs("headspace.omori.story.sky.0"));
        advance("headspace.omori.story.sky.0");
        until(60, "\"OMORI learned OBSERVE!\"", () -> sceneLineIs("headspace.omori.story.sky.observe"));
        serverCheck(10, "...OBSERVE learned", player -> com.omori.omorimod.skill.SkillUtil.learned(player).contains(com.omori.omorimod.skill.Skill.OBSERVE));
        step(1, () -> screenshot("omoritest_ladder_observe.png"));
        advance("headspace.omori.story.sky.observe");
        until(300, "the sky glitching harder and harder, a glitched portal opening up there", () -> com.omori.omorimod.client.LadderClient.glitching() > 0.6F
                && com.omori.omorimod.client.LadderClient.portalForTests() > 0.5F);
        step(1, () -> screenshot("omoritest_ladder_glitch.png"));
        until(300, "the house glitching out of the portal", () -> {
            float t = com.omori.omorimod.client.LadderClient.fallen();
            return t > 0.1F && t < 0.35F && com.omori.omorimod.client.LadderClient.portalForTests() > 0.9F;
        });
        step(1, () -> screenshot("omoritest_ladder_portal.png"));
        until(300, "\"OMORI, watch out!\" as TV GIRL's house comes down on it (the portal closing behind it)", () -> sceneLineIs("headspace.omori.story.sky.watch_out")
                && com.omori.omorimod.client.LadderClient.fallen() > 0.55F && com.omori.omorimod.client.LadderClient.portalForTests() < 0.5F);
        step(1, () -> screenshot("omoritest_ladder_tv_falling.png"));
        serverUntil(200, "black: at the playground's picnic, sat by \"Mari?\" (both on its blanket), a tenth of its HEART; the house by the way out", player -> {
            Vec3 seat = com.omori.omorimod.headspace.LadderStory.omoriSeat(), tv = com.omori.omorimod.headspace.LadderStory.tvSpot();
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            return com.omori.omorimod.headspace.LadderStory.fellForTests(player) && player.position().distanceTo(seat) < 0.5
                    && player.getHealth() <= player.getMaxHealth() * 0.11F && com.omori.omorimod.sit.Sitting.sitting(player)
                    && mari != null && mari.distanceTo(player) < 3 && mari.isPassenger() && onBlanket(player.position()) && onBlanket(mari.position())
                    && !player.serverLevel().getEntitiesOfClass(com.omori.omorimod.headspace.TvHouseEntity.class, new AABB(tv, tv).inflate(2)).isEmpty();
        });
        step(300, () -> screenshot("omoritest_ladder_black.png"));
        until(1200, "...the light back: her cookies until it is well, then \"OMORI, are you okay?\"", () -> sceneLineIs("headspace.omori.story.sky.wake.0")
                && mc.player.getHealth() >= mc.player.getMaxHealth() - 0.01F);
        step(30, () -> screenshot("omoritest_ladder_wake.png"));
        advance("headspace.omori.story.sky.wake.0");
        advance("headspace.omori.story.sky.wake.1");
        advance("headspace.omori.story.sky.wake.2");
        step(5, () -> screenshot("omoritest_ladder_wake_3.png"));
        advance("headspace.omori.story.sky.wake.3");
        until(40, "the camera on TV GIRL's house, by the way out", com.omori.omorimod.client.ForestStoryClient::cinematicForTests);
        step(90, () -> screenshot("omoritest_ladder_tv.png"));
        until(300, "over: OMORI still sat", () -> scene() == null);
        serverCheck(5, "...(still sat by \"Mari?\", sat too; its scene over)", player -> com.omori.omorimod.sit.Sitting.sitting(player)
                && com.omori.omorimod.headspace.ForestStory.playing(player) == null && com.omori.omorimod.headspace.MariStory.find(player.server).isPassenger());
        step(10, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(10, () -> screenshot("omoritest_ladder_sat.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        step(1, () -> mc.options.keyLeft.setDown(true));
        step(6, () -> mc.options.keyLeft.setDown(false));
        until(60, "up: \"Wait, OMORI, there's no rush. Take it easy!\"", () -> sceneLineIs("headspace.omori.story.rush.0"));
        step(5, () -> screenshot("omoritest_ladder_rush.png"));
        advance("headspace.omori.story.rush.0");
        until(60, "(over)", () -> scene() == null);
        serverCheck(5, "...\"Mari?\" up from the picnic, following it again", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            return mari != null && !mari.isPassenger() && player.getUUID().equals(mari.owner());
        });
        // TV GIRL's house (over the banana by the way out, its grass block on its left as seen from the playground): touched,
        // it shakes, static on its screen, then TV GIRL looking out (heard), OMORI's eyes on her: she asks where she is;
        // its colour bars again.
        Vec3[] tvAt = {null};
        serverCheck(1, "the house over the banana by the way out, the portal on its left, about the RECYCLING MACHINE's size", player -> {
            Vec3 spot = com.omori.omorimod.headspace.LadderStory.tvSpot(), portal = com.omori.omorimod.headspace.ForestStory.portal();
            var houses = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.headspace.TvHouseEntity.class, new AABB(spot, spot).inflate(32));
            if (houses.size() != 1) {
                return false;
            }
            var house = houses.get(0);
            AABB box = house.getBoundingBox();
            tvAt[0] = house.position();
            LOGGER.info("[OMORITEST] the house at tile {} {} (box {} x {} x {}), the portal at tile {} {}", Headspace.tileX(Headspace.PLAYGROUND, house.getX()),
                    Headspace.tileY(Headspace.PLAYGROUND, house.getZ()), box.getXsize(), box.getYsize(), box.getZsize(),
                    Headspace.tileX(Headspace.PLAYGROUND, portal.x), Headspace.tileY(Headspace.PLAYGROUND, portal.z));
            return house.position().distanceTo(spot) < 0.01 && portal.x - house.getX() > 3 && portal.x - house.getX() < 7
                    && Math.abs(portal.z - house.getZ()) < 2.5 && Math.abs(box.getXsize() - 4) < 0.01 && Math.abs(box.getYsize() - 3.5) < 0.01
                    && Math.abs(house.getYRot() - 180) < 0.1 && house.screen() == com.omori.omorimod.headspace.TvHouseEntity.BARS;
        });
        step(1, () -> check("its sounds known (SE_tv_blip, AMB_tvgirl)",
                mc.getSoundManager().getSoundEvent(ResourceLocation.fromNamespaceAndPath("omori", "headspace.tv_blip")) != null
                        && mc.getSoundManager().getSoundEvent(ResourceLocation.fromNamespaceAndPath("omori", "headspace.tv_girl")) != null));
        step(1, () -> command(String.format(java.util.Locale.ROOT, "execute in omori:vast_forest run tp @s %.2f %.2f %.2f 0 -8",
                tvAt[0].x, tvAt[0].y, tvAt[0].z - 2.6)));
        step(25, () -> check("in front of it, pointing at it", mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit
                && hit.getEntity() instanceof com.omori.omorimod.headspace.TvHouseEntity));
        step(1, () -> {
            var tv = clientTv();
            Vec3 plug = tv == null ? null : com.omori.omorimod.client.TvHouseRenderer.plugAt(tv);
            LOGGER.info("[OMORITEST] its plug at {} (the house at {})", plug, tv == null ? null : tv.position());
            check("its power cord out of its back, unplugged: its plug lying behind it, towards its left (the east, seen from the playground)",
                    plug != null && plug.x - tv.getX() > 1.8 && plug.x - tv.getX() < 3 && plug.z - tv.getZ() > 2 && plug.z - tv.getZ() < 3.2
                            && plug.y - tv.getY() < 0.3);
        });
        step(1, () -> screenshot("omoritest_ladder_tv_near.png"));
        step(1, () -> {
            cameraAt(tvAt[0].add(3, 3.2, -6.5), tvAt[0].add(0, 1.7, 0));
        });
        step(15, () -> screenshot("omoritest_ladder_tv_bars.png"));
        // Its cord as seen coming from the playground (its left, the east), and from behind.
        step(1, () -> cameraAt(tvAt[0].add(6.5, 3.2, -4.5), tvAt[0].add(2, 0.3, 1.8)));
        step(10, () -> screenshot("omoritest_ladder_tv_cord.png"));
        step(1, () -> cameraAt(tvAt[0].add(-1.5, 3.4, 6.2), tvAt[0].add(1.6, 0.2, 1.9)));
        step(10, () -> screenshot("omoritest_ladder_tv_cord_behind.png"));
        step(1, () -> cameraAt(null, null));
        // "Mari?" with OMORI: following it, just behind it.
        serverCheck(1, "\"Mari?\" following OMORI, by it", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            if (mari == null || mari.level() != player.level()) {
                return false;
            }
            mari.setOwner(player.getUUID());
            mari.getNavigation().stop();
            mari.moveTo(player.getX() + 1.2, player.getY(), player.getZ() - 1.2, 0, 0);
            return true;
        });
        step(10, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        until(10, "touched: it shakes, static on its screen as it changes to TV GIRL", () -> {
            var tv = clientTv();
            return tv != null && tv.screen() == com.omori.omorimod.headspace.TvHouseEntity.TV_GIRL
                    && tv.tickCount - tv.shakenAt < com.omori.omorimod.headspace.TvHouseEntity.SHAKE_TICKS
                    && tv.tickCount - tv.switchedAt < com.omori.omorimod.headspace.TvHouseEntity.SWITCH_TICKS;
        });
        step(1, () -> screenshot("omoritest_ladder_tv_static.png"));
        int[] hopTicks = {0};
        until(40, "...OMORI hopping back from it, startled (landing some 3 blocks before its screen's middle)", () -> {
            double ahead = tvAt[0].z - com.omori.omorimod.headspace.TvHouseEntity.SCREEN_OUT - mc.player.getZ(), aside = mc.player.getX() - tvAt[0].x;
            if (++hopTicks[0] % 5 == 0) {
                LOGGER.info("[OMORITEST] OMORI {} blocks before the screen, {} aside (on the ground: {})", ahead, aside, mc.player.onGround());
            }
            return hopTicks[0] > 3 && mc.player.onGround() && ahead > 2.6 && ahead < 3.4 && Math.abs(aside) < 0.4;
        });
        serverCheck(1, "...\"Mari?\" there: their talk to come (beat tv_girl_mari), she at OMORI's side, turned to the screen", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            Vec3 screen = tvAt[0].add(0, com.omori.omorimod.headspace.TvHouseEntity.SCREEN_UP, -com.omori.omorimod.headspace.TvHouseEntity.SCREEN_OUT);
            float toScreen = mari == null ? 0 : (float) Math.toDegrees(Math.atan2(-(screen.x - mari.getX()), screen.z - mari.getZ()));
            LOGGER.info("[OMORITEST] \"Mari?\" at {} yaw {} (to the screen {}), OMORI at {}, beat {}", mari == null ? null : mari.position(),
                    mari == null ? null : mari.getYRot(), toScreen, player.position(), com.omori.omorimod.headspace.ForestStory.playing(player));
            return "tv_girl_mari".equals(com.omori.omorimod.headspace.ForestStory.playing(player)) && mari != null && mari.distanceTo(player) < 2.5
                    && Math.abs(Mth.wrapDegrees(mari.getYRot() - toScreen)) < 20;
        });
        until(90, "TV GIRL on its screen, in her room, heard; OMORI's eyes on her (its own, from in front of it): \"...Hm? Oh! Someone's out there!\" (her name over it)", () -> {
            var tv = clientTv();
            Component speaker = scene() == null ? null : scene().speaker();
            if (tv == null || !sceneLineIs("headspace.omori.story.tv_girl.0") || speaker == null || !speaker.getString().equals("TV GIRL")) {
                return false;
            }
            Vec3 screen = tv.position().add(0, com.omori.omorimod.headspace.TvHouseEntity.SCREEN_UP, -com.omori.omorimod.headspace.TvHouseEntity.SCREEN_OUT);
            Vec3 toScreen = screen.subtract(mc.player.getEyePosition()).normalize();
            return com.omori.omorimod.client.TvHouseRenderer.heardForTests(tv) && mc.player.getLookAngle().dot(toScreen) > 0.98
                    && com.omori.omorimod.client.TvHouseRenderer.actingForTests() != null && !com.omori.omorimod.client.ForestStoryClient.cinematicForTests();
        });
        until(40, "...\"!\" over her as she notices, turned round to it (from her screens), hopping", () -> girlDoes("tv_girl.0", "exclamation")
                && "down".equals(com.omori.omorimod.client.TvHouseRenderer.facingForTests()));
        step(7, () -> screenshot("omoritest_ladder_tv_girl.png"));
        advance("headspace.omori.story.tv_girl.0");
        until(90, "\"You... you're looking right at me, aren't you?\": \"...\", then walking up closer, blushing", () -> girlDoes("tv_girl.1", "blush"));
        step(7, () -> screenshot("omoritest_ladder_tv_girl_closer.png"));
        advance("headspace.omori.story.tv_girl.1");
        until(80, "\"Where... where am I?\": looking about her room (walking off to its left, side on)", () -> girlDoes("tv_girl.2", null)
                && com.omori.omorimod.client.TvHouseRenderer.girlForTests()[0] < 40 && com.omori.omorimod.client.TvHouseRenderer.walkingForTests()
                && "left".equals(com.omori.omorimod.client.TvHouseRenderer.facingForTests()));
        step(1, () -> screenshot("omoritest_ladder_tv_girl_looks.png"));
        until(40, "...then her back to it, looking at her screens", () -> girlDoes("tv_girl.2", null)
                && "up".equals(com.omori.omorimod.client.TvHouseRenderer.facingForTests()) && !com.omori.omorimod.client.TvHouseRenderer.walkingForTests());
        step(1, () -> screenshot("omoritest_ladder_tv_girl_back.png"));
        until(60, "...then off to its right (walking, side on)", () -> girlDoes("tv_girl.2", null) && com.omori.omorimod.client.TvHouseRenderer.walkingForTests()
                && "right".equals(com.omori.omorimod.client.TvHouseRenderer.facingForTests()));
        step(2, () -> screenshot("omoritest_ladder_tv_girl_walks.png"));
        advance("headspace.omori.story.tv_girl.2");
        until(40, "\"Hey, can you tell me where I am?\": \"?\" over her", () -> girlDoes("tv_girl.3", "question"));
        advance("headspace.omori.story.tv_girl.3");
        until(40, "\"Mari?\": \"Hello, are you talking to us?\" (her face and name; TV GIRL startled: \"!\")", () -> girlDoes("tv_girl.with_mari.0", "exclamation")
                && scene().speaker() == null && com.omori.omorimod.client.MariFaces.of(scene().line()) != null);
        step(7, () -> screenshot("omoritest_ladder_tv_mari.png"));
        advance("headspace.omori.story.tv_girl.with_mari.0");
        until(40, "TV GIRL: \"Of course I'm talking to you...\" (cross)", () -> girlDoes("tv_girl.with_mari.1", "angry") && tvGirlSays());
        advance("headspace.omori.story.tv_girl.with_mari.1");
        until(60, "\"Mari?\": a giant television fallen from the sky on the VAST FOREST (TV GIRL: \"...\")", () -> girlDoes("tv_girl.with_mari.2", "silence")
                && com.omori.omorimod.client.MariFaces.of(scene().line()) != null);
        advance("headspace.omori.story.tv_girl.with_mari.2");
        until(40, "TV GIRL: too much coffee (sweating, jittering)", () -> girlDoes("tv_girl.with_mari.3", "sweat") && tvGirlSays());
        step(7, () -> screenshot("omoritest_ladder_tv_girl_coffee.png"));
        advance("headspace.omori.story.tv_girl.with_mari.3");
        until(120, "TV GIRL: how does she get out (pacing about), em... (\"...\")", () -> girlDoes("tv_girl.with_mari.4", "silence") && tvGirlSays());
        advance("headspace.omori.story.tv_girl.with_mari.4");
        until(60, "\"Mari?\": \"I'm Mari, and he's my little bro-\" (TV GIRL: a light bulb)", () -> girlDoes("tv_girl.with_mari.5", "idea"));
        step(7, () -> screenshot("omoritest_ladder_tv_girl_idea.png"));
        advance("headspace.omori.story.tv_girl.with_mari.5");
        until(80, "TV GIRL: \"OMORI?\", a \"players\" tab stuck on \"waiting for server\" (off to a screen at her room's right, her back to us looking at it)",
                () -> girlDoes("tv_girl.with_mari.6", null) && com.omori.omorimod.client.TvHouseRenderer.girlForTests()[0] > 90 && tvGirlSays()
                        && "up".equals(com.omori.omorimod.client.TvHouseRenderer.facingForTests()));
        advance("headspace.omori.story.tv_girl.with_mari.6");
        until(60, "TV GIRL: does anyone know what it all means? (\"?\")", () -> girlDoes("tv_girl.with_mari.7", "question") && tvGirlSays());
        // (The camera's way round to the cord at its own pace.)
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);
        advance("headspace.omori.story.tv_girl.with_mari.7");
        until(120, "the camera round the house to its cord, unplugged behind it", () -> {
            var tv = clientTv();
            Vec3 plug = tv == null ? null : com.omori.omorimod.client.TvHouseRenderer.plugAt(tv);
            if (plug == null) {
                return false;
            }
            var camera = mc.gameRenderer.getMainCamera();
            Vec3 shot = com.omori.omorimod.client.TvHouseRenderer.world(tv, new Vec3(-12, 52, -86));
            org.joml.Vector3f look = camera.getLookVector();
            return com.omori.omorimod.client.ForestStoryClient.cinematicForTests() && camera.getPosition().distanceTo(shot) < 0.3
                    && new Vec3(look.x(), look.y(), look.z()).dot(plug.subtract(camera.getPosition()).normalize()) > 0.9;
        });
        step(1, () -> screenshot("omoritest_ladder_tv_cable.png"));
        until(200, "(over: the camera back in OMORI's eyes)", () -> scene() == null && !com.omori.omorimod.client.ForestStoryClient.cinematicForTests());
        step(1, () -> WhiteSpaceSceneScreen.speed = 10);
        serverUntil(20, "...its colour bars again", player -> player.serverLevel().getEntitiesOfClass(com.omori.omorimod.headspace.TvHouseEntity.class,
                player.getBoundingBox().inflate(8)).stream().allMatch(tv -> tv.screen() == com.omori.omorimod.headspace.TvHouseEntity.BARS));
        until(40, "...TV GIRL no longer heard", () -> clientTv() != null && !com.omori.omorimod.client.TvHouseRenderer.heardForTests(clientTv()));
        // Without "Mari?" (not following OMORI): TV GIRL's own lines only.
        serverCheck(1, "\"Mari?\" no longer following OMORI", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            if (mari != null) {
                mari.setOwner(null);
            }
            return mari != null;
        });
        step(1, () -> command(String.format(java.util.Locale.ROOT, "execute in omori:vast_forest run tp @s %.2f %.2f %.2f 0 -8",
                tvAt[0].x, tvAt[0].y, tvAt[0].z - 2.6)));
        step(20, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        serverUntil(20, "touched again: TV GIRL's lines only (beat tv_girl)", player -> "tv_girl".equals(com.omori.omorimod.headspace.ForestStory.playing(player)));
        until(90, "...\"...Hm? Oh! Someone's out there!\"", () -> sceneLineIs("headspace.omori.story.tv_girl.0"));
        advance("headspace.omori.story.tv_girl.0");
        advance("headspace.omori.story.tv_girl.1");
        advance("headspace.omori.story.tv_girl.2");
        advance("headspace.omori.story.tv_girl.3");
        until(60, "...over after hers (the camera back in OMORI's eyes)", () -> scene() == null && !com.omori.omorimod.client.ForestStoryClient.cinematicForTests());
        serverUntil(20, "...its colour bars again", player -> player.serverLevel().getEntitiesOfClass(com.omori.omorimod.headspace.TvHouseEntity.class,
                player.getBoundingBox().inflate(8)).stream().allMatch(tv -> tv.screen() == com.omori.omorimod.headspace.TvHouseEntity.BARS));
        serverCheck(1, "(\"Mari?\" following OMORI again)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            if (mari != null) {
                mari.setOwner(player.getUUID());
            }
            return mari != null;
        });
        // Its cord: the red hand over its plug now; touched, "Connect to" the world (its name glitched)? NO glitching into
        // YES; OMORI walking its plug to the grass block, plugging it in; everything glitching till it holds.
        until(60, "its cord to be plugged in now: the red hand over its plug", () -> clientPlug() != null && clientPlug().hinted());
        serverCheck(1, "...(kept)", player -> com.omori.omorimod.headspace.LadderStory.cordForTests(player.server)[1]);
        step(1, () -> cameraAt(clientPlug().position().add(4.5, 3, -5), clientPlug().position().add(0, 1.2, 0)));
        step(10, () -> screenshot("omoritest_ladder_tv_cord_hand.png"));
        step(1, () -> cameraAt(null, null));
        step(1, () -> {
            Vec3 at = clientPlug().position().add(1.8, 0, 0);
            command(String.format(java.util.Locale.ROOT, "execute in omori:vast_forest run tp @s %.2f %.2f %.2f 90 37", at.x, at.y, at.z));
        });
        step(20, () -> check("by its plug, pointing at it", mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit
                && hit.getEntity() instanceof com.omori.omorimod.headspace.TvPlugEntity));
        // (Its scene at its own pace.)
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);
        step(1, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        until(80, "touched: \"Connect to\" the world (its name as the file it is, glitched)? YES / NO", () -> sceneLineIs("headspace.omori.story.tv_cord.ask")
                && scene().choices().size() == 2);
        step(5, () -> screenshot("omoritest_ladder_tv_cord_ask.png"));
        step(1, () -> scene().choose(1));
        step(25, () -> screenshot("omoritest_ladder_tv_cord_no.png"));
        until(240, "...NO can't be: it glitches into YES; black, OMORI by the plug, it in hand", () -> {
            var tv = clientTv();
            return tv != null && tv.cord() == com.omori.omorimod.headspace.TvHouseEntity.CORD_CARRIED && tv.carrier() == mc.player.getId();
        });
        serverCheck(1, "...\"Mari?\" stood by to watch, past the grass block, her eyes on it", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            Vec3 block = com.omori.omorimod.headspace.LadderStory.cordBlock();
            LOGGER.info("[OMORITEST] \"Mari?\" at {} watching the cord (the grass block at {}, the house at {})", mari == null ? null : mari.position(), block, tvAt[0]);
            return mari != null && mari.distanceToSqr(block.x, mari.getY(), block.z) < 3 * 3 && mari.getX() > block.x;
        });
        until(120, "...the camera on it, OMORI walking with the plug to the grass block", () -> com.omori.omorimod.client.ForestStoryClient.cinematicForTests()
                && mc.player.getDeltaMovement().horizontalDistance() > 0.05);
        step(8, () -> screenshot("omoritest_ladder_tv_cord_take.png"));
        until(80, "...along the house's side, the cord after it out of its back", () -> mc.player.getZ() < tvAt[0].z + 1);
        step(1, () -> screenshot("omoritest_ladder_tv_cord_carry.png"));
        until(120, "...there: its arm out, the plug from its hand to the grass block", () -> com.omori.omorimod.client.TvCordClient.reached() > 0.6F);
        step(1, () -> screenshot("omoritest_ladder_tv_cord_reach.png"));
        until(300, "...plugged into the grass block: everything glitching, the house and the block hardest", () -> {
            var tv = clientTv();
            return tv != null && tv.cord() == com.omori.omorimod.headspace.TvHouseEntity.CORD_PLUGGED && com.omori.omorimod.client.TvHouseRenderer.surge() > 0.5F;
        });
        step(3, () -> screenshot("omoritest_ladder_tv_cord_glitch.png"));
        until(400, "...dying down till they hold; over (the camera back in OMORI's eyes)", () -> scene() == null
                && !com.omori.omorimod.client.ForestStoryClient.cinematicForTests() && com.omori.omorimod.client.TvHouseRenderer.surge() == 0);
        step(1, () -> WhiteSpaceSceneScreen.speed = 10);
        serverCheck(5, "...plugged in (kept), no plug lying to touch, OMORI before the grass block", player -> {
            boolean[] cord = com.omori.omorimod.headspace.LadderStory.cordForTests(player.server);
            var tvs = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.headspace.TvHouseEntity.class, player.getBoundingBox().inflate(16));
            var plugs = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.headspace.TvPlugEntity.class, player.getBoundingBox().inflate(16));
            Vec3 stand = tvs.isEmpty() ? null : com.omori.omorimod.headspace.LadderStory.cordStand(tvs.get(0));
            LOGGER.info("[OMORITEST] cord plugged {} hint {}, plugs {}, OMORI at {} (its spot {})", cord[0], cord[1], plugs.size(), player.position(), stand);
            return cord[0] && !cord[1] && plugs.isEmpty() && !tvs.isEmpty() && tvs.get(0).cord() == com.omori.omorimod.headspace.TvHouseEntity.CORD_PLUGGED
                    && stand != null && player.position().distanceTo(stand) < 0.8;
        });
        step(1, () -> cameraAt(tvAt[0].add(3.6, 2.6, -6.5), tvAt[0].add(2.9, 0.9, -0.4)));
        until(40, "...the house as it was, the grass block's own glitches going on (now and then, as before it)",
                () -> com.omori.omorimod.client.ForestPortalRenderer.ownGlitchesForTests() && com.omori.omorimod.client.ForestPortalRenderer.surge() == 0);
        step(15, () -> screenshot("omoritest_ladder_tv_plugged.png"));
        // (From behind: the cord out of its back, round its corner, up into the grass block.)
        step(1, () -> cameraAt(tvAt[0].add(4.5, 2.4, 4.5), tvAt[0].add(2.8, 0.8, -0.3)));
        step(15, () -> screenshot("omoritest_ladder_tv_plugged_back.png"));
        step(1, () -> cameraAt(null, null));
        tvGirlMonitors(tvAt);
        commands(1, "effect clear @s");
        tvExecutor(mc);
        tvHacks(mc);
    }

    /**
     * TV GIRL'S REMOTE EXECUTOR (tvgirl/RemoteExecutor): the RECYCLING MACHINE sets it down as a KEY is; picked up (OMORI's
     * KEY pickup scene, into the POCKET's IMPORTANT things); equipped from the OMORI menu in the last hotbar slot (what was
     * there into the inventory), held there (not thrown, swapped, taken or moved); used before TV GIRL has talked it through:
     * she says so; her house touched: her talk; used: her menu of hacks; WORLD ENTRANCE MANIPULATOR: building in the
     * Overworld, a flag set down where OMORI looks (nobody breaks it), renamed there; the playground's way out held still,
     * tinted, her choice: out at the flag. Put away from the hand (sneak + use). OMORI never sleeps; its bed from before
     * kept aside, given back. The flag taken away.
     */
    private void tvExecutor(Minecraft mc) {
        section("tv_executor");
        Vec3[] tvAt = {null}, portalAt = {null};
        BlockPos[] flagAt = {null}, bedAt = {null};
        step(1, () -> WhiteSpaceSceneScreen.speed = 10);
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral", "vastforest unlock all", "mari reset",
                "effect give @s minecraft:resistance 900 4 true", "clear @s", "recycle reset");
        serverCheck(5, "(her house by the way out, its cord plugged in, her monitors' scene been; no REMOTE EXECUTOR yet; the machine asking for it)", player -> {
            com.omori.omorimod.headspace.LadderStory.readyForExecutorForTests(player);
            int had = PocketUtil.get(player).count(PocketItem.REMOTE_EXECUTOR);
            if (had > 0) {
                PocketUtil.add(player, PocketItem.REMOTE_EXECUTOR, -had);
            }
            com.omori.omorimod.tvgirl.RemoteExecutor.set(player, com.omori.omorimod.tvgirl.ExecutorData.EMPTY);
            com.omori.omorimod.recycle.RecycleMachine.typeIn(player.server);
            com.omori.omorimod.recycle.RecycleMachine.requestForTests(player.server, com.omori.omorimod.recycle.RecycleMachine.TV_GIRLS_REQUEST);
            tvAt[0] = com.omori.omorimod.headspace.LadderStory.tvSpot();
            portalAt[0] = com.omori.omorimod.headspace.ForestStory.portal();
            boolean portal = com.omori.omorimod.headspace.ForestStory.portalThere(player.server);
            LOGGER.info("[OMORITEST] house at {}, way out at {} (there {}), request {}", tvAt[0], portalAt[0], portal,
                    com.omori.omorimod.recycle.RecycleMachine.requestForTests(player.server));
            return portal && com.omori.omorimod.recycle.RecycleMachine.requestForTests(player.server) == com.omori.omorimod.recycle.RecycleMachine.TV_GIRLS_REQUEST;
        });
        // (Alone: "Mari?" not following it, at her picnic, whatever the world or the sections before had her doing.)
        serverCheck(1, "(\"Mari?\" not with it)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            if (mari != null && !mari.isPassenger()) {
                mari.setOwner(null);
                mari.setWaitingFor(null);
                mari.getNavigation().stop();
                Vec3 picnic = com.omori.omorimod.headspace.MariStory.picnic();
                mari.moveTo(picnic.x, picnic.y, picnic.z, 0, 0);
            }
            return mari == null || mari.owner() == null;
        });
        // The machine: all it asks for, given.
        commands(1, "give @s omori:lost_data 1", "give @s minecraft:redstone 30", "give @s minecraft:diamond 5", "give @s minecraft:gold_ingot 10",
                "give @s minecraft:iron_ingot 30", "item replace entity @s hotbar.8 with minecraft:apple 3");
        serverCheck(1, "(OMORI 2 blocks in front of its chute)", player -> {
            Vec3 spot = com.omori.omorimod.recycle.RecycleMachine.keySpot();
            player.server.getLevel(Headspace.LEVEL).getEntitiesOfClass(com.omori.omorimod.tvgirl.ImportantItemEntity.class,
                    new net.minecraft.world.phys.AABB(spot, spot).inflate(40)).forEach(net.minecraft.world.entity.Entity::discard);
            Vec3 at = com.omori.omorimod.recycle.RecycleMachine.world(17.5, 0, 32);
            player.teleportTo(player.server.getLevel(Headspace.LEVEL), at.x, at.y, at.z, -90, 10);
            return true;
        });
        serverUntil(600, "all it asked for taken from the inventory: it recycles", player ->
                player.level().getBlockEntity(com.omori.omorimod.recycle.RecycleMachine.pos()) instanceof com.omori.omorimod.recycle.RecycleMachineBlockEntity m
                        && m.recycling() >= 0 && player.getInventory().countItem(net.minecraft.world.item.Items.IRON_INGOT) == 0);
        serverUntil(com.omori.omorimod.recycle.RecycleMachine.GIVE_AT + 60, "TV GIRL'S REMOTE EXECUTOR set down in front of its chute, as a KEY is (no item)", player -> {
            var set = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.tvgirl.ImportantItemEntity.class, player.getBoundingBox().inflate(16),
                    e -> e.item() == PocketItem.REMOTE_EXECUTOR);
            var items = player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(16),
                    e -> e.getItem().is(com.omori.omorimod.item.ModItems.TV_GIRLS_REMOTE_EXECUTOR.get()));
            return set.size() == 1 && items.isEmpty();
        });
        // Where the machine sets its KEYS down too: a KEY OMORI has already (E) lying in the same place, still seen by a
        // creative OMORI (half see-through). Whichever of them it points at, used, it is TV GIRL'S REMOTE EXECUTOR it takes.
        commands(1, "keys @s give E", "keys @s take T", "gamemode creative");
        serverCheck(30, "(the KEY E, had already, lying there too; OMORI looking at them, a little way off)", player -> {
            net.minecraft.server.level.ServerLevel forest = player.server.getLevel(Headspace.LEVEL);
            Vec3 spot = com.omori.omorimod.recycle.RecycleMachine.keySpot();
            forest.getEntitiesOfClass(KeyEntity.class, new net.minecraft.world.phys.AABB(spot, spot).inflate(3)).forEach(net.minecraft.world.entity.Entity::discard);
            KeyEntity key = com.omori.omorimod.hangman.ModEntities.KEY.get().create(forest);
            key.setLetter('E');
            key.moveTo(spot.x, spot.y, spot.z, 0, 0);
            forest.addFreshEntity(key);
            net.minecraft.core.Direction out = com.omori.omorimod.recycle.RecycleMachine.FACING;
            Vec3 from = spot.add(out.getStepX() * 2.0, 0, out.getStepZ() * 2.0);
            double dx = spot.x - from.x, dz = spot.z - from.z, dy = spot.y + 0.4 - (from.y + player.getEyeHeight());
            player.teleportTo(forest, from.x, from.y, from.z, (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
            return com.omori.omorimod.hangman.Hangman.get(player).has('E') && !com.omori.omorimod.hangman.Hangman.get(player).has('T');
        });
        step(10, () -> screenshot("omoritest_executor_set_down.png"));
        until(20, "...pointed at (the KEY E it has, still seen in creative, or it: the same place)", () ->
                mc.crosshairPickEntity instanceof com.omori.omorimod.tvgirl.ImportantItemEntity || mc.crosshairPickEntity instanceof KeyEntity);
        step(1, () -> {
            LOGGER.info("[OMORITEST] pointed at {}", mc.crosshairPickEntity);
            KeyMapping.click(mc.options.keyUse.getKey());
        });
        serverCheck(3, "used: TV GIRL'S REMOTE EXECUTOR taken (whichever of them was pointed at), in its POCKET (IMPORTANT), once",
                player -> PocketUtil.get(player).count(PocketItem.REMOTE_EXECUTOR) == 1);
        until(20, "...at once, no KEY scene: \"Got TV GIRL'S REMOTE EXECUTOR!\", in the POCKET's IMPORTANT things", () -> mc.screen == null
                && OmoriMessageBox.currentText() != null && OmoriMessageBox.currentText().getString().contains("REMOTE EXECUTOR"));
        step(20, () -> screenshot("omoritest_executor_got.png"));
        // The other way round: it (taken already, still seen) used, it is a KEY lying there that OMORI hasn't (T) taken.
        serverCheck(1, "the other way round: it used (taken already), the KEY T lying there taken instead (its scene)", player -> {
            net.minecraft.server.level.ServerLevel forest = player.server.getLevel(Headspace.LEVEL);
            Vec3 spot = com.omori.omorimod.recycle.RecycleMachine.keySpot();
            KeyEntity key = com.omori.omorimod.hangman.ModEntities.KEY.get().create(forest);
            key.setLetter('T');
            key.moveTo(spot.x, spot.y, spot.z, 0, 0);
            forest.addFreshEntity(key);
            var it = forest.getEntitiesOfClass(com.omori.omorimod.tvgirl.ImportantItemEntity.class, new net.minecraft.world.phys.AABB(spot, spot).inflate(1));
            if (it.isEmpty()) {
                return false;
            }
            it.get(0).interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            return com.omori.omorimod.hangman.Hangman.get(player).has('T') && PocketUtil.get(player).count(PocketItem.REMOTE_EXECUTOR) == 1;
        });
        until(600, "(its KEY scene over)", () -> mc.screen == null);
        commands(1, "gamemode survival");
        step(2, () -> check("...not seen any more (survival)", mc.level.getEntitiesOfClass(com.omori.omorimod.tvgirl.ImportantItemEntity.class, mc.player.getBoundingBox().inflate(16))
                .stream().noneMatch(com.omori.omorimod.tvgirl.ImportantItemEntity.clientSees)));
        // The OMORI menu: POCKET, IMPORTANT, it: equipped.
        step(30, () -> mc.setScreen(new com.omori.omorimod.client.OmoriMenuScreen()));
        int[] toImportant = {GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_Z};
        for (int key : toImportant) {
            step(3, () -> mc.screen.keyPressed(key, 0, 0));
        }
        step(3, () -> {
            int at = PocketUtil.get(mc.player).items(PocketItem.Category.IMPORTANT).indexOf(PocketItem.REMOTE_EXECUTOR);
            for (int i = 0; i < at / 2; i++) {
                mc.screen.keyPressed(GLFW.GLFW_KEY_DOWN, 0, 0);
            }
            if (at % 2 == 1) {
                mc.screen.keyPressed(GLFW.GLFW_KEY_RIGHT, 0, 0);
            }
        });
        step(5, () -> screenshot("omoritest_executor_menu.png"));
        step(1, () -> mc.screen.keyPressed(GLFW.GLFW_KEY_Z, 0, 0));
        serverCheck(5, "used in the menu: equipped in the last hotbar slot, the apples there into the inventory", player -> {
            ItemStack last = player.getInventory().getItem(com.omori.omorimod.tvgirl.RemoteExecutor.SLOT);
            LOGGER.info("[OMORITEST] last hotbar slot {}, apples {}", last, player.getInventory().countItem(net.minecraft.world.item.Items.APPLE));
            return com.omori.omorimod.tvgirl.RemoteExecutor.isEquippedOne(last) && com.omori.omorimod.tvgirl.RemoteExecutor.data(player).equipped()
                    && player.getInventory().countItem(net.minecraft.world.item.Items.APPLE) == 3;
        });
        step(5, () -> screenshot("omoritest_executor_menu_equipped.png"));
        step(1, () -> mc.screen.keyPressed(GLFW.GLFW_KEY_Z, 0, 0));
        step(5, () -> {
            screenshot("omoritest_executor_menu_unequip.png");
            mc.screen.keyPressed(GLFW.GLFW_KEY_X, 0, 0);
        });
        step(2, () -> mc.setScreen(null));
        serverCheck(2, "...UNEQUIP shown, not chosen: still equipped", player -> com.omori.omorimod.tvgirl.RemoteExecutor.data(player).equipped());
        // Held there: Q, F, taken by a click, moved by number keys: never.
        step(1, () -> {
            mc.player.getInventory().selected = com.omori.omorimod.tvgirl.RemoteExecutor.SLOT;
            mc.player.drop(true);
        });
        step(5, () -> mc.player.connection.send(new net.minecraft.network.protocol.game.ServerboundPlayerActionPacket(
                net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN)));
        step(5, () -> {
            mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
            int menuSlot = 36 + com.omori.omorimod.tvgirl.RemoteExecutor.SLOT;
            mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, menuSlot, 0, net.minecraft.world.inventory.ClickType.PICKUP, mc.player);
            mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, 9, com.omori.omorimod.tvgirl.RemoteExecutor.SLOT,
                    net.minecraft.world.inventory.ClickType.SWAP, mc.player);
        });
        step(5, () -> screenshot("omoritest_executor_inventory.png"));
        step(1, () -> mc.setScreen(null));
        serverCheck(5, "held in its slot: not thrown (Q), not swapped (F), not taken or moved in the inventory", player -> {
            boolean thrown = !player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(6),
                    e -> e.getItem().is(com.omori.omorimod.item.ModItems.TV_GIRLS_REMOTE_EXECUTOR.get())).isEmpty();
            ItemStack last = player.getInventory().getItem(com.omori.omorimod.tvgirl.RemoteExecutor.SLOT);
            int count = 0;
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                count += player.getInventory().getItem(i).is(com.omori.omorimod.item.ModItems.TV_GIRLS_REMOTE_EXECUTOR.get()) ? 1 : 0;
            }
            LOGGER.info("[OMORITEST] thrown {}, last slot {}, off hand {}, carried {}, how many {}", thrown, last, player.getOffhandItem(),
                    player.containerMenu.getCarried(), count);
            return !thrown && com.omori.omorimod.tvgirl.RemoteExecutor.isEquippedOne(last) && player.getOffhandItem().isEmpty()
                    && player.containerMenu.getCarried().isEmpty() && count == 1;
        });
        // Used before TV GIRL has talked it through: she wants to, in front of her house.
        step(1, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        until(40, "used before her talk: TV GIRL says to talk to her in front of her TV first", () -> boxSays("message.omori.executor.talk_first")
                && !(mc.screen instanceof com.omori.omorimod.client.RemoteExecutorScreen));
        step(10, () -> screenshot("omoritest_executor_talk_first.png"));
        // Her house touched: her talk.
        step(1, () -> mc.player.getInventory().selected = 1);
        step(1, () -> command(String.format(java.util.Locale.ROOT, "execute in omori:vast_forest run tp @s %.2f %.2f %.2f 0 -8",
                tvAt[0].x, tvAt[0].y, tvAt[0].z - 2.6)));
        step(20, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        serverUntil(20, "her house touched: her REMOTE EXECUTOR's talk (beat tv_girl_executor)",
                player -> "tv_girl_executor".equals(com.omori.omorimod.headspace.ForestStory.playing(player)));
        until(140, "TV GIRL: \"You got it! My REMOTE EXECUTOR!...\"", () -> sceneLineIs("headspace.omori.story.tv_girl.executor.0") && tvGirlSays());
        step(20, () -> screenshot("omoritest_executor_talk.png"));
        advance("headspace.omori.story.tv_girl.executor.0");
        advance("headspace.omori.story.tv_girl.executor.1");
        advance("headspace.omori.story.tv_girl.executor.2");
        until(80, "...over", () -> scene() == null);
        serverCheck(5, "...talked through: it can be used now", player -> com.omori.omorimod.tvgirl.RemoteExecutor.data(player).talked());
        // Building in the Overworld: her menu of hacks, WORLD ENTRANCE MANIPULATOR, a flag where OMORI looks.
        commands(1, "time set day", "execute in minecraft:overworld run tp @s 3000.5 -60 3000.5 180 38");
        // (Nobody in the way of what OMORI points at: any "Mari?" there, whatever sections before had her doing, sent off.)
        serverCheck(20, "(\"Mari?\" not in the way)", player -> {
            for (var mari : player.serverLevel().getEntitiesOfClass(com.omori.omorimod.headspace.MariEntity.class, player.getBoundingBox().inflate(48))) {
                mari.setOwner(null);
                mari.setWaitingFor(null);
                mari.getNavigation().stop();
                mari.moveTo(player.getX() + 40, player.getY(), player.getZ() + 40, 0, 0);
            }
            return true;
        });
        step(10, () -> mc.player.getInventory().selected = com.omori.omorimod.tvgirl.RemoteExecutor.SLOT);
        step(2, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        until(20, "used now: her menu of hacks", () -> mc.screen instanceof com.omori.omorimod.client.RemoteExecutorScreen);
        step(10, () -> screenshot("omoritest_executor_hacks.png"));
        step(1, () -> {
            int[] at = com.omori.omorimod.client.RemoteExecutorScreen.hackForTests();
            mc.screen.mouseClicked(at[0], at[1], 0);
        });
        until(20, "WORLD ENTRANCE MANIPULATOR turned on: building, a flag where OMORI looks (it can stand there)", () -> mc.screen == null
                && com.omori.omorimod.client.EntranceBuildMode.active() && com.omori.omorimod.client.EntranceBuildMode.targetForTests() != null
                && com.omori.omorimod.client.EntranceBuildMode.problemForTests().isEmpty());
        step(5, () -> screenshot("omoritest_executor_build.png"));
        step(1, () -> {
            flagAt[0] = com.omori.omorimod.client.EntranceBuildMode.targetForTests();
            KeyMapping.click(mc.options.keyUse.getKey());
        });
        serverUntil(20, "right click: a flag set down there, FLAG 1 (building over)", player -> {
            var flags = com.omori.omorimod.tvgirl.RemoteExecutor.data(player).flags();
            return flags.size() == 1 && flags.get(0).pos().equals(flagAt[0]) && flags.get(0).name().equals("FLAG 1")
                    && player.serverLevel().getBlockState(flagAt[0]).is(com.omori.omorimod.tvgirl.TvGirlBlocks.ENTRANCE_FLAG.get());
        });
        step(2, () -> check("...building over", !com.omori.omorimod.client.EntranceBuildMode.active()));
        step(1, () -> cameraAt(Vec3.atBottomCenterOf(flagAt[0]).add(2.2, 1.4, 2.2), Vec3.atBottomCenterOf(flagAt[0]).add(0, 0.6, 0)));
        step(10, () -> screenshot("omoritest_executor_flag.png"));
        step(1, () -> cameraAt(null, null));
        serverCheck(1, "nobody breaks it: OMORI, an explosion, a creative player", player -> {
            boolean broken = player.gameMode.destroyBlock(flagAt[0]);
            player.serverLevel().explode(null, flagAt[0].getX() + 0.5, flagAt[0].getY(), flagAt[0].getZ() + 1.5, 3, net.minecraft.world.level.Level.ExplosionInteraction.TNT);
            player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            broken |= player.gameMode.destroyBlock(flagAt[0]);
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            return !broken && player.serverLevel().getBlockState(flagAt[0]).is(com.omori.omorimod.tvgirl.TvGirlBlocks.ENTRANCE_FLAG.get());
        });
        // Renamed in her menu.
        step(5, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        until(20, "(her menu of hacks again)", () -> mc.screen instanceof com.omori.omorimod.client.RemoteExecutorScreen);
        step(5, () -> {
            int[] at = com.omori.omorimod.client.RemoteExecutorScreen.flagButtonForTests(0, 0);
            mc.screen.mouseClicked(at[0], at[1], 0);
        });
        step(2, () -> {
            for (int i = 0; i < 12; i++) {
                mc.screen.keyPressed(GLFW.GLFW_KEY_BACKSPACE, 0, 0);
            }
            for (char c : "CASITA".toCharArray()) {
                mc.screen.charTyped(c, 0);
            }
        });
        step(5, () -> screenshot("omoritest_executor_rename.png"));
        step(1, () -> mc.screen.keyPressed(GLFW.GLFW_KEY_ENTER, 0, 0));
        serverCheck(5, "renamed there: CASITA (its name over it too)", player -> {
            var flags = com.omori.omorimod.tvgirl.RemoteExecutor.data(player).flags();
            return flags.size() == 1 && flags.get(0).name().equals("CASITA")
                    && player.serverLevel().getBlockEntity(flagAt[0]) instanceof com.omori.omorimod.tvgirl.EntranceFlagBlockEntity flag && flag.name().equals("CASITA");
        });
        step(5, () -> screenshot("omoritest_executor_hacks_flag.png"));
        step(1, () -> mc.setScreen(null));
        // Not in OMORI's own places.
        step(1, () -> command(String.format(java.util.Locale.ROOT, "execute in omori:vast_forest run tp @s %.2f %.2f %.2f 0 40",
                tvAt[0].x, tvAt[0].y, tvAt[0].z - 6)));
        step(30, com.omori.omorimod.client.EntranceBuildMode::start);
        until(20, "in the Vast Forest: no flag (OMORI's own place)", () -> com.omori.omorimod.client.EntranceBuildMode.problemForTests().equals("place"));
        step(5, () -> screenshot("omoritest_executor_build_place.png"));
        step(1, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        step(2, () -> check("left click: building over", !com.omori.omorimod.client.EntranceBuildMode.active()));
        // The playground's way out: held still, tinted, her choice.
        serverCheck(1, "(into the way out)", player -> {
            player.teleportTo(player.server.getLevel(Headspace.LEVEL), portalAt[0].x, portalAt[0].y - com.omori.omorimod.headspace.ForestStory.PORTAL_UP, portalAt[0].z, 0, 0);
            return true;
        });
        until(120, "the way out's loading screen held still, tinted: TV GIRL's choice, the flag or the world's spawn",
                com.omori.omorimod.client.EntranceChoiceScreen::upForTests);
        serverCheck(1, "...the server waiting for it", com.omori.omorimod.headspace.ForestStory::choosingForTests);
        step(20, () -> screenshot("omoritest_executor_choose.png"));
        step(1, () -> com.omori.omorimod.client.EntranceChoiceScreen.chooseForTests(0));
        serverUntil(200, "chosen: out at the flag (CASITA, the Overworld)", player -> player.level().dimension() == net.minecraft.world.level.Level.OVERWORLD
                && player.position().distanceTo(Vec3.atBottomCenterOf(flagAt[0])) < 1.5);
        until(200, "...its loading screen gone", () -> mc.screen == null);
        step(20, () -> screenshot("omoritest_executor_arrived.png"));
        // Put away from the hand: sneak + use.
        step(1, () -> {
            mc.player.getInventory().selected = com.omori.omorimod.tvgirl.RemoteExecutor.SLOT;
            mc.options.keyShift.setDown(true);
        });
        step(3, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        step(3, () -> mc.options.keyShift.setDown(false));
        serverCheck(5, "sneak + use: put away (unequipped, still in the POCKET)", player -> !com.omori.omorimod.tvgirl.RemoteExecutor.data(player).equipped()
                && player.getInventory().getItem(com.omori.omorimod.tvgirl.RemoteExecutor.SLOT).isEmpty()
                && PocketUtil.get(player).count(PocketItem.REMOTE_EXECUTOR) == 1);
        // OMORI and beds.
        commands(1, "time set 18000");
        serverCheck(1, "(a bed by OMORI, at night)", player -> {
            BlockPos foot = player.blockPosition().east(2);
            var bed = net.minecraft.world.level.block.Blocks.RED_BED.defaultBlockState().setValue(net.minecraft.world.level.block.BedBlock.FACING, Direction.NORTH);
            player.serverLevel().setBlock(foot.north(), bed.setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD), 3);
            player.serverLevel().setBlock(foot, bed.setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT), 3);
            bedAt[0] = foot;
            player.setRespawnPosition(net.minecraft.world.level.Level.OVERWORLD, null, 0, false, false);
            useAt(player, foot);
            return true;
        });
        serverCheck(5, "OMORI in a bed: no sleeping, no spawn point there", player -> !player.isSleeping() && player.getRespawnPosition() == null);
        until(20, "...\"OMORI doesn't need to sleep.\"", () -> boxSays("message.omori.no_sleep"));
        step(10, () -> screenshot("omoritest_executor_no_sleep.png"));
        commands(1, "class @s none");
        serverCheck(1, "(not OMORI: that bed its spawn point)", player -> {
            player.setRespawnPosition(net.minecraft.world.level.Level.OVERWORLD, bedAt[0], 0, false, false);
            return bedAt[0].equals(player.getRespawnPosition());
        });
        commands(1, "class @s omori");
        serverCheck(1, "OMORI again: no bed for it, the one from before kept aside", player -> player.getRespawnPosition() == null
                && player.getData(com.omori.omorimod.ModAttachments.BED_SPAWN).known());
        commands(1, "class @s none");
        serverCheck(1, "not OMORI any more: its bed from before its spawn point again", player -> bedAt[0].equals(player.getRespawnPosition())
                && !player.getData(com.omori.omorimod.ModAttachments.BED_SPAWN).known());
        commands(1, "class @s omori", "time set day");
        // The flag taken away in her menu: its ✕ clicked.
        step(1, () -> mc.setScreen(new com.omori.omorimod.client.RemoteExecutorScreen()));
        step(5, () -> screenshot("omoritest_executor_delete.png"));
        step(1, () -> {
            int[] at = com.omori.omorimod.client.RemoteExecutorScreen.flagButtonForTests(0, 1);
            mc.screen.mouseClicked(at[0], at[1], 0);
        });
        serverCheck(5, "its ✕ clicked in her menu: the flag taken away, gone from where it stood, none left", player ->
                com.omori.omorimod.tvgirl.RemoteExecutor.data(player).flags().isEmpty() && player.serverLevel().getBlockState(flagAt[0]).isAir());
        step(5, () -> screenshot("omoritest_executor_deleted.png"));
        step(1, () -> mc.setScreen(null));
        step(1, () -> WhiteSpaceSceneScreen.speed = 10);
    }

    /**
     * TV GIRL'S REMOTE EXECUTOR's SCAN hacks (tvgirl/BlockScanner, StructureCracker), OMORI at level 20 (95 JUICE) in the
     * Overworld: BLOCK SCANNER from her menu (its little menu: "diamond ore" searched, Enter), the diamond ore within reach
     * outlined through the ground (not the one too far), a JUICE at once and one every 5 s; clicked again, off; out of
     * JUICE, off by itself. STRUCTURE CRACKER: refused in the Vast Forest; her console (/locate structure: its
     * suggestions, Tab; no such structure: the game's error, nothing paid); run: 50 JUICE, OMORI glitching, defenceless
     * (W held: nowhere; no menu opens); cracked (the roll made to work): kept in its list, renamed there; a Nether fortress
     * from the Overworld (none near: NO SIGNAL): failed, the glitch takes 25 HEART exactly, nothing kept; 11 cracked: 10
     * kept, the oldest dropped; one taken off with its ✕; its chance, 5% less for each 100 blocks.
     */
    private void tvHacks(Minecraft mc) {
        section("tv_hacks");
        BlockPos[] ores = new BlockPos[4];
        String[] findable = {null};
        int[] juice = {0};
        float[] heart = {0};
        Vec3[] stood = {null};
        ResourceLocation diamondOre = ResourceLocation.withDefaultNamespace("diamond_ore");
        step(1, () -> WhiteSpaceSceneScreen.speed = 10);
        // (Resistance: nothing else hurts it meanwhile; the glitch goes through it.)
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral", "mari reset", "clear @s",
                "omoriexp @s level 20", "time set day", "weather clear", "effect give @s minecraft:resistance 900 4 true");
        serverCheck(5, "(in the Overworld on its ground; TV GIRL'S REMOTE EXECUTOR had, talked through, equipped; all its JUICE)", player -> {
            net.minecraft.server.level.ServerLevel overworld = player.server.overworld();
            overworld.getChunk(3000 >> 4, 3000 >> 4);
            int y = overworld.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, 3000, 3000);
            player.teleportTo(overworld, 3000.5, y, 3000.5, 0, 30);
            if (PocketUtil.get(player).count(PocketItem.REMOTE_EXECUTOR) == 0) {
                PocketUtil.add(player, PocketItem.REMOTE_EXECUTOR, 1);
            }
            com.omori.omorimod.tvgirl.RemoteExecutor.set(player, com.omori.omorimod.tvgirl.ExecutorData.EMPTY.withTalked(true));
            com.omori.omorimod.tvgirl.RemoteExecutor.equip(player);
            JuiceUtil.setAndSync(player, JuiceUtil.get(player).refilled(), false);
            com.omori.omorimod.tvgirl.StructureCracker.rollForTests = null;
            LOGGER.info("[OMORITEST] ground at y {}, JUICE {}", y, JuiceUtil.get(player));
            return com.omori.omorimod.tvgirl.RemoteExecutor.data(player).equipped() && JuiceUtil.get(player).current() >= 90;
        });
        // ("Mari?" at her picnic, not following OMORI: whatever the world had her doing, she'd come along wherever it goes,
        // right where it lands, the view inside her.)
        serverCheck(5, "(\"Mari?\" not with it; no monsters about)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            if (mari != null && !mari.isPassenger()) {
                mari.setOwner(null);
                mari.setWaitingFor(null);
                mari.getNavigation().stop();
                Vec3 picnic = com.omori.omorimod.headspace.MariStory.picnic();
                mari.moveTo(picnic.x, picnic.y, picnic.z, 0, 0);
            }
            player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(64), mob -> mob instanceof net.minecraft.world.entity.monster.Enemy)
                    .forEach(net.minecraft.world.entity.Entity::discard);
            return mari == null || mari.owner() == null;
        });
        // BLOCK SCANNER.
        serverCheck(1, "(diamond ore round OMORI: 3 within 12 blocks, 2 of them in the ground; 1 more 15 blocks off)", player -> {
            BlockPos feet = player.blockPosition();
            ores[0] = feet.offset(4, -1, 3);
            ores[1] = feet.offset(-6, -3, 2);
            ores[2] = feet.offset(2, 5, -7);
            ores[3] = feet.offset(15, -2, 0);
            for (BlockPos ore : ores) {
                player.serverLevel().setBlock(ore, net.minecraft.world.level.block.Blocks.DIAMOND_ORE.defaultBlockState(), 3);
            }
            return true;
        });
        step(5, () -> mc.player.getInventory().selected = com.omori.omorimod.tvgirl.RemoteExecutor.SLOT);
        step(2, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        until(20, "used: her menu of hacks, a SCAN panel now (BLOCK SCANNER, STRUCTURE CRACKER)", () -> mc.screen instanceof com.omori.omorimod.client.RemoteExecutorScreen);
        step(10, () -> screenshot("omoritest_hacks_menu.png"));
        step(1, () -> {
            int[] at = com.omori.omorimod.client.RemoteExecutorScreen.scannerForTests();
            mc.screen.mouseClicked(at[0], at[1], 0);
        });
        until(10, "BLOCK SCANNER clicked: its little menu (which block)", () -> mc.screen instanceof com.omori.omorimod.client.BlockPickScreen);
        step(2, () -> {
            for (char c : "diamond ore".toCharArray()) {
                mc.screen.charTyped(c, 0);
            }
        });
        step(3, () -> check("...\"diamond ore\" searched: DIAMOND ORE first", mc.screen instanceof com.omori.omorimod.client.BlockPickScreen pick
                && !pick.shownForTests().isEmpty() && pick.shownForTests().get(0) == net.minecraft.world.level.block.Blocks.DIAMOND_ORE));
        step(5, () -> screenshot("omoritest_hacks_scanner_pick.png"));
        step(1, () -> {
            juice[0] = JuiceUtil.get(mc.player).current();
            mc.screen.keyPressed(GLFW.GLFW_KEY_ENTER, 0, 0);
        });
        serverUntil(20, "Enter: BLOCK SCANNER on, for diamond ore; a JUICE paid at once", player ->
                com.omori.omorimod.tvgirl.RemoteExecutor.data(player).scan().filter(diamondOre::equals).isPresent()
                        && JuiceUtil.get(player).current() == juice[0] - 1);
        step(1, () -> check("...the menus closed", mc.screen == null));
        until(20, "...the diamond ore within reach outlined (in the ground too), not the one 15 blocks off", () -> {
            var found = com.omori.omorimod.client.BlockScannerClient.foundForTests();
            return found.contains(ores[0]) && found.contains(ores[1]) && found.contains(ores[2]) && !found.contains(ores[3]);
        });
        step(5, () -> {
            LOGGER.info("[OMORITEST] scanner found {}", com.omori.omorimod.client.BlockScannerClient.foundForTests());
            screenshot("omoritest_hacks_scanner_on.png");
        });
        serverUntil(130, "...a JUICE more every 5 seconds while it is on", player -> JuiceUtil.get(player).current() == juice[0] - 2);
        // (From up behind OMORI: the outlines through the ground, the lines from the middle of the view.)
        step(1, () -> {
            Vec3 p = mc.player.position();
            cameraAt(p.add(0.5, 7, 9), p.add(-0.5, -2, -1));
        });
        step(10, () -> screenshot("omoritest_hacks_scanner_esp.png"));
        step(1, () -> cameraAt(null, null));
        step(1, () -> mc.setScreen(new com.omori.omorimod.client.RemoteExecutorScreen()));
        step(5, () -> screenshot("omoritest_hacks_menu_scanning.png"));
        step(1, () -> {
            int[] at = com.omori.omorimod.client.RemoteExecutorScreen.scannerForTests();
            mc.screen.mouseClicked(at[0], at[1], 0);
        });
        serverUntil(10, "clicked again in her menu: BLOCK SCANNER off", player -> com.omori.omorimod.tvgirl.RemoteExecutor.data(player).scan().isEmpty());
        step(3, () -> check("...nothing outlined any more", com.omori.omorimod.client.BlockScannerClient.foundForTests().isEmpty()));
        step(1, () -> mc.setScreen(null));
        serverCheck(1, "(on again, a single JUICE left)", player -> {
            JuiceUtil.setAndSync(player, JuiceUtil.get(player).withCurrent(1), false);
            com.omori.omorimod.tvgirl.BlockScanner.start(player, diamondOre);
            return com.omori.omorimod.tvgirl.RemoteExecutor.data(player).scan().isPresent() && JuiceUtil.get(player).current() == 0;
        });
        serverUntil(130, "out of JUICE: BLOCK SCANNER off by itself", player -> com.omori.omorimod.tvgirl.RemoteExecutor.data(player).scan().isEmpty());
        until(20, "...\"Out of JUICE: BLOCK SCANNER turned off.\"", () -> boxSays("message.omori.scanner.out_of_juice"));
        step(10, () -> screenshot("omoritest_hacks_scanner_out.png"));
        // STRUCTURE CRACKER: not in OMORI's places.
        serverCheck(1, "(all its JUICE again; into the Vast Forest)", player -> {
            JuiceUtil.setAndSync(player, JuiceUtil.get(player).refilled(), false);
            Vec3 tv = com.omori.omorimod.headspace.LadderStory.tvSpot();
            player.teleportTo(player.server.getLevel(Headspace.LEVEL), tv.x, tv.y, tv.z - 6, 0, 0);
            return true;
        });
        step(30, () -> mc.setScreen(new com.omori.omorimod.client.RemoteExecutorScreen()));
        step(2, () -> {
            int[] at = com.omori.omorimod.client.RemoteExecutorScreen.crackerForTests();
            mc.screen.mouseClicked(at[0], at[1], 0);
        });
        step(3, () -> check("in the Vast Forest: STRUCTURE CRACKER refused (no console)", mc.screen instanceof com.omori.omorimod.client.RemoteExecutorScreen));
        step(2, () -> screenshot("omoritest_hacks_cracker_place.png"));
        serverCheck(1, "...nor run there (the server, nothing paid)", player -> {
            int before = JuiceUtil.get(player).current();
            com.omori.omorimod.tvgirl.StructureCracker.start(player, "minecraft:village_plains");
            return !com.omori.omorimod.tvgirl.StructureCracker.cracking(player) && JuiceUtil.get(player).current() == before;
        });
        step(1, () -> mc.setScreen(null));
        serverCheck(1, "(back in the Overworld, \"Mari?\" left at her picnic; a structure there is near enough to crack) the nearest: never farther than vanilla /locate's", player -> {
            // (Near her picnic, she's there now: not following, or she'd come along, right where OMORI lands.)
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            if (mari != null && !mari.isPassenger()) {
                mari.setOwner(null);
                mari.setWaitingFor(null);
                mari.getNavigation().stop();
                Vec3 picnic = com.omori.omorimod.headspace.MariStory.picnic();
                mari.moveTo(picnic.x, picnic.y, picnic.z, 0, 0);
            }
            net.minecraft.server.level.ServerLevel overworld = player.server.overworld();
            // (Its chunk loaded first: an unloaded one has no height, and nothing to stand on.)
            overworld.getChunk(3000 >> 4, 3000 >> 4);
            int y = overworld.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, 3000, 3000);
            player.teleportTo(overworld, 3000.5, y, 3000.5, 0, 10);
            for (String query : new String[]{"minecraft:village_plains", "#minecraft:village", "minecraft:mineshaft", "minecraft:ruined_portal", "minecraft:stronghold"}) {
                var holders = com.omori.omorimod.tvgirl.StructureCracker.holders(overworld, query);
                var search = holders == null ? null : com.omori.omorimod.tvgirl.StructureCracker.locate(player, holders);
                LOGGER.info("[OMORITEST] {}: {}", query, search);
                if (search != null && search.found() != null) {
                    BlockPos from = player.blockPosition();
                    var vanilla = overworld.getChunkSource().getGenerator().findNearestMapStructure(overworld, holders, from, 100, false);
                    double vanillaAway = vanilla == null ? Double.MAX_VALUE
                            : Math.hypot(vanilla.getFirst().getX() - from.getX(), vanilla.getFirst().getZ() - from.getZ());
                    LOGGER.info("[OMORITEST] vanilla /locate: {} ({} blocks)", vanilla == null ? null : vanilla.getFirst(), vanillaAway);
                    findable[0] = query;
                    return search.skipped() == 0 && search.found().distance() <= vanillaAway + 1e-6;
                }
            }
            return false;
        });
        // Her console.
        step(20, () -> mc.setScreen(new com.omori.omorimod.client.RemoteExecutorScreen()));
        step(2, () -> {
            int[] at = com.omori.omorimod.client.RemoteExecutorScreen.crackerForTests();
            mc.screen.mouseClicked(at[0], at[1], 0);
        });
        until(10, "STRUCTURE CRACKER clicked: her console, \"/locate structure \"", () -> mc.screen instanceof com.omori.omorimod.client.CrackerConsoleScreen);
        until(20, "...what there is to look for, from the server", com.omori.omorimod.client.CrackerConsoleScreen::listedForTests);
        step(2, () -> {
            for (char c : "village_pl".toCharArray()) {
                mc.screen.charTyped(c, 0);
            }
        });
        step(2, () -> check("...\"village_pl\" typed: minecraft:village_plains suggested", mc.screen instanceof com.omori.omorimod.client.CrackerConsoleScreen console
                && console.suggestionsForTests().contains("minecraft:village_plains")));
        step(3, () -> screenshot("omoritest_hacks_console.png"));
        step(1, () -> mc.screen.keyPressed(GLFW.GLFW_KEY_TAB, 0, 0));
        step(2, () -> check("...Tab: minecraft:village_plains put in", mc.screen instanceof com.omori.omorimod.client.CrackerConsoleScreen console
                && console.typedForTests().equals("minecraft:village_plains")));
        step(1, () -> {
            for (int i = 0; i < 40; i++) {
                mc.screen.keyPressed(GLFW.GLFW_KEY_BACKSPACE, 0, 0);
            }
            for (char c : "minecraft:not_a_thing".toCharArray()) {
                mc.screen.charTyped(c, 0);
            }
            juice[0] = JuiceUtil.get(mc.player).current();
            mc.screen.keyPressed(GLFW.GLFW_KEY_ENTER, 0, 0);
        });
        step(3, () -> check("no such structure: the game's own error, still in her console", mc.screen instanceof com.omori.omorimod.client.CrackerConsoleScreen console
                && console.errorForTests() != null && console.errorForTests().getContents() instanceof TranslatableContents t
                && t.getKey().equals("commands.locate.structure.invalid")));
        step(3, () -> screenshot("omoritest_hacks_console_error.png"));
        step(1, () -> {
            for (int i = 0; i < 40; i++) {
                mc.screen.keyPressed(GLFW.GLFW_KEY_BACKSPACE, 0, 0);
            }
            for (char c : findable[0].toCharArray()) {
                mc.screen.charTyped(c, 0);
            }
        });
        serverCheck(1, "(the roll to work; no monsters about)", player -> {
            com.omori.omorimod.tvgirl.StructureCracker.rollForTests = true;
            player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(64), mob -> mob instanceof net.minecraft.world.entity.monster.Enemy)
                    .forEach(net.minecraft.world.entity.Entity::discard);
            return true;
        });
        step(1, () -> mc.screen.keyPressed(GLFW.GLFW_KEY_ENTER, 0, 0));
        serverUntil(20, "Enter: 50 JUICE paid, OMORI glitching (cracking)", player -> com.omori.omorimod.tvgirl.StructureCracker.cracking(player)
                && JuiceUtil.get(player).current() == juice[0] - 50);
        until(10, "...her console closed, her crack over the screen", () -> mc.screen == null && com.omori.omorimod.client.StructureCrackClient.progressForTests() >= 0);
        step(1, () -> {
            stood[0] = mc.player.position();
            mc.options.keyUp.setDown(true);
        });
        step(30, () -> {
            mc.options.keyUp.setDown(false);
            KeyMapping.click(mc.options.keyAttack.getKey());
            mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
        });
        step(2, () -> {
            check("...defenceless: W held 1.5 s, it went nowhere", mc.player.position().distanceTo(stood[0]) < 0.3);
            check("...no menu opens meanwhile (its inventory)", mc.screen == null);
        });
        step(30, () -> screenshot("omoritest_hacks_cracking.png"));
        serverUntil(220, "10 s later: cracked (the roll made to work), kept in its list: its name, where, which", player -> {
            var list = com.omori.omorimod.tvgirl.RemoteExecutor.data(player).structures();
            if (com.omori.omorimod.tvgirl.StructureCracker.cracking(player) || list.size() != 1) {
                return false;
            }
            var kept = list.get(0);
            LOGGER.info("[OMORITEST] cracked {}", kept);
            return kept.name().equals(com.omori.omorimod.tvgirl.CrackedStructure.defaultName(kept.id())) && kept.dimension() == Level.OVERWORLD;
        });
        until(20, "...\"STRUCTURE CRACKED!...\"", () -> boxSays("message.omori.cracker.cracked"));
        step(5, () -> screenshot("omoritest_hacks_cracked.png"));
        step(20, () -> mc.setScreen(new com.omori.omorimod.client.RemoteExecutorScreen()));
        step(5, () -> screenshot("omoritest_hacks_structures.png"));
        step(1, () -> {
            int[] at = com.omori.omorimod.client.RemoteExecutorScreen.structureButtonForTests(0, 0);
            mc.screen.mouseClicked(at[0], at[1], 0);
        });
        step(2, () -> {
            for (int i = 0; i < 30; i++) {
                mc.screen.keyPressed(GLFW.GLFW_KEY_BACKSPACE, 0, 0);
            }
            for (char c : "PUEBLO".toCharArray()) {
                mc.screen.charTyped(c, 0);
            }
        });
        step(3, () -> screenshot("omoritest_hacks_structure_rename.png"));
        step(1, () -> mc.screen.keyPressed(GLFW.GLFW_KEY_ENTER, 0, 0));
        serverCheck(5, "renamed in her menu: PUEBLO", player -> {
            var list = com.omori.omorimod.tvgirl.RemoteExecutor.data(player).structures();
            return !list.isEmpty() && list.get(0).name().equals("PUEBLO");
        });
        step(1, () -> mc.setScreen(null));
        // The ones its list has, passed over: the next nearest looked for.
        BlockPos[] pueblo = {null};
        serverCheck(1, "the search again: PUEBLO passed over (cracked already), the next nearest found instead (not nearer)", player -> {
            var list = com.omori.omorimod.tvgirl.RemoteExecutor.data(player).structures();
            if (list.isEmpty()) {
                return false;
            }
            pueblo[0] = list.get(0).pos();
            BlockPos from = player.blockPosition();
            double puebloAway = Math.hypot(pueblo[0].getX() - from.getX(), pueblo[0].getZ() - from.getZ());
            var search = com.omori.omorimod.tvgirl.StructureCracker.locate(player, com.omori.omorimod.tvgirl.StructureCracker.holders(player.serverLevel(), findable[0]));
            LOGGER.info("[OMORITEST] searched again: {} (PUEBLO {} blocks away)", search, puebloAway);
            return search.skipped() == 1 && search.found() != null && search.found().distance() >= puebloAway - 1e-6
                    && !(search.found().pos().getX() == pueblo[0].getX() && search.found().pos().getZ() == pueblo[0].getZ());
        });
        serverCheck(1, "(all its JUICE again) cracking it again", player -> {
            JuiceUtil.setAndSync(player, JuiceUtil.get(player).refilled(), false);
            player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(64), mob -> mob instanceof net.minecraft.world.entity.monster.Enemy)
                    .forEach(net.minecraft.world.entity.Entity::discard);
            com.omori.omorimod.tvgirl.StructureCracker.start(player, findable[0]);
            return com.omori.omorimod.tvgirl.StructureCracker.cracking(player);
        });
        until(20, "...her console: \"skipping the one already cracked...\"", () -> com.omori.omorimod.client.StructureCrackClient.progressForTests() >= 0
                && com.omori.omorimod.client.StructureCrackClient.skippedForTests() == 1);
        step(30, () -> screenshot("omoritest_hacks_cracking_next.png"));
        serverUntil(220, "...cracked: the next one along kept as well (2 in its list, PUEBLO still first)", player -> {
            var list = com.omori.omorimod.tvgirl.RemoteExecutor.data(player).structures();
            if (com.omori.omorimod.tvgirl.StructureCracker.cracking(player) || list.size() != 2) {
                return false;
            }
            LOGGER.info("[OMORITEST] cracked next {}", list.get(1));
            return list.get(0).name().equals("PUEBLO") && !(list.get(1).pos().getX() == pueblo[0].getX() && list.get(1).pos().getZ() == pueblo[0].getZ());
        });
        step(20, () -> mc.setScreen(new com.omori.omorimod.client.RemoteExecutorScreen()));
        step(5, () -> screenshot("omoritest_hacks_structures_two.png"));
        step(1, () -> mc.setScreen(null));
        serverCheck(1, "PUEBLO taken off its list: the search finds it again, nothing passed over", player -> {
            com.omori.omorimod.tvgirl.StructureCracker.delete(player, 0);
            var search = com.omori.omorimod.tvgirl.StructureCracker.locate(player, com.omori.omorimod.tvgirl.StructureCracker.holders(player.serverLevel(), findable[0]));
            return com.omori.omorimod.tvgirl.RemoteExecutor.data(player).structures().size() == 1 && search.skipped() == 0 && search.found() != null
                    && search.found().pos().getX() == pueblo[0].getX() && search.found().pos().getZ() == pueblo[0].getZ();
        });
        // Failed: nothing near enough (a Nether fortress, from the Overworld).
        serverCheck(1, "(all its JUICE and HEART again; the roll its own)", player -> {
            JuiceUtil.setAndSync(player, JuiceUtil.get(player).refilled(), false);
            player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(64), mob -> mob instanceof net.minecraft.world.entity.monster.Enemy)
                    .forEach(net.minecraft.world.entity.Entity::discard);
            player.setHealth(player.getMaxHealth());
            heart[0] = player.getHealth();
            com.omori.omorimod.tvgirl.StructureCracker.rollForTests = null;
            com.omori.omorimod.tvgirl.StructureCracker.start(player, "minecraft:fortress");
            return com.omori.omorimod.tvgirl.StructureCracker.cracking(player);
        });
        until(20, "a Nether fortress from the Overworld: none near, NO SIGNAL (0%)", () -> com.omori.omorimod.client.StructureCrackClient.progressForTests() >= 0
                && com.omori.omorimod.client.StructureCrackClient.chanceForTests() == 0);
        step(60, () -> screenshot("omoritest_hacks_no_signal.png"));
        serverUntil(220, "...failed: the glitch takes 25 HEART, exactly; nothing more kept", player -> !com.omori.omorimod.tvgirl.StructureCracker.cracking(player)
                && Math.abs(player.getHealth() - (heart[0] - 25)) < 0.01 && com.omori.omorimod.tvgirl.RemoteExecutor.data(player).structures().size() == 1);
        step(4, () -> screenshot("omoritest_hacks_failed.png"));
        until(20, "...\"No signal of that anywhere near... The glitch hit OMORI for 25 HEART.\"", () -> boxSays("message.omori.cracker.no_signal"));
        step(10, () -> screenshot("omoritest_hacks_failed_message.png"));
        // Never more than 10.
        serverCheck(1, "11 cracked: 10 kept, the oldest dropped", player -> {
            var data = com.omori.omorimod.tvgirl.RemoteExecutor.data(player).withStructures(List.of());
            for (int i = 0; i < 11; i++) {
                data = data.plus(new com.omori.omorimod.tvgirl.CrackedStructure("S" + i, ResourceLocation.withDefaultNamespace("village_plains"),
                        Level.OVERWORLD, new BlockPos(i * 100, 0, 0)));
            }
            com.omori.omorimod.tvgirl.RemoteExecutor.set(player, data);
            var list = data.structures();
            return list.size() == 10 && list.get(0).name().equals("S1") && list.get(9).name().equals("S10");
        });
        step(5, () -> mc.setScreen(new com.omori.omorimod.client.RemoteExecutorScreen()));
        step(5, () -> screenshot("omoritest_hacks_structures_full.png"));
        step(1, () -> {
            int[] at = com.omori.omorimod.client.RemoteExecutorScreen.structureButtonForTests(0, 1);
            mc.screen.mouseClicked(at[0], at[1], 0);
        });
        serverCheck(5, "its ✕: the first taken off the list (9 left, S2 first)", player -> {
            var list = com.omori.omorimod.tvgirl.RemoteExecutor.data(player).structures();
            return list.size() == 9 && list.get(0).name().equals("S2");
        });
        step(1, () -> {
            int[] at = com.omori.omorimod.client.RemoteExecutorScreen.structureButtonForTests(0, 1);
            mc.screen.mouseScrolled(at[0] - 80, at[1], 0, -1);
            mc.screen.mouseScrolled(at[0] - 80, at[1], 0, -1);
        });
        step(3, () -> screenshot("omoritest_hacks_structures_scrolled.png"));
        step(1, () -> mc.setScreen(null));
        serverCheck(1, "its chance: 100% right there, 75% 500 blocks off, 50% at 1000, none from 2000 on", player ->
                com.omori.omorimod.tvgirl.StructureCracker.chance(0) == 1 && Math.abs(com.omori.omorimod.tvgirl.StructureCracker.chance(500) - 0.75) < 1e-9
                        && Math.abs(com.omori.omorimod.tvgirl.StructureCracker.chance(1000) - 0.5) < 1e-9
                        && com.omori.omorimod.tvgirl.StructureCracker.chance(2000) == 0 && com.omori.omorimod.tvgirl.StructureCracker.chance(3000) == 0);
        step(1, () -> WhiteSpaceSceneScreen.speed = 10);
    }

    /**
     * TV GIRL's house, its cord plugged in, touched again with "Mari?" (beat tv_girl_monitors): her monitors on, she comes up
     * to her screen till only her head shows; static all over its screen, then OMORI from behind on it (the level drawn
     * from there: client/TvFeed); her cameras going round (OMORI from all round, alone here; then the VAST FOREST); her
     * command typed into the game's chat on it and refused; her REMOTE EXECUTOR typed into the RECYCLING MACHINE's class
     * over it, the camera there (those very lines); the machine asking for it after. Touched again: she reminds OMORI.
     */
    private void tvGirlMonitors(Vec3[] tvAt) {
        Minecraft mc = Minecraft.getInstance();
        serverCheck(1, "(her monitors' scene to come, her request not typed in yet; \"Mari?\" following OMORI)", player -> {
            com.omori.omorimod.headspace.LadderStory.monitorsForTests(player.server, false);
            com.omori.omorimod.recycle.RecycleMachine.untype(player.server);
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            if (mari != null) {
                mari.setOwner(player.getUUID());
            }
            return mari != null;
        });
        step(1, () -> command(String.format(java.util.Locale.ROOT, "execute in omori:vast_forest run tp @s %.2f %.2f %.2f 0 -8",
                tvAt[0].x, tvAt[0].y, tvAt[0].z - 2.6)));
        // (Its cameras' pictures at their own pace.)
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);
        step(20, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        serverUntil(20, "its cord plugged in, touched: her monitors' scene (beat tv_girl_monitors)",
                player -> "tv_girl_monitors".equals(com.omori.omorimod.headspace.ForestStory.playing(player)));
        until(140, "TV GIRL: she doesn't know what happened, all the monitors turned on (looking about at them)",
                () -> girlDoes("tv_girl.monitors.0", null) && tvGirlSays());
        step(30, () -> screenshot("omoritest_ladder_tv_monitors_on.png"));
        advance("headspace.omori.story.tv_girl.monitors.0");
        // (Her head filling the screen: grown 4.8 times, her sprite's top left so far down her neck is at its bottom.)
        until(160, "...she comes up to her screen till only her head shows", () -> com.omori.omorimod.client.TvHouseRenderer.scaleForTests() > 4.7F
                && com.omori.omorimod.client.TvHouseRenderer.girlForTests()[1] > 180);
        step(1, () -> screenshot("omoritest_ladder_tv_monitors_close.png"));
        until(80, "...static all over its screen (its sound)", () -> com.omori.omorimod.client.TvGirlMonitors.mode() == com.omori.omorimod.client.TvGirlMonitors.Mode.STATIC);
        step(1, () -> screenshot("omoritest_ladder_tv_monitors_static.png"));
        long[] drawn = {0};
        until(80, "...then OMORI from behind on it", () -> {
            drawn[0] = com.omori.omorimod.client.TvFeed.drawnForTests();
            return com.omori.omorimod.client.TvGirlMonitors.mode() == com.omori.omorimod.client.TvGirlMonitors.Mode.FEED
                    && com.omori.omorimod.client.TvFeed.shot() != null;
        });
        until(60, "...the level drawn from there, over and over (an old television's picture)", () -> com.omori.omorimod.client.TvFeed.works()
                && com.omori.omorimod.client.TvFeed.drawnForTests() > drawn[0] + 8);
        step(1, () -> screenshot("omoritest_ladder_tv_monitors_feed.png"));
        until(120, "\"It's working! Is that you?\"", () -> sceneLineIs("headspace.omori.story.tv_girl.monitors.1") && tvGirlSays());
        advance("headspace.omori.story.tv_girl.monitors.1");
        String[] round = {"before", "aside", "over", "eyes"};
        for (int i = 0; i < round.length; i++) {
            int take = i;
            until(220, "...static again, her cameras going round: OMORI " + round[i] + " (" + take + ")", () -> com.omori.omorimod.client.TvGirlMonitors.takeForTests() == take
                    && com.omori.omorimod.client.TvGirlMonitors.mode() == com.omori.omorimod.client.TvGirlMonitors.Mode.FEED);
            step(12, () -> screenshot("omoritest_ladder_tv_monitors_" + round[take] + ".png"));
        }
        until(400, "...then the VAST FOREST", () -> com.omori.omorimod.client.TvGirlMonitors.takeForTests() >= 5
                && com.omori.omorimod.client.TvGirlMonitors.mode() == com.omori.omorimod.client.TvGirlMonitors.Mode.FEED);
        step(14, () -> screenshot("omoritest_ladder_tv_monitors_forest.png"));
        until(120, "\"Yes, I can see everything from here!...\"", () -> sceneLineIs("headspace.omori.story.tv_girl.monitors.2") && tvGirlSays());
        advance("headspace.omori.story.tv_girl.monitors.2");
        until(120, "\"And not only that, I can read all the data...\"", () -> sceneLineIs("headspace.omori.story.tv_girl.monitors.3"));
        advance("headspace.omori.story.tv_girl.monitors.3");
        until(80, "...her keys: the command typed into the game's chat on her screen", () -> com.omori.omorimod.client.TvGirlMonitors.typedForTests().length() > 8);
        step(1, () -> screenshot("omoritest_ladder_tv_monitors_typing.png"));
        until(200, "...sent: the error anyone gets without the permissions for it", () -> com.omori.omorimod.client.TvGirlMonitors.sent()
                && com.omori.omorimod.client.TvGirlMonitors.COMMAND.equals(com.omori.omorimod.client.TvGirlMonitors.typedForTests()));
        step(15, () -> screenshot("omoritest_ladder_tv_monitors_error.png"));
        until(240, "\"Aw, dang it, I need perms...\": her face her own again, stepping back from her screen",
                () -> girlDoes("tv_girl.monitors.4", null) && com.omori.omorimod.client.TvGirlMonitors.mode() != com.omori.omorimod.client.TvGirlMonitors.Mode.FEED);
        step(40, () -> screenshot("omoritest_ladder_tv_monitors_perms.png"));
        advance("headspace.omori.story.tv_girl.monitors.4");
        until(120, "\"I know how to restore things...\"", () -> sceneLineIs("headspace.omori.story.tv_girl.monitors.5"));
        advance("headspace.omori.story.tv_girl.monitors.5");
        until(120, "\"Perfect...\"", () -> sceneLineIs("headspace.omori.story.tv_girl.monitors.6"));
        advance("headspace.omori.story.tv_girl.monitors.6");
        until(240, "...the camera glides to the RECYCLING MACHINE; over it, a window on its class, her request being typed in", () -> {
            Vec3 shot = com.omori.omorimod.recycle.RecycleMachine.world(com.omori.omorimod.recycle.RecycleMachine.MIDDLE_PX, 44, 104);
            return com.omori.omorimod.client.TvGirlEdit.shown() && com.omori.omorimod.client.ForestStoryClient.cinematicForTests()
                    && mc.gameRenderer.getMainCamera().getPosition().distanceTo(shot) < 0.5
                    && com.omori.omorimod.client.TvGirlEdit.textForTests().contains("REDSTONE");
        });
        step(1, () -> screenshot("omoritest_ladder_tv_monitors_edit_typing.png"));
        until(600, "...all typed: those very lines of recycle/RecycleMachine.java", com.omori.omorimod.client.TvGirlEdit::done);
        step(20, () -> {
            screenshot("omoritest_ladder_tv_monitors_edit.png");
            check("...its text her edit's", com.omori.omorimod.client.TvGirlEdit.textForTests().equals(String.join("\n", com.omori.omorimod.client.TvGirlEdit.AFTER)));
            java.nio.file.Path source = null;
            for (java.nio.file.Path dir = java.nio.file.Path.of(System.getProperty("user.dir")).toAbsolutePath(); dir != null && source == null; dir = dir.getParent()) {
                java.nio.file.Path at = dir.resolve("src/main/java/com/omori/omorimod/recycle/RecycleMachine.java");
                if (java.nio.file.Files.exists(at)) {
                    source = at;
                }
            }
            try {
                List<String> lines = source == null ? List.of() : java.nio.file.Files.readAllLines(source);
                int first = com.omori.omorimod.client.TvGirlEdit.FIRST_LINE - 1, n = com.omori.omorimod.client.TvGirlEdit.AFTER.size();
                List<String> there = lines.size() >= first + n ? lines.subList(first, first + n) : List.of();
                LOGGER.info("[OMORITEST] RecycleMachine.java lines {}-{}: {}", first + 1, first + n, there);
                check("...the class's very lines, on their own line numbers", there.equals(com.omori.omorimod.client.TvGirlEdit.AFTER));
            } catch (java.io.IOException e) {
                check("...the class read (" + e + ")", false);
            }
        });
        until(200, "\"There you go! Find the needed materials and drop them on the machine...\"",
                () -> sceneLineIs("headspace.omori.story.tv_girl.monitors.7") && tvGirlSays());
        step(10, () -> screenshot("omoritest_ladder_tv_monitors_there.png"));
        advance("headspace.omori.story.tv_girl.monitors.7");
        until(200, "...over: the camera back in OMORI's eyes, her monitors off", () -> scene() == null && !com.omori.omorimod.client.ForestStoryClient.cinematicForTests()
                && com.omori.omorimod.client.TvFeed.shot() == null && !com.omori.omorimod.client.TvGirlMonitors.on());
        step(1, () -> WhiteSpaceSceneScreen.speed = 10);
        serverCheck(5, "...the RECYCLING MACHINE to ask for her REMOTE EXECUTOR now (kept): 1 LOST DATA, 30 redstone, 5 diamonds, 10 gold ingots, 30 iron ingots",
                player -> {
                    var request = com.omori.omorimod.recycle.RecycleMachine.REQUESTS.get(com.omori.omorimod.recycle.RecycleMachine.TV_GIRLS_REQUEST);
                    LOGGER.info("[OMORITEST] monitors' scene been {}, request typed in {}: {}", com.omori.omorimod.headspace.LadderStory.monitorsForTests(player.server),
                            com.omori.omorimod.recycle.RecycleMachine.typedIn(player.server), com.omori.omorimod.recycle.RecycleMachine.describe(request).getString());
                    return com.omori.omorimod.headspace.LadderStory.monitorsForTests(player.server) && com.omori.omorimod.recycle.RecycleMachine.typedIn(player.server)
                            && request.needs().size() == 5 && request.reward().get().is(com.omori.omorimod.item.ModItems.TV_GIRLS_REMOTE_EXECUTOR.get());
                });
        serverUntil(20, "...its colour bars again", player -> player.serverLevel().getEntitiesOfClass(com.omori.omorimod.headspace.TvHouseEntity.class,
                player.getBoundingBox().inflate(8)).stream().allMatch(tv -> tv.screen() == com.omori.omorimod.headspace.TvHouseEntity.BARS));
        step(1, () -> command(String.format(java.util.Locale.ROOT, "execute in omori:vast_forest run tp @s %.2f %.2f %.2f 0 -8",
                tvAt[0].x, tvAt[0].y, tvAt[0].z - 2.6)));
        step(20, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        serverUntil(20, "touched again: she reminds OMORI of the machine (beat tv_girl_remind)",
                player -> "tv_girl_remind".equals(com.omori.omorimod.headspace.ForestStory.playing(player)));
        until(90, "...\"Did you find the materials yet?...\"", () -> sceneLineIs("headspace.omori.story.tv_girl.remind.0") && tvGirlSays());
        advance("headspace.omori.story.tv_girl.remind.0");
        until(60, "...over", () -> scene() == null);
    }

    /** Whether TV GIRL is going through that line's moves (tv_girl.json's key) with that bubble over her (null: any, or none). */
    private static boolean girlDoes(String line, @Nullable String bubble) {
        return sceneLineIs("headspace.omori.story." + line) && ("headspace.omori.story." + line).equals(com.omori.omorimod.client.TvHouseRenderer.cueForTests())
                && (bubble == null || bubble.equals(com.omori.omorimod.client.TvHouseRenderer.bubbleForTests()));
    }

    /** Whether the line shown is TV GIRL's (her name over it). */
    private static boolean tvGirlSays() {
        Component speaker = scene() == null ? null : scene().speaker();
        return speaker != null && speaker.getString().equals("TV GIRL");
    }

    /** Whether (world x, z) is on the playground's picnic blanket (map 92: tiles x 11.03..14.97, y 15.09..17.94). */
    private static boolean onBlanket(Vec3 at) {
        float tx = Headspace.tileX(Headspace.PLAYGROUND, at.x), ty = Headspace.tileY(Headspace.PLAYGROUND, at.z);
        return tx > 11.03F && tx < 14.97F && ty > 15.09F && ty < 17.94F;
    }

    /** Where TV GIRL's house's plug lies, as the client has it (the nearest), or null. */
    @Nullable
    private static com.omori.omorimod.headspace.TvPlugEntity clientPlug() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return null;
        return mc.level.getEntitiesOfClass(com.omori.omorimod.headspace.TvPlugEntity.class, mc.player.getBoundingBox().inflate(32)).stream()
                .min(java.util.Comparator.comparingDouble(p -> p.distanceToSqr(mc.player))).orElse(null);
    }

    /** TV GIRL's house as the client has it (the nearest), or null. */
    @Nullable
    private static com.omori.omorimod.headspace.TvHouseEntity clientTv() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return null;
        return mc.level.getEntitiesOfClass(com.omori.omorimod.headspace.TvHouseEntity.class, mc.player.getBoundingBox().inflate(24)).stream()
                .min(java.util.Comparator.comparingDouble(tv -> tv.distanceToSqr(mc.player))).orElse(null);
    }

    /** Whether OMORI stands still at {@code stop} (world x, z) in MARI's cinematic, its eyes on her picnic. */
    private static boolean stoppedForMari(double[] stop) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 picnic = com.omori.omorimod.headspace.MariStory.picnic();
        float toPicnic = (float) Math.toDegrees(Math.atan2(-(picnic.x - mc.player.getX()), picnic.z - mc.player.getZ()));
        return com.omori.omorimod.client.MariCinematic.running() && Math.hypot(mc.player.getX() - stop[0], mc.player.getZ() - stop[1]) < 0.15
                && mc.player.getDeltaMovement().horizontalDistance() < 0.01 && Math.abs(Mth.wrapDegrees(mc.player.getYRot() - toPicnic)) < 6;
    }

    /** Whether the camera (as last drawn) is at {@code at}, looking {@code look}'s way, and not out behind or in front. */
    private static boolean seenFrom(Vec3 at, Vec3 look) {
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        org.joml.Vector3f forwards = camera.getLookVector();
        return !camera.isDetached() && camera.getPosition().distanceTo(at) < 0.05
                && new Vec3(forwards.x(), forwards.y(), forwards.z()).dot(look.normalize()) > 0.99;
    }

    /** A fake player (not an OMORI) come into WHITE SPACE, in its middle, as through a WHITE DOOR. */
    private static net.neoforged.neoforge.common.util.FakePlayer chaserIn(ServerPlayer omori, String uuid, String name) {
        var level = omori.server.getLevel(WhiteSpace.LEVEL);
        var fake = net.neoforged.neoforge.common.util.FakePlayerFactory.get(level, new com.mojang.authlib.GameProfile(java.util.UUID.fromString(uuid), name));
        fake.moveTo(WhiteSpace.SPAWN.x, WhiteSpace.SPAWN.y, WhiteSpace.SPAWN.z, 0, 0);
        fake.setHealth(fake.getMaxHealth());
        if (!level.players().contains(fake)) level.players().add(fake);
        return fake;
    }

    /** The camera (client side) at {@code at}, looking at {@code target}; null: back in the player's own eyes. */
    private static void cameraAt(@Nullable Vec3 at, @Nullable Vec3 target) {
        Minecraft mc = Minecraft.getInstance();
        if (at == null || target == null || mc.level == null) {
            mc.setCameraEntity(mc.player);
            return;
        }
        var eye = net.minecraft.world.entity.EntityType.MARKER.create(mc.level);
        if (eye == null) return;
        double dx = target.x - at.x, dy = target.y - at.y, dz = target.z - at.z;
        eye.moveTo(at.x, at.y, at.z, (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        mc.setCameraEntity(eye);
    }

    /** {@code distance} blocks to the right of where {@code entity}'s body faces ({@code ahead} more that way), {@code up} over its feet. */
    private static Vec3 sideOf(net.minecraft.world.entity.LivingEntity entity, double distance, double up, double ahead) {
        double yaw = Math.toRadians(entity.yBodyRot);
        return entity.position().add(-Math.cos(yaw) * distance - Math.sin(yaw) * ahead, up, -Math.sin(yaw) * distance + Math.cos(yaw) * ahead);
    }

    /** "Mari?" as the client has her (the nearest), or null. */
    @Nullable
    private static com.omori.omorimod.headspace.MariEntity clientMari() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return null;
        return mc.level.getEntitiesOfClass(com.omori.omorimod.headspace.MariEntity.class, mc.player.getBoundingBox().inflate(48)).stream()
                .findFirst().orElse(null);
    }

    /** Whether the OMORI message box shows that line now. */
    private static boolean boxSays(String key) {
        Component text = com.omori.omorimod.client.OmoriMessageBox.currentText();
        return text != null && text.getContents() instanceof TranslatableContents t && t.getKey().equals(key);
    }

    /** Whether the test client is silent now (its window minimised or in the background). */
    private static boolean silent;

    /**
     * The test client heard only while its window is the one in front (minimised or behind others, it runs on unheard):
     * the listener's gain down, the sounds themselves played on as ever (what the tests check of them unchanged).
     */
    private static void quietAway(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        long window = mc.getWindow().getWindow();
        boolean away = !mc.isWindowActive() || org.lwjgl.glfw.GLFW.glfwGetWindowAttrib(window, org.lwjgl.glfw.GLFW.GLFW_ICONIFIED) != 0;
        try {
            if (away) {
                // (Each tick: nothing of Minecraft's turns it back up meanwhile.)
                org.lwjgl.openal.AL10.alListenerf(org.lwjgl.openal.AL10.AL_GAIN, 0);
            } else if (silent) {
                org.lwjgl.openal.AL10.alListenerf(org.lwjgl.openal.AL10.AL_GAIN, mc.options.getSoundSourceVolume(net.minecraft.sounds.SoundSource.MASTER));
            }
        } catch (RuntimeException e) {
            // (No sound at all: nothing to quieten.)
        }
        silent = away;
    }

    /**
     * The test world is a fresh copy of a world that never had WHITE SPACE's (datapack) dimension: Minecraft warns about
     * "experimental settings" every time. Load it without a backup, as a player would after reading it once.
     */
    private static void skipExperimentalWarning(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof BackupConfirmScreen) {
            for (GuiEventListener widget : event.getListenersList()) {
                if (widget instanceof Button button && button.getMessage().getContents() instanceof TranslatableContents text
                        && text.getKey().equals("selectWorld.backupJoinSkipButton")) {
                    LOGGER.info("[OMORITEST] experimental settings warning: loading anyway");
                    button.onPress();
                    return;
                }
            }
        }
    }

    /** First person, third person front and back; chat cleared so the hands are easy to see. */
    private void lookAround(String name) {
        Minecraft mc = Minecraft.getInstance();
        step(1, () -> mc.gui.getChat().clearMessages(false));
        step(2, () -> screenshot("omoritest_" + name + "_first_person.png"));
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(10, () -> screenshot("omoritest_" + name + "_third_front.png"));
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        step(10, () -> screenshot("omoritest_" + name + "_third_back.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
    }

    /** Parts of the scenario asked for with -Psections=a,b (empty = all); "setup" and "end" always run. */
    private static final java.util.Set<String> SECTIONS = java.util.Arrays.stream(System.getProperty("omoritest.sections", "").split(","))
            .map(String::trim).filter(s -> !s.isEmpty()).collect(java.util.stream.Collectors.toSet());
    private String section = "setup";

    /** The steps added from here on belong to this part of the scenario. */
    private void section(String name) {
        section = name;
    }

    /**
     * Whether the steps added now run. A part of a section ("fear_arenas.spiders") runs with its section or alone; the
     * section's own setup and end ("fear_arenas.setup", "fear_arenas.end") with any of its parts.
     */
    private boolean sectionEnabled() {
        if (SECTIONS.isEmpty() || section.equals("setup") || section.equals("end") || SECTIONS.contains(section)) {
            return true;
        }
        int dot = section.indexOf('.');
        if (dot < 0) {
            return false;
        }
        String group = section.substring(0, dot), part = section.substring(dot + 1);
        return SECTIONS.contains(group) || (part.equals("setup") || part.equals("end")) && SECTIONS.stream().anyMatch(s -> s.startsWith(group + "."));
    }

    private void step(int waitTicks, Runnable action) {
        if (sectionEnabled()) {
            steps.add(new Step(waitTicks, action));
        }
    }

    private void commands(int waitTicks, String... commands) {
        for (String command : commands) {
            step(waitTicks, () -> command(command));
        }
    }

    /** Set by a step to be run again next tick (a check waiting for something to happen: serverUntil). */
    private boolean again;

    /**
     * Checks every tick on the server until {@code check} holds (at most {@code maxTicks} ticks): passes then, fails if
     * it never does.
     */
    /** On from a scene's line: confirmed (its typing finished, then on) until another line, or none, shows. */
    private void advance(String fromKey) {
        until(120, "(on from " + fromKey.substring(fromKey.lastIndexOf('.', fromKey.lastIndexOf('.') - 1) + 1) + ")", () -> {
            if (!sceneLineIs(fromKey)) {
                return true;
            }
            if (scene() != null) {
                scene().confirm();
            }
            return false;
        });
    }

    /** The same on the client: checks every tick until {@code check} holds (at most {@code maxTicks} ticks). */
    private void until(int maxTicks, String name, java.util.function.BooleanSupplier check) {
        int[] tried = {0};
        step(1, () -> {
            boolean ok = check.getAsBoolean();
            if (!ok && ++tried[0] < maxTicks) {
                again = true;
                return;
            }
            if (!ok) {
                Component line = OmoriMessageBox.currentText();
                LOGGER.info("[OMORITEST] (not so: screen {}, line {})", Minecraft.getInstance().screen instanceof WhiteSpaceSceneScreen w ? w.stateForTests()
                        : Minecraft.getInstance().screen == null ? null : Minecraft.getInstance().screen.getClass().getSimpleName(),
                        line == null ? null : line.getContents() instanceof TranslatableContents t ? t.getKey() : line.getString());
            }
            LOGGER.info("[OMORITEST] {} {} (after {} ticks)", ok ? "PASS" : "FAIL", name, tried[0]);
            tried[0] = 0;
            if (!ok) {
                failures++;
            }
        });
    }

    private void serverUntil(int maxTicks, String name, Predicate<ServerPlayer> check) {
        int[] tried = {0};
        step(1, () -> withServerPlayer(player -> {
            boolean ok = check.test(player);
            if (!ok && ++tried[0] < maxTicks) {
                again = true;
                return;
            }
            LOGGER.info("[OMORITEST] {} {} (after {} ticks)", ok ? "PASS" : "FAIL", name, tried[0]);
            tried[0] = 0;
            if (!ok) {
                failures++;
            }
        }));
    }

    private void serverCheck(int waitTicks, String name, Predicate<ServerPlayer> check) {
        step(waitTicks, () -> withServerPlayer(player -> {
            boolean ok = check.test(player);
            if (!ok) {
                failures++;
            }
            LOGGER.info("[OMORITEST] {} {} (health={}/{}, food={}, emotion={}, juice={}, level={}, armor={}, attack={}, attackSpeed={}, selected={})",
                    ok ? "PASS" : "FAIL", name, player.getHealth(), player.getMaxHealth(),
                    player.getFoodData().getFoodLevel(), EmotionUtil.get(player), JuiceUtil.get(player),
                    OmoriExp.getLevel(player), player.getAttributeValue(Attributes.ARMOR),
                    player.getAttributeValue(Attributes.ATTACK_DAMAGE), player.getAttributeValue(Attributes.ATTACK_SPEED),
                    player.getMainHandItem());
        }));
    }

    /**
     * Runs {@code setup}, records HEART and JUICE in {@code before}, eats {@code snack} (no snack cooldown) and checks.
     */
    private void snackCheck(String name, PocketItem snack, String setup, float[] before, Predicate<ServerPlayer> check) {
        // Full HEART first (OMORI never regenerates), so a test hit never kills.
        serverCheck(1, "full HEART", player -> {
            player.setHealth(player.getMaxHealth());
            return true;
        });
        commands(12, setup);
        serverCheck(2, "eat " + snack.id(), player -> {
            for (PocketItem item : PocketItem.values()) {
                player.getCooldowns().removeCooldown(item.item());
            }
            before[0] = player.getHealth();
            before[1] = JuiceUtil.get(player).current();
            return PocketUtil.eat(player, snack);
        });
        serverCheck(2, name, check);
    }

    /** The TOYS (and snacks) usable again straight away: their 5 s waits cleared (the client told too). */
    private void toysReady() {
        serverCheck(1, "(TOYS usable again)", player -> {
            for (PocketItem item : PocketItem.values()) {
                player.getCooldowns().removeCooldown(item.item());
            }
            return true;
        });
    }

    private void recordHealth(int waitTicks) {
        serverCheck(waitTicks, "record health", player -> {
            recordedHealth = player.getHealth();
            return true;
        });
    }

    /**
     * A check made once the local player has been in {@code dimension} for {@code settle} ticks (waiting up to 15 s for the
     * server to have taken it there); a failure if it never gets there.
     */
    private void checkOnceIn(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension, int settle, String name,
                             java.util.function.BooleanSupplier ok) {
        int[] there = {0};
        boolean[] done = {false};
        for (int t = 0; t < 300 + settle; t++) {
            step(1, () -> {
                if (done[0]) {
                    return;
                }
                var level = net.minecraft.client.Minecraft.getInstance().level;
                there[0] = level != null && level.dimension() == dimension ? there[0] + 1 : 0;
                if (there[0] >= settle) {
                    done[0] = true;
                    check(name, ok.getAsBoolean());
                }
            });
        }
        step(0, () -> {
            if (!done[0]) {
                check(name + " (never got there)", false);
            }
        });
    }

    /** A check that needs no world state. */
    private void check(String name, boolean ok) {
        if (!ok) {
            failures++;
        }
        LOGGER.info("[OMORITEST] {} {}", ok ? "PASS" : "FAIL", name);
    }

    /** The player uses one of WHITE SPACE's room things (as a right click on it would). */
    /** The WHITE SPACE scene on screen, or null. */
    @Nullable
    /** Leaves the world and opens it again (the test goes on once the player is back in it). */
    private static void rejoin() {
        Minecraft mc = Minecraft.getInstance();
        LOGGER.info("[OMORITEST] leaving the world, to join it again");
        boolean[] reopened = {false};
        java.util.function.Consumer<ClientTickEvent.Post> reopen = new java.util.function.Consumer<>() {
            @Override
            public void accept(ClientTickEvent.Post event) {
                if (!reopened[0] && mc.level == null && mc.getSingleplayerServer() == null) {
                    reopened[0] = true;
                    LOGGER.info("[OMORITEST] joining the world again");
                    mc.createWorldOpenFlows().openWorld("New World", () -> LOGGER.info("[OMORITEST] couldn't join again"));
                }
            }
        };
        NeoForge.EVENT_BUS.addListener(reopen);
        mc.level.disconnect();
        mc.disconnect(new net.minecraft.client.gui.screens.GenericMessageScreen(Component.translatable("menu.savingLevel")));
    }

    /** Every "Mari?" in the player's dimension. */
    /**
     * OMORI walked into WHITE SPACE's way back: it is still there (the way back is not for it), while anyone else may go
     * through.
     */
    private static boolean wayBackOnlyForOthers(ServerPlayer player) {
        var doors = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.battle.WhiteDoorEntity.class, player.getBoundingBox().inflate(14));
        var other = net.neoforged.neoforge.common.util.FakePlayerFactory.get(player.serverLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("follower".getBytes()), "follower"));
        LOGGER.info("[OMORITEST] in {} doors {} open {} for OMORI {} for another {}", player.level().dimension().location(), doors.size(),
                doors.size() == 1 && doors.get(0).isOpen(), doors.size() == 1 && doors.get(0).mayGoThrough(player),
                doors.size() == 1 && doors.get(0).mayGoThrough(other));
        return WhiteSpace.isIn(player.level()) && doors.size() == 1 && doors.get(0).isOpen() && !doors.get(0).mayGoThrough(player)
                && doors.get(0).mayGoThrough(other);
    }

    /** A camera over the local player (a little behind it), looking down at it. */
    private static net.minecraft.world.entity.Marker topCamera() {
        Minecraft mc = Minecraft.getInstance();
        net.minecraft.world.entity.Marker top = new net.minecraft.world.entity.Marker(net.minecraft.world.entity.EntityType.MARKER, mc.level);
        Vec3 back = Vec3.directionFromRotation(0, mc.player.yBodyRot).scale(-0.6);
        Vec3 at = mc.player.position().add(back).add(0, 2.9, 0);
        top.moveTo(at.x, at.y, at.z, mc.player.yBodyRot, 75);
        top.setOldPosAndRot();
        return top;
    }

    /** A camera where the STAB's own is (DefeatScreen): 3 blocks in front of the local player, a little to its side. */
    private static net.minecraft.world.entity.Marker frontCamera() {
        Minecraft mc = Minecraft.getInstance();
        net.minecraft.world.entity.Marker front = new net.minecraft.world.entity.Marker(net.minecraft.world.entity.EntityType.MARKER, mc.level);
        float yaw = mc.player.yBodyRot * Mth.DEG_TO_RAD;
        Vec3 facing = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw)), side = new Vec3(facing.z, 0, -facing.x);
        Vec3 at = mc.player.position().add(facing.scale(3.0)).add(side.scale(0.9)).add(0, 1.35, 0);
        Vec3 to = mc.player.position().add(0, 1.0, 0).subtract(at);
        front.moveTo(at.x, at.y, at.z, (float) Math.toDegrees(Math.atan2(-to.x, to.z)),
                (float) -Math.toDegrees(Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z))));
        front.setOldPosAndRot();
        return front;
    }

    /** A camera behind the local player to its left, a little over it, looking at its chest. */
    private static net.minecraft.world.entity.Marker diagonalCamera() {
        Minecraft mc = Minecraft.getInstance();
        net.minecraft.world.entity.Marker diagonal = new net.minecraft.world.entity.Marker(net.minecraft.world.entity.EntityType.MARKER, mc.level);
        Vec3 way = Vec3.directionFromRotation(0, mc.player.yBodyRot + 135);
        Vec3 at = mc.player.position().add(way.scale(2.4)).add(0, 1.8, 0);
        Vec3 to = mc.player.position().add(0, 1.1, 0).subtract(at);
        diagonal.moveTo(at.x, at.y, at.z, (float) Math.toDegrees(Math.atan2(-to.x, to.z)),
                (float) -Math.toDegrees(Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z))));
        diagonal.setOldPosAndRot();
        return diagonal;
    }

    /** A camera 2.4 blocks to the local player's right, looking at it. */
    private static net.minecraft.world.entity.Marker sideCamera() {
        Minecraft mc = Minecraft.getInstance();
        net.minecraft.world.entity.Marker side = new net.minecraft.world.entity.Marker(net.minecraft.world.entity.EntityType.MARKER, mc.level);
        Vec3 right = Vec3.directionFromRotation(0, mc.player.yBodyRot + 90);
        Vec3 at = mc.player.position().add(right.scale(2.4)).add(0, 0.9, 0);
        side.moveTo(at.x, at.y, at.z, mc.player.yBodyRot - 90, 5);
        side.setOldPosAndRot();
        return side;
    }

    /** A glitch of a kind with that seed (a middling DUST SLIME?), turned to yaw, moving by itself or not. */
    private static com.omori.omorimod.glitch.GlitchMob spawnGlitch(net.minecraft.server.level.ServerLevel level, com.omori.omorimod.glitch.GlitchKind kind,
                                                                  int seed, double x, double y, double z, float yaw, boolean ai) {
        com.omori.omorimod.glitch.GlitchMob glitch = com.omori.omorimod.glitch.GlitchEntities.type(kind).create(level);
        glitch.setSeed(seed);
        if (glitch instanceof com.omori.omorimod.glitch.GlitchDustBunny dust) {
            dust.setSize(2, true);
        }
        glitch.setNoAi(!ai);
        glitch.setPersistenceRequired();
        glitch.moveTo(x, y, z, yaw, 0);
        glitch.setYHeadRot(yaw);
        glitch.setYBodyRot(yaw);
        level.addFreshEntity(glitch);
        return glitch;
    }

    /** Every glitch in the player's level gone (not beaten: nothing comes apart). */
    private static void discardGlitches(ServerPlayer player) {
        player.serverLevel().getEntitiesOfClass(com.omori.omorimod.glitch.GlitchMob.class, player.getBoundingBox().inflate(256))
                .forEach(net.minecraft.world.entity.Entity::discard);
    }

    /**
     * The fear of heights' arena before its fight: its house's things, its stairs (stairs), the cords' hands, the landing
     * given way at its rim; nothing up there; then, down on the landing, the fear showing itself up the stairs (a film:
     * no bar yet), the stairs giving way into the dark, it coming down to the landing's edge; then its bar, its dark.
     */
    /**
     * The fear of spiders showing itself: nothing in its big room until OMORI comes in (the room 41 x 41, 40 high, black over
     * what one sees, its ceiling far up); then the camera taken up into the dark before OMORI, it dropping out of it onto
     * the floor there, the scare; then the fight. (It is put in the room's middle after, for the arena's other checks.)
     */
    private void spidersReveal(com.omori.omorimod.fear.FearArena.Arena arena) {
        Minecraft mc = Minecraft.getInstance();
        int floor = com.omori.omorimod.fear.FearArena.SPIDERS_FLOOR, h = com.omori.omorimod.fear.FearArena.SPIDERS_HALF;
        step(70, () -> { });
        serverCheck(1, "spiders: in the hall no fear yet; the room 41 x 41 and 40 high, black over what one sees, its ceiling far up", player -> {
            var level = player.serverLevel();
            boolean noFear = fearOf(player, arena) == null;
            var dark = com.omori.omorimod.fear.FearArenaBlocks.DARK.get();
            boolean big = level.getBlockState(new net.minecraft.core.BlockPos(arena.x + h, floor, h)).is(com.omori.omorimod.fear.FearArenaBlocks.FLOOR.get())
                    && level.getBlockState(new net.minecraft.core.BlockPos(arena.x - h, floor + com.omori.omorimod.fear.FearArena.SPIDERS_TALL - 1, -h)).isAir()
                    && level.getBlockState(new net.minecraft.core.BlockPos(arena.x, floor + 20, -h - 1)).is(com.omori.omorimod.fear.FearArenaBlocks.WALLPAPER.get())
                    && level.getBlockState(new net.minecraft.core.BlockPos(arena.x, floor + com.omori.omorimod.fear.FearArena.SPIDERS_DARK_FULL + 2, -h - 1)).is(dark)
                    && level.getBlockState(new net.minecraft.core.BlockPos(arena.x, floor + com.omori.omorimod.fear.FearArena.SPIDERS_TALL, 0)).is(dark)
                    && !level.getBlockState(new net.minecraft.core.BlockPos(arena.x + 5, floor + 1, h + 1)).isAir();
            LOGGER.info("[OMORITEST] spiders before: fear {}, room {}", !noFear, big);
            return noFear && big;
        });
        step(1, () -> com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(new Vec3(arena.x + 0.5, floor + 2.5, h - 1.5), new Vec3(arena.x + 0.5, floor + 9, -4))));
        step(3, () -> screenshot("omoritest_arena_spiders_room.png"));
        step(0, () -> com.omori.omorimod.client.CameraFix.cameraOn(mc.player));
        // Into the room, looking on into it (north).
        serverCheck(1, "(spiders: into the room)", player -> {
            player.teleportTo(player.serverLevel(), arena.x + 0.5, floor + 1, h - 3.5, 180, 0);
            return true;
        });
        step(3, () -> check("spiders: something up in the dark: a film (the camera taken)",
                com.omori.omorimod.client.FearRevealClient.playing() && mc.screen instanceof com.omori.omorimod.client.CinematicScreen));
        serverCheck(1, "spiders: it up in the dark before OMORI, still, no bar yet", player -> {
            var fear = fearOf(player, arena);
            LOGGER.info("[OMORITEST] spiders reveal: {}", fear == null ? null : fear.position() + " noAi " + fear.isNoAi() + " revealed " + fear.revealed());
            return fear != null && fear.getY() > floor + 20 && fear.isNoAi() && !fear.revealed() && fear.getZ() < player.getZ() - 5;
        });
        step(20, () -> screenshot("omoritest_arena_spiders_reveal.png"));
        step(11, () -> screenshot("omoritest_arena_spiders_reveal_drop.png"));
        step(10, () -> screenshot("omoritest_arena_spiders_reveal2.png"));
        serverCheck(1, "spiders: dropped out of the dark onto the floor before OMORI", player -> {
            var fear = fearOf(player, arena);
            double ahead = player.getZ() - fear.getZ();
            LOGGER.info("[OMORITEST] spiders dropped: {}, {} ahead", fear.position(), ahead);
            return Math.abs(fear.getY() - (floor + 1)) < 0.1 && ahead > 5 && ahead < 9 && Math.abs(fear.getX() - player.getX()) < 1;
        });
        serverCheck(24, "spiders: shown: fighting", player -> {
            var fear = fearOf(player, arena);
            return !fear.isNoAi() && fear.revealed() && !fear.isInvulnerable();
        });
        step(1, () -> mc.options.hideGui = false);
        step(20, () -> check("spiders: the film over, its bar on the screen",
                !com.omori.omorimod.client.FearRevealClient.playing() && !(mc.screen instanceof com.omori.omorimod.client.CinematicScreen)
                        && net.minecraft.Util.getMillis() - com.omori.omorimod.client.FearBossBars.lastDrawn < 500));
        step(1, () -> mc.options.hideGui = true);
        serverCheck(1, "(spiders: it in the room's middle)", player -> {
            Vec3 at = arena.fearAt();
            fearOf(player, arena).teleportTo(at.x, at.y, at.z);
            return true;
        });
    }

    /**
     * The fear of spiders' HEART at a stage's threshold: untouchable a few seconds (a blow takes nothing) and up into the
     * dark at once; then to be hurt again, and down again (somewhere: the tests say so). (Put back in the room's middle.)
     */
    private void spidersShield(com.omori.omorimod.fear.FearArena.Arena arena, int stage) {
        int floor = com.omori.omorimod.fear.FearArena.SPIDERS_FLOOR;
        serverCheck(1, "spiders, stage " + stage + ": its HEART at the threshold: untouchable, up into the dark at once", player -> {
            var fear = fearOf(player, arena);
            float had = fear.getHealth();
            fear.invulnerableTime = 0;
            fear.hurt(player.damageSources().playerAttack(player), 20);
            var climbing = com.omori.omorimod.fear.FearArena.climbing();
            LOGGER.info("[OMORITEST] spiders, stage {}: {} ({}), shielded {}, HEART {} -> {}", stage, fear.position(), climbing,
                    com.omori.omorimod.fear.FearArena.shielded(), had, fear.getHealth());
            com.omori.omorimod.fear.FearArena.climbNow(com.omori.omorimod.fear.FearArena.DROP);
            return com.omori.omorimod.fear.FearArena.shielded() && fear.isInvulnerable() && fear.getHealth() == had
                    && (climbing == com.omori.omorimod.fear.FearArena.Climb.UP || climbing == com.omori.omorimod.fear.FearArena.Climb.WAIT);
        });
        serverCheck(com.omori.omorimod.fear.FearArena.PHASE_SHIELD, "spiders, stage " + stage + ": a few seconds later, to be hurt again", player ->
                !com.omori.omorimod.fear.FearArena.shielded() && !fearOf(player, arena).isInvulnerable());
        serverCheck(30, "spiders, stage " + stage + ": down again", player -> {
            var fear = fearOf(player, arena);
            LOGGER.info("[OMORITEST] spiders, stage {}, down: {} ({})", stage, fear.position(), com.omori.omorimod.fear.FearArena.climbing());
            boolean down = com.omori.omorimod.fear.FearArena.climbing() == com.omori.omorimod.fear.FearArena.Climb.NONE && Math.abs(fear.getY() - (floor + 1)) < 0.1;
            Vec3 at = arena.fearAt();
            fear.setNoAi(true);
            fear.teleportTo(at.x, at.y, at.z);
            return down;
        });
    }

    /**
     * The fear of spiders' fight: the dark over its room; up into the dark fast and down again: somewhere (slowly); after
     * its BABY SPIDERS rained down out of the dark (none hurt by the fall); behind OMORI, unseen (the camera turned to it,
     * the scare, a blow much worse than its others) or seen in time (all that but the blow).
     */
    private void spidersClimbs(com.omori.omorimod.fear.FearArena.Arena arena) {
        Minecraft mc = Minecraft.getInstance();
        int floor = com.omori.omorimod.fear.FearArena.SPIDERS_FLOOR, hang = com.omori.omorimod.fear.FearArena.HANG;
        int up = com.omori.omorimod.fear.FearArena.CLIMB_UP, waits = com.omori.omorimod.fear.FearArena.UP_WAIT;
        step(1, () -> check("spiders: a dark over the room from 6 blocks up, thicker little by little, nothing seen from 30",
                com.omori.omorimod.client.FearArenaClient.spidersDarkness(5) == 0 && com.omori.omorimod.client.FearArenaClient.spidersDarkness(10) < 0.15F
                        && Math.abs(com.omori.omorimod.client.FearArenaClient.spidersDarkness(18) - 0.5F) < 0.05F
                        && com.omori.omorimod.client.FearArenaClient.spidersDarkness(26) > 0.85F && com.omori.omorimod.client.FearArenaClient.spidersDarkness(30) >= 1));
        serverCheck(1, "(spiders: OMORI before it, looking up)", player -> {
            player.teleportTo(player.serverLevel(), arena.x + 0.5, floor + 1, 7.5, 180, -55);
            return true;
        });
        step(10, () -> screenshot("omoritest_arena_spiders_dark.png"));
        // Up and down somewhere.
        serverCheck(1, "(spiders: up into the dark, then down somewhere)", player -> {
            com.omori.omorimod.fear.FearArena.climbNow(com.omori.omorimod.fear.FearArena.DROP);
            return true;
        });
        serverCheck(up + 3, "spiders: gone up into the dark, fast", player -> {
            var fear = fearOf(player, arena);
            LOGGER.info("[OMORITEST] spiders up: {} ({})", fear.position(), com.omori.omorimod.fear.FearArena.climbing());
            return fear.getY() > floor + hang - 1 && com.omori.omorimod.fear.FearArena.climbing() == com.omori.omorimod.fear.FearArena.Climb.WAIT;
        });
        serverCheck(waits + com.omori.omorimod.fear.FearArena.DROP_TICKS / 2, "spiders: coming down somewhere, slowly", player -> {
            var fear = fearOf(player, arena);
            LOGGER.info("[OMORITEST] spiders coming down: {} ({})", fear.position(), com.omori.omorimod.fear.FearArena.climbing());
            return fear.getY() > floor + 2 && fear.getY() < floor + hang - 2 && com.omori.omorimod.fear.FearArena.climbing() == com.omori.omorimod.fear.FearArena.Climb.DROP;
        });
        serverCheck(com.omori.omorimod.fear.FearArena.DROP_TICKS / 2 + 3, "spiders: down on the floor somewhere in the room, going on", player -> {
            var fear = fearOf(player, arena);
            LOGGER.info("[OMORITEST] spiders down: {} ({}), noAi {}", fear.position(), com.omori.omorimod.fear.FearArena.climbing(), fear.isNoAi());
            return Math.abs(fear.getY() - (floor + 1)) < 0.1 && !fear.isNoAi() && com.omori.omorimod.fear.FearArena.inRoom(fear)
                    && com.omori.omorimod.fear.FearArena.climbing() == com.omori.omorimod.fear.FearArena.Climb.NONE;
        });
        // Up, its spiders raining down.
        int[] spidersHad = {0};
        serverCheck(1, "(spiders: up again, its spiders raining down)", player -> {
            spidersHad[0] = fearSpiders(player).size();
            com.omori.omorimod.fear.FearArena.climbNow(com.omori.omorimod.fear.FearArena.RAIN);
            return true;
        });
        serverCheck(up + waits + 50, "spiders: up there, its BABY SPIDERS dropping out of the dark", player -> {
            LOGGER.info("[OMORITEST] spiders raining: {} ({})", fearSpiders(player).size(), com.omori.omorimod.fear.FearArena.climbing());
            return com.omori.omorimod.fear.FearArena.climbing() == com.omori.omorimod.fear.FearArena.Climb.RAIN && fearSpiders(player).size() > spidersHad[0];
        });
        step(1, () -> com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(new Vec3(arena.x + 9, floor + 3, 9), new Vec3(arena.x, floor + 2, 0))));
        step(3, () -> screenshot("omoritest_arena_spiders_rain.png"));
        step(0, () -> com.omori.omorimod.client.CameraFix.cameraOn(mc.player));
        serverCheck(com.omori.omorimod.fear.FearArena.RAIN_TICKS - 50 + com.omori.omorimod.fear.FearArena.DROP_TICKS + 2,
                "spiders: " + com.omori.omorimod.fear.FearArena.RAIN_SPIDERS[0] + " of them at the first stage, all down, none hurt by the fall; it down after", player -> {
            var spiders = fearSpiders(player);
            var fear = fearOf(player, arena);
            LOGGER.info("[OMORITEST] spiders down: {} (had {}): {}; it at {} ({})", spiders.size(), spidersHad[0],
                    spiders.stream().map(s -> s.getHealth() + "/" + s.getMaxHealth() + " at " + s.getY()).toList(), fear.position(), com.omori.omorimod.fear.FearArena.climbing());
            return spiders.size() == spidersHad[0] + com.omori.omorimod.fear.FearArena.RAIN_SPIDERS[0]
                    && spiders.stream().allMatch(s -> s.getHealth() >= s.getMaxHealth() && s.onGround() && s.getY() < floor + 2)
                    && com.omori.omorimod.fear.FearArena.climbing() == com.omori.omorimod.fear.FearArena.Climb.NONE;
        });
        serverCheck(1, "spiders: its BABY SPIDERS give nothing beaten (no CLAMS, no EXP)", player -> {
            var spider = fearSpiders(player).get(0);
            int clams = ClamsUtil.get(player);
            long exp = OmoriExp.getTotal(player);
            spider.hurt(player.damageSources().playerAttack(player), 10000);
            int orbs = player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, spider.getBoundingBox().inflate(4)).size();
            LOGGER.info("[OMORITEST] a spider of its beaten: dead {}, CLAMS {} -> {}, EXP {} -> {}, orbs {}", !spider.isAlive(), clams, ClamsUtil.get(player),
                    exp, OmoriExp.getTotal(player), orbs);
            return !spider.isAlive() && ClamsUtil.get(player) == clams && OmoriExp.getTotal(player) == exp && orbs == 0;
        });
        commands(1, "kill @e[tag=" + com.omori.omorimod.fear.FearArena.SPIDER_TAG + "]");
        // Behind OMORI, unseen: the camera turned, the scare, its blow.
        commands(1, "gamemode survival", "effect clear @s");
        float[] heartHad = {0};
        serverCheck(1, "(spiders: OMORI looking away; it up, to come down behind)", player -> {
            player.setHealth(player.getMaxHealth());
            heartHad[0] = player.getHealth();
            player.teleportTo(player.serverLevel(), arena.x + 0.5, floor + 1, 0.5, 180, 0);
            com.omori.omorimod.fear.FearArena.climbNow(com.omori.omorimod.fear.FearArena.AMBUSH);
            return true;
        });
        serverCheck(up + waits + 3, "spiders: coming down behind OMORI, out of the dark", player -> {
            var fear = fearOf(player, arena);
            LOGGER.info("[OMORITEST] spiders behind: {} (OMORI at {}, {})", fear.position(), player.position(), com.omori.omorimod.fear.FearArena.climbing());
            return com.omori.omorimod.fear.FearArena.climbing() == com.omori.omorimod.fear.FearArena.Climb.AMBUSH
                    && fear.getZ() > player.getZ() + 2 && fear.getY() > floor + 8;
        });
        step(20, () -> com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(mc.player.position().add(6, 2.5, 1.5), mc.player.position().add(0, 4, 2.5))));
        step(2, () -> screenshot("omoritest_arena_spiders_ambush.png"));
        step(0, () -> com.omori.omorimod.client.CameraFix.cameraOn(mc.player));
        serverCheck(com.omori.omorimod.fear.FearArena.AMBUSH_DOWN - 22 + 2, "spiders: not seen in time: it comes", player ->
                com.omori.omorimod.fear.FearArena.climbing() == com.omori.omorimod.fear.FearArena.Climb.FALL
                        || com.omori.omorimod.fear.FearArena.climbing() == com.omori.omorimod.fear.FearArena.Climb.NONE);
        step(1, () -> check("spiders: OMORI's camera turned to it (the scare)", com.omori.omorimod.client.FearRevealClient.playing()));
        step(2, () -> screenshot("omoritest_arena_spiders_ambush_scare.png"));
        serverCheck(com.omori.omorimod.fear.FearArena.FALL_TICKS + 3, "spiders: down behind OMORI, its blow much worse than its others", player -> {
            var fear = fearOf(player, arena);
            float lost = (heartHad[0] - player.getHealth()) / player.getMaxHealth();
            LOGGER.info("[OMORITEST] spiders' blow from behind: {} of HEART ({} -> {}); it at {} ({})", lost, heartHad[0], player.getHealth(), fear.position(),
                    com.omori.omorimod.fear.FearArena.climbing());
            return lost > 0.25F && Math.abs(fear.getY() - (floor + 1)) < 0.1 && com.omori.omorimod.fear.FearArena.climbing() == com.omori.omorimod.fear.FearArena.Climb.NONE;
        });
        // Behind OMORI, seen in time: the camera turned, the scare, no blow.
        serverCheck(30, "(spiders: up again, to come down behind)", player -> {
            player.setHealth(player.getMaxHealth());
            heartHad[0] = player.getHealth();
            player.teleportTo(player.serverLevel(), arena.x + 0.5, floor + 1, 0.5, 180, 0);
            fearOf(player, arena).setNoAi(true);
            com.omori.omorimod.fear.FearArena.climbNow(com.omori.omorimod.fear.FearArena.AMBUSH);
            return true;
        });
        step(up + waits + 12, () -> {
            var fear = mc.level.getEntitiesOfClass(com.omori.omorimod.something.SomethingMob.class, mc.player.getBoundingBox().inflate(60),
                    m -> m.kind() == arena.kind).stream().findFirst().orElse(null);
            if (fear != null) {
                Vec3 eye = mc.player.getEyePosition(), to = fear.position().add(0, 1.5, 0).subtract(eye);
                mc.player.setYRot((float) Math.toDegrees(Math.atan2(-to.x, to.z)));
                mc.player.setXRot((float) -Math.toDegrees(Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z))));
            }
        });
        serverCheck(4, "spiders: looked at before it came: it comes, no more", player -> {
            LOGGER.info("[OMORITEST] spiders seen: {} ({})", fearOf(player, arena).position(), com.omori.omorimod.fear.FearArena.climbing());
            return com.omori.omorimod.fear.FearArena.climbing() == com.omori.omorimod.fear.FearArena.Climb.FALL
                    || com.omori.omorimod.fear.FearArena.climbing() == com.omori.omorimod.fear.FearArena.Climb.NONE;
        });
        step(1, () -> check("spiders: seen, OMORI's camera turned to it all the same (the scare)", com.omori.omorimod.client.FearRevealClient.playing()));
        serverCheck(com.omori.omorimod.fear.FearArena.FALL_TICKS + 4, "spiders: down on the floor after; no blow", player -> {
            var fear = fearOf(player, arena);
            LOGGER.info("[OMORITEST] spiders seen, down: {}, HEART {} -> {}", fear.position(), heartHad[0], player.getHealth());
            return player.getHealth() >= heartHad[0] && Math.abs(fear.getY() - (floor + 1)) < 0.1
                    && com.omori.omorimod.fear.FearArena.climbing() == com.omori.omorimod.fear.FearArena.Climb.NONE;
        });
        commands(1, "gamemode creative");
        serverCheck(1, "(spiders: it back in the room's middle, still)", player -> {
            var fear = fearOf(player, arena);
            Vec3 at = arena.fearAt();
            fear.setNoAi(true);
            fear.teleportTo(at.x, at.y, at.z);
            return true;
        });
    }

    /** The BABY SPIDERS the fear of spiders brought down out of the dark, about. */
    private static java.util.List<com.omori.omorimod.something.SomethingMob> fearSpiders(net.minecraft.server.level.ServerPlayer player) {
        return player.serverLevel().getEntitiesOfClass(com.omori.omorimod.something.SomethingMob.class, player.getBoundingBox().inflate(60),
                m -> m.isAlive() && m.getTags().contains(com.omori.omorimod.fear.FearArena.SPIDER_TAG));
    }

    private void heightsReveal(com.omori.omorimod.fear.FearArena.Arena arena) {
        Minecraft mc = Minecraft.getInstance();
        int room = com.omori.omorimod.fear.FearArena.HEIGHTS_ROOM, landing = com.omori.omorimod.fear.FearArena.LANDING;
        step(40, () -> { });
        serverCheck(1, "heights: up in the house no fear yet; doors, clock, window, boxes; stairs as stairs; hands at the cords' ends; the landing given way at its rim", player -> {
            var level = player.serverLevel();
            boolean noFear = fearOf(player, arena) == null;
            var step = level.getBlockState(new net.minecraft.core.BlockPos(arena.x, room - 1 - 10, 11));
            boolean stairs = step.getBlock() instanceof net.minecraft.world.level.block.StairBlock
                    && step.getValue(net.minecraft.world.level.block.StairBlock.FACING) == net.minecraft.core.Direction.NORTH;
            boolean things = level.getBlockState(new net.minecraft.core.BlockPos(arena.x - 8, room + 1, -9)).is(com.omori.omorimod.fear.FearArenaBlocks.DOOR_LOWER.get())
                    && level.getBlockState(new net.minecraft.core.BlockPos(arena.x - 8, room + 2, -9)).is(com.omori.omorimod.fear.FearArenaBlocks.DOOR_UPPER.get())
                    && level.getBlockState(new net.minecraft.core.BlockPos(arena.x - 10, room + 1, -8)).is(com.omori.omorimod.fear.FearArenaBlocks.CLOCK_LOWER.get())
                    && level.getBlockState(new net.minecraft.core.BlockPos(arena.x, room + 2, -9)).is(com.omori.omorimod.fear.FearArenaBlocks.WINDOW_LEFT.get())
                    && level.getBlockState(new net.minecraft.core.BlockPos(arena.x - 6, room + 1, -8)).is(com.omori.omorimod.fear.FearArenaBlocks.BOX.get());
            int hands = 0;
            for (int x = -11; x <= 11; x++) for (int y = 101; y <= room + 4; y++) for (int z = -6; z <= 62; z++) {
                if ((Math.abs(x) == 11 || z == 62) && level.getBlockState(new net.minecraft.core.BlockPos(arena.x + x, y, z)).is(com.omori.omorimod.fear.FearArenaBlocks.CORD_END.get())) {
                    hands++;
                }
            }
            int whole = arenaCount(player, arena);
            LOGGER.info("[OMORITEST] heights before: fear {}, step {}, things {}, hands {}, landing {} of 225", !noFear, step, things, hands, whole);
            return noFear && stairs && things && hands > 10 && whole > 140 && whole < 215;
        });
        step(1, () -> com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(new Vec3(arena.x + 4.5, room + 3.2, -1.5), new Vec3(arena.x - 3, room + 1.5, -9))));
        step(3, () -> screenshot("omoritest_arena_heights_house.png"));
        step(1, () -> com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(new Vec3(arena.x - 7.6, room + 2.6, -4.8), new Vec3(arena.x - 9.5, room + 1.9, -7.6))));
        step(3, () -> screenshot("omoritest_arena_heights_clock.png"));
        step(1, () -> com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(new Vec3(arena.x - 5.5, room + 2.2, -6.2), new Vec3(arena.x - 7.5, room + 1.8, -9))));
        step(3, () -> screenshot("omoritest_arena_heights_door.png"));
        step(1, () -> com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(new Vec3(arena.x + 9.5, landing + 9, 61.5), new Vec3(arena.x, landing, 50))));
        step(3, () -> screenshot("omoritest_arena_heights_landing.png"));
        step(0, () -> com.omori.omorimod.client.CameraFix.cameraOn(mc.player));
        // Down the stairs and onto the landing, still looking down them (south).
        serverCheck(1, "(heights: down on the landing)", player -> {
            player.teleportTo(player.serverLevel(), arena.x + 0.5, landing + 1, 51.5, 0, 15);
            return true;
        });
        step(5, () -> check("heights: something behind: a film (the camera taken)",
                com.omori.omorimod.client.FearRevealClient.playing() && mc.screen instanceof com.omori.omorimod.client.CinematicScreen));
        serverCheck(1, "heights: it up the stairs, still, no bar yet", player -> {
            var fear = fearOf(player, arena);
            LOGGER.info("[OMORITEST] heights reveal: {}", fear == null ? null : fear.position() + " noAi " + fear.isNoAi() + " revealed " + fear.revealed());
            return fear != null && fear.getY() > landing + 6 && fear.isNoAi() && !fear.revealed();
        });
        step(30, () -> screenshot("omoritest_arena_heights_reveal.png"));
        step(30, () -> screenshot("omoritest_arena_heights_reveal2.png"));
        serverCheck(1, "heights: it coming down the stairs, those behind it giving way from the top down, those under it not yet", player -> {
            var level = player.serverLevel();
            var fear = fearOf(player, arena);
            boolean upperGone = level.getBlockState(new net.minecraft.core.BlockPos(arena.x, room - 1 - 20, 21)).isAir();
            boolean footThere = !level.getBlockState(new net.minecraft.core.BlockPos(arena.x, landing + 1, 44)).isAir();
            boolean falling = !level.getEntitiesOfClass(net.minecraft.world.entity.item.FallingBlockEntity.class,
                    new net.minecraft.world.phys.AABB(arena.x - 3, 0, 0, arena.x + 3, 320, 50)).isEmpty();
            LOGGER.info("[OMORITEST] heights coming down: {}, upper gone {}, foot there {}, falling {}", fear == null ? null : fear.position(), upperGone, footThere, falling);
            return fear != null && fear.getZ() > 39 && fear.getZ() < 45 && upperGone && footThere && falling;
        });
        serverCheck(32, "heights: shown: every step gone, it down at the landing's edge, fighting", player -> {
            var level = player.serverLevel();
            var fear = fearOf(player, arena);
            boolean gone = level.getBlockState(new net.minecraft.core.BlockPos(arena.x, room - 1 - 20, 21)).isAir()
                    && level.getBlockState(new net.minecraft.core.BlockPos(arena.x - 1, room - 1, 1)).isAir();
            LOGGER.info("[OMORITEST] heights shown: {}, stairs gone {}", fear == null ? null : fear.position() + " noAi " + fear.isNoAi() + " revealed " + fear.revealed(), gone);
            return fear != null && !fear.isNoAi() && fear.revealed() && fear.position().distanceTo(arena.fearAt()) < 1.5 && gone;
        });
        step(1, () -> mc.options.hideGui = false);
        step(20, () -> check("heights: the film over, its bar on the screen",
                !com.omori.omorimod.client.FearRevealClient.playing() && !(mc.screen instanceof com.omori.omorimod.client.CinematicScreen)
                        && net.minecraft.Util.getMillis() - com.omori.omorimod.client.FearBossBars.lastDrawn < 500));
        step(1, () -> check("heights: its dark closing round the screen", com.omori.omorimod.client.InTheDarkOverlay.strength() > 0.9F));
        step(1, () -> screenshot("omoritest_arena_heights_hud.png"));
        step(1, () -> mc.options.hideGui = true);
        serverCheck(1, "heights: nothing broken in the arena", player -> {
            var p = new net.minecraft.core.BlockPos(arena.x, landing, 52);
            boolean broke = player.gameMode.destroyBlock(p);
            return !broke && !player.serverLevel().getBlockState(p).isAir();
        });
    }

    /**
     * The fear of drowning's fight at {@code stage}: a black hand (now, not at its time) holds OMORI and pulls it, 1.5
     * blocks a second, to the floor or a black rock of the stage's water, and keeps holding it there; the keys to press in
     * turn (a letter, SPACE, so many times by stage) in OMORI's windows; a wrong one and they start over; all of them and
     * it lets go. ({@code all}: the pull and the holding on there too, and how it looks.)
     */
    private void blackHandGrab(com.omori.omorimod.fear.FearArena.Arena arena, int stage, boolean all) {
        Minecraft mc = Minecraft.getInstance();
        Vec3[] to = {null}, from = {null};
        long[] at = {0};
        if (stage == 1) {
            step(0, () -> check("drowning: a black hand every 13, 10, 7 seconds by stage",
                    java.util.Arrays.equals(com.omori.omorimod.fear.FearArena.GRAB_EVERY, new int[] {260, 200, 140})));
        }
        serverCheck(1, "(drowning, stage " + stage + ": a black hand for OMORI now)", player -> {
            com.omori.omorimod.fear.FearArena.grabSoon();
            return true;
        });
        serverCheck(2, "drowning, stage " + stage + ": a black hand holds OMORI, pulling it to the floor or a black rock of the stage's water", player -> {
            to[0] = com.omori.omorimod.fear.FearArena.grabbedTo(player);
            from[0] = player.position();
            at[0] = player.level().getGameTime();
            int bottom = com.omori.omorimod.fear.FearArena.wellBottom(stage);
            int top = stage == 1 ? com.omori.omorimod.fear.FearArena.WELL_TOP : com.omori.omorimod.fear.FearArena.WELL_FLOORS[stage - 2];
            LOGGER.info("[OMORITEST] drowning, stage {}: held at {}, pulled to {} (next to it: {})", stage, from[0], to[0], to[0] == null ? "-"
                    : java.util.stream.Stream.of(net.minecraft.core.Direction.values()).map(d -> player.level().getBlockState(
                    net.minecraft.core.BlockPos.containing(to[0]).relative(d)).getBlock().getName().getString()).distinct().toList());
            return to[0] != null && to[0].y >= bottom + 1 && to[0].y < top && Math.abs(to[0].x - (arena.x + 0.5)) <= 10 && Math.abs(to[0].z - 0.5) <= 10;
        });
        step(1, () -> {
            var screen = com.omori.omorimod.client.FearStruggleScreen.open();
            String keys = screen == null ? "" : screen.keys();
            LOGGER.info("[OMORITEST] drowning, stage {}: keys to press \"{}\"", stage, keys);
            boolean pattern = keys.length() == 2 * com.omori.omorimod.fear.FearArena.GRAB_KEYS[stage - 1];
            for (int i = 0; pattern && i < keys.length(); i++) {
                pattern = i % 2 == 1 ? keys.charAt(i) == ' ' : Character.isLetter(keys.charAt(i));
            }
            check("drowning, stage " + stage + ": the keys to press in turn on the screen (a letter, SPACE; "
                    + com.omori.omorimod.fear.FearArena.GRAB_KEYS[stage - 1] + " times)", screen != null && pattern && com.omori.omorimod.client.FearHands.grabbed(mc.player));
        });
        if (all) {
            serverCheck(20, "drowning: pulled 1.5 blocks a second", player -> {
                double secs = (player.level().getGameTime() - at[0]) / 20.0;
                double far = from[0].distanceTo(to[0]), gone = far - player.position().distanceTo(to[0]);
                LOGGER.info("[OMORITEST] drowning: {} blocks nearer in {} s ({} a second; it was {} away)", gone, secs, gone / secs, far);
                return far < 2.5 || Math.abs(gone / secs - 1.5) < 0.3;
            });
            // The hand's cord on the way, seen from beside it.
            step(1, () -> {
                Vec3 p = mc.player.position(), way = to[0].subtract(p).normalize(), side = way.cross(new Vec3(0, 1, 0));
                side = side.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : side.normalize();
                com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(p.add(way.scale(1.5)).add(side.scale(4.5)).add(0, 1.5, 0), p.add(way.scale(1.5))));
            });
            step(3, () -> screenshot("omoritest_arena_drowning_grab_cord.png"));
            step(0, () -> com.omori.omorimod.client.CameraFix.cameraOn(mc.player));
            serverCheck(1, "(drowning: almost there)", player -> {
                Vec3 near = to[0].add(from[0].subtract(to[0]).normalize().scale(1.5));
                player.teleportTo(near.x, near.y, near.z);
                return true;
            });
            serverCheck(60, "drowning: there, and still held", player -> {
                LOGGER.info("[OMORITEST] drowning: at {} (pulled to {})", player.position(), to[0]);
                return player.position().distanceTo(to[0]) < 0.8 && com.omori.omorimod.fear.FearArena.grabbedTo(player) != null;
            });
        }
        // A wrong key (none of them asks for an A): from the start again.
        step(1, () -> {
            var screen = com.omori.omorimod.client.FearStruggleScreen.open();
            if (screen != null) {
                screen.charTyped(screen.keys().charAt(0), 0);
                screen.charTyped(screen.keys().charAt(1), 0);
                screen.charTyped('a', 0);
            }
            check("drowning, stage " + stage + ": a wrong key and from the start again", screen != null && screen.done() == 0);
        });
        if (all) {
            step(12, () -> {
                var screen = com.omori.omorimod.client.FearStruggleScreen.open();
                if (screen != null) {
                    screen.charTyped(Character.toLowerCase(screen.keys().charAt(0)), 0);
                    screen.charTyped(' ', 0);
                    screen.charTyped(screen.keys().charAt(2), 0);
                }
            });
            step(1, () -> check("drowning: the keys pressed so far (small letters too)", com.omori.omorimod.client.FearStruggleScreen.open() != null
                    && com.omori.omorimod.client.FearStruggleScreen.open().done() == 3));
            step(2, () -> com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(mc.player.position().add(3, 1.5, -3), mc.player.position().add(0, 0.5, 0))));
            step(3, () -> screenshot("omoritest_arena_drowning_grab.png"));
            step(0, () -> com.omori.omorimod.client.CameraFix.cameraOn(mc.player));
        }
        step(1, () -> {
            var screen = com.omori.omorimod.client.FearStruggleScreen.open();
            if (screen != null) {
                for (int i = screen.done(); i < screen.keys().length(); i++) {
                    screen.charTyped(screen.keys().charAt(i), 0);
                }
            }
            check("drowning, stage " + stage + ": all the keys in turn and the screen goes", com.omori.omorimod.client.FearStruggleScreen.open() == null);
        });
        serverCheck(3, "drowning, stage " + stage + ": struggled free, the hand lets go", player ->
                com.omori.omorimod.fear.FearArena.grabbedTo(player) == null);
        step(1, () -> check("drowning, stage " + stage + ": nothing holds OMORI any more", !com.omori.omorimod.client.FearHands.grabbed(mc.player)
                && com.omori.omorimod.client.FearStruggleScreen.open() == null));
    }

    /** The fear of drowning's fight at {@code stage}: under its water, {@code perSecond} breath goes a second, none comes back. */
    private void breathGoing(int stage, int perSecond) {
        long[] from = {0};
        serverCheck(1, "(drowning, stage " + stage + ": full breath under its water)", player -> {
            player.setAirSupply(player.getMaxAirSupply());
            from[0] = player.level().getGameTime();
            return player.isEyeInFluid(net.minecraft.tags.FluidTags.WATER);
        });
        serverCheck(40, "drowning, stage " + stage + ": under its water " + perSecond + " breath a second goes, none comes back", player -> {
            long ticks = player.level().getGameTime() - from[0];
            int lost = player.getMaxAirSupply() - player.getAirSupply(), expected = (int) (ticks * perSecond / 20);
            LOGGER.info("[OMORITEST] drowning, stage {}: breath {} after {} ticks (lost {}, about {})", stage, player.getAirSupply(), ticks, lost, expected);
            return Math.abs(lost - expected) <= perSecond / 4 && com.omori.omorimod.fear.FearArena.phase(com.omori.omorimod.fear.FearArena.Arena.DROWNING) == stage;
        });
    }

    /**
     * The fear of drowning's fight gone on to {@code phase}: the screen all black meanwhile; then the hands at the bottom
     * hold OMORI and take it down as deep as the fear, and let go there; the fear at the new bottom (teleported there).
     */
    private void drowningStageOn(com.omori.omorimod.fear.FearArena.Arena arena, int phase) {
        Minecraft mc = Minecraft.getInstance();
        int bottom = com.omori.omorimod.fear.FearArena.wellBottom(phase);
        step(1, () -> check("drowning, stage " + phase + ": the screen all black meanwhile", com.omori.omorimod.client.FearBlackout.darkness() > 0.95F));
        serverCheck(1, "drowning, stage " + phase + ": it at the new bottom against the far wall already", player -> {
            var fear = fearOf(player, arena);
            LOGGER.info("[OMORITEST] drowning stage {}: fear at {}", phase, fear.position());
            return Math.abs(fear.getY() - (bottom + 1)) < 0.01 && fear.getZ() > com.omori.omorimod.fear.FearArena.WELL_HALF - 2;
        });
        step(com.omori.omorimod.fear.FearArena.BLACK_HOLD, () -> check("drowning, stage " + phase + ": the screen back, the hands hold OMORI",
                com.omori.omorimod.client.FearBlackout.darkness() < 0.95F && com.omori.omorimod.client.FearHands.holds(mc.player)));
        step(5, () -> com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(mc.player.position().add(2.5, -1.5, -2.5), mc.player.position().add(0, -0.5, 0))));
        step(2, () -> screenshot("omoritest_arena_drowning_held_" + phase + ".png"));
        step(0, () -> com.omori.omorimod.client.CameraFix.cameraOn(mc.player));
        serverCheck(80, "drowning, stage " + phase + ": taken down as deep as it", player -> {
            LOGGER.info("[OMORITEST] drowning stage {}: OMORI at {}", phase, player.position());
            return player.getY() < bottom + 2.5;
        });
        step(2, () -> check("drowning, stage " + phase + ": let go down there", !com.omori.omorimod.client.FearHands.holds(mc.player)));
        step(1, () -> check("drowning, stage " + phase + ": the bottom's dark thicker", com.omori.omorimod.client.FearArenaClient.wellDarkness() > (phase == 2 ? 0.8F : 0.9F)));
        step(1, () -> com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(mc.player.position().add(1.5, 4, -3), mc.player.position().add(0, -1, 4))));
        step(3, () -> screenshot("omoritest_arena_drowning_bottom_" + phase + ".png"));
        step(0, () -> com.omori.omorimod.client.CameraFix.cameraOn(mc.player));
    }

    /** Where to look at an arena's fear from (the fear of drowning: where it is now). */
    private static Vec3 fearSeen(com.omori.omorimod.fear.FearArena.Arena arena) {
        return arena == com.omori.omorimod.fear.FearArena.Arena.DROWNING
                ? com.omori.omorimod.fear.FearArena.inTheWaterAt(Math.max(1, com.omori.omorimod.fear.FearArena.phase(arena)), 2.5F).add(0, 3, 0)
                : arena.fearAt().add(0, 1.5, 0);
    }

    private static Vec3 fearSeenFrom(com.omori.omorimod.fear.FearArena.Arena arena) {
        return switch (arena) {
            case HEIGHTS -> arena.fearAt().add(3, 3.5, 12);
            case SPIDERS -> arena.fearAt().add(4, 3, 9);
            case DROWNING -> fearSeen(arena).add(2.5, 1, -7);
        };
    }

    /** The fear in that arena (FearArena.TAG), or null. */
    private static com.omori.omorimod.something.SomethingMob fearOf(net.minecraft.server.level.ServerPlayer player, com.omori.omorimod.fear.FearArena.Arena arena) {
        return player.serverLevel().getEntitiesOfClass(com.omori.omorimod.something.SomethingMob.class,
                new net.minecraft.world.phys.AABB(arena.x - 40, -64, -40, arena.x + 40, 320, 100),
                m -> m.getTags().contains(com.omori.omorimod.fear.FearArena.TAG)).stream().findFirst().orElse(null);
    }

    /**
     * What changes in an arena as its fight goes on: HEIGHTS, the landing's blocks; SPIDERS, the room's webs and its
     * lights (x100); DROWNING, the floors' blocks.
     */
    private static int arenaCount(net.minecraft.server.level.ServerPlayer player, com.omori.omorimod.fear.FearArena.Arena arena) {
        var level = player.serverLevel();
        int count = 0;
        net.minecraft.core.BlockPos.MutableBlockPos p = new net.minecraft.core.BlockPos.MutableBlockPos();
        switch (arena) {
            case HEIGHTS -> {
                for (int x = -7; x <= 7; x++) for (int z = 45; z <= 59; z++) {
                    if (!level.getBlockState(p.set(arena.x + x, com.omori.omorimod.fear.FearArena.LANDING, z)).isAir()) count++;
                }
            }
            case SPIDERS -> {
                int h = com.omori.omorimod.fear.FearArena.SPIDERS_HALF;
                for (int x = -h; x <= h; x++) for (int y = 101; y <= 106; y++) for (int z = -h; z <= h; z++) {
                    var state = level.getBlockState(p.set(arena.x + x, com.omori.omorimod.fear.FearArena.SPIDERS_FLOOR + y - 100, z));
                    if (state.is(net.minecraft.world.level.block.Blocks.COBWEB)) count++;
                    if (state.is(net.minecraft.world.level.block.Blocks.LIGHT)) count += 100;
                }
            }
            case DROWNING -> {
                for (int y : com.omori.omorimod.fear.FearArena.WELL_FLOORS) for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) {
                    if (!level.getBlockState(p.set(arena.x + x, y, z)).is(net.minecraft.world.level.block.Blocks.WATER)) count++;
                }
            }
        }
        return count;
    }

    /** A camera at {@code at}, looking at {@code target}. */
    private static net.minecraft.world.entity.Marker lookCamera(Vec3 at, Vec3 target) {
        Minecraft mc = Minecraft.getInstance();
        net.minecraft.world.entity.Marker camera = new net.minecraft.world.entity.Marker(net.minecraft.world.entity.EntityType.MARKER, mc.level);
        Vec3 to = target.subtract(at);
        camera.moveTo(at.x, at.y, at.z, (float) Math.toDegrees(Math.atan2(-to.x, to.z)),
                (float) -Math.toDegrees(Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z))));
        camera.setOldPosAndRot();
        return camera;
    }

    /** From its right, low and near, looking up under its raised arms at its chest. */
    private static net.minecraft.world.entity.Marker underCamera() {
        Minecraft mc = Minecraft.getInstance();
        net.minecraft.world.entity.Marker under = new net.minecraft.world.entity.Marker(net.minecraft.world.entity.EntityType.MARKER, mc.level);
        Vec3 right = Vec3.directionFromRotation(0, mc.player.yBodyRot + 90), facing = Vec3.directionFromRotation(0, mc.player.yBodyRot);
        Vec3 at = mc.player.position().add(right.scale(1.3)).add(facing.scale(0.3)).add(0, 0.55, 0);
        Vec3 to = mc.player.position().add(facing.scale(0.2)).add(0, 1.35, 0).subtract(at);
        under.moveTo(at.x, at.y, at.z, (float) Math.toDegrees(Math.atan2(-to.x, to.z)),
                (float) -Math.toDegrees(Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z))));
        under.setOldPosAndRot();
        return under;
    }

    /** What the name tag over the local player would read. */
    private static String nameTag() {
        Minecraft mc = Minecraft.getInstance();
        var event = new net.neoforged.neoforge.client.event.RenderNameTagEvent(mc.player, mc.player.getDisplayName(), null,
                new com.mojang.blaze3d.vertex.PoseStack(), null, 0, 0);
        com.omori.omorimod.client.OmoriNameTags.onNameTag(event);
        return event.getContent().getString();
    }

    /** "Mari?"'s picnic's chunk kept loaded (or not): nobody there, she would be unloaded as soon as she got there. */
    private static void forcePicnicChunk(ServerPlayer player, boolean forced) {
        var forest = player.server.getLevel(com.omori.omorimod.headspace.Headspace.LEVEL);
        if (forest != null) {
            var at = net.minecraft.core.BlockPos.containing(com.omori.omorimod.headspace.MariStory.picnic());
            forest.setChunkForced(at.getX() >> 4, at.getZ() >> 4, forced);
        }
    }

    private static java.util.List<com.omori.omorimod.headspace.MariEntity> maris(net.minecraft.server.level.ServerPlayer player) {
        return new java.util.ArrayList<>(player.serverLevel().getEntities(com.omori.omorimod.hangman.ModEntities.MARI.get(), e -> true));
    }

    /** Every "Mari?"'s picnic in the player's dimension. */
    private static java.util.List<com.omori.omorimod.headspace.PicnicEntity> picnics(net.minecraft.server.level.ServerPlayer player) {
        return new java.util.ArrayList<>(player.serverLevel().getEntities(com.omori.omorimod.hangman.ModEntities.PICNIC.get(), e -> true));
    }

    /** A place to stand 6 to 10 blocks from a picnic, outside it: ground under it, room over it. */
    private static Vec3 outsidePicnic(ServerPlayer player, com.omori.omorimod.headspace.PicnicEntity p) {
        var level = player.serverLevel();
        BlockPos c = p.blockPosition();
        for (int r = 6; r <= 10; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    for (int dy : new int[]{0, 1, -1, 2, -2}) {
                        BlockPos b = c.offset(dx, dy, dz);
                        if (level.getBlockState(b.below()).isFaceSturdy(level, b.below(), Direction.UP) && level.getBlockState(b).isAir()
                                && level.getBlockState(b.above()).isAir() && !p.holds(b)) {
                            return Vec3.atBottomCenterOf(b);
                        }
                    }
                }
            }
        }
        return p.position().add(8, 0, 0);
    }

    /** Vanilla's "Mari joined the game". */
    private static boolean mariJoined(Component message) {
        return message.getContents() instanceof TranslatableContents t && t.getKey().equals("multiplayer.player.joined")
                && t.getArgs().length > 0 && String.valueOf(t.getArgs()[0]).equals("Mari");
    }

    /** A right click on the nearest "Mari?", as the player's mouse does it (through the game's own interaction). */
    private static String clickMari() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.gameMode == null) return "no player";
        var found = mc.level.getEntitiesOfClass(com.omori.omorimod.headspace.MariEntity.class, mc.player.getBoundingBox().inflate(8)).stream().findFirst();
        if (found.isEmpty()) return "no Mari near";
        // (The use key pressed once: the game picks what is under the crosshair.)
        net.minecraft.client.KeyMapping.click(mc.options.keyUse.getKey());
        String what = mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult e ? "entity " + e.getEntity()
                : mc.hitResult == null ? "nothing" : mc.hitResult.getType().toString();
        return "aiming at " + what + ", holding " + mc.player.getMainHandItem() + ", Mari at " + found.get().position();
    }

    /** The player (client side) turned to "Mari?", or away from her. */
    private static void faceMari(boolean toward) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        mc.level.getEntitiesOfClass(com.omori.omorimod.headspace.MariEntity.class, mc.player.getBoundingBox().inflate(48)).stream().findFirst()
                .ifPresent(mari -> {
                    double dx = mari.getX() - mc.player.getX(), dz = mari.getZ() - mc.player.getZ();
                    double dy = mari.getBoundingBox().getCenter().y - mc.player.getEyeY();
                    float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)) + (toward ? 0 : 180);
                    float pitch = toward ? (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))) : 0;
                    mc.player.setYRot(yaw);
                    mc.player.setXRot(pitch);
                    mc.player.yRotO = yaw;
                    mc.player.xRotO = pitch;
                    mc.player.setYHeadRot(yaw);
                });
    }

    /** The player (client side) turned to the nearest LOST SPROUT MOLE of an emotion. */
    private static void faceTutorialMole(com.omori.omorimod.emotion.Emotion emotion) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        mc.level.getEntitiesOfClass(com.omori.omorimod.glitch.GlitchSproutMole.class, mc.player.getBoundingBox().inflate(80),
                        m -> com.omori.omorimod.emotion.EmotionUtil.get(m) == emotion).stream()
                .min(java.util.Comparator.comparingDouble(m -> m.distanceToSqr(mc.player)))
                .ifPresent(mole -> {
                    double dx = mole.getX() - mc.player.getX(), dz = mole.getZ() - mc.player.getZ();
                    double dy = mole.getBoundingBox().getCenter().y - mc.player.getEyeY();
                    float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
                    float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
                    mc.player.setYRot(yaw);
                    mc.player.setXRot(pitch);
                    mc.player.yRotO = yaw;
                    mc.player.xRotO = pitch;
                    mc.player.setYHeadRot(yaw);
                });
    }

    private static WhiteSpaceSceneScreen scene() {
        return Minecraft.getInstance().screen instanceof WhiteSpaceSceneScreen scene ? scene : null;
    }

    /** NEIGHBORHOOD's event on that tile. */
    private static com.omori.omorimod.blackspace.BlackSpaceSequence.Event bs4Event(int x, int y) {
        return com.omori.omorimod.blackspace.BlackSpaceSequence.onMap(505).events().stream()
                .filter(e -> e.x() == x && e.y() == y).findFirst().orElseThrow();
    }

    /** The y a map's tile is walked at (its ground, raised as high as its level). */
    private static int floorY(int map, int tx, int ty) {
        return com.omori.omorimod.headspace.HsWorld.placement(map).y() + 1 + 2 * com.omori.omorimod.headspace.Headspace.map(map).level(tx, ty);
    }

    /**
     * The tiles of a sequence's map walked to from where OMORI comes in, in the world as laid out: onto a tile with room
     * for OMORI over its floor (in one of its four block columns: round a tree's trunk, not through a wall or what
     * stands solid there); across level ground, up and down stairs (a level a row, north and south), up and down a
     * deck's ladder; not across the sides OMORI can't cross, nor off or up a drop.
     */
    private static boolean[] walkable(net.minecraft.server.level.ServerLevel level, com.omori.omorimod.blackspace.BlackSpaceSequence s) {
        var map = com.omori.omorimod.headspace.Headspace.map(s.map());
        var at = com.omori.omorimod.headspace.HsWorld.placement(s.map());
        int w = map.width, h = map.height;
        int[] sides = new int[w * h];
        for (int[] e : map.edges) {
            if (e[0] >= 0 && e[1] >= 0 && e[0] < w && e[1] < h) sides[e[1] * w + e[0]] |= e[2];
        }
        boolean[] blocked = new boolean[w * h];
        for (int ty = 0; ty < h; ty++) {
            for (int tx = 0; tx < w; tx++) {
                int feet = floorY(s.map(), tx, ty);
                boolean room = false;
                for (int dx = 0; dx < 2 && !room; dx++) {
                    for (int dz = 0; dz < 2 && !room; dz++) {
                        room = passable(level, new BlockPos(at.blockX(tx) + dx, feet, at.blockZ(ty) + dz))
                                && passable(level, new BlockPos(at.blockX(tx) + dx, feet + 1, at.blockZ(ty) + dz));
                    }
                }
                blocked[ty * w + tx] = !room || !com.omori.omorimod.headspace.HsWorld.owns(s.map(), tx, ty);
            }
        }
        boolean[] walked = new boolean[w * h];
        java.util.ArrayDeque<Integer> queue = new java.util.ArrayDeque<>();
        walked[s.y() * w + s.x()] = true;
        queue.add(s.y() * w + s.x());
        int[][] moves = {{0, -1, 1, 4}, {1, 0, 2, 8}, {0, 1, 4, 1}, {-1, 0, 8, 2}};
        while (!queue.isEmpty()) {
            int a = queue.poll(), ax = a % w, ay = a / w;
            for (int[] m : moves) {
                int bx = ax + m[0], by = ay + m[1], b = by * w + bx;
                if (bx < 0 || by < 0 || bx >= w || by >= h || walked[b] || blocked[b]) continue;
                if ((sides[a] & m[2]) != 0 || (sides[b] & m[3]) != 0) continue;
                int la = map.level(ax, ay), lb = map.level(bx, by);
                char ka = map.kind(ax, ay), kb = map.kind(bx, by);
                boolean stairs = m[1] != 0 && Math.abs(la - lb) == 1 && (ka == 'r' || kb == 'r' || ka == 't' || kb == 't');
                boolean ladder = m[1] == -1 && map.ladderUp(ax, ay) || m[1] == 1 && map.ladderUp(bx, by);
                if (la != lb && !stairs && !ladder) continue;
                walked[b] = true;
                queue.add(b);
            }
        }
        return walked;
    }

    /** Whether OMORI goes through that block: nothing to bump into (a side's edge and a ladder aside), or a low step. */
    private static boolean passable(net.minecraft.server.level.ServerLevel level, BlockPos pos) {
        var state = level.getBlockState(pos);
        if (state.is(com.omori.omorimod.headspace.HeadspaceBlocks.EDGE.get()) || state.is(com.omori.omorimod.headspace.HeadspaceBlocks.LADDER.get())) {
            return true;
        }
        var shape = state.getCollisionShape(level, pos);
        return shape.isEmpty() || shape.max(net.minecraft.core.Direction.Axis.Y) <= 0.5;
    }

    /** Whether tile (x, y) or one beside it was walked to (what stands there is used from beside it). */
    private static boolean near(com.omori.omorimod.blackspace.BlackSpaceSequence s, boolean[] walked, int x, int y) {
        var map = com.omori.omorimod.headspace.Headspace.map(s.map());
        for (int[] d : new int[][]{{0, 0}, {0, 1}, {0, -1}, {1, 0}, {-1, 0}}) {
            int nx = x + d[0], ny = y + d[1];
            if (nx >= 0 && ny >= 0 && nx < map.width && ny < map.height && walked[ny * map.width + nx]) return true;
        }
        return false;
    }

    /** A scene played as a film: its own camera, nothing over it (no crosshair, no hotbar), nothing of the player's to do. */
    private void filmChecks(String what) {
        Minecraft mc = Minecraft.getInstance();
        check(what + " as a film: its own camera, the player left where he is", com.omori.omorimod.client.BlackSpaceScene.filmed());
        check(what + " ...nothing over it (no HUD, no crosshair)", com.omori.omorimod.client.Cinematic.playing());
        check(what + " ...nothing of the player's to do (" + (mc.screen == null ? "no screen" : mc.screen.getClass().getSimpleName()) + ")",
                mc.screen instanceof com.omori.omorimod.client.CinematicScreen || mc.screen instanceof WhiteSpaceSceneScreen);
    }

    /** Once a film is over: back in OMORI's own eyes, his to move again (not held where it left him). */
    private void freedAfterFilm(String what) {
        Minecraft mc = Minecraft.getInstance();
        double[] from = new double[3];
        step(5, () -> {
            check(what + " over: no film any more", !com.omori.omorimod.client.BlackSpaceScene.cinematic() && !com.omori.omorimod.client.Cinematic.playing());
            check(what + " ...back in OMORI's eyes", mc.getCameraEntity() == mc.player);
            check(what + " ...nothing over the screen (" + (mc.screen == null ? "none" : mc.screen.getClass().getSimpleName()) + ")", mc.screen == null);
            from[0] = mc.player.getX();
            from[1] = mc.player.getY();
            from[2] = mc.player.getZ();
            // (Back the way it came: whatever was ahead of it in the scene, nothing behind.)
            mc.options.keyDown.setDown(true);
        });
        step(20, () -> {
            mc.options.keyDown.setDown(false);
            double moved = Math.sqrt(mc.player.distanceToSqr(from[0], from[1], from[2]));
            check(what + " ...his to move: walked " + String.format(java.util.Locale.ROOT, "%.2f", moved) + " blocks", moved > 1);
        });
        step(20, () -> {
            double back = Math.sqrt(mc.player.distanceToSqr(from[0], from[1], from[2]));
            check(what + " ...and stays where he walked (not pulled back): " + String.format(java.util.Locale.ROOT, "%.2f", back), back > 1);
        });
    }

    /** The camera on what goes along with OMORI in BLACK SPACE (BASIL), at his middle. */
    private static void lookAtFollower(Minecraft mc) {
        Vec3 at = com.omori.omorimod.client.BlackSpaceClient.followerAt();
        if (at == null || mc.player == null) {
            return;
        }
        Vec3 d = at.add(0, 1, 0).subtract(mc.player.getEyePosition());
        mc.player.setYRot((float) (Math.atan2(d.z, d.x) * 180 / Math.PI) - 90);
        mc.player.setXRot((float) -(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * 180 / Math.PI));
    }

    /**
     * The attack key held (or let go) as a player holds it: the game only goes on attacking while the mouse is held by
     * its window, which a test window in the background never is; it is told it is.
     */
    private static void holdAttack(boolean down) {
        Minecraft mc = Minecraft.getInstance();
        try {
            java.lang.reflect.Field grabbed = net.minecraft.client.MouseHandler.class.getDeclaredField("mouseGrabbed");
            grabbed.setAccessible(true);
            grabbed.setBoolean(mc.mouseHandler, down);
        } catch (ReflectiveOperationException e) {
            LOGGER.warn("[OMORITEST] can't hold the mouse", e);
        }
        mc.options.keyAttack.setDown(down);
    }

    /** Whether the client's player knows exactly these HANGMAN KEYS (any order). */
    private static boolean clientKeys(String letters) {
        var player = Minecraft.getInstance().player;
        if (player == null) return false;
        var known = new java.util.TreeSet<>(com.omori.omorimod.hangman.Hangman.get(player).letters());
        var wanted = new java.util.TreeSet<String>();
        for (char c : letters.toCharArray()) wanted.add(String.valueOf(c));
        LOGGER.info("[OMORITEST] client KEYS {} (wanted {})", known, wanted);
        return known.equals(wanted);
    }

    /** The client's player's CLAMS, as it knows them. */
    private static int clientClams() {
        var player = Minecraft.getInstance().player;
        return player == null ? -1 : player.getData(com.omori.omorimod.ModAttachments.CLAMS);
    }

    /** Whether the scene's message box shows this line (by its lang key). */
    private static boolean sceneLineIs(String key) {
        Component text = scene() == null ? null : scene().line();
        return text != null && text.getContents() instanceof TranslatableContents translatable && translatable.getKey().equals(key);
    }

    /** Where the fallen knife is in WHITE SPACE, or null. */
    @Nullable
    private static BlockPos findKnife(Player player) {
        return BlockPos.betweenClosedStream(-60, 1, -60, 60, 1, 60)
                .filter(pos -> player.level().getBlockState(pos).is(WhiteSpaceBlocks.object(WhiteSpaceObject.KNIFE)))
                .findFirst().map(BlockPos::immutable).orElse(null);
    }

    /** Uses a block as the player would (server side). */
    private static void useAt(ServerPlayer player, BlockPos pos) {
        player.level().getBlockState(pos).useWithoutItem(player.level(), player,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    /** /tp a few blocks south of the first thing of that style found on the maps given (looking at it), or nowhere. */
    /** The pinwheel (85 px wide) whose foot is nearest a map's tile (its first thing if it has none: never fails). */
    private static com.omori.omorimod.headspace.HsMap.Thing pinwheelNear(com.omori.omorimod.headspace.HsMap map, int tx, int ty) {
        return map.things.stream().filter(t -> t.w() == 85).min(java.util.Comparator.comparingDouble(t ->
                Math.hypot((t.left() + 42) / 32.0 - tx - 0.5, (t.top() + t.h() - 1) / 32.0 - ty - 0.5))).orElse(map.things.get(0));
    }

    private static String forestTpThing(int style, float back, float up, int... maps) {
        for (int map : maps) {
            com.omori.omorimod.headspace.HsMap m = Headspace.map(map);
            for (com.omori.omorimod.headspace.HsMap.Thing t : m.things) {
                if (t.style() != style) continue;
                HsWorld.Placement at = HsWorld.placement(map);
                double x = at.blockX(0) + (t.left() + t.w() / 2.0) / 16, z = at.blockZ(0) + t.planeZ() / 16.0 + back;
                return String.format(java.util.Locale.ROOT, "execute in omori:vast_forest run tp @s %.2f %.2f %.2f 180 25", x, at.y() + 1 + up, z);
            }
        }
        return "say no thing of style " + style;
    }

    /** /tp onto the walkable tile nearest a map's middle, looking north a little down. */
    private static String forestTpWalkable(int map) {
        com.omori.omorimod.headspace.HsMap m = Headspace.map(map);
        int bx = m.width / 2, by = m.height / 2, best = Integer.MAX_VALUE;
        for (int y = 0; y < m.height; y++) {
            for (int x = 0; x < m.width; x++) {
                char c = m.cell(x, y);
                int d = (x - m.width / 2) * (x - m.width / 2) + (y - m.height / 2) * (y - m.height / 2);
                if ((c == '.' || c == ',') && m.cell(x, y + 1) == '.' && d < best && HsWorld.owns(map, x, y)) {
                    best = d;
                    bx = x;
                    by = y;
                }
            }
        }
        return forestTp(map, bx + 0.5F, by + 1.5F, 3 + 2 * m.level(bx, by), 180, 25);
    }

    /** /tp into the Vast Forest at map tile (tx, ty) (fractional), y blocks up. */
    private static String forestTp(int map, float tx, float ty, float y, float yaw, float pitch) {
        HsWorld.Placement at = HsWorld.placement(map);
        return String.format(java.util.Locale.ROOT, "execute in omori:vast_forest run tp @s %.2f %.2f %.2f %.1f %.1f",
                at.blockX(0) + 2 * tx, y, at.blockZ(0) + 2 * ty, yaw, pitch);
    }

    /** The LEVEL WAND's edits' file emptied from outside the game (as tools/headspace/BakeLevels does). */
    private static void emptyLevelEdits() {
        try {
            java.nio.file.Path file = com.omori.omorimod.headspace.LevelEdits.file();
            java.nio.file.Files.writeString(file, "{\"maps\": {}}");
            // (Its time surely another than the game's own last write.)
            java.nio.file.Files.setLastModifiedTime(file, java.nio.file.attribute.FileTime.fromMillis(System.currentTimeMillis() + 5000));
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    /** Uses one of NEIGHBOR'S ROOM's things. */
    private void useNeighbors(WhiteSpaceObject object) {
        serverCheck(2, "use " + object.id(), player -> {
            NeighborsRoom.THINGS.stream().filter(thing -> thing.object() == object).findFirst()
                    .ifPresent(thing -> useAt(player, thing.pos()));
            return true;
        });
    }

    private void useInWhiteSpace(WhiteSpaceObject object) {
        serverCheck(2, "use " + object.id(), player -> {
            BlockPos pos = WhiteSpace.ROOM.get(object).pos();
            player.level().getBlockState(pos).useWithoutItem(player.level(), player,
                    new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return true;
        });
    }

    /** Whether OMORI's message box shows this line (by its lang key). */
    private static boolean lineIs(String key) {
        Component text = OmoriMessageBox.currentText();
        return text != null && text.getContents() instanceof TranslatableContents translatable && translatable.getKey().equals(key);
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
            if (again) {
                // (A check still waiting: again next tick.)
                again = false;
                stepIndex--;
                countdown = 1;
                return;
            }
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

    private static void logDeath(String when) {
        Minecraft mc = Minecraft.getInstance();
        LOGGER.info("[OMORITEST] death {}: client health={} dead={} screen={}", when, mc.player.getHealth(),
                mc.player.isDeadOrDying(), mc.screen == null ? "none" : mc.screen.getClass().getSimpleName());
        withServerPlayer(player -> LOGGER.info("[OMORITEST] death {}: server health={} dead={} removed={}", when,
                player.getHealth(), player.isDeadOrDying(), player.isRemoved()));
    }

    /** What the first person hand renderer actually holds, to debug the hand display. */
    private static void logHands() {
        Minecraft mc = Minecraft.getInstance();
        try {
            var renderer = mc.gameRenderer.itemInHandRenderer;
            StringBuilder fields = new StringBuilder();
            for (String name : new String[]{"mainHandItem", "offHandItem", "mainHandHeight", "offHandHeight"}) {
                var field = renderer.getClass().getDeclaredField(name);
                field.setAccessible(true);
                fields.append(name).append('=').append(field.get(renderer)).append(' ');
            }
            LOGGER.info("[OMORITEST] hands: real main={} off={} | renderer {}", mc.player.getMainHandItem(),
                    mc.player.getOffhandItem(), fields);
        } catch (ReflectiveOperationException e) {
            LOGGER.info("[OMORITEST] hands: {}", e.toString());
        }
    }

    /** The player inventory menu's index for hotbar slot 1. */
    private static final int HOTBAR_1_MENU_SLOT = 36;

    private static boolean knifeOk(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        int knives = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (KnifeRules.isKnife(inventory.getItem(i))) {
                knives++;
            }
        }
        return KnifeRules.isKnife(inventory.getItem(0)) && knives == 1;
    }

    /** Like scrolling to a hotbar slot (the server is told too). */
    private static boolean selectSlot(int slot) {
        Minecraft mc = Minecraft.getInstance();
        mc.player.getInventory().selected = slot;
        mc.getConnection().send(new ServerboundSetCarriedItemPacket(slot));
        return true;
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

    /** Health of the husk with this tag (-1 if there is none). */
    private static List<Husk> routeHusks(ServerPlayer player) {
        return player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(10),
                husk -> husk.getTags().contains("route"));
    }

    private static float huskHealth(ServerPlayer player, String tag) {
        List<Husk> husks = player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(10),
                husk -> husk.getTags().contains(tag));
        return husks.isEmpty() ? -1 : husks.get(0).getHealth();
    }

    /** A key press in the open screen, like the keyboard would send it. */
    private static void press(int key) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null) {
            mc.screen.keyPressed(key, 0, 0);
        }
    }

    /**
     * Asks that sound's channel whether it is playing (not paused, not over): the answer in {@code heard} a moment later
     * (from the sound engine's own thread; false: no channel for it).
     */
    private static void playing(net.minecraft.client.resources.sounds.SoundInstance sound, java.util.concurrent.atomic.AtomicReference<Boolean> heard) {
        heard.set(null);
        try {
            var engine = net.minecraft.client.sounds.SoundManager.class.getDeclaredField("soundEngine");
            engine.setAccessible(true);
            var channels = net.minecraft.client.sounds.SoundEngine.class.getDeclaredField("instanceToChannel");
            channels.setAccessible(true);
            Object handle = ((java.util.Map<?, ?>) channels.get(engine.get(Minecraft.getInstance().getSoundManager()))).get(sound);
            if (handle instanceof net.minecraft.client.sounds.ChannelAccess.ChannelHandle channel) {
                channel.execute(c -> heard.set(c.playing()));
            } else {
                heard.set(false);
            }
        } catch (ReflectiveOperationException e) {
            LOGGER.warn("[OMORITEST] the sound engine's channels", e);
            heard.set(false);
        }
    }

    /** The player an EXP orb flies to (its private followingPlayer), or null. */
    private static Player orbFollows(net.minecraft.world.entity.ExperienceOrb orb) {
        try {
            var field = net.minecraft.world.entity.ExperienceOrb.class.getDeclaredField("followingPlayer");
            field.setAccessible(true);
            return (Player) field.get(orb);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The mouse at a point of the screen (in its GUI's pixels), as if moved there. */
    private static void mouseAt(double x, double y) {
        Minecraft mc = Minecraft.getInstance();
        double guiScale = mc.getWindow().getGuiScale();
        GLFW.glfwSetCursorPos(mc.getWindow().getWindow(), x * guiScale, y * guiScale);
        try {
            for (String name : new String[]{"xpos", "ypos"}) {
                var field = net.minecraft.client.MouseHandler.class.getDeclaredField(name);
                field.setAccessible(true);
                field.setDouble(mc.mouseHandler, (name.equals("xpos") ? x : y) * guiScale);
            }
        } catch (ReflectiveOperationException e) {
            LOGGER.warn("[OMORITEST] no mouse to move", e);
        }
    }

    private static void screenshot(String name) {
        Minecraft mc = Minecraft.getInstance();
        LOGGER.info("[OMORITEST] screenshot {} (camera {}, at {})", name, mc.options.getCameraType(), mc.player.blockPosition());
        Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), message -> {
        });
    }
}
