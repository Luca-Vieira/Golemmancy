package com.golemmancy.client.screen;

import com.golemmancy.entity.BaseGolem;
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
 * Tela de peças: o golem no meio, os encaixes em volta e um resumo do que as peças fazem.
 * Usa o fundo da tela do cavalo do próprio Minecraft.
 */
public class GolemPartsScreen extends AbstractContainerScreen<GolemPartsMenu> {
    private static final ResourceLocation BACKGROUND = ResourceLocation.withDefaultNamespace("textures/gui/container/horse.png");
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");
    private static final int TEXT_COLOR = 0x404040;

    private float xMouse;
    private float yMouse;

    public GolemPartsScreen(GolemPartsMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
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
        graphics.blit(BACKGROUND, x, y, 0, 0, this.imageWidth, this.imageHeight);

        for (Slot slot : this.menu.slots) {
            if (slot instanceof GolemPartsMenu.CarriedSlot) {
                graphics.blitSprite(SLOT_SPRITE, x + slot.x - 1, y + slot.y - 1, 18, 18);
                continue;
            }
            if (!(slot instanceof GolemPartsMenu.PartSlotSlot partSlot)) continue;
            int sx = x + slot.x;
            int sy = y + slot.y;
            graphics.blitSprite(SLOT_SPRITE, sx - 1, sy - 1, 18, 18);
            if (!slot.hasItem()) {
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
        super.renderLabels(graphics, mouseX, mouseY);
        BaseGolem golem = this.menu.getGolem();
        if (golem == null) return;
        int textX = 80;
        int textY = 18;
        int step = 9;
        // Rótulo "Carga" em cima do encaixe da carga (canto superior direito).
        Component cargo = Component.translatable("golemmancy.screen.parts.cargo");
        graphics.drawString(this.font, cargo, GolemPartsMenu.CARRIED_X + 17 - this.font.width(cargo),
                this.titleLabelY, TEXT_COLOR, false);
        Component brain = golem.hasBrain()
                ? Component.translatable("golemmancy.screen.parts.brain_ok")
                : Component.translatable("golemmancy.screen.parts.brain_missing");
        graphics.drawString(this.font, brain, textX, textY, golem.hasBrain() ? TEXT_COLOR : 0xAA2222, false);
        Component wind = golem.isWoundDown()
                ? Component.translatable("golemmancy.screen.parts.wind_empty")
                : Component.translatable("golemmancy.screen.parts.wind", golem.getWindPercent());
        graphics.drawString(this.font, wind, textX, textY + step, golem.isWoundDown() ? 0xAA2222 : TEXT_COLOR, false);
        graphics.drawString(this.font, Component.translatable("golemmancy.screen.parts.health",
                        (int) Math.ceil(golem.getHealth()), (int) Math.ceil(golem.getMaxHealth())),
                textX, textY + step * 2, TEXT_COLOR, false);
        graphics.drawString(this.font, Component.translatable("golemmancy.screen.parts.carry", golem.getCarryCapacity()),
                textX, textY + step * 3, TEXT_COLOR, false);
        graphics.drawString(this.font, Component.translatable("golemmancy.screen.parts.armor", golem.getArmorValue()),
                textX, textY + step * 4, TEXT_COLOR, false);
        if (golem.getBoostTier() >= 1) {
            graphics.drawString(this.font, Component.translatable("golemmancy.screen.parts.boost_vigorous"),
                    textX, textY + step * 5, 0x9E6B00, false);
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
