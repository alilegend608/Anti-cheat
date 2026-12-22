package me.anticheat;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Steerable;
import org.bukkit.entity.Vehicle;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.event.player.PlayerToggleSprintEvent;
import org.bukkit.event.player.PlayerVelocityEvent;
import org.bukkit.event.vehicle.VehicleMoveEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.List;

/**
 * Movement related checks: Simulation (speed / fly / jump), WallClimb, NoFallA, Timer, NegativeTimer,
 * NoSlowA/B, AntiKB, EntityControl and several BadPacket checks (B, D, E, F, G, I, K, L, M, O, T, U),
 * AimModulo360 and AimDuplicateLook.
 */
public class MovementChecks implements Listener {
    private final AdvancedAntiCheat plugin;
    private final ViolationManager vm;
    private final Settings s;

    public MovementChecks(AdvancedAntiCheat plugin) {
        this.plugin = plugin;
        this.vm = plugin.violations();
        this.s = plugin.settings();
        Bukkit.getScheduler().runTaskTimer(plugin, this::periodic, 40L, 20L);
    }

    // ===================================================================== MOVE
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent e) {
        Player p = e.getPlayer();
        PlayerData d = vm.data(p);
        Location from = e.getFrom();
        Location to = e.getTo();
        if (to == null || from.getWorld() != to.getWorld()) return;
        if (vm.isExempt(p, d)) {
            d.resetMovement(to);
            return;
        }

        // BadPacketT: invalid numbers
        if (!Util.validNumber(to.getX()) || !Util.validNumber(to.getY()) || !Util.validNumber(to.getZ())
                || !Util.validNumber(to.getYaw()) || !Util.validNumber(to.getPitch())
                || Math.abs(to.getX()) > 3.0E7 || Math.abs(to.getZ()) > 3.0E7) {
            vm.flag(p, CheckType.BadPacketT, "invalid position/rotation values");
            if (s.cancelEvents()) e.setCancelled(true);
            return;
        }

        long now = System.currentTimeMillis();
        boolean posChanged = from.getX() != to.getX() || from.getY() != to.getY() || from.getZ() != to.getZ();
        boolean rotChanged = from.getYaw() != to.getYaw() || from.getPitch() != to.getPitch();
        boolean grace = now - d.lastTeleport < s.teleportGraceMs() || now - d.lastJoin < s.joinGraceMs();
        boolean lagging = plugin.tick().lagging(2000);

        if (rotChanged) rotationChecks(e, p, d, from, to, now, grace);
        if (grace) {
            d.resetMovement(to);
            return;
        }
        timer(p, d, now, lagging);
        if (!posChanged) {
            stallCheck(p, d, to);
            return;
        }
        positionChecks(e, p, d, from, to, now, lagging);
    }

    // ------------------------------------------------------------ rotation
    private void rotationChecks(PlayerMoveEvent e, Player p, PlayerData d, Location from, Location to, long now, boolean grace) {
        float dyaw = to.getYaw() - from.getYaw();
        float dpitch = to.getPitch() - from.getPitch();

        if (Math.abs(to.getYaw()) > 360.0f) d.rawYaw = true;

        // BadPacketD: pitch outside -90..90
        if (Math.abs(to.getPitch()) > 90.001f) {
            vm.flag(p, CheckType.BadPacketD, "pitch=" + Util.fmt(to.getPitch()));
            to.setPitch(Math.max(-90f, Math.min(90f, to.getPitch())));
            e.setTo(to);
        }

        // AimModulo360: >320 degrees between two packets. Only with servers that give raw (un-normalized) yaw.
        if (!grace && d.rawYaw && Math.abs(dyaw) > s.d("aim-modulo360.max-delta")) {
            vm.flag(p, CheckType.AimModulo360, "yaw delta " + Util.fmt(Math.abs(dyaw)));
        }

        // AimDuplicateLook: exactly the same rotation delta again and again
        float ay = Math.abs(dyaw), ap = Math.abs(dpitch);
        if (ay >= s.d("aim-duplicate-look.min-delta") && ay == d.lastAbsDyaw && ap == d.lastAbsDpitch) {
            d.dupLook++;
            if (d.dupLook >= s.i("aim-duplicate-look.repeat")) {
                vm.flag(p, CheckType.AimDuplicateLook, "same rotation delta " + Util.fmt(ay) + " x" + d.dupLook);
                d.dupLook = 0;
            }
        } else {
            d.dupLook = 0;
        }
        d.lastAbsDyaw = ay;
        d.lastAbsDpitch = ap;

        d.prevYaw = from.getYaw();
        d.prevPitch = from.getPitch();
        d.lastRotDelta = Math.max(Util.angleDiff(to.getYaw(), from.getYaw()), ap);
        d.lastRotTime = now;
    }

    // --------------------------------------------------------------- timer
    private void timer(Player p, PlayerData d, long now, boolean lagging) {
        long nano = System.nanoTime();
        if (d.lastMoveNano == 0) {
            d.lastMoveNano = nano;
            return;
        }
        long delta = nano - d.lastMoveNano;
        d.lastMoveNano = nano;
        if (lagging || delta > 300_000_000L) {
            d.timerBalance = 0;
            d.slowStart = 0;
            d.slowCount = 0;
            return;
        }

        // Timer: sending packets faster than 20 per second
        d.timerBalance += 50_000_000.0 - delta;
        if (d.timerBalance < -100_000_000.0) d.timerBalance = -100_000_000.0;
        double maxBal = s.d("timer.max-balance-ms") * 1e6 + Math.min(Util.ping(p), 200) * 0.25e6;
        if (d.timerBalance > maxBal) {
            double bal = d.timerBalance;
            d.timerBalance -= 50_000_000.0;
            if (now - d.timerWindowStart > s.d("timer.violation-window-ms")) {
                d.timerWindowStart = now;
                d.timerViolations = 0;
            }
            d.timerViolations++;
            if (d.timerViolations >= s.i("timer.violations-to-flag")) {
                vm.flag(p, CheckType.Timer, "balance +" + (int) (bal / 1e6) + "ms (game speed too high)");
                d.timerViolations = 0;
            }
        }

        // NegativeTimer: sustained movement that is slower than 20 ticks per second
        if (delta > 120_000_000L) {
            d.slowStart = 0;
            d.slowCount = 0;
            return;
        }
        if (d.slowStart == 0) {
            d.slowStart = nano;
            d.slowCount = 0;
            return;
        }
        d.slowCount++;
        int samples = s.i("negative-timer.samples");
        if (d.slowCount >= samples) {
            double elapsed = (nano - d.slowStart) / 1e6;
            double speed = samples * 50.0 / elapsed;
            if (speed < s.d("negative-timer.min-speed")) {
                vm.flag(p, CheckType.NegativeTimer, "timer speed " + Util.fmt(speed) + "x (delayed packets)");
            }
            d.slowStart = 0;
            d.slowCount = 0;
        }
    }

    // ------------------------------------------------- stalling in the air
    private void stallCheck(Player p, PlayerData d, Location to) {
        if (p.isInsideVehicle() || p.getAllowFlight() || p.isFlying() || p.isGliding() || p.isSleeping()
                || Util.isCreativeLike(p)) {
            d.stallCount = 0;
            return;
        }
        if (Util.onGround(to) || Util.inLiquid(to) || Util.inClimbable(to)) {
            d.stallCount = 0;
            return;
        }
        d.stallCount++;
        if (d.stallCount >= s.i("bad-packet-e.stall-events")) {
            if (!Util.nearSpecial(to) && !Util.entityGround(to)) {
                vm.flag(p, CheckType.BadPacketE, "only rotation packets while hovering (" + d.stallCount + ")");
            }
            d.stallCount = 0;
        }
    }

    // ------------------------------------------------------------ position
    private void positionChecks(PlayerMoveEvent e, Player p, PlayerData d, Location from, Location to, long now, boolean lagging) {
        double dx = to.getX() - from.getX();
        double dy = to.getY() - from.getY();
        double dz = to.getZ() - from.getZ();
        double h = Math.sqrt(dx * dx + dz * dz);
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        boolean consecutive = d.lastLoc != null && d.lastPosTime != 0 && now - d.lastPosTime < 150;
        d.lastPosTime = now;
        boolean setback = false;

        // ---- riding: BadPacketB
        if (p.isInsideVehicle()) {
            if (h > s.d("bad-packet-b.max-horizontal")) {
                vm.flag(p, CheckType.BadPacketB, "moved " + Util.fmt(h) + " blocks while riding");
            }
            d.resetMovement(to);
            return;
        }

        // ---- BadPacketL: impossible single-packet distance
        if (dist > s.d("bad-packet-l.max-distance") && !p.isGliding()) {
            vm.flag(p, CheckType.BadPacketL, "moved " + Util.fmt(dist) + " blocks in one packet");
            if (s.cancelEvents()) {
                e.setCancelled(true);
                return;
            }
        }

        boolean flyOk = p.getAllowFlight() || p.isFlying() || Util.isCreativeLike(p);
        boolean ground = Util.onGround(to);
        boolean liquid = Util.inLiquid(to);
        boolean climb = Util.inClimbable(to);
        if (liquid) d.lastLiquid = now;
        if (climb) d.lastClimb = now;
        if (Util.onIce(to)) d.lastIce = now;
        boolean liquidRecent = now - d.lastLiquid < 600;
        boolean climbRecent = now - d.lastClimb < 600;
        boolean ice = now - d.lastIce < 1000;
        boolean velGrace = now - d.lastVelocity < 1200;
        int speedAmp = Util.speedAmp(p);

        // ---- BadPacketK: noclip in non-spectator modes
        if (p.getGameMode() != GameMode.SPECTATOR && !p.isSleeping() && h > 0.05) {
            Block feet = Util.blockAt(to);
            Block head = Util.block(to.getWorld(), Util.floor(to.getX()), Util.floor(to.getY() + 1.0), Util.floor(to.getZ()));
            if (Util.isOccluding(feet) && Util.isOccluding(head)) {
                d.noclipCount++;
                if (d.noclipCount >= s.i("bad-packet-k.noclip-events")) {
                    double v = vm.flag(p, CheckType.BadPacketK, "moving inside solid blocks (noclip)");
                    if (v >= s.setbackVl()) setback = true;
                    d.noclipCount = 0;
                }
            } else {
                d.noclipCount = 0;
            }
        }

        // ---- BadPacketM: sprinting and sneaking at the same time
        if (p.isSprinting() && p.isSneaking() && !p.isSwimming() && h > 0.1) {
            if (++d.sprintSneakCount >= s.i("bad-packet-m.events")) {
                vm.flag(p, CheckType.BadPacketM, "sprint + sneak together");
                d.sprintSneakCount = 0;
            }
        } else {
            d.sprintSneakCount = 0;
        }

        // ---- NoSlowB: sprinting without food
        if (p.isSprinting() && p.getFoodLevel() <= 6 && !p.getAllowFlight() && h > 0.15
                && (p.getGameMode() == GameMode.SURVIVAL || p.getGameMode() == GameMode.ADVENTURE)) {
            if (++d.noSlowBCount >= s.i("no-slow-b.events")) {
                vm.flag(p, CheckType.NoSlowB, "sprinting with food level " + p.getFoodLevel());
                d.noSlowBCount = 0;
            }
        } else {
            d.noSlowBCount = 0;
        }

        // ---- NoSlowA: moving at normal speed while using an item
        if (p.isHandRaised() && ground && d.lastGround && !flyOk && !velGrace && !ice && !liquidRecent) {
            double max = s.d("no-slow-a.max-horizontal") * (1 + 0.2 * (speedAmp + 1));
            if (h > max) {
                if (++d.noSlowACount >= s.i("no-slow-a.events")) {
                    vm.flag(p, CheckType.NoSlowA, "speed " + Util.fmt(h) + " while using item (max " + Util.fmt(max) + ")");
                    d.noSlowACount = 0;
                    setback = true;
                }
            } else {
                d.noSlowACount = Math.max(0, d.noSlowACount - 1);
            }
        } else {
            d.noSlowACount = Math.max(0, d.noSlowACount - 1);
        }

        boolean skipSim = flyOk || p.isGliding() || p.isRiptiding() || p.isSleeping()
                || now - d.lastGlide < 2500 || (p.isSwimming() && false);

        // ---- NoFall tracking
        if (!skipSim) fallTracking(p, d, to, ground, liquid || liquidRecent, climb || climbRecent, dy, now);
        else {
            d.airborne = false;
            d.peakY = to.getY();
        }

        if (!skipSim && !lagging) {
            // ---- Simulation: horizontal speed
            if (consecutive && !velGrace) {
                double max = (liquidRecent ? s.d("simulation.liquid-max-horizontal") : s.d("simulation.max-horizontal"))
                        * (1 + s.d("simulation.speed-effect-multiplier") * (speedAmp + 1));
                if (ice) max *= s.d("simulation.ice-multiplier");
                if (h > max) {
                    d.simBuf += h > max * 1.6 ? 2 : 1;
                    if (d.simBuf >= s.d("simulation.buffer")) {
                        double v = vm.flag(p, CheckType.Simulation, "speed " + Util.fmt(h) + " > max " + Util.fmt(max) + " b/tick");
                        d.simBuf = s.d("simulation.buffer") - 1;
                        if (v >= s.setbackVl()) setback = true;
                    }
                } else {
                    d.simBuf = Math.max(0, d.simBuf - 0.5);
                }
            } else if (velGrace) {
                d.simBuf = 0;
            }

            // ---- Simulation: vertical (gravity prediction) / WallClimb
            boolean noGravityEffect = Util.hasAnyEffect(p, "SLOW_FALLING", "LEVITATION");
            if (!ground && !liquidRecent && !climbRecent && !noGravityEffect) {
                d.airTicks++;
                boolean wall = Util.touchingWall(to);
                if (consecutive && d.airTicks >= 2 && !velGrace) {
                    double predicted = (d.lastDy - 0.08) * 0.98;
                    if (dy - predicted > s.d("simulation.vertical-tolerance")) {
                        d.flyBuf++;
                        if (d.flyBuf >= s.d("simulation.fly-buffer") && !Util.nearSpecial(to) && !Util.entityGround(to)) {
                            double v = vm.flag(p, wall ? CheckType.WallClimb : CheckType.Simulation,
                                    (wall ? "climbing wall, " : "gravity, ") + "dy=" + Util.fmt(dy) + " expected<=" + Util.fmt(predicted));
                            d.flyBuf = s.d("simulation.fly-buffer") - 1;
                            if (v >= s.setbackVl()) setback = true;
                        }
                    } else {
                        d.flyBuf = Math.max(0, d.flyBuf - 0.5);
                    }
                }
                // WallClimb: total height gained along a wall
                if (wall && dy > 0) {
                    d.wallAcc += dy;
                    if (d.wallAcc > s.d("wall-climb.max-climb") && !Util.nearSpecial(to)) {
                        double v = vm.flag(p, CheckType.WallClimb, "climbed " + Util.fmt(d.wallAcc) + " blocks along a wall");
                        d.wallAcc = 0;
                        if (v >= s.setbackVl()) setback = true;
                    }
                } else if (dy < 0) {
                    d.wallAcc = 0;
                }
            } else {
                d.airTicks = 0;
                d.flyBuf = 0;
                d.wallAcc = 0;
            }

            // ---- Simulation: jump height
            if (consecutive && d.lastGround && !ground && dy > 0 && !velGrace && !liquidRecent && !climbRecent) {
                double maxJump = 0.42 + 0.1 * (Util.jumpAmp(p) + 1) + s.d("simulation.jump-tolerance");
                if (dy > maxJump && !Util.nearSpecial(to)) {
                    double v = vm.flag(p, CheckType.Simulation, "jump height " + Util.fmt(dy) + " > " + Util.fmt(maxJump));
                    if (v >= s.setbackVl()) setback = true;
                }
            }
        } else if (skipSim) {
            d.airTicks = 0;
            d.flyBuf = 0;
            d.simBuf = 0;
        }

        if (setback && s.cancelEvents()) {
            Location t = d.lastSafe != null && d.lastSafe.getWorld() == from.getWorld() ? d.lastSafe.clone() : from.clone();
            t.setYaw(to.getYaw());
            t.setPitch(to.getPitch());
            e.setTo(t);
            d.resetMovement(t);
            return;
        }

        d.lastLoc = to.clone();
        d.lastGround = ground;
        d.lastDy = dy;
        if (ground) d.lastSafe = to.clone();
    }

    // -------------------------------------------------------------- NoFall
    private void fallTracking(Player p, PlayerData d, Location to, boolean ground, boolean liquid, boolean climb, double dy, long now) {
        boolean exempt = p.getAllowFlight() || Util.isCreativeLike(p) || p.isInsideVehicle() || p.isGliding()
                || now - d.lastGlide < 3000 || p.isInvulnerable() || Util.hasAnyEffect(p, "SLOW_FALLING", "LEVITATION");
        // dy below terminal velocity = rubber band / teleport-like correction, not a real fall
        if (exempt || liquid || climb || dy < -3.95) {
            d.airborne = false;
            d.peakY = to.getY();
            return;
        }
        if (!ground) {
            if (!d.airborne) {
                d.airborne = true;
                d.peakY = to.getY() - dy;
            }
            if (to.getY() > d.peakY) d.peakY = to.getY();
            return;
        }
        if (!d.airborne) return;
        d.airborne = false;
        final double fall = d.peakY - to.getY();
        if (fall < s.d("no-fall.min-distance")) return;
        if (Util.nearSpecial(to) || Util.entityGround(to)) return;
        final long landed = now;
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!p.isOnline() || p.isDead() || p.isInvulnerable() || p.getAllowFlight()) return;
            if (d.lastFallDamage >= landed - 250) return;
            double v = vm.flag(p, CheckType.NoFallA, "fell " + Util.fmt(fall) + " blocks without taking damage");
            if (v > 0 && s.nofallDamage()) {
                p.damage(Math.max(1.0, fall - 3.0));
            }
        }, 6L);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onAnyDamage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player)) return;
        PlayerData d = vm.data((Player) e.getEntity());
        long now = System.currentTimeMillis();
        if (e.getCause() == EntityDamageEvent.DamageCause.FALL) d.lastFallDamage = now;
        if (e instanceof EntityDamageByEntityEvent && !e.isCancelled()) d.lastDamaged = now;
    }

    // ------------------------------------------------------------- AntiKB
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onVelocity(PlayerVelocityEvent e) {
        Player p = e.getPlayer();
        PlayerData d = vm.data(p);
        long now = System.currentTimeMillis();
        d.lastVelocity = now;
        if (!s.enabled(CheckType.AntiKB) || now - d.lastDamaged > 200) return;
        if (vm.isExempt(p, d)) return;

        Vector v = e.getVelocity();
        final double hv = Math.sqrt(v.getX() * v.getX() + v.getZ() * v.getZ());
        final double vy = v.getY();
        if (hv < s.d("anti-kb.min-velocity")) return;
        final Vector dir = new Vector(v.getX(), 0, v.getZ()).normalize();
        final Location start = p.getLocation().clone();
        final long token = ++d.kbToken;
        Bukkit.getScheduler().runTaskLater(plugin, () -> evaluateKb(p, d, token, start, dir, hv, vy), 5L);
    }

    private void evaluateKb(Player p, PlayerData d, long token, Location start, Vector dir, double hv, double vy) {
        if (!p.isOnline() || p.isDead() || d.kbToken != token) return;
        if (p.isInsideVehicle() || p.isGliding() || p.getAllowFlight() || Util.isCreativeLike(p)) return;
        if (System.currentTimeMillis() - d.lastTeleport < 1500) return;
        Location now = p.getLocation();
        if (now.getWorld() != start.getWorld()) return;
        if (Util.inLiquid(start) || Util.inLiquid(now)) return;
        if (kbResistance(p) > 0.5) return;

        // wall right behind the player: knockback is blocked legitimately
        Location ahead = start.clone().add(dir.clone().multiply(0.9));
        for (double y : new double[]{0.2, 1.2}) {
            Block b = Util.block(ahead.getWorld(), Util.floor(ahead.getX()), Util.floor(start.getY() + y), Util.floor(ahead.getZ()));
            if (b != null && b.getType().isSolid() && !b.isPassable()) return;
        }
        double proj = (now.getX() - start.getX()) * dir.getX() + (now.getZ() - start.getZ()) * dir.getZ();
        double expected = hv * 2.0;
        double ratio = proj / expected;
        double yGain = now.getY() - start.getY();
        boolean yOk = vy < 0.2 || yGain < 0.1;
        if (ratio < s.d("anti-kb.min-ratio") && yOk) {
            if (Util.nearSpecial(start)) return;
            vm.flag(p, CheckType.AntiKB, "took " + (int) Math.max(0, ratio * 100) + "% of expected knockback ("
                    + Util.fmt(Math.max(0, proj)) + "/" + Util.fmt(expected) + " blocks)");
        }
    }

    private double kbResistance(Player p) {
        try {
            for (Attribute a : Attribute.values()) {
                if (a.name().contains("KNOCKBACK_RESISTANCE")) {
                    org.bukkit.attribute.AttributeInstance ai = p.getAttribute(a);
                    return ai == null ? 0 : ai.getValue();
                }
            }
        } catch (Throwable ignored) { }
        return 0;
    }

    // ---------------------------------------------------- sprint / sneak / fly
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSprint(PlayerToggleSprintEvent e) {
        Player p = e.getPlayer();
        PlayerData d = vm.data(p);
        if (vm.isExempt(p, d)) return;
        long now = System.currentTimeMillis();
        boolean start = e.isSprinting();

        // BadPacketF: the same sprint packet again and again
        if (d.lastSprintPacket != null && d.lastSprintPacket == start) {
            if (now - d.dupWindowStart > 10_000) {
                d.sprintDup = 0;
                d.dupWindowStart = now;
            }
            if (++d.sprintDup >= 3) {
                vm.flag(p, CheckType.BadPacketF, "duplicate " + (start ? "start" : "stop") + "-sprint packets");
                d.sprintDup = 0;
            }
        }
        d.lastSprintPacket = start;

        // NoSlowB: start sprinting without food
        if (start && p.getFoodLevel() <= 6 && !p.getAllowFlight()
                && (p.getGameMode() == GameMode.SURVIVAL || p.getGameMode() == GameMode.ADVENTURE)) {
            vm.flag(p, CheckType.NoSlowB, "started sprinting with food level " + p.getFoodLevel());
            if (s.cancelEvents()) e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSneak(PlayerToggleSneakEvent e) {
        Player p = e.getPlayer();
        PlayerData d = vm.data(p);
        if (vm.isExempt(p, d)) return;
        long now = System.currentTimeMillis();
        boolean start = e.isSneaking();
        if (d.lastSneakPacket != null && d.lastSneakPacket == start) {
            if (now - d.sneakWindowStart > 10_000) {
                d.sneakDup = 0;
                d.sneakWindowStart = now;
            }
            if (++d.sneakDup >= 2) {
                vm.flag(p, CheckType.BadPacketG, "duplicate " + (start ? "start" : "stop") + "-sneak packets");
                d.sneakDup = 0;
            }
        }
        d.lastSneakPacket = start;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFlightToggle(PlayerToggleFlightEvent e) {
        Player p = e.getPlayer();
        PlayerData d = vm.data(p);
        if (vm.isExempt(p, d)) return;
        long now = System.currentTimeMillis();
        d.flightToggles.addLast(now);
        while (!d.flightToggles.isEmpty() && now - d.flightToggles.peekFirst() > 1000) d.flightToggles.pollFirst();
        if (d.flightToggles.size() >= 8) {
            vm.flag(p, CheckType.BadPacketI, d.flightToggles.size() + " flight toggles in 1s (fly spoof)");
            d.flightToggles.clear();
            if (s.cancelEvents()) e.setCancelled(true);
        }
    }

    // -------------------------------------------------------- entity control
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onVehicleMove(VehicleMoveEvent e) {
        Vehicle v = e.getVehicle();
        List<Entity> passengers = v.getPassengers();
        if (passengers.isEmpty() || !(passengers.get(0) instanceof Player)) return;
        Player p = (Player) passengers.get(0);
        PlayerData d = vm.data(p);
        if (vm.isExempt(p, d)) return;
        String type = v.getType().name();
        if (type.contains("LLAMA")) return;

        double h = Util.hDist(e.getFrom(), e.getTo());
        boolean steerable = v instanceof Steerable || v instanceof AbstractHorse;
        if (!steerable) return;

        boolean noSaddle = false;
        if (v instanceof Steerable) noSaddle = !((Steerable) v).hasSaddle();
        else {
            ItemStack saddle = ((AbstractHorse) v).getInventory().getSaddle();
            noSaddle = saddle == null || saddle.getType() == Material.AIR;
        }

        boolean tooFast = h > s.d("entity-control.max-speed");
        if ((noSaddle && h > 0.25) || tooFast) {
            if (++d.entityControlMoves >= s.i("entity-control.min-moves")) {
                vm.flag(p, CheckType.EntityControl, tooFast
                        ? type + " moving at " + Util.fmt(h) + " b/tick"
                        : "controlling " + type + " without saddle");
                d.entityControlMoves = 0;
            }
        } else {
            d.entityControlMoves = 0;
        }
    }

    // ===================================================== periodic (1 second)
    private void periodic() {
        long now = System.currentTimeMillis();
        for (Player p : Bukkit.getOnlinePlayers()) {
            PlayerData d = vm.data(p);
            if (vm.isExempt(p, d)) continue;

            // Simulation (hover): standing still in mid-air. Paper fires no move event for identical positions,
            // so this must be detected here.
            hoverCheck(p, d, now);

            // BadPacketI: flying although flight is not allowed
            if (p.isFlying() && !p.getAllowFlight() && !Util.isCreativeLike(p)) {
                vm.flag(p, CheckType.BadPacketI, "flying without flight permission");
            }

            // BadPacketU: item-use animation without a usable item
            if (p.isHandRaised()) {
                if (!usable(p.getInventory().getItemInMainHand()) && !usable(p.getInventory().getItemInOffHand())) {
                    if (++d.invalidUseCount >= 3) {
                        vm.flag(p, CheckType.BadPacketU, "using hand with " + p.getInventory().getItemInMainHand().getType().name());
                        d.invalidUseCount = 0;
                    }
                } else {
                    d.invalidUseCount = 0;
                }
            } else {
                d.invalidUseCount = 0;
            }

            // BadPacketO: KeepAlive manipulation shows as repeating huge ping jumps
            int ping = Util.ping(p);
            if (d.lastPing > 0 && Math.abs(ping - d.lastPing) >= s.i("bad-packet-o.ping-spike")) {
                d.pingSpikes.addLast(now);
            }
            d.lastPing = ping;
            long window = s.i("bad-packet-o.window-seconds") * 1000L;
            while (!d.pingSpikes.isEmpty() && now - d.pingSpikes.peekFirst() > window) d.pingSpikes.pollFirst();
            if (d.pingSpikes.size() >= s.i("bad-packet-o.spikes")) {
                vm.flag(p, CheckType.BadPacketO, d.pingSpikes.size() + " ping spikes in " + (window / 1000) + "s");
                d.pingSpikes.clear();
            }
        }
    }

    private void hoverCheck(Player p, PlayerData d, long now) {
        Location loc = p.getLocation();
        boolean skip = p.getAllowFlight() || p.isFlying() || Util.isCreativeLike(p) || p.isInsideVehicle() || p.isGliding()
                || p.isSleeping() || p.isRiptiding() || now - d.lastTeleport < s.teleportGraceMs() + 1000
                || now - d.lastJoin < s.joinGraceMs() || now - d.lastVelocity < 2000 || now - d.lastGlide < 2500
                || Util.hasAnyEffect(p, "SLOW_FALLING", "LEVITATION");
        if (skip || d.hoverLoc == null || d.hoverLoc.getWorld() != loc.getWorld()
                || d.hoverLoc.distanceSquared(loc) > 1.0E-6) {
            d.hoverLoc = loc;
            d.hoverCount = 0;
            return;
        }
        if (Util.onGround(loc) || Util.inLiquid(loc) || Util.inClimbable(loc)) {
            d.hoverCount = 0;
            return;
        }
        if (++d.hoverCount >= 2 && !Util.nearSpecial(loc) && !Util.entityGround(loc)) {
            double v = vm.flag(p, CheckType.Simulation, "hovering in mid-air for " + d.hoverCount + "s (no gravity)", 2.0);
            if (v >= s.setbackVl() && s.cancelEvents() && d.lastSafe != null && d.lastSafe.getWorld() == loc.getWorld()) {
                Location t = d.lastSafe.clone();
                t.setYaw(loc.getYaw());
                t.setPitch(loc.getPitch());
                p.teleport(t);
            }
        }
    }

    private boolean usable(ItemStack i) {
        if (i == null) return false;
        Material m = i.getType();
        if (m.isAir()) return false;
        String n = m.name();
        return m.isEdible() || n.equals("SHIELD") || n.equals("BOW") || n.equals("CROSSBOW") || n.equals("TRIDENT")
                || n.contains("POTION") || n.equals("MILK_BUCKET") || n.equals("SPYGLASS") || n.equals("GOAT_HORN")
                || n.equals("HONEY_BOTTLE") || n.equals("BRUSH") || n.equals("OMINOUS_BOTTLE") || n.equals("MACE")
                || n.endsWith("_SWORD");
    }
}
