package com.golemmancy.storage;

import java.util.List;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/**
 * Uma linha da fila da interface.
 *
 * @param kind    o tipo (veja as constantes)
 * @param item    o item (no crafting, o resultado)
 * @param waiting quanto ainda espera um golem (no crafting, quantas vezes falta craftar)
 * @param moving  quanto já está com golems a caminho
 * @param golems  quantos golems estão neste serviço
 */
public record QueueEntry(int kind, ItemStack item, int waiting, int moving, int golems) {
    /** Pedido do jogador: vai para a saída. */
    public static final int FETCH = 0;
    /** Ingrediente de um crafting. */
    public static final int INGREDIENT = 1;
    /** Itens da entrada sendo guardados. */
    public static final int DEPOSIT = 2;
    /** O crafting em andamento. */
    public static final int CRAFT = 3;

    public static final StreamCodec<RegistryFriendlyByteBuf, QueueEntry> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, QueueEntry::kind,
            ItemStack.OPTIONAL_STREAM_CODEC, QueueEntry::item,
            ByteBufCodecs.VAR_INT, QueueEntry::waiting,
            ByteBufCodecs.VAR_INT, QueueEntry::moving,
            ByteBufCodecs.VAR_INT, QueueEntry::golems,
            QueueEntry::new);

    /** Pode ser cancelado pela fila? (Guardar não: basta tirar da entrada.) */
    public boolean cancellable() {
        return kind != DEPOSIT;
    }

    /** Duas filas iguais? (ItemStack não tem comparação de conteúdo própria.) */
    public static boolean same(List<QueueEntry> a, List<QueueEntry> b) {
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) {
            QueueEntry x = a.get(i);
            QueueEntry y = b.get(i);
            if (x.kind != y.kind || x.waiting != y.waiting || x.moving != y.moving || x.golems != y.golems
                    || !ItemStack.isSameItemSameComponents(x.item, y.item)) return false;
        }
        return true;
    }
}
