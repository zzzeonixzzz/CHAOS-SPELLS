package com.chaosspells.mod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.commands.arguments.EntityArgument;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.SharedSuggestionProvider;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.Random;

public class CHAOSSPELLS implements ModInitializer {
    public static final String MOD_ID = "chaos_spells";
    private static final Random RANDOM = new Random();
    private static final int RECENT_MEMORY = 5;
    private static final Path CONFIG = FabricLoader.getInstance().getConfigDir().resolve("chaos-spells.properties");

    private static int intervalSeconds = 120;
    private static boolean eventsEnabled = true;
    private static boolean counterEnabled = true;

    private int ticksLeft = 2400;
    private int recentPosition = 0;
    private int totalEvents = 0;
    private final int[] recentIndices = {-1, -1, -1, -1, -1};
    private String lastEvent = "Пока нет";
    private int herobrineTicks = 0;
    private int herobrineLookTicks = 0;

    private record Spell(String name, String... commands) {}

    private static final Spell[] SPELLS = {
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
        new Spell("Двойное заклинание"),
        new Spell("Метеоритный переполох", "execute at @a run summon minecraft:magma_cube ~5 ~8 ~", "execute at @a run summon minecraft:magma_cube ~-5 ~8 ~"),
        new Spell("Большое нашествие", "execute at @a run summon minecraft:ravager ~8 ~1 ~"),
        new Spell("Радужный всплеск", "execute at @a run particle minecraft:totem_of_undying ~ ~1 ~ 1 1 1 0.2 80 force", "effect give @a minecraft:glowing 120 0 true"),
        new Spell("Золотой дождь", "give @a minecraft:gold_ingot 32"),
        new Spell("Океанская благодать", "effect give @a minecraft:water_breathing 120 0 true", "effect give @a minecraft:dolphins_grace 120 1 true"),
        new Spell("Ледяное спокойствие", "effect give @a minecraft:slowness 120 0 true", "effect give @a minecraft:resistance 120 2 true", "weather rain 120"),
        new Spell("Счастливый день", "give @a minecraft:golden_apple 2", "experience add @a 20 points", "effect give @a minecraft:luck 120 2 true"),
        new Spell("Сила титана", "effect give @a minecraft:strength 120 2 true", "effect give @a minecraft:resistance 120 2 true", "effect give @a minecraft:health_boost 120 2 true"),
        new Spell("МЕГА ХАОС", "effect give @a minecraft:speed 120 1 true", "effect give @a minecraft:jump_boost 120 2 true", "effect give @a minecraft:glowing 120 0 true", "give @a minecraft:firework_rocket 8"),

        new Spell("Вулканическое пробуждение", "execute at @a run summon minecraft:magma_cube ~4 ~1 ~", "execute at @a run particle minecraft:lava ~ ~1 ~ 2 1 2 0.1 80 force", "effect give @a minecraft:fire_resistance 120 0 true"),
        new Spell("Ледяная буря", "weather rain 120", "execute at @a run particle minecraft:snowflake ~ ~2 ~ 4 2 4 0.05 100 force", "effect give @a minecraft:slowness 15 0 true"),
        new Spell("Гравитационная аномалия", "effect give @a minecraft:levitation 4 1 true", "effect give @a minecraft:slow_falling 120 0 true"),
        new Spell("Эндер-разлом", "execute at @a run summon minecraft:endermite ~3 ~1 ~", "effect give @a minecraft:glowing 120 0 true"),
        new Spell("Армия утопленников", "execute at @a run summon minecraft:drowned ~5 ~1 ~", "execute at @a run summon minecraft:drowned ~-5 ~1 ~"),
        new Spell("Песчаный вихрь", "execute at @a run particle minecraft:cloud ~ ~1 ~ 3 2 3 0.2 100 force", "effect give @a minecraft:blindness 5 0 true"),
        new Spell("Гром небес", "execute at @a run summon minecraft:lightning_bolt ~4 ~ ~", "execute at @a run summon minecraft:lightning_bolt ~-4 ~ ~"),
        new Spell("Портал хаоса", "execute at @a run particle minecraft:reverse_portal ~ ~1 ~ 1 2 1 0.2 120 force", "effect give @a minecraft:resistance 120 0 true"),
        new Spell("Заражённая стая", "execute at @a run summon minecraft:cave_spider ~4 ~1 ~", "execute at @a run summon minecraft:cave_spider ~-4 ~1 ~"),
        new Spell("Радужный шторм", "weather thunder 120", "effect give @a minecraft:glowing 120 0 true", "execute at @a run particle minecraft:witch ~ ~2 ~ 2 2 2 0.1 100 force"),

        new Spell("БОСС: Красный разрушитель", "execute at @a run summon minecraft:ravager ~6 ~1 ~ {CustomName:'{\"text\":\"КРАСНЫЙ РАЗРУШИТЕЛЬ\",\"color\":\"dark_red\",\"bold\":true}',CustomNameVisible:1b}", "execute as @a at @s run effect give @e[type=minecraft:ravager,distance=..64,sort=nearest,limit=1] minecraft:resistance 99999 1 true", "execute as @a at @s run effect give @e[type=minecraft:ravager,distance=..64,sort=nearest,limit=1] minecraft:strength 99999 1 true", "execute as @a at @s run effect give @e[type=minecraft:ravager,distance=..64,sort=nearest,limit=1] minecraft:glowing 99999 0 true"),
        new Spell("БОСС: Король слизней", "execute at @a run summon minecraft:slime ~5 ~1 ~ {Size:4,CustomName:'{\"text\":\"КОРОЛЬ СЛИЗНЕЙ\",\"color\":\"green\",\"bold\":true}',CustomNameVisible:1b}", "execute as @a at @s run effect give @e[type=minecraft:slime,distance=..64,sort=nearest,limit=1] minecraft:resistance 99999 2 true", "execute as @a at @s run effect give @e[type=minecraft:slime,distance=..64,sort=nearest,limit=1] minecraft:glowing 99999 0 true"),
        new Spell("БОСС: Теневой фантом", "execute at @a run summon minecraft:phantom ~5 ~8 ~ {Size:5,CustomName:'{\"text\":\"ТЕНЕВОЙ ФАНТОМ\",\"color\":\"dark_purple\",\"bold\":true}',CustomNameVisible:1b}", "execute as @a at @s run effect give @e[type=minecraft:phantom,distance=..64,sort=nearest,limit=1] minecraft:strength 99999 2 true", "execute as @a at @s run effect give @e[type=minecraft:phantom,distance=..64,sort=nearest,limit=1] minecraft:glowing 99999 0 true"),
        new Spell("СЕКРЕТ: Алмазный дождь", "give @a minecraft:diamond 12", "playsound minecraft:ui.toast.challenge_complete master @a"),
        new Spell("СЕКРЕТ: Золотое благословение", "give @a minecraft:gold_block 4", "effect give @a minecraft:luck 120 4 true"),
        new Spell("СЕКРЕТ: Время остановилось", "effect give @a minecraft:slowness 8 10 true", "effect give @a minecraft:resistance 8 4 true", "execute at @a run particle minecraft:reverse_portal ~ ~1 ~ 1 1 1 0.1 100 force"),
        new Spell("ЛЕГЕНДА: Вторжение драконов", "execute at @a run summon minecraft:phantom ~6 ~10 ~", "execute at @a run summon minecraft:phantom ~-6 ~10 ~", "execute as @a at @s run effect give @e[type=minecraft:phantom,distance=..64,sort=nearest,limit=2] minecraft:glowing 99999 0 true"),
        new Spell("ЛЕГЕНДА: Мега-бонус", "give @a minecraft:diamond_block 2", "give @a minecraft:enchanted_golden_apple 1", "experience add @a 50 points"),
        new Spell("ЛЕГЕНДА: Хаос-марафон", "effect give @a minecraft:speed 120 2 true", "effect give @a minecraft:jump_boost 120 3 true", "effect give @a minecraft:resistance 120 1 true", "give @a minecraft:firework_rocket 32"),
        new Spell("СЕКРЕТ: Двойная легенда", "give @a minecraft:diamond 5", "effect give @a minecraft:strength 120 2 true", "effect give @a minecraft:glowing 120 0 true", "execute at @a run particle minecraft:totem_of_undying ~ ~1 ~ 1 1 1 0.2 100 force"),
        new Spell("ХЕРОБРИН СЛЕДИТ ЗА ТОБОЙ", "execute at @a run summon minecraft:zombie ~ ~ ~-12 {NoAI:1b,Silent:1b,Invulnerable:1b,PersistenceRequired:1b,Tags:[\"chaos_herobrine\"],CustomName:'{\"text\":\"ХЕРОБРИН\"}',CustomNameVisible:1b}"),
        new Spell("Метеоритный дождь", "execute at @a run particle minecraft:flame ~ ~12 ~ 2 1 2 0.02 35 force", "execute at @a run particle minecraft:smoke ~ ~12 ~ 2 1 2 0.02 25 force", "execute at @a run summon minecraft:falling_block ~3 ~18 ~ {BlockState:{Name:'minecraft:magma_block'},Time:1}", "execute at @a run summon minecraft:falling_block ~-3 ~18 ~ {BlockState:{Name:'minecraft:magma_block'},Time:1}", "execute at @a run summon minecraft:falling_block ~ ~20 ~ {BlockState:{Name:'minecraft:magma_block'},Time:1}")
    };

