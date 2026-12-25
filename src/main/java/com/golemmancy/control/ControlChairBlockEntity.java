package com.golemmancy.control;

import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.entity.FleshBlob;
import com.golemmancy.entity.MotherGolem;
import com.golemmancy.registry.ModBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Dados e lógica da Cadeira de Controle (§3.8 / §10): vincula um golem pela Batuta e permite ao
 * jogador comandá-lo remotamente em até {@link #MAX_RANGE} blocos (mover, atacar a Golem Mãe/Blobs,
 * acionar alavancas/botões/portas ou chamá-lo). Zero custo de tick quando ninguém está usando.
 */
public class ControlChairBlockEntity extends BlockEntity implements MenuProvider {
    public static final int MAX_RANGE = 64;

    public static final int DATA_CONNECTED = 0;
    public static final int DATA_HP = 1;
    public static final int DATA_MAX_HP = 2;
    public static final int DATA_WIND_PCT = 3;
    public static final int DATA_DISTANCE = 4;
    public static final int DATA_LOAD = 5;
    public static final int DATA_CAPACITY = 6;
    public static final int DATA_DAMAGE = 7;
    public static final int DATA_COUNT = 8;

    public enum Action {
        MOVE_FORWARD, MOVE_BACK, MOVE_LEFT, MOVE_RIGHT,
        ATTACK, INTERACT, COME_HERE, STOP;

        public static Action byId(int id) {
            Action[] all = values();
            return id >= 0 && id < all.length ? all[id] : STOP;
        }
    }

