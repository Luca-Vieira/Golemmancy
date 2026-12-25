package com.golemmancy.client.screen;

import java.util.List;

import org.lwjgl.glfw.GLFW;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.entity.WoolGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.menu.GolemPartsMenu;
import com.golemmancy.network.GolemSettingsPayload;
import com.golemmancy.registry.ModItems;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Tela de peças: o golem no retrato à esquerda, os encaixes em volta, status abaixo dos corações,
 * campo para renomear o golem e faixa inferior de controles (modo de distribuição e bloco de caminho).
 */
public class GolemPartsScreen extends AbstractContainerScreen<GolemPartsMenu> {
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");
    private static final int TEXT_COLOR = 0x404040;
    private static final int NAME_BOX_X = 8;
    private static final int NAME_BOX_Y = 87;
    private static final int NAME_BOX_W = 132;
    private static final int NAME_BTN_X = 142;
    private static final int NAME_BTN_W = 26;
    private static final int DIST_BTN_X = 8;
    private static final int DIST_BTN_Y = 105;
    private static final int DIST_BTN_W = 76;
    private static final int PATH_BTN_X = 86;
    private static final int PATH_BTN_Y = 105;
    private static final int PATH_BTN_W = 46;
    private static final int PROG_BTN_X = 134;
    private static final int PROG_BTN_Y = 105;
    private static final int PROG_BTN_W = 34;
    private static final int CTRL_BTN_H = 14;

    private float xMouse;
    private float yMouse;
    private EditBox nameBox;
    private Button saveNameButton;
    private Button distButton;
    private Button pathButton;
    private Button progButton;

    public GolemPartsScreen(GolemPartsMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageHeight = 221;
        this.inventoryLabelY = 125;
    }

    @Override
    protected void init() {
        super.init();
        this.nameBox = new EditBox(this.font, this.leftPos + NAME_BOX_X, this.topPos + NAME_BOX_Y,
                NAME_BOX_W, CTRL_BTN_H, Component.translatable("golemmancy.screen.parts.name_label"));
        this.nameBox.setMaxLength(BaseGolem.MAX_NAME_LENGTH);
        this.nameBox.setHint(Component.translatable("golemmancy.screen.parts.name_hint").withStyle(ChatFormatting.DARK_GRAY));
        BaseGolem golem = this.menu.getGolem();
        if (golem != null && golem.hasCustomName()) {
            this.nameBox.setValue(golem.getCustomName().getString());
        }
        addRenderableWidget(this.nameBox);

        this.saveNameButton = addRenderableWidget(Button.builder(
                Component.translatable("golemmancy.screen.parts.name_ok"),
                btn -> sendNameUpdate())
                .bounds(this.leftPos + NAME_BTN_X, this.topPos + NAME_BOX_Y, NAME_BTN_W, CTRL_BTN_H).build());

        this.distButton = addRenderableWidget(Button.builder(Component.empty(), btn -> {
            BaseGolem g = this.menu.getGolem();
            int action = (g != null && g.getDistributionMode() == com.golemmancy.logistics.DistributionMode.PERCENTAGE
                    && net.minecraft.client.gui.screens.Screen.hasShiftDown())
                    ? GolemSettingsPayload.ACTION_CYCLE_PERCENT_PROFILE
                    : GolemSettingsPayload.ACTION_CYCLE_DISTRIBUTION;
            PacketDistributor.sendToServer(new GolemSettingsPayload(this.menu.containerId, action, ""));
        }).bounds(this.leftPos + DIST_BTN_X, this.topPos + DIST_BTN_Y, DIST_BTN_W, CTRL_BTN_H)
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(
                        Component.translatable("golemmancy.screen.parts.dist.tip")))
                .build());

        this.pathButton = addRenderableWidget(Button.builder(Component.empty(), btn -> {
            ItemStack carried = this.menu.getCarried();
            String blockId = "";
            if (carried.getItem() instanceof BlockItem blockItem) {
                blockId = BuiltInRegistries.BLOCK.getKey(blockItem.getBlock()).toString();
            }
            PacketDistributor.sendToServer(new GolemSettingsPayload(
                    this.menu.containerId, GolemSettingsPayload.ACTION_SET_PATH_BLOCK, blockId));
        }).bounds(this.leftPos + PATH_BTN_X, this.topPos + PATH_BTN_Y, PATH_BTN_W, CTRL_BTN_H).build());

