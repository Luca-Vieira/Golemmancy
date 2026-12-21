package com.golemmancy.gametest;

import java.util.List;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.FleshBlob;
import com.golemmancy.entity.IronGolem;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModItems;
import com.golemmancy.structure.StationControllerBlock;
import com.golemmancy.structure.portal.DimensionalPortalBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Testes da Etapa 13: Peças de combate (Espada, Lança, Besta, Lança-Chamas, Escudo, Explosão de Gelo),
 * Blobs de Carne (só golems ferem, derretem sem morrer) e Portal Dimensional funcional.
 */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class CombatAndPortalGameTests {
    private static final String ARENA = "empty_7x4x7";
    private static final String LARGE = "empty_32x4x32";

    private static void floor(GameTestHelper helper, int size) {
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            }
        }
    }

    /** Só golems ferem Blobs de Carne; Golem de Ferro com Espada+Escudo mata o Blob e ele dropa Essência; Blob expira. */
    @GameTest(template = ARENA, timeoutTicks = 220)
    public static void fleshBlobOnlyHarmedByGolemsAndMelts(GameTestHelper helper) {
        floor(helper, 7);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        // Blob que expira por tempo (anti-lag).
        FleshBlob melting = helper.spawn(ModEntities.FLESH_BLOB.get(), new BlockPos(1, 1, 1));
        melting.setLifetimeRemaining(10);

        // Blob de combate.
        FleshBlob target = helper.spawn(ModEntities.FLESH_BLOB.get(), new BlockPos(5, 1, 3));
        target.setTier(1);
        target.configureArena(helper.absolutePos(new BlockPos(3, 1, 3)), 4, null);

        // Jogador não consegue ferir o Blob (§8.4).
        boolean playerHit = target.hurt(helper.getLevel().damageSources().playerAttack(player), 10.0F);
        helper.assertFalse(playerHit, "jogador não deveria conseguir ferir um Blob de Carne");

        IronGolem fighter = helper.spawn(ModEntities.IRON_GOLEM.get(), new BlockPos(2, 1, 3));
        fighter.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.GOLEM_SWORD.get()));
        fighter.setPart(PartSlot.FIRST_CORE_INDEX, new ItemStack(ModItems.GOLEM_SHIELD.get()));
        fighter.setArea(helper.absolutePos(new BlockPos(3, 1, 3)), 3);

        helper.succeedWhen(() -> {
            if (melting.isAlive()) helper.fail("blob sem morrer deveria ter derretido");
            if (target.isAlive()) helper.fail("blob ainda está vivo (hp=" + target.getHealth() + ")");
            AABB box = new AABB(helper.absolutePos(new BlockPos(3, 1, 3))).inflate(4);
            List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, box,
                    e -> e.getItem().is(ModItems.BLOB_ESSENCE.get()));
            if (drops.isEmpty()) helper.fail("Blob morto deveria ter deixado Essência de Blob");
        });
    }

    /** Explosão de Gelo solidifica lava próxima em obsidiana e congela inimigos com Lentidão III. */
    @GameTest(template = ARENA, timeoutTicks = 60)
    public static void frostNovaExtinguishesLavaAndChillsEnemy(GameTestHelper helper) {
        floor(helper, 7);
        // Cerca a lava para não escorrer.
        BlockPos lavaPos = new BlockPos(4, 1, 3);
        helper.setBlock(lavaPos.north(), Blocks.STONE);
        helper.setBlock(lavaPos.south(), Blocks.STONE);
        helper.setBlock(lavaPos.east(), Blocks.STONE);
        helper.setBlock(lavaPos.west(), Blocks.STONE);
        helper.setBlock(lavaPos, Blocks.LAVA);

        IronGolem golem = helper.spawn(ModEntities.IRON_GOLEM.get(), new BlockPos(3, 1, 3));
        golem.setPart(PartSlot.FIRST_CORE_INDEX, new ItemStack(ModItems.FROST_NOVA_CORE.get()));
        golem.setHealth(10.0F); // Abaixo de 35% de 40 HP

        FleshBlob blob = helper.spawn(ModEntities.FLESH_BLOB.get(), new BlockPos(2, 1, 3));
        float initialHp = blob.getHealth();

        // Golpe dispara a Explosão de Gelo automaticamente!
        golem.hurt(helper.getLevel().damageSources().mobAttack(blob), 2.0F);

        helper.assertBlockPresent(Blocks.OBSIDIAN, lavaPos);
        helper.assertTrue(blob.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Explosão de Gelo devia congelar o Blob");
        helper.assertTrue(blob.getHealth() < initialHp, "Explosão de Gelo devia causar dano de gelo no Blob");
        Golemmancy.LOGGER.info("[teste] Explosão de Gelo (lava -> obsidiana + congelamento) OK");
        helper.succeed();
    }

    /** Blobs de Carne nascem com variação aleatória de tamanho, hitbox e stats proporcionais (pequeno ágil, grande forte). */
    @GameTest(template = ARENA, timeoutTicks = 40)
    public static void fleshBlobRandomSizeScalesStatsAndHitbox(GameTestHelper helper) {
        floor(helper, 7);
        FleshBlob small = helper.spawn(ModEntities.FLESH_BLOB.get(), new BlockPos(2, 1, 3));
        FleshBlob large = helper.spawn(ModEntities.FLESH_BLOB.get(), new BlockPos(4, 1, 3));

        // Confirma que o fator sorteado ao nascer está dentro da faixa aleatória configurada.
        helper.assertTrue(small.getSizeFactor() >= FleshBlob.MIN_SIZE_FACTOR && small.getSizeFactor() <= FleshBlob.MAX_SIZE_FACTOR,
                "sizeFactor inicial fora da faixa: " + small.getSizeFactor());

        // Compara extremos: pequeno (0.75×) vs grande (1.40×) no mesmo nível 1.
        small.setTier(1);
        small.setSizeFactor(0.75F);
        large.setTier(1);
        large.setSizeFactor(1.40F);

        helper.assertTrue(large.getBbHeight() > small.getBbHeight() && large.getBbWidth() > small.getBbWidth(),
                "Hitbox do Blob grande devia ser maior que a do pequeno");
        helper.assertTrue(large.getMaxHealth() > small.getMaxHealth(),
                "Vida do Blob grande devia ser maior: " + large.getMaxHealth() + " vs " + small.getMaxHealth());
        helper.assertTrue(large.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)
                > small.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE),
                "Dano do Blob grande devia ser maior");
        helper.assertTrue(small.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED)
                > large.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED),
                "Blob pequeno devia ser mais rápido que o grande");

        // Verifica persistência no NBT.
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        large.addAdditionalSaveData(tag);
        FleshBlob reloaded = helper.spawn(ModEntities.FLESH_BLOB.get(), new BlockPos(3, 1, 5));
        reloaded.readAdditionalSaveData(tag);
        helper.assertTrue(Math.abs(reloaded.getSizeFactor() - 1.40F) < 0.01F,
                "sizeFactor não foi preservado no NBT: " + reloaded.getSizeFactor());

        Golemmancy.LOGGER.info("[teste] Blobs de Carne com tamanho aleatório (hitbox + vida/dano/velocidade + NBT) OK");
        helper.succeed();
    }

    /** Portal Dimensional montado recusa não-lutador, invoca Blobs N1 e o Golem Lutador abate. */
    @GameTest(template = LARGE, timeoutTicks = 420)
    public static void dimensionalPortalSummonsAndFighterSlays(GameTestHelper helper) {
        floor(helper, 32);
        Player creative = helper.makeMockPlayer(GameType.CREATIVE);
        creative.getAbilities().instabuild = true;
        creative.getAbilities().mayBuild = true;

        // Portal em (15, 2, 18) virado NORTE: arena limpa em z=12 (6 blocos ao norte).
        BlockPos portalPos = new BlockPos(15, 2, 18);
        helper.setBlock(portalPos, ModBlocks.DIMENSIONAL_PORTAL.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        DimensionalPortalBlockEntity portal = helper.getBlockEntity(portalPos);
        portal.autoBuild(creative);
        portal.tryForm();
        helper.assertTrue(portal.isFormed(), "Portal Dimensional não montou");

        // Golem comum (sem arma) é recusado como operador.
        StrawGolem unarmed = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(15, 1, 16));
        helper.assertFalse(portal.canOperate(unarmed), "Portal Dimensional não pode aceitar golem sem arma");
        unarmed.discard();

        // Golem de Ferro lutador (Lança + Escudo) opera o portal e abate os Blobs invocados.
        IronGolem fighter = helper.spawn(ModEntities.IRON_GOLEM.get(), new BlockPos(15, 1, 15));
        fighter.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.GOLEM_SPEAR.get()));
        fighter.setPart(PartSlot.FIRST_CORE_INDEX, new ItemStack(ModItems.GOLEM_SHIELD.get()));
        portal.replaceOperator(fighter);

        portal.setTargetTier(1);
        portal.getItems().setStackInSlot(DimensionalPortalBlockEntity.INPUT_SLOT, new ItemStack(Items.ROTTEN_FLESH, 2));

        helper.succeedWhen(() -> {
            if (portal.getTotalKills() < 1) {
                helper.fail("esperava ao menos 1 Blob abatido pelo Golem Lutador no Portal (kills="
                        + portal.getTotalKills() + ", active=" + portal.getActiveBlobs() + ", status=" + portal.getStatus() + ")");
            }
        });
    }
}
