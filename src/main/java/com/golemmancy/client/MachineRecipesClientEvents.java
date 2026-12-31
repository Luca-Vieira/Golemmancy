package com.golemmancy.client;

import com.golemmancy.Golemmancy;
import com.golemmancy.structure.MachineRecipes;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RecipesUpdatedEvent;

/**
 * O cliente reaproveita o mesmo gerenciador de receitas quando o servidor manda receitas novas (ao entrar no
 * mundo, ao recarregar ou ao salvar pelo editor de desenvolvedor), então a cache dos processos é limpa aqui.
 */
@EventBusSubscriber(modid = Golemmancy.MODID, value = Dist.CLIENT)
public final class MachineRecipesClientEvents {
    private MachineRecipesClientEvents() {}

    @SubscribeEvent
    public static void onRecipesUpdated(RecipesUpdatedEvent event) {
        MachineRecipes.invalidateClient();
    }
}
