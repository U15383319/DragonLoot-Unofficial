package net.dragonloot.item;

import net.dragonloot.config.DragonLootConfig;
import net.dragonloot.init.ModTags;
import net.minecraft.world.item.ToolMaterial;

public final class DragonToolMaterial {
    private DragonToolMaterial() {
    }

    public static int uses() {
        return 67 * DragonLootConfig.itemDurabilityMultiplier();
    }

    public static float speed() {
        return 12.0F;
    }

    public static ToolMaterial create() {
        return new ToolMaterial(
                ModTags.INCORRECT_FOR_DRAGON_TOOL,
                uses(),
                speed(),
                DragonLootConfig.itemBaseDamage(),
                DragonLootConfig.toolEnchantability(),
                ModTags.DRAGON_TOOL_MATERIALS
        );
    }
}
