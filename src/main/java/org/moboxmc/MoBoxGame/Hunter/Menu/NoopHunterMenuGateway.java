package org.moboxmc.MoBoxGame.Hunter.Menu;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.moboxmc.MoBoxGame.Hunter.Config.HunterConfig;
import org.moboxmc.MoBoxGame.Hunter.Model.GamePlayer;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Menu 不存在或不可用时的空实现。
 *
 * 不创建任何伪造箱子菜单，也不发放等待物品；打开入口时只给出明确的不可用提示。
 */
public final class NoopHunterMenuGateway implements HunterMenuGateway {
    private final MessageService messages;
    private final LibLogger logger;
    private final Set<UUID> notifiedPlayers = new HashSet<UUID>();

    public NoopHunterMenuGateway(MessageService messages,LibLogger logger) {
        this.messages = messages;
        this.logger = logger;
    }

    @Override
    public void initialize() {
        // 空实现：缺口由启动日志和玩家打开入口时的提示说明。
    }

    @Override
    public void reload() {
        // 空实现。
    }

    @Override
    public void shutdown() {
        notifiedPlayers.clear();
    }

    @Override
    public boolean isAvailable() {
        return false;
    }

    @Override
    public boolean openMain(Player player) {
        unavailable(player);
        return false;
    }

    @Override
    public boolean openPreferences(Player player) {
        unavailable(player);
        return false;
    }

    @Override
    public boolean openTeam(Player player) {
        unavailable(player);
        return false;
    }

    @Override
    public boolean openSpectator(Player player) {
        unavailable(player);
        return false;
    }

    @Override
    public boolean openAdmin(Player player) {
        unavailable(player);
        return false;
    }

    @Override
    public void giveWaitingItem(Player player,HunterConfig config,GamePlayer gamePlayer) {
        if (player != null && player.isOnline() && config != null && config.isMenusEnabled()
                && notifiedPlayers.add(player.getUniqueId())) {
            player.sendMessage(messages.getWithPrefix("menus.unavailable"));
        }
    }

    @Override
    public void removeWaitingItem(Player player) {
        // 没有由本网关创建物品时无需处理。
    }

    @Override
    public boolean isWaitingItem(ItemStack item) {
        return false;
    }

    @Override
    public void playSelected(Player player) {
        // 空实现。
    }

    private void unavailable(Player player) {
        if (player != null && player.isOnline()) {
            player.sendMessage(messages.getWithPrefix("menus.unavailable"));
        }
        if (logger != null) {
            logger.warn("Hunter 菜单入口不可用：MoBoxGame-Menu 未安装或 API 不兼容。");
        }
    }
}
