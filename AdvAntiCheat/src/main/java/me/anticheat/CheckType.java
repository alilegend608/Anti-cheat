package me.anticheat;

/**
 * All checks (flags). GENERATED from the check table - config.yml can override every value.
 */
public enum CheckType {
    Simulation(Category.MOVEMENT, "Movement prediction: speed, fly, hover, jump height, gravity. Detects Speed/Fly/Jesus-like movement.", 15.0, 40.0, 0.80, true),
    AimDuplicateLook(Category.COMBAT, "Repeated identical rotation deltas (scripted/fixed rotation packets).", 20.0, 50.0, 0.30, false),
    AimModulo360(Category.COMBAT, "Sudden rotation of more than 320 degrees between two packets.", 6.0, 15.0, 0.70, true),
    BadPacketA(Category.PACKET, "Duplicate/invalid hotbar slot change.", 15.0, 40.0, 0.50, true),
    BadPacketB(Category.PACKET, "Moving independently while riding an entity (entity movement bypass).", 10.0, 25.0, 0.60, false),
    BadPacketC(Category.PACKET, "Interacting with / attacking yourself.", 4.0, 10.0, 0.90, true),
    BadPacketD(Category.PACKET, "Invalid pitch (above +90 or below -90).", 4.0, 10.0, 0.90, true),
    BadPacketE(Category.PACKET, "Position disabler (C04 -> C06): only rotation packets while hovering in air.", 10.0, 25.0, 0.60, false),
    BadPacketF(Category.PACKET, "Wrong/duplicate Stop-Sprint (or Start-Sprint) packets.", 15.0, 40.0, 0.40, true),
    BadPacketG(Category.PACKET, "Wrong/duplicate Stop-Sneak (or Start-Sneak) packets.", 15.0, 40.0, 0.40, true),
    BadPacketH(Category.PACKET, "Attack without swing animation.", 10.0, 25.0, 0.60, true),
    BadPacketI(Category.PACKET, "Fly ability spoof (flying without permission / toggle spam).", 5.0, 12.0, 0.80, false),
    BadPacketJ(Category.PACKET, "Spoofed vehicle packets (mount/dismount spam).", 10.0, 25.0, 0.50, false),
    BadPacketK(Category.PACKET, "Spectator disabler: spectator-only actions / noclip in survival.", 6.0, 15.0, 0.80, false),
    BadPacketL(Category.PACKET, "Disabler: impossible single move distance (position packet manipulation).", 5.0, 12.0, 0.70, false),
    BadPacketM(Category.PACKET, "Disabler: impossible state (sprinting and sneaking together).", 15.0, 40.0, 0.40, false),
    BadPacketO(Category.PACKET, "KeepAlive flood / wrong KeepAlive response (abnormal ping spikes).", 10.0, 25.0, 0.30, false),
    BadPacketP(Category.PACKET, "Illegal inventory click (invalid slot, button or click spam).", 8.0, 20.0, 0.70, true),
    BadPacketQ(Category.PACKET, "Disabler: performing actions while dead or sleeping.", 8.0, 20.0, 0.50, true),
    BadPacketR(Category.PACKET, "Disabler: performing world actions while a container GUI is open.", 8.0, 20.0, 0.60, true),
    BadPacketT(Category.PACKET, "Invalid motion/position values (NaN / infinite / out of bounds).", 5.0, 12.0, 0.80, true),
    BadPacketU(Category.PACKET, "Invalid block/use animation (using hand without a usable item).", 8.0, 20.0, 0.50, false),
    Reach(Category.COMBAT, "Hitting entities from an illegal distance.", 6.0, 15.0, 0.90, true),
    CrashB(Category.PACKET, "Creative inventory action while not in creative mode (fires on forks that report the event).", 2.0, 4.0, 1.00, false),
    NoFallA(Category.MOVEMENT, "Missing / wrong fall damage (NoFall, ground spoof).", 5.0, 12.0, 0.80, true),
    Post(Category.PACKET, "Too many actions in one tick / wrong packet order (blink, packet bursts).", 12.0, 30.0, 0.40, false),
    AirLiquidPlace(Category.WORLD, "Placing blocks against air / water / lava.", 5.0, 12.0, 0.80, true),
    DuplicateRotPlace(Category.WORLD, "Abnormal rotation (delta below 10^-4) while placing.", 10.0, 25.0, 0.40, true),
    FabricatedPlace(Category.WORLD, "Fabricated cursor: clicking a block face that cannot be seen.", 6.0, 15.0, 0.80, false),
    FarPlace(Category.WORLD, "Placing blocks from too far away.", 5.0, 12.0, 0.85, true),
    InvalidPlace(Category.WORLD, "Invalid placement data (block not adjacent to clicked block, infinite cursor).", 3.0, 8.0, 0.90, false),
    PositionPlace(Category.WORLD, "Placing a block without looking at it.", 8.0, 20.0, 0.70, true),
    RotationPlace(Category.WORLD, "Flick-placing: abnormal rotation snap right before placing.", 10.0, 25.0, 0.50, true),
    AntiKB(Category.COMBAT, "Reduced or removed knockback.", 8.0, 20.0, 0.75, true),
    FastBreak(Category.WORLD, "Breaking blocks faster than physically possible.", 8.0, 20.0, 0.75, true),
    NegativeTimer(Category.MOVEMENT, "Timer below 0.7 / FakeLag / delayed packets.", 8.0, 20.0, 0.50, true),
    NoSlowA(Category.MOVEMENT, "Not slowing down while using an item (eating, bow, shield).", 8.0, 20.0, 0.75, true),
    EntityControl(Category.MISC, "Controlling rideable entities without saddle / at illegal speed.", 5.0, 12.0, 0.80, true),
    Aims(Category.COMBAT, "Aim analysis: KillAura angle, aim snaps, multi-aura.", 8.0, 20.0, 0.85, true),
    AutoClickers(Category.COMBAT, "Autoclicker: CPS limit and click consistency. (Drag/double click may false-flag.)", 10.0, 25.0, 0.70, true),
    WallClimb(Category.MOVEMENT, "Spider: climbing walls without a ladder/vine.", 6.0, 15.0, 0.80, true),
    Timer(Category.MOVEMENT, "Game speed manipulation (faster than 20 ticks per second).", 8.0, 20.0, 0.80, true),
    NoSlowB(Category.MOVEMENT, "Sprinting without enough food.", 6.0, 15.0, 0.70, true),
    Scaffold(Category.WORLD, "Scaffold / bridge speed: placing blocks under yourself too fast.", 8.0, 20.0, 0.75, true),
    XRay(Category.WORLD, "X-Ray: finding hidden ores far too directly (statistical).", 3.0, 6.0, 0.80, true);

    public enum Category { MOVEMENT, COMBAT, PACKET, WORLD, MISC }

    public final Category category;
    public final String description;
    public final double defKick;
    public final double defBan;
    public final double weight;
    /** true = exact check, false = approximation using the Bukkit API (no raw packet access) */
    public final boolean exact;

    CheckType(Category category, String description, double defKick, double defBan, double weight, boolean exact) {
        this.category = category;
        this.description = description;
        this.defKick = defKick;
        this.defBan = defBan;
        this.weight = weight;
        this.exact = exact;
    }

    public static CheckType find(String name) {
        for (CheckType t : values()) if (t.name().equalsIgnoreCase(name)) return t;
        return null;
    }
}
