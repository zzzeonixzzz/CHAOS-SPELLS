
package com.chaosspells.mod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

import java.util.Random;

public class CHAOSSPELLS implements ModInitializer {

    public static final String MOD_ID = "chaos_spells";

    private static final int SPELL_INTERVAL = 20 * 10;
    private static final Random RANDOM = new Random();

    private int ticks = 0;

    private static final String[] SPELLS = {
        "Алмазный дождь",
        "Нашествие куриц",
        "Низкая гравитация",
        "Суперкирка",
        "Скорость света",
        "Высокие прыжки",
        "Регенерация",
        "Невидимость",
        "Защитный барьер",
        "Паутина"
    };

    @Override
    public void onInitialize() {
        System.out.println("[CHAOS SPELLS] Мод загружен!");

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getPlayerList().getPlayerCount() == 0) {
                ticks = 0;
                return;
            }

            ticks++;

            if (ticks >= SPELL_INTERVAL) {
                ticks = 0;
                launchRandomSpell(server);
            }
        });
    }

    private void launchRandomSpell(MinecraftServer server) {
        String spell = SPELLS[RANDOM.nextInt(SPELLS.length)];

        server.getPlayerList().broadcastSystemMessage(
            Component.literal("§5§l[CHAOS SPELLS] §dСобытие: §f" + spell + "!"),
            false
        );

        switch (spell) {
            case "Алмазный дождь" ->
                run(server, "execute at @a run summon minecraft:item ~ ~10 ~ {Item:{id:\"minecraft:diamond\",count:1}}");

            case "Нашествие куриц" -> {
                for (int i = 0; i < 10; i++) {
                    run(server, "execute at @a run summon minecraft:chicken ~ ~1 ~");
                }
            }

            case "Низкая гравитация" -> {
                run(server, "effect give @a minecraft:slow_falling 30 0 true");
                run(server, "effect give @a minecraft:jump_boost 30 2 true");
            }

            case "Суперкирка" ->
                run(server, "effect give @a minecraft:haste 30 3 true");

            case "Скорость света" ->
                run(server, "effect give @a minecraft:speed 30 2 true");

            case "Высокие прыжки" ->
                run(server, "effect give @a minecraft:jump_boost 30 4 true");

            case "Регенерация" ->
                run(server, "effect give @a minecraft:regeneration 30 2 true");

            case "Невидимость" ->
                run(server, "effect give @a minecraft:invisibility 30 0 true");

            case "Защитный барьер" -> {
                run(server, "effect give @a minecraft:resistance 30 2 true");
                run(server, "effect give @a minecraft:absorption 30 2 true");
            }

            case "Паутина" ->
                run(server, "give @a minecraft:cobweb 4");
        }

        System.out.println("[CHAOS SPELLS] Запущено: " + spell);
    }

    private void run(MinecraftServer server, String command) {
        server.getCommands().performPrefixedCommand(
            server.createCommandSourceStack(),
            command
        );
    }
}
