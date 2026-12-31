package com.golemmancy.registry;

import com.golemmancy.Golemmancy;
import com.golemmancy.control.ControlChairBlock;
import com.golemmancy.research.ResearchBenchBlock;
import com.golemmancy.structure.GolemPortBlock;
import com.golemmancy.structure.StationControllerBlock;
import com.golemmancy.structure.StructurePartBlock;
import com.golemmancy.storage.ConnectorBlock;
import com.golemmancy.storage.DeliveryInterfaceBlock;
import com.golemmancy.storage.ShelfBlock;
import com.golemmancy.storage.StorageInterfaceBlock;
import com.golemmancy.structure.aquatic.AquaticFarmBlock;
import com.golemmancy.structure.assembler.GolemAssemblerBlock;
import com.golemmancy.structure.brain.BrainCultivatorBlock;
import com.golemmancy.structure.decanter.DecanterBlock;
import com.golemmancy.structure.electrifier.ElectrifierBlock;
import com.golemmancy.structure.energy.ChargingStationBlock;
import com.golemmancy.structure.energy.GearboxBlock;
import com.golemmancy.structure.energy.PowerGeneratorBlock;
import com.golemmancy.structure.fluid.FluidPumpBlock;
import com.golemmancy.structure.fluid.FluidStockBlock;
import com.golemmancy.structure.furnace.GreatFurnaceBlock;
import com.golemmancy.structure.juicer.JuicerBlock;
import com.golemmancy.structure.miner.MinerBlock;
import com.golemmancy.structure.mobtrap.MobTrapBlock;
import com.golemmancy.structure.mother.MotherAssemblerBlock;
import com.golemmancy.structure.portal.DimensionalPortalBlock;
import com.golemmancy.structure.stock.EnergyStockBlock;
import com.golemmancy.structure.stock.ItemStockBlock;
import com.golemmancy.structure.table.AdvancedTableBlock;
import com.golemmancy.structure.transport.DistantTransportBlock;
import com.golemmancy.structure.upgrade.CrankUpgradeBlock;
import com.golemmancy.structure.upgrade.NetherUpgradeBlock;
import com.golemmancy.structure.upgrade.StructureUpgradeBlock;
import com.golemmancy.structure.wood.WoodProcessorBlock;
import com.golemmancy.world.SugarBlock;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Todos os blocos do mod. */
public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Golemmancy.MODID);

    /** Peça da casca de uma estrutura montada (imita o bloco que estava ali). Não tem item. */
    public static final DeferredBlock<StructurePartBlock> STRUCTURE_PART = BLOCKS.registerBlock("structure_part",
            StructurePartBlock::new, BlockBehaviour.Properties.of()
                    .strength(2.0F, 6.0F)
                    .pushReaction(PushReaction.BLOCK)
                    .noLootTable()
                    .dynamicShape());

    /** Porto de golem: entrada e saída das estruturas. */
    public static final DeferredBlock<GolemPortBlock> GOLEM_PORT = BLOCKS.registerBlock("golem_port",
            GolemPortBlock::new, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.5F)
                    .sound(SoundType.WOOD));

    /**
     * Porto de upgrade: onde as estruturas vão receber upgrades. Por enquanto é só um bloco de construção
     * (já pode ser usado nas formas dos multiblocos); a função vem depois.
     */
    public static final DeferredBlock<Block> UPGRADE_PORT = BLOCKS.registerSimpleBlock("upgrade_port",
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.5F)
                    .sound(SoundType.WOOD));

    /** Controlador do Fornão. */
    public static final DeferredBlock<GreatFurnaceBlock> GREAT_FURNACE = BLOCKS.registerBlock("great_furnace",
            GreatFurnaceBlock::new, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .requiresCorrectToolForDrops()
                    .strength(3.5F)
                    .lightLevel(state -> state.getValue(StationControllerBlock.LIT) ? 13 : 0));

    // ---- armazenamento

    /** Controlador das Prateleiras (estrutura de armazenamento do jogador). */
    public static final DeferredBlock<ShelfBlock> SHELF = BLOCKS.registerBlock("shelf",
            ShelfBlock::new, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.5F)
                    .sound(SoundType.WOOD));

    /** Interface do armazenamento: o centro da rede. */
    public static final DeferredBlock<StorageInterfaceBlock> STORAGE_INTERFACE = BLOCKS.registerBlock("storage_interface",
            StorageInterfaceBlock::new, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.5F)
                    .sound(SoundType.WOOD));

    /** Conector: liga o inventário ao lado à rede; os golems de lã descem nele. */
    public static final DeferredBlock<ConnectorBlock> CONNECTOR = BLOCKS.registerBlock("connector",
            ConnectorBlock::new, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOL)
                    .strength(0.8F)
                    .sound(SoundType.WOOL)
                    .noOcclusion());

    /** Interface de Entrega: ponto remoto ligado à rede da Interface principal (D96). */
    public static final DeferredBlock<DeliveryInterfaceBlock> DELIVERY_INTERFACE = BLOCKS.registerBlock("delivery_interface",
            DeliveryInterfaceBlock::new, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.5F)
                    .sound(SoundType.WOOD));

    /** Bloco de Açúcar: núcleo do Habitat de Borboletas (§5.1 — 9 açúcares). */
    public static final DeferredBlock<SugarBlock> SUGAR_BLOCK = BLOCKS.registerBlock("sugar_block",
            SugarBlock::new, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ)
                    .strength(0.6F)
                    .sound(SoundType.SAND));

    // ---- energia

    /** Controlador do Gerador de Energia (roda onde um golem corre para gerar rotação). */
    public static final DeferredBlock<PowerGeneratorBlock> POWER_GENERATOR = BLOCKS.registerBlock("power_generator",
            PowerGeneratorBlock::new, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(3.0F)
                    .sound(SoundType.WOOD));

    /** Controlador da Estação de Carregamento (1 vaga — recarrega corda e conserta golems). */
    public static final DeferredBlock<ChargingStationBlock> CHARGING_STATION = BLOCKS.registerBlock("charging_station",
            props -> new ChargingStationBlock(props, 1), BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .requiresCorrectToolForDrops()
                    .strength(3.0F)
                    .lightLevel(state -> state.getValue(StationControllerBlock.LIT) ? 7 : 0));

    /** Controlador da Estação de Carregamento Dupla (2 vagas simultâneas). */
    public static final DeferredBlock<ChargingStationBlock> CHARGING_STATION_2 = BLOCKS.registerBlock("charging_station_2",
            props -> new ChargingStationBlock(props, 2), BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .requiresCorrectToolForDrops()
                    .strength(3.0F)
                    .lightLevel(state -> state.getValue(StationControllerBlock.LIT) ? 7 : 0));

    /** Controlador da Estação de Carregamento Quádrupla (4 vagas simultâneas). */
    public static final DeferredBlock<ChargingStationBlock> CHARGING_STATION_4 = BLOCKS.registerBlock("charging_station_4",
            props -> new ChargingStationBlock(props, 4), BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .requiresCorrectToolForDrops()
                    .strength(3.5F)
                    .lightLevel(state -> state.getValue(StationControllerBlock.LIT) ? 7 : 0));

    /** Porto de Rotação: ponto exato onde Caixas de Engrenagens entram/saem em Geradores e Carregadores. */
    /** Com o Create instalado vira uma peça cinética do Create (ver {@link com.golemmancy.compat.CreateCompat}). */
    public static final DeferredBlock<Block> ROTATION_PORT = BLOCKS.registerBlock("rotation_port",
            com.golemmancy.compat.CreateCompat::rotationPort, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.5F)
                    .sound(SoundType.WOOD));

    /** Caixa de Engrenagens: leva rotação do Gerador até as Estações de Carregamento. */
    public static final DeferredBlock<GearboxBlock> GEARBOX = BLOCKS.registerBlock("gearbox",
            GearboxBlock::new, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.0F)
                    .sound(SoundType.WOOD));

    // ---- oficina (Era 3)

    /** Controlador da Mesa Avançada (crafting automático 3×3 com receita designada ou livre). */
    public static final DeferredBlock<AdvancedTableBlock> ADVANCED_TABLE = BLOCKS.registerBlock("advanced_table",
            AdvancedTableBlock::new, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.5F)
                    .sound(SoundType.WOOD));

    /** Controlador da Montadora de Golems (produz golems prontos mais baratos e peças). */
    public static final DeferredBlock<GolemAssemblerBlock> GOLEM_ASSEMBLER = BLOCKS.registerBlock("golem_assembler",
            GolemAssemblerBlock::new, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .requiresCorrectToolForDrops()
                    .strength(3.5F));

    // ---- líquidos (Etapa 9: Bombas e Estoques de Líquidos funcionais)
    public static final DeferredBlock<FluidPumpBlock> JUICE_PUMP = BLOCKS.registerBlock("juice_pump",
            props -> new FluidPumpBlock(props, FluidPumpBlock.Kind.JUICE),
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).requiresCorrectToolForDrops().strength(3.5F));
    public static final DeferredBlock<FluidPumpBlock> WATER_PUMP = BLOCKS.registerBlock("water_pump",
            props -> new FluidPumpBlock(props, FluidPumpBlock.Kind.WATER),
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.WOOD));
    public static final DeferredBlock<FluidPumpBlock> LAVA_PUMP = BLOCKS.registerBlock("lava_pump",
            props -> new FluidPumpBlock(props, FluidPumpBlock.Kind.LAVA),
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).requiresCorrectToolForDrops().strength(3.5F));

    public static final DeferredBlock<FluidStockBlock> SMALL_FLUID_STOCK = BLOCKS.registerBlock("small_fluid_stock",
            props -> new FluidStockBlock(props, 1),
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).requiresCorrectToolForDrops().strength(3.5F));
    public static final DeferredBlock<FluidStockBlock> LARGE_FLUID_STOCK = BLOCKS.registerBlock("large_fluid_stock",
            props -> new FluidStockBlock(props, 4),
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).requiresCorrectToolForDrops().strength(3.5F));

    // Mineradoras funcionais (Etapa 10 — Inicial, Média e Avançada)
    public static final DeferredBlock<MinerBlock> BASIC_MINER = BLOCKS.registerBlock("basic_miner",
            props -> new MinerBlock(props, MinerBlock.Tier.BASIC),
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).requiresCorrectToolForDrops().strength(3.5F));
    public static final DeferredBlock<MinerBlock> MEDIUM_MINER = BLOCKS.registerBlock("medium_miner",
            props -> new MinerBlock(props, MinerBlock.Tier.MEDIUM),
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).requiresCorrectToolForDrops().strength(3.5F));
    public static final DeferredBlock<MinerBlock> ADVANCED_MINER = BLOCKS.registerBlock("advanced_miner",
            props -> new MinerBlock(props, MinerBlock.Tier.ADVANCED),
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).requiresCorrectToolForDrops().strength(4.0F));

    // Produção e processamento (Etapas 15 e 16: todas as estações funcionais)
    public static final DeferredBlock<AquaticFarmBlock> AQUATIC_FARM = BLOCKS.registerBlock("aquatic_farm",
            AquaticFarmBlock::new, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN).requiresCorrectToolForDrops().strength(3.5F));
    public static final DeferredBlock<JuicerBlock> JUICER = BLOCKS.registerBlock("juicer",
            JuicerBlock::new, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_GREEN).requiresCorrectToolForDrops().strength(3.5F));
    public static final DeferredBlock<DecanterBlock> DECANTER = BLOCKS.registerBlock("decanter",
            DecanterBlock::new, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE).requiresCorrectToolForDrops().strength(3.5F));
    public static final DeferredBlock<ElectrifierBlock> ELECTRIFIER = BLOCKS.registerBlock("electrifier",
            ElectrifierBlock::new, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE).requiresCorrectToolForDrops().strength(3.5F)
                    .lightLevel(state -> state.getValue(StationControllerBlock.LIT) ? 10 : 0));
    public static final DeferredBlock<WoodProcessorBlock> WOOD_PROCESSOR = BLOCKS.registerBlock("wood_processor",
            WoodProcessorBlock::new, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.WOOD));
    public static final DeferredBlock<MobTrapBlock> MOB_TRAP = BLOCKS.registerBlock("mob_trap",
            MobTrapBlock::new, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE).requiresCorrectToolForDrops().strength(3.5F));

    // Pesquisa e Cérebros (Etapa 11)
    public static final DeferredBlock<BrainCultivatorBlock> BRAIN_CULTIVATOR = BLOCKS.registerBlock("brain_cultivator",
            BrainCultivatorBlock::new, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE).requiresCorrectToolForDrops().strength(3.5F));
    public static final DeferredBlock<ResearchBenchBlock> RESEARCH_BENCH = BLOCKS.registerBlock("research_bench",
            ResearchBenchBlock::new, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.WOOD));

    // Avançadas e fim de jogo (Etapa 13: Portal Dimensional funcional)
    public static final DeferredBlock<DimensionalPortalBlock> DIMENSIONAL_PORTAL = BLOCKS.registerBlock("dimensional_portal",
            DimensionalPortalBlock::new, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .requiresCorrectToolForDrops()
                    .strength(4.0F)
                    .lightLevel(state -> state.getValue(StationControllerBlock.LIT) ? 11 : 0));
    public static final DeferredBlock<DistantTransportBlock> DISTANT_TRANSPORT = BLOCKS.registerBlock("distant_transport",
            DistantTransportBlock::new, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.WOOD));
    public static final DeferredBlock<MotherAssemblerBlock> MOTHER_ASSEMBLER = BLOCKS.registerBlock("mother_assembler",
            MotherAssemblerBlock::new, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD)
                    .requiresCorrectToolForDrops()
                    .strength(5.0F)
                    .lightLevel(state -> state.getValue(StationControllerBlock.LIT) ? 14 : 0));

    // ---- Estoques multibloco funcionais (6 no total: Pequeno e Grande para Itens, Líquidos e Energia/RF)
    public static final DeferredBlock<ItemStockBlock> SMALL_ITEM_STOCK = BLOCKS.registerBlock("small_item_stock",
            props -> new ItemStockBlock(props, 1),
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.WOOD));
    public static final DeferredBlock<ItemStockBlock> LARGE_ITEM_STOCK = BLOCKS.registerBlock("large_item_stock",
            props -> new ItemStockBlock(props, 4),
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.WOOD));

    public static final DeferredBlock<EnergyStockBlock> SMALL_ENERGY_STOCK = BLOCKS.registerBlock("small_energy_stock",
            props -> new EnergyStockBlock(props, false),
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).requiresCorrectToolForDrops().strength(3.5F));
    public static final DeferredBlock<EnergyStockBlock> LARGE_ENERGY_STOCK = BLOCKS.registerBlock("large_energy_stock",
            props -> new EnergyStockBlock(props, true),
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).requiresCorrectToolForDrops().strength(3.5F));

    // Upgrades multibloco 2×2 (D103)
    public static final DeferredBlock<CrankUpgradeBlock> CRANK_UPGRADE = BLOCKS.registerBlock("crank_upgrade",
            CrankUpgradeBlock::new, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.5F)
                    .sound(SoundType.WOOD));
    public static final DeferredBlock<NetherUpgradeBlock> NETHER_UPGRADE = BLOCKS.registerBlock("nether_upgrade",
            NetherUpgradeBlock::new, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.NETHER)
                    .requiresCorrectToolForDrops()
                    .strength(3.5F));

    // Upgrades de estrutura em bloco único (D103)
    public static final DeferredBlock<StructureUpgradeBlock> COMBUSTION_UPGRADE = BLOCKS.registerBlock("combustion_upgrade",
            props -> new StructureUpgradeBlock(props, StructureUpgradeBlock.Kind.COMBUSTION),
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).requiresCorrectToolForDrops().strength(3.0F));
    public static final DeferredBlock<StructureUpgradeBlock> ENERGY_UPGRADE = BLOCKS.registerBlock("energy_upgrade",
            props -> new StructureUpgradeBlock(props, StructureUpgradeBlock.Kind.ENERGY),
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).requiresCorrectToolForDrops().strength(3.0F));
    public static final DeferredBlock<StructureUpgradeBlock> FLUID_UPGRADE = BLOCKS.registerBlock("fluid_upgrade",
            props -> new StructureUpgradeBlock(props, StructureUpgradeBlock.Kind.FLUID),
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).requiresCorrectToolForDrops().strength(3.0F));

    /** Cadeira de Controle (§3.8 / §10): controla um golem vinculado remotamente até 64 blocos. */
    public static final DeferredBlock<ControlChairBlock> CONTROL_CHAIR = BLOCKS.registerBlock("control_chair",
            ControlChairBlock::new, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion());

    /** Bloco líquido do Suco (sem item próprio; obtido via Balde de Suco ou Bomba de Suco). */
    public static final DeferredBlock<LiquidBlock> JUICE = BLOCKS.register("juice",
            () -> new LiquidBlock(ModFluids.JUICE.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER)
                    .mapColor(MapColor.COLOR_LIGHT_GREEN)
                    .lightLevel(state -> 4)));

    private ModBlocks() {}
}
