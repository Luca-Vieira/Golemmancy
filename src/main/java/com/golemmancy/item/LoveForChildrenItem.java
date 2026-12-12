package com.golemmancy.item;

import java.util.List;

import com.golemmancy.entity.BaseGolem;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;

/**
 * "Amor pelos Filhos" (§10 / D90): troféu épico deixado pela Golem Mãe ao ser derrotada.
 * Não é consumido: clicar direito num golem concede a bênção ★ Supervigoroso e restaura 100% de vida e corda.
 */
public class LoveForChildrenItem extends Item {
    public LoveForChildrenItem(Properties properties) {
        super(properties.stacksTo(1).rarity(Rarity.EPIC));
    }

    /** Abençoa um golem com ★ Supervigoroso, vida máxima e corda cheia (sem consumir o troféu). */
    public static void blessGolem(Player player, BaseGolem golem) {
        golem.setBoostTier(2);
        golem.setHealth(golem.getMaxHealth());
        golem.setWind(golem.getMaxWind());
        if (golem.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.HEART, golem.getX(), golem.getY() + golem.getBbHeight() + 0.2,
                    golem.getZ(), 8, 0.35, 0.25, 0.35, 0.02);
            server.playSound(null, golem.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS, 0.9F, 1.3F);
        }
        player.displayClientMessage(Component.translatable("golemmancy.message.golem_blessed",
                golem.getDisplayName()).withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.golemmancy.love_for_children.desc1").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("item.golemmancy.love_for_children.desc2").withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
