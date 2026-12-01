package net.dragonloot.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.dragonloot.DragonLoot;
import net.dragonloot.config.DragonLootConfig;
import net.dragonloot.entity.DragonTridentEntity;
import net.dragonloot.init.ModBlocks;
import net.dragonloot.init.ModEntities;
import net.dragonloot.init.ModItems;
import net.dragonloot.init.ModTags;
import net.dragonloot.item.DragonArmorItem;
import net.dragonloot.item.DragonTridentItem;
import net.dragonloot.menu.DragonAnvilMenu;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.AnvilRepairEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@GameTestHolder(DragonLootGameTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DragonLootGameTests {

    private static final String EMPTY_TEMPLATE = "empty";

    private DragonLootGameTests() {
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void allSmithingRecipesAndTemplateDuplication(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RecipeManager recipes = level.getRecipeManager();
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
                new SmithingCase(Items.MACE, scale, ModItems.DRAGON_MACE.get()),
                new SmithingCase(Items.BOW, scale, ModItems.DRAGON_BOW.get()),
                new SmithingCase(Items.CROSSBOW, scale, ModItems.DRAGON_CROSSBOW.get()),
                new SmithingCase(Items.TRIDENT, scale, ModItems.DRAGON_TRIDENT.get()),
                new SmithingCase(Items.SHIELD, scale, ModItems.DRAGON_SHIELD.get()),
                new SmithingCase(Items.DIAMOND_HORSE_ARMOR, scale, ModItems.DRAGON_HORSE_ARMOR.get())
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

            ItemStack result = match.get().value().assemble(input, level.registryAccess());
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
        ItemStack dupResult = dupRecipe.get().value().assemble(dupInput, level.registryAccess());
        helper.assertTrue(dupResult.is(template) && dupResult.getCount() == 2,
                "Template duplication should output 2 templates, got " + dupResult);

        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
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

    @GameTest(template = EMPTY_TEMPLATE)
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
                ModItems.DRAGON_MACE.get(),
                ModItems.DRAGON_BOW.get(),
                ModItems.DRAGON_CROSSBOW.get(),
                ModItems.DRAGON_TRIDENT.get(),
                ModItems.DRAGON_SHIELD.get(),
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
            helper.assertFalse(entity.hurt(explosion, 100.0F),
                    "ItemEntity should resist explosion for " + BuiltInRegistries.ITEM.getKey(item));
            helper.assertTrue(entity.isAlive(),
                    "ItemEntity must survive explosion for " + BuiltInRegistries.ITEM.getKey(item));
        }

        // Fire-resistant dragon gear resists lava
        ItemEntity scaleEntity = new ItemEntity(level, pos.x, pos.y, pos.z, new ItemStack(ModItems.DRAGON_SCALE.get()));
        helper.assertFalse(scaleEntity.hurt(lava, 100.0F), "Dragon scale should resist lava damage");

        // Non-tagged vanilla item is still vulnerable to explosions
        ItemStack diamondSword = new ItemStack(Items.DIAMOND_SWORD);
        helper.assertFalse(diamondSword.is(ModTags.EXPLOSION_RESISTANT), "Diamond sword must not be explosion resistant");
        helper.assertTrue(diamondSword.canBeHurtBy(explosion), "Diamond sword should be hurt by explosion");
        ItemEntity swordEntity = new ItemEntity(level, pos.x, pos.y, pos.z, diamondSword);
        helper.assertTrue(swordEntity.hurt(explosion, 100.0F), "Diamond sword ItemEntity should take explosion damage");

        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE, timeoutTicks = 40)
    public static void enderDragonDropsScalesAtDeathTick150Only(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 2, 2)));

        Player nearbyPlayer = helper.makeMockPlayer(GameType.SURVIVAL);
        nearbyPlayer.setPos(center.x, center.y, center.z);
        level.addFreshEntity(nearbyPlayer);

        EnderDragon dragon = EntityType.ENDER_DRAGON.create(level);
        helper.assertTrue(dragon != null, "Failed to create EnderDragon");
        dragon.setPos(center.x, center.y, center.z);
        level.addFreshEntity(dragon);

        // LivingDropsEvent must NOT prematurely drop scales (prevents mid-air/void drops)
        List<ItemEntity> capturedDrops = new ArrayList<>();
        CommonHooks.onLivingDrops(dragon, level.damageSources().genericKill(), capturedDrops, true);
        helper.assertTrue(capturedDrops.isEmpty(),
                "LivingDropsEvent must not spawn dragon scales prematurely, got " + capturedDrops.size());

        // Advance dragon death animation right before tick 150 and let real server ticks drive it
        dragon.setHealth(0.0F);
        dragon.dragonDeathTime = 149;

        int minExpected = DragonLootConfig.scaleMinimumDropAmount();
        int maxExpected = minExpected + DragonLootConfig.additionalScalesPerPlayer() * 4;
        AABB searchArea = new AABB(center, center).inflate(16.0D);

        helper.runAfterDelay(2, () -> {
            long countAtTick150 = countDragonScales(level, searchArea);
            helper.assertTrue(countAtTick150 >= minExpected && countAtTick150 <= maxExpected,
                    "Expected between " + minExpected + " and " + maxExpected
                            + " dragon scales at death tick 150, found " + countAtTick150);

            helper.runAfterDelay(5, () -> {
                long countLater = countDragonScales(level, searchArea);
                helper.assertTrue(countLater == countAtTick150,
                        "Dragon scales must drop only once at tick 150 (was " + countAtTick150 + ", later " + countLater + ")");
                dragon.discard();
                nearbyPlayer.discard();
                helper.succeed();
            });
        });
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void wingedDragonChestplateBreaksIntoDamagedElytra(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();

        // Case 1: Breaking via ItemStack.hurtAndBreak (ItemStackMixin)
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

        // Case 2: Breaking via elytraFlightTick at flightTicks % 20 == 0
        Player flightPlayer = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack wingedFlight = new ItemStack(ModItems.UPGRADED_DRAGON_CHESTPLATE.get());
        wingedFlight.setDamageValue(wingedFlight.getMaxDamage() - 1);
        flightPlayer.setItemSlot(EquipmentSlot.CHEST, wingedFlight);

        DragonArmorItem armorItem = (DragonArmorItem) ModItems.UPGRADED_DRAGON_CHESTPLATE.get();
        helper.assertTrue(armorItem.elytraFlightTick(wingedFlight, flightPlayer, 20),
                "elytraFlightTick must return true for winged chestplate");
        ItemStack flightRecovered = flightPlayer.getItemBySlot(EquipmentSlot.CHEST);
        helper.assertTrue(flightRecovered.is(Items.ELYTRA)
                        && flightRecovered.getDamageValue() == flightRecovered.getMaxDamage(),
                "elytraFlightTick at low durability must recover broken elytra");

        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void dragonAnvilBypassesTooExpensiveAndNeverBreaks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos relPos = new BlockPos(2, 1, 2);
        BlockPos absPos = helper.absolutePos(relPos);
        helper.setBlock(relPos, ModBlocks.DRAGON_ANVIL.get().defaultBlockState().setValue(AnvilBlock.FACING, Direction.NORTH));

        // Verify falling damage preserves the dragon anvil block state
        BlockState placed = level.getBlockState(absPos);
        helper.assertTrue(AnvilBlock.damage(placed) == placed, "AnvilBlock.damage must keep dragon_anvil intact");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        DragonAnvilMenu menu = new DragonAnvilMenu(0, player.getInventory(), ContainerLevelAccess.create(level, absPos));

        // Sword with prior work penalty of 40 + Sharpness V book (vanilla anvil rejects as "Too Expensive")
        ItemStack sword = new ItemStack(ModItems.DRAGON_SWORD.get());
        sword.set(DataComponents.REPAIR_COST, 40);
        var sharpness = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS);
        ItemStack book = EnchantedBookItem.createForEnchantment(new EnchantmentInstance(sharpness, 5));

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

        // Verify AnvilRepairEvent sets breakChance to 0.0F for DragonAnvilMenu
        player.containerMenu = menu;
        AnvilRepairEvent repairEvent = new AnvilRepairEvent(player, sword, book, output);
        NeoForge.EVENT_BUS.post(repairEvent);
        helper.assertTrue(repairEvent.getBreakChance() == 0.0F,
                "DragonAnvilMenu repair event must set breakChance to 0.0F, got " + repairEvent.getBreakChance());

        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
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

    @GameTest(template = EMPTY_TEMPLATE)
    public static void dragonTridentThrownDamageLegacyNbtAndLiquidRiptide(GameTestHelper helper) throws Exception {
        ServerLevel level = helper.getLevel();
        Vec3 center = Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 1, 2)));

        // 1. Thrown damage check (9.0F instead of vanilla 8.0F) on an unarmored target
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

        // 2. Legacy 1.20.1 NBT ("Dragon_Trident") migration check
        DragonTridentEntity migrated = new DragonTridentEntity(ModEntities.DRAGON_TRIDENT.get(), level);
        CompoundTag legacySave = new CompoundTag();
        CompoundTag legacyItem = new CompoundTag();
        legacyItem.putString("id", "dragonloot:dragon_trident");
        legacyItem.putByte("Count", (byte) 1);
        legacySave.put("Dragon_Trident", legacyItem);
        migrated.readAdditionalSaveData(legacySave);
        helper.assertTrue(migrated.getWeaponItem().is(ModItems.DRAGON_TRIDENT.get()),
                "Legacy Dragon_Trident NBT must migrate into 1.21 item component");

        // 3. Riptide usability: fails on dry land, succeeds in water and lava
        var riptide = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.RIPTIDE);
        ItemStack riptideTrident = new ItemStack(ModItems.DRAGON_TRIDENT.get());
        riptideTrident.enchant(riptide, 3);

        Player swimmer = helper.makeMockPlayer(GameType.SURVIVAL);
        swimmer.setItemInHand(InteractionHand.MAIN_HAND, riptideTrident);
        BlockPos fluidPos = new BlockPos(1, 1, 1);
        Vec3 fluidCenter = Vec3.atBottomCenterOf(helper.absolutePos(fluidPos));
        swimmer.setPos(fluidCenter.x, fluidCenter.y, fluidCenter.z);

        // Dry air -> FAIL
        helper.setBlock(fluidPos, Blocks.AIR);
        swimmer.baseTick();
        InteractionResult dryResult = riptideTrident.use(level, swimmer, InteractionHand.MAIN_HAND).getResult();
        helper.assertTrue(dryResult == InteractionResult.FAIL,
                "Riptide Dragon Trident must fail on dry land, got " + dryResult);

        // Water -> CONSUME
        helper.setBlock(fluidPos, Blocks.WATER);
        swimmer.baseTick();
        InteractionResult waterResult = riptideTrident.use(level, swimmer, InteractionHand.MAIN_HAND).getResult();
        swimmer.stopUsingItem();
        helper.assertTrue(waterResult == InteractionResult.CONSUME,
                "Riptide Dragon Trident must succeed in water, got " + waterResult);

        // Lava -> CONSUME
        helper.setBlock(fluidPos, Blocks.LAVA);
        swimmer.baseTick();
        InteractionResult lavaResult = riptideTrident.use(level, swimmer, InteractionHand.MAIN_HAND).getResult();
        swimmer.stopUsingItem();
        helper.assertTrue(lavaResult == InteractionResult.CONSUME,
                "Riptide Dragon Trident must succeed in lava, got " + lavaResult);

        trident.discard();
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void dragonSwordReachAndMaceSafeFallDistance(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = makeSurvivalServerPlayer(helper);
        double baseReach = player.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE);
        double baseSafeFall = player.getAttributeValue(Attributes.SAFE_FALL_DISTANCE);

        // Equip Dragon Sword and run real LivingEntity equipment tracking via doTick()
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.DRAGON_SWORD.get()));
        player.doTick();
        double swordReach = player.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE);
        helper.assertTrue(Math.abs((swordReach - baseReach) - DragonLootConfig.dragonSwordEntityReachBonus()) < 1e-6D,
                "Dragon Sword must add " + DragonLootConfig.dragonSwordEntityReachBonus()
                        + " entity reach (base=" + baseReach + ", withSword=" + swordReach + ")");

        // Swap to Dragon Mace and run real LivingEntity equipment tracking via doTick()
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.DRAGON_MACE.get()));
        player.doTick();
        double maceSafeFall = player.getAttributeValue(Attributes.SAFE_FALL_DISTANCE);
        helper.assertTrue(Math.abs((maceSafeFall - baseSafeFall) - DragonLootConfig.dragonMaceSafeFallDistanceBonus()) < 1e-6D,
                "Dragon Mace must add " + DragonLootConfig.dragonMaceSafeFallDistanceBonus()
                        + " safe fall distance (base=" + baseSafeFall + ", withMace=" + maceSafeFall + ")");

        // Verify a 5.5-block fall takes 0 damage while holding Dragon Mace, and Smash Attack still triggers at > 1.5 blocks
        float hpBefore = player.getHealth();
        player.causeFallDamage(5.5F, 1.0F, level.damageSources().fall());
        helper.assertTrue(player.getHealth() == hpBefore,
                "Holding Dragon Mace must negate fall damage for a 5.5-block fall");

        player.fallDistance = 2.0F;
        helper.assertTrue(MaceItem.canSmashAttack(player),
                "Safe fall distance bonus must not prevent Mace smash attacks at fallDistance > 1.5");

        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void dragonShieldReducedCooldownAndDragonAxeExtendedCooldown(GameTestHelper helper) throws Exception {
        Method blockUsingShield = Player.class.getDeclaredMethod("blockUsingShield", LivingEntity.class);
        blockUsingShield.setAccessible(true);

        Husk axeAttacker = helper.spawn(EntityType.HUSK, new BlockPos(1, 1, 1));
        axeAttacker.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.DRAGON_AXE.get()));
        helper.assertTrue(axeAttacker.canDisableShield(), "Attacker holding Dragon Axe must be able to disable shields");

        // 1. Dragon Axe disabling a vanilla Shield extends cooldown from 100 -> 120 ticks (+20 bonus)
        Player vanillaShieldDefender = helper.makeMockPlayer(GameType.SURVIVAL);
        vanillaShieldDefender.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        vanillaShieldDefender.startUsingItem(InteractionHand.MAIN_HAND);
        blockUsingShield.invoke(vanillaShieldDefender, axeAttacker);

        int vanillaShieldCooldown = remainingCooldown(vanillaShieldDefender, Items.SHIELD);
        int expectedVanillaCooldown = 100 + DragonLootConfig.dragonAxeShieldDisableBonusTicks();
        helper.assertTrue(vanillaShieldCooldown == expectedVanillaCooldown,
                "Dragon Axe should disable vanilla shield for " + expectedVanillaCooldown + " ticks, got " + vanillaShieldCooldown);

        // 2. Vanilla Axe disabling Dragon Shield -> PlayerTickEvent.Post scales 100 -> 40 ticks (and does not re-scale!)
        Husk diamondAxeAttacker = helper.spawn(EntityType.HUSK, new BlockPos(3, 1, 1));
        diamondAxeAttacker.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_AXE));

        Player dragonShieldDefender = helper.makeMockPlayer(GameType.SURVIVAL);
        dragonShieldDefender.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DRAGON_SHIELD.get()));
        dragonShieldDefender.startUsingItem(InteractionHand.MAIN_HAND);
        blockUsingShield.invoke(dragonShieldDefender, diamondAxeAttacker);

        helper.assertTrue(remainingCooldown(dragonShieldDefender, ModItems.DRAGON_SHIELD.get()) == 100,
                "Initial vanilla axe disable on Dragon Shield should be 100 ticks");

        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(dragonShieldDefender));
        int adjustedCooldown = remainingCooldown(dragonShieldDefender, ModItems.DRAGON_SHIELD.get());
        helper.assertTrue(adjustedCooldown == 40,
                "Dragon Shield disable cooldown must be scaled to 40 ticks (40% of 100), got " + adjustedCooldown);

        // Second post-tick must NOT shrink the already-adjusted cooldown again
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(dragonShieldDefender));
        helper.assertTrue(remainingCooldown(dragonShieldDefender, ModItems.DRAGON_SHIELD.get()) == 40,
                "Dragon Shield cooldown must not be shrunk more than once per disable");

        // 3. Combined: Dragon Axe vs Dragon Shield -> 120 ticks extended, then scaled by 0.4 -> 48 ticks
        Player combinedDefender = helper.makeMockPlayer(GameType.SURVIVAL);
        combinedDefender.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DRAGON_SHIELD.get()));
        combinedDefender.startUsingItem(InteractionHand.MAIN_HAND);
        blockUsingShield.invoke(combinedDefender, axeAttacker);

        helper.assertTrue(remainingCooldown(combinedDefender, ModItems.DRAGON_SHIELD.get()) == 120,
                "Dragon Axe should initially disable Dragon Shield for 120 ticks");
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(combinedDefender));
        int combinedCooldown = remainingCooldown(combinedDefender, ModItems.DRAGON_SHIELD.get());
        helper.assertTrue(combinedCooldown == 48,
                "Dragon Axe vs Dragon Shield final cooldown should be 48 ticks (40% of 120), got " + combinedCooldown);

        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void dragonAdvancementsUnlockRecipesAndGrantArmorChallenge(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var advManager = level.getServer().getAdvancements();
        var recipeManager = level.getRecipeManager();

        AdvancementHolder dragonRecipesAdv = advManager.get(DragonLoot.id("dragon_recipes"));
        AdvancementHolder vanillaRecipesAdv = advManager.get(DragonLoot.id("dragon_recipes_vanilla"));
        AdvancementHolder compatRecipesAdv = advManager.get(DragonLoot.id("compat/netherite_ext/dragon_recipes"));
        AdvancementHolder templateRecipeAdv = advManager.get(DragonLoot.id("recipes/misc/dragon_upgrade_smithing_template"));
        AdvancementHolder dragonArmorAdv = advManager.get(DragonLoot.id("dragon_armor"));

        helper.assertTrue(dragonRecipesAdv != null, "Missing loaded advancement dragonloot:dragon_recipes");
        helper.assertTrue(vanillaRecipesAdv != null, "Missing loaded advancement dragonloot:dragon_recipes_vanilla");
        helper.assertTrue(compatRecipesAdv == null,
                "netherite_ext compat advancement must NOT load when netherite_ext is absent");
        helper.assertTrue(recipeManager.byKey(DragonLoot.id("compat/netherite_ext/dragon_bow")).isEmpty(),
                "netherite_ext compat recipes must NOT load when netherite_ext is absent");
        helper.assertTrue(templateRecipeAdv != null, "Missing loaded advancement dragonloot:recipes/misc/dragon_upgrade_smithing_template");
        helper.assertTrue(dragonArmorAdv != null, "Missing loaded advancement dragonloot:dragon_armor");

        // Verify all reward recipes exist in the live RecipeManager
        for (AdvancementHolder holder : List.of(dragonRecipesAdv, vanillaRecipesAdv)) {
            for (ResourceLocation recipeId : holder.value().rewards().recipes()) {
                helper.assertTrue(recipeManager.byKey(recipeId).isPresent(),
                        holder.id() + " reward references missing live recipe: " + recipeId);
            }
        }
        helper.assertTrue(dragonRecipesAdv.value().rewards().recipes().size() == 11,
                "dragon_recipes should unlock 11 core smithing recipes");
        helper.assertTrue(vanillaRecipesAdv.value().rewards().recipes().size() == 6,
                "dragon_recipes_vanilla should unlock 6 vanilla-fallback smithing recipes");

        ServerPlayer player = makeSurvivalServerPlayer(helper);

        // 1. Picking up Dragon Scale unlocks dragon_recipes + dragon_recipes_vanilla (all 17 smithing recipes)
        ItemStack scale = new ItemStack(ModItems.DRAGON_SCALE.get());
        player.getInventory().add(scale.copy());
        CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), scale);
        helper.assertTrue(player.getAdvancements().getOrStartProgress(dragonRecipesAdv).isDone(),
                "Obtaining dragon_scale must complete dragonloot:dragon_recipes");
        helper.assertTrue(player.getAdvancements().getOrStartProgress(vanillaRecipesAdv).isDone(),
                "Obtaining dragon_scale must complete dragonloot:dragon_recipes_vanilla");
        helper.assertTrue(player.getRecipeBook().contains(DragonLoot.id("dragon_bow")),
                "Recipe book must unlock dragon_bow");
        helper.assertTrue(player.getRecipeBook().contains(DragonLoot.id("dragon_shield")),
                "Recipe book must unlock dragon_shield");
        helper.assertTrue(player.getRecipeBook().contains(DragonLoot.id("upgraded_dragon_chestplate")),
                "Recipe book must unlock upgraded_dragon_chestplate");

        // 2. Picking up upgrade template unlocks duplication recipe
        ItemStack template = new ItemStack(ModItems.DRAGON_UPGRADE_SMITHING_TEMPLATE.get());
        player.getInventory().add(template.copy());
        CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), template);
        helper.assertTrue(player.getAdvancements().getOrStartProgress(templateRecipeAdv).isDone(),
                "Obtaining upgrade template must complete template recipe advancement");
        helper.assertTrue(player.getRecipeBook().contains(DragonLoot.id("dragon_upgrade_smithing_template")),
                "Recipe book must unlock dragon_upgrade_smithing_template duplication");

        // 3. Obtaining full suit of dragon armor completes dragon_armor challenge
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

    @GameTest(template = EMPTY_TEMPLATE)
    public static void dragonToolsHarvestTierIsAboveNetherite(GameTestHelper helper) {
        ItemStack pickaxe = new ItemStack(ModItems.DRAGON_PICKAXE.get());
        helper.assertTrue(pickaxe.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()),
                "Dragon Pickaxe must be correct tool for obsidian");
        helper.assertTrue(pickaxe.isCorrectToolForDrops(Blocks.ANCIENT_DEBRIS.defaultBlockState()),
                "Dragon Pickaxe must be correct tool for ancient debris");
        helper.assertTrue(pickaxe.isCorrectToolForDrops(ModBlocks.DRAGON_ANVIL.get().defaultBlockState()),
                "Dragon Pickaxe must be correct tool for dragon anvil");

        // Verify live tag semantics: Dragon tool tier uses dragonloot:incorrect_for_dragon_tool (above netherite)
        var toolComponent = pickaxe.get(DataComponents.TOOL);
        helper.assertTrue(toolComponent != null, "Dragon Pickaxe must have TOOL component");
        boolean deniesDragonIncorrect = toolComponent.rules().stream()
                .anyMatch(rule -> Boolean.FALSE.equals(rule.correctForDrops().orElse(null))
                        && rule.blocks().unwrapKey().map(ModTags.INCORRECT_FOR_DRAGON_TOOL::equals).orElse(false));
        helper.assertTrue(deniesDragonIncorrect,
                "Dragon Pickaxe TOOL component must use dragonloot:incorrect_for_dragon_tool instead of netherite's tag");

        helper.succeed();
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
        double damage = arrows.getFirst().getBaseDamage();
        clearArrows(level, searchBox);
        return damage;
    }

    private static double shootCrossbowAndMeasureBaseDamage(GameTestHelper helper, ServerLevel level,
                                                            Vec3 pos, AABB searchBox, Item crossbowItem) {
        clearArrows(level, searchBox);
        Player shooter = helper.makeMockPlayer(GameType.SURVIVAL);
        shooter.setPos(pos.x, pos.y, pos.z);
        ItemStack crossbow = new ItemStack(crossbowItem);
        crossbow.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(new ItemStack(Items.ARROW)));
        shooter.setItemInHand(InteractionHand.MAIN_HAND, crossbow);

        crossbow.use(level, shooter, InteractionHand.MAIN_HAND);
        List<AbstractArrow> arrows = level.getEntitiesOfClass(AbstractArrow.class, searchBox);
        helper.assertTrue(arrows.size() == 1,
                "Expected 1 arrow from " + BuiltInRegistries.ITEM.getKey(crossbowItem) + ", found " + arrows.size());
        double damage = arrows.getFirst().getBaseDamage();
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
        var instance = cooldowns.cooldowns.get(item);
        return instance == null ? 0 : instance.endTime - cooldowns.tickCount;
    }
}
