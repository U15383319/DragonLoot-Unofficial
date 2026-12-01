package net.dragonloot;

import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import net.dragonloot.config.DragonLootConfig;
import net.dragonloot.entity.DragonTridentEntity;
import net.dragonloot.init.ModBlocks;
import net.dragonloot.init.ModEntities;
import net.dragonloot.init.ModItems;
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
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeConfigSpec;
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
import java.util.UUID;

@GameTestHolder(DragonLoot.MOD_ID)
@PrefixGameTestTemplate(false)
public class DragonLootGameTests {
    @GameTest(template = "empty")
    public static void upgradeRecipesAndNetwork(GameTestHelper helper) {
        var recipes = helper.getLevel().getRecipeManager().getAllRecipesFor(RecipeType.SMITHING).stream()
                .filter(recipe -> recipe.getId().getNamespace().equals(DragonLoot.MOD_ID))
                .collect(java.util.stream.Collectors.toList());
        check(helper, recipes.size() == 16, "All 16 dragon upgrades must load as vanilla smithing recipes");
        Player player = helper.makeMockPlayer();
        SmithingMenu menu = new SmithingMenu(0, player.getInventory());
        var serializer = RecipeSerializer.SMITHING;
        for (var recipe : recipes) {
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
            try {
                serializer.toNetwork(buffer, recipe);
                ItemStack base = Ingredient.fromNetwork(buffer).getItems()[0].copy();
                ItemStack addition = Ingredient.fromNetwork(buffer).getItems()[0].copy();
                base.setHoverName(new TextComponent("Port verification"));
                var input = new SimpleContainer(base, addition);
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

    @GameTest(template = "empty")
    public static void smithingConsumesInputsAndPreservesEnchantments(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        SmithingMenu menu = new SmithingMenu(0, player.getInventory());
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

    @GameTest(template = "empty")
    public static void vanillaSmithingStillWorks(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        SmithingMenu menu = new SmithingMenu(0, player.getInventory());
        menu.getSlot(0).set(new ItemStack(Items.DIAMOND_SWORD));
        menu.getSlot(1).set(new ItemStack(Items.NETHERITE_INGOT));
        check(helper, menu.getSlot(2).getItem().getItem() == Items.NETHERITE_SWORD, "Original two-input netherite recipe must work");
        check(helper, menu.quickMoveStack(player, 2).getItem() == Items.NETHERITE_SWORD, "Vanilla output must be collectible");
        check(helper, menu.getSlot(0).getItem().isEmpty() && menu.getSlot(1).getItem().isEmpty(), "Vanilla inputs must be consumed");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void swordReachFollowsMainHand(GameTestHelper helper) {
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

    private static void verifySwordReach(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        double baseline = player.getAttributeValue(ForgeMod.ATTACK_RANGE.get());
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.DRAGON_SWORD.get()));
        player.tick();
        check(helper, Math.abs(player.getAttributeValue(ForgeMod.ATTACK_RANGE.get())
                - baseline - DragonLootConfig.dragonSwordEntityReachBonus()) < 0.0001D, "Holding dragon sword must add configured reach");
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        player.tick();
        check(helper, player.getAttributeValue(ForgeMod.ATTACK_RANGE.get()) == baseline, "Unequipping sword must restore reach");
        player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(ModItems.DRAGON_SWORD.get()));
        player.tick();
        check(helper, player.getAttributeValue(ForgeMod.ATTACK_RANGE.get()) == baseline, "Offhand sword must not add reach");
    }

    @GameTest(template = "empty")
    public static void shieldCooldownUsesConfiguredMultiplier(GameTestHelper helper) {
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

    private static void verifyShieldCooldown(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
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

    @GameTest(template = "empty")
    public static void tridentThrownDamageIncludesDragonBonus(GameTestHelper helper) {
        LivingEntity target = helper.spawn(EntityType.COW, new BlockPos(2, 2, 2));
        float before = target.getHealth();
        TestTrident trident = new TestTrident(helper.getLevel(), helper.makeMockPlayer());
        trident.hit(target);
        double expected = 8.0D + DragonLootConfig.itemBaseDamage() / 5.0D;
        check(helper, Math.abs(before - target.getHealth() - expected) < 0.0001D, "Thrown trident must apply dragon damage bonus");

        ItemStack riptideTrident = new ItemStack(ModItems.DRAGON_TRIDENT.get());
        riptideTrident.enchant(Enchantments.RIPTIDE, 3);
        Player swimmer = helper.makeMockPlayer();
        swimmer.setItemInHand(InteractionHand.MAIN_HAND, riptideTrident);
        BlockPos fluidPos = new BlockPos(1, 1, 1);
        Vec3 fluidCenter = Vec3.atBottomCenterOf(helper.absolutePos(fluidPos));
        swimmer.setPos(fluidCenter.x, fluidCenter.y, fluidCenter.z);

        helper.setBlock(fluidPos, Blocks.AIR);
        swimmer.baseTick();
        check(helper, riptideTrident.use(helper.getLevel(), swimmer, InteractionHand.MAIN_HAND).getResult() == InteractionResult.FAIL,
                "Riptide trident must fail on dry land");
        helper.setBlock(fluidPos, Blocks.WATER);
        swimmer.baseTick();
        check(helper, riptideTrident.use(helper.getLevel(), swimmer, InteractionHand.MAIN_HAND).getResult() == InteractionResult.CONSUME,
                "Riptide trident must succeed in water");
        swimmer.stopUsingItem();
        helper.setBlock(fluidPos, Blocks.LAVA);
        swimmer.baseTick();
        check(helper, riptideTrident.use(helper.getLevel(), swimmer, InteractionHand.MAIN_HAND).getResult() == InteractionResult.CONSUME,
                "Riptide trident must succeed in lava");
        swimmer.stopUsingItem();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void endCityLootHasNoDragonUpgradePool(GameTestHelper helper) {
        var loot = helper.getLevel().getServer().getLootTables().get(new ResourceLocation("minecraft", "chests/end_city_treasure"));
        check(helper, loot.getPool("dragonloot_dragon_upgrade_template") == null, "End City loot must use its vanilla pools");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void explosionResistantTagProtectsTaggedItemsOnly(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 pos = Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 1, 2)));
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
            check(helper, stack.is(ModTags.EXPLOSION_RESISTANT),
                    "Expected #dragonloot:explosion_resistant tag on " + ForgeRegistries.ITEMS.getKey(item));
            ItemEntity entity = new ItemEntity(level, pos.x, pos.y, pos.z, stack);
            check(helper, !entity.hurt(explosion, 100.0F) && entity.isAlive(),
                    "ItemEntity should resist explosion for " + ForgeRegistries.ITEMS.getKey(item));
        }

        ItemEntity scaleEntity = new ItemEntity(level, pos.x, pos.y, pos.z, new ItemStack(ModItems.DRAGON_SCALE.get()));
        check(helper, !scaleEntity.hurt(DamageSource.LAVA, 100.0F), "Dragon scale must resist lava damage");

        ItemStack diamondSword = new ItemStack(Items.DIAMOND_SWORD);
        check(helper, !diamondSword.is(ModTags.EXPLOSION_RESISTANT), "Diamond sword must not be explosion resistant");
        ItemEntity swordEntity = new ItemEntity(level, pos.x, pos.y, pos.z, diamondSword);
        check(helper, swordEntity.hurt(explosion, 100.0F), "Diamond sword ItemEntity should take explosion damage");

        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void enderDragonDropsScalesAtDeathTick150Only(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 2, 2)));

        Player nearbyPlayer = helper.makeMockPlayer();
        nearbyPlayer.setPos(center.x, center.y, center.z);
        level.addFreshEntity(nearbyPlayer);

        EnderDragon dragon = EntityType.ENDER_DRAGON.create(level);
        check(helper, dragon != null, "Failed to create EnderDragon");
        dragon.setPos(center.x, center.y, center.z);
        level.addFreshEntity(dragon);

        List<ItemEntity> capturedDrops = new ArrayList<>();
        ForgeHooks.onLivingDrops(dragon, DamageSource.OUT_OF_WORLD, capturedDrops, 0, true);
        check(helper, capturedDrops.isEmpty(),
                "LivingDropsEvent must not spawn dragon scales prematurely, got " + capturedDrops.size());

        dragon.setHealth(0.0F);
        dragon.dragonDeathTime = 149;

        int minExpected = DragonLootConfig.scaleMinimumDropAmount();
        int maxExpected = minExpected + DragonLootConfig.additionalScalesPerPlayer() * 4;
        AABB searchArea = new AABB(center, center).inflate(16.0D);

        helper.runAfterDelay(2, () -> {
            long countAtTick150 = countDragonScales(level, searchArea);
            check(helper, countAtTick150 >= minExpected && countAtTick150 <= maxExpected,
                    "Expected between " + minExpected + " and " + maxExpected
                            + " dragon scales at death tick 150, found " + countAtTick150);

            helper.runAfterDelay(5, () -> {
                long countLater = countDragonScales(level, searchArea);
                check(helper, countLater == countAtTick150,
                        "Dragon scales must drop only once at tick 150 (was " + countAtTick150 + ", later " + countLater + ")");
                dragon.discard();
                nearbyPlayer.discard();
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty")
    public static void wingedDragonChestplateBreaksIntoDamagedElytra(GameTestHelper helper) {
        Player combatPlayer = helper.makeMockPlayer();
        ItemStack winged = new ItemStack(ModItems.UPGRADED_DRAGON_CHESTPLATE.get());
        winged.setDamageValue(winged.getMaxDamage() - 1);
        combatPlayer.setItemSlot(EquipmentSlot.CHEST, winged);

        winged.hurtAndBreak(1, combatPlayer, p -> p.broadcastBreakEvent(EquipmentSlot.CHEST));
        ItemStack recovered = combatPlayer.getItemBySlot(EquipmentSlot.CHEST);
        check(helper, recovered.is(Items.ELYTRA) && recovered.getDamageValue() == recovered.getMaxDamage(),
                "Breaking upgraded_dragon_chestplate must recover broken elytra");

        Player flightPlayer = helper.makeMockPlayer();
        ItemStack wingedFlight = new ItemStack(ModItems.UPGRADED_DRAGON_CHESTPLATE.get());
        wingedFlight.setDamageValue(wingedFlight.getMaxDamage() - 1);
        flightPlayer.setItemSlot(EquipmentSlot.CHEST, wingedFlight);
        DragonArmorItem armorItem = (DragonArmorItem) ModItems.UPGRADED_DRAGON_CHESTPLATE.get();
        check(helper, armorItem.elytraFlightTick(wingedFlight, flightPlayer, 20), "elytraFlightTick must return true");
        ItemStack flightRecovered = flightPlayer.getItemBySlot(EquipmentSlot.CHEST);
        check(helper, flightRecovered.is(Items.ELYTRA) && flightRecovered.getDamageValue() == flightRecovered.getMaxDamage(),
                "elytraFlightTick at low durability must recover broken elytra");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void dragonAnvilCapsCostAndNeverBreaks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos relPos = new BlockPos(2, 1, 2);
        BlockPos absPos = helper.absolutePos(relPos);
        helper.setBlock(relPos, ModBlocks.DRAGON_ANVIL.get().defaultBlockState().setValue(AnvilBlock.FACING, Direction.NORTH));

        BlockState placed = level.getBlockState(absPos);
        check(helper, AnvilBlock.damage(placed) == placed, "AnvilBlock.damage must keep dragon_anvil intact");

        Player player = helper.makeMockPlayer();
        DragonAnvilMenu menu = new DragonAnvilMenu(0, player.getInventory(), ContainerLevelAccess.create(level, absPos));
        ItemStack sword = new ItemStack(ModItems.DRAGON_SWORD.get());
        sword.setRepairCost(30);
        ItemStack book = EnchantedBookItem.createForEnchantment(new EnchantmentInstance(Enchantments.SHARPNESS, 5));
        menu.getSlot(0).set(sword);
        menu.getSlot(1).set(book);
        menu.createResult();

        ItemStack output = menu.getSlot(2).getItem();
        check(helper, !output.isEmpty() && menu.getCost() == 30, "DragonAnvilMenu must cap cost at 30");

        player.containerMenu = menu;
        AnvilRepairEvent repairEvent = new AnvilRepairEvent(player, sword, book, output);
        MinecraftForge.EVENT_BUS.post(repairEvent);
        check(helper, repairEvent.getBreakChance() == 0.0F, "DragonAnvilMenu repair event must set breakChance to 0.0F");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void dragonBowAndCrossbowBoostArrowDamage(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 2, 2)));
        AABB searchBox = new AABB(center, center).inflate(10.0D);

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

    @GameTest(template = "empty")
    public static void dragonAxeExtendsShieldDisableAndCombinesWithDragonShield(GameTestHelper helper) throws Exception {
        Method blockUsingShield = Player.class.getDeclaredMethod("blockUsingShield", LivingEntity.class);
        blockUsingShield.setAccessible(true);

        Husk axeAttacker = helper.spawn(EntityType.HUSK, new BlockPos(1, 1, 1));
        axeAttacker.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.DRAGON_AXE.get()));

        Player vanillaDefender = helper.makeMockPlayer();
        vanillaDefender.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        vanillaDefender.startUsingItem(InteractionHand.MAIN_HAND);
        blockUsingShield.invoke(vanillaDefender, axeAttacker);
        MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, vanillaDefender));
        check(helper, remainingCooldown(vanillaDefender, Items.SHIELD) == 100 + DragonLootConfig.dragonAxeShieldDisableBonusTicks(),
                "Dragon Axe must extend vanilla shield disable cooldown");

        Player dragonDefender = helper.makeMockPlayer();
        dragonDefender.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DRAGON_SHIELD.get()));
        dragonDefender.startUsingItem(InteractionHand.MAIN_HAND);
        blockUsingShield.invoke(dragonDefender, axeAttacker);
        MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, dragonDefender));
        check(helper, remainingCooldown(dragonDefender, ModItems.DRAGON_SHIELD.get()) == 48,
                "Dragon Axe vs Dragon Shield combined cooldown must be 48 ticks");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void dragonAdvancementsUnlockRecipesAndRegistryStatsValid(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var advManager = level.getServer().getAdvancements();
        var recipeManager = level.getRecipeManager();

        Advancement dragonRecipesAdv = advManager.getAdvancement(DragonLoot.id("dragon_recipes"));
        Advancement dragonArmorAdv = advManager.getAdvancement(DragonLoot.id("dragon_armor"));
        check(helper, dragonRecipesAdv != null && dragonArmorAdv != null, "Missing core DragonLoot advancements");

        ResourceLocation[] rewards = dragonRecipesAdv.getRewards().getRecipes();
        check(helper, rewards.length == 16, "dragon_recipes should unlock all 16 smithing recipes");
        for (ResourceLocation recipeId : rewards) {
            check(helper, recipeManager.byKey(recipeId).isPresent(), "Missing live recipe for reward: " + recipeId);
        }

        ServerPlayer player = makeSurvivalServerPlayer(helper);
        ItemStack scale = new ItemStack(ModItems.DRAGON_SCALE.get());
        player.getInventory().add(scale.copy());
        CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), scale);
        check(helper, player.getAdvancements().getOrStartProgress(dragonRecipesAdv).isDone(),
                "Obtaining dragon_scale must complete dragonloot:dragon_recipes");
        check(helper, player.getRecipeBook().contains(DragonLoot.id("dragon_bow")), "Recipe book must unlock dragon_bow");
        check(helper, player.getRecipeBook().contains(DragonLoot.id("upgraded_dragon_chestplate")),
                "Recipe book must unlock upgraded_dragon_chestplate");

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
        check(helper, player.getAdvancements().getOrStartProgress(dragonArmorAdv).isDone(),
                "Obtaining all 4 armor pieces must complete dragonloot:dragon_armor");

        check(helper, ModBlocks.DRAGON_ANVIL.isPresent() && ModEntities.DRAGON_TRIDENT.isPresent(), "Core registries missing");
        check(helper, DragonToolMaterial.INSTANCE.getLevel() == 5, "Dragon tool mining level must be 5");
        check(helper, DragonArmorMaterial.INSTANCE.getDefenseForSlot(EquipmentSlot.HEAD) == 7, "Helmet defense mismatch");
        check(helper, DragonArmorMaterial.INSTANCE.getDefenseForSlot(EquipmentSlot.CHEST) == 10, "Chestplate defense mismatch");
        check(helper, ModItems.DRAGON_SCALE.get().isFireResistant(), "Dragon scale must be fire resistant");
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
        player.connection = new ServerGamePacketListenerImpl(helper.getLevel().getServer(), connection, player);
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
        Player shooter = helper.makeMockPlayer();
        shooter.setPos(pos.x, pos.y, pos.z);
        ItemStack bow = new ItemStack(bowItem);
        shooter.setItemInHand(InteractionHand.MAIN_HAND, bow);
        shooter.getInventory().add(new ItemStack(Items.ARROW, 2));
        bow.releaseUsing(level, shooter, bow.getUseDuration() - 20);
        List<AbstractArrow> arrows = level.getEntitiesOfClass(AbstractArrow.class, searchBox);
        check(helper, arrows.size() == 1, "Expected 1 arrow from bow, found " + arrows.size());
        double damage = arrows.get(0).getBaseDamage();
        clearArrows(level, searchBox);
        return damage;
    }

    private static double shootCrossbowAndMeasureBaseDamage(GameTestHelper helper, ServerLevel level,
                                                            Vec3 pos, AABB searchBox, Item crossbowItem) {
        clearArrows(level, searchBox);
        Player shooter = helper.makeMockPlayer();
        shooter.setPos(pos.x, pos.y, pos.z);
        ItemStack crossbow = new ItemStack(crossbowItem);
        CrossbowItem.setCharged(crossbow, true);
        ListTag projectiles = new ListTag();
        projectiles.add(new ItemStack(Items.ARROW).save(new CompoundTag()));
        crossbow.getOrCreateTag().put("ChargedProjectiles", projectiles);
        shooter.setItemInHand(InteractionHand.MAIN_HAND, crossbow);
        crossbow.use(level, shooter, InteractionHand.MAIN_HAND);
        List<AbstractArrow> arrows = level.getEntitiesOfClass(AbstractArrow.class, searchBox);
        check(helper, arrows.size() == 1, "Expected 1 arrow from crossbow, found " + arrows.size());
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

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    private static class TestTrident extends DragonTridentEntity {
        private TestTrident(Level level, LivingEntity owner) {
            super(level, owner, new ItemStack(ModItems.DRAGON_TRIDENT.get()));
        }

        private void hit(LivingEntity target) {
            onHitEntity(new EntityHitResult(target));
        }
    }
}
