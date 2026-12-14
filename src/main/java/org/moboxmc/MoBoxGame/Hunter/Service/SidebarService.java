package org.moboxmc.MoBoxGame.Hunter.Service;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;
import org.moboxmc.MoBoxGame.Hunter.Game.HunterState;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Hunter 独立玩家侧边栏，不与通用 Sidebar 复用。
 */
public final class SidebarService {
    private final MessageService messages;
    private final Map<UUID,SidebarData> boards = new ConcurrentHashMap<UUID,SidebarData>();

    public SidebarService(MessageService messages) {
        this.messages = messages;
    }

    public void update(Player player,HunterState state,int online,int max,int hunters,int runners,
                       int timer,int aliveRunners,String matchId) {
        if (player == null || !player.isOnline()) {
            return;
        }
        ScoreboardManager manager = Bukkit.getScoreboardManager();
        if (manager == null) {
            return;
        }
        SidebarData data = boards.get(player.getUniqueId());
        if (data == null) {
            Scoreboard board = manager.getNewScoreboard();
            Objective objective = board.registerNewObjective("hunter","dummy",messages.get("sidebar.title"));
            objective.setDisplaySlot(DisplaySlot.SIDEBAR);
            data = new SidebarData(board,objective);
            boards.put(player.getUniqueId(),data);
            player.setScoreboard(board);
        }
        List<String> lines = buildLines(state,online,max,hunters,runners,timer,aliveRunners,matchId);
        apply(data,lines);
    }

    public void remove(Player player) {
        if (player == null) {
            return;
        }
        SidebarData data = boards.remove(player.getUniqueId());
        if (data != null) {
            data.objective.unregister();
        }
        ScoreboardManager manager = Bukkit.getScoreboardManager();
        if (manager != null && player.isOnline()) {
            player.setScoreboard(manager.getMainScoreboard());
        }
    }

    public void clearAll() {
        for (UUID uuid : new ArrayList<UUID>(boards.keySet())) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                remove(player);
            }
        }
        boards.clear();
    }

    private void apply(SidebarData data,List<String> lines) {
        for (String entry : data.lines) {
            data.board.resetScores(entry);
        }
        data.lines.clear();
        int score = lines.size();
        for (int i = 0; i < lines.size(); i++) {
            String entry = uniqueEntry(data,lines.get(i));
            data.objective.getScore(entry).setScore(score - i);
            data.lines.add(entry);
        }
    }

    private String uniqueEntry(SidebarData data,String base) {
        String value = base == null ? "" : base;
        if (value.length() > 40) {
            value = value.substring(0,40);
        }
        while (data.lines.contains(value) || containsBase(data,value)) {
            value = value + "\u00A7r ";
        }
        return value;
    }

    private boolean containsBase(SidebarData data,String value) {
        for (String line : data.lines) {
            if (line.startsWith(value) && line.length() > value.length()) {
                return true;
            }
        }
        return false;
    }

    List<String> buildLines(HunterState state,int online,int max,int hunters,int runners,
                                    int timer,int aliveRunners,String matchId) {
        Map<String,Object> placeholders = new HashMap<String,Object>();
        placeholders.put("state",messages.get("sidebar.state." + state.name().toLowerCase(Locale.ROOT)));
        placeholders.put("online",String.valueOf(online));
        placeholders.put("max",String.valueOf(max));
        placeholders.put("hunters",String.valueOf(hunters));
        placeholders.put("runners",String.valueOf(runners));
        placeholders.put("seconds",String.valueOf(timer));
        placeholders.put("alive",String.valueOf(aliveRunners));
        placeholders.put("match",matchId == null ? "-" : matchId);
        List<String> lines = new ArrayList<String>();
        lines.add(messages.get("sidebar.line-state",placeholders));
        lines.add(messages.get("sidebar.line-players",placeholders));
        lines.add(messages.get("sidebar.line-hunters",placeholders));
        lines.add(messages.get("sidebar.line-runners",placeholders));
        if (state == HunterState.WAITING) {
            lines.add(messages.get("sidebar.line-waiting",placeholders));
        } else if (state == HunterState.COUNTDOWN) {
            lines.add(messages.get("sidebar.line-countdown",placeholders));
        } else if (state == HunterState.RUNNING || state == HunterState.ENDING) {
            lines.add(messages.get("sidebar.line-alive",placeholders));
        }
        lines.add(messages.get("sidebar.line-match",placeholders));
        lines.add(messages.get("sidebar.footer"));
        return lines;
    }

    private static final class SidebarData {
        private final Scoreboard board;
        private final Objective objective;
        private final List<String> lines = new ArrayList<String>();

        private SidebarData(Scoreboard board,Objective objective) {
            this.board = board;
            this.objective = objective;
        }
    }
}