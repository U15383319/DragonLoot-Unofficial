package net.dragonloot.item;

import net.minecraft.item.ShovelItem;
import net.minecraft.item.IItemTier;

public class DragonShovelItem extends ShovelItem {
    public DragonShovelItem(IItemTier tier, float attackDamage, float attackSpeed, Properties properties) {
        super(tier, attackDamage, attackSpeed, properties);
    }
}
