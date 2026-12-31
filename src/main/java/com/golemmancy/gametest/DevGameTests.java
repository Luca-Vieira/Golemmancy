package com.golemmancy.gametest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.Map;

import com.golemmancy.Golemmancy;
import com.golemmancy.dev.DevRecipes;
import com.golemmancy.dev.DevValues;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.registry.ModEntities;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Interface de desenvolvedor: os valores mudam o jogo na hora e as receitas criadas passam a existir.
 * Lote próprio: a receita recarrega os dados do mundo, o que não pode acontecer no meio de outros testes.
 */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class DevGameTests {
    private static final String SMALL = "empty_7x4x7";

    /** Carga, vida e corda do golem de palha seguem os valores da interface; voltar ao padrão desfaz. */
    @GameTest(template = SMALL, batch = "dev_tools")
    public static void devValuesChangeGolems(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        Map<String, Double> before = DevValues.overrides();
        try {
            String type = "golem.straw_golem.";
            Map<String, Double> values = new HashMap<>(before);
            values.put(type + "carry", 3.0);
            values.put(type + "health", 20.0);
            values.put(type + "max_wind", 500.0);
            DevValues.setAll(server, values);

            StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(3, 1, 3));
            helper.assertTrue(golem.getCarryCapacity() == 3, "carga = " + golem.getCarryCapacity());
            helper.assertTrue(golem.getMaxHealth() == 20.0F, "vida = " + golem.getMaxHealth());
            helper.assertTrue(golem.getMaxWind() == 500, "corda = " + golem.getMaxWind());

            DevValues.setAll(server, before);
            helper.assertTrue(golem.getCarryCapacity() != 3, "carga não voltou ao padrão");
            helper.assertTrue(golem.getMaxHealth() != 20.0F, "vida não voltou ao padrão");
            Golemmancy.LOGGER.info("[teste] valores do desenvolvedor: carga/vida/corda mudam e voltam");
        } catch (java.io.IOException e) {
            throw new RuntimeException(e);
        }
        helper.succeed();
    }

    /**
     * Editor de receitas: uma receita do mod alterada vale depois do recarregamento, desativada some, restaurada
     * volta à original; uma receita estragada é recusada sem gravar nada; uma nova aparece no jogo.
     */
    @GameTest(template = SMALL, batch = "dev_tools", timeoutTicks = 1200)
    public static void devRecipeEditorChangesDisablesAndRestores(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        ResourceLocation basket = Golemmancy.id("basket");
        ResourceLocation fresh = ResourceLocation.fromNamespaceAndPath(DevRecipes.NAMESPACE, "teste_automatico");
        JsonObject original = DevRecipes.original(server, basket);
        helper.assertTrue(original != null, "receita original do Cesto não encontrada");
        int originalCount = resultCount(server, basket);
        List<String> errors = new ArrayList<>();
        AtomicBoolean done = new AtomicBoolean();

        // Estragada: não grava.
        DevRecipes.save(server, basket.toString(), "{\"type\":\"minecraft:crafting_shaped\",\"pattern\":[\"X\"]}",
                msg -> {
                    if (DevRecipes.state(server).stream().anyMatch(e -> e.id().equals(basket.toString()))) {
                        errors.add("gravou uma receita inválida: " + msg.getString());
                    }
                });

        JsonObject changed = original.deepCopy();
        changed.getAsJsonObject("result").addProperty("count", 7);
        DevRecipes.save(server, basket.toString(), changed.toString(), m1 -> {
            if (resultCount(server, basket) != 7) errors.add("alterada não valeu: " + m1.getString());
            if (!status(server, basket).equals(DevRecipes.CHANGED)) errors.add("situação depois de alterar: " + status(server, basket));
            DevRecipes.disable(server, basket.toString(), m2 -> {
                if (server.getRecipeManager().byKey(basket).isPresent()) errors.add("desativada continua no jogo");
                if (!status(server, basket).equals(DevRecipes.DISABLED)) errors.add("situação depois de desativar: " + status(server, basket));
                DevRecipes.restore(server, basket.toString(), m3 -> {
                    if (resultCount(server, basket) != originalCount) errors.add("restaurada não voltou à original");
                    if (!status(server, basket).isEmpty()) errors.add("arquivo ficou depois de restaurar");
                    JsonObject made = new JsonObject();
                    made.addProperty("type", "minecraft:crafting_shapeless");
                    JsonArray ings = new JsonArray();
                    JsonObject dirt = new JsonObject();
                    dirt.addProperty("item", "minecraft:dirt");
                    ings.add(dirt);
                    made.add("ingredients", ings);
                    JsonObject res = new JsonObject();
                    res.addProperty("id", "minecraft:diamond");
                    made.add("result", res);
                    DevRecipes.save(server, fresh.toString(), made.toString(), m4 -> {
                        if (!server.getRecipeManager().byKey(fresh).isPresent()) errors.add("receita nova não carregou: " + m4.getString());
                        if (!status(server, fresh).equals(DevRecipes.NEW)) errors.add("situação da nova: " + status(server, fresh));
                        DevRecipes.restore(server, fresh.toString(), m5 -> {
                            if (server.getRecipeManager().byKey(fresh).isPresent()) errors.add("receita nova não sumiu ao apagar");
                            done.set(true);
                        });
                    });
                });
            });
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(done.get(), "editor ainda trabalhando");
            helper.assertTrue(errors.isEmpty(), String.join("; ", errors));
            Golemmancy.LOGGER.info("[teste] editor de receitas: alterou, desativou, restaurou, recusou inválida e criou nova");
        });
    }

    /**
     * Processo de estrutura criado pelo editor vale na estrutura: um Eletrificador passa a aceitar ouro e, ao
     * apagar o processo, volta ao que era.
     */
    @GameTest(template = SMALL, batch = "dev_tools_machine", timeoutTicks = 1200)
    public static void devRecipeEditorMachineProcessWorks(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var level = helper.getLevel();
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(DevRecipes.NAMESPACE, "teste_eletrificar_ouro");
        ItemStack gold = new ItemStack(Items.GOLD_INGOT);
        helper.assertTrue(com.golemmancy.structure.electrifier.ElectrifierBlockEntity.findRecipe(level, gold) == null,
                "o ouro já tinha processo no Eletrificador");
        List<String> errors = new ArrayList<>();
        AtomicBoolean done = new AtomicBoolean();
        JsonObject made = new JsonObject();
        made.addProperty("type", "golemmancy:electrifying");
        JsonArray ings = new JsonArray();
        JsonObject ing = new JsonObject();
        ing.addProperty("item", "minecraft:gold_ingot");
        ing.addProperty("count", 2);
        ings.add(ing);
        made.add("ingredients", ings);
        JsonObject res = new JsonObject();
        res.addProperty("id", "minecraft:diamond");
        res.addProperty("count", 3);
        made.add("result", res);
        made.addProperty("energy", 1234);
        DevRecipes.save(server, id.toString(), made.toString(), m1 -> {
            var r = com.golemmancy.structure.electrifier.ElectrifierBlockEntity.findRecipe(level, gold);
            if (r == null) {
                errors.add("processo novo não chegou ao Eletrificador: " + m1.getString());
            } else {
                if (r.energy() != 1234) errors.add("energia errada: " + r.energy());
                if (r.ingredient(0).count() != 2) errors.add("quantidade de entrada errada");
                if (!r.result().is(Items.DIAMOND) || r.result().getCount() != 3) errors.add("resultado errado: " + r.result());
            }
            DevRecipes.restore(server, id.toString(), m2 -> {
                if (com.golemmancy.structure.electrifier.ElectrifierBlockEntity.findRecipe(level, gold) != null) {
                    errors.add("processo apagado continua no Eletrificador");
                }
                done.set(true);
            });
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(done.get(), "editor ainda trabalhando");
            helper.assertTrue(errors.isEmpty(), String.join("; ", errors));
            Golemmancy.LOGGER.info("[teste] editor criou um processo de Eletrificador, a estrutura usou e depois esqueceu");
        });
    }

    /**
     * O editor lê e remonta todas as receitas do mod sem estragar nenhuma: cada uma, depois de passar pelo editor,
     * ainda é aceita pelo leitor de receitas do Minecraft e dá o mesmo resultado.
     */
    @GameTest(template = SMALL, batch = "dev_tools_read")
    public static void devRecipeEditorReadsEveryModRecipe(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var ops = RegistryOps.create(JsonOps.INSTANCE, server.registryAccess());
        int checked = 0;
        int machines = 0;
        List<String> errors = new ArrayList<>();
        for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
            if (!holder.id().getNamespace().equals(Golemmancy.MODID)) continue;
            JsonElement json = Recipe.CODEC.encodeStart(ops, holder.value()).result().orElse(null);
            if (json == null) continue;
            var model = com.golemmancy.client.dev.DevRecipeModel.fromJson(holder.id().toString(), "", json.getAsJsonObject());
            if (model == null) continue;
            JsonObject back = model.toJson();
            if (back == null) {
                errors.add(holder.id() + ": não remontou");
                continue;
            }
            String err = DevRecipes.validate(server, back);
            if (err != null) {
                errors.add(holder.id() + ": " + err);
                continue;
            }
            var decoded = Recipe.CODEC.parse(ops, back).getOrThrow();
            ItemStack a = decoded.getResultItem(server.registryAccess());
            ItemStack b = holder.value().getResultItem(server.registryAccess());
            if (!ItemStack.isSameItemSameComponents(a, b) || a.getCount() != b.getCount()) {
                errors.add(holder.id() + ": resultado mudou");
            }
            // Processos das estruturas: tudo tem de voltar igual (líquidos, chances, pesos, modos).
            if (holder.value() instanceof com.golemmancy.structure.MachineRecipe) {
                JsonElement again = Recipe.CODEC.encodeStart(ops, decoded).result().orElse(null);
                if (!json.equals(again)) errors.add(holder.id() + ": processo mudou (" + again + ")");
                machines++;
            }
            checked++;
        }
        helper.assertTrue(errors.isEmpty(), String.join("; ", errors.subList(0, Math.min(5, errors.size()))));
        helper.assertTrue(checked > 150, "poucas receitas conferidas: " + checked);
        helper.assertTrue(machines >= 70, "poucos processos de estrutura conferidos: " + machines);
        Golemmancy.LOGGER.info("[teste] editor de receitas leu e remontou {} receitas do mod sem erro ({} processos de estrutura)",
                checked, machines);
        helper.succeed();
    }

    private static int resultCount(net.minecraft.server.MinecraftServer server, ResourceLocation id) {
        return server.getRecipeManager().byKey(id)
                .map(h -> h.value().getResultItem(server.registryAccess()).getCount()).orElse(-1);
    }

    private static String status(net.minecraft.server.MinecraftServer server, ResourceLocation id) {
        return DevRecipes.state(server).stream().filter(e -> e.id().equals(id.toString()))
                .map(DevRecipes.Entry::status).findFirst().orElse("");
    }

    /** {@code /golemmancy dev wind}: a corda dos golems por perto vai para a porcentagem pedida. */
    @GameTest(template = "empty_7x4x7")
    public static void devWindCommandSetsNearbyGolems(GameTestHelper helper) {
        var golem = helper.spawn(com.golemmancy.registry.ModEntities.STRAW_GOLEM.get(), 3, 1, 3);
        int n = com.golemmancy.dev.DevAccess.setWindNear(helper.getLevel(),
                helper.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 1, 3.5)), 8, 10);
        helper.assertTrue(n >= 1, "nenhum golem mudou");
        helper.assertTrue(golem.getWind() == golem.getMaxWind() / 10, "corda " + golem.getWind() + " de " + golem.getMaxWind());
        helper.assertTrue(golem.needsRecharge(), "golem com 10% não pede recarga");
        helper.succeed();
    }

    /**
     * Página "Progressão": mudar o Cesto e criar um projeto de pesquisa pelo editor vale depois de recarregar;
     * restaurar volta ao original do mod.
     */
    @GameTest(template = "empty_7x4x7", batch = "dev_tools_data", timeoutTicks = 600)
    public static void devDataEditorChangesProgression(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        List<String> errors = new ArrayList<>();
        AtomicBoolean done = new AtomicBoolean();
        var basket = com.golemmancy.registry.ModItems.BASKET.get();
        helper.assertTrue(basket.getStats().carryBonus() == 8, "Cesto não começou com +8");
        int before = com.golemmancy.research.ResearchNodes.all().size();
        JsonObject parts = new JsonObject();
        parts.addProperty("carry", 20);
        JsonObject node = com.google.gson.JsonParser.parseString(
                "{\"order\":500,\"branch\":\"farming\",\"col\":5,\"row\":1,\"prereqs\":[\"harvest_basics\"],"
                        + "\"samples\":[{\"item\":\"minecraft:wheat\",\"count\":4}],\"work_ticks\":60,"
                        + "\"bonus\":{\"carry\":3}}").getAsJsonObject();
        com.golemmancy.dev.DevData.save(server, "parts", "golemmancy:basket", parts.toString(), m1 -> {
            if (basket.getStats().carryBonus() != 20) errors.add("Cesto não mudou: " + m1.getString());
            com.golemmancy.dev.DevData.save(server, "research", "golemmancy:teste_projeto", node.toString(), m2 -> {
                var n = com.golemmancy.research.ResearchNodes.byId("teste_projeto");
                if (n == null) errors.add("projeto novo não apareceu: " + m2.getString());
                else if (n.bonus().carryBonus() != 3 || n.samples().size() != 1) errors.add("projeto novo errado");
                var entries = com.golemmancy.dev.DevData.entries(server);
                boolean listed = entries.stream().anyMatch(e -> e.id().equals("golemmancy:teste_projeto")
                        && e.status().equals(com.golemmancy.dev.DevData.NEW));
                boolean changed = entries.stream().anyMatch(e -> e.id().equals("golemmancy:basket")
                        && e.status().equals(com.golemmancy.dev.DevData.CHANGED));
                if (!listed || !changed) errors.add("lista do editor sem as mudanças");
                com.golemmancy.dev.DevData.restore(server, "research", "golemmancy:teste_projeto", m3 ->
                        com.golemmancy.dev.DevData.restore(server, "parts", "golemmancy:basket", m4 -> {
                            if (basket.getStats().carryBonus() != 8) errors.add("Cesto não voltou a +8");
                            if (com.golemmancy.research.ResearchNodes.all().size() != before) errors.add("projeto apagado continua");
                            done.set(true);
                        }));
            });
        });
        // Arquivo inválido não é gravado.
        JsonObject bad = new JsonObject();
        bad.addProperty("branch", "nao_existe");
        com.golemmancy.dev.DevData.save(server, "research", "golemmancy:teste_ruim", bad.toString(), m -> {
            if (com.golemmancy.research.ResearchNodes.byId("teste_ruim") != null) errors.add("projeto inválido foi gravado");
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(done.get(), "editor ainda trabalhando");
            helper.assertTrue(errors.isEmpty(), String.join("; ", errors));
        });
    }
}
