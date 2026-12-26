package com.golemmancy.client.screen;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.item.GolemPartItem;
import com.golemmancy.logistics.DistributionMode;
import com.golemmancy.network.ProgramEditPayload;
import com.golemmancy.program.GolemProgram;
import com.golemmancy.program.GolemProgramMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Tela de Programação Avançada (§4.7 — Cérebro Avançado) em tema <b>Steampunk</b>:
 * usa menus suspensos ({@link SteampunkDropdown}) reais para escolher Condições, Ações e
 * Parâmetros (duração, ponto de coleta/entrega/caminho #1..#8 ou modo de distribuição),
 * sempre mostrando todas as opções possíveis com hover e descrição no tooltip.
 */
public class GolemProgramScreen extends AbstractContainerScreen<GolemProgramMenu> {
    private static final int VISIBLE_ROWS = 4;
    private static final int LIST_Y = 46;
    private static final int ROW_H = 24;

    private int scrollOffset;
    @Nullable private SteampunkDropdown activeDropdown;
    @Nullable private String activeDropdownKey;

    public GolemProgramScreen(GolemProgramMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 316;
        this.imageHeight = 252;
        this.inventoryLabelX = GolemProgramMenu.PLAYER_INV_X;
        this.inventoryLabelY = GolemProgramMenu.PLAYER_INV_Y - 12;
    }

    @Override
    protected void init() {
        super.init();
        rebuildControls();
    }

    private void closeDropdown() {
        activeDropdown = null;
        activeDropdownKey = null;
    }

    private void toggleDropdown(String key, int ax, int ay, int ah, int w,
                                List<SteampunkDropdown.Option> options, int selected,
                                java.util.function.IntConsumer onSelect) {
        if (key.equals(activeDropdownKey)) {
            closeDropdown();
            rebuildControls();
            return;
        }
        activeDropdownKey = key;
        activeDropdown = new SteampunkDropdown(ax, ay, ah, w, width, height, options, selected, idx -> {
            closeDropdown();
            onSelect.accept(idx);
        });
        rebuildControls();
    }

    private void rebuildControls() {
        clearWidgets();
        int x = leftPos;
        int y = topPos;
        GolemProgram program = menu.getProgram();
        List<GolemProgram.Step> steps = program.steps();
        int maxScroll = Math.max(0, steps.size() - VISIBLE_ROWS);
        scrollOffset = Math.clamp(scrollOffset, 0, maxScroll);

        // Cabeçalho Steampunk: Voltar + Ativo/Pausado + Modo Simples/Runas
        addRenderableWidget(SteampunkButton.brass(x + 6, y + 4, 48, 15,
                Component.translatable("golemmancy.screen.program.back"),
                b -> {
                    closeDropdown();
                    if (minecraft != null && minecraft.gameMode != null) {
                        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, GolemProgramMenu.BUTTON_BACK);
                    }
                }));

        SteampunkButton toggleBtn = program.isEnabled()
                ? SteampunkButton.emerald(x + 178, y + 4, 64, 15,
                        Component.translatable("golemmancy.screen.program.enabled"),
                        b -> { closeDropdown(); program.setEnabled(false); syncAndRebuild(); })
                : SteampunkButton.copper(x + 178, y + 4, 64, 15,
                        Component.translatable("golemmancy.screen.program.paused"),
                        b -> { closeDropdown(); program.setEnabled(true); syncAndRebuild(); });
        addRenderableWidget(toggleBtn);

        boolean runes = program.uiMode() == GolemProgram.UiMode.RUNES;
        addRenderableWidget(SteampunkButton.brass(x + 245, y + 4, 64, 15,
                        Component.translatable(runes
                                ? "golemmancy.screen.program.mode.runes" : "golemmancy.screen.program.mode.simple"),
                        b -> {
                            closeDropdown();
                            program.setUiMode(runes ? GolemProgram.UiMode.SIMPLE : GolemProgram.UiMode.RUNES);
                            syncAndRebuild();
                        })
                .setSelected(runes)
                .withTooltip(Component.translatable("golemmancy.screen.program.mode.tip")));

        // Linhas visíveis de passos / runas (com selects reais e folga generosa!)
        for (int row = 0; row < VISIBLE_ROWS; row++) {
            int idx = scrollOffset + row;
            if (idx >= steps.size()) break;
            GolemProgram.Step step = steps.get(idx);
            int ry = y + LIST_Y + row * ROW_H;

            if (runes) {
                String condKey = "cond_" + idx;
                boolean condOpen = condKey.equals(activeDropdownKey);
                addRenderableWidget(SteampunkButton.brass(x + 24, ry + 4, 82, 16,
                                SteampunkDropdown.selectLabel(step.condition().label(), condOpen),
                                b -> openConditionDropdown(condKey, x + 24, ry + 4, 16, step))
                        .setSelected(condOpen)
                        .withTooltip(step.condition().description()));

                String actKey = "act_" + idx;
                boolean actOpen = actKey.equals(activeDropdownKey);
                addRenderableWidget(SteampunkButton.brass(x + 118, ry + 4, 84, 16,
                                SteampunkDropdown.selectLabel(step.action().label(), actOpen),
                                b -> openActionDropdown(actKey, x + 118, ry + 4, 16, step))
                        .setSelected(actOpen)
                        .withTooltip(step.action().description()));

                addParamControl(x + 205, ry + 4, 54, idx, step);
            } else {
                String actKey = "act_" + idx;
                boolean actOpen = actKey.equals(activeDropdownKey);
                addRenderableWidget(SteampunkButton.brass(x + 24, ry + 4, 148, 16,
                                SteampunkDropdown.selectLabel(step.action().label(), actOpen),
                                b -> openActionDropdown(actKey, x + 24, ry + 4, 16, step))
                        .setSelected(actOpen)
                        .withTooltip(step.action().description()));

                addParamControl(x + 176, ry + 4, 83, idx, step);
            }

            final int moveIdx = idx;
            SteampunkButton upBtn = SteampunkButton.brass(x + 262, ry + 4, 15, 16, Component.literal("▲"), b -> {
                if (moveIdx > 0) {
                    closeDropdown();
                    GolemProgram.Step s = steps.remove(moveIdx);
                    steps.add(moveIdx - 1, s);
                    syncAndRebuild();
                }
            });
            upBtn.active = idx > 0;
            addRenderableWidget(upBtn);

            SteampunkButton downBtn = SteampunkButton.brass(x + 278, ry + 4, 15, 16, Component.literal("▼"), b -> {
                if (moveIdx < steps.size() - 1) {
                    closeDropdown();
                    GolemProgram.Step s = steps.remove(moveIdx);
                    steps.add(moveIdx + 1, s);
                    syncAndRebuild();
                }
            });
            downBtn.active = idx < steps.size() - 1;
            addRenderableWidget(downBtn);

            final int removeIdx = idx;
            addRenderableWidget(SteampunkButton.copper(x + 294, ry + 4, 15, 16, Component.literal("✕"), b -> {
                closeDropdown();
                steps.remove(removeIdx);
                program.setCurrentStep(0);
                syncAndRebuild();
            }));
        }

        // Rodapé dos controles da lista
        int footY = y + LIST_Y + VISIBLE_ROWS * ROW_H + 5;
        SteampunkButton addBtn = SteampunkButton.emerald(x + 8, footY, 68, 15,
                Component.translatable("golemmancy.screen.program.add"), b -> {
                    if (steps.size() < GolemProgram.MAX_STEPS) {
                        closeDropdown();
                        steps.add(GolemProgram.Step.createDefault());
                        scrollOffset = Math.max(0, steps.size() - VISIBLE_ROWS);
                        syncAndRebuild();
                    }
                });
        addBtn.active = steps.size() < GolemProgram.MAX_STEPS;
        addRenderableWidget(addBtn);

        SteampunkButton scrollUp = SteampunkButton.brass(x + 80, footY, 18, 15, Component.literal("▲"), b -> {
            if (scrollOffset > 0) {
                closeDropdown();
                scrollOffset--;
                rebuildControls();
            }
        });
        scrollUp.active = scrollOffset > 0;
        addRenderableWidget(scrollUp);

        SteampunkButton scrollDown = SteampunkButton.brass(x + 100, footY, 18, 15, Component.literal("▼"), b -> {
            if (scrollOffset < maxScroll) {
                closeDropdown();
                scrollOffset++;
                rebuildControls();
            }
        });
        scrollDown.active = scrollOffset < maxScroll;
        addRenderableWidget(scrollDown);

        addRenderableWidget(SteampunkButton.copper(x + 248, footY, 60, 15,
                Component.translatable("golemmancy.screen.program.clear"), b -> {
                    closeDropdown();
                    steps.clear();
                    program.setEnabled(false);
                    program.setCurrentStep(0);
                    syncAndRebuild();
                }));
    }

    private void addParamControl(int px, int py, int pw, int idx, GolemProgram.Step step) {
        GolemProgram.ParamKind kind = step.action().paramKind();
        String pKey = "param_" + idx;
        boolean pOpen = pKey.equals(activeDropdownKey);
        switch (kind) {
            case DURATION -> addRenderableWidget(SteampunkButton.brass(px, py, pw, 16,
                            SteampunkDropdown.selectLabel(Component.literal(step.durationSeconds() + "s"), pOpen),
                            b -> openDurationDropdown(pKey, px, py, 16, step))
                    .setSelected(pOpen)
                    .withTooltip(Component.translatable("golemmancy.screen.program.dur.tip")));
            case PICKUP_INDEX, DROPOFF_INDEX, WAYPOINT_INDEX -> {
                Component lbl = Component.literal("#" + (step.targetIndex() + 1));
                addRenderableWidget(SteampunkButton.brass(px, py, pw, 16,
                                SteampunkDropdown.selectLabel(lbl, pOpen),
                                b -> openPointDropdown(pKey, px, py, 16, step, kind))
                        .setSelected(pOpen)
                        .withTooltip(Component.translatable("golemmancy.screen.program.point.tip")));
            }
            case DISTRIBUTION -> {
                Component lbl = DistributionMode.byId(step.targetIndex()).label();
                addRenderableWidget(SteampunkButton.brass(px, py, pw, 16,
                                SteampunkDropdown.selectLabel(lbl, pOpen),
                                b -> openDistributionDropdown(pKey, px, py, 16, step))
                        .setSelected(pOpen)
                        .withTooltip(Component.translatable("golemmancy.screen.program.dist.tip")));
            }
            default -> {
                // PART é desenhado como slot dourado clicável em renderBg; NONE não precisa de controle extra.
            }
        }
    }

    private void openConditionDropdown(String key, int ax, int ay, int ah, GolemProgram.Step step) {
        GolemProgram.RuneCondition[] all = GolemProgram.RuneCondition.values();
        List<SteampunkDropdown.Option> opts = new ArrayList<>(all.length);
        for (GolemProgram.RuneCondition c : all) {
            opts.add(new SteampunkDropdown.Option(c.label(), c.description()));
        }
        toggleDropdown(key, ax, ay, ah, 134, opts, step.condition().ordinal(), i -> {
            step.setCondition(all[i]);
            syncAndRebuild();
        });
    }

    private void openActionDropdown(String key, int ax, int ay, int ah, GolemProgram.Step step) {
        GolemProgram.StepAction[] all = GolemProgram.StepAction.values();
        List<SteampunkDropdown.Option> opts = new ArrayList<>(all.length);
        for (GolemProgram.StepAction a : all) {
            opts.add(new SteampunkDropdown.Option(a.label(), a.description()));
        }
        toggleDropdown(key, ax, ay, ah, 148, opts, step.action().ordinal(), i -> {
            step.setAction(all[i]);
            syncAndRebuild();
        });
    }

    private void openDurationDropdown(String key, int ax, int ay, int ah, GolemProgram.Step step) {
        int[] durs = GolemProgram.DURATION_OPTIONS;
        List<SteampunkDropdown.Option> opts = new ArrayList<>(durs.length);
        int selected = 0;
        for (int i = 0; i < durs.length; i++) {
            if (durs[i] == step.durationSeconds()) selected = i;
            opts.add(new SteampunkDropdown.Option(
                    Component.literal(durs[i] + "s"),
                    Component.translatable("golemmancy.screen.program.dur_opt.desc", durs[i])));
        }
        toggleDropdown(key, ax, ay, ah, 96, opts, selected, i -> {
            step.setDurationSeconds(durs[i]);
            syncAndRebuild();
        });
    }

    private void openPointDropdown(String key, int ax, int ay, int ah, GolemProgram.Step step,
                                   GolemProgram.ParamKind kind) {
        int available = switch (kind) {
            case PICKUP_INDEX -> menu.getPickupCount();
            case DROPOFF_INDEX -> menu.getDropoffCount();
            default -> menu.getWaypointCount();
        };
        String kindKey = switch (kind) {
            case PICKUP_INDEX -> "golemmancy.screen.program.point.pickup";
            case DROPOFF_INDEX -> "golemmancy.screen.program.point.dropoff";
            default -> "golemmancy.screen.program.point.waypoint";
        };
        int count = Math.max(4, Math.min(GolemProgram.MAX_POINT_INDEX, Math.max(available, step.targetIndex() + 1)));
        List<SteampunkDropdown.Option> opts = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            boolean configured = i < available;
            Component label = Component.translatable(kindKey, i + 1);
            Component desc = Component.translatable(configured
                    ? "golemmancy.screen.program.point.set"
                    : "golemmancy.screen.program.point.unset", i + 1);
            opts.add(new SteampunkDropdown.Option(label, desc));
        }
        toggleDropdown(key, ax, ay, ah, 118, opts, step.targetIndex(), i -> {
            step.setTargetIndex(i);
            syncAndRebuild();
        });
    }

    private void openDistributionDropdown(String key, int ax, int ay, int ah, GolemProgram.Step step) {
        DistributionMode[] modes = DistributionMode.values();
        List<SteampunkDropdown.Option> opts = new ArrayList<>(modes.length);
        for (DistributionMode m : modes) {
            opts.add(new SteampunkDropdown.Option(m.label(), null));
        }
        toggleDropdown(key, ax, ay, ah, 116, opts, Math.clamp(step.targetIndex(), 0, modes.length - 1), i -> {
            step.setTargetIndex(i);
            syncAndRebuild();
        });
    }

    private void syncAndRebuild() {
        if (minecraft != null && minecraft.level != null) {
            PacketDistributor.sendToServer(new ProgramEditPayload(
                    menu.containerId, menu.getProgram().save(minecraft.level.registryAccess())));
        }
        rebuildControls();
    }

    private int partSlotX(boolean runes) {
        return leftPos + (runes ? 222 : 206);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (activeDropdown != null) {
            if (activeDropdown.mouseClicked(mouseX, mouseY, button)) {
                return true;
            }
            // Clicou fora do dropdown: fecha antes de passar o clique adiante (ou consome para fechar limpo).
            closeDropdown();
            rebuildControls();
            return true;
        }

        GolemProgram program = menu.getProgram();
        boolean runes = program.uiMode() == GolemProgram.UiMode.RUNES;
        int slotX = partSlotX(runes);
        for (int row = 0; row < VISIBLE_ROWS; row++) {
            int idx = scrollOffset + row;
            if (idx >= program.steps().size()) break;
            GolemProgram.Step step = program.steps().get(idx);
            if (!step.action().usesPart()) continue;
            int slotY = topPos + LIST_Y + row * ROW_H + 2;
            if (mouseX >= slotX && mouseX < slotX + 18 && mouseY >= slotY && mouseY < slotY + 18) {
                ItemStack carried = menu.getCarried();
                if (carried.isEmpty()) {
                    step.setPartItem(ItemStack.EMPTY);
                } else if (carried.getItem() instanceof GolemPartItem part && part.getSlot() == PartSlot.ARMS) {
                    step.setPartItem(carried);
                }
                syncAndRebuild();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (activeDropdown != null && activeDropdown.mouseScrolled(mouseX, mouseY, scrollY)) {
            return true;
        }
        int maxScroll = Math.max(0, menu.getProgram().steps().size() - VISIBLE_ROWS);
        if (maxScroll > 0 && mouseY >= topPos + LIST_Y && mouseY <= topPos + LIST_Y + VISIBLE_ROWS * ROW_H) {
            scrollOffset = Math.clamp(scrollOffset + (scrollY > 0 ? -1 : 1), 0, maxScroll);
            rebuildControls();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        SteampunkUi.drawPanel(graphics, x, y, imageWidth, imageHeight, 21);

        // Caixa rebaixada da lista de passos / runas
        SteampunkUi.drawInsetBox(graphics, x + 6, y + LIST_Y - 1, imageWidth - 12, VISIBLE_ROWS * ROW_H + 2);

        GolemProgram program = menu.getProgram();
        boolean runes = program.uiMode() == GolemProgram.UiMode.RUNES;
        int slotX = partSlotX(runes);
        for (int row = 0; row < VISIBLE_ROWS; row++) {
            int idx = scrollOffset + row;
            if (idx >= program.steps().size()) break;
            int ry = y + LIST_Y + row * ROW_H;
            boolean activeRow = program.isEnabled() && idx == program.currentStep();
            int rowTop = activeRow ? 0xFF285531 : 0xFF332B25;
            int rowBot = activeRow ? 0xFF1D3E24 : 0xFF28211D;
            graphics.fillGradient(x + 8, ry + 1, x + imageWidth - 8, ry + ROW_H - 1, rowTop, rowBot);
            if (activeRow) {
                graphics.renderOutline(x + 8, ry + 1, imageWidth - 16, ROW_H - 2, SteampunkUi.TEXT_OK);
            }

            GolemProgram.Step step = program.steps().get(idx);
            if (step.action().usesPart()) {
                SteampunkUi.drawGoldSlot(graphics, slotX, ry + 3);
                if (!step.partItem().isEmpty()) {
                    graphics.renderItem(step.partItem(), slotX + 1, ry + 4);
                }
            }
            if (runes) {
                // Conector metálico dourado entre Condição → Ação
                graphics.fill(x + 106, ry + 11, x + 118, ry + 13, SteampunkUi.BG_FRAME_HIGHLIGHT);
                graphics.drawString(font, "▸", x + 111, ry + 8, SteampunkUi.TEXT_TITLE, false);
                if (row + 1 < VISIBLE_ROWS && idx + 1 < program.steps().size()) {
                    graphics.fill(x + 14, ry + ROW_H - 1, x + 16, ry + ROW_H + 2, SteampunkUi.BG_FRAME_BRASS);
                }
            }
        }

        // Slots Steampunk do inventário do jogador
        for (var slot : menu.slots) {
            SteampunkUi.drawSlot(graphics, x + slot.x - 1, y + slot.y - 1);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        GolemProgram program = menu.getProgram();
        Component titleText = Component.translatable("golemmancy.screen.program.title", menu.getGolemName());
        ScreenText.drawFitted(graphics, font, titleText, 58, 8, 116, SteampunkUi.TEXT_TITLE, true);

        // Linha 2: Armário de Peças + resumo dos pontos atribuídos com a Batuta (folga total!)
        BlockPos wardrobe = program.wardrobePos();
        Component wardrobeLine = wardrobe != null
                ? Component.translatable("golemmancy.screen.program.wardrobe", wardrobe.toShortString())
                : Component.translatable("golemmancy.screen.program.wardrobe_missing");
        ScreenText.drawFitted(graphics, font, wardrobeLine, 8, 28, 186,
                wardrobe != null ? SteampunkUi.TEXT_INFO : SteampunkUi.TEXT_WARN, false);

        Component summary = Component.translatable("golemmancy.screen.program.points_summary",
                menu.getPickupCount(), menu.getDropoffCount(), menu.getWaypointCount());
        ScreenText.drawFitted(graphics, font, summary, 200, 28, 108, SteampunkUi.TEXT_MUTED, false);

        // Números dos passos (#1..#12)
        for (int row = 0; row < VISIBLE_ROWS; row++) {
            int idx = scrollOffset + row;
            if (idx >= program.steps().size()) break;
            int ry = LIST_Y + row * ROW_H;
            int numColor = (program.isEnabled() && idx == program.currentStep())
                    ? SteampunkUi.TEXT_OK : SteampunkUi.TEXT_ACCENT;
            graphics.drawString(font, (idx + 1) + ".", 9, ry + 8, numColor, false);
        }

        if (program.steps().isEmpty()) {
            ScreenText.drawCenteredFitted(graphics, font,
                    Component.translatable("golemmancy.screen.program.empty"),
                    imageWidth / 2, LIST_Y + 42, imageWidth - 28, SteampunkUi.TEXT_MUTED, false);
        }

        int footY = LIST_Y + VISIBLE_ROWS * ROW_H + 9;
        String countText = program.steps().size() + "/" + GolemProgram.MAX_STEPS;
        graphics.drawString(font, countText, 124, footY, SteampunkUi.TEXT_MUTED, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, SteampunkUi.TEXT_MUTED, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);

        if (activeDropdown != null) {
            activeDropdown.render(graphics, font, mouseX, mouseY);
            return;
        }

        // Tooltip do slot de peça de braço
        GolemProgram program = menu.getProgram();
        boolean runes = program.uiMode() == GolemProgram.UiMode.RUNES;
        int slotX = partSlotX(runes);
        for (int row = 0; row < VISIBLE_ROWS; row++) {
            int idx = scrollOffset + row;
            if (idx >= program.steps().size()) break;
            GolemProgram.Step step = program.steps().get(idx);
            if (!step.action().usesPart()) continue;
            int slotY = topPos + LIST_Y + row * ROW_H + 2;
            if (mouseX >= slotX && mouseX < slotX + 18 && mouseY >= slotY && mouseY < slotY + 18) {
                List<Component> tip = new ArrayList<>();
                if (!step.partItem().isEmpty()) {
                    tip.add(step.partItem().getHoverName());
                }
                tip.add(Component.translatable("golemmancy.screen.program.part_slot.tip"));
                graphics.renderComponentTooltip(font, tip, mouseX, mouseY);
                return;
            }
        }
        renderTooltip(graphics, mouseX, mouseY);
    }
}
