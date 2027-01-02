package com.omori.omoritest;

import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.client.BlackSpaceClient;
import com.omori.omorimod.client.CloudGuide;
import com.omori.omorimod.client.EntityOverlays;
import com.omori.omorimod.client.spider.SpiderOnScreen;
import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.something.SequenceSomethings;
import com.omori.omorimod.something.SomethingMob;
import com.omori.omorimod.spider.SmallSpider;
import com.omori.omorimod.spider.SpiderNest;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import static com.omori.omoritest.OmoriTestMod.*;

/** BLACK SPACE's flat sequences gone over (the user's nine points of 2026-12-24): what stands in the way there is what is seen. */
final class ZoneTests {

    /** NEIGHBORHOOD's houses, stood against as they are drawn (the user, 2026-12-24). */
    static void houses(Minecraft mc) {
        section("bs_04_houses");
        enter(4);
        serverCheck(1, "each house solid where it is drawn, nothing before nor behind it", player -> {
            var place = com.omori.omorimod.headspace.HsWorld.placement(505);
            int many = 0, wrong = 0;
            for (var t : com.omori.omorimod.headspace.Headspace.map(505).things) {
                if (t.style() != 1 || t.w() <= 120 || t.trunk() != 24 || t.planeZ() - t.top() >= 140 || t.left() < 0) {
                    continue;
                }
                many++;
                double x = place.blockX(0) + (t.left() + t.w() / 2.0) / 16, z = place.blockZ(0) + t.planeZ() / 16.0, y = place.y() + 1;
                player.serverLevel().getChunkAt(BlockPos.containing(x, y, z));
                boolean in = !player.level().noCollision(new AABB(x - 0.3, y + 1, z - 0.3, x + 0.3, y + 2, z + 0.3));
                boolean high = !player.level().noCollision(new AABB(x - 0.3, y + 5, z - 0.3, x + 0.3, y + 6, z + 0.3));
                // (Its walls down to the ground, both ends, not only its step: the user, "solo estan conectadas al suelo por unas escaleras".)
                boolean foot = !player.level().noCollision(new AABB(x - 3, y + 0.02, z - 0.05, x - 2.6, y + 0.1, z + 0.05))
                        && !player.level().noCollision(new AABB(x + 2.6, y + 0.02, z - 0.05, x + 3, y + 0.1, z + 0.05));
                boolean step = !player.level().noCollision(new AABB(x - 0.3, y + 0.05, z + 0.2, x + 0.1, y + 0.3, z + 0.3))
                        && player.level().noCollision(new AABB(x - 0.3, y + 0.5, z + 0.2, x + 0.1, y + 1.5, z + 0.3));
                // (Those the map's east side cuts: a wall there all the way up.)
                boolean cut = t.left() + t.w() > com.omori.omorimod.headspace.Headspace.map(505).width * 32;
                if (!in || !high || !cut && (!foot || !step)) {
                    if (wrong++ < 6) {
                        LOGGER.info("[OMORITEST] house at {}, {}: in {} high {} foot {} step {}", x, z, in, high, foot, step);
                        for (int up = 0; up < 9; up++) {
                            BlockPos p = BlockPos.containing(x, y + up, z);
                            LOGGER.info("[OMORITEST] . up {}: {} shape {}", up, player.level().getBlockState(p), com.omori.omorimod.headspace.Headspace.frameShape(p));
                        }
                    }
                }
            }
            LOGGER.info("[OMORITEST] {} houses, {} wrong", many, wrong);
            return many > 60 && wrong == 0;
        });
        step(1, () -> Boxes.shown = true);
        view(505, "z4_front", 30, 24, 3, 5, 14);
        view(505, "z4_side", 30, 24, 14, 5, 4);
        step(1, () -> Boxes.shown = false);
        view(505, "z4_behind", 30, 24, 8, 6, -12);
        view(505, "z4_over", 34, 30, 0, 16, 22);
        view(505, "z4_far_door", 72, 65, 4, 4, 13);
        view(505, "z4_foot", 30, 27.5, 2, 2.2, 7);
        view(505, "z4_foot_side", 30, 27.5, 7, 2, 3);
        section("bs_05_stump");
        enter(5);
        view(454, "z5_stump", 185, 7, 0, 2, 6);
        view(454, "z5_stump_side", 185, 7, 5, 2.4, 1.5);
        view(454, "z5_stump_near", 185, 7, 1.5, 1.2, 3.2);
    }


