package com.golemmancy.compat.jei;

import java.util.List;
import java.util.Optional;

import com.golemmancy.Golemmancy;
import com.golemmancy.client.screen.StorageScreen;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModItems;
import com.golemmancy.structure.assembler.GolemAssemblerRecipes;
import com.golemmancy.structure.table.AdvancedCraftingRecipes;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.builder.IClickableIngredientFactory;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.runtime.IClickableIngredient;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Integração completa com o JEI (opcional: só é carregada se o JEI estiver instalado):
 * <ul>
 *   <li>Catalisadores nas abas de Fornalha (Fornão) e Crafting (Mesa Avançada e Interface);</li>
 *   <li>Aba da <b>Montadora de Golems</b> (lê todas as receitas {@code golemmancy:golem_assembly},
 *       inclusive customizadas por datapacks/KubeJS, com botão "+");</li>
 *   <li>Aba de <b>Estruturas Multibloco</b> (lê dinamicamente as formas carregadas, com blocos,
 *       quantidades, operador e peça exigida);</li>
 *   <li>Aba de <b>Despertar Golems</b> e aba de <b>Energia, Conserto e Catalisadores</b>.</li>
 * </ul>
 */
@JeiPlugin
public class GolemmancyJeiPlugin implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return Golemmancy.id("jei_plugin");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper helper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new GolemAssemblyCategory(helper),
                new AdvancedCraftingCategory(helper),
                new MiningCategory(helper),
                new MultiblockCategory(helper),
                new AwakeningCategory(helper),
                new GolemProcessCategory(helper)
        );
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        var level = Minecraft.getInstance().level;
        if (level != null) {
            List<GolemAssemblyCategory.Display> assemblies = GolemAssemblerRecipes.all(level).stream()
                    .map(h -> new GolemAssemblyCategory.Display(h.id(), h.value()))
                    .toList();
            registration.addRecipes(GolemAssemblyCategory.TYPE, assemblies);

            List<AdvancedCraftingCategory.Display> advanced = AdvancedCraftingRecipes.all(level).stream()
                    .map(h -> new AdvancedCraftingCategory.Display(h.id(), h.value()))
                    .toList();
            registration.addRecipes(AdvancedCraftingCategory.TYPE, advanced);

            registration.addRecipes(MiningCategory.TYPE, MiningCategory.collectAll(level));
        }
        registration.addRecipes(MultiblockCategory.TYPE, MultiblockCategory.collectAll());
        registration.addRecipes(AwakeningCategory.TYPE, AwakeningCategory.all());
        registration.addRecipes(GolemProcessCategory.TYPE, GolemProcessCategory.all());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        // Estações do mod que usam categorias padrão do jogo (aceitam receitas customizadas automaticamente).
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.GREAT_FURNACE.get()), RecipeTypes.SMELTING);
        registration.addRecipeCatalyst(new ItemStack(ModItems.OVEN_GLOVES.get()), RecipeTypes.SMELTING);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.ADVANCED_TABLE.get()), RecipeTypes.CRAFTING);
        registration.addRecipeCatalyst(new ItemStack(ModItems.LEATHER_GLOVES.get()), RecipeTypes.CRAFTING);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.STORAGE_INTERFACE.get()), RecipeTypes.CRAFTING);

        // Montadora de Golems.
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.GOLEM_ASSEMBLER.get()), GolemAssemblyCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.NIMBLE_HANDS.get()), GolemAssemblyCategory.TYPE);

        // Mesa Avançada (Líquido e Energia).
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.ADVANCED_TABLE.get()), AdvancedCraftingCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.FLUID_UPGRADE.get()), AdvancedCraftingCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.ENERGY_UPGRADE.get()), AdvancedCraftingCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.LEATHER_GLOVES.get()), AdvancedCraftingCategory.TYPE);

        // Mineradoras (Inicial, Média, Avançada e Upgrade do Nether).
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.BASIC_MINER.get()), MiningCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.MEDIUM_MINER.get()), MiningCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.ADVANCED_MINER.get()), MiningCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.NETHER_UPGRADE.get()), MiningCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.STONE_PICKAXE_PART.get()), MiningCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.IRON_PICKAXE_PART.get()), MiningCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.DIAMOND_PICKAXE_PART.get()), MiningCategory.TYPE);

        // Estruturas Multibloco.
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.GREAT_FURNACE.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.ADVANCED_TABLE.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.GOLEM_ASSEMBLER.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.POWER_GENERATOR.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.CHARGING_STATION.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.CHARGING_STATION_2.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.CHARGING_STATION_4.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.SHELF.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.GOLEM_PORT.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.ROTATION_PORT.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.UPGRADE_PORT.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.JUICE_PUMP.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.WATER_PUMP.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.LAVA_PUMP.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.SMALL_ITEM_STOCK.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.LARGE_ITEM_STOCK.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.SMALL_FLUID_STOCK.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.LARGE_FLUID_STOCK.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.SMALL_ENERGY_STOCK.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.LARGE_ENERGY_STOCK.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.BASIC_MINER.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.MEDIUM_MINER.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.ADVANCED_MINER.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.BRAIN_CULTIVATOR.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.DIMENSIONAL_PORTAL.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.MOTHER_ASSEMBLER.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.WOOD_PROCESSOR.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.AQUATIC_FARM.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.MOB_TRAP.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.ELECTRIFIER.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.JUICER.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.DECANTER.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.DISTANT_TRANSPORT.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.CRANK_UPGRADE.get()), MultiblockCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.NETHER_UPGRADE.get()), MultiblockCategory.TYPE);

        // Despertar no mundo.
        registration.addRecipeCatalyst(new ItemStack(ModItems.STRAW_HAT.get()), AwakeningCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.AWAKENING_CORE.get()), AwakeningCategory.TYPE);

        // Energia, Conserto e Catalisadores.
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.POWER_GENERATOR.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.CHARGING_STATION.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.CHARGING_STATION_2.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.CHARGING_STATION_4.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.ROTATION_PORT.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.GEARBOX.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.FIELD_CHARGER.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.CRANK_UPGRADE.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.COMBUSTION_UPGRADE.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.FLUID_UPGRADE.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.ENERGY_UPGRADE.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.BRAIN_CULTIVATOR.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.RESEARCH_BENCH.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.DIMENSIONAL_PORTAL.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.MOTHER_ASSEMBLER.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.WOOD_PROCESSOR.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.AQUATIC_FARM.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.MOB_TRAP.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.ELECTRIFIER.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.JUICER.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.DECANTER.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.DISTANT_TRANSPORT.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.BLOCK_PLACER.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.BLOCK_BREAKER.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.WATERING_CAN.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.GOLEM_HAMMER.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.GOLEM_SIEVE.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.GOLEM_SHEARS.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.WOODEN_BUCKET_PART.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.FEED_BASKET.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.GOLEM_CLEAVER.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.BUG_NET.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.SUGAR_BLOCK.get()), GolemProcessCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.DELIVERY_INTERFACE.get()), GolemProcessCategory.TYPE);
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        // A lista de itens da Prateleira/Interface é desenhada pela tela: diz ao JEI qual item está sob o mouse.
        registration.addGuiContainerHandler(StorageScreen.class, new IGuiContainerHandler<StorageScreen>() {
            @Override
            public Optional<? extends IClickableIngredient<?>> getClickableIngredientUnderMouse(
                    IClickableIngredientFactory factory, StorageScreen screen, double mouseX, double mouseY) {
                StorageScreen.ShownItem shown = screen.itemUnderMouse(mouseX, mouseY);
                if (shown == null) return Optional.empty();
                return factory.createBuilder(shown.item()).buildWithArea(shown.x(), shown.y(), 16, 16);
            }
        });
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(new InterfaceCraftingTransfer(), RecipeTypes.CRAFTING);
        registration.addRecipeTransferHandler(new AdvancedTableTransfer(), RecipeTypes.CRAFTING);
        registration.addRecipeTransferHandler(new AdvancedTableAdvancedTransfer(), AdvancedCraftingCategory.TYPE);
        registration.addRecipeTransferHandler(new GolemAssemblerTransfer(), GolemAssemblyCategory.TYPE);
    }
}
