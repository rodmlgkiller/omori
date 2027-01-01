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
import static com.omori.omoritest.TvGirlTests.*;
import static com.omori.omoritest.CoreTests.*;

/**
 * Dev-only scenario for the testClient run: once in the world it sets up an omori player, checks the server-side
 * rules, fights two husks, takes screenshots of the HUD (run-test/screenshots) and quits.
 * Results are logged with the [OMORITEST] prefix.
 */
@Mod(value = "omoritest", dist = Dist.CLIENT)
public final class OmoriTestMod {

    static final Logger LOGGER = LogUtils.getLogger();
    static final ResourceLocation DEFENSE = ResourceLocation.fromNamespaceAndPath("omori", "defense");

    record Step(int waitTicks, Runnable action) {
    }

    static final List<Step> steps = new ArrayList<>();
    static int stepIndex = -1;
    static int countdown = 100; // let the world load first
    static int failures = 0;
    static float recordedHealth;
    static int recordedExp;

    public OmoriTestMod(net.neoforged.bus.api.IEventBus bus) {
        MakeBelieveGear.register(bus);
        bus.addListener((net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent event) -> event.enqueueWork(() -> ONCE_REGISTERED.reversed().forEach(Runnable::run)));
        Minecraft mc = Minecraft.getInstance();
        int startingGuiScale = mc.options.guiScale().get();
        // The test window must keep running (and the singleplayer server unpaused) when it loses focus.
        mc.options.pauseOnLostFocus = false;
        // (SOMETHING never comes for the tests of other things, out in the overworld a long while.)
        com.omori.omorimod.stalker.SomethingStalker.holdForTests = true;
        // (Nor a GLITCH RIFT in the middle of what is being tried: their enemies downed a level 5 OMORI in mari_wait_hit, and one of
        // level 30 in the follow-ups' damage, its first one on its way again each time it was in creative and back. Those trying
        // them open one, or say when the next comes.)
        com.omori.omorimod.rift.GlitchRifts.holdForTests = true;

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

        // (Its sections, each group in a class of its own: what each tries is said over it.)
        sectionsOne(mc, startingGuiScale);
        sectionsTwo(mc, startingGuiScale);
        sectionsThree(mc, startingGuiScale);
    }

    /** The camera (client side) at {@code at}, looking at {@code target}; null: back in the player's own eyes. */
    static void cameraAt(@Nullable Vec3 at, @Nullable Vec3 target) {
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
    static Vec3 sideOf(net.minecraft.world.entity.LivingEntity entity, double distance, double up, double ahead) {
        double yaw = Math.toRadians(entity.yBodyRot);
        return entity.position().add(-Math.cos(yaw) * distance - Math.sin(yaw) * ahead, up, -Math.sin(yaw) * distance + Math.cos(yaw) * ahead);
    }

    /** "Mari?" as the client has her (the nearest), or null. */
    @Nullable
    static com.omori.omorimod.headspace.MariEntity clientMari() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return null;
        return mc.level.getEntitiesOfClass(com.omori.omorimod.headspace.MariEntity.class, mc.player.getBoundingBox().inflate(48)).stream()
                .findFirst().orElse(null);
    }

    /** Whether the OMORI message box shows that line now. */
    static boolean boxSays(String key) {
        Component text = com.omori.omorimod.client.OmoriMessageBox.currentText();
        return text != null && text.getContents() instanceof TranslatableContents t && t.getKey().equals(key);
    }

    /** Whether the test client is silent now (its window minimised or in the background). */
    static boolean silent;

