package net.dragonloot;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.dragonloot.config.DragonLootConfig;
import net.dragonloot.entity.DragonTridentEntity;
import net.dragonloot.init.ModBlocks;
import net.dragonloot.init.ModEntities;
import net.dragonloot.init.ModItems;
import net.dragonloot.init.ModMenus;
import net.dragonloot.init.ModTags;
import net.dragonloot.item.DragonArmorItem;
import net.dragonloot.item.DragonArmorMaterial;
import net.dragonloot.item.DragonToolMaterial;
import net.dragonloot.menu.DragonAnvilMenu;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipe;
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
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.AnvilRepairEvent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@GameTestHolder(DragonLoot.MOD_ID)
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
                new SmithingCase(Items.BOW, scale, ModItems.DRAGON_BOW.get()),
                new SmithingCase(Items.CROSSBOW, scale, ModItems.DRAGON_CROSSBOW.get()),
                new SmithingCase(Items.TRIDENT, scale, ModItems.DRAGON_TRIDENT.get()),
                new SmithingCase(Items.SHIELD, scale, ModItems.DRAGON_SHIELD.get()),
                new SmithingCase(Items.DIAMOND_HORSE_ARMOR, scale, ModItems.DRAGON_HORSE_ARMOR.get())
        );

        for (SmithingCase testCase : cases) {
            ItemStack baseStack = new ItemStack(testCase.base());
            if (testCase.base() == Items.NETHERITE_SWORD) {
                baseStack.enchant(Enchantments.UNBREAKING, 3);
            }
            SimpleContainer input = new SimpleContainer(new ItemStack(template), baseStack, new ItemStack(testCase.addition()));
            Optional<SmithingRecipe> match = recipes.getRecipeFor(RecipeType.SMITHING, input, level);
            helper.assertTrue(match.isPresent(),
                    "Missing smithing recipe for " + ForgeRegistries.ITEMS.getKey(testCase.expectedResult()));

            ItemStack result = match.get().assemble(input, level.registryAccess());
            helper.assertTrue(result.is(testCase.expectedResult()),
                    "Expected " + ForgeRegistries.ITEMS.getKey(testCase.expectedResult())
                            + " but got " + ForgeRegistries.ITEMS.getKey(result.getItem()));

            if (testCase.base() == Items.NETHERITE_SWORD) {
                helper.assertTrue(result.getEnchantmentLevel(Enchantments.UNBREAKING) == 3,
                        "Smithing upgrade must preserve existing enchantments on dragon_sword");
            }
        }

        // Verify template duplication recipe in 3x3 crafting grid
        CraftingContainer dupInput = new TransientCraftingContainer(new net.minecraft.world.inventory.AbstractContainerMenu(null, -1) {
            @Override
            public ItemStack quickMoveStack(Player p, int idx) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player p) {
                return false;
            }
        }, 3, 3);
        ItemStack chorus = new ItemStack(Items.POPPED_CHORUS_FRUIT);
        dupInput.setItem(0, chorus.copy());
        dupInput.setItem(1, new ItemStack(template));
        dupInput.setItem(2, chorus.copy());
        dupInput.setItem(3, chorus.copy());
        dupInput.setItem(4, new ItemStack(Items.OBSIDIAN));
        dupInput.setItem(5, chorus.copy());
        dupInput.setItem(6, chorus.copy());
        dupInput.setItem(7, chorus.copy());
        dupInput.setItem(8, chorus.copy());

        var dupRecipe = recipes.getRecipeFor(RecipeType.CRAFTING, dupInput, level);
        helper.assertTrue(dupRecipe.isPresent(), "Missing dragon_upgrade_smithing_template duplication recipe");
        ItemStack dupResult = dupRecipe.get().assemble(dupInput, level.registryAccess());
        helper.assertTrue(dupResult.is(template) && dupResult.getCount() == 2,
                "Template duplication should output 2 templates, got " + dupResult);

        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void endCityTreasureLootTableDropsUpgradeTemplate(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        LootTable table = level.getServer().getLootData().getLootTable(BuiltInLootTables.END_CITY_TREASURE);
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
                    "Expected #dragonloot:explosion_resistant tag on " + ForgeRegistries.ITEMS.getKey(item));

            ItemEntity entity = new ItemEntity(level, pos.x, pos.y, pos.z, stack);
            helper.assertFalse(entity.hurt(explosion, 100.0F),
                    "ItemEntity should resist explosion for " + ForgeRegistries.ITEMS.getKey(item));
            helper.assertTrue(entity.isAlive(),
                    "ItemEntity must survive explosion for " + ForgeRegistries.ITEMS.getKey(item));
        }

        // Fire-resistant dragon gear resists lava
        ItemEntity scaleEntity = new ItemEntity(level, pos.x, pos.y, pos.z, new ItemStack(ModItems.DRAGON_SCALE.get()));
        helper.assertFalse(scaleEntity.hurt(lava, 100.0F), "Dragon scale should resist lava damage");

        // Non-tagged vanilla item is still vulnerable to explosions
        ItemStack diamondSword = new ItemStack(Items.DIAMOND_SWORD);
        helper.assertFalse(diamondSword.is(ModTags.EXPLOSION_RESISTANT), "Diamond sword must not be explosion resistant");
        ItemEntity swordEntity = new ItemEntity(level, pos.x, pos.y, pos.z, diamondSword);
        helper.assertTrue(swordEntity.hurt(explosion, 100.0F), "Diamond sword ItemEntity should take explosion damage");

        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE, timeoutTicks = 40)
    public static void enderDragonDropsScalesAtDeathTick150Only(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 2, 2)));

        Player nearbyPlayer = helper.makeMockSurvivalPlayer();
        nearbyPlayer.setPos(center.x, center.y, center.z);
        level.addFreshEntity(nearbyPlayer);

        EnderDragon dragon = EntityType.ENDER_DRAGON.create(level);
        helper.assertTrue(dragon != null, "Failed to create EnderDragon");
        dragon.setPos(center.x, center.y, center.z);
        level.addFreshEntity(dragon);

        // LivingDropsEvent must NOT prematurely drop scales
        List<ItemEntity> capturedDrops = new ArrayList<>();
        ForgeHooks.onLivingDrops(dragon, level.damageSources().genericKill(), capturedDrops, 0, true);
        helper.assertTrue(capturedDrops.isEmpty(),
                "LivingDropsEvent must not spawn dragon scales prematurely, got " + capturedDrops.size());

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
        Player combatPlayer = helper.makeMockSurvivalPlayer();
        ItemStack winged = new ItemStack(ModItems.UPGRADED_DRAGON_CHESTPLATE.get());
        winged.setDamageValue(winged.getMaxDamage() - 1);
        combatPlayer.setItemSlot(EquipmentSlot.CHEST, winged);

        winged.hurtAndBreak(1, combatPlayer, p -> p.broadcastBreakEvent(EquipmentSlot.CHEST));

        ItemStack recovered = combatPlayer.getItemBySlot(EquipmentSlot.CHEST);
        helper.assertTrue(recovered.is(Items.ELYTRA),
                "Breaking upgraded_dragon_chestplate must replace chest slot with elytra, got " + recovered);
        helper.assertTrue(recovered.getDamageValue() == recovered.getMaxDamage(),
                "Recovered elytra must be at broken durability (" + recovered.getMaxDamage() + "), got " + recovered.getDamageValue());

        Player flightPlayer = helper.makeMockSurvivalPlayer();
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

        BlockState placed = level.getBlockState(absPos);
        helper.assertTrue(AnvilBlock.damage(placed) == placed, "AnvilBlock.damage must keep dragon_anvil intact");

        Player player = helper.makeMockSurvivalPlayer();
        DragonAnvilMenu menu = new DragonAnvilMenu(0, player.getInventory(), ContainerLevelAccess.create(level, absPos));

        ItemStack sword = new ItemStack(ModItems.DRAGON_SWORD.get());
        sword.setRepairCost(40);
        ItemStack book = EnchantedBookItem.createForEnchantment(new EnchantmentInstance(Enchantments.SHARPNESS, 5));

        menu.getSlot(0).set(sword);
        menu.getSlot(1).set(book);
        menu.createResult();

        ItemStack output = menu.getSlot(2).getItem();
        helper.assertFalse(output.isEmpty(), "DragonAnvilMenu must produce output even when original cost >= 40");
        helper.assertTrue(output.getEnchantmentLevel(Enchantments.SHARPNESS) == 5, "Output sword must have Sharpness V");
        helper.assertTrue(menu.getCost() == DragonLootConfig.dragonAnvilMaxCost(),
                "Expected capped cost " + DragonLootConfig.dragonAnvilMaxCost() + ", got " + menu.getCost());

        player.experienceLevel = menu.getCost() - 1;
        helper.assertFalse(menu.getSlot(2).mayPickup(player), "Player with insufficient levels must not pick up output");
        player.experienceLevel = menu.getCost();
        helper.assertTrue(menu.getSlot(2).mayPickup(player), "Player with exact capped levels must be able to pick up output");

        player.containerMenu = menu;
        AnvilRepairEvent repairEvent = new AnvilRepairEvent(player, sword, book, output);
        MinecraftForge.EVENT_BUS.post(repairEvent);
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
    public static void dragonTridentThrownDamageAndLiquidRiptide(GameTestHelper helper) throws Exception {
        ServerLevel level = helper.getLevel();
        Vec3 center = Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 1, 2)));

        Cow target = helper.spawn(EntityType.COW, new BlockPos(2, 1, 2));
        float initialHp = target.getHealth();
        Player thrower = helper.makeMockSurvivalPlayer();
        thrower.setPos(center.x, center.y, center.z - 2.0D);

        ItemStack tridentStack = new ItemStack(ModItems.DRAGON_TRIDENT.get());
        DragonTridentEntity trident = new DragonTridentEntity(level, thrower, tridentStack);
        trident.setPos(center.x, center.y + 1.0D, center.z);
        level.addFreshEntity(trident);

        Method onHitEntity = DragonTridentEntity.class.getDeclaredMethod("onHitEntity", EntityHitResult.class);
        onHitEntity.setAccessible(true);
        onHitEntity.invoke(trident, new EntityHitResult(target));

        double expectedDamage = 8.0D + DragonLootConfig.itemBaseDamage() / 5.0D;
        float damageDealt = initialHp - target.getHealth();
        helper.assertTrue(Math.abs(damageDealt - expectedDamage) < 0.01D,
                "Expected thrown Dragon Trident to deal " + expectedDamage + " damage, dealt " + damageDealt);

        // Riptide usability: fails on dry land, succeeds in water and lava
        ItemStack riptideTrident = new ItemStack(ModItems.DRAGON_TRIDENT.get());
        riptideTrident.enchant(Enchantments.RIPTIDE, 3);

        Player swimmer = helper.makeMockSurvivalPlayer();
        swimmer.setItemInHand(InteractionHand.MAIN_HAND, riptideTrident);
        BlockPos fluidPos = new BlockPos(1, 1, 1);
        Vec3 fluidCenter = Vec3.atBottomCenterOf(helper.absolutePos(fluidPos));
        swimmer.setPos(fluidCenter.x, fluidCenter.y, fluidCenter.z);

        helper.setBlock(fluidPos, Blocks.AIR);
        swimmer.baseTick();
        InteractionResult dryResult = riptideTrident.use(level, swimmer, InteractionHand.MAIN_HAND).getResult();
        helper.assertTrue(dryResult == InteractionResult.FAIL,
                "Riptide Dragon Trident must fail on dry land, got " + dryResult);

        helper.setBlock(fluidPos, Blocks.WATER);
        swimmer.baseTick();
        InteractionResult waterResult = riptideTrident.use(level, swimmer, InteractionHand.MAIN_HAND).getResult();
        swimmer.stopUsingItem();
        helper.assertTrue(waterResult == InteractionResult.CONSUME,
                "Riptide Dragon Trident must succeed in water, got " + waterResult);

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
    public static void dragonSwordReachAndShieldAxeCooldowns(GameTestHelper helper) throws Exception {
        Player reachPlayer = helper.makeMockSurvivalPlayer();
        double baseReach = reachPlayer.getAttributeValue(ForgeMod.ENTITY_REACH.get());
        reachPlayer.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.DRAGON_SWORD.get()));
        reachPlayer.tick();
        double swordReach = reachPlayer.getAttributeValue(ForgeMod.ENTITY_REACH.get());
        helper.assertTrue(Math.abs((swordReach - baseReach) - DragonLootConfig.dragonSwordEntityReachBonus()) < 1e-6D,
                "Dragon Sword must add " + DragonLootConfig.dragonSwordEntityReachBonus() + " reach");
        reachPlayer.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        reachPlayer.tick();
        helper.assertTrue(Math.abs(reachPlayer.getAttributeValue(ForgeMod.ENTITY_REACH.get()) - baseReach) < 1e-6D,
                "Unequipping Dragon Sword must restore reach");

        Method blockUsingShield = Player.class.getDeclaredMethod("blockUsingShield", LivingEntity.class);
        blockUsingShield.setAccessible(true);

        Husk dragonAxeAttacker = helper.spawn(EntityType.HUSK, new BlockPos(1, 1, 1));
        dragonAxeAttacker.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.DRAGON_AXE.get()));

        // 1. Dragon Axe disabling vanilla Shield -> 100 + 20 = 120 ticks
        Player vanillaShieldDefender = helper.makeMockSurvivalPlayer();
        vanillaShieldDefender.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        vanillaShieldDefender.startUsingItem(InteractionHand.MAIN_HAND);
        blockUsingShield.invoke(vanillaShieldDefender, dragonAxeAttacker);
        MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, vanillaShieldDefender));
        int vanillaCooldown = remainingCooldown(vanillaShieldDefender, Items.SHIELD);
        int expectedVanilla = 100 + DragonLootConfig.dragonAxeShieldDisableBonusTicks();
        helper.assertTrue(vanillaCooldown == expectedVanilla,
                "Dragon Axe should disable vanilla shield for " + expectedVanilla + " ticks, got " + vanillaCooldown);

        // 2. Vanilla Axe disabling Dragon Shield -> 40 ticks (no double-shrink)
        Husk diamondAxeAttacker = helper.spawn(EntityType.HUSK, new BlockPos(3, 1, 1));
        diamondAxeAttacker.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_AXE));
        Player dragonShieldDefender = helper.makeMockSurvivalPlayer();
        dragonShieldDefender.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DRAGON_SHIELD.get()));
        dragonShieldDefender.startUsingItem(InteractionHand.MAIN_HAND);
        blockUsingShield.invoke(dragonShieldDefender, diamondAxeAttacker);
        MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, dragonShieldDefender));
        helper.assertTrue(remainingCooldown(dragonShieldDefender, ModItems.DRAGON_SHIELD.get()) == 40,
                "Dragon Shield disable cooldown must be scaled to 40 ticks");
        MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, dragonShieldDefender));
        helper.assertTrue(remainingCooldown(dragonShieldDefender, ModItems.DRAGON_SHIELD.get()) == 40,
                "Dragon Shield cooldown must not shrink more than once");

        // 3. Combined: Dragon Axe vs Dragon Shield -> 120 * 0.4 = 48 ticks
        Player combinedDefender = helper.makeMockSurvivalPlayer();
        combinedDefender.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DRAGON_SHIELD.get()));
        combinedDefender.startUsingItem(InteractionHand.MAIN_HAND);
        blockUsingShield.invoke(combinedDefender, dragonAxeAttacker);
        MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, combinedDefender));
        int combinedCooldown = remainingCooldown(combinedDefender, ModItems.DRAGON_SHIELD.get());
        helper.assertTrue(combinedCooldown == 48,
                "Dragon Axe vs Dragon Shield final cooldown should be 48 ticks, got " + combinedCooldown);

        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void dragonAdvancementsUnlockRecipesAndRegistryStatsValid(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var advManager = level.getServer().getAdvancements();
        var recipeManager = level.getRecipeManager();

        Advancement dragonRecipesAdv = advManager.getAdvancement(DragonLoot.id("dragon_recipes"));
        Advancement templateRecipeAdv = advManager.getAdvancement(DragonLoot.id("recipes/misc/dragon_upgrade_smithing_template"));
        Advancement dragonArmorAdv = advManager.getAdvancement(DragonLoot.id("dragon_armor"));

        helper.assertTrue(dragonRecipesAdv != null, "Missing dragonloot:dragon_recipes advancement");
        helper.assertTrue(templateRecipeAdv != null, "Missing dragonloot:recipes/misc/dragon_upgrade_smithing_template advancement");
        helper.assertTrue(dragonArmorAdv != null, "Missing dragonloot:dragon_armor advancement");

        ResourceLocation[] unlockedList = dragonRecipesAdv.getRewards().getRecipes();
        helper.assertTrue(unlockedList.length == 16,
                "dragon_recipes should unlock all 16 smithing recipes, got " + unlockedList.length);
        for (ResourceLocation recipeId : unlockedList) {
            helper.assertTrue(recipeManager.byKey(recipeId).isPresent(),
                    "dragon_recipes reward references missing live recipe: " + recipeId);
        }

        ServerPlayer player = makeSurvivalServerPlayer(helper);
        ItemStack scale = new ItemStack(ModItems.DRAGON_SCALE.get());
        player.getInventory().add(scale.copy());
        CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), scale);
        helper.assertTrue(player.getAdvancements().getOrStartProgress(dragonRecipesAdv).isDone(),
                "Obtaining dragon_scale must complete dragonloot:dragon_recipes");
        helper.assertTrue(player.getRecipeBook().contains(DragonLoot.id("dragon_bow")),
                "Recipe book must unlock dragon_bow");
        helper.assertTrue(player.getRecipeBook().contains(DragonLoot.id("upgraded_dragon_chestplate")),
                "Recipe book must unlock upgraded_dragon_chestplate");

        ItemStack template = new ItemStack(ModItems.DRAGON_UPGRADE_SMITHING_TEMPLATE.get());
        player.getInventory().add(template.copy());
        CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), template);
        helper.assertTrue(player.getAdvancements().getOrStartProgress(templateRecipeAdv).isDone(),
                "Obtaining upgrade template must complete template recipe advancement");
        helper.assertTrue(player.getRecipeBook().contains(DragonLoot.id("dragon_upgrade_smithing_template")),
                "Recipe book must unlock dragon_upgrade_smithing_template");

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

        // Verify core registry stats & mining level > Netherite
        helper.assertTrue(ModBlocks.DRAGON_ANVIL.isPresent(), "DRAGON_ANVIL block must be registered");
        helper.assertTrue(ModEntities.DRAGON_TRIDENT.isPresent(), "DRAGON_TRIDENT entity must be registered");
        helper.assertTrue(ModMenus.DRAGON_ANVIL.isPresent(), "DRAGON_ANVIL menu must be registered");
        helper.assertTrue(DragonToolMaterial.INSTANCE.getLevel() == 5, "Dragon tool mining level must be 5");
        helper.assertTrue(DragonToolMaterial.INSTANCE.getUses() == 67 * 37, "Dragon tool durability mismatch");
        helper.assertTrue(DragonArmorMaterial.INSTANCE.getDefenseForType(ArmorItem.Type.HELMET) == 7, "Helmet defense mismatch");
        helper.assertTrue(DragonArmorMaterial.INSTANCE.getDefenseForType(ArmorItem.Type.CHESTPLATE) == 10, "Chestplate defense mismatch");
        helper.assertTrue(DragonArmorMaterial.INSTANCE.getDefenseForType(ArmorItem.Type.LEGGINGS) == 9, "Leggings defense mismatch");
        helper.assertTrue(DragonArmorMaterial.INSTANCE.getDefenseForType(ArmorItem.Type.BOOTS) == 7, "Boots defense mismatch");
        helper.assertTrue(ModItems.DRAGON_SCALE.get().isFireResistant(), "Dragon scale must be fire resistant");
        helper.assertTrue(ModItems.DRAGON_SWORD.get().isFireResistant(), "Dragon sword must be fire resistant");

        helper.succeed();
    }

    private static ServerPlayer makeSurvivalServerPlayer(GameTestHelper helper) {
        ServerPlayer player = new ServerPlayer(
                helper.getLevel().getServer(),
                helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "dragonloot-test-player")
        );
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        helper.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player);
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
        Player shooter = helper.makeMockSurvivalPlayer();
        shooter.setPos(pos.x, pos.y, pos.z);
        ItemStack bow = new ItemStack(bowItem);
        shooter.setItemInHand(InteractionHand.MAIN_HAND, bow);
        shooter.getInventory().add(new ItemStack(Items.ARROW, 2));

        bow.releaseUsing(level, shooter, bow.getUseDuration() - 20);
        List<AbstractArrow> arrows = level.getEntitiesOfClass(AbstractArrow.class, searchBox);
        helper.assertTrue(arrows.size() == 1,
                "Expected 1 arrow from " + ForgeRegistries.ITEMS.getKey(bowItem) + ", found " + arrows.size());
        double damage = arrows.get(0).getBaseDamage();
        clearArrows(level, searchBox);
        return damage;
    }

    private static double shootCrossbowAndMeasureBaseDamage(GameTestHelper helper, ServerLevel level,
                                                            Vec3 pos, AABB searchBox, Item crossbowItem) {
        clearArrows(level, searchBox);
        Player shooter = helper.makeMockSurvivalPlayer();
        shooter.setPos(pos.x, pos.y, pos.z);
        ItemStack crossbow = new ItemStack(crossbowItem);
        CrossbowItem.setCharged(crossbow, true);
        net.minecraft.nbt.ListTag projectiles = new net.minecraft.nbt.ListTag();
        projectiles.add(new ItemStack(Items.ARROW).save(new net.minecraft.nbt.CompoundTag()));
        crossbow.getOrCreateTag().put("ChargedProjectiles", projectiles);
        shooter.setItemInHand(InteractionHand.MAIN_HAND, crossbow);

        crossbow.use(level, shooter, InteractionHand.MAIN_HAND);
        List<AbstractArrow> arrows = level.getEntitiesOfClass(AbstractArrow.class, searchBox);
        helper.assertTrue(arrows.size() == 1,
                "Expected 1 arrow from " + ForgeRegistries.ITEMS.getKey(crossbowItem) + ", found " + arrows.size());
        double damage = arrows.get(0).getBaseDamage();
        clearArrows(level, searchBox);
        return damage;
    }

    private static void clearArrows(ServerLevel level, AABB box) {
        for (AbstractArrow arrow : level.getEntitiesOfClass(AbstractArrow.class, box)) {
            arrow.discard();
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static int remainingCooldown(Player player, Item item) {
        ItemCooldowns cooldowns = player.getCooldowns();
        Map<Item, ?> entries = ObfuscationReflectionHelper.getPrivateValue(ItemCooldowns.class, cooldowns, "f_41515_");
        int tickCount = ObfuscationReflectionHelper.getPrivateValue(ItemCooldowns.class, cooldowns, "f_41516_");
        Object instance = entries.get(item);
        if (instance == null) {
            return 0;
        }
        int endTime = (Integer) ObfuscationReflectionHelper.getPrivateValue((Class) instance.getClass(), instance, "f_41534_");
        return endTime - tickCount;
    }
}
