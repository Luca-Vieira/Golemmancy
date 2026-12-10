package com.golemmancy.registry;

import com.golemmancy.Golemmancy;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Aba "Golemmancy" do modo criativo. */
public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Golemmancy.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN =
            CREATIVE_TABS.register("main", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.golemmancy"))
                    .withTabsBefore(CreativeModeTabs.SPAWN_EGGS)
                    .icon(() -> ModItems.STRAW_HAT.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.STRAW_HAT.get());
                        output.accept(ModItems.BASKET.get());
                        output.accept(ModItems.ARMOR_PLATE.get());
                        output.accept(ModItems.OVEN_GLOVES.get());
                        output.accept(ModItems.PLANTER.get());
                        output.accept(ModItems.GOLEM_AXE.get());
                        output.accept(ModItems.COMMAND_BATON.get());
                        output.accept(ModItems.STRAW_GOLEM_SPAWN_EGG.get());
                        output.accept(ModItems.WOOD_GOLEM_SPAWN_EGG.get());
                        output.accept(ModItems.GOLEM_PORT.get());
                        output.accept(ModItems.UPGRADE_PORT.get());
                        output.accept(ModItems.GREAT_FURNACE.get());
                        output.accept(ModItems.POWER_GENERATOR.get());
                        output.accept(ModItems.CHARGING_STATION.get());
                        output.accept(ModItems.GEARBOX.get());
                        output.accept(ModItems.SHELF.get());
                        output.accept(ModItems.STORAGE_INTERFACE.get());
                        output.accept(ModItems.CONNECTOR.get());
                        output.accept(ModItems.WOOL_GOLEM_SPAWN_EGG.get());
                    })
                    .build());

    private ModCreativeTabs() {}
}
