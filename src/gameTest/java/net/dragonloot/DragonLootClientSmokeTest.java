package net.dragonloot;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.api.constants.RecipeTypes;
import net.minecraft.client.gui.screens.inventory.SmithingScreen;
import net.dragonloot.init.ModItems;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.DataPackConfig;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = DragonLoot.MOD_ID, value = Dist.CLIENT)
public class DragonLootClientSmokeTest {
    private static int stage;
    private static int ticks;
    private static float idleBowFov;
    private static float dragonBowAimFov;

    @Mod.EventBusSubscriber(modid = DragonLoot.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class Setup {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            if (Boolean.getBoolean("dragonloot.verifyClient")) {
                event.enqueueWork(() -> {
                    Minecraft client = Minecraft.getInstance();
                    client.options.setSoundCategoryVolume(SoundSource.MASTER, 0.0F);
                    client.getSoundManager().updateSourceVolume(SoundSource.MASTER, 0.0F);
                    client.options.pauseOnLostFocus = false;
                    GLFW.glfwIconifyWindow(client.getWindow().getWindow());
                });
            }
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) throws Exception {
        if (!Boolean.getBoolean("dragonloot.verifyClient") || event.phase != TickEvent.Phase.END || stage == 8) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        ticks++;
        if (stage == 0 && client.screen instanceof TitleScreen && client.getOverlay() == null && ticks > 60) {
            client.options.renderDistance().set(2);
            client.options.guiScale().set(2);
            client.options.pauseOnLostFocus = false;
            var registry = RegistryAccess.builtinCopy();
            stage = 1;
            ticks = 0;
            client.createWorldOpenFlows().createFreshLevel("dragonloot-port-check-" + System.currentTimeMillis(),
                    new LevelSettings("DragonLoot port verification", GameType.CREATIVE, false, Difficulty.PEACEFUL,
                            false, new GameRules(), DataPackConfig.DEFAULT),
                    registry, WorldPresets.createNormalWorldFromPreset(registry, 12345L, false, false));
        } else if (stage == 1 && client.level != null && client.player != null && ticks > 100) {
            verifyModels(client);
            client.getSingleplayerServer().execute(() -> {
                var player = client.getSingleplayerServer().getPlayerList().getPlayer(client.player.getUUID());
                player.getInventory().clearContent();
                player.getInventory().setItem(0, new ItemStack(ModItems.DRAGON_TRIDENT.get()));
                player.getInventory().setItem(1, new ItemStack(ModItems.DRAGON_SWORD.get()));
                player.getInventory().setItem(2, new ItemStack(ModItems.DRAGON_SHIELD.get()));
                int index = 3;
                for (var item : ForgeRegistries.ITEMS.getValues().stream()
                        .filter(item -> ForgeRegistries.ITEMS.getKey(item).getNamespace().equals(DragonLoot.MOD_ID))
                        .filter(item -> item != ModItems.DRAGON_TRIDENT.get() && item != ModItems.DRAGON_SWORD.get()
                                && item != ModItems.DRAGON_SHIELD.get())
                        .sorted(Comparator.comparing(item -> ForgeRegistries.ITEMS.getKey(item).toString())).toList()) {
                    player.getInventory().setItem(index++, new ItemStack(item));
                }
                player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(ModItems.DRAGON_SHIELD.get()));
                player.inventoryMenu.broadcastChanges();
            });
            stage = 2;
            ticks = 0;
        } else if (stage == 2 && ticks > 60) {
            client.setScreen(new InventoryScreen(client.player));
            stage = 3;
            ticks = 0;
        } else if (stage == 3 && ticks > 40) {
            capture(client, "inventory");
            client.getSingleplayerServer().execute(() -> {
                var player = client.getSingleplayerServer().getPlayerList().getPlayer(client.player.getUUID());
                var pos = player.blockPosition().east();
                player.level.setBlock(pos, Blocks.SMITHING_TABLE.defaultBlockState(), 3);
                player.openMenu(Blocks.SMITHING_TABLE.defaultBlockState().getMenuProvider(player.level, pos));
                player.containerMenu.getSlot(0).set(new ItemStack(Items.NETHERITE_SWORD));
                player.containerMenu.getSlot(1).set(new ItemStack(ModItems.DRAGON_SCALE.get()));
                player.containerMenu.broadcastChanges();
            });
            stage = 4;
            ticks = 0;
        } else if (stage == 4 && client.screen instanceof SmithingScreen && ticks > 60) {
            capture(client, "smithing");
            if (client.player.containerMenu.getSlot(2).getItem().getItem() != ModItems.DRAGON_SWORD.get()) {
                throw new IllegalStateException("The vanilla smithing screen must show the dragon sword result");
            }
            if (JeiProbe.runtime == null || JeiProbe.runtime.getRecipeManager().createRecipeLookup(RecipeTypes.SMITHING)
                    .get().filter(recipe -> recipe.getId().getNamespace().equals(DragonLoot.MOD_ID)).count() != 16) {
                throw new IllegalStateException("JEI must display all 16 dragon recipes in its vanilla smithing category");
            }
            JeiProbe.runtime.getRecipesGui().showTypes(List.of(RecipeTypes.SMITHING));
            stage = 9;
            ticks = 0;
        } else if (stage == 9 && ticks > 40) {
            capture(client, "jei-upgrades");
            client.player.closeContainer();
            client.setScreen(null);
            stage = 5;
            ticks = 0;
        } else if (stage == 5 && ticks > 50) {
            capture(client, "trident-held");
            client.options.keyUse.setDown(true);
            client.player.startUsingItem(InteractionHand.MAIN_HAND);
            client.getSingleplayerServer().execute(() ->
                    client.getSingleplayerServer().getPlayerList().getPlayer(client.player.getUUID())
                            .startUsingItem(InteractionHand.MAIN_HAND));
            stage = 6;
            ticks = 0;
        } else if (stage == 6 && ticks > 30) {
            if (!client.player.isUsingItem()) {
                throw new IllegalStateException("Trident use animation must remain active");
            }
            verifyModels(client);
            capture(client, "trident-throwing");
            client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            stage = 7;
            ticks = 0;
        } else if (stage == 7 && ticks > 30) {
            capture(client, "trident-third-person");
            client.options.keyUse.setDown(false);
            client.player.stopUsingItem();
            client.options.setCameraType(CameraType.FIRST_PERSON);
            setPlayerHands(client, new ItemStack(ModItems.DRAGON_BOW.get()), new ItemStack(Items.SHIELD));
            stage = 10;
            ticks = 0;
        } else if (stage == 10 && ticks > 15) {
            LocalPlayer player = client.player;
            idleBowFov = player.getFieldOfViewModifier();
            assertEqualsEnum("RENDER_BOTH_HANDS", evalHands(player), "Idle Dragon Bow should render both hands");

            client.options.keyUse.setDown(true);
            player.startUsingItem(InteractionHand.MAIN_HAND);
            client.getSingleplayerServer().execute(() -> {
                var sp = client.getSingleplayerServer().getPlayerList().getPlayer(player.getUUID());
                if (sp != null) {
                    sp.startUsingItem(InteractionHand.MAIN_HAND);
                }
            });
            stage = 11;
            ticks = 0;
        } else if (stage == 11 && ticks > 25) {
            LocalPlayer player = client.player;
            if (!player.isUsingItem() || !player.getUseItem().is(ModItems.DRAGON_BOW.get())) {
                throw new IllegalStateException("Player must still be drawing Dragon Bow");
            }
            dragonBowAimFov = player.getFieldOfViewModifier();
            float actualRatio = dragonBowAimFov / idleBowFov;
            if (Math.abs(actualRatio - 0.85F) > 0.02F) {
                throw new IllegalStateException("Dragon Bow FOV zoom mismatch: idle=" + idleBowFov
                        + ", aiming=" + dragonBowAimFov + ", ratio=" + actualRatio);
            }
            assertEqualsEnum("RENDER_MAIN_HAND_ONLY", evalHands(player),
                    "Aiming Dragon Bow in main hand must hide offhand");
            capture(client, "dragon-bow-aiming");

            client.options.keyUse.setDown(false);
            player.stopUsingItem();
            setPlayerHands(client, new ItemStack(Items.BOW), new ItemStack(Items.SHIELD));
            stage = 12;
            ticks = 0;
        } else if (stage == 12 && ticks > 10) {
            LocalPlayer player = client.player;
            client.options.keyUse.setDown(true);
            player.startUsingItem(InteractionHand.MAIN_HAND);
            client.getSingleplayerServer().execute(() -> {
                var sp = client.getSingleplayerServer().getPlayerList().getPlayer(player.getUUID());
                if (sp != null) {
                    sp.startUsingItem(InteractionHand.MAIN_HAND);
                }
            });
            stage = 13;
            ticks = 0;
        } else if (stage == 13 && ticks > 25) {
            LocalPlayer player = client.player;
            float vanillaBowAimFov = player.getFieldOfViewModifier();
            if (Math.abs(dragonBowAimFov - vanillaBowAimFov) > 0.005F) {
                throw new IllegalStateException("Dragon Bow FOV (" + dragonBowAimFov
                        + ") must match vanilla Bow FOV (" + vanillaBowAimFov + ")");
            }
            client.options.keyUse.setDown(false);
            player.stopUsingItem();

            setPlayerHands(client, new ItemStack(ModItems.DRAGON_SWORD.get()), new ItemStack(ModItems.DRAGON_BOW.get()));
            stage = 14;
            ticks = 0;
        } else if (stage == 14 && ticks > 10) {
            LocalPlayer player = client.player;
            player.startUsingItem(InteractionHand.OFF_HAND);
            assertEqualsEnum("RENDER_OFF_HAND_ONLY", evalHands(player),
                    "Aiming Dragon Bow in offhand must hide main hand");
            player.stopUsingItem();

            setPlayerHands(client, new ItemStack(ModItems.DRAGON_CROSSBOW.get()), new ItemStack(Items.SHIELD));
            stage = 15;
            ticks = 0;
        } else if (stage == 15 && ticks > 10) {
            LocalPlayer player = client.player;
            assertEqualsEnum("RENDER_BOTH_HANDS", evalHands(player),
                    "Uncharged Dragon Crossbow must render both hands");

            ItemStack charged = new ItemStack(ModItems.DRAGON_CROSSBOW.get());
            CrossbowItem.setCharged(charged, true);
            ListTag projectiles = new ListTag();
            projectiles.add(new ItemStack(Items.ARROW).save(new CompoundTag()));
            charged.getOrCreateTag().put("ChargedProjectiles", projectiles);
            setPlayerHands(client, charged, new ItemStack(Items.SHIELD));
            stage = 16;
            ticks = 0;
        } else if (stage == 16 && ticks > 15) {
            LocalPlayer player = client.player;
            assertEqualsEnum("RENDER_MAIN_HAND_ONLY", evalHands(player),
                    "Charged Dragon Crossbow in main hand must hide offhand");
            capture(client, "dragon-crossbow-charged");
            LogUtils.getLogger().info("PORT_CLIENT_VERIFICATION_PASSED: models, shield atlas, inventory, smithing, JEI, fov-zoom={}, offhand-hiding",
                    dragonBowAimFov);
            stage = 8;
            client.execute(client::stop);
        }
        if (ticks > 3600) {
            throw new IllegalStateException("Client port verification timed out at stage " + stage);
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
        Method method = ObfuscationReflectionHelper.findMethod(ItemInHandRenderer.class, "m_172914_", LocalPlayer.class);
        return method.invoke(null, player);
    }

    private static void assertEqualsEnum(String expectedName, Object actualEnum, String message) {
        if (actualEnum == null || !expectedName.equals(actualEnum.toString())) {
            throw new IllegalStateException(message + " (expected " + expectedName + ", got " + actualEnum + ")");
        }
    }

    private static void verifyModels(Minecraft client) {
        ItemStack trident = client.player.getMainHandItem().is(ModItems.DRAGON_TRIDENT.get())
                ? client.player.getMainHandItem() : new ItemStack(ModItems.DRAGON_TRIDENT.get());
        BakedModel model = client.getItemRenderer().getModel(trident, client.level, client.player, 0);
        for (var context : new ItemTransforms.TransformType[]{ItemTransforms.TransformType.GUI,
                ItemTransforms.TransformType.GROUND, ItemTransforms.TransformType.FIXED}) {
            if (model.applyTransform(context, new PoseStack(), false).isCustomRenderer()) {
                throw new IllegalStateException("Trident inventory model must stay 2D: " + context);
            }
        }
        for (var context : new ItemTransforms.TransformType[]{ItemTransforms.TransformType.FIRST_PERSON_RIGHT_HAND,
                ItemTransforms.TransformType.FIRST_PERSON_LEFT_HAND, ItemTransforms.TransformType.THIRD_PERSON_RIGHT_HAND,
                ItemTransforms.TransformType.THIRD_PERSON_LEFT_HAND}) {
            if (!model.applyTransform(context, new PoseStack(), false).isCustomRenderer()) {
                throw new IllegalStateException("Trident held model must use its 3D renderer: " + context);
            }
        }
        var texture = DragonLoot.id("entity/dragon_shield_base_nopattern");
        if (!client.getTextureAtlas(Sheets.SHIELD_SHEET).apply(texture).getName().equals(texture)) {
            throw new IllegalStateException("Dragon shield texture was not stitched");
        }
    }

    private static void capture(Minecraft client, String name) throws Exception {
        Path folder = client.gameDirectory.toPath().resolve("screenshots/port-verification");
        Files.createDirectories(folder);
        try (NativeImage screenshot = Screenshot.takeScreenshot(client.getMainRenderTarget())) {
            screenshot.writeToFile(folder.resolve(name + ".png"));
        }
    }

    @JeiPlugin
    public static class JeiProbe implements IModPlugin {
        private static IJeiRuntime runtime;

        @Override
        public ResourceLocation getPluginUid() {
            return DragonLoot.id("client_verification");
        }

        @Override
        public void onRuntimeAvailable(IJeiRuntime runtime) {
            JeiProbe.runtime = runtime;
        }
    }
}
