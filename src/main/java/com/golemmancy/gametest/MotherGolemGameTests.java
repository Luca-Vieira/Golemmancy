package com.golemmancy.gametest;

import java.util.List;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.IronGolem;
import com.golemmancy.entity.MotherGolem;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.item.LoveForChildrenItem;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModFluids;
import com.golemmancy.registry.ModItems;
import com.golemmancy.structure.StationControllerBlock;
import com.golemmancy.structure.mother.MotherAssemblerBlockEntity;
import com.golemmancy.structure.upgrade.StructureUpgradeBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Testes da Etapa 14: A Golem Mãe (só golems ferem, dropa Amor pelos Filhos, bênção no golem)
 * e Montador da Golem Mãe (4 estágios contínuos, limite de 1–8 lutadores e recuo de -25% ao perder).
 */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class MotherGolemGameTests {
    private static final String MEDIUM = "empty_11x12x11";
    private static final String LARGE = "empty_32x4x32";

    private static void floor(GameTestHelper helper, int size) {
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            }
        }
    }

    /** Só golems ferem a Golem Mãe; esquadrão de Ferro derrota e ela dropa Amor pelos Filhos (bênção funcional). */
    @GameTest(template = LARGE, timeoutTicks = 400)
    public static void motherGolemOnlyHarmedByGolemsAndDropsTrophy(GameTestHelper helper) {
        floor(helper, 32);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        MotherGolem mother = helper.spawn(ModEntities.MOTHER_GOLEM.get(), new BlockPos(16, 1, 16));
        mother.setHealth(30.0F); // Vida reduzida só para o teste finalizar dentro do timeout.

        // Jogador não pode ferir a Golem Mãe (§10).
        boolean playerHit = mother.hurt(helper.getLevel().damageSources().playerAttack(player), 20.0F);
        helper.assertFalse(playerHit, "jogador não pode ferir a Golem Mãe");

        // Esquadrão de 4 Golems de Ferro com Espada + Escudo entra em combate automaticamente!
        for (int i = 0; i < 4; i++) {
            IronGolem fighter = helper.spawn(ModEntities.IRON_GOLEM.get(), new BlockPos(13 + i * 2, 1, 14));
            fighter.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.GOLEM_SWORD.get()));
            fighter.setPart(PartSlot.FIRST_CORE_INDEX, new ItemStack(ModItems.GOLEM_SHIELD.get()));
        }

        // Também testa a bênção do troféu "Amor pelos Filhos" num golem ferido e sem corda.
        StrawGolem blessed = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(4, 1, 4));
        blessed.setHealth(2.0F);
        blessed.setWind(0);
        LoveForChildrenItem.blessGolem(player, blessed);
        helper.assertTrue(blessed.getBoostTier() == 2, "Amor pelos Filhos devia aplicar ★ Supervigoroso");
        helper.assertTrue(blessed.getHealth() >= blessed.getMaxHealth() - 0.1F, "Amor pelos Filhos devia curar 100%");
        helper.assertTrue(blessed.getWind() == blessed.getMaxWind(), "Amor pelos Filhos devia encher 100% a corda");

        helper.succeedWhen(() -> {
            if (mother.isAlive()) helper.fail("Golem Mãe ainda viva (hp=" + mother.getHealth() + ")");
            AABB box = new AABB(helper.absolutePos(new BlockPos(16, 1, 16))).inflate(18);
            List<ItemEntity> trophy = helper.getLevel().getEntitiesOfClass(ItemEntity.class, box,
                    e -> e.getItem().is(ModItems.LOVE_FOR_CHILDREN.get()));
            if (trophy.isEmpty()) helper.fail("Golem Mãe derrotada deveria deixar Amor pelos Filhos (pos=" + mother.blockPosition() + ")");
            Golemmancy.LOGGER.info("[teste] Golem Mãe derrotada pelos golems + troféu Amor pelos Filhos OK");
        });
    }

    /** Montador da Golem Mãe: avança Estágio 1, valida limite 1–8 lutadores, desperta e recua -25% ao perder. */
    @GameTest(template = MEDIUM, timeoutTicks = 240)
    public static void motherAssemblerStagesAndRetreatPenalty(GameTestHelper helper) {
        floor(helper, 11);
        Player creative = helper.makeMockPlayer(GameType.CREATIVE);
        creative.getAbilities().instabuild = true;
        creative.getAbilities().mayBuild = true;

        BlockPos asmPos = new BlockPos(5, 2, 5);
        helper.setBlock(asmPos, ModBlocks.MOTHER_ASSEMBLER.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        MotherAssemblerBlockEntity asm = helper.getBlockEntity(asmPos);
        asm.autoBuild(creative);
        asm.tryForm();
        helper.assertTrue(asm.isFormed() && asm.getUpgradePorts().size() >= 3,
                "Montador da Golem Mãe não montou com 3 Portos de Upgrade");

        // Encosta Upgrade de Líquidos (Suco) e Upgrade de Energia (RF).
        var ports = asm.getUpgradePorts();
        BlockPos fluidPos = findAirNeighbor(helper, ports.get(0));
        BlockPos energyPos = findAirNeighbor(helper, ports.get(1));
        helper.assertTrue(fluidPos != null && energyPos != null, "sem espaço para upgrades no Montador da Mãe");

        helper.getLevel().setBlock(fluidPos, ModBlocks.FLUID_UPGRADE.get().defaultBlockState(), 3);
        StructureUpgradeBlockEntity fluidUpg = (StructureUpgradeBlockEntity) helper.getLevel().getBlockEntity(fluidPos);
        fluidUpg.getFluidTank().fill(new FluidStack(ModFluids.JUICE.get(), 4000), IFluidHandler.FluidAction.EXECUTE);

        helper.getLevel().setBlock(energyPos, ModBlocks.ENERGY_UPGRADE.get().defaultBlockState(), 3);
        StructureUpgradeBlockEntity energyUpg = (StructureUpgradeBlockEntity) helper.getLevel().getBlockEntity(energyPos);
        for (int i = 0; i < 6; i++) energyUpg.getEnergyStorage().receiveEnergy(2000, false);
        asm.invalidateUpgrades();

        // Operador: Golem de Ferro com Mãos Hábeis.
        IronGolem op = helper.spawn(ModEntities.IRON_GOLEM.get(), new BlockPos(5, 1, 4));
        op.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.NIMBLE_HANDS.get()));
        asm.replaceOperator(op);

        // Abastece o Estágio 1 inteiro (16 Ferro + 16 Cobre + 2.000 mB Suco).
        asm.getItems().setStackInSlot(MotherAssemblerBlockEntity.SLOT_A, new ItemStack(Items.IRON_BLOCK, 16));
        asm.getItems().setStackInSlot(MotherAssemblerBlockEntity.SLOT_B, new ItemStack(Items.COPPER_BLOCK, 16));

        helper.runAtTickTime(130, () -> {
            helper.assertTrue(asm.getStage() >= 1 && asm.getTotalPercent() >= 25,
                    "Estágio 1 devia ter concluído (stage=" + asm.getStage() + ", pct=" + asm.getTotalPercent() + ")");

            // Avança para Estágio 4 concluído (100%) para testar o despertar, limite de lutadores e recuo -25%.
            CompoundTag nbt = asm.saveWithoutMetadata(helper.getLevel().registryAccess());
            nbt.putInt("Stage", MotherAssemblerBlockEntity.totalStages(helper.getLevel()));
            asm.loadWithComponents(nbt, helper.getLevel().registryAccess());
            helper.assertTrue(asm.getTotalPercent() == 100, "Montador devia estar em 100%");

            // Sem lutadores: deve recusar despertar.
            helper.assertFalse(asm.trySummonMother(creative), "não pode despertar sem nenhum lutador");

            // 9 lutadores (acima do limite de 8): deve recusar!
            IronGolem[] nine = new IronGolem[9];
            for (int i = 0; i < 9; i++) {
                nine[i] = helper.spawn(ModEntities.IRON_GOLEM.get(), new BlockPos(1 + i, 1, 2));
                nine[i].setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.GOLEM_SWORD.get()));
            }
            helper.assertFalse(asm.trySummonMother(creative), "não pode despertar com mais de 8 lutadores");

            // Remove 7 lutadores (ficam 2 válidos): agora desperta!
            for (int i = 2; i < 9; i++) nine[i].discard();
            helper.assertTrue(asm.trySummonMother(creative), "devia despertar a Golem Mãe com 2 lutadores");
            helper.assertTrue(asm.isFightActive(), "luta deveria estar ativa");

            // Simula a derrota dos golems: Golem Mãe recua e o progresso cai para 75% (estágio 3/4).
            AABB box = new AABB(helper.absolutePos(asmPos)).inflate(16);
            List<MotherGolem> spawned = helper.getLevel().getEntitiesOfClass(MotherGolem.class, box);
            helper.assertTrue(spawned.size() == 1, "esperava 1 Golem Mãe desperta");
            spawned.get(0).retreatToAssembler(helper.getLevel());

            helper.assertFalse(asm.isFightActive(), "luta devia ter encerrado após recuo");
            helper.assertTrue(asm.getStage() == 3 && asm.getTotalPercent() == 75,
                    "recuo devia reduzir progresso para 75% (stage=" + asm.getStage() + ", pct=" + asm.getTotalPercent() + ")");

            Golemmancy.LOGGER.info("[teste] Montador da Golem Mãe (estágios, limite 1-8 lutadores e recuo -25%) OK");
            helper.succeed();
        });
    }

    @javax.annotation.Nullable
    private static BlockPos findAirNeighbor(GameTestHelper helper, BlockPos port) {
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos n = port.relative(dir);
            if (helper.getLevel().getBlockState(n).isAir()) return n;
        }
        return null;
    }
}
