package me.anticheat;

import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCreativeEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;

/** Inventory related checks: BadPacketA (hotbar slot), BadPacketP (illegal clicks), CrashB (creative action). */
public class InventoryChecks implements Listener {
    private final AdvancedAntiCheat plugin;
    private final ViolationManager vm;
    private final Settings s;

    public InventoryChecks(AdvancedAntiCheat plugin) {
        this.plugin = plugin;
        this.vm = plugin.violations();
        this.s = plugin.settings();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onOpen(InventoryOpenEvent e) {
        if (e.getPlayer() instanceof Player) vm.data((Player) e.getPlayer()).lastInventoryOpen = System.currentTimeMillis();
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHeld(PlayerItemHeldEvent e) {
        Player p = e.getPlayer();
        PlayerData d = vm.data(p);
        if (vm.isExempt(p, d)) return;
        if (e.getNewSlot() == e.getPreviousSlot()) {
            vm.flag(p, CheckType.BadPacketA, "duplicate hotbar slot " + e.getNewSlot());
            if (s.cancelEvents()) e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player)) return;
        Player p = (Player) e.getWhoClicked();
        PlayerData d = vm.data(p);
        if (vm.isExempt(p, d)) return;
        long now = System.currentTimeMillis();

        int raw = e.getRawSlot();
        int size = e.getView().countSlots();
        if (raw != -999 && (raw < 0 || raw >= size)) {
            vm.flag(p, CheckType.BadPacketP, "invalid slot " + raw + " (inventory size " + size + ")");
            if (s.cancelEvents()) e.setCancelled(true);
            return;
        }
        if (e.getClick() == ClickType.NUMBER_KEY && (e.getHotbarButton() < 0 || e.getHotbarButton() > 8)) {
            vm.flag(p, CheckType.BadPacketP, "invalid hotbar button " + e.getHotbarButton());
            if (s.cancelEvents()) e.setCancelled(true);
            return;
        }
        d.invClicks.addLast(now);
        while (!d.invClicks.isEmpty() && now - d.invClicks.peekFirst() > 1000) d.invClicks.pollFirst();
        if (d.invClicks.size() > s.i("bad-packet-p.max-clicks-per-second")) {
            vm.flag(p, CheckType.BadPacketP, d.invClicks.size() + " inventory clicks in 1s");
            d.invClicks.clear();
            if (s.cancelEvents()) e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCreative(InventoryCreativeEvent e) {
        if (!(e.getWhoClicked() instanceof Player)) return;
        Player p = (Player) e.getWhoClicked();
        if (p.getGameMode() != GameMode.CREATIVE) {
            vm.flag(p, CheckType.CrashB, "creative inventory action in " + p.getGameMode().name());
            e.setCancelled(true);
        }
    }
}
