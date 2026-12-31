package com.golemmancy.gametest;

import java.util.HashMap;
import java.util.Map;

import com.golemmancy.Golemmancy;
import com.golemmancy.dev.DevRecipes;
import com.golemmancy.dev.DevValues;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.registry.ModEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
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

    /** Receita salva pelo editor aparece no jogo depois do recarregamento; abrir devolve a grade; apagar some. */
    @GameTest(template = SMALL, batch = "dev_tools", timeoutTicks = 400)
    public static void devRecipeEditorSavesRecipe(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        SimpleContainer grid = new SimpleContainer(10);
        grid.setItem(0, new ItemStack(Items.DIRT));
        grid.setItem(4, new ItemStack(Items.STICK));
        grid.setItem(9, new ItemStack(Items.DIAMOND, 2));
        String saved = DevRecipes.save(server, grid, "shaped", "Teste Automático!").getString();
        helper.assertTrue(DevRecipes.list().contains("teste_automtico"), "não salvou: " + saved);

        SimpleContainer back = new SimpleContainer(10);
        String type = DevRecipes.load(back, "teste_automtico");
        helper.assertTrue("shaped".equals(type), "tipo ao abrir: " + type);
        helper.assertTrue(back.getItem(0).is(Items.DIRT) && back.getItem(4).is(Items.STICK)
                && back.getItem(9).is(Items.DIAMOND) && back.getItem(9).getCount() == 2, "grade ao abrir veio diferente");

        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(DevRecipes.NAMESPACE, "teste_automtico");
        helper.succeedWhen(() -> {
            helper.assertTrue(server.getRecipeManager().byKey(id).isPresent(), "receita ainda não carregou");
            DevRecipes.delete(server, "teste_automtico");
            helper.assertFalse(DevRecipes.list().contains("teste_automtico"), "não apagou");
            Golemmancy.LOGGER.info("[teste] editor de receitas: salvou, abriu, carregou no jogo e apagou");
        });
    }
}
