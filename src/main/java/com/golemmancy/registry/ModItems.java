package com.golemmancy.registry;

import com.golemmancy.Golemmancy;
import com.golemmancy.item.CommandBatonItem;
import com.golemmancy.item.StrawHatItem;

import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Todos os itens do mod. */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Golemmancy.MODID);

    /** O cérebro mais simples: colocado sobre dois fardos de feno, desperta um golem de palha. */
    public static final DeferredItem<StrawHatItem> STRAW_HAT =
            ITEMS.registerItem("straw_hat", StrawHatItem::new, new Item.Properties().stacksTo(16));

    /** Ferramenta de ordens simples: seleciona golems e marca baús de coleta e entrega. */
    public static final DeferredItem<CommandBatonItem> COMMAND_BATON =
            ITEMS.registerItem("command_baton", CommandBatonItem::new, new Item.Properties().stacksTo(1));

    public static final DeferredItem<DeferredSpawnEggItem> STRAW_GOLEM_SPAWN_EGG =
            ITEMS.register("straw_golem_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.STRAW_GOLEM, 0xE3C26B, 0x9C2B23, new Item.Properties()));

    private ModItems() {}
}
