package com.omori.omorimod.skill;

import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriBattle;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.SkillAnimationPayload;
import com.omori.omorimod.network.SyncSkillsPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Learning, equipping and casting skills. The client copy of the slots (own player only) comes from {@link SyncSkillsPayload}. */
public final class SkillUtil {

    /** Farthest target a skill can be cast on (blocks); the client only offers targets closer than this. */
    public static final double RANGE = 24;
    /** At most this many foes are taken into account by a multi-target skill. */
    public static final int MAX_TARGETS = 32;

    private SkillUtil() {
    }

    public static SkillData get(Player player) {
        return player.getData(ModAttachments.SKILLS);
    }

    /** Skills the player knows: with the omori class, those of its OMORI level plus any given to it ({@link #grant}). */
    public static List<Skill> learned(Player player) {
        if (!ClassUtil.hasClass(player, OmoriClassRules.OMORI)) {
            return List.of();
        }
        int level = OmoriExp.getLevel(player);
        SkillData data = get(player);
        return Arrays.stream(Skill.values())
                .filter(skill -> (skill.unlockLevel() != Skill.NOT_BY_LEVEL && skill.unlockLevel() <= level) || data.isGranted(skill))
                .toList();
    }

    /** Gives a skill whatever the level (OBSERVE, or any for testing: /skill ... grant). */
    public static void grant(ServerPlayer player, Skill skill) {
        player.setData(ModAttachments.SKILLS, get(player).grant(skill));
        sync(player);
    }

    /** Takes a given skill back, and out of its slot. */
    public static void revoke(ServerPlayer player, Skill skill) {
        player.setData(ModAttachments.SKILLS, get(player).revoke(skill));
        sync(player);
    }

    /** Puts a learned skill in a slot ("" empties it), as asked from the SKILLS menu. */
    public static boolean equip(ServerPlayer player, int slot, String id) {
        Skill skill = Skill.byId(id);
        if (slot < 0 || slot >= SkillData.SLOTS || (!id.isEmpty() && (skill == null || !learned(player).contains(skill)))) {
            return false;
        }
        player.setData(ModAttachments.SKILLS, get(player).with(slot, id));
        sync(player);
        return true;
    }

    /**
     * Casts an equipped skill on {@code requested} (one target, the caster itself for self-cast, or every foe the
     * caster saw for multi-target skills): checks it is allowed, spends the JUICE, shows the skill's animation to
     * everyone around the caster and the target, and applies the effect when the animation gets there. Not while
     * another skill is in use, nor during the skill's own cooldown.
     */
    public static boolean cast(ServerPlayer caster, Skill skill, List<LivingEntity> requested) {
        Juice juice = JuiceUtil.get(caster);
        if (!get(caster).has(skill) || !learned(caster).contains(skill) || requested.isEmpty()) {
            return false;
        }
        List<LivingEntity> targets = com.omori.omorimod.crawler.KingCrawler.atOnce(requested.stream()
                .filter(target -> target == caster ? skill.targetsSelf() : canReach(caster, target))
                .distinct().toList()).stream()
                .limit(skill.multiTarget() ? MAX_TARGETS : 1)
                .toList();
        if (targets.isEmpty()) {
            return false;
        }
        LivingEntity target = targets.get(0);
        // (One of the mod's own, at once what it costs in a fight with it: OmoriBattle.)
        int cost = OmoriBattle.skillCost(caster, skill, OmoriBattle.own(caster) || targets.stream().anyMatch(com.omori.omorimod.stats.AsItComes::own));
        String message = SkillTimers.busyTicks(caster) > 0 && !skill.ignoresBusy() ? "busy"
                : SkillTimers.cooldownTicks(caster, skill) > 0 ? "cooldown"
                : juice.current() < cost ? "no_juice"
                : null;
        if (message != null) {
            OmoriMessages.show(caster, Component.translatable("message." + OmoriMod.MOD_ID + ".skill." + message));
            return false;
        }
        JuiceUtil.setAndSync(caster, juice.withCurrent(juice.current() - cost));
        OmoriBattle.skillCast(caster);
        if (!skill.targetsSelf()) {
            OmoriBattle.goesOn(caster);
        }
        SkillTimers.started(caster, skill);
        if (skill == Skill.EXPLOIT) {
            // Its animation and sound depend on the foe's emotion (see SkillEffects#exploit).
        } else if (skill.hitsAll()) {
            // FINAL STRIKE: every cut plays its own sound on the foes (see SkillEffects). The fears: on OMORI.
            if (skill != Skill.FINAL_STRIKE) {
                ModSounds.playAt(caster, ModSounds.forSkill(skill));
            }
        } else if (skill.multiTarget()) {
            // Each hit shows its own animation on the foe it lands on (see SkillEffects).
            ModSounds.playAt(caster, ModSounds.forSkill(skill));
        } else {
            showAnimation(caster, target, skill);
            ModSounds.playAt(skill.playsOnTarget() ? target : caster, ModSounds.forSkill(skill));
            if (skill == Skill.PAINFUL_TRUTH) {
                // SAD POEM's book and its sound on OMORI, while the paper tears on the foe.
                ModSounds.playAt(caster, ModSounds.SKILL_SAD_POEM);
            }
        }
        SkillEffects.schedule(skill, caster, targets);
        return true;
    }

