package me.anticheat;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;

import java.util.HashSet;
import java.util.Set;

/**
 * Block checks: AirLiquidPlace, DuplicateRotPlace, FabricatedPlace, FarPlace, InvalidPlace, PositionPlace,
 * RotationPlace, Scaffold, FastBreak, XRay (+ Post / BadPacketQ / R for the world actions).
 */
public class WorldChecks implements Listener {
    private static final BlockFace[] FACES = {BlockFace.UP, BlockFace.DOWN, BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST};

    private final AdvancedAntiCheat plugin;
    private final ViolationManager vm;
    private final Settings s;
    private final Set<Material> ores = new HashSet<>();
    private long oresBuilt;

    public WorldChecks(AdvancedAntiCheat plugin) {
        this.plugin = plugin;
        this.vm = plugin.violations();
        this.s = plugin.settings();
    }

    static long key(Block b) {
        return ((long) b.getX() & 0x3FFFFFFL) << 38 | ((long) b.getZ() & 0x3FFFFFFL) << 12 | ((long) b.getY() & 0xFFFL);
    }

    // =================================================================== PLACE
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        Player p = e.getPlayer();
        PlayerData d = vm.data(p);
        if (vm.isExempt(p, d)) return;
        Block placed = e.getBlockPlaced();
        Block against = e.getBlockAgainst();
        long now = System.currentTimeMillis();
        boolean cancel = false;
        boolean creative = p.getGameMode() == GameMode.CREATIVE;

        if (vm.countAction(p, d, "place")) cancel = true;
        if (vm.illegalState(p, d, "place")) cancel = true;

        Location eye = p.getEyeLocation();
        Vector eyeV = eye.toVector();
        int ping = Math.min(Util.ping(p), 400);

        // ---- AirLiquidPlace
        Material am = against.getType();
        String pn = placed.getType().name();
        if ((am.isAir() || am == Material.WATER || am == Material.LAVA) && !pn.equals("LILY_PAD") && !pn.equals("FROGSPAWN")) {
            vm.flag(p, CheckType.AirLiquidPlace, "placed " + pn + " against " + am.name());
            cancel = true;
        }

        // ---- InvalidPlace: placed block must touch the clicked block
        int manhattan = Math.abs(placed.getX() - against.getX()) + Math.abs(placed.getY() - against.getY()) + Math.abs(placed.getZ() - against.getZ());
        boolean invalid = placed.getWorld() != against.getWorld() || manhattan > 1;
        if (invalid) {
            vm.flag(p, CheckType.InvalidPlace, "placed block not adjacent to clicked block (distance " + manhattan + ")");
            cancel = true;
        }

        if (!invalid) {
            // ---- FarPlace
            BoundingBox ab = BoundingBox.of(against);
            double dist = Util.distanceToBox(eyeV, ab);
            double max = (creative ? s.d("far-place.max-creative") : s.d("far-place.max-survival")) + ping * s.d("reach.ping-factor");
            if (dist > max) {
                vm.flag(p, CheckType.FarPlace, "placed from " + Util.fmt(dist) + " blocks (max " + Util.fmt(max) + ")");
                cancel = true;
            }

            // ---- FabricatedPlace: clicked face points away from the player (cannot be seen)
            if (manhattan == 1) {
                BlockFace face = against.getFace(placed);
                if (face != null) {
                    Vector normal = new Vector(face.getModX(), face.getModY(), face.getModZ());
                    Vector center = new Vector(against.getX() + 0.5, against.getY() + 0.5, against.getZ() + 0.5).add(normal.clone().multiply(0.5));
                    double dot = eyeV.clone().subtract(center).dot(normal);
                    if (dot < -s.d("fabricated-place.tolerance")) {
                        vm.flag(p, CheckType.FabricatedPlace, "clicked " + face.name() + " face from behind (" + Util.fmt(dot) + ")");
                        cancel = true;
                    }
                }
            }

            // ---- PositionPlace: not looking at the block
            double expand = s.d("position-place.expand") + ping * 0.0004;
            BoundingBox box = BoundingBox.of(against).expand(expand);
            boolean hit = Util.rayHits(eyeV, eye.getDirection(), box, 8.0);
            if (!hit && d.lastRotTime > 0) {
                Location prev = eye.clone();
                prev.setYaw(d.prevYaw);
                prev.setPitch(d.prevPitch);
                hit = Util.rayHits(eyeV, prev.getDirection(), box, 8.0);
            }
            if (!hit) {
                Vector toBlock = new Vector(against.getX() + 0.5, against.getY() + 0.5, against.getZ() + 0.5).subtract(eyeV);
                double ang = toBlock.lengthSquared() > 1.0E-6 ? Math.toDegrees(eye.getDirection().angle(toBlock)) : 0;
                vm.flag(p, CheckType.PositionPlace, "not looking at block (" + Util.fmt(ang) + "° off)");
                cancel = true;
            }
        }

