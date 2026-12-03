package net.dragonloot.test;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.dragonloot.config.DragonLootConfig;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class DragonLootResourcesAndDataTest {

    private static final Path RESOURCES_ROOT = Path.of(
            System.getProperty("dragonloot.resourcesDir", Path.of("src", "main", "resources").toString())
    );

    private static final List<String> ALL_DRAGON_ITEM_IDS = List.of(
            "dragon_scale",
            "dragon_anvil",
            "dragon_horse_armor",
            "dragon_helmet",
            "dragon_chestplate",
            "dragon_leggings",
            "dragon_boots",
            "upgraded_dragon_chestplate",
            "dragon_pickaxe",
            "dragon_axe",
            "dragon_shovel",
            "dragon_hoe",
            "dragon_sword",
            "dragon_bow",
            "dragon_crossbow",
            "dragon_trident",
            "dragon_shield"
    );

    @Test
    void allRecipesAreValidAndCoveredByAdvancements() throws IOException {
        Path recipeDir = RESOURCES_ROOT.resolve("data/dragonloot/recipes");
        assertTrue(Files.isDirectory(recipeDir), "Missing recipes directory");

        Map<String, String> expectedNetheritePlusIngredients = Map.of(
                "dragon_bow", "netherite_plus:netherite_bow",
                "dragon_crossbow", "netherite_plus:netherite_crossbow",
                "dragon_horse_armor", "netherite_plus:netherite_horse_armor",
                "dragon_shield", "netherite_plus:netherite_shield",
                "dragon_trident", "netherite_plus:netherite_trident",
                "upgraded_dragon_chestplate", "netherite_plus:netherite_elytra"
        );

        Set<String> allRecipeIds = new HashSet<>();
        try (Stream<Path> files = Files.walk(recipeDir)) {
            List<Path> recipeFiles = files.filter(p -> p.toString().endsWith(".json")).collect(Collectors.toList());
            assertEquals(16, recipeFiles.size(), "Expected 16 smithing recipes");

            for (Path file : recipeFiles) {
                String rel = recipeDir.relativize(file).toString().replace('\\', '/').replace(".json", "");
                allRecipeIds.add("dragonloot:" + rel);

                JsonObject json = parseJson(file);
                String type = json.get("type").getAsString();
                if (expectedNetheritePlusIngredients.containsKey(rel)) {
                    assertEquals("forge:conditional", type, () -> "Expected forge:conditional in " + file);
                    JsonArray recipes = json.getAsJsonArray("recipes");
                    assertEquals(2, recipes.size(), () -> "Expected 2 conditional branches in " + file);

                    JsonObject compatBranch = recipes.get(0).getAsJsonObject();
                    JsonObject compatCond = compatBranch.getAsJsonArray("conditions").get(0).getAsJsonObject();
                    assertEquals("forge:mod_loaded", compatCond.get("type").getAsString());
                    assertEquals("netherite_plus", compatCond.get("modid").getAsString());

                    JsonObject compatRecipe = compatBranch.getAsJsonObject("recipe");
                    assertEquals("minecraft:smithing", compatRecipe.get("type").getAsString());
                    String expectedCompatItem = expectedNetheritePlusIngredients.get(rel);
                    if ("upgraded_dragon_chestplate".equals(rel)) {
                        assertEquals("dragonloot:dragon_chestplate", compatRecipe.getAsJsonObject("base").get("item").getAsString());
                        assertEquals(expectedCompatItem, compatRecipe.getAsJsonObject("addition").get("item").getAsString());
                    } else {
                        assertEquals(expectedCompatItem, compatRecipe.getAsJsonObject("base").get("item").getAsString());
                        assertEquals("dragonloot:dragon_scale", compatRecipe.getAsJsonObject("addition").get("item").getAsString());
                    }
                    assertEquals("dragonloot:" + rel, compatRecipe.getAsJsonObject("result").get("item").getAsString());

                    JsonObject vanillaBranch = recipes.get(1).getAsJsonObject();
                    JsonObject vanillaCond = vanillaBranch.getAsJsonArray("conditions").get(0).getAsJsonObject();
                    assertEquals("forge:not", vanillaCond.get("type").getAsString());
                    JsonObject innerCond = vanillaCond.getAsJsonObject("value");
                    assertEquals("forge:mod_loaded", innerCond.get("type").getAsString());
                    assertEquals("netherite_plus", innerCond.get("modid").getAsString());

                    JsonObject vanillaRecipe = vanillaBranch.getAsJsonObject("recipe");
                    assertEquals("minecraft:smithing", vanillaRecipe.get("type").getAsString());
                    assertEquals("dragonloot:" + rel, vanillaRecipe.getAsJsonObject("result").get("item").getAsString());
                } else {
                    assertEquals("minecraft:smithing", type, () -> "Unexpected recipe type in " + file);
                    assertNotNull(json.getAsJsonObject("base").get("item"));
                    assertNotNull(json.getAsJsonObject("addition").get("item"));
                    assertEquals("dragonloot:" + rel, json.getAsJsonObject("result").get("item").getAsString());
                }
            }
        }

        Path advDir = RESOURCES_ROOT.resolve("data/dragonloot/advancements");
        Set<String> unlockedRecipes = new HashSet<>();
        try (Stream<Path> files = Files.walk(advDir)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".json")).collect(Collectors.toList())) {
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
                "Every dragonloot recipe must be unlocked by an advancement");
    }

    @Test
    void tagsAndLootTablesAreValid() throws IOException {
        JsonObject explosionTag = parseJson(RESOURCES_ROOT.resolve("data/dragonloot/tags/items/explosion_resistant.json"));
        Set<String> explosionItems = new HashSet<>();
        for (JsonElement el : explosionTag.getAsJsonArray("values")) {
            explosionItems.add(el.getAsString());
        }
        for (String item : ALL_DRAGON_ITEM_IDS) {
            assertTrue(explosionItems.contains("dragonloot:" + item),
                    () -> "Missing from explosion_resistant tag: dragonloot:" + item);
        }

        JsonObject anvilTag = parseJson(RESOURCES_ROOT.resolve("data/minecraft/tags/blocks/anvil.json"));
        boolean hasDragonAnvil = false;
        for (JsonElement el : anvilTag.getAsJsonArray("values")) {
            if ("dragonloot:dragon_anvil".equals(el.getAsString())) {
                hasDragonAnvil = true;
            }
        }
        assertTrue(hasDragonAnvil, "dragonloot:dragon_anvil must be in minecraft:anvil block tag");

        JsonObject lootTable = parseJson(RESOURCES_ROOT.resolve("data/dragonloot/loot_tables/blocks/dragon_anvil.json"));
        assertEquals("minecraft:block", lootTable.get("type").getAsString());
        JsonObject entry = lootTable.getAsJsonArray("pools").get(0).getAsJsonObject()
                .getAsJsonArray("entries").get(0).getAsJsonObject();
        assertEquals("dragonloot:dragon_anvil", entry.get("name").getAsString());
    }

    @Test
    void allModelsAndTexturesExist() throws IOException {
        Path assetsRoot = RESOURCES_ROOT.resolve("assets/dragonloot");

        for (String itemId : ALL_DRAGON_ITEM_IDS) {
            Path modelPath = assetsRoot.resolve("models/item/" + itemId + ".json");
            assertTrue(Files.isRegularFile(modelPath), () -> "Missing item model for dragonloot:" + itemId);
        }

        try (Stream<Path> files = Files.walk(assetsRoot.resolve("models"))) {
            for (Path modelFile : files.filter(p -> p.toString().endsWith(".json")).collect(Collectors.toList())) {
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

        for (String requiredTexture : List.of(
                "assets/dragonloot/textures/entity/dragon_helmet_3d.png",
                "assets/dragonloot/textures/entity/dragon_elytra.png",
                "assets/dragonloot/textures/entity/dragon_trident.png",
                "assets/dragonloot/textures/entity/dragon_shield_base_nopattern.png",
                "assets/minecraft/textures/entity/horse/armor/horse_armor_dragon.png",
                "assets/minecraft/textures/models/armor/dragon_layer_1.png",
                "assets/minecraft/textures/models/armor/dragon_layer_2.png"
        )) {
            assertTrue(Files.isRegularFile(RESOURCES_ROOT.resolve(requiredTexture)),
                    () -> "Missing required texture: " + requiredTexture);
        }
    }

    @Test
    void localizationFilesAreValidAndPrimaryLocalesAreComplete() throws IOException {
        Path langDir = RESOURCES_ROOT.resolve("assets/dragonloot/lang");
        List<String> allLangs = List.of("en_us.json", "zh_cn.json", "ru_ru.json", "ko_kr.json", "pt_br.json");
        for (String lang : allLangs) {
            JsonObject json = parseJson(langDir.resolve(lang));
            assertFalse(json.size() == 0, () -> "Empty lang file: " + lang);
            for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
                assertFalse(entry.getValue().getAsString().isBlank(),
                        () -> "Blank translation for key " + entry.getKey() + " in " + lang);
            }
        }

        for (String primary : List.of("en_us.json", "zh_cn.json")) {
            JsonObject json = parseJson(langDir.resolve(primary));

            for (String itemId : ALL_DRAGON_ITEM_IDS) {
                if ("dragon_anvil".equals(itemId)) {
                    continue;
                }
                String langKey = "item.dragonloot." + itemId;
                assertTrue(json.has(langKey), () -> primary + " missing item key: " + langKey);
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

    @SuppressWarnings("deprecation")
    private static JsonObject parseJson(Path path) throws IOException {
        assertTrue(Files.isRegularFile(path), () -> "Missing JSON file: " + path);
        return new JsonParser().parse(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
    }
}
