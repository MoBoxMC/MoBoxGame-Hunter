package org.moboxmc.MoBoxGame.Hunter.Integration;

import org.bukkit.Bukkit;
import org.moboxmc.MoBoxGame.Level.API.MoBoxGameLevelApi;
import org.moboxmc.MoBoxGame.Level.API.PointChangeCallback;
import org.moboxmc.MoBoxGame.Level.API.PointChangeResult;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;

import java.util.UUID;

/**
 * 通过 Bukkit ServicesManager 调用 Level 积分 API。
 */
public final class LevelScoreHookImpl implements LevelScoreHook {
    private final LibLogger logger;
    private final MoBoxGameLevelApi api;

    public LevelScoreHookImpl(LibLogger logger) {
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
                        logger.warn("积分结算返回空结果：" + playerName);
                        return;
                    }
                    logger.info("猎人积分结算 " + playerName + "：" + result.getStatus()
                            + "，变化 " + result.getAppliedAmount());
                }

                @Override
                public void onFailure(Throwable throwable) {
                    logger.error("猎人积分结算失败：" + playerName,throwable);
                }
            });
        } catch (RuntimeException e) {
            logger.error("提交猎人积分结算失败：" + playerName,e);
        }
    }
}