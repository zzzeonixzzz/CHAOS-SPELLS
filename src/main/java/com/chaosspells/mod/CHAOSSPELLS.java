package com.chaosspells.mod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Random;

public class CHAOSSPELLS implements ModInitializer {

    public static final String MOD_ID = "chaos_spells";

    private static final int SPELL_INTERVAL_TICKS = 20 * 60 * 2;
    private static final int RECENT_SPELL_MEMORY = 5;
    private static final Random RANDOM = new Random();

    private int ticksLeft = SPELL_INTERVAL_TICKS;
    private int recentSpellPosition = 0;
    private final int[] recentSpellIndices = {-1, -1, -1, -1, -1};
    private String lastEvent = "Пока нет";

    private record Spell(String name, String... commands) {}

    private static final Spell[] SPELLS = {
        // 1–20: полезные события
        new Spell("Алмазный бонус", "give @a minecraft:diamond 3"),
        new Spell("Изумрудный бонус", "give @a minecraft:emerald 5"),
        new Spell("Золотая лихорадка", "give @a minecraft:gold_ingot 12"),
        new Spell("Железный запас", "give @a minecraft:iron_ingot 16"),
        new Spell("Большой пир", "give @a minecraft:cooked_beef 16", "effect give @a minecraft:saturation 2 1 true"),
        new Spell("Мгновенное лечение", "effect give @a minecraft:instant_health 1 1 true"),
        new Spell("Регенерация", "effect give @a minecraft:regeneration 120 1 true"),
        new Spell("Защитный барьер", "effect give @a minecraft:resistance 120 1 true", "effect give @a minecraft:absorption 120 1 true"),
        new Spell("Скорость света", "effect give @a minecraft:speed 120 2 true"),
        new Spell("Суперкирка", "effect give @a minecraft:haste 120 2 true"),
        new Spell("Высокие прыжки", "effect give @a minecraft:jump_boost 120 3 true"),
        new Spell("Низкая гравитация", "effect give @a minecraft:slow_falling 120 0 true", "effect give @a minecraft:jump_boost 120 2 true"),
        new Spell("Подводное дыхание", "effect give @a minecraft:water_breathing 120 0 true"),
        new Spell("Ночное зрение", "effect give @a minecraft:night_vision 120 0 true"),
        new Spell("Огнестойкость", "effect give @a minecraft:fire_resistance 120 0 true"),
        new Spell("Невидимость", "effect give @a minecraft:invisibility 120 0 true"),
        new Spell("Удача", "effect give @a minecraft:luck 120 1 true"),
        new Spell("Сила", "effect give @a minecraft:strength 120 1 true"),
        new Spell("Поглощение", "effect give @a minecraft:absorption 120 2 true"),
        new Spell("Дельфинья грация", "effect give @a minecraft:dolphins_grace 120 1 true"),

        // 21–40: вредные и смешные события
        new Spell("Куриный десант", "execute at @a run summon minecraft:chicken ~ ~1 ~", "execute at @a run summon minecraft:chicken ~2 ~1 ~", "execute at @a run summon minecraft:chicken ~-2 ~1 ~"),
        new Spell("Слизневый переполох", "execute at @a run summon minecraft:slime ~3 ~1 ~", "execute at @a run summon minecraft:slime ~-3 ~1 ~"),
        new Spell("Овечий парад", "execute at @a run summon minecraft:sheep ~2 ~1 ~", "execute at @a run summon minecraft:sheep ~-2 ~1 ~"),
        new Spell("Зомби-гости", "execute at @a run summon minecraft:zombie ~4 ~1 ~"),
        new Spell("Скелетная вечеринка", "execute at @a run summon minecraft:skeleton ~4 ~1 ~"),
        new Spell("Паутина повсюду", "give @a minecraft:cobweb 6"),
        new Spell("Медлительность", "effect give @a minecraft:slowness 120 1 true"),
        new Spell("Усталость шахтёра", "effect give @a minecraft:mining_fatigue 120 1 true"),
        new Spell("Слабость", "effect give @a minecraft:weakness 120 1 true"),
        new Spell("Кромешная тьма", "effect give @a minecraft:darkness 120 0 true"),
        new Spell("Тошнотворный вихрь", "effect give @a minecraft:nausea 120 0 true"),
        new Spell("Яйцепад", "give @a minecraft:egg 24"),
        new Spell("Снежный обстрел", "give @a minecraft:snowball 32"),
        new Spell("Липкие лапы", "effect give @a minecraft:slowness 120 0 true", "give @a minecraft:honey_bottle 2"),
        new Spell("Сияющие игроки", "effect give @a minecraft:glowing 120 0 true"),
        new Spell("Коровий десант", "execute at @a run summon minecraft:cow ~3 ~1 ~"),
        new Spell("Рыбный дождь", "give @a minecraft:cod 12", "give @a minecraft:salmon 8"),
        new Spell("Песчаный сюрприз", "give @a minecraft:sand 32"),
        new Spell("Фантомные гости", "execute at @a run summon minecraft:phantom ~5 ~8 ~"),
        new Spell("Черепашья скорость", "effect give @a minecraft:slowness 120 2 true", "effect give @a minecraft:resistance 120 1 true"),

        // 41–50: необычные события
        new Spell("Лунный прыжок", "effect give @a minecraft:jump_boost 120 4 true", "effect give @a minecraft:slow_falling 120 0 true"),
        new Spell("Золотой час", "time set day", "weather clear 120"),
        new Spell("Полночь", "time set midnight"),
        new Spell("Дождливая погода", "weather rain 120"),
        new Spell("Сильная гроза", "weather thunder 120"),
        new Spell("Праздничный салют", "give @a minecraft:firework_rocket 16"),
        new Spell("Опытный всплеск", "experience add @a 10 points"),
        new Spell("Пещерное эхо", "effect give @a minecraft:night_vision 120 0 true", "effect give @a minecraft:glowing 120 0 true"),
        new Spell("Фейерверк частиц", "execute at @a run particle minecraft:happy_villager ~ ~1 ~ 1 1 1 0.1 40 force"),
        new Spell("Подарок каждому", "give @a minecraft:cake 1", "give @a minecraft:cookie 16"),

        // 51–60: редкие события
        new Spell("Двойное заклинание"),
        new Spell("Метеоритный переполох", "execute at @a run summon minecraft:magma_cube ~5 ~8 ~", "execute at @a run summon minecraft:magma_cube ~-5 ~8 ~"),
        new Spell("Большое нашествие", "execute at @a run summon minecraft:ravager ~8 ~1 ~"),
        new Spell("Радужный всплеск", "execute at @a run particle minecraft:totem_of_undying ~ ~1 ~ 1 1 1 0.2 80 force", "effect give @a minecraft:glowing 120 0 true"),
        new Spell("Золотой дождь", "give @a minecraft:gold_ingot 32"),
        new Spell("Океанская благодать", "effect give @a minecraft:water_breathing 120 0 true", "effect give @a minecraft:dolphins_grace 120 1 true"),
        new Spell("Ледяное спокойствие", "effect give @a minecraft:slowness 120 0 true", "effect give @a minecraft:resistance 120 2 true", "weather rain 120"),
        new Spell("Счастливый день", "give @a minecraft:golden_apple 2", "experience add @a 20 points", "effect give @a minecraft:luck 120 2 true"),
        new Spell("Сила титана", "effect give @a minecraft:strength 120 2 true", "effect give @a minecraft:resistance 120 2 true", "effect give @a minecraft:health_boost 120 2 true"),
        new Spell("МЕГА ХАОС", "effect give @a minecraft:speed 120 1 true", "effect give @a minecraft:jump_boost 120 2 true", "effect give @a minecraft:glowing 120 0 true", "give @a minecraft:firework_rocket 8")
    };

