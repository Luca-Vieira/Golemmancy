package com.golemmancy.item;

import java.util.List;
import java.util.UUID;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.registry.ModDataComponents;
import com.golemmancy.structure.StationControllerBlockEntity;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;

/**
 * Batuta de Comando: a ferramenta das ordens simples.
 * <ul>
 *   <li>Clique direito num golem: seleciona o golem (a seleção é feita em {@link BaseGolem}).</li>
 *   <li>Clique direito num baú: define o ponto de <b>coleta</b> do golem selecionado.</li>
 *   <li>Agachado + clique direito num baú: define o ponto de <b>entrega</b>.</li>
 *   <li>Agachado + clique direito no ar: limpa a seleção.</li>
 * </ul>
 */
public class CommandBatonItem extends Item {
    public CommandBatonItem(Properties properties) {
        super(properties);
    }

    /**
     * Roda antes do baú abrir: assim clicar num baú com a Batuta marca o baú em vez de abrir a tela dele.
     */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;

        boolean station = level.getBlockEntity(pos) instanceof StationControllerBlockEntity;
        // Só reage a controladores de estrutura e a blocos com inventário.
        if (!station && level.getCapability(Capabilities.ItemHandler.BLOCK, pos, null) == null) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;

        UUID selected = stack.get(ModDataComponents.SELECTED_GOLEM.get());
        if (selected == null) {
            player.displayClientMessage(Component.translatable("golemmancy.message.no_golem_selected"), true);
            return InteractionResult.SUCCESS;
        }

        Entity entity = ((ServerLevel) level).getEntity(selected);
        if (!(entity instanceof BaseGolem golem)) {
            player.displayClientMessage(Component.translatable("golemmancy.message.golem_not_found"), true);
            return InteractionResult.SUCCESS;
        }

        String coords = pos.toShortString();
        if (level.getBlockEntity(pos) instanceof StationControllerBlockEntity controller) {
            assignOperator(player, golem, controller);
            return InteractionResult.SUCCESS;
        }
        golem.setStationPos(null);
        if (player.isShiftKeyDown()) {
            golem.setDropoffPos(pos.immutable());
            player.displayClientMessage(Component.translatable("golemmancy.message.dropoff_set", coords), true);
        } else {
            golem.setPickupPos(pos.immutable());
            player.displayClientMessage(Component.translatable("golemmancy.message.pickup_set", coords), true);
        }
        level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6F, player.isShiftKeyDown() ? 0.8F : 1.2F);
        return InteractionResult.SUCCESS;
    }

    /**
     * Clique num controlador: o golem vira o operador da estrutura.
     * Agachado: tira o golem do posto.
     */
    private static void assignOperator(Player player, BaseGolem golem, StationControllerBlockEntity controller) {
        BlockPos pos = controller.getBlockPos();
        Level level = controller.getLevel();
        if (player.isShiftKeyDown()) {
            if (golem.getUUID().equals(controller.getOperatorId())) controller.setOperator(null);
            if (pos.equals(golem.getStationPos())) golem.setStationPos(null);
            player.displayClientMessage(Component.translatable("golemmancy.message.operator_removed", golem.getDisplayName()), true);
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6F, 0.6F);
            return;
        }
        // Um golem opera uma estrutura por vez: sai do posto antigo.
        BlockPos old = golem.getStationPos();
        if (old != null && !old.equals(pos) && level.getBlockEntity(old) instanceof StationControllerBlockEntity previous
                && golem.getUUID().equals(previous.getOperatorId())) {
            previous.setOperator(null);
        }
        controller.setOperator(golem.getUUID());
        golem.setStationPos(pos);
        player.displayClientMessage(Component.translatable("golemmancy.message.operator_set",
                golem.getDisplayName(), controller.getBlockState().getBlock().getName()), true);
        level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6F, 1.5F);
    }

    /** Agachado + clique direito no ar: limpa a seleção. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && stack.has(ModDataComponents.SELECTED_GOLEM.get())) {
            if (!level.isClientSide) {
                stack.remove(ModDataComponents.SELECTED_GOLEM.get());
                player.displayClientMessage(Component.translatable("golemmancy.message.selection_cleared"), true);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        return InteractionResultHolder.pass(stack);
    }

    /** Brilha quando há um golem selecionado. */
    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(ModDataComponents.SELECTED_GOLEM.get());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (stack.has(ModDataComponents.SELECTED_GOLEM.get())) {
            tooltip.add(Component.translatable("item.golemmancy.command_baton.selected").withStyle(ChatFormatting.GOLD));
        }
        tooltip.add(Component.translatable("item.golemmancy.command_baton.tooltip.select").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.golemmancy.command_baton.tooltip.pickup").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.golemmancy.command_baton.tooltip.dropoff").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.golemmancy.command_baton.tooltip.operator").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.golemmancy.command_baton.tooltip.clear").withStyle(ChatFormatting.GRAY));
    }
}
