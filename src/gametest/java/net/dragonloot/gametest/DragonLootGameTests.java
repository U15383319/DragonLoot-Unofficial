package net.dragonloot.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.dragonloot.DragonLoot;
import net.dragonloot.config.DragonLootConfig;
import net.dragonloot.entity.DragonTridentEntity;
import net.dragonloot.init.ModBlocks;
import net.dragonloot.init.ModItems;
import net.dragonloot.init.ModTags;
import net.dragonloot.item.DragonArmorMaterial;
import net.dragonloot.item.DragonTridentItem;
import net.dragonloot.menu.DragonAnvilMenu;
import net.dragonloot.mixin.AbstractArrowAccessor;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.core.dispenser.ShearsDispenseItemBehavior;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.component.DamageResistant;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.KineticWeapon;
import net.minecraft.world.item.enchantment.Enchantable;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

public final class DragonLootGameTests {
    private static final Identifier EMPTY_STRUCTURE = Identifier.fromNamespaceAndPath(DragonLootGameTestMod.MOD_ID, "empty");
    private static final DeferredRegister<Consumer<GameTestHelper>> TEST_FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, DragonLootGameTestMod.MOD_ID);

    private record RegisteredTest(String name, int maxTicks, Consumer<GameTestHelper> function) {
    }

    private static final List<RegisteredTest> TESTS = List.of(
            new RegisteredTest("all_smithing_recipes_and_template_duplication", 100, DragonLootGameTests::allSmithingRecipesAndTemplateDuplication),
            new RegisteredTest("end_city_treasure_loot_table_drops_upgrade_template", 100, DragonLootGameTests::endCityTreasureLootTableDropsUpgradeTemplate),
            new RegisteredTest("explosion_resistant_tag_protects_tagged_items_only", 100, DragonLootGameTests::explosionResistantTagProtectsTaggedItemsOnly),
            new RegisteredTest("ender_dragon_drops_scales_at_death_tick_150_only", 40, DragonLootGameTests::enderDragonDropsScalesAtDeathTick150Only),
            new RegisteredTest("winged_dragon_chestplate_breaks_into_damaged_elytra", 100, DragonLootGameTests::wingedDragonChestplateBreaksIntoDamagedElytra),
            new RegisteredTest("dragon_anvil_bypasses_too_expensive_and_never_breaks", 100, DragonLootGameTests::dragonAnvilBypassesTooExpensiveAndNeverBreaks),
            new RegisteredTest("dragon_bow_and_crossbow_boost_arrow_damage", 100, DragonLootGameTests::dragonBowAndCrossbowBoostArrowDamage),
            new RegisteredTest("dragon_trident_thrown_damage_and_liquid_riptide", 100, DragonLootGameTests::dragonTridentThrownDamageAndLiquidRiptide),
            new RegisteredTest("dragon_sword_reach_and_mace_safe_fall_distance", 100, DragonLootGameTests::dragonSwordReachAndMaceSafeFallDistance),
            new RegisteredTest("dragon_shield_reduced_cooldown_and_dragon_axe_extended_cooldown", 100, DragonLootGameTests::dragonShieldReducedCooldownAndDragonAxeExtendedCooldown),
            new RegisteredTest("dragon_advancements_unlock_recipes_and_grant_armor_challenge", 100, DragonLootGameTests::dragonAdvancementsUnlockRecipesAndGrantArmorChallenge),
            new RegisteredTest("dragon_tools_harvest_tier_is_above_netherite", 100, DragonLootGameTests::dragonToolsHarvestTierIsAboveNetherite),
            new RegisteredTest("dragon_item_components_attributes_and_fire_resistance", 100, DragonLootGameTests::dragonItemComponentsAttributesAndFireResistance),
            new RegisteredTest("dragon_spear_fishing_rod_and_shears_mechanics", 100, DragonLootGameTests::dragonSpearFishingRodAndShearsMechanics)
    );

    private DragonLootGameTests() {
    }

    public static void register(IEventBus modBus) {
        Map<String, ResourceKey<Consumer<GameTestHelper>>> fnKeys = new LinkedHashMap<>();
        for (RegisteredTest test : TESTS) {
            Identifier id = Identifier.fromNamespaceAndPath(DragonLootGameTestMod.MOD_ID, test.name());
            TEST_FUNCTIONS.register(test.name(), () -> test.function());
            fnKeys.put(test.name(), ResourceKey.create(Registries.TEST_FUNCTION, id));
        }
        TEST_FUNCTIONS.register(modBus);
        modBus.addListener((RegisterGameTestsEvent event) -> {
            Holder<TestEnvironmentDefinition<?>> env = event.registerEnvironment(
                    Identifier.fromNamespaceAndPath(DragonLootGameTestMod.MOD_ID, "default"),
                    new TestEnvironmentDefinition.AllOf(List.of()));
            for (RegisteredTest test : TESTS) {
                Identifier id = Identifier.fromNamespaceAndPath(DragonLootGameTestMod.MOD_ID, test.name());
                event.registerTest(
                        id,
                        new FunctionGameTestInstance(
                                fnKeys.get(test.name()),
                                new TestData<>(env, EMPTY_STRUCTURE, test.maxTicks(), 0, true)
                        ));
            }
        });
    }

    public static void allSmithingRecipesAndTemplateDuplication(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RecipeManager recipes = level.recipeAccess();
        Item template = ModItems.DRAGON_UPGRADE_SMITHING_TEMPLATE.get();
        Item scale = ModItems.DRAGON_SCALE.get();

        record SmithingCase(Item base, Item addition, Item expectedResult) {}
        List<SmithingCase> cases = List.of(
                new SmithingCase(Items.ANVIL, scale, ModItems.DRAGON_ANVIL.get()),
                new SmithingCase(Items.NETHERITE_HELMET, scale, ModItems.DRAGON_HELMET.get()),
                new SmithingCase(Items.NETHERITE_CHESTPLATE, scale, ModItems.DRAGON_CHESTPLATE.get()),
                new SmithingCase(Items.NETHERITE_LEGGINGS, scale, ModItems.DRAGON_LEGGINGS.get()),
                new SmithingCase(Items.NETHERITE_BOOTS, scale, ModItems.DRAGON_BOOTS.get()),
                new SmithingCase(ModItems.DRAGON_CHESTPLATE.get(), Items.ELYTRA, ModItems.UPGRADED_DRAGON_CHESTPLATE.get()),
                new SmithingCase(Items.NETHERITE_PICKAXE, scale, ModItems.DRAGON_PICKAXE.get()),
                new SmithingCase(Items.NETHERITE_AXE, scale, ModItems.DRAGON_AXE.get()),
                new SmithingCase(Items.NETHERITE_SHOVEL, scale, ModItems.DRAGON_SHOVEL.get()),
                new SmithingCase(Items.NETHERITE_HOE, scale, ModItems.DRAGON_HOE.get()),
                new SmithingCase(Items.NETHERITE_SWORD, scale, ModItems.DRAGON_SWORD.get()),
                new SmithingCase(Items.NETHERITE_SPEAR, scale, ModItems.DRAGON_SPEAR.get()),
                new SmithingCase(Items.MACE, scale, ModItems.DRAGON_MACE.get()),
                new SmithingCase(Items.BOW, scale, ModItems.DRAGON_BOW.get()),
                new SmithingCase(Items.CROSSBOW, scale, ModItems.DRAGON_CROSSBOW.get()),
                new SmithingCase(Items.TRIDENT, scale, ModItems.DRAGON_TRIDENT.get()),
                new SmithingCase(Items.SHIELD, scale, ModItems.DRAGON_SHIELD.get()),
                new SmithingCase(Items.FISHING_ROD, scale, ModItems.DRAGON_FISHING_ROD.get()),
                new SmithingCase(Items.SHEARS, scale, ModItems.DRAGON_SHEARS.get()),
                new SmithingCase(Items.NETHERITE_HORSE_ARMOR, scale, ModItems.DRAGON_HORSE_ARMOR.get())
        );

        var unbreaking = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.UNBREAKING);

        for (SmithingCase testCase : cases) {
            ItemStack baseStack = new ItemStack(testCase.base());
            if (testCase.base() == Items.NETHERITE_SWORD) {
                baseStack.enchant(unbreaking, 3);
            }
            SmithingRecipeInput input = new SmithingRecipeInput(
                    new ItemStack(template),
                    baseStack,
                    new ItemStack(testCase.addition())
            );
            Optional<RecipeHolder<SmithingRecipe>> match = recipes.getRecipeFor(RecipeType.SMITHING, input, level);
            helper.assertTrue(match.isPresent(),
                    "Missing smithing recipe for " + BuiltInRegistries.ITEM.getKey(testCase.expectedResult()));

            ItemStack result = match.get().value().assemble(input);
            helper.assertTrue(result.is(testCase.expectedResult()),
                    "Expected " + BuiltInRegistries.ITEM.getKey(testCase.expectedResult())
                            + " but got " + BuiltInRegistries.ITEM.getKey(result.getItem()));

            if (testCase.base() == Items.NETHERITE_SWORD) {
                helper.assertTrue(result.getEnchantmentLevel(unbreaking) == 3,
                        "Smithing upgrade must preserve existing enchantments on dragon_sword");
            }
        }

        // Verify template duplication recipe in 3x3 crafting grid
        ItemStack chorus = new ItemStack(Items.POPPED_CHORUS_FRUIT);
        CraftingInput dupInput = CraftingInput.of(3, 3, List.of(
                chorus, new ItemStack(template), chorus,
                chorus, new ItemStack(Items.OBSIDIAN), chorus,
                chorus, chorus, chorus
        ));
        var dupRecipe = recipes.getRecipeFor(RecipeType.CRAFTING, dupInput, level);
        helper.assertTrue(dupRecipe.isPresent(), "Missing dragon_upgrade_smithing_template duplication recipe");
        ItemStack dupResult = dupRecipe.get().value().assemble(dupInput);
        helper.assertTrue(dupResult.is(template) && dupResult.getCount() == 2,
                "Template duplication should output 2 templates, got " + dupResult);

        helper.succeed();
    }

    public static void endCityTreasureLootTableDropsUpgradeTemplate(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        LootTable table = level.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.END_CITY_TREASURE);
        helper.assertTrue(table.getPool("dragonloot_dragon_upgrade_template") != null,
                "End City treasure loot table must contain dragonloot_dragon_upgrade_template pool");

        Vec3 origin = Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 1, 2)));
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, origin)
                .create(LootContextParamSets.CHEST);

        boolean rolledTemplate = false;
        for (int attempt = 0; attempt < 200; attempt++) {
            for (ItemStack stack : table.getRandomItems(params)) {
                if (stack.is(ModItems.DRAGON_UPGRADE_SMITHING_TEMPLATE.get())) {
                    rolledTemplate = true;
                    break;
                }
            }
            if (rolledTemplate) {
                break;
            }
        }
        helper.assertTrue(rolledTemplate,
                "End City treasure loot table should drop dragon_upgrade_smithing_template within 200 rolls");
        helper.succeed();
    }

    public static void explosionResistantTagProtectsTaggedItemsOnly(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 pos = Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 1, 2)));
        DamageSource explosion = level.damageSources().explosion(null);
        DamageSource lava = level.damageSources().lava();

        List<Item> taggedItems = List.of(
                ModItems.DRAGON_SCALE.get(),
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
                ModItems.DRAGON_SPEAR.get(),
                ModItems.DRAGON_MACE.get(),
                ModItems.DRAGON_BOW.get(),
                ModItems.DRAGON_CROSSBOW.get(),
                ModItems.DRAGON_TRIDENT.get(),
                ModItems.DRAGON_SHIELD.get(),
                ModItems.DRAGON_FISHING_ROD.get(),
                ModItems.DRAGON_SHEARS.get(),
                ModItems.DRAGON_ANVIL.get(),
                ModItems.DRAGON_HORSE_ARMOR.get()
        );

        for (Item item : taggedItems) {
            ItemStack stack = new ItemStack(item);
            helper.assertTrue(stack.is(ModTags.EXPLOSION_RESISTANT),
                    "Expected #dragonloot:explosion_resistant tag on " + BuiltInRegistries.ITEM.getKey(item));
            helper.assertFalse(stack.canBeHurtBy(explosion),
                    "Tagged item should reject explosion damage: " + BuiltInRegistries.ITEM.getKey(item));

            ItemEntity entity = new ItemEntity(level, pos.x, pos.y, pos.z, stack);
            helper.assertFalse(entity.hurtServer(level, explosion, 100.0F),
                    "ItemEntity should resist explosion for " + BuiltInRegistries.ITEM.getKey(item));
            helper.assertTrue(entity.isAlive(),
                    "ItemEntity must survive explosion for " + BuiltInRegistries.ITEM.getKey(item));
        }

        // Fire-resistant dragon gear resists lava
        ItemEntity scaleEntity = new ItemEntity(level, pos.x, pos.y, pos.z, new ItemStack(ModItems.DRAGON_SCALE.get()));
        helper.assertFalse(scaleEntity.hurtServer(level, lava, 100.0F), "Dragon scale should resist lava damage");

        // Non-tagged vanilla item is still vulnerable to explosions
        ItemStack diamondSword = new ItemStack(Items.DIAMOND_SWORD);
        helper.assertFalse(diamondSword.is(ModTags.EXPLOSION_RESISTANT), "Diamond sword must not be explosion resistant");
        helper.assertTrue(diamondSword.canBeHurtBy(explosion), "Diamond sword should be hurt by explosion");
        ItemEntity swordEntity = new ItemEntity(level, pos.x, pos.y, pos.z, diamondSword);
        helper.assertTrue(swordEntity.hurtServer(level, explosion, 100.0F), "Diamond sword ItemEntity should take explosion damage");

        helper.succeed();
    }

    public static void enderDragonDropsScalesAtDeathTick150Only(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 2, 2)));

        Player nearbyPlayer = helper.makeMockPlayer(GameType.SURVIVAL);
        nearbyPlayer.setPos(center.x, center.y, center.z);
        level.addFreshEntity(nearbyPlayer);

        EnderDragon dragon = EntityType.ENDER_DRAGON.create(level, EntitySpawnReason.COMMAND);
        helper.assertTrue(dragon != null, "Failed to create EnderDragon");
        dragon.setPos(center.x, center.y, center.z);
        level.addFreshEntity(dragon);

        List<ItemEntity> capturedDrops = new ArrayList<>();
        CommonHooks.onLivingDrops(dragon, level.damageSources().genericKill(), capturedDrops, true);
        helper.assertTrue(capturedDrops.isEmpty(),
                "LivingDropsEvent must not spawn dragon scales prematurely, got " + capturedDrops.size());

        dragon.setHealth(0.0F);
        dragon.dragonDeathTime = 149;

        int minExpected = DragonLootConfig.scaleMinimumDropAmount();
        int maxExpected = minExpected + DragonLootConfig.additionalScalesPerPlayer() * 4;
        AABB searchArea = new AABB(center, center).inflate(16.0D);

        // Drive the real ServerLevel entity tick pipeline (EntityTickEvent.Pre -> tick -> EntityTickEvent.Post)
        // so chunk-ticket timing at random GameTest coordinates never flakes.
        level.tickNonPassenger(dragon);
        helper.assertTrue(dragon.dragonDeathTime == 150,
                "Expected EnderDragon death tick 150 after ticking from 149, was " + dragon.dragonDeathTime);
        long countAtTick150 = countDragonScales(level, searchArea);
        helper.assertTrue(countAtTick150 >= minExpected && countAtTick150 <= maxExpected,
                "Expected between " + minExpected + " and " + maxExpected
                        + " dragon scales at death tick 150, found " + countAtTick150);

        for (int i = 0; i < 5; i++) {
            level.tickNonPassenger(dragon);
        }
        long countLater = countDragonScales(level, searchArea);
        helper.assertTrue(countLater == countAtTick150,
                "Dragon scales must drop only once at tick 150 (was " + countAtTick150 + ", later " + countLater + ")");
        dragon.discard();
        nearbyPlayer.discard();
        helper.succeed();
    }

    public static void wingedDragonChestplateBreaksIntoDamagedElytra(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();

        // 1. Verify native GLIDER component allows gliding on chest slot
        ItemStack healthyWinged = new ItemStack(ModItems.UPGRADED_DRAGON_CHESTPLATE.get());
        helper.assertTrue(LivingEntity.canGlideUsing(healthyWinged, EquipmentSlot.CHEST),
                "Healthy upgraded_dragon_chestplate must be able to glide");
        helper.assertFalse(LivingEntity.canGlideUsing(new ItemStack(ModItems.DRAGON_CHESTPLATE.get()), EquipmentSlot.CHEST),
                "Regular dragon_chestplate must not glide");

        // 2. Breaking via ItemStack.hurtAndBreak (ItemStackMixin) recovers broken elytra
        Player combatPlayer = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack winged = new ItemStack(ModItems.UPGRADED_DRAGON_CHESTPLATE.get());
        winged.setDamageValue(winged.getMaxDamage() - 1);
        combatPlayer.setItemSlot(EquipmentSlot.CHEST, winged);

        winged.hurtAndBreak(1, level, combatPlayer, item -> {
        });

        ItemStack recovered = combatPlayer.getItemBySlot(EquipmentSlot.CHEST);
        helper.assertTrue(recovered.is(Items.ELYTRA),
                "Breaking upgraded_dragon_chestplate must replace chest slot with elytra, got " + recovered);
        helper.assertTrue(recovered.getDamageValue() == recovered.getMaxDamage(),
                "Recovered elytra must be at broken durability (" + recovered.getMaxDamage() + "), got " + recovered.getDamageValue());

        helper.succeed();
    }

    public static void dragonAnvilBypassesTooExpensiveAndNeverBreaks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos relPos = new BlockPos(2, 1, 2);
        BlockPos absPos = helper.absolutePos(relPos);
        helper.setBlock(relPos, ModBlocks.DRAGON_ANVIL.get().defaultBlockState().setValue(AnvilBlock.FACING, Direction.NORTH));

        BlockState placed = level.getBlockState(absPos);
        helper.assertTrue(AnvilBlock.damage(placed) == placed, "AnvilBlock.damage must keep dragon_anvil intact");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        DragonAnvilMenu menu = new DragonAnvilMenu(0, player.getInventory(), ContainerLevelAccess.create(level, absPos));

        ItemStack sword = new ItemStack(ModItems.DRAGON_SWORD.get());
        sword.set(DataComponents.REPAIR_COST, 40);
        var sharpness = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS);
        ItemStack book = EnchantmentHelper.createBook(new EnchantmentInstance(sharpness, 5));

        menu.getSlot(0).set(sword);
        menu.getSlot(1).set(book);
        menu.createResult();

        ItemStack output = menu.getSlot(2).getItem();
        helper.assertFalse(output.isEmpty(), "DragonAnvilMenu must produce output even when original cost >= 40");
        helper.assertTrue(output.getEnchantmentLevel(sharpness) == 5, "Output sword must have Sharpness V");
        helper.assertTrue(menu.getCost() == DragonLootConfig.dragonAnvilMaxCost(),
                "Expected capped cost " + DragonLootConfig.dragonAnvilMaxCost() + ", got " + menu.getCost());

        player.experienceLevel = menu.getCost() - 1;
        helper.assertFalse(menu.getSlot(2).mayPickup(player), "Player with insufficient levels must not pick up output");
        player.experienceLevel = menu.getCost();
        helper.assertTrue(menu.getSlot(2).mayPickup(player), "Player with exact capped levels must be able to pick up output");

        helper.succeed();
    }

    public static void dragonBowAndCrossbowBoostArrowDamage(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 2, 2)));
        AABB searchBox = new AABB(center, center).inflate(10.0D);

        double vanillaBowDamage = shootBowAndMeasureBaseDamage(helper, level, center, searchBox, Items.BOW);
        double dragonBowDamage = shootBowAndMeasureBaseDamage(helper, level, center, searchBox, ModItems.DRAGON_BOW.get());
        double expectedBowDamage = vanillaBowDamage * 1.25D + 1.0D;
        helper.assertTrue(Math.abs(dragonBowDamage - expectedBowDamage) < 1e-4D,
                "Expected Dragon Bow base damage " + expectedBowDamage + " (vanilla " + vanillaBowDamage + "), got " + dragonBowDamage);

        double vanillaCrossbowDamage = shootCrossbowAndMeasureBaseDamage(helper, level, center, searchBox, Items.CROSSBOW);
        double dragonCrossbowDamage = shootCrossbowAndMeasureBaseDamage(helper, level, center, searchBox, ModItems.DRAGON_CROSSBOW.get());
        double expectedCrossbowDamage = vanillaCrossbowDamage * 1.25D + 1.0D;
        helper.assertTrue(Math.abs(dragonCrossbowDamage - expectedCrossbowDamage) < 1e-4D,
                "Expected Dragon Crossbow base damage " + expectedCrossbowDamage + " (vanilla " + vanillaCrossbowDamage + "), got " + dragonCrossbowDamage);

        helper.succeed();
    }

    public static void dragonTridentThrownDamageAndLiquidRiptide(GameTestHelper helper) {
        try {
            ServerLevel level = helper.getLevel();
            Vec3 center = Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 1, 2)));

            Cow target = helper.spawn(EntityType.COW, new BlockPos(2, 1, 2));
            float initialHp = target.getHealth();
            Player thrower = helper.makeMockPlayer(GameType.SURVIVAL);
            thrower.setPos(center.x, center.y, center.z - 2.0D);

            ItemStack tridentStack = new ItemStack(ModItems.DRAGON_TRIDENT.get());
            DragonTridentEntity trident = new DragonTridentEntity(level, thrower, tridentStack);
            trident.setPos(center.x, center.y + 1.0D, center.z);
            level.addFreshEntity(trident);

            Method onHitEntity = DragonTridentEntity.class.getDeclaredMethod("onHitEntity", EntityHitResult.class);
            onHitEntity.setAccessible(true);
            onHitEntity.invoke(trident, new EntityHitResult(target));

            float damageDealt = initialHp - target.getHealth();
            helper.assertTrue(Math.abs(damageDealt - DragonTridentItem.attackDamage()) < 0.01F,
                    "Expected thrown Dragon Trident to deal " + DragonTridentItem.attackDamage() + " damage, dealt " + damageDealt);

            var riptide = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.RIPTIDE);
            ItemStack riptideTrident = new ItemStack(ModItems.DRAGON_TRIDENT.get());
            riptideTrident.enchant(riptide, 3);

            Player swimmer = helper.makeMockPlayer(GameType.SURVIVAL);
            swimmer.setItemInHand(InteractionHand.MAIN_HAND, riptideTrident);
            BlockPos fluidPos = new BlockPos(1, 1, 1);
            Vec3 fluidCenter = Vec3.atBottomCenterOf(helper.absolutePos(fluidPos));
            swimmer.setPos(fluidCenter.x, fluidCenter.y, fluidCenter.z);

            helper.setBlock(fluidPos, Blocks.AIR);
            swimmer.baseTick();
            InteractionResult dryResult = riptideTrident.use(level, swimmer, InteractionHand.MAIN_HAND);
            helper.assertTrue(dryResult == InteractionResult.FAIL,
                    "Riptide Dragon Trident must fail on dry land, got " + dryResult);

            helper.setBlock(fluidPos, Blocks.WATER);
            swimmer.baseTick();
            InteractionResult waterResult = riptideTrident.use(level, swimmer, InteractionHand.MAIN_HAND);
            swimmer.stopUsingItem();
            helper.assertTrue(waterResult == InteractionResult.CONSUME,
                    "Riptide Dragon Trident must succeed in water, got " + waterResult);

            helper.setBlock(fluidPos, Blocks.LAVA);
            swimmer.baseTick();
            InteractionResult lavaResult = riptideTrident.use(level, swimmer, InteractionHand.MAIN_HAND);
            swimmer.stopUsingItem();
            helper.assertTrue(lavaResult == InteractionResult.CONSUME,
                    "Riptide Dragon Trident must succeed in lava, got " + lavaResult);

            trident.discard();
            helper.succeed();
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    public static void dragonSwordReachAndMaceSafeFallDistance(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = makeSurvivalServerPlayer(helper);
        double baseReach = player.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE);
        double baseSafeFall = player.getAttributeValue(Attributes.SAFE_FALL_DISTANCE);

        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.DRAGON_SWORD.get()));
        player.doTick();
        double swordReach = player.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE);
        helper.assertTrue(Math.abs((swordReach - baseReach) - DragonLootConfig.dragonSwordEntityReachBonus()) < 1e-6D,
                "Dragon Sword must add " + DragonLootConfig.dragonSwordEntityReachBonus()
                        + " entity reach (base=" + baseReach + ", withSword=" + swordReach + ")");

        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.DRAGON_MACE.get()));
        player.doTick();
        double maceSafeFall = player.getAttributeValue(Attributes.SAFE_FALL_DISTANCE);
        helper.assertTrue(Math.abs((maceSafeFall - baseSafeFall) - DragonLootConfig.dragonMaceSafeFallDistanceBonus()) < 1e-6D,
                "Dragon Mace must add " + DragonLootConfig.dragonMaceSafeFallDistanceBonus()
                        + " safe fall distance (base=" + baseSafeFall + ", withMace=" + maceSafeFall + ")");

        float hpBefore = player.getHealth();
        player.causeFallDamage(5.5D, 1.0F, level.damageSources().fall());
        helper.assertTrue(player.getHealth() == hpBefore,
                "Holding Dragon Mace must negate fall damage for a 5.5-block fall");

        player.fallDistance = 2.0D;
        helper.assertTrue(MaceItem.canSmashAttack(player),
                "Safe fall distance bonus must not prevent Mace smash attacks at fallDistance > 1.5");

        helper.succeed();
    }

    public static void dragonShieldReducedCooldownAndDragonAxeExtendedCooldown(GameTestHelper helper) {
        try {
            ServerLevel level = helper.getLevel();
            Method blockUsingItem = Player.class.getDeclaredMethod("blockUsingItem", ServerLevel.class, LivingEntity.class);
            blockUsingItem.setAccessible(true);

            Husk axeAttacker = helper.spawn(EntityType.HUSK, new BlockPos(1, 1, 1));
            axeAttacker.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.DRAGON_AXE.get()));
            helper.assertTrue(axeAttacker.getSecondsToDisableBlocking() >= 5.0F,
                    "Attacker holding Dragon Axe must be able to disable shields");

            // 1. Dragon Axe disabling a vanilla Shield extends cooldown from 100 -> 120 ticks (+20 bonus)
            Player vanillaShieldDefender = makeBlockingPlayer(helper, Items.SHIELD);
            blockUsingItem.invoke(vanillaShieldDefender, level, axeAttacker);

            int vanillaShieldCooldown = remainingCooldown(vanillaShieldDefender, Items.SHIELD);
            int expectedVanillaCooldown = 100 + DragonLootConfig.dragonAxeShieldDisableBonusTicks();
            helper.assertTrue(vanillaShieldCooldown == expectedVanillaCooldown,
                    "Dragon Axe should disable vanilla shield for " + expectedVanillaCooldown + " ticks, got " + vanillaShieldCooldown);

            // 2. Vanilla Axe disabling Dragon Shield -> PlayerTickEvent.Post scales 100 -> 40 ticks (and does not re-scale!)
            Husk diamondAxeAttacker = helper.spawn(EntityType.HUSK, new BlockPos(3, 1, 1));
            diamondAxeAttacker.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_AXE));

            Player dragonShieldDefender = makeBlockingPlayer(helper, ModItems.DRAGON_SHIELD.get());
            blockUsingItem.invoke(dragonShieldDefender, level, diamondAxeAttacker);

            helper.assertTrue(remainingCooldown(dragonShieldDefender, ModItems.DRAGON_SHIELD.get()) == 100,
                    "Initial vanilla axe disable on Dragon Shield should be 100 ticks");

            NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(dragonShieldDefender));
            int adjustedCooldown = remainingCooldown(dragonShieldDefender, ModItems.DRAGON_SHIELD.get());
            helper.assertTrue(adjustedCooldown == 40,
                    "Dragon Shield disable cooldown must be scaled to 40 ticks (40% of 100), got " + adjustedCooldown);

            NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(dragonShieldDefender));
            helper.assertTrue(remainingCooldown(dragonShieldDefender, ModItems.DRAGON_SHIELD.get()) == 40,
                    "Dragon Shield cooldown must not be shrunk more than once per disable");

            // 3. Combined: Dragon Axe vs Dragon Shield -> 120 ticks extended, then scaled by 0.4 -> 48 ticks
            Player combinedDefender = makeBlockingPlayer(helper, ModItems.DRAGON_SHIELD.get());
            blockUsingItem.invoke(combinedDefender, level, axeAttacker);

            helper.assertTrue(remainingCooldown(combinedDefender, ModItems.DRAGON_SHIELD.get()) == 120,
                    "Dragon Axe should initially disable Dragon Shield for 120 ticks");
            NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(combinedDefender));
            int combinedCooldown = remainingCooldown(combinedDefender, ModItems.DRAGON_SHIELD.get());
            helper.assertTrue(combinedCooldown == 48,
                    "Dragon Axe vs Dragon Shield final cooldown should be 48 ticks (40% of 120), got " + combinedCooldown);

            helper.succeed();
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    public static void dragonAdvancementsUnlockRecipesAndGrantArmorChallenge(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var advManager = level.getServer().getAdvancements();
        var recipeManager = level.recipeAccess();

        AdvancementHolder dragonRecipesAdv = advManager.get(DragonLoot.id("dragon_recipes"));
        AdvancementHolder vanillaRecipesAdv = advManager.get(DragonLoot.id("dragon_recipes_vanilla"));
        AdvancementHolder compatRecipesAdv = advManager.get(DragonLoot.id("compat/netherite_ext/dragon_recipes"));
        AdvancementHolder templateRecipeAdv = advManager.get(DragonLoot.id("recipes/misc/dragon_upgrade_smithing_template"));
        AdvancementHolder dragonArmorAdv = advManager.get(DragonLoot.id("dragon_armor"));

        helper.assertTrue(dragonRecipesAdv != null, "Missing loaded advancement dragonloot:dragon_recipes");
        helper.assertTrue(vanillaRecipesAdv != null, "Missing loaded advancement dragonloot:dragon_recipes_vanilla");
        helper.assertTrue(compatRecipesAdv == null,
                "netherite_ext compat advancement must NOT load when netherite_ext is absent");
        helper.assertTrue(recipeManager.byKey(recipeKey("compat/netherite_ext/dragon_bow")).isEmpty(),
                "netherite_ext compat recipes must NOT load when netherite_ext is absent");
        helper.assertTrue(templateRecipeAdv != null, "Missing loaded advancement dragonloot:recipes/misc/dragon_upgrade_smithing_template");
        helper.assertTrue(dragonArmorAdv != null, "Missing loaded advancement dragonloot:dragon_armor");

        for (AdvancementHolder holder : List.of(dragonRecipesAdv, vanillaRecipesAdv)) {
            for (ResourceKey<Recipe<?>> key : holder.value().rewards().recipes()) {
                helper.assertTrue(recipeManager.byKey(key).isPresent(),
                        holder.id() + " reward references missing live recipe: " + key.identifier());
            }
        }
        helper.assertTrue(dragonRecipesAdv.value().rewards().recipes().size() == 15,
                "dragon_recipes should unlock 15 core smithing recipes");
        helper.assertTrue(vanillaRecipesAdv.value().rewards().recipes().size() == 5,
                "dragon_recipes_vanilla should unlock 5 vanilla-fallback smithing recipes");

        ServerPlayer player = makeSurvivalServerPlayer(helper);

        ItemStack scale = new ItemStack(ModItems.DRAGON_SCALE.get());
        player.getInventory().add(scale.copy());
        CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), scale);
        helper.assertTrue(player.getAdvancements().getOrStartProgress(dragonRecipesAdv).isDone(),
                "Obtaining dragon_scale must complete dragonloot:dragon_recipes");
        helper.assertTrue(player.getAdvancements().getOrStartProgress(vanillaRecipesAdv).isDone(),
                "Obtaining dragon_scale must complete dragonloot:dragon_recipes_vanilla");
        helper.assertTrue(player.getRecipeBook().contains(recipeKey("dragon_bow")),
                "Recipe book must unlock dragon_bow");
        helper.assertTrue(player.getRecipeBook().contains(recipeKey("dragon_shield")),
                "Recipe book must unlock dragon_shield");
        helper.assertTrue(player.getRecipeBook().contains(recipeKey("upgraded_dragon_chestplate")),
                "Recipe book must unlock upgraded_dragon_chestplate");
        helper.assertTrue(player.getRecipeBook().contains(recipeKey("dragon_spear")),
                "Recipe book must unlock dragon_spear");
        helper.assertTrue(player.getRecipeBook().contains(recipeKey("dragon_fishing_rod")),
                "Recipe book must unlock dragon_fishing_rod");
        helper.assertTrue(player.getRecipeBook().contains(recipeKey("dragon_shears")),
                "Recipe book must unlock dragon_shears");

        ItemStack template = new ItemStack(ModItems.DRAGON_UPGRADE_SMITHING_TEMPLATE.get());
        player.getInventory().add(template.copy());
        CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), template);
        helper.assertTrue(player.getAdvancements().getOrStartProgress(templateRecipeAdv).isDone(),
                "Obtaining upgrade template must complete template recipe advancement");
        helper.assertTrue(player.getRecipeBook().contains(recipeKey("dragon_upgrade_smithing_template")),
                "Recipe book must unlock dragon_upgrade_smithing_template duplication");

        for (Item piece : List.of(
                ModItems.DRAGON_HELMET.get(),
                ModItems.DRAGON_CHESTPLATE.get(),
                ModItems.DRAGON_LEGGINGS.get(),
                ModItems.DRAGON_BOOTS.get()
        )) {
            ItemStack pieceStack = new ItemStack(piece);
            player.getInventory().add(pieceStack.copy());
            CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), pieceStack);
        }
        helper.assertTrue(player.getAdvancements().getOrStartProgress(dragonArmorAdv).isDone(),
                "Obtaining all 4 dragon armor pieces must complete dragonloot:dragon_armor");

        helper.succeed();
    }

    public static void dragonToolsHarvestTierIsAboveNetherite(GameTestHelper helper) {
        ItemStack pickaxe = new ItemStack(ModItems.DRAGON_PICKAXE.get());
        helper.assertTrue(pickaxe.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()),
                "Dragon Pickaxe must be correct tool for obsidian");
        helper.assertTrue(pickaxe.isCorrectToolForDrops(Blocks.ANCIENT_DEBRIS.defaultBlockState()),
                "Dragon Pickaxe must be correct tool for ancient debris");
        helper.assertTrue(pickaxe.isCorrectToolForDrops(ModBlocks.DRAGON_ANVIL.get().defaultBlockState()),
                "Dragon Pickaxe must be correct tool for dragon anvil");

        var toolComponent = pickaxe.get(DataComponents.TOOL);
        helper.assertTrue(toolComponent != null, "Dragon Pickaxe must have TOOL component");
        boolean deniesDragonIncorrect = toolComponent.rules().stream()
                .anyMatch(rule -> Boolean.FALSE.equals(rule.correctForDrops().orElse(null))
                        && rule.blocks().unwrapKey().map(ModTags.INCORRECT_FOR_DRAGON_TOOL::equals).orElse(false));
        helper.assertTrue(deniesDragonIncorrect,
                "Dragon Pickaxe TOOL component must use dragonloot:incorrect_for_dragon_tool instead of netherite's tag");

        helper.succeed();
    }

    public static void dragonItemComponentsAttributesAndFireResistance(GameTestHelper helper) {
        int expectedToolDurability = 67 * 37;

        helper.assertTrue(new ItemStack(ModItems.DRAGON_HELMET.get()).getMaxDamage() == 26 * 37, "Helmet durability mismatch");
        helper.assertTrue(new ItemStack(ModItems.DRAGON_CHESTPLATE.get()).getMaxDamage() == 35 * 37, "Chestplate durability mismatch");
        helper.assertTrue(new ItemStack(ModItems.DRAGON_LEGGINGS.get()).getMaxDamage() == 32 * 37, "Leggings durability mismatch");
        helper.assertTrue(new ItemStack(ModItems.DRAGON_BOOTS.get()).getMaxDamage() == 28 * 37, "Boots durability mismatch");
        helper.assertTrue(new ItemStack(ModItems.UPGRADED_DRAGON_CHESTPLATE.get()).getMaxDamage() == 35 * 37, "Winged chestplate durability mismatch");
        helper.assertFalse(new ItemStack(ModItems.DRAGON_CHESTPLATE.get()).has(DataComponents.GLIDER), "Regular chestplate must not have GLIDER");
        helper.assertTrue(new ItemStack(ModItems.UPGRADED_DRAGON_CHESTPLATE.get()).has(DataComponents.GLIDER), "Winged chestplate must have GLIDER");

        ItemStack sword = new ItemStack(ModItems.DRAGON_SWORD.get());
        helper.assertTrue(sword.getMaxDamage() == expectedToolDurability, "Sword durability mismatch");
        helper.assertTrue(Math.abs(sumAttribute(sword, Attributes.ATTACK_DAMAGE, EquipmentSlotGroup.MAINHAND) - 8.0D) < 1e-6D, "Sword damage mismatch");
        helper.assertTrue(Math.abs(sumAttribute(sword, Attributes.ATTACK_SPEED, EquipmentSlotGroup.MAINHAND) - (-2.4D)) < 1e-6D, "Sword speed mismatch");
        helper.assertTrue(Math.abs(sumAttribute(sword, Attributes.ENTITY_INTERACTION_RANGE, EquipmentSlotGroup.MAINHAND) - 0.5D) < 1e-6D, "Sword reach mismatch");

        ItemStack axe = new ItemStack(ModItems.DRAGON_AXE.get());
        helper.assertTrue(Math.abs(sumAttribute(axe, Attributes.ATTACK_DAMAGE, EquipmentSlotGroup.MAINHAND) - 10.0D) < 1e-6D, "Axe damage mismatch");
        ItemStack pickaxe = new ItemStack(ModItems.DRAGON_PICKAXE.get());
        helper.assertTrue(Math.abs(sumAttribute(pickaxe, Attributes.ATTACK_DAMAGE, EquipmentSlotGroup.MAINHAND) - 6.0D) < 1e-6D, "Pickaxe damage mismatch");
        ItemStack shovel = new ItemStack(ModItems.DRAGON_SHOVEL.get());
        helper.assertTrue(Math.abs(sumAttribute(shovel, Attributes.ATTACK_DAMAGE, EquipmentSlotGroup.MAINHAND) - 6.5D) < 1e-6D, "Shovel damage mismatch");
        ItemStack hoe = new ItemStack(ModItems.DRAGON_HOE.get());
        helper.assertTrue(Math.abs(sumAttribute(hoe, Attributes.ATTACK_DAMAGE, EquipmentSlotGroup.MAINHAND) - 1.0D) < 1e-6D, "Hoe damage mismatch");

        ItemStack mace = new ItemStack(ModItems.DRAGON_MACE.get());
        helper.assertTrue(mace.getMaxDamage() == expectedToolDurability, "Mace durability mismatch");
        helper.assertTrue(Math.abs(sumAttribute(mace, Attributes.ATTACK_DAMAGE, EquipmentSlotGroup.MAINHAND) - 6.0D) < 1e-6D, "Mace damage mismatch");
        helper.assertTrue(Math.abs(sumAttribute(mace, Attributes.SAFE_FALL_DISTANCE, EquipmentSlotGroup.MAINHAND) - 3.0D) < 1e-6D, "Mace safe fall mismatch");
        Enchantable maceEnchantable = mace.get(DataComponents.ENCHANTABLE);
        helper.assertTrue(maceEnchantable != null && maceEnchantable.value() == 20, "Mace enchantability must be 20");
        helper.assertTrue(mace.isValidRepairItem(new ItemStack(ModItems.DRAGON_SCALE.get())), "Mace must be repaired by dragon scale");
        helper.assertFalse(mace.isValidRepairItem(new ItemStack(Items.BREEZE_ROD)), "Mace must not be repaired by breeze rod");

        ItemStack trident = new ItemStack(ModItems.DRAGON_TRIDENT.get());
        helper.assertTrue(trident.getMaxDamage() == expectedToolDurability, "Trident durability mismatch");
        helper.assertTrue(Math.abs(sumAttribute(trident, Attributes.ATTACK_DAMAGE, EquipmentSlotGroup.MAINHAND) - 9.0D) < 1e-6D, "Trident damage mismatch");

        ItemStack shield = new ItemStack(ModItems.DRAGON_SHIELD.get());
        helper.assertTrue(shield.getMaxDamage() == expectedToolDurability, "Shield durability mismatch");
        helper.assertTrue(shield.has(DataComponents.BLOCKS_ATTACKS), "Shield must have BLOCKS_ATTACKS component");

        ItemStack spear = new ItemStack(ModItems.DRAGON_SPEAR.get());
        helper.assertTrue(spear.getMaxDamage() == expectedToolDurability, "Spear durability mismatch");
        helper.assertTrue(Math.abs(sumAttribute(spear, Attributes.ATTACK_DAMAGE, EquipmentSlotGroup.MAINHAND) - 5.0D) < 1e-6D, "Spear damage mismatch");
        KineticWeapon spearKinetic = spear.get(DataComponents.KINETIC_WEAPON);
        helper.assertTrue(spearKinetic != null
                        && Math.abs(spearKinetic.damageMultiplier() - 1.325F) < 1e-6F
                        && spearKinetic.delayTicks() == 7,
                "Dragon Spear KINETIC_WEAPON stats mismatch");
        helper.assertTrue(spear.has(DataComponents.PIERCING_WEAPON), "Dragon Spear must have PIERCING_WEAPON");
        helper.assertTrue(spear.has(DataComponents.ATTACK_RANGE), "Dragon Spear must have ATTACK_RANGE");
        Enchantable spearEnchantable = spear.get(DataComponents.ENCHANTABLE);
        helper.assertTrue(spearEnchantable != null && spearEnchantable.value() == 20, "Spear enchantability must be 20");
        helper.assertTrue(spear.isValidRepairItem(new ItemStack(ModItems.DRAGON_SCALE.get())), "Spear must be repaired by dragon scale");
        helper.assertTrue(spear.is(ItemTags.SPEARS), "Dragon Spear must be in minecraft:spears");
        helper.assertTrue(spear.is(ItemTags.LUNGE_ENCHANTABLE), "Dragon Spear must be in minecraft:enchantable/lunge");

        ItemStack rod = new ItemStack(ModItems.DRAGON_FISHING_ROD.get());
        helper.assertTrue(rod.getMaxDamage() == expectedToolDurability, "Fishing rod durability mismatch");
        Enchantable rodEnchantable = rod.get(DataComponents.ENCHANTABLE);
        helper.assertTrue(rodEnchantable != null && rodEnchantable.value() == 20, "Fishing rod enchantability must be 20");
        helper.assertTrue(rod.isValidRepairItem(new ItemStack(ModItems.DRAGON_SCALE.get())), "Fishing rod must be repaired by dragon scale");
        helper.assertTrue(rod.canPerformAction(ItemAbilities.FISHING_ROD_CAST), "Dragon Fishing Rod must perform FISHING_ROD_CAST");
        helper.assertTrue(rod.is(ItemTags.FISHING_ENCHANTABLE), "Dragon Fishing Rod must be in minecraft:enchantable/fishing");
        helper.assertTrue(rod.is(ItemTags.DURABILITY_ENCHANTABLE), "Dragon Fishing Rod must be in minecraft:enchantable/durability");

        ItemStack shears = new ItemStack(ModItems.DRAGON_SHEARS.get());
        helper.assertTrue(shears.getMaxDamage() == expectedToolDurability, "Shears durability mismatch");
        Enchantable shearsEnchantable = shears.get(DataComponents.ENCHANTABLE);
        helper.assertTrue(shearsEnchantable != null && shearsEnchantable.value() == 20, "Shears enchantability must be 20");
        helper.assertTrue(shears.isValidRepairItem(new ItemStack(ModItems.DRAGON_SCALE.get())), "Shears must be repaired by dragon scale");
        helper.assertTrue(shears.canPerformAction(ItemAbilities.SHEARS_DIG), "Dragon Shears must perform SHEARS_DIG");
        helper.assertTrue(shears.canPerformAction(ItemAbilities.SHEARS_HARVEST), "Dragon Shears must perform SHEARS_HARVEST");
        helper.assertTrue(shears.canPerformAction(ItemAbilities.SHEARS_CARVE), "Dragon Shears must perform SHEARS_CARVE");
        helper.assertTrue(shears.is(ItemTags.MINING_ENCHANTABLE), "Dragon Shears must be in minecraft:enchantable/mining");
        helper.assertTrue(shears.is(ItemTags.DURABILITY_ENCHANTABLE), "Dragon Shears must be in minecraft:enchantable/durability");
        helper.assertTrue(Math.abs(shears.getDestroySpeed(Blocks.COBWEB.defaultBlockState()) - 25.0F) < 1e-6F, "Dragon Shears cobweb speed mismatch");
        helper.assertTrue(Math.abs(shears.getDestroySpeed(Blocks.OAK_LEAVES.defaultBlockState()) - 25.0F) < 1e-6F, "Dragon Shears leaves speed mismatch");
        helper.assertTrue(Math.abs(shears.getDestroySpeed(Blocks.WHITE_WOOL.defaultBlockState()) - 10.0F) < 1e-6F, "Dragon Shears wool speed mismatch");
        helper.assertTrue(Math.abs(shears.getDestroySpeed(Blocks.VINE.defaultBlockState()) - 5.0F) < 1e-6F, "Dragon Shears vine speed mismatch");
        helper.assertTrue(Math.abs(shears.getDestroySpeed(Blocks.GLOW_LICHEN.defaultBlockState()) - 5.0F) < 1e-6F, "Dragon Shears glow lichen speed mismatch");

        ItemStack horseArmor = new ItemStack(ModItems.DRAGON_HORSE_ARMOR.get());
        helper.assertTrue(horseArmor.getMaxStackSize() == 1, "Horse armor max stack size must be 1");
        helper.assertTrue(Math.abs(sumAttribute(horseArmor, Attributes.ARMOR, EquipmentSlotGroup.BODY) - DragonArmorMaterial.HORSE_ARMOR_DEFENSE) < 1e-6D,
                "Horse armor defense attribute mismatch");

        for (Item item : List.of(
                ModItems.DRAGON_SCALE.get(), ModItems.DRAGON_HORSE_ARMOR.get(),
                ModItems.DRAGON_HELMET.get(), ModItems.DRAGON_CHESTPLATE.get(),
                ModItems.DRAGON_LEGGINGS.get(), ModItems.DRAGON_BOOTS.get(),
                ModItems.UPGRADED_DRAGON_CHESTPLATE.get(),
                ModItems.DRAGON_PICKAXE.get(), ModItems.DRAGON_AXE.get(),
                ModItems.DRAGON_SHOVEL.get(), ModItems.DRAGON_HOE.get(),
                ModItems.DRAGON_SWORD.get(), ModItems.DRAGON_SPEAR.get(),
                ModItems.DRAGON_MACE.get(),
                ModItems.DRAGON_BOW.get(), ModItems.DRAGON_CROSSBOW.get(),
                ModItems.DRAGON_TRIDENT.get(), ModItems.DRAGON_SHIELD.get(),
                ModItems.DRAGON_FISHING_ROD.get(), ModItems.DRAGON_SHEARS.get()
        )) {
            DamageResistant resistant = new ItemStack(item).get(DataComponents.DAMAGE_RESISTANT);
            helper.assertTrue(resistant != null && DamageTypeTags.IS_FIRE.equals(resistant.types().unwrapKey().orElse(null)),
                    "Expected IS_FIRE DAMAGE_RESISTANT on " + BuiltInRegistries.ITEM.getKey(item));
        }

        helper.succeed();
    }

    public static void dragonSpearFishingRodAndShearsMechanics(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var enchantments = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);

        // 1. Dragon Spear accepts Lunge and Sharpness
        ItemStack spear = new ItemStack(ModItems.DRAGON_SPEAR.get());
        helper.assertTrue(enchantments.getOrThrow(Enchantments.LUNGE).value().canEnchant(spear),
                "Dragon Spear must accept Lunge enchantment");
        helper.assertTrue(enchantments.getOrThrow(Enchantments.SHARPNESS).value().canEnchant(spear),
                "Dragon Spear must accept Sharpness enchantment");

        // 2. Dragon Fishing Rod casts, keeps bobber alive while held, and retrieves cleanly
        ServerPlayer fisher = makeSurvivalServerPlayer(helper);
        Vec3 fisherPos = Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 2, 2)));
        fisher.setPos(fisherPos.x, fisherPos.y, fisherPos.z);
        ItemStack rod = new ItemStack(ModItems.DRAGON_FISHING_ROD.get());
        fisher.setItemInHand(InteractionHand.MAIN_HAND, rod);
        helper.assertTrue(enchantments.getOrThrow(Enchantments.LUCK_OF_THE_SEA).value().canEnchant(rod),
                "Dragon Fishing Rod must accept Luck of the Sea");
        helper.assertTrue(enchantments.getOrThrow(Enchantments.LURE).value().canEnchant(rod),
                "Dragon Fishing Rod must accept Lure");

        InteractionResult castResult = rod.use(level, fisher, InteractionHand.MAIN_HAND);
        helper.assertTrue(castResult.consumesAction(), "Dragon Fishing Rod cast must succeed, got " + castResult);
        helper.assertTrue(fisher.fishing != null && fisher.fishing.isAlive(), "Dragon Fishing Rod must spawn FishingHook");
        fisher.fishing.tick();
        helper.assertTrue(fisher.fishing != null && fisher.fishing.isAlive(),
                "FishingHook must stay alive while holding Dragon Fishing Rod");

        InteractionResult retrieveResult = rod.use(level, fisher, InteractionHand.MAIN_HAND);
        helper.assertTrue(retrieveResult.consumesAction(), "Dragon Fishing Rod retrieve must succeed, got " + retrieveResult);
        helper.assertTrue(fisher.fishing == null, "FishingHook must be cleared after retrieve");

        // 3. Dragon Shears shears sheep by hand and via dispenser
        ItemStack shears = new ItemStack(ModItems.DRAGON_SHEARS.get());
        helper.assertTrue(enchantments.getOrThrow(Enchantments.EFFICIENCY).value().canEnchant(shears),
                "Dragon Shears must accept Efficiency");
        Sheep handSheep = helper.spawn(EntityType.SHEEP, new BlockPos(1, 1, 1));
        handSheep.setSheared(false);
        Player shearer = helper.makeMockPlayer(GameType.SURVIVAL);
        shearer.setItemInHand(InteractionHand.MAIN_HAND, shears);
        InteractionResult shearResult = shears.interactLivingEntity(shearer, handSheep, InteractionHand.MAIN_HAND);
        helper.assertTrue(shearResult.consumesAction(), "Dragon Shears must shear sheep, got " + shearResult);
        helper.assertTrue(handSheep.isSheared(), "Sheep must be sheared after Dragon Shears interaction");
        helper.assertTrue(shears.getDamageValue() == 1, "Dragon Shears must take 1 damage after shearing sheep");

        DispenseItemBehavior behavior = DispenserBlock.DISPENSER_REGISTRY.get(ModItems.DRAGON_SHEARS.get());
        helper.assertTrue(behavior instanceof ShearsDispenseItemBehavior,
                "Dragon Shears must be registered with ShearsDispenseItemBehavior");
        BlockPos dispenserRel = new BlockPos(3, 1, 1);
        BlockPos sheepRel = new BlockPos(3, 1, 2);
        helper.setBlock(dispenserRel, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.SOUTH));
        Sheep dispenserSheep = helper.spawn(EntityType.SHEEP, sheepRel);
        dispenserSheep.setSheared(false);
        BlockPos dispenserAbs = helper.absolutePos(dispenserRel);
        BlockState dispenserState = level.getBlockState(dispenserAbs);
        DispenserBlockEntity dispenserEntity = (DispenserBlockEntity) level.getBlockEntity(dispenserAbs);
        helper.assertTrue(dispenserEntity != null, "Expected DispenserBlockEntity");
        ItemStack dispensedShears = new ItemStack(ModItems.DRAGON_SHEARS.get());
        behavior.dispense(new BlockSource(level, dispenserAbs, dispenserState, dispenserEntity), dispensedShears);
        helper.assertTrue(dispenserSheep.isSheared(), "Dispenser with Dragon Shears must shear sheep in front of it");
        helper.assertTrue(dispensedShears.getDamageValue() == 1, "Dispensed Dragon Shears must take 1 damage");

        helper.succeed();
    }

    private static double sumAttribute(ItemStack stack, Holder<Attribute> attribute, EquipmentSlotGroup slot) {
        ItemAttributeModifiers modifiers = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        return modifiers.modifiers().stream()
                .filter(entry -> entry.attribute().equals(attribute) && entry.slot() == slot)
                .map(ItemAttributeModifiers.Entry::modifier)
                .mapToDouble(AttributeModifier::amount)
                .sum();
    }

    private static ResourceKey<Recipe<?>> recipeKey(String path) {
        return ResourceKey.create(Registries.RECIPE, DragonLoot.id(path));
    }

    private static Player makeBlockingPlayer(GameTestHelper helper, Item shieldItem) {
        Player defender = helper.makeMockPlayer(GameType.SURVIVAL);
        defender.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(shieldItem));
        defender.startUsingItem(InteractionHand.MAIN_HAND);
        // Advance past BlocksAttacks 0.25s (5 tick) block delay so getItemBlockingWith() is active.
        for (int i = 0; i < 6; i++) {
            defender.tick();
        }
        helper.assertTrue(defender.getItemBlockingWith() != null && defender.getItemBlockingWith().is(shieldItem),
                "Defender must be actively blocking with " + BuiltInRegistries.ITEM.getKey(shieldItem));
        return defender;
    }

    private static ServerPlayer makeSurvivalServerPlayer(GameTestHelper helper) {
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(
                new GameProfile(UUID.randomUUID(), "dragonloot-test-player"), false);
        ServerPlayer player = new ServerPlayer(
                helper.getLevel().getServer(), helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        helper.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        return player;
    }

    private static long countDragonScales(ServerLevel level, AABB box) {
        return level.getEntitiesOfClass(ItemEntity.class, box,
                entity -> entity.getItem().is(ModItems.DRAGON_SCALE.get())).stream()
                .mapToLong(entity -> entity.getItem().getCount())
                .sum();
    }

    private static double shootBowAndMeasureBaseDamage(GameTestHelper helper, ServerLevel level,
                                                       Vec3 pos, AABB searchBox, Item bowItem) {
        clearArrows(level, searchBox);
        Player shooter = helper.makeMockPlayer(GameType.SURVIVAL);
        shooter.setPos(pos.x, pos.y, pos.z);
        ItemStack bow = new ItemStack(bowItem);
        shooter.setItemInHand(InteractionHand.MAIN_HAND, bow);
        shooter.getInventory().add(new ItemStack(Items.ARROW, 2));

        bow.releaseUsing(level, shooter, bow.getUseDuration(shooter) - 20);
        List<AbstractArrow> arrows = level.getEntitiesOfClass(AbstractArrow.class, searchBox);
        helper.assertTrue(arrows.size() == 1,
                "Expected 1 arrow from " + BuiltInRegistries.ITEM.getKey(bowItem) + ", found " + arrows.size());
        double damage = ((AbstractArrowAccessor) arrows.getFirst()).dragonloot$getBaseDamage();
        clearArrows(level, searchBox);
        return damage;
    }

    private static double shootCrossbowAndMeasureBaseDamage(GameTestHelper helper, ServerLevel level,
                                                            Vec3 pos, AABB searchBox, Item crossbowItem) {
        clearArrows(level, searchBox);
        Player shooter = helper.makeMockPlayer(GameType.SURVIVAL);
        shooter.setPos(pos.x, pos.y, pos.z);
        ItemStack crossbow = new ItemStack(crossbowItem);
        crossbow.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(new ItemStackTemplate(Items.ARROW)));
        shooter.setItemInHand(InteractionHand.MAIN_HAND, crossbow);

        crossbow.use(level, shooter, InteractionHand.MAIN_HAND);
        List<AbstractArrow> arrows = level.getEntitiesOfClass(AbstractArrow.class, searchBox);
        helper.assertTrue(arrows.size() == 1,
                "Expected 1 arrow from " + BuiltInRegistries.ITEM.getKey(crossbowItem) + ", found " + arrows.size());
        double damage = ((AbstractArrowAccessor) arrows.getFirst()).dragonloot$getBaseDamage();
        clearArrows(level, searchBox);
        return damage;
    }

    private static void clearArrows(ServerLevel level, AABB box) {
        for (AbstractArrow arrow : level.getEntitiesOfClass(AbstractArrow.class, box)) {
            arrow.discard();
        }
    }

    private static int remainingCooldown(Player player, Item item) {
        ItemCooldowns cooldowns = player.getCooldowns();
        var instance = cooldowns.cooldowns.get(BuiltInRegistries.ITEM.getKey(item));
        return instance == null ? 0 : instance.endTime() - cooldowns.tickCount;
    }
}
