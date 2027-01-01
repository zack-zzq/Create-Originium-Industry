package com.mealuet.create_originium_industry;

import com.mealuet.create_originium_industry.block.AegirAirGrateBlock;
import com.mealuet.create_originium_industry.client.WorkshopItemDescription;
import com.mealuet.create_originium_industry.command.COICommands;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.core.oridust.Oridust;
import com.mealuet.create_originium_industry.core.oridust.ProtectionHooks;
import com.mealuet.create_originium_industry.core.purest.BasinProcessIndex;
import com.mealuet.create_originium_industry.index.*;
import com.mealuet.create_originium_industry.item.ArtEcho;
import com.mealuet.create_originium_industry.item.Lullaby;
import com.mealuet.create_originium_industry.item.RelicCast;
import com.mealuet.create_originium_industry.item.WatchlightLoading;
import com.mealuet.create_originium_industry.network.COINetwork;
import com.mealuet.create_originium_industry.network.ViewerSyncPayload;
import com.mojang.logging.LogUtils;
import com.simibubi.create.content.equipment.goggles.GogglesItem;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.simibubi.create.foundation.item.KineticStats;
import com.simibubi.create.foundation.item.TooltipModifier;
import com.tterrag.registrate.util.entry.RegistryEntry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import org.slf4j.Logger;

@Mod(CreateOriginiumIndustry.MODID)
public class CreateOriginiumIndustry
{
    public static final String MODID = "create_originium_industry";
    public static final CreateRegistrate REGISTRATE = CreateRegistrate.create(MODID)
            .defaultCreativeTab((ResourceKey<CreativeModeTab>) null)
            .setTooltipModifierFactory(item ->
                    new WorkshopItemDescription(item)
                            .andThen(TooltipModifier.mapNull(KineticStats.create(item)))
            );
    public static final Logger LOGGER = LogUtils.getLogger();

    public CreateOriginiumIndustry(IEventBus modEventBus, ModContainer modContainer) {
        // --- Config ---
        modContainer.registerConfig(ModConfig.Type.COMMON, COIConfig.COMMON_SPEC);
        modContainer.registerConfig(ModConfig.Type.CLIENT, COIConfig.CLIENT_SPEC);

        // --- Registrate & Deferred Registers ---
        REGISTRATE.registerEventListeners(modEventBus);
        COICreativeTabs.register(modEventBus);
        COIDataComponents.register(modEventBus);
        COIItems.register();
        GogglesItem.addIsWearingPredicate(ProtectionHooks::wearsRespirator);
        COIBlocks.register();
        COIBlockEntityTypes.register();
        COIFluids.register();
        COIEntityTypes.register(modEventBus);
        COIStructures.register(modEventBus);
        COIEffects.register(modEventBus);
        COIAttachments.register(modEventBus);
        COICriteria.register(modEventBus);
        COISounds.register(modEventBus);

        modEventBus.addListener(COICapabilities::register);
        modEventBus.addListener(COIBlocks::onModConfig);
        modEventBus.addListener(COIBlocks::registerCoolerAliases);

        // --- Game Event Handlers ---
        Oridust.registerGameEvents(NeoForge.EVENT_BUS);
        NeoForge.EVENT_BUS.addListener(AegirAirGrateBlock::breathe);
        NeoForge.EVENT_BUS.register(BasinProcessIndex.class);
        NeoForge.EVENT_BUS.addListener(ViewerSyncPayload::sync);
        NeoForge.EVENT_BUS.register(COICommands.class);
        NeoForge.EVENT_BUS.register(RelicCast.class);
        NeoForge.EVENT_BUS.register(ArtEcho.class);
        NeoForge.EVENT_BUS.register(Lullaby.class);
        NeoForge.EVENT_BUS.register(WatchlightLoading.class);

        modEventBus.addListener(this::addCreative);
        modEventBus.addListener(COINetwork::register);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(CreativeModeTabs.SPAWN_EGGS)) {
            for (RegistryEntry<Item, Item> entry : REGISTRATE.getAll(Registries.ITEM)) {
                if (entry.get() instanceof SpawnEggItem egg) event.accept(egg);
            }
        }
        if (event.getTabKey().equals(COICreativeTabs.MAIN_CREATIVE_TAB.getKey())) {
            for (RegistryEntry<Item, Item> entry : REGISTRATE.getAll(Registries.ITEM)) {
                Item item = entry.get();
                if (item instanceof BlockItem) continue;
                if (item instanceof BucketItem || item instanceof SpawnEggItem) continue;
                event.accept(item);
            }
            for (RegistryEntry<Block, Block> entry : REGISTRATE.getAll(Registries.BLOCK)) {
                Block block = entry.get();
                if (block.asItem() == Items.AIR) continue;
                event.accept(block);
            }
            for (RegistryEntry<Fluid, Fluid> entry : REGISTRATE.getAll(Registries.FLUID)) {
                Fluid fluid = entry.get();
                if (fluid.defaultFluidState().isSource() && fluid.getBucket() != Items.AIR) {
                    event.accept(fluid.getBucket());
                }
            }
        }
    }
}
