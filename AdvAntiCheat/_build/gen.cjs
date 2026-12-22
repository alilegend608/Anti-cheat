// Generates CheckType.java, checks section of config.yml and website JSON from a single table.
const fs = require('fs');
// [name, category, description, kickVl, banVl, confidenceWeight, mode]  mode: R = real, A = approximation (Bukkit API has no packet access)
const T = [
['Simulation','MOVEMENT','Movement prediction: speed, fly, hover, jump height, gravity. Detects Speed/Fly/Jesus-like movement.',15,40,0.80,'R'],
['AimDuplicateLook','COMBAT','Repeated identical rotation deltas (scripted/fixed rotation packets).',20,50,0.30,'A'],
['AimModulo360','COMBAT','Sudden rotation of more than 320 degrees between two packets.',6,15,0.70,'R'],
['BadPacketA','PACKET','Duplicate/invalid hotbar slot change.',15,40,0.50,'R'],
['BadPacketB','PACKET','Moving independently while riding an entity (entity movement bypass).',10,25,0.60,'A'],
['BadPacketC','PACKET','Interacting with / attacking yourself.',4,10,0.90,'R'],
['BadPacketD','PACKET','Invalid pitch (above +90 or below -90).',4,10,0.90,'R'],
['BadPacketE','PACKET','Position disabler (C04 -> C06): only rotation packets while hovering in air.',10,25,0.60,'A'],
['BadPacketF','PACKET','Wrong/duplicate Stop-Sprint (or Start-Sprint) packets.',15,40,0.40,'R'],
['BadPacketG','PACKET','Wrong/duplicate Stop-Sneak (or Start-Sneak) packets.',15,40,0.40,'R'],
['BadPacketH','PACKET','Attack without swing animation.',10,25,0.60,'R'],
['BadPacketI','PACKET','Fly ability spoof (flying without permission / toggle spam).',5,12,0.80,'A'],
['BadPacketJ','PACKET','Spoofed vehicle packets (mount/dismount spam).',10,25,0.50,'A'],
['BadPacketK','PACKET','Spectator disabler: spectator-only actions / noclip in survival.',6,15,0.80,'A'],
['BadPacketL','PACKET','Disabler: impossible single move distance (position packet manipulation).',5,12,0.70,'A'],
['BadPacketM','PACKET','Disabler: impossible state (sprinting and sneaking together).',15,40,0.40,'A'],
['BadPacketO','PACKET','KeepAlive flood / wrong KeepAlive response (abnormal ping spikes).',10,25,0.30,'A'],
['BadPacketP','PACKET','Illegal inventory click (invalid slot, button or click spam).',8,20,0.70,'R'],
['BadPacketQ','PACKET','Disabler: performing actions while dead or sleeping.',8,20,0.50,'R'],
['BadPacketR','PACKET','Disabler: performing world actions while a container GUI is open.',8,20,0.60,'R'],
['BadPacketT','PACKET','Invalid motion/position values (NaN / infinite / out of bounds).',5,12,0.80,'R'],
['BadPacketU','PACKET','Invalid block/use animation (using hand without a usable item).',8,20,0.50,'A'],
['Reach','COMBAT','Hitting entities from an illegal distance.',6,15,0.90,'R'],
['CrashB','PACKET','Creative inventory action while not in creative mode (fires on forks that report the event).',2,4,1.00,'A'],
['NoFallA','MOVEMENT','Missing / wrong fall damage (NoFall, ground spoof).',5,12,0.80,'R'],
['Post','PACKET','Too many actions in one tick / wrong packet order (blink, packet bursts).',12,30,0.40,'A'],
['AirLiquidPlace','WORLD','Placing blocks against air / water / lava.',5,12,0.80,'R'],
['DuplicateRotPlace','WORLD','Abnormal rotation (delta below 10^-4) while placing.',10,25,0.40,'R'],
['FabricatedPlace','WORLD','Fabricated cursor: clicking a block face that cannot be seen.',6,15,0.80,'A'],
['FarPlace','WORLD','Placing blocks from too far away.',5,12,0.85,'R'],
['InvalidPlace','WORLD','Invalid placement data (block not adjacent to clicked block, infinite cursor).',3,8,0.90,'A'],
['PositionPlace','WORLD','Placing a block without looking at it.',8,20,0.70,'R'],
['RotationPlace','WORLD','Flick-placing: abnormal rotation snap right before placing.',10,25,0.50,'R'],
['AntiKB','COMBAT','Reduced or removed knockback.',8,20,0.75,'R'],
['FastBreak','WORLD','Breaking blocks faster than physically possible.',8,20,0.75,'R'],
['NegativeTimer','MOVEMENT','Timer below 0.7 / FakeLag / delayed packets.',8,20,0.50,'R'],
['NoSlowA','MOVEMENT','Not slowing down while using an item (eating, bow, shield).',8,20,0.75,'R'],
['EntityControl','MISC','Controlling rideable entities without saddle / at illegal speed.',5,12,0.80,'R'],
['Aims','COMBAT','Aim analysis: KillAura angle, aim snaps, multi-aura.',8,20,0.85,'R'],
['AutoClickers','COMBAT','Autoclicker: CPS limit and click consistency. (Drag/double click may false-flag.)',10,25,0.70,'R'],
['WallClimb','MOVEMENT','Spider: climbing walls without a ladder/vine.',6,15,0.80,'R'],
['Timer','MOVEMENT','Game speed manipulation (faster than 20 ticks per second).',8,20,0.80,'R'],
['NoSlowB','MOVEMENT','Sprinting without enough food.',6,15,0.70,'R'],
['Scaffold','WORLD','Scaffold / bridge speed: placing blocks under yourself too fast.',8,20,0.75,'R'],
['XRay','WORLD','X-Ray: finding hidden ores far too directly (statistical).',3,6,0.80,'R'],
];

const names = T.map(t => t[0]);
let java = `package me.anticheat;

/**
 * All checks (flags). GENERATED from the check table - config.yml can override every value.
 */
public enum CheckType {
`;
java += T.map((t, i) => `    ${t[0]}(Category.${t[1]}, ${JSON.stringify(t[2])}, ${t[3]}.0, ${t[4]}.0, ${t[5].toFixed(2)}, ${t[6] === 'R'})`).join(',\n');
java += `;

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
`;
fs.writeFileSync('plugin/src/main/java/me/anticheat/CheckType.java', java);

let y = `# ===========================================================================
#  PER-CHECK SETTINGS
#  enabled          : turn the check on/off
#  punish           : false = only alert staff, never kick/ban for this check
#  kick-vl          : violation level at which the player is KICKED
#  ban-vl           : violation level at which the player is BANNED (punishments.ban.duration, default 1h)
#  vl-per-flag      : multiplier for violation level added per flag (0.5 = half as strict)
#  confidence-weight: how strongly this check counts in /ac check (0.0 - 1.0)
# ===========================================================================
checks:
`;
for (const t of T) {
  y += `  ${t[0]}:   # [${t[1]}] ${t[2]}${t[6] === 'A' ? ' (approximation)' : ''}
    enabled: true
    punish: true
    kick-vl: ${t[3]}.0
    ban-vl: ${t[4]}.0
    vl-per-flag: 1.0
    confidence-weight: ${t[5].toFixed(2)}
`;
}
fs.writeFileSync('plugin/_build/checks.generated.yml', y);
fs.writeFileSync('src/checks.json', JSON.stringify(T.map(t => ({ name: t[0], category: t[1], description: t[2], kick: t[3], ban: t[4], weight: t[5], exact: t[6] === 'R' })), null, 1));
console.log(T.length + ' checks generated');
