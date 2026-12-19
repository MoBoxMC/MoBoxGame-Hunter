package org.moboxmc.MoBoxGame.Hunter.Menu;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.moboxmc.MoBoxGame.Hunter.Config.HunterConfig;
import org.moboxmc.MoBoxGame.Hunter.Model.GamePlayer;

/**
 * Hunter 与可选 MoBoxGame-Menu 插件之间的稳定网关。
 *
 * GameManager 只依赖本接口，不直接依赖 Menu API 类型，从而允许 Menu 未安装或
 * API 不可用时安全降级，避免把菜单缺失扩散为游戏主流程故障。
 */
public interface HunterMenuGateway {
    void initialize();

    void reload();

    void shutdown();

    boolean isAvailable();

    boolean openMain(Player player);

    boolean openPreferences(Player player);

    boolean openTeam(Player player);

    boolean openSpectator(Player player);

    boolean openAdmin(Player player);

    void giveWaitingItem(Player player,HunterConfig config,GamePlayer gamePlayer);

    void removeWaitingItem(Player player);

    boolean isWaitingItem(ItemStack item);

    void playSelected(Player player);
}
