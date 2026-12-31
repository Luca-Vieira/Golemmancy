package com.golemmancy.item;

import java.util.List;
import java.util.UUID;

import com.golemmancy.control.ControlChairBlockEntity;
import com.golemmancy.entity.BaseGolem;
import com.golemmancy.entity.WoolGolem;
import com.golemmancy.logistics.GolemConfig;
import com.golemmancy.storage.StorageInterfaceBlockEntity;
import com.golemmancy.menu.PointFilterMenu;
import com.golemmancy.registry.ModDataComponents;
import com.golemmancy.structure.StationControllerBlockEntity;
import com.golemmancy.structure.energy.ChargingStationBlockEntity;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;

/**
 * Batuta de Comando: a ferramenta das ordens simples. Tem modos ({@link BatonMode}), trocados com
 * <b>Shift + rodinha do mouse</b>.
 * <ul>
 *   <li>Qualquer modo: clique direito num golem seleciona o golem (a seleção é feita em {@link BaseGolem});
 *       <b>clique esquerdo</b> limpa a seleção (e a Batuta nunca quebra blocos nem bate).</li>
 *   <li><b>Modo rota:</b> clique num baú = ponto de <b>coleta</b>; agachado = ponto de <b>entrega</b>.
 *       O mesmo bloco não pode ser as duas coisas. Num controlador: atribui o operador.</li>
 *   <li><b>Modo filtro:</b> clique num ponto do golem (coleta ou entrega) abre o filtro daquele ponto.</li>
 *   <li><b>Golem de lã:</b> no modo rota, clicar numa interface põe o golem naquela rede; no modo
 *       altura, clicar em qualquer bloco define a altura de cruzeiro da rede dele.</li>
 * </ul>
 */
public class CommandBatonItem extends Item {
    public CommandBatonItem(Properties properties) {
        super(properties);
    }

    /**
     * Roda antes do baú abrir: assim clicar num baú com a Batuta marca o baú em vez de abrir a tela dele.
     */
    /**
     * Gira 90° (sentido horário, visto de cima) a frente de um controlador ainda não montado. A forma da
     * estrutura e o holograma do que falta acompanham a frente. Devolve false se não havia o que girar.
     */
    public static boolean rotateStructure(Level level, BlockPos pos, @javax.annotation.Nullable Player player) {
        if (!(level.getBlockEntity(pos) instanceof StationControllerBlockEntity station) || station.isFormed()) return false;
        var state = level.getBlockState(pos);
        if (!state.hasProperty(com.golemmancy.structure.StationControllerBlock.FACING)) return false;
        Direction facing = state.getValue(com.golemmancy.structure.StationControllerBlock.FACING).getClockWise();
        level.setBlock(pos, state.setValue(com.golemmancy.structure.StationControllerBlock.FACING, facing), 3);
        level.playSound(null, pos, SoundEvents.ITEM_FRAME_ROTATE_ITEM, SoundSource.BLOCKS, 0.8F, 1.0F);
        if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            station.sendProblems(serverPlayer);
            player.displayClientMessage(Component.translatable("golemmancy.message.structure_rotated",
                    Component.translatable("golemmancy.direction." + facing.getSerializedName())), true);
        }
        return true;
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;

        // Controlador ainda não montado: a Batuta gira a forma 90° (em qualquer modo).
        if (level.getBlockEntity(pos) instanceof StationControllerBlockEntity unformed && !unformed.isFormed()) {
            if (!level.isClientSide) rotateStructure(level, pos, player);
            return InteractionResult.SUCCESS;
        }