        // ---- DuplicateRotPlace
        float yaw = eye.getYaw(), pitch = eye.getPitch();
        if (!Float.isNaN(d.placeYaw)) {
            float dyaw = Math.abs(yaw - d.placeYaw), dp = Math.abs(pitch - d.placePitch);
            double eps = s.d("duplicate-rot-place.epsilon");
            if ((dyaw > 0 && dyaw < eps) || (dp > 0 && dp < eps)) {
                vm.flag(p, CheckType.DuplicateRotPlace, "rotation delta " + dyaw + " / " + dp);
            }
        }
        d.placeYaw = yaw;
        d.placePitch = pitch;

        // ---- RotationPlace: flick right before placing
        if (now - d.lastRotTime < s.d("rotation-place.window-ms") && d.lastRotDelta > s.d("rotation-place.max-delta")) {
            vm.flag(p, CheckType.RotationPlace, "rotated " + Util.fmt(d.lastRotDelta) + "° right before placing");
        }

        // ---- Scaffold: bridging under yourself too fast
        Location pl = p.getLocation();
        boolean under = placed.getY() == Util.floor(pl.getY()) - 1
                && Math.abs(placed.getX() + 0.5 - pl.getX()) < 1.6 && Math.abs(placed.getZ() + 0.5 - pl.getZ()) < 1.6;
        if (under && !creative) {
            long interval = now - d.lastPlace;
            if (interval < s.d("scaffold.min-interval-ms")) {
                if (now - d.scaffoldWindow > 1500) {
                    d.scaffoldWindow = now;
                    d.scaffoldCount = 0;
                }
                if (++d.scaffoldCount >= s.i("scaffold.min-count")) {
                    vm.flag(p, CheckType.Scaffold, "placing under self every " + interval + "ms");
                    d.scaffoldCount = 0;
                    cancel = true;
                }
            }
        }
        d.lastPlace = now;

