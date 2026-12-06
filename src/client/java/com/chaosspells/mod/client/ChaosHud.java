
package com.chaosspells.mod.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public class ChaosHud {

    private static int secondsLeft = 120;
    private static String lastEvent = "Ожидание события";

    public static void update(int seconds, String event) {
        secondsLeft = Math.max(0, seconds);
        lastEvent = event;
    }

    public static void register() {
        HudElementRegistry.attachElementAfter(
            VanillaHudElements.MISC_OVERLAYS,
            Identifier.fromNamespaceAndPath("chaos_spells", "chaos_hud"),
            (graphics, deltaTracker) -> {
                Minecraft minecraft = Minecraft.getInstance();

                if (minecraft.player == null) {
                    return;
                }

                int minutes = secondsLeft / 60;
                int seconds = secondsLeft % 60;

                String timer = String.format("%02d:%02d", minutes, seconds);

                int width = 155;
                int height = 48;
                int x = graphics.guiWidth() - width - 8;
                int y = 8;

                graphics.fill(x, y, x + width, y + height, 0xCC171225);
                graphics.fill(x, y, x + width, y + 2, 0xFFAA55FF);

                graphics.drawString(
                    minecraft.font,
                    "CHAOS SPELLS",
                    x + 8, y + 6,
                    0xFFFFB8FF,
                    true
                );

                graphics.drawString(
                    minecraft.font,
                    "Следующее: " + timer,
                    x + 8, y + 19,
                    0xFFFFFFFF,
                    true
                );

                String event = lastEvent;
                if (minecraft.font.width(event) > width - 16) {
                    event = minecraft.font.substrByWidth(event, width - 24) + "...";
                }

                graphics.drawString(
                    minecraft.font,
                    "Последнее: " + event,
                    x + 8, y + 33,
                    0xFFD8C8FF,
                    true
                );
            }
        );
    }
}
