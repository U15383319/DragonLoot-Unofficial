package net.dragonloot.client;

import net.dragonloot.DragonLoot;
import net.dragonloot.client.render.DragonHelmetModel;
import net.dragonloot.client.render.DragonShieldSpecialRenderer;
import net.dragonloot.client.render.DragonTridentRenderer;
import net.dragonloot.client.render.DragonTridentSpecialRenderer;
import net.dragonloot.client.screen.DragonAnvilScreen;
import net.dragonloot.init.ModEntities;
import net.dragonloot.init.ModItems;
import net.dragonloot.init.ModMenus;
import net.dragonloot.item.DragonHelmetItem;
import net.minecraft.client.model.Model;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterSpecialModelRendererEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@EventBusSubscriber(modid = DragonLoot.MOD_ID, value = Dist.CLIENT)
public final class DragonLootClient {
    private DragonLootClient() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        NeoForge.EVENT_BUS.addListener(DragonLootClient::onComputeFovModifier);

        if (ModList.get().isLoaded("cloth_config")) {
            ModList.get().getModContainerById(DragonLoot.MOD_ID).orElseThrow()
                    .registerExtensionPoint(IConfigScreenFactory.class,
                            (container, parent) -> DragonLootConfigScreen.create(parent));
        }
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.DRAGON_ANVIL.get(), DragonAnvilScreen::new);
    }

    @SubscribeEvent
    public static void registerItemExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private DragonHelmetModel model;

            @Override
            public Model getHumanoidArmorModel(ItemStack stack, EquipmentClientInfo.LayerType layerType, Model original) {
                if (layerType != EquipmentClientInfo.LayerType.HUMANOID) {
                    return original;
                }
                if (model == null) {
                    model = new DragonHelmetModel();
                }
                return model;
            }

            @Override
            public Identifier getArmorTexture(ItemStack stack, EquipmentClientInfo.LayerType type,
                                              EquipmentClientInfo.Layer layer, Identifier _default) {
                return type == EquipmentClientInfo.LayerType.HUMANOID ? DragonHelmetItem.TEXTURE : _default;
            }
        }, ModItems.DRAGON_HELMET);
    }

    @SubscribeEvent
    public static void registerSpecialModels(RegisterSpecialModelRendererEvent event) {
        event.register(DragonLoot.id("dragon_shield"), DragonShieldSpecialRenderer.Unbaked.MAP_CODEC);
        event.register(DragonLoot.id("dragon_trident"), DragonTridentSpecialRenderer.Unbaked.MAP_CODEC);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.DRAGON_TRIDENT.get(), DragonTridentRenderer::new);
    }

    private static void onComputeFovModifier(ComputeFovModifierEvent event) {
        Player player = event.getPlayer();
        if (!player.isUsingItem() || !player.getUseItem().is(ModItems.DRAGON_BOW.get())) {
            return;
        }
        float drawProgress = player.getTicksUsingItem() / 20.0F;
        drawProgress = drawProgress > 1.0F ? 1.0F : drawProgress * drawProgress;
        float fov = event.getFovModifier() * (1.0F - drawProgress * 0.15F);
        event.setNewFovModifier(Mth.lerp(event.getFovScale(), 1.0F, fov));
    }
}
