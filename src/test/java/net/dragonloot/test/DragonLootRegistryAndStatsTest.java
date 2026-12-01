package net.dragonloot.test;

import net.dragonloot.DragonLoot;
import net.dragonloot.init.ModBlocks;
import net.dragonloot.init.ModCreativeTabs;
import net.dragonloot.init.ModEntities;
import net.dragonloot.init.ModItems;
import net.dragonloot.init.ModMenus;
import net.dragonloot.init.ModTags;
import net.dragonloot.item.DragonArmorItem;
import net.dragonloot.item.DragonArmorMaterial;
import net.dragonloot.item.DragonHelmetItem;
import net.dragonloot.item.DragonHorseArmorItem;
import net.dragonloot.item.DragonMaceItem;
import net.dragonloot.item.DragonToolMaterial;
import net.dragonloot.item.DragonTridentItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SmithingTemplateItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DragonLootRegistryAndStatsTest {

    @Test
    void allCoreRegistryEntriesArePresent() {
        List<String> expectedItems = List.of(
                "dragon_scale",
                "dragon_upgrade_smithing_template",
                "dragon_anvil",
                "dragon_horse_armor",
                "dragon_helmet",
                "dragon_chestplate",
                "dragon_leggings",
                "dragon_boots",
                "upgraded_dragon_chestplate",
                "dragon_pickaxe",
                "dragon_axe",
                "dragon_shovel",
                "dragon_hoe",
                "dragon_sword",
                "dragon_mace",
                "dragon_bow",
                "dragon_crossbow",
                "dragon_trident",
                "dragon_shield"
        );

        for (String id : expectedItems) {
            assertTrue(BuiltInRegistries.ITEM.containsKey(DragonLoot.id(id)),
                    () -> "Missing registered item: dragonloot:" + id);
        }

        assertTrue(BuiltInRegistries.BLOCK.containsKey(DragonLoot.id("dragon_anvil")));
        assertTrue(BuiltInRegistries.ENTITY_TYPE.containsKey(DragonLoot.id("dragon_trident")));
        assertTrue(BuiltInRegistries.MENU.containsKey(DragonLoot.id("dragon_anvil")));
        assertTrue(BuiltInRegistries.ARMOR_MATERIAL.containsKey(DragonLoot.id("dragon")));
        assertTrue(BuiltInRegistries.CREATIVE_MODE_TAB.containsKey(DragonLoot.id("dragonloot")));

        assertNotNull(ModBlocks.DRAGON_ANVIL.get());
        assertNotNull(ModEntities.DRAGON_TRIDENT.get());
        assertNotNull(ModMenus.DRAGON_ANVIL.get());
        assertNotNull(ModCreativeTabs.DRAGONLOOT.get());
        assertEquals(DragonLoot.id("explosion_resistant"), ModTags.EXPLOSION_RESISTANT.location());
    }

    @Test
    void dragonArmorMaterialMatchesExpectedStats() {
        ArmorMaterial material = DragonArmorMaterial.DRAGON.value();
        assertEquals(7, material.getDefense(ArmorItem.Type.HELMET));
        assertEquals(10, material.getDefense(ArmorItem.Type.CHESTPLATE));
        assertEquals(9, material.getDefense(ArmorItem.Type.LEGGINGS));
        assertEquals(7, material.getDefense(ArmorItem.Type.BOOTS));
        assertEquals(18, material.getDefense(ArmorItem.Type.BODY));
        assertEquals(15, material.enchantmentValue());
        assertEquals(SoundEvents.ARMOR_EQUIP_CHAIN, material.equipSound());
        assertEquals(3.0F, material.toughness(), 1e-6F);
        assertEquals(0.1F, material.knockbackResistance(), 1e-6F);
        assertTrue(material.repairIngredient().get().test(new ItemStack(ModItems.DRAGON_SCALE.get())));
        assertFalse(material.repairIngredient().get().test(new ItemStack(Items.NETHERITE_INGOT)));

        assertEquals(26 * 37, DragonArmorMaterial.durability(ArmorItem.Type.HELMET));
        assertEquals(35 * 37, DragonArmorMaterial.durability(ArmorItem.Type.CHESTPLATE));
        assertEquals(32 * 37, DragonArmorMaterial.durability(ArmorItem.Type.LEGGINGS));
        assertEquals(28 * 37, DragonArmorMaterial.durability(ArmorItem.Type.BOOTS));
        assertThrows(IllegalArgumentException.class, () -> DragonArmorMaterial.durability(ArmorItem.Type.BODY));
    }

    @Test
    void dragonToolMaterialMatchesExpectedStats() {
        DragonToolMaterial tier = DragonToolMaterial.INSTANCE;
        assertEquals(67 * 37, tier.getUses());
        assertEquals(12.0F, tier.getSpeed(), 1e-6F);
        assertEquals(5.0F, tier.getAttackDamageBonus(), 1e-6F);
        assertEquals(ModTags.INCORRECT_FOR_DRAGON_TOOL, tier.getIncorrectBlocksForDrops());
        assertNotEquals(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, tier.getIncorrectBlocksForDrops());
        assertEquals(DragonLoot.id("incorrect_for_dragon_tool"), ModTags.INCORRECT_FOR_DRAGON_TOOL.location());
        assertEquals(DragonLoot.id("needs_dragon_tool"), ModTags.NEEDS_DRAGON_TOOL.location());
        assertEquals(20, tier.getEnchantmentValue());
        assertTrue(tier.getRepairIngredient().test(new ItemStack(ModItems.DRAGON_SCALE.get())));
        assertFalse(tier.getRepairIngredient().test(new ItemStack(Items.DIAMOND)));
        assertEquals("DRAGON", tier.toString());
    }

    @Test
    void dragonArmorItemsExposeCorrectDurabilityFlightAndTexture() {
        assertEquals(26 * 37, new ItemStack(ModItems.DRAGON_HELMET.get()).getMaxDamage());
        assertEquals(35 * 37, new ItemStack(ModItems.DRAGON_CHESTPLATE.get()).getMaxDamage());
        assertEquals(32 * 37, new ItemStack(ModItems.DRAGON_LEGGINGS.get()).getMaxDamage());
        assertEquals(28 * 37, new ItemStack(ModItems.DRAGON_BOOTS.get()).getMaxDamage());
        assertEquals(35 * 37, new ItemStack(ModItems.UPGRADED_DRAGON_CHESTPLATE.get()).getMaxDamage());

        DragonHelmetItem helmet = assertInstanceOf(DragonHelmetItem.class, ModItems.DRAGON_HELMET.get());
        assertEquals(
                DragonLoot.id("textures/entity/dragon_helmet_3d.png"),
                helmet.getArmorTexture(new ItemStack(helmet), null, EquipmentSlot.HEAD,
                        DragonArmorMaterial.DRAGON.value().layers().getFirst(), false)
        );

        DragonArmorItem chestplate = assertInstanceOf(DragonArmorItem.class, ModItems.DRAGON_CHESTPLATE.get());
        DragonArmorItem winged = assertInstanceOf(DragonArmorItem.class, ModItems.UPGRADED_DRAGON_CHESTPLATE.get());
        assertFalse(chestplate.canElytraFly(new ItemStack(chestplate), null));
        assertTrue(winged.canElytraFly(new ItemStack(winged), null));
    }

    @Test
    void dragonWeaponsAndToolsHaveExpectedAttributesAndDurability() {
        int expectedToolDurability = 67 * 37;

        // Sword: base damage 5 + 3 = 8, speed -2.4, reach +0.5
        ItemStack sword = new ItemStack(ModItems.DRAGON_SWORD.get());
        assertEquals(expectedToolDurability, sword.getMaxDamage());
        assertEquals(8.0D, sumAttribute(sword, Attributes.ATTACK_DAMAGE, EquipmentSlotGroup.MAINHAND), 1e-6D);
        assertEquals(-2.4D, sumAttribute(sword, Attributes.ATTACK_SPEED, EquipmentSlotGroup.MAINHAND), 1e-6D);
        assertEquals(0.5D, sumAttribute(sword, Attributes.ENTITY_INTERACTION_RANGE, EquipmentSlotGroup.MAINHAND), 1e-6D);

        // Axe: base damage 5 + 5 = 10, speed -3.0
        ItemStack axe = new ItemStack(ModItems.DRAGON_AXE.get());
        assertEquals(expectedToolDurability, axe.getMaxDamage());
        assertEquals(10.0D, sumAttribute(axe, Attributes.ATTACK_DAMAGE, EquipmentSlotGroup.MAINHAND), 1e-6D);
        assertEquals(-3.0D, sumAttribute(axe, Attributes.ATTACK_SPEED, EquipmentSlotGroup.MAINHAND), 1e-6D);

        // Pickaxe: base damage 5 + 1 = 6, speed -2.8
        ItemStack pickaxe = new ItemStack(ModItems.DRAGON_PICKAXE.get());
        assertEquals(expectedToolDurability, pickaxe.getMaxDamage());
        assertEquals(6.0D, sumAttribute(pickaxe, Attributes.ATTACK_DAMAGE, EquipmentSlotGroup.MAINHAND), 1e-6D);
        assertEquals(-2.8D, sumAttribute(pickaxe, Attributes.ATTACK_SPEED, EquipmentSlotGroup.MAINHAND), 1e-6D);

        // Shovel: base damage 5 + 1.5 = 6.5, speed -3.0
        ItemStack shovel = new ItemStack(ModItems.DRAGON_SHOVEL.get());
        assertEquals(expectedToolDurability, shovel.getMaxDamage());
        assertEquals(6.5D, sumAttribute(shovel, Attributes.ATTACK_DAMAGE, EquipmentSlotGroup.MAINHAND), 1e-6D);
        assertEquals(-3.0D, sumAttribute(shovel, Attributes.ATTACK_SPEED, EquipmentSlotGroup.MAINHAND), 1e-6D);

        // Hoe: base damage 5 - 4 = 1, speed -2.0
        ItemStack hoe = new ItemStack(ModItems.DRAGON_HOE.get());
        assertEquals(expectedToolDurability, hoe.getMaxDamage());
        assertEquals(1.0D, sumAttribute(hoe, Attributes.ATTACK_DAMAGE, EquipmentSlotGroup.MAINHAND), 1e-6D);
        assertEquals(-2.0D, sumAttribute(hoe, Attributes.ATTACK_SPEED, EquipmentSlotGroup.MAINHAND), 1e-6D);

        // Mace: vanilla 5 + 5/5 = 6, knockback resistance +0.10, enchantability 20, repaired by dragon scale
        DragonMaceItem maceItem = assertInstanceOf(DragonMaceItem.class, ModItems.DRAGON_MACE.get());
        ItemStack mace = new ItemStack(maceItem);
        assertEquals(expectedToolDurability, mace.getMaxDamage());
        assertEquals(6.0D, sumAttribute(mace, Attributes.ATTACK_DAMAGE, EquipmentSlotGroup.MAINHAND), 1e-6D);
        assertEquals(0.10D, sumAttribute(mace, Attributes.KNOCKBACK_RESISTANCE, EquipmentSlotGroup.MAINHAND), 1e-6D);
        assertEquals(20, maceItem.getEnchantmentValue());
        assertTrue(maceItem.isValidRepairItem(mace, new ItemStack(ModItems.DRAGON_SCALE.get())));
        assertFalse(maceItem.isValidRepairItem(mace, new ItemStack(Items.BREEZE_ROD)));

        // Trident: vanilla 8 + 5/5 = 9
        assertEquals(9.0F, DragonTridentItem.attackDamage(), 1e-6F);
        ItemStack trident = new ItemStack(ModItems.DRAGON_TRIDENT.get());
        assertEquals(expectedToolDurability, trident.getMaxDamage());
        assertEquals(9.0D, sumAttribute(trident, Attributes.ATTACK_DAMAGE, EquipmentSlotGroup.MAINHAND), 1e-6D);

        // Bow, Crossbow, Shield durability
        assertEquals(expectedToolDurability, new ItemStack(ModItems.DRAGON_BOW.get()).getMaxDamage());
        assertEquals(expectedToolDurability, new ItemStack(ModItems.DRAGON_CROSSBOW.get()).getMaxDamage());
        assertEquals(expectedToolDurability, new ItemStack(ModItems.DRAGON_SHIELD.get()).getMaxDamage());

        // Horse armor
        DragonHorseArmorItem horseArmorItem = assertInstanceOf(DragonHorseArmorItem.class, ModItems.DRAGON_HORSE_ARMOR.get());
        ItemStack horseArmor = new ItemStack(horseArmorItem);
        assertEquals(1, horseArmor.getMaxStackSize());
        assertEquals(18, horseArmorItem.getDefense());
        assertEquals(18.0D, sumAttribute(horseArmor, Attributes.ARMOR, EquipmentSlotGroup.BODY), 1e-6D);

        // Upgrade template
        assertInstanceOf(SmithingTemplateItem.class, ModItems.DRAGON_UPGRADE_SMITHING_TEMPLATE.get());
    }

    @Test
    void dragonGearAndScaleAreFireResistant() {
        List<Item> fireResistantItems = List.of(
                ModItems.DRAGON_SCALE.get(),
                ModItems.DRAGON_HORSE_ARMOR.get(),
                ModItems.DRAGON_HELMET.get(),
                ModItems.DRAGON_CHESTPLATE.get(),
                ModItems.DRAGON_LEGGINGS.get(),
                ModItems.DRAGON_BOOTS.get(),
                ModItems.UPGRADED_DRAGON_CHESTPLATE.get(),
                ModItems.DRAGON_PICKAXE.get(),
                ModItems.DRAGON_AXE.get(),
                ModItems.DRAGON_SHOVEL.get(),
                ModItems.DRAGON_HOE.get(),
                ModItems.DRAGON_SWORD.get(),
                ModItems.DRAGON_MACE.get(),
                ModItems.DRAGON_BOW.get(),
                ModItems.DRAGON_CROSSBOW.get(),
                ModItems.DRAGON_TRIDENT.get(),
                ModItems.DRAGON_SHIELD.get()
        );

        for (Item item : fireResistantItems) {
            assertTrue(new ItemStack(item).has(DataComponents.FIRE_RESISTANT),
                    () -> "Expected FIRE_RESISTANT component on " + BuiltInRegistries.ITEM.getKey(item));
        }
    }

    private static double sumAttribute(ItemStack stack,
                                       net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
                                       EquipmentSlotGroup slot) {
        ItemAttributeModifiers modifiers = stack.getAttributeModifiers();
        return modifiers.modifiers().stream()
                .filter(entry -> entry.attribute().equals(attribute) && entry.slot() == slot)
                .map(ItemAttributeModifiers.Entry::modifier)
                .mapToDouble(AttributeModifier::amount)
                .sum();
    }
}
