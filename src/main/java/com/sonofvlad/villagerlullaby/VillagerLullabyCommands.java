package com.sonofvlad.villagerlullaby;

import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.world.level.entity.EntityTypeTest;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class VillagerLullabyCommands {
    private VillagerLullabyCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
            Commands.literal("villagerlullaby")
                .requires(Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)))
                .executes(context -> status(context.getSource()))
                .then(Commands.literal("status").executes(context -> status(context.getSource())))
                .then(Commands.literal("stats").executes(context -> stats(context.getSource())))
                .then(Commands.literal("reload").executes(context -> reload(context.getSource())))
                .then(Commands.literal("inspect").executes(context -> inspect(context.getSource())))
        );
    }

    private static int status(CommandSourceStack source) {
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

    private static int stats(CommandSourceStack source) {
        Map<VillagerMode, Integer> counts = new EnumMap<>(VillagerMode.class);
        int total = 0;

        for (ServerLevel world : source.getServer().getAllLevels()) {
            List<? extends Villager> villagers = world.getEntities(
                EntityTypeTest.forClass(Villager.class),
                Entity::isAlive
            );
            total += villagers.size();
            for (Villager villager : villagers) {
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

    private static int reload(CommandSourceStack source) {
        Config.load();
        source.sendSuccess(() -> Component.literal("[Villager Lullaby] Configuration reloaded.").withStyle(ChatFormatting.GREEN), true);
        return 1;
    }

    private static int inspect(CommandSourceStack source) {
        List<? extends Villager> villagers = source.getLevel().getEntities(
            EntityTypeTest.forClass(Villager.class),
            Entity::isAlive
        );

        Villager nearest = villagers.stream()
            .min(Comparator.comparingDouble(villager -> villager.distanceToSqr(source.getPosition())))
            .orElse(null);

        if (nearest == null || nearest.distanceToSqr(source.getPosition()) > 32.0 * 32.0) {
            source.sendFailure(Component.literal("[Villager Lullaby] No loaded villager within 32 blocks."));
            return 0;
        }

        VillagerStateAccess state = (VillagerStateAccess)nearest;
        double distance = Math.sqrt(nearest.distanceToSqr(source.getPosition()));
        heading(source, "Nearest villager");
        line(source, "Distance: " + String.format(Locale.ROOT, "%.1f", distance) + " blocks");
        line(source, "Mode: " + state.villagerLullaby$getMode().label());
        int interval = state.villagerLullaby$getAiInterval();
        line(source, interval == 0 ? "AI rate: suspended" : "AI rate: every " + interval + " tick(s)");
        line(source, "Profession: " + nearest.getVillagerData().profession().unwrapKey().map(key -> key.identifier().toString()).orElse("unknown"));
        line(source, "Position: " + nearest.blockPosition().toShortString());
        return 1;
    }

    private static String enabled(boolean value) {
        return value ? "enabled" : "disabled";
    }

    private static void heading(CommandSourceStack source, String value) {
        source.sendSuccess(() -> Component.literal("[Villager Lullaby] " + value).withStyle(ChatFormatting.GOLD), false);
    }

    private static void line(CommandSourceStack source, String value) {
        source.sendSuccess(() -> Component.literal("  " + value).withStyle(ChatFormatting.GRAY), false);
    }
}
