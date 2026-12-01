package net.dragonloot.init;

import net.dragonloot.DragonLoot;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class ModTags {
    public static final TagKey<Item> EXPLOSION_RESISTANT =
            TagKey.create(Registries.ITEM, DragonLoot.id("explosion_resistant"));
    public static final TagKey<Block> INCORRECT_FOR_DRAGON_TOOL =
            TagKey.create(Registries.BLOCK, DragonLoot.id("incorrect_for_dragon_tool"));
    public static final TagKey<Block> NEEDS_DRAGON_TOOL =
            TagKey.create(Registries.BLOCK, DragonLoot.id("needs_dragon_tool"));

    private ModTags() {
    }
}