    @Override
    public void onInitialize() {
        loadConfig();
        MortgageSystem.init();
        ticksLeft = intervalSeconds * 20;
        System.out.println("[CHAOS SPELLS] Загружено событий: " + SPELLS.length);

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("chaos")
                .then(Commands.literal("reload").executes(context -> {
                    loadConfig();
                    ticksLeft = intervalSeconds * 20;
                    context.getSource().sendSuccess(() -> Component.literal("§d[CHAOS SPELLS] Настройки обновлены. Интервал: " + intervalSeconds + " сек."), false);
                    return 1;
                }))
                .then(Commands.literal("stats").executes(context -> {
                    context.getSource().sendSuccess(() -> Component.literal("§d[CHAOS SPELLS] Событий запущено: " + totalEvents + " §8| §fПоследнее: " + lastEvent), false);
                    return 1;
                }))
                .then(Commands.literal("list").executes(context -> {
                    context.getSource().sendSuccess(() -> Component.literal("§d[CHAOS SPELLS] Выдача: /chaos give <игрок> <id>. Для метеоритов: meteor_rain"), false);
                    for (int i = 0; i < SPELLS.length; i++) {
                        final int number = i;
                        context.getSource().sendSuccess(() -> Component.literal("§7event_" + number + " §8— §f" + SPELLS[number].name()), false);
                    }
                    return 1;
                }))
                .then(Commands.literal("give")
                    .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("event", StringArgumentType.word())
                            .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                java.util.stream.IntStream.range(0, SPELLS.length).mapToObj(i -> "event_" + i).toList(), builder))
                            .executes(context -> {
                                ServerPlayer target = EntityArgument.getPlayer(context, "player");
                                String id = StringArgumentType.getString(context, "event");
                                int index = id.equalsIgnoreCase("meteor_rain") ? SPELLS.length - 1 : -1;
                                if (id.startsWith("event_")) {
                                    try { index = Integer.parseInt(id.substring(6)); } catch (NumberFormatException ignored) {}
                                }
                                if (index < 0 || index >= SPELLS.length) {
                                    context.getSource().sendFailure(Component.literal("§cНеизвестное событие. Используй /chaos list"));
                                    return 0;
                                }
                                Spell spell = SPELLS[index];
                                for (String command : spell.commands()) {
                                    String targeted = command.replace("@a", target.getGameProfile().name());
                                    context.getSource().getServer().getCommands().performPrefixedCommand(
                                        context.getSource().getServer().createCommandSourceStack().withSuppressedOutput(), targeted);
                                }
                                context.getSource().sendSuccess(() -> Component.literal("§d[CHAOS SPELLS] §f" + spell.name() + " §7запущено для §e" + target.getGameProfile().name()), false);
                                return 1;
                            })
                        )
                    )
                )
            )
        );

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (!eventsEnabled || server.getPlayerList().getPlayerCount() == 0) return;
            ticksLeft--;
            if (ticksLeft <= 0) {
                launchRandomSpell(server);
                ticksLeft = intervalSeconds * 20;
            }
            if (herobrineTicks > 0) {
                herobrineTicks--;
                herobrineLookTicks--;
                if (herobrineLookTicks <= 0) {
                    runServerCommand(server, "execute as @e[tag=chaos_herobrine] at @s run tp @s ~ ~ ~ facing entity @p eyes");
                    herobrineLookTicks = 20;
                }
                if (herobrineTicks == 0) {
                    runServerCommand(server, "kill @e[tag=chaos_herobrine]");
                    server.getPlayerList().broadcastSystemMessage(Component.literal("§7Херобрин исчез..."), false);
                }
            }
            if (counterEnabled && ticksLeft % 20 == 0) updateActionBar(server);
        });
    }

    private void loadConfig() {
        Properties properties = new Properties();
        try {
            Files.createDirectories(CONFIG.getParent());
            if (Files.notExists(CONFIG)) {
                properties.setProperty("interval-seconds", "120");
                properties.setProperty("events-enabled", "true");
                properties.setProperty("counter-enabled", "true");
                try (OutputStream out = Files.newOutputStream(CONFIG)) {
                    properties.store(out, "Edit settings, then run /chaos reload");
                }
            }
            try (InputStream in = Files.newInputStream(CONFIG)) {
                properties.load(in);
            }
            intervalSeconds = Math.max(10, Math.min(3600, Integer.parseInt(properties.getProperty("interval-seconds", "120").trim())));
            eventsEnabled = Boolean.parseBoolean(properties.getProperty("events-enabled", "true").trim());
            counterEnabled = Boolean.parseBoolean(properties.getProperty("counter-enabled", "true").trim());
        } catch (Exception exception) {
            intervalSeconds = 120;
            eventsEnabled = true;
            counterEnabled = true;
            System.err.println("[CHAOS SPELLS] Config error: " + exception.getMessage());
        }
    }

    private boolean wasRecentlyUsed(int index) {
        for (int recent : recentIndices) if (recent == index) return true;
        return false;
    }

    private int chooseEvent() {
        int roll = RANDOM.nextInt(100);
        int start = roll < 60 ? 0 : roll < 85 ? 40 : roll < 97 ? 60 : 70;
        int end = start == 0 ? 40 : start == 40 ? 60 : start == 60 ? 70 : SPELLS.length;
        List<Integer> candidates = new ArrayList<>();
        for (int i = start; i < end; i++) if (!wasRecentlyUsed(i)) candidates.add(i);
        if (candidates.isEmpty()) for (int i = 0; i < SPELLS.length; i++) if (!wasRecentlyUsed(i)) candidates.add(i);
        return candidates.get(RANDOM.nextInt(candidates.size()));
    }

    private String rarityName(int index) {
        if (index >= 70) return "§6§lЛЕГЕНДАРНОЕ";
        if (index >= 60) return "§5§lЭПИЧЕСКОЕ";
        if (index >= 40) return "§9§lРЕДКОЕ";
        return "§aОБЫЧНОЕ";
    }

    private void launchRandomSpell(MinecraftServer server) {
        if (herobrineTicks > 0) {
            runServerCommand(server, "kill @e[tag=chaos_herobrine]");
            herobrineTicks = 0;
        }
        int index = chooseEvent();
        recentIndices[recentPosition] = index;
        recentPosition = (recentPosition + 1) % RECENT_MEMORY;
        Spell spell = SPELLS[index];
        lastEvent = spell.name();
        totalEvents++;

        server.getPlayerList().broadcastSystemMessage(Component.literal("§5§l[CHAOS SPELLS] " + rarityName(index) + " §8» §f" + spell.name() + "!"), false);

        if (spell.name().equals("ХЕРОБРИН СЛЕДИТ ЗА ТОБОЙ")) {
            herobrineTicks = 2400;
            herobrineLookTicks = 20;
            runSpellCommands(server, spell);
            server.getPlayerList().broadcastSystemMessage(Component.literal("§8Кто-то наблюдает за вами из темноты... §7(2 минуты)"), false);
        } else if (index == 50) {
            int second = chooseEvent();
            runSpellCommands(server, SPELLS[second]);
            server.getPlayerList().broadcastSystemMessage(Component.literal("§dВторое заклинание: §f" + SPELLS[second].name() + "!"), false);
        } else {
            runSpellCommands(server, spell);
        }
    }

    private void runServerCommand(MinecraftServer server, String command) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
    }

    private void runSpellCommands(MinecraftServer server, Spell spell) {
        for (String command : spell.commands()) {
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
        }
    }

    private void updateActionBar(MinecraftServer server) {
        int seconds = (ticksLeft + 19) / 20;
        String timer = String.format("%02d:%02d", seconds / 60, seconds % 60);
        Component message = Component.literal("§dCHAOS SPELLS §8| §eСледующее: §f" + timer + " §8| §dСобытий: §f" + totalEvents + " §8| §dБыло: §f" + lastEvent);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) player.displayClientMessage(message, true);
    }
}
