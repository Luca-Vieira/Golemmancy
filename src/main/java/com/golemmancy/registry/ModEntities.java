package com.golemmancy.registry;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.StrawGolem;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Todos os golems (entidades) do mod. */
public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, Golemmancy.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<StrawGolem>> STRAW_GOLEM =
            ENTITY_TYPES.register("straw_golem", () -> EntityType.Builder.of(StrawGolem::new, MobCategory.MISC)
                    .sized(0.6F, 1.3F)
                    .clientTrackingRange(10)
                    .build("straw_golem"));

    private ModEntities() {}
}
