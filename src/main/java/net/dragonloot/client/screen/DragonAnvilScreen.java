package net.dragonloot.client.screen;

import net.dragonloot.menu.DragonAnvilMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AnvilMenu;

public final class DragonAnvilScreen extends AnvilScreen {
    private static final int LABEL_COLOR = 0xFF404040;
    private static final int AFFORDABLE_COST_COLOR = 0xFF80FF20;
    private static final int UNAFFORDABLE_COST_COLOR = 0xFFFF6060;
    private static final int COST_BACKGROUND_COLOR = 0x4F000000;

    public DragonAnvilScreen(AnvilMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int cost = menu.getCost();
        var result = menu.getSlot(menu.getResultSlot());
        if (cost < DragonAnvilMenu.VANILLA_COST_LIMIT || !result.hasItem()) {
            super.extractLabels(graphics, mouseX, mouseY);
            return;
        }

        graphics.text(font, title, titleLabelX, titleLabelY, LABEL_COLOR, false);
        graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, LABEL_COLOR, false);
        Component label = Component.translatable("container.repair.cost", cost);
        int color = result.mayPickup(minecraft.player) ? AFFORDABLE_COST_COLOR : UNAFFORDABLE_COST_COLOR;
        int left = imageWidth - 8 - font.width(label) - 2;
        graphics.fill(left - 2, 67, imageWidth - 8, 79, COST_BACKGROUND_COLOR);
        graphics.text(font, label, left, 69, color);
    }
}
