package com.golemmancy.structure;

import javax.annotation.Nullable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * O modelo único que aparece no lugar da estrutura quando ela está montada (feito no Blockbench).
 *
 * <p>Como fazer o modelo: no Blockbench, monte a máquina <b>centrada</b> no bloco do meio do modelo
 * (o ponto 8,8,8) e com a <b>frente virada para o norte</b>. Os modelos do Minecraft só vão de -16 a 32
 * (3 blocos); para máquinas maiores, faça em tamanho reduzido e use {@code scale} (ex.: metade do tamanho
 * e {@code "scale": 2}).
 *
 * @param model  o arquivo do modelo, ex.: {@code golemmancy:block/formed/great_furnace}
 *               (fica em {@code assets/golemmancy/models/block/formed/great_furnace.json})
 * @param center onde fica o centro do modelo, em blocos, a partir do canto do controlador
 *               (estrutura virada para o norte). Por padrão, o centro da caixa que envolve a forma.
 * @param scale  aumento do modelo (1 = tamanho normal)
 */
public record FormedModel(ResourceLocation model, Vec3 center, float scale) {

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Model", model.toString());
        tag.putDouble("X", center.x);
        tag.putDouble("Y", center.y);
        tag.putDouble("Z", center.z);
        tag.putFloat("Scale", scale);
        return tag;
    }

    @Nullable
    public static FormedModel load(CompoundTag tag) {
        ResourceLocation model = ResourceLocation.tryParse(tag.getString("Model"));
        if (model == null) return null;
        float scale = tag.contains("Scale") ? tag.getFloat("Scale") : 1.0F;
        return new FormedModel(model, new Vec3(tag.getDouble("X"), tag.getDouble("Y"), tag.getDouble("Z")), scale);
    }
}
