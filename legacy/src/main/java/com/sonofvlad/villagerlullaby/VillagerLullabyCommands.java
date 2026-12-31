package com.sonofvlad.villagerlullaby;

import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.TypeFilter;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class VillagerLullabyCommands {
    private VillagerLullabyCommands() {
    }

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(
            CommandManager.literal("villagerlullaby")
                .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                .executes(context -> status(context.getSource()))
                .then(CommandManager.literal("status").executes(context -> status(context.getSource())))
                .then(CommandManager.literal("stats").executes(context -> stats(context.getSource())))
                .then(CommandManager.literal("reload").executes(context -> reload(context.getSource())))
                .then(CommandManager.literal("inspect").executes(context -> inspect(context.getSource())))
        );
    }

    private static int status(ServerCommandSource source) {
        String version = FabricLoader.getInstance()
            .getModContainer(VillagerLullaby.MOD_ID)
            .map(container -> container.getMetadata().getVersion().getFriendlyString())
            .orElse("unknown");

        heading(source, "Villager Lullaby " + version);
        line(source, "Emerald stasis: " + enabled(Config.emeraldStasis));
        line(source, "Free-range throttling: " + enabled(Config.freeRangeThrottling));
        line(source, "Infinite villager trades: " + enabled(Config.infiniteVillagerTrades));
        line(source, "Demand inflation disabled: " + enabled(Config.disableDemandInflation));
        line(source, "AI ranges: 0–" + Config.fullSpeedDistance + " = 1/1, "
            + Config.fullSpeedDistance + "–" + Config.mediumDistance + " = 1/" + Config.mediumAiInterval + ", "
            + Config.mediumDistance + "–" + Config.farDistance + " = 1/" + Config.farAiInterval + ", beyond = 1/"
            + Config.dormantAiInterval);
        line(source, "Config: " + Config.path());
        return 1;
    }

    private static int stats(ServerCommandSource source) {
        Map<VillagerMode, Integer> counts = new EnumMap<>(VillagerMode.class);
        int total = 0;

        for (ServerWorld world : source.getServer().getWorlds()) {
            List<? extends VillagerEntity> villagers = world.getEntitiesByType(
                TypeFilter.instanceOf(VillagerEntity.class),
                Entity::isAlive
            );
            total += villagers.size();
            for (VillagerEntity villager : villagers) {
                VillagerMode mode = ((VillagerStateAccess)villager).villagerLullaby$getMode();
                counts.merge(mode, 1, Integer::sum);
            }
        }

        heading(source, "Loaded villagers: " + total);
        for (VillagerMode mode : VillagerMode.values()) {
            line(source, mode.label() + ": " + counts.getOrDefault(mode, 0));
        }
        return total;
    }

    private static int reload(ServerCommandSource source) {
        Config.load();
        source.sendFeedback(() -> Text.literal("[Villager Lullaby] Configuration reloaded.").formatted(Formatting.GREEN), true);
        return 1;
    }

    private static int inspect(ServerCommandSource source) {
        List<? extends VillagerEntity> villagers = source.getWorld().getEntitiesByType(
            TypeFilter.instanceOf(VillagerEntity.class),
            Entity::isAlive
        );

        VillagerEntity nearest = villagers.stream()
            .min(Comparator.comparingDouble(villager -> villager.squaredDistanceTo(source.getPosition())))
            .orElse(null);

        if (nearest == null || nearest.squaredDistanceTo(source.getPosition()) > 32.0 * 32.0) {
            source.sendError(Text.literal("[Villager Lullaby] No loaded villager within 32 blocks."));
            return 0;
        }

        VillagerStateAccess state = (VillagerStateAccess)nearest;
        double distance = Math.sqrt(nearest.squaredDistanceTo(source.getPosition()));
        heading(source, "Nearest villager");
        line(source, "Distance: " + String.format(Locale.ROOT, "%.1f", distance) + " blocks");
        line(source, "Mode: " + state.villagerLullaby$getMode().label());
        int interval = state.villagerLullaby$getAiInterval();
        line(source, interval == 0 ? "AI rate: suspended" : "AI rate: every " + interval + " tick(s)");
        line(source, "Profession: " + nearest.getVillagerData().profession().getKey().map(key -> key.getValue().toString()).orElse("unknown"));
        line(source, "Position: " + nearest.getBlockPos().toShortString());
        return 1;
    }

    private static String enabled(boolean value) {
        return value ? "enabled" : "disabled";
    }

    private static void heading(ServerCommandSource source, String value) {
        source.sendFeedback(() -> Text.literal("[Villager Lullaby] " + value).formatted(Formatting.GOLD), false);
    }

    private static void line(ServerCommandSource source, String value) {
        source.sendFeedback(() -> Text.literal("  " + value).formatted(Formatting.GRAY), false);
    }
}
