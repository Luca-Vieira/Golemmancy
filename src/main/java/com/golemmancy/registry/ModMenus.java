package com.golemmancy.registry;

import com.golemmancy.Golemmancy;
import com.golemmancy.menu.GolemPartsMenu;
import com.golemmancy.menu.PointFilterMenu;
import com.golemmancy.storage.ConnectorMenu;
import com.golemmancy.storage.ShelfMenu;
import com.golemmancy.storage.StorageInterfaceMenu;
import com.golemmancy.structure.energy.ChargingStationMenu;
import com.golemmancy.structure.energy.PowerGeneratorMenu;
import com.golemmancy.structure.furnace.GreatFurnaceMenu;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Telas com inventário do mod. */
public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Golemmancy.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<GolemPartsMenu>> GOLEM_PARTS =
            MENUS.register("golem_parts", () -> IMenuTypeExtension.create(GolemPartsMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<PointFilterMenu>> POINT_FILTER =
            MENUS.register("point_filter", () -> IMenuTypeExtension.create(PointFilterMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<GreatFurnaceMenu>> GREAT_FURNACE =
            MENUS.register("great_furnace", () -> IMenuTypeExtension.create(GreatFurnaceMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<ShelfMenu>> SHELF =
            MENUS.register("shelf", () -> IMenuTypeExtension.create(ShelfMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<StorageInterfaceMenu>> STORAGE_INTERFACE =
            MENUS.register("storage_interface", () -> IMenuTypeExtension.create(StorageInterfaceMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<ConnectorMenu>> CONNECTOR =
            MENUS.register("connector", () -> IMenuTypeExtension.create(ConnectorMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<PowerGeneratorMenu>> POWER_GENERATOR =
            MENUS.register("power_generator", () -> IMenuTypeExtension.create(PowerGeneratorMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<ChargingStationMenu>> CHARGING_STATION =
            MENUS.register("charging_station", () -> IMenuTypeExtension.create(ChargingStationMenu::new));

    private ModMenus() {}
}
