package org.moboxmc.MoBoxGame.Hunter.game;

/**
 * 对局最终结果。
 */
public enum WinResult {
    RUNNERS,
    HUNTERS,
    ABORTED;

    public String getCode() {
        return name();
    }
}