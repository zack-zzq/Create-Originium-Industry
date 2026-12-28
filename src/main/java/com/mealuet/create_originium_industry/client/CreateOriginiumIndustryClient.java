package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.DustMeterBlockEntity;
import com.mealuet.create_originium_industry.client.ponder.COIPonderPlugin;
import com.mealuet.create_originium_industry.compat.curios.RespiratorCurioRenderer;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIEntityTypes;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.item.ToolDrive;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.GrassColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Physical-client entry. Registers HUD / particle / tooltip listeners that
 * must not load on a dedicated server, plus Ponder scenes.
 */
@Mod(value = CreateOriginiumIndustry.MODID, dist = Dist.CLIENT)
public class CreateOriginiumIndustryClient {

    public CreateOriginiumIndustryClient(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::registerToolModels);
        modEventBus.addListener(WatchlightControls::register);
        modEventBus.addListener(RegisterColorHandlersEvent.Block.class, event ->
                event.register((state, level, pos, index) -> level == null || pos == null
                                ? GrassColor.getDefaultColor() : BiomeColors.getAverageGrassColor(level, pos),
                        COIBlocks.CONTAMINATED_GRASS.get()));
        modEventBus.addListener(RegisterColorHandlersEvent.Item.class, event ->
                event.register((stack, index) -> GrassColor.getDefaultColor(), COIBlocks.CONTAMINATED_GRASS.asItem()));
        modEventBus.addListener(RegisterClientExtensionsEvent.class, ToolRenderer::register);
        modEventBus.addListener(ModelEvent.RegisterAdditional.class, ToolRenderer::models);
        modEventBus.addListener(EntityRenderersEvent.AddLayers.class, WeaponLayer::register);
        modEventBus.addListener(ModelEvent.RegisterAdditional.class, event -> event.register(WatchlightBoltRenderer.BOLT));
        modEventBus.addListener(EntityRenderersEvent.RegisterRenderers.class, event ->
                event.registerEntityRenderer(COIEntityTypes.WATCHLIGHT_BOLT.get(), WatchlightBoltRenderer::new));
        modEventBus.addListener(ModelEvent.RegisterAdditional.class, CanisterLayer::registerModels);
        modEventBus.addListener(ModelEvent.RegisterAdditional.class, CoolingChamberRenderer::registerModels);
        modEventBus.addListener(ModelEvent.RegisterAdditional.class, DustMeterRenderer::registerModels);
        modEventBus.addListener(ModelEvent.RegisterAdditional.class, PowerCoreRenderer::registerModels);
        modEventBus.addListener(ModelEvent.RegisterAdditional.class, ReactorTankModel::registerModels);
        modEventBus.addListener(ModelEvent.BakingCompleted.class, ReactorTankModel::bake);
        modEventBus.addListener(EntityRenderersEvent.RegisterLayerDefinitions.class, InfectionModel::register);
        modEventBus.addListener(EntityRenderersEvent.RegisterLayerDefinitions.class, RuinSentinelRenderer::registerLayers);
        modEventBus.addListener(EntityRenderersEvent.RegisterRenderers.class, RuinSentinelRenderer::registerRenderers);
        modEventBus.addListener(EntityRenderersEvent.RegisterRenderers.class, InfectionLayer::register);
        modEventBus.addListener(EntityRenderersEvent.AddLayers.class, InfectionLayer::hosts);
        modEventBus.addListener(EntityRenderersEvent.AddLayers.class, CanisterLayer::addLayers);
        modEventBus.addListener(EntityRenderersEvent.AddLayers.class, PlayerCrystalLayer::register);
        NeoForge.EVENT_BUS.addListener(PlayerCrystalLayer::arm);
        NeoForge.EVENT_BUS.addListener(ToolAnimations::tick);
        NeoForge.EVENT_BUS.addListener(RelicEffects::tick);
        NeoForge.EVENT_BUS.addListener(RelicEffects::render);
        NeoForge.EVENT_BUS.addListener(WeaponActor::tick);
        NeoForge.EVENT_BUS.addListener(WeaponLayer::firstPerson);
        NeoForge.EVENT_BUS.register(WatchlightControls.class);
        NeoForge.EVENT_BUS.register(COIClientEvents.class);
        PonderIndex.addPlugin(new COIPonderPlugin());
    }

    private void registerToolModels(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            DustMeterBlockEntity.setLocalViewer(() -> Minecraft.getInstance().player);
            ReactorTankModel.register();
            if (ModList.get().isLoaded("curios")) RespiratorCurioRenderer.register();
            ResourceLocation property = ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, "overdrive");
            for (Item tool : new Item[] {COIItems.FLYWHEEL_SAW.get(), COIItems.IMPACT_DRILL.get()}) {
                ItemProperties.register(tool, property,
                        (stack, level, entity, seed) -> ToolDrive.engaged(stack) ? 1.0f : 0.0f);
            }
        });
    }
}
