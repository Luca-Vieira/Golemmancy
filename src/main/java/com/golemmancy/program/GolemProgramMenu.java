package com.golemmancy.program;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.registry.ModMenus;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Menu da tela de Programação Avançada (§4.7 — Cérebro Avançado).
 * Sincroniza o {@link GolemProgram} inicial na abertura e inclui o inventário do jogador para
 * escolher facilmente peças de braço clicando nos passos {@code EQUIP_ARM}.
 */
public class GolemProgramMenu extends AbstractContainerMenu {
    public static final int PLAYER_INV_X = 38;
    public static final int PLAYER_INV_Y = 140;

    private final int golemEntityId;
    private final String golemName;
    @Nullable private final BaseGolem golem;
    private GolemProgram clientProgram;

    /** Servidor. */
    public GolemProgramMenu(int containerId, Inventory inventory, BaseGolem golem) {
        this(containerId, inventory, golem.getId(), golem.getDisplayName().getString(), golem, golem.getProgram());
    }

    /** Cliente. */
    public GolemProgramMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, buf.readVarInt(), buf.readUtf(64), null,
                GolemProgram.load(readTag(buf), inventory.player.registryAccess()));
    }

    private static CompoundTag readTag(RegistryFriendlyByteBuf buf) {
        CompoundTag tag = buf.readNbt();
        return tag != null ? tag : new CompoundTag();
    }

    public static void writeOpenData(RegistryFriendlyByteBuf buf, BaseGolem golem) {
        buf.writeVarInt(golem.getId());
        buf.writeUtf(golem.getDisplayName().getString(), 64);
        buf.writeNbt(golem.getProgram().save(golem.registryAccess()));
    }

    private GolemProgramMenu(int containerId, Inventory inventory, int golemEntityId, String golemName,
                             @Nullable BaseGolem golem, GolemProgram program) {
        super(ModMenus.GOLEM_PROGRAM.get(), containerId);
        this.golemEntityId = golemEntityId;
        this.golemName = golemName;
        this.golem = golem;
        this.clientProgram = program;

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, PLAYER_INV_X + col * 18, PLAYER_INV_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, PLAYER_INV_X + col * 18, PLAYER_INV_Y + 58));
        }
    }

    public int getGolemEntityId() {
        return golemEntityId;
    }

    public String getGolemName() {
        return golemName;
    }

    @Nullable
    public BaseGolem getGolem() {
        return golem;
    }

    public GolemProgram getProgram() {
        return golem != null ? golem.getProgram() : clientProgram;
    }

    public void setClientProgram(GolemProgram program) {
        this.clientProgram = program;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return golem != null && golem.isAlive() && golem.getBrainTier() >= 2 && player.distanceToSqr(golem) <= 64.0;
    }
}
