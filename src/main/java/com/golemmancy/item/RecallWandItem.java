package com.golemmancy.item;

import java.util.List;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.registry.ModDataComponents;
import com.golemmancy.registry.ModItems;
import com.golemmancy.structure.StationControllerBlockEntity;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

/**
 * Varinha de recolher (§3.8): clique direito em qualquer golem transforma o golem inteiro
 * (peças, carga, líquidos, energia, buff, corda e todas as ordens) num {@link PackedGolemItem}.
 * A varinha nunca é consumida.
 */
public class RecallWandItem extends Item {
    public RecallWandItem(Properties properties) {
        super(properties);
    }

    /** Recolhe o golem para um item completo, entregando ao jogador (ou soltando aos pés se cheio). */
    public static ItemStack packGolem(Player player, BaseGolem golem) {
        Level level = golem.level();
        // Se estava operando uma estrutura, libera o posto antes de guardar.
        BlockPos stationPos = golem.getStationPos();
        if (stationPos != null && level.getBlockEntity(stationPos) instanceof StationControllerBlockEntity controller
                && golem.getUUID().equals(controller.getOperatorId())) {
            controller.setOperator(null);
        }

        CompoundTag entityTag = new CompoundTag();
        golem.saveWithoutId(entityTag);
        // Remove dados ligados à posição/entidade antiga para poder recolocar em qualquer lugar sem conflito.
        entityTag.remove("Pos");
        entityTag.remove("Motion");
        entityTag.remove("Rotation");
        entityTag.remove("UUID");
        entityTag.remove("Dimension");
        entityTag.remove("PortalCooldown");

        CompoundTag wrapper = new CompoundTag();
        wrapper.putString("EntityType", BuiltInRegistries.ENTITY_TYPE.getKey(golem.getType()).toString());
        wrapper.put("EntityData", entityTag);
        wrapper.putString("DisplayName", golem.getDisplayName().getString());
        wrapper.putInt("WindPercent", golem.getWindPercent());
        wrapper.putInt("BoostTier", golem.getBoostTier());
        int partsCount = 0;
        for (int i = 0; i < PartSlot.TOTAL; i++) {
            if (!golem.getPart(i).isEmpty()) partsCount++;
        }
        wrapper.putInt("PartsCount", partsCount);
        wrapper.putBoolean("HasOrders", golem.hasRoute() || golem.hasArea());

        ItemStack packed = new ItemStack(ModItems.PACKED_GOLEM.get());
        packed.set(ModDataComponents.PACKED_GOLEM.get(), CustomData.of(wrapper));
        ItemStack snapshot = packed.copy();

        golem.remove(Entity.RemovalReason.DISCARDED);
        if (!player.getInventory().add(packed)) {
            player.drop(packed, false);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.5F, 1.4F);
        player.displayClientMessage(Component.translatable("golemmancy.message.golem_packed", golem.getDisplayName()), true);
        return snapshot;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.golemmancy.recall_wand.desc").withStyle(ChatFormatting.GRAY));
    }
}