    @Override
    public void onInitialize() {
        System.out.println("[CHAOS SPELLS] Загружено событий: " + SPELLS.length);

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getPlayerList().getPlayerCount() == 0) {
                return;
            }

            ticksLeft--;

            if (ticksLeft <= 0) {
                launchRandomSpell(server);
                ticksLeft = SPELL_INTERVAL_TICKS;
            }

            if (ticksLeft % 20 == 0) {
                updateActionBar(server);
            }
        });
    }

    private boolean wasRecentlyUsed(int index) {
        for (int recentIndex : recentSpellIndices) {
            if (recentIndex == index) {
                return true;
            }
        }
        return false;
    }

    private void launchRandomSpell(MinecraftServer server) {
        int index;
        do {
            index = RANDOM.nextInt(SPELLS.length);
        } while (wasRecentlyUsed(index));

        recentSpellIndices[recentSpellPosition] = index;
        recentSpellPosition = (recentSpellPosition + 1) % RECENT_SPELL_MEMORY;

        Spell spell = SPELLS[index];
        lastEvent = spell.name();

        server.getPlayerList().broadcastSystemMessage(
            Component.literal("§5§l[CHAOS SPELLS] §dСобытие: §f" + spell.name() + "!"),
            false
        );

        if (index == 50) {
            int secondIndex;
            do {
                secondIndex = RANDOM.nextInt(SPELLS.length - 1);
            } while (wasRecentlyUsed(secondIndex));
            runSpellCommands(server, SPELLS[secondIndex]);
            server.getPlayerList().broadcastSystemMessage(
                Component.literal("§dВторое заклинание: §f" + SPELLS[secondIndex].name() + "!"),
                false
            );
        } else {
            runSpellCommands(server, spell);
        }

        System.out.println("[CHAOS SPELLS] Запущено: " + spell.name());
    }

    private void runSpellCommands(MinecraftServer server, Spell spell) {
        for (String command : spell.commands()) {
            run(server, command);
        }
    }

    private void updateActionBar(MinecraftServer server) {
        int totalSeconds = (ticksLeft + 19) / 20;
        int minutes = totalSeconds / 60;
        int seconds = totalSeconds % 60;
        String timer = String.format("%02d:%02d", minutes, seconds);

        Component message = Component.literal(
            "§dCHAOS SPELLS §8| §eСледующее: §f" + timer +
            " §8| §dБыло: §f" + lastEvent
        );

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.displayClientMessage(message, true);
        }
    }

    private void run(MinecraftServer server, String command) {
        server.getCommands().performPrefixedCommand(
            server.createCommandSourceStack().withSuppressedOutput(),
            command
        );
    }
}
