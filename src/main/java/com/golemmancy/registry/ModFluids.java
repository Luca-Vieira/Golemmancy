package com.golemmancy.registry;

import com.golemmancy.Golemmancy;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Fluidos do mod (começando pelo Suco, recurso-chave das linhas de líquidos e buffs). */
public final class ModFluids {
    public static final DeferredRegister<FluidType> FLUID_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, Golemmancy.MODID);
    public static final DeferredRegister<Fluid> FLUIDS =
            DeferredRegister.create(Registries.FLUID, Golemmancy.MODID);

    public static final DeferredHolder<FluidType, FluidType> JUICE_TYPE = FLUID_TYPES.register("juice",
            () -> new FluidType(FluidType.Properties.create()
                    .descriptionId("fluid_type.golemmancy.juice")
                    .density(1100)
                    .viscosity(1200)
                    .lightLevel(4)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));

    public static final DeferredHolder<Fluid, FlowingFluid> JUICE =
            FLUIDS.register("juice", () -> new BaseFlowingFluid.Source(juiceProperties()));

    public static final DeferredHolder<Fluid, FlowingFluid> FLOWING_JUICE =
            FLUIDS.register("flowing_juice", () -> new BaseFlowingFluid.Flowing(juiceProperties()));

    private static BaseFlowingFluid.Properties juiceProperties() {
        return new BaseFlowingFluid.Properties(JUICE_TYPE, JUICE, FLOWING_JUICE)
                .slopeFindDistance(3)
                .levelDecreasePerBlock(2)
                .block(ModBlocks.JUICE)
                .bucket(ModItems.JUICE_BUCKET);
    }

    private ModFluids() {}
}
