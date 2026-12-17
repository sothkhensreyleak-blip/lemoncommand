package com.lemon.command;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.LinkedHashSet;
import java.util.Set;

public class LemonCommandPlugin extends JavaPlugin {

    private ZoneManager zoneManager;
    private TeleportCountdownService countdownService;
    private LemonGuiManager guiManager;
    private LemonCommandHandler commandHandler;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.zoneManager = new ZoneManager(this);
        this.countdownService = new TeleportCountdownService(this, this.zoneManager);
        this.guiManager = new LemonGuiManager(this, this.zoneManager, this.countdownService);
        this.commandHandler = new LemonCommandHandler(this, this.zoneManager, this.guiManager, this.countdownService);

        getServer().getPluginManager().registerEvents(this.guiManager, this);
        bindCommands();

        getLogger().info("LemonCommand enabled (Java 25)!");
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
        names.add("lemoncommand");
        names.add("rgb");
        names.add("smallcaps");

        for (ZoneManager.ZoneConfigEntry entry : zoneManager.getAllEntries()) {
            names.add(entry.warpCommand());
            names.add(entry.setCommand());
        }

        for (String name : names) {
            PluginCommand cmd = getCommand(name);
            if (cmd != null) {
                cmd.setExecutor(commandHandler);
                cmd.setTabCompleter(commandHandler);
            }
        }
    }

    public String getMsg(String key) {
        return getConfig().getString("messages." + key, "");
    }
}
