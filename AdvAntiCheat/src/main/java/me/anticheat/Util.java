package me.anticheat;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Static helper methods used by all checks. */
public final class Util {
    private Util() {}

    private static final double[] OFF = {-0.3, 0.0, 0.3};
    private static final String[] SPECIAL = {"SLIME", "HONEY", "COBWEB", "WEB", "BED", "SWEET_BERRY", "POWDER_SNOW",
            "BUBBLE", "SCAFFOLDING", "VINE", "LADDER", "PISTON", "WATER", "LAVA", "KELP", "SEAGRASS", "HAY", "DRIPLEAF",
            "SHULKER", "TRAPDOOR"};

    public static String color(String s) {
        return s == null ? "" : ChatColor.translateAlternateColorCodes('&', s);
    }

    public static String strip(String s) {
        return ChatColor.stripColor(color(s));
    }

    public static String fmt(double d) {
        return String.format(Locale.US, "%.2f", d);
    }

    public static int floor(double d) {
        int i = (int) d;
        return d < i ? i - 1 : i;
    }

    public static double wrap(double deg) {
        deg %= 360.0;
        if (deg >= 180.0) deg -= 360.0;
        if (deg < -180.0) deg += 360.0;
        return deg;
    }

    public static double angleDiff(double a, double b) {
        return Math.abs(wrap(a - b));
    }

    /** "1h", "30m", "7d", "1d12h" -> milliseconds. Defaults to 1 hour. */
    public static long parseDuration(String s) {
        long total = 0;
        if (s != null) {
            Matcher m = Pattern.compile("(\\d+)\\s*([smhdw])").matcher(s.toLowerCase(Locale.ROOT));
            while (m.find()) {
                long n = Long.parseLong(m.group(1));
                switch (m.group(2).charAt(0)) {
                    case 's': total += n * 1000L; break;
                    case 'm': total += n * 60_000L; break;
                    case 'h': total += n * 3_600_000L; break;
                    case 'd': total += n * 86_400_000L; break;
                    case 'w': total += n * 604_800_000L; break;
                    default: break;
                }
            }
        }
        return total > 0 ? total : 3_600_000L;
    }

    public static String formatDuration(long ms) {
        long s = ms / 1000;
        if (s < 60) return s + "s";
        long m = s / 60;
        if (m < 60) return m + "m " + (s % 60) + "s";
        long h = m / 60;
        if (h < 48) return h + "h " + (m % 60) + "m";
        return (h / 24) + "d " + (h % 24) + "h";
    }

    public static String ago(long time) {
        if (time <= 0) return "never";
        return formatDuration(Math.max(0, System.currentTimeMillis() - time)) + " ago";
    }

    // ------------------------------------------------------------------ ping
    private static Method pingMethod;
    private static boolean pingInit;

    public static int ping(Player p) {
        try {
            if (!pingInit) {
                pingInit = true;
                try { pingMethod = Player.class.getMethod("getPing"); } catch (Throwable ignored) { pingMethod = null; }
            }
            if (pingMethod != null) return (Integer) pingMethod.invoke(p);
            Object handle = p.getClass().getMethod("getHandle").invoke(p);
            return handle.getClass().getField("ping").getInt(handle);
        } catch (Throwable t) {
            return 0;
        }
    }

    // --------------------------------------------------------------- effects
    private static final Map<String, PotionEffectType> EFFECTS = new HashMap<>();

    public static PotionEffectType effect(String... names) {
        String key = names[0];
        if (EFFECTS.containsKey(key)) return EFFECTS.get(key);
        PotionEffectType found = null;
        for (String n : names) {
            found = PotionEffectType.getByName(n);
            if (found != null) break;
        }
        EFFECTS.put(key, found);
        return found;
    }

    /** Amplifier of an effect or -1 when not active. */
    public static int amp(Player p, PotionEffectType t) {
        if (t == null) return -1;
        PotionEffect e = p.getPotionEffect(t);
        return e == null ? -1 : e.getAmplifier();
    }

    public static int speedAmp(Player p) { return amp(p, effect("SPEED")); }
    public static int jumpAmp(Player p) { return amp(p, effect("JUMP", "JUMP_BOOST")); }
    public static int hasteAmp(Player p) { return amp(p, effect("FAST_DIGGING", "HASTE")); }

    public static boolean hasAnyEffect(Player p, String... names) {
        PotionEffectType t = effect(names);
        return t != null && p.hasPotionEffect(t);
    }

    public static int efficiency(org.bukkit.inventory.ItemStack item) {
        if (item == null) return 0;
        Enchantment en = Enchantment.getByKey(NamespacedKey.minecraft("efficiency"));
        return en == null ? 0 : item.getEnchantmentLevel(en);
    }

    // ---------------------------------------------------------------- blocks
    public static Block block(World w, int x, int y, int z) {
        if (w == null || !w.isChunkLoaded(x >> 4, z >> 4)) return null;
        return w.getBlockAt(x, y, z);
    }

    public static Block blockAt(Location l) {
        return block(l.getWorld(), floor(l.getX()), floor(l.getY()), floor(l.getZ()));
    }

    public static boolean isClimbable(Material m) {
        String n = m.name();
        return n.equals("LADDER") || n.contains("VINE") || n.equals("SCAFFOLDING");
    }

