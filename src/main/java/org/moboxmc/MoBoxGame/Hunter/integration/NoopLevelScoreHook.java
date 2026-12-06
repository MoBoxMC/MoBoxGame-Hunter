package org.moboxmc.MoBoxGame.Hunter.integration;

import java.util.UUID;

/**
 * Level 未安装时的空实现。
 */
public final class NoopLevelScoreHook implements LevelScoreHook {
    @Override
    public boolean isAvailable() {
        return false;
    }

    @Override
    public void changePointsAsync(UUID playerId,String playerName,String transactionKey,long amount,String reason) {
        // 无 Level 插件时不写入积分。
    }
}