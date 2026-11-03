package com.omori.omorimod.item;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.tvgirl.RemoteExecutor;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * TV GIRL'S REMOTE EXECUTOR as a Minecraft item (equipped in OMORI's last hotbar slot: tvgirl/RemoteExecutor). Used by an
 * OMORI: her menu of hacks (client/RemoteExecutorScreen), once she has talked it through (else she asks for that first);
 * sneak + use: put away, as snacks and toys are. The equipped one is never dropped.
 */
public class RemoteExecutorItem extends Item {

    public RemoteExecutorItem() {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!JuiceUtil.isOmori(player)) {
            return InteractionResultHolder.fail(stack);
        }
        if (player.isShiftKeyDown()) {
            if (player instanceof ServerPlayer serverPlayer) {
                RemoteExecutor.store(serverPlayer, stack);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        if (!RemoteExecutor.data(player).talked()) {
            if (player instanceof ServerPlayer serverPlayer) {
                RemoteExecutor.talkFirst(serverPlayer);
            }
            return InteractionResultHolder.consume(stack);
        }
        if (level.isClientSide()) {
            RemoteExecutor.openScreen.run();
        } else if (player instanceof ServerPlayer serverPlayer) {
            RemoteExecutor.used(serverPlayer);
        }
        return InteractionResultHolder.consume(stack);
    }

    /** Q / ctrl+Q never throw the equipped one. */
    @Override
    public boolean onDroppedByPlayer(ItemStack item, Player player) {
        return !RemoteExecutor.isEquippedOne(item);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(PocketItem.REMOTE_EXECUTOR.description().copy().withStyle(ChatFormatting.GRAY));
        tooltip.add(PocketItem.REMOTE_EXECUTOR.effect().copy().withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item." + OmoriMod.MOD_ID + ".tv_girls_remote_executor.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
