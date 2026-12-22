package me.anticheat;

import org.bukkit.scheduler.BukkitRunnable;

/** Counts server ticks and detects server lag (timing checks pause while the server lags). */
public class TickMonitor extends BukkitRunnable {
    private final AdvancedAntiCheat plugin;
    private long tick;
    private long lastNano = System.nanoTime();
    private long lastLagMs;
    private double avgTickMs = 50.0;

    public TickMonitor(AdvancedAntiCheat plugin) {
        this.plugin = plugin;
    }

    public void start() {
        runTaskTimer(plugin, 1L, 1L);
    }

    @Override
    public void run() {
        tick++;
        long now = System.nanoTime();
        double ms = (now - lastNano) / 1_000_000.0;
        lastNano = now;
        avgTickMs = avgTickMs * 0.98 + Math.min(ms, 1000.0) * 0.02;
        if (ms > plugin.settings().lagThresholdMs()) lastLagMs = System.currentTimeMillis();
    }

    public long tick() { return tick; }

    /** Was the server lagging in the last {@code ms} milliseconds? */
    public boolean lagging(long ms) {
        return System.currentTimeMillis() - lastLagMs < ms;
    }

    public double tps() {
        return Math.min(20.0, 1000.0 / Math.max(1.0, avgTickMs));
    }
}
