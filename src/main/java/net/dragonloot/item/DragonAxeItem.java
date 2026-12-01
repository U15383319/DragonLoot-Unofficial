package net.dragonloot.item;

import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Tier;

public class DragonAxeItem extends AxeItem {
    public DragonAxeItem(Tier tier, float attackDamage, float attackSpeed, Properties properties) {
        super(tier, properties.attributes(AxeItem.createAttributes(tier, attackDamage, attackSpeed)));
    }
}
