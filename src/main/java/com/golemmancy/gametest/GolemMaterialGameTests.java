package com.golemmancy.gametest;

import java.util.List;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.BaseGolem;
import com.golemmancy.entity.WoodGolem;
import com.golemmancy.entity.WoolGolem;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Reforma visual: o golem guarda o bloco de onde nasceu (o cliente pinta o corpo com ele).
 */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class GolemMaterialGameTests {
    private static final String SMALL = "empty_7x4x7";

    /** Desperta um golem em dois blocos iguais e devolve o golem criado. */
    private static <T extends BaseGolem> T awaken(GameTestHelper helper, Block block, Class<T> type) {
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        }
        BlockPos bottom = new BlockPos(3, 1, 3);
        BlockPos top = new BlockPos(3, 2, 3);
        helper.setBlock(bottom, block);
        helper.setBlock(top, block);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack core = new ItemStack(ModItems.AWAKENING_CORE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, core);
        BlockPos absTop = helper.absolutePos(top);
        core.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absTop), Direction.UP, absTop, false)));
        List<T> woken = helper.getLevel().getEntitiesOfClass(type, new AABB(helper.absolutePos(bottom)).inflate(1.5));
        helper.assertTrue(woken.size() == 1, "golem não despertou com " + block);
        return woken.getFirst();
    }

    /** Golem de madeira nascido de bétula guarda a bétula, e ela sobrevive a gravar e carregar. */
    @GameTest(template = SMALL, timeoutTicks = 100)
    public static void woodGolemRemembersBirch(GameTestHelper helper) {
        WoodGolem golem = awaken(helper, Blocks.BIRCH_LOG, WoodGolem.class);
        helper.assertTrue(golem.getMaterialBlock() == Blocks.BIRCH_LOG, "material: " + golem.getMaterialBlock());

        CompoundTag tag = new CompoundTag();
        golem.addAdditionalSaveData(tag);
        WoodGolem copy = helper.spawn(ModEntities.WOOD_GOLEM.get(), new BlockPos(1, 1, 1));
        helper.assertTrue(copy.getMaterialBlock() == null, "golem novo sem origem deveria usar o visual padrão");
        copy.readAdditionalSaveData(tag);
        helper.assertTrue(copy.getMaterialBlock() == Blocks.BIRCH_LOG, "material após carregar: " + copy.getMaterialBlock());
        helper.succeed();
    }

    /** Golem de lã nascido de lã vermelha guarda a cor. */
    @GameTest(template = SMALL, timeoutTicks = 100)
    public static void woolGolemRemembersColor(GameTestHelper helper) {
        WoolGolem golem = awaken(helper, Blocks.RED_WOOL, WoolGolem.class);
        helper.assertTrue(golem.getMaterialBlock() == Blocks.RED_WOOL, "material: " + golem.getMaterialBlock());
        helper.succeed();
    }
}
