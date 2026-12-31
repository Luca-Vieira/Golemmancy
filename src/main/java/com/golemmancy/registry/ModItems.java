package com.golemmancy.registry;

import java.util.List;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.item.AssembledGolemItem;
import com.golemmancy.item.AwakeningCoreItem;
import com.golemmancy.item.ChunkDetectorItem;
import com.golemmancy.item.CommandBatonItem;
import com.golemmancy.item.ConfigCardItem;
import com.golemmancy.item.GolemPartItem;
import com.golemmancy.item.LoveForChildrenItem;
import com.golemmancy.item.PackedGolemItem;
import com.golemmancy.item.RecallWandItem;
import com.golemmancy.item.ResearchBookItem;
import com.golemmancy.item.StationControllerItem;
import com.golemmancy.item.StrawHatItem;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Todos os itens do mod. */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Golemmancy.MODID);

    /** O cérebro mais simples: colocado sobre dois fardos de feno, desperta um golem de palha. */
    public static final DeferredItem<StrawHatItem> STRAW_HAT =
            ITEMS.registerItem("straw_hat", StrawHatItem::new, new Item.Properties().stacksTo(16));

    /** Cabeça: Cérebro Simples (nível 1 — área 15×15 e filtros completos). */
    public static final DeferredItem<GolemPartItem> SIMPLE_BRAIN =
            ITEMS.registerItem("simple_brain", props -> new GolemPartItem(props, PartSlot.HEAD, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Cabeça: Cérebro Avançado (nível 2 — para golems de Madeira, Argila, Cobre, Pedra e Ferro). */
    public static final DeferredItem<GolemPartItem> ADVANCED_BRAIN =
            ITEMS.registerItem("advanced_brain", props -> new GolemPartItem(props, PartSlot.HEAD, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Braços: Pena e Tinteiro. Permite ao golem pesquisar na Bancada de Pesquisa (§3.4 / §11.1). */
    public static final DeferredItem<GolemPartItem> QUILL_AND_INK =
            ITEMS.registerItem("quill_and_ink", props -> new GolemPartItem(props, PartSlot.ARMS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Item caro consumido ao despertar golems avançados à mão (Madeira, Lã, Argila...). */
    public static final DeferredItem<AwakeningCoreItem> AWAKENING_CORE =
            ITEMS.registerItem("awakening_core", AwakeningCoreItem::new, new Item.Properties().stacksTo(16));

    /** Braços: cesto de bambu. O golem leva mais itens por viagem. */
    public static final DeferredItem<GolemPartItem> BASKET =
            ITEMS.registerItem("basket", props -> new GolemPartItem(props, PartSlot.ARMS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Coração: placa de ferro no peito. Mais armadura. */
    public static final DeferredItem<GolemPartItem> ARMOR_PLATE =
            ITEMS.registerItem("armor_plate", props -> new GolemPartItem(props, PartSlot.CORE, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Coração: bateria de cobre. Aumenta a corda máxima (+6.000) e a carga de RF do Golem de Lã. */
    public static final DeferredItem<GolemPartItem> COPPER_BATTERY =
            ITEMS.registerItem("copper_battery", props -> new GolemPartItem(props, PartSlot.CORE, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Coração: bateria avançada. Aumenta a corda máxima (+18.000) e a carga de RF do Golem de Lã (+24.000 RF — §3.5). */
    public static final DeferredItem<GolemPartItem> ADVANCED_BATTERY =
            ITEMS.registerItem("advanced_battery", props -> new GolemPartItem(props, PartSlot.CORE, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Coração: tanque interno (+4.000 mB de fluido e Suco 2× mais eficiente no Regador — §3.5 / §7.3). */
    public static final DeferredItem<GolemPartItem> INTERNAL_TANK =
            ITEMS.registerItem("internal_tank", props -> new GolemPartItem(props, PartSlot.CORE, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Coração: núcleo de eficiência (-40% gasto de corda e +20% velocidade em estruturas — §3.5). */
    public static final DeferredItem<GolemPartItem> EFFICIENCY_CORE =
            ITEMS.registerItem("efficiency_core", props -> new GolemPartItem(props, PartSlot.CORE, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Coração: motor a combustão (+15% velocidade e queima combustível sólido para recarregar a própria corda — §3.5). */
    public static final DeferredItem<GolemPartItem> COMBUSTION_ENGINE =
            ITEMS.registerItem("combustion_engine", props -> new GolemPartItem(props, PartSlot.CORE, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Coração: aspirador de pó. Aumenta o raio da área (+2) e puxa itens do chão de longe (4,5 blocos — §4.5). */
    public static final DeferredItem<GolemPartItem> VACUUM_CORE =
            ITEMS.registerItem("vacuum_core", props -> new GolemPartItem(props, PartSlot.CORE, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Coração: barril de carga. Transporte pesado (+32 de carga por viagem — D111). */
    public static final DeferredItem<GolemPartItem> BARREL_CORE =
            ITEMS.registerItem("barrel_core", props -> new GolemPartItem(props, PartSlot.CORE, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Coração: escudo de golem (+6 armadura e -25% de dano recebido em combate — §3.4). */
    public static final DeferredItem<GolemPartItem> GOLEM_SHIELD =
            ITEMS.registerItem("golem_shield", props -> new GolemPartItem(props, PartSlot.CORE, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Coração: explosão de gelo (apaga fogo, solidifica lava e congela inimigos com vida baixa — §3.5). */
    public static final DeferredItem<GolemPartItem> FROST_NOVA_CORE =
            ITEMS.registerItem("frost_nova_core", props -> new GolemPartItem(props, PartSlot.CORE, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    // ---- peças de pernas (§3.5)
    /** Pernas: rodas (+40% velocidade no plano). */
    public static final DeferredItem<GolemPartItem> WHEEL_LEGS =
            ITEMS.registerItem("wheel_legs", props -> new GolemPartItem(props, PartSlot.LEGS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Pernas: pistões (sobe degraus de até 2 blocos + 10% velocidade). */
    public static final DeferredItem<GolemPartItem> PISTON_LEGS =
            ITEMS.registerItem("piston_legs", props -> new GolemPartItem(props, PartSlot.LEGS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Pernas: boia (anda sobre a água sem afundar). */
    public static final DeferredItem<GolemPartItem> FLOAT_LEGS =
            ITEMS.registerItem("float_legs", props -> new GolemPartItem(props, PartSlot.LEGS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Braços: luvas de forno. Exigidas para operar o Fornão. */
    public static final DeferredItem<GolemPartItem> OVEN_GLOVES =
            ITEMS.registerItem("oven_gloves", props -> new GolemPartItem(props, PartSlot.ARMS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Braços: plantador. Ara, planta e colhe numa área marcada com a Batuta. */
    public static final DeferredItem<GolemPartItem> PLANTER =
            ITEMS.registerItem("planter", props -> new GolemPartItem(props, PartSlot.ARMS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Braços: machado de golem. Derruba árvores inteiras numa área marcada com a Batuta. */
    public static final DeferredItem<GolemPartItem> GOLEM_AXE =
            ITEMS.registerItem("golem_axe", props -> new GolemPartItem(props, PartSlot.ARMS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Braços: luvas de couro. Exigidas para operar a Mesa Avançada. */
    public static final DeferredItem<GolemPartItem> LEATHER_GLOVES =
            ITEMS.registerItem("leather_gloves", props -> new GolemPartItem(props, PartSlot.ARMS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Braços: mãos hábeis. Exigidas para operar a Montadora de Golems. */
    public static final DeferredItem<GolemPartItem> NIMBLE_HANDS =
            ITEMS.registerItem("nimble_hands", props -> new GolemPartItem(props, PartSlot.ARMS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Braços: carregador de campo. Recarrega outros golems numa área marcada com a Batuta. */
    public static final DeferredItem<GolemPartItem> FIELD_CHARGER =
            ITEMS.registerItem("field_charger", props -> new GolemPartItem(props, PartSlot.ARMS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Braços: chave inglesa. Exigida para operar a Bomba de Suco. */
    public static final DeferredItem<GolemPartItem> WRENCH =
            ITEMS.registerItem("wrench", props -> new GolemPartItem(props, PartSlot.ARMS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Braços: tanque de líquido. Permite ao golem transportar líquidos sem derramar (§2.1). */
    public static final DeferredItem<GolemPartItem> FLUID_TANK_PART =
            ITEMS.registerItem("fluid_tank_part", props -> new GolemPartItem(props, PartSlot.ARMS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Braços: picareta de pedra (nível 1 — opera a Mineradora Inicial). */
    public static final DeferredItem<GolemPartItem> STONE_PICKAXE_PART =
            ITEMS.registerItem("stone_pickaxe_part", props -> new GolemPartItem(props, PartSlot.ARMS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Braços: picareta de ferro (nível 2 — opera a Mineradora Inicial e Média). */
    public static final DeferredItem<GolemPartItem> IRON_PICKAXE_PART =
            ITEMS.registerItem("iron_pickaxe_part", props -> new GolemPartItem(props, PartSlot.ARMS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Braços: picareta de diamante (nível 3 — opera todas as 3 Mineradoras, inclusive a Avançada). */
    public static final DeferredItem<GolemPartItem> DIAMOND_PICKAXE_PART =
            ITEMS.registerItem("diamond_pickaxe_part", props -> new GolemPartItem(props, PartSlot.ARMS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    // ---- peças de combate (§3.4)
    /** Braços: espada de golem (6 dano, alcance 2,4 — corpo-a-corpo). */
    public static final DeferredItem<GolemPartItem> GOLEM_SWORD =
            ITEMS.registerItem("golem_sword", props -> new GolemPartItem(props, PartSlot.ARMS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Braços: lança de golem (5 dano, alcance longo 3,8). */
    public static final DeferredItem<GolemPartItem> GOLEM_SPEAR =
            ITEMS.registerItem("golem_spear", props -> new GolemPartItem(props, PartSlot.ARMS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Braços: besta de golem (5 dano à distância até 10 blocos). */
    public static final DeferredItem<GolemPartItem> GOLEM_CROSSBOW =
            ITEMS.registerItem("golem_crossbow", props -> new GolemPartItem(props, PartSlot.ARMS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Braços: lança-chamas de golem (7 dano + fogo em área curta até 4,5 blocos). */
    public static final DeferredItem<GolemPartItem> GOLEM_FLAMETHROWER =
            ITEMS.registerItem("golem_flamethrower", props -> new GolemPartItem(props, PartSlot.ARMS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    // ---- peças de interação com blocos no mundo (§3.2, §4.1, §5.2, §7)
    /** Braços: colocador de blocos (pega do baú de coleta e coloca na área marcada). */
    public static final DeferredItem<GolemPartItem> BLOCK_PLACER =
            ITEMS.registerItem("block_placer", props -> new GolemPartItem(props, PartSlot.ARMS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Braços: colocador avançado (vários blocos designados em posições escolhidas ou grade espaçada de mudas — §3.4 / §7.3). */
    public static final DeferredItem<GolemPartItem> ADVANCED_BLOCK_PLACER =
            ITEMS.registerItem("advanced_block_placer", props -> new GolemPartItem(props, PartSlot.ARMS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Braços: quebrador de blocos (quebra blocos na área marcada e entrega no baú). */
    public static final DeferredItem<GolemPartItem> BLOCK_BREAKER =
            ITEMS.registerItem("block_breaker", props -> new GolemPartItem(props, PartSlot.ARMS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Braços: regador (acelera plantações na área com Farinha de Osso ou Suco). */
    public static final DeferredItem<GolemPartItem> WATERING_CAN =
            ITEMS.registerItem("watering_can", props -> new GolemPartItem(props, PartSlot.ARMS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Braços: martelo de golem (transforma blocos no lugar: pedregulho → cascalho → areia...). */
    public static final DeferredItem<GolemPartItem> GOLEM_HAMMER =
            ITEMS.registerItem("golem_hammer", props -> new GolemPartItem(props, PartSlot.ARMS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Braços: peneira de golem (peneira blocos como cascalho/areia/terra em itens sorteados). */
    public static final DeferredItem<GolemPartItem> GOLEM_SIEVE =
            ITEMS.registerItem("golem_sieve", props -> new GolemPartItem(props, PartSlot.ARMS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Braços: pá de golem (escava terra, areia, cascalho, argila e neve na Área marcada — §3.4 / §12). */
    public static final DeferredItem<GolemPartItem> GOLEM_SHOVEL =
            ITEMS.registerItem("golem_shovel", props -> new GolemPartItem(props, PartSlot.ARMS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Braços: vara de pesca (pesca peixes e tesouros na beira da água na Área marcada — §3.4). */
    public static final DeferredItem<GolemPartItem> FISHING_ROD_PART =
            ITEMS.registerItem("fishing_rod_part", props -> new GolemPartItem(props, PartSlot.ARMS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    // ---- peças de pecuária automatizada (§3.2 e §6)
    /** Braços: tesoura de golem (tosquia ovelhas na Área marcada e entrega lã). */
    public static final DeferredItem<GolemPartItem> GOLEM_SHEARS =
            ITEMS.registerItem("golem_shears", props -> new GolemPartItem(props, PartSlot.ARMS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Braços: balde de madeira (ordenha vacas e coleta água na Área marcada). */
    public static final DeferredItem<GolemPartItem> WOODEN_BUCKET_PART =
            ITEMS.registerItem("wooden_bucket_part", props -> new GolemPartItem(props, PartSlot.ARMS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Braços: balde de ferro (coleta lava, água e ordenha vacas na Área marcada — §3.4). */
    public static final DeferredItem<GolemPartItem> IRON_BUCKET_PART =
            ITEMS.registerItem("iron_bucket_part", props -> new GolemPartItem(props, PartSlot.ARMS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Braços: cesto de ração (reproduz animais na Área marcada respeitando teto populacional). */
    public static final DeferredItem<GolemPartItem> FEED_BASKET =
            ITEMS.registerItem("feed_basket", props -> new GolemPartItem(props, PartSlot.ARMS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    /** Braços: cutelo de golem (abate excedente de animais adultos na Área; exige Cérebro Simples). */
    public static final DeferredItem<GolemPartItem> GOLEM_CLEAVER =
            ITEMS.registerItem("golem_cleaver", props -> new GolemPartItem(props, PartSlot.ARMS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    // ---- habitats (Farm de Borboletas — §5.1)
    /** Braços: cata-insetos (captura borboletas em habitats de Bloco de Açúcar + flores). */
    public static final DeferredItem<GolemPartItem> BUG_NET =
            ITEMS.registerItem("bug_net", props -> new GolemPartItem(props, PartSlot.ARMS, GolemPartItem.Stats.NONE),
                    new Item.Properties().stacksTo(16));

    public static final DeferredItem<Item> GOLDEN_BUTTERFLY = ITEMS.registerSimpleItem("golden_butterfly");
    public static final DeferredItem<Item> AZURE_BUTTERFLY = ITEMS.registerSimpleItem("azure_butterfly");
    public static final DeferredItem<Item> CRIMSON_BUTTERFLY = ITEMS.registerSimpleItem("crimson_butterfly");
    public static final DeferredItem<Item> EMERALD_BUTTERFLY = ITEMS.registerSimpleItem("emerald_butterfly");

    // ---- espólios dos Blobs de Carne (§8.4) e itens processados (§8.3)
    public static final DeferredItem<Item> BLOB_ESSENCE = ITEMS.registerSimpleItem("blob_essence");
    public static final DeferredItem<Item> BLOB_CORE = ITEMS.registerSimpleItem("blob_core");
    public static final DeferredItem<Item> ELECTRIFIED_INGOT = ITEMS.registerSimpleItem("electrified_ingot");
    /** Combustível feito no Decantador com suco e sementes (D93); o tempo de queima vem dos dados (furnace_fuels). */
    public static final DeferredItem<com.golemmancy.item.DescribedItem> SEED_OIL = ITEMS.registerItem("seed_oil", com.golemmancy.item.DescribedItem::new);

    // ---- blocos das estruturas
    public static final DeferredItem<BlockItem> GOLEM_PORT = ITEMS.registerSimpleBlockItem(ModBlocks.GOLEM_PORT);
    public static final DeferredItem<BlockItem> UPGRADE_PORT = ITEMS.registerSimpleBlockItem(ModBlocks.UPGRADE_PORT);
    public static final DeferredItem<StationControllerItem> GREAT_FURNACE = ITEMS.registerItem("great_furnace",
            properties -> new StationControllerItem(ModBlocks.GREAT_FURNACE.get(), properties));

    // ---- armazenamento
    public static final DeferredItem<StationControllerItem> SHELF = ITEMS.registerItem("shelf",
            properties -> new StationControllerItem(ModBlocks.SHELF.get(), properties));
    public static final DeferredItem<BlockItem> STORAGE_INTERFACE = ITEMS.registerSimpleBlockItem(ModBlocks.STORAGE_INTERFACE);
    public static final DeferredItem<BlockItem> CONNECTOR = ITEMS.registerSimpleBlockItem(ModBlocks.CONNECTOR);
    public static final DeferredItem<BlockItem> DELIVERY_INTERFACE = ITEMS.registerSimpleBlockItem(ModBlocks.DELIVERY_INTERFACE);
    public static final DeferredItem<BlockItem> SUGAR_BLOCK = ITEMS.registerSimpleBlockItem(ModBlocks.SUGAR_BLOCK);
    public static final DeferredItem<BlockItem> CONTROL_CHAIR = ITEMS.registerSimpleBlockItem(ModBlocks.CONTROL_CHAIR);

    // ---- energia
    public static final DeferredItem<StationControllerItem> POWER_GENERATOR = ITEMS.registerItem("power_generator",
            properties -> new StationControllerItem(ModBlocks.POWER_GENERATOR.get(), properties));
    public static final DeferredItem<StationControllerItem> CHARGING_STATION = ITEMS.registerItem("charging_station",
            properties -> new StationControllerItem(ModBlocks.CHARGING_STATION.get(), properties));
    public static final DeferredItem<StationControllerItem> CHARGING_STATION_2 = ITEMS.registerItem("charging_station_2",
            properties -> new StationControllerItem(ModBlocks.CHARGING_STATION_2.get(), properties));
    public static final DeferredItem<StationControllerItem> CHARGING_STATION_4 = ITEMS.registerItem("charging_station_4",
            properties -> new StationControllerItem(ModBlocks.CHARGING_STATION_4.get(), properties));
    public static final DeferredItem<BlockItem> ROTATION_PORT = ITEMS.registerSimpleBlockItem(ModBlocks.ROTATION_PORT);
    public static final DeferredItem<BlockItem> GEARBOX = ITEMS.registerSimpleBlockItem(ModBlocks.GEARBOX);

    // ---- oficina
    public static final DeferredItem<StationControllerItem> ADVANCED_TABLE = ITEMS.registerItem("advanced_table",
            properties -> new StationControllerItem(ModBlocks.ADVANCED_TABLE.get(), properties));
    public static final DeferredItem<StationControllerItem> GOLEM_ASSEMBLER = ITEMS.registerItem("golem_assembler",
            properties -> new StationControllerItem(ModBlocks.GOLEM_ASSEMBLER.get(), properties));

    // ---- líquidos (Bombas e Estoques de Líquidos funcionais)
    public static final DeferredItem<StationControllerItem> JUICE_PUMP = ITEMS.registerItem("juice_pump",
            properties -> new StationControllerItem(ModBlocks.JUICE_PUMP.get(), properties));
    public static final DeferredItem<StationControllerItem> WATER_PUMP = ITEMS.registerItem("water_pump",
            properties -> new StationControllerItem(ModBlocks.WATER_PUMP.get(), properties));
    public static final DeferredItem<StationControllerItem> LAVA_PUMP = ITEMS.registerItem("lava_pump",
            properties -> new StationControllerItem(ModBlocks.LAVA_PUMP.get(), properties));
    public static final DeferredItem<StationControllerItem> SMALL_FLUID_STOCK = ITEMS.registerItem("small_fluid_stock",
            properties -> new StationControllerItem(ModBlocks.SMALL_FLUID_STOCK.get(), properties));
    public static final DeferredItem<StationControllerItem> LARGE_FLUID_STOCK = ITEMS.registerItem("large_fluid_stock",
            properties -> new StationControllerItem(ModBlocks.LARGE_FLUID_STOCK.get(), properties));
    public static final DeferredItem<StationControllerItem> SMALL_ITEM_STOCK = ITEMS.registerItem("small_item_stock",
            properties -> new StationControllerItem(ModBlocks.SMALL_ITEM_STOCK.get(), properties));
    public static final DeferredItem<StationControllerItem> LARGE_ITEM_STOCK = ITEMS.registerItem("large_item_stock",
            properties -> new StationControllerItem(ModBlocks.LARGE_ITEM_STOCK.get(), properties));
    public static final DeferredItem<StationControllerItem> SMALL_ENERGY_STOCK = ITEMS.registerItem("small_energy_stock",
            properties -> new StationControllerItem(ModBlocks.SMALL_ENERGY_STOCK.get(), properties));
    public static final DeferredItem<StationControllerItem> LARGE_ENERGY_STOCK = ITEMS.registerItem("large_energy_stock",
            properties -> new StationControllerItem(ModBlocks.LARGE_ENERGY_STOCK.get(), properties));

    // ---- mineradoras (Etapa 10)
    public static final DeferredItem<StationControllerItem> BASIC_MINER = ITEMS.registerItem("basic_miner",
            properties -> new StationControllerItem(ModBlocks.BASIC_MINER.get(), properties));
    public static final DeferredItem<StationControllerItem> MEDIUM_MINER = ITEMS.registerItem("medium_miner",
            properties -> new StationControllerItem(ModBlocks.MEDIUM_MINER.get(), properties));
    public static final DeferredItem<StationControllerItem> ADVANCED_MINER = ITEMS.registerItem("advanced_miner",
            properties -> new StationControllerItem(ModBlocks.ADVANCED_MINER.get(), properties));

    // ---- pesquisa e cérebros (Etapa 11)
    public static final DeferredItem<StationControllerItem> BRAIN_CULTIVATOR = ITEMS.registerItem("brain_cultivator",
            properties -> new StationControllerItem(ModBlocks.BRAIN_CULTIVATOR.get(), properties));
    public static final DeferredItem<BlockItem> RESEARCH_BENCH = ITEMS.registerSimpleBlockItem(ModBlocks.RESEARCH_BENCH);
    public static final DeferredItem<ResearchBookItem> RESEARCH_BOOK = ITEMS.registerItem("research_book",
            ResearchBookItem::new, new Item.Properties().stacksTo(1));

    // ---- combate e portal dimensional (Etapa 13)
    public static final DeferredItem<StationControllerItem> DIMENSIONAL_PORTAL = ITEMS.registerItem("dimensional_portal",
            properties -> new StationControllerItem(ModBlocks.DIMENSIONAL_PORTAL.get(), properties));

    // ---- fim de jogo: Golem Mãe (Etapa 14)
    public static final DeferredItem<StationControllerItem> MOTHER_ASSEMBLER = ITEMS.registerItem("mother_assembler",
            properties -> new StationControllerItem(ModBlocks.MOTHER_ASSEMBLER.get(), properties));
    public static final DeferredItem<LoveForChildrenItem> LOVE_FOR_CHILDREN = ITEMS.registerItem("love_for_children",
            LoveForChildrenItem::new, new Item.Properties());

    // ---- estações especializadas (Etapa 15)
    public static final DeferredItem<StationControllerItem> WOOD_PROCESSOR = ITEMS.registerItem("wood_processor",
            properties -> new StationControllerItem(ModBlocks.WOOD_PROCESSOR.get(), properties));
    public static final DeferredItem<StationControllerItem> AQUATIC_FARM = ITEMS.registerItem("aquatic_farm",
            properties -> new StationControllerItem(ModBlocks.AQUATIC_FARM.get(), properties));
    public static final DeferredItem<StationControllerItem> MOB_TRAP = ITEMS.registerItem("mob_trap",
            properties -> new StationControllerItem(ModBlocks.MOB_TRAP.get(), properties));
    public static final DeferredItem<StationControllerItem> ELECTRIFIER = ITEMS.registerItem("electrifier",
            properties -> new StationControllerItem(ModBlocks.ELECTRIFIER.get(), properties));

    // ---- estações finais (Etapa 16 — 100% das estruturas funcionais)
    public static final DeferredItem<StationControllerItem> JUICER = ITEMS.registerItem("juicer",
            properties -> new StationControllerItem(ModBlocks.JUICER.get(), properties));
    public static final DeferredItem<StationControllerItem> DECANTER = ITEMS.registerItem("decanter",
            properties -> new StationControllerItem(ModBlocks.DECANTER.get(), properties));
    public static final DeferredItem<StationControllerItem> DISTANT_TRANSPORT = ITEMS.registerItem("distant_transport",
            properties -> new StationControllerItem(ModBlocks.DISTANT_TRANSPORT.get(), properties));

    // ---- upgrades de estrutura (Manivela 2×2 + Nether 2×2 + 3 blocos únicos — D103)
    public static final DeferredItem<StationControllerItem> CRANK_UPGRADE = ITEMS.registerItem("crank_upgrade",
            properties -> new StationControllerItem(ModBlocks.CRANK_UPGRADE.get(), properties));
    public static final DeferredItem<StationControllerItem> NETHER_UPGRADE = ITEMS.registerItem("nether_upgrade",
            properties -> new StationControllerItem(ModBlocks.NETHER_UPGRADE.get(), properties));
    public static final DeferredItem<BlockItem> COMBUSTION_UPGRADE = ITEMS.registerSimpleBlockItem(ModBlocks.COMBUSTION_UPGRADE);
    public static final DeferredItem<BlockItem> ENERGY_UPGRADE = ITEMS.registerSimpleBlockItem(ModBlocks.ENERGY_UPGRADE);
    public static final DeferredItem<BlockItem> FLUID_UPGRADE = ITEMS.registerSimpleBlockItem(ModBlocks.FLUID_UPGRADE);

    // ---- golems montados (produzidos na Montadora de Golems)
    public static final DeferredItem<AssembledGolemItem> ASSEMBLED_STRAW_GOLEM = ITEMS.registerItem("assembled_straw_golem",
            props -> new AssembledGolemItem(props, ModEntities.STRAW_GOLEM), new Item.Properties().stacksTo(16));
    public static final DeferredItem<AssembledGolemItem> ASSEMBLED_WOOD_GOLEM = ITEMS.registerItem("assembled_wood_golem",
            props -> new AssembledGolemItem(props, ModEntities.WOOD_GOLEM), new Item.Properties().stacksTo(16));
    public static final DeferredItem<AssembledGolemItem> ASSEMBLED_WOOL_GOLEM = ITEMS.registerItem("assembled_wool_golem",
            props -> new AssembledGolemItem(props, ModEntities.WOOL_GOLEM), new Item.Properties().stacksTo(16));
    public static final DeferredItem<AssembledGolemItem> ASSEMBLED_CLAY_GOLEM = ITEMS.registerItem("assembled_clay_golem",
            props -> new AssembledGolemItem(props, ModEntities.CLAY_GOLEM), new Item.Properties().stacksTo(16));
    public static final DeferredItem<AssembledGolemItem> ASSEMBLED_COPPER_GOLEM = ITEMS.registerItem("assembled_copper_golem",
            props -> new AssembledGolemItem(props, ModEntities.COPPER_GOLEM), new Item.Properties().stacksTo(16));
    public static final DeferredItem<AssembledGolemItem> ASSEMBLED_STONE_GOLEM = ITEMS.registerItem("assembled_stone_golem",
            props -> new AssembledGolemItem(props, ModEntities.STONE_GOLEM), new Item.Properties().stacksTo(16));
    public static final DeferredItem<AssembledGolemItem> ASSEMBLED_IRON_GOLEM = ITEMS.registerItem("assembled_iron_golem",
            props -> new AssembledGolemItem(props, ModEntities.IRON_GOLEM), new Item.Properties().stacksTo(16));

    /** Ferramenta de ordens simples: seleciona golems e marca baús de coleta e entrega. */
    public static final DeferredItem<CommandBatonItem> COMMAND_BATON =
            ITEMS.registerItem("command_baton", CommandBatonItem::new, new Item.Properties().stacksTo(1));

    /** Varinha de recolher: guarda um golem inteiro (peças, carga, buff e ordens) num item (§3.8). */
    public static final DeferredItem<RecallWandItem> RECALL_WAND =
            ITEMS.registerItem("recall_wand", RecallWandItem::new, new Item.Properties().stacksTo(1));

    /** Golem recolhido pela Varinha de Recolher (clique num bloco para colocá-lo de volta igual). */
    public static final DeferredItem<PackedGolemItem> PACKED_GOLEM =
            ITEMS.registerItem("packed_golem", PackedGolemItem::new, new Item.Properties().stacksTo(1));

    /** Cartão de configuração: salva e aplica ordens de golems (pode ficar guardado em baús — §4.6). */
    public static final DeferredItem<ConfigCardItem> CONFIG_CARD =
            ITEMS.registerItem("config_card", ConfigCardItem::new, new Item.Properties().stacksTo(1));

    /** Detector de chunks especiais: mostra se a chunk tem Suco, Lava ou é Rica em Minérios (§8.1). */
    public static final DeferredItem<ChunkDetectorItem> CHUNK_DETECTOR =
            ITEMS.registerItem("chunk_detector", ChunkDetectorItem::new, new Item.Properties().stacksTo(1));

    /** Balde de Suco: transporta 1.000 mB de Suco (obtido da Bomba de Suco). */
    public static final DeferredItem<BucketItem> JUICE_BUCKET =
            ITEMS.register("juice_bucket", () -> new BucketItem(ModFluids.JUICE.get(),
                    new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));

    public static final DeferredItem<DeferredSpawnEggItem> STRAW_GOLEM_SPAWN_EGG =
            ITEMS.register("straw_golem_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.STRAW_GOLEM, 0xE3C26B, 0x9C2B23, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> WOOD_GOLEM_SPAWN_EGG =
            ITEMS.register("wood_golem_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.WOOD_GOLEM, 0x6B5130, 0x3F7A2C, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> WOOL_GOLEM_SPAWN_EGG =
            ITEMS.register("wool_golem_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.WOOL_GOLEM, 0xF2F2F2, 0xE3C26B, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> CLAY_GOLEM_SPAWN_EGG =
            ITEMS.register("clay_golem_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.CLAY_GOLEM, 0x985E43, 0x6E4230, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> COPPER_GOLEM_SPAWN_EGG =
            ITEMS.register("copper_golem_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.COPPER_GOLEM, 0xC86B49, 0x52A892, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> STONE_GOLEM_SPAWN_EGG =
            ITEMS.register("stone_golem_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.STONE_GOLEM, 0x7A7A7A, 0x4A4A4A, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> IRON_GOLEM_SPAWN_EGG =
            ITEMS.register("iron_golem_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.IRON_GOLEM, 0xDCDCDC, 0x8F8F8F, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> FLESH_BLOB_SPAWN_EGG =
            ITEMS.register("flesh_blob_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.FLESH_BLOB, 0x8A1C2E, 0xE85A70, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> MOTHER_GOLEM_SPAWN_EGG =
            ITEMS.register("mother_golem_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.MOTHER_GOLEM, 0x2B2433, 0xE8B923, new Item.Properties()));

    private ModItems() {}
}
