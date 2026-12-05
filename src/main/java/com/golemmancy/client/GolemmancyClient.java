package com.golemmancy.client;

import com.golemmancy.Golemmancy;
import com.golemmancy.client.render.GolemPartModels;
import com.golemmancy.client.render.StrawGolemRenderer;
import com.golemmancy.registry.ModEntities;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;

/**
 * Parte do mod que só roda no cliente (quem tem tela): modelos, texturas, menus.
 * Nunca é carregada num servidor dedicado.
 */
@Mod(value = Golemmancy.MODID, dist = Dist.CLIENT)
public class GolemmancyClient {
    public GolemmancyClient(IEventBus modEventBus, ModContainer container) {
        modEventBus.addListener(GolemmancyClient::registerRenderers);
        modEventBus.addListener(GolemmancyClient::registerModels);
        modEventBus.addListener(GolemPartModels::onModelsBaked);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.STRAW_GOLEM.get(), StrawGolemRenderer::new);
    }

    /** Os modelos das partes dos golems não pertencem a nenhum bloco, então pedimos para o jogo carregá-los. */
    private static void registerModels(ModelEvent.RegisterAdditional event) {
        StrawGolemRenderer.MODELS.forEach(event::register);
    }
}
