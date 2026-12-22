package me.anticheat;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

/**
 * Calculates how sure we are that a player is cheating (0 - 99 %).
 *
 * evidence(check)   = weight(check) * min(1, VL / kick-VL)
 * base probability  = 1 - product(1 - 0.85 * evidence)          (independent evidence combines)
 * + recent flag burst, + several different categories, + previous kicks/bans
 * - high ping / server lag reduce the result
 */
public class ConfidenceCalculator {

    public static class Result {
        public double percent;
        public String label;
        public String color;
        public String advice;
        public int recentFlags;
        public int categories;
        public int ping;
        public boolean serverLag;
        public List<CheckType> top = new ArrayList<>();
    }

    private final AdvancedAntiCheat plugin;

    public ConfidenceCalculator(AdvancedAntiCheat plugin) {
        this.plugin = plugin;
    }

    public Result calculate(PlayerData d) {
        Settings s = plugin.settings();
        long now = System.currentTimeMillis();
        Result r = new Result();

        double miss = 1.0;
        List<Map.Entry<CheckType, Double>> evid = new ArrayList<>();
        for (Map.Entry<CheckType, Double> e : d.vl.entrySet()) {
            CheckType c = e.getKey();
            double kick = Math.max(0.5, s.kickVl(c));
            double ev = s.weight(c) * Math.min(1.0, e.getValue() / kick);
            miss *= (1.0 - 0.85 * ev);
            evid.add(new java.util.AbstractMap.SimpleEntry<>(c, ev));
        }
        double p = 1.0 - miss;

        // recent flags (last 2 minutes) and categories (last 10 minutes)
        EnumSet<CheckType.Category> cats = EnumSet.noneOf(CheckType.Category.class);
        int recent = 0;
        for (PlayerData.FlagRecord f : d.history) {
            long age = now - f.time;
            if (age <= 120_000L) recent++;
            if (age <= 600_000L) cats.add(f.check.category);
        }
        r.recentFlags = recent;
        r.categories = cats.size();
        p += (1.0 - p) * Math.min(0.30, recent * 0.03);
        if (cats.size() >= 3) p += (1.0 - p) * 0.12;
        else if (cats.size() == 2) p += (1.0 - p) * 0.05;

        // history of punishments
        double hist = Math.min(0.25, d.lifetimeKicks * 0.04 + d.lifetimeBans * 0.10);
        if (p > 0.05) p += (1.0 - p) * hist;

        // lag compensation
        Player online = Bukkit.getPlayer(d.uuid);
        r.ping = online != null ? Util.ping(online) : 0;
        if (r.ping >= 500) p *= 0.70;
        else if (r.ping >= 250) p *= 0.85;
        r.serverLag = plugin.tick().lagging(60_000L);
        if (r.serverLag) p *= 0.92;

        r.percent = Math.max(0, Math.min(99, Math.round(p * 1000.0) / 10.0));

        evid.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
        for (int i = 0; i < Math.min(5, evid.size()); i++) r.top.add(evid.get(i).getKey());

        double pc = r.percent;
        if (pc < 10) { r.label = "Clean"; r.color = "&a"; r.advice = "No action needed."; }
        else if (pc < 30) { r.label = "Low suspicion"; r.color = "&2"; r.advice = "Probably lag or a legit player. Keep watching."; }
        else if (pc < 55) { r.label = "Suspicious"; r.color = "&e"; r.advice = "Spectate / observe the player."; }
        else if (pc < 75) { r.label = "Likely cheating"; r.color = "&6"; r.advice = "Consider a screenshare: /esmpl freeze <player>"; }
        else if (pc < 90) { r.label = "Very likely cheating"; r.color = "&c"; r.advice = "Freeze for screenshare: /esmpl freeze <player>"; }
        else { r.label = "Almost certainly cheating"; r.color = "&4"; r.advice = "Freeze now: /esmpl freeze <player> (or punish)."; }
        return r;
    }

    public static String bar(double percent, int len) {
        int filled = (int) Math.round(percent / 100.0 * len);
        StringBuilder sb = new StringBuilder("&8[");
        String color = percent < 30 ? "&a" : percent < 55 ? "&e" : percent < 75 ? "&6" : "&c";
        sb.append(color);
        for (int i = 0; i < len; i++) {
            if (i == filled) sb.append("&7");
            sb.append("|");
        }
        sb.append("&8]");
        return sb.toString();
    }
}
