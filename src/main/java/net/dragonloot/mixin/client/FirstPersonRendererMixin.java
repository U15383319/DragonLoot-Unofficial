package net.dragonloot.mixin.client;

import net.dragonloot.init.ModItems;
import net.minecraft.client.renderer.FirstPersonRenderer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(FirstPersonRenderer.class)
public abstract class FirstPersonRendererMixin {
    @Redirect(
            method = {
                    "renderHandsWithItems",
                    "renderArmWithItem"
            },
            at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;getItem()Lnet/minecraft/item/Item;")
    )
    private Item dragonloot$treatDragonCrossbowAsCrossbow(ItemStack stack) {
        Item item = stack.getItem();
        return item == ModItems.DRAGON_CROSSBOW.get() ? Items.CROSSBOW : item;
    }
}
