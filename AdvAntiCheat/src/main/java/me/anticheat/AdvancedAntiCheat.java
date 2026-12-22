package me.anticheat;

import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * AdvancedAntiCheat - configurable anti-cheat for Spigot / Paper 1.13+.
 * Flags + violation levels, kick / 1h-ban limits, /ac check (cheat confidence), /esmpl freeze (screenshare).
 */
public class AdvancedAntiCheat extends JavaPlugin {
    private Settings settings;
    private TickMonitor tick;
    private DataStore store;
    private ViolationManager violations;
    private FreezeManager freeze;
    private ConfidenceCalculator confidence;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        settings = new Settings(this);
        store = new DataStore(this);
        tick = new TickMonitor(this);
        violations = new ViolationManager(this);
        freeze = new FreezeManager(this);
        confidence = new ConfidenceCalculator(this);

        tick.start();
        violations.start();
        violations.cleanOldLogs();
        freeze.start();

        Bukkit.getPluginManager().registerEvents(new PlayerListener(this), this);
        Bukkit.getPluginManager().registerEvents(new MovementChecks(this), this);
        Bukkit.getPluginManager().registerEvents(new CombatChecks(this), this);
        Bukkit.getPluginManager().registerEvents(new WorldChecks(this), this);
        Bukkit.getPluginManager().registerEvents(new InventoryChecks(this), this);
        Bukkit.getPluginManager().registerEvents(new FreezeListener(this), this);

        AntiCheatCommand ac = new AntiCheatCommand(this);
        PluginCommand c1 = getCommand("anticheat");
        if (c1 != null) { c1.setExecutor(ac); c1.setTabCompleter(ac); }
        EsmplCommand es = new EsmplCommand(this);
        PluginCommand c2 = getCommand("esmpl");
        if (c2 != null) { c2.setExecutor(es); c2.setTabCompleter(es); }

        for (Player p : Bukkit.getOnlinePlayers()) {
            PlayerData d = violations.data(p);
            d.resetMovement(p.getLocation());
        }
        getLogger().info("AdvancedAntiCheat " + getDescription().getVersion() + " enabled - "
                + CheckType.values().length + " checks loaded.");
    }

    @Override
    public void onDisable() {
        if (violations != null) {
            for (PlayerData d : violations.all()) {
                d.lastSeen = System.currentTimeMillis();
                store.put(d);
            }
            store.flush();
            violations.shutdown();
        }
        if (freeze != null) {
            freeze.save();
            freeze.stop();
        }
        getLogger().info("AdvancedAntiCheat disabled.");
    }

    public void reload() {
        reloadConfig();
        settings.reload();
        violations.restartTasks();
        freeze.start();
    }

    public Settings settings() { return settings; }
    public TickMonitor tick() { return tick; }
    public DataStore store() { return store; }
    public ViolationManager violations() { return violations; }
    public FreezeManager freeze() { return freeze; }
    public ConfidenceCalculator confidence() { return confidence; }
}
