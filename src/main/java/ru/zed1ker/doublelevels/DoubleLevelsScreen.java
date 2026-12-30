package ru.zed1ker.doublelevels;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.daqem.uilib.gui.widget.CustomButtonWidget;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Compact, responsive fantasy upgrade screen. */
public final class DoubleLevelsScreen extends Screen {
    private static final Identifier GUI_BACKGROUND = id("textures/gui/medieval_background.png");
    private static final Identifier PANEL_TEXTURE = id("textures/gui/panel.png");
    private static final Identifier TITLE_TEXTURE = id("textures/gui/title_plate.png");
    private static final Identifier BALANCE_BADGE = id("textures/gui/balance_badge.png");
    private static final Identifier SECTION_HEADER = id("textures/gui/section_header.png");
    private static final Identifier COST_PLATE = id("textures/gui/cost_plate.png");
    private static final Identifier BUTTON_NORMAL = id("textures/gui/button_normal.png");
    private static final Identifier BUTTON_HOVER = id("textures/gui/button_hover.png");
    private static final Identifier BUTTON_PRESSED = id("textures/gui/button_pressed.png");
    private static final Identifier BUTTON_DISABLED = id("textures/gui/button_disabled.png");
    private static final Identifier BRANCH_NORMAL = id("textures/gui/branch_normal.png");
    private static final Identifier BRANCH_HOVER = id("textures/gui/branch_hover.png");
    private static final Identifier BRANCH_SELECTED = id("textures/gui/branch_selected.png");
    private static final Identifier PROGRESS_EMPTY = id("textures/gui/progress_empty.png");
    private static final Identifier PROGRESS_FILLED = id("textures/gui/progress_filled.png");
    private static final Identifier PANEL_SPRITE = id("panel");
    private static final Identifier TITLE_SPRITE = id("title_plate");
    private static final Identifier BALANCE_SPRITE = id("balance_badge");
    private static final Identifier SECTION_SPRITE = id("section_header");
    private static final Identifier COST_SPRITE = id("cost_plate");
    private static final Identifier BUTTON_NORMAL_SPRITE = id("button_normal");
    private static final Identifier BUTTON_DISABLED_SPRITE = id("button_disabled");
    private static final Identifier BUTTON_HOVER_SPRITE = id("button_hover");
    private static final Identifier BRANCH_NORMAL_SPRITE = id("branch_normal");
    private static final Identifier BRANCH_HOVER_SPRITE = id("branch_hover");
    private static final Identifier BRANCH_SELECTED_SPRITE = id("branch_selected");
    private static final Identifier PROGRESS_EMPTY_SPRITE = id("progress_empty");
    private static final Identifier PROGRESS_FILLED_SPRITE = id("progress_filled");

    private static final int GOLD = 0xffc28a24;
    private static final int GOLD_LIGHT = 0xffffdc5c;
    private static final int GREEN = 0xff8cff00;
    private static final int MINT = 0xffcafe8b;

    private int points;
    private int[] levels = new int[UpgradeType.values().length];
    private int selected;
    private int page;
    private String notice = "";
    private boolean snapshotInitialized;
    private int celebrationTicks;
    private long animationSeed = 0x4d4f444c;

