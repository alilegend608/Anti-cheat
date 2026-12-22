package me.anticheat;

import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.vehicle.VehicleEnterEvent;
import org.bukkit.event.vehicle.VehicleExitEvent;

/** Keeps the per-player state in sync (join, quit, teleport, ...). */
public class PlayerListener implements Listener {
    private final AdvancedAntiCheat plugin;
    private final ViolationManager vm;

    public PlayerListener(AdvancedAntiCheat plugin) {
        this.plugin = plugin;
        this.vm = plugin.violations();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        PlayerData d = vm.data(p);
        d.lastJoin = System.currentTimeMillis();
        d.resetMovement(p.getLocation());
        d.alerts = true;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent e) {
        PlayerData d = vm.data(e.getPlayer());
        d.lastSeen = System.currentTimeMillis();
        d.vehicleToggles.clear();
        d.flightToggles.clear();
        plugin.store().save(d);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onTeleport(PlayerTeleportEvent e) {
        Player p = e.getPlayer();
        PlayerData d = vm.data(p);
        d.lastTeleport = System.currentTimeMillis();
        if (e.getTo() != null) d.resetMovement(e.getTo());
        if (e.getCause() == PlayerTeleportEvent.TeleportCause.SPECTATE && p.getGameMode() != GameMode.SPECTATOR) {
            vm.flag(p, CheckType.BadPacketK, "spectator teleport in " + p.getGameMode().name());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent e) {
        PlayerData d = vm.data(e.getPlayer());
        d.lastTeleport = System.currentTimeMillis();
        d.resetMovement(e.getRespawnLocation());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onGameMode(PlayerGameModeChangeEvent e) {
        PlayerData d = vm.data(e.getPlayer());
        d.lastTeleport = System.currentTimeMillis();
        d.airborne = false;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onGlide(EntityToggleGlideEvent e) {
        if (e.getEntity() instanceof Player) {
            vm.data((Player) e.getEntity()).lastGlide = System.currentTimeMillis();
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onVehicleEnter(VehicleEnterEvent e) {
        if (e.getEntered() instanceof Player) {
            Player p = (Player) e.getEntered();
            PlayerData d = vm.data(p);
            d.lastTeleport = System.currentTimeMillis();
            vehicleToggle(p, d);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onVehicleExit(VehicleExitEvent e) {
        if (e.getExited() instanceof Player) {
            Player p = (Player) e.getExited();
            PlayerData d = vm.data(p);
            d.lastTeleport = System.currentTimeMillis();
            d.resetMovement(p.getLocation());
            vehicleToggle(p, d);
        }
    }

    /** BadPacketJ: mounting / dismounting vehicles far too often. */
    private void vehicleToggle(Player p, PlayerData d) {
        long now = System.currentTimeMillis();
        long window = plugin.settings().i("bad-packet-j.window-ms");
        d.vehicleToggles.addLast(now);
        while (!d.vehicleToggles.isEmpty() && now - d.vehicleToggles.peekFirst() > window) d.vehicleToggles.pollFirst();
        if (d.vehicleToggles.size() >= plugin.settings().i("bad-packet-j.toggles")) {
            vm.flag(p, CheckType.BadPacketJ, d.vehicleToggles.size() + " vehicle toggles in " + window + "ms");
            d.vehicleToggles.clear();
        }
    }
}
