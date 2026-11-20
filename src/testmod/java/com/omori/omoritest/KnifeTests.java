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

import static com.omori.omoritest.OmoriTestMod.*;
import static com.omori.omoritest.ForestMariDefeatTests.*;
import static com.omori.omoritest.BlackSpaceFoesTests.*;
import static com.omori.omoritest.CoastPyreflyChaseTests.*;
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
import static com.omori.omoritest.CoreTests.*;

/**
 * The test mod's sections (OmoriTestMod: its steps and its checks are there, and what its sections share): OMORI's
 * knives: how they wear, ABBI's RED KNIFE, /omoriknife.
 */
final class KnifeTests {

    private KnifeTests() {
    }

    /** Whether an OMORI's knife is that one: the one kept with it, and the item in its knife's slot. */
    static boolean knifeIs(ServerPlayer player, com.omori.omorimod.item.KnifeKind kind) {
        return KnifeRules.kind(player) == kind && com.omori.omorimod.item.KnifeKind.of(player.getInventory().getItem(KnifeRules.KNIFE_SLOT)) == kind;
    }

    /** The nearest of the test's iron golems hit by the player, as its own melee hit (its attack ready). */
    static void knifeHit(ServerPlayer player) {
        player.level().getEntitiesOfClass(net.minecraft.world.entity.animal.IronGolem.class, player.getBoundingBox().inflate(8)).stream().findFirst()
                .ifPresent(golem -> {
                    golem.invulnerableTime = 0;
                    golem.setHealth(golem.getMaxHealth());
                    fullSwing(player);
                    player.attack(golem);
                });
    }

