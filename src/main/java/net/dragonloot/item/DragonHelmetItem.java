package net.dragonloot.item;

import net.dragonloot.DragonLoot;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.equipment.ArmorType;

public final class DragonHelmetItem extends DragonArmorItem {
    public static final Identifier TEXTURE = DragonLoot.id("textures/entity/dragon_helmet_3d.png");

    public DragonHelmetItem(Properties properties) {
        super(DragonArmorMaterial.dragon(), ArmorType.HELMET, properties);
    }
}