        this.progButton = addRenderableWidget(Button.builder(
                        Component.translatable("golemmancy.screen.parts.program"), btn -> {
                            PacketDistributor.sendToServer(new GolemSettingsPayload(
                                    this.menu.containerId, GolemSettingsPayload.ACTION_OPEN_PROGRAM, ""));
                        })
                .bounds(this.leftPos + PROG_BTN_X, this.topPos + PROG_BTN_Y, PROG_BTN_W, CTRL_BTN_H)
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(
                        Component.translatable("golemmancy.screen.parts.program.tip")))
                .build());
    }

    private void sendNameUpdate() {
        if (this.nameBox == null) return;
        PacketDistributor.sendToServer(new GolemSettingsPayload(
                this.menu.containerId, GolemSettingsPayload.ACTION_SET_NAME, this.nameBox.getValue()));
        this.nameBox.setFocused(false);
        setFocused(null);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.nameBox != null && this.nameBox.isFocused()) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                this.nameBox.setFocused(false);
                setFocused(null);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                sendNameUpdate();
                return true;
            }
            // Evita que a tecla do inventário (E) feche a tela enquanto o jogador está digitando o nome.
            this.nameBox.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        boolean handled = super.mouseClicked(mouseX, mouseY, button);
        if (this.nameBox != null && !this.nameBox.isMouseOver(mouseX, mouseY)) {
            this.nameBox.setFocused(false);
        }
        return handled;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.xMouse = mouseX;
        this.yMouse = mouseY;
        updateControlButtons();
        super.render(graphics, mouseX, mouseY, partialTick);

        // Se houver bloco de caminho definido, desenha um mini-ícone limpo dentro do botão de caminho.
        BaseGolem golem = this.menu.getGolem();
        if (golem != null && this.pathButton != null) {
            Block pathBlock = golem.getPathBlock();
            if (pathBlock != null) {
                ItemStack icon = new ItemStack(pathBlock);
                if (!icon.isEmpty()) {
                    graphics.pose().pushPose();
                    graphics.pose().translate(this.leftPos + PATH_BTN_X + 3, this.topPos + PATH_BTN_Y + 1, 0);
                    graphics.pose().scale(0.75F, 0.75F, 1.0F);
                    graphics.renderFakeItem(icon, 0, 0);
                    graphics.pose().popPose();
                }
            }
        }
        renderTooltip(graphics, mouseX, mouseY);
    }

    private void updateControlButtons() {
        BaseGolem golem = this.menu.getGolem();
        if (golem == null) return;
        if (this.distButton != null) {
            Component distLabel = golem.getDistributionMode() == com.golemmancy.logistics.DistributionMode.PERCENTAGE
                    ? Component.literal(golem.getPercentProfileLabel())
                    : golem.getDistributionMode().label();
            Component distText = Component.translatable("golemmancy.screen.parts.dist", distLabel);
            this.distButton.setMessage(Component.literal(ScreenText.fit(this.font, distText.getString(), DIST_BTN_W - 8)));
        }
        if (this.pathButton != null) {
            Block pathBlock = golem.getPathBlock();
            if (pathBlock != null) {
                String name = ScreenText.fit(this.font, pathBlock.getName().getString(), PATH_BTN_W - 20);
                this.pathButton.setMessage(Component.literal("   " + name));
            } else {
                String none = ScreenText.fit(this.font,
                        Component.translatable("golemmancy.screen.parts.path_none").getString(), PATH_BTN_W - 8);
                this.pathButton.setMessage(Component.literal(none));
            }
        }
        if (this.progButton != null) {
            this.progButton.active = golem.getBrainTier() >= 2;
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        // Painel padrão vanilla (com folga extra para status, campo de nome e controles abaixo do retrato).
        graphics.fill(x, y, x + this.imageWidth, y + this.imageHeight, 0xFFC6C6C6);
        graphics.fill(x, y, x + this.imageWidth, y + 1, 0xFFFFFFFF);
        graphics.fill(x, y, x + 1, y + this.imageHeight, 0xFFFFFFFF);
        graphics.fill(x, y + this.imageHeight - 1, x + this.imageWidth, y + this.imageHeight, 0xFF555555);
        graphics.fill(x + this.imageWidth - 1, y, x + this.imageWidth, y + this.imageHeight, 0xFF555555);

        // Retrato escuro do golem com borda embutida.
        int px1 = x + 26, py1 = y + 17, px2 = x + 78, py2 = y + 71;
        graphics.fill(px1 - 1, py1 - 1, px2 + 1, py2 + 1, 0xFF373737);
        graphics.fill(px1, py1 + (py2 - py1), px2 + 1, py2 + 1, 0xFFFFFFFF);
        graphics.fill(px2, py1, px2 + 1, py2 + 1, 0xFFFFFFFF);
        graphics.fill(px1, py1, px2, py2, 0xFF000000);

        for (Slot slot : this.menu.slots) {
            int sx = x + slot.x;
            int sy = y + slot.y;
            graphics.blitSprite(SLOT_SPRITE, sx - 1, sy - 1, 18, 18);
            if (slot instanceof GolemPartsMenu.PartSlotSlot partSlot && !slot.hasItem()) {
                // Encaixe vazio: mostra uma peça "fantasma" bem clarinha, para indicar o que vai ali.
                graphics.renderFakeItem(ghostFor(partSlot.getPartSlot()), sx, sy);
                graphics.pose().pushPose();
                graphics.pose().translate(0, 0, 200);
                graphics.fill(sx, sy, sx + 16, sy + 16, 0xB08B8B8B);
                graphics.pose().popPose();
            }
        }

        BaseGolem golem = this.menu.getGolem();
        if (golem != null) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, x + 26, y + 18, x + 78, y + 70,
                    22, 0.25F, this.xMouse, this.yMouse, golem);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        BaseGolem golem = this.menu.getGolem();
        Component headerTitle = golem != null ? golem.getDisplayName() : this.title;

        // Rótulo "Carga" em cima do encaixe da carga (canto superior direito) e título limitado para não encostar.
        Component cargo = Component.translatable("golemmancy.screen.parts.cargo");
        int cargoX = GolemPartsMenu.CARRIED_X + 17 - this.font.width(cargo);
        ScreenText.drawFitted(graphics, this.font, headerTitle, this.titleLabelX, this.titleLabelY,
                Math.max(40, cargoX - this.titleLabelX - 4), TEXT_COLOR, false);
        graphics.drawString(this.font, cargo, cargoX, this.titleLabelY, TEXT_COLOR, false);
        graphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, TEXT_COLOR, false);

        if (golem == null) return;

        // Status alinhados abaixo da fileira de encaixes de coração (que termina em y=35).
        int textX = 82;
        int maxStatW = this.imageWidth - 8 - textX;
        int textY = 39;
        int step = 9;
        Component brain = golem.hasBrain()
                ? Component.translatable("golemmancy.screen.parts.brain_ok")
                : Component.translatable("golemmancy.screen.parts.brain_missing");
        ScreenText.drawFitted(graphics, this.font, brain, textX, textY, maxStatW, golem.hasBrain() ? TEXT_COLOR : 0xAA2222, false);
        Component wind = golem.isWoundDown()
                ? Component.translatable("golemmancy.screen.parts.wind_empty")
                : Component.translatable("golemmancy.screen.parts.wind", golem.getWindPercent());
        ScreenText.drawFitted(graphics, this.font, wind, textX, textY + step, maxStatW, golem.isWoundDown() ? 0xAA2222 : TEXT_COLOR, false);
        ScreenText.drawFitted(graphics, this.font, Component.translatable("golemmancy.screen.parts.health",
                        (int) Math.ceil(golem.getHealth()), (int) Math.ceil(golem.getMaxHealth())),
                textX, textY + step * 2, maxStatW, TEXT_COLOR, false);
        ScreenText.drawFitted(graphics, this.font, Component.translatable("golemmancy.screen.parts.carry", golem.getCarryCapacity()),
                textX, textY + step * 3, maxStatW, TEXT_COLOR, false);
        ScreenText.drawFitted(graphics, this.font, Component.translatable("golemmancy.screen.parts.armor", golem.getArmorValue()),
                textX, textY + step * 4, maxStatW, TEXT_COLOR, false);

        // Selo de buff (ex.: ★ Supervigoroso / ★ Vigoroso) ou líquido carregado logo abaixo do retrato do golem.
        if (golem.getBoostTier() >= 2) {
            Component boost = Component.translatable("golemmancy.screen.parts.boost_supervigorous");
            ScreenText.drawCenteredFitted(graphics, this.font, boost, 52, 75, 72, 0x2E7D32, false);
        } else if (golem.getBoostTier() >= 1) {
            Component boost = Component.translatable("golemmancy.screen.parts.boost_vigorous");
            ScreenText.drawCenteredFitted(graphics, this.font, boost, 52, 75, 72, 0x9E6B00, false);
        } else if (golem instanceof WoolGolem wool && wool.isCarryingEnergy()) {
            Component rfText = Component.translatable("golemmancy.screen.parts.energy",
                    wool.getCarriedEnergy(), wool.getEnergyCapacity());
            ScreenText.drawFitted(graphics, this.font, rfText, 8, 75, 72, 0xB82E22, false);
        } else if (golem.isCarryingFluid()) {
            var fluid = golem.getCarriedFluid();
            Component fluidText = Component.translatable("golemmancy.screen.parts.fluid",
                    fluid.getHoverName(), fluid.getAmount());
            ScreenText.drawFitted(graphics, this.font, fluidText, 8, 75, 72, 0x206890, false);
        }
    }

    /** Ao passar o mouse num encaixe vazio ou nos botões de controle, explica o que faz. */
    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        BaseGolem golem = this.menu.getGolem();
        if (golem != null && this.saveNameButton != null && this.saveNameButton.isMouseOver(mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.translatable("golemmancy.screen.parts.name_tooltip_title").withStyle(ChatFormatting.GOLD),
                    Component.translatable("golemmancy.screen.parts.name_tooltip_hint").withStyle(ChatFormatting.GRAY)
            ), mouseX, mouseY);
            return;
        }
        if (golem != null && this.distButton != null && this.distButton.isMouseOver(mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.translatable("golemmancy.screen.parts.dist_tooltip_title",
                            golem.getDistributionMode().label()).withStyle(ChatFormatting.GOLD),
                    Component.translatable("golemmancy.screen.parts.dist_tooltip_hint",
                            golem.getMaxRoutePoints()).withStyle(ChatFormatting.GRAY)
            ), mouseX, mouseY);
            return;
        }
        if (golem != null && this.pathButton != null && this.pathButton.isMouseOver(mouseX, mouseY)) {
            Block pathBlock = golem.getPathBlock();
            Component current = pathBlock != null ? pathBlock.getName()
                    : Component.translatable("golemmancy.screen.parts.path_none");
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.translatable("golemmancy.screen.parts.path_tooltip_title", current).withStyle(ChatFormatting.AQUA),
                    Component.translatable("golemmancy.screen.parts.path_tooltip_hint").withStyle(ChatFormatting.GRAY)
            ), mouseX, mouseY);
            return;
        }
        if (this.menu.getCarried().isEmpty() && this.hoveredSlot instanceof GolemPartsMenu.PartSlotSlot partSlot
                && !partSlot.hasItem()) {
            graphics.renderTooltip(this.font, partSlot.getPartSlot().displayName(), mouseX, mouseY);
            return;
        }
        if (this.menu.getCarried().isEmpty() && this.hoveredSlot instanceof GolemPartsMenu.CarriedSlot carried
                && !carried.hasItem()) {
            graphics.renderTooltip(this.font, Component.translatable("golemmancy.screen.parts.cargo_hint"), mouseX, mouseY);
            return;
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }

    private static ItemStack ghostFor(PartSlot slot) {
        return switch (slot) {
            case HEAD -> new ItemStack(ModItems.STRAW_HAT.get());
            case ARMS -> new ItemStack(ModItems.BASKET.get());
            case CORE -> new ItemStack(ModItems.ARMOR_PLATE.get());
            case LEGS -> new ItemStack(ModItems.WHEEL_LEGS.get());
        };
    }
}
