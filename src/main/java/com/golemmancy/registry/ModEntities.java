package com.golemmancy.registry;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.ClayGolem;
import com.golemmancy.entity.CopperGolem;
import com.golemmancy.entity.FleshBlob;
import com.golemmancy.entity.IronGolem;
import com.golemmancy.entity.MotherGolem;
import com.golemmancy.entity.StoneGolem;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.entity.WoodGolem;
import com.golemmancy.entity.WoolGolem;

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

    /** Golem de madeira: alto e fino, tipo tronco. Fazendas e coleta. */
    public static final DeferredHolder<EntityType<?>, EntityType<WoodGolem>> WOOD_GOLEM =
            ENTITY_TYPES.register("wood_golem", () -> EntityType.Builder.of(WoodGolem::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(10)
                    .build("wood_golem"));

    /** Golem de lã: balão que voa e serve ao armazenamento. */
    public static final DeferredHolder<EntityType<?>, EntityType<WoolGolem>> WOOL_GOLEM =
            ENTITY_TYPES.register("wool_golem", () -> EntityType.Builder.of(WoolGolem::new, MobCategory.MISC)
                    .sized(0.7F, 0.95F)
                    .clientTrackingRange(10)
                    .build("wool_golem"));

    /** Golem de argila: humanoide médio de terracota. Produção e pesquisa. */
    public static final DeferredHolder<EntityType<?>, EntityType<ClayGolem>> CLAY_GOLEM =
            ENTITY_TYPES.register("clay_golem", () -> EntityType.Builder.of(ClayGolem::new, MobCategory.MISC)
                    .sized(0.65F, 1.55F)
                    .clientTrackingRange(10)
                    .build("clay_golem"));

    /** Golem de cobre: compacto, com bobina nas costas. Energia, manutenção e líquidos. */
    public static final DeferredHolder<EntityType<?>, EntityType<CopperGolem>> COPPER_GOLEM =
            ENTITY_TYPES.register("copper_golem", () -> EntityType.Builder.of(CopperGolem::new, MobCategory.MISC)
                    .sized(0.65F, 1.4F)
                    .clientTrackingRange(10)
                    .build("copper_golem"));

    /** Golem de pedra: largo, baixo, pesado e imune ao fogo. Especialista em mineração. */
    public static final DeferredHolder<EntityType<?>, EntityType<StoneGolem>> STONE_GOLEM =
            ENTITY_TYPES.register("stone_golem", () -> EntityType.Builder.of(StoneGolem::new, MobCategory.MISC)
                    .sized(0.8F, 1.3F)
                    .clientTrackingRange(10)
                    .build("stone_golem"));

    /** Golem de ferro: robusto, 3 corações, +50% em estruturas e opera a Montadora. */
    public static final DeferredHolder<EntityType<?>, EntityType<IronGolem>> IRON_GOLEM =
            ENTITY_TYPES.register("iron_golem", () -> EntityType.Builder.of(IronGolem::new, MobCategory.MISC)
                    .sized(0.85F, 1.8F)
                    .clientTrackingRange(10)
                    .build("iron_golem"));

    /** Blob de carne (§8.4): inimigo invocado pelo Portal Dimensional; só golems conseguem feri-lo. */
    public static final DeferredHolder<EntityType<?>, EntityType<FleshBlob>> FLESH_BLOB =
            ENTITY_TYPES.register("flesh_blob", () -> EntityType.Builder.of(FleshBlob::new, MobCategory.MONSTER)
                    .sized(0.9F, 0.9F)
                    .clientTrackingRange(10)
                    .build("flesh_blob"));

    /** A Golem Mãe (§10): chefe final do mod; só golems podem derrotá-la. */
    public static final DeferredHolder<EntityType<?>, EntityType<MotherGolem>> MOTHER_GOLEM =
            ENTITY_TYPES.register("mother_golem", () -> EntityType.Builder.of(MotherGolem::new, MobCategory.MONSTER)
                    .sized(1.8F, 3.2F)
                    .clientTrackingRange(12)
                    .build("mother_golem"));

    private ModEntities() {}
}
