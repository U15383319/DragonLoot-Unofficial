package net.dragonloot.mixin.client;

import net.dragonloot.init.ModItems;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    @ModifyVariable(method = "evaluateWhichHandsToRender", at = @At("STORE"), ordinal = 0)
    private static boolean dragonloot$includeDragonBow(boolean holdingBow, LocalPlayer player) {
        return holdingBow
                || player.getMainHandItem().is(ModItems.DRAGON_BOW.get())
                || player.getOffhandItem().is(ModItems.DRAGON_BOW.get());
    }

    @ModifyVariable(method = "evaluateWhichHandsToRender", at = @At("STORE"), ordinal = 1)
    private static boolean dragonloot$includeDragonCrossbow(boolean holdingCrossbow, LocalPlayer player) {
        return holdingCrossbow
                || player.getMainHandItem().is(ModItems.DRAGON_CROSSBOW.get())
                || player.getOffhandItem().is(ModItems.DRAGON_CROSSBOW.get());
    }

    @ModifyVariable(method = "selectionUsingItemWhileHoldingBowLike", at = @At("STORE"), ordinal = 0)
    private static ItemStack dragonloot$treatUsedDragonRangedAsVanilla(ItemStack usedItem) {
        if (usedItem.is(ModItems.DRAGON_BOW.get())) {
            return new ItemStack(Items.BOW);
        }
        if (usedItem.is(ModItems.DRAGON_CROSSBOW.get())) {
            return new ItemStack(Items.CROSSBOW);
        }
        return usedItem;
    }

    @Inject(method = "isChargedCrossbow", at = @At("RETURN"), cancellable = true)
    private static void dragonloot$matchChargedDragonCrossbow(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && stack.is(ModItems.DRAGON_CROSSBOW.get()) && CrossbowItem.isCharged(stack)) {
            cir.setReturnValue(true);
        }
    }
}
