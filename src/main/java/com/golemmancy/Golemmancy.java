package com.golemmancy;

import org.slf4j.Logger;

import com.golemmancy.entity.StrawGolem;
import com.golemmancy.registry.ModCreativeTabs;
import com.golemmancy.registry.ModDataComponents;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModItems;
import com.mojang.logging.LogUtils;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

/**
 * Ponto de entrada do mod. O NeoForge cria esta classe quando o jogo carrega o Golemmancy.
 * Aqui registramos tudo o que o mod adiciona: golems, itens, abas do modo criativo...
 */
@Mod(Golemmancy.MODID)
public class Golemmancy {
    /** Identificador do mod: aparece em tudo que ele registra, ex.: "golemmancy:straw_hat". */
    public static final String MODID = "golemmancy";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Golemmancy(IEventBus modEventBus, ModContainer modContainer) {
        ModDataComponents.DATA_COMPONENTS.register(modEventBus);
        ModEntities.ENTITY_TYPES.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModCreativeTabs.CREATIVE_TABS.register(modEventBus);

        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::registerAttributes);
    }

    /** Cria um identificador dentro do mod, ex.: id("straw_hat") = "golemmancy:straw_hat". */
    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("Golemmancy carregado: os golems estão acordando.");
    }

    /** Vida, velocidade etc. de cada golem. */
    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.STRAW_GOLEM.get(), StrawGolem.createAttributes().build());
    }
}