    public static boolean liquidAt(Block b) {
        if (b == null) return false;
        Material m = b.getType();
        if (m == Material.WATER || m == Material.LAVA) return true;
        String n = m.name();
        if (n.equals("BUBBLE_COLUMN") || n.equals("KELP") || n.equals("KELP_PLANT") || n.equals("SEAGRASS") || n.equals("TALL_SEAGRASS")) return true;
        BlockData bd = b.getBlockData();
        return bd instanceof Waterlogged && ((Waterlogged) bd).isWaterlogged();
    }

    public static boolean inLiquid(Location l) {
        World w = l.getWorld();
        int x = floor(l.getX()), z = floor(l.getZ());
        return liquidAt(block(w, x, floor(l.getY()), z))
                || liquidAt(block(w, x, floor(l.getY() + 0.9), z))
                || liquidAt(block(w, x, floor(l.getY() - 0.3), z));
    }

    public static boolean inClimbable(Location l) {
        Block b = blockAt(l);
        if (b != null && isClimbable(b.getType())) return true;
        Block h = block(l.getWorld(), floor(l.getX()), floor(l.getY() + 1.0), floor(l.getZ()));
        return h != null && isClimbable(h.getType());
    }

    private static boolean groundRange(double d) {
        return d >= -0.6 && d <= 0.12;
    }

    /** Server-side ground check: is there a solid block under the player's feet? (lenient on purpose) */
    public static boolean onGround(Location l) {
        World w = l.getWorld();
        if (w == null) return false;
        double y = l.getY();
        int by = floor(y - 0.02);
        for (double ox : OFF) {
            for (double oz : OFF) {
                int bx = floor(l.getX() + ox), bz = floor(l.getZ() + oz);
                for (int layer = 0; layer < 2; layer++) {
                    Block b = block(w, bx, by - layer, bz);
                    if (b == null) continue;
                    Material m = b.getType();
                    if (m.isAir()) continue;
                    String n = m.name();
                    boolean scaff = n.equals("SCAFFOLDING");
                    if (!m.isSolid() && !scaff) continue;
                    if (b.isPassable() && !scaff) continue;
                    double top = b.getY() + 1.0;
                    BoundingBox bb = b.getBoundingBox();
                    if (bb != null && bb.getHeight() > 0) top = bb.getMaxY();
                    if (groundRange(y - top)) return true;
                    if ((n.contains("FENCE") || n.endsWith("_WALL")) && groundRange(y - (b.getY() + 1.5))) return true;
                }
            }
        }
        return false;
    }

    /** Boats / shulkers / minecarts can act as ground. */
    public static boolean entityGround(Location l) {
        World w = l.getWorld();
        if (w == null) return false;
        for (Entity e : w.getNearbyEntities(l, 1.2, 1.5, 1.2)) {
            String t = e.getType().name();
            if (t.contains("BOAT") || t.contains("SHULKER") || t.contains("MINECART") || t.contains("RAFT")) return true;
        }
        return false;
    }

    /** Any special block (slime, web, ladder, water, bed ...) around? Only call lazily (expensive). */
    public static boolean nearSpecial(Location l) {
        World w = l.getWorld();
        int bx = floor(l.getX()), by = floor(l.getY()), bz = floor(l.getZ());
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                for (int y = -2; y <= 2; y++) {
                    Block b = block(w, bx + x, by + y, bz + z);
                    if (b == null) continue;
                    Material m = b.getType();
                    if (m.isAir()) continue;
                    String n = m.name();
                    for (String s : SPECIAL) if (n.contains(s)) return true;
                    if (liquidAt(b)) return true;
                }
            }
        }
        return false;
    }

    public static boolean onIce(Location l) {
        Block b = block(l.getWorld(), floor(l.getX()), floor(l.getY() - 0.2), floor(l.getZ()));
        Block b2 = block(l.getWorld(), floor(l.getX()), floor(l.getY() - 1.2), floor(l.getZ()));
        return (b != null && b.getType().name().contains("ICE")) || (b2 != null && b2.getType().name().contains("ICE"));
    }

    public static boolean touchingWall(Location l) {
        World w = l.getWorld();
        double[][] d = {{0.4, 0}, {-0.4, 0}, {0, 0.4}, {0, -0.4}};
        for (double[] o : d) {
            for (double yo : new double[]{0.2, 1.2}) {
                Block b = block(w, floor(l.getX() + o[0]), floor(l.getY() + yo), floor(l.getZ() + o[1]));
                if (b != null && b.getType().isSolid() && !b.isPassable()) return true;
            }
        }
        return false;
    }

    public static boolean isOccluding(Block b) {
        return b != null && b.getType().isOccluding();
    }

    // -------------------------------------------------------------- geometry
    public static Vector closestPoint(Vector p, BoundingBox bb) {
        return new Vector(
                Math.max(bb.getMinX(), Math.min(p.getX(), bb.getMaxX())),
                Math.max(bb.getMinY(), Math.min(p.getY(), bb.getMaxY())),
                Math.max(bb.getMinZ(), Math.min(p.getZ(), bb.getMaxZ())));
    }

    public static double distanceToBox(Vector p, BoundingBox bb) {
        return closestPoint(p, bb).distance(p);
    }

    public static boolean rayHits(Vector start, Vector dir, BoundingBox bb, double max) {
        return bb.rayTrace(start, dir, max) != null;
    }

    public static double hDist(Location a, Location b) {
        double dx = a.getX() - b.getX(), dz = a.getZ() - b.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    public static boolean isCreativeLike(Player p) {
        String g = p.getGameMode().name();
        return g.equals("CREATIVE") || g.equals("SPECTATOR");
    }

    public static boolean validNumber(double d) {
        return !Double.isNaN(d) && !Double.isInfinite(d);
    }
}
