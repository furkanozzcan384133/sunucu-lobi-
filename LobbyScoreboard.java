package com.sunucu.lobi;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Lobi dunyasinda oyunculara gosterilen yan panel. Takimlar kullanildigi icin titremez. */
public final class LobbyScoreboard {

    private final LobbyPlugin plugin;
    private final Map<UUID, Scoreboard> boards = new HashMap<>();
    private BukkitTask task;

    public LobbyScoreboard(LobbyPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 40L);
    }

    public void stop() {
        if (task != null) task.cancel();
        reset();
    }

    /** Tum panelleri kaldirir; bir sonraki tick'te yeniden olusturulur (reload icin). */
    public void reset() {
        for (UUID id : List.copyOf(boards.keySet())) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) remove(p);
        }
        boards.clear();
    }

    public void remove(Player p) {
        if (boards.remove(p.getUniqueId()) != null) {
            p.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
        }
    }

    private void tick() {
        boolean enabled = plugin.getConfig().getBoolean("scoreboard.enabled", true);
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (enabled && plugin.isLobbyWorld(p.getWorld())) {
                update(p);
            } else {
                remove(p);
            }
        }
    }

    private void update(Player p) {
        List<String> lines = plugin.getConfig().getStringList("scoreboard.lines");
        if (lines.size() > 15) lines = lines.subList(0, 15);

        Scoreboard board = boards.get(p.getUniqueId());
        if (board == null) {
            board = create(lines.size());
            boards.put(p.getUniqueId(), board);
        }
        if (p.getScoreboard() != board) {
            p.setScoreboard(board);
        }

        TagResolver resolver = TagResolver.resolver(
                Placeholder.unparsed("player", p.getName()),
                Placeholder.unparsed("online", String.valueOf(Bukkit.getOnlinePlayers().size())),
                Placeholder.unparsed("max", String.valueOf(Bukkit.getMaxPlayers())));

        Objective obj = board.getObjective("lobi");
        if (obj != null) {
            obj.displayName(LobbyPlugin.MM.deserialize(
                    plugin.getConfig().getString("scoreboard.title", "Sunucu"), resolver));
        }

        for (int i = 0; i < lines.size(); i++) {
            Team team = board.getTeam("l" + i);
            if (team != null) {
                team.prefix(LobbyPlugin.MM.deserialize(lines.get(i), resolver));
            }
        }
    }

    private Scoreboard create(int lineCount) {
        Scoreboard board = Bukkit.getScoreboardManager().getNewScoreboard();
        Objective obj = board.registerNewObjective("lobi", Criteria.DUMMY,
                LobbyPlugin.MM.deserialize("Sunucu"));
        obj.setDisplaySlot(DisplaySlot.SIDEBAR);

        for (int i = 0; i < lineCount; i++) {
            // Her satir icin benzersiz, gorunmez bir giris (renk kodu ciftleri)
            String entry = "\u00a7" + Integer.toHexString(i) + "\u00a7r";
            Team team = board.registerNewTeam("l" + i);
            team.addEntry(entry);
            obj.getScore(entry).setScore(lineCount - i);
        }
        return board;
    }
}
