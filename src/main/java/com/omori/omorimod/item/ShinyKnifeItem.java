package com.omori.omorimod.item;

import net.minecraft.core.component.DataComponents;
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

/**
 * OMORI's SHINY KNIFE: 5 attack damage (like vanilla, the tooltip counts the 1 of the bare hand), sword attack speed,
 * unbreakable. Omori players always have it in the first hotbar slot (see KnifeRules); it can never be dropped.
 */
public class ShinyKnifeItem extends SwordItem {

    /** Added to the player's 1 base attack damage: 5 in total. */
    public static final double ATTACK_DAMAGE_BONUS = 4;
    /** Vanilla sword speed: 4 - 2.4 = 1.6 attacks per second (before OMORI's SPEED). */
    public static final double ATTACK_SPEED_BONUS = -2.4;

    public ShinyKnifeItem() {
        super(Tiers.IRON, new Item.Properties()
                .stacksTo(1)
                .rarity(Rarity.RARE)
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
}
