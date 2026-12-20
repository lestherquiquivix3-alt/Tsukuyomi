package com.kingofdownlow.tsukuyomi.command;

import com.kingofdownlow.tsukuyomi.TsukuyomiPlugin;
import com.kingofdownlow.tsukuyomi.util.SmallCaps;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;

public final class TsukuyomiCommand implements CommandExecutor, TabCompleter {

    private final TsukuyomiPlugin plugin;

    public TsukuyomiCommand(TsukuyomiPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String adminPerm = plugin.getConfig().getString("permissions.admin", "tsukuyomi.admin");
        if (!sender.hasPermission(adminPerm)) {
            sender.sendMessage(SmallCaps.mm("<red>You lack permission (<white>" + adminPerm + "<red>)."));
            return true;
        }

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "give" -> {
                Player target = args.length >= 2 ? Bukkit.getPlayerExact(args[1]) : (sender instanceof Player p ? p : null);
                if (target == null) {
                    sender.sendMessage(SmallCaps.mm("<red>Player not found."));
                    return true;
                }
                target.getInventory().addItem(plugin.getTsukuyomiItem().createSword());
                sender.sendMessage(SmallCaps.mm("<green>Gave <gradient:#8B0000:#FF1E3C>Tsukuyomi</gradient> <green>to <white>" + target.getName()));
            }
            case "gui" -> {
                if (!(sender instanceof Player p)) {
                    sender.sendMessage(SmallCaps.mm("<red>Only players can open the config GUI."));
                    return true;
                }
                plugin.getConfigGui().open(p);
            }
            case "reload" -> {
                plugin.reloadConfig();
                plugin.syncAllOnlineSwords();
                sender.sendMessage(SmallCaps.mm("<green>Tsukuyomi config reloaded & swords synced!"));
            }
            case "config" -> handleConfigCmd(sender, args);
            default -> sendHelp(sender);
        }
        return true;
    }

    private void handleConfigCmd(CommandSender sender, String[] args) {
        if (args.length < 4) {
            sender.sendMessage(SmallCaps.mm("<red>Usage: /tsukuyomi config <f|shiftf|passive> <setting> <value>"));
            return;
        }
        String ability = args[1].toLowerCase();
        String setting = args[2].toLowerCase();
        double val;
        try {
            val = Double.parseDouble(args[3]);
        } catch (NumberFormatException e) {
            sender.sendMessage(SmallCaps.mm("<red>Invalid number: <white>" + args[3]));
            return;
        }

        String path = switch (ability) {
            case "f", "genjutsu" -> switch (setting) {
                case "cooldown" -> "abilities.genjutsu.cooldown-seconds";
                case "duration" -> "abilities.genjutsu.duration-seconds";
                case "damage" -> "abilities.genjutsu.damage-hearts";
                case "radius" -> "abilities.genjutsu.radius";
                default -> null;
            };
            case "shiftf", "tsukuyomi" -> switch (setting) {
                case "cooldown" -> "abilities.tsukuyomi.cooldown-seconds";
                case "duration" -> "abilities.tsukuyomi.duration-seconds";
                case "damage" -> "abilities.tsukuyomi.damage-hearts";
                case "strength" -> "abilities.tsukuyomi.strength-seconds";
                case "freeze" -> "abilities.tsukuyomi.freeze-seconds";
                case "radius" -> "abilities.tsukuyomi.radius";
                default -> null;
            };
            case "passive" -> switch (setting) {
                case "hits" -> "abilities.passive.hits-required";
                case "damage" -> "abilities.passive.bonus-damage-hearts";
                case "speed_level" -> "abilities.passive.speed-level";
                case "speed_duration" -> "abilities.passive.speed-duration-seconds";
                default -> null;
            };
            default -> null;
        };

        if (path == null) {
            sender.sendMessage(SmallCaps.mm("<red>Unknown ability or setting!"));
            return;
        }

        if (setting.equals("damage") || setting.equals("radius")) {
            plugin.getConfig().set(path, Math.max(0.0, val));
        } else {
            plugin.getConfig().set(path, Math.max(0, (int) Math.round(val)));
        }
        plugin.saveConfig();
        plugin.syncAllOnlineSwords();
        sender.sendMessage(SmallCaps.mm("<green>Updated <white>" + path + " <green>to <white>" + val));
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(SmallCaps.mm("<#FF1E3C><bold>Tsukuyomi Commands:</bold>"));
        sender.sendMessage(SmallCaps.mm("<gray>/tsukuyomi give [player]"));
        sender.sendMessage(SmallCaps.mm("<gray>/tsukuyomi gui"));
        sender.sendMessage(SmallCaps.mm("<gray>/tsukuyomi config <f|shiftf|passive> <setting> <value>"));
        sender.sendMessage(SmallCaps.mm("<gray>/tsukuyomi reload"));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) return List.of("give", "gui", "config", "reload");
        if (args.length == 2 && args[0].equalsIgnoreCase("config")) return List.of("f", "shiftf", "passive");
        if (args.length == 3 && args[0].equalsIgnoreCase("config")) {
            return switch (args[1].toLowerCase()) {
                case "f" -> List.of("cooldown", "duration", "damage", "radius");
                case "shiftf" -> List.of("cooldown", "duration", "damage", "strength", "freeze", "radius");
                case "passive" -> List.of("hits", "damage", "speed_level", "speed_duration");
                default -> List.of();
            };
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
            return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
        }
        return List.of();
    }
}
