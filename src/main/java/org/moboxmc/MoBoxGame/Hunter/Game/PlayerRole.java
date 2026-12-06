package org.moboxmc.MoBoxGame.Hunter.Game;

/**
 * 本局玩家阵营。
 */
public enum PlayerRole {
    HUNTER,
    RUNNER,
    SPECTATOR;

    public static PlayerRole parse(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim().toUpperCase(java.util.Locale.ROOT);
        if ("HUNTERS".equals(normalized)) {
            return HUNTER;
        }
        if ("RUNNERS".equals(normalized)) {
            return RUNNER;
        }
        PlayerRole[] roles = values();
        for (int i = 0; i < roles.length; i++) {
            if (roles[i].name().equals(normalized)) {
                return roles[i];
            }
        }
        return null;
    }
}