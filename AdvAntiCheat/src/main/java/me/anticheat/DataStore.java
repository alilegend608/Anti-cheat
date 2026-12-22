package me.anticheat;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

/** Persists lifetime statistics (kicks, bans, lifetime flags) to players.yml. */
public class DataStore {
    private final AdvancedAntiCheat plugin;
    private final File file;
    private YamlConfiguration yml;

    public DataStore(AdvancedAntiCheat plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "players.yml");
        if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
        this.yml = YamlConfiguration.loadConfiguration(file);
    }

    public void load(PlayerData d) {
        ConfigurationSection s = yml.getConfigurationSection("players." + d.uuid);
        if (s == null) return;
        d.lifetimeKicks = s.getInt("kicks", 0);
        d.lifetimeBans = s.getInt("bans", 0);
        d.lastSeen = s.getLong("last-seen", 0);
        for (long t : s.getLongList("kick-times")) d.kickTimes.add(t);
        ConfigurationSection f = s.getConfigurationSection("flags");
        if (f != null) {
            for (String k : f.getKeys(false)) {
                CheckType t = CheckType.find(k);
                if (t != null) d.lifetimeFlags.put(t, f.getInt(k));
            }
        }
    }

    public void put(PlayerData d) {
        String base = "players." + d.uuid;
        yml.set(base + ".name", d.name);
        yml.set(base + ".kicks", d.lifetimeKicks);
        yml.set(base + ".bans", d.lifetimeBans);
        yml.set(base + ".last-seen", d.lastSeen);
        yml.set(base + ".kick-times", d.kickTimes);
        yml.set(base + ".flags", null);
        for (java.util.Map.Entry<CheckType, Integer> e : d.lifetimeFlags.entrySet()) {
            yml.set(base + ".flags." + e.getKey().name(), e.getValue());
        }
    }

    public void save(PlayerData d) {
        put(d);
        flush();
    }

    public void flush() {
        try {
            yml.save(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("Could not save players.yml: " + ex.getMessage());
        }
    }

    /** Find an offline player's stored data by name (or null). */
    public PlayerData lookup(String name) {
        ConfigurationSection s = yml.getConfigurationSection("players");
        if (s == null) return null;
        for (String key : s.getKeys(false)) {
            String n = s.getString(key + ".name");
            if (n != null && n.equalsIgnoreCase(name)) {
                try {
                    PlayerData d = new PlayerData(UUID.fromString(key), n);
                    load(d);
                    return d;
                } catch (IllegalArgumentException ignored) { }
            }
        }
        return null;
    }
}
