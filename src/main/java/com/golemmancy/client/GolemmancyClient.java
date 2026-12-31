package com.golemmancy.client;

import com.golemmancy.Golemmancy;
import com.golemmancy.client.render.AnimatedStructureRenderer;
import com.golemmancy.client.render.GolemPartAdjustments;
import com.golemmancy.client.render.ClayGolemRenderer;
import com.golemmancy.client.render.CopperGolemRenderer;
import com.golemmancy.client.render.FleshBlobRenderer;
import com.golemmancy.client.render.FormedStructureModel;
import com.golemmancy.client.render.GolemPartModels;
import com.golemmancy.client.render.IronGolemRenderer;
import com.golemmancy.client.render.MotherGolemRenderer;
import com.golemmancy.client.render.StoneGolemRenderer;
import com.golemmancy.client.render.StrawGolemRenderer;
import com.golemmancy.client.render.StructurePartModel;
import com.golemmancy.client.screen.AdvancedTableScreen;
import com.golemmancy.client.screen.AquaticFarmScreen;
import com.golemmancy.client.screen.BrainCultivatorScreen;
import com.golemmancy.client.screen.ChargingStationScreen;
import com.golemmancy.client.screen.ConnectorScreen;
import com.golemmancy.client.screen.ControlChairScreen;
import com.golemmancy.client.screen.CrankUpgradeScreen;
import com.golemmancy.client.screen.DecanterScreen;
import com.golemmancy.client.screen.DeliveryInterfaceScreen;
import com.golemmancy.client.screen.DimensionalPortalScreen;
import com.golemmancy.client.screen.DistantTransportScreen;
import com.golemmancy.client.screen.ElectrifierScreen;
import com.golemmancy.client.screen.EnergyStockScreen;
import com.golemmancy.client.screen.FluidPumpScreen;
import com.golemmancy.client.screen.FluidStockScreen;
import com.golemmancy.client.screen.GolemAssemblerScreen;
import com.golemmancy.client.screen.GolemPartsScreen;
import com.golemmancy.client.screen.GolemProgramScreen;
import com.golemmancy.client.screen.ItemStockScreen;
import com.golemmancy.client.screen.JuicerScreen;
import com.golemmancy.client.screen.MinerScreen;
import com.golemmancy.client.screen.MobTrapScreen;
import com.golemmancy.client.screen.MotherAssemblerScreen;
import com.golemmancy.client.screen.WoodProcessorScreen;
import com.golemmancy.client.structure.StructureOverlay;
import com.golemmancy.client.screen.GreatFurnaceScreen;
import com.golemmancy.client.screen.PointFilterScreen;
import com.golemmancy.client.screen.PowerGeneratorScreen;
import com.golemmancy.client.screen.ResearchBenchScreen;
import com.golemmancy.client.screen.StorageScreen;
import com.golemmancy.client.screen.StructureUpgradeScreen;
import com.golemmancy.client.render.WoodGolemRenderer;
import com.golemmancy.client.render.WoolGolemRenderer;
import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModFluids;
import com.golemmancy.registry.ModMenus;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Parte do mod que só roda no cliente (quem tem tela): modelos, texturas, menus.
 * Nunca é carregada num servidor dedicado.
 */
