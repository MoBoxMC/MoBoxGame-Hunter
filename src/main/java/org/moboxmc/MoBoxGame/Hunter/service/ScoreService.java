package org.moboxmc.MoBoxGame.Hunter.service;

import org.moboxmc.MoBoxGame.Hunter.config.HunterConfig;
import org.moboxmc.MoBoxGame.Hunter.game.PlayerRole;
import org.moboxmc.MoBoxGame.Hunter.game.WinResult;
import org.moboxmc.MoBoxGame.Hunter.integration.LevelScoreHook;
import org.moboxmc.MoBoxGame.Hunter.integration.VipBonusHook;
import org.moboxmc.MoBoxGame.Hunter.model.GamePlayer;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.GameFinishedPayload;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.MatchPlayerResult;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * 计算本局积分、VIP 倍率并生成 GameFinished 载荷。
 */
public final class ScoreService {
    private final LevelScoreHook levelHook;
    private final VipBonusHook vipHook;
    private final LibLogger logger;

    public ScoreService(LevelScoreHook levelHook,VipBonusHook vipHook,LibLogger logger) {
        this.levelHook = levelHook;
        this.vipHook = vipHook;
        this.logger = logger;
    }

    public List<ScoreEntry> calculate(Collection<GamePlayer> players,WinResult result,HunterConfig config) {
        List<ScoreEntry> entries = new ArrayList<ScoreEntry>();
        for (GamePlayer player : players) {
            if (player.getRole() != PlayerRole.HUNTER && player.getRole() != PlayerRole.RUNNER) {
                continue;
            }
            long base = config.getScoreParticipation();
            if (player.getRole() == PlayerRole.HUNTER) {
                base += config.getScoreHunterKillRunner() * player.getKills();
                if (result == WinResult.HUNTERS) {
                    base += config.getScoreHunterWin();
                }
            } else {
                base += config.getScoreRunnerKillHunter() * player.getKills();
                if (result == WinResult.RUNNERS) {
                    base += config.getScoreRunnerWin();
                }
                if (player.isDragonKiller()) {
                    base += config.getScoreDragonKillerBonus();
                }
            }
            double multiplier = config.isScoreVipMultiplier() && vipHook.isAvailable() ? vipHook.multiplier(player.getUuid()) : 1.0D;
            if (multiplier < 1.0D) {
                multiplier = 1.0D;
            }
            long finalScore = Math.round(base * multiplier);
            boolean winner = (result == WinResult.HUNTERS && player.getRole() == PlayerRole.HUNTER)
                    || (result == WinResult.RUNNERS && player.getRole() == PlayerRole.RUNNER);
            entries.add(new ScoreEntry(player.getUuid(),player.getName(),player.getRole(),player.getKills(),base,multiplier,finalScore,winner,player.isDragonKiller()));
        }
        return entries;
    }

    public void award(List<ScoreEntry> entries,String matchId,HunterConfig config) {
        if (!config.isScoringEnabled()) {
            return;
        }
        if (!levelHook.isAvailable()) {
            logger.warn("MoBoxGame-Level 未安装或 API 未注册，本局积分只展示不写入。");
            return;
        }
        for (int i = 0; i < entries.size(); i++) {
            ScoreEntry entry = entries.get(i);
            if (entry.getFinalScore() <= 0L) {
                continue;
            }
            String key = "MoBoxGame-Hunter:" + matchId + ":" + entry.getPlayerId();
            levelHook.changePointsAsync(entry.getPlayerId(),entry.getPlayerName(),key,entry.getFinalScore(),"猎人游戏结算");
        }
    }

    public GameFinishedPayload buildPayload(Collection<GamePlayer> players,List<ScoreEntry> scores,WinResult result,
                                            HunterConfig config,String matchId,String roomId,long startedAt,long endedAt) {
        GameFinishedPayload payload = new GameFinishedPayload();
        payload.setMatchId(matchId);
        payload.setGameId(config.getGameId());
        payload.setRoomId(roomId);
        payload.setMapId(config.getMapId());
        payload.setStartedAt(startedAt);
        payload.setEndedAt(endedAt);
        payload.setResult(result.getCode());
        List<MatchPlayerResult> results = new ArrayList<MatchPlayerResult>();
        for (ScoreEntry entry : scores) {
            MatchPlayerResult item = new MatchPlayerResult();
            item.setPlayerUuid(entry.getPlayerId());
            item.setUsername(entry.getPlayerName());
            item.setTeam(entry.getRole().name());
            item.setScore(entry.getFinalScore());
            item.setRewardPoints(entry.getFinalScore());
            if (entry.isWinner()) {
                item.setResult("WIN");
            } else {
                item.setResult("LOSE");
            }
            results.add(item);
        }
        payload.setPlayers(results);
        return payload;
    }
}