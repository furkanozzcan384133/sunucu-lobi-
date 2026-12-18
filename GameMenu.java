package com.sunucu.lobi;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/** config.yml'deki "menu" bolumunden olusan oyun secme menusu. */
public final class GameMenu implements Listener {

    /** Menuyu tanimak icin kullanilan isaretci. */
    private static final class Holder implements InventoryHolder {
        private Inventory inventory;

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    private final LobbyPlugin plugin;

    public GameMenu(LobbyPlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player p) {
        ConfigurationSection cfg = plugin.getConfig().getConfigurationSection("menu");
        if (cfg == null) return;

        int rows = Math.max(1, Math.min(6, cfg.getInt("rows", 3)));
        Holder holder = new Holder();
        Inventory inv = Bukkit.createInventory(holder, rows * 9,
                LobbyPlugin.MM.deserialize(cfg.getString("title", "Oyun Secici")));
        holder.inventory = inv;

        Material filler = Material.matchMaterial(cfg.getString("filler", "GRAY_STAINED_GLASS_PANE"));
        if (filler != null && !filler.isAir()) {
            ItemStack f = makeItem(filler, " ", List.of());
            for (int i = 0; i < inv.getSize(); i++) {
                inv.setItem(i, f);
            }
        }

        ConfigurationSection games = cfg.getConfigurationSection("games");
        if (games != null) {
            for (String key : games.getKeys(false)) {
                ConfigurationSection g = games.getConfigurationSection(key);
                if (g == null) continue;
                int slot = g.getInt("slot", -1);
                if (slot < 0 || slot >= inv.getSize()) continue;

                Material mat = Material.matchMaterial(g.getString("material", "STONE"));
                if (mat == null || mat.isAir()) mat = Material.STONE;

                inv.setItem(slot, makeItem(mat, g.getString("name", key), g.getStringList("lore")));
            }
        }

        p.openInventory(inv);
    }

    private ItemStack makeItem(Material mat, String name, List<String> lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(LobbyPlugin.MM.deserialize(name).decoration(TextDecoration.ITALIC, false));
        if (!lore.isEmpty()) {
            List<Component> lines = new ArrayList<>();
            for (String l : lore) {
                lines.add(LobbyPlugin.MM.deserialize(l).decoration(TextDecoration.ITALIC, false));
            }
            meta.lore(lines);
        }
        item.setItemMeta(meta);
        return item;
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof Holder)) return;
        e.setCancelled(true);

        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() != e.getInventory()) return;

        ConfigurationSection games = plugin.getConfig().getConfigurationSection("menu.games");
        if (games == null) return;

        for (String key : games.getKeys(false)) {
            ConfigurationSection g = games.getConfigurationSection(key);
            if (g == null || g.getInt("slot", -1) != e.getSlot()) continue;

            String command = g.getString("command", "");
            p.closeInventory();

            if (command == null || command.isBlank()) {
                p.sendMessage(plugin.msg("no-command"));
                return;
            }
            final String cmd = command.startsWith("/") ? command.substring(1) : command;
            Bukkit.getScheduler().runTask(plugin, () -> p.performCommand(cmd));
            return;
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getInventory().getHolder() instanceof Holder) {
            e.setCancelled(true);
        }
    }
}
