package net.dragonloot.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;

public class DragonArmorItem extends Item {
    private final boolean winged;

    public DragonArmorItem(ArmorMaterial material, ArmorType type, Properties properties) {
        this(material, type, properties, false);
    }

    public DragonArmorItem(ArmorMaterial material, ArmorType type, Properties properties, boolean winged) {
        super(applyArmorProperties(material, type, properties, winged));
        this.winged = winged;
    }

    private static Properties applyArmorProperties(ArmorMaterial material, ArmorType type, Properties properties, boolean winged) {
        Properties configured = properties
                .humanoidArmor(material, type)
                .durability(DragonArmorMaterial.durability(type));
        if (winged) {
            configured = configured.component(DataComponents.GLIDER, Unit.INSTANCE);
        }
        return configured;
    }

    public boolean isWinged() {
        return winged;
    }

    public static void recoverBrokenElytra(LivingEntity entity) {
        ItemStack brokenElytra = new ItemStack(Items.ELYTRA);
        brokenElytra.setDamageValue(brokenElytra.getMaxDamage());
        entity.setItemSlot(EquipmentSlot.CHEST, brokenElytra);
    }
}
