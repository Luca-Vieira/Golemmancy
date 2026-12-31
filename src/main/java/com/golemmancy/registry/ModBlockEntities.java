package com.golemmancy.registry;

import com.golemmancy.Golemmancy;
import com.golemmancy.control.ControlChairBlockEntity;
import com.golemmancy.research.ResearchBenchBlockEntity;
import com.golemmancy.storage.ConnectorBlockEntity;
import com.golemmancy.storage.DeliveryInterfaceBlockEntity;
import com.golemmancy.storage.ShelfBlockEntity;
import com.golemmancy.storage.StorageInterfaceBlockEntity;
import com.golemmancy.structure.GolemPortBlockEntity;
import com.golemmancy.structure.StructurePartBlockEntity;
import com.golemmancy.structure.aquatic.AquaticFarmBlockEntity;
import com.golemmancy.structure.assembler.GolemAssemblerBlockEntity;
import com.golemmancy.structure.brain.BrainCultivatorBlockEntity;
import com.golemmancy.structure.decanter.DecanterBlockEntity;
import com.golemmancy.structure.electrifier.ElectrifierBlockEntity;
import com.golemmancy.structure.energy.ChargingStationBlockEntity;
import com.golemmancy.structure.energy.PowerGeneratorBlockEntity;
import com.golemmancy.structure.fluid.FluidPumpBlockEntity;
import com.golemmancy.structure.fluid.FluidStockBlockEntity;
import com.golemmancy.structure.furnace.GreatFurnaceBlockEntity;
import com.golemmancy.structure.juicer.JuicerBlockEntity;
import com.golemmancy.structure.miner.MinerBlockEntity;
import com.golemmancy.structure.mobtrap.MobTrapBlockEntity;
import com.golemmancy.structure.mother.MotherAssemblerBlockEntity;
import com.golemmancy.structure.portal.DimensionalPortalBlockEntity;
import com.golemmancy.structure.stock.EnergyStockBlockEntity;
import com.golemmancy.structure.stock.ItemStockBlockEntity;
import com.golemmancy.structure.table.AdvancedTableBlockEntity;
import com.golemmancy.structure.transport.DistantTransportBlockEntity;
import com.golemmancy.structure.upgrade.CrankUpgradeBlockEntity;
import com.golemmancy.structure.upgrade.NetherUpgradeBlockEntity;
import com.golemmancy.structure.upgrade.StructureUpgradeBlockEntity;
import com.golemmancy.structure.wood.WoodProcessorBlockEntity;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Dados guardados nos blocos (inventários, ligações das estruturas...). */
public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Golemmancy.MODID);

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StructurePartBlockEntity>> STRUCTURE_PART =
            BLOCK_ENTITIES.register("structure_part", () -> BlockEntityType.Builder
                    .of(StructurePartBlockEntity::new, ModBlocks.STRUCTURE_PART.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GolemPortBlockEntity>> GOLEM_PORT =
            BLOCK_ENTITIES.register("golem_port", () -> BlockEntityType.Builder
                    .of(GolemPortBlockEntity::new, ModBlocks.GOLEM_PORT.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GreatFurnaceBlockEntity>> GREAT_FURNACE =
            BLOCK_ENTITIES.register("great_furnace", () -> BlockEntityType.Builder
                    .of(GreatFurnaceBlockEntity::new, ModBlocks.GREAT_FURNACE.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ShelfBlockEntity>> SHELF =
            BLOCK_ENTITIES.register("shelf", () -> BlockEntityType.Builder
                    .of(ShelfBlockEntity::new, ModBlocks.SHELF.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StorageInterfaceBlockEntity>> STORAGE_INTERFACE =
            BLOCK_ENTITIES.register("storage_interface", () -> BlockEntityType.Builder
                    .of(StorageInterfaceBlockEntity::new, ModBlocks.STORAGE_INTERFACE.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ConnectorBlockEntity>> CONNECTOR =
            BLOCK_ENTITIES.register("connector", () -> BlockEntityType.Builder
                    .of(ConnectorBlockEntity::new, ModBlocks.CONNECTOR.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DeliveryInterfaceBlockEntity>> DELIVERY_INTERFACE =
            BLOCK_ENTITIES.register("delivery_interface", () -> BlockEntityType.Builder
                    .of(DeliveryInterfaceBlockEntity::new, ModBlocks.DELIVERY_INTERFACE.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PowerGeneratorBlockEntity>> POWER_GENERATOR =
            BLOCK_ENTITIES.register("power_generator", () -> BlockEntityType.Builder
                    .of(PowerGeneratorBlockEntity::new, ModBlocks.POWER_GENERATOR.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ChargingStationBlockEntity>> CHARGING_STATION =
            BLOCK_ENTITIES.register("charging_station", () -> BlockEntityType.Builder
                    .of(ChargingStationBlockEntity::new,
                            ModBlocks.CHARGING_STATION.get(),
                            ModBlocks.CHARGING_STATION_2.get(),
                            ModBlocks.CHARGING_STATION_4.get())
                    .build(null));

    @SuppressWarnings("DataFlowIssue")
    /** Com o Create instalado, o porto é a versão cinética ({@link com.golemmancy.compat.CreateCompat}). */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<net.minecraft.world.level.block.entity.BlockEntity>> ROTATION_PORT =
            BLOCK_ENTITIES.register("rotation_port", () -> BlockEntityType.Builder
                    .of(com.golemmancy.compat.CreateCompat::newRotationPort, ModBlocks.ROTATION_PORT.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AdvancedTableBlockEntity>> ADVANCED_TABLE =
            BLOCK_ENTITIES.register("advanced_table", () -> BlockEntityType.Builder
                    .of(AdvancedTableBlockEntity::new, ModBlocks.ADVANCED_TABLE.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GolemAssemblerBlockEntity>> GOLEM_ASSEMBLER =
            BLOCK_ENTITIES.register("golem_assembler", () -> BlockEntityType.Builder
                    .of(GolemAssemblerBlockEntity::new, ModBlocks.GOLEM_ASSEMBLER.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FluidPumpBlockEntity>> FLUID_PUMP =
            BLOCK_ENTITIES.register("fluid_pump", () -> BlockEntityType.Builder
                    .of(FluidPumpBlockEntity::new,
                            ModBlocks.JUICE_PUMP.get(), ModBlocks.WATER_PUMP.get(), ModBlocks.LAVA_PUMP.get())
                    .build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FluidStockBlockEntity>> FLUID_STOCK =
            BLOCK_ENTITIES.register("fluid_stock", () -> BlockEntityType.Builder
                    .of(FluidStockBlockEntity::new,
                            ModBlocks.SMALL_FLUID_STOCK.get(), ModBlocks.LARGE_FLUID_STOCK.get())
                    .build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ItemStockBlockEntity>> ITEM_STOCK =
            BLOCK_ENTITIES.register("item_stock", () -> BlockEntityType.Builder
                    .of(ItemStockBlockEntity::new,
                            ModBlocks.SMALL_ITEM_STOCK.get(), ModBlocks.LARGE_ITEM_STOCK.get())
                    .build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EnergyStockBlockEntity>> ENERGY_STOCK =
            BLOCK_ENTITIES.register("energy_stock", () -> BlockEntityType.Builder
                    .of(EnergyStockBlockEntity::new,
                            ModBlocks.SMALL_ENERGY_STOCK.get(), ModBlocks.LARGE_ENERGY_STOCK.get())
                    .build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StructureUpgradeBlockEntity>> STRUCTURE_UPGRADE =
            BLOCK_ENTITIES.register("structure_upgrade", () -> BlockEntityType.Builder
                    .of(StructureUpgradeBlockEntity::new,
                            ModBlocks.COMBUSTION_UPGRADE.get(),
                            ModBlocks.ENERGY_UPGRADE.get(),
                            ModBlocks.FLUID_UPGRADE.get())
                    .build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CrankUpgradeBlockEntity>> CRANK_UPGRADE =
            BLOCK_ENTITIES.register("crank_upgrade", () -> BlockEntityType.Builder
                    .of(CrankUpgradeBlockEntity::new, ModBlocks.CRANK_UPGRADE.get())
                    .build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<NetherUpgradeBlockEntity>> NETHER_UPGRADE =
            BLOCK_ENTITIES.register("nether_upgrade", () -> BlockEntityType.Builder
                    .of(NetherUpgradeBlockEntity::new, ModBlocks.NETHER_UPGRADE.get())
                    .build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MinerBlockEntity>> MINER =
            BLOCK_ENTITIES.register("miner", () -> BlockEntityType.Builder
                    .of(MinerBlockEntity::new,
                            ModBlocks.BASIC_MINER.get(), ModBlocks.MEDIUM_MINER.get(), ModBlocks.ADVANCED_MINER.get())
                    .build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BrainCultivatorBlockEntity>> BRAIN_CULTIVATOR =
            BLOCK_ENTITIES.register("brain_cultivator", () -> BlockEntityType.Builder
                    .of(BrainCultivatorBlockEntity::new, ModBlocks.BRAIN_CULTIVATOR.get())
                    .build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ResearchBenchBlockEntity>> RESEARCH_BENCH =
            BLOCK_ENTITIES.register("research_bench", () -> BlockEntityType.Builder
                    .of(ResearchBenchBlockEntity::new, ModBlocks.RESEARCH_BENCH.get())
                    .build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DimensionalPortalBlockEntity>> DIMENSIONAL_PORTAL =
            BLOCK_ENTITIES.register("dimensional_portal", () -> BlockEntityType.Builder
                    .of(DimensionalPortalBlockEntity::new, ModBlocks.DIMENSIONAL_PORTAL.get())
                    .build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MotherAssemblerBlockEntity>> MOTHER_ASSEMBLER =
            BLOCK_ENTITIES.register("mother_assembler", () -> BlockEntityType.Builder
                    .of(MotherAssemblerBlockEntity::new, ModBlocks.MOTHER_ASSEMBLER.get())
                    .build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WoodProcessorBlockEntity>> WOOD_PROCESSOR =
            BLOCK_ENTITIES.register("wood_processor", () -> BlockEntityType.Builder
                    .of(WoodProcessorBlockEntity::new, ModBlocks.WOOD_PROCESSOR.get())
                    .build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AquaticFarmBlockEntity>> AQUATIC_FARM =
            BLOCK_ENTITIES.register("aquatic_farm", () -> BlockEntityType.Builder
                    .of(AquaticFarmBlockEntity::new, ModBlocks.AQUATIC_FARM.get())
                    .build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MobTrapBlockEntity>> MOB_TRAP =
            BLOCK_ENTITIES.register("mob_trap", () -> BlockEntityType.Builder
                    .of(MobTrapBlockEntity::new, ModBlocks.MOB_TRAP.get())
                    .build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ElectrifierBlockEntity>> ELECTRIFIER =
            BLOCK_ENTITIES.register("electrifier", () -> BlockEntityType.Builder
                    .of(ElectrifierBlockEntity::new, ModBlocks.ELECTRIFIER.get())
                    .build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<JuicerBlockEntity>> JUICER =
            BLOCK_ENTITIES.register("juicer", () -> BlockEntityType.Builder
                    .of(JuicerBlockEntity::new, ModBlocks.JUICER.get())
                    .build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DecanterBlockEntity>> DECANTER =
            BLOCK_ENTITIES.register("decanter", () -> BlockEntityType.Builder
                    .of(DecanterBlockEntity::new, ModBlocks.DECANTER.get())
                    .build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DistantTransportBlockEntity>> DISTANT_TRANSPORT =
            BLOCK_ENTITIES.register("distant_transport", () -> BlockEntityType.Builder
                    .of(DistantTransportBlockEntity::new, ModBlocks.DISTANT_TRANSPORT.get())
                    .build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ControlChairBlockEntity>> CONTROL_CHAIR =
            BLOCK_ENTITIES.register("control_chair", () -> BlockEntityType.Builder
                    .of(ControlChairBlockEntity::new, ModBlocks.CONTROL_CHAIR.get())
                    .build(null));

    /**
     * Os golems enxergam o porto como um inventário. Regra do mod: <b>só golems abastecem as estruturas</b>.
     * Funis e canos sempre perguntam "por qual lado?"; os golems perguntam sem lado. Então o porto só
     * responde a quem pergunta sem lado.
     */
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, GOLEM_PORT.get(),
                (port, side) -> side == null ? port.getItemHandler() : null);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, GOLEM_PORT.get(),
                (port, side) -> side == null ? port.getFluidHandler() : null);
        // Prateleiras: o controlador e qualquer bloco da casca também são pontos de acesso (mesma regra:
        // só sem lado). Assim um conector funciona grudado em qualquer bloco das prateleiras.
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, SHELF.get(),
                (shelf, side) -> side == null ? shelf.getStorage() : null);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, STRUCTURE_PART.get(),
                (part, side) -> side == null && part.getController() instanceof ShelfBlockEntity shelf ? shelf.getStorage() : null);
        // Estoques de Energia / RF: somente golems interagem pelos Portos de Golem (sem lado);
        // cabos/canos com lado recebem nulo (a rotação do Gerador entra pela RotationNetwork nos Portos de Rotação).
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, GOLEM_PORT.get(),
                (port, side) -> side == null && port.getController() instanceof EnergyStockBlockEntity stock && stock.isFormed()
                        ? stock.getEnergyStorage() : null);
        // Carregadores: RF/FE de cabos de outros mods entra pelos Portos de Rotação e vira rotação (D112).
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ROTATION_PORT.get(),
                (port, side) -> port instanceof com.golemmancy.structure.energy.RotationPortLink link
                        && link.getController() instanceof com.golemmancy.structure.energy.ChargingStationBlockEntity charger
                        && charger.isFormed() ? charger.getRfInput() : null);
        // Upgrades de bloco único: também abastecidos só por golems (sem lado).
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, STRUCTURE_UPGRADE.get(),
                (upgrade, side) -> side == null ? upgrade.getPortItemHandler() : null);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, STRUCTURE_UPGRADE.get(),
                (upgrade, side) -> side == null ? upgrade.getPortFluidHandler() : null);
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, STRUCTURE_UPGRADE.get(),
                (upgrade, side) -> side == null ? upgrade.getEnergyStorage() : null);
        // Bancada de Pesquisa: golems podem entregar amostras diretamente sem lado.
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, RESEARCH_BENCH.get(),
                (bench, side) -> side == null ? bench.getPortItemHandler() : null);
        // ...e suco pelo tanque (golem com Tanque de Líquido).
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, RESEARCH_BENCH.get(),
                (bench, side) -> side == null ? bench.getFluidHandler() : null);
        // Interface de Entrega: golems terrestres inserem na Entrada e retiram da Saída (sem lado).
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, DELIVERY_INTERFACE.get(),
                (delivery, side) -> side == null ? delivery.getGolemItemHandler() : null);
    }

    private ModBlockEntities() {}
}
