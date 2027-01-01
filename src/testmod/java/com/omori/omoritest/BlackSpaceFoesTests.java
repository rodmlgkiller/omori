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
import com.omori.omorimod.headspace.ChurchStranger;
import com.omori.omorimod.stranger.Gladius;
import com.omori.omorimod.stranger.Roses;
import com.omori.omorimod.stranger.StrangerCactus;
import com.omori.omorimod.stranger.StrangerLittleOne;
import com.omori.omorimod.stranger.StrangerSunflower;
import com.omori.omorimod.stranger.SunflowerPatch;
import com.omori.omorimod.stranger.StrangerFight;
import com.omori.omorimod.stranger.WiltedVines;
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
import static com.omori.omoritest.CoreTests.*;

/**
 * The test mod's sections (OmoriTestMod: its steps and its checks are there, and what its sections share): BLACK
 * SPACE's sequences from the sixth on, the STAB, and what OMORI fights: the glitched and SOMETHING's, their emotions,
 * the fears' arenas; and the end of a run.
 */
final class BlackSpaceFoesTests {

    /** OMORI left out of what is drawn (a picture of STRANGER's stab with its shears alone). */
    private static volatile boolean hideSelf;
    private static boolean hidingSelf;

    private BlackSpaceFoesTests() {
    }

    /**
     * STRANGER on the RECITAL STAGE (the user, 2026-12-27): STRESSED OUT and nothing else; the GARDEN SHEARS in its left
     * hand, and a cut of theirs their own snip, with a knife's sound and HEART shown.
     */
    private static void strangersShears(Minecraft mc) {
        var stressed = com.omori.omorimod.emotion.Emotion.STRESSED_OUT;
        serverCheck(1, "STRANGER STRESSED OUT with the GARDEN SHEARS in its left hand, and nothing makes it feel anything else", player -> {
            var stranger = com.omori.omorimod.headspace.ChurchStranger.standing();
            return stranger != null && com.omori.omorimod.item.GardenShearsItem.heldBy(stranger)
                    && stranger.getMainArm() == net.minecraft.world.entity.HumanoidArm.LEFT
                    && com.omori.omorimod.emotion.EmotionUtil.get(stranger) == stressed
                    && !com.omori.omorimod.emotion.EmotionUtil.setAndSync(stranger, com.omori.omorimod.emotion.Emotion.HAPPY)
                    && !com.omori.omorimod.emotion.EmotionUtil.setAndSync(stranger, com.omori.omorimod.emotion.Emotion.NEUTRAL)
                    && com.omori.omorimod.emotion.EmotionUtil.get(stranger) == stressed;
        });
        step(5, () -> {
            var seen = mc.level.getPlayerByUUID(com.omori.omorimod.headspace.StrangerPlayer.ID);
            check("...and seen so: the shears in its left hand, STRESSED OUT",
                    seen != null && com.omori.omorimod.item.GardenShearsItem.heldBy(seen) && seen.getMainArm() == net.minecraft.world.entity.HumanoidArm.LEFT
                            && com.omori.omorimod.emotion.EmotionUtil.get(seen) == stressed);
            screenshot("omoritest_stage_shears.png");
        });
        // The shears in its hand, close: from its left (where its hand is), and from before it.
        commands(1, "gamemode spectator");
        step(1, () -> mc.options.hideGui = true);
        // (Kept on the stage's own tiles: from off it, STRANGER goes, there being nobody on the stage.)
        for (double[] view : new double[][]{{0, 1.7, 180, 1}, {-1.9, 1.3, -124, 2}}) {
            serverCheck(1, "(STRANGER seen close)", player -> {
                var stranger = com.omori.omorimod.headspace.ChurchStranger.standing();
                if (stranger == null) {
                    return false;
                }
                player.connection.teleport(stranger.getX() + view[0], stranger.getY() - 0.2, stranger.getZ() + view[1], (float) view[2], 10);
                return true;
            });
            step(40, () -> screenshot("omoritest_stage_shears_" + (int) view[3] + ".png"));
        }
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival");
        serverCheck(1, "(OMORI back before it)", player -> {
            Vec3 at = com.omori.omorimod.headspace.ChurchStranger.onStage(com.omori.omorimod.headspace.ChurchStranger.OMORI_X,
                    com.omori.omorimod.headspace.ChurchStranger.FACE_Y);
            player.connection.teleport(at.x, at.y, at.z, com.omori.omorimod.headspace.ChurchStranger.OMORI_YAW, 0);
            return true;
        });
        int[] golem = new int[1];
        java.util.List<String> heard = new java.util.concurrent.CopyOnWriteArrayList<>();
        serverCheck(1, "(a golem beside STRANGER)", player -> {
            var stranger = com.omori.omorimod.headspace.ChurchStranger.standing();
            var made = net.minecraft.world.entity.EntityType.IRON_GOLEM.spawn(stranger.serverLevel(),
                    stranger.blockPosition().offset(0, 0, 2), net.minecraft.world.entity.MobSpawnType.COMMAND);
            made.setNoAi(true);
            golem[0] = made.getId();
            return true;
        });
        step(20, () -> net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.client.event.sound.PlaySoundEvent.class,
                event -> heard.add(event.getOriginalSound().getLocation().toString())));
        serverCheck(1, "STRANGER cuts it with the shears: it is hurt", player -> {
            var stranger = com.omori.omorimod.headspace.ChurchStranger.standing();
            var struck = (net.minecraft.world.entity.LivingEntity) stranger.level().getEntity(golem[0]);
            stranger.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
            stranger.attack(struck);
            return struck.getHealth() < struck.getMaxHealth();
        });
        step(2, () -> screenshot("omoritest_stage_shears_cut_0.png"));
        step(1, () -> {
            int cuts = com.omori.omorimod.client.SlashEffects.shearsOn(golem[0]);
            var tints = com.omori.omorimod.client.SlashEffects.tintsOn(golem[0]);
            check("...their own cut over it, BASIL's attack, not a knife's slash (" + cuts + " cuts, slashes " + tints + ")",
                    cuts == 1 && tints.isEmpty());
            check("...and the knife's sound", heard.stream().anyMatch(name -> name.equals(
                    com.omori.omorimod.sound.ModSounds.KNIFE_HIT.get().getLocation().toString())));
            screenshot("omoritest_stage_shears_cut.png");
        });
        // (Its streaks meet some 0.6 s in; then it bursts and scatters.)
        step(12, () -> screenshot("omoritest_stage_shears_cut_2.png"));
        step(2, () -> screenshot("omoritest_stage_shears_cut_3.png"));
        serverCheck(20, "(the golem gone)", player -> {
            com.omori.omorimod.headspace.ChurchStranger.standing().level().getEntity(golem[0]).discard();
            return true;
        });
        // And over OMORI's own screen.
        serverCheck(10, "(STRANGER cuts OMORI)", player -> {
            var stranger = com.omori.omorimod.headspace.ChurchStranger.standing();
            stranger.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
            stranger.attack(player);
            return true;
        });
        step(2, () -> check("...over OMORI's own screen too", com.omori.omorimod.client.SlashEffects.shearsOn(mc.player.getId()) == 1));
        step(14, () -> screenshot("omoritest_stage_shears_cut_me.png"));
        step(2, () -> screenshot("omoritest_stage_shears_cut_me_2.png"));
        serverCheck(10, "(OMORI whole again)", player -> {
            player.setHealth(player.getMaxHealth());
            return true;
        });
    }

    private static net.minecraft.world.entity.Entity cactusById(net.minecraft.server.level.ServerPlayer player, int id) {
        return player.serverLevel().getEntity(id);
    }

    /** A volley like one STRANGER shoots at {@code at}: {@code count} of them, {@code apart} ticks from one to the next. */
    private static java.util.List<WiltedVines.Vine> staggered(Vec3 body, Vec3 at, int count, int apart, long seed) {
        var random = net.minecraft.util.RandomSource.create(seed);
        java.util.List<WiltedVines.Vine> vines = new java.util.ArrayList<>();
        for (int i = 0; i < count; i++) {
            var one = WiltedVines.aimed(body, at, Vec3.ZERO, false, StrangerFight.stage().minY, random);
            vines.add(new WiltedVines.Vine(one.from(), one.to(), i * apart, one.seed()));
        }
        return vines;
    }

    /** A cactus standing well away from STRANGER, not one of {@code not}. */
    private static StrangerCactus farCactus(int... not) {
        var stranger = ChurchStranger.standing();
        return StrangerFight.cacti().cacti().stream().filter(c -> c.stands() && c.position().distanceTo(stranger.position()) > 6
                && java.util.Arrays.stream(not).noneMatch(id -> id == c.getId())).findFirst().orElseThrow();
    }

    /**
     * STRANGER's fight (the user, 2026-12-27): 999 HEART, a level 45 OMORI's armor, the red bar; its shears, its WILTED
     * VINES (FLOWER CROWN) and its cacti, what each does and what OMORI does to them; beaten it is gone, and /vastforest church
     * reset brings it back.
     */
    private static void strangersFight(Minecraft mc) {
        section("church_stranger_fight");
        onItsStage();
        step(10, () -> screenshot("omoritest_fight_bar.png"));
        // It comes at OMORI and cuts it.
        Vec3[] stood = new Vec3[1];
        serverCheck(1, "(OMORI a few blocks from it)", player -> {
            player.setHealth(player.getMaxHealth());
            var stranger = ChurchStranger.standing();
            Vec3 at = stranger.position().add(-3.5, 0, 0);
            player.connection.teleport(at.x, at.y, at.z, -90, 5);
            stood[0] = stranger.position();
            StrangerFight.stillForTests = false;
            return true;
        });
        step(40, () -> screenshot("omoritest_fight_cuts.png"));
        serverCheck(6, "STRANGER comes at it and cuts it with the shears", player -> {
            StrangerFight.stillForTests = true;
            var stranger = ChurchStranger.standing();
            float lost = player.getMaxHealth() - player.getHealth();
            LOGGER.info("[OMORITEST] STRANGER moved {}, its shears took {} of {}", stranger.position().distanceTo(stood[0]), lost,
                    player.getMaxHealth());
            return lost > 0.08F * player.getMaxHealth() && stranger.position().distanceTo(stood[0]) > 0.4;
        });
        // What OMORI's knife and STAB take of its 999.
        float[] took = new float[2];
        serverCheck(1, "(OMORI before it)", player -> {
            player.setHealth(player.getMaxHealth());
            player.removeAllEffects();
            var stranger = ChurchStranger.standing();
            Vec3 at = stranger.position().add(-2.2, 0, 0);
            player.connection.teleport(at.x, at.y, at.z, -90, 15);
            return true;
        });
        serverCheck(30, "a level 45 OMORI's knife on it", player -> {
            var stranger = ChurchStranger.standing();
            stranger.setHealth(999);
            stranger.invulnerableTime = 0;
            player.attack(stranger);
            took[0] = 999 - stranger.getHealth();
            LOGGER.info("[OMORITEST] a level 45 OMORI's knife takes {} of STRANGER's 999", took[0]);
            return took[0] > 0 && took[0] < 100;
        });
        step(1, () -> PacketDistributor.sendToServer(new EquipSkillPayload(1, "stab")));
        serverCheck(20, "(STAB equipped, JUICE full)", player -> {
            var juice = com.omori.omorimod.juice.JuiceUtil.get(player);
            com.omori.omorimod.juice.JuiceUtil.setAndSync(player, juice.withCurrent(juice.max()));
            ChurchStranger.standing().setHealth(999);
            ChurchStranger.standing().invulnerableTime = 0;
            return SkillUtil.get(player).skill(1) == Skill.STAB;
        });
        step(2, () -> mc.setScreen(new SkillWheelScreen()));
        step(1, () -> press(org.lwjgl.glfw.GLFW.GLFW_KEY_2));
        step(3, () -> net.minecraft.client.KeyMapping.click(mc.options.keyAttack.getKey()));
        step(14, () -> screenshot("omoritest_fight_stab.png"));
        serverCheck(20, "STAB on it", player -> {
            took[1] = 999 - ChurchStranger.standing().getHealth();
            LOGGER.info("[OMORITEST] a level 45 OMORI's STAB takes {} of STRANGER's 999", took[1]);
            // (Its DEFENSE all but stops it: now under a basic hit's least, 3, the user's of 2026-12-27; SAD's goes through.)
            return took[1] > 1;
        });
        commands(1, "emotion @s sad");
        step(70, () -> mc.setScreen(new SkillWheelScreen()));
        serverCheck(1, "(whole again)", player -> {
            ChurchStranger.standing().setHealth(999);
            ChurchStranger.standing().invulnerableTime = 0;
            return true;
        });
        step(1, () -> press(org.lwjgl.glfw.GLFW.GLFW_KEY_2));
        step(3, () -> net.minecraft.client.KeyMapping.click(mc.options.keyAttack.getKey()));
        serverCheck(20, "...while SAD, STAB goes through its DEFENSE", player -> {
            float through = 999 - ChurchStranger.standing().getHealth();
            LOGGER.info("[OMORITEST] a level 45 OMORI's STAB while SAD takes {} of STRANGER's 999", through);
            return through > 10;
        });
        commands(1, "emotion @s neutral");
        // Its vines keep to the hurt cooldown: of two at once one strikes, the other does nothing; and again drawn back.
        float[] vine = new float[3];
        serverCheck(1, "(OMORI away from it)", player -> {
            player.setHealth(player.getMaxHealth());
            player.removeAllEffects();
            ChurchStranger.standing().setHealth(999);
            Vec3 at = ChurchStranger.onStage(12.5, 5.5);
            player.connection.teleport(at.x, at.y, at.z, -30, 10);
            return true;
        });
        serverCheck(20, "(two vines at it at once)", player -> {
            player.setHealth(player.getMaxHealth());
            vine[0] = player.getHealth();
            vine[1] = StrangerFight.hitOn(player, StrangerFight.VINE);
            Vec3 chest = player.position().add(0, 1, 0);
            StrangerFight.vines().cast(ChurchStranger.standing(), java.util.List.of(
                    new WiltedVines.Vine(chest.add(0, 0, -6), chest.add(0, 0, 0.9), 0, 7),
                    new WiltedVines.Vine(chest.add(0.25, 0.2, 6), chest.add(0.25, 0.2, -0.9), 0, 8)));
            LOGGER.info("[OMORITEST] a vine takes {} of a level 45 OMORI's {}", vine[1], player.getMaxHealth());
            return vine[1] > 0;
        });
        serverUntil(40, "two vines at once: only one strikes (the hurt cooldown keeps the other off), and it bleeds", player -> {
            float lost = vine[0] - player.getHealth();
            vine[2] = player.level().getGameTime();
            // (The larger of the two rolls, at most: a fifth over one hit.)
            return lost > 0 && lost < 1.3F * vine[1] && player.hasEffect(com.omori.omorimod.effect.ModEffects.BLEEDING);
        });
        serverUntil(40, "...the other only once the cooldown is over, still stuck in it", player ->
                vine[0] - player.getHealth() > 1.55F * vine[1] && player.level().getGameTime() - vine[2] >= 8);
        // Its own call: out of it one after another, each at OMORI where it is then, a little off.
        serverCheck(20, "(whole again; STRANGER calls its vines)", player -> {
            player.setHealth(player.getMaxHealth());
            player.removeAllEffects();
            // (Standing in them: nothing they do must end it.)
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE,
                    600, 4, false, false));
            StrangerFight.vines().clear(player.serverLevel());
            StrangerFight.callForTests();
            StrangerFight.stillForTests = false;
            return true;
        });
        serverCheck(3, "(its first vine)", player -> StrangerFight.vines().any());
        serverCheck(36, "its vines out of its body one after another, each at its own time, at OMORI", player -> {
            var stranger = ChurchStranger.standing();
            var live = StrangerFight.vines().liveForTests();
            long times = live.values().stream().distinct().count();
            boolean fromIt = live.keySet().stream().allMatch(v -> v.from().subtract(stranger.position()).horizontalDistance() < 0.5
                    && v.from().y - stranger.getY() > 0.5 && v.from().y - stranger.getY() < 1.7);
            boolean atOmori = live.keySet().stream().allMatch(v -> v.to().subtract(v.from()).normalize()
                    .dot(player.position().add(0, 0.95, 0).subtract(v.from()).normalize()) > 0.85);
            LOGGER.info("[OMORITEST] {} vines out, begun at {} times, from its body {}, at OMORI {}", live.size(), times, fromIt, atOmori);
            return live.size() >= 4 && times == live.size() && fromIt && atOmori;
        });
        step(1, () -> check("...seen, their threads first (" + com.omori.omorimod.client.stranger.VinesRenderer.shownForTests() + ")",
                com.omori.omorimod.client.stranger.VinesRenderer.shownForTests() >= 4
                        && com.omori.omorimod.client.stranger.VinesRenderer.markedForTests() > 0));
        serverUntil(120, "...nine to fourteen of them in all", player -> {
            int[] shots = StrangerFight.shotsForTests();
            return shots[1] == 0 && shots[0] >= WiltedVines.LEAST && shots[0] <= WiltedVines.MOST;
        });
        // (The camera in creative: nothing strikes it, and STRANGER has nobody to shoot at; a volley like its own.)
        commands(1, "gamemode creative");
        step(1, () -> mc.options.hideGui = true);
        serverCheck(1, "(a volley like its own, seen from its side)", player -> {
            StrangerFight.vines().clear(player.serverLevel());
            var stranger = ChurchStranger.standing();
            StrangerFight.vines().cast(stranger, staggered(stranger.position(), ChurchStranger.onStage(12.5, 5.5), 12, 5, 7));
            // (From the side of the way they shoot, kept over the stage.)
            Vec3 way = ChurchStranger.onStage(12.5, 5.5).subtract(stranger.position()).multiply(1, 0, 1);
            Vec3 side = new Vec3(-way.z, 0, way.x).normalize(), mid = stranger.position().add(way.scale(0.5));
            var stage = StrangerFight.stage();
            if (mid.add(side).distanceToSqr(stage.getCenter()) > mid.subtract(side).distanceToSqr(stage.getCenter())) {
                side = side.scale(-1);
            }
            Vec3 at = mid.add(side.scale(way.horizontalDistance() * 0.5 + 3));
            double x = net.minecraft.util.Mth.clamp(at.x, stage.minX + 0.5, stage.maxX - 0.5);
            double z = net.minecraft.util.Mth.clamp(at.z, stage.minZ + 0.5, stage.maxZ - 0.5);
            Vec3 to = mid.subtract(x, mid.y, z);
            flies(player, x, mid.y + 2.5, z, yawTo(to), (float) Math.toDegrees(Math.atan2(3.0, to.horizontalDistance())));
            return true;
        });
        step(14, () -> screenshot("omoritest_fight_vines_0.png"));
        step(10, () -> screenshot("omoritest_fight_vines_1.png"));
        step(8, () -> screenshot("omoritest_fight_vines_2.png"));
        step(8, () -> screenshot("omoritest_fight_vines_3.png"));
        step(14, () -> screenshot("omoritest_fight_vines_4.png"));
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival");
        // Close, from within one (in creative: nothing hurts it).
        serverCheck(1, "(OMORI on the stage)", player -> {
            StrangerFight.vines().clear(player.serverLevel());
            player.setHealth(player.getMaxHealth());
            player.removeAllEffects();
            Vec3 at = ChurchStranger.onStage(13.5, 7.5);
            player.connection.teleport(at.x, at.y, at.z, -50, 8);
            return true;
        });
        commands(5, "gamemode creative");
        serverCheck(1, "standing still, most of its shots go through OMORI, a few just off", player -> {
            var random = net.minecraft.util.RandomSource.create(5);
            Vec3 body = ChurchStranger.standing().position();
            int through = 0;
            for (int n = 0; n < 1000; n++) {
                var shot = WiltedVines.aimed(body, player.position(), Vec3.ZERO, false, StrangerFight.stage().minY, random);
                through += WiltedVines.touches(player, shot, shot.shape().length) ? 1 : 0;
            }
            LOGGER.info("[OMORITEST] {} of 1000 of its shots go through a still OMORI", through);
            return through >= 600 && through <= 990;
        });
        serverCheck(1, "(a volley at it)", player -> {
            var stranger = ChurchStranger.standing();
            StrangerFight.vines().cast(stranger, staggered(stranger.position(), player.position(), 12, 4, 9));
            return true;
        });
        step(24, () -> screenshot("omoritest_fight_vines_close_0.png"));
        step(12, () -> screenshot("omoritest_fight_vines_close_1.png"));
        commands(1, "gamemode survival");
        // Its cacti: marked red, up out of the boards with dirt, about it most of all.
        int[] boards = new int[1];
        step(1, () -> boards[0] = com.omori.omorimod.client.StageDustParticle.madeForTests());
        serverCheck(30, "(whole; STRANGER calls its cacti)", player -> {
            StrangerFight.vines().clear(player.serverLevel());
            player.setHealth(player.getMaxHealth());
            player.removeAllEffects();
            Vec3 at = ChurchStranger.onStage(12.5, 3.5);
            player.connection.teleport(at.x, at.y, at.z, -31, 15);
            StrangerFight.cactiForTests();
            StrangerFight.stillForTests = false;
            return true;
        });
        serverCheck(3, "its cacti marked on the boards, about it and over the stage, to stand 20 to 30 seconds", player -> {
            StrangerFight.stillForTests = true;
            var cacti = StrangerFight.cacti().cacti();
            LOGGER.info("[OMORITEST] {} cacti, {} about STRANGER", cacti.size(), StrangerFight.cacti().about());
            return cacti.size() >= 45 && StrangerFight.cacti().about() >= 10 && cacti.stream().noneMatch(StrangerCactus::stands)
                    && cacti.stream().allMatch(c -> c.sinksAt() - c.marked() - StrangerCactus.RISES >= 400
                    && c.sinksAt() - c.marked() - StrangerCactus.RISES <= 600);
        });
        step(8, () -> screenshot("omoritest_fight_cacti_marks.png"));
        step(24, () -> {
            int bits = com.omori.omorimod.client.StageDustParticle.madeForTests() - boards[0];
            check("...breaking up through the boards, bits of them (" + bits + ")", bits > 20);
            screenshot("omoritest_fight_cacti_rising.png");
        });
        step(40, () -> screenshot("omoritest_fight_cacti.png"));
        serverCheck(1, "...all of them up", player -> {
            var late = StrangerFight.cacti().cacti().stream().filter(c -> !c.stands()).toList();
            late.forEach(c -> LOGGER.info("[OMORITEST] not up: tick {}, marked {}, sinks at {}, at {}, its chunk ticking {}", c.tickCount,
                    c.marked(), c.sinksAt(), c.position(), player.serverLevel().isPositionEntityTicking(c.blockPosition())));
            return late.isEmpty();
        });
        commands(1, "gamemode spectator");
        step(1, () -> mc.options.hideGui = true);
        serverCheck(1, "(from over the stage)", player -> {
            Vec3 at = ChurchStranger.onStage(14.5, 1.3);
            player.connection.teleport(at.x, at.y + 9, at.z, 0, 35);
            return true;
        });
        step(20, () -> screenshot("omoritest_fight_cacti_over.png"));
        serverCheck(1, "(close to STRANGER's)", player -> {
            var stranger = ChurchStranger.standing();
            player.connection.teleport(stranger.getX() - 5, stranger.getY() + 0.8, stranger.getZ() - 3, -60, 18);
            return true;
        });
        step(20, () -> screenshot("omoritest_fight_cacti_close.png"));
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival");
        // A prick.
        int[] cactus = new int[3];
        serverCheck(5, "(OMORI into a cactus)", player -> {
            player.setHealth(player.getMaxHealth());
            player.removeAllEffects();
            var into = farCactus();
            cactus[0] = into.getId();
            // (Among them on the way here it may have been pricked just now.)
            player.invulnerableTime = 0;
            player.connection.teleport(into.getX() + 0.25, into.getY(), into.getZ(), -90, 0);
            return true;
        });
        step(1, () -> screenshot("omoritest_fight_prick.png"));
        serverCheck(8, "a prick: HEART taken, bleeding 5 seconds, pushed off", player -> {
            var into = cactusById(player, cactus[0]);
            float lost = player.getMaxHealth() - player.getHealth();
            var bleeding = player.getEffect(com.omori.omorimod.effect.ModEffects.BLEEDING);
            double off = into == null ? -1 : player.position().subtract(into.position()).horizontalDistance();
            LOGGER.info("[OMORITEST] a prick takes {} (bleeding {}, {} off)", lost, bleeding == null ? 0 : bleeding.getDuration(), off);
            return lost > 0 && lost < 0.1F * player.getMaxHealth() && bleeding != null && bleeding.getDuration() <= 100 && off > 0.4;
        });
        // Two charged cuts break one.
        serverCheck(1, "(before another cactus)", player -> {
            player.setHealth(player.getMaxHealth());
            player.removeAllEffects();
            var one = farCactus(cactus[0]);
            cactus[1] = one.getId();
            player.connection.teleport(one.getX() - 1.3, one.getY(), one.getZ(), -90, 30);
            return true;
        });
        serverCheck(30, "a charged cut takes half of it", player -> {
            var one = (StrangerCactus) cactusById(player, cactus[1]);
            player.attack(one);
            return !one.isRemoved() && Math.abs(one.cut() - 1) < 0.01F;
        });
        step(2, () -> screenshot("omoritest_fight_cactus_cut.png"));
        serverCheck(30, "...and the second breaks it", player -> {
            var one = (StrangerCactus) cactusById(player, cactus[1]);
            player.attack(one);
            return one.isRemoved();
        });
        step(3, () -> screenshot("omoritest_fight_cactus_broken.png"));
        serverCheck(1, "(before a third cactus)", player -> {
            var one = farCactus(cactus[0], cactus[1]);
            cactus[2] = one.getId();
            player.connection.teleport(one.getX() - 1.5, one.getY(), one.getZ(), -90, 30);
            return true;
        });
        serverCheck(20, "(the third cactus)", player -> {
            var one = (StrangerCactus) cactusById(player, cactus[2]);
            LOGGER.info("[OMORITEST] the third cactus: {}", one == null ? "gone" : "tick " + one.tickCount + ", sinks at " + one.sinksAt()
                    + ", " + one.position().distanceTo(player.position()) + " from OMORI");
            return one != null;
        });
        until(100, "(the third cactus seen)", () -> mc.level.getEntity(cactus[2]) != null);
        step(1, () -> {
            var one = mc.level.getEntity(cactus[2]);
            mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, one.position().add(0, one.getBbHeight() * 0.5, 0));
        });
        step(10, () -> net.minecraft.client.KeyMapping.click(mc.options.keyAttack.getKey()));
        serverCheck(5, "a left click on it cuts it, as charged as the knife was", player -> {
            var one = (StrangerCactus) cactusById(player, cactus[2]);
            return one.cut() > 0.9F;
        });
        serverCheck(1, "a blow straight after one cuts little", player -> {
            var one = (StrangerCactus) cactusById(player, cactus[2]);
            float was = one.cut();
            player.attack(one);
            LOGGER.info("[OMORITEST] a blow straight after another cuts {}", one.cut() - was);
            return one.cut() - was < 0.9F;
        });
        serverCheck(1, "(they sink)", player -> {
            StrangerFight.cacti().sink();
            return true;
        });
        step(12, () -> screenshot("omoritest_fight_cacti_sinking.png"));
        serverCheck(20, "...back into the boards, and gone", player -> {
            StrangerFight.cacti().cacti().forEach(c -> LOGGER.info("[OMORITEST] still up: tick {}, marked {}, sinks at {}, at {}, its chunk ticking {}",
                    c.tickCount, c.marked(), c.sinksAt(), c.position(), player.serverLevel().isPositionEntityTicking(c.blockPosition())));
            return !StrangerFight.cacti().any();
        });
        strangersFlowers(mc);
        strangersDuel(mc);
        // Beaten.
        serverCheck(1, "its last HEART gone: beaten, it goes to pieces, the bar gone", player -> {
            var stranger = ChurchStranger.standing();
            stranger.setHealth(1);
            stranger.invulnerableTime = 0;
            stranger.hurt(player.damageSources().playerAttack(player), 10000);
            return StrangerFight.beaten(player) && StrangerFight.falling() && StrangerFight.bar() == null;
        });
        step(10, () -> screenshot("omoritest_fight_beaten.png"));
        serverUntil(60, "...and is gone", player -> ChurchStranger.standing() == null);
        serverCheck(40, "...for good for this OMORI", player -> ChurchStranger.standing() == null && StrangerFight.bar() == null);
        commands(1, "vastforest church reset");
        serverCheck(1, "(reset: to fight it again, on the stage)", player -> {
            player.setData(ModAttachments.CHURCH_STRANGER, true);
            player.setHealth(player.getMaxHealth());
            Vec3 at = ChurchStranger.onStage(ChurchStranger.OMORI_X, ChurchStranger.FACE_Y);
            player.connection.teleport(at.x, at.y, at.z, ChurchStranger.OMORI_YAW, 0);
            return !StrangerFight.beaten(player);
        });
        serverUntil(120, "...there again and fighting, whole", player -> {
            var stranger = ChurchStranger.standing();
            return stranger != null && stranger.fights() && stranger.getHealth() == 999;
        });
        commands(1, "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        serverUntil(60, "with nobody there, it is gone, and its bar", player -> ChurchStranger.standing() == null && StrangerFight.bar() == null);
        step(1, () -> {
            com.omori.omorimod.stranger.StrangerDuel.chanceForTests = -1;
            StrangerFight.stillForTests = false;
            StrangerFight.holdForTests = false;
        });
        commands(1, "vastforest church reset", "blackspace @s reset", "effect clear @s");
        strangersEgg(mc);
    }

    /**
     * The user's (2026-12-27): its spawn egg (its fight anywhere, on whatever ground: here the flat world's, a step up and
     * another), /blackspace stranger to its fight from the start, /blackspace reset the zone too.
     */
    private static void strangersEgg(Minecraft mc) {
        commands(1, "gamemode survival", "difficulty normal", "time set day",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 -90 10",
                "execute in minecraft:overworld run fill 1006 -60 994 1014 -60 1006 minecraft:grass_block",
                "execute in minecraft:overworld run fill 1009 -59 996 1014 -59 1004 minecraft:dirt");
        BlockPos on = new BlockPos(1003, -61, 1000);
        serverCheck(20, "(its parry off; still)", player -> {
            com.omori.omorimod.stranger.StrangerDuel.chanceForTests = 0;
            StrangerFight.stillForTests = true;
            StrangerFight.holdForTests = false;
            player.removeAllEffects();
            player.setHealth(player.getMaxHealth());
            return com.omori.omorimod.headspace.LooseStranger.standing() == null && ChurchStranger.standing() == null;
        });
        serverCheck(1, "its egg used on the grass: STRANGER there, the egg gone", player -> {
            var egg = new ItemStack(ModItems.STRANGER_SPAWN_EGG.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, egg);
            var hit = new BlockHitResult(new Vec3(1003.5, -60, 1000.5), Direction.UP, on, false);
            var result = player.gameMode.useItemOn(player, player.serverLevel(), egg, InteractionHand.MAIN_HAND, hit);
            var stranger = com.omori.omorimod.headspace.LooseStranger.standing();
            return result.consumesAction() && stranger != null && egg.isEmpty()
                    && stranger.position().distanceTo(new Vec3(1003.5, -60, 1000.5)) < 0.1;
        });
        serverUntil(80, "...a moment later it fights, whole, its red bar shown", player -> {
            var stranger = com.omori.omorimod.headspace.LooseStranger.standing();
            return stranger != null && stranger.fights() && stranger.getHealth() == 999 && StrangerFight.bar() != null
                    && StrangerFight.bar().getPlayers().contains(player);
        });
        serverCheck(1, "a second egg: refused, the one STRANGER still the same", player -> {
            var one = com.omori.omorimod.headspace.LooseStranger.standing();
            var egg = new ItemStack(ModItems.STRANGER_SPAWN_EGG.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, egg);
            var hit = new BlockHitResult(new Vec3(1001.5, -60, 1002.5), Direction.UP, new BlockPos(1001, -61, 1002), false);
            var result = player.gameMode.useItemOn(player, player.serverLevel(), egg, InteractionHand.MAIN_HAND, hit);
            boolean refused = !result.consumesAction() && egg.getCount() == 1 && com.omori.omorimod.headspace.LooseStranger.standing() == one;
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            return refused;
        });
        step(5, () -> screenshot("omoritest_egg_stranger.png"));
        serverCheck(30, "(away from it; its cacti)", player -> {
            player.getAbilities().invulnerable = true;
            player.onUpdateAbilities();
            player.connection.teleport(999.5, -60, 1000.5, -90, 12);
            StrangerFight.cactiForTests();
            StrangerFight.stillForTests = false;
            return true;
        });
        serverCheck(3, "out there its cacti come up on the ground, the steps' included", player -> {
            StrangerFight.stillForTests = true;
            var cacti = StrangerFight.cacti().cacti();
            long grounded = cacti.stream().filter(c -> Math.abs(com.omori.omorimod.stranger.StrangerArena.floor(player.serverLevel(),
                    c.getX(), c.getZ(), c.getY()) - c.getY()) < 0.01).count();
            long up = cacti.stream().filter(c -> c.getY() > -59.5).count();
            LOGGER.info("[OMORITEST] {} cacti out of the stage, {} on the ground, {} up the steps", cacti.size(), grounded, up);
            return cacti.size() >= 30 && grounded == cacti.size() && up >= 5;
        });
        step(60, () -> screenshot("omoritest_egg_cacti.png"));
        serverCheck(1, "(from above)", player -> {
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            player.connection.teleport(996.5, -51, 1000.5, -90, 45);
            return true;
        });
        step(20, () -> screenshot("omoritest_egg_cacti_over.png"));
        serverCheck(1, "(its gladioli, toward OMORI up the steps)", player -> {
            StrangerFight.cacti().clear();
            var stranger = com.omori.omorimod.headspace.LooseStranger.standing();
            stranger.moveTo(1003.5, -60, 1000.5);
            player.connection.teleport(1011.5, -58, 1000.5, 90, 20);
            StrangerFight.gladiusForTests();
            StrangerFight.stillForTests = false;
            return true;
        });
        step(16, () -> {
            check("...their corridor over the ground", com.omori.omorimod.client.stranger.GladiusRenderer.shownForTests() >= 1);
            screenshot("omoritest_egg_gladius_marks.png");
        });
        step(30, () -> screenshot("omoritest_egg_gladius.png"));
        serverCheck(1, "(seen from aside)", player -> {
            StrangerFight.stillForTests = true;
            player.connection.teleport(1006.5, -55, 991.5, 0, 30);
            return true;
        });
        step(8, () -> screenshot("omoritest_egg_gladius_side.png"));
        serverCheck(1, "(its roses)", player -> {
            StrangerFight.gladius().clear(player.serverLevel());
            var stranger = com.omori.omorimod.headspace.LooseStranger.standing();
            stranger.moveTo(1003.5, -60, 1000.5);
            player.connection.teleport(1008.5, -59, 1000.5, 90, 20);
            StrangerFight.rosesForTests();
            StrangerFight.stillForTests = false;
            return true;
        });
        step(40, () -> screenshot("omoritest_egg_roses.png"));
        serverCheck(20, "(its knees: beaten)", player -> {
            StrangerFight.stillForTests = true;
            StrangerFight.roses().clear(player.serverLevel());
            player.getAbilities().invulnerable = false;
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
            var stranger = com.omori.omorimod.headspace.LooseStranger.standing();
            stranger.setHealth(1);
            stranger.invulnerableTime = 0;
            stranger.hurt(player.damageSources().playerAttack(player), 10000);
            return StrangerFight.falling();
        });
        serverUntil(60, "the egg's beaten goes, and counts for nothing", player ->
                com.omori.omorimod.headspace.LooseStranger.standing() == null && !StrangerFight.beaten(player) && StrangerFight.bar() == null);
        // To its fight from the start: there, on the stage.
        serverCheck(1, "(beaten on the stage, say)", player -> {
            player.setData(ModAttachments.STRANGER_BEATEN, true);
            return true;
        });
        commands(1, "blackspace @s stranger");
        serverUntil(100, "/blackspace @s stranger: on the stage with STRANGER, not beaten, to fight it", player -> {
            var stranger = ChurchStranger.standing();
            return com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ())
                    == com.omori.omorimod.headspace.Headspace.RECITAL_STAGE && stranger != null && !StrangerFight.beaten(player)
                    && ChurchStranger.done(player);
        });
        serverCheck(1, "(still; whole)", player -> {
            StrangerFight.stillForTests = true;
            return true;
        });
        serverUntil(80, "...and it fights, whole", player -> {
            var stranger = ChurchStranger.standing();
            return stranger != null && stranger.fights() && stranger.getHealth() == 999;
        });
        serverCheck(1, "(hurt)", player -> {
            ChurchStranger.standing().setHealth(500);
            player.setData(ModAttachments.STRANGER_BEATEN, true);
            return true;
        });
        commands(1, "blackspace @s reset");
        serverCheck(5, "/blackspace @s reset: the zone too, to happen and be fought again, STRANGER whole", player -> {
            var stranger = ChurchStranger.standing();
            return !ChurchStranger.done(player) && !StrangerFight.beaten(player)
                    && (stranger == null || stranger.getHealth() == 999);
        });
        commands(1, "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0",
                "execute in minecraft:overworld run fill 1006 -60 994 1014 -59 1006 minecraft:air");
        step(1, () -> {
            com.omori.omorimod.stranger.StrangerDuel.chanceForTests = -1;
            StrangerFight.stillForTests = false;
        });
    }

    /** Its GLADIUS and its ROSE (the user, 2026-12-27), in the middle of its fight. */
    /**
     * The user's (2026-12-27): its parry of a hit; OMORI's right click against its attack; its JUICE gone (its cacti last, on
     * its knees, its HERBAL REMEDY); the clash from a blow at it there, won and lost.
     */
    private static void strangersDuel(Minecraft mc) {
        Vec3[] from = new Vec3[1];
        int[] count = new int[8];
        float[] held = new float[2];
        serverCheck(20, "(whole; OMORI before it)", player -> {
            com.omori.omorimod.stranger.StrangerDuel.chanceForTests = 1;
            StrangerFight.duel().parriedForTests(0);
            facing(player, 2.2);
            return true;
        });
        // (In a battle whose time is nearly out: the attack, parried and harmless, starts it anew. And the user's "que
        // stranger cada vez que parrea a omori pierda 5 de juice".)
        serverCheck(20, "OMORI's hit on it is parried: nothing taken", player -> {
            var stranger = ChurchStranger.standing();
            count[0] = StrangerFight.duel().parries();
            count[2] = JuiceUtil.get(stranger).current();
            from[0] = player.position();
            stranger.invulnerableTime = 0;
            com.omori.omorimod.battle.OmoriBattle.setEnergyForTests(player, 3);
            com.omori.omorimod.battle.OmoriBattle.agoForTests(player, com.omori.omorimod.battle.OmoriBattle.COMBAT_TIMEOUT_TICKS - 10);
            player.attack(stranger);
            return stranger.getHealth() == 999 && StrangerFight.duel().parries() == count[0] + 1;
        });
        step(3, () -> {
            check("...seen: the shears up into it", "parry".equals(com.omori.omorimod.client.StrangerDuelClient.overForTests(strangerId(mc))));
            screenshot("omoritest_duel_parry.png");
        });
        serverCheck(1, "...its parry takes 5 of STRANGER's JUICE", player -> JuiceUtil.get(ChurchStranger.standing()).current() == count[2] - 5);
        serverCheck(8, "...and OMORI pushed off a little", player -> player.position().distanceTo(from[0]) > 0.2);
        serverCheck(20, "...OMORI's attack at it kept the battle on, its ENERGY with it", player ->
                com.omori.omorimod.battle.OmoriBattle.get(player).inCombat() && com.omori.omorimod.battle.OmoriBattle.energy(player) >= 3);
        // The user's (2026-12-29): "que los golpes basicos de omori ignoren defensa pero hagan solo un 20% de su daño en
        // vez de 3 fijo a stranger". (Its parry off; OMORI's blow uncharged, weak; again if it misses.)
        float[] in = new float[1], gets = new float[1];
        step(1, () -> net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, false,
                net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent.class, event -> {
                    if (event.getEntity() instanceof com.omori.omorimod.headspace.StrangerPlayer) {
                        in[0] = event.getAmount();
                    }
                }));
        serverCheck(20, "OMORI's hit, uncharged: a fifth of it gets to its HEART, its DEFENSE aside", player -> {
            com.omori.omorimod.stranger.StrangerDuel.chanceForTests = 0;
            var stranger = ChurchStranger.standing();
            for (int i = 0; i < 30 && gets[0] == 0; i++) {
                stranger.invulnerableTime = 0;
                player.resetAttackStrengthTicker();
                float before = stranger.getHealth();
                player.attack(stranger);
                gets[0] = before - stranger.getHealth();
            }
            float want = (float) (in[0] * 0.2F * com.omori.omorimod.stats.EmotionEffects.damageTaken(
                    com.omori.omorimod.emotion.EmotionUtil.get(stranger)));
            LOGGER.info("[OMORITEST] OMORI's uncharged hit of {} takes {} of STRANGER's HEART (want {}, armor {})", in[0], gets[0], want,
                    stranger.getArmorValue());
            stranger.setHealth(999);
            com.omori.omorimod.stranger.StrangerDuel.chanceForTests = 1;
            return gets[0] > 0 && Math.abs(gets[0] - want) < 0.05F;
        });
        // Its attack, seen coming: OMORI's right click turns it aside.
        serverCheck(20, "(OMORI before it again)", player -> {
            com.omori.omorimod.stranger.StrangerDuel.chanceForTests = 0;
            facing(player, 2.2);
            return true;
        });
        serverCheck(10, "(its attack at OMORI, the battle's time nearly out)", player -> {
            count[1] = StrangerFight.duel().turns();
            count[2] = JuiceUtil.get(ChurchStranger.standing()).current();
            com.omori.omorimod.battle.OmoriBattle.setEnergyForTests(player, 3);
            com.omori.omorimod.battle.OmoriBattle.agoForTests(player, com.omori.omorimod.battle.OmoriBattle.COMBAT_TIMEOUT_TICKS - 10);
            return StrangerFight.strikeForTests(player);
        });
        step(6, () -> {
            check("...its right click's mark shown, STRANGER at its attack",
                    com.omori.omorimod.client.StrangerDuelClient.promptForTests() && "attack".equals(move(mc)));
            screenshot("omoritest_duel_prompt.png");
        });
        // (A right click of the mouse, as the game posts it.)
        step(2, () -> net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.client.event.InputEvent.MouseButton.Pre(
                org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_RIGHT, org.lwjgl.glfw.GLFW.GLFW_PRESS, 0)));
        // (Its parry is over in 9 ticks: seen as it begins.)
        until(20, "(its knife up)", () -> "parry".equals(com.omori.omorimod.client.StrangerDuelClient.moveForTests(mc.player.getId())));
        step(1, () -> {
            check("...STRANGER thrown off it, OMORI's knife up", "stagger".equals(move(mc)));
            screenshot("omoritest_duel_turned.png");
        });
        serverCheck(1, "its right click in time: the attack turned aside", player -> StrangerFight.duel().turns() == count[1] + 1);
        serverCheck(1, "...at 5 of STRANGER's JUICE", player -> JuiceUtil.get(ChurchStranger.standing()).current() == count[2] - 5
                && StrangerFight.duel().parried() == 1);
        serverCheck(30, "...and no harm done", player -> player.getHealth() == player.getMaxHealth()
                && StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.NONE);
        step(1, () -> check("...its parry done, OMORI no longer in it",
                com.omori.omorimod.client.StrangerDuelClient.moveForTests(mc.player.getId()).isEmpty()));
        serverCheck(1, "...OMORI's parry kept the battle on", player -> com.omori.omorimod.battle.OmoriBattle.get(player).inCombat());
        step(1, () -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
        serverCheck(10, "(its attack again)", player -> StrangerFight.strikeForTests(player));
        step(9, () -> com.omori.omorimod.client.StrangerDuelClient.rightClickForTests());
        step(4, () -> screenshot("omoritest_duel_turned_3p.png"));
        step(30, () -> {
            check("...seen from behind: its parry over, OMORI as it was",
                    com.omori.omorimod.client.StrangerDuelClient.moveForTests(mc.player.getId()).isEmpty());
            screenshot("omoritest_duel_after_parry_3p.png");
        });
        step(2, () -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
        // The more of them, the faster it comes and the narrower the click's moment.
        serverCheck(1, "(as after ten parries; OMORI whole)", player -> {
            StrangerFight.duel().parriedForTests(10);
            facing(player, 2.2);
            return true;
        });
        serverCheck(20, "(its attack, faster)", player -> StrangerFight.strikeForTests(player));
        serverCheck(1, "after more parries it comes faster: 11 ticks, the click's moment its last 6", player ->
                StrangerFight.duel().windUpForTests() == 11 && com.omori.omorimod.stranger.StrangerDuel.window(10) == 6);
        until(10, "(its mark shown)", () -> com.omori.omorimod.client.StrangerDuelClient.promptForTests()
                && com.omori.omorimod.client.StrangerDuelClient.opensInForTests() > 0);
        step(1, () -> {
            com.omori.omorimod.client.StrangerDuelClient.rightClickForTests();
            check("its right click before the moment: too soon, said", com.omori.omorimod.client.StrangerDuelClient.earlyForTests());
        });
        step(1, () -> screenshot("omoritest_duel_early.png"));
        step(1, () -> com.omori.omorimod.client.StrangerDuelClient.rightClickForTests());
        serverCheck(20, "...and that attack lands", player -> player.getHealth() < player.getMaxHealth());
        serverCheck(20, "(its attack again, faster; OMORI whole)", player -> {
            facing(player, 2.2);
            count[1] = StrangerFight.duel().turns();
            count[2] = JuiceUtil.get(ChurchStranger.standing()).current();
            return StrangerFight.strikeForTests(player);
        });
        until(10, "(its mark shown, not open yet)", () -> com.omori.omorimod.client.StrangerDuelClient.promptForTests()
                && com.omori.omorimod.client.StrangerDuelClient.opensInForTests() > 0);
        step(2, () -> screenshot("omoritest_duel_prompt_narrow.png"));
        until(10, "(its moment)", () -> com.omori.omorimod.client.StrangerDuelClient.opensInForTests() <= 0);
        step(1, () -> {
            screenshot("omoritest_duel_prompt_open.png");
            com.omori.omorimod.client.StrangerDuelClient.rightClickForTests();
        });
        serverCheck(8, "its right click in the narrow moment turns it aside, 5 JUICE more", player ->
                StrangerFight.duel().turns() == count[1] + 1 && player.getHealth() == player.getMaxHealth()
                        && JuiceUtil.get(ChurchStranger.standing()).current() == count[2] - 5);
        // Its attack as seen from its side: the shears' hand alone. (A camera of its own: STRANGER faces whom it strikes.)
        int[] eye = new int[1];
        serverCheck(30, "(as at first; a camera beside the two)", player -> {
            StrangerFight.duel().parriedForTests(0);
            var stranger = ChurchStranger.standing();
            Vec3 middle = StrangerFight.stage().getCenter();
            stranger.moveTo(middle.x, StrangerFight.stage().minY, middle.z, stranger.getYRot(), 0);
            facing(player, 2.2);
            Vec3 way = towardMiddle(stranger.position()), left = new Vec3(way.z, 0, -way.x);
            Vec3 between = stranger.position().add(way.scale(1.0));
            Vec3 at = between.add(left.scale(2.9)).add(0, 1.3, 0);
            var camera = net.minecraft.world.entity.EntityType.ITEM_DISPLAY.create(player.serverLevel());
            camera.moveTo(at.x, at.y, at.z, yawTo(between.subtract(at)), 6);
            player.serverLevel().addFreshEntity(camera);
            eye[0] = camera.getId();
            return true;
        });
        until(20, "(the camera there)", () -> mc.level.getEntity(eye[0]) != null);
        step(1, () -> {
            mc.options.hideGui = true;
            mc.setCameraEntity(mc.level.getEntity(eye[0]));
        });
        serverCheck(10, "(its attack)", player -> StrangerFight.strikeForTests(player));
        until(10, "(its attack seen)", () -> "attack".equals(move(mc)));
        step(6, () -> screenshot("omoritest_duel_attack_1.png"));
        step(4, () -> screenshot("omoritest_duel_attack_2.png"));
        step(3, () -> screenshot("omoritest_duel_attack_3.png"));
        step(2, () -> screenshot("omoritest_duel_attack_4.png"));
        step(3, () -> screenshot("omoritest_duel_attack_5.png"));
        // ...from above: the shears' sweep.
        serverCheck(30, "(a camera above them)", player -> {
            var camera = player.serverLevel().getEntity(eye[0]);
            camera.discard();
            facing(player, 2.2);
            var stranger = ChurchStranger.standing();
            Vec3 way = towardMiddle(stranger.position()), at = stranger.position().add(way.scale(0.8)).add(0, 4.2, 0);
            var above = net.minecraft.world.entity.EntityType.ITEM_DISPLAY.create(player.serverLevel());
            above.moveTo(at.x, at.y, at.z, yawTo(way), 90);
            player.serverLevel().addFreshEntity(above);
            eye[0] = above.getId();
            return true;
        });
        until(20, "(the camera there)", () -> mc.level.getEntity(eye[0]) != null);
        step(1, () -> mc.setCameraEntity(mc.level.getEntity(eye[0])));
        serverCheck(10, "(its attack)", player -> StrangerFight.strikeForTests(player));
        until(10, "(its attack seen)", () -> "attack".equals(move(mc)));
        step(6, () -> screenshot("omoritest_duel_attack_above_1.png"));
        step(5, () -> screenshot("omoritest_duel_attack_above_2.png"));
        step(3, () -> screenshot("omoritest_duel_attack_above_3.png"));
        // ...and as OMORI sees it.
        step(20, () -> mc.setCameraEntity(mc.player));
        serverCheck(10, "(its attack at OMORI again; whole)", player -> {
            var camera = player.serverLevel().getEntity(eye[0]);
            if (camera != null) {
                camera.discard();
            }
            facing(player, 2.2);
            return true;
        });
        serverCheck(20, "(its attack)", player -> StrangerFight.strikeForTests(player));
        until(10, "(its attack seen)", () -> "attack".equals(move(mc)));
        step(6, () -> screenshot("omoritest_duel_attack_eyes_1.png"));
        step(5, () -> screenshot("omoritest_duel_attack_eyes_2.png"));
        step(3, () -> screenshot("omoritest_duel_attack_eyes_3.png"));
        step(20, () -> mc.options.hideGui = false);
        serverCheck(1, "(OMORI whole again)", player -> {
            facing(player, 2.2);
            return true;
        });
        // Its JUICE for one skill more: its cacti, and its knees give way.
        int[][] calls = new int[1][];
        serverCheck(1, "(its JUICE down to one skill; OMORI away, unhurtable)", player -> {
            player.getAbilities().invulnerable = true;
            player.onUpdateAbilities();
            facing(player, 5);
            StrangerFight.juiceForTests(com.omori.omorimod.stranger.StrangerDuel.COST);
            calls[0] = StrangerFight.callsForTests();
            StrangerFight.stillForTests = false;
            return true;
        });
        serverUntil(200, "its last JUICE its cacti: all gone, its knees give way", player -> {
            var act = StrangerFight.duel().act();
            int[] now = StrangerFight.callsForTests();
            return now[1] == calls[0][1] + 1 && now[0] == calls[0][0] && JuiceUtil.get(ChurchStranger.standing()).current() == 0
                    && (act == com.omori.omorimod.stranger.StrangerDuel.Act.GIVE || act == com.omori.omorimod.stranger.StrangerDuel.Act.FALL
                    || act == com.omori.omorimod.stranger.StrangerDuel.Act.TIRED);
        });
        serverUntil(60, "...down, tired", player -> {
            StrangerFight.stillForTests = true;
            return StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.TIRED;
        });
        commands(1, "gamemode creative");
        step(1, () -> mc.options.hideGui = true);
        serverCheck(1, "(seen from over its cacti)", player -> {
            viewOf(player, 1.6, 1.4, 2.6, 56);
            return true;
        });
        step(20, () -> {
            check("...seen tired on its knees", "tired".equals(move(mc)));
            screenshot("omoritest_duel_tired.png");
        });
        // (Its cacti out of the way of what follows, for the camera.)
        serverCheck(1, "(its cacti away; closer)", player -> {
            StrangerFight.cacti().clear();
            viewOf(player, 1.7, 0.8, 0.1, 18);
            return true;
        });
        serverUntil(200, "after 7 seconds, its HERBAL REMEDY", player ->
                StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.HERBAL);
        step(12, () -> {
            check("...seen eating its leaf (" + com.omori.omorimod.client.SkillAnimations.shownForTests() + ")", "remedy".equals(move(mc))
                    && com.omori.omorimod.client.SkillAnimations.shownForTests().stream().anyMatch(a -> a.startsWith("herbal_remedy")));
            screenshot("omoritest_duel_remedy.png");
        });
        step(17, () -> screenshot("omoritest_duel_remedy_hearts.png"));
        serverUntil(60, "...its JUICE all back, on its feet", player -> StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.NONE
                && JuiceUtil.get(ChurchStranger.standing()).current() == com.omori.omorimod.stranger.StrangerConfig.juice()
                && JuiceUtil.get(ChurchStranger.standing()).max() == 999);
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival");
        // Down again: OMORI's knife at it starts the clash. Won.
        serverCheck(20, "(its knees again; OMORI before it)", player -> {
            player.getAbilities().invulnerable = false;
            player.onUpdateAbilities();
            StrangerFight.cacti().clear();
            facing(player, 2);
            StrangerFight.exhaustForTests();
            return true;
        });
        serverUntil(60, "(down)", player -> StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.TIRED);
        serverCheck(10, "OMORI's knife at it there: a clash of knife and shears", player -> {
            var stranger = ChurchStranger.standing();
            stranger.invulnerableTime = 0;
            player.attack(stranger);
            held[0] = stranger.getHealth();
            count[2] = com.omori.omorimod.client.StrangerDuelClient.dustForTests();
            return held[0] == 999 && StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.CLASH;
        });
        step(8, () -> {
            check("...its screen, OMORI's keys held, the camera beside them", com.omori.omorimod.client.StrangerDuelClient.clashScreenForTests()
                    && com.omori.omorimod.client.StrangerDuelClient.lockedForTests() && com.omori.omorimod.client.StrangerDuelClient.chasingForTests());
            check("...braced against each other", "braced".equals(move(mc))
                    && "pushing".equals(com.omori.omorimod.client.StrangerDuelClient.moveForTests(mc.player.getId())));
            screenshot("omoritest_duel_clash.png");
        });
        step(1, () -> com.omori.omorimod.client.StrangerDuelClient.pressForTests(org.lwjgl.glfw.GLFW.GLFW_KEY_D));
        serverCheck(2, "a key out of order takes from OMORI's share", player -> StrangerFight.duel().score() < 0.5F);
        step(1, () -> screenshot("omoritest_duel_clash_wrong.png"));
        // (Ten keys a second: at the difficulty it has, slower than about eight loses it. Counted on its own from the first:
        // the server's word of the next one may be a tick behind.)
        int[] own = {-1};
        until(300, "the keys in order, again and again: OMORI takes the clash", () -> {
            if (!com.omori.omorimod.client.StrangerDuelClient.clashScreenForTests()) {
                return true;
            }
            if (++count[3] % 2 == 0) {
                if (own[0] < 0) {
                    own[0] = com.omori.omorimod.client.StrangerDuelClient.nextKeyForTests();
                }
                com.omori.omorimod.client.StrangerDuelClient.pressForTests(clashKey(own[0]));
                own[0] = (own[0] + 1) % 3;
            }
            if (count[3] == 16) {
                screenshot("omoritest_duel_clash_winning.png");
            }
            return false;
        });
        serverCheck(1, "...won", player -> StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.WIN);
        step(5, () -> screenshot("omoritest_duel_shove.png"));
        step(11, () -> screenshot("omoritest_duel_slash.png"));
        serverCheck(1, "...OMORI's knife across it: 50 to 75 through its DEFENSE", player -> {
            float took = held[0] - ChurchStranger.standing().getHealth();
            LOGGER.info("[OMORITEST] OMORI's slash out of the clash takes {}", took);
            return took >= 50 && took <= 75 && Math.abs(took - StrangerFight.duel().slashed()) < 0.5F;
        });
        step(5, () -> screenshot("omoritest_duel_thrown.png"));
        step(17, () -> screenshot("omoritest_duel_win_remedy.png"));
        serverCheck(1, "...thrown far off; at its HERBAL REMEDY a hit reaches it, and it has no parry", player -> {
            var stranger = ChurchStranger.standing();
            Vec3 away = player.position().subtract(stranger.position()).multiply(1, 0, 1);
            double far = away.length();
            Vec3 at = stranger.position().add(away.normalize().scale(1.9));
            player.connection.teleport(at.x, stranger.getY(), at.z, yawTo(away.scale(-1)), 8);
            // (Its parry sure, were it there.)
            com.omori.omorimod.stranger.StrangerDuel.chanceForTests = 1;
            float was = stranger.getHealth();
            stranger.invulnerableTime = 0;
            KnifeTests.fullSwing(player);
            player.attack(stranger);
            com.omori.omorimod.stranger.StrangerDuel.chanceForTests = 0;
            LOGGER.info("[OMORITEST] STRANGER thrown {} blocks from OMORI; a knife at its remedy takes {}", far, was - stranger.getHealth());
            return far > 6 && stranger.getHealth() < was && StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.WIN;
        });

        serverUntil(80, "...it takes its HERBAL REMEDY and gets up, its JUICE back", player ->
                StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.NONE
                        && JuiceUtil.get(ChurchStranger.standing()).current() == 999);
        step(2, () -> check("...OMORI its own again, dust from the boards (" + (com.omori.omorimod.client.StrangerDuelClient.dustForTests() - count[2]) + ")",
                !com.omori.omorimod.client.StrangerDuelClient.lockedForTests() && !com.omori.omorimod.client.StrangerDuelClient.chasingForTests()
                        && com.omori.omorimod.client.StrangerDuelClient.dustForTests() > count[2]));
        // Again. Lost.
        serverCheck(20, "(its knees again; OMORI before it, whole)", player -> {
            facing(player, 2);
            StrangerFight.exhaustForTests();
            return true;
        });
        serverUntil(60, "(down)", player -> StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.TIRED);
        serverCheck(10, "(a clash again)", player -> {
            var stranger = ChurchStranger.standing();
            stranger.invulnerableTime = 0;
            player.attack(stranger);
            count[4] = com.omori.omorimod.client.StrangerDuelClient.dustForTests();
            return StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.CLASH;
        });
        until(60, "(keys out of order)", () -> {
            if (++count[5] % 3 == 0) {
                com.omori.omorimod.client.StrangerDuelClient.pressForTests(
                        clashKey((com.omori.omorimod.client.StrangerDuelClient.nextKeyForTests() + 1) % 3));
            }
            return count[5] >= 15;
        });
        step(20, () -> screenshot("omoritest_duel_clash_losing.png"));
        int[] turned = new int[1];
        serverUntil(200, "its push takes it: the clash lost", player -> {
            held[1] = player.getHealth();
            turned[0] = com.omori.omorimod.client.StrangerDuelClient.turnedForTests();
            return StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.LOSE;
        });
        step(8, () -> {
            check("...its shears along its arm, into OMORI", com.omori.omorimod.client.StrangerDuelClient.turnedForTests() > turned[0]);
            screenshot("omoritest_duel_stab.png");
        });
        step(1, () -> {
            if (!hidingSelf) {
                hidingSelf = true;
                net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.client.event.RenderPlayerEvent.Pre.class,
                        event -> {
                            if (hideSelf && event.getEntity() == mc.player) {
                                event.setCanceled(true);
                            }
                        });
            }
            hideSelf = true;
        });
        step(1, () -> screenshot("omoritest_duel_stab_alone.png"));
        step(1, () -> hideSelf = false);
        serverCheck(2, "...stabbed: 40% of its HEART", player -> {
            float lost = held[1] - player.getHealth();
            LOGGER.info("[OMORITEST] STRANGER's stab out of the clash takes {} of {}", lost, player.getMaxHealth());
            return lost > 0.38F * player.getMaxHealth() && lost < 0.43F * player.getMaxHealth();
        });
        step(9, () -> screenshot("omoritest_duel_kick.png"));
        step(7, () -> screenshot("omoritest_duel_kicked.png"));
        serverUntil(80, "...STRANGER takes its HERBAL REMEDY, its JUICE back", player ->
                StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.NONE
                        && JuiceUtil.get(ChurchStranger.standing()).current() == 999);
        step(2, () -> check("...OMORI its own again, dust from the boards (" + (com.omori.omorimod.client.StrangerDuelClient.dustForTests() - count[4]) + ")",
                !com.omori.omorimod.client.StrangerDuelClient.lockedForTests() && !com.omori.omorimod.client.StrangerDuelClient.chasingForTests()
                        && com.omori.omorimod.client.StrangerDuelClient.dustForTests() > count[4]));
        serverCheck(1, "(whole again)", player -> {
            player.removeAllEffects();
            player.setHealth(player.getMaxHealth());
            ChurchStranger.standing().setHealth(999);
            return true;
        });
    }

    /** OMORI (level 45) on the church's stage, STRANGER there and fighting, standing still ({@code stillForTests}). */
    private static void onItsStage() {
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "vastforest church reset",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        step(1, () -> {
            StrangerFight.holdForTests = true;
            StrangerFight.stillForTests = false;
            // (Its parry off: every hit below lands. Its own part further down.)
            com.omori.omorimod.stranger.StrangerDuel.chanceForTests = 0;
            // (And no tendril after its cuts in its second phase: its own part.)
            com.omori.omorimod.stranger.StrangerDuel.lashForTests = 0;
            // (And its cocoon: its own part.)
            com.omori.omorimod.stranger.StrangerCocoon.offForTests = true;
        });
        commands(20, "blackspace @s sequence 19");
        serverCheck(40, "(in SNOWY HILL, an OMORI of level 45)", player -> {
            com.omori.omorimod.exp.OmoriExp.setLevelAndSync(player, 45);
            return com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 455;
        });
        commands(5, "difficulty normal", "omoriknife set shiny_knife", "charm @s equip none", "emotion @s neutral", "effect clear @s");
        serverCheck(1, "(its scene seen already: on the church's landing)", player -> {
            player.setData(ModAttachments.CHURCH_STRANGER, true);
            com.omori.omorimod.headspace.Headspace.ensure(player.serverLevel(), 456);
            var at = com.omori.omorimod.headspace.HsWorld.placement(456);
            player.connection.teleport(at.blockX(10) + 1, floorY(456, 10, 18), at.blockZ(18) + 1, 180, 0);
            return true;
        });
        serverUntil(100, "on the landing with STRANGER not beaten: straight to the stage again, STRANGER there, not fighting", player -> {
            var stranger = ChurchStranger.standing();
            return com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ())
                    == com.omori.omorimod.headspace.Headspace.RECITAL_STAGE && stranger != null && !stranger.fights() && StrangerFight.bar() == null;
        });
        serverCheck(20, "...before it fights, nothing hurts it", player -> {
            var stranger = ChurchStranger.standing();
            float was = stranger.getHealth();
            player.attack(stranger);
            return stranger.getHealth() == was;
        });
        step(1, () -> {
            StrangerFight.stillForTests = true;
            StrangerFight.holdForTests = false;
        });
        serverUntil(80, "a moment later it fights: 999 HEART, a level 45 OMORI's DEFENSE as STRESSED OUT has it, the red bar", player -> {
            var stranger = ChurchStranger.standing();
            return stranger != null && stranger.fights() && stranger.getMaxHealth() == 999 && stranger.getHealth() == 999
                    && Math.abs(com.omori.omorimod.stats.OmoriArmor.uncappedArmor(stranger) - StrangerFight.defense()) < 0.01
                    && StrangerFight.bar() != null && StrangerFight.bar().getPlayers().contains(player);
        });
    }

    /**
     * Its TULIPS (the user, 2026-12-28), a part of its own (-Psections=church_stranger_tulips): rows marked red and bursting
     * out one after another from one edge of the stage to the other, struck by coming up under, gone over above; and out of
     * its egg, across the ground.
     */
    private static void strangersTulips(Minecraft mc) {
        section("church_stranger_tulips");
        onItsStage();
        com.omori.omorimod.stranger.Tulips.Cast[] sent = new com.omori.omorimod.stranger.Tulips.Cast[1];
        int[] juice = new int[1];
        serverCheck(20, "(STRANGER amid the stage, OMORI before it: its tulips)", player -> {
            player.setHealth(player.getMaxHealth());
            player.removeAllEffects();
            var stranger = ChurchStranger.standing();
            AABB stage = StrangerFight.stage();
            stranger.moveTo(stage.getCenter().x, stage.minY, stage.getCenter().z, 180, 0);
            stranger.setHealth(999);
            player.connection.teleport(stage.getCenter().x, stage.minY, stage.getCenter().z - 6, 0, 12);
            StrangerFight.tulipsForTests();
            juice[0] = JuiceUtil.get(stranger).current();

            StrangerFight.stillForTests = false;
            return true;
        });
        serverCheck(2, "STRANGER sends its tulips: rows from one edge of the stage to the other, each across all of it", player -> {
            StrangerFight.stillForTests = true;
            var cast = StrangerFight.tulips().last();
            sent[0] = cast;
            if (cast == null) {
                return false;
            }
            AABB stage = StrangerFight.stage();
            Vec3 way = cast.way();
            boolean alongX = Math.abs(way.x) > 0.5;
            double sign = alongX ? way.x : way.z;
            double from = sign > 0 ? (alongX ? stage.minX : stage.minZ) : (alongX ? stage.maxX : stage.maxZ);
            double length = alongX ? stage.getXsize() : stage.getZsize(), width = alongX ? stage.getZsize() : stage.getXsize();
            double last = -1, narrowest = width;
            boolean onward = true, on = true;
            double[] first = new double[2];
            for (int k = 0; k < cast.rows().size(); k++) {
                var row = cast.rows().get(k);
                double along = row.tulips().stream().mapToDouble(t -> sign * ((alongX ? t.x : t.z) - from)).average().orElse(-9);
                var across = row.tulips().stream().mapToDouble(t -> alongX ? t.z : t.x).summaryStatistics();
                narrowest = Math.min(narrowest, across.getMax() - across.getMin());
                onward &= along > last + 1.0;
                on &= row.tulips().stream().allMatch(t -> Math.abs(t.y - stage.minY) < 0.01 && stage.inflate(0, 1, 0).contains(t));
                first[k == 0 ? 0 : 1] = along;
                last = along;
            }
            LOGGER.info("[OMORITEST] {} rows going {}, the first {} from its edge, the last {} of {}; each at least {} of {} across",
                    cast.rows().size(), way, first[0], first[1], length, narrowest, width);
            return cast.rows().size() >= 10 && onward && on && narrowest > width - 2 && first[0] < 1.2 && first[1] > length - 1.2
                    && JuiceUtil.get(ChurchStranger.standing()).current() == juice[0] - com.omori.omorimod.stranger.StrangerDuel.COST;
        });
        step(1, () -> check("...seen: its first row marked, none out yet (" + com.omori.omorimod.client.stranger.TulipsRenderer.markedForTests()
                + " marks)", com.omori.omorimod.client.stranger.TulipsRenderer.shownForTests() == 1
                && com.omori.omorimod.client.stranger.TulipsRenderer.markedForTests() >= 20
                && com.omori.omorimod.client.stranger.TulipsRenderer.outForTests() == 0));
        until(20, "...its hand swept the way they go", () -> com.omori.omorimod.client.StrangerSweepPose.sweptForTests() > 0.8F);
        step(1, () -> screenshot("omoritest_tulips_marks.png"));
        // Under OMORI as it comes up: struck once, after its DEFENSE.
        serverCheck(1, "(OMORI where its sixth row comes up)", player -> {
            var row = sent[0].rows().get(5);
            Vec3 spot = row.tulips().get(row.tulips().size() / 2);
            player.setHealth(player.getMaxHealth());
            player.invulnerableTime = 0;
            player.connection.teleport(spot.x, spot.y, spot.z, yawTo(sent[0].way().scale(-1)), 20);
            return true;
        });
        serverUntil(120, "the row bursts up under OMORI: struck once, after its DEFENSE", player -> {
            if (StrangerFight.tulips().age(player.serverLevel()) < sent[0].rows().get(5).at() + 5) {
                return false;
            }
            float lost = player.getMaxHealth() - player.getHealth(), one = StrangerFight.hitOn(player, StrangerFight.TULIPS);
            LOGGER.info("[OMORITEST] a row of tulips took {} of {} (one hit: {})", lost, player.getMaxHealth(), one);
            return lost > 0.6F * one && lost < 1.3F * one;
        });
        step(1, () -> screenshot("omoritest_tulips_under.png"));
        // Gone over above it: a block over where a later one comes up.
        BlockPos[] stood = new BlockPos[1];
        serverCheck(1, "(OMORI on a block over where its ninth row comes up)", player -> {
            var row = sent[0].rows().get(8);
            Vec3 spot = row.tulips().get(row.tulips().size() / 2);
            stood[0] = BlockPos.containing(spot.x, spot.y, spot.z);
            player.serverLevel().setBlockAndUpdate(stood[0], net.minecraft.world.level.block.Blocks.BARRIER.defaultBlockState());
            player.setHealth(player.getMaxHealth());
            player.invulnerableTime = 0;
            player.connection.teleport(spot.x, spot.y + 1, spot.z, yawTo(sent[0].way().scale(-1)), 40);
            return true;
        });
        serverUntil(80, "...it comes up and goes by under OMORI, unhurt", player -> {
            if (StrangerFight.tulips().age(player.serverLevel()) < sent[0].rows().get(8).at() + 10) {
                return false;
            }
            boolean unhurt = player.getHealth() >= player.getMaxHealth() - 0.01F;
            player.serverLevel().setBlockAndUpdate(stood[0], net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            return unhurt;
        });
        serverUntil(120, "...and after its last row, all gone", player -> !StrangerFight.tulips().any());
        step(5, () -> check("...seen no more", com.omori.omorimod.client.stranger.TulipsRenderer.shownForTests() == 0));
        // Its pictures: its sweep from beside it, then the rows from over the stage, a picture every 3 ticks.
        serverCheck(1, "(again, for the pictures)", player -> {
            player.setHealth(player.getMaxHealth());
            var stranger = ChurchStranger.standing();
            AABB stage = StrangerFight.stage();
            stranger.moveTo(stage.getCenter().x, stage.minY, stage.getCenter().z, 180, 0);
            player.connection.teleport(stage.getCenter().x, stage.minY, stage.getCenter().z - 6, 0, 12);
            StrangerFight.tulipsForTests();
            StrangerFight.stillForTests = false;
            return true;
        });
        serverCheck(2, "(seen from beside it)", player -> {
            StrangerFight.stillForTests = true;
            sent[0] = StrangerFight.tulips().last();
            var stranger = ChurchStranger.standing();
            Vec3 way = sent[0].way(), side = new Vec3(-way.z, 0, way.x);
            Vec3 at = stranger.position().add(side.scale(3.4)).add(way.scale(0.6));
            player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            flies(player, at.x, at.y + 0.2, at.z, yawTo(side.scale(-1)), 16);
            return true;
        });
        step(1, () -> mc.options.hideGui = true);
        step(3, () -> screenshot("omoritest_tulips_sweep_back.png"));
        step(5, () -> screenshot("omoritest_tulips_sweep.png"));
        serverCheck(1, "(seen from over the stage, their rows going past)", player -> {
            Vec3 way = sent[0].way(), side = new Vec3(-way.z, 0, way.x);
            Vec3 middle = StrangerFight.stage().getCenter();
            Vec3 at = middle.add(side.scale(9)).add(way.scale(-3));
            flies(player, at.x, StrangerFight.stage().minY + 9, at.z, yawTo(side.scale(-1).add(way.scale(0.3))), 42);
            return true;
        });
        for (int i = 0; i < 56; i++) {
            int frame = i;
            step(3, () -> screenshot(String.format("omoritest_tulips_anim_%02d.png", frame)));
        }
        serverCheck(1, "(close to a row, from low)", player -> {
            StrangerFight.tulips().clear(player.serverLevel());
            var stranger = ChurchStranger.standing();
            AABB stage = StrangerFight.stage();
            stranger.moveTo(stage.getCenter().x, stage.minY, stage.getCenter().z, 180, 0);
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            player.getAbilities().invulnerable = true;
            player.onUpdateAbilities();
            player.connection.teleport(stage.getCenter().x, stage.minY, stage.getCenter().z - 6, 0, 12);
            StrangerFight.tulipsForTests();
            StrangerFight.stillForTests = false;
            return true;
        });
        serverCheck(2, "(beside its third row)", player -> {
            StrangerFight.stillForTests = true;
            sent[0] = StrangerFight.tulips().last();
            var row = sent[0].rows().get(2);
            Vec3 way = sent[0].way(), side = new Vec3(-way.z, 0, way.x);
            Vec3 middle = row.tulips().get(row.tulips().size() / 2);
            Vec3 at = middle.add(way.scale(-2.2)).add(side.scale(1.5));
            player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            flies(player, at.x, middle.y + 0.1, at.z, yawTo(way.scale(2.2).subtract(side.scale(1.5))), 22);
            return true;
        });
        step(48, () -> screenshot("omoritest_tulips_close.png"));
        step(3, () -> screenshot("omoritest_tulips_close_2.png"));
        serverCheck(1, "(away)", player -> {
            StrangerFight.tulips().clear(player.serverLevel());
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            player.getAbilities().invulnerable = false;
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
            return true;
        });
        step(1, () -> mc.options.hideGui = false);
        // Out of its egg: across the ground round it, past whom it is after, at the ground's height, steps and all.
        commands(1, "vastforest church reset", "blackspace @s reset", "gamemode survival", "time set day",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 -90 10",
                "execute in minecraft:overworld run fill 1006 -60 994 1014 -60 1006 minecraft:grass_block",
                "execute in minecraft:overworld run fill 1009 -59 996 1014 -59 1004 minecraft:dirt");
        serverUntil(120, "(its stage left: gone there)", player -> {
            StrangerFight.stillForTests = true;
            return ChurchStranger.standing() == null && com.omori.omorimod.headspace.LooseStranger.standing() == null;
        });
        serverCheck(1, "(its egg on the grass)", player -> {
            var egg = new ItemStack(ModItems.STRANGER_SPAWN_EGG.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, egg);
            var hit = new BlockHitResult(new Vec3(1003.5, -60, 1000.5), Direction.UP, new BlockPos(1003, -61, 1000), false);
            var result = player.gameMode.useItemOn(player, player.serverLevel(), egg, InteractionHand.MAIN_HAND, hit);
            return result.consumesAction() && com.omori.omorimod.headspace.LooseStranger.standing() != null;
        });
        serverUntil(80, "...it fights", player -> com.omori.omorimod.headspace.LooseStranger.standing() != null
                && com.omori.omorimod.headspace.LooseStranger.standing().fights());
        serverCheck(20, "(OMORI up the steps; its tulips)", player -> {
            player.getAbilities().invulnerable = true;
            player.onUpdateAbilities();
            var stranger = com.omori.omorimod.headspace.LooseStranger.standing();
            stranger.moveTo(1003.5, -60, 1000.5);
            player.connection.teleport(1010.5, -58, 1000.5, 90, 20);
            StrangerFight.tulipsForTests();
            StrangerFight.stillForTests = false;
            return true;
        });
        serverCheck(2, "out of the stage: its rows across the ground round it and past OMORI, up the steps too", player -> {
            StrangerFight.stillForTests = true;
            var cast = StrangerFight.tulips().last();
            sent[0] = cast;
            if (cast == null) {
                return false;
            }
            var all = cast.rows().stream().flatMap(r -> r.tulips().stream()).toList();
            long grounded = all.stream().filter(t -> Math.abs(com.omori.omorimod.stranger.StrangerArena.floor(player.serverLevel(),
                    t.x, t.z, t.y) - t.y) < 0.01).count();
            long up = all.stream().filter(t -> t.y > -59.5).count();
            boolean alongX = Math.abs(cast.way().x) > 0.5;
            var along = all.stream().mapToDouble(t -> alongX ? t.x - 1003.5 : t.z - 1000.5).summaryStatistics();
            LOGGER.info("[OMORITEST] {} tulips out of the stage, {} on the ground, {} up the steps, {} to {} along", all.size(), grounded, up,
                    along.getMin(), along.getMax());
            return all.size() > 200 && grounded == all.size() && up >= 5 && along.getMin() < -9 && along.getMax() > 9;
        });
        serverCheck(1, "(OMORI where its sixth row comes up, hurtable)", player -> {
            var row = sent[0].rows().get(5);
            Vec3 spot = row.tulips().get(row.tulips().size() / 2);
            player.getAbilities().invulnerable = false;
            player.onUpdateAbilities();
            player.setHealth(player.getMaxHealth());
            player.invulnerableTime = 0;
            player.connection.teleport(spot.x, spot.y, spot.z, yawTo(sent[0].way().scale(-1)), 25);
            return true;
        });
        serverUntil(120, "...struck by it out there too", player -> {
            if (StrangerFight.tulips().age(player.serverLevel()) < sent[0].rows().get(5).at() + 5) {
                return false;
            }
            float lost = player.getMaxHealth() - player.getHealth(), one = StrangerFight.hitOn(player, StrangerFight.TULIPS);
            return lost > 0.6F * one && lost < 1.3F * one;
        });
        step(1, () -> screenshot("omoritest_tulips_egg_under.png"));
        serverCheck(1, "(from over the ground, another call)", player -> {
            StrangerFight.tulips().clear(player.serverLevel());
            player.setHealth(player.getMaxHealth());
            player.getAbilities().invulnerable = true;
            player.onUpdateAbilities();
            player.connection.teleport(1006.5, -58, 1000.5, 90, 20);
            var stranger = com.omori.omorimod.headspace.LooseStranger.standing();
            stranger.moveTo(1003.5, -60, 1000.5);
            StrangerFight.tulipsForTests();
            StrangerFight.stillForTests = false;
            return true;
        });
        serverCheck(2, "(seen from high)", player -> {
            StrangerFight.stillForTests = true;
            player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            flies(player, 1003.5, -48, 984.5, 0, 38);
            return true;
        });
        step(1, () -> mc.options.hideGui = true);
        step(10, () -> screenshot("omoritest_tulips_egg_marks.png"));
        step(58, () -> screenshot("omoritest_tulips_egg.png"));
        // Its sweep, by day (the stage is too dark for it): from before it, to its side.
        serverCheck(20, "(its sweep, by day)", player -> {
            StrangerFight.tulips().clear(player.serverLevel());
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            player.getAbilities().flying = false;
            player.getAbilities().invulnerable = true;
            player.onUpdateAbilities();
            player.connection.teleport(1006.5, -58, 1000.5, 90, 20);
            com.omori.omorimod.headspace.LooseStranger.standing().moveTo(1003.5, -60, 1000.5);
            StrangerFight.tulipsForTests();
            StrangerFight.stillForTests = false;
            return true;
        });
        serverCheck(2, "(seen from before it)", player -> {
            StrangerFight.stillForTests = true;
            sent[0] = StrangerFight.tulips().last();
            var stranger = com.omori.omorimod.headspace.LooseStranger.standing();
            Vec3 way = sent[0].way(), side = new Vec3(-way.z, 0, way.x);
            Vec3 at = stranger.position().add(way.scale(2.3)).add(side.scale(1.7));
            player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            flies(player, at.x, at.y - 0.3, at.z, yawTo(stranger.position().subtract(at).multiply(1, 0, 1).normalize()), 14);
            mc.options.particles().set(net.minecraft.client.ParticleStatus.MINIMAL);
            return true;
        });
        for (int i = 0; i < 12; i++) {
            int frame = i;
            step(2, () -> screenshot(String.format("omoritest_tulips_pose_%02d.png", frame)));
        }
        step(1, () -> mc.options.particles().set(net.minecraft.client.ParticleStatus.ALL));
        serverCheck(20, "(its knees: beaten)", player -> {
            StrangerFight.tulips().clear(player.serverLevel());

            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            player.getAbilities().invulnerable = false;
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
            var stranger = com.omori.omorimod.headspace.LooseStranger.standing();
            stranger.setHealth(1);
            stranger.invulnerableTime = 0;
            stranger.hurt(player.damageSources().playerAttack(player), 10000);
            return StrangerFight.falling();
        });
        serverUntil(60, "the egg's beaten goes", player -> com.omori.omorimod.headspace.LooseStranger.standing() == null);
        step(1, () -> {
            mc.options.hideGui = false;
            com.omori.omorimod.stranger.StrangerDuel.chanceForTests = -1;
            StrangerFight.stillForTests = false;
            StrangerFight.holdForTests = false;
        });
        commands(1, "blackspace @s reset", "effect clear @s");
    }

    /**
     * Its second phase's skills (the user, 2026-12-28: its plants dried, harder and more disorderly), a part of its own
     * (-Psections=church_stranger_dry).
     */
    private static void strangersDry(Minecraft mc) {
        section("church_stranger_dry");
        onItsStage();
        serverCheck(20, "(its second phase at once: its head broken open, BASIL's SOMETHING round it)", player -> {
            player.setHealth(player.getMaxHealth());
            player.removeAllEffects();
            var stranger = ChurchStranger.standing();
            AABB stage = StrangerFight.stage();
            stranger.moveTo(stage.getCenter().x, stage.minY, stage.getCenter().z, 180, 0);
            player.connection.teleport(stage.getCenter().x, stage.minY, stage.getCenter().z - 6, 0, 10);
            StrangerFight.dryForTests();
            return StrangerFight.dry();
        });
        step(40, () -> check("...seen: dead leaves drifting about it ("
                + com.omori.omorimod.client.stranger.DryAirRenderer.drawnForTests() + ")",
                com.omori.omorimod.client.stranger.DryAirRenderer.drawnForTests() >= 30));
        step(1, () -> screenshot("omoritest_dry_phase.png"));

        // Its vines: more, in bursts, some out of the boards about OMORI; they snap off instead of drawing back.
        java.util.Set<WiltedVines.Vine> vines = new java.util.LinkedHashSet<>();
        serverCheck(1, "(OMORI hurtable, resistant; its dry vines)", player -> {
            player.setHealth(player.getMaxHealth());
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE,
                    600, 4, false, false));
            StrangerFight.callForTests();
            StrangerFight.stillForTests = false;
            return true;
        });
        java.util.List<Long> came = new java.util.ArrayList<>();
        serverUntil(500, "a burst of dry vines, " + WiltedVines.LEAST_DRY + " to " + WiltedVines.MOST_DRY, player -> {
            for (WiltedVines.Vine vine : StrangerFight.vines().liveForTests().keySet()) {
                if (vines.add(vine)) {
                    came.add(player.serverLevel().getGameTime());
                }
            }
            int[] shots = StrangerFight.shotsForTests();
            boolean done = shots[1] == 0 && shots[0] >= WiltedVines.LEAST_DRY && shots[0] <= WiltedVines.MOST_DRY;
            if (done) {
                StrangerFight.stillForTests = true;
            }
            return done;
        });
        serverCheck(1, "...all dry, some up out of the boards away from it", player -> {
            var stranger = ChurchStranger.standing();
            long rooted = vines.stream().filter(v -> v.from().y < stranger.getY() + 0.6
                    && v.from().subtract(stranger.position()).horizontalDistance() > 1.5).count();
            LOGGER.info("[OMORITEST] {} dry vines seen, {} from the boards", vines.size(), rooted);
            return vines.size() >= WiltedVines.LEAST_DRY && vines.stream().allMatch(WiltedVines.Vine::dry) && rooted >= 1;
        });
        // (The user's: they come out at half the pace.)
        serverCheck(1, "...one after another twice as far apart, each thread up twice as long", player -> {
            long least = Long.MAX_VALUE;
            for (int i = 1; i < came.size(); i++) {
                least = Math.min(least, came.get(i) - came.get(i - 1));
            }
            LOGGER.info("[OMORITEST] the dry vines come at least {} ticks apart, {} of them over {} ticks", least, came.size(),
                    came.get(came.size() - 1) - came.get(0));
            return least >= 2 && vines.stream().allMatch(v -> v.telegraph() == 22);
        });
        // (The user's: half as fast growing out, twice as long coming apart.)
        serverCheck(1, "...grown at half the speed they had, and twice as long coming apart", player -> vines.stream()
                .allMatch(v -> v.retract() == 16 && v.extend() == (int) Math.ceil(v.shape().length / 0.525)));
        float[] was = new float[2];
        serverCheck(20, "(a dry vine just over OMORI's head)", player -> {
            StrangerFight.vines().clear(player.serverLevel());
            player.removeAllEffects();
            player.setHealth(player.getMaxHealth());
            player.invulnerableTime = 0;
            was[0] = player.getHealth();
            was[1] = StrangerFight.hitOn(player, StrangerFight.VINE);
            Vec3 feet = player.position();
            StrangerFight.vines().cast(ChurchStranger.standing(), java.util.List.of(
                    new WiltedVines.Vine(feet.add(0, 4, -5), feet.add(0, 2.5, 0), 0, 3, true)));
            return true;
        });
        serverUntil(60, "...it snaps off there: splinters into OMORI, bleeding", player -> {
            float lost = was[0] - player.getHealth();
            return lost > 0.5F * was[1] && lost < was[1] && player.hasEffect(com.omori.omorimod.effect.ModEffects.BLEEDING);
        });
        step(2, () -> check("...seen breaking to pieces (" + com.omori.omorimod.client.stranger.VinesRenderer.snappedForTests() + ")",
                com.omori.omorimod.client.stranger.VinesRenderer.snappedForTests() > 0));
        // (Its pictures: a volley like its own, from over the stage, the camera in creative.)
        commands(1, "gamemode creative");
        step(1, () -> mc.options.hideGui = true);
        serverCheck(1, "(a dry volley, seen from its side)", player -> {
            player.removeAllEffects();
            StrangerFight.vines().clear(player.serverLevel());
            var stranger = ChurchStranger.standing();
            AABB stage = StrangerFight.stage();
            Vec3 mid = stranger.position().add(0, 0, -3);
            flies(player, mid.x + 8, stage.minY + 4.5, mid.z, 90, 28);
            return true;
        });
        serverCheck(15, "(its volley: at a few spots, as if OMORI moved)", player -> {
            var stranger = ChurchStranger.standing();
            var random = net.minecraft.util.RandomSource.create(11);
            java.util.List<WiltedVines.Vine> volley = new java.util.ArrayList<>();
            int delay = 0;
            for (int i = 0; i < 16; i++) {
                Vec3 feet = stranger.position().add((random.nextDouble() - 0.5) * 7, 0, -4 - random.nextDouble() * 3);
                var vine = WiltedVines.aimedDry(stranger.position(), feet, Vec3.ZERO, i % 2 == 1, i % 2 == 0,
                        StrangerFight.stage().minY, StrangerFight.arena(), random);
                volley.add(new WiltedVines.Vine(vine.from(), vine.to(), delay, vine.seed(), true));
                delay += i % 5 == 4 ? 10 : 2;
            }
            StrangerFight.vines().cast(stranger, volley);
            return true;
        });
        for (int i = 0; i < 38; i++) {
            int frame = i;
            step(3, () -> screenshot(String.format("omoritest_dry_vines_%02d.png", frame)));
        }

        // Its cacti: broken rings, over the stage, and right under OMORI; they burst.
        commands(1, "gamemode survival");
        step(1, () -> mc.options.hideGui = false);
        int[] bursts = new int[1];
        serverCheck(20, "(its dry cacti)", player -> {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
            StrangerFight.vines().clear(player.serverLevel());
            player.setHealth(player.getMaxHealth());
            player.removeAllEffects();
            var stranger = ChurchStranger.standing();
            AABB stage = StrangerFight.stage();
            stranger.moveTo(stage.getCenter().x, stage.minY, stage.getCenter().z, 180, 0);
            player.connection.teleport(stage.getCenter().x, stage.minY, stage.getCenter().z - 6, 0, 25);
            bursts[0] = com.omori.omorimod.client.stranger.CactusRenderer.burstsForTests();
            StrangerFight.cactiForTests();
            StrangerFight.stillForTests = false;
            return true;
        });
        serverCheck(3, "its dry cacti: broken rings, over the stage and right where OMORI stands", player -> {
            StrangerFight.stillForTests = true;
            var cacti = StrangerFight.cacti().cacti();
            long under = cacti.stream().filter(c -> c.distanceTo(player) < 2.3).count();
            LOGGER.info("[OMORITEST] {} dry cacti, {} by OMORI", cacti.size(), under);
            return cacti.size() >= 30 && under >= 2 && cacti.stream().allMatch(StrangerCactus::dry)
                    && cacti.stream().allMatch(c -> c.fuse() < Integer.MAX_VALUE);
        });
        step(10, () -> screenshot("omoritest_dry_cacti_marks.png"));
        serverUntil(150, "...about OMORI: struck", player -> player.getHealth() < player.getMaxHealth() - 1);
        until(200, "...and they burst, seen", () -> com.omori.omorimod.client.stranger.CactusRenderer.burstsForTests() > bursts[0]);
        StrangerCactus[] struck = new StrangerCactus[1];
        serverCheck(1, "(one far off, standing, not about to burst)", player -> {
            player.setHealth(player.getMaxHealth());
            struck[0] = StrangerFight.cacti().cacti().stream().filter(c -> !c.isRemoved() && c.stands() && c.fuse() - c.tickCount > 40)
                    .findFirst().orElse(null);
            return struck[0] != null;
        });
        serverCheck(1, "a blow half drawn lights its fuse: it will burst at once", player -> {
            player.resetAttackStrengthTicker();
            player.attack(struck[0]);
            return !struck[0].isRemoved() && struck[0].fuse() - struck[0].tickCount <= StrangerCactus.WARNS;
        });
        step(30, () -> {
        });
        // Fully charged: one not about to burst is only set off, the whole of its warning (the user, 2026-12-31: "solo se
        // rompan si ya estaban a punto de explotar no si aun no empezaron eso solo hara que comienzen la secuencia de
        // explosion"); one about to is cut down.
        StrangerCactus[] calm = new StrangerCactus[1];
        serverCheck(1, "a blow fully charged on one not about to burst does not break it: its warning begins, whole", player -> {
            calm[0] = StrangerFight.cacti().cacti().stream().filter(c -> !c.isRemoved() && c.stands() && c.fuse() - c.tickCount > 40)
                    .findFirst().orElse(null);
            if (calm[0] == null) {
                return false;
            }
            player.setHealth(player.getMaxHealth());
            float charge = player.getAttackStrengthScale(0.5F);
            boolean lit = calm[0].lit();
            player.attack(calm[0]);
            LOGGER.info("[OMORITEST] a cactus not lit struck, {} charged: {} ticks to its burst; OMORI's knife takes {} ticks to be charged again",
                    charge, calm[0].fuse() - calm[0].tickCount, player.getCurrentItemAttackStrengthDelay());
            return charge >= 0.95F && !lit && !calm[0].isRemoved() && calm[0].cut() == 0 && calm[0].lit()
                    && calm[0].fuse() - calm[0].tickCount == StrangerCactus.WARNS;
        });
        step(8, () -> {
            var seen = mc.level.getEntity(calm[0].getId());
            check("...seen so: rattling, its red ring on the floor", seen instanceof StrangerCactus one && one.lit());
        });
        int[] sawBurst = new int[1];
        serverUntil(StrangerCactus.WARNS + 4, "...and it bursts", player -> {
            sawBurst[0] += calm[0].bursting() ? 1 : 0;
            return sawBurst[0] > 0;
        });
        step(30, () -> {
        });
        serverCheck(1, "a blow fully charged cuts down one about to burst, before it can", player -> {
            var one = StrangerFight.cacti().cacti().stream().filter(c -> !c.isRemoved() && c.stands()).findFirst().orElse(null);
            if (one == null) {
                return false;
            }
            one.light(one.tickCount + 8);
            player.attack(one);
            return one.isRemoved() && !one.bursting();
        });
        serverCheck(1, "...and one half drawn does not: it goes on to its burst, no sooner", player -> {
            var one = StrangerFight.cacti().cacti().stream().filter(c -> !c.isRemoved() && c.stands()).findFirst().orElse(null);
            if (one == null) {
                return false;
            }
            one.light(one.tickCount + 8);
            int due = one.fuse();
            player.resetAttackStrengthTicker();
            player.attack(one);
            return !one.isRemoved() && one.fuse() == due;
        });
        // (Its pictures.)
        commands(1, "gamemode creative");
        step(1, () -> mc.options.hideGui = true);
        serverCheck(1, "(another field, seen from over the stage)", player -> {
            player.removeAllEffects();
            StrangerFight.cacti().clear();
            dryCamera(player, ChurchStranger.standing().position());
            return true;
        });
        serverCheck(15, "(its call)", player -> {
            StrangerFight.cacti().callDry(ChurchStranger.standing(), StrangerFight.arena(), net.minecraft.util.RandomSource.create(3),
                    java.util.List.of());
            return true;
        });
        for (int i = 0; i < 30; i++) {
            int frame = i;
            step(4, () -> screenshot(String.format("omoritest_dry_cacti_%02d.png", frame)));
        }

        // Its gladioli: the floor split into jagged cracks; dead ones out of them, toppling over.
        commands(1, "gamemode survival");
        step(1, () -> mc.options.hideGui = false);
        com.omori.omorimod.stranger.Gladius.Cast[] cracked = new com.omori.omorimod.stranger.Gladius.Cast[1];
        serverCheck(20, "(its dry gladioli)", player -> {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
            StrangerFight.cacti().clear();
            player.setHealth(player.getMaxHealth());
            player.removeAllEffects();
            var stranger = ChurchStranger.standing();
            AABB stage = StrangerFight.stage();
            stranger.moveTo(stage.getCenter().x, stage.minY, stage.getCenter().z, 180, 0);
            player.connection.teleport(stage.getCenter().x, stage.minY, stage.getCenter().z - 7, 0, 20);
            StrangerFight.gladiusForTests();
            StrangerFight.stillForTests = false;
            return true;
        });
        serverCheck(2, "its blade splits the boards into jagged cracks, dead gladioli along them", player -> {
            StrangerFight.stillForTests = true;
            var cast = StrangerFight.gladius().lastForTests();
            cracked[0] = cast;
            if (cast == null) {
                return false;
            }
            LOGGER.info("[OMORITEST] {} cracks, {} gladioli, {} ticks", cast.cracks().size(), cast.flowers().size(), cast.life());
            return cast.dry() && cast.cracks().size() >= 3 && cast.flowers().size() >= 15;
        });
        serverCheck(1, "...at their end they fall flat", player -> cracked[0].flowers().stream().allMatch(f ->
                com.omori.omorimod.stranger.Gladius.lean(cracked[0], f, f.delay() + com.omori.omorimod.stranger.Gladius.GROWS
                        + com.omori.omorimod.stranger.Gladius.STANDS_DRY + com.omori.omorimod.stranger.Gladius.TOPPLES).y < 0.2));
        commands(1, "gamemode creative");
        step(1, () -> mc.options.hideGui = true);
        serverCheck(1, "(seen from over the stage)", player -> {
            player.removeAllEffects();
            StrangerFight.gladius().clear(player.serverLevel());
            dryCamera(player, ChurchStranger.standing().position().add(0, 0, -3));
            return true;
        });
        serverCheck(15, "(its cracks again)", player -> {
            var stranger = ChurchStranger.standing();
            StrangerFight.gladius().cast(stranger, com.omori.omorimod.stranger.Gladius.aimDry(stranger.position(), new Vec3(0, 0, -1),
                    StrangerFight.arena(), net.minecraft.util.RandomSource.create(21)));
            return true;
        });
        for (int i = 0; i < 26; i++) {
            int frame = i;
            step(3, () -> screenshot(String.format("omoritest_dry_gladius_%02d.png", frame)));
        }

        // Its roses: more, wider; some tear loose and roll; thorns that dig in at a jump.
        commands(1, "gamemode survival");
        step(1, () -> mc.options.hideGui = false);
        serverCheck(20, "(its dry roses)", player -> {
            player.getAbilities().flying = false;
            player.getAbilities().invulnerable = true;
            player.onUpdateAbilities();
            player.setHealth(player.getMaxHealth());
            player.removeAllEffects();
            var stranger = ChurchStranger.standing();
            AABB stage = StrangerFight.stage();
            stranger.moveTo(stage.getCenter().x, stage.minY, stage.getCenter().z, 180, 0);
            player.connection.teleport(stage.getCenter().x, stage.minY, stage.getCenter().z - 5, 0, 20);
            StrangerFight.rosesForTests();
            StrangerFight.stillForTests = false;
            return true;
        });
        serverCheck(2, "more of them and wider, some to tear loose and roll", player -> {
            StrangerFight.stillForTests = true;
            var bushes = StrangerFight.roses().lastForTests();
            long rollers = bushes.stream().filter(b -> !b.path().isEmpty()).count();
            LOGGER.info("[OMORITEST] {} dry bushes, {} rolling", bushes.size(), rollers);
            return bushes.size() >= 24 && bushes.stream().allMatch(com.omori.omorimod.stranger.Roses.Bush::dry) && rollers >= 3;
        });
        commands(1, "gamemode creative");
        step(1, () -> mc.options.hideGui = true);
        serverCheck(1, "(seen from over the stage)", player -> {
            player.removeAllEffects();
            StrangerFight.roses().clear(player.serverLevel());
            var at = ChurchStranger.standing().position();
            dryCamera(player, at.add(0, 0, -1));
            return true;
        });
        serverCheck(15, "(its roses again)", player -> {
            var stranger = ChurchStranger.standing();
            StrangerFight.roses().cast(stranger, com.omori.omorimod.stranger.Roses.aimDry(stranger.position(),
                    stranger.position().add(0, 0, -5), StrangerFight.arena(), net.minecraft.util.RandomSource.create(13)));
            return true;
        });
        for (int i = 0; i < 14; i++) {
            int frame = i;
            step(3, () -> screenshot(String.format("omoritest_dry_roses_%02d.png", frame)));
        }
        step(1, () -> check("...seen rolling (" + com.omori.omorimod.client.stranger.RosesRenderer.rollingForTests() + ")",
                com.omori.omorimod.client.stranger.RosesRenderer.rollingForTests() > 0));
        for (int i = 14; i < 34; i++) {
            int frame = i;
            step(3, () -> screenshot(String.format("omoritest_dry_roses_%02d.png", frame)));
        }
        commands(1, "gamemode survival");
        step(1, () -> mc.options.hideGui = false);
        Vec3[] bush = new Vec3[1];
        serverCheck(20, "(OMORI by where one comes up; another call)", player -> {
            player.getAbilities().flying = false;
            player.getAbilities().invulnerable = false;
            player.onUpdateAbilities();
            player.setHealth(player.getMaxHealth());
            player.removeAllEffects();
            StrangerFight.roses().clear(player.serverLevel());
            var stranger = ChurchStranger.standing();
            var bushes = com.omori.omorimod.stranger.Roses.aimDry(stranger.position(), null, StrangerFight.arena(),
                    net.minecraft.util.RandomSource.create(8));
            var still = bushes.stream().filter(b -> b.path().isEmpty()).findFirst().orElseThrow();
            bush[0] = still.at();
            StrangerFight.roses().cast(stranger, bushes);
            return true;
        });
        serverCheck(1, "(OMORI in it)", player -> {
            player.connection.teleport(bush[0].x, bush[0].y, bush[0].z, 0, 30);
            return true;
        });
        serverUntil(80, "its dry thorns take OMORI", player -> StrangerFight.roses().dryGripped(player.getUUID()));
        step(10, () -> screenshot("omoritest_dry_roses_held.png"));
        float[] held = new float[1];
        serverCheck(1, "(whole)", player -> {
            player.setHealth(player.getMaxHealth());
            player.invulnerableTime = 0;
            held[0] = player.getHealth();
            return true;
        });
        step(2, () -> mc.options.keyJump.setDown(true));
        step(3, () -> mc.options.keyJump.setDown(false));
        serverUntil(30, "...and dig in at a jump", player -> player.getHealth() < held[0] - 0.5F);
        serverUntil(260, "...then let go", player -> !StrangerFight.roses().gripped(player.getUUID()));

        // Its tulips: two sweeps crossing, uneven, with holes.
        serverCheck(20, "(its dry tulips)", player -> {
            StrangerFight.roses().clear(player.serverLevel());
            player.getAbilities().invulnerable = true;
            player.onUpdateAbilities();
            player.setHealth(player.getMaxHealth());
            player.removeAllEffects();
            var stranger = ChurchStranger.standing();
            AABB stage = StrangerFight.stage();
            stranger.moveTo(stage.getCenter().x, stage.minY, stage.getCenter().z, 180, 0);
            player.connection.teleport(stage.getCenter().x, stage.minY, stage.getCenter().z - 6, 0, 12);
            StrangerFight.tulipsForTests();
            StrangerFight.stillForTests = false;
            return true;
        });
        serverCheck(2, "two sweeps crossing, uneven in time, with holes", player -> {
            StrangerFight.stillForTests = true;
            var casts = StrangerFight.tulips().standingForTests();
            if (casts.size() != 2) {
                return false;
            }
            var a = casts.get(0);
            var b = casts.get(1);
            var waits = new java.util.HashSet<Integer>();
            var sizes = new java.util.HashSet<Integer>();
            int back = 0;
            for (var cast : casts) {
                for (int k = 0; k < cast.rows().size(); k++) {
                    sizes.add(cast.rows().get(k).tulips().size());
                    if (k > 0) {
                        waits.add(cast.rows().get(k).at() - cast.rows().get(k - 1).at());
                        Vec3 step = dryRow(cast.rows().get(k)).subtract(dryRow(cast.rows().get(k - 1)));
                        back += step.dot(cast.way()) < -0.3 ? 1 : 0;
                    }
                }
            }
            LOGGER.info("[OMORITEST] sweeps of {} and {} rows, waits {}, row sizes {}, {} steps back", a.rows().size(), b.rows().size(),
                    waits, sizes, back);
            return a.dry() && b.dry() && Math.abs(a.way().dot(b.way())) < 0.01 && waits.size() >= 4 && sizes.size() >= 2;
        });
        commands(1, "gamemode creative");
        step(1, () -> mc.options.hideGui = true);
        serverCheck(1, "(seen from over the stage)", player -> {
            player.removeAllEffects();
            StrangerFight.tulips().clear(player.serverLevel());
            dryCamera(player, ChurchStranger.standing().position());
            return true;
        });
        serverCheck(15, "(its two sweeps again)", player -> {
            var stranger = ChurchStranger.standing();
            var random = net.minecraft.util.RandomSource.create(17);
            Vec3 at = stranger.position().add(0, 0, -6);
            StrangerFight.tulips().cast(stranger, com.omori.omorimod.stranger.Tulips.aimDry(stranger.position(), at,
                    StrangerFight.arena(), random, false, 0));
            StrangerFight.tulips().cast(stranger, com.omori.omorimod.stranger.Tulips.aimDry(stranger.position(), at,
                    StrangerFight.arena(), random, true, 16));
            return true;
        });
        for (int i = 0; i < 44; i++) {

            int frame = i;
            step(3, () -> screenshot(String.format("omoritest_dry_tulips_%02d.png", frame)));
        }

        // Left to itself: its skills in no order, one on the heels of another.
        commands(1, "gamemode survival");
        step(1, () -> mc.options.hideGui = false);
        int[] calls = new int[6];
        serverCheck(20, "(left to itself)", player -> {
            StrangerFight.tulips().clear(player.serverLevel());
            player.getAbilities().flying = false;
            player.getAbilities().invulnerable = true;
            player.onUpdateAbilities();
            player.setHealth(player.getMaxHealth());
            var stranger = ChurchStranger.standing();
            AABB stage = StrangerFight.stage();
            stranger.moveTo(stage.getCenter().x, stage.minY, stage.getCenter().z, 180, 0);
            player.connection.teleport(stage.getCenter().x, stage.minY, stage.getCenter().z - 6, 0, 12);
            StrangerFight.freshForTests();
            StrangerFight.dryForTests();
            System.arraycopy(StrangerFight.callsForTests(), 0, calls, 0, 6);
            StrangerFight.juiceForTests(999);
            StrangerFight.stillForTests = false;
            return true;
        });
        step(120, () -> screenshot("omoritest_dry_fight_0.png"));
        step(80, () -> screenshot("omoritest_dry_fight_1.png"));
        step(120, () -> screenshot("omoritest_dry_fight_2.png"));
        step(120, () -> screenshot("omoritest_dry_fight_3.png"));
        // (With margin: some of its calls hold it standing a while.)
        serverCheck(400, "its skills come one after another, in no order", player -> {
            StrangerFight.stillForTests = true;
            int[] now = StrangerFight.callsForTests();
            int total = 0, kinds = 0;
            StringBuilder made = new StringBuilder();
            for (int i = 0; i < 6; i++) {
                int of = now[i] - calls[i];
                total += of;
                kinds += of > 0 ? 1 : 0;
                made.append(of).append(' ');
            }
            LOGGER.info("[OMORITEST] in 840 ticks of its second phase, vines cacti gladioli roses tulips sunflowers: {}", made);
            return kinds >= 4 && total >= 7;
        });

        // Out of its egg too.
        commands(1, "vastforest church reset", "blackspace @s reset", "gamemode survival",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 -90 10");
        serverUntil(120, "(its stage left)", player -> {
            StrangerFight.stillForTests = true;
            return ChurchStranger.standing() == null && com.omori.omorimod.headspace.LooseStranger.standing() == null;
        });
        serverCheck(1, "(its egg on the grass)", player -> {
            var egg = new ItemStack(ModItems.STRANGER_SPAWN_EGG.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, egg);
            var hit = new BlockHitResult(new Vec3(1003.5, -60, 1000.5), Direction.UP, new BlockPos(1003, -61, 1000), false);
            var result = player.gameMode.useItemOn(player, player.serverLevel(), egg, InteractionHand.MAIN_HAND, hit);
            return result.consumesAction() && com.omori.omorimod.headspace.LooseStranger.standing() != null;
        });
        serverUntil(80, "...it fights", player -> com.omori.omorimod.headspace.LooseStranger.standing() != null
                && com.omori.omorimod.headspace.LooseStranger.standing().fights());
        serverCheck(20, "(its second phase out there; its cacti)", player -> {
            player.getAbilities().invulnerable = true;
            player.onUpdateAbilities();
            com.omori.omorimod.headspace.LooseStranger.standing().moveTo(1003.5, -60, 1000.5);
            player.connection.teleport(1010.5, -60, 1000.5, 90, 20);
            StrangerFight.dryForTests();
            StrangerFight.cactiForTests();
            StrangerFight.stillForTests = false;
            return true;
        });
        serverCheck(3, "out of the stage, dry too: its cacti", player -> {
            StrangerFight.stillForTests = true;
            var cacti = StrangerFight.cacti().cacti();
            LOGGER.info("[OMORITEST] {} dry cacti out of the stage", cacti.size());
            return cacti.size() >= 25 && cacti.stream().allMatch(StrangerCactus::dry);
        });
        serverCheck(20, "(its tulips)", player -> {
            StrangerFight.cacti().clear();
            StrangerFight.tulipsForTests();
            StrangerFight.stillForTests = false;
            return true;
        });
        serverCheck(3, "...its two sweeps", player -> {
            StrangerFight.stillForTests = true;
            return StrangerFight.tulips().standingForTests().size() == 2;
        });
        serverCheck(20, "(its roses)", player -> {
            StrangerFight.tulips().clear(player.serverLevel());
            player.connection.teleport(1006.5, -60, 1000.5, 90, 20);
            StrangerFight.rosesForTests();
            StrangerFight.stillForTests = false;
            return true;
        });
        serverCheck(3, "...its bushes, some rolling", player -> {
            StrangerFight.stillForTests = true;
            var bushes = StrangerFight.roses().lastForTests();
            return bushes.size() >= 20 && bushes.stream().anyMatch(b -> !b.path().isEmpty());
        });
        serverCheck(20, "(its gladioli)", player -> {
            StrangerFight.roses().clear(player.serverLevel());
            StrangerFight.gladiusForTests();
            StrangerFight.stillForTests = false;
            return true;
        });
        serverCheck(3, "...its cracks", player -> {
            StrangerFight.stillForTests = true;
            var cast = StrangerFight.gladius().lastForTests();
            return cast != null && cast.dry() && cast.cracks().size() >= 2;
        });
        serverCheck(20, "(its knees: beaten)", player -> {
            player.getAbilities().invulnerable = false;
            player.onUpdateAbilities();
            var stranger = com.omori.omorimod.headspace.LooseStranger.standing();
            stranger.setHealth(1);
            stranger.invulnerableTime = 0;
            stranger.hurt(player.damageSources().playerAttack(player), 10000);
            return StrangerFight.falling();
        });
        serverUntil(60, "the egg's beaten goes", player -> com.omori.omorimod.headspace.LooseStranger.standing() == null);
        step(1, () -> {
            mc.options.hideGui = false;
            com.omori.omorimod.stranger.StrangerDuel.chanceForTests = -1;
            StrangerFight.stillForTests = false;
            StrangerFight.holdForTests = false;
        });
        commands(1, "blackspace @s reset", "effect clear @s");
    }

    /**
     * Its COCOON (the user, 2026-12-29), a part of its own (-Psections=church_stranger_cocoon): about to lose more than 40
     * of its HEART to a skill or a follow-up of OMORI's, it wraps itself in its vines, which take every damage for it at
     * twice as much of its JUICE; past it they burst as its dry cacti do, cutting the follow-up on it short; at 0 JUICE,
     * at 100 of its HEART.
     */
    private static void strangersCocoon(Minecraft mc) {
        section("church_stranger_cocoon");
        onItsStage();
        step(1, () -> {
            com.omori.omorimod.stranger.StrangerCocoon.offForTests = false;
            StrangerFight.stillForTests = true;
        });
        int[] id = new int[1], count = new int[3];
        float[] heart = new float[1];
        // (The cacti it had called, before a burst; the server's tick as a blow landed on its vines.)
        int[] calls = new int[1], landed = new int[1];
        // Its picture, from all round (covered by its own way in, a long time).
        commands(1, "gamemode creative");
        step(1, () -> mc.options.hideGui = true);
        serverCheck(5, "(seen from before it and aside)", player -> {
            id[0] = ChurchStranger.standing().getId();
            viewOf(player, 1.8, 2.8, 0.5, 14);
            return true;
        });
        serverCheck(30, "(it covers itself, as before a blow of 999)", player -> {
            count[0] = StrangerFight.cocoon().covers();
            StrangerFight.threatened(player, ChurchStranger.standing(), 999, 500);
            return StrangerFight.cocoon().covered() && StrangerFight.cocoon().covers() == count[0] + 1;
        });
        for (int i = 0; i < 5; i++) {
            int n = i;
            step(i == 0 ? 1 : 2, () -> screenshot("omoritest_cocoon_grow_" + n + ".png"));
        }
        step(10, () -> {
            check("...seen wrapped in its vines, not drawn inside them",
                    com.omori.omorimod.client.stranger.CocoonRenderer.shownForTests()
                            && com.omori.omorimod.client.stranger.CocoonRenderer.hidesForTests(mc.level.getEntity(id[0])));
            screenshot("omoritest_cocoon_whole.png");
        });
        serverCheck(1, "(from its side)", player -> {
            viewOf(player, 3, 0.2, 0.3, 10);
            return true;
        });
        step(15, () -> screenshot("omoritest_cocoon_side.png"));
        serverCheck(1, "(from behind)", player -> {
            viewOf(player, 0.8, -2.8, 0.6, 14);
            return true;
        });
        step(15, () -> screenshot("omoritest_cocoon_behind.png"));
        serverCheck(1, "(from over it)", player -> {
            viewOf(player, 1.2, 1.4, 3.2, 60);
            return true;
        });
        step(15, () -> screenshot("omoritest_cocoon_above.png"));
        serverCheck(1, "(before it again)", player -> {
            viewOf(player, 1.8, 2.8, 0.5, 14);
            return true;
        });
        serverCheck(20, "a hit on it: nothing off its HEART, its JUICE paying for it", player -> {
            var stranger = ChurchStranger.standing();
            stranger.invulnerableTime = 0;
            stranger.hurt(player.damageSources().playerAttack(player), 100);
            int juice = JuiceUtil.get(stranger).current();
            count[2] = 999 - juice;
            LOGGER.info("[OMORITEST] a hit on its cocoon: HEART {}, JUICE {}", stranger.getHealth(), juice);
            return stranger.getHealth() == 999 && juice < 999 && juice > 999 - 201;
        });
        step(1, () -> screenshot("omoritest_cocoon_hit_0.png"));
        step(2, () -> screenshot("omoritest_cocoon_hit_1.png"));
        step(5, () -> {
            numberOverCocoon("its hit's number, as the JUICE it takes, and its bars over its vines", id[0], count[2]);
            screenshot("omoritest_cocoon_number.png");
        });
        serverCheck(10, "past its JUICE: it shakes, about to burst, still nothing off its HEART", player -> {
            var stranger = ChurchStranger.standing();
            count[1] = StrangerFight.cocoon().bursts();
            calls[0] = StrangerFight.callsForTests()[1];
            StrangerFight.juiceForTests(1);
            stranger.invulnerableTime = 0;
            stranger.hurt(player.damageSources().playerAttack(player), 100);
            return StrangerFight.cocoon().lit() && stranger.getHealth() == 999 && JuiceUtil.get(stranger).current() == 0;
        });
        for (int i = 0; i < 4; i++) {
            int n = i;
            step(2, () -> screenshot("omoritest_cocoon_lit_" + n + ".png"));
        }
        serverUntil(10, "...they burst, its JUICE at 0", player -> StrangerFight.cocoon().bursts() == count[1] + 1
                && !StrangerFight.cocoon().covered() && ChurchStranger.standing().getHealth() == 999);
        serverCheck(1, "...and at once its cacti come up, its knees giving way", player -> strangerGoesDown(calls[0] + 1));
        for (int i = 0; i < 4; i++) {
            int n = i;
            step(i == 0 ? 1 : 3, () -> screenshot("omoritest_cocoon_burst_" + n + ".png"));
        }
        serverUntil(40, "...down on its knees, tired", player -> StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.TIRED);
        serverCheck(1, "(seen from over its cacti)", player -> {
            viewOf(player, 1.6, 1.4, 2.6, 56);
            return true;
        });
        step(20, () -> {
            check("...seen so", "tired".equals(move(mc)));
            screenshot("omoritest_cocoon_tired.png");
        });
        // Covered again as it is down (with no JUICE: at 100 of its HEART), and burst again: it begins anew.
        serverCheck(2, "(covered again as it is down)", player -> {
            StrangerFight.threatened(player, ChurchStranger.standing(), 999, 100);
            return StrangerFight.cocoon().covered() && ChurchStranger.standing().getHealth() == 899;
        });
        serverCheck(10, "(a blow on its vines, with no JUICE)", player -> {
            var stranger = ChurchStranger.standing();
            count[1] = StrangerFight.cocoon().bursts();
            stranger.invulnerableTime = 0;
            stranger.hurt(player.damageSources().playerAttack(player), 100);
            return StrangerFight.cocoon().lit();
        });
        serverUntil(20, "...its vines burst again: its cacti anew, and it goes down from the start", player ->
                StrangerFight.cocoon().bursts() == count[1] + 1 && strangerGoesDown(calls[0] + 2));
        serverUntil(260, "...then its remedy: up again, its JUICE back", player ->
                StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.NONE
                        && JuiceUtil.get(ChurchStranger.standing()).current() == com.omori.omorimod.stranger.StrangerConfig.juice());
        step(1, () -> StrangerFight.cacti().clear());
        step(20, () -> check("...seen burst and gone", com.omori.omorimod.client.stranger.CocoonRenderer.burstForTests() >= 1
                && !com.omori.omorimod.client.stranger.CocoonRenderer.shownForTests()));
        step(1, () -> mc.options.hideGui = false);
        // Only for what would take more than 40 of its HEART; then it covers itself before the blow lands.
        commands(1, "gamemode survival", "followup stage unlocked");
        step(1, () -> PacketDistributor.sendToServer(new EquipSkillPayload(1, "stab")));
        serverCheck(20, "(STAB equipped)", player -> SkillUtil.get(player).skill(1) == Skill.STAB);
        cocoonReady("neutral", false);
        serverCheck(1, "(its covers counted)", player -> {
            count[0] = StrangerFight.cocoon().covers();
            return true;
        });
        castStab(mc);
        serverCheck(30, "a STAB that takes little of it: no cocoon", player -> StrangerFight.cocoon().covers() == count[0]
                && ChurchStranger.standing().getHealth() < 999);
        cocoonReady("sad", false);
        serverCheck(2, "(what a SAD STAB is expected to take of it)", player -> {
            float attack = (float) player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
            float expected = com.omori.omorimod.skill.SkillEffects.expected(player, ChurchStranger.standing(), attack * 2,
                    com.omori.omorimod.skill.OmoriDamageTypes.SKILL_PIERCING);
            LOGGER.info("[OMORITEST] a SAD STAB of a level 45 OMORI is expected to take {} of STRANGER's HEART (ATTACK {})", expected, attack);
            return expected > 30 && expected < 60;
        });
        cocoonReady("sad", true);
        castStab(mc);
        serverUntil(8, "one that would take too much: it covers itself as the STAB is cast, before it lands", player ->
                StrangerFight.cocoon().covered() && JuiceUtil.get(ChurchStranger.standing()).current() == 999
                        && ChurchStranger.standing().getHealth() == 999);
        step(3, () -> screenshot("omoritest_cocoon_stab_cover.png"));
        // (Its vines all up by now, the STAB still going: STRANGER not drawn, the animation over it drawn all the same.)
        step(8, () -> {
            boolean hidden = com.omori.omorimod.client.stranger.CocoonRenderer.hidesForTests(mc.level.getEntity(id[0]));
            boolean drawn = com.omori.omorimod.client.SkillAnimations.drawnOverForTests(id[0]);
            LOGGER.info("[OMORITEST] STRANGER hidden {}, the STAB's animation drawn over it {}", hidden, drawn);
            check("...the STAB's animation drawn over its vines all the same", hidden && drawn);
            screenshot("omoritest_cocoon_stab_hit.png");
        });
        serverUntil(40, "(the STAB lands on its vines)", player -> {
            count[2] = 999 - JuiceUtil.get(ChurchStranger.standing()).current();
            landed[0] = player.server.getTickCount();
            return count[2] > 0;
        });
        step(6, () -> {
            numberOverCocoon("the STAB's number, as the JUICE it takes, and its bars over its vines", id[0], count[2]);
            screenshot("omoritest_cocoon_stab_number.png");
        });
        serverCheck(1, "...the STAB on its vines: nothing off its HEART, its JUICE twice over", player -> {
            var stranger = ChurchStranger.standing();
            int spent = 999 - JuiceUtil.get(stranger).current();
            LOGGER.info("[OMORITEST] a SAD STAB on the cocoon takes {} of its JUICE (HEART {})", spent, stranger.getHealth());
            return stranger.getHealth() == 999 && spent > 80 && spent < 600;
        });
        serverUntil(40, "...then they draw back", player -> {
            boolean open = !StrangerFight.cocoon().covered();
            if (open) {
                LOGGER.info("[OMORITEST] its vines draw back {} ticks after the STAB", player.server.getTickCount() - landed[0]);
            }
            return open && player.server.getTickCount() - landed[0] <= 12;
        });
        step(15, () -> check("...seen gone, STRANGER drawn again", !com.omori.omorimod.client.stranger.CocoonRenderer.shownForTests()));
        // Past the JUICE it has left: they burst on the STAB, pricking OMORI beside it.
        cocoonReady("sad", true);
        serverCheck(1, "(its JUICE down to 10)", player -> {
            StrangerFight.juiceForTests(10);
            count[1] = StrangerFight.cocoon().bursts();
            return true;
        });
        castStab(mc);
        serverUntil(60, "a STAB past its JUICE bursts them: nothing off its HEART, its JUICE at 0", player ->
                StrangerFight.cocoon().bursts() == count[1] + 1 && ChurchStranger.standing().getHealth() == 999
                        && JuiceUtil.get(ChurchStranger.standing()).current() == 0);
        step(2, () -> screenshot("omoritest_cocoon_burst_stab.png"));
        serverCheck(1, "...pricking OMORI beside it, who bleeds", player -> player.getHealth() < player.getMaxHealth()
                && player.hasEffect(com.omori.omorimod.effect.ModEffects.BLEEDING));
        onItsFeet();
        // At 0 JUICE: still, at 100 of its HEART.
        cocoonReady("sad", true);
        serverCheck(1, "(its JUICE at 0)", player -> {
            StrangerFight.juiceForTests(0);
            count[1] = StrangerFight.cocoon().bursts();
            return true;
        });
        castStab(mc);
        serverUntil(10, "at 0 JUICE it covers itself all the same, at 100 of its HEART", player -> StrangerFight.cocoon().covered()
                && ChurchStranger.standing().getHealth() == 899);
        serverUntil(60, "...and bursts on the STAB, nothing more off its HEART", player -> StrangerFight.cocoon().bursts() == count[1] + 1
                && ChurchStranger.standing().getHealth() == 899);
        step(3, () -> {
            int shown = com.omori.omorimod.client.DamagePopups.newestForTests(id[0], com.omori.omorimod.popup.Popup.JUICE_DAMAGE);
            LOGGER.info("[OMORITEST] the STAB on its vines at 0 JUICE shows {}", shown);
            check("...with no JUICE left its number still shows, as JUICE", shown > 80);
        });
        onItsFeet();
        // Not if that HEART is its last.
        cocoonReady("sad", true);
        serverCheck(1, "(its JUICE at 0, 90 HEART left)", player -> {
            StrangerFight.juiceForTests(0);
            ChurchStranger.standing().setHealth(90);
            count[0] = StrangerFight.cocoon().covers();
            return true;
        });
        castStab(mc);
        serverCheck(30, "...not if 100 HEART is all it has left: the STAB lands", player -> StrangerFight.cocoon().covers() == count[0]
                && ChurchStranger.standing().getHealth() < 90);
        // (With no JUICE left it takes to its remedy, which nothing breaks off: on its feet again first.)
        onItsFeet();

        // Its first phase never takes it under 500 (the user, 2026-12-30): not by any blow, nor by paying for a cocoon.
        serverCheck(1, "its first phase: blows of 10000 at 520 take it to 500, no further", player -> {
            var stranger = ChurchStranger.standing();
            com.omori.omorimod.stranger.StrangerDuel.chanceForTests = 0;
            stranger.setHealth(520);
            stranger.invulnerableTime = 0;
            stranger.hurt(player.damageSources().playerAttack(player), 10000);
            float once = stranger.getHealth();
            stranger.invulnerableTime = 0;
            stranger.hurt(player.damageSources().playerAttack(player), 10000);
            com.omori.omorimod.stranger.StrangerDuel.chanceForTests = -1;
            LOGGER.info("[OMORITEST] its HEART after blows of 10000 at 520: {} then {}", once, stranger.getHealth());
            return once == 500 && stranger.getHealth() == 500;
        });
        cocoonReady("sad", true);
        serverCheck(1, "(its JUICE at 0, 560 HEART)", player -> {
            StrangerFight.juiceForTests(0);
            ChurchStranger.standing().setHealth(560);
            count[0] = StrangerFight.cocoon().covers();
            return true;
        });
        castStab(mc);
        serverUntil(30, "...no cocoon it could only pay for under 500: the STAB lands", player ->
                StrangerFight.cocoon().covers() == count[0] && ChurchStranger.standing().getHealth() < 560
                        && ChurchStranger.standing().getHealth() >= 500);
        onItsFeet();

        // A follow-up with a blow still to come keeps it covered: TRICKSHOT's knife, and after its run its kick.
        cocoonReady("manic", true);
        // (Stronger: from so far its knife and kick at their least.)
        serverCheck(8, "(OMORI eleven blocks off it, stronger)", player -> {
            facing(player, 11);
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST,
                    600, 8, false, false));
            return true;
        });
        commands(1, "followup energy 10");
        serverCheck(4, "it covers itself from the TRICKSHOT about to come", player -> {
            var stranger = ChurchStranger.standing();
            float attack = (float) player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
            var type = com.omori.omorimod.skill.OmoriDamageTypes.SKILL_CERTAIN;
            LOGGER.info("[OMORITEST] TRICKSHOT's knife expected {}, its kick at least {}; STRANGER {} ({} HEART, {} JUICE)",
                    com.omori.omorimod.skill.SkillEffects.expected(player, stranger, attack * com.omori.omorimod.followup.HappyFollowUps.KNIFE_HARD, type),
                    com.omori.omorimod.skill.SkillEffects.expected(player, stranger, attack * com.omori.omorimod.followup.HappyFollowUps.KICK_LEAST, type),
                    StrangerFight.duel().act(), stranger.getHealth(), JuiceUtil.get(stranger).current());
            com.omori.omorimod.followup.HappyFollowUps.use(player, com.omori.omorimod.followup.FollowUp.TRICKSHOT, ChurchStranger.standing());

            LOGGER.info("[OMORITEST] TRICKSHOT {} at {} blocks, its cocoon {}", com.omori.omorimod.followup.HappyFollowUps.goingForTests(player),
                    player.distanceTo(ChurchStranger.standing()), StrangerFight.cocoon().covered());
            return com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == com.omori.omorimod.followup.FollowUp.TRICKSHOT
                    && StrangerFight.cocoon().covered();
        });
        serverUntil(40, "(its knife lands on its vines)", player -> {
            count[2] = JuiceUtil.get(ChurchStranger.standing()).current();
            landed[0] = player.server.getTickCount();
            return count[2] < 999;
        });
        boolean[] opened = new boolean[1];
        serverUntil(120, "...still covered as OMORI runs at it: its kick lands on its vines too", player -> {
            opened[0] |= !StrangerFight.cocoon().covered();
            if (JuiceUtil.get(ChurchStranger.standing()).current() >= count[2]) {
                return false;
            }
            LOGGER.info("[OMORITEST] TRICKSHOT's kick {} ticks after its knife", player.server.getTickCount() - landed[0]);
            landed[0] = player.server.getTickCount();
            return !opened[0] && ChurchStranger.standing().getHealth() == 999;
        });
        step(2, () -> screenshot("omoritest_cocoon_trickshot.png"));
        serverUntil(20, "...and only then do they draw back, within a second", player -> !StrangerFight.cocoon().covered()
                && player.server.getTickCount() - landed[0] <= 12);
        step(12, () -> check("...seen gone by then", !com.omori.omorimod.client.stranger.CocoonRenderer.shownForTests()));
        serverUntil(100, "(TRICKSHOT over)", player -> com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null);

        // FRENZY: STRANGER covered as its run's hit lands, OMORI stops at its vines and goes on cutting them; their burst
        // cuts it short.
        frenzyOnIt();
        int[] mark = new int[1];
        step(1, () -> {
            mark[0] = 0;
            alongside = () -> HappyTests.happyPlay(mark, index -> false, 4);
        });
        double[] off = new double[2];
        Vec3[] rooted = new Vec3[1];
        int[] cuts = new int[1];
        step(12, () -> cuts[0] = (int) com.omori.omorimod.client.HappyClient.cutForTests()[5]);
        serverCheck(1, "(where it is in its vines)", player -> {
            rooted[0] = ChurchStranger.standing().position();
            off[0] = 99;
            off[1] = 0;
            return true;
        });
        for (int i = 0; i < 6; i++) {
            int n = i;
            serverCheck(15, "(FRENZY at its vines, " + n + ")", player -> {
                var stranger = ChurchStranger.standing();
                double far = player.position().subtract(stranger.position()).horizontalDistance();
                off[0] = Math.min(off[0], far);
                off[1] = Math.max(off[1], far);
                LOGGER.info("[OMORITEST] FRENZY at its vines: OMORI {} off it, phase {}, covered {}, JUICE {}", far,
                        com.omori.omorimod.followup.HappyFollowUps.phaseForTests(player), StrangerFight.cocoon().covered(),
                        JuiceUtil.get(stranger).current());
                return true;
            });
            if (n % 2 == 0) {
                step(1, () -> screenshot("omoritest_cocoon_frenzy_" + n + ".png"));
            }
        }
        serverCheck(2, "...OMORI stays before its vines, cutting them, STRANGER not moved, while the FRENZY goes on", player -> {
            var stranger = ChurchStranger.standing();
            return off[0] >= 1 && off[1] <= 2.2 && stranger.position().distanceTo(rooted[0]) < 0.05 && StrangerFight.cocoon().covered()
                    && JuiceUtil.get(stranger).current() < 999
                    && com.omori.omorimod.followup.HappyFollowUps.phaseForTests(player) == com.omori.omorimod.followup.HappyFollowUps.PUSHING;
        });
        step(1, () -> check("...seen stood there, its cuts over the vines", com.omori.omorimod.client.HappyClient.heldForTests(mc.player) > 0.99F
                && com.omori.omorimod.client.HappyClient.cutForTests()[5] >= cuts[0] + 5));
        // (Its pictures from aside, a tick apart: OMORI at its vines, cutting them.)
        step(1, () -> {
            mc.options.hideGui = true;
            var stranger = mc.level.getEntity(id[0]);
            Vec3 way = stranger.position().subtract(mc.player.position()).multiply(1, 0, 1).normalize(), aside = new Vec3(-way.z, 0, way.x);
            Vec3 between = mc.player.position().add(stranger.position()).scale(0.5);
            cameraAt(between.add(aside.scale(3.4)).add(0, 1.9, 0), between.add(0, 0.9, 0));
            com.omori.omorimod.client.HappyClient.chaseOffForTests();
        });
        for (int f = 0; f < 30; f++) {
            int frame = f;
            step(1, () -> screenshot(String.format(java.util.Locale.ROOT, "omoritest_cocoon_frenzy_side_%02d.png", frame)));
        }
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        serverCheck(1, "(its JUICE down to 10)", player -> {
            StrangerFight.juiceForTests(10);
            count[1] = StrangerFight.cocoon().bursts();
            return true;
        });
        serverUntil(60, "...past its JUICE the vines burst and cut the FRENZY short", player ->
                StrangerFight.cocoon().bursts() == count[1] + 1 && com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null);
        step(10, () -> {
            check("...OMORI out of it: nothing of it seen any more", com.omori.omorimod.client.HappyClient.actForTests(mc.player) == -1
                    && com.omori.omorimod.client.FrenzyBar.timeForTests() < 0);
            screenshot("omoritest_cocoon_frenzy_burst.png");
            alongside = null;
        });
        serverCheck(20, "...and OMORI stays there: it runs no more", player -> {
            var stranger = ChurchStranger.standing();
            double far = player.position().subtract(stranger.position()).horizontalDistance();
            LOGGER.info("[OMORITEST] FRENZY burst: OMORI {} off it", far);
            // (Thrown back by their burst: run on, it would be fifteen blocks off and more.)
            return far <= 6;
        });

        // ...its marks missed: it slips off past them, and they are undone within a second.
        frenzyOnIt();
        serverUntil(200, "its marks missed at its vines: it slips", player ->
                com.omori.omorimod.followup.HappyFollowUps.phaseForTests(player) == com.omori.omorimod.followup.HappyFollowUps.FAILING);
        serverUntil(14, "...and they draw back within a second", player -> !StrangerFight.cocoon().covered());
        step(20, () -> screenshot("omoritest_cocoon_frenzy_slip.png"));
        serverUntil(60, "(its slip over)", player -> com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null);

        // ...and kept up to the end: covered all through it, its last cut given there, then undone.
        frenzyOnIt();
        boolean[] early = new boolean[1];
        int[] lasts = new int[1];
        step(1, () -> {
            mark[0] = 0;
            lasts[0] = com.omori.omorimod.client.HappyClient.lastCutsForTests();
            alongside = () -> HappyTests.happyPlay(mark, index -> false, 4);
        });
        serverUntil(520, "every mark hit at its vines: covered all through, up to its last cut", player -> {
            boolean pushing = com.omori.omorimod.followup.HappyFollowUps.phaseForTests(player) == com.omori.omorimod.followup.HappyFollowUps.PUSHING;
            early[0] |= pushing && !StrangerFight.cocoon().covered();
            return com.omori.omorimod.followup.HappyFollowUps.phaseForTests(player) == com.omori.omorimod.followup.HappyFollowUps.FINISHING;
        });
        step(9, () -> screenshot("omoritest_cocoon_frenzy_last.png"));
        serverUntil(20, "...and within a second of it they draw back", player -> !early[0] && !StrangerFight.cocoon().covered());
        serverUntil(40, "(the FRENZY over)", player -> com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null);
        step(5, () -> {
            check("...its last cut seen over it", com.omori.omorimod.client.HappyClient.lastCutsForTests() == lasts[0] + 1);
            alongside = null;
        });
        serverCheck(10, "...and OMORI ends before it, not run on past it", player -> {
            var stranger = ChurchStranger.standing();
            double far = player.position().subtract(stranger.position()).horizontalDistance();
            LOGGER.info("[OMORITEST] FRENZY to its end: OMORI {} off it, {} HEART", far, stranger.getHealth());
            return far >= 1 && far <= 2.2 && stranger.getHealth() == 999;
        });
        onItsFeet();

        // A follow-up that holds it (MEMENTO MORI): the burst cuts it short.
        cocoonReady("sad", false);
        commands(1, "followup energy 10");
        serverCheck(2, "(MEMENTO MORI begun: sat down)", com.omori.omorimod.followup.MementoMori::beginForTests);
        for (int word = 0; word < com.omori.omorimod.followup.MementoMori.PHRASES_EACH; word++) {
            serverCheck(4, "(a word typed)", com.omori.omorimod.followup.MementoMori::typeForTests);
        }
        serverUntil(80, "(up, its hit ahead of it)", player -> com.omori.omorimod.followup.MementoMori.phaseForTests(player) == 1);
        step(30, () -> {
        });
        serverCheck(2, "(before it again; its JUICE down to 10)", player -> {
            facing(player, 2.2);
            StrangerFight.juiceForTests(10);
            count[1] = StrangerFight.cocoon().bursts();
            return true;
        });
        serverUntil(60, "(its knife hit lands and sets MEMENTO MORI off)", player -> {
            if (com.omori.omorimod.followup.MementoMori.phaseForTests(player) == 2) {
                return true;
            }
            var stranger = ChurchStranger.standing();
            stranger.invulnerableTime = 0;
            KnifeTests.fullSwing(player);
            // (Not parried: each parry takes of its JUICE, and at none its cocoon costs it HEART.)
            com.omori.omorimod.stranger.StrangerDuel.chanceForTests = 0;
            player.attack(stranger);
            com.omori.omorimod.stranger.StrangerDuel.chanceForTests = -1;
            return com.omori.omorimod.followup.MementoMori.phaseForTests(player) == 2;
        });
        serverCheck(1, "it covers itself from the MEMENTO MORI about to come", player -> StrangerFight.cocoon().covered());
        step(4, () -> screenshot("omoritest_cocoon_memento.png"));
        serverUntil(80, "...past its JUICE the vines burst and cut the MEMENTO MORI short", player -> {
            var stranger = ChurchStranger.standing();
            boolean cut = StrangerFight.cocoon().bursts() == count[1] + 1 && !com.omori.omorimod.followup.MementoMori.on(stranger)
                    && com.omori.omorimod.followup.MementoMori.phaseForTests(player) == -1;
            if (cut) {
                heart[0] = stranger.getHealth();
            }
            return cut;
        });
        step(5, () -> screenshot("omoritest_cocoon_memento_burst.png"));
        step(5, () -> check("...neither of them going through it any more", com.omori.omorimod.client.MementoClient.actForTests(mc.player) == -1
                && com.omori.omorimod.client.MementoClient.actForTests(mc.level.getEntity(id[0])) == -1));
        serverCheck(60, "...its stabs still to come dropped: nothing more off its HEART, its JUICE at 0", player -> {
            var stranger = ChurchStranger.standing();
            LOGGER.info("[OMORITEST] MEMENTO MORI cut short: HEART {} (at the burst {}), JUICE {}", stranger.getHealth(), heart[0],
                    JuiceUtil.get(stranger).current());
            return stranger.getHealth() == heart[0] && heart[0] > 900 && JuiceUtil.get(stranger).current() == 0;
        });
        onItsFeet();
        // Its dry ones, in its second phase.
        commands(1, "gamemode creative");
        step(1, () -> mc.options.hideGui = true);
        serverCheck(5, "(its second phase at once)", player -> {
            ChurchStranger.standing().setHealth(999);
            StrangerFight.dryForTests();
            viewOf(player, 1.8, 2.8, 0.5, 14);
            return StrangerFight.dry();
        });
        serverCheck(60, "(covered, dry)", player -> {
            StrangerFight.threatened(player, ChurchStranger.standing(), 999, 100);
            return StrangerFight.cocoon().covered();
        });
        step(12, () -> screenshot("omoritest_cocoon_dry.png"));
        serverCheck(1, "(from its side)", player -> {
            viewOf(player, 3, 0.2, 0.3, 10);
            return true;
        });
        step(12, () -> screenshot("omoritest_cocoon_dry_side.png"));
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival");
        step(1, () -> com.omori.omorimod.stranger.StrangerCocoon.offForTests = true);
        commands(1, "followup energy 0", "emotion @s neutral", "effect clear @s", "vastforest church reset", "blackspace @s reset",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
    }

    /**
     * Its knees giving way, its cacti up again: {@code calls} of them now since the fight began. Server.
     */
    private static boolean strangerGoesDown(int calls) {
        var act = StrangerFight.duel().act();
        int now = StrangerFight.callsForTests()[1];
        LOGGER.info("[OMORITEST] its cacti called {} times (wanted {}), up {}, it {}", now, calls, StrangerFight.cacti().any(), act);
        return now == calls && StrangerFight.cacti().any() && (act == com.omori.omorimod.stranger.StrangerDuel.Act.GIVE
                || act == com.omori.omorimod.stranger.StrangerDuel.Act.FALL);
    }

    /** A FRENZY begun by a MANIC OMORI before STRANGER, its run's knife landed on it: covered, and driving on. */
    private static void frenzyOnIt() {
        onItsFeet();
        cocoonReady("manic", false);
        commands(1, "followup energy 10");
        serverCheck(2, "(FRENZY begun)", player -> com.omori.omorimod.followup.HappyFollowUps.beginForTests(player,
                com.omori.omorimod.followup.FollowUp.FRENZY));
        serverUntil(60, "its run's knife lands on it: it drives it on, and STRANGER covers itself from its cuts to come", player -> {
            var stranger = ChurchStranger.standing();
            if (com.omori.omorimod.followup.HappyFollowUps.phaseForTests(player) == com.omori.omorimod.followup.HappyFollowUps.RUNNING) {
                stranger.invulnerableTime = 0;
                player.attack(stranger);
            }
            return com.omori.omorimod.followup.HappyFollowUps.phaseForTests(player) == com.omori.omorimod.followup.HappyFollowUps.PUSHING
                    && StrangerFight.cocoon().covered();
        });
    }

    /** STRANGER on its feet again at once after a burst, its cacti away. */
    private static void onItsFeet() {
        step(1, () -> {
            StrangerFight.upForTests();
            StrangerFight.cacti().clear();
        });
    }

    /**
     * Over its cocoon, as drawn: its HEART bar, its JUICE bar at what it has left, and the newest number of a JUICE
     * damage over it, {@code takes}. Client.
     */
    private static void numberOverCocoon(String what, int stranger, int takes) {
        var over = com.omori.omorimod.client.stranger.CocoonRenderer.overForTests();
        int shown = com.omori.omorimod.client.DamagePopups.newestForTests(stranger, com.omori.omorimod.popup.Popup.JUICE_DAMAGE);
        LOGGER.info("[OMORITEST] over its cocoon: {}; the number {} (JUICE taken {})", over, shown, takes);
        check("..." + what, over.heart() && over.props() && over.juice() == 999 - takes && shown == takes);
    }

    /** OMORI before it, both whole, feeling {@code emotion}; {@code strong}: its STAB well over 40 of STRANGER's HEART. */
    private static void cocoonReady(String emotion, boolean strong) {
        serverUntil(200, "(its STAB ready again)", player -> com.omori.omorimod.skill.SkillTimers.cooldownTicks(player, Skill.STAB) == 0
                && com.omori.omorimod.skill.SkillTimers.busyTicks(player) == 0);
        serverCheck(8, "(OMORI whole before it)", player -> {
            facing(player, 2.2);
            var juice = JuiceUtil.get(player);
            JuiceUtil.setAndSync(player, juice.withCurrent(juice.max()));
            StrangerFight.juiceForTests(com.omori.omorimod.stranger.StrangerConfig.juice());
            if (strong) {
                player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST,
                        600, 2, false, false));
            }
            return true;
        });
        commands(1, "emotion @s " + emotion);
    }

    /** STAB cast at what is before OMORI. */
    private static void castStab(Minecraft mc) {
        step(2, () -> mc.setScreen(new SkillWheelScreen()));
        step(1, () -> press(org.lwjgl.glfw.GLFW.GLFW_KEY_2));
        step(3, () -> net.minecraft.client.KeyMapping.click(mc.options.keyAttack.getKey()));
    }

    /**
     * Its SUNFLOWERS (the user, 2026-12-28), a part of its own (-Psections=church_stranger_sunflowers): one to three,
     * apart, turned to OMORI, shooting petals; a weak blow sways one, a charged one cuts it; dried, they shake little ones
     * out that make for STRANGER and give it back HEART and JUICE.
     */
    private static void strangersSunflowers(Minecraft mc) {
        section("church_stranger_sunflowers");
        onItsStage();
        int[] juice = new int[1];
        StrangerSunflower[] one = new StrangerSunflower[2];
        serverCheck(20, "(STRANGER amid the stage, OMORI before it: three sunflowers)", player -> {
            sunflowersSetUp(player);
            SunflowerPatch.countForTests = 3;
            StrangerFight.sunflowersForTests();
            juice[0] = JuiceUtil.get(ChurchStranger.standing()).current();
            StrangerFight.stillForTests = false;
            return true;
        });
        serverCheck(2, "STRANGER calls its sunflowers: three, apart, on the stage, for 50 of its JUICE", player -> {
            StrangerFight.stillForTests = true;
            var flowers = StrangerFight.sunflowers().flowers();
            double nearest = 99;
            for (var a : flowers) {
                for (var b : flowers) {
                    if (a != b) {
                        nearest = Math.min(nearest, a.distanceTo(b));
                    }
                }
            }
            LOGGER.info("[OMORITEST] {} sunflowers, nearest two {} apart", flowers.size(), nearest);
            AABB stage = StrangerFight.stage();
            return flowers.size() == 3 && nearest >= SunflowerPatch.APART / 2 && flowers.stream().noneMatch(StrangerSunflower::dry)
                    && flowers.stream().allMatch(f -> stage.contains(f.getX(), stage.minY + 1, f.getZ()))
                    && JuiceUtil.get(ChurchStranger.standing()).current() == juice[0] - com.omori.omorimod.stranger.StrangerDuel.COST;
        });
        // (Seen coming up, from over the stage.)
        commands(1, "gamemode creative");
        step(1, () -> mc.options.hideGui = true);
        serverCheck(1, "(over the stage)", player -> {
            dryCamera(player, ChurchStranger.standing().position());
            return true;
        });
        for (int i = 0; i < 8; i++) {
            int frame = i;
            step(4, () -> screenshot(String.format("omoritest_sun_rise_%02d.png", frame)));
        }
        commands(1, "gamemode survival");
        step(1, () -> mc.options.hideGui = false);
        serverCheck(20, "(OMORI back before it, resistant)", player -> {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
            sunflowersSetUp(player);
            return true;
        });
        serverUntil(60, "their heads turn to OMORI", player -> StrangerFight.sunflowers().flowers().stream().allMatch(f -> {
            Vec3 to = player.getEyePosition().subtract(f.position().add(0, StrangerSunflower.HEAD, 0)).normalize();
            return StrangerSunflower.way(f.lookYaw(), f.lookPitch()).dot(to) > 0.96;
        }));
        int[] petals = new int[1];
        step(1, () -> petals[0] = com.omori.omorimod.client.stranger.PetalRenderer.drawnForTests());
        serverUntil(300, "...and shoot petals at it: struck", player -> {
            player.removeEffect(com.omori.omorimod.effect.ModEffects.BLEEDING);
            return player.getHealth() < player.getMaxHealth() - 0.01F;
        });
        step(1, () -> check("...the petals seen (" + (com.omori.omorimod.client.stranger.PetalRenderer.drawnForTests() - petals[0]) + ")",
                com.omori.omorimod.client.stranger.PetalRenderer.drawnForTests() > petals[0]));
        // (A shot seen from where OMORI stands, and from the side of one.)
        serverCheck(1, "(the nearest to the camera's side)", player -> {
            var flower = StrangerFight.sunflowers().flowers().stream()
                    .min(java.util.Comparator.comparingDouble(f -> f.distanceToSqr(player))).orElse(null);
            one[0] = flower;
            Vec3 to = player.position().subtract(flower.position()).multiply(1, 0, 1).normalize();
            Vec3 side = new Vec3(-to.z, 0, to.x);
            // (From its side and a little before it: its head turned to OMORI is still.)
            Vec3 aim = flower.position().add(to.scale(1.0));
            Vec3 at = onStage(flower.position().add(to.scale(1.8)).add(side.scale(3.2)), aim);
            player.getAbilities().invulnerable = true;
            player.onUpdateAbilities();
            player.connection.teleport(at.x, flower.getY(), at.z, yawTo(aim.subtract(at)), -18);
            return true;
        });
        step(1, () -> mc.options.hideGui = true);
        serverUntil(160, "(its head drawn back)", player -> one[0].age() - one[0].actAt() <= 1);
        for (int i = 0; i < 18; i++) {
            int frame = i;
            step(2, () -> screenshot(String.format("omoritest_sun_shot_%02d.png", frame)));
        }
        // (And the whole of a shot from its side: drawn back, then snapping forward with each petal.)
        commands(1, "gamemode creative");
        serverCheck(10, "(a shot seen from its side)", player -> {
            var flower = one[0];
            Vec3 ahead = StrangerSunflower.way(flower.lookYaw(), 0).multiply(1, 0, 1).normalize();
            Vec3 side = new Vec3(-ahead.z, 0, ahead.x);
            flower.lureForTests(flower.position().add(ahead.scale(8)).add(0, 1.1, 0));
            Vec3 aim = flower.position().add(ahead), at = onStage(aim.add(side.scale(3.8)), aim);
            flies(player, at.x, flower.getY() + 0.9, at.z, yawTo(aim.subtract(at)), 4);
            return true;
        });
        serverUntil(160, "(its head drawn back, from the side)", player -> one[0].age() - one[0].actAt() <= 1);
        for (int i = 0; i < 16; i++) {
            int frame = i;
            step(2, () -> screenshot(String.format("omoritest_sun_aside_%02d.png", frame)));
        }
        serverCheck(1, "(no lure)", player -> {
            one[0].lureForTests(null);
            return true;
        });
        // (Petals across the view, from the side.)
        commands(1, "gamemode creative");
        serverCheck(10, "(petals across the camera)", player -> {
            var flower = one[0];
            Vec3 ahead = Vec3.directionFromRotation(0, player.getYRot()), right = new Vec3(-ahead.z, 0, ahead.x);
            Vec3 from = player.getEyePosition().add(ahead.scale(2.2)).add(right.scale(-2.6)).add(0, -0.3, 0);
            for (int i = 0; i < 3; i++) {
                StrangerFight.sunflowers().petalForTests(ChurchStranger.standing(), from.add(0, i * 0.35 - 0.3, i * 0.2), right);
            }
            return flower != null;
        });
        for (int i = 0; i < 6; i++) {
            int frame = i;
            step(1, () -> screenshot(String.format("omoritest_sun_petal_%02d.png", frame)));
        }
        commands(1, "gamemode survival");
        step(1, () -> mc.options.hideGui = false);
        serverCheck(1, "(OMORI hurtable again)", player -> {
            player.getAbilities().flying = false;
            player.getAbilities().invulnerable = false;
            player.onUpdateAbilities();
            return true;
        });
        // A weak blow only sways it; a charged one cuts it.
        serverCheck(20, "(beside one: a blow with no charge)", player -> {
            sunflowersSetUp(player);
            var flower = one[0];
            Vec3 at = onStage(flower.position().add(flower.position().subtract(ChurchStranger.standing().position()).multiply(1, 0, 1)
                    .normalize().scale(-1.6)), flower.position());
            player.connection.teleport(at.x, flower.getY(), at.z, yawTo(flower.position().subtract(at)), -20);
            player.resetAttackStrengthTicker();
            player.attack(flower);
            return !flower.cut();
        });
        serverCheck(40, "...only sways it", player -> !one[0].cut() && !one[0].isRemoved());
        serverCheck(1, "a charged blow cuts it", player -> {
            player.attack(one[0]);
            return one[0].cut();
        });
        step(30, () -> check("...seen falling (" + com.omori.omorimod.client.stranger.SunflowerRenderer.fallenForTests() + ")",
                com.omori.omorimod.client.stranger.SunflowerRenderer.fallenForTests() > 0));
        serverUntil(60, "...and it is gone", player -> one[0].isRemoved());
        // (Its fall from the side.)
        commands(1, "gamemode creative");
        step(1, () -> mc.options.hideGui = true);
        serverCheck(1, "(another, seen from its side)", player -> {
            var flower = StrangerFight.sunflowers().flowers().get(0);
            one[0] = flower;
            Vec3 way = StrangerSunflower.way(flower.lookYaw(), 0).multiply(1, 0, 1).normalize();
            Vec3 side = new Vec3(-way.z, 0, way.x);
            Vec3 at = onStage(flower.position().add(side.scale(4.2)), flower.position());
            flies(player, at.x, flower.getY() + 1.0, at.z, yawTo(flower.position().subtract(at)), 6);
            return true;
        });
        step(20, () -> screenshot("omoritest_sun_side.png"));
        serverCheck(1, "(cut)", player -> {
            one[0].cut(player.serverLevel(), one[0].lookYaw());
            return true;
        });
        for (int i = 0; i < 12; i++) {
            int frame = i;
            step(3, () -> screenshot(String.format("omoritest_sun_cut_%02d.png", frame)));
        }
        serverCheck(1, "the last stands its 40 seconds", player -> {
            var flower = StrangerFight.sunflowers().flowers().stream().filter(f -> !f.cut()).findFirst().orElse(null);
            one[0] = flower;
            return flower != null && flower.sinksAt() == StrangerSunflower.RISES + StrangerSunflower.STANDS
                    && StrangerSunflower.STANDS == 800;
        });
        serverCheck(1, "(seen close, from before its face; then into the floor)", player -> {
            var flower = one[0];
            if (flower == null) {
                return false;
            }
            Vec3 way = StrangerSunflower.way(flower.lookYaw(), 0).multiply(1, 0, 1).normalize();
            Vec3 at = onStage(flower.position().add(way.scale(2.9)), flower.position());
            flies(player, at.x, flower.getY() + 0.8, at.z, yawTo(flower.position().subtract(at)), 2);
            return true;
        });
        step(20, () -> screenshot("omoritest_sun_face.png"));
        serverCheck(1, "(sinking)", player -> {
            if (one[0] != null) {
                one[0].sink();
            }
            return one[0] != null;
        });
        step(10, () -> screenshot("omoritest_sun_sink.png"));
        serverUntil(60, "...into the floor, gone", player -> one[0] != null && one[0].isRemoved());

        // Dried: they shake little ones out, which make for STRANGER.
        commands(1, "gamemode survival");
        step(1, () -> mc.options.hideGui = false);
        int[] littleDrawn = new int[1];
        serverCheck(20, "(its second phase: three dried ones)", player -> {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
            StrangerFight.sunflowers().flowers().forEach(net.minecraft.world.entity.Entity::discard);
            sunflowersSetUp(player);
            StrangerFight.dryForTests();
            SunflowerPatch.countForTests = 3;
            StrangerFight.sunflowersForTests();
            StrangerFight.stillForTests = false;
            return true;
        });
        step(1, () -> littleDrawn[0] = com.omori.omorimod.client.stranger.LittleOneRenderer.drawnForTests());
        float[] yaws = new float[3];
        serverCheck(2, "...dried, and darker", player -> {
            StrangerFight.stillForTests = true;
            var flowers = StrangerFight.sunflowers().flowers();
            for (int i = 0; i < flowers.size() && i < yaws.length; i++) {
                yaws[i] = flowers.get(i).lookYaw();
            }
            return flowers.size() == 3 && flowers.stream().allMatch(StrangerSunflower::dry);
        });
        // (The user's: nothing the first 8 seconds. A shake or a turned head before then keeps this false for good.)
        serverUntil(200, "...nothing their first 8 seconds: no shake, no little one, their heads as they came up", player -> {
            var flowers = StrangerFight.sunflowers().flowers();
            boolean still = flowers.size() == 3 && StrangerFight.sunflowers().little().isEmpty();
            for (int i = 0; still && i < flowers.size(); i++) {
                var flower = flowers.get(i);
                still = flower.shakesForTests()[0] == 0 && flower.lookYaw() == yaws[i] && flower.lookPitch() == 35;
            }
            return still && flowers.get(0).age() >= StrangerSunflower.DRY_WAKES - 4;
        });
        serverUntil(80, "then they shake and drop LITTLE ONES", player -> !StrangerFight.sunflowers().little().isEmpty());
        serverCheck(30, "...shooting nothing", player -> {
            var petal = player.serverLevel().getEntities(com.omori.omorimod.stranger.StrangerEntities.PETAL.get(), p -> true);
            return petal.isEmpty() && StrangerFight.sunflowers().flowers().stream().allMatch(f -> f.shotForTests() == 0);
        });
        step(1, () -> check("...the little ones seen", com.omori.omorimod.client.stranger.LittleOneRenderer.drawnForTests() > littleDrawn[0]));
        double[] far = new double[1];
        StrangerLittleOne[] crawler = new StrangerLittleOne[1];
        serverUntil(100, "(a little one down on the boards, a way from STRANGER)", player -> {
            var stranger = ChurchStranger.standing();
            crawler[0] = StrangerFight.sunflowers().little().stream()
                    .filter(l -> l.onGround() && l.isAlive() && l.distanceTo(stranger) > 4).findFirst().orElse(null);
            far[0] = crawler[0] == null ? 0 : crawler[0].distanceTo(stranger);
            return crawler[0] != null;
        });
        serverCheck(20, "...makes for STRANGER", player -> {
            double now = crawler[0].distanceTo(ChurchStranger.standing());
            LOGGER.info("[OMORITEST] a little one, {} from STRANGER, {} a second later", far[0], now);
            return crawler[0].isRemoved() || now < far[0] - 0.7;
        });
        // (Their pictures: a dried one close, shaking; the little ones about the floor.)
        commands(1, "gamemode creative");
        step(1, () -> mc.options.hideGui = true);
        serverCheck(1, "(a dried one, from its side)", player -> {
            var flower = StrangerFight.sunflowers().flowers().get(0);
            one[0] = flower;
            Vec3 toward = ChurchStranger.standing().position().subtract(flower.position()).multiply(1, 0, 1).normalize();
            Vec3 side = new Vec3(-toward.z, 0, toward.x);
            Vec3 aim = flower.position().add(toward.scale(1.5)), at = onStage(aim.add(side.scale(4.5)), aim);
            flies(player, at.x, flower.getY() + 1.6, at.z, yawTo(aim.subtract(at)), 18);
            return true;
        });
        for (int i = 0; i < 24; i++) {
            int frame = i;
            step(3, () -> screenshot(String.format("omoritest_sun_dry_%02d.png", frame)));
        }
        serverCheck(1, "(close on a dried one, its head)", player -> {
            var flower = one[0];
            Vec3 way = StrangerSunflower.way(flower.lookYaw(), 0).multiply(1, 0, 1).normalize();
            Vec3 side = new Vec3(-way.z, 0, way.x);
            Vec3 at = onStage(flower.position().add(way.scale(2.4)).add(side.scale(2.0)), flower.position());
            flies(player, at.x, flower.getY() + 1.0, at.z, yawTo(flower.position().subtract(at)), 0);
            return true;
        });
        serverUntil(100, "(a shake begins)", player -> one[0].age() - one[0].actAt() <= 1);
        for (int i = 0; i < 12; i++) {
            int frame = i;
            step(2, () -> screenshot(String.format("omoritest_sun_shake_%02d.png", frame)));
        }
        serverCheck(1, "(close on a little one)", player -> {
            var little = StrangerFight.sunflowers().little().stream().filter(l -> l.onGround() && l.isAlive())
                    .max(java.util.Comparator.comparingDouble(l -> l.distanceToSqr(ChurchStranger.standing()))).orElse(null);
            crawler[0] = little;
            if (little == null) {
                return false;
            }
            little.setNoAi(true);
            Vec3 at = onStage(little.position().add(0.9, 0, 0.9), little.position());
            flies(player, at.x, little.getY() - 0.6, at.z, yawTo(little.position().subtract(at)), 34);
            return true;
        });
        step(20, () -> screenshot("omoritest_sun_little.png"));
        serverCheck(1, "(its AI back)", player -> {
            if (crawler[0] != null) {
                crawler[0].setNoAi(false);
            }
            return true;
        });
        // Touching STRANGER: 20 of its HEART and 50 of its JUICE back, and gone.
        float[] heart = new float[1];
        commands(1, "gamemode survival");
        step(1, () -> mc.options.hideGui = false);
        serverCheck(10, "(STRANGER at 500 HEART and 300 JUICE, a little one brought to it)", player -> {
            player.getAbilities().flying = false;
            player.getAbilities().invulnerable = true;
            player.onUpdateAbilities();
            var stranger = ChurchStranger.standing();
            StrangerFight.sunflowers().flowers().forEach(net.minecraft.world.entity.Entity::discard);
            StrangerFight.sunflowers().little().forEach(net.minecraft.world.entity.Entity::discard);
            stranger.setHealth(500);
            StrangerFight.juiceForTests(300);
            var little = com.omori.omorimod.stranger.StrangerEntities.LITTLE_ONE.get().create(player.serverLevel());
            little.moveTo(stranger.getX() + 0.4, stranger.getY(), stranger.getZ(), 0, 0);
            StrangerFight.sunflowers().adoptForTests(stranger, little);
            crawler[0] = little;
            return true;
        });
        serverUntil(10, "it touches STRANGER: 520 HEART, 350 JUICE, and it is gone", player -> {
            var stranger = ChurchStranger.standing();
            LOGGER.info("[OMORITEST] HEART {} JUICE {}", stranger.getHealth(), JuiceUtil.get(stranger).current());
            return stranger.getHealth() == 520 && JuiceUtil.get(stranger).current() == 350 && crawler[0].isRemoved();
        });
        serverCheck(1, "(a little one by OMORI)", player -> {
            var stranger = ChurchStranger.standing();
            AABB stage = StrangerFight.stage();
            var little = com.omori.omorimod.stranger.StrangerEntities.LITTLE_ONE.get().create(player.serverLevel());
            little.moveTo(player.getX() + 1.2, stage.minY, player.getZ(), 0, 0);
            StrangerFight.sunflowers().adoptForTests(stranger, little);
            crawler[0] = little;
            return true;
        });
        int[] clams = new int[1];
        serverCheck(20, "any blow finishes it, half a little one's size", player -> {
            clams[0] = com.omori.omorimod.clams.ClamsUtil.get(player);
            player.attack(crawler[0]);
            return !crawler[0].isAlive() && crawler[0].getBbWidth() < 0.5F && crawler[0].getBbHeight() < 0.4F;
        });
        serverUntil(60, "...gone", player -> crawler[0].isRemoved());
        serverCheck(2, "...and nothing had of it: no CLAMS, no experience, no drops", player -> {
            AABB about = player.getBoundingBox().inflate(6);
            var orbs = player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, about);
            var drops = player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, about);
            LOGGER.info("[OMORITEST] CLAMS {} to {}, {} orbs, {} drops", clams[0], com.omori.omorimod.clams.ClamsUtil.get(player),
                    orbs.size(), drops.size());
            return com.omori.omorimod.clams.ClamsUtil.get(player) == clams[0] && orbs.isEmpty() && drops.isEmpty();
        });
        // No more than a few of them about at once.
        serverCheck(1, "(dried ones again, and their little ones left to gather)", player -> {
            sunflowersSetUp(player);
            var stranger = ChurchStranger.standing();
            stranger.setHealth(999);
            SunflowerPatch.countForTests = 3;
            StrangerFight.sunflowersForTests();
            StrangerFight.stillForTests = false;
            return true;
        });
        int[] most = new int[1];
        serverCheck(2, "(three)", player -> {
            StrangerFight.stillForTests = true;
            return StrangerFight.sunflowers().flowers().size() == 3;
        });
        serverUntil(480, "several shakes later, no more than " + SunflowerPatch.MOST_LITTLE + " about at once", player -> {
            StrangerFight.sunflowers().little().forEach(l -> l.setNoAi(true));
            most[0] = Math.max(most[0], StrangerFight.sunflowers().little().size());
            int shakes = StrangerFight.sunflowers().flowers().stream().mapToInt(f -> f.shakesForTests()[0]).sum();
            LOGGER.debug("[OMORITEST] {} little ones, {} shakes", most[0], shakes);
            return shakes >= 12 && most[0] <= SunflowerPatch.MOST_LITTLE && most[0] >= 5;
        });
        step(1, () -> screenshot("omoritest_sun_many.png"));
        serverCheck(1, "(the fight over: beaten)", player -> {
            var stranger = ChurchStranger.standing();
            stranger.setHealth(1);
            stranger.invulnerableTime = 0;
            stranger.hurt(player.damageSources().playerAttack(player), 10000);
            return StrangerFight.falling() && StrangerFight.sunflowers().little().isEmpty()
                    && StrangerFight.sunflowers().flowers().stream().allMatch(f -> f.sinksAt() <= f.age() + 1);
        });
        serverUntil(60, "...its sunflowers back into the floor", player -> StrangerFight.sunflowers().flowers().isEmpty());

        // Out of its egg too.
        commands(1, "vastforest church reset", "blackspace @s reset", "gamemode survival",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 -90 10");
        serverUntil(120, "(its stage left)", player -> {
            StrangerFight.stillForTests = true;
            return ChurchStranger.standing() == null && com.omori.omorimod.headspace.LooseStranger.standing() == null;
        });
        serverCheck(1, "(its egg on the grass)", player -> {
            var egg = new ItemStack(ModItems.STRANGER_SPAWN_EGG.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, egg);
            var hit = new BlockHitResult(new Vec3(1003.5, -60, 1000.5), Direction.UP, new BlockPos(1003, -61, 1000), false);
            var result = player.gameMode.useItemOn(player, player.serverLevel(), egg, InteractionHand.MAIN_HAND, hit);
            return result.consumesAction() && com.omori.omorimod.headspace.LooseStranger.standing() != null;
        });
        serverUntil(80, "...it fights", player -> com.omori.omorimod.headspace.LooseStranger.standing() != null
                && com.omori.omorimod.headspace.LooseStranger.standing().fights());
        serverCheck(20, "(its sunflowers out there)", player -> {
            player.getAbilities().invulnerable = true;
            player.onUpdateAbilities();
            com.omori.omorimod.headspace.LooseStranger.standing().moveTo(1003.5, -60, 1000.5);
            player.connection.teleport(1010.5, -60, 1000.5, 90, 0);
            SunflowerPatch.countForTests = 3;
            StrangerFight.sunflowersForTests();
            StrangerFight.stillForTests = false;
            return true;
        });
        serverCheck(2, "out of the stage, its sunflowers on the grass", player -> {
            StrangerFight.stillForTests = true;
            var flowers = StrangerFight.sunflowers().flowers();
            LOGGER.info("[OMORITEST] {} sunflowers out of the stage", flowers.size());
            // (On the ground, whatever it is made of there: an earlier part's steps may be about.)
            return flowers.size() >= 2 && flowers.stream().allMatch(f -> {
                var under = BlockPos.containing(f.getX(), f.getY() - 0.05, f.getZ());
                return !player.serverLevel().getBlockState(under).getCollisionShape(player.serverLevel(), under).isEmpty();
            });
        });
        step(30, () -> screenshot("omoritest_sun_egg.png"));
        serverCheck(1, "(its knees: beaten)", player -> {
            player.getAbilities().invulnerable = false;
            player.onUpdateAbilities();
            var stranger = com.omori.omorimod.headspace.LooseStranger.standing();
            stranger.setHealth(1);
            stranger.invulnerableTime = 0;
            stranger.hurt(player.damageSources().playerAttack(player), 10000);
            return StrangerFight.falling();
        });
        serverUntil(60, "the egg's beaten goes", player -> com.omori.omorimod.headspace.LooseStranger.standing() == null);
        step(1, () -> {
            mc.options.hideGui = false;
            SunflowerPatch.countForTests = 0;
            com.omori.omorimod.stranger.StrangerDuel.chanceForTests = -1;
            StrangerFight.stillForTests = false;
            StrangerFight.holdForTests = false;
        });
        commands(1, "blackspace @s reset", "effect clear @s");
    }

    /** STRANGER still amid the stage, whole; OMORI seven blocks before it, whole and resistant. */
    private static void sunflowersSetUp(net.minecraft.server.level.ServerPlayer player) {
        player.setHealth(player.getMaxHealth());
        player.removeAllEffects();
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 2400, 3,
                false, false));
        var stranger = ChurchStranger.standing();
        AABB stage = StrangerFight.stage();
        stranger.moveTo(stage.getCenter().x, stage.minY, stage.getCenter().z, 180, 0);
        stranger.setHealth(999);
        player.connection.teleport(stage.getCenter().x, stage.minY, stage.getCenter().z - 7, 0, -5);
    }

    /**
     * A spot for the test camera (or OMORI) kept on the stage, its map ending there (off it, STRANGER would see no one and
     * begin again, its sunflowers with it): past {@code of} to its other side if off it, and in from the edge.
     */
    private static Vec3 onStage(Vec3 at, Vec3 of) {
        AABB stage = StrangerFight.stage();
        double x0 = stage.minX + 1, x1 = stage.maxX - 1, z0 = stage.minZ + 1, z1 = stage.maxZ - 1;
        if (at.x < x0 || at.x > x1 || at.z < z0 || at.z > z1) {
            at = new Vec3(2 * of.x - at.x, at.y, 2 * of.z - at.z);
        }
        return new Vec3(Math.clamp(at.x, x0, x1), at.y, Math.clamp(at.z, z0, z1));
    }

    /** The test camera over the stage, south of {@code of}, looking down at it. */
    private static void dryCamera(net.minecraft.server.level.ServerPlayer player, Vec3 of) {
        AABB stage = StrangerFight.stage();
        flies(player, of.x, stage.minY + 7.5, of.z - 9, 0, 40);
    }

    /** A row's middle. */
    private static Vec3 dryRow(com.omori.omorimod.stranger.Tulips.Row row) {
        Vec3 sum = Vec3.ZERO;
        for (Vec3 tulip : row.tulips()) {
            sum = sum.add(tulip);
        }
        return sum.scale(1.0 / Math.max(1, row.tulips().size()));
    }

    /**
     * Under half its HEART (the user, 2026-12-28), a part of its own (-Psections=church_stranger_phase2): see
     * {@link #strangersSecondHalf}.
     */

    private static void strangersPhaseTwo(Minecraft mc) {
        section("church_stranger_phase2");
        onItsStage();
        strangersSecondHalf(mc);
        step(1, () -> {
            com.omori.omorimod.stranger.StrangerDuel.chanceForTests = -1;
            StrangerFight.stillForTests = false;
            StrangerFight.holdForTests = false;
        });
        commands(1, "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(1, "vastforest church reset", "blackspace @s reset", "effect clear @s");
    }

    /** What of its music this client hears (client/stranger/StrangerMusicClient). */
    private static String music() {
        return com.omori.omorimod.client.stranger.StrangerMusicClient.stateForTests();
    }

    /** Whether the corner's box is up with that song: a purple record, nobody's name under it. */
    private static boolean boxOf(String title) {
        return title.equals(com.omori.omorimod.client.NowPlaying.shownForTests()) && com.omori.omorimod.client.NowPlaying.composerShownForTests() == null
                && com.omori.omorimod.client.NowPlaying.originalShownForTests() == null
                && "textures/gui/now_playing/vinyl_purple.png".equals(com.omori.omorimod.client.NowPlaying.vinylShownForTests());
    }

    /** Seconds that song's file lasts, read whole by the game's own decoder. */
    private static double seconds(Minecraft mc, String file) {
        try (var in = mc.getResourceManager().open(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("omori", "sounds/music/" + file + ".ogg"));
             var ogg = new net.minecraft.client.sounds.JOrbisAudioStream(in)) {
            long samples = 0;
            for (int n; (n = ogg.read(1 << 18).remaining()) > 0; ) {
                samples += n / 2 / ogg.getFormat().getChannels();
            }
            return samples / (double) ogg.getFormat().getSampleRate();
        } catch (java.io.IOException e) {
            LOGGER.error("[OMORITEST] {}", file, e);
            return 0;
        }
    }

    /**
     * Its fight's music (the user, 2026-12-31: "duelo para la fase 1 y dominium que empezara a soner justo cuando stranger
     * diga im so tired en la fase 2 [...] en un disco color morado [...] no necesitan tampoco nombre de autor"), a part of
     * its own (-Psections=church_stranger_music): one from the fight's start, cut off by the black its STAB comes in; the
     * other with that line; gone with whoever leaves; from its beginning again in another fight, out of its egg too.
     */
    private static void strangersMusic(Minecraft mc) {
        section("church_stranger_music");
        step(1, () -> {
            double duelo = seconds(mc, "duelo"), dominium = seconds(mc, "dominium");
            check(String.format(java.util.Locale.ROOT, "its two songs, read whole by the game: %.2f and %.2f seconds, as their box says", duelo, dominium),
                    Math.abs(duelo - 248) < 0.05 && Math.abs(dominium - 243.2) < 0.05);
        });
        onItsStage();
        until(10, "its fight begun: \"Duelo\" sounding, its name in the corner, its record purple, nobody's name with it",
                () -> "duelo".equals(music()) && boxOf("Duelo"));
        step(14, () -> screenshot("omoritest_stranger_duelo.png"));
        step(60, () -> check("...its box away by itself, the song going on (" + music() + ")",
                com.omori.omorimod.client.NowPlaying.shownForTests() == null && "duelo".equals(music())));
        step(1, () -> mc.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true)));
        step(14, () -> {
            check("...its name in the pause menu too", boxOf("Duelo"));
            screenshot("omoritest_stranger_duelo_pause.png");
            mc.setScreen(null);
        });
        serverCheck(5, "(its finale)", player -> {
            facing(player, 2);
            StrangerFight.finaleForTests(player);
            return true;
        });
        until(40, "OMORI held, FURIOUS: \"Duelo\" away", () -> "quiet".equals(music()));
        step(0, () -> {
            int t = com.omori.omorimod.client.StrangerDuelClient.finaleForTests();
            check("...by the time the screen is black (tick " + t + " of " + com.omori.omorimod.stranger.StrangerDuel.BLACK_AT + ")",
                    t >= 8 && t <= com.omori.omorimod.stranger.StrangerDuel.BLACK_AT + 2);
        });
        until(120, "\"Please stop it...\"", () -> com.omori.omorimod.client.StrangerDuelClient.saidForTests() == 1);
        step(30, () -> check("...no song yet; read", "quiet".equals(music())
                && com.omori.omorimod.client.StrangerDuelClient.pressForTests(org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE)));
        int[] at = {0, -1, -1};
        until(20, "\"I'm so tired\": \"Dominium\"", () -> {
            at[0]++;
            if (at[1] < 0 && com.omori.omorimod.client.StrangerDuelClient.saidForTests() == 2) {
                at[1] = at[0];
            }
            if (at[2] < 0 && "dominium".equals(music())) {
                at[2] = at[0];
            }
            return at[1] >= 0 && at[2] >= 0;
        });
        step(0, () -> check("...the one as the other begins (" + (at[2] - at[1]) + " ticks between them)", at[1] >= 0 && Math.abs(at[2] - at[1]) <= 1));
        step(5, () -> screenshot("omoritest_stranger_dominium_up.png"));
        step(14, () -> {
            var place = com.omori.omorimod.client.NowPlaying.drawnForTests();
            check("...its name in the corner, its record purple, nobody's name with it", boxOf("Dominium"));
            check("...over the line's box and its face, not on them (" + java.util.Arrays.toString(place) + ")",
                    !com.omori.omorimod.client.NowPlaying.onALineForTests() && place[4] > 40 && place[1] > 60
                            && com.omori.omorimod.client.StrangerDuelClient.saidForTests() == 2);
            screenshot("omoritest_stranger_dominium.png");
        });
        step(16, () -> check("...read", com.omori.omorimod.client.StrangerDuelClient.pressForTests(org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE)));
        step(14, () -> {
            var place = com.omori.omorimod.client.NowPlaying.drawnForTests();
            check("...then back down where it always is (" + java.util.Arrays.toString(place) + ")", boxOf("Dominium") && place[4] == 0);
            screenshot("omoritest_stranger_dominium_down.png");
        });
        serverUntil(140, "(its second phase)", player -> StrangerFight.dry() && StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.NONE);
        step(10, () -> check("...\"Dominium\" going on in it (" + music() + ", " + com.omori.omorimod.client.stranger.StrangerMusicClient.playedForTests()
                + " ticks)", "dominium".equals(music()) && com.omori.omorimod.client.stranger.StrangerMusicClient.playedForTests() > 60));
        commands(1, "vastforest church reset", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 -90 10",
                "execute in minecraft:overworld run fill 994 -60 994 1014 -56 1006 air", "time set day");
        until(30, "the stage left: fading away", () -> "fading".equals(music()));
        until(80, "...and gone", () -> "none".equals(music()));
        // Out of its egg, on any ground: "Duelo", from its beginning.
        serverUntil(120, "(nothing of it left)", player -> {
            StrangerFight.stillForTests = true;
            return ChurchStranger.standing() == null && com.omori.omorimod.headspace.LooseStranger.standing() == null;
        });
        serverCheck(1, "(its egg on the ground)", player -> {
            player.getAbilities().invulnerable = true;
            player.onUpdateAbilities();
            var egg = new ItemStack(ModItems.STRANGER_SPAWN_EGG.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, egg);
            var hit = new BlockHitResult(new Vec3(1003.5, -60, 1000.5), Direction.UP, new BlockPos(1003, -61, 1000), false);
            return player.gameMode.useItemOn(player, player.serverLevel(), egg, InteractionHand.MAIN_HAND, hit).consumesAction()
                    && com.omori.omorimod.headspace.LooseStranger.standing() != null;
        });
        until(100, "out of its egg: \"Duelo\" as it begins to fight", () -> "duelo".equals(music())
                && com.omori.omorimod.client.stranger.StrangerMusicClient.playedForTests() < 20);
        serverCheck(20, "(sixty blocks off)", player -> {
            player.connection.teleport(940.5, -60, 1000.5, -90, 0);
            return true;
        });
        until(30, "...away from it: fading", () -> "fading".equals(music()));
        until(80, "...and gone", () -> "none".equals(music()));
        serverCheck(1, "(put away)", player -> {
            var one = com.omori.omorimod.headspace.LooseStranger.standing();
            if (one != null) {
                com.omori.omorimod.headspace.LooseStranger.gone();
            }
            player.getAbilities().invulnerable = false;
            player.onUpdateAbilities();
            StrangerFight.stillForTests = false;
            StrangerFight.holdForTests = false;
            com.omori.omorimod.stranger.StrangerDuel.chanceForTests = -1;
            return true;
        });
        commands(1, "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0", "effect clear @s");
    }

    /**
     * Its second phase's JUICE spent (the user, 2026-12-30), a part of its own (-Psections=church_stranger_drained): no
     * cacti, down on its hands and knees, shaking, no parry, a quarter of each hit under its SOMETHING's tendrils; LITTLE
     * ONES digging out to it, a SOMETHING or two after OMORI; its slow remedy to 250 of JUICE, or none, and up.
     */
    private static void strangersDrained(Minecraft mc) {
        section("church_stranger_drained");
        onItsStage();
        float[] in = new float[1];
        step(1, () -> net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, false,
                net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent.class, event -> {
                    if (event.getEntity() instanceof com.omori.omorimod.headspace.StrangerPlayer) {
                        in[0] = event.getAmount();
                    }
                }));
        // (Its LITTLE ONES held where they come out while looked at, so none reaches it before its turn.)
        boolean[] held = {false};
        step(1, () -> net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.tick.EntityTickEvent.Pre.class,
                event -> {
                    if (held[0] && event.getEntity() instanceof com.omori.omorimod.stranger.StrangerLittleOne one) {
                        one.setNoAi(true);
                    }
                }));
        // (Seven LITTLE ONES and two SOMETHINGs, to count.)
        step(1, () -> {
            held[0] = true;
            com.omori.omorimod.stranger.StrangerCall.littleForTests = 7;
            com.omori.omorimod.stranger.StrangerCall.somethingsForTests = 2;
        });
        serverCheck(10, "(OMORI before it, not to be hurt)", player -> {
            facing(player, 3);
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE,
                    2400, 4, false, false));
            return true;
        });
        step(1, StrangerFight::dryForTests);
        step(20, () -> {
            StrangerFight.stillForTests = false;
            StrangerFight.juiceForTests(10);
        });
        serverUntil(600, "with no JUICE left for a skill, its brain calls no cacti: down on its hands and knees",
                player -> StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.DRAINED);
        step(1, () -> check("...not one cactus called", !StrangerFight.cacti().any()));
        // (The boards' dust, as its feet raise it: what digs up out of the floor throws it up (the user, 2026-12-30).)
        int[] dust = new int[1];
        step(1, () -> dust[0] = com.omori.omorimod.client.StageDustParticle.madeForTests());
        step(3, () -> {
        });
        commands(1, "gamemode creative");
        step(1, () -> mc.options.hideGui = true);
        serverCheck(1, "(in front of it)", player -> {
            viewOf(player, 0.6, 2.8, 0.1, 14);
            return true;
        });
        for (int at : new int[]{2, 6, 9}) {
            step(at == 2 ? 2 : at == 6 ? 4 : 3, () -> screenshot("omoritest_drained_falls_" + at + ".png"));
        }
        step(14, () -> screenshot("omoritest_drained_front.png"));
        step(1, () -> {
            float[] v = com.omori.omorimod.client.StrangerDuelClient.channelsForTests(strangerId(mc));
            check("...bent over its hands, its knees on the boards", v[com.omori.omorimod.client.FollowUpMotion.TORSO_PITCH] > 1.0F
                    && v[com.omori.omorimod.client.FollowUpMotion.L_KNEE] > 1.4F && v[com.omori.omorimod.client.FollowUpMotion.R_KNEE] > 1.4F);
        });
        serverCheck(1, "(its left side)", player -> {
            viewOf(player, 3.0, 0.3, 0.1, 14);
            return true;
        });
        step(6, () -> screenshot("omoritest_drained_side.png"));
        serverCheck(1, "...seven LITTLE ONES digging up, apart, at some distance, and two common SOMETHINGs of its level", player -> {
            var little = StrangerFight.called().little();
            var others = StrangerFight.called().somethings();
            var stranger = ChurchStranger.standing();
            LOGGER.info("[OMORITEST] called: {} LITTLE ONES at {}; SOMETHINGs {}", little.size(),
                    little.stream().map(l -> String.format("%.1f", l.position().distanceTo(stranger.position()))).toList(),
                    others.stream().map(s -> s.kind() + " level " + s.omoriLevel()).toList());
            return little.size() >= 3 && others.size() >= 1 && others.stream().allMatch(s -> s.omoriLevel() == 45);
        });
        serverCheck(1, "(from above, to see them come)", player -> {
            viewOf(player, 0.5, 8.5, 4.0, 30);
            return true;
        });
        for (int at : new int[]{10, 22, 36}) {
            step(at == 10 ? 6 : at == 22 ? 12 : 14, () -> screenshot("omoritest_drained_digging_" + at + ".png"));
        }
        serverUntil(60, "...all seven and both SOMETHINGs out of the floor", player -> StrangerFight.called().little().size() == 7
                && StrangerFight.called().somethings().size() == 2
                && StrangerFight.called().somethings().stream().noneMatch(Mob::isNoAi));
        step(4, () -> screenshot("omoritest_drained_out.png"));
        step(1, () -> check("...the dust of the boards thrown up as they dug (" + (com.omori.omorimod.client.StageDustParticle.madeForTests()
                - dust[0]) + " bits)", com.omori.omorimod.client.StageDustParticle.madeForTests() - dust[0] > 200));
        step(1, () -> check("...its SOMETHING's tendrils over it",
                com.omori.omorimod.client.stranger.LashRenderer.archesForTests() == 3));

        serverCheck(1, "(its front again, near)", player -> {
            viewOf(player, 1.6, 2.2, 0.3, 16);
            return true;
        });
        step(6, () -> screenshot("omoritest_drained_tendrils.png"));
        serverCheck(1, "(behind it)", player -> {
            viewOf(player, 0.8, -2.6, 0.6, 20);
            return true;
        });
        step(6, () -> screenshot("omoritest_drained_back.png"));
        commands(1, "gamemode survival");
        step(1, () -> mc.options.hideGui = false);
        serverCheck(10, "(OMORI before it)", player -> {
            facing(player, 2);
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE,
                    2400, 4, false, false));
            return true;
        });
        step(1, () -> com.omori.omorimod.stranger.StrangerDuel.chanceForTests = 1);
        serverCheck(30, "...no parry, and under its tendrils a quarter of OMORI's hit gets to it", player -> takes(player, in, 0.1F)
                && StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.DRAINED);
        step(1, () -> com.omori.omorimod.stranger.StrangerDuel.chanceForTests = 0);
        // Two LITTLE ONES left to reach it (the rest beaten): not enough to 250, its slow remedy.
        serverCheck(1, "(five of them beaten, two let go; at 300 HEART)", player -> {
            var little = List.copyOf(StrangerFight.called().little());
            held[0] = false;
            little.forEach(one -> one.setNoAi(false));
            // (Killed outright: a HAPPY or MANIC OMORI's knife can miss.)
            for (int i = 2; i < little.size(); i++) {
                little.get(i).kill();
            }
            ChurchStranger.standing().setHealth(300);
            return true;
        });
        int[] healed = new int[1];
        serverUntil(400, "the two left reach it, healing it; then its HERBAL REMEDY, slow", player -> {
            healed[0] = JuiceUtil.get(ChurchStranger.standing()).current();
            return StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.HERBAL;
        });
        serverCheck(1, "(in front of it, the slow remedy)", player -> {
            LOGGER.info("[OMORITEST] its JUICE as it takes its remedy: {}; its HEART {}", healed[0],
                    ChurchStranger.standing().getHealth());
            viewOf(player, 0.6, 2.8, 0.1, 12);
            return true;
        });
        for (int at : new int[]{4, 12, 24}) {
            step(at == 4 ? 3 : at == 12 ? 8 : 12, () -> screenshot("omoritest_drained_eats_" + at + ".png"));
        }
        float[] heart = new float[1];
        serverCheck(1, "(its HEART then)", player -> {
            heart[0] = ChurchStranger.standing().getHealth();
            return true;
        });
        serverUntil(80, "...its JUICE up to 250 by it, no HEART healed, and up to its feet", player -> {
            var stranger = ChurchStranger.standing();
            return StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.RISE
                    && JuiceUtil.get(stranger).current() == 250 && stranger.getHealth() == heart[0];
        });
        step(8, () -> screenshot("omoritest_drained_rises.png"));
        serverUntil(60, "...standing again, its tendrils gone", player -> StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.NONE);
        step(12, () -> {
            check("...worn out on its feet, nothing over it", com.omori.omorimod.client.StrangerDuelClient.wearyForTests(strangerId(mc))
                    && com.omori.omorimod.client.stranger.LashRenderer.archesForTests() == 0);
            screenshot("omoritest_drained_stands.png");
        });
        serverCheck(1, "(its SOMETHINGs still after OMORI)", player -> StrangerFight.called().somethings().size() == 2
                && StrangerFight.called().somethings().stream().allMatch(s -> s.getTarget() == player));
        // Down again: enough of its LITTLE ONES to 250: no remedy, up without it. Never more than two SOMETHINGs.
        step(1, () -> {
            held[0] = true;
            StrangerFight.stillForTests = true;
            StrangerFight.juiceForTests(0);
            StrangerFight.exhaustForTests();
        });
        serverUntil(80, "down again: its LITTLE ONES called; still two SOMETHINGs, no more", player -> StrangerFight.called().little().size() == 7
                && StrangerFight.called().somethings().size() == 2);
        serverCheck(1, "(given back 300 of JUICE, and all its LITTLE ONES beaten)", player -> {
            StrangerFight.juiceForTests(300);
            for (var one : List.copyOf(StrangerFight.called().little())) {
                one.kill();
            }
            return true;
        });
        serverUntil(100, "...over 250: no remedy, straight up", player -> {
            var act = StrangerFight.duel().act();
            return act == com.omori.omorimod.stranger.StrangerDuel.Act.HERBAL || act == com.omori.omorimod.stranger.StrangerDuel.Act.RISE;
        });
        serverCheck(1, "...it rose without its remedy", player -> StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.RISE
                && JuiceUtil.get(ChurchStranger.standing()).current() == 300);
        serverUntil(60, "...standing again", player -> StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.NONE);
        // Stuck, a LITTLE ONE digs down and comes up elsewhere; one 20 s on its way and STRANGER gets up without it (the
        // user, 2026-12-30).
        var pair = new com.omori.omorimod.stranger.StrangerLittleOne[2];
        var walls = new java.util.HashMap<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState>();
        long[] from = new long[1];
        step(1, () -> {
            held[0] = false;
            com.omori.omorimod.stranger.StrangerCall.littleForTests = 2;
        });
        serverCheck(10, "(OMORI not to be hurt; down again)", player -> {
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE,
                    2400, 4, false, false));
            from[0] = player.serverLevel().getGameTime();
            StrangerFight.juiceForTests(0);
            StrangerFight.exhaustForTests();
            return true;
        });
        serverUntil(100, "(its two LITTLE ONES out of the floor)", player -> StrangerFight.called().little().size() == 2
                && StrangerFight.called().little().stream().noneMatch(Mob::isNoAi));
        serverCheck(1, "(one walled in; the other cannot walk)", player -> {
            pair[0] = StrangerFight.called().little().get(0);
            pair[1] = StrangerFight.called().little().get(1);
            var level = player.serverLevel();
            var at = pair[0].blockPosition();
            // (In the middle of its square: its eye in a wall would smother it, with its one HEART.)
            pair[0].setPos(at.getX() + 0.5, pair[0].getY(), at.getZ() + 0.5);
            for (var pos : net.minecraft.core.BlockPos.betweenClosed(at.offset(-1, 0, -1), at.offset(1, 1, 1))) {
                if (pos.getX() != at.getX() || pos.getZ() != at.getZ()) {
                    walls.put(pos.immutable(), level.getBlockState(pos));
                    level.setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.BARRIER.defaultBlockState());
                }
            }
            pair[1].getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0);
            return true;
        });
        serverUntil(200, "walled in, it digs down to come up elsewhere", player -> pair[0].burrows() > 0 && !pair[0].isRemoved());
        serverCheck(1, "(its walls gone)", player -> {
            walls.forEach(player.serverLevel()::setBlockAndUpdate);
            return true;
        });
        serverUntil(300, "...and gets to STRANGER from there", player -> pair[0].isRemoved()
                && JuiceUtil.get(ChurchStranger.standing()).current() == 50);
        serverUntil(400, "20 s on and the other not there: STRANGER gets up without it", player ->
                StrangerFight.duel().act() != com.omori.omorimod.stranger.StrangerDuel.Act.DRAINED);
        serverCheck(1, "...after 20 s, the other given up on", player -> {
            long took = player.serverLevel().getGameTime() - from[0];
            LOGGER.info("[OMORITEST] down {} ticks; dug down {} and {} times", took, pair[0].burrows(), pair[1].burrows());
            return took >= 400 && took <= 480 && StrangerFight.called().little().isEmpty() && pair[1].burrows() > 0;
        });
        serverUntil(60, "...into the floor and gone", player -> pair[1].isRemoved());
        serverUntil(150, "...and STRANGER on its feet", player -> StrangerFight.duel().act()
                == com.omori.omorimod.stranger.StrangerDuel.Act.NONE);
        // Braced hit after hit, its call never came: 4 s so, and it goes down all the same (the user, 2026-12-30).
        long[] since = new long[1];
        int[] hits = new int[1];
        serverCheck(10, "(OMORI before it, hitting it over and over as its JUICE is gone)", player -> {
            facing(player, 2);
            com.omori.omorimod.stranger.StrangerDuel.chanceForTests = 1;
            var stranger = ChurchStranger.standing();
            stranger.invulnerableTime = 0;
            player.attack(stranger);
            StrangerFight.juiceForTests(0);
            StrangerFight.stillForTests = false;
            since[0] = player.serverLevel().getGameTime();
            return StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.BRACE;
        });
        serverUntil(140, "...braced hit after hit, it goes down all the same", player -> {
            if (StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.DRAINED) {
                return true;
            }
            if (++hits[0] % 5 == 0) {
                var stranger = ChurchStranger.standing();
                stranger.invulnerableTime = 0;
                player.attack(stranger);
            }
            return false;
        });
        serverCheck(1, "...after 4 s of it, not before", player -> {
            long took = player.serverLevel().getGameTime() - since[0];
            com.omori.omorimod.stranger.StrangerDuel.chanceForTests = 0;
            LOGGER.info("[OMORITEST] braced for {} ticks before it went down ({} hits)", took, 1 + hits[0] / 5);
            return took >= 75 && took <= 95;
        });
        serverUntil(60, "...and calls its LITTLE ONES", player -> !StrangerFight.called().little().isEmpty());
        step(8, () -> screenshot("omoritest_drained_braced_down.png"));
        // The fight begun again: all of it gone.
        step(1, () -> {
            held[0] = false;
            com.omori.omorimod.stranger.StrangerCall.littleForTests = 0;
            com.omori.omorimod.stranger.StrangerCall.somethingsForTests = 0;
        });
        commands(1, "blackspace stranger");
        serverCheck(30, "...the fight begun again: no SOMETHING left of it", player -> StrangerFight.called().somethings().isEmpty()
                && player.serverLevel().getEntitiesOfClass(com.omori.omorimod.something.SomethingMob.class,
                player.getBoundingBox().inflate(48), net.minecraft.world.entity.Entity::isAlive).isEmpty());
    }

    /**
     * At 20 HEART in its second phase (the user, 2026-12-30), a part of its own (-Psections=church_stranger_last): down on
     * its hands and knees, three red rings, its tendrils whipping the air in each (whoever is within it struck and flung
     * far), the third with the camera shaken, rubble falling and tendrils left stuck; its line as OMORI comes within 15
     * blocks; the cutscene (the tendrils in the ceiling shaking, the ceiling cracking and breaking as glass, the red beyond
     * it on the whole room); and what follows the light (the user, 2026-12-31), from the eyes of the one it holds: seven
     * seconds of their HUD thrown about, what they see breaking up, darker and darker, their HEART taken to half a heart,
     * onto all fours between OMORI and their own (OMORI's knife out of their hotbar and back), flat on the floor; its eleven
     * lines; the door behind it and OMORI out of it, to its side; black, four numbers, its steps; and up again as OMORI,
     * STRANGER gone, its black on the floor. The same from outside: church_stranger_scene.
     */
    private static void strangersLast(Minecraft mc) {
        section("church_stranger_last");
        // Its portrait (the user, 2027-01-01: "la portrait de stranger mientras esta hablando al final de la fase 2 no esta
        // dañada como ocurre en la cinematica inicial de la fase 2"): whole till OMORI's STAB breaks its head, broken from then on.
        step(1, () -> {
            String its = "headspace.omori.story.stranger.";
            java.util.function.Predicate<String> broken = key -> String.valueOf(com.omori.omorimod.client.MariFaces.other(Component.translatable(key)))
                    .endsWith("stranger_broken.png");
            List<String> lines = net.minecraft.locale.Language.getInstance().getLanguageData().keySet().stream()
                    .filter(key -> key.startsWith(its)).sorted().toList();
            List<String> wrong = lines.stream().filter(key -> broken.test(key) == key.substring(its.length()).matches("\\d+|church\\.\\d+|duel\\.hate")).toList();
            long after = lines.stream().filter(broken).count();
            check("its portrait broken in all it says once its head is (" + after + " lines), whole in all it says before (" + (lines.size() - after)
                    + "); otherwise: " + wrong, wrong.isEmpty() && after >= 31 && lines.size() - after >= 24);
        });
        onItsStage();
        var last = StrangerFight.last();
        float[] heart = new float[1];
        String[] skin = new String[2];
        Vec3[] stood = new Vec3[2];
        double[] fastest = new double[1];
        int[] since = new int[1];
        serverCheck(10, "(OMORI before it, its blows to be felt)", player -> {
            facing(player, 3);
            return true;
        });
        step(1, StrangerFight::dryForTests);
        step(10, () -> {
            skin[0] = mc.player.getSkin().texture().toString();
            mc.player.connection.sendChat("I am still here");
        });
        serverCheck(20, "(before: OMORI's own name struck through, OMORI after it)", player ->
                player.getDisplayName().getString().contains("OMORI"));
        step(1, () -> check("...and so in the chat (" + chatShown(mc)[1] + ")", chatShown(mc)[1].contains("Dev")));
        serverCheck(20, "its second phase, a blow at 25 HEART: taken to 20, no further, and its last stand begins", player -> {
            var stranger = ChurchStranger.standing();
            stranger.setHealth(25);
            stranger.invulnerableTime = 0;
            heart[0] = player.getHealth();
            stood[0] = player.position();
            stranger.hurt(player.damageSources().playerAttack(player), 10000);
            return stranger.getHealth() == 20;
        });
        serverUntil(100, "...down, hauled by its SOMETHING to its place: its attack begun", player ->
                last.stage() == com.omori.omorimod.stranger.StrangerLastStand.Stage.ATTACK);
        serverCheck(1, "...there, the middle of the stage (OMORI put before it, within its first ring)", player -> {
            var stage = StrangerFight.stage();
            Vec3 middle = new Vec3((stage.minX + stage.maxX) / 2, stage.minY, (stage.minZ + stage.maxZ) / 2), at = middle.add(3, 0, 0);
            player.connection.teleport(at.x, at.y, at.z, yawTo(middle.subtract(at)), 8);
            heart[0] = player.getHealth();
            stood[0] = at;
            return ChurchStranger.standing().position().distanceTo(middle) < 0.01;
        });
        step(8, () -> {
            screenshot("omoritest_last_warn1.png");
            var drawn = com.omori.omorimod.client.stranger.LastStandRenderer.drawnForTests();
            check("...one red ring round it, nothing lashed yet (" + java.util.Arrays.toString(drawn) + ")", drawn[0] == 1 && drawn[1] == 0);
        });
        serverUntil(60, "...a second after, it screams and its tendrils whip the air: OMORI, within its ring, struck by one", player ->
                last.wavesForTests()[1] >= 1 && player.getHealth() < heart[0]);
        step(1, () -> screenshot("omoritest_last_struck.png"));
        serverUntil(40, "(flung)", player -> {
            Vec3 now = player.position();
            if (stood[1] != null) {
                fastest[0] = Math.max(fastest[0], now.subtract(stood[1]).multiply(1, 0, 1).length());
            }
            stood[1] = now;
            if (since[0] == 5) {
                screenshot("omoritest_last_flung.png");
            }
            return ++since[0] >= 18;
        });
        serverCheck(1, "...and flung far from it, as far as the stage goes", player -> {
            var stage = StrangerFight.stage();
            Vec3 away = stood[0].subtract(ChurchStranger.standing().position()).multiply(1, 0, 1).normalize();
            double room = Math.min(away.x > 1e-6 ? (stage.maxX - stood[0].x) / away.x : away.x < -1e-6 ? (stage.minX - stood[0].x) / away.x : 1e9,
                    away.z > 1e-6 ? (stage.maxZ - stood[0].z) / away.z : away.z < -1e-6 ? (stage.minZ - stood[0].z) / away.z : 1e9);
            double gone = player.position().subtract(stood[0]).multiply(1, 0, 1).length();
            float[] share = com.omori.omorimod.stranger.StrangerLastStand.SHARE;
            LOGGER.info("[OMORITEST] flung {} blocks ({} to the stage's edge that way), at most {} blocks a tick; blows {} struck {}; HEART {} -> {}"
                            + "; a blow is of {} / {} / {} against this OMORI's {} by ring", gone, room, fastest[0],
                    last.wavesForTests()[0], last.wavesForTests()[1], heart[0], player.getHealth(), StrangerFight.hitOn(player, share[0]),
                    StrangerFight.hitOn(player, share[1]), StrangerFight.hitOn(player, share[2]), player.getMaxHealth());
            // (The fastest tick seen is the first or one of the next, as OMORI's own steps reach the server: a knock given on
            // the boards alone would be under 1 block a tick.)
            return gone >= Math.min(room - 1.5, 12) && fastest[0] > 1.2 && stage.inflate(0.6, 4, 0.6).contains(player.position());
        });
        step(1, () -> screenshot("omoritest_last_lash1_own.png"));
        commands(1, "gamemode creative");
        step(1, () -> mc.options.hideGui = true);
        serverCheck(1, "(from over it)", player -> {
            viewOf(player, 3.5, 6.5, 6.0, 40);
            return true;
        });
        serverUntil(60, "(its second ring shown)", player -> last.ticks() >= 58);
        step(3, () -> {
            screenshot("omoritest_last_warn2.png");
            var drawn = com.omori.omorimod.client.stranger.LastStandRenderer.drawnForTests();
            check("...a second ring twice as far (" + java.util.Arrays.toString(drawn) + ")", drawn[0] == 2);
        });
        serverUntil(60, "(its second lashing)", player -> last.ticks() >= 96);
        for (String shot : new String[]{"a", "b", "c", "d"}) {
            step(3, () -> screenshot("omoritest_last_lash2_" + shot + ".png"));
        }
        serverUntil(40, "(its third ring shown)", player -> last.ticks() >= 118);
        step(3, () -> {
            screenshot("omoritest_last_warn3.png");
            var drawn = com.omori.omorimod.client.stranger.LastStandRenderer.drawnForTests();
            check("...and a third, twice that (" + java.util.Arrays.toString(drawn) + ")", drawn[0] == 3);
        });
        serverCheck(1, "(from high at one side)", player -> {
            viewOf(player, 6.5, 6.0, 4.5, 24);
            return true;
        });
        serverUntil(60, "(its third lashing)", player -> last.ticks() >= 146);
        step(2, () -> screenshot("omoritest_last_lash3_a.png"));
        step(3, () -> screenshot("omoritest_last_lash3_b.png"));
        step(3, () -> screenshot("omoritest_last_lash3_c.png"));
        step(3, () -> {
            screenshot("omoritest_last_lash3_d.png");
            check("...the camera shaken as it lashes", com.omori.omorimod.client.CameraShake.shaking());
        });
        serverCheck(1, "(from the boards, before it)", player -> {
            viewOf(player, 2.0, 10.0, 0.25, 0);
            return true;
        });
        serverUntil(60, "(on)", player -> last.ticks() >= 168);
        for (String shot : new String[]{"a", "b", "c", "d"}) {
            step(3, () -> screenshot("omoritest_last_lash3_low_" + shot + ".png"));
        }
        serverCheck(1, "(beside it, looking up)", player -> {
            viewOf(player, 4.0, 4.5, 0.4, -18);
            return true;
        });
        serverUntil(60, "(further into it)", player -> last.ticks() >= 196);
        step(2, () -> {
            screenshot("omoritest_last_lash3_up.png");
            var drawn = com.omori.omorimod.client.stranger.LastStandRenderer.drawnForTests();
            check("...its tendrils whipping and some left stuck (" + java.util.Arrays.toString(drawn) + ", "
                    + com.omori.omorimod.client.stranger.LastStandRenderer.chunksForTests() + " pieces falling)", drawn[1] > 8
                    && drawn[2] > 8 && com.omori.omorimod.client.stranger.LastStandRenderer.chunksForTests() > 10);
        });
        step(4, () -> screenshot("omoritest_last_lash3_up_b.png"));
        serverCheck(1, "(from right over it)", player -> {
            viewOf(player, 0.6, 2.5, 8.2, 72);
            return true;
        });
        serverUntil(60, "(on)", player -> last.ticks() >= 216);
        step(2, () -> screenshot("omoritest_last_lash3_top_a.png"));
        step(4, () -> screenshot("omoritest_last_lash3_top_b.png"));
        serverUntil(60, "(nearly over)", player -> last.ticks() >= 232);
        step(1, () -> screenshot("omoritest_last_lash3_end.png"));
        // Away from it, at the stage's farthest corner.
        double[] far = new double[1];
        serverCheck(1, "(at the corner farthest from it, its own two feet)", player -> {
            var stage = StrangerFight.stage();
            var stranger = ChurchStranger.standing();
            Vec3 best = stage.getCenter();
            for (double x : new double[]{stage.minX + 0.4, stage.maxX - 0.4}) {
                for (double z : new double[]{stage.minZ + 0.4, stage.maxZ - 0.4}) {
                    Vec3 corner = new Vec3(x, stage.minY, z);
                    if (corner.distanceTo(stranger.position()) > best.distanceTo(stranger.position())) {
                        best = corner;
                    }
                }
            }
            far[0] = best.distanceTo(stranger.position());
            LOGGER.info("[OMORITEST] the farthest corner is {} blocks from STRANGER (stage {})", far[0], stage);
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE,
                    2400, 3, false, false));
            player.connection.teleport(best.x, best.y, best.z, yawTo(stranger.position().subtract(best)), 6);
            return far[0] > com.omori.omorimod.stranger.StrangerLastStand.NEAR;
        });
        step(1, () -> mc.options.hideGui = false);
        serverUntil(100, "its attack over, down: nothing said while nobody is within 15 blocks", player ->
                last.stage() == com.omori.omorimod.stranger.StrangerLastStand.Stage.DOWN && last.ticks() >= 70);
        step(1, () -> {
            screenshot("omoritest_last_down.png");
            var drawn = com.omori.omorimod.client.stranger.LastStandRenderer.drawnForTests();
            check("...its rings gone, its tendrils still stuck about (" + java.util.Arrays.toString(drawn) + ")", drawn[0] == 0
                    && drawn[2] > 20);
        });
        serverCheck(1, "(OMORI 10 blocks from it, a RUSTY KNIFE its own, a DULL one selected)", player -> {
            var stranger = ChurchStranger.standing();
            Vec3 at = stranger.position().add(towardMiddle(stranger.position()).scale(10));
            player.connection.teleport(at.x, StrangerFight.stage().minY, at.z, yawTo(stranger.position().subtract(at)), 8);
            ownKnife(player, com.omori.omorimod.item.KnifeKind.RUSTY);
            return true;
        });
        step(1, () -> mc.player.getInventory().selected = 4);
        serverUntil(20, "within 15: it looks up at OMORI and speaks", player ->
                last.stage() == com.omori.omorimod.stranger.StrangerLastStand.Stage.SPEAKS);
        int[] fov = new int[1];
        step(5, () -> {
            screenshot("omoritest_last_line.png");
            check("...its head raised to OMORI", "looks".equals(com.omori.omorimod.client.StrangerDuelClient.moveForTests(strangerId(mc))));
            // (Closer, for the picture: what OMORI sees of it.)
            fov[0] = mc.options.fov().get();
            mc.options.fov().set(30);
        });
        step(3, () -> {
            var drawn = com.omori.omorimod.client.stranger.LastStandRenderer.drawnForTests();
            Vec3 head = com.omori.omorimod.client.StrangerDuelClient.headSeen(), eyes = mc.gameRenderer.getMainCamera().getPosition();
            Vec3 at = mc.level.getEntity(strangerId(mc)).position();
            LOGGER.info("[OMORITEST] its head at {} from its feet, {} blocks from OMORI's eyes; {} tendrils before it, {} bowed aside",
                    head == null ? null : head.subtract(at), head == null ? -1 : head.distanceTo(eyes), drawn[6], drawn[7]);
            LOGGER.info("[OMORITEST] OMORI's eyes {} from its feet; its body turned {}", eyes.subtract(at),
                    ((net.minecraft.world.entity.LivingEntity) mc.level.getEntity(strangerId(mc))).yBodyRot);
            check("...none of its SOMETHING's tendrils before its head, from OMORI's eyes (" + drawn[6] + " before it, " + drawn[7]
                    + " bowed aside, " + drawn[2] + " stuck; of those round its hips " + drawn[10] + " before it, " + drawn[11]
                    + " bowed aside; of its arches " + drawn[12] + " before it, " + drawn[13] + " bowed aside)",
                    head != null && drawn[6] == 0 && drawn[2] > 20 && drawn[10] == 0 && drawn[12] == 0);
            screenshot("omoritest_last_line_close.png");
            mc.options.fov().set(fov[0]);
        });
        // (What had been taken of anyone's HEART, and how many steps heard, before this cutscene.)
        int[] counted = new int[2];
        serverUntil(20, "...half a second on, the cutscene", player -> {
            counted[0] = last.hurtsForTests();
            counted[1] = last.stepsHeardForTests();
            return last.stage() == com.omori.omorimod.stranger.StrangerLastStand.Stage.CUTSCENE;
        });
        java.util.function.Supplier<Float> cut = () -> com.omori.omorimod.client.LastStandClient.cutAge(0);
        until(40, "(the eyes turned up)", () -> cut.get() >= 28);
        step(1, () -> {
            check("...OMORI held, from its own eyes, looking up (" + mc.player.getXRot() + ")", com.omori.omorimod.client.LastStandClient.locked()
                    && mc.options.getCameraType() == net.minecraft.client.CameraType.FIRST_PERSON && mc.player.getXRot() < -25);
            var wheel = new net.neoforged.neoforge.client.event.InputEvent.MouseScrollingEvent(0, 1, false, false, false, 0, 0);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(wheel);
            check("...the wheel changes nothing it holds", wheel.isCanceled());
            screenshot("omoritest_last_look_up.png");
        });
        until(40, "(the ceiling cracking)", () -> cut.get() >= 30);
        step(1, () -> {
            var drawn = com.omori.omorimod.client.stranger.LastStandRenderer.drawnForTests();
            check("...the tendrils in the ceiling shaking, cracks spreading over it from where they went in (" + drawn[3] + " of them, open "
                    + drawn[4] + ")", drawn[3] > 0.03F && drawn[3] < 0.7F && drawn[4] == 0);
            screenshot("omoritest_last_crack_1.png");
        });
        until(30, "(further)", () -> cut.get() >= 41);
        step(1, () -> screenshot("omoritest_last_crack_2.png"));
        until(30, "(about to give)", () -> cut.get() >= 53);
        step(1, () -> {
            var drawn = com.omori.omorimod.client.stranger.LastStandRenderer.drawnForTests();
            check("...cracked nearly all over, not yet open (" + drawn[3] + ", open " + drawn[4] + ")", drawn[3] > 0.45F && drawn[4] == 0);
            check("...\"Dominium\" to the last (" + music() + ")", "dominium".equals(music()));
            screenshot("omoritest_last_crack_3.png");
        });
        until(30, "(it breaks)", () -> cut.get() >= 57);
        step(1, () -> {
            var drawn = com.omori.omorimod.client.stranger.LastStandRenderer.drawnForTests();
            check("...broken as glass: open, its pieces coming down (open " + drawn[4] + ", " + drawn[5] + " pieces)", drawn[4] > 0.1F
                    && drawn[5] > 60);
            screenshot("omoritest_last_shatter_1.png");
        });
        step(3, () -> screenshot("omoritest_last_shatter_2.png"));
        step(4, () -> screenshot("omoritest_last_shatter_3.png"));
        until(30, "(its light on the room)", () -> cut.get() >= 70);
        step(1, () -> {
            var drawn = com.omori.omorimod.client.stranger.LastStandRenderer.drawnForTests();
            var screen = com.omori.omorimod.client.LastStandClient.screenForTests();
            check("...the ceiling open, the red beyond it on the whole room (open " + drawn[4] + ", light " + screen[1] + ")", drawn[4] >= 1
                    && screen[1] > 0.9F);
            check("...dead leaves falling in the void beyond it (" + drawn[8] + " seen through the break)", drawn[8] >= 1);
            screenshot("omoritest_last_light.png");
        });
        until(30, "(down on its knees)", () -> cut.get() >= 84);
        step(1, () -> {
            var view = mc.gameRenderer.getMainCamera().getPosition();
            double eyes = view.y - mc.player.getY();
            check("...on its knees, its eyes lowered (" + eyes + ")", "held".equals(com.omori.omorimod.client.StrangerDuelClient
                    .moveForTests(mc.player.getId())) && eyes < mc.player.getEyeHeight() - 0.25);
            check("...its fight's song cut off by the break (" + music() + ")", "quiet".equals(music()));
        });
        until(30, "(AFRAID)", () -> cut.get() >= 90);
        step(1, () -> {
            check("...OMORI's face AFRAID in its portrait (" + com.omori.omorimod.client.EmotionPortraitLayer.drawnExtraForTests() + ")",
                    com.omori.omorimod.client.EmotionPortraitLayer.drawnExtraForTests() == 2);
            screenshot("omoritest_last_afraid.png");
        });
        java.util.Set<Integer> faces = new java.util.HashSet<>();
        float[] shaken = new float[1];
        // (The least of their HEART this client is told of, all the way.)
        float[] least = {Float.MAX_VALUE};
        until(40, "(everything shaking)", () -> {
            float t = cut.get();
            least[0] = Math.min(least[0], mc.player.getHealth());
            if (t >= 96) {
                faces.add(com.omori.omorimod.client.EmotionPortraitLayer.drawnExtraForTests());
                shaken[0] = Math.max(shaken[0], com.omori.omorimod.client.LastStandClient.screenForTests()[0]);
            }
            if ((int) t == 104) {
                screenshot("omoritest_last_shaking.png");
            }
            return t >= 110;
        });
        step(1, () -> {
            int[] frames = com.omori.omorimod.client.stranger.LastGlitch.framesForTests();
            int[] drawn = com.omori.omorimod.client.LastStandClient.drawnForTests();
            float[] screen = com.omori.omorimod.client.LastStandClient.screenForTests();
            check("...its face changing between SUNNY's AFRAID and STRESSED OUT (" + faces + ")", faces.contains(3) && faces.contains(4));
            check("...each thing of the HUD thrown about on its own (" + shaken[0] + " pixels, " + drawn[1] + " of its layers)",
                    shaken[0] > 2 && drawn[1] >= 3);
            check("...what is seen breaking up, by its shader (" + frames[0] + " frames; " + frames[1] + " with bars instead), " + screen[4]
                    + " of it, and the world darker under the HUD (" + screen[2] + ")", frames[0] > 20 && frames[1] == 0 && screen[4] > 0.3F
                    && screen[2] > 0.15F && screen[2] < 0.3F);
        });
        // On all fours, between OMORI and their own; OMORI's knife gone and back with it.
        int[] changes = {0}, same = {0}, wrong = {0}, hid = new int[3];
        boolean[] was = {false}, shot = new boolean[2];
        until(90, "(on all fours, between OMORI and their own)", () -> {
            float t = cut.get();
            least[0] = Math.min(least[0], mc.player.getHealth());
            if (t < com.omori.omorimod.stranger.LastScene.FOURS) {
                return false;
            }
            boolean plain = com.omori.omorimod.client.Unmasked.plain(mc.player.getUUID());
            var knife = com.omori.omorimod.item.KnifeRules.knifeOf(mc.player);
            if (com.omori.omorimod.client.LastStandClient.knifeHidden(mc.player, knife) != plain) {
                wrong[0]++;
            }
            if (plain != was[0]) {
                changes[0]++;
                was[0] = plain;
                same[0] = 0;
            } else {
                same[0]++;
            }
            // (Left out of the hotbar since the last tick: counted where they have been the same for a while.)
            int hidden = com.omori.omorimod.client.LastStandClient.drawnForTests()[2];
            if (same[0] >= 2 && hidden > hid[0]) {
                hid[plain ? 1 : 2]++;
            }
            hid[0] = hidden;
            if (same[0] == 2 && !plain && !shot[0] && t > 114) {
                shot[0] = true;
                screenshot("omoritest_last_flicker_omori.png");
            }
            if (same[0] == 2 && plain && !shot[1] && t > 128) {
                shot[1] = true;
                screenshot("omoritest_last_flicker_plain.png");
            }
            return t >= 170;
        });
        step(1, () -> {
            var view = mc.gameRenderer.getMainCamera().getPosition();
            double eyes = view.y - mc.player.getY();
            check("...on all fours, their eyes lower (" + eyes + "), their HUD between OMORI's and their own (" + changes[0] + " changes seen)",
                    changes[0] >= 12 && eyes < mc.player.getEyeHeight() - 0.8);
            check("...and OMORI's knife with it: out of their hotbar each time they are their own, back each time they are OMORI (" + hid[1]
                    + " ticks left out while their own, " + hid[2] + " while OMORI; " + wrong[0] + " ticks otherwise; "
                    + com.omori.omorimod.item.KnifeRules.knifeOf(mc.player) + ")", hid[1] > 3 && hid[2] == 0 && wrong[0] == 0);
        });
        until(20, "(the RED HAND's touch)", () -> {
            least[0] = Math.min(least[0], mc.player.getHealth());
            return cut.get() >= com.omori.omorimod.stranger.LastScene.TOUCH + 2;
        });
        step(1, () -> {
            float[] screen = com.omori.omorimod.client.LastStandClient.screenForTests();
            check("...at its touch on their back (nothing of it seen from their own eyes): their own for good, all of it thrown and broken up at once ("
                    + java.util.Arrays.toString(screen) + ")", com.omori.omorimod.client.Unmasked.plain(mc.player.getUUID()) && screen[4] > 0.99F
                    && screen[0] > 6 && com.omori.omorimod.client.LastStandClient.knifeHidden(mc.player, com.omori.omorimod.item.KnifeRules.knifeOf(mc.player))
                    && com.omori.omorimod.client.stranger.LastSceneRenderer.drawnForTests()[0] == 0);
            screenshot("omoritest_last_touch.png");
        });
        until(40, "(flat on the floor)", () -> {
            least[0] = Math.min(least[0], mc.player.getHealth());
            return cut.get() >= com.omori.omorimod.stranger.LastScene.LAIN + 6;
        });
        step(1, () -> {
            var camera = mc.gameRenderer.getMainCamera();
            double eyes = camera.getPosition().y - mc.player.getY();
            float[] screen = com.omori.omorimod.client.LastStandClient.screenForTests();
            Vec3 to = com.omori.omorimod.client.LastStandClient.center().add(0, 0.75, 0).subtract(camera.getPosition()).normalize();
            double on = new Vec3(camera.getLookVector()).dot(to);
            check("...flat on the floor, their head over to a side, their eyes still on STRANGER (eyes " + eyes + " over the floor, tilted "
                    + screen[5] + " degrees, on it " + on + ")", eyes < 0.5 && screen[5] > 38 && on > 0.985);
            screenshot("omoritest_last_lain.png");
        });
        // Some seconds of nothing, their hearts to be seen ("una pausa de unos segundos despues de que el jugador este en
        // el suelo antes del dialogo de stranger").
        int[] calmDrawn = new int[1];
        until(40, "(what shook and broke up at rest)", () -> {
            least[0] = Math.min(least[0], mc.player.getHealth());
            calmDrawn[0] = com.omori.omorimod.client.OmoriStatusBars.plainDrawnForTests();
            return cut.get() >= com.omori.omorimod.stranger.LastScene.OVER + 15;
        });
        boolean[] still = {true};
        until(90, "(until STRANGER is about to speak)", () -> {
            float[] screen = com.omori.omorimod.client.LastStandClient.screenForTests();
            still[0] &= screen[0] == 0 && screen[4] == 0 && com.omori.omorimod.client.LastStandClient.lineForTests()[0] == -1;
            return cut.get() >= com.omori.omorimod.stranger.LastScene.SPEAKS - 4;
        });
        step(1, () -> {
            int seen = com.omori.omorimod.client.OmoriStatusBars.plainDrawnForTests() - calmDrawn[0];
            float quiet = (com.omori.omorimod.stranger.LastScene.SPEAKS - com.omori.omorimod.stranger.LastScene.OVER - 15) / 20F;
            check("...they lie there and nothing is said: " + quiet + " s of their own hearts to be seen, still, nothing over them (drawn " + seen
                    + " times; " + mc.player.getHealth() + " HEART)", still[0] && seen > 20 && quiet >= 2 && mc.player.getHealth() == 1);
            screenshot("omoritest_last_pause.png");
        });
        until(80, "(its first line written)", () -> {
            least[0] = Math.min(least[0], mc.player.getHealth());
            return cut.get() >= com.omori.omorimod.stranger.LastScene.SPEAKS + 50;
        });
        int[] plainDrawn = new int[1];
        step(1, () -> {
            int[] line = com.omori.omorimod.client.LastStandClient.lineForTests();
            float[] screen = com.omori.omorimod.client.LastStandClient.screenForTests();
            int length = net.minecraft.network.chat.Component.translatable("headspace.omori.story.stranger.last.1").getString().length();
            check("...and then STRANGER speaks: its first line whole (" + line[1] + " of " + length + " letters), the world 60 % dark"
                    + " under their HUD (" + screen[2] + "), nothing thrown or broken up any more (" + screen[0] + ", " + screen[4] + ")", line[0] == 0
                    && line[1] == length && Math.abs(screen[2] - 0.6F) < 0.005F && screen[0] == 0 && screen[4] == 0);
            plainDrawn[0] = com.omori.omorimod.client.OmoriStatusBars.plainDrawnForTests();
            screenshot("omoritest_last_line_1.png");
        });
        serverCheck(2, "...much of their HEART taken again and again, and never the last of it: half a heart left them, held still", player -> {
            LOGGER.info("[OMORITEST] HEART {} of {}; taken {} times; the least this client was told of {}", player.getHealth(), player.getMaxHealth(),
                    last.hurtsForTests() - counted[0], least[0]);
            return player.getHealth() == 1 && last.hurtsForTests() - counted[0] == com.omori.omorimod.stranger.LastScene.HURTS.length && least[0] >= 1
                    && last.holds(player.getUUID());
        });
        step(1, () -> check("...their HUD there all the while: the game's own hearts drawn, each on its own",
                com.omori.omorimod.client.OmoriStatusBars.plainDrawnForTests() > plainDrawn[0]));
        until(200, "(its third line)", () -> cut.get() >= com.omori.omorimod.stranger.LastScene.LINES[2].from() + 56);
        step(1, () -> {
            int[] line = com.omori.omorimod.client.LastStandClient.lineForTests();
            String said = net.minecraft.network.chat.Component.translatable("headspace.omori.story.stranger.last.3").getString();
            check("...its third line, cut short (\"" + said + "\")", line[0] == 2 && line[1] == said.length() && said.endsWith("S-"));
            screenshot("omoritest_last_line_3.png");
        });
        // The door behind it, and OMORI out of it.
        until(120, "(its fourth line)", () -> cut.get() >= com.omori.omorimod.stranger.LastScene.DOOR + 14);
        step(1, () -> {
            var door = doorSeen(mc);
            Vec3 c = com.omori.omorimod.client.LastStandClient.center();
            Vec3 toMe = mc.player.position().subtract(c).multiply(1, 0, 1).normalize();
            Vec3 toDoor = door == null ? Vec3.ZERO : door.position().subtract(c).multiply(1, 0, 1).normalize();
            var stranger = mc.level.getEntity(strangerId(mc)) instanceof net.minecraft.world.entity.LivingEntity living ? living : null;
            double looked = stranger == null ? 9 : Vec3.directionFromRotation(0, stranger.yBodyRot).dot(toDoor);
            LOGGER.info("[OMORITEST] the door {} from STRANGER ({} blocks), {} toward OMORI, {} the way STRANGER faces; slowed {} times",
                    door == null ? null : door.position().subtract(c), door == null ? -1 : door.position().subtract(c).horizontalDistance(),
                    toDoor.dot(toMe), looked, door == null ? 0 : door.slow());
            check("...as its fourth line begins, a door of BLACK SPACE where STRANGER is not looking: behind it, shut still", door != null
                    && door.black() && !door.isOpen() && toDoor.dot(toMe) < 0.2 && looked < 0.2 && door.slow() == com.omori.omorimod.stranger.LastScene.DOOR_SLOW
                    && com.omori.omorimod.client.LastStandClient.lineForTests()[0] == 3);
            screenshot("omoritest_last_door.png");
        });
        until(60, "(opening, slowly)", () -> cut.get() >= com.omori.omorimod.stranger.LastScene.DOOR_OPENS + 24);
        step(1, () -> screenshot("omoritest_last_door_opening.png"));
        int[] dots = new int[4];
        until(120, "(its fifth line, its dots)", () -> {
            float t = cut.get();
            int from = com.omori.omorimod.stranger.LastScene.LINES[4].from();
            for (int k = 0; k < 4; k++) {
                if ((int) t == from + (k == 3 ? 50 : 24 + 10 * k)) {
                    dots[k] = com.omori.omorimod.client.LastStandClient.lineForTests()[1];
                }
            }
            if ((int) t == com.omori.omorimod.stranger.LastScene.SHELL + 40) {
                screenshot("omoritest_last_shell_door.png");
            }
            return t >= from + 52;
        });
        step(1, () -> {
            int length = net.minecraft.network.chat.Component.translatable("headspace.omori.story.stranger.last.5").getString().length();
            check("...its fifth line's dots written slowly, one every half a second (" + java.util.Arrays.toString(dots) + " of " + length + " letters)",
                    dots[0] == length - 3 && dots[1] == length - 2 && dots[2] == length - 1 && dots[3] == length);
            var shell = shellSeen(mc);
            var door = doorSeen(mc);
            String worn = shell == null ? "" : shell.getSkin().texture().toString();
            var held = shell == null ? net.minecraft.world.item.ItemStack.EMPTY : shell.getMainHandItem();
            var own = com.omori.omorimod.item.KnifeRules.knifeOf(mc.player);
            boolean named = true;
            if (shell != null) {
                var tag = new net.neoforged.neoforge.client.event.RenderNameTagEvent(shell, shell.getDisplayName(),
                        mc.getEntityRenderDispatcher().getRenderer(shell), new com.mojang.blaze3d.vertex.PoseStack(),
                        mc.renderBuffers().bufferSource(), 0, 0);
                net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(tag);
                named = tag.canRender() != net.neoforged.neoforge.common.util.TriState.FALSE;
            }
            check("...OMORI out of that door: a body of its own (" + (shell == null ? null : com.omori.omorimod.client.StrangerDuelClient.moveForTests(shell.getId()))
                    + "), its skin full of holes (" + worn + "), their knife in its hand (" + held + ", theirs " + own + "), no name over it, the door open",
                    shell != null && "shell".equals(com.omori.omorimod.client.StrangerDuelClient.moveForTests(shell.getId())) && worn.contains("holed")
                            && com.omori.omorimod.item.KnifeKind.of(held) == com.omori.omorimod.item.KnifeKind.RUSTY && held.getItem() == own.getItem()
                            && !named && door != null && door.isOpen());
        });
        serverCheck(1, "...the very knife they had as OMORI for the last time, its name on it, not the other one they carry", player ->
                shellHasTheirs(player, last.shell(), com.omori.omorimod.item.KnifeKind.RUSTY));
        until(120, "(on its way)", () -> cut.get() >= com.omori.omorimod.stranger.LastScene.WALKS + 61);
        step(1, () -> screenshot("omoritest_last_shell_walks.png"));
        for (int pace : new int[]{5, 8, 11}) {
            until(120, "(on)", () -> cut.get() >= com.omori.omorimod.stranger.LastScene.WALKS + pace * com.omori.omorimod.stranger.LastScene.PACE + 8);
            step(1, () -> screenshot("omoritest_last_shell_pace_" + pace + ".png"));
        }
        until(400, "(at STRANGER's side)", () -> cut.get() >= com.omori.omorimod.stranger.LastScene.ARRIVES + 6);
        step(1, () -> {
            var shell = shellSeen(mc);
            double from = shell == null ? -1 : shell.position().distanceTo(com.omori.omorimod.client.LastStandClient.center());
            check("...step by step to STRANGER's side (" + from + " blocks from it), the door gone behind it", shell != null && from < 1.8 && doorSeen(mc) == null);
            screenshot("omoritest_last_shell_arrives.png");
        });
        until(200, "(its last line)", () -> cut.get() >= com.omori.omorimod.stranger.LastScene.RAISES + 114);
        step(1, () -> {
            check("...its knife raised by STRANGER as its last line is said (line " + com.omori.omorimod.client.LastStandClient.lineForTests()[0] + ")",
                    com.omori.omorimod.client.LastStandClient.lineForTests()[0] == 10 && shellSeen(mc) != null);
            screenshot("omoritest_last_raised.png");
        });
        // Black: four numbers, the RED HANDS, its steps.
        until(80, "(black)", () -> cut.get() >= com.omori.omorimod.stranger.LastScene.BLACK + 4);
        step(1, () -> {
            float[] screen = com.omori.omorimod.client.LastStandClient.screenForTests();
            check("...its last line over: black over all of it, their HUD too (" + screen[3] + "), no line up", screen[3] >= 0.999F
                    && com.omori.omorimod.client.LastStandClient.lineForTests()[0] == -1);
            screenshot("omoritest_last_black.png");
        });
        until(40, "(three of its numbers)", () -> cut.get() >= com.omori.omorimod.stranger.LastScene.STABS[2] + 3);
        step(1, () -> {
            check("...three numbers on the black so far (" + com.omori.omorimod.client.LastStandClient.drawnForTests()[0] + ")",
                    com.omori.omorimod.client.LastStandClient.drawnForTests()[0] == 3);
            screenshot("omoritest_last_numbers_3.png");
        });
        until(40, "(the fourth)", () -> cut.get() >= com.omori.omorimod.stranger.LastScene.STABS[3] + 2);
        step(1, () -> {
            check("...and the fourth: 280, 264, 291, 273 (" + com.omori.omorimod.client.LastStandClient.drawnForTests()[0] + ")",
                    com.omori.omorimod.client.LastStandClient.drawnForTests()[0] == 4);
            screenshot("omoritest_last_numbers_4.png");
        });
        serverUntil(80, "...the RED HANDS heard, and STRANGER taken: gone, beaten, its fight over", player -> ChurchStranger.standing() == null
                && StrangerFight.beaten(player));
        serverCheck(1, "...what is left going on without it: OMORI's shell on its way to whom it was, they held still, its black theirs", player ->
                last.stage() == com.omori.omorimod.stranger.StrangerLastStand.Stage.TAIL && last.holds(player.getUUID()) && last.shell() != null
                        && com.omori.omorimod.stranger.StrangerStain.of(player).there());
        step(2, () -> {
            var stain = com.omori.omorimod.network.StrangerStainPayload.client();
            float[] screen = com.omori.omorimod.client.LastStandClient.screenForTests();
            check("...this client told of it (" + stain + "), nothing of its last stand left in the room (its light " + screen[1] + ")",
                    stain.there() && com.omori.omorimod.client.LastStandClient.attackAt() < 0 && screen[1] == 0 && screen[3] >= 0.999F);
        });
        int[] steps = new int[1];
        serverUntil(260, "...OMORI's steps heard in the black, one foot and the other, as many as its way asks", player -> {
            steps[0] = last.steps();
            return last.stepsHeardForTests() - counted[1] >= last.steps();
        });
        step(1, () -> {
            LOGGER.info("[OMORITEST] {} steps (the client has {}), {} blocks each", steps[0], com.omori.omorimod.client.LastStandClient.steps(),
                    com.omori.omorimod.client.LastStandClient.stride());
            check("...between four and seven of them (" + steps[0] + ")", steps[0] >= com.omori.omorimod.stranger.LastScene.STEPS_LEAST
                    && steps[0] <= com.omori.omorimod.stranger.LastScene.STEPS_MOST && steps[0] == com.omori.omorimod.client.LastStandClient.steps());
        });
        until(60, "(it is there)", () -> cut.get() >= com.omori.omorimod.stranger.LastScene.meets(com.omori.omorimod.client.LastStandClient.steps()) + 3);
        step(1, () -> {
            float[] screen = com.omori.omorimod.client.LastStandClient.screenForTests();
            check("...there, a sound: OMORI's shell gone, and they OMORI again, in the black still (" + screen[3] + ")", shellSeen(mc) == null
                    && !com.omori.omorimod.client.Unmasked.plain(mc.player.getUUID()) && screen[3] >= 0.999F);
        });
        until(60, "(the black lifting)", () -> cut.get() >= com.omori.omorimod.stranger.LastScene.lifts(com.omori.omorimod.client.LastStandClient.steps()) + 15);
        step(1, () -> {
            float[] screen = com.omori.omorimod.client.LastStandClient.screenForTests();
            check("...the black lifting, they on the floor still (" + screen[3] + ", tilted " + screen[5] + ")", screen[3] > 0.15F && screen[3] < 0.85F
                    && screen[5] > 30);
            screenshot("omoritest_last_lifting.png");
        });
        until(60, "(getting up)", () -> cut.get() >= com.omori.omorimod.stranger.LastScene.rises(com.omori.omorimod.client.LastStandClient.steps()) + 20);
        step(1, () -> {
            double eyes = mc.gameRenderer.getMainCamera().getPosition().y - mc.player.getY();
            check("...getting up (their eyes " + eyes + " over the floor)", eyes > 0.5 && eyes < mc.player.getEyeHeight() - 0.2);
            screenshot("omoritest_last_rising.png");
        });
        // The last of STRANGER, from their own eyes.
        java.util.function.IntSupplier lifts = () -> com.omori.omorimod.stranger.LastScene.lifts(com.omori.omorimod.client.LastStandClient.steps());
        float[] most = {-1, 0};
        for (int after : new int[]{34, 39, 46, 54, 61, 69}) {
            until(60, "(on)", () -> cut.get() >= lifts.getAsInt() + after);
            step(1, () -> {
                screenshot("omoritest_last_exit_" + after + ".png");
                float[] seen = com.omori.omorimod.client.stranger.LastSceneExit.drawnForTests();
                if (after == 34) {
                    var camera = mc.gameRenderer.getMainCamera();
                    Vec3 to = com.omori.omorimod.client.LastStandClient.exit().add(0, 0.7, 0).subtract(camera.getPosition());
                    double on = new Vec3(camera.getLookVector()).dot(to.normalize());
                    check("...on their knees, their eyes on a black door " + to.length() + " blocks off (" + on + "), nearly shut on a leg out of it ("
                            + java.util.Arrays.toString(seen) + "), not a word of it", on > 0.985 && seen[0] > 5 && seen[0] < 105 && seen[1] > 0.6F
                            && com.omori.omorimod.client.LastStandClient.lineForTests()[0] == -1);
                    double angle = com.omori.omorimod.client.LastStandClient.seenWithForTests();
                    float over = com.omori.omorimod.client.LastStandClient.screenForTests()[5];
                    check("...their head upright again by then (" + over + "), those eyes closing in on it (" + angle + " degrees)",
                            Math.abs(over) < 3 && angle > 28 && angle < 43);
                    most[1] = seen[1];
                } else {
                    check("...the leg further in (" + java.util.Arrays.toString(seen) + ")", seen[1] < most[1]);
                    most[1] = seen[1];
                }
                if (after == 54) {
                    double angle = com.omori.omorimod.client.LastStandClient.seenWithForTests();
                    check("...close on it (" + angle + " degrees)", Math.abs(angle - 28) < 0.1);
                }
            });
        }
        until(60, "(on)", () -> cut.get() >= lifts.getAsInt() + 75);
        step(1, () -> {
            float[] seen = com.omori.omorimod.client.stranger.LastSceneExit.drawnForTests();
            check("...and in, the door shut (" + java.util.Arrays.toString(seen) + ")", seen[0] == 0 && seen[1] == 0);
            screenshot("omoritest_last_exit_shut.png");
        });
        until(60, "(on)", () -> cut.get() >= lifts.getAsInt() + 90);
        step(1, () -> screenshot("omoritest_last_exit_gone.png"));
        until(80, "(up)", () -> !com.omori.omorimod.client.LastStandClient.locked());
        step(10, () -> {
            double eyes = mc.gameRenderer.getMainCamera().getPosition().y - mc.player.getY();
            float[] screen = com.omori.omorimod.client.LastStandClient.screenForTests();
            int[] seen = com.omori.omorimod.client.stranger.LastSceneRenderer.drawnForTests();
            check("...what they see with theirs again (" + com.omori.omorimod.client.LastStandClient.seenWithForTests() + " degrees at the last, "
                    + mc.options.fov().get() + " by their options)", com.omori.omorimod.client.LastStandClient.seenWithForTests() > mc.options.fov().get() - 4);
            check("...up again and free, seeing all as an OMORI: their eyes where they were (" + eyes + "), nothing dark, tilted or broken up ("
                    + java.util.Arrays.toString(screen) + "), OMORI's knife theirs again", Math.abs(eyes - mc.player.getEyeHeight()) < 0.03
                    && screen[0] == 0 && screen[2] == 0 && screen[3] == 0 && screen[4] == 0 && screen[5] == 0
                    && com.omori.omorimod.client.LastStandClient.stranger() < 0 && mc.player.getDisplayName().getString().contains("OMORI")
                    && !com.omori.omorimod.client.LastStandClient.knifeHidden(mc.player, com.omori.omorimod.item.KnifeRules.knifeOf(mc.player)));
            check("...STRANGER's black on the floor before them (" + java.util.Arrays.toString(seen) + ")", seen[2] == 1);
            check("...nothing of its fight's music any more (" + music() + ")", "none".equals(music()));
            var room = com.omori.omorimod.client.stranger.LastStandRenderer.drawnForTests();
            check("...the room its own again: no ring, no tendril, its ceiling whole (" + room[0] + ", " + room[2] + ", open " + room[4] + ")",
                    room[0] == 0 && room[2] == 0 && room[4] == 0);
            screenshot("omoritest_last_omori_again.png");
        });
        serverCheck(1, "...so the server has it: OMORI, STRANGER beaten and gone, its black theirs for good, half a heart left them", player ->
                player.getDisplayName().getString().contains("OMORI") && !com.omori.omorimod.classes.OmoriUnmask.heldForTests(player.getUUID())
                        && StrangerFight.beaten(player) && ChurchStranger.standing() == null && last.stage() == com.omori.omorimod.stranger.StrangerLastStand.Stage.NONE
                        && com.omori.omorimod.stranger.StrangerStain.of(player).there() && player.getHealth() == 1 && last.shell() == null);
        // (Its black as it is left: from over it, and from the boards.)
        commands(1, "gamemode creative");
        step(1, () -> mc.options.hideGui = true);
        serverCheck(2, "(over where it was)", player -> {
            var stain = com.omori.omorimod.stranger.StrangerStain.of(player);
            LOGGER.info("[OMORITEST] its black: {}", stain);
            flies(player, stain.x(), stain.y() + 8, stain.z() + 0.01, 180, 90);
            return true;
        });
        step(14, () -> screenshot("omoritest_last_stain_top.png"));
        serverCheck(1, "(from the boards)", player -> {
            var stain = com.omori.omorimod.stranger.StrangerStain.of(player);
            Vec3 at = new Vec3(stain.x(), stain.y(), stain.z());
            Vec3 from = at.add(towardMiddle(at).scale(5.5)).add(0, 0.6, 0);
            flies(player, from.x, from.y, from.z, yawTo(at.subtract(from)), 16);
            return true;
        });
        step(14, () -> screenshot("omoritest_last_stain_low.png"));
        step(1, () -> mc.options.hideGui = false);
        serverCheck(1, "(on its own feet again)", player -> {
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
            return true;
        });
        // To fight it again: its black gone with it.
        commands(1, "vastforest church reset");
        serverCheck(10, "to fight it again (/vastforest church reset): not beaten, its black gone", player -> !StrangerFight.beaten(player)
                && !com.omori.omorimod.stranger.StrangerStain.of(player).there());
        step(5, () -> check("...this client told so", !com.omori.omorimod.network.StrangerStainPayload.client().there()
                && com.omori.omorimod.client.LastStandClient.stranger() < 0));
        step(1, () -> {
            mc.player.getInventory().selected = 0;
            com.omori.omorimod.stranger.StrangerDuel.chanceForTests = -1;
            StrangerFight.stillForTests = false;
            StrangerFight.holdForTests = false;
        });
        commands(1, "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(1, "vastforest church reset", "blackspace @s reset", "effect clear @s", "clear @s omori:dull_knife", "omoriknife set shiny_knife",
                "clear @s omori:shiny_knife");
    }

    /** OMORI's shell as this client has it (null: none). */
    @Nullable
    private static net.minecraft.client.player.AbstractClientPlayer shellSeen(Minecraft mc) {
        for (var player : mc.level.players()) {
            if (com.omori.omorimod.stranger.OmoriShell.is(player.getUUID())) {
                return player;
            }
        }
        return null;
    }

    /** The black door standing by, as this client has it (null: none). */
    @Nullable
    private static com.omori.omorimod.battle.WhiteDoorEntity doorSeen(Minecraft mc) {
        for (var entity : mc.level.entitiesForRendering()) {
            if (entity instanceof com.omori.omorimod.battle.WhiteDoorEntity door && door.black()) {
                return door;
            }
        }
        return null;
    }

    /**
     * At that tick of the last stand's cutscene: a picture from {@code view} ({from, to}; the camera put there two ticks
     * before, by itself: OmoriTestMod#cameraAt).
     */
    private static void sceneShot(int tick, String name, java.util.function.Supplier<Vec3[]> view) {
        sceneShot(() -> tick, name, view);
    }

    /** The same, its tick asked for as it runs (what depends on how the cutscene was laid out). */
    private static void sceneShot(java.util.function.IntSupplier tick, String name, java.util.function.Supplier<Vec3[]> view) {
        boolean[] there = new boolean[1];
        until(400, "(" + name + ")", () -> {
            float t = com.omori.omorimod.client.LastStandClient.cutAge(0);
            if (t < 0) {
                // (No cutscene to take it of: said, and on.)
                check("(" + name + ": its cutscene going on)", false);
                return true;
            }
            int at = tick.getAsInt();
            if (t >= at - 2 && !there[0]) {
                there[0] = true;
                Vec3[] v = view.get();
                OmoriTestMod.cameraAt(inRoom(v[0]), v[1]);
            }
            if (t < at) {
                return false;
            }
            screenshot("omoritest_" + name + ".png");
            return true;
        });
    }

    /** That place, kept within the room of the last stand (a camera in a wall sees nothing). */
    private static Vec3 inRoom(Vec3 at) {
        Vec3 min = com.omori.omorimod.client.LastStandClient.min(), max = com.omori.omorimod.client.LastStandClient.max();
        if (max.x - min.x < 2 || max.z - min.z < 2) {
            return at;
        }
        return new Vec3(net.minecraft.util.Mth.clamp(at.x, min.x + 0.5, max.x - 0.5), Math.min(at.y, max.y - 0.4),
                net.minecraft.util.Mth.clamp(at.z, min.z + 0.5, max.z - 0.5));
    }

    /**
     * As it falls at 20 HEART its SOMETHING hauls it to the middle of the stage, always the same place (the user,
     * 2026-12-31: "que something arrastre a stranger siempre a la misma posicion cuando este caiga al suelo"), a part of
     * its own (-Psections=church_stranger_haul): from three places of the stage, its fall, its tendrils out to the middle
     * and into the boards, pulled along them on its belly, let go of there and up onto its hands and knees, and only then
     * its ring; seen from beside its way, from over it and from close by. And, in the middle already, down where it is.
     */
    private static void strangersHaul(Minecraft mc) {
        section("church_stranger_haul");
        hauledOnce(mc, "side", 0.16, 0.19);
        hauledOnce(mc, "over", 0.86, 0.3);
        hauledOnce(mc, "near", 0.3, 0.9);
        hauledOnce(mc, "there", 0.5, 0.5);
        step(1, () -> {
            OmoriTestMod.cameraAt(null, null);
            mc.options.hideGui = false;
        });
    }

    /**
     * Its last stand begun with STRANGER at that place of the stage (of its width and of its depth, 0 to 1), looked at
     * that way: "side", "over", "near"; "there": no picture, it is in the middle already.
     */
    private static void hauledOnce(Minecraft mc, String view, double across, double down) {
        onItsStage();
        var last = StrangerFight.last();
        // (Where it is put, the middle of the stage, where the camera is and what it looks at.)
        Vec3[] way = new Vec3[4];
        int[] haul = new int[1], shot = new int[1];
        boolean[] seen = new boolean[4];
        boolean there = view.equals("there");
        serverCheck(10, "(OMORI before it)", player -> {
            facing(player, 3);
            return true;
        });
        step(1, StrangerFight::dryForTests);
        commands(10, "gamemode creative");
        serverCheck(20, "(" + view + ": STRANGER put there, OMORI out of the way)", player -> {
            var stranger = ChurchStranger.standing();
            var stage = StrangerFight.stage();
            way[0] = new Vec3(net.minecraft.util.Mth.lerp(across, stage.minX, stage.maxX), stage.minY, net.minecraft.util.Mth.lerp(down, stage.minZ, stage.maxZ));
            way[1] = new Vec3((stage.minX + stage.maxX) / 2, stage.minY, (stage.minZ + stage.maxZ) / 2);
            if (there) {
                way[0] = way[1].add(0.02, 0, 0.01);
            }
            stranger.setPos(way[0].x, way[0].y, way[0].z);
            Vec3 along = way[1].subtract(way[0]).normalize(), aside = new Vec3(-along.z, 0, along.x), mid = way[0].lerp(way[1], 0.5);
            // (Beside its way, on the side the stage has more room; over its way; by where it falls.)
            Vec3 one = mid.add(aside.scale(9.5)), other = mid.subtract(aside.scale(9.5));
            Vec3 beside = stage.inflate(-0.6, 0, -0.6).contains(one.add(0, 1, 0)) || one.distanceToSqr(stage.getCenter()) < other.distanceToSqr(stage.getCenter())
                    ? one : other;
            beside = new Vec3(net.minecraft.util.Mth.clamp(beside.x, stage.minX + 0.6, stage.maxX - 0.6), stage.minY,
                    net.minecraft.util.Mth.clamp(beside.z, stage.minZ + 0.6, stage.maxZ - 0.6));
            if (view.equals("over")) {
                way[2] = mid.add(aside.scale(2.2)).add(0, 8.3, 0);
                way[3] = mid;
            } else if (view.equals("near")) {
                way[2] = way[0].add(aside.scale(3.3)).add(along.scale(1.6)).add(0, 1.5, 0);
                way[3] = way[0].add(0, 0.6, 0);
            } else {
                way[2] = beside.add(0, 3.4, 0);
                way[3] = mid.add(0, 0.4, 0);
            }
            flies(player, stage.minX + 1, stage.minY + 7.6, stage.maxZ - 1, 0, 30);
            return true;
        });
        step(10, () -> {
            mc.options.hideGui = true;
            if (!there) {
                OmoriTestMod.cameraAt(way[2], way[3]);
            }
        });
        serverCheck(20, "(" + view + ") at 25 HEART, a blow: taken to 20, and it falls" + (there ? " where it is, in the middle already: its attack at once"
                : ", to be hauled to the middle of the stage"), player -> {
            var stranger = ChurchStranger.standing();
            stranger.setHealth(25);
            stranger.invulnerableTime = 0;
            stranger.hurt(player.damageSources().playerAttack(player), 10000);
            double far = way[1].subtract(way[0]).horizontalDistance();
            haul[0] = there ? 0 : net.minecraft.util.Mth.clamp(net.minecraft.util.Mth.ceil(far / com.omori.omorimod.stranger.StrangerLastStand.HAUL_SPEED),
                    com.omori.omorimod.stranger.StrangerLastStand.HAUL_LEAST, com.omori.omorimod.stranger.StrangerLastStand.HAUL_MOST);
            LOGGER.info("[OMORITEST] haul {}: {} blocks, {} ticks pulled, {} to its attack", view, far, haul[0],
                    com.omori.omorimod.stranger.StrangerLastStand.prelude(haul[0]));
            return stranger.getHealth() == 20;
        });
        // (Its own next tick begins it.)
        serverUntil(10, "(" + view + ") ..." + (there ? "its attack's clock going" : "fallen, to be hauled"), player ->
                last.stage() == (there ? com.omori.omorimod.stranger.StrangerLastStand.Stage.ATTACK : com.omori.omorimod.stranger.StrangerLastStand.Stage.HAULED));
        if (there) {
            serverCheck(3, "(there) ...put on the very middle, no tendril to pull it, nothing of the blow carrying it off", player ->
                    ChurchStranger.standing().position().distanceTo(way[1]) < 0.001);
            step(6, () -> check("(there) ...as at its LITTLE ONES': down on its hands and knees ("
                            + com.omori.omorimod.client.StrangerDuelClient.moveForTests(strangerId(mc)) + "), its ring at once",
                    "drained".equals(com.omori.omorimod.client.StrangerDuelClient.moveForTests(strangerId(mc)))
                            && com.omori.omorimod.client.LastStandClient.haul() == 0
                            && com.omori.omorimod.client.stranger.LastStandRenderer.drawnForTests()[0] == 1));
            return;
        }
        until(20, "(" + view + ": this client told of it)", () -> com.omori.omorimod.client.LastStandClient.haulAge(0) >= 0
                && com.omori.omorimod.client.LastStandClient.haul() == haul[0]);
        until(160, "(" + view + ": hauled, and up there)", () -> {
            float h = com.omori.omorimod.client.LastStandClient.haulAge(0);
            int falls = com.omori.omorimod.stranger.StrangerLastStand.HAUL_FALLS, prelude = com.omori.omorimod.stranger.StrangerLastStand.prelude(haul[0]);
            Vec3 along = way[1].subtract(way[0]).normalize(), aside = new Vec3(-along.z, 0, along.x);
            if (view.equals("near")) {
                // (After it: where it will be a tick on.)
                Vec3 at = way[0].lerp(way[1], com.omori.omorimod.stranger.StrangerLastStand.hauled(h + 1, haul[0]));
                OmoriTestMod.cameraAt(at.add(aside.scale(3.3)).add(along.scale(1.6)).add(0, 1.5, 0), at.add(0, 0.45, 0));
            }
            if (h >= shot[0]) {
                screenshot("omoritest_haul_" + view + "_" + (shot[0] < 10 ? "0" : "") + shot[0] + ".png");
                String move = com.omori.omorimod.client.StrangerDuelClient.moveForTests(strangerId(mc));
                int tendrils = com.omori.omorimod.client.stranger.LastStandRenderer.haulForTests();
                float rings = com.omori.omorimod.client.stranger.LastStandRenderer.drawnForTests()[0];
                if (h > falls + 2 && h < falls + haul[0]) {
                    // (Pulled: its three tendrils drawn, no ring yet.)
                    seen[0] |= tendrils == com.omori.omorimod.stranger.StrangerLastStand.HAUL_TENDRILS;
                    seen[2] |= rings > 0;
                }
                seen[1] |= !"hauled".equals(move);
                seen[3] |= h >= prelude + 8 && rings == 1 && com.omori.omorimod.client.stranger.LashRenderer.archesForTests() > 0;
                shot[0] += 2;
            }
            return h >= prelude + 12;
        });
        serverCheck(1, "(" + view + ") ...there: the middle of the stage's boards, its head to where it came from, its attack's clock going", player -> {
            var stranger = ChurchStranger.standing();
            double off = stranger.position().distanceTo(way[1]);
            float turned = net.minecraft.util.Mth.wrapDegrees(stranger.getYRot() - yawTo(way[0].subtract(way[1])));
            LOGGER.info("[OMORITEST] haul {}: {} blocks off the middle, turned {} degrees off its way back, stage {} at {}", view, off, turned,
                    last.stage(), last.ticks());
            return off < 0.01 && Math.abs(turned) < 1 && last.stage() == com.omori.omorimod.stranger.StrangerLastStand.Stage.ATTACK;
        });
        step(1, () -> check("(" + view + ") ...its three tendrils seen pulling it (" + seen[0] + "), its body the haul's own all the while ("
                        + !seen[1] + "), no ring while it is pulled (" + !seen[2] + "), and there its ring and its SOMETHING's arches over it (" + seen[3] + ")",
                seen[0] && !seen[1] && !seen[2] && seen[3]));
    }

    /**
     * What follows the light of its last stand, seen by one who looks on (the user, 2026-12-31), a part of its own
     * (-Psections=church_stranger_scene): the same cutscene from outside the one it holds (a camera by itself, nothing of
     * what is done to their eyes): on their knees, on all fours between OMORI and their own with OMORI's knife gone and
     * back, the RED HAND out of the floor behind them and onto their back, flat on the floor; the door behind STRANGER,
     * OMORI's shell through it, its way to STRANGER's side, its knife raised and down four times, the RED HANDS round
     * STRANGER and its black left; its strides back to whom it was, and they up again.
     */
    private static void strangersScene(Minecraft mc) {
        section("church_stranger_scene");
        onItsStage();
        var last = StrangerFight.last();
        serverCheck(10, "(OMORI before it)", player -> {
            facing(player, 3);
            return true;
        });
        step(1, StrangerFight::dryForTests);
        commands(10, "gamemode creative");
        serverCheck(20, "(its second phase, a blow at 25 HEART: its last stand)", player -> {
            var stranger = ChurchStranger.standing();
            stranger.setHealth(25);
            stranger.invulnerableTime = 0;
            stranger.hurt(player.damageSources().playerAttack(player), 10000);
            // (Out of its tendrils' way, over the boards.)
            viewOf(player, 5.0, 7.0, 5.0, 30);
            return stranger.getHealth() == 20;
        });
        serverUntil(420, "(hauled to its place; its attack over: down)", player -> last.stage() == com.omori.omorimod.stranger.StrangerLastStand.Stage.DOWN);
        serverCheck(1, "(OMORI on its own feet, 6 blocks before it)", player -> {
            var stranger = ChurchStranger.standing();
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
            player.setHealth(player.getMaxHealth());
            Vec3 at = stranger.position().add(towardMiddle(stranger.position()).scale(6));
            player.connection.teleport(at.x, StrangerFight.stage().minY, at.z, yawTo(stranger.position().subtract(at)), 6);
            ownKnife(player, com.omori.omorimod.item.KnifeKind.RED);
            return true;
        });
        step(1, () -> mc.player.getInventory().selected = 4);
        serverUntil(120, "(it speaks)", player -> last.stage() == com.omori.omorimod.stranger.StrangerLastStand.Stage.SPEAKS);
        serverUntil(30, "(its cutscene)", player -> last.stage() == com.omori.omorimod.stranger.StrangerLastStand.Stage.CUTSCENE);
        until(40, "(this client told of it)", () -> com.omori.omorimod.client.LastStandClient.cutAge(0) >= 0);
        step(1, () -> mc.options.hideGui = true);
        // Where things are, as this client has them: STRANGER (c), whom it holds (p), from it to them (f), to their left as
        // they face it (r); the door (d), the way it faces (df) and its left (dl).
        java.util.function.Supplier<Vec3> c = com.omori.omorimod.client.LastStandClient::center;
        java.util.function.Supplier<Vec3> p = () -> mc.player.position();
        java.util.function.Supplier<Vec3> f = () -> p.get().subtract(c.get()).multiply(1, 0, 1).normalize();
        java.util.function.Supplier<Vec3> r = () -> new Vec3(-f.get().z, 0, f.get().x);
        java.util.function.Supplier<Vec3> d = com.omori.omorimod.client.LastStandClient::door;
        java.util.function.Supplier<Vec3> df = () -> Vec3.directionFromRotation(0, com.omori.omorimod.client.LastStandClient.doorYaw());
        java.util.function.Supplier<Vec3> dl = () -> new Vec3(df.get().z, 0, -df.get().x);
        Vec3 up = new Vec3(0, 1, 0);
        // (Beside them, a little before them; behind them, to a side; before them, over them.)
        java.util.function.Supplier<Vec3[]> side = () -> new Vec3[]{p.get().add(r.get().scale(3.0)).subtract(f.get().scale(0.2)).add(up.scale(1.0)),
                p.get().add(up.scale(0.6))};
        java.util.function.Supplier<Vec3[]> sideFar = () -> new Vec3[]{p.get().add(r.get().scale(3.8)).add(f.get().scale(0.9)).add(up.scale(1.5)),
                p.get().add(f.get().scale(0.7)).add(up.scale(1.0))};
        java.util.function.Supplier<Vec3[]> behind = () -> new Vec3[]{p.get().add(f.get().scale(4.6)).add(r.get().scale(1.7)).add(up.scale(1.9)),
                p.get().add(f.get().scale(0.4)).add(up.scale(0.9))};
        java.util.function.Supplier<Vec3[]> before = () -> new Vec3[]{p.get().subtract(f.get().scale(2.3)).add(r.get().scale(0.9)).add(up.scale(1.3)),
                p.get().add(up.scale(0.35))};
        java.util.function.Supplier<Vec3[]> beforeLow = () -> new Vec3[]{p.get().subtract(f.get().scale(2.4)).subtract(r.get().scale(1.4)).add(up.scale(0.9)),
                p.get().add(up.scale(0.6))};
        int fours = com.omori.omorimod.stranger.LastScene.FOURS, hand = com.omori.omorimod.stranger.LastScene.HAND,
                touch = com.omori.omorimod.stranger.LastScene.TOUCH, lain = com.omori.omorimod.stranger.LastScene.LAIN;
        sceneShot(100, "scene_knelt", beforeLow);
        step(1, () -> check("on their knees: their body the scene's own (" + com.omori.omorimod.client.StrangerDuelClient.moveForTests(mc.player.getId())
                + "), nothing of what is done to their eyes drawn for one who looks on", "held".equals(com.omori.omorimod.client.StrangerDuelClient
                .moveForTests(mc.player.getId())) && !com.omori.omorimod.client.LastStandClient.ownEyes()));
        // (OMORI for six ticks from 115; their own for seven from 134.)
        int[] hidden = new int[1];
        sceneShot(fours + 6, "scene_fours_omori", side);
        step(1, () -> {
            var knife = com.omori.omorimod.item.KnifeRules.knifeOf(mc.player);
            hidden[0] = com.omori.omorimod.client.LastStandClient.drawnForTests()[2];
            check("on all fours, OMORI: its knife in their hand (" + knife + ")", !com.omori.omorimod.client.Unmasked.plain(mc.player.getUUID())
                    && !com.omori.omorimod.client.LastStandClient.knifeHidden(mc.player, knife) && com.omori.omorimod.item.KnifeRules.isKnife(knife));
        });
        sceneShot(fours + 13, "scene_fours_omori_front", beforeLow);
        sceneShot(fours + 24, "scene_fours_plain", side);
        step(1, () -> {
            var knife = com.omori.omorimod.item.KnifeRules.knifeOf(mc.player);
            int now = com.omori.omorimod.client.LastStandClient.drawnForTests()[2];
            check("...their own: no knife in their hand (left out " + (now - hidden[0]) + " times since)", com.omori.omorimod.client.Unmasked.plain(mc.player.getUUID())
                    && com.omori.omorimod.client.LastStandClient.knifeHidden(mc.player, knife) && now > hidden[0]);
        });
        // (The RED HAND: from beside them, from behind them, from before them, from over them.)
        java.util.function.Supplier<Vec3[]> over = () -> new Vec3[]{p.get().subtract(f.get().scale(0.4)).add(r.get().scale(0.5)).add(up.scale(4.6)),
                p.get().subtract(f.get().scale(0.3)).add(up.scale(0.8))};
        java.util.function.Supplier<Vec3[]> behindLow = () -> new Vec3[]{p.get().subtract(f.get().scale(4.2)).subtract(r.get().scale(1.3)).add(up.scale(1.2)),
                p.get().subtract(f.get().scale(0.4)).add(up.scale(0.9))};
        sceneShot(hand - 2, "scene_hand_0", sideFar);
        step(1, () -> {
            int[] seen = com.omori.omorimod.client.stranger.LastSceneRenderer.drawnForTests();
            check("no RED HAND yet (" + java.util.Arrays.toString(seen) + ")", seen[0] == 0);
        });
        sceneShot(hand + 1, "scene_hand_1", sideFar);
        step(1, () -> {
            int[] seen = com.omori.omorimod.client.stranger.LastSceneRenderer.drawnForTests();
            check("one of BLACK SPACE's RED HANDS there in the air behind them, at once (" + java.util.Arrays.toString(seen) + ")", seen[0] == 1);
        });
        sceneShot(hand + 7, "scene_hand_2", behindLow);
        sceneShot(hand + 12, "scene_hand_3", sideFar);
        sceneShot(hand + 16, "scene_hand_4", over);
        sceneShot(hand + 20, "scene_hand_5", behind);
        sceneShot(touch - 3, "scene_hand_6", sideFar);
        step(1, () -> check("...they OMORI as it comes to their back", !com.omori.omorimod.client.Unmasked.plain(mc.player.getUUID())));
        sceneShot(touch + 1, "scene_touch_1", sideFar);
        step(1, () -> check("...its touch: their own for good, the knife gone", com.omori.omorimod.client.Unmasked.plain(mc.player.getUUID())
                && com.omori.omorimod.client.LastStandClient.knifeHidden(mc.player, com.omori.omorimod.item.KnifeRules.knifeOf(mc.player))));
        sceneShot(touch + 4, "scene_touch_2", behindLow);
        sceneShot(touch + 7, "scene_touch_3", sideFar);
        sceneShot(touch + 10, "scene_sink_1", sideFar);
        step(1, () -> {
            int[] seen = com.omori.omorimod.client.stranger.LastSceneRenderer.drawnForTests();
            check("...and it is gone, as it came (" + java.util.Arrays.toString(seen) + ")", seen[0] == 0);
        });
        sceneShot(touch + 16, "scene_sink_2", sideFar);
        sceneShot(lain + 4, "scene_lain_side", side);
        sceneShot(lain + 14, "scene_lain_before", before);
        sceneShot(lain + 24, "scene_lain_behind", behind);
        // The door: before it to a side, from beside its plane, from behind it.
        int door = com.omori.omorimod.stranger.LastScene.DOOR, opens = com.omori.omorimod.stranger.LastScene.DOOR_OPENS,
                shell = com.omori.omorimod.stranger.LastScene.SHELL, walks = com.omori.omorimod.stranger.LastScene.WALKS;
        java.util.function.Supplier<Vec3[]> doorFront = () -> new Vec3[]{d.get().add(df.get().scale(3.6)).add(dl.get().scale(1.5)).add(up.scale(1.5)),
                d.get().add(df.get().scale(0.2)).add(up.scale(1.0))};
        java.util.function.Supplier<Vec3[]> doorEdge = () -> new Vec3[]{d.get().add(dl.get().scale(3.4)).add(df.get().scale(0.5)).add(up.scale(1.3)),
                d.get().add(df.get().scale(0.1)).add(up.scale(1.0))};
        java.util.function.Supplier<Vec3[]> doorBack = () -> new Vec3[]{d.get().subtract(df.get().scale(3.2)).add(dl.get().scale(1.6)).add(up.scale(1.5)),
                d.get().add(up.scale(1.0))};
        java.util.function.Supplier<Vec3[]> doorRight = () -> new Vec3[]{d.get().add(df.get().scale(2.8)).subtract(dl.get().scale(2.2)).add(up.scale(1.4)),
                d.get().add(df.get().scale(0.3)).add(up.scale(1.0))};
        sceneShot(door + 16, "scene_door_shut", doorFront);
        step(1, () -> check("a door of BLACK SPACE behind STRANGER (" + doorSeen(mc) + ")", doorSeen(mc) != null));
        sceneShot(opens + 16, "scene_door_opening_1", doorFront);
        sceneShot(opens + 32, "scene_door_opening_2", doorFront);
        sceneShot(shell + 5, "scene_shell_1", doorFront);
        sceneShot(shell + 11, "scene_shell_2", doorEdge);
        sceneShot(shell + 16, "scene_shell_3", doorFront);
        sceneShot(shell + 21, "scene_shell_4", doorBack);
        sceneShot(shell + 26, "scene_shell_5", doorFront);
        sceneShot(shell + 34, "scene_shell_6", doorRight);
        sceneShot(shell + 42, "scene_shell_lean", doorFront);
        step(1, () -> {
            var out = shellSeen(mc);
            check("OMORI's shell out of it, by its door (" + (out == null ? null : out.position().subtract(d.get())) + " from its foot)", out != null
                    && "shell".equals(com.omori.omorimod.client.StrangerDuelClient.moveForTests(out.getId())));
        });
        // Its way: beside it, before it.
        java.util.function.Supplier<Vec3[]> shellSide = () -> {
            var out = shellSeen(mc);
            Vec3 at = out == null ? d.get() : out.position();
            Vec3 ahead = out == null ? df.get() : Vec3.directionFromRotation(0, out.getYRot()), left = new Vec3(ahead.z, 0, -ahead.x);
            return new Vec3[]{at.add(left.scale(3.0)).add(ahead.scale(0.6)).add(up.scale(1.2)), at.add(up.scale(0.95))};
        };
        java.util.function.Supplier<Vec3[]> shellFront = () -> {
            var out = shellSeen(mc);
            Vec3 at = out == null ? d.get() : out.position();
            Vec3 ahead = out == null ? df.get() : Vec3.directionFromRotation(0, out.getYRot()), left = new Vec3(ahead.z, 0, -ahead.x);
            return new Vec3[]{at.add(ahead.scale(3.2)).subtract(left.scale(1.0)).add(up.scale(1.3)), at.add(up.scale(0.95))};
        };
        java.util.function.Supplier<Vec3[]> shellBack = () -> {
            var out = shellSeen(mc);
            Vec3 at = out == null ? d.get() : out.position();
            Vec3 ahead = out == null ? df.get() : Vec3.directionFromRotation(0, out.getYRot()), left = new Vec3(ahead.z, 0, -ahead.x);
            return new Vec3[]{at.subtract(ahead.scale(3.6)).add(left.scale(1.2)).add(up.scale(1.6)), at.add(up.scale(0.9))};
        };
        int pace = com.omori.omorimod.stranger.LastScene.PACE;
        sceneShot(walks + 7, "scene_walk_1", shellSide);
        sceneShot(walks + 15, "scene_walk_2", shellSide);
        sceneShot(walks + 20, "scene_walk_3", shellSide);
        sceneShot(walks + pace + 8, "scene_walk_4", shellFront);
        sceneShot(walks + pace + 16, "scene_walk_5", shellFront);
        // Its knife hand, from a block and a half off at its right ("no vi el cuchillo en la mano de el omori npc mientras se movia").
        java.util.function.Supplier<Vec3[]> shellKnife = () -> {
            var out = shellSeen(mc);
            Vec3 at = out == null ? d.get() : out.position();
            Vec3 ahead = out == null ? df.get() : Vec3.directionFromRotation(0, out.getYRot()), left = new Vec3(ahead.z, 0, -ahead.x);
            Vec3 fist = at.subtract(left.scale(0.38)).add(up.scale(0.72));
            return new Vec3[]{fist.subtract(left.scale(1.5)).add(ahead.scale(0.7)).add(up.scale(0.25)), fist};
        };
        int[] knives = new int[1];
        step(1, () -> knives[0] = com.omori.omorimod.client.LastStandClient.drawnForTests()[3]);
        sceneShot(walks + 2 * pace + 6, "scene_knife_1", shellKnife);
        sceneShot(walks + 2 * pace + 14, "scene_knife_2", shellKnife);
        step(1, () -> {
            int drawn = com.omori.omorimod.client.LastStandClient.drawnForTests()[3] - knives[0];
            check("its knife handed to be drawn in its hand as it walks (" + drawn + " times in those ticks)", drawn > 0);
        });
        serverCheck(1, "...and in its hand still for the server: whom it was's own RED KNIFE, its name on it, not the other one they carry", player ->
                shellHasTheirs(player, last.shell(), com.omori.omorimod.item.KnifeKind.RED));
        sceneShot(walks + 3 * pace + 9, "scene_walk_6", shellBack);
        sceneShot(walks + 4 * pace + 15, "scene_walk_7", shellSide);
        // (All of it from high at a side.)
        java.util.function.Supplier<Vec3[]> wide = () -> new Vec3[]{c.get().add(r.get().scale(7.5)).add(f.get().scale(3.0)).add(up.scale(5.0)),
                c.get().add(f.get().scale(1.0)).add(up.scale(0.6))};
        sceneShot(walks + 6 * pace + 10, "scene_wide_1", wide);
        sceneShot(walks + 9 * pace + 10, "scene_wide_2", wide);
        sceneShot(walks + 11 * pace + 14, "scene_walk_8", shellSide);
        // At STRANGER's side: from before STRANGER (where whom it speaks to lies), from beside both.
        int arrives = com.omori.omorimod.stranger.LastScene.ARRIVES, raises = com.omori.omorimod.stranger.LastScene.RAISES,
                black = com.omori.omorimod.stranger.LastScene.BLACK;
        java.util.function.Supplier<Vec3[]> strangerFront = () -> new Vec3[]{c.get().add(f.get().scale(3.6)).add(r.get().scale(0.5)).add(up.scale(1.4)),
                c.get().add(up.scale(0.95))};
        java.util.function.Supplier<Vec3[]> strangerSide = () -> {
            var out = shellSeen(mc);
            // (From before them both, on the side OMORI's shell is on.)
            double its = out == null ? 1 : Math.signum(out.position().subtract(c.get()).dot(r.get()));
            return new Vec3[]{c.get().add(r.get().scale(2.7 * its)).add(f.get().scale(2.5)).add(up.scale(1.5)), c.get().add(f.get().scale(0.2)).add(up.scale(1.0))};
        };
        java.util.function.Supplier<Vec3[]> strangerOther = () -> {
            var out = shellSeen(mc);
            // (And from the side it is not on.)
            double its = out == null ? 1 : Math.signum(out.position().subtract(c.get()).dot(r.get()));
            return new Vec3[]{c.get().subtract(r.get().scale(3.3 * its)).add(f.get().scale(0.9)).add(up.scale(1.4)), c.get().add(f.get().scale(0.2)).add(up.scale(1.0))};
        };
        java.util.function.Supplier<Vec3[]> strangerOver = () -> new Vec3[]{c.get().add(f.get().scale(4.4)).add(r.get().scale(1.6)).add(up.scale(2.8)),
                c.get().add(up.scale(0.5))};
        sceneShot(arrives + 5, "scene_arrives", strangerFront);
        step(1, () -> {
            var out = shellSeen(mc);
            double from = out == null ? -1 : out.position().distanceTo(c.get());
            check("at STRANGER's side (" + from + " blocks from it), the door gone", out != null && from < 1.8 && doorSeen(mc) == null);
        });
        sceneShot(raises + 30, "scene_raise_1", strangerFront);
        sceneShot(raises + 60, "scene_raise_2", strangerSide);
        sceneShot(raises + 75, "scene_raise_other", strangerOther);
        sceneShot(raises + 90, "scene_raise_3", strangerFront);
        sceneShot(raises + 112, "scene_raised_side", strangerSide);
        sceneShot(black - 6, "scene_raised_front", strangerFront);
        step(1, () -> check("nothing before it while its knife is up (" + java.util.Arrays.toString(com.omori.omorimod.client.stranger.LastSceneCensor
                .drawnForTests()) + ")", com.omori.omorimod.client.stranger.LastSceneCensor.drawnForTests()[1] == 0));
        // In the black of the one it holds, for one who looks on: a black square over the two of them, from wherever.
        int[] stabs = com.omori.omorimod.stranger.LastScene.STABS;
        java.util.function.Consumer<String> censored = where -> {
            float[] square = com.omori.omorimod.client.stranger.LastSceneCensor.drawnForTests();
            var out = shellSeen(mc);
            boolean stranger = true, shellToo = out != null;
            for (double y : new double[]{0.15, 0.5, 0.9}) {
                stranger &= com.omori.omorimod.client.stranger.LastSceneCensor.hidesForTests(c.get().add(0, y, 0));
            }
            for (double y : new double[]{0.3, 1.0, 1.75}) {
                shellToo &= out != null && com.omori.omorimod.client.stranger.LastSceneCensor.hidesForTests(out.position().add(0, y, 0));
            }
            check("a black square over the two of them, " + where + " (" + java.util.Arrays.toString(square) + "): STRANGER hidden (" + stranger
                    + "), OMORI's shell hidden (" + shellToo + ")", square[1] >= 0.999F && stranger && shellToo);
        };
        sceneShot(stabs[0] - 4, "scene_stab_1a", strangerSide);
        step(1, () -> censored.accept("from before them at a side"));
        sceneShot(stabs[0] + 2, "scene_stab_1b", strangerSide);
        sceneShot(stabs[1] + 2, "scene_stab_2", strangerFront);
        step(1, () -> censored.accept("from where whom it holds lies"));
        sceneShot(stabs[2] + 2, "scene_stab_3", strangerOther);
        step(1, () -> censored.accept("from their other side"));
        sceneShot(stabs[3] + 3, "scene_stab_4", strangerFront);
        step(1, () -> {
            float[] square = com.omori.omorimod.client.stranger.LastSceneCensor.drawnForTests();
            check("...the four numbers on it (" + square[2] + ")", square[2] == 4);
        });
        int hands = com.omori.omorimod.stranger.LastScene.HANDS, taken = com.omori.omorimod.stranger.LastScene.TAKEN;
        sceneShot(hands + 4, "scene_hands_1", strangerOver);
        sceneShot(hands + 10, "scene_hands_2", strangerOver);
        step(1, () -> {
            int[] seen = com.omori.omorimod.client.stranger.LastSceneRenderer.drawnForTests();
            float[] square = com.omori.omorimod.client.stranger.LastSceneCensor.drawnForTests();
            check("the RED HANDS there round STRANGER, through the air onto it (" + java.util.Arrays.toString(seen) + "), the square over it alone ("
                    + java.util.Arrays.toString(square) + ")", seen[1] >= 5 && square[0] < 2.5F && square[1] >= 0.999F
                    && com.omori.omorimod.client.stranger.LastSceneCensor.hidesForTests(c.get().add(0, 0.5, 0)));
        });
        sceneShot(taken - 2, "scene_hands_3", strangerOver);
        sceneShot(taken + 3, "scene_taken_1", strangerOver);
        step(1, () -> {
            int[] seen = com.omori.omorimod.client.stranger.LastSceneRenderer.drawnForTests();
            check("STRANGER taken: gone, its black on the floor (" + java.util.Arrays.toString(seen) + "), the square where it was still", seen[2] == 1
                    && strangerId(mc) < 0 && com.omori.omorimod.client.stranger.LastSceneCensor.drawnForTests()[1] >= 0.999F);
        });
        // Hauled off: the door it is taken out by (e), the way that faces (ef: back along the trail) and its left (el);
        // on which of its sides whom it holds lies.
        java.util.function.Supplier<Vec3> e = com.omori.omorimod.client.LastStandClient::exit;
        java.util.function.Supplier<Vec3> ef = () -> Vec3.directionFromRotation(0, com.omori.omorimod.client.LastStandClient.exitYaw());
        java.util.function.Supplier<Vec3> el = () -> {
            Vec3 left = new Vec3(ef.get().z, 0, -ef.get().x);
            return left.scale(Math.signum(p.get().subtract(e.get()).dot(left)));
        };
        java.util.function.Supplier<Vec3[]> dragWide = () -> new Vec3[]{c.get().lerp(e.get(), 0.5).add(el.get().scale(4.2)).add(up.scale(2.4)),
                c.get().lerp(e.get(), 0.55).add(up.scale(0.5))};
        java.util.function.Supplier<Vec3[]> dragOver = () -> new Vec3[]{c.get().lerp(e.get(), 0.5).add(el.get().scale(0.8)).add(up.scale(5.2)),
                c.get().lerp(e.get(), 0.55).add(up.scale(0.1))};
        java.util.function.Supplier<Vec3[]> exitFront = () -> new Vec3[]{e.get().add(ef.get().scale(3.2)).add(el.get().scale(1.5)).add(up.scale(1.4)),
                e.get().add(ef.get().scale(0.3)).add(up.scale(0.8))};
        java.util.function.Supplier<Vec3[]> exitClose = () -> new Vec3[]{e.get().add(ef.get().scale(1.7)).add(el.get().scale(1.1)).add(up.scale(0.8)),
                e.get().add(ef.get().scale(0.35)).add(up.scale(0.35))};
        java.util.function.Supplier<Vec3[]> exitSide = () -> new Vec3[]{e.get().add(el.get().scale(2.6)).add(ef.get().scale(0.35)).add(up.scale(0.9)),
                e.get().add(ef.get().scale(0.35)).add(up.scale(0.6))};
        java.util.function.Supplier<Vec3[]> exitOther = () -> new Vec3[]{e.get().subtract(el.get().scale(2.2)).add(ef.get().scale(0.9)).add(up.scale(0.9)),
                e.get().add(ef.get().scale(0.35)).add(up.scale(0.5))};
        java.util.function.Supplier<Vec3[]> exitBack = () -> new Vec3[]{e.get().subtract(ef.get().scale(2.4)).add(el.get().scale(1.1)).add(up.scale(1.2)),
                e.get().add(ef.get().scale(0.3)).add(up.scale(0.6))};
        java.util.function.Supplier<Vec3[]> exitOver = () -> new Vec3[]{e.get().add(ef.get().scale(0.7)).add(el.get().scale(0.5)).add(up.scale(3.0)),
                e.get().add(ef.get().scale(0.35))};
        // (From where the eyes of the one it holds are; a step nearer, clear of their body.)
        java.util.function.Supplier<Vec3[]> theirs = () -> new Vec3[]{p.get().add(up.scale(Math.max(0.3, com.omori.omorimod.client.LastStandClient
                .eyesOf(mc.player, 0)))).add(e.get().subtract(p.get()).multiply(1, 0, 1).normalize()), e.get().add(up.scale(0.7))};
        sceneShot(taken + 9, "scene_drag_0", strangerOver);
        step(1, () -> LOGGER.info("[OMORITEST] whom it holds {} blocks from STRANGER; the door out {} blocks from it, {} from them, {} toward them",
                p.get().distanceTo(c.get()), e.get().distanceTo(c.get()), e.get().distanceTo(p.get()),
                e.get().subtract(c.get()).multiply(1, 0, 1).normalize().dot(f.get())));
        sceneShot(taken + 16, "scene_drag_1", dragWide);
        // Its strides back to whom it was, as STRANGER is hauled off.
        int from = com.omori.omorimod.stranger.LastScene.STEPS;
        sceneShot(from + 2, "scene_stride_1", shellSide);
        sceneShot(taken + 28, "scene_drag_2", exitFront);
        Vec3[] squareAt = new Vec3[2];
        step(1, () -> squareAt[0] = com.omori.omorimod.client.LastStandClient.taken(com.omori.omorimod.client.LastStandClient.cutAge(0)));
        sceneShot(taken + 40, "scene_drag_3", dragWide);
        sceneShot(from + com.omori.omorimod.stranger.LastScene.STEP - 4, "scene_stride_2", shellFront);
        sceneShot(taken + 50, "scene_drag_4", exitFront);
        sceneShot(taken + 60, "scene_drag_5", dragWide);
        step(1, () -> {
            int[] seen = com.omori.omorimod.client.stranger.LastSceneRenderer.drawnForTests();
            float t = com.omori.omorimod.client.LastStandClient.cutAge(0);
            squareAt[1] = com.omori.omorimod.client.LastStandClient.taken(t);
            float[] square = com.omori.omorimod.client.stranger.LastSceneCensor.drawnForTests();
            check("hauled along the floor by the RED HANDS (" + java.util.Arrays.toString(seen) + "), " + squareAt[0].distanceTo(squareAt[1])
                    + " blocks on in those ticks, the square with it (" + java.util.Arrays.toString(square) + "), its door open before it ("
                    + com.omori.omorimod.client.stranger.LastSceneExit.drawnForTests()[0] + ")", seen[1] >= 5 && square[1] >= 0.999F
                    && squareAt[0].distanceTo(squareAt[1]) > 0.5 && squareAt[1].distanceTo(e.get()) < squareAt[0].distanceTo(e.get())
                    && com.omori.omorimod.client.stranger.LastSceneCensor.hidesForTests(squareAt[1].add(0, 0.4, 0))
                    && com.omori.omorimod.client.stranger.LastSceneExit.drawnForTests()[0] == 105);
        });
        sceneShot(taken + 68, "scene_drag_6", dragOver);
        sceneShot(from + 2 * com.omori.omorimod.stranger.LastScene.STEP, "scene_stride_3", wide);
        sceneShot(taken + 86, "scene_drag_7", dragWide);
        sceneShot(taken + 94, "scene_drag_8", exitSide);
        java.util.function.Supplier<Vec3[]> met = () -> new Vec3[]{p.get().add(r.get().scale(3.2)).subtract(f.get().scale(0.8)).add(up.scale(1.4)),
                p.get().subtract(f.get().scale(0.5)).add(up.scale(0.8))};
        java.util.function.IntSupplier meets = () -> com.omori.omorimod.stranger.LastScene.meets(com.omori.omorimod.client.LastStandClient.steps());
        java.util.function.IntSupplier lifts = () -> com.omori.omorimod.stranger.LastScene.lifts(com.omori.omorimod.client.LastStandClient.steps());
        sceneShot(() -> meets.getAsInt() - 16, "scene_drag_9", exitFront);
        sceneShot(() -> meets.getAsInt() - 11, "scene_drag_10", exitSide);
        sceneShot(() -> meets.getAsInt() - 7, "scene_drag_11", dragOver);
        sceneShot(() -> meets.getAsInt() - 4, "scene_meets", met);
        sceneShot(() -> meets.getAsInt() + 3, "scene_met", met);
        sceneShot(() -> meets.getAsInt() + 10, "scene_drag_12", exitFront);
        // As the black lifts from the eyes of the one it holds: the square gone as it does; a leg out of that door.
        sceneShot(() -> lifts.getAsInt() + 9, "scene_exit_1", exitFront);
        sceneShot(() -> lifts.getAsInt() + 14, "scene_exit_2", theirs);
        sceneShot(() -> lifts.getAsInt() + 17, "scene_rise_1", side);
        sceneShot(() -> lifts.getAsInt() + 20, "scene_exit_3", exitFront);
        sceneShot(() -> lifts.getAsInt() + 23, "scene_rise_2", side);
        sceneShot(() -> lifts.getAsInt() + 26, "scene_exit_4", exitClose);
        float[][] leg = new float[4][];
        step(1, () -> leg[0] = com.omori.omorimod.client.stranger.LastSceneExit.drawnForTests());
        sceneShot(() -> lifts.getAsInt() + 29, "scene_rise_3", side);
        sceneShot(() -> lifts.getAsInt() + 32, "scene_exit_5", exitSide);
        step(1, () -> {
            float[] square = com.omori.omorimod.client.stranger.LastSceneCensor.drawnForTests();
            check("...the black lifted from their eyes: the square gone with it (" + java.util.Arrays.toString(square) + "); at the end of its black a"
                    + " black door swinging shut, a leg out of it (" + java.util.Arrays.toString(leg[0]) + ")", square[1] < 0.2F && leg[0][0] > 30
                    && leg[0][0] < 105 && leg[0][1] > 0.6F);
        });
        sceneShot(() -> lifts.getAsInt() + 35, "scene_exit_6", exitClose);
        step(1, () -> leg[1] = com.omori.omorimod.client.stranger.LastSceneExit.drawnForTests());
        sceneShot(() -> lifts.getAsInt() + 38, "scene_exit_7", exitClose);
        sceneShot(() -> lifts.getAsInt() + 41, "scene_exit_8", exitOver);
        sceneShot(() -> lifts.getAsInt() + 44, "scene_exit_9", exitBack);
        sceneShot(() -> lifts.getAsInt() + 47, "scene_exit_10", exitOther);
        sceneShot(() -> lifts.getAsInt() + 50, "scene_rise_4", side);
        sceneShot(() -> lifts.getAsInt() + 53, "scene_exit_11", exitClose);
        sceneShot(() -> lifts.getAsInt() + 57, "scene_exit_12", exitSide);
        sceneShot(() -> lifts.getAsInt() + 62, "scene_exit_13", theirs);
        step(1, () -> {
            leg[2] = com.omori.omorimod.client.stranger.LastSceneExit.drawnForTests();
            check("...dragged in, a pull at a time, the door on it (" + java.util.Arrays.toString(leg[1]) + ", then " + java.util.Arrays.toString(leg[2])
                    + ")", leg[1][0] > 5 && leg[2][0] > 5 && leg[2][0] < leg[1][0] && leg[2][1] > 0.1F && leg[2][1] < leg[1][1] - 0.2F);
        });
        sceneShot(() -> lifts.getAsInt() + 68, "scene_exit_14", exitClose);
        sceneShot(() -> lifts.getAsInt() + 71, "scene_exit_15", exitClose);
        sceneShot(() -> lifts.getAsInt() + 75, "scene_exit_16", exitFront);
        step(1, () -> {
            leg[3] = com.omori.omorimod.client.stranger.LastSceneExit.drawnForTests();
            check("...all of it in, the door shut (" + java.util.Arrays.toString(leg[3]) + ")", leg[3][0] == 0 && leg[3][1] == 0);
        });
        sceneShot(() -> lifts.getAsInt() + 80, "scene_exit_17", theirs);
        sceneShot(() -> lifts.getAsInt() + 87, "scene_rise_5", side);
        sceneShot(() -> lifts.getAsInt() + 92, "scene_exit_18", exitFront);
        sceneShot(() -> lifts.getAsInt() + 95, "scene_rise_6", side);
        sceneShot(() -> com.omori.omorimod.stranger.LastScene.ends(com.omori.omorimod.client.LastStandClient.steps()) - 2, "scene_up", beforeLow);
        until(200, "(all of it over)", () -> com.omori.omorimod.client.LastStandClient.cutAge(0) < 0);
        step(1, () -> check("...and gone (" + java.util.Arrays.toString(com.omori.omorimod.client.stranger.LastSceneExit.drawnForTests()) + ")",
                com.omori.omorimod.client.LastStandClient.cutAge(0) < 0));
        until(40, "...the way down into the hall open to them, its KEY there", () -> com.omori.omorimod.stairs.HandStairs.client.beaten()
                && !com.omori.omorimod.stairs.HandStairs.client.key());
        step(10, () -> {
            check("...up again, OMORI, its knife theirs", !com.omori.omorimod.client.Unmasked.plain(mc.player.getUUID())
                    && !com.omori.omorimod.client.LastStandClient.knifeHidden(mc.player, com.omori.omorimod.item.KnifeRules.knifeOf(mc.player))
                    && shellSeen(mc) == null && !"held".equals(com.omori.omorimod.client.StrangerDuelClient.moveForTests(mc.player.getId())));
            Vec3[] v = wide.get();
            OmoriTestMod.cameraAt(v[0], v[1]);
        });
        step(6, () -> screenshot("omoritest_scene_after_wide.png"));
        step(1, () -> {
            var stain = com.omori.omorimod.network.StrangerStainPayload.client();
            Vec3 at = new Vec3(stain.x(), stain.y(), stain.z());
            OmoriTestMod.cameraAt(at.add(0.01, 8, 0), at);
        });
        step(6, () -> screenshot("omoritest_scene_stain_top.png"));
        step(1, () -> {
            OmoriTestMod.cameraAt(null, null);
            mc.options.hideGui = false;
            mc.player.getInventory().selected = 0;
            com.omori.omorimod.stranger.StrangerDuel.chanceForTests = -1;
            StrangerFight.stillForTests = false;
            StrangerFight.holdForTests = false;
        });
        commands(1, "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(1, "vastforest church reset", "blackspace @s reset", "effect clear @s", "clear @s omori:dull_knife", "omoriknife set shiny_knife",
                "clear @s omori:shiny_knife");
    }

    /** Its own knife made one of that kind, with a name of its own on it; and another one carried, a DULL KNIFE, in its fifth slot. */
    private static void ownKnife(ServerPlayer player, com.omori.omorimod.item.KnifeKind kind) {
        com.omori.omorimod.item.KnifeRules.become(player, kind);
        player.getInventory().getItem(com.omori.omorimod.item.KnifeRules.KNIFE_SLOT).set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                net.minecraft.network.chat.Component.literal("Theirs"));
        player.getInventory().setItem(4, new net.minecraft.world.item.ItemStack(com.omori.omorimod.item.KnifeKind.DULL.item()));
    }

    /**
     * Whether OMORI's shell has in its hand the very knife that player had as OMORI (the user, 2026-12-31: "el cuchillo que
     * lleva el npc de omori debe ser el que tenia el jugador durante la cinematica"): that kind, what is on it too, with
     * another of its knives selected.
     */
    private static boolean shellHasTheirs(ServerPlayer player, @Nullable com.omori.omorimod.stranger.OmoriShell shell,
                                          com.omori.omorimod.item.KnifeKind kind) {
        var held = shell == null ? net.minecraft.world.item.ItemStack.EMPTY : shell.getMainHandItem();
        LOGGER.info("[OMORITEST] OMORI's shell has {} ({}); whom it was {}, and {} selected", held, held.getHoverName().getString(),
                com.omori.omorimod.item.KnifeRules.knifeOf(player), player.getMainHandItem());
        return com.omori.omorimod.item.KnifeKind.of(held) == kind && held.getHoverName().getString().equals("Theirs")
                && net.minecraft.world.item.ItemStack.isSameItemSameComponents(held, com.omori.omorimod.item.KnifeRules.knifeOf(player))
                && com.omori.omorimod.item.KnifeKind.of(player.getMainHandItem()) == com.omori.omorimod.item.KnifeKind.DULL;
    }

    /** What the chat shows now: all its lines' letters, and those struck through. */
    private static String[] chatShown(Minecraft mc) {
        StringBuilder all = new StringBuilder(), struck = new StringBuilder();
        try {
            var field = net.minecraft.client.gui.components.ChatComponent.class.getDeclaredField("trimmedMessages");
            field.setAccessible(true);
            for (Object line : (java.util.List<?>) field.get(mc.gui.getChat())) {
                ((net.minecraft.client.GuiMessage.Line) line).content().accept((index, style, point) -> {
                    all.appendCodePoint(point);
                    if (style.isStrikethrough()) {
                        struck.appendCodePoint(point);
                    }
                    return true;
                });
                all.append('\n');
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        return new String[]{all.toString(), struck.toString()};
    }

    /**
     * Its second phase, worn out (the user, 2026-12-29), a part of its own (-Psections=church_stranger_tired): OMORI's

     * basic hits past its DEFENSE, 20% of them (40% in this phase); its parry with both arms, 15 of its JUICE, pushed
     * back; its attack faster, then the SOMETHING's tendril, parried or flinging; how it stands and walks.
     */
    private static void strangersTired(Minecraft mc) {
        section("church_stranger_tired");
        onItsStage();
        float[] in = new float[1];
        step(1, () -> net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, false,
                net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent.class, event -> {
                    if (event.getEntity() instanceof com.omori.omorimod.headspace.StrangerPlayer) {
                        in[0] = event.getAmount();
                    }
                }));
        serverCheck(10, "(OMORI before it)", player -> {
            facing(player, 2);
            return true;
        });
        serverCheck(30, "...OMORI's basic hit on it: a fifth of it, its DEFENSE not counted", player -> takes(player, in, 0.2F));

        step(1, StrangerFight::dryForTests);
        step(10, () -> {
            float[] v = com.omori.omorimod.client.StrangerDuelClient.channelsForTests(strangerId(mc));
            check("...in its second phase it stands worn out, its SOMETHING round it",
                    com.omori.omorimod.client.StrangerDuelClient.wearyForTests(strangerId(mc))
                            && com.omori.omorimod.client.StrangerWounds.wrapForTests());
            check("...hunched, its arms hanging, its head to one side", v[com.omori.omorimod.client.FollowUpMotion.TORSO_PITCH] > 0.15F
                    && Math.abs(v[com.omori.omorimod.client.FollowUpMotion.L_ARM_PITCH] + 0.23F) < 0.25F
                    && v[com.omori.omorimod.client.FollowUpMotion.HEAD_ROLL] > 0.3F);
        });
        commands(1, "gamemode creative");
        step(1, () -> mc.options.hideGui = true);
        serverCheck(1, "(its stance, before it)", player -> {
            viewOf(player, 0.2, 2.6, 0.15, 10);
            return true;
        });
        step(30, () -> screenshot("omoritest_tired_idle_front.png"));
        serverCheck(1, "(its left side)", player -> {
            viewOf(player, 2.6, 0.2, 0.15, 10);
            return true;
        });
        step(20, () -> screenshot("omoritest_tired_idle_side.png"));
        serverCheck(1, "(behind it)", player -> {
            viewOf(player, 0.8, -2.4, 0.25, 12);
            return true;
        });
        step(20, () -> screenshot("omoritest_tired_idle_back.png"));
        // Walking: moved along a little each tick (its brain held still), seen from its side.
        serverCheck(1, "(its side, to see it walk)", player -> {
            var stranger = ChurchStranger.standing();
            Vec3 way = towardMiddle(stranger.position());
            stranger.setYRot(yawTo(way));
            stranger.setYHeadRot(yawTo(way));
            stranger.yBodyRot = yawTo(way);
            viewOf(player, 3.4, 1.2, 0.2, 10);
            return true;
        });
        step(20, () -> {
        });
        for (int i = 0; i < 26; i++) {
            step(1, () -> withServerPlayer(player -> {
                var stranger = ChurchStranger.standing();
                stranger.setPos(stranger.position().add(Vec3.directionFromRotation(0, stranger.getYRot()).scale(0.1)));
            }));
            if (i == 12 || i == 17) {
                int frame = i;
                step(0, () -> screenshot("omoritest_tired_walk_" + frame + ".png"));
            }
        }
        commands(1, "gamemode survival");
        step(1, () -> mc.options.hideGui = false);
        serverCheck(10, "(OMORI before it)", player -> {
            facing(player, 2);
            return true;
        });
        serverCheck(30, "...in its second phase two fifths of OMORI's hit get to it", player -> takes(player, in, 0.4F));

        // Its parry: both arms, 15 of its JUICE, pushed back, the boards' dust under its feet.
        int[] juice = new int[1], dust = new int[1];
        Vec3[] stood = new Vec3[1];
        serverCheck(10, "(its parry sure; OMORI before it)", player -> {
            com.omori.omorimod.stranger.StrangerDuel.chanceForTests = 1;
            facing(player, 2);
            return true;
        });
        serverCheck(30, "...parried: no hit, 15 of its JUICE", player -> {
            var stranger = ChurchStranger.standing();
            juice[0] = JuiceUtil.get(stranger).current();
            stood[0] = stranger.position();
            stranger.invulnerableTime = 0;
            dust[0] = com.omori.omorimod.client.StrangerDuelClient.dustForTests();
            player.attack(stranger);
            return stranger.getHealth() == 999 && StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.BRACE
                    && JuiceUtil.get(stranger).current() == juice[0] - 15;
        });
        step(3, () -> {
            check("...seen: both its arms up, trembling", "guard".equals(move(mc)));
            screenshot("omoritest_tired_brace1.png");
        });
        step(4, () -> screenshot("omoritest_tired_brace2.png"));
        serverCheck(6, "...pushed back over the boards, their dust from under its feet", player ->
                ChurchStranger.standing().position().distanceTo(stood[0]) > 0.8
                        && com.omori.omorimod.client.StrangerDuelClient.dustForTests() > dust[0] + 20);
        commands(10, "gamemode creative");
        step(1, () -> mc.options.hideGui = true);
        serverCheck(1, "(before it)", player -> {
            viewOf(player, 0.1, 2.4, 0, 8);
            return true;
        });
        serverCheck(20, "(its parry again)", player -> {
            var stranger = ChurchStranger.standing();
            stranger.invulnerableTime = 0;
            player.attack(stranger);
            return StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.BRACE;
        });
        serverCheck(1, "(seen from its side)", player -> {
            viewOf(player, 3.0, 0.3, 0.2, 10);
            return true;
        });
        step(3, () -> screenshot("omoritest_tired_brace_side1.png"));
        step(4, () -> screenshot("omoritest_tired_brace_side2.png"));
        // In the middle of its swing: broken off, and back in at once.
        commands(10, "gamemode survival");
        step(1, () -> mc.options.hideGui = false);
        serverCheck(20, "(its attack coming at OMORI)", player -> {
            facing(player, 2.2);
            return StrangerFight.strikeForTests(player);
        });
        serverCheck(4, "...OMORI's knife in its swing: parried, the swing broken off", player -> {
            var stranger = ChurchStranger.standing();
            stranger.invulnerableTime = 0;
            player.attack(stranger);
            return StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.BRACE;
        });
        serverUntil(20, "...and back in at once", player -> StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.STRIKE);
        until(10, "...OMORI's to parry", com.omori.omorimod.client.StrangerDuelClient::promptForTests);
        until(20, "(its window)", () -> com.omori.omorimod.client.StrangerDuelClient.opensInForTests() <= 0);
        step(1, com.omori.omorimod.client.StrangerDuelClient::rightClickForTests);
        serverUntil(10, "...turned aside", player -> StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.REEL);
        step(1, () -> check("...its attack a little faster: 14 ticks with none of OMORI's parries (16 in its first phase), its window no longer",
                com.omori.omorimod.stranger.StrangerDuel.windUp(0, true) == 14 && com.omori.omorimod.stranger.StrangerDuel.window(0, true) <= 14));
        // Its attack, seen from behind OMORI.
        step(40, () -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
        serverCheck(20, "(its attack, seen)", player -> {
            facing(player, 2.2);
            return StrangerFight.strikeForTests(player);
        });
        step(3, () -> screenshot("omoritest_tired_attack1.png"));
        step(5, () -> screenshot("omoritest_tired_attack2.png"));
        step(3, () -> screenshot("omoritest_tired_attack3.png"));
        step(2, () -> screenshot("omoritest_tired_attack4.png"));
        step(1, () -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));

        // Its SOMETHING's tendril after its shears, parried.
        int[] before = new int[1], sentBefore = new int[1];
        long[] gapAt = new long[2];
        serverCheck(40, "(OMORI before it, the tendril sure)", player -> {
            com.omori.omorimod.stranger.StrangerDuel.chanceForTests = 0;
            com.omori.omorimod.stranger.StrangerDuel.lashForTests = 1;
            facing(player, 2.5);
            before[0] = StrangerFight.duel().lashesForTests()[1];
            sentBefore[0] = StrangerFight.duel().lashesForTests()[0];
            return StrangerFight.strikeForTests(player);
        });
        int[] shears = new int[2];
        until(20, "(the shears' window)", () -> com.omori.omorimod.client.StrangerDuelClient.promptForTests()
                && com.omori.omorimod.client.StrangerDuelClient.opensInForTests() <= 0);
        step(1, () -> {
            System.arraycopy(com.omori.omorimod.client.StrangerDuelClient.comingForTests(), 0, shears, 0, 2);
            com.omori.omorimod.client.StrangerDuelClient.rightClickForTests();
        });
        // (The user's: half a second between the two.)
        serverUntil(10, "(the shears turned aside, no tendril yet)", player -> {
            gapAt[0] = player.serverLevel().getGameTime();
            return StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.REEL
                    && StrangerFight.duel().lashesForTests()[0] == sentBefore[0];
        });
        serverUntil(30, "(its tendril)", player -> {
            gapAt[1] = player.serverLevel().getGameTime();
            return StrangerFight.duel().lashesForTests()[0] > sentBefore[0];
        });
        step(0, () -> check("...half a second after the parry (" + (gapAt[1] - gapAt[0]) + " ticks)",
                gapAt[1] - gapAt[0] >= 8 && gapAt[1] - gapAt[0] <= 12));
        until(10, "...and its SOMETHING's tendril comes: a second parry", () -> com.omori.omorimod.client.StrangerDuelClient.promptForTests()
                && com.omori.omorimod.client.stranger.LashRenderer.reachForTests() > 0);
        step(0, () -> {
            int[] tendril = com.omori.omorimod.client.StrangerDuelClient.comingForTests();
            LOGGER.info("[OMORITEST] the shears come in {} ticks, window {}; the tendril in {}, window {}", shears[0], shears[1], tendril[0], tendril[1]);
            check("...timed as the shears: its blow as soon, the right click's moment as long", shears[0] > 0 && java.util.Arrays.equals(shears, tendril));
        });
        step(4, () -> screenshot("omoritest_tired_lash_rear.png"));
        step(3, () -> screenshot("omoritest_tired_lash_coil.png"));
        until(20, "(its window)", () -> com.omori.omorimod.client.StrangerDuelClient.opensInForTests() <= 0);
        step(1, com.omori.omorimod.client.StrangerDuelClient::rightClickForTests);
        step(2, () -> screenshot("omoritest_tired_lash_turned.png"));
        serverCheck(1, "...the tendril parried", player -> StrangerFight.duel().lashesForTests()[1] == before[0] + 1);
        step(3, () -> {
            check("...OMORI's knife up into it", "parry".equals(com.omori.omorimod.client.StrangerDuelClient.moveForTests(mc.player.getId())));
            screenshot("omoritest_tired_lash_recoil.png");
        });
        // (The user's: the tendril's parry offered half a second after; and taken the very moment it is.)
        long[] barAt = new long[2];
        serverCheck(40, "(again: a right click the moment its tendril's bar shows)", player -> {
            facing(player, 2.5);
            before[0] = StrangerFight.duel().lashesForTests()[1];
            return StrangerFight.strikeForTests(player);
        });
        until(20, "(the shears' window)", () -> com.omori.omorimod.client.StrangerDuelClient.promptForTests()
                && com.omori.omorimod.client.StrangerDuelClient.opensInForTests() <= 0);
        step(1, () -> {
            barAt[0] = mc.level.getGameTime();
            com.omori.omorimod.client.StrangerDuelClient.rightClickForTests();
        });
        until(5, "(the shears' bar gone)", () -> !com.omori.omorimod.client.StrangerDuelClient.promptForTests());
        until(20, "(its tendril's bar)", () -> {
            barAt[1] = mc.level.getGameTime();
            return com.omori.omorimod.client.StrangerDuelClient.promptForTests();
        });
        step(0, () -> check("...the tendril's bar half a second after the right click on the shears (" + (barAt[1] - barAt[0])
                + " ticks)", barAt[1] - barAt[0] >= 8 && barAt[1] - barAt[0] <= 14));
        until(4, "(its window)", () -> com.omori.omorimod.client.StrangerDuelClient.opensInForTests() <= 0);
        step(0, com.omori.omorimod.client.StrangerDuelClient::rightClickForTests);
        serverCheck(3, "...and a right click right then turns it aside",
                player -> StrangerFight.duel().lashesForTests()[1] == before[0] + 1);
        // Left to land, the shears too: the tendril half a second after their blow; it hurts and flings OMORI.
        float[] hp = new float[1];
        Vec3[] was = new Vec3[1];
        serverCheck(40, "(again, left to land)", player -> {
            facing(player, 2.5);
            before[0] = StrangerFight.duel().lashesForTests()[2];
            sentBefore[0] = StrangerFight.duel().lashesForTests()[0];
            hp[0] = player.getHealth();
            return StrangerFight.strikeForTests(player);
        });
        serverUntil(30, "(the shears land)", player -> {
            gapAt[0] = player.serverLevel().getGameTime();
            return player.getHealth() < hp[0] && StrangerFight.duel().lashesForTests()[0] == sentBefore[0];
        });
        serverUntil(30, "(its tendril)", player -> {
            gapAt[1] = player.serverLevel().getGameTime();
            hp[0] = player.getHealth();
            was[0] = player.position();
            return StrangerFight.duel().lashesForTests()[0] > sentBefore[0];
        });
        step(0, () -> check("...half a second after the blow too (" + (gapAt[1] - gapAt[0]) + " ticks)",
                gapAt[1] - gapAt[0] >= 8 && gapAt[1] - gapAt[0] <= 12));
        // (Seen from its right, its tendril's side.)
        step(1, () -> {
            var stranger = (net.minecraft.world.entity.LivingEntity) mc.level.getEntity(strangerId(mc));
            mc.options.hideGui = true;
            cameraAt(sideOf(stranger, 4.6, 2.1, 1.1), sideOf(stranger, 0, 1.3, 1.1));
        });
        step(4, () -> screenshot("omoritest_tired_lash3p_rear.png"));
        step(5, () -> screenshot("omoritest_tired_lash3p_coil.png"));
        step(4, () -> screenshot("omoritest_tired_lash3p_whip.png"));
        step(3, () -> screenshot("omoritest_tired_lash3p_hit.png"));
        step(5, () -> screenshot("omoritest_tired_lash3p_after.png"));
        // (OMORI's own eyes again first: a client only tells the server where it is while its player is its camera.)
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        serverCheck(20, "...left to land: some damage, OMORI flung blocks off, still on the stage", player -> {
            double flung = player.position().distanceTo(was[0]);
            LOGGER.info("[OMORITEST] the tendril takes {} of OMORI's HEART and flings it {} blocks", hp[0] - player.getHealth(), flung);
            return player.getHealth() < hp[0] && flung > 1.5 && StrangerFight.stage().inflate(0, 4, 0).contains(player.position())
                    && StrangerFight.duel().lashesForTests()[2] == before[0] + 1;
        });
        // Its skills from its worn-out stance, and back into it: OMORI a few blocks off, unhurtable; seen from its side.
        int[] calls = new int[2];
        serverCheck(30, "(OMORI off from it, unhurtable)", player -> {
            com.omori.omorimod.stranger.StrangerDuel.lashForTests = 0;
            player.getAbilities().invulnerable = true;
            player.onUpdateAbilities();
            facing(player, 6);
            calls[0] = StrangerFight.callsForTests()[2];
            calls[1] = StrangerFight.callsForTests()[4];
            return true;
        });
        step(10, () -> {
            var stranger = (net.minecraft.world.entity.LivingEntity) mc.level.getEntity(strangerId(mc));
            mc.options.hideGui = true;
            cameraAt(sideOf(stranger, 4.2, 1.8, 1.0), sideOf(stranger, 0, 1.1, 1.0));
        });
        serverCheck(1, "(its gladioli)", player -> {
            StrangerFight.gladiusForTests();
            StrangerFight.stillForTests = false;
            return true;
        });
        serverUntil(80, "...its gladioli cast from there", player -> StrangerFight.callsForTests()[2] == calls[0] + 1);
        step(2, () -> screenshot("omoritest_tired_gladius1.png"));
        step(6, () -> screenshot("omoritest_tired_gladius2.png"));
        step(8, () -> screenshot("omoritest_tired_gladius3.png"));
        step(10, () -> screenshot("omoritest_tired_gladius4.png"));
        serverCheck(30, "(its tulips)", player -> {
            StrangerFight.tulipsForTests();
            return true;
        });
        // (Long enough: its second phase sometimes calls its vines on the heels of another skill, and they shoot first.)
        serverUntil(600, "...and its tulips", player -> StrangerFight.callsForTests()[4] > calls[1]);
        step(1, () -> {
            var stranger = (net.minecraft.world.entity.LivingEntity) mc.level.getEntity(strangerId(mc));
            cameraAt(sideOf(stranger, 4.2, 1.8, 1.0), sideOf(stranger, 0, 1.1, 1.0));
        });
        step(2, () -> screenshot("omoritest_tired_tulips1.png"));
        step(8, () -> screenshot("omoritest_tired_tulips2.png"));
        serverCheck(1, "(held still again)", player -> {
            StrangerFight.stillForTests = true;
            player.getAbilities().invulnerable = false;
            player.onUpdateAbilities();
            return true;
        });
        step(1, () -> cameraAt(null, null));
        step(1, () -> {
            com.omori.omorimod.stranger.StrangerDuel.chanceForTests = -1;
            com.omori.omorimod.stranger.StrangerDuel.lashForTests = -1;
            StrangerFight.stillForTests = false;
            StrangerFight.holdForTests = false;
            mc.options.hideGui = false;
        });
        commands(1, "gamemode survival", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(1, "vastforest church reset", "blackspace @s reset", "effect clear @s");
    }

    /** OMORI's charged hit on STRANGER: whether {@code share} of it (and of its emotion) gets to it, its DEFENSE aside. */
    private static boolean takes(net.minecraft.server.level.ServerPlayer player, float[] in, float share) {
        var stranger = ChurchStranger.standing();
        stranger.invulnerableTime = 0;
        stranger.setHealth(999);
        in[0] = 0;
        player.attack(stranger);
        float took = 999 - stranger.getHealth();
        float want = (float) (in[0] * share * com.omori.omorimod.stats.EmotionEffects.damageTaken(
                com.omori.omorimod.emotion.EmotionUtil.get(stranger)));
        LOGGER.info("[OMORITEST] OMORI's hit of {} takes {} of its HEART (want {})", in[0], took, want);
        stranger.setHealth(999);
        return in[0] > 5 && Math.abs(took - want) < 0.05F;
    }

    /** OMORI before it, both whole but it at 400 of 999, its knees about to give way. */
    private static void underHalf() {
        serverCheck(20, "(under half its HEART; its knees again, OMORI before it)", player -> {
            facing(player, 2);
            ChurchStranger.standing().setHealth(400);
            StrangerFight.exhaustForTests();
            return true;
        });
        serverUntil(80, "(down)", player -> StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.TIRED);
    }

    private static void clashStarts() {
        serverCheck(10, "(OMORI's knife at it: a clash)", player -> {
            var stranger = ChurchStranger.standing();
            stranger.invulnerableTime = 0;
            player.attack(stranger);
            return StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.CLASH;
        });
    }

    private static String phase() {
        return com.omori.omorimod.client.StrangerDuelClient.phaseForTests();
    }

    /**
     * The clash's keys pressed in order, one every other tick, until {@code done}: counted on its own from the screen's
     * first (the server's word of the next one may be a tick behind).
     */
    private static void pressing(int maxTicks, String name, java.util.function.BooleanSupplier done) {
        int[] at = {-1, 0};
        until(maxTicks, name, () -> {
            if (done.getAsBoolean()) {
                at[0] = -1;
                return true;
            }
            if (at[1]++ < 6 || !com.omori.omorimod.client.StrangerDuelClient.clashScreenForTests()) {
                return false;
            }
            if (at[0] < 0) {
                at[0] = com.omori.omorimod.client.StrangerDuelClient.nextKeyForTests();
            }
            if (at[1] % 2 == 0) {
                com.omori.omorimod.client.StrangerDuelClient.pressForTests(clashKey(at[0]));
                at[0] = (at[0] + 1) % 3;
            }
            return false;
        });
    }

    /** Wrong keys, one every third tick, until {@code done}. */
    private static void fumbling(int maxTicks, String name, java.util.function.BooleanSupplier done) {
        int[] at = {0};
        until(maxTicks, name, () -> {
            if (done.getAsBoolean()) {
                return true;
            }
            if (++at[0] % 3 == 0) {
                com.omori.omorimod.client.StrangerDuelClient.pressForTests(
                        clashKey((com.omori.omorimod.client.StrangerDuelClient.nextKeyForTests() + 1) % 3));
            }
            return false;
        });
    }

    private static void shot(String name) {
        screenshot("omoritest_duel2_" + name + ".png");
    }

    /**
     * Under half its HEART (the user, 2026-12-28): its JUICE and HEART back up to 550 left to its remedy or winning the
     * clash; losing it, it throws itself at OMORI again, twice; the third on top of it, never won; held 7 seconds, OMORI
     * FURIOUS, the STAB in the black, 143, its right eye's side broken, its lines, BASIL's SOMETHING round it.
     */
    private static void strangersSecondHalf(Minecraft mc) {
        // Its line is 650 now (the user, 2026-12-30): at 640 the clashes are the three, its remedy (up to 550) gives none.
        serverCheck(20, "(at 640 of 999, under its line of 650; its knees again, OMORI before it)", player -> {
            facing(player, 2);
            ChurchStranger.standing().setHealth(640);
            StrangerFight.exhaustForTests();
            return true;
        });
        serverUntil(80, "(down)", player -> StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.TIRED);
        clashStarts();
        step(2, () -> check("...at 640, the first of three (" + phase() + ")", phase().equals("clash 1")));
        fumbling(200, "(keys out of order: STRANGER takes it)", () -> phase().startsWith("none"));
        serverUntil(150, "...its remedy after it: its JUICE whole, its HEART as it was", player ->
                StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.NONE
                        && JuiceUtil.get(ChurchStranger.standing()).current() == 999 && ChurchStranger.standing().getHealth() == 640);
        // Left to its remedy.
        underHalf();
        serverUntil(250, "under half, left to its HERBAL REMEDY: its JUICE whole and its HEART up to 550", player ->
                StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.NONE
                        && JuiceUtil.get(ChurchStranger.standing()).current() == 999 && ChurchStranger.standing().getHealth() == 550);
        // STRANGER takes the clash.
        underHalf();
        clashStarts();
        step(2, () -> check("...the first of three: its screen (" + phase() + ")", phase().equals("clash 1")));
        fumbling(200, "(keys out of order: STRANGER takes it)", () -> phase().startsWith("none"));
        serverUntil(150, "...its remedy after it: its HEART up to 550 too", player ->
                StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.NONE
                        && ChurchStranger.standing().getHealth() == 550);
        // OMORI takes the first two; the third lost.
        underHalf();
        clashStarts();
        pressing(200, "OMORI takes it: no slash, it throws itself at OMORI again", () -> phase().equals("leap 2"));
        serverCheck(1, "...it leaps, its HEART untouched", player -> StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.LEAP
                && StrangerFight.duel().round() == 2 && ChurchStranger.standing().getHealth() == 400);
        // Where the knife and the shears are as they are drawn, frame by frame (the user, 2026-12-31: "el cuchillo no esta
        // sujeto para que bloquee desde ese angulo"): {ticks since its leap, 0 the leap or 1 the clash, degrees between
        // them, how far apart (pixels), how far OMORI's other hand is from its blade}.
        java.util.List<double[]> blades = new java.util.ArrayList<>();
        boolean[] watching = {true};
        int[] drawn = {0};
        step(0, () -> {
            com.omori.omorimod.client.KnifeSparkles.watchHeld = true;
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderFrameEvent.Post event) -> {
                int now = com.omori.omorimod.client.KnifeSparkles.heldDrawn;
                boolean leaping = phase().equals("leap 2");
                if (!watching[0] || now == drawn[0] || mc.player == null || !leaping && !phase().equals("clash 2")) {
                    return;
                }
                drawn[0] = now;
                var handle = new org.joml.Vector3f(com.omori.omorimod.client.KnifeSparkles.heldHandle);
                var tip = new org.joml.Vector3f(com.omori.omorimod.client.KnifeSparkles.heldTip);
                var joint = new org.joml.Vector3f(com.omori.omorimod.client.KnifeSparkles.shearsJoint);
                var ends = new org.joml.Vector3f(com.omori.omorimod.client.KnifeSparkles.shearsEnds);
                double least = 99, turn = Math.toDegrees(Math.acos(Math.min(1, Math.abs(new org.joml.Vector3f(tip).sub(handle).normalize()
                        .dot(new org.joml.Vector3f(ends).sub(joint).normalize())))));
                for (float a = 0.26F; a <= 1; a += 0.02F) {
                    var on = new org.joml.Vector3f(handle).lerp(tip, a);
                    for (float b = 0; b <= 1; b += 0.02F) {
                        least = Math.min(least, on.distance(new org.joml.Vector3f(joint).lerp(ends, b)));
                    }
                }
                blades.add(new double[]{com.omori.omorimod.client.StrangerDuelClient.leapForTests() + event.getPartialTick().getGameTimeDeltaPartialTick(false),
                        leaping ? 0 : 1, turn, least * 16 / 0.9375, com.omori.omorimod.client.StrangerDuelClient.palmForTests(mc.player.getId())});
            });
        });
        int[] leapShots = {12, 16, 19, 21, 22, 23, 24, 26}, taken = {0};
        until(60, "...seen leaping, and coming down", () -> {
            int at = com.omori.omorimod.client.StrangerDuelClient.leapForTests();
            if (taken[0] < leapShots.length && at >= leapShots[taken[0]]) {
                shot("leap_" + leapShots[taken[0]++]);
            }
            return taken[0] == leapShots.length && "leap".equals(move(mc));
        });
        until(80, "the second clash: STRANGER over OMORI's knife", () -> phase().equals("clash 2"));
        step(12, () -> {
            check("...bearing down on OMORI down on a knee", "bearing".equals(move(mc))
                    && "blocking".equals(com.omori.omorimod.client.StrangerDuelClient.moveForTests(mc.player.getId())));
            shot("clash2");
        });
        boolean[] won = {false};
        pressing(250, "OMORI takes that one too: it throws itself at OMORI again", () -> {
            if (!won[0] && com.omori.omorimod.client.StrangerDuelClient.scoreForTests() >= 0.85F) {
                won[0] = true;
                shot("clash2_wins");
            }
            return phase().equals("leap 3");
        });
        step(0, () -> {
            watching[0] = false;
            com.omori.omorimod.client.KnifeSparkles.watchHeld = false;
            StringBuilder all = new StringBuilder();
            double last = 0, turn = 90, apart = 0, palm = 0, landed = 99;
            int clash = 0;
            for (double[] b : blades) {
                if (b[1] == 0 && b[0] - last >= 0.9 && b[0] > 17) {
                    all.append(String.format(java.util.Locale.ROOT, "  t %.1f: %.0f deg, %.1f px", b[0], b[2], b[3]));
                    last = b[0];
                }
                if (b[1] == 1) {
                    clash++;
                    turn = Math.min(turn, b[2]);
                    apart = Math.max(apart, b[3]);
                    palm = Math.max(palm, b[4]);
                } else if (b[0] > 14 && b[3] < 3) {
                    landed = Math.min(landed, b[0]);
                }
            }
            LOGGER.info("[OMORITEST] the shears down on OMORI's knife as drawn ({} frames), its leap:{}", blades.size(), all);
            check(String.format(java.util.Locale.ROOT, "...the shears come down on OMORI's knife as they land (tick %.1f of 22)", landed), landed > 20.5 && landed < 23);
            check(String.format(java.util.Locale.ROOT, "...and all through the clash its knife is held across them, its blade on theirs, its other hand under it"
                            + " (%d frames: %.0f degrees at the least, %.1f px apart at the most, its hand %.1f px off)", clash, turn, apart, palm),
                    clash > 20 && turn >= 65 && apart <= 3 && palm <= 3);
        });
        step(8, () -> shot("tackle_crouch"));
        step(10, () -> shot("tackle_hit"));
        step(8, () -> shot("tackle_fall"));
        step(8, () -> shot("tackle_raise"));
        step(8, () -> shot("tackle_down"));
        until(60, "the third clash: on OMORI's back, from its own eyes", () -> phase().equals("clash 3"));
        int[] arms = new int[1];
        step(1, () -> arms[0] = com.omori.omorimod.client.StrangerDuelClient.ownArmsForTests());
        step(4, () -> {
            check("...pinned under it, its own arms up before it (" + mc.options.getCameraType() + ")", "pinning".equals(move(mc))
                    && "pinned".equals(com.omori.omorimod.client.StrangerDuelClient.moveForTests(mc.player.getId()))
                    && com.omori.omorimod.client.StrangerDuelClient.chasingForTests()
                    && mc.options.getCameraType() == net.minecraft.client.CameraType.FIRST_PERSON
                    && com.omori.omorimod.client.StrangerDuelClient.ownArmsForTests() > arms[0]);
            shot("clash3");
        });
        int[] sent = {-1, 0};
        boolean[] raised = {false};
        until(70, "(OMORI holds it: keys in order)", () -> {
            if (!raised[0] && com.omori.omorimod.client.StrangerDuelClient.raisedForTests(strangerId(mc)) >= 0.999F) {
                raised[0] = true;
                shot("clash3_raised");
            }
            if (sent[0] < 0) {
                sent[0] = com.omori.omorimod.client.StrangerDuelClient.nextKeyForTests();
            }
            if (++sent[1] % 2 == 0) {
                com.omori.omorimod.client.StrangerDuelClient.pressForTests(clashKey(sent[0]));
                sent[0] = (sent[0] + 1) % 3;
            }
            return com.omori.omorimod.client.StrangerDuelClient.saidForTests() == 0 && sent[1] > 50;
        });
        step(30, () -> {
            check("...\"I hate you\", and never more than 8 tenths OMORI's", com.omori.omorimod.client.StrangerDuelClient.saidForTests() == 0
                    && com.omori.omorimod.client.StrangerDuelClient.scoreForTests() <= 0.8001F);
            shot("hate");
        });
        serverUntil(150, "(OMORI lets go)", player -> StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.STABDOWN);
        step(3, () -> shot("plunge"));
        step(6, () -> shot("plunged"));
        step(12, () -> shot("plunge_after"));
        serverCheck(1, "...the third lost: 40% of its HEART", player -> {
            float lost = player.getMaxHealth() - player.getHealth();
            LOGGER.info("[OMORITEST] STRANGER's shears down on OMORI take {} of {}", lost, player.getMaxHealth());
            return lost > 0.38F * player.getMaxHealth() && lost < 0.43F * player.getMaxHealth();
        });
        step(10, () -> shot("plunge_up"));
        serverUntil(150, "...STRANGER's remedy: its HEART up to 550", player ->
                StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.NONE
                        && ChurchStranger.standing().getHealth() == 550);
        step(2, () -> check("...OMORI its own again", !com.omori.omorimod.client.StrangerDuelClient.lockedForTests()
                && !com.omori.omorimod.client.StrangerDuelClient.chasingForTests()));
        // ...and held: seven seconds.
        underHalf();
        // (What it feels as the animation begins, and its hit with it: its own again after it.)
        double[] hits = new double[1];
        serverCheck(1, "(OMORI ECSTATIC)", player -> {
            com.omori.omorimod.emotion.EmotionUtil.setAndSync(player, com.omori.omorimod.emotion.Emotion.ECSTATIC);
            hits[0] = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
            return com.omori.omorimod.emotion.EmotionUtil.get(player) == com.omori.omorimod.emotion.Emotion.ECSTATIC;
        });
        clashStarts();
        pressing(200, "(first of three)", () -> phase().equals("leap 2"));
        until(80, "(second)", () -> phase().equals("clash 2"));
        pressing(250, "(taken)", () -> phase().equals("leap 3"));
        until(80, "(third)", () -> phase().equals("clash 3"));
        pressing(220, "OMORI holds it 7 seconds", () -> phase().startsWith("finale"));
        serverCheck(1, "...OMORI FURIOUS", player -> com.omori.omorimod.emotion.EmotionUtil.get(player)
                == com.omori.omorimod.emotion.Emotion.FURIOUS);
        step(6, () -> shot("fury"));
        until(40, "the screen black", () -> {
            int t = com.omori.omorimod.client.StrangerDuelClient.finaleForTests();
            if (t >= com.omori.omorimod.stranger.StrangerDuel.BLACK_AT + 3) {
                shot("black");
                return true;
            }
            return false;
        });
        until(40, "OMORI's STAB into where its eye was", () -> {
            int t = com.omori.omorimod.client.StrangerDuelClient.finaleForTests();
            if (t >= com.omori.omorimod.stranger.StrangerDuel.STRIKE_AT - 4) {
                float[] at = com.omori.omorimod.client.StrangerDuelClient.stabAtForTests();
                LOGGER.info("[OMORITEST] its eye on the screen as it went black: {}, {}", at[0], at[1]);
                shot("stab");
                return true;
            }
            return false;
        });
        until(20, "(red)", () -> {
            if (com.omori.omorimod.client.StrangerDuelClient.finaleForTests() >= com.omori.omorimod.stranger.StrangerDuel.STRIKE_AT + 1) {
                shot("red");
                return true;
            }
            return false;
        });
        until(20, "(143)", () -> {
            if (com.omori.omorimod.client.StrangerDuelClient.finaleForTests() >= com.omori.omorimod.stranger.StrangerDuel.STRIKE_AT + 9) {
                shot("143");
                return true;
            }
            return false;
        });
        serverCheck(1, "...143 of its HEART, its head broken", player -> {
            var stranger = ChurchStranger.standing();
            LOGGER.info("[OMORITEST] the STAB takes {}, it has {}", StrangerFight.duel().finalTook(), stranger.getHealth());
            return StrangerFight.duel().finalTook() == 143 && stranger.getHealth() == 400 - 143 && StrangerFight.duel().broken();
        });
        until(60, "the black gone: STRANGER on the boards, its head broken", () -> {
            var seen = mc.level.getPlayerByUUID(com.omori.omorimod.headspace.StrangerPlayer.ID);
            return com.omori.omorimod.client.StrangerDuelClient.finaleForTests() >= com.omori.omorimod.stranger.StrangerDuel.CLEAR_AT + 8
                    && seen != null && com.omori.omorimod.client.StrangerDuelClient.broken(seen) && "fallen".equals(move(mc))
                    && com.omori.omorimod.client.StrangerWounds.headForTests();
        });
        step(1, () -> shot("fallen"));
        until(60, "it says \"Please stop it...\"", () -> com.omori.omorimod.client.StrangerDuelClient.saidForTests() == 1);
        float[] yaw = new float[1];
        step(8, () -> yaw[0] = com.omori.omorimod.client.StrangerDuelClient.channelsForTests(strangerId(mc))[com.omori.omorimod.client.FollowUpMotion.HEAD_YAW]);
        step(5, () -> check("...its head still, not shaking it", Math.abs(com.omori.omorimod.client.StrangerDuelClient
                .channelsForTests(strangerId(mc))[com.omori.omorimod.client.FollowUpMotion.HEAD_YAW] - yaw[0]) < 0.01F));
        step(17, () -> shot("line1"));
        step(1, () -> com.omori.omorimod.client.StrangerDuelClient.pressForTests(org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE));
        until(20, "read: \"I'm so tired\"", () -> com.omori.omorimod.client.StrangerDuelClient.saidForTests() == 2);
        step(7, () -> shot("rising1"));
        step(8, () -> shot("rising2"));
        step(8, () -> {
            check("...\"Dominium\" sounding, its box over the line's and its face's, not on them", "dominium".equals(music()) && boxOf("Dominium")
                    && !com.omori.omorimod.client.NowPlaying.onALineForTests());
            shot("rising3");
        });
        step(9, () -> {
            float[] v = com.omori.omorimod.client.StrangerDuelClient.channelsForTests(strangerId(mc));
            check("...getting up as it says it is tired, to stand worn out", v[com.omori.omorimod.client.FollowUpMotion.TORSO_PITCH] < 0.45F
                    && v[com.omori.omorimod.client.FollowUpMotion.L_LEG_PITCH] > -0.6F && v[com.omori.omorimod.client.FollowUpMotion.HEAD_ROLL] > 0.3F);
            shot("line2");
        });
        step(1, () -> com.omori.omorimod.client.StrangerDuelClient.pressForTests(org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE));
        step(9, () -> {
            check("...BASIL's SOMETHING coming out round it", com.omori.omorimod.client.StrangerWounds.wrapForTests()
                    && "fallen".equals(move(mc)));
            standsOn(mc);
            shot("wrap1");
        });
        step(12, () -> {
            standsOn(mc);
            shot("wrap2");
        });
        step(16, () -> shot("wrap3"));
        step(14, () -> shot("wrap4"));
        serverUntil(80,"...round it, the fight goes on: its JUICE whole, its HEART as the STAB left it", player ->
                StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.NONE && StrangerFight.duel().wrapped()
                        && JuiceUtil.get(ChurchStranger.standing()).current() == 999 && ChurchStranger.standing().getHealth() == 400 - 143);
        step(2, () -> check("...OMORI its own again (" + phase() + ")", phase().startsWith("none")
                && !com.omori.omorimod.client.StrangerDuelClient.lockedForTests()
                && !com.omori.omorimod.client.StrangerDuelClient.clashScreenForTests()));
        step(1, () -> check("...STRANGER in its own worn-out stance again (" + move(mc) + ")", "".equals(move(mc))
                && com.omori.omorimod.client.StrangerDuelClient.wearyForTests(strangerId(mc))));
        // OMORI's emotion as it was as the animation began ("para que el jugador no pierda la emocion que tenia").
        serverCheck(1, "...OMORI ECSTATIC again, as it was as the animation began, and its hit as it was", player -> {
            double hit = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
            LOGGER.info("[OMORITEST] OMORI {} after the finale; its hit {} (before {})", com.omori.omorimod.emotion.EmotionUtil.get(player), hit,
                    hits[0]);
            return com.omori.omorimod.emotion.EmotionUtil.get(player) == com.omori.omorimod.emotion.Emotion.ECSTATIC && Math.abs(hit - hits[0]) < 1e-6;
        });
        step(1, () -> {
            check("...seen so (" + com.omori.omorimod.emotion.EmotionUtil.get(mc.player) + ")",
                    com.omori.omorimod.emotion.EmotionUtil.get(mc.player) == com.omori.omorimod.emotion.Emotion.ECSTATIC);
            shot("feels_again");
        });
        // Its broken head and the SOMETHING from all round, and its black dripping.
        int[] bled = new int[2];
        step(1, () -> {
            bled[0] = com.omori.omorimod.client.BloodParticle.blackForTests();
            bled[1] = com.omori.omorimod.client.StrangerDuelClient.dripsForTests();
        });
        commands(1, "gamemode creative");
        step(1, () -> mc.options.hideGui = true);
        serverCheck(1, "(close on its head)", player -> {
            viewOf(player, 0.45, 0.95, 0.05, 4);
            return true;
        });
        step(30, () -> shot("head_front"));
        serverCheck(1, "(its broken side)", player -> {
            viewOf(player, 1.1, 0.25, 0.05, 4);
            return true;
        });
        step(20, () -> shot("head_side"));
        serverCheck(1, "(the whole of it)", player -> {
            viewOf(player, 1.3, 2.0, 0.2, 10);
            return true;
        });
        step(20, () -> shot("body_front"));
        serverCheck(1, "(from behind)", player -> {
            viewOf(player, 1.3, -1.9, 0.3, 10);
            return true;
        });
        step(20, () -> shot("body_back"));
        serverCheck(1, "(from over it)", player -> {
            viewOf(player, 0.9, 0.9, 1.7, 40);
            return true;
        });
        step(20, () -> shot("body_above"));
        serverCheck(1, "(its mouth round its waist, before it)", player -> {
            viewOf(player, 0.15, 1.6, 0, 28);
            return true;
        });
        step(20, () -> shot("mouth_front"));
        serverCheck(1, "(its eyes, from its right)", player -> {
            viewOf(player, 1.5, 0.9, 0, 26);
            return true;
        });
        step(20, () -> shot("mouth_side"));
        // Its coming out again, the whole of it from outside, two ticks apart, then how it stays.
        serverCheck(1, "(all of it, to watch it come out and move)", player -> {
            viewOf(player, 0.5, 2.5, 0.35, 22);
            return true;
        });
        step(20, () -> com.omori.omorimod.client.StrangerDuelClient.rewrapForTests());
        for (int i = 0; i < 64; i++) {
            int frame = i;
            step(2, () -> shot(String.format("emerge_%02d", frame)));
        }


        step(1, () -> check("...black blood dripping from its head (" + (com.omori.omorimod.client.StrangerDuelClient.dripsForTests() - bled[1])
                + " drops)", com.omori.omorimod.client.StrangerDuelClient.dripsForTests() > bled[1] + 5
                && com.omori.omorimod.client.BloodParticle.blackForTests() > bled[0] + 5));
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival");
        // Broken already, its second phase: its JUICE gone, onto its hands and knees, no clash (the user, 2026-12-30).
        serverCheck(20, "(its second phase; its JUICE out again)", player -> {
            facing(player, 2);
            ChurchStranger.standing().setHealth(400);
            StrangerFight.exhaustForTests();
            return true;
        });
        serverUntil(80, "broken already: its JUICE out, it goes down on its hands and knees", player ->
                StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.DRAINED);
        serverCheck(10, "...and OMORI's knife at it starts no clash", player -> {
            var stranger = ChurchStranger.standing();
            stranger.invulnerableTime = 0;
            player.attack(stranger);
            return StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.DRAINED
                    && !com.omori.omorimod.client.StrangerDuelClient.clashScreenForTests();
        });
        // Its last HEART taken by a clash's slash (the user's crash, 2026-12-28): beaten, the game going on. Only its
        // first phase has clashes, so in a fight of its own.
        onItsStage();
        // (First, its finale cut short, and left in the middle: what OMORI felt comes back too; not over what else it was
        // made to feel meanwhile.)
        com.omori.omorimod.emotion.Emotion happy = com.omori.omorimod.emotion.Emotion.HAPPY, sad = com.omori.omorimod.emotion.Emotion.SAD,
                furious = com.omori.omorimod.emotion.Emotion.FURIOUS;
        serverCheck(20, "(OMORI HAPPY; its finale)", player -> {
            facing(player, 2);
            com.omori.omorimod.emotion.EmotionUtil.forceAndSync(player, happy);
            StrangerFight.finaleForTests(player);
            return com.omori.omorimod.emotion.EmotionUtil.get(player) == furious;
        });
        serverCheck(5, "the finale cut short: OMORI HAPPY again", player -> {
            StrangerFight.upForTests();
            return com.omori.omorimod.emotion.EmotionUtil.get(player) == happy;
        });
        serverCheck(5, "(its finale again)", player -> {
            StrangerFight.finaleForTests(player);
            return com.omori.omorimod.emotion.EmotionUtil.get(player) == furious;
        });
        serverCheck(3, "the game left in the middle of it: OMORI HAPPY as it is saved", player -> {
            StrangerFight.onLogout(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent(player));
            boolean before = com.omori.omorimod.emotion.EmotionUtil.get(player) == happy;
            StrangerFight.upForTests();
            return before && com.omori.omorimod.emotion.EmotionUtil.get(player) == happy;
        });
        serverCheck(5, "...and SAD by something else meanwhile, SAD it stays", player -> {
            StrangerFight.finaleForTests(player);
            com.omori.omorimod.emotion.EmotionUtil.forceAndSync(player, sad);
            StrangerFight.upForTests();
            boolean kept = com.omori.omorimod.emotion.EmotionUtil.get(player) == sad;
            com.omori.omorimod.emotion.EmotionUtil.setAndSync(player, com.omori.omorimod.emotion.Emotion.NEUTRAL);
            return kept;
        });
        step(5, () -> check("...and OMORI its own (" + phase() + ")", phase().startsWith("none")
                && !com.omori.omorimod.client.StrangerDuelClient.lockedForTests()));
        serverCheck(20, "(its knees, OMORI before it)", player -> {
            facing(player, 2);
            StrangerFight.exhaustForTests();
            return true;
        });
        serverUntil(80, "(down)", player -> StrangerFight.duel().act() == com.omori.omorimod.stranger.StrangerDuel.Act.TIRED);
        clashStarts();

        serverCheck(1, "(nearly beaten)", player -> {
            ChurchStranger.standing().setHealth(20);
            return true;
        });
        pressing(200, "OMORI takes it: the slash, its last HEART", () -> {
            var act = StrangerFight.duel().act();
            return act == com.omori.omorimod.stranger.StrangerDuel.Act.WIN || StrangerFight.falling();
        });
        serverUntil(100, "...beaten by it, going to pieces, nothing amiss", player ->
                StrangerFight.beaten(player) && StrangerFight.bar() == null);
        serverUntil(150, "...gone", player -> ChurchStranger.standing() == null);
        serverCheck(1, "(whole again)", player -> {
            player.removeAllEffects();
            player.setHealth(player.getMaxHealth());
            return true;
        });
    }

    /** OMORI whole, {@code far} blocks from STRANGER toward the stage's middle, facing it; STRANGER whole. */
    private static void facing(net.minecraft.server.level.ServerPlayer player, double far) {
        player.removeAllEffects();
        player.setHealth(player.getMaxHealth());
        var stranger = ChurchStranger.standing();
        stranger.setHealth(999);
        stranger.invulnerableTime = 0;
        Vec3 way = towardMiddle(stranger.position());
        Vec3 at = stranger.position().add(way.scale(far));
        player.connection.teleport(at.x, StrangerFight.stage().minY, at.z, yawTo(way.scale(-1)), 8);
    }

    /** The camera (creative) {@code aside} and {@code before} STRANGER, {@code up} off the boards, looking at it. */
    private static void viewOf(net.minecraft.server.level.ServerPlayer player, double aside, double before, double up, float pitch) {
        var stranger = ChurchStranger.standing();
        Vec3 ahead = Vec3.directionFromRotation(0, stranger.getYRot()), side = new Vec3(-ahead.z, 0, ahead.x);
        Vec3 at = stranger.position().add(side.scale(aside)).add(ahead.scale(before));
        var stage = StrangerFight.stage();
        if (!stage.inflate(0, 8, 0).contains(at)) {
            at = stranger.position().add(side.scale(-aside)).add(ahead.scale(before));
        }
        flies(player, at.x, at.y + up, at.z, yawTo(stranger.position().subtract(at)), pitch);
    }

    private static int strangerId(Minecraft mc) {
        var stranger = mc.level == null ? null : mc.level.getPlayerByUUID(com.omori.omorimod.headspace.StrangerPlayer.ID);
        return stranger == null ? -1 : stranger.getId();
    }

    /** STRANGER's motion of the duel, as seen. */
    /** STRANGER standing on as it was while BASIL's SOMETHING comes out round it: not doubled over, not lifted. */
    private static void standsOn(Minecraft mc) {
        float[] v = com.omori.omorimod.client.StrangerDuelClient.channelsForTests(strangerId(mc));
        check("...no reaction of its own: standing on as it was", Math.abs(v[com.omori.omorimod.client.FollowUpMotion.ROOT_Y]) < 0.05F
                && Math.abs(v[com.omori.omorimod.client.FollowUpMotion.TORSO_PITCH] - 0.24F) < 0.1F
                && v[com.omori.omorimod.client.FollowUpMotion.L_LEG_PITCH] > -0.4F);
    }

    private static String move(Minecraft mc) {
        return com.omori.omorimod.client.StrangerDuelClient.moveForTests(strangerId(mc));
    }

    private static int clashKey(int which) {
        return new int[]{org.lwjgl.glfw.GLFW.GLFW_KEY_A, org.lwjgl.glfw.GLFW.GLFW_KEY_S, org.lwjgl.glfw.GLFW.GLFW_KEY_D}[which];
    }

    private static void strangersFlowers(Minecraft mc) {
        // Its GLADIUS: the shears driven into the boards toward OMORI, the corridor marked red, the gladioli out of it.
        serverCheck(20, "(whole; STRANGER stabs toward OMORI)", player -> {
            player.setHealth(player.getMaxHealth());
            player.removeAllEffects();
            var stranger = ChurchStranger.standing();
            // (From near the stage's middle: the cameras that follow are beside it, on the boards.)
            Vec3 middle = StrangerFight.stage().getCenter();
            stranger.moveTo(middle.x + 2, StrangerFight.stage().minY, middle.z, stranger.getYRot(), 0);
            stranger.setHealth(999);
            Vec3 way = towardMiddle(stranger.position());
            Vec3 at = stranger.position().add(way.scale(6));
            player.connection.teleport(at.x, StrangerFight.stage().minY, at.z, yawTo(way.scale(-1)), 8);
            StrangerFight.gladiusForTests();
            StrangerFight.stillForTests = false;
            return true;
        });
        serverCheck(2, "STRANGER stabs: a corridor of gladioli toward OMORI", player -> {
            StrangerFight.stillForTests = true;
            return StrangerFight.gladius().any();
        });
        step(2, () -> check("...seen (" + com.omori.omorimod.client.stranger.GladiusRenderer.shownForTests() + ")",
                com.omori.omorimod.client.stranger.GladiusRenderer.shownForTests() == 1));
        // (The camera in creative: nothing strikes it, and STRANGER goes on fighting with it there.)
        commands(1, "gamemode creative");
        step(1, () -> mc.options.hideGui = true);
        serverCheck(1, "(its stab seen from its side)", player -> {
            var stranger = ChurchStranger.standing();
            Vec3 ahead = Vec3.directionFromRotation(0, stranger.getYRot()), side = new Vec3(-ahead.z, 0, ahead.x);
            Vec3 at = stranger.position().add(side.scale(3.2)).add(ahead.scale(0.6));
            flies(player, at.x, at.y + 0.1, at.z, yawTo(side.scale(-1)), 14);
            return true;
        });
        step(5, () -> {
            check("...its stab seen: the shears driven into the boards", com.omori.omorimod.client.StrangerStabPose.drivenForTests() > 0.9F);
            screenshot("omoritest_fight_gladius_stab.png");
        });
        serverCheck(1, "(from over the corridor)", player -> {
            var stranger = ChurchStranger.standing();
            Vec3 ahead = Vec3.directionFromRotation(0, stranger.getYRot()), side = new Vec3(-ahead.z, 0, ahead.x);
            Vec3 at = stranger.position().add(side.scale(6)).add(ahead.scale(-2.5));
            flies(player, at.x, at.y + 4, at.z, yawTo(ahead.scale(5).subtract(side.scale(6).add(ahead.scale(-2.5)))), 28);
            return true;
        });
        step(3, () -> screenshot("omoritest_fight_gladius_marked.png"));
        step(9, () -> screenshot("omoritest_fight_gladius_growing.png"));
        step(14, () -> {
            check("...the gladioli out (" + com.omori.omorimod.client.stranger.GladiusRenderer.outForTests() + ")",
                    com.omori.omorimod.client.stranger.GladiusRenderer.outForTests() >= 6);
            screenshot("omoritest_fight_gladius.png");
        });
        serverCheck(1, "(close to them)", player -> {
            var stranger = ChurchStranger.standing();
            Vec3 ahead = Vec3.directionFromRotation(0, stranger.getYRot()), side = new Vec3(-ahead.z, 0, ahead.x);
            Vec3 at = stranger.position().add(side.scale(3)).add(ahead.scale(7));
            flies(player, at.x, at.y + 0.1, at.z, yawTo(side.scale(-3).add(ahead.scale(-3))), 16);
            return true;
        });
        step(10, () -> screenshot("omoritest_fight_gladius_close.png"));
        step(60, () -> {
            check("...and back into the boards", com.omori.omorimod.client.stranger.GladiusRenderer.shownForTests() == 0);
            screenshot("omoritest_fight_gladius_gone.png");
        });
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival");
        // What one takes: once a call, nothing of armor or DEFENSE off it; one off to the side reaches nobody.
        float[] hit = new float[3];
        serverCheck(5, "(OMORI in STRANGER's line, armored)", player -> {
            player.setHealth(player.getMaxHealth());
            player.removeAllEffects();
            var stranger = ChurchStranger.standing();
            Vec3 way = towardMiddle(stranger.position());
            Vec3 at = stranger.position().add(way.scale(5));
            player.connection.teleport(at.x, StrangerFight.stage().minY, at.z, yawTo(way.scale(-1)), 12);
            check("(STRANGER fighting)", stranger.fights());
            var armor = player.getAttribute(Attributes.ARMOR);
            hit[2] = (float) armor.getBaseValue();
            armor.setBaseValue(40);
            return true;
        });
        serverCheck(2, "(two gladioli under OMORI, one off to the side)", player -> {
            var stranger = ChurchStranger.standing();
            double floor = StrangerFight.stage().minY;
            Vec3 feet = new Vec3(stranger.getX(), floor, stranger.getZ()), under = new Vec3(player.getX(), floor, player.getZ());
            Vec3 way = under.subtract(feet).normalize(), side = new Vec3(-way.z, 0, way.x);
            StrangerFight.gladius().cast(ChurchStranger.standing(), new Gladius.Cast(feet, way, 8, java.util.List.of(
                    new Gladius.Flower(under.subtract(way.scale(0.8)), 0, 1, 11),
                    new Gladius.Flower(under.subtract(way.scale(0.7)).add(side.scale(0.15)), 0, 1, 12),
                    new Gladius.Flower(under.add(side.scale(3)), 0, 1, 13))));
            hit[0] = player.getHealth();
            hit[1] = StrangerFight.hitThrough(player, StrangerFight.GLADIUS);
            return true;
        });
        serverCheck(12, "a gladiolus takes its share once, nothing of armor or DEFENSE taken off it", player -> {
            float lost = hit[0] - player.getHealth();
            LOGGER.info("[OMORITEST] a gladiolus takes {} of a level 45 OMORI's {} (armored)", lost, player.getMaxHealth());
            // (Once: two of them under it, one share; the combat's own variance, a fifth either way, on it.)
            return hit[1] > 0.15F * player.getMaxHealth() && lost > 0.79F * hit[1] && lost < 1.21F * hit[1];
        });
        step(1, () -> screenshot("omoritest_fight_gladius_struck.png"));
        serverCheck(1, "(armor back, gladioli gone)", player -> {
            player.getAttribute(Attributes.ARMOR).setBaseValue(hit[2]);
            StrangerFight.gladius().clear(player.serverLevel());
            player.setHealth(player.getMaxHealth());
            return true;
        });
        serverCheck(1, "more of them, in clumps and gaps, many beside the red corridor", player -> {
        var random = net.minecraft.util.RandomSource.create(11);
        var boards = new net.minecraft.world.phys.AABB(-100, 0, -100, 100, 5, 100);
        int flowers = 0, off = 0, first = Integer.MAX_VALUE, last = 0;
        for (int n = 0; n < 200; n++) {
            // (The way along z: aside is x.)
            for (var flower : Gladius.aim(Vec3.ZERO, new Vec3(0, 0, 1), new com.omori.omorimod.stranger.StrangerArena.Boards(boards), random).flowers()) {
                flowers++;
                off += Math.abs(flower.at().x) > Gladius.WIDTH / 2 ? 1 : 0;
                first = Math.min(first, flower.delay());
                last = Math.max(last, flower.delay());
            }
        }
        // (The user, 2026-12-27: "que el ataque de las gladius sea un 25% mas rapido": from 24 ticks to its first one, 35
        // to its last.)
        LOGGER.info("[OMORITEST] a call's gladioli come out from tick {} to tick {}", first, last);
        check("its gladioli come out a quarter sooner", first == 19 && last <= 31);
        LOGGER.info("[OMORITEST] a call's gladioli: {} on average, {} of them beside the corridor", flowers / 200F,
                (float) off / flowers);
        return flowers >= 30 * 200 && off > 0.15F * flowers;
    });
    // Its ROSE: bushes of blue roses marked red all about it, up and back; one that reaches OMORI wraps them.
        serverCheck(2, "(a bush beside OMORI, not reaching)", player -> {
            var stranger = ChurchStranger.standing();
            Vec3 way = towardMiddle(stranger.position());
            Vec3 at = stranger.position().add(way.scale(3));
            player.connection.teleport(at.x, StrangerFight.stage().minY, at.z, yawTo(way.scale(-1)), 10);
            StrangerFight.roses().cast(ChurchStranger.standing(), java.util.List.of(
                    new Roses.Bush(new Vec3(at.x, StrangerFight.stage().minY, at.z).add(1.4, 0, 0), 0, 3)));
            return true;
        });
        serverCheck(40, "a bush beside OMORI catches nothing", player -> !StrangerFight.roses().gripped(player.getUUID())
                && !StrangerFight.roses().any());
        serverCheck(1, "(STRANGER calls its roses)", player -> {
            player.setHealth(player.getMaxHealth());
            player.removeAllEffects();
            StrangerFight.rosesForTests();
            StrangerFight.stillForTests = false;
            return true;
        });
        serverCheck(2, "its roses marked all about it", player -> {
            StrangerFight.stillForTests = true;
            return StrangerFight.roses().any();
        });
        step(3, () -> {
            check("...seen (" + com.omori.omorimod.client.stranger.RosesRenderer.shownForTests() + ")",
                    com.omori.omorimod.client.stranger.RosesRenderer.shownForTests() >= 15);
            screenshot("omoritest_fight_rose_marks.png");
        });
        serverUntil(40, "one wraps OMORI: ATTACK and SPEED down a tier for a minute", player -> {
            var attack = player.getEffect(com.omori.omorimod.effect.ModEffects.ATTACK_DOWN);
            var speed = player.getEffect(com.omori.omorimod.effect.ModEffects.SPEED_DOWN);
            return StrangerFight.roses().gripped(player.getUUID()) && attack != null && speed != null && attack.getAmplifier() == 0
                    && speed.getAmplifier() == 0 && attack.getDuration() > 1100 && speed.getDuration() > 1100;
        });
        int[] wrappedDrawn = new int[2];
        // (Clear of the effects' own swirls for the pictures: at times one passes right before the camera.)
        step(1, () -> mc.options.particles().set(net.minecraft.client.ParticleStatus.MINIMAL));
        step(12, () -> {
            check("...seen wrapped", com.omori.omorimod.client.stranger.RoseGripClient.heldForTests(mc.player.getUUID()));
            check("...the roses round the view and both arms wrapped before its eyes",
                    com.omori.omorimod.client.stranger.RoseGripView.framesForTests() > 0
                            && com.omori.omorimod.client.stranger.RoseGripView.armsForTests() == 2);
            screenshot("omoritest_fight_rose_grip.png");
            wrappedDrawn[0] = com.omori.omorimod.client.stranger.RoseGripView.framesForTests();
            mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        });
        // (Four ticks on: the lunge at its furthest.)
        step(4, () -> screenshot("omoritest_fight_rose_swing.png"));
        step(1, () -> {
            wrappedDrawn[1] = com.omori.omorimod.client.stranger.RoseGripLayer.drawnForTests();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        });
        step(8, () -> {
            check("...and wrapped round its body and arms, seen from outside",
                    com.omori.omorimod.client.stranger.RoseGripLayer.drawnForTests() > wrappedDrawn[1]);
            screenshot("omoritest_fight_rose_grip_back.png");
        });
        // (Turned from STRANGER, or the camera before OMORI would be inside it.)
        step(1, () -> {
            mc.player.setYRot(mc.player.getYRot() + 180);
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        });
        step(12, () -> screenshot("omoritest_fight_rose_grip_front.png"));
        step(1, () -> {
            mc.player.setYRot(mc.player.getYRot() - 180);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.particles().set(net.minecraft.client.ParticleStatus.ALL);
        });
        int[] dug = new int[1];
        step(1, () -> dug[0] = com.omori.omorimod.client.stranger.RoseGripClient.squeezesForTests());
        serverCheck(1, "OMORI attacks: the thorns dig in, and it bleeds", player -> {
            player.setHealth(player.getMaxHealth());
            player.removeEffect(com.omori.omorimod.effect.ModEffects.BLEEDING);
            ChurchStranger.standing().setHealth(999);
            float was = player.getHealth();
            player.attack(ChurchStranger.standing());
            float lost = was - player.getHealth();
            var bleeding = player.getEffect(com.omori.omorimod.effect.ModEffects.BLEEDING);
            LOGGER.info("[OMORITEST] the thorns take {} of a gripped OMORI's {} as it attacks", lost, player.getMaxHealth());
            return lost > 0 && lost < 0.1F * player.getMaxHealth() && bleeding != null && bleeding.getDuration() <= 100;
        });
        step(3, () -> {
            check("...seen digging in", com.omori.omorimod.client.stranger.RoseGripClient.squeezesForTests() > dug[0]);
            screenshot("omoritest_fight_rose_squeeze.png");
        });
        serverUntil(330, "...and after 15 seconds they fall apart", player -> !StrangerFight.roses().gripped(player.getUUID()));
        step(5, () -> {
            check("...seen gone", !com.omori.omorimod.client.stranger.RoseGripClient.heldForTests(mc.player.getUUID()));
            screenshot("omoritest_fight_rose_let_go.png");
        });
        commands(1, "gamemode spectator");
        step(1, () -> mc.options.hideGui = true);
        serverCheck(1, "(the roses about it, from over it)", player -> {
            var stranger = ChurchStranger.standing();
            Vec3 way = towardMiddle(stranger.position()), side = new Vec3(-way.z, 0, way.x);
            Vec3 at = stranger.position().add(way.scale(6)).add(side.scale(2));
            player.connection.teleport(at.x, at.y + 4.5, at.z, yawTo(way.scale(-6).subtract(side.scale(2))), 32);
            StrangerFight.roses().cast(ChurchStranger.standing(), Roses.aim(stranger.position(), null, new com.omori.omorimod.stranger.StrangerArena.Boards(StrangerFight.stage()),
                    net.minecraft.util.RandomSource.create(9)));
            return true;
        });
        step(9, () -> screenshot("omoritest_fight_roses_marks_over.png"));
        step(12, () -> screenshot("omoritest_fight_roses_over.png"));
        serverCheck(1, "(close to a bush)", player -> {
            var stranger = ChurchStranger.standing();
            Vec3 way = towardMiddle(stranger.position());
            Vec3 at = stranger.position().add(way.scale(3.5));
            player.connection.teleport(at.x, at.y - 0.6, at.z, yawTo(way.scale(-1)), 24);
            return true;
        });
        step(3, () -> screenshot("omoritest_fight_roses_close.png"));
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival");
        // Left to itself against one who cannot be hurt, it uses all of them.
        int[][] was = new int[1][];
        serverCheck(1, "(OMORI unhurtable, away from it)", player -> {
            StrangerFight.roses().clear(player.serverLevel());
            player.removeAllEffects();
            player.getAbilities().invulnerable = true;
            player.onUpdateAbilities();
            var stranger = ChurchStranger.standing();
            Vec3 at = stranger.position().add(towardMiddle(stranger.position()).scale(6));
            player.connection.teleport(at.x, StrangerFight.stage().minY, at.z, 0, 0);
            was[0] = StrangerFight.callsForTests();
            // (Its JUICE whole: none of these its last, its cacti a skill like the others; its timers as at the start,
            // for its vines stop the others' while they go out and come back.)
            StrangerFight.juiceForTests(com.omori.omorimod.stranger.StrangerConfig.juice());
            StrangerFight.freshForTests();

            StrangerFight.stillForTests = false;
            return true;
        });
        serverUntil(1800, "left to itself it calls its vines, its cacti, its gladioli, its roses, its tulips and its sunflowers", player -> {
            int[] now = StrangerFight.callsForTests();
            boolean all = now[0] > was[0][0] && now[1] > was[0][1] && now[2] > was[0][2] && now[3] > was[0][3] && now[4] > was[0][4]
                    && now[5] > was[0][5];
            if (all) {
                LOGGER.info("[OMORITEST] STRANGER left to itself has called: vines {}, cacti {}, gladioli {}, roses {}, tulips {}, sunflowers {}",
                        now[0], now[1], now[2], now[3], now[4], now[5]);
            }
            return all;
        });
        serverCheck(1, "...its cacti among them, 50 of its JUICE each, its knees not giving way", player -> {
            int[] now = StrangerFight.callsForTests();
            int called = 0;
            for (int i = 0; i < 6; i++) {
                called += now[i] - was[0][i];
            }
            int juice = JuiceUtil.get(ChurchStranger.standing()).current();
            LOGGER.info("[OMORITEST] STRANGER called {} times, {} of its JUICE left (vines {}, cacti {}, gladioli {}, roses {}, tulips {}, "
                    + "sunflowers {})", called, juice, now[0] - was[0][0], now[1] - was[0][1], now[2] - was[0][2], now[3] - was[0][3],
                    now[4] - was[0][4], now[5] - was[0][5]);

            return juice == com.omori.omorimod.stranger.StrangerConfig.juice() - called * com.omori.omorimod.stranger.StrangerDuel.COST
                    && StrangerFight.duel().act() != com.omori.omorimod.stranger.StrangerDuel.Act.TIRED;
        });
        step(30, () -> screenshot("omoritest_fight_all.png"));
        serverCheck(1, "(hurtable again, all of it away)", player -> {
            StrangerFight.stillForTests = true;
            player.getAbilities().invulnerable = false;
            player.onUpdateAbilities();
            StrangerFight.vines().clear(player.serverLevel());
            StrangerFight.gladius().clear(player.serverLevel());
            StrangerFight.roses().clear(player.serverLevel());
            StrangerFight.cacti().clear();
            StrangerFight.sunflowers().flowers().forEach(net.minecraft.world.entity.Entity::discard);
            player.removeAllEffects();
            player.setHealth(player.getMaxHealth());
            return true;
        });
    }

    /** The test camera (in creative) hovering there. */
    private static void flies(net.minecraft.server.level.ServerPlayer player, double x, double y, double z, float yaw, float pitch) {
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.connection.teleport(x, y, z, yaw, pitch);
    }

    /** Flat, from {@code at} toward the middle of the stage (or west from it). */
    private static Vec3 towardMiddle(Vec3 at) {
        Vec3 way = StrangerFight.stage().getCenter().subtract(at).multiply(1, 0, 1);
        return way.lengthSqr() < 1 ? new Vec3(-1, 0, 0) : way.normalize();
    }

    /** The yaw that looks along {@code way}. */
    private static float yawTo(Vec3 way) {
        return (float) Math.toDegrees(Math.atan2(-way.x, way.z));
    }

    static void sectionsThree(Minecraft mc, int startingGuiScale) {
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
        step(1, () -> mc.options.hideGui = true);
        for (int[] view : new int[][]{{9, 17, 180, 12}, {13, 14, 90, 20}, {9, 12, 0, 30}, {8, 15, 200, 35}, {7, 14, 250, 15}}) {
            serverCheck(1, "looking from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(451);
                player.connection.teleport(at.blockX(view[0]) + 1, at.y() + 2.6, at.blockZ(view[1]) + 1, view[2], view[3]);
                return true;
            });
            step(20, () -> screenshot("omoritest_bs6_" + view[0] + "_" + view[1] + ".png"));
        }
        // Its table close by, from all round: its tools things of their own lying on it (the user, 2026-12-23).
        step(1, () -> check("its table's three tools lying on it", com.omori.omorimod.headspace.Headspace.map(451).things.stream().filter(t -> t.lies()).count() == 3));
        for (double[] v : new double[][]{{21, 2.4, 32.5, 160, 35}, {22.8, 2.2, 31.4, 100, 35}, {15, 2.2, 31.2, 240, 30}, {19, 2.4, 26.6, 0, 35}, {19, 1.1, 33, 180, 2}, {22.2, 2.4, 30.6, 120, 60}}) {
            serverCheck(1, "its table from " + v[0] + ", " + v[2], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(451);
                player.connection.teleport(at.blockX(0) + v[0], at.y() + 1 + v[1] - 1.62, at.blockZ(0) + v[2], (float) v[3], (float) v[4]);
                return true;
            });
            step(20, () -> screenshot("omoritest_bs6_table_" + (int) v[0] + "_" + (int) v[2] + "_" + (int) v[3] + ".png"));
        }
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival");
        step(1, () -> SceneScreen.speed = 10);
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
        // Coming back: MEWO still cut open; and not in WHITE SPACE any more for this OMORI (the user, 2026-12-22).
        commands(1, "blackspace @s sequence 6");
        step(40, () -> check("MEWO still cut open", com.omori.omorimod.client.BlackSpaceClient.switched(451,
                com.omori.omorimod.blackspace.BlackSpaceSequence.onMap(451).events().stream().filter(e -> e.name().equals("MEWO")).findFirst().orElseThrow())));
        BlockPos mewo = com.omori.omorimod.whitespace.WhiteSpace.ROOM.get(com.omori.omorimod.whitespace.WhiteSpaceObject.MEWO).pos();
        serverCheck(1, "into WHITE SPACE", player -> {
            com.omori.omorimod.whitespace.WhiteSpace.skipNextArrival(player);
            com.omori.omorimod.whitespace.WhiteSpace.send(player);
            return true;
        });
        serverCheck(60, "...before where MEWO lies", player -> {
            player.connection.teleport(mewo.getX() + 0.5, mewo.getY(), mewo.getZ() - 3.5, 0, 20);
            return com.omori.omorimod.whitespace.WhiteSpace.isIn(player.level());
        });
        step(40, () -> check("...not there for this OMORI", com.omori.omorimod.blackspace.BlackSpace.hiddenFor(mc.player, mewo,
                com.omori.omorimod.whitespace.WhiteSpaceObject.MEWO)));
        step(1, () -> screenshot("omoritest_bs6_white_space.png"));
        commands(1, "blackspace @s reset");
        step(20, () -> check("...there again once BLACK SPACE is begun anew", !com.omori.omorimod.blackspace.BlackSpace.hiddenFor(mc.player, mewo,
                com.omori.omorimod.whitespace.WhiteSpaceObject.MEWO)));
        step(1, () -> screenshot("omoritest_bs6_white_space_mewo.png"));
        step(1, () -> SceneScreen.speed = 1);
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_sequence_7");
        // WATERMELON (map 458): no BASIL; its trees standing, its clouds in the sky; its melons break open when used, the
        // last of them the MELON MIMIC, who leaves the BLACK KEY; then the RED HANDS where OMORI came in take it back.
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 7");
        // (Standing on its ground: once laid out in the Vast Forest as a map's neighbour, it wasn't laid out here.)
        serverCheck(40, "in WATERMELON (map 458), standing, without BASIL", player -> com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level())
                && player.onGround()
                && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 458
                && com.omori.omorimod.blackspace.BlackSpaceSequence.onMap(458).events().stream().noneMatch(e -> e.name().equals("Basil")));
        step(40, com.omori.omorimod.client.BlackSpaceClient::hush);
        commands(1, "gamemode spectator");
        for (int[] view : new int[][]{{9, 22, -90, 8, 3}, {40, 23, -90, 6, 3}, {63, 17, 180, -55, 2}, {31, 27, 180, 25, 2}, {16, 24, 180, 0, 2}, {30, 23, 180, -5, 2}, {20, 31, 180, -8, 3}}) {
            serverCheck(1, "looking from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(458);
                player.connection.teleport(at.blockX(view[0]) + 1, at.y() + view[4], at.blockZ(view[1]) + 1, view[2], view[3]);
                return true;
            });
            step(view[0] == 9 ? 40 : 20, () -> screenshot("omoritest_bs7_" + view[0] + "_" + view[1] + ".png"));
        }
        commands(1, "gamemode survival");
        step(1, () -> SceneScreen.speed = 10);
        // Its melons broken open one after another: nothing in any but the last, whichever it is (the user, 2026-12-22: "la
        // ultima sandia que rompas te debe notificar que tienes la key").
        int[][] melons = {{31, 24}, {38, 19}, {49, 22}, {64, 20}, {66, 19}, {67, 21}, {82, 17}, {93, 23}, {103, 15}, {71, 12}, {46, 11}, {26, 12}};
        for (int i = 0; i < melons.length; i++) {
            int[] m = melons[i];
            boolean last = i == melons.length - 1;
            serverCheck(1, "melon " + (i + 1) + " of " + melons.length + " used", player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(458);
                player.connection.teleport(at.blockX(m[0]) + 1, at.y() + 1, at.blockZ(m[1] + 2) + 1, 180, 20);
                BlockPos pos = new BlockPos(at.blockX(m[0]), at.y() + 1, at.blockZ(m[1]));
                player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
                return true;
            });
            if (i == 0) {
                step(25, () -> screenshot("omoritest_bs7_melon_broken.png"));
            }
            if (!last) {
                step(4, () -> check("...nothing said", scene() == null));
                serverCheck(1, "...no key in it", player -> !com.omori.omorimod.blackspace.BlackSpace.progress(player).hasKey());
            }
        }
        // (The last is the MELON MIMIC, MelonTests: beaten here at once; the key it leaves.)
        serverUntil(400, "the last one: the MELON MIMIC", player -> {
            player.setHealth(player.getMaxHealth());
            var boss = com.omori.omorimod.melon.boss.MelonFight.boss();
            return boss != null && boss.fights();
        });
        serverCheck(1, "...beaten", player -> {
            com.omori.omorimod.melon.boss.MelonFight.boss().hurt(player.damageSources().genericKill(), 1e6F);
            return com.omori.omorimod.melon.boss.MelonFight.boss().isDeadOrDying();
        });
        serverUntil(200, "...the BLACK KEY held", player -> {
            player.setHealth(player.getMaxHealth());
            Vec3 key = com.omori.omorimod.blackspace.DroppedKeys.at(player, 458);
            if (key != null) {
                player.connection.teleport(key.x, key.y, key.z, 0, 0);
            }
            return com.omori.omorimod.blackspace.BlackSpace.progress(player).hasKey();
        });
        step(1, () -> screenshot("omoritest_bs7_key.png"));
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
        step(1, () -> SceneScreen.speed = 1);
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_sequence_8");
        // SCRIBBLES (map 508): a beach between two seas, its creatures, coral and balloons standing; a chalk scribble
        // used is drawn again (SYS_chalk); nobody at 38, 12 (BASIL's shadow, taken out: the user, 2026-12-22), the blue
        // girl ("Don't talk to me."), TAKO touched: a scare.
        step(1, () -> check("no BASIL's shadow there", com.omori.omorimod.blackspace.BlackSpaceSequence.onMap(508).talkerAt(38, 12) == null));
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
        step(1, () -> SceneScreen.speed = 10);
        int[][] used = {{41, 70}, {41, 79}};
        String[] said = {null, "blackspace.omori.basils_deathtrap.message_186"};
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
        step(1, () -> SceneScreen.speed = 1);
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_sequence_9");
        // SPIDER (map 459) without BASIL (the user, 2026-12-22): its web, cut, says nothing and nobody comes along.
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 9");
        serverCheck(40, "in SPIDER (map 459), standing", player -> com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level())
                && player.onGround() && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 459);
        var web459 = com.omori.omorimod.blackspace.BlackSpaceSequence.onMap(459).events().stream().filter(e -> e.name().equals("omoriWeb")).findFirst().orElseThrow();
        step(60, com.omori.omorimod.client.BlackSpaceClient::hush);
        serverCheck(1, "off south: nothing holds OMORI back", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(459);
            player.connection.teleport(at.blockX(52) + 1, at.y() + 1, at.blockZ(29) + 1, 0, 10);
            return true;
        });
        step(8, () -> check("...nothing said", scene() == null));
        serverCheck(1, "the web cut", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(459);
            player.connection.teleport(at.blockX(53) + 1, at.y() + 1, at.blockZ(25) + 1, 180, 10);
            BlockPos pos = new BlockPos(at.blockX(53), at.y() + 1, at.blockZ(23));
            var state = player.level().getBlockState(pos);
            state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return state.getBlock() instanceof com.omori.omorimod.headspace.HsBlock;
        });
        step(10, () -> check("...open, nothing said, nobody along", com.omori.omorimod.client.BlackSpaceClient.switched(459, web459)
                && scene() == null && !com.omori.omorimod.client.BlackSpaceClient.following()));
        commands(1, "gamemode spectator");
        for (int[] view : new int[][]{{53, 27, 180, 5, 3}, {22, 50, 180, 10, 3}, {41, 43, 180, 10, 3}, {18, 27, 180, 10, 3}, {14, 14, 180, 12, 3},
                {52, 23, 90, 10, 3}, {76, 20, 180, 10, 3}, {55, 10, 180, 10, 3}, {96, 34, 180, 10, 3}, {58, 34, 180, 35, 10}}) {
            serverCheck(1, "looking from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(459);
                player.connection.teleport(at.blockX(view[0]) + 1, at.y() + view[4], at.blockZ(view[1]) + 1, view[2], view[3]);
                return true;
            });
            step(20, () -> screenshot("omoritest_bs9_" + view[0] + "_" + view[1] + ".png"));
        }
        commands(1, "gamemode survival");
        step(1, () -> SceneScreen.speed = 1);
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
        step(1, () -> SceneScreen.speed = 10);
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
        step(1, () -> check("no BASIL's shadow", com.omori.omorimod.blackspace.BlackSpaceSequence.onMap(507).events().stream().noneMatch(e -> e.name().contains("BASIL"))));
        step(1, () -> SceneScreen.speed = 1);
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_sequence_11");
        // MEAT ROOM (map 509): black, the meat (its parallax) showing through its holes; the friends' mannequins, each
        // said to with its name and a blank face (BLANK FACES: nothing said); BASIL's and MARI's faces darker each time.
        // (Held as it is come into: what comes out of the holes is FacelessTests'.)
        step(1, () -> com.omori.omorimod.faceless.MeatRoom.holdForTests = true);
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
        step(1, () -> SceneScreen.speed = 10);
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
        step(1, () -> com.omori.omorimod.faceless.MeatRoom.holdForTests = false);
        step(1, () -> SceneScreen.speed = 1);
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_12_bench");
        // CONSTRUCTION IN THE LAKE's bench: of boxes, sat on as the Vast Forest's (the user, 2026-12-23).
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 12");
        step(60, com.omori.omorimod.client.BlackSpaceClient::hush);
        step(1, () -> {
            var bench = com.omori.omorimod.headspace.Headspace.map(460).things.stream().filter(com.omori.omorimod.headspace.HsMap.Thing::bench).toList();
            check("one bench in it, of boxes", bench.size() == 1 && bench.get(0).slatted());
        });
        serverCheck(1, "before the bench", player -> {
            player.connection.teleport(com.omori.omorimod.headspace.HsWorld.placement(460).blockX(23) + 0.2, floorY(460, 23, 36),
                    com.omori.omorimod.headspace.HsWorld.placement(460).blockZ(36) + 1.6, 180, 20);
            return true;
        });
        double[][] benchViews = {{0, 2.2, 4, 0.5}, {3, 1.6, 2.4, 0.6}, {-2.6, 2.6, -2.6, 0.6}, {2, 0.5, 2.6, 0.4}};
        for (int i = 0; i < benchViews.length; i++) {
            double[] v = benchViews[i];
            int shot = i;
            step(1, () -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(460);
                Vec3 bench = new Vec3(at.blockX(0) + 736 / 16.0, floorY(460, 23, 36), at.blockZ(0) + 1148 / 16.0);
                cameraAt(bench.add(v[0], v[1], v[2]), bench.add(0, v[3], -0.4));
            });
            step(i == 0 ? 60 : 12, () -> screenshot("omoritest_bs12_bench_" + shot + ".png"));
        }
        step(1, () -> cameraAt(null, null));
        serverCheck(1, "the bench sat on", player -> {
            BlockPos seat = null;
            for (BlockPos p : BlockPos.betweenClosed(player.blockPosition().offset(-3, -2, -4), player.blockPosition().offset(3, 2, 2))) {
                if (player.level().getBlockState(p).is(com.omori.omorimod.headspace.HeadspaceBlocks.BENCH.get())) {
                    seat = p.immutable();
                    break;
                }
            }
            LOGGER.info("[OMORITEST] bench seat at {}", seat);
            if (seat != null) {
                useAt(player, seat);
            }
            LOGGER.info("[OMORITEST] sitting at {}", player.position());
            return seat != null && player.isPassenger();
        });
        step(5, () -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
        step(30, () -> screenshot("omoritest_bs12_bench_sat.png"));
        step(1, () -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
        serverCheck(1, "...and up again", player -> {
            player.stopRiding();
            return !player.isPassenger();
        });
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_sequence_12");
        // CONSTRUCTION IN THE LAKE (map 460): a tower of decks on scaffolding standing up out of the lake, ladders between them;
        // nobody at its top any more (the user, 2026-12-22: "quita los basil"): the key lies there, and the ELEVATOR takes OMORI back.
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 12");
        serverCheck(40, "in CONSTRUCTION IN THE LAKE (map 460), standing", player -> com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level())
                && player.onGround() && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 460);
        step(40, com.omori.omorimod.client.BlackSpaceClient::hush);
        commands(1, "gamemode spectator");
        step(1, () -> mc.options.hideGui = true);
        for (int[] view : new int[][]{{27, 84, 180, 5, 4}, {27, 80, 180, -30, 3}, {22, 41, 180, 10, 3}, {24, 15, 180, 10, 3}, {2, 45, 270, 15, 45}, {48, 60, 115, 20, 50}, {25, 84, 180, 30, 75}}) {
            serverCheck(1, "looking from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(460);
                player.connection.teleport(at.blockX(view[0]) + 1, floorY(460, view[0], view[1]) - 1 + view[4], at.blockZ(view[1]) + 1, view[2], view[3]);
                return true;
            });
            step(20, () -> screenshot("omoritest_bs12_" + view[0] + "_" + view[1] + ".png"));
        }
        for (int[] view : new int[][]{{24, 15, 180, -14, 3}, {28, 13, 150, -15, 3}, {30, 51, 205, -2, 40}, {33, 24, 180, 0, 100}, {21, 60, 180, 30, 14}, {20, 46, 180, 30, 14}, {30, 56, 160, 25, 6},
                {30, 58, 170, -30, 2}, {30, 72, 180, -20, 2}, {22, 33, 160, -25, 30}, {10, 66, 215, 10, 12}, {45, 30, 90, 5, 40}, {24, 14, 0, 45, 100}}) {
            serverCheck(1, "the top deck and the ground under them from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(460);
                player.connection.teleport(at.blockX(view[0]) + 1, (view[4] == 3 ? floorY(460, view[0], view[1]) - 1 : at.y()) + view[4], at.blockZ(view[1]) + 1, view[2], view[3]);
                return true;
            });
            step(20, () -> screenshot("omoritest_bs12_clean_" + view[0] + "_" + view[1] + ".png"));
        }
        step(1, () -> {
            // (The user, 2026-12-22: the lamps had been left on the ground floor, the moon too.)
            var m = com.omori.omorimod.headspace.Headspace.map(460);
            var lamps = m.things.stream().filter(t -> t.h() == 148).toList();
            check("its eight lamps each on a deck", lamps.size() == 8 && lamps.stream().allMatch(t -> m.level((t.left() + t.w() / 2) / 32, t.planeZ() / 32) > 0));
            check("...the moon over the top deck", m.things.stream().anyMatch(t -> t.w() == 25 && t.h() > 100
                    && m.level((t.left() + t.w() / 2) / 32, t.planeZ() / 32) == m.level(23, 12)));
        });
        // OMORI's own water moves as what was added to it does (the user, 2026-12-23: "el agua nueva esta animada pero no la
        // antigua"): its ground see-through there, the moving tile under it, its picture changing.
        step(1, () -> {
            var lake = com.omori.omorimod.headspace.Headspace.map(460);
            var ground = mc.getTextureManager().getTexture(com.omori.omorimod.client.HeadspaceGrounds.of(lake));
            var pixels = ground instanceof net.minecraft.client.renderer.texture.DynamicTexture d ? d.getPixels() : null;
            int still = 0, tiles = 0;
            for (int ty = 68; ty < lake.height; ty++) for (int tx = 0; tx < lake.width; tx++) {
                if (lake.cell(tx, ty) != '~') continue;
                tiles++;
                boolean moves = com.omori.omorimod.client.HeadspaceGrounds.moving(lake, tx, ty) >= 0;
                for (int i = 0; moves && pixels != null && i < 1024; i++) moves = (pixels.getPixelRGBA(tx * 32 + i % 32, ty * 32 + i / 32) >>> 24) == 0;
                still += moves ? 0 : 1;
            }
            LOGGER.info("[OMORITEST] the lake: {} tiles of OMORI's water, {} still", tiles, still);
            check("OMORI's own water moving, every tile of it", pixels != null && tiles > 700 && still == 0);
        });
        java.util.Set<Integer> lakeFrames = new java.util.HashSet<>();
        for (int i = 0; i < 12; i++) {
            step(2, () -> {
                int[] now = com.omori.omorimod.client.HeadspaceWater.showingForTests(460, 0);
                if (now != null) lakeFrames.add(now[0]);
            });
        }
        step(1, () -> check("...changing as it goes " + lakeFrames, lakeFrames.size() >= 3));
        serverCheck(1, "where OMORI's water and what was added meet", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(460);
            player.connection.teleport(at.blockX(0) + 40, at.y() + 6, at.blockZ(0) + 141, 180, 45);
            return true;
        });
        step(20, () -> screenshot("omoritest_bs12_lake_0.png"));
        step(5, () -> screenshot("omoritest_bs12_lake_1.png"));
        // Its ladders straight up, not stairs: each one's floor where it is drawn, standing on its top row's north side
        // up to the deck over it; the decks whole (none of them made part of a ladder).
        step(1, () -> {
            var m = com.omori.omorimod.headspace.Headspace.map(460);
            int stairs = 0;
            for (int ty = 0; ty < m.height; ty++) for (int tx = 0; tx < m.width; tx++) if (m.kind(tx, ty) == 'r' || m.kind(tx, ty) == 't') stairs++;
            check("CONSTRUCTION IN THE LAKE: no stairs (" + stairs + " tiles)", stairs == 0);
            check("...its ladders: the ground up to the first deck, and on up deck by deck", m.ladderUp(30, 52) && m.level(30, 52) == 0
                    && m.level(30, 51) == 18 && m.ladderUp(23, 41) && m.ladderUp(20, 29) && m.ladderUp(23, 15));
            // (The user, 2026-12-23: the scaffolding under the decks, out of the water; nothing of it standing on them.)
            check("...no scaffolding among its things, water under everything", m.things.stream().noneMatch(t -> t.w() == 32 && t.h() > 500)
                    && com.omori.omorimod.headspace.HsBuilt.of("460").movingKinds.length > 10000);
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
        step(1, () -> mc.options.hideGui = false);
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
        step(1, () -> SceneScreen.speed = 10);
        serverCheck(1, "the BLACK KEY at the top, where BASIL stood", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(460);
            player.connection.teleport(at.blockX(24) + 1, floorY(460, 24, 11), at.blockZ(11) + 0.2, 180, 10);
            return true;
        });
        serverCheck(20, "...picked up", player -> com.omori.omorimod.blackspace.BlackSpace.progress(player).keyFound(11));
        step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        step(10, () -> check("...nobody along", !com.omori.omorimod.client.BlackSpaceClient.following()));
        serverCheck(1, "onto the ELEVATOR", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(460);
            player.connection.teleport(at.blockX(20) + 1, floorY(460, 20, 37), at.blockZ(37) + 1, 180, 10);
            return true;
        });
        serverCheck(5, "...on it", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(460);
            player.connection.teleport(at.blockX(20) + 1, floorY(460, 20, 38), at.blockZ(38) + 1, 180, 10);
            return true;
        });
        serverCheck(120, "...back in BLACK SPACE's room", player -> com.omori.omorimod.blackspace.BlackSpace.isIn(player.level()));
        step(1, () -> SceneScreen.speed = 1);
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("fix_forest");
        // The user's list of 2026-12-22 in the Vast Forest: the tree they pointed at gone, the hill before the OLD SHOE's cave
        // round and shut at both sides of its mouth, the shoe with no grass on its sole.
        commands(1, "class @s omori", "gamemode spectator", "execute in omori:vast_forest run tp @s 4122.95 1.00 407.91 -89.72 30.70");
        serverCheck(60, "where the user stood", player -> {
            int map = com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ());
            double tx = com.omori.omorimod.headspace.Headspace.tileX(map, player.getX()), ty = com.omori.omorimod.headspace.Headspace.tileY(map, player.getZ());
            LOGGER.info("[OMORITEST] the user stood on map {} at tile {}, {}", map, tx, ty);
            for (var t : com.omori.omorimod.headspace.Headspace.map(map).things) {
                double x = (t.left() + t.w() / 2.0) / 32, y = t.planeZ() / 32.0;
                if (x > tx - 1 && x < tx + 8 && Math.abs(y - ty) < 3 && !t.decor()) {
                    LOGGER.info("[OMORITEST]   a thing {}x{} at {}, {} (left {} top {} plane {} style {})", t.w(), t.h(), x, y, t.left(), t.top(), t.planeZ(), t.style());
                }
            }
            return map > 0;
        });
        step(60, () -> mc.options.hideGui = true);
        step(20, () -> screenshot("omoritest_forest_tree.png"));
        double[][] mound = {{22, 3, 142, 180, 5}, {12, 3, 141, 215, 0}, {33, 3.5, 140, 140, 5}, {23.2, 4.62, 134.6, 120, 5}, {20.8, 4.62, 134.6, 240, 5},
                {34, 7, 116, 35, 20}, {12, 9, 144, 215, 25}, {22, 18, 137, 180, 60}};
        for (int i = 0; i < mound.length; i++) {
            double[] v = mound[i];
            serverCheck(1, "the hill from " + v[0] + ", " + v[2], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(96);
                player.connection.teleport(at.blockX(0) + v[0], at.y() + v[1] - 1, at.blockZ(0) + v[2], (float) v[3], (float) v[4]);
                return true;
            });
            int n = i;
            step(i == 0 ? 120 : 20, () -> screenshot("omoritest_forest_hill_" + n + ".png"));
        }
        var shoe = com.omori.omorimod.headspace.Headspace.map(97).things.stream().filter(t -> t.w() == 128 && t.h() >= 94).findFirst().orElseThrow();
        for (int i = 0; i < 2; i++) {
            int n = i;
            serverCheck(1, "the OLD SHOE from the south", player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(97);
                player.connection.teleport(at.blockX(0) + (shoe.left() + shoe.w() / 2.0) / 16 + (n == 0 ? -1 : 2), at.y() + 2, at.blockZ(0) + shoe.planeZ() / 16.0 + (n == 0 ? 7 : 4.5), 180, n == 0 ? 0 : 8);
                return true;
            });
            step(i == 0 ? 120 : 20, () -> screenshot("omoritest_forest_shoe_" + n + ".png"));
        }
        step(1, () -> mc.options.hideGui = false);
        // Up to the hill's side: stopped by it, not up onto it; up its steps into its mouth: in the cave.
        commands(1, "gamemode survival");
        serverCheck(1, "at the hill's rounded corner", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(96);
            player.connection.teleport(at.blockX(0) + 16.6, at.y() + 1, at.blockZ(0) + 137.5, 180, 0);
            return true;
        });
        step(60, () -> mc.options.keyUp.setDown(true));
        step(30, () -> mc.options.keyJump.setDown(true));
        step(20, () -> {
            mc.options.keyJump.setDown(false);
            mc.options.keyUp.setDown(false);
        });
        serverCheck(10, "...as far as its blocks, not up on it", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(96);
            LOGGER.info("[OMORITEST] stopped at {}, {}, {}", player.getX() - at.blockX(0), player.getY() - at.y(), player.getZ() - at.blockZ(0));
            return player.getY() < at.y() + 1.6 && player.getZ() - at.blockZ(0) < 136.5;
        });
        serverCheck(1, "at the foot of its steps", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(96);
            player.connection.teleport(at.blockX(0) + 22, at.y() + 1, at.blockZ(0) + 138, 180, 0);
            return true;
        });
        step(5, () -> mc.options.keyUp.setDown(true));
        serverUntil(100, "...up them and in: the OLD SHOE's cave (map 97)", player ->
                com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 97);
        step(1, () -> mc.options.keyUp.setDown(false));
        commands(1, "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("basil_plots");
        // BASIL's crops (map 95) fenced with OMORI's own white wooden fence (the user, 2026-12-22).
        commands(1, "class @s omori", "gamemode spectator", "execute in omori:vast_forest run tp @s 4122.95 1.00 407.91 0 0");
        step(20, () -> mc.options.hideGui = true);
        double[][] plots = {{85, 3, 50, 180, 12}, {85, 2.6, 39, 180, 10}, {80.5, 2, 40, 200, 15}, {53, 3, 58, 0, 12}, {53, 7, 80, 180, 30}, {15, 3, 84, 180, 12}, {9, 6, 72, 250, 30}, {85, 6, 24, 0, 25}};
        for (int i = 0; i < plots.length; i++) {
            double[] v = plots[i];
            serverCheck(1, "BASIL's crops from " + v[0] + ", " + v[2], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(95);
                player.connection.teleport(at.blockX(0) + v[0], at.y() + v[1] - 1, at.blockZ(0) + v[2], (float) v[3], (float) v[4]);
                return true;
            });
            int n = i;
            step(i == 0 ? 160 : 25, () -> screenshot("omoritest_plots_" + n + ".png"));
        }
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival");
        // In by its gate; stopped by its back.
        serverCheck(1, "before a plot's gate", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(95);
            player.connection.teleport(at.blockX(0) + 85, at.y() + 1, at.blockZ(0) + 46, 180, 0);
            return true;
        });
        step(10, () -> mc.options.keyUp.setDown(true));
        step(80, () -> mc.options.keyUp.setDown(false));
        serverCheck(5, "...in by it, as far as the fence at its back", player -> {
            double z = player.getZ() - com.omori.omorimod.headspace.HsWorld.placement(95).blockZ(0);
            LOGGER.info("[OMORITEST] stopped {} blocks down", z);
            return z > 32.5 && z < 42;
        });
        commands(1, "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_recut");
        // BLACK SPACE's sequences cut again (the user, 2026-12-22: tools/church/Recut): each kind of what was cut, seen from
        // where it stands and from beside it.
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        // {sequence, map, then as many as wished of x, y, yaw, pitch, up}
        int[][] recut = {{4, 505, 48, 60, 180, 15, 3, 45, 58, 250, 10, 3, 49, 48, 180, 15, 3, 82, 63, 180, 25, 4, 52, 27, 180, 10, 3},
                {5, 454, 7, 7, 180, 15, 3, 125, 8, 180, 15, 3, 128, 6, 100, 15, 3, 24, 9, 180, 10, 3, 161, 8, 180, 15, 3},
                {8, 508, 24, 18, 180, 20, 3, 10, 21, 180, 20, 3, 3, 94, 180, 15, 3, 6, 88, 45, 15, 3, 33, 70, 180, 20, 3, 28, 60, 180, 45, 14},
                {12, 460, 16, 41, 180, 45, 5, 27, 49, 180, 45, 6, 30, 72, 180, 15, 5}};
        for (int[] r : recut) {
            step(1, () -> mc.options.hideGui = true);
            commands(20, "blackspace @s sequence " + r[0]);
            serverCheck(40, "in map " + r[1] + ", standing", player -> player.onGround()
                    && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == r[1]);
            step(60, com.omori.omorimod.client.BlackSpaceClient::hush);
            commands(1, "gamemode spectator");
            for (int i = 2; i < r.length; i += 5) {
                int v = i;
                serverCheck(1, "map " + r[1] + " from " + r[v] + ", " + r[v + 1], player -> {
                    var at = com.omori.omorimod.headspace.HsWorld.placement(r[1]);
                    player.connection.teleport(at.blockX(r[v]) + 1, floorY(r[1], r[v], r[v + 1]) - 1 + r[v + 4], at.blockZ(r[v + 1]) + 1, r[v + 2], r[v + 3]);
                    return true;
                });
                step(20, () -> screenshot("omoritest_recut_" + r[1] + "_" + r[v] + "_" + r[v + 1] + ".png"));
            }
            commands(1, "gamemode survival");
        }
        step(1, () -> mc.options.hideGui = false);
        // Its water moves (the user: "el agua no esta animada, esto tambien ocurre en el segmento 15 y creo que otros mas").
        step(1, () -> {
            for (int map : new int[]{445, 448, 460, 463, 464, 505, 506, 508}) {
                check("map " + map + "'s moving tiles move", com.omori.omorimod.client.HeadspaceWater.moves(com.omori.omorimod.headspace.Headspace.map(map)));
            }
        });
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_tree_house");
        // The tree house on CONSTRUCTION IN THE LAKE's highest deck (map 460), a model (tools/church/TreeHouse), gone into at
        // its ladder, and its inside (map 462) in OMORI's static; out by its door (the user, 2026-12-22).
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 12");
        step(60, com.omori.omorimod.client.BlackSpaceClient::hush);
        commands(1, "gamemode spectator");
        for (int[] view : new int[][]{{23, 14, 180, 0, 3}, {26, 13, 130, 0, 4}, {20, 13, 230, 5, 5}, {23, 5, 0, 15, 6}, {23, 12, 180, -20, 2}}) {
            step(1, () -> mc.options.hideGui = true);
            serverCheck(1, "the tree house from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(460);
                player.connection.teleport(at.blockX(view[0]) + 1, floorY(460, 23, 12) - 1 + view[4], at.blockZ(view[1]) + 1, view[2], view[3]);
                return true;
            });
            step(20, () -> screenshot("omoritest_tree_" + view[0] + "_" + view[1] + ".png"));
        }
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival");
        serverCheck(1, "before its ladder", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(460);
            player.connection.teleport(at.blockX(23) + 1, floorY(460, 23, 12), at.blockZ(12) + 1, 180, 0);
            return true;
        });
        step(10, () -> mc.options.keyUp.setDown(true));
        serverUntil(120, "walked into: inside the tree house (map 462), standing", player -> player.onGround()
                && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 462);
        step(1, () -> mc.options.keyUp.setDown(false));
        step(30, () -> check("...its music", "bs_loop4".equals(com.omori.omorimod.headspace.Headspace.map(462).bgm)));
        commands(1, "gamemode spectator");
        for (int[] view : new int[][]{{9, 13, 180, -10, 2}, {9, 11, 180, 5, 2}, {7, 13, 220, 5, 2}, {12, 12, 140, 5, 2}, {10, 8, 0, 5, 2}, {7, 10, 180, 0, 2}, {10, 12, 180, -45, 2}}) {
            serverCheck(1, "its inside from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(462);
                player.connection.teleport(at.blockX(view[0]) + 1, at.y() + view[4] - 1, at.blockZ(view[1]) + 1, view[2], view[3]);
                return true;
            });
            step(20, () -> screenshot("omoritest_tree_in_" + view[0] + "_" + view[1] + ".png"));
        }
        commands(1, "gamemode survival");
        step(1, () -> SceneScreen.speed = 10);
        // OMORI's words, one after another each time: a cat, a date, a toast? and so on.
        for (String line : new String[]{"160", "172", "166", "166"}) {
            serverCheck(1, "the cat on its wall used", player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(462);
                player.connection.teleport(at.blockX(8) + 1, at.y() + 1, at.blockZ(9) + 1, 180, 0);
                BlockPos pos = new BlockPos(at.blockX(8), at.y() + 1, at.blockZ(7));
                for (BlockPos p : BlockPos.betweenClosed(pos.offset(0, 0, 0), pos.offset(1, 1, 2))) {
                    if (player.level().getBlockState(p).is(com.omori.omorimod.headspace.HeadspaceBlocks.TALK_WALL.get())
                            || player.level().getBlockState(p).is(com.omori.omorimod.headspace.HeadspaceBlocks.TALK.get())) {
                        player.level().getBlockState(p).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(p), Direction.SOUTH, p.immutable(), false));
                        return true;
                    }
                }
                return false;
            });
            step(8, () -> check("...says " + line, sceneLineIs("blackspace.omori.basils_deathtrap.message_" + line)));
            if (line.equals("160")) {
                step(1, () -> screenshot("omoritest_tree_in_cat.png"));
            }
            step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        }
        step(1, () -> SceneScreen.speed = 1);
        serverCheck(1, "before its door", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(462);
            player.connection.teleport(at.blockX(7) + 1, at.y() + 1, at.blockZ(9) + 1, 180, 0);
            return true;
        });
        step(10, () -> mc.options.keyUp.setDown(true));
        serverUntil(120, "walked out by it: on the deck before the tree house", player -> player.onGround()
                && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 460
                && Math.abs(player.getY() - floorY(460, 23, 12)) < 0.6);
        step(1, () -> mc.options.keyUp.setDown(false));
        // By right-click too, on the house's ladder.
        serverCheck(20, "its ladder right-clicked", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(460);
            player.connection.teleport(at.blockX(23) + 1, floorY(460, 23, 12), at.blockZ(12) + 1, 180, 0);
            BlockPos pos = new BlockPos(at.blockX(23), floorY(460, 23, 12) + 1, at.blockZ(10) + 1);
            var state = player.level().getBlockState(pos);
            LOGGER.info("[OMORITEST] tree house's block {} {}", pos, state);
            state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false));
            return true;
        });
        serverUntil(120, "...inside it again", player -> com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 462);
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
        step(1, () -> check("no BASIL's shadow", fishMap.events().stream().noneMatch(e -> e.name().contains("BASIL"))));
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
        step(1, () -> SceneScreen.speed = 10);
        // (Used from two tiles south: the bowl, BASIL's shadow; then the bowl again, with the key.)
        String[][] used510 = {{"19", "17", "blackspace.omori.bs_basils_shadow.message_23"}};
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
        step(1, () -> SceneScreen.speed = 1);
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_sequence_14");
        // RAFT (map 463) without BASIL (the user, 2026-12-22): a dark path between trunks to the water, OMORI alone on it,
        // coming in looking up it; its stump; the BLACK KEY at the landing, where the raft was (2026-12-23).
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 14");
        serverCheck(40, "in RAFT (map 463), standing", player -> com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level())
                && player.onGround() && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 463);
        serverCheck(1, "...looking up the path (north), the other way from before", player -> Math.abs(net.minecraft.util.Mth.wrapDegrees(player.getYRot() - 180)) < 1);
        step(1, () -> screenshot("omoritest_bs14_in.png"));
        step(40, com.omori.omorimod.client.BlackSpaceClient::hush);
        commands(1, "gamemode spectator");
        step(1, () -> mc.options.hideGui = true);
        for (int[] view : new int[][]{{10, 85, 180, 5, 3}, {10, 55, 180, 10, 3}, {10, 33, 180, 5, 3}, {10, 84, 0, 5, 3}, {10, 62, 90, 5, 3}, {10, 62, 270, 5, 3},
                {10, 45, 180, 45, 14}, {10, 25, 0, 20, 8}, {3, 60, 200, 10, 3}, {10, 20, 180, 5, 4}}) {
            serverCheck(1, "looking from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(463);
                player.connection.teleport(at.blockX(view[0]) + 1, at.y() + view[4], at.blockZ(view[1]) + 1, view[2], view[3]);
                return true;
            });
            step(20, () -> screenshot("omoritest_bs14_" + view[0] + "_" + view[1] + ".png"));
        }
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival");
        // A passage with no roof (the user, 2026-12-22: "un pasillo sin techo en el que el jugador esta rodeado por plantas y
        // troncos que no le permiten ir hacia los lados"): walked and jumped against on each side, the wood stops OMORI.
        for (int[] go : new int[][]{{10, 60, 270}, {10, 60, 90}, {10, 40, 270}, {10, 40, 90}, {10, 52, 270}, {10, 52, 90}, {10, 84, 0}}) {
            serverCheck(1, "against the wood from " + go[0] + ", " + go[1] + " towards " + go[2], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(463);
                player.connection.teleport(at.blockX(go[0]) + 1, at.y() + 1, at.blockZ(go[1]) + 1, go[2], 0);
                return true;
            });
            step(3, () -> {
                mc.options.keyUp.setDown(true);
                mc.options.keyJump.setDown(true);
            });
            step(50, () -> {
                mc.options.keyUp.setDown(false);
                mc.options.keyJump.setDown(false);
            });
            serverCheck(15, "...stopped by it, on the path", player -> {
                double tx = com.omori.omorimod.headspace.Headspace.tileX(463, player.getX()), ty = com.omori.omorimod.headspace.Headspace.tileY(463, player.getZ());
                LOGGER.info("[OMORITEST] stopped at tile {}, {}, {} up", tx, ty, player.getY() - com.omori.omorimod.headspace.HsWorld.placement(463).y());
                return player.getY() < com.omori.omorimod.headspace.HsWorld.placement(463).y() + 1.3
                        && tx > (go[1] == 52 ? 4 : 9) && tx < (go[1] == 52 ? 16 : 12) && ty < 86;
            });
            if (go[1] == 60) {
                step(1, () -> screenshot("omoritest_bs14_wood_" + go[2] + ".png"));
            }
        }
        step(1, () -> SceneScreen.speed = 10);
        // The stump stands still, its picture as thick as the trees, walked into as drawn, no boxes round it (the user, 2026-12-23: "que tenga la misma
        // colision que su modelo"): every fourth pixel round it, solid where one of its boxes is and nowhere else.
        serverCheck(1, "the stump solid as it is built", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(463);
            var solids = com.omori.omorimod.headspace.HsBuilt.of("463").solids;
            int wrong = 0, inside = 0, all = 0;
            for (double x = 17 + 1 / 32.0; x < 25; x += 0.25) for (double z = 97 + 1 / 32.0; z < 103; z += 0.25) for (double y = 1 + 1 / 32.0; y < 4; y += 0.125) {
                boolean built = false;
                for (float[] b : solids) {
                    built |= x > b[0] && x < b[3] && y > b[1] && y < b[4] && z > b[2] && z < b[5];
                }
                double wx = at.blockX(0) + x, wy = at.y() + y, wz = at.blockZ(0) + z, e = 0.004;
                boolean stopped = !player.level().noCollision(new net.minecraft.world.phys.AABB(wx - e, wy - e, wz - e, wx + e, wy + e, wz + e));
                wrong += built != stopped ? 1 : 0;
                inside += built ? 1 : 0;
                all++;
            }
            LOGGER.info("[OMORITEST] the stump: {} points, {} in it, {} wrong", all, inside, wrong);
            return wrong == 0 && inside > 200
                    && com.omori.omorimod.headspace.Headspace.map(463).things.stream().noneMatch(t -> t.w() == 79);
        });
        commands(1, "gamemode spectator");
        step(1, () -> mc.options.hideGui = true);
        for (double[] v : new double[][]{{21, 1.62, 107, 180, 8}, {27, 1.62, 103, 120, 10}, {15, 1.62, 97, 305, 10}, {21, 1.62, 94, 0, 10}, {21, 4, 105, 180, 45}, {21, 1.62, 67, 180, 10},
                {17, 3, 94, 45, 35}, {25, 3, 104, 230, 35}, {16, 3, 104, 130, 35}, {20, 2.5, 152, 200, 30}}) {
            serverCheck(1, "the stump, the landing from " + v[0] + ", " + v[2], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(463);
                player.connection.teleport(at.blockX(0) + v[0], at.y() + 1 + v[1] - 1.62, at.blockZ(0) + v[2], (float) v[3], (float) v[4]);
                return true;
            });
            step(20, () -> screenshot("omoritest_bs14_stump_" + (int) v[0] + "_" + (int) v[2] + ".png"));
        }
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival");
        serverCheck(1, "before the stump, where the BLACK KEY lay", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(463);
            player.connection.teleport(at.blockX(10) + 1, at.y() + 1, at.blockZ(51) + 1.2, 180, 10);
            return true;
        });
        serverCheck(8, "...no longer", player -> !com.omori.omorimod.blackspace.BlackSpace.progress(player).keyFound(13));
        step(1, () -> check("...nobody there, nothing said", scene() == null && !com.omori.omorimod.client.BlackSpaceClient.following()));
        // No raft at the landing: the key (the user, 2026-12-23: "que ahora este la llave en vez de la barca").
        serverCheck(1, "at the landing: nothing to board", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(463);
            player.connection.teleport(at.blockX(10) + 1, at.y() + 1, at.blockZ(32) + 1, 180, 15);
            var state = player.level().getBlockState(new BlockPos(at.blockX(10), at.y() + 1, at.blockZ(29)));
            return com.omori.omorimod.blackspace.BlackSpaceSequence.onMap(463).events().stream().noneMatch(e -> e.name().equals("Board"))
                    && !state.is(com.omori.omorimod.headspace.HeadspaceBlocks.TALK.get()) && !state.is(com.omori.omorimod.headspace.HeadspaceBlocks.TALK_WALL.get());
        });
        step(10, () -> screenshot("omoritest_bs14_key.png"));
        step(1, () -> mc.options.keyUp.setDown(true));
        serverUntil(60, "...the BLACK KEY there, walked up to and picked up", player -> com.omori.omorimod.blackspace.BlackSpace.progress(player).keyFound(13));
        step(20, () -> mc.options.keyUp.setDown(false));
        serverCheck(5, "...the river not walked into", player -> com.omori.omorimod.headspace.Headspace.tileY(463, player.getZ()) > 29.9);
        step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        serverCheck(1, "back at the path's start, where the hands are", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(463);
            player.connection.teleport(at.blockX(10) + 1, at.y() + 1, at.blockZ(80) + 1, 0, 10);
            return true;
        });
        step(5, () -> mc.options.keyUp.setDown(true));
        serverUntil(200, "...taken back to BLACK SPACE's room", player -> com.omori.omorimod.blackspace.BlackSpace.isIn(player.level()));
        step(1, () -> mc.options.keyUp.setDown(false));
        step(1, () -> SceneScreen.speed = 1);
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
        // OMORI? behind the last (MirrorTests): beaten here at once; MARI only after it.
        serverUntil(80, "OMORI? there", player -> com.omori.omorimod.twoside.MirrorFight.mirror() != null && com.omori.omorimod.twoside.MirrorFight.mirror().fights());
        step(1, () -> check("MARI not there yet", com.omori.omorimod.client.BlackSpaceClient.chaserAt() == null));
        serverCheck(1, "...beaten", player -> {
            com.omori.omorimod.twoside.MirrorFight.mirror().shatters();
            return true;
        });
        serverCheck(5, "...the key left there", player -> com.omori.omorimod.blackspace.DroppedKeys.at(player, 512) != null);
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
            var at = com.omori.omorimod.blackspace.DroppedKeys.at(player, 512);
            player.connection.teleport(at.x, at.y, at.z, 0, 10);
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
        step(1, () -> SceneScreen.speed = 10);
        // (Used from two tiles south: the phone, again (its dial tone, nothing said).)
        String[][] used511 = {{"14", "7", "blackspace.omori.bs_basils_shadow.message_26"}, {"14", "7", null}};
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
        step(1, () -> SceneScreen.speed = 1);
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
        step(1, () -> mc.options.hideGui = true);
        for (int[] view : new int[][]{{36, 22, 180, -10, 3}, {10, 21, 180, 0, 3}, {14, 22, 140, 15, 4}, {20, 27, 180, 55, 16}, {1, 19, 270, 10, 3}}) {
            serverCheck(1, "looking from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(506);
                player.connection.teleport(at.blockX(view[0]) + 1, at.y() + view[4], at.blockZ(view[1]) + 1, view[2], view[3]);
                return true;
            });
            step(20, () -> screenshot("omoritest_bs17_" + view[0] + "_" + view[1] + ".png"));
        }
        for (int yaw : new int[]{90, 0, 270}) {
            serverCheck(1, "its bodies from another side, towards " + yaw, player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(506);
                player.connection.teleport(at.blockX(0) + (yaw == 90 ? 46 : yaw == 270 ? 33 : 40), at.y() + 2.2, at.blockZ(0) + (yaw == 0 ? 33 : 39), yaw, 20);
                return true;
            });
            step(20, () -> screenshot("omoritest_bs17_bodies_" + yaw + ".png"));
        }
        serverCheck(1, "its bodies from close by", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(506);
            player.connection.teleport(at.blockX(0) + 41, at.y() + 3, at.blockZ(0) + 43, 180, 35);
            return true;
        });
        step(20, () -> screenshot("omoritest_bs17_bodies.png"));
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival");
        // Drawn on their side and turned to whoever looks, as segment 11's (the user, 2026-12-23), walked through.
        step(1, () -> check("its thirteen bodies turned to the camera, none laid flat", com.omori.omorimod.headspace.Headspace.map(506).things.stream()
                .filter(t -> t.thin() && t.decor() && !t.fixed() && t.w() >= 24 && t.w() <= 30 && t.h() <= 12).count() == 13
                && com.omori.omorimod.headspace.Headspace.map(506).things.stream().noneMatch(t -> t.lies())));
        serverCheck(1, "before one of them", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(506);
            player.connection.teleport(at.blockX(0) + 624 / 16.0, at.y() + 1, at.blockZ(0) + 652 / 16.0, 180, 0);
            return true;
        });
        step(3, () -> mc.options.keyUp.setDown(true));
        step(16, () -> mc.options.keyUp.setDown(false));
        serverCheck(5, "...walked through, on the floor", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(506);
            LOGGER.info("[OMORITEST] at {} px down, {} up", (player.getZ() - at.blockZ(0)) * 16, player.getY() - at.y());
            return player.getZ() - at.blockZ(0) < 615 / 16.0 && player.getY() < at.y() + 1.2;
        });
        step(1, () -> SceneScreen.speed = 10);
        // (On the wall, where OMORI draws them: used from before it.)
        String[][] used506 = {{"5", "15", "blackspace.omori.black_space_flavor_text.message_255"},
                {"36", "15", "blackspace.omori.black_space_flavor_text.message_251"}, {"9", "14", "blackspace.omori.black_space_rev.message_502"}};
        for (String[] u : used506) {
            int ux = Integer.parseInt(u[0]), uy = Integer.parseInt(u[1]);
            serverCheck(1, "used " + ux + ", " + uy, player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(506);
                var map = com.omori.omorimod.headspace.Headspace.map(506);
                player.connection.teleport(at.blockX(ux) + 1, at.y() + 1, at.blockZ(0) + map.wallZ() + 3, 180, 10);
                BlockPos pos = new BlockPos(at.blockX(ux), at.y() + 1 + map.wallBase(uy), at.blockZ(0) + map.wallZ());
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
            // (KING CRAWLER's, at the far end: CrawlerTests; here as if beaten.)
            com.omori.omorimod.blackspace.DroppedKeys.drop(player, 506, player.position());
            return true;
        });
        serverCheck(35, "...picked up", player -> com.omori.omorimod.blackspace.BlackSpace.progress(player).keyFound(16));
        step(1, () -> SceneScreen.speed = 1);
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_sequence_18");
        // PLAYGROUND (map 464): the long pink way up to the playground, the static and the big cat over its hedge standing
        // behind it; nobody on it (BASIL's meeting OMORI gone: the user, 2026-12-22); at its end its scene all the same, BASIL
        // there already ("W-Wait... What are you guys doing?"); FRIENDS (bs_friend1) all the while.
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
        step(1, () -> SceneScreen.speed = 10);
        step(1, () -> check("PLAYGROUND's music: Friends.", "bs_friend1".equals(com.omori.omorimod.headspace.Headspace.map(464).bgm)));
        for (int row : new int[]{120, 87, 74}) {
            serverCheck(1, "up to " + row, player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(464);
                player.connection.teleport(at.blockX(10) + 1, at.y() + 1, at.blockZ(row) + 1, 180, 10);
                return true;
            });
            step(10, () -> check("...nobody, nothing said", scene() == null && !com.omori.omorimod.client.BlackSpaceClient.following()));
        }
        // At the playground: KEL, AUBREY and HERO there, their backs turned; its scene (KEL's balls, AUBREY's hammer).
        serverCheck(1, "up to the playground", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(464);
            player.connection.teleport(at.blockX(10) + 1, at.y() + 1, at.blockZ(27) + 1, 180, 10);
            return true;
        });
        step(10, () -> screenshot("omoritest_bs18_before.png"));
        // (Running and jumping into it, a little to one side: the user's "mantiene las teclas presionadas".)
        serverCheck(1, "at 26, off the tile's middle", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(464);
            player.connection.teleport(at.blockX(10) + 1.45, at.y() + 1, at.blockZ(26) + 1, 180, 10);
            return true;
        });
        step(5, () -> {
            mc.options.keyUp.setDown(true);
            mc.options.keySprint.setDown(true);
            mc.options.keyJump.setDown(true);
        });
        until(60, "...run on, jumping, into it: the scene plays", com.omori.omorimod.client.BlackSpaceScene::running);
        step(2, () -> check("...no key held on into it", !mc.options.keyUp.isDown() && !mc.options.keyJump.isDown() && !mc.options.keySprint.isDown()));
        // (Seen out of OMORI's own eyes from where it stands before them: the user, 2026-12-23.)
        step(1, () -> {
            check("PLAYGROUND's end seen out of OMORI's own eyes", com.omori.omorimod.client.BlackSpaceScene.ownEyes() && mc.getCameraEntity() == mc.player
                    && com.omori.omorimod.client.CameraFix.firstPerson() && !com.omori.omorimod.client.BlackSpaceScene.filmed());
            check("...nothing over it, nothing of the player's to do", com.omori.omorimod.client.Cinematic.playing()
                    && mc.screen instanceof com.omori.omorimod.client.CinematicScreen);
        });
        serverCheck(1, "...BASIL in it, not along", player -> !com.omori.omorimod.blackspace.BlackSpace.accompanied(player));
        List<String> sceneSaid = new ArrayList<>();
        int[] sceneShots = {0};
        float[] aubreyFeet = {99, -99};
        serverCheck(1, "(the three held where they are when it is over)", player -> {
            com.omori.omorimod.friends.FriendBoss.holdForTests = true;
            return true;
        });
        for (int i = 0; i < 60; i++) {
            step(6, () -> {
                if (scene() != null) {
                    sceneSaid.add(String.valueOf(scene().line()));
                    com.omori.omorimod.client.BlackSpaceClient.hush();
                } else if (com.omori.omorimod.client.BlackSpaceScene.running() && sceneShots[0] < 70) {
                    screenshot("omoritest_bs18_scene_" + String.format("%02d", sceneShots[0]++) + ".png");
                }
                float feet = com.omori.omorimod.client.BlackSpaceScene.overGround("AUBREY", 56);
                aubreyFeet[0] = Math.min(aubreyFeet[0], feet);
                aubreyFeet[1] = Math.max(aubreyFeet[1], feet);
            });
        }
        step(1, () -> check("...nobody says anything in it " + sceneSaid, sceneSaid.isEmpty()));
        step(1, () -> check("...AUBREY's feet on the ground all the while (" + aubreyFeet[0] + " to " + aubreyFeet[1] + " px over it)",
                aubreyFeet[0] == 0 && aubreyFeet[1] == 0));
        until(200, "...over", () -> com.omori.omorimod.client.BlackSpaceScene.over(464));
        step(1, () -> check("...over: BASIL dead there", com.omori.omorimod.client.BlackSpaceScene.over(464)
                && com.omori.omorimod.client.BlackSpaceScene.shown().contains("Dead Basil") && !com.omori.omorimod.client.BlackSpaceScene.shown().contains("follower")));
        step(1, () -> {
            float one = com.omori.omorimod.client.BlackSpaceScene.overGround("Ball 1", 18), two = com.omori.omorimod.client.BlackSpaceScene.overGround("Ball 2", 19);
            check("...KEL's balls on the ground (" + one + ", " + two + " px over it)", one == 0 && two == 0);
        });
        serverUntil(60, "...and after it the three themselves there, HERO whistling", player -> com.omori.omorimod.friends.FriendsFight.on()
                && com.omori.omorimod.friends.FriendsFight.standing(player.serverLevel()).size() == 3);
        serverUntil(100, "...the fight on", player -> com.omori.omorimod.friends.FriendsFight.fighting());
        step(20, () -> check("...OMORI free, its own screen back", mc.screen == null && !com.omori.omorimod.client.Cinematic.playing()
                && !com.omori.omorimod.client.BlackSpaceScene.ownEyes()));
        step(1, () -> screenshot("omoritest_bs18_fight.png"));
        // (Its hanging bars, swings and slide built as FOREST PLAYGROUND's: not pictures turning to the camera.)
        step(1, () -> {
            var things = com.omori.omorimod.headspace.Headspace.map(464).things;
            check("PLAYGROUND's hanging bars, swings and slide built in 3D", things.stream().anyMatch(com.omori.omorimod.headspace.HsMap.Thing::bars)
                    && things.stream().anyMatch(com.omori.omorimod.headspace.HsMap.Thing::swing) && things.stream().anyMatch(com.omori.omorimod.headspace.HsMap.Thing::slide));
            var there = com.omori.omorimod.blackspace.BlackSpaceSequence.onMap(464);
            check("...no key lying there before the fight, no HERO by the bridge", there.key() == null
                    && there.events().stream().noneMatch(e -> e.name().equals("Hero Bridge")));
        });
        serverCheck(1, "...where the key was: none", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(464);
            player.connection.teleport(at.blockX(16) + 1, at.y() + 1, at.blockZ(37) + 1, 0, 10);
            return true;
        });
        serverCheck(5, "...", player -> !com.omori.omorimod.blackspace.BlackSpace.progress(player).keyFound(17));
        step(1, () -> SceneScreen.speed = 1);
        serverCheck(1, "(let go)", player -> !(com.omori.omorimod.friends.FriendBoss.holdForTests = false));
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        FriendsTests.ballsOffThings(mc);
        FriendsTests.friendsFight(mc);
        FriendsTests.followUps(mc);
        FacelessTests.opening(mc);
        FacelessTests.survival(mc);
        FacelessTests.running(mc);
        FacelessTests.learning(mc);
        FacelessTests.grabbed(mc);
        FacelessTests.dived(mc);
        ZoneTests.segmentTwo(mc);
        ZoneTests.houses(mc);
        MirrorTests.eggs(mc);
        WorldFearTests.all(mc);
        SomethingTests.all(mc);

        ZoneTests.segmentSeven(mc); ZoneTests.weakSomethings(mc); ZoneTests.spiders(mc); MelonTests.all(mc); MirrorTests.all(mc); CrawlerTests.all(mc);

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
            step(seenAfter(455, view[0], view[1]), () -> screenshot("omoritest_bs19_" + view[0] + "_" + view[1] + ".png"));
        }
        // Its church, built in 3D (the hill and all, a model: tools/church): seen from before it, either side, its sides,
        // behind, close under its tower, over it. (Heights over its terrace's snow.)
        step(1, () -> check("SNOWY HILL built as a model (its church in 3D)", com.omori.omorimod.headspace.Headspace.map(455).built
                && com.omori.omorimod.headspace.HsBuilt.of(455) != null && com.omori.omorimod.headspace.HsBuilt.of(455).quads.length > 1000));
        // (From 20, 23 and 20, 27: from over its stairs, looking down at it as OMORI's own drawing does.)
        for (int[] view : new int[][]{{20, 16, 180, -8, 2}, {20, 21, 180, -12, 2}, {14, 17, 220, 0, 4}, {27, 17, 140, 0, 4}, {28, 10, 90, 5, 5},
                {12, 10, 270, 5, 5}, {20, 3, 0, 15, 14}, {20, 14, 180, -50, 2}, {32, 20, 125, 25, 30}, {20, 15, 180, 12, 2},
                {20, 23, 180, 40, 22}, {20, 27, 180, 45, 34}, {9, 13, 250, 10, 8}, {31, 13, 110, 10, 8}}) {
            serverCheck(1, "the church from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(455);
                player.connection.teleport(at.blockX(view[0]) + 1, floorY(455, 20, 14) - 1 + view[4], at.blockZ(view[1]) + 1, view[2], view[3]);
                return true;
            });
            step(seenAfter(455, view[0], view[1]), () -> screenshot("omoritest_bs19_church_" + view[0] + "_" + view[1] + ".png"));
        }
        commands(1, "gamemode survival");
        serverCheck(1, "before the steps up to its doors", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(455);
            player.connection.teleport(at.blockX(20) + 1, floorY(455, 20, 14), at.blockZ(14) + 1, 180, 10);
            return true;
        });
        step(1, () -> SceneScreen.speed = 10);
        step(5, () -> mc.options.keyUp.setDown(true));
        // (The FLOWER CROWN lies on the stoop before the doors: asked about by itself as OMORI comes up to it; the user's,
        // 2026-12-10. No: it stays, and is not asked about again until OMORI has gone away from it.)
        until(40, "...up its steps: the FLOWER CROWN asked about by itself (\"It has been preserved by the cold.\")",
                () -> sceneLineIs("blackspace.omori.black_space_rev.message_190"));
        step(1, () -> mc.options.keyUp.setDown(false));
        step(8, () -> scene().confirm());
        step(8, () -> check("...asked", sceneLineIs("blackspace.omori.black_space_rev.message_189") && scene().choices().size() == 2));
        step(1, () -> scene().choose(1));
        step(10, () -> check("...no: still there", !com.omori.omorimod.client.BlackSpaceClient.switched(455, crown)));
        step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        serverCheck(1, "...nothing to use where it lies (its blocks stood before the doors)", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(455);
            boolean none = true;
            for (int dx = 0; dx < 4; dx++) {
                for (int dy = 1; dy <= 2; dy++) {
                    none &= !player.level().getBlockState(new BlockPos(at.blockX(19) + dx, floorY(455, 19, 13) + dy, at.blockZ(13))).is(com.omori.omorimod.headspace.HeadspaceBlocks.TALK.get());
                }
            }
            return none;
        });
        step(2, () -> mc.options.keyUp.setDown(true));
        serverUntil(40, "...on the stoop before them, a block over the snow", player -> player.onGround()
                && Math.abs(player.getY() - (floorY(455, 20, 13) + 1)) < 0.05 && com.omori.omorimod.headspace.Headspace.tileY(455, player.getZ()) < 14);
        step(6, () -> mc.options.keyUp.setDown(false));
        // (Walking on, into its doors: shut till the FLOWER CROWN is taken, see church_doors.)
        serverCheck(40, "...and on into its doors: shut without the FLOWER CROWN", player -> !com.omori.omorimod.headspace.Headspace.taking(player)
                && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 455);
        serverCheck(1, "(back on the stoop, its back to the doors)", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(455);
            player.connection.teleport(at.blockX(20) + 1, floorY(455, 20, 13) + 2, at.blockZ(13) + 1, 0, 10);
            return true;
        });
        serverCheck(15, "...standing on it, a block up", player -> player.onGround()
                && Math.abs(player.getY() - (floorY(455, 20, 13) + 1)) < 0.05
                && com.omori.omorimod.headspace.Headspace.tileY(455, player.getZ()) < 14);
        step(1, () -> SceneScreen.speed = 10);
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
        // The FLOWER CROWN again, after going away from it: yes.
        serverCheck(1, "(away from the FLOWER CROWN)", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(455);
            player.connection.teleport(at.blockX(20) + 1, floorY(455, 20, 17), at.blockZ(17) + 1, 180, 10);
            return true;
        });
        serverCheck(10, "(and up to it again)", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(455);
            player.connection.teleport(at.blockX(20), floorY(455, 20, 13) + 1, at.blockZ(13) + 1.5, 180, 10);
            return true;
        });
        until(20, "...asked about again", () -> sceneLineIs("blackspace.omori.black_space_rev.message_190"));
        step(8, () -> screenshot("omoritest_bs19_crown.png"));
        step(1, () -> scene().confirm());
        step(8, () -> check("...asked", sceneLineIs("blackspace.omori.black_space_rev.message_189") && scene().choices().size() == 2));
        step(1, () -> scene().choose(0));
        step(10, () -> check("...yes: taken", com.omori.omorimod.client.BlackSpaceClient.switched(455, crown)));
        step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        // The picnic basket (the user's, 2026-12-10): used, HEART and JUICE whole again, as at ABBI's.
        serverCheck(1, "the picnic basket: used", player -> {
            var map = com.omori.omorimod.headspace.Headspace.map(455);
            if (map.rests.isEmpty()) {
                return false;
            }
            int[] rest = map.rests.get(0);
            var at = com.omori.omorimod.headspace.HsWorld.placement(455);
            player.setHealth(3);
            com.omori.omorimod.juice.JuiceUtil.setCurrentAndSync(player, 1);
            BlockPos pos = new BlockPos(at.blockX(rest[0]), floorY(455, rest[0], rest[1]) + 1, at.blockZ(rest[1]));
            player.connection.teleport(pos.getX() + 1, pos.getY() - 1, pos.getZ() + 3.5, 180, 10);
            var state = player.level().getBlockState(pos);
            state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return state.is(com.omori.omorimod.headspace.HeadspaceBlocks.TALK.get());
        });
        serverCheck(3, "...HEART and JUICE whole again", player -> player.getHealth() == player.getMaxHealth()
                && com.omori.omorimod.juice.JuiceUtil.get(player).current() == com.omori.omorimod.juice.JuiceUtil.get(player).max());
        step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        // The church's doors, two tiles wide (OMORI's event is on the first, its hitbox a tile wider) and three blocks tall
        // over the stoop (as drawn), used from the stoop, its back to them (not walking into them): gone through as when
        // walked into, the screen black first; nothing said. (OMORI's own event says "The door is locked." till the
        // FLOWER CROWN is taken; here they are open, walked into or used: the user's word, 2026-12-06.)
        serverCheck(1, "the church's doors: used all over (two tiles wide, three blocks up over the stoop)", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(455);
            player.connection.teleport(at.blockX(20) + 1, floorY(455, 20, 13) + 1, at.blockZ(13) + 1.5, 0, 10);
            var door = com.omori.omorimod.headspace.HeadspaceBlocks.TALK_WALL.get();
            boolean all = true;
            for (int dx = -2; dx <= 1; dx++) {
                for (int dy = 1; dy <= 4; dy++) {
                    all &= player.level().getBlockState(new BlockPos(at.blockX(20) + dx, floorY(455, 20, 12) + dy, at.blockZ(12) + 1)).is(door) == (dy <= 3);
                }
            }
            return all;
        });
        serverCheck(1, "...its right leaf used, at its top", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(455);
            BlockPos pos = new BlockPos(at.blockX(20) + 1, floorY(455, 20, 12) + 3, at.blockZ(12) + 1);
            var state = player.level().getBlockState(pos);
            state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false));
            return com.omori.omorimod.headspace.Headspace.taking(player);
        });
        step(8, () -> check("...nothing said (not \"The door is locked.\")", scene() == null || scene().line() == null));
        serverUntil(60, "...through them: inside the CHURCH OF SOMETHING (map 456)", player ->
                com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 456
                        && com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level()));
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
        step(1, () -> SceneScreen.speed = 1);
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
            step(seenAfter(455, view[0], view[1]), () -> screenshot("omoritest_bs19v_" + view[0] + "_" + view[1] + ".png"));
        }
        // Where its flat drawing of round cliffs was put right (the user's six pictures, 2026-12-06): two cliffs' feet,
        // their corners no longer the snow's white; the snow by three flights' tops and under a cliff's east end, from over
        // them, nothing dark lying on it; the statues before the church, from before them and along their row; the
        // lowest cliff's foot and its nook with the lone statue.
        // {tile, tile, yaw, pitch, blocks over the ground of tile, tile}
        int[][] put = {{16, 46, 141, 2, 1, 16, 46}, {21, 47, 180, 2, 1, 21, 47}, {13, 50, 180, 55, 6, 13, 50}, {23, 39, 180, 55, 7, 23, 39},
                {23, 59, 180, 50, 8, 23, 59}, {17, 40, 180, 55, 6, 15, 40}, {17, 15, 180, 5, 1, 17, 15}, {15, 13, 270, 5, 1, 17, 15},
                {19, 64, 180, 0, 1, 19, 64}, {18, 73, 180, 0, 1, 18, 73},
                // (A cliff's west end, the user's seventh picture: one flat face to its corner, nothing of it sunk in the dark.)
                {14, 58, 180, 0, 1, 14, 58}, {16, 55, 130, -8, 1, 16, 55}};
        for (int k = 0; k < put.length; k++) {
            int[] view = put[k];
            int n = k + 1;
            serverCheck(1, "SNOWY HILL put right, " + n + ": from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(455);
                player.connection.teleport(at.blockX(view[0]) + 1, floorY(455, view[5], view[6]) - 1 + view[4], at.blockZ(view[1]) + 1, view[2], view[3]);
                return true;
            });
            step(seenAfter(455, view[0], view[1]), () -> screenshot("omoritest_bs19fix_" + n + ".png"));
        }
        // The belfry's spire, a pyramid stepped finely (the user's two pictures, 2026-12-26): from before it, its west,
        // its corner, over it and from the ground before the church. {x, blocks over the top terrace, z, yaw, pitch}
        double[][] spire = {{40, 15.2, 30, 180, 0}, {30, 15.2, 19.75, -90, 0}, {33, 15.2, 26.75, -135, 0}, {40, 21, 28, 180, 34},
                {40, 0, 34, 180, -36}, {47, 18, 27, 135, 10}};
        for (int k = 0; k < spire.length; k++) {
            double[] view = spire[k];
            int n = k + 1;
            serverCheck(1, "the spire, view " + n, player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(455);
                player.connection.teleport(at.blockX(0) + view[0], floorY(455, 20, 14) - 1 + view[1], at.blockZ(0) + view[2], (float) view[3], (float) view[4]);
                return true;
            });
            step(seenAfter(455, 20, 14) + 20, () -> screenshot("omoritest_bs19spire_" + n + ".png"));
        }
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_church");
        // SNOWY HILL's church open: walking up into its doors, OMORI is inside the CHURCH OF SOMETHING (map 456), built in
        // 3D (a model: tools/church): its nave and pews, the stairs up onto its platform, its far wall standing over it
        // with the ladder up it and BASIL's SOMETHING on it; walking out of its doors, back before the church.
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 19");
        serverCheck(40, "(in SNOWY HILL)", player -> com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 455);
        // (The FLOWER CROWN taken: the doors are shut till then, see church_doors.)
        serverCheck(1, "(the FLOWER CROWN taken)", player -> {
            com.omori.omorimod.blackspace.BlackSpace.switchForTests(player, 455, "Crown");
            return true;
        });
        step(20, com.omori.omorimod.client.BlackSpaceClient::hush);
        serverCheck(1, "(before the church's doors, a step back)", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(455);
            player.connection.teleport(at.blockX(20) + 1, floorY(455, 20, 14), at.blockZ(14) + 1, 180, 0);
            return true;
        });
        step(10, () -> { });
        serverCheck(1, "(on the stoop at the doors, facing them)", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(455);
            player.connection.teleport(at.blockX(20) + 1, floorY(455, 20, 13) + 1, at.blockZ(13) + 0.6, 180, 0);
            return true;
        });
        // (The screen fading to black first: Headspace.WAY_FADE_TICKS.)
        serverUntil(80, "into the church: inside the CHURCH OF SOMETHING (map 456), still in BLACK SPACE", player -> {
            int map = com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ());
            return map == 456 && com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level());
        });
        serverCheck(1, "the church's inside: BASIL's SOMETHING at the altar, its pews' scribbles, no RED HANDS", player -> {
            var inside = com.omori.omorimod.blackspace.BlackSpaceSequence.onMap(456);
            return inside != null && inside.hands().isEmpty() && inside.key() == null
                    && inside.events().stream().anyMatch(e -> e.name().equals("Something") && e.talks())
                    && inside.events().stream().filter(e -> e.name().equals("Scribble")).count() > 10;
        });
        step(1, () -> {
            var inside = com.omori.omorimod.headspace.Headspace.map(456);
            var model = com.omori.omorimod.headspace.HsBuilt.of(456);
            check("the CHURCH OF SOMETHING built as a model: its far wall's cells (SOMETHING's one), one ladder up it",
                    inside.built && model != null && model.ladders.size() == 1 && inside.onWall(10, 8) && !inside.onWall(10, 14));
            // (OMORI's own events' notes: SOMETHING drawn 64 px lower than its tile, the light 121; BASIL inside it and the
            // RED HANDS that come to be steps only later in its story.)
            check("...what OMORI draws on that wall where OMORI draws it: SOMETHING four blocks down, nothing of later, and not the red light over it (the user's)",
                    inside.shift(10, 8) != null && inside.shift(10, 8)[1] == 4
                            && inside.later(11, 8) && inside.later(9, 8) && inside.later(12, 3) && !inside.later(10, 8) && inside.later(10, 5));
        });
        step(20, com.omori.omorimod.client.BlackSpaceClient::hush);
        commands(1, "gamemode spectator");
        step(1, () -> mc.options.hideGui = true);
        for (int[] view : new int[][]{{10, 46, 180, 0, 2}, {10, 38, 180, 0, 2}, {10, 30, 180, -8, 2}, {10, 25, 180, -20, 2}, {10, 17, 180, -30, 2},
                {10, 15, 180, -55, 2}, {10, 15, 0, 20, 2}, {10, 31, 90, 5, 3}, {10, 31, 270, 5, 3}, {10, 44, 180, 15, 14}, {7, 16, 315, 15, 3},
                {10, 34, 180, -25, 2}, {13, 16, 135, -10, 2}, {10, 40, 180, -5, 22}, {10, 30, 180, 45, 20}, {10, 23, 180, 25, 22},
                {10, 44, 180, 50, 24}, {10, 19, 180, -20, 2}}) {
            serverCheck(1, "the church from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(456);
                player.connection.teleport(at.blockX(view[0]) + 1, floorY(456, view[0], view[1]) - 1 + view[4], at.blockZ(view[1]) + 1, view[2], view[3]);
                return true;
            });
            step(20, () -> screenshot("omoritest_church_" + view[0] + "_" + view[1] + "_" + view[2] + "_" + view[4] + ".png"));
        }
        // BASIL's SOMETHING moving (the user, 2026-12-26), BASIL sunk in it out of sight (2026-12-27): seen from the
        // platform, eight pictures of it over time.
        int[][] moved = new int[8][];
        int[] before = new int[1];
        serverCheck(1, "(on the platform, before SOMETHING)", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(456);
            player.connection.teleport(at.blockX(10) + 1, floorY(456, 10, 15) - 1 + 10, at.blockZ(19) + 1, 180, 0);
            return true;
        });
        step(30, () -> before[0] = com.omori.omorimod.client.BasilSomethingWall.drawnForTests());
        for (int k = 0; k < 8; k++) {
            int n = k;
            step(5, () -> {
                moved[n] = com.omori.omorimod.client.BasilSomethingWall.movingForTests();
                screenshot("omoritest_church_something_" + n + ".png");
            });
        }
        step(1, () -> {
            check("BASIL's SOMETHING drawn moving on the far wall",
                    com.omori.omorimod.client.BasilSomethingWall.drawnForTests() > before[0]);
            check("...both poses of the tendrils taking turns, BASIL sunk in it",
                    java.util.Arrays.stream(moved).anyMatch(f -> f[0] == 0) && java.util.Arrays.stream(moved).anyMatch(f -> f[0] == 1)
                            && java.util.Arrays.stream(moved).allMatch(f -> f[1] == 0 && f[2] == 0));
        });
        step(1, () -> mc.options.hideGui = false);
        // (STRANGER's scene on the landing has its own part, church_stranger: not on this walk up.)
        serverCheck(1, "(STRANGER's scene seen, and STRANGER beaten)", player -> {
            player.setData(com.omori.omorimod.ModAttachments.CHURCH_STRANGER, true);
            player.setData(com.omori.omorimod.ModAttachments.STRANGER_BEATEN, true);
            return true;
        });
        commands(1, "gamemode survival");
        // Up its stairs from the nave, onto its platform (five tiles up).
        serverCheck(1, "(in the nave, at the foot of its stairs)", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(456);
            player.connection.teleport(at.blockX(10) + 1, floorY(456, 10, 25), at.blockZ(25) + 1, 180, 0);
            return true;
        });
        step(10, () -> mc.options.keyUp.setDown(true));
        serverUntil(160, "...walked up them onto its platform", player -> player.onGround()
                && Math.abs(player.getY() - floorY(456, 10, 17)) < 0.01 && floorY(456, 10, 17) - floorY(456, 10, 25) == 10
                && com.omori.omorimod.headspace.Headspace.tileY(456, player.getZ()) < 18.6);
        step(1, () -> mc.options.keyUp.setDown(false));
        // The platform's top goes on over its face beside the stairs (where OMORI draws that face): stood on, not walked off.
        serverCheck(10, "(onto the platform beside its stairs, turned to the aisle below)", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(456);
            player.connection.teleport(at.blockX(7) + 1, floorY(456, 7, 21) + 0.1, at.blockZ(21) + 1, 90, 0);
            return true;
        });
        serverCheck(10, "...stood on, as high as the platform", player -> player.onGround()
                && Math.abs(player.getY() - floorY(456, 10, 17)) < 0.01 && floorY(456, 7, 21) == floorY(456, 10, 17));
        step(1, () -> mc.options.keyUp.setDown(true));
        step(30, () -> mc.options.keyUp.setDown(false));
        serverCheck(5, "...its side not walked off, down into the aisle", player -> Math.abs(player.getY() - floorY(456, 10, 17)) < 0.01
                && com.omori.omorimod.headspace.Headspace.tileX(456, player.getX()) >= 6);
        // The ladder up its far wall: at its foot what BASIL says there (OMORI's scene, stepped on); climbed, as far up as
        // BASIL's SOMETHING hangs; SOMETHING used from there (looked up at: its block on the wall, over the ladder).
        var hung = com.omori.omorimod.blackspace.BlackSpaceSequence.onMap(456).events().stream().filter(e -> e.name().equals("Something")).findFirst().orElseThrow();
        step(1, () -> SceneScreen.speed = 10);
        serverCheck(1, "(on its platform, before the ladder up its far wall; STRANGER to beat still: BASIL's there, not it)", player -> {
            player.setData(com.omori.omorimod.ModAttachments.STRANGER_BEATEN, false);
            var at = com.omori.omorimod.headspace.HsWorld.placement(456);
            player.connection.teleport(at.blockX(10) + 1, floorY(456, 10, 15), at.blockZ(15) + 1, 180, 0);
            return true;
        });
        step(10, () -> mc.options.keyUp.setDown(true));
        serverUntil(240, "...climbed, eight blocks up it: under BASIL's SOMETHING", player -> player.getY() > floorY(456, 10, 14) + 8
                && player.onClimbable());
        serverCheck(1, "(looking up at it)", player -> {
            player.connection.teleport(player.getX(), player.getY(), player.getZ(), 180, -75);
            return true;
        });
        step(10, () -> mc.options.hideGui = true);
        step(3, () -> screenshot("omoritest_church_ladder_top.png"));
        step(1, () -> mc.options.hideGui = false);
        serverCheck(1, "BASIL's SOMETHING used from the ladder's top (its block on the wall, over the ladder)", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(456);
            var inside = com.omori.omorimod.headspace.Headspace.map(456);
            BlockPos pos = new BlockPos(at.blockX(10), at.y() + 1 + inside.wallBase(8), at.blockZ(0) + inside.wallZ());
            var state = player.level().getBlockState(pos);
            double far = player.getEyePosition().distanceTo(Vec3.atCenterOf(pos));
            LOGGER.info("[OMORITEST] SOMETHING's block {} is {} from OMORI's eyes at {}", pos, far, player.position());
            state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.DOWN, pos, false));
            return far < 3 && state.is(com.omori.omorimod.headspace.HeadspaceBlocks.TALK_WALL.get());
        });
        step(8, () -> check("...it says what it says (" + hung.lines().get(0)[1] + ")", sceneLineIs(hung.lines().get(0)[1])));
        step(1, () -> mc.options.keyUp.setDown(false));
        step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        step(1, () -> SceneScreen.speed = 1);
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
        serverUntil(80, "out of the church's doors: on the stoop before the church again (SNOWY HILL), a block over its snow", player ->
                com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 455 && player.onGround()
                        && Math.abs(player.getY() - (floorY(455, 20, 13) + 1)) < 0.05);
        commands(1, "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("church_stranger");
        // (Its fight has its own part, church_stranger_fight: not on this one.)
        step(1, () -> com.omori.omorimod.stranger.StrangerFight.holdForTests = true);
        // STRANGER in the CHURCH OF SOMETHING (the user, 2026-12-27): OMORI walks up onto the landing; the door, and STRANGER
        // in it, "You are finally here."; he walks to the stairs, up them, close; OMORI's knife goes through him (FURIOUS);
        // BASIL comes up out of his SOMETHING and STRANGER goes through OMORI up into him; BASIL shakes, falls, and is a
        // body with STRANGER's skin; OMORI is on the RECITAL STAGE face to face with it, named STRANGER.
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "vastforest church reset",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 19");
        serverCheck(40, "(in SNOWY HILL)", player -> com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 455);
        serverCheck(1, "(in the church, at the foot of its stairs)", player -> {
            com.omori.omorimod.headspace.Headspace.ensure(player.serverLevel(), 456);
            var at = com.omori.omorimod.headspace.HsWorld.placement(456);
            player.connection.teleport(at.blockX(10) + 1, floorY(456, 10, 25), at.blockZ(25) + 1, 180, 0);
            return !com.omori.omorimod.headspace.ChurchStranger.done(player);
        });
        step(80, () -> {
            SceneScreen.speed = 1;
            mc.options.keyUp.setDown(true);
        });
        until(200, "walking up onto the landing: STRANGER's scene", () -> scene() != null
                && com.omori.omorimod.client.ChurchStrangerClient.activeForTests());
        step(1, () -> mc.options.keyUp.setDown(false));
        until(200, "STRANGER in the church's doorway, at the far end of the nave", () -> {
            Vec3 there = com.omori.omorimod.client.ChurchStrangerClient.strangerForTests();
            return there != null && there.z > com.omori.omorimod.headspace.HsWorld.placement(456).blockZ(44);
        });
        until(200, "...\"You are finally here.\"", () -> sceneLineIs("headspace.omori.story.stranger.church.0"));
        step(30, () -> {
            check("...OMORI's eyes turned down the nave to him (" + mc.player.getYRot() + ")",
                    Math.abs(net.minecraft.util.Mth.wrapDegrees(mc.player.getYRot())) < 25);
            screenshot("omoritest_stranger_door.png");
        });
        advance("headspace.omori.story.stranger.church.0");
        // A slow walk (the user's): in two seconds, about seven blocks of the nave.
        Vec3[] walkedFrom = new Vec3[1];
        step(20, () -> walkedFrom[0] = com.omori.omorimod.client.ChurchStrangerClient.strangerForTests());
        step(40, () -> {
            Vec3 there = com.omori.omorimod.client.ChurchStrangerClient.strangerForTests();
            double gone = there == null || walkedFrom[0] == null ? -1 : Math.hypot(there.x - walkedFrom[0].x, there.z - walkedFrom[0].z);
            check("...walking slowly up the nave (" + gone + " blocks in two seconds)", gone > 5 && gone < 9.5);
        });
        until(400, "he comes up to the stairs: \"It is time to put an end to this...\"", () ->
                sceneLineIs("headspace.omori.story.stranger.church.1"));
        step(2, () -> {
            Vec3 there = com.omori.omorimod.client.ChurchStrangerClient.strangerForTests();
            double ty = there == null ? 0 : com.omori.omorimod.headspace.Headspace.tileY(456, there.z);
            check("...at the foot of the stairs (row " + ty + ")", ty > 23 && ty < 26);
            screenshot("omoritest_stranger_stairs.png");
        });
        advance("headspace.omori.story.stranger.church.1");
        serverUntil(300, "he comes up close; OMORI's knife goes through him: OMORI FURIOUS", player ->
                com.omori.omorimod.emotion.EmotionUtil.get(player) == com.omori.omorimod.emotion.Emotion.FURIOUS);
        step(2, () -> {
            Vec3 there = com.omori.omorimod.client.ChurchStrangerClient.strangerForTests();
            // (Almost all the way up: on the stairs just below OMORI, close.)
            check("...close before OMORI, at the stairs' head (" + there + ", OMORI " + mc.player.position() + ")", there != null
                    && Math.hypot(there.x - mc.player.getX(), there.z - mc.player.getZ()) < 2.2
                    && there.y <= mc.player.getY() + 0.1 && there.y > mc.player.getY() - 2.6);
            screenshot("omoritest_stranger_slash.png");
        });
        step(12, () -> screenshot("omoritest_stranger_miss.png"));
        until(200, "...\"What? Did you forget that I don't have a physical body?\"", () ->
                sceneLineIs("headspace.omori.story.stranger.church.2"));
        step(2, () -> screenshot("omoritest_stranger_line2.png"));
        advance("headspace.omori.story.stranger.church.2");
        until(300, "BASIL's SOMETHING: his head comes out of it", () -> {
            int[] cell = com.omori.omorimod.client.BasilSomethingWall.movingForTests();
            return cell[1] == 1 && cell[2] == 2;
        });
        step(40, () -> screenshot("omoritest_basil_head.png"));
        until(300, "...then most of him", () -> {
            int[] cell = com.omori.omorimod.client.BasilSomethingWall.movingForTests();
            return cell[1] == 2 && cell[2] == 0;
        });
        step(30, () -> screenshot("omoritest_basil_most.png"));
        until(300, "...till all of him stands out of the wall, his SOMETHING without him", () -> {
            int[] cell = com.omori.omorimod.client.BasilSomethingWall.movingForTests();
            return com.omori.omorimod.client.ChurchStrangerClient.bodyForTests() != null && cell[1] == 0 && cell[2] == 0;
        });
        step(30, () -> screenshot("omoritest_basil_whole.png"));
        until(300, "\"This won't end as you had expected.\"", () -> sceneLineIs("headspace.omori.story.stranger.church.3"));
        step(10, () -> screenshot("omoritest_stranger_line3.png"));
        advance("headspace.omori.story.stranger.church.3");
        until(300, "he walks on through OMORI", () -> {
            Vec3 there = com.omori.omorimod.client.ChurchStrangerClient.strangerForTests();
            return there != null && Math.hypot(there.x - mc.player.getX(), there.z - mc.player.getZ()) < 0.8;
        });
        step(2, () -> screenshot("omoritest_stranger_through.png"));
        until(400, "...up onto BASIL", () -> {
            Vec3 there = com.omori.omorimod.client.ChurchStrangerClient.strangerForTests();
            return there != null && there.y > floorY(456, 10, 17) + 4;
        });
        step(10, () -> screenshot("omoritest_stranger_on_basil.png"));
        until(300, "...on whom he fades away", () -> com.omori.omorimod.client.ChurchStrangerClient.strangerForTests() == null);
        until(300, "BASIL shakes, harder and harder", () -> com.omori.omorimod.client.ChurchStrangerClient.shakenForTests() > 0.75F);
        step(1, () -> screenshot("omoritest_basil_shaking.png"));
        until(300, "...comes off and falls to the floor", () -> {
            Vec3 body = com.omori.omorimod.client.ChurchStrangerClient.bodyForTests();
            return body != null && body.y < floorY(456, 10, 15) + 0.01;
        });
        step(20, () -> {
            check("...standing as OMORI draws BASIL, not spread as on the wall", com.omori.omorimod.client.ChurchStrangerClient.standingForTests());
            screenshot("omoritest_basil_fallen.png");
        });
        serverUntil(200, "a glitch: in his place a body with STRANGER's skin, named STRANGER", player -> {
            var stranger = com.omori.omorimod.headspace.ChurchStranger.standing();
            return stranger != null && stranger.position().distanceTo(com.omori.omorimod.headspace.ChurchStranger.bodyAt()) < 0.6
                    && stranger.getName().getString().equals("STRANGER");
        });
        step(50, () -> {
            check("...turned with the screen all black, so the change is not seen",
                    com.omori.omorimod.client.ChurchScenes.swappedInTheDarkForTests());
            check("...his eyes glowing red", com.omori.omorimod.client.StrangerEyes.glowingForTests());
            screenshot("omoritest_stranger_body.png");
        });
        until(400, "another glitch: the scene over, OMORI on the RECITAL STAGE", () -> scene() == null
                && com.omori.omorimod.headspace.Headspace.mapAt(mc.player.getX(), mc.player.getY(), mc.player.getZ())
                == com.omori.omorimod.headspace.Headspace.RECITAL_STAGE);
        serverCheck(40, "face to face on its boards: OMORI looking at STRANGER; the scene done", player -> {
            var stranger = com.omori.omorimod.headspace.ChurchStranger.standing();
            Vec3 me = com.omori.omorimod.headspace.ChurchStranger.onStage(com.omori.omorimod.headspace.ChurchStranger.OMORI_X,
                    com.omori.omorimod.headspace.ChurchStranger.FACE_Y);
            Vec3 his = com.omori.omorimod.headspace.ChurchStranger.onStage(com.omori.omorimod.headspace.ChurchStranger.STRANGER_X,
                    com.omori.omorimod.headspace.ChurchStranger.FACE_Y);
            LOGGER.info("[OMORITEST] on the stage at {}, STRANGER at {}", player.position(), stranger == null ? null : stranger.position());
            return player.position().distanceTo(me) < 0.3 && stranger != null && stranger.position().distanceTo(his) < 0.3
                    && com.omori.omorimod.headspace.ChurchStranger.done(player);
        });
        step(20, () -> {
            var seen = mc.level.getPlayerByUUID(com.omori.omorimod.headspace.StrangerPlayer.ID);
            check("...STRANGER seen with his skin, his face in the tab list",
                    seen instanceof net.minecraft.client.player.AbstractClientPlayer drawn
                            && drawn.getSkin().texture().getPath().equals("textures/entity/stranger_skin.png")
                            && mc.getConnection().getPlayerInfo(com.omori.omorimod.headspace.StrangerPlayer.ID) != null
                            && com.omori.omorimod.client.ChurchStrangerClient.noiseForTests());
            screenshot("omoritest_stage_face.png");
        });
        step(1, () -> mc.options.keyPlayerList.setDown(true));
        step(10, () -> screenshot("omoritest_stage_tab.png"));
        step(1, () -> mc.options.keyPlayerList.setDown(false));
        strangersShears(mc);
        // The stage gone back and nothing on it: walked where the music stand was, and far back.
        for (double[] spot : new double[][]{{14.5, 10.5, 180}, {14.5, 1.7, 0}}) {
            serverCheck(1, "(on the boards at " + spot[0] + ", " + spot[1] + ")", player -> {
                Vec3 at = com.omori.omorimod.headspace.ChurchStranger.onStage(spot[0], spot[1]);
                player.connection.teleport(at.x, at.y + 0.1, at.z, (float) spot[2], 10);
                return true;
            });
            serverCheck(60, "...standing on them", player -> player.onGround()
                    && Math.abs(player.getY() - com.omori.omorimod.headspace.ChurchStranger.onStage(spot[0], spot[1]).y) < 0.05);
            step(1, () -> screenshot("omoritest_stage_walk_" + (int) spot[1] + ".png"));
        }
        commands(1, "gamemode spectator");
        step(1, () -> mc.options.hideGui = true);
        // (The stage seen: from its side, from the seats, from high over them, STRANGER close, the curtain, a corner.)
        for (double[] view : new double[][]{{14.5, 16, 180, 0, 3}, {14.5, 22, 180, 8, 6}, {14.5, 30, 180, 20, 16}, {14.5, 0.3, 0, 22, 9}, {3, 3, -65, 28, 18},
                {15.8, 11.9, -90, 5, 1}, {14.5, 12.5, 180, -12, 2}, {4, 18, 225, 12, 8}}) {
            serverCheck(1, "the RECITAL STAGE from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(com.omori.omorimod.headspace.Headspace.RECITAL_STAGE);
                player.connection.teleport(at.blockX(0) + 2 * view[0], at.y() + 1 + view[4], at.blockZ(0) + 2 * view[1],
                        (float) view[2], (float) view[3]);
                return true;
            });
            // (Off the stage's boards the screen waits its four seconds for the place to come before it fades in.)
            step(130, () -> screenshot("omoritest_stage_" + (int) view[0] + "_" + (int) view[1] + "_" + (int) view[4] + ".png"));
        }
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival");
        // Once: back on the church's landing with STRANGER beaten, nothing (not beaten: church_stranger_fight).
        serverCheck(1, "(back on the church's landing, STRANGER beaten)", player -> {
            player.setData(com.omori.omorimod.ModAttachments.STRANGER_BEATEN, true);
            var at = com.omori.omorimod.headspace.HsWorld.placement(456);
            player.connection.teleport(at.blockX(10) + 1, floorY(456, 10, 18), at.blockZ(18) + 1, 180, 0);
            return true;
        });
        step(60, () -> check("once for each OMORI: back on the landing, no scene", scene() == null
                && !com.omori.omorimod.client.ChurchStrangerClient.activeForTests()));
        commands(1, "vastforest church reset");
        serverCheck(5, "/vastforest church reset: to happen again", player -> !com.omori.omorimod.headspace.ChurchStranger.done(player));
        serverCheck(1, "(seen, again)", player -> {
            player.setData(com.omori.omorimod.ModAttachments.CHURCH_STRANGER, true);
            return true;
        });
        commands(1, "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        step(1, () -> com.omori.omorimod.stranger.StrangerFight.holdForTests = false);

        strangersFight(mc);
        strangersPhaseTwo(mc);
        strangersMusic(mc);
        strangersTired(mc);
        strangersDrained(mc);
        strangersLast(mc);
        strangersScene(mc);
        strangersHaul(mc);
        strangersTulips(mc);
        strangersDry(mc);
        strangersSunflowers(mc);
        strangersCocoon(mc);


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
        until(60, "(its film on, seen by its own camera)", () -> mc.screen instanceof com.omori.omorimod.client.DefeatScreen && mc.getCameraEntity() != mc.player);
        step(1, () -> {
            knifeCamera[0] = mc.getCameraEntity();
            // Where the knife really is, read back from what was drawn (StabKnife), and its laser out of its tip.
            com.omori.omorimod.client.StabKnife.measuring = true;
            com.omori.omorimod.client.StabKnife.laser = true;
            // And its cutting edge by another count than StabKnife's own (client/KnifeSparkles' reading of the knife as
            // the game really draws it: the held picture's own edge, the side its blade's heel and its bevel are on).
            com.omori.omorimod.client.KnifeSparkles.watchHeld = true;
        });
        int[] heldBefore = {0};
        step(5, () -> check("a film: no crosshair, no hotbar, nothing over it", com.omori.omorimod.client.Cinematic.playing()));
        // Each moment held still (its time), seen from all round, measured each time: drawn (in its right hand, the blade
        // down); gripped (between both hands, aimed at its chest, its tip just short of it); driven in; on its knees.
        // (The film: what its player sees, its own camera.)
        String[] cameras = {"film", "front", "side", "under", "diagonal", "top"};
        Object[][] moments = {{"drawn", 60F}, {"grip", 90F}, {"back", 96F}, {"in", 100F}, {"knees", 118F}};
        for (Object[] moment : moments) {
            String name = (String) moment[0];
            float time = (Float) moment[1];
            step(1, () -> com.omori.omorimod.client.DefeatClient.timeForTests = time);
            for (String camera : cameras) {
                step(0, () -> com.omori.omorimod.client.CameraFix.cameraOn(switch (camera) {
                    case "film" -> knifeCamera[0];
                    case "front" -> frontCamera();
                    case "side" -> sideCamera();
                    case "under" -> underCamera();
                    case "diagonal" -> diagonalCamera();
                    default -> topCamera();
                }));
                step(0, () -> heldBefore[0] = com.omori.omorimod.client.KnifeSparkles.heldDrawn);
                // (Drawn so, from there, whatever this PC has to do meanwhile.)
                until(60, "(knife " + name + ", " + camera + ": drawn)", () -> com.omori.omorimod.client.KnifeSparkles.heldDrawn > heldBefore[0] + 1
                        && com.omori.omorimod.client.StabKnife.last != null && Math.abs(com.omori.omorimod.client.StabKnife.last.t() - time) < 0.01F);
                step(1, () -> {
                    screenshot("omoritest_knife_" + name + "_" + camera + ".png");
                    // Its true cutting edge (see above), not StabKnife's own word for it: gripped, it must look up (the
                    // user's, 2027-01-01: "el cuchillo se clavo con el filo hacia abajo en vez de hacia arriva"); drawn,
                    // hanging, out from its leg (away from its own middle). Its back there instead is what a wrong side in
                    // StabKnife's constants gives.
                    var trueEdge = new org.joml.Vector3f(com.omori.omorimod.client.KnifeSparkles.heldEdge);
                    var heldHandle = com.omori.omorimod.client.KnifeSparkles.heldHandle;
                    Vec3 knifeEye = mc.gameRenderer.getMainCamera().getPosition();
                    Vec3 fromMiddle = new Vec3(knifeEye.x + heldHandle.x - mc.player.getX(), 0, knifeEye.z + heldHandle.z - mc.player.getZ()).normalize();
                    double outFromLeg = trueEdge.x * fromMiddle.x + trueEdge.z * fromMiddle.z;
                    LOGGER.info("[OMORITEST] knife {} {}: its true cutting edge looks ({}, {}, {}), {} of it out from its middle", name, camera,
                            trueEdge.x, trueEdge.y, trueEdge.z, outFromLeg);
                    check("knife " + name + " (" + camera + "): read as the game drew it just now",
                            com.omori.omorimod.client.KnifeSparkles.heldDrawn > heldBefore[0]);
                    if (name.equals("drawn")) {
                        // (Its hand hangs a little before its side, so "from its middle to its handle" is not quite the way its
                        // edge is meant to look, square out from its side: about three quarters of it is that way when it is
                        // right, as much the other way when it is its back that is out.)
                        check("knife drawn (" + camera + "): its true cutting edge (its heel's and bevel's side) out from its leg (" + outFromLeg + " of it that way)",
                                outFromLeg > 0.5);
                    } else {
                        // (Its blade aslant before its chest, its edge is as far up as that lets it: most so driven in, bent over it.)
                        check("knife " + name + " (" + camera + "): its true cutting edge (its heel's and bevel's side) up (" + trueEdge.y + " of it)",
                                trueEdge.y > (name.equals("grip") ? 0.65F : name.equals("back") ? 0.55F : 0.9F));
                    }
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
                    // Its edge: gripped, up (as far as its blade lets it: its flat upright); drawn, hanging, out from its leg.
                    check("knife " + name + " (" + camera + "): its edge " + (name.equals("drawn") ? "out from its leg" : "up")
                            + " (" + measured.edgeOff() + " deg off; " + measured.edgeUp() + " deg from straight up)", measured.edgeOff() < 1);
                    switch (name) {
                        case "drawn" -> check("knife drawn (" + camera + "): in its one hand, hanging " + measured.downAngle() + " deg off straight down",
                                measured.gripped() == 0 && Math.abs(measured.downAngle() - 6.84F) < 0.5F);
                        case "in", "knees" -> {
                            check("knife " + name + " (" + camera + "): aimed at its chest (" + measured.aimError() + " deg off)", measured.aimError() < 0.3F);
                            check("knife " + name + " (" + camera + "): in its chest " + measured.tipDepth() + " px", measured.tipDepth() > 1F && measured.tipDepth() < 3F);
                            check("knife " + name + " (" + camera + "): its fists side by side on it (" + measured.handsGap() + " px apart)",
                                    measured.handsGap() > 2.9F && measured.handsGap() < 4.1F);
                        }
                        default -> {
                            check("knife " + name + " (" + camera + "): gripped with both hands", measured.gripped() == 1);
                            check("knife " + name + " (" + camera + "): aimed at its chest (" + measured.aimError() + " deg off)", measured.aimError() < 0.3F);
                            check("knife " + name + " (" + camera + "): its tip just short of its chest (" + measured.tipDepth() + " px)",
                                    name.equals("back") ? measured.tipDepth() < -1.2F && measured.tipDepth() > -2
                                            : measured.tipDepth() < -0.3F && measured.tipDepth() > -1);
                            check("knife " + name + " (" + camera + "): its fists side by side on it (" + measured.handsGap() + " px apart)",
                                    measured.handsGap() > 2.9F && measured.handsGap() < 4.1F);
                        }
                    }
                });
            }
            step(0, () -> com.omori.omorimod.client.CameraFix.cameraOn(knifeCamera[0]));
        }
        step(1, () -> {
            com.omori.omorimod.client.DefeatClient.timeForTests = null;
            com.omori.omorimod.client.StabKnife.measuring = false;
            com.omori.omorimod.client.StabKnife.laser = false;
            com.omori.omorimod.client.KnifeSparkles.watchHeld = false;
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
        step(20, () -> SceneScreen.speed = 10);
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
        step(1, () -> SceneScreen.speed = 1);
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
        // Not omori: JUICE = max health (20); eating gives back the food's hunger points alone, not its saturation (the user's:
        // "haz que no se tenga en cuenta la saturacion solo el hambre que de el alimento": a golden apple 4, not 4 + 9.6).
        // (Its eyes up at the sky to eat: run by itself, someone may be standing right before it, and its use key would be that
        // one's instead of its food's.)
        commands(1, "class @s none", "item replace entity @s hotbar.0 with minecraft:golden_apple", "juice @s set 2", "tp @s 1000 -60 1000 0 -80");
        serverCheck(1, "not omori: JUICE max = max health", player -> JuiceUtil.get(player).max() == 20
                && JuiceUtil.get(player).current() == 2);
        step(1, () -> {
            if (mc.screen != null) {
                mc.setScreen(null);
            }
            selectSlot(0);
        });
        step(3, () -> mc.options.keyUse.setDown(true));
        step(12, () -> LOGGER.info("[OMORITEST] juice: eating: {} (before its eyes: {})", mc.player.isUsingItem(),
                mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit ? hit.getEntity().getType().toShortString() : mc.hitResult == null ? "nothing" : mc.hitResult.getType()));
        step(40, () -> mc.options.keyUse.setDown(false));
        serverCheck(5, "eating a golden apple: JUICE 2 + 4 = 6 (its hunger points; its saturation not counted)", player -> JuiceUtil.get(player).current() == 6);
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
                {29, 505, 2525, -13, 3030, 31}, {37, 606, 4141, -17, 7070, 41}, {43, 707, 5353, -19, 1919, 47}, {53, 808, 6464, -23, 2929, 59},
                // (The DEEP WELL's.)
                {61, 909, 7575, -29, 3939, 67}, {71, 1010, 8686, -31, 4949, 73}, {79, 1111, 9797, -37, 5959, 83}, {89, 1212, 1088, -41, 6969, 97}};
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
        // (With no charm, and the SHINY KNIFE: the RED one has DEFENSE of its own.)
        commands(2, "difficulty normal", "class @s omori", "gamemode survival", "effect clear @s", "charm @s equip none", "omoriknife set shiny_knife",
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
                float expected = com.omori.omorimod.foe.OmoriFoe.through(meant, (float) stats.defense(), omoriDefense);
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
                float expected = com.omori.omorimod.foe.OmoriFoe.through(com.omori.omorimod.something.SomethingKind.SOMETHING_IN_THE_DARK.share() * (float) stats.heart(),
                        (float) stats.defense(), (float) (stats.defense() * com.omori.omorimod.stats.EmotionEffects.of(emotion).defense()))
                        * (float) com.omori.omorimod.stats.EmotionEffects.damageTaken(emotion);
                float lost = hp - player.getHealth(), juiceLost = juiceHad - com.omori.omorimod.juice.JuiceUtil.get(player).current();
                LOGGER.info("[OMORITEST] the fear hits OMORI {}: {} HEART + {} JUICE (OMORI's formula {})", emotion, lost, juiceLost, expected);
                // (SAD: its share from JUICE, rounded up to whole points.)
                float all = lost + juiceLost;
                return all >= expected * 0.79F && all <= expected * 1.21F + 1;
            });
        }
        serverCheck(1, "a small spider of level 40 on OMORIs of other levels: a few levels change its hit a little, not nearly all of it", player -> {
            var spider = com.omori.omorimod.spider.SpiderEntities.SMALL.get().create(player.serverLevel());
            spider.setOmoriLevel(40);
            com.omori.omorimod.emotion.EmotionUtil.forceAndSync(player, com.omori.omorimod.emotion.Emotion.NEUTRAL);
            float[] took = new float[51];
            for (int level : new int[]{20, 30, 36, 40, 44, 50}) {
                com.omori.omorimod.exp.OmoriExp.setLevelAndSync(player, level);
                com.omori.omorimod.stats.OmoriStatsApplier.apply(player, false);
                took[level] = spider.damageTo(player);
                LOGGER.info("[OMORITEST] a level 40 small spider on a level {} OMORI: {} of {} HEART", level, took[level], player.getMaxHealth());
            }
            spider.discard();
            com.omori.omorimod.exp.OmoriExp.setLevelAndSync(player, 45);
            com.omori.omorimod.stats.OmoriStatsApplier.apply(player, false);
            return took[44] > took[40] * 0.8F && took[44] < took[40] && took[50] > took[40] * 0.6F && took[36] > took[40] && took[36] < took[40] * 1.25F;
        });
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
                float expected = com.omori.omorimod.foe.OmoriFoe.through(com.omori.omorimod.glitch.GlitchKind.SHADY_MOLE.share() * (float) its.heart(),
                        (float) its.defense(), (float) mine.defense()) * (float) com.omori.omorimod.stats.EmotionEffects.damageTaken(emotion);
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
            return ok && Math.abs(took[1] / took[0] - 1.25F) < 0.02F && Math.abs(took[2] / took[0] - 0.9F) < 0.06F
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
                // Its hanging cords, each ending in its black hand (stubs of the house built before hung bare).
                serverCheck(5, "heights: every hanging cord ends in its hand", player -> {
                    var level = player.serverLevel();
                    var cord = com.omori.omorimod.fear.FearArenaBlocks.CORD.get();
                    var end = com.omori.omorimod.fear.FearArenaBlocks.CORD_END.get();
                    int cords = 0, bare = 0;
                    for (int x = (int) Math.floor(arena.x) - 12; x <= arena.x + 12; x++) {
                        for (int z = -7; z <= 62; z++) {
                            net.minecraft.world.level.block.state.BlockState lowest = null;
                            for (int y = 95; y <= 210 && lowest == null; y++) {
                                var state = level.getBlockState(new net.minecraft.core.BlockPos(x, y, z));
                                lowest = state.is(cord) || state.is(end) ? state : null;
                            }
                            if (lowest != null) {
                                cords++;
                                bare += lowest.is(end) ? 0 : 1;
                            }
                        }
                    }
                    LOGGER.info("[OMORITEST] ran cords: {}, {} without a hand", cords, bare);
                    return cords > 20 && bare == 0;
                });
            }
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

        NeoForge.EVENT_BUS.addListener(OmoriTestMod::onClientTick);
        NeoForge.EVENT_BUS.addListener(OmoriTestMod::skipExperimentalWarning);
        NeoForge.EVENT_BUS.addListener(OmoriTestMod::quietAway);
    }
}
