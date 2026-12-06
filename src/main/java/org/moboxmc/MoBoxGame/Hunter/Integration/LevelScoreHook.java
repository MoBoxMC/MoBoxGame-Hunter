package org.moboxmc.MoBoxGame.Hunter.Integration;

import java.util.UUID;

/**
 * 对 MoBoxGame-Level 的最小依赖边界。
 */
public interface LevelScoreHook {
    boolean isAvailable();

    void changePointsAsync(UUID playerId,String playerName,String transactionKey,long amount,String reason);
}