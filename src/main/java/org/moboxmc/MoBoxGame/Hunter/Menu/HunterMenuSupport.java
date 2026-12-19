package org.moboxmc.MoBoxGame.Hunter.Menu;

import org.bukkit.Material;
import org.moboxmc.MoBoxGame.Hunter.Game.GameManager;
import org.moboxmc.MoBoxGame.Hunter.Game.HunterState;
import org.moboxmc.MoBoxGame.Hunter.Game.PlayerRole;
import org.moboxmc.MoBoxGame.Hunter.Game.PlayerStatus;
import org.moboxmc.MoBoxGame.Hunter.Game.RolePreference;
import org.moboxmc.MoBoxGame.Hunter.Game.TabIdentityResolver;
import org.moboxmc.MoBoxGame.Hunter.Model.GamePlayer;
import org.moboxmc.MoBoxGame.Hunter.Util.HunterText;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Menu.API.IconSpec;
import org.moboxmc.MoBoxGame.Menu.API.MenuContext;

import java.util.Map;

/**
 * Hunter 菜单共用的轻量文本和图标辅助方法。
 */
final class HunterMenuSupport {
    static final String FILLER_MATERIAL = "STAINED_GLASS_PANE";

    private HunterMenuSupport() {
    }

    static IconSpec filler() {
        return IconSpec.builder(FILLER_MATERIAL).data(15).name(" ").build();
    }

    static Material material(String name,Material fallback) {
        Material material = Material.matchMaterial(name == null ? "" : name);
        return material == null ? fallback : material;
    }

    static void putGamePlaceholders(MenuContext context,GameManager game,MessageService messages) {
        GamePlayer gamePlayer = game.getPlayer(context.getPlayer().getUniqueId());
        PlayerRole role = gamePlayer == null ? PlayerRole.SPECTATOR : gamePlayer.getRole();
        PlayerStatus status = gamePlayer == null ? PlayerStatus.ELIMINATED : gamePlayer.getStatus();
        String roleId = TabIdentityResolver.resolveRoleId(game.getState(),role,status);
        context.getState().put("state",stateLabel(game.getState(),messages));
        context.getState().put("state_id",game.getState().name());
        context.getState().put("role",messages.get("tab.role." + roleId.toLowerCase(java.util.Locale.ROOT)));
        context.getState().put("role_colored",messages.get("tab.role-colored." + roleId.toLowerCase(java.util.Locale.ROOT)));
        context.getState().put("role_id",roleId);
        context.getState().put("status",status == null ? "UNKNOWN" : status.name());
        context.getState().put("online",String.valueOf(game.getPlayers().size()));
        context.getState().put("max",String.valueOf(game.getConfig().getMaxPlayers()));
        context.getState().put("min",String.valueOf(game.getConfig().getMinPlayers()));
        context.getState().put("match",game.getMatchId() == null ? "-" : game.getMatchId());
        context.getState().put("timer",String.valueOf(game.getTimerSeconds()));
        context.getState().put("preference",preferenceLabel(messages,
                gamePlayer == null ? RolePreference.NONE : gamePlayer.getPreferredRole()));
    }

    static String stateLabel(HunterState state,MessageService messages) {
        if (state == null) {
            return messages.get("sidebar.state.offline");
        }
        return messages.get("sidebar.state." + state.name().toLowerCase(java.util.Locale.ROOT));
    }

    static String preferenceLabel(MessageService messages,RolePreference preference) {
        if (preference == RolePreference.HUNTER) {
            return messages.get("waiting-menu.current-hunter");
        }
        if (preference == RolePreference.RUNNER) {
            return messages.get("waiting-menu.current-runner");
        }
        return messages.get("waiting-menu.current-none");
    }

    static String roleLabel(MessageService messages,PlayerRole role) {
        if (role == PlayerRole.HUNTER) {
            return messages.get("tab.role.hunter");
        }
        if (role == PlayerRole.RUNNER) {
            return messages.get("tab.role.runner");
        }
        return messages.get("tab.role.spectator");
    }

    static String prefixed(MessageService messages,String key,Map<String,Object> placeholders) {
        return HunterText.prefixed(messages,key,placeholders);
    }
}
