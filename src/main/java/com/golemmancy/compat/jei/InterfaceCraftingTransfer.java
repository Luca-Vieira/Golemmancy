package com.golemmancy.compat.jei;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.annotation.Nullable;

import com.golemmancy.network.StoragePatternPayload;
import com.golemmancy.registry.ModMenus;
import com.golemmancy.storage.ItemKey;
import com.golemmancy.storage.StorageEntry;
import com.golemmancy.storage.StorageInterfaceBlockEntity;
import com.golemmancy.storage.StorageInterfaceMenu;

import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Botão "+" do JEI na Interface: desenha a receita na grade (nada sai do inventário do jogador).
 * Com Shift, já pede um monte do resultado aos golems.
 *
 * <p>Quando um espaço aceita vários itens (ex.: qualquer tábua), escolhe o que a rede tem mais.
 */
public class InterfaceCraftingTransfer implements IRecipeTransferHandler<StorageInterfaceMenu, RecipeHolder<CraftingRecipe>> {
    @Override
    public Class<? extends StorageInterfaceMenu> getContainerClass() {
        return StorageInterfaceMenu.class;
    }

    @Override
    public Optional<MenuType<StorageInterfaceMenu>> getMenuType() {
        return Optional.of(ModMenus.STORAGE_INTERFACE.get());
    }

    @Override
    public RecipeType<RecipeHolder<CraftingRecipe>> getRecipeType() {
        return RecipeTypes.CRAFTING;
    }

    @Nullable
    @Override
    public IRecipeTransferError transferRecipe(StorageInterfaceMenu menu, RecipeHolder<CraftingRecipe> recipe,
                                               IRecipeSlotsView slots, Player player, boolean maxTransfer, boolean doTransfer) {
        // O JEI pergunta a cada quadro se o "+" funciona; só monta a grade quando o jogador clica.
        if (!doTransfer) return null;
        List<IRecipeSlotView> inputs = slots.getSlotViews(RecipeIngredientRole.INPUT);
        Map<ItemKey, Long> network = new HashMap<>();
        for (StorageEntry entry : menu.getEntries()) network.merge(ItemKey.of(entry.item()), entry.count(), Long::sum);

        List<ItemStack> pattern = new ArrayList<>(StorageInterfaceBlockEntity.PATTERN_SLOTS);
        for (int i = 0; i < StorageInterfaceBlockEntity.PATTERN_SLOTS; i++) {
            pattern.add(i < inputs.size() ? choose(inputs.get(i), network) : ItemStack.EMPTY);
        }
        int crafts = 0;
        if (maxTransfer && player.level() != null) {
            ItemStack result = recipe.value().getResultItem(player.level().registryAccess());
            crafts = StorageInterfaceMenu.stackCrafts(result);
        }
        menu.setTab(StorageInterfaceMenu.TAB_CRAFTING);
        PacketDistributor.sendToServer(new StoragePatternPayload(menu.containerId, pattern, crafts));
        return null;
    }

    /** Entre as opções do espaço, a que a rede tem mais; se nenhuma, a que o JEI está mostrando. */
    private static ItemStack choose(IRecipeSlotView slot, Map<ItemKey, Long> network) {
        ItemStack best = ItemStack.EMPTY;
        long bestCount = 0;
        for (ItemStack option : slot.getItemStacks().toList()) {
            if (option.isEmpty()) continue;
            long count = network.getOrDefault(ItemKey.of(option), 0L);
            if (best.isEmpty() || count > bestCount) {
                best = option;
                bestCount = count;
            }
        }
        if (bestCount == 0) best = slot.getDisplayedItemStack().orElse(best);
        return best.isEmpty() ? ItemStack.EMPTY : best.copyWithCount(1);
    }
}
