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
 * Detector de Chunks (§3.8 / §8.1): revela se a chunk atual tem Suco, Lava ou é Rica em Minérios
 * (pode ter mais de um tipo ao mesmo tempo).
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

    private static void inspect(Level level, Player player, ChunkPos chunk) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        EnumSet<SpecialChunks.Resource> found = SpecialChunks.resourcesAt(serverLevel, chunk);
        if (found.isEmpty()) {
            player.displayClientMessage(Component.translatable("golemmancy.message.chunk_empty", chunk.x, chunk.z)
                    .withStyle(ChatFormatting.GRAY), true);
            level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(),
                    SoundSource.PLAYERS, 0.5F, 0.7F);
            return;
        }
        MutableComponent list = Component.empty();
        boolean first = true;
        for (SpecialChunks.Resource r : found) {
            if (!first) list.append(Component.literal(" · ").withStyle(ChatFormatting.DARK_GRAY));
            first = false;
            list.append(labelFor(r));
        }
        player.displayClientMessage(Component.translatable("golemmancy.message.chunk_found", chunk.x, chunk.z, list), true);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 0.7F, 1.25F);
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
