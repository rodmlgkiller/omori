package com.omori.omoritest;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.battle.OmoriBattle;
import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.blackspace.BlackSpaceSequence;
import com.omori.omorimod.blackspace.DroppedKeys;
import com.omori.omorimod.client.twoside.BrokenMirrors;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.pocket.PocketUtil;
import com.omori.omorimod.skill.Skill;
import com.omori.omorimod.skill.SkillUtil;
import com.omori.omorimod.twoside.MirrorBrain;
import com.omori.omorimod.twoside.MirrorFight;
import com.omori.omorimod.twoside.MirrorOmori;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.List;

import com.omori.omorimod.client.OmoriNameTags;
import com.omori.omorimod.twoside.LooseMirrors;
import net.minecraft.world.phys.AABB;

import static com.omori.omoritest.OmoriTestMod.*;

/** TWOSIDE's mirrors breaking, and OMORI? behind the last (the user's seventh point of 2026-12-24). */
final class MirrorTests {

    /** The two of it out of their eggs, anywhere (the user, 2026-12-24: "hacer 2 versiones y ponerlas en el creative tab"). */
    static void eggs(Minecraft mc) {
        section("bs_mirror_eggs");
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "clear @s", "omoriexp @s level 40", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0",
                "kill @e[type=!player]");
        serverCheck(20, "both in the creative tab", player -> {
            net.minecraft.world.item.CreativeModeTab tab = com.omori.omorimod.item.ModItems.TAB.get();
            tab.buildContents(new net.minecraft.world.item.CreativeModeTab.ItemDisplayParameters(player.serverLevel().enabledFeatures(), true, player.registryAccess()));
            return tab.contains(com.omori.omorimod.item.ModItems.PERFECT_MIRROR_EGG.toStack()) && tab.contains(com.omori.omorimod.item.ModItems.IMPERFECT_MIRROR_EGG.toStack());
        });
        MirrorOmori[] two = {null, null};
        serverCheck(1, "each used on the ground", player -> {
            MirrorBrain.holdForTests = true;
            player.setData(ModAttachments.SKILLS, SkillUtil.get(player).with(0, Skill.STAB.id()).with(1, Skill.HACK_AWAY.id())
                    .with(2, Skill.TRICK.id()).with(3, Skill.EXPLOIT.id()));
            var eggs = List.of(com.omori.omorimod.item.ModItems.PERFECT_MIRROR_EGG, com.omori.omorimod.item.ModItems.IMPERFECT_MIRROR_EGG);
            for (int i = 0; i < 2; i++) {
                var stack = eggs.get(i).toStack();
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
                net.minecraft.core.BlockPos on = net.minecraft.core.BlockPos.containing(player.getX() - 1 + 2 * i, player.getY() - 1, player.getZ() + 4);
                stack.useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND,
                        new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(on).add(0, 0.5, 0), net.minecraft.core.Direction.UP, on, false)));
                if (!stack.isEmpty()) {
                    return false;
                }
            }
            List<MirrorOmori> all = LooseMirrors.all();
            two[0] = all.get(0);
            two[1] = all.get(1);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, com.omori.omorimod.item.ModItems.PERFECT_MIRROR_EGG.toStack());
            player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, com.omori.omorimod.item.ModItems.IMPERFECT_MIRROR_EGG.toStack());
            return all.size() == 2 && two[0].version() == MirrorOmori.Version.PERFECT && two[1].version() == MirrorOmori.Version.IMPERFECT;
        });
        step(30, () -> mc.options.keyPlayerList.setDown(true));
        step(3, () -> screenshot("omoritest_eggs_two.png"));
        step(1, () -> mc.options.keyPlayerList.setDown(false));
        for (int i = 0; i < 2; i++) {
            int n = i;
            serverCheck(1, "the " + (i == 0 ? "PERFECT" : "IMPERFECT") + " one alone, from afar", player -> {
                player.getInventory().clearContent();
                two[1 - n].setHealth(two[1 - n].getMaxHealth());
                if (n == 0) {
                    two[1].discard();
                } else {
                    two[1] = LooseMirrors.put(player, player.position().add(0, 0, 12), 180, MirrorOmori.Version.IMPERFECT);
                }
                player.connection.teleport(1000.5, -60, 1000.5, 0, 0);
                EmotionUtil.setAndSync(two[n], Emotion.NEUTRAL);
                two[n].teleportTo(1000.5, -60, 1012.5);
                return true;
            });
            long[] at = {-1, -1};
            serverCheck(30, "(let go)", player -> {
                two[n].brain().did.clear();
                MirrorBrain.holdForTests = false;
                return two[n].fights();
            });
            serverUntil(200, (n == 0 ? "...it hits at once" : "...it hits, not before it could have seen"), player -> {
                player.setHealth(player.getMaxHealth());
                long now = player.level().getGameTime();
                double apart = two[n].position().subtract(player.position()).horizontalDistance() - 0.6;
                if (at[0] < 0 && apart <= two[n].entityInteractionRange() - 0.35) {
                    at[0] = now;
                }
                if (at[1] < 0 && two[n].brain().did.containsKey(MirrorBrain.Did.HIT)) {
                    at[1] = now;
                    LOGGER.info("[OMORITEST] in its reach at {}, hit {} ticks after", at[0], at[1] - at[0]);
                }
                return at[1] >= 0 && (n == 0 ? at[1] - at[0] <= 2 : at[1] - at[0] >= 5);
            });
            for (Emotion feels : new Emotion[]{Emotion.NEUTRAL, Emotion.HAPPY, Emotion.ANGRY, Emotion.SAD}) {
                int[] ups = {0};
                java.util.Set<String> kinds = new java.util.TreeSet<>();
                serverCheck(1, feels + ", ENERGY 10", player -> {
                    EmotionUtil.setAndSync(two[n], feels);
                    EmotionUtil.setAndSync(player, Emotion.NEUTRAL);
                    two[n].setHealth(two[n].getMaxHealth());
                    OmoriBattle.setEnergyForTests(two[n], 10);
                    two[n].brain().did.clear();
                    return true;
                });
                // (A SAD one may want DEFENSIVE RECOVERY first, and with all its HEART it waits until it wants another.)
                serverUntil(3000, "...a while of it", player -> {
                    player.setHealth(player.getMaxHealth());
                    com.omori.omorimod.battle.PlotArmor.restore(player);
                    two[n].setHealth(two[n].getMaxHealth());
                    if (two[n].tickCount % 200 == 0) {
                        OmoriBattle.setEnergyForTests(two[n], 10);
                    }
                    var now = two[n].brain().doingForTests();
                    if (two[n].tickCount % 25 == 0) {
                        LOGGER.info("[OMORITEST] . {} {} energy {} busy {} armed {} phases {} {} held {} did {} apart {} inReach charge {} OMORI held {}", feels, now, OmoriBattle.energy(two[n]),
                                com.omori.omorimod.followup.FollowUps.busy(two[n]), com.omori.omorimod.followup.FollowUps.armed(two[n]), com.omori.omorimod.followup.HappyFollowUps.phaseForTests(two[n]),
                                com.omori.omorimod.followup.AngryFollowUps.phaseForTests(two[n]), com.omori.omorimod.followup.FollowUps.held(two[n]), two[n].brain().did,
                                two[n].distanceTo(player), two[n].getAttackStrengthScale(0.5F), com.omori.omorimod.followup.FollowUps.held(player));
                    }
                    if (now != null && kinds.add(now.name())) {
                        ups[0]++;
                    }
                    return ups[0] > 0 && now == null && two[n].brain().did.getOrDefault(MirrorBrain.Did.HIT, 0) > 2;
                });
                step(1, () -> LOGGER.info("[OMORITEST] {} feeling {}: did {}, follow-ups {}, right {} wrong {}", two[n].version(), feels, two[n].brain().did, kinds,
                        two[n].brain().rights, two[n].brain().wrongs));
            }
            if (n == 0) {
                step(1, () -> check("...never wrong", two[0].brain().wrongs == 0));
            }
            // Its ENERGY as a fight gives it, HEART low as at a fight's end: what it does with it.
            serverCheck(1, "low, no ENERGY", player -> {
                two[n].brain().usedForTests.clear();
                two[n].brain().tiersForTests.clear();
                EmotionUtil.setAndSync(two[n], Emotion.NEUTRAL);
                OmoriBattle.setEnergyForTests(two[n], 0);
                return true;
            });
            serverUntil(3600, "...six follow-ups on: not the same all the time, each one it had picked and saved up for", player -> {
                player.setHealth(player.getMaxHealth());
                com.omori.omorimod.battle.PlotArmor.restore(player);
                two[n].setHealth(two[n].getMaxHealth() * 0.18F);
                if (two[n].tickCount % 20 == 0) {
                    OmoriBattle.setEnergyForTests(two[n], Math.min(10, OmoriBattle.energy(two[n]) + 1));
                }
                var used = two[n].brain().usedForTests;
                if (used.size() < 6) {
                    return false;
                }
                var tiers = two[n].brain().tiersForTests;
                boolean right = true;
                for (int k = 0; k < used.size(); k++) {
                    int kth = k;
                    right &= java.util.Arrays.stream(Emotion.values()).anyMatch(e -> com.omori.omorimod.followup.FollowUp.of(e)[tiers.get(kth)] == used.get(kth));
                }
                int[] picked = new int[3];
                for (int k = 0; k < 9000; k++) picked[MirrorBrain.pick(two[n].getRandom())]++;
                LOGGER.info("[OMORITEST] {}: {} (which of its three: {}); picked of 9000 {}", two[n].version(), used, tiers, picked);
                return right && new java.util.HashSet<>(tiers).size() >= 2 && java.util.Arrays.stream(picked).allMatch(c -> Math.abs(c - 3000) < 200);
            });
            serverCheck(1, "beaten", player -> {
                MirrorBrain.holdForTests = true;
                two[n].shatters();
                return true;
            });
            step(3, () -> screenshot("omoritest_eggs_glass" + n + ".png"));
            serverCheck(5, "...glass, none left", player -> LooseMirrors.all().isEmpty()
                    && player.getServer().getPlayerList().getPlayers().stream().noneMatch(MirrorOmori::is));
        }
        serverCheck(1, "(as it was)", player -> {
            MirrorBrain.holdForTests = false;
            return true;
        });
    }


    private MirrorTests() {
    }

    private static final int MAP = MirrorFight.MAP;

    private static int pocket(MirrorOmori mirror) {
        return Arrays.stream(PocketItem.values()).mapToInt(i -> PocketUtil.get(mirror).count(i)).sum();
    }

    static void all(Minecraft mc) {
        section("bs_15_mirror");
        serverCheck(1, "held at first", player -> MirrorBrain.holdForTests = true);
        ZoneTests.enter(15);
        commands(1, "gamemode survival");
        BlackSpaceSequence sequence = BlackSpaceSequence.onMap(MAP);
        serverCheck(1, "its skills", player -> {
            player.setData(ModAttachments.SKILLS, SkillUtil.get(player).with(0, Skill.STAB.id()).with(1, Skill.HACK_AWAY.id())
                    .with(2, Skill.TRICK.id()).with(3, Skill.EXPLOIT.id()));
            SkillUtil.sync(player);
            EmotionUtil.setAndSync(player, Emotion.HAPPY);
            return sequence.key() == null;
        });
        List<BlackSpaceSequence.Event> mirrors = sequence.events().stream().filter(e -> e.after() != null).toList();
        for (int i = 0; i < mirrors.size(); i++) {
            BlackSpaceSequence.Event event = mirrors.get(i);
            boolean first = i == 0, last = i == mirrors.size() - 1;
            Vec3 at = BlackSpace.tileCentre(MAP, new int[]{event.x(), event.y()});
            // (From the side of the middle.)
            Vec3 way = BlackSpace.tileCentre(MAP, new int[]{15, 15}).subtract(at).multiply(1, 0, 1).normalize();
            serverCheck(2, "before the mirror at " + event.x() + "," + event.y(), player -> {
                Vec3 on = at.add(way.scale(2.6));
                player.setDeltaMovement(Vec3.ZERO);
                player.connection.teleport(on.x, on.y, on.z, (float) Math.toDegrees(Math.atan2(way.x, -way.z)), 0);
                return MirrorFight.mirror() == null;
            });
            if (first || last) {
                Vec3 side = new Vec3(-way.z, 0, way.x);
                step(20, () -> cameraAt(at.add(way.scale(4.2)).add(side.scale(1.6)).add(0, 1.9, 0), at.add(0, 1.3, 0)));
                step(4, () -> screenshot("omoritest_mirror_" + (first ? "a" : "b") + "00.png"));
            }
            serverCheck(1, "...broken", player -> {
                BlackSpace.useForTests(player, MAP, event.x(), event.y());
                return BlackSpace.switched(player, MAP, event);
            });
            if (first || last) {
                int[] ticks = {3, 8, 14, 20, 26, 40, 46, 49, 52, 54, 57, 62, 72};
                for (int k = 0; k < ticks.length; k++) {
                    int t = ticks[k];
                    step(k == 0 ? 3 : t - ticks[k - 1], () -> screenshot("omoritest_mirror_" + (first ? "a" : "b") + (t < 10 ? "0" : "") + t + ".png"));
                }
                step(1, () -> check("...no shards thrown about", BrokenMirrors.bursts() == 0));
                if (first) {
                    step(1, () -> cameraAt(at.add(way.scale(1.9)).add(0, 2, 0), at.add(0, 0.1, 0)));
                    step(6, () -> screenshot("omoritest_mirror_left.png"));
                }
            }
        }
        BlackSpaceSequence.Event lastOne = mirrors.get(mirrors.size() - 1);
        serverUntil(100, "OMORI? in the last one's place", player -> MirrorFight.mirror() != null
                && MirrorFight.mirror().position().subtract(BlackSpace.tileCentre(MAP, new int[]{lastOne.x(), lastOne.y()})).horizontalDistance() < 1);
        serverCheck(1, "...nothing of it in OMORI's way", player -> {
            Vec3 at = BlackSpace.tileCentre(MAP, new int[]{lastOne.x(), lastOne.y()});
            return player.level().noCollision(player, new AABB(at.x - 0.8, at.y + 0.1, at.z - 0.8, at.x + 0.8, at.y + 1.8, at.z + 0.8));
        });
        step(1, () -> mc.options.keyPlayerList.setDown(true));
        step(3, () -> screenshot("omoritest_mirror_tab.png"));
        step(1, () -> {
            mc.options.keyPlayerList.setDown(false);
            check("...its own skin in the list", mc.getConnection().getOnlinePlayers().stream().filter(i -> MirrorOmori.is(i.getProfile().getId()))
                    .anyMatch(i -> OmoriNameTags.tabSkin(i, i.getSkin()).texture().getPath().contains("cracked")));
        });
        serverUntil(60, "...it fights", player -> MirrorFight.mirror() != null && MirrorFight.mirror().fights());
        serverCheck(1, "...as OMORI is: HEART, JUICE, ATK, skills; seven things; no key had", player -> {
            MirrorOmori mirror = MirrorFight.mirror();
            LOGGER.info("[OMORITEST] OMORI? HEART {} JUICE {} hit {} skills {} pocket {} | OMORI's {} {} {}", mirror.getMaxHealth(), JuiceUtil.get(mirror).max(),
                    mirror.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE), SkillUtil.get(mirror).slots(), PocketUtil.get(mirror),
                    player.getMaxHealth(), JuiceUtil.get(player).max(), player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE));
            return mirror.getMaxHealth() == player.getMaxHealth() && JuiceUtil.get(mirror).max() == JuiceUtil.get(player).max()
                    && SkillUtil.get(mirror).slots().equals(SkillUtil.get(player).slots()) && pocket(mirror) == MirrorOmori.ITEMS
                    && !BlackSpace.progress(player).keyFound(sequence.index()) && DroppedKeys.at(player, MAP) == null;
        });
        for (int[] from : new int[][]{{2, 0}, {-2, 1}}) {
            serverCheck(1, "(seen)", player -> {
                Vec3 p = MirrorFight.mirror().position(), way = Vec3.directionFromRotation(0, MirrorFight.mirror().getYRot()), left = new Vec3(way.z, 0, -way.x);
                mc.execute(() -> cameraAt(p.add(way.scale(from[0])).add(left.scale(1.1)).add(0, 1.7, 0), p.add(0, 1.1, 0)));
                return true;
            });
            step(4, () -> screenshot("omoritest_mirror_look" + from[1] + ".png"));
        }
        step(1, () -> check("...told as OMORI is, its skin cracked", mc.level.players().stream().filter(MirrorOmori::is)
                .anyMatch(p -> ((AbstractClientPlayer) p).getSkin().texture().getPath().contains("cracked"))));
        step(1, () -> cameraAt(null, null));
        // It fights: a while feeling each.
        for (Emotion feels : new Emotion[]{Emotion.NEUTRAL, Emotion.HAPPY, Emotion.ANGRY, Emotion.SAD}) {
            long[] since = {0};
            float[] took = {0, 0};
            serverCheck(1, feels + ": it fights", player -> {
                MirrorOmori mirror = MirrorFight.mirror();
                EmotionUtil.setAndSync(player, Emotion.NEUTRAL);
                EmotionUtil.setAndSync(mirror, feels);
                mirror.setHealth(mirror.getMaxHealth());
                OmoriBattle.setEnergyForTests(mirror, 10);
                mirror.brain().did.clear();
                since[0] = player.level().getGameTime();
                MirrorBrain.holdForTests = false;
                player.setHealth(player.getMaxHealth());
                took[1] = player.getHealth();
                return true;
            });
            boolean[] shot = {false, false, false};
            step(1, () -> {
            });
            for (int i = 0; i < 4; i++) {
                int n = i;
                serverCheck(80, "...it goes on", player -> {
                    MirrorOmori mirror = MirrorFight.mirror();
                    LOGGER.info("[OMORITEST] {} {}: did {} | HEART {} ENERGY {} JUICE {} feels {}, {} away; OMORI has {}; at {}", feels, n, mirror.brain().did, mirror.getHealth(),
                            OmoriBattle.energy(mirror), JuiceUtil.get(mirror).current(), EmotionUtil.get(mirror), String.format("%.1f", mirror.distanceTo(player)), player.getHealth(), mirror.position());
                    com.omori.omorimod.battle.PlotArmor.restore(player);
                    player.setHealth(player.getMaxHealth());
                    if (n == 1) {
                        OmoriBattle.setEnergyForTests(mirror, 10);
                    }
                    return true;
                });
                step(1, () -> screenshot("omoritest_mirror_" + feels.name().toLowerCase() + n + ".png"));
            }
            serverCheck(1, "...hit, and more than that", player -> MirrorFight.mirror().brain().did.containsKey(MirrorBrain.Did.HIT)
                    && MirrorFight.mirror().brain().did.size() > 1);
        }
        serverCheck(1, "low, it eats", player -> {
            MirrorFight.mirror().setHealth(MirrorFight.mirror().getMaxHealth() * 0.3F);
            return true;
        });
        serverUntil(300, "...it does", player -> {
            player.setHealth(player.getMaxHealth());
            return pocket(MirrorFight.mirror()) < MirrorOmori.ITEMS && MirrorFight.mirror().brain().did.containsKey(MirrorBrain.Did.EAT);
        });
        // (An OMORI's blow may miss.)
        serverUntil(60, "beaten once: it does not succumb", player -> {
            MirrorBrain.holdForTests = true;
            MirrorFight.mirror().invulnerableTime = 0;
            MirrorFight.mirror().hurt(player.damageSources().playerAttack(player), 9999);
            LOGGER.info("[OMORITEST] struck: HEART {}", MirrorFight.mirror().getHealth());
            return MirrorFight.mirror() != null && MirrorFight.mirror().getHealth() == 1;
        });
        serverCheck(80, "...and again: glass", player -> {
            Vec3 p = MirrorFight.mirror().position(), way = player.position().subtract(p).multiply(1, 0, 1).normalize();
            mc.execute(() -> cameraAt(p.add(way.scale(4)).add(0, 2.2, 0), p.add(0, 1, 0)));
            return true;
        });
        serverUntil(60, "(hit)", player -> {
            if (MirrorFight.mirror() != null) {
                MirrorFight.mirror().invulnerableTime = 0;
                MirrorFight.mirror().hurt(player.damageSources().playerAttack(player), 9999);
            }
            return MirrorFight.mirror() == null;
        });
        for (int t : new int[]{1, 2, 3, 4}) {
            step(t == 1 ? 2 : 7, () -> screenshot("omoritest_mirror_glass" + t + ".png"));
        }
        serverCheck(1, "...gone, the key there", player -> MirrorFight.mirror() == null && DroppedKeys.at(player, MAP) != null
                && player.getServer().getPlayerList().getPlayer(MirrorOmori.ID) == null);
        step(30, () -> screenshot("omoritest_mirror_key.png"));
        step(1, () -> cameraAt(null, null));
        serverCheck(1, "to it", player -> {
            Vec3 at = DroppedKeys.at(player, MAP);
            player.connection.teleport(at.x, at.y, at.z, 0, 0);
            return true;
        });
        serverUntil(60, "...had", player -> BlackSpace.progress(player).keyFound(sequence.index()));
        serverCheck(90, "...and no other OMORI?", player -> {
            MirrorBrain.holdForTests = false;
            return MirrorFight.mirror() == null;
        });
        step(1, () -> mc.setScreen(null));
    }
}
