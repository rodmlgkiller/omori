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
import static com.omori.omoritest.KnifeTests.*;
import static com.omori.omoritest.FollowUpTests.*;
import static com.omori.omoritest.DpsTests.*;
import static com.omori.omoritest.HappyTests.*;
import static com.omori.omoritest.AngryTests.*;
import static com.omori.omoritest.SadTests.*;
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
 * The test mod's sections (OmoriTestMod: its steps and its checks are there, and what its sections share): ABBI's
 * TENTACLES across HEADSPACE and their pools.
 */
final class TentacleTests {

    private TentacleTests() {
    }

    /** The player of that name as this client has it in its world, or null. */
    @Nullable
    static net.minecraft.world.entity.player.Player clientPlayerNamed(Minecraft mc, String name) {
        if (mc.level == null) {
            return null;
        }
        for (var player : mc.level.players()) {
            if (player.getGameProfile().getName().equals(name)) {
                return player;
            }
        }
        return null;
    }

    /** One of ABBI's pools: the block of its TENTACLE there, and its puddle's block entity. */
    static boolean poolThere(ServerPlayer player, com.omori.omorimod.abyss.AbbiPools.Pool pool) {
        net.minecraft.server.level.ServerLevel level = player.server.getLevel(com.omori.omorimod.abyss.AbbiPools.levelOf(pool));
        BlockPos at = com.omori.omorimod.abyss.AbbiPools.pos(pool);
        return level != null && level.getBlockState(at).is(WhiteSpaceBlocks.object(WhiteSpaceObject.NR_TENTACLE))
                && level.getBlockEntity(at) != null && com.omori.omorimod.abyss.AbbiPools.at(level, at) == pool;
    }

