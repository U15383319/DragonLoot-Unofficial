package net.dragonloot.menu;

import net.dragonloot.config.DragonLootConfig;
import net.dragonloot.init.ModBlocks;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.container.RepairContainer;
import net.minecraft.util.IWorldPosCallable;
import net.minecraft.util.IntReferenceHolder;
import net.minecraft.item.ItemStack;
import net.minecraft.block.BlockState;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;

public class DragonAnvilMenu extends RepairContainer {
    private final IntReferenceHolder costHolder;

    public DragonAnvilMenu(int containerId, PlayerInventory inventory, IWorldPosCallable access) {
        super(containerId, inventory, access);
        this.costHolder = ObfuscationReflectionHelper.getPrivateValue(RepairContainer.class, this, "field_82854_e");
    }

    public int getDragonAnvilCost() {
        return this.costHolder.get();
    }

    @Override
    protected boolean isValidBlock(BlockState state) {
        return state.is(ModBlocks.DRAGON_ANVIL.get());
    }

    @Override
    public void createResult() {
        super.createResult();
        if (DragonLootConfig.dragonAnvilNoCap() && getDragonAnvilCost() > 30) {
            setMaximumCost(30);
        }
    }

    @Override
    protected boolean mayPickup(PlayerEntity player, boolean hasOutput) {
        int currentCost = getDragonAnvilCost();
        return hasOutput && currentCost > 0 && (player.abilities.instabuild || player.experienceLevel >= currentCost);
    }

    @Override
    protected ItemStack onTake(PlayerEntity player, ItemStack stack) {
        return super.onTake(player, stack);
    }
}
