package com.golemmancy.gametest;

import java.util.List;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.ClayGolem;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModDataComponents;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModItems;
import com.golemmancy.structure.StationControllerBlock;
import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.assembler.GolemAssemblerBlockEntity;
import com.golemmancy.structure.assembler.GolemAssemblerRecipes;
import com.golemmancy.structure.assembler.GolemAssemblyRecipe;
import com.golemmancy.structure.energy.ChargingStationBlockEntity;
import com.golemmancy.structure.furnace.GreatFurnaceBlockEntity;
import com.golemmancy.structure.table.AdvancedTableBlockEntity;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Testes da Etapa 8: Golem de Argila, bônus de produção, crafting livre (D97),
 * Mesa Avançada, Montadora de Golems, itens de golems montados e Carregador de Campo.
 */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class WorkshopGameTests {
    private static final String SMALL = "empty_7x4x7";
    private static final String MEDIUM = "empty_11x12x11";

    private static void floor(GameTestHelper helper, int size) {
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        }
    }

    /** Constrói e monta uma Mesa Avançada (3×2×3) com frente para o norte; controlador em {@code ctrl}. */
    private static AdvancedTableBlockEntity buildTable(GameTestHelper helper, BlockPos ctrl) {
        int cx = ctrl.getX();
        int cy = ctrl.getY();
        int cz = ctrl.getZ();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = 0; dz <= 2; dz++) {
                helper.setBlock(new BlockPos(cx + dx, cy - 1, cz + dz), Blocks.OAK_PLANKS);
                helper.setBlock(new BlockPos(cx + dx, cy, cz + dz), Blocks.SMOOTH_STONE);
            }
        }
        helper.setBlock(new BlockPos(cx, cy, cz + 1), Blocks.CRAFTING_TABLE);
        helper.setBlock(new BlockPos(cx - 1, cy, cz + 1), ModBlocks.GOLEM_PORT.get());
        helper.setBlock(new BlockPos(cx + 1, cy, cz + 1), ModBlocks.GOLEM_PORT.get());
        helper.setBlock(new BlockPos(cx - 1, cy, cz + 2), ModBlocks.UPGRADE_PORT.get());
        helper.setBlock(new BlockPos(cx, cy, cz + 2), ModBlocks.UPGRADE_PORT.get());
        helper.setBlock(new BlockPos(cx + 1, cy, cz + 2), ModBlocks.UPGRADE_PORT.get());
        helper.setBlock(ctrl, ModBlocks.ADVANCED_TABLE.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        AdvancedTableBlockEntity table = helper.getBlockEntity(ctrl);
        table.tryForm();
        helper.assertTrue(table.isFormed(), "Mesa Avançada não montou");
        helper.assertTrue(table.getUpgradePorts().size() == 3,
                "Mesa Avançada devia ter 3 Portos de Upgrade: " + table.getUpgradePorts().size());
        return table;
    }

    /** Constrói e monta uma Montadora de Golems (3×3×3) com frente para o norte; controlador em {@code ctrl}. */
    private static GolemAssemblerBlockEntity buildAssembler(GameTestHelper helper, BlockPos ctrl) {
        int cx = ctrl.getX();
        int cy = ctrl.getY();
        int cz = ctrl.getZ();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = 0; dz <= 2; dz++) {
                helper.setBlock(new BlockPos(cx + dx, cy - 1, cz + dz), Blocks.STONE_BRICKS);
                helper.setBlock(new BlockPos(cx + dx, cy + 1, cz + dz), Blocks.OAK_PLANKS);
                if (dx == 0 && dz == 1) continue;
                helper.setBlock(new BlockPos(cx + dx, cy, cz + dz), Blocks.TERRACOTTA);
            }
        }
        helper.setBlock(new BlockPos(cx - 1, cy, cz + 1), ModBlocks.GOLEM_PORT.get());
        helper.setBlock(new BlockPos(cx + 1, cy, cz + 1), ModBlocks.GOLEM_PORT.get());
        helper.setBlock(new BlockPos(cx - 1, cy, cz + 2), ModBlocks.UPGRADE_PORT.get());
        helper.setBlock(new BlockPos(cx + 1, cy, cz + 2), ModBlocks.UPGRADE_PORT.get());
        helper.setBlock(ctrl, ModBlocks.GOLEM_ASSEMBLER.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        GolemAssemblerBlockEntity assembler = helper.getBlockEntity(ctrl);
        assembler.tryForm();
        helper.assertTrue(assembler.isFormed(), "Montadora de Golems não montou");
        helper.assertTrue(assembler.getUpgradePorts().size() == 2,
                "Montadora devia ter 2 Portos de Upgrade: " + assembler.getUpgradePorts().size());
        return assembler;
    }

    /** Constrói e monta um Fornão com frente para o norte; controlador em {@code ctrl}. */
    private static GreatFurnaceBlockEntity buildFurnace(GameTestHelper helper, BlockPos ctrl) {
        int cx = ctrl.getX();
        int cy = ctrl.getY();
        int cz = ctrl.getZ();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = 0; dz <= 2; dz++) {
                    if (dx == 0 && dy == 0 && dz == 1) continue;
                    helper.setBlock(new BlockPos(cx + dx, cy + dy, cz + dz), Blocks.BRICKS);
                }
            }
        }
        helper.setBlock(new BlockPos(cx - 1, cy, cz + 1), ModBlocks.GOLEM_PORT.get());
        helper.setBlock(new BlockPos(cx + 1, cy, cz + 1), ModBlocks.GOLEM_PORT.get());
        helper.setBlock(new BlockPos(cx, cy, cz + 2), ModBlocks.UPGRADE_PORT.get());
        helper.setBlock(ctrl, ModBlocks.GREAT_FURNACE.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        GreatFurnaceBlockEntity furnace = helper.getBlockEntity(ctrl);
        furnace.tryForm();
        helper.assertTrue(furnace.isFormed(), "Fornão não montou");
        return furnace;
    }

    /** Chapéu de Palha recusa terracota; Coração de Despertar desperta o Golem de Argila e é consumido. */
    @GameTest(template = SMALL)
    public static void strawHatSpawnsClayGolem(GameTestHelper helper) {
        floor(helper, 7);
        BlockPos bottom = new BlockPos(3, 1, 3);
        BlockPos top = new BlockPos(3, 2, 3);
        helper.setBlock(bottom, Blocks.TERRACOTTA);
        helper.setBlock(top, Blocks.TERRACOTTA);

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos absTop = helper.absolutePos(top);

        // Chapéu de palha sozinho não desperta mais terracota (só palha).
        ItemStack hat = new ItemStack(ModItems.STRAW_HAT.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, hat);
        hat.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absTop), Direction.UP, absTop, false)));
        helper.assertBlockPresent(Blocks.TERRACOTTA, top);
        helper.assertFalse(hat.isEmpty(), "Chapéu de palha foi gasto na terracota");

        // Coração de Despertar acorda o Golem de Argila e é consumido.
        ItemStack core = new ItemStack(ModItems.AWAKENING_CORE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, core);
        core.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absTop), Direction.UP, absTop, false)));

        helper.assertTrue(core.isEmpty(), "Coração de Despertar não foi consumido");
        helper.assertBlockPresent(Blocks.AIR, bottom);
        helper.assertBlockPresent(Blocks.AIR, top);
        List<ClayGolem> golems = helper.getLevel().getEntitiesOfClass(ClayGolem.class,
                new AABB(helper.absolutePos(bottom)).inflate(2.0));
        helper.assertTrue(golems.size() == 1, "esperava 1 Golem de Argila, achou " + golems.size());
        ClayGolem clay = golems.getFirst();
        helper.assertTrue(clay.getMaxHealth() == 16.0F, "vida da argila: " + clay.getMaxHealth());
        helper.assertTrue(clay.getCarryCapacity() == 12, "carga da argila: " + clay.getCarryCapacity());
        helper.assertTrue(clay.hasLegsSlot() && clay.getCoreSlotCount() == 2 && clay.getMaxBrainTier() == 2,
                "encaixes da argila incorretos");
        helper.succeed();
    }

    /** Golem de Argila cozinha mais rápido no Fornão; crafting livre é ~25% mais lento (D97). */
    @GameTest(template = MEDIUM, timeoutTicks = 400)
    public static void claySpeedBonusAndFreeCraftingSlower(GameTestHelper helper) {
        floor(helper, 11);
        GreatFurnaceBlockEntity clayFurnace = buildFurnace(helper, new BlockPos(2, 2, 5));
        GreatFurnaceBlockEntity strawFurnace = buildFurnace(helper, new BlockPos(8, 2, 5));

        ClayGolem clay = helper.spawn(ModEntities.CLAY_GOLEM.get(), new BlockPos(2, 1, 4));
        clay.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.OVEN_GLOVES.get()));
        clayFurnace.replaceOperator(clay);

        StrawGolem straw = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(8, 1, 4));
        straw.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.OVEN_GLOVES.get()));
        strawFurnace.replaceOperator(straw);

        clayFurnace.designateFrom(new ItemStack(Items.RAW_IRON));
        strawFurnace.toggleFreeCrafting(); // palha + crafting livre = bem mais lento que argila + receita designada

        clayFurnace.getItems().setStackInSlot(0, new ItemStack(Items.RAW_IRON, 4));
        clayFurnace.getItems().setStackInSlot(GreatFurnaceBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL, 2));
        strawFurnace.getItems().setStackInSlot(0, new ItemStack(Items.RAW_IRON, 4));
        strawFurnace.getItems().setStackInSlot(GreatFurnaceBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL, 2));

        helper.runAtTickTime(200, () -> {
            int clayOut = clayFurnace.getItems().getStackInSlot(GreatFurnaceBlockEntity.OUTPUT_START).getCount();
            int strawOut = strawFurnace.getItems().getStackInSlot(GreatFurnaceBlockEntity.OUTPUT_START).getCount();
            helper.assertTrue(clayOut > strawOut,
                    "Argila designado (" + clayOut + ") devia produzir mais que Palha livre (" + strawOut + ")");
            Golemmancy.LOGGER.info("[teste] Fornão em 200 ticks: Argila(designado)={} Palha(livre)={}", clayOut, strawOut);
            helper.succeed();
        });
    }

    /**
     * Mesa Avançada com receita designada (espada de ferro: 2 ferros + 1 graveto):
     * porto recusa lixo e não entope o espaço do graveto com ferro; golems abastecem e recolhem.
     */
    @GameTest(template = MEDIUM, timeoutTicks = 600)
    public static void advancedTableLineWithSmartPorts(GameTestHelper helper) {
        floor(helper, 11);
        BlockPos ctrl = new BlockPos(5, 2, 5);
        AdvancedTableBlockEntity table = buildTable(helper, ctrl);

        ClayGolem op = helper.spawn(ModEntities.CLAY_GOLEM.get(), new BlockPos(5, 1, 4));
        op.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.LEATHER_GLOVES.get()));
        table.replaceOperator(op);

        // Desenha espada de ferro (col 1: ferro em 1 e 4, graveto em 7).
        table.setPatternSlot(1, new ItemStack(Items.IRON_INGOT));
        table.setPatternSlot(4, new ItemStack(Items.IRON_INGOT));
        table.setPatternSlot(7, new ItemStack(Items.STICK));
        helper.assertTrue(table.getDesignatedResult().is(Items.IRON_SWORD), "prévia não deu espada de ferro");

        // Porto recusa pedra (não está na receita) e aceita ferro e graveto nos espaços certos.
        IItemHandler port = table.getPortItemHandler();
        helper.assertTrue(port.insertItem(1, new ItemStack(Items.COBBLESTONE, 2), false).getCount() == 2,
                "porto aceitou pedra fora da receita");

        BlockPos srcPos = new BlockPos(1, 1, 5);
        BlockPos dstPos = new BlockPos(9, 1, 5);
        helper.setBlock(srcPos, Blocks.CHEST);
        helper.setBlock(dstPos, Blocks.CHEST);
        ChestBlockEntity src = helper.getBlockEntity(srcPos);
        ChestBlockEntity dst = helper.getBlockEntity(dstPos);
        src.setItem(0, new ItemStack(Items.IRON_INGOT, 4));
        src.setItem(1, new ItemStack(Items.STICK, 2));
        src.setItem(2, new ItemStack(Items.COBBLESTONE, 5));

        StrawGolem supplier = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2, 1, 5));
        supplier.setPickupPos(helper.absolutePos(srcPos));
        supplier.setDropoffPos(helper.absolutePos(new BlockPos(4, 2, 6)));

        StrawGolem collector = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(8, 1, 5));
        collector.setPickupPos(helper.absolutePos(new BlockPos(6, 2, 6)));
        collector.setDropoffPos(helper.absolutePos(dstPos));

        helper.succeedWhen(() -> {
            helper.assertTrue(dst.countItem(Items.IRON_SWORD) == 2, "espadas no destino: " + dst.countItem(Items.IRON_SWORD));
            helper.assertTrue(src.countItem(Items.COBBLESTONE) == 5, "golem levou pedra para a Mesa Avançada");
            Golemmancy.LOGGER.info("[teste] linha da Mesa Avançada produziu 2 espadas no tick {}", helper.getTick());
        });
    }

    /** Mesa Avançada em modo crafting livre transforma troncos em tábuas sem desenhar receita. */
    @GameTest(template = SMALL, timeoutTicks = 250)
    public static void advancedTableFreeCrafting(GameTestHelper helper) {
        floor(helper, 7);
        AdvancedTableBlockEntity table = buildTable(helper, new BlockPos(3, 2, 3));
        ClayGolem op = helper.spawn(ModEntities.CLAY_GOLEM.get(), new BlockPos(3, 1, 2));
        op.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.LEATHER_GLOVES.get()));
        table.replaceOperator(op);

        table.toggleFreeCrafting();
        table.getItems().setStackInSlot(0, new ItemStack(Items.OAK_LOG, 2));

        helper.succeedWhen(() -> {
            int planks = table.getItems().getStackInSlot(AdvancedTableBlockEntity.OUTPUT_START).getCount();
            helper.assertTrue(planks == 8, "tábuas produzidas no modo livre: " + planks);
            Golemmancy.LOGGER.info("[teste] Mesa Avançada (livre) produziu 8 tábuas no tick {}", helper.getTick());
        });
    }

    /** Montadora de Golems exige Argila + Mãos Hábeis, produz Golem de Palha mais barato e o item desperta o golem. */
    @GameTest(template = SMALL, timeoutTicks = 400)
    public static void assemblerBuildsCheaperGolemAndWakesIt(GameTestHelper helper) {
        floor(helper, 7);
        GolemAssemblerBlockEntity assembler = buildAssembler(helper, new BlockPos(3, 2, 3));

        StrawGolem straw = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(1, 1, 1));
        helper.assertFalse(assembler.canOperate(straw), "Montadora não devia aceitar Golem de Palha");

        ClayGolem op = helper.spawn(ModEntities.CLAY_GOLEM.get(), new BlockPos(3, 1, 2));
        // Sem Mãos Hábeis, não deve trabalhar.
        assembler.replaceOperator(op);
        assembler.selectRecipeById("straw_golem");
        IItemHandler port = assembler.getPortItemHandler();
        helper.assertTrue(port.insertItem(0, new ItemStack(Items.COBBLESTONE, 1), false).getCount() == 1,
                "porto da Montadora aceitou pedra");
        helper.assertTrue(port.insertItem(0, new ItemStack(Items.HAY_BLOCK, 1), false).isEmpty(), "recusou fardo");
        helper.assertTrue(port.insertItem(1, new ItemStack(Items.WHEAT, 2), false).isEmpty(), "recusou trigo");

        helper.runAtTickTime(40, () -> {
            helper.assertTrue(assembler.getStatus() == StationStatus.WRONG_PART, "devia acusar peça errada: " + assembler.getStatus());
            op.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.NIMBLE_HANDS.get()));
        });

        helper.succeedWhen(() -> {
            ItemStack out = assembler.getItems().getStackInSlot(GolemAssemblerBlockEntity.OUTPUT_START);
            helper.assertTrue(out.is(ModItems.ASSEMBLED_STRAW_GOLEM.get()), "saída da Montadora: " + out);

            // Usa o item no chão: precisa despertar um StrawGolem com chapéu.
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            ItemStack copy = out.copy();
            player.setItemInHand(InteractionHand.MAIN_HAND, copy);
            BlockPos spot = helper.absolutePos(new BlockPos(5, 0, 1));
            copy.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(spot), Direction.UP, spot, false)));
            List<StrawGolem> woken = helper.getLevel().getEntitiesOfClass(StrawGolem.class,
                    new AABB(helper.absolutePos(new BlockPos(5, 1, 1))).inflate(1.5));
            helper.assertTrue(woken.size() == 1 && woken.getFirst().hasBrain(), "golem montado não acordou com cérebro");
            Golemmancy.LOGGER.info("[teste] Montadora produziu e acordou Golem de Palha no tick {}", helper.getTick());
        });
    }

    /** Carregador de Campo anda pela área, religa golem desligado e ignora golem fora da área. */
    @GameTest(template = MEDIUM, timeoutTicks = 400)
    public static void fieldChargerRevivesWoundDownInsideArea(GameTestHelper helper) {
        floor(helper, 11);
        StrawGolem charger = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(3, 1, 3));
        charger.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.FIELD_CHARGER.get()));
        charger.setArea(helper.absolutePos(new BlockPos(3, 1, 3)), 2); // x 1..5, z 1..5

        StrawGolem inside = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(5, 1, 5));
        inside.setWind(0); // desligado dentro da área

        StrawGolem outside = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(9, 1, 9));
        outside.setWind(0); // desligado fora da área

        helper.succeedWhen(() -> {
            helper.assertFalse(inside.isWoundDown(), "golem dentro da área continuou desligado");
            helper.assertTrue(inside.getWindPercent() >= 90, "corda do colega: " + inside.getWindPercent());
            helper.assertTrue(outside.isWoundDown(), "carregador recarregou golem fora da área!");
            helper.assertTrue(charger.getWind() < charger.getMaxWind(), "carregador não gastou própria corda");
            Golemmancy.LOGGER.info("[teste] Carregador de Campo religou colega para {}% no tick {}",
                    inside.getWindPercent(), helper.getTick());
        });
    }

    /** Golem de Argila ferido se conserta na Estação de Carregamento usando bolas de argila. */
    @GameTest(template = MEDIUM, timeoutTicks = 350)
    public static void clayGolemRepairsWithClayBalls(GameTestHelper helper) {
        floor(helper, 11);
        BlockPos ctrl = new BlockPos(5, 2, 6);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = 0; dz <= 2; dz++) {
                helper.setBlock(new BlockPos(5 + dx, 1, 6 + dz), Blocks.STONE_BRICKS);
                if (dx == 0 && dz == 1) continue;
                helper.setBlock(new BlockPos(5 + dx, 2, 6 + dz), Blocks.OAK_PLANKS);
            }
        }
        helper.setBlock(new BlockPos(4, 2, 7), ModBlocks.GOLEM_PORT.get());
        helper.setBlock(new BlockPos(6, 2, 7), ModBlocks.UPGRADE_PORT.get());
        helper.setBlock(new BlockPos(5, 2, 8), ModBlocks.ROTATION_PORT.get());
        helper.setBlock(ctrl, ModBlocks.CHARGING_STATION.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        ChargingStationBlockEntity station = helper.getBlockEntity(ctrl);
        station.tryForm();
        station.getPortItemHandler().insertItem(0, new ItemStack(Items.CLAY_BALL, 2), false);

        ClayGolem clay = helper.spawn(ModEntities.CLAY_GOLEM.get(), new BlockPos(5, 1, 3));
        clay.setHealth(8.0F); // metade de 16 → precisa de 2 bolas de argila (+4 cada)

        helper.succeedWhen(() -> {
            helper.assertTrue(clay.getHealth() == clay.getMaxHealth(), "Argila não curou: " + clay.getHealth());
            helper.assertTrue(station.getItems().getStackInSlot(0).isEmpty(), "bolas de argila não foram consumidas");
            Golemmancy.LOGGER.info("[teste] Golem de Argila se consertou com argila no tick {}", helper.getTick());
        });
    }

    /**
     * Catalisadores na Montadora: Redstone acelera +50%; Pó de Pedra Luminosa gera Golem Vigoroso
     * (+25% corda máxima e +20% vida), preservado ao acordar no chão e ao salvar no NBT.
     */
    @GameTest(template = MEDIUM, timeoutTicks = 400)
    public static void assemblerCatalystsSpeedAndVigorousBoost(GameTestHelper helper) {
        floor(helper, 11);
        GolemAssemblerBlockEntity fast = buildAssembler(helper, new BlockPos(2, 2, 5));
        GolemAssemblerBlockEntity vigor = buildAssembler(helper, new BlockPos(8, 2, 5));

        ClayGolem opA = helper.spawn(ModEntities.CLAY_GOLEM.get(), new BlockPos(2, 1, 4));
        opA.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.NIMBLE_HANDS.get()));
        fast.replaceOperator(opA);

        ClayGolem opB = helper.spawn(ModEntities.CLAY_GOLEM.get(), new BlockPos(8, 1, 4));
        opB.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.NIMBLE_HANDS.get()));
        vigor.replaceOperator(opB);

        fast.selectRecipeById("straw_golem");
        vigor.selectRecipeById("straw_golem");

        // Abastece via porto (inclusive o catalisador!).
        IItemHandler portFast = fast.getPortItemHandler();
        portFast.insertItem(0, new ItemStack(Items.HAY_BLOCK, 2), false);
        portFast.insertItem(1, new ItemStack(Items.WHEAT, 4), false);
        helper.assertTrue(portFast.insertItem(GolemAssemblerBlockEntity.CATALYST_SLOT,
                new ItemStack(Items.REDSTONE, 2), false).isEmpty(), "porto recusou Redstone no catalisador");

        IItemHandler portVigor = vigor.getPortItemHandler();
        portVigor.insertItem(0, new ItemStack(Items.HAY_BLOCK, 1), false);
        portVigor.insertItem(1, new ItemStack(Items.WHEAT, 2), false);
        helper.assertTrue(portVigor.insertItem(GolemAssemblerBlockEntity.CATALYST_SLOT,
                new ItemStack(Items.GLOWSTONE_DUST, 1), false).isEmpty(), "porto recusou Glowstone no catalisador");

        helper.runAtTickTime(135, () -> {
            int fastCount = fast.getItems().getStackInSlot(GolemAssemblerBlockEntity.OUTPUT_START).getCount();
            ItemStack vigorOut = vigor.getItems().getStackInSlot(GolemAssemblerBlockEntity.OUTPUT_START);
            helper.assertTrue(fastCount == 2, "com Redstone (+50%) devia ter montado 2 golems, montou " + fastCount);
            helper.assertTrue(vigorOut.is(ModItems.ASSEMBLED_STRAW_GOLEM.get()), "saída vigorosa: " + vigorOut);
            helper.assertTrue(vigorOut.getOrDefault(ModDataComponents.GOLEM_BOOST.get(), 0) == 1,
                    "item não recebeu buff Vigoroso");
            helper.assertTrue(vigor.getItems().getStackInSlot(GolemAssemblerBlockEntity.CATALYST_SLOT).isEmpty(),
                    "Glowstone não foi consumido");

            // Acorda o golem vigoroso e confere os atributos + NBT.
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            ItemStack copy = vigorOut.copy();
            player.setItemInHand(InteractionHand.MAIN_HAND, copy);
            BlockPos spot = helper.absolutePos(new BlockPos(5, 0, 1));
            copy.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(spot), Direction.UP, spot, false)));

            List<StrawGolem> woken = helper.getLevel().getEntitiesOfClass(StrawGolem.class,
                    new AABB(helper.absolutePos(new BlockPos(5, 1, 1))).inflate(1.5));
            helper.assertTrue(woken.size() == 1, "golem vigoroso não nasceu");
            StrawGolem g = woken.getFirst();
            helper.assertTrue(g.getBoostTier() == 1, "boostTier errado: " + g.getBoostTier());
            helper.assertTrue(g.getMaxWind() == 15000 && g.getWind() == 15000, "corda máxima vigorosa: " + g.getMaxWind());
            helper.assertTrue(g.getMaxHealth() > 9.5F && g.getHealth() == g.getMaxHealth(),
                    "vida máxima vigorosa: " + g.getMaxHealth());

            // Sobrevive ao salvar/carregar NBT.
            CompoundTag tag = new CompoundTag();
            g.addAdditionalSaveData(tag);
            StrawGolem reloaded = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(5, 1, 2));
            reloaded.readAdditionalSaveData(tag);
            helper.assertTrue(reloaded.getBoostTier() == 1 && reloaded.getMaxWind() == 15000 && reloaded.getMaxHealth() > 9.5F,
                    "buff vigoroso não sobreviveu ao NBT");
            Golemmancy.LOGGER.info("[teste] Catalisadores OK: Redstone montou {}, Glowstone gerou Vigoroso ({} corda, {} vida)",
                    fastCount, g.getMaxWind(), g.getMaxHealth());
            helper.succeed();
        });
    }

    /** Receitas da Montadora vêm de JSON (RecipeManager) e o serializer aceita receitas customizadas. */
    @GameTest(template = SMALL)
    public static void assemblerRecipesDataDrivenAndCustomCodec(GameTestHelper helper) {
        var loaded = GolemAssemblerRecipes.all(helper.getLevel());
        helper.assertTrue(loaded.size() >= 13, "esperava ao menos 13 receitas JSON da Montadora, achou " + loaded.size());

        // Simula uma receita customizada de datapack / KubeJS usando item + tag + allow_vigor.
        String customJson = """
                {
                  "ingredients": [
                    { "tag": "minecraft:planks", "count": 3 },
                    { "item": "minecraft:emerald", "count": 1 }
                  ],
                  "result": { "id": "minecraft:diamond", "count": 2 },
                  "ticks": 60,
                  "allow_vigor": false
                }
                """;
        var ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
        GolemAssemblyRecipe custom = GolemAssemblyRecipe.Serializer.CODEC.codec()
                .parse(ops, JsonParser.parseString(customJson))
                .getOrThrow(msg -> new AssertionError("falha ao ler receita customizada: " + msg));

        helper.assertTrue(custom.ingredients().size() == 2, "ingredientes custom: " + custom.ingredients().size());
        helper.assertTrue(custom.ingredients().get(0).count() == 3, "qtd do primeiro ingrediente");
        helper.assertTrue(custom.result().is(Items.DIAMOND) && custom.result().getCount() == 2, "resultado custom");
        helper.assertTrue(custom.ticks() == 60 && !custom.allowVigor(), "ticks/vigor custom");
        helper.succeed();
    }
}
