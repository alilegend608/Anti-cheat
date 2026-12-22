package me.anticheat;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** /esmpl freeze system for screenshares. Frozen players survive restarts (frozen.yml). */
public class FreezeManager {

    public static class FrozenInfo {
        public String name;
        public String by;
        public long since;
        public Location loc;
    }

    private final AdvancedAntiCheat plugin;
    private final Map<UUID, FrozenInfo> frozen = new LinkedHashMap<>();
    private final File file;
    private BukkitTask task;
    private long lastChatReminder;

    public FreezeManager(AdvancedAntiCheat plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "frozen.yml");
        load();
    }

    // ------------------------------------------------------------ storage
    private void load() {
        if (!file.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection s = y.getConfigurationSection("frozen");
        if (s == null) return;
        for (String k : s.getKeys(false)) {
            try {
                FrozenInfo i = new FrozenInfo();
                i.name = s.getString(k + ".name", "?");
                i.by = s.getString(k + ".by", "?");
                i.since = s.getLong(k + ".since", System.currentTimeMillis());
                frozen.put(UUID.fromString(k), i);
            } catch (IllegalArgumentException ignored) { }
        }
    }

    public void save() {
        YamlConfiguration y = new YamlConfiguration();
        for (Map.Entry<UUID, FrozenInfo> e : frozen.entrySet()) {
            String b = "frozen." + e.getKey();
            y.set(b + ".name", e.getValue().name);
            y.set(b + ".by", e.getValue().by);
            y.set(b + ".since", e.getValue().since);
        }
        try {
            y.save(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("Could not save frozen.yml: " + ex.getMessage());
        }
    }

    // --------------------------------------------------------------- state
    public boolean isFrozen(UUID id) { return frozen.containsKey(id); }
    public FrozenInfo info(UUID id) { return frozen.get(id); }
    public Map<UUID, FrozenInfo> all() { return frozen; }

    public UUID findFrozenByName(String name) {
        for (Map.Entry<UUID, FrozenInfo> e : frozen.entrySet()) {
            if (e.getValue().name.equalsIgnoreCase(name)) return e.getKey();
        }
        return null;
    }

    public void start() {
        long ticks = Math.max(10, plugin.getConfig().getLong("freeze.reminder-ticks", 40));
        if (task != null) task.cancel();
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::remind, ticks, ticks);
    }

    public void stop() {
        if (task != null) task.cancel();
    }

    // --------------------------------------------------------------- actions
    /** Returns null on success or an error message. */
    public String freeze(CommandSender by, Player target) {
        Settings s = plugin.settings();
        if (target.hasPermission("esmpl.bypass") && !(by instanceof org.bukkit.command.ConsoleCommandSender)) {
            return s.msg("freeze-bypass");
        }
        FrozenInfo i = new FrozenInfo();
        i.name = target.getName();
        i.by = by.getName();
        i.since = System.currentTimeMillis();
        i.loc = target.getLocation().clone();
        frozen.put(target.getUniqueId(), i);
        save();
        applyEffects(target);
        sendFrozenMessages(target, i.by);
        plugin.violations().broadcastStaff(s.msg("freeze-staff", "player", target.getName(), "staff", by.getName()));
        return null;
    }

    public boolean unfreeze(CommandSender by, UUID id) {
        FrozenInfo i = frozen.remove(id);
        if (i == null) return false;
        save();
        Player p = Bukkit.getPlayer(id);
        if (p != null) {
            removeEffects(p);
            p.sendMessage(plugin.settings().msg("freeze-unfrozen"));
            p.sendTitle("", "", 0, 1, 0);
        }
        plugin.violations().broadcastStaff(plugin.settings().msg("unfreeze-staff", "player", i.name, "staff", by.getName()));
        return true;
    }

    public void applyEffects(Player p) {
        if (plugin.getConfig().getBoolean("freeze.blindness", false)) {
            p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, Integer.MAX_VALUE, 0, false, false));
        }
        p.setSprinting(false);
    }

    public void removeEffects(Player p) {
        p.removePotionEffect(PotionEffectType.BLINDNESS);
    }

    public void sendFrozenMessages(Player p, String staff) {
        Settings s = plugin.settings();
        String dur = plugin.getConfig().getString("freeze.logout-punish.duration", "7d");
        for (String line : plugin.getConfig().getStringList("freeze.chat-lines")) {
            p.sendMessage(s.apply(line, "staff", staff, "player", p.getName(), "logout_duration", dur));
        }
        sendTitle(p);
    }

    private void sendTitle(Player p) {
        Settings s = plugin.settings();
        p.sendTitle(s.apply(plugin.getConfig().getString("freeze.title", "&c&lFROZEN")),
                s.apply(plugin.getConfig().getString("freeze.subtitle", "&7Do not log out")), 0, 60, 10);
        p.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                new TextComponent(s.apply(plugin.getConfig().getString("freeze.subtitle", "&7Do not log out"))));
    }

    private void remind() {
        if (frozen.isEmpty()) return;
        long now = System.currentTimeMillis();
        boolean chat = now - lastChatReminder >= plugin.getConfig().getLong("freeze.chat-reminder-seconds", 20) * 1000L;
        if (chat) lastChatReminder = now;
        for (Map.Entry<UUID, FrozenInfo> e : new ArrayList<>(frozen.entrySet())) {
            Player p = Bukkit.getPlayer(e.getKey());
            if (p == null) continue;
            sendTitle(p);
            if (chat) sendFrozenMessages(p, e.getValue().by);
        }
    }

    public List<String> frozenNames() {
        List<String> l = new ArrayList<>();
        for (FrozenInfo i : frozen.values()) l.add(i.name);
        return l;
    }
}
