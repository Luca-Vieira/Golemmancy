package com.golemmancy.registry;

import com.golemmancy.Golemmancy;
import com.golemmancy.control.ControlChairMenu;
import com.golemmancy.menu.GolemPartsMenu;
import com.golemmancy.menu.PointFilterMenu;
import com.golemmancy.program.GolemProgramMenu;
import com.golemmancy.research.ResearchBenchMenu;
import com.golemmancy.storage.ConnectorMenu;
import com.golemmancy.storage.DeliveryInterfaceMenu;
import com.golemmancy.storage.ShelfMenu;
import com.golemmancy.storage.StorageInterfaceMenu;
import com.golemmancy.structure.aquatic.AquaticFarmMenu;
import com.golemmancy.structure.assembler.GolemAssemblerMenu;
import com.golemmancy.structure.brain.BrainCultivatorMenu;
import com.golemmancy.structure.decanter.DecanterMenu;
import com.golemmancy.structure.electrifier.ElectrifierMenu;
import com.golemmancy.structure.energy.ChargingStationMenu;
import com.golemmancy.structure.energy.PowerGeneratorMenu;
import com.golemmancy.structure.fluid.FluidPumpMenu;
import com.golemmancy.structure.fluid.FluidStockMenu;
import com.golemmancy.structure.furnace.GreatFurnaceMenu;
import com.golemmancy.structure.juicer.JuicerMenu;
import com.golemmancy.structure.miner.MinerMenu;
import com.golemmancy.structure.mobtrap.MobTrapMenu;
import com.golemmancy.structure.mother.MotherAssemblerMenu;
import com.golemmancy.structure.portal.DimensionalPortalMenu;
import com.golemmancy.structure.stock.EnergyStockMenu;
import com.golemmancy.structure.stock.ItemStockMenu;
import com.golemmancy.structure.table.AdvancedTableMenu;
import com.golemmancy.structure.transport.DistantTransportMenu;
import com.golemmancy.structure.upgrade.CrankUpgradeMenu;
import com.golemmancy.structure.upgrade.StructureUpgradeMenu;
import com.golemmancy.structure.wood.WoodProcessorMenu;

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

    /** Editor de receitas da interface de desenvolvedor ({@code /golemmancy dev}). */
    public static final DeferredHolder<MenuType<?>, MenuType<com.golemmancy.dev.DevRecipeMenu>> DEV_RECIPE =
            MENUS.register("dev_recipe", () -> IMenuTypeExtension.create(com.golemmancy.dev.DevRecipeMenu::new));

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

    public static final DeferredHolder<MenuType<?>, MenuType<DeliveryInterfaceMenu>> DELIVERY_INTERFACE =
            MENUS.register("delivery_interface", () -> IMenuTypeExtension.create(DeliveryInterfaceMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<PowerGeneratorMenu>> POWER_GENERATOR =
            MENUS.register("power_generator", () -> IMenuTypeExtension.create(PowerGeneratorMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<ChargingStationMenu>> CHARGING_STATION =
            MENUS.register("charging_station", () -> IMenuTypeExtension.create(ChargingStationMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<AdvancedTableMenu>> ADVANCED_TABLE =
            MENUS.register("advanced_table", () -> IMenuTypeExtension.create(AdvancedTableMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<GolemAssemblerMenu>> GOLEM_ASSEMBLER =
            MENUS.register("golem_assembler", () -> IMenuTypeExtension.create(GolemAssemblerMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<FluidPumpMenu>> FLUID_PUMP =
            MENUS.register("fluid_pump", () -> IMenuTypeExtension.create(FluidPumpMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<FluidStockMenu>> FLUID_STOCK =
            MENUS.register("fluid_stock", () -> IMenuTypeExtension.create(FluidStockMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<ItemStockMenu>> ITEM_STOCK =
            MENUS.register("item_stock", () -> IMenuTypeExtension.create(ItemStockMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<EnergyStockMenu>> ENERGY_STOCK =
            MENUS.register("energy_stock", () -> IMenuTypeExtension.create(EnergyStockMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<StructureUpgradeMenu>> STRUCTURE_UPGRADE =
            MENUS.register("structure_upgrade", () -> IMenuTypeExtension.create(StructureUpgradeMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<CrankUpgradeMenu>> CRANK_UPGRADE =
            MENUS.register("crank_upgrade", () -> IMenuTypeExtension.create(CrankUpgradeMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<MinerMenu>> MINER =
            MENUS.register("miner", () -> IMenuTypeExtension.create(MinerMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<BrainCultivatorMenu>> BRAIN_CULTIVATOR =
            MENUS.register("brain_cultivator", () -> IMenuTypeExtension.create(BrainCultivatorMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<ResearchBenchMenu>> RESEARCH_BENCH =
            MENUS.register("research_bench", () -> IMenuTypeExtension.create(ResearchBenchMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<DimensionalPortalMenu>> DIMENSIONAL_PORTAL =
            MENUS.register("dimensional_portal", () -> IMenuTypeExtension.create(DimensionalPortalMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<MotherAssemblerMenu>> MOTHER_ASSEMBLER =
            MENUS.register("mother_assembler", () -> IMenuTypeExtension.create(MotherAssemblerMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<WoodProcessorMenu>> WOOD_PROCESSOR =
            MENUS.register("wood_processor", () -> IMenuTypeExtension.create(WoodProcessorMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<AquaticFarmMenu>> AQUATIC_FARM =
            MENUS.register("aquatic_farm", () -> IMenuTypeExtension.create(AquaticFarmMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<MobTrapMenu>> MOB_TRAP =
            MENUS.register("mob_trap", () -> IMenuTypeExtension.create(MobTrapMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<ElectrifierMenu>> ELECTRIFIER =
            MENUS.register("electrifier", () -> IMenuTypeExtension.create(ElectrifierMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<JuicerMenu>> JUICER =
            MENUS.register("juicer", () -> IMenuTypeExtension.create(JuicerMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<DecanterMenu>> DECANTER =
            MENUS.register("decanter", () -> IMenuTypeExtension.create(DecanterMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<DistantTransportMenu>> DISTANT_TRANSPORT =
            MENUS.register("distant_transport", () -> IMenuTypeExtension.create(DistantTransportMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<ControlChairMenu>> CONTROL_CHAIR =
            MENUS.register("control_chair", () -> IMenuTypeExtension.create(ControlChairMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<GolemProgramMenu>> GOLEM_PROGRAM =
            MENUS.register("golem_program", () -> IMenuTypeExtension.create(GolemProgramMenu::new));

    private ModMenus() {}
}
