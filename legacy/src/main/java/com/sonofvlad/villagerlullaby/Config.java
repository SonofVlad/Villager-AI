package com.sonofvlad.villagerlullaby;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class Config {
    private static final int CONFIG_VERSION = 2;
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("villager-lullaby.properties");

    public static boolean emeraldStasis = true;
    public static boolean freeRangeThrottling = true;
    public static boolean infiniteVillagerTrades = true;
    public static boolean disableDemandInflation = true;

    public static int fullSpeedDistance = 16;
    public static int mediumDistance = 32;
    public static int farDistance = 48;
    public static int mediumAiInterval = 4;
    public static int farAiInterval = 10;
    public static int dormantAiInterval = 20;
    public static int playerCheckInterval = 20;

    private Config() {
    }

    public static Path path() {
        return PATH;
    }

    public static void load() {
        Properties properties = new Properties();
        if (Files.isRegularFile(PATH)) {
            try (Reader reader = Files.newBufferedReader(PATH)) {
                properties.load(reader);
            } catch (IOException exception) {
                VillagerLullaby.LOGGER.error("Could not read {}. Using defaults.", PATH, exception);
            }
        }

        emeraldStasis = bool(properties, "emerald_stasis", emeraldStasis);
        freeRangeThrottling = bool(properties, "free_range_throttling", freeRangeThrottling);
        infiniteVillagerTrades = bool(properties, "infinite_villager_trades", infiniteVillagerTrades);
        disableDemandInflation = bool(properties, "disable_demand_inflation", disableDemandInflation);

        int configVersion = integer(properties, "config_version", 1);
        int configuredFullDistance = nonNegative(properties, "full_speed_distance", fullSpeedDistance);
        int configuredMediumDistance = atLeast(properties, "medium_distance", mediumDistance, configuredFullDistance);
        int configuredFarDistance = atLeast(properties, "far_distance", farDistance, configuredMediumDistance);

        // Migrate the original untouched 12/32/64 defaults to chunk-aligned
        // 16/32/48 ranges. Preserve any administrator-customized distances.
        if (configVersion < 2
            && configuredFullDistance == 12
            && configuredMediumDistance == 32
            && configuredFarDistance == 64) {
            configuredFullDistance = 16;
            configuredMediumDistance = 32;
            configuredFarDistance = 48;
        }

        fullSpeedDistance = configuredFullDistance;
        mediumDistance = configuredMediumDistance;
        farDistance = configuredFarDistance;
        mediumAiInterval = boundedInterval(properties, "medium_ai_interval", mediumAiInterval);
        farAiInterval = boundedInterval(properties, "far_ai_interval", farAiInterval);
        dormantAiInterval = boundedInterval(properties, "dormant_ai_interval", dormantAiInterval);
        playerCheckInterval = boundedInterval(properties, "player_check_interval", playerCheckInterval);

        Properties normalized = defaults();
        try {
            Files.createDirectories(PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(PATH)) {
                normalized.store(writer, "Villager Lullaby configuration - restart the server after editing");
            }
        } catch (IOException exception) {
            VillagerLullaby.LOGGER.error("Could not write normalized config to {}.", PATH, exception);
        }
    }

    private static Properties defaults() {
        Properties properties = new Properties();
        properties.setProperty("config_version", Integer.toString(CONFIG_VERSION));
        properties.setProperty("emerald_stasis", Boolean.toString(emeraldStasis));
        properties.setProperty("free_range_throttling", Boolean.toString(freeRangeThrottling));
        properties.setProperty("infinite_villager_trades", Boolean.toString(infiniteVillagerTrades));
        properties.setProperty("disable_demand_inflation", Boolean.toString(disableDemandInflation));
        properties.setProperty("full_speed_distance", Integer.toString(fullSpeedDistance));
        properties.setProperty("medium_distance", Integer.toString(mediumDistance));
        properties.setProperty("far_distance", Integer.toString(farDistance));
        properties.setProperty("medium_ai_interval", Integer.toString(mediumAiInterval));
        properties.setProperty("far_ai_interval", Integer.toString(farAiInterval));
        properties.setProperty("dormant_ai_interval", Integer.toString(dormantAiInterval));
        properties.setProperty("player_check_interval", Integer.toString(playerCheckInterval));
        return properties;
    }

    private static boolean bool(Properties properties, String key, boolean fallback) {
        return Boolean.parseBoolean(properties.getProperty(key, Boolean.toString(fallback)));
    }

    private static int nonNegative(Properties properties, String key, int fallback) {
        return Math.max(0, integer(properties, key, fallback));
    }

    private static int atLeast(Properties properties, String key, int fallback, int minimum) {
        return Math.max(minimum, integer(properties, key, fallback));
    }

    private static int boundedInterval(Properties properties, String key, int fallback) {
        return Math.max(1, Math.min(200, integer(properties, key, fallback)));
    }

    private static int integer(Properties properties, String key, int fallback) {
        try {
            return Integer.parseInt(properties.getProperty(key, Integer.toString(fallback)).trim());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
