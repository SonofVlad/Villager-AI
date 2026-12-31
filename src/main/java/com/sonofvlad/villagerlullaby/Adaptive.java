package com.sonofvlad.villagerlullaby;

import java.util.Locale;
import net.minecraft.server.MinecraftServer;

public final class Adaptive {
    public enum Mode { AUTO, NORMAL, MODERATE, AGGRESSIVE, MAXIMUM }
    public static Mode requested = Mode.AUTO;
    public static Mode current = Mode.NORMAL;
    private static int lastChange = -10000;
    private static final long[] attempts = new long[200], skipped = new long[200];
    private static int slot;
    private static long total, saved;

    public static void tick(MinecraftServer server) {
        slot = (slot + 1) % attempts.length;
        total -= attempts[slot];
        saved -= skipped[slot];
        attempts[slot] = skipped[slot] = 0;
        int tick = server.getTickCount();
        if (tick % 20 == 0) update(tick, server.getAverageTickTimeNanos()/1e6);
    }

    public static void record(boolean skip) {
        attempts[slot]++;
        total++;
        if (skip) {
            skipped[slot]++;
            saved++;
        }
    }

    public static String report(MinecraftServer server) {
        return String.format(Locale.ROOT, "%.2f MSPT | %s (%s) | AI skipped over last 200 ticks: %d/%d (%.1f%%)",
            server.getAverageTickTimeNanos()/1e6, current, requested, saved, total, saved*100.0/Math.max(1,total));
    }

    public static void select(Mode mode) {
        requested = mode;
        current = mode == Mode.AUTO ? Mode.NORMAL : mode;
        lastChange = -10000;
    }

    public static void update(int tick, double ms) {
        if (requested != Mode.AUTO || tick < 100 || tick-lastChange < Config.cooldown) return;
        int level = current.ordinal()-1;
        int next = level;
        while (next < 3 && ms >= Config.thresholds[next]) next++;
        while (next > 0 && ms < Config.thresholds[next-1]-2) next--;
        if (next != level) {
            current = Mode.values()[next+1];
            lastChange = tick;
        }
    }

    public static int interval(int base, int band) {
        int level = current.ordinal()-1;
        return level == 0 ? base : Math.max(base,Config.intervals[level-1][band]);
    }
}
