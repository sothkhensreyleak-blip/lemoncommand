package com.lemon.command;

import org.bukkit.Bukkit;
import org.bukkit.Material;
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
import java.util.LinkedHashMap;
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

        Map<Integer, List<ZoneManager.ZoneConfigEntry>> byRow = new LinkedHashMap<>();
        for (ZoneManager.ZoneConfigEntry entry : zoneManager.getAllEntries()) {
            if (entry.row() >= 1 && entry.row() <= rows) {
                byRow.computeIfAbsent(entry.row(), k -> new ArrayList<>()).add(entry);
            }
        }

        Set<Integer> occupiedSlots = new HashSet<>();

        for (Map.Entry<Integer, List<ZoneManager.ZoneConfigEntry>> rowEntry : byRow.entrySet()) {
            int rowIndex = rowEntry.getKey() - 1;
            int rowStart = rowIndex * 9;
            List<ZoneManager.ZoneConfigEntry> rowItems = rowEntry.getValue();

            int count = Math.min(9, rowItems.size());
            int startOffset = (9 - count) / 2;

            for (int i = 0; i < count; i++) {
                ZoneManager.ZoneConfigEntry entry = rowItems.get(i);
                int targetSlot = rowStart + startOffset + i;
                if (entry.slot() != null && entry.slot() >= 0 && entry.slot() < 9) {
                    int explicitSlot = rowStart + entry.slot();
                    if (!occupiedSlots.contains(explicitSlot)) {
                        targetSlot = explicitSlot;
                    }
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
                    lore.add(TextFormatter.colorize("&7ᴄʟɪᴄᴋ ᴛᴏ ᴛᴇʟᴇᴘᴏʀᴛ"));
                    lore.add(TextFormatter.colorize("&8/" + TextFormatter.toSmallCaps(entry.warpCommand())));
                }

                inv.setItem(targetSlot, createButton(entry.material(), displayName, lore));
                slotActions.put(targetSlot, "warp:" + entry.key());
            }
        }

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
        if (action == null) {
            return;
        }

        player.closeInventory();

        if (action.startsWith("warp:")) {
            String key = action.substring("warp:".length());
            ZoneManager.ZoneConfigEntry entry = zoneManager.findByKey(key);
            if (entry != null) {
                countdownService.startTeleportCountdown(player, entry);
            }
        }
    }
}
