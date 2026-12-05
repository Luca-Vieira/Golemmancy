package com.golemmancy.structure;

import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;

/**
 * Onde o controlador vai parar quando o jogador o coloca.
 *
 * <p>Regra: <b>a base de toda estrutura fica no nível do chão.</b> Se o controlador fica numa camada de
 * cima (como no Fornão, que fica no meio), ele sobe sozinho ao ser colocado, para a estrutura ficar
 * apoiada onde o jogador clicou. Assim ninguém precisa pôr um bloco de apoio antes.
 *
 * <p>Exceção: se a estrutura já estiver construída em volta do lugar clicado (o jogador deixou o buraco do
 * controlador), ele fica exatamente ali.
 *
 * <p>Roda dos dois lados: o servidor usa as formas dos arquivos de dados; o cliente usa as que o servidor
 * mandou (para a silhueta e para prever a colocação).
 */
public final class ControllerPlacement {
    private static volatile Map<Block, List<MultiblockDefinition.Entry>> clientShapes = Map.of();

    public static void setClientShapes(Map<Block, List<MultiblockDefinition.Entry>> shapes) {
        clientShapes = shapes;
    }

    /** A forma da estrutura deste controlador (nula se não houver). */
    @Nullable
    public static List<MultiblockDefinition.Entry> shapeFor(Level level, Block controller) {
        if (level.isClientSide) return clientShapes.get(controller);
        MultiblockDefinition definition = MultiblockDefinitions.forController(controller);
        return definition == null ? null : definition.entries();
    }

    /** Quantas camadas a forma tem abaixo do controlador. */
    public static int layersBelow(List<MultiblockDefinition.Entry> shape) {
        int lift = 0;
        for (MultiblockDefinition.Entry entry : shape) lift = Math.max(lift, -entry.offset().getY());
        return lift;
    }

    /** Onde o controlador fica, se o jogador o colocar em {@code clicked}. */
    public static BlockPos controllerPos(Level level, BlockPos clicked, List<MultiblockDefinition.Entry> shape) {
        int lift = layersBelow(shape);
        if (lift == 0) return clicked;
        BlockPos raised = clicked.above(lift);
        // Já tem estrutura construída em volta do lugar clicado? Então o controlador vai ali mesmo.
        if (bestMatches(level, clicked, shape) > bestMatches(level, raised, shape)) return clicked;
        return raised;
    }

    /** Quantos blocos da forma já estão certos, na melhor das 4 rotações. */
    private static int bestMatches(Level level, BlockPos controllerPos, List<MultiblockDefinition.Entry> shape) {
        int best = 0;
        for (Rotation rotation : Rotation.values()) {
            int count = 0;
            for (MultiblockDefinition.Entry entry : shape) {
                if (level.getBlockState(MultiblockDefinition.worldPos(controllerPos, entry.offset(), rotation)).is(entry.block())) count++;
            }
            best = Math.max(best, count);
        }
        return best;
    }

    private ControllerPlacement() {}
}
