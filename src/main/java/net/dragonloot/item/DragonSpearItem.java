package net.dragonloot.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;

public class DragonSpearItem extends Item {
    public static final float ATTACK_DURATION = 1.15F;
    public static final float DAMAGE_MULTIPLIER = 1.325F;
    public static final float DELAY = 0.35F;
    public static final float DISMOUNT_TIME = 2.5F;
    public static final float DISMOUNT_THRESHOLD = 8.5F;
    public static final float KNOCKBACK_TIME = 5.5F;
    public static final float KNOCKBACK_THRESHOLD = 5.1F;
    public static final float DAMAGE_TIME = 8.75F;
    public static final float DAMAGE_THRESHOLD = 4.6F;

    public DragonSpearItem(ToolMaterial material, Properties properties) {
        super(properties.spear(
                material,
                ATTACK_DURATION,
                DAMAGE_MULTIPLIER,
                DELAY,
                DISMOUNT_TIME,
                DISMOUNT_THRESHOLD,
                KNOCKBACK_TIME,
                KNOCKBACK_THRESHOLD,
                DAMAGE_TIME,
                DAMAGE_THRESHOLD
        ));
    }
}
