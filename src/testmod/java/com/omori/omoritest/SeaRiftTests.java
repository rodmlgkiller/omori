package com.omori.omoritest;

import com.omori.omorimod.client.RemoteExecutorScreen;
import com.omori.omorimod.client.RiftClient;
import com.omori.omorimod.deepwell.DeepWellBlocks;
import com.omori.omorimod.glitch.GlitchKind;
import com.omori.omorimod.glitch.GlitchMob;
import com.omori.omorimod.glitch.GlitchSwimmer;
import com.omori.omorimod.headspace.ForestSegments;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.pocket.PocketUtil;
import com.omori.omorimod.rift.GlitchRift;
import com.omori.omorimod.rift.GlitchRifts;
import com.omori.omorimod.rift.SeaFloor;
import com.omori.omorimod.rift.SeaWater;
import com.omori.omorimod.tvgirl.Firewall;
import com.omori.omorimod.tvgirl.RemoteExecutor;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.omori.omoritest.OmoriTestMod.*;

/**
 * The test mod's sections (OmoriTestMod) of the user's request of 2026-12-17: GLITCH RIFTS only near an OMORI, the REMOTE
 * EXECUTOR's Firewall against them, the sea's rifts sunk into the ground and their own water.
 */
final class SeaRiftTests {

    private static final String OVER = "execute in minecraft:overworld run ";
    /** The hill they are dug in: its top's block's y, its middle. */
    private static final int TOP = -45, X = 1000, Z = 1000;

    private static int riftId = -1;
    private static final Vec3[] MID = {Vec3.ZERO};
    private static final Map<Long, BlockState> BEFORE = new HashMap<>();

    private SeaRiftTests() {
    }

    private static GlitchRift rift(ServerPlayer player) {
        return GlitchRifts.byId(player.server, riftId);
    }

    /** A hill of stone under earth and grass, room for a sea in it; a ridge, a dip, a cave through it. */
    private static void hill() {
        // (So long in deep water brings SOMETHING IN THE WATER on, and it takes one off: another test's.)
        step(1, () -> com.omori.omorimod.fear.WorldFears.holdForTests = true);
        commands(1, "gamerule randomTickSpeed 0", "gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "difficulty normal", "class @s omori", "gamemode creative",
                "effect clear @s", "time set noon", "weather clear", "vastforest unlock all", "mari reset", "rift clear", OVER + "tp @s 1000.5 -30 1000.5 0 20");
        step(60, () -> {
        });
        for (int y = -60; y <= -46; y += 3) {
            commands(6, OVER + "fill 950 " + y + " 950 1049 " + (y + 2) + " 1049 " + (y < -48 ? "stone" : "dirt"));
        }
        commands(6, OVER + "fill 950 -45 950 1049 -45 1049 grass_block", OVER + "fill 950 -44 950 1049 -42 1049 air", OVER + "fill 950 -41 950 1049 -39 1049 air",
                // (A ridge two blocks over it, a dip one under, a cave right through.)
                OVER + "fill 950 -44 1022 1049 -43 1026 grass_block", OVER + "fill 950 -45 1010 1049 -45 1011 air",
                OVER + "fill 950 -52 1014 1049 -49 1017 air", OVER + "fill 998 -52 950 1001 -50 1049 air");
        commands(10, "kill @e[type=!player,distance=..90]", "gamemode survival", "effect give @s minecraft:resistance 900 4 true",
                OVER + "tp @s 1000.5 -44 1000.5 0 25");
    }

