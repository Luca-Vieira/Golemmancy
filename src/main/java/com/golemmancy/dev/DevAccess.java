package com.golemmancy.dev;

import java.io.IOException;
import java.util.Map;

import com.golemmancy.Golemmancy;
import com.golemmancy.network.DevOpenPayload;
import com.golemmancy.network.DevRecipePayload;
import com.golemmancy.network.DevValuesSyncPayload;
import com.mojang.brigadier.CommandDispatcher;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Entrada da interface de desenvolvedor: o comando {@code /golemmancy dev} (só operadores, nível 2) e as
 * respostas às telas. Toda mensagem que chega da tela confere de novo a permissão.
 */
public final class DevAccess {
    public static final int PERMISSION = 2;

    private DevAccess() {}

    public static boolean allowed(ServerPlayer player) {
        return player.hasPermissions(PERMISSION);
    }

    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        d.register(Commands.literal("golemmancy")
                .then(Commands.literal("dev")
                        .requires(src -> src.hasPermission(PERMISSION))
                        .executes(ctx -> {
                            openValues(ctx.getSource().getPlayerOrException(), "");
                            return 1;
                        })
                        .then(Commands.literal("reload").executes(ctx -> {
                            DevValues.load();
                            DevValues.syncToAll();
                            ctx.getSource().sendSuccess(() -> Component.translatable("golemmancy.dev.reloaded",
                                    DevValues.overrides().size()), true);
                            return 1;
                        }))));
    }

    public static void openValues(ServerPlayer player, String message) {
        PacketDistributor.sendToPlayer(player, new DevOpenPayload(DevValues.entries(), DevValues.overrides(), message));
    }

    /** A tela de valores mandou a lista inteira para salvar. */
    public static void handleSave(ServerPlayer player, Map<String, Double> values) {
        if (!allowed(player)) return;
        String msg;
        try {
            DevValues.setAll(player.server, values);
            msg = Component.translatable("golemmancy.dev.saved", DevValues.overrides().size()).getString();
            Golemmancy.LOGGER.info("{} salvou {} valores do desenvolvedor", player.getGameProfile().getName(),
                    DevValues.overrides().size());
        } catch (IOException e) {
            msg = Component.translatable("golemmancy.dev.recipe.err_io", e.getMessage()).getString();
        }
        openValues(player, msg);
    }

    /** Ações do editor de receitas. */
    public static void handleRecipe(ServerPlayer player, DevRecipePayload p) {
        if (!allowed(player)) return;
        if (p.action().equals("open")) {
            player.openMenu(new SimpleMenuProvider((id, inv, pl) -> new DevRecipeMenu(id, inv),
                    Component.translatable("golemmancy.dev.recipe.title")));
            reply(player, "", "");
            return;
        }
        if (!(player.containerMenu instanceof DevRecipeMenu menu)) return;
        switch (p.action()) {
            case "save" -> reply(player, p.kind(), DevRecipes.save(player.server, menu.grid, p.kind(), p.id()).getString());
            case "delete" -> reply(player, p.kind(), DevRecipes.delete(player.server, p.id()).getString());
            case "load" -> {
                String type = DevRecipes.load(menu.grid, p.id());
                menu.broadcastChanges();
                reply(player, type == null ? p.kind() : type, type == null
                        ? Component.translatable("golemmancy.dev.recipe.err_load", p.id()).getString()
                        : Component.translatable("golemmancy.dev.recipe.loaded", p.id()).getString());
            }
            case "clear" -> {
                for (int i = 0; i < 10; i++) menu.grid.setItem(i, net.minecraft.world.item.ItemStack.EMPTY);
                menu.broadcastChanges();
                reply(player, p.kind(), "");
            }
            default -> { }
        }
    }

    private static void reply(ServerPlayer player, String type, String message) {
        PacketDistributor.sendToPlayer(player, new DevRecipePayload.Reply(type, DevRecipes.list(), message));
    }

    public static DevValuesSyncPayload loginSync() {
        return DevValues.syncPayload();
    }
}
