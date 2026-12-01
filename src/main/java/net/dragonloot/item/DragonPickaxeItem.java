package net.dragonloot.item;

import net.minecraft.item.PickaxeItem;
import net.minecraft.item.IItemTier;

public class DragonPickaxeItem extends PickaxeItem {
    public DragonPickaxeItem(IItemTier tier, int attackDamage, float attackSpeed, Properties properties) {
        super(tier, attackDamage, attackSpeed, properties);
    }
}
