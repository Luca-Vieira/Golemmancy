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
                        output.accept(ModItems.SIMPLE_BRAIN.get());
                        output.accept(ModItems.ADVANCED_BRAIN.get());
                        output.accept(ModItems.QUILL_AND_INK.get());
                        output.accept(ModItems.RESEARCH_BOOK.get());
                        output.accept(ModItems.AWAKENING_CORE.get());
                        output.accept(ModItems.BASKET.get());
                        output.accept(ModItems.ARMOR_PLATE.get());
                        output.accept(ModItems.COPPER_BATTERY.get());
                        output.accept(ModItems.ADVANCED_BATTERY.get());
                        output.accept(ModItems.INTERNAL_TANK.get());
                        output.accept(ModItems.EFFICIENCY_CORE.get());
                        output.accept(ModItems.COMBUSTION_ENGINE.get());
                        output.accept(ModItems.VACUUM_CORE.get());
                        output.accept(ModItems.BARREL_CORE.get());
                        output.accept(ModItems.GOLEM_SHIELD.get());
                        output.accept(ModItems.FROST_NOVA_CORE.get());
                        output.accept(ModItems.WHEEL_LEGS.get());
                        output.accept(ModItems.PISTON_LEGS.get());
                        output.accept(ModItems.FLOAT_LEGS.get());
                        output.accept(ModItems.OVEN_GLOVES.get());
                        output.accept(ModItems.LEATHER_GLOVES.get());
                        output.accept(ModItems.NIMBLE_HANDS.get());
                        output.accept(ModItems.PLANTER.get());
                        output.accept(ModItems.GOLEM_AXE.get());
                        output.accept(ModItems.FIELD_CHARGER.get());
                        output.accept(ModItems.WRENCH.get());
                        output.accept(ModItems.FLUID_TANK_PART.get());
                        output.accept(ModItems.STONE_PICKAXE_PART.get());
                        output.accept(ModItems.IRON_PICKAXE_PART.get());
                        output.accept(ModItems.DIAMOND_PICKAXE_PART.get());
                        output.accept(ModItems.GOLEM_SWORD.get());
                        output.accept(ModItems.GOLEM_SPEAR.get());
                        output.accept(ModItems.GOLEM_CROSSBOW.get());
                        output.accept(ModItems.GOLEM_FLAMETHROWER.get());
                        output.accept(ModItems.BLOCK_PLACER.get());
                        output.accept(ModItems.ADVANCED_BLOCK_PLACER.get());
                        output.accept(ModItems.BLOCK_BREAKER.get());
                        output.accept(ModItems.WATERING_CAN.get());
                        output.accept(ModItems.GOLEM_HAMMER.get());
                        output.accept(ModItems.GOLEM_SIEVE.get());
                        output.accept(ModItems.GOLEM_SHOVEL.get());
                        output.accept(ModItems.FISHING_ROD_PART.get());
                        output.accept(ModItems.GOLEM_SHEARS.get());
                        output.accept(ModItems.WOODEN_BUCKET_PART.get());
                        output.accept(ModItems.IRON_BUCKET_PART.get());
                        output.accept(ModItems.FEED_BASKET.get());
                        output.accept(ModItems.GOLEM_CLEAVER.get());
                        output.accept(ModItems.BUG_NET.get());
                        output.accept(ModItems.GOLDEN_BUTTERFLY.get());
                        output.accept(ModItems.AZURE_BUTTERFLY.get());
                        output.accept(ModItems.CRIMSON_BUTTERFLY.get());
                        output.accept(ModItems.EMERALD_BUTTERFLY.get());
                        output.accept(ModItems.BLOB_ESSENCE.get());
                        output.accept(ModItems.BLOB_CORE.get());
                        output.accept(ModItems.ELECTRIFIED_INGOT.get());
                        output.accept(ModItems.SEED_OIL.get());
                        output.accept(ModItems.LOVE_FOR_CHILDREN.get());
                        output.accept(ModItems.COMMAND_BATON.get());
                        output.accept(ModItems.RECALL_WAND.get());
                        output.accept(ModItems.CONFIG_CARD.get());
                        output.accept(ModItems.CHUNK_DETECTOR.get());
                        output.accept(ModItems.JUICE_BUCKET.get());
                        output.accept(ModItems.STRAW_GOLEM_SPAWN_EGG.get());
                        output.accept(ModItems.WOOD_GOLEM_SPAWN_EGG.get());
                        output.accept(ModItems.WOOL_GOLEM_SPAWN_EGG.get());
                        output.accept(ModItems.CLAY_GOLEM_SPAWN_EGG.get());
                        output.accept(ModItems.COPPER_GOLEM_SPAWN_EGG.get());
                        output.accept(ModItems.STONE_GOLEM_SPAWN_EGG.get());
                        output.accept(ModItems.IRON_GOLEM_SPAWN_EGG.get());
                        output.accept(ModItems.FLESH_BLOB_SPAWN_EGG.get());
                        output.accept(ModItems.MOTHER_GOLEM_SPAWN_EGG.get());
                        output.accept(ModItems.ASSEMBLED_STRAW_GOLEM.get());
                        output.accept(ModItems.ASSEMBLED_WOOD_GOLEM.get());
                        output.accept(ModItems.ASSEMBLED_WOOL_GOLEM.get());
                        output.accept(ModItems.ASSEMBLED_CLAY_GOLEM.get());
                        output.accept(ModItems.ASSEMBLED_COPPER_GOLEM.get());
                        output.accept(ModItems.ASSEMBLED_STONE_GOLEM.get());
                        output.accept(ModItems.ASSEMBLED_IRON_GOLEM.get());
                        output.accept(ModItems.GOLEM_PORT.get());
                        output.accept(ModItems.ROTATION_PORT.get());
                        output.accept(ModItems.UPGRADE_PORT.get());
                        output.accept(ModItems.GREAT_FURNACE.get());
                        output.accept(ModItems.ADVANCED_TABLE.get());
                        output.accept(ModItems.GOLEM_ASSEMBLER.get());
                        output.accept(ModItems.POWER_GENERATOR.get());
                        output.accept(ModItems.CHARGING_STATION.get());
                        output.accept(ModItems.CHARGING_STATION_2.get());
                        output.accept(ModItems.CHARGING_STATION_4.get());
                        output.accept(ModItems.GEARBOX.get());
                        output.accept(ModItems.SHELF.get());
                        output.accept(ModItems.STORAGE_INTERFACE.get());
                        output.accept(ModItems.CONNECTOR.get());
                        output.accept(ModItems.DELIVERY_INTERFACE.get());
                        output.accept(ModItems.SUGAR_BLOCK.get());
                        output.accept(ModItems.CONTROL_CHAIR.get());
                        output.accept(ModItems.JUICE_PUMP.get());
                        output.accept(ModItems.WATER_PUMP.get());
                        output.accept(ModItems.LAVA_PUMP.get());
                        output.accept(ModItems.SMALL_ITEM_STOCK.get());
                        output.accept(ModItems.LARGE_ITEM_STOCK.get());
                        output.accept(ModItems.SMALL_FLUID_STOCK.get());
                        output.accept(ModItems.LARGE_FLUID_STOCK.get());
                        output.accept(ModItems.SMALL_ENERGY_STOCK.get());
                        output.accept(ModItems.LARGE_ENERGY_STOCK.get());
                        output.accept(ModItems.BASIC_MINER.get());
                        output.accept(ModItems.MEDIUM_MINER.get());
                        output.accept(ModItems.ADVANCED_MINER.get());
                        output.accept(ModItems.BRAIN_CULTIVATOR.get());
                        output.accept(ModItems.RESEARCH_BENCH.get());
                        output.accept(ModItems.DIMENSIONAL_PORTAL.get());
                        output.accept(ModItems.MOTHER_ASSEMBLER.get());
                        output.accept(ModItems.WOOD_PROCESSOR.get());
                        output.accept(ModItems.AQUATIC_FARM.get());
                        output.accept(ModItems.MOB_TRAP.get());
                        output.accept(ModItems.ELECTRIFIER.get());
                        output.accept(ModItems.JUICER.get());
                        output.accept(ModItems.DECANTER.get());
                        output.accept(ModItems.DISTANT_TRANSPORT.get());
                        output.accept(ModItems.CRANK_UPGRADE.get());
                        output.accept(ModItems.NETHER_UPGRADE.get());
                        output.accept(ModItems.COMBUSTION_UPGRADE.get());
                        output.accept(ModItems.ENERGY_UPGRADE.get());
                        output.accept(ModItems.FLUID_UPGRADE.get());
                    })
                    .build());

    private ModCreativeTabs() {}
}
