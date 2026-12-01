package net.dragonloot.init;

import net.dragonloot.DragonLoot;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public final class ModTags {
    public static final TagKey<Item> EXPLOSION_RESISTANT =
            TagKey.create(Registries.ITEM, DragonLoot.id("explosion_resistant"));

    private ModTags() {
    }
}
