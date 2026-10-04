package com.omori.omorimod.hangman;

import com.omori.omorimod.OmoriMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

import java.util.List;

/** Places a HANGMAN KEY (like a spawn egg, drawn as the KEY itself): over the block it is used on. */
public class KeyItem extends Item {

    private final char letter;

    public KeyItem(char letter) {
        super(new Item.Properties());
        this.letter = letter;
    }

    public char letter() {
        return letter;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        KeyEntity key = ModEntities.KEY.get().create(level);
        if (key == null) {
            return InteractionResult.FAIL;
        }
        key.setLetter(letter);
        key.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        level.addFreshEntity(key);
        ItemStack stack = context.getItemInHand();
        if (context.getPlayer() == null || !context.getPlayer().isCreative()) {
            stack.shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Hangman.clue(letter).copy().withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item." + OmoriMod.MOD_ID + ".key.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
