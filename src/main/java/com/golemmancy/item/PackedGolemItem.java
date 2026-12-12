package com.golemmancy.item;

import java.util.List;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.registry.ModDataComponents;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Golem recolhido pela {@link RecallWandItem} (§3.8). Guarda o golem inteiro: peças, carga, líquidos,
 * energia, buff, corda e ordens. Ao clicar num bloco, coloca o mesmo golem de volta no mundo.
 */
public class PackedGolemItem extends Item {
    public PackedGolemItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        ItemStack stack = context.getItemInHand();
        CustomData data = stack.get(ModDataComponents.PACKED_GOLEM.get());
        if (data == null) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;

        BlockPos spawnPos = context.getClickedPos().relative(context.getClickedFace());
        BaseGolem spawned = unpackAt((ServerLevel) level, stack, spawnPos, context.getPlayer());
        if (spawned == null) return InteractionResult.FAIL;

        Player player = context.getPlayer();
        if (player != null && !player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        level.playSound(null, spawnPos, SoundEvents.CHICKEN_EGG, SoundSource.PLAYERS, 0.8F, 1.1F);
        return InteractionResult.CONSUME;
    }

    /** Recria o golem guardado no item em {@code pos} (usado pelo clique direito e por testes). */
    @javax.annotation.Nullable
    public static BaseGolem unpackAt(ServerLevel level, ItemStack stack, BlockPos pos, @javax.annotation.Nullable Player player) {
        CustomData data = stack.get(ModDataComponents.PACKED_GOLEM.get());
        if (data == null) return null;

        CompoundTag wrapper = data.copyTag();
        ResourceLocation typeId = ResourceLocation.tryParse(wrapper.getString("EntityType"));
        if (typeId == null) return null;

        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(typeId).orElse(null);
        if (type == null) return null;

        Entity created = type.create(level);
        if (!(created instanceof BaseGolem golem)) return null;

        CompoundTag entityData = wrapper.getCompound("EntityData").copy();
        golem.load(entityData);
        golem.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5,
                player != null ? player.getYRot() + 180.0F : 0.0F, 0.0F);
        level.addFreshEntity(golem);
        return golem;
    }

    @Override
    public Component getName(ItemStack stack) {
        CustomData data = stack.get(ModDataComponents.PACKED_GOLEM.get());
        if (data != null) {
            String savedName = data.copyTag().getString("DisplayName");
            if (!savedName.isEmpty()) {
                return Component.translatable("item.golemmancy.packed_golem.named", savedName);
            }
        }
        return super.getName(stack);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(ModDataComponents.PACKED_GOLEM.get());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CustomData data = stack.get(ModDataComponents.PACKED_GOLEM.get());
        if (data == null) {
            tooltip.add(Component.translatable("item.golemmancy.packed_golem.empty").withStyle(ChatFormatting.GRAY));
            return;
        }
        CompoundTag tag = data.copyTag();
        int boost = tag.getInt("BoostTier");
        if (boost >= 2) {
            tooltip.add(Component.translatable("golemmancy.screen.parts.boost_supervigorous").withStyle(ChatFormatting.GREEN));
        } else if (boost >= 1) {
            tooltip.add(Component.translatable("golemmancy.screen.parts.boost_vigorous").withStyle(ChatFormatting.GOLD));
        }
        tooltip.add(Component.translatable("item.golemmancy.packed_golem.stats",
                tag.getInt("WindPercent"), tag.getInt("PartsCount")).withStyle(ChatFormatting.AQUA));
        if (tag.getBoolean("HasOrders")) {
            tooltip.add(Component.translatable("item.golemmancy.packed_golem.has_orders").withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("item.golemmancy.packed_golem.place_hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
