package com.chaosspells.mod;

import com.mojang.brigadier.Command;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;

public final class MortgageSystem {
    private static final int PLOT_RADIUS = 8;
    private static final long PERIOD_TICKS = 24_000L;
    private static final int[] PAYMENTS = {3, 5, 10, 20, 30};
    private static final List<Home> HOMES = new ArrayList<>();
    private static final Map<UUID, ArrayDeque<BlockPos>> DEMOLITION = new HashMap<>();
    private static final Map<UUID, String> DEMOLITION_DIMENSIONS = new HashMap<>();
    private static Path saveFile;

    private static final class Home {
        UUID owner;
        String ownerName;
        String dimension;
        int x, y, z;
        long due;
        int stage;

        Home(UUID owner, String ownerName, String dimension, int x, int y, int z, long due, int stage) {
            this.owner = owner; this.ownerName = ownerName; this.dimension = dimension;
            this.x = x; this.y = y; this.z = z; this.due = due; this.stage = stage;
        }
    }

    private MortgageSystem() {}

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            saveFile = server.getWorldPath(LevelResource.ROOT).resolve("chaos-spells-homes.properties");
            load();
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.player;
            spawnBanker(server);
            Home existingHome = findHome(player.getUUID());
            if (existingHome != null) {
                ServerLevel homeLevel = findLevel(server, existingHome.dimension);
                if (homeLevel != null) placeBoundary(homeLevel, existingHome);
            }
            player.sendSystemMessage(Component.literal("§d§lCHAOS SPELLS — ПАМЯТКА НОВИЧКА"));
            player.sendSystemMessage(Component.literal("§fСобытия происходят автоматически. Команды: §e/chaos list §f— список, §e/chaos stats §f— статистика."));
            player.sendSystemMessage(Component.literal("§6БАНК И ИПОТЕКА: §e/chaos home claim §f— оформить дом (3 алмаза)."));
            player.sendSystemMessage(Component.literal("§e/chaos home pay §f— оплатить, §e/chaos home status §f— долг и срок."));
            player.sendSystemMessage(Component.literal("§7Платёжный период — 20 минут. Просрочки: 3 → 5 → 10 → 20 → 30 алмазов, затем выселение."));
            player.sendSystemMessage(Component.literal("§7На спавне ищи NPC §6БАНКИР§7. Защищён только зарегистрированный участок; чужие дома не трогаются."));
        });

        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (player instanceof ServerPlayer serverPlayer && entity.getTags().contains("chaos_banker")) {
                serverPlayer.sendSystemMessage(Component.literal("§6§lБАНК ХАОСА"));
                serverPlayer.sendSystemMessage(Component.literal("§eОформить ипотеку: §f/chaos home claim"));
                serverPlayer.sendSystemMessage(Component.literal("§eОплатить платёж: §f/chaos home pay"));
                serverPlayer.sendSystemMessage(Component.literal("§eПосмотреть долг: §f/chaos home status"));
                serverPlayer.sendSystemMessage(Component.literal("§7Один игрок — один дом. Защита действует в радиусе 8 блоков от таблички."));
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        });

        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            if (player instanceof ServerPlayer serverPlayer) return !isProtected(serverPlayer, pos);
            return true;
        });

        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (player instanceof ServerPlayer serverPlayer && isProtected(serverPlayer, hit.getBlockPos())) {
                return InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("chaos")
                .then(Commands.literal("home")
                    .then(Commands.literal("claim").executes(context -> claim(context.getSource().getPlayerOrException())))
                    .then(Commands.literal("pay").executes(context -> pay(context.getSource().getPlayerOrException())))
                    .then(Commands.literal("status").executes(context -> status(context.getSource().getPlayerOrException())))
                )
                .then(Commands.literal("help").executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    player.sendSystemMessage(Component.literal("§dCHAOS SPELLS — ПОМОЩЬ"));
                    player.sendSystemMessage(Component.literal("§e/chaos list §7— события; §e/chaos stats §7— статистика"));
                    player.sendSystemMessage(Component.literal("§e/chaos home claim §7— зарегистрировать дом"));
                    player.sendSystemMessage(Component.literal("§e/chaos home pay §7— оплатить ипотеку"));
                    player.sendSystemMessage(Component.literal("§e/chaos home status §7— долг и статус"));
                    return Command.SINGLE_SUCCESS;
                }))
            )
        );

        ServerTickEvents.END_SERVER_TICK.register(MortgageSystem::tick);
    }

    private static void spawnBanker(MinecraftServer server) {
        ServerLevel level = server.overworld();
        int spawnX = level.getLevelData().getXSpawn();
        int spawnY = level.getLevelData().getYSpawn();
        int spawnZ = level.getLevelData().getZSpawn();
        double x = spawnX + 0.5;
        double y = spawnY + 1.0;
        double z = spawnZ + 0.5;
        String command = "execute in minecraft:overworld positioned " + x + " " + y + " " + z
            + " unless entity @e[type=minecraft:villager,tag=chaos_banker,distance=..128]"
            + " run summon minecraft:villager ~ ~ ~ {Tags:[\"chaos_banker\"],NoAI:1b,Invulnerable:1b,"
            + "PersistenceRequired:1b,CustomName:'{\"text\":\"БАНКИР\",\"color\":\"gold\",\"bold\":true}',CustomNameVisible:1b}";
        server.getCommands().performPrefixedCommand(
            server.createCommandSourceStack().withSuppressedOutput(), command);
    }

    private static int claim(ServerPlayer player) {
        if (findHome(player.getUUID()) != null) {
            player.sendSystemMessage(Component.literal("§cУ тебя уже есть зарегистрированный дом. Используй /chaos home status."));
            return 0;
        }
        if (player.getInventory().countItem(Items.DIAMOND) < PAYMENTS[0]) {
            player.sendSystemMessage(Component.literal("§cДля оформления ипотеки нужно 3 алмаза."));
            return 0;
        }
        BlockPos pos = player.blockPosition();
        String dimension = player.level().dimension().toString();
        for (Home other : HOMES) {
            if (other.dimension.equals(dimension) && horizontalDistanceSquared(other.x, other.z, pos.getX(), pos.getZ()) < 18 * 18) {
                player.sendSystemMessage(Component.literal("§cУчасток пересекается с домом игрока " + other.ownerName + ". Найди другое место."));
                return 0;
            }
        }
        takeDiamonds(player, PAYMENTS[0]);
        Home home = new Home(player.getUUID(), player.getGameProfile().name(), dimension,
            pos.getX(), pos.getY(), pos.getZ(), player.level().getGameTime() + PERIOD_TICKS, 0);
        HOMES.add(home);
        placeOwnerSign(player, home);
        placeBoundary((ServerLevel) player.level(), home);
        save();
        player.sendSystemMessage(Component.literal("§aДом зарегистрирован! Списано 3 алмаза. Первый платёж 3 алмаза через 20 минут."));
        player.sendSystemMessage(Component.literal("§7Защищён участок радиусом 8 блоков вокруг таблички. Не ломай табличку."));
        return Command.SINGLE_SUCCESS;
    }

    private static int pay(ServerPlayer player) {
        Home home = findHome(player.getUUID());
        if (home == null) {
            player.sendSystemMessage(Component.literal("§cУ тебя нет ипотеки. Оформи её: /chaos home claim"));
            return 0;
        }
        int amount = PAYMENTS[Math.min(home.stage, PAYMENTS.length - 1)];
        if (player.getInventory().countItem(Items.DIAMOND) < amount) {
            player.sendSystemMessage(Component.literal("§cНужно " + amount + " алмазов. У тебя: " + player.getInventory().countItem(Items.DIAMOND) + "."));
            return 0;
        }
        takeDiamonds(player, amount);
        ServerLevel level = findLevel(((ServerLevel) player.level()).getServer(), home.dimension);
        long now = level == null ? player.level().getGameTime() : level.getGameTime();
        home.stage = 0;
        home.due = now + PERIOD_TICKS;
        updateOwnerSign(((ServerLevel) player.level()).getServer(), home, "АКТИВНА", PAYMENTS[0]);
        save();
        player.sendSystemMessage(Component.literal("§aПлатёж " + amount + " алмазов принят банком! Следующий срок через 20 минут."));
        return Command.SINGLE_SUCCESS;
    }

    private static int status(ServerPlayer player) {
        Home home = findHome(player.getUUID());
        if (home == null) {
            player.sendSystemMessage(Component.literal("§eДом не зарегистрирован. Подойди к банкиру и используй /chaos home claim."));
            return Command.SINGLE_SUCCESS;
        }
        int amount = PAYMENTS[Math.min(home.stage, PAYMENTS.length - 1)];
        long remaining = Math.max(0, home.due - player.level().getGameTime());
        long minutes = (remaining + 1199) / 1200;
        player.sendSystemMessage(Component.literal("§6ТВОЯ НЕДВИЖИМОСТЬ"));
        player.sendSystemMessage(Component.literal("§fВладелец: §e" + home.ownerName + " §8| §fСтатус: §aИПОТЕКА"));
        player.sendSystemMessage(Component.literal("§fСледующий платёж: §e" + amount + " алмазов"));
        player.sendSystemMessage(Component.literal("§fДо срока: §eоколо " + minutes + " мин."));
        player.sendSystemMessage(Component.literal("§fКоординаты таблички: §e" + home.x + " " + home.y + " " + home.z));
        return Command.SINGLE_SUCCESS;
    }

    private static void tick(MinecraftServer server) {
        long now = server.overworld().getGameTime();
        Iterator<Home> iterator = HOMES.iterator();
        while (iterator.hasNext()) {
            Home home = iterator.next();
            if (home.due > now) continue;
            home.stage++;
            home.due = now + PERIOD_TICKS;
            ServerPlayer owner = server.getPlayerList().getPlayer(home.owner);
            if (home.stage >= PAYMENTS.length) {
                if (owner != null) owner.sendSystemMessage(Component.literal("§c§lБАНК КОНФИСКОВАЛ ТВОЙ ДОМ! Начинается разборка постройки."));
                startDemolition(server, home);
                iterator.remove();
            } else {
                int next = PAYMENTS[home.stage];
                if (owner != null) owner.sendSystemMessage(Component.literal("§cПросрочка ипотеки! Теперь нужно заплатить " + next + " алмазов. /chaos home pay"));
                updateOwnerSign(server, home, "ПРОСРОЧКА", next);
            }
            save();
        }
        processDemolition(server);
    }

    private static void startDemolition(MinecraftServer server, Home home) {
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        ServerLevel level = findLevel(server, home.dimension);
        if (level != null) {
            clearBoundary(level, home);
            for (int x = home.x - 5; x <= home.x + 5; x++) {
                for (int y = home.y; y <= home.y + 7; y++) {
                    for (int z = home.z - 5; z <= home.z + 5; z++) {
                        BlockPos pos = new BlockPos(x, y, z);
                        if (!level.getBlockState(pos).isAir() && !level.getBlockState(pos).is(Blocks.BEDROCK)
                            && !level.getBlockState(pos).is(Blocks.END_PORTAL) && !level.getBlockState(pos).is(Blocks.END_PORTAL_FRAME)) {
                            queue.add(pos);
                        }
                    }
                }
            }
        }
        if (!queue.isEmpty()) {
            DEMOLITION.put(home.owner, queue);
            DEMOLITION_DIMENSIONS.put(home.owner, home.dimension);
        }
        save();
    }

    private static void processDemolition(MinecraftServer server) {
        Iterator<Map.Entry<UUID, ArrayDeque<BlockPos>>> iterator = DEMOLITION.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, ArrayDeque<BlockPos>> entry = iterator.next();
            // Each tick removes only a few blocks in the original home dimension.
            ArrayDeque<BlockPos> queue = entry.getValue();
            ServerLevel level = findLevel(server, DEMOLITION_DIMENSIONS.get(entry.getKey()));
            int removed = 0;
            if (level != null) {
                while (!queue.isEmpty() && removed < 4) {
                    BlockPos pos = queue.removeFirst();
                    if (!level.getBlockState(pos).isAir()) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                    removed++;
                }
            } else {
                queue.clear();
            }
            if (queue.isEmpty()) {
                DEMOLITION_DIMENSIONS.remove(entry.getKey());
                iterator.remove();
            }
        }
    }

    private static boolean isProtected(ServerPlayer player, BlockPos pos) {
        String dimension = player.level().dimension().toString();
        for (Home home : HOMES) {
            if (!home.dimension.equals(dimension)) continue;
            if (player.getUUID().equals(home.owner)) continue;
            if (Math.abs(pos.getX() - home.x) <= PLOT_RADIUS && Math.abs(pos.getZ() - home.z) <= PLOT_RADIUS
                && pos.getY() >= home.y - 2 && pos.getY() <= home.y + 8) return true;
        }
        return false;
    }

    private static void placeBoundary(ServerLevel level, Home home) {
        int minX = home.x - PLOT_RADIUS;
        int maxX = home.x + PLOT_RADIUS;
        int minZ = home.z - PLOT_RADIUS;
        int maxZ = home.z + PLOT_RADIUS;
        int y = home.y;

        for (int x = minX; x <= maxX; x++) {
            placeBoundaryCarpet(level, new BlockPos(x, y, minZ));
            placeBoundaryCarpet(level, new BlockPos(x, y, maxZ));
        }
        for (int z = minZ + 1; z < maxZ; z++) {
            placeBoundaryCarpet(level, new BlockPos(minX, y, z));
            placeBoundaryCarpet(level, new BlockPos(maxX, y, z));
        }
    }

    private static void placeBoundaryCarpet(ServerLevel level, BlockPos pos) {
        BlockPos below = pos.below();
        if (level.getBlockState(pos).isAir()
            && level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
            level.setBlock(pos, Blocks.RED_CARPET.defaultBlockState(), 3);
        }
    }

    private static void clearBoundary(ServerLevel level, Home home) {
        int minX = home.x - PLOT_RADIUS;
        int maxX = home.x + PLOT_RADIUS;
        int minZ = home.z - PLOT_RADIUS;
        int maxZ = home.z + PLOT_RADIUS;
        int y = home.y;

        for (int x = minX; x <= maxX; x++) {
            clearBoundaryCarpet(level, new BlockPos(x, y, minZ));
            clearBoundaryCarpet(level, new BlockPos(x, y, maxZ));
        }
        for (int z = minZ + 1; z < maxZ; z++) {
            clearBoundaryCarpet(level, new BlockPos(minX, y, z));
            clearBoundaryCarpet(level, new BlockPos(maxX, y, z));
        }
    }

    private static void clearBoundaryCarpet(ServerLevel level, BlockPos pos) {
        if (level.getBlockState(pos).is(Blocks.RED_CARPET)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
    }

    private static void placeOwnerSign(ServerPlayer player, Home home) {
        BlockPos sign = player.blockPosition();
        ServerLevel level = (ServerLevel) player.level();
        if (level.getBlockState(sign).isAir() && level.getBlockState(sign.below()).isSolid()) {
            level.setBlock(sign, Blocks.OAK_SIGN.defaultBlockState(), 3);
            String messages = """
                {front_text:{messages:['{"text":"ЧАСТНАЯ СОБСТВЕННОСТЬ"}','{"text":"Владелец: %s"}','{"text":"Ипотека: АКТИВНА"}','{"text":"Платёж: 3 алмаза"}']}}
                """.formatted(home.ownerName);
            runDataCommand(((ServerLevel) player.level()).getServer(), sign, messages);
        } else {
            player.sendSystemMessage(Component.literal("§eНе удалось поставить табличку автоматически. Участок всё равно зарегистрирован."));
        }
    }

    private static void updateOwnerSign(MinecraftServer server, Home home, String state, int amount) {
        BlockPos sign = new BlockPos(home.x, home.y, home.z);
        String messages = """
            {front_text:{messages:['{"text":"ЧАСТНАЯ СОБСТВЕННОСТЬ"}','{"text":"Владелец: %s"}','{"text":"Ипотека: %s"}','{"text":"Платёж: %s алмаза"}']}}
            """.formatted(home.ownerName, state, amount);
        runDataCommand(server, sign, messages);
    }

    private static void runDataCommand(MinecraftServer server, BlockPos pos, String nbt) {
        String command = "data merge block " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + nbt;
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
    }

    private static void takeDiamonds(ServerPlayer player, int amount) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize() && amount > 0; i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.is(Items.DIAMOND)) continue;
            int taken = Math.min(amount, stack.getCount());
            stack.shrink(taken);
            amount -= taken;
            if (stack.isEmpty()) inventory.setItem(i, ItemStack.EMPTY);
        }
        player.getInventory().setChanged();
    }

    private static Home findHome(UUID owner) {
        for (Home home : HOMES) if (home.owner.equals(owner)) return home;
        return null;
    }

    private static long horizontalDistanceSquared(int x1, int z1, int x2, int z2) {
        long dx = (long)x1 - x2, dz = (long)z1 - z2;
        return dx * dx + dz * dz;
    }

    private static ServerLevel findLevel(MinecraftServer server, String dimension) {
        for (ServerLevel level : server.getAllLevels()) {
            if (level.dimension().toString().equals(dimension)) return level;
        }
        return null;
    }

    private static void load() {
        HOMES.clear();
        if (saveFile == null || !Files.exists(saveFile)) return;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(saveFile)) {
            p.load(in);
            int count = Integer.parseInt(p.getProperty("count", "0"));
            for (int i = 0; i < count; i++) {
                String prefix = "home." + i + ".";
                HOMES.add(new Home(UUID.fromString(p.getProperty(prefix + "owner")),
                    p.getProperty(prefix + "name"), p.getProperty(prefix + "dimension"),
                    Integer.parseInt(p.getProperty(prefix + "x")), Integer.parseInt(p.getProperty(prefix + "y")),
                    Integer.parseInt(p.getProperty(prefix + "z")), Long.parseLong(p.getProperty(prefix + "due")),
                    Integer.parseInt(p.getProperty(prefix + "stage"))));
            }
        } catch (Exception e) {
            System.err.println("[CHAOS SPELLS] Не удалось загрузить ипотеки: " + e.getMessage());
        }
    }

    private static void save() {
        if (saveFile == null) return;
        Properties p = new Properties();
        p.setProperty("count", Integer.toString(HOMES.size()));
        for (int i = 0; i < HOMES.size(); i++) {
            Home h = HOMES.get(i);
            String prefix = "home." + i + ".";
            p.setProperty(prefix + "owner", h.owner.toString());
            p.setProperty(prefix + "name", h.ownerName);
            p.setProperty(prefix + "dimension", h.dimension);
            p.setProperty(prefix + "x", Integer.toString(h.x));
            p.setProperty(prefix + "y", Integer.toString(h.y));
            p.setProperty(prefix + "z", Integer.toString(h.z));
            p.setProperty(prefix + "due", Long.toString(h.due));
            p.setProperty(prefix + "stage", Integer.toString(h.stage));
        }
        try {
            Files.createDirectories(saveFile.getParent());
            try (OutputStream out = Files.newOutputStream(saveFile)) {
                p.store(out, "CHAOS SPELLS mortgage data");
            }
        } catch (Exception e) {
            System.err.println("[CHAOS SPELLS] Не удалось сохранить ипотеки: " + e.getMessage());
        }
    }
}
