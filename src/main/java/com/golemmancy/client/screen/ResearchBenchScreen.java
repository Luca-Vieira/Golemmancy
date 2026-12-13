package com.golemmancy.client.screen;

import java.util.List;

import com.golemmancy.research.ResearchBenchBlockEntity;
import com.golemmancy.research.ResearchBenchMenu;
import com.golemmancy.research.ResearchNodes;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Tela da Bancada de Pesquisa: seletor de projeto, amostras exigidas, progresso e botão Pesquisar. */
public class ResearchBenchScreen extends AbstractContainerScreen<ResearchBenchMenu> {
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");

    private Button researchButton;

    public ResearchBenchScreen(ResearchBenchMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageHeight = ResearchBenchMenu.INVENTORY_Y + 82;
        this.inventoryLabelY = ResearchBenchMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.literal("<"), b -> press(ResearchBenchMenu.BUTTON_PREV))
                .bounds(leftPos + 8, topPos + 18, 16, 16).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> press(ResearchBenchMenu.BUTTON_NEXT))
                .bounds(leftPos + 152, topPos + 18, 16, 16).build());
        researchButton = addRenderableWidget(Button.builder(
                        Component.translatable("golemmancy.screen.research.button"),
                        b -> press(ResearchBenchMenu.BUTTON_RESEARCH))
                .bounds(leftPos + 92, topPos + 57, 76, 18).build());
    }

    private void press(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (researchButton != null) {
            int state = menu.getData(ResearchBenchBlockEntity.DATA_STATE);
            researchButton.active = state == ResearchBenchBlockEntity.STATE_READY
                    || state == ResearchBenchBlockEntity.STATE_GOLEM_WORKING;
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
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

        // Caixa do projeto selecionado.
        graphics.fill(x + 26, y + 18, x + 150, y + 34, 0xFF8B8B8B);

        for (var slot : menu.slots) {
            graphics.blitSprite(SLOT_SPRITE, x + slot.x - 1, y + slot.y - 1, 18, 18);
        }

        // Ícones fantasmas das até 4 amostras exigidas logo acima dos espaços de entrada.
        ResearchNodes.Node node = ResearchNodes.byIndex(menu.getData(ResearchBenchBlockEntity.DATA_NODE));
        if (node != null) {
            List<ResearchNodes.Sample> samples = node.samples();
            for (int i = 0; i < samples.size() && i < ResearchBenchBlockEntity.SAMPLE_SLOTS; i++) {
                ItemStack stack = samples.get(i).asStack();
                int sx = x + ResearchBenchMenu.SAMPLE_X + i * ResearchBenchMenu.SAMPLE_SPACING;
                int sy = y + ResearchBenchMenu.SAMPLE_Y - 19;
                graphics.renderFakeItem(stack, sx, sy);
                graphics.renderItemDecorations(font, stack, sx, sy);
            }
        }

        // Barra de progresso abaixo dos slots de amostras e botão.
        int bx = x + 8;
        int by = y + 80;
        int bw = 160;
        int bh = 8;
        graphics.fill(bx - 1, by - 1, bx + bw + 1, by + bh + 1, 0xFF373737);
        graphics.fill(bx, by, bx + bw, by + bh, 0xFF606060);
        int progress = menu.getData(ResearchBenchBlockEntity.DATA_PROGRESS);
        int total = Math.max(1, menu.getData(ResearchBenchBlockEntity.DATA_TOTAL));
        int fill = Math.clamp((int) ((long) progress * bw / total), 0, bw);
        if (fill > 0) {
            int state = menu.getData(ResearchBenchBlockEntity.DATA_STATE);
            int color = state == ResearchBenchBlockEntity.STATE_DONE ? 0xFF2E9E44 : 0xFF3E84D4;
            graphics.fill(bx, by, bx + fill, by + bh, color);
        }
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        ResearchNodes.Node node = ResearchNodes.byIndex(menu.getData(ResearchBenchBlockEntity.DATA_NODE));
        if (node != null) {
            List<ResearchNodes.Sample> samples = node.samples();
            for (int i = 0; i < samples.size() && i < ResearchBenchBlockEntity.SAMPLE_SLOTS; i++) {
                int sx = leftPos + ResearchBenchMenu.SAMPLE_X + i * ResearchBenchMenu.SAMPLE_SPACING;
                int sy = topPos + ResearchBenchMenu.SAMPLE_Y - 19;
                if (mouseX >= sx && mouseX < sx + 16 && mouseY >= sy && mouseY < sy + 16) {
                    ResearchNodes.Sample s = samples.get(i);
                    graphics.renderTooltip(font,
                            Component.literal(s.count() + "× ").append(s.asStack().getHoverName()),
                            mouseX, mouseY);
                    return;
                }
            }
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        int state = menu.getData(ResearchBenchBlockEntity.DATA_STATE);
        Component stateLabel = stateLabel(state);
        int stateColor = stateColor(state);
        String fittedState = ScreenText.fit(font, stateLabel.getString(), 78);
        int stateX = imageWidth - 8 - font.width(fittedState);
        ScreenText.drawFitted(graphics, font, title, titleLabelX, titleLabelY,
                Math.max(40, stateX - titleLabelX - 4), 0x404040, false);
        graphics.drawString(font, fittedState, stateX, titleLabelY, stateColor, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);

        ResearchNodes.Node node = ResearchNodes.byIndex(menu.getData(ResearchBenchBlockEntity.DATA_NODE));
        if (node != null) {
            ScreenText.drawCenteredFitted(graphics, font, node.title(), 88, 22, 120, 0xFFFFFF, true);
            ScreenText.drawFitted(graphics, font, node.branch().label(), 92, 41, 76, node.branch().color(), false);
        }
    }

    private static Component stateLabel(int state) {
        return switch (state) {
            case ResearchBenchBlockEntity.STATE_LOCKED -> Component.translatable("golemmancy.screen.research.state.locked");
            case ResearchBenchBlockEntity.STATE_DONE -> Component.translatable("golemmancy.screen.research.state.done");
            case ResearchBenchBlockEntity.STATE_NEED_SAMPLES -> Component.translatable("golemmancy.screen.research.state.samples");
            case ResearchBenchBlockEntity.STATE_READY -> Component.translatable("golemmancy.screen.research.state.ready");
            case ResearchBenchBlockEntity.STATE_GOLEM_WORKING -> Component.translatable("golemmancy.screen.research.state.golem");
            default -> Component.translatable("golemmancy.screen.research.state.select");
        };
    }

    private static int stateColor(int state) {
        return switch (state) {
            case ResearchBenchBlockEntity.STATE_LOCKED -> 0xAA2222;
            case ResearchBenchBlockEntity.STATE_DONE, ResearchBenchBlockEntity.STATE_GOLEM_WORKING -> 0x2E7D32;
            case ResearchBenchBlockEntity.STATE_NEED_SAMPLES -> 0x8A6D00;
            default -> 0x2060A0;
        };
    }
}
