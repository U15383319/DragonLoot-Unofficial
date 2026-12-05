package net.dragonloot.item;

import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

public class DragonShearsItem extends ShearsItem {
    public static final float COBWEB_SPEED = 25.0F;
    public static final float LEAVES_SPEED = 25.0F;
    public static final float WOOL_SPEED = 10.0F;
    public static final float VINE_AND_GLOW_LICHEN_SPEED = 5.0F;

    public DragonShearsItem(Properties properties) {
        super(properties);
    }

    public static Tool createDragonToolProperties() {
        HolderGetter<Block> registrationLookup = BuiltInRegistries.acquireBootstrapRegistrationLookup(BuiltInRegistries.BLOCK);
        return new Tool(
                List.of(
                        Tool.Rule.minesAndDrops(HolderSet.direct(Blocks.COBWEB.builtInRegistryHolder()), COBWEB_SPEED),
                        Tool.Rule.overrideSpeed(registrationLookup.getOrThrow(BlockTags.LEAVES), LEAVES_SPEED),
                        Tool.Rule.overrideSpeed(registrationLookup.getOrThrow(BlockTags.WOOL), WOOL_SPEED),
                        Tool.Rule.overrideSpeed(
                                HolderSet.direct(Blocks.VINE.builtInRegistryHolder(), Blocks.GLOW_LICHEN.builtInRegistryHolder()),
                                VINE_AND_GLOW_LICHEN_SPEED
                        )
                ),
                1.0F,
                1,
                true
        );
    }
}
