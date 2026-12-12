package com.golemmancy.item;

import java.util.EnumSet;
import java.util.List;

import com.golemmancy.world.SpecialChunks;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

/**
 * Detector de Chunks (§3.8 / §8.1): revela a grade <b>3×3 de chunks</b> em volta da posição clicada
 * (Suco, Lava e Rica em Minérios), poupando tempo de exploração.
 */
public class ChunkDetectorItem extends Item {
    public ChunkDetectorItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        inspect(level, player, new ChunkPos(player.blockPosition()));
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player != null) {
            inspect(context.getLevel(), player, new ChunkPos(context.getClickedPos()));
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    private static void inspect(Level level, Player player, ChunkPos center) {
        if (!(level instanceof ServerLevel serverLevel)) return;

        int richChunks = 0;
        EnumSet<SpecialChunks.Resource> centerFound = SpecialChunks.resourcesAt(serverLevel, center);

        // Cabeçalho no chat com mapa 3×3 (Norte = cima, Sul = baixo, Oeste = esquerda, Leste = direita).
        player.sendSystemMessage(Component.translatable("golemmancy.message.chunk_scan_header", center.x, center.z)
                .withStyle(ChatFormatting.YELLOW));

        for (int dz = -1; dz <= 1; dz++) {
            MutableComponent row = Component.literal("  ");
            for (int dx = -1; dx <= 1; dx++) {
                ChunkPos c = new ChunkPos(center.x + dx, center.z + dz);
                EnumSet<SpecialChunks.Resource> res = SpecialChunks.resourcesAt(serverLevel, c);
                if (!res.isEmpty()) richChunks++;
                boolean isCenter = dx == 0 && dz == 0;
                row.append(formatCell(res, isCenter));
                if (dx < 1) row.append(Component.literal(" "));
            }
            player.sendSystemMessage(row);
        }
        player.sendSystemMessage(Component.translatable("golemmancy.message.chunk_scan_legend")
                .withStyle(ChatFormatting.DARK_GRAY));

        // Barra de ação: resumo rápido da chunk atual + total no 3×3.
        if (centerFound.isEmpty()) {
            player.displayClientMessage(Component.translatable("golemmancy.message.chunk_empty_3x3",
                    center.x, center.z, richChunks).withStyle(richChunks > 0 ? ChatFormatting.YELLOW : ChatFormatting.GRAY), true);
        } else {
            MutableComponent list = Component.empty();
            boolean first = true;
            for (SpecialChunks.Resource r : centerFound) {
                if (!first) list.append(Component.literal(" · ").withStyle(ChatFormatting.DARK_GRAY));
                first = false;
                list.append(labelFor(r));
            }
            player.displayClientMessage(Component.translatable("golemmancy.message.chunk_found", center.x, center.z, list), true);
        }

        if (richChunks > 0) {
            level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS, 0.7F, centerFound.isEmpty() ? 1.0F : 1.3F);
        } else {
            level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(),
                    SoundSource.PLAYERS, 0.5F, 0.7F);
        }
    }

    private static Component formatCell(EnumSet<SpecialChunks.Resource> res, boolean isCenter) {
        MutableComponent cell = Component.literal(isCenter ? "<" : "[")
                .withStyle(isCenter ? ChatFormatting.WHITE : ChatFormatting.DARK_GRAY);
        if (res.isEmpty()) {
            cell.append(Component.literal("···").withStyle(ChatFormatting.DARK_GRAY));
        } else {
            cell.append(res.contains(SpecialChunks.Resource.JUICE)
                    ? Component.literal("S").withStyle(ChatFormatting.GREEN)
                    : Component.literal("·").withStyle(ChatFormatting.DARK_GRAY));
            cell.append(res.contains(SpecialChunks.Resource.LAVA)
                    ? Component.literal("L").withStyle(ChatFormatting.GOLD)
                    : Component.literal("·").withStyle(ChatFormatting.DARK_GRAY));
            cell.append(res.contains(SpecialChunks.Resource.ORE_RICH)
                    ? Component.literal("M").withStyle(ChatFormatting.AQUA)
                    : Component.literal("·").withStyle(ChatFormatting.DARK_GRAY));
        }
        cell.append(Component.literal(isCenter ? ">" : "]")
                .withStyle(isCenter ? ChatFormatting.WHITE : ChatFormatting.DARK_GRAY));
        return cell;
    }

    private static Component labelFor(SpecialChunks.Resource resource) {
        return switch (resource) {
            case JUICE -> Component.translatable("golemmancy.chunk.juice").withStyle(ChatFormatting.GREEN);
            case LAVA -> Component.translatable("golemmancy.chunk.lava").withStyle(ChatFormatting.GOLD);
            case ORE_RICH -> Component.translatable("golemmancy.chunk.ore_rich").withStyle(ChatFormatting.AQUA);
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.golemmancy.chunk_detector.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
