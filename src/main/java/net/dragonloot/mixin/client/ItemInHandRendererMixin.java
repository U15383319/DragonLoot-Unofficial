package net.dragonloot.mixin.client;

import net.dragonloot.init.ModItems;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    @Redirect(
            method = {
                    "evaluateWhichHandsToRender",
                    "selectionUsingItemWhileHoldingBowLike",
                    "isChargedCrossbow"
            },
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z")
    )
    private static boolean dragonloot$matchDragonRangedWeapons(ItemStack stack, Item item) {
        if (stack.is(item)) {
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
