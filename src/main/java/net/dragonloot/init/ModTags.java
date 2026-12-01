package net.dragonloot.init;

import net.dragonloot.DragonLoot;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public final class ModTags {
    public static final TagKey<Item> EXPLOSION_RESISTANT = ItemTags.create(DragonLoot.id("explosion_resistant"));

    private ModTags() {
    }
}
