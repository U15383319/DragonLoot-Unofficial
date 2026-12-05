package net.dragonloot.item;

import net.dragonloot.DragonLoot;
import net.dragonloot.config.DragonLootConfig;
import net.dragonloot.init.ModTags;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.component.Weapon;

public class DragonMaceItem extends MaceItem {
    private static final double VANILLA_ATTACK_DAMAGE = 5.0D;

    public DragonMaceItem(Properties properties) {
        super(properties
                .component(DataComponents.TOOL, createToolProperties())
                .component(DataComponents.WEAPON, new Weapon(1))
                .enchantable(DragonLootConfig.toolEnchantability())
                .repairable(ModTags.DRAGON_TOOL_MATERIALS)
                .attributes(createAttributes()
                        .withModifierAdded(Attributes.ATTACK_DAMAGE,
                                new AttributeModifier(BASE_ATTACK_DAMAGE_ID,
                                        VANILLA_ATTACK_DAMAGE + DragonLootConfig.itemBaseDamage() / 5.0D,
                                        AttributeModifier.Operation.ADD_VALUE),
                                EquipmentSlotGroup.MAINHAND)
                        .withModifierAdded(Attributes.SAFE_FALL_DISTANCE,
                                new AttributeModifier(DragonLoot.id("dragon_mace_safe_fall_distance"),
                                        DragonLootConfig.dragonMaceSafeFallDistanceBonus(), AttributeModifier.Operation.ADD_VALUE),
                                EquipmentSlotGroup.MAINHAND)));
    }
}
