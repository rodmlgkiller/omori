package com.omori.omorimod.headspace;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * STRANGER's spawn egg (the user, 2026-12-27: "que stranger tenga un spawn egg con el bsprite de basil con los ojos rojos de
 * logo"): used on a block, STRANGER there, turned to whoever used it (LooseStranger; one at a time).
 */
public final class StrangerEggItem extends Item {

    public StrangerEggItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() instanceof ServerPlayer player) {
            BlockPos on = context.getClickedPos();
            // (On the block clicked, or in it if it is nothing to stand on: tall grass, a flower.)
            BlockPos at = context.getLevel().getBlockState(on).getCollisionShape(context.getLevel(), on).isEmpty()
                    ? on : on.relative(context.getClickedFace());
            if (!LooseStranger.put(player.serverLevel(), Vec3.atBottomCenterOf(at), player.getYRot() + 180)) {
                player.displayClientMessage(Component.translatable(getDescriptionId() + ".taken"), true);
                return InteractionResult.FAIL;
            }
            context.getItemInHand().consume(1, player);
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".about").withStyle(ChatFormatting.GRAY));
    }
}
