package me.anticheat;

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
import java.util.UUID;

/** /esmpl freeze|unfreeze|list|tp|check - ScreenShare tools. */
public class EsmplCommand implements CommandExecutor, TabCompleter {
    private static final List<String> SUBS = Arrays.asList("freeze", "unfreeze", "list", "tp", "check", "help");

    private final AdvancedAntiCheat plugin;
    private final Settings s;

    public EsmplCommand(AdvancedAntiCheat plugin) {
        this.plugin = plugin;
        this.s = plugin.settings();
    }

    private void send(CommandSender to, String text) {
        to.sendMessage(Util.color(text));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!sender.hasPermission("esmpl.use") && !sender.hasPermission("anticheat.admin")) {
            sender.sendMessage(s.msg("no-permission"));
            return true;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            help(sender);
            return true;
        }
        FreezeManager fm = plugin.freeze();
        String sub = args[0].toLowerCase(Locale.ROOT);

        switch (sub) {
            case "freeze": {
                if (args.length < 2) { send(sender, "&cUsage: /esmpl freeze <player>"); return true; }
                Player t = Bukkit.getPlayerExact(args[1]);
                if (t == null) { sender.sendMessage(s.msg("player-not-found", "player", args[1])); return true; }
                if (fm.isFrozen(t.getUniqueId())) { send(sender, s.prefix() + "&f" + t.getName() + " &7is already frozen."); return true; }
                String err = fm.freeze(sender, t);
                if (err != null) sender.sendMessage(err);
                return true;
            }
            case "unfreeze": {
                if (args.length < 2) { send(sender, "&cUsage: /esmpl unfreeze <player|all>"); return true; }
                if (args[1].equalsIgnoreCase("all")) {
                    int n = 0;
                    for (UUID id : new ArrayList<>(fm.all().keySet())) if (fm.unfreeze(sender, id)) n++;
                    send(sender, s.prefix() + "&aUnfroze &f" + n + " &aplayer(s).");
                    return true;
                }
                UUID id = fm.findFrozenByName(args[1]);
                if (id == null) { send(sender, s.prefix() + "&f" + args[1] + " &7is not frozen."); return true; }
                fm.unfreeze(sender, id);
                return true;
            }
            case "list": {
                send(sender, "&8&m-------&r &b&lFrozen players &8&m-------");
                if (fm.all().isEmpty()) { send(sender, "&7Nobody is frozen."); return true; }
                for (Map.Entry<UUID, FreezeManager.FrozenInfo> e : fm.all().entrySet()) {
                    FreezeManager.FrozenInfo i = e.getValue();
                    boolean on = Bukkit.getPlayer(e.getKey()) != null;
                    send(sender, " &8» &f" + i.name + " &8(" + (on ? "&aonline" : "&coffline") + "&8) &7by &f" + i.by
                            + " &7- " + Util.formatDuration(System.currentTimeMillis() - i.since));
                }
                return true;
            }
            case "tp": {
                if (!(sender instanceof Player)) { send(sender, "&cOnly players can teleport."); return true; }
                if (args.length < 2) { send(sender, "&cUsage: /esmpl tp <player>"); return true; }
                Player t = Bukkit.getPlayerExact(args[1]);
                if (t == null) { sender.sendMessage(s.msg("player-not-found", "player", args[1])); return true; }
                ((Player) sender).teleport(t);
                send(sender, s.prefix() + "&7Teleported to &f" + t.getName() + "&7.");
                return true;
            }
            case "check": {
                if (args.length < 2) { send(sender, "&cUsage: /esmpl check <player>"); return true; }
                PluginCommand ac = plugin.getCommand("anticheat");
                if (ac != null && ac.getExecutor() != null) ac.getExecutor().onCommand(sender, ac, "ac", new String[]{"check", args[1]});
                return true;
            }
            default: {
                // /esmpl <player> toggles the freeze
                Player t = Bukkit.getPlayerExact(args[0]);
                if (t != null) {
                    if (fm.isFrozen(t.getUniqueId())) fm.unfreeze(sender, t.getUniqueId());
                    else {
                        String err = fm.freeze(sender, t);
                        if (err != null) sender.sendMessage(err);
                    }
                    return true;
                }
                help(sender);
                return true;
            }
        }
    }

    private void help(CommandSender sender) {
        send(sender, "&8&m-------&r &b&lESMPL ScreenShare &8&m-------");
        send(sender, "&b/esmpl freeze <player> &8- &7Freeze a suspect (no move / no interact / private chat)");
        send(sender, "&b/esmpl unfreeze <player|all> &8- &7Release the player");
        send(sender, "&b/esmpl <player> &8- &7Toggle freeze");
        send(sender, "&b/esmpl list &8- &7Show frozen players");
        send(sender, "&b/esmpl tp <player> &8- &7Teleport to the suspect");
        send(sender, "&b/esmpl check <player> &8- &7Cheat confidence (same as /ac check)");
        send(sender, "&7Logging out while frozen = ban (see freeze.logout-punish in config.yml)");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String sub : SUBS) if (sub.startsWith(args[0].toLowerCase())) out.add(sub);
            return out;
        }
        if (args.length == 2) {
            String pre = args[1].toLowerCase();
            String sub = args[0].toLowerCase();
            if (sub.equals("unfreeze")) {
                for (String n : plugin.freeze().frozenNames()) if (n.toLowerCase().startsWith(pre)) out.add(n);
                if ("all".startsWith(pre)) out.add("all");
            } else if (sub.equals("freeze") || sub.equals("tp") || sub.equals("check")) {
                for (Player p : Bukkit.getOnlinePlayers()) if (p.getName().toLowerCase().startsWith(pre)) out.add(p.getName());
            }
        }
        return out;
    }
}
