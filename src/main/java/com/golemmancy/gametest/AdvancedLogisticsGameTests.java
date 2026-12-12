package com.golemmancy.gametest;

import java.util.List;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.BaseGolem;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.entity.WoodGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.item.PackedGolemItem;
import com.golemmancy.item.RecallWandItem;
import com.golemmancy.logistics.DistributionMode;
import com.golemmancy.logistics.GolemConfig;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Testes da Etapa 12: Varinha de Recolher, Copiar/Colar configurações, múltiplos pontos com modos
 * de distribuição, Coleta do Chão, Aspirador de Pó, Barril de Carga e Bloco de Caminho.
 */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class AdvancedLogisticsGameTests {
    private static final String ARENA = "empty_7x4x7";

    private static void floor(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            }
        }
    }

    /** Varinha de Recolher preserva peças, buff, corda, carga, múltiplos pontos, distribuição e caminho. */
    @GameTest(template = ARENA, timeoutTicks = 40)
    public static void recallWandPreservesWholeGolem(GameTestHelper helper) {
        floor(helper);
        WoodGolem original = helper.spawn(ModEntities.WOOD_GOLEM.get(), new BlockPos(3, 1, 3));
        original.setPart(PartSlot.HEAD_INDEX, new ItemStack(ModItems.SIMPLE_BRAIN.get()));
        original.setPart(PartSlot.FIRST_CORE_INDEX, new ItemStack(ModItems.BARREL_CORE.get()));
        original.setPart(PartSlot.FIRST_CORE_INDEX + 1, new ItemStack(ModItems.VACUUM_CORE.get()));
        original.setBoostTier(2);
        original.setWind(9000);
        original.setCarried(new ItemStack(Items.DIAMOND, 20));
        BlockPos p1 = helper.absolutePos(new BlockPos(1, 1, 1));
        BlockPos p2 = helper.absolutePos(new BlockPos(2, 1, 1));
        BlockPos d1 = helper.absolutePos(new BlockPos(5, 1, 5));
        BlockPos d2 = helper.absolutePos(new BlockPos(4, 1, 5));
        original.setPickupPositions(List.of(p1, p2));
        original.setDropoffPositions(List.of(d1, d2));
        original.setDistributionMode(DistributionMode.PRIORITY);
        original.setPathBlock(Blocks.DIRT_PATH);

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack packed = RecallWandItem.packGolem(player, original);

        if (original.isAlive()) helper.fail("golem original deveria ter sido removido ao recolher");
        if (!packed.is(ModItems.PACKED_GOLEM.get())) helper.fail("item gerado não é Golem Recolhido");

        BaseGolem restored = PackedGolemItem.unpackAt(helper.getLevel(), packed,
                helper.absolutePos(new BlockPos(3, 1, 3)), player);
        if (!(restored instanceof WoodGolem wood)) {
            helper.fail("golem restaurado deveria ser um WoodGolem");
            return;
        }
        if (wood.getBoostTier() != 2) helper.fail("buff Supervigoroso não preservado: " + wood.getBoostTier());
        if (wood.getWind() != 9000) helper.fail("corda não preservada: " + wood.getWind());
        if (wood.getCarryCapacity() != 44) helper.fail("Barril (+32) não preservado; carga=" + wood.getCarryCapacity());
        if (!wood.hasVacuumCore()) helper.fail("Aspirador não preservado");
        if (!wood.getCarried().is(Items.DIAMOND) || wood.getCarried().getCount() != 20) {
            helper.fail("carga não preservada: " + wood.getCarried());
        }
        if (wood.getPickupPositions().size() != 2 || wood.getDropoffPositions().size() != 2) {
            helper.fail("múltiplos pontos não preservados: pickups=" + wood.getPickupPositions().size()
                    + " dropoffs=" + wood.getDropoffPositions().size());
        }
        if (wood.getDistributionMode() != DistributionMode.PRIORITY) {
            helper.fail("modo de distribuição não preservado: " + wood.getDistributionMode());
        }
        if (wood.getPathBlock() != Blocks.DIRT_PATH) {
            helper.fail("bloco de caminho não preservado: " + wood.getPathBlock());
        }
        helper.succeed();
    }

    /** Copiar e colar ordens respeita os limites de pontos e raio do cérebro do golem destino. */
    @GameTest(template = ARENA, timeoutTicks = 40)
    public static void copyAndPasteRespectsTargetLimits(GameTestHelper helper) {
        floor(helper);
        WoodGolem source = helper.spawn(ModEntities.WOOD_GOLEM.get(), new BlockPos(2, 1, 2));
        source.setPart(PartSlot.HEAD_INDEX, new ItemStack(ModItems.SIMPLE_BRAIN.get()));
        source.setPickupPositions(List.of(
                helper.absolutePos(new BlockPos(1, 1, 1)),
                helper.absolutePos(new BlockPos(2, 1, 1)),
                helper.absolutePos(new BlockPos(3, 1, 1))));
        source.setDropoffPositions(List.of(
                helper.absolutePos(new BlockPos(5, 1, 5)),
                helper.absolutePos(new BlockPos(4, 1, 5))));
        source.setArea(helper.absolutePos(new BlockPos(3, 1, 3)), 7);
        source.setDistributionMode(DistributionMode.NEAREST);
        source.setPathBlock(Blocks.STONE_BRICKS);
        source.getFilter(true).setItem(0, new ItemStack(Items.IRON_INGOT));

        CustomData snapshot = GolemConfig.capture(source);

        // Destino com Chapéu de Palha (máx. 1 ponto e raio 4): deve cortar e avisar.
        StrawGolem limited = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(4, 1, 2));
        GolemConfig.ApplyResult partial = GolemConfig.apply(snapshot, limited);
        if (!partial.partial()) helper.fail("colar em chapéu de palha deveria sinalizar corte parcial");
        if (limited.getPickupPositions().size() != 1 || limited.getDropoffPositions().size() != 1) {
            helper.fail("chapéu de palha não pode passar de 1 ponto por lado");
        }
        if (limited.getAreaRadius() != 4) helper.fail("raio deveria ter sido limitado a 4, veio " + limited.getAreaRadius());
        if (limited.getDistributionMode() != DistributionMode.NEAREST) helper.fail("distribuição não copiada");
        if (limited.getPathBlock() != Blocks.STONE_BRICKS) helper.fail("bloco de caminho não copiado");
        if (!limited.getFilter(true).getItem(0).is(Items.IRON_INGOT)) helper.fail("filtro não copiado");

        // Destino com Cérebro Simples (máx. 4 pontos e raio 7): deve colar tudo sem avisos.
        WoodGolem full = helper.spawn(ModEntities.WOOD_GOLEM.get(), new BlockPos(5, 1, 2));
        full.setPart(PartSlot.HEAD_INDEX, new ItemStack(ModItems.SIMPLE_BRAIN.get()));
        GolemConfig.ApplyResult exact = GolemConfig.apply(snapshot, full);
        if (exact.partial()) helper.fail("colar em cérebro simples não deveria cortar nada");
        if (full.getPickupPositions().size() != 3 || full.getDropoffPositions().size() != 2 || full.getAreaRadius() != 7) {
            helper.fail("configuração completa não foi colada corretamente");
        }
        helper.succeed();
    }

    /** Com Cérebro Simples em modo Rodízio, o golem divide entregas entre 2 baús de entrega. */
    @GameTest(template = ARENA, timeoutTicks = 260)
    public static void multiPointRoundRobinDistributes(GameTestHelper helper) {
        floor(helper);
        BlockPos pickup = new BlockPos(1, 1, 3);
        BlockPos dropA = new BlockPos(5, 1, 2);
        BlockPos dropB = new BlockPos(5, 1, 4);
        helper.setBlock(pickup, Blocks.CHEST);
        helper.setBlock(dropA, Blocks.CHEST);
        helper.setBlock(dropB, Blocks.CHEST);
        ChestBlockEntity src = helper.getBlockEntity(pickup);
        src.setItem(0, new ItemStack(Items.COBBLESTONE, 24));

        WoodGolem golem = helper.spawn(ModEntities.WOOD_GOLEM.get(), new BlockPos(3, 1, 3));
        golem.setPart(PartSlot.HEAD_INDEX, new ItemStack(ModItems.SIMPLE_BRAIN.get()));
        golem.setPickupPositions(List.of(helper.absolutePos(pickup)));
        golem.setDropoffPositions(List.of(helper.absolutePos(dropA), helper.absolutePos(dropB)));
        golem.setDistributionMode(DistributionMode.ROUND_ROBIN);

        helper.succeedWhen(() -> {
            ChestBlockEntity a = helper.getBlockEntity(dropA);
            ChestBlockEntity b = helper.getBlockEntity(dropB);
            if (a.countItem(Items.COBBLESTONE) <= 0 || b.countItem(Items.COBBLESTONE) <= 0) {
                helper.fail("esperava pedregulho nos 2 baús (A=" + a.countItem(Items.COBBLESTONE)
                        + ", B=" + b.countItem(Items.COBBLESTONE) + ")");
            }
        });
    }

    /** Em modo Prioridade, se o 1º destino estiver cheio, o golem pula automaticamente para o 2º. */
    @GameTest(template = ARENA, timeoutTicks = 220)
    public static void multiPointPrioritySkipsFullChest(GameTestHelper helper) {
        floor(helper);
        BlockPos pickup = new BlockPos(1, 1, 3);
        BlockPos dropFull = new BlockPos(5, 1, 2);
        BlockPos dropFree = new BlockPos(5, 1, 4);
        helper.setBlock(pickup, Blocks.CHEST);
        helper.setBlock(dropFull, Blocks.CHEST);
        helper.setBlock(dropFree, Blocks.CHEST);

        ChestBlockEntity src = helper.getBlockEntity(pickup);
        src.setItem(0, new ItemStack(Items.IRON_INGOT, 10));
        ChestBlockEntity full = helper.getBlockEntity(dropFull);
        for (int s = 0; s < full.getContainerSize(); s++) {
            full.setItem(s, new ItemStack(Items.STONE, 64));
        }

        WoodGolem golem = helper.spawn(ModEntities.WOOD_GOLEM.get(), new BlockPos(3, 1, 3));
        golem.setPart(PartSlot.HEAD_INDEX, new ItemStack(ModItems.SIMPLE_BRAIN.get()));
        golem.setPickupPositions(List.of(helper.absolutePos(pickup)));
        golem.setDropoffPositions(List.of(helper.absolutePos(dropFull), helper.absolutePos(dropFree)));
        golem.setDistributionMode(DistributionMode.PRIORITY);

        helper.succeedWhen(() -> {
            ChestBlockEntity free = helper.getBlockEntity(dropFree);
            if (free.countItem(Items.IRON_INGOT) < 10) {
                helper.fail("esperava 10 ferros no 2º baú (tem " + free.countItem(Items.IRON_INGOT) + ")");
            }
        });
    }

    /** Coletor de itens do chão com Aspirador de Pó + Barril recolhe itens da área e entrega no baú. */
    @GameTest(template = ARENA, timeoutTicks = 240)
    public static void groundCollectorWithVacuumAndBarrel(GameTestHelper helper) {
        floor(helper);
        BlockPos dropoff = new BlockPos(1, 1, 1);
        helper.setBlock(dropoff, Blocks.CHEST);

        WoodGolem golem = helper.spawn(ModEntities.WOOD_GOLEM.get(), new BlockPos(3, 1, 3));
        golem.setPart(PartSlot.FIRST_CORE_INDEX, new ItemStack(ModItems.VACUUM_CORE.get()));
        golem.setPart(PartSlot.FIRST_CORE_INDEX + 1, new ItemStack(ModItems.BARREL_CORE.get()));
        golem.setArea(helper.absolutePos(new BlockPos(3, 1, 3)), 3);
        golem.setDropoffPos(helper.absolutePos(dropoff));

        // Solta dois montes de itens na área: com Barril (carga 44) + Aspirador (alcance 4,5) leva tudo!
        BlockPos spot1 = helper.absolutePos(new BlockPos(5, 1, 5));
        BlockPos spot2 = helper.absolutePos(new BlockPos(5, 1, 2));
        helper.getLevel().addFreshEntity(new ItemEntity(helper.getLevel(),
                spot1.getX() + 0.5, spot1.getY() + 0.2, spot1.getZ() + 0.5, new ItemStack(Items.GOLD_INGOT, 20)));
        helper.getLevel().addFreshEntity(new ItemEntity(helper.getLevel(),
                spot2.getX() + 0.5, spot2.getY() + 0.2, spot2.getZ() + 0.5, new ItemStack(Items.DIAMOND, 15)));

        helper.succeedWhen(() -> {
            ChestBlockEntity chest = helper.getBlockEntity(dropoff);
            int gold = chest.countItem(Items.GOLD_INGOT);
            int diamond = chest.countItem(Items.DIAMOND);
            if (gold < 20 || diamond < 15) {
                helper.fail("esperava 20 ouros e 15 diamantes no baú (ouro=" + gold + ", diamante=" + diamond + ")");
            }
        });
    }

    /** Renomear golem pela tela: aplica nome, sanitiza/limita a 32 chars, preserva na Varinha e limpa se vazio. */
    @GameTest(template = ARENA, timeoutTicks = 40)
    public static void renameGolemFromInterface(GameTestHelper helper) {
        floor(helper);
        StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(3, 1, 3));
        golem.applyCustomName("  Zé do Trigo  ");
        if (!golem.hasCustomName() || !"Zé do Trigo".equals(golem.getCustomName().getString())) {
            helper.fail("nome customizado não aplicado corretamente: " + golem.getCustomName());
        }

        // Recolher e soltar com a Varinha deve preservar o nome customizado.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack packed = RecallWandItem.packGolem(player, golem);
        BaseGolem restored = PackedGolemItem.unpackAt(helper.getLevel(), packed,
                helper.absolutePos(new BlockPos(3, 1, 3)), player);
        if (restored == null || !restored.hasCustomName() || !"Zé do Trigo".equals(restored.getCustomName().getString())) {
            helper.fail("nome customizado não preservado após recolher/soltar");
        }

        // Limite de 32 caracteres + remoção de códigos de cor (§).
        restored.applyCustomName("§a1234567890123456789012345678901234567890");
        String cut = restored.getCustomName() == null ? "" : restored.getCustomName().getString();
        if (cut.length() != BaseGolem.MAX_NAME_LENGTH || cut.contains("§")) {
            helper.fail("sanitização/limite de 32 caracteres falhou: '" + cut + "' (len=" + cut.length() + ")");
        }

        // Texto vazio restaura o nome padrão.
        restored.applyCustomName("   ");
        if (restored.hasCustomName()) {
            helper.fail("nome vazio deveria limpar o nome customizado");
        }
        helper.succeed();
    }
}
