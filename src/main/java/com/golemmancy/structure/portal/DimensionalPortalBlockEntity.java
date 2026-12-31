package com.golemmancy.structure.portal;

import java.util.List;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.entity.FleshBlob;
import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModFluids;
import com.golemmancy.structure.StationControllerBlock;
import com.golemmancy.structure.StationControllerBlockEntity;
import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.upgrade.StructureUpgradeBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Portal Dimensional (§8.4): recebe catalisador orgânico (e opcionalmente Suco e/ou RF via Upgrades)
 * e invoca <b>Blobs de Carne</b> (níveis 1, 2 ou 3) na arena à frente para os golems lutadores abaterem.
 *
 * <ul>
 *   <li><b>Nível 1 (Menor):</b> 1 catalisador (Carne Podre, Osso, Olho de Aranha ou Pedra do Nether).</li>
 *   <li><b>Nível 2 (Voraz):</b> 1 catalisador + 250 mB de Suco OU 1.000 RF.</li>
 *   <li><b>Nível 3 (Abissal):</b> 1 catalisador + 500 mB de Suco + 2.000 RF (garante Núcleo de Blob!).</li>
 *   <li><b>Anti-lag (§8.4):</b> exige golem lutador atribuído, arena limpa à frente e no máximo
 *       {@link #MAX_ACTIVE_BLOBS} blobs vivos simultaneamente.</li>
 * </ul>
 */
public class DimensionalPortalBlockEntity extends StationControllerBlockEntity implements MenuProvider {
    public static final int INPUT_SLOT = 0;
    public static final int SIZE = 1;

    public static final int MAX_ACTIVE_BLOBS = 4;
    public static final int ARENA_RADIUS = 4;
    public static final int BASE_SUMMON_TICKS = 100;
    public static final int TIER2_JUICE_MB = 250;
    public static final int TIER2_RF = 1000;
    public static final int TIER3_JUICE_MB = 500;
    public static final int TIER3_RF = 2000;

    public static final int DATA_PROGRESS = 0;
    public static final int DATA_TOTAL = 1;
    public static final int DATA_STATUS = 2;
    public static final int DATA_TIER = 3;
    public static final int DATA_ACTIVE_BLOBS = 4;
    public static final int DATA_KILLS = 5;
    public static final int DATA_UPGRADES = 6;
    public static final int DATA_COUNT = 7;

    private final ItemStackHandler items = new ItemStackHandler(SIZE) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isCatalyst(stack);
        }
    };

    private int targetTier = 1;
    private int progress;
    private int workTotal = BASE_SUMMON_TICKS;
    private int activeBlobs;
    private int totalKills;
    private int arenaCheckCooldown;
    private boolean arenaClear = true;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_PROGRESS -> progress;
                case DATA_TOTAL -> workTotal;
                case DATA_STATUS -> getStatus().ordinal();
                case DATA_TIER -> targetTier;
                case DATA_ACTIVE_BLOBS -> activeBlobs;
                case DATA_KILLS -> totalKills;
                case DATA_UPGRADES -> getUpgradeSummaryMask();
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public DimensionalPortalBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DIMENSIONAL_PORTAL.get(), pos, state);
    }

    /** Itens catalisadores aceitos para alimentar o Portal Dimensional. */
    public static boolean isCatalyst(ItemStack stack) {
        // Etiqueta golemmancy:portal_catalysts (dados).
        return stack.is(com.golemmancy.registry.ModTags.PORTAL_CATALYSTS);
    }

    public ItemStackHandler getItems() {
        return items;
    }

    public ContainerData getData() {
        return data;
    }

    public int getTargetTier() {
        return targetTier;
    }

    public void setTargetTier(int tier) {
        this.targetTier = Math.clamp(tier, 1, 3);
        this.progress = 0;
        setChanged();
    }

    public void cycleTier() {
        setTargetTier(targetTier >= 3 ? 1 : targetTier + 1);
    }

    public int getTotalKills() {
        return totalKills;
    }

    public int getActiveBlobs() {
        return activeBlobs;
    }

    public void onBlobKilled() {
        totalKills++;
        setChanged();
    }

    /** O operador lutador pode percorrer toda a arena sem o portal achar que ele abandonou o posto. */
    @Override
    protected double getOperatorRange() {
        return 16.0;
    }

    /** Exige qualquer golem terrestre equipado com uma arma de combate (§8.4). */
    @Override
    public boolean canOperate(BaseGolem golem) {
        return golem.isFighter();
    }

    /** Centro do chão da arena (6 blocos à frente do controlador, ajustando à altura do chão em torno). */
    public BlockPos getArenaCenter() {
        Direction facing = getBlockState().hasProperty(StationControllerBlock.FACING)
                ? getBlockState().getValue(StationControllerBlock.FACING) : Direction.NORTH;
        BlockPos base = worldPosition.below().relative(facing, 6);
        if (level != null) {
            // Aceita tanto o portal construído sobre o chão (chão 1 abaixo da base) quanto embutido no chão.
            for (int dy = 0; dy >= -2; dy--) {
                BlockPos floor = base.offset(0, dy, 0);
                if (level.isLoaded(floor) && !level.getBlockState(floor).getCollisionShape(level, floor).isEmpty()) {
                    return floor;
                }
            }
        }
        return base.below();
    }

    /** Caixa da arena (9×5×9) onde os Blobs nascem e onde o operador lutador combate. */
    public AABB getArenaBox() {
        BlockPos c = getArenaCenter();
        return new AABB(c.getX() - ARENA_RADIUS, c.getY(), c.getZ() - ARENA_RADIUS,
                c.getX() + ARENA_RADIUS + 1, c.getY() + 5, c.getZ() + ARENA_RADIUS + 1);
    }

    @Override
    protected void onFormed() {
        arenaCheckCooldown = 0;
        refreshArenaState();
    }

    @Override
    protected StationStatus work() {
        if (!(level instanceof ServerLevel server)) return StationStatus.NOT_FORMED;

        if (--arenaCheckCooldown <= 0) {
            arenaCheckCooldown = 20;
            refreshArenaState();
        }
        if (!arenaClear) {
            progress = 0;
            setLit(false);
            return StationStatus.ARENA_BLOCKED;
        }
        if (activeBlobs >= MAX_ACTIVE_BLOBS) {
            setLit(true);
            return StationStatus.ARENA_FULL;
        }
        if (items.getStackInSlot(INPUT_SLOT).isEmpty()) {
            progress = 0;
            setLit(false);
            return StationStatus.NO_INPUT;
        }

        // Checa requisitos de upgrades/recursos do nível escolhido.
        if (targetTier == 2) {
            boolean hasFluidUpg = hasUpgrade(StructureUpgradeBlock.Kind.FLUID);
            boolean hasEnergyUpg = hasUpgrade(StructureUpgradeBlock.Kind.ENERGY);
            if (!hasFluidUpg && !hasEnergyUpg) {
                progress = 0;
                setLit(false);
                return StationStatus.MISSING_UPGRADE;
            }
            boolean juiceOk = hasFluidUpg && hasUpgradeFluid(ModFluids.JUICE.get(), setting("tier2_juice_mb", TIER2_JUICE_MB));
            boolean rfOk = hasEnergyUpg && hasUpgradeEnergy(setting("tier2_rf", TIER2_RF));
            if (!juiceOk && !rfOk) {
                setLit(false);
                return hasFluidUpg ? StationStatus.NO_FLUID : StationStatus.NO_ENERGY;
            }
        } else if (targetTier == 3) {
            if (!hasUpgrade(StructureUpgradeBlock.Kind.FLUID) || !hasUpgrade(StructureUpgradeBlock.Kind.ENERGY)) {
                progress = 0;
                setLit(false);
                return StationStatus.MISSING_UPGRADE;
            }
            if (!hasUpgradeFluid(ModFluids.JUICE.get(), setting("tier3_juice_mb", TIER3_JUICE_MB))) {
                setLit(false);
                return StationStatus.NO_FLUID;
            }
            if (!hasUpgradeEnergy(setting("tier3_rf", TIER3_RF))) {
                setLit(false);
                return StationStatus.NO_ENERGY;
            }
        }

        float speed = getUpgradeSpeedMultiplier();
        workTotal = Math.max(20, Math.round(setting("work_ticks", BASE_SUMMON_TICKS) / speed));
        setLit(true);

        if (++progress >= workTotal) {
            progress = 0;
            if (summonBlob(server)) {
                items.extractItem(INPUT_SLOT, 1, false);
                if (targetTier == 2) {
                    if (hasUpgradeFluid(ModFluids.JUICE.get(), setting("tier2_juice_mb", TIER2_JUICE_MB))) {
                        consumeUpgradeFluid(ModFluids.JUICE.get(), setting("tier2_juice_mb", TIER2_JUICE_MB));
                    } else {
                        consumeUpgradeEnergy(setting("tier2_rf", TIER2_RF));
                    }
                } else if (targetTier == 3) {
                    consumeUpgradeFluid(ModFluids.JUICE.get(), setting("tier3_juice_mb", TIER3_JUICE_MB));
                    consumeUpgradeEnergy(setting("tier3_rf", TIER3_RF));
                }
                activeBlobs++;
                setChanged();
            }
        }
        return StationStatus.WORKING;
    }

    @Override
    protected void onIdle() {
        setLit(false);
    }

    private void refreshArenaState() {
        if (level == null) return;
        BlockPos center = getArenaCenter();
        // Verifica se a área central (3×2×3) tem chão sólido abaixo e ar livre para invocar Blobs.
        int freeSpots = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos feet = center.offset(dx, 1, dz);
                BlockPos floor = center.offset(dx, 0, dz);
                if (!level.isLoaded(feet)) continue;
                boolean solidFloor = !level.getBlockState(floor).getCollisionShape(level, floor).isEmpty();
                boolean clearBody = level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                        && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty();
                if (solidFloor && clearBody) freeSpots++;
            }
        }
        arenaClear = freeSpots >= 3;
        List<FleshBlob> blobs = level.getEntitiesOfClass(FleshBlob.class, getArenaBox().inflate(2.0), FleshBlob::isAlive);
        activeBlobs = blobs.size();
    }

    private boolean summonBlob(ServerLevel server) {
        BlockPos center = getArenaCenter();
        BlockPos spawnPos = null;
        for (int attempt = 0; attempt < 12; attempt++) {
            int dx = server.random.nextInt(5) - 2;
            int dz = server.random.nextInt(5) - 2;
            BlockPos candidate = center.offset(dx, 1, dz);
            BlockPos below = candidate.below();
            if (!server.getBlockState(below).getCollisionShape(server, below).isEmpty()
                    && server.getBlockState(candidate).getCollisionShape(server, candidate).isEmpty()
                    && server.getBlockState(candidate.above()).getCollisionShape(server, candidate.above()).isEmpty()) {
                spawnPos = candidate;
                break;
            }
        }
        if (spawnPos == null) return false;

        FleshBlob blob = ModEntities.FLESH_BLOB.get().create(server);
        if (blob == null) return false;
        blob.setTier(targetTier);
        blob.configureArena(center.above(), ARENA_RADIUS + 2, worldPosition);
        blob.moveTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5,
                server.random.nextFloat() * 360.0F, 0.0F);
        server.addFreshEntity(blob);
        server.sendParticles(ParticleTypes.PORTAL, spawnPos.getX() + 0.5, spawnPos.getY() + 0.5,
                spawnPos.getZ() + 0.5, 20, 0.4, 0.4, 0.4, 0.1);
        server.playSound(null, spawnPos, SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 0.6F, 0.7F);
        return true;
    }

    @Nullable
    @Override
    public IItemHandler getPortItemHandler() {
        return isFormed() ? items : null;
    }

    @Override
    public void dropContents() {
        if (level == null) return;
        for (int i = 0; i < items.getSlots(); i++) {
            ItemStack stack = items.getStackInSlot(i);
            if (!stack.isEmpty()) {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
                items.setStackInSlot(i, ItemStack.EMPTY);
            }
        }
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new DimensionalPortalMenu(containerId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putInt("TargetTier", targetTier);
        tag.putInt("Progress", progress);
        tag.putInt("TotalKills", totalKills);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Items")) items.deserializeNBT(registries, tag.getCompound("Items"));
        targetTier = tag.contains("TargetTier") ? Math.clamp(tag.getInt("TargetTier"), 1, 3) : 1;
        progress = tag.getInt("Progress");
        totalKills = tag.getInt("TotalKills");
    }
}
