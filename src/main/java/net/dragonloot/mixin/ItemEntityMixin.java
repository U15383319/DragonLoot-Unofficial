package net.dragonloot.mixin;

import net.dragonloot.init.ModTags;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {
    @Shadow
    public abstract ItemStack getItem();

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void dragonloot$preventExplosionDamage(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (source.isExplosion() && getItem().getItem().is(ModTags.EXPLOSION_RESISTANT)) {
            cir.setReturnValue(false);
        }
    }
}