        if (cancel && s.cancelEvents()) e.setCancelled(true);
    }

    // ==================================================================== BREAK
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(BlockDamageEvent e) {
        PlayerData d = vm.data(e.getPlayer());
        d.digBlockKey = key(e.getBlock());
        d.digStart = System.currentTimeMillis();
        d.digInstant = e.getInstaBreak();
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        Player p = e.getPlayer();
        PlayerData d = vm.data(p);
        if (vm.isExempt(p, d)) return;
        Block b = e.getBlock();
        long now = System.currentTimeMillis();
        boolean cancel = false;

        if (vm.countAction(p, d, "break")) cancel = true;
        if (vm.illegalState(p, d, "break")) cancel = true;

        GameMode gm = p.getGameMode();
        if (gm == GameMode.CREATIVE || gm == GameMode.SPECTATOR) {
            if (cancel && s.cancelEvents()) e.setCancelled(true);
            return;
        }

        Material m = b.getType();
        float hardness = m.getHardness();
        long k = key(b);
        boolean hasStart = d.digBlockKey == k;

        // ---- FastBreak
        if (hardness > 0 && !(hasStart && d.digInstant)) {
            if (!hasStart) {
                if (s.thresholdBool("fast-break.require-dig-start")) {
                    vm.flag(p, CheckType.FastBreak, "broke " + m.name() + " without starting to dig (nuker)");
                    cancel = true;
                }
            } else {
                long elapsed = now - d.digStart;
                double minMs = minBreakMs(p, hardness);
                if (minMs > 0 && elapsed < minMs * s.d("fast-break.tolerance")) {
                    vm.flag(p, CheckType.FastBreak, m.name() + " broken in " + elapsed + "ms (minimum " + (int) minMs + "ms)");
                    cancel = true;
                }
            }
        }
        d.digBlockKey = Long.MIN_VALUE;
        d.lastBreak = now;

        // ---- XRay (statistical)
        xray(p, d, b, m, hardness, now);

        if (cancel && s.cancelEvents()) e.setCancelled(true);
    }

    private double minBreakMs(Player p, float hardness) {
        ItemStack tool = p.getInventory().getItemInMainHand();
        double speed = toolSpeed(tool);
        int eff = Util.efficiency(tool);
        if (speed > 1 && eff > 0) speed += eff * eff + 1;
        int haste = Math.max(Util.hasteAmp(p), Util.amp(p, Util.effect("CONDUIT_POWER")));
        if (haste >= 0) speed *= 1 + 0.2 * (haste + 1);
        double damagePerTick = speed / hardness / 30.0; // most lenient case: tool is correct and can harvest
        if (damagePerTick >= 1) return 0;
        return Math.ceil(1.0 / damagePerTick) * 50.0;
    }

    private double toolSpeed(ItemStack tool) {
        if (tool == null) return 1;
        String n = tool.getType().name();
        if (n.equals("SHEARS") || n.endsWith("_SWORD")) return 15;
        if (n.endsWith("_PICKAXE") || n.endsWith("_AXE") || n.endsWith("_SHOVEL") || n.endsWith("_HOE") || n.equals("MACE")) {
            if (n.startsWith("WOODEN")) return 2;
            if (n.startsWith("STONE")) return 4;
            if (n.startsWith("IRON")) return 6;
            if (n.startsWith("DIAMOND")) return 8;
            if (n.startsWith("NETHERITE")) return 9;
            if (n.startsWith("GOLDEN")) return 12;
            return 12;
        }
        return 1;
    }

    // ==================================================================== XRAY
    private void rebuildOres() {
        long now = System.currentTimeMillis();
        if (now - oresBuilt < 10_000 && !ores.isEmpty()) return;
        oresBuilt = now;
        ores.clear();
        for (String n : plugin.getConfig().getStringList("thresholds.xray.ores")) {
            Material m = Material.matchMaterial(n);
            if (m != null) ores.add(m);
        }
    }

    private void xray(Player p, PlayerData d, Block b, Material m, float hardness, long now) {
        if (!s.enabled(CheckType.XRay)) return;
        rebuildOres();
        long window = s.i("xray.window-minutes") * 60_000L;
        if (now - d.xrayWindowStart > window) {
            d.xrayWindowStart = now;
            d.xrayBlocks = 0;
            d.xrayHidden = 0;
            d.xrayOres = 0;
            d.pendingOres.clear();
        }
        if (ores.contains(m)) {
            d.xrayOres++;
            Long t = d.pendingOres.remove(key(b));
            if (t != null && now - t < 30_000L) {
                d.xrayHidden++;
                double ratio = (double) d.xrayHidden / Math.max(1, d.xrayBlocks);
                if (d.xrayHidden >= s.i("xray.min-hidden") && ratio >= s.d("xray.min-ratio")) {
                    vm.flag(p, CheckType.XRay, d.xrayHidden + " hidden ores found after only " + d.xrayBlocks + " blocks mined ("
                            + (int) (ratio * 100) + "%)");
                    d.xrayHidden = 0;
                    d.xrayBlocks = 0;
                    d.pendingOres.clear();
                }
            }
        } else if (hardness >= 1.0f) {
            d.xrayBlocks++;
            if (d.pendingOres.size() > 200) d.pendingOres.clear();
            for (BlockFace f : FACES) {
                Block nb = b.getRelative(f);
                if (!ores.contains(nb.getType())) continue;
                boolean hidden = true;
                for (BlockFace f2 : FACES) {
                    Block o = nb.getRelative(f2);
                    if (o.equals(b)) continue;
                    if (!Util.isOccluding(o)) {
                        hidden = false;
                        break;
                    }
                }
                if (hidden) d.pendingOres.put(key(nb), now);
            }
        }
    }
}
