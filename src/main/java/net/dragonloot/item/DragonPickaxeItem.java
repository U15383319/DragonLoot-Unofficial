package net.dragonloot.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;

public class DragonPickaxeItem extends Item {
    public DragonPickaxeItem(ToolMaterial material, float attackDamage, float attackSpeed, Properties properties) {
        super(properties.pickaxe(material, attackDamage, attackSpeed));
    }
}
