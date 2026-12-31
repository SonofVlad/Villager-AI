package com.sonofvlad.villagerlullaby;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class VillagerLullaby implements ModInitializer {
    public static final String MOD_ID = "villager_lullaby";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        Config.load();
        LOGGER.info("Villager Lullaby initialized (server-side, transient state only). Config: {}", Config.path());
    }
}
