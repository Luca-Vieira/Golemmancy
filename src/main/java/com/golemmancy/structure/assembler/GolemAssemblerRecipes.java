package com.golemmancy.structure.assembler;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModItems;

import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Receitas da Montadora de Golems: corpos de golems (mais baratos que despertar à mão) e peças.
 * A lista é montada sob demanda para garantir que todos os itens já estejam registrados.
 */
public final class GolemAssemblerRecipes {
    /** Um ingrediente exigido (aceita um item fixo ou uma etiqueta, ex.: qualquer tronco). */
    public record Requirement(Predicate<ItemStack> test, Supplier<ItemStack> display, int count) {
        public static Requirement of(Supplier<? extends Item> item, int count) {
            return new Requirement(stack -> stack.is(item.get()), () -> new ItemStack(item.get(), count), count);
        }

        public static Requirement of(Item item, int count) {
            return new Requirement(stack -> stack.is(item), () -> new ItemStack(item, count), count);
        }

        public static Requirement tag(TagKey<Item> tag, Item sample, int count) {
            return new Requirement(stack -> stack.is(tag), () -> new ItemStack(sample, count), count);
        }

        public boolean matches(ItemStack stack) {
            return !stack.isEmpty() && test.test(stack);
        }
    }

    /** Uma receita fixa da Montadora (até 4 ingredientes). */
    public record Recipe(String id, Supplier<ItemStack> result, List<Requirement> inputs, int ticks) {}

    private static List<Recipe> recipes;

    private GolemAssemblerRecipes() {}

    public static List<Recipe> all() {
        if (recipes == null) {
            recipes = List.of(
                    // Corpos de golems (mais baratos que 2 blocos + chapéu à mão).
                    new Recipe("straw_golem",
                            () -> new ItemStack(ModItems.ASSEMBLED_STRAW_GOLEM.get()),
                            List.of(Requirement.of(Items.HAY_BLOCK, 1), Requirement.of(Items.WHEAT, 2)),
                            100),
                    new Recipe("wood_golem",
                            () -> new ItemStack(ModItems.ASSEMBLED_WOOD_GOLEM.get()),
                            List.of(Requirement.tag(ItemTags.LOGS, Items.OAK_LOG, 1),
                                    Requirement.tag(ItemTags.PLANKS, Items.OAK_PLANKS, 2),
                                    Requirement.of(Items.WHEAT, 2)),
                            120),
                    new Recipe("wool_golem",
                            () -> new ItemStack(ModItems.ASSEMBLED_WOOL_GOLEM.get()),
                            List.of(Requirement.tag(ItemTags.WOOL, Items.WHITE_WOOL, 1),
                                    Requirement.of(Items.STRING, 2),
                                    Requirement.of(Items.WHEAT, 2)),
                            100),
                    new Recipe("clay_golem",
                            () -> new ItemStack(ModItems.ASSEMBLED_CLAY_GOLEM.get()),
                            List.of(Requirement.tag(ItemTags.TERRACOTTA, Items.TERRACOTTA, 1),
                                    Requirement.of(Items.CLAY_BALL, 2),
                                    Requirement.of(Items.WHEAT, 2)),
                            140),
                    // Peças de golem (automatizadas e mais baratas).
                    new Recipe("straw_hat",
                            () -> new ItemStack(ModItems.STRAW_HAT.get()),
                            List.of(Requirement.of(Items.WHEAT, 3)),
                            60),
                    new Recipe("basket",
                            () -> new ItemStack(ModItems.BASKET.get()),
                            List.of(Requirement.of(Items.STICK, 4)),
                            60),
                    new Recipe("armor_plate",
                            () -> new ItemStack(ModItems.ARMOR_PLATE.get()),
                            List.of(Requirement.of(Items.IRON_INGOT, 4), Requirement.of(Items.LEATHER, 1)),
                            100),
                    new Recipe("oven_gloves",
                            () -> new ItemStack(ModItems.OVEN_GLOVES.get()),
                            List.of(Requirement.of(Items.LEATHER, 2), Requirement.tag(ItemTags.WOOL, Items.WHITE_WOOL, 1)),
                            80),
                    new Recipe("leather_gloves",
                            () -> new ItemStack(ModItems.LEATHER_GLOVES.get()),
                            List.of(Requirement.of(Items.LEATHER, 3), Requirement.of(Items.STRING, 1)),
                            80),
                    new Recipe("nimble_hands",
                            () -> new ItemStack(ModItems.NIMBLE_HANDS.get()),
                            List.of(Requirement.of(Items.LEATHER, 2), Requirement.of(Items.IRON_INGOT, 2), Requirement.of(Items.REDSTONE, 1)),
                            100),
                    new Recipe("planter",
                            () -> new ItemStack(ModItems.PLANTER.get()),
                            List.of(Requirement.of(Items.STONE_HOE, 1), Requirement.of(Items.WHEAT, 1)),
                            80),
                    new Recipe("golem_axe",
                            () -> new ItemStack(ModItems.GOLEM_AXE.get()),
                            List.of(Requirement.of(Items.STONE_AXE, 1), Requirement.tag(ItemTags.LOGS, Items.OAK_LOG, 1)),
                            80),
                    new Recipe("field_charger",
                            () -> new ItemStack(ModItems.FIELD_CHARGER.get()),
                            List.of(Requirement.of(Items.IRON_INGOT, 2), Requirement.of(Items.REDSTONE, 2),
                                    Requirement.of(() -> ModBlocks.GEARBOX.get().asItem(), 1)),
                            100)
            );
        }
        return recipes;
    }

    @Nullable
    public static Recipe byIndex(int index) {
        List<Recipe> list = all();
        return index >= 0 && index < list.size() ? list.get(index) : null;
    }

    public static int indexOf(String id) {
        List<Recipe> list = all();
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id().equals(id)) return i;
        }
        return -1;
    }
}
