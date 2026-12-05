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
import net.dragonloot.item.DragonFishingRodItem;
import net.dragonloot.item.DragonHelmetItem;
import net.dragonloot.item.DragonHorseArmorItem;
import net.dragonloot.item.DragonMaceItem;
import net.dragonloot.item.DragonShearsItem;
import net.dragonloot.item.DragonSpearItem;
import net.dragonloot.item.DragonToolMaterial;
import net.dragonloot.item.DragonTridentItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.SmithingTemplateItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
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
                "dragon_spear",
                "dragon_mace",
                "dragon_bow",
                "dragon_crossbow",
                "dragon_trident",
                "dragon_shield",
                "dragon_fishing_rod",
                "dragon_shears"
        );

        for (String id : expectedItems) {
            assertTrue(BuiltInRegistries.ITEM.containsKey(DragonLoot.id(id)),
                    () -> "Missing registered item: dragonloot:" + id);
        }

        assertTrue(BuiltInRegistries.BLOCK.containsKey(DragonLoot.id("dragon_anvil")));
        assertTrue(BuiltInRegistries.ENTITY_TYPE.containsKey(DragonLoot.id("dragon_trident")));
        assertTrue(BuiltInRegistries.MENU.containsKey(DragonLoot.id("dragon_anvil")));
        assertTrue(BuiltInRegistries.CREATIVE_MODE_TAB.containsKey(DragonLoot.id("dragonloot")));

        assertNotNull(ModBlocks.DRAGON_ANVIL.get());
        assertNotNull(ModEntities.DRAGON_TRIDENT.get());
        assertNotNull(ModMenus.DRAGON_ANVIL.get());
        assertNotNull(ModCreativeTabs.DRAGONLOOT.get());
        assertEquals(DragonLoot.id("explosion_resistant"), ModTags.EXPLOSION_RESISTANT.location());
        assertEquals(DragonLoot.id("repairs_dragon_armor"), ModTags.REPAIRS_DRAGON_ARMOR.location());
        assertEquals(DragonLoot.id("dragon_tool_materials"), ModTags.DRAGON_TOOL_MATERIALS.location());
    }

    @Test
    void dragonArmorMaterialMatchesExpectedStats() {
        ArmorMaterial material = DragonArmorMaterial.dragon();
        assertEquals(7, material.defense().get(ArmorType.HELMET));
        assertEquals(10, material.defense().get(ArmorType.CHESTPLATE));
        assertEquals(9, material.defense().get(ArmorType.LEGGINGS));
        assertEquals(7, material.defense().get(ArmorType.BOOTS));
        assertEquals(DragonArmorMaterial.HORSE_ARMOR_DEFENSE, material.defense().get(ArmorType.BODY));
        assertEquals(15, material.enchantmentValue());
        assertEquals(SoundEvents.ARMOR_EQUIP_CHAIN, material.equipSound());
        assertEquals(3.0F, material.toughness(), 1e-6F);
        assertEquals(0.1F, material.knockbackResistance(), 1e-6F);
        assertEquals(ModTags.REPAIRS_DRAGON_ARMOR, material.repairIngredient());
        assertEquals(DragonArmorMaterial.DRAGON_ASSET, material.assetId());
        assertEquals(DragonArmorMaterial.DRAGON_WINGED_ASSET, DragonArmorMaterial.dragonWinged().assetId());

        assertEquals(26 * 37, DragonArmorMaterial.durability(ArmorType.HELMET));
        assertEquals(35 * 37, DragonArmorMaterial.durability(ArmorType.CHESTPLATE));
        assertEquals(32 * 37, DragonArmorMaterial.durability(ArmorType.LEGGINGS));
        assertEquals(28 * 37, DragonArmorMaterial.durability(ArmorType.BOOTS));
        assertThrows(IllegalArgumentException.class, () -> DragonArmorMaterial.durability(ArmorType.BODY));
    }

    @Test
    void dragonToolMaterialMatchesExpectedStats() {
        ToolMaterial tier = DragonToolMaterial.create();
        assertEquals(67 * 37, tier.durability());
        assertEquals(12.0F, tier.speed(), 1e-6F);
        assertEquals(5.0F, tier.attackDamageBonus(), 1e-6F);
        assertEquals(ModTags.INCORRECT_FOR_DRAGON_TOOL, tier.incorrectBlocksForDrops());
        assertNotEquals(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, tier.incorrectBlocksForDrops());
        assertEquals(DragonLoot.id("incorrect_for_dragon_tool"), ModTags.INCORRECT_FOR_DRAGON_TOOL.location());
        assertEquals(DragonLoot.id("needs_dragon_tool"), ModTags.NEEDS_DRAGON_TOOL.location());
        assertEquals(20, tier.enchantmentValue());
        assertEquals(ModTags.DRAGON_TOOL_MATERIALS, tier.repairItems());
    }

    @Test
    void dragonItemClassesAndStaticMetadataMatchExpectedValues() {
        assertInstanceOf(DragonHelmetItem.class, ModItems.DRAGON_HELMET.get());
        assertEquals(DragonLoot.id("textures/entity/dragon_helmet_3d.png"), DragonHelmetItem.TEXTURE);

        DragonArmorItem chestplate = assertInstanceOf(DragonArmorItem.class, ModItems.DRAGON_CHESTPLATE.get());
        DragonArmorItem winged = assertInstanceOf(DragonArmorItem.class, ModItems.UPGRADED_DRAGON_CHESTPLATE.get());
        assertFalse(chestplate.isWinged());
        assertTrue(winged.isWinged());

        assertInstanceOf(DragonMaceItem.class, ModItems.DRAGON_MACE.get());
        assertInstanceOf(DragonSpearItem.class, ModItems.DRAGON_SPEAR.get());
        assertEquals(1.325F, DragonSpearItem.DAMAGE_MULTIPLIER, 1e-6F);
        assertEquals(0.35F, DragonSpearItem.DELAY, 1e-6F);
        assertEquals(8.5F, DragonSpearItem.DISMOUNT_THRESHOLD, 1e-6F);
        assertInstanceOf(DragonFishingRodItem.class, ModItems.DRAGON_FISHING_ROD.get());
        assertInstanceOf(DragonShearsItem.class, ModItems.DRAGON_SHEARS.get());
        assertEquals(25.0F, DragonShearsItem.COBWEB_SPEED, 1e-6F);
        assertEquals(25.0F, DragonShearsItem.LEAVES_SPEED, 1e-6F);
        assertEquals(10.0F, DragonShearsItem.WOOL_SPEED, 1e-6F);
        assertEquals(5.0F, DragonShearsItem.VINE_AND_GLOW_LICHEN_SPEED, 1e-6F);
        assertEquals(9.0F, DragonTridentItem.attackDamage(), 1e-6F);

        DragonHorseArmorItem horseArmor = assertInstanceOf(DragonHorseArmorItem.class, ModItems.DRAGON_HORSE_ARMOR.get());
        assertEquals(DragonArmorMaterial.HORSE_ARMOR_DEFENSE, horseArmor.getDefense());

        assertInstanceOf(SmithingTemplateItem.class, ModItems.DRAGON_UPGRADE_SMITHING_TEMPLATE.get());
    }
}
