package net.dragonloot.init;

import net.dragonloot.DragonLoot;
import net.minecraft.item.Item;
import net.minecraft.tags.ITag;
import net.minecraft.tags.ItemTags;

public final class ModTags {
    public static final ITag.INamedTag<Item> EXPLOSION_RESISTANT =
            ItemTags.createOptional(DragonLoot.id("explosion_resistant"));

    private ModTags() {
    }
}
