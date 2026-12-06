
package com.chaosspells.mod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Random;

public class CHAOSSPELLS implements ModInitializer {

    public static final String MOD_ID = "chaos_spells";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static final int SPELL_INTERVAL = 20 * 60 * 2;
    private static int ticks = 0;

    private static final Random RANDOM = new Random();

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
        LOGGER.info("CHAOS SPELLS запущен!");

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            ticks++;

            if (ticks >= SPELL_INTERVAL) {
                ticks = 0;
                launchRandomSpell(server);
            }
        });
    }

    private static void launchRandomSpell(MinecraftServer server) {
        String spell = SPELLS[RANDOM.nextInt(SPELLS.length)];

        server.getPlayerList().broadcastSystemMessage(
            Component.literal("§5§l[CHAOS SPELLS] §r§dСобытие: §f" + spell + "!"),
            false
        );

        switch (spell) {
            case "Алмазный дождь" -> {
                runCommand(server,
                    "execute at @a run summon minecraft:item ~ ~10 ~ {Item:{id:\"minecraft:diamond\",count:1}}");
            }

            case "Нашествие куриц" -> {
                for (int i = 0; i < 3; i++) {
                    runCommand(server,
                        "execute at @a run summon minecraft:chicken ~ ~1 ~");
                }
            }

            case "Низкая гравитация" -> {
                runCommand(server, "effect give @a minecraft:slow_falling 30 0 true");
                runCommand(server, "effect give @a minecraft:jump_boost 30 2 true");
            }

            case "Суперкирка" -> {
                runCommand(server, "effect give @a minecraft:haste 30 3 true");
            }

            case "Скорость света" -> {
                runCommand(server, "effect give @a minecraft:speed 30 2 true");
            }

            case "Высокие прыжки" -> {
                runCommand(server, "effect give @a minecraft:jump_boost 30 4 true");
            }

            case "Регенерация" -> {
                runCommand(server, "effect give @a minecraft:regeneration 30 2 true");
            }

            case "Невидимость" -> {
                runCommand(server, "effect give @a minecraft:invisibility 30 0 true");
            }

            case "Защитный барьер" -> {
                runCommand(server, "effect give @a minecraft:resistance 30 2 true");
                runCommand(server, "effect give @a minecraft:absorption 30 2 true");
            }

            case "Паутина" -> {
                runCommand(server, "give @a minecraft:cobweb 4");
            }
        }

        LOGGER.info("Запущено заклинание: {}", spell);
    }

    private static void runCommand(MinecraftServer server, String command) {
        server.getCommands().performPrefixedCommand(
            server.createCommandSourceStack(),
            command
        );
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
