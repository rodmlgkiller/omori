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
 * follow-ups feeling nothing (ATTACK AGAIN, TRIP, FINAL STRIKE), and test players.
 */
final class FollowUpTests {

    private FollowUpTests() {
    }

    /** The follow-ups' tests' husk (tagged "fu"), the nearest, or null. */
    @Nullable
    static Husk followUpHusk(ServerPlayer player) {
        return player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(24), husk -> husk.getTags().contains("fu") && husk.isAlive())
                .stream().min(java.util.Comparator.comparingDouble(husk -> husk.distanceToSqr(player))).orElse(null);
    }

    /**
     * FINAL STRIKE's cuts clicked for as a player would (client/StrikeBar: its attack key, pressed as its marks come), by a
     * plan of a letter a cut: 'H' on its moment, 'h' a tick after it, 'b' a tick before it, 'e' too soon (before its window),
     * anything else: not at all. Every tick while it lasts ({@link #alongside}); {@code at}: the cut it has got to.
     */
    static void strikeClicks(String plan, int[] at) {
        var timing = com.omori.omorimod.client.StrikeBar.timingForTests();
        if (timing == null) {
            return;
        }
        float t = com.omori.omorimod.client.StrikeBar.timeForTests();
        int[] cuts = com.omori.omorimod.skill.SkillEffects.finalStrikeCuts();
        while (at[0] < cuts.length) {
            int cut = at[0];
            float before = com.omori.omorimod.followup.StrikeTiming.before(cuts, cut), after = com.omori.omorimod.followup.StrikeTiming.after(cuts, cut);
            float when = switch (cut < plan.length() && cut >= com.omori.omorimod.followup.StrikeTiming.FREE ? plan.charAt(cut) : ' ') {
                case 'H' -> cuts[cut];
                case 'h' -> cuts[cut] + 1;
                case 'b' -> cuts[cut] - 1;
                case 'e' -> cuts[cut] - before - 1.5F;
                default -> Float.NaN;
            };
            if (Float.isNaN(when)) {
                // (Nothing to click for: on to the next once its window is over.)
                if (t <= cuts[cut] + after) {
                    return;
                }
                at[0]++;
            } else if (t >= when - 0.5F) {
                com.omori.omorimod.client.StrikeBar.clickForTests();
                LOGGER.info(String.format(java.util.Locale.ROOT, "[OMORITEST] (click for cut %d '%c' at %.2f: %d)", cut, plan.charAt(cut), t, timing.verdict(cut)));
                at[0]++;
                return;
            } else {
                return;
            }
        }
    }

    /** What the follow-ups' tests' husk took of each hit since {@link #strikeListen} last forgot: how much, and whether it was a mistimed cut's. */
    static final java.util.List<float[]> STRIKE_HITS = new java.util.ArrayList<>();

    static boolean strikeListening;

    static void strikeListen() {
        STRIKE_HITS.clear();
        if (strikeListening) {
            return;
        }
        strikeListening = true;
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event) -> {
            if (!event.getEntity().level().isClientSide && event.getEntity() instanceof Husk husk && husk.getTags().contains("fu")
                    && event.getSource().is(com.omori.omorimod.skill.OmoriDamageTypes.IS_SKILL)) {
                STRIKE_HITS.add(new float[]{event.getNewDamage(), event.getSource().is(com.omori.omorimod.skill.OmoriDamageTypes.SKILL_MISTIMED) ? 1 : 0});
            }
        });
    }

    /**
     * followups.held: the two of a FINAL STRIKE (whom it is done to, who does it) followed tick by tick of the server's:
     * what comes at each of them from outside as each tick begins ({@link #heldForce}), and where each is once that tick
     * is all done ({its tick since the strike began, x, y, z}).
     */
    static final List<double[]> HELD_TARGET = java.util.Collections.synchronizedList(new ArrayList<>()),
            HELD_CASTER = java.util.Collections.synchronizedList(new ArrayList<>());

    @Nullable
    static volatile net.minecraft.world.entity.LivingEntity heldTarget, heldCaster;

    static volatile int heldTick = -1;

    static volatile boolean heldForces;

    static boolean heldListening;

    static void heldListen() {
        if (heldListening) {
            return;
        }
        heldListening = true;
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Pre event) -> {
            if (heldTick < 0) {
                return;
            }
            int tick = ++heldTick;
            var target = heldTarget;
            var caster = heldCaster;
            if (heldForces && target != null && target.isAlive()) {
                heldForce(tick, target, true);
            }
            if (heldForces && caster != null && caster.isAlive()) {
                heldForce(tick, caster, false);
            }
        });
        // A piston's shove, when pistons shove: as its level's own tick ends (its blocks' things done), after everyone was
        // told where things were for this tick.
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.LevelTickEvent.Post event) -> {
            var target = heldTarget;
            if (heldForces && heldTick == 48 && target != null && target.isAlive() && event.getLevel() == target.level()
                    && !(target instanceof ServerPlayer player && !player.isFakePlayer())) {
                target.move(net.minecraft.world.entity.MoverType.PISTON, new Vec3(0.6, 0, 0.2));
            }
        });
        // (After everything else of the tick, the mod's own things too.)
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, false, net.neoforged.neoforge.event.tick.ServerTickEvent.Post.class, event -> {
            var target = heldTarget;
            var caster = heldCaster;
            if (heldTick >= 0 && target != null) {
                HELD_TARGET.add(new double[]{heldTick, target.getX(), target.getY(), target.getZ()});
            }
            if (heldTick >= 0 && caster != null) {
                HELD_CASTER.add(new double[]{heldTick, caster.getX(), caster.getY(), caster.getZ()});
            }
        });
    }

    /**
     * What comes at one of the two from outside on that tick of their FINAL STRIKE: thrown as a Warden's sonic boom throws
     * (2.5 along, half a block up); an explosion by the feet of whom it is done to (both of them in it); thrown again, the
     * other way and higher; then pushed a little, tick after tick (a stream, someone walking into it). And, for one the
     * server itself moves (a mob, a test player: a client's own player is moved by its client, and these come to it from
     * there): a blow that knocks back as a Warden's does, a piston's shove.
     */
    static void heldForce(int tick, net.minecraft.world.entity.LivingEntity who, boolean target) {
        boolean own = who instanceof ServerPlayer player && !player.isFakePlayer();
        switch (tick) {
            case 12 -> heldPush(who, 2.5, 0.5, 0.4);
            case 24 -> {
                if (target) {
                    who.level().explode(null, who.getX() + 0.6, who.getY() + 0.2, who.getZ() + 0.3, 2.5F, Level.ExplosionInteraction.NONE);
                }
            }
            case 36 -> {
                if (!own) {
                    who.knockback(1.5, -1, 0.3);
                }
            }
            // (48: a piston's shove, in heldListen: at the end of its level's tick.)
            case 58 -> heldPush(who, -1.2, 0.9, 1.4);
            default -> {
                if (tick >= 62 && tick <= 72) {
                    heldPush(who, 0.06, 0, -0.04);
                }
            }
        }
    }

    /** Pushed that hard; a client's own player told of it as the game tells it of a push that comes with a blow. */
    static void heldPush(net.minecraft.world.entity.LivingEntity who, double x, double y, double z) {
        who.push(x, y, z);
        if (who instanceof ServerPlayer player && !player.isFakePlayer()) {
            player.hurtMarked = true;
        }
    }

    /** {The furthest along the ground, the highest over it} that one followed tick by tick got from {@code from}, over its ticks {@code since} to {@code until}. */
    static double[] heldStrayed(List<double[]> track, Vec3 from, int since, int until) {
        double along = 0, up = -99;
        synchronized (track) {
            for (double[] at : track) {
                if (at[0] >= since && at[0] <= until) {
                    along = Math.max(along, Math.hypot(at[1] - from.x, at[3] - from.z));
                    up = Math.max(up, at[2] - from.y);
                }
            }
        }
        return new double[]{along, up};
    }

    /** Where that one followed tick by tick was at its tick {@code at} (the first it has from then on), or null. */
    @Nullable
    static Vec3 heldWas(List<double[]> track, int at) {
        synchronized (track) {
            for (double[] one : track) {
                if (one[0] >= at) {
                    return new Vec3(one[1], one[2], one[3]);
                }
            }
        }
        return null;
    }

    /**
     * OMORI's follow-ups (the user's): THE ABYSS's red sphere, absorbed in a scene of its own (nobody's target meanwhile),
     * TV GIRL's call; her sign over her house, what she made of it; their three bubbles on the skill wheel (by its ENERGY,
     * by what it feels); ATTACK AGAIN, TRIP and FINAL STRIKE themselves; a player shoved over, a player held.
     */
    static void sectionsFollowUps(Minecraft mc) {
        var attackAgain = com.omori.omorimod.followup.FollowUp.ATTACK_AGAIN;
        var trip = com.omori.omorimod.followup.FollowUp.TRIP;
        var finalStrike = com.omori.omorimod.followup.FollowUp.FINAL_STRIKE;
        Vec3 orb = com.omori.omorimod.abyss.RedOrb.middle();
        double orbFloor = com.omori.omorimod.abyss.RedOrb.FLOOR.y + 1;
        String story = "headspace.omori.story.tv_girl.";
        // A husk that stays where it is put (it can't walk) with HEART to spare; it can be thrown.
        String still = "PersistenceRequired:1b,Rotation:[180f,0f],Tags:[\"fu\"],Health:400f,attributes:[{id:\"minecraft:generic.max_health\",base:400},"
                + "{id:\"minecraft:generic.movement_speed\",base:0}]";
        String arena = "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0";
        float[] heart = {0};
        Vec3[] was = {null, null};

        section("followups.orb");
        step(1, () -> SceneScreen.speed = 1);
        commands(1, "class @s omori", "gamemode survival", "difficulty normal", "time set noon", "effect clear @s", "emotion @s neutral",
                "effect give @s minecraft:resistance 900 4 true", "followup stage none");
        parkMari();
        step(1, () -> {
            var language = net.minecraft.locale.Language.getInstance();
            boolean texts = true;
            for (String key : List.of(story + "orb_call.0", story + "orb_call.1", story + "followups.0", story + "followups.4", story + "followups.got",
                    "followup.omori.attack_again", "followup.omori.trip.description", "followup.omori.final_strike", "message.omori.followup.no_bar",
                    "message.omori.followup.no_energy", "menu.omori.skills.followup.cost", "command.omori.followup.stage")) {
                texts &= language.has(key);
            }
            var sounds = mc.getSoundManager().getAvailableSounds();
            check("its texts are there; TV GIRL's short ring and TRIP's own sound too", texts
                    && sounds.contains(ResourceLocation.fromNamespaceAndPath("omori", "headspace.tv_girl_call"))
                    && sounds.contains(ResourceLocation.fromNamespaceAndPath("omori", "battle.trip")));
        });
        serverCheck(1, "the red sphere's place on LOWER 3: its floor under it, the narrow way to the only hole down beside it; not absorbed by this OMORI",
                player -> com.omori.omorimod.abyss.RedOrb.placed() && com.omori.omorimod.abyss.RedOrb.thereFor(player));
        commands(1, "followup orb");
        serverUntil(300, "(down in THE ABYSS, a few steps before it)", player -> com.omori.omorimod.abyss.TheAbyss.isIn(player.level())
                && Math.abs(player.getX() - (com.omori.omorimod.abyss.RedOrb.X - 9)) < 1.5 && player.onGround());
        step(1, () -> {
            mc.options.hideGui = true;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.gui.getChat().clearMessages(false);
        });
        until(100, "it hangs there for it (drawn: a ball of 48 x 24 faces)", () -> com.omori.omorimod.client.RedOrbRenderer.there()
                && com.omori.omorimod.client.RedOrbRenderer.drawnForTests == 48 * 24);
        step(10, () -> screenshot("omoritest_orb_far.png"));
        step(1, () -> cameraAt(new Vec3(orb.x - 4.6, orbFloor + 1.7, orb.z + 2.6), orb));
        step(8, () -> screenshot("omoritest_orb_near.png"));
        step(1, () -> cameraAt(new Vec3(orb.x - 2.6, orbFloor + 2.6, orb.z - 0.4), orb));
        step(8, () -> screenshot("omoritest_orb_close.png"));
        step(1, () -> cameraAt(new Vec3(orb.x + 3.4, orbFloor + 1.6, orb.z + 0.3), orb));
        step(8, () -> screenshot("omoritest_orb_from_the_neck.png"));
        // Hollow, a heart in it (the user's, 2026-12-10): its beat heard, the waves it sends out, its arteries' black dripping.
        int[] beats = {0};
        step(1, () -> beats[0] = com.omori.omorimod.client.RedOrbRenderer.beatsForTests);
        step(1, () -> cameraAt(new Vec3(orb.x - 5.2, orbFloor + 2.4, orb.z + 1.2), orb));
        for (int k = 0; k < 8; k++) {
            int n = k;
            step(4, () -> screenshot("omoritest_orb_beat_" + n + ".png"));
        }
        until(80, "its heart is heard beating (its own sound), each beat sending its waves out", () -> com.omori.omorimod.client.RedOrbRenderer.beatsForTests >= beats[0] + 2
                && com.omori.omorimod.client.RedOrbRenderer.wavesForTests >= 2
                && mc.getSoundManager().getAvailableSounds().contains(ResourceLocation.fromNamespaceAndPath("omori", "abyss.orb_heartbeat")));
        until(200, "its arteries reach what is round it; black drips off them, drops falling", () -> com.omori.omorimod.client.RedOrbRenderer.dripsForTests >= 4000
                && com.omori.omorimod.client.RedOrbRenderer.dripsForTests % 1000 > 0);
        step(1, () -> cameraAt(new Vec3(orb.x - 1.9, orbFloor + 1.2, orb.z + 1.6), orb));
        step(8, () -> screenshot("omoritest_orb_inside.png"));
        step(1, () -> cameraAt(new Vec3(orb.x - 6.5, orbFloor + 4.2, orb.z - 2.5), orb));
        step(8, () -> screenshot("omoritest_orb_arteries.png"));
        step(1, () -> cameraAt(null, null));
        // Something after it: a husk beside it, coming.
        serverCheck(1, "(a husk by it, after it)", player -> {
            Husk husk = net.minecraft.world.entity.EntityType.HUSK.create(player.serverLevel());
            if (husk == null) {
                return false;
            }
            husk.moveTo(player.getX(), player.getY(), player.getZ() + 3, 180, 0);
            husk.addTag("fu");
            husk.setPersistenceRequired();
            player.serverLevel().addFreshEntity(husk);
            husk.setTarget(player);
            return husk.getTarget() == player;
        });
        // (Whatever THE ABYSS's creatures have made it feel meanwhile: none of it, for its pictures.)
        step(4, () -> command("emotion @s neutral"));
        step(1, () -> command(String.format(java.util.Locale.ROOT, "tp @s %.2f %.2f %.2f -90 0", orb.x - 5.0, orbFloor, orb.z)));
        serverUntil(40, "come within reach of it: its scene (beat abyss_orb)", player ->
                com.omori.omorimod.abyss.RedOrb.BEAT.equals(com.omori.omorimod.headspace.ForestStory.playing(player)) && com.omori.omorimod.abyss.RedOrb.absorbing(player));
        until(40, "...on its screen, a camera of its own to one side of the two", () -> scene() != null && com.omori.omorimod.client.ForestStoryClient.cinematicForTests());
        serverCheck(12, "meanwhile it is nobody's target (the husk after it has forgotten it, and can't take it again) and nothing hurts it", player -> {
            Husk husk = followUpHusk(player);
            if (husk == null) {
                return false;
            }
            husk.setTarget(player);
            float mine = player.getHealth();
            player.invulnerableTime = 0;
            boolean hurt = player.hurt(player.damageSources().generic(), 4);
            return husk.getTarget() == null && !hurt && player.getHealth() == mine;
        });
        step(14, () -> screenshot("omoritest_orb_scene_before.png"));
        // (What its OMORI is seen doing meanwhile: the most any of it moves from standing still; how far down its head goes after; its pieces at most;
        // how bad the glitches round it get, the most things of them in a frame.)
        float[] seen = {0, 0, 0, 0, 0, 0};
        int[] ghosts = {0};
        Runnable watch = () -> {
            float[] pose = com.omori.omorimod.client.FollowUpClient.poseForTests(mc.player);
            if (pose != null && com.omori.omorimod.client.RedOrbRenderer.absorbedForTests < 1) {
                for (int c : new int[]{com.omori.omorimod.client.FollowUpMotion.L_ARM_PITCH, com.omori.omorimod.client.FollowUpMotion.R_ARM_PITCH,
                        com.omori.omorimod.client.FollowUpMotion.L_ARM_ROLL, com.omori.omorimod.client.FollowUpMotion.R_ARM_ROLL,
                        com.omori.omorimod.client.FollowUpMotion.TORSO_PITCH, com.omori.omorimod.client.FollowUpMotion.TORSO_ROLL,
                        com.omori.omorimod.client.FollowUpMotion.HEAD_PITCH, com.omori.omorimod.client.FollowUpMotion.HEAD_ROLL,
                        com.omori.omorimod.client.FollowUpMotion.ROOT_Y, com.omori.omorimod.client.FollowUpMotion.ROOT_Z}) {
                    seen[0] = Math.max(seen[0], Math.abs(pose[c]));
                }
            } else if (pose != null) {
                seen[1] = Math.max(seen[1], pose[com.omori.omorimod.client.FollowUpMotion.HEAD_PITCH]);
            }
            seen[4] = Math.max(seen[4], com.omori.omorimod.client.glitch.AbsorbGlitch.forceForTests);
            seen[5] = Math.max(seen[5], com.omori.omorimod.client.glitch.AbsorbGlitch.drawnForTests);
            seen[3] = Math.max(seen[3], com.omori.omorimod.client.RedOrbRenderer.piecesForTests);
        };
        step(1, () -> ghosts[0] = com.omori.omorimod.client.glitch.AbsorbGlitch.ghostsForTests);
        until(100, "...then it gathers itself, whole still", () -> com.omori.omorimod.client.RedOrbRenderer.absorbedForTests > 0
                && com.omori.omorimod.client.RedOrbRenderer.drawnForTests == 48 * 24 && com.omori.omorimod.client.RedOrbRenderer.piecesForTests == 0
                && com.omori.omorimod.client.FollowUpClient.actForTests(mc.player) == com.omori.omorimod.client.FollowUpClient.ABSORB);
        step(4, () -> screenshot("omoritest_orb_gathering.png"));
        until(20, "it bursts: whole no longer, its pieces thrown about (its skin's shards, its motes, its roots' bits)", () ->
                com.omori.omorimod.client.RedOrbRenderer.drawnForTests == 0 && com.omori.omorimod.client.RedOrbRenderer.piecesForTests > 400
                        && com.omori.omorimod.client.RedOrbRenderer.arrivedForTests == 0);
        step(1, () -> {
            watch.run();
            screenshot("omoritest_orb_absorbing_1.png");
        });
        for (int i = 2; i <= 18; i++) {
            int shot = i;
            step(2, () -> {
                watch.run();
                if (shot == 10) {
                    float in = com.omori.omorimod.client.RedOrbRenderer.arrivedForTests;
                    LOGGER.info("[OMORITEST] orb: {} of it in OMORI, {} pieces left of {}", in, com.omori.omorimod.client.RedOrbRenderer.piecesForTests, seen[3]);
                    check("...its pieces drawn into OMORI: some of them in already, fewer left", in > 0.03F && in < 1
                            && com.omori.omorimod.client.RedOrbRenderer.piecesForTests < seen[3]);
                }
                screenshot("omoritest_orb_absorbing_" + shot + ".png");
            });
        }
        until(60, "...all of it, quickly", () -> com.omori.omorimod.client.RedOrbRenderer.absorbedForTests >= 1
                && com.omori.omorimod.client.RedOrbRenderer.piecesForTests == 0);
        step(1, () -> {
            screenshot("omoritest_orb_flash.png");
            LOGGER.info("[OMORITEST] orb: the most any of its OMORI moved: {}; the glitches round it: {} at worst, {} things in a frame, {} of itself", seen[0],
                    seen[4], seen[5], com.omori.omorimod.client.glitch.AbsorbGlitch.ghostsForTests - ghosts[0]);
            check("meanwhile its OMORI stood unmoved", seen[0] < 0.12F);
            check("...everything round it glitching, worse and worse; itself seen where it is not", seen[4] > 0.9F && seen[5] > 40
                    && com.omori.omorimod.client.glitch.AbsorbGlitch.ghostsForTests > ghosts[0] + 10);
        });
        step(3, () -> screenshot("omoritest_orb_flash_2.png"));
        for (int i = 3; i <= 11; i++) {
            int shot = i;
            step(2, () -> {
                watch.run();
                screenshot("omoritest_orb_flash_" + shot + ".png");
            });
        }
        // (Its screen's errors over, the camera still out of its head.)
        step(3, () -> {
            screenshot("omoritest_orb_gone.png");
            LOGGER.info("[OMORITEST] orb: its head down by {} after", seen[1]);
            check("...all of it in: its head down to its chest a moment, nothing more; the glitches over", seen[1] > 0.3F && seen[1] < 0.6F
                    && com.omori.omorimod.client.glitch.AbsorbGlitch.drawnForTests == 0);
        });
        until(120, "...the camera back in OMORI's head", () -> !com.omori.omorimod.client.ForestStoryClient.cinematicForTests());
        until(120, "TV GIRL calls: \"What did you do? My computer's screen is flooded with errors!\"", () -> sceneLineIs(story + "orb_call.0") && tvGirlSays());
        step(15, () -> screenshot("omoritest_orb_call_0.png"));
        advance(story + "orb_call.0");
        until(60, "...\"Ugh... Come back when you have time...\"", () -> sceneLineIs(story + "orb_call.1") && tvGirlSays());
        step(15, () -> screenshot("omoritest_orb_call_1.png"));
        advance(story + "orb_call.1");
        until(80, "...over", () -> scene() == null);
        serverCheck(5, "absorbed (TV GIRL waits for it), no longer in its scene", player ->
                com.omori.omorimod.followup.FollowUps.stage(player) == com.omori.omorimod.followup.FollowUps.ABSORBED
                        && !com.omori.omorimod.abyss.RedOrb.absorbing(player) && !com.omori.omorimod.abyss.RedOrb.thereFor(player));
        step(5, () -> check("its client told: no sphere for it any more", com.omori.omorimod.network.FollowUpStatePayload.knownStage() == com.omori.omorimod.followup.FollowUps.ABSORBED
                && !com.omori.omorimod.client.RedOrbRenderer.there() && com.omori.omorimod.client.RedOrbRenderer.drawnForTests == 0));
        step(1, () -> command(String.format(java.util.Locale.ROOT, "tp @s %.2f %.2f %.2f -90 0", orb.x + 2.5, orbFloor, orb.z)));
        serverCheck(30, "on through where it hung: nothing more happens, the way down is open", player ->
                com.omori.omorimod.headspace.ForestStory.playing(player) == null && player.getX() > orb.x + 1);
        step(1, () -> screenshot("omoritest_orb_after.png"));
        commands(1, "kill @e[type=husk,distance=..40]");
        step(1, () -> mc.options.hideGui = false);

        section("followups.tv");
        Vec3[] tvAt = {null};
        step(1, () -> SceneScreen.speed = 1);
        commands(1, "class @s omori", "gamemode survival", "difficulty peaceful", "effect clear @s", "emotion @s neutral", "vastforest unlock all", "mari reset",
                "followup stage absorbed");
        serverCheck(5, "(her house there, its cord plugged in, her monitors' scene been; the red sphere absorbed)", player -> {
            com.omori.omorimod.headspace.LadderStory.readyForExecutorForTests(player);
            tvAt[0] = com.omori.omorimod.headspace.LadderStory.tvSpot();
            // (With her REMOTE EXECUTOR: her two lines more, about what she added to it and DADDY LONGLEGS's search.)
            if (com.omori.omorimod.pocket.PocketUtil.get(player).count(com.omori.omorimod.pocket.PocketItem.REMOTE_EXECUTOR) == 0) {
                com.omori.omorimod.pocket.PocketUtil.add(player, com.omori.omorimod.pocket.PocketItem.REMOTE_EXECUTOR, 1);
            }
            return com.omori.omorimod.followup.FollowUps.stage(player) == com.omori.omorimod.followup.FollowUps.ABSORBED;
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
        step(1, () -> command(String.format(java.util.Locale.ROOT, "execute in omori:vast_forest run tp @s %.2f %.2f %.2f 0 -20", tvAt[0].x, tvAt[0].y, tvAt[0].z - 9)));
        step(1, () -> {
            mc.options.hideGui = true;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.gui.getChat().clearMessages(false);
        });
        until(200, "her sign over her house: OMORI's quest balloon with the black bulb (drawn)", () -> com.omori.omorimod.client.TvGirlQuest.shown()
                && com.omori.omorimod.client.TvGirlQuest.drawnForTests());
        step(10, () -> screenshot("omoritest_tvquest_far.png"));
        step(1, () -> cameraAt(tvAt[0].add(-3.5, 5.2, -7), tvAt[0].add(0, 4.6, 0)));
        step(8, () -> screenshot("omoritest_tvquest_sign.png"));
        step(7, () -> screenshot("omoritest_tvquest_sign_2.png"));
        step(1, () -> cameraAt(null, null));
        step(1, () -> mc.player.getInventory().selected = 1);
        step(1, () -> command(String.format(java.util.Locale.ROOT, "execute in omori:vast_forest run tp @s %.2f %.2f %.2f 0 -8", tvAt[0].x, tvAt[0].y, tvAt[0].z - 2.6)));
        step(20, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        serverUntil(20, "her house touched: what she made of it (beat tv_girl_followups), before anything else of hers", player ->
                "tv_girl_followups".equals(com.omori.omorimod.headspace.ForestStory.playing(player)));
        String[] says = {"Finally! I waited for ages.", "I analyzed all the code you recovered...", "Do you know about that ENERGY bar...?",
                "The original format of said skills was corrupted...", "And now you should be able to use them...",
                "Also, I managed to add a new thingy to your executor...", "Oh yeah, and I also sped up his search timer by 4."};
        String[] bubbles = {"exclamation", "silence", "question", "sweat", "heart", "idea", "exclamation"};
        // (Her word on DADDY LONGLEGS first, if it is due in this world: on from it.)
        until(200, "(her own word first, if any: on from it)", () -> {
            if (sceneLineIs(story + "daddy")) {
                scene().confirm();
                return false;
            }
            return sceneLineIs(story + "followups.0");
        });
        for (int i = 0; i < says.length; i++) {
            int n = i;
            until(260, "TV GIRL: \"" + says[i] + "\"", () -> sceneLineIs(story + "followups." + n) && tvGirlSays());
            until(60, "...her own moves for it, a bubble over her (" + bubbles[i] + ")", () -> girlDoes("tv_girl.followups." + n, bubbles[n]));
            step(4, () -> screenshot("omoritest_tvquest_line_" + n + ".png"));
            advance(story + "followups." + n);
        }
        until(120, "...\"OMORI can now use FOLLOW-UPS!\"", () -> sceneLineIs(story + "followups.got"));
        step(10, () -> screenshot("omoritest_tvquest_got.png"));
        advance(story + "followups.got");
        until(80, "...over", () -> scene() == null);
        serverCheck(5, "said: OMORI has its follow-ups", player -> com.omori.omorimod.followup.FollowUps.unlocked(player));
        step(5, () -> check("its client told; her sign gone", com.omori.omorimod.network.FollowUpStatePayload.unlocked() && !com.omori.omorimod.client.TvGirlQuest.shown()));
        step(1, () -> cameraAt(tvAt[0].add(-3.5, 5.2, -7), tvAt[0].add(0, 4.6, 0)));
        step(14, () -> {
            check("...not drawn any more", !com.omori.omorimod.client.TvGirlQuest.drawnForTests());
            screenshot("omoritest_tvquest_no_sign.png");
        });
        step(1, () -> cameraAt(null, null));
        serverUntil(60, "(its colour bars again)", player -> player.serverLevel().getEntitiesOfClass(com.omori.omorimod.headspace.TvHouseEntity.class,
                player.getBoundingBox().inflate(8)).stream().allMatch(tv -> tv.screen() == com.omori.omorimod.headspace.TvHouseEntity.BARS));
        step(20, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        serverUntil(20, "touched again: something else of hers, not that", player -> {
            String beat = com.omori.omorimod.headspace.ForestStory.playing(player);
            return beat != null && beat.startsWith("tv_girl") && !beat.equals("tv_girl_followups");
        });
        // (On through whatever it is; her offer of others' gameplay, if that is what it is: no, not now.)
        until(900, "(over)", () -> {
            if (scene() == null) {
                return true;
            }
            if (sceneLineIs(story + "gameplay.0") && scene().choices().size() == 2) {
                scene().choose(1);
            } else {
                scene().confirm();
            }
            return false;
        });
        step(5, () -> {
            check("...nothing of her TV's channels left on", !com.omori.omorimod.client.TvStreamClient.on());
            mc.options.hideGui = false;
        });

        section("followups.wheel");
        step(1, () -> noChat = true);
        commands(1, "class @s omori", "gamemode creative", "difficulty peaceful", "time set noon", "effect clear @s", "emotion @s neutral", "charm @s equip none",
                "mari reset", "omoriexp @s level 30", "juice @s set 50", arena, "followup stage none");
        step(20, () -> {
            if (mc.screen != null) {
                mc.setScreen(null);
            }
            cameraAt(null, null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
            mc.gui.getChat().clearMessages(false);
        });
        serverCheck(1, "(out of any fight)", player -> {
            OmoriBattle.endCombatForTests(player);
            return !OmoriBattle.get(player).inCombat();
        });
        step(5, () -> mc.setScreen(new SkillWheelScreen()));
        step(5, () -> {
            SkillWheelScreen wheel = (SkillWheelScreen) mc.screen;
            int[] at = SkillWheelScreen.bubbleOffsetForTests(trip);
            wheel.pointForTests(at[0], at[1]);
            check("without its follow-ups: no bubbles on its wheel (the mouse there points at a skill as ever)", wheel.hoveredForTests() < SkillWheelScreen.FOLLOW_UPS);
        });
        step(3, () -> screenshot("omoritest_followups_wheel_locked.png"));
        step(1, () -> mc.setScreen(null));
        commands(1, "followup stage unlocked");
        step(8, () -> mc.setScreen(new SkillWheelScreen()));
        step(5, () -> check("its follow-ups on its wheel; out of a fight (its ENERGY bar hidden) none can be used: half see-through",
                com.omori.omorimod.network.FollowUpStatePayload.unlocked() && !com.omori.omorimod.client.EnergyBar.shown()
                        && "no_bar".equals(SkillWheelScreen.unusable(attackAgain)) && "no_bar".equals(SkillWheelScreen.unusable(finalStrike))));
        step(3, () -> screenshot("omoritest_followups_wheel_no_bar.png"));
        step(1, () -> ((SkillWheelScreen) mc.screen).select(SkillWheelScreen.FOLLOW_UPS));
        serverCheck(5, "...chosen all the same: refused (nothing ready)", player -> com.omori.omorimod.followup.FollowUps.armed(player) == null);
        step(1, () -> {
            check("...its wheel still open, told why", mc.screen instanceof SkillWheelScreen);
            screenshot("omoritest_followups_wheel_refused_bar.png");
        });
        step(1, () -> mc.setScreen(null));
        commands(1, "followup energy 4");
        step(8, () -> mc.setScreen(new SkillWheelScreen()));
        // TRIP takes 3 while OMORI is NEUTRAL, 6 feeling anything else (the user's: "cuando omori este en neutral
        // exclusivamente costara 3 de energia y no 6"); its bubble says so.
        step(5, () -> check("in a fight with 4 ENERGY, NEUTRAL: ATTACK AGAIN (3) and TRIP (3 while NEUTRAL) can be used; FINAL STRIKE (10) can't",
                com.omori.omorimod.client.EnergyBar.shown() && EmotionUtil.get(mc.player) == Emotion.NEUTRAL
                        && SkillWheelScreen.unusable(attackAgain) == null && SkillWheelScreen.unusable(trip) == null
                        && "no_energy".equals(SkillWheelScreen.unusable(finalStrike)) && attackAgain.energy(mc.player) == 3 && trip.energy(mc.player) == 3
                        && finalStrike.energy(mc.player) == 10));
        step(3, () -> screenshot("omoritest_followups_wheel_energy_4.png"));
        for (String emotion : new String[]{"happy", "sad", "angry", "afraid"}) {
            commands(1, "emotion @s " + emotion);
            step(8, () -> {
                Emotion feels = EmotionUtil.get(mc.player);
                boolean neutral = feels == Emotion.NEUTRAL;
                LOGGER.info("[OMORITEST] wheel: told {}, OMORI feels {}, TRIP takes {}", emotion, feels, trip.energy(mc.player));
                // (AFRAID is nothing to OMORI: it may well be NEUTRAL still, and TRIP 3 then.)
                check("..." + emotion.toUpperCase(java.util.Locale.ROOT) + ": TRIP takes 6 (can't with 4) unless NEUTRAL; ATTACK AGAIN 3, FINAL STRIKE 10 all the same",
                        (emotion.equals("afraid") || !neutral) && trip.energy(mc.player) == (neutral ? 3 : 6)
                                && (neutral ? SkillWheelScreen.unusable(trip) == null : "no_energy".equals(SkillWheelScreen.unusable(trip)))
                                && attackAgain.energy(mc.player) == 3 && finalStrike.energy(mc.player) == 10 && SkillWheelScreen.unusable(attackAgain) == null);
                screenshot("omoritest_followups_wheel_" + emotion + ".png");
            });
        }
        commands(1, "emotion @s neutral", "followup energy 4");
        step(5, () -> {
            SkillWheelScreen wheel = (SkillWheelScreen) mc.screen;
            int[] at = SkillWheelScreen.bubbleOffsetForTests(trip);
            wheel.pointForTests(at[0], at[1]);
            check("the mouse over TRIP's bubble: pointed at", wheel.hoveredForTests() == SkillWheelScreen.FOLLOW_UPS + trip.ordinal());
        });
        step(3, () -> {
            screenshot("omoritest_followups_wheel_pointed.png");
            int[] box = ((SkillWheelScreen) mc.screen).describedForTests();
            LOGGER.info("[OMORITEST] wheel: what TRIP does, in a box at {} (screen {} x {})", box == null ? "none" : java.util.Arrays.toString(box),
                    mc.screen.width, mc.screen.height);
            check("...what it does, in a box along the bottom: within the screen, clear of OMORI's portrait, its lines within it",
                    box != null && box[0] >= 60 && box[0] + box[2] <= mc.screen.width - 60 && box[1] + box[3] <= mc.screen.height && box[4] >= 1
                            && box[5] <= box[2] - 12);
        });
        for (var other : new com.omori.omorimod.followup.FollowUp[]{attackAgain, finalStrike}) {
            step(2, () -> {
                int[] at = SkillWheelScreen.bubbleOffsetForTests(other);
                ((SkillWheelScreen) mc.screen).pointForTests(at[0], at[1]);
            });
            step(3, () -> screenshot("omoritest_followups_wheel_pointed_" + other.id() + ".png"));
        }
        step(2, () -> {
            int[] at = SkillWheelScreen.bubbleOffsetForTests(trip);
            ((SkillWheelScreen) mc.screen).pointForTests(at[0], at[1]);
        });
        commands(1, "emotion @s happy");
        step(4, () -> ((SkillWheelScreen) mc.screen).select(SkillWheelScreen.FOLLOW_UPS + trip.ordinal()));
        serverCheck(5, "HAPPY: its second bubble is TRICKSHOT then (6 ENERGY); chosen with 4: refused", player -> com.omori.omorimod.followup.FollowUps.armed(player) == null);
        step(1, () -> {
            check("...its wheel still open (\"Not enough ENERGY!\")", mc.screen instanceof SkillWheelScreen);
            screenshot("omoritest_followups_wheel_refused_energy.png");
        });
        step(1, () -> press(GLFW.GLFW_KEY_5));
        serverUntil(10, "ATTACK AGAIN chosen (key 5): ready; its ENERGY not taken until it happens", player ->
                com.omori.omorimod.followup.FollowUps.armed(player) == attackAgain && OmoriBattle.energy(player) == 4);
        step(3, () -> check("...its wheel closed, its client told", mc.screen == null && com.omori.omorimod.network.FollowUpStatePayload.armed() == attackAgain));
        step(12, () -> screenshot("omoritest_followups_ready_hud.png"));
        step(1, () -> mc.setScreen(new SkillWheelScreen()));
        step(6, () -> screenshot("omoritest_followups_wheel_ready.png"));
        step(1, () -> press(GLFW.GLFW_KEY_5));
        serverUntil(10, "chosen again: put away", player -> com.omori.omorimod.followup.FollowUps.armed(player) == null);
        step(3, () -> {
            if (mc.screen != null) {
                mc.setScreen(null);
            }
        });
        serverCheck(2, "(ready again)", player -> com.omori.omorimod.followup.FollowUps.armForTests(player, attackAgain));
        serverCheck(2, "(its fight over)", player -> {
            OmoriBattle.endCombatForTests(player);
            return true;
        });
        serverUntil(10, "its fight over (its ENERGY bar gone): what it had ready is put away", player -> com.omori.omorimod.followup.FollowUps.armed(player) == null);
        step(3, () -> check("...its client told", com.omori.omorimod.network.FollowUpStatePayload.armed() == null));
        step(1, () -> noChat = false);

        section("followups.attack_again");
        // (What each of its cuts is dealt as, before anything is made of it: a skill's hit on the husk, as asked of the game.)
        List<Float> againDealt = java.util.Collections.synchronizedList(new ArrayList<>());
        step(1, () -> net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, false,
                net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent.class, event -> {
                    if (event.getEntity() instanceof Husk && event.getSource().is(com.omori.omorimod.skill.OmoriDamageTypes.SKILL)) {
                        againDealt.add(event.getOriginalAmount());
                    }
                }));
        commands(1, "class @s omori", "gamemode creative", "difficulty normal", "time set noon", "effect clear @s", "emotion @s neutral", "charm @s equip none",
                "mari reset", "omoriexp @s level 30", "omoriknife set shiny_knife", "followup stage unlocked", arena, "kill @e[type=husk,distance=..40]",
                "kill @e[type=iron_golem,distance=..40]", "execute in minecraft:overworld run fill 994 -60 996 1007 -56 1012 air",
                "summon minecraft:husk 1000.5 -60 1002.6 {" + still + "}");
        step(20, () -> {
            if (mc.screen != null) {
                mc.setScreen(null);
            }
            mc.options.hideGui = true;
            mc.gui.getChat().clearMessages(false);
            cameraAt(new Vec3(1004.3, -58.5, 1001.2), new Vec3(1000.5, -59.0, 1001.6));
        });
        commands(1, "followup energy 5");
        serverCheck(5, "(ATTACK AGAIN ready, 5 ENERGY)", player -> com.omori.omorimod.followup.FollowUps.armForTests(player, attackAgain));
        serverCheck(5, "its knife hit lands on the husk: ATTACK AGAIN (3 of its ENERGY taken: 2 left), no longer ready", player -> {
            Husk husk = followUpHusk(player);
            if (husk == null) {
                return false;
            }
            was[0] = husk.position();
            was[1] = null;
            husk.invulnerableTime = 0;
            fullSwing(player);
            player.attack(husk);
            heart[0] = husk.getHealth();
            againDealt.clear();
            // (Where it is just before the last of the two cuts: only that one knocks it back.)
            com.omori.omorimod.skill.SkillEffects.later(com.omori.omorimod.followup.FollowUps.AGAIN_CUTS[1] - 2, () -> was[1] = husk.position());
            return com.omori.omorimod.followup.FollowUps.running(player) == attackAgain && com.omori.omorimod.followup.FollowUps.armed(player) == null
                    && OmoriBattle.energy(player) == 2 && heart[0] < 400;
        });
        until(10, "its avatar cutting twice more; OMORI's own ATTACK AGAIN over its target", () ->
                com.omori.omorimod.client.FollowUpClient.actForTests(mc.player) == com.omori.omorimod.network.FollowUpActPayload.ATTACK_AGAIN
                        && com.omori.omorimod.client.SkillAnimations.shownForTests().contains("attack_again ffffffff"));
        for (int i = 1; i <= 8; i++) {
            int shot = i;
            step(i == 1 ? 1 : 3, () -> screenshot("omoritest_followups_again_" + shot + ".png"));
        }
        serverCheck(12, "two more cuts landed, each (ATK x 2 + LUCK) less 30% (the user's) as a skill's hit; its target where it was hit until the last of"
                + " them, which knocks it back as any hit does; over", player -> {
            Husk husk = followUpHusk(player);
            float took = heart[0] - husk.getHealth();
            // (OMORI's own ATTACK AGAIN's, and what is left of it: "puedes reducir un 30% el daño del attack again".)
            double whole = player.getAttributeValue(Attributes.ATTACK_DAMAGE) * 2 + OmoriStats.current(player).luck() / 10, one = whole * 0.7;
            LOGGER.info("[OMORITEST] ATTACK AGAIN: two cuts took {} (one, plain: {}; it was {}); each dealt as {}", took, one, whole, againDealt);
            double before = was[1] == null ? -1 : was[1].subtract(was[0]).horizontalDistance();
            double moved = husk.position().subtract(was[0]).horizontalDistance();
            LOGGER.info("[OMORITEST] ATTACK AGAIN: its target moved {} blocks before the last cut, {} in all", before, moved);
            return took > 2 * one * 0.7 && took < 2 * (one * 1.2 * 1.5 + 2) && com.omori.omorimod.followup.FollowUps.running(player) == null
                    && againDealt.size() == 2 && Math.abs(againDealt.get(0) - one) < 0.01 && Math.abs(againDealt.get(1) - one) < 0.01
                    && before >= 0 && before < 0.3 && moved > 0.8 && moved < 2.8;
        });
        serverCheck(2, "another knife hit with nothing ready: just its hit", player -> {
            Husk husk = followUpHusk(player);
            husk.invulnerableTime = 0;
            fullSwing(player);
            player.attack(husk);
            return com.omori.omorimod.followup.FollowUps.running(player) == null && OmoriBattle.energy(player) == 2;
        });
        serverCheck(2, "ready, but with 2 ENERGY when its hit lands: nothing happens", player -> {
            Husk husk = followUpHusk(player);
            com.omori.omorimod.followup.FollowUps.armForTests(player, attackAgain);
            husk.invulnerableTime = 0;
            fullSwing(player);
            player.attack(husk);
            return com.omori.omorimod.followup.FollowUps.running(player) == null && OmoriBattle.energy(player) == 2;
        });
        serverUntil(10, "...and it is put away (not ENERGY enough for it)", player -> com.omori.omorimod.followup.FollowUps.armed(player) == null);
        commands(1, "omoriknife set red_knife", "followup energy 3", "execute as @e[type=husk,tag=fu,limit=1] run tp @s 1000.5 -60 1002.6 180 0");
        serverCheck(5, "(ready again, its knife the RED KNIFE)", player -> com.omori.omorimod.followup.FollowUps.armForTests(player, attackAgain));
        serverCheck(2, "(its hit: all 3 of its ENERGY taken)", player -> {
            Husk husk = followUpHusk(player);
            husk.invulnerableTime = 0;
            fullSwing(player);
            player.attack(husk);
            return com.omori.omorimod.followup.FollowUps.running(player) == attackAgain && OmoriBattle.energy(player) == 0;
        });
        until(10, "with the RED KNIFE its two cuts are red", () -> com.omori.omorimod.client.SkillAnimations.shownForTests()
                .contains("attack_again " + Integer.toHexString(com.omori.omorimod.item.KnifeKind.RED.slashTint())));
        step(4, () -> screenshot("omoritest_followups_again_red.png"));
        step(26, () -> { });
        commands(1, "omoriknife set shiny_knife", "kill @e[type=husk,distance=..40]");

        section("followups.trip");
        // TRIP as OMORI has it at its best (the user's: "asegurate usar los effectos visuales de la version mejorada de trip que se
        // desbloque late game en el juego original": Skills.json 51, TRIP (3)): animation 289 TRIP BIG (BA_trip as it begins;
        // on its frame 6 its solid hit and the screen's shake), 60 frames after it began animation 219 "Stat Down Enemy"
        // (BA_stat_down3, then [BA]stat_down); and thrown three blocks further than it was (the user's): about seven.
        List<String> tripSounds = new ArrayList<>();
        boolean[] tripHeard = {false};
        int[] blowsBefore = {0};
        step(1, () -> net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.client.event.sound.PlaySoundEvent event) -> {
                    var sound = event.getOriginalSound();
                    String path = sound == null ? "" : sound.getLocation().getPath();
                    if (tripHeard[0] && (path.startsWith("battle.trip") || path.startsWith("battle.stat_down") || path.equals("something.se.ba_basic_attack_solid"))
                            && sound.resolve(mc.getSoundManager()) != null) {
                        tripSounds.add(path + (sound.getSound() == net.minecraft.client.sounds.SoundManager.EMPTY_SOUND ? " (no file)" : ""));
                    }
                }));
        commands(1, "class @s omori", "gamemode creative", "difficulty normal", "time set noon", "effect clear @s", "emotion @s neutral", "charm @s equip none",
                "mari reset", "omoriexp @s level 30", "omoriknife set shiny_knife", "followup stage unlocked", arena, "kill @e[type=husk,distance=..40]",
                "execute in minecraft:overworld run fill 994 -60 996 1007 -56 1014 air", "summon minecraft:husk 1000.5 -60 1003.7 {" + still + "}");
        step(20, () -> {
            if (mc.screen != null) {
                mc.setScreen(null);
            }
            mc.options.hideGui = true;
            mc.gui.getChat().clearMessages(false);
            cameraAt(new Vec3(1005.2, -58.3, 1003.2), new Vec3(1000.5, -59.0, 1003.6));
            tripSounds.clear();
            tripHeard[0] = true;
            blowsBefore[0] = com.omori.omorimod.client.CameraShake.blowsForTests();
            float[] omoris = com.omori.omorimod.client.CameraShake.blowMovesForTests();
            LOGGER.info("[OMORITEST] (blows so far {}, the last one's moves {})", blowsBefore[0], java.util.Arrays.toString(omoris));
        });
        commands(1, "followup energy 4");
        serverCheck(5, "NEUTRAL with 4 ENERGY: TRIP chosen (it takes 3 while NEUTRAL), a husk 3 blocks before it", player -> {
            Husk husk = followUpHusk(player);
            if (husk == null) {
                return false;
            }
            was[0] = husk.position();
            was[1] = player.position();
            heart[0] = husk.getHealth();
            // (Its own way, as from its wheel: refused if it can't be.)
            com.omori.omorimod.followup.FollowUps.choose(player, trip);
            return EmotionUtil.get(player) == Emotion.NEUTRAL && trip.energy(player) == 3
                    && com.omori.omorimod.followup.FollowUps.armed(player) == trip && husk.distanceTo(player) < com.omori.omorimod.followup.FollowUps.TRIP_NEAR;
        });
        serverUntil(5, "someone within 4 blocks: TRIP happens at once (3 of its ENERGY taken: 1 left), OMORI running at it", player ->
                com.omori.omorimod.followup.FollowUps.running(player) == trip && OmoriBattle.energy(player) == 1 && com.omori.omorimod.followup.FollowUps.armed(player) == null);
        until(10, "its avatar running at it to shove it; OMORI's own TRIP over its target", () ->
                com.omori.omorimod.client.FollowUpClient.actForTests(mc.player) == com.omori.omorimod.network.FollowUpActPayload.TRIP
                        && com.omori.omorimod.client.SkillAnimations.shownForTests().contains("trip ffffffff"));
        for (int i = 1; i <= 7; i++) {
            int shot = i;
            step(i == 1 ? 1 : 2, () -> screenshot("omoritest_followups_trip_" + shot + ".png"));
        }
        serverCheck(4, "its shove landed: (ATK + LUCK) as a skill's hit, a stage sadder (SAD), its SPEED greatly down", player -> {
            Husk husk = followUpHusk(player);
            float took = heart[0] - husk.getHealth();
            double one = player.getAttributeValue(Attributes.ATTACK_DAMAGE) + OmoriStats.current(player).luck() / 10;
            LOGGER.info("[OMORITEST] TRIP: its shove took {} (plain: {}), it feels {}", took, one, EmotionUtil.get(husk));
            return took > one * 0.7 && took < one * 1.2 * 1.5 + 2 && EmotionUtil.get(husk) == Emotion.SAD && husk.hasEffect(ModEffects.SPEED_DOWN);
        });
        // (Seen on its own client: with the test's camera off it, its client tells the server nothing of where it goes.)
        step(1, () -> {
            double ran = mc.player.position().distanceTo(was[1]);
            LOGGER.info("[OMORITEST] TRIP: OMORI ran {} blocks at it", ran);
            check("...OMORI ran up to it", ran > 0.8 && ran < 3.4);
            // Its blow on its player's own screen as on OMORI's (TRIP BIG's "ft_doShake": as hard as they come, 255; speed
            // 100; 5 frames; OMORI's vertical shake): its picture knocked down 25, 48, 28 and 9 of its 480 pixels, and back.
            float[] moves = com.omori.omorimod.client.CameraShake.blowMovesForTests();
            LOGGER.info("[OMORITEST] TRIP: its blow moves OMORI's screen {} (the view was turned up to {} degrees by it)", java.util.Arrays.toString(moves),
                    com.omori.omorimod.client.CameraShake.blowMostForTests());
            check("...its blow knocks its view down and back as it does OMORI's screen (25, 48, 28, 9 pixels of its 480, four frames)",
                    com.omori.omorimod.client.CameraShake.blowsForTests() == blowsBefore[0] + 1 && moves.length == 5 && Math.abs(moves[0] - 25.4F) < 0.5F
                            && Math.abs(moves[1] - 48.3F) < 0.5F && Math.abs(moves[2] - 27.7F) < 0.5F && Math.abs(moves[3] - 9.2F) < 0.5F && moves[4] == 0);
            // (From further off, to their side: where it is thrown to.)
            cameraAt(new Vec3(1007.4, -57.2, 1007.3), new Vec3(1000.5, -59.3, 1007.5));
        });
        until(12, "a second after TRIP began: its SPEED's fall over whom it shoved (OMORI's \"Stat Down Enemy\": hands pointing down), where it was thrown to", () ->
                com.omori.omorimod.client.SkillAnimations.shownForTests().contains("stat_down ffffffff"));
        step(1, () -> screenshot("omoritest_followups_trip_thrown.png"));
        for (int i = 1; i <= 4; i++) {
            int shot = i;
            step(3, () -> screenshot("omoritest_followups_trip_stat_down_" + shot + ".png"));
        }
        step(8, () -> {
            LOGGER.info("[OMORITEST] TRIP: heard {}", tripSounds);
            tripHeard[0] = false;
            check("heard as in OMORI: BA_trip as it begins, its solid hit as it shoves; then its stat down's two (BA_stat_down3, [BA]stat_down)",
                    tripSounds.equals(List.of("battle.trip", "something.se.ba_basic_attack_solid", "battle.stat_down", "battle.stat_down_enemy")));
        });
        serverCheck(10, "...thrown about seven blocks (three further than it was)", player -> {
            Husk husk = followUpHusk(player);
            double far = husk.position().subtract(was[0]).horizontalDistance();
            LOGGER.info("[OMORITEST] TRIP: thrown {} blocks", far);
            return far > 6.4 && far < 8.2 && com.omori.omorimod.followup.FollowUps.running(player) == null;
        });
        commands(1, "kill @e[type=husk,distance=..40]", arena, "followup energy 6");
        serverCheck(5, "TRIP ready with nobody near: it waits", player -> com.omori.omorimod.followup.FollowUps.armForTests(player, trip)
                && com.omori.omorimod.followup.FollowUps.running(player) == null);
        step(3, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
            noChat = true;
        });
        step(10, () -> {
            check("its client: TRIP ready, with how long it still waits (under its ENERGY bar)", com.omori.omorimod.network.FollowUpStatePayload.armed() == trip
                    && com.omori.omorimod.network.FollowUpStatePayload.armedLeftMs() > 2000);
            screenshot("omoritest_followups_trip_waiting.png");
            noChat = false;
        });
        serverCheck(com.omori.omorimod.followup.FollowUps.TRIP_WAITS, "five seconds and nobody came: put away, its ENERGY kept", player ->
                com.omori.omorimod.followup.FollowUps.armed(player) == null && OmoriBattle.energy(player) == 6);
        serverCheck(1, "not done to \"Mari?\", nor to its own pets, nor to itself (to anyone else, yes)", player -> {
            var wolf = net.minecraft.world.entity.EntityType.WOLF.create(player.serverLevel());
            var zombie = net.minecraft.world.entity.EntityType.ZOMBIE.create(player.serverLevel());
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            if (wolf == null || zombie == null) {
                return false;
            }
            wolf.tame(player);
            return !com.omori.omorimod.followup.FollowUps.foe(player, wolf) && !com.omori.omorimod.followup.FollowUps.foe(player, player)
                    && (mari == null || !com.omori.omorimod.followup.FollowUps.foe(player, mari)) && com.omori.omorimod.followup.FollowUps.foe(player, zombie);
        });
        // Feeling anything but NEUTRAL, TRIP takes 6 as it did (3 "cuando omori este en neutral exclusivamente"). (SAD: a HAPPY
        // OMORI has other follow-ups altogether, followup/HappyFollowUps.)
        commands(1, "emotion @s sad", "followup energy 5", "kill @e[type=husk,distance=..40]", arena);
        serverCheck(5, "SAD with 5 ENERGY: TRIP can't be chosen (it takes 6 now: \"Not enough ENERGY!\")", player -> {
            com.omori.omorimod.followup.FollowUps.choose(player, trip);
            LOGGER.info("[OMORITEST] TRIP while {}: takes {}, why not: {}", EmotionUtil.get(player), trip.energy(player),
                    com.omori.omorimod.followup.FollowUps.why(player, trip));
            return EmotionUtil.get(player) == Emotion.SAD && trip.energy(player) == 6 && com.omori.omorimod.followup.FollowUps.armed(player) == null
                    && "no_energy".equals(com.omori.omorimod.followup.FollowUps.why(player, trip));
        });
        commands(1, "followup energy 6");
        serverCheck(5, "...with 6: chosen", player -> {
            com.omori.omorimod.followup.FollowUps.choose(player, trip);
            return com.omori.omorimod.followup.FollowUps.armed(player) == trip;
        });
        // (Looking away from whom it will trip, west: it comes from the south.)
        commands(1, "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 90 0", "summon minecraft:husk 1000.5 -60 1003.7 {" + still + "}");
        serverUntil(10, "...someone near: TRIP happens, all 6 of its ENERGY taken", player ->
                com.omori.omorimod.followup.FollowUps.running(player) == trip && OmoriBattle.energy(player) == 0);
        until(10, "...its body turned to face whom it trips (south), though its player looks west", () -> {
            float faces = com.omori.omorimod.client.FollowUpClient.facesForTests(mc.player);
            LOGGER.info("[OMORITEST] TRIP: its body {} (faces {}), its player looks {}", mc.player.yBodyRot, faces, mc.player.getYRot());
            return Math.abs(Mth.wrapDegrees(faces)) < 3 && Math.abs(Mth.wrapDegrees(mc.player.yBodyRot - faces)) < 3
                    && Math.abs(Mth.wrapDegrees(mc.player.getYRot() - 90)) < 2;
        });
        serverUntil(40, "(that TRIP over)", player -> com.omori.omorimod.followup.FollowUps.running(player) == null);
        // The other way round: chosen NEUTRAL with 3, it can't wait on once OMORI is HAPPY (its follow-ups are others then).
        commands(1, "kill @e[type=husk,distance=..40]", arena, "emotion @s neutral", "followup energy 3");
        serverCheck(5, "(NEUTRAL with 3 ENERGY: TRIP chosen, nobody near)", player -> {
            com.omori.omorimod.followup.FollowUps.choose(player, trip);
            return com.omori.omorimod.followup.FollowUps.armed(player) == trip;
        });
        commands(1, "emotion @s happy");
        serverUntil(5, "...HAPPY now: put away by itself, nothing taken", player -> com.omori.omorimod.followup.FollowUps.armed(player) == null
                && OmoriBattle.energy(player) == 3);
        commands(1, "emotion @s neutral", "kill @e[type=husk,distance=..40]");

        section("followups.final_strike");
        commands(1, "class @s omori", "gamemode survival", "difficulty normal", "time set noon", "effect clear @s", "emotion @s neutral", "charm @s equip none",
                "mari reset", "omoriexp @s level 30", "omoriknife set shiny_knife", "followup stage unlocked", arena, "kill @e[type=husk,distance=..40]",
                "execute in minecraft:overworld run fill 994 -60 996 1007 -56 1012 air", "summon minecraft:husk 1000.5 -60 1003.6 {" + still + "}");
        step(20, () -> {
            if (mc.screen != null) {
                mc.setScreen(null);
            }
            cameraAt(null, null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = true;
            mc.gui.getChat().clearMessages(false);
        });
        commands(1, "followup energy 10");
        serverCheck(5, "(FINAL STRIKE ready, all 10 ENERGY; as things are, something can hurt it)", player -> {
            player.setHealth(player.getMaxHealth());
            player.invulnerableTime = 0;
            boolean hurt = player.hurt(player.damageSources().generic(), 1);
            return com.omori.omorimod.followup.FollowUps.armForTests(player, finalStrike) && hurt;
        });
        // (Each of its cuts clicked for as its mark is in the middle of its bar, all through: followups.timing is about that.)
        int[] clicking = {0};
        step(1, () -> {
            clicking[0] = 0;
            alongside = () -> strikeClicks("HHHHHHHHHHHHHH", clicking);
        });
        serverCheck(12, "its knife hit lands: FINAL STRIKE (its 10 ENERGY taken); its target's mind off, OMORI held", player -> {
            Husk husk = followUpHusk(player);
            if (husk == null) {
                return false;
            }
            was[0] = husk.position();
            was[1] = player.position();
            husk.invulnerableTime = 0;
            fullSwing(player);
            player.attack(husk);
            heart[0] = husk.getHealth();
            return com.omori.omorimod.followup.FollowUps.running(player) == finalStrike && OmoriBattle.energy(player) == 0 && husk.isNoAi()
                    && com.omori.omorimod.followup.FollowUps.held(player);
        });
        until(10, "its client: a camera of its own to one side of the two, its keys doing nothing; FINAL STRIKE's own cuts over its target", () ->
                com.omori.omorimod.client.FollowUpClient.cameraForTests() && com.omori.omorimod.client.ForestStoryClient.cinematicForTests()
                        && com.omori.omorimod.client.FollowUpClient.locked()
                        && com.omori.omorimod.client.FollowUpClient.actForTests(mc.player) == com.omori.omorimod.network.FollowUpActPayload.FINAL_STRIKE
                        && com.omori.omorimod.client.SkillAnimations.shownForTests().contains("final_strike ffffffff"));
        step(1, () -> mc.options.keyUp.setDown(true));
        serverCheck(6, "meanwhile nothing hurts OMORI, and it hits nothing itself", player -> {
            Husk husk = followUpHusk(player);
            float mine = player.getHealth(), its = husk.getHealth();
            player.invulnerableTime = 0;
            boolean hurt = player.hurt(player.damageSources().generic(), 4);
            fullSwing(player);
            player.attack(husk);
            return !hurt && player.getHealth() == mine && husk.getHealth() == its;
        });
        // (Its knife hit landed from 3 blocks off: it has stepped in on its target as it began, to cut it from right by it.)
        step(3, () -> {
            double apart = mc.level.getEntitiesOfClass(Husk.class, mc.player.getBoundingBox().inflate(10)).stream()
                    .mapToDouble(husk -> husk.position().subtract(mc.player.position()).horizontalDistance()).min().orElse(99);
            LOGGER.info("[OMORITEST] FINAL STRIKE: stepped in to {} blocks from its target (from {})", apart, mc.player.position().distanceTo(was[1]));
            check("it has stepped in on its target: right up against it", apart > 1.2 && apart < 1.9);
            was[1] = mc.player.position();
        });
        int[] waits = {3, 10, 10, 10, 10, 8, 6, 4, 3, 3, 4, 6};
        for (int i = 0; i < waits.length; i++) {
            int shot = i + 1;
            step(waits[i], () -> screenshot("omoritest_followups_final_" + shot + ".png"));
        }
        step(1, () -> check("...held where it was since (its key to go forward down all along)", mc.player.position().distanceTo(was[1]) < 0.3));
        serverUntil(60, "its last cut: over", player -> com.omori.omorimod.followup.FollowUps.running(player) == null);
        step(1, () -> alongside = null);
        serverCheck(1, "...its target's mind back on; FINAL STRIKE's cuts, as many times as hard as it has them (FollowUps.FINAL_STRIKE_TIMES), and every one timed: a quarter more", player -> {
            Husk husk = followUpHusk(player);
            float took = heart[0] - husk.getHealth();
            double times = com.omori.omorimod.followup.FollowUps.FINAL_STRIKE_TIMES, whole = player.getAttributeValue(Attributes.ATTACK_DAMAGE) * 3 * times * 16 / 14 * 1.25;
            int[] fell = com.omori.omorimod.followup.FollowUps.lastStrikeForTests(player);
            LOGGER.info("[OMORITEST] FINAL STRIKE as a follow-up took {} (plain, all timed: {}; the skill's own would be {}); its cuts fell {}", took, whole,
                    whole / times / 1.25, java.util.Arrays.toString(fell));
            return !husk.isNoAi() && took > whole * 0.7 && took < whole * 1.6 && !com.omori.omorimod.followup.FollowUps.held(player)
                    && fell != null && java.util.Arrays.stream(fell).allMatch(how -> how == 1);
        });
        until(10, "its camera back in its head, its keys its own again", () -> !com.omori.omorimod.client.FollowUpClient.cameraForTests()
                && !com.omori.omorimod.client.ForestStoryClient.cinematicForTests() && !com.omori.omorimod.client.FollowUpClient.locked());
        step(8, () -> {
            check("...it goes forward again", mc.player.position().distanceTo(was[1]) > 0.5);
            mc.options.keyUp.setDown(false);
            screenshot("omoritest_followups_final_after.png");
        });
        serverCheck(25, "...its target thrown about four blocks by its last cut", player -> {
            Husk husk = followUpHusk(player);
            double far = husk.position().subtract(was[0]).horizontalDistance();
            LOGGER.info("[OMORITEST] FINAL STRIKE: thrown {} blocks", far);
            return far > 3 && far < 5.2;
        });
        commands(1, "kill @e[type=husk,distance=..40]", "gamemode creative");

        // FINAL STRIKE's cuts timed by its player (the user's: "mientras dure habra una barra central que no tape la animacion
        // en la que vendran deslizandose de izquierda a derecha marcas en el que el jugador debera timear los clicks cuando
        // estas pasen por el centro para acertar cada corte ... si se hace click antes de tiempo el proximo corte fallara ...
        // si no se hace click cuando esta pasa del medio tambien se indica, los golpes fallados solamente haran un 20% del
        // daño original y no podran ser criticos y su damage prop sera gris y ... cada corte del follow up hara un 25% mas daño").
        section("followups.timing");
        int[] strikeCuts = com.omori.omorimod.skill.SkillEffects.finalStrikeCuts();
        final int pending = com.omori.omorimod.followup.StrikeTiming.PENDING, timedHit = com.omori.omorimod.followup.StrikeTiming.HIT,
                tooSoon = com.omori.omorimod.followup.StrikeTiming.EARLY, tooLate = com.omori.omorimod.followup.StrikeTiming.LATE;
        // The count itself first (followup/StrikeTiming: no game in it).
        step(1, () -> {
            var count = new com.omori.omorimod.followup.StrikeTiming(strikeCuts);
            check("its first cut (a tenth of a second after the hit that sets it off) needs no click: timed from the start; the next to judge is the second",
                    count.verdict(0) == timedHit && count.next() == 1 && count.verdict(1) == pending);
            check("a click before that first cut has fallen is nobody's (whoever was hitting away as it began)", count.click(1) == -1 && count.click(3.5F) == -1
                    && count.next() == 1);
            check("a click too soon (before its mark is in the middle): the cut coming is mistimed", count.click(5) == 1 && count.verdict(1) == tooSoon && count.next() == 2);
            var again = new com.omori.omorimod.followup.StrikeTiming(strikeCuts);
            check("a click on its moment: timed (and by how much it was off)", again.click(11.4F) == 1 && again.verdict(1) == timedHit && Math.abs(again.off(1) - 0.4F) < 1e-4);
            check("...the same click twice (a worn mouse) is one", again.click(11.6F) == -1 && again.next() == 2);
            check("...2.5 ticks either side of a cut are its own: 18.5 to 23.5 of the one at 21", !again.open(18.4F) && again.open(18.6F) && again.open(23.4F) && !again.open(23.6F));
            check("...nobody clicks: mistimed once its window is over, and the next is the one after", again.pass(23.4F) == -1 && again.pass(23.6F) == 2
                    && again.verdict(2) == tooLate && again.next() == 3);
            check("...several gone by with no click: all of them mistimed at once", again.pass(46) == 3 && again.next() == 6 && again.verdict(3) == tooLate
                    && again.verdict(4) == tooLate && again.verdict(5) == tooLate);
            check("where its cuts come fast (three ticks apart) a cut's own time is half the way to its neighbours: 1.5 ticks",
                    com.omori.omorimod.followup.StrikeTiming.before(strikeCuts, 10) == 1.5F && com.omori.omorimod.followup.StrikeTiming.after(strikeCuts, 9) == 1.5F
                            && com.omori.omorimod.followup.StrikeTiming.before(strikeCuts, 1) == 2.5F && com.omori.omorimod.followup.StrikeTiming.after(strikeCuts, 13) == 2.5F);
            var soon = new com.omori.omorimod.followup.StrikeTiming(strikeCuts);
            soon.pass(62);
            check("...a second click right after a timed one, before the next cut's time has begun: that next one is mistimed", soon.click(64.2F) == 9
                    && soon.verdict(9) == timedHit && soon.click(65.2F) == 10 && soon.verdict(10) == tooSoon);
            var fast = new com.omori.omorimod.followup.StrikeTiming(strikeCuts);
            fast.pass(62);
            check("...three clicks a tenth and a half of a second apart: the three fast cuts, timed", fast.click(64) == 9 && fast.click(67.2F) == 10 && fast.click(69.8F) == 11
                    && fast.verdict(9) == timedHit && fast.verdict(10) == timedHit && fast.verdict(11) == timedHit && fast.hits() == 4);
            check("the server waits for word of a cut its window and a little more (6 ticks; 5 for a fast one; more for a far player)",
                    com.omori.omorimod.followup.StrikeTiming.waits(strikeCuts, 1, 0) == 6 && com.omori.omorimod.followup.StrikeTiming.waits(strikeCuts, 9, 0) == 5
                            && com.omori.omorimod.followup.StrikeTiming.waits(strikeCuts, 1, 100) == 8 && com.omori.omorimod.followup.StrikeTiming.waits(strikeCuts, 1, 5000) == 12);
        });
        // What its bubble tells it does, in both languages: no more than two lines of its box on the wheel (288 of the screen's
        // units across, OMORI's menu letters): a third would run over its own bubble on a small screen.
        step(1, () -> {
            for (String language : new String[]{"en_us", "es_es"}) {
                try (var in = mc.getResourceManager().open(ResourceLocation.fromNamespaceAndPath("omori", "lang/" + language + ".json"));
                     var reader = new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)) {
                    String tells = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject().get("followup.omori.final_strike.description").getAsString();
                    var lines = mc.font.split(Component.literal(tells).withStyle(style -> style.withFont(com.omori.omorimod.client.OmoriFont.MENU_ID)), 288);
                    LOGGER.info("[OMORITEST] FINAL STRIKE's bubble tells ({}): {} lines, the widest {}: {}", language, lines.size(),
                            lines.stream().mapToInt(mc.font::width).max().orElse(0), tells);
                    check("what FINAL STRIKE's bubble tells it does (" + language + ") tells of the clicks and fits two lines of its box",
                            lines.size() <= 2 && tells.toLowerCase(java.util.Locale.ROOT).contains("clic"));
                } catch (java.io.IOException e) {
                    check("(reading " + language + ")", false);
                }
            }
        });
        // A husk with no armor (what each cut deals is the plain sum), OMORI at level 30 feeling nothing: its attack damage 9.9.
        String unarmored = still.substring(0, still.length() - 1) + ",{id:\"minecraft:generic.armor\",base:0}]";
        commands(1, "class @s omori", "gamemode survival", "difficulty normal", "time set noon", "effect clear @s", "emotion @s neutral", "charm @s equip none",
                "mari reset", "omoriexp @s level 30", "omoriknife set shiny_knife", "followup stage unlocked", arena, "kill @e[type=husk,distance=..40]",
                "execute in minecraft:overworld run fill 994 -60 996 1007 -56 1012 air", "summon minecraft:husk 1000.5 -60 1003.6 {" + unarmored + "}");
        step(20, () -> {
            if (mc.screen != null) {
                mc.setScreen(null);
            }
            cameraAt(null, null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
            mc.gui.getChat().clearMessages(false);
            noChat = true;
            com.omori.omorimod.client.DamagePopups.forgetSeenForTests();
        });
        // One FINAL STRIKE played as a player might: its second cut on its moment, the third clicked for too soon, the fourth
        // not at all, the fifth late in its window, the sixth early in it, and so on; one of its three fastest let go by.
        String plan = " HelhbHlHHHlHH";
        int[] fall = {1, 1, 2, 2, 1, 1, 1, 2, 1, 1, 1, 2, 1, 1};
        int[] verdicts = {timedHit, timedHit, tooSoon, tooLate, timedHit, timedHit, timedHit, tooLate, timedHit, timedHit, timedHit, tooLate, timedHit, timedHit};
        int[] played = {0};
        commands(1, "followup energy 10");
        serverCheck(5, "(FINAL STRIKE ready; a husk with no armor before OMORI)", player -> {
            Husk husk = followUpHusk(player);
            strikeListen();
            return husk != null && husk.getAttributeValue(Attributes.ARMOR) == 0 && com.omori.omorimod.followup.FollowUps.armForTests(player, finalStrike);
        });
        step(1, () -> {
            played[0] = 0;
            alongside = () -> strikeClicks(plan, played);
        });
        serverCheck(2, "its knife hit lands: FINAL STRIKE", player -> {
            Husk husk = followUpHusk(player);
            husk.invulnerableTime = 0;
            fullSwing(player);
            player.attack(husk);
            STRIKE_HITS.clear();
            heart[0] = husk.getHealth();
            was[0] = husk.position();
            return com.omori.omorimod.followup.FollowUps.running(player) == finalStrike;
        });
        until(10, "its bar is up: across the lower part of the screen, in the middle of it, clear of the two of them (they are about the screen's middle)", () -> {
            int[] bar = com.omori.omorimod.client.StrikeBar.drawnForTests();
            int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
            if (bar != null) {
                LOGGER.info("[OMORITEST] FINAL STRIKE's bar: {} x {} at {}, {} of a {} x {} screen", bar[2], bar[3], bar[0], bar[1], w, h);
            }
            return bar != null && Math.abs(bar[0] + bar[2] / 2.0 - w / 2.0) <= 1 && bar[1] - 21 > h * 0.7 && bar[1] + bar[3] <= h - 22 && bar[0] > 0
                    && com.omori.omorimod.client.FollowUpClient.cameraForTests();
        });
        // (Pictures of it: its first marks coming; one crossed out, clicked for too soon; one gone by with no click; one
        // caught; its three fastest; its last, the big slash's.)
        // (Each a moment after a click, never right before one: taking a picture holds the game up for a tick or so, and what
        // is clicked meanwhile is clicked late.)
        float[] shotsAt = {6, 11.7F, 17.7F, 22, 31.8F, 38.7F, 50.7F, 57, 67.6F, 78.6F, 84};
        for (float at : shotsAt) {
            until(40, "(" + at + " ticks in)", () -> com.omori.omorimod.client.StrikeBar.timeForTests() >= at
                    || com.omori.omorimod.client.StrikeBar.timingForTests() == null);
            step(1, () -> screenshot("omoritest_timing_" + String.format(java.util.Locale.ROOT, "%04.1f", at).replace('.', '_') + ".png"));
        }
        step(1, () -> {
            var count = com.omori.omorimod.client.StrikeBar.timingForTests();
            int[] got = new int[strikeCuts.length];
            for (int i = 0; count != null && i < got.length; i++) {
                got[i] = count.verdict(i);
            }
            LOGGER.info("[OMORITEST] FINAL STRIKE's cuts as its client timed them: {}", java.util.Arrays.toString(got));
            check("each cut as it was clicked for: timed, too soon (the third), not at all (the fourth, the eighth, the twelfth)", java.util.Arrays.equals(got, verdicts));
        });
        serverUntil(60, "its last cut: over", player -> com.omori.omorimod.followup.FollowUps.running(player) == null);
        step(1, () -> alongside = null);
        serverCheck(1, "the server dealt each cut as it was timed, in turn: a timed one a quarter more than a cut dealt, a mistimed one a fifth of it and never"
                + " critical; its last, three cuts' worth", player -> {
            int[] fell = com.omori.omorimod.followup.FollowUps.lastStrikeForTests(player);
            double cut = player.getAttributeValue(Attributes.ATTACK_DAMAGE) * 3 * com.omori.omorimod.followup.FollowUps.FINAL_STRIKE_TIMES / 14;
            boolean ok = java.util.Arrays.equals(fell, fall) && STRIKE_HITS.size() == strikeCuts.length;
            StringBuilder said = new StringBuilder();
            double total = 0;
            for (int i = 0; i < STRIKE_HITS.size() && i < fall.length; i++) {
                float[] hit = STRIKE_HITS.get(i);
                double plain = cut * (i == fall.length - 1 ? 3 : 1) * (fall[i] == 1 ? 1.25 : 0.2);
                boolean varied = hit[0] >= plain * 0.8 - 1e-3 && hit[0] <= plain * 1.2 + 1e-3;
                boolean critical = hit[0] >= plain * 0.8 * 1.5 + 2 - 1e-3 && hit[0] <= plain * 1.2 * 1.5 + 2 + 1e-3;
                ok &= hit[1] == (fall[i] == 2 ? 1 : 0) && (varied || fall[i] == 1 && critical);
                total += hit[0];
                said.append(String.format(java.util.Locale.ROOT, " %.2f%s(%.2f)", hit[0], hit[1] == 1 ? "g" : critical && !varied ? "!" : "", plain));
            }
            Husk husk = followUpHusk(player);
            LOGGER.info("[OMORITEST] FINAL STRIKE's cuts fell {}: took{} = {} (its HEART: {}; a cut: {}; all timed would be {})", java.util.Arrays.toString(fell), said,
                    total, heart[0] - (husk == null ? 0 : husk.getHealth()), cut, cut * 16 * 1.25);
            return ok && husk != null && Math.abs(heart[0] - husk.getHealth() - total) < 0.01;
        });
        step(1, () -> {
            int grey = com.omori.omorimod.client.DamagePopups.seenForTests(com.omori.omorimod.popup.Popup.HP_WEAK);
            int red = com.omori.omorimod.client.DamagePopups.seenForTests(com.omori.omorimod.popup.Popup.HP_DAMAGE)
                    + com.omori.omorimod.client.DamagePopups.seenForTests(com.omori.omorimod.popup.Popup.HP_CRITICAL);
            LOGGER.info("[OMORITEST] damage shown: {} in grey, {} in red", grey, red);
            check("its client: what the four mistimed cuts dealt shown in grey, the ten timed ones in red (and the knife hit that set it off)", grey == 4 && red == 11);
        });
        until(30, "its bar gone with it", () -> com.omori.omorimod.client.StrikeBar.timingForTests() == null && com.omori.omorimod.client.StrikeBar.drawnForTests() == null);
        serverCheck(20, "...its target thrown about four blocks by its last cut, as ever (clicked for a moment after it, it fell on it already thrown)", player -> {
            Husk husk = followUpHusk(player);
            double far = husk == null ? -1 : husk.position().subtract(was[0]).horizontalDistance();
            LOGGER.info("[OMORITEST] FINAL STRIKE, its cuts timed: thrown {} blocks", far);
            return far > 3 && far < 5.2;
        });
        // Never critical: a MANIC OMORI with the GLADIOLUS HAIRBAND (LUCK 60: three hits in five critical) that clicks for none.
        commands(1, "kill @e[type=husk,distance=..40]", arena, "summon minecraft:husk 1000.5 -60 1003.6 {" + unarmored + "}", "emotion @s manic",
                "charm @s equip gladiolus_hairband", "followup energy 10");
        step(10, com.omori.omorimod.client.DamagePopups::forgetSeenForTests);
        serverCheck(5, "(MANIC, LUCK 60, HIT 85)", player -> {
            strikeListen();
            LOGGER.info("[OMORITEST] (MANIC with the GLADIOLUS HAIRBAND: LUCK {}, HIT {})", OmoriStats.current(player).luck(), OmoriStats.current(player).hit());
            return followUpHusk(player) != null && near(OmoriStats.current(player).luck(), 60) && near(OmoriStats.current(player).hit(), 85);
        });
        // (Done to it outright: a MANIC OMORI has FRENZY in FINAL STRIKE's place on its wheel, followup/HappyFollowUps; its
        // LUCK is what this is about.)
        serverUntil(40, "FINAL STRIKE, and nothing clicked for", player -> {
            Husk husk = followUpHusk(player);
            if (com.omori.omorimod.followup.FollowUps.running(player) != finalStrike) {
                husk.invulnerableTime = 0;
                STRIKE_HITS.clear();
                heart[0] = husk.getHealth();
                was[0] = husk.position();
                com.omori.omorimod.followup.FollowUps.finalStrikeForTests(player, husk);
            }
            return com.omori.omorimod.followup.FollowUps.running(player) == finalStrike;
        });
        until(110, "(its fastest marks going by, nobody clicking)", () -> com.omori.omorimod.client.StrikeBar.timeForTests() >= 71
                || com.omori.omorimod.client.StrikeBar.timingForTests() == null);
        step(1, () -> screenshot("omoritest_timing_none.png"));
        serverUntil(80, "its last cut: over", player -> com.omori.omorimod.followup.FollowUps.running(player) == null);
        serverCheck(1, "every cut but its first mistimed: a fifth of a cut each, not one of them critical for all its LUCK (the ones that MISS: nothing)", player -> {
            int[] fell = com.omori.omorimod.followup.FollowUps.lastStrikeForTests(player);
            double cut = player.getAttributeValue(Attributes.ATTACK_DAMAGE) * (3 + 3) * com.omori.omorimod.followup.FollowUps.FINAL_STRIKE_TIMES / 14;
            boolean ok = fell != null && fell[0] == 1;
            for (int i = 1; fell != null && i < fell.length; i++) {
                ok &= fell[i] == 2;
            }
            int grey = 0;
            StringBuilder said = new StringBuilder();
            for (int i = 0; i < STRIKE_HITS.size(); i++) {
                float[] hit = STRIKE_HITS.get(i);
                said.append(String.format(java.util.Locale.ROOT, " %.2f%s", hit[0], hit[1] == 1 ? "g" : ""));
                if (hit[1] == 1) {
                    grey++;
                    // (A fifth of a cut, a fifth more or less; only the last to land may be the last cut, three cuts' worth. A
                    // critical one would be half as much again and 2 more: over what any plain one can be.)
                    boolean plain = hit[0] >= cut * 0.2 * 0.8 - 1e-3 && hit[0] <= cut * 0.2 * 1.2 + 1e-3;
                    boolean big = i == STRIKE_HITS.size() - 1 && hit[0] >= cut * 0.2 * 3 * 0.8 - 1e-3 && hit[0] <= cut * 0.2 * 3 * 1.2 + 1e-3;
                    ok &= plain || big;
                }
            }
            LOGGER.info("[OMORITEST] FINAL STRIKE with nothing clicked: fell {}; took{} (a cut: {}; a mistimed one {} to {}, its last up to {})",
                    java.util.Arrays.toString(fell), said, cut, cut * 0.2 * 0.8, cut * 0.2 * 1.2, cut * 0.2 * 3 * 1.2);
            return ok && grey >= 6;
        });
        step(1, () -> {
            int grey = com.omori.omorimod.client.DamagePopups.seenForTests(com.omori.omorimod.popup.Popup.HP_WEAK);
            int missed = com.omori.omorimod.client.DamagePopups.seenForTests(com.omori.omorimod.popup.Popup.MISS);
            LOGGER.info("[OMORITEST] damage shown: {} in grey, {} MISS", grey, missed);
            check("its client: every mistimed cut that landed shown in grey", grey >= 6 && grey <= 13);
        });
        serverCheck(20, "...its target thrown about four blocks all the same, on its last cut's own tick (what that cut dealt came after, mistimed)", player -> {
            Husk husk = followUpHusk(player);
            double far = husk == null ? -1 : husk.position().subtract(was[0]).horizontalDistance();
            LOGGER.info("[OMORITEST] FINAL STRIKE with nothing clicked: thrown {} blocks", far);
            return far > 3 && far < 5.2;
        });
        commands(1, "kill @e[type=husk,distance=..40]", "emotion @s neutral", "charm @s equip none", "gamemode creative");
        step(5, () -> noChat = false);

        // FINAL STRIKE's target held where it is, whatever comes at it from outside (the user's, after playing it on a test
        // player with Wardens about: "aunque omori no se mueve del sitio si que su objetivo puede ser movido por una fuerza
        // externa y no he podido probar si el glitch de las animaciones le afecta a el o no"): a test player (which the server
        // itself moves: nothing held it), a mob, and a client's own player (this one: held by its own client, and whatever it
        // was doing as it began is nothing to it either).
        section("followups.held");
        int strikeLast = com.omori.omorimod.skill.SkillEffects.finalStrikeLastCut();
        net.minecraft.world.entity.LivingEntity[] done = {null};
        // {its motion's time on this client, this client's own player x, y, z, on the floor, whom it is done to as seen here x, y, z}
        List<double[]> watched = new ArrayList<>();
        for (boolean mob : new boolean[]{false, true}) {
            String whom = mob ? "a husk" : "a test player";
            commands(1, "class @s omori", "gamemode survival", "difficulty normal", "time set noon", "effect clear @s", "emotion @s neutral", "charm @s equip none",
                    "mari reset", "omoriexp @s level 30", "omoriknife set shiny_knife", "followup stage unlocked", "testplayer remove", "kill @e[type=husk,distance=..60]",
                    "execute in minecraft:overworld run fill 990 -60 992 1012 -54 1014 air", "followup energy 10", arena);
            if (mob) {
                commands(1, "summon minecraft:husk 1000.5 -60 1003.6 {" + still + "}");
            }
            step(20, () -> {
                if (mc.screen != null) {
                    mc.setScreen(null);
                }
                cameraAt(null, null);
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.hideGui = true;
                mc.gui.getChat().clearMessages(false);
                noChat = true;
                watched.clear();
            });
            serverCheck(4, "(" + whom + " before OMORI; FINAL STRIKE ready)", player -> {
                done[0] = mob ? followUpHusk(player) : com.omori.omorimod.testplayer.TestPlayers.put(player.serverLevel(), new Vec3(1000.5, -60, 1003.6), 180, 1024, false);
                heldListen();
                heldTick = -1;
                return done[0] != null && com.omori.omorimod.followup.FollowUps.armForTests(player, finalStrike);
            });
            serverCheck(20, "its knife hit lands on " + whom + ": FINAL STRIKE done to it", player -> {
                was[0] = done[0].position();
                done[0].invulnerableTime = 0;
                fullSwing(player);
                player.attack(done[0]);
                HELD_TARGET.clear();
                HELD_CASTER.clear();
                heldTarget = done[0];
                heldCaster = player;
                heldForces = true;
                heldTick = 0;
                return com.omori.omorimod.followup.FollowUps.running(player) == finalStrike;
            });
            step(1, () -> alongside = () -> {
                var there = mob ? mc.level.getEntitiesOfClass(Husk.class, mc.player.getBoundingBox().inflate(30)).stream().findFirst().orElse(null)
                        : clientPlayerNamed(mc, "Test1");
                float time = com.omori.omorimod.client.FollowUpClient.timeForTests(mc.player);
                if (there != null && time >= 0) {
                    watched.add(new double[]{time, mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.onGround() ? 1 : 0, there.getX(), there.getY(), there.getZ()});
                }
            });
            // (Pictures of it as things come at it.)
            for (int at : new int[]{14, 26, 50, 60}) {
                until(60, "(" + at + " ticks in)", () -> com.omori.omorimod.client.FollowUpClient.timeForTests(mc.player) >= at
                        || com.omori.omorimod.client.FollowUpClient.timeForTests(mc.player) < 0);
                step(1, () -> screenshot("omoritest_held_" + (mob ? "husk" : "test") + "_" + at + ".png"));
            }
            serverUntil(140, "its last cut: over", player -> com.omori.omorimod.followup.FollowUps.running(player) == null);
            step(1, () -> {
                alongside = null;
                heldForces = false;
            });
            serverCheck(25, whom + ": thrown as a sonic boom throws, in an explosion, knocked back, shoved as by a piston, pushed on and on: it is where it was"
                    + " through all of FINAL STRIKE's cuts; then its last cut throws it its four blocks", player -> {
                double[] target = heldStrayed(HELD_TARGET, was[0], 1, strikeLast - 2);
                // (OMORI itself: where it has stepped in to, from then on.)
                Vec3 stepped = heldWas(HELD_CASTER, com.omori.omorimod.followup.FollowUps.FINAL_STRIKE_STEPS_IN + 4);
                double[] caster = stepped == null ? new double[]{99, 99}
                        : heldStrayed(HELD_CASTER, stepped, com.omori.omorimod.followup.FollowUps.FINAL_STRIKE_STEPS_IN + 4, strikeLast + 10);
                double thrown = done[0].position().subtract(was[0]).horizontalDistance();
                LOGGER.info(String.format(java.util.Locale.ROOT, "[OMORITEST] held, %s (the server's own count): the furthest it got from where it was through its cuts:"
                        + " %.3f along the ground, %.3f up; OMORI itself, once stepped in: %.3f along, %.3f up; thrown by its last cut: %.2f blocks", whom,
                        target[0], target[1], caster[0], caster[1], thrown));
                heldTick = -1;
                return target[0] < 0.01 && target[1] < 0.01 && caster[0] < 0.1 && caster[1] < 0.05 && thrown > 3 && thrown < 5.2;
            });
            step(1, () -> {
                double along = 0, up = -99, own = 0, ownUp = -99;
                double[] first = null, mine = null;
                for (double[] at : watched) {
                    if (at[0] >= 1 && at[0] <= strikeLast - 3) {
                        first = first == null ? at : first;
                        along = Math.max(along, Math.hypot(at[5] - first[5], at[7] - first[7]));
                        up = Math.max(up, at[6] - first[6]);
                    }
                    if (at[0] >= com.omori.omorimod.followup.FollowUps.FINAL_STRIKE_STEPS_IN + 4 && at[0] <= strikeLast + 10) {
                        mine = mine == null ? at : mine;
                        own = Math.max(own, Math.hypot(at[1] - mine[1], at[3] - mine[3]));
                        ownUp = Math.max(ownUp, at[2] - mine[2]);
                    }
                }
                LOGGER.info(String.format(java.util.Locale.ROOT, "[OMORITEST] held, %s (as this client sees it): the furthest it was seen from where it was: %.3f along,"
                        + " %.3f up; its own player once stepped in: %.3f along, %.3f up (%d ticks watched)", whom, along, up, own, ownUp, watched.size()));
                check("...and that is what its client sees: " + whom + " still through its cuts, its own OMORI too",
                        first != null && mine != null && along < 0.05 && up < 0.05 && own < 0.05 && ownUp < 0.05);
            });
        }
        // A client's own player it is done to (a test player does it): going to its left in a leap as it begins, its keys held
        // all through (the user's "glitch de las animaciones": what it was doing kept, going on and leaping again), and the
        // same things coming at it from outside.
        List<double[]> ownTrack = new ArrayList<>();
        commands(1, "testplayer remove", "kill @e[type=husk,distance=..60]", "gamemode survival", "effect clear @s", "emotion @s neutral", arena);
        step(20, () -> {
            cameraAt(null, null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            ownTrack.clear();
        });
        serverCheck(4, "(a test player before it, to do FINAL STRIKE to it)", player -> {
            done[0] = com.omori.omorimod.testplayer.TestPlayers.put(player.serverLevel(), new Vec3(1000.5, -60, 1003.6), 180, 1024, false);
            player.setHealth(player.getMaxHealth());
            heldTick = -1;
            return done[0] != null;
        });
        step(5, () -> {
            mc.options.keyLeft.setDown(true);
            mc.options.keyJump.setDown(true);
        });
        serverCheck(5, "FINAL STRIKE done to this client's own player as it goes to its left in a leap: held, nothing of its own to do", player -> {
            com.omori.omorimod.followup.FollowUps.finalStrikeForTests((ServerPlayer) done[0], player);
            HELD_TARGET.clear();
            HELD_CASTER.clear();
            heldTarget = player;
            heldCaster = null;
            heldForces = true;
            heldTick = 0;
            return com.omori.omorimod.followup.FollowUps.running((ServerPlayer) done[0]) == finalStrike && com.omori.omorimod.followup.FollowUps.held(player);
        });
        step(1, () -> {
            LOGGER.info("[OMORITEST] held, this client's own player: FINAL STRIKE begins on it {} over the floor, going {} a tick", mc.player.getY() + 60,
                    mc.player.getDeltaMovement());
            alongside = () -> ownTrack.add(new double[]{com.omori.omorimod.client.FollowUpClient.timeForTests(mc.player), mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                    mc.player.onGround() ? 1 : 0});
        });
        until(10, "its client: held (guarding itself), its keys doing nothing, its camera its own", () ->
                com.omori.omorimod.client.FollowUpClient.actForTests(mc.player) == com.omori.omorimod.network.FollowUpActPayload.HELD
                        && com.omori.omorimod.client.FollowUpClient.locked() && mc.getCameraEntity() == mc.player
                        && !com.omori.omorimod.client.FollowUpClient.cameraForTests() && com.omori.omorimod.client.StrikeBar.timingForTests() == null);
        for (int at : new int[]{14, 26, 60}) {
            until(60, "(" + at + " ticks in)", () -> com.omori.omorimod.client.FollowUpClient.timeForTests(mc.player) >= at
                    || com.omori.omorimod.client.FollowUpClient.timeForTests(mc.player) < 0);
            step(1, () -> screenshot("omoritest_held_own_" + at + ".png"));
        }
        until(120, "(to just before its last cut)", () -> com.omori.omorimod.client.FollowUpClient.timeForTests(mc.player) >= strikeLast - 5
                || com.omori.omorimod.client.FollowUpClient.timeForTests(mc.player) < 0);
        step(1, () -> {
            // (From a few ticks in: its client is told a moment after it began, and it comes down from its leap where it is.)
            double[] from = null;
            double along = 0, up = -99;
            List<double[]> held = new ArrayList<>();
            for (double[] at : ownTrack) {
                if (at[0] >= 3 && at[0] <= strikeLast - 6) {
                    from = from == null ? at : from;
                    along = Math.max(along, Math.hypot(at[1] - from[1], at[3] - from[3]));
                    up = Math.max(up, at[2] - from[2]);
                    held.add(new double[]{at[1], at[2], at[3], at[4]});
                }
            }
            int hops = hops(held);
            LOGGER.info(String.format(java.util.Locale.ROOT, "[OMORITEST] held, this client's own player (its keys to go left and to leap held all through): the furthest"
                    + " it got from where it was held: %.3f along the ground, %.3f up; left the floor again %d times (%d ticks watched)", along, up, hops, held.size()));
            check("a player FINAL STRIKE is done to as it goes to its left in a leap, its keys held, things coming at it from outside: it comes straight down"
                    + " and stays there through all its cuts (nothing kept of what it was doing, nothing moves it)",
                    from != null && held.size() > 50 && along < 0.3 && up < 0.05 && hops == 0 && com.omori.omorimod.client.FollowUpClient.locked());
        });
        serverCheck(1, "...and the server has it there too", player -> {
            Vec3 from = heldWas(HELD_TARGET, 8);
            double[] strayed = from == null ? new double[]{99, 99} : heldStrayed(HELD_TARGET, from, 8, strikeLast - 6);
            LOGGER.info(String.format(java.util.Locale.ROOT, "[OMORITEST] held, this client's own player (the server's own count): %.3f along, %.3f up", strayed[0], strayed[1]));
            was[0] = player.position();
            return strayed[0] < 0.35 && strayed[1] < 0.05 && com.omori.omorimod.followup.FollowUps.held(player);
        });
        serverUntil(60, "its last cut: let go, thrown", player -> !com.omori.omorimod.followup.FollowUps.held(player));
        step(1, () -> {
            heldForces = false;
            mc.options.keyLeft.setDown(false);
            mc.options.keyJump.setDown(false);
        });
        until(60, "its motion over (thrown back, carried, down on its feet, up): its keys its own again", () -> !com.omori.omorimod.client.FollowUpClient.locked());
        step(2, () -> {
            double thrown = mc.player.position().subtract(was[0]).horizontalDistance();
            LOGGER.info("[OMORITEST] held, this client's own player: thrown {} blocks by its last cut, on the floor {}", thrown, mc.player.onGround());
            check("...thrown about four blocks by its last cut, down on its feet", thrown > 3 && thrown < 5.4 && mc.player.onGround());
            alongside = null;
            was[1] = mc.player.position();
            mc.options.keyLeft.setDown(true);
        });
        step(10, () -> {
            check("...and off it goes when its key says so", mc.player.position().distanceTo(was[1]) > 0.8);
            mc.options.keyLeft.setDown(false);
            heldTick = -1;
        });
        commands(1, "testplayer remove", "kill @e[type=husk,distance=..60]", "gamemode creative", arena);
        step(5, () -> noChat = false);

        section("followups.poses");
        // Each motion of theirs gone through by the real model, seen from its right side and from before it: a frame every
        // other tick (the pictures are put side by side afterwards, to look at how it moves).
        commands(1, "class @s omori", "gamemode creative", "difficulty peaceful", "time set noon", "effect clear @s", "emotion @s neutral", "mari reset", "followup stage unlocked",
                "omoriknife set shiny_knife", arena, "kill @e[type=husk,distance=..40]", "execute in minecraft:overworld run fill 994 -60 996 1007 -56 1012 air");
        step(20, () -> {
            if (mc.screen != null) {
                mc.setScreen(null);
            }
            mc.options.keyUp.setDown(false);
            mc.options.hideGui = true;
            mc.gui.getChat().clearMessages(false);
        });
        Object[][] motions = {{"again", com.omori.omorimod.network.FollowUpActPayload.ATTACK_AGAIN, com.omori.omorimod.followup.FollowUps.AGAIN_TICKS},
                {"trip", com.omori.omorimod.network.FollowUpActPayload.TRIP, com.omori.omorimod.followup.FollowUps.TRIP_TICKS},
                {"final", com.omori.omorimod.network.FollowUpActPayload.FINAL_STRIKE,
                        com.omori.omorimod.skill.SkillEffects.finalStrikeLastCut() + com.omori.omorimod.followup.FollowUps.FINAL_STRIKE_AFTER},
                {"down", com.omori.omorimod.network.FollowUpActPayload.DOWN, com.omori.omorimod.followup.FollowUps.DOWN_TICKS},
                {"held", com.omori.omorimod.network.FollowUpActPayload.HELD,
                        com.omori.omorimod.skill.SkillEffects.finalStrikeLastCut() + com.omori.omorimod.followup.FollowUps.HELD_LANDS}};
        for (Object[] motion : motions) {
            String name = (String) motion[0];
            int act = (Integer) motion[1], ticks = (Integer) motion[2];
            for (String view : new String[]{"side", "front"}) {
                step(8, () -> {
                    if (view.equals("side")) {
                        cameraAt(new Vec3(1000.5 - 3.6, -59.0, 1000.9), new Vec3(1000.5, -59.15, 1000.9));
                    } else {
                        cameraAt(new Vec3(1000.5 - 2.1, -58.9, 1000.5 + 3.2), new Vec3(1000.5, -59.15, 1000.75));
                    }
                });
                step(6, () -> com.omori.omorimod.client.FollowUpClient.showForTests(mc.player, act, ticks));
                // (The short ones tick by tick, the long ones every other.)
                int every = ticks <= 30 ? 1 : 2;
                for (int t = 1; t <= ticks; t += every) {
                    int at = t;
                    step(t == 1 ? 1 : every, () -> screenshot(String.format("omoritest_pose_%s_%s_%03d.png", name, view, at)));
                }
                step(4, () -> check("(" + name + " gone through, seen from its " + view + ")", com.omori.omorimod.client.FollowUpClient.actForTests(mc.player) == -1));
            }
        }
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });

        section("followups.down");
        commands(1, "class @s omori", "gamemode creative", "difficulty peaceful", "time set noon", "effect clear @s", "emotion @s neutral", "mari reset", "followup stage unlocked",
                arena, "kill @e[type=husk,distance=..40]", "execute in minecraft:overworld run fill 994 -60 996 1007 -56 1012 air");
        step(20, () -> {
            if (mc.screen != null) {
                mc.setScreen(null);
            }
            mc.options.keyUp.setDown(false);
            mc.options.hideGui = true;
            mc.gui.getChat().clearMessages(false);
            cameraAt(new Vec3(1003.4, -58.6, 1002.6), new Vec3(1000.5, -59.2, 1000.3));
        });
        step(5, () -> com.omori.omorimod.network.FollowUpActPayload.clientHandler.accept(new com.omori.omorimod.network.FollowUpActPayload(
                mc.player.getId(), -1, com.omori.omorimod.network.FollowUpActPayload.HELD, 0, 40)));
        step(12, () -> {
            check("FINAL STRIKE done to a player (its client told): its keys do nothing, it guards itself", com.omori.omorimod.client.FollowUpClient.locked()
                    && com.omori.omorimod.client.FollowUpClient.actForTests(mc.player) == com.omori.omorimod.network.FollowUpActPayload.HELD);
            screenshot("omoritest_followups_held.png");
        });
        int[] blowsDown = {0};
        step(32, () -> {
            check("...over: its own again", !com.omori.omorimod.client.FollowUpClient.locked()
                    && com.omori.omorimod.client.FollowUpClient.actForTests(mc.player) == -1);
            blowsDown[0] = com.omori.omorimod.client.CameraShake.blowsForTests();
        });
        serverCheck(1, "a player shoved over by TRIP (its own end of it): down, held still", player -> {
            was[1] = player.position();
            com.omori.omorimod.followup.FollowUps.down(player, player);
            return com.omori.omorimod.followup.FollowUps.held(player);
        });
        until(10, "its client: thrown onto its back, its keys doing nothing; TRIP's blow on its own screen too (its view knocked)", () ->
                com.omori.omorimod.client.FollowUpClient.locked()
                        && com.omori.omorimod.client.FollowUpClient.actForTests(mc.player) == com.omori.omorimod.network.FollowUpActPayload.DOWN
                        && com.omori.omorimod.client.CameraShake.blowsForTests() == blowsDown[0] + 1);
        int[] downAt = {3, 5, 10, 14, 6, 5, 4};
        for (int i = 0; i < downAt.length; i++) {
            int shot = i + 1;
            step(downAt[i], () -> screenshot("omoritest_followups_down_" + shot + ".png"));
        }
        serverUntil(40, "...up again after its 50 ticks: free", player -> !com.omori.omorimod.followup.FollowUps.held(player));
        // In its own eyes (the camera its own again: only then do its keys move it at all): down there with it, its key to
        // go forward doing nothing until it is up.
        step(5, () -> cameraAt(null, null));
        serverCheck(5, "(shoved over again, its key to go forward held down)", player -> {
            was[1] = player.position();
            com.omori.omorimod.followup.FollowUps.down(player, player);
            return true;
        });
        step(2, () -> mc.options.keyUp.setDown(true));
        step(16, () -> {
            double eyes = mc.gameRenderer.getMainCamera().getPosition().y - mc.player.getY();
            LOGGER.info("[OMORITEST] down: its eyes {} over its feet", eyes);
            check("in its own eyes: down on the floor with it", eyes < 0.8);
            screenshot("omoritest_followups_down_first_person.png");
        });
        step(22, () -> check("...it has not moved, its key to go forward down all along", com.omori.omorimod.client.FollowUpClient.locked()
                && mc.player.position().distanceTo(was[1]) < 0.3));
        step(24, () -> {
            double eyes = mc.gameRenderer.getMainCamera().getPosition().y - mc.player.getY();
            check("...up again: its eyes back up, its keys its own (it goes forward)", eyes > 1.4 && !com.omori.omorimod.client.FollowUpClient.locked()
                    && mc.player.position().distanceTo(was[1]) > 0.5);
            mc.options.keyUp.setDown(false);
        });
        // The same for a player FINAL STRIKE is done to: its key does nothing meanwhile.
        serverCheck(10, "(where it stands)", player -> {
            was[1] = player.position();
            return true;
        });
        step(1, () -> {
            com.omori.omorimod.client.FollowUpClient.showForTests(mc.player, com.omori.omorimod.network.FollowUpActPayload.HELD, 30);
            mc.options.keyUp.setDown(true);
        });
        step(22, () -> check("held by a FINAL STRIKE done to it: its key to go forward does nothing", com.omori.omorimod.client.FollowUpClient.locked()
                && mc.player.position().distanceTo(was[1]) < 0.3));
        step(20, () -> {
            check("...over: it goes forward", !com.omori.omorimod.client.FollowUpClient.locked() && mc.player.position().distanceTo(was[1]) > 0.5);
            mc.options.keyUp.setDown(false);
            mc.options.hideGui = false;
        });

        section("testplayer");
        // /testplayer (the user's: "un comando que ponga un jugador falso donde estés", "me servira para probar habilidades como
        // trip"): a player with nobody behind it, one of the server's players (seen by every client, found by its name), hurt
        // and knocked about as a player is; TRIP done to a player from one end to the other on it; killed, it comes back.
        com.omori.omorimod.testplayer.TestPlayer[] tested = {null, null};
        List<String> testChat = new ArrayList<>();
        step(1, () -> net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.client.event.ClientChatReceivedEvent event) -> testChat.add(event.getMessage().getString())));
        commands(1, "class @s omori", "gamemode creative", "difficulty normal", "time set noon", "effect clear @s", "emotion @s neutral", "charm @s equip none",
                "mari reset", "omoriexp @s level 30", "omoriknife set shiny_knife", "followup stage unlocked", "followup energy 0", arena,
                "kill @e[type=husk,distance=..40]", "execute in minecraft:overworld run fill 994 -60 996 1007 -56 1014 air");
        step(20, () -> {
            if (mc.screen != null) {
                mc.setScreen(null);
            }
            mc.options.hideGui = false;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            cameraAt(null, null);
        });
        serverCheck(1, "(no test players yet)", player -> com.omori.omorimod.testplayer.TestPlayers.removeAll() >= 0
                && com.omori.omorimod.testplayer.TestPlayers.count() == 0);
        step(2, () -> {
            mc.gui.getChat().clearMessages(false);
            testChat.clear();
        });
        commands(1, "testplayer");
        serverCheck(3, "/testplayer: a player two blocks before who asks, facing it; one of the server's players (by its name, by its id), in survival, with 20 of health", player -> {
            var all = com.omori.omorimod.testplayer.TestPlayers.all();
            if (all.size() != 1) {
                return false;
            }
            var test = tested[0] = all.get(0);
            var list = player.server.getPlayerList();
            Vec3 before = player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(com.omori.omorimod.testplayer.TestPlayers.BEFORE));
            LOGGER.info("[OMORITEST] test player {} at {} (asked from {}, looking {}), turned {}, health {}, game mode {}", test.getGameProfile().getName(),
                    test.position(), player.position(), player.getYRot(), test.getYRot(), test.getHealth(), test.gameMode.getGameModeForPlayer());
            return test.getGameProfile().getName().equals("Test1") && test.level() == player.level() && player.serverLevel().players().contains(test)
                    && list.getPlayerByName("Test1") == test && list.getPlayer(test.getUUID()) == test && list.getPlayers().contains(test)
                    && test.position().distanceTo(before) < 0.3 && Math.abs(Mth.wrapDegrees(test.getYRot() - player.getYRot() - 180)) < 1
                    && test.getHealth() == 20 && test.gameMode.getGameModeForPlayer() == net.minecraft.world.level.GameType.SURVIVAL
                    && !test.getAbilities().invulnerable && com.omori.omorimod.followup.FollowUps.foe(player, test);
        });
        until(20, "every client told of it: a player in its world, in its list of players", () -> {
            var there = clientPlayerNamed(mc, "Test1");
            return there != null && mc.getConnection() != null && mc.getConnection().getPlayerInfo(there.getUUID()) != null
                    && mc.getConnection().getOnlinePlayers().stream().anyMatch(info -> info.getProfile().getName().equals("Test1"));
        });
        step(8, () -> {
            LOGGER.info("[OMORITEST] test player: said in the chat {}", testChat);
            check("its coming said to who asked (nothing of a player joining)", testChat.stream().anyMatch(line -> line.contains("Test1 is here"))
                    && testChat.stream().noneMatch(line -> line.contains("joined the game")));
            screenshot("omoritest_testplayer_asked.png");
        });
        step(2, () -> {
            mc.options.hideGui = true;
            cameraAt(new Vec3(1003.9, -58.5, 1001.4), new Vec3(1000.5, -59.05, 1001.6));
        });
        step(6, () -> screenshot("omoritest_testplayer_there.png"));
        // A player by its name to any command.
        commands(1, "emotion Test1 happy", "effect give Test1 minecraft:slowness 20 0 true");
        serverCheck(3, "a player by its name to any command (/emotion Test1 happy, /effect give Test1 ...)", player ->
                EmotionUtil.get(tested[0]) == Emotion.HAPPY && tested[0].hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN));
        step(6, () -> screenshot("omoritest_testplayer_happy.png"));
        commands(1, "emotion Test1 neutral", "effect clear Test1");
        // It lives from tick to tick as a player does (its level's doing, nobody's client's).
        serverCheck(20, "it lives from tick to tick: on its feet where it was put, the mod's own doings for players done to it (its feeling gone again)", player -> {
            var test = tested[0];
            LOGGER.info("[OMORITEST] test player: {} ticks old, on the ground {}, at {}, feels {}", test.tickCount, test.onGround(), test.position(), EmotionUtil.get(test));
            return test.tickCount > 20 && test.onGround() && Math.abs(test.getY() + 60) < 0.01 && EmotionUtil.get(test) == Emotion.NEUTRAL
                    && !test.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN);
        });
        // Hit by a player as a player is: hurt at once, knocked back (the server's own doing: no client to move it).
        serverCheck(2, "hit by a player's knife: hurt at once (no three seconds' grace of one that has just come)", player -> {
            var test = tested[0];
            was[0] = test.position();
            heart[0] = test.getHealth();
            test.invulnerableTime = 0;
            fullSwing(player);
            player.attack(test);
            LOGGER.info("[OMORITEST] test player: hit, health {} -> {}", heart[0], test.getHealth());
            return test.getHealth() < heart[0] && test.isAlive();
        });
        step(3, () -> screenshot("omoritest_testplayer_hit.png"));
        serverCheck(12, "...and knocked back by it (moved by the server itself)", player -> {
            double far = tested[0].position().subtract(was[0]).horizontalDistance();
            LOGGER.info("[OMORITEST] test player: knocked back {} blocks", far);
            return far > 0.4 && far < 4 && tested[0].onGround();
        });
        // TRIP done to a player, from one end to the other (NeoForge's own fake players can't be hurt: this could not be tried before).
        serverCheck(2, "(another test player three blocks before OMORI, the first one gone)", player -> {
            com.omori.omorimod.testplayer.TestPlayers.removeAll();
            var test = tested[0] = com.omori.omorimod.testplayer.TestPlayers.put(player.serverLevel(), new Vec3(1000.5, -60, 1003.7), 180);
            if (test == null) {
                return false;
            }
            was[0] = test.position();
            heart[0] = test.getHealth();
            return true;
        });
        step(10, () -> cameraAt(new Vec3(1007.9, -57.1, 1006.4), new Vec3(1000.5, -59.3, 1006.6)));
        commands(1, "followup energy 6");
        serverCheck(5, "(TRIP ready, 6 ENERGY)", player -> com.omori.omorimod.followup.FollowUps.armForTests(player, trip));
        serverUntil(5, "a player within 4 blocks: TRIP happens", player -> com.omori.omorimod.followup.FollowUps.running(player) == trip);
        until(10, "OMORI running at it, its own TRIP over the test player", () ->
                com.omori.omorimod.client.FollowUpClient.actForTests(mc.player) == com.omori.omorimod.network.FollowUpActPayload.TRIP
                        && com.omori.omorimod.client.SkillAnimations.shownForTests().contains("trip ffffffff"));
        boolean[] seenDown = {false}, seenStatDown = {false};
        for (int i = 1; i <= 24; i++) {
            int shot = i;
            step(3, () -> {
                var there = clientPlayerNamed(mc, "Test1");
                seenDown[0] |= there != null && com.omori.omorimod.client.FollowUpClient.actForTests(there) == com.omori.omorimod.network.FollowUpActPayload.DOWN;
                seenStatDown[0] |= com.omori.omorimod.client.SkillAnimations.shownForTests().contains("stat_down ffffffff");
                screenshot("omoritest_testplayer_trip_" + shot + ".png");
            });
            if (i == 5) {
                serverCheck(1, "its shove landed on a player: hurt as by a skill, a stage sadder (SAD), its SPEED greatly down, shoved over (down: it does nothing)", player -> {
                    var test = tested[0];
                    LOGGER.info("[OMORITEST] TRIP on a test player: health {} -> {}, feels {}, SPEED down {}, held {}", heart[0], test.getHealth(), EmotionUtil.get(test),
                            test.hasEffect(ModEffects.SPEED_DOWN), com.omori.omorimod.followup.FollowUps.held(test));
                    return test.isAlive() && test.getHealth() < heart[0] && EmotionUtil.get(test) == Emotion.SAD && test.hasEffect(ModEffects.SPEED_DOWN)
                            && com.omori.omorimod.followup.FollowUps.held(test);
                });
            }
        }
        step(1, () -> check("seen meanwhile: thrown onto its back, lying, getting up (a shoved-over player's motion on it); its SPEED's fall over it a second after TRIP began",
                seenDown[0] && seenStatDown[0]));
        serverCheck(1, "...thrown about seven blocks by it (the server's own doing), on its feet again after its 50 ticks", player -> {
            var test = tested[0];
            double far = test.position().subtract(was[0]).horizontalDistance();
            LOGGER.info("[OMORITEST] TRIP on a test player: thrown {} blocks, held still {}", far, com.omori.omorimod.followup.FollowUps.held(test));
            return far > 6.4 && far < 8.2 && !com.omori.omorimod.followup.FollowUps.held(test) && test.onGround();
        });
        // Killed: gone as any dead player's body is, and back where it was put a moment later, as new.
        commands(1, "kill Test1");
        serverUntil(40, "killed (/kill Test1): its body gone a second after, one still to come back", player ->
                com.omori.omorimod.testplayer.TestPlayers.all().isEmpty() && com.omori.omorimod.testplayer.TestPlayers.count() == 1
                        && player.server.getPlayerList().getPlayerByName("Test1") == null);
        serverUntil(com.omori.omorimod.testplayer.TestPlayers.BACK_AFTER + 20, "...back where it was put, as new", player -> {
            var all = com.omori.omorimod.testplayer.TestPlayers.all();
            if (all.size() != 1 || all.get(0) == tested[0]) {
                return false;
            }
            var test = tested[1] = all.get(0);
            return test.getGameProfile().getName().equals("Test1") && test.position().distanceTo(was[0]) < 0.3 && test.getHealth() == 20
                    && EmotionUtil.get(test) == Emotion.NEUTRAL && player.server.getPlayerList().getPlayerByName("Test1") == test;
        });
        until(20, "...seen again by its client", () -> {
            var there = clientPlayerNamed(mc, "Test1");
            return there != null && there.isAlive() && there.position().distanceTo(was[0]) < 0.5;
        });
        // Several at once (each with its name); nothing of them written to the world's folder; all of them taken away.
        serverCheck(2, "more of them: Test2 (put in the air: it falls to the floor), Test3; never more than eight", player -> {
            var level = player.serverLevel();
            var second = com.omori.omorimod.testplayer.TestPlayers.put(level, new Vec3(1002.5, -58.0, 1003.7), 180);
            var third = com.omori.omorimod.testplayer.TestPlayers.put(level, new Vec3(998.5, -60, 1003.7), 180);
            tested[0] = second;
            int more = 0;
            List<com.omori.omorimod.testplayer.TestPlayer> extra = new ArrayList<>();
            for (int i = 0; i < 10; i++) {
                var one = com.omori.omorimod.testplayer.TestPlayers.put(level, new Vec3(990.5 + i, -60, 1010.5), 180);
                if (one != null) {
                    extra.add(one);
                    more++;
                }
            }
            boolean eight = more == 5 && com.omori.omorimod.testplayer.TestPlayers.count() == com.omori.omorimod.testplayer.TestPlayers.MOST;
            // The world's players saved (as when it is paused or left): nothing of the eight of them in its folder.
            player.server.getPlayerList().saveAll();
            boolean written = false;
            for (var one : com.omori.omorimod.testplayer.TestPlayers.all()) {
                written |= java.nio.file.Files.exists(player.server.getWorldPath(net.minecraft.world.level.storage.LevelResource.PLAYER_DATA_DIR).resolve(one.getStringUUID() + ".dat"));
            }
            boolean own = java.nio.file.Files.exists(player.server.getWorldPath(net.minecraft.world.level.storage.LevelResource.PLAYER_DATA_DIR).resolve(player.getStringUUID() + ".dat"));
            LOGGER.info("[OMORITEST] test players: {} more made of ten asked ({} in all); the world's players saved: theirs written {}, the real player's {}", more,
                    com.omori.omorimod.testplayer.TestPlayers.count(), written, own);
            return second != null && third != null && second.getGameProfile().getName().equals("Test2") && third.getGameProfile().getName().equals("Test3")
                    && eight && !written && own;
        });
        serverCheck(25, "...Test2 fell to the floor", player -> tested[0].onGround() && Math.abs(tested[0].getY() + 60) < 0.01);
        step(1, () -> cameraAt(new Vec3(1000.5, -58.2, 999.2), new Vec3(1000.5, -59.2, 1003.7)));
        step(8, () -> screenshot("omoritest_testplayer_several.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
            mc.gui.getChat().clearMessages(false);
        });
        commands(1, "testplayer remove");
        serverCheck(3, "/testplayer remove: all of them gone from the server's players and from its world", player ->
                com.omori.omorimod.testplayer.TestPlayers.count() == 0 && player.server.getPlayerList().getPlayers().size() == 1
                        && player.server.getPlayerList().getPlayerByName("Test1") == null
                        && player.serverLevel().players().stream().noneMatch(p -> p instanceof com.omori.omorimod.testplayer.TestPlayer)
                        && player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.player.Player.class, player.getBoundingBox().inflate(64)).size() == 1);
        until(20, "...and from every client's (its world, its list of players)", () -> clientPlayerNamed(mc, "Test1") == null && clientPlayerNamed(mc, "Test2") == null
                && mc.getConnection() != null && mc.getConnection().getOnlinePlayers().stream().noneMatch(info -> info.getProfile().getName().startsWith("Test")));
        step(6, () -> {
            check("...said to who asked", testChat.stream().anyMatch(line -> line.contains("test player(s) taken away")));
            screenshot("omoritest_testplayer_removed.png");
        });
        // /testplayer hp 100 armored (the user's): that much health, all of it; a whole set of netherite armor, unbreakable,
        // each piece with Protection IV.
        commands(1, "kill @e[type=item,distance=..40]", arena);
        step(2, testChat::clear);
        commands(1, "testplayer hp 100 armored");
        serverCheck(3, "/testplayer hp 100 armored: 100 of health, all of it; netherite armor, unbreakable, Protection IV on each piece (armor 20, toughness 12)", player -> {
            var all = com.omori.omorimod.testplayer.TestPlayers.all();
            if (all.size() != 1) {
                return false;
            }
            var test = tested[0] = all.get(0);
            LOGGER.info("[OMORITEST] armored test player: health {} / {}, armor {}, toughness {}, its pieces {}", test.getHealth(), test.getMaxHealth(),
                    test.getArmorValue(), test.getAttributeValue(Attributes.ARMOR_TOUGHNESS), java.util.stream.StreamSupport.stream(test.getArmorSlots().spliterator(), false)
                            .map(s -> s.getItem() + " " + s.getComponents().get(net.minecraft.core.component.DataComponents.ENCHANTMENTS)).toList());
            return test.getMaxHealth() == 100 && test.getHealth() == 100 && inNetherite(test) && test.getArmorValue() == 20
                    && Math.abs(test.getAttributeValue(Attributes.ARMOR_TOUGHNESS) - 12) < 0.01;
        });
        until(20, "...its client sees it so: 100 of health, its armor on", () -> {
            var there = clientPlayerNamed(mc, "Test1");
            return there != null && there.getMaxHealth() == 100 && there.getHealth() == 100 && inNetherite(there);
        });
        step(4, () -> {
            LOGGER.info("[OMORITEST] armored test player: said in the chat {}", testChat);
            check("...its coming said with its health and its armor", testChat.stream().anyMatch(line ->
                    line.contains("Test1 is here (100 HP, unbreakable netherite armor with Protection IV)")));
            mc.options.hideGui = true;
            cameraAt(new Vec3(1003.9, -58.5, 1001.4), new Vec3(1000.5, -59.05, 1001.6));
        });
        step(8, () -> screenshot("omoritest_testplayer_armored.png"));
        // (A cactus's harm: what armor stands against, nobody's, never scaled by the difficulty. Minecraft's "generic" goes
        // through armor: only its Protection takes from that.)
        serverCheck(1, "its armor does what it does: 10 of a cactus's harm takes about 1 of its 100 (armor 20, toughness 12, then Protection IV four times);"
                + " 10 of what goes through armor (\"generic\") 3.6 (Protection alone)", player -> {
            var test = tested[0];
            test.invulnerableTime = 0;
            float before = test.getHealth();
            test.hurt(test.damageSources().cactus(), 10);
            float cactus = before - test.getHealth();
            test.invulnerableTime = 0;
            before = test.getHealth();
            test.hurt(test.damageSources().generic(), 10);
            float generic = before - test.getHealth();
            LOGGER.info("[OMORITEST] armored test player: 10 of a cactus's harm took {}, 10 of generic harm took {}", cactus, generic);
            return cactus > 0.8 && cactus < 1.3 && Math.abs(generic - 3.6F) < 0.1F;
        });
        // Killed: nothing of it falls (its armor least of all), and it is back as it was asked for.
        commands(1, "kill @e[type=item,distance=..40]", "kill Test1");
        serverUntil(com.omori.omorimod.testplayer.TestPlayers.BACK_AFTER + 50, "killed: nothing of it falls (no armor about, none picked up); back where it was put as it was: 100 of health, its armor", player -> {
            var all = com.omori.omorimod.testplayer.TestPlayers.all();
            boolean fell = !player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(40)).isEmpty()
                    || player.getInventory().hasAnyMatching(s -> s.is(net.minecraft.world.item.Items.NETHERITE_HELMET) || s.is(net.minecraft.world.item.Items.NETHERITE_CHESTPLATE)
                    || s.is(net.minecraft.world.item.Items.NETHERITE_LEGGINGS) || s.is(net.minecraft.world.item.Items.NETHERITE_BOOTS));
            if (fell || all.size() != 1 || all.get(0) == tested[0]) {
                return false;
            }
            var test = tested[1] = all.get(0);
            return test.getGameProfile().getName().equals("Test1") && test.getMaxHealth() == 100 && test.getHealth() == 100 && inNetherite(test);
        });
        // Only its health (/testplayer hp 30), or only its armor (/testplayer armored: a player's 20). Asked for one after
        // the other from the same place: the second beside the first, not inside it.
        commands(1, "testplayer remove", "testplayer hp 30", "testplayer armored");
        serverCheck(3, "/testplayer hp 30: 30 of health, nothing on (10 of harm takes all 10); /testplayer armored: 20 of health, its armor; the second beside the first", player -> {
            var all = com.omori.omorimod.testplayer.TestPlayers.all();
            if (all.size() != 2) {
                return false;
            }
            var bare = all.get(0);
            var armored = all.get(1);
            bare.invulnerableTime = 0;
            bare.hurt(bare.damageSources().generic(), 10);
            LOGGER.info("[OMORITEST] test players: {} {} / {} armor {} at {}; {} {} / {} armor {} at {}", bare.getGameProfile().getName(), bare.getHealth(),
                    bare.getMaxHealth(), bare.getArmorValue(), bare.position(), armored.getGameProfile().getName(), armored.getHealth(), armored.getMaxHealth(),
                    armored.getArmorValue(), armored.position());
            return bare.getMaxHealth() == 30 && Math.abs(bare.getHealth() - 20) < 0.01 && bare.getArmorValue() == 0 && !inNetherite(bare)
                    && armored.getMaxHealth() == 20 && armored.getHealth() == 20 && inNetherite(armored) && bare.distanceTo(armored) > 1
                    && bare.distanceTo(player) < 2.5 && armored.distanceTo(player) < 3;
        });
        step(2, () -> cameraAt(new Vec3(999.9, -58.3, 1006.6), new Vec3(999.9, -59.1, 1002.5)));
        step(8, () -> screenshot("omoritest_testplayer_hp_and_armored.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        commands(1, "testplayer remove", "followup energy 0", "kill @e[type=item,distance=..40]");

        section("followups.keys");
        // Its player's keys do nothing to its body while one of its motions is being gone through (the user's: "las
        // animaciones estan conservando los imputs de movimientos del jugador lo que bugea las animaciones, es possible que
        // esto ocurra en otra animaciones antiguas"): its follow-ups' (all of them now, not only FINAL STRIKE and being
        // shoved over), its defeat's (all of it now, not only on one knee), and sitting down (still until it is up).
        Vec3[] stood = {null};
        commands(1, "class @s omori", "gamemode survival", "difficulty peaceful", "time set noon", "effect clear @s", "emotion @s neutral", "mari reset",
                "followup stage unlocked", arena, "execute in minecraft:overworld run fill 994 -60 996 1007 -56 1014 air");
        step(20, () -> {
            if (mc.screen != null) {
                mc.setScreen(null);
            }
            cameraAt(null, null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
        });
        // ATTACK AGAIN (as its client is told of it): its key to go forward held down, and jump.
        step(2, () -> {
            stood[0] = mc.player.position();
            com.omori.omorimod.client.FollowUpClient.showForTests(mc.player, com.omori.omorimod.network.FollowUpActPayload.ATTACK_AGAIN,
                    com.omori.omorimod.followup.FollowUps.AGAIN_TICKS);
            mc.options.keyUp.setDown(true);
            mc.options.keyJump.setDown(true);
        });
        step(20, () -> {
            double moved = mc.player.position().distanceTo(stood[0]);
            LOGGER.info("[OMORITEST] keys: in ATTACK AGAIN, forward and jump held: moved {}", moved);
            check("in ATTACK AGAIN (its own): its keys do nothing (forward and jump held: it stays where it is)",
                    com.omori.omorimod.client.FollowUpClient.locked() && moved < 0.05);
        });
        step(16, () -> check("...over: they are its own again (it goes forward)", !com.omori.omorimod.client.FollowUpClient.locked()
                && mc.player.position().distanceTo(stood[0]) > 0.5));
        step(1, () -> {
            mc.options.keyUp.setDown(false);
            mc.options.keyJump.setDown(false);
        });
        commands(1, arena);
        // TRIP the same (its run is at its target, its own client's doing: with none, as told here, nowhere).
        step(10, () -> {
            stood[0] = mc.player.position();
            com.omori.omorimod.client.FollowUpClient.showForTests(mc.player, com.omori.omorimod.network.FollowUpActPayload.TRIP,
                    com.omori.omorimod.followup.FollowUps.TRIP_TICKS);
            mc.options.keyLeft.setDown(true);
        });
        step(15, () -> check("in TRIP: the same (its key to go left held: it stays where it is)", com.omori.omorimod.client.FollowUpClient.locked()
                && mc.player.position().distanceTo(stood[0]) < 0.05));
        step(12, () -> {
            mc.options.keyLeft.setDown(false);
            check("...over", !com.omori.omorimod.client.FollowUpClient.locked());
        });
        // Its defeat (on its knees, its STAB: no longer only on one knee in WHITE SPACE): nothing of its keys to it.
        commands(1, arena);
        step(10, () -> {
            stood[0] = mc.player.position();
            com.omori.omorimod.client.DefeatClient.timeForTests = 120F;
            com.omori.omorimod.client.DefeatClient.showForTests(mc.player, com.omori.omorimod.battle.DefeatKind.STAB, false);
            mc.options.keyUp.setDown(true);
            mc.options.keyJump.setDown(true);
        });
        step(20, () -> {
            double moved = mc.player.position().distanceTo(stood[0]);
            LOGGER.info("[OMORITEST] keys: defeated (its STAB, on its knees), forward and jump held: moved {}", moved);
            check("defeated, on its knees (its STAB): its keys do nothing (it used to creep forward and hop)", moved < 0.05);
        });
        step(1, () -> {
            mc.options.keyUp.setDown(false);
            mc.options.keyJump.setDown(false);
            com.omori.omorimod.client.DefeatClient.timeForTests = null;
            com.omori.omorimod.client.DefeatClient.showForTests(mc.player, null, false);
        });
        // Sitting: its key to go forward gets it up, and it stays where it is until it is (not off along the floor sitting).
        commands(1, arena);
        step(10, () -> com.omori.omorimod.network.SitPayload.clientHandler.accept(new com.omori.omorimod.network.SitPayload(mc.player.getId(), true)));
        step(26, () -> {
            check("(sat down)", com.omori.omorimod.client.SitClient.sitting(mc.player) && com.omori.omorimod.client.SitClient.amount(mc.player, 1) > 0.99F);
            stood[0] = mc.player.position();
            mc.options.keyUp.setDown(true);
        });
        step(3, () -> {
            double moved = mc.player.position().distanceTo(stood[0]);
            LOGGER.info("[OMORITEST] keys: getting up, forward held: moved {}, how sat {}", moved, com.omori.omorimod.client.SitClient.amount(mc.player, 1));
            check("its key to go forward: up at once, and still while it gets up", !com.omori.omorimod.client.SitClient.sitting(mc.player)
                    && com.omori.omorimod.client.SitClient.amount(mc.player, 1) > 0 && moved < 0.02);
        });
        step(14, () -> {
            check("...up: on it goes", com.omori.omorimod.client.SitClient.amount(mc.player, 1) == 0 && mc.player.position().distanceTo(stood[0]) > 0.4);
            mc.options.keyUp.setDown(false);
        });

        sectionsFollowUpsMoving(mc, still, arena);
    }

    /** How many times one followed tick by tick ({x, y, z, on the floor}) left the floor again after it had come down on it. */
    static int hops(List<double[]> track) {
        int hops = 0;
        boolean landed = false;
        for (int i = 1; i < track.size(); i++) {
            boolean on = track.get(i)[3] > 0, was = track.get(i - 1)[3] > 0;
            landed |= was;
            if (landed && was && !on) {
                hops++;
            }
        }
        return hops;
    }

    /** The furthest along the ground one followed tick by tick got from {@code from}, from its tick {@code since} on. */
    static double strayed(List<double[]> track, Vec3 from, int since) {
        double most = 0;
        for (int i = since; i < track.size(); i++) {
            most = Math.max(most, Math.hypot(track.get(i)[0] - from.x, track.get(i)[2] - from.z));
        }
        return most;
    }

    /**
     * OMORI's follow-ups begun while its player is moving, and what was wrong with them (the user's: "cuando el jugador se
     * esta moviendo antes de hacer una animacion conserva cierta inercia en bucle que hace que se mueva durante esta y se
     * buge, por ejemplo al estar en el aire y moverse a la izquierda al iniciar una animacion el jugador hara como saltos
     * repetidos y se deslizara a la izquierda al mismo tiempo, este problema seguramente este presente en otras animaciones
     * antiguas"; "en la animacion de final strike si la inercia empuja a omori demasiado pegado a su objetivo su cabeza
     * empieza a mirar al suelo"; "si el jugador corre hacia el objetivo haciendo bunny hop el dash previo al empujon tiene mas
     * potencia y coloca a omori detras del objetivo"; "al terminar final strike se bugea durante unos frames el jugador que
     * fue atacado y se le descoloca el brazo y la cabeza"); and its knife's cutting edge in each cut, as it is really drawn.
     */
    static void sectionsFollowUpsMoving(Minecraft mc, String still, String arena) {
        var trip = com.omori.omorimod.followup.FollowUp.TRIP;
        var finalStrike = com.omori.omorimod.followup.FollowUp.FINAL_STRIKE;
        int lastCut = com.omori.omorimod.skill.SkillEffects.finalStrikeLastCut();
        Vec3[] stood = {null}, was = {null};
        float[] heart = {0};
        int[] count = {0};
        // This client's player tick by tick: where it is, whether it is on the floor.
        List<double[]> track = new ArrayList<>();
        Runnable tracked = () -> track.add(new double[]{mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.onGround() ? 1 : 0});

        section("followups.inertia");
        commands(1, "class @s omori", "gamemode survival", "difficulty normal", "time set noon", "effect clear @s", "emotion @s neutral", "charm @s equip none",
                "mari reset", "omoriexp @s level 30", "omoriknife set shiny_knife", "followup stage unlocked", "testplayer remove",
                "kill @e[type=husk,distance=..60]", "execute in minecraft:overworld run fill 994 -60 996 1010 -56 1014 air",
                "execute in minecraft:overworld run fill 996 -60 980 1004 -56 995 air");
        // 1. What it was. With the camera off its player (any scene's own camera: client/ForestStoryClient's, FINAL STRIKE's side
        // shot, WHITE SPACE's, BLACK SPACE's, the TV's) the game no longer reads its keys into what its body does, and what it
        // was doing as the camera left is kept: going on to its side, leaping again every time it comes down. As it was
        // (client/KeysOff off), then as it is.
        for (boolean fixed : new boolean[]{false, true}) {
            commands(1, arena);
            step(10, () -> {
                if (mc.screen != null) {
                    mc.setScreen(null);
                }
                cameraAt(null, null);
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.hideGui = true;
                mc.gui.getChat().clearMessages(false);
                com.omori.omorimod.client.KeysOff.offForTests = !fixed;
                track.clear();
                // Going to its left in a leap...
                mc.options.keyLeft.setDown(true);
                mc.options.keyJump.setDown(true);
            });
            step(5, () -> {
                // ...as a scene's camera leaves it; and its player lets go of its keys.
                stood[0] = mc.player.position();
                count[0] = com.omori.omorimod.client.KeysOff.stilledForTests();
                LOGGER.info("[OMORITEST] inertia: the camera leaves it {} over the floor, going {} a tick", mc.player.getY() + 60, mc.player.getDeltaMovement());
                cameraAt(new Vec3(1003.5, -57.6, 1007.0), new Vec3(1003.5, -59.2, 1000.5));
                mc.options.keyLeft.setDown(false);
                mc.options.keyJump.setDown(false);
            });
            for (int i = 0; i < 40; i++) {
                int at = i;
                step(1, () -> {
                    tracked.run();
                    if (at == 12 || at == 26) {
                        screenshot("omoritest_inertia_camera_off_" + (fixed ? "now" : "before") + "_" + at + ".png");
                    }
                });
            }
            step(1, () -> {
                double slid = strayed(track, stood[0], 0);
                int hops = hops(track), stilled = com.omori.omorimod.client.KeysOff.stilledForTests() - count[0];
                LOGGER.info("[OMORITEST] inertia: the camera off it, {}: it went {} blocks along the ground and left the floor again {} times in 40 ticks"
                        + " (stilled for {} of them)", fixed ? "as it is now" : "as it was", slid, hops, stilled);
                if (fixed) {
                    check("the camera off its player as it goes to its left in a leap: it comes straight down and stays there (nothing kept of what it was doing)",
                            slid < 0.1 && hops == 0 && stilled >= 38 && mc.player.onGround());
                } else {
                    check("(as it was: with the camera off it, it went on to its left and leapt again every time it came down, its keys let go of)",
                            slid > 2 && hops >= 2 && stilled == 0);
                }
                cameraAt(null, null);
            });
        }
        step(1, () -> com.omori.omorimod.client.KeysOff.offForTests = false);
        // ...and an old scene that walks its player itself with its camera away (the TV's cord: client/TvCordClient.walk) still
        // walks it: begun as it leaps to its left, it goes where the scene takes it, with no leap of its own on the way.
        Vec3 walksTo = new Vec3(1000.5, -60, 1004.5);
        commands(1, arena);
        step(10, () -> {
            track.clear();
            mc.options.keyLeft.setDown(true);
            mc.options.keyJump.setDown(true);
        });
        step(5, () -> {
            cameraAt(new Vec3(1004.5, -57.6, 1008.0), new Vec3(1001.0, -59.2, 1002.0));
            mc.options.keyLeft.setDown(false);
            mc.options.keyJump.setDown(false);
            com.omori.omorimod.client.TvCordClient.walk(walksTo, walksTo.add(0, 0, 4));
        });
        until(120, "a scene that walks its player itself with its camera away (the TV's cord's) still walks it where it means to", () -> {
            tracked.run();
            return com.omori.omorimod.client.TvCordClient.arrived();
        });
        step(3, () -> {
            double off = Math.hypot(mc.player.getX() - walksTo.x, mc.player.getZ() - walksTo.z);
            int hops = hops(track);
            LOGGER.info("[OMORITEST] inertia: walked by a scene with its camera away, begun in a leap to its left: {} ticks, {} blocks from where it was"
                    + " taken, left the floor again {} times", track.size(), off, hops);
            check("...with no leap of its own on the way (it leapt again and again, the scene walking it meanwhile)", off < 0.2 && hops == 0);
            com.omori.omorimod.client.TvCordClient.stop();
            cameraAt(null, null);
        });

        // 2. A follow-up of its own with the camera its own (ATTACK AGAIN, as its client is told of it), begun as it goes to its
        // left in a leap, its keys held all through: what was carrying it is gone as it begins.
        commands(1, arena);
        step(10, () -> {
            track.clear();
            mc.options.keyLeft.setDown(true);
            mc.options.keyJump.setDown(true);
        });
        step(5, () -> {
            stood[0] = mc.player.position();
            LOGGER.info("[OMORITEST] inertia: ATTACK AGAIN begins {} over the floor, going {} a tick", mc.player.getY() + 60, mc.player.getDeltaMovement());
            com.omori.omorimod.client.FollowUpClient.showForTests(mc.player, com.omori.omorimod.network.FollowUpActPayload.ATTACK_AGAIN,
                    com.omori.omorimod.followup.FollowUps.AGAIN_TICKS);
        });
        for (int i = 0; i < com.omori.omorimod.followup.FollowUps.AGAIN_TICKS - 3; i++) {
            step(1, tracked);
        }
        step(1, () -> {
            double slid = strayed(track, stood[0], 0), rose = track.stream().mapToDouble(p -> p[1]).max().orElse(0) - stood[0].y;
            int hops = hops(track);
            LOGGER.info("[OMORITEST] inertia: in ATTACK AGAIN begun in a leap to its left: it went {} blocks along the ground, {} further up, left the floor"
                    + " again {} times", slid, rose, hops);
            check("ATTACK AGAIN begun as it goes to its left in a leap, its keys held all through: no further along nor up; straight down, and there it stays",
                    com.omori.omorimod.client.FollowUpClient.locked() && slid < 0.1 && rose < 0.02 && hops == 0 && mc.player.onGround());
        });
        step(14, () -> {
            check("...over: its keys its own again (off it goes)", !com.omori.omorimod.client.FollowUpClient.locked()
                    && mc.player.position().distanceTo(stood[0]) > 0.5);
            mc.options.keyLeft.setDown(false);
            mc.options.keyJump.setDown(false);
        });

        // 3. TRIP as OMORI runs at whom it trips in leaps (the user's "bunny hop"): from two distances, to be caught at different
        // moments of a leap. It used to be thrown at its target by as much as gets one standing on the ground there: in the air
        // that carried it past its target, and its shove threw it back the way OMORI had come.
        double[] fromZ = {986.5, 988.3};
        boolean[] leaping = {false, false};
        for (int run = 0; run < fromZ.length; run++) {
            int n = run;
            // {its motion's time, OMORI's z and x, its target's z, on the floor}
            List<double[]> ran = new ArrayList<>();
            commands(1, "gamemode survival", "gamemode creative", "kill @e[type=husk,distance=..60]", "emotion @s neutral", "followup energy 10",
                    "execute in minecraft:overworld run tp @s 1000.5 -60 " + fromZ[run] + " 0 0", "summon minecraft:husk 1000.5 -60 1003.7 {" + still + "}");
            step(20, () -> {
                cameraAt(null, null);
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                mc.options.hideGui = true;
            });
            serverCheck(5, "(TRIP ready, a husk " + (1003.7 - fromZ[run]) + " blocks ahead)", player -> {
                Husk husk = followUpHusk(player);
                if (husk == null) {
                    return false;
                }
                was[0] = husk.position();
                return com.omori.omorimod.followup.FollowUps.armForTests(player, trip);
            });
            step(2, () -> {
                mc.options.keyUp.setDown(true);
                mc.options.keySprint.setDown(true);
                mc.options.keyJump.setDown(true);
            });
            until(90, "OMORI runs at it in leaps: TRIP as it comes within 4 blocks of it", () -> {
                if (com.omori.omorimod.client.FollowUpClient.actForTests(mc.player) != com.omori.omorimod.network.FollowUpActPayload.TRIP) {
                    return false;
                }
                leaping[n] = !mc.player.onGround();
                LOGGER.info("[OMORITEST] inertia: TRIP begins with OMORI {} blocks from its target, {} over the floor, going {} a tick", 1003.7 - mc.player.getZ(),
                        mc.player.getY() + 60, mc.player.getDeltaMovement());
                return true;
            });
            for (int i = 0; i < com.omori.omorimod.followup.FollowUps.TRIP_TICKS + 8; i++) {
                int at = i;
                step(1, () -> {
                    Husk husk = mc.level.getEntitiesOfClass(Husk.class, mc.player.getBoundingBox().inflate(30)).stream().findFirst().orElse(null);
                    ran.add(new double[]{com.omori.omorimod.client.FollowUpClient.timeForTests(mc.player), mc.player.getZ(), mc.player.getX(),
                            husk == null ? Double.NaN : husk.getZ(), mc.player.onGround() ? 1 : 0});
                    if (at < 14 && at % 2 == 0) {
                        screenshot("omoritest_inertia_trip_" + (n + 1) + "_" + (at / 2 + 1) + ".png");
                    }
                    if (at == com.omori.omorimod.followup.FollowUps.TRIP_TICKS + 2) {
                        // (Its keys held all through it, and a moment more: let go of.)
                        mc.options.keyUp.setDown(false);
                        mc.options.keySprint.setDown(false);
                        mc.options.keyJump.setDown(false);
                    }
                });
            }
            step(1, () -> {
                // How near its target's middle its own got along its run (never past it: more than nothing), where it shoved
                // from, and how far it went from there until it was over.
                double nearest = ran.stream().filter(r -> r[0] >= 0).mapToDouble(r -> 1003.7 - r[1]).min().orElse(-9);
                double[] shove = ran.stream().filter(r -> r[0] >= com.omori.omorimod.followup.FollowUps.TRIP_SHOVE).findFirst().orElse(null);
                double gap = shove == null ? -9 : 1003.7 - shove[1], aside = shove == null ? 9 : Math.abs(shove[2] - 1000.5);
                double after = shove == null ? 9 : ran.stream().filter(r -> r[0] >= com.omori.omorimod.followup.FollowUps.TRIP_SHOVE)
                        .mapToDouble(r -> Math.hypot(r[1] - shove[1], r[2] - shove[2])).max().orElse(9);
                LOGGER.info("[OMORITEST] inertia: TRIP in leaps (run {}): its middle got within {} blocks of its target's; it shoved from {} before it ({} to"
                        + " its side), and went {} from there until it was over", n + 1, nearest, gap, aside, after);
                check("TRIP begun as OMORI runs at its target in leaps: brought right before it for its shove, never past it; and there it stays, its keys"
                        + " held all through", nearest > 0.7 && gap > 0.75 && gap < 1.1 && aside < 0.2 && after < 0.1);
            });
            serverCheck(12, "...its target thrown the way OMORI ran at it (south), about seven blocks", player -> {
                Husk husk = followUpHusk(player);
                if (husk == null) {
                    return false;
                }
                Vec3 thrown = husk.position().subtract(was[0]);
                LOGGER.info("[OMORITEST] inertia: TRIP in leaps: its target thrown {} (OMORI at {} as the server has it)", thrown, player.position());
                return thrown.z > 6 && thrown.z < 8.6 && Math.abs(thrown.x) < 1 && com.omori.omorimod.followup.FollowUps.running(player) == null;
            });
            step(1, () -> {
                mc.options.keyUp.setDown(false);
                mc.options.keySprint.setDown(false);
                mc.options.keyJump.setDown(false);
            });
        }
        step(1, () -> check("(at least one of those TRIPs began with OMORI off the floor, in a leap)", leaping[0] || leaping[1]));

        // 4. FINAL STRIKE as its knife hit lands while it goes to its left in a leap, its keys held all through: its camera leaves
        // it as it begins (what kept it leaping and sliding to its left, into its target).
        List<float[]> looks = new ArrayList<>();
        commands(1, "kill @e[type=husk,distance=..60]", "gamemode survival", "gamemode creative", "followup energy 10", arena,
                "summon minecraft:husk 1000.5 -60 1003.6 {" + still + "}");
        step(20, () -> {
            cameraAt(null, null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = true;
            track.clear();
            looks.clear();
        });
        serverCheck(5, "(FINAL STRIKE ready)", player -> com.omori.omorimod.followup.FollowUps.armForTests(player, finalStrike));
        step(2, () -> {
            mc.options.keyLeft.setDown(true);
            mc.options.keyJump.setDown(true);
        });
        serverCheck(5, "its knife hit lands as it goes to its left in a leap: FINAL STRIKE", player -> {
            Husk husk = followUpHusk(player);
            if (husk == null) {
                return false;
            }
            husk.invulnerableTime = 0;
            fullSwing(player);
            player.attack(husk);
            return com.omori.omorimod.followup.FollowUps.running(player) == finalStrike;
        });
        until(10, "its client: FINAL STRIKE, its camera off to one side of the two", () -> {
            if (com.omori.omorimod.client.FollowUpClient.actForTests(mc.player) != com.omori.omorimod.network.FollowUpActPayload.FINAL_STRIKE
                    || !com.omori.omorimod.client.FollowUpClient.cameraForTests()) {
                return false;
            }
            LOGGER.info("[OMORITEST] inertia: FINAL STRIKE begins with OMORI at {} ({} over the floor), going {} a tick", mc.player.position(),
                    mc.player.getY() + 60, mc.player.getDeltaMovement());
            return true;
        });
        for (int i = 0; i < 44; i++) {
            int at = i;
            step(1, () -> {
                tracked.run();
                looks.add(new float[]{mc.player.getXRot(), Mth.wrapDegrees(mc.player.getYRot() - mc.player.yBodyRot)});
                if (at == 3 || at == 8 || at == 15 || at == 24 || at == 36) {
                    screenshot("omoritest_inertia_final_" + at + ".png");
                }
            });
        }
        step(1, () -> {
            // Once it has been brought up to its target: where it is, and what becomes of it from then on.
            int from = com.omori.omorimod.followup.FollowUps.FINAL_STRIKE_STEPS_IN + 5;
            double[] there = track.get(from);
            double apart = Math.hypot(there[0] - 1000.5, there[2] - 1003.6), strays = strayed(track.subList(from, track.size()), new Vec3(there[0], there[1], there[2]), 0);
            int hops = hops(track);
            float down = -90, up = 90;
            for (float[] look : looks.subList(from, looks.size())) {
                down = Math.max(down, look[0]);
                up = Math.min(up, look[0]);
            }
            LOGGER.info("[OMORITEST] inertia: FINAL STRIKE begun in a leap to its left: brought to {} blocks from its target's middle ({} over the floor there);"
                    + " from then on it went {} along the ground and left the floor {} times; its eyes between {} and {} degrees down", apart, there[1] + 60,
                    strays, hops, up, down);
            check("FINAL STRIKE begun as it goes to its left in a leap, its keys held all through: brought right up against its target (0.9 blocks between"
                    + " the two), down on the floor, and there it stays: no leaping, no sliding into it", apart > 1.3 && apart < 1.7 && strays < 0.05 && hops == 0
                    && there[3] > 0 && Math.abs(there[1] + 60) < 0.01);
            check("...its eyes on whom it cuts, hardly down at all (never at the floor)", down < 20 && up > -20);
        });
        serverUntil(80, "(that FINAL STRIKE over)", player -> com.omori.omorimod.followup.FollowUps.running(player) == null);
        step(2, () -> {
            mc.options.keyLeft.setDown(false);
            mc.options.keyJump.setDown(false);
            cameraAt(null, null);
        });
        commands(1, "kill @e[type=husk,distance=..60]");

        section("followups.thrown");
        // A player FINAL STRIKE is done to, at its end (the user's: "al terminar final strike se bugea durante unos frames el jugador
        // que fue atacado y se le descoloca el brazo y la cabeza momentaneamente"). It was let go of two ticks after the last cut,
        // as that cut threw it: out of its guard, its body let round from facing who cut it to where it looked, its head with it,
        // all at once and in the air. Now its motion goes on with it (thrown back, carried, down on its feet, up), its body let
        // round over its last ticks: followed tick by tick here, a player that looks away to its side (the worst of it).
        com.omori.omorimod.testplayer.TestPlayer[] hit = {null};
        // {its motion's time (-1: none), how far its body turned that tick, how far round from its body its head is, its pose as shown...}
        List<float[]> shown = new ArrayList<>();
        Vec3 fromSide = new Vec3(1006.2, -58.4, 1005.4), atThem = new Vec3(1000.5, -59.1, 1005.4);
        // (Seen from their side all through: FINAL STRIKE's own camera goes back into OMORI's head as its motion ends; put back
        // here before the next frame is drawn.)
        boolean[] fromTheirSide = {false};
        step(1, () -> net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderFrameEvent.Pre event) -> {
            if (fromTheirSide[0] && mc.player != null) {
                if (mc.getCameraEntity() == mc.player) {
                    cameraAt(fromSide, atThem);
                }
                // (A camera that has been in a head, even for a tick, comes down from its eyes' height over the next ones.)
                var eyes = (com.omori.omorimod.mixin.client.CameraAccessor) mc.gameRenderer.getMainCamera();
                eyes.omori$setEyeHeight(0);
                eyes.omori$setEyeHeightOld(0);
            }
        }));
        commands(1, "class @s omori", "gamemode survival", "gamemode creative", "difficulty normal", "time set noon", "effect clear @s", "emotion @s neutral",
                "charm @s equip none", "mari reset", "omoriexp @s level 30", "omoriknife set shiny_knife", "followup stage unlocked", "testplayer remove",
                "kill @e[type=husk,distance=..60]", "execute in minecraft:overworld run fill 994 -60 996 1010 -56 1014 air", "followup energy 10", arena);
        step(20, () -> {
            if (mc.screen != null) {
                mc.setScreen(null);
            }
            cameraAt(null, null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = true;
            mc.gui.getChat().clearMessages(false);
            shown.clear();
        });
        serverCheck(2, "(a player three blocks before it, looking away to its side; FINAL STRIKE ready)", player -> {
            hit[0] = com.omori.omorimod.testplayer.TestPlayers.put(player.serverLevel(), new Vec3(1000.5, -60, 1003.4), 90, 1024, false);
            return hit[0] != null && com.omori.omorimod.followup.FollowUps.armForTests(player, finalStrike);
        });
        serverCheck(20, "its knife hit lands on that player: FINAL STRIKE done to it", player -> {
            was[0] = hit[0].position();
            heart[0] = hit[0].getHealth();
            hit[0].invulnerableTime = 0;
            fullSwing(player);
            player.attack(hit[0]);
            return com.omori.omorimod.followup.FollowUps.running(player) == finalStrike && com.omori.omorimod.followup.FollowUps.held(hit[0]);
        });
        until(10, "every client sees it held: guarding itself, its body turned to who cuts it", () -> {
            var there = clientPlayerNamed(mc, hit[0].getGameProfile().getName());
            return there != null && com.omori.omorimod.client.FollowUpClient.actForTests(there) == com.omori.omorimod.network.FollowUpActPayload.HELD
                    && com.omori.omorimod.client.FollowUpClient.actForTests(mc.player) == com.omori.omorimod.network.FollowUpActPayload.FINAL_STRIKE;
        });
        until(120, "(on to its last cut, seen from their side)", () -> {
            var there = clientPlayerNamed(mc, hit[0].getGameProfile().getName());
            if (there == null || com.omori.omorimod.client.FollowUpClient.timeForTests(there) < lastCut - 4) {
                return false;
            }
            cameraAt(fromSide, atThem);
            fromTheirSide[0] = true;
            return true;
        });
        for (int i = 0; i < 32; i++) {
            int at = i;
            step(1, () -> {
                var there = clientPlayerNamed(mc, hit[0].getGameProfile().getName());
                if (there == null) {
                    return;
                }
                float[] pose = com.omori.omorimod.client.FollowUpClient.shownForTests(there);
                float[] row = new float[3 + com.omori.omorimod.client.FollowUpMotion.CHANNELS];
                row[0] = com.omori.omorimod.client.FollowUpClient.timeForTests(there);
                row[1] = Mth.wrapDegrees(there.yBodyRot - there.yBodyRotO);
                row[2] = Mth.wrapDegrees(there.yHeadRot - there.yBodyRot);
                if (pose != null) {
                    System.arraycopy(pose, 0, row, 3, pose.length);
                }
                shown.add(row);
                screenshot(String.format("omoritest_thrown_%02d.png", at));
            });
        }
        step(1, () -> {
            fromTheirSide[0] = false;
            int landed = lastCut + com.omori.omorimod.followup.FollowUps.HELD_LANDS;
            float until = -1, mostLate = 0, mostEnd = 0, leftAtEnd = 0, turnAfter = 0, headAfter = 0;
            int gone = -1;
            for (int i = 0; i < shown.size(); i++) {
                float[] row = shown.get(i);
                if (row[0] < 0) {
                    if (gone < 0) {
                        gone = i;
                    }
                    // (Let go of: how its body turns and where its head is over the next ticks.)
                    if (i - gone < 4) {
                        turnAfter = Math.max(turnAfter, Math.abs(row[1]));
                        headAfter = Math.max(headAfter, Math.abs(row[2]));
                    }
                    continue;
                }
                until = Math.max(until, row[0]);
                float[] before = i > 0 && shown.get(i - 1)[0] >= 0 ? shown.get(i - 1) : null;
                // (Followed once a tick of the game, its motion goes by the clock: a tick of it, more or less, from one to the next.)
                float took = before == null ? 1 : Math.max(0.5F, row[0] - before[0]);
                for (int c = 3; c < row.length; c++) {
                    // (How much its hips are let down for its legs is no part of how it is seen posed: 1 as it stands.)
                    if (c - 3 == com.omori.omorimod.client.FollowUpMotion.GROUND) {
                        continue;
                    }
                    if (before != null && row[0] > lastCut + 3) {
                        mostLate = Math.max(mostLate, Math.abs(row[c] - before[c]) / took);
                    }
                    if (before != null && row[0] > landed - 3) {
                        mostEnd = Math.max(mostEnd, Math.abs(row[c] - before[c]) / took);
                    }
                    if (row[0] > landed - 1.2F) {
                        leftAtEnd = Math.max(leftAtEnd, Math.abs(row[c]));
                    }
                }
            }
            LOGGER.info("[OMORITEST] thrown: its motion shown until {} (its last cut {}, over at {}); the most any of its pose changed a tick once thrown: {};"
                    + " over its last 3 ticks: {}; what was left of it in its last tick: {}; let go of, its body turned at most {} degrees a tick and its head"
                    + " was at most {} degrees round from it", until, lastCut, landed, mostLate, mostEnd, leftAtEnd, turnAfter, headAfter);
            check("a player FINAL STRIKE is done to: its motion goes on past the last cut (thrown, carried, down, up: " + com.omori.omorimod.followup.FollowUps.HELD_LANDS
                    + " ticks), not let go of in the air", gone > 0 && until > landed - 1.5F && until < landed + 0.1F);
            check("...nothing of it left to snap as it is let go of: back on its feet as it stands by itself, its body let round to where it looks, its head"
                    + " where a head goes", leftAtEnd < 0.2F && mostEnd < 0.4F && mostLate < 0.75F && turnAfter < 20 && headAfter < 76);
        });
        serverCheck(6, "...thrown about four blocks by its last cut, on its feet again; its own again", player -> {
            Vec3 thrown = hit[0].position().subtract(was[0]);
            LOGGER.info("[OMORITEST] thrown: {} ({} blocks), on the floor {}, took {}", thrown, thrown.horizontalDistance(), hit[0].onGround(), heart[0] - hit[0].getHealth());
            return thrown.horizontalDistance() > 3 && thrown.horizontalDistance() < 5.4 && thrown.z > 3 && hit[0].onGround()
                    && !com.omori.omorimod.followup.FollowUps.held(hit[0]) && com.omori.omorimod.followup.FollowUps.running(player) == null;
        });
        step(1, () -> cameraAt(null, null));
        commands(1, "testplayer remove", "followup energy 0");

        section("followups.edge");
        // The user's: "revisar las animaciones de las skills de followup para asegurarte que el cuchillo golpee con la parte del filo".
        // Its knife as it is really drawn in its hand (client/KnifeSparkles: its picture's own handle, tip and cutting edge, where
        // the game puts them each frame), through each cut of the two follow-ups that cut: which way its blade is going as the
        // cut lands, and how much of that is its cutting edge's own way (1: edge first; 0: its flat; -1: its back first).
        // {its motion's time, its handle's middle (3), its tip (3), its cutting edge's way (3)}
        List<double[]> knife = java.util.Collections.synchronizedList(new ArrayList<>());
        boolean[] watching = {false};
        int[] drawn = {0};
        step(1, () -> net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderFrameEvent.Post event) -> {
            int now = com.omori.omorimod.client.KnifeSparkles.heldDrawn;
            if (!watching[0] || now == drawn[0] || mc.player == null) {
                return;
            }
            drawn[0] = now;
            float t = com.omori.omorimod.client.FollowUpClient.timeForTests(mc.player);
            if (t < 0) {
                return;
            }
            // (Its motion's time as its knife was drawn, a moment before this.)
            t -= (net.minecraft.Util.getMillis() - com.omori.omorimod.client.KnifeSparkles.heldAt) / 50F;
            Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
            var handle = com.omori.omorimod.client.KnifeSparkles.heldHandle;
            var tip = com.omori.omorimod.client.KnifeSparkles.heldTip;
            var edge = com.omori.omorimod.client.KnifeSparkles.heldEdge;
            knife.add(new double[]{t, eye.x + handle.x, eye.y + handle.y, eye.z + handle.z, eye.x + tip.x, eye.y + tip.y, eye.z + tip.z, edge.x, edge.y, edge.z});
        }));
        commands(1, "class @s omori", "gamemode creative", "difficulty peaceful", "time set noon", "effect clear @s", "emotion @s neutral", "mari reset",
                "followup stage unlocked", "omoriknife set shiny_knife", arena, "kill @e[type=husk,distance=..60]", "testplayer remove",
                "execute in minecraft:overworld run fill 994 -60 996 1007 -56 1012 air");
        step(20, () -> {
            if (mc.screen != null) {
                mc.setScreen(null);
            }
            mc.options.hideGui = true;
            mc.gui.getChat().clearMessages(false);
            cameraAt(new Vec3(1000.5 - 3.6, -59.0, 1000.9), new Vec3(1000.5, -59.15, 1000.9));
            com.omori.omorimod.client.KnifeSparkles.watchHeld = true;
        });
        Object[][] cutting = {{"ATTACK AGAIN", com.omori.omorimod.network.FollowUpActPayload.ATTACK_AGAIN, com.omori.omorimod.followup.FollowUps.AGAIN_TICKS,
                com.omori.omorimod.followup.FollowUps.AGAIN_CUTS},
                {"FINAL STRIKE", com.omori.omorimod.network.FollowUpActPayload.FINAL_STRIKE, lastCut + com.omori.omorimod.followup.FollowUps.FINAL_STRIKE_AFTER,
                        com.omori.omorimod.skill.SkillEffects.finalStrikeCuts()}};
        for (Object[] one : cutting) {
            String name = (String) one[0];
            int act = (Integer) one[1], ticks = (Integer) one[2];
            int[] cuts = (int[]) one[3];
            step(8, () -> {
                knife.clear();
                watching[0] = true;
                com.omori.omorimod.client.FollowUpClient.showForTests(mc.player, act, ticks);
            });
            step(ticks + 3, () -> {
                watching[0] = false;
                double least = 2;
                StringBuilder all = new StringBuilder();
                for (int cut : cuts) {
                    // The last frame a little before the cut lands and the first one just after: its blade's middle from one
                    // to the other, and its edge's way at the two.
                    double[] a = null, b = null;
                    for (double[] k : knife) {
                        if (k[0] >= cut - 1.2 && k[0] <= cut - 0.15) {
                            a = k;
                        } else if (b == null && k[0] >= cut + 0.05 && k[0] <= cut + 0.9) {
                            b = k;
                        }
                    }
                    if (a == null || b == null) {
                        least = -2;
                        all.append(String.format(java.util.Locale.ROOT, "  t %d: not seen", cut));
                        continue;
                    }
                    double wx = (b[1] + b[4] - a[1] - a[4]) / 2, wy = (b[2] + b[5] - a[2] - a[5]) / 2, wz = (b[3] + b[6] - a[3] - a[6]) / 2;
                    double went = Math.sqrt(wx * wx + wy * wy + wz * wz);
                    double ex = a[7] + b[7], ey = a[8] + b[8], ez = a[9] + b[9], el = Math.sqrt(ex * ex + ey * ey + ez * ez);
                    double edgeFirst = went < 1e-6 || el < 1e-6 ? 0 : (wx * ex + wy * ey + wz * ez) / went / el;
                    least = Math.min(least, edgeFirst);
                    all.append(String.format(java.util.Locale.ROOT, "  t %d: %+.2f (%.2f blocks a tick, frames at %.2f and %.2f)", cut, edgeFirst, went / (b[0] - a[0]), a[0], b[0]));
                }
                LOGGER.info("[OMORITEST] edge: {} as drawn ({} frames): its edge's share of its blade's way at each cut:{}", name, knife.size(), all);
                check(name + ": each of its cuts lands with its knife's cutting edge leading, as its knife is really drawn in its hand (least: "
                        + String.format(java.util.Locale.ROOT, "%+.2f", least) + ")", least > 0.6);
            });
        }
        step(1, () -> {
            com.omori.omorimod.client.KnifeSparkles.watchHeld = false;
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
    }
}
