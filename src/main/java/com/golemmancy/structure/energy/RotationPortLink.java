package com.golemmancy.structure.energy;

import com.golemmancy.structure.StationControllerBlockEntity;
import net.minecraft.core.BlockPos;

import javax.annotation.Nullable;

/**
 * O que todo Porto de Rotação faz, com ou sem o Create: lembrar a estrutura a que pertence.
 * Há duas versões do bloco ({@link RotationPortBlockEntity} e, com o Create instalado, a do
 * {@code compat.create}); o resto do mod só fala com esta interface.
 */
public interface RotationPortLink {
    void link(@Nullable BlockPos controllerPos);

    @Nullable
    BlockPos getControllerPos();

    /** Controlador montado dono deste porto, ou {@code null}. */
    @Nullable
    StationControllerBlockEntity getController();
}
