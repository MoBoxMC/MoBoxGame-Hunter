package org.moboxmc.MoBoxGame.Hunter.game;

/**
 * 猎人游戏内部状态机。
 */
public enum HunterState {
    WAITING,
    COUNTDOWN,
    RUNNING,
    ENDING,
    RESETTING,
    DRAINING,
    OFFLINE;

    public boolean acceptsPlayers() {
        return this == WAITING || this == COUNTDOWN;
    }

    public boolean isInProgress() {
        return this == RUNNING || this == ENDING;
    }
}