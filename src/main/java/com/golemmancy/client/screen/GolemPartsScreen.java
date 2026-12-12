package com.golemmancy.client.screen;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.entity.WoolGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.menu.GolemPartsMenu;
import com.golemmancy.registry.ModItems;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Tela de peças: o golem no retrato à esquerda, os encaixes em volta e o resumo de status abaixo
 * dos espaços de coração (sem sobrepor nenhum encaixe).
 */
public class GolemPartsScreen extends AbstractContainerScreen<GolemPartsMenu> {
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");
    private static final int TEXT_COLOR = 0x404040;

    private float xMouse;
    private float yMouse;

    public GolemPartsScreen(GolemPartsMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageHeight = 184;
        this.inventoryLabelY = 90;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.xMouse = mouseX;
        this.yMouse = mouseY;
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        // Painel padrão vanilla (com altura estendida para os status não encostarem nos encaixes de coração).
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
        // Rótulo "Carga" em cima do encaixe da carga (canto superior direito) e título limitado para não encostar.
        Component cargo = Component.translatable("golemmancy.screen.parts.cargo");
        int cargoX = GolemPartsMenu.CARRIED_X + 17 - this.font.width(cargo);
        ScreenText.drawFitted(graphics, this.font, this.title, this.titleLabelX, this.titleLabelY,
                Math.max(40, cargoX - this.titleLabelX - 4), TEXT_COLOR, false);
        graphics.drawString(this.font, cargo, cargoX, this.titleLabelY, TEXT_COLOR, false);
        graphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, TEXT_COLOR, false);

        BaseGolem golem = this.menu.getGolem();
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
            int bx = 26 + (52 - this.font.width(boost)) / 2;
            graphics.drawString(this.font, boost, bx, 75, 0x2E7D32, false);
        } else if (golem.getBoostTier() >= 1) {
            Component boost = Component.translatable("golemmancy.screen.parts.boost_vigorous");
            int bx = 26 + (52 - this.font.width(boost)) / 2;
            graphics.drawString(this.font, boost, bx, 75, 0x9E6B00, false);
        } else if (golem instanceof WoolGolem wool && wool.isCarryingEnergy()) {
            Component rfText = Component.translatable("golemmancy.screen.parts.energy",
                    wool.getCarriedEnergy(), wool.getEnergyCapacity());
            graphics.drawString(this.font, this.font.plainSubstrByWidth(rfText.getString(), 74), 8, 75, 0xB82E22, false);
        } else if (golem.isCarryingFluid()) {
            var fluid = golem.getCarriedFluid();
            Component fluidText = Component.translatable("golemmancy.screen.parts.fluid",
                    fluid.getHoverName(), fluid.getAmount());
            graphics.drawString(this.font, this.font.plainSubstrByWidth(fluidText.getString(), 74), 8, 75, 0x206890, false);
        }
    }

    /** Ao passar o mouse num encaixe vazio, diz qual é. */
    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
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
            case LEGS -> ItemStack.EMPTY;
        };
    }
}
