package com.golemmancy.entity;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModDataComponents;
import com.golemmancy.registry.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Base de todos os golems do Golemmancy.
 * Guarda o que todo golem tem em comum: a rota de transporte (coleta → entrega) e o item que ele está carregando.
 */
public abstract class BaseGolem extends PathfinderMob {
    /** Item carregado. É sincronizado com o cliente para aparecer nos braços do golem. */
    private static final EntityDataAccessor<ItemStack> DATA_CARRIED =
            SynchedEntityData.defineId(BaseGolem.class, EntityDataSerializers.ITEM_STACK);

    /** Distância (em blocos) do centro do baú em que o golem já consegue mexer nele. */
    private static final double REACH = 2.0;

    @Nullable private BlockPos pickupPos;
    @Nullable private BlockPos dropoffPos;

    protected BaseGolem(EntityType<? extends BaseGolem> type, Level level) {
        super(type, level);
    }

    /** Quantos itens o golem leva por viagem. */
    public abstract int getCarryCapacity();

    // ---------------------------------------------------------------- carga

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CARRIED, ItemStack.EMPTY);
    }

    public ItemStack getCarried() {
        return this.entityData.get(DATA_CARRIED);
    }

    public void setCarried(ItemStack stack) {
        this.entityData.set(DATA_CARRIED, stack.copy());
    }

    public boolean isCarrying() {
        return !getCarried().isEmpty();
    }

    // ---------------------------------------------------------------- rota

    @Nullable
    public BlockPos getPickupPos() {
        return pickupPos;
    }

    public void setPickupPos(@Nullable BlockPos pos) {
        this.pickupPos = pos;
    }

    @Nullable
    public BlockPos getDropoffPos() {
        return dropoffPos;
    }

    public void setDropoffPos(@Nullable BlockPos pos) {
        this.dropoffPos = pos;
    }

    public boolean hasRoute() {
        return pickupPos != null && dropoffPos != null;
    }

    public boolean isNear(BlockPos pos) {
        return position().closerThan(Vec3.atCenterOf(pos), REACH);
    }

    // ---------------------------------------------------------------- interação

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);

        // Batuta de Comando: seleciona este golem para receber ordens.
        if (held.is(ModItems.COMMAND_BATON.get())) {
            if (!level().isClientSide) {
                held.set(ModDataComponents.SELECTED_GOLEM.get(), getUUID());
                player.displayClientMessage(Component.translatable("golemmancy.message.golem_selected", getDisplayName()), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        // Mão vazia: mostra o que o golem está fazendo.
        if (held.isEmpty()) {
            if (!level().isClientSide) {
                player.displayClientMessage(Component.translatable("golemmancy.message.status",
                        isCarrying() ? describe(getCarried()) : Component.translatable("golemmancy.message.nothing"),
                        describe(pickupPos),
                        describe(dropoffPos)), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        return super.mobInteract(player, hand);
    }

    private static Component describe(ItemStack stack) {
        return Component.literal(stack.getCount() + "x ").append(stack.getHoverName());
    }

    private static Component describe(@Nullable BlockPos pos) {
        return pos == null ? Component.translatable("golemmancy.message.unset") : Component.literal(pos.toShortString());
    }

    // ---------------------------------------------------------------- comportamento geral

    @Override
    public void aiStep() {
        // Mobs comuns não atualizam a animação de "usar a mão"; os golems precisam dela.
        updateSwingTime();
        super.aiStep();
    }

    /** Golems nunca somem sozinhos quando o jogador se afasta. */
    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);
        if (isCarrying()) {
            spawnAtLocation(getCarried());
            setCarried(ItemStack.EMPTY);
        }
    }

    // ---------------------------------------------------------------- salvar e carregar

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (pickupPos != null) tag.putLong("PickupPos", pickupPos.asLong());
        if (dropoffPos != null) tag.putLong("DropoffPos", dropoffPos.asLong());
        if (isCarrying()) tag.put("Carried", getCarried().save(registryAccess()));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        pickupPos = tag.contains("PickupPos") ? BlockPos.of(tag.getLong("PickupPos")) : null;
        dropoffPos = tag.contains("DropoffPos") ? BlockPos.of(tag.getLong("DropoffPos")) : null;
        setCarried(tag.contains("Carried") ? ItemStack.parseOptional(registryAccess(), tag.getCompound("Carried")) : ItemStack.EMPTY);
    }
}
