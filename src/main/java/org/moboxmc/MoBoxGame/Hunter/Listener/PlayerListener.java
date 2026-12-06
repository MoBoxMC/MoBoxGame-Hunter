package org.moboxmc.MoBoxGame.Hunter.Listener;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.moboxmc.MoBoxGame.Hunter.MoBoxGameHunter;

/**
 * 玩家加入、退出、移动、传送、重生与指南针交互入口。
 */
public final class PlayerListener implements Listener {
    private final MoBoxGameHunter plugin;

    public PlayerListener(MoBoxGameHunter plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onJoin(PlayerJoinEvent event) {
        if (plugin.getHunterConfig().isHideVanillaJoinQuit()) {
            event.setJoinMessage(null);
        }
        plugin.getGameManager().onPlayerJoin(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onQuit(PlayerQuitEvent event) {
        if (plugin.getHunterConfig().isHideVanillaJoinQuit()) {
            event.setQuitMessage(null);
        }
        plugin.getGameManager().onPlayerQuit(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onMove(PlayerMoveEvent event) {
        plugin.getGameManager().onPlayerMove(event);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        plugin.getGameManager().onPlayerTeleport(event);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRespawn(PlayerRespawnEvent event) {
        plugin.getGameManager().onPlayerRespawn(event);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        plugin.getGameManager().onInteract(event);
    }
}