    /** The player's attack ready, as after waiting out its swing (the tests hit one after another). */
    static void fullSwing(ServerPlayer player) {
        try {
            var ticker = net.minecraft.world.entity.LivingEntity.class.getDeclaredField("attackStrengthTicker");
            ticker.setAccessible(true);
            ticker.setInt(player, 100);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** What a command gives back, run as the player with that permission level; Integer.MIN_VALUE: it could not be run. */
    static int runAs(ServerPlayer player, int permission, String command) {
        try {
            return player.server.getCommands().getDispatcher().execute(command, player.createCommandSourceStack().withPermission(permission));
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            return Integer.MIN_VALUE;
        }
    }

    /** One of /omoriknife info's lines' key (the last word of it), or the line itself. */
    static List<String> knifeInfo(ServerPlayer player) {
        return com.omori.omorimod.commands.OmoriKnifeCommand.lines(player).stream()
                .map(c -> c.getContents() instanceof TranslatableContents t ? t.getKey().substring(t.getKey().lastIndexOf('.') + 1) : c.getString()).toList();
    }

    /** Whether that line (of a knife's item, of /omoriknife info) tells what a knife digs as (there is none such any more). */
    static boolean ofDigging(String line) {
        String lower = line.toLowerCase(java.util.Locale.ROOT);
        return lower.contains("dig") || lower.contains("tools") || lower.contains("efficiency") || lower.contains("pica ") || lower.contains("herramienta");
    }

    /**
     * OMORI's knives (the user's): the knife wears into the next after so much HEART taken with it in melee (SHINY KNIFE,
     * KNIFE, DULL KNIFE, RUSTY KNIFE), each with OMORI's own stats; the creative tab's knives change it (held in the main
     * hand, used sneaking); /omoriknife tells of it.
     */
    static void sectionsKnives(Minecraft mc) {
        var shiny = com.omori.omorimod.item.KnifeKind.SHINY;
        var knife = com.omori.omorimod.item.KnifeKind.KNIFE;
        var dull = com.omori.omorimod.item.KnifeKind.DULL;
        var rusty = com.omori.omorimod.item.KnifeKind.RUSTY;
        var red = com.omori.omorimod.item.KnifeKind.RED;

        section("knives.wear");
        commands(1, "class @s omori", "gamemode creative", "difficulty peaceful", "effect clear @s", "emotion @s neutral", "charm @s equip none",
                "omoriexp @s level 20", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0", "kill @e[type=iron_golem,distance=..30]",
                "kill @e[type=silverfish,distance=..30]", "abyss tentacles reset", "omoriknife set shiny_knife",
                "summon minecraft:iron_golem 1000.5 -60 1003.5 {NoAI:1b,PersistenceRequired:1b}");
        serverCheck(10, "a new SHINY KNIFE in its slot, nothing dealt with it; it hits for its 5 and ATK 35 / 10", player ->
                knifeIs(player, shiny) && KnifeRules.data(player).dealt() == 0 && near(player.getAttributeValue(Attributes.ATTACK_DAMAGE), 8.5)
                        && near(OmoriStats.current(player).speed(), OmoriStats.forLevel(20).speed()));
        float[] before = {0};
        serverCheck(1, "a melee hit of its own: the HEART it took counted for its knife (between the least and a critical one's)", player -> {
            double totalBefore = KnifeRules.data(player).total();
            knifeHit(player);
            before[0] = KnifeRules.data(player).dealt();
            LOGGER.info("[OMORITEST] ...one hit: {} dealt", before[0]);
            return before[0] >= 8.5 * 0.8 - 0.01 && before[0] <= 8.5 * 1.2 * 1.5 + 2.01
                    && Math.abs(KnifeRules.data(player).total() - totalBefore - before[0]) < 0.01;
        });
        serverCheck(1, "...with another thing selected too (OMORI hits with its knife whatever it holds)", player -> {
            player.getInventory().selected = 4;
            knifeHit(player);
            float now = KnifeRules.data(player).dealt();
            player.getInventory().selected = 0;
            return now > before[0] + 6;
        });
        serverCheck(1, "what is not its knife's hit is not counted (something else of its hurting it)", player -> {
            float was = KnifeRules.data(player).dealt();
            var golem = player.level().getEntitiesOfClass(net.minecraft.world.entity.animal.IronGolem.class, player.getBoundingBox().inflate(8))
                    .stream().findFirst().orElse(null);
            if (golem == null) {
                return false;
            }
            float heartBefore = golem.getHealth();
            golem.invulnerableTime = 0;
            golem.hurt(player.damageSources().indirectMagic(golem, player), 6);
            return golem.getHealth() < heartBefore && KnifeRules.data(player).dealt() == was;
        });
        commands(1, "kill @e[type=chicken,distance=..30]", "summon minecraft:chicken 1002.5 -60 1002.5 {NoAI:1b,Health:2f}");
        serverCheck(5, "no more counted than the HEART its target had (a chicken with 2 left)", player -> {
            float was = KnifeRules.data(player).dealt();
            var chicken = player.level().getEntitiesOfClass(net.minecraft.world.entity.animal.Chicken.class, player.getBoundingBox().inflate(8))
                    .stream().findFirst().orElse(null);
            if (chicken == null) {
                return false;
            }
            fullSwing(player);
            player.attack(chicken);
            float got = KnifeRules.data(player).dealt() - was;
            LOGGER.info("[OMORITEST] ...the chicken: {} counted", got);
            return got > 0 && got <= 2.001;
        });
        // The SHINY KNIFE wears into the KNIFE after 7 000.
        commands(1, "omoriknife damage set 6999");
        serverCheck(2, "6 999 dealt: still the SHINY KNIFE", player -> knifeIs(player, shiny) && near(KnifeRules.data(player).dealt(), 6999)
                && knifeInfo(player).equals(List.of("knife", "description", "wear", "total")));
        step(1, () -> withServerPlayer(KnifeTests::knifeHit));
        serverCheck(2, "one more hit, 7 000 passed: its knife is the KNIFE, new (nothing dealt with it), its OMORI told", player ->
                knifeIs(player, knife) && KnifeRules.data(player).dealt() == 0 && KnifeRules.data(player).total() > 7000);
        step(4, () -> check("\"Your SHINY KNIFE is now a KNIFE.\"", lineIs("knife.omori.worn")));
        step(1, () -> check("its client sees the KNIFE in its slot", com.omori.omorimod.item.KnifeKind.of(mc.player.getInventory().getItem(0)) == knife));
        serverCheck(1, "the KNIFE: ATK +7, SPD +2 (it hits for 7 and ATK 35 / 10; SPEED 2 more)", player ->
                near(player.getAttributeValue(Attributes.ATTACK_DAMAGE), 10.5)
                        && near(OmoriStats.current(player).speed(), OmoriStats.forLevel(20).speed() + 2)
                        && near(OmoriStats.current(player).luck(), OmoriStats.forLevel(20).luck())
                        && near(OmoriStats.current(player).defense(), OmoriStats.forLevel(20).defense()));
        step(1, () -> mc.options.hideGui = false);
        step(30, () -> screenshot("omoritest_knife_worn.png"));
        // The KNIFE into the DULL KNIFE after 12 000 more.
        commands(1, "omoriknife damage set 11999");
        step(2, () -> withServerPlayer(KnifeTests::knifeHit));
        serverCheck(2, "12 000 with the KNIFE: the DULL KNIFE (ATK +9, SPD +4, LUCK +2)", player -> knifeIs(player, dull)
                && near(player.getAttributeValue(Attributes.ATTACK_DAMAGE), 12.5)
                && near(OmoriStats.current(player).speed(), OmoriStats.forLevel(20).speed() + 4)
                && near(OmoriStats.current(player).luck(), OmoriStats.forLevel(20).luck() + 2));
        // The DULL KNIFE into the RUSTY KNIFE after 8 000 more; that one stays.
        commands(1, "omoriknife damage set 7999");
        step(2, () -> withServerPlayer(KnifeTests::knifeHit));
        serverCheck(2, "8 000 with the DULL KNIFE: the RUSTY KNIFE (ATK +11, DEF +2, SPD +6, LUCK +4)", player -> knifeIs(player, rusty)
                && near(player.getAttributeValue(Attributes.ATTACK_DAMAGE), 14.5)
                && near(OmoriStats.current(player).defense(), OmoriStats.forLevel(20).defense() + 2)
                && near(OmoriStats.current(player).speed(), OmoriStats.forLevel(20).speed() + 6)
                && near(OmoriStats.current(player).luck(), OmoriStats.forLevel(20).luck() + 4));
        commands(1, "omoriknife damage add 500000");
        step(2, () -> withServerPlayer(KnifeTests::knifeHit));
        serverCheck(2, "the RUSTY KNIFE wears no further, whatever is dealt with it", player -> knifeIs(player, rusty)
                && KnifeRules.data(player).dealt() > 500000 && knifeInfo(player).equals(List.of("knife", "description", "last", "total")));
        serverCheck(1, "the knife's slot is still locked (nothing takes it out)", player -> {
            player.inventoryMenu.clicked(HOTBAR_1_MENU_SLOT, 0, ClickType.PICKUP, player);
            return player.inventoryMenu.getCarried().isEmpty() && knifeIs(player, rusty);
        });

        section("knives.swap");
        // ("Mari?" not following it: a played world has her, and whoever stands before it is talked to by the use key.)
        commands(1, "mari reset", "class @s omori", "gamemode creative", "difficulty peaceful", "emotion @s neutral", "charm @s equip none", "omoriexp @s level 20",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0", "abyss tentacles reset", "omoriknife set shiny_knife", "clear @s");
        step(5, () -> {
            var tab = ModItems.TAB.get();
            tab.buildContents(new net.minecraft.world.item.CreativeModeTab.ItemDisplayParameters(mc.level.enabledFeatures(), true, mc.level.registryAccess()));
            var shown = tab.getDisplayItems().stream().map(ItemStack::getItem).collect(java.util.stream.Collectors.toSet());
            check("OMORI's five knives are in its creative tab", java.util.Arrays.stream(com.omori.omorimod.item.KnifeKind.values())
                    .allMatch(kind -> shown.contains(kind.item())));
        });
        commands(1, "item replace entity @s hotbar.3 with omori:rusty_knife", "item replace entity @s hotbar.5 with omori:dull_knife");
        serverCheck(10, "other knives than its own stay where they are put (its own still the SHINY KNIFE, in its slot)", player ->
                knifeIs(player, shiny) && player.getInventory().getItem(3).is(ModItems.RUSTY_KNIFE.get()) && player.getInventory().getItem(5).is(ModItems.DULL_KNIFE.get()));
        serverCheck(1, "one of them is moved about its inventory as anything (not into its knife's slot)", player -> {
            player.inventoryMenu.clicked(HOTBAR_1_MENU_SLOT + 5, 0, ClickType.PICKUP, player);
            boolean carried = player.inventoryMenu.getCarried().is(ModItems.DULL_KNIFE.get());
            player.inventoryMenu.clicked(HOTBAR_1_MENU_SLOT, 0, ClickType.PICKUP, player);
            boolean notInto = player.inventoryMenu.getCarried().is(ModItems.DULL_KNIFE.get()) && knifeIs(player, shiny);
            player.inventoryMenu.clicked(HOTBAR_1_MENU_SLOT + 6, 0, ClickType.PICKUP, player);
            return carried && notInto && player.inventoryMenu.getCarried().isEmpty() && player.getInventory().getItem(6).is(ModItems.DULL_KNIFE.get());
        });
        serverCheck(1, "nor thrown away (Q)", player -> {
            player.getInventory().selected = 3;
            boolean dropped = player.drop(false);
            return !dropped && player.getInventory().getItem(3).is(ModItems.RUSTY_KNIFE.get());
        });
        serverCheck(1, "held in its main hand and used without sneaking: nothing changes", player -> {
            player.getInventory().selected = 3;
            player.setShiftKeyDown(false);
            player.gameMode.useItem(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
            return knifeIs(player, shiny) && player.getInventory().getItem(3).is(ModItems.RUSTY_KNIFE.get());
        });
        serverCheck(1, "used sneaking: its knife is the RUSTY KNIFE, new; the SHINY KNIFE it had in its hand instead", player -> {
            player.setShiftKeyDown(true);
            player.gameMode.useItem(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
            player.setShiftKeyDown(false);
            return knifeIs(player, rusty) && player.getInventory().getItem(3).is(ModItems.SHINY_KNIFE.get()) && KnifeRules.data(player).dealt() == 0;
        });
        step(4, () -> check("\"Your knife is now the RUSTY KNIFE.\"", lineIs("knife.omori.swapped")));
        serverCheck(1, "it hits as the RUSTY KNIFE at once, with the other knife in its hand (11 and ATK 35 / 10)", player ->
                near(player.getAttributeValue(Attributes.ATTACK_DAMAGE), 14.5) && KnifeRules.isKnife(player.getWeaponItem())
                        && com.omori.omorimod.item.KnifeKind.of(player.getWeaponItem()) == rusty);
        // The same as a player does it: the other knife selected, sneaking, the use key (looking at the sky: at nothing
        // that would be used instead).
        commands(1, "tp @s 1000.5 -60 1000.5 0 -80");
        step(5, () -> {
            if (mc.screen != null) {
                mc.setScreen(null);
            }
            selectSlot(6);
        });
        step(3, () -> mc.options.keyShift.setDown(true));
        step(6, () -> mc.options.keyUse.setDown(true));
        step(3, () -> mc.options.keyUse.setDown(false));
        step(1, () -> mc.options.keyShift.setDown(false));
        serverCheck(6, "sneaking and the use key, the DULL KNIFE selected: its knife is the DULL KNIFE, the RUSTY KNIFE in its hand", player ->
                knifeIs(player, dull) && player.getInventory().getItem(6).is(ModItems.RUSTY_KNIFE.get()));
        step(1, () -> check("...its client sees both", com.omori.omorimod.item.KnifeKind.of(mc.player.getInventory().getItem(0)) == dull
                && mc.player.getInventory().getItem(6).is(ModItems.RUSTY_KNIFE.get())));
        commands(1, "tp @s 1000.5 -60 1000.5 0 0");
        step(1, () -> mc.options.hideGui = false);
        step(20, () -> screenshot("omoritest_knife_swapped.png"));
        // Seen from outside: its knife (OMORI's own drawing of the DULL KNIFE) in its hand as the SHINY KNIFE is, and the
        // knife it has selected (the RUSTY KNIFE it had) in the other. Then each of the five in its hotbar.
        step(1, () -> {
            mc.options.hideGui = true;
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        });
        step(12, () -> screenshot("omoritest_knife_held.png"));
        step(1, () -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
        });
        commands(1, "item replace entity @s hotbar.1 with omori:shiny_knife", "item replace entity @s hotbar.2 with omori:knife",
                "item replace entity @s hotbar.3 with omori:dull_knife", "item replace entity @s hotbar.4 with omori:rusty_knife",
                "item replace entity @s hotbar.5 with omori:red_knife");
        step(1, () -> mc.gui.getChat().clearMessages(false));
        step(60, () -> screenshot("omoritest_knives_hotbar.png"));
        commands(1, "item replace entity @s hotbar.1 with minecraft:air", "item replace entity @s hotbar.2 with minecraft:air",
                "item replace entity @s hotbar.3 with minecraft:air", "item replace entity @s hotbar.4 with minecraft:air",
                "item replace entity @s hotbar.5 with minecraft:air");
        commands(1, "item replace entity @s hotbar.7 with omori:dull_knife");
        step(1, () -> selectSlot(7));
        serverCheck(5, "the same knife as it has: nothing changes (\"Your knife is a DULL KNIFE already.\")", player -> {
            float dealtBefore = KnifeRules.data(player).dealt();
            player.setShiftKeyDown(true);
            player.gameMode.useItem(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
            player.setShiftKeyDown(false);
            return knifeIs(player, dull) && player.getInventory().getItem(7).is(ModItems.DULL_KNIFE.get()) && KnifeRules.data(player).dealt() == dealtBefore;
        });
        step(4, () -> check("...told so", lineIs("knife.omori.same")));
        // The RED KNIFE out of the creative tab: over the one it had.
        commands(1, "item replace entity @s hotbar.8 with omori:red_knife");
        step(1, () -> selectSlot(8));
        serverCheck(5, "the creative tab's RED KNIFE used sneaking: its knife is the RED KNIFE (ATK +13, DEF +6, SPD +6, LUCK +6)", player -> {
            player.setShiftKeyDown(true);
            player.gameMode.useItem(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
            player.setShiftKeyDown(false);
            return knifeIs(player, red) && KnifeRules.data(player).kind() == dull && near(player.getAttributeValue(Attributes.ATTACK_DAMAGE), 16.5)
                    && near(OmoriStats.current(player).defense(), OmoriStats.forLevel(20).defense() + 6)
                    && near(OmoriStats.current(player).speed(), OmoriStats.forLevel(20).speed() + 6)
                    && near(OmoriStats.current(player).luck(), OmoriStats.forLevel(20).luck() + 6);
        });
        commands(1, "class @s none");
        serverCheck(5, "no OMORI any more: no knife of OMORI's left on it", player -> player.getInventory().items.stream().noneMatch(KnifeRules::isKnife));
        commands(1, "class @s omori");
        serverCheck(5, "an OMORI again: the knife it had (the RED KNIFE) in its slot", player -> knifeIs(player, red));
        step(1, () -> selectSlot(0));

        section("knives.command");
        commands(1, "class @s omori", "gamemode creative", "omoriexp @s level 20", "abyss tentacles reset", "omoriknife set knife", "omoriknife damage set 3000");
        serverCheck(5, "/omoriknife info: its knife, what is said of it, what it has dealt with it out of what wears it, with all its knives", player -> {
            List<Component> lines = com.omori.omorimod.commands.OmoriKnifeCommand.lines(player);
            lines.forEach(line -> LOGGER.info("[OMORITEST] ...{}", line.getString()));
            Object[] wear = lines.get(2).getContents() instanceof TranslatableContents t ? t.getArgs() : new Object[0];
            return knifeInfo(player).equals(List.of("knife", "description", "wear", "total")) && wear.length == 6 && wear[0].equals("3,000") && wear[1].equals("12,000")
                    && wear[2].equals(25) && wear[3].equals("9,000") && wear[4].equals("DULL KNIFE") && wear[5].equals("ATK +9, SPD +4, LUCK +2")
                    && lines.get(0).getString().contains("KNIFE") && lines.get(0).getString().contains("ATK +7, SPD +2");
        });
        serverCheck(1, "anyone may ask for its own (it gives back what was dealt); only whoever runs the world sets it or asks for another's", player ->
                runAs(player, 0, "omoriknife info") == 3000 && runAs(player, 0, "omoriknife set rusty_knife") == Integer.MIN_VALUE
                        && runAs(player, 0, "omoriknife damage add 5") == Integer.MIN_VALUE && runAs(player, 0, "omoriknife info @s") == Integer.MIN_VALUE
                        && runAs(player, 2, "omoriknife info @s") == 3000 && knifeIs(player, knife));
        serverCheck(1, "/omoriknife damage add: counted as dealt (and it wears by it); set: just that much", player ->
                runAs(player, 2, "omoriknife damage add 500") == 1 && near(KnifeRules.data(player).dealt(), 3500)
                        && runAs(player, 2, "omoriknife damage add 9000") == 1 && knifeIs(player, dull) && KnifeRules.data(player).dealt() == 0
                        && runAs(player, 2, "omoriknife damage set 10") == 1 && near(KnifeRules.data(player).dealt(), 10));
        serverCheck(1, "/omoriknife set: each of the five; no such knife: an error", player -> {
            boolean all = true;
            for (var kind : com.omori.omorimod.item.KnifeKind.values()) {
                all &= runAs(player, 2, "omoriknife set " + kind.id()) == 1 && knifeIs(player, kind);
            }
            return all && runAs(player, 2, "omoriknife set spoon") == Integer.MIN_VALUE;
        });
        serverCheck(1, "the RED KNIFE: told as ABBI's gift, over the knife it had", player ->
                runAs(player, 2, "omoriknife set dull_knife") == 1 && runAs(player, 2, "omoriknife set red_knife") == 1
                        && knifeInfo(player).equals(List.of("knife", "description", "red", "total")) && KnifeRules.data(player).kind() == dull);
        commands(1, "class @s none");
        serverCheck(5, "of whoever is no OMORI: an error", player -> runAs(player, 2, "omoriknife info") == Integer.MIN_VALUE);
        commands(1, "class @s omori", "omoriknife set shiny_knife");

        section("knives.held");
        // Each of OMORI's five knives in its hand: its picture held is its picture for menus (the user's own drawing of
        // it) turned half round, without its sparkle (tools/KnifeArt). As it sees it, and from outside, near its hand.
        commands(1, "mari reset", "class @s omori", "gamemode creative", "difficulty peaceful", "emotion @s neutral", "abyss tentacles reset", "clear @s",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        for (var kind : com.omori.omorimod.item.KnifeKind.values()) {
            commands(1, "omoriknife set " + kind.id());
            step(2, () -> {
                if (mc.screen != null) {
                    mc.setScreen(null);
                }
                selectSlot(KnifeRules.KNIFE_SLOT);
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.hideGui = false;
            });
            serverCheck(6, "the " + kind.caps() + " in its hand", player ->
                    knifeIs(player, kind) && com.omori.omorimod.item.KnifeKind.of(player.getMainHandItem()) == kind);
            step(1, () -> {
                check("...its client holds it too", com.omori.omorimod.item.KnifeKind.of(mc.player.getMainHandItem()) == kind);
                mc.gui.getChat().clearMessages(false);
            });
            step(14, () -> screenshot("omoritest_held_" + kind.id() + ".png"));
            step(1, () -> {
                mc.options.hideGui = true;
                cameraAt(sideOf(mc.player, 0.95, 1.05, 1.15), sideOf(mc.player, 0.38, 0.72, 0.25));
            });
            step(10, () -> screenshot("omoritest_held_" + kind.id() + "_outside.png"));
            step(1, () -> {
                cameraAt(null, null);
                mc.options.hideGui = false;
            });
        }
        commands(1, "omoriknife set shiny_knife");

        section("knives.icons");
        // The knives' pictures in menus as bright as they are drawn (the user's: "me parece que estan como oscurecidos"):
        // their models were lit as blocks are there, half as bright; now from the front, as any flat item's.
        commands(1, "mari reset", "class @s omori", "gamemode survival", "difficulty peaceful", "effect clear @s", "abyss tentacles reset", "omoriknife set shiny_knife",
                "clear @s", "time set noon", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(1, "item replace entity @s hotbar.1 with omori:shiny_knife", "item replace entity @s hotbar.2 with omori:knife",
                "item replace entity @s hotbar.3 with omori:dull_knife", "item replace entity @s hotbar.4 with omori:rusty_knife",
                "item replace entity @s hotbar.5 with omori:red_knife");
        step(5, () -> {
            for (var kind : com.omori.omorimod.item.KnifeKind.values()) {
                check("the " + kind.caps() + "'s picture is lit from the front in menus (not as a block's sides)",
                        !mc.getItemRenderer().getModel(new ItemStack(kind.item()), mc.level, mc.player, 0).usesBlockLight());
            }
            if (mc.screen != null) {
                mc.setScreen(null);
            }
            selectSlot(8);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
            mc.gui.getChat().clearMessages(false);
        });
        step(50, () -> screenshot("omoritest_knife_icons_hotbar.png"));
        step(1, () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        step(6, () -> screenshot("omoritest_knife_icons_inventory.png"));
        step(1, () -> {
            mc.setScreen(null);
            selectSlot(KnifeRules.KNIFE_SLOT);
        });
        commands(1, "clear @s");

        section("knives.dig");
        // What each knife digs as (the user's: its efficiency goes up with the knife its OMORI has, up to the RED KNIFE as
        // netherite tools with the best enchantments): how fast (stone, a log, dirt: a pickaxe's, an axe's, a shovel's), and
        // whether what needs a diamond pickaxe drops; with nothing in its hand and with the knife itself in it.
        commands(1, "mari reset", "class @s omori", "gamemode survival", "difficulty peaceful", "effect clear @s", "clear @s", "abyss tentacles reset",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        float[] digSpeeds = {6, 11, 18, 25, 35};
        String[] digsAs = {"iron tools", "iron tools with Efficiency II", "diamond tools with Efficiency III", "diamond tools with Efficiency IV",
                "netherite tools with Efficiency V"};
        for (var kind : com.omori.omorimod.item.KnifeKind.values()) {
            float speed = digSpeeds[kind.ordinal()];
            boolean diamondTier = kind.ordinal() >= 2;
            commands(1, "omoriknife set " + kind.id());
            for (int slot : new int[] {1, KnifeRules.KNIFE_SLOT}) {
                step(2, () -> selectSlot(slot));
                serverCheck(20, "the " + kind.caps() + (slot == 1 ? " digs as " + digsAs[kind.ordinal()] + ", nothing in its hand: " + (int) speed
                        : "...the same with it in its hand"), player -> {
                    BlockPos at = new BlockPos(1000, -59, 1002);
                    float stone = player.getDigSpeed(net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), at);
                    float log = player.getDigSpeed(net.minecraft.world.level.block.Blocks.OAK_LOG.defaultBlockState(), at);
                    float dirt = player.getDigSpeed(net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState(), at);
                    float web = player.getDigSpeed(net.minecraft.world.level.block.Blocks.COBWEB.defaultBlockState(), at);
                    float wool = player.getDigSpeed(net.minecraft.world.level.block.Blocks.WHITE_WOOL.defaultBlockState(), at);
                    boolean diamond = player.hasCorrectToolForDrops(net.minecraft.world.level.block.Blocks.DIAMOND_ORE.defaultBlockState(), player.level(), at);
                    boolean obsidian = player.hasCorrectToolForDrops(net.minecraft.world.level.block.Blocks.OBSIDIAN.defaultBlockState(), player.level(), at);
                    boolean debris = player.hasCorrectToolForDrops(net.minecraft.world.level.block.Blocks.ANCIENT_DEBRIS.defaultBlockState(), player.level(), at);
                    LOGGER.info("[OMORITEST] ...{} (selected {}): stone {}, log {}, dirt {}, cobweb {}, wool {}; drops: diamond ore {}, obsidian {}, ancient debris {}",
                            kind.caps(), player.getInventory().selected, stone, log, dirt, web, wool, diamond, obsidian, debris);
                    return knifeIs(player, kind) && player.getInventory().selected == slot && player.onGround()
                            && Math.abs(stone - speed) < 0.05F && Math.abs(log - speed) < 0.05F && Math.abs(dirt - speed) < 0.05F
                            && Math.abs(web - 15) < 0.05F && Math.abs(wool - 1) < 0.05F && diamond && obsidian == diamondTier && debris == diamondTier;
                });
            }
            // (The user's: "quita las lineas de texto de los cuchillos que dicen como pican como herramientas".)
            step(1, () -> {
                List<String> told = new ItemStack(kind.item()).getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(mc.level), mc.player,
                        net.minecraft.world.item.TooltipFlag.NORMAL).stream().map(Component::getString).toList();
                LOGGER.info("[OMORITEST] ...the {}'s item says: {}", kind.caps(), told);
                check("...its item says nothing of it: what OMORI says of it and how to make it its knife, no line of what it digs as",
                        told.stream().noneMatch(KnifeTests::ofDigging)
                                && told.contains(Component.translatable("knife.omori." + kind.id() + ".description").getString())
                                && told.contains(Component.translatable("knife.omori.swap_hint").getString()));
            });
        }
        serverCheck(1, "/omoriknife info: nothing of what its knife digs as either", player -> {
            List<Component> lines = com.omori.omorimod.commands.OmoriKnifeCommand.lines(player);
            return knifeInfo(player).equals(List.of("knife", "description", "red", "total"))
                    && lines.stream().map(Component::getString).noneMatch(KnifeTests::ofDigging);
        });
        // The five of them as they are read on their items: three one under the other, two beside them (each where it is
        // told to be: the game's own way of placing them keeps them in the screen, one over the other).
        step(1, () -> mc.setScreen(new net.minecraft.client.gui.screens.Screen(Component.empty()) {
            @Override
            public void render(net.minecraft.client.gui.GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
                graphics.fill(0, 0, width, height, 0xFF1A1A22);
                graphics.pose().pushPose();
                graphics.pose().scale(0.6F, 0.6F, 1);
                int x = 8, y = 10, at = 0;
                for (var kind : com.omori.omorimod.item.KnifeKind.values()) {
                    if (at++ == 3) {
                        x = 356;
                        y = 10;
                    }
                    List<Component> lines = new ItemStack(kind.item()).getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(mc.level), mc.player,
                            net.minecraft.world.item.TooltipFlag.NORMAL);
                    graphics.renderTooltip(font, lines.stream().map(Component::getVisualOrderText).toList(),
                            (screenWidth, screenHeight, mx, my, w, h) -> new org.joml.Vector2i(mx, my), x, y);
                    y += 10 * lines.size() + 16;
                }
                graphics.pose().popPose();
            }

            @Override
            public boolean isPauseScreen() {
                return false;
            }
        }));
        step(6, () -> screenshot("omoritest_knives_tooltips.png"));
        step(1, () -> mc.setScreen(null));
        commands(1, "omoriknife set shiny_knife");

        section("knives.sparkle");
        // The SHINY KNIFE and the RED KNIFE held: small sparkles about their blade, white and red (the star of each one's
        // own picture); none on the other three. As its OMORI sees it, from outside, and on the knife it is always seen
        // with whatever it has selected.
        commands(1, "mari reset", "class @s omori", "gamemode creative", "difficulty peaceful", "emotion @s neutral", "abyss tentacles reset", "clear @s",
                "time set noon", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        int[] sparkled = {0, 0};
        // (A moment with three of them up, and another.)
        long[] sparkleMoments = {1500L * 4000 + 100, 1500L * 4007 + 400};
        for (var kind : com.omori.omorimod.item.KnifeKind.values()) {
            boolean white = kind == shiny, redOnes = kind == red;
            commands(1, "omoriknife set " + kind.id());
            step(2, () -> {
                if (mc.screen != null) {
                    mc.setScreen(null);
                }
                selectSlot(KnifeRules.KNIFE_SLOT);
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.hideGui = false;
                com.omori.omorimod.client.KnifeSparkles.timeForTests = -1;
            });
            serverCheck(6, "(its knife the " + kind.caps() + ")", player -> knifeIs(player, kind));
            step(2, () -> {
                mc.gui.getChat().clearMessages(false);
                sparkled[0] = com.omori.omorimod.client.KnifeSparkles.whiteDrawn;
                sparkled[1] = com.omori.omorimod.client.KnifeSparkles.redDrawn;
            });
            step(40, () -> {
                int whites = com.omori.omorimod.client.KnifeSparkles.whiteDrawn - sparkled[0], reds = com.omori.omorimod.client.KnifeSparkles.redDrawn - sparkled[1];
                LOGGER.info("[OMORITEST] ...the {} held for two seconds: {} white sparkles drawn, {} red", kind.caps(), whites, reds);
                check(white ? "the SHINY KNIFE in its hand: white sparkles about its blade" : redOnes ? "the RED KNIFE in its hand: red sparkles about its blade"
                        : "the " + kind.caps() + " in its hand: no sparkles", white ? whites > 0 && reds == 0 : redOnes ? reds > 0 && whites == 0 : whites == 0 && reds == 0);
            });
            if (!white && !redOnes) {
                continue;
            }
            for (int m = 0; m < sparkleMoments.length; m++) {
                long moment = sparkleMoments[m];
                String name = "omoritest_sparkle_" + kind.id() + (m == 0 ? "" : "_" + (m + 1));
                step(1, () -> com.omori.omorimod.client.KnifeSparkles.timeForTests = moment);
                step(4, () -> screenshot(name + ".png"));
                step(1, () -> {
                    mc.options.hideGui = true;
                    cameraAt(sideOf(mc.player, 0.95, 1.05, 1.15), sideOf(mc.player, 0.38, 0.72, 0.25));
                });
                step(6, () -> screenshot(name + "_outside.png"));
                step(1, () -> {
                    cameraAt(null, null);
                    mc.options.hideGui = false;
                });
            }
            // The knife it is always seen with, something else selected: its sparkles too (as it sees it, and from outside).
            commands(1, "item replace entity @s hotbar.4 with minecraft:apple");
            step(3, () -> {
                selectSlot(4);
                com.omori.omorimod.client.KnifeSparkles.timeForTests = -1;
                sparkled[0] = com.omori.omorimod.client.KnifeSparkles.whiteDrawn;
                sparkled[1] = com.omori.omorimod.client.KnifeSparkles.redDrawn;
            });
            step(30, () -> {
                int drawn = white ? com.omori.omorimod.client.KnifeSparkles.whiteDrawn - sparkled[0] : com.omori.omorimod.client.KnifeSparkles.redDrawn - sparkled[1];
                check("...and on the knife it is always seen with, something else selected (an apple)", drawn > 0
                        && mc.player.getMainHandItem().is(net.minecraft.world.item.Items.APPLE));
                com.omori.omorimod.client.KnifeSparkles.timeForTests = sparkleMoments[0];
            });
            step(4, () -> screenshot("omoritest_sparkle_" + kind.id() + "_other_selected.png"));
            step(1, () -> {
                sparkled[0] = com.omori.omorimod.client.KnifeSparkles.whiteDrawn;
                sparkled[1] = com.omori.omorimod.client.KnifeSparkles.redDrawn;
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            });
            step(8, () -> {
                int drawn = white ? com.omori.omorimod.client.KnifeSparkles.whiteDrawn - sparkled[0] : com.omori.omorimod.client.KnifeSparkles.redDrawn - sparkled[1];
                check("...seen from outside too", drawn > 0);
                screenshot("omoritest_sparkle_" + kind.id() + "_third_person.png");
            });
            step(1, () -> {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.hideGui = false;
                com.omori.omorimod.client.KnifeSparkles.timeForTests = -1;
                selectSlot(KnifeRules.KNIFE_SLOT);
            });
            commands(1, "clear @s minecraft:apple");
        }
        // In a menu, not held: none.
        step(2, () -> {
            sparkled[0] = com.omori.omorimod.client.KnifeSparkles.whiteDrawn + com.omori.omorimod.client.KnifeSparkles.redDrawn;
            mc.options.hideGui = true;
        });
        step(10, () -> {
            check("its hands not drawn (F1), its knife only in its hotbar: no sparkles (held only)",
                    com.omori.omorimod.client.KnifeSparkles.whiteDrawn + com.omori.omorimod.client.KnifeSparkles.redDrawn == sparkled[0]);
            mc.options.hideGui = false;
        });
        commands(1, "omoriknife set shiny_knife");

        section("knives.red_slash");
        // The RED KNIFE's slashes (the user's: "al hacerse con el red knife cambia las partes blancas de los efectos de
        // slash por rojas"): into the blocks it digs, on who it hits, and its skills' cuts; the other knives' white as ever.
        commands(1, "mari reset", "class @s omori", "gamemode survival", "difficulty peaceful", "effect clear @s", "emotion @s neutral", "clear @s",
                "abyss tentacles reset", "omoriexp @s level 43", "time set noon", "kill @e[type=iron_golem,distance=..40]", "kill @e[type=item,distance=..30]",
                "execute in minecraft:overworld run fill 998 -60 1001 1003 -57 1006 air", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        int[] dugSlashes = {0};
        commands(1, "omoriknife set shiny_knife", "execute in minecraft:overworld run setblock 1000 -59 1002 minecraft:stone");
        step(20, () -> {
            if (mc.screen != null) {
                mc.setScreen(null);
            }
            selectSlot(1);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
            mc.gui.getChat().clearMessages(false);
            dugSlashes[0] = com.omori.omorimod.client.MiningSlashes.count;
            holdAttack(true);
        });
        step(25, () -> {
            holdAttack(false);
            check("digging with the SHINY KNIFE: its slashes into the block white", com.omori.omorimod.client.MiningSlashes.count - dugSlashes[0] >= 2
                    && com.omori.omorimod.client.MiningSlashes.lastTint == 0xFFFFFFFF);
        });
        commands(1, "omoriknife set red_knife", "kill @e[type=item,distance=..30]", "execute in minecraft:overworld run setblock 1000 -59 1002 minecraft:obsidian",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        serverCheck(8, "(its knife the RED KNIFE)", player -> knifeIs(player, red));
        step(3, () -> {
            dugSlashes[0] = com.omori.omorimod.client.MiningSlashes.count;
            holdAttack(true);
        });
        step(7, () -> screenshot("omoritest_slash_red_digging.png"));
        step(5, () -> screenshot("omoritest_slash_red_digging_2.png"));
        step(60, () -> holdAttack(false));
        serverCheck(5, "the RED KNIFE digs obsidian up (netherite's: the SHINY KNIFE's iron would leave nothing)", player -> {
            var drops = player.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(4),
                    e -> e.getItem().is(net.minecraft.world.item.Items.OBSIDIAN));
            boolean picked = player.getInventory().countItem(net.minecraft.world.item.Items.OBSIDIAN) > 0;
            LOGGER.info("[OMORITEST] ...obsidian: block now {}, drops {}, picked {}", player.level().getBlockState(new BlockPos(1000, -59, 1002)), drops.size(), picked);
            return player.level().getBlockState(new BlockPos(1000, -59, 1002)).isAir() && (!drops.isEmpty() || picked);
        });
        step(1, () -> check("...its slashes into the block red", com.omori.omorimod.client.MiningSlashes.count - dugSlashes[0] >= 2
                && com.omori.omorimod.client.MiningSlashes.lastTint == com.omori.omorimod.item.KnifeKind.BLADE_RED));
        // On who it hits.
        commands(1, "clear @s", "kill @e[type=item,distance=..30]", "summon minecraft:iron_golem 1000.5 -60 1003.5 {NoAI:1b,Rotation:[180f,0f],Tags:[\"cut\"]}");
        int[] cut = {0};
        for (var kind : new com.omori.omorimod.item.KnifeKind[] {shiny, red}) {
            int tint = kind == red ? com.omori.omorimod.item.KnifeKind.BLADE_RED : 0xFFFFFFFF;
            commands(1, "omoriknife set " + kind.id());
            serverCheck(20, "(a hit of the " + kind.caps() + ")", player -> {
                var golems = player.level().getEntitiesOfClass(net.minecraft.world.entity.animal.IronGolem.class, player.getBoundingBox().inflate(8));
                if (golems.isEmpty() || !knifeIs(player, kind)) {
                    return false;
                }
                cut[0] = golems.get(0).getId();
                knifeHit(player);
                return true;
            });
            step(2, () -> {
                List<Integer> tints = com.omori.omorimod.client.SlashEffects.tintsOn(cut[0]);
                LOGGER.info("[OMORITEST] ...slashes on it: {}", tints.stream().map(Integer::toHexString).toList());
                check(kind == red ? "the RED KNIFE's slash on who it hits: red" : "the SHINY KNIFE's slash on who it hits: white",
                        tints.size() == 1 && tints.get(0) == tint);
                screenshot("omoritest_slash_" + kind.id() + ".png");
            });
            step(1, () -> screenshot("omoritest_slash_" + kind.id() + "_2.png"));
            // Its skills' cuts (their animations as its skills send them: BREAD SLICE's slash, LUCKY SLICE, HACK AWAY, FINAL STRIKE).
            String[][] cuts = {{"bread_slice", "0", "slash"}, {"lucky_slice", "0", "lucky_slice"}, {"hack_away", "1", "hack_away_1"}, {"final_strike", "0", "final_strike"}};
            for (String[] skill : cuts) {
                serverCheck(12, "(" + skill[0] + "'s animation, its OMORI with the " + kind.caps() + ")", player -> {
                    var golems = player.level().getEntitiesOfClass(net.minecraft.world.entity.animal.IronGolem.class, player.getBoundingBox().inflate(8));
                    SkillUtil.showAnimation(player, golems.get(0), skill[0], Integer.parseInt(skill[1]));
                    return true;
                });
                step(3, () -> {
                    List<String> shown = com.omori.omorimod.client.SkillAnimations.shownForTests();
                    LOGGER.info("[OMORITEST] ...{}", shown);
                    check(skill[0] + " with the " + kind.caps() + ": its cuts " + (kind == red ? "red" : "white"), shown.contains(skill[2] + " " + Integer.toHexString(tint)));
                });
                if (kind == red) {
                    step(skill[0].equals("final_strike") ? 28 : 1, () -> screenshot("omoritest_cut_red_" + skill[0] + ".png"));
                }
                step(skill[0].equals("final_strike") ? 50 : 14, () -> { });
            }
            // What is no cut of its knife keeps its own colours (SAD POEM's book, over its OMORI).
            serverCheck(1, "(sad_poem's animation)", player -> {
                SkillUtil.showAnimation(player, player, "sad_poem", 0);
                return true;
            });
            step(3, () -> check("...SAD POEM's book as ever", com.omori.omorimod.client.SkillAnimations.shownForTests().contains("sad_poem ffffffff")));
            step(60, () -> { });
        }
        commands(1, "kill @e[type=iron_golem,distance=..40]", "omoriknife set shiny_knife", "clear @s", "execute in minecraft:overworld run fill 998 -60 1001 1003 -57 1006 air");

        section("knives.stab");
        // STAB's thrust with the knife its OMORI has (the user's: "haz que cambie el cuchillo de la animacion segun el que
        // tenga el jugador"): the SHINY KNIFE's is OMORI's own; the other four, their own picture thrust the same way.
        commands(1, "mari reset", "class @s omori", "gamemode survival", "difficulty peaceful", "effect clear @s", "emotion @s neutral", "clear @s",
                "abyss tentacles reset", "omoriexp @s level 43", "juice @s set 150", "time set noon", "kill @e[type=iron_golem,distance=..40]",
                "execute in minecraft:overworld run fill 998 -60 1001 1003 -57 1006 air", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0",
                "summon minecraft:iron_golem 1000.5 -60 1004.5 {NoAI:1b,Rotation:[180f,0f],Tags:[\"stabbed\"]}");
        step(20, () -> {
            if (mc.screen != null) {
                mc.setScreen(null);
            }
            selectSlot(1);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = true;
        });
        for (var kind : com.omori.omorimod.item.KnifeKind.values()) {
            String strip = kind == shiny ? "stab" : "stab_" + kind.id();
            commands(1, "omoriknife set " + kind.id());
            serverCheck(8, "(STAB's animation, its OMORI with the " + kind.caps() + ")", player -> {
                var golems = player.level().getEntitiesOfClass(net.minecraft.world.entity.animal.IronGolem.class, player.getBoundingBox().inflate(8));
                if (golems.isEmpty() || !knifeIs(player, kind)) {
                    return false;
                }
                SkillUtil.showAnimation(player, golems.get(0), "stab", 0);
                return true;
            });
            step(3, () -> {
                List<String> shown = com.omori.omorimod.client.SkillAnimations.shownForTests();
                LOGGER.info("[OMORITEST] ...{}", shown);
                check("STAB with the " + kind.caps() + ": its thrust shows that knife (" + strip + ")", shown.equals(List.of(strip + " ffffffff")));
            });
            step(3, () -> screenshot("omoritest_stab_" + kind.id() + ".png"));
            step(9, () -> screenshot("omoritest_stab_" + kind.id() + "_impact.png"));
            step(16, () -> { });
        }
        // And cast for real, with the RED KNIFE: the wheel, its target ahead, the thrust, its hit.
        serverCheck(1, "(STAB at hand, its knife the RED KNIFE)", player -> {
            SkillUtil.equip(player, 0, "stab");
            return SkillUtil.get(player).skill(0) == Skill.STAB && knifeIs(player, red);
        });
        float[] stabbedHeart = {0};
        step(5, () -> mc.options.hideGui = false);
        step(2, () -> mc.setScreen(new SkillWheelScreen()));
        step(1, () -> press(GLFW.GLFW_KEY_1));
        step(6, () -> check("(STAB chosen: the golem ahead its target)", SkillTargeting.active()
                && SkillTargeting.target() instanceof net.minecraft.world.entity.animal.IronGolem));
        serverCheck(1, "(its HEART before)", player -> {
            var golems = player.level().getEntitiesOfClass(net.minecraft.world.entity.animal.IronGolem.class, player.getBoundingBox().inflate(8));
            stabbedHeart[0] = golems.get(0).getHealth();
            return true;
        });
        step(1, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        until(20, "STAB cast with the RED KNIFE: the RED KNIFE's thrust over its target", () ->
                com.omori.omorimod.client.SkillAnimations.shownForTests().contains("stab_red_knife ffffffff"));
        serverCheck(Skill.STAB.effectDelayTicks() + 8, "...and it hits it", player -> {
            var golems = player.level().getEntitiesOfClass(net.minecraft.world.entity.animal.IronGolem.class, player.getBoundingBox().inflate(8));
            LOGGER.info("[OMORITEST] ...its HEART {} -> {}", stabbedHeart[0], golems.get(0).getHealth());
            return golems.get(0).getHealth() < stabbedHeart[0];
        });
        step(30, () -> { });
        commands(1, "kill @e[type=iron_golem,distance=..40]", "omoriknife set shiny_knife", "clear @s");
    }
}