    /** The camera before one of ABBI's pools (a little over it, from the south), nothing else on screen. */
    static void poolView(Minecraft mc, com.omori.omorimod.abyss.AbbiPools.Pool pool, String name) {
        step(1, () -> {
            Vec3 at = Vec3.atBottomCenterOf(com.omori.omorimod.abyss.AbbiPools.pos(pool));
            mc.options.hideGui = true;
            cameraAt(at.add(-2.4, 1.7, 2.6), at.add(0, 0.6, 0));
        });
        step(8, () -> screenshot("omoritest_pool_" + name + ".png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
    }

    /**
     * One of ABBI's pools used by an OMORI she is forgiven for: her line, its gift, her poke, "ABBI gave you...", and its
     * TENTACLE sinking into its pool: an empty puddle for it from then on.
     */
    static void poolGives(Minecraft mc, com.omori.omorimod.abyss.AbbiPools.Pool pool, String name, Predicate<ServerPlayer> has) {
        serverCheck(2, name + ": used, ABBI forgiven: \"I am... a gift for you... OMORI.\"", player -> {
            useAt(player, com.omori.omorimod.abyss.AbbiPools.pos(pool));
            return com.omori.omorimod.abyss.AbbiPools.givingTo(player) && !has.test(player);
        });
        step(3, () -> check("...ABBI's line", lineIs("abyss.omori.pool.gift")));
        serverCheck(1, "...used again meanwhile: nothing more", player -> {
            useAt(player, com.omori.omorimod.abyss.AbbiPools.pos(pool));
            return com.omori.omorimod.abyss.AbbiPools.givingTo(player) && !has.test(player);
        });
        serverUntil(100, name + ": its gift is its OMORI's", has);
        until(80, "...\"ABBI gave you a ...\"", () -> lineIs("abyss.omori.pool.gave"));
        until(80, "...its TENTACLE sinks into its pool (its client told)", () -> (com.omori.omorimod.abyss.AbyssStatePayload.knownPools() & pool.bit()) != 0
                && com.omori.omorimod.abyss.AbyssStatePayload.sinkingFor(pool.index()) >= 0);
        step(1, () -> {
            Vec3 at = Vec3.atBottomCenterOf(com.omori.omorimod.abyss.AbbiPools.pos(pool));
            mc.options.hideGui = true;
            cameraAt(at.add(-2.4, 1.7, 2.6), at.add(0, 0.6, 0));
        });
        step(3, () -> screenshot("omoritest_pool_" + name + "_sinking.png"));
        step(16, () -> screenshot("omoritest_pool_" + name + "_empty.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        serverCheck(1, name + ": an empty puddle for it now (nothing in its way, nothing more to give)", player -> {
            BlockPos at = com.omori.omorimod.abyss.AbbiPools.pos(pool);
            boolean walked = player.level().getBlockState(at).getCollisionShape(player.level(), at, net.minecraft.world.phys.shapes.CollisionContext.of(player)).isEmpty();
            useAt(player, at);
            return walked && com.omori.omorimod.abyss.AbbiPools.emptyFor(player, pool) && !com.omori.omorimod.abyss.AbbiPools.givingTo(player);
        });
        step(3, () -> check("...\"An empty puddle.\"", lineIs("abyss.omori.pool.empty")));
    }

    /**
     * ABBI's TENTACLES across HEADSPACE (her pools: NEIGHBOR'S ROOM's and the Vast Forest's four), their TENTACLE of blocks,
     * what each says and gives once she is forgiven (each OMORI its own), and /abyss tentacles.
     */
    static void sectionsTentacles(Minecraft mc) {
        var pools = com.omori.omorimod.abyss.AbbiPools.POOLS;
        var room = pools.get(0);

        section("tentacles.look");
        // NEIGHBOR'S ROOM's (map 88, event 20), from its front, its side, above and behind.
        commands(1, "class @s omori", "gamemode creative", "difficulty peaceful", "abyss abbi revive", "abyss tentacles reset",
                "execute in omori:neighbors_room run tp @s -9.5 2 8.5 25 25");
        Vec3 pool = new Vec3(-11.5, 1, 11.5);
        step(40, () -> mc.options.hideGui = true);
        step(1, () -> cameraAt(pool.add(0, 1.3, 3.2), pool.add(0, 0.7, 0)));
        step(6, () -> screenshot("omoritest_tentacle_front.png"));
        step(1, () -> cameraAt(pool.add(3.2, 1.3, 0.2), pool.add(0, 0.7, 0)));
        step(6, () -> screenshot("omoritest_tentacle_side.png"));
        step(1, () -> cameraAt(pool.add(2.2, 2.6, 2.4), pool.add(0, 0.5, 0)));
        step(6, () -> screenshot("omoritest_tentacle_above.png"));
        step(1, () -> cameraAt(pool.add(-1.2, 1.1, -2.6), pool.add(0, 0.7, 0)));
        step(6, () -> screenshot("omoritest_tentacle_behind.png"));
        step(1, () -> cameraAt(pool.add(0.9, 0.9, 1.6), pool.add(0.1, 0.6, 0)));
        step(6, () -> screenshot("omoritest_tentacle_close.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        serverCheck(1, "NEIGHBOR'S ROOM's TENTACLE is one of ABBI's pools: there, in the way as a thing is", player -> {
            BlockPos at = com.omori.omorimod.abyss.AbbiPools.pos(room);
            return poolThere(player, room) && !com.omori.omorimod.abyss.AbbiPools.emptyFor(player, room)
                    && !player.level().getBlockState(at).getCollisionShape(player.level(), at, net.minecraft.world.phys.shapes.CollisionContext.of(player)).isEmpty();
        });

        section("tentacles.gift");
        commands(1, "class @s omori", "gamemode creative", "difficulty peaceful", "abyss abbi revive", "abyss tentacles reset", "charm @s equip none",
                "charm @s take all", "execute in omori:neighbors_room run tp @s -9.5 1 13.0 150 20");
        serverCheck(20, "ABBI not forgiven yet: it just pokes out of the ground", player -> {
            useAt(player, com.omori.omorimod.abyss.AbbiPools.pos(room));
            return !com.omori.omorimod.abyss.AbbiPools.givingTo(player) && !CharmUtil.get(player).has("cough_mask");
        });
        step(3, () -> check("...\"A tentacle is poking out of the ground.\"", lineIs("neighbors.omori.tentacle")));
        commands(40, "abyss abbi spare");
        poolGives(mc, room, "neighbors_room", player -> CharmUtil.get(player).has("cough_mask"));
        commands(1, "abyss tentacles reset");
        serverCheck(5, "/abyss tentacles reset: its TENTACLE back for it; what it gave stays its own", player ->
                !com.omori.omorimod.abyss.AbbiPools.emptyFor(player, room) && CharmUtil.get(player).has("cough_mask"));
        step(1, () -> check("...its client sees it stand again", (com.omori.omorimod.abyss.AbyssStatePayload.knownPools() & room.bit()) == 0));
        serverCheck(1, "its gift had already: it only pokes out of the ground, and stays (as in OMORI)", player -> {
            useAt(player, com.omori.omorimod.abyss.AbbiPools.pos(room));
            return !com.omori.omorimod.abyss.AbbiPools.givingTo(player) && !com.omori.omorimod.abyss.AbbiPools.emptyFor(player, room);
        });
        step(3, () -> check("...\"A tentacle is poking out of the ground.\"", lineIs("neighbors.omori.tentacle")));
        commands(40, "abyss abbi kill");
        serverCheck(5, "ABBI not forgiven, gone: all her pools empty puddles", player ->
                pools.stream().allMatch(p -> com.omori.omorimod.abyss.AbbiPools.emptyFor(player, p)));
        step(1, () -> {
            var entity = mc.level.getBlockEntity(com.omori.omorimod.abyss.AbbiPools.pos(room));
            check("...its client draws no TENTACLE in it", entity instanceof com.omori.omorimod.whitespace.WhiteSpaceObjectBlockEntity e
                    && com.omori.omorimod.client.PoolTentacle.sunk(e) == 1);
        });
        serverCheck(1, "...used: \"An empty puddle.\"", player -> {
            useAt(player, com.omori.omorimod.abyss.AbbiPools.pos(room));
            return true;
        });
        step(3, () -> check("...\"An empty puddle.\"", lineIs("abyss.omori.pool.empty")));
        commands(1, "abyss abbi revive");

        section("tentacles.forest");
        commands(1, "class @s omori", "gamemode creative", "difficulty peaceful", "time set noon", "vastforest unlock all", "abyss abbi spare",
                "abyss tentacles reset", "charm @s equip none", "charm @s take all", "omoriexp @s level 20", "omoriknife set dull_knife");
        serverCheck(5, "/abyss tentacles: her five pools told of", player -> runAs(player, 2, "abyss tentacles") == pools.size());
        for (var forest : pools.subList(1, pools.size())) {
            commands(1, "abyss tentacles tp " + (forest.index() + 1));
            serverCheck(30, forest.key() + ": /abyss tentacles tp sets its OMORI down by it, in the Vast Forest; its TENTACLE's block there", player ->
                    Headspace.isIn(player.level()) && poolThere(player, forest)
                            && player.position().distanceTo(Vec3.atBottomCenterOf(com.omori.omorimod.abyss.AbbiPools.pos(forest))) < 6);
            step(20, () -> { });
            poolView(mc, forest, forest.key());
            if (forest.bringsKnife()) {
                poolGives(mc, forest, forest.key(), player -> knifeIs(player, com.omori.omorimod.item.KnifeKind.RED));
                // (Whatever it feels there: its stats as they come.)
                commands(1, "emotion @s neutral");
                serverCheck(5, "the RED KNIFE, whichever its knife was (the DULL KNIFE kept under it): ATK +13, DEF +6, SPD +6, LUCK +6", player ->
                        KnifeRules.data(player).kind() == com.omori.omorimod.item.KnifeKind.DULL && KnifeRules.data(player).red()
                                && near(player.getAttributeValue(Attributes.ATTACK_DAMAGE), 16.5)
                                && near(OmoriStats.current(player).defense(), OmoriStats.forLevel(20).defense() + 6)
                                && near(OmoriStats.current(player).luck(), OmoriStats.forLevel(20).luck() + 6)
                                && knifeInfo(player).equals(List.of("knife", "description", "red", "total")));
                serverCheck(1, "it wears no more, whatever is dealt with it", player -> runAs(player, 2, "omoriknife damage add 900000") == 1
                        && knifeIs(player, com.omori.omorimod.item.KnifeKind.RED));
            } else {
                poolGives(mc, forest, forest.key(), player -> CharmUtil.get(player).has(forest.gift()));
            }
        }
        serverCheck(1, "all four given: HEADBAND, PRETTY BOW, CHEF'S HAT and the RED KNIFE", player -> CharmUtil.get(player).has("headband")
                && CharmUtil.get(player).has("pretty_bow") && CharmUtil.get(player).has("chefs_hat") && knifeIs(player, com.omori.omorimod.item.KnifeKind.RED)
                && !CharmUtil.get(player).has("cough_mask"));
        commands(1, "abyss tentacles reset");
        serverCheck(5, "/abyss tentacles reset: her RED KNIFE taken back (its knife the DULL KNIFE again), her pools' TENTACLES back", player ->
                knifeIs(player, com.omori.omorimod.item.KnifeKind.DULL) && pools.stream().noneMatch(p -> com.omori.omorimod.abyss.AbbiPools.emptyFor(player, p)));
        commands(1, "abyss abbi revive", "omoriknife set shiny_knife", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("tentacles.sounds");
        // ABBI's gift as it sounds in OMORI (its event's own sounds, in place of what stood in for them): GEN_Poke as she
        // pokes (volume 90), then se_evil2 (10) and SE_humphrey_down (90) as her TENTACLE goes under; each at its own pitch.
        List<String> giftSounds = new ArrayList<>();
        step(1, () -> net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.client.event.sound.PlaySoundEvent event) -> {
                    var sound = event.getOriginalSound();
                    if (sound != null && sound.getLocation().getPath().startsWith("abyss.") && sound.resolve(mc.getSoundManager()) != null) {
                        giftSounds.add(String.format(java.util.Locale.ROOT, "%s %.2f %.2f%s", sound.getLocation().getPath(), sound.getVolume(), sound.getPitch(),
                                sound.getSound() == net.minecraft.client.sounds.SoundManager.EMPTY_SOUND ? " (no file)" : ""));
                    }
                }));
        commands(1, "class @s omori", "gamemode creative", "difficulty peaceful", "abyss abbi spare", "abyss tentacles reset", "charm @s equip none",
                "charm @s take all", "execute in omori:neighbors_room run tp @s -9.5 1 13.0 150 20");
        step(1, () -> check("the three are among the mod's sounds (their files there)", java.util.stream.Stream.of("gen_poke", "se_evil2", "se_humphrey_down")
                .allMatch(name -> mc.getResourceManager().getResource(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("omori", "sounds/abyss/" + name + ".ogg")).isPresent())));
        step(40, giftSounds::clear);
        serverCheck(2, "(NEIGHBOR'S ROOM's pool used, ABBI forgiven)", player -> {
            useAt(player, com.omori.omorimod.abyss.AbbiPools.pos(room));
            return com.omori.omorimod.abyss.AbbiPools.givingTo(player);
        });
        until(120, "her poke: OMORI's GEN_Poke, at its volume (90) and its own pitch", () -> giftSounds.contains("abyss.gen_poke 0.90 1.00"));
        until(120, "her TENTACLE going under: OMORI's se_evil2 (volume 10) and SE_humphrey_down (90)", () -> giftSounds.contains("abyss.se_evil2 0.10 1.00")
                && giftSounds.contains("abyss.se_humphrey_down 0.90 1.00"));
        step(10, () -> {
            LOGGER.info("[OMORITEST] ...heard: {}", giftSounds);
            check("...in that order, and nothing of what stood in for them", giftSounds.equals(List.of("abyss.gen_poke 0.90 1.00", "abyss.se_evil2 0.10 1.00",
                    "abyss.se_humphrey_down 0.90 1.00")));
        });
        commands(1, "abyss tentacles reset", "abyss abbi revive", "charm @s take all", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
    }
}
