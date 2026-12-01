package net.dragonloot.item;

import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Tier;

public class DragonPickaxeItem extends PickaxeItem {
    public DragonPickaxeItem(Tier tier, int attackDamage, float attackSpeed, Properties properties) {
        super(tier, properties.attributes(PickaxeItem.createAttributes(tier, attackDamage, attackSpeed)));
    }
}