    private ZoneTests() {
    }

    static void enter(int sequence) {
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "clear @s", "charm @s equip none", "omoriexp @s level 40", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence " + sequence);
        step(60, () -> {
            BlackSpaceClient.hush();
            Minecraft.getInstance().gui.getChat().clearMessages(true);
        });
        commands(1, "gamemode creative");
    }

    /** From (dx, up, dz) blocks off a tile, looking at it. */
    static void view(int map, String name, double tx, double ty, double dx, double up, double dz) {
        serverCheck(1, name + ": there", player -> {
            Vec3 at = BlackSpace.tileCentre(map, new int[]{0, 0}).add(2 * tx - 1, 0, 2 * ty - 1);
            player.setDeltaMovement(Vec3.ZERO);
            player.connection.teleport(at.x + dx, at.y, at.z + dz, 180, 10);
            return true;
        });
        step(16, () -> {
            Vec3 at = BlackSpace.tileCentre(map, new int[]{0, 0}).add(2 * tx - 1, 0, 2 * ty - 1);
            cameraAt(at.add(dx, up, dz), at.add(0, 1.5, 0));
        });
        step(4, () -> screenshot("omoritest_" + name + ".png"));
        step(1, () -> cameraAt(null, null));
    }

    private static void put(ServerPlayer player, int map, double tx, double ty) {
        Vec3 at = BlackSpace.tileCentre(map, new int[]{0, 0}).add(2 * tx - 1, 0, 2 * ty - 1);
        player.setDeltaMovement(Vec3.ZERO);
        player.connection.teleport(at.x, at.y, at.z, 180, 10);
    }

