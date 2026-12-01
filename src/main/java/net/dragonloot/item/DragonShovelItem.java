package net.dragonloot.item;

import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.Tier;

public class DragonShovelItem extends ShovelItem {
    public DragonShovelItem(Tier tier, float attackDamage, float attackSpeed, Properties properties) {
        super(tier, properties.attributes(ShovelItem.createAttributes(tier, attackDamage, attackSpeed)));
    }
}
