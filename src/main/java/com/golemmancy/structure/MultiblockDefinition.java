package com.golemmancy.structure;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A forma de uma estrutura de vários blocos (multibloco), lida de um arquivo de dados.
 *
 * <p>Todas as posições são guardadas <b>em relação ao controlador</b>, com a estrutura "olhando para o
 * norte" (a frente do controlador virada para o norte). Ao montar, o jogo testa as 4 rotações, então o
 * jogador pode construir virado para qualquer lado.
 *
 * <p>Cada bloco da forma tem um papel:
 * <ul>
 *   <li><b>Controlador:</b> o "cérebro" da estrutura. Abre a tela e faz o trabalho.</li>
 *   <li><b>Porto de golem:</b> por onde os golems entregam e retiram itens.</li>
 *   <li><b>Casca:</b> o resto. Ao montar, vira um bloco de peça que continua com a mesma aparência
 *       (ou fica invisível, se a estrutura tiver um modelo montado próprio).</li>
 * </ul>
 */
public final class MultiblockDefinition {
    /** Um bloco exigido pela forma, na posição relativa ao controlador (estrutura virada para o norte). */
    public record Entry(BlockPos offset, Block block, Role role) {}

    public enum Role { CASING, PORT, ROTATION_PORT, UPGRADE_PORT }

    /**
     * Uma diferença entre o que foi construído e a forma (para avisar o jogador).
     * {@code obstructed} = tem outro bloco no lugar (e não só um espaço vazio).
     */
    public record Mismatch(BlockPos pos, Block expected, Block found, boolean obstructed) {}

    private final ResourceLocation id;
    private final Block controller;
    private final List<Entry> entries;
    @Nullable private final FormedModel formedModel;
    @Nullable private final AnimatedModel animatedModel;
    @Nullable private final Item operatorPart;
    private final com.golemmancy.entity.GolemWorkAnimation operatorAnimation;
    private java.util.Map<String, Integer> settings = java.util.Map.of();

    MultiblockDefinition(ResourceLocation id, Block controller, List<Entry> entries, @Nullable FormedModel formedModel,
                         @Nullable AnimatedModel animatedModel, @Nullable Item operatorPart) {
        this(id, controller, entries, formedModel, animatedModel, operatorPart, com.golemmancy.entity.GolemWorkAnimation.NONE);
    }

    MultiblockDefinition(ResourceLocation id, Block controller, List<Entry> entries, @Nullable FormedModel formedModel,
                         @Nullable AnimatedModel animatedModel, @Nullable Item operatorPart,
                         com.golemmancy.entity.GolemWorkAnimation operatorAnimation) {
        this.operatorAnimation = operatorAnimation;
        this.id = id;
        this.controller = controller;
        this.entries = List.copyOf(entries);
        this.formedModel = formedModel;
        this.animatedModel = animatedModel;
        this.operatorPart = operatorPart;
    }

    public ResourceLocation id() {
        return id;
    }

    public Block controller() {
        return controller;
    }

    public List<Entry> entries() {
        return entries;
    }

    /** A estrutura tem um modelo montado próprio? Se sim, a casca fica invisível quando montada. */
    public boolean hasFormedModel() {
        return formedModel != null;
    }

    /** O modelo montado (nulo = a estrutura continua com a cara dos blocos originais). */
    @Nullable
    public FormedModel formedModel() {
        return formedModel;
    }

    /** A parte animada pela GeckoLib (nulo = estrutura sem peças animadas). */
    @Nullable
    public AnimatedModel animatedModel() {
        return animatedModel;
    }

    void setSettings(java.util.Map<String, Integer> settings) {
        this.settings = java.util.Map.copyOf(settings);
    }

    /**
     * Número de ajuste da estrutura (campo {@code settings} do arquivo da forma): tempo de trabalho, RF e mB
     * gastos pelos bônus... Sem o campo, vale o padrão do código.
     */
    public int setting(String key, int fallback) {
        Integer v = settings.get(key);
        return v == null ? fallback : v;
    }