    /** What is aimed at from one place to another, as a player's crosshair does, there used: whether it says something. */
    private static boolean uses(ServerPlayer player, int map, double tx, double ty, double up, double fromSouth) {
        Vec3 at = BlackSpace.tileCentre(map, new int[]{0, 0}).add(2 * tx - 1, up, 2 * ty - 1);
        BlockHitResult hit = player.level().clip(new ClipContext(at.add(0, 0.6, fromSouth), at.add(0, 0, -1), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        BlockState state = player.level().getBlockState(hit.getBlockPos());
        InteractionResult result = state.useWithoutItem(player.level(), player, hit);
        LOGGER.info("[OMORITEST] aimed at {},{}: {} at {}, {}", tx, ty, state.getBlock(), hit.getBlockPos(), result);
        return result.consumesAction();
    }

    static void segmentTwo(Minecraft mc) {
        section("bs_02_views");
        enter(2);
        step(1, () -> Boxes.shown = true);
        view(445, "z2_start", 30, 28, 6, 14, 22);
        view(445, "z2_cloud", 17, 12, 3, 9, 18);
        view(445, "z2_lamp", 21, 14, 3, 6, 14);
        view(445, "z2_house", 24, 13, 4, 6, 12);
        view(445, "z2_cathouse", 31, 8, 4, 6, 14);
        view(445, "z2_cat", 44, 19, 2, 9, 18);
        view(445, "z2_table", 40, 7, 0, 7, 14);
        view(445, "z2_picture", 37, 44, 0, 6, 14);
        view(445, "z2_cake", 29, 57, 0, 6, 14);
        view(445, "z2_bed", 14, 71, 0, 6, 14);
        view(445, "z2_dog", 60, 60, 0, 6, 14);
        view(445, "z2_rings", 47, 53, 0, 12, 18);
        view(445, "z2_dolls", 73, 38, 0, 6, 14);
        view(445, "z2_cactus", 75, 13, 0, 6, 14);
        view(445, "z2_key", 51, 60, 0, 9, 16);
        view(445, "z2_seven", 76, 77, 0, 7, 16);
        view(445, "z2_toys", 50, 32, 0, 9, 20);
        step(1, () -> Boxes.shown = false);

        section("bs_02_uses");
        enter(2);
        // The ends of what is drawn, not only OMORI's one tile of each: the houses, the picture, the bed, the dog, the dolls.
        double[][] used = {{29, 8.9}, {31, 8.9}, {25, 13.8}, {36.8, 44.8}, {37.8, 44.8}, {58.5, 61.2}, {61, 61.2}, {13, 71.7}, {40.5, 20.6}, {45, 20.6}};
        for (double[] u : used) {
            serverCheck(4, "used at " + u[0] + "," + u[1], player -> {
                put(player, 445, u[0], u[1] + 1.5);
                return uses(player, 445, u[0], u[1], 1, 3);
            });
        }
        serverCheck(4, "...nothing where nothing is drawn (the rings, by the lamp)", player -> {
            put(player, 445, 45, 49.5);
            return player.level().noCollision(player, player.getBoundingBox().inflate(3, 0, 3)) && !uses(player, 445, 45, 49, 0.5, 3);
        });

        section("bs_02_cloud");
        enter(2);
        commands(1, "gamemode survival");
        serverCheck(2, "by the cloud", player -> {
            put(player, 445, 17.5, 16);
            return true;
        });
        step(20, () -> check("...it stands there", CloudGuide.along() == 0));
        serverCheck(1, "...come near it", player -> {
            put(player, 445, 18, 15.2);
            return true;
        });
        step(16, () -> screenshot("omoritest_z2_cloud_says.png"));
        until(200, "...told, it goes", () -> {
            if (scene() != null && mc.player.tickCount % 10 == 0) {
                scene().confirm();
            }
            return CloudGuide.along() > 3;
        });
        step(90, () -> check("...and waits for OMORI, not gone too far", CloudGuide.along() > 5 && !CloudGuide.going()));
        double[] was = {0};
        step(1, () -> was[0] = CloudGuide.along());
        step(20, () -> screenshot("omoritest_z2_cloud_waits.png"));
        step(1, () -> check("...still there", CloudGuide.along() - was[0] < 0.3));
        int[] shot = {0};
        // (OMORI after it, a step every tick.)
        serverUntil(900, "...followed, it leads to the BLACK KEY", player -> {
            Vec3 to = CloudGuide.at(Math.max(0, CloudGuide.along() - 5)), step = to.subtract(player.position()).multiply(1, 0, 1);
            if (step.length() > 0.3) {
                Vec3 next = player.position().add(step.normalize().scale(0.3));
                player.connection.teleport(next.x, next.y, next.z, (float) Math.toDegrees(Math.atan2(-step.x, step.z)), 5);
            }
            if (++shot[0] % 60 == 30 && shot[0] < 400) {
                int n = shot[0] / 60;
                mc.execute(() -> screenshot("omoritest_z2_cloud_leads" + n + ".png"));
            }
            return CloudGuide.along() > CloudGuide.length() - 0.5;
        });
        step(10, () -> screenshot("omoritest_z2_cloud_key.png"));
        serverCheck(1, "...the key by it", player -> {
            put(player, 445, 51.5, 62.5);
            return true;
        });
        until(60, "...picked up", () -> BlackSpace.clientProgress.keyFound(1));
        step(30, BlackSpaceClient::hush);
        // The RED HANDS there, and in TWOSIDE's dark.
        view(445, "z2_hands", 49, 8, 0, 3, 5);
        view(445, "z2_hands_far", 49, 8, 0, 8, 34);
        commands(20, "blackspace @s sequence 15");
        step(60, () -> {
            BlackSpaceClient.hush();
            Minecraft.getInstance().gui.getChat().clearMessages(true);
        });
        serverCheck(1, "TWOSIDE's key", player -> {
            BlackSpace.keyHad(player, com.omori.omorimod.blackspace.BlackSpaceSequence.ALL.get(14));
            return true;
        });
        view(512, "z15_hands", com.omori.omorimod.blackspace.BlackSpaceSequence.ALL.get(14).hands().get(0)[0] + 0.5,
                com.omori.omorimod.blackspace.BlackSpaceSequence.ALL.get(14).hands().get(0)[1] + 0.5, 0, 3, 5);

        section("juice_bars");
        commands(1, "class @s omori", "gamemode survival", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0", "kill @e[type=minecraft:zombie]", "time set midnight");
        commands(20, "summon minecraft:zombie 1000.5 -60 1004.5 {NoAI:1b,Tags:[\"jb\"]}", "summon minecraft:zombie 1003.0 -60 1004.5 {NoAI:1b,Tags:[\"jw\"]}");
        int[] ids = {0, 0};
        serverCheck(1, "one with less JUICE than it had", player -> {
            for (var z : player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Zombie.class, player.getBoundingBox().inflate(10))) {
                boolean less = z.getTags().contains("jb");
                ids[less ? 0 : 1] = z.getId();
                if (less) {
                    JuiceUtil.setCurrentAndSync(z, 7);
                }
            }
            return ids[0] != 0 && ids[1] != 0;
        });
        until(20, "...its JUICE seen, the other's not", () -> mc.level.getEntity(ids[0]) instanceof LivingEntity a && mc.level.getEntity(ids[1]) instanceof LivingEntity b
                && EntityOverlays.juiceShown(a, mc.player) != null && EntityOverlays.juiceShown(a, mc.player).current() == 7 && EntityOverlays.juiceShown(b, mc.player) == null);
        step(4, () -> screenshot("omoritest_juice_bars.png"));
        serverCheck(1, "...whole again", player -> {
            JuiceUtil.setCurrentAndSync((LivingEntity) player.level().getEntity(ids[0]), 20);
            return true;
        });
        until(20, "...no more", () -> EntityOverlays.juiceShown((LivingEntity) mc.level.getEntity(ids[0]), mc.player) == null);
        // Someone of no class: an OMORI's both, whole as they are; a zombie's neither.
        commands(1, "class @s none", "testplayer");
        commands(5, "class Test1 omori");
        until(60, "...of no class: an OMORI's HEART and JUICE, whole", () -> mc.level.players().stream().anyMatch(p -> p != mc.player
                && EntityOverlays.barOver(p) && EntityOverlays.juiceShown(p, mc.player) != null));
        step(20, () -> screenshot("omoritest_juice_other.png"));
        commands(1, "testplayer remove", "class @s omori", "kill @e[type=minecraft:zombie]");
    }

    static void segmentSeven(Minecraft mc) {
        section("bs_07_views");
        enter(7);
        step(1, () -> Boxes.shown = true);
        view(458, "z7_start", 8, 20, 2, 12, 16);
        view(458, "z7_table", 20, 19, 0, 9, 16);
        view(458, "z7_mid", 50, 20, 0, 14, 20);
        view(458, "z7_far", 80, 20, 0, 14, 20);
        view(458, "z7_melon", 38, 19, 0, 4, 7);
        step(1, () -> Boxes.shown = false);
        serverCheck(2, "a melon used where it is drawn", player -> {
            put(player, 458, 38.5, 21);
            return uses(player, 458, 38.5, 19.5, 0.7, 3);
        });
    }

    /** The weak SOMETHINGS of five sequences: they come by themselves, for a level 40 OMORI; none in the others. */
    static void weakSomethings(Minecraft mc) {
        section("bs_weak_somethings");
        for (int sequence : new int[]{1, 3, 4, 5, 14}) {
            int map = com.omori.omorimod.blackspace.BlackSpaceSequence.ALL.get(sequence - 1).map();
            enter(sequence);
            SomethingMob[] one = {null};
            // (Two or more; down the fourteenth's corridor, three tiles wide, there is room for a second one only now and then.)
            serverUntil(400, "some there already in the sequence " + sequence, player -> {
                var about = SequenceSomethings.about(player.serverLevel(), player.position());
                about.stream().findFirst().ifPresent(m -> one[0] = m);
                return about.size() >= (sequence == 14 ? 1 : 2);
            });
            serverCheck(1, "...of level 40, taking some hits, on the ground, away from OMORI", player -> {
                SomethingMob m = one[0];
                double far = m.distanceTo(player);
                LOGGER.info("[OMORITEST] {} {} HEART {} hit {} at {} blocks, map {}", sequence, m.kind(), m.getMaxHealth() * m.heartScale(), m.omoriDamage(), far,
                        com.omori.omorimod.headspace.Headspace.mapAt(m.getX(), m.getY(), m.getZ()));
                return m.omoriLevel() == 40 && m.omoriDamage() <= 0.081F * player.getMaxHealth() && far > 8 && m.level().noCollision(m)
                        && com.omori.omorimod.headspace.Headspace.mapAt(m.getX(), m.getY(), m.getZ()) == map;
            });
            step(1, () -> cameraAt(one[0].position().add(3, 2.4, 6), one[0].position().add(0, 1.3, 0)));
            step(14, () -> screenshot("omoritest_weak_" + sequence + ".png"));
            step(1, () -> cameraAt(null, null));
            if (sequence == 1) {
                int[] had = {0, 0};
                serverCheck(30, "one beaten", player -> {
                    had[0] = OmoriExp.getTotal(player);
                    had[1] = player.getData(com.omori.omorimod.ModAttachments.CLAMS);
                    one[0].hurt(player.damageSources().playerAttack(player), 1e6F);
                    return one[0].isDeadOrDying();
                });
                serverCheck(60, "...no EXP, no CLAMS", player -> OmoriExp.getTotal(player) == had[0] && player.getData(com.omori.omorimod.ModAttachments.CLAMS) == had[1]
                        && player.level().getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, player.getBoundingBox().inflate(60)).isEmpty());
            }
        }
        enter(6);
        serverCheck(400, "...none in another", player -> SequenceSomethings.about(player.serverLevel(), player.position()).isEmpty());
    }

    static void spiders(Minecraft mc) {
        section("bs_09_spiders");
        serverCheck(1, "as they are", player -> {
            SmallSpider.climbsForTests = 0;
            return true;
        });
        enter(9);
        commands(1, "gamemode survival");
        for (int i = 0; i < 2; i++) {
            int side = i;
            step(1, () -> {
                Vec3 web = BlackSpace.tileCentre(459, new int[]{53, 23});
                cameraAt(web.add(side == 0 ? 0 : 7, 3, side == 0 ? 8 : 5), web.add(0, 1.3, 0));
            });
            step(14, () -> screenshot("omoritest_z9_web" + side + ".png"));
        }
        step(1, () -> cameraAt(null, null));
        serverUntil(200, "...they dig their way out about OMORI", player -> SpiderNest.ones().size() >= 3);
        serverCheck(1, "...it looks at them", player -> {
            SmallSpider one = SpiderNest.ones().get(SpiderNest.ones().size() - 1);
            Vec3 at = one.position();
            mc.execute(() -> cameraAt(at.add(1.5, 1.3, 2.6), at.add(0, 0.3, 0)));
            return true;
        });
        step(10, () -> screenshot("omoritest_z9_digs1.png"));
        step(7, () -> screenshot("omoritest_z9_digs2.png"));
        step(1, () -> cameraAt(null, null));
        int[] most = {0}, hits = {0};
        serverUntil(500, "...very many of them", player -> {
            most[0] = Math.max(most[0], SpiderNest.ones().size());
            if (player.getHealth() < player.getMaxHealth() - 0.5F) {
                hits[0]++;
                LOGGER.info("[OMORITEST] a spider took {} of {}", player.getMaxHealth() - player.getHealth(), player.getMaxHealth());
            }
            player.setHealth(player.getMaxHealth());
            return most[0] >= SpiderNest.MOST && hits[0] >= 3;
        });
        step(2, () -> screenshot("omoritest_z9_many.png"));
        serverCheck(1, "one of them climbs", player -> {
            SmallSpider.climbsForTests = 1;
            return true;
        });
        serverUntil(200, "...onto OMORI", player -> {
            player.setHealth(player.getMaxHealth());
            return SpiderNest.on(player) != null;
        });
        serverCheck(1, "(the others gone, none else coming)", player -> {
            SpiderNest.holdForTests = true;
            SpiderNest.ones().stream().filter(o -> o != SpiderNest.on(player)).forEach(net.minecraft.world.entity.Entity::discard);
            return true;
        });
        until(10, "...its picture over the screen, the mouse free", () -> SpiderOnScreen.on() && mc.screen instanceof SpiderOnScreen && !mc.mouseHandler.isMouseGrabbed());
        step(10, () -> screenshot("omoritest_z9_on.png"));
        serverCheck(1, "...nothing hurts it there", player -> {
            SmallSpider one = SpiderNest.on(player);
            return !one.hurt(player.damageSources().playerAttack(player), 50) && one.getHealth() == one.getMaxHealth();
        });
        serverUntil(60, "...and it bites on", player -> player.getHealth() < player.getMaxHealth() - 1);
        step(1, () -> {
            mc.screen.mouseClicked(2, 2, 0);
            check("...a click elsewhere is none", SpiderOnScreen.clicks() == 0);
        });
        for (int i = 0; i < SmallSpider.CLICKS; i++) {
            int n = i;
            step(4, () -> {
                float[] at = SpiderOnScreen.middle();
                check("...clicked " + n + " times", SpiderOnScreen.clicks() == n && mc.screen instanceof SpiderOnScreen);
                if (mc.screen != null) {
                    mc.screen.mouseClicked(at[0], at[1], 0);
                }
            });
            if (n == 3) {
                step(2, () -> screenshot("omoritest_z9_shakes.png"));
            }
        }
        until(10, "...the eighth, and it is off, the mouse the game's again", () -> !SpiderOnScreen.on() && mc.screen == null);
        step(3, () -> screenshot("omoritest_z9_falls.png"));
        serverCheck(4, "...on the ground before OMORI, on its back", player -> {
            SmallSpider one = SpiderNest.ones().stream().findFirst().orElse(null);
            LOGGER.info("[OMORITEST] {} {}", one == null ? null : one.state(), one == null ? 0 : one.distanceTo(player));
            return SpiderNest.on(player) == null && one != null && one.state() == SmallSpider.State.FALLEN && one.distanceTo(player) < 5
                    && one.hurt(player.damageSources().genericKill(), 1);
        });
        // Several at once: one amplifier of SPEED DOWN for each.
        double[] fast = {0};
        serverCheck(1, "four more, onto it", player -> {
            SmallSpider.climbsForTests = 0;
            SpiderNest.ones().forEach(net.minecraft.world.entity.Entity::discard);
            fast[0] = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
            for (int i = 0; i < 4; i++) {
                SpiderNest.come(player.serverLevel(), player.position().add(1, 0, i)).climb(player);
            }
            return SpiderNest.allOn(player).size() == 4 && player.getEffect(ModEffects.SPEED_DOWN).getAmplifier() == 3;
        });
        step(10, () -> screenshot("omoritest_z9_on4.png"));
        step(1, () -> check("...four on the screen", SpiderOnScreen.many() == 4 && mc.screen instanceof SpiderOnScreen));
        serverCheck(70, "...still so after a while, slower", player -> {
            player.setHealth(player.getMaxHealth());
            LOGGER.info("[OMORITEST] speed {} of {}", player.getAttributeValue(Attributes.MOVEMENT_SPEED), fast[0]);
            return player.getEffect(ModEffects.SPEED_DOWN).getAmplifier() == 3 && player.getAttributeValue(Attributes.MOVEMENT_SPEED) < fast[0] * 0.75;
        });
        step(1, () -> cameraAt(mc.player.position().add(1.6, 2.2, 2.4), mc.player.position().add(0, 1.5, 0)));
        step(6, () -> screenshot("omoritest_z9_on4_seen.png"));
        step(1, () -> cameraAt(null, null));
        for (int left = 3; left >= 0; left--) {
            int now = left;
            for (int i = 0; i < SmallSpider.CLICKS; i++) {
                step(2, () -> {
                    float[] at = SpiderOnScreen.middle();
                    if (mc.screen != null) {
                        mc.screen.mouseClicked(at[0], at[1], 0);
                    }
                });
            }
            serverCheck(4, "...one off: " + left + " on it", player -> SpiderNest.allOn(player).size() == now
                    && (now == 0 ? player.getEffect(ModEffects.SPEED_DOWN) == null : player.getEffect(ModEffects.SPEED_DOWN).getAmplifier() == now - 1));
        }
        until(10, "...none on the screen", () -> !SpiderOnScreen.on() && mc.screen == null);
        serverCheck(1, "(as it was)", player -> {
            SpiderNest.holdForTests = false;
            SmallSpider.climbsForTests = -1;
            return true;
        });
        commands(1, "blackspace @s leave");
    }
}
