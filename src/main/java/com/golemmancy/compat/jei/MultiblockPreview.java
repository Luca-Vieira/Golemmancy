package com.golemmancy.compat.jei;

import java.util.List;

import com.golemmancy.client.screen.SteampunkUi;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.inputs.IJeiGuiEventListener;
import mezz.jei.api.gui.widgets.IRecipeWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Prévia 3D de uma estrutura no JEI: gira devagar sozinha, pode ser arrastada com o mouse e mostra
 * camada por camada pelos botões ▲▼. Cada receita exibida tem a sua própria prévia (estado separado).
 *
 * <p>Só desenha enquanto a página do JEI está aberta, e os blocos usam os modelos já prontos do jogo.
 */
final class MultiblockPreview implements IRecipeWidget {
    /** Um bloco da estrutura, com a posição a partir do canto mínimo (0..largura-1 etc.). */
    record Placed(BlockState state, int x, int y, int z) {}

    private final List<Placed> blocks;
    private final int sizeX, sizeY, sizeZ;
    private final int x, y, w, h;
    private final int buttonsX;

    /** -1 = estrutura inteira; senão, a camada (de baixo para cima) mostrada sozinha. */
    private int layer = -1;
    private float dragAngle;
    private boolean dragged;

    MultiblockPreview(List<Placed> blocks, int sizeX, int sizeY, int sizeZ, int x, int y, int w, int h, int buttonsX) {
        this.blocks = blocks;
        this.sizeX = sizeX; this.sizeY = sizeY; this.sizeZ = sizeZ;
        this.x = x; this.y = y; this.w = w; this.h = h;
        this.buttonsX = buttonsX;
    }

    @Override
    public ScreenPosition getPosition() {
        return new ScreenPosition(0, 0);
    }

    // ------------------------------------------------------------------ botões e arraste

    private static final int BTN_W = 40, BTN_H = 12;
    private int upY() { return y + 2; }
    private int labelY() { return y + 18; }
    private int downY() { return y + 30; }

    private boolean in(double mx, double my, int bx, int by, int bw, int bh) {
        return mx >= bx && mx < bx + bw && my >= by && my < by + bh;
    }

    IJeiGuiEventListener buttons() {
        return new IJeiGuiEventListener() {
            @Override
            public ScreenRectangle getArea() {
                return new ScreenRectangle(buttonsX, y, BTN_W, downY() + BTN_H - y);
            }

            @Override
            public boolean mouseClicked(double mx, double my, int button) {
                if (in(mx, my, buttonsX, upY(), BTN_W, BTN_H)) {
                    // ▲ sobe uma camada; da última volta para a estrutura inteira.
                    layer = layer < 0 ? 0 : (layer + 1 >= sizeY ? -1 : layer + 1);
                    click();
                    return true;
                }
                if (in(mx, my, buttonsX, downY(), BTN_W, BTN_H)) {
                    layer = layer < 0 ? sizeY - 1 : layer - 1;
                    click();
                    return true;
                }
                return false;
            }
        };
    }

    IJeiGuiEventListener dragArea() {
        return new IJeiGuiEventListener() {
            @Override
            public ScreenRectangle getArea() {
                return new ScreenRectangle(x, y, w, h);
            }

            @Override
            public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
                if (!dragged) {
                    dragAngle = autoAngle();
                    dragged = true;
                }
                dragAngle += (float) dx * 2F;
                return true;
            }
        };
    }

    private static void click() {
        Minecraft.getInstance().getSoundManager().play(
                net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                        net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1F));
    }

    private static float autoAngle() {
        return (System.currentTimeMillis() % 24000L) / 24000F * 360F;
    }

    // ------------------------------------------------------------------ desenho

    @Override
    public void drawWidget(GuiGraphics graphics, double mouseX, double mouseY) {
        SteampunkUi.drawInsetBox(graphics, x, y, w, h);
        renderBlocks(graphics, dragged ? dragAngle : autoAngle());

        Font font = Minecraft.getInstance().font;
        button(graphics, font, "▲", upY(), in(mouseX, mouseY, buttonsX, upY(), BTN_W, BTN_H));
        button(graphics, font, "▼", downY(), in(mouseX, mouseY, buttonsX, downY(), BTN_W, BTN_H));
        String label = layer < 0
                ? Component.translatable("golemmancy.jei.multiblock.layer_all").getString()
                : (layer + 1) + "/" + sizeY;
        graphics.drawString(font, label, buttonsX + (BTN_W - font.width(label)) / 2, labelY(), 0xFF404040, false);
    }

    private void button(GuiGraphics graphics, Font font, String text, int by, boolean hover) {
        graphics.blitSprite(com.golemmancy.Golemmancy.id(hover ? "button_brass_hover" : "button_brass"),
                buttonsX, by, BTN_W, BTN_H);
        graphics.drawString(font, text, buttonsX + (BTN_W - font.width(text)) / 2, by + 2, 0xFFFFF1C8, true);
    }

    private void renderBlocks(GuiGraphics graphics, float angle) {
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        // Tamanho em pixels de um bloco para a estrutura caber na caixa com a câmera inclinada 30°.
        float diag = (float) Math.sqrt(sizeX * sizeX + sizeZ * sizeZ);
        float fit = 0.92F * Math.min((w - 4) / diag, (h - 4) / (sizeY * 0.866F + diag * 0.5F));

        PoseStack pose = graphics.pose();
        // O recorte usa coordenadas da tela: soma o deslocamento da receita na página do JEI.
        var m = pose.last().pose();
        int ox = Math.round(m.m30()), oy = Math.round(m.m31());
        graphics.enableScissor(ox + x + 1, oy + y + 1, ox + x + w - 1, oy + y + h - 1);
        pose.pushPose();
        pose.translate(x + w / 2F, y + h / 2F, 150F);
        pose.scale(fit, -fit, fit);
        pose.mulPose(Axis.XP.rotationDegrees(30F));
        pose.mulPose(Axis.YP.rotationDegrees(angle));
        pose.translate(-sizeX / 2F, -sizeY / 2F, -sizeZ / 2F);
        Lighting.setupFor3DItems();
        var buffers = graphics.bufferSource();
        for (Placed p : blocks) {
            if (layer >= 0 && p.y() != layer) continue;
            pose.pushPose();
            pose.translate(p.x(), p.y(), p.z());
            dispatcher.renderSingleBlock(p.state(), pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        graphics.flush();
        Lighting.setupForFlatItems();
        pose.popPose();
        graphics.disableScissor();
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, double mouseX, double mouseY) {
        if (in(mouseX, mouseY, buttonsX, upY(), BTN_W, downY() + BTN_H - upY())) {
            tooltip.add(Component.translatable("golemmancy.jei.multiblock.layer_help"));
        } else if (in(mouseX, mouseY, x, y, w, h)) {
            tooltip.add(Component.translatable("golemmancy.jei.multiblock.drag_help").withColor(0xC8C8C8));
        }
    }
}
