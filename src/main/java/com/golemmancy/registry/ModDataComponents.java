package com.golemmancy.registry;

import java.util.UUID;

import com.golemmancy.Golemmancy;

import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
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

    private ModDataComponents() {}
}
