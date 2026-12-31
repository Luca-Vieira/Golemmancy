package com.golemmancy.item;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.BaseGolem;
import com.golemmancy.registry.ModEntities;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Que bloco desperta que golem, e com que item. Tudo vem de etiquetas de blocos (dados, editáveis por datapack):
 * {@code data/golemmancy/tags/block/awakening/<item>/<golem>.json}. Ex.: {@code awakening/straw_hat/straw_golem}
 * diz que o Chapéu de Palha desperta o golem de palha em fardos de feno empilhados.
 */
public final class GolemAwakening {
    private GolemAwakening() {}

    /** Os golems que podem nascer de blocos (os tipos de golem são do código; os blocos, dos dados). */
    public static final List<Supplier<? extends EntityType<? extends BaseGolem>>> GOLEMS = List.of(
            ModEntities.STRAW_GOLEM, ModEntities.WOOD_GOLEM, ModEntities.WOOL_GOLEM, ModEntities.CLAY_GOLEM,
            ModEntities.COPPER_GOLEM, ModEntities.STONE_GOLEM, ModEntities.IRON_GOLEM);

    public static TagKey<Block> tag(Item activator, EntityType<?> golem) {
        String item = BuiltInRegistries.ITEM.getKey(activator).getPath();
        String type = BuiltInRegistries.ENTITY_TYPE.getKey(golem).getPath();
        return TagKey.create(Registries.BLOCK, Golemmancy.id("awakening/" + item + "/" + type));
    }

    /** O golem que {@code activator} desperta neste bloco, ou {@code null}. */
    @Nullable
    public static EntityType<? extends BaseGolem> golemFor(Item activator, BlockState state) {
        for (var g : GOLEMS) {
            if (state.is(tag(activator, g.get()))) return g.get();
        }
        return null;
    }

    /** Algum item do mod desperta um golem neste bloco? Devolve esse item (para avisar qual usar). */
    @Nullable
    public static Item activatorFor(BlockState state, List<Item> activators) {
        for (Item item : activators) {
            if (golemFor(item, state) != null) return item;
        }
        return null;
    }

    /** Blocos de uma etiqueta de despertar (para o JEI). */
    public static List<Block> blocks(Item activator, EntityType<?> golem) {
        List<Block> out = new ArrayList<>();
        BuiltInRegistries.BLOCK.getTagOrEmpty(tag(activator, golem)).forEach(h -> out.add(h.value()));
        return out;
    }
}
