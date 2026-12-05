package net.dragonloot.item;

import net.dragonloot.mixin.AbstractArrowAccessor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.CrossbowItem;
import org.jspecify.annotations.Nullable;

public class DragonCrossbowItem extends CrossbowItem {
    public DragonCrossbowItem(Properties properties) {
        super(properties);
    }

    @Override
    protected void shootProjectile(LivingEntity shooter, Projectile projectile, int index, float velocity,
                                   float inaccuracy, float angle, @Nullable LivingEntity target) {
        if (projectile instanceof AbstractArrow arrow) {
            arrow.setBaseDamage(((AbstractArrowAccessor) arrow).dragonloot$getBaseDamage() * 1.25D + 1.0D);
        }
        super.shootProjectile(shooter, projectile, index, velocity, inaccuracy, angle, target);
    }
}
