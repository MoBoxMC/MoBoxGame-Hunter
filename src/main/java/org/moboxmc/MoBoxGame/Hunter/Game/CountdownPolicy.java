package org.moboxmc.MoBoxGame.Hunter.Game;

/**
 * 开局倒计时加速规则。
 */
public final class CountdownPolicy {
    private CountdownPolicy() {
    }

    public static int thresholdPlayers(int maxPlayers,int thresholdPercent) {
        if (maxPlayers <= 0 || thresholdPercent <= 0) {
            return Integer.MAX_VALUE;
        }
        int threshold = (int) Math.ceil(maxPlayers * thresholdPercent / 100.0D);
        return Math.min(maxPlayers,Math.max(1,threshold));
    }

    public static boolean shouldShorten(int remainingSeconds,int onlinePlayers,int maxPlayers,
                                        int thresholdPercent,int shortSeconds) {
        return shortSeconds > 0
                && remainingSeconds > shortSeconds
                && onlinePlayers >= thresholdPlayers(maxPlayers,thresholdPercent);
    }
}