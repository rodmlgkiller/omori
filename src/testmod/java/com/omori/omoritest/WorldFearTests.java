package com.omori.omoritest;

import com.omori.omorimod.client.WorldFearClient;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.server.level.ServerLevel;
import com.omori.omorimod.whitespace.ReturnPoint;
import com.omori.omorimod.tvgirl.PassiveCleanup;
import com.omori.omorimod.client.FearExitClient;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.battle.BlackDoorSpit;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.fear.FearArena;
import com.omori.omorimod.fear.WorldFears;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsFear;
import com.omori.omorimod.something.SomethingMob;
import com.omori.omorimod.spider.SmallSpider;
import com.omori.omorimod.spider.SpiderNest;
import com.omori.omorimod.whitespace.WhiteSpace;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import static com.omori.omoritest.OmoriTestMod.*;

/** OMORI's fears in the overworld (the user, 2026-12-24): near what it fears, at its fullest, its fight, back. */
final class WorldFearTests {

    private static final Vec3 RIM = new Vec3(998.5, -45, 1008.5), WATER = new Vec3(1006.5, -47.6, 1008.5), ROOM = new Vec3(1044.5, -59, 1004.5);

    static void all(Minecraft mc) {
        section("world_fears.setup");
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral", "time set noon", "weather clear", "gamerule doMobSpawning false", "gamerule sendCommandFeedback false",
                "gamerule doDaylightCycle false", "execute in minecraft:overworld run tp @s 1000.5 -60 990.5 0 0", "kill @e[type=!player]");
        serverCheck(20, "(OMORI level 50, afraid of everything, out there and not)", player -> {
            OmoriExp.setLevelAndSync(player, 50);
            player.setHealth(player.getMaxHealth());
            for (HsFear.Kind kind : HsFear.Kind.values()) {
                Headspace.setOvercome(player, kind, false);
                Headspace.setOvercomeElsewhere(player, kind, false);
            }
            return true;
        });
        step(0, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        water(mc);
        dark(mc);
        spiders(mc);
        lost(mc);
        for (HsFear.Kind kind : HsFear.Kind.values()) {
            seen(mc, kind);
        }
        section("world_fears.end");
        commands(1, "execute in minecraft:overworld run tp @s 1000.5 -60 990.5 0 0", "gamemode creative", "gamerule sendCommandFeedback true", "gamerule doMobSpawning true", "gamerule doDaylightCycle true",
                "time set noon", "kill @e[type=!player]");
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
    }

    /** A picture, nothing of the commands' over it. */
    private static void shot(Minecraft mc, String name) {
        mc.gui.getChat().clearMessages(false);
        screenshot(name);
    }

    private static float fear(ServerPlayer player, HsFear.Kind kind) {
        return WorldFears.fear(player, kind);
    }

