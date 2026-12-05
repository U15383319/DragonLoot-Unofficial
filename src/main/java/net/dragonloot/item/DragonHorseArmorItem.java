package net.dragonloot.item;

import net.minecraft.world.item.Item;

public class DragonHorseArmorItem extends Item {
    public DragonHorseArmorItem(Properties properties) {
        super(properties.horseArmor(DragonArmorMaterial.dragon()));
    }

    public int getDefense() {
        return DragonArmorMaterial.HORSE_ARMOR_DEFENSE;
    }
}
