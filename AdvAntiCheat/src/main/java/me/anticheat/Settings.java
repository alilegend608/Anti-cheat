package me.anticheat;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Cached access to config.yml. */
public class Settings {
    private final AdvancedAntiCheat plugin;
    private final Map<String, Double> dCache = new HashMap<>();
    private final Map<String, Boolean> bCache = new HashMap<>();

    private final boolean[] enabled = new boolean[CheckType.values().length];
    private final boolean[] punish = new boolean[CheckType.values().length];
    private final double[] kick = new double[CheckType.values().length];
    private final double[] ban = new double[CheckType.values().length];
    private final double[] weight = new double[CheckType.values().length];
    private final double[] vlMult = new double[CheckType.values().length];

    public Settings(AdvancedAntiCheat plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        dCache.clear();
        bCache.clear();
        FileConfiguration c = plugin.getConfig();
        for (CheckType t : CheckType.values()) {
            int i = t.ordinal();
            String p = "checks." + t.name() + ".";
            enabled[i] = c.getBoolean(p + "enabled", true);
            punish[i] = c.getBoolean(p + "punish", true);
            kick[i] = c.getDouble(p + "kick-vl", t.defKick);
            ban[i] = c.getDouble(p + "ban-vl", t.defBan);
            weight[i] = c.getDouble(p + "confidence-weight", t.weight);
            vlMult[i] = c.getDouble(p + "vl-per-flag", 1.0);
        }
    }

    private FileConfiguration cfg() { return plugin.getConfig(); }

    // ---- per check
    public boolean enabled(CheckType t) { return enabled[t.ordinal()]; }
    public void setEnabled(CheckType t, boolean v) { enabled[t.ordinal()] = v; }
    public boolean punishable(CheckType t) { return punish[t.ordinal()]; }
    public double kickVl(CheckType t) { return kick[t.ordinal()]; }
    public double banVl(CheckType t) { return ban[t.ordinal()]; }
    public double weight(CheckType t) { return weight[t.ordinal()]; }
    public double vlPerFlag(CheckType t) { return vlMult[t.ordinal()]; }

    // ---- thresholds: d("reach.max-survival")
    public double d(String key) {
        Double v = dCache.get(key);
        if (v == null) {
            v = cfg().getDouble("thresholds." + key);
            dCache.put(key, v);
        }
        return v;
    }

    public int i(String key) { return (int) Math.round(d(key)); }

    public boolean thresholdBool(String key) {
        Boolean v = bCache.get(key);
        if (v == null) {
            v = cfg().getBoolean("thresholds." + key);
            bCache.put(key, v);
        }
        return v;
    }

    // ---- general
    public int maxPing() { return cfg().getInt("general.max-ping", 1200); }
    public long joinGraceMs() { return cfg().getLong("general.join-grace-ms", 4000); }
    public long teleportGraceMs() { return cfg().getLong("general.teleport-grace-ms", 1500); }
    public long lagThresholdMs() { return cfg().getLong("general.lag-threshold-ms", 120); }
    public String exemptPrefix() { return cfg().getString("general.exempt-name-prefix", "."); }
    public String bypassPermission() { return cfg().getString("general.bypass-permission", "anticheat.bypass"); }
    public boolean cancelEvents() { return cfg().getBoolean("mitigation.cancel-events", true); }
    public double setbackVl() { return cfg().getDouble("mitigation.setback-after-vl", 3.0); }
    public boolean nofallDamage() { return cfg().getBoolean("mitigation.nofall-apply-damage", true); }

    public String prefix() { return Util.color(cfg().getString("general.prefix", "&8[&cAntiCheat&8] &7")); }

    public String str(String path, String def) { return cfg().getString(path, def); }
    public boolean bool(String path, boolean def) { return cfg().getBoolean(path, def); }
    public double dbl(String path, double def) { return cfg().getDouble(path, def); }
    public int integer(String path, int def) { return cfg().getInt(path, def); }
    public List<String> list(String path) { return cfg().getStringList(path); }

    /** Gets a message from config, replaces {prefix} and key/value placeholders and colors it. */
    public String msg(String key, String... kv) {
        String m = cfg().getString("messages." + key, "&cMissing message: " + key);
        return apply(m, kv);
    }

    public String apply(String m, String... kv) {
        m = m.replace("{prefix}", cfg().getString("general.prefix", "&8[&cAntiCheat&8] &7"));
        for (int i = 0; i + 1 < kv.length; i += 2) {
            m = m.replace("{" + kv[i] + "}", kv[i + 1] == null ? "" : kv[i + 1]);
        }
        return Util.color(m);
    }
}