    public java.util.Map<String, Integer> settings() {
        return settings;
    }

    /** Como o operador se mexe enquanto a estrutura trabalha (campo {@code operator_animation}, D104). */
    public com.golemmancy.entity.GolemWorkAnimation operatorAnimation() {
        return operatorAnimation;
    }

    /** Peça de braço que o golem operador precisa ter (nulo = qualquer golem com cérebro serve). */
    @Nullable
    public Item operatorPart() {
        return operatorPart;
    }

    /** A rotação que leva a frente "norte" da forma para a direção dada. */
    public static Rotation rotationFor(Direction facing) {
        return switch (facing) {
            case EAST -> Rotation.CLOCKWISE_90;
            case SOUTH -> Rotation.CLOCKWISE_180;
            case WEST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    public static BlockPos worldPos(BlockPos controllerPos, BlockPos offset, Rotation rotation) {
        return controllerPos.offset(offset.rotate(rotation));
    }

    /**
     * Procura a rotação em que a forma está completa. Testa primeiro a direção para onde o controlador
     * já está virado. Só roda quando o jogador tenta montar (nunca a cada tick).
     */
    @Nullable
    public Rotation findRotation(Level level, BlockPos controllerPos, Direction preferred) {
        Rotation first = rotationFor(preferred);
        if (firstMismatch(level, controllerPos, first) == null) return first;
        for (Rotation rotation : Rotation.values()) {
            if (rotation != first && firstMismatch(level, controllerPos, rotation) == null) return rotation;
        }
        return null;
    }

    /** A rotação "mais perto de estar certa" (com menos diferenças), preferindo a direção dada. */
    public Rotation closestRotation(Level level, BlockPos controllerPos, Direction preferred) {
        Rotation first = rotationFor(preferred);
        List<Rotation> order = new ArrayList<>(List.of(Rotation.values()));
        order.remove(first);
        order.addFirst(first);
        Rotation best = first;
        int bestCount = Integer.MAX_VALUE;
        for (Rotation rotation : order) {
            int count = 0;
            for (Entry entry : entries) {
                if (!level.getBlockState(worldPos(controllerPos, entry.offset(), rotation)).is(entry.block())) count++;
            }
            if (count < bestCount) {
                bestCount = count;
                best = rotation;
            }
        }
        return best;
    }

    /** Todas as diferenças numa rotação (de baixo para cima). */
    public List<Mismatch> mismatches(Level level, BlockPos controllerPos, Rotation rotation) {
        List<Mismatch> list = new ArrayList<>();
        for (Entry entry : entries) {
            BlockPos pos = worldPos(controllerPos, entry.offset(), rotation);
            BlockState state = level.getBlockState(pos);
            if (!state.is(entry.block())) list.add(new Mismatch(pos, entry.block(), state.getBlock(), !state.canBeReplaced()));
        }
        list.sort(java.util.Comparator.comparingInt(m -> m.pos().getY()));
        return list;
    }

    /** A primeira diferença na rotação mais perto de estar certa. */
    @Nullable
    public Mismatch closestMismatch(Level level, BlockPos controllerPos, Direction preferred) {
        List<Mismatch> list = mismatches(level, controllerPos, closestRotation(level, controllerPos, preferred));
        return list.isEmpty() ? null : list.getFirst();
    }

    @Nullable
    private Mismatch firstMismatch(Level level, BlockPos controllerPos, Rotation rotation) {
        for (Entry entry : entries) {
            BlockPos pos = worldPos(controllerPos, entry.offset(), rotation);
            BlockState state = level.getBlockState(pos);
            if (!state.is(entry.block())) return new Mismatch(pos, entry.block(), state.getBlock(), !state.canBeReplaced());
        }
        return null;
    }

    /** Blocos com inventário ou dados próprios não viram peça (ficariam sem os dados). */
    public static boolean canBecomePart(Block block) {
        return !(block instanceof EntityBlock);
    }
}
