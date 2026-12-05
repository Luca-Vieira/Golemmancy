package com.golemmancy.entity;

import java.util.Optional;

import javax.annotation.Nullable;

import com.golemmancy.debug.GolemTickTimer;
import com.golemmancy.entity.ai.GolemNavigation;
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
import net.minecraft.world.entity.ai.navigation.PathNavigation;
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

    /** Pontos de coleta e entrega. Sincronizados com o cliente para a Batuta destacar os blocos. */
    private static final EntityDataAccessor<Optional<BlockPos>> DATA_PICKUP =
            SynchedEntityData.defineId(BaseGolem.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
    private static final EntityDataAccessor<Optional<BlockPos>> DATA_DROPOFF =
            SynchedEntityData.defineId(BaseGolem.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);

    /** Distância (em blocos) do centro do baú em que o golem já consegue mexer nele. */
    private static final double REACH = 2.0;

    private boolean ordersChanged;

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
        builder.define(DATA_PICKUP, Optional.empty());
        builder.define(DATA_DROPOFF, Optional.empty());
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
        return this.entityData.get(DATA_PICKUP).orElse(null);
    }

    public void setPickupPos(@Nullable BlockPos pos) {
        this.entityData.set(DATA_PICKUP, Optional.ofNullable(pos));
        this.ordersChanged = true;
    }

    @Nullable
    public BlockPos getDropoffPos() {
        return this.entityData.get(DATA_DROPOFF).orElse(null);
    }

    public void setDropoffPos(@Nullable BlockPos pos) {
        this.entityData.set(DATA_DROPOFF, Optional.ofNullable(pos));
        this.ordersChanged = true;
    }

    public boolean hasRoute() {
        return getPickupPos() != null && getDropoffPos() != null;
    }

    /** Ordens mudaram desde a última vez que a IA olhou? (Lê e limpa.) Faz o golem reagir na hora a uma ordem nova. */
    public boolean consumeOrdersChanged() {
        boolean changed = ordersChanged;
        ordersChanged = false;
        return changed;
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
                        describe(getPickupPos()),
                        describe(getDropoffPos())), true);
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
    public void tick() {
        if (!GolemTickTimer.isEnabled() || level().isClientSide) {
            super.tick();
            return;
        }
        long start = System.nanoTime();
        super.tick();
        GolemTickTimer.record(System.nanoTime() - start);
    }

    @Override
    public void aiStep() {
        // Mobs comuns não atualizam a animação de "usar a mão"; os golems precisam dela.
        updateSwingTime();
        super.aiStep();
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new GolemNavigation(this, level);
    }

    @Override
    public GolemNavigation getNavigation() {
        return (GolemNavigation) super.getNavigation();
    }

    /**
     * Modo descanso: um golem parado no chão, sem caminho e sem ser empurrado, não precisa recalcular
     * gravidade e colisões todo tick. Isso é a maior parte do custo de um golem ocioso.
     * A cada 20 ticks a física roda mesmo assim, para ele cair se o chão sumir.
     */
    @Override
    public void travel(Vec3 travelVector) {
        if (isResting()) return;
        super.travel(travelVector);
    }

    /**
     * Golems não empurram ninguém: procurar quem está encostado custa uma busca por tick, e golems
     * aglomerados num baú se empurrariam sem parar. Jogadores e mobs ainda conseguem empurrar os golems.
     */
    @Override
    protected void pushEntities() {
    }

    private boolean isResting() {
        return !level().isClientSide
                && (tickCount + getId()) % 20 != 0
                && onGround()
                && getNavigation().isDone()
                && getDeltaMovement().horizontalDistanceSqr() < 1.0E-6
                && zza == 0 && xxa == 0
                && hurtTime == 0
                && !isInWater() && !isInLava()
                && !isPassenger() && !isVehicle();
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
        if (getPickupPos() != null) tag.putLong("PickupPos", getPickupPos().asLong());
        if (getDropoffPos() != null) tag.putLong("DropoffPos", getDropoffPos().asLong());
        if (isCarrying()) tag.put("Carried", getCarried().save(registryAccess()));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setPickupPos(tag.contains("PickupPos") ? BlockPos.of(tag.getLong("PickupPos")) : null);
        setDropoffPos(tag.contains("DropoffPos") ? BlockPos.of(tag.getLong("DropoffPos")) : null);
        setCarried(tag.contains("Carried") ? ItemStack.parseOptional(registryAccess(), tag.getCompound("Carried")) : ItemStack.EMPTY);
    }
}
