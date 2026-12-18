package com.lemon.command;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TeleportCountdownService {

    private final LemonCommandPlugin plugin;
    private final ZoneManager zoneManager;
    private final Map<UUID, BukkitRunnable> activeTasks = new HashMap<>();

    public TeleportCountdownService(LemonCommandPlugin plugin, ZoneManager zoneManager) {
        this.plugin = plugin;
        this.zoneManager = zoneManager;
    }

    public void startTeleportCountdown(Player player, ZoneManager.ZoneConfigEntry entry) {
        if (!player.hasPermission(entry.permission()) && !player.hasPermission("lemoncommand.admin")) {
            player.sendMessage(TextFormatter.colorize(
                    plugin.getMsg("prefix") + plugin.getMsg("no-permission")
            ));
            return;
        }

        Location dest = zoneManager.getZone(entry.key());
        String displaySmallCaps = TextFormatter.toSmallCaps(entry.display());

        if (dest == null) {
            player.sendMessage(TextFormatter.colorize(
                    plugin.getMsg("prefix") + plugin.getMsg("zone-not-set").replace("{zone}", displaySmallCaps)
            ));
            return;
        }

        BukkitRunnable previous = activeTasks.remove(player.getUniqueId());
        if (previous != null) {
            previous.cancel();
        }

        int totalSeconds = Math.max(1, plugin.getConfig().getInt("teleport-countdown.seconds", 3));
        String titleTemplate = plugin.getConfig().getString(
                "teleport-countdown.title",
                "&l{gradient_start:#FFE066:#FF5555:ᴡᴀʀᴘɪɴɢ ɪɴ {seconds}ꜱ}"
        );
        String subtitleTemplate = plugin.getConfig().getString(
                "teleport-countdown.subtitle",
                "&l{gradient_start:#55FFFF:#FF88FF:{zone}}"
        );
        String zoneSub = entry.subtitle() != null && !entry.subtitle().isBlank()
                ? TextFormatter.toSmallCaps(entry.subtitle())
                : TextFormatter.toSmallCaps("ɢᴏ ᴛᴏ " + entry.display());

        player.sendMessage(TextFormatter.colorize(
                plugin.getMsg("prefix") + plugin.getMsg("countdown-started")
                        .replace("{seconds}", String.valueOf(totalSeconds))
                        .replace("{zone}", displaySmallCaps)
        ));

        BukkitRunnable task = new BukkitRunnable() {
            int remaining = totalSeconds;

            @Override
            public void run() {
                if (!player.isOnline()) {
                    activeTasks.remove(player.getUniqueId());
                    cancel();
                    return;
                }

                if (remaining > 0) {
                    String titleText = TextFormatter.colorize(
                            titleTemplate
                                    .replace("{seconds}", String.valueOf(remaining))
                                    .replace("{zone}", zoneSub)
                    );
                    String subText = TextFormatter.colorize(
                            subtitleTemplate
                                    .replace("{seconds}", String.valueOf(remaining))
                                    .replace("{zone}", zoneSub)
                    );
                    player.sendTitle(titleText, subText, 0, 25, 5);
                    remaining--;
                } else {
                    Location currentDest = zoneManager.getZone(entry.key());
                    if (currentDest != null) {
                        player.teleport(currentDest);
                        player.sendMessage(TextFormatter.colorize(
                                plugin.getMsg("prefix") + plugin.getMsg("teleported")
                                        .replace("{zone}", displaySmallCaps)
                        ));
                    }
                    activeTasks.remove(player.getUniqueId());
                    cancel();
                }
            }
        };

        activeTasks.put(player.getUniqueId(), task);
        task.runTaskTimer(plugin, 0L, 20L);
    }
}