@Mod(value = Golemmancy.MODID, dist = Dist.CLIENT)
public class GolemmancyClient {
    public GolemmancyClient(IEventBus modEventBus, ModContainer container) {
        modEventBus.addListener(GolemmancyClient::registerRenderers);
        modEventBus.addListener(GolemmancyClient::registerModels);
        modEventBus.addListener(GolemPartModels::onModelsBaked);
        modEventBus.addListener(GolemmancyClient::registerScreens);
        modEventBus.addListener(GolemPartAdjustments::register);
        modEventBus.addListener(GolemmancyClient::registerClientExtensions);
        modEventBus.addListener(StructurePartModel::wrapModels);
        modEventBus.addListener(FormedStructureModel::wrapModels);
        NeoForge.EVENT_BUS.addListener(StructureOverlay::onRenderLevel);
        com.golemmancy.progress.ProgressSavedData.clientListener = ProgressToast::onSync;
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) -> ProgressToast.reset());
        NeoForge.EVENT_BUS.addListener(StructureOverlay::onLoggingOut);
        NeoForge.EVENT_BUS.addListener(BatonScrollHandler::onMouseScroll);
        NeoForge.EVENT_BUS.addListener(com.golemmancy.client.screen.UpgradeTab::onRender);
        com.golemmancy.client.dev.UiShots.registerIfEnabled();
        NeoForge.EVENT_BUS.addListener(BatonScrollHandler::onClickInput);
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.GOLEM_PARTS.get(), GolemPartsScreen::new);
        event.register(ModMenus.GREAT_FURNACE.get(), GreatFurnaceScreen::new);
        event.register(ModMenus.POINT_FILTER.get(), PointFilterScreen::new);
        event.register(ModMenus.SHELF.get(), StorageScreen::new);
        event.register(ModMenus.STORAGE_INTERFACE.get(), StorageScreen::new);
        event.register(ModMenus.CONNECTOR.get(), ConnectorScreen::new);
        event.register(ModMenus.DELIVERY_INTERFACE.get(), DeliveryInterfaceScreen::new);
        event.register(ModMenus.POWER_GENERATOR.get(), PowerGeneratorScreen::new);
        event.register(ModMenus.CHARGING_STATION.get(), ChargingStationScreen::new);
        event.register(ModMenus.ADVANCED_TABLE.get(), AdvancedTableScreen::new);
        event.register(ModMenus.GOLEM_ASSEMBLER.get(), GolemAssemblerScreen::new);
        event.register(ModMenus.FLUID_PUMP.get(), FluidPumpScreen::new);
        event.register(ModMenus.FLUID_STOCK.get(), FluidStockScreen::new);
        event.register(ModMenus.ITEM_STOCK.get(), ItemStockScreen::new);
        event.register(ModMenus.ENERGY_STOCK.get(), EnergyStockScreen::new);
        event.register(ModMenus.STRUCTURE_UPGRADE.get(), StructureUpgradeScreen::new);
        event.register(ModMenus.CRANK_UPGRADE.get(), CrankUpgradeScreen::new);
        event.register(ModMenus.MINER.get(), MinerScreen::new);
        event.register(ModMenus.BRAIN_CULTIVATOR.get(), BrainCultivatorScreen::new);
        event.register(ModMenus.RESEARCH_BENCH.get(), ResearchBenchScreen::new);
        event.register(ModMenus.DIMENSIONAL_PORTAL.get(), DimensionalPortalScreen::new);
        event.register(ModMenus.MOTHER_ASSEMBLER.get(), MotherAssemblerScreen::new);
        event.register(ModMenus.WOOD_PROCESSOR.get(), WoodProcessorScreen::new);
        event.register(ModMenus.AQUATIC_FARM.get(), AquaticFarmScreen::new);
        event.register(ModMenus.MOB_TRAP.get(), MobTrapScreen::new);
        event.register(ModMenus.ELECTRIFIER.get(), ElectrifierScreen::new);
        event.register(ModMenus.JUICER.get(), JuicerScreen::new);
        event.register(ModMenus.DECANTER.get(), DecanterScreen::new);
        event.register(ModMenus.DISTANT_TRANSPORT.get(), DistantTransportScreen::new);
        event.register(ModMenus.CONTROL_CHAIR.get(), ControlChairScreen::new);
        event.register(ModMenus.GOLEM_PROGRAM.get(), GolemProgramScreen::new);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.STRAW_GOLEM.get(), StrawGolemRenderer::new);
        event.registerEntityRenderer(ModEntities.WOOL_GOLEM.get(), WoolGolemRenderer::new);
        event.registerEntityRenderer(ModEntities.WOOD_GOLEM.get(), WoodGolemRenderer::new);
        event.registerEntityRenderer(ModEntities.CLAY_GOLEM.get(), ClayGolemRenderer::new);
        event.registerEntityRenderer(ModEntities.COPPER_GOLEM.get(), CopperGolemRenderer::new);
        event.registerEntityRenderer(ModEntities.STONE_GOLEM.get(), StoneGolemRenderer::new);
        event.registerEntityRenderer(ModEntities.IRON_GOLEM.get(), IronGolemRenderer::new);
        event.registerEntityRenderer(ModEntities.FLESH_BLOB.get(), FleshBlobRenderer::new);
        event.registerEntityRenderer(ModEntities.MOTHER_GOLEM.get(), MotherGolemRenderer::new);

        // Desenhista GeckoLib único para qualquer estrutura multibloco com "animated_model" no JSON.
        event.registerBlockEntityRenderer(ModBlockEntities.GREAT_FURNACE.get(), AnimatedStructureRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.SHELF.get(), AnimatedStructureRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.POWER_GENERATOR.get(), AnimatedStructureRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.CHARGING_STATION.get(), AnimatedStructureRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.ADVANCED_TABLE.get(), AnimatedStructureRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.RESEARCH_BENCH.get(), AnimatedStructureRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.GOLEM_ASSEMBLER.get(), AnimatedStructureRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.FLUID_PUMP.get(), AnimatedStructureRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.FLUID_STOCK.get(), AnimatedStructureRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.ITEM_STOCK.get(), AnimatedStructureRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.ENERGY_STOCK.get(), AnimatedStructureRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.CRANK_UPGRADE.get(), AnimatedStructureRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.NETHER_UPGRADE.get(), AnimatedStructureRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.MINER.get(), AnimatedStructureRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.BRAIN_CULTIVATOR.get(), AnimatedStructureRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.DIMENSIONAL_PORTAL.get(), AnimatedStructureRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.MOTHER_ASSEMBLER.get(), AnimatedStructureRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.WOOD_PROCESSOR.get(), AnimatedStructureRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.AQUATIC_FARM.get(), AnimatedStructureRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.MOB_TRAP.get(), AnimatedStructureRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.ELECTRIFIER.get(), AnimatedStructureRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.JUICER.get(), AnimatedStructureRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.DECANTER.get(), AnimatedStructureRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.DISTANT_TRANSPORT.get(), AnimatedStructureRenderer::new);
    }

    /** Os modelos das partes dos golems não pertencem a nenhum bloco, então pedimos para o jogo carregá-los. */
    private static void registerModels(ModelEvent.RegisterAdditional event) {
        StrawGolemRenderer.MODELS.forEach(event::register);
        WoolGolemRenderer.MODELS.forEach(event::register);
        WoodGolemRenderer.MODELS.forEach(event::register);
        ClayGolemRenderer.MODELS.forEach(event::register);
        CopperGolemRenderer.MODELS.forEach(event::register);
        StoneGolemRenderer.MODELS.forEach(event::register);
        IronGolemRenderer.MODELS.forEach(event::register);
        FleshBlobRenderer.MODELS.forEach(event::register);
        MotherGolemRenderer.MODELS.forEach(event::register);
        GolemPartModels.registerPartModels(event);
        FormedStructureModel.registerFormedModels(event);
    }

    /** Aparência do fluido Suco (verde-dourado vibrante usando as texturas de água do próprio jogo). */
    private static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerFluidType(new IClientFluidTypeExtensions() {
            private static final ResourceLocation STILL = ResourceLocation.withDefaultNamespace("block/water_still");
            private static final ResourceLocation FLOWING = ResourceLocation.withDefaultNamespace("block/water_flow");

            @Override
            public ResourceLocation getStillTexture() {
                return STILL;
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return FLOWING;
            }

            @Override
            public int getTintColor() {
                return 0xFF7CE842;
            }
        }, ModFluids.JUICE_TYPE.get());
    }
}
