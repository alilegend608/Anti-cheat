package me.anticheat;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.Iterator;
import java.util.List;

/** Enforces the freeze: no movement, no interaction, no commands; punishes logout. */
public class FreezeListener implements Listener {
    private final AdvancedAntiCheat plugin;
    private final FreezeManager fm;

    public FreezeListener(AdvancedAntiCheat plugin) {
        this.plugin = plugin;
        this.fm = plugin.freeze();
    }

    private boolean frozen(Player p) { return fm.isFrozen(p.getUniqueId()); }

    private void deny(Player p) {
        p.sendMessage(plugin.settings().msg("freeze-no-move"));
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onMove(PlayerMoveEvent e) {
        Player p = e.getPlayer();
        if (!frozen(p)) return;
        Location from = e.getFrom();
        Location to = e.getTo();
        if (to == null) return;
        boolean horizontal = from.getX() != to.getX() || from.getZ() != to.getZ();
        boolean up = to.getY() > from.getY();
        if (horizontal || up) {
            Location back = from.clone();
            back.setYaw(to.getYaw());
            back.setPitch(to.getPitch());
            e.setTo(back);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent e) {
        // block ender pearls / chorus fruit etc. but allow plugin teleports (staff /tp)
        if (frozen(e.getPlayer()) && (e.getCause() == PlayerTeleportEvent.TeleportCause.ENDER_PEARL
                || e.getCause() == PlayerTeleportEvent.TeleportCause.CHORUS_FRUIT)) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        if (frozen(e.getPlayer())) { e.setCancelled(true); deny(e.getPlayer()); }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        if (frozen(e.getPlayer())) { e.setCancelled(true); deny(e.getPlayer()); }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent e) {
        if (frozen(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent e) {
        if (frozen(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent e) {
        if (frozen(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent e) {
        if (e.getEntity() instanceof Player && frozen((Player) e.getEntity())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInvClick(InventoryClickEvent e) {
        if (e.getWhoClicked() instanceof Player && frozen((Player) e.getWhoClicked())
                && plugin.getConfig().getBoolean("freeze.block-inventory", true)) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInvOpen(InventoryOpenEvent e) {
        if (e.getPlayer() instanceof Player && frozen((Player) e.getPlayer())
                && plugin.getConfig().getBoolean("freeze.block-inventory", true)) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        if (e.getEntity() instanceof Player && frozen((Player) e.getEntity())
                && plugin.getConfig().getBoolean("freeze.invulnerable", true)) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamageDealt(EntityDamageByEntityEvent e) {
        if (e.getDamager() instanceof Player && frozen((Player) e.getDamager())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onHunger(FoodLevelChangeEvent e) {
        if (e.getEntity() instanceof Player && frozen((Player) e.getEntity())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent e) {
        Player p = e.getPlayer();
        if (!frozen(p)) return;
        String msg = e.getMessage().substring(1).trim().toLowerCase();
        String label = msg.split(" ")[0];
        if (label.contains(":")) label = label.substring(label.indexOf(':') + 1);
        List<String> allowed = plugin.getConfig().getStringList("freeze.allowed-commands");
        for (String a : allowed) if (a.equalsIgnoreCase(label)) return;
        e.setCancelled(true);
        deny(p);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent e) {
        if (!frozen(e.getPlayer()) || !plugin.getConfig().getBoolean("freeze.private-chat", true)) return;
        Iterator<Player> it = e.getRecipients().iterator();
        while (it.hasNext()) {
            Player r = it.next();
            if (r.equals(e.getPlayer())) continue;
            if (!r.hasPermission("esmpl.use") && !frozen(r)) it.remove();
        }
        e.setFormat(Util.color("&c[Frozen] &r") + e.getFormat());
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        if (!frozen(p)) return;
        FreezeManager.FrozenInfo i = fm.info(p.getUniqueId());
        i.loc = p.getLocation().clone();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!p.isOnline()) return;
            fm.applyEffects(p);
            fm.sendFrozenMessages(p, i.by);
            plugin.violations().broadcastStaff(plugin.settings().msg("freeze-rejoin-staff", "player", p.getName()));
        }, 10L);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        if (!frozen(p)) return;
        if (!plugin.getConfig().getBoolean("freeze.logout-punish.enabled", true)) return;
        String path = "freeze.logout-punish.";
        String durStr = plugin.getConfig().getString(path + "duration", "7d");
        String reason = plugin.getConfig().getString(path + "reason", "Logged out while frozen");
        plugin.violations().banName(p.getName(), reason, Util.parseDuration(durStr), durStr,
                plugin.getConfig().getString(path + "mode", "builtin"),
                plugin.getConfig().getStringList(path + "commands"));
        plugin.violations().broadcastStaff(plugin.settings().msg("freeze-logout-staff", "player", p.getName()));
        fm.all().remove(p.getUniqueId());
        fm.save();
    }
}
