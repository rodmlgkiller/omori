package com.omori.omorimod.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

/**
 * OMORI's SHINY KNIFE: 5 attack damage (like vanilla, the tooltip counts the 1 of the bare hand), 1.2 attack speed,
 * unbreakable, single target (no sweep); it digs as an iron pickaxe, axe and shovel. Omori players always have it in
 * the first hotbar slot (see KnifeRules), attack and dig with it whatever is selected; it
 * can never be dropped.
 */
public class ShinyKnifeItem extends SwordItem {

    /** Added to the player's 1 base attack damage: 5 in total. */
    public static final double ATTACK_DAMAGE_BONUS = 4;
    /** 4 - 2.8 = 1.2 attacks per second (before OMORI's SPEED). */
    public static final double ATTACK_SPEED_BONUS = -2.8;

    public ShinyKnifeItem() {
        super(Tiers.IRON, new Item.Properties()
                .stacksTo(1)
                .rarity(Rarity.COMMON) // white name
                .fireResistant()
                .component(DataComponents.UNBREAKABLE, new Unbreakable(false))
                .attributes(ItemAttributeModifiers.builder()
                        .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID,
                                ATTACK_DAMAGE_BONUS, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                        .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID,
                                ATTACK_SPEED_BONUS, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                        .build()));
    }

    /** Q / ctrl+Q never throw it. */
    @Override
    public boolean onDroppedByPlayer(ItemStack item, Player player) {
        return false;
    }

    /** A knife hits one target: no sword sweep. It digs as an iron pickaxe, axe and shovel do. */
    @Override
    public boolean canPerformAction(ItemStack stack, ItemAbility ability) {
        if (ability == ItemAbilities.PICKAXE_DIG || ability == ItemAbilities.AXE_DIG || ability == ItemAbilities.SHOVEL_DIG) {
            return true;
        }
        return ability != ItemAbilities.SWORD_SWEEP && super.canPerformAction(stack, ability);
    }

    /**
     * OMORI's knife as an iron pickaxe, axe and shovel at once (and a sword where a sword is best): what those mine,
     * it mines as fast. OMORI digs with it whatever is selected (KnifeRules).
     */
    public static float digSpeed(BlockState state) {
        if (state.is(net.minecraft.world.level.block.Blocks.COBWEB)) return 15;
        if (state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.is(BlockTags.MINEABLE_WITH_AXE) || state.is(BlockTags.MINEABLE_WITH_SHOVEL)) {
            return Tiers.IRON.getSpeed();
        }
        if (state.is(BlockTags.SWORD_EFFICIENT)) return 1.5F;
        return 1;
    }

    /** Whether what it mines drops (iron's tier: not what needs a diamond pickaxe). */
    public static boolean digsUp(BlockState state) {
        if (!state.requiresCorrectToolForDrops()) return true;
        if (state.is(Tiers.IRON.getIncorrectBlocksForDrops())) return false;
        return state.is(net.minecraft.world.level.block.Blocks.COBWEB) || state.is(BlockTags.MINEABLE_WITH_PICKAXE)
                || state.is(BlockTags.MINEABLE_WITH_AXE) || state.is(BlockTags.MINEABLE_WITH_SHOVEL);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return digSpeed(state);
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        return digsUp(state);
    }
}
