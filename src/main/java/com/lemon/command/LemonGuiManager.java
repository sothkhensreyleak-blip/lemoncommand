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
import java.util.List;
import java.util.Map;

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

        // Build all buttons: all configured zone commands + standalone Reload button
        List<WideButtonSpec> buttons = new ArrayList<>();
        for (ZoneManager.ZoneConfigEntry entry : zoneManager.getAllEntries()) {
            buttons.add(new WideButtonSpec(
                    entry.display(),
                    entry.material(),
                    entry.startColor(),
                    entry.endColor(),
                    "warp:" + entry.key()
            ));
        }
        buttons.add(new WideButtonSpec(
                "RELOAD",
                Material.REDSTONE_TORCH,
                "#FFAA55",
                "#FF5500",
                "cmd:reload"
        ));

        // 3 equal wide horizontal buttons per row (each button spans 3 slots in a 9-slot row: 0..2, 3..5, 6..8)
        int buttonsPerRow = 3;
        int totalRows = Math.max(1, (int) Math.ceil((double) buttons.size() / buttonsPerRow));
        int invSize = Math.min(54, Math.max(9, totalRows * 9));
        Inventory inv = Bukkit.createInventory(null, invSize, title);

        int idx = 0;
        for (int row = 0; row < totalRows && row < 6; row++) {
            int rowStart = row * 9;
            for (int col = 0; col < buttonsPerRow; col++) {
                if (idx >= buttons.size()) {
                    break;
                }
                WideButtonSpec spec = buttons.get(idx++);
                int startSlot = rowStart + (col * 3);
                String display = "&l" + TextFormatter.gradient(spec.label(), spec.startHex(), spec.endHex(), true);
                ItemStack wideButtonItem = createButton(
                        spec.material(),
                        display,
                        List.of(
                                TextFormatter.colorize("&7ᴄʟɪᴄᴋ ᴛᴏ ꜱᴇʟᴇᴄᴛ " + TextFormatter.toSmallCaps(spec.label())),
                                TextFormatter.colorize("&8/ " + TextFormatter.toSmallCaps(spec.label()))
                        )
                );
                // Span 3 consecutive slots horizontally to create equal wide buttons across the row
                for (int s = startSlot; s < startSlot + 3; s++) {
                    inv.setItem(s, wideButtonItem);
                    slotActions.put(s, spec.action());
                }
            }
        }

        player.openInventory(inv);
    }

    private ItemStack createButton(Material material, String coloredName, List<String> lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(TextFormatter.colorize(coloredName));
            meta.setLore(lore);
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

    private record WideButtonSpec(String label, Material material, String startHex, String endHex, String action) {
    }
}
