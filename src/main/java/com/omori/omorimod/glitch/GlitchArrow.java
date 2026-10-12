package com.omori.omorimod.glitch;

import com.omori.omorimod.headspace.MariEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** A glitch's arrow (or bolt): it goes through "Mari?" and other glitches, and can't be picked up. */
class GlitchArrow extends Arrow {

    GlitchArrow(Level level, LivingEntity shooter) {
        super(level, shooter, new ItemStack(Items.ARROW), null);
        pickup = AbstractArrow.Pickup.DISALLOWED;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return !(entity instanceof com.omori.omorimod.foe.OmoriFoe) && !(entity instanceof MariEntity) && super.canHitEntity(entity);
    }

    /** Aimed at the middle of {@code target}, from its shooter's eyes, at that speed (blocks a tick), a little off. */
    void aimAt(LivingEntity target, float speed, float spread) {
        double dx = target.getX() - getX(), dy = target.getY(0.4) - getY(), dz = target.getZ() - getZ();
        double flat = Math.sqrt(dx * dx + dz * dz);
        shoot(dx, dy + flat * 0.12 * (1.6 / speed), dz, speed, spread);
    }
}
