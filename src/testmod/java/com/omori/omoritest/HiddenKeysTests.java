package com.omori.omoritest;

import com.omori.omorimod.client.SceneScreen;
import com.omori.omorimod.hangman.Hangman;
import com.omori.omorimod.hangman.HiddenKeys;
import com.omori.omorimod.hangman.KeyData;
import com.omori.omorimod.hangman.KeyEntity;
import com.omori.omorimod.headspace.DaddyLongLegs;
import com.omori.omorimod.headspace.GlitchBridge;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.MariShop;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static com.omori.omoritest.OmoriTestMod.*;
import static com.omori.omoritest.LostForestTests.vastTp;

/** The test mod's section (OmoriTestMod) of the word's last six KEYS, L C O M A K, each where the user put it (hangman/HiddenKeys; 2026-12-16). */
final class HiddenKeysTests {

    private static Vec3 found;
    private static StructureStart start;
    /** The structure's first chunk, and whether the server has put it away since (or it has come back). */
    private static volatile ChunkPos watched;
    private static volatile boolean away, back, listening;

    private HiddenKeysTests() {
    }

    private static List<KeyEntity> keys(Level level, char letter, Vec3 at, double round) {
        return level.getEntitiesOfClass(KeyEntity.class, new AABB(at, at).inflate(round), k -> k.letter() == letter);
    }

    /** The KEY nearest to the player used: its. */
    private static void taken(char letter) {
        serverCheck(1, "the KEY " + letter + " used: the player's, and there still for the others", player -> {
            List<KeyEntity> keys = keys(player.level(), letter, player.position(), 40);
            return !keys.isEmpty() && keys.get(0).interact(player, InteractionHand.MAIN_HAND).consumesAction() && Hangman.get(player).has(letter) && keys.get(0).isAlive();
        });
        step(5, () -> Minecraft.getInstance().setScreen(null));
    }

    /** Seen from a few blocks away, from a side. */
    private static void seen(String name, double dx, double dy, double dz) {
        step(1, () -> cameraAt(found.add(dx, dy, dz), found.add(0, 0.5, 0)));
        step(20, () -> screenshot("omoritest_hidden_key_" + name + ".png"));
        step(1, () -> cameraAt(null, null));
    }

    private static void frog(String name, int x) {
        commands(1, "execute in minecraft:overworld run tp @s " + x + " -60 2000 0 0");
        serverUntil(200, name + ": its place loaded", player -> player.serverLevel().dimension() == Level.OVERWORLD && player.serverLevel().areEntitiesLoaded(new ChunkPos(player.blockPosition()).toLong()));
        serverCheck(20, name + ": one killed by OMORI", player -> {
            Frog frog = EntityType.FROG.create(player.serverLevel());
            frog.moveTo(player.getX(), player.getY() + 1.2, player.getZ() + 3, 0, 0);
            frog.setNoAi(true);
            player.serverLevel().addFreshEntity(frog);
            // (OMORI misses now and then.)
            for (int i = 0; i < 50 && !frog.isDeadOrDying(); i++) {
                frog.invulnerableTime = 0;
                frog.hurt(player.damageSources().playerAttack(player), 1000);
            }
            return frog.isDeadOrDying();
        });
        step(3, () -> screenshot("omoritest_hidden_key_M_" + name + "_bits.png"));
        serverCheck(10, name + ": the KEY M there, on the ground", player -> {
            List<KeyEntity> keys = keys(player.level(), 'M', player.position(), 6);
            found = keys.isEmpty() ? player.position() : keys.get(0).position();
            return keys.size() == 1 && Math.abs(found.y + 60) < 0.01 && Math.abs(found.z - player.getZ() - 3) < 0.1;
        });
        step(20, () -> screenshot("omoritest_hidden_key_M_" + name + ".png"));
    }

