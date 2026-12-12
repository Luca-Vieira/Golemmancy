package com.golemmancy.item;

import java.util.List;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.logistics.GolemConfig;
import com.golemmancy.registry.ModDataComponents;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

/**
 * Cartão de configuração (§4.6 / D94): guarda as ordens de um golem para reutilizar ou arquivar num baú.
 * <ul>
 *   <li><b>Shift + clique num golem:</b> salva as ordens dele neste cartão.</li>
 *   <li><b>Clique normal num golem:</b> cola as ordens do cartão naquele golem.</li>
 *   <li><b>Shift + clique no ar:</b> limpa o cartão.</li>
 * </ul>
 */
public class ConfigCardItem extends Item {
    public ConfigCardItem(Properties properties) {
        super(properties);
    }

    public static void interactGolem(Player player, ItemStack card, BaseGolem golem) {
        Level level = golem.level();
        if (player.isShiftKeyDown()) {
            card.set(ModDataComponents.GOLEM_CONFIG.get(), GolemConfig.capture(golem));
            level.playSound(null, golem.blockPosition(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT,
                    SoundSource.PLAYERS, 0.7F, 1.2F);
            player.displayClientMessage(Component.translatable("golemmancy.message.config_copied", golem.getDisplayName()), true);
            return;
        }
        CustomData saved = card.get(ModDataComponents.GOLEM_CONFIG.get());
        if (saved == null) {
            player.displayClientMessage(Component.translatable("golemmancy.message.config_empty"), true);
            return;
        }
        GolemConfig.ApplyResult result = GolemConfig.apply(saved, golem);
        level.playSound(null, golem.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(),
                SoundSource.PLAYERS, 0.7F, result.partial() ? 0.9F : 1.4F);
        player.displayClientMessage(result.partial() && result.warning() != null
                ? result.warning()
                : Component.translatable("golemmancy.message.config_pasted", golem.getDisplayName()), true);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && stack.has(ModDataComponents.GOLEM_CONFIG.get())) {
            if (!level.isClientSide) {
                stack.remove(ModDataComponents.GOLEM_CONFIG.get());
                player.displayClientMessage(Component.translatable("golemmancy.message.config_cleared"), true);
                level.playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(),
                        SoundSource.PLAYERS, 0.5F, 0.8F);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        return super.use(level, player, hand);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(ModDataComponents.GOLEM_CONFIG.get());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CustomData saved = stack.get(ModDataComponents.GOLEM_CONFIG.get());
        if (saved != null) {
            GolemConfig.appendSummaryTooltip(saved, tooltip);
        } else {
            tooltip.add(Component.translatable("item.golemmancy.config_card.empty").withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("item.golemmancy.config_card.copy_hint").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("item.golemmancy.config_card.paste_hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
