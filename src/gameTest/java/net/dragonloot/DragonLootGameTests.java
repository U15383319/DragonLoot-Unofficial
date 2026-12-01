package net.dragonloot;

import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import net.dragonloot.config.DragonLootConfig;
import net.dragonloot.entity.DragonTridentEntity;
import net.dragonloot.init.ModAttributes;
import net.dragonloot.init.ModBlocks;
import net.dragonloot.init.ModEntities;
import net.dragonloot.init.ModItems;
import net.dragonloot.init.ModTags;
import net.dragonloot.item.DragonArmorItem;
import net.dragonloot.item.DragonArmorMaterial;
import net.dragonloot.item.DragonSwordReach;
import net.dragonloot.item.DragonToolMaterial;
import net.dragonloot.menu.DragonAnvilMenu;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.advancements.criterion.InventoryChangeTrigger;
import net.minecraft.block.AnvilBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.monster.HuskEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.entity.projectile.AbstractArrowEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.container.SmithingTableContainer;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.EnchantedBookItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.crafting.IRecipeSerializer;
import net.minecraft.item.crafting.IRecipeType;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.PacketDirection;
import net.minecraft.network.play.ServerPlayNetHandler;
import net.minecraft.server.management.PlayerInteractionManager;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.CooldownTracker;
import net.minecraft.util.DamageSource;
import net.minecraft.util.Direction;
import net.minecraft.util.Hand;
import net.minecraft.util.IWorldPosCallable;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.EntityRayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.Explosion;
import net.minecraft.world.GameType;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.AnvilRepairEvent;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class DragonLootGameTests {
    public static void runAll(ServerWorld world) {
        TestTrackerHolder helper = new TestTrackerHolder(world);
        advancementsRequireTheirItems(helper);
        upgradeRecipesAndNetwork(helper);
        smithingConsumesInputsAndPreservesEnchantments(helper);
        vanillaSmithingStillWorks(helper);
        swordReachFollowsMainHand(helper);
        shieldCooldownUsesConfiguredMultiplier(helper);
        tridentThrownDamageIncludesDragonBonus(helper);
        endCityLootHasNoDragonUpgradePool(helper);
        explosionResistantTagProtectsTaggedItemsOnly(helper);
        enderDragonDropsScalesAtDeathTick150Only(helper);
        wingedDragonChestplateBreaksIntoDamagedElytra(helper);
        dragonAnvilCapsCostAndNeverBreaks(helper);
        dragonBowAndCrossbowBoostArrowDamage(helper);
        dragonAxeExtendsShieldDisableAndCombinesWithDragonShield(helper);
        dragonRecipeBookUnlocksAndRegistryStatsValid(helper);
        org.apache.logging.log4j.LogManager.getLogger().info("PORT_BEHAVIOR_VERIFICATION_PASSED: {} tests", helper.passed);
    }

    private static void advancementsRequireTheirItems(TestTrackerHolder helper) {
        PlayerEntity player = helper.makeMockPlayer();
        var advancements = helper.getLevel().getServer().getAdvancements();
        var armor = (InventoryChangeTrigger.Instance) advancements.getAdvancement(DragonLoot.id("dragon_armor"))
                .getCriteria().get("dragon_armor").getTrigger();
        var recipes = (InventoryChangeTrigger.Instance) advancements.getAdvancement(DragonLoot.id("dragon_recipes"))
                .getCriteria().get("dragon_recipes").getTrigger();
        int slots = player.inventory.getContainerSize();
        ItemStack dirt = new ItemStack(Items.DIRT);
        player.inventory.setItem(0, dirt);
        check(helper, !armor.matches(player.inventory, dirt, 0, slots - 1, 1), "Dirt must not grant the dragon armor advancement");
        check(helper, !recipes.matches(player.inventory, dirt, 0, slots - 1, 1), "Dirt must not unlock dragon recipes");

        player.inventory.setItem(0, new ItemStack(ModItems.DRAGON_HELMET.get()));
        player.inventory.setItem(1, new ItemStack(ModItems.DRAGON_CHESTPLATE.get()));
        ItemStack leggings = new ItemStack(ModItems.DRAGON_LEGGINGS.get());
        player.inventory.setItem(2, leggings);
        check(helper, !armor.matches(player.inventory, leggings, 0, slots - 3, 3), "Three armor pieces must not complete the advancement");
        ItemStack boots = new ItemStack(ModItems.DRAGON_BOOTS.get());
        player.inventory.setItem(3, boots);
        check(helper, armor.matches(player.inventory, boots, 0, slots - 4, 4), "All four dragon armor pieces must complete the advancement");

        ItemStack scale = new ItemStack(ModItems.DRAGON_SCALE.get());
        player.inventory.setItem(4, scale);
        check(helper, recipes.matches(player.inventory, scale, 0, slots - 5, 5), "A dragon scale must unlock dragon recipes");
        helper.succeed();
    }

    public static void upgradeRecipesAndNetwork(TestTrackerHolder helper) {
        var recipes = helper.getLevel().getRecipeManager().getAllRecipesFor(IRecipeType.SMITHING).stream()
                .filter(recipe -> recipe.getId().getNamespace().equals(DragonLoot.MOD_ID))
                .collect(java.util.stream.Collectors.toList());
        check(helper, recipes.size() == 16, "All 16 dragon upgrades must load as vanilla smithing recipes");
        PlayerEntity player = helper.makeMockPlayer();
        SmithingTableContainer menu = new SmithingTableContainer(0, player.inventory);
        var serializer = IRecipeSerializer.SMITHING;
        for (var recipe : recipes) {
            PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
            try {
                serializer.toNetwork(buffer, recipe);
                ItemStack base = Ingredient.fromNetwork(buffer).getItems()[0].copy();
                ItemStack addition = Ingredient.fromNetwork(buffer).getItems()[0].copy();
                base.setHoverName(new StringTextComponent("Port verification"));
                var input = new Inventory(base, addition);
                check(helper, recipe.matches(input, helper.getLevel()), "Upgrade recipe must match: " + recipe.getId());
                menu.getSlot(0).set(base);
                menu.getSlot(1).set(addition);
                ItemStack output = menu.getSlot(2).getItem();
                check(helper, output.getItem() == recipe.getResultItem().getItem() && output.hasCustomHoverName(),
                        "The vanilla smithing menu must show the expected result and preserve item data: " + recipe.getId());
                buffer.readerIndex(0);
                var received = serializer.fromNetwork(recipe.getId(), buffer);
                check(helper, received.matches(input, helper.getLevel())
                        && ItemStack.matches(received.assemble(input), output), "Recipe must sync to clients");
            } finally {
                buffer.release();
            }
        }
        helper.succeed();
    }

    public static void smithingConsumesInputsAndPreservesEnchantments(TestTrackerHolder helper) {
        PlayerEntity player = helper.makeMockPlayer();
        SmithingTableContainer menu = new SmithingTableContainer(0, player.inventory);
        ItemStack base = new ItemStack(Items.NETHERITE_SWORD);
        base.enchant(Enchantments.SHARPNESS, 4);
        menu.getSlot(0).set(base);
        check(helper, menu.getSlot(2).getItem().isEmpty(), "Dragon smithing must require an upgrade material");
        menu.getSlot(1).set(new ItemStack(ModItems.DRAGON_SCALE.get(), 2));
        check(helper, menu.getSlot(2).getItem().getItem() == ModItems.DRAGON_SWORD.get(), "Smithing must produce the dragon sword");
        ItemStack taken = menu.quickMoveStack(player, 2);
        check(helper, taken.getItem() == ModItems.DRAGON_SWORD.get() && taken.isEnchanted(), "Shift-click must preserve enchantments");
        check(helper, menu.getSlot(0).getItem().isEmpty() && menu.getSlot(1).getItem().getCount() == 1,
                "Smithing must consume one base item and one dragon scale");
        check(helper, menu.getSlot(2).getItem().isEmpty(), "Taking output must not duplicate it");
        helper.succeed();
    }

    public static void vanillaSmithingStillWorks(TestTrackerHolder helper) {
        PlayerEntity player = helper.makeMockPlayer();
        SmithingTableContainer menu = new SmithingTableContainer(0, player.inventory);
        menu.getSlot(0).set(new ItemStack(Items.DIAMOND_SWORD));
        menu.getSlot(1).set(new ItemStack(Items.NETHERITE_INGOT));
        check(helper, menu.getSlot(2).getItem().getItem() == Items.NETHERITE_SWORD, "Original two-input netherite recipe must work");
        check(helper, menu.quickMoveStack(player, 2).getItem() == Items.NETHERITE_SWORD, "Vanilla output must be collectible");
        check(helper, menu.getSlot(0).getItem().isEmpty() && menu.getSlot(1).getItem().isEmpty(), "Vanilla inputs must be consumed");
        helper.succeed();
    }

    public static void swordReachFollowsMainHand(TestTrackerHolder helper) {
        ForgeConfigSpec.DoubleValue config = DragonLootConfig.SPEC.getValues().get("dragon_sword_entity_reach_bonus");
        double original = config.get();
        config.set(1.25D);
        try {
            verifySwordReach(helper);
        } finally {
            config.set(original);
        }
        helper.succeed();
    }

    private static void verifySwordReach(TestTrackerHolder helper) {
        PlayerEntity player = helper.makeMockPlayer();
        double baseline = player.getAttributeValue(ModAttributes.ATTACK_RANGE_BONUS.get());
        double blockReach = player.getAttributeValue(ForgeMod.REACH_DISTANCE.get());
        player.setItemSlot(EquipmentSlotType.MAINHAND, new ItemStack(ModItems.DRAGON_SWORD.get()));
        player.tick();
        check(helper, Math.abs(player.getAttributeValue(ModAttributes.ATTACK_RANGE_BONUS.get())
                - baseline - DragonLootConfig.dragonSwordEntityReachBonus()) < 0.0001D, "Holding dragon sword must add configured reach");
        player.setItemSlot(EquipmentSlotType.MAINHAND, ItemStack.EMPTY);
        player.tick();
        check(helper, player.getAttributeValue(ModAttributes.ATTACK_RANGE_BONUS.get()) == baseline, "Unequipping sword must restore reach");
        player.setItemSlot(EquipmentSlotType.OFFHAND, new ItemStack(ModItems.DRAGON_SWORD.get()));
        player.tick();
        check(helper, player.getAttributeValue(ModAttributes.ATTACK_RANGE_BONUS.get()) == baseline, "Offhand sword must not add reach");
        check(helper, player.getAttributeValue(ForgeMod.REACH_DISTANCE.get()) == blockReach, "Sword must not increase block reach");
        verifyReachTargeting(helper, player);
    }

    public static void shieldCooldownUsesConfiguredMultiplier(TestTrackerHolder helper) {
        ForgeConfigSpec.DoubleValue config = DragonLootConfig.SPEC.getValues().get("dragon_shield_disable_cooldown_multiplier");
        double original = config.get();
        config.set(0.25D);
        try {
            verifyShieldCooldown(helper);
        } finally {
            config.set(original);
        }
        helper.succeed();
    }

    private static void verifyShieldCooldown(TestTrackerHolder helper) {
        PlayerEntity player = helper.makeMockPlayer();
        player.getCooldowns().addCooldown(ModItems.DRAGON_SHIELD.get(), 200);
        MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
        int expectedTicks = Math.max(1, (int) Math.ceil(200 * DragonLootConfig.dragonShieldDisableCooldownMultiplier()));
        for (int i = 0; i < expectedTicks - 1; i++) {
            player.getCooldowns().tick();
        }
        check(helper, player.getCooldowns().isOnCooldown(ModItems.DRAGON_SHIELD.get()), "Cooldown must last the configured duration");
        player.getCooldowns().tick();
        check(helper, !player.getCooldowns().isOnCooldown(ModItems.DRAGON_SHIELD.get()), "Reduced cooldown must expire on time");
    }

    public static void tridentThrownDamageIncludesDragonBonus(TestTrackerHolder helper) {
        LivingEntity target = helper.spawn(EntityType.COW, new BlockPos(2, 2, 2));
        float before = target.getHealth();
        TestTrident trident = new TestTrident(helper.getLevel(), helper.makeMockPlayer());
        trident.hit(target);
        double expected = 8.0D + DragonLootConfig.itemBaseDamage() / 5.0D;
        check(helper, Math.abs(before - target.getHealth() - expected) < 0.0001D, "Thrown trident must apply dragon damage bonus");

        ItemStack riptideTrident = new ItemStack(ModItems.DRAGON_TRIDENT.get());
        riptideTrident.enchant(Enchantments.RIPTIDE, 3);
        PlayerEntity swimmer = helper.makeMockPlayer();
        swimmer.setItemInHand(Hand.MAIN_HAND, riptideTrident);
        BlockPos fluidPos = new BlockPos(6, 100, 6);
        swimmer.setPos(fluidPos.getX() + 0.5D, fluidPos.getY(), fluidPos.getZ() + 0.5D);

        helper.getLevel().setBlock(fluidPos, Blocks.AIR.defaultBlockState(), 3);
        swimmer.baseTick();
        check(helper, riptideTrident.use(helper.getLevel(), swimmer, Hand.MAIN_HAND).getResult() == ActionResultType.FAIL,
                "Riptide trident must fail on dry land");
        helper.getLevel().setBlock(fluidPos, Blocks.WATER.defaultBlockState(), 3);
        swimmer.baseTick();
        check(helper, riptideTrident.use(helper.getLevel(), swimmer, Hand.MAIN_HAND).getResult() == ActionResultType.CONSUME,
                "Riptide trident must succeed in water");
        swimmer.stopUsingItem();
        helper.getLevel().setBlock(fluidPos, Blocks.LAVA.defaultBlockState(), 3);
        swimmer.baseTick();
        check(helper, riptideTrident.use(helper.getLevel(), swimmer, Hand.MAIN_HAND).getResult() == ActionResultType.CONSUME,
                "Riptide trident must succeed in lava");
        swimmer.stopUsingItem();
        helper.getLevel().setBlock(fluidPos, Blocks.AIR.defaultBlockState(), 3);
        helper.succeed();
    }

    public static void endCityLootHasNoDragonUpgradePool(TestTrackerHolder helper) {
        var loot = helper.getLevel().getServer().getLootTables().get(new ResourceLocation("minecraft", "chests/end_city_treasure"));
        check(helper, loot.getPool("dragonloot_dragon_upgrade_template") == null, "End City loot must use its vanilla pools");
        helper.succeed();
    }

    public static void explosionResistantTagProtectsTaggedItemsOnly(TestTrackerHolder helper) {
        ServerWorld level = helper.getLevel();
        DamageSource explosion = DamageSource.explosion((Explosion) null);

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
            check(helper, item.is(ModTags.EXPLOSION_RESISTANT),
                    "Expected #dragonloot:explosion_resistant tag on " + ForgeRegistries.ITEMS.getKey(item));
            ItemEntity entity = new ItemEntity(level, 0.5D, 100.0D, 0.5D, stack);
            check(helper, !entity.hurt(explosion, 100.0F) && entity.isAlive(),
                    "ItemEntity should resist explosion for " + ForgeRegistries.ITEMS.getKey(item));
        }

        ItemEntity scaleEntity = new ItemEntity(level, 0.5D, 100.0D, 0.5D, new ItemStack(ModItems.DRAGON_SCALE.get()));
        scaleEntity.hurt(DamageSource.LAVA, 100.0F);
        check(helper, scaleEntity.isAlive(), "Dragon scale must survive lava damage");

        check(helper, !Items.DIAMOND_SWORD.is(ModTags.EXPLOSION_RESISTANT), "Diamond sword must not be explosion resistant");
        ItemEntity swordEntity = new ItemEntity(level, 0.5D, 100.0D, 0.5D, new ItemStack(Items.DIAMOND_SWORD));
        swordEntity.hurt(explosion, 100.0F);
        check(helper, !swordEntity.isAlive(), "Diamond sword ItemEntity should be destroyed by explosion damage");
        helper.succeed();
    }

    public static void enderDragonDropsScalesAtDeathTick150Only(TestTrackerHolder helper) {
        ServerWorld level = helper.getLevel();
        Vector3d center = new Vector3d(20.5D, 110.0D, 20.5D);
        AxisAlignedBB searchArea = new AxisAlignedBB(center, center).inflate(16.0D);
        for (ItemEntity existing : level.getEntitiesOfClass(ItemEntity.class, searchArea)) {
            existing.remove();
        }

        EnderDragonEntity dragon = EntityType.ENDER_DRAGON.create(level);
        check(helper, dragon != null, "Failed to create EnderDragonEntity");
        dragon.setPos(center.x, center.y, center.z);
        level.addFreshEntity(dragon);

        List<ItemEntity> capturedDrops = new ArrayList<>();
        ForgeHooks.onLivingDrops(dragon, DamageSource.OUT_OF_WORLD, capturedDrops, 0, true);
        check(helper, capturedDrops.isEmpty(),
                "LivingDropsEvent must not spawn dragon scales prematurely, got " + capturedDrops.size());

        dragon.setHealth(0.0F);
        dragon.dragonDeathTime = 149;
        MinecraftForge.EVENT_BUS.post(new LivingEvent.LivingUpdateEvent(dragon));
        check(helper, countDragonScales(level, searchArea) == 0,
                "Dragon must not drop scales before tick 150");

        dragon.dragonDeathTime = 150;
        MinecraftForge.EVENT_BUS.post(new LivingEvent.LivingUpdateEvent(dragon));
        long countAt150 = countDragonScales(level, searchArea);
        int minExpected = DragonLootConfig.scaleMinimumDropAmount();
        int maxExpected = minExpected + DragonLootConfig.additionalScalesPerPlayer() * 4;
        check(helper, countAt150 >= minExpected && countAt150 <= maxExpected,
                "Expected between " + minExpected + " and " + maxExpected + " scales at tick 150, got " + countAt150);

        dragon.dragonDeathTime = 151;
        MinecraftForge.EVENT_BUS.post(new LivingEvent.LivingUpdateEvent(dragon));
        check(helper, countDragonScales(level, searchArea) == countAt150,
                "Dragon scales must drop only once at tick 150");

        dragon.remove();
        for (ItemEntity dropped : level.getEntitiesOfClass(ItemEntity.class, searchArea)) {
            dropped.remove();
        }
        helper.succeed();
    }

    public static void wingedDragonChestplateBreaksIntoDamagedElytra(TestTrackerHolder helper) {
        PlayerEntity combatPlayer = helper.makeMockPlayer();
        ItemStack winged = new ItemStack(ModItems.UPGRADED_DRAGON_CHESTPLATE.get());
        winged.setDamageValue(winged.getMaxDamage() - 1);
        combatPlayer.setItemSlot(EquipmentSlotType.CHEST, winged);

        winged.hurtAndBreak(1, combatPlayer, p -> p.broadcastBreakEvent(EquipmentSlotType.CHEST));
        ItemStack recovered = combatPlayer.getItemBySlot(EquipmentSlotType.CHEST);
        check(helper, recovered.getItem() == Items.ELYTRA && recovered.getDamageValue() == recovered.getMaxDamage(),
                "Breaking upgraded_dragon_chestplate must recover broken elytra");

        PlayerEntity flightPlayer = helper.makeMockPlayer();
        ItemStack wingedFlight = new ItemStack(ModItems.UPGRADED_DRAGON_CHESTPLATE.get());
        wingedFlight.setDamageValue(wingedFlight.getMaxDamage() - 1);
        flightPlayer.setItemSlot(EquipmentSlotType.CHEST, wingedFlight);
        DragonArmorItem armorItem = (DragonArmorItem) ModItems.UPGRADED_DRAGON_CHESTPLATE.get();
        check(helper, armorItem.elytraFlightTick(wingedFlight, flightPlayer, 20), "elytraFlightTick must return true");
        ItemStack flightRecovered = flightPlayer.getItemBySlot(EquipmentSlotType.CHEST);
        check(helper, flightRecovered.getItem() == Items.ELYTRA && flightRecovered.getDamageValue() == flightRecovered.getMaxDamage(),
                "elytraFlightTick at low durability must recover broken elytra");
        helper.succeed();
    }

    public static void dragonAnvilCapsCostAndNeverBreaks(TestTrackerHolder helper) {
        ServerWorld level = helper.getLevel();
        BlockPos pos = new BlockPos(4, 100, 4);
        level.setBlock(pos, ModBlocks.DRAGON_ANVIL.get().defaultBlockState().setValue(AnvilBlock.FACING, Direction.NORTH), 3);

        BlockState placed = level.getBlockState(pos);
        check(helper, AnvilBlock.damage(placed) == placed, "AnvilBlock.damage must keep dragon_anvil intact");

        PlayerEntity player = helper.makeMockPlayer();
        DragonAnvilMenu menu = new DragonAnvilMenu(0, player.inventory, IWorldPosCallable.create(level, pos));
        ItemStack sword = new ItemStack(ModItems.DRAGON_SWORD.get());
        sword.setRepairCost(30);
        ItemStack book = EnchantedBookItem.createForEnchantment(new EnchantmentData(Enchantments.SHARPNESS, 5));
        menu.getSlot(0).set(sword);
        menu.getSlot(1).set(book);
        menu.createResult();

        ItemStack output = menu.getSlot(2).getItem();
        check(helper, !output.isEmpty() && menu.getDragonAnvilCost() == 30, "DragonAnvilMenu must cap cost at 30");

        player.containerMenu = menu;
        AnvilRepairEvent repairEvent = new AnvilRepairEvent(player, output, sword, book);
        MinecraftForge.EVENT_BUS.post(repairEvent);
        check(helper, repairEvent.getBreakChance() == 0.0F, "DragonAnvilMenu repair event must set breakChance to 0.0F");
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        helper.succeed();
    }

    public static void dragonBowAndCrossbowBoostArrowDamage(TestTrackerHolder helper) {
        ServerWorld level = helper.getLevel();
        Vector3d center = new Vector3d(12.5D, 105.0D, 12.5D);
        AxisAlignedBB searchBox = new AxisAlignedBB(center, center).inflate(10.0D);

        double vanillaBow = shootBowAndMeasureBaseDamage(helper, level, center, searchBox, Items.BOW);
        double dragonBow = shootBowAndMeasureBaseDamage(helper, level, center, searchBox, ModItems.DRAGON_BOW.get());
        check(helper, Math.abs(dragonBow - (vanillaBow * 1.25D + 1.0D)) < 1e-4D,
                "Dragon Bow base damage mismatch: vanilla=" + vanillaBow + ", dragon=" + dragonBow);

        double vanillaCrossbow = shootCrossbowAndMeasureBaseDamage(helper, level, center, searchBox, Items.CROSSBOW);
        double dragonCrossbow = shootCrossbowAndMeasureBaseDamage(helper, level, center, searchBox, ModItems.DRAGON_CROSSBOW.get());
        check(helper, Math.abs(dragonCrossbow - (vanillaCrossbow * 1.25D + 1.0D)) < 1e-4D,
                "Dragon Crossbow base damage mismatch: vanilla=" + vanillaCrossbow + ", dragon=" + dragonCrossbow);
        helper.succeed();
    }

    public static void dragonAxeExtendsShieldDisableAndCombinesWithDragonShield(TestTrackerHolder helper) {
        try {
            Method blockUsingShield = PlayerEntity.class.getDeclaredMethod("blockUsingShield", LivingEntity.class);
            blockUsingShield.setAccessible(true);

            HuskEntity axeAttacker = helper.spawn(EntityType.HUSK, new BlockPos(8, 100, 8));
            axeAttacker.setItemSlot(EquipmentSlotType.MAINHAND, new ItemStack(ModItems.DRAGON_AXE.get()));

            PlayerEntity vanillaDefender = helper.makeMockPlayer();
            vanillaDefender.setItemInHand(Hand.MAIN_HAND, new ItemStack(Items.SHIELD));
            vanillaDefender.startUsingItem(Hand.MAIN_HAND);
            blockUsingShield.invoke(vanillaDefender, axeAttacker);
            MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, vanillaDefender));
            check(helper, remainingCooldown(vanillaDefender, Items.SHIELD) == 100 + DragonLootConfig.dragonAxeShieldDisableBonusTicks(),
                    "Dragon Axe must extend vanilla shield disable cooldown");

            PlayerEntity dragonDefender = helper.makeMockPlayer();
            dragonDefender.setItemInHand(Hand.MAIN_HAND, new ItemStack(ModItems.DRAGON_SHIELD.get()));
            dragonDefender.startUsingItem(Hand.MAIN_HAND);
            blockUsingShield.invoke(dragonDefender, axeAttacker);
            MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, dragonDefender));
            check(helper, remainingCooldown(dragonDefender, ModItems.DRAGON_SHIELD.get()) == 48,
                    "Dragon Axe vs Dragon Shield combined cooldown must be 48 ticks");
            axeAttacker.remove();
            helper.succeed();
        } catch (Exception e) {
            throw new AssertionError("Shield/Axe cooldown check failed", e);
        }
    }

    public static void dragonRecipeBookUnlocksAndRegistryStatsValid(TestTrackerHolder helper) {
        ServerWorld level = helper.getLevel();
        var advManager = level.getServer().getAdvancements();
        Advancement dragonRecipesAdv = advManager.getAdvancement(DragonLoot.id("dragon_recipes"));
        Advancement dragonArmorAdv = advManager.getAdvancement(DragonLoot.id("dragon_armor"));
        check(helper, dragonRecipesAdv != null && dragonArmorAdv != null, "Missing core DragonLoot advancements");

        ServerPlayerEntity player = new ServerPlayerEntity(
                level.getServer(),
                level,
                new GameProfile(UUID.randomUUID(), "dragonloot-test-player"),
                new PlayerInteractionManager(level)
        );
        NetworkManager connection = new NetworkManager(PacketDirection.SERVERBOUND);
        new EmbeddedChannel(connection);
        player.connection = new ServerPlayNetHandler(level.getServer(), connection, player);
        player.setGameMode(GameType.SURVIVAL);

        ItemStack scale = new ItemStack(ModItems.DRAGON_SCALE.get());
        player.inventory.add(scale.copy());
        CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.inventory, scale);
        check(helper, player.getAdvancements().getOrStartProgress(dragonRecipesAdv).isDone(),
                "Obtaining dragon_scale must complete dragonloot:dragon_recipes");
        for (String id : List.of(
                "dragon_anvil", "dragon_axe", "dragon_boots", "dragon_bow",
                "dragon_chestplate", "dragon_crossbow", "dragon_helmet", "dragon_hoe",
                "dragon_horse_armor", "dragon_leggings", "dragon_pickaxe", "dragon_shield",
                "dragon_shovel", "dragon_sword", "dragon_trident", "upgraded_dragon_chestplate"
        )) {
            check(helper, player.getRecipeBook().contains(DragonLoot.id(id)),
                    "Recipe book must unlock dragonloot:" + id);
        }

        check(helper, ModBlocks.DRAGON_ANVIL.isPresent() && ModEntities.DRAGON_TRIDENT.isPresent(), "Core registries missing");
        check(helper, DragonToolMaterial.INSTANCE.getLevel() == 5, "Dragon tool mining level must be 5");
        check(helper, DragonArmorMaterial.INSTANCE.getDefenseForSlot(EquipmentSlotType.HEAD) == 7, "Helmet defense mismatch");
        check(helper, DragonArmorMaterial.INSTANCE.getDefenseForSlot(EquipmentSlotType.CHEST) == 10, "Chestplate defense mismatch");
        check(helper, ModItems.DRAGON_SCALE.get().isFireResistant(), "Dragon scale must be fire resistant");
        helper.succeed();
    }

    private static long countDragonScales(ServerWorld level, AxisAlignedBB box) {
        return level.getEntitiesOfClass(ItemEntity.class, box,
                        entity -> entity.isAlive() && entity.getItem().getItem() == ModItems.DRAGON_SCALE.get()).stream()
                .mapToLong(entity -> entity.getItem().getCount())
                .sum();
    }

    private static double shootBowAndMeasureBaseDamage(TestTrackerHolder helper, ServerWorld level,
                                                       Vector3d pos, AxisAlignedBB searchBox, Item bowItem) {
        clearArrows(level, searchBox);
        PlayerEntity shooter = helper.makeMockPlayer();
        shooter.setPos(pos.x, pos.y, pos.z);
        ItemStack bow = new ItemStack(bowItem);
        shooter.setItemInHand(Hand.MAIN_HAND, bow);
        shooter.inventory.add(new ItemStack(Items.ARROW, 2));
        bow.releaseUsing(level, shooter, bow.getUseDuration() - 20);
        List<AbstractArrowEntity> arrows = level.getEntitiesOfClass(AbstractArrowEntity.class, searchBox, AbstractArrowEntity::isAlive);
        check(helper, arrows.size() == 1, "Expected 1 arrow from bow, found " + arrows.size());
        double damage = arrows.get(0).getBaseDamage();
        clearArrows(level, searchBox);
        return damage;
    }

    private static double shootCrossbowAndMeasureBaseDamage(TestTrackerHolder helper, ServerWorld level,
                                                            Vector3d pos, AxisAlignedBB searchBox, Item crossbowItem) {
        clearArrows(level, searchBox);
        PlayerEntity shooter = helper.makeMockPlayer();
        shooter.setPos(pos.x, pos.y, pos.z);
        ItemStack crossbow = new ItemStack(crossbowItem);
        CrossbowItem.setCharged(crossbow, true);
        ListNBT projectiles = new ListNBT();
        projectiles.add(new ItemStack(Items.ARROW).save(new CompoundNBT()));
        crossbow.getOrCreateTag().put("ChargedProjectiles", projectiles);
        shooter.setItemInHand(Hand.MAIN_HAND, crossbow);
        crossbow.use(level, shooter, Hand.MAIN_HAND);
        List<AbstractArrowEntity> arrows = level.getEntitiesOfClass(AbstractArrowEntity.class, searchBox, AbstractArrowEntity::isAlive);
        check(helper, arrows.size() == 1, "Expected 1 arrow from crossbow, found " + arrows.size());
        double damage = arrows.get(0).getBaseDamage();
        clearArrows(level, searchBox);
        return damage;
    }

    private static void clearArrows(ServerWorld level, AxisAlignedBB box) {
        for (AbstractArrowEntity arrow : level.getEntitiesOfClass(AbstractArrowEntity.class, box)) {
            arrow.remove();
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static int remainingCooldown(PlayerEntity player, Item item) {
        CooldownTracker cooldowns = player.getCooldowns();
        Map<Item, ?> entries = ObfuscationReflectionHelper.getPrivateValue(CooldownTracker.class, cooldowns, "field_185147_a");
        int tickCount = ObfuscationReflectionHelper.getPrivateValue(CooldownTracker.class, cooldowns, "field_185148_b");
        Object instance = entries.get(item);
        if (instance == null) {
            return 0;
        }
        int endTime = (Integer) ObfuscationReflectionHelper.getPrivateValue((Class) instance.getClass(), instance, "field_185138_b");
        return endTime - tickCount;
    }

    private static void check(TestTrackerHolder helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    private static void verifyReachTargeting(TestTrackerHolder helper, PlayerEntity player) {
        helper.world.getEntitiesOfClass(net.minecraft.entity.MobEntity.class,
                new AxisAlignedBB(-8, 90, -8, 8, 110, 16))
                .forEach(net.minecraft.entity.Entity::remove);
        player.setPos(0.5D, 100.0D, 0.5D);
        player.xRot = 0.0F;
        player.yRot = 0.0F;
        player.setItemSlot(EquipmentSlotType.MAINHAND, new ItemStack(ModItems.DRAGON_SWORD.get()));
        player.tick();
        LivingEntity target = helper.spawn(EntityType.COW, new BlockPos(0, 100, 4));
        target.setPos(0.5D, 100.5D, 4.4D);
        check(helper, DragonSwordReach.pick(player, 1.0F) != null, "Extended reach must select targets beyond three blocks");
        helper.world.setBlock(new BlockPos(0, 101, 2), Blocks.STONE.defaultBlockState(), 3);
        check(helper, DragonSwordReach.pick(player, 1.0F) == null, "Extended reach must not pass through walls");
        helper.world.setBlock(new BlockPos(0, 101, 2), Blocks.AIR.defaultBlockState(), 3);
        target.setPos(0.5D, 100.5D, 8.0D);
        check(helper, DragonSwordReach.pick(player, 1.0F) == null, "Extended reach must reject distant targets");
        player.setItemSlot(EquipmentSlotType.MAINHAND, ItemStack.EMPTY);
        player.tick();
        target.setPos(0.5D, 100.5D, 4.4D);
        check(helper, DragonSwordReach.pick(player, 1.0F) == null, "Unequipping must disable extended targeting immediately");
        target.remove();
    }

    private static final class TestTrackerHolder {
        private final ServerWorld world;
        private int passed;

        private TestTrackerHolder(ServerWorld world) {
            this.world = world;
        }

        private ServerWorld getLevel() {
            return world;
        }

        private PlayerEntity makeMockPlayer() {
            return new PlayerEntity(world, new BlockPos(0, 100, 0), 0.0F,
                    new GameProfile(UUID.randomUUID(), "PortTest")) {
                @Override
                public boolean isSpectator() {
                    return false;
                }

                @Override
                public boolean isCreative() {
                    return false;
                }
            };
        }

        private <T extends LivingEntity> T spawn(EntityType<T> type, BlockPos pos) {
            T entity = type.create(world);
            entity.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
            if (entity instanceof net.minecraft.entity.MobEntity) {
                ((net.minecraft.entity.MobEntity) entity).setNoAi(true);
            }
            world.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
            world.addFreshEntity(entity);
            return entity;
        }

        private void succeed() {
            passed++;
        }

        private void fail(String message) {
            throw new AssertionError(message);
        }
    }

    private static class TestTrident extends DragonTridentEntity {
        private TestTrident(World level, LivingEntity owner) {
            super(level, owner, new ItemStack(ModItems.DRAGON_TRIDENT.get()));
        }

        private void hit(LivingEntity target) {
            onHitEntity(new EntityRayTraceResult(target));
        }
    }
}
