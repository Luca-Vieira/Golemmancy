package com.golemmancy.structure.mother;

import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.entity.ClayGolem;
import com.golemmancy.entity.IronGolem;
import com.golemmancy.entity.MotherGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModFluids;
import com.golemmancy.registry.ModItems;
import com.golemmancy.structure.StationControllerBlock;
import com.golemmancy.structure.StationControllerBlockEntity;
import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.upgrade.StructureUpgradeBlock;

import net.minecraft.ChatFormatting;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Montador da Golem Mãe (§10): recebe recursos das grandes linhas de produção em <b>4 estágios contínuos</b>
 * (o progresso nunca cai sozinho; só perde 25% se os golems perderem a luta final!).
 *
 * <ul>
 *   <li><b>Estágio 1 (0–25%):</b> 16 Blocos de Ferro + 16 Blocos de Cobre + 2.000 mB Suco.</li>
 *   <li><b>Estágio 2 (25–50%):</b> 8 Diamantes + 8 Detritos Ancestrais + 10.000 RF.</li>
 *   <li><b>Estágio 3 (50–75%):</b> 2 Cérebros Avançados + 4 Baterias de Cobre + 4.000 mB Suco.</li>
 *   <li><b>Estágio 4 (75–100%):</b> 8 Núcleos de Blob + 16 Essências de Blob + 20.000 RF.</li>
 *   <li><b>Luta final:</b> exige entre 1 e {@link #MAX_FIGHTERS} (8) golems lutadores posicionados ao redor.</li>
 * </ul>
 */
public class MotherAssemblerBlockEntity extends StationControllerBlockEntity implements MenuProvider {
    public static final int SLOT_A = 0;
    public static final int SLOT_B = 1;
    public static final int SIZE = 2;
    public static final int TOTAL_STAGES = 4;
    /** Limite de golems lutadores na arena da luta final (§10). */
    public static final int MAX_FIGHTERS = 8;

    public static final int DATA_STAGE = 0;
    public static final int DATA_DONE_A = 1;
    public static final int DATA_NEED_A = 2;
    public static final int DATA_DONE_B = 3;
    public static final int DATA_NEED_B = 4;
    public static final int DATA_DONE_RES = 5;
    public static final int DATA_NEED_RES = 6;
    public static final int DATA_PERCENT = 7;
    public static final int DATA_STATUS = 8;
    public static final int DATA_FIGHTERS = 9;
    public static final int DATA_DEFEATED = 10;
    public static final int DATA_COUNT = 11;

    /** Definição dos requisitos de cada estágio (0..3). */
    public record StageReq(Item itemA, int countA, Item itemB, int countB, boolean usesJuice, int resourceAmount) {}

    public static StageReq stageReq(int stage) {
        return switch (Math.clamp(stage, 0, TOTAL_STAGES - 1)) {
            case 0 -> new StageReq(Items.IRON_BLOCK, 16, Items.COPPER_BLOCK, 16, true, 2000);
            case 1 -> new StageReq(Items.DIAMOND, 8, Items.ANCIENT_DEBRIS, 8, false, 10000);
            case 2 -> new StageReq(ModItems.ADVANCED_BRAIN.get(), 2, ModItems.COPPER_BATTERY.get(), 4, true, 4000);
            default -> new StageReq(ModItems.BLOB_CORE.get(), 8, ModItems.BLOB_ESSENCE.get(), 16, false, 20000);
        };
    }

    private final ItemStackHandler items = new ItemStackHandler(SIZE) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final IItemHandler portHandler = new PortItemHandler();

    private int stage; // 0..4 (4 = 100% pronta para despertar)
    private int doneA;
    private int doneB;
    private int doneResource;
    private int workTick;
    private int fightersNearby;
    private boolean defeated;
    @Nullable private UUID activeMotherId;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            StageReq req = stage < TOTAL_STAGES ? stageReq(stage) : stageReq(TOTAL_STAGES - 1);
            return switch (index) {
                case DATA_STAGE -> stage;
                case DATA_DONE_A -> stage >= TOTAL_STAGES ? req.countA() : doneA;
                case DATA_NEED_A -> req.countA();
                case DATA_DONE_B -> stage >= TOTAL_STAGES ? req.countB() : doneB;
                case DATA_NEED_B -> req.countB();
                case DATA_DONE_RES -> stage >= TOTAL_STAGES ? req.resourceAmount() : doneResource;
                case DATA_NEED_RES -> req.resourceAmount();
                case DATA_PERCENT -> getTotalPercent();
                case DATA_STATUS -> getStatus().ordinal();
                case DATA_FIGHTERS -> fightersNearby;
                case DATA_DEFEATED -> defeated ? 1 : 0;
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

    public MotherAssemblerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MOTHER_ASSEMBLER.get(), pos, state);
    }

    public ItemStackHandler getItems() {
        return items;
    }

    public ContainerData getData() {
        return data;
    }

    public int getStage() {
        return stage;
    }

    public boolean isDefeated() {
        return defeated;
    }

    public boolean isFightActive() {
        return getActiveMother() != null;
    }

    /** Progresso total de 0 a 100% somando os 4 estágios (nunca cai sozinho). */
    public int getTotalPercent() {
        if (stage >= TOTAL_STAGES) return 100;
        StageReq req = stageReq(stage);
        double partA = Math.min(1.0, (double) doneA / req.countA());
        double partB = Math.min(1.0, (double) doneB / req.countB());
        double partR = Math.min(1.0, (double) doneResource / req.resourceAmount());
        double stageFraction = (partA + partB + partR) / 3.0;
        return Math.clamp((int) Math.round((stage + stageFraction) * 25.0), 0, 99);
    }

    /** Operado por Golem de Argila ou Ferro com Mãos Hábeis (como a Montadora de Golems). */
    @Override
    public boolean canOperate(BaseGolem golem) {
        return golem.getType().is(com.golemmancy.registry.ModTags.operates("mother_assembler"))
                && golem.getPart(PartSlot.ARMS_INDEX).is(ModItems.NIMBLE_HANDS.get());
    }

    @Nullable
    private MotherGolem getActiveMother() {
        if (activeMotherId == null || !(level instanceof ServerLevel server)) return null;
        Entity entity = server.getEntity(activeMotherId);
        if (entity instanceof MotherGolem mother && mother.isAlive()) return mother;
        activeMotherId = null;
        return null;
    }

    @Override
    protected StationStatus work() {
        if (!(level instanceof ServerLevel server)) return StationStatus.NOT_FORMED;

        if (defeated) {
            setLit(true);
            return StationStatus.COMPLETED;
        }
        if (getActiveMother() != null) {
            setLit(true);
            return StationStatus.FIGHT_ACTIVE;
        }

        // Atualiza contagem de golems lutadores posicionados ao redor a cada segundo.
        if (server.getGameTime() % 20 == 0) {
            fightersNearby = countNearbyFighters(server);
        }

        // Efeito visual de construção gradual no centro oco 3×3×3 da estrutura.
        if (stage > 0 && server.getGameTime() % 10 == 0) {
            BlockPos center = getInteriorCenter();
            server.sendParticles(stage >= TOTAL_STAGES ? ParticleTypes.END_ROD : ParticleTypes.ENCHANT,
                    center.getX() + 0.5, center.getY() + 0.5 + stage * 0.35, center.getZ() + 0.5,
                    stage * 2, 0.4, 0.3, 0.4, 0.02);
        }

        if (stage >= TOTAL_STAGES) {
            setLit(true);
            return StationStatus.READY;
        }

        StageReq req = stageReq(stage);
        int interval = Math.max(2, Math.round(6 / getUpgradeSpeedMultiplier()));
        if (++workTick < interval) {
            return StationStatus.WORKING;
        }
        workTick = 0;

        boolean progressed = false;

        // Consome Item A continuamente.
        if (doneA < req.countA()) {
            ItemStack a = items.getStackInSlot(SLOT_A);
            if (!a.isEmpty() && a.is(req.itemA())) {
                items.extractItem(SLOT_A, 1, false);
                doneA++;
                progressed = true;
            }
        }
        // Consome Item B continuamente.
        if (doneB < req.countB()) {
            ItemStack b = items.getStackInSlot(SLOT_B);
            if (!b.isEmpty() && b.is(req.itemB())) {
                items.extractItem(SLOT_B, 1, false);
                doneB++;
                progressed = true;
            }
        }
        // Consome Suco ou RF continuamente dos Upgrades acoplados.
        if (doneResource < req.resourceAmount()) {
            if (req.usesJuice()) {
                int step = Math.min(250, req.resourceAmount() - doneResource);
                if (hasUpgrade(StructureUpgradeBlock.Kind.FLUID) && consumeUpgradeFluid(ModFluids.JUICE.get(), step)) {
                    doneResource += step;
                    progressed = true;
                }
            } else {
                int step = Math.min(1000, req.resourceAmount() - doneResource);
                if (hasUpgrade(StructureUpgradeBlock.Kind.ENERGY) && consumeUpgradeEnergy(step)) {
                    doneResource += step;
                    progressed = true;
                }
            }
        }

        // Verifica se concluiu o estágio atual!
        if (doneA >= req.countA() && doneB >= req.countB() && doneResource >= req.resourceAmount()) {
            stage++;
            doneA = 0;
            doneB = 0;
            doneResource = 0;
            BlockPos center = getInteriorCenter();
            server.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, center.getX() + 0.5, center.getY() + 1.2,
                    center.getZ() + 0.5, 25, 0.8, 0.8, 0.8, 0.1);
            server.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.8F, 1.1F);
            setChanged();
            return stage >= TOTAL_STAGES ? StationStatus.READY : StationStatus.WORKING;
        }

        if (progressed) {
            setLit(true);
            setChanged();
            return StationStatus.WORKING;
        }

        setLit(false);
        if (doneResource < req.resourceAmount()) {
            if (req.usesJuice()) {
                return hasUpgrade(StructureUpgradeBlock.Kind.FLUID) ? StationStatus.NO_FLUID : StationStatus.MISSING_UPGRADE;
            }
            return hasUpgrade(StructureUpgradeBlock.Kind.ENERGY) ? StationStatus.NO_ENERGY : StationStatus.MISSING_UPGRADE;
        }
        return StationStatus.NO_INPUT;
    }

    /** Inicia a luta final (botão na tela quando 100% montada e com 1 a 8 golems lutadores posicionados). */
    public boolean trySummonMother(@Nullable Player player) {
        if (!(level instanceof ServerLevel server) || !isFormed() || defeated || stage < TOTAL_STAGES) return false;
        if (getActiveMother() != null) return false;
        // Uma Mãe acordada por jogador (D91).
        if (player != null) {
            java.util.UUID own = MotherOwners.get(server).motherOf(player.getUUID());
            if (own != null && !own.equals(activeMotherId)) {
                player.displayClientMessage(Component.translatable("golemmancy.message.mother_already_awake")
                        .withStyle(ChatFormatting.RED), true);
                return false;
            }
        }

        int fighters = countNearbyFighters(server);
        fightersNearby = fighters;
        if (fighters <= 0) {
            if (player != null) {
                player.displayClientMessage(Component.translatable("golemmancy.message.mother_need_fighters")
                        .withStyle(ChatFormatting.RED), true);
            }
            return false;
        }
        if (fighters > MAX_FIGHTERS) {
            if (player != null) {
                player.displayClientMessage(Component.translatable("golemmancy.message.mother_too_many_fighters",
                        MAX_FIGHTERS, fighters).withStyle(ChatFormatting.RED), true);
            }
            return false;
        }

        Direction facing = getBlockState().hasProperty(StationControllerBlock.FACING)
                ? getBlockState().getValue(StationControllerBlock.FACING) : Direction.NORTH;
        BlockPos spawnPos = worldPosition.relative(facing, 4);
        // Ajusta altura para o chão.
        for (int dy = 0; dy >= -2; dy--) {
            BlockPos below = spawnPos.offset(0, dy - 1, 0);
            if (!server.getBlockState(below).getCollisionShape(server, below).isEmpty()) {
                spawnPos = spawnPos.offset(0, dy, 0);
                break;
            }
        }

        MotherGolem mother = ModEntities.MOTHER_GOLEM.get().create(server);
        if (mother == null) return false;
        mother.setAssemblerPos(worldPosition);
        if (player != null) mother.setOwner(player.getUUID());
        mother.moveTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5,
                facing.toYRot(), 0.0F);
        server.addFreshEntity(mother);
        this.activeMotherId = mother.getUUID();
        if (player != null) MotherOwners.get(server).set(player.getUUID(), mother.getUUID());
        setChanged();

        server.sendParticles(ParticleTypes.EXPLOSION_EMITTER, spawnPos.getX() + 0.5, spawnPos.getY() + 1.5,
                spawnPos.getZ() + 0.5, 2, 0.5, 0.5, 0.5, 0.0);
        server.playSound(null, spawnPos, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.0F, 0.85F);
        if (player != null) {
            player.sendSystemMessage(Component.translatable("golemmancy.message.mother_awakened")
                    .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
        }
        return true;
    }

    /** Chamado pela Golem Mãe se ela derrotar todos os golems e recuar (§10: perde 25% do progresso). */
    public void onFightLost() {
        this.activeMotherId = null;
        this.stage = Math.max(0, TOTAL_STAGES - 1); // Recua para estágio 3/4 (75%).
        this.doneA = 0;
        this.doneB = 0;
        this.doneResource = 0;
        setChanged();
    }

    /** Chamado pela Golem Mãe ao ser derrotada pelos golems. */
    public void onMotherDefeated() {
        this.activeMotherId = null;
        this.defeated = true;
        setChanged();
    }

    private int countNearbyFighters(ServerLevel server) {
        AABB box = new AABB(worldPosition).inflate(24.0, 8.0, 24.0);
        List<BaseGolem> fighters = server.getEntitiesOfClass(BaseGolem.class, box,
                g -> g.isAlive() && g.isFighter() && !g.isWoundDown());
        return fighters.size();
    }

    private BlockPos getInteriorCenter() {
        Direction facing = getBlockState().hasProperty(StationControllerBlock.FACING)
                ? getBlockState().getValue(StationControllerBlock.FACING) : Direction.NORTH;
        return worldPosition.relative(facing.getOpposite(), 2);
    }

    @Override
    protected void onIdle() {
        setLit(false);
    }

    @Nullable
    @Override
    public IItemHandler getPortItemHandler() {
        return isFormed() ? portHandler : null;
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
        return new MotherAssemblerMenu(containerId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putInt("Stage", stage);
        tag.putInt("DoneA", doneA);
        tag.putInt("DoneB", doneB);
        tag.putInt("DoneResource", doneResource);
        tag.putBoolean("Defeated", defeated);
        if (activeMotherId != null) tag.putUUID("ActiveMother", activeMotherId);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Items")) items.deserializeNBT(registries, tag.getCompound("Items"));
        stage = Math.clamp(tag.getInt("Stage"), 0, TOTAL_STAGES);
        doneA = Math.max(0, tag.getInt("DoneA"));
        doneB = Math.max(0, tag.getInt("DoneB"));
        doneResource = Math.max(0, tag.getInt("DoneResource"));
        defeated = tag.getBoolean("Defeated");
        activeMotherId = tag.hasUUID("ActiveMother") ? tag.getUUID("ActiveMother") : null;
    }

    /** Os Portos de Golem aceitam apenas os 2 itens ainda faltantes do estágio atual (transporte inteligente). */
    private class PortItemHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return SIZE;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stage >= TOTAL_STAGES || defeated || stack.isEmpty()) return stack;
            StageReq req = stageReq(stage);
            if (slot == SLOT_A && stack.is(req.itemA()) && doneA < req.countA()) {
                return items.insertItem(SLOT_A, stack, simulate);
            }
            if (slot == SLOT_B && stack.is(req.itemB()) && doneB < req.countB()) {
                return items.insertItem(SLOT_B, stack, simulate);
            }
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (stage >= TOTAL_STAGES || defeated) return false;
            StageReq req = stageReq(stage);
            return (slot == SLOT_A && stack.is(req.itemA())) || (slot == SLOT_B && stack.is(req.itemB()));
        }
    }
}