        BatonMode mode = ModDataComponents.batonMode(stack);
        if (mode == BatonMode.COPY) {
            return InteractionResult.PASS;
        }
        if (mode == BatonMode.AREA) {
            if (!level.isClientSide) markArea(stack, player, (ServerLevel) level, pos);
            return InteractionResult.SUCCESS;
        }
        if (mode == BatonMode.WAYPOINT) {
            if (!level.isClientSide) markWaypoint(stack, player, (ServerLevel) level, pos, context.getClickedFace());
            return InteractionResult.SUCCESS;
        }
        if (mode == BatonMode.PROGRAM) {
            boolean isChest = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, null) != null;
            if (!isChest) return InteractionResult.PASS;
            if (!level.isClientSide) markWardrobe(stack, player, (ServerLevel) level, pos);
            return InteractionResult.SUCCESS;
        }
        boolean chair = level.getBlockEntity(pos) instanceof ControlChairBlockEntity;
        boolean station = level.getBlockEntity(pos) instanceof StationControllerBlockEntity;
        boolean network = level.getBlockEntity(pos) instanceof StorageInterfaceBlockEntity;
        // Só reage a controladores de estrutura, cadeira de controle, interfaces e blocos com inventário, tanque ou energia.
        boolean hasContainer = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, null) != null
                || level.getCapability(Capabilities.FluidHandler.BLOCK, pos, null) != null
                || level.getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.UP) != null
                || level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, null) != null;
        if (mode != BatonMode.ALTITUDE && !chair && !station && !network && !hasContainer) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;

        UUID selected = stack.get(ModDataComponents.SELECTED_GOLEM.get());
        if (selected == null) {
            player.displayClientMessage(Component.translatable("golemmancy.message.no_golem_selected"), true);
            return InteractionResult.SUCCESS;
        }

        Entity entity = ((ServerLevel) level).getEntity(selected);
        if (!(entity instanceof BaseGolem golem)) {
            player.displayClientMessage(Component.translatable("golemmancy.message.golem_not_found"), true);
            return InteractionResult.SUCCESS;
        }

        if (chair && level.getBlockEntity(pos) instanceof ControlChairBlockEntity controlChair) {
            if (player.isShiftKeyDown()) {
                controlChair.setLinkedGolem(null);
                player.displayClientMessage(Component.translatable("golemmancy.message.chair_unlinked"), true);
                level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6F, 0.6F);
            } else {
                controlChair.setLinkedGolem(golem);
                player.displayClientMessage(Component.translatable("golemmancy.message.chair_linked",
                        golem.getDisplayName()), true);
                level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6F, 1.6F);
            }
            return InteractionResult.SUCCESS;
        }

        if (golem instanceof WoolGolem wool) {
            commandWoolGolem(player, wool, pos, pos.relative(context.getClickedFace()), level.getBlockEntity(pos), mode);
            return InteractionResult.SUCCESS;
        }
        if (mode == BatonMode.ALTITUDE) {
            player.displayClientMessage(Component.translatable("golemmancy.message.altitude_needs_wool"), true);
            return InteractionResult.SUCCESS;
        }
        if (network) {
            // Só golens de lã trabalham na rede; para os outros, a interface abre normalmente.
            return InteractionResult.PASS;
        }

        if (mode == BatonMode.FILTER) {
            openFilterAt(player, golem, pos);
            return InteractionResult.SUCCESS;
        }

        String coords = pos.toShortString();
        if (level.getBlockEntity(pos) instanceof ChargingStationBlockEntity charger) {
            assignCharger(player, golem, charger);
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof StationControllerBlockEntity controller && controller.needsOperator()) {
            assignOperator(player, golem, controller);
            return InteractionResult.SUCCESS;
        }
        boolean dropoff = player.isShiftKeyDown();
        // O mesmo bloco não pode ser coleta e entrega do mesmo golem.
        if (dropoff ? golem.hasPickupPos(pos) : golem.hasDropoffPos(pos)) {
            player.displayClientMessage(Component.translatable(dropoff ? "golemmancy.message.already_pickup"
                    : "golemmancy.message.already_dropoff").withStyle(ChatFormatting.RED), true);
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.6F, 0.6F);
            return InteractionResult.SUCCESS;
        }
        golem.setStationPos(null);
        int maxPoints = golem.getMaxRoutePoints();
        if (maxPoints <= 1) {
            if (dropoff) {
                golem.setDropoffPos(pos.immutable());
                player.displayClientMessage(Component.translatable("golemmancy.message.dropoff_set", coords), true);
            } else {
                golem.setPickupPos(pos.immutable());
                player.displayClientMessage(Component.translatable("golemmancy.message.pickup_set", coords), true);
            }
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6F, dropoff ? 0.8F : 1.2F);
            return InteractionResult.SUCCESS;
        }
        // Com cérebro (nível >= 1): suporta vários pontos; clicar num já marcado remove.
        if (dropoff) {
            if (golem.hasDropoffPos(pos)) {
                golem.removeDropoffPos(pos);
                player.displayClientMessage(Component.translatable("golemmancy.message.dropoff_removed",
                        golem.getDropoffPositions().size(), maxPoints), true);
                level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6F, 0.6F);
            } else if (golem.addDropoffPos(pos)) {
                player.displayClientMessage(Component.translatable("golemmancy.message.dropoff_added",
                        coords, golem.getDropoffPositions().size(), maxPoints), true);
                level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6F, 0.8F);
            } else {
                player.displayClientMessage(Component.translatable("golemmancy.message.route_limit_reached", maxPoints)
                        .withStyle(ChatFormatting.RED), true);
                level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.6F, 0.6F);
            }
        } else {
            if (golem.hasPickupPos(pos)) {
                golem.removePickupPos(pos);
                player.displayClientMessage(Component.translatable("golemmancy.message.pickup_removed",
                        golem.getPickupPositions().size(), maxPoints), true);
                level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6F, 0.6F);
            } else if (golem.addPickupPos(pos)) {
                player.displayClientMessage(Component.translatable("golemmancy.message.pickup_added",
                        coords, golem.getPickupPositions().size(), maxPoints), true);
                level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6F, 1.2F);
            } else {
                player.displayClientMessage(Component.translatable("golemmancy.message.route_limit_reached", maxPoints)
                        .withStyle(ChatFormatting.RED), true);
                level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.6F, 0.6F);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * Golem de lã: modo rota + interface = entra na rede; modo rota + bloco com RF (Upgrade de Energia ou
     * Porto de Estoque de Energia) = rota aérea de energia (clique = coleta, agachado = entrega);
     * modo altura + qualquer bloco = altura de cruzeiro da rede.
     */
    private static void commandWoolGolem(Player player, WoolGolem golem, BlockPos clickedPos, BlockPos clickedSpace,
                                         @javax.annotation.Nullable net.minecraft.world.level.block.entity.BlockEntity target,
                                         BatonMode mode) {
        Level level = golem.level();
        if (mode == BatonMode.ALTITUDE) {
            StorageInterfaceBlockEntity network = golem.getNetwork();
            if (network == null) {
                player.displayClientMessage(Component.translatable("golemmancy.message.wool_no_network"), true);
                return;
            }
            network.setCruiseY(clickedSpace.getY());
            player.displayClientMessage(Component.translatable("golemmancy.message.altitude_set", clickedSpace.getY(),
                    network.getBlockPos().toShortString()), true);
            level.playSound(null, clickedSpace, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6F, 2.0F);
            return;
        }
        if (target instanceof StorageInterfaceBlockEntity network && mode == BatonMode.ROUTE) {
            golem.setNetworkPos(network.getBlockPos());
            player.displayClientMessage(Component.translatable("golemmancy.message.wool_network_set",
                    golem.getDisplayName(), network.getBlockPos().toShortString()), true);
            level.playSound(null, network.getBlockPos(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6F, 1.5F);
            return;
        }
        if (target instanceof ChargingStationBlockEntity charger && mode == BatonMode.ROUTE) {
            assignCharger(player, golem, charger);
            return;
        }
        if (mode == BatonMode.ROUTE && level.getCapability(Capabilities.EnergyStorage.BLOCK, clickedPos, null) != null) {
            boolean dropoff = player.isShiftKeyDown();
            if (clickedPos.equals(dropoff ? golem.getPickupPos() : golem.getDropoffPos())) {
                player.displayClientMessage(Component.translatable(dropoff ? "golemmancy.message.already_pickup"
                        : "golemmancy.message.already_dropoff").withStyle(ChatFormatting.RED), true);
                level.playSound(null, clickedPos, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.6F, 0.6F);
                return;
            }
            golem.setNetworkPos(null);
            if (dropoff) {
                golem.setDropoffPos(clickedPos.immutable());
                player.displayClientMessage(Component.translatable("golemmancy.message.energy_dropoff_set",
                        clickedPos.toShortString()), true);
            } else {
                golem.setPickupPos(clickedPos.immutable());
                player.displayClientMessage(Component.translatable("golemmancy.message.energy_pickup_set",
                        clickedPos.toShortString()), true);
            }
            level.playSound(null, clickedPos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6F,
                    dropoff ? 0.8F : 1.2F);
            return;
        }
        player.displayClientMessage(Component.translatable("golemmancy.message.wool_only_network"), true);
    }

    /**
     * Modo área: o bloco clicado vira o centro, com o maior raio que o cérebro aguenta. Clicar de novo
     * no mesmo centro diminui o raio (e do 1 volta ao máximo). Agachado: tira a área do golem.
     */
    private static void markArea(ItemStack stack, Player player, ServerLevel level, BlockPos pos) {
        UUID selected = stack.get(ModDataComponents.SELECTED_GOLEM.get());
        if (selected == null) {
            player.displayClientMessage(Component.translatable("golemmancy.message.no_golem_selected"), true);
            return;
        }
        if (!(level.getEntity(selected) instanceof BaseGolem golem)) {
            player.displayClientMessage(Component.translatable("golemmancy.message.golem_not_found"), true);
            return;
        }
        if (golem instanceof WoolGolem) {
            player.displayClientMessage(Component.translatable("golemmancy.message.area_not_wool"), true);
            return;
        }
        if (player.isShiftKeyDown()) {
            golem.setArea(null, 0);
            player.displayClientMessage(Component.translatable("golemmancy.message.area_cleared", golem.getDisplayName()), true);
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6F, 0.6F);
            return;
        }
        int max = golem.getMaxAreaRadius();
        int radius = pos.equals(golem.getAreaCenter()) ? golem.getAreaRadius() - 1 : max;
        if (radius < 1 || radius > max) radius = max;
        golem.setStationPos(null);
        golem.setArea(pos, radius);
        int side = radius * 2 + 1;
        boolean hasAreaTool = golem.isFarmer() || golem.isLumberjack() || golem.isFieldCharger()
                || golem.isGroundCollector() || golem.isFighter()
                || golem.isWorldBlockWorker() || golem.isRancher() || golem.isBugCatcher();
        player.displayClientMessage(Component.translatable(hasAreaTool ? "golemmancy.message.area_set"
                : "golemmancy.message.area_set_no_tool", radius, side, side), true);
        level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6F, 1.0F + radius * 0.15F);
    }

    /** Modo caminho (§4.4): clique adiciona/remove um ponto de caminho (até 8); Shift + clique limpa todos. */
    private static void markWaypoint(ItemStack stack, Player player, ServerLevel level, BlockPos clicked, Direction face) {
        UUID selected = stack.get(ModDataComponents.SELECTED_GOLEM.get());
        if (selected == null) {
            player.displayClientMessage(Component.translatable("golemmancy.message.no_golem_selected"), true);
            return;
        }
        if (!(level.getEntity(selected) instanceof BaseGolem golem)) {
            player.displayClientMessage(Component.translatable("golemmancy.message.golem_not_found"), true);
            return;
        }
        if (golem instanceof WoolGolem) {
            player.displayClientMessage(Component.translatable("golemmancy.message.waypoint_not_wool"), true);
            return;
        }
        if (player.isShiftKeyDown()) {
            golem.clearWaypoints();
            player.displayClientMessage(Component.translatable("golemmancy.message.waypoints_cleared", golem.getDisplayName()), true);
            level.playSound(null, clicked, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6F, 0.6F);
            return;
        }
        BlockPos wp = level.getBlockState(clicked).getCollisionShape(level, clicked).isEmpty()
                ? clicked.immutable() : clicked.relative(face).immutable();
        if (golem.hasWaypoint(wp)) {
            golem.removeWaypoint(wp);
            player.displayClientMessage(Component.translatable("golemmancy.message.waypoint_removed",
                    golem.getWaypoints().size(), BaseGolem.MAX_WAYPOINTS), true);
            level.playSound(null, wp, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6F, 0.7F);
        } else if (golem.addWaypoint(wp)) {
            player.displayClientMessage(Component.translatable("golemmancy.message.waypoint_added",
                    wp.toShortString(), golem.getWaypoints().size(), BaseGolem.MAX_WAYPOINTS), true);
            level.playSound(null, wp, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6F, 1.3F);
        } else {
            player.displayClientMessage(Component.translatable("golemmancy.message.waypoint_limit", BaseGolem.MAX_WAYPOINTS)
                    .withStyle(ChatFormatting.RED), true);
            level.playSound(null, wp, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.6F, 0.6F);
        }
    }

    /** Modo programa (§4.7): clique num baú marca como Armário de Peças; Shift + clique limpa. */
    private static void markWardrobe(ItemStack stack, Player player, ServerLevel level, BlockPos pos) {
        UUID selected = stack.get(ModDataComponents.SELECTED_GOLEM.get());
        if (selected == null) {
            player.displayClientMessage(Component.translatable("golemmancy.message.no_golem_selected"), true);
            return;
        }
        if (!(level.getEntity(selected) instanceof BaseGolem golem)) {
            player.displayClientMessage(Component.translatable("golemmancy.message.golem_not_found"), true);
            return;
        }
        if (golem.getBrainTier() < 2) {
            player.displayClientMessage(Component.translatable("golemmancy.message.program_needs_advanced_brain"), true);
            return;
        }
        if (player.isShiftKeyDown()) {
            golem.setWardrobePos(null);
            player.displayClientMessage(Component.translatable("golemmancy.message.wardrobe_cleared",
                    golem.getDisplayName()), true);
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6F, 0.6F);
            return;
        }
        golem.setWardrobePos(pos);
        player.displayClientMessage(Component.translatable("golemmancy.message.wardrobe_set",
                golem.getDisplayName(), pos.toShortString()), true);
        level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6F, 1.5F);
    }

    /** Modo copiar (§4.6): Shift + clique num golem copia; clique normal cola no golem clicado. */
    public static void handleCopyMode(Player player, ItemStack baton, BaseGolem golem) {
        Level level = golem.level();
        if (player.isShiftKeyDown()) {
            baton.set(ModDataComponents.GOLEM_CONFIG.get(), GolemConfig.capture(golem));
            level.playSound(null, golem.blockPosition(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT,
                    SoundSource.PLAYERS, 0.7F, 1.2F);
            player.displayClientMessage(Component.translatable("golemmancy.message.config_copied", golem.getDisplayName()), true);
            return;
        }
        CustomData saved = baton.get(ModDataComponents.GOLEM_CONFIG.get());
        if (saved == null) {
            player.displayClientMessage(Component.translatable("golemmancy.message.config_empty"), true);
            return;
        }
        GolemConfig.ApplyResult result = GolemConfig.apply(saved, golem);
        level.playSound(null, golem.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(),
                SoundSource.PLAYERS, 0.7F, result.partial() ? 0.9F : 1.4F);
        player.displayClientMessage(result.partial() && result.warning() != null
                ? result.warning()
                : Component.translatable("golemmancy.message.config_pasted", golem.getDisplayName()), true);
    }

    /** Modo filtro: abre o filtro do ponto clicado (coleta ou entrega). */
    private static void openFilterAt(Player player, BaseGolem golem, BlockPos pos) {
        boolean pickup = golem.hasPickupPos(pos);
        boolean dropoff = golem.hasDropoffPos(pos);
        if (!pickup && !dropoff) {
            player.displayClientMessage(Component.translatable("golemmancy.message.not_a_point"), true);
            return;
        }
        if (player instanceof ServerPlayer serverPlayer) openFilter(serverPlayer, golem, dropoff);
    }

    /** Shift + rodinha: troca o modo da Batuta na mão principal. */
    public static void cycleMode(Player player, int direction) {
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof CommandBatonItem)) return;
        BatonMode mode = ModDataComponents.batonMode(stack).cycle(direction);
        stack.set(ModDataComponents.BATON_MODE.get(), mode.ordinal());
        player.displayClientMessage(Component.translatable("golemmancy.message.baton_mode", mode.label()), true);
        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.3F, 1.4F);
    }

    /** O nome mostra o modo: "Batuta de Comando (Rota)". */
    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(getDescriptionId(stack)).append(" (").append(ModDataComponents.batonMode(stack).label()).append(")");
    }

    private static void openFilter(ServerPlayer player, BaseGolem golem, boolean dropoff) {
        Component title = Component.translatable(dropoff ? "golemmancy.screen.filter.title.dropoff" : "golemmancy.screen.filter.title.pickup");
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new PointFilterMenu(id, inventory, golem, dropoff), title),
                buf -> {
                    buf.writeBoolean(dropoff);
                    buf.writeVarInt(golem.getFilterSize());
                });
    }

    /**
     * Clique num controlador: o golem vira o operador da estrutura.
     * Agachado: tira o golem do posto.
     */
    private static void assignOperator(Player player, BaseGolem golem, StationControllerBlockEntity controller) {
        BlockPos pos = controller.getBlockPos();
        Level level = controller.getLevel();
        if (player.isShiftKeyDown()) {
            if (golem.getUUID().equals(controller.getOperatorId())) controller.setOperator(null);
            if (pos.equals(golem.getStationPos())) golem.setStationPos(null);
            player.displayClientMessage(Component.translatable("golemmancy.message.operator_removed", golem.getDisplayName()), true);
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6F, 0.6F);
            return;
        }
        if (!controller.canOperate(golem)) {
            player.displayClientMessage(Component.translatable("golemmancy.message.cannot_operate",
                    golem.getDisplayName(), controller.getBlockState().getBlock().getName()), true);
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.6F, 0.6F);
            return;
        }
        // Um golem opera uma estrutura por vez: sai do posto antigo.
        BlockPos old = golem.getStationPos();
        if (old != null && !old.equals(pos) && level.getBlockEntity(old) instanceof StationControllerBlockEntity previous
                && golem.getUUID().equals(previous.getOperatorId())) {
            previous.setOperator(null);
        }
        // Uma estrutura tem um operador só: o anterior é dispensado.
        controller.replaceOperator(golem);
        player.displayClientMessage(Component.translatable("golemmancy.message.operator_set",
                golem.getDisplayName(), controller.getBlockState().getBlock().getName()), true);
        level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6F, 1.5F);
    }

    /** Clique numa Estação de Carregamento: marca onde o golem recarrega (agachado: volta ao automático). */
    private static void assignCharger(Player player, BaseGolem golem, ChargingStationBlockEntity charger) {
        BlockPos pos = charger.getBlockPos();
        Level level = charger.getLevel();
        if (player.isShiftKeyDown()) {
            golem.setChargerPos(null);
            player.displayClientMessage(Component.translatable("golemmancy.message.charger_cleared", golem.getDisplayName()), true);
            if (level != null) level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6F, 0.6F);
            return;
        }
        golem.setChargerPos(pos);
        player.displayClientMessage(Component.translatable("golemmancy.message.charger_set",
                golem.getDisplayName(), pos.toShortString()), true);
        if (level != null) level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6F, 1.3F);
    }

    /** Clique esquerdo com a Batuta (vem do cliente): limpa a seleção. */
    public static void clearSelection(Player player) {
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof CommandBatonItem) || !stack.has(ModDataComponents.SELECTED_GOLEM.get())) return;
        stack.remove(ModDataComponents.SELECTED_GOLEM.get());
        player.displayClientMessage(Component.translatable("golemmancy.message.selection_cleared"), true);
    }

    /** A Batuta não quebra blocos (evita quebrar um baú sem querer ao limpar a seleção). */
    @Override
    public boolean canAttackBlock(net.minecraft.world.level.block.state.BlockState state, Level level, BlockPos pos, Player player) {
        return false;
    }

    /** Brilha quando há um golem selecionado. */
    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(ModDataComponents.SELECTED_GOLEM.get());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (stack.has(ModDataComponents.SELECTED_GOLEM.get())) {
            tooltip.add(Component.translatable("item.golemmancy.command_baton.selected").withStyle(ChatFormatting.GOLD));
        }
        tooltip.add(Component.translatable("item.golemmancy.command_baton.tooltip.select").withStyle(ChatFormatting.GRAY));
        if (ModDataComponents.batonMode(stack) == BatonMode.FILTER) {
            tooltip.add(Component.translatable("item.golemmancy.command_baton.tooltip.filter").withStyle(ChatFormatting.GRAY));
        } else if (ModDataComponents.batonMode(stack) == BatonMode.AREA) {
            tooltip.add(Component.translatable("item.golemmancy.command_baton.tooltip.area").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("item.golemmancy.command_baton.tooltip.area_clear").withStyle(ChatFormatting.GRAY));
        } else if (ModDataComponents.batonMode(stack) == BatonMode.ALTITUDE) {
            tooltip.add(Component.translatable("item.golemmancy.command_baton.tooltip.altitude").withStyle(ChatFormatting.GRAY));
        } else if (ModDataComponents.batonMode(stack) == BatonMode.COPY) {
            tooltip.add(Component.translatable("item.golemmancy.command_baton.tooltip.copy").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("item.golemmancy.command_baton.tooltip.paste").withStyle(ChatFormatting.GRAY));
            CustomData saved = stack.get(ModDataComponents.GOLEM_CONFIG.get());
            if (saved != null) GolemConfig.appendSummaryTooltip(saved, tooltip);
        } else {
            tooltip.add(Component.translatable("item.golemmancy.command_baton.tooltip.pickup").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("item.golemmancy.command_baton.tooltip.dropoff").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("item.golemmancy.command_baton.tooltip.operator").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("item.golemmancy.command_baton.tooltip.network").withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("item.golemmancy.command_baton.tooltip.clear").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.golemmancy.command_baton.tooltip.mode").withStyle(ChatFormatting.DARK_GRAY));
    }
}
