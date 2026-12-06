package org.moboxmc.MoBoxGame.Hunter.service;

import org.moboxmc.MoBoxGame.Hunter.game.PlayerRole;

import java.util.UUID;

/**
 * 单名玩家的最终积分结算项。
 */
public final class ScoreEntry {
    private final UUID playerId;
    private final String playerName;
    private final PlayerRole role;
    private final int kills;
    private final long baseScore;
    private final double multiplier;
    private final long finalScore;
    private final boolean winner;
    private final boolean dragonKiller;

    public ScoreEntry(UUID playerId,String playerName,PlayerRole role,int kills,long baseScore,
                      double multiplier,long finalScore,boolean winner,boolean dragonKiller) {
        this.playerId = playerId;
        this.playerName = playerName;
        this.role = role;
        this.kills = kills;
        this.baseScore = baseScore;
        this.multiplier = multiplier;
        this.finalScore = finalScore;
        this.winner = winner;
        this.dragonKiller = dragonKiller;
    }

    public UUID getPlayerId() { return playerId; }
    public String getPlayerName() { return playerName; }
    public PlayerRole getRole() { return role; }
    public int getKills() { return kills; }
    public long getBaseScore() { return baseScore; }
    public double getMultiplier() { return multiplier; }
    public long getFinalScore() { return finalScore; }
    public boolean isWinner() { return winner; }
    public boolean isDragonKiller() { return dragonKiller; }
}