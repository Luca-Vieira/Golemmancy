package com.golemmancy.client;

import com.golemmancy.network.BatonClearPayload;
import com.golemmancy.network.BatonModePayload;
import com.golemmancy.registry.ModDataComponents;
import com.golemmancy.registry.ModItems;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Atalhos da Batuta no cliente:
 * <ul>
 *   <li>Shift + rodinha do mouse: troca o modo (em vez de trocar o item da barra);</li>
 *   <li>clique esquerdo: limpa a seleção (e não quebra o bloco nem bate no que estiver na mira).</li>
 * </ul>
 */
public final class BatonScrollHandler {
    public static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null || !mc.player.isShiftKeyDown()) return;
        if (!mc.player.getMainHandItem().is(ModItems.COMMAND_BATON.get())) return;
        double delta = event.getScrollDeltaY();
        if (delta == 0) return;
        event.setCanceled(true);
        PacketDistributor.sendToServer(new BatonModePayload(delta > 0 ? -1 : 1));
    }

    public static void onClickInput(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (!event.isAttack() || mc.player == null) return;
        ItemStack stack = mc.player.getItemInHand(event.getHand());
        if (!stack.is(ModItems.COMMAND_BATON.get())) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        if (stack.has(ModDataComponents.SELECTED_GOLEM.get())) PacketDistributor.sendToServer(BatonClearPayload.INSTANCE);
    }

    private BatonScrollHandler() {}
}
