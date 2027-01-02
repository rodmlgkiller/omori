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
import static com.omori.omoritest.PlaygroundTests.*;
import static com.omori.omoritest.DaddyTests.*;
import static com.omori.omoritest.WillowTests.*;
import static com.omori.omoritest.LostForestTests.*;
import static com.omori.omoritest.PyreflyMariTests.*;
import static com.omori.omoritest.MariGuideTests.*;
import static com.omori.omoritest.TvGirlTests.*;
import static com.omori.omoritest.CoreTests.*;

/**
 * The test mod's sections (OmoriTestMod: its steps and its checks are there, and what its sections share): THE ABYSS
 * and ABBI.
 */
final class AbyssTests {

    private AbyssTests() {
    }

    // ---------------------------------------------------------------- THE ABYSS

    static String abyssTp(double x, double y, double z, float yaw, float pitch) {
        return String.format(java.util.Locale.ROOT, "execute in omori:the_abyss run tp @s %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch);
    }

    /** The KEYS' hole nearest the DEEP WELL's middle (x, z), or null. */
    @Nullable
    static int[] nearestHole() {
        int[] nearest = null;
        double best = Double.MAX_VALUE;
        for (int ci = -5; ci <= 5; ci++) {
            for (int cj = -5; cj <= 5; cj++) {
                int[] at = com.omori.omorimod.deepwell.DeepWellSites.hole(ci, cj);
                if (at != null && Math.hypot(at[0], at[1]) < best) {
                    best = Math.hypot(at[0], at[1]);
                    nearest = at;
                }
            }
        }
        return nearest;
    }

    @Nullable
    static com.omori.omorimod.abyss.AbyssFigure figureNear(ServerPlayer player, com.omori.omorimod.abyss.AbyssFigure.Who who, Vec3 at, double within) {
        return player.serverLevel().getEntitiesOfClass(com.omori.omorimod.abyss.AbyssFigure.class, new AABB(at, at).inflate(within),
                f -> f.isAlive() && f.who() == who).stream().findFirst().orElse(null);
    }

    @Nullable
    static com.omori.omorimod.abyss.AbbiEntity abbiOf(ServerPlayer player) {
        Vec3 at = new Vec3(com.omori.omorimod.abyss.AbyssLayout.ABBI_X, com.omori.omorimod.abyss.AbyssLayout.Floor.FINAL.y + 1,
                com.omori.omorimod.abyss.AbyssLayout.ABBI_Z);
        return player.serverLevel().getEntitiesOfClass(com.omori.omorimod.abyss.AbbiEntity.class, new AABB(at, at).inflate(20),
                net.minecraft.world.entity.Entity::isAlive).stream().findFirst().orElse(null);
    }

    static List<com.omori.omorimod.abyss.AbbiTentacle> tentaclesOf(ServerPlayer player) {
        Vec3 at = new Vec3(com.omori.omorimod.abyss.AbyssLayout.ABBI_X, com.omori.omorimod.abyss.AbyssLayout.Floor.FINAL.y + 1,
                com.omori.omorimod.abyss.AbyssLayout.ABBI_Z);
        return player.serverLevel().getEntitiesOfClass(com.omori.omorimod.abyss.AbbiTentacle.class, new AABB(at, at).inflate(40, 12, 20),
                t -> t.isAlive() && t.deathTime == 0);
    }

    /** The nearest of her TENTACLES to that player (or null). */
    @Nullable
    static com.omori.omorimod.abyss.AbbiTentacle tentacleNear(ServerPlayer player) {
        return tentaclesOf(player).stream().min(java.util.Comparator.comparingDouble(t -> t.distanceToSqr(player))).orElse(null);
    }

    /** The music playing now (its sound event's path, "music.abyss_1"), or null. */
    @Nullable
    static String musicNow(Minecraft mc) {
        var now = ((com.omori.omorimod.mixin.client.MusicManagerAccessor) mc.getMusicManager()).omori$currentMusic();
        return now == null || !mc.getSoundManager().isActive(now) ? null : now.getLocation().getPath();
    }

    /**
     * The DEEP WELL's fixes (the user's: DADDY LONGLEGS's last line in two, to fit OMORI's box; no countdown left behind
     * down there; the KEYS' holes only on flat floor, three blocks by three, their picture laid on it; their smoke not
     * flickering) and THE ABYSS under it, built from OMORI's own maps of it (its floors as OMORI lays them out, its
     * ladders and whirlpools leading where OMORI's do, its WATERMELONS, those met down there; one built another way before
     * built again by itself), ABBI at its bottom: her fight, forgiven, and not (her EYE left, THE ABYSS still gone down
     * into); /abyss; "Mari?" not going down there.
     */
    static void sectionsAbyss(Minecraft mc) {
        var floorE = com.omori.omorimod.abyss.AbyssLayout.Floor.ENTRANCE;
        var floorH = com.omori.omorimod.abyss.AbyssLayout.Floor.HUB;
        var floor1 = com.omori.omorimod.abyss.AbyssLayout.Floor.LOWER_1;
        var floor2 = com.omori.omorimod.abyss.AbyssLayout.Floor.LOWER_2;
        var floor3 = com.omori.omorimod.abyss.AbyssLayout.Floor.LOWER_3;
        var floor4 = com.omori.omorimod.abyss.AbyssLayout.Floor.LOWER_4;
        var floorF = com.omori.omorimod.abyss.AbyssLayout.Floor.FINAL;

        section("deep_well_fixes");
        step(1, () -> SceneScreen.speed = 1);
        commands(1, "class @s omori", "gamemode creative", "difficulty peaceful", "time set noon", "effect clear @s");
        parkMari();
        daddySeenDown();
        step(1, () -> check("DADDY LONGLEGS's last line in two (eight lines now), English and Spanish",
                com.omori.omorimod.deepwell.DeepWellDaddy.LINES == 8 && net.minecraft.locale.Language.getInstance().has("headspace.omori.daddy.deep_well.7")));
        java.util.concurrent.atomic.AtomicReference<int[]> hole = new java.util.concurrent.atomic.AtomicReference<>();
        step(1, () -> {
            int found = 0, flat = 0;
            for (int ci = -5; ci <= 5; ci++) {
                for (int cj = -5; cj <= 5; cj++) {
                    int[] at = com.omori.omorimod.deepwell.DeepWellSites.hole(ci, cj);
                    if (at == null) continue;
                    found++;
                    flat += com.omori.omorimod.deepwell.DeepWellSites.flat(at[0], at[1]) ? 1 : 0;
                }
            }
            hole.set(nearestHole());
            LOGGER.info("[OMORITEST] ...{} holes round the middle, {} on flat floor; nearest {}", found, flat,
                    hole.get() == null ? null : hole.get()[0] + "," + hole.get()[1]);
            check("the KEYS' holes: every one on a flat bit of floor three blocks by three", found > 0 && flat == found);
        });
        serverCheck(1, "(by the nearest hole, on the floor)", player -> {
            int[] at = hole.get();
            if (at == null) return false;
            int top = com.omori.omorimod.deepwell.DeepWellTerrain.top(at[0], at[1] + 6);
            player.teleportTo(player.server.getLevel(com.omori.omorimod.deepwell.DeepWell.LEVEL), at[0] + 0.5, top + 1, at[1] + 6.5, 180, 30);
            return true;
        });
        serverUntil(300, "its nine blocks laid on the floor, each its piece of the hole's picture, all of one height", player -> {
            int[] at = hole.get();
            int top = com.omori.omorimod.deepwell.DeepWellTerrain.top(at[0], at[1]);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockState s = player.serverLevel().getBlockState(new BlockPos(at[0] + dx, top, at[1] + dz));
                    if (!s.is(com.omori.omorimod.deepwell.DeepWellBlocks.HOLE.get())
                            || s.getValue(com.omori.omorimod.deepwell.DeepWellBlocks.KeyHole.PART) != (dz + 1) * 3 + dx + 1) {
                        return false;
                    }
                }
            }
            return true;
        });
        step(1, () -> {
            mc.options.hideGui = true;
            int[] at = hole.get();
            int top = com.omori.omorimod.deepwell.DeepWellTerrain.top(at[0], at[1]);
            cameraAt(new Vec3(at[0] + 3.5, top + 4.5, at[1] + 4.5), new Vec3(at[0] + 0.5, top + 1, at[1] + 0.5));
        });
        step(40, () -> screenshot("omoritest_dwf_hole.png"));
        step(1, () -> {
            int[] at = hole.get();
            int top = com.omori.omorimod.deepwell.DeepWellTerrain.top(at[0], at[1]);
            cameraAt(new Vec3(at[0] + 26, top + 12, at[1] + 30), new Vec3(at[0] + 0.5, top + 14, at[1] + 0.5));
        });
        step(15, () -> screenshot("omoritest_dwf_smoke.png"));
        step(1, () -> {
            int[] at = hole.get();
            int top = com.omori.omorimod.deepwell.DeepWellTerrain.top(at[0], at[1]);
            cameraAt(new Vec3(at[0] + 4.5, top + 2.5, at[1] + 4.5), new Vec3(at[0] + 0.5, top + 22, at[1] + 0.5));
        });
        step(10, () -> screenshot("omoritest_dwf_smoke_up.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        // DADDY LONGLEGS down there: his last line in two, no countdown left behind as he goes.
        commands(1, "gamemode survival", "difficulty easy");
        serverCheck(1, "(half a minute down there, on the floor: DADDY LONGLEGS comes)", player -> {
            com.omori.omorimod.deepwell.DeepWellDaddy.seenForTests(player, false);
            com.omori.omorimod.deepwell.DeepWellDaddy.downForTests(player, com.omori.omorimod.deepwell.DeepWellDaddy.AFTER);
            return true;
        });
        serverUntil(200, "(DADDY LONGLEGS down there with it)", player -> com.omori.omorimod.deepwell.DeepWellDaddy.visitingForTests(player));
        for (int i = 0; i < com.omori.omorimod.deepwell.DeepWellDaddy.LINES; i++) {
            String key = "headspace.omori.daddy.deep_well." + i;
            until(400, "...his line " + i, () -> sceneLineIs(key));
            if (i >= 6) {
                int n = i;
                step(30, () -> screenshot("omoritest_dwf_daddy_line_" + n + ".png"));
            }
            advance(key);
        }
        step(40, () -> screenshot("omoritest_dwf_daddy_leaving_1.png"));
        step(8, () -> screenshot("omoritest_dwf_daddy_leaving_2.png"));
        step(8, () -> screenshot("omoritest_dwf_daddy_leaving_3.png"));
        step(8, () -> screenshot("omoritest_dwf_daddy_leaving_4.png"));
        until(300, "...his scene over", () -> scene() == null);
        serverUntil(120, "...gone, nothing left where he stood (no countdown down there)", player -> player.serverLevel().getEntitiesOfClass(
                com.omori.omorimod.headspace.DaddyLongLegsEntity.class, player.getBoundingBox().inflate(32)).isEmpty());
        // The hole used: down into THE ABYSS.
        commands(1, "gamemode creative");
        serverCheck(1, "(the hole used)", player -> {
            int[] at = hole.get();
            int top = com.omori.omorimod.deepwell.DeepWellTerrain.top(at[0], at[1]);
            com.omori.omorimod.abyss.TheAbyss.down(player, new BlockPos(at[0], top, at[1]));
            return true;
        });
        serverUntil(120, "used, the hole takes OMORI down into THE ABYSS: its ENTRANCE", player ->
                com.omori.omorimod.abyss.TheAbyss.isIn(player.level()) && player.getY() > floorE.y - 1);
        step(1, () -> mc.gui.getChat().clearMessages(false));
        step(50, () -> screenshot("omoritest_abyss_arrive.png"));

        section("abyss.setup");
        step(1, () -> SceneScreen.speed = 1);
        commands(1, "class @s omori", "gamemode creative", "difficulty normal", "time set noon", "effect clear @s");
        parkMari();
        daddySeenDown();
        serverCheck(1, "(OMORI has some KEYS; ABBI not beaten yet)", player -> {
            Hangman.set(player, new com.omori.omorimod.hangman.KeyData(List.of("W", "E", "L", "C", "O", "M", "T", "B", "A", "K", "S", "P"), false));
            com.omori.omorimod.abyss.TheAbyss.setAbbi(player.server, com.omori.omorimod.abyss.TheAbyss.Abbi.THERE);
            return true;
        });
        serverCheck(1, "(down into THE ABYSS)", player -> {
            com.omori.omorimod.abyss.TheAbyss.sendTo(player, floorE);
            return com.omori.omorimod.abyss.TheAbyss.isIn(player.level());
        });
        serverCheck(20, "built as OMORI's own maps of it, two blocks a tile: each floor a cave (floor wherever OMORI draws it, rock all round and over it; "
                + "its ENTRANCE too: walls along its platforms), its ladders' niches where OMORI has them, their holes down real holes through the floor "
                + "(dark all the way down), LOWER 4's whirlpools, its rocks, its WATERMELONS; ABBI'S LAIR (a long tall hall, unseen walls)", player -> {
            var level = player.serverLevel();
            int wrong = 0, floors = 0, holes = 0, smashed = 0;
            int deep = com.omori.omorimod.abyss.AbyssLayout.HOLE_DEEP;
            for (var f : com.omori.omorimod.abyss.AbyssLayout.Floor.values()) {
                if (f == floorF) continue;
                var map = f.map();
                for (int bz = -1; bz <= map.h * 2; bz++) {
                    for (int bx = -1; bx <= map.w * 2; bx++) {
                        byte c = map.cell(bx, bz);
                        BlockState at = level.getBlockState(new BlockPos(bx, f.y, bz));
                        boolean ok;
                        if (map.hole(bx, bz)) {
                            // (A ladder's hole: a rim of floor round it at the floor's height, open in the middle; under that, what fills it nothing in the way; black under it.)
                            holes++;
                            BlockPos under = new BlockPos(bx, f.y - 1, bz);
                            ok = c == com.omori.omorimod.abyss.AbyssLayout.FLOOR && at.is(com.omori.omorimod.abyss.AbyssBlocks.HOLE_RIM.get())
                                    && !at.getCollisionShape(level, new BlockPos(bx, f.y, bz)).isEmpty()
                                    && !net.minecraft.world.level.block.Block.isShapeFullBlock(at.getCollisionShape(level, new BlockPos(bx, f.y, bz)))
                                    && level.getBlockState(under).is(com.omori.omorimod.abyss.AbyssBlocks.LADDER_HOLE.get())
                                    && level.getBlockState(under).getCollisionShape(level, under).isEmpty()
                                    && level.getBlockState(new BlockPos(bx, f.y - deep + 1, bz)).is(com.omori.omorimod.abyss.AbyssBlocks.LADDER_HOLE.get())
                                    && level.getBlockState(new BlockPos(bx, f.y - deep, bz)).is(com.omori.omorimod.abyss.AbyssBlocks.BLACK.get())
                                    && level.getBlockState(new BlockPos(bx, f.y + 1, bz)).isAir();
                        } else if (c == com.omori.omorimod.abyss.AbyssLayout.FLOOR) {
                            floors++;
                            ok = (at.is(com.omori.omorimod.abyss.AbyssBlocks.FLOOR.get()) || at.is(com.omori.omorimod.abyss.AbyssBlocks.WHIRLPOOL.get()))
                                    && at.getLightEmission(level, new BlockPos(bx, f.y, bz)) == 15
                                    && !level.getBlockState(new BlockPos(bx, f.y + 1, bz)).is(com.omori.omorimod.abyss.AbyssBlocks.ROCK.get());
                        } else if (c != com.omori.omorimod.abyss.AbyssLayout.SOLID) {
                            ok = at.is(com.omori.omorimod.abyss.AbyssBlocks.BLACK.get());
                        } else {
                            ok = !com.omori.omorimod.abyss.AbyssLayout.wallAt(f, bx, bz) || at.is(com.omori.omorimod.abyss.AbyssBlocks.ROCK.get())
                                    && level.getBlockState(new BlockPos(bx, f.y + 3, bz)).is(com.omori.omorimod.abyss.AbyssBlocks.ROCK.get());
                        }
                        if (!ok && wrong++ < 4) LOGGER.info("[OMORITEST] ...{} block {} {} (cell {}) is {}", f, bx, bz, c, at);
                    }
                }
                for (var t : map.transfers) {
                    BlockPos tile = new BlockPos(t.x() * 2, f.y, t.y() * 2);
                    boolean ok = switch (t.kind()) {
                        // (A ladder's hole: black all round it under the floor.)
                        case HOLE -> level.getBlockState(tile).is(com.omori.omorimod.abyss.AbyssBlocks.HOLE_RIM.get())
                                && level.getBlockState(tile.offset(-1, -2, 0)).is(com.omori.omorimod.abyss.AbyssBlocks.BLACK.get())
                                && level.getBlockState(tile.offset(2, -deep, 2)).is(com.omori.omorimod.abyss.AbyssBlocks.BLACK.get());
                        case POOL -> level.getBlockState(tile).is(com.omori.omorimod.abyss.AbyssBlocks.WHIRLPOOL.get());
                        // (A ladder up: walked into at its foot; its shaft open over its roof.)
                        case LADDER -> level.getBlockState(tile.above()).is(com.omori.omorimod.abyss.AbyssBlocks.LADDER.get())
                                && level.getBlockState(tile.above(com.omori.omorimod.abyss.AbyssLayout.SHAFT_TOP - 1)).isAir()
                                && !level.getBlockState(tile.above(com.omori.omorimod.abyss.AbyssLayout.SHAFT_TOP)).isAir();
                    };
                    if (!ok && wrong++ < 8) LOGGER.info("[OMORITEST] ...{} way at {} {} ({}) not built", f, t.x(), t.y(), t.kind());
                }
                for (var m : map.melons) {
                    // (One smashed already, in a world that has been played in: nothing there, as it should be.)
                    int[] at = com.omori.omorimod.abyss.AbyssLayout.melonBlock(m);
                    BlockState there = level.getBlockState(new BlockPos(at[0], f.y + 1, at[1]));
                    if (there.isAir()) smashed++;
                    else if (!(there.getBlock() instanceof com.omori.omorimod.melon.WatermelonBlock)) wrong++;
                }
                for (var r : map.rocks) {
                    if (level.getBlockState(new BlockPos(r.x() * 2, f.y + 1, r.y() * 2)).isAir() && level.getBlockState(new BlockPos(r.x() * 2 + 1, f.y + 1, r.y() * 2 + 1)).isAir()) wrong++;
                }
                for (var l : map.lights) {
                    if (!level.getBlockState(BlockPos.containing(l.x(), f.y + com.omori.omorimod.abyss.AbyssLayout.SHAFT_TOP - 1, l.z())).isAir()) wrong++;
                }
            }
            // A roof over its floor (a spot of the HUB's first room), as high as it goes there.
            BlockPos spot = BlockPos.containing(12.5, floorH.y, 24.5);
            int roof = com.omori.omorimod.abyss.AbyssLayout.ceiling(floorH, spot.getX(), spot.getZ());
            boolean roofed = level.getBlockState(spot.above(roof)).isAir() && level.getBlockState(spot.above(roof + 1)).is(com.omori.omorimod.abyss.AbyssBlocks.ROCK.get());
            // The ENTRANCE: rock right beside its first platform (OMORI's tile 12, 41: a tile across), a wall as the other floors';
            // the way over the dark to the next platform (OMORI's tile 12, 16: nothing drawn, walked over) floor all the same.
            var entrance = floorE.map();
            boolean walled = entrance.cell(23, 82) == com.omori.omorimod.abyss.AbyssLayout.SOLID && entrance.cell(26, 82) == com.omori.omorimod.abyss.AbyssLayout.SOLID
                    && level.getBlockState(new BlockPos(23, floorE.y + 1, 82)).is(com.omori.omorimod.abyss.AbyssBlocks.ROCK.get())
                    && level.getBlockState(new BlockPos(26, floorE.y + 2, 82)).is(com.omori.omorimod.abyss.AbyssBlocks.ROCK.get());
            boolean darkWay = level.getBlockState(new BlockPos(24, floorE.y, 32)).is(com.omori.omorimod.abyss.AbyssBlocks.FLOOR.get()) && entrance.tint(24, 32) == 0;
            int x0 = com.omori.omorimod.abyss.AbyssLayout.LAIR_X0, z0 = com.omori.omorimod.abyss.AbyssLayout.LAIR_Z0, tall = com.omori.omorimod.abyss.AbyssLayout.LAIR_TALL;
            boolean lair = level.getBlockState(new BlockPos(x0 + 3, floorF.y, z0 + 3)).is(com.omori.omorimod.abyss.AbyssBlocks.BLACK.get())
                    && level.getBlockState(new BlockPos(x0 + 9, floorF.y + 6, z0 - 1)).is(com.omori.omorimod.abyss.AbyssBlocks.SHELL.get())
                    && level.getBlockState(new BlockPos(x0 + 30, floorF.y + tall + 1, z0 + 5)).is(com.omori.omorimod.abyss.AbyssBlocks.SHELL.get())
                    && level.getBlockState(new BlockPos(x0 + 30, floorF.y + tall, z0 + 5)).isAir()
                    && level.getBlockState(new BlockPos(com.omori.omorimod.abyss.AbyssLayout.LAIR_LADDER_X, floorF.y + 1, z0)).is(com.omori.omorimod.abyss.AbyssBlocks.LADDER.get())
                    && com.omori.omorimod.abyss.AbyssLayout.LAIR_X1 - x0 == 127 && tall == 38;
            LOGGER.info("[OMORITEST] ...{} blocks of floor, {} of ladders' holes, {} not as OMORI's maps ({} WATERMELONS smashed already); roofed {}; the ENTRANCE "
                    + "walled {} dark way {}; lair {}", floors, holes, wrong, smashed, roofed, walled, darkWay, lair);
            return floors > 8000 && holes == 9 * 4 && wrong == 0 && roofed && walled && darkWay && lair;
        });
        serverCheck(1, "its floors as OMORI lays them out: the HUB 40 tiles by 40, LOWER 4 55 by 55, ABBI's room's wall 64 tiles long; its ways lead where "
                + "OMORI's do (the HUB's two holes to LOWER 1, LOWER 4's ten pairs of whirlpools, its one ladder to ABBI)", player -> {
            var hub = floorH.map();
            var l4 = floor4.map();
            long holes = hub.transfers.stream().filter(t -> t.kind() == com.omori.omorimod.abyss.AbyssLayout.Transfer.Kind.HOLE && t.to() == floor1).count();
            long pools = l4.transfers.stream().filter(t -> t.kind() == com.omori.omorimod.abyss.AbyssLayout.Transfer.Kind.POOL).count();
            boolean paired = l4.transfers.stream().filter(t -> t.kind() == com.omori.omorimod.abyss.AbyssLayout.Transfer.Kind.POOL).allMatch(t ->
                    l4.transfers.stream().anyMatch(o -> o.x() == t.tx() && o.y() == t.ty() && o.tx() == t.x() && o.ty() == t.y()));
            long toAbbi = l4.transfers.stream().filter(t -> t.to() == floorF).count();
            return hub.w == 40 && hub.h == 40 && l4.w == 55 && l4.h == 55 && holes == 2 && pools == 20 && paired && toAbbi == 1
                    && l4.skeletons.size() == 8 && l4.littleOnes.size() == 11 && l4.spawns.size() == 11 && floor2.map().lights.size() == 1 && l4.lights.size() == 3;
        });

        section("abyss.old");
        // THE ABYSS of a world built by an older version of the mod (its floors were other ones), someone left down in it.
        commands(1, "class @s omori", "gamemode creative");
        serverCheck(1, "(down there)", player -> {
            com.omori.omorimod.abyss.TheAbyss.sendTo(player, floorE);
            return true;
        });
        BlockPos junk = new BlockPos(-27, 209, -30);
        serverCheck(20, "(THE ABYSS as an older version built it: other blocks, its own creatures; OMORI left where its floor was)", player -> {
            var level = player.serverLevel();
            level.setBlock(junk, com.omori.omorimod.abyss.AbyssBlocks.STATIC.get().defaultBlockState(), 3);
            level.setBlock(junk.below(), com.omori.omorimod.abyss.AbyssBlocks.BLACK.get().defaultBlockState(), 3);
            var old = com.omori.omorimod.abyss.AbyssEntities.FIGURE.get().create(level);
            old.setWho(com.omori.omorimod.abyss.AbyssFigure.Who.BONES);
            old.moveTo(-25.5, 210, -29.5, 0, 0);
            old.addTag("omori_abyss:fig_3");
            level.addFreshEntity(old);
            com.omori.omorimod.abyss.TheAbyss.setBuilt(player.server, 2);
            player.teleportTo(level, -27.5, 210, -29.5, -90, 0);
            return true;
        });
        serverUntil(400, "found built another way with someone down there: built again by itself (what was there cleared), OMORI set down at its ENTRANCE", player -> {
            var level = player.serverLevel();
            return com.omori.omorimod.abyss.TheAbyss.built(player.server) == com.omori.omorimod.abyss.AbyssBuilder.VERSION && level.getBlockState(junk).isAir()
                    && level.getBlockState(junk.below()).isAir() && player.position().distanceTo(com.omori.omorimod.abyss.TheAbyss.arrival()) < 1.5
                    && level.getBlockState(BlockPos.containing(player.getX(), floorE.y, player.getZ())).is(com.omori.omorimod.abyss.AbyssBlocks.FLOOR.get());
        });
        serverUntil(200, "...those of the old one gone", player -> player.serverLevel().getEntitiesOfClass(com.omori.omorimod.abyss.AbyssFigure.class,
                new AABB(-40, 190, -40, -10, 230, -10)).isEmpty());
        step(40, () -> screenshot("omoritest_abyss_rebuilt.png"));

        section("abyss.floors");
        // Seen through OMORI's own eyes, whatever was chosen.
        commands(1, "class @s omori", "gamemode creative", "effect clear @s");
        serverCheck(1, "(at its ENTRANCE)", player -> {
            com.omori.omorimod.abyss.TheAbyss.sendTo(player, floorE);
            return true;
        });
        step(1, () -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
        until(40, "seen through OMORI's own eyes down there (first person, kept so)", () -> mc.options.getCameraType() == net.minecraft.client.CameraType.FIRST_PERSON);
        Vec3 arrive = com.omori.omorimod.abyss.TheAbyss.arrival();
        serverUntil(200, "the ENTRANCE: no HITCHHIKER down there; the Z KEY at the end of its first platform (where OMORI's is), the only KEY there (the "
                + "KEYS OMORI has no longer float round it)", player ->
                figureNear(player, com.omori.omorimod.abyss.AbyssFigure.Who.HITCHHIKER, player.position(), 80) == null
                        && player.serverLevel().getEntitiesOfClass(KeyEntity.class, new AABB(arrive, arrive).inflate(90, 24, 140)).size() == 1
                        && !player.serverLevel().getEntitiesOfClass(KeyEntity.class, new AABB(com.omori.omorimod.abyss.AbyssSpawns.Z_KEY,
                        com.omori.omorimod.abyss.AbyssSpawns.Z_KEY).inflate(2), k -> k.letter() == 'Z').isEmpty());
        until(200, "its sound, as OMORI's map: its sub bass (AMB_sub_bass), no music", () -> "abyss.amb_sub_bass".equals(
                com.omori.omorimod.client.AbyssClient.ambienceForTests()) && musicNow(mc) == null);
        until(100, "its ground drawn as OMORI draws it, block by block", () -> com.omori.omorimod.client.AbyssClient.drawnForTests()[0] > 40);
        step(1, () -> mc.gui.getChat().clearMessages(false));
        step(10, () -> screenshot("omoritest_abyss_entrance.png"));
        step(1, () -> mc.options.hideGui = true);
        abyssView(floorE, 9, 56, 10, 50, "entrance_walls");
        abyssView(floorE, 12, 43, 12, 40, "entrance_z_key");
        abyssView(floorE, 12, 19, 12, 15, "entrance_gap");
        abyssView(floorE, 10, 8, 10, 5, "entrance_hole");
        // Its ladder down: standing in a real hole through the floor, going down into the dark (not a picture on the floor).
        serverCheck(20, "(by the ENTRANCE's hole, looking down it)", player -> {
            Vec3 by = abyssTile(floorE, 10, 6);
            com.omori.omorimod.abyss.TheAbyss.sendTo(player, by.add(0, 0, 0.7), 180);
            return true;
        });
        step(1, () -> mc.player.setXRot(55));
        step(30, () -> screenshot("omoritest_abyss_hole_3d.png"));
        step(1, () -> {
            Vec3 by = abyssTile(floorE, 10, 6);
            cameraAt(by.add(0, 3.4, 1.4), by.add(0, -3, -2.2));
        });
        step(30, () -> screenshot("omoritest_abyss_hole_3d_above.png"));
        step(1, () -> cameraAt(null, null));
        until(20, "the ENTRANCE's ladder down drawn standing in its hole (one ladder: this floor has no other)",
                () -> com.omori.omorimod.client.AbyssClient.drawnForTests()[1] == 1);
        // Over the dark between two platforms, where OMORI draws nothing under its feet, it walks.
        Vec3 gap = abyssTile(floorE, 12, 16);
        serverCheck(1, "(by the way over the dark to the next platform, facing it)", player -> {
            Vec3 from = abyssTile(floorE, 12, 18);
            com.omori.omorimod.abyss.TheAbyss.sendTo(player, from, 180);
            return true;
        });
        step(1, () -> mc.options.hideGui = false);
        step(10, () -> mc.options.keyUp.setDown(true));
        serverUntil(120, "over the dark from one platform to the next, where OMORI draws nothing under its feet: walked across", player ->
                player.getZ() < gap.z - 3 && Math.abs(player.getY() - gap.y) < 0.1);
        step(1, () -> mc.options.keyUp.setDown(false));
        // The HUB: OMORI's music for it; its rooms.
        step(1, () -> mc.options.hideGui = false);
        serverCheck(20, "(to the HUB)", player -> {
            com.omori.omorimod.abyss.TheAbyss.sendTo(player, floorH);
            return true;
        });
        until(400, "the HUB: OMORI's own music for it, \"Undertow\" (dw_abyss, as quiet as OMORI plays it there), its name in the corner",
                () -> "Undertow".equals(com.omori.omorimod.client.NowPlaying.shownForTests()) && "music.abyss_1".equals(musicNow(mc)));
        until(100, "...the waterfalls' rush under it (BGS_Waterfall)", () -> "abyss.bgs_waterfall".equals(com.omori.omorimod.client.AbyssClient.ambienceForTests()));
        until(100, "...bubbles rising from its floor (still under the sea)", () -> com.omori.omorimod.client.AbyssClient.bubblesForTests() > 5);
        step(20, () -> screenshot("omoritest_abyss_hub.png"));
        abyssView(floorH, 6, 13, 4, 9, "hub_ladder_up");
        abyssView(floorH, 31, 10, 33, 8, "hub_rock_melon");
        abyssView(floorH, 33, 27, 33, 30, "hub_hole");
        Object[][] floors = {{floor1, "lower_1", "music.abyss_2"}, {floor2, "lower_2", "music.abyss_3"}, {floor3, "lower_3", "music.abyss_4"},
                {floor4, "lower_4", "music.abyss_4"}};
        step(1, () -> mc.options.hideGui = false);
        for (Object[] f : floors) {
            serverCheck(20, "(to " + f[1] + ")", player -> {
                com.omori.omorimod.abyss.TheAbyss.sendTo(player, (com.omori.omorimod.abyss.AbyssLayout.Floor) f[0]);
                return true;
            });
            until(400, "...on " + f[1] + ": \"Undertow\" as OMORI plays it there (" + f[2] + ")", () -> f[2].equals(musicNow(mc)));
            step(30, () -> screenshot("omoritest_abyss_" + f[1] + ".png"));
        }
        abyssView(floor1, 20, 23, 24, 21, "lower_1_cave");
        abyssView(floor2, 33, 15, 34, 12, "lower_2_light");
        // Its waterfalls down the caves' walls.
        var hubFall = com.omori.omorimod.abyss.AbyssLayout.falls().stream().filter(x -> x.floor() == floorH).findFirst().orElseThrow();
        Vec3 fallFoot = new Vec3(hubFall.x(), floorH.y + 1, hubFall.z());
        commands(20, abyssTp(fallFoot.x + hubFall.nx() * 3 + hubFall.nz() * 1.5, fallFoot.y, fallFoot.z + hubFall.nz() * 3 + hubFall.nx() * 1.5,
                (float) Math.toDegrees(Math.atan2(hubFall.nx(), -hubFall.nz())), -10));
        step(30, () -> screenshot("omoritest_abyss_waterfall.png"));
        step(1, () -> check("its waterfalls where OMORI's are nearest a wall (the HUB's six, LOWER 1's five, LOWER 2's one)",
                com.omori.omorimod.abyss.AbyssLayout.falls().size() == 12));
        // LOWER 4: its skeletons, as OMORI has them.
        abyssView(floor4, 32, 18, 32, 15, "skeleton");
        serverUntil(200, "LOWER 4: a skeleton chained to its wall where OMORI has one", player -> figureNear(player, com.omori.omorimod.abyss.AbyssFigure.Who.BONES,
                abyssTile(floor4, 32, 16), 2) != null);
        serverCheck(1, "(looked at)", player -> {
            figureNear(player, com.omori.omorimod.abyss.AbyssFigure.Who.BONES, abyssTile(floor4, 32, 16), 2).interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            return true;
        });
        until(60, "...\"It is not alive.\"", () -> messageIs("abyss.omori.not_alive"));
        abyssView(floor4, 6, 35, 6, 33, "aubrey");
        serverUntil(200, "AUBREY?: a skeleton with her bow", player -> figureNear(player, com.omori.omorimod.abyss.AbyssFigure.Who.AUBREY,
                abyssTile(floor4, 6, 34), 2) != null);
        serverCheck(1, "(looked at)", player -> {
            figureNear(player, com.omori.omorimod.abyss.AbyssFigure.Who.AUBREY, abyssTile(floor4, 6, 34), 2).interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            return true;
        });
        until(60, "...the first time: \"Sniff... Sniff... OMORI...\"", () -> messageIs("abyss.omori.aubrey.0"));
        step(1, () -> mc.options.hideGui = false);
        step(20, () -> screenshot("omoritest_abyss_aubrey_sniff.png"));
        step(1, () -> mc.options.hideGui = true);
        serverCheck(40, "(looked at again)", player -> {
            figureNear(player, com.omori.omorimod.abyss.AbyssFigure.Who.AUBREY, abyssTile(floor4, 6, 34), 2).interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            return true;
        });
        until(60, "...then: \"It is not alive.\"", () -> messageIs("abyss.omori.not_alive"));
        abyssView(floor4, 31, 31, 31, 29, "lying_skeleton_ladder");
        serverCheck(1, "(the skeleton lying by the ladder to ABBI looked at)", player -> {
            var lying = figureNear(player, com.omori.omorimod.abyss.AbyssFigure.Who.LYING, abyssTile(floor4, 31, 29), 2);
            if (lying == null) return false;
            lying.interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            return true;
        });
        until(60, "the skeletons lying on its floor: \"It is not alive.\"", () -> messageIs("abyss.omori.not_alive"));
        abyssView(floor4, 25, 10, 24, 9, "whirlpool");
        abyssView(floor4, 15, 47, 15, 45, "little_one");
        serverUntil(200, "LOWER 4: LITTLE ONES where OMORI has them", player ->
                figureNear(player, com.omori.omorimod.abyss.AbyssFigure.Who.LITTLE_ONE, abyssTile(floor4, 15, 45), 1.5) != null);
        // Its creatures where OMORI has them.
        serverCheck(20, "(to LOWER 4's ANGI)", player -> {
            Vec3 at = abyssTile(floor4, 22, 25);
            player.teleportTo(player.serverLevel(), at.x, at.y, at.z, 180, 0);
            return true;
        });
        serverUntil(300, "its creatures where they live (LOWER 4's: ANGIS, MERCIS, LILIS; giving nothing)", player -> {
            var near = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.something.SomethingMob.class, player.getBoundingBox().inflate(40, 6, 40));
            return near.size() >= 2 && near.stream().allMatch(com.omori.omorimod.something.SomethingMob::givesNothing)
                    && near.stream().anyMatch(m -> m.kind() == com.omori.omorimod.something.SomethingKind.ANGI);
        });
        step(30, () -> screenshot("omoritest_abyss_angi.png"));
        // Her lair, ABBI asleep: a thick dark, her drone (bs_loop7), no music.
        serverCheck(20, "(to ABBI'S LAIR)", player -> {
            com.omori.omorimod.abyss.TheAbyss.sendTo(player, floorF);
            return true;
        });
        until(300, "ABBI'S LAIR, her asleep: a thick dark (none of her to be seen), its drone (bs_loop7), no music", () ->
                com.omori.omorimod.client.AbyssClient.lairDarkForTests() > 0.99F && "abyss.bs_loop7".equals(com.omori.omorimod.client.AbyssClient.ambienceForTests())
                        && musicNow(mc) == null);
        step(20, () -> screenshot("omoritest_abyss_lair.png"));
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival");
        serverCheck(1, "a WATERMELON of the HUB's smashed: what OMORI's holds there (a CHEESEBURGER)", player -> {
            var m = floorH.map().melons.stream().filter(x -> x.item().equals("cheeseburger")).findFirst().orElseThrow();
            int[] at = com.omori.omorimod.abyss.AbyssLayout.melonBlock(m);
            BlockPos pos = new BlockPos(at[0], floorH.y + 1, at[1]);
            var level = player.serverLevel();
            level.getChunk(pos);
            if (!(level.getBlockState(pos).getBlock() instanceof com.omori.omorimod.melon.WatermelonBlock w) || m.x() != 32 || m.y() != 9) return false;
            w.smash(level, pos, player);
            level.removeBlock(pos, false);
            var burger = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("omori", m.item()));
            return !level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(pos).inflate(2), e -> e.getItem().is(burger)).isEmpty();
        });
        serverCheck(1, "...one of LOWER 4's: its CHARM (the BASEBALL CAP)", player -> {
            var m = floor4.map().melons.stream().filter(x -> x.item().equals("baseball_cap")).findFirst().orElseThrow();
            int[] at = com.omori.omorimod.abyss.AbyssLayout.melonBlock(m);
            BlockPos pos = new BlockPos(at[0], floor4.y + 1, at[1]);
            var level = player.serverLevel();
            level.getChunk(pos);
            if (!(level.getBlockState(pos).getBlock() instanceof com.omori.omorimod.melon.WatermelonBlock w)) return false;
            boolean had = CharmUtil.get(player).owned().contains("baseball_cap");
            w.smash(level, pos, player);
            level.removeBlock(pos, false);
            return had || CharmUtil.get(player).owned().contains("baseball_cap");
        });
        commands(1, "gamemode creative");

