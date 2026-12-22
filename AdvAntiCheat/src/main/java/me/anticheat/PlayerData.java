package me.anticheat;

import org.bukkit.Location;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Per-player state of the anti-cheat (violation levels + data needed by the checks). */
public class PlayerData {

    public static class FlagRecord {
        public final long time;
        public final CheckType check;
        public final String info;
        public final double vl;

        public FlagRecord(long time, CheckType check, String info, double vl) {
            this.time = time;
            this.check = check;
            this.info = info;
            this.vl = vl;
        }
    }

    public final UUID uuid;
    public String name;

    // ---------------------------------------------------------- violations
    public final EnumMap<CheckType, Double> vl = new EnumMap<>(CheckType.class);
    public final EnumMap<CheckType, Integer> sessionFlags = new EnumMap<>(CheckType.class);
    public final EnumMap<CheckType, Integer> lifetimeFlags = new EnumMap<>(CheckType.class);
    public final EnumMap<CheckType, Long> lastAlert = new EnumMap<>(CheckType.class);
    public final LinkedList<FlagRecord> history = new LinkedList<>();
    public final List<Long> kickTimes = new ArrayList<>();
    public int lifetimeKicks;
    public int lifetimeBans;
    public long lastFlagTime;
    public long lastSeen;
    public long exemptUntil;
    public boolean alerts = true;
    public boolean punishing;
    public long bypassCheckAt;
    public boolean bypassCached;

    // ------------------------------------------------------- general state
    public long lastJoin = System.currentTimeMillis();
    public long lastTeleport;
    public long lastVelocity;
    public long lastGlide;
    public long lastLiquid;
    public long lastClimb;
    public long lastIce;
    public long lastDamaged;
    public long lastFallDamage;
    public long lastInventoryOpen;
    public long actionTick = -1;
    public int actionCount;

    // ------------------------------------------------------------ movement
    public Location lastLoc;
    public Location lastSafe;
    public long lastPosTime;
    public long lastMoveNano;
    public double lastDy;
    public boolean lastGround = true;
    public int airTicks;
    public double simBuf, flyBuf, wallAcc;
    public boolean airborne;
    public double peakY;
    public double timerBalance;
    public int timerViolations;
    public long timerWindowStart;
    public long slowStart;
    public int slowCount;
    public int stallCount, noclipCount, sprintSneakCount, noSlowACount, noSlowBCount;
    public boolean rawYaw;
    public float lastAbsDyaw = -1, lastAbsDpitch = -1;
    public int dupLook;
    public double lastRotDelta;
    public long lastRotTime;
    public float prevYaw, prevPitch;
    public int entityControlMoves;
    public Location hoverLoc;
    public int hoverCount;

    // --------------------------------------------------------------- misc
    public int sprintDup, sneakDup;
    public Boolean lastSprintPacket, lastSneakPacket;
    public long dupWindowStart;
    public long sneakWindowStart;
    public int invalidUseCount;
    public final Deque<Long> vehicleToggles = new ArrayDeque<>();
    public final Deque<Long> flightToggles = new ArrayDeque<>();
    public long lastPingCheck;
    public int lastPing;
    public final Deque<Long> pingSpikes = new ArrayDeque<>();
    public final Deque<Long> invClicks = new ArrayDeque<>();

    // ------------------------------------------------------------- combat
    public long lastSwing;
    public long lastAttack;
    public final Deque<Long> clicks = new ArrayDeque<>();
    public long lastClickFlag;
    public int snapHits;
    public long snapWindowStart;
    public long lastTargetTime;
    public java.util.UUID lastTarget;
    public long kbToken;
    public long lastAimFlag;

    // -------------------------------------------------------------- world
    public long lastBreak;
    public long digStart;
    public long digBlockKey = Long.MIN_VALUE;
    public boolean digInstant;
    public long lastPlace;
    public float placeYaw = Float.NaN, placePitch = Float.NaN;
    public int scaffoldCount;
    public long scaffoldWindow;
    public int xrayBlocks, xrayHidden, xrayOres;
    public long xrayWindowStart;
    public final Map<Long, Long> pendingOres = new HashMap<>();

    public PlayerData(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
    }

    public double totalVl() {
        double t = 0;
        for (double v : vl.values()) t += v;
        return t;
    }

    public int totalSessionFlags() {
        int t = 0;
        for (int v : sessionFlags.values()) t += v;
        return t;
    }

    /** Resets all movement tracking (after teleport, join, setback, vehicle ...). */
    public void resetMovement(Location to) {
        lastLoc = to == null ? null : to.clone();
        if (to != null && lastSafe == null) lastSafe = to.clone();
        lastGround = true;
        airTicks = 0;
        simBuf = 0;
        flyBuf = 0;
        wallAcc = 0;
        airborne = false;
        timerBalance = 0;
        lastMoveNano = 0;
        slowStart = 0;
        slowCount = 0;
        lastDy = 0;
        stallCount = 0;
        noclipCount = 0;
        lastPosTime = 0;
    }
}
