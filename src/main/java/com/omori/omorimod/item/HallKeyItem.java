package com.omori.omorimod.item;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.stairs.HandStairsStory;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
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

/**
 * The KEY at the far end of the RECITAL STAGE's hall (stairs/HandStairs) as a Minecraft item (the creative tab, /give): used
 * by an OMORI, it goes in its POCKET's IMPORTANT things, as coming to it there does, unless it is there already. An error of
 * the game's, as it is in the hall (the user, 2026-12-31: "mi intencion es que se muestre como un error asique deja el sprite
 * realista glicheado"): the photographed one, breaking up all the while (client/glitch/KeyGlitch), its name never whole.
 */
public class HallKeyItem extends Item {

    public HallKeyItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public Component getName(ItemStack stack) {
        return LostDataItem.glitched(Component.translatable(getDescriptionId(stack)).getString(), Util.getMillis());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!JuiceUtil.isOmori(player)) {
            return InteractionResultHolder.fail(stack);
        }
        if (player instanceof ServerPlayer serverPlayer) {
            if (!HandStairsStory.give(serverPlayer)) {
                OmoriMessages.show(serverPlayer, Component.translatable("message." + OmoriMod.MOD_ID + ".hall_key.already"));
                return InteractionResultHolder.fail(stack);
            }
            ModSounds.playAt(serverPlayer, ModSounds.MENU_SELECT);
            OmoriMessages.show(serverPlayer, Component.translatable("message." + OmoriMod.MOD_ID + ".hall_key.got"));
            stack.consume(1, player);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(PocketItem.HALL_KEY.description().copy().withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item." + OmoriMod.MOD_ID + ".hall_key.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
