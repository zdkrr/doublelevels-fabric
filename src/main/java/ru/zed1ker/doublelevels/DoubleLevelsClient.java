package ru.zed1ker.doublelevels;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.core.particles.SimpleParticleType;

/** Registers the real client GUI and its server-synchronised progress data. */
public final class DoubleLevelsClient implements ClientModInitializer {
    private static DoubleLevelsScreen openScreen;
    private static Double storedGamma;
    private static int screenshotTicks;
    private static boolean screenshotOpened;

    @Override
    public void onInitializeClient() {
        ParticleProviderRegistry.getInstance().register(DoubleLevels.LEVEL_SPARK, DoubleLevelsParticle.Provider::new);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(DoubleLevels.MOD_ID, "progress_toast"), DoubleLevelsHud::render);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!Boolean.getBoolean("doublelevels.screenshot") || screenshotOpened) return;
            if (++screenshotTicks < 60) return;
            screenshotOpened = true;
            client.setScreenAndShow(new DoubleLevelsScreen());
        });
ClientPlayNetworking.registerGlobalReceiver(DoubleLevelsPayloads.Progress.TYPE, (payload, context) ->
                context.client().execute(() -> {
                    if (openScreen != null) openScreen.setProgress(payload);
                    if (payload.notice().startsWith("✦ +")) {
                        DoubleLevelsHud.show(payload.notice());
                        context.client().getSoundManager().play(SimpleSoundInstance.forUI(DoubleLevels.UI_SUCCESS, 0.9f));
                    }
                    applyBrightness(payload.levels());
                }));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            if (storedGamma != null) {
                client.options.gamma().set(storedGamma);
                storedGamma = null;
            }
            openScreen = null;
        });
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (!(screen instanceof PauseScreen)) return;
            int buttonWidth = Math.min(220, Math.max(140, scaledWidth - 24));
            int buttonHeight = Math.min(24, Math.max(18, scaledHeight / 18));
            int x = (scaledWidth - buttonWidth) / 2;
            int y = Math.min(scaledHeight - buttonHeight - 10, scaledHeight / 2 + 72);
            Screens.getWidgets(screen).add(DoubleLevelsScreen.createPauseButton(x, y, buttonWidth, buttonHeight, Component.literal("✦ Double Levels"), button -> {
                if (client.player != null) {
                    openScreen = new DoubleLevelsScreen();
                    client.setScreenAndShow(openScreen);
                }
            }));
        });
    }

    private static void applyBrightness(int[] levels) {
        if (levels.length <= 3) return;
        Minecraft client = Minecraft.getInstance();
        if (storedGamma == null) storedGamma = client.options.gamma().get();
        int minerLevel = levels[3];
        client.options.gamma().set(Math.min(2.0, storedGamma + minerLevel * 0.20));
    }
}
















