package com.golemmancy.registry;

import com.golemmancy.Golemmancy;
import com.golemmancy.structure.GolemPortBlock;
import com.golemmancy.structure.StationControllerBlock;
import com.golemmancy.structure.StructurePartBlock;
import com.golemmancy.storage.ConnectorBlock;
import com.golemmancy.storage.ShelfBlock;
import com.golemmancy.storage.StorageInterfaceBlock;
import com.golemmancy.structure.assembler.GolemAssemblerBlock;
import com.golemmancy.structure.energy.ChargingStationBlock;
import com.golemmancy.structure.energy.GearboxBlock;
import com.golemmancy.structure.energy.PowerGeneratorBlock;
import com.golemmancy.structure.energy.RotationPortBlock;
import com.golemmancy.structure.furnace.GreatFurnaceBlock;
import com.golemmancy.structure.table.AdvancedTableBlock;

import net.minecraft.world.level.block.Block;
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
    public static final DeferredBlock<RotationPortBlock> ROTATION_PORT = BLOCKS.registerBlock("rotation_port",
            RotationPortBlock::new, BlockBehaviour.Properties.of()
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

    private ModBlocks() {}
}
