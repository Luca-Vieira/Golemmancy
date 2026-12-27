package com.golemmancy.client.screen;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import org.lwjgl.glfw.GLFW;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.entity.WoolGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.logistics.DistributionMode;
import com.golemmancy.menu.GolemPartsMenu;
import com.golemmancy.network.GolemSettingsPayload;
import com.golemmancy.registry.ModItems;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Tela de peças do golem em tema <b>Steampunk</b> 100% por código:
 * retrato do golem, encaixes dourados de peças, status, campo de nome,
 * menu suspenso ({@link SteampunkDropdown}) de distribuição/porcentagem, bloco de caminho e botão Prog.
 */
public class GolemPartsScreen extends AbstractContainerScreen<GolemPartsMenu> {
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
    private SteampunkButton saveNameButton;
    private SteampunkButton distButton;
    private SteampunkButton pathButton;
    private SteampunkButton progButton;
    @Nullable private SteampunkDropdown distDropdown;

    public GolemPartsScreen(GolemPartsMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 182;
        this.imageHeight = 221;
        this.inventoryLabelY = 125;
    }

    @Override
    protected void init() {
        super.init();
        this.distDropdown = null;
        this.nameBox = new EditBox(this.font, this.leftPos + NAME_BOX_X, this.topPos + NAME_BOX_Y,
                NAME_BOX_W, CTRL_BTN_H, Component.translatable("golemmancy.screen.parts.name_label"));
        this.nameBox.setMaxLength(BaseGolem.MAX_NAME_LENGTH);
        this.nameBox.setHint(Component.translatable("golemmancy.screen.parts.name_hint").withStyle(ChatFormatting.DARK_GRAY));
        BaseGolem golem = this.menu.getGolem();
        if (golem != null && golem.hasCustomName()) {
            this.nameBox.setValue(golem.getCustomName().getString());
        }
        addRenderableWidget(this.nameBox);

        this.saveNameButton = addRenderableWidget(SteampunkButton.emerald(
                this.leftPos + NAME_BTN_X, this.topPos + NAME_BOX_Y, NAME_BTN_W, CTRL_BTN_H,
                Component.translatable("golemmancy.screen.parts.name_ok"),
                btn -> sendNameUpdate()));

        this.distButton = addRenderableWidget(SteampunkButton.brass(
                this.leftPos + DIST_BTN_X, this.topPos + DIST_BTN_Y, DIST_BTN_W, CTRL_BTN_H,
                Component.empty(),
                btn -> toggleDistributionDropdown()));

        this.pathButton = addRenderableWidget(SteampunkButton.brass(
                this.leftPos + PATH_BTN_X, this.topPos + PATH_BTN_Y, PATH_BTN_W, CTRL_BTN_H,
                Component.empty(),
                btn -> {
                    this.distDropdown = null;
                    ItemStack carried = this.menu.getCarried();
                    String blockId = "";
                    if (carried.getItem() instanceof BlockItem blockItem) {
                        blockId = BuiltInRegistries.BLOCK.getKey(blockItem.getBlock()).toString();
                    }
                    PacketDistributor.sendToServer(new GolemSettingsPayload(
                            this.menu.containerId, GolemSettingsPayload.ACTION_SET_PATH_BLOCK, blockId));
                }));

        this.progButton = addRenderableWidget(SteampunkButton.brass(
                this.leftPos + PROG_BTN_X, this.topPos + PROG_BTN_Y, PROG_BTN_W, CTRL_BTN_H,
                Component.translatable("golemmancy.screen.parts.program"),
                btn -> {
                    this.distDropdown = null;
                    PacketDistributor.sendToServer(new GolemSettingsPayload(
                            this.menu.containerId, GolemSettingsPayload.ACTION_OPEN_PROGRAM, ""));
                })
                .withTooltip(Component.translatable("golemmancy.screen.parts.program.tip")));
    }

