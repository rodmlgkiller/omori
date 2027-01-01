package com.omori.omorimod.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

import java.util.List;

/**
 * One of OMORI's knives (KnifeKind: the SHINY KNIFE, the KNIFE, the DULL KNIFE, the RUSTY KNIFE, the RED KNIFE; the class
 * keeps the first one's name: it was the only one): as much attack damage as its ATK in OMORI (the SHINY KNIFE's 5:
 * like vanilla, the tooltip counts the 1 of the bare hand), 1.2 attack speed, unbreakable, single target (no sweep); it
 * digs as a pickaxe, an axe and a shovel of its kind's material and Efficiency (KnifeKind: the SHINY KNIFE as iron ones,
 * up to the RED KNIFE as netherite ones with Efficiency V). Omori players always have theirs in the first hotbar slot
 * (see KnifeRules), attack and dig with it whatever is selected; it can never be dropped.
 * <p>
 * Any other one an OMORI holds (out of the creative tab: its own never leaves its slot) is for changing its knife (the
 * user's): held in its main hand, used while sneaking, it is OMORI's knife from then on, and the one it had is in its
 * hand instead (KnifeRules#swap).
 */
public class ShinyKnifeItem extends SwordItem {

    /** The SHINY KNIFE's, added to the player's 1 base attack damage: 5 in total (what OMORI's enemies are measured by: OmoriFoe). */
    public static final double ATTACK_DAMAGE_BONUS = KnifeKind.SHINY.attack() - 1;
    /** 4 - 2.8 = 1.2 attacks per second (before OMORI's SPEED). */
    public static final double ATTACK_SPEED_BONUS = -2.8;

    private final KnifeKind kind;

    public ShinyKnifeItem(KnifeKind kind) {
        super(Tiers.IRON, new Item.Properties()
                .stacksTo(1)
                .rarity(Rarity.COMMON) // white name
                .fireResistant()
                .component(DataComponents.UNBREAKABLE, new Unbreakable(false))
                .attributes(ItemAttributeModifiers.builder()
                        .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID,
                                kind.attack() - 1, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                        .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID,
                                ATTACK_SPEED_BONUS, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                        .build()));
        this.kind = kind;
    }

    /** Which of OMORI's knives it is. */
    public KnifeKind kind() {
        return kind;
    }

    /** (ABBI's RED KNIFE: its name red.) */
    @Override
    public Component getName(ItemStack stack) {
        Component name = super.getName(stack);
        return kind == KnifeKind.RED ? name.copy().withStyle(ChatFormatting.RED) : name;
    }

    /** Q / ctrl+Q never throw it. */
    @Override
    public boolean onDroppedByPlayer(ItemStack item, Player player) {
        return false;
    }

    /**
     * Another knife than its own (that one is in its slot, never in its hand as something held) in an OMORI's main hand,
     * used while it sneaks: its knife is that one from now on, the one it had in its hand instead.
     */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (hand == InteractionHand.MAIN_HAND && player.isShiftKeyDown() && KnifeRules.isOmori(player)
                && player.getInventory().selected != KnifeRules.KNIFE_SLOT) {
            if (player instanceof ServerPlayer server) {
                return InteractionResultHolder.consume(KnifeRules.swap(server, held));
            }
            return InteractionResultHolder.success(held);
        }
        return super.use(level, player, hand);
    }

    /**
     * What OMORI says of it, what else it gives besides its attack damage, and how an OMORI makes it its knife. (Not what it
     * digs as: the user's, "quita las lineas de texto de los cuchillos que dicen como pican como herramientas"; it digs
     * the same, and /omoriknife info still says as what.)
     */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("knife.omori." + kind.id() + ".description").withStyle(ChatFormatting.GRAY));
        String more = kind.stats(false, com.omori.omorimod.stats.StatWords.reader.get());
        if (!more.isEmpty()) {
            lines.add(Component.literal(more).withStyle(ChatFormatting.BLUE));
        }
        lines.add(Component.translatable("knife.omori.swap_hint").withStyle(ChatFormatting.DARK_GRAY));
    }

    /** A knife hits one target: no sword sweep. It digs as a pickaxe, an axe and a shovel do. */
    @Override
    public boolean canPerformAction(ItemStack stack, ItemAbility ability) {
        if (ability == ItemAbilities.PICKAXE_DIG || ability == ItemAbilities.AXE_DIG || ability == ItemAbilities.SHOVEL_DIG) {
            return true;
        }
        return ability != ItemAbilities.SWORD_SWEEP && super.canPerformAction(stack, ability);
    }

    /**
     * One of OMORI's knives as a pickaxe, an axe and a shovel at once (and a sword where a sword is best): what those
     * mine, it mines as fast as its kind does (KnifeKind#digSpeed: the SHINY KNIFE as iron ones, up to the RED KNIFE
     * as netherite ones with Efficiency V). OMORI digs with its own whatever is selected (KnifeRules).
     */
    public static float digSpeed(KnifeKind kind, BlockState state) {
        if (state.is(net.minecraft.world.level.block.Blocks.COBWEB)) return 15;
        if (state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.is(BlockTags.MINEABLE_WITH_AXE) || state.is(BlockTags.MINEABLE_WITH_SHOVEL)) {
            return kind.digSpeed();
        }
        if (state.is(BlockTags.SWORD_EFFICIENT)) return 1.5F;
        return 1;
    }

    /** Whether what it mines drops (its kind's material: the SHINY KNIFE's iron does not dig up what needs a diamond pickaxe). */
    public static boolean digsUp(KnifeKind kind, BlockState state) {
        if (!state.requiresCorrectToolForDrops()) return true;
        if (state.is(kind.tier().getIncorrectBlocksForDrops())) return false;
        return state.is(net.minecraft.world.level.block.Blocks.COBWEB) || state.is(BlockTags.MINEABLE_WITH_PICKAXE)
                || state.is(BlockTags.MINEABLE_WITH_AXE) || state.is(BlockTags.MINEABLE_WITH_SHOVEL);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return digSpeed(kind, state);
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        return digsUp(kind, state);
    }
}
