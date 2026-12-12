package com.golemmancy.item;

import java.util.List;

import com.golemmancy.client.screen.ResearchBookScreen;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Livro de Pesquisa (§11.1): abre a árvore visual de tecnologias e mostra o progresso do mundo. */
public class ResearchBookItem extends Item {
    public ResearchBookItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide) {
            ClientOpener.open();
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.golemmancy.research_book.tooltip").withStyle(ChatFormatting.GRAY));
    }

    private static final class ClientOpener {
        private static void open() {
            net.minecraft.client.Minecraft.getInstance().setScreen(new ResearchBookScreen());
        }
    }
}
