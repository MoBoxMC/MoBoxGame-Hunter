package org.moboxmc.MoBoxGame.Hunter.Listener;

import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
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
        // Bungee 在 PlayerJoinEvent 结束前仍可能处于下游登录握手阶段，延迟一跳再发送聊天和传送包。
        Bukkit.getScheduler().runTask(plugin,new Runnable() {
            @Override
            public void run() {
                if (event.getPlayer().isOnline()) {
                    plugin.getGameManager().onPlayerJoin(event.getPlayer());
                }
            }
        });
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
    public void onInventoryClick(InventoryClickEvent event) {
        plugin.getGameManager().onInventoryClick(event);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryDrag(InventoryDragEvent event) {
        plugin.getGameManager().onInventoryDrag(event);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrop(PlayerDropItemEvent event) {
        plugin.getGameManager().onDrop(event);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onSwapHands(PlayerSwapHandItemsEvent event) {
        plugin.getGameManager().onSwapHands(event);
    }
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        plugin.getGameManager().onInteract(event);
    }
}