    static void sectionsFirewall(Minecraft mc) {
        section("rift_firewall");
        hill();
        serverCheck(1, "rifts come near an OMORI in survival", GlitchRifts::comeTo);
        commands(1, "class @s none");
        serverCheck(2, "...not near anyone else", player -> {
            GlitchRifts.nextForTests(player, player.serverLevel().getGameTime());
            return !GlitchRifts.comeTo(player);
        });
        serverCheck(45, "a player of no OMORI's class, one due: none comes", player -> GlitchRifts.rifts(player.server).isEmpty());
        commands(1, "class @s omori");
        serverCheck(2, "(the same player OMORI, its REMOTE EXECUTOR not talked through yet: no Firewall)", player -> {
            GlitchRifts.nextForTests(player, player.serverLevel().getGameTime() + 100000);
            if (PocketUtil.get(player).count(PocketItem.REMOTE_EXECUTOR) == 0) PocketUtil.add(player, PocketItem.REMOTE_EXECUTOR, 1);
            RemoteExecutor.set(player, RemoteExecutor.data(player).withTalked(false).withFirewall(false).withCleanup(false));
            return !Firewall.has(player);
        });
        commands(1, "followup stage none");
        serverCheck(2, "talked through: the Firewall there, off", player -> {
            RemoteExecutor.set(player, RemoteExecutor.data(player).withTalked(true));
            return Firewall.has(player) && !Firewall.on(player);
        });
        step(10, () -> mc.setScreen(new RemoteExecutorScreen()));
        step(5, () -> screenshot("omoritest_firewall_off.png"));
        step(1, () -> {
            int[] at = RemoteExecutorScreen.firewallForTests();
            check("...its row in her menu of hacks clicked", mc.screen instanceof RemoteExecutorScreen s && s.mouseClicked(at[0], at[1], 0));
        });
        serverUntil(40, "...turned on, at no cost", Firewall::on);
        step(5, () -> screenshot("omoritest_firewall_on.png"));
        step(1, () -> mc.setScreen(null));
        serverCheck(1, "(one due now)", player -> {
            GlitchRifts.nextForTests(player, player.serverLevel().getGameTime());
            return !GlitchRifts.comeTo(player);
        });
        serverCheck(60, "its Firewall on: none comes", player -> GlitchRifts.rifts(player.server).isEmpty());
        commands(1, "followup stage unlocked");
        step(10, () -> mc.setScreen(new RemoteExecutorScreen()));
        step(5, () -> screenshot("omoritest_firewall_and_cleanup.png"));
        step(1, () -> {
            int[] at = RemoteExecutorScreen.firewallForTests();
            check("...clicked again", mc.screen instanceof RemoteExecutorScreen s && s.mouseClicked(at[0], at[1], 0));
        });
        serverUntil(40, "...turned off", player -> Firewall.has(player) && !Firewall.on(player));
        step(1, () -> mc.setScreen(null));
        serverCheck(1, "(one due now)", player -> {
            GlitchRifts.nextForTests(player, player.serverLevel().getGameTime());
            return true;
        });
        serverUntil(400, "its Firewall off: one comes", player -> {
            GlitchRifts.nextForTests(player, GlitchRifts.rifts(player.server).isEmpty() ? player.serverLevel().getGameTime() : player.serverLevel().getGameTime() + 100000);
            return !GlitchRifts.rifts(player.server).isEmpty();
        });
        commands(2, "rift clear");
    }

    private static void view(String name, double dx, double dy, double dz, double tx, double ty, double tz) {
        step(1, () -> cameraAt(MID[0].add(dx, dy, dz), MID[0].add(tx, ty, tz)));
        step(16, () -> screenshot("omoritest_sea_rift_" + name + ".png"));
    }