    private static void watch(ChunkPos chunk) {
        watched = chunk;
        away = back = false;
        if (listening) return;
        listening = true;
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.ChunkEvent.Unload e) -> {
            if (e.getLevel() instanceof ServerLevel l && l.dimension() == Level.OVERWORLD && e.getChunk().getPos().equals(watched)) away = true;
        });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.ChunkEvent.Load e) -> {
            if (e.getLevel() instanceof ServerLevel l && l.dimension() == Level.OVERWORLD && e.getChunk().getPos().equals(watched)) {
                back = true;
                LOGGER.info("[OMORITEST] hidden keys: its chunk loaded, away {}, {} structures start in it", away, e.getChunk().getAllStarts().size());
            }
        });
    }

    /** One of those structures laid out far from all, starting in a chunk as worldgen has it; left, and come back to: its KEY. */
    private static void structure(char letter, ResourceKey<Structure> which, int x, int y) {
        commands(1, "execute in minecraft:overworld run tp @s " + x + " " + y + " 3000 0 0");
        serverUntil(400, letter + ": its place loaded", player -> {
            for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) {
                if (player.serverLevel().getChunkSource().getChunkNow((x >> 4) + dx, (3000 >> 4) + dz) == null) return false;
            }
            return true;
        });
        serverCheck(1, letter + ": " + which.location() + " laid out", player -> {
            ServerLevel level = player.serverLevel();
            Structure structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getOrThrow(which);
            var source = level.getChunkSource();
            ChunkPos chunk = new ChunkPos(x >> 4, 3000 >> 4);
            if (letter == 'L') {
                // (No ocean round here for it to choose: built as its own structure does.)
                var pieces = new net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder();
                pieces.addPiece(new net.minecraft.world.level.levelgen.structure.structures.OceanMonumentPieces.MonumentBuilding(level.getRandom(), chunk.getMinBlockX() - 29,
                        chunk.getMinBlockZ() - 29, net.minecraft.core.Direction.NORTH));
                start = new StructureStart(structure, chunk, 0, pieces.build());
            } else {
                start = structure.generate(level.registryAccess(), source.getGenerator(), source.getGenerator().getBiomeSource(), source.randomState(),
                    level.getStructureManager(), level.getSeed(), chunk, 0, level, biome -> true);
            }
            if (!start.isValid()) return false;
            BoundingBox box = start.getBoundingBox();
            ChunkPos.rangeClosed(new ChunkPos(box.minX() >> 4, box.minZ() >> 4), new ChunkPos(box.maxX() >> 4, box.maxZ() >> 4)).forEach(c ->
                    start.placeInChunk(level, level.structureManager(), source.getGenerator(), level.getRandom(),
                            new BoundingBox(c.getMinBlockX(), level.getMinBuildHeight(), c.getMinBlockZ(), c.getMaxBlockX(), level.getMaxBuildHeight(), c.getMaxBlockZ()), c));
            var at = level.getChunk(chunk.x, chunk.z);
            at.setStartForStructure(structure, start);
            at.setUnsaved(true);
            watch(chunk);
            LOGGER.info("[OMORITEST] hidden keys: {} at {}", which.location(), box);
            return true;
        });
        commands(1, "execute in minecraft:overworld run tp @s 100 -60 100 0 0");
        serverUntil(1200, letter + ": left, its chunk put away", player -> away);
        commands(1, "execute in minecraft:overworld run tp @s " + x + " " + y + " 3000 0 0");
        until(400, letter + ": its chunk back", () -> back);
        serverUntil(600, letter + ": come back to: its KEY in it, only one", player -> {
            List<KeyEntity> keys = keys(player.level(), letter, player.position(), 90);
            found = keys.isEmpty() ? new Vec3(x, y, 3000) : keys.get(0).position();
            if (keys.size() != 1) return false;
            BlockPos p = BlockPos.containing(found);
            LOGGER.info("[OMORITEST] hidden keys: {} lies at {}, {} blocks from its box's middle, on {}", letter, found,
                    Math.sqrt(p.distSqr(start.getBoundingBox().getCenter())), player.level().getBlockState(p.below()));
            return start.getBoundingBox().isInside(p);
        });
    }

    static void sectionsHiddenKeys(Minecraft mc) {
        section("hidden_keys");
        commands(1, "gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "difficulty peaceful", "class @s omori", "gamemode survival", "effect give @s minecraft:resistance 900 4 true",
                "time set noon", "vastforest unlock all", "mari reset");
        serverCheck(1, "no KEYS yet", player -> {
            Hangman.set(player, KeyData.EMPTY);
            DaddyLongLegs.resetForTests(player.server);
            MariShop.setForTests(player.server, MariShop.Stage.NONE);
            return true;
        });

        // A: on the way south of the stump, as in OMORI.
        commands(20, vastTp(HiddenKeys.a().add(0.6, 0, -6), 6, 10));
        serverUntil(400, "A: on the way south of the stump", player -> keys(player.level(), 'A', HiddenKeys.a(), 0.1).size() == 1);
        step(OmoriTestMod.seenAfter(89, 10, 24) + 60, () -> screenshot("omoritest_hidden_key_A.png"));
        serverCheck(40, "...only one, however long", player -> keys(player.level(), 'A', HiddenKeys.a(), 4).size() == 1);
        taken('A');
        step(5, () -> check("...no longer seen by it", keys(mc.level, 'A', HiddenKeys.a(), 1).stream().noneMatch(KeyEntity.clientSees)));

        // O: where the MAILBOX was.
        commands(20, vastTp(HiddenKeys.o().add(0.5, 0, 5), 175, 10));
        serverCheck(100, "O: not while the MAILBOX is there", player -> keys(player.level(), 'O', HiddenKeys.o(), 4).isEmpty());
        step(1, () -> screenshot("omoritest_hidden_key_O_mailbox.png"));
        serverCheck(1, "(the MAILBOX taken)", player -> {
            MariShop.setForTests(player.server, MariShop.Stage.OPEN);
            return true;
        });
        serverUntil(60, "O: in its place", player -> keys(player.level(), 'O', HiddenKeys.o(), 0.1).size() == 1);
        step(60, () -> screenshot("omoritest_hidden_key_O.png"));
        taken('O');

        // K: behind OMORI once DADDY LONGLEGS has said it all on the bridge.
        step(1, () -> SceneScreen.speed = 1);
        commands(20, vastTp(GlitchBridge.deck(GlitchBridge.LENGTH - 6), 180, -8));
        step(1, () -> mc.options.keyUp.setDown(true));
        serverUntil(200, "K: his words on the bridge", player -> DaddyLongLegs.BRIDGE.equals(com.omori.omorimod.headspace.ForestStory.playingForTests(player)));
        step(1, () -> mc.options.keyUp.setDown(false));
        serverCheck(1, "...no KEY yet", player -> keys(player.level(), 'K', player.position(), 40).isEmpty());
        for (int i = 0; i < 10; i++) {
            String key = "headspace.omori.daddy.bridge." + i;
            until(200, "...line " + i, () -> sceneLineIs(key));
            advance(key);
        }
        until(400, "...his scene over", () -> scene() == null);
        serverUntil(40, "K: behind OMORI, on the deck, one", player -> {
            List<KeyEntity> keys = keys(player.level(), 'K', player.position(), 40);
            if (keys.size() != 1) return false;
            found = keys.get(0).position();
            Vec3 to = found.subtract(player.position());
            LOGGER.info("[OMORITEST] hidden keys: K {} from OMORI", to);
            return to.dot(Vec3.directionFromRotation(0, player.getYRot())) < -1 && Math.abs(to.y) < 0.1;
        });
        step(5, () -> {
            mc.player.setYRot(mc.player.getYRot() + 180);
            mc.player.setXRot(15);
        });
        step(20, () -> screenshot("omoritest_hidden_key_K.png"));
        serverCheck(60, "...still one", player -> keys(player.level(), 'K', player.position(), 40).size() == 1);
        taken('K');
        serverCheck(60, "...none more behind who has it", player -> keys(player.level(), 'K', player.position(), 40).size() == 1);

        // M: where the last frog died.
        commands(1, "gamemode creative");
        frog("first", 2000);
        serverCheck(1, "M: a frog that dies of something else moves nothing", player -> {
            Frog frog = EntityType.FROG.create(player.serverLevel());
            frog.moveTo(player.getX() + 4, player.getY(), player.getZ(), 0, 0);
            player.serverLevel().addFreshEntity(frog);
            frog.hurt(player.damageSources().generic(), 1000);
            return keys(player.level(), 'M', player.position(), 8).size() == 1 && keys(player.level(), 'M', player.position(), 8).get(0).position().equals(found);
        });
        frog("near", 2010);
        serverCheck(1, "M: no longer where the first died", player -> keys(player.level(), 'M', player.position(), 40).size() == 1);
        // (Away while nobody is there to see it go: not back with its chunk.)
        commands(1, "execute in minecraft:overworld run tp @s 100 -60 100 0 0");
        serverUntil(1200, "M: the last one left, its chunk put away", player -> player.serverLevel().getChunkSource().getChunkNow(2010 >> 4, 2000 >> 4) == null);
        frog("far", 2600);
        commands(1, "execute in minecraft:overworld run tp @s 2010 -60 2000 0 0");
        serverUntil(200, "(back there)", player -> player.serverLevel().areEntitiesLoaded(new ChunkPos(player.blockPosition()).toLong()));
        serverCheck(60, "M: not where the one before died, either", player -> keys(player.level(), 'M', player.position(), 40).isEmpty());
        commands(1, "execute in minecraft:overworld run tp @s 2600 -60 2000 0 0");
        serverUntil(400, "M: where the last one died, still", player -> keys(player.level(), 'M', player.position(), 8).size() == 1);
        taken('M');

        // L and C: in their structures.
        commands(1, "gamemode spectator", "effect give @s minecraft:night_vision 900 0 true");
        structure('L', BuiltinStructures.OCEAN_MONUMENT, 4000, 50);
        commands(40, "execute in minecraft:overworld run tp @s 4000 80 3040 180 40");
        step(60, () -> screenshot("omoritest_hidden_key_L_outside.png"));
        step(1, () -> cameraAt(null, null));
        seen("L_1", 2.5, 1.2, 0);
        seen("L_2", 0, 1.2, 2.5);
        seen("L_3", -2.5, 1.2, 0);
        seen("L_4", 0, 1.2, -2.5);
        structure('C', BuiltinStructures.PILLAGER_OUTPOST, 5000, -40);
        commands(40, "execute in minecraft:overworld run tp @s 5008 -36 3034 180 10");
        step(60, () -> screenshot("omoritest_hidden_key_C_outside.png"));
        seen("C_1", 2.5, 1.2, 0);
        seen("C_2", 0, 1.2, 2.5);
        seen("C_3", -2.5, 1.2, 0);
        seen("C_4", 0, 1.2, -2.5);
        commands(1, "gamemode creative", "effect clear @s", "gamerule sendCommandFeedback true");
        serverCheck(1, "(as it was)", player -> {
            Hangman.set(player, KeyData.EMPTY);
            return true;
        });
    }
}
