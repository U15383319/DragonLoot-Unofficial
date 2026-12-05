package net.dragonloot.test;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.dragonloot.DragonLoot;
import net.dragonloot.config.DragonLootConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class DragonLootResourcesAndDataTest {

    private static final Path RESOURCES_ROOT = Path.of(
            System.getProperty("dragonloot.resourcesDir", Path.of("src", "main", "resources").toString())
    );

    @Test
    void allRecipesAreValidAndReferenceRegisteredItems() throws IOException {
        Path recipeDir = RESOURCES_ROOT.resolve("data/dragonloot/recipe");
        assertTrue(Files.isDirectory(recipeDir), "Missing recipe directory");

        Set<String> allRecipeIds = new HashSet<>();
        Set<String> vanillaConditionalRecipes = Set.of(
                "dragon_bow",
                "dragon_crossbow",
                "dragon_shield",
                "dragon_trident",
                "upgraded_dragon_chestplate"
        );
        Map<String, String> expectedNetheriteExtIngredients = Map.of(
                "dragon_bow", "netherite_ext:netherite_bow",
                "dragon_crossbow", "netherite_ext:netherite_crossbow",
                "dragon_shield", "netherite_ext:netherite_shield",
                "dragon_trident", "netherite_ext:netherite_trident",
                "upgraded_dragon_chestplate", "netherite_ext:netherite_elytra"
        );

        try (Stream<Path> files = Files.walk(recipeDir)) {
            List<Path> recipeFiles = files.filter(p -> p.toString().endsWith(".json")).toList();
            assertEquals(26, recipeFiles.size(), "Expected 21 base recipes + 5 netherite_ext compat recipes");

            for (Path file : recipeFiles) {
                String rel = recipeDir.relativize(file).toString().replace('\\', '/').replace(".json", "");
                allRecipeIds.add("dragonloot:" + rel);

                JsonObject json = parseJson(file);
                String type = json.get("type").getAsString();
                if (rel.startsWith("compat/netherite_ext/")) {
                    String shortName = rel.substring("compat/netherite_ext/".length());
                    assertTrue(expectedNetheriteExtIngredients.containsKey(shortName),
                            () -> "Unexpected netherite_ext compat recipe: " + rel);
                    assertEquals("minecraft:smithing_transform", type);
                    assertEquals("dragonloot:dragon_upgrade_smithing_template", json.get("template").getAsString());
                    assertRegisteredItem(json.getAsJsonObject("result").get("id").getAsString(), file);

                    JsonArray conditions = json.getAsJsonArray("neoforge:conditions");
                    assertNotNull(conditions, () -> "Missing neoforge:conditions in " + file);
                    JsonObject cond = conditions.get(0).getAsJsonObject();
                    assertEquals("neoforge:mod_loaded", cond.get("type").getAsString());
                    assertEquals("netherite_ext", cond.get("modid").getAsString());

                    String expectedExtItem = expectedNetheriteExtIngredients.get(shortName);
                    if ("upgraded_dragon_chestplate".equals(shortName)) {
                        assertEquals("dragonloot:dragon_chestplate", json.get("base").getAsString());
                        assertEquals(expectedExtItem, json.get("addition").getAsString());
                    } else {
                        assertEquals(expectedExtItem, json.get("base").getAsString());
                        assertEquals("dragonloot:dragon_scale", json.get("addition").getAsString());
                    }
                } else if ("minecraft:smithing_transform".equals(type)) {
                    assertEquals("dragonloot:dragon_upgrade_smithing_template",
                            json.get("template").getAsString(),
                            () -> "Smithing recipe should use dragon_upgrade_smithing_template: " + file);
                    assertRegisteredItem(json.get("base").getAsString(), file);
                    assertRegisteredItem(json.get("addition").getAsString(), file);
                    assertRegisteredItem(json.getAsJsonObject("result").get("id").getAsString(), file);

                    if (vanillaConditionalRecipes.contains(rel)) {
                        JsonArray conditions = json.getAsJsonArray("neoforge:conditions");
                        assertNotNull(conditions, () -> "Expected not(mod_loaded) condition on fallback recipe " + file);
                        JsonObject cond = conditions.get(0).getAsJsonObject();
                        assertEquals("neoforge:not", cond.get("type").getAsString());
                        JsonObject inner = cond.getAsJsonObject("value");
                        assertEquals("neoforge:mod_loaded", inner.get("type").getAsString());
                        assertEquals("netherite_ext", inner.get("modid").getAsString());
                    }
                } else if ("minecraft:crafting_shaped".equals(type)) {
                    assertEquals("dragon_upgrade_smithing_template", rel);
                    JsonObject result = json.getAsJsonObject("result");
                    assertRegisteredItem(result.get("id").getAsString(), file);
                    assertEquals(2, result.get("count").getAsInt());
                    for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject("key").entrySet()) {
                        assertRegisteredItem(entry.getValue().getAsString(), file);
                    }
                } else {
                    fail("Unexpected recipe type " + type + " in " + file);
                }
            }
        }

        // Verify 100% recipe unlock coverage across all advancements
        Path advDir = RESOURCES_ROOT.resolve("data/dragonloot/advancement");
        Set<String> unlockedRecipes = new HashSet<>();
        try (Stream<Path> files = Files.walk(advDir)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".json")).toList()) {
                JsonObject json = parseJson(file);
                if (json.has("rewards") && json.getAsJsonObject("rewards").has("recipes")) {
                    for (JsonElement element : json.getAsJsonObject("rewards").getAsJsonArray("recipes")) {
                        String id = element.getAsString();
                        assertTrue(allRecipeIds.contains(id),
                                () -> "Advancement " + file + " unlocks nonexistent recipe " + id);
                        unlockedRecipes.add(id);
                    }
                }
            }
        }

        assertEquals(allRecipeIds, unlockedRecipes,
                "Every dragonloot recipe (including netherite_ext compat recipes) must be unlocked by an advancement");
    }

    @Test
    void allTagsAreValidAndResolveDragonLootEntries() throws IOException {
        Path dataRoot = RESOURCES_ROOT.resolve("data");
        try (Stream<Path> files = Files.walk(dataRoot)) {
            List<Path> tagFiles = files
                    .filter(p -> p.toString().endsWith(".json"))
                    .filter(p -> p.toString().replace('\\', '/').contains("/tags/"))
                    .toList();
            assertFalse(tagFiles.isEmpty(), "Expected tag files");

            for (Path file : tagFiles) {
                JsonObject json = parseJson(file);
                JsonArray values = json.getAsJsonArray("values");
                assertNotNull(values, () -> "Tag missing 'values': " + file);
                boolean isBlockTag = file.toString().replace('\\', '/').contains("/tags/block/");

                for (JsonElement el : values) {
                    String entry = el.isJsonObject() ? el.getAsJsonObject().get("id").getAsString() : el.getAsString();
                    if (entry.startsWith("#")) {
                        continue;
                    }
                    if (isBlockTag) {
                        assertTrue(BuiltInRegistries.BLOCK.containsKey(Identifier.parse(entry)),
                                () -> "Unknown block in tag " + file + ": " + entry);
                    } else {
                        assertRegisteredItem(entry, file);
                    }
                }
            }
        }

        // Verify explosion_resistant tag contains all expected items
        JsonObject explosionTag = parseJson(RESOURCES_ROOT.resolve("data/dragonloot/tags/item/explosion_resistant.json"));
        Set<String> explosionItems = new HashSet<>();
        for (JsonElement el : explosionTag.getAsJsonArray("values")) {
            explosionItems.add(el.getAsString());
        }
        for (String expected : List.of(
                "dragonloot:dragon_scale",
                "dragonloot:dragon_helmet",
                "dragonloot:dragon_chestplate",
                "dragonloot:dragon_leggings",
                "dragonloot:dragon_boots",
                "dragonloot:upgraded_dragon_chestplate",
                "dragonloot:dragon_pickaxe",
                "dragonloot:dragon_shovel",
                "dragonloot:dragon_axe",
                "dragonloot:dragon_hoe",
                "dragonloot:dragon_sword",
                "dragonloot:dragon_spear",
                "dragonloot:dragon_mace",
                "dragonloot:dragon_bow",
                "dragonloot:dragon_crossbow",
                "dragonloot:dragon_trident",
                "dragonloot:dragon_shield",
                "dragonloot:dragon_fishing_rod",
                "dragonloot:dragon_shears",
                "dragonloot:dragon_anvil",
                "dragonloot:dragon_horse_armor"
        )) {
            assertTrue(explosionItems.contains(expected), () -> "Missing from explosion_resistant tag: " + expected);
        }

        // Verify repair tags include dragon_scale
        for (String repairTag : List.of("repairs_dragon_armor.json", "dragon_tool_materials.json")) {
            JsonObject tag = parseJson(RESOURCES_ROOT.resolve("data/dragonloot/tags/item/" + repairTag));
            assertEquals("dragonloot:dragon_scale", tag.getAsJsonArray("values").get(0).getAsString());
        }

        // Verify dragon_anvil is in minecraft:anvil block tag
        JsonObject anvilTag = parseJson(RESOURCES_ROOT.resolve("data/minecraft/tags/block/anvil.json"));
        boolean hasDragonAnvil = false;
        for (JsonElement el : anvilTag.getAsJsonArray("values")) {
            if ("dragonloot:dragon_anvil".equals(el.getAsString())) {
                hasDragonAnvil = true;
            }
        }
        assertTrue(hasDragonAnvil, "dragonloot:dragon_anvil must be in minecraft:anvil block tag");

        // Verify Dragon tool tier block tags rank strictly above Netherite
        JsonObject dragonIncorrect = parseJson(RESOURCES_ROOT.resolve("data/dragonloot/tags/block/incorrect_for_dragon_tool.json"));
        assertEquals(0, dragonIncorrect.getAsJsonArray("values").size(),
                "incorrect_for_dragon_tool must be empty by default so Dragon tools harvest above-netherite blocks");
        for (String lowerTier : List.of("netherite", "diamond", "iron", "stone", "gold", "wooden")) {
            JsonObject lowerIncorrect = parseJson(
                    RESOURCES_ROOT.resolve("data/minecraft/tags/block/incorrect_for_" + lowerTier + "_tool.json"));
            boolean blocksDragonOnly = false;
            for (JsonElement el : lowerIncorrect.getAsJsonArray("values")) {
                if ("#dragonloot:needs_dragon_tool".equals(el.getAsString())) {
                    blocksDragonOnly = true;
                }
            }
            assertTrue(blocksDragonOnly,
                    () -> "minecraft:incorrect_for_" + lowerTier + "_tool must include #dragonloot:needs_dragon_tool");
        }
    }

    @Test
    void blockLootTableDropsDragonAnvil() throws IOException {
        Path lootTable = RESOURCES_ROOT.resolve("data/dragonloot/loot_table/blocks/dragon_anvil.json");
        JsonObject json = parseJson(lootTable);
        assertEquals("minecraft:block", json.get("type").getAsString());
        JsonObject entry = json.getAsJsonArray("pools").get(0).getAsJsonObject()
                .getAsJsonArray("entries").get(0).getAsJsonObject();
        assertEquals("dragonloot:dragon_anvil", entry.get("name").getAsString());
    }

    @Test
    void allModelsClientItemsEquipmentTexturesAndAtlasesExist() throws IOException {
        Path assetsRoot = RESOURCES_ROOT.resolve("assets/dragonloot");

        // Every registered dragonloot item has both a 26.1.2 client item definition and a model JSON
        for (Identifier key : BuiltInRegistries.ITEM.keySet()) {
            if (DragonLoot.MOD_ID.equals(key.getNamespace())) {
                Path clientItemPath = assetsRoot.resolve("items/" + key.getPath() + ".json");
                assertTrue(Files.isRegularFile(clientItemPath), () -> "Missing client item definition for " + key);
                Path modelPath = assetsRoot.resolve("models/item/" + key.getPath() + ".json");
                assertTrue(Files.isRegularFile(modelPath), () -> "Missing item model for " + key);
            }
        }

        // Equipment definitions exist
        assertTrue(Files.isRegularFile(assetsRoot.resolve("equipment/dragon.json")));
        assertTrue(Files.isRegularFile(assetsRoot.resolve("equipment/dragon_winged.json")));

        // Every dragonloot:* texture referenced in any model JSON exists as a PNG
        try (Stream<Path> files = Files.walk(assetsRoot.resolve("models"))) {
            for (Path modelFile : files.filter(p -> p.toString().endsWith(".json")).toList()) {
                JsonObject json = parseJson(modelFile);
                if (!json.has("textures")) {
                    continue;
                }
                for (Map.Entry<String, JsonElement> tex : json.getAsJsonObject("textures").entrySet()) {
                    String ref = tex.getValue().getAsString();
                    if (ref.startsWith("dragonloot:")) {
                        String rel = ref.substring("dragonloot:".length());
                        Path png = assetsRoot.resolve("textures/" + rel + ".png");
                        assertTrue(Files.isRegularFile(png),
                                () -> "Missing texture " + png + " referenced by " + modelFile);
                    }
                }
            }
        }

        // Core entity, equipment, GUI slot, and custom renderer textures exist
        for (String requiredTexture : List.of(
                "textures/entity/dragon_helmet_3d.png",
                "textures/entity/dragon_trident.png",
                "textures/entity/dragon_shield_base_nopattern.png",
                "textures/entity/equipment/humanoid/dragon.png",
                "textures/entity/equipment/humanoid_baby/dragon.png",
                "textures/entity/equipment/humanoid_leggings/dragon.png",
                "textures/entity/equipment/horse_body/dragon.png",
                "textures/entity/equipment/wings/dragon.png",
                "textures/gui/sprites/container/slot/dragon_scale.png"
        )) {
            assertTrue(Files.isRegularFile(assetsRoot.resolve(requiredTexture)),
                    () -> "Missing required texture: " + requiredTexture);
        }

        // Shield atlas registers the dragon shield sprite
        JsonObject shieldAtlas = parseJson(RESOURCES_ROOT.resolve("assets/minecraft/atlases/shield_patterns.json"));
        boolean foundShieldSprite = false;
        for (JsonElement src : shieldAtlas.getAsJsonArray("sources")) {
            JsonObject obj = src.getAsJsonObject();
            if ("dragonloot:entity/dragon_shield_base_nopattern".equals(obj.get("resource").getAsString())) {
                foundShieldSprite = true;
            }
        }
        assertTrue(foundShieldSprite, "shield_patterns.json must include dragon_shield_base_nopattern");
    }

    @Test
    void localizationFilesAreValidAndPrimaryLocalesAreComplete() throws IOException {
        Path langDir = RESOURCES_ROOT.resolve("assets/dragonloot/lang");
        List<String> allLangs = List.of("en_us.json", "zh_cn.json", "ru_ru.json", "ko_kr.json", "pt_br.json");
        for (String lang : allLangs) {
            JsonObject json = parseJson(langDir.resolve(lang));
            assertFalse(json.isEmpty(), () -> "Empty lang file: " + lang);
            for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
                assertFalse(entry.getValue().getAsString().isBlank(),
                        () -> "Blank translation for key " + entry.getKey() + " in " + lang);
            }
        }

        for (String primary : List.of("en_us.json", "zh_cn.json")) {
            JsonObject json = parseJson(langDir.resolve(primary));

            for (Identifier key : BuiltInRegistries.ITEM.keySet()) {
                if (DragonLoot.MOD_ID.equals(key.getNamespace()) && !"dragon_anvil".equals(key.getPath())) {
                    String langKey = "item.dragonloot." + key.getPath();
                    assertTrue(json.has(langKey), () -> primary + " missing item key: " + langKey);
                }
            }
            assertTrue(json.has("block.dragonloot.dragon_anvil"), () -> primary + " missing block.dragonloot.dragon_anvil");
            assertTrue(json.has("entity.dragonloot.dragon_trident"), () -> primary + " missing entity.dragonloot.dragon_trident");
            assertTrue(json.has("itemGroup.dragonloot.dragonloot"), () -> primary + " missing creative tab key");
            assertTrue(json.has("dragonloot.advancements.dragon_armor.title"), () -> primary + " missing advancement title");
            assertTrue(json.has("dragonloot.advancements.dragon_armor.description"), () -> primary + " missing advancement description");
            assertTrue(json.has("text.autoconfig.dragonloot.title"), () -> primary + " missing config title");
            assertTrue(json.has("text.autoconfig.dragonloot.category.general"), () -> primary + " missing config category");

            for (String configKey : DragonLootConfig.SPEC.getSpec().valueMap().keySet()) {
                String optionKey = "text.autoconfig.dragonloot.option." + configKey;
                assertTrue(json.has(optionKey), () -> primary + " missing config translation key: " + optionKey);
            }
        }
    }

    private static JsonObject parseJson(Path path) throws IOException {
        assertTrue(Files.isRegularFile(path), () -> "Missing JSON file: " + path);
        return JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static void assertRegisteredItem(String itemId, Path sourceFile) {
        Identifier loc = Identifier.parse(itemId);
        assertTrue(BuiltInRegistries.ITEM.containsKey(loc),
                () -> "Unregistered item " + itemId + " referenced in " + sourceFile);
    }
}
