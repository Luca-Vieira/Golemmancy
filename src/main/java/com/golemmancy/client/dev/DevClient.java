package com.golemmancy.client.dev;

import com.golemmancy.dev.DevValues;
import com.golemmancy.network.DevOpenPayload;
import com.golemmancy.network.DevRecipePayload;

import net.minecraft.client.Minecraft;

/** Respostas do servidor para as telas do desenvolvedor (só cliente). */
public final class DevClient {
    private DevClient() {}

    public static void openValues(DevOpenPayload payload) {
        DevValues.setClientOverrides(payload.values());
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof DevValuesScreen screen) {
            screen.update(payload);
        } else {
            mc.setScreen(new DevValuesScreen(payload));
        }
    }

    public static void dataReply(com.golemmancy.network.DevDataPayload.Reply reply) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof DevDataScreen screen) {
            screen.onReply(reply);
        } else if (reply.open()) {
            mc.setScreen(new DevDataScreen(reply));
        }
    }

    public static void recipeReply(DevRecipePayload.Reply reply) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof DevRecipesScreen screen) {
            screen.onReply(reply);
        } else if (reply.open()) {
            DevRecipesScreen.pending = reply;
            mc.setScreen(new DevRecipesScreen());
        }
    }
}
