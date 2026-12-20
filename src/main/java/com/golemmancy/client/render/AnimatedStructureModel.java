package com.golemmancy.client.render;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.golemmancy.Golemmancy;
import com.golemmancy.structure.AnimatedModel;
import com.golemmancy.structure.StationControllerBlockEntity;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

/**
 * Modelo GeckoLib dinâmico para qualquer estrutura multibloco com {@code "animated_model"}.
 *
 * <p>Os caminhos para {@code <mod>:<nome>} são cacheados por identificador para não alocar
 * {@link ResourceLocation} a cada quadro:
 * <ul>
 *   <li>{@code assets/<mod>/geo/block/<nome>.geo.json}</li>
 *   <li>{@code assets/<mod>/animations/block/<nome>.animation.json}</li>
 *   <li>{@code assets/<mod>/textures/block/<nome>.png}</li>
 * </ul>
 */
public class AnimatedStructureModel extends GeoModel<StationControllerBlockEntity> {
    private static final ResourceLocation FALLBACK_ID =
            ResourceLocation.fromNamespaceAndPath(Golemmancy.MODID, "great_furnace");

    private record AssetPaths(ResourceLocation geo, ResourceLocation texture, ResourceLocation animation) {}

    private static final Map<ResourceLocation, AssetPaths> PATH_CACHE = new ConcurrentHashMap<>();

    private static AssetPaths pathsFor(StationControllerBlockEntity animatable) {
        AnimatedModel anim = animatable.getAnimatedModel();
        ResourceLocation id = anim != null ? anim.model() : FALLBACK_ID;
        return PATH_CACHE.computeIfAbsent(id, key -> new AssetPaths(
                ResourceLocation.fromNamespaceAndPath(key.getNamespace(), "geo/block/" + key.getPath() + ".geo.json"),
                ResourceLocation.fromNamespaceAndPath(key.getNamespace(), "textures/block/" + key.getPath() + ".png"),
                ResourceLocation.fromNamespaceAndPath(key.getNamespace(), "animations/block/" + key.getPath() + ".animation.json")));
    }

    @Override
    public ResourceLocation getModelResource(StationControllerBlockEntity animatable) {
        return pathsFor(animatable).geo();
    }

    @Override
    public ResourceLocation getTextureResource(StationControllerBlockEntity animatable) {
        return pathsFor(animatable).texture();
    }

    @Override
    public ResourceLocation getAnimationResource(StationControllerBlockEntity animatable) {
        return pathsFor(animatable).animation();
    }

    @Override
    public RenderType getRenderType(StationControllerBlockEntity animatable, ResourceLocation texture) {
        return RenderType.entityCutoutNoCull(texture);
    }
}
