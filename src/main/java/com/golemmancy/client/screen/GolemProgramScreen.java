package com.golemmancy.client.screen;

import java.util.List;

import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.item.GolemPartItem;
import com.golemmancy.network.ProgramEditPayload;
import com.golemmancy.program.GolemProgram;
import com.golemmancy.program.GolemProgramMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Tela de Programação Avançada (§4.7 — Cérebro Avançado):
 * permite montar sequências no <b>Modo Simples</b> (lista de passos) ou no <b>Modo Runas</b>
 * (runas conectadas de Condição → Ação), trocando peças no Armário de Peças.
 */
public class GolemProgramScreen extends AbstractContainerScreen<GolemProgramMenu> {
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");
    private static final int VISIBLE_ROWS = 4;
    private static final int LIST_Y = 34;
    private static final int ROW_H = 21;

    private int scrollOffset;

    public GolemProgramScreen(GolemProgramMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 236;
        this.imageHeight = 222;
        this.inventoryLabelX = GolemProgramMenu.PLAYER_INV_X;
        this.inventoryLabelY = GolemProgramMenu.PLAYER_INV_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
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

        // Cabeçalho: Ligar/Pausar e Modo Simples/Runas.
        addRenderableWidget(Button.builder(
                        Component.translatable(program.isEnabled()
                                ? "golemmancy.screen.program.enabled" : "golemmancy.screen.program.paused"),
                        b -> {
                            program.setEnabled(!program.isEnabled());
                            syncAndRebuild();
                        })
                .bounds(x + 124, y + 5, 52, 14).build());

        addRenderableWidget(Button.builder(
                        Component.translatable(program.uiMode() == GolemProgram.UiMode.RUNES
                                ? "golemmancy.screen.program.mode.runes" : "golemmancy.screen.program.mode.simple"),
                        b -> {
                            program.setUiMode(program.uiMode() == GolemProgram.UiMode.SIMPLE
                                    ? GolemProgram.UiMode.RUNES : GolemProgram.UiMode.SIMPLE);
                            syncAndRebuild();
                        })
                .bounds(x + 178, y + 5, 50, 14)
                .tooltip(Tooltip.create(Component.translatable("golemmancy.screen.program.mode.tip")))
                .build());

        // Linhas visíveis de passos / runas.
        boolean runes = program.uiMode() == GolemProgram.UiMode.RUNES;
        for (int row = 0; row < VISIBLE_ROWS; row++) {
            int idx = scrollOffset + row;
            if (idx >= steps.size()) break;
            GolemProgram.Step step = steps.get(idx);
            int ry = y + LIST_Y + row * ROW_H;

            if (runes) {
                // Modo Runas: [Condição] -> [Ação] [Param] [X]
                addRenderableWidget(Button.builder(step.condition().label(), b -> {
                            step.setCondition(step.condition().next());
                            syncAndRebuild();
                        })
                        .bounds(x + 22, ry + 2, 66, 16)
                        .tooltip(Tooltip.create(Component.translatable("golemmancy.screen.program.cond.tip")))
                        .build());

                addRenderableWidget(Button.builder(step.action().label(), b -> {
                            step.setAction(step.action().next());
                            syncAndRebuild();
                        })
                        .bounds(x + 96, ry + 2, 74, 16)
                        .build());

                if (step.action().usesDuration()) {
                    addRenderableWidget(Button.builder(Component.literal(step.durationSeconds() + "s"), b -> {
                                step.cycleDuration();
                                syncAndRebuild();
                            })
                            .bounds(x + 172, ry + 2, 34, 16)
                            .tooltip(Tooltip.create(Component.translatable("golemmancy.screen.program.dur.tip")))
                            .build());
                }
            } else {
                // Modo Simples: [Ação] [Param] [▲] [▼] [X]
                addRenderableWidget(Button.builder(step.action().label(), b -> {
                            step.setAction(step.action().next());
                            syncAndRebuild();
                        })
                        .bounds(x + 22, ry + 2, 108, 16)
                        .build());

                if (step.action().usesDuration()) {
                    addRenderableWidget(Button.builder(Component.literal(step.durationSeconds() + "s"), b -> {
                                step.cycleDuration();
                                syncAndRebuild();
                            })
                            .bounds(x + 134, ry + 2, 36, 16)
                            .tooltip(Tooltip.create(Component.translatable("golemmancy.screen.program.dur.tip")))
                            .build());
                }

                final int moveIdx = idx;
                Button upBtn = addRenderableWidget(Button.builder(Component.literal("▲"), b -> {
                            if (moveIdx > 0) {
                                GolemProgram.Step s = steps.remove(moveIdx);
                                steps.add(moveIdx - 1, s);
                                syncAndRebuild();
                            }
                        })
                        .bounds(x + 174, ry + 2, 16, 16).build());
                upBtn.active = idx > 0;

                Button downBtn = addRenderableWidget(Button.builder(Component.literal("▼"), b -> {
                            if (moveIdx < steps.size() - 1) {
                                GolemProgram.Step s = steps.remove(moveIdx);
                                steps.add(moveIdx + 1, s);
                                syncAndRebuild();
                            }
                        })
                        .bounds(x + 192, ry + 2, 16, 16).build());
                downBtn.active = idx < steps.size() - 1;
            }

            final int removeIdx = idx;
            addRenderableWidget(Button.builder(Component.literal("✕"), b -> {
                        steps.remove(removeIdx);
                        program.setCurrentStep(0);
                        syncAndRebuild();
                    })
                    .bounds(x + 210, ry + 2, 18, 16).build());
        }

        // Rodapé dos controles da lista.
        int footY = y + 120;
        Button addBtn = addRenderableWidget(Button.builder(Component.translatable("golemmancy.screen.program.add"), b -> {
                    if (steps.size() < GolemProgram.MAX_STEPS) {
                        steps.add(GolemProgram.Step.createDefault());
                        scrollOffset = Math.max(0, steps.size() - VISIBLE_ROWS);
                        syncAndRebuild();
                    }
                })
                .bounds(x + 8, footY, 64, 14).build());
        addBtn.active = steps.size() < GolemProgram.MAX_STEPS;

        Button scrollUp = addRenderableWidget(Button.builder(Component.literal("▲"), b -> {
                    if (scrollOffset > 0) {
                        scrollOffset--;
                        rebuildControls();
                    }
                })
                .bounds(x + 76, footY, 18, 14).build());
        scrollUp.active = scrollOffset > 0;

        Button scrollDown = addRenderableWidget(Button.builder(Component.literal("▼"), b -> {
                    if (scrollOffset < maxScroll) {
                        scrollOffset++;
                        rebuildControls();
                    }
                })
                .bounds(x + 96, footY, 18, 14).build());
        scrollDown.active = scrollOffset < maxScroll;

        addRenderableWidget(Button.builder(Component.translatable("golemmancy.screen.program.clear"), b -> {
                    steps.clear();
                    program.setEnabled(false);
                    program.setCurrentStep(0);
                    syncAndRebuild();
                })
                .bounds(x + 172, footY, 56, 14).build());
    }

