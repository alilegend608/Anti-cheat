package me.anticheat;

import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.Iterator;

/** Combat checks: Reach, Aims, AutoClickers, BadPacketC / H / Q / R, Post (attack part). */
public class CombatChecks implements Listener {
    private final AdvancedAntiCheat plugin;
    private final ViolationManager vm;
    private final Settings s;

    public CombatChecks(AdvancedAntiCheat plugin) {
        this.plugin = plugin;
        this.vm = plugin.violations();
        this.s = plugin.settings();
    }

    // ================================================================ attack
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onAttack(EntityDamageByEntityEvent e) {
        if (!(e.getDamager() instanceof Player)) return;
        if (e.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) return;
        final Player p = (Player) e.getDamager();
        Entity target = e.getEntity();
        final PlayerData d = vm.data(p);

        // BadPacketC: attacking yourself
        if (target.getUniqueId().equals(p.getUniqueId())) {
            vm.flag(p, CheckType.BadPacketC, "attacked self");
            if (s.cancelEvents()) e.setCancelled(true);
            return;
        }
        if (vm.isExempt(p, d) || target.hasMetadata("NPC")) return;

        final long now = System.currentTimeMillis();
        d.lastAttack = now;

        // Post: too many actions in one tick
        if (vm.countAction(p, d, "attack") && s.cancelEvents()) {
            e.setCancelled(true);
            return;
        }
        // BadPacketQ / R: attacking while dead / sleeping / container open
        if (vm.illegalState(p, d, "attack")) {
            if (s.cancelEvents()) e.setCancelled(true);
            return;
        }

        // BadPacketH: no swing animation arrives together with the attack
        final long window = s.i("bad-packet-h.window-ms");
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (p.isOnline() && d.lastSwing < now - window) {
                vm.flag(p, CheckType.BadPacketH, "attacked without swinging");
            }
        }, 4L);

        boolean cancel = reach(p, d, target) | aims(p, d, target, now);
        if (cancel && s.cancelEvents()) e.setCancelled(true);
    }

    private boolean reach(Player p, PlayerData d, Entity target) {
        String type = target.getType().name();
        if (type.equals("ENDER_DRAGON") || type.contains("PART")) return false;
        Location eye = p.getEyeLocation();
        BoundingBox bb = target.getBoundingBox().clone().expand(0.1);
        double dist = Util.distanceToBox(eye.toVector(), bb);
        boolean creative = p.getGameMode() == GameMode.CREATIVE;
        double max = creative ? s.d("reach.max-creative") : s.d("reach.max-survival");
        max += s.d("reach.tolerance") + Math.min(Util.ping(p), 400) * s.d("reach.ping-factor");
        if (dist > max) {
            vm.flag(p, CheckType.Reach, "distance " + Util.fmt(dist) + " > " + Util.fmt(max) + " blocks");
            return true;
        }
        return false;
    }

    private boolean aims(Player p, PlayerData d, Entity target, long now) {
        boolean cancel = false;
        Location eye = p.getEyeLocation();
        Vector eyeVec = eye.toVector();
        Vector dir = eye.getDirection();
        BoundingBox bb = target.getBoundingBox().clone();

        // 1) angle between crosshair and hitbox (KillAura)
        double err = 0;
        BoundingBox wide = bb.clone().expand(0.35);
        if (Util.distanceToBox(eyeVec, bb) > 0.01 && wide.rayTrace(eyeVec, dir, 12.0) == null) {
            Vector to = Util.closestPoint(eyeVec, bb).subtract(eyeVec);
            if (to.lengthSquared() > 1.0E-6) err = Math.toDegrees(dir.angle(to));
        }
        double maxErr = s.d("aims.max-angle");
        if (err > maxErr) {
            vm.flag(p, CheckType.Aims, "hit " + Util.fmt(err) + "° outside of the target hitbox", err > 90 ? 2.0 : 1.0);
            cancel = true;
        }

        // 2) aim snaps: big flick right before the hit and then perfectly on target
        if (now - d.lastRotTime < 60 && d.lastRotDelta >= s.d("aims.snap-degrees") && err < 3.0) {
            if (now - d.snapWindowStart > 20_000) {
                d.snapWindowStart = now;
                d.snapHits = 0;
            }
            if (++d.snapHits >= s.i("aims.snap-hits")) {
                vm.flag(p, CheckType.Aims, "aim snaps (" + d.snapHits + " flick hits, last " + Util.fmt(d.lastRotDelta) + "°)", 1.5);
                d.snapHits = 0;
            }
        }

        // 3) multi aura: hitting different entities within the same tick
        if (d.lastTarget != null && !d.lastTarget.equals(target.getUniqueId())
                && now - d.lastTargetTime < s.i("aims.multi-target-ms")) {
            vm.flag(p, CheckType.Aims, "multi-target hit in " + (now - d.lastTargetTime) + "ms");
            cancel = true;
        }
        d.lastTarget = target.getUniqueId();
        d.lastTargetTime = now;
        return cancel;
    }

    // ============================================================= animation
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSwing(PlayerAnimationEvent e) {
        Player p = e.getPlayer();
        PlayerData d = vm.data(p);
        long now = System.currentTimeMillis();
        d.lastSwing = now;
        if (vm.isExempt(p, d)) return;
        if (p.getGameMode() == GameMode.SPECTATOR) return;

        // Only count clicks that are not part of mining / placing: raytrace what the player is looking at
        Location eye = p.getEyeLocation();
        RayTraceResult r;
        try {
            r = p.getWorld().rayTrace(eye, eye.getDirection(), 5.0, FluidCollisionMode.NEVER, true, 0.1, en -> !en.equals(p));
        } catch (Throwable t) {
            return;
        }
        if (r != null && r.getHitEntity() == null && r.getHitBlock() != null) return; // mining / interacting with a block

        d.clicks.addLast(now);
        while (!d.clicks.isEmpty() && now - d.clicks.peekFirst() > 2000) d.clicks.pollFirst();
        if (now - d.lastClickFlag < 1000) return;

        // CPS limit
        int cps = 0;
        for (Iterator<Long> it = d.clicks.descendingIterator(); it.hasNext(); ) {
            if (now - it.next() <= 1000) cps++; else break;
        }
        if (cps > s.d("autoclicker.max-cps")) {
            vm.flag(p, CheckType.AutoClickers, "CPS " + cps + " > " + s.i("autoclicker.max-cps"));
            d.lastClickFlag = now;
            return;
        }

        // click consistency: unnaturally even intervals
        int samples = s.i("autoclicker.samples");
        if (d.clicks.size() >= samples) {
            Long[] arr = d.clicks.toArray(new Long[0]);
            int n = arr.length;
            double[] iv = new double[samples - 1];
            double sum = 0;
            for (int i = 0; i < samples - 1; i++) {
                iv[i] = arr[n - samples + i + 1] - arr[n - samples + i];
                sum += iv[i];
            }
            double mean = sum / iv.length;
            double var = 0;
            for (double v : iv) var += (v - mean) * (v - mean);
            double sd = Math.sqrt(var / iv.length);
            if (mean < 160 && sd < s.d("autoclicker.min-stddev-ms")) {
                vm.flag(p, CheckType.AutoClickers, "too consistent: avg " + Util.fmt(mean) + "ms, deviation " + Util.fmt(sd) + "ms");
                d.lastClickFlag = now;
                d.clicks.clear();
            }
        }
    }

    // ========================================================== interactions
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent e) {
        Player p = e.getPlayer();
        PlayerData d = vm.data(p);
        if (e.getRightClicked().getUniqueId().equals(p.getUniqueId())) {
            vm.flag(p, CheckType.BadPacketC, "interacted with self");
            if (s.cancelEvents()) e.setCancelled(true);
            return;
        }
        if (vm.isExempt(p, d)) return;
        if (vm.illegalState(p, d, "interact entity") && s.cancelEvents()) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent e) {
        if (e.getAction() == Action.PHYSICAL) return;
        Player p = e.getPlayer();
        PlayerData d = vm.data(p);
        if (vm.isExempt(p, d)) return;
        if (e.getAction() == Action.RIGHT_CLICK_BLOCK || e.getAction() == Action.RIGHT_CLICK_AIR) {
            if (vm.illegalState(p, d, "interact") && s.cancelEvents()) e.setCancelled(true);
        }
    }
}