        section("abyss.holes");
        // Every ladder's hole down: none of OMORI's flat picture of it (a hole, a ladder drawn down it) left on the floor round
        // the real one: its tile of the floor's picture is the floor OMORI lays under that.
        commands(1, "class @s omori", "gamemode creative", "effect clear @s");
        step(1, () -> {
            int tiles = 0, black = 0, ladder = 0;
            for (var f : com.omori.omorimod.abyss.AbyssLayout.Floor.values()) {
                if (f == floorF) continue;
                try (var in = mc.getResourceManager().open(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("omori", "textures/abyss/ground_" + f.key + ".png"));
                     var image = com.mojang.blaze3d.platform.NativeImage.read(in)) {
                    // (The colours of OMORI's ladder tiles, DW_Abyss 12, 2 and 13, 2..3: its pink, its three dark reds. Nowhere in a floor's picture.)
                    for (int y = 0; y < image.getHeight(); y++) {
                        for (int x = 0; x < image.getWidth(); x++) {
                            int c = image.getPixelRGBA(x, y), rgb = (c & 0xFF) << 16 | c & 0xFF00 | c >> 16 & 0xFF;
                            if (rgb == 0xF600F9 || rgb == 0x830025 || rgb == 0x32000E || rgb == 0x180007) ladder++;
                        }
                    }
                    // (The black of the hole OMORI draws: none on a hole's tile.)
                    for (var t : f.map().transfers) {
                        if (t.kind() != com.omori.omorimod.abyss.AbyssLayout.Transfer.Kind.HOLE) continue;
                        tiles++;
                        for (int y = 0; y < 32; y++) {
                            for (int x = 0; x < 32; x++) {
                                if ((image.getPixelRGBA(t.x() * 32 + x, t.y() * 32 + y) & 0xFFFFFF) == 0) black++;
                            }
                        }
                    }
                } catch (java.io.IOException e) {
                    ladder = -1;
                    break;
                }
            }
            LOGGER.info("[OMORITEST] ...{} holes' tiles: {} pixels of OMORI's flat ladders in the floors' pictures, {} of its holes' black on those tiles", tiles, ladder, black);
            check("the floors' pictures: nothing of OMORI's flat picture of a ladder down its hole left in them (on a hole's tile, the floor OMORI "
                    + "lays under it instead), all nine holes", tiles == 9 && ladder == 0 && black == 0);
        });
        step(1, () -> mc.options.hideGui = true);
        for (var f : com.omori.omorimod.abyss.AbyssLayout.Floor.values()) {
            if (f == floorF) continue;
            for (var t : f.map().transfers) {
                if (t.kind() != com.omori.omorimod.abyss.AbyssLayout.Transfer.Kind.HOLE) continue;
                // (Seen from where one comes to it, from over OMORI's head: the rim all round it, the ladder across.)
                int[] side = com.omori.omorimod.abyss.AbyssLayout.ladderSide(t);
                Vec3 middle = abyssTile(f, t.x(), t.y()), from = middle.add(-side[0] * 2.6, 0, -side[1] * 2.6);
                float yaw = (float) Math.toDegrees(Math.atan2(-side[0], side[1]));
                serverCheck(20, "(by " + f.key + "'s hole at " + t.x() + ", " + t.y() + ")", player -> {
                    com.omori.omorimod.abyss.TheAbyss.sendTo(player, from, yaw);
                    return com.omori.omorimod.abyss.AbyssLayout.floorAt(f, (int) Math.floor(from.x), (int) Math.floor(from.z));
                });
                step(10, () -> cameraAt(middle.add(-side[0] * 1.9, 2.5, -side[1] * 1.9), middle.add(side[0] * 0.3, -1.2, side[1] * 0.3)));
                step(30, () -> screenshot("omoritest_abyss_hole_" + f.key + "_" + t.x() + "_" + t.y() + ".png"));
                step(1, () -> cameraAt(null, null));
            }
        }
        // (The HUB's, as one walks up to it along its passage; the ENTRANCE's, looked down into.)
        abyssView(floorH, 33, 27, 33, 30, "hub_hole");
        serverCheck(20, "(by the ENTRANCE's hole, looking down it)", player -> {
            Vec3 by = abyssTile(floorE, 10, 6);
            com.omori.omorimod.abyss.TheAbyss.sendTo(player, by.add(0, 0, 0.7), 180);
            return true;
        });
        step(1, () -> mc.player.setXRot(55));
        step(30, () -> screenshot("omoritest_abyss_hole_3d.png"));
        step(1, () -> mc.options.hideGui = false);

