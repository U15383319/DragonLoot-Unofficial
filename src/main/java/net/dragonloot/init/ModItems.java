package net.dragonloot.init;

import net.dragonloot.DragonLoot;
import net.dragonloot.config.DragonLootConfig;
import net.dragonloot.item.*;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SmithingTemplateItem;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.component.Weapon;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.Optional;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, DragonLoot.MOD_ID);

    public static final DeferredHolder<Item, Item> DRAGON_SCALE = ITEMS.register("dragon_scale",
            id -> new DragonScaleItem(itemProps(id).fireResistant()));
    public static final DeferredHolder<Item, Item> DRAGON_UPGRADE_SMITHING_TEMPLATE = ITEMS.register("dragon_upgrade_smithing_template",
            ModItems::createDragonUpgradeTemplate);
    public static final DeferredHolder<Item, Item> DRAGON_ANVIL = ITEMS.register("dragon_anvil",
            id -> new DragonAnvilItem(ModBlocks.DRAGON_ANVIL.get(), itemProps(id).useBlockDescriptionPrefix()));
    public static final DeferredHolder<Item, Item> DRAGON_HORSE_ARMOR = ITEMS.register("dragon_horse_armor",
            id -> new DragonHorseArmorItem(itemProps(id).fireResistant()));

    public static final DeferredHolder<Item, Item> DRAGON_HELMET = ITEMS.register("dragon_helmet",
            id -> new DragonHelmetItem(itemProps(id).fireResistant()));
    public static final DeferredHolder<Item, Item> DRAGON_CHESTPLATE = ITEMS.register("dragon_chestplate",
            id -> new DragonArmorItem(DragonArmorMaterial.dragon(), ArmorType.CHESTPLATE, itemProps(id).fireResistant()));
    public static final DeferredHolder<Item, Item> DRAGON_LEGGINGS = ITEMS.register("dragon_leggings",
            id -> new DragonArmorItem(DragonArmorMaterial.dragon(), ArmorType.LEGGINGS, itemProps(id).fireResistant()));
    public static final DeferredHolder<Item, Item> DRAGON_BOOTS = ITEMS.register("dragon_boots",
            id -> new DragonArmorItem(DragonArmorMaterial.dragon(), ArmorType.BOOTS, itemProps(id).fireResistant()));
    public static final DeferredHolder<Item, Item> UPGRADED_DRAGON_CHESTPLATE = ITEMS.register("upgraded_dragon_chestplate",
            id -> new DragonArmorItem(DragonArmorMaterial.dragonWinged(), ArmorType.CHESTPLATE, itemProps(id).fireResistant(), true));

    public static final DeferredHolder<Item, Item> DRAGON_PICKAXE = ITEMS.register("dragon_pickaxe",
            id -> new DragonPickaxeItem(DragonToolMaterial.create(), 1.0F, -2.8F, itemProps(id).fireResistant()));
    public static final DeferredHolder<Item, Item> DRAGON_AXE = ITEMS.register("dragon_axe",
            id -> new DragonAxeItem(DragonToolMaterial.create(), 5.0F, -3.0F, itemProps(id).fireResistant()));
    public static final DeferredHolder<Item, Item> DRAGON_SHOVEL = ITEMS.register("dragon_shovel",
            id -> new DragonShovelItem(DragonToolMaterial.create(), 1.5F, -3.0F, itemProps(id).fireResistant()));
    public static final DeferredHolder<Item, Item> DRAGON_HOE = ITEMS.register("dragon_hoe",
            id -> new DragonHoeItem(DragonToolMaterial.create(), -4.0F, -2.0F, itemProps(id).fireResistant()));
    public static final DeferredHolder<Item, Item> DRAGON_SWORD = ITEMS.register("dragon_sword",
            id -> new DragonSwordItem(DragonToolMaterial.create(), 3.0F, -2.4F, itemProps(id).fireResistant()));
    public static final DeferredHolder<Item, Item> DRAGON_SPEAR = ITEMS.register("dragon_spear",
            id -> new DragonSpearItem(DragonToolMaterial.create(), itemProps(id).fireResistant()));
    public static final DeferredHolder<Item, Item> DRAGON_MACE = ITEMS.register("dragon_mace",
            id -> new DragonMaceItem(itemProps(id).durability(DragonToolMaterial.uses()).fireResistant()));
    public static final DeferredHolder<Item, Item> DRAGON_BOW = ITEMS.register("dragon_bow",
            id -> new DragonBowItem(itemProps(id)
                    .durability(DragonToolMaterial.uses())
                    .enchantable(1)
                    .repairable(ModTags.DRAGON_TOOL_MATERIALS)
                    .fireResistant()));
    public static final DeferredHolder<Item, Item> DRAGON_CROSSBOW = ITEMS.register("dragon_crossbow",
            id -> new DragonCrossbowItem(itemProps(id)
                    .stacksTo(1)
                    .durability(DragonToolMaterial.uses())
                    .component(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY)
                    .enchantable(1)
                    .repairable(ModTags.DRAGON_TOOL_MATERIALS)
                    .fireResistant()));
    public static final DeferredHolder<Item, Item> DRAGON_TRIDENT = ITEMS.register("dragon_trident",
            id -> new DragonTridentItem(itemProps(id)
                    .durability(DragonToolMaterial.uses())
                    .enchantable(1)
                    .component(DataComponents.WEAPON, new Weapon(1))
                    .repairable(ModTags.DRAGON_TOOL_MATERIALS)
                    .fireResistant()));
    public static final DeferredHolder<Item, Item> DRAGON_SHIELD = ITEMS.register("dragon_shield",
            id -> new DragonShieldItem(itemProps(id)
                    .durability(DragonToolMaterial.uses())
                    .component(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY)
                    .repairable(ModTags.DRAGON_TOOL_MATERIALS)
                    .equippableUnswappable(EquipmentSlot.OFFHAND)
                    .delayedComponent(
                            DataComponents.BLOCKS_ATTACKS,
                            context -> new BlocksAttacks(
                                    0.25F,
                                    1.0F,
                                    List.of(new BlocksAttacks.DamageReduction(90.0F, Optional.empty(), 0.0F, 1.0F)),
                                    new BlocksAttacks.ItemDamageFunction(3.0F, 1.0F, 1.0F),
                                    Optional.of(context.getOrThrow(DamageTypeTags.BYPASSES_SHIELD)),
                                    Optional.of(SoundEvents.SHIELD_BLOCK),
                                    Optional.of(SoundEvents.SHIELD_BREAK)
                            )
                    )
                    .component(DataComponents.BREAK_SOUND, SoundEvents.SHIELD_BREAK)
                    .fireResistant()));
    public static final DeferredHolder<Item, Item> DRAGON_FISHING_ROD = ITEMS.register("dragon_fishing_rod",
            id -> new DragonFishingRodItem(itemProps(id)
                    .durability(DragonToolMaterial.uses())
                    .enchantable(DragonLootConfig.toolEnchantability())
                    .repairable(ModTags.DRAGON_TOOL_MATERIALS)
                    .fireResistant()));
    public static final DeferredHolder<Item, Item> DRAGON_SHEARS = ITEMS.register("dragon_shears",
            id -> new DragonShearsItem(itemProps(id)
                    .durability(DragonToolMaterial.uses())
                    .component(DataComponents.TOOL, DragonShearsItem.createDragonToolProperties())
                    .enchantable(DragonLootConfig.toolEnchantability())
                    .repairable(ModTags.DRAGON_TOOL_MATERIALS)
                    .fireResistant()));

    private ModItems() {
    }

    private static Item.Properties itemProps(Identifier id) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id));
    }

    private static SmithingTemplateItem createDragonUpgradeTemplate(Identifier id) {
        return new SmithingTemplateItem(
                Component.translatable("item.dragonloot.smithing_template.dragon_upgrade.applies_to").withStyle(ChatFormatting.BLUE),
                Component.translatable("item.dragonloot.smithing_template.dragon_upgrade.ingredients").withStyle(ChatFormatting.BLUE),
                Component.translatable("item.dragonloot.smithing_template.dragon_upgrade.base_slot_description"),
                Component.translatable("item.dragonloot.smithing_template.dragon_upgrade.additions_slot_description"),
                List.of(
                        Identifier.withDefaultNamespace("container/slot/helmet"),
                        Identifier.withDefaultNamespace("container/slot/sword"),
                        Identifier.withDefaultNamespace("container/slot/chestplate"),
                        Identifier.withDefaultNamespace("container/slot/pickaxe"),
                        Identifier.withDefaultNamespace("container/slot/leggings"),
                        Identifier.withDefaultNamespace("container/slot/axe"),
                        Identifier.withDefaultNamespace("container/slot/boots"),
                        Identifier.withDefaultNamespace("container/slot/hoe"),
                        Identifier.withDefaultNamespace("container/slot/shovel"),
                        Identifier.withDefaultNamespace("container/slot/spear")
                ),
                List.of(DragonLoot.id("container/slot/dragon_scale")),
                itemProps(id).rarity(Rarity.UNCOMMON)
        );
    }
}
