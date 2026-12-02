package net.dragonloot.gametest;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import net.dragonloot.DragonLoot;
import net.dragonloot.init.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;

@EventBusSubscriber(modid = DragonLootGameTestMod.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public final class DragonLootClientSmokeTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static int stage;
    private static int ticks;
    private static float idleBowFov;
    private static float dragonBowAimFov;

    private DragonLootClientSmokeTest() {
    }

    @EventBusSubscriber(modid = DragonLootGameTestMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Setup {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            if (Boolean.getBoolean("dragonloot.verifyClient")) {
                event.enqueueWork(() -> {
                    Minecraft client = Minecraft.getInstance();
                    client.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0D);
                    client.options.pauseOnLostFocus = false;
                    GLFW.glfwIconifyWindow(client.getWindow().getWindow());
                });
            }
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!Boolean.getBoolean("dragonloot.verifyClient") || stage == 99) {
            return;
        }
        try {
            runStage(Minecraft.getInstance());
        } catch (Throwable error) {
            LOGGER.error("Client verification failed at stage {}", stage, error);
            stage = 99;
            Minecraft.getInstance().execute(Minecraft.getInstance()::stop);
            throw new RuntimeException(error);
        }
    }

    private static void runStage(Minecraft client) throws Exception {
        ticks++;
        if (stage == 0 && client.screen instanceof TitleScreen && client.getOverlay() == null && ticks > 40) {
            client.options.renderDistance().set(2);
            client.options.guiScale().set(2);
            client.options.pauseOnLostFocus = false;
            stage = 1;
            ticks = 0;
            LevelSettings settings = new LevelSettings(
                    "DragonLoot client verification",
                    GameType.CREATIVE,
                    false,
                    Difficulty.PEACEFUL,
                    true,
                    new GameRules(),
                    WorldDataConfiguration.DEFAULT
            );
            client.createWorldOpenFlows().createFreshLevel(
                    "dragonloot-client-check-" + System.currentTimeMillis(),
                    settings,
                    new WorldOptions(12345L, false, false),
                    WorldPresets::createNormalWorldDimensions,
                    client.screen
            );
        } else if (stage == 1 && client.level != null && client.player != null && ticks > 60) {
            verifyModelsAndTextures(client);
            setPlayerHands(client, new ItemStack(ModItems.DRAGON_BOW.get()), new ItemStack(Items.SHIELD));
            stage = 2;
            ticks = 0;
        } else if (stage == 2 && ticks > 15) {
            LocalPlayer player = client.player;
            idleBowFov = player.getFieldOfViewModifier();
            assertEqualsEnum("RENDER_BOTH_HANDS", evalHands(player), "Idle Dragon Bow should render both hands");

            // Draw Dragon Bow in main hand
            client.options.keyUse.setDown(true);
            player.startUsingItem(InteractionHand.MAIN_HAND);
            client.getSingleplayerServer().execute(() -> {
                var sp = client.getSingleplayerServer().getPlayerList().getPlayer(player.getUUID());
                if (sp != null) {
                    sp.startUsingItem(InteractionHand.MAIN_HAND);
                }
            });
            stage = 3;
            ticks = 0;
        } else if (stage == 3 && ticks > 25) {
            LocalPlayer player = client.player;
            if (!player.isUsingItem() || !player.getUseItem().is(ModItems.DRAGON_BOW.get())) {
                throw new IllegalStateException("Player must still be drawing Dragon Bow");
            }
            dragonBowAimFov = player.getFieldOfViewModifier();
            float expectedRatio = 0.85F;
            float actualRatio = dragonBowAimFov / idleBowFov;
            if (Math.abs(actualRatio - expectedRatio) > 0.02F) {
                throw new IllegalStateException("Dragon Bow FOV zoom mismatch: idle=" + idleBowFov
                        + ", aiming=" + dragonBowAimFov + ", ratio=" + actualRatio);
            }
            assertEqualsEnum("RENDER_MAIN_HAND_ONLY", evalHands(player),
                    "Aiming Dragon Bow in main hand must hide offhand");
            capture(client, "dragon-bow-aiming");

            // Stop using and compare with vanilla bow at full draw
            client.options.keyUse.setDown(false);
            player.stopUsingItem();
            setPlayerHands(client, new ItemStack(Items.BOW), new ItemStack(Items.SHIELD));
            stage = 4;
            ticks = 0;
        } else if (stage == 4 && ticks > 10) {
            LocalPlayer player = client.player;
            client.options.keyUse.setDown(true);
            player.startUsingItem(InteractionHand.MAIN_HAND);
            client.getSingleplayerServer().execute(() -> {
                var sp = client.getSingleplayerServer().getPlayerList().getPlayer(player.getUUID());
                if (sp != null) {
                    sp.startUsingItem(InteractionHand.MAIN_HAND);
                }
            });
            stage = 5;
            ticks = 0;
        } else if (stage == 5 && ticks > 25) {
            LocalPlayer player = client.player;
            float vanillaBowAimFov = player.getFieldOfViewModifier();
            if (Math.abs(dragonBowAimFov - vanillaBowAimFov) > 0.005F) {
                throw new IllegalStateException("Dragon Bow FOV (" + dragonBowAimFov
                        + ") must match vanilla Bow FOV (" + vanillaBowAimFov + ")");
            }
            client.options.keyUse.setDown(false);
            player.stopUsingItem();

            // Test offhand Dragon Bow hiding main hand
            setPlayerHands(client, new ItemStack(ModItems.DRAGON_SWORD.get()), new ItemStack(ModItems.DRAGON_BOW.get()));
            stage = 6;
            ticks = 0;
        } else if (stage == 6 && ticks > 10) {
            LocalPlayer player = client.player;
            player.startUsingItem(InteractionHand.OFF_HAND);
            assertEqualsEnum("RENDER_OFF_HAND_ONLY", evalHands(player),
                    "Aiming Dragon Bow in offhand must hide main hand");
            player.stopUsingItem();

            // Test uncharged vs charged Dragon Crossbow offhand hiding
            ItemStack uncharged = new ItemStack(ModItems.DRAGON_CROSSBOW.get());
            setPlayerHands(client, uncharged, new ItemStack(Items.SHIELD));
            stage = 7;
            ticks = 0;
        } else if (stage == 7 && ticks > 10) {
            LocalPlayer player = client.player;
            assertEqualsEnum("RENDER_BOTH_HANDS", evalHands(player),
                    "Uncharged Dragon Crossbow must render both hands");

            ItemStack charged = new ItemStack(ModItems.DRAGON_CROSSBOW.get());
            charged.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(new ItemStack(Items.ARROW)));
            setPlayerHands(client, charged, new ItemStack(Items.SHIELD));
            stage = 8;
            ticks = 0;
        } else if (stage == 8 && ticks > 15) {
            LocalPlayer player = client.player;
            assertEqualsEnum("RENDER_MAIN_HAND_ONLY", evalHands(player),
                    "Charged Dragon Crossbow in main hand must hide offhand");
            capture(client, "dragon-crossbow-charged");

            // Hold Dragon Mace and capture screenshot
            setPlayerHands(client, new ItemStack(ModItems.DRAGON_MACE.get()), ItemStack.EMPTY);
            stage = 9;
            ticks = 0;
        } else if (stage == 9 && ticks > 15) {
            capture(client, "dragon-mace-held");
            LOGGER.info("PORT_CLIENT_VERIFICATION_PASSED: fov-zoom={}, offhand-hiding, models, shield-atlas, mace-render",
                    dragonBowAimFov);
            stage = 99;
            client.execute(client::stop);
        }

        if (ticks > 2400) {
            throw new IllegalStateException("Client verification timed out at stage " + stage);
        }
    }

    private static void setPlayerHands(Minecraft client, ItemStack mainHand, ItemStack offHand) {
        LocalPlayer clientPlayer = client.player;
        clientPlayer.setItemInHand(InteractionHand.MAIN_HAND, mainHand.copy());
        clientPlayer.setItemInHand(InteractionHand.OFF_HAND, offHand.copy());
        client.getSingleplayerServer().execute(() -> {
            var sp = client.getSingleplayerServer().getPlayerList().getPlayer(clientPlayer.getUUID());
            if (sp != null) {
                sp.setItemInHand(InteractionHand.MAIN_HAND, mainHand.copy());
                sp.setItemInHand(InteractionHand.OFF_HAND, offHand.copy());
                sp.inventoryMenu.broadcastChanges();
            }
        });
    }

    private static Object evalHands(LocalPlayer player) throws Exception {
        Method method = ItemInHandRenderer.class.getDeclaredMethod("evaluateWhichHandsToRender", LocalPlayer.class);
        method.setAccessible(true);
        return method.invoke(null, player);
    }

    private static void assertEqualsEnum(String expectedName, Object actualEnum, String message) {
        if (actualEnum == null || !expectedName.equals(actualEnum.toString())) {
            throw new IllegalStateException(message + " (expected " + expectedName + ", got " + actualEnum + ")");
        }
    }

    private static void verifyModelsAndTextures(Minecraft client) {
        ItemStack trident = new ItemStack(ModItems.DRAGON_TRIDENT.get());
        BakedModel tridentModel = client.getItemRenderer().getModel(trident, client.level, client.player, 0);
        for (ItemDisplayContext ctx : new ItemDisplayContext[]{
                ItemDisplayContext.GUI, ItemDisplayContext.GROUND, ItemDisplayContext.FIXED}) {
            if (tridentModel.applyTransform(ctx, new PoseStack(), false).isCustomRenderer()) {
                throw new IllegalStateException("Trident inventory model must stay 2D: " + ctx);
            }
        }
        for (ItemDisplayContext ctx : new ItemDisplayContext[]{
                ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, ItemDisplayContext.FIRST_PERSON_LEFT_HAND,
                ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, ItemDisplayContext.THIRD_PERSON_LEFT_HAND}) {
            if (!tridentModel.applyTransform(ctx, new PoseStack(), false).isCustomRenderer()) {
                throw new IllegalStateException("Trident held model must use 3D renderer: " + ctx);
            }
        }

        BakedModel maceModel = client.getItemRenderer().getModel(new ItemStack(ModItems.DRAGON_MACE.get()), client.level, client.player, 0);
        if (maceModel == client.getModelManager().getMissingModel()) {
            throw new IllegalStateException("Dragon Mace resolved to missing model");
        }

        var shieldSprite = DragonLoot.id("entity/dragon_shield_base_nopattern");
        if (!client.getTextureAtlas(Sheets.SHIELD_SHEET).apply(shieldSprite).contents().name().equals(shieldSprite)) {
            throw new IllegalStateException("Dragon shield sprite not found in SHIELD_SHEET atlas");
        }
    }

    private static void capture(Minecraft client, String name) throws Exception {
        Path folder = client.gameDirectory.toPath().resolve("screenshots/client-verification");
        Files.createDirectories(folder);
        try (NativeImage screenshot = Screenshot.takeScreenshot(client.getMainRenderTarget())) {
            screenshot.writeToFile(folder.resolve(name + ".png"));
        }
    }
}
