package net.dragonloot.mixin;

import net.dragonloot.init.ModTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemEntity.class)
abstract class ItemEntityMixin {
    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void dragonloot$resistExplosion(DamageSource source, float amount, CallbackInfoReturnable<Boolean> callback) {
        if (source.is(DamageTypeTags.IS_EXPLOSION)
                && ((ItemEntity) (Object) this).getItem().is(ModTags.EXPLOSION_RESISTANT)) {
            callback.setReturnValue(false);
        }
    }
}
