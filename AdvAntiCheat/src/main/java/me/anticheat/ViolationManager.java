package me.anticheat;

import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.BanList;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Central place for flags: stores violation levels, sends alerts, writes the log
 * and decides when a player gets kicked or banned.
 */
public class ViolationManager {
    private final AdvancedAntiCheat plugin;
    private final Map<UUID, PlayerData> data = new ConcurrentHashMap<>();
    private final Queue<String> logQueue = new ConcurrentLinkedQueue<>();
    private BukkitTask decayTask;
    private BukkitTask logTask;
    private int totalFlagsSession;

    public ViolationManager(AdvancedAntiCheat plugin) {
        this.plugin = plugin;
    }

    public void start() {
        long interval = Math.max(1, plugin.getConfig().getLong("decay.interval-seconds", 30)) * 20L;
        decayTask = Bukkit.getScheduler().runTaskTimer(plugin, this::decay, interval, interval);
        logTask = Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, this::flushLog, 100L, 100L);
    }

    public void restartTasks() {
        if (decayTask != null) decayTask.cancel();
        if (logTask != null) logTask.cancel();
        start();
    }

    public void shutdown() {
        if (decayTask != null) decayTask.cancel();
        if (logTask != null) logTask.cancel();
        flushLog();
    }

    // ---------------------------------------------------------------- data
    public PlayerData data(Player p) {
        PlayerData d = data.get(p.getUniqueId());
        if (d == null) {
            d = new PlayerData(p.getUniqueId(), p.getName());
            plugin.store().load(d);
            data.put(p.getUniqueId(), d);
        }
        d.name = p.getName();
        return d;
    }

    public Collection<PlayerData> all() { return data.values(); }

    /** Finds data by player name: online first, then known in memory, then stored on disk. */
    public PlayerData findByName(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) return data(online);
        for (PlayerData d : data.values()) if (d.name != null && d.name.equalsIgnoreCase(name)) return d;
        PlayerData stored = plugin.store().lookup(name);
        if (stored != null) data.put(stored.uuid, stored);
        return stored;
    }

    public int totalFlagsSession() { return totalFlagsSession; }

    public boolean isExempt(Player p, PlayerData d) {
        long now = System.currentTimeMillis();
        if (now >= d.bypassCheckAt) {
            d.bypassCheckAt = now + 5000;
            String prefix = plugin.settings().exemptPrefix();
            d.bypassCached = p.hasPermission(plugin.settings().bypassPermission())
                    || p.hasMetadata("NPC")
                    || (prefix != null && !prefix.isEmpty() && p.getName().startsWith(prefix));
        }
        if (d.bypassCached) return true;
        if (now < d.exemptUntil) return true;
        if (p.isDead()) return true;
        return plugin.freeze().isFrozen(p.getUniqueId());
    }

    // ---------------------------------------------------------------- flag
    public double flag(Player p, CheckType c, String info) { return flag(p, c, info, 1.0); }

    /** Registers a flag. Returns the new violation level of that check (0 if ignored). */
    public double flag(Player p, CheckType c, String info, double amount) {
        Settings s = plugin.settings();
        if (!s.enabled(c)) return 0;
        PlayerData d = data(p);
        if (isExempt(p, d)) return 0;
        if (Util.ping(p) > s.maxPing()) return 0;

        long now = System.currentTimeMillis();
        double v = d.vl.getOrDefault(c, 0.0) + amount * s.vlPerFlag(c);
        d.vl.put(c, v);
        d.sessionFlags.merge(c, 1, Integer::sum);
        d.lifetimeFlags.merge(c, 1, Integer::sum);
        d.lastFlagTime = now;
        d.history.addFirst(new PlayerData.FlagRecord(now, c, info, v));
        while (d.history.size() > 300) d.history.removeLast();
        totalFlagsSession++;

        log(p, c, info, v);
        alert(p, d, c, info, v, now);

        if (s.punishable(c) && plugin.getConfig().getBoolean("punishments.enabled", true)) {
            checkPunish(p, d, c);
        }
        return v;
    }

    // --------------------------------------------------------------- alerts
    private void alert(Player p, PlayerData d, CheckType c, String info, double v, long now) {
        Settings s = plugin.settings();
        if (!plugin.getConfig().getBoolean("alerts.enabled", true)) return;
        if (v < plugin.getConfig().getDouble("alerts.min-vl", 0.0)) return;
        long cd = plugin.getConfig().getLong("alerts.cooldown-ms", 1500);
        Long last = d.lastAlert.get(c);
        if (last != null && now - last < cd) return;
        d.lastAlert.put(c, now);

        int ping = Util.ping(p);
        String text = s.apply(plugin.getConfig().getString("alerts.format", "{player} {check} {info} {vl}"),
                "player", p.getName(), "check", c.name(), "info", info, "vl", Util.fmt(v),
                "kick", Util.fmt(s.kickVl(c)), "ban", Util.fmt(s.banVl(c)), "ping", String.valueOf(ping),
                "category", c.category.name());

        String hover = "§c" + c.name() + " §8[" + c.category.name() + "]\n§7" + c.description
                + "\n§7Info: §f" + info + "\n§7VL: §c" + Util.fmt(v) + "§8/§c" + Util.fmt(s.kickVl(c)) + " §7(ban at §c" + Util.fmt(s.banVl(c)) + "§7)"
                + "\n§7Total VL: §c" + Util.fmt(d.totalVl()) + "\n§7Ping: §f" + ping + "ms"
                + "\n\n§eClick: /ac check " + p.getName();
        BaseComponent[] comps = new ComponentBuilder(text)
                .event(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new ComponentBuilder(hover).create()))
                .event(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/ac check " + p.getName()))
                .create();

        for (Player staff : Bukkit.getOnlinePlayers()) {
            if (!staff.hasPermission("anticheat.notify")) continue;
            if (!data(staff).alerts) continue;
            staff.spigot().sendMessage(comps);
        }
        if (plugin.getConfig().getBoolean("alerts.console", true)) {
            plugin.getLogger().info(Util.strip(text));
        }
    }

    // ------------------------------------------------------------ punishing
    private void checkPunish(Player p, PlayerData d, CheckType c) {
        if (d.punishing) return;
        Settings s = plugin.settings();
        double v = d.vl.getOrDefault(c, 0.0);
        double total = d.totalVl();
        double totalKick = plugin.getConfig().getDouble("punishments.total-kick-vl", 60.0);
        double totalBan = plugin.getConfig().getDouble("punishments.total-ban-vl", 150.0);

        boolean wantBan = v >= s.banVl(c) || total >= totalBan;
        boolean wantKick = v >= s.kickVl(c) || total >= totalKick;
        if (!wantBan && !wantKick) return;

        long now = System.currentTimeMillis();
        if (wantKick && !wantBan) {
            int window = plugin.getConfig().getInt("punishments.kick.window-minutes", 30);
            int before = plugin.getConfig().getInt("punishments.kick.kicks-before-ban", 3);
            d.kickTimes.removeIf(t -> now - t > window * 60_000L);
            if (before > 0 && d.kickTimes.size() + 1 >= before) wantBan = true;
        }
        d.punishing = true;
        String reason = c.name();
        if (wantBan) ban(p, d, reason);
        else kick(p, d, c, reason);
    }

    private void kick(Player p, PlayerData d, CheckType c, String reason) {
        Settings s = plugin.settings();
        d.kickTimes.add(System.currentTimeMillis());
        d.lifetimeKicks++;
        double mult = plugin.getConfig().getDouble("punishments.kick.vl-after-kick-multiplier", 0.5);
        for (CheckType t : CheckType.values()) {
            Double v = d.vl.get(t);
            if (v != null) d.vl.put(t, v * mult);
        }
        plugin.store().save(d);
        final String name = p.getName();
        if (plugin.getConfig().getBoolean("punishments.kick.broadcast", true)) {
            broadcastStaff(s.msg("kick-broadcast", "player", name, "check", reason));
        }
        plugin.getLogger().info("[Punish] KICK " + name + " (" + reason + ")");
        log(name + " KICKED (" + reason + ")");
        Bukkit.getScheduler().runTask(plugin, () -> {
            if ("command".equalsIgnoreCase(plugin.getConfig().getString("punishments.kick.mode", "builtin"))) {
                runCommands(plugin.getConfig().getStringList("punishments.kick.commands"), name, "Cheating: " + reason, "0");
            } else if (p.isOnline()) {
                p.kickPlayer(s.msg("kick-screen", "check", reason, "player", name));
            }
            d.punishing = false;
        });
    }

    private void ban(Player p, PlayerData d, String reason) {
        Settings s = plugin.settings();
        String durationStr = plugin.getConfig().getString("punishments.ban.duration", "1h");
        long ms = Util.parseDuration(durationStr);
        d.lifetimeBans++;
        d.kickTimes.clear();
        d.vl.clear();
        plugin.store().save(d);
        final String name = p.getName();
        if (plugin.getConfig().getBoolean("punishments.ban.broadcast", true)) {
            broadcastStaff(s.msg("ban-broadcast", "player", name, "check", reason, "duration", durationStr));
        }
        plugin.getLogger().info("[Punish] BAN " + name + " " + durationStr + " (" + reason + ")");
        log(name + " BANNED " + durationStr + " (" + reason + ")");
        Bukkit.getScheduler().runTask(plugin, () -> {
            banName(name, "Cheating: " + reason, ms, durationStr,
                    plugin.getConfig().getString("punishments.ban.mode", "builtin"),
                    plugin.getConfig().getStringList("punishments.ban.commands"));
            if (p.isOnline()) p.kickPlayer(s.msg("ban-screen", "check", reason, "duration", durationStr, "player", name));
            d.punishing = false;
        });
    }

    /** Bans a player name - builtin Bukkit ban list or via configured commands. */
    public void banName(String name, String reason, long ms, String durationStr, String mode, List<String> commands) {
        if ("command".equalsIgnoreCase(mode)) {
            runCommands(commands, name, reason, durationStr);
        } else {
            Date until = new Date(System.currentTimeMillis() + ms);
            Bukkit.getBanList(BanList.Type.NAME).addBan(name, reason, until, "AdvancedAntiCheat");
        }
    }

    public void runCommands(List<String> cmds, String player, String reason, String duration) {
        for (String c : cmds) {
            String cmd = c.replace("{player}", player).replace("{reason}", reason).replace("{duration}", duration);
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
        }
    }

    public void broadcastStaff(String message) {
        for (Player staff : Bukkit.getOnlinePlayers()) {
            if (staff.hasPermission("anticheat.notify")) staff.sendMessage(message);
        }
        plugin.getLogger().info(Util.strip(message));
    }

    // ---------------------------------------------------- shared tick checks
    /**
     * Counts world actions (attack, place, break) per tick - used by the Post check.
     * Returns true when too many actions happened in the same tick.
     */
    public boolean countAction(Player p, PlayerData d, String what) {
        long tick = plugin.tick().tick();
        if (d.actionTick != tick) {
            d.actionTick = tick;
            d.actionCount = 0;
        }
        d.actionCount++;
        int max = plugin.settings().i("post.max-actions-per-tick");
        if (d.actionCount >= max) {
            if (d.actionCount == max) flag(p, CheckType.Post, d.actionCount + " actions in one tick (" + what + ")");
            return true;
        }
        return false;
    }

    /** BadPacketQ (dead/sleeping) and BadPacketR (container open). Returns true if the action is illegal. */
    public boolean illegalState(Player p, PlayerData d, String what) {
        long now = System.currentTimeMillis();
        if (p.isDead() || p.isSleeping()) {
            flag(p, CheckType.BadPacketQ, what + " while " + (p.isDead() ? "dead" : "sleeping"));
            return true;
        }
        if (now - d.lastInventoryOpen > 700) {
            org.bukkit.event.inventory.InventoryType t = p.getOpenInventory().getType();
            if (t != org.bukkit.event.inventory.InventoryType.CRAFTING && t != org.bukkit.event.inventory.InventoryType.CREATIVE) {
                flag(p, CheckType.BadPacketR, what + " while " + t.name() + " GUI is open");
                return true;
            }
        }
        return false;
    }

    // -------------------------------------------------------------- decay
    private void decay() {
        double amount = plugin.getConfig().getDouble("decay.amount", 0.5);
        long now = System.currentTimeMillis();
        Iterator<PlayerData> it = data.values().iterator();
        while (it.hasNext()) {
            PlayerData d = it.next();
            Iterator<Map.Entry<CheckType, Double>> vi = d.vl.entrySet().iterator();
            while (vi.hasNext()) {
                Map.Entry<CheckType, Double> e = vi.next();
                double nv = e.getValue() - amount;
                if (nv <= 0.05) vi.remove();
                else e.setValue(nv);
            }
            Player online = Bukkit.getPlayer(d.uuid);
            if (online == null && now - d.lastSeen > 30 * 60_000L && d.lastSeen > 0) {
                it.remove();
            }
        }
    }

    public void resetPlayer(PlayerData d) {
        d.vl.clear();
        d.sessionFlags.clear();
        d.history.clear();
        d.kickTimes.clear();
        d.xrayBlocks = 0;
        d.xrayHidden = 0;
        d.xrayOres = 0;
    }

    public void resetAll() {
        for (PlayerData d : data.values()) resetPlayer(d);
    }

    // ---------------------------------------------------------------- log
    private void log(Player p, CheckType c, String info, double v) {
        log(p.getName() + " flagged " + c.name() + " [" + info + "] VL=" + Util.fmt(v) + " ping=" + Util.ping(p)
                + " loc=" + p.getWorld().getName() + " " + p.getLocation().getBlockX() + "," + p.getLocation().getBlockY() + "," + p.getLocation().getBlockZ());
    }

    private void log(String line) {
        if (!plugin.getConfig().getBoolean("logging.enabled", true)) return;
        logQueue.add(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()) + " " + line);
    }

    private void flushLog() {
        if (logQueue.isEmpty()) return;
        File dir = new File(plugin.getDataFolder(), "logs");
        if (!dir.exists()) dir.mkdirs();
        File f = new File(dir, "flags-" + new SimpleDateFormat("yyyy-MM-dd").format(new Date()) + ".log");
        try (FileWriter w = new FileWriter(f, true)) {
            String line;
            while ((line = logQueue.poll()) != null) w.write(line + System.lineSeparator());
        } catch (IOException ex) {
            plugin.getLogger().warning("Could not write log: " + ex.getMessage());
        }
    }

    public void cleanOldLogs() {
        int days = plugin.getConfig().getInt("logging.keep-days", 14);
        if (days <= 0) return;
        File dir = new File(plugin.getDataFolder(), "logs");
        File[] files = dir.listFiles();
        if (files == null) return;
        long limit = System.currentTimeMillis() - days * 86_400_000L;
        for (File f : files) if (f.lastModified() < limit) f.delete();
    }

    public List<PlayerData> sortedByVl() {
        List<PlayerData> list = new ArrayList<>(data.values());
        list.sort((a, b) -> Double.compare(b.totalVl(), a.totalVl()));
        return list;
    }
}
