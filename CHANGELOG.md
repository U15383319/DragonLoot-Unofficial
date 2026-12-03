# Changelog

## 1.0.2

- Drop Ender Dragon scales at death tick 150 so they appear with the dragon's death animation instead of immediately when fatal damage is dealt.
- Enforce the `#dragonloot:explosion_resistant` item tag on dropped item entities instead of hardcoding explosion immunity per item class.
- Hide the offhand item in first person and apply vanilla crossbow first-person rendering while holding a charged dragon crossbow.
- Unlock all dragon gear smithing recipes in the recipe book upon obtaining a dragon scale.
- Add optional Netherite Plus (`netherite_plus`) smithing compatibility for dragon bow, crossbow, trident, horse armor, shield, and winged chestplate upgrades.
- Fix a dedicated-server `NoSuchMethodError` crash in `DragonAnvilMenu` caused by calling client-only `RepairContainer.getCost()`.

## 1.0.1

- Extend a successful dragon axe shield disable by 20 ticks by default. The dragon shield applies its cooldown multiplier to the combined duration.
- Use Riptide with the dragon trident in modded liquids.
- Update the dragon shield textures.
- Use the vanilla two-slot smithing table for all dragon gear upgrades.
- Require all four dragon armor pieces for the armor advancement and a dragon scale for recipe unlocks.

## 1.0.0

First release of DragonLoot Onyx for Minecraft 1.16.5 and Forge 36.x.

- Collect dragon scales from the Ender Dragon to upgrade armor, tools, weapons, horse armor, and anvils.
- Find the Dragon Upgrade Smithing Template in End City chests and duplicate it with chorus fruit and a purpur block.
- Use a dragon shield with a shorter disable cooldown, a dragon sword with extra melee reach, and a dragon chestplate that can be combined with an elytra.
- Adjust drops, gear stats, and combat bonuses with the optional Cloth Config screen.