    private void toggleDistributionDropdown() {
        if (this.distDropdown != null) {
            this.distDropdown = null;
            return;
        }
        BaseGolem golem = this.menu.getGolem();
        if (golem == null) return;

        List<SteampunkDropdown.Option> opts = new ArrayList<>();
        List<String> payloads = new ArrayList<>();
        int selected = 0;

        for (DistributionMode mode : DistributionMode.values()) {
            if (mode == DistributionMode.PERCENTAGE) continue;
            if (golem.getDistributionMode() == mode) selected = opts.size();
            opts.add(new SteampunkDropdown.Option(mode.label(), null));
            payloads.add(mode.ordinal() + ":0");
        }
        for (int p = 0; p < BaseGolem.PERCENT_PROFILES.length; p++) {
            int[] weights = BaseGolem.PERCENT_PROFILES[p];
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < weights.length; i++) {
                if (i > 0) sb.append('/');
                sb.append(weights[i]);
            }
            if (golem.getDistributionMode() == DistributionMode.PERCENTAGE && golem.getPercentProfile() == p) {
                selected = opts.size();
            }
            opts.add(new SteampunkDropdown.Option(
                    Component.translatable("golemmancy.distribution.percentage").append(" (" + sb + ")"),
                    null));
            payloads.add(DistributionMode.PERCENTAGE.ordinal() + ":" + p);
        }

