package ru.zed1ker.doublelevels;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** A custom, non-vanilla progression toast rendered in the HUD. */
public final class DoubleLevelsHud {
    private static final Identifier TOAST = Identifier.fromNamespaceAndPath(DoubleLevels.MOD_ID, "textures/gui/toast.png");
    private static final Identifier TOAST_SPRITE = Identifier.fromNamespaceAndPath(DoubleLevels.MOD_ID, "toast");
    private static volatile String message = "";
    private static volatile long expiresAt;

    private DoubleLevelsHud() {}

    public static void show(String text) {
        if (text == null || text.isBlank()) return;
        message = text;
        expiresAt = System.currentTimeMillis() + 2600L;
    }

    public static void render(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        if (message.isBlank()) return;
        long now = System.currentTimeMillis();
        long remaining = expiresAt - now;
        if (remaining <= 0L) {
            message = "";
            return;
        }
        Minecraft client = Minecraft.getInstance();
        int width = client.getWindow().getGuiScaledWidth();
        int toastWidth = Math.min(320, Math.max(220, width - 24));
        int toastHeight = 38;
        float phase = remaining > 2400L ? (2600L - remaining) / 200.0f : remaining < 300L ? remaining / 300.0f : 1.0f;
        float eased = phase * phase * (3.0f - 2.0f * phase);
        int x = (width - toastWidth) / 2;
        int y = 18 - (int) ((1.0f - eased) * 12.0f);
        graphics.fill(x + 3, y + 3, x + toastWidth + 3, y + toastHeight + 3, 0x66000000);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, TOAST_SPRITE, x, y, toastWidth, toastHeight);
        Font font = client.font;
        graphics.centeredText(font, Component.literal("РАЗВИТИЕ"), x + toastWidth / 2, y + 7, 0xffffdf68);
        String shown = message.length() > 38 ? message.substring(0, 38) : message;
        graphics.centeredText(font, Component.literal(shown), x + toastWidth / 2, y + 20, 0xffe7ffd1);
    }

    private static void drawTextureRegion(GuiGraphicsExtractor graphics, Identifier texture, int x, int y,
                                          int width, int height, int sourceX, int sourceY, int sourceWidth,
                                          int sourceHeight, int textureWidth, int textureHeight) {
        if (width <= 0 || height <= 0 || sourceWidth <= 0 || sourceHeight <= 0) return;
        int safeSourceX = Math.max(0, Math.min(sourceX, textureWidth - 1));
        int safeSourceY = Math.max(0, Math.min(sourceY, textureHeight - 1));
        int safeSourceWidth = Math.min(sourceWidth, textureWidth - safeSourceX);
        int safeSourceHeight = Math.min(sourceHeight, textureHeight - safeSourceY);
        if (safeSourceWidth <= 0 || safeSourceHeight <= 0) return;
        RenderPipeline pipeline = RenderPipelines.GUI_TEXTURED;
        graphics.blit(pipeline, texture, x, y, safeSourceX / (float) textureWidth,
                safeSourceY / (float) textureHeight, width, height, safeSourceWidth, safeSourceHeight,
                textureWidth, textureHeight, -1);
    }

    private static void drawNineSlice(GuiGraphicsExtractor graphics, Identifier texture, int x, int y,
                                      int width, int height, int textureWidth, int textureHeight, int slice) {
        int sourceXEdge = Math.min(slice, textureWidth / 2);
        int sourceYEdge = Math.min(slice, textureHeight / 2);
        int left = Math.min(sourceXEdge, width / 2);
        int right = Math.min(sourceXEdge, width - left);
        int top = Math.min(sourceYEdge, height / 2);
        int bottom = Math.min(sourceYEdge, height - top);
        int sourceCenterWidth = textureWidth - sourceXEdge * 2;
        int sourceCenterHeight = textureHeight - sourceYEdge * 2;
        int centerWidth = width - left - right;
        int centerHeight = height - top - bottom;

        drawTextureRegion(graphics, texture, x, y, left, top, 0, 0, sourceXEdge, sourceYEdge,
                textureWidth, textureHeight);
        drawTextureRegion(graphics, texture, x + width - right, y, right, top, textureWidth - sourceXEdge, 0,
                sourceXEdge, sourceYEdge, textureWidth, textureHeight);
        drawTextureRegion(graphics, texture, x, y + height - bottom, left, bottom, 0, textureHeight - sourceYEdge,
                sourceXEdge, sourceYEdge, textureWidth, textureHeight);
        drawTextureRegion(graphics, texture, x + width - right, y + height - bottom, right, bottom,
                textureWidth - sourceXEdge, textureHeight - sourceYEdge, sourceXEdge, sourceYEdge,
                textureWidth, textureHeight);
        if (centerWidth > 0) {
            drawTextureRegion(graphics, texture, x + left, y, centerWidth, top, sourceXEdge, 0,
                    sourceCenterWidth, sourceYEdge, textureWidth, textureHeight);
            drawTextureRegion(graphics, texture, x + left, y + height - bottom, centerWidth, bottom,
                    sourceXEdge, textureHeight - sourceYEdge, sourceCenterWidth, sourceYEdge,
                    textureWidth, textureHeight);
        }
        if (centerHeight > 0) {
            drawTextureRegion(graphics, texture, x, y + top, left, centerHeight, 0, sourceYEdge,
                    sourceXEdge, sourceCenterHeight, textureWidth, textureHeight);
            drawTextureRegion(graphics, texture, x + width - right, y + top, right, centerHeight,
                    textureWidth - sourceXEdge, sourceYEdge, sourceXEdge, sourceCenterHeight,
                    textureWidth, textureHeight);
        }
        if (centerWidth > 0 && centerHeight > 0) {
            drawTextureRegion(graphics, texture, x + left, y + top, centerWidth, centerHeight,
                    sourceXEdge, sourceYEdge, sourceCenterWidth, sourceCenterHeight,
                    textureWidth, textureHeight);
        }
    }

    private static void drawPlaque(GuiGraphicsExtractor graphics, Identifier texture, int x, int y,
                                   int width, int height, int textureWidth, int textureHeight, int slice,
                                   int centerStart, int centerWidth) {
        if (width <= 0 || height <= 0) return;
        int sourceXEdge = Math.min(slice, textureWidth / 2);
        int sourceYEdge = Math.min(slice, textureHeight / 2);
        int sourceCenterStart = Math.max(sourceXEdge, Math.min(centerStart, textureWidth - sourceXEdge - 1));
        int sourceCenterWidth = Math.max(1, Math.min(centerWidth, textureWidth - sourceCenterStart - sourceXEdge));
        int sourceRightStart = sourceCenterStart + sourceCenterWidth;
        int left = Math.min(sourceXEdge, width / 2);
        int right = Math.min(sourceXEdge, width - left);
        int top = Math.min(sourceYEdge, height / 2);
        int bottom = Math.min(sourceYEdge, height - top);
        int emblemWidth = Math.min(sourceCenterWidth, Math.max(0, width - left - right));
        int middleWidth = Math.max(0, width - left - right - emblemWidth);
        int leftMiddleWidth = middleWidth / 2;
        int rightMiddleWidth = middleWidth - leftMiddleWidth;
        int centerHeight = height - top - bottom;
        int sourceCenterHeight = textureHeight - sourceYEdge * 2;
        int[] destinationWidths = {left, leftMiddleWidth, emblemWidth, rightMiddleWidth, right};
        int[] sourceX = {0, sourceXEdge, sourceCenterStart, sourceRightStart, textureWidth - sourceXEdge};
        int[] sourceWidths = {sourceXEdge, sourceCenterStart - sourceXEdge, sourceCenterWidth,
                textureWidth - sourceRightStart - sourceXEdge, sourceXEdge};
        int[] destinationHeights = {top, centerHeight, bottom};
        int[] sourceY = {0, sourceYEdge, textureHeight - sourceYEdge};
        int[] sourceHeights = {sourceYEdge, sourceCenterHeight, sourceYEdge};
        int destinationY = y;
        for (int row = 0; row < destinationHeights.length; row++) {
            int destinationX = x;
            for (int column = 0; column < destinationWidths.length; column++) {
                drawTextureRegion(graphics, texture, destinationX, destinationY,
                        destinationWidths[column], destinationHeights[row], sourceX[column], sourceY[row],
                        sourceWidths[column], sourceHeights[row], textureWidth, textureHeight);
                destinationX += destinationWidths[column];
            }
            destinationY += destinationHeights[row];
        }
    }
}