    private static int count(ServerLevel level, GlitchRift r, int round, java.util.function.BiPredicate<BlockPos, BlockState> which) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(r.originX - round, level.getMinBuildHeight(), r.originZ - round,
                r.originX + 2 * r.w + round, r.floorY + 16, r.originZ + 2 * r.h + round)) {
            if (which.test(p, level.getBlockState(p))) n++;
        }
        return n;
    }

    static void sectionsSeaRift(Minecraft mc) {
        section("sea_rift");
        hill();
        serverCheck(1, "the sea's rifts come once the beach is there: the highest, of the DEEP WELL's levels", player -> {
            com.omori.omorimod.glitch.GlitchConfig.RIFT_MELON_CHANCE.set(1.0);
            GlitchRifts.nextForTests(player, player.serverLevel().getGameTime() + 100000);
            var open = GlitchRifts.unlocked(player.server);
            return open.get(open.size() - 1).segment() == ForestSegments.Segment.BEACH && com.omori.omorimod.glitch.GlitchSpawner.mostLevelOfRift(90) == 31;
        });
        serverUntil(60, "one in front of OMORI: outlined, nothing dug yet", player -> {
            GlitchRift r = GlitchRifts.openNear(player, ForestSegments.Segment.BEACH, true);
            if (r == null) return false;
            riftId = r.id;
            MID[0] = new Vec3(r.centreX(), r.floorY + 1, r.centreZ());
            BEFORE.clear();
            count(player.serverLevel(), r, 12, (p, s) -> BEFORE.put(p.asLong(), s) != null);
            LOGGER.info("[OMORITEST] sea rift #{}: {}x{} tiles, {} of them, at {} {} {}, the ground up to {}", r.id, r.w, r.h, r.size(), r.originX, r.floorY, r.originZ, r.top);
            player.connection.teleport(player.getX(), player.getY(), player.getZ(),
                    (float) Math.toDegrees(Math.atan2(-(r.centreX() - player.getX()), r.centreZ() - player.getZ())), 25);
            return r.isSea() && r.phase == GlitchRift.Phase.MARKED && r.taken() == 0;
        });
        step(30, () -> screenshot("omoritest_sea_rift_marked.png"));
        serverUntil(30, "torn in", player -> rift(player).phase == GlitchRift.Phase.OPEN);
        step(30, () -> screenshot("omoritest_sea_rift_open.png"));
        serverCheck(40, "sunk into the ground: full of its own water to the ground's level, on sand and rock, none of it run out", player -> {
            GlitchRift r = rift(player);
            ServerLevel level = player.serverLevel();
            SeaFloor floor = r.seaFloor(level);
            int columns = 0, full = 0, floored = 0, deepest = 0, water = 0, sandy = 0;
            for (int j = 0; j < floor.h; j++) {
                for (int i = 0; i < floor.w; i++) {
                    int deep = floor.depth(i, j);
                    if (deep == 0) continue;
                    columns++;
                    deepest = Math.max(deepest, deep);
                    boolean all = true;
                    for (int y = r.floorY - deep + 1; y <= r.floorY; y++) {
                        BlockState s = level.getBlockState(new BlockPos(r.originX + i, y, r.originZ + j));
                        boolean is = s.is(SeaWater.BLOCK.get()) && s.getFluidState().isSource();
                        if (is) water++;
                        all &= is || s.getBlock() instanceof com.omori.omorimod.melon.WatermelonBlock;
                    }
                    if (all) full++;
                    BlockState under = level.getBlockState(new BlockPos(r.originX + i, r.floorY - deep, r.originZ + j));
                    if (under.is(DeepWellBlocks.SAND.get()) || under.is(DeepWellBlocks.ROCK.get())) floored++;
                    if (under.is(DeepWellBlocks.SAND.get())) sandy++;
                }
            }
            int anywhere = count(level, r, 12, (p, s) -> SeaWater.is(s.getFluidState()));
            int melons = count(level, r, 0, (p, s) -> s.getBlock() instanceof com.omori.omorimod.melon.WatermelonBlock);
            LOGGER.info("[OMORITEST] sea rift: {} columns, {} full, {} floored ({} with sand), the deepest {}, {} blocks of water, {} of it anywhere, {} melons, {} blocks taken",
                    columns, full, floored, sandy, deepest, water, anywhere, melons, r.taken());
            return columns > 150 && full == columns && floored == columns && deepest >= 9 && anywhere == water && melons == 1;
        });
        step(1, () -> {
            LOGGER.info("[OMORITEST] sea rift: {} of its things drawn", RiftClient.thingsDrawn);
            check("the DEEP WELL's things drawn on its floor", RiftClient.thingsDrawn > 10);
            mc.options.hideGui = true;
        });
        view("above", 0, 24, 17, 0, -2, 0);
        view("shore", 0, 4, 19, 0, -3, 0);
        view("down", 0.5, 13, 0.5, 0, 0, 0);
        view("near", 5, 2.6, 8, 0, -3, 0);
        view("under", 0, -3, 7, 0, -7, -4);
        view("under_up", 0, -8, 5, 0, 0, -5);
        step(1, () -> cameraAt(null, null));
        commands(1, "time set midnight");
        view("night", 0, 8, 17, 0, -2, 0);
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        commands(1, "time set noon");

        // Its water: Minecraft's in everything.
        serverCheck(1, "(OMORI into its middle)", player -> {
            player.teleportTo(player.serverLevel(), MID[0].x, MID[0].y - 5, MID[0].z, 0, 0);
            player.removeAllEffects();
            player.setAirSupply(player.getMaxAirSupply());
            return true;
        });
        step(5, () -> {
            mc.options.keySprint.setDown(true);
            mc.options.keyUp.setDown(true);
        });
        step(14, () -> check("swum in, as in water", mc.player.isUnderWater() && mc.player.isSwimming() && mc.player.getPose() == Pose.SWIMMING));
        step(1, () -> screenshot("omoritest_sea_rift_swimming.png"));
        step(1, () -> {
            mc.options.keySprint.setDown(false);
            mc.options.keyUp.setDown(false);
        });
        // (OMORI itself never loses breath in water: effect/Breath.)
        commands(1, "class @s none");
        serverCheck(10, "...breath lost in it, its type water's", player -> player.isInWater() && player.getAirSupply() < player.getMaxAirSupply()
                && SeaWater.SOURCE.get().getFluidType() == net.neoforged.neoforge.common.NeoForgeMod.WATER_TYPE.value()
                && SeaWater.SOURCE.get().is(net.minecraft.tags.FluidTags.WATER));
        commands(1, "class @s omori", "effect give @s minecraft:resistance 900 4 true", "effect give @s minecraft:water_breathing 900 0 true", OVER + "tp @s 1000.5 -44 1000.5");
        Entity[] put = new Entity[3];
        serverCheck(1, "(a boat, a cod, a burning zombie on it; lava by it; a bucket and a bottle of it)", player -> {
            ServerLevel level = player.serverLevel();
            EntityType<?>[] types = {EntityType.BOAT, EntityType.COD, EntityType.PIG};
            for (int k = 0; k < 3; k++) {
                put[k] = types[k].create(level);
                put[k].moveTo(MID[0].x + 2 * k - 2, MID[0].y - (k == 1 ? 3 : -0.3), MID[0].z + 1, 0, 0);
                level.addFreshEntity(put[k]);
            }
            put[2].igniteForSeconds(60);
            BlockPos top = BlockPos.containing(MID[0].x, MID[0].y - 1, MID[0].z - 3);
            ItemStack bucket = SeaWater.BLOCK.get().pickupBlock(null, level, top, level.getBlockState(top));
            level.setBlockAndUpdate(top.offset(3, 0, 0), Blocks.LAVA.defaultBlockState());
            LOGGER.info("[OMORITEST] sea rift: taken in a bucket: {}; there now {}", bucket, level.getBlockState(top));
            return bucket.is(Items.WATER_BUCKET);
        });
        serverCheck(60, "...the boat floats, the cod lives, the fire is out, the lava is obsidian, the block taken is full again", player -> {
            ServerLevel level = player.serverLevel();
            BlockPos top = BlockPos.containing(MID[0].x, MID[0].y - 1, MID[0].z - 3);
            LOGGER.info("[OMORITEST] sea rift: boat at {} over it, cod {} air {}, pig on fire {}, lava now {}, the block taken {}", put[0].getY() - MID[0].y, put[1].isAlive(),
                    put[1].getAirSupply(), put[2].isOnFire(), level.getBlockState(top.offset(3, 0, 0)), level.getBlockState(top));
            return put[0].getY() > MID[0].y - 0.7 && put[0].getY() < MID[0].y + 0.2 && put[1].isAlive() && put[1].getAirSupply() == put[1].getMaxAirSupply()
                    && !put[2].isOnFire() && level.getBlockState(top.offset(3, 0, 0)).is(Blocks.OBSIDIAN) && SeaWater.is(level.getFluidState(top)) && level.getFluidState(top).isSource();
        });
        step(1, () -> mc.options.hideGui = true);
        view("things_in_it", 3, 3, 8, 0, -1, 0);
        step(1, () -> cameraAt(null, null));
        serverCheck(1, "(a boat and a cod gone; the pig stays in it)", player -> {
            put[0].discard();
            put[1].discard();
            return true;
        });

        // Its glitches: the DEEP WELL's, its fish never out of its water.
        Set<GlitchKind> sea = Set.of(GlitchKind.MUSSEL, GlitchKind.SHARK_FIN, GlitchKind.FISH_BUNNY, GlitchKind.REVERSE_MERMAID, GlitchKind.SNALEY);
        serverUntil(GlitchRifts.SPAWN_EVERY + 60, "its glitches come out in it: the DEEP WELL's, of their levels", player -> {
            List<GlitchMob> all = GlitchRifts.glitches(player.serverLevel(), rift(player));
            return !all.isEmpty() && all.stream().allMatch(g -> sea.contains(g.kind()) && g.isInWater());
        });
        serverCheck(1, "(seven more of them)", player -> {
            int n = 0;
            for (int k = 0; k < 40 && n < 7; k++) {
                if (GlitchRifts.spawn(player.serverLevel(), rift(player), player.getRandom()) != null) n++;
            }
            player.teleportTo(player.serverLevel(), MID[0].x, MID[0].y - 1, MID[0].z, 0, 30);
            return n == 7;
        });
        int[] hurt = {0}, out = {0}, asked = {0};
        for (int k = 0; k < 12; k++) {
            boolean ashore = k >= 6;
            serverCheck(20, "(among them" + (ashore ? ", from the shore)" : ")"), player -> {
                GlitchRift r = rift(player);
                for (GlitchMob g : GlitchRifts.glitches(player.serverLevel(), r)) {
                    if (g instanceof GlitchSwimmer) {
                        asked[0]++;
                        if (!g.isInWater()) out[0]++;
                    }
                    if (ashore) g.setTarget(player);
                }
                if (player.getLastHurtByMob() instanceof GlitchMob) hurt[0]++;
                if (ashore) player.teleportTo(1000.5, -44, 1000.5);
                return true;
            });
        }
        serverCheck(1, "they went for OMORI in it; its fish stayed in its water", player -> {
            LOGGER.info("[OMORITEST] sea rift: hurt by one in {} of 12 looks, its fish out of its water {} of {}; now {}", hurt[0], out[0], asked[0],
                    GlitchRifts.glitches(player.serverLevel(), rift(player)).stream().map(g -> g.kind() + (g.isInWater() ? "" : " out")).toList());
            return hurt[0] > 0 && asked[0] > 0 && out[0] * 20 <= asked[0];
        });
        view("glitches", 4, 3.5, 12, 0, -3, 0);
        view("glitches_under", 0, -3, 8, 0, -5, 0);
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });

        // Its edge dug away: it runs out, as water. Gone: everything as it was, not a drop of it left, whoever was in it up on the ground.
        BlockPos[] hole = {BlockPos.ZERO};
        serverCheck(1, "(its edge dug away, down the dip)", player -> {
            GlitchRift r = rift(player);
            ServerLevel level = player.serverLevel();
            SeaFloor floor = r.seaFloor(level);
            int j = floor.h / 2, i = 0;
            while (floor.depth(i, j) == 0) i++;
            // (A trench away from it, one block down.)
            hole[0] = new BlockPos(r.originX + i - 1, r.floorY, r.originZ + j);
            for (int k = 0; k < 6; k++) {
                level.setBlockAndUpdate(hole[0].west(k), Blocks.AIR.defaultBlockState());
                BEFORE.put(hole[0].west(k).asLong(), Blocks.AIR.defaultBlockState());
            }
            return true;
        });
        serverUntil(80, "...it runs out along it, as water does", player -> SeaWater.is(player.serverLevel().getFluidState(hole[0].west(4))));
        step(1, () -> cameraAt(Vec3.atCenterOf(hole[0]).add(-3, 4, 6), Vec3.atCenterOf(hole[0]).add(0, -0.5, 0)));
        step(16, () -> screenshot("omoritest_sea_rift_run_out.png"));
        step(1, () -> cameraAt(null, null));
        serverCheck(1, "(its time up, the pig in its depth)", player -> {
            put[2].discard();
            put[2] = EntityType.PIG.create(player.serverLevel());
            put[2].moveTo(MID[0].x, MID[0].y - 6, MID[0].z, 0, 0);
            player.serverLevel().addFreshEntity(put[2]);
            rift(player).until = player.serverLevel().getGameTime();
            return put[2].isAlive();
        });
        step(12, () -> screenshot("omoritest_sea_rift_closing.png"));
        serverUntil(GlitchRifts.CLOSE_TICKS + 10, "gone", player -> rift(player) == null);
        serverCheck(20, "...every block as it was, not a drop of it left, its glitches gone, the pig up on the ground", player -> {
            ServerLevel level = player.serverLevel();
            int changed = 0, wet = 0;
            for (Map.Entry<Long, BlockState> e : BEFORE.entrySet()) {
                BlockState now = level.getBlockState(BlockPos.of(e.getKey()));
                if (SeaWater.is(now.getFluidState())) wet++;
                if (!now.equals(e.getValue()) && changed++ < 8) LOGGER.info("[OMORITEST] not as it was: {} {} -> {}", BlockPos.of(e.getKey()), e.getValue(), now);
            }
            long left = level.getEntitiesOfClass(GlitchMob.class, player.getBoundingBox().inflate(90)).size();
            LOGGER.info("[OMORITEST] sea rift gone: {} of {} blocks not as they were, {} wet, {} glitches left, pig at {} (alive {})", changed, BEFORE.size(), wet, left,
                    put[2].position(), put[2].isAlive());
            return changed == 0 && wet == 0 && left == 0 && put[2].isAlive() && put[2].getY() >= TOP && !((LivingEntity) put[2]).isInWall();
        });
        step(10, () -> screenshot("omoritest_sea_rift_after.png"));

        // Where there is hardly any ground to sink into (a superflat world): as deep as there is.
        commands(1, "kill @e[type=!player,distance=..90]", OVER + "tp @s 1200.5 -60 1200.5 0 25");
        step(60, () -> {
        });
        serverUntil(60, "in a superflat world: down to its bottom", player -> {
            GlitchRift r = GlitchRifts.openNear(player, ForestSegments.Segment.BEACH, true);
            if (r == null) return false;
            riftId = r.id;
            MID[0] = new Vec3(r.centreX(), r.floorY + 1, r.centreZ());
            return r.floorY - player.serverLevel().getMinBuildHeight() == 3;
        });
        serverCheck(GlitchRifts.MARK_TICKS + 10, "...dug, its water in it", player -> {
            GlitchRift r = rift(player);
            int water = count(player.serverLevel(), r, 4, (p, s) -> SeaWater.is(s.getFluidState()));
            LOGGER.info("[OMORITEST] sea rift in a superflat world: {} blocks of water over {} tiles", water, r.size());
            return r.phase == GlitchRift.Phase.OPEN && water > r.size() * 4 * 2;
        });
        step(1, () -> mc.options.hideGui = true);
        view("superflat", 0, 9, 17, 0, -2, 0);
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        commands(1, "rift clear", "effect clear @s", "gamerule randomTickSpeed 3");
        serverCheck(1, "(rift.melonChance as it was)", player -> {
            com.omori.omorimod.glitch.GlitchConfig.RIFT_MELON_CHANCE.set(0.25);
            com.omori.omorimod.fear.WorldFears.holdForTests = false;
            return true;
        });
    }
}
