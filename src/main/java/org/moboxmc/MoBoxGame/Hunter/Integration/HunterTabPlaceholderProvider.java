package org.moboxmc.MoBoxGame.Hunter.Integration;

import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.Hunter.Game.GameManager;
import org.moboxmc.MoBoxGame.Hunter.Game.PlayerRole;
import org.moboxmc.MoBoxGame.Hunter.Game.PlayerStatus;
import org.moboxmc.MoBoxGame.Hunter.Game.TabIdentityResolver;
import org.moboxmc.MoBoxGame.Hunter.Model.GamePlayer;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Tab.API.TabPlaceholderProvider;

import java.util.Locale;

/**
 * Hunter 对 MoBoxGame-Tab 提供的实时身份占位符。
 */
public final class HunterTabPlaceholderProvider implements TabPlaceholderProvider {
    private final GameManager gameManager;
    private final MessageService messages;

    public HunterTabPlaceholderProvider(GameManager gameManager,MessageService messages) {
        this.gameManager = gameManager;
        this.messages = messages;
    }

    @Override
    public String getApiVersion() {
        return TabPlaceholderProvider.API_VERSION;
    }

    @Override
    public String resolve(Player player,String key) {
        if (player == null || key == null) {
            return null;
        }
        GamePlayer gamePlayer = gameManager.getPlayer(player.getUniqueId());
        PlayerRole role = gamePlayer == null ? PlayerRole.SPECTATOR : gamePlayer.getRole();
        PlayerStatus status = gamePlayer == null ? PlayerStatus.ALIVE : gamePlayer.getStatus();
        String roleId = TabIdentityResolver.resolveRoleId(gameManager.getState(),role,status);
        String normalized = key.toLowerCase(Locale.ROOT);
        if ("role".equals(normalized)) {
            return messages.get("tab.role." + roleId.toLowerCase(Locale.ROOT));
        }
        if ("role_colored".equals(normalized)) {
            return messages.get("tab.role-colored." + roleId.toLowerCase(Locale.ROOT));
        }
        if ("role_id".equals(normalized)) {
            return roleId;
        }
        return null;
    }
}