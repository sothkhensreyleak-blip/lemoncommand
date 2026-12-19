package com.lemon.command;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ZoneManager {

    public record ZoneConfigEntry(
            String key,
            String display,
            String customName,
            List<String> customLore,
            String warpCommand,
            String setCommand,
            String permission,
            Material material,
            int row,
            Integer slot,
            String startColor,
            String endColor,
            String subtitle
    ) {
    }

    private final LemonCommandPlugin plugin;
    private final Map<String, ZoneConfigEntry> entriesByKey = new LinkedHashMap<>();
    private final Map<String, ZoneConfigEntry> entriesByWarpCmd = new LinkedHashMap<>();
    private final Map<String, ZoneConfigEntry> entriesBySetCmd = new LinkedHashMap<>();

    public ZoneManager(LemonCommandPlugin plugin) {
        this.plugin = plugin;
        reloadEntries();
    }

    public void reloadEntries() {
        entriesByKey.clear();
        entriesByWarpCmd.clear();
        entriesBySetCmd.clear();

        ConfigurationSection section = plugin.getConfig().getConfigurationSection("commands");
        if (section == null) {
            return;
        }

        for (String rawKey : section.getKeys(false)) {
            String key = normalize(rawKey);
            ConfigurationSection cmdSec = section.getConfigurationSection(rawKey);
            if (cmdSec == null) {
                continue;
            }
            String display = cmdSec.getString("display", rawKey.toUpperCase(Locale.ROOT));
            String customName = cmdSec.getString("name");
            List<String> customLore = cmdSec.getStringList("lore");
            String warpCmd = normalize(cmdSec.getString("warp-command", key));
            String setCmd = normalize(cmdSec.getString("set-command", "set" + key));
            String permission = cmdSec.getString("permission", "lemoncommand.use");
            String matName = cmdSec.getString("material", "PAPER").toUpperCase(Locale.ROOT);
            Material material = Material.matchMaterial(matName);
            if (material == null) {
                material = Material.PAPER;
            }
            int row = Math.max(1, Math.min(6, cmdSec.getInt("row", 1)));
            Integer slot = cmdSec.contains("slot") ? cmdSec.getInt("slot") : null;
            String startColor = cmdSec.getString("start-color", "#FFD700");
            String endColor = cmdSec.getString("end-color", "#FF6600");
            String subtitle = cmdSec.getString("subtitle", "ɢᴏ ᴛᴏ " + TextFormatter.toSmallCaps(display));

            ZoneConfigEntry entry = new ZoneConfigEntry(
                    key, display, customName, customLore, warpCmd, setCmd, permission, material, row, slot, startColor, endColor, subtitle
            );
            entriesByKey.put(key, entry);
            entriesByWarpCmd.put(warpCmd, entry);
            entriesBySetCmd.put(setCmd, entry);
        }
    }

    public static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.toLowerCase(Locale.ROOT).replaceAll("[\\s_-]+", "");
    }

    public List<ZoneConfigEntry> getAllEntries() {
        return new ArrayList<>(entriesByKey.values());
    }

    public ZoneConfigEntry findByKey(String key) {
        return entriesByKey.get(normalize(key));
    }

    public ZoneConfigEntry findByWarpCommand(String cmdName) {
        return entriesByWarpCmd.get(normalize(cmdName));
    }

    public ZoneConfigEntry findBySetCommand(String cmdName) {
        return entriesBySetCmd.get(normalize(cmdName));
    }

    public void setZone(String key, Location loc) {
        String norm = normalize(key);
        String path = "zones." + norm;
        plugin.getConfig().set(path + ".world", loc.getWorld().getName());
        plugin.getConfig().set(path + ".x", loc.getX());
        plugin.getConfig().set(path + ".y", loc.getY());
        plugin.getConfig().set(path + ".z", loc.getZ());
        plugin.getConfig().set(path + ".yaw", loc.getYaw());
        plugin.getConfig().set(path + ".pitch", loc.getPitch());
        plugin.saveConfig();
    }

    public Location getZone(String key) {
        String norm = normalize(key);
        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("zones." + norm);
        if (sec == null) {
            return null;
        }
        String worldName = sec.getString("world");
        if (worldName == null) {
            return null;
        }
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            return null;
        }
        return new Location(
                world,
                sec.getDouble("x"),
                sec.getDouble("y"),
                sec.getDouble("z"),
                (float) sec.getDouble("yaw", 0.0),
                (float) sec.getDouble("pitch", 0.0)
        );
    }
}
