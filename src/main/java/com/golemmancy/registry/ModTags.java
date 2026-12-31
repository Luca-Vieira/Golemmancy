package com.golemmancy.registry;

import com.golemmancy.Golemmancy;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

/** Etiquetas do mod usadas por regras que antes ficavam no código. */
public final class ModTags {
    private ModTags() {}

    /** Golems que podem operar uma estrutura: {@code data/golemmancy/tags/entity_type/operates/<estrutura>.json}. */
    /** Itens que alimentam o Portal Dimensional. */
    public static final TagKey<net.minecraft.world.item.Item> PORTAL_CATALYSTS =
            TagKey.create(Registries.ITEM, Golemmancy.id("portal_catalysts"));

    public static TagKey<EntityType<?>> operates(String structure) {
        return TagKey.create(Registries.ENTITY_TYPE, Golemmancy.id("operates/" + structure));
    }
}
