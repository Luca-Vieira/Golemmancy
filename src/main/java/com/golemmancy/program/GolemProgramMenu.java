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
 * Sincroniza o {@link GolemProgram} e o resumo dos pontos atribuídos ao golem (coletas, entregas,
 * waypoints, carregador e estrutura) para facilitar a escolha nos menus suspensos.
 */
public class GolemProgramMenu extends AbstractContainerMenu {
    public static final int PLAYER_INV_X = 77;
    public static final int PLAYER_INV_Y = 170;
    public static final int BUTTON_BACK = 1;

    private final int golemEntityId;
    private final String golemName;
    private final int pickupCount;
    private final int dropoffCount;
    private final int waypointCount;
    private final boolean hasCharger;
    private final boolean hasStation;
    @Nullable private final BaseGolem golem;
    private GolemProgram clientProgram;

    /** Servidor. */
    public GolemProgramMenu(int containerId, Inventory inventory, BaseGolem golem) {
        this(containerId, inventory, golem.getId(), golem.getDisplayName().getString(),
                golem.getPickupPositions().size(), golem.getDropoffPositions().size(),
                golem.getWaypoints().size(), golem.getChargerPos() != null, golem.getStationPos() != null,
                golem, golem.getProgram());
    }

    /** Cliente. */
    public GolemProgramMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, buf.readVarInt(), buf.readUtf(64),
                buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                buf.readBoolean(), buf.readBoolean(), null,
                GolemProgram.load(readTag(buf), inventory.player.registryAccess()));
    }

    private static CompoundTag readTag(RegistryFriendlyByteBuf buf) {
        CompoundTag tag = buf.readNbt();
        return tag != null ? tag : new CompoundTag();
    }

    public static void writeOpenData(RegistryFriendlyByteBuf buf, BaseGolem golem) {
        buf.writeVarInt(golem.getId());
        buf.writeUtf(golem.getDisplayName().getString(), 64);
        buf.writeVarInt(golem.getPickupPositions().size());
        buf.writeVarInt(golem.getDropoffPositions().size());
        buf.writeVarInt(golem.getWaypoints().size());
        buf.writeBoolean(golem.getChargerPos() != null);
        buf.writeBoolean(golem.getStationPos() != null);
        buf.writeNbt(golem.getProgram().save(golem.registryAccess()));
    }

    private GolemProgramMenu(int containerId, Inventory inventory, int golemEntityId, String golemName,
                             int pickupCount, int dropoffCount, int waypointCount,
                             boolean hasCharger, boolean hasStation,
                             @Nullable BaseGolem golem, GolemProgram program) {
        super(ModMenus.GOLEM_PROGRAM.get(), containerId);
        this.golemEntityId = golemEntityId;
        this.golemName = golemName;
        this.pickupCount = pickupCount;
        this.dropoffCount = dropoffCount;
        this.waypointCount = waypointCount;
        this.hasCharger = hasCharger;
        this.hasStation = hasStation;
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

    public int getPickupCount() {
        return pickupCount;
    }

    public int getDropoffCount() {
        return dropoffCount;
    }

    public int getWaypointCount() {
        return waypointCount;
    }

    public boolean hasCharger() {
        return hasCharger;
    }

    public boolean hasStation() {
        return hasStation;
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
    public boolean clickMenuButton(Player player, int id) {
        if (id == BUTTON_BACK && golem != null && golem.isAlive()) {
            golem.openPartsMenu(player);
            return true;
        }
        return false;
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
