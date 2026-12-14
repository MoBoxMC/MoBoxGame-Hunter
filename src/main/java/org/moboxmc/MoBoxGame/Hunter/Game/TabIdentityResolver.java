package org.moboxmc.MoBoxGame.Hunter.Game;

/**
 * 小游戏通用 Tab 身份解析。
 */
public final class TabIdentityResolver {
    private TabIdentityResolver() {
    }

    public static String resolveRoleId(HunterState state,PlayerRole role,PlayerStatus status) {
        if (state == HunterState.WAITING || state == HunterState.COUNTDOWN) {
            return "WAITING";
        }
        if (role == null || role == PlayerRole.SPECTATOR || status == PlayerStatus.ELIMINATED) {
            return "SPECTATOR";
        }
        return role.name();
    }
}