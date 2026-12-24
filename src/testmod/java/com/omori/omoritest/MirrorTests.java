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

import static com.omori.omoritest.OmoriTestMod.*;

/** TWOSIDE's mirrors breaking, and OMORI? behind the last (the user's seventh point of 2026-12-24). */
final class MirrorTests {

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
                for (int t : new int[]{3, 6, 9, 12, 15, 20, 28, 44}) {
                    step(3, () -> screenshot("omoritest_mirror_" + (first ? "a" : "b") + (t < 10 ? "0" : "") + t + ".png"));
                }
                step(1, () -> check("...in pieces", BrokenMirrors.bursts() > 0));
            }
        }
        serverUntil(60, "OMORI? behind the last", player -> MirrorFight.mirror() != null && MirrorFight.mirror().fights());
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
