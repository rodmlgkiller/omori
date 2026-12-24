package com.omori.omorimod.toy;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.pocket.PocketUtil;
import com.omori.omorimod.skill.SkillUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Using a TOY (asked by the client with UseToyPayload, after picking targets like a skill): it must be in the omori
 * player's hand or POCKET, and is used up. Its effect: {@link ToyEffects}.
 */
public final class ToyUtil {

    /** "All friends": the user and every living entity within this many blocks (the user's choice). */
    public static final double FRIENDS_RANGE = 16;

    private ToyUtil() {
    }

    /** @return true if it was used (and so used up) */
    public static boolean use(ServerPlayer player, Toy toy, boolean fromPocket, List<LivingEntity> requested) {
        if (!JuiceUtil.isOmori(player) || !player.isAlive()) {
            return false;
        }
        // 5 s between TOYS (and the JAMS, snacks, between snacks), from the hand or from the POCKET.
        PocketItem.Category kind = toy.pocketItem().category();
        if (PocketUtil.onCooldown(player, kind)) {
            OmoriMessages.show(player, Component.translatable("message." + OmoriMod.MOD_ID
                    + (kind == PocketItem.Category.TOYS ? ".toy.cooldown" : ".pocket.cooldown")));
            return false;
        }
        List<LivingEntity> targets = targets(player, toy, requested);
        if (targets.isEmpty()) {
            return false;
        }
        if (fromPocket) {
            if (PocketUtil.get(player).count(toy.pocketItem()) <= 0) {
                return false;
            }
            PocketUtil.add(player, toy.pocketItem(), -1);
        } else {
            InteractionHand hand = held(player, toy);
            if (hand == null) {
                return false;
            }
            player.getItemInHand(hand).shrink(1);
        }
        ToyEffects.apply(toy, player, targets);
        PocketUtil.startCooldown(player, kind);
        return true;
    }

    /** The hand holding this toy, or null. */
    private static InteractionHand held(ServerPlayer player, Toy toy) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.is(toy.pocketItem().item())) {
                return hand;
            }
        }
        return null;
    }

    /** The targets the toy really reaches: picked ones in range and sight (the user itself where allowed), or the friends. */
    private static List<LivingEntity> targets(ServerPlayer player, Toy toy, List<LivingEntity> requested) {
        if (toy.target() == Toy.Target.TOAST) {
            // The reviving snacks: on "Mari?" when she is TOAST (JAM PACKETS: every one in range).
            return requested.stream()
                    .filter(t -> t instanceof com.omori.omorimod.headspace.MariEntity m && m.isToast()
                            && player.distanceTo(t) <= SkillUtil.RANGE + 2 && SkillUtil.sees(player, t))
                    .distinct().limit(toy == Toy.JAM_PACKETS ? SkillUtil.MAX_TARGETS : 1).toList();
        }
        if (toy.target() == Toy.Target.FRIENDS) {
            List<LivingEntity> friends = new ArrayList<>(List.of(player));
            friends.addAll(player.serverLevel().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(FRIENDS_RANGE),
                    other -> other != player && other.isAlive() && !other.isSpectator() && other.distanceTo(player) <= FRIENDS_RANGE));
            return friends;
        }
        return com.omori.omorimod.crawler.KingCrawler.atOnce(requested.stream()
                .filter(target -> target == player ? toy.target() == Toy.Target.ANYONE : SkillUtil.canReach(player, target))
                .distinct().toList()).stream()
                .limit(toy.target() == Toy.Target.ALL_FOES ? SkillUtil.MAX_TARGETS : 1)
                .toList();
    }
}
