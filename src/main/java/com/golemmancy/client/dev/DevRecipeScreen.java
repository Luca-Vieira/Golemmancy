package com.golemmancy.client.dev;

import java.util.ArrayList;
import java.util.List;

import com.golemmancy.client.screen.SteampunkButton;
import com.golemmancy.client.screen.SteampunkUi;
import com.golemmancy.dev.DevRecipeMenu;
import com.golemmancy.dev.DevRecipes;
import com.golemmancy.network.DevRecipePayload;
import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Editor de receitas do desenvolvedor: tipo (com forma, sem forma, fornalha), nome, grade fantasma e resultado.
 * Salvar grava um arquivo de receita comum e recarrega os dados; a receita vale na hora em todos os mundos.
 */
public class DevRecipeScreen extends AbstractContainerScreen<DevRecipeMenu> {
    /** Resposta que chegou antes da tela abrir. */
    static DevRecipePayload.Reply pending;

    private String type = "shaped";
    private List<String> saved = new ArrayList<>();
    private int savedIndex = -1;
    private Component message = Component.empty();
    private EditBox nameBox;
    private SteampunkButton typeButton;

    public DevRecipeScreen(DevRecipeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 202;
        inventoryLabelY = DevRecipeMenu.INV_Y - 11;
        titleLabelY = 5;
    }

    @Override
    protected void init() {
        super.init();
        nameBox = new EditBox(font, leftPos + 8, topPos + 20, 92, 14, Component.translatable("golemmancy.dev.recipe.name"));
        nameBox.setMaxLength(64);
        nameBox.setHint(Component.translatable("golemmancy.dev.recipe.name"));
        addRenderableWidget(nameBox);
        addRenderableWidget(SteampunkButton.brass(leftPos + 102, topPos + 19, 12, 16, Component.literal("◀"), b -> cycle(-1)));
        addRenderableWidget(SteampunkButton.brass(leftPos + 114, topPos + 19, 12, 16, Component.literal("▶"), b -> cycle(1)));
        typeButton = SteampunkButton.copper(leftPos + 128, topPos + 19, 42, 16, typeName(), b -> {
            type = DevRecipes.TYPES.get((DevRecipes.TYPES.indexOf(type) + 1) % DevRecipes.TYPES.size());
            b.setMessage(typeName());
        });
        addRenderableWidget(typeButton);
        int x = leftPos + 98;
        addRenderableWidget(SteampunkButton.emerald(x, topPos + 84, 36, 14, Component.translatable("golemmancy.dev.save"),
                b -> send("save")));
        addRenderableWidget(SteampunkButton.brass(x + 38, topPos + 84, 34, 14, Component.translatable("golemmancy.dev.recipe.load"),
                b -> send("load")));
        addRenderableWidget(SteampunkButton.brass(x, topPos + 99, 36, 14, Component.translatable("golemmancy.dev.recipe.clear"),
                b -> send("clear")));
        addRenderableWidget(SteampunkButton.brass(x + 38, topPos + 99, 34, 14, Component.translatable("golemmancy.dev.recipe.delete"),
                b -> send("delete")).withTooltip(Component.translatable("golemmancy.dev.recipe.delete.tip")));
        if (pending != null) {
            onReply(pending);
            pending = null;
        }
    }

    private Component typeName() {
        return Component.translatable("golemmancy.dev.recipe.type." + type);
    }

    private void cycle(int dir) {
        if (saved.isEmpty()) return;
        savedIndex = Math.floorMod(savedIndex + dir, saved.size());
        nameBox.setValue(saved.get(savedIndex));
    }

    private void send(String action) {
        PacketDistributor.sendToServer(new DevRecipePayload(action, type, nameBox.getValue()));
    }

    public void onReply(DevRecipePayload.Reply reply) {
        if (!reply.kind().isEmpty() && DevRecipes.TYPES.contains(reply.kind())) type = reply.kind();
        if (typeButton != null) typeButton.setMessage(typeName());
        saved = new ArrayList<>(reply.recipes());
        message = Component.literal(reply.message());
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        // Com o campo de nome ativo, as teclas vão para o campo (o "E" não fecha a tela).
        if (nameBox != null && nameBox.isFocused() && key != InputConstants.KEY_ESCAPE) {
            return nameBox.keyPressed(key, scan, mods) || nameBox.canConsumeInput();
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        SteampunkUi.drawPanel(graphics, leftPos, topPos, imageWidth, imageHeight);
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                SteampunkUi.drawSlot(graphics, leftPos + DevRecipeMenu.GRID_X - 1 + c * 18, topPos + DevRecipeMenu.GRID_Y - 1 + r * 18);
            }
        }
        SteampunkUi.drawArrow(graphics, leftPos + 94, topPos + DevRecipeMenu.RESULT_Y, 1.0F);
        SteampunkUi.drawGoldSlot(graphics, leftPos + DevRecipeMenu.RESULT_X - 1, topPos + DevRecipeMenu.RESULT_Y - 1);
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) SteampunkUi.drawSlot(graphics, leftPos + 7 + c * 18, topPos + DevRecipeMenu.INV_Y - 1 + r * 18);
        }
        for (int c = 0; c < 9; c++) SteampunkUi.drawSlot(graphics, leftPos + 7 + c * 18, topPos + DevRecipeMenu.INV_Y + 57);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, 0xFF2A1A08, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFFE6DCC8, false);
        com.golemmancy.client.screen.ScreenText.drawFitted(graphics, font, message, 8, 38, imageWidth - 16, 0xFFB8E0A0, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
