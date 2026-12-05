package net.dragonloot.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.dragonloot.init.ModItems;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    @WrapOperation(
            method = {
                    "evaluateWhichHandsToRender",
                    "selectionUsingItemWhileHoldingBowLike",
                    "isChargedCrossbow"
            },
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Ljava/lang/Object;)Z"))
    private static boolean dragonloot$matchDragonRangedWeapons(ItemStack stack, Object item, Operation<Boolean> original) {
        if (original.call(stack, item)) {
            return true;
        }
        if (item == Items.BOW) {
            return stack.is(ModItems.DRAGON_BOW.get());
        }
        if (item == Items.CROSSBOW) {
            return stack.is(ModItems.DRAGON_CROSSBOW.get());
        }
        return false;
    }
}
