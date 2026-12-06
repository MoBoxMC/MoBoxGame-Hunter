package org.moboxmc.MoBoxGame.Hunter.listener;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerListPingEvent;
import org.moboxmc.MoBoxGame.Hunter.MoBoxGameHunter;

/**
 * 将当前状态写入服务器列表 MOTD。
 */
public final class MotdListener implements Listener {
    private final MoBoxGameHunter plugin;

    public MotdListener(MoBoxGameHunter plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPing(ServerListPingEvent event) {
        plugin.getMotdService().apply(event,plugin.getGameManager().getState(),plugin.getHunterConfig(),plugin.getGameManager().getMatchId());
    }
}