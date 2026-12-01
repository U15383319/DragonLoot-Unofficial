package net.dragonloot.test;

import net.dragonloot.config.DragonLootConfig;
import net.minecraftforge.common.ForgeConfigSpec;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DragonLootConfigTest {

    @Test
    void specContainsExactExpectedOptionKeys() {
        Set<String> expectedKeys = Set.of(
                "scale_minimum_drop_amount",
                "additional_scales_per_player",
                "additional_scale_drop_chance",
                "dragon_armor_protection_helmet",
                "dragon_armor_protection_chest",
                "dragon_armor_protection_leggings",
                "dragon_armor_protection_boots",
                "dragon_armor_toughness",
                "dragon_armor_knockback_resistance",
                "dragon_armor_enchantability",
                "dragon_armor_durability_multiplier",
                "dragon_item_durability_multiplier",
                "dragon_item_base_damage",
                "dragon_tool_enchantability",
                "dragon_anvil_no_cap",
                "dragon_shield_disable_cooldown_multiplier",
                "dragon_sword_entity_reach_bonus",
                "dragon_axe_shield_disable_bonus_ticks"
        );

        assertEquals(expectedKeys, DragonLootConfig.SPEC.getSpec().valueMap().keySet());
    }

    @Test
    void defaultConfigValuesMatchSpecification() {
        assertEquals(3, DragonLootConfig.scaleMinimumDropAmount());
        assertEquals(2, DragonLootConfig.additionalScalesPerPlayer());
        assertEquals(0.8F, DragonLootConfig.additionalScaleDropChance(), 1e-6F);
        assertEquals(7, DragonLootConfig.helmetProtection());
        assertEquals(10, DragonLootConfig.chestProtection());
        assertEquals(9, DragonLootConfig.leggingsProtection());
        assertEquals(7, DragonLootConfig.bootsProtection());
        assertEquals(3.0F, DragonLootConfig.armorToughness(), 1e-6F);
        assertEquals(1.0F, DragonLootConfig.armorKnockbackResistance(), 1e-6F);
        assertEquals(15, DragonLootConfig.armorEnchantability());
        assertEquals(37, DragonLootConfig.armorDurabilityMultiplier());
        assertEquals(37, DragonLootConfig.itemDurabilityMultiplier());
        assertEquals(5.0F, DragonLootConfig.itemBaseDamage(), 1e-6F);
        assertEquals(20, DragonLootConfig.toolEnchantability());
        assertTrue(DragonLootConfig.dragonAnvilNoCap());
        assertEquals(0.4D, DragonLootConfig.dragonShieldDisableCooldownMultiplier(), 1e-6D);
        assertEquals(0.5D, DragonLootConfig.dragonSwordEntityReachBonus(), 1e-6D);
        assertEquals(20, DragonLootConfig.dragonAxeShieldDisableBonusTicks());
    }

    @Test
    void restartPoliciesAndRangesAreValid() {
        Set<String> restartKeys = Set.of(
                "dragon_armor_protection_helmet",
                "dragon_armor_protection_chest",
                "dragon_armor_protection_leggings",
                "dragon_armor_protection_boots",
                "dragon_armor_toughness",
                "dragon_armor_knockback_resistance",
                "dragon_armor_enchantability",
                "dragon_armor_durability_multiplier",
                "dragon_item_durability_multiplier",
                "dragon_item_base_damage",
                "dragon_tool_enchantability",
                "dragon_anvil_no_cap"
        );

        for (String key : DragonLootConfig.SPEC.getSpec().valueMap().keySet()) {
            ForgeConfigSpec.ValueSpec spec = DragonLootConfig.SPEC.getSpec().get(key);
            assertNotNull(spec, () -> "Missing ValueSpec for " + key);
            assertEquals(restartKeys.contains(key), spec.needsWorldRestart(),
                    () -> "Unexpected worldRestart policy for " + key);
            assertTrue(spec.test(spec.getDefault()), () -> "Default value out of range for " + key);
        }
    }
}