    private static void playSound(SoundEvent event, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(event, volume));
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(DoubleLevels.MOD_ID, path);
    }

    public DoubleLevelsScreen() {
        super(Component.literal("Double Levels"));
    }

    public static Button createPauseButton(int x, int y, int width, int height, Component message, Button.OnPress onPress) {
        return new MedievalButton(x, y, width, height, message, onPress, TextureKind.BUTTON, false);
    }

    /** The layout is calculated from the current GUI size every time widgets are rebuilt. */
    private Layout layout() {
        int availableWidth = Math.max(1, width - 12);
        int availableHeight = Math.max(1, height - 12);
        int panelWidth = Math.min(760, availableWidth);
        int panelHeight = Math.min(360, availableHeight);
        double aspect = 760.0 / 360.0;
        if (panelWidth / (double) panelHeight > aspect) panelWidth = (int) Math.round(panelHeight * aspect);
        else panelHeight = (int) Math.round(panelWidth / aspect);
        panelWidth = Math.min(availableWidth, Math.max(1, panelWidth));
        panelHeight = Math.min(availableHeight, Math.max(1, panelHeight));
        int left = (width - panelWidth) / 2;
        int top = (height - panelHeight) / 2;
        int padding = Math.max(4, Math.min(18, Math.round(panelWidth * 0.022f)));
        int titleHeight = Math.max(20, Math.min(48, Math.round(panelHeight * 0.13f)));
        int contentTop = Math.min(top + panelHeight - 1, top + titleHeight + Math.max(3, padding / 2));
        int navSize = Math.max(18, Math.min(32, padding * 2));
        int contentBottom = Math.max(contentTop, top + panelHeight - navSize - Math.max(8, padding));
        int split = left + Math.max(1, Math.min(panelWidth - 1, Math.round(panelWidth * 0.35f)));
        return new Layout(left, top, panelWidth, panelHeight, padding, titleHeight, contentTop, contentBottom,
                split, Math.max(1, split - left - padding), Math.max(1, left + panelWidth - split - padding * 2));
    }

    @Override
    protected void init() {
        clearWidgets();
        Layout box = layout();
        int branchCount = UpgradeType.values().length;
        int pages = (branchCount + 5) / 6;
        page = Math.max(0, Math.min(page, pages - 1));
        if (selected < page * 6 || selected >= Math.min(branchCount, page * 6 + 6)) selected = page * 6;

        int visible = Math.min(6, branchCount - page * 6);
        int rowGap = Math.max(3, Math.round(box.panelHeight * 0.012f));
        int rowHeight = Math.max(1, Math.min(34, (box.contentBottom - box.contentTop - rowGap * (visible - 1)) / visible));
        int branchX = box.left + box.padding;
        int branchWidth = Math.max(1, box.split - branchX - box.padding / 2);
        for (int i = 0; i < visible; i++) {
            int index = page * 6 + i;
            UpgradeType type = UpgradeType.values()[index];
            int y = box.contentTop + i * (rowHeight + rowGap);
            addRenderableWidget(new MedievalButton(branchX, y, branchWidth, rowHeight,
                    Component.literal(type.icon() + "  " + type.displayName()), button -> {
                        selected = index;
                        rebuildWidgets();
                    }, TextureKind.BRANCH, index == selected));
        }

        int navSize = Math.max(18, Math.min(32, box.padding * 2));
        int navY = box.top + box.panelHeight - navSize - 4;
        addRenderableWidget(new MedievalButton(branchX, navY, navSize, navSize, Component.literal("‹"), button -> {
            page = Math.max(0, page - 1);
            rebuildWidgets();
        }, TextureKind.BUTTON, false));
        addRenderableWidget(new MedievalButton(branchX + branchWidth - navSize, navY, navSize, navSize,
                Component.literal("›"), button -> {
                    page = Math.min(pages - 1, page + 1);
                    rebuildWidgets();
                }, TextureKind.BUTTON, false));

        int rightX = box.split + box.padding;
        int rightWidth = box.rightWidth;
        int buttonHeight = Math.max(22, Math.min(32, Math.round(box.panelHeight * 0.10f)));
        int buttonY = box.top + box.panelHeight - Math.max(28, box.padding * 2) - buttonHeight;
        UpgradeType type = UpgradeType.values()[selected];
        addRenderableWidget(new MedievalButton(rightX, buttonY, rightWidth, buttonHeight,
                Component.literal("✦  ПОВЫСИТЬ УРОВЕНЬ"), button -> {
                    if (ClientPlayNetworking.canSend(DoubleLevelsPayloads.Action.TYPE)) {
                        playSound(DoubleLevels.UI_PURCHASE, 0.8f);
                        ClientPlayNetworking.send(new DoubleLevelsPayloads.Action("buy:" + type.id()));
                    }
                }, TextureKind.BUTTON, false));
        if (minecraft != null && minecraft.player != null && ClientPlayNetworking.canSend(DoubleLevelsPayloads.Action.TYPE)) {
            ClientPlayNetworking.send(new DoubleLevelsPayloads.Action("sync"));
        }
    }

    public void setProgress(DoubleLevelsPayloads.Progress progress) {
        int[] incoming = progress.levels();
        if (snapshotInitialized) {
            for (int i = 0; i < Math.min(levels.length, incoming.length); i++) {
                if (incoming[i] > levels[i]) {
                    celebrationTicks = 32;
                    animationSeed = animationSeed * 31 + i + incoming[i];
                    break;
                }
            }
        }
        points = progress.points();
        levels = java.util.Arrays.copyOf(incoming, UpgradeType.values().length);
        String incomingNotice = progress.notice() == null ? "" : progress.notice();
        if (!incomingNotice.isBlank() && !incomingNotice.equals(notice)) {
            if (incomingNotice.startsWith("Улучшение")) {
                playSound(DoubleLevels.UI_SUCCESS, 0.9f);
            } else if (incomingNotice.startsWith("Нужно") || incomingNotice.toLowerCase(java.util.Locale.ROOT).contains("максимум")) {
                playSound(DoubleLevels.UI_ERROR, 0.7f);
            }
        }
        notice = incomingNotice;
        snapshotInitialized = true;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        Layout box = layout();
        float animationTime = (System.currentTimeMillis() % 120000L) / 1000.0f;
        drawTextureCover(graphics, GUI_BACKGROUND, 0, 0, width, height, 512, 288);
        drawSprite(graphics, PANEL_SPRITE, box.left, box.top, box.panelWidth, box.panelHeight);
        drawAmbientParticles(graphics, box, animationTime);

        int balanceWidth = Math.max(56, Math.min(112, box.panelWidth / 7));
        int titleAvailable = Math.max(1, box.panelWidth - box.padding * 2 - balanceWidth - 4);
        int titleWidth = Math.max(1, Math.min(titleAvailable, Math.max(160, Math.round(box.panelWidth * 0.70f))));
        int titleX = box.left + box.padding;
        drawSprite(graphics, TITLE_SPRITE, titleX, box.top + 5, titleWidth, box.titleHeight - 4);

        Font font = this.font;
        graphics.centeredText(font, Component.literal("✦  DOUBLE LEVELS  ✦"), titleX + titleWidth / 2,
                box.top + Math.max(8, box.titleHeight / 2 - 4), GOLD_LIGHT);
        int balanceX = box.left + box.panelWidth - box.padding - balanceWidth;
        drawSprite(graphics, BALANCE_SPRITE, balanceX, box.top + 8, balanceWidth,
                Math.max(24, box.titleHeight - 16));
        graphics.text(font, Component.literal("ОЧКИ"), balanceX + 10, box.top + 12, 0xffb7ac98);
        graphics.text(font, Component.literal(String.valueOf(points)), balanceX + 10, box.top + 22, GREEN);

        int leftPanelX = box.left + box.padding;
        int leftPanelRight = box.split - box.padding / 2;
        int rightPanelX = box.split + box.padding / 2;
        graphics.fill(leftPanelX, box.contentTop - 3, leftPanelRight, box.contentBottom + 2, 0x6d0b1015);
        graphics.fill(rightPanelX, box.contentTop - 3, box.left + box.panelWidth - box.padding, box.contentBottom + 2, 0x7810151c);
        int sectionWidth = Math.max(1, leftPanelRight - leftPanelX);
        drawSprite(graphics, SECTION_SPRITE, leftPanelX, box.contentTop - 5, sectionWidth,
                Math.max(20, box.titleHeight / 2));
        graphics.centeredText(font, Component.literal("ВЕТКИ РАЗВИТИЯ"), leftPanelX + sectionWidth / 2, box.contentTop + 1, MINT);
        int pages = (UpgradeType.values().length + 5) / 6;
        graphics.centeredText(font, Component.literal("Страница " + (page + 1) + " / " + pages),
                (leftPanelX + leftPanelRight) / 2, box.top + box.panelHeight - Math.max(23, box.padding * 2), 0xffaaa0b5);

        UpgradeType type = UpgradeType.values()[selected];
        drawSelectionAura(graphics, box, animationTime);
        int level = selected < levels.length ? levels[selected] : 0;
        int cost = type.costForNextLevel(level);
        int rightX = box.split + box.padding;
        int rightWidth = box.rightWidth;
        int y = box.contentTop + 1;
        graphics.text(font, Component.literal(type.icon() + "  " + type.displayName()), rightX, y, GOLD_LIGHT);
        y += 17;
        y = graphics.textWithWordWrap(font, Component.literal(type.description()), rightX, y, rightWidth, MINT);
        y += 8;
        graphics.text(font, Component.literal("ПРОГРЕСС   " + level + " / " + type.maxLevel()), rightX, y, 0xffb7afbf);
        y += 14;
        drawBar(graphics, rightX, y, rightWidth, level, type.maxLevel(), animationTime);
        y += 22;
        graphics.text(font, Component.literal("ТЕКУЩИЙ ЭФФЕКТ"), rightX, y, 0xffb7afbf);
        y += 14;
        graphics.textWithWordWrap(font, Component.literal(effectText(type, level)), rightX, y, rightWidth, 0xffeee8da);
        y += 30;
        graphics.text(font, Component.literal("СЛЕДУЮЩИЙ УРОВЕНЬ"), rightX, y, 0xffb7afbf);
        y += 14;
        graphics.textWithWordWrap(font, Component.literal(nextText(type, level)), rightX, y, rightWidth, 0xffd0c8b7);

        int buttonHeight = Math.max(22, Math.min(32, Math.round(box.panelHeight * 0.10f)));
        int buttonY = box.top + box.panelHeight - Math.max(28, box.padding * 2) - buttonHeight;
        int costWidth = Math.min(rightWidth, 220);
        int costX = rightX + Math.max(0, (rightWidth - costWidth) / 2);
        drawSprite(graphics, COST_SPRITE, costX, buttonY - 27, costWidth, 22);
        String price = cost < 0 ? "МАКСИМАЛЬНЫЙ УРОВЕНЬ" : "Стоимость  " + cost + " очков";
        graphics.centeredText(font, Component.literal(price), costX + costWidth / 2, buttonY - 21,
                cost < 0 ? GOLD_LIGHT : (points >= cost ? GREEN : 0xffdd5555));
        if (!notice.isBlank()) {
            int noticeColor = notice.startsWith("Улучшение") || notice.startsWith("✦ +") ? GREEN : 0xffe26b59;
            graphics.textWithWordWrap(font, Component.literal(notice), rightX, box.top + box.panelHeight - 15, rightWidth, noticeColor);
        }
        if (celebrationTicks > 0) {
            drawLevelBurst(graphics, box, animationTime);
            celebrationTicks--;
        }
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    private static void drawTexture(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int width, int height,
                                    int textureWidth, int textureHeight) {
        drawTextureRegion(graphics, texture, x, y, width, height, 0, 0, textureWidth, textureHeight,
                textureWidth, textureHeight);
    }

    private static void drawSprite(GuiGraphicsExtractor graphics, Identifier sprite, int x, int y,
                                   int width, int height) {
        if (width <= 0 || height <= 0) return;
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height);
    }

    private static void drawTextureRegion(GuiGraphicsExtractor graphics, Identifier texture, int x, int y,
                                          int width, int height, int sourceX, int sourceY, int sourceWidth,
                                          int sourceHeight, int textureWidth, int textureHeight) {
        if (width <= 0 || height <= 0 || sourceWidth <= 0 || sourceHeight <= 0) return;
        // GUI textures are intentionally clamped to their source rectangle. This keeps a
        // nine-slice edge from sampling the opposite edge when the window is resized.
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

    /** Keeps decorative corners and rails at pixel scale while resizing the center. */
    private static void drawNineSlice(GuiGraphicsExtractor graphics, Identifier texture, int x, int y,
                                      int width, int height, int textureWidth, int textureHeight, int slice) {
        if (width <= 0 || height <= 0) return;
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

        drawTextureRegion(graphics, texture, x, y, left, top,
                0, 0, sourceXEdge, sourceYEdge, textureWidth, textureHeight);
        drawTextureRegion(graphics, texture, x + width - right, y, right, top,
                textureWidth - sourceXEdge, 0, sourceXEdge, sourceYEdge, textureWidth, textureHeight);
        drawTextureRegion(graphics, texture, x, y + height - bottom, left, bottom,
                0, textureHeight - sourceYEdge, sourceXEdge, sourceYEdge, textureWidth, textureHeight);
        drawTextureRegion(graphics, texture, x + width - right, y + height - bottom, right, bottom,
                textureWidth - sourceXEdge, textureHeight - sourceYEdge, sourceXEdge, sourceYEdge,
                textureWidth, textureHeight);

        if (centerWidth > 0) {
            drawTextureRegion(graphics, texture, x + left, y, centerWidth, top,
                    sourceXEdge, 0, sourceCenterWidth, sourceYEdge, textureWidth, textureHeight);
            drawTextureRegion(graphics, texture, x + left, y + height - bottom, centerWidth, bottom,
                    sourceXEdge, textureHeight - sourceYEdge, sourceCenterWidth, sourceYEdge,
                    textureWidth, textureHeight);
        }
        if (centerHeight > 0) {
            drawTextureRegion(graphics, texture, x, y + top, left, centerHeight,
                    0, sourceYEdge, sourceXEdge, sourceCenterHeight, textureWidth, textureHeight);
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

    /** A nine-slice variant with a fixed-width center emblem. */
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

    /** Crops the source around its center instead of distorting the medieval background. */
    private static void drawTextureCover(GuiGraphicsExtractor graphics, Identifier texture, int x, int y,
                                         int width, int height, int textureWidth, int textureHeight) {
        if (width <= 0 || height <= 0) return;
        double scale = Math.max(width / (double) textureWidth, height / (double) textureHeight);
        int sourceWidth = Math.max(1, Math.min(textureWidth, (int) Math.round(width / scale)));
        int sourceHeight = Math.max(1, Math.min(textureHeight, (int) Math.round(height / scale)));
        int sourceX = (textureWidth - sourceWidth) / 2;
        int sourceY = (textureHeight - sourceHeight) / 2;
        drawTextureRegion(graphics, texture, x, y, width, height, sourceX, sourceY,
                sourceWidth, sourceHeight, textureWidth, textureHeight);
    }

    private void drawAmbientParticles(GuiGraphicsExtractor graphics, Layout box, float time) {
        for (int i = 0; i < 18; i++) {
            double angle = time * (0.12 + (i % 4) * 0.025) + i * 0.91;
            double orbit = 0.48 + 0.035 * Math.sin(time * 0.7 + i);
            int px = box.left + box.panelWidth / 2 + (int) (Math.cos(angle) * box.panelWidth * orbit);
            int py = box.top + box.panelHeight / 2 + (int) (Math.sin(angle * 1.23) * box.panelHeight * 0.48);
            int alpha = 45 + (int) (35 * (0.5 + 0.5 * Math.sin(time * 2.0 + i)));
            int color = (alpha << 24) | ((i % 3 == 0 ? 0xa6 : 0x62) << 16) | ((i % 3 == 0 ? 0xff : 0xb8) << 8) | 0x55;
            graphics.fill(px, py, px + 2, py + 2, color);
            if ((i & 3) == 0) graphics.fill(px - 1, py + 1, px + 4, py + 2, color);
        }
    }

    private void drawSelectionAura(GuiGraphicsExtractor graphics, Layout box, float time) {
        float pulse = 0.5f + 0.5f * (float) Math.sin(time * 3.2);
        int alpha = 22 + (int) (26 * pulse);
        int color = (alpha << 24) | 0x72d94a;
        int x = box.split + box.padding / 2;
        int y = box.contentTop - 3;
        graphics.fill(x, y, x + 2, box.contentBottom + 2, color);
        graphics.fill(x, y, box.left + box.panelWidth - box.padding, y + 2, color);
    }

    private void drawLevelBurst(GuiGraphicsExtractor graphics, Layout box, float time) {
        float progress = 1.0f - celebrationTicks / 32.0f;
        int cx = box.split + box.rightWidth / 2 + box.padding;
        int cy = box.top + box.titleHeight / 2;
        for (int i = 0; i < 16; i++) {
            double angle = i * Math.PI * 2.0 / 16.0 + time * 0.35;
            int radius = 8 + (int) (progress * (26 + (i % 4) * 6));
            int px = cx + (int) (Math.cos(angle) * radius);
            int py = cy + (int) (Math.sin(angle) * radius * 0.55);
            int alpha = Math.max(20, 220 - (int) (progress * 210));
            int color = (alpha << 24) | (i % 2 == 0 ? 0xa6ff55 : 0xffdf68);
            graphics.fill(px - 1, py - 1, px + 2, py + 2, color);
            graphics.fill(px - 3, py, px + 4, py + 1, color);
        }
    }

    private void drawBar(GuiGraphicsExtractor graphics, int x, int y, int width, int level, int max, float time) {
        int gap = Math.max(2, Math.min(5, width / 100));
        int segment = Math.max(4, (width - gap * (max - 1)) / max);
        for (int i = 0; i < max; i++) {
            int segmentX = x + i * (segment + gap);
            drawSprite(graphics, i < level ? PROGRESS_FILLED_SPRITE : PROGRESS_EMPTY_SPRITE,
                    segmentX, y, segment, 14);
            if (i < level) {
                int shine = segmentX + (int) ((0.5 + 0.5 * Math.sin(time * 2.1 + i)) * Math.max(1, segment - 6));
                graphics.fill(shine, y + 4, Math.min(segmentX + segment - 2, shine + 2), y + 5, 0x8feaff9a);
            }
        }
    }

    private String effectText(UpgradeType type, int level) {
        if (level == 0) return "Ветка ещё не изучена.";
        return switch (type) {
            case TITAN -> "+" + (level * 10) + "% здоровья, +" + level + " брони";
            case BERSERK -> "+" + (level * 6) + "% урона и скорости атаки";
            case ETHER_STEP -> "+" + (level * 3) + "% скорости движения";
            case DEEP_MINER -> "Ускорение копания, яркость +" + (level * 20) + "%";
            case FORTUNE -> "Удача " + level + " и шанс бонусных очков";
            case BEASTMASTER -> "Питомцы получают регенерацию и скорость";
            case AGRONOMIST -> "Культуры рядом с игроком растут быстрее";
            case RUNESMITH -> "Зачарованные предметы медленно чинятся";
            case ALCHEMIST -> "Положительные эффекты действуют дольше";
            case SHADOW -> level >= 3 ? "Невидимость во время приседания" : "Подготовка к скрытности";
            case ENGINEER -> "Печи и воронки рядом работают быстрее";
        };
    }

    private String nextText(UpgradeType type, int level) {
        if (level >= type.maxLevel()) return "Ветка полностью изучена.";
        return "Уровень " + (level + 1) + " усилит ветку и откроет новый эффект.";
    }

    @Override
    public boolean isPauseScreen() { return true; }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.setScreenAndShow(new PauseScreen(true));
    }

    private enum TextureKind { BUTTON, BRANCH }

    private static final class MedievalButton extends CustomButtonWidget {
        private final TextureKind textureKind;
        private final boolean selected;
        private boolean hoveredPreviously;

        private MedievalButton(int x, int y, int width, int height, Component message, OnPress onPress,
                               TextureKind textureKind, boolean selected) {
            super(x, y, width, height, message, sprites(textureKind, selected), onPress);
            this.textureKind = textureKind;
            this.selected = selected;
        }

        private static WidgetSprites sprites(TextureKind textureKind, boolean selected) {
            if (textureKind == TextureKind.BRANCH && selected) {
                return new WidgetSprites(BRANCH_SELECTED_SPRITE, BRANCH_SELECTED_SPRITE,
                        BRANCH_SELECTED_SPRITE, BRANCH_SELECTED_SPRITE);
            }
            if (textureKind == TextureKind.BRANCH) {
                return new WidgetSprites(BRANCH_NORMAL_SPRITE, BUTTON_DISABLED_SPRITE,
                        BRANCH_HOVER_SPRITE, BUTTON_DISABLED_SPRITE);
            }
            return new WidgetSprites(BUTTON_NORMAL_SPRITE, BUTTON_DISABLED_SPRITE,
                    BUTTON_HOVER_SPRITE, BUTTON_DISABLED_SPRITE);
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
            boolean hovered = isHoveredOrFocused();
            if (hovered && !hoveredPreviously) playSound(DoubleLevels.UI_HOVER, 0.45f);
            hoveredPreviously = hovered;
            super.extractContents(graphics, mouseX, mouseY, delta);
        }

        @Override
        public void onPress(InputWithModifiers input) {
            playSound(DoubleLevels.UI_CLICK, 0.72f);
            super.onPress(input);
        }

        @Override
        public void updateWidgetNarration(net.minecraft.client.gui.narration.NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    private record Layout(int left, int top, int panelWidth, int panelHeight, int padding, int titleHeight,
                          int contentTop, int contentBottom, int split, int leftWidth, int rightWidth) {}
}























