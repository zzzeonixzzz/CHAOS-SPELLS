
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
        "Зомби рядом!",
        "Паутина повсюду",
        "Золотой час",
        "Метеоритный дождь",
        "Двойное заклинание",
        "Нашествие гигантов",
        "День наоборот",
        "Невидимость",
        "Скорость света",
        "Прыжки выше облаков",
        "Дождь из наковален",
        "Время регенерации",
        "Крипер рядом!",
        "Куриный король",
        "Мир стал маленьким",
        "Хаос начался!"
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

        LOGGER.info("Событие запущено: {}", spell);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
