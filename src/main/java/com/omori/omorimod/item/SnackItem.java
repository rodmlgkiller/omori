package com.omori.omorimod.item;

import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.pocket.PocketUtil;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.function.Supplier;

/**
 * An OMORI snack as a Minecraft item (BREAD...): one per stack. Only omori players can use it: use = eat it (see
 * {@link PocketUtil#eat}), sneak + use = put it in the POCKET for good.
 */
public class SnackItem extends Item {

    private final Supplier<PocketItem> pocketItem;

    public SnackItem(Supplier<PocketItem> pocketItem) {
        super(new Item.Properties().stacksTo(1));
        this.pocketItem = pocketItem;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!JuiceUtil.isOmori(player)) {
            return InteractionResultHolder.fail(stack);
        }
        if (player instanceof ServerPlayer serverPlayer) {
            PocketItem item = pocketItem.get();
            if (player.isShiftKeyDown()) {
                PocketUtil.add(serverPlayer, item, 1);
                ModSounds.playAt(serverPlayer, ModSounds.MENU_SELECT);
                OmoriMessages.show(serverPlayer, Component.translatable("message." + OmoriMod.MOD_ID + ".pocket.stored",
                        item.displayName()));
            } else if (!PocketUtil.eat(serverPlayer, item)) {
                return InteractionResultHolder.fail(stack);
            }
            stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        PocketItem item = pocketItem.get();
        tooltip.add(item.description().copy().withStyle(ChatFormatting.GRAY));
        tooltip.add(item.effect().copy().withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item." + OmoriMod.MOD_ID + ".snack.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
