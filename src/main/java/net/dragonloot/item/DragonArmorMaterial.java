package net.dragonloot.item;

import net.dragonloot.DragonLoot;
import net.dragonloot.config.DragonLootConfig;
import net.dragonloot.init.ModTags;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;

import java.util.EnumMap;
import java.util.Map;

public final class DragonArmorMaterial {
    public static final int HORSE_ARMOR_DEFENSE = 22;
    public static final ResourceKey<EquipmentAsset> DRAGON_ASSET =
            ResourceKey.create(EquipmentAssets.ROOT_ID, DragonLoot.id("dragon"));
    public static final ResourceKey<EquipmentAsset> DRAGON_WINGED_ASSET =
            ResourceKey.create(EquipmentAssets.ROOT_ID, DragonLoot.id("dragon_winged"));

    private DragonArmorMaterial() {
    }

    public static ArmorMaterial dragon() {
        return create(DRAGON_ASSET);
    }

    public static ArmorMaterial dragonWinged() {
        return create(DRAGON_WINGED_ASSET);
    }

    private static ArmorMaterial create(ResourceKey<EquipmentAsset> assetId) {
        Map<ArmorType, Integer> defense = new EnumMap<>(ArmorType.class);
        defense.put(ArmorType.HELMET, DragonLootConfig.helmetProtection());
        defense.put(ArmorType.CHESTPLATE, DragonLootConfig.chestProtection());
        defense.put(ArmorType.LEGGINGS, DragonLootConfig.leggingsProtection());
        defense.put(ArmorType.BOOTS, DragonLootConfig.bootsProtection());
        defense.put(ArmorType.BODY, HORSE_ARMOR_DEFENSE);

        return new ArmorMaterial(
                DragonLootConfig.armorDurabilityMultiplier(),
                defense,
                DragonLootConfig.armorEnchantability(),
                SoundEvents.ARMOR_EQUIP_CHAIN,
                DragonLootConfig.armorToughness(),
                DragonLootConfig.armorKnockbackResistance() / 10.0F,
                ModTags.REPAIRS_DRAGON_ARMOR,
                assetId
        );
    }

    public static int durability(ArmorType type) {
        int base = switch (type) {
            case BOOTS -> 28;
            case LEGGINGS -> 32;
            case CHESTPLATE -> 35;
            case HELMET -> 26;
            case BODY -> throw new IllegalArgumentException("Horse armor is not damageable");
        };
        return base * DragonLootConfig.armorDurabilityMultiplier();
    }
}
