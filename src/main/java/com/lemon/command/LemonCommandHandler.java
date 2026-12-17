package com.lemon.command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class LemonCommandHandler implements CommandExecutor, TabCompleter {

    private final LemonCommandPlugin plugin;
    private final ZoneManager zoneManager;
    private final LemonGuiManager guiManager;
    private final TeleportCountdownService countdownService;

    public LemonCommandHandler(
            LemonCommandPlugin plugin,
            ZoneManager zoneManager,
            LemonGuiManager guiManager,
            TeleportCountdownService countdownService
    ) {
        this.plugin = plugin;
        this.zoneManager = zoneManager;
        this.guiManager = guiManager;
        this.countdownService = countdownService;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String cmd = command.getName().toLowerCase(Locale.ROOT);

        if (cmd.equals("set")) {
            return handleSet(sender, args);
        }
        if (cmd.equals("reload")) {
            return handleReloadCommand(sender);
        }
        if (cmd.equals("lemoncommand")) {
            return handleLemonCommand(sender, args);
        }
        if (cmd.equals("rgb")) {
            return handleRgb(sender, args);
        }
        if (cmd.equals("smallcaps")) {
            return handleSmallCaps(sender, args);
        }

        ZoneManager.ZoneConfigEntry setEntry = zoneManager.findBySetCommand(cmd);
        if (setEntry != null) {
            return handleDirectSet(sender, setEntry);
        }

        ZoneManager.ZoneConfigEntry warpEntry = zoneManager.findByWarpCommand(cmd);
        if (warpEntry != null) {
            return handleWarp(sender, warpEntry);
        }

        return false;
    }

    private boolean handleReloadCommand(CommandSender sender) {
        if (!sender.hasPermission("lemoncommand.admin")) {
            send(sender, plugin.getMsg("no-permission"));
            return true;
        }
        plugin.reloadAll();
        send(sender, plugin.getMsg("reloaded"));
        return true;
    }

    private boolean handleSet(CommandSender sender, String[] args) {
        if (!sender.hasPermission("lemoncommand.admin")) {
            send(sender, plugin.getMsg("no-permission"));
            return true;
        }
        if (!(sender instanceof Player player)) {
            send(sender, plugin.getMsg("player-only"));
            return true;
        }
        if (args.length == 0) {
            sender.sendMessage(TextFormatter.colorize("&e/set <zone>"));
            return true;
        }
        String joined = ZoneManager.normalize(String.join("", args));
        ZoneManager.ZoneConfigEntry entry = zoneManager.findByKey(joined);
        if (entry == null) {
            sender.sendMessage(TextFormatter.colorize("&cUnknown zone in config: &f" + String.join(" ", args)));
            return true;
        }
        return handleDirectSet(player, entry);
    }

    private boolean handleDirectSet(CommandSender sender, ZoneManager.ZoneConfigEntry entry) {
        if (!sender.hasPermission("lemoncommand.admin")) {
            send(sender, plugin.getMsg("no-permission"));
            return true;
        }
        if (!(sender instanceof Player player)) {
            send(sender, plugin.getMsg("player-only"));
            return true;
        }
        zoneManager.setZone(entry.key(), player.getLocation());
        String display = TextFormatter.toSmallCaps(entry.display());
        send(sender, plugin.getMsg("zone-set").replace("{zone}", display));
        return true;
    }

    private boolean handleWarp(CommandSender sender, ZoneManager.ZoneConfigEntry entry) {
        if (!sender.hasPermission("lemoncommand.use")) {
            send(sender, plugin.getMsg("no-permission"));
            return true;
        }
        if (!(sender instanceof Player player)) {
            send(sender, plugin.getMsg("player-only"));
            return true;
        }
        countdownService.startTeleportCountdown(player, entry);
        return true;
    }

    private boolean handleLemonCommand(CommandSender sender, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            return handleReloadCommand(sender);
        }
        if (!sender.hasPermission("lemoncommand.use")) {
            send(sender, plugin.getMsg("no-permission"));
            return true;
        }
        if (!(sender instanceof Player player)) {
            send(sender, plugin.getMsg("player-only"));
            return true;
        }
        guiManager.openGui(player);
        return true;
    }

    private boolean handleRgb(CommandSender sender, String[] args) {
        if (!sender.hasPermission("lemoncommand.use")) {
            send(sender, plugin.getMsg("no-permission"));
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(TextFormatter.colorize("&eUsage: /rgb <#RRGGBB> [#RRGGBB] <text...>"));
            return true;
        }

        String c1 = TextFormatter.normalizeHex(args[0]);
        if (c1 == null) {
            sender.sendMessage(TextFormatter.colorize("&cInvalid hex color: &f" + args[0]));
            return true;
        }

        String c2 = args.length >= 3 ? TextFormatter.normalizeHex(args[1]) : null;
        if (c2 != null) {
            String text = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
            sender.sendMessage(TextFormatter.gradient(text, c1, c2, true));
        } else {
            String text = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
            sender.sendMessage(TextFormatter.rgb(text, c1, true));
        }
        return true;
    }

    private boolean handleSmallCaps(CommandSender sender, String[] args) {
        if (!sender.hasPermission("lemoncommand.use")) {
            send(sender, plugin.getMsg("no-permission"));
            return true;
        }
        if (args.length == 0) {
            sender.sendMessage(TextFormatter.colorize("&eUsage: /smallcaps <text...>"));
            return true;
        }
        String converted = TextFormatter.toSmallCaps(String.join(" ", args));
        sender.sendMessage(TextFormatter.colorize("&a" + converted));
        return true;
    }

    private void send(CommandSender sender, String raw) {
        sender.sendMessage(TextFormatter.colorize(plugin.getMsg("prefix") + raw));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (command.getName().equalsIgnoreCase("set") && args.length == 1) {
            List<String> out = new ArrayList<>();
            String prefix = args[0].toLowerCase(Locale.ROOT);
            for (ZoneManager.ZoneConfigEntry entry : zoneManager.getAllEntries()) {
                if (entry.key().startsWith(prefix)) {
                    out.add(entry.key());
                }
            }
            return out;
        }
        if (command.getName().equalsIgnoreCase("lemoncommand") && args.length == 1) {
            if ("reload".startsWith(args[0].toLowerCase(Locale.ROOT))) {
                return Collections.singletonList("reload");
            }
        }
        return Collections.emptyList();
    }
}
