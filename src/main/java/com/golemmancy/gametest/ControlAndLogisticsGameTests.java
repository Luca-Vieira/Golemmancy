package com.golemmancy.gametest;

import java.util.List;

import com.golemmancy.Golemmancy;
import com.golemmancy.control.ControlChairBlockEntity;
import com.golemmancy.entity.FleshBlob;
import com.golemmancy.entity.IronGolem;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.logistics.GolemConfig;
import com.golemmancy.logistics.PointFilter;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Testes da Etapa 22: Filtros Avançados (§4.3), Pontos de Caminho / Waypoints (§4.4)
 * e Cadeira de Controle (§3.8 / §10).
 */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class ControlAndLogisticsGameTests {
    private static final String EMPTY = "empty_7x4x7";

    private static void stoneFloor(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                for (int y = 1; y <= 3; y++) helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
            }
        }
    }

    /** Filtros Avançados: Tag, Durabilidade e Nome funcionam com Cérebro (9 slots) e respeitam modo simples (3 slots). */
    @GameTest(template = EMPTY, timeoutTicks = 40)
    public static void advancedFilterMatchesTagDurabilityNameAndNbt(GameTestHelper helper) {
        var regs = helper.getLevel().registryAccess();

        // 1. Tag compartilhada (Tábuas de Carvalho -> aceita Tábuas de Pinheiro com 9 slots, mas não com 3)
        PointFilter tagFilter = new PointFilter();
        tagFilter.setItem(0, new ItemStack(Items.OAK_PLANKS));
        tagFilter.setMatchFlags(PointFilter.FLAG_TAG);
        helper.assertTrue(tagFilter.matches(new ItemStack(Items.SPRUCE_PLANKS), PointFilter.MAX_SLOTS),
                "Filtro por Tag devia aceitar Tábuas de Pinheiro");
        helper.assertFalse(tagFilter.matches(new ItemStack(Items.COBBLESTONE), PointFilter.MAX_SLOTS),
                "Filtro por Tag não devia aceitar Pedregulho");
        helper.assertFalse(tagFilter.matches(new ItemStack(Items.SPRUCE_PLANKS), 3),
                "Chapéu de Palha (3 slots) deve ignorar flags avançadas e usar comparação simples");

        // 2. Durabilidade exata
        ItemStack wornSword = new ItemStack(Items.IRON_SWORD);
        wornSword.setDamageValue(25);
        ItemStack freshSword = new ItemStack(Items.IRON_SWORD);
        PointFilter durFilter = new PointFilter();
        durFilter.setItem(0, wornSword);
        durFilter.setMatchFlags(PointFilter.FLAG_DURABILITY);
        helper.assertTrue(durFilter.matches(wornSword.copy(), PointFilter.MAX_SLOTS),
                "Filtro de Durabilidade devia aceitar espada com mesmo dano");
        helper.assertFalse(durFilter.matches(freshSword, PointFilter.MAX_SLOTS),
                "Filtro de Durabilidade devia rejeitar espada nova");

        // 3. Nome customizado + NBT round-trip
        ItemStack named = new ItemStack(Items.IRON_INGOT);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Especial"));
        PointFilter nameFilter = new PointFilter();
        nameFilter.setItem(0, named);
        nameFilter.setMatchFlags(PointFilter.FLAG_NAME);
        CompoundTag saved = nameFilter.save(regs);
        PointFilter reloaded = PointFilter.load(saved, regs);
        helper.assertTrue(reloaded.hasFlag(PointFilter.FLAG_NAME), "MatchFlags não sobreviveram ao NBT");
        helper.assertTrue(reloaded.matches(named.copy(), PointFilter.MAX_SLOTS),
                "Filtro por Nome devia aceitar item com mesmo nome");
        helper.assertFalse(reloaded.matches(new ItemStack(Items.IRON_INGOT), PointFilter.MAX_SLOTS),
                "Filtro por Nome devia rejeitar item sem nome");

        Golemmancy.LOGGER.info("[teste] Filtros Avançados (Tag, Durabilidade, Nome + NBT + modo simples) OK");
        helper.succeed();
    }

    /** Pontos de Caminho (Waypoints) guiam o transporte e são preservados ao copiar/colar configuração. */
    @GameTest(template = EMPTY, timeoutTicks = 240)
    public static void waypointsGuideTransportAndCopyPaste(GameTestHelper helper) {
        stoneFloor(helper);
        BlockPos pickup = new BlockPos(1, 1, 1);
        BlockPos wp1 = new BlockPos(3, 1, 5);
        BlockPos dropoff = new BlockPos(5, 1, 1);
        helper.setBlock(pickup, Blocks.CHEST);
        helper.setBlock(dropoff, Blocks.CHEST);
        ((ChestBlockEntity) helper.getBlockEntity(pickup)).setItem(0, new ItemStack(Items.IRON_INGOT, 8));

        StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2, 1, 1));
        golem.setPickupPos(helper.absolutePos(pickup));
        golem.setDropoffPos(helper.absolutePos(dropoff));
        golem.addWaypoint(helper.absolutePos(wp1));

        // Confere Copiar/Colar de waypoints
        StrawGolem clone = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2, 1, 5));
        GolemConfig.apply(GolemConfig.capture(golem), clone);
        helper.assertTrue(clone.getWaypoints().equals(List.of(helper.absolutePos(wp1))),
                "Copiar/Colar não preservou os waypoints: " + clone.getWaypoints());
        clone.discard();

        helper.succeedWhen(() -> {
            ChestBlockEntity chest = helper.getBlockEntity(dropoff);
            int delivered = 0;
            for (int i = 0; i < chest.getContainerSize(); i++) {
                ItemStack s = chest.getItem(i);
                if (s.is(Items.IRON_INGOT)) delivered += s.getCount();
            }
            helper.assertTrue(delivered >= 8, "Golem com waypoint devia entregar 8 Ferros (atual=" + delivered + ")");
            Golemmancy.LOGGER.info("[teste] Pontos de Caminho (Waypoints) + Copiar/Colar entregou {} Ferros OK", delivered);
        });
    }

    /** Cadeira de Controle vincula golem, aciona alavanca (INTERACT), ataca Blob (ATTACK) e move (MOVE_FORWARD). */
    @GameTest(template = EMPTY, timeoutTicks = 60)
    public static void controlChairCommandsGolemAttackAndLever(GameTestHelper helper) {
        stoneFloor(helper);
        BlockPos chairPos = new BlockPos(1, 1, 3);
        BlockPos leverPos = new BlockPos(4, 1, 2);
        helper.setBlock(chairPos, ModBlocks.CONTROL_CHAIR.get());
        helper.setBlock(leverPos, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR));

        IronGolem golem = helper.spawn(ModEntities.IRON_GOLEM.get(), new BlockPos(4, 1, 3));
        golem.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.GOLEM_SWORD.get()));

        FleshBlob blob = helper.spawn(ModEntities.FLESH_BLOB.get(), new BlockPos(5, 1, 3));
        float initialHp = blob.getHealth();

        ControlChairBlockEntity chair = helper.getBlockEntity(chairPos);
        chair.setLinkedGolem(golem);
        helper.assertTrue(chair.resolveLinkedGolem() == golem, "Cadeira devia resolver o golem vinculado");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(helper.absolutePos(chairPos).getX() + 0.5, helper.absolutePos(chairPos).getY() + 1.0,
                helper.absolutePos(chairPos).getZ() + 0.5);

        // 1. Interagir com alavanca adjacente ao golem
        boolean interacted = chair.executeCommand(player, ControlChairBlockEntity.Action.INTERACT, 0.0F);
        helper.assertTrue(interacted, "Comando INTERACT devia acionar a alavanca");
        helper.assertTrue(helper.getBlockState(leverPos).getValue(LeverBlock.POWERED),
                "Alavanca deveria estar ligada após INTERACT");

        // 2. Atacar Blob sob comando remoto
        boolean attacked = chair.executeCommand(player, ControlChairBlockEntity.Action.ATTACK, 0.0F);
        helper.assertTrue(attacked && blob.getHealth() < initialHp,
                "Comando ATTACK devia ferir o Blob (hp=" + blob.getHealth() + " de " + initialHp + ")");

        // 3. Mover para frente e ativar estado de controle remoto
        boolean moved = chair.executeCommand(player, ControlChairBlockEntity.Action.MOVE_FORWARD, 0.0F);
        helper.assertTrue(moved && golem.isRemoteControlled(),
                "Comando MOVE_FORWARD devia marcar golem como sob controle remoto");

        Golemmancy.LOGGER.info("[teste] Cadeira de Controle (vínculo + alavanca + ataque ao Blob + movimento) OK");
        helper.succeed();
    }
}
