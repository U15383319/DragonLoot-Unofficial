package net.dragonloot.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.dragonloot.config.DragonLootConfig;
import net.dragonloot.init.ModItems;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Player.class)
public abstract class PlayerMixin {
    @WrapOperation(method = "blockUsingItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;getSecondsToDisableBlocking()F"))
    private float dragonloot$extendShieldDisableSeconds(LivingEntity attacker, Operation<Float> original) {
        float seconds = original.call(attacker);
        int bonusTicks = DragonLootConfig.dragonAxeShieldDisableBonusTicks();
        if (seconds > 0.0F && bonusTicks > 0 && attacker.getMainHandItem().is(ModItems.DRAGON_AXE.get())) {
            return seconds + bonusTicks / 20.0F;
        }
        return seconds;
    }
}
