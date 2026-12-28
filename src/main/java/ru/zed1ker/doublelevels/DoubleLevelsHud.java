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
        blit(graphics, TOAST, x, y, toastWidth, toastHeight, 320, 38);
        Font font = client.font;
        graphics.centeredText(font, Component.literal("РАЗВИТИЕ"), x + toastWidth / 2, y + 7, 0xffffdf68);
        String shown = message.length() > 38 ? message.substring(0, 38) : message;
        graphics.centeredText(font, Component.literal(shown), x + toastWidth / 2, y + 20, 0xffe7ffd1);
    }

    private static void blit(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int width, int height,
                             int textureWidth, int textureHeight) {
        RenderPipeline pipeline = RenderPipelines.GUI_TEXTURED;
        graphics.blit(pipeline, texture, x, y, 0.0f, 0.0f, width, height,
                textureWidth, textureHeight, textureWidth, textureHeight, -1);
    }
}