    private void syncAndRebuild() {
        if (minecraft != null && minecraft.level != null) {
            PacketDistributor.sendToServer(new ProgramEditPayload(
                    menu.containerId, menu.getProgram().save(minecraft.level.registryAccess())));
        }
        rebuildControls();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        GolemProgram program = menu.getProgram();
        boolean runes = program.uiMode() == GolemProgram.UiMode.RUNES;
        int slotX = leftPos + (runes ? 180 : 143);
        for (int row = 0; row < VISIBLE_ROWS; row++) {
            int idx = scrollOffset + row;
            if (idx >= program.steps().size()) break;
            GolemProgram.Step step = program.steps().get(idx);
            if (!step.action().usesPart()) continue;
            int slotY = topPos + LIST_Y + row * ROW_H + 1;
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
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        graphics.fill(x, y, x + imageWidth, y + imageHeight, 0xFFC6C6C6);
        graphics.fill(x, y, x + imageWidth, y + 1, 0xFFFFFFFF);
        graphics.fill(x, y, x + 1, y + imageHeight, 0xFFFFFFFF);
        graphics.fill(x, y + imageHeight - 1, x + imageWidth, y + imageHeight, 0xFF555555);
        graphics.fill(x + imageWidth - 1, y, x + imageWidth, y + imageHeight, 0xFF555555);

        // Fundo da lista de passos/runas.
        graphics.fill(x + 6, y + LIST_Y - 1, x + imageWidth - 6, y + LIST_Y + VISIBLE_ROWS * ROW_H, 0xFF2B2F36);

        GolemProgram program = menu.getProgram();
        boolean runes = program.uiMode() == GolemProgram.UiMode.RUNES;
        int slotX = x + (runes ? 180 : 143);
        for (int row = 0; row < VISIBLE_ROWS; row++) {
            int idx = scrollOffset + row;
            if (idx >= program.steps().size()) break;
            int ry = y + LIST_Y + row * ROW_H;
            int rowBg = (program.isEnabled() && idx == program.currentStep()) ? 0xFF234D2E : 0xFF363C47;
            graphics.fill(x + 8, ry + 1, x + imageWidth - 8, ry + ROW_H - 1, rowBg);

            GolemProgram.Step step = program.steps().get(idx);
            if (step.action().usesPart()) {
                int sy = ry + 1;
                graphics.blitSprite(SLOT_SPRITE, slotX, sy, 18, 18);
                if (!step.partItem().isEmpty()) {
                    graphics.renderFakeItem(step.partItem(), slotX + 1, sy + 1);
                }
            }
            if (runes && row < VISIBLE_ROWS - 1 && idx + 1 < program.steps().size()) {
                // Conector visual entre runas consecutivas.
                graphics.fill(x + 14, ry + ROW_H - 1, x + 16, ry + ROW_H + 2, 0xFF6EE7B7);
            }
        }

        // Inventário do jogador.
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                graphics.blitSprite(SLOT_SPRITE,
                        x + GolemProgramMenu.PLAYER_INV_X - 1 + col * 18,
                        y + GolemProgramMenu.PLAYER_INV_Y - 1 + row * 18, 18, 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            graphics.blitSprite(SLOT_SPRITE,
                    x + GolemProgramMenu.PLAYER_INV_X - 1 + col * 18,
                    y + GolemProgramMenu.PLAYER_INV_Y + 57, 18, 18);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawFitted(graphics, font, title, 8, 8, 114, 0x404040, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);

        GolemProgram program = menu.getProgram();
        BlockPos wardrobe = program.wardrobePos();
        Component wardrobeLine = wardrobe != null
                ? Component.translatable("golemmancy.screen.program.wardrobe", wardrobe.toShortString())
                : Component.translatable("golemmancy.screen.program.wardrobe_missing");
        ScreenText.drawFitted(graphics, font, wardrobeLine, 8, 23, imageWidth - 16,
                wardrobe != null ? 0x5B21B6 : 0x9E261B, false);

        boolean runes = program.uiMode() == GolemProgram.UiMode.RUNES;
        for (int row = 0; row < VISIBLE_ROWS; row++) {
            int idx = scrollOffset + row;
            if (idx >= program.steps().size()) break;
            int ry = LIST_Y + row * ROW_H;
            graphics.drawString(font, String.valueOf(idx + 1), 11, ry + 6, 0xE2E8F0, false);
            if (runes) {
                graphics.drawString(font, "→", 89, ry + 6, 0x93C5FD, false);
            }
        }
        if (program.steps().isEmpty()) {
            ScreenText.drawCenteredFitted(graphics, font, Component.translatable("golemmancy.screen.program.empty"),
                    imageWidth / 2, LIST_Y + 34, imageWidth - 24, 0x94A3B8, false);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        // Tooltip do slot de peça no passo EQUIP_ARM.
        GolemProgram program = menu.getProgram();
        boolean runes = program.uiMode() == GolemProgram.UiMode.RUNES;
        int slotX = leftPos + (runes ? 180 : 143);
        for (int row = 0; row < VISIBLE_ROWS; row++) {
            int idx = scrollOffset + row;
            if (idx >= program.steps().size()) break;
            GolemProgram.Step step = program.steps().get(idx);
            if (!step.action().usesPart()) continue;
            int slotY = topPos + LIST_Y + row * ROW_H + 1;
            if (mouseX >= slotX && mouseX < slotX + 18 && mouseY >= slotY && mouseY < slotY + 18) {
                if (!step.partItem().isEmpty()) {
                    graphics.renderTooltip(font, step.partItem(), mouseX, mouseY);
                } else {
                    graphics.renderTooltip(font, Component.translatable("golemmancy.screen.program.part_slot.tip"),
                            mouseX, mouseY);
                }
            }
        }
        renderTooltip(graphics, mouseX, mouseY);
    }
}