    /**
     * The test client heard only while its window is the one in front (minimised or behind others, it runs on unheard):
     * the listener's gain down, the sounds themselves played on as ever (what the tests check of them unchanged).
     */
    static void quietAway(ClientTickEvent.Post event) {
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
    static void skipExperimentalWarning(ScreenEvent.Init.Post event) {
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
    static void lookAround(String name) {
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
    static final java.util.Set<String> SECTIONS = java.util.Arrays.stream(System.getProperty("omoritest.sections", "").split(","))
            .map(String::trim).filter(s -> !s.isEmpty()).collect(java.util.stream.Collectors.toSet());
    static String section = "setup";

    /** The steps added from here on belong to this part of the scenario. */
    static void section(String name) {
        section = name;
    }

    /**
     * Whether the steps added now run. A part of a section ("fear_arenas.spiders") runs with its section or alone; the
     * section's own setup and end ("fear_arenas.setup", "fear_arenas.end") with any of its parts.
     */
    static boolean sectionEnabled() {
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

    private static final List<Runnable> ONCE_REGISTERED = new ArrayList<>();

    /** Sections that need things of the test mod's own to be told of (MakeBelieveGear): their steps made once those are registered, in their place among the others. */
    static void onceRegistered(Runnable sections) {
        int at = steps.size();
        ONCE_REGISTERED.add(() -> {
            List<Step> after = new ArrayList<>(steps.subList(at, steps.size()));
            steps.subList(at, steps.size()).clear();
            sections.run();
            steps.addAll(after);
        });
    }

    static void step(int waitTicks, Runnable action) {
        if (sectionEnabled()) {
            steps.add(new Step(waitTicks, action));
        }
    }

    static void commands(int waitTicks, String... commands) {
        for (String command : commands) {
            step(waitTicks, () -> command(command));
        }
    }

    /** Set by a step to be run again next tick (a check waiting for something to happen: serverUntil). */
    static boolean again;

    /**
     * Checks every tick on the server until {@code check} holds (at most {@code maxTicks} ticks): passes then, fails if
     * it never does.
     */
    /** On from a scene's line: confirmed (its typing finished, then on) until another line, or none, shows. */
    static void advance(String fromKey) {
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
    static void until(int maxTicks, String name, java.util.function.BooleanSupplier check) {
        int[] tried = {0};
        step(1, () -> {
            boolean ok = check.getAsBoolean();
            if (!ok && ++tried[0] < maxTicks) {
                again = true;
                return;
            }
            if (!ok) {
                Component line = OmoriMessageBox.currentText();
                LOGGER.info("[OMORITEST] (not so: screen {}, line {})", Minecraft.getInstance().screen instanceof SceneScreen w ? w.stateForTests()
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

    static void serverUntil(int maxTicks, String name, Predicate<ServerPlayer> check) {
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

    static void serverCheck(int waitTicks, String name, Predicate<ServerPlayer> check) {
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
    static void snackCheck(String name, PocketItem snack, String setup, float[] before, Predicate<ServerPlayer> check) {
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
    static void toysReady() {
        serverCheck(1, "(TOYS usable again)", player -> {
            for (PocketItem item : PocketItem.values()) {
                player.getCooldowns().removeCooldown(item.item());
            }
            return true;
        });
    }

    static void recordHealth(int waitTicks) {
        serverCheck(waitTicks, "record health", player -> {
            recordedHealth = player.getHealth();
            return true;
        });
    }

    /**
     * A check made once the local player has been in {@code dimension} for {@code settle} ticks (waiting up to 15 s for the
     * server to have taken it there); a failure if it never gets there.
     */
    static void checkOnceIn(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension, int settle, String name,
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
    static void check(String name, boolean ok) {
        if (!ok) {
            failures++;
        }
        LOGGER.info("[OMORITEST] {} {}", ok ? "PASS" : "FAIL", name);
    }

    /** The player uses one of WHITE SPACE's room things (as a right click on it would). */
    /** The WHITE SPACE scene on screen, or null. */
    @Nullable
    /** Leaves the world and opens it again (the test goes on once the player is back in it). */
    static void rejoin() {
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
    static boolean wayBackOnlyForOthers(ServerPlayer player) {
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
    static net.minecraft.world.entity.Marker topCamera() {
        Minecraft mc = Minecraft.getInstance();
        net.minecraft.world.entity.Marker top = new net.minecraft.world.entity.Marker(net.minecraft.world.entity.EntityType.MARKER, mc.level);
        Vec3 back = Vec3.directionFromRotation(0, mc.player.yBodyRot).scale(-0.6);
        Vec3 at = mc.player.position().add(back).add(0, 2.9, 0);
        top.moveTo(at.x, at.y, at.z, mc.player.yBodyRot, 75);
        top.setOldPosAndRot();
        return top;
    }

    /** A camera where the STAB's own is (DefeatScreen): 3 blocks in front of the local player, a little to its side. */
    static net.minecraft.world.entity.Marker frontCamera() {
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
    static net.minecraft.world.entity.Marker diagonalCamera() {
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
    static net.minecraft.world.entity.Marker sideCamera() {
        Minecraft mc = Minecraft.getInstance();
        net.minecraft.world.entity.Marker side = new net.minecraft.world.entity.Marker(net.minecraft.world.entity.EntityType.MARKER, mc.level);
        Vec3 right = Vec3.directionFromRotation(0, mc.player.yBodyRot + 90);
        Vec3 at = mc.player.position().add(right.scale(2.4)).add(0, 0.9, 0);
        side.moveTo(at.x, at.y, at.z, mc.player.yBodyRot - 90, 5);
        side.setOldPosAndRot();
        return side;
    }

    /** A glitch of a kind with that seed (a middling DUST SLIME?), turned to yaw, moving by itself or not. */
    static com.omori.omorimod.glitch.GlitchMob spawnGlitch(net.minecraft.server.level.ServerLevel level, com.omori.omorimod.glitch.GlitchKind kind,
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
    static void discardGlitches(ServerPlayer player) {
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
    static void spidersReveal(com.omori.omorimod.fear.FearArena.Arena arena) {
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
    static void spidersShield(com.omori.omorimod.fear.FearArena.Arena arena, int stage) {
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
    static void spidersClimbs(com.omori.omorimod.fear.FearArena.Arena arena) {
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
    static java.util.List<com.omori.omorimod.something.SomethingMob> fearSpiders(net.minecraft.server.level.ServerPlayer player) {
        return player.serverLevel().getEntitiesOfClass(com.omori.omorimod.something.SomethingMob.class, player.getBoundingBox().inflate(60),
                m -> m.isAlive() && m.getTags().contains(com.omori.omorimod.fear.FearArena.SPIDER_TAG));
    }

    static void heightsReveal(com.omori.omorimod.fear.FearArena.Arena arena) {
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
    static void blackHandGrab(com.omori.omorimod.fear.FearArena.Arena arena, int stage, boolean all) {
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
        if (all) {
            int[] frames = {0};
            step(0, () -> frames[0] = com.omori.omorimod.client.GrabView.drawnForTests());
            step(3, () -> {
                check("drowning: the black hand rushes at OMORI's eyes before the keys", com.omori.omorimod.client.FearStruggleScreen.open() == null
                        && com.omori.omorimod.client.GrabView.drawnForTests() > frames[0]);
                screenshot("omoritest_arena_drowning_grab_reach.png");
            });
        }
        step(11, () -> {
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
            step(3, () -> screenshot("omoritest_arena_drowning_grab_held.png"));
            serverCheck(1, "(drowning: it pulls now)", player -> {
                from[0] = player.position();
                at[0] = player.level().getGameTime();
                return true;
            });
        }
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
            step(8, () -> {
                float dark = com.omori.omorimod.client.GrabView.darkness();
                LOGGER.info("[OMORITEST] drowning: the screen {} dark at {} blocks up the water", dark, mc.player.getY() - com.omori.omorimod.fear.FearArena.wellBottom(stage));
                check("drowning: dragged down, the screen darkens with the depth", dark > 0.1F);
                screenshot("omoritest_arena_drowning_grab_dark.png");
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
        if (all) {
            step(3, () -> screenshot("omoritest_arena_drowning_grab_release.png"));
            step(14, () -> check("drowning: let go, the hand gone and the water clearing", com.omori.omorimod.client.GrabView.darkness() < 0.5F));
        }
        serverCheck(3, "drowning, stage " + stage + ": struggled free, the hand lets go", player ->
                com.omori.omorimod.fear.FearArena.grabbedTo(player) == null);
        step(1, () -> check("drowning, stage " + stage + ": nothing holds OMORI any more", !com.omori.omorimod.client.FearHands.grabbed(mc.player)
                && com.omori.omorimod.client.FearStruggleScreen.open() == null));
    }

    /** The fear of drowning's fight at {@code stage}: under its water, {@code perSecond} breath goes a second, none comes back. */
    static void breathGoing(int stage, int perSecond) {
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
    static void drowningStageOn(com.omori.omorimod.fear.FearArena.Arena arena, int phase) {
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
    static Vec3 fearSeen(com.omori.omorimod.fear.FearArena.Arena arena) {
        return arena == com.omori.omorimod.fear.FearArena.Arena.DROWNING
                ? com.omori.omorimod.fear.FearArena.inTheWaterAt(Math.max(1, com.omori.omorimod.fear.FearArena.phase(arena)), 2.5F).add(0, 3, 0)
                : arena.fearAt().add(0, 1.5, 0);
    }

    static Vec3 fearSeenFrom(com.omori.omorimod.fear.FearArena.Arena arena) {
        return switch (arena) {
            case HEIGHTS -> arena.fearAt().add(3, 3.5, 12);
            case SPIDERS -> arena.fearAt().add(4, 3, 9);
            case DROWNING -> fearSeen(arena).add(2.5, 1, -7);
        };
    }

    /** The fear in that arena (FearArena.TAG), or null. */
    static com.omori.omorimod.something.SomethingMob fearOf(net.minecraft.server.level.ServerPlayer player, com.omori.omorimod.fear.FearArena.Arena arena) {
        return player.serverLevel().getEntitiesOfClass(com.omori.omorimod.something.SomethingMob.class,
                new net.minecraft.world.phys.AABB(arena.x - 40, -64, -40, arena.x + 40, 320, 100),
                m -> m.getTags().contains(com.omori.omorimod.fear.FearArena.TAG)).stream().findFirst().orElse(null);
    }

    /**
     * What changes in an arena as its fight goes on: HEIGHTS, the landing's blocks; SPIDERS, the room's webs and its
     * lights (x100); DROWNING, the floors' blocks.
     */
    static int arenaCount(net.minecraft.server.level.ServerPlayer player, com.omori.omorimod.fear.FearArena.Arena arena) {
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
    static net.minecraft.world.entity.Marker lookCamera(Vec3 at, Vec3 target) {
        Minecraft mc = Minecraft.getInstance();
        net.minecraft.world.entity.Marker camera = new net.minecraft.world.entity.Marker(net.minecraft.world.entity.EntityType.MARKER, mc.level);
        Vec3 to = target.subtract(at);
        camera.moveTo(at.x, at.y, at.z, (float) Math.toDegrees(Math.atan2(-to.x, to.z)),
                (float) -Math.toDegrees(Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z))));
        camera.setOldPosAndRot();
        return camera;
    }

    /** From its right, low and near, looking up under its raised arms at its chest. */
    static net.minecraft.world.entity.Marker underCamera() {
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
    static String nameTag() {
        Minecraft mc = Minecraft.getInstance();
        var event = new net.neoforged.neoforge.client.event.RenderNameTagEvent(mc.player, mc.player.getDisplayName(), null,
                new com.mojang.blaze3d.vertex.PoseStack(), null, 0, 0);
        com.omori.omorimod.client.OmoriNameTags.onNameTag(event);
        return event.getContent().getString();
    }

    /** "Mari?"'s picnic's chunk kept loaded (or not): nobody there, she would be unloaded as soon as she got there. */
    static void forcePicnicChunk(ServerPlayer player, boolean forced) {
        var forest = player.server.getLevel(com.omori.omorimod.headspace.Headspace.LEVEL);
        if (forest != null) {
            var at = net.minecraft.core.BlockPos.containing(com.omori.omorimod.headspace.MariStory.picnic());
            forest.setChunkForced(at.getX() >> 4, at.getZ() >> 4, forced);
        }
    }

    static java.util.List<com.omori.omorimod.headspace.MariEntity> maris(net.minecraft.server.level.ServerPlayer player) {
        return new java.util.ArrayList<>(player.serverLevel().getEntities(com.omori.omorimod.hangman.ModEntities.MARI.get(), e -> true));
    }

    /** Every "Mari?"'s picnic in the player's dimension. */
    static java.util.List<com.omori.omorimod.headspace.PicnicEntity> picnics(net.minecraft.server.level.ServerPlayer player) {
        return new java.util.ArrayList<>(player.serverLevel().getEntities(com.omori.omorimod.hangman.ModEntities.PICNIC.get(), e -> true));
    }

    /** A place to stand 6 to 10 blocks from a picnic, outside it: ground under it, room over it. */
    static Vec3 outsidePicnic(ServerPlayer player, com.omori.omorimod.headspace.PicnicEntity p) {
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
    static boolean mariJoined(Component message) {
        return message.getContents() instanceof TranslatableContents t && t.getKey().equals("multiplayer.player.joined")
                && t.getArgs().length > 0 && String.valueOf(t.getArgs()[0]).equals("Mari");
    }

    /** A right click on the nearest "Mari?", as the player's mouse does it (through the game's own interaction). */
    static String clickMari() {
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
    static void faceMari(boolean toward) {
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
    static void faceTutorialMole(com.omori.omorimod.emotion.Emotion emotion) {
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

    static SceneScreen scene() {
        return Minecraft.getInstance().screen instanceof SceneScreen scene ? scene : null;
    }

    /** NEIGHBORHOOD's event on that tile. */
    static com.omori.omorimod.blackspace.BlackSpaceSequence.Event bs4Event(int x, int y) {
        return com.omori.omorimod.blackspace.BlackSpaceSequence.onMap(505).events().stream()
                .filter(e -> e.x() == x && e.y() == y).findFirst().orElseThrow();
    }

    /** The y a map's tile is walked at (its ground, raised as high as its level). */
    static int floorY(int map, int tx, int ty) {
        return com.omori.omorimod.headspace.HsWorld.placement(map).y() + 1 + 2 * com.omori.omorimod.headspace.Headspace.map(map).level(tx, ty);
    }

    /**
     * How many ticks after being put over a map's tile a screenshot shows the place: off its ground (nothing there: a
     * view from outside it) the screen stays black for four seconds and then fades in over one (HeadspaceClient's
     * "arriving": no map there to wait for).
     */
    static int seenAfter(int map, int tx, int ty) {
        var at = com.omori.omorimod.headspace.HsWorld.placement(map);
        return com.omori.omorimod.headspace.HsWorld.mapAt(at.blockX(tx) + 1, at.blockZ(ty) + 1) == map ? 20 : 115;
    }

    /**
     * The tiles of a sequence's map walked to from where OMORI comes in, in the world as laid out: onto a tile with room
     * for OMORI over its floor (in one of its four block columns: round a tree's trunk, not through a wall or what
     * stands solid there); across level ground, up and down stairs (a level a row, north and south), up and down a
     * deck's ladder; not across the sides OMORI can't cross, nor off or up a drop.
     */
    static boolean[] walkable(net.minecraft.server.level.ServerLevel level, com.omori.omorimod.blackspace.BlackSpaceSequence s) {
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
    static boolean passable(net.minecraft.server.level.ServerLevel level, BlockPos pos) {
        var state = level.getBlockState(pos);
        if (state.is(com.omori.omorimod.headspace.HeadspaceBlocks.EDGE.get()) || state.is(com.omori.omorimod.headspace.HeadspaceBlocks.LADDER.get())) {
            return true;
        }
        var shape = state.getCollisionShape(level, pos);
        return shape.isEmpty() || shape.max(net.minecraft.core.Direction.Axis.Y) <= 0.5;
    }

    /** Whether tile (x, y) or one beside it was walked to (what stands there is used from beside it). */
    static boolean near(com.omori.omorimod.blackspace.BlackSpaceSequence s, boolean[] walked, int x, int y) {
        var map = com.omori.omorimod.headspace.Headspace.map(s.map());
        for (int[] d : new int[][]{{0, 0}, {0, 1}, {0, -1}, {1, 0}, {-1, 0}}) {
            int nx = x + d[0], ny = y + d[1];
            if (nx >= 0 && ny >= 0 && nx < map.width && ny < map.height && walked[ny * map.width + nx]) return true;
        }
        return false;
    }

    /** A scene played as a film: its own camera, nothing over it (no crosshair, no hotbar), nothing of the player's to do. */
    static void filmChecks(String what) {
        Minecraft mc = Minecraft.getInstance();
        check(what + " as a film: its own camera, the player left where he is", com.omori.omorimod.client.BlackSpaceScene.filmed());
        check(what + " ...nothing over it (no HUD, no crosshair)", com.omori.omorimod.client.Cinematic.playing());
        check(what + " ...nothing of the player's to do (" + (mc.screen == null ? "no screen" : mc.screen.getClass().getSimpleName()) + ")",
                mc.screen instanceof com.omori.omorimod.client.CinematicScreen || mc.screen instanceof SceneScreen);
    }

    /** Once a film is over: back in OMORI's own eyes, his to move again (not held where it left him). */
    static void freedAfterFilm(String what) {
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
    static void lookAtFollower(Minecraft mc) {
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
    static void holdAttack(boolean down) {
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
    static boolean clientKeys(String letters) {
        var player = Minecraft.getInstance().player;
        if (player == null) return false;
        var known = new java.util.TreeSet<>(com.omori.omorimod.hangman.Hangman.get(player).letters());
        var wanted = new java.util.TreeSet<String>();
        for (char c : letters.toCharArray()) wanted.add(String.valueOf(c));
        LOGGER.info("[OMORITEST] client KEYS {} (wanted {})", known, wanted);
        return known.equals(wanted);
    }

    /** The client's player's CLAMS, as it knows them. */
    static int clientClams() {
        var player = Minecraft.getInstance().player;
        return player == null ? -1 : player.getData(com.omori.omorimod.ModAttachments.CLAMS);
    }

    /** Whether the scene's message box shows this line (by its lang key). */
    static boolean sceneLineIs(String key) {
        Component text = scene() == null ? null : scene().line();
        return text != null && text.getContents() instanceof TranslatableContents translatable && translatable.getKey().equals(key);
    }

    /** Where the fallen knife is in WHITE SPACE, or null. */
    @Nullable
    static BlockPos findKnife(Player player) {
        return BlockPos.betweenClosedStream(-60, 1, -60, 60, 1, 60)
                .filter(pos -> player.level().getBlockState(pos).is(WhiteSpaceBlocks.object(WhiteSpaceObject.KNIFE)))
                .findFirst().map(BlockPos::immutable).orElse(null);
    }

    /** Uses a block as the player would (server side). */
    static void useAt(ServerPlayer player, BlockPos pos) {
        player.level().getBlockState(pos).useWithoutItem(player.level(), player,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    /** /tp a few blocks south of the first thing of that style found on the maps given (looking at it), or nowhere. */
    /** The pinwheel (85 px wide) whose foot is nearest a map's tile (its first thing if it has none: never fails). */
    static com.omori.omorimod.headspace.HsMap.Thing pinwheelNear(com.omori.omorimod.headspace.HsMap map, int tx, int ty) {
        return map.things.stream().filter(t -> t.w() == 85).min(java.util.Comparator.comparingDouble(t ->
                Math.hypot((t.left() + 42) / 32.0 - tx - 0.5, (t.top() + t.h() - 1) / 32.0 - ty - 0.5))).orElse(map.things.get(0));
    }

    static String forestTpThing(int style, float back, float up, int... maps) {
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
    static String forestTpWalkable(int map) {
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
    static String forestTp(int map, float tx, float ty, float y, float yaw, float pitch) {
        HsWorld.Placement at = HsWorld.placement(map);
        return String.format(java.util.Locale.ROOT, "execute in omori:vast_forest run tp @s %.2f %.2f %.2f %.1f %.1f",
                at.blockX(0) + 2 * tx, y, at.blockZ(0) + 2 * ty, yaw, pitch);
    }

    /** The LEVEL WAND's edits' file emptied from outside the game (as tools/headspace/BakeLevels does). */
    static void emptyLevelEdits() {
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
    static void useNeighbors(WhiteSpaceObject object) {
        serverCheck(2, "use " + object.id(), player -> {
            NeighborsRoom.THINGS.stream().filter(thing -> thing.object() == object).findFirst()
                    .ifPresent(thing -> useAt(player, thing.pos()));
            return true;
        });
    }

    static void useInWhiteSpace(WhiteSpaceObject object) {
        serverCheck(2, "use " + object.id(), player -> {
            BlockPos pos = WhiteSpace.ROOM.get(object).pos();
            player.level().getBlockState(pos).useWithoutItem(player.level(), player,
                    new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return true;
        });
    }

    /** Whether OMORI's message box shows this line (by its lang key). */
    static boolean lineIs(String key) {
        Component text = OmoriMessageBox.currentText();
        return text != null && text.getContents() instanceof TranslatableContents translatable && translatable.getKey().equals(key);
    }

    /** While set, the chat is emptied every tick (the commands' own lines kept out of a section's screenshots). */
    static boolean noChat;
    /** Done every tick beside the steps, whatever they wait for (a player's hand at something that goes on meanwhile); null: nothing. */
    @Nullable
    static Runnable alongside;

    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || stepIndex >= steps.size()) {
            return;
        }
        if (noChat) {
            mc.gui.getChat().clearMessages(false);
        }
        if (alongside != null) {
            alongside.run();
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
    static void attackHusk(boolean invulnerable) {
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

    static void logDeath(String when) {
        Minecraft mc = Minecraft.getInstance();
        LOGGER.info("[OMORITEST] death {}: client health={} dead={} screen={}", when, mc.player.getHealth(),
                mc.player.isDeadOrDying(), mc.screen == null ? "none" : mc.screen.getClass().getSimpleName());
        withServerPlayer(player -> LOGGER.info("[OMORITEST] death {}: server health={} dead={} removed={}", when,
                player.getHealth(), player.isDeadOrDying(), player.isRemoved()));
    }

    /** What the first person hand renderer actually holds, to debug the hand display. */
    static void logHands() {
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
    static final int HOTBAR_1_MENU_SLOT = 36;

    static boolean knifeOk(ServerPlayer player) {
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
    static boolean selectSlot(int slot) {
        Minecraft mc = Minecraft.getInstance();
        mc.player.getInventory().selected = slot;
        mc.getConnection().send(new ServerboundSetCarriedItemPacket(slot));
        return true;
    }

    static double defense(ServerPlayer player) {
        AttributeModifier modifier = player.getAttribute(Attributes.ARMOR).getModifier(DEFENSE);
        return modifier == null ? -1 : modifier.amount();
    }

    static boolean near(double value, double expected) {
        return Math.abs(value - expected) < 1e-6;
    }

    static void command(String command) {
        LOGGER.info("[OMORITEST] /{}", command);
        Minecraft.getInstance().player.connection.sendCommand(command);
    }

    static void withServerPlayer(Consumer<ServerPlayer> consumer) {
        Minecraft mc = Minecraft.getInstance();
        MinecraftServer server = mc.getSingleplayerServer();
        server.executeBlocking(() -> consumer.accept(server.getPlayerList().getPlayer(mc.player.getUUID())));
    }

    static void setGuiScale(int scale) {
        Minecraft mc = Minecraft.getInstance();
        mc.options.guiScale().set(scale);
        mc.resizeDisplay();
    }

    /** Health of the husk with this tag (-1 if there is none). */
    static List<Husk> routeHusks(ServerPlayer player) {
        return player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(10),
                husk -> husk.getTags().contains("route"));
    }

    static float huskHealth(ServerPlayer player, String tag) {
        List<Husk> husks = player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(10),
                husk -> husk.getTags().contains(tag));
        return husks.isEmpty() ? -1 : husks.get(0).getHealth();
    }

    /** A key press in the open screen, like the keyboard would send it. */
    static void press(int key) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null) {
            mc.screen.keyPressed(key, 0, 0);
        }
    }

    /**
     * Asks that sound's channel whether it is playing (not paused, not over): the answer in {@code heard} a moment later
     * (from the sound engine's own thread; false: no channel for it).
     */
    static void playing(net.minecraft.client.resources.sounds.SoundInstance sound, java.util.concurrent.atomic.AtomicReference<Boolean> heard) {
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
    static Player orbFollows(net.minecraft.world.entity.ExperienceOrb orb) {
        try {
            var field = net.minecraft.world.entity.ExperienceOrb.class.getDeclaredField("followingPlayer");
            field.setAccessible(true);
            return (Player) field.get(orb);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The mouse at a point of the screen (in its GUI's pixels), as if moved there. */
    static void mouseAt(double x, double y) {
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

    static void screenshot(String name) {
        Minecraft mc = Minecraft.getInstance();
        LOGGER.info("[OMORITEST] screenshot {} (camera {}, at {})", name, mc.options.getCameraType(), mc.player.blockPosition());
        Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), message -> {
        });
    }
}
