package me.anticheat;

import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.HoverEvent;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/** /anticheat (/ac): help, reload, alerts, check, info, history, top, checks, toggle, reset, exempt, stats. */
public class AntiCheatCommand implements CommandExecutor, TabCompleter {
    private static final List<String> SUBS = Arrays.asList("help", "check", "info", "history", "top", "checks", "alerts",
            "stats", "freeze", "unfreeze", "reload", "toggle", "reset", "exempt", "unexempt");

    private final AdvancedAntiCheat plugin;
    private final ViolationManager vm;
    private final Settings s;

    public AntiCheatCommand(AdvancedAntiCheat plugin) {
        this.plugin = plugin;
        this.vm = plugin.violations();
        this.s = plugin.settings();
    }

    private void send(CommandSender to, String text) {
        to.sendMessage(Util.color(text));
    }

    private boolean staff(CommandSender sender) {
        if (sender.hasPermission("anticheat.staff") || sender.hasPermission("anticheat.admin")) return true;
        sender.sendMessage(s.msg("no-permission"));
        return false;
    }

    private boolean admin(CommandSender sender) {
        if (sender.hasPermission("anticheat.admin")) return true;
        sender.sendMessage(s.msg("no-permission"));
        return false;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            if (!staff(sender)) return true;
            help(sender, label);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "reload":
                if (!admin(sender)) return true;
                plugin.reload();
                sender.sendMessage(s.msg("reloaded"));
                return true;
            case "alerts":
                if (!staff(sender)) return true;
                alerts(sender, args);
                return true;
            case "check":
                if (!staff(sender)) return true;
                if (args.length < 2) { send(sender, "&cUsage: /" + label + " check <player>"); return true; }
                check(sender, args[1]);
                return true;
            case "info":
                if (!staff(sender)) return true;
                if (args.length < 2) { send(sender, "&cUsage: /" + label + " info <player>"); return true; }
                info(sender, args[1]);
                return true;
            case "history":
                if (!staff(sender)) return true;
                if (args.length < 2) { send(sender, "&cUsage: /" + label + " history <player> [amount]"); return true; }
                history(sender, args[1], args.length > 2 ? args[2] : "10");
                return true;
            case "top":
                if (!staff(sender)) return true;
                top(sender);
                return true;
            case "checks":
                if (!staff(sender)) return true;
                checks(sender, args.length > 1 ? args[1] : null);
                return true;
            case "stats":
                if (!staff(sender)) return true;
                stats(sender);
                return true;
            case "toggle":
                if (!admin(sender)) return true;
                toggle(sender, args);
                return true;
            case "reset":
                if (!admin(sender)) return true;
                reset(sender, args);
                return true;
            case "exempt":
            case "unexempt":
                if (!admin(sender)) return true;
                exempt(sender, args, sub.equals("exempt"));
                return true;
            case "freeze":
            case "unfreeze": {
                PluginCommand es = plugin.getCommand("esmpl");
                if (es != null && es.getExecutor() != null) es.getExecutor().onCommand(sender, es, "esmpl", args);
                return true;
            }
            default:
                send(sender, "&cUnknown sub-command. Use &f/" + label + " help");
                return true;
        }
    }

    // ------------------------------------------------------------------ help
    private void help(CommandSender sender, String label) {
        send(sender, "&8&m-------&r &c&lAdvancedAntiCheat &7v" + plugin.getDescription().getVersion() + " &8&m-------");
        String[][] lines = {
                {"check <player>", "How sure are we that the player cheats (0-99%)"},
                {"info <player>", "Violation levels of all checks"},
                {"history <player> [n]", "Last flags: who flagged what and when"},
                {"top", "Most suspicious online players"},
                {"checks [name]", "List all checks / details of one check"},
                {"alerts [on|off]", "Toggle your flag alerts"},
                {"stats", "Server wide anti-cheat statistics"},
                {"freeze <player>", "Freeze for screenshare (same as /esmpl freeze)"},
                {"unfreeze <player>", "Unfreeze a player"},
                {"toggle <check>", "Enable/disable a check until reload"},
                {"reset <player|all>", "Reset violation levels"},
                {"exempt <player> [min]", "Temporarily ignore a player"},
                {"unexempt <player>", "Remove the exemption"},
                {"reload", "Reload config.yml"},
        };
        for (String[] l : lines) send(sender, "&c/" + label + " " + l[0] + " &8- &7" + l[1]);
        send(sender, "&c/esmpl help &8- &7ScreenShare / freeze commands");
    }

    // ---------------------------------------------------------------- alerts
    private void alerts(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) { send(sender, "&cOnly players can toggle alerts."); return; }
        PlayerData d = vm.data((Player) sender);
        if (args.length > 1) d.alerts = args[1].equalsIgnoreCase("on");
        else d.alerts = !d.alerts;
        sender.sendMessage(s.msg(d.alerts ? "alerts-on" : "alerts-off"));
    }

    // ----------------------------------------------------------------- check
    private void check(CommandSender sender, String name) {
        PlayerData d = vm.findByName(name);
        if (d == null) { sender.sendMessage(s.msg("player-not-found", "player", name)); return; }
        ConfidenceCalculator.Result r = plugin.confidence().calculate(d);
        Player online = Bukkit.getPlayer(d.uuid);

        send(sender, "&8&m--------&r &c&lCheat Check &8&m--------");
        send(sender, "&7Player: &f" + d.name + " &8(" + (online != null ? "&aonline" : "&7offline") + "&8)"
                + (online != null ? " &7Ping: &f" + r.ping + "ms" : ""));
        send(sender, "&7Confidence: " + r.color + "&l" + (int) Math.round(r.percent) + "% &8- " + r.color + r.label);
        send(sender, ConfidenceCalculator.bar(r.percent, 30));
        send(sender, "&7Total VL: &c" + Util.fmt(d.totalVl()) + " &8| &7Flags (session): &f" + d.totalSessionFlags()
                + " &8| &7Last 2 min: &f" + r.recentFlags + " &8| &7Categories: &f" + r.categories);
        send(sender, "&7Previous kicks: &f" + d.lifetimeKicks + " &8| &7Previous bans: &f" + d.lifetimeBans
                + " &8| &7Last flag: &f" + Util.ago(d.lastFlagTime));
        if (plugin.freeze().isFrozen(d.uuid)) {
            FreezeManager.FrozenInfo fi = plugin.freeze().info(d.uuid);
            send(sender, "&b&lFROZEN &7by &f" + fi.by + " &7(" + Util.formatDuration(System.currentTimeMillis() - fi.since) + ")");
        }
        if (r.ping >= 250) send(sender, "&eNote: high ping lowers the confidence value.");
        if (r.serverLag) send(sender, "&eNote: the server lagged recently, timing flags may be inaccurate.");

        if (!r.top.isEmpty()) {
            send(sender, "&7Strongest evidence:");
            for (CheckType c : r.top) {
                double vl = d.vl.getOrDefault(c, 0.0);
                PlayerData.FlagRecord last = null;
                for (PlayerData.FlagRecord f : d.history) if (f.check == c) { last = f; break; }
                send(sender, " &8» &c" + c.name() + " &7VL &c" + Util.fmt(vl) + "&8/&c" + Util.fmt(s.kickVl(c))
                        + (last != null ? " &8- &7" + last.info + " &8(" + Util.ago(last.time) + ")" : ""));
            }
        } else {
            send(sender, "&aNo active violations.");
        }

        String advice = "&7Advice: &e" + r.advice;
        if (sender instanceof Player && r.percent >= 30 && online != null && !plugin.freeze().isFrozen(d.uuid)) {
            BaseComponent[] comps = new ComponentBuilder(Util.color(advice + " "))
                    .append(Util.color("&8[&b&lFREEZE&8]"))
                    .event(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/esmpl freeze " + d.name))
                    .event(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new ComponentBuilder(Util.color("&7Click to freeze &f" + d.name + " &7for a screenshare")).create()))
                    .create();
            ((Player) sender).spigot().sendMessage(comps);
        } else {
            send(sender, advice);
        }
    }

    // ------------------------------------------------------------------ info
    private void info(CommandSender sender, String name) {
        PlayerData d = vm.findByName(name);
        if (d == null) { sender.sendMessage(s.msg("player-not-found", "player", name)); return; }
        send(sender, "&8&m--------&r &c&lViolations &7- &f" + d.name + " &8&m--------");
        if (d.vl.isEmpty()) {
            send(sender, "&aNo active violations.");
        } else {
            List<Map.Entry<CheckType, Double>> list = new ArrayList<>(d.vl.entrySet());
            list.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
            for (Map.Entry<CheckType, Double> e : list) {
                CheckType c = e.getKey();
                send(sender, " &8» &c" + c.name() + " &7VL: &c" + Util.fmt(e.getValue()) + "&8/&c" + Util.fmt(s.kickVl(c))
                        + " &8(&7ban at &c" + Util.fmt(s.banVl(c)) + "&8) &7flags: &f" + d.sessionFlags.getOrDefault(c, 0));
            }
        }
        send(sender, "&7Total VL: &c" + Util.fmt(d.totalVl()) + " &8(kick at &c"
                + plugin.getConfig().getDouble("punishments.total-kick-vl", 60) + "&8, ban at &c"
                + plugin.getConfig().getDouble("punishments.total-ban-vl", 150) + "&8)");
        if (!d.lifetimeFlags.isEmpty()) {
            String life = d.lifetimeFlags.entrySet().stream()
                    .sorted((a, b) -> b.getValue() - a.getValue()).limit(8)
                    .map(e -> e.getKey().name() + "&8:&f" + e.getValue()).collect(Collectors.joining("&7, &c"));
            send(sender, "&7Lifetime flags: &c" + life);
        }
    }

    // --------------------------------------------------------------- history
    private void history(CommandSender sender, String name, String amount) {
        PlayerData d = vm.findByName(name);
        if (d == null) { sender.sendMessage(s.msg("player-not-found", "player", name)); return; }
        int n;
        try { n = Math.max(1, Math.min(40, Integer.parseInt(amount))); } catch (NumberFormatException ex) { n = 10; }
        send(sender, "&8&m--------&r &c&lFlag history &7- &f" + d.name + " &8&m--------");
        if (d.history.isEmpty()) {
            send(sender, "&7No flags recorded since the last restart.");
            return;
        }
        int i = 0;
        for (PlayerData.FlagRecord f : d.history) {
            if (i++ >= n) break;
            send(sender, " &8" + Util.ago(f.time) + " &c" + f.check.name() + " &8(&7" + f.info + "&8) &7VL &c" + Util.fmt(f.vl));
        }
    }

    // ------------------------------------------------------------------- top
    private void top(CommandSender sender) {
        send(sender, "&8&m--------&r &c&lMost suspicious players &8&m--------");
        int i = 0;
        List<PlayerData> online = new ArrayList<>();
        for (PlayerData d : vm.sortedByVl()) if (Bukkit.getPlayer(d.uuid) != null && d.totalVl() > 0) online.add(d);
        if (online.isEmpty()) { send(sender, "&aNobody has active violations. All clean!"); return; }
        for (PlayerData d : online) {
            if (i++ >= 10) break;
            ConfidenceCalculator.Result r = plugin.confidence().calculate(d);
            send(sender, " &8" + i + ". &f" + d.name + " &8- " + r.color + (int) Math.round(r.percent) + "% &8(&7VL " + Util.fmt(d.totalVl()) + "&8) &7" + r.label);
        }
    }

    // ---------------------------------------------------------------- checks
    private void checks(CommandSender sender, String arg) {
        if (arg != null) {
            CheckType c = CheckType.find(arg);
            if (c != null) {
                send(sender, "&8&m------&r &c" + c.name() + " &8[&7" + c.category.name() + "&8] &8&m------");
                send(sender, "&7" + c.description);
                send(sender, "&7Enabled: " + (s.enabled(c) ? "&atrue" : "&cfalse") + " &8| &7Punish: &f" + s.punishable(c));
                send(sender, "&7Kick at VL &c" + Util.fmt(s.kickVl(c)) + " &8| &7Ban at VL &c" + Util.fmt(s.banVl(c))
                        + " &8| &7VL/flag &f" + s.vlPerFlag(c) + " &8| &7Weight &f" + Util.fmt(s.weight(c)));
                send(sender, c.exact ? "&7Type: &aexact check" : "&7Type: &eapproximation (Bukkit API has no raw packet access)");
                return;
            }
        }
        send(sender, "&8&m--------&r &c&lChecks &7(" + CheckType.values().length + ") &8&m--------");
        send(sender, "&aGreen = enabled &8| &cRed = disabled &8| &e* = approximation");
        for (CheckType.Category cat : CheckType.Category.values()) {
            StringBuilder sb = new StringBuilder("&7" + cat.name() + "&8: ");
            for (CheckType c : CheckType.values()) {
                if (c.category != cat) continue;
                sb.append(s.enabled(c) ? "&a" : "&c").append(c.name()).append(c.exact ? "" : "&e*").append("&8, ");
            }
            send(sender, sb.toString());
        }
        send(sender, "&7Details: &f/ac checks <name>");
    }

    // ----------------------------------------------------------------- stats
    private void stats(CommandSender sender) {
        int enabled = 0;
        for (CheckType c : CheckType.values()) if (s.enabled(c)) enabled++;
        int withVl = 0;
        for (PlayerData d : vm.all()) if (d.totalVl() > 0) withVl++;
        send(sender, "&8&m--------&r &c&lAntiCheat stats &8&m--------");
        send(sender, "&7Checks enabled: &f" + enabled + "&8/&f" + CheckType.values().length);
        send(sender, "&7Flags since start: &f" + vm.totalFlagsSession() + " &8| &7Players with VL: &f" + withVl);
        send(sender, "&7Frozen players: &f" + plugin.freeze().all().size() + " &8| &7TPS: &f" + Util.fmt(plugin.tick().tps()));
        send(sender, "&7Punishments: " + (plugin.getConfig().getBoolean("punishments.enabled", true) ? "&aenabled" : "&edry-run (alerts only)")
                + " &8| &7Ban duration: &f" + plugin.getConfig().getString("punishments.ban.duration", "1h"));
    }

    // ---------------------------------------------------------------- toggle
    private void toggle(CommandSender sender, String[] args) {
        if (args.length < 2) { send(sender, "&cUsage: /ac toggle <check>"); return; }
        CheckType c = CheckType.find(args[1]);
        if (c == null) { send(sender, "&cUnknown check: &f" + args[1] + " &7(see /ac checks)"); return; }
        s.setEnabled(c, !s.enabled(c));
        send(sender, s.prefix() + "&f" + c.name() + " &7is now " + (s.enabled(c) ? "&aenabled" : "&cdisabled") + " &8(until /ac reload - edit config.yml to make it permanent)");
    }

    private void reset(CommandSender sender, String[] args) {
        if (args.length < 2) { send(sender, "&cUsage: /ac reset <player|all>"); return; }
        if (args[1].equalsIgnoreCase("all")) {
            vm.resetAll();
            send(sender, s.prefix() + "&aReset violation levels of &fall &aplayers.");
            return;
        }
        PlayerData d = vm.findByName(args[1]);
        if (d == null) { sender.sendMessage(s.msg("player-not-found", "player", args[1])); return; }
        vm.resetPlayer(d);
        send(sender, s.prefix() + "&aReset violation levels of &f" + d.name + "&a.");
    }

    private void exempt(CommandSender sender, String[] args, boolean on) {
        if (args.length < 2) { send(sender, "&cUsage: /ac " + (on ? "exempt <player> [minutes]" : "unexempt <player>")); return; }
        PlayerData d = vm.findByName(args[1]);
        if (d == null) { sender.sendMessage(s.msg("player-not-found", "player", args[1])); return; }
        if (on) {
            int min = 10;
            if (args.length > 2) try { min = Integer.parseInt(args[2]); } catch (NumberFormatException ignored) { }
            d.exemptUntil = System.currentTimeMillis() + min * 60_000L;
            send(sender, s.prefix() + "&f" + d.name + " &7is exempt from checks for &f" + min + " &7minutes.");
        } else {
            d.exemptUntil = 0;
            send(sender, s.prefix() + "&f" + d.name + " &7is checked again.");
        }
    }

    // ------------------------------------------------------------------ tab
    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String sub : SUBS) if (sub.startsWith(args[0].toLowerCase())) out.add(sub);
            return out;
        }
        if (args.length == 2) {
            String sub = args[0].toLowerCase();
            String pre = args[1].toLowerCase();
            switch (sub) {
                case "check": case "info": case "history": case "reset": case "exempt": case "unexempt": case "freeze":
                    for (Player p : Bukkit.getOnlinePlayers()) if (p.getName().toLowerCase().startsWith(pre)) out.add(p.getName());
                    if (sub.equals("reset") && "all".startsWith(pre)) out.add("all");
                    break;
                case "unfreeze":
                    for (String n : plugin.freeze().frozenNames()) if (n.toLowerCase().startsWith(pre)) out.add(n);
                    break;
                case "toggle": case "checks":
                    for (CheckType c : CheckType.values()) if (c.name().toLowerCase().startsWith(pre)) out.add(c.name());
                    break;
                case "alerts":
                    out.addAll(Arrays.asList("on", "off"));
                    break;
                default:
                    break;
            }
        }
        return out;
    }
}
