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
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.runtime.IClickableIngredient;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Integração completa com o JEI — com <b>abas separadas por estação, bloco e ferramenta</b>
 * para que cada máquina/sistema tenha sua própria aba limpa ao apertar U/R no JEI.
 */
@JeiPlugin
public class GolemmancyJeiPlugin implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return Golemmancy.id("jei_plugin");
    }

    private static IJeiRuntime runtime;

    /** O JEI em funcionamento (usado pelas fotos automáticas de telas, client/dev/UiShots). */
    public static IJeiRuntime runtime() {
        return runtime;
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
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
                // Abas dedicadas por estação / bloco / conjunto de peças
                new GolemProcessCategory(helper, GolemProcessCategory.TYPE_WOOD,
                        new ItemStack(ModBlocks.WOOD_PROCESSOR.get()),
                        Component.translatable("block.golemmancy.wood_processor")),
                new GolemProcessCategory(helper, GolemProcessCategory.TYPE_JUICER,
                        new ItemStack(ModBlocks.JUICER.get()),
                        Component.translatable("block.golemmancy.juicer")),
                new GolemProcessCategory(helper, GolemProcessCategory.TYPE_DECANTER,
                        new ItemStack(ModBlocks.DECANTER.get()),
                        Component.translatable("block.golemmancy.decanter")),
                new GolemProcessCategory(helper, GolemProcessCategory.TYPE_ELECTRIFIER,
                        new ItemStack(ModBlocks.ELECTRIFIER.get()),
                        Component.translatable("block.golemmancy.electrifier")),
                new GolemProcessCategory(helper, GolemProcessCategory.TYPE_AQUATIC,
                        new ItemStack(ModBlocks.AQUATIC_FARM.get()),
                        Component.translatable("block.golemmancy.aquatic_farm")),
                new GolemProcessCategory(helper, GolemProcessCategory.TYPE_MOBTRAP,
                        new ItemStack(ModBlocks.MOB_TRAP.get()),
                        Component.translatable("block.golemmancy.mob_trap")),
                new GolemProcessCategory(helper, GolemProcessCategory.TYPE_BRAINS,
                        new ItemStack(ModBlocks.BRAIN_CULTIVATOR.get()),
                        Component.translatable("block.golemmancy.brain_cultivator")),
                new GolemProcessCategory(helper, GolemProcessCategory.TYPE_HAMMER,
                        new ItemStack(ModItems.GOLEM_HAMMER.get()),
                        Component.translatable("item.golemmancy.golem_hammer")),
                new GolemProcessCategory(helper, GolemProcessCategory.TYPE_SIEVE,
                        new ItemStack(ModItems.GOLEM_SIEVE.get()),
                        Component.translatable("item.golemmancy.golem_sieve")),
                new GolemProcessCategory(helper, GolemProcessCategory.TYPE_FISHING,
                        new ItemStack(ModItems.FISHING_ROD_PART.get()),
                        Component.translatable("item.golemmancy.fishing_rod_part")),
                new GolemProcessCategory(helper, GolemProcessCategory.TYPE_BUTTERFLY,
                        new ItemStack(ModBlocks.SUGAR_BLOCK.get()),
                        Component.translatable("golemmancy.jei.proc.butterfly.title")),
                new GolemProcessCategory(helper, GolemProcessCategory.TYPE_MOTHER,
                        new ItemStack(ModBlocks.MOTHER_ASSEMBLER.get()),
                        Component.translatable("golemmancy.jei.category.mother_stages"))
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

        registration.addRecipes(GolemProcessCategory.TYPE_WOOD, GolemProcessCategory.woodProcessorRecipes());
        registration.addRecipes(GolemProcessCategory.TYPE_JUICER, GolemProcessCategory.juicerRecipes());
        registration.addRecipes(GolemProcessCategory.TYPE_DECANTER, GolemProcessCategory.decanterRecipes());
        registration.addRecipes(GolemProcessCategory.TYPE_ELECTRIFIER, GolemProcessCategory.electrifierRecipes());
        registration.addRecipes(GolemProcessCategory.TYPE_AQUATIC, GolemProcessCategory.aquaticRecipes());
        registration.addRecipes(GolemProcessCategory.TYPE_MOBTRAP, GolemProcessCategory.mobTrapRecipes());
        registration.addRecipes(GolemProcessCategory.TYPE_HAMMER, GolemProcessCategory.hammerRecipes());
        registration.addRecipes(GolemProcessCategory.TYPE_SIEVE, GolemProcessCategory.sieveRecipes());
        registration.addRecipes(GolemProcessCategory.TYPE_FISHING, GolemProcessCategory.fishingRecipes());
        registration.addRecipes(GolemProcessCategory.TYPE_BUTTERFLY, GolemProcessCategory.butterflyRecipes());
        registration.addRecipes(GolemProcessCategory.TYPE_MOTHER, GolemProcessCategory.motherStageRecipes());
        // Cultivo de cérebros é receita de verdade; a pesquisa e os grupos só de texto viram informação do item.
        List<GolemProcessCategory.Info> brains = GolemProcessCategory.brainsAndResearchRecipes();
        registration.addRecipes(GolemProcessCategory.TYPE_BRAINS, brains.stream()
                .filter(i -> i.station().is(ModBlocks.BRAIN_CULTIVATOR.get().asItem())).toList());
        List<GolemProcessCategory.Info> infoOnly = new java.util.ArrayList<>();
        brains.stream().filter(i -> !i.station().is(ModBlocks.BRAIN_CULTIVATOR.get().asItem())).forEach(infoOnly::add);
        infoOnly.addAll(GolemProcessCategory.combatAndBossRecipes());
        infoOnly.addAll(GolemProcessCategory.worldWorkRecipes());
        infoOnly.addAll(GolemProcessCategory.ranchAndToolsRecipes());
        infoOnly.addAll(GolemProcessCategory.energyAndUpgradesRecipes());
        infoOnly.addAll(GolemProcessCategory.logisticsAndControlRecipes());
        // Junta os textos de cada item (um item pode ter várias entradas) numa página de informação só.
        java.util.Map<net.minecraft.world.item.Item, List<Component>> byItem = new java.util.LinkedHashMap<>();
        for (GolemProcessCategory.Info info : infoOnly) {
            List<Component> lines = byItem.computeIfAbsent(info.station().getItem(), k -> new java.util.ArrayList<>());
            if (!lines.isEmpty()) lines.add(Component.empty());
            lines.addAll(GolemProcessCategory.textOf(info));
        }
        byItem.forEach((item, lines) -> registration.addIngredientInfo(new ItemStack(item),
                mezz.jei.api.constants.VanillaTypes.ITEM_STACK, lines.toArray(Component[]::new)));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        // Estações que usam categorias padrão do jogo
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.GREAT_FURNACE.get()), RecipeTypes.SMELTING);
        registration.addRecipeCatalyst(new ItemStack(ModItems.OVEN_GLOVES.get()), RecipeTypes.SMELTING);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.ADVANCED_TABLE.get()), RecipeTypes.CRAFTING);
        registration.addRecipeCatalyst(new ItemStack(ModItems.LEATHER_GLOVES.get()), RecipeTypes.CRAFTING);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.STORAGE_INTERFACE.get()), RecipeTypes.CRAFTING);

        // Montadora de Golems
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.GOLEM_ASSEMBLER.get()), GolemAssemblyCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.NIMBLE_HANDS.get()), GolemAssemblyCategory.TYPE);

        // Mesa Avançada (Líquido e Energia)
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.ADVANCED_TABLE.get()), AdvancedCraftingCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.FLUID_UPGRADE.get()), AdvancedCraftingCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.ENERGY_UPGRADE.get()), AdvancedCraftingCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.LEATHER_GLOVES.get()), AdvancedCraftingCategory.TYPE);

        // Mineradoras
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.BASIC_MINER.get()), MiningCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.MEDIUM_MINER.get()), MiningCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.ADVANCED_MINER.get()), MiningCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.NETHER_UPGRADE.get()), MiningCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.STONE_PICKAXE_PART.get()), MiningCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.IRON_PICKAXE_PART.get()), MiningCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.DIAMOND_PICKAXE_PART.get()), MiningCategory.TYPE);

        // Estruturas Multibloco (todos os controladores e portos)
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

        // Despertar no mundo
        registration.addRecipeCatalyst(new ItemStack(ModItems.STRAW_HAT.get()), AwakeningCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.AWAKENING_CORE.get()), AwakeningCategory.TYPE);

        // Catalisadores específicos para cada aba separada!
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.WOOD_PROCESSOR.get()), GolemProcessCategory.TYPE_WOOD);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.JUICER.get()), GolemProcessCategory.TYPE_JUICER);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.DECANTER.get()), GolemProcessCategory.TYPE_DECANTER);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.ELECTRIFIER.get()), GolemProcessCategory.TYPE_ELECTRIFIER);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.AQUATIC_FARM.get()), GolemProcessCategory.TYPE_AQUATIC);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.MOB_TRAP.get()), GolemProcessCategory.TYPE_MOBTRAP);

        registration.addRecipeCatalyst(new ItemStack(ModBlocks.BRAIN_CULTIVATOR.get()), GolemProcessCategory.TYPE_BRAINS);
        registration.addRecipeCatalyst(new ItemStack(ModItems.GOLEM_HAMMER.get()), GolemProcessCategory.TYPE_HAMMER);
        registration.addRecipeCatalyst(new ItemStack(ModItems.GOLEM_SIEVE.get()), GolemProcessCategory.TYPE_SIEVE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.FISHING_ROD_PART.get()), GolemProcessCategory.TYPE_FISHING);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.SUGAR_BLOCK.get()), GolemProcessCategory.TYPE_BUTTERFLY);
        registration.addRecipeCatalyst(new ItemStack(ModItems.BUG_NET.get()), GolemProcessCategory.TYPE_BUTTERFLY);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.MOTHER_ASSEMBLER.get()), GolemProcessCategory.TYPE_MOTHER);
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        // A aba de upgrades fica à esquerda das telas de estrutura: o JEI não pode pôr itens por cima dela.
        registration.addGenericGuiContainerHandler(net.minecraft.client.gui.screens.inventory.AbstractContainerScreen.class,
                new IGuiContainerHandler<net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>>() {
                    @Override
                    public java.util.List<net.minecraft.client.renderer.Rect2i> getGuiExtraAreas(
                            net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen) {
                        var area = com.golemmancy.client.screen.UpgradeTab.area(screen);
                        return area == null ? java.util.List.of() : java.util.List.of(area);
                    }
                });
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
