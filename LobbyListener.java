package com.sunucu.lobi;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.LeavesDecayEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.weather.WeatherChangeEvent;
import org.bukkit.inventory.EquipmentSlot;

/** Lobi korumasi, giris/cikis ve oyun secici pusula olaylari. */
public final class LobbyListener implements Listener {

    private final LobbyPlugin plugin;

    public LobbyListener(LobbyPlugin plugin) {
        this.plugin = plugin;
    }

    private boolean inLobby(World w) {
        return plugin.isLobbyWorld(w);
    }

    /** Sadece "lobi.admin" yetkisi olan ve yaratici moddaki oyuncu lobide yapi kurabilir. */
    private boolean canBuild(Player p) {
        return p.hasPermission("lobi.admin") && p.getGameMode() == GameMode.CREATIVE;
    }

    // ---------------------------------------------------------------- giris / cikis
    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();

        String join = plugin.getConfig().getString("join-message", "");
        e.joinMessage(join == null || join.isBlank()
                ? null
                : LobbyPlugin.MM.deserialize(join, Placeholder.unparsed("player", p.getName())));

        if (plugin.getConfig().getBoolean("teleport-on-join", true)) {
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (!p.isOnline()) return;
                if (plugin.getConfig().getBoolean("clear-inventory-on-join", false)) {
                    p.getInventory().clear();
                }
                plugin.teleportToLobby(p);
            });
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();

        String quit = plugin.getConfig().getString("quit-message", "");
        e.quitMessage(quit == null || quit.isBlank()
                ? null
                : LobbyPlugin.MM.deserialize(quit, Placeholder.unparsed("player", p.getName())));
    }

    /** Lobiden baska bir dunyaya (Skyblock, Bedwars arenasi) gecince ADVENTURE modundan cikar. */
    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent e) {
        Player p = e.getPlayer();
        if (!plugin.getConfig().getBoolean("lobby.adventure-mode", true)) return;
        if (p.hasPermission("lobi.admin")) return;

        if (inLobby(e.getFrom()) && !inLobby(p.getWorld()) && p.getGameMode() == GameMode.ADVENTURE) {
            p.setGameMode(GameMode.SURVIVAL);
        }
    }

    // ---------------------------------------------------------------- oyun secici
    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        Player p = e.getPlayer();

        // Tarla ezme, basinc plakasi vb.
        if (e.getAction() == Action.PHYSICAL) {
            if (inLobby(p.getWorld()) && !canBuild(p)) {
                e.setCancelled(true);
            }
            return;
        }

        if (e.getHand() != EquipmentSlot.HAND) return;
        if (!e.getAction().isRightClick()) return;

        if (plugin.isSelector(e.getItem())) {
            e.setCancelled(true);
            plugin.getMenu().open(p);
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;

        boolean touchesSelector = plugin.isSelector(e.getCurrentItem())
                || plugin.isSelector(e.getCursor())
                || (e.getClick() == ClickType.NUMBER_KEY
                    && e.getHotbarButton() >= 0
                    && plugin.isSelector(p.getInventory().getItem(e.getHotbarButton())));

        if (touchesSelector) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent e) {
        Player p = e.getPlayer();
        if (plugin.isSelector(e.getItemDrop().getItemStack())
                || (inLobby(p.getWorld()) && !canBuild(p))) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onSwapHands(PlayerSwapHandItemsEvent e) {
        if (plugin.isSelector(e.getMainHandItem()) || plugin.isSelector(e.getOffHandItem())) {
            e.setCancelled(true);
        }
    }

    // ---------------------------------------------------------------- lobi korumasi
    @EventHandler
    public void onBreak(BlockBreakEvent e) {
        if (inLobby(e.getBlock().getWorld()) && !canBuild(e.getPlayer())) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent e) {
        if (inLobby(e.getBlock().getWorld()) && !canBuild(e.getPlayer())) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onDamage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player p) || !inLobby(p.getWorld())) return;

        // Boslukta dusen oyuncuyu lobiye geri isinla
        if (e.getCause() == EntityDamageEvent.DamageCause.VOID) {
            e.setCancelled(true);
            p.setFallDistance(0f);
            p.teleport(plugin.getLobbySpawn());
            return;
        }

        if (plugin.getConfig().getBoolean("lobby.no-damage", true)) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onHunger(FoodLevelChangeEvent e) {
        if (!(e.getEntity() instanceof Player p) || !inLobby(p.getWorld())) return;

        if (plugin.getConfig().getBoolean("lobby.no-hunger", true)) {
            e.setCancelled(true);
            p.setFoodLevel(20);
        }
    }

    @EventHandler
    public void onMobSpawn(CreatureSpawnEvent e) {
        if (!inLobby(e.getLocation().getWorld())) return;

        switch (e.getSpawnReason()) {
            case NATURAL, CHUNK_GEN, SPAWNER, REINFORCEMENTS, JOCKEY, PATROL -> e.setCancelled(true);
            default -> { }
        }
    }

    @EventHandler
    public void onLeavesDecay(LeavesDecayEvent e) {
        if (inLobby(e.getBlock().getWorld())) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onWeather(WeatherChangeEvent e) {
        if (e.toWeatherState() && inLobby(e.getWorld())
                && plugin.getConfig().getBoolean("lobby.always-day", true)) {
            e.setCancelled(true);
        }
    }
}
