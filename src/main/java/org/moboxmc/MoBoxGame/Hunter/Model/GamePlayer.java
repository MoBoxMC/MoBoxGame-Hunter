package org.moboxmc.MoBoxGame.Hunter.Model;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.Hunter.Game.PlayerRole;
import org.moboxmc.MoBoxGame.Hunter.Game.PlayerStatus;
import org.moboxmc.MoBoxGame.Hunter.Game.RolePreference;

import java.util.UUID;

/**
 * 单名玩家在本局中的持久内存状态。
 */
public final class GamePlayer {
    private final UUID uuid;
    private String name;
    private PlayerRole role;
    private PlayerStatus status;
    private Location lastLocation;
    private PlayerSnapshot snapshot;
    private PlayerSnapshot gameSnapshot;
    private int kills;
    private int deaths;
    private boolean dragonKiller;
    private boolean spectatorOnly;
    private boolean voluntaryLeave;
    private String matchId;
    private RolePreference preferredRole = RolePreference.NONE;
    private long disconnectedAt;
    private long lastCompassUseAt;
    private long lastRadarWarningAt;
    private long protectionUntil;

    public GamePlayer(UUID uuid,String name,PlayerRole role,PlayerStatus status,Location lastLocation,PlayerSnapshot snapshot) {
        this.uuid = uuid;
        this.name = name == null ? "" : name;
        this.role = role;
        this.status = status;
        this.lastLocation = lastLocation == null ? null : lastLocation.clone();
        this.snapshot = snapshot;
    }

    public UUID getUuid() { return uuid; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name == null ? "" : name; }
    public PlayerRole getRole() { return role; }
    public void setRole(PlayerRole role) { this.role = role; }
    public PlayerStatus getStatus() { return status; }
    public void setStatus(PlayerStatus status) { this.status = status; }
    public Location getLastLocation() { return lastLocation == null ? null : lastLocation.clone(); }
    public void setLastLocation(Location location) { this.lastLocation = location == null ? null : location.clone(); }
    public PlayerSnapshot getSnapshot() { return snapshot; }
    public void setSnapshot(PlayerSnapshot snapshot) { this.snapshot = snapshot; }
    public PlayerSnapshot getGameSnapshot() { return gameSnapshot; }
    public void setGameSnapshot(PlayerSnapshot gameSnapshot) { this.gameSnapshot = gameSnapshot; }
    public int getKills() { return kills; }
    public void addKill() { this.kills++; }
    public int getDeaths() { return deaths; }
    public void addDeath() { this.deaths++; }
    public boolean isDragonKiller() { return dragonKiller; }
    public void setDragonKiller(boolean dragonKiller) { this.dragonKiller = dragonKiller; }
    public boolean isSpectatorOnly() { return spectatorOnly; }
    public void setSpectatorOnly(boolean spectatorOnly) { this.spectatorOnly = spectatorOnly; }
    public boolean isVoluntaryLeave() { return voluntaryLeave; }
    public void setVoluntaryLeave(boolean voluntaryLeave) { this.voluntaryLeave = voluntaryLeave; }
    public String getMatchId() { return matchId; }
    public void setMatchId(String matchId) { this.matchId = matchId; }
    public RolePreference getPreferredRole() { return preferredRole; }
    public void setPreferredRole(RolePreference preferredRole) { this.preferredRole = preferredRole == null ? RolePreference.NONE : preferredRole; }
    public long getDisconnectedAt() { return disconnectedAt; }
    public void setDisconnectedAt(long disconnectedAt) { this.disconnectedAt = disconnectedAt; }
    public long getLastCompassUseAt() { return lastCompassUseAt; }
    public void setLastCompassUseAt(long lastCompassUseAt) { this.lastCompassUseAt = lastCompassUseAt; }
    public long getLastRadarWarningAt() { return lastRadarWarningAt; }
    public void setLastRadarWarningAt(long lastRadarWarningAt) { this.lastRadarWarningAt = lastRadarWarningAt; }
    public long getProtectionUntil() { return protectionUntil; }
    public void setProtectionUntil(long protectionUntil) { this.protectionUntil = protectionUntil; }

    public Player getOnlinePlayer() {
        return Bukkit.getPlayer(uuid);
    }

    public boolean isOnline() {
        Player player = getOnlinePlayer();
        return player != null && player.isOnline();
    }

    public boolean isAlive() {
        return status == PlayerStatus.ALIVE || status == PlayerStatus.RECONNECTING;
    }

    public boolean isParticipant() {
        return role == PlayerRole.HUNTER || role == PlayerRole.RUNNER;
    }
}