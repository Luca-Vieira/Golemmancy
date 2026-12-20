package com.golemmancy.structure;

import javax.annotation.Nullable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * Parte animada (GeckoLib) de uma estrutura multibloco montada, feita no Blockbench.
 *
 * <p>A estrutura continua usando {@link FormedModel} (ou os blocos normais) para as partes paradas,
 * com custo zero por quadro. Só as peças que se mexem (engrenagens, portas, chamas, manivela) entram
 * aqui e só são desenhadas perto do jogador ({@code maxDistance}).
 *
 * <p>Os três arquivos exportados pelo Blockbench com o nome {@code <mod>:<nome>} ficam em:
 * <ul>
 *   <li>{@code assets/<mod>/geo/block/<nome>.geo.json}</li>
 *   <li>{@code assets/<mod>/animations/block/<nome>.animation.json}</li>
 *   <li>{@code assets/<mod>/textures/block/<nome>.png}</li>
 * </ul>
 *
 * @param model       identificador base, ex.: {@code golemmancy:great_furnace}
 * @param center      onde fica o centro do modelo, em blocos, a partir do canto do controlador (virado para o norte)
 * @param scale       aumento do modelo (1 = tamanho normal)
 * @param maxDistance distância máxima em blocos a partir da câmera para desenhar a animação
 */
public record AnimatedModel(ResourceLocation model, Vec3 center, float scale, int maxDistance) {
    public static final int DEFAULT_MAX_DISTANCE = 48;

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Model", model.toString());
        tag.putDouble("X", center.x);
        tag.putDouble("Y", center.y);
        tag.putDouble("Z", center.z);
        tag.putFloat("Scale", scale);
        tag.putInt("MaxDistance", maxDistance);
        return tag;
    }

    @Nullable
    public static AnimatedModel load(CompoundTag tag) {
        ResourceLocation model = ResourceLocation.tryParse(tag.getString("Model"));
        if (model == null) return null;
        float scale = tag.contains("Scale") ? tag.getFloat("Scale") : 1.0F;
        int maxDistance = tag.contains("MaxDistance") ? Math.max(4, tag.getInt("MaxDistance")) : DEFAULT_MAX_DISTANCE;
        return new AnimatedModel(model, new Vec3(tag.getDouble("X"), tag.getDouble("Y"), tag.getDouble("Z")),
                scale, maxDistance);
    }
}
