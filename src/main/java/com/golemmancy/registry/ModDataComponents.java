package com.golemmancy.registry;

import java.util.UUID;

import com.golemmancy.Golemmancy;
import com.golemmancy.item.BatonMode;
import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Dados guardados dentro dos itens (ex.: qual golem a Batuta selecionou). */
public final class ModDataComponents {
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Golemmancy.MODID);

    /** O golem selecionado pela Batuta de Comando. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<UUID>> SELECTED_GOLEM =
            DATA_COMPONENTS.registerComponentType("selected_golem", builder -> builder
                    .persistent(UUIDUtil.CODEC)
                    .networkSynchronized(UUIDUtil.STREAM_CODEC));

    /** O modo da Batuta (rota, filtro...). Guardado como número; ver {@link BatonMode}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> BATON_MODE =
            DATA_COMPONENTS.registerComponentType("baton_mode", builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Modo área: o primeiro canto já clicado (espera o canto oposto). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BlockPos>> AREA_CORNER =
            DATA_COMPONENTS.registerComponentType("area_corner", builder -> builder
                    .persistent(BlockPos.CODEC)
                    .networkSynchronized(BlockPos.STREAM_CODEC));

    public static BatonMode batonMode(ItemStack stack) {
        return BatonMode.byId(stack.getOrDefault(BATON_MODE.get(), 0));
    }

    private ModDataComponents() {}
}
