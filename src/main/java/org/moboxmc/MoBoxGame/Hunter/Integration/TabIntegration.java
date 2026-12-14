package org.moboxmc.MoBoxGame.Hunter.Integration;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.ServicePriority;
import org.moboxmc.MoBoxGame.Hunter.Game.GameManager;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Tab.API.TabPlaceholderProvider;

/**
 * 隔离 MoBoxGame-Tab 编译依赖，仅在 Tab 插件启用时加载。
 */
public final class TabIntegration {
    private final Plugin plugin;
    private final GameManager gameManager;
    private final MessageService messages;
    private HunterTabPlaceholderProvider provider;

    public TabIntegration(Plugin plugin,GameManager gameManager,MessageService messages) {
        this.plugin = plugin;
        this.gameManager = gameManager;
        this.messages = messages;
    }

    public void register() {
        provider = new HunterTabPlaceholderProvider(gameManager,messages);
        Bukkit.getServicesManager().register(TabPlaceholderProvider.class,provider,plugin,ServicePriority.Normal);
    }

    public void unregister() {
        if (provider != null) {
            Bukkit.getServicesManager().unregister(TabPlaceholderProvider.class,provider);
            provider = null;
        }
    }
}