        section("abyss.ways");
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "effect give @s minecraft:resistance 600 4 true");
        // Down a ladder: the HUB's hole (33, 30), to LOWER 1 (34, 28), as OMORI's leads.
        Vec3 hubHole = abyssTile(floorH, 33, 30), below = abyssTile(floor1, 34, 28), back = abyssTile(floorH, 33, 29);
        serverCheck(1, "(by the HUB's hole)", player -> {
            com.omori.omorimod.abyss.TheAbyss.sendTo(player, hubHole.add(0, 0, -4), 0);
            return true;
        });
        step(1, () -> mc.options.hideGui = true);
        step(1, () -> mc.player.setXRot(35));
        step(20, () -> screenshot("omoritest_abyss_hole_down.png"));
        step(1, () -> mc.options.hideGui = false);
        serverCheck(40, "(onto the hole)", player -> {
            player.teleportTo(hubHole.x, hubHole.y, hubHole.z);
            return true;
        });
        step(6, () -> screenshot("omoritest_abyss_climbing_down.png"));
        serverUntil(80, "stepped onto a ladder's hole: OMORI's eyes down it, the screen dark; OMORI on LOWER 1 where OMORI's ladder sets it down, at the foot of "
                + "the ladder up, facing away from it", player -> Math.abs(player.getY() - below.y) < 0.6 && Math.hypot(player.getX() - below.x, player.getZ() - below.z) < 0.7
                && Math.abs(net.minecraft.util.Mth.wrapDegrees(player.getYRot())) < 20);
        step(40, () -> screenshot("omoritest_abyss_climbed_down.png"));
        commands(1, abyssTp(below.x, below.y, below.z + 2, 180, -20));
        step(1, () -> mc.options.hideGui = true);
        step(20, () -> screenshot("omoritest_abyss_ladder_up.png"));
        step(1, () -> mc.options.hideGui = false);
        // Up it again: into its niche.
        serverCheck(30, "(into the ladder's niche)", player -> {
            Vec3 niche = abyssTile(floor1, 34, 27);
            player.teleportTo(niche.x, niche.y, niche.z);
            return true;
        });
        serverUntil(80, "walked into the ladder up, in its niche: OMORI's eyes up it, the screen dark; OMORI back on the HUB, beside its hole", player ->
                Math.abs(player.getY() - back.y) < 0.6 && Math.hypot(player.getX() - back.x, player.getZ() - back.z) < 0.7);
        // LOWER 4's whirlpools: (24, 9) and (38, 35), as OMORI pairs them.
        Vec3 poolA = abyssTile(floor4, 24, 9), poolB = abyssTile(floor4, 38, 35);
        serverCheck(40, "(onto a whirlpool of LOWER 4)", player -> {
            player.teleportTo(player.serverLevel(), poolA.x, poolA.y, poolA.z, 0, 20);
            return true;
        });
        serverUntil(100, "stepped on, a whirlpool takes OMORI to the one OMORI pairs it with, onto it", player ->
                Math.hypot(player.getX() - poolB.x, player.getZ() - poolB.z) < 0.7 && Math.abs(player.getY() - poolB.y) < 1);
        serverCheck(80, "...which doesn't take it back while it stays on it", player -> Math.hypot(player.getX() - poolB.x, player.getZ() - poolB.z) < 0.7);
        step(1, () -> {
            mc.gui.getChat().clearMessages(false);
            mc.options.hideGui = true;
            mc.player.setXRot(40);
        });
        step(20, () -> screenshot("omoritest_abyss_whirlpool_on.png"));
        step(1, () -> mc.options.hideGui = false);
        serverCheck(1, "(off it)", player -> {
            Vec3 off = abyssBy(floor4, 38, 35);
            player.teleportTo(off.x, off.y, off.z);
            return true;
        });
        serverCheck(40, "(and on it again)", player -> {
            player.teleportTo(poolB.x, poolB.y, poolB.z);
            return true;
        });
        serverUntil(100, "...stepped off and on again: back to the first", player -> Math.hypot(player.getX() - poolA.x, player.getZ() - poolA.z) < 0.7);
        // A ray of light (LOWER 2's, where OMORI's HITCHHIKER waits): leave? no; and again, yes: back up to the DEEP WELL.
        var ray = floor2.map().lights.get(0);
        Vec3 byRay = abyssBy(floor2, 34, 12);
        commands(40, abyssTp(byRay.x, byRay.y, byRay.z, (float) Math.toDegrees(Math.atan2(-(ray.x() - byRay.x), ray.z() - byRay.z)), -12));
        step(1, () -> check("LOWER 2's ray of light where OMORI's HITCHHIKER waits (its tile 34, 12)", ray.x() == 69 && ray.z() == 25));
        step(1, () -> mc.options.hideGui = true);
        step(30, () -> screenshot("omoritest_abyss_light_ray.png"));
        step(1, () -> mc.options.hideGui = false);
        serverCheck(1, "(under it)", player -> {
            player.teleportTo(ray.x(), floor2.y + 1, ray.z());
            return true;
        });
        until(200, "under a ray of light: its light...", () -> sceneLineIs("abyss.omori.light.0"));
        advance("abyss.omori.light.0");
        until(160, "...leave THE ABYSS? (YES, NO)", () -> sceneLineIs("abyss.omori.light.1") && scene().choices().size() == 2);
        step(20, () -> screenshot("omoritest_abyss_light_ask.png"));
        step(1, () -> scene().choose(1));
        until(100, "NO: nothing", () -> scene() == null);
        serverCheck(60, "...still down there, not asked again while under it", player -> com.omori.omorimod.abyss.TheAbyss.isIn(player.level())
                && com.omori.omorimod.headspace.ForestStory.playing(player) == null);
        serverCheck(1, "(out of it)", player -> {
            player.teleportTo(byRay.x, byRay.y, byRay.z);
            return true;
        });
        serverCheck(20, "(under it again)", player -> {
            player.teleportTo(ray.x(), floor2.y + 1, ray.z());
            return true;
        });
        until(200, "under it again: asked again", () -> sceneLineIs("abyss.omori.light.0"));
        advance("abyss.omori.light.0");
        until(160, "(asked)", () -> sceneLineIs("abyss.omori.light.1") && scene().choices().size() == 2);
        step(1, () -> scene().choose(0));
        serverUntil(200, "YES: back up in the DEEP WELL", player -> com.omori.omorimod.deepwell.DeepWell.isIn(player.level()));
        step(40, () -> screenshot("omoritest_abyss_back_up.png"));
        commands(1, "effect clear @s");

        section("abyss.little_one");
        // (Not to be hunted meanwhile by LOWER 4's creatures: they leave a creative player alone.)
        commands(1, "class @s omori", "gamemode creative");
        Vec3 little = abyssTile(floor4, 15, 45), aside = abyssBy(floor4, 15, 45);
        serverCheck(1, "(by a LITTLE ONE in LOWER 4)", player -> {
            com.omori.omorimod.abyss.TheAbyss.sendTo(player, aside, 0);
            return true;
        });
        serverUntil(200, "(a LITTLE ONE lying there, all of it to see)", player -> {
            var one = figureNear(player, com.omori.omorimod.abyss.AbyssFigure.Who.LITTLE_ONE, little, 1);
            return one != null && one.opacity() == 1;
        });
        for (int i = 0; i < 12; i++) {
            serverCheck(i == 0 ? 5 : 6, "(stepped on)", player -> {
                player.teleportTo(little.x, little.y, little.z);
                return true;
            });
            serverCheck(6, "(off it)", player -> {
                player.teleportTo(aside.x, aside.y, aside.z);
                return true;
            });
        }
        serverCheck(2, "stepped on (it squelches, whimpers), a LITTLE ONE fades step after step as OMORI counts them (twelve times: 75 of 255 left)", player -> {
            var one = figureNear(player, com.omori.omorimod.abyss.AbyssFigure.Who.LITTLE_ONE, little, 1);
            if (one != null) LOGGER.info("[OMORITEST] ...{} steps, opacity {}", one.stepsForTests(), one.opacity());
            return one != null && one.stepsForTests() == 12 && Math.abs(one.opacity() - 75 / 255F) < 0.01F;
        });
        step(1, () -> {
            mc.options.hideGui = true;
            cameraAt(aside.add(0.5, 1.3, 0.5), little.add(0, 0.3, 0));
        });
        step(10, () -> screenshot("omoritest_abyss_little_one_fading.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        for (int i = 0; i < 7; i++) {
            serverCheck(6, "(stepped on)", player -> {
                player.teleportTo(little.x, little.y, little.z);
                return true;
            });
            serverCheck(6, "(off it)", player -> {
                player.teleportTo(aside.x, aside.y, aside.z);
                return true;
            });
        }
        serverUntil(60, "...the nineteenth time: gone, sorry (no word said)", player -> figureNear(player, com.omori.omorimod.abyss.AbyssFigure.Who.LITTLE_ONE, little, 1) == null);

        section("abyss.abbi");
        step(1, () -> SceneScreen.speed = 1);
        commands(1, "class @s omori", "gamemode survival", "difficulty normal", "effect clear @s");
        double abbiX = com.omori.omorimod.abyss.AbyssLayout.ABBI_X, abbiZ = com.omori.omorimod.abyss.AbyssLayout.ABBI_Z;
        serverCheck(1, "(OMORI of level 43; ABBI there, asleep, as before she was ever fought)", player -> {
            com.omori.omorimod.exp.OmoriExp.setLevelAndSync(player, 43);
            player.setHealth(player.getMaxHealth());
            com.omori.omorimod.abyss.TheAbyss.revive(player.server);
            com.omori.omorimod.abyss.TheAbyss.sendTo(player, floorF);
            return true;
        });
        serverUntil(300, "into her lair as by its ladder: at its foot, by its north wall, facing into the hall", player ->
                Math.hypot(player.getX() - com.omori.omorimod.abyss.AbyssLayout.LAIR_ARRIVE_X, player.getZ() - com.omori.omorimod.abyss.AbyssLayout.LAIR_ARRIVE_Z) < 0.7);
        Vec3 picnicAt = com.omori.omorimod.abyss.AbyssSpawns.PICNIC;
        serverUntil(200, "the dark picnic by her ladder (where OMORI has it): rested at, HEART whole again, OMORI comes back there if it falls", player -> {
            var picnic = figureNear(player, com.omori.omorimod.abyss.AbyssFigure.Who.PICNIC, picnicAt, 2);
            if (picnic == null) return false;
            player.setHealth(player.getMaxHealth() / 2);
            picnic.interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            return player.getHealth() >= player.getMaxHealth() && player.getRespawnPosition() != null
                    && player.getRespawnDimension() == com.omori.omorimod.abyss.TheAbyss.LEVEL;
        });
        step(1, () -> {
            mc.options.hideGui = true;
            cameraAt(picnicAt.add(2.6, 1.5, -3.4), picnicAt.add(0.4, 0.8, -1.5));
        });
        step(30, () -> screenshot("omoritest_abyss_picnic.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        commands(1, abyssTp(abbiX - 30, floorF.y + 1, abbiZ, -90, -4));
        serverUntil(300, "ABBI in her lair, asleep, where OMORI has her along it", player -> {
            var abbi = abbiOf(player);
            return abbi != null && abbi.state() == com.omori.omorimod.abyss.AbbiEntity.State.ASLEEP && Math.abs(abbi.getX() - abbiX) < 0.1;
        });
        serverCheck(1, "her fight meant for an OMORI of level 43 (the user's): she is of that level (one made for another before, too), her HEART fifty of that "
                + "OMORI's hits", player -> {
            var abbi = abbiOf(player);
            float hits = abbi.getMaxHealth() * abbi.heartScale() / com.omori.omorimod.foe.OmoriFoe.omoriHit(com.omori.omorimod.stats.OmoriStats.defaultsForLevel(43));
            LOGGER.info("[OMORITEST] ...level {}, HEART {} = {} hits; an OMORI of level 43: HEART {}", abbi.omoriLevel(), abbi.getMaxHealth() * abbi.heartScale(), hits,
                    com.omori.omorimod.stats.OmoriStats.defaultsForLevel(43).heart());
            return abbi.omoriLevel() == 43 && com.omori.omorimod.abyss.AbyssFoeKind.ABBI.fewestLevel() == 43 && com.omori.omorimod.abyss.AbyssFoeKind.TENTACLE.mostLevel() == 43
                    && Math.abs(hits - 50) < 0.5F && abbi.getHealth() >= abbi.getMaxHealth();
        });
        until(200, "...unseen in her lair's thick dark", () -> com.omori.omorimod.client.AbyssClient.lairDarkForTests() > 0.99F);
        step(30, () -> screenshot("omoritest_abbi_dark.png"));
        commands(1, abyssTp(abbiX - 18, floorF.y + 1, abbiZ, -90, -6));
        serverUntil(100, "come near enough, she wakes (OMORI's se_evil9): the dark going", player -> {
            var abbi = abbiOf(player);
            return abbi != null && abbi.fighting();
        });
        until(100, "her fight's music at once (OMORI's: bs_loop9, slowed), its name in the corner", () -> "ABBI".equals(com.omori.omorimod.client.NowPlaying.shownForTests())
                && "music.abbi".equals(musicNow(mc)));
        step(1, () -> mc.gui.getChat().clearMessages(false));
        step(10, () -> screenshot("omoritest_abbi_waking.png"));
        serverUntil(160, "her four TENTACLES up out of the ground in front of her: the fight", player -> {
            var abbi = abbiOf(player);
            if (abbi == null || abbi.state() != com.omori.omorimod.abyss.AbbiEntity.State.FIGHT || tentaclesOf(player).size() != 4) {
                return false;
            }
            // (Her turns and theirs held from the start: one thing at a time.)
            abbi.holdTurnsForTests(true);
            tentaclesOf(player).forEach(t -> t.holdTurnsForTests(true));
            return true;
        });
        until(60, "...the dark gone: ABBI as OMORI draws her fought, her lair's static (OMORI's) on its walls and roof", () ->
                com.omori.omorimod.client.AbyssClient.lairDarkForTests() < 0.01F && com.omori.omorimod.client.AbyssClient.drawnForTests()[1] > 500);
        serverCheck(1, "her bar over the screen (as the fears')", player -> abbiOf(player).barShownForTests(player));
        until(100, "...her music on as she fights", () -> "music.abbi".equals(musicNow(mc)));
        until(60, "...her lair's drone stopped meanwhile", () -> com.omori.omorimod.client.AbyssClient.ambienceForTests() == null);
        step(1, () -> check("OMORI's energy bar hidden while she is fought (her bar is up there)", com.omori.omorimod.client.AbyssClient.fighting()));
        until(60, "a HEART bar over each of her TENTACLES (low enough to be seen), none over her", () -> {
            var tentacles = mc.level.getEntitiesOfClass(com.omori.omorimod.abyss.AbbiTentacle.class, mc.player.getBoundingBox().inflate(48));
            var hers = mc.level.getEntitiesOfClass(com.omori.omorimod.abyss.AbbiEntity.class, mc.player.getBoundingBox().inflate(48));
            return tentacles.size() == 4 && tentacles.stream().allMatch(com.omori.omorimod.client.EntityOverlays::barOver)
                    && !hers.isEmpty() && hers.stream().noneMatch(com.omori.omorimod.client.EntityOverlays::barOver);
        });
        serverCheck(1, "(her turns and theirs held: one thing at a time)", player -> {
            abbiOf(player).holdTurnsForTests(true);
            tentaclesOf(player).forEach(t -> t.holdTurnsForTests(true));
            return true;
        });
        step(30, () -> screenshot("omoritest_abbi_fight.png"));
        // The user's: as she wakes, a wall of her TENTACLES up behind whoever woke her, from wall to wall: nobody gets out.
        int cageX = com.omori.omorimod.abyss.AbbiEntity.CAGE_X;
        serverCheck(1, "as she woke, a wall of her TENTACLES up behind OMORI across her lair (unseen and solid there from wall to wall and floor to roof), a "
                + "little behind where it woke her from", player -> {
            var level = player.serverLevel();
            boolean wall = abbiOf(player).caged() && cageX < com.omori.omorimod.abyss.AbyssLayout.ABBI_WAKES_AT - 2 && cageX > com.omori.omorimod.abyss.AbyssLayout.ABBI_WAKES_AT - 8;
            for (int z = com.omori.omorimod.abyss.AbyssLayout.LAIR_Z0; z <= com.omori.omorimod.abyss.AbyssLayout.LAIR_Z1; z++) {
                wall &= level.getBlockState(new BlockPos(cageX, floorF.y + 1, z)).is(com.omori.omorimod.deepwell.DeepWellBlocks.WALL.get())
                        && level.getBlockState(new BlockPos(cageX, floorF.y + com.omori.omorimod.abyss.AbyssLayout.LAIR_TALL, z))
                        .is(com.omori.omorimod.deepwell.DeepWellBlocks.WALL.get());
            }
            return wall;
        });
        until(40, "...her TENTACLES standing all along it (seen)", () -> mc.level.getEntitiesOfClass(com.omori.omorimod.abyss.AbbiEntity.class,
                mc.player.getBoundingBox().inflate(48)).stream().anyMatch(a -> a.caged() && a.cageUp(0) > 0.99F));
        serverCheck(1, "(OMORI by it, turned to it, walking at it)", player -> {
            player.teleportTo(player.serverLevel(), cageX + 4.5, floorF.y + 1, abbiZ + 2, 90, 0);
            return true;
        });
        step(10, () -> screenshot("omoritest_abbi_cage.png"));
        step(1, () -> mc.options.keyUp.setDown(true));
        step(50, () -> mc.options.keyUp.setDown(false));
        serverCheck(5, "walked at: nobody gets out (stopped in front of it)", player -> {
            LOGGER.info("[OMORITEST] ...stopped at x {} (its wall at {})", player.getX(), cageX);
            return player.getX() > cageX + 1 && player.getX() < cageX + 1.6;
        });
        step(1, () -> {
            mc.options.hideGui = true;
            cameraAt(new Vec3(abbiX - 6, floorF.y + 3.2, abbiZ - 2), new Vec3(cageX + 0.5, floorF.y + 3.4, abbiZ + 0.5));
        });
        step(20, () -> screenshot("omoritest_abbi_cage_seen.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        float[] hp = {0};
        // A TENTACLE's ATTACK: it rears back, then OMORI's animation over OMORI, its hit.
        serverCheck(1, "(a TENTACLE's ATTACK on OMORI)", player -> {
            player.teleportTo(abbiX - 18, floorF.y + 1, abbiZ - 2);
            player.setHealth(player.getMaxHealth());
            hp[0] = player.getHealth();
            tentacleNear(player).actForTests(com.omori.omorimod.abyss.AbbiTentacle.Act.SLAM, player.position());
            return true;
        });
        step(10, () -> screenshot("omoritest_abbi_slam_rear.png"));
        until(20, "...reared back, OMORI's animation over OMORI (its ATTACK's: 123)", () -> com.omori.omorimod.client.SkillAnimations.playingForTests() > 0);
        serverCheck(8, "a TENTACLE's ATTACK: OMORI hit, a fair bit of its HEART", player -> {
            LOGGER.info("[OMORITEST] ...{} -> {} of {}", hp[0], player.getHealth(), player.getMaxHealth());
            return player.getHealth() < hp[0] && hp[0] - player.getHealth() <= player.getMaxHealth() * 0.3F;
        });
        serverCheck(30, "(another, OMORI stepping away as it rears back)", player -> {
            player.setHealth(player.getMaxHealth());
            hp[0] = player.getHealth();
            tentacleNear(player).actForTests(com.omori.omorimod.abyss.AbbiTentacle.Act.SLAM, player.position());
            return true;
        });
        serverCheck(6, "(stepped away)", player -> {
            player.teleportTo(player.getX() - 4, player.getY(), player.getZ());
            return true;
        });
        serverCheck(com.omori.omorimod.abyss.AbbiTentacle.TELL + com.omori.omorimod.abyss.AbbiTentacle.SLAM_AT + 2,
                "...stepped away in time: missed (no animation even), OMORI untouched", player -> player.getHealth() >= hp[0]);
        // WEAKEN: VULNERABLE, the next hit right in the HEART.
        serverCheck(10, "(WEAKEN)", player -> {
            player.teleportTo(abbiX - 18, floorF.y + 1, abbiZ - 2);
            player.setHealth(player.getMaxHealth());
            tentacleNear(player).actForTests(com.omori.omorimod.abyss.AbbiTentacle.Act.WEAKEN, player.position());
            return true;
        });
        serverCheck(com.omori.omorimod.abyss.AbbiTentacle.TELL + com.omori.omorimod.abyss.AbbiTentacle.WEAKEN_AT + 3, "WEAKEN: OMORI's guard down (VULNERABLE)",
                player -> player.hasEffect(ModEffects.VULNERABLE));
        serverCheck(10, "(hit again)", player -> {
            hp[0] = player.getHealth();
            tentacleNear(player).actForTests(com.omori.omorimod.abyss.AbbiTentacle.Act.SLAM, player.position());
            return true;
        });
        serverCheck(com.omori.omorimod.abyss.AbbiTentacle.TELL + com.omori.omorimod.abyss.AbbiTentacle.SLAM_AT + 3, "...the next hit right in the HEART (VULNERABLE gone)",
                player -> player.getHealth() < hp[0] && !player.hasEffect(ModEffects.VULNERABLE));
        // GRAB (DRAG DOWN): held a moment, hit whatever its DEFENSE (an OMORI is never AFRAID: slowed).
        serverCheck(30, "(GRAB)", player -> {
            player.setHealth(player.getMaxHealth());
            hp[0] = player.getHealth();
            tentacleNear(player).actForTests(com.omori.omorimod.abyss.AbbiTentacle.Act.GRAB, player.position());
            return true;
        });
        serverCheck(com.omori.omorimod.abyss.AbbiTentacle.TELL + com.omori.omorimod.abyss.AbbiTentacle.GRAB_AT + 3, "GRAB: OMORI held a moment (a TENTACLE "
                + "coiled round it meanwhile), hit whatever its DEFENSE",
                player -> player.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN) && player.getHealth() < hp[0]
                        && tentaclesOf(player).stream().anyMatch(t -> t.holding() && t.holds(player)));
        step(2, () -> screenshot("omoritest_abbi_grab.png"));
        step(1, () -> {
            mc.options.hideGui = true;
            cameraAt(mc.player.position().add(-2.6, 1.7, 1.9), mc.player.position().add(0, 0.9, 0));
        });
        step(6, () -> screenshot("omoritest_abbi_grab_coil.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        serverCheck(com.omori.omorimod.abyss.AbbiTentacle.GRAB_HOLD + 4, "...let go after its moment (no coil left)", player ->
                tentaclesOf(player).stream().noneMatch(com.omori.omorimod.abyss.AbbiTentacle::holding));
        // GOOP: ATTACK, DEFENSE, SPEED down.
        serverCheck(40, "(GOOP)", player -> {
            player.removeAllEffects();
            player.setHealth(player.getMaxHealth());
            tentacleNear(player).actForTests(com.omori.omorimod.abyss.AbbiTentacle.Act.GOOP, player.position());
            return true;
        });
        step(com.omori.omorimod.abyss.AbbiTentacle.TELL + com.omori.omorimod.abyss.AbbiTentacle.GOOP_AT - 2, () -> screenshot("omoritest_abbi_goop.png"));
        serverCheck(6, "GOOP (OMORI's animation 291): its ATTACK, DEFENSE and SPEED down", player -> player.hasEffect(ModEffects.ATTACK_DOWN)
                && player.hasEffect(ModEffects.DEFENSE_DOWN) && player.hasEffect(ModEffects.SPEED_DOWN));
        // Her ATTACK: she shudders, then OMORI's animation 144 over OMORI, landing on its eleventh frame.
        serverCheck(30, "(her ATTACK)", player -> {
            player.removeAllEffects();
            player.setHealth(player.getMaxHealth());
            hp[0] = player.getHealth();
            abbiOf(player).actForTests(com.omori.omorimod.abyss.AbbiEntity.Act.ATTACK, player.position());
            return true;
        });
        step(com.omori.omorimod.abyss.AbbiEntity.TELL + 4, () -> screenshot("omoritest_abbi_attack.png"));
        serverCheck(com.omori.omorimod.abyss.AbbiEntity.ATTACK_STRIKE - 4 + 3, "her ATTACK: OMORI hit on its eleventh frame, a fair bit of its HEART", player -> {
            LOGGER.info("[OMORITEST] ...{} -> {} of {}", hp[0], player.getHealth(), player.getMaxHealth());
            return player.getHealth() < hp[0] && hp[0] - player.getHealth() <= player.getMaxHealth() * 0.3F;
        });
        // ATTACK ORDER: she and hers ANGRY, each in its own red outline (no aura of the mod's round them).
        serverCheck(30, "(ATTACK ORDER)", player -> {
            player.setHealth(player.getMaxHealth());
            abbiOf(player).actForTests(com.omori.omorimod.abyss.AbbiEntity.Act.ORDER, abbiOf(player).position());
            return true;
        });
        serverCheck(5, "ATTACK ORDER (OMORI's animation 188 over each TENTACLE): she and her TENTACLES ANGRY", player -> abbiOf(player).angry()
                && tentaclesOf(player).stream().allMatch(com.omori.omorimod.abyss.AbbiTentacle::angry));
        step(30, () -> screenshot("omoritest_abbi_angry.png"));
        // REVIVE TENTACLES: one beaten rises again.
        serverCheck(1, "(one of her TENTACLES beaten)", player -> {
            tentacleNear(player).kill();
            return true;
        });
        serverCheck(30, "(three left)", player -> tentaclesOf(player).size() == 3);
        serverCheck(1, "(REVIVE TENTACLES)", player -> {
            abbiOf(player).actForTests(com.omori.omorimod.abyss.AbbiEntity.Act.REVIVE, abbiOf(player).position());
            return true;
        });
        serverCheck(com.omori.omorimod.abyss.AbbiEntity.REVIVE_AT + 4, "REVIVE TENTACLES: it rises again (four)", player -> tentaclesOf(player).size() == 4);
        serverCheck(1, "(her turns and all her TENTACLES' held, the one risen again too; her anger over)", player -> {
            var abbi = abbiOf(player);
            abbi.holdTurnsForTests(true);
            tentaclesOf(player).forEach(t -> t.holdTurnsForTests(true));
            abbi.calmForTests();
            return true;
        });
        // The user's: she lies across her lair from wall to wall, a wall herself; never turned to who looks; nobody gets past.
        int lairZ0 = com.omori.omorimod.abyss.AbyssLayout.LAIR_Z0, lairZ1 = com.omori.omorimod.abyss.AbyssLayout.LAIR_Z1;
        int barrierX = com.omori.omorimod.abyss.AbbiEntity.BARRIER_X;
        serverUntil(100, "ABBI across her lair from wall to wall (what of her is hit: all its fourteen blocks, eight tall); an unseen wall in front of her "
                + "from floor to roof", player -> {
            var abbi = abbiOf(player);
            var box = abbi.getBoundingBox();
            var level = player.serverLevel();
            boolean wall = true;
            for (int z = lairZ0; z <= lairZ1; z++) {
                wall &= level.getBlockState(new BlockPos(barrierX, floorF.y + 1, z)).is(com.omori.omorimod.deepwell.DeepWellBlocks.WALL.get())
                        && level.getBlockState(new BlockPos(barrierX, floorF.y + com.omori.omorimod.abyss.AbyssLayout.LAIR_TALL, z))
                        .is(com.omori.omorimod.deepwell.DeepWellBlocks.WALL.get());
            }
            return wall && box.minZ <= lairZ0 + 0.01 && box.maxZ >= lairZ1 + 1 - 0.01 && box.maxY - box.minY >= 8 && box.maxX - box.minX < 2;
        });
        step(1, () -> {
            mc.options.hideGui = true;
            cameraAt(new Vec3(abbiX - 11, floorF.y + 2.4, lairZ0 + 1.3), new Vec3(abbiX, floorF.y + 3.6, abbiZ + 1.5));
        });
        step(30, () -> screenshot("omoritest_abbi_wall_from_the_side.png"));
        step(1, () -> cameraAt(new Vec3(abbiX - 15, floorF.y + 3.2, abbiZ), new Vec3(abbiX, floorF.y + 3.6, abbiZ)));
        step(30, () -> screenshot("omoritest_abbi_wall.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        serverCheck(1, "(OMORI by her south end, walking at her)", player -> {
            player.teleportTo(player.serverLevel(), abbiX - 6, floorF.y + 1, lairZ1 - 0.2, -90, 0);
            return true;
        });
        step(5, () -> mc.options.keyUp.setDown(true));
        step(50, () -> mc.options.keyUp.setDown(false));
        serverCheck(5, "walked at, anywhere along her: nobody gets past her (stopped in front of her)", player -> {
            LOGGER.info("[OMORITEST] ...stopped at x {}", player.getX());
            return player.getX() < barrierX && player.getX() > barrierX - 1.5;
        });
        // Her guards: a part of her hit enough, she crosses two TENTACLES in front of it; what would hit her there hits them.
        float[] heart = {0, 0};
        serverCheck(1, "(OMORI in front of her middle, looking at it: hit there again and again)", player -> {
            var abbi = abbiOf(player);
            player.teleportTo(player.serverLevel(), abbiX - 2.6, floorF.y + 1, abbiZ, -90, 0);
            heart[0] = abbi.getHealth();
            for (int i = 0; i < 12 && abbi.guardOf(1) == null; i++) {
                abbi.invulnerableTime = 0;
                abbi.hurt(com.omori.omorimod.skill.OmoriDamageTypes.source(player, com.omori.omorimod.skill.OmoriDamageTypes.SKILL_FIXED_CERTAIN), abbi.getMaxHealth() * 0.02F);
            }
            LOGGER.info("[OMORITEST] ...her HEART {} -> {} of {}", heart[0], abbi.getHealth(), abbi.getMaxHealth());
            return abbi.guardOf(1) != null && abbi.guardOf(0) == null && abbi.guardOf(2) == null
                    && heart[0] - abbi.getHealth() >= abbi.getMaxHealth() * com.omori.omorimod.abyss.AbbiEntity.GUARD_AFTER - 0.01F;
        });
        serverCheck(com.omori.omorimod.abyss.AbbiTentacle.QUICK_RISE + 4, "hit enough on one part of her body (her middle), she crosses two TENTACLES in front "
                + "of it: her guard, across that part", player -> {
            var guard = abbiOf(player).guardOf(1);
            double[] across = com.omori.omorimod.abyss.AbbiEntity.partAcross(1);
            return guard != null && guard.role() == com.omori.omorimod.abyss.AbbiTentacle.Role.GUARD && !guard.rising()
                    && guard.getBoundingBox().minZ >= across[0] && guard.getBoundingBox().maxZ <= across[1]
                    && guard.getBoundingBox().maxX < abbiOf(player).getBoundingBox().minX + 0.01;
        });
        step(1, () -> mc.options.hideGui = true);
        step(10, () -> screenshot("omoritest_abbi_guard.png"));
        step(1, () -> cameraAt(new Vec3(abbiX - 9, floorF.y + 3.0, abbiZ - 3), new Vec3(abbiX, floorF.y + 3.4, abbiZ + 0.5)));
        step(20, () -> screenshot("omoritest_abbi_guard_seen.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        until(40, "...in OMORI's sights there now: her guard, not her", () -> mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit
                && hit.getEntity() instanceof com.omori.omorimod.abyss.AbbiTentacle t && t.role() == com.omori.omorimod.abyss.AbbiTentacle.Role.GUARD);
        serverCheck(1, "hit there again: her guard takes it, not her", player -> {
            var abbi = abbiOf(player);
            var guard = abbi.guardOf(1);
            float hers = abbi.getHealth(), its = guard.getHealth();
            abbi.invulnerableTime = 0;
            guard.invulnerableTime = 0;
            boolean hurt = abbi.hurt(com.omori.omorimod.skill.OmoriDamageTypes.source(player, com.omori.omorimod.skill.OmoriDamageTypes.SKILL_FIXED_CERTAIN), guard.getMaxHealth() * 0.2F);
            return !hurt && abbi.getHealth() == hers && guard.getHealth() < its && guard.isAlive();
        });
        serverCheck(1, "(OMORI along to her south part, looking at it)", player -> {
            player.teleportTo(player.serverLevel(), abbiX - 2.6, floorF.y + 1, lairZ1 - 1.5, -90, 0);
            return true;
        });
        until(40, "...somewhere else along her, she is in its sights: hit there", () -> mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit
                && hit.getEntity() instanceof com.omori.omorimod.abyss.AbbiEntity);
        serverCheck(1, "her south part hit instead: she is hurt; enough, and she guards that part too (two guards)", player -> {
            var abbi = abbiOf(player);
            heart[0] = abbi.getHealth();
            for (int i = 0; i < 12 && abbi.guardOf(2) == null; i++) {
                abbi.invulnerableTime = 0;
                abbi.hurt(com.omori.omorimod.skill.OmoriDamageTypes.source(player, com.omori.omorimod.skill.OmoriDamageTypes.SKILL_FIXED_CERTAIN), abbi.getMaxHealth() * 0.02F);
            }
            return abbi.getHealth() < heart[0] && abbi.guardOf(2) != null && abbi.guardOf(1) != null;
        });
        serverCheck(com.omori.omorimod.abyss.AbbiTentacle.QUICK_RISE + 4, "(OMORI along to her north part)", player -> {
            player.teleportTo(player.serverLevel(), abbiX - 2.6, floorF.y + 1, lairZ0 + 1.5, -90, 0);
            return true;
        });
        step(1, () -> {
            mc.options.hideGui = true;
            cameraAt(new Vec3(abbiX - 13, floorF.y + 3.4, abbiZ - 1), new Vec3(abbiX, floorF.y + 3.4, abbiZ + 1));
        });
        step(20, () -> screenshot("omoritest_abbi_two_guards.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        serverCheck(1, "her third part hit enough: guarded too, her oldest guard (her middle's) drawn back: never more than two, somewhere to hit her always",
                player -> {
            var abbi = abbiOf(player);
            for (int i = 0; i < 12 && abbi.guardOf(0) == null; i++) {
                abbi.invulnerableTime = 0;
                abbi.hurt(com.omori.omorimod.skill.OmoriDamageTypes.source(player, com.omori.omorimod.skill.OmoriDamageTypes.SKILL_FIXED_CERTAIN), abbi.getMaxHealth() * 0.02F);
            }
            return abbi.guardOf(0) != null && abbi.guardOf(2) != null && abbi.guardOf(1) == null;
        });
        // A guard broken (the user's): nothing of it reaches her (no hurt of hers for it, that part hit no harder after); that
        // part is only not guarded again for a while.
        serverCheck(com.omori.omorimod.abyss.AbbiTentacle.QUICK_RISE + 4, "her guard in front of OMORI broken (hit hard enough): nothing of it reaches her (her "
                + "HEART as it was)", player -> {
            var abbi = abbiOf(player);
            var guard = abbi.guardOf(0);
            heart[0] = abbi.getHealth();
            guard.invulnerableTime = 0;
            guard.hurt(com.omori.omorimod.skill.OmoriDamageTypes.source(player, com.omori.omorimod.skill.OmoriDamageTypes.SKILL_FIXED_CERTAIN), guard.getMaxHealth() * 3);
            LOGGER.info("[OMORITEST] ...her HEART {} -> {} of {}", heart[0], abbi.getHealth(), abbi.getMaxHealth());
            return !guard.isAlive() && abbi.guardOf(0) == null && abbi.getHealth() == heart[0];
        });
        step(12, () -> screenshot("omoritest_abbi_guard_broken.png"));
        serverCheck(1, "...still as it was a moment later", player -> abbiOf(player).getHealth() == heart[0]);
        serverCheck(1, "...hit there now: as hard as anywhere else along her, no harder; and not guarded again yet, however hard", player -> {
            var abbi = abbiOf(player);
            float a = abbi.getHealth();
            abbi.invulnerableTime = 0;
            abbi.hurt(com.omori.omorimod.skill.OmoriDamageTypes.source(player, com.omori.omorimod.skill.OmoriDamageTypes.SKILL_FIXED_CERTAIN), abbi.getMaxHealth() * 0.02F);
            float open = a - abbi.getHealth();
            // (The same hit on her middle, guarded no more nor open: from in front of it.)
            player.teleportTo(player.serverLevel(), abbiX - 2.6, floorF.y + 1, abbiZ, -90, 0);
            float b = abbi.getHealth();
            abbi.invulnerableTime = 0;
            abbi.hurt(com.omori.omorimod.skill.OmoriDamageTypes.source(player, com.omori.omorimod.skill.OmoriDamageTypes.SKILL_FIXED_CERTAIN), abbi.getMaxHealth() * 0.02F);
            float plain = b - abbi.getHealth();
            player.teleportTo(player.serverLevel(), abbiX - 2.6, floorF.y + 1, lairZ0 + 1.5, -90, 0);
            for (int i = 0; i < 6; i++) {
                abbi.invulnerableTime = 0;
                abbi.hurt(com.omori.omorimod.skill.OmoriDamageTypes.source(player, com.omori.omorimod.skill.OmoriDamageTypes.SKILL_FIXED_CERTAIN), abbi.getMaxHealth() * 0.02F);
            }
            LOGGER.info("[OMORITEST] ...where her guard was broken {}, elsewhere {}", open, plain);
            return plain > 0 && Math.abs(open / plain - 1) < 0.02F && abbi.guardOf(0) == null;
        });
        serverUntil(com.omori.omorimod.abyss.AbbiTentacle.GUARD_LASTS + 60, "a guard that has stood its while (twelve seconds) is drawn back by itself", player ->
                abbiOf(player).guardOf(2) == null);
        serverCheck(1, "(her guards all down; her HEART whole again for what comes)", player -> {
            var abbi = abbiOf(player);
            abbi.guards().forEach(g -> g.kill());
            abbi.setHealth(abbi.getMaxHealth());
            return true;
        });
        // SEIZE: a TENTACLE up out of the floor in front of OMORI, which grabs: held and squeezed till it is broken.
        serverCheck(40, "(her SEIZE on OMORI)", player -> {
            var abbi = abbiOf(player);
            player.teleportTo(player.serverLevel(), abbiX - 14, floorF.y + 1, abbiZ, -90, 0);
            player.setHealth(player.getMaxHealth());
            hp[0] = player.getHealth();
            abbi.actForTests(com.omori.omorimod.abyss.AbbiEntity.Act.SEIZE, player.position());
            var grabber = abbi.grabber();
            return grabber != null && grabber.role() == com.omori.omorimod.abyss.AbbiTentacle.Role.GRABBER && grabber.getX() > player.getX()
                    && grabber.distanceTo(player) < 2.2;
        });
        step(com.omori.omorimod.abyss.AbbiTentacle.QUICK_RISE + 6, () -> screenshot("omoritest_abbi_seize_rearing.png"));
        serverCheck(com.omori.omorimod.abyss.AbbiTentacle.TELL - 6 + 3, "SEIZE: a TENTACLE up out of the floor in front of OMORI rears back and grabs: OMORI, "
                + "still there, is held", player -> {
            var grabber = abbiOf(player).grabber();
            return grabber != null && grabber.holds(player) && grabber.holding() && abbiOf(player).seized(player);
        });
        serverCheck(1, "(it tries to get away)", player -> {
            player.teleportTo(player.getX() - 4, player.getY(), player.getZ() + 2);
            return true;
        });
        serverCheck(3, "...held where it stands: no getting away", player -> {
            var grabber = abbiOf(player).grabber();
            return grabber != null && player.position().distanceTo(grabber.aim()) < 0.3;
        });
        step(4, () -> screenshot("omoritest_abbi_held.png"));
        serverCheck(com.omori.omorimod.abyss.AbbiTentacle.SQUEEZE_EVERY * 2, "...and squeezed: hurt again and again while it holds", player -> {
            LOGGER.info("[OMORITEST] ...{} -> {} of {}", hp[0], player.getHealth(), player.getMaxHealth());
            return player.getHealth() < hp[0] - 2 && hp[0] - player.getHealth() <= player.getMaxHealth() * 0.2F;
        });
        // The user's: the TENTACLE that has it coiled round its body.
        serverCheck(1, "...the TENTACLE coiled round its body: what of it is hit is all round OMORI too", player -> {
            var grabber = abbiOf(player).grabber();
            return grabber != null && grabber.holding() && grabber.heldTicks(0) > com.omori.omorimod.abyss.AbbiTentacle.SQUEEZE_EVERY
                    && grabber.getBoundingBox().contains(player.getEyePosition()) && grabber.getBoundingBox().contains(grabber.position().add(0, 2, 0));
        });
        step(1, () -> {
            mc.options.hideGui = true;
            mc.player.setYRot(90);
            mc.player.setXRot(42);
        });
        step(4, () -> screenshot("omoritest_abbi_coil_first_person.png"));
        until(20, "...in OMORI's sights wherever it looks (away from where it came up, even): the TENTACLE that holds it, to be struck at", () ->
                mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit && hit.getEntity() instanceof com.omori.omorimod.abyss.AbbiTentacle t
                        && t.role() == com.omori.omorimod.abyss.AbbiTentacle.Role.GRABBER);
        step(1, () -> {
            mc.player.setYRot(-90);
            mc.player.setXRot(0);
            cameraAt(mc.player.position().add(-2.3, 1.9, 2.3), mc.player.position().add(0.5, 0.85, 0));
        });
        step(6, () -> screenshot("omoritest_abbi_coil.png"));
        step(1, () -> cameraAt(mc.player.position().add(1.2, 2.6, -2.4), mc.player.position().add(0.6, 0.8, 0)));
        step(6, () -> screenshot("omoritest_abbi_coil_from_above.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        serverCheck(1, "the TENTACLE that holds it broken: OMORI free at once", player -> {
            var abbi = abbiOf(player);
            var grabber = abbi.grabber();
            grabber.invulnerableTime = 0;
            grabber.hurt(com.omori.omorimod.skill.OmoriDamageTypes.source(player, com.omori.omorimod.skill.OmoriDamageTypes.SKILL_FIXED_CERTAIN), grabber.getMaxHealth() * 3);
            return !grabber.isAlive() && !abbi.seized(player) && !player.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN);
        });
        serverCheck(30, "(her SEIZE again)", player -> {
            player.setHealth(player.getMaxHealth());
            hp[0] = player.getHealth();
            abbiOf(player).actForTests(com.omori.omorimod.abyss.AbbiEntity.Act.SEIZE, player.position());
            return abbiOf(player).grabber() != null;
        });
        serverCheck(8, "(OMORI steps away as it comes up)", player -> {
            player.teleportTo(player.getX() - 5, player.getY(), player.getZ());
            return true;
        });
        serverCheck(com.omori.omorimod.abyss.AbbiTentacle.QUICK_RISE + com.omori.omorimod.abyss.AbbiTentacle.TELL, "...got away from it in time: it grabs at "
                + "nothing, OMORI untouched", player -> {
            var grabber = abbiOf(player).grabber();
            return grabber != null && grabber.missedForTests() && !grabber.holds(player) && player.getHealth() >= hp[0];
        });
        serverUntil(com.omori.omorimod.abyss.AbbiTentacle.MISSED_STAYS + 40, "...and sinks back into the floor after a moment", player ->
                abbiOf(player).grabber() == null);
        // ERUPT: the floor dark in a row from wall to wall where OMORI stands, all but a gap; then TENTACLES up all along it.
        serverCheck(20, "(her ERUPT on OMORI, its gap away to the south)", player -> {
            var abbi = abbiOf(player);
            player.teleportTo(player.serverLevel(), abbiX - 14, floorF.y + 1, abbiZ - 3, -90, 0);
            player.setHealth(player.getMaxHealth());
            hp[0] = player.getHealth();
            abbi.actForTests(com.omori.omorimod.abyss.AbbiEntity.Act.ERUPT, player.position());
            abbi.eruptGapForTests(abbiZ + 4);
            return abbi.act() == com.omori.omorimod.abyss.AbbiEntity.Act.ERUPT && Math.abs(abbi.aim().x - player.getX()) < 0.1;
        });
        step(1, () -> {
            mc.options.hideGui = true;
            cameraAt(new Vec3(abbiX - 22, floorF.y + 4.2, abbiZ - 0.5), new Vec3(abbiX - 14, floorF.y + 1.2, abbiZ + 0.5));
        });
        step(com.omori.omorimod.abyss.AbbiEntity.ERUPT_TELL - 6, () -> screenshot("omoritest_abbi_erupt_tell.png"));
        step(10, () -> screenshot("omoritest_abbi_erupt.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        serverCheck(1, "ERUPT: the floor dark along a row where OMORI stands, then her TENTACLES up all along it: OMORI, still on it, hit (once: one row)",
                player -> {
            LOGGER.info("[OMORITEST] ...{} -> {} of {}", hp[0], player.getHealth(), player.getMaxHealth());
            return player.getHealth() < hp[0] && hp[0] - player.getHealth() <= player.getMaxHealth() * 0.3F && abbiOf(player).secondRow() == null;
        });
        serverCheck(40, "(her ERUPT again, OMORI in its gap)", player -> {
            var abbi = abbiOf(player);
            player.teleportTo(player.serverLevel(), abbiX - 14, floorF.y + 1, abbiZ - 3, -90, 0);
            player.setHealth(player.getMaxHealth());
            hp[0] = player.getHealth();
            abbi.actForTests(com.omori.omorimod.abyss.AbbiEntity.Act.ERUPT, player.position());
            abbi.eruptGapForTests(player.getZ());
            return true;
        });
        serverCheck(com.omori.omorimod.abyss.AbbiEntity.ERUPT_TELL + 6, "...in the row's gap as they burst up: untouched", player -> player.getHealth() >= hp[0]);
        serverCheck(40, "(her HEART under half; her ERUPT once more, OMORI staying where it is)", player -> {
            var abbi = abbiOf(player);
            abbi.hurtForTests(0.45F);
            player.teleportTo(player.serverLevel(), abbiX - 14, floorF.y + 1, abbiZ - 3, -90, 0);
            player.setHealth(player.getMaxHealth());
            hp[0] = player.getHealth();
            abbi.actForTests(com.omori.omorimod.abyss.AbbiEntity.Act.ERUPT, player.position());
            abbi.eruptGapForTests(abbiZ + 4);
            return true;
        });
        serverCheck(com.omori.omorimod.abyss.AbbiEntity.ERUPT_TELL + 3, "(the first row up: OMORI hit; stood back down where it was)", player -> {
            heart[1] = player.getHealth();
            player.teleportTo(player.serverLevel(), abbiX - 14, floorF.y + 1, abbiZ - 3, -90, 0);
            return player.getHealth() < hp[0] && abbiOf(player).secondRow() != null;
        });
        serverCheck(com.omori.omorimod.abyss.AbbiEntity.ERUPT_AGAIN + 2, "half beaten (or ANGRY): a second row straight after, where OMORI is by then: hit "
                + "again, still there", player -> player.getHealth() < heart[1]);
        serverCheck(40, "(her HEART whole again, for what comes)", player -> {
            var abbi = abbiOf(player);
            abbi.setHealth(abbi.getMaxHealth());
            player.setHealth(player.getMaxHealth());
            return true;
        });
        // Beaten: she is sorry, she tells, she begs; forgiven.
        int[] before = {0, 0};
        serverCheck(1, "(her HEART gone)", player -> {
            before[0] = com.omori.omorimod.exp.OmoriExp.getTotal(player);
            before[1] = ClamsUtil.get(player);
            player.setHealth(player.getMaxHealth());
            abbiOf(player).hurtForTests(0);
            return abbiOf(player).state() == com.omori.omorimod.abyss.AbbiEntity.State.BEATEN;
        });
        serverCheck(30, "beaten she doesn't die, her TENTACLES do; what she gave in OMORI given (EXP, CLAMS)", player -> {
            LOGGER.info("[OMORITEST] ...EXP {} -> {}, CLAMS {} -> {}", before[0], com.omori.omorimod.exp.OmoriExp.getTotal(player), before[1], ClamsUtil.get(player));
            return abbiOf(player) != null && tentaclesOf(player).isEmpty() && com.omori.omorimod.exp.OmoriExp.getTotal(player) >= before[0] + 15000
                    && ClamsUtil.get(player) > before[1];
        });
        until(200, "as in OMORI: \"Please... No more... I am... sorry...\"", () -> sceneLineIs("abyss.omori.abbi.sorry"));
        step(30, () -> screenshot("omoritest_abbi_sorry.png"));
        advance("abyss.omori.abbi.sorry");
        until(200, "...\"I am eight small pools... red tentacles... across HEADSPACE...\"", () -> sceneLineIs("abyss.omori.abbi.pools"));
        advance("abyss.omori.abbi.pools");
        until(200, "...\"I am bring... offerings there...\"", () -> sceneLineIs("abyss.omori.abbi.offerings"));
        advance("abyss.omori.abbi.offerings");
        until(200, "...\"Please... please... please... Forgive me... My best friend...\" (YES, NO; no way out)", () -> sceneLineIs("abyss.omori.abbi.beg")
                && scene().choices().size() == 2);
        step(30, () -> screenshot("omoritest_abbi_beg.png"));
        step(1, () -> scene().choose(0));
        until(200, "YES: \"Thank you... OMORI...\"", () -> sceneLineIs("abyss.omori.abbi.thanks"));
        advance("abyss.omori.abbi.thanks");
        until(200, "(the scene over)", () -> scene() == null);
        serverCheck(10, "forgiven, she stays (the world's: SPARED)", player -> com.omori.omorimod.abyss.TheAbyss.abbi(player.server)
                == com.omori.omorimod.abyss.TheAbyss.Abbi.SPARED && abbiOf(player).state() == com.omori.omorimod.abyss.AbbiEntity.State.SPARED);
        serverCheck(30, "her fight over: her wall of TENTACLES gone back down (the way out open again)", player -> !abbiOf(player).caged()
                && player.serverLevel().getBlockState(new BlockPos(cageX, floorF.y + 1, com.omori.omorimod.abyss.AbyssLayout.LAIR_Z0 + 3)).isAir()
                && player.serverLevel().getBlockState(new BlockPos(cageX, floorF.y + 9, com.omori.omorimod.abyss.AbyssLayout.LAIR_Z1 - 2)).isAir());
        until(60, "...her lair's drone back, her music gone", () -> "abyss.bs_loop7".equals(com.omori.omorimod.client.AbyssClient.ambienceForTests()));
        serverCheck(1, "(talked to)", player -> {
            abbiOf(player).interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            return true;
        });
        until(60, "talked to: \"The truth... I am used to know it... But... I am... cannot remember...\"", () -> messageIs("abyss.omori.abbi.truth"));
        step(30, () -> screenshot("omoritest_abbi_truth.png"));
        commands(1, "effect clear @s");

        section("abyss.kill");
        step(1, () -> SceneScreen.speed = 1);
        commands(1, "class @s omori", "gamemode survival", "difficulty normal", "effect clear @s");
        double killX = com.omori.omorimod.abyss.AbyssLayout.ABBI_X, killZ = com.omori.omorimod.abyss.AbyssLayout.ABBI_Z;
        serverCheck(1, "(ABBI there again, asleep: not forgiven this time)", player -> {
            com.omori.omorimod.charm.CharmUtil.setAndSync(player, com.omori.omorimod.charm.CharmUtil.get(player).without("abbis_eye"));
            com.omori.omorimod.exp.OmoriExp.setLevelAndSync(player, 35);
            player.setHealth(player.getMaxHealth());
            com.omori.omorimod.abyss.TheAbyss.setAbbi(player.server, com.omori.omorimod.abyss.TheAbyss.Abbi.THERE);
            com.omori.omorimod.abyss.TheAbyss.sendTo(player, new Vec3(killX - 30, floorF.y + 1, killZ), -90);
            return true;
        });
        serverCheck(20, "(her again)", player -> {
            player.serverLevel().getEntitiesOfClass(com.omori.omorimod.abyss.AbbiEntity.class, player.getBoundingBox().inflate(100)).forEach(e -> e.discard());
            return true;
        });
        serverUntil(300, "(there, asleep)", player -> {
            var abbi = abbiOf(player);
            return abbi != null && abbi.state() == com.omori.omorimod.abyss.AbbiEntity.State.ASLEEP;
        });
        commands(1, abyssTp(killX - 18, floorF.y + 1, killZ, -90, -2));
        serverUntil(200, "(she wakes, fights)", player -> {
            var abbi = abbiOf(player);
            return abbi != null && abbi.state() == com.omori.omorimod.abyss.AbbiEntity.State.FIGHT;
        });
        serverCheck(1, "(beaten)", player -> {
            abbiOf(player).holdTurnsForTests(true);
            player.setHealth(player.getMaxHealth());
            abbiOf(player).hurtForTests(0);
            return abbiOf(player).state() == com.omori.omorimod.abyss.AbbiEntity.State.BEATEN;
        });
        for (String line : new String[]{"sorry", "pools", "offerings"}) {
            until(200, "(" + line + ")", () -> sceneLineIs("abyss.omori.abbi." + line));
            advance("abyss.omori.abbi." + line);
        }
        until(200, "(she begs)", () -> sceneLineIs("abyss.omori.abbi.beg") && scene().choices().size() == 2);
        step(1, () -> scene().choose(1));
        step(50, () -> screenshot("omoritest_abbi_fading.png"));
        serverUntil(300, "NO: she fades away without a sound (the world's: GONE); OMORI still in her lair", player ->
                com.omori.omorimod.abyss.TheAbyss.abbi(player.server) == com.omori.omorimod.abyss.TheAbyss.Abbi.GONE && abbiOf(player) == null
                        && player.getY() < floorF.y + 3 && !CharmUtil.get(player).owned().contains("abbis_eye"));
        Vec3 eyeAt = com.omori.omorimod.abyss.AbyssSpawns.ABBI;
        serverUntil(200, "...her EYE left where she was (as in OMORI)", player -> figureNear(player, com.omori.omorimod.abyss.AbyssFigure.Who.EYE, eyeAt, 2) != null);
        serverUntil(60, "...nothing in the way any more where she lay (the unseen wall in front of her gone with her)", player ->
                player.serverLevel().getBlockState(new BlockPos(com.omori.omorimod.abyss.AbbiEntity.BARRIER_X, floorF.y + 1,
                        com.omori.omorimod.abyss.AbyssLayout.LAIR_Z0 + 3)).isAir()
                        && player.serverLevel().getBlockState(new BlockPos(com.omori.omorimod.abyss.AbbiEntity.BARRIER_X, floorF.y + 9,
                        com.omori.omorimod.abyss.AbyssLayout.LAIR_Z1 - 2)).isAir());
        until(100, "...her lair silent (no drone, no music)", () -> com.omori.omorimod.client.AbyssClient.ambienceForTests() == null && musicNow(mc) == null);
        until(200, "(the scene over)", () -> scene() == null);
        commands(1, abyssTp(eyeAt.x - 3, eyeAt.y, eyeAt.z, -90, 25));
        step(1, () -> {
            mc.options.hideGui = true;
            cameraAt(eyeAt.add(-2.2, 1.1, 1.2), eyeAt.add(0, 0.35, 0));
        });
        step(30, () -> screenshot("omoritest_abbi_eye.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        serverCheck(1, "(her EYE taken)", player -> {
            figureNear(player, com.omori.omorimod.abyss.AbyssFigure.Who.EYE, eyeAt, 2).interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            return true;
        });
        until(100, "taken: \"You got ABBI'S EYE.\"", () -> messageIs("block.omori.watermelon.got"));
        serverCheck(1, "...the CHARM is OMORI's, the eye gone from there for good", player -> CharmUtil.get(player).owned().contains("abbis_eye")
                && figureNear(player, com.omori.omorimod.abyss.AbyssFigure.Who.EYE, eyeAt, 2) == null && com.omori.omorimod.abyss.TheAbyss.eyeTaken(player.server));
        // Her ladder now: straight back to the ENTRANCE's top (as OMORI's does once she is gone).
        Vec3 top = abyssTile(floorE, 10, 6);
        serverCheck(40, "(into her lair's ladder)", player -> {
            player.teleportTo(com.omori.omorimod.abyss.AbyssLayout.LAIR_LADDER_X + 0.5, floorF.y + 1, com.omori.omorimod.abyss.AbyssLayout.LAIR_Z0 + 0.5);
            return true;
        });
        serverUntil(200, "her ladder, her gone: a long dark, and OMORI is at the ENTRANCE's top, by its ladder down", player ->
                Math.abs(player.getY() - top.y) < 0.6 && Math.hypot(player.getX() - top.x, player.getZ() - top.z) < 0.7);
        until(60, "...no HANGMAN any more (this client told)", com.omori.omorimod.abyss.AbyssStatePayload::abbiGone);
        step(120, () -> screenshot("omoritest_abyss_entrance_after.png"));
        step(1, HangmanScreen::open);
        step(5, () -> check("...the HANGMAN won't open any more", !(mc.screen instanceof HangmanScreen)));
        // Finished, THE ABYSS is still gone down into.
        serverCheck(1, "(back up in the DEEP WELL, by a hole)", player -> {
            int[] at = nearestHole();
            int topY = com.omori.omorimod.deepwell.DeepWellTerrain.top(at[0], at[1] + 6);
            player.teleportTo(player.server.getLevel(com.omori.omorimod.deepwell.DeepWell.LEVEL), at[0] + 0.5, topY + 1, at[1] + 6.5, 180, 30);
            return true;
        });
        serverCheck(40, "(the hole used)", player -> {
            int[] at = nearestHole();
            com.omori.omorimod.abyss.TheAbyss.down(player, new BlockPos(at[0], com.omori.omorimod.deepwell.DeepWellTerrain.top(at[0], at[1]), at[1]));
            return true;
        });
        serverUntil(120, "ABBI gone, a hole used still takes OMORI down into THE ABYSS (its ENTRANCE)", player ->
                com.omori.omorimod.abyss.TheAbyss.isIn(player.level()) && player.position().distanceTo(com.omori.omorimod.abyss.TheAbyss.arrival()) < 1.5);
        step(60, () -> screenshot("omoritest_abyss_entrance_gone.png"));

        section("abyss.commands");
        commands(1, "class @s omori", "gamemode creative");
        commands(10, "abyss abbi revive");
        serverCheck(5, "/abyss abbi revive: ABBI back (the world's: THERE), her EYE to be left again", player -> com.omori.omorimod.abyss.TheAbyss.abbi(player.server)
                == com.omori.omorimod.abyss.TheAbyss.Abbi.THERE && !com.omori.omorimod.abyss.TheAbyss.eyeTaken(player.server));
        until(60, "...the HANGMAN back with her (this client told)", () -> !com.omori.omorimod.abyss.AbyssStatePayload.abbiGone());
        commands(10, "abyss floor lair");
        serverUntil(200, "/abyss floor lair: OMORI at her ladder's foot; she is there again, asleep", player -> {
            var abbi = abbiOf(player);
            return player.getY() < floorF.y + 3 && abbi != null && abbi.state() == com.omori.omorimod.abyss.AbbiEntity.State.ASLEEP;
        });
        serverUntil(100, "...the unseen wall in front of her back with her", player -> player.serverLevel().getBlockState(new BlockPos(
                com.omori.omorimod.abyss.AbbiEntity.BARRIER_X, floorF.y + 1, com.omori.omorimod.abyss.AbyssLayout.LAIR_Z0 + 3))
                .is(com.omori.omorimod.deepwell.DeepWellBlocks.WALL.get()));
        commands(10, "abyss abbi spare");
        serverUntil(100, "/abyss abbi spare: forgiven, she stays so", player -> {
            var abbi = abbiOf(player);
            return com.omori.omorimod.abyss.TheAbyss.abbi(player.server) == com.omori.omorimod.abyss.TheAbyss.Abbi.SPARED && abbi != null
                    && abbi.state() == com.omori.omorimod.abyss.AbbiEntity.State.SPARED;
        });
        commands(10, "abyss abbi kill");
        serverUntil(200, "/abyss abbi kill: gone, her EYE left where she was", player -> com.omori.omorimod.abyss.TheAbyss.abbi(player.server)
                == com.omori.omorimod.abyss.TheAbyss.Abbi.GONE && abbiOf(player) == null
                && figureNear(player, com.omori.omorimod.abyss.AbyssFigure.Who.EYE, com.omori.omorimod.abyss.AbyssSpawns.ABBI, 2) != null);
        commands(10, "abyss floor lower_3");
        serverCheck(20, "/abyss floor lower_3: OMORI on LOWER 3, where OMORI comes to it", player -> Math.abs(player.getY() - (floor3.y + 1)) < 0.6
                && com.omori.omorimod.abyss.AbyssLayout.floorAt(floor3, player.getBlockX(), player.getBlockZ()));
        commands(10, "abyss leave");
        serverUntil(120, "/abyss leave: back up in the DEEP WELL", player -> com.omori.omorimod.deepwell.DeepWell.isIn(player.level()));
        commands(40, "abyss enter");
        serverUntil(120, "/abyss enter: down at its ENTRANCE", player -> com.omori.omorimod.abyss.TheAbyss.isIn(player.level())
                && player.position().distanceTo(com.omori.omorimod.abyss.TheAbyss.arrival()) < 1.5);
        serverCheck(20, "(somewhere on LOWER 1; one of the HUB's WATERMELONS smashed)", player -> {
            var m = floorH.map().melons.get(1);
            int[] at = com.omori.omorimod.abyss.AbyssLayout.melonBlock(m);
            player.serverLevel().removeBlock(new BlockPos(at[0], floorH.y + 1, at[1]), false);
            com.omori.omorimod.abyss.TheAbyss.sendTo(player, floor1);
            return true;
        });
        commands(20, "abyss regenerate");
        serverUntil(400, "/abyss regenerate: built again (its WATERMELON back), OMORI set down at its ENTRANCE; ABBI still gone", player -> {
            var m = floorH.map().melons.get(1);
            int[] at = com.omori.omorimod.abyss.AbyssLayout.melonBlock(m);
            return player.position().distanceTo(com.omori.omorimod.abyss.TheAbyss.arrival()) < 1.5
                    && player.serverLevel().getBlockState(new BlockPos(at[0], floorH.y + 1, at[1])).getBlock() instanceof com.omori.omorimod.melon.WatermelonBlock
                    && com.omori.omorimod.abyss.TheAbyss.abbi(player.server) == com.omori.omorimod.abyss.TheAbyss.Abbi.GONE;
        });
        commands(20, "abyss reset");
        serverUntil(400, "/abyss reset: as the first time (ABBI there)", player -> com.omori.omorimod.abyss.TheAbyss.abbi(player.server)
                == com.omori.omorimod.abyss.TheAbyss.Abbi.THERE && player.position().distanceTo(com.omori.omorimod.abyss.TheAbyss.arrival()) < 1.5);
        commands(70, "abyss status");
        step(20, () -> screenshot("omoritest_abyss_status.png"));
        step(1, () -> mc.gui.getChat().clearMessages(false));

        section("abyss.skills");
        // The user's: "abbi esta no siendo targeteado por abilidades de omori como hack away y otras": she lies behind her own
        // unseen wall, fourteen blocks of her: picked wherever along her OMORI looks, seen through that wall; the hand, the
        // skill's own animation and her damage's props over what of her is before OMORI's eyes.
        step(1, () -> SceneScreen.speed = 1);
        // (Its least knife: with another, its STAB alone makes her guard herself, and no more of it for a while once that guard is gone.)
        commands(1, "class @s omori", "omoriknife set shiny_knife", "gamemode survival", "difficulty normal", "effect clear @s", "emotion @s neutral");
        double skX = com.omori.omorimod.abyss.AbyssLayout.ABBI_X, skZ = com.omori.omorimod.abyss.AbyssLayout.ABBI_Z;
        int skZ1 = com.omori.omorimod.abyss.AbyssLayout.LAIR_Z1;
        serverCheck(1, "(OMORI of level 43, STAB and HACK AWAY at hand; ABBI there, as before she was ever fought)", player -> {
            com.omori.omorimod.exp.OmoriExp.setLevelAndSync(player, 43);
            player.setHealth(player.getMaxHealth());
            SkillUtil.equip(player, 0, "stab");
            SkillUtil.equip(player, 1, "hack_away");
            com.omori.omorimod.abyss.TheAbyss.revive(player.server);
            com.omori.omorimod.abyss.TheAbyss.sendTo(player, new Vec3(skX - 18, floorF.y + 1, skZ), -90);
            return SkillUtil.get(player).skill(0) == Skill.STAB && SkillUtil.get(player).skill(1) == Skill.HACK_AWAY;
        });
        commands(1, "juice @s set 150");
        serverUntil(500, "(she wakes and fights; her turns and her TENTACLES' held)", player -> {
            var abbi = abbiOf(player);
            if (abbi == null || abbi.state() != com.omori.omorimod.abyss.AbbiEntity.State.FIGHT || tentaclesOf(player).size() != 4) {
                return false;
            }
            abbi.holdTurnsForTests(true);
            tentaclesOf(player).forEach(t -> t.holdTurnsForTests(true));
            return true;
        });
        float[] skHeart = {0, 0};
        serverCheck(30, "(OMORI right in front of her south end, looking straight at her: far from her middle)", player -> {
            player.teleportTo(player.serverLevel(), skX - 3.4, floorF.y + 1, skZ1 - 0.6, -90, -8);
            tentaclesOf(player).forEach(t -> t.holdTurnsForTests(true));
            skHeart[0] = abbiOf(player).getHealth();
            return true;
        });
        serverCheck(10, "her own unseen wall between them (no line from OMORI's eyes to her middle is free); OMORI's skills reach her all the same", player -> {
            var abbi = abbiOf(player);
            return !player.hasLineOfSight(abbi) && SkillUtil.sees(player, abbi) && SkillUtil.canReach(player, abbi);
        });
        step(1, () -> mc.gui.getChat().clearMessages(false));
        step(2, () -> mc.setScreen(new SkillWheelScreen()));
        step(1, () -> press(GLFW.GLFW_KEY_1));
        step(6, () -> check("STAB chosen: ABBI is its target, wherever along her OMORI looks", SkillTargeting.active()
                && SkillTargeting.target() instanceof com.omori.omorimod.abyss.AbbiEntity));
        step(4, () -> screenshot("omoritest_abbi_skill_hand.png"));
        step(1, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        until(20, "...cast: its animation over her", () -> com.omori.omorimod.client.SkillAnimations.playingForTests() > 0);
        step(Skill.STAB.effectDelayTicks() + 2, () -> screenshot("omoritest_abbi_stab.png"));
        serverCheck(8, "STAB on ABBI: she is hurt, its JUICE spent", player -> {
            var abbi = abbiOf(player);
            LOGGER.info("[OMORITEST] ...her HEART {} -> {} of {}; OMORI's JUICE {}", skHeart[0], abbi.getHealth(), abbi.getMaxHealth(), JuiceUtil.get(player).current());
            return abbi.getHealth() < skHeart[0] && JuiceUtil.get(player).current() < 150;
        });
        step(6, () -> screenshot("omoritest_abbi_stab_hit.png"));
        // HACK AWAY: she is among those on screen; alone there, all three of its hits are hers.
        serverCheck(40, "(OMORI back a little, in front of her middle: her and her TENTACLES in view)", player -> {
            player.teleportTo(player.serverLevel(), skX - 16, floorF.y + 1, skZ, -90, -6);
            return true;
        });
        step(10, () -> mc.setScreen(new SkillWheelScreen()));
        step(1, () -> press(GLFW.GLFW_KEY_2));
        step(6, () -> {
            LOGGER.info("[OMORITEST] ...HACK AWAY's targets: {}", SkillTargeting.targets().stream().map(t -> t.getClass().getSimpleName()).toList());
            check("HACK AWAY chosen: ABBI among those it may hit, with her TENTACLES in sight", SkillTargeting.targets().stream()
                    .anyMatch(t -> t instanceof com.omori.omorimod.abyss.AbbiEntity) && SkillTargeting.targets().size() >= 3);
        });
        step(3, () -> screenshot("omoritest_abbi_hack_away_targets.png"));
        step(1, () -> mc.setScreen(new PauseScreen(true)));
        step(3, () -> press(GLFW.GLFW_KEY_ESCAPE));
        serverCheck(5, "(her TENTACLES gone: she alone in front of OMORI)", player -> {
            tentaclesOf(player).forEach(t -> t.kill());
            abbiOf(player).holdTurnsForTests(true);
            skHeart[0] = abbiOf(player).getHealth();
            return true;
        });
        step(40, () -> mc.setScreen(new SkillWheelScreen()));
        step(1, () -> press(GLFW.GLFW_KEY_2));
        step(6, () -> check("HACK AWAY chosen: she alone is its target", SkillTargeting.targets().size() == 1
                && SkillTargeting.targets().get(0) instanceof com.omori.omorimod.abyss.AbbiEntity));
        step(1, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        step(8, () -> screenshot("omoritest_abbi_hack_away.png"));
        step(20, () -> screenshot("omoritest_abbi_hack_away_last.png"));
        serverCheck(20, "HACK AWAY on ABBI: its three hits hers", player -> {
            var abbi = abbiOf(player);
            float hit = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
            LOGGER.info("[OMORITEST] ...her HEART {} -> {} (one of OMORI's hits: {})", skHeart[0], abbi.getHealth(), hit);
            return skHeart[0] - abbi.getHealth() > hit * 2;
        });
        // A part of her guarded: a skill cast at it lands on her guard.
        serverCheck(1, "(her middle hit till she guards it)", player -> {
            var abbi = abbiOf(player);
            LOGGER.info("[OMORITEST] ...{}, {} HEART, her guards {}; OMORI looks at {}", abbi.state(), abbi.getHealth(),
                    abbi.guards().stream().map(t -> t.slot() + ": " + t.getHealth() + " at " + t.tickCount).toList(), abbi.aimedAt(player.getEyePosition(), player.getLookAngle()));
            int hits = 0;
            for (; hits < 12 && abbi.guardOf(1) == null; hits++) {
                abbi.invulnerableTime = 0;
                abbi.hurt(com.omori.omorimod.skill.OmoriDamageTypes.source(player, com.omori.omorimod.skill.OmoriDamageTypes.SKILL_FIXED_CERTAIN), abbi.getMaxHealth() * 0.02F);
            }
            LOGGER.info("[OMORITEST] ...{} hits more: {}, {} HEART, her guards {}", hits, abbi.state(), abbi.getHealth(), abbi.guards().stream().map(com.omori.omorimod.abyss.AbbiTentacle::slot).toList());
            return abbi.guardOf(1) != null;
        });
        serverCheck(com.omori.omorimod.abyss.AbbiTentacle.QUICK_RISE + 4, "(her guard up)", player -> {
            var abbi = abbiOf(player);
            if (abbi.guardOf(1) == null) {
                return false;
            }
            skHeart[0] = abbi.getHealth();
            skHeart[1] = abbi.guardOf(1).getHealth();
            return !abbi.guardOf(1).rising() && SkillUtil.canReach(player, abbi.guardOf(1));
        });
        step(60, () -> mc.setScreen(new SkillWheelScreen()));
        step(1, () -> press(GLFW.GLFW_KEY_1));
        step(6, () -> check("STAB chosen, OMORI looking at her guarded middle: she, or her guard, its target (behind her wall both)", SkillTargeting.active()
                && (SkillTargeting.target() instanceof com.omori.omorimod.abyss.AbbiEntity
                || SkillTargeting.target() instanceof com.omori.omorimod.abyss.AbbiTentacle t && t.role() == com.omori.omorimod.abyss.AbbiTentacle.Role.GUARD)));
        step(3, () -> screenshot("omoritest_abbi_skill_on_guard.png"));
        step(1, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        serverCheck(Skill.STAB.effectDelayTicks() + 8, "STAB at her guarded part: her guard takes it, not her", player -> {
            var abbi = abbiOf(player);
            var guard = abbi.guardOf(1);
            LOGGER.info("[OMORITEST] ...her HEART {} -> {}; her guard's {} -> {}", skHeart[0], abbi.getHealth(), skHeart[1], guard == null ? -1 : guard.getHealth());
            return abbi.getHealth() == skHeart[0] && (guard == null || guard.getHealth() < skHeart[1]);
        });
        commands(1, "effect clear @s");

        section("abyss.lunge");
        // The user's: spots of the floor round OMORI light up; out of each a TENTACLE shoots slanting at where OMORI stood, and is
        // back under at once, hit or missed; a few a while apart, or many in a burst.
        step(1, () -> SceneScreen.speed = 1);
        commands(1, "class @s omori", "gamemode survival", "difficulty normal", "effect clear @s", "emotion @s neutral");
        double luX = com.omori.omorimod.abyss.AbyssLayout.ABBI_X, luZ = com.omori.omorimod.abyss.AbyssLayout.ABBI_Z;
        int tell = com.omori.omorimod.abyss.AbbiEntity.LUNGE_TELL, out = com.omori.omorimod.abyss.AbbiEntity.LUNGE_OUT;
        int gone = tell + out + com.omori.omorimod.abyss.AbbiEntity.LUNGE_STAYS + com.omori.omorimod.abyss.AbbiEntity.LUNGE_BACK;
        serverCheck(1, "(OMORI of level 43; ABBI there, as before she was ever fought)", player -> {
            com.omori.omorimod.exp.OmoriExp.setLevelAndSync(player, 43);
            player.setHealth(player.getMaxHealth());
            com.omori.omorimod.abyss.TheAbyss.revive(player.server);
            com.omori.omorimod.abyss.TheAbyss.sendTo(player, new Vec3(luX - 18, floorF.y + 1, luZ), -90);
            return true;
        });
        serverUntil(500, "(she wakes and fights; her turns and her TENTACLES' held)", player -> {
            var abbi = abbiOf(player);
            if (abbi == null || abbi.state() != com.omori.omorimod.abyss.AbbiEntity.State.FIGHT || tentaclesOf(player).size() != 4) {
                return false;
            }
            abbi.holdTurnsForTests(true);
            tentaclesOf(player).forEach(t -> t.holdTurnsForTests(true));
            return true;
        });
        float[] luHp = {0};
        Vec3[] luAt = {null, null};
        serverCheck(30, "(her TENTACLES out of the way, to see it by itself)", player -> {
            tentaclesOf(player).forEach(t -> t.kill());
            abbiOf(player).holdTurnsForTests(true);
            return true;
        });
        step(1, () -> mc.gui.getChat().clearMessages(false));
        serverCheck(30, "(her LUNGE on OMORI: one spot)", player -> {
            player.teleportTo(player.serverLevel(), luX - 12, floorF.y + 1, luZ, -90, 10);
            player.setHealth(player.getMaxHealth());
            luHp[0] = player.getHealth();
            abbiOf(player).lungeForTests(player.position(), 1, 20);
            return abbiOf(player).act() == com.omori.omorimod.abyss.AbbiEntity.Act.LUNGE;
        });
        serverCheck(2, "LUNGE: a spot of the floor lit up near OMORI (round it, a few blocks off, in the room there is), its TENTACLE to shoot at where OMORI "
                + "stands", player -> {
            var lunges = abbiOf(player).lunges();
            if (lunges.size() != 1) return false;
            var l = lunges.get(0);
            luAt[0] = l.from();
            luAt[1] = l.at();
            double far = Math.hypot(l.from().x - player.getX(), l.from().z - player.getZ());
            LOGGER.info("[OMORITEST] ...its spot at {}, {} blocks from OMORI; aimed at {}", l.from(), far, l.at());
            return far >= com.omori.omorimod.abyss.AbbiEntity.LUNGE_NEAR - 0.01 && far <= com.omori.omorimod.abyss.AbbiEntity.LUNGE_FAR + 0.01
                    && Math.abs(l.from().y - (floorF.y + 1)) < 0.01 && l.from().x > com.omori.omorimod.abyss.AbbiEntity.CAGE_X + 1
                    && l.from().x < com.omori.omorimod.abyss.AbbiEntity.BARRIER_X && Math.hypot(l.at().x - player.getX(), l.at().z - player.getZ()) < 0.1
                    && l.at().y > player.getY() + 0.5;
        });
        until(20, "...seen (this client told of it)", () -> mc.level.getEntitiesOfClass(com.omori.omorimod.abyss.AbbiEntity.class,
                mc.player.getBoundingBox().inflate(48)).stream().anyMatch(a -> a.lunges().size() == 1));
        step(1, () -> {
            mc.options.hideGui = true;
            Vec3 mid = luAt[0].add(luAt[1]).scale(0.5);
            Vec3 side = new Vec3(-(luAt[1].z - luAt[0].z), 0, luAt[1].x - luAt[0].x).normalize();
            cameraAt(mid.add(side.scale(5.5)).add(0, 2.4, 0), new Vec3(mid.x, floorF.y + 1.6, mid.z));
        });
        step(tell - 9, () -> screenshot("omoritest_abbi_lunge_lit.png"));
        step(out + 5, () -> screenshot("omoritest_abbi_lunge_out.png"));
        serverCheck(1, "its TENTACLE out along its slant: OMORI, still where it stood, hit (a small share of its HEART) and shoved", player -> {
            LOGGER.info("[OMORITEST] ...{} -> {} of {}", luHp[0], player.getHealth(), player.getMaxHealth());
            return player.getHealth() < luHp[0] && luHp[0] - player.getHealth() <= player.getMaxHealth() * 0.2F;
        });
        serverUntil(gone, "...back under the floor at once (nothing of it left), her LUNGE over", player -> abbiOf(player).lunges().isEmpty()
                && abbiOf(player).act() == com.omori.omorimod.abyss.AbbiEntity.Act.NONE);
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        serverCheck(20, "(her LUNGE again: one spot)", player -> {
            player.teleportTo(player.serverLevel(), luX - 12, floorF.y + 1, luZ, -90, 10);
            player.setHealth(player.getMaxHealth());
            luHp[0] = player.getHealth();
            abbiOf(player).lungeForTests(player.position(), 1, 20);
            return abbiOf(player).act() == com.omori.omorimod.abyss.AbbiEntity.Act.LUNGE;
        });
        step(3, () -> {
            // (As OMORI sees it: turned to the spot.)
            for (var a : mc.level.getEntitiesOfClass(com.omori.omorimod.abyss.AbbiEntity.class, mc.player.getBoundingBox().inflate(48))) {
                if (!a.lunges().isEmpty()) {
                    Vec3 spot = a.lunges().get(0).from();
                    mc.player.setYRot((float) Math.toDegrees(Math.atan2(-(spot.x - mc.player.getX()), spot.z - mc.player.getZ())));
                    mc.player.setXRot(24);
                }
            }
        });
        step(3, () -> screenshot("omoritest_abbi_lunge_first_person.png"));
        serverCheck(tell - 12, "(OMORI steps well away from where it stood, off its line, while the spot is alight)", player -> {
            var l = abbiOf(player).lunges().get(0);
            Vec3 way = l.at().subtract(l.from());
            Vec3 side = new Vec3(-way.z, 0, way.x).normalize().scale(3);
            Vec3 to = player.position().add(side);
            if (to.z < com.omori.omorimod.abyss.AbyssLayout.LAIR_Z0 + 1 || to.z > com.omori.omorimod.abyss.AbyssLayout.LAIR_Z1) {
                to = player.position().subtract(side);
            }
            player.teleportTo(player.serverLevel(), to.x, to.y, to.z, -90, 10);
            return com.omori.omorimod.abyss.AbbiEntity.offLine(l, player.position().add(0, 0.9, 0)) > com.omori.omorimod.abyss.AbbiEntity.LUNGE_HIT;
        });
        serverCheck(6 + out + 3, "...stepped away in time: its TENTACLE shoots at where OMORI stood and misses, OMORI untouched", player ->
                player.getHealth() >= luHp[0]);
        serverUntil(gone, "...and is back under the floor at once all the same", player -> abbiOf(player).lunges().isEmpty());
        int[] lit = {0};
        serverCheck(10, "(her LUNGE in a burst: five spots close together, OMORI staying where it is)", player -> {
            player.teleportTo(player.serverLevel(), luX - 12, floorF.y + 1, luZ, -90, 10);
            player.setHealth(player.getMaxHealth());
            luHp[0] = player.getHealth();
            lit[0] = abbiOf(player).lungesLitForTests();
            abbiOf(player).lungeForTests(player.position(), 5, 6);
            return true;
        });
        step(1, () -> {
            mc.options.hideGui = true;
            cameraAt(new Vec3(luX - 12 - 6.5, floorF.y + 5.2, luZ - 4.5), new Vec3(luX - 12, floorF.y + 1.2, luZ));
        });
        step(tell + 2, () -> screenshot("omoritest_abbi_lunge_burst.png"));
        step(8, () -> screenshot("omoritest_abbi_lunge_burst_2.png"));
        step(8, () -> screenshot("omoritest_abbi_lunge_burst_3.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        serverUntil(120, "in a burst: five spots lit one after another, close together, each where OMORI was by then; all of them gone back under; OMORI, "
                + "standing there, hit more than once", player -> {
            var abbi = abbiOf(player);
            return abbi.lungesLitForTests() - lit[0] == 5 && abbi.lunges().isEmpty() && abbi.act() == com.omori.omorimod.abyss.AbbiEntity.Act.NONE
                    && luHp[0] - player.getHealth() > player.getMaxHealth() * 0.12F;
        });
        serverCheck(1, "(as she picks it herself: one by one, three or four spots, a while apart)", player -> {
            player.setHealth(player.getMaxHealth());
            lit[0] = abbiOf(player).lungesLitForTests();
            abbiOf(player).actForTests(com.omori.omorimod.abyss.AbbiEntity.Act.LUNGE, player.position());
            return abbiOf(player).act() == com.omori.omorimod.abyss.AbbiEntity.Act.LUNGE;
        });
        serverUntil(200, "one by one: three or four spots, a while apart", player -> {
            var abbi = abbiOf(player);
            int n = abbi.lungesLitForTests() - lit[0];
            return abbi.act() == com.omori.omorimod.abyss.AbbiEntity.Act.NONE && abbi.lunges().isEmpty() && n >= 3 && n <= 4;
        });
        commands(1, "effect clear @s");

        section("abyss.revive");
        step(1, () -> SceneScreen.speed = 1);
        commands(1, "class @s omori", "gamemode survival", "difficulty normal", "effect clear @s");
        double reviveX = com.omori.omorimod.abyss.AbyssLayout.ABBI_X, reviveZ = com.omori.omorimod.abyss.AbyssLayout.ABBI_Z;
        serverCheck(1, "(OMORI in her lair; ABBI there)", player -> {
            com.omori.omorimod.exp.OmoriExp.setLevelAndSync(player, 43);
            player.setHealth(player.getMaxHealth());
            com.omori.omorimod.abyss.TheAbyss.revive(player.server);
            com.omori.omorimod.abyss.TheAbyss.sendTo(player, new Vec3(reviveX - 18, floorF.y + 1, reviveZ), -90);
            return true;
        });
        // (She may have been fighting, left so by whatever was looked at before: as new first.)
        serverUntil(200, "(ABBI as new: no longer fighting)", player -> {
            var abbi = abbiOf(player);
            return abbi != null && abbi.state() != com.omori.omorimod.abyss.AbbiEntity.State.FIGHT;
        });
        // (Each way she may be left, and brought back, more than once: not forgiven, forgiven, beaten and nothing said yet.)
        String[] ways = {"no", "no", "yes", "yes", "beaten", "no"};
        int[] exp = {0};
        for (int round = 0; round < ways.length; round++) {
            String way = ways[round];
            int time = round + 1;
            serverUntil(500, "(time " + time + ": she is there, wakes and fights)", player -> {
                var abbi = abbiOf(player);
                if (abbi != null && abbi.state() == com.omori.omorimod.abyss.AbbiEntity.State.FIGHT) {
                    abbi.holdTurnsForTests(true);
                    tentaclesOf(player).forEach(t -> t.holdTurnsForTests(true));
                    return true;
                }
                return false;
            });
            serverCheck(40, "(beaten)", player -> {
                player.setHealth(player.getMaxHealth());
                exp[0] = com.omori.omorimod.exp.OmoriExp.getTotal(player);
                abbiOf(player).hurtForTests(0);
                return abbiOf(player).state() == com.omori.omorimod.abyss.AbbiEntity.State.BEATEN;
            });
            serverCheck(5, "time " + time + ": beaten, she gives what she gives (as the first time: brought back, she had never been fought)", player ->
                    com.omori.omorimod.exp.OmoriExp.getTotal(player) >= exp[0] + 15000 || com.omori.omorimod.exp.OmoriExp.getLevel(player) >= 50);
            until(200, "(her scene)", () -> sceneLineIs("abyss.omori.abbi.sorry"));
            if (!way.equals("beaten")) {
                for (String line : new String[]{"sorry", "pools", "offerings"}) {
                    until(200, "(" + line + ")", () -> sceneLineIs("abyss.omori.abbi." + line));
                    advance("abyss.omori.abbi." + line);
                }
                until(200, "(she begs)", () -> sceneLineIs("abyss.omori.abbi.beg") && scene().choices().size() == 2);
                step(1, () -> scene().choose(way.equals("yes") ? 0 : 1));
                if (way.equals("yes")) {
                    until(200, "(thanks)", () -> sceneLineIs("abyss.omori.abbi.thanks"));
                    advance("abyss.omori.abbi.thanks");
                }
                until(400, "(the scene over)", () -> scene() == null);
                serverUntil(300, "(time " + time + ": " + (way.equals("yes") ? "forgiven" : "gone") + ")", player ->
                        com.omori.omorimod.abyss.TheAbyss.abbi(player.server) == (way.equals("yes") ? com.omori.omorimod.abyss.TheAbyss.Abbi.SPARED
                                : com.omori.omorimod.abyss.TheAbyss.Abbi.GONE));
            }
            if (time == 2) {
                // (Gone: OMORI walks to where she lay; brought back, nobody is left behind her.)
                serverCheck(20, "(OMORI where she lay)", player -> {
                    player.teleportTo(player.serverLevel(), reviveX + 0.5, floorF.y + 1, reviveZ + 2, -90, 0);
                    return true;
                });
            }
            commands(20, "abyss abbi revive");
            serverUntil(200, "/abyss abbi revive, time " + time + " (she was " + (way.equals("yes") ? "forgiven" : way.equals("no") ? "gone" : "beaten, nothing said yet")
                    + "): ABBI back in her lair as before she was ever fought (asleep or waking again), whole", player -> {
                var abbi = abbiOf(player);
                return com.omori.omorimod.abyss.TheAbyss.abbi(player.server) == com.omori.omorimod.abyss.TheAbyss.Abbi.THERE && abbi != null
                        && (abbi.state() == com.omori.omorimod.abyss.AbbiEntity.State.ASLEEP || abbi.fighting()) && abbi.getHealth() >= abbi.getMaxHealth();
            });
            if (time == 2) {
                serverCheck(5, "...OMORI, standing where she lay as she came back: set down in front of her (nobody left behind her)", player ->
                        player.getX() < com.omori.omorimod.abyss.AbbiEntity.BARRIER_X - 0.5 && player.getX() > com.omori.omorimod.abyss.AbbiEntity.BARRIER_X - 3);
            }
            if (way.equals("beaten")) {
                // (Her scene still up, begun before she was brought back: gone through; what is answered is nothing to her now.)
                for (String line : new String[]{"sorry", "pools", "offerings"}) {
                    until(200, "(" + line + ")", () -> sceneLineIs("abyss.omori.abbi." + line));
                    advance("abyss.omori.abbi." + line);
                }
                until(200, "(she begs)", () -> sceneLineIs("abyss.omori.abbi.beg") && scene().choices().size() == 2);
                step(1, () -> scene().choose(1));
                until(400, "(the scene over)", () -> scene() == null);
                serverCheck(com.omori.omorimod.abyss.AbbiEntity.DIE + 20, "...her old scene answered NO after she was brought back: nothing to her (she is there, "
                        + "the world's: THERE)", player -> com.omori.omorimod.abyss.TheAbyss.abbi(player.server) == com.omori.omorimod.abyss.TheAbyss.Abbi.THERE
                        && abbiOf(player) != null);
            }
            until(200, "(no scene left open)", () -> scene() == null);
        }
        // Brought back as she fades away (not forgiven, not gone yet): she doesn't go after all.
        serverUntil(500, "(she is there, fighting)", player -> {
            var abbi = abbiOf(player);
            if (abbi == null || abbi.state() != com.omori.omorimod.abyss.AbbiEntity.State.FIGHT) return false;
            abbi.holdTurnsForTests(true);
            return true;
        });
        serverCheck(40, "(beaten; not forgiven: fading away)", player -> {
            var abbi = abbiOf(player);
            player.setHealth(player.getMaxHealth());
            abbi.hurtForTests(0);
            abbi.decide(player, false);
            return abbi.state() == com.omori.omorimod.abyss.AbbiEntity.State.DYING;
        });
        commands(10, "abyss abbi revive");
        serverCheck(com.omori.omorimod.abyss.AbbiEntity.DIE + 20, "/abyss abbi revive as she fades away: she doesn't go after all (the world's: THERE; she is "
                + "there, whole)", player -> {
            var abbi = abbiOf(player);
            return com.omori.omorimod.abyss.TheAbyss.abbi(player.server) == com.omori.omorimod.abyss.TheAbyss.Abbi.THERE && abbi != null
                    && abbi.state() != com.omori.omorimod.abyss.AbbiEntity.State.DYING && abbi.getHealth() >= abbi.getMaxHealth() * 0.99F;
        });
        step(1, () -> {
            if (scene() != null) {
                scene().confirm();
            }
        });
        until(400, "(her scene, begun before, over)", () -> {
            if (scene() != null && scene().choices().size() == 2) {
                scene().choose(1);
            } else if (scene() != null) {
                scene().confirm();
            }
            return scene() == null;
        });
        // The user's own case: brought back while playing as one that can't be hurt (creative): she wakes for it all the same,
        // there to be seen at once; watching only (spectator), nobody is there for her: she settles, her wall back down.
        serverUntil(500, "(she is there, fighting)", player -> abbiOf(player) != null && abbiOf(player).state() == com.omori.omorimod.abyss.AbbiEntity.State.FIGHT);
        serverCheck(1, "(OMORI in front of her middle, a little back)", player -> {
            player.teleportTo(player.serverLevel(), reviveX - 12, floorF.y + 1, reviveZ, -90, -8);
            player.removeAllEffects();
            return true;
        });
        commands(1, "gamemode creative");
        commands(20, "abyss abbi revive");
        serverUntil(60, "/abyss abbi revive, playing as one that can't be hurt: ABBI as before she was ever fought...", player -> {
            var abbi = abbiOf(player);
            return abbi != null && player.isCreative() && (abbi.state() == com.omori.omorimod.abyss.AbbiEntity.State.ASLEEP
                    || abbi.state() == com.omori.omorimod.abyss.AbbiEntity.State.WAKING) && abbi.getHealth() >= abbi.getMaxHealth();
        });
        serverUntil(200, "...and she wakes for it all the same (there to be seen at once, her fight on)", player -> {
            var abbi = abbiOf(player);
            return abbi != null && player.isCreative() && abbi.state() == com.omori.omorimod.abyss.AbbiEntity.State.FIGHT && abbi.caged() && tentaclesOf(player).size() == 4;
        });
        until(100, "...her lair's dark gone, she is seen", () -> com.omori.omorimod.client.AbyssClient.lairDarkForTests() < 0.01F);
        step(1, () -> mc.gui.getChat().clearMessages(false));
        step(20, () -> screenshot("omoritest_abbi_revived_creative.png"));
        float[] creativeHp = {0};
        serverCheck(1, "(her ATTACK on it)", player -> {
            creativeHp[0] = player.getHealth();
            abbiOf(player).actForTests(com.omori.omorimod.abyss.AbbiEntity.Act.ATTACK, player.position());
            return true;
        });
        serverCheck(com.omori.omorimod.abyss.AbbiEntity.TELL + com.omori.omorimod.abyss.AbbiEntity.ATTACK_STRIKE + 4, "...her hits do nothing to it (it can't be "
                + "hurt), she fights on", player -> player.getHealth() >= creativeHp[0] && abbiOf(player).fighting());
        commands(1, "gamemode spectator");
        serverUntil(20 * 14, "only watching (spectator): nobody there for her; a while later she settles, asleep and whole, her wall of TENTACLES back down",
                player -> {
            var abbi = abbiOf(player);
            return abbi != null && abbi.state() == com.omori.omorimod.abyss.AbbiEntity.State.ASLEEP && !abbi.caged() && tentaclesOf(player).isEmpty()
                    && player.serverLevel().getBlockState(new BlockPos(com.omori.omorimod.abyss.AbbiEntity.CAGE_X, floorF.y + 2,
                    com.omori.omorimod.abyss.AbyssLayout.LAIR_Z0 + 4)).isAir();
        });
        commands(1, "gamemode survival", "effect clear @s");

        section("abyss.mari");
        // "Mari?" following OMORI doesn't go down into THE ABYSS: back at her picnic, waiting, without a word; nor does she
        // come back to an OMORI that joins the game down there, till it is out (as WHITE SPACE and BLACK SPACE).
        commands(1, "class @s omori", "gamemode creative", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        // (Back beside OMORI after a fight she says how blurry it all went: none going on, whatever was looked at before.)
        serverUntil(600, "(no fight of OMORI's going on)", player -> !com.omori.omorimod.battle.OmoriBattle.get(player).inCombat());
        serverCheck(20, "(\"Mari?\" following; her picnic's chunk loaded, to see her there)", player -> {
            forcePicnicChunk(player, true);
            return com.omori.omorimod.headspace.MariStory.summonFor(player) != null;
        });
        step(40, () -> { });
        step(1, () -> mc.gui.getChat().clearMessages(false));
        serverCheck(1, "(OMORI down into THE ABYSS)", player -> {
            com.omori.omorimod.abyss.TheAbyss.sendTo(player, floorE);
            return com.omori.omorimod.abyss.TheAbyss.isIn(player.level());
        });
        serverCheck(20, "\"Mari?\" doesn't go down into THE ABYSS with OMORI: back at her picnic, waiting for it", player -> {
            var forest = player.server.getLevel(Headspace.LEVEL);
            boolean waits = forest != null && !forest.getEntities(com.omori.omorimod.hangman.ModEntities.MARI.get(),
                    m -> player.getUUID().equals(m.waitingFor())).isEmpty();
            LOGGER.info("[OMORITEST] ...maris down there {}, waiting at her picnic {}", maris(player).size(), waits);
            return maris(player).isEmpty() && waits;
        });
        step(1, () -> check("...without a word (nothing said)", com.omori.omorimod.client.OmoriMessageBox.currentText() == null && scene() == null));
        step(20, () -> screenshot("omoritest_abyss_mari_not_along.png"));
        // Joining the game again down there.
        java.util.List<Component> said = new java.util.ArrayList<>();
        step(1, () -> net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.client.event.ClientChatReceivedEvent event) -> said.add(event.getMessage())));
        serverCheck(1, "(OMORI leaves the game and joins it again, down there)", player -> {
            com.omori.omorimod.headspace.MariStory.onLogout(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent(player));
            com.omori.omorimod.headspace.MariStory.onLogin(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent(player));
            forcePicnicChunk(player, false);
            return true;
        });
        step(140, () -> check("joined again down there: she doesn't come back to it in THE ABYSS (7 s on)", said.stream().noneMatch(OmoriTestMod::mariJoined)));
        serverCheck(1, "...nor is she there", player -> com.omori.omorimod.abyss.TheAbyss.isIn(player.level()) && maris(player).isEmpty());
        serverCheck(1, "(OMORI back up)", player -> {
            com.omori.omorimod.abyss.TheAbyss.up(player);
            return true;
        });
        serverUntil(100, "(up in the DEEP WELL)", player -> com.omori.omorimod.deepwell.DeepWell.isIn(player.level()));
        step(60, () -> check("...not yet right after it is out", said.stream().noneMatch(OmoriTestMod::mariJoined)));
        until(200, "...back 5 s after it is out of THE ABYSS: \"Mari joined the game\"", () -> said.stream().anyMatch(OmoriTestMod::mariJoined));
        serverCheck(5, "...and she is there with it, up in the DEEP WELL", player -> com.omori.omorimod.deepwell.DeepWell.isIn(player.level())
                && maris(player).size() == 1);
        step(20, () -> screenshot("omoritest_abyss_mari_back.png"));
        step(5, () -> mc.setScreen(null));
        serverCheck(1, "(gone for good, for the next tests)", player -> {
            com.omori.omorimod.headspace.MariStory.reset(player);
            return true;
        });
    }

    /** The middle of a tile of one of THE ABYSS's floors, stood on. */
    static Vec3 abyssTile(com.omori.omorimod.abyss.AbyssLayout.Floor floor, int tx, int ty) {
        return new Vec3(tx * 2 + 1, floor.y + 1, ty * 2 + 1);
    }

    /** A spot of open floor beside a tile of one of THE ABYSS's floors (a tile or two off it, nothing on it). */
    static Vec3 abyssBy(com.omori.omorimod.abyss.AbyssLayout.Floor floor, int tx, int ty) {
        var map = floor.map();
        for (int far = 1; far <= 3; far++) {
            for (int[] d : new int[][]{{0, 1}, {1, 0}, {-1, 0}, {0, -1}, {1, 1}, {-1, 1}, {1, -1}, {-1, -1}}) {
                int x = tx + d[0] * far, y = ty + d[1] * far;
                boolean open = true;
                for (int q = 0; q < 4; q++) {
                    open &= map.cell(x * 2 + (q & 1), y * 2 + (q >> 1)) == com.omori.omorimod.abyss.AbyssLayout.FLOOR;
                }
                boolean taken = map.transfers.stream().anyMatch(t -> t.x() == x && t.y() == y) || map.rocks.stream().anyMatch(r -> r.x() == x && r.y() == y)
                        || map.melons.stream().anyMatch(m -> m.x() == x && m.y() == y) || map.lights.stream().anyMatch(l -> Math.abs(l.x() - (x * 2 + 1)) < 3
                        && Math.abs(l.z() - (y * 2 + 1)) < 3);
                if (open && !taken) {
                    return abyssTile(floor, x, y);
                }
            }
        }
        return abyssTile(floor, tx, ty + 1);
    }

    /** OMORI set on a tile of a floor of THE ABYSS, looking at another: a picture of what it sees there (no HUD). */
    static void abyssView(com.omori.omorimod.abyss.AbyssLayout.Floor floor, int fromX, int fromY, int toX, int toY, String name) {
        Vec3 from = abyssTile(floor, fromX, fromY), to = abyssTile(floor, toX, toY);
        float yaw = (float) Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z));
        serverCheck(20, "(looking at " + name + ")", player -> {
            com.omori.omorimod.abyss.TheAbyss.sendTo(player, from, yaw);
            return com.omori.omorimod.abyss.AbyssLayout.floorAt(floor, (int) Math.floor(from.x), (int) Math.floor(from.z));
        });
        Minecraft mc = Minecraft.getInstance();
        step(1, () -> {
            mc.options.hideGui = true;
            mc.player.setXRot(8);
        });
        step(30, () -> screenshot("omoritest_abyss_" + name + ".png"));
    }
}
