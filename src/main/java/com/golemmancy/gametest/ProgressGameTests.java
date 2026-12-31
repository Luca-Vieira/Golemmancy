package com.golemmancy.gametest;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.progress.ProgressMilestones;
import com.golemmancy.progress.ProgressSavedData;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModItems;
import com.golemmancy.structure.MultiblockDefinitions;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Aba Progresso do Livro: os objetivos se marcam sozinhos e todo gatilho aponta para algo que existe. */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class ProgressGameTests {
    private static final String SMALL = "empty_7x4x7";

    /** Despertar um golem de palha e encaixar o Cesto marcam os dois primeiros objetivos. */
    @GameTest(template = SMALL)
    public static void milestonesMarkThemselves(GameTestHelper helper) {
        ProgressSavedData data = ProgressSavedData.get(helper.getLevel());
        data.clearForTest(helper.getLevel().getServer());
        StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(3, 1, 3));
        golem.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.BASKET.get()));
        helper.assertTrue(data.getDone().contains("straw_golem"), "despertar o golem de palha não marcou o objetivo");
        helper.assertTrue(data.getDone().contains("basket"), "encaixar o Cesto não marcou o objetivo");
        helper.succeed();
    }

    /** A Batuta gira a frente de um controlador ainda não montado (a forma e o holograma acompanham). */
    @GameTest(template = SMALL)
    public static void batonRotatesUnformedStructure(GameTestHelper helper) {
        BlockPos rel = new BlockPos(3, 2, 3);
        helper.setBlock(rel, com.golemmancy.registry.ModBlocks.GREAT_FURNACE.get().defaultBlockState()
                .setValue(com.golemmancy.structure.StationControllerBlock.FACING, net.minecraft.core.Direction.NORTH));
        BlockPos abs = helper.absolutePos(rel);
        helper.assertTrue(com.golemmancy.item.CommandBatonItem.rotateStructure(helper.getLevel(), abs, null),
                "a Batuta não girou o controlador");
        var facing = helper.getLevel().getBlockState(abs).getValue(com.golemmancy.structure.StationControllerBlock.FACING);
        helper.assertTrue(facing == net.minecraft.core.Direction.EAST, "frente esperada leste, veio " + facing);
        helper.setBlock(rel.above(), net.minecraft.world.level.block.Blocks.STONE);
        helper.assertFalse(com.golemmancy.item.CommandBatonItem.rotateStructure(helper.getLevel(), abs.above(), null),
                "girou um bloco que não é controlador");
        helper.succeed();
    }

    /** Todo objetivo aponta para um golem, estrutura ou peça que existe, e os pré-requisitos existem. */
    @GameTest(template = SMALL)
    public static void everyMilestoneTriggerExists(GameTestHelper helper) {
        Set<String> structures = new HashSet<>();
        for (var def : MultiblockDefinitions.all()) {
            structures.add(ProgressMilestones.structureTrigger(BuiltInRegistries.BLOCK.getKey(def.controller()).getPath()));
        }
        List<String> bad = new ArrayList<>();
        for (ProgressMilestones.Milestone m : ProgressMilestones.all()) {
            String t = m.trigger();
            boolean ok;
            if (t.startsWith("golem:")) {
                ok = BuiltInRegistries.ENTITY_TYPE.containsKey(Golemmancy.id(t.substring(6)));
            } else if (t.startsWith("structure:")) {
                ok = structures.contains(t);
            } else if (t.startsWith("part:")) {
                ok = BuiltInRegistries.ITEM.containsKey(Golemmancy.id(t.substring(5)));
            } else {
                ok = t.equals("research") || t.equals("mother_defeated");
            }
            for (String p : m.prereqs()) if (ProgressMilestones.byId(p) == null) ok = false;
            if (!ok) bad.add(m.id() + " (" + t + ")");
        }
        helper.assertTrue(bad.isEmpty(), "objetivos com gatilho inválido: " + bad);
        helper.succeed();
    }

    /**
     * Travas de pesquisa (era 4+): sem a pesquisa o Espremedor não monta e o golem de cobre montado não sai;
     * com a pesquisa, o Espremedor passa para a conferência da forma. Lote próprio: liga a regra só aqui.
     */
    @GameTest(template = SMALL, batch = "research_locks")
    public static void researchLocksAdvancedContent(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var rule = helper.getLevel().getGameRules().getRule(com.golemmancy.research.ResearchLocks.RULE);
        var research = com.golemmancy.research.ResearchSavedData.get(helper.getLevel());
        boolean hadJuice = research.isCompleted("fluid_dynamics");
        boolean hadCopper = research.isCompleted("workshop_foundations");
        rule.set(true, server);
        try {
            research.uncompleteForTest(server, "fluid_dynamics");
            research.uncompleteForTest(server, "workshop_foundations");

            BlockPos ctrl = new BlockPos(3, 1, 3);
            helper.setBlock(ctrl, com.golemmancy.registry.ModBlocks.JUICER.get());
            var juicer = (com.golemmancy.structure.StationControllerBlockEntity) helper.getBlockEntity(ctrl);
            String locked = key(juicer.tryForm());
            helper.assertTrue(locked.equals("golemmancy.message.research_locked"), "Espremedor sem pesquisa: " + locked);

            var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
            ItemStack copper = new ItemStack(ModItems.ASSEMBLED_COPPER_GOLEM.get());
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, copper);
            BlockPos ground = helper.absolutePos(new BlockPos(1, 0, 1));
            copper.useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(ground),
                            net.minecraft.core.Direction.UP, ground, false)));
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(com.golemmancy.entity.CopperGolem.class,
                    new net.minecraft.world.phys.AABB(ground).inflate(4)).isEmpty(), "golem de cobre saiu sem pesquisa");

            research.complete(server, "fluid_dynamics");
            String open = key(juicer.tryForm());
            helper.assertFalse(open.equals("golemmancy.message.research_locked"), "Espremedor continuou travado com a pesquisa");
            Golemmancy.LOGGER.info("[teste] travas de pesquisa: Espremedor e golem de cobre travados; liberados com a pesquisa");
        } finally {
            if (!hadJuice) research.uncompleteForTest(server, "fluid_dynamics");
            else research.complete(server, "fluid_dynamics");
            if (hadCopper) research.complete(server, "workshop_foundations");
            rule.set(false, server);
        }
        helper.succeed();
    }

    private static String key(net.minecraft.network.chat.Component c) {
        return c.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t ? t.getKey() : c.getString();
    }
}
