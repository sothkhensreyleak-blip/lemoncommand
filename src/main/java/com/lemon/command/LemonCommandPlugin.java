package com.lemon.command;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class LemonCommandPlugin extends JavaPlugin {

    private ZoneManager zoneManager;
    private TeleportCountdownService countdownService;
    private LemonGuiManager guiManager;
    private LemonCommandHandler commandHandler;
    private final Map<String, Command> dynamicCommands = new HashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.zoneManager = new ZoneManager(this);
        this.countdownService = new TeleportCountdownService(this, this.zoneManager);
        this.guiManager = new LemonGuiManager(this, this.zoneManager, this.countdownService);
        this.commandHandler = new LemonCommandHandler(this, this.zoneManager, this.countdownService);

        getServer().getPluginManager().registerEvents(this.guiManager, this);
        bindCommands();

        getLogger().info("LemonCommand enabled.");
    }

    @Override
    public void onDisable() {
        getLogger().info("LemonCommand disabled.");
    }

    public void reloadAll() {
        reloadConfig();
        this.zoneManager.reloadEntries();
        bindCommands();
    }

    private void bindCommands() {
        Set<String> names = new LinkedHashSet<>();
        names.add("set");
        names.add("reload");
        names.add("rgb");
        names.add("smallcaps");

        for (ZoneManager.ZoneConfigEntry entry : zoneManager.getAllEntries()) {
            names.add(entry.warpCommand());
            names.add(entry.setCommand());
        }

        CommandMap commandMap = getCommandMap();

        for (String name : names) {
            String lower = name.toLowerCase(Locale.ROOT);
            PluginCommand cmd = getCommand(lower);
            if (cmd != null) {
                cmd.setExecutor(commandHandler);
                cmd.setTabCompleter(commandHandler);
                continue;
            }

            if (commandMap != null && !dynamicCommands.containsKey(lower)) {
                DynamicZoneCommand dynamicCmd = new DynamicZoneCommand(lower);
                commandMap.register(getName().toLowerCase(Locale.ROOT), dynamicCmd);
                dynamicCommands.put(lower, dynamicCmd);
            }
        }

        syncCommands();
    }

    private CommandMap getCommandMap() {
        try {
            Field field = Bukkit.getServer().getClass().getDeclaredField("commandMap");
            field.setAccessible(true);
            return (CommandMap) field.get(Bukkit.getServer());
        } catch (ReflectiveOperationException e) {
            getLogger().warning("Failed to access CommandMap: " + e.getMessage());
            return null;
        }
    }

    private void syncCommands() {
        try {
            Bukkit.getServer().getClass().getMethod("syncCommands").invoke(Bukkit.getServer());
        } catch (ReflectiveOperationException ignored) {
        }
    }

    public String getMsg(String key) {
        return getConfig().getString("messages." + key, "");
    }

    private final class DynamicZoneCommand extends Command {

        private DynamicZoneCommand(String name) {
            super(name);
            setDescription("LemonCommand dynamic command: /" + name);
            setUsage("/" + name);
            if (name.startsWith("set")) {
                setPermission("lemoncommand.admin");
            } else {
                ZoneManager.ZoneConfigEntry entry = zoneManager.findByWarpCommand(name);
                setPermission(entry != null ? entry.permission() : "lemoncommand.use");
            }
        }

        @Override
        public boolean execute(CommandSender sender, String commandLabel, String[] args) {
            return commandHandler.onCommand(sender, this, commandLabel, args);
        }

        @Override
        public List<String> tabComplete(CommandSender sender, String alias, String[] args) {
            return commandHandler.onTabComplete(sender, this, alias, args);
        }
    }
}