    /** Alive, close enough and in sight of the caster. */
    public static boolean canReach(ServerPlayer caster, LivingEntity target) {
        // ("Mari?" is never a target of OMORI's skills or toys.)
        return target.isAlive() && !(target instanceof com.omori.omorimod.headspace.MariEntity)
                && caster.distanceTo(target) <= RANGE + 2 && sees(caster, target);
    }

    /**
     * Whether {@code viewer} sees {@code target}: a line from its eyes to it with nothing in the way (a {@link SkillSight}:
     * as it says itself). The server's and the client's (client/SkillTargeting) the same.
     */
    public static boolean sees(LivingEntity viewer, LivingEntity target) {
        return target instanceof SkillSight sight ? sight.seenBy(viewer) : viewer.hasLineOfSight(target);
    }

    /**
     * The point of {@code target} that one looking from {@code eye} along {@code look} aims a skill at: its middle (a
     * {@link SkillSight}: what of it is before those eyes).
     */
    public static net.minecraft.world.phys.Vec3 aimedAt(LivingEntity target, net.minecraft.world.phys.Vec3 eye, net.minecraft.world.phys.Vec3 look) {
        return target instanceof SkillSight sight ? sight.aimedAt(eye, look) : target.getBoundingBox().getCenter();
    }

    /** The skill's (first) animation, to everyone around the caster and the target. */
    static void showAnimation(ServerPlayer caster, LivingEntity target, Skill skill) {
        showAnimation(caster, target, skill, 0);
    }

    /** One of the skill's animations (see SkillAnimationPayload#part). */
    static void showAnimation(ServerPlayer caster, LivingEntity target, Skill skill, int part) {
        showAnimation(caster, target, skill.id(), part);
    }

    /**
     * An animation by id: a skill's id, or "toy:" and a toy's id (see SkillAnimations), to everyone around the caster
     * and the target.
     */
    public static void showAnimation(ServerPlayer caster, LivingEntity target, String animationId, int part) {
        // (An OMORI's: with the knife it has, for STAB's knife and the colour of its cuts.)
        int knife = com.omori.omorimod.item.KnifeRules.isOmori(caster) ? com.omori.omorimod.item.KnifeRules.kind(caster).ordinal() : -1;
        SkillAnimationPayload animation = new SkillAnimationPayload(caster.getId(), target.getId(), animationId, part, knife);
        Set<ServerPlayer> viewers = new HashSet<>(viewersOf(caster));
        viewers.addAll(viewersOf(target));
        viewers.forEach(viewer -> PacketDistributor.sendToPlayer(viewer, animation));
    }

    /** Players that can see {@code entity}, and the entity itself if it is a player. */
    private static List<ServerPlayer> viewersOf(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return List.of();
        }
        List<ServerPlayer> viewers = new ArrayList<>(level.getChunkSource().chunkMap.getPlayers(entity.chunkPosition(), false));
        if (entity instanceof ServerPlayer player) {
            viewers.add(player);
        }
        return viewers;
    }

    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new SyncSkillsPayload(get(player)));
    }
}