    @Nullable private UUID linkedGolemId;
    private String lastGolemName = "";

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            BaseGolem golem = resolveLinkedGolem();
            if (golem == null) return 0;
            return switch (index) {
                case DATA_CONNECTED -> 1;
                case DATA_HP -> Math.round(golem.getHealth());
                case DATA_MAX_HP -> Math.round(golem.getMaxHealth());
                case DATA_WIND_PCT -> golem.getWindPercent();
                case DATA_DISTANCE -> (int) Math.round(Math.sqrt(golem.distanceToSqr(Vec3.atCenterOf(worldPosition))));
                case DATA_LOAD -> golem.getLoadCount();
                case DATA_CAPACITY -> golem.getCarryCapacity();
                case DATA_DAMAGE -> (int) Math.ceil(Math.max(2.0F, golem.getEffectiveAttackDamage()));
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

    public ControlChairBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CONTROL_CHAIR.get(), pos, state);
    }

    public ContainerData getData() {
        return data;
    }

    @Nullable
    public UUID getLinkedGolemId() {
        return linkedGolemId;
    }

    public void setLinkedGolem(@Nullable BaseGolem golem) {
        if (golem == null) {
            this.linkedGolemId = null;
            this.lastGolemName = "";
        } else {
            this.linkedGolemId = golem.getUUID();
            this.lastGolemName = golem.getDisplayName().getString();
        }
        setChanged();
    }

    public String getLinkedGolemName() {
        BaseGolem golem = resolveLinkedGolem();
        if (golem != null) {
            lastGolemName = golem.getDisplayName().getString();
        }
        return lastGolemName;
    }

    /** Devolve o golem vinculado se estiver vivo, carregado e dentro do alcance de {@link #MAX_RANGE} blocos. */
    @Nullable
    public BaseGolem resolveLinkedGolem() {
        if (linkedGolemId == null || !(level instanceof ServerLevel serverLevel)) return null;
        Entity entity = serverLevel.getEntity(linkedGolemId);
        if (!(entity instanceof BaseGolem golem) || !golem.isAlive()) return null;
        if (golem.distanceToSqr(Vec3.atCenterOf(worldPosition)) > (double) MAX_RANGE * MAX_RANGE) return null;
        return golem;
    }

    /** Executa um comando remoto do jogador sobre o golem vinculado. Devolve true se teve efeito. */
    public boolean executeCommand(Player player, Action action, float yawDeg) {
        if (player.distanceToSqr(Vec3.atCenterOf(worldPosition)) > 64.0) return false;
        BaseGolem golem = resolveLinkedGolem();
        if (golem == null || !golem.hasBrain() || golem.isWoundDown()) return false;

        golem.markRemoteControlled(60);

        switch (action) {
            case MOVE_FORWARD, MOVE_BACK, MOVE_LEFT, MOVE_RIGHT -> {
                float angle = yawDeg;
                if (action == Action.MOVE_BACK) angle += 180.0F;
                else if (action == Action.MOVE_LEFT) angle -= 90.0F;
                else if (action == Action.MOVE_RIGHT) angle += 90.0F;
                float rad = angle * Mth.DEG_TO_RAD;
                double dx = -Mth.sin(rad) * 2.8;
                double dz = Mth.cos(rad) * 2.8;
                double tx = golem.getX() + dx;
                double tz = golem.getZ() + dz;
                golem.getNavigation().moveTo(tx, golem.getY(), tz, 1.25);
                golem.getLookControl().setLookAt(tx, golem.getEyeY(), tz);
                return true;
            }
            case COME_HERE -> {
                golem.getNavigation().moveTo(worldPosition.getX() + 0.5, worldPosition.getY(), worldPosition.getZ() + 0.5, 1.25);
                return true;
            }
            case STOP -> {
                golem.getNavigation().stop();
                return true;
            }
            case ATTACK -> {
                return commandAttack(golem);
            }
            case INTERACT -> {
                return commandInteract(golem, player);
            }
        }
        return false;
    }

    private boolean commandAttack(BaseGolem golem) {
        if (!(level instanceof ServerLevel serverLevel)) return false;
        double range = Math.max(4.0, golem.getWeaponRange() + 1.5);
        AABB box = golem.getBoundingBox().inflate(range, 3.0, range);
        List<LivingEntity> enemies = serverLevel.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && (e instanceof MotherGolem || e instanceof FleshBlob || e instanceof Monster));
        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (LivingEntity e : enemies) {
            double d = golem.distanceToSqr(e);
            if (d < bestDist) {
                bestDist = d;
                best = e;
            }
        }
        if (best == null) return false;

        golem.getLookControl().setLookAt(best, 30.0F, 30.0F);
        double reach = Math.max(2.6, golem.getWeaponRange());
        if (bestDist > reach * reach) {
            golem.getNavigation().moveTo(best, 1.3);
            return true;
        }
        float dmg = Math.max(2.0F, golem.getEffectiveAttackDamage());
        best.hurt(serverLevel.damageSources().mobAttack(golem), dmg);
        if (golem.isFlamethrower()) {
            best.igniteForSeconds(4);
            serverLevel.sendParticles(ParticleTypes.FLAME, best.getX(), best.getY() + 0.6, best.getZ(),
                    10, 0.35, 0.3, 0.35, 0.03);
        } else {
            serverLevel.sendParticles(ParticleTypes.CRIT, best.getX(), best.getY() + best.getBbHeight() * 0.5, best.getZ(),
                    6, 0.25, 0.25, 0.25, 0.05);
        }
        golem.swing(InteractionHand.MAIN_HAND);
        serverLevel.playSound(null, golem.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.NEUTRAL, 0.7F, 1.1F);
        golem.drainWind(4);
        return true;
    }

    /** Aciona alavancas, botões, portas, alçapões ou portões adjacentes ao golem (§4.1). */
    private boolean commandInteract(BaseGolem golem, Player player) {
        if (!(level instanceof ServerLevel serverLevel)) return false;
        BlockPos center = golem.blockPosition();
        BlockPos bestPos = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-2, -1, -2), center.offset(2, 2, 2))) {
            BlockState st = serverLevel.getBlockState(pos);
            if (!isInteractableMechanism(st)) continue;
            double d = golem.distanceToSqr(Vec3.atCenterOf(pos));
            if (d < bestDist) {
                bestDist = d;
                bestPos = pos.immutable();
            }
        }
        if (bestPos == null) return false;

        BlockState state = serverLevel.getBlockState(bestPos);
        if (state.getBlock() instanceof LeverBlock lever) {
            lever.pull(state, serverLevel, bestPos, player);
        } else if (state.getBlock() instanceof ButtonBlock button) {
            button.press(state, serverLevel, bestPos, player);
        } else if (state.getBlock() instanceof DoorBlock door) {
            door.setOpen(golem, serverLevel, state, bestPos, !door.isOpen(state));
        } else if (state.getBlock() instanceof TrapDoorBlock) {
            boolean open = !state.getValue(TrapDoorBlock.OPEN);
            serverLevel.setBlock(bestPos, state.setValue(TrapDoorBlock.OPEN, open), 10);
            serverLevel.playSound(null, bestPos, open ? SoundEvents.WOODEN_TRAPDOOR_OPEN : SoundEvents.WOODEN_TRAPDOOR_CLOSE,
                    SoundSource.BLOCKS, 0.8F, 1.0F);
        } else if (state.getBlock() instanceof FenceGateBlock) {
            boolean open = !state.getValue(FenceGateBlock.OPEN);
            serverLevel.setBlock(bestPos, state.setValue(FenceGateBlock.OPEN, open), 10);
            serverLevel.playSound(null, bestPos, open ? SoundEvents.FENCE_GATE_OPEN : SoundEvents.FENCE_GATE_CLOSE,
                    SoundSource.BLOCKS, 0.8F, 1.0F);
        } else {
            return false;
        }
        golem.getLookControl().setLookAt(Vec3.atCenterOf(bestPos));
        golem.swing(InteractionHand.MAIN_HAND);
        golem.drainWind(2);
        return true;
    }

    private static boolean isInteractableMechanism(BlockState state) {
        return state.getBlock() instanceof LeverBlock
                || state.getBlock() instanceof ButtonBlock
                || state.getBlock() instanceof DoorBlock
                || state.getBlock() instanceof TrapDoorBlock
                || state.getBlock() instanceof FenceGateBlock;
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ControlChairMenu(containerId, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (linkedGolemId != null) tag.putUUID("LinkedGolem", linkedGolemId);
        if (!lastGolemName.isEmpty()) tag.putString("LastGolemName", lastGolemName);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        linkedGolemId = tag.hasUUID("LinkedGolem") ? tag.getUUID("LinkedGolem") : null;
        lastGolemName = tag.getString("LastGolemName");
    }
}
