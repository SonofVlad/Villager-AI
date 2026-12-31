package com.sonofvlad.villagerlullaby;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class Config {
    private static final int CONFIG_VERSION = 3;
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

    public static int cooldown, wakeRadius, wakeTicks, scanTicks;
    public static final int[] thresholds = {25,35,45};
    public static final int[][] intervals = {{5,20,40},{10,20,50},{20,40,100}};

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
        Adaptive.Mode mode;
        try {
            mode = Adaptive.Mode.valueOf(properties.getProperty("adaptive_mode","auto").trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException invalid) {
            mode = Adaptive.Mode.AUTO;
        }
        Adaptive.select(mode);
        normalized.setProperty("adaptive_mode",mode.name().toLowerCase(java.util.Locale.ROOT));
        cooldown = setting(properties,normalized,"cooldown_ticks",200,0,6000);
        wakeRadius = setting(properties,normalized,"wake_radius",12,0,32);
        wakeTicks = setting(properties,normalized,"wake_ticks",100,1,1200);
        scanTicks = setting(properties,normalized,"threat_check_ticks",10,1,100);
        String[] bands = {"medium","far","dormant"};
        for (int i=0; i<3; i++) {
            String prefix = Adaptive.Mode.values()[i+2].name().toLowerCase(java.util.Locale.ROOT);
            thresholds[i] = setting(properties,normalized,prefix+"_mspt",25+i*10,i==0 ? 3 : thresholds[i-1]+1,998+i);
            for (int j=0;j<3;j++) {
                intervals[i][j] = setting(properties,normalized,prefix+"_"+bands[j]+"_interval",intervals[i][j],1,200);
            }
        }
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

    private static int setting(Properties from, Properties to, String key, int fallback, int min, int max) {
        int n = Math.clamp(integer(from,key,fallback),min,max);
        to.setProperty(key,Integer.toString(n));
        return n;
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
