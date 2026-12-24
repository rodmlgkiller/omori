package com.omori.omorimod.twoside;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** An egg shaped as one of TWOSIDE's mirrors (the user, 2026-12-24): used on a block, an OMORI? of that version there (LooseMirrors). */
public final class MirrorEggItem extends Item {

    private final MirrorOmori.Version version;

    public MirrorEggItem(MirrorOmori.Version version, Properties properties) {
        super(properties);
        this.version = version;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() instanceof ServerPlayer player) {
            Vec3 at = Vec3.atBottomCenterOf(context.getClickedPos().relative(context.getClickedFace()));
            if (!context.getLevel().getBlockState(context.getClickedPos()).getCollisionShape(context.getLevel(), context.getClickedPos()).isEmpty()
                    && LooseMirrors.put(player, at, player.getYRot() + 180, version) == null) {
                player.displayClientMessage(Component.translatable("item.omori.mirror_spawn_egg.most", LooseMirrors.MOST), true);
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
