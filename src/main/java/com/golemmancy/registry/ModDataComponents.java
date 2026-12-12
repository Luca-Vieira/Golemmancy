package com.golemmancy.registry;

import java.util.UUID;

import com.golemmancy.Golemmancy;
import com.golemmancy.item.BatonMode;
import com.mojang.serialization.Codec;

import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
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

    /** Nível de buff recebido na Montadora de Golems (0 = padrão, 1 = Vigoroso com Glowstone, futuros = Suco). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> GOLEM_BOOST =
            DATA_COMPONENTS.registerComponentType("golem_boost", builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Dados completos de um golem recolhido pela Varinha de Recolher (§3.8). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CustomData>> PACKED_GOLEM =
            DATA_COMPONENTS.registerComponentType("packed_golem", builder -> builder
                    .persistent(CustomData.CODEC)
                    .networkSynchronized(CustomData.STREAM_CODEC));

    /** Configuração copiada de um golem (pontos, filtros, área, distribuição e bloco de caminho — §4.6). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CustomData>> GOLEM_CONFIG =
            DATA_COMPONENTS.registerComponentType("golem_config", builder -> builder
                    .persistent(CustomData.CODEC)
                    .networkSynchronized(CustomData.STREAM_CODEC));

    public static BatonMode batonMode(ItemStack stack) {
        return BatonMode.byId(stack.getOrDefault(BATON_MODE.get(), 0));
    }

    private ModDataComponents() {}
}
