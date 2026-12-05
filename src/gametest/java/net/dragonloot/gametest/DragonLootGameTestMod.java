package net.dragonloot.gametest;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(DragonLootGameTestMod.MOD_ID)
public final class DragonLootGameTestMod {
    public static final String MOD_ID = "dragonloot_gametest";

    public DragonLootGameTestMod(IEventBus modBus) {
        DragonLootGameTests.register(modBus);
    }
}
