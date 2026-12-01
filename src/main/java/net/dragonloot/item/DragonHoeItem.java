package net.dragonloot.item;

import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Tier;

public class DragonHoeItem extends HoeItem {
    public DragonHoeItem(Tier tier, int attackDamage, float attackSpeed, Properties properties) {
        super(tier, properties.attributes(HoeItem.createAttributes(tier, attackDamage, attackSpeed)));
    }
}
