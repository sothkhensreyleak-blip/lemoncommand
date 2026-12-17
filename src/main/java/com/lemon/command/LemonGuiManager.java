package com.lemon.command;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class LemonGuiManager implements Listener {

    private final LemonCommandPlugin plugin;
    private final ZoneManager zoneManager;
    private final TeleportCountdownService countdownService;
    private final Map<Integer, String> slotActions = new HashMap<>();

    public LemonGuiManager(LemonCommandPlugin plugin, ZoneManager zoneManager, TeleportCountdownService countdownService) {
        this.plugin = plugin;
        this.zoneManager = zoneManager;
        this.countdownService = countdownService;
    }

    public void openGui(Player player) {
        slotActions.clear();

        String title = TextFormatter.colorize(
                plugin.getConfig().getString("gui.title", "&#FFD700&lʟᴇᴍᴏɴ ᴄᴏᴍᴍᴀɴᴅ")
        );

        int rows = Math.min(6, Math.max(1, plugin.getConfig().getInt("gui.rows", 3)));
        int invSize = rows * 9;
        Inventory inv = Bukkit.createInventory(null, invSize, title);

        Set<Integer> occupiedSlots = new HashSet<>();

        // Place single-item buttons for configured commands
        int autoSlot = 0;
        for (ZoneManager.ZoneConfigEntry entry : zoneManager.getAllEntries()) {
            int targetSlot = resolveSlot(entry.row(), entry.slot(), invSize, occupiedSlots, autoSlot++);
            if (targetSlot < 0 || targetSlot >= invSize) {
                continue;
            }
            occupiedSlots.add(targetSlot);

            String displayName = (entry.customName() != null && !entry.customName().isBlank())
                    ? TextFormatter.colorize(entry.customName())
                    : TextFormatter.colorize("&l" + TextFormatter.gradient(entry.display(), entry.startColor(), entry.endColor(), true));

            List<String> lore = new ArrayList<>();
            if (entry.customLore() != null && !entry.customLore().isEmpty()) {
                for (String line : entry.customLore()) {
                    lore.add(TextFormatter.colorize(line));
                }
            } else {
                lore.add(TextFormatter.colorize("&7ᴄʟɪᴄᴋ ᴛᴏ ᴛᴇʟᴇᴘᴏʀᴛ ᴛᴏ " + TextFormatter.toSmallCaps(entry.display())));
                lore.add(TextFormatter.colorize("&8/" + TextFormatter.toSmallCaps(entry.warpCommand())));
            }

            inv.setItem(targetSlot, createButton(entry.material(), displayName, lore));
            slotActions.put(targetSlot, "warp:" + entry.key());
        }

        // Optional single Reload item
        ConfigurationSection reloadSec = plugin.getConfig().getConfigurationSection("reload-button");
        boolean reloadEnabled = reloadSec == null || reloadSec.getBoolean("enabled", true);
        if (reloadEnabled) {
            String matName = reloadSec != null ? reloadSec.getString("material", "REDSTONE_TORCH") : "REDSTONE_TORCH";
            Material reloadMat = Material.matchMaterial(matName.toUpperCase(Locale.ROOT));
            if (reloadMat == null) {
                reloadMat = Material.REDSTONE_TORCH;
            }
            Integer rRow = (reloadSec != null && reloadSec.contains("row")) ? reloadSec.getInt("row") : null;
            Integer rSlot = (reloadSec != null && reloadSec.contains("slot")) ? reloadSec.getInt("slot") : null;

            int targetSlot = resolveSlot(rRow, rSlot, invSize, occupiedSlots, autoSlot);
            if (targetSlot >= 0 && targetSlot < invSize) {
                occupiedSlots.add(targetSlot);

                String rName = (reloadSec != null && reloadSec.isSet("name"))
                        ? TextFormatter.colorize(reloadSec.getString("name"))
                        : TextFormatter.colorize("&l" + TextFormatter.gradient("RELOAD", "#FFAA55", "#FF5500", true));

                List<String> rLore = new ArrayList<>();
                if (reloadSec != null && reloadSec.isList("lore")) {
                    for (String line : reloadSec.getStringList("lore")) {
                        rLore.add(TextFormatter.colorize(line));
                    }
                } else {
                    rLore.add(TextFormatter.colorize("&7ᴄʟɪᴄᴋ ᴛᴏ ʀᴇʟᴏᴀᴅ ᴄᴏɴꜰɪɢ"));
                    rLore.add(TextFormatter.colorize("&8/ʀᴇʟᴏᴀᴅ"));
                }

                inv.setItem(targetSlot, createButton(reloadMat, rName, rLore));
                slotActions.put(targetSlot, "cmd:reload");
            }
        }

        // Optional filler
        boolean fillerEnabled = plugin.getConfig().getBoolean("gui.filler.enabled", false);
        if (fillerEnabled) {
            String fillerMatName = plugin.getConfig().getString("gui.filler.material", "GRAY_STAINED_GLASS_PANE");
            Material fillerMat = Material.matchMaterial(fillerMatName.toUpperCase(Locale.ROOT));
            if (fillerMat != null && fillerMat != Material.AIR) {
                String fillerName = TextFormatter.colorize(plugin.getConfig().getString("gui.filler.name", "&8 "));
                ItemStack fillerItem = createButton(fillerMat, fillerName, List.of());
                for (int i = 0; i < invSize; i++) {
                    if (!occupiedSlots.contains(i)) {
                        inv.setItem(i, fillerItem);
                    }
                }
            }
        }

        player.openInventory(inv);
    }

    private int resolveSlot(Integer row, Integer slot, int invSize, Set<Integer> occupied, int fallbackIndex) {
        if (row != null && slot != null) {
            int r = Math.max(1, row) - 1;
            int c = Math.max(0, Math.min(8, slot));
            int index = (r * 9) + c;
            if (index >= 0 && index < invSize && !occupied.contains(index)) {
                return index;
            }
        } else if (slot != null) {
            int c = Math.max(0, Math.min(invSize - 1, slot));
            if (!occupied.contains(c)) {
                return c;
            }
        }

        int candidate = Math.max(0, fallbackIndex);
        while (candidate < invSize && occupied.contains(candidate)) {
            candidate++;
        }
        return candidate < invSize ? candidate : -1;
    }

    private ItemStack createButton(Material material, String coloredName, List<String> lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(coloredName);
            if (lore != null && !lore.isEmpty()) {
                meta.setLore(lore);
            }
            stack.setItemMeta(meta);
        }
        return stack;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        String expectedTitle = TextFormatter.colorize(
                plugin.getConfig().getString("gui.title", "&#FFD700&lʟᴇᴍᴏɴ ᴄᴏᴍᴍᴀɴᴅ")
        );
        if (!event.getView().getTitle().equals(expectedTitle)) {
            return;
        }

        event.setCancelled(true);
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) {
            return;
        }

        String action = slotActions.get(event.getRawSlot());
        if (action == null || action.equals("none")) {
            return;
        }

        player.closeInventory();

        if (action.startsWith("warp:")) {
            String key = action.substring("warp:".length());
            ZoneManager.ZoneConfigEntry entry = zoneManager.findByKey(key);
            if (entry != null) {
                countdownService.startTeleportCountdown(player, entry);
            }
        } else if (action.equals("cmd:reload")) {
            if (!player.hasPermission("lemoncommand.admin")) {
                player.sendMessage(TextFormatter.colorize(plugin.getMsg("prefix") + plugin.getMsg("no-permission")));
                return;
            }
            plugin.reloadAll();
            player.sendMessage(TextFormatter.colorize(plugin.getMsg("prefix") + plugin.getMsg("reloaded")));
        }
    }
}