        this.distDropdown = new SteampunkDropdown(
                this.leftPos + DIST_BTN_X, this.topPos + DIST_BTN_Y, CTRL_BTN_H, 134,
                this.width, this.height, opts, selected, idx -> {
                    this.distDropdown = null;
                    PacketDistributor.sendToServer(new GolemSettingsPayload(
                            this.menu.containerId, GolemSettingsPayload.ACTION_SET_DISTRIBUTION, payloads.get(idx)));
                });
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
        if (keyCode == GLFW.GLFW_KEY_ESCAPE && this.distDropdown != null) {
            this.distDropdown = null;
            return true;
        }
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
            this.nameBox.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.distDropdown != null) {
            if (this.distDropdown.mouseClicked(mouseX, mouseY, button)) {
                return true;
            }
            this.distDropdown = null;
            return true;
        }
        boolean handled = super.mouseClicked(mouseX, mouseY, button);
        if (this.nameBox != null && !this.nameBox.isMouseOver(mouseX, mouseY)) {
            this.nameBox.setFocused(false);
        }
        return handled;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.distDropdown != null && this.distDropdown.mouseScrolled(mouseX, mouseY, scrollY)) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.xMouse = mouseX;
        this.yMouse = mouseY;
        updateControlButtons();
        super.render(graphics, mouseX, mouseY, partialTick);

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
        if (this.distDropdown != null) {
            this.distDropdown.render(graphics, this.font, mouseX, mouseY);
            return;
        }
        renderTooltip(graphics, mouseX, mouseY);
    }

    private void updateControlButtons() {
        BaseGolem golem = this.menu.getGolem();
        if (golem == null) return;
        if (this.distButton != null) {
            Component distLabel = golem.getDistributionMode() == DistributionMode.PERCENTAGE
                    ? Component.literal(golem.getPercentProfileLabel())
                    : golem.getDistributionMode().label();
            this.distButton.setSelected(this.distDropdown != null);
            this.distButton.setMessage(SteampunkDropdown.selectLabel(distLabel, this.distDropdown != null));
        }
        if (this.pathButton != null) {
            Block pathBlock = golem.getPathBlock();
            if (pathBlock != null) {
                String name = ScreenText.fit(this.font, pathBlock.getName().getString(), PATH_BTN_W - 20);
                this.pathButton.setMessage(Component.literal("   " + name));
            } else {
                this.pathButton.setMessage(Component.translatable("golemmancy.screen.parts.path_none"));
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

        SteampunkUi.drawPanel(graphics, x, y, this.imageWidth, this.imageHeight, 13);

        // Retrato rebaixado do golem com moldura metálica
        SteampunkUi.drawInsetBox(graphics, x + 25, y + 17, 54, 55);

        for (Slot slot : this.menu.slots) {
            int sx = x + slot.x;
            int sy = y + slot.y;
            if (slot instanceof GolemPartsMenu.PartSlotSlot || slot instanceof GolemPartsMenu.CarriedSlot) {
                SteampunkUi.drawGoldSlot(graphics, sx - 1, sy - 1);
            } else {
                SteampunkUi.drawSlot(graphics, sx - 1, sy - 1);
            }
            if (slot instanceof GolemPartsMenu.PartSlotSlot partSlot && !slot.hasItem()) {
                graphics.renderFakeItem(ghostFor(partSlot.getPartSlot()), sx, sy);
                graphics.pose().pushPose();
                graphics.pose().translate(0, 0, 200);
                graphics.fill(sx, sy, sx + 16, sy + 16, 0xA8201A17);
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

        Component cargo = Component.translatable("golemmancy.screen.parts.cargo");
        int cargoX = GolemPartsMenu.CARRIED_X + 17 - this.font.width(cargo);
        ScreenText.drawFitted(graphics, this.font, headerTitle, this.titleLabelX, this.titleLabelY,
                Math.max(40, cargoX - this.titleLabelX - 4), SteampunkUi.TEXT_TITLE, true);
        graphics.drawString(this.font, cargo, cargoX, this.titleLabelY, SteampunkUi.TEXT_ACCENT, false);
        graphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY,
                SteampunkUi.TEXT_MUTED, false);

        if (golem == null) return;

        int textX = 82;
        int maxStatW = this.imageWidth - 8 - textX;
        int textY = 39;
        int step = 9;
        Component brain = golem.hasBrain()
                ? Component.translatable("golemmancy.screen.parts.brain_ok")
                : Component.translatable("golemmancy.screen.parts.brain_missing");
        ScreenText.drawFitted(graphics, this.font, brain, textX, textY, maxStatW,
                golem.hasBrain() ? SteampunkUi.TEXT_OK : SteampunkUi.TEXT_ERR, false);
        Component wind = golem.isWoundDown()
                ? Component.translatable("golemmancy.screen.parts.wind_empty")
                : Component.translatable("golemmancy.screen.parts.wind", golem.getWindPercent());
        ScreenText.drawFitted(graphics, this.font, wind, textX, textY + step, maxStatW,
                golem.isWoundDown() ? SteampunkUi.TEXT_ERR : SteampunkUi.TEXT_PRIMARY, false);
        ScreenText.drawFitted(graphics, this.font, Component.translatable("golemmancy.screen.parts.health",
                        (int) Math.ceil(golem.getHealth()), (int) Math.ceil(golem.getMaxHealth())),
                textX, textY + step * 2, maxStatW, SteampunkUi.TEXT_PRIMARY, false);
        ScreenText.drawFitted(graphics, this.font, Component.translatable("golemmancy.screen.parts.carry", golem.getCarryCapacity()),
                textX, textY + step * 3, maxStatW, SteampunkUi.TEXT_PRIMARY, false);
        ScreenText.drawFitted(graphics, this.font, Component.translatable("golemmancy.screen.parts.armor", golem.getArmorValue()),
                textX, textY + step * 4, maxStatW, SteampunkUi.TEXT_PRIMARY, false);

        if (golem.getBoostTier() >= 2) {
            Component boost = Component.translatable("golemmancy.screen.parts.boost_supervigorous");
            ScreenText.drawCenteredFitted(graphics, this.font, boost, 52, 75, 72, SteampunkUi.TEXT_OK, false);
        } else if (golem.getBoostTier() >= 1) {
            Component boost = Component.translatable("golemmancy.screen.parts.boost_vigorous");
            ScreenText.drawCenteredFitted(graphics, this.font, boost, 52, 75, 72, SteampunkUi.TEXT_TITLE, false);
        } else if (golem instanceof WoolGolem wool && wool.isCarryingEnergy()) {
            Component rfText = Component.translatable("golemmancy.screen.parts.energy",
                    wool.getCarriedEnergy(), wool.getEnergyCapacity());
            ScreenText.drawFitted(graphics, this.font, rfText, 8, 75, 72, SteampunkUi.TEXT_ERR, false);
        } else if (golem.isCarryingFluid()) {
            var fluid = golem.getCarriedFluid();
            Component fluidText = Component.translatable("golemmancy.screen.parts.fluid",
                    fluid.getHoverName(), fluid.getAmount());
            ScreenText.drawFitted(graphics, this.font, fluidText, 8, 75, 72, SteampunkUi.TEXT_INFO, false);
        }
    }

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
        // Peça na mão que este golem não sabe usar (D115): o encaixe recusa, e aqui a tela diz por quê.
        ItemStack held = this.menu.getCarried();
        if (golem != null && !held.isEmpty() && this.hoveredSlot instanceof GolemPartsMenu.PartSlotSlot
                && !golem.canUsePart(held)) {
            graphics.renderTooltip(this.font, Component.translatable("golemmancy.message.cannot_use_part",
                    golem.getDisplayName()).withStyle(ChatFormatting.RED), mouseX, mouseY);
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
