package org.moboxmc.MoBoxGame.Hunter.Game;

/**
 * 断线重连恢复条件的纯逻辑判断。
 */
public final class ReconnectPolicy {
    private ReconnectPolicy() {
    }

    public static boolean canRestore(PlayerStatus status,boolean voluntaryLeave,
                                     String playerMatchId,String currentMatchId,
                                     String proxyMatchId,boolean requireProxyMatchId,long disconnectedAt,long now,
                                     long graceSeconds) {
        if (status != PlayerStatus.RECONNECTING || voluntaryLeave) {
            return false;
        }
        if (playerMatchId == null || currentMatchId == null || !playerMatchId.equalsIgnoreCase(currentMatchId)) {
            return false;
        }
        if (proxyMatchId == null || proxyMatchId.trim().isEmpty()) {
            if (requireProxyMatchId) {
                return false;
            }
        } else if (!proxyMatchId.equalsIgnoreCase(currentMatchId)) {
            return false;
        }
        if (disconnectedAt <= 0L || graceSeconds <= 0L) {
            return false;
        }
        return now - disconnectedAt <= graceSeconds * 1000L;
    }
}