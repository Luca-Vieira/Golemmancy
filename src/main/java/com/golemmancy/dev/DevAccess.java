package com.golemmancy.dev;

import java.io.IOException;
import java.util.Map;
import java.util.function.Consumer;

import com.golemmancy.Golemmancy;
import com.golemmancy.network.DevOpenPayload;
import com.golemmancy.network.DevRecipePayload;
import com.golemmancy.network.DevValuesSyncPayload;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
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
                        }))
                        // Para testar Carregadores sem esperar a corda acabar andando.
                        .then(Commands.literal("research")
                                .then(Commands.literal("all").executes(ctx -> researchCommand(ctx.getSource(), true)))
                                .then(Commands.literal("reset").executes(ctx -> researchCommand(ctx.getSource(), false))))
                        .then(Commands.literal("wind")
                                .then(Commands.argument("percent", IntegerArgumentType.integer(0, 100))
                                        .executes(ctx -> windCommand(ctx.getSource(),
                                                IntegerArgumentType.getInteger(ctx, "percent"), 16))
                                        .then(Commands.argument("radius", IntegerArgumentType.integer(1, 128))
                                                .executes(ctx -> windCommand(ctx.getSource(),
                                                        IntegerArgumentType.getInteger(ctx, "percent"),
                                                        IntegerArgumentType.getInteger(ctx, "radius"))))))));
    }

    /** {@code /golemmancy dev research all|reset}: libera ou apaga todas as pesquisas do mundo. */
    private static int researchCommand(CommandSourceStack src, boolean all) {
        var data = com.golemmancy.research.ResearchSavedData.get(src.getLevel());
        int n = all ? data.completeAll(src.getServer()) : data.resetAll(src.getServer());
        String key = all ? "golemmancy.dev.research_all" : "golemmancy.dev.research_reset";
        src.sendSuccess(() -> Component.translatable(key, n), true);
        return Math.max(1, n);
    }

    private static int windCommand(CommandSourceStack src, int percent, int radius) {
        int n = setWindNear(src.getLevel(), src.getPosition(), radius, percent);
        src.sendSuccess(() -> Component.translatable("golemmancy.dev.wind_set", n, percent, radius), true);
        return n;
    }

    /** Põe a corda dos golems num raio em {@code percent}% do máximo de cada um. Devolve quantos mudaram. */
    public static int setWindNear(net.minecraft.server.level.ServerLevel level, net.minecraft.world.phys.Vec3 center,
                                  int radius, int percent) {
        var box = new net.minecraft.world.phys.AABB(center, center).inflate(radius);
        int n = 0;
        for (var golem : level.getEntitiesOfClass(com.golemmancy.entity.BaseGolem.class, box)) {
            golem.setWind(golem.getMaxWind() * percent / 100);
            n++;
        }
        return n;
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
        switch (p.action()) {
            case "open" -> reply(player, "", true);
            case "values" -> openValues(player, "");
            case "save" -> DevRecipes.save(player.server, p.id(), p.json(), msg -> {
                Golemmancy.LOGGER.info("{} salvou a receita {}: {}", player.getGameProfile().getName(), p.id(), msg.getString());
                reply(player, msg.getString(), false);
            });
            case "disable" -> DevRecipes.disable(player.server, p.id(), msg -> reply(player, msg.getString(), false));
            case "restore" -> DevRecipes.restore(player.server, p.id(), msg -> reply(player, msg.getString(), false));
            default -> { }
        }
    }

    /** Ações da página "Progressão". */
    public static void handleData(ServerPlayer player, com.golemmancy.network.DevDataPayload p) {
        if (!allowed(player)) return;
        Consumer<Component> done = msg -> {
            Golemmancy.LOGGER.info("{} mexeu em {} {}: {}", player.getGameProfile().getName(), p.tab(), p.id(), msg.getString());
            dataReply(player, msg.getString(), false);
        };
        switch (p.action()) {
            case "open" -> dataReply(player, "", true);
            case "save" -> DevData.save(player.server, p.tab(), p.id(), p.json(), done);
            case "restore" -> DevData.restore(player.server, p.tab(), p.id(), done);
            default -> { }
        }
    }

    private static void dataReply(ServerPlayer player, String message, boolean open) {
        PacketDistributor.sendToPlayer(player, new com.golemmancy.network.DevDataPayload.Reply(
                DevData.entries(player.server), message, open));
    }

    private static void reply(ServerPlayer player, String message, boolean open) {
        PacketDistributor.sendToPlayer(player, new DevRecipePayload.Reply(DevRecipes.recipes(player.server), message, open));
    }

    public static DevValuesSyncPayload loginSync() {
        return DevValues.syncPayload();
    }
}
