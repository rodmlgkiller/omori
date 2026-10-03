package com.omori.omorimod.skill;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.SkillAnimationPayload;
import com.omori.omorimod.network.SyncSkillsPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Arrays;
import java.util.List;

/** Learning, equipping and casting skills. The client copy of the slots (own player only) comes from {@link SyncSkillsPayload}. */
public final class SkillUtil {

    /** Farthest target a skill can be cast on (blocks); the client only offers targets closer than this. */
    public static final double RANGE = 24;

    private SkillUtil() {
    }

    public static SkillData get(Player player) {
        return player.getData(ModAttachments.SKILLS);
    }

    /** Skills the player knows: the omori class and enough OMORI level, like in OMORI. */
    public static List<Skill> learned(Player player) {
        if (!ClassUtil.hasClass(player, OmoriClassRules.OMORI)) {
            return List.of();
        }
        int level = OmoriExp.getLevel(player);
        return Arrays.stream(Skill.values()).filter(skill -> skill.unlockLevel() <= level).toList();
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
     * Casts an equipped skill on {@code target} (the caster itself for self-cast): checks it is allowed, spends the
     * JUICE, shows the skill's animation to everyone around the caster and applies the effect when it ends.
     */
    public static boolean cast(ServerPlayer caster, Skill skill, LivingEntity target) {
        Juice juice = JuiceUtil.get(caster);
        boolean self = target == caster;
        if (!get(caster).has(skill) || !learned(caster).contains(skill) || (self && !skill.targetsSelf())
                || !target.isAlive() || (!self && (caster.distanceTo(target) > RANGE + 2 || !caster.hasLineOfSight(target)))) {
            return false;
        }
        if (juice.current() < skill.juiceCost()) {
            caster.displayClientMessage(Component.translatable("message." + OmoriMod.MOD_ID + ".skill.no_juice"), true);
            return false;
        }
        JuiceUtil.setAndSync(caster, juice.withCurrent(juice.current() - skill.juiceCost()));
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(caster, new SkillAnimationPayload(caster.getId(), skill.id()));
        ModSounds.playAt(caster, ModSounds.forSkill(skill));
        SkillEffects.schedule(skill, caster, target);
        return true;
    }

    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new SyncSkillsPayload(get(player)));
    }
}
