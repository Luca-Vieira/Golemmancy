package com.golemmancy.gametest;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.logistics.PointFilter;
import com.golemmancy.registry.ModDataComponents;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Testes do transporte inteligente e dos filtros: "cheio = parar", lista de permitidos,
 * quantidades e devolução.
 */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class LogisticsGameTests {
    private static final String EMPTY = "empty_7x4x7";
    private static final BlockPos PICKUP = new BlockPos(1, 1, 1);
    private static final BlockPos DROPOFF = new BlockPos(5, 1, 5);

    private record Scene(ChestBlockEntity source, ChestBlockEntity target, StrawGolem golem) {}

    private static Scene scene(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        }
        helper.setBlock(PICKUP, Blocks.CHEST);
        helper.setBlock(DROPOFF, Blocks.CHEST);
        StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(3, 1, 3));
        golem.setPickupPos(helper.absolutePos(PICKUP));
        golem.setDropoffPos(helper.absolutePos(DROPOFF));
        return new Scene(helper.getBlockEntity(PICKUP), helper.getBlockEntity(DROPOFF), golem);
    }

    /** Destino cheio: o golem não pega nada e espera. Quando abre espaço, ele volta a trabalhar. */
    @GameTest(template = EMPTY, timeoutTicks = 600)
    public static void waitsWhileTargetIsFull(GameTestHelper helper) {
        Scene s = scene(helper);
        for (int i = 0; i < s.target().getContainerSize(); i++) s.target().setItem(i, new ItemStack(Items.DIRT, 64));
        s.source().setItem(0, new ItemStack(Items.COBBLESTONE, 8));
        helper.runAfterDelay(120, () -> {
            helper.assertFalse(s.golem().isCarrying(), "pegou itens com o destino cheio");
            helper.assertTrue(s.source().countItem(Items.COBBLESTONE) == 8, "tirou itens da origem com o destino cheio");
            s.target().setItem(0, ItemStack.EMPTY);
            helper.succeedWhen(() -> helper.assertTrue(s.target().countItem(Items.COBBLESTONE) == 8,
                    "não voltou a trabalhar quando abriu espaço"));
        });
    }

    /** Lista de permitidos: só a terra vai; o pedregulho fica. */
    @GameTest(template = EMPTY, timeoutTicks = 600)
    public static void allowListOnlyMovesListedItems(GameTestHelper helper) {
        Scene s = scene(helper);
        s.source().setItem(0, new ItemStack(Items.COBBLESTONE, 8));
        s.source().setItem(1, new ItemStack(Items.DIRT, 8));
        s.golem().getFilter(false).setItem(0, new ItemStack(Items.DIRT));
        helper.runAfterDelay(400, () -> {
            helper.assertTrue(s.target().countItem(Items.DIRT) == 8, "terra no destino: " + s.target().countItem(Items.DIRT));
            helper.assertTrue(s.target().countItem(Items.COBBLESTONE) == 0, "levou pedregulho, que não estava na lista");
            helper.succeed();
        });
    }

    /** Lista de bloqueados no ponto de entrega: o pedregulho não vai. */
    @GameTest(template = EMPTY, timeoutTicks = 600)
    public static void denyListAtTargetBlocksItems(GameTestHelper helper) {
        Scene s = scene(helper);
        s.source().setItem(0, new ItemStack(Items.COBBLESTONE, 8));
        s.source().setItem(1, new ItemStack(Items.DIRT, 8));
        PointFilter filter = s.golem().getFilter(true);
        filter.setMode(PointFilter.Mode.DENY);
        filter.setItem(0, new ItemStack(Items.COBBLESTONE));
        helper.runAfterDelay(400, () -> {
            helper.assertTrue(s.target().countItem(Items.DIRT) == 8, "terra no destino: " + s.target().countItem(Items.DIRT));
            helper.assertTrue(s.target().countItem(Items.COBBLESTONE) == 0, "levou pedregulho bloqueado");
            helper.succeed();
        });
    }

    /** "Manter 10 no destino": entrega até completar 10 e para. */
    @GameTest(template = EMPTY, timeoutTicks = 800)
    public static void keepsAmountInTarget(GameTestHelper helper) {
        Scene s = scene(helper);
        s.source().setItem(0, new ItemStack(Items.COBBLESTONE, 30));
        PointFilter filter = s.golem().getFilter(true);
        filter.setAmountMode(PointFilter.Amount.KEEP);
        filter.setAmount(10);
        helper.runAfterDelay(600, () -> {
            helper.assertTrue(s.target().countItem(Items.COBBLESTONE) == 10, "no destino: " + s.target().countItem(Items.COBBLESTONE));
            helper.assertTrue(s.source().countItem(Items.COBBLESTONE) == 20, "na origem: " + s.source().countItem(Items.COBBLESTONE));
            helper.assertFalse(s.golem().isCarrying(), "ficou segurando itens");
            helper.succeed();
        });
    }

    /** "Deixar 5 na origem": leva o resto. */
    @GameTest(template = EMPTY, timeoutTicks = 800)
    public static void leavesAmountInSource(GameTestHelper helper) {
        Scene s = scene(helper);
        s.source().setItem(0, new ItemStack(Items.COBBLESTONE, 20));
        PointFilter filter = s.golem().getFilter(false);
        filter.setAmountMode(PointFilter.Amount.KEEP);
        filter.setAmount(5);
        helper.runAfterDelay(600, () -> {
            helper.assertTrue(s.source().countItem(Items.COBBLESTONE) == 5, "na origem: " + s.source().countItem(Items.COBBLESTONE));
            helper.assertTrue(s.target().countItem(Items.COBBLESTONE) == 15, "no destino: " + s.target().countItem(Items.COBBLESTONE));
            helper.succeed();
        });
    }

    /** "2 por viagem": nunca carrega mais que 2. */
    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void carriesAmountPerTrip(GameTestHelper helper) {
        Scene s = scene(helper);
        s.source().setItem(0, new ItemStack(Items.COBBLESTONE, 20));
        PointFilter filter = s.golem().getFilter(false);
        filter.setAmountMode(PointFilter.Amount.PER_TRIP);
        filter.setAmount(2);
        helper.succeedWhen(() -> {
            helper.assertTrue(s.golem().isCarrying(), "ainda não pegou nada");
            helper.assertTrue(s.golem().getCarried().getCount() == 2, "carregando " + s.golem().getCarried().getCount());
        });
    }

    /** A ordem mudou e o que ele carrega não serve mais ao destino: devolve à origem. */
    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void givesBackWhatNoLongerFits(GameTestHelper helper) {
        Scene s = scene(helper);
        s.golem().setCarried(new ItemStack(Items.COBBLESTONE, 4));
        s.golem().getFilter(true).setItem(0, new ItemStack(Items.DIRT));
        helper.succeedWhen(() -> {
            helper.assertTrue(s.source().countItem(Items.COBBLESTONE) == 4, "não devolveu à origem");
            helper.assertFalse(s.golem().isCarrying(), "ainda está carregando");
            helper.assertTrue(s.target().countItem(Items.COBBLESTONE) == 0, "entregou o que não podia");
        });
    }

    /** Com a Batuta: o mesmo bloco não pode ser coleta e entrega do mesmo golem. */
    @GameTest(template = EMPTY)
    public static void sameBlockCannotBeBothPoints(GameTestHelper helper) {
        Scene s = scene(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack baton = new ItemStack(ModItems.COMMAND_BATON.get());
        baton.set(ModDataComponents.SELECTED_GOLEM.get(), s.golem().getUUID());
        player.setItemInHand(InteractionHand.MAIN_HAND, baton);
        player.setShiftKeyDown(true);
        BlockPos pickup = helper.absolutePos(PICKUP);
        baton.getItem().onItemUseFirst(baton, new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pickup), Direction.UP, pickup, false)));
        helper.assertTrue(pickup.equals(s.golem().getPickupPos()), "a coleta mudou");
        helper.assertTrue(helper.absolutePos(DROPOFF).equals(s.golem().getDropoffPos()),
                "a entrega virou o mesmo bloco da coleta");
        helper.succeed();
    }
}