    private static void water(Minecraft mc) {
        section("world_fears.water");
        // (A deep pool, its rim about it.)
        commands(1, "fill 996 -60 1000 1016 -46 1016 minecraft:stone", "fill 1000 -58 1002 1014 -46 1014 minecraft:water",
                "tp @s 998.5 -45 1008.5 -90 20");
        serverUntil(100, "by deep water: afraid of drowning, little by little", player -> fear(player, HsFear.Kind.DROWNING) > 0.03F
                && fear(player, HsFear.Kind.SPIDERS) == 0 && fear(player, HsFear.Kind.HEIGHTS) == 0);
        serverCheck(1, "(nearly as much as it gets there)", player -> {
            WorldFears.setForTests(player, HsFear.Kind.DROWNING, 0.6F);
            return true;
        });
        serverCheck(80, "...never more than uneasy on the shore: it comes down to that", player -> {
            LOGGER.info("[OMORITEST] on the shore {}", fear(player, HsFear.Kind.DROWNING));
            return fear(player, HsFear.Kind.DROWNING) < 0.56F && fear(player, HsFear.Kind.DROWNING) > 0.3F;
        });
        step(1, () -> {
            LOGGER.info("[OMORITEST] shown {}, the world at {}, music {}", WorldFearClient.fear(), WorldFearClient.quiet(), WorldFearClient.music());
            // (Lost one and a half times as fast now, it is down near the shore's own already.)
            check("...seen, its music playing, the rest quiet", WorldFearClient.fear() > 0.2F && WorldFearClient.music() && WorldFearClient.quiet() < 0.5F);
        });
        step(1, () -> shot(mc, "omoritest_wf_shore.png"));
        commands(1, "tp @s 1006.5 -47.6 1008.5 -90 20");
        float[] was = {0};
        serverCheck(10, "(in the water)", player -> {
            // (From low: with its head under, four seconds from none to all.)
            WorldFears.setForTests(player, HsFear.Kind.DROWNING, 0.05F);
            was[0] = fear(player, HsFear.Kind.DROWNING);
            return player.isInWater();
        });
        serverCheck(40, "in it, more and more", player -> fear(player, HsFear.Kind.DROWNING) > was[0] + 0.04F);
        serverCheck(1, "(all but at its fullest)", player -> {
            WorldFears.setForTests(player, HsFear.Kind.DROWNING, 0.97F);
            return true;
        });
        serverUntil(60, "at its fullest, taken", WorldFears::taking);
        until(10, "...trembling", WorldFearClient::trembling);
        step(12, () -> shot(mc, "omoritest_wf_tremble.png"));
        int[] hands = {0};
        step(0, () -> hands[0] = com.omori.omorimod.client.GrabView.drawnForTests());
        until(40, "...the hand comes", () -> WorldFearClient.taken(mc.player));
        for (int i = 0; i < 6; i++) {
            int n = i;
            step(8, () -> shot(mc, "omoritest_wf_water_rise" + n + ".png"));
        }
        until(20, "(at its ankle)", () -> true);
        serverCheck(6, "...nothing hurts it now", player -> !player.hurt(player.damageSources().generic(), 5));
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        step(4, () -> shot(mc, "omoritest_wf_water_drag.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        serverUntil(30, "...dragged down", player -> player.getY() < WATER.y - 4);
        step(1, () -> shot(mc, "omoritest_wf_water_down.png"));
        serverUntil(140, "...to the bottom", player -> player.getY() < -56.8 || player.level().dimension() != Level.OVERWORLD);
        step(4, () -> {
            float dark = com.omori.omorimod.client.GrabView.darkness();
            LOGGER.info("[OMORITEST] at the bottom, dark {}", dark);
            check("...the screen gone dark with the depth, all but black down there", dark > 0.7F);
            check("...and no hand drawn over the screen out here", com.omori.omorimod.client.GrabView.drawnForTests() == hands[0]);
            shot(mc, "omoritest_wf_water_bottom.png");
        });
        fight(mc, FearArena.Arena.DROWNING);
        comesOut(mc, "drowning", true);
        serverUntil(400, "beaten, back in the water where it was", player -> {
            boolean back = player.level().dimension() == Level.OVERWORLD;
            if (back) {
                LOGGER.info("[OMORITEST] back at {}", player.position());
            }
            return back && player.position().distanceTo(WATER) < 4 && player.isInWater();
        });
        serverCheck(120, "never again afraid of it out there, still so in the Vast Forest", player -> {
            LOGGER.info("[OMORITEST] {} {} {}", Headspace.overcomeElsewhere(player, HsFear.Kind.DROWNING), Headspace.overcome(player, HsFear.Kind.DROWNING), fear(player, HsFear.Kind.DROWNING));
            return Headspace.overcomeElsewhere(player, HsFear.Kind.DROWNING) && !Headspace.overcome(player, HsFear.Kind.DROWNING)
                    && fear(player, HsFear.Kind.DROWNING) == 0 && player.isInWater();
        });
        step(1, () -> check("...nothing over its eyes, the music gone, heard as ever", WorldFearClient.fear() == 0 && !WorldFearClient.music() && WorldFearClient.quiet() == 1));
        step(1, () -> shot(mc, "omoritest_wf_water_back.png"));
    }

    /** In its arena: its fight there; its fear beaten at once. */
    private static void fight(Minecraft mc, FearArena.Arena arena) {
        String id = arena.id();
        checkOnceIn(FearArena.LEVEL, 60, id + ": in the fear's fight", () -> true);
        serverCheck(1, id + ": its arena, a fight going on", player -> FearArena.Arena.at(player.getX()) == arena && FearArena.fighting(arena) && !WorldFears.taking(player));
        step(1, () -> shot(mc, "omoritest_wf_" + id + "_arena.png"));
        serverCheck(1, "(down where its fear shows itself)", player -> {
            Vec3 at = arena.fearAt();
            switch (arena) {
                case HEIGHTS -> player.teleportTo(at.x, at.y + 0.2, at.z + 7);
                case SPIDERS -> player.teleportTo(at.x, at.y + 0.2, at.z + 8);
                default -> {
                }
            }
            return true;
        });
        serverUntil(300, id + ": its fear there", player -> !fears(player, arena).isEmpty() && fears(player, arena).get(0).tickCount > 110);
        serverCheck(1, "(beaten)", player -> {
            player.setHealth(player.getMaxHealth());
            fears(player, arena).forEach(f -> {
                f.setInvulnerable(false);
                f.kill();
            });
            return true;
        });
    }

    private static java.util.List<SomethingMob> fears(ServerPlayer player, FearArena.Arena arena) {
        return player.serverLevel().getEntitiesOfClass(SomethingMob.class, new AABB(arena.x - 40, -64, -40, arena.x + 40, 320, 100), m -> m.getTags().contains(FearArena.TAG));
    }

    private static void dark(Minecraft mc) {
        section("world_fears.dark");
        commands(1, "fill 1038 -61 998 1052 -52 1012 minecraft:stone", "fill 1039 -60 999 1051 -53 1011 minecraft:air",
                "execute in minecraft:overworld run tp @s 1044.5 -60 1004.5 0 0");
        serverUntil(120, "in the dark: afraid of it", player -> fear(player, HsFear.Kind.HEIGHTS) > 0.04F && fear(player, HsFear.Kind.DROWNING) == 0);
        commands(1, "setblock 1046 -60 1006 minecraft:torch");
        serverCheck(10, "(a light)", player -> {
            WorldFears.setForTests(player, HsFear.Kind.HEIGHTS, 0.6F);
            return true;
        });
        serverCheck(20, "by a light, calm again", player -> {
            LOGGER.info("[OMORITEST] by the torch {}", fear(player, HsFear.Kind.HEIGHTS));
            return fear(player, HsFear.Kind.HEIGHTS) < 0.5F && fear(player, HsFear.Kind.HEIGHTS) > 0.3F;
        });
        step(1, () -> shot(mc, "omoritest_wf_dark.png"));
        commands(1, "setblock 1046 -60 1006 minecraft:air", "setblock 1050 -60 1006 minecraft:torch");
        darkBy(mc, "light 6: calming", 0.6F, 40, 0.6F - 2 * 1.5F / 8);
        commands(1, "setblock 1050 -60 1006 minecraft:air", "setblock 1050 -60 1007 minecraft:torch");
        darkBy(mc, "light 5, no sky: 8 seconds from none to all", 0.3F, 40, 0.3F + 2F / 8);
        commands(1, "setblock 1050 -60 1007 minecraft:air");
        darkBy(mc, "pitch dark, no sky: 5 seconds", 0.3F, 40, 0.3F + 2F / 5);
        // Lost one and a half times as fast as it was last gained.
        commands(1, "setblock 1046 -60 1006 minecraft:torch");
        float[] high = {0};
        serverCheck(6, "(the torch back)", player -> {
            high[0] = fear(player, HsFear.Kind.HEIGHTS);
            return high[0] > 0.3F;
        });
        serverCheck(20, "lost 1.5 times as fast as the pitch dark gave it", player -> {
            float lost = high[0] - fear(player, HsFear.Kind.HEIGHTS);
            LOGGER.info("[OMORITEST] ran lost in a second: {} (about {})", lost, 1.5F / 5);
            return Math.abs(lost - 1.5F / 5) < 0.09F;
        });
        commands(1, "setblock 1046 -60 1006 minecraft:air");
        serverCheck(10, "(the light gone; all but at its fullest)", player -> {
            WorldFears.setForTests(player, HsFear.Kind.HEIGHTS, 0.98F);
            return true;
        });
        serverUntil(60, "at its fullest, taken by the dark", WorldFears::taking);
        until(60, "...a hand comes", () -> WorldFearClient.taken(mc.player));
        step(5, () -> shot(mc, "omoritest_wf_dark_reach.png"));
        step(7, () -> shot(mc, "omoritest_wf_dark_held.png"));
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(3, () -> shot(mc, "omoritest_wf_dark_f5.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        fight(mc, FearArena.Arena.HEIGHTS);
        comesOut(mc, "dark", false);
        serverUntil(400, "beaten, back in the dark room", player -> player.level().dimension() == Level.OVERWORLD && player.position().distanceTo(ROOM) < 3);
        serverCheck(100, "the dark is nothing to it now", player -> fear(player, HsFear.Kind.HEIGHTS) == 0 && Headspace.overcomeElsewhere(player, HsFear.Kind.HEIGHTS)
                && !Headspace.overcome(player, HsFear.Kind.HEIGHTS));
        // Out at night under the open sky: 20 seconds from none to all.
        commands(1, "time set midnight", "execute in minecraft:overworld run tp @s 1000.5 -60 980.5 0 0");
        serverCheck(20, "(afraid of the dark again, out at night)", player -> {
            Headspace.setOvercomeElsewhere(player, HsFear.Kind.HEIGHTS, false);
            WorldFears.forgive(player);
            return true;
        });
        darkBy(mc, "out at night under the sky: 12 seconds", 0.28F, 80, 0.28F + 4F / 12);
        step(1, () -> shot(mc, "omoritest_wf_night.png"));
        // Another dimension, not one of the mod's: the Nether. (Held meanwhile: in the dark there, five seconds and it
        // would be taken before it is looked at.)
        serverCheck(1, "(held)", player -> {
            WorldFears.holdForTests = true;
            WorldFears.setForTests(player, HsFear.Kind.HEIGHTS, 0);
            return true;
        });
        commands(1, "time set noon", "execute in minecraft:the_nether run forceload add 0 0",
                "execute in minecraft:the_nether run fill -3 79 -3 3 84 3 minecraft:netherrack",
                "execute in minecraft:the_nether run fill -2 80 -2 2 83 2 minecraft:air",
                "execute in minecraft:the_nether run tp @s 0.5 80 0.5 0 0");
        step(60, () -> {});
        step(1, () -> WorldFears.holdForTests = false);
        darkBy(mc, "in the Nether too", 0.3F, 40, 0.3F + 2F / 5);
        step(1, () -> shot(mc, "omoritest_wf_nether.png"));
        commands(1, "execute in minecraft:overworld run tp @s 1000.5 -60 980.5 0 0", "fear @s heights overcome world",
                "execute in minecraft:the_nether run forceload remove 0 0");
    }

    /** That afraid of the dark, {@code ticks} later about {@code then}. */
    private static void darkBy(Minecraft mc, String what, float from, int ticks, float then) {
        serverCheck(10, "(" + what + ")", player -> {
            WorldFears.setForTests(player, HsFear.Kind.HEIGHTS, from);
            return true;
        });
        serverCheck(ticks, what, player -> {
            LOGGER.info("[OMORITEST] {}: {} (about {})", what, fear(player, HsFear.Kind.HEIGHTS), then);
            return Math.abs(fear(player, HsFear.Kind.HEIGHTS) - then) < 0.08F;
        });
    }

    private static void spiders(Minecraft mc) {
        section("world_fears.spiders");
        Vec3[] before = {Vec3.ZERO};
        commands(1, "time set noon", "execute in minecraft:overworld run tp @s 1000.5 -60 980.5 0 10", "summon minecraft:spider 1000.5 -60 986.5 {NoAI:1b}",
                "fear @s heights overcome world", "fear @s drowning overcome world");
        step(1, () -> SmallSpider.climbsForTests = 0);
        serverUntil(80, "near a spider: afraid of them", player -> fear(player, HsFear.Kind.SPIDERS) > 0.03F);
        float[] was = {0};
        serverCheck(1, "hurt by one, more at once", player -> {
            was[0] = fear(player, HsFear.Kind.SPIDERS);
            Mob spider = player.serverLevel().getEntities(EntityType.SPIDER, e -> true).get(0);
            player.invulnerableTime = 0;
            boolean hurt = player.hurt(player.damageSources().mobAttack(spider), 3);
            LOGGER.info("[OMORITEST] hurt {}: {} -> {}", hurt, was[0], fear(player, HsFear.Kind.SPIDERS));
            return hurt && fear(player, HsFear.Kind.SPIDERS) >= was[0] + com.omori.omorimod.fear.FearConfig.hurtAdds() - 0.01F;
        });
        serverCheck(1, "(as much by a silverfish)", player -> {
            was[0] = fear(player, HsFear.Kind.SPIDERS);
            Mob fish = EntityType.SILVERFISH.create(player.serverLevel());
            player.invulnerableTime = 0;
            return player.hurt(player.damageSources().mobAttack(fish), 3) && fear(player, HsFear.Kind.SPIDERS) >= was[0] + com.omori.omorimod.fear.FearConfig.hurtAdds() - 0.01F;
        });
        serverUntil(300, "...small ones dig out about it", player -> {
            player.setHealth(player.getMaxHealth());
            return WorldFears.small(player).size() >= 2;
        });
        step(8, () -> shot(mc, "omoritest_wf_spiders_dig.png"));
        commands(1, "kill @e[type=minecraft:spider]");
        serverCheck(2, "(the big one gone, the small ones left)", player -> {
            WorldFears.setForTests(player, HsFear.Kind.SPIDERS, 0.4F);
            return WorldFears.small(player).stream().allMatch(s -> s.omoriLevel() == 50);
        });
        float[] most = {0};
        serverUntil(500, "not beaten, more and more of them, and it more afraid", player -> {
            player.setHealth(player.getMaxHealth());
            most[0] = Math.max(most[0], fear(player, HsFear.Kind.SPIDERS));
            WorldFears.setForTests(player, HsFear.Kind.SPIDERS, Math.min(0.8F, fear(player, HsFear.Kind.SPIDERS)));
            return WorldFears.small(player).size() >= 5 && most[0] > 0.5F;
        });
        step(1, () -> shot(mc, "omoritest_wf_spiders_many.png"));
        serverCheck(1, "(all beaten)", player -> {
            LOGGER.info("[OMORITEST] {} small ones, fear {}", WorldFears.small(player).size(), fear(player, HsFear.Kind.SPIDERS));
            WorldFears.small(player).forEach(Entity::discard);
            WorldFears.setForTests(player, HsFear.Kind.SPIDERS, 0.5F);
            return true;
        });
        serverCheck(100, "all of them beaten, no more come, calm again little by little", player -> {
            LOGGER.info("[OMORITEST] {} small ones, fear {}", WorldFears.small(player).size(), fear(player, HsFear.Kind.SPIDERS));
            return WorldFears.small(player).isEmpty() && fear(player, HsFear.Kind.SPIDERS) < 0.45F;
        });
        commands(1, "tp @s 1000.5 -60 980.5 0 10", "summon minecraft:spider 1000.5 -60 986.5 {NoAI:1b}");
        serverCheck(1, "(all but at its fullest)", player -> {
            WorldFears.setForTests(player, HsFear.Kind.SPIDERS, 0.985F);
            return true;
        });
        serverUntil(60, "at its fullest, taken", WorldFears::taking);
        serverCheck(1, "(where it was)", player -> {
            before[0] = player.position();
            return true;
        });
        until(60, "...they come", () -> WorldFearClient.taken(mc.player));
        step(16, () -> shot(mc, "omoritest_wf_spiders_1.png"));
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(3, () -> shot(mc, "omoritest_wf_spiders_f5_1.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        step(8, () -> shot(mc, "omoritest_wf_spiders_2.png"));
        step(8, () -> shot(mc, "omoritest_wf_spiders_3.png"));
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(3, () -> shot(mc, "omoritest_wf_spiders_f5_2.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        checkOnceIn(FearArena.LEVEL, 60, "spiders: in the fear's fight", () -> true);
        step(1, () -> shot(mc, "omoritest_wf_spiders_arena.png"));
        commands(1, "execute in minecraft:overworld run kill @e[type=minecraft:spider]");
        // Beaten by it: WHITE SPACE; out of there, where it was before, still afraid of them.
        serverCheck(1, "(lost: to WHITE SPACE)", player -> {
            WhiteSpace.skipNextArrival(player);
            WhiteSpace.send(player);
            return WhiteSpace.isIn(player.level());
        });
        serverCheck(60, "(and out of it)", player -> {
            WhiteSpace.leave(player);
            return true;
        });
        serverCheck(60, "lost: back where it was, still afraid of them", player -> {
            LOGGER.info("[OMORITEST] back at {}, fear {}", player.position(), fear(player, HsFear.Kind.SPIDERS));
            return player.level().dimension() == Level.OVERWORLD && player.position().distanceTo(before[0]) < 3
                    && !Headspace.overcomeElsewhere(player, HsFear.Kind.SPIDERS);
        });
        serverCheck(1, "(that while over)", player -> {
            WorldFears.forgive(player);
            return SpiderNest.allOn(player).isEmpty();
        });
        commands(1, "execute at @s run summon minecraft:spider ~ ~ ~5 {NoAI:1b}");
        serverUntil(80, "...then afraid again", player -> fear(player, HsFear.Kind.SPIDERS) > 0.03F);
        commands(1, "gamemode creative");
        serverCheck(20, "not in creative", player -> fear(player, HsFear.Kind.SPIDERS) == 0);
        step(20, () -> check("...nothing of it left on the screen", WorldFearClient.fear() < 0.05F));
        step(1, () -> SmallSpider.climbsForTests = -1);
    }

    /**
     * Beaten by each fear for real (blows it cannot take, the whole defeat), its fear dying while OMORI falls: still
     * afraid of it.
     */
    private static void lost(Minecraft mc) {
        section("world_fears.lost");
        for (HsFear.Kind kind : HsFear.Kind.values()) {
            String id = kind.name().toLowerCase(java.util.Locale.ROOT);
            FearArena.Arena arena = FearArena.Arena.of(kind);
            commands(1, "gamemode survival", "execute in minecraft:overworld run tp @s 1000.5 -60 980.5 0 0");
            serverCheck(20, id + ": (afraid of it, taken by it)", player -> {
                Headspace.setOvercomeElsewhere(player, kind, false);
                player.setHealth(player.getMaxHealth());
                player.server.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(1000.5, -60, 980.5, 1000.5, -60, 980.5).inflate(8)).forEach(Entity::discard);
                // (Kept loaded: looked into after its items came, maybe long after nobody is near it.)
                player.server.overworld().setChunkForced(1000 >> 4, 980 >> 4, true);
                player.getInventory().add(new ItemStack(Items.DIRT, 40));
                WorldFears.takeForTests(player, kind);
                return true;
            });
            checkOnceIn(FearArena.LEVEL, 300, id + ": in its fight", () -> true);
            serverCheck(1, id + ": (down where its fear shows itself)", player -> {
                Vec3 at = arena.fearAt();
                if (kind == HsFear.Kind.HEIGHTS) player.teleportTo(at.x, at.y + 0.2, at.z + 7);
                if (kind == HsFear.Kind.SPIDERS) player.teleportTo(at.x, at.y + 0.2, at.z + 8);
                return true;
            });
            step(150, () -> {});
            // (Blows till the defeat takes it: it gets through the first one with its last HEART.)
            serverUntil(400, id + ": falling", player -> {
                if (!FearArena.isIn(player.level()) || com.omori.omorimod.battle.OmoriDefeat.active(player)) {
                    return true;
                }
                player.invulnerableTime = 0;
                player.hurt(player.damageSources().generic(), 100000);
                return false;
            });
            serverCheck(1, id + ": (its fear dying as OMORI falls)", player -> {
                if (FearArena.isIn(player.level())) {
                    var dying = fears(player, arena);
                    LOGGER.info("[OMORITEST] ran {}: defeated {}, its fear killed meanwhile: {}", id,
                            com.omori.omorimod.battle.OmoriDefeat.active(player), dying.size());
                    dying.forEach(f -> {
                        f.setInvulnerable(false);
                        f.kill();
                    });
                }
                return true;
            });
            serverUntil(400, id + ": lost, in WHITE SPACE", player -> com.omori.omorimod.whitespace.WhiteSpace.isIn(player.level())
                    && !com.omori.omorimod.battle.OmoriDefeat.active(player));
            serverCheck(100, id + ": what it lost fell out of a door where it was taken from, never to be cleaned up", player -> {
                var lost = player.server.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(1000.5, -60, 980.5, 1000.5, -60, 980.5).inflate(8, 8, 8));
                LOGGER.info("[OMORITEST] ran {}: lying there {}", id, lost.stream().map(e -> e.getItem() + " kept " + PassiveCleanup.kept(e)).toList());
                boolean all = !lost.isEmpty() && lost.stream().allMatch(PassiveCleanup::kept)
                        && player.serverLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(32)).isEmpty();
                lost.forEach(Entity::discard);
                player.server.overworld().setChunkForced(1000 >> 4, 980 >> 4, false);
                return all;
            });
            serverCheck(20, id + ": (out of it)", player -> {
                com.omori.omorimod.whitespace.WhiteSpace.leave(player);
                return true;
            });
            serverCheck(80, id + ": losing is not beating it: still afraid of it", player ->
                    !Headspace.overcomeElsewhere(player, kind) && player.level().dimension() == Level.OVERWORLD);
        }
        spidersBeaten(mc);
        doorSpits(mc);
        // No truce after losing: afraid again at once.
        commands(1, "execute at @s run summon minecraft:spider ~ ~ ~5 {NoAI:1b}");
        serverUntil(80, "...and afraid again straight away", player -> fear(player, HsFear.Kind.SPIDERS) > 0.03F);
        commands(1, "kill @e[type=minecraft:spider]", "gamemode creative");
        step(20, () -> {});
    }


    private static void spidersBeaten(Minecraft mc) {
        commands(1, "gamemode survival", "execute in minecraft:overworld run tp @s 1000.5 -60 980.5 0 0", "kill @e[type=!player]");
        serverCheck(20, "(into the fear of spiders)", player -> {
            Headspace.setOvercomeElsewhere(player, HsFear.Kind.SPIDERS, false);
            FearArena.enter(player, FearArena.Arena.SPIDERS);
            return true;
        });
        fight(mc, FearArena.Arena.SPIDERS);
        comesOut(mc, "spiders", false);
        serverCheck(1, "(afraid of them again)", player -> {
            Headspace.setOvercomeElsewhere(player, HsFear.Kind.SPIDERS, false);
            return true;
        });
    }

    /**
     * Beaten: back out of a black door lying over where it was taken from, held in it, falling, breaking its fall
     * (in water: splashing down), unhurt.
     */
    private static void comesOut(Minecraft mc, String id, boolean water) {
        float[] health = {0};
        until(500, id + ": out of the black door", () -> mc.player != null && FearExitClient.outForTests(mc.player) == 0);
        serverCheck(1, id + ": (as it was)", player -> {
            health[0] = player.getHealth();
            return true;
        });
        // (Drowning: as it sees it itself. The others: from beside it.)
        boolean own = water;
        step(20, () -> {
            if (!own) {
                cameraAt(sideOf(mc.player, 3.4, -0.6, 1.2), mc.player.position());
            }
        });
        step(8, () -> shot(mc, "omoritest_exit_" + id + "_door.png"));
        until(60, id + ": ...coming out of it", () -> FearExitClient.outForTests(mc.player) != 0);
        step(8, () -> shot(mc, "omoritest_exit_" + id + "_half.png"));
        step(3, () -> shot(mc, "omoritest_exit_" + id + "_falling.png"));
        if (!water) {
            until(60, id + ": ...breaking its fall", () -> FearExitClient.outForTests(mc.player) == 2);
            // (Level with the ground, from its two sides and before it: nothing of it under the floor.)
            step(1, () -> cameraAt(sideOf(mc.player, 2.4, 0.3, 0.6), mc.player.position().add(0, 0.6, 0)));
            step(5, () -> {
                shot(mc, "omoritest_exit_" + id + "_landed.png");
                cameraAt(sideOf(mc.player, -2.4, 0.3, 0.6), mc.player.position().add(0, 0.6, 0));
            });
            step(3, () -> {
                shot(mc, "omoritest_exit_" + id + "_landed_left.png");
                cameraAt(sideOf(mc.player, 0.6, 2.4, 0.9), mc.player.position().add(0, 0.6, 0));
            });
            step(3, () -> shot(mc, "omoritest_exit_" + id + "_landed_front.png"));
            step(14, () -> shot(mc, "omoritest_exit_" + id + "_rising.png"));
        }
        until(100, id + ": ...and it is its own again", () -> FearExitClient.outForTests(mc.player) == -1);
        step(1, () -> cameraAt(null, null));
        serverCheck(1, id + ": the fall did it no harm", player -> player.getHealth() >= health[0] - 0.01F);
    }

    /** The door as it spits out what a defeat takes, seen (nobody there to see it as it is lost in a fight). */
    private static void doorSpits(Minecraft mc) {
        commands(1, "gamemode survival", "execute in minecraft:overworld run tp @s 1000.5 -60 980.5 0 0", "kill @e[type=!player]", "clear @s", "give @s minecraft:dirt 64",
                "give @s minecraft:bread 64", "give @s minecraft:apple 64");
        serverCheck(30, "(what a defeat takes, out of the door over it)", player -> {
            var losses = OmoriDefeat.takeLosses(player);
            BlackDoorSpit.spit(player.server, new ReturnPoint(Level.OVERWORLD, 1000.5, -60, 982.5, 0, 0), losses, true);
            return !losses.nothing();
        });
        step(1, () -> cameraAt(new Vec3(1005, -58.6, 984.5), new Vec3(1000.5, -57.5, 982.5)));
        step(40, () -> shot(mc, "omoritest_exit_spit0.png"));
        step(8, () -> shot(mc, "omoritest_exit_spit1.png"));
        step(60, () -> shot(mc, "omoritest_exit_spit2.png"));
        step(1, () -> cameraAt(null, null));
        // (Two piles of one thing lying together, one of them kept: the pile they become is.)
        commands(1, "kill @e[type=item]", "gamemode creative");
        serverCheck(5, "(two piles lying together)", player -> {
            ServerLevel level = player.serverLevel();
            ItemEntity one = new ItemEntity(level, 1000.5, -59.5, 988.5, new ItemStack(Items.STICK, 40), 0, 0, 0);
            ItemEntity other = new ItemEntity(level, 1000.6, -59.5, 988.5, new ItemStack(Items.STICK, 2), 0, 0, 0);
            PassiveCleanup.keep(other);
            level.addFreshEntity(one);
            level.addFreshEntity(other);
            return true;
        });
        serverCheck(80, "merged, the pile is still never cleaned up", player -> {
            var piles = player.serverLevel().getEntitiesOfClass(ItemEntity.class, new AABB(1000.5, -60, 988.5, 1000.5, -60, 988.5).inflate(3));
            return piles.size() == 1 && piles.get(0).getItem().getCount() == 42 && PassiveCleanup.kept(piles.get(0));
        });
        commands(1, "kill @e[type=item]", "gamemode survival");
    }

    /** As the others see it: another OMORI taken, covered in dark, gone in dark particles. */
    private static void seen(Minecraft mc, HsFear.Kind kind) {
        section("world_fears.seen");
        boolean water = kind == HsFear.Kind.DROWNING;
        Vec3 there = water ? new Vec3(1009.5, -51, 1010.5) : new Vec3(1000.5, -60, 984.5);
        String id = kind.name().toLowerCase(java.util.Locale.ROOT);
        commands(1, "gamemode creative", "time set noon", "kill @e[type=!player]", "fill 996 -60 1000 1016 -46 1016 minecraft:stone",
                "fill 1000 -58 1002 1014 -46 1014 minecraft:water", water ? "tp @s 1001.5 -53.5 1006.5 -65 5" : "tp @s 1000.5 -60 980.5 0 5");
        ServerPlayer[] other = {null};
        serverCheck(20, id + ": (another OMORI)", player -> {
            other[0] = com.omori.omorimod.testplayer.TestPlayers.put(player.serverLevel(), there, 180, 1024, true);
            com.omori.omorimod.classes.ClassUtil.setIdentifierAndSync(other[0], com.omori.omorimod.classes.OmoriClassRules.OMORI);
            return com.omori.omorimod.juice.JuiceUtil.isOmori(other[0]);
        });
        serverCheck(10, id + ": (taken)", player -> {
            WorldFears.takeForTests(other[0], kind);
            return WorldFears.taking(other[0]);
        });
        until(60, id + ": seen by the others, what takes it", () -> WorldFearClient.taken(mc.level.getEntity(other[0].getId())));
        step(water ? 26 : 8, () -> shot(mc, "omoritest_wf_seen_" + id + "0.png"));
        for (float covered : new float[]{0.4F, 0.8F, 1}) {
            until(120, id + ": covered in dark " + covered, () -> mc.level.getEntity(other[0].getId()) != null
                    && WorldFearClient.covered(mc.level.getEntity(other[0].getId())) >= covered);
            step(1, () -> shot(mc, "omoritest_wf_seen_" + id + (covered < 0.5F ? 1 : covered < 0.9F ? 2 : 3) + ".png"));
        }
        until(60, id + ": gone", () -> mc.level.getEntity(other[0].getId()) == null);
        step(2, () -> shot(mc, "omoritest_wf_seen_" + id + "4.png"));
        step(8, () -> shot(mc, "omoritest_wf_seen_" + id + "5.png"));
        serverCheck(1, id + ": it is in its fight", player -> {
            boolean there2 = FearArena.isIn(other[0].level());
            com.omori.omorimod.testplayer.TestPlayers.removeAll();
            return there2;
        });
    }

    private WorldFearTests() {
    }
}
