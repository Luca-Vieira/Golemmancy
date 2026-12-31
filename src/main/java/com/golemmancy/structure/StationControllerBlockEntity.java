package com.golemmancy.structure;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.research.ResearchSavedData;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.network.PacketDistributor;

import com.golemmancy.network.StructureProblemsPayload;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.structure.upgrade.StructureUpgradeBlock;
import com.golemmancy.structure.upgrade.StructureUpgrades;
import net.minecraft.world.level.material.Fluid;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * O "cérebro" de uma estrutura de vários blocos. Cuida do que toda estrutura tem em comum:
 * <ul>
 *   <li><b>Montar e desmontar:</b> confere a forma, troca a casca por peças e liga os portos.</li>
 *   <li><b>Operador:</b> o golem atribuído pela Batuta. Sem ele por perto, com cérebro e com a peça certa,
 *       a estrutura não trabalha.</li>
 * </ul>
 * Cada estrutura (Fornão, ...) só implementa o próprio trabalho em {@link #work()}.
 *
 * <p><b>Desempenho:</b> desmontada, a estrutura não faz nada a cada tick. Montada, ela só confere o
 * operador a cada {@link #OPERATOR_CHECK_INTERVAL} ticks.
 */
public abstract class StationControllerBlockEntity extends BlockEntity implements GeoBlockEntity {
    /** De quantos em quantos ticks a estrutura confere se o operador está no posto. */
    private static final int OPERATOR_CHECK_INTERVAL = 20;
    /** Distância máxima (em blocos) entre o operador e o controlador. */
    private static final double OPERATOR_RANGE = 3.0;

    private static final String ANIM_CONTROLLER = "main";
    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ANIM_WORKING = RawAnimation.begin().thenLoop("working");
    private static final RawAnimation ANIM_FORM = RawAnimation.begin().thenPlay("form");
    private static final RawAnimation ANIM_DONE = RawAnimation.begin().thenPlay("done");

    private boolean formed;
    private final List<BlockPos> members = new ArrayList<>();
    private final List<BlockPos> rotationPorts = new ArrayList<>();
    private final List<BlockPos> upgradePorts = new ArrayList<>();
    private final StructureUpgrades upgrades = new StructureUpgrades();
    private boolean unforming;
    @Nullable private UUID operatorId;
    private boolean operatorReady;
    private StationStatus status = StationStatus.NOT_FORMED;
    private int tickOffset;
    /** O modelo montado (vai para o cliente, que o desenha no lugar da estrutura). */
    @Nullable private FormedModel formedModel;
    /** A parte animada pela GeckoLib (opcional; vai para o cliente junto com o modelo montado). */
    @Nullable private AnimatedModel animatedModel;
    /** Criado só sob demanda para não gastar memória em estruturas sem animação. */
    @Nullable private AnimatableInstanceCache animCache;

    // Cache somente-cliente para Frustum Culling e Occlusion Culling (zero alocações por quadro).
    @Nullable private AABB cachedRenderBox;
    private long lastOcclusionTick = Long.MIN_VALUE;
    private boolean cachedOccluded;
    private double lastOccCamX = Double.NaN;
    private double lastOccCamY = Double.NaN;
    private double lastOccCamZ = Double.NaN;

    public static final ModelProperty<FormedModel> FORMED_MODEL = new ModelProperty<>();

    protected StationControllerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        this.tickOffset = Math.floorMod(pos.hashCode(), OPERATOR_CHECK_INTERVAL);
    }

    // ---------------------------------------------------------------- o que cada estrutura define

    /** Faz o trabalho de um tick. Só é chamado com a estrutura montada e o operador pronto. Devolve o estado. */
    protected abstract StationStatus work();

    /** O inventário visto pelos golems nos portos. */
    public abstract IItemHandler getPortItemHandler();

    /** O tanque de fluidos visto pelos golems nos portos (nulo se a estrutura não usa líquidos). */
    @Nullable
    public IFluidHandler getPortFluidHandler() {
        return null;
    }

    /** Joga no chão o que estava guardado (quando o controlador é quebrado). */
    public abstract void dropContents();

    /** Chamado quando a estrutura para de trabalhar (para apagar o fogo etc.). */
    protected void onIdle() {
    }

    /** Chamado a cada tick montada quando o operador não está no posto (ex.: reserva do Gerador). */
    protected void passiveTick() {
    }

    /** Chamado logo depois de montar (para atualizar redes de rotação etc.). */
    protected void onFormed() {
    }

    /** Chamado logo depois de desmontar. */
    protected void onUnformed() {
    }

    /** Este golem pode operar esta estrutura? (Ex.: o Gerador não aceita golems que voam.) */
    public boolean canOperate(BaseGolem golem) {
        return true;
    }

    /** Todos os blocos que fazem parte da estrutura montada (além do controlador). */
    public List<BlockPos> getMembers() {
        return java.util.Collections.unmodifiableList(members);
    }

    /** Portos de Rotação desta estrutura montada (onde Caixas de Engrenagens conectam). */
    public List<BlockPos> getRotationPorts() {
        return java.util.Collections.unmodifiableList(rotationPorts);
    }

    /** Portos de Upgrade desta estrutura montada (onde estruturas de upgrade adjacentes conectam). */
    public List<BlockPos> getUpgradePorts() {
        return java.util.Collections.unmodifiableList(upgradePorts);
    }

    /** Multiplicador de velocidade da Manivela 2×2 + bônus passivo de pesquisa (Plantações e Produção). */
    public float getUpgradeSpeedMultiplier() {
        float base = upgrades.getSpeedMultiplier(this) * com.golemmancy.dev.DevValues.getFloat("station.speed", 1.0F);
        if (level == null) return base;
        return base * (1.0F + ResearchSavedData.getBonuses(level).stationSpeedBonus());
    }

    /** Multiplicador extra de pesquisa para estações de líquidos (ramo Líquidos: +8% por pesquisa). */
    public float getFluidResearchMultiplier() {
        return level == null ? 1.0F : 1.0F + ResearchSavedData.getBonuses(level).fluidSpeedBonus();
    }

    /** Há algum upgrade deste tipo acoplado a um Porto de Upgrade desta estrutura? */
    public boolean hasUpgrade(StructureUpgradeBlock.Kind kind) {
        return upgrades.hasKind(this, kind);
    }

    /** Consome combustível sólido de um Upgrade de Combustão acoplado. Devolve ticks de queima ou 0. */
    public int consumeUpgradeCombustionFuel() {
        return upgrades.consumeCombustionFuel(this);
    }

    /** Consome Lava/Suco de um Upgrade de Líquidos acoplado para aquecer fornalhas. Devolve ticks de queima ou 0. */
    public int consumeUpgradeFurnaceFluid() {
        return upgrades.consumeFurnaceFluid(this);
    }

    /** Há líquido suficiente num Upgrade de Líquidos acoplado (respeitando eficiência compartilhada)? */
    public boolean hasUpgradeFluid(Fluid fluid, int baseAmountMb) {
        return upgrades.hasFluid(this, fluid, baseAmountMb);
    }

    /** Consome líquido de um Upgrade de Líquidos acoplado (respeitando eficiência compartilhada). */
    public boolean consumeUpgradeFluid(Fluid fluid, int baseAmountMb) {
        return upgrades.consumeFluid(this, fluid, baseAmountMb);
    }

    /** Há RF suficiente num Upgrade de Energia acoplado (respeitando eficiência compartilhada)? */
    public boolean hasUpgradeEnergy(int baseRf) {
        return upgrades.hasEnergy(this, baseRf);
    }

    /** Consome RF de um Upgrade de Energia acoplado (respeitando eficiência compartilhada). */
    public boolean consumeUpgradeEnergy(int baseRf) {
        return upgrades.consumeEnergy(this, baseRf);
    }

    /** Envia RF gerado pelo Gerador de Energia para Upgrades de Energia acoplados. */
    public int chargeEnergyUpgrades(int baseRf) {
        return upgrades.chargeEnergyUpgrades(this, baseRf);
    }

    /** Há um Upgrade do Nether (2×2×2) montado e acoplado a esta estrutura? */
    public boolean hasNetherUpgrade() {
        return upgrades.hasNetherUpgrade(this);
    }

    /** Máscara de bits dos upgrades acoplados (para sincronizar ícones na tela via ContainerData). */
    public int getUpgradeSummaryMask() {
        return upgrades.getSummaryMask(this);
    }

    /** Força rechecagem dos upgrades acoplados na próxima consulta (útil em testes ou ao trocar blocos). */
    public void invalidateUpgrades() {
        upgrades.markDirty();
    }

    protected void setStatus(StationStatus status) {
        this.status = status;
    }

    protected void setLit(boolean lit) {
        if (level == null) return;
        BlockState state = getBlockState();
        if (state.getBlock() instanceof StationControllerBlock && state.getValue(StationControllerBlock.LIT) != lit) {
            level.setBlock(worldPosition, state.setValue(StationControllerBlock.LIT, lit), Block.UPDATE_CLIENTS);
        }
    }

    /** O golem operador (nulo se não estiver carregado). */
    @Nullable
    protected BaseGolem getOperatorGolem() {
        if (operatorId == null || !(level instanceof ServerLevel serverLevel)) return null;
        return serverLevel.getEntity(operatorId) instanceof BaseGolem golem && golem.isAlive() ? golem : null;
    }

    /**
     * A estrutura precisa de um golem operador para funcionar? Estruturas passivas (como as prateleiras)
     * respondem que não: a Batuta trata o controlador delas como um baú comum.
     */
    public boolean needsOperator() {
        return true;
    }

    // ---------------------------------------------------------------- forma

    @Nullable
    /** A estrutura está trabalhando agora (bloco aceso)? Usado pela animação do operador. */
    public boolean isLitForAnimation() {
        BlockState state = getBlockState();
        return state.hasProperty(StationControllerBlock.LIT) && state.getValue(StationControllerBlock.LIT);
    }

    /** Número de ajuste desta estrutura, lido do campo {@code settings} da forma (sem ele, {@code fallback}). */
    protected int setting(String key, int fallback) {
        MultiblockDefinition d = getDefinition();
        return d == null ? fallback : d.setting(key, fallback);
    }

    public MultiblockDefinition getDefinition() {
        return MultiblockDefinitions.forController(getBlockState().getBlock());
    }

    public boolean isFormed() {
        return formed;
    }

    /** A parte animada pela GeckoLib desta estrutura (nulo se a estrutura não tiver animação). */
    @Nullable
    public AnimatedModel getAnimatedModel() {
        return animatedModel;
    }

    /** Dispara a animação pontual {@code done} (só envia pacote se a estrutura tiver modelo animado). */
    protected void notifyWorkDone() {
        triggerStationAnim("done");
    }

    protected void triggerStationAnim(String animName) {
        if (animatedModel != null && level instanceof ServerLevel) {
            triggerAnim(ANIM_CONTROLLER, animName);
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, ANIM_CONTROLLER, 2, this::animateStation)
                .triggerableAnim("form", ANIM_FORM)
                .triggerableAnim("done", ANIM_DONE));
    }

    private PlayState animateStation(AnimationState<StationControllerBlockEntity> state) {
        if (animatedModel == null || !getBlockState().getValue(StationControllerBlock.FORMED)) {
            return PlayState.STOP;
        }
        boolean working = getBlockState().getValue(StationControllerBlock.LIT);
        return state.setAndContinue(working ? ANIM_WORKING : ANIM_IDLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        if (animCache == null) {
            animCache = GeckoLibUtil.createInstanceCache(this);
        }
        return animCache;
    }

    public StationStatus getStatus() {
        return status;
    }

    /** Tenta montar a estrutura. Devolve a mensagem para o jogador. */
    public Component tryForm() {
        if (level == null || level.isClientSide) return Component.empty();
        if (formed) return Component.translatable("golemmancy.station.already_formed");
        MultiblockDefinition definition = getDefinition();
        if (definition == null) return Component.translatable("golemmancy.station.no_definition");
        // Era 4+: sem a pesquisa do ramo a estrutura não monta.
        String research = com.golemmancy.research.ResearchLocks.forStructure(getBlockState().getBlock());
        if (!com.golemmancy.research.ResearchLocks.isUnlocked(level, research)) {
            return com.golemmancy.research.ResearchLocks.lockedMessage(research);
        }

        Direction facing = getBlockState().getValue(StationControllerBlock.FACING);
        Rotation rotation = definition.findRotation(level, worldPosition, facing);
        if (rotation == null) {
            List<MultiblockDefinition.Mismatch> problems = definition.mismatches(level, worldPosition,
                    definition.closestRotation(level, worldPosition, facing));
            if (problems.isEmpty()) return Component.translatable("golemmancy.station.no_definition");
            MultiblockDefinition.Mismatch first = problems.getFirst();
            Component message = Component.translatable(first.obstructed() ? "golemmancy.station.obstructed_block"
                            : "golemmancy.station.missing_block",
                    first.expected().getName(), first.pos().toShortString(), first.found().getName());
            if (problems.size() > 1) {
                message = Component.translatable("golemmancy.station.more_problems", message, problems.size() - 1);
            }
            return message;
        }
        form(definition, rotation);
        return Component.translatable("golemmancy.station.formed");
    }

    /** Manda ao jogador o que falta (para destacar no mundo), ou apaga os destaques se já montou. */
    public void sendProblems(ServerPlayer player) {
        MultiblockDefinition definition = getDefinition();
        if (formed || definition == null || level == null) {
            PacketDistributor.sendToPlayer(player, StructureProblemsPayload.CLEAR);
            return;
        }
        Direction facing = getBlockState().getValue(StationControllerBlock.FACING);
        List<BlockPos> missing = new ArrayList<>();
        List<BlockPos> obstructed = new ArrayList<>();
        List<BlockPos> ports = new ArrayList<>();
        for (MultiblockDefinition.Mismatch problem : definition.mismatches(level, worldPosition,
                definition.closestRotation(level, worldPosition, facing))) {
            (problem.obstructed() ? obstructed : missing).add(problem.pos());
            if (problem.expected() == ModBlocks.GOLEM_PORT.get()
                    || problem.expected() == ModBlocks.ROTATION_PORT.get()
                    || problem.expected() == ModBlocks.UPGRADE_PORT.get()) ports.add(problem.pos());
        }
        PacketDistributor.sendToPlayer(player, new StructureProblemsPayload(worldPosition, missing, obstructed, ports));
    }

    /**
     * Constrói o que falta com os blocos do inventário do jogador (no criativo, de graça).
     * Só preenche lugares vazios: blocos no caminho ficam (e são destacados). Constrói de baixo para cima.
     * Devolve a mensagem para o jogador (nula se não faltava nada).
     */
    @Nullable
    public Component autoBuild(Player player) {
        MultiblockDefinition definition = getDefinition();
        if (formed || definition == null || level == null || level.isClientSide || !player.mayBuild()) return null;
        Direction facing = getBlockState().getValue(StationControllerBlock.FACING);
        Rotation rotation = definition.closestRotation(level, worldPosition, facing);
        List<MultiblockDefinition.Mismatch> problems = definition.mismatches(level, worldPosition, rotation);
        if (problems.isEmpty()) return null;

        int placed = 0;
        int obstructed = 0;
        Map<Item, Integer> lacking = new LinkedHashMap<>();
        for (MultiblockDefinition.Mismatch problem : problems) {
            if (problem.obstructed()) {
                obstructed++;
                continue;
            }
            BlockPos pos = problem.pos();
            Item item = problem.expected().asItem();
            if (item == Items.AIR || !level.mayInteract(player, pos)) continue;
            int slot = player.getAbilities().instabuild ? -1 : findSlot(player, item);
            if (!player.getAbilities().instabuild && slot < 0) {
                lacking.merge(item, 1, Integer::sum);
                continue;
            }
            BlockState state = problem.expected().defaultBlockState();
            BlockSnapshot snapshot = BlockSnapshot.create(level.dimension(), level, pos);
            level.setBlock(pos, state, Block.UPDATE_ALL);
            if (EventHooks.onBlockPlace(player, snapshot, Direction.UP)) {
                // Uma proteção de área (ou outro mod) não deixou colocar.
                snapshot.restore(Block.UPDATE_ALL);
                continue;
            }
            if (slot >= 0) player.getInventory().getItem(slot).shrink(1);
            placed++;
        }
        if (placed > 0) {
            level.playSound(null, worldPosition, SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 1.0F, 0.9F);
        }
        if (lacking.isEmpty() && obstructed == 0) return Component.translatable("golemmancy.station.built", placed);
        MutableComponent list = Component.empty();
        lacking.forEach((item, count) -> {
            if (!list.getSiblings().isEmpty()) list.append(", ");
            list.append(Component.literal(count + "× ")).append(item.getDescription());
        });
        if (lacking.isEmpty()) return Component.translatable("golemmancy.station.built_obstructed", placed, obstructed);
        return Component.translatable("golemmancy.station.built_lacking", placed, list);
    }

    private static int findSlot(Player player, Item item) {
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).is(item)) return i;
        }
        return -1;
    }

    private void form(MultiblockDefinition definition, Rotation rotation) {
        members.clear();
        rotationPorts.clear();
        upgradePorts.clear();
        upgrades.clear();
        BlockState partState = ModBlocks.STRUCTURE_PART.get().defaultBlockState()
                .setValue(StructurePartBlock.HIDDEN, definition.hasFormedModel());
        for (MultiblockDefinition.Entry entry : definition.entries()) {
            BlockPos pos = MultiblockDefinition.worldPos(worldPosition, entry.offset(), rotation);
            BlockPos immutable = pos.immutable();
            members.add(immutable);
            if (entry.role() == MultiblockDefinition.Role.PORT) {
                if (level.getBlockEntity(pos) instanceof GolemPortBlockEntity port) port.link(worldPosition);
                setPortHidden(pos, definition.hasFormedModel());
                continue;
            }
            if (entry.role() == MultiblockDefinition.Role.ROTATION_PORT) {
                rotationPorts.add(immutable);
                if (level.getBlockEntity(pos) instanceof com.golemmancy.structure.energy.RotationPortLink port) port.link(worldPosition);
                setPortHidden(pos, definition.hasFormedModel());
                continue;
            }
            if (entry.role() == MultiblockDefinition.Role.UPGRADE_PORT) {
                upgradePorts.add(immutable);
            }
            BlockState original = level.getBlockState(pos);
            if (!MultiblockDefinition.canBecomePart(original.getBlock())) continue;
            level.setBlock(pos, partState, Block.UPDATE_CLIENTS);
            if (level.getBlockEntity(pos) instanceof StructurePartBlockEntity part) {
                part.setup(original, worldPosition);
                level.sendBlockUpdated(pos, partState, partState, Block.UPDATE_CLIENTS);
            }
        }
        formed = true;
        if (level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            String path = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(getBlockState().getBlock()).getPath();
            com.golemmancy.progress.ProgressSavedData.trigger(serverLevel,
                    com.golemmancy.progress.ProgressMilestones.structureTrigger(path));
        }
        formedModel = definition.formedModel();
        animatedModel = definition.animatedModel();
        Direction facing = rotation.rotate(Direction.NORTH);
        level.setBlock(worldPosition, getBlockState()
                .setValue(StationControllerBlock.FACING, facing)
                .setValue(StationControllerBlock.FORMED, true)
                .setValue(StationControllerBlock.HIDDEN, formedModel != null), Block.UPDATE_ALL);
        level.playSound(null, worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.6F, 1.4F);
        status = needsOperator() ? StationStatus.NO_OPERATOR : StationStatus.READY;
        level.invalidateCapabilities(worldPosition);
        // As peças passam a responder pela estrutura (ex.: inventário das Prateleiras).
        for (BlockPos member : members) level.invalidateCapabilities(member);
        upgrades.markDirty();
        onFormed();
        triggerStationAnim("form");
        setChanged();
    }

    /** Desmonta: as peças voltam a ser os blocos originais (menos a que foi quebrada). */
    public void unform(@Nullable BlockPos broken) {
        if (!formed || level == null || level.isClientSide) return;
        unforming = true;
        for (BlockPos pos : members) {
            if (pos.equals(broken)) continue;
            if (level.getBlockEntity(pos) instanceof StructurePartBlockEntity part) {
                if (worldPosition.equals(part.getControllerPos())) level.setBlock(pos, part.getOriginal(), Block.UPDATE_ALL);
            } else if (level.getBlockEntity(pos) instanceof GolemPortBlockEntity port) {
                if (worldPosition.equals(port.getControllerPos())) {
                    port.link(null);
                    setPortHidden(pos, false);
                }
            } else if (level.getBlockEntity(pos) instanceof com.golemmancy.structure.energy.RotationPortLink port) {
                if (worldPosition.equals(port.getControllerPos())) {
                    port.link(null);
                    setPortHidden(pos, false);
                }
            }
        }
        members.clear();
        rotationPorts.clear();
        upgradePorts.clear();
        upgrades.clear();
        formed = false;
        formedModel = null;
        animatedModel = null;
        unforming = false;
        status = StationStatus.NOT_FORMED;
        operatorReady = false;
        onIdle();
        BlockState state = level.getBlockState(worldPosition);
        if (state.getBlock() instanceof StationControllerBlock) {
            level.setBlock(worldPosition, state.setValue(StationControllerBlock.FORMED, false)
                    .setValue(StationControllerBlock.LIT, false)
                    .setValue(StationControllerBlock.HIDDEN, false), Block.UPDATE_ALL);
        }
        level.invalidateCapabilities(worldPosition);
        onUnformed();
        setChanged();
    }

    /**
     * Esconde (ou mostra) um porto de golem ou de rotação. Escondido, o modelo montado desenha o porto no
     * lugar dele (sem isso, os dois ficavam um sobre o outro e piscavam). O bloco continua clicável.
     */
    /** Já conferiu (nesta carga do mundo) se os portos estão escondidos. */
    private boolean portsChecked;

    private void setPortHidden(BlockPos pos, boolean hidden) {
        BlockState state = level.getBlockState(pos);
        if (state.hasProperty(StructurePartBlock.HIDDEN) && state.getValue(StructurePartBlock.HIDDEN) != hidden) {
            level.setBlock(pos, state.setValue(StructurePartBlock.HIDDEN, hidden), Block.UPDATE_CLIENTS);
        }
    }

    /** Um bloco da estrutura saiu do lugar. */
    public void onMemberRemoved(BlockPos pos) {
        if (unforming || !formed) return;
        unform(pos);
    }

    // ---------------------------------------------------------------- operador

    @Nullable
    public UUID getOperatorId() {
        return operatorId;
    }

    public void setOperator(@Nullable UUID id) {
        this.operatorId = id;
        this.operatorReady = false;
        setChanged();
    }

    /**
     * Torna este golem o <b>único</b> operador. O operador anterior (se houver) é dispensado na hora;
     * se ele estiver longe (descarregado), larga o posto sozinho quando voltar (ver OperateStationGoal).
     */
    public void replaceOperator(BaseGolem golem) {
        if (operatorId != null && !operatorId.equals(golem.getUUID()) && level instanceof ServerLevel serverLevel
                && serverLevel.getEntity(operatorId) instanceof BaseGolem previous
                && worldPosition.equals(previous.getStationPos())) {
            previous.setStationPos(null);
        }
        setOperator(golem.getUUID());
        golem.setStationPos(worldPosition);
    }

    /** Este golem é o operador desta estrutura? */
    public boolean isOperator(BaseGolem golem) {
        return golem.getUUID().equals(operatorId);
    }

    /**
     * Onde o operador fica: na frente do controlador, no chão (se o controlador estiver no alto da
     * estrutura, o posto desce até achar onde pisar).
     */
    public BlockPos getOperatorSpot() {
        BlockPos spot = worldPosition.relative(getBlockState().getValue(StationControllerBlock.FACING));
        if (level == null) return spot;
        for (int i = 0; i < 3 && level.getBlockState(spot.below()).getCollisionShape(level, spot.below()).isEmpty(); i++) {
            spot = spot.below();
        }
        return spot;
    }

    /**
     * Lugar dentro da estrutura onde o operador fica (pula para dentro), ou {@code null} para operar de fora.
     * O Gerador usa a roda no meio.
     */
    @Nullable
    public BlockPos getDockSpot() {
        return null;
    }

    /** Distância máxima em que o operador conta como "no posto" (o Portal Dimensional usa a arena inteira). */
    protected double getOperatorRange() {
        return OPERATOR_RANGE;
    }

    private boolean checkOperator() {
        if (operatorId == null || !(level instanceof ServerLevel serverLevel)) {
            status = StationStatus.NO_OPERATOR;
            return false;
        }
        Entity entity = serverLevel.getEntity(operatorId);
        double range = getOperatorRange();
        if (!(entity instanceof BaseGolem golem) || !golem.isAlive() || !golem.hasBrain()
                || !worldPosition.equals(golem.getStationPos())
                || golem.position().distanceToSqr(Vec3.atCenterOf(worldPosition)) > range * range) {
            status = StationStatus.NO_OPERATOR;
            return false;
        }
        if (golem.isWoundDown()) {
            status = StationStatus.OPERATOR_WOUND_DOWN;
            return false;
        }
        if (!canOperate(golem)) {
            status = StationStatus.WRONG_PART;
            return false;
        }
        MultiblockDefinition definition = getDefinition();
        Item required = definition == null ? null : definition.operatorPart();
        if (required != null && !golem.getPart(PartSlot.ARMS_INDEX).is(required)) {
            status = StationStatus.WRONG_PART;
            return false;
        }
        return true;
    }

    /** O golem está no posto, com cérebro e com a peça certa? (Conferido de tempos em tempos.) */
    public boolean isOperatorReady() {
        return operatorReady;
    }

    // ---------------------------------------------------------------- trabalho

    public static void serverTick(net.minecraft.world.level.Level level, BlockPos pos, BlockState state,
                                  StationControllerBlockEntity station) {
        if (!station.formed) return;
        if (!station.portsChecked) {
            // Estruturas montadas antes de os portos sumirem: esconde-os uma vez, ao carregar.
            station.portsChecked = true;
            if (station.formedModel != null) {
                for (BlockPos member : station.members) {
                    if (level.getBlockState(member).getBlock() instanceof GolemPortBlock
                            || level.getBlockState(member).is(com.golemmancy.registry.ModBlocks.ROTATION_PORT.get())) {
                        station.setPortHidden(member, true);
                    }
                }
            }
        }
        if (!station.needsOperator()) {
            station.status = station.work();
            return;
        }
        if ((level.getGameTime() + station.tickOffset) % OPERATOR_CHECK_INTERVAL == 0) {
            boolean wasReady = station.operatorReady;
            station.operatorReady = station.checkOperator();
            if (wasReady && !station.operatorReady) station.onIdle();
        }
        if (!station.operatorReady) {
            station.passiveTick();
            return;
        }
        station.status = station.work();
    }

    // ---------------------------------------------------------------- salvar

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("Formed", formed);
        ListTag list = new ListTag();
        for (BlockPos pos : members) list.add(LongTag.valueOf(pos.asLong()));
        tag.put("Members", list);
        if (!rotationPorts.isEmpty()) {
            ListTag rot = new ListTag();
            for (BlockPos pos : rotationPorts) rot.add(LongTag.valueOf(pos.asLong()));
            tag.put("RotationPorts", rot);
        }
        if (!upgradePorts.isEmpty()) {
            ListTag upg = new ListTag();
            for (BlockPos pos : upgradePorts) upg.add(LongTag.valueOf(pos.asLong()));
            tag.put("UpgradePorts", upg);
        }
        if (operatorId != null) tag.putUUID("Operator", operatorId);
        if (formedModel != null) tag.put("FormedModel", formedModel.save());
        if (animatedModel != null) tag.put("AnimatedModel", animatedModel.save());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        formed = tag.getBoolean("Formed");
        members.clear();
        ListTag list = tag.getList("Members", Tag.TAG_LONG);
        for (Tag entry : list) members.add(BlockPos.of(((LongTag) entry).getAsLong()));
        rotationPorts.clear();
        for (Tag entry : tag.getList("RotationPorts", Tag.TAG_LONG)) rotationPorts.add(BlockPos.of(((LongTag) entry).getAsLong()));
        upgradePorts.clear();
        for (Tag entry : tag.getList("UpgradePorts", Tag.TAG_LONG)) upgradePorts.add(BlockPos.of(((LongTag) entry).getAsLong()));
        operatorId = tag.hasUUID("Operator") ? tag.getUUID("Operator") : null;
        status = formed ? StationStatus.NO_OPERATOR : StationStatus.NOT_FORMED;
        if (formed) {
            MultiblockDefinition def = getDefinition();
            formedModel = tag.contains("FormedModel") ? FormedModel.load(tag.getCompound("FormedModel"))
                    : (def != null ? def.formedModel() : null);
            animatedModel = tag.contains("AnimatedModel") ? AnimatedModel.load(tag.getCompound("AnimatedModel"))
                    : (def != null ? def.animatedModel() : null);
        } else {
            formedModel = null;
            animatedModel = null;
        }
    }

    // ---------------------------------------------------------------- o que vai para o cliente

    /** O cliente só precisa saber qual modelo montado e qual parte animada desenhar (o inventário vai pela tela). */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        if (formedModel != null) tag.put("FormedModel", formedModel.save());
        if (animatedModel != null) tag.put("AnimatedModel", animatedModel.save());
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        readClientData(tag);
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet, HolderLookup.Provider registries) {
        readClientData(packet.getTag());
    }

    private void readClientData(CompoundTag tag) {
        FormedModel model = tag.contains("FormedModel") ? FormedModel.load(tag.getCompound("FormedModel")) : null;
        AnimatedModel anim = tag.contains("AnimatedModel") ? AnimatedModel.load(tag.getCompound("AnimatedModel")) : null;
        boolean formedChanged = !java.util.Objects.equals(model, formedModel);
        boolean animChanged = !java.util.Objects.equals(anim, animatedModel);
        if (!formedChanged && !animChanged) return;
        formedModel = model;
        animatedModel = anim;
        cachedRenderBox = null;
        lastOcclusionTick = Long.MIN_VALUE;
        if (formedChanged && level != null && level.isClientSide) {
            requestModelDataUpdate();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
        }
    }

    /** Caixa de renderização em cache para Frustum Culling apertado sem alocar AABB por quadro. */
    public AABB getCachedAnimatedRenderBox() {
        if (cachedRenderBox != null) return cachedRenderBox;
        AnimatedModel anim = this.animatedModel;
        if (anim == null) {
            cachedRenderBox = new AABB(worldPosition);
            return cachedRenderBox;
        }
        Direction facing = getBlockState().hasProperty(StationControllerBlock.FACING)
                ? getBlockState().getValue(StationControllerBlock.FACING) : Direction.NORTH;
        Vec3 c = anim.center();
        // Aplica a mesma rotação Y da estrutura para centrar a AABB exatamente sobre a máquina montada.
        double lx = c.x - 0.5;
        double lz = c.z - 0.5;
        double wx;
        double wz;
        switch (facing) {
            case SOUTH -> { wx = -lx; wz = -lz; }
            case EAST -> { wx = -lz; wz = lx; }
            case WEST -> { wx = lz; wz = -lx; }
            default -> { wx = lx; wz = lz; }
        }
        double cx = worldPosition.getX() + 0.5 + wx;
        double cy = worldPosition.getY() + c.y;
        double cz = worldPosition.getZ() + 0.5 + wz;
        double half = Math.max(1.75, 1.85 * anim.scale());
        cachedRenderBox = new AABB(cx - half, cy - half, cz - half, cx + half, cy + half, cz + half);
        return cachedRenderBox;
    }

    /**
     * Occlusion Culling leve em cache (cliente): só recalcula a cada ~8 ticks ou se a câmera
     * se deslocar mais de 1,5 bloco, evitando raycasts todo quadro.
     */
    public boolean checkOrUpdateOccluded(long gameTime, double camX, double camY, double camZ,
                                         java.util.function.BooleanSupplier computeOccluded) {
        double dx = camX - lastOccCamX;
        double dy = camY - lastOccCamY;
        double dz = camZ - lastOccCamZ;
        boolean camMoved = Double.isNaN(lastOccCamX) || (dx * dx + dy * dy + dz * dz) > 2.25;
        long elapsed = gameTime - lastOcclusionTick;
        if (camMoved || elapsed < 0 || elapsed >= (8 + (tickOffset & 3))) {
            cachedOccluded = computeOccluded.getAsBoolean();
            lastOcclusionTick = gameTime;
            lastOccCamX = camX;
            lastOccCamY = camY;
            lastOccCamZ = camZ;
        }
        return cachedOccluded;
    }

    @Override
    public ModelData getModelData() {
        return formedModel == null ? ModelData.EMPTY : ModelData.builder().with(FORMED_MODEL, formedModel).build();
    }
}
