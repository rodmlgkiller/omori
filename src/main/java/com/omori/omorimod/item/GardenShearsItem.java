package com.omori.omorimod.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Unbreakable;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

import java.util.List;

/**
 * STRANGER's weapon (the user: "usara como arma garden shears del juego original [...] similar al cuchillo de omori,
 * tendra sus efectos visuales de daño y sonidos como el cuchillo de omori"): as strong and as quick as the SHINY KNIFE,
 * unbreakable, one target at a time (no sweep). A hit of it looks and sounds as a knife's (stats/OmoriCombat: OMORI's
 * slash over the one hit, its sound, the HEART it took over them), whoever holds it. Its picture: a drawing of our own
 * (tools/stranger/ShearsArt), not OMORI's.
 */
public class GardenShearsItem extends SwordItem {

    public GardenShearsItem() {
        super(Tiers.IRON, new Properties()
                .stacksTo(1)
                .rarity(Rarity.COMMON)
                .fireResistant()
                .component(DataComponents.UNBREAKABLE, new Unbreakable(false))
                .attributes(ItemAttributeModifiers.builder()
                        .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID,
                                ShinyKnifeItem.ATTACK_DAMAGE_BONUS, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                        .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID,
                                ShinyKnifeItem.ATTACK_SPEED_BONUS, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                        .build()));
    }

    /** Whether that one has them in its main hand. */
    public static boolean heldBy(LivingEntity entity) {
        return entity.getMainHandItem().getItem() instanceof GardenShearsItem;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.omori.garden_shears.description").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ItemAbility ability) {
        return ability != ItemAbilities.SWORD_SWEEP && super.canPerformAction(stack, ability);
    }
}
