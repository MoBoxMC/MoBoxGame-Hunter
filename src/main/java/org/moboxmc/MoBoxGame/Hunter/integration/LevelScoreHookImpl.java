package org.moboxmc.MoBoxGame.Hunter.integration;

import org.bukkit.Bukkit;
import org.moboxmc.MoBoxGame.Level.api.MoBoxGameLevelApi;
import org.moboxmc.MoBoxGame.Level.api.PointChangeCallback;
import org.moboxmc.MoBoxGame.Level.api.PointChangeResult;

import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 通过 Bukkit ServicesManager 调用 Level 积分 API。
 */
public final class LevelScoreHookImpl implements LevelScoreHook {
    private final Logger logger;
    private final MoBoxGameLevelApi api;

    public LevelScoreHookImpl(Logger logger) {
        this.logger = logger;
        this.api = Bukkit.getServicesManager().load(MoBoxGameLevelApi.class);
    }

    @Override
    public boolean isAvailable() {
        return api != null;
    }

    @Override
    public void changePointsAsync(final UUID playerId,final String playerName,final String transactionKey,
                                  final long amount,final String reason) {
        if (api == null || playerId == null) {
            return;
        }
        try {
            api.changePointsAsync(playerId,playerName,amount,transactionKey,reason,"MoBoxGame-Hunter",new PointChangeCallback() {
                @Override
                public void onResult(PointChangeResult result) {
                    if (result == null) {
                        logger.log(Level.WARNING,"积分结算返回空结果：" + playerName);
                        return;
                    }
                    logger.info("猎人积分结算 " + playerName + "：" + result.getStatus()
                            + "，变化 " + result.getAppliedAmount());
                }

                @Override
                public void onFailure(Throwable throwable) {
                    logger.log(Level.WARNING,"猎人积分结算失败：" + playerName,throwable);
                }
            });
        } catch (RuntimeException e) {
            logger.log(Level.WARNING,"提交猎人积分结算失败：" + playerName,e);
        }
    }
}