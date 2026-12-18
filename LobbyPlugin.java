package com.sunucu.lobi;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

public final class LobbyPlugin extends JavaPlugin implements CommandExecutor {

    public static final MiniMessage MM = MiniMessage.miniMessage();

    private NamespacedKey selectorKey;
    private GameMenu menu;
    private LobbyScoreboard scoreboard;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        selectorKey = new NamespacedKey(this, "selector");
        menu = new GameMenu(this);
        scoreboard = new LobbyScoreboard(this);

        getServer().getPluginManager().registerEvents(new LobbyListener(this), this);
        getServer().getPluginManager().registerEvents(menu, this);

        for (String name : List.of("lobi", "oyunlar", "setlobi", "lobireload")) {
            if (getCommand(name) != null) {
                getCommand(name).setExecutor(this);
            }
        }

        scoreboard.start();

        // Lobi dunyasinda hep gunduz ve acik hava
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            World w = Bukkit.getWorld(getConfig().getString("lobby-world", "world"));
            if (w == null) return;
            if (getConfig().getBoolean("lobby.always-day", true)) {
                w.setTime(6000L);
                if (w.hasStorm()) w.setStorm(false);
            }
        }, 100L, 100L);
    }

    @Override
    public void onDisable() {
        if (scoreboard != null) scoreboard.stop();
    }

    // ------------------------------------------------------------------
    // Komutlar
    // ------------------------------------------------------------------
    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        String name = cmd.getName().toLowerCase();

        if (name.equals("lobireload")) {
            reloadConfig();
            scoreboard.reset();
            sender.sendMessage(msg("reloaded"));
            return true;
        }

        if (!(sender instanceof Player p)) {
            sender.sendMessage(msg("only-player"));
            return true;
        }

        switch (name) {
            case "lobi" -> {
                teleportToLobby(p);
                p.sendMessage(msg("teleported"));
            }
            case "oyunlar" -> menu.open(p);
            case "setlobi" -> {
                getConfig().set("spawn", p.getLocation());
                saveConfig();
                p.sendMessage(msg("lobby-set"));
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------
    // Yardimci metodlar
    // ------------------------------------------------------------------
    public boolean isLobbyWorld(World world) {
        return world != null && world.getName().equals(getConfig().getString("lobby-world", "world"));
    }

    public Location getLobbySpawn() {
        Location loc = getConfig().getLocation("spawn");
        if (loc != null && loc.getWorld() != null) {
            return loc;
        }
        World w = Bukkit.getWorld(getConfig().getString("lobby-world", "world"));
        if (w == null) {
            w = Bukkit.getWorlds().get(0);
        }
        return w.getSpawnLocation().add(0.5, 0, 0.5);
    }

    public void teleportToLobby(Player p) {
        p.teleport(getLobbySpawn());
        if (getConfig().getBoolean("lobby.adventure-mode", true) && !p.hasPermission("lobi.admin")) {
            p.setGameMode(org.bukkit.GameMode.ADVENTURE);
        }
        giveSelector(p);
    }

    public GameMenu getMenu() {
        return menu;
    }

    /** Mesaj: config'deki messages.<key>, basinda prefix ile. */
    public Component msg(String key, TagResolver... resolvers) {
        String prefix = getConfig().getString("messages.prefix", "");
        String text = getConfig().getString("messages." + key, key);
        return MM.deserialize(prefix + text, resolvers);
    }

    // ------------------------------------------------------------------
    // Oyun secici pusula
    // ------------------------------------------------------------------
    public void giveSelector(Player p) {
        if (!getConfig().getBoolean("selector.enabled", true)) return;

        ItemStack item = new ItemStack(Material.COMPASS);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(MM.deserialize(getConfig().getString("selector.name", "<gold>Oyun Secici"))
                .decoration(TextDecoration.ITALIC, false));
        meta.lore(getConfig().getStringList("selector.lore").stream()
                .map(s -> MM.deserialize(s).decoration(TextDecoration.ITALIC, false))
                .toList());
        meta.getPersistentDataContainer().set(selectorKey, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);

        int slot = Math.max(0, Math.min(8, getConfig().getInt("selector.slot", 4)));
        p.getInventory().setItem(slot, item);
    }

    public boolean isSelector(ItemStack item) {
        if (item == null || item.getType() != Material.COMPASS || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(selectorKey, PersistentDataType.BYTE);
    }
}
