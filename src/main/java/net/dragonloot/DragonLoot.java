package net.dragonloot;

import net.dragonloot.config.DragonLootConfig;
import net.dragonloot.init.ModBlocks;
import net.dragonloot.init.ModCreativeTabs;
import net.dragonloot.init.ModEntities;
import net.dragonloot.init.ModItems;
import net.dragonloot.init.ModMenus;
import net.minecraft.core.dispenser.ShearsDispenseItemBehavior;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.LootTableLoadEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Map;
import java.util.WeakHashMap;

@Mod(DragonLoot.MOD_ID)
public class DragonLoot {
    public static final String MOD_ID = "dragonloot";
    private static final Identifier DRAGON_SHIELD_COOLDOWN_GROUP = id("dragon_shield");
    private final Map<Player, ItemCooldowns.CooldownInstance> adjustedDragonShieldCooldowns = new WeakHashMap<>();

    public DragonLoot(IEventBus modBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.STARTUP, DragonLootConfig.SPEC, "dragonloot-common.toml");
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModEntities.ENTITY_TYPES.register(modBus);
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modBus);
        ModMenus.MENUS.register(modBus);
        modBus.addListener(this::onCommonSetup);

        NeoForge.EVENT_BUS.register(this);
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> DispenserBlock.registerBehavior(ModItems.DRAGON_SHEARS.get(), new ShearsDispenseItemBehavior()));
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @SubscribeEvent
    public void onDragonDeathTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof EnderDragon dragon)
                || !(dragon.level() instanceof ServerLevel serverLevel)
                || !dragon.isDeadOrDying()
                || dragon.dragonDeathTime != 150) {
            return;
        }

        int nearbyPlayers = serverLevel.getEntitiesOfClass(
                Player.class,
                new AABB(dragon.blockPosition()).inflate(128.0D),
                player -> !player.isSpectator()).size();

        int total = DragonLootConfig.scaleMinimumDropAmount();
        for (int i = 0; i < nearbyPlayers * DragonLootConfig.additionalScalesPerPlayer(); i++) {
            if (dragon.getRandom().nextFloat() <= DragonLootConfig.additionalScaleDropChance()) {
                total++;
            }
        }

        for (int i = 0; i < total; i++) {
            dragon.spawnAtLocation(serverLevel, new ItemStack(ModItems.DRAGON_SCALE.get()));
        }
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }

        ItemCooldowns cooldowns = player.getCooldowns();
        var active = cooldowns.cooldowns.get(DRAGON_SHIELD_COOLDOWN_GROUP);
        if (active == null) {
            adjustedDragonShieldCooldowns.remove(player);
            return;
        }
        if (active == adjustedDragonShieldCooldowns.get(player)) {
            return;
        }

        int original = active.endTime() - active.startTime();
        int remaining = active.endTime() - cooldowns.tickCount;
        int duration = Math.max(1, Mth.ceil(original * DragonLootConfig.dragonShieldDisableCooldownMultiplier()));
        if (duration < remaining) {
            cooldowns.addCooldown(DRAGON_SHIELD_COOLDOWN_GROUP, duration);
        }
        adjustedDragonShieldCooldowns.put(player, cooldowns.cooldowns.get(DRAGON_SHIELD_COOLDOWN_GROUP));
    }

    @SubscribeEvent
    public void onLootTableLoad(LootTableLoadEvent event) {
        if (Identifier.withDefaultNamespace("chests/end_city_treasure").equals(event.getName())) {
            event.getTable().addPool(LootPool.lootPool()
                    .name("dragonloot_dragon_upgrade_template")
                    .setRolls(ConstantValue.exactly(1.0F))
                    .add(LootItem.lootTableItem(ModItems.DRAGON_UPGRADE_SMITHING_TEMPLATE.get()))
                    .when(LootItemRandomChanceCondition.randomChance(0.25F))
                    .build());
        }
    }
}
