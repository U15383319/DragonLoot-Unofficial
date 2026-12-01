package net.dragonloot.item;

import net.dragonloot.client.render.DragonShieldRenderer;
import net.minecraft.item.ShieldItem;

public class DragonShieldItem extends ShieldItem {
    public DragonShieldItem(Properties properties) {
        super(properties.setISTER(() -> DragonShieldRenderer::new));
    }

    @Override
    public boolean isShield(net.minecraft.item.ItemStack stack, net.minecraft.entity.LivingEntity entity) {
        return true;
    }
}
