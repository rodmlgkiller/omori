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
import static com.omori.omoritest.CoreTests.*;

/**
 * The test mod's sections (OmoriTestMod: its steps and its checks are there, and what its sections share): the ladder's
 * story and TV GIRL: her house, her EXECUTOR and its hacks, her stream, her monitors; KITE KID and the kite; what is
 * kept and lost.
 */
final class TvGirlTests {

    private TvGirlTests() {
    }

    static void sectionsFive(Minecraft mc) {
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
        step(1, () -> SceneScreen.speed = 1);
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral", "vastforest unlock all", "mari reset",
                "fear @s heights afraid", "fear @s heights afraid world", "effect give @s minecraft:resistance 900 4 true");
        serverCheck(1, "(its story to come; OBSERVE not known)", player -> {
            com.omori.omorimod.headspace.LadderStory.reset(player.server);
            com.omori.omorimod.skill.SkillUtil.revoke(player, com.omori.omorimod.skill.Skill.OBSERVE);
            // (No REMOTE EXECUTOR of TV GIRL's yet, whatever the world has: with it she says something else in the end.)
            int had = PocketUtil.get(player).count(PocketItem.REMOTE_EXECUTOR);
            if (had > 0) {
                PocketUtil.add(player, PocketItem.REMOTE_EXECUTOR, -had);
            }
            com.omori.omorimod.tvgirl.RemoteExecutor.set(player, com.omori.omorimod.tvgirl.ExecutorData.EMPTY);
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
        // (Getting up takes it six ticks, still meanwhile: client/SitClient.)
        step(1, () -> mc.options.keyLeft.setDown(true));
        step(14, () -> mc.options.keyLeft.setDown(false));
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
        step(1, () -> SceneScreen.speed = 1);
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
        step(1, () -> SceneScreen.speed = 10);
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
        step(1, () -> SceneScreen.speed = 1);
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
        step(1, () -> SceneScreen.speed = 10);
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
        kiteKid(mc);
        tvStream(mc);
        kiteMari(mc);
    }

    /**
     * KITE KID, corrupted, up on his island over PINWHEEL FOREST (kitekid/): at its edge, his back to it, KID'S KITE out
     * over the drop on its string; walked up to, he glitches, turns round and runs at OMORI (its eyes held on him), the
     * kite's string snapping; his bar, as strong as OMORI, "Fade" playing. Each of his skills, told to him one at a time
     * (holdForTests): his blow, wound up first; his RUSH, its line on the ground, hitting OMORI on it, missing OMORI once it
     * steps aside; dizzy after it; BRAG (HAPPY), and BRAG stopped by two hits (stunned); glitched kites out of tears in the
     * air; KID'S KITE's FLY (its shadow under OMORI, set, then down on it); REPAIR. Everyone gone: back at the edge, whole.
     * Back near him: again. Beaten: his kites down, OMORI's EXP and CLAMS as his, glitched out and gone, a LOST DATA left.
     */
    /** OMORI's eyes on KITE KID (client side), a little over his middle. */
    static void lookAtKiteKid(Minecraft mc) {
        var kids = mc.level.getEntitiesOfClass(com.omori.omorimod.kitekid.KiteKidEntity.class, mc.player.getBoundingBox().inflate(48));
        if (kids.isEmpty()) {
            return;
        }
        Vec3 eye = mc.player.getEyePosition(), at = kids.get(0).position().add(0, 1.2, 0);
        double dx = at.x - eye.x, dy = at.y - eye.y, dz = at.z - eye.z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)), pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        mc.player.setYRot(yaw);
        mc.player.setXRot(pitch);
        mc.player.yRotO = yaw;
        mc.player.xRotO = pitch;
    }

    /** A camera beside OMORI and KITE KID (to one side of the line between them, {@code up} high), on both of them. */
    static void kiteKidShot(Minecraft mc, double up, double aside) {
        var kids = mc.level.getEntitiesOfClass(com.omori.omorimod.kitekid.KiteKidEntity.class, mc.player.getBoundingBox().inflate(48));
        Vec3 omori = mc.player.position(), kid = kids.isEmpty() ? omori.add(0, 0, -4) : kids.get(0).position();
        Vec3 middle = omori.lerp(kid, 0.5), along = kid.subtract(omori).multiply(1, 0, 1);
        Vec3 side = along.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : new Vec3(-along.z, 0, along.x).normalize();
        cameraAt(middle.add(side.scale(aside)).add(0, up, 0), middle.add(0, 1, 0));
    }

    static void kiteKid(Minecraft mc) {
        section("kite_kid");
        Vec3 spot = com.omori.omorimod.kitekid.KiteKidFight.spot();
        float[] heart = {0}, before = {0};
        int[] exp = {0}, clams = {0};
        Vec3[] fell = {null};
        java.util.function.Function<ServerPlayer, com.omori.omorimod.kitekid.KiteKidEntity> kid =
                player -> com.omori.omorimod.kitekid.KiteKidFight.kid(player.serverLevel());
        java.util.function.Function<ServerPlayer, com.omori.omorimod.kitekid.FlyingKite> kite =
                player -> com.omori.omorimod.kitekid.KiteKidFight.kidsKite(player.serverLevel());
        int y = HsWorld.placement(com.omori.omorimod.kitekid.KiteKidFight.MAP).y() + 1;
        step(1, () -> SceneScreen.speed = 10);
        // (Commands quiet: no lines of theirs over the screenshots.)
        commands(1, "gamerule sendCommandFeedback false", "class @s omori", "gamemode survival", "difficulty normal", "effect clear @s",
                "emotion @s neutral", "mari reset", "clear @s", "omoriexp @s level 10", "time set day", "weather clear", "vastforest unlock all",
                "kitekid @s reset");
        // ("Mari?" at her picnic, not following OMORI: her lines over the screen when a fight is over.)
        serverCheck(5, "(\"Mari?\" not with OMORI)", player -> {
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
        serverCheck(1, "(he does what he picks; nothing told yet)", player -> {
            com.omori.omorimod.kitekid.KiteKidEntity.holdForTests = false;
            com.omori.omorimod.kitekid.KiteKidEntity.forceForTests = null;
            com.omori.omorimod.kitekid.FlyingKite.holdForTests = false;
            com.omori.omorimod.kitekid.FlyingKite.forceForTests = null;
            return !com.omori.omorimod.kitekid.KiteKidFight.beatenBy(player);
        });
        // Up on his island (map 100), 16 blocks south of him, looking his way.
        commands(1, forestTp(com.omori.omorimod.kitekid.KiteKidFight.MAP, 14.5F, 15, y, 180, 4));
        serverUntil(200, "KITE KID at the edge of his island (map 100: 15, 7), his back to it; KID'S KITE out over the drop on its string", player -> {
            var k = kid.apply(player);
            var kt = kite.apply(player);
            return k != null && k.state() == com.omori.omorimod.kitekid.KiteKidEntity.State.IDLE && k.position().distanceTo(spot) < 0.6
                    && Math.abs(net.minecraft.util.Mth.wrapDegrees(k.getYRot() - 180)) < 1 && kt != null && kt.tether() == k.getId() && kt.getZ() < spot.z - 4;
        });
        step(1, () -> mc.gui.getChat().clearMessages(false));
        step(20, () -> screenshot("omoritest_kitekid_edge.png"));
        // (From behind him, a little to the west of the pinwheels: him at the edge, his kite out over the drop.)
        step(1, () -> cameraAt(spot.add(-4, 3, 8), spot.add(0.5, 3, -4)));
        step(15, () -> screenshot("omoritest_kitekid_edge_side.png"));
        step(1, () -> cameraAt(null, null));
        // Walking up to him.
        step(5, () -> mc.options.keyUp.setDown(true));
        until(200, "walked up to him: OMORI's eyes held on him (a fear showing itself)", com.omori.omorimod.client.FearRevealClient::playing);
        step(1, () -> mc.options.keyUp.setDown(false));
        serverCheck(1, "...he glitches where he stands, his back still to OMORI", player -> {
            var k = kid.apply(player);
            return k != null && k.state() == com.omori.omorimod.kitekid.KiteKidEntity.State.REVEAL
                    && Math.abs(net.minecraft.util.Mth.wrapDegrees(k.getYRot() - 180)) < 1;
        });
        step(6, () -> screenshot("omoritest_kitekid_glitching.png"));
        serverUntil(40, "...he turns round to OMORI", player -> {
            var k = kid.apply(player);
            return k != null && Math.abs(net.minecraft.util.Mth.wrapDegrees(k.getYRot() - k.yawToForTests(player.position()))) < 20;
        });
        step(3, () -> screenshot("omoritest_kitekid_turned.png"));
        until(20, "...saying something over him: nonsense, glitched (scrambled letters in it)", () -> {
            var kids = mc.level.getEntitiesOfClass(com.omori.omorimod.kitekid.KiteKidEntity.class, mc.player.getBoundingBox().inflate(48));
            Component line = kids.isEmpty() ? null : com.omori.omorimod.client.OverheadLines.lineForTests(kids.get(0).getId());
            return line != null && line.getContents() instanceof TranslatableContents t && t.getKey().startsWith("kitekid.omori.noise.")
                    && line.getString().contains("§k") && com.omori.omorimod.client.OverheadLines.typed(kids.get(0).getId()) > 0;
        });
        step(4, () -> screenshot("omoritest_kitekid_babble.png"));
        serverUntil(40, "...and runs at it, KID'S KITE's string snapped (it comes too)", player -> {
            var k = kid.apply(player);
            var kt = kite.apply(player);
            return k != null && kt != null && kt.tether() < 0 && k.getDeltaMovement().horizontalDistance() > 0.15;
        });
        step(6, () -> screenshot("omoritest_kitekid_running.png"));
        serverUntil(80, "...the fight: hittable, as strong as OMORI (level 10), up close", player -> {
            var k = kid.apply(player);
            return k != null && k.state() == com.omori.omorimod.kitekid.KiteKidEntity.State.FIGHT && !k.isInvulnerable() && k.omoriLevel() == 10
                    && k.distanceTo(player) < 4;
        });
        until(60, "...his bar on the screen (a fear's)", () -> net.minecraft.Util.getMillis() - com.omori.omorimod.client.FearBossBars.lastDrawn < 500);
        until(100, "...\"Fade\" playing (OMORI's battle theme against the lesser SOMETHINGS)", com.omori.omorimod.client.kitekid.KiteKidClient::fadePlaying);
        step(1, () -> lookAtKiteKid(mc));
        step(4, () -> screenshot("omoritest_kitekid_fight.png"));
        step(1, () -> kiteKidShot(mc, 3, 7));
        step(4, () -> screenshot("omoritest_kitekid_fight_side.png"));
        step(1, () -> cameraAt(null, null));
        // His skills, one at a time.
        serverCheck(1, "(he and his kites do only what they are told now: what they were doing left off, no glitched kites)", player -> {
            com.omori.omorimod.kitekid.KiteKidEntity.holdForTests = true;
            com.omori.omorimod.kitekid.FlyingKite.holdForTests = true;
            kid.apply(player).calmForTests();
            if (kite.apply(player) != null) {
                kite.apply(player).calmForTests();
            }
            com.omori.omorimod.kitekid.KiteKidFight.glitchedKites(player.serverLevel()).forEach(net.minecraft.world.entity.Entity::discard);
            return true;
        });
        serverCheck(30, "(OMORI's HEART full, him 2 blocks off) ATTACK", player -> {
            var k = kid.apply(player);
            Vec3 p = player.position(), way = k.position().subtract(p).multiply(1, 0, 1).normalize();
            k.moveTo(p.x + way.x * 2, k.getY(), p.z + way.z * 2, k.getYRot(), 0);
            player.setHealth(player.getMaxHealth());
            heart[0] = player.getHealth();
            com.omori.omorimod.kitekid.KiteKidEntity.forceForTests = com.omori.omorimod.kitekid.KiteKidEntity.Action.SWIPE;
            return true;
        });
        serverUntil(20, "...he winds up a blow (red)", player -> kid.apply(player).action() == com.omori.omorimod.kitekid.KiteKidEntity.Action.SWIPE);
        step(1, () -> kiteKidShot(mc, 2.5, 5));
        step(3, () -> screenshot("omoritest_kitekid_swipe.png"));
        step(1, () -> cameraAt(null, null));
        serverUntil(40, "...the blow: OMORI hit, about 12% of its HEART (his ATTACK)", player -> {
            float lost = heart[0] - player.getHealth();
            return lost > 4 && lost < 16;
        });
        // (Along a clear way across the island: column 17, rows 13 to 19, nothing in it; the picnic's fruit, at 15, 12, is
        // a wall he would run into, as anything is.)
        HsWorld.Placement island = HsWorld.placement(com.omori.omorimod.kitekid.KiteKidFight.MAP);
        Vec3 rushOmori = new Vec3(island.blockX(17) + 1.0, y, island.blockZ(17) + 1.0), rushKid = new Vec3(island.blockX(17) + 1.0, y, island.blockZ(13) + 1.0);
        serverCheck(30, "(OMORI's HEART full, him 8 blocks off, nothing between them) RUSH", player -> {
            var k = kid.apply(player);
            player.teleportTo(rushOmori.x, rushOmori.y, rushOmori.z);
            k.moveTo(rushKid.x, rushKid.y, rushKid.z, 0, 0);
            Vec3 p = rushOmori;
            LOGGER.info("[OMORITEST] rush from {} at OMORI {}", k.position(), p);
            // (What stands in the way, if anything: blocks with a shape over the floor between them.)
            for (int bx = net.minecraft.util.Mth.floor(Math.min(p.x, k.getX())) - 1; bx <= net.minecraft.util.Mth.floor(Math.max(p.x, k.getX())) + 1; bx++) {
                for (int bz = net.minecraft.util.Mth.floor(Math.min(p.z, k.getZ())) - 1; bz <= net.minecraft.util.Mth.floor(Math.max(p.z, k.getZ())) + 1; bz++) {
                    for (int by = net.minecraft.util.Mth.floor(p.y); by <= net.minecraft.util.Mth.floor(p.y) + 2; by++) {
                        BlockPos at = new BlockPos(bx, by, bz);
                        var state = player.serverLevel().getBlockState(at);
                        var shape = state.getCollisionShape(player.serverLevel(), at);
                        if (!shape.isEmpty()) {
                            LOGGER.info("[OMORITEST] in the way: {} {} {}", at, state, shape.bounds());
                        }
                    }
                }
            }
            player.setHealth(player.getMaxHealth());
            heart[0] = player.getHealth();
            com.omori.omorimod.kitekid.KiteKidEntity.forceForTests = com.omori.omorimod.kitekid.KiteKidEntity.Action.RUSH_AIM;
            return true;
        });
        serverUntil(20, "...he stops and aims at OMORI: a red line on the ground", player -> kid.apply(player).action() == com.omori.omorimod.kitekid.KiteKidEntity.Action.RUSH_AIM);
        step(1, () -> kiteKidShot(mc, 9, 5));
        step(5, () -> screenshot("omoritest_kitekid_rush_aim.png"));
        serverUntil(30, "...his way set (the line steady)", player -> kid.apply(player).aimSet());
        step(2, () -> screenshot("omoritest_kitekid_rush_set.png"));
        step(1, () -> cameraAt(null, null));
        serverUntil(40, "...he rushes along it: OMORI, standing on it, hit (about 18%)", player -> {
            float lost = heart[0] - player.getHealth();
            return lost > 7 && lost < 23;
        });
        serverUntil(40, "...dizzy after it", player -> {
            LOGGER.info("[OMORITEST] rush stopped: {}; OMORI at {}, HEART {} of {}", com.omori.omorimod.kitekid.KiteKidEntity.lastRushStopForTests,
                    player.position(), player.getHealth(), heart[0]);
            return kid.apply(player).action() == com.omori.omorimod.kitekid.KiteKidEntity.Action.DIZZY;
        });
        step(1, () -> lookAtKiteKid(mc));
        step(5, () -> screenshot("omoritest_kitekid_dizzy.png"));
        serverUntil(60, "(dizzy no more)", player -> kid.apply(player).action() == com.omori.omorimod.kitekid.KiteKidEntity.Action.NONE);
        serverCheck(20, "(OMORI's HEART full) RUSH again, him 8 blocks off along the same clear way", player -> {
            var k = kid.apply(player);
            player.teleportTo(rushOmori.x, rushOmori.y, rushOmori.z);
            k.moveTo(rushKid.x, rushKid.y, rushKid.z, 0, 0);
            player.setHealth(player.getMaxHealth());
            heart[0] = player.getHealth();
            com.omori.omorimod.kitekid.KiteKidEntity.forceForTests = com.omori.omorimod.kitekid.KiteKidEntity.Action.RUSH_AIM;
            return true;
        });
        serverUntil(40, "...his way set", player -> kid.apply(player).aimSet());
        serverCheck(1, "...OMORI steps 3 blocks aside, off his line (to a side where nothing is: not into a tree)", player -> {
            Vec3 way = Vec3.directionFromRotation(0, kid.apply(player).aim());
            for (int side : new int[]{1, -1}) {
                Vec3 to = player.position().add(way.z * 3 * side, 0, -way.x * 3 * side);
                if (player.serverLevel().noCollision(player, player.getBoundingBox().move(to.subtract(player.position())))) {
                    player.teleportTo(to.x, to.y, to.z);
                    return true;
                }
            }
            return false;
        });
        serverUntil(40, "...he rushes by: OMORI unhurt (seen coming, out of the way)", player ->
                kid.apply(player).action() == com.omori.omorimod.kitekid.KiteKidEntity.Action.DIZZY && player.getHealth() == heart[0]);
        serverUntil(60, "(dizzy no more)", player -> kid.apply(player).action() == com.omori.omorimod.kitekid.KiteKidEntity.Action.NONE);
        serverCheck(10, "BRAG", player -> {
            com.omori.omorimod.kitekid.KiteKidEntity.forceForTests = com.omori.omorimod.kitekid.KiteKidEntity.Action.BRAG;
            return true;
        });
        serverUntil(20, "...bragging (OMORI's \"HA!\"), hopping", player -> kid.apply(player).action() == com.omori.omorimod.kitekid.KiteKidEntity.Action.BRAG);
        step(1, () -> kiteKidShot(mc, 3, 6));
        step(9, () -> screenshot("omoritest_kitekid_brag.png"));
        step(1, () -> cameraAt(null, null));
        serverUntil(40, "...done: HAPPY", player -> kid.apply(player).action() == com.omori.omorimod.kitekid.KiteKidEntity.Action.NONE
                && EmotionUtil.get(kid.apply(player)) == Emotion.HAPPY);
        serverCheck(10, "BRAG again", player -> {
            com.omori.omorimod.kitekid.KiteKidEntity.forceForTests = com.omori.omorimod.kitekid.KiteKidEntity.Action.BRAG;
            return true;
        });
        serverUntil(20, "...bragging", player -> kid.apply(player).action() == com.omori.omorimod.kitekid.KiteKidEntity.Action.BRAG);
        serverCheck(4, "...OMORI hits him twice meanwhile", player -> {
            var k = kid.apply(player);
            for (int i = 0; i < 2; i++) {
                k.invulnerableTime = 0;
                k.hurt(player.damageSources().playerAttack(player), 2);
            }
            return true;
        });
        serverUntil(10, "...stunned: no happier (HAPPY still, not ECSTATIC)", player -> kid.apply(player).action() == com.omori.omorimod.kitekid.KiteKidEntity.Action.STUNNED
                && EmotionUtil.get(kid.apply(player)) == Emotion.HAPPY);
        step(1, () -> kiteKidShot(mc, 2.5, 5));
        step(3, () -> screenshot("omoritest_kitekid_stunned.png"));
        step(1, () -> cameraAt(null, null));
        serverUntil(40, "(stunned no more)", player -> kid.apply(player).action() == com.omori.omorimod.kitekid.KiteKidEntity.Action.NONE);
        serverCheck(10, "his kites called", player -> {
            com.omori.omorimod.kitekid.KiteKidEntity.forceForTests = com.omori.omorimod.kitekid.KiteKidEntity.Action.CALL;
            return true;
        });
        serverUntil(20, "...the air tearing about OMORI", player -> kid.apply(player).action() == com.omori.omorimod.kitekid.KiteKidEntity.Action.CALL);
        step(1, () -> kiteKidShot(mc, 5, 9));
        step(9, () -> screenshot("omoritest_kitekid_call.png"));
        serverUntil(40, "...two glitched kites out of it", player -> com.omori.omorimod.kitekid.KiteKidFight.glitchedKites(player.serverLevel()).size() == 2);
        step(15, () -> screenshot("omoritest_kitekid_kites.png"));
        step(1, () -> cameraAt(null, null));
        serverCheck(10, "(OMORI's HEART full) KID'S KITE's FLY", player -> {
            player.setHealth(player.getMaxHealth());
            heart[0] = player.getHealth();
            com.omori.omorimod.kitekid.FlyingKite.forceForTests = com.omori.omorimod.kitekid.FlyingKite.Move.FLY_UP;
            return true;
        });
        serverUntil(60, "...up out of sight: its shadow on the ground under OMORI, following it", player -> {
            var kt = kite.apply(player);
            return kt != null && kt.move() == com.omori.omorimod.kitekid.FlyingKite.Move.SHADOW
                    && kt.shadow().multiply(1, 0, 1).distanceTo(player.position().multiply(1, 0, 1)) < 1.2 && kt.getY() > player.getY() + 8;
        });
        // (From up behind OMORI: its shadow under it.)
        step(1, () -> cameraAt(mc.player.position().add(3.5, 7, 3.5), mc.player.position()));
        step(9, () -> screenshot("omoritest_kitekid_shadow.png"));
        serverUntil(60, "...set (ringed red)", player -> kite.apply(player).move() == com.omori.omorimod.kitekid.FlyingKite.Move.LOCK);
        step(5, () -> screenshot("omoritest_kitekid_shadow_set.png"));
        serverUntil(60, "...FLY 2: down on OMORI, standing in it (about 20%), then lying there", player -> {
            float lost = heart[0] - player.getHealth();
            return kite.apply(player).move() == com.omori.omorimod.kitekid.FlyingKite.Move.GROUNDED && lost > 8 && lost < 26;
        });
        step(4, () -> screenshot("omoritest_kitekid_slam.png"));
        step(1, () -> cameraAt(null, null));
        serverCheck(40, "(KID'S KITE down to a third) REPAIR", player -> {
            var kt = kite.apply(player);
            kt.setHealth(kt.getMaxHealth() / 3);
            before[0] = kt.getHealth();
            com.omori.omorimod.kitekid.KiteKidEntity.forceForTests = com.omori.omorimod.kitekid.KiteKidEntity.Action.REPAIR;
            return true;
        });
        serverUntil(20, "...mending it", player -> kid.apply(player).action() == com.omori.omorimod.kitekid.KiteKidEntity.Action.REPAIR);
        step(1, () -> kiteKidShot(mc, 4, 8));
        step(14, () -> screenshot("omoritest_kitekid_repair.png"));
        step(1, () -> cameraAt(null, null));
        serverUntil(60, "...mended: a quarter of its HEART back", player -> {
            var kt = kite.apply(player);
            return kt.getHealth() >= before[0] + kt.getMaxHealth() * 0.24F;
        });
        // Everyone gone: over.
        commands(1, forestTp(com.omori.omorimod.kitekid.KiteKidFight.MAP, 9.5F, 40, y, 0, 0));
        serverUntil(160, "OMORI gone (far down the island): he is back at the edge, whole, his back to it; KID'S KITE on its string; no glitched kites", player -> {
            var k = kid.apply(player);
            var kt = kite.apply(player);
            return k != null && k.state() == com.omori.omorimod.kitekid.KiteKidEntity.State.IDLE && k.getHealth() == k.getMaxHealth()
                    && k.position().distanceTo(spot) < 0.6 && kt != null && kt.tether() == k.getId()
                    && com.omori.omorimod.kitekid.KiteKidFight.glitchedKites(player.serverLevel()).isEmpty();
        });
        commands(1, forestTp(com.omori.omorimod.kitekid.KiteKidFight.MAP, 14.5F, 12, y, 180, 4));
        serverUntil(40, "back near him: he turns round again", player -> kid.apply(player).state() == com.omori.omorimod.kitekid.KiteKidEntity.State.REVEAL);
        serverUntil(100, "...and the fight again", player -> kid.apply(player).state() == com.omori.omorimod.kitekid.KiteKidEntity.State.FIGHT);
        // Beaten.
        serverCheck(10, "OMORI beats him", player -> {
            var k = kid.apply(player);
            exp[0] = com.omori.omorimod.exp.OmoriExp.getTotal(player);
            clams[0] = com.omori.omorimod.clams.ClamsUtil.get(player);
            fell[0] = k.position();
            k.setHealth(1);
            k.invulnerableTime = 0;
            k.hurt(player.damageSources().playerAttack(player), 50);
            return !k.isAlive();
        });
        serverCheck(1, "...his kites down too", player -> kite.apply(player) == null
                && com.omori.omorimod.kitekid.KiteKidFight.glitchedKites(player.serverLevel()).isEmpty());
        serverCheck(1, "...OMORI got what OMORI's KITE KID gave: 1000 EXP, his CLAMS (350 and a foe's); beaten (never there for it again)", player -> {
            int gotExp = com.omori.omorimod.exp.OmoriExp.getTotal(player) - exp[0], gotClams = com.omori.omorimod.clams.ClamsUtil.get(player) - clams[0];
            LOGGER.info("[OMORITEST] beaten: {} EXP, {} CLAMS", gotExp, gotClams);
            return gotExp >= 1000 && gotExp <= 1040 && gotClams > 350 && com.omori.omorimod.kitekid.KiteKidFight.beatenBy(player);
        });
        // (He glitches out: all of him; then his picture goes as a television's, and he is gone. Seen from just before him.)
        step(1, () -> {
            var kids = mc.level.getEntitiesOfClass(com.omori.omorimod.kitekid.KiteKidEntity.class, mc.player.getBoundingBox().inflate(48));
            Vec3 at = kids.isEmpty() ? fell[0] : kids.get(0).position();
            // (To one side of the way between them: OMORI not in front of him.)
            Vec3 toOmori = mc.player.position().subtract(at).multiply(1, 0, 1).normalize(), aside = new Vec3(-toOmori.z, 0, toOmori.x);
            cameraAt(at.add(aside.scale(3.4)).add(toOmori.scale(-0.8)).add(0, 1.3, 0), at.add(0, 0.9, 0));
        });
        step(9, () -> screenshot("omoritest_kitekid_glitching_out.png"));
        step(19, () -> screenshot("omoritest_kitekid_going_off.png"));
        step(2, () -> screenshot("omoritest_kitekid_going_off_2.png"));
        step(1, () -> cameraAt(null, null));
        serverUntil(40, "...glitched out and gone (in under 2 seconds): a LOST DATA straight into OMORI's inventory, none on the ground", player -> {
            if (kid.apply(player) != null) {
                return false;
            }
            boolean lying = !player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    new net.minecraft.world.phys.AABB(fell[0], fell[0]).inflate(8), e -> e.getItem().is(com.omori.omorimod.item.ModItems.LOST_DATA.get())).isEmpty();
            int had = player.getInventory().countItem(com.omori.omorimod.item.ModItems.LOST_DATA.get());
            LOGGER.info("[OMORITEST] gone: LOST DATA in the inventory {}, on the ground {}", had, lying);
            return had == 1 && !lying;
        });
        until(80, "...\"Got ... CLAMS, 1000 EXP and LOST DATA!\"", () -> boxSays("message.omori.kitekid.rewards"));
        step(10, () -> screenshot("omoritest_kitekid_lost_data.png"));
        serverCheck(100, "...never there again for OMORI (it has beaten him)", player -> kid.apply(player) == null);
        serverCheck(1, "(he and his kites pick for themselves again)", player -> {
            com.omori.omorimod.kitekid.KiteKidEntity.holdForTests = false;
            com.omori.omorimod.kitekid.FlyingKite.holdForTests = false;
            return true;
        });
        keptLostData(mc);
        commands(1, "gamerule sendCommandFeedback true");
    }

    /**
     * KITE KID's LOST DATA, in OMORI's inventory, never out of it but by the RECYCLING MACHINE (item/KeptItems): not thrown
     * (Q, ctrl+Q, from the inventory screen, let go outside it), not into its crafting grid, nor a chest (shift-clicked,
     * number key, clicked into it; the chest closed with it held: back in the inventory), nor an item frame; moved about the
     * inventory as anything. A defeat takes none of it (nor the SHINY KNIFE, nor the REMOTE EXECUTOR equipped), all the
     * dirt; dying (if OMORI ever did) drops none of it either.
     */
    static void keptLostData(Minecraft mc) {
        // (Looked up as the steps run: when they are set out, the items aren't registered yet.)
        java.util.function.Supplier<net.minecraft.world.item.Item> lostData = () -> com.omori.omorimod.item.ModItems.LOST_DATA.get();
        java.util.function.Function<ServerPlayer, List<ItemEntity>> lyingAbout = player -> player.serverLevel().getEntitiesOfClass(ItemEntity.class,
                player.getBoundingBox().inflate(8), e -> e.getItem().is(lostData.get()));
        java.util.function.Predicate<ServerPlayer> stillOne = player -> {
            int had = player.getInventory().countItem(lostData.get());
            List<ItemEntity> lying = lyingAbout.apply(player);
            LOGGER.info("[OMORITEST] LOST DATA in the inventory {} (slot {}), on the ground {}, carried {}", had,
                    player.getInventory().findSlotMatchingItem(new ItemStack(lostData.get())),
                    lying.stream().map(e -> e.position() + " age " + e.getAge()).toList(), player.containerMenu.getCarried());
            return had == 1 && lying.isEmpty() && player.containerMenu.getCarried().isEmpty();
        };
        serverCheck(1, "(none lying about from before: the world's)", player -> {
            List<ItemEntity> lying = player.serverLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(32),
                    e -> e.getItem().is(lostData.get()));
            LOGGER.info("[OMORITEST] LOST DATA lying about before: {} (OMORI at {})", lying.stream().map(e -> e.position() + " age " + e.getAge()
                    + " thrower " + e.getOwner()).toList(), player.position());
            lying.forEach(net.minecraft.world.entity.Entity::discard);
            return true;
        });
        // (Its slot in the inventory's menu: the hotbar after the rest; in a chest's, after the chest's 27.)
        java.util.function.ToIntFunction<ServerPlayer> inInventory = player -> {
            int slot = player.getInventory().findSlotMatchingItem(new ItemStack(lostData.get()));
            return slot < 9 ? 36 + slot : slot;
        };
        java.util.function.ToIntFunction<ServerPlayer> inChest = player -> {
            int slot = player.getInventory().findSlotMatchingItem(new ItemStack(lostData.get()));
            return slot < 9 ? 54 + slot : 27 + slot - 9;
        };
        serverCheck(1, "(the LOST DATA in hotbar slot 3, held; 8 dirt)", player -> {
            Inventory inventory = player.getInventory();
            int from = inventory.findSlotMatchingItem(new ItemStack(lostData.get()));
            if (from < 0) {
                return false;
            }
            ItemStack lost = inventory.getItem(from);
            inventory.setItem(from, inventory.getItem(2));
            inventory.setItem(2, lost);
            inventory.selected = 2;
            inventory.add(new ItemStack(Items.DIRT, 8));
            return inventory.getItem(2).is(lostData.get());
        });
        serverCheck(1, "LOST DATA: Q / ctrl+Q don't throw it", player -> {
            player.getInventory().selected = 2;
            boolean thrown = player.drop(false) || player.drop(true);
            return !thrown && player.getInventory().getItem(2).is(lostData.get()) && stillOne.test(player);
        });
        step(3, () -> check("...nor on the client (still in its slot there)", selectSlot(2) && !mc.player.drop(false)
                && mc.player.getInventory().getItem(2).is(lostData.get())));
        serverCheck(1, "...in the inventory screen: Q, ctrl+Q over it: still there", player -> {
            player.inventoryMenu.clicked(inInventory.applyAsInt(player), 0, ClickType.THROW, player);
            player.inventoryMenu.clicked(inInventory.applyAsInt(player), 1, ClickType.THROW, player);
            return stillOne.test(player);
        });
        serverCheck(1, "...taken and let go outside the window: back in the inventory", player -> {
            player.inventoryMenu.clicked(inInventory.applyAsInt(player), 0, ClickType.PICKUP, player);
            boolean taken = player.inventoryMenu.getCarried().is(lostData.get());
            player.inventoryMenu.clicked(net.minecraft.world.inventory.AbstractContainerMenu.SLOT_CLICKED_OUTSIDE, 0, ClickType.PICKUP, player);
            return taken && stillOne.test(player);
        });
        serverCheck(1, "...not into its crafting grid", player -> {
            int at = inInventory.applyAsInt(player);
            player.inventoryMenu.clicked(at, 0, ClickType.PICKUP, player);
            player.inventoryMenu.clicked(1, 0, ClickType.PICKUP, player);
            boolean refused = player.inventoryMenu.getSlot(1).getItem().isEmpty() && player.inventoryMenu.getCarried().is(lostData.get());
            player.inventoryMenu.clicked(at, 0, ClickType.PICKUP, player);
            return refused && stillOne.test(player);
        });
        serverCheck(1, "...moved about the inventory as anything (to its last slot and back)", player -> {
            int at = inInventory.applyAsInt(player);
            player.inventoryMenu.clicked(at, 0, ClickType.PICKUP, player);
            player.inventoryMenu.clicked(35, 0, ClickType.PICKUP, player);
            boolean moved = player.getInventory().getItem(35).is(lostData.get());
            player.inventoryMenu.clicked(35, 0, ClickType.PICKUP, player);
            player.inventoryMenu.clicked(36 + 2, 0, ClickType.PICKUP, player);
            return moved && player.getInventory().getItem(2).is(lostData.get()) && stillOne.test(player);
        });
        net.minecraft.world.SimpleContainer[] box = {null};
        serverCheck(1, "(a chest opened)", player -> {
            box[0] = new net.minecraft.world.SimpleContainer(27);
            player.openMenu(new net.minecraft.world.SimpleMenuProvider((id, inventory, p) -> new ChestMenu(net.minecraft.world.inventory.MenuType.GENERIC_9x3,
                    id, inventory, box[0], 3), Component.literal("chest")));
            return player.containerMenu instanceof ChestMenu;
        });
        serverCheck(5, "...not into it: shift-clicked, number key over its slot, clicked into it; the chest closed with it held: in the inventory again",
                player -> {
                    var menu = player.containerMenu;
                    menu.clicked(inChest.applyAsInt(player), 0, ClickType.QUICK_MOVE, player);
                    boolean shifted = box[0].isEmpty();
                    menu.clicked(1, 2, ClickType.SWAP, player);
                    boolean swapped = box[0].isEmpty() && player.getInventory().getItem(2).is(lostData.get());
                    menu.clicked(inChest.applyAsInt(player), 0, ClickType.PICKUP, player);
                    menu.clicked(0, 0, ClickType.PICKUP, player);
                    boolean clicked = box[0].isEmpty() && menu.getCarried().is(lostData.get());
                    player.closeContainer();
                    LOGGER.info("[OMORITEST] chest: shift-clicked in {}, swapped in {}, clicked in {}", !shifted, !swapped, !clicked);
                    return shifted && swapped && clicked && box[0].isEmpty() && stillOne.test(player);
                });
        serverCheck(1, "...nor into an item frame (held out to it)", player -> {
            var frame = new net.minecraft.world.entity.decoration.ItemFrame(player.level(), player.blockPosition().above(), Direction.UP);
            int at = player.getInventory().findSlotMatchingItem(new ItemStack(lostData.get()));
            player.getInventory().selected = at;
            player.interactOn(frame, net.minecraft.world.InteractionHand.MAIN_HAND);
            return at >= 0 && at < 9 && frame.getItem().isEmpty() && stillOne.test(player);
        });
        int[] executors = {0};
        serverCheck(1, "(the REMOTE EXECUTOR equipped, in the last hotbar slot)", player -> {
            executors[0] = com.omori.omorimod.pocket.PocketUtil.get(player).count(com.omori.omorimod.pocket.PocketItem.REMOTE_EXECUTOR);
            if (executors[0] == 0) {
                com.omori.omorimod.pocket.PocketUtil.add(player, com.omori.omorimod.pocket.PocketItem.REMOTE_EXECUTOR, 1);
            }
            com.omori.omorimod.tvgirl.RemoteExecutor.equip(player);
            return com.omori.omorimod.tvgirl.RemoteExecutor.isEquippedOne(player.getInventory().getItem(com.omori.omorimod.tvgirl.RemoteExecutor.SLOT));
        });
        serverCheck(1, "a defeat (all its things lost): none of the LOST DATA, nor the SHINY KNIFE, nor the REMOTE EXECUTOR; all the dirt", player -> {
            com.omori.omorimod.battle.DefeatConfig.setForTests(20, "0", "100%", 20);
            com.omori.omorimod.battle.OmoriDefeat.dropLossesForTests(player);
            com.omori.omorimod.battle.DefeatConfig.setForTests(20, "10%", "25%", 20);
            boolean dirt = player.getInventory().countItem(Items.DIRT) == 0 && !player.serverLevel().getEntitiesOfClass(ItemEntity.class,
                    player.getBoundingBox().inflate(8), e -> e.getItem().is(Items.DIRT)).isEmpty();
            boolean knife = knifeOk(player);
            boolean executor = com.omori.omorimod.tvgirl.RemoteExecutor.isEquippedOne(player.getInventory().getItem(com.omori.omorimod.tvgirl.RemoteExecutor.SLOT));
            LOGGER.info("[OMORITEST] defeat: dirt dropped {}, knife kept {}, REMOTE EXECUTOR kept {}", dirt, knife, executor);
            return dirt && knife && executor && stillOne.test(player);
        });
        serverCheck(1, "dying (if OMORI ever did): its LOST DATA not among what it drops, left in its inventory (for the one that comes back)", player -> {
            Inventory inventory = player.getInventory();
            ItemStack lost = inventory.removeItemNoUpdate(inventory.findSlotMatchingItem(new ItemStack(lostData.get())));
            List<ItemEntity> drops = new ArrayList<>(List.of(new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), lost)));
            net.neoforged.neoforge.common.CommonHooks.onLivingDrops(player, player.damageSources().generic(), drops, false);
            return drops.isEmpty() && stillOne.test(player);
        });
        serverCheck(1, "(the REMOTE EXECUTOR put away again)", player -> {
            com.omori.omorimod.tvgirl.RemoteExecutor.unequip(player);
            if (executors[0] == 0) {
                com.omori.omorimod.pocket.PocketUtil.add(player, com.omori.omorimod.pocket.PocketItem.REMOTE_EXECUTOR, -1);
            }
            return true;
        });
        commands(1, "kill @e[type=item,distance=..10]");
    }

    /**
     * TV GIRL's TV's channels (tvgirl/TvStream). Her REMOTE EXECUTOR talked through, not used yet: her word to use it, as
     * before; used once (her menu of hacks): her word on how cool it is; then her offer of some sick gameplay, YES / NO. NO:
     * "Boring...", nothing on. YES: the camera up to her screen, into it: her TV, OMORI alone on the server, so its own
     * channel (CH 0: the camera in its eyes, its hotbar and status as its HUD shows them), the camera second and third person,
     * its inventory as its own (the knife under the mouse, described); a while after, TV GIRL: it's only you, boring.
     * Another channel (a villager far off in the Overworld, as a player there would be): its body along with them, unseen
     * (SPECTATOR), the camera on them there; its own again: back where it stood, in survival. Off: the camera back, as it
     * was. Left while away (as if): back where it stood as it comes in again.
     */
    static void tvStream(Minecraft mc) {
        section("tv_stream");
        Vec3[] tvAt = {null}, home = {null};
        net.minecraft.world.entity.Entity[] other = {null};
        int[] executors = {0};
        CameraType[] cameraBefore = {null};
        step(1, () -> {
            SceneScreen.speed = 10;
            cameraBefore[0] = mc.options.getCameraType();
        });
        commands(1, "gamerule sendCommandFeedback false", "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral",
                "vastforest unlock all", "mari reset", "effect give @s minecraft:resistance 900 4 true", "clear @s", "time set day", "weather clear");
        serverCheck(5, "(her house by the way out, its cord plugged in, her monitors' scene been; her REMOTE EXECUTOR had, talked through, not used)", player -> {
            com.omori.omorimod.headspace.LadderStory.readyForExecutorForTests(player);
            executors[0] = PocketUtil.get(player).count(PocketItem.REMOTE_EXECUTOR);
            if (executors[0] == 0) {
                PocketUtil.add(player, PocketItem.REMOTE_EXECUTOR, 1);
            }
            com.omori.omorimod.tvgirl.RemoteExecutor.set(player, com.omori.omorimod.tvgirl.ExecutorData.EMPTY.withTalked(true));
            tvAt[0] = com.omori.omorimod.headspace.LadderStory.tvSpot();
            return com.omori.omorimod.tvgirl.RemoteExecutor.has(player) && !com.omori.omorimod.tvgirl.RemoteExecutor.data(player).used();
        });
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
        Runnable facingHer = () -> command(String.format(java.util.Locale.ROOT, "execute in omori:vast_forest run tp @s %.2f %.2f %.2f 0 -8",
                tvAt[0].x, tvAt[0].y, tvAt[0].z - 2.6));
        // Not used yet: her word to use it, as before.
        step(1, () -> mc.player.getInventory().selected = 1);
        step(1, facingHer);
        step(20, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        serverUntil(20, "her house touched, her REMOTE EXECUTOR not used yet: her word to use it (beat tv_girl_executor_again)",
                player -> "tv_girl_executor_again".equals(com.omori.omorimod.headspace.ForestStory.playing(player)));
        until(140, "TV GIRL: \"Go on, try out my REMOTE EXECUTOR!...\"", () -> sceneLineIs("headspace.omori.story.tv_girl.executor_again.0") && tvGirlSays());
        advance("headspace.omori.story.tv_girl.executor_again.0");
        until(80, "...over", () -> scene() == null);
        // Used once: her menu of hacks (looking up, away from her house).
        serverCheck(10, "(her REMOTE EXECUTOR equipped)", player -> {
            com.omori.omorimod.tvgirl.RemoteExecutor.equip(player);
            return com.omori.omorimod.tvgirl.RemoteExecutor.isEquippedOne(player.getInventory().getItem(com.omori.omorimod.tvgirl.RemoteExecutor.SLOT));
        });
        step(1, () -> command(String.format(java.util.Locale.ROOT, "execute in omori:vast_forest run tp @s %.2f %.2f %.2f 0 -90",
                tvAt[0].x, tvAt[0].y, tvAt[0].z - 2.6)));
        step(5, () -> mc.player.getInventory().selected = com.omori.omorimod.tvgirl.RemoteExecutor.SLOT);
        step(2, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        until(20, "used: her menu of hacks", () -> mc.screen instanceof com.omori.omorimod.client.RemoteExecutorScreen);
        serverUntil(10, "...used once, as far as she knows", player -> com.omori.omorimod.tvgirl.RemoteExecutor.data(player).used()
                && !com.omori.omorimod.tvgirl.RemoteExecutor.data(player).bragged());
        step(1, () -> mc.setScreen(null));
        // Touched again: how cool it is.
        step(1, () -> mc.player.getInventory().selected = 1);
        step(1, facingHer);
        step(20, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        serverUntil(20, "touched again, it used: how cool it is (beat tv_girl_cool)",
                player -> "tv_girl_cool".equals(com.omori.omorimod.headspace.ForestStory.playing(player)));
        until(140, "TV GIRL: \"Did you see how cool it is?...\"", () -> sceneLineIs("headspace.omori.story.tv_girl.cool.0") && tvGirlSays());
        step(10, () -> screenshot("omoritest_tvstream_cool.png"));
        advance("headspace.omori.story.tv_girl.cool.0");
        until(60, "...\"In the meantime, just keep doing your thing...\"", () -> sceneLineIs("headspace.omori.story.tv_girl.cool.1") && tvGirlSays());
        advance("headspace.omori.story.tv_girl.cool.1");
        until(80, "...over", () -> scene() == null);
        serverCheck(5, "...said: her offer from now on", player -> com.omori.omorimod.tvgirl.RemoteExecutor.data(player).bragged());
        // Her offer: NO.
        step(20, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        serverUntil(20, "touched again: her offer (beat tv_girl_gameplay)",
                player -> "tv_girl_gameplay".equals(com.omori.omorimod.headspace.ForestStory.playing(player)));
        until(140, "TV GIRL: \"I don't have anything new yet. Do you want to see some sick gameplay?\" YES / NO",
                () -> sceneLineIs("headspace.omori.story.tv_girl.gameplay.0") && tvGirlSays() && scene().choices().size() == 2);
        step(5, () -> screenshot("omoritest_tvstream_offer.png"));
        step(1, () -> scene().choose(1));
        until(60, "NO: \"Boring...\"", () -> sceneLineIs("headspace.omori.story.tv_girl.gameplay.no") && tvGirlSays());
        step(5, () -> screenshot("omoritest_tvstream_boring.png"));
        advance("headspace.omori.story.tv_girl.gameplay.no");
        until(80, "...over, nothing on", () -> scene() == null && !com.omori.omorimod.client.TvStreamClient.on());
        serverCheck(5, "...not watching anything", player -> !com.omori.omorimod.tvgirl.TvStream.watching(player));
        // Her offer: YES.
        step(20, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        until(140, "her offer again", () -> sceneLineIs("headspace.omori.story.tv_girl.gameplay.0") && scene().choices().size() == 2);
        serverCheck(1, "(where it stands)", player -> {
            home[0] = player.position();
            return true;
        });
        step(1, () -> {
            SceneScreen.speed = 1;
            scene().choose(0);
        });
        until(30, "YES: the camera gliding up to her screen", com.omori.omorimod.client.ForestStoryClient::cinematicForTests);
        for (int i = 0; i < 2; i++) {
            int k = i;
            step(i == 0 ? 3 : 10, () -> screenshot("omoritest_tvstream_zoom_" + k + ".png"));
        }
        until(120, "...into it: her TV", () -> mc.screen instanceof com.omori.omorimod.client.TvStreamScreen);
        step(1, () -> screenshot("omoritest_tvstream_tuning.png"));
        serverUntil(20, "...on: alone on the server, its own channel (not away: in survival where it stood)", player ->
                com.omori.omorimod.tvgirl.TvStream.watching(player) && !com.omori.omorimod.tvgirl.TvStream.awayForTests(player)
                        && player.gameMode.getGameModeForPlayer() == net.minecraft.world.level.GameType.SURVIVAL && player.position().distanceTo(home[0]) < 0.5);
        until(40, "...the camera in its own eyes (the static gone)", () -> com.omori.omorimod.client.TvStreamClient.readyForTests()
                && mc.getCameraEntity() == mc.player);
        step(1, () -> check("...its channels: only itself (CH 0)",
                com.omori.omorimod.client.TvStreamScreen.channelsForTests().equals(List.of(mc.player.getGameProfile().getName()))));
        step(5, () -> screenshot("omoritest_tvstream_self.png"));
        // The camera: second person, third, first.
        step(1, () -> com.omori.omorimod.client.TvStreamScreen.cameraForTests(1));
        step(5, () -> {
            Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();
            boolean inside = mc.level.getEntitiesOfClass(com.omori.omorimod.headspace.TvHouseEntity.class, mc.player.getBoundingBox().inflate(16))
                    .stream().anyMatch(t -> t.getBoundingBox().contains(camera));
            LOGGER.info("[OMORITEST] second person camera at {} (in her house: {})", camera, inside);
            check("2ND: facing it (the camera before her house, not in it)", mc.options.getCameraType() == CameraType.THIRD_PERSON_FRONT && !inside);
            screenshot("omoritest_tvstream_second.png");
        });
        step(1, () -> com.omori.omorimod.client.TvStreamScreen.cameraForTests(2));
        step(5, () -> {
            check("3RD: behind it", mc.options.getCameraType() == CameraType.THIRD_PERSON_BACK);
            screenshot("omoritest_tvstream_third.png");
        });
        // Her house seen (in this world): its own screen shows what the player sees on its own, her menu too.
        long[] copied = {0};
        int[] houseWas = {-1};
        step(10, () -> {
            houseWas[0] = mc.level.getEntitiesOfClass(com.omori.omorimod.headspace.TvHouseEntity.class, mc.player.getBoundingBox().inflate(16))
                    .stream().findFirst().map(net.minecraft.world.entity.Entity::getId).orElse(-1);
            copied[0] = com.omori.omorimod.client.TvStreamClient.mirrorCopiesForTests();
            long ago = net.minecraft.Util.getMillis() - com.omori.omorimod.client.TvHouseRenderer.mirroredAtForTests();
            LOGGER.info("[OMORITEST] frames copied for her screen {}, her screen showing them {} ms ago", copied[0], ago);
            check("her house's own screen showing what the player sees (her house in this world: its frames copied)", copied[0] > 10 && ago < 500);
        });
        step(1, () -> com.omori.omorimod.client.TvStreamScreen.optionForTests(0));
        step(10, () -> screenshot("omoritest_tvstream_mirror.png"));
        step(1, () -> com.omori.omorimod.client.TvStreamScreen.optionForTests(0));
        step(1, () -> com.omori.omorimod.client.TvStreamScreen.cameraForTests(0));
        step(2, () -> check("1ST: its eyes", mc.options.getCameraType() == CameraType.FIRST_PERSON));
        // Its inventory, as its own: the SHINY KNIFE under the mouse, described. (The mouse is put there again each tick it
        // waits: the real one, moved over this window meanwhile, takes it away: seen on 2026-12-04, nothing described.)
        step(1, () -> com.omori.omorimod.client.TvStreamScreen.optionForTests(2));
        until(20, "its inventory shown, the SHINY KNIFE under the mouse described", () -> {
            boolean described = KnifeRules.isKnife(com.omori.omorimod.client.TvStreamScreen.hoveredForTests());
            int[] at = com.omori.omorimod.client.TvStreamScreen.slotForTests(0);
            mouseAt(at[0], at[1]);
            return described;
        });
        step(1, () -> screenshot("omoritest_tvstream_inventory.png"));
        step(1, () -> {
            com.omori.omorimod.client.TvStreamScreen.optionForTests(2);
            mouseAt(4, 4);
        });
        // Alone a while: TV GIRL says so.
        until(com.omori.omorimod.tvgirl.TvStream.ALONE_TICKS + 40, "alone, its own channel a while: TV GIRL: \"Well, it's only you...\"",
                () -> boxSays("message.omori.tv_stream.alone"));
        step(40, () -> screenshot("omoritest_tvstream_alone.png"));
        // Another channel: someone far off in the Overworld (a villager standing still, as a player there would be).
        serverCheck(1, "(someone far off in the Overworld: a villager standing still; on its channel)", player -> {
            net.minecraft.server.level.ServerLevel overworld = player.server.overworld();
            overworld.getChunk(BlockPos.containing(2000.5, -60, 2000.5));
            var villager = net.minecraft.world.entity.EntityType.VILLAGER.create(overworld);
            villager.moveTo(2000.5, -60, 2000.5, 30, 0);
            villager.setNoAi(true);
            villager.setInvulnerable(true);
            villager.setCustomName(Component.literal("TV GIRL'S GUEST"));
            overworld.addFreshEntity(villager);
            other[0] = villager;
            com.omori.omorimod.tvgirl.TvStream.watchForTests(player, villager);
            return true;
        });
        serverUntil(40, "...its body along with them there, unseen (SPECTATOR, away)", player -> com.omori.omorimod.tvgirl.TvStream.awayForTests(player)
                && player.isSpectator() && player.level().dimension() == net.minecraft.world.level.Level.OVERWORLD && player.distanceTo(other[0]) < 2);
        until(200, "...the camera on them there, her TV again after the loading screen", () -> mc.level != null
                && mc.level.dimension() == net.minecraft.world.level.Level.OVERWORLD && mc.screen instanceof com.omori.omorimod.client.TvStreamScreen
                && mc.getCameraEntity() instanceof net.minecraft.world.entity.npc.Villager && com.omori.omorimod.client.TvStreamClient.readyForTests());
        step(10, () -> {
            screenshot("omoritest_tvstream_other.png");
            copied[0] = com.omori.omorimod.client.TvStreamClient.mirrorCopiesForTests();
        });
        step(20, () -> check("...her house not in this world: nothing copied for its screen",
                com.omori.omorimod.client.TvStreamClient.mirrorCopiesForTests() == copied[0]));
        step(1, () -> com.omori.omorimod.client.TvStreamScreen.cameraForTests(2));
        step(5, () -> screenshot("omoritest_tvstream_other_third.png"));
        step(1, () -> com.omori.omorimod.client.TvStreamScreen.cameraForTests(0));
        // Its own channel again: back where it stood, as it was.
        serverCheck(1, "(its own channel again)", player -> {
            com.omori.omorimod.tvgirl.TvStream.homeForTests(player);
            return true;
        });
        serverUntil(40, "...back where it stood, as it was (survival, not away)", player -> !com.omori.omorimod.tvgirl.TvStream.awayForTests(player)
                && !player.isSpectator() && player.level().dimension() == Headspace.LEVEL && player.position().distanceTo(home[0]) < 0.5
                && !player.getData(com.omori.omorimod.ModAttachments.TV_HOME).known());
        until(200, "...her TV again, the camera in its eyes", () -> mc.level != null && mc.level.dimension() == Headspace.LEVEL
                && mc.screen instanceof com.omori.omorimod.client.TvStreamScreen && mc.getCameraEntity() == mc.player
                && com.omori.omorimod.client.TvStreamClient.readyForTests());
        // Back on its own channel after going along with someone in another world: her house's own screen shows what the
        // player sees again. (Her house is put away with its world while nobody is in it, and is another number as it
        // comes back: told by that number, her screen showed its colour bars again, as with nobody at it. The user's "al
        // espectear a otra persona y luego volver a espectearse a si mismo el monitos pasa a tener la textura que tiene
        // cuando nadie interactua con el".)
        step(1, () -> com.omori.omorimod.client.TvStreamScreen.cameraForTests(2));
        step(20, () -> {
            copied[0] = com.omori.omorimod.client.TvStreamClient.mirrorCopiesForTests();
            var houses = mc.level.getEntitiesOfClass(com.omori.omorimod.headspace.TvHouseEntity.class, mc.player.getBoundingBox().inflate(16));
            LOGGER.info("[OMORITEST] back on its own channel: her house here is number {} (it was {} as it looked into it)",
                    houses.isEmpty() ? -1 : houses.get(0).getId(), houseWas[0]);
        });
        step(10, () -> {
            long ago = net.minecraft.Util.getMillis() - com.omori.omorimod.client.TvHouseRenderer.mirroredAtForTests();
            long since = com.omori.omorimod.client.TvStreamClient.mirrorCopiesForTests() - copied[0];
            LOGGER.info("[OMORITEST] back on its own channel: {} frames copied for her screen in 10 ticks, her screen showing them {} ms ago", since, ago);
            check("back on its own channel after another world's: her house's own screen showing what the player sees again", since > 5 && ago < 500);
            screenshot("omoritest_tvstream_mirror_again.png");
        });
        step(1, () -> com.omori.omorimod.client.TvStreamScreen.cameraForTests(0));
        // Off.
        step(1, () -> com.omori.omorimod.client.TvStreamScreen.optionForTests(4));
        step(5, () -> check("off: no TV, the camera back in its eyes, as it was", mc.screen == null && !com.omori.omorimod.client.TvStreamClient.on()
                && mc.getCameraEntity() == mc.player && mc.options.getCameraType() == cameraBefore[0]));
        serverCheck(5, "...not watching", player -> !com.omori.omorimod.tvgirl.TvStream.watching(player) && !player.isSpectator());
        // Left while away (as if): back where it stood as it comes in again.
        serverCheck(1, "(as if it had left while away: its place kept, a spectator in the Overworld)", player -> {
            player.setData(com.omori.omorimod.ModAttachments.TV_HOME, new com.omori.omorimod.tvgirl.TvHome(
                    new com.omori.omorimod.whitespace.ReturnPoint(Headspace.LEVEL, home[0].x, home[0].y, home[0].z, 0, 0),
                    net.minecraft.world.level.GameType.SURVIVAL));
            player.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
            player.teleportTo(player.server.overworld(), 2003.5, -60, 2003.5, 0, 0);
            return true;
        });
        serverCheck(40, "(in again)", player -> {
            com.omori.omorimod.tvgirl.TvStream.loginForTests(player);
            return true;
        });
        serverUntil(20, "...back where it stood, in survival, its place forgotten", player -> player.level().dimension() == Headspace.LEVEL
                && !player.isSpectator() && player.position().distanceTo(home[0]) < 0.5 && !player.getData(com.omori.omorimod.ModAttachments.TV_HOME).known());
        serverCheck(20, "(the villager gone; its REMOTE EXECUTOR put away)", player -> {
            if (other[0] != null) {
                other[0].discard();
            }
            com.omori.omorimod.tvgirl.RemoteExecutor.unequip(player);
            if (executors[0] == 0) {
                PocketUtil.add(player, PocketItem.REMOTE_EXECUTOR, -1);
            }
            return true;
        });
        step(1, () -> SceneScreen.speed = 1);
        commands(1, "gamerule sendCommandFeedback true");
    }

    /**
     * The playground's chalk ring round the tetherball's pole (its ground, map 92): a circle, as seen from above.
     * "Mari?" and KITE KID's island (map 100) before he is beaten: following OMORI up there, she waits below by its
     * ladder's foot (not taken up after it), a while too; waiting for it far away while it is by the island's picnic, she
     * doesn't come; its food glitched, nothing to eat (no picnic, no HEART back). Beaten: she comes up after OMORI, comes
     * to that picnic as to any other, and its food is there.
     */
    static void kiteMari(Minecraft mc) {
        section("kite_mari");
        HsWorld.Placement playground = HsWorld.placement(92), island = HsWorld.placement(com.omori.omorimod.kitekid.KiteKidFight.MAP);
        int playgroundY = playground.y() + 1 + 2 * Headspace.map(92).level(23, 20), islandY = island.y() + 1;
        // (The ring's middle as painted: 751, 656 of the ground picture.)
        Vec3 chalk = new Vec3(playground.blockX(0) + 751 / 16.0, playgroundY, playground.blockZ(0) + 656 / 16.0);
        int[] picnic = java.util.Arrays.stream(Headspace.PICNICS).filter(p -> p[0] == com.omori.omorimod.kitekid.KiteKidFight.MAP).findFirst().orElseThrow();
        Vec3 sparkle = new Vec3(island.blockX(picnic[3]) + 1.5, islandY + 2 * Headspace.map(picnic[0]).level(picnic[3], picnic[4]), island.blockZ(picnic[4]) + 1.5);
        BlockPos[] food = {null};
        Vec3[] foot = {null};
        int[] waited = {0};
        step(1, () -> SceneScreen.speed = 10);
        commands(1, "gamerule sendCommandFeedback false", "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral",
                "vastforest unlock all", "mari reset", "kitekid @s reset", "clear @s", "time set day", "weather clear",
                "effect give @s minecraft:resistance 900 4 true");
        // The chalk ring: from above, a little to the south, and right over it.
        commands(1, forestTp(92, 23.5F, 26, playgroundY, 180, 30));
        step(40, () -> {
            mc.gui.getChat().clearMessages(false);
            cameraAt(chalk.add(0, 9, 6.5), chalk);
        });
        step(30, () -> screenshot("omoritest_kitemari_chalk.png"));
        step(1, () -> cameraAt(chalk.add(0, 11, 0.05), chalk));
        step(30, () -> screenshot("omoritest_kitemari_chalk_top.png"));
        step(1, () -> cameraAt(null, null));
        // Below the island, by its ladder, "Mari?" following.
        serverCheck(1, "(nobody has beaten KITE KID: the island's picnic closed)", player -> !com.omori.omorimod.kitekid.KiteKidFight.beatenBy(player)
                && !Headspace.picnicOpen(player, com.omori.omorimod.kitekid.KiteKidFight.MAP) && Headspace.picnicOpen(player, 92));
        commands(1, forestTp(99, 77.5F, 13.5F, HsWorld.placement(99).y() + 1 + 2 * Headspace.map(99).level(77, 13), 0, 0));
        serverCheck(40, "(\"Mari?\" following)", player -> com.omori.omorimod.headspace.MariStory.summonFor(player) != null);
        // OMORI up on the island, 16 blocks south of him (not near enough for him to turn round).
        commands(40, forestTp(com.omori.omorimod.kitekid.KiteKidFight.MAP, 14.5F, 15, islandY, 180, 4));
        serverUntil(200, "OMORI up on the island: \"Mari?\" waits below by its ladder's foot (not up after it)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            Vec3 wait = com.omori.omorimod.headspace.LadderStory.islandWaitingSpot(player);
            if (waited[0]++ % 20 == 0) {
                LOGGER.info("[OMORITEST] \"Mari?\" while OMORI is up the island: {} (her spot {})", mari == null ? null : mari.position(), wait);
            }
            foot[0] = wait;
            return mari != null && wait != null && mari.getY() < islandY - 10 && mari.position().distanceTo(wait) < 2.5;
        });
        step(100, () -> { });
        serverCheck(1, "...still there a while after (not caught up with OMORI up there)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            LOGGER.info("[OMORITEST] \"Mari?\" 5 seconds later: {}", mari == null ? null : mari.position());
            return mari != null && mari.getY() < islandY - 10 && mari.position().distanceTo(foot[0]) < 2.5
                    && Headspace.mapAt(mari.getX(), mari.getY(), mari.getZ()) != com.omori.omorimod.kitekid.KiteKidFight.MAP;
        });
        step(1, () -> cameraAt(foot[0].add(7, 5, 7), foot[0].add(0, 1, 0)));
        step(30, () -> screenshot("omoritest_kitemari_waiting.png"));
        step(1, () -> cameraAt(null, null));
        // Waiting for OMORI where she is, it by the island's picnic: she doesn't come.
        serverCheck(1, "(\"Mari?\" waiting for OMORI there; OMORI 5 blocks south of the island's picnic)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            mari.setOwner(null);
            mari.setWaitingFor(player.getUUID());
            mari.getNavigation().stop();
            player.teleportTo(player.serverLevel(), sparkle.x, sparkle.y, sparkle.z + 5, 180, 20);
            return true;
        });
        step(60, () -> { });
        serverCheck(1, "...she doesn't come to it (still below, far off)", player -> {
            var all = maris(player);
            LOGGER.info("[OMORITEST] maris with OMORI by the island's picnic: {}", all.stream().map(m -> m.position().toString()).toList());
            return all.size() == 1 && all.get(0).distanceTo(player) > 50 && all.get(0).position().distanceTo(foot[0]) < 2.5;
        });
        // Its food: glitched, nothing to eat.
        serverCheck(1, "the island's picnic's food used", player -> {
            player.setHealth(10);
            for (int y = island.y() - 2; y < island.y() + 16 && food[0] == null; y++) {
                BlockPos p = new BlockPos(island.blockX(picnic[3]) + 1, y, island.blockZ(picnic[4]) + 1);
                if (player.level().getBlockState(p).is(com.omori.omorimod.headspace.HeadspaceBlocks.PICNIC.get())) {
                    food[0] = p;
                }
            }
            LOGGER.info("[OMORITEST] the island's picnic block at {}", food[0]);
            if (food[0] != null) {
                useAt(player, food[0]);
            }
            return food[0] != null;
        });
        until(20, "...\"The picnic is glitching... Nothing here can be eaten right now.\"", () -> boxSays("headspace.omori.picnic.glitched"));
        step(10, () -> screenshot("omoritest_kitemari_picnic_glitched.png"));
        step(30, () -> check("...no picnic (no YES / NO)", scene() == null));
        serverCheck(1, "...no HEART back", player -> player.getHealth() == 10);
        // KITE KID beaten.
        commands(1, "kitekid @s beaten");
        serverCheck(1, "beaten: the island's picnic open; \"Mari?\" following again", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            mari.setWaitingFor(null);
            mari.setOwner(player.getUUID());
            return com.omori.omorimod.kitekid.KiteKidFight.beatenBy(player) && Headspace.picnicOpen(player, com.omori.omorimod.kitekid.KiteKidFight.MAP)
                    && com.omori.omorimod.headspace.LadderStory.islandWaitingSpot(player) == null;
        });
        serverUntil(100, "...she comes up after OMORI, next to it on the island", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            return mari != null && mari.distanceTo(player) < 4
                    && Headspace.mapAt(mari.getX(), mari.getY(), mari.getZ()) == com.omori.omorimod.kitekid.KiteKidFight.MAP;
        });
        step(20, () -> screenshot("omoritest_kitemari_beaten_up.png"));
        serverCheck(1, "(\"Mari?\" back below by the ladder, waiting for OMORI there)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            mari.setOwner(null);
            mari.setWaitingFor(player.getUUID());
            mari.getNavigation().stop();
            mari.moveTo(foot[0].x, foot[0].y, foot[0].z, 0, 0);
            return true;
        });
        serverUntil(40, "...OMORI by the island's picnic: she comes to it, with her glitch", player -> {
            var all = maris(player);
            return all.size() == 1 && all.get(0).position().distanceTo(sparkle) < 3;
        });
        step(20, () -> screenshot("omoritest_kitemari_beaten_came.png"));
        serverCheck(1, "its food used", player -> {
            useAt(player, food[0]);
            return true;
        });
        until(20, "...\"Would you like to eat some?\" YES / NO", () -> scene() != null && scene().choices().size() == 2);
        step(1, () -> screenshot("omoritest_kitemari_picnic_open.png"));
        step(1, () -> scene().choose(1));
        until(60, "(no)", () -> scene() == null);
        commands(1, "kitekid @s reset", "mari reset", "effect clear @s");
        step(1, () -> SceneScreen.speed = 1);
        commands(1, "gamerule sendCommandFeedback true");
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
    static void tvExecutor(Minecraft mc) {
        section("tv_executor");
        Vec3[] tvAt = {null}, portalAt = {null};
        BlockPos[] flagAt = {null}, bedAt = {null};
        step(1, () -> SceneScreen.speed = 10);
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
        step(1, () -> SceneScreen.speed = 10);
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
    static void tvHacks(Minecraft mc) {
        section("tv_hacks");
        BlockPos[] ores = new BlockPos[4];
        String[] findable = {null};
        int[] juice = {0};
        float[] heart = {0};
        Vec3[] stood = {null};
        ResourceLocation diamondOre = ResourceLocation.withDefaultNamespace("diamond_ore");
        step(1, () -> SceneScreen.speed = 10);
        // (Resistance: nothing else hurts it meanwhile; the glitch goes through it.)
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral", "mari reset", "clear @s",
                "omoriexp @s level 20", "time set day", "weather clear", "effect give @s minecraft:resistance 900 4 true");
        serverCheck(5, "(in the Overworld on its ground; TV GIRL'S REMOTE EXECUTOR had, talked through, equipped; all its JUICE)", player -> {
            net.minecraft.server.level.ServerLevel overworld = player.server.overworld();
            overworld.getChunk(3000 >> 4, 3000 >> 4);
            // (Its ground as the world was made, whatever was left there before: with a hole in it the deepest of the ores below would be under the world.)
            for (BlockPos pos : BlockPos.betweenClosed(2984, -63, 2984, 3016, -52, 3016)) {
                overworld.setBlock(pos, (pos.getY() < -61 ? net.minecraft.world.level.block.Blocks.DIRT : pos.getY() == -61 ? net.minecraft.world.level.block.Blocks.GRASS_BLOCK
                        : net.minecraft.world.level.block.Blocks.AIR).defaultBlockState(), 2);
            }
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
        step(1, () -> SceneScreen.speed = 10);
    }

    /**
     * TV GIRL's house, its cord plugged in, touched again with "Mari?" (beat tv_girl_monitors): her monitors on, she comes up
     * to her screen till only her head shows; static all over its screen, then OMORI from behind on it (the level drawn
     * from there: client/TvFeed); her cameras going round (OMORI from all round, alone here; then the VAST FOREST); her
     * command typed into the game's chat on it and refused; her REMOTE EXECUTOR typed into the RECYCLING MACHINE's class
     * over it, the camera there (those very lines); the machine asking for it after. Touched again: she reminds OMORI.
     */
    static void tvGirlMonitors(Vec3[] tvAt) {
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
        step(1, () -> SceneScreen.speed = 1);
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
        step(1, () -> SceneScreen.speed = 10);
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
    static boolean girlDoes(String line, @Nullable String bubble) {
        return sceneLineIs("headspace.omori.story." + line) && ("headspace.omori.story." + line).equals(com.omori.omorimod.client.TvHouseRenderer.cueForTests())
                && (bubble == null || bubble.equals(com.omori.omorimod.client.TvHouseRenderer.bubbleForTests()));
    }

    /** Whether the line shown is TV GIRL's (her name over it). */
    static boolean tvGirlSays() {
        Component speaker = scene() == null ? null : scene().speaker();
        return speaker != null && speaker.getString().equals("TV GIRL");
    }

    /** Whether (world x, z) is on the playground's picnic blanket (map 92: tiles x 11.03..14.97, y 15.09..17.94). */
    static boolean onBlanket(Vec3 at) {
        float tx = Headspace.tileX(Headspace.PLAYGROUND, at.x), ty = Headspace.tileY(Headspace.PLAYGROUND, at.z);
        return tx > 11.03F && tx < 14.97F && ty > 15.09F && ty < 17.94F;
    }

    /** Where TV GIRL's house's plug lies, as the client has it (the nearest), or null. */
    @Nullable
    static com.omori.omorimod.headspace.TvPlugEntity clientPlug() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return null;
        return mc.level.getEntitiesOfClass(com.omori.omorimod.headspace.TvPlugEntity.class, mc.player.getBoundingBox().inflate(32)).stream()
                .min(java.util.Comparator.comparingDouble(p -> p.distanceToSqr(mc.player))).orElse(null);
    }

    /** TV GIRL's house as the client has it (the nearest), or null. */
    @Nullable
    static com.omori.omorimod.headspace.TvHouseEntity clientTv() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return null;
        return mc.level.getEntitiesOfClass(com.omori.omorimod.headspace.TvHouseEntity.class, mc.player.getBoundingBox().inflate(24)).stream()
                .min(java.util.Comparator.comparingDouble(tv -> tv.distanceToSqr(mc.player))).orElse(null);
    }

    /** Whether OMORI stands still at {@code stop} (world x, z) in MARI's cinematic, its eyes on her picnic. */
    static boolean stoppedForMari(double[] stop) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 picnic = com.omori.omorimod.headspace.MariStory.picnic();
        float toPicnic = (float) Math.toDegrees(Math.atan2(-(picnic.x - mc.player.getX()), picnic.z - mc.player.getZ()));
        return com.omori.omorimod.client.MariCinematic.running() && Math.hypot(mc.player.getX() - stop[0], mc.player.getZ() - stop[1]) < 0.15
                && mc.player.getDeltaMovement().horizontalDistance() < 0.01 && Math.abs(Mth.wrapDegrees(mc.player.getYRot() - toPicnic)) < 6;
    }

    /** Whether the camera (as last drawn) is at {@code at}, looking {@code look}'s way, and not out behind or in front. */
    static boolean seenFrom(Vec3 at, Vec3 look) {
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        org.joml.Vector3f forwards = camera.getLookVector();
        return !camera.isDetached() && camera.getPosition().distanceTo(at) < 0.05
                && new Vec3(forwards.x(), forwards.y(), forwards.z()).dot(look.normalize()) > 0.99;
    }

    /** A fake player (not an OMORI) come into WHITE SPACE, in its middle, as through a WHITE DOOR. */
    static net.neoforged.neoforge.common.util.FakePlayer chaserIn(ServerPlayer omori, String uuid, String name) {
        var level = omori.server.getLevel(WhiteSpace.LEVEL);
        var fake = net.neoforged.neoforge.common.util.FakePlayerFactory.get(level, new com.mojang.authlib.GameProfile(java.util.UUID.fromString(uuid), name));
        fake.moveTo(WhiteSpace.SPAWN.x, WhiteSpace.SPAWN.y, WhiteSpace.SPAWN.z, 0, 0);
        fake.setHealth(fake.getMaxHealth());
        if (!level.players().contains(fake)) level.players().add(fake);
        return fake;
    }
